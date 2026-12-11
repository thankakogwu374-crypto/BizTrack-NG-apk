package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.dao.SaleWithItems
import com.example.data.local.entity.CustomerEntity
import com.example.data.local.entity.ExpenseCategory
import com.example.data.local.entity.ExpenseEntity
import com.example.data.local.entity.PaymentEntity
import com.example.data.local.entity.PaymentMethod
import com.example.data.local.entity.ProductEntity
import com.example.data.local.entity.SalePaymentMode
import com.example.data.local.entity.StockMovementEntity
import com.example.data.local.entity.StockMovementType
import com.example.data.repository.BizTrackRepository
import com.example.data.repository.CartLineRequest
import com.example.data.repository.DeleteCustomerResult
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

data class CartItemUi(
    val product: ProductEntity,
    val quantity: Int
) {
    val lineTotalKobo: Long get() = product.sellingPriceKobo * quantity.toLong()
}

data class SalesUiState(
    val activeProducts: List<ProductEntity> = emptyList(),
    val customers: List<CustomerEntity> = emptyList(),
    val salesHistory: List<SaleWithItems> = emptyList(),
    val cartItems: List<CartItemUi> = emptyList(),
    val searchQuery: String = "",
    val subtotalKobo: Long = 0L,
    val discountKobo: Long = 0L,
    val netTotalKobo: Long = 0L,
    val completedSaleReceipt: SaleWithItems? = null,
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null
)

class SalesViewModel(private val repository: BizTrackRepository) : ViewModel() {

    private val _cartMap = MutableStateFlow<Map<Long, Int>>(emptyMap())
    private val _searchQuery = MutableStateFlow("")
    private val _discountKobo = MutableStateFlow(0L)
    private val _isSubmitting = MutableStateFlow(false)
    private val _errorMessage = MutableStateFlow<String?>(null)
    private val _completedSaleId = MutableStateFlow<Long?>(null)

    private var currentCheckoutKey: String = UUID.randomUUID().toString()

    @OptIn(ExperimentalCoroutinesApi::class)
    private val completedSaleFlow = _completedSaleId.flatMapLatest { id ->
        if (id == null) flowOf(null) else repository.observeSaleWithItems(id)
    }

    val uiState: StateFlow<SalesUiState> = combine(
        repository.observeActiveProducts(),
        repository.observeAllCustomers(),
        repository.observeAllSalesWithItems(),
        _cartMap,
        _searchQuery,
        _discountKobo,
        completedSaleFlow,
        _isSubmitting,
        _errorMessage
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val products = values[0] as List<ProductEntity>
        @Suppress("UNCHECKED_CAST")
        val customers = values[1] as List<CustomerEntity>
        @Suppress("UNCHECKED_CAST")
        val salesHistory = values[2] as List<SaleWithItems>
        @Suppress("UNCHECKED_CAST")
        val cartMap = values[3] as Map<Long, Int>
        val query = values[4] as String
        val discount = values[5] as Long
        val receipt = values[6] as SaleWithItems?
        val submitting = values[7] as Boolean
        val error = values[8] as String?

        val productById = products.associateBy { it.id }
        val cartItems = cartMap.mapNotNull { (id, qty) ->
            productById[id]?.let { CartItemUi(it, qty) }
        }
        val subtotal = cartItems.sumOf { it.lineTotalKobo }
        val clampedDiscount = discount.coerceIn(0L, subtotal)

        SalesUiState(
            activeProducts = products.filter {
                val q = query.trim()
                q.isEmpty() || it.name.contains(q, ignoreCase = true) || it.sku.contains(q, ignoreCase = true)
            },
            customers = customers,
            salesHistory = salesHistory,
            cartItems = cartItems,
            searchQuery = query,
            subtotalKobo = subtotal,
            discountKobo = clampedDiscount,
            netTotalKobo = subtotal - clampedDiscount,
            completedSaleReceipt = receipt,
            isSubmitting = submitting,
            errorMessage = error
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SalesUiState())

    fun onSearchChange(query: String) {
        _searchQuery.value = query
    }

    fun clearError() {
        _errorMessage.value = null
    }

    fun dismissReceipt() {
        _completedSaleId.value = null
    }

    fun showReceipt(saleId: Long) {
        _completedSaleId.value = saleId
    }

    fun addToCart(product: ProductEntity) {
        _errorMessage.value = null
        val current = _cartMap.value.toMutableMap()
        val currentQty = current[product.id] ?: 0
        if (currentQty + 1 > product.stockQuantity) {
            _errorMessage.value = "Only ${product.stockQuantity} unit(s) of ${product.name} in stock."
            return
        }
        current[product.id] = currentQty + 1
        _cartMap.value = current
    }

    fun updateCartQuantity(product: ProductEntity, newQty: Int) {
        _errorMessage.value = null
        val current = _cartMap.value.toMutableMap()
        if (newQty <= 0) {
            current.remove(product.id)
        } else if (newQty > product.stockQuantity) {
            _errorMessage.value = "Only ${product.stockQuantity} unit(s) of ${product.name} available."
            return
        } else {
            current[product.id] = newQty
        }
        _cartMap.value = current
    }

    fun clearCart() {
        _cartMap.value = emptyMap()
        _discountKobo.value = 0L
        currentCheckoutKey = UUID.randomUUID().toString()
    }

    fun updateDiscountKobo(discountKobo: Long) {
        _discountKobo.value = discountKobo.coerceAtLeast(0L)
    }

    fun completeSale(
        paymentMode: SalePaymentMode,
        cashPaidKobo: Long,
        transferPaidKobo: Long,
        creditAmountKobo: Long,
        customerId: Long?,
        notes: String,
        onSuccess: () -> Unit
    ) {
        if (_isSubmitting.value) return
        val lines = _cartMap.value.map { (id, qty) -> CartLineRequest(id, qty) }
        val discount = _discountKobo.value
        val key = currentCheckoutKey

        viewModelScope.launch {
            _isSubmitting.value = true
            _errorMessage.value = null
            try {
                val saleId = repository.completeSale(
                    lines = lines,
                    discountKobo = discount,
                    cashPaidKobo = cashPaidKobo,
                    transferPaidKobo = transferPaidKobo,
                    creditAmountKobo = creditAmountKobo,
                    paymentMode = paymentMode,
                    customerId = customerId,
                    notes = notes,
                    idempotencyKey = key
                )
                clearCart()
                _completedSaleId.value = saleId
                onSuccess()
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to complete sale."
            } finally {
                _isSubmitting.value = false
            }
        }
    }

    class Factory(private val repository: BizTrackRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SalesViewModel(repository) as T
        }
    }
}

data class ExpensesUiState(
    val expenses: List<ExpenseEntity> = emptyList(),
    val selectedCategory: ExpenseCategory? = null,
    val totalFilteredKobo: Long = 0L,
    val statusMessage: String? = null,
    val errorMessage: String? = null
)

class ExpensesViewModel(private val repository: BizTrackRepository) : ViewModel() {

    private val _selectedCategory = MutableStateFlow<ExpenseCategory?>(null)
    private val _statusMessage = MutableStateFlow<String?>(null)
    private val _errorMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<ExpensesUiState> = combine(
        repository.observeAllExpenses(),
        _selectedCategory,
        _statusMessage,
        _errorMessage
    ) { expenses, category, status, error ->
        val filtered = if (category == null) expenses else expenses.filter { it.category == category.name }
        ExpensesUiState(
            expenses = filtered,
            selectedCategory = category,
            totalFilteredKobo = filtered.sumOf { it.amountKobo },
            statusMessage = status,
            errorMessage = error
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ExpensesUiState())

    fun selectCategory(category: ExpenseCategory?) {
        _selectedCategory.value = category
    }

    fun clearMessages() {
        _statusMessage.value = null
        _errorMessage.value = null
    }

    fun recordExpense(
        category: ExpenseCategory,
        amountKobo: Long,
        description: String,
        paymentMethod: PaymentMethod,
        incurredAt: Long,
        idempotencyKey: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _errorMessage.value = null
            try {
                repository.recordExpense(
                    category = category,
                    amountKobo = amountKobo,
                    description = description,
                    paymentMethod = paymentMethod,
                    incurredAt = incurredAt,
                    idempotencyKey = idempotencyKey
                )
                _statusMessage.value = "Operating expense recorded."
                onSuccess()
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Unable to record expense."
            }
        }
    }

    fun deleteExpense(id: Long) {
        viewModelScope.launch {
            repository.deleteExpense(id)
            _statusMessage.value = "Expense removed."
        }
    }

    class Factory(private val repository: BizTrackRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ExpensesViewModel(repository) as T
        }
    }
}

data class CustomersUiState(
    val customers: List<CustomerEntity> = emptyList(),
    val searchQuery: String = "",
    val debtorsOnly: Boolean = false,
    val totalOutstandingKobo: Long = 0L,
    val selectedCustomer: CustomerEntity? = null,
    val selectedCustomerSales: List<SaleWithItems> = emptyList(),
    val selectedCustomerPayments: List<PaymentEntity> = emptyList(),
    val statusMessage: String? = null,
    val errorMessage: String? = null
)

class CustomersViewModel(private val repository: BizTrackRepository) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    private val _debtorsOnly = MutableStateFlow(false)
    private val _selectedCustomerId = MutableStateFlow<Long?>(null)
    private val _statusMessage = MutableStateFlow<String?>(null)
    private val _errorMessage = MutableStateFlow<String?>(null)

    @OptIn(ExperimentalCoroutinesApi::class)
    private val selectedCustomerFlow = _selectedCustomerId.flatMapLatest { id ->
        if (id == null) flowOf(null) else repository.observeCustomerById(id)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val selectedCustomerSalesFlow = _selectedCustomerId.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else repository.observeCustomerSalesWithItems(id)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val selectedCustomerPaymentsFlow = _selectedCustomerId.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else repository.observeCustomerPayments(id)
    }

    val uiState: StateFlow<CustomersUiState> = combine(
        repository.observeAllCustomers(),
        _searchQuery,
        _debtorsOnly,
        selectedCustomerFlow,
        selectedCustomerSalesFlow,
        selectedCustomerPaymentsFlow,
        _statusMessage,
        _errorMessage
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val allCustomers = values[0] as List<CustomerEntity>
        val query = values[1] as String
        val debtorsOnly = values[2] as Boolean
        val selected = values[3] as CustomerEntity?
        @Suppress("UNCHECKED_CAST")
        val sales = values[4] as List<SaleWithItems>
        @Suppress("UNCHECKED_CAST")
        val payments = values[5] as List<PaymentEntity>
        val status = values[6] as String?
        val error = values[7] as String?

        val filtered = allCustomers.filter { c ->
            val debtMatch = if (debtorsOnly) c.outstandingDebtKobo > 0L else true
            val q = query.trim()
            val queryMatch = q.isEmpty() ||
                c.name.contains(q, ignoreCase = true) ||
                c.phoneNumber.contains(q, ignoreCase = true)
            debtMatch && queryMatch
        }

        CustomersUiState(
            customers = filtered,
            searchQuery = query,
            debtorsOnly = debtorsOnly,
            totalOutstandingKobo = allCustomers.sumOf { it.outstandingDebtKobo },
            selectedCustomer = selected,
            selectedCustomerSales = sales,
            selectedCustomerPayments = payments,
            statusMessage = status,
            errorMessage = error
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CustomersUiState())

    fun onSearchChange(query: String) {
        _searchQuery.value = query
    }

    fun setDebtorsOnly(only: Boolean) {
        _debtorsOnly.value = only
    }

    fun selectCustomer(customerId: Long?) {
        _selectedCustomerId.value = customerId
    }

    fun clearMessages() {
        _statusMessage.value = null
        _errorMessage.value = null
    }

    fun saveCustomer(
        id: Long = 0L,
        name: String,
        phoneNumber: String,
        notes: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _errorMessage.value = null
            try {
                repository.saveCustomer(id, name, phoneNumber, notes)
                _statusMessage.value = if (id == 0L) "Customer registered." else "Customer updated."
                onSuccess()
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Unable to save customer."
            }
        }
    }

    fun recordRepayment(
        customerId: Long,
        amountKobo: Long,
        paymentMethod: PaymentMethod,
        notes: String,
        idempotencyKey: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _errorMessage.value = null
            try {
                repository.recordCustomerRepayment(
                    customerId = customerId,
                    amountKobo = amountKobo,
                    paymentMethod = paymentMethod,
                    notes = notes,
                    idempotencyKey = idempotencyKey
                )
                _statusMessage.value = "Repayment recorded and debt reduced."
                onSuccess()
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Unable to record repayment."
            }
        }
    }

    fun deleteCustomer(customerId: Long) {
        viewModelScope.launch {
            when (val res = repository.deleteCustomerSafely(customerId)) {
                DeleteCustomerResult.Deleted -> {
                    _selectedCustomerId.value = null
                    _statusMessage.value = "Customer deleted."
                }
                is DeleteCustomerResult.Blocked -> {
                    _errorMessage.value = res.reason
                }
            }
        }
    }

    class Factory(private val repository: BizTrackRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return CustomersViewModel(repository) as T
        }
    }
}

data class InventoryUiState(
    val activeProducts: List<ProductEntity> = emptyList(),
    val lowStockProducts: List<ProductEntity> = emptyList(),
    val movements: List<StockMovementEntity> = emptyList(),
    val filterType: StockMovementType? = null,
    val statusMessage: String? = null,
    val errorMessage: String? = null
)

class InventoryViewModel(private val repository: BizTrackRepository) : ViewModel() {

    private val _filterType = MutableStateFlow<StockMovementType?>(null)
    private val _statusMessage = MutableStateFlow<String?>(null)
    private val _errorMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<InventoryUiState> = combine(
        repository.observeActiveProducts(),
        repository.observeLowStockProducts(),
        repository.observeAllStockMovements(),
        _filterType,
        _statusMessage,
        _errorMessage
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val products = values[0] as List<ProductEntity>
        @Suppress("UNCHECKED_CAST")
        val lowStock = values[1] as List<ProductEntity>
        @Suppress("UNCHECKED_CAST")
        val movements = values[2] as List<StockMovementEntity>
        val filter = values[3] as StockMovementType?
        val status = values[4] as String?
        val error = values[5] as String?

        InventoryUiState(
            activeProducts = products,
            lowStockProducts = lowStock,
            movements = if (filter == null) movements else movements.filter { it.movementType == filter.name },
            filterType = filter,
            statusMessage = status,
            errorMessage = error
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), InventoryUiState())

    fun selectFilter(type: StockMovementType?) {
        _filterType.value = type
    }

    fun clearMessages() {
        _statusMessage.value = null
        _errorMessage.value = null
    }

    fun recordRestockPurchase(
        productId: Long,
        quantity: Int,
        unitCostKobo: Long,
        supplierNote: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _errorMessage.value = null
            try {
                repository.recordStockPurchase(productId, quantity, unitCostKobo, supplierNote)
                _statusMessage.value = "Stock purchase added to inventory."
                onSuccess()
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to record restock."
            }
        }
    }

    fun recordAdjustment(
        productId: Long,
        type: StockMovementType,
        quantity: Int,
        reason: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _errorMessage.value = null
            try {
                repository.recordManualStockAdjustment(productId, type, quantity, reason)
                _statusMessage.value = "Stock adjustment recorded."
                onSuccess()
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to adjust stock."
            }
        }
    }

    class Factory(private val repository: BizTrackRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return InventoryViewModel(repository) as T
        }
    }
}
