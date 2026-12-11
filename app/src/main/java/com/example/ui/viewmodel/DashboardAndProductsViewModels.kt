package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.dao.SaleWithItems
import com.example.data.local.entity.BusinessEntity
import com.example.data.local.entity.ProductEntity
import com.example.data.repository.BizTrackRepository
import com.example.data.repository.DeleteProductResult
import com.example.data.repository.FinancialPeriodReport
import com.example.security.AppPreferencesState
import com.example.security.SessionPreferences
import com.example.util.DateUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DashboardUiState(
    val business: BusinessEntity? = null,
    val todaySalesKobo: Long = 0L,
    val todayCashAndTransferKobo: Long = 0L,
    val todayCreditSalesKobo: Long = 0L,
    val todayExpensesKobo: Long = 0L,
    val todayCogsKobo: Long = 0L,
    val todayGrossProfitKobo: Long = 0L,
    val todayOperatingProfitKobo: Long = 0L,
    val outstandingDebtKobo: Long = 0L,
    val totalProductsCount: Int = 0,
    val lowStockCount: Int = 0,
    val lowStockProducts: List<ProductEntity> = emptyList(),
    val recentSales: List<SaleWithItems> = emptyList(),
    val preferences: AppPreferencesState = AppPreferencesState()
)

class DashboardViewModel(
    repository: BizTrackRepository,
    sessionPreferences: SessionPreferences
) : ViewModel() {

    private val todayStart = DateUtils.startOfTodayMillis()
    private val todayEnd = DateUtils.endOfTodayMillis()

    val uiState: StateFlow<DashboardUiState> = combine(
        repository.observeBusiness(),
        repository.observeFinancialReport(todayStart, todayEnd),
        repository.observeTotalOutstandingDebt(),
        repository.observeActiveProductCount(),
        repository.observeLowStockProducts(),
        repository.observeRecentSalesWithItems(6),
        sessionPreferences.preferencesFlow
    ) { values ->
        val business = values[0] as BusinessEntity?
        val report = values[1] as FinancialPeriodReport
        val debt = values[2] as Long
        val totalProducts = values[3] as Int
        @Suppress("UNCHECKED_CAST")
        val lowStock = values[4] as List<ProductEntity>
        @Suppress("UNCHECKED_CAST")
        val recentSales = values[5] as List<SaleWithItems>
        val prefs = values[6] as AppPreferencesState

        DashboardUiState(
            business = business,
            todaySalesKobo = report.salesSummary.netSalesKobo,
            todayCashAndTransferKobo = report.salesSummary.cashCollectedKobo + report.salesSummary.transferCollectedKobo,
            todayCreditSalesKobo = report.salesSummary.creditIssuedKobo,
            todayExpensesKobo = report.operatingExpensesKobo,
            todayCogsKobo = report.salesSummary.totalCogsKobo,
            todayGrossProfitKobo = report.grossProfitKobo,
            todayOperatingProfitKobo = report.estimatedOperatingProfitKobo,
            outstandingDebtKobo = debt,
            totalProductsCount = totalProducts,
            lowStockCount = lowStock.size,
            lowStockProducts = lowStock,
            recentSales = recentSales,
            preferences = prefs
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardUiState())

    class Factory(
        private val repository: BizTrackRepository,
        private val sessionPreferences: SessionPreferences
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return DashboardViewModel(repository, sessionPreferences) as T
        }
    }
}

data class ProductsUiState(
    val products: List<ProductEntity> = emptyList(),
    val searchQuery: String = "",
    val showArchived: Boolean = false,
    val totalInventoryCostKobo: Long = 0L,
    val totalInventoryRetailKobo: Long = 0L,
    val lowStockCount: Int = 0,
    val statusMessage: String? = null,
    val errorMessage: String? = null
)

class ProductsViewModel(private val repository: BizTrackRepository) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    private val _showArchived = MutableStateFlow(false)
    private val _statusMessage = MutableStateFlow<String?>(null)
    private val _errorMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<ProductsUiState> = combine(
        repository.observeAllProducts(),
        _searchQuery,
        _showArchived,
        _statusMessage,
        _errorMessage
    ) { allProducts, query, showArchived, status, error ->
        val active = allProducts.filter { !it.isArchived }
        val filtered = allProducts.filter { product ->
            val archiveMatches = if (showArchived) true else !product.isArchived
            val q = query.trim()
            val queryMatches = q.isEmpty() ||
                product.name.contains(q, ignoreCase = true) ||
                product.sku.contains(q, ignoreCase = true) ||
                product.category.contains(q, ignoreCase = true)
            archiveMatches && queryMatches
        }

        ProductsUiState(
            products = filtered,
            searchQuery = query,
            showArchived = showArchived,
            totalInventoryCostKobo = active.sumOf { it.stockValueAtCostKobo },
            totalInventoryRetailKobo = active.sumOf { it.stockValueAtRetailKobo },
            lowStockCount = active.count { it.isLowStock },
            statusMessage = status,
            errorMessage = error
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ProductsUiState())

    fun onSearchChange(query: String) {
        _searchQuery.value = query
    }

    fun toggleShowArchived(show: Boolean) {
        _showArchived.value = show
    }

    fun clearMessages() {
        _statusMessage.value = null
        _errorMessage.value = null
    }

    fun saveProduct(
        id: Long = 0L,
        name: String,
        sku: String,
        category: String,
        purchaseCostKobo: Long,
        sellingPriceKobo: Long,
        stockQuantity: Int,
        lowStockThreshold: Int,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _errorMessage.value = null
            try {
                repository.saveProduct(
                    id = id,
                    name = name,
                    sku = sku,
                    category = category,
                    purchaseCostKobo = purchaseCostKobo,
                    sellingPriceKobo = sellingPriceKobo,
                    stockQuantity = stockQuantity,
                    lowStockThreshold = lowStockThreshold
                )
                _statusMessage.value = if (id == 0L) "Product added." else "Product updated."
                onSuccess()
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Unable to save product."
            }
        }
    }

    fun deleteOrArchiveProduct(productId: Long) {
        viewModelScope.launch {
            _errorMessage.value = null
            try {
                when (repository.deleteOrArchiveProduct(productId)) {
                    DeleteProductResult.Deleted -> _statusMessage.value = "Product deleted."
                    DeleteProductResult.Archived -> _statusMessage.value = "Product has sales history and was safely archived."
                }
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Could not remove product."
            }
        }
    }

    fun restoreProduct(productId: Long) {
        viewModelScope.launch {
            repository.restoreProduct(productId)
            _statusMessage.value = "Product restored to active catalog."
        }
    }

    class Factory(private val repository: BizTrackRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ProductsViewModel(repository) as T
        }
    }
}
