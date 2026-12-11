package com.example.ui.screens.reports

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.ExpenseCategory
import com.example.ui.components.BizTrackCard
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.SectionHeaderRow
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CreditBlue
import com.example.ui.theme.ExpenseCrimson
import com.example.ui.theme.FinancialTextStyles
import com.example.ui.theme.ProfitEmerald
import com.example.ui.viewmodel.ReportPeriod
import com.example.ui.viewmodel.ReportsUiState
import com.example.util.CurrencyFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsScreen(
    state: ReportsUiState,
    onSelectPeriod: (ReportPeriod) -> Unit,
    onOpenCustomer: (Long) -> Unit
) {
    val currency = state.business?.currencySymbol ?: "₦"
    val report = state.report

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Financial Reports", fontWeight = FontWeight.Bold) }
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
            // Period Selector
            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ReportPeriod.entries.forEach { period ->
                        FilterChip(
                            selected = state.period == period,
                            onClick = { onSelectPeriod(period) },
                            label = { Text(period.label) }
                        )
                    }
                }
            }

            if (report == null) {
                item {
                    BizTrackCard {
                        EmptyStatePanel(
                            title = "Preparing Report",
                            message = "Loading your financial statement...",
                            icon = Icons.Filled.Assessment
                        )
                    }
                }
            } else {
                // Profit & Loss Statement Card
                item {
                    BizTrackCard {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Profit & Loss (${state.period.label})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            ReportLineRow(
                                label = "Gross Sales (${report.salesSummary.saleCount} sales)",
                                value = CurrencyFormatter.formatKobo(report.salesSummary.grossSalesKobo, currency)
                            )
                            if (report.salesSummary.discountTotalKobo > 0L) {
                                ReportLineRow(
                                    label = "Less: Discounts",
                                    value = "-${CurrencyFormatter.formatKobo(report.salesSummary.discountTotalKobo, currency)}",
                                    valueColor = AmberWarning
                                )
                            }
                            ReportLineRow(
                                label = "Net Sales",
                                value = CurrencyFormatter.formatKobo(report.salesSummary.netSalesKobo, currency),
                                isBold = true
                            )
                            ReportLineRow(
                                label = "Less: Cost of Goods Sold (COGS)",
                                value = "-${CurrencyFormatter.formatKobo(report.salesSummary.totalCogsKobo, currency)}",
                                valueColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            HorizontalDivider()
                            ReportLineRow(
                                label = "Gross Profit (Net Sales - COGS)",
                                value = CurrencyFormatter.formatKobo(report.grossProfitKobo, currency),
                                valueColor = if (report.grossProfitKobo >= 0L) ProfitEmerald else ExpenseCrimson,
                                isBold = true
                            )
                            ReportLineRow(
                                label = "Less: Operating Expenses",
                                value = "-${CurrencyFormatter.formatKobo(report.operatingExpensesKobo, currency)}",
                                valueColor = ExpenseCrimson
                            )
                            HorizontalDivider()
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Estimated Operating Profit",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = CurrencyFormatter.formatKobo(report.estimatedOperatingProfitKobo, currency),
                                    style = FinancialTextStyles.cardAmount,
                                    color = if (report.estimatedOperatingProfitKobo >= 0L) ProfitEmerald else ExpenseCrimson
                                )
                            }
                        }
                    }
                }

                // Cash Collected vs Credit & Inventory Purchases
                item {
                    BizTrackCard {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Cash Flow & Credit Breakdown",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            ReportLineRow(
                                label = "Cash Received from Sales",
                                value = CurrencyFormatter.formatKobo(report.salesSummary.cashCollectedKobo, currency),
                                valueColor = ProfitEmerald
                            )
                            ReportLineRow(
                                label = "Bank Transfer Received",
                                value = CurrencyFormatter.formatKobo(report.salesSummary.transferCollectedKobo, currency),
                                valueColor = ProfitEmerald
                            )
                            ReportLineRow(
                                label = "Customer Debt Repayments",
                                value = CurrencyFormatter.formatKobo(report.repaymentsCollectedKobo, currency),
                                valueColor = ProfitEmerald
                            )
                            HorizontalDivider()
                            ReportLineRow(
                                label = "Total Cash & Transfer Inflow",
                                value = CurrencyFormatter.formatKobo(report.totalCashInflowKobo, currency),
                                isBold = true
                            )
                            ReportLineRow(
                                label = "Credit Sales Issued (Not Cash)",
                                value = CurrencyFormatter.formatKobo(report.salesSummary.creditIssuedKobo, currency),
                                valueColor = CreditBlue
                            )
                            ReportLineRow(
                                label = "Inventory Restock Purchases",
                                value = CurrencyFormatter.formatKobo(report.restockPurchasesKobo, currency),
                                valueColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Expense Breakdown
                item { SectionHeaderRow(title = "Operating Expense Breakdown") }
                if (report.expenseBreakdown.isEmpty()) {
                    item {
                        BizTrackCard {
                            Text(
                                text = "No operating expenses recorded for this period.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    val totalExp = report.operatingExpensesKobo.coerceAtLeast(1L)
                    items(report.expenseBreakdown, key = { it.category }) { item ->
                        val cat = ExpenseCategory.fromString(item.category)
                        val ratio = (item.totalKobo.toFloat() / totalExp.toFloat()).coerceIn(0f, 1f)
                        BizTrackCard {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${cat.displayName} (${item.count})",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = CurrencyFormatter.formatKobo(item.totalKobo, currency),
                                        style = FinancialTextStyles.rowAmount,
                                        color = ExpenseCrimson
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { ratio },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(50)),
                                    color = ExpenseCrimson,
                                    trackColor = ExpenseCrimson.copy(alpha = 0.14f)
                                )
                            }
                        }
                    }
                }

                // Best-Selling Products
                item { SectionHeaderRow(title = "Best-Selling Products") }
                if (report.bestSellingProducts.isEmpty()) {
                    item {
                        BizTrackCard {
                            EmptyStatePanel(
                                title = "No Product Sales Yet",
                                message = "Best-selling products and their margins will rank here once sales are recorded.",
                                icon = Icons.Filled.TrendingUp
                            )
                        }
                    }
                } else {
                    items(report.bestSellingProducts, key = { it.productId }) { item ->
                        val itemProfit = item.grossRevenueKobo - item.totalCogsKobo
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
                                        text = item.productName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${item.totalQtySold} units sold • Profit ${CurrencyFormatter.formatKobo(itemProfit, currency)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = CurrencyFormatter.formatKobo(item.grossRevenueKobo, currency),
                                    style = FinancialTextStyles.rowAmount,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }

                // Outstanding Customer Balances
                item {
                    SectionHeaderRow(
                        title = "Outstanding Customer Balances (${CurrencyFormatter.formatKobo(state.totalOutstandingDebtKobo, currency)})"
                    )
                }
                if (state.debtors.isEmpty()) {
                    item {
                        BizTrackCard {
                            EmptyStatePanel(
                                title = "No Outstanding Debts",
                                message = "All registered customer accounts are currently settled.",
                                icon = Icons.Filled.AccountBalanceWallet
                            )
                        }
                    }
                } else {
                    items(state.debtors, key = { it.id }) { customer ->
                        BizTrackCard {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(customer.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        customer.phoneNumber,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = CurrencyFormatter.formatKobo(customer.outstandingDebtKobo, currency),
                                    style = FinancialTextStyles.rowAmount,
                                    color = CreditBlue
                                )
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun ReportLineRow(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    isBold: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (isBold) FontWeight.Bold else FontWeight.Normal,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = FinancialTextStyles.rowAmount,
            fontWeight = if (isBold) FontWeight.Bold else FontWeight.Medium,
            color = valueColor
        )
    }
}
