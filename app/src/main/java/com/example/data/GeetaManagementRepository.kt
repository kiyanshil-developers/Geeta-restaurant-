package com.example.data

import android.content.Context
import com.example.R
import com.example.util.OperationType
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class GeetaManagementRepository(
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
            ?: throw IllegalStateException("Please sign in with Google before managing Geeta Restaurant.")
    }

    private val sharedId: String get() = branch.workspaceId

    private fun restaurantRef() = db.collection("restaurants").document(sharedId)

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

    // --- Live Firestore Streams ---

    fun observeExpenses(): Flow<List<Expense>> = flow {
        val uid = requireUserId()
        val path = "restaurants/$sharedId/expenses"
        emitAll(
            restaurantRef().collection("expenses")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap -> snap.toObjects(Expense::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { e -> logStreamError(e, OperationType.LIST, path, uid); throw e }
        )
    }

    fun observeEmployees(): Flow<List<Employee>> = flow {
        val uid = requireUserId()
        val path = "restaurants/$sharedId/employees"
        emitAll(
            restaurantRef().collection("employees")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snap -> snap.toObjects(Employee::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { e -> logStreamError(e, OperationType.LIST, path, uid); throw e }
        )
    }

    fun observeEmployeeLeaves(): Flow<List<EmployeeLeave>> = flow {
        val uid = requireUserId()
        val path = "restaurants/$sharedId/employeeLeaves"
        emitAll(
            restaurantRef().collection("employeeLeaves")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap -> snap.toObjects(EmployeeLeave::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { e -> logStreamError(e, OperationType.LIST, path, uid); throw e }
        )
    }

    fun observeHelpRequests(): Flow<List<HelpRequest>> = flow {
        val uid = requireUserId()
        val path = "restaurants/$sharedId/helpRequests"
        emitAll(
            restaurantRef().collection("helpRequests")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap -> snap.toObjects(HelpRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { e -> logStreamError(e, OperationType.LIST, path, uid); throw e }
        )
    }

    // --- Menu Manager (Host Add / Edit / Price Update / Delete) ---

    suspend fun saveMenuItem(
        existingId: String?,
        name: String,
        category: MenuCategory,
        description: String,
        priceInr: Long,
        prepMinutes: Long,
        spiceLevel: SpiceLevel,
        jainAvailable: Boolean,
        available: Boolean,
        photoKey: String
    ): Result<String> {
        var path = "restaurants/unauthenticated/menuItems"
        return try {
            val uid = requireUserId()
            val safeName = name.trim().take(80)
            require(safeName.isNotEmpty()) { "Dish name is required." }
            val safeDesc = description.trim().ifEmpty { "Freshly prepared pure-veg dish from Geeta Restaurant." }.take(240)
            val safePrice = priceInr.coerceIn(1L, 10000L)
            val safePrep = prepMinutes.coerceIn(1L, 180L)
            val safePhoto = photoKey.trim().ifEmpty { "hero" }.take(64)

            val col = restaurantRef().collection("menuItems")
            if (existingId.isNullOrBlank()) {
                val slug = safeName.lowercase(Locale.US)
                    .replace(Regex("[^a-z0-9]+"), "_")
                    .trim('_')
                    .take(40)
                    .ifEmpty { "dish" }
                val docId = "${slug}_${System.currentTimeMillis() % 100000}"
                val ref = col.document(docId)
                path = ref.path
                ref.set(
                    mapOf(
                        "ownerId" to uid,
                        "name" to safeName,
                        "category" to category.name,
                        "description" to safeDesc,
                        "priceInr" to safePrice,
                        "prepMinutes" to safePrep,
                        "spiceLevel" to spiceLevel.name,
                        "jainAvailable" to jainAvailable,
                        "available" to available,
                        "photoKey" to safePhoto,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                Result.success(docId)
            } else {
                val ref = col.document(existingId)
                path = ref.path
                ref.update(
                    mapOf(
                        "name" to safeName,
                        "category" to category.name,
                        "description" to safeDesc,
                        "priceInr" to safePrice,
                        "prepMinutes" to safePrep,
                        "spiceLevel" to spiceLevel.name,
                        "jainAvailable" to jainAvailable,
                        "available" to available,
                        "photoKey" to safePhoto,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                Result.success(existingId)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (existingId.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMenuItem(itemId: String): Result<Unit> {
        var path = "restaurants/unauthenticated/menuItems/$itemId"
        return try {
            val uid = requireUserId()
            val ref = restaurantRef().collection("menuItems").document(itemId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Expenditures (Host Finance) ---

    suspend fun addExpense(
        title: String,
        category: ExpenseCategory,
        amountInr: Long,
        expenseDate: String,
        notes: String?
    ): Result<String> {
        var path = "restaurants/unauthenticated/expenses"
        return try {
            val uid = requireUserId()
            val safeTitle = title.trim().take(80)
            require(safeTitle.isNotEmpty()) { "Expense title is required." }
            val safeAmount = amountInr.coerceIn(1L, 10_000_000L)
            val safeDate = normalizeDateOrToday(expenseDate)
            val safeNotes = notes?.trim()?.take(240)?.takeIf { it.isNotEmpty() }

            val ref = restaurantRef().collection("expenses").document()
            path = ref.path
            val data = buildMap<String, Any> {
                put("ownerId", uid)
                put("title", safeTitle)
                put("category", category.name)
                put("amountInr", safeAmount)
                put("expenseDate", safeDate)
                if (safeNotes != null) put("notes", safeNotes)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            ref.set(data).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteExpense(expenseId: String): Result<Unit> {
        var path = "restaurants/unauthenticated/expenses/$expenseId"
        return try {
            val uid = requireUserId()
            val ref = restaurantRef().collection("expenses").document(expenseId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Staff, Shifts, Salaries & Leaves ---

    suspend fun saveEmployee(
        existingId: String?,
        name: String,
        role: StaffRole,
        shift: ShiftType,
        shiftTiming: String,
        monthlySalaryInr: Long,
        phone: String?,
        salaryPaid: Boolean,
        lastPaidMonth: String?
    ): Result<String> {
        var path = "restaurants/unauthenticated/employees"
        return try {
            val uid = requireUserId()
            val safeName = name.trim().take(80)
            require(safeName.isNotEmpty()) { "Employee name is required." }
            val safeTiming = shiftTiming.trim().ifEmpty { shift.defaultTiming }.take(40)
            val safeSalary = monthlySalaryInr.coerceIn(0L, 1_000_000L)
            val safePhone = phone?.trim()?.take(20)?.takeIf { it.isNotEmpty() }
            val safeMonth = lastPaidMonth?.trim()?.take(16)?.takeIf { it.isNotEmpty() }
                ?: if (salaryPaid) currentMonthKey() else null

            val col = restaurantRef().collection("employees")
            if (existingId.isNullOrBlank()) {
                val ref = col.document()
                path = ref.path
                val data = buildMap<String, Any> {
                    put("ownerId", uid)
                    put("name", safeName)
                    put("role", role.name)
                    put("shift", shift.name)
                    put("shiftTiming", safeTiming)
                    put("monthlySalaryInr", safeSalary)
                    if (safePhone != null) put("phone", safePhone)
                    put("salaryPaid", salaryPaid)
                    if (safeMonth != null) put("lastPaidMonth", safeMonth)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                ref.set(data).await()
                Result.success(ref.id)
            } else {
                val ref = col.document(existingId)
                path = ref.path
                ref.update(
                    mapOf(
                        "name" to safeName,
                        "role" to role.name,
                        "shift" to shift.name,
                        "shiftTiming" to safeTiming,
                        "monthlySalaryInr" to safeSalary,
                        "phone" to (safePhone ?: ""),
                        "salaryPaid" to salaryPaid,
                        "lastPaidMonth" to (safeMonth ?: ""),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                Result.success(existingId)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (existingId.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleEmployeeSalaryPaid(
        employee: Employee,
        paid: Boolean,
        netAmountInr: Long,
        recordAsExpense: Boolean
    ): Result<Unit> {
        var path = "restaurants/unauthenticated/employees/${employee.id}"
        return try {
            val uid = requireUserId()
            val empRef = restaurantRef().collection("employees").document(employee.id)
            path = empRef.path
            val monthKey = if (paid) currentMonthKey() else ""

            val batch = db.batch()
            batch.update(
                empRef,
                mapOf(
                    "salaryPaid" to paid,
                    "lastPaidMonth" to monthKey,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (paid && recordAsExpense && netAmountInr > 0L) {
                val expRef = restaurantRef().collection("expenses").document()
                batch.set(
                    expRef,
                    mapOf(
                        "ownerId" to uid,
                        "title" to "Salary: ${employee.name}".take(80),
                        "category" to ExpenseCategory.SALARY.name,
                        "amountInr" to netAmountInr.coerceIn(1L, 10_000_000L),
                        "expenseDate" to currentDateString(),
                        "notes" to "Role: ${StaffRole.safeValueOf(employee.role).label} • Month: $monthKey",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteEmployee(employeeId: String): Result<Unit> {
        var path = "restaurants/unauthenticated/employees/$employeeId"
        return try {
            val uid = requireUserId()
            val ref = restaurantRef().collection("employees").document(employeeId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun addEmployeeLeave(
        employee: Employee,
        leaveDate: String,
        reason: String,
        deductionInr: Long
    ): Result<String> {
        var path = "restaurants/unauthenticated/employeeLeaves"
        return try {
            val uid = requireUserId()
            val safeDate = normalizeDateOrToday(leaveDate)
            val safeReason = reason.trim().ifEmpty { "Personal Leave" }.take(160)
            val safeDeduction = deductionInr.coerceIn(0L, 100_000L)

            val ref = restaurantRef().collection("employeeLeaves").document()
            path = ref.path
            ref.set(
                mapOf(
                    "ownerId" to uid,
                    "employeeId" to employee.id,
                    "employeeName" to employee.name.take(80),
                    "leaveDate" to safeDate,
                    "reason" to safeReason,
                    "deductionInr" to safeDeduction,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteEmployeeLeave(leaveId: String): Result<Unit> {
        var path = "restaurants/unauthenticated/employeeLeaves/$leaveId"
        return try {
            val uid = requireUserId()
            val ref = restaurantRef().collection("employeeLeaves").document(leaveId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Customer Help Desk ---

    suspend fun createHelpRequest(
        tableNumber: Int,
        guestName: String,
        topic: HelpTopic,
        message: String?
    ): Result<String> {
        var path = "restaurants/unauthenticated/helpRequests"
        return try {
            val uid = requireUserId()
            require(tableNumber in 1..12) { "Table number must be between 1 and 12." }
            val safeGuest = guestName.trim().ifEmpty { "Guest" }.take(80)
            val safeMsg = message?.trim()?.take(240)?.takeIf { it.isNotEmpty() }

            val ref = restaurantRef().collection("helpRequests").document()
            path = ref.path
            val data = buildMap<String, Any> {
                put("ownerId", uid)
                put("tableNumber", tableNumber.toLong())
                put("guestName", safeGuest)
                put("topic", topic.name)
                if (safeMsg != null) put("message", safeMsg)
                put("status", HelpRequestStatus.PENDING.name)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            ref.set(data).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateHelpRequestStatus(requestId: String, status: HelpRequestStatus): Result<Unit> {
        var path = "restaurants/unauthenticated/helpRequests/$requestId"
        return try {
            val uid = requireUserId()
            val ref = restaurantRef().collection("helpRequests").document(requestId)
            path = ref.path
            ref.update(
                mapOf(
                    "status" to status.name,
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

    companion object {
        private val DATE_REGEX = Regex("^\\d{4}-\\d{2}-\\d{2}$")

        fun currentDateString(): String =
            SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

        fun currentMonthKey(): String =
            SimpleDateFormat("yyyy-MM", Locale.US).format(Date())

        fun currentYearKey(): String =
            SimpleDateFormat("yyyy", Locale.US).format(Date())

        fun normalizeDateOrToday(raw: String?): String {
            val trimmed = raw?.trim().orEmpty()
            return if (DATE_REGEX.matches(trimmed)) trimmed else currentDateString()
        }
    }
}
