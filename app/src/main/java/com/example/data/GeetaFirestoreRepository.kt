package com.example.data

import android.content.Context
import com.example.R
import com.example.util.OperationType
import com.example.util.QrCodeUtils
import com.example.util.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.math.roundToLong

class GeetaFirestoreRepository(
    private val db: FirebaseFirestore,
    val branch: RestaurantBranch = RestaurantBranch.VESU
) {

    constructor(
        context: Context,
        branch: RestaurantBranch = RestaurantBranch.VESU
    ) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        branch = branch
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google before accessing Geeta Restaurant.")
    }

    val branchWorkspaceId: String get() = branch.workspaceId

    private fun restaurantRef() = db.collection("restaurants").document(branchWorkspaceId)

    fun observeProfile(): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamError(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    fun observeMenuItems(): Flow<List<MenuItem>> = flow {
        val uid = requireUserId()
        val path = "restaurants/$branchWorkspaceId/menuItems"
        emitAll(
            restaurantRef().collection("menuItems")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(MenuItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeTables(): Flow<List<DiningTable>> = flow {
        val uid = requireUserId()
        val path = "restaurants/$branchWorkspaceId/tables"
        emitAll(
            restaurantRef().collection("tables")
                .orderBy("tableNumber", Query.Direction.ASCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(DiningTable::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeOrders(): Flow<List<Order>> = flow {
        val uid = requireUserId()
        val path = "restaurants/$branchWorkspaceId/orders"
        emitAll(
            restaurantRef().collection("orders")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Order::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeBills(): Flow<List<Bill>> = flow {
        val uid = requireUserId()
        val path = "restaurants/$branchWorkspaceId/bills"
        emitAll(
            restaurantRef().collection("bills")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Bill::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    private fun logStreamError(error: Throwable, op: OperationType, path: String, uid: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val toLog = firestoreError ?: (error as? Exception)
        if (toLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(toLog, op, path)
        }
    }

    suspend fun ensureWorkspaceSeeded(displayName: String): Result<Unit> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val safeName = displayName.trim().ifEmpty { "Guest" }.take(80)
            path = "users/$uid"
            val userDoc = db.collection("users").document(uid).get().await()
            if (!userDoc.exists()) {
                db.collection("users").document(uid).set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to safeName,
                        "preferredRole" to UserRole.CUSTOMER.name,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            path = "restaurants/$branchWorkspaceId/menuItems"
            val menuSnap = restaurantRef().collection("menuItems").limit(1).get().await()
            if (menuSnap.isEmpty) {
                val batch = db.batch()
                SeedMenuData.items.forEach { item ->
                    val ref = restaurantRef().collection("menuItems").document(item.id)
                    batch.set(
                        ref,
                        mapOf(
                            "ownerId" to uid,
                            "name" to item.name.take(80),
                            "category" to item.category,
                            "description" to item.description.take(240),
                            "priceInr" to item.priceInr,
                            "prepMinutes" to item.prepMinutes,
                            "spiceLevel" to item.spiceLevel,
                            "jainAvailable" to item.jainAvailable,
                            "available" to item.available,
                            "photoKey" to item.photoKey.take(64),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            }

            path = "restaurants/$branchWorkspaceId/tables"
            val tableSnap = restaurantRef().collection("tables").limit(1).get().await()
            if (tableSnap.isEmpty) {
                val batch = db.batch()
                for (num in 1..12) {
                    val seats = when {
                        num <= 4 -> 2L
                        num <= 8 -> 4L
                        else -> 6L
                    }
                    val ref = restaurantRef().collection("tables").document("table_$num")
                    batch.set(
                        ref,
                        mapOf(
                            "ownerId" to uid,
                            "tableNumber" to num.toLong(),
                            "seats" to seats,
                            "status" to TableStatus.AVAILABLE.name,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePreferredRole(role: UserRole): Result<Unit> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            db.collection("users").document(uid).update(
                mapOf(
                    "preferredRole" to role.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun bookOrSeatTable(
        tableNumber: Int,
        guestName: String,
        guestPhone: String? = null
    ): Result<Unit> {
        var path = "restaurants/unauthenticated/tables/table_$tableNumber"
        return try {
            val uid = requireUserId()
            require(tableNumber in 1..12) { "Table number must be between 1 and 12." }
            val safeGuest = guestName.trim().ifEmpty { "Walk-in Guest" }.take(80)
            val safePhone = guestPhone?.trim()?.replace(Regex("\\s+"), " ")?.take(20).orEmpty()
            val ref = restaurantRef().collection("tables").document("table_$tableNumber")
            path = ref.path
            ref.update(
                mapOf(
                    "status" to TableStatus.ACTIVE.name,
                    "guestName" to safeGuest,
                    "guestPhone" to safePhone,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun releaseTable(tableNumber: Int): Result<Unit> {
        var path = "restaurants/unauthenticated/tables/table_$tableNumber"
        return try {
            val uid = requireUserId()
            require(tableNumber in 1..12) { "Table number must be between 1 and 12." }
            val ref = restaurantRef().collection("tables").document("table_$tableNumber")
            path = ref.path
            ref.update(
                mapOf(
                    "status" to TableStatus.AVAILABLE.name,
                    "guestName" to "",
                    "guestPhone" to "",
                    "currentBillId" to "",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun placeOrder(
        tableNumber: Int,
        guestName: String,
        cartLines: List<CartLine>,
        notes: String?,
        guestPhone: String? = null
    ): Result<String> {
        var path = "restaurants/unauthenticated/orders"
        return try {
            val uid = requireUserId()
            require(tableNumber in 1..12) { "Table number must be between 1 and 12." }
            require(cartLines.isNotEmpty()) { "Cart cannot be empty." }

            val safeGuest = guestName.trim().ifEmpty { "Guest" }.take(80)
            val safePhone = guestPhone?.trim()?.replace(Regex("\\s+"), " ")?.take(20)?.takeIf { it.isNotEmpty() }
            val safeNotes = notes?.trim()?.take(240)?.takeIf { it.isNotEmpty() }
            val itemsPayload = cartLines.take(30).map { line ->
                mapOf(
                    "menuItemId" to line.item.id,
                    "name" to line.item.name.take(80),
                    "unitPriceInr" to line.item.priceInr,
                    "quantity" to line.quantity.toLong(),
                    "spiceNote" to line.spiceNote.take(40),
                    "jainRequested" to line.jainRequested
                )
            }
            val total = cartLines.take(30).sumOf { it.lineTotalInr }.coerceAtLeast(1L)

            val orderRef = restaurantRef().collection("orders").document()
            val tableRef = restaurantRef().collection("tables").document("table_$tableNumber")
            path = orderRef.path

            val orderMap = buildMap<String, Any> {
                put("ownerId", uid)
                put("tableNumber", tableNumber.toLong())
                put("guestName", safeGuest)
                if (safePhone != null) put("guestPhone", safePhone)
                put("items", itemsPayload)
                put("status", OrderStatus.RECEIVED.name)
                put("totalInr", total)
                put("billed", false)
                if (safeNotes != null) put("notes", safeNotes)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }

            val tableUpdateMap = buildMap<String, Any> {
                put("status", TableStatus.ACTIVE.name)
                put("guestName", safeGuest)
                if (safePhone != null) put("guestPhone", safePhone)
                put("updatedAt", FieldValue.serverTimestamp())
            }

            val batch = db.batch()
            batch.set(orderRef, orderMap)
            batch.update(tableRef, tableUpdateMap)
            batch.commit().await()
            Result.success(orderRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun advanceOrderStatus(orderId: String, nextStatus: OrderStatus): Result<Unit> {
        var path = "restaurants/unauthenticated/orders/$orderId"
        return try {
            val uid = requireUserId()
            require(orderId.isNotBlank()) { "Order ID cannot be blank." }
            val ref = restaurantRef().collection("orders").document(orderId)
            path = ref.path
            ref.update(
                mapOf(
                    "status" to nextStatus.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun requestTableBill(
        tableNumber: Int,
        unbilledOrders: List<Order>,
        tipInr: Long,
        paymentMethod: PaymentMethod
    ): Result<Bill> {
        var path = "restaurants/unauthenticated/bills"
        return try {
            val uid = requireUserId()
            require(tableNumber in 1..12) { "Table number must be between 1 and 12." }
            require(unbilledOrders.isNotEmpty()) { "No unbilled orders for Table $tableNumber." }

            val subtotal = unbilledOrders.sumOf { it.totalInr }
            val tax = (subtotal * 0.05).roundToLong() // 2.5% CGST + 2.5% SGST
            val safeTip = tipInr.coerceIn(0L, 50000L)
            val grandTotal = subtotal + tax + safeTip
            val upiUri = if (paymentMethod == PaymentMethod.ONLINE_UPI) {
                QrCodeUtils.buildUpiPaymentUri(grandTotal.toInt(), tableNumber)
            } else {
                null
            }

            val billRef = restaurantRef().collection("bills").document()
            val tableRef = restaurantRef().collection("tables").document("table_$tableNumber")
            path = billRef.path

            val orderIds = unbilledOrders.map { it.id }.filter { it.isNotBlank() }.take(50)
            val paymentStatus = if (paymentMethod == PaymentMethod.PENDING) {
                PaymentStatus.OPEN
            } else {
                PaymentStatus.AWAITING_HOST
            }

            val payload = buildMap<String, Any> {
                put("ownerId", uid)
                put("tableNumber", tableNumber.toLong())
                put("orderIds", orderIds)
                put("subtotalInr", subtotal)
                put("taxInr", tax)
                put("tipInr", safeTip)
                put("grandTotalInr", grandTotal)
                put("paymentMethod", paymentMethod.name)
                put("paymentStatus", paymentStatus.name)
                if (upiUri != null) put("upiUri", upiUri)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }

            val batch = db.batch()
            batch.set(billRef, payload)
            batch.update(
                tableRef,
                mapOf(
                    "status" to TableStatus.BILL_REQUESTED.name,
                    "currentBillId" to billRef.id,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            orderIds.forEach { oid ->
                batch.update(
                    restaurantRef().collection("orders").document(oid),
                    mapOf(
                        "billed" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()

            Result.success(
                Bill(
                    id = billRef.id,
                    ownerId = uid,
                    tableNumber = tableNumber.toLong(),
                    orderIds = orderIds,
                    subtotalInr = subtotal,
                    taxInr = tax,
                    tipInr = safeTip,
                    grandTotalInr = grandTotal,
                    paymentMethod = paymentMethod.name,
                    paymentStatus = paymentStatus.name,
                    upiUri = upiUri
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateBillPaymentMethod(
        bill: Bill,
        method: PaymentMethod,
        tipInr: Long
    ): Result<Bill> {
        var path = "restaurants/unauthenticated/bills/${bill.id}"
        return try {
            val uid = requireUserId()
            require(bill.id.isNotBlank()) { "Bill ID cannot be blank." }
            val safeTip = tipInr.coerceIn(0L, 50000L)
            val grandTotal = bill.subtotalInr + bill.taxInr + safeTip
            val upiUri = if (method == PaymentMethod.ONLINE_UPI) {
                QrCodeUtils.buildUpiPaymentUri(grandTotal.toInt(), bill.tableNumber.toInt())
            } else {
                ""
            }
            val ref = restaurantRef().collection("bills").document(bill.id)
            path = ref.path
            ref.update(
                mapOf(
                    "tipInr" to safeTip,
                    "grandTotalInr" to grandTotal,
                    "paymentMethod" to method.name,
                    "paymentStatus" to PaymentStatus.AWAITING_HOST.name,
                    "upiUri" to upiUri,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(
                bill.copy(
                    tipInr = safeTip,
                    grandTotalInr = grandTotal,
                    paymentMethod = method.name,
                    paymentStatus = PaymentStatus.AWAITING_HOST.name,
                    upiUri = upiUri.ifBlank { null }
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun confirmBillPaidAndResetTable(bill: Bill): Result<Unit> {
        var path = "restaurants/unauthenticated/bills/${bill.id}"
        return try {
            val uid = requireUserId()
            val billRef = restaurantRef().collection("bills").document(bill.id)
            val tableRef = restaurantRef().collection("tables").document("table_${bill.tableNumber}")
            path = billRef.path

            val batch = db.batch()
            batch.update(
                billRef,
                mapOf(
                    "paymentStatus" to PaymentStatus.PAID.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                tableRef,
                mapOf(
                    "status" to TableStatus.AVAILABLE.name,
                    "guestName" to "",
                    "guestPhone" to "",
                    "currentBillId" to "",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}
