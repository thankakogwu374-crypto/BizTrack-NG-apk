package com.example.ui.screens.sales

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.dao.SaleWithItems
import com.example.data.local.entity.BusinessEntity
import com.example.data.local.entity.CustomerEntity
import com.example.data.local.entity.ProductEntity
import com.example.data.local.entity.SalePaymentMode
import com.example.ui.components.BizTrackCard
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.NairaAmountField
import com.example.ui.components.StatusBadge
import com.example.ui.screens.dashboard.RecentSaleRowCard
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.AmberWarningBg
import com.example.ui.theme.ExpenseCrimson
import com.example.ui.theme.ExpenseCrimsonBg
import com.example.ui.theme.FinancialTextStyles
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.ProfitEmerald
import com.example.ui.theme.ProfitEmeraldBg
import com.example.ui.viewmodel.CartItemUi
import com.example.ui.viewmodel.SalesUiState
import com.example.util.CurrencyFormatter
import com.example.util.DateUtils
import com.example.util.ReceiptFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SalesScreen(
    state: SalesUiState,
    business: BusinessEntity?,
    initialTab: Int = 0,
    onSearchChange: (String) -> Unit,
    onAddToCart: (ProductEntity) -> Unit,
    onUpdateCartQty: (ProductEntity, Int) -> Unit,
    onClearCart: () -> Unit,
    onUpdateDiscountKobo: (Long) -> Unit,
    onCompleteSale: (
        paymentMode: SalePaymentMode,
        cashPaidKobo: Long,
        transferPaidKobo: Long,
        creditAmountKobo: Long,
        customerId: Long?,
        notes: String,
        onSuccess: () -> Unit
    ) -> Unit,
    onShowReceipt: (Long) -> Unit,
    onDismissReceipt: () -> Unit,
    onClearError: () -> Unit
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab) }
    var showCheckoutDialog by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.errorMessage) {
        state.errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            onClearError()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Sales & POS", fontWeight = FontWeight.Bold) },
                actions = {
                    if (selectedTab == 0 && state.cartItems.isNotEmpty()) {
                        TextButton(onClick = onClearCart) {
                            Icon(Icons.Filled.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Clear")
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = {
                        val count = state.cartItems.sumOf { it.quantity }
                        Text(if (count > 0) "New Sale ($count)" else "New Sale")
                    }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Sales History (${state.salesHistory.size})") }
                )
            }

            if (selectedTab == 0) {
                PosTabContent(
                    state = state,
                    currencySymbol = business?.currencySymbol ?: "₦",
                    onSearchChange = onSearchChange,
                    onAddToCart = onAddToCart,
                    onUpdateCartQty = onUpdateCartQty,
                    onUpdateDiscountKobo = onUpdateDiscountKobo,
                    onCheckoutClick = { showCheckoutDialog = true }
                )
            } else {
                SalesHistoryTabContent(
                    sales = state.salesHistory,
                    currencySymbol = business?.currencySymbol ?: "₦",
                    onOpenReceipt = onShowReceipt
                )
            }
        }
    }

    if (showCheckoutDialog && state.cartItems.isNotEmpty()) {
        CheckoutDialog(
            subtotalKobo = state.subtotalKobo,
            discountKobo = state.discountKobo,
            netTotalKobo = state.netTotalKobo,
            customers = state.customers,
            currencySymbol = business?.currencySymbol ?: "₦",
            isSubmitting = state.isSubmitting,
            onDismiss = { showCheckoutDialog = false },
            onConfirmSale = { mode, cash, transfer, credit, customerId, notes ->
                onCompleteSale(mode, cash, transfer, credit, customerId, notes) {
                    showCheckoutDialog = false
                }
            }
        )
    }

    state.completedSaleReceipt?.let { receipt ->
        ReceiptDialog(
            saleWithItems = receipt,
            business = business,
            onDismiss = onDismissReceipt
        )
    }
}

@Composable
private fun PosTabContent(
    state: SalesUiState,
    currencySymbol: String,
    onSearchChange: (String) -> Unit,
    onAddToCart: (ProductEntity) -> Unit,
    onUpdateCartQty: (ProductEntity, Int) -> Unit,
    onUpdateDiscountKobo: (Long) -> Unit,
    onCheckoutClick: () -> Unit
) {
    val cartQtyMap = remember(state.cartItems) {
        state.cartItems.associate { it.product.id to it.quantity }
    }
    var discountText by remember(state.discountKobo) {
        mutableStateOf(
            if (state.discountKobo == 0L) "" else CurrencyFormatter.koboToEditableString(state.discountKobo)
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text("Search products to add to cart...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pos_search_input")
                )
            }

            if (state.cartItems.isNotEmpty()) {
                item {
                    BizTrackCard(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Current Cart (${state.cartItems.sumOf { it.quantity }} items)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            state.cartItems.forEach { item ->
                                CartLineRow(
                                    item = item,
                                    currencySymbol = currencySymbol,
                                    onUpdateQty = { qty -> onUpdateCartQty(item.product, qty) }
                                )
                            }
                            NairaAmountField(
                                value = discountText,
                                onValueChange = { txt ->
                                    discountText = txt
                                    val kobo = CurrencyFormatter.parseNairaToKobo(txt) ?: 0L
                                    onUpdateDiscountKobo(kobo)
                                },
                                label = "Discount (Optional)",
                                currencySymbol = currencySymbol
                            )
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Available Products",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            if (state.activeProducts.isEmpty()) {
                item {
                    BizTrackCard {
                        EmptyStatePanel(
                            title = "No Products Available",
                            message = "Add products in the Products tab before recording a sale.",
                            icon = Icons.Filled.PointOfSale
                        )
                    }
                }
            } else {
                items(state.activeProducts, key = { it.id }) { product ->
                    val inCartQty = cartQtyMap[product.id] ?: 0
                    PosProductTile(
                        product = product,
                        inCartQty = inCartQty,
                        currencySymbol = currencySymbol,
                        onAdd = { onAddToCart(product) },
                        onDecrement = { onUpdateCartQty(product, inCartQty - 1) }
                    )
                }
            }
        }

        // Sticky Checkout Bar
        if (state.cartItems.isNotEmpty()) {
            Surface(
                shadowElevation = 8.dp,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Net Total",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = CurrencyFormatter.formatKobo(state.netTotalKobo, currencySymbol),
                            style = FinancialTextStyles.cardAmount,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Button(
                        onClick = onCheckoutClick,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("pos_checkout_button")
                    ) {
                        Text("Charge & Checkout")
                    }
                }
            }
        }
    }
}

@Composable
private fun CartLineRow(
    item: CartItemUi,
    currencySymbol: String,
    onUpdateQty: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.product.name,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${CurrencyFormatter.formatKobo(item.product.sellingPriceKobo, currencySymbol)} each",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { onUpdateQty(item.quantity - 1) }) {
                Icon(Icons.Filled.Remove, contentDescription = "Decrease quantity")
            }
            Text(
                text = item.quantity.toString(),
                style = FinancialTextStyles.rowAmount,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            IconButton(onClick = { onUpdateQty(item.quantity + 1) }) {
                Icon(Icons.Filled.Add, contentDescription = "Increase quantity")
            }
        }
        Text(
            text = CurrencyFormatter.formatKobo(item.lineTotalKobo, currencySymbol),
            style = FinancialTextStyles.rowAmount
        )
    }
}

@Composable
private fun PosProductTile(
    product: ProductEntity,
    inCartQty: Int,
    currencySymbol: String,
    onAdd: () -> Unit,
    onDecrement: () -> Unit
) {
    val outOfStock = product.stockQuantity <= 0
    BizTrackCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = product.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = CurrencyFormatter.formatKobo(product.sellingPriceKobo, currencySymbol),
                        style = FinancialTextStyles.rowAmount,
                        color = MaterialTheme.colorScheme.primary
                    )
                    StatusBadge(
                        text = if (outOfStock) "Out of Stock" else "${product.stockQuantity} left",
                        containerColor = when {
                            outOfStock -> ExpenseCrimsonBg
                            product.isLowStock -> AmberWarningBg
                            else -> ProfitEmeraldBg
                        },
                        contentColor = when {
                            outOfStock -> ExpenseCrimson
                            product.isLowStock -> AmberWarning
                            else -> ProfitEmerald
                        }
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            if (inCartQty > 0) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(
                        onClick = onDecrement,
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier.height(40.dp)
                    ) {
                        Text("-")
                    }
                    Text(
                        text = inCartQty.toString(),
                        style = FinancialTextStyles.rowAmount,
                        modifier = Modifier.padding(horizontal = 10.dp)
                    )
                    Button(
                        onClick = onAdd,
                        enabled = inCartQty < product.stockQuantity,
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier.height(40.dp)
                    ) {
                        Text("+")
                    }
                }
            } else {
                Button(
                    onClick = onAdd,
                    enabled = !outOfStock,
                    modifier = Modifier.height(44.dp)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add")
                }
            }
        }
    }
}

@Composable
private fun SalesHistoryTabContent(
    sales: List<SaleWithItems>,
    currencySymbol: String,
    onOpenReceipt: (Long) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (sales.isEmpty()) {
            item {
                BizTrackCard {
                    EmptyStatePanel(
                        title = "No Sales History Yet",
                        message = "Completed transactions and digital receipts will be listed here.",
                        icon = Icons.Filled.ReceiptLong
                    )
                }
            }
        } else {
            items(sales, key = { it.sale.id }) { saleWithItems ->
                RecentSaleRowCard(
                    saleWithItems = saleWithItems,
                    currencySymbol = currencySymbol,
                    onClick = { onOpenReceipt(saleWithItems.sale.id) }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CheckoutDialog(
    subtotalKobo: Long,
    discountKobo: Long,
    netTotalKobo: Long,
    customers: List<CustomerEntity>,
    currencySymbol: String,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onConfirmSale: (
        paymentMode: SalePaymentMode,
        cashPaidKobo: Long,
        transferPaidKobo: Long,
        creditAmountKobo: Long,
        customerId: Long?,
        notes: String
    ) -> Unit
) {
    var mode by remember { mutableStateOf(SalePaymentMode.CASH) }
    var selectedCustomer by remember { mutableStateOf<CustomerEntity?>(null) }
    var customerExpanded by remember { mutableStateOf(false) }

    var cashText by remember { mutableStateOf(CurrencyFormatter.koboToEditableString(netTotalKobo)) }
    var transferText by remember { mutableStateOf("0") }
    var creditText by remember { mutableStateOf("0") }
    var notes by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Complete Sale", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ForestGreen.copy(alpha = 0.08f)
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Subtotal", style = MaterialTheme.typography.bodySmall)
                            Text(CurrencyFormatter.formatKobo(subtotalKobo, currencySymbol), style = FinancialTextStyles.rowAmount)
                        }
                        if (discountKobo > 0L) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Discount", style = MaterialTheme.typography.bodySmall)
                                Text("-${CurrencyFormatter.formatKobo(discountKobo, currencySymbol)}", style = FinancialTextStyles.rowAmount)
                            }
                        }
                        HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Net Total", fontWeight = FontWeight.Bold)
                            Text(
                                CurrencyFormatter.formatKobo(netTotalKobo, currencySymbol),
                                style = FinancialTextStyles.cardAmount,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                Text("Payment Method", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SalePaymentMode.entries.forEach { m ->
                        FilterChip(
                            selected = mode == m,
                            onClick = {
                                mode = m
                                localError = null
                                when (m) {
                                    SalePaymentMode.CASH -> {
                                        cashText = CurrencyFormatter.koboToEditableString(netTotalKobo)
                                        transferText = "0"
                                        creditText = "0"
                                    }
                                    SalePaymentMode.TRANSFER -> {
                                        cashText = "0"
                                        transferText = CurrencyFormatter.koboToEditableString(netTotalKobo)
                                        creditText = "0"
                                    }
                                    SalePaymentMode.CREDIT -> {
                                        cashText = "0"
                                        transferText = "0"
                                        creditText = CurrencyFormatter.koboToEditableString(netTotalKobo)
                                    }
                                    SalePaymentMode.SPLIT -> {
                                        cashText = CurrencyFormatter.koboToEditableString(netTotalKobo)
                                        transferText = "0"
                                        creditText = "0"
                                    }
                                }
                            },
                            label = { Text(m.displayName) }
                        )
                    }
                }

                if (mode == SalePaymentMode.SPLIT) {
                    NairaAmountField(
                        value = cashText,
                        onValueChange = { cashText = it; localError = null },
                        label = "Cash Paid",
                        currencySymbol = currencySymbol
                    )
                    NairaAmountField(
                        value = transferText,
                        onValueChange = { transferText = it; localError = null },
                        label = "Bank Transfer Paid",
                        currencySymbol = currencySymbol
                    )
                    NairaAmountField(
                        value = creditText,
                        onValueChange = { creditText = it; localError = null },
                        label = "Remaining on Credit",
                        currencySymbol = currencySymbol
                    )
                }

                val needsCustomer = mode == SalePaymentMode.CREDIT ||
                    (mode == SalePaymentMode.SPLIT && (CurrencyFormatter.parseNairaToKobo(creditText) ?: 0L) > 0L)

                if (customers.isNotEmpty() || needsCustomer) {
                    ExposedDropdownMenuBox(
                        expanded = customerExpanded,
                        onExpandedChange = { customerExpanded = it }
                    ) {
                        OutlinedTextField(
                            value = selectedCustomer?.let { "${it.name} (${it.phoneNumber})" }
                                ?: if (needsCustomer) "Select customer (Required)" else "Walk-in Customer (Optional)",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(if (needsCustomer) "Customer (Required for Credit)" else "Customer (Optional)") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = customerExpanded) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(
                            expanded = customerExpanded,
                            onDismissRequest = { customerExpanded = false }
                        ) {
                            if (!needsCustomer) {
                                DropdownMenuItem(
                                    text = { Text("Walk-in Customer") },
                                    onClick = {
                                        selectedCustomer = null
                                        customerExpanded = false
                                    }
                                )
                            }
                            customers.forEach { customer ->
                                DropdownMenuItem(
                                    text = { Text("${customer.name} • Debt: ${CurrencyFormatter.formatKobo(customer.outstandingDebtKobo, currencySymbol)}") },
                                    onClick = {
                                        selectedCustomer = customer
                                        customerExpanded = false
                                        localError = null
                                    }
                                )
                            }
                        }
                    }
                    if (needsCustomer && customers.isEmpty()) {
                        Text(
                            text = "No customers registered yet. Register a customer in the Customers screen first to record credit sales.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Sale Note (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                localError?.let { err ->
                    Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cash = if (mode == SalePaymentMode.CASH) netTotalKobo
                    else if (mode == SalePaymentMode.SPLIT) CurrencyFormatter.parseNairaToKobo(cashText.ifBlank { "0" }) ?: -1L
                    else 0L

                    val transfer = if (mode == SalePaymentMode.TRANSFER) netTotalKobo
                    else if (mode == SalePaymentMode.SPLIT) CurrencyFormatter.parseNairaToKobo(transferText.ifBlank { "0" }) ?: -1L
                    else 0L

                    val credit = if (mode == SalePaymentMode.CREDIT) netTotalKobo
                    else if (mode == SalePaymentMode.SPLIT) CurrencyFormatter.parseNairaToKobo(creditText.ifBlank { "0" }) ?: -1L
                    else 0L

                    when {
                        cash < 0L || transfer < 0L || credit < 0L ->
                            localError = "Enter valid non-negative payment amounts."
                        cash + transfer + credit != netTotalKobo ->
                            localError = "Cash + Transfer + Credit must equal ${CurrencyFormatter.formatKobo(netTotalKobo, currencySymbol)}."
                        credit > 0L && selectedCustomer == null ->
                            localError = "Please select a registered customer for credit sales."
                        else ->
                            onConfirmSale(mode, cash, transfer, credit, selectedCustomer?.id, notes)
                    }
                },
                enabled = !isSubmitting,
                modifier = Modifier.testTag("confirm_sale_button")
            ) {
                Text(if (isSubmitting) "Processing..." else "Confirm Sale")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun ReceiptDialog(
    saleWithItems: SaleWithItems,
    business: BusinessEntity?,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val currency = business?.currencySymbol ?: "₦"
    val sale = saleWithItems.sale

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(ProfitEmeraldBg, RoundedCornerShape(50)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = ProfitEmerald)
            }
        },
        title = { Text("Transaction Receipt", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = business?.businessName ?: "BizTrack NG Store",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Receipt #${sale.receiptNumber} • ${DateUtils.formatDateTime(sale.soldAt)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                sale.customerNameSnapshot?.let {
                    Text("Customer: $it", style = MaterialTheme.typography.bodySmall)
                }
                HorizontalDivider()
                saleWithItems.items.forEach { item ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.productNameSnapshot, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text(
                                "${item.quantity} x ${CurrencyFormatter.formatKobo(item.unitSellingPriceKobo, currency)}",
                                style = FinancialTextStyles.receiptMono,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            CurrencyFormatter.formatKobo(item.lineTotalKobo, currency),
                            style = FinancialTextStyles.rowAmount
                        )
                    }
                }
                HorizontalDivider()
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Subtotal", style = MaterialTheme.typography.bodySmall)
                    Text(CurrencyFormatter.formatKobo(sale.subtotalKobo, currency), style = FinancialTextStyles.receiptMono)
                }
                if (sale.discountKobo > 0L) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Discount", style = MaterialTheme.typography.bodySmall)
                        Text("-${CurrencyFormatter.formatKobo(sale.discountKobo, currency)}", style = FinancialTextStyles.receiptMono)
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("NET TOTAL", fontWeight = FontWeight.Bold)
                    Text(
                        CurrencyFormatter.formatKobo(sale.netTotalKobo, currency),
                        style = FinancialTextStyles.cardAmount,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                if (sale.cashPaidKobo > 0L) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Cash Paid", style = MaterialTheme.typography.bodySmall)
                        Text(CurrencyFormatter.formatKobo(sale.cashPaidKobo, currency), style = FinancialTextStyles.receiptMono)
                    }
                }
                if (sale.transferPaidKobo > 0L) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Bank Transfer", style = MaterialTheme.typography.bodySmall)
                        Text(CurrencyFormatter.formatKobo(sale.transferPaidKobo, currency), style = FinancialTextStyles.receiptMono)
                    }
                }
                if (sale.creditAmountKobo > 0L) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Credit Balance", style = MaterialTheme.typography.bodySmall, color = AmberWarning)
                        Text(
                            CurrencyFormatter.formatKobo(sale.creditAmountKobo, currency),
                            style = FinancialTextStyles.receiptMono,
                            color = AmberWarning
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text("Done")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = {
                val receiptText = ReceiptFormatter.formatReceiptText(saleWithItems, business, currency)
                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, "Receipt ${sale.receiptNumber}")
                    putExtra(Intent.EXTRA_TEXT, receiptText)
                }
                context.startActivity(Intent.createChooser(sendIntent, "Share Receipt"))
            }) {
                Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Share")
            }
        }
    )
}
