package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.Bill
import com.example.data.CartLine
import com.example.data.DiningTable
import com.example.data.GeetaFirestoreRepository
import com.example.data.MenuItem
import com.example.data.Order
import com.example.data.OrderStatus
import com.example.data.PaymentMethod
import com.example.data.TableStatus
import com.example.data.UserProfile
import com.example.data.UserRole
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
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface DataUiState<out T> {
    data object Loading : DataUiState<Nothing>
    data class Success<T>(val data: T) : DataUiState<T>
    data class Error(val message: String) : DataUiState<Nothing>
}

class RestaurantViewModel(
    private val repository: GeetaFirestoreRepository,
    val currentUserId: String,
    val userDisplayName: String,
    initialTableNumber: Int?
) : ViewModel() {

    private val _activePortal = MutableStateFlow<UserRole?>(null)
    val activePortal: StateFlow<UserRole?> = _activePortal.asStateFlow()

    private val _selectedRole = MutableStateFlow(UserRole.CUSTOMER)
    val selectedRole: StateFlow<UserRole> = _selectedRole.asStateFlow()

    private val _activeGuestName = MutableStateFlow(userDisplayName.ifBlank { "Guest" })
    val activeGuestName: StateFlow<String> = _activeGuestName.asStateFlow()

    private val _activeCustomerEmail = MutableStateFlow<String?>(null)
    val activeCustomerEmail: StateFlow<String?> = _activeCustomerEmail.asStateFlow()

    private val _activeCustomerPhone = MutableStateFlow<String?>(null)
    val activeCustomerPhone: StateFlow<String?> = _activeCustomerPhone.asStateFlow()

    private val _activeTableNumber = MutableStateFlow(initialTableNumber?.takeIf { it in 1..12 } ?: 1)
    val activeTableNumber: StateFlow<Int> = _activeTableNumber.asStateFlow()

    private val _cartLines = MutableStateFlow<List<CartLine>>(emptyList())
    val cartLines: StateFlow<List<CartLine>> = _cartLines.asStateFlow()

    private val _tableOrderNote = MutableStateFlow("")
    val tableOrderNote: StateFlow<String> = _tableOrderNote.asStateFlow()

    private val _isSubmittingOrder = MutableStateFlow(false)
    val isSubmittingOrder: StateFlow<Boolean> = _isSubmittingOrder.asStateFlow()

    private val _isSeedingWorkspace = MutableStateFlow(true)
    val isSeedingWorkspace: StateFlow<Boolean> = _isSeedingWorkspace.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _errorBanner = MutableStateFlow<String?>(null)
    val errorBanner: StateFlow<String?> = _errorBanner.asStateFlow()

    private val _activeBillDialog = MutableStateFlow<Bill?>(null)
    val activeBillDialog: StateFlow<Bill?> = _activeBillDialog.asStateFlow()

    private val _lastPlacedOrderId = MutableStateFlow<String?>(null)
    val lastPlacedOrderId: StateFlow<String?> = _lastPlacedOrderId.asStateFlow()

    val profileState: StateFlow<DataUiState<UserProfile?>> =
        repository.observeProfile().asUiState("Failed to load profile")

    val menuState: StateFlow<DataUiState<List<MenuItem>>> =
        repository.observeMenuItems().asUiState("Failed to load menu")

    val tablesState: StateFlow<DataUiState<List<DiningTable>>> =
        repository.observeTables().asUiState("Failed to load tables")

    val ordersState: StateFlow<DataUiState<List<Order>>> =
        repository.observeOrders().asUiState("Failed to load orders")

    val billsState: StateFlow<DataUiState<List<Bill>>> =
        repository.observeBills().asUiState("Failed to load bills")

    private fun <T> Flow<T>.asUiState(fallbackError: String): StateFlow<DataUiState<T>> =
        this.map<T, DataUiState<T>> { DataUiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                emit(DataUiState.Error(root.message ?: fallbackError))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = DataUiState.Loading
            )

    init {
        viewModelScope.launch {
            _isSeedingWorkspace.value = true
            val result = repository.ensureWorkspaceSeeded(userDisplayName)
            result.onFailure { err ->
                _errorBanner.value = err.message ?: "Unable to initialize restaurant workspace."
            }
            _isSeedingWorkspace.value = false
        }
    }

    fun unlockPortal(
        role: UserRole,
        displayName: String,
        customerEmail: String?,
        customerPhone: String? = null,
        tableNumber: Int
    ) {
        val safePhone = customerPhone?.trim()?.replace(Regex("\\s+"), " ")?.take(20)?.takeIf { it.isNotEmpty() }
        _activePortal.value = role
        _selectedRole.value = role
        _activeGuestName.value = displayName.trim().ifBlank { "Guest" }.take(80)
        _activeCustomerEmail.value = customerEmail
        _activeCustomerPhone.value = if (role == UserRole.CUSTOMER) safePhone else null
        if (role == UserRole.CUSTOMER && tableNumber in 1..12) {
            _activeTableNumber.value = tableNumber
            viewModelScope.launch {
                val result = repository.bookOrSeatTable(tableNumber, _activeGuestName.value, safePhone)
                result.onSuccess {
                    _statusBanner.value = "Table $tableNumber booked live for ${_activeGuestName.value}!"
                }.onFailure { err ->
                    _errorBanner.value = err.message ?: "Could not mark Table $tableNumber booked."
                }
            }
        }
        viewModelScope.launch {
            repository.updatePreferredRole(role)
        }
    }

    fun lockPortal() {
        _activePortal.value = null
        _activeCustomerPhone.value = null
        _cartLines.value = emptyList()
    }

    fun selectRole(role: UserRole) {
        _selectedRole.value = role
        viewModelScope.launch {
            repository.updatePreferredRole(role)
        }
    }

    fun selectTable(tableNumber: Int, bookLiveForCustomer: Boolean = false) {
        if (tableNumber in 1..12) {
            _activeTableNumber.value = tableNumber
            if (bookLiveForCustomer) {
                viewModelScope.launch {
                    val result = repository.bookOrSeatTable(
                        tableNumber = tableNumber,
                        guestName = _activeGuestName.value,
                        guestPhone = _activeCustomerPhone.value
                    )
                    result.onSuccess {
                        _statusBanner.value = "Table $tableNumber booked live for ${_activeGuestName.value}!"
                    }.onFailure { err ->
                        _errorBanner.value = err.message ?: "Unable to book Table $tableNumber."
                    }
                }
            } else {
                _statusBanner.value = "Switched to Table $tableNumber"
            }
        }
    }

    fun bookTableAsHost(tableNumber: Int, guestName: String, guestPhone: String? = null) {
        viewModelScope.launch {
            val result = repository.bookOrSeatTable(tableNumber, guestName, guestPhone)
            result.onSuccess {
                _statusBanner.value = "Table $tableNumber marked Booked for ${guestName.ifBlank { "Walk-in Guest" }}"
            }.onFailure { err ->
                _errorBanner.value = err.message ?: "Could not book Table $tableNumber."
            }
        }
    }

    fun releaseTableAsHost(tableNumber: Int) {
        viewModelScope.launch {
            val result = repository.releaseTable(tableNumber)
            result.onSuccess {
                _statusBanner.value = "Table $tableNumber is now Available"
            }.onFailure { err ->
                _errorBanner.value = err.message ?: "Could not free Table $tableNumber."
            }
        }
    }

    fun updateTableOrderNote(note: String) {
        _tableOrderNote.value = note.take(240)
    }

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    fun clearErrorBanner() {
        _errorBanner.value = null
    }

    fun dismissBillDialog() {
        _activeBillDialog.value = null
    }

    fun clearLastPlacedOrder() {
        _lastPlacedOrderId.value = null
    }

    fun addToCart(item: MenuItem, quantity: Int = 1, spiceNote: String, jainRequested: Boolean) {
        if (quantity <= 0) return
        _cartLines.update { current ->
            val idx = current.indexOfFirst {
                it.item.id == item.id &&
                    it.spiceNote == spiceNote &&
                    it.jainRequested == jainRequested
            }
            if (idx >= 0) {
                current.toMutableList().apply {
                    this[idx] = this[idx].copy(quantity = (this[idx].quantity + quantity).coerceAtMost(20))
                }
            } else {
                current + CartLine(
                    item = item,
                    quantity = quantity.coerceAtMost(20),
                    spiceNote = spiceNote,
                    jainRequested = jainRequested
                )
            }
        }
        _statusBanner.value = "Added ${item.name} to Table ${_activeTableNumber.value} cart"
    }

    fun updateCartQuantity(line: CartLine, delta: Int) {
        _cartLines.update { current ->
            current.mapNotNull { entry ->
                if (entry == line) {
                    val nextQty = entry.quantity + delta
                    if (nextQty <= 0) null else entry.copy(quantity = nextQty.coerceAtMost(20))
                } else {
                    entry
                }
            }
        }
    }

    fun clearCart() {
        _cartLines.value = emptyList()
    }

    fun placeOrder() {
        val lines = _cartLines.value
        if (lines.isEmpty()) {
            _errorBanner.value = "Add at least one dish before placing your order."
            return
        }
        val table = _activeTableNumber.value
        val note = _tableOrderNote.value
        viewModelScope.launch {
            _isSubmittingOrder.value = true
            val result = repository.placeOrder(
                tableNumber = table,
                guestName = _activeGuestName.value,
                cartLines = lines,
                notes = note,
                guestPhone = _activeCustomerPhone.value
            )
            result.onSuccess { orderId ->
                _cartLines.value = emptyList()
                _tableOrderNote.value = ""
                _lastPlacedOrderId.value = orderId
                _statusBanner.value = "Order received for Table $table! Sent straight to the kitchen."
            }.onFailure { err ->
                _errorBanner.value = err.message ?: "Could not place order. Please try again."
            }
            _isSubmittingOrder.value = false
        }
    }

    fun advanceOrderStatus(order: Order, nextStatus: OrderStatus) {
        viewModelScope.launch {
            val result = repository.advanceOrderStatus(order.id, nextStatus)
            result.onSuccess {
                _statusBanner.value = "Table ${order.tableNumber} order marked ${nextStatus.label}"
            }.onFailure { err ->
                _errorBanner.value = err.message ?: "Could not update order status."
            }
        }
    }

    fun requestEndDinnerAndBill(
        tableNumber: Int,
        unbilledOrders: List<Order>,
        tipInr: Long = 0L,
        paymentMethod: PaymentMethod = PaymentMethod.PENDING
    ) {
        if (unbilledOrders.isEmpty()) {
            _errorBanner.value = "No active unbilled orders for Table $tableNumber yet."
            return
        }
        viewModelScope.launch {
            val result = repository.requestTableBill(tableNumber, unbilledOrders, tipInr, paymentMethod)
            result.onSuccess { bill ->
                _activeBillDialog.value = bill
                _statusBanner.value = "Bill prepared for Table $tableNumber"
            }.onFailure { err ->
                _errorBanner.value = err.message ?: "Unable to generate table bill."
            }
        }
    }

    fun openExistingBill(bill: Bill) {
        _activeBillDialog.value = bill
    }

    fun selectBillPaymentMethod(bill: Bill, method: PaymentMethod, tipInr: Long) {
        viewModelScope.launch {
            val result = repository.updateBillPaymentMethod(bill, method, tipInr)
            result.onSuccess { updated ->
                _activeBillDialog.value = updated
                _statusBanner.value = when (method) {
                    PaymentMethod.ONLINE_UPI -> "Scan the UPI QR code to pay ₹${updated.grandTotalInr}"
                    PaymentMethod.CASH -> "Host notified for Cash collection of ₹${updated.grandTotalInr}"
                    PaymentMethod.PENDING -> "Payment updated"
                }
            }.onFailure { err ->
                _errorBanner.value = err.message ?: "Could not update payment option."
            }
        }
    }

    fun confirmBillPaid(bill: Bill) {
        viewModelScope.launch {
            val result = repository.confirmBillPaidAndResetTable(bill)
            result.onSuccess {
                if (_activeBillDialog.value?.id == bill.id) {
                    _activeBillDialog.value = null
                }
                _statusBanner.value = "Table ${bill.tableNumber} bill settled & table is now Available!"
            }.onFailure { err ->
                _errorBanner.value = err.message ?: "Could not settle bill."
            }
        }
    }

    fun findTableStatus(tables: List<DiningTable>, tableNumber: Int): TableStatus {
        val table = tables.firstOrNull { it.tableNumber.toInt() == tableNumber }
        return TableStatus.safeValueOf(table?.status)
    }

    companion object {
        fun provideFactory(
            repository: GeetaFirestoreRepository,
            currentUserId: String,
            userDisplayName: String,
            initialTableNumber: Int?
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                RestaurantViewModel(repository, currentUserId, userDisplayName, initialTableNumber)
            }
        }
    }
}
