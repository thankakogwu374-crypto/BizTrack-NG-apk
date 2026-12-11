package com.example.ui.screens.expenses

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ReceiptLong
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.ExpenseCategory
import com.example.data.local.entity.ExpenseEntity
import com.example.data.local.entity.PaymentMethod
import com.example.ui.components.BizTrackCard
import com.example.ui.components.ConfirmationDialog
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.NairaAmountField
import com.example.ui.components.StatusBadge
import com.example.ui.theme.ExpenseCrimson
import com.example.ui.theme.ExpenseCrimsonBg
import com.example.ui.theme.FinancialTextStyles
import com.example.ui.viewmodel.ExpensesUiState
import com.example.util.CurrencyFormatter
import com.example.util.DateUtils
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpensesScreen(
    state: ExpensesUiState,
    currencySymbol: String,
    openEditorImmediately: Boolean = false,
    onConsumeOpenEditor: () -> Unit = {},
    onBack: (() -> Unit)? = null,
    onSelectCategory: (ExpenseCategory?) -> Unit,
    onRecordExpense: (
        category: ExpenseCategory,
        amountKobo: Long,
        description: String,
        paymentMethod: PaymentMethod,
        incurredAt: Long,
        idempotencyKey: String,
        onSuccess: () -> Unit
    ) -> Unit,
    onDeleteExpense: (Long) -> Unit,
    onClearMessages: () -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var deletingExpense by remember { mutableStateOf<ExpenseEntity?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(openEditorImmediately) {
        if (openEditorImmediately) {
            showAddDialog = true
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
                title = { Text("Operating Expenses", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    if (onBack != null) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("add_expense_fab")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Record Expense")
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
            item {
                BizTrackCard(containerColor = ExpenseCrimsonBg.copy(alpha = 0.45f)) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = if (state.selectedCategory == null) "Total Operating Expenses"
                            else "${state.selectedCategory.displayName} Total",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = CurrencyFormatter.formatKobo(state.totalFilteredKobo, currencySymbol),
                            style = FinancialTextStyles.heroAmount,
                            color = ExpenseCrimson
                        )
                        Text(
                            text = "Note: Stock restocking purchases are recorded under Inventory, not operating expenses.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = state.selectedCategory == null,
                        onClick = { onSelectCategory(null) },
                        label = { Text("All") }
                    )
                    ExpenseCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = state.selectedCategory == cat,
                            onClick = { onSelectCategory(cat) },
                            label = { Text(cat.displayName) }
                        )
                    }
                }
            }

            if (state.expenses.isEmpty()) {
                item {
                    BizTrackCard {
                        EmptyStatePanel(
                            title = "No Expenses Recorded",
                            message = "Track rent, electricity, transportation, salaries, and other shop running costs here.",
                            icon = Icons.Filled.ReceiptLong,
                            actionLabel = "Add Expense",
                            onAction = { showAddDialog = true }
                        )
                    }
                }
            } else {
                items(state.expenses, key = { it.id }) { expense ->
                    ExpenseRowCard(
                        expense = expense,
                        currencySymbol = currencySymbol,
                        onDelete = { deletingExpense = expense }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(72.dp)) }
        }
    }

    if (showAddDialog) {
        AddExpenseDialog(
            currencySymbol = currencySymbol,
            externalError = state.errorMessage,
            onDismiss = { showAddDialog = false },
            onSave = { cat, amountKobo, desc, method, incurredAt, key ->
                onRecordExpense(cat, amountKobo, desc, method, incurredAt, key) {
                    showAddDialog = false
                }
            }
        )
    }

    deletingExpense?.let { target ->
        ConfirmationDialog(
            title = "Delete Expense?",
            message = "Remove '${target.description}' (${CurrencyFormatter.formatKobo(target.amountKobo, currencySymbol)}) from operating expenses?",
            confirmLabel = "Delete",
            isDestructive = true,
            onConfirm = {
                onDeleteExpense(target.id)
                deletingExpense = null
            },
            onDismiss = { deletingExpense = null }
        )
    }
}

@Composable
private fun ExpenseRowCard(
    expense: ExpenseEntity,
    currencySymbol: String,
    onDelete: () -> Unit
) {
    val category = ExpenseCategory.fromString(expense.category)
    val method = PaymentMethod.fromString(expense.paymentMethod)

    BizTrackCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusBadge(
                        text = category.displayName,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = method.displayName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = expense.description,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = DateUtils.formatDateOnly(expense.incurredAt),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = CurrencyFormatter.formatKobo(expense.amountKobo, currencySymbol),
                    style = FinancialTextStyles.rowAmount,
                    color = ExpenseCrimson
                )
                IconButton(onClick = onDelete) {
                    Icon(
                        Icons.Filled.DeleteOutline,
                        contentDescription = "Delete expense",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
private fun AddExpenseDialog(
    currencySymbol: String,
    externalError: String?,
    onDismiss: () -> Unit,
    onSave: (
        category: ExpenseCategory,
        amountKobo: Long,
        description: String,
        paymentMethod: PaymentMethod,
        incurredAt: Long,
        idempotencyKey: String
    ) -> Unit
) {
    var category by remember { mutableStateOf(ExpenseCategory.ELECTRICITY) }
    var amountText by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var paymentMethod by remember { mutableStateOf(PaymentMethod.CASH) }
    var dayOffset by remember { mutableStateOf(0) } // 0 = Today, 1 = Yesterday
    val submissionKey = remember { UUID.randomUUID().toString() }
    var localError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Record Operating Expense", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Category", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ExpenseCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.displayName) }
                        )
                    }
                }

                NairaAmountField(
                    value = amountText,
                    onValueChange = { amountText = it; localError = null },
                    label = "Amount",
                    currencySymbol = currencySymbol,
                    modifier = Modifier.testTag("expense_amount_input")
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it; localError = null },
                    label = { Text("Description") },
                    placeholder = { Text("e.g. Fuel for shop generator / NEPA bill") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("expense_description_input")
                )

                Text("Payment Method", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PaymentMethod.entries.forEach { method ->
                        FilterChip(
                            selected = paymentMethod == method,
                            onClick = { paymentMethod = method },
                            label = { Text(method.displayName) }
                        )
                    }
                }

                Text("Date", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = dayOffset == 0,
                        onClick = { dayOffset = 0 },
                        label = { Text("Today") }
                    )
                    FilterChip(
                        selected = dayOffset == 1,
                        onClick = { dayOffset = 1 },
                        label = { Text("Yesterday") }
                    )
                }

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
                        amountKobo == null || amountKobo <= 0L -> localError = "Enter an amount greater than zero."
                        description.isBlank() -> localError = "Please enter an expense description."
                        else -> {
                            val incurredAt = System.currentTimeMillis() - (dayOffset * 24L * 60L * 60L * 1000L)
                            onSave(category, amountKobo, description, paymentMethod, incurredAt, submissionKey)
                        }
                    }
                },
                modifier = Modifier.testTag("save_expense_button")
            ) {
                Text("Save Expense")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
