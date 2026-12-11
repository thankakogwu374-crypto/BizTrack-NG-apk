package com.example.ui.screens.dashboard

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AddBox
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.dao.SaleWithItems
import com.example.data.local.entity.SalePaymentMode
import com.example.ui.components.BizTrackCard
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.MetricKpiTile
import com.example.ui.components.SectionHeaderRow
import com.example.ui.components.StatusBadge
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.AmberWarningBg
import com.example.ui.theme.CreditBlue
import com.example.ui.theme.ExpenseCrimson
import com.example.ui.theme.FinancialTextStyles
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.ForestGreenDark
import com.example.ui.theme.MintBright
import com.example.ui.theme.ProfitEmerald
import com.example.ui.theme.ProfitEmeraldBg
import com.example.ui.viewmodel.DashboardUiState
import com.example.util.CurrencyFormatter
import com.example.util.DateUtils

@Composable
fun DashboardScreen(
    state: DashboardUiState,
    onNewSale: () -> Unit,
    onAddProduct: () -> Unit,
    onAddExpense: () -> Unit,
    onAddCustomer: () -> Unit,
    onOpenInventory: () -> Unit,
    onOpenExpenses: () -> Unit,
    onOpenCustomers: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenReceipt: (Long) -> Unit,
    onLockApp: () -> Unit
) {
    val currency = state.business?.currencySymbol ?: "₦"

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Store Top Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = state.business?.businessName ?: "BizTrack NG",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${state.business?.businessType ?: "Provision Store"} • Offline Ledger",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (state.business?.pinEnabled == true) {
                        IconButton(
                            onClick = onLockApp,
                            modifier = Modifier.testTag("dashboard_lock_button")
                        ) {
                            Icon(Icons.Filled.Lock, contentDescription = "Lock App")
                        }
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("dashboard_settings_button")
                    ) {
                        Icon(Icons.Filled.Settings, contentDescription = "Settings")
                    }
                }
            }
        }

        // Hero Profit & Sales Card
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = ForestGreen,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .background(
                            Brush.linearGradient(
                                colors = listOf(ForestGreenDark, ForestGreen)
                            )
                        )
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Today's Net Sales",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.78f)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = CurrencyFormatter.formatKobo(state.todaySalesKobo, currency),
                                style = FinancialTextStyles.heroAmount,
                                color = Color.White
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MintBright.copy(alpha = 0.18f),
                            onClick = onOpenReports
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Assessment,
                                    contentDescription = null,
                                    tint = MintBright,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Reports",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MintBright,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    // Estimated Operating Profit Strip
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White.copy(alpha = 0.10f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Est. Operating Profit",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White.copy(alpha = 0.80f)
                                )
                                Text(
                                    text = "Net Sales - COGS - Expenses",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.62f)
                                )
                            }
                            Text(
                                text = CurrencyFormatter.formatKobo(state.todayOperatingProfitKobo, currency),
                                style = FinancialTextStyles.cardAmount,
                                color = if (state.todayOperatingProfitKobo >= 0L) MintBright else Color(0xFFFCA5A5)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "Cash & Transfer",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.72f)
                            )
                            Text(
                                text = CurrencyFormatter.formatKobo(state.todayCashAndTransferKobo, currency),
                                style = FinancialTextStyles.rowAmount,
                                color = Color.White
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "Credit Issued Today",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.72f)
                            )
                            Text(
                                text = CurrencyFormatter.formatKobo(state.todayCreditSalesKobo, currency),
                                style = FinancialTextStyles.rowAmount,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }

        // Quick Actions Row
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeaderRow(title = "Quick Actions")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionTile(
                        label = "New Sale",
                        icon = Icons.Filled.PointOfSale,
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_new_sale"),
                        onClick = onNewSale
                    )
                    QuickActionTile(
                        label = "Add Product",
                        icon = Icons.Filled.AddBox,
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_add_product"),
                        onClick = onAddProduct
                    )
                    QuickActionTile(
                        label = "Add Expense",
                        icon = Icons.Filled.ReceiptLong,
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_add_expense"),
                        onClick = onAddExpense
                    )
                    QuickActionTile(
                        label = "Add Customer",
                        icon = Icons.Filled.PersonAdd,
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_add_customer"),
                        onClick = onAddCustomer
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        onClick = onOpenExpenses,
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dashboard_open_expenses")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ReceiptLong,
                                contentDescription = null,
                                tint = ExpenseCrimson,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Expenses Ledger",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Surface(
                        onClick = onOpenInventory,
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dashboard_open_inventory")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Inventory2,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Stock & Restock",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Financial & Inventory KPI Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeaderRow(title = "Today's Snapshot")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricKpiTile(
                        title = "Today's Expenses",
                        valueText = CurrencyFormatter.formatKobo(state.todayExpensesKobo, currency),
                        icon = Icons.Filled.ReceiptLong,
                        accentColor = ExpenseCrimson,
                        subtitle = "Operating costs",
                        onClick = onOpenExpenses,
                        modifier = Modifier.weight(1f)
                    )
                    MetricKpiTile(
                        title = "Cost of Goods Sold",
                        valueText = CurrencyFormatter.formatKobo(state.todayCogsKobo, currency),
                        icon = Icons.Filled.TrendingUp,
                        accentColor = MaterialTheme.colorScheme.primary,
                        subtitle = "Gross profit ${CurrencyFormatter.formatKoboCompact(state.todayGrossProfitKobo, currency)}",
                        onClick = onOpenReports,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricKpiTile(
                        title = "Customer Debts",
                        valueText = CurrencyFormatter.formatKobo(state.outstandingDebtKobo, currency),
                        icon = Icons.Filled.AccountBalanceWallet,
                        accentColor = CreditBlue,
                        subtitle = "Tap to collect",
                        onClick = onOpenCustomers,
                        modifier = Modifier.weight(1f)
                    )
                    MetricKpiTile(
                        title = "Stock Health",
                        valueText = "${state.totalProductsCount} items",
                        icon = Icons.Filled.Inventory2,
                        accentColor = if (state.lowStockCount > 0) AmberWarning else ProfitEmerald,
                        subtitle = if (state.lowStockCount > 0) "${state.lowStockCount} low-stock alert(s)" else "All stock healthy",
                        onClick = onOpenInventory,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Low-Stock Alert Card (only when low stock exists)
        if (state.lowStockProducts.isNotEmpty()) {
            item {
                BizTrackCard(
                    containerColor = AmberWarningBg.copy(alpha = 0.45f),
                    borderColor = AmberWarning.copy(alpha = 0.45f)
                ) {
                    Column(
                        modifier = Modifier
                            .clickable(onClick = onOpenInventory)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.WarningAmber,
                                contentDescription = null,
                                tint = AmberWarning
                            )
                            Text(
                                text = "Low-Stock Products (${state.lowStockProducts.size})",
                                style = MaterialTheme.typography.titleSmall,
                                color = AmberWarning,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        state.lowStockProducts.take(3).forEach { product ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = product.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "${product.stockQuantity} left (min ${product.lowStockThreshold})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = AmberWarning,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }

        // Recent Transactions
        item {
            SectionHeaderRow(
                title = "Recent Transactions",
                actionLabel = "New Sale",
                onActionClick = onNewSale
            )
        }

        if (state.recentSales.isEmpty()) {
            item {
                BizTrackCard {
                    EmptyStatePanel(
                        title = "No Sales Yet Today",
                        message = "Record your first sale to automatically track revenue, cost of goods sold, and inventory.",
                        icon = Icons.Filled.AddShoppingCart,
                        showStoreIllustration = true,
                        actionLabel = "Record Sale",
                        onAction = onNewSale
                    )
                }
            }
        } else {
            items(state.recentSales, key = { it.sale.id }) { saleWithItems ->
                RecentSaleRowCard(
                    saleWithItems = saleWithItems,
                    currencySymbol = currency,
                    onClick = { onOpenReceipt(saleWithItems.sale.id) }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun QuickActionTile(
    label: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(82.dp),
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        border = if (containerColor == MaterialTheme.colorScheme.surface) {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
        } else null
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = contentColor,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun RecentSaleRowCard(
    saleWithItems: SaleWithItems,
    currencySymbol: String,
    onClick: () -> Unit
) {
    val sale = saleWithItems.sale
    val mode = SalePaymentMode.fromString(sale.paymentMode)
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
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.ReceiptLong,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = sale.receiptNumber,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = buildString {
                            append("${saleWithItems.items.sumOf { it.quantity }} item(s)")
                            sale.customerNameSnapshot?.let { append(" • $it") }
                            append(" • ${DateUtils.formatTime(sale.soldAt)}")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = CurrencyFormatter.formatKobo(sale.netTotalKobo, currencySymbol),
                    style = FinancialTextStyles.rowAmount,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                StatusBadge(
                    text = mode.displayName,
                    containerColor = if (sale.creditAmountKobo > 0L) AmberWarningBg else ProfitEmeraldBg,
                    contentColor = if (sale.creditAmountKobo > 0L) AmberWarning else ProfitEmerald
                )
            }
        }
    }
}
