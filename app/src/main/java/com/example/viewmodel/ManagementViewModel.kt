package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.Employee
import com.example.data.EmployeeLeave
import com.example.data.Expense
import com.example.data.ExpenseCategory
import com.example.data.GeetaManagementRepository
import com.example.data.HelpRequest
import com.example.data.HelpRequestStatus
import com.example.data.HelpTopic
import com.example.data.MenuCategory
import com.example.data.ShiftType
import com.example.data.SpiceLevel
import com.example.data.StaffRole
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ManagementViewModel(
    private val repository: GeetaManagementRepository
) : ViewModel() {

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    val expensesState: StateFlow<DataUiState<List<Expense>>> =
        repository.observeExpenses().asUiState("Failed to load expenses")

    val employeesState: StateFlow<DataUiState<List<Employee>>> =
        repository.observeEmployees().asUiState("Failed to load staff")

    val leavesState: StateFlow<DataUiState<List<EmployeeLeave>>> =
        repository.observeEmployeeLeaves().asUiState("Failed to load leaves")

    val helpRequestsState: StateFlow<DataUiState<List<HelpRequest>>> =
        repository.observeHelpRequests().asUiState("Failed to load help desk requests")

    private fun <T> Flow<T>.asUiState(fallback: String): StateFlow<DataUiState<T>> =
        this.map<T, DataUiState<T>> { DataUiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(DataUiState.Error((firestoreError ?: error).message ?: fallback))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = DataUiState.Loading
            )

    fun clearMessage() {
        _message.value = null
    }

    // --- Menu CRUD ---
    fun saveMenuItem(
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
    ) {
        viewModelScope.launch {
            val result = repository.saveMenuItem(
                existingId = existingId,
                name = name,
                category = category,
                description = description,
                priceInr = priceInr,
                prepMinutes = prepMinutes,
                spiceLevel = spiceLevel,
                jainAvailable = jainAvailable,
                available = available,
                photoKey = photoKey
            )
            result.onSuccess {
                _message.value = if (existingId.isNullOrBlank()) {
                    "Added $name (₹$priceInr) to live menu!"
                } else {
                    "Updated $name (₹$priceInr)!"
                }
            }.onFailure {
                _message.value = it.message ?: "Could not save menu item."
            }
        }
    }

    fun deleteMenuItem(itemId: String, name: String) {
        viewModelScope.launch {
            repository.deleteMenuItem(itemId)
                .onSuccess { _message.value = "Removed $name from menu" }
                .onFailure { _message.value = it.message ?: "Could not remove menu item." }
        }
    }

    // --- Finance / Expenses ---
    fun addExpense(
        title: String,
        category: ExpenseCategory,
        amountInr: Long,
        expenseDate: String,
        notes: String?
    ) {
        viewModelScope.launch {
            repository.addExpense(title, category, amountInr, expenseDate, notes)
                .onSuccess { _message.value = "Recorded expense: $title (₹$amountInr)" }
                .onFailure { _message.value = it.message ?: "Could not add expense." }
        }
    }

    fun deleteExpense(expenseId: String) {
        viewModelScope.launch {
            repository.deleteExpense(expenseId)
                .onSuccess { _message.value = "Expense removed" }
                .onFailure { _message.value = it.message ?: "Could not delete expense." }
        }
    }

    // --- Staff / Salaries / Leaves ---
    fun saveEmployee(
        existingId: String?,
        name: String,
        role: StaffRole,
        shift: ShiftType,
        shiftTiming: String,
        monthlySalaryInr: Long,
        phone: String?,
        salaryPaid: Boolean,
        lastPaidMonth: String?
    ) {
        viewModelScope.launch {
            repository.saveEmployee(
                existingId = existingId,
                name = name,
                role = role,
                shift = shift,
                shiftTiming = shiftTiming,
                monthlySalaryInr = monthlySalaryInr,
                phone = phone,
                salaryPaid = salaryPaid,
                lastPaidMonth = lastPaidMonth
            ).onSuccess {
                _message.value = if (existingId.isNullOrBlank()) {
                    "Added $name to staff roster"
                } else {
                    "Updated $name's profile"
                }
            }.onFailure {
                _message.value = it.message ?: "Could not save employee."
            }
        }
    }

    fun toggleSalaryPaid(
        employee: Employee,
        paid: Boolean,
        netAmountInr: Long,
        recordAsExpense: Boolean
    ) {
        viewModelScope.launch {
            repository.toggleEmployeeSalaryPaid(employee, paid, netAmountInr, recordAsExpense)
                .onSuccess {
                    _message.value = if (paid) {
                        "Marked ${employee.name}'s salary Paid (₹$netAmountInr)"
                    } else {
                        "Marked ${employee.name}'s salary Pending"
                    }
                }
                .onFailure { _message.value = it.message ?: "Could not update salary status." }
        }
    }

    fun deleteEmployee(employeeId: String, name: String) {
        viewModelScope.launch {
            repository.deleteEmployee(employeeId)
                .onSuccess { _message.value = "Removed $name from staff roster" }
                .onFailure { _message.value = it.message ?: "Could not remove employee." }
        }
    }

    fun logEmployeeLeave(
        employee: Employee,
        leaveDate: String,
        reason: String,
        deductionInr: Long
    ) {
        viewModelScope.launch {
            repository.addEmployeeLeave(employee, leaveDate, reason, deductionInr)
                .onSuccess {
                    _message.value = "Logged leave for ${employee.name} on $leaveDate (₹$deductionInr deducted)"
                }
                .onFailure { _message.value = it.message ?: "Could not log leave." }
        }
    }

    fun deleteLeave(leaveId: String) {
        viewModelScope.launch {
            repository.deleteEmployeeLeave(leaveId)
                .onSuccess { _message.value = "Leave entry removed" }
                .onFailure { _message.value = it.message ?: "Could not remove leave entry." }
        }
    }

    // --- Customer Help Desk ---
    fun sendHelpRequest(tableNumber: Int, guestName: String, topic: HelpTopic, message: String?) {
        viewModelScope.launch {
            repository.createHelpRequest(tableNumber, guestName, topic, message)
                .onSuccess { _message.value = "Help request sent to Host for Table $tableNumber!" }
                .onFailure { _message.value = it.message ?: "Could not send help request." }
        }
    }

    fun updateHelpRequestStatus(requestId: String, status: HelpRequestStatus) {
        viewModelScope.launch {
            repository.updateHelpRequestStatus(requestId, status)
                .onSuccess { _message.value = "Help request marked ${status.label}" }
                .onFailure { _message.value = it.message ?: "Could not update help request." }
        }
    }

    companion object {
        fun provideFactory(repository: GeetaManagementRepository): ViewModelProvider.Factory =
            viewModelFactory {
                initializer { ManagementViewModel(repository) }
            }
    }
}
