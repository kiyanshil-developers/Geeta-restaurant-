const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_geeta_owner";
const BOB_UID = "bob_other_user";
const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

function nowPast() {
  return new Date(Date.now() - 2000);
}

test("Unauthenticated users cannot read or write any Geeta Restaurant collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection(`restaurants/${ALICE_UID}/menuItems`).get());
  await assertFails(unauth.collection(`restaurants/${ALICE_UID}/orders`).get());
  await assertFails(unauth.collection(`restaurants/${ALICE_UID}/bills`).get());
});

test("Cross-user isolation: Bob cannot read or modify Alice's workspace", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const past = nowPast();
    await ctx.firestore().doc(`restaurants/${ALICE_UID}/orders/ord_1`).set({
      ownerId: ALICE_UID,
      tableNumber: 3,
      guestName: "Alice",
      items: [{ menuItemId: "dosa_1", name: "Masala Dosa", unitPriceInr: 140, quantity: 2 }],
      status: "RECEIVED",
      totalInr: 280,
      billed: false,
      createdAt: past,
      updatedAt: past,
    });
  });

  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bob.doc(`restaurants/${ALICE_UID}/orders/ord_1`).get());
  await assertFails(bob.collection(`restaurants/${ALICE_UID}/orders`).get());
  await assertFails(
    bob.doc(`restaurants/${ALICE_UID}/orders/ord_1`).update({
      status: "COOKING",
      updatedAt: nowPast(),
    })
  );
});

test("Owner can create and update user profile; shadow field and immutable createdAt fail", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = nowPast();

  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}`).set({
      userId: ALICE_UID,
      displayName: "Harshil",
      preferredRole: "CUSTOMER",
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}`).update({
      preferredRole: "KITCHEN",
      updatedAt: nowPast(),
    })
  );

  await assertFails(
    alice.doc(`users/${ALICE_UID}`).update({
      isAdmin: true,
      updatedAt: nowPast(),
    })
  );

  await assertFails(
    alice.doc(`users/${ALICE_UID}`).update({
      createdAt: nowPast(),
      updatedAt: nowPast(),
    })
  );
});

test("Order lifecycle allows forward transitions, blocks skipping back and invalid keys", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = nowPast();

  // Invalid: extra `id` field matching @DocumentId hazard
  await assertFails(
    alice.doc(`restaurants/${ALICE_UID}/orders/ord_bad`).set({
      id: "ord_bad",
      ownerId: ALICE_UID,
      tableNumber: 1,
      guestName: "Guest",
      items: [{ menuItemId: "pbm", name: "Paneer Butter Masala", unitPriceInr: 260, quantity: 1 }],
      status: "RECEIVED",
      totalInr: 260,
      billed: false,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Valid create
  await assertSucceeds(
    alice.doc(`restaurants/${ALICE_UID}/orders/ord_1`).set({
      ownerId: ALICE_UID,
      tableNumber: 4,
      guestName: "Priya",
      items: [{ menuItemId: "pbm", name: "Paneer Butter Masala", unitPriceInr: 260, quantity: 1 }],
      status: "RECEIVED",
      totalInr: 260,
      billed: false,
      notes: "Jain prep please",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Valid forward progression
  await assertSucceeds(
    alice.doc(`restaurants/${ALICE_UID}/orders/ord_1`).update({
      status: "COOKING",
      updatedAt: nowPast(),
    })
  );

  // Invalid regression back to RECEIVED
  await assertFails(
    alice.doc(`restaurants/${ALICE_UID}/orders/ord_1`).update({
      status: "RECEIVED",
      updatedAt: nowPast(),
    })
  );

  // Valid list query
  await assertSucceeds(alice.collection(`restaurants/${ALICE_UID}/orders`).get());
});

test("Bill terminal lock prevents edits after PAID status", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = nowPast();

  await assertSucceeds(
    alice.doc(`restaurants/${ALICE_UID}/bills/bill_1`).set({
      ownerId: ALICE_UID,
      tableNumber: 4,
      orderIds: ["ord_1"],
      subtotalInr: 260,
      taxInr: 13,
      tipInr: 20,
      grandTotalInr: 293,
      paymentMethod: "ONLINE_UPI",
      paymentStatus: "AWAITING_HOST",
      upiUri: "upi://pay?pa=geetarestaurant@upi&pn=Geeta%20Restaurant&am=293&cu=INR",
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    alice.doc(`restaurants/${ALICE_UID}/bills/bill_1`).update({
      paymentStatus: "PAID",
      updatedAt: nowPast(),
    })
  );

  // Locked once PAID
  await assertFails(
    alice.doc(`restaurants/${ALICE_UID}/bills/bill_1`).update({
      paymentMethod: "CASH",
      updatedAt: nowPast(),
    })
  );
});

test("Future timestamp is rejected", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const future = new Date(Date.now() + 120000);
  await assertFails(
    alice.doc(`restaurants/${ALICE_UID}/tables/table_1`).set({
      ownerId: ALICE_UID,
      tableNumber: 1,
      seats: 4,
      status: "AVAILABLE",
      createdAt: future,
      updatedAt: future,
    })
  );
});

test("Table booking and order accept optional guestPhone and reject oversized phone strings", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = nowPast();

  await assertSucceeds(
    alice.doc(`restaurants/${ALICE_UID}/tables/table_5`).set({
      ownerId: ALICE_UID,
      tableNumber: 5,
      seats: 4,
      status: "ACTIVE",
      guestName: "Rohan",
      guestPhone: "+919876543210",
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    alice.doc(`restaurants/${ALICE_UID}/tables/table_5`).update({
      status: "AVAILABLE",
      guestName: "",
      guestPhone: "",
      currentBillId: "",
      updatedAt: nowPast(),
    })
  );

  await assertFails(
    alice.doc(`restaurants/${ALICE_UID}/tables/table_5`).update({
      status: "ACTIVE",
      guestName: "Rohan",
      guestPhone: "1".repeat(25),
      updatedAt: nowPast(),
    })
  );

  await assertSucceeds(
    alice.doc(`restaurants/${ALICE_UID}/orders/ord_phone`).set({
      ownerId: ALICE_UID,
      tableNumber: 5,
      guestName: "Rohan",
      guestPhone: "+919876543210",
      items: [{ menuItemId: "dosa_1", name: "Masala Dosa", unitPriceInr: 165, quantity: 1 }],
      status: "RECEIVED",
      totalInr: 165,
      billed: false,
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("Host can manage expenses, employees, leaves, and customer help requests safely", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = nowPast();

  // Expenses: valid create & list, reject bad date, block cross-user
  await assertSucceeds(
    alice.doc(`restaurants/${ALICE_UID}/expenses/exp_1`).set({
      ownerId: ALICE_UID,
      title: "Fresh Vegetables & Dairy",
      category: "INGREDIENTS",
      amountInr: 4500,
      expenseDate: "2026-12-31",
      notes: "Morning mandi purchase",
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertFails(
    alice.doc(`restaurants/${ALICE_UID}/expenses/exp_bad`).set({
      ownerId: ALICE_UID,
      title: "Bad date",
      category: "OTHER",
      amountInr: 100,
      expenseDate: "31-12-2026",
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertFails(bob.collection(`restaurants/${ALICE_UID}/expenses`).get());

  // Employees: valid create & salary status update
  await assertSucceeds(
    alice.doc(`restaurants/${ALICE_UID}/employees/emp_1`).set({
      ownerId: ALICE_UID,
      name: "Ramesh Kumar",
      role: "KITCHEN",
      shift: "MORNING",
      shiftTiming: "8:00 AM - 4:00 PM",
      monthlySalaryInr: 18000,
      phone: "+919876543210",
      salaryPaid: false,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(
    alice.doc(`restaurants/${ALICE_UID}/employees/emp_1`).update({
      salaryPaid: true,
      lastPaidMonth: "2026-12",
      updatedAt: nowPast(),
    })
  );

  // Employee Leaves: valid create with deduction
  await assertSucceeds(
    alice.doc(`restaurants/${ALICE_UID}/employeeLeaves/leave_1`).set({
      ownerId: ALICE_UID,
      employeeId: "emp_1",
      employeeName: "Ramesh Kumar",
      leaveDate: "2026-12-20",
      reason: "Fever / sick leave",
      deductionInr: 600,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Help Desk: must start PENDING, Host can update status to RESOLVED
  await assertFails(
    alice.doc(`restaurants/${ALICE_UID}/helpRequests/help_bad`).set({
      ownerId: ALICE_UID,
      tableNumber: 2,
      guestName: "Meera",
      topic: "WATER",
      status: "RESOLVED",
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(
    alice.doc(`restaurants/${ALICE_UID}/helpRequests/help_1`).set({
      ownerId: ALICE_UID,
      tableNumber: 2,
      guestName: "Meera",
      topic: "WATER",
      message: "Need cold water bottles please",
      status: "PENDING",
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(
    alice.doc(`restaurants/${ALICE_UID}/helpRequests/help_1`).update({
      status: "RESOLVED",
      updatedAt: nowPast(),
    })
  );
  await assertFails(bob.doc(`restaurants/${ALICE_UID}/helpRequests/help_1`).get());
});

test("Multi-email customers sync orders, tables, bills, and help desk live on shared geetha_main workspace", async () => {
  const SHARED_ID = "geetha_main";
  const unauth = testEnv.unauthenticatedContext().firestore();
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = nowPast();

  // Unauthenticated access is denied even on the shared workspace
  await assertFails(unauth.collection(`restaurants/${SHARED_ID}/orders`).get());
  await assertFails(unauth.collection(`restaurants/${SHARED_ID}/menuItems`).get());
  await assertFails(unauth.collection(`restaurants/${SHARED_ID}/tables`).get());

  // Alice (Host/Kitchen) seeds menu item and table in geetha_main
  await assertSucceeds(
    alice.doc(`restaurants/${SHARED_ID}/menuItems/item_dosa`).set({
      ownerId: ALICE_UID,
      name: "Masala Dosa",
      category: "SOUTH_INDIAN",
      description: "Crispy golden crepe with spiced potato filling.",
      priceInr: 165,
      prepMinutes: 12,
      spiceLevel: "MEDIUM",
      jainAvailable: true,
      available: true,
      photoKey: "dosa",
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(
    alice.doc(`restaurants/${SHARED_ID}/tables/table_4`).set({
      ownerId: ALICE_UID,
      tableNumber: 4,
      seats: 4,
      status: "AVAILABLE",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Bob (customer with a different Google email) can read menu & tables and book table 4
  await assertSucceeds(bob.collection(`restaurants/${SHARED_ID}/menuItems`).get());
  await assertSucceeds(
    bob.doc(`restaurants/${SHARED_ID}/tables/table_4`).update({
      status: "ACTIVE",
      guestName: "Bob",
      guestPhone: "+919999988888",
      updatedAt: nowPast(),
    })
  );

  // Bob cannot forge Alice's ownerId when creating an order
  await assertFails(
    bob.doc(`restaurants/${SHARED_ID}/orders/ord_forge`).set({
      ownerId: ALICE_UID,
      tableNumber: 4,
      guestName: "Bob",
      items: [{ menuItemId: "item_dosa", name: "Masala Dosa", unitPriceInr: 165, quantity: 1 }],
      status: "RECEIVED",
      totalInr: 165,
      billed: false,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Bob places a valid order and raises a Help Desk request using his own UID
  await assertSucceeds(
    bob.doc(`restaurants/${SHARED_ID}/orders/ord_bob_1`).set({
      ownerId: BOB_UID,
      tableNumber: 4,
      guestName: "Bob",
      items: [{ menuItemId: "item_dosa", name: "Masala Dosa", unitPriceInr: 165, quantity: 2 }],
      status: "RECEIVED",
      totalInr: 330,
      billed: false,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(
    bob.doc(`restaurants/${SHARED_ID}/helpRequests/help_bob_1`).set({
      ownerId: BOB_UID,
      tableNumber: 4,
      guestName: "Bob",
      topic: "WATER",
      message: "Two glasses of water please",
      status: "PENDING",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Alice (Kitchen & Host preview) lists and reads Bob's order & help request, advances order, resolves help, and bills
  await assertSucceeds(alice.collection(`restaurants/${SHARED_ID}/orders`).get());
  await assertSucceeds(alice.doc(`restaurants/${SHARED_ID}/orders/ord_bob_1`).get());
  await assertSucceeds(
    alice.doc(`restaurants/${SHARED_ID}/orders/ord_bob_1`).update({
      status: "COOKING",
      updatedAt: nowPast(),
    })
  );
  await assertSucceeds(
    alice.doc(`restaurants/${SHARED_ID}/orders/ord_bob_1`).update({
      status: "SERVED",
      updatedAt: nowPast(),
    })
  );
  await assertSucceeds(
    alice.doc(`restaurants/${SHARED_ID}/helpRequests/help_bob_1`).update({
      status: "RESOLVED",
      updatedAt: nowPast(),
    })
  );
  await assertSucceeds(
    alice.doc(`restaurants/${SHARED_ID}/bills/bill_bob_1`).set({
      ownerId: ALICE_UID,
      tableNumber: 4,
      orderIds: ["ord_bob_1"],
      subtotalInr: 330,
      taxInr: 17,
      tipInr: 0,
      grandTotalInr: 347,
      paymentMethod: "CASH",
      paymentStatus: "AWAITING_HOST",
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(
    alice.doc(`restaurants/${SHARED_ID}/bills/bill_bob_1`).update({
      paymentStatus: "PAID",
      updatedAt: nowPast(),
    })
  );
  await assertSucceeds(
    alice.doc(`restaurants/${SHARED_ID}/orders/ord_bob_1`).update({
      billed: true,
      updatedAt: nowPast(),
    })
  );

  // Bob cannot delete Alice's menu item, bill, or order; cannot access Alice's private profile or personal workspace
  await assertFails(bob.doc(`restaurants/${SHARED_ID}/menuItems/item_dosa`).delete());
  await assertFails(bob.doc(`restaurants/${SHARED_ID}/bills/bill_bob_1`).delete());
  await assertSucceeds(
    alice.doc(`restaurants/${SHARED_ID}/orders/ord_alice_1`).set({
      ownerId: ALICE_UID,
      tableNumber: 2,
      guestName: "Alice",
      items: [{ menuItemId: "item_dosa", name: "Masala Dosa", unitPriceInr: 165, quantity: 1 }],
      status: "RECEIVED",
      totalInr: 165,
      billed: false,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertFails(bob.doc(`restaurants/${SHARED_ID}/orders/ord_alice_1`).delete());
  await assertFails(bob.doc(`users/${ALICE_UID}`).get());
  await assertFails(bob.collection(`restaurants/${ALICE_UID}/orders`).get());
});

test("Multi-branch geetha_vesu and geetha_bhatar workspaces enforce auth, ownerId, and delete checks", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = nowPast();

  for (const branchId of ["geetha_vesu", "geetha_bhatar"]) {
    // Unauthenticated reads denied
    await assertFails(unauth.collection(`restaurants/${branchId}/orders`).get());
    await assertFails(unauth.collection(`restaurants/${branchId}/tables`).get());
    await assertFails(unauth.collection(`restaurants/${branchId}/bills`).get());
    await assertFails(unauth.collection(`restaurants/${branchId}/helpRequests`).get());

    // Signed-in customer creates order and help request with their own UID
    await assertSucceeds(
      bob.doc(`restaurants/${branchId}/orders/ord_1`).set({
        ownerId: BOB_UID,
        tableNumber: 2,
        guestName: "Customer",
        guestPhone: "9876543210",
        items: [{ menuItemId: "item_1", name: "Paneer Tikka", unitPriceInr: 240, quantity: 1 }],
        status: "RECEIVED",
        totalInr: 240,
        billed: false,
        createdAt: past,
        updatedAt: past,
      })
    );

    // Forged ownerId is rejected
    await assertFails(
      bob.doc(`restaurants/${branchId}/orders/ord_forged`).set({
        ownerId: ALICE_UID,
        tableNumber: 2,
        guestName: "Spoof",
        items: [{ menuItemId: "item_1", name: "Paneer Tikka", unitPriceInr: 240, quantity: 1 }],
        status: "RECEIVED",
        totalInr: 240,
        billed: false,
        createdAt: past,
        updatedAt: past,
      })
    );

    // Staff/Owner (Alice) can read and advance Bob's order, create & settle a bill, and resolve help
    await assertSucceeds(alice.collection(`restaurants/${branchId}/orders`).get());
    await assertSucceeds(
      alice.doc(`restaurants/${branchId}/orders/ord_1`).update({
        status: "COOKING",
        updatedAt: nowPast(),
      })
    );
    await assertSucceeds(
      bob.doc(`restaurants/${branchId}/helpRequests/help_1`).set({
        ownerId: BOB_UID,
        tableNumber: 2,
        guestName: "Customer",
        topic: "WATER",
        status: "PENDING",
        createdAt: past,
        updatedAt: past,
      })
    );
    await assertSucceeds(
      alice.doc(`restaurants/${branchId}/helpRequests/help_1`).update({
        status: "RESOLVED",
        updatedAt: nowPast(),
      })
    );
    await assertSucceeds(
      alice.doc(`restaurants/${branchId}/bills/bill_1`).set({
        ownerId: ALICE_UID,
        tableNumber: 2,
        orderIds: ["ord_1"],
        subtotalInr: 240,
        taxInr: 12,
        tipInr: 0,
        grandTotalInr: 252,
        paymentMethod: "ONLINE_UPI",
        paymentStatus: "AWAITING_HOST",
        createdAt: past,
        updatedAt: past,
      })
    );

    // Bob cannot delete Alice's records or access Alice's private workspace/profile
    await assertFails(bob.doc(`restaurants/${branchId}/bills/bill_1`).delete());
    await assertFails(alice.doc(`restaurants/${branchId}/orders/ord_1`).delete());
  }

  // Personal workspaces and profiles stay strictly owner-isolated
  await assertFails(bob.doc(`users/${ALICE_UID}`).get());
  await assertFails(bob.collection(`restaurants/${ALICE_UID}/orders`).get());
});
