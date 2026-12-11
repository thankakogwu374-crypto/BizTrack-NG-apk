package com.example.ui.screens.customers

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.People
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.CustomerEntity
import com.example.data.local.entity.PaymentMethod
import com.example.ui.components.BizTrackCard
import com.example.ui.components.ConfirmationDialog
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.NairaAmountField
import com.example.ui.components.SectionHeaderRow
import com.example.ui.components.StatusBadge
import com.example.ui.theme.CreditBlue
import com.example.ui.theme.CreditBlueBg
import com.example.ui.theme.ExpenseCrimson
import com.example.ui.theme.ExpenseCrimsonBg
import com.example.ui.theme.FinancialTextStyles
import com.example.ui.theme.ProfitEmerald
import com.example.ui.theme.ProfitEmeraldBg
import com.example.ui.viewmodel.CustomersUiState
import com.example.util.CurrencyFormatter
import com.example.util.DateUtils
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomersScreen(
    state: CustomersUiState,
    currencySymbol: String,
    openEditorImmediately: Boolean = false,
    onConsumeOpenEditor: () -> Unit = {},
    onBack: (() -> Unit)? = null,
    onSearchChange: (String) -> Unit,
    onSetDebtorsOnly: (Boolean) -> Unit,
    onSelectCustomer: (Long?) -> Unit,
    onSaveCustomer: (id: Long, name: String, phone: String, notes: String, onSuccess: () -> Unit) -> Unit,
    onRecordRepayment: (
        customerId: Long,
        amountKobo: Long,
        method: PaymentMethod,
        notes: String,
        key: String,
        onSuccess: () -> Unit
    ) -> Unit,
    onDeleteCustomer: (Long) -> Unit,
    onClearMessages: () -> Unit
) {
    var showCustomerDialog by remember { mutableStateOf(false) }
    var editingCustomer by remember { mutableStateOf<CustomerEntity?>(null) }
    var repaymentTarget by remember { mutableStateOf<CustomerEntity?>(null) }
    var deleteTarget by remember { mutableStateOf<CustomerEntity?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(openEditorImmediately) {
        if (openEditorImmediately) {
            editingCustomer = null
            showCustomerDialog = true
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

    val selectedCustomer = state.selectedCustomer

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = selectedCustomer?.name ?: "Customers & Credit",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    when {
                        selectedCustomer != null -> {
                            IconButton(onClick = { onSelectCustomer(null) }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to customers")
                            }
                        }
                        onBack != null -> {
                            IconButton(onClick = onBack) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                            }
                        }
                    }
                },
                actions = {
                    if (selectedCustomer != null) {
                        IconButton(onClick = {
                            editingCustomer = selectedCustomer
                            showCustomerDialog = true
                        }) {
                            Icon(Icons.Filled.Edit, contentDescription = "Edit customer")
                        }
                        IconButton(onClick = { deleteTarget = selectedCustomer }) {
                            Icon(
                                Icons.Filled.DeleteOutline,
                                contentDescription = "Delete customer",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            if (selectedCustomer == null) {
                FloatingActionButton(
                    onClick = {
                        editingCustomer = null
                        showCustomerDialog = true
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("add_customer_fab")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Register Customer")
                }
            }
        }
    ) { innerPadding ->
        if (selectedCustomer != null) {
            CustomerDetailView(
                customer = selectedCustomer,
                state = state,
                currencySymbol = currencySymbol,
                modifier = Modifier.padding(innerPadding),
                onRecordRepaymentClick = { repaymentTarget = selectedCustomer }
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .background(MaterialTheme.colorScheme.background),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    BizTrackCard(containerColor = CreditBlueBg.copy(alpha = 0.45f)) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Total Outstanding Customer Debts",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = CurrencyFormatter.formatKobo(state.totalOutstandingKobo, currencySymbol),
                                style = FinancialTextStyles.heroAmount,
                                color = CreditBlue
                            )
                        }
                    }
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = state.searchQuery,
                            onValueChange = onSearchChange,
                            placeholder = { Text("Search customer name or phone") },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("customers_search_input")
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = !state.debtorsOnly,
                                onClick = { onSetDebtorsOnly(false) },
                                label = { Text("All Customers") }
                            )
                            FilterChip(
                                selected = state.debtorsOnly,
                                onClick = { onSetDebtorsOnly(true) },
                                label = { Text("With Debt Balance") }
                            )
                        }
                    }
                }

                if (state.customers.isEmpty()) {
                    item {
                        BizTrackCard {
                            EmptyStatePanel(
                                title = "No Customers Found",
                                message = "Register regular buyers to track their credit purchases and debt repayments.",
                                icon = Icons.Filled.People,
                                actionLabel = "Register Customer",
                                onAction = {
                                    editingCustomer = null
                                    showCustomerDialog = true
                                }
                            )
                        }
                    }
                } else {
                    items(state.customers, key = { it.id }) { customer ->
                        CustomerRowCard(
                            customer = customer,
                            currencySymbol = currencySymbol,
                            onClick = { onSelectCustomer(customer.id) },
                            onCollectPayment = { repaymentTarget = customer }
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(72.dp)) }
            }
        }
    }

    if (showCustomerDialog) {
        CustomerEditorDialog(
            initialCustomer = editingCustomer,
            externalError = state.errorMessage,
            onDismiss = { showCustomerDialog = false },
            onSave = { name, phone, notes ->
                onSaveCustomer(editingCustomer?.id ?: 0L, name, phone, notes) {
                    showCustomerDialog = false
                }
            }
        )
    }

    repaymentTarget?.let { target ->
        RecordRepaymentDialog(
            customer = target,
            currencySymbol = currencySymbol,
            externalError = state.errorMessage,
            onDismiss = { repaymentTarget = null },
            onConfirm = { amountKobo, method, notes, key ->
                onRecordRepayment(target.id, amountKobo, method, notes, key) {
                    repaymentTarget = null
                }
            }
        )
    }

    deleteTarget?.let { target ->
        ConfirmationDialog(
            title = "Delete ${target.name}?",
            message = "Customers with outstanding debt or historical sales cannot be deleted to preserve ledger accuracy.",
            confirmLabel = "Delete",
            isDestructive = true,
            onConfirm = {
                onDeleteCustomer(target.id)
                deleteTarget = null
            },
            onDismiss = { deleteTarget = null }
        )
    }
}

@Composable
private fun CustomerRowCard(
    customer: CustomerEntity,
    currencySymbol: String,
    onClick: () -> Unit,
    onCollectPayment: () -> Unit
) {
    val hasDebt = customer.outstandingDebtKobo > 0L
    BizTrackCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = customer.name.take(1).uppercase(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = customer.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = customer.phoneNumber,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                StatusBadge(
                    text = if (hasDebt) "Owes ${CurrencyFormatter.formatKobo(customer.outstandingDebtKobo, currencySymbol)}"
                    else "Settled",
                    containerColor = if (hasDebt) ExpenseCrimsonBg else ProfitEmeraldBg,
                    contentColor = if (hasDebt) ExpenseCrimson else ProfitEmerald
                )
                if (hasDebt) {
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = onCollectPayment,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Text("Repay", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomerDetailView(
    customer: CustomerEntity,
    state: CustomersUiState,
    currencySymbol: String,
    modifier: Modifier = Modifier,
    onRecordRepaymentClick: () -> Unit
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            BizTrackCard(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(customer.phoneNumber, style = MaterialTheme.typography.bodyMedium)
                    if (customer.notes.isNotBlank()) {
                        Text(
                            customer.notes,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Outstanding Debt", style = MaterialTheme.typography.labelMedium)
                            Text(
                                text = CurrencyFormatter.formatKobo(customer.outstandingDebtKobo, currencySymbol),
                                style = FinancialTextStyles.heroAmount,
                                color = if (customer.outstandingDebtKobo > 0L) ExpenseCrimson else ProfitEmerald
                            )
                        }
                        if (customer.outstandingDebtKobo > 0L) {
                            Button(
                                onClick = onRecordRepaymentClick,
                                modifier = Modifier.testTag("record_repayment_button")
                            ) {
                                Icon(Icons.Filled.Payments, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Record Payment")
                            }
                        }
                    }
                }
            }
        }

        item { SectionHeaderRow(title = "Payment History (${state.selectedCustomerPayments.size})") }
        if (state.selectedCustomerPayments.isEmpty()) {
            item {
                BizTrackCard {
                    Text(
                        text = "No repayments recorded yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(state.selectedCustomerPayments, key = { "pay_${it.id}" }) { payment ->
                BizTrackCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "${PaymentMethod.fromString(payment.paymentMethod).displayName} Repayment",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${DateUtils.formatDateTime(payment.paidAt)} • ${payment.notes}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = CurrencyFormatter.formatKobo(payment.amountKobo, currencySymbol),
                            style = FinancialTextStyles.rowAmount,
                            color = ProfitEmerald
                        )
                    }
                }
            }
        }

        item { SectionHeaderRow(title = "Purchase History (${state.selectedCustomerSales.size})") }
        if (state.selectedCustomerSales.isEmpty()) {
            item {
                BizTrackCard {
                    Text(
                        text = "No purchases linked to this customer yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(state.selectedCustomerSales, key = { "sale_${it.sale.id}" }) { saleWithItems ->
                val sale = saleWithItems.sale
                BizTrackCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(sale.receiptNumber, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(
                                "${saleWithItems.items.sumOf { it.quantity }} item(s) • ${DateUtils.formatDateTime(sale.soldAt)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                CurrencyFormatter.formatKobo(sale.netTotalKobo, currencySymbol),
                                style = FinancialTextStyles.rowAmount
                            )
                            if (sale.creditAmountKobo > 0L) {
                                Text(
                                    "Credit: ${CurrencyFormatter.formatKobo(sale.creditAmountKobo, currencySymbol)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ExpenseCrimson
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomerEditorDialog(
    initialCustomer: CustomerEntity?,
    externalError: String?,
    onDismiss: () -> Unit,
    onSave: (name: String, phone: String, notes: String) -> Unit
) {
    var name by remember { mutableStateOf(initialCustomer?.name ?: "") }
    var phone by remember { mutableStateOf(initialCustomer?.phoneNumber ?: "") }
    var notes by remember { mutableStateOf(initialCustomer?.notes ?: "") }
    var localError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (initialCustomer == null) "Register Customer" else "Edit Customer",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; localError = null },
                    label = { Text("Customer Name") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("customer_name_input")
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it; localError = null },
                    label = { Text("Phone Number") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("customer_phone_input")
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (Optional)") },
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
            Button(
                onClick = {
                    when {
                        name.isBlank() -> localError = "Customer name is required."
                        phone.isBlank() -> localError = "Phone number is required."
                        else -> onSave(name, phone, notes)
                    }
                },
                modifier = Modifier.testTag("save_customer_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun RecordRepaymentDialog(
    customer: CustomerEntity,
    currencySymbol: String,
    externalError: String?,
    onDismiss: () -> Unit,
    onConfirm: (amountKobo: Long, method: PaymentMethod, notes: String, key: String) -> Unit
) {
    var amountText by remember {
        mutableStateOf(CurrencyFormatter.koboToEditableString(customer.outstandingDebtKobo))
    }
    var method by remember { mutableStateOf(PaymentMethod.CASH) }
    var notes by remember { mutableStateOf("") }
    val key = remember { UUID.randomUUID().toString() }
    var localError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Record Debt Repayment", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "${customer.name} owes ${CurrencyFormatter.formatKobo(customer.outstandingDebtKobo, currencySymbol)}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                NairaAmountField(
                    value = amountText,
                    onValueChange = { amountText = it; localError = null },
                    label = "Repayment Amount",
                    currencySymbol = currencySymbol,
                    modifier = Modifier.testTag("repayment_amount_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PaymentMethod.entries.forEach { pm ->
                        FilterChip(
                            selected = method == pm,
                            onClick = { method = pm },
                            label = { Text(pm.displayName) }
                        )
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Note (Optional)") },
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
            Button(
                onClick = {
                    val amountKobo = CurrencyFormatter.parseNairaToKobo(amountText)
                    when {
                        amountKobo == null || amountKobo <= 0L ->
                            localError = "Enter an amount greater than zero."
                        amountKobo > customer.outstandingDebtKobo ->
                            localError = "Amount cannot exceed balance of ${CurrencyFormatter.formatKobo(customer.outstandingDebtKobo, currencySymbol)}."
                        else -> onConfirm(amountKobo, method, notes, key)
                    }
                },
                modifier = Modifier.testTag("confirm_repayment_button")
            ) {
                Text("Confirm Repayment")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
