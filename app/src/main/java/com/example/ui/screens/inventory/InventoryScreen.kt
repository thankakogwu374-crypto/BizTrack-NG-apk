package com.example.ui.screens.inventory

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.ProductEntity
import com.example.data.local.entity.StockMovementEntity
import com.example.data.local.entity.StockMovementType
import com.example.ui.components.BizTrackCard
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.NairaAmountField
import com.example.ui.components.SectionHeaderRow
import com.example.ui.components.StatusBadge
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.AmberWarningBg
import com.example.ui.theme.ExpenseCrimson
import com.example.ui.theme.ExpenseCrimsonBg
import com.example.ui.theme.FinancialTextStyles
import com.example.ui.theme.ProfitEmerald
import com.example.ui.theme.ProfitEmeraldBg
import com.example.ui.viewmodel.InventoryUiState
import com.example.util.CurrencyFormatter
import com.example.util.DateUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InventoryScreen(
    state: InventoryUiState,
    currencySymbol: String,
    onBack: (() -> Unit)? = null,
    onSelectFilter: (StockMovementType?) -> Unit,
    onRecordRestock: (productId: Long, qty: Int, unitCostKobo: Long, note: String, onSuccess: () -> Unit) -> Unit,
    onRecordAdjustment: (productId: Long, type: StockMovementType, qty: Int, reason: String, onSuccess: () -> Unit) -> Unit,
    onClearMessages: () -> Unit
) {
    var showRestockDialog by remember { mutableStateOf(false) }
    var showAdjustDialog by remember { mutableStateOf(false) }
    var preselectedProduct by remember { mutableStateOf<ProductEntity?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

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
                title = { Text("Inventory & Stock Log", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    if (onBack != null) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Action Buttons (Stock Purchase vs Manual Adjustment)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            preselectedProduct = state.activeProducts.firstOrNull()
                            showRestockDialog = true
                        },
                        enabled = state.activeProducts.isNotEmpty(),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("record_stock_purchase_button")
                    ) {
                        Icon(Icons.Filled.AddShoppingCart, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Stock Purchase", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = {
                            preselectedProduct = state.activeProducts.firstOrNull()
                            showAdjustDialog = true
                        },
                        enabled = state.activeProducts.isNotEmpty(),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("record_stock_adjustment_button")
                    ) {
                        Icon(Icons.Filled.Tune, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Adjust / Damage", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            // Accounting Note Banner
            item {
                BizTrackCard(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)) {
                    Text(
                        text = "Stock purchases increase inventory valuation and are tracked separately from operating expenses so your profit is never double-counted.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            // Low-Stock Alerts Section
            if (state.lowStockProducts.isNotEmpty()) {
                item {
                    SectionHeaderRow(title = "Low-Stock Alerts (${state.lowStockProducts.size})")
                }
                items(state.lowStockProducts, key = { "low_${it.id}" }) { product ->
                    BizTrackCard(
                        containerColor = AmberWarningBg.copy(alpha = 0.35f),
                        borderColor = AmberWarning.copy(alpha = 0.4f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.WarningAmber,
                                    contentDescription = null,
                                    tint = AmberWarning
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = product.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "In stock: ${product.stockQuantity} • Threshold: ${product.lowStockThreshold}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = AmberWarning
                                    )
                                }
                            }
                            OutlinedButton(onClick = {
                                preselectedProduct = product
                                showRestockDialog = true
                            }) {
                                Text("Restock")
                            }
                        }
                    }
                }
            }

            // Traceable Movement History
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeaderRow(title = "Stock Movement History")
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = state.filterType == null,
                            onClick = { onSelectFilter(null) },
                            label = { Text("All") }
                        )
                        StockMovementType.entries.forEach { type ->
                            FilterChip(
                                selected = state.filterType == type,
                                onClick = { onSelectFilter(type) },
                                label = { Text(type.displayName) }
                            )
                        }
                    }
                }
            }

            if (state.movements.isEmpty()) {
                item {
                    BizTrackCard {
                        EmptyStatePanel(
                            title = "No Stock Movements Recorded",
                            message = "Every sale, restock purchase, damaged item, or manual adjustment will appear here with a full audit trail.",
                            icon = Icons.Filled.History
                        )
                    }
                }
            } else {
                items(state.movements, key = { it.id }) { movement ->
                    StockMovementRowCard(movement = movement, currencySymbol = currencySymbol)
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    if (showRestockDialog && state.activeProducts.isNotEmpty()) {
        RestockPurchaseDialog(
            products = state.activeProducts,
            initialProduct = preselectedProduct ?: state.activeProducts.first(),
            currencySymbol = currencySymbol,
            externalError = state.errorMessage,
            onDismiss = { showRestockDialog = false },
            onSave = { productId, qty, costKobo, note ->
                onRecordRestock(productId, qty, costKobo, note) {
                    showRestockDialog = false
                }
            }
        )
    }

    if (showAdjustDialog && state.activeProducts.isNotEmpty()) {
        StockAdjustmentDialog(
            products = state.activeProducts,
            initialProduct = preselectedProduct ?: state.activeProducts.first(),
            externalError = state.errorMessage,
            onDismiss = { showAdjustDialog = false },
            onSave = { productId, type, qty, reason ->
                onRecordAdjustment(productId, type, qty, reason) {
                    showAdjustDialog = false
                }
            }
        )
    }
}

@Composable
private fun StockMovementRowCard(
    movement: StockMovementEntity,
    currencySymbol: String
) {
    val type = StockMovementType.fromString(movement.movementType)
    val deltaText = if (movement.quantityDelta > 0) "+${movement.quantityDelta}" else "${movement.quantityDelta}"
    val isPositive = movement.quantityDelta >= 0

    BizTrackCard {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = movement.productNameSnapshot,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                StatusBadge(
                    text = "$deltaText units",
                    containerColor = if (isPositive) ProfitEmeraldBg else ExpenseCrimsonBg,
                    contentColor = if (isPositive) ProfitEmerald else ExpenseCrimson
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${type.displayName} • ${movement.reason}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Bal: ${movement.stockAfter}",
                    style = FinancialTextStyles.rowAmount,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = DateUtils.formatDateTime(movement.createdAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (type == StockMovementType.RESTOCK_PURCHASE) {
                    Text(
                        text = "Purchase Total: ${CurrencyFormatter.formatKobo(movement.totalCostKobo, currencySymbol)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RestockPurchaseDialog(
    products: List<ProductEntity>,
    initialProduct: ProductEntity,
    currencySymbol: String,
    externalError: String?,
    onDismiss: () -> Unit,
    onSave: (productId: Long, qty: Int, unitCostKobo: Long, note: String) -> Unit
) {
    var selectedProduct by remember { mutableStateOf(initialProduct) }
    var dropdownExpanded by remember { mutableStateOf(false) }
    var qtyText by remember { mutableStateOf("") }
    var costText by remember { mutableStateOf(CurrencyFormatter.koboToEditableString(initialProduct.purchaseCostKobo)) }
    var note by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Record Stock Purchase", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ExposedDropdownMenuBox(
                    expanded = dropdownExpanded,
                    onExpandedChange = { dropdownExpanded = it }
                ) {
                    OutlinedTextField(
                        value = "${selectedProduct.name} (Stock: ${selectedProduct.stockQuantity})",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Select Product") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = dropdownExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = dropdownExpanded,
                        onDismissRequest = { dropdownExpanded = false }
                    ) {
                        products.forEach { product ->
                            DropdownMenuItem(
                                text = { Text("${product.name} (${product.stockQuantity} in stock)") },
                                onClick = {
                                    selectedProduct = product
                                    costText = CurrencyFormatter.koboToEditableString(product.purchaseCostKobo)
                                    dropdownExpanded = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = qtyText,
                    onValueChange = { qtyText = it.filter(Char::isDigit); localError = null },
                    label = { Text("Quantity Purchased") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )

                NairaAmountField(
                    value = costText,
                    onValueChange = { costText = it; localError = null },
                    label = "Unit Purchase Cost",
                    currencySymbol = currencySymbol
                )

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Supplier / Note (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                val err = localError ?: externalError
                if (!err.isNullOrBlank()) {
                    Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val qty = qtyText.toIntOrNull()
                val costKobo = CurrencyFormatter.parseNairaToKobo(costText)
                when {
                    qty == null || qty <= 0 -> localError = "Enter quantity greater than zero."
                    costKobo == null -> localError = "Enter a valid unit cost."
                    else -> onSave(selectedProduct.id, qty, costKobo, note)
                }
            }) {
                Text("Add Stock")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StockAdjustmentDialog(
    products: List<ProductEntity>,
    initialProduct: ProductEntity,
    externalError: String?,
    onDismiss: () -> Unit,
    onSave: (productId: Long, type: StockMovementType, qty: Int, reason: String) -> Unit
) {
    val adjustmentTypes = listOf(
        StockMovementType.DAMAGED,
        StockMovementType.MANUAL_DEDUCT,
        StockMovementType.MANUAL_ADD
    )
    var selectedProduct by remember { mutableStateOf(initialProduct) }
    var productExpanded by remember { mutableStateOf(false) }
    var selectedType by remember { mutableStateOf(StockMovementType.DAMAGED) }
    var qtyText by remember { mutableStateOf("") }
    var reason by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Stock Adjustment", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ExposedDropdownMenuBox(
                    expanded = productExpanded,
                    onExpandedChange = { productExpanded = it }
                ) {
                    OutlinedTextField(
                        value = "${selectedProduct.name} (Stock: ${selectedProduct.stockQuantity})",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Product") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = productExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = productExpanded,
                        onDismissRequest = { productExpanded = false }
                    ) {
                        products.forEach { product ->
                            DropdownMenuItem(
                                text = { Text("${product.name} (${product.stockQuantity} left)") },
                                onClick = {
                                    selectedProduct = product
                                    productExpanded = false
                                }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    adjustmentTypes.forEach { type ->
                        FilterChip(
                            selected = selectedType == type,
                            onClick = { selectedType = type },
                            label = { Text(type.displayName) }
                        )
                    }
                }

                OutlinedTextField(
                    value = qtyText,
                    onValueChange = { qtyText = it.filter(Char::isDigit); localError = null },
                    label = { Text("Quantity") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it; localError = null },
                    label = { Text("Reason (Required)") },
                    placeholder = { Text("e.g. Expired / broken bottles / stock count") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                val err = localError ?: externalError
                if (!err.isNullOrBlank()) {
                    Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val qty = qtyText.toIntOrNull()
                when {
                    qty == null || qty <= 0 -> localError = "Enter a valid quantity."
                    reason.isBlank() -> localError = "Please enter a reason for traceability."
                    else -> onSave(selectedProduct.id, selectedType, qty, reason)
                }
            }) {
                Text("Save Adjustment")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
