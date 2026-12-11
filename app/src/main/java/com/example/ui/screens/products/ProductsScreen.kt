package com.example.ui.screens.products

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.ProductEntity
import com.example.ui.components.BizTrackCard
import com.example.ui.components.ConfirmationDialog
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.NairaAmountField
import com.example.ui.components.StatusBadge
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.AmberWarningBg
import com.example.ui.theme.ExpenseCrimson
import com.example.ui.theme.ExpenseCrimsonBg
import com.example.ui.theme.FinancialTextStyles
import com.example.ui.theme.ProfitEmerald
import com.example.ui.theme.ProfitEmeraldBg
import com.example.ui.viewmodel.ProductsUiState
import com.example.util.CurrencyFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductsScreen(
    state: ProductsUiState,
    currencySymbol: String,
    openEditorImmediately: Boolean = false,
    onConsumeOpenEditor: () -> Unit = {},
    onSearchChange: (String) -> Unit,
    onToggleShowArchived: (Boolean) -> Unit,
    onSaveProduct: (
        id: Long,
        name: String,
        sku: String,
        category: String,
        purchaseCostKobo: Long,
        sellingPriceKobo: Long,
        stockQuantity: Int,
        lowStockThreshold: Int,
        onSuccess: () -> Unit
    ) -> Unit,
    onDeleteOrArchiveProduct: (Long) -> Unit,
    onRestoreProduct: (Long) -> Unit,
    onClearMessages: () -> Unit
) {
    var editingProduct by remember { mutableStateOf<ProductEntity?>(null) }
    var showProductDialog by remember { mutableStateOf(false) }
    var deletingProduct by remember { mutableStateOf<ProductEntity?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(openEditorImmediately) {
        if (openEditorImmediately) {
            editingProduct = null
            showProductDialog = true
            onConsumeOpenEditor()
        }
    }

    LaunchedEffect(state.statusMessage, state.errorMessage) {
        val msg = state.statusMessage ?: state.errorMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            onClearMessages()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Products & Catalog", fontWeight = FontWeight.Bold) }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingProduct = null
                    showProductDialog = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("add_product_fab")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Add Product")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Stock Value Summary Card
            item {
                BizTrackCard(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "Stock Value (Cost)",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = CurrencyFormatter.formatKobo(state.totalInventoryCostKobo, currencySymbol),
                                style = FinancialTextStyles.cardAmount,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "Est. Retail Value",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = CurrencyFormatter.formatKobo(state.totalInventoryRetailKobo, currencySymbol),
                                style = FinancialTextStyles.cardAmount,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Search & Filter Row
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = state.searchQuery,
                        onValueChange = onSearchChange,
                        placeholder = { Text("Search product name, SKU, or category") },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("products_search_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !state.showArchived,
                            onClick = { onToggleShowArchived(false) },
                            label = { Text("Active Products") }
                        )
                        FilterChip(
                            selected = state.showArchived,
                            onClick = { onToggleShowArchived(true) },
                            label = { Text("Include Archived") }
                        )
                    }
                }
            }

            if (state.products.isEmpty()) {
                item {
                    BizTrackCard {
                        EmptyStatePanel(
                            title = if (state.searchQuery.isBlank()) "No Products Yet" else "No Matching Products",
                            message = if (state.searchQuery.isBlank()) {
                                "Add your store items with purchase cost, selling price, and low-stock alert threshold."
                            } else {
                                "Try searching with another product name or SKU."
                            },
                            icon = Icons.Filled.Inventory2,
                            actionLabel = if (state.searchQuery.isBlank()) "Add First Product" else null,
                            onAction = if (state.searchQuery.isBlank()) {
                                {
                                    editingProduct = null
                                    showProductDialog = true
                                }
                            } else null
                        )
                    }
                }
            } else {
                items(state.products, key = { it.id }) { product ->
                    ProductRowCard(
                        product = product,
                        currencySymbol = currencySymbol,
                        onEdit = {
                            editingProduct = product
                            showProductDialog = true
                        },
                        onDelete = { deletingProduct = product },
                        onRestore = { onRestoreProduct(product.id) }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(72.dp)) }
        }
    }

    if (showProductDialog) {
        ProductEditorDialog(
            initialProduct = editingProduct,
            currencySymbol = currencySymbol,
            externalError = state.errorMessage,
            onDismiss = { showProductDialog = false },
            onSave = { name, sku, category, costKobo, sellKobo, stockQty, threshold ->
                onSaveProduct(
                    editingProduct?.id ?: 0L,
                    name,
                    sku,
                    category,
                    costKobo,
                    sellKobo,
                    stockQty,
                    threshold
                ) {
                    showProductDialog = false
                }
            }
        )
    }

    deletingProduct?.let { target ->
        ConfirmationDialog(
            title = "Remove ${target.name}?",
            message = "If this product has past sales records, BizTrack NG will safely archive it to preserve your historical profit reports. Otherwise it will be permanently deleted.",
            confirmLabel = "Remove",
            isDestructive = true,
            onConfirm = {
                onDeleteOrArchiveProduct(target.id)
                deletingProduct = null
            },
            onDismiss = { deletingProduct = null }
        )
    }
}

@Composable
private fun ProductRowCard(
    product: ProductEntity,
    currencySymbol: String,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onRestore: () -> Unit
) {
    BizTrackCard {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = product.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "SKU: ${product.sku} • ${product.category}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                when {
                    product.isArchived -> StatusBadge("Archived", ExpenseCrimsonBg, ExpenseCrimson)
                    product.stockQuantity == 0 -> StatusBadge("Out of Stock", ExpenseCrimsonBg, ExpenseCrimson)
                    product.isLowStock -> StatusBadge("Low: ${product.stockQuantity}", AmberWarningBg, AmberWarning)
                    else -> StatusBadge("Stock: ${product.stockQuantity}", ProfitEmeraldBg, ProfitEmerald)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Sell: ${CurrencyFormatter.formatKobo(product.sellingPriceKobo, currencySymbol)}",
                        style = FinancialTextStyles.rowAmount,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Cost: ${CurrencyFormatter.formatKobo(product.purchaseCostKobo, currencySymbol)} • Value: ${CurrencyFormatter.formatKobo(product.stockValueAtCostKobo, currencySymbol)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row {
                    if (product.isArchived) {
                        IconButton(onClick = onRestore) {
                            Icon(Icons.Filled.Restore, contentDescription = "Restore product")
                        }
                    } else {
                        IconButton(onClick = onEdit) {
                            Icon(Icons.Filled.Edit, contentDescription = "Edit product")
                        }
                        IconButton(onClick = onDelete) {
                            Icon(
                                Icons.Filled.DeleteOutline,
                                contentDescription = "Delete product",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProductEditorDialog(
    initialProduct: ProductEntity?,
    currencySymbol: String,
    externalError: String?,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        sku: String,
        category: String,
        purchaseCostKobo: Long,
        sellingPriceKobo: Long,
        stockQuantity: Int,
        lowStockThreshold: Int
    ) -> Unit
) {
    var name by remember { mutableStateOf(initialProduct?.name ?: "") }
    var sku by remember { mutableStateOf(initialProduct?.sku ?: "") }
    var category by remember { mutableStateOf(initialProduct?.category ?: "Provisions") }
    var costText by remember {
        mutableStateOf(initialProduct?.let { CurrencyFormatter.koboToEditableString(it.purchaseCostKobo) } ?: "")
    }
    var priceText by remember {
        mutableStateOf(initialProduct?.let { CurrencyFormatter.koboToEditableString(it.sellingPriceKobo) } ?: "")
    }
    var stockText by remember { mutableStateOf(initialProduct?.stockQuantity?.toString() ?: "0") }
    var thresholdText by remember { mutableStateOf(initialProduct?.lowStockThreshold?.toString() ?: "5") }
    var localError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initialProduct == null) "Add New Product" else "Edit Product",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; localError = null },
                    label = { Text("Product Name") },
                    placeholder = { Text("e.g. Indomie Super Pack Carton") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("product_name_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = sku,
                        onValueChange = { sku = it; localError = null },
                        label = { Text("SKU / Code") },
                        placeholder = { Text("Auto") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = category,
                        onValueChange = { category = it },
                        label = { Text("Category") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                NairaAmountField(
                    value = costText,
                    onValueChange = { costText = it; localError = null },
                    label = "Purchase Cost",
                    currencySymbol = currencySymbol,
                    modifier = Modifier.testTag("product_cost_input")
                )
                NairaAmountField(
                    value = priceText,
                    onValueChange = { priceText = it; localError = null },
                    label = "Selling Price",
                    currencySymbol = currencySymbol,
                    modifier = Modifier.testTag("product_price_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = stockText,
                        onValueChange = { stockText = it.filter(Char::isDigit); localError = null },
                        label = { Text("Stock Qty") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("product_stock_input")
                    )
                    OutlinedTextField(
                        value = thresholdText,
                        onValueChange = { thresholdText = it.filter(Char::isDigit); localError = null },
                        label = { Text("Low-Stock Alert") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }

                val err = localError ?: externalError
                if (!err.isNullOrBlank()) {
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val costKobo = CurrencyFormatter.parseNairaToKobo(costText)
                    val sellKobo = CurrencyFormatter.parseNairaToKobo(priceText)
                    val stockQty = stockText.toIntOrNull()
                    val threshold = thresholdText.toIntOrNull()

                    when {
                        name.isBlank() -> localError = "Product name is required."
                        costKobo == null -> localError = "Enter a valid purchase cost."
                        sellKobo == null || sellKobo <= 0L -> localError = "Enter a valid selling price above zero."
                        stockQty == null || stockQty < 0 -> localError = "Enter a valid stock quantity."
                        threshold == null || threshold < 0 -> localError = "Enter a valid low-stock threshold."
                        else -> onSave(name, sku, category, costKobo, sellKobo, stockQty, threshold)
                    }
                },
                modifier = Modifier.testTag("save_product_button")
            ) {
                Text("Save Product")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
