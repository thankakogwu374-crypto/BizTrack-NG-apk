package com.example.ui.navigation

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.PointOfSale
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.AppContainer
import com.example.ui.screens.customers.CustomersScreen
import com.example.ui.screens.dashboard.DashboardScreen
import com.example.ui.screens.expenses.ExpensesScreen
import com.example.ui.screens.inventory.InventoryScreen
import com.example.ui.screens.products.ProductsScreen
import com.example.ui.screens.reports.ReportsScreen
import com.example.ui.screens.sales.ReceiptDialog
import com.example.ui.screens.sales.SalesScreen
import com.example.ui.screens.settings.SettingsScreen
import com.example.ui.viewmodel.CustomersViewModel
import com.example.ui.viewmodel.DashboardViewModel
import com.example.ui.viewmodel.ExpensesViewModel
import com.example.ui.viewmodel.InventoryViewModel
import com.example.ui.viewmodel.ProductsViewModel
import com.example.ui.viewmodel.ReportsViewModel
import com.example.ui.viewmodel.SalesViewModel
import com.example.ui.viewmodel.SettingsViewModel

object BizTrackRoutes {
    const val DASHBOARD = "dashboard"
    const val SALES = "sales"
    const val PRODUCTS = "products"
    const val CUSTOMERS = "customers"
    const val REPORTS = "reports"
    const val EXPENSES = "expenses"
    const val INVENTORY = "inventory"
    const val SETTINGS = "settings"
}

private data class TopLevelDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val topLevelDestinations = listOf(
    TopLevelDestination(BizTrackRoutes.DASHBOARD, "Home", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    TopLevelDestination(BizTrackRoutes.SALES, "Sales", Icons.Filled.PointOfSale, Icons.Outlined.PointOfSale, "nav_sales"),
    TopLevelDestination(BizTrackRoutes.PRODUCTS, "Products", Icons.Filled.Inventory2, Icons.Outlined.Inventory2, "nav_products"),
    TopLevelDestination(BizTrackRoutes.CUSTOMERS, "Customers", Icons.Filled.People, Icons.Outlined.People, "nav_customers"),
    TopLevelDestination(BizTrackRoutes.REPORTS, "Reports", Icons.Filled.Assessment, Icons.Outlined.Assessment, "nav_reports")
)

@Composable
fun BizTrackMainScaffold(
    container: AppContainer,
    onLockApp: () -> Unit
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val dashboardVm: DashboardViewModel = viewModel(
        factory = DashboardViewModel.Factory(container.repository, container.sessionPreferences)
    )
    val productsVm: ProductsViewModel = viewModel(
        factory = ProductsViewModel.Factory(container.repository)
    )
    val salesVm: SalesViewModel = viewModel(
        factory = SalesViewModel.Factory(container.repository)
    )
    val expensesVm: ExpensesViewModel = viewModel(
        factory = ExpensesViewModel.Factory(container.repository)
    )
    val customersVm: CustomersViewModel = viewModel(
        factory = CustomersViewModel.Factory(container.repository)
    )
    val inventoryVm: InventoryViewModel = viewModel(
        factory = InventoryViewModel.Factory(container.repository)
    )
    val reportsVm: ReportsViewModel = viewModel(
        factory = ReportsViewModel.Factory(container.repository)
    )
    val settingsVm: SettingsViewModel = viewModel(
        factory = SettingsViewModel.Factory(
            container.repository,
            container.backupRepository,
            container.sessionPreferences
        )
    )

    var openProductEditorOnLaunch by remember { mutableStateOf(false) }
    var openExpenseEditorOnLaunch by remember { mutableStateOf(false) }
    var openCustomerEditorOnLaunch by remember { mutableStateOf(false) }

    val dashboardState by dashboardVm.uiState.collectAsStateWithLifecycle()
    val salesState by salesVm.uiState.collectAsStateWithLifecycle()
    val currencySymbol = dashboardState.business?.currencySymbol ?: "₦"

    val showTopLevelChrome = currentRoute in topLevelDestinations.map { it.route }

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (showTopLevelChrome && !useNavRail) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        topLevelDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label, maxLines = 1) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (showTopLevelChrome && useNavRail) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                        topLevelDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label) }
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = BizTrackRoutes.DASHBOARD,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(BizTrackRoutes.DASHBOARD) {
                        DashboardScreen(
                            state = dashboardState,
                            onNewSale = { navigateTopLevel(BizTrackRoutes.SALES) },
                            onAddProduct = {
                                openProductEditorOnLaunch = true
                                navigateTopLevel(BizTrackRoutes.PRODUCTS)
                            },
                            onAddExpense = {
                                openExpenseEditorOnLaunch = true
                                navController.navigate(BizTrackRoutes.EXPENSES)
                            },
                            onAddCustomer = {
                                openCustomerEditorOnLaunch = true
                                navigateTopLevel(BizTrackRoutes.CUSTOMERS)
                            },
                            onOpenInventory = { navController.navigate(BizTrackRoutes.INVENTORY) },
                            onOpenExpenses = { navController.navigate(BizTrackRoutes.EXPENSES) },
                            onOpenCustomers = { navigateTopLevel(BizTrackRoutes.CUSTOMERS) },
                            onOpenReports = { navigateTopLevel(BizTrackRoutes.REPORTS) },
                            onOpenSettings = { navController.navigate(BizTrackRoutes.SETTINGS) },
                            onOpenReceipt = { saleId -> salesVm.showReceipt(saleId) },
                            onLockApp = onLockApp
                        )
                    }

                    composable(BizTrackRoutes.SALES) {
                        SalesScreen(
                            state = salesState,
                            business = dashboardState.business,
                            onSearchChange = salesVm::onSearchChange,
                            onAddToCart = salesVm::addToCart,
                            onUpdateCartQty = salesVm::updateCartQuantity,
                            onClearCart = salesVm::clearCart,
                            onUpdateDiscountKobo = salesVm::updateDiscountKobo,
                            onCompleteSale = salesVm::completeSale,
                            onShowReceipt = salesVm::showReceipt,
                            onDismissReceipt = salesVm::dismissReceipt,
                            onClearError = salesVm::clearError
                        )
                    }

                    composable(BizTrackRoutes.PRODUCTS) {
                        val productsState by productsVm.uiState.collectAsStateWithLifecycle()
                        ProductsScreen(
                            state = productsState,
                            currencySymbol = currencySymbol,
                            openEditorImmediately = openProductEditorOnLaunch,
                            onConsumeOpenEditor = { openProductEditorOnLaunch = false },
                            onSearchChange = productsVm::onSearchChange,
                            onToggleShowArchived = productsVm::toggleShowArchived,
                            onSaveProduct = productsVm::saveProduct,
                            onDeleteOrArchiveProduct = productsVm::deleteOrArchiveProduct,
                            onRestoreProduct = productsVm::restoreProduct,
                            onClearMessages = productsVm::clearMessages
                        )
                    }

                    composable(BizTrackRoutes.CUSTOMERS) {
                        val customersState by customersVm.uiState.collectAsStateWithLifecycle()
                        CustomersScreen(
                            state = customersState,
                            currencySymbol = currencySymbol,
                            openEditorImmediately = openCustomerEditorOnLaunch,
                            onConsumeOpenEditor = { openCustomerEditorOnLaunch = false },
                            onSearchChange = customersVm::onSearchChange,
                            onSetDebtorsOnly = customersVm::setDebtorsOnly,
                            onSelectCustomer = customersVm::selectCustomer,
                            onSaveCustomer = customersVm::saveCustomer,
                            onRecordRepayment = customersVm::recordRepayment,
                            onDeleteCustomer = customersVm::deleteCustomer,
                            onClearMessages = customersVm::clearMessages
                        )
                    }

                    composable(BizTrackRoutes.REPORTS) {
                        val reportsState by reportsVm.uiState.collectAsStateWithLifecycle()
                        ReportsScreen(
                            state = reportsState,
                            onSelectPeriod = reportsVm::selectPeriod,
                            onOpenCustomer = { customerId ->
                                customersVm.selectCustomer(customerId)
                                navigateTopLevel(BizTrackRoutes.CUSTOMERS)
                            }
                        )
                    }

                    composable(BizTrackRoutes.EXPENSES) {
                        val expensesState by expensesVm.uiState.collectAsStateWithLifecycle()
                        ExpensesScreen(
                            state = expensesState,
                            currencySymbol = currencySymbol,
                            openEditorImmediately = openExpenseEditorOnLaunch,
                            onConsumeOpenEditor = { openExpenseEditorOnLaunch = false },
                            onBack = { navController.popBackStack() },
                            onSelectCategory = expensesVm::selectCategory,
                            onRecordExpense = expensesVm::recordExpense,
                            onDeleteExpense = expensesVm::deleteExpense,
                            onClearMessages = expensesVm::clearMessages
                        )
                    }

                    composable(BizTrackRoutes.INVENTORY) {
                        val inventoryState by inventoryVm.uiState.collectAsStateWithLifecycle()
                        InventoryScreen(
                            state = inventoryState,
                            currencySymbol = currencySymbol,
                            onBack = { navController.popBackStack() },
                            onSelectFilter = inventoryVm::selectFilter,
                            onRecordRestock = inventoryVm::recordRestockPurchase,
                            onRecordAdjustment = inventoryVm::recordAdjustment,
                            onClearMessages = inventoryVm::clearMessages
                        )
                    }

                    composable(BizTrackRoutes.SETTINGS) {
                        val context = LocalContext.current
                        val settingsState by settingsVm.uiState.collectAsStateWithLifecycle()
                        SettingsScreen(
                            state = settingsState,
                            onBack = { navController.popBackStack() },
                            onUpdateProfile = settingsVm::updateBusinessProfile,
                            onUpdateCurrency = settingsVm::updateCurrencyDisplay,
                            onToggleDarkTheme = settingsVm::setDarkTheme,
                            onSetupOrChangePin = settingsVm::setupOrChangePin,
                            onDisablePin = settingsVm::disablePin,
                            onExportBackup = { uri -> settingsVm.exportBackupToUri(context, uri) },
                            onRestoreBackup = { uri -> settingsVm.restoreBackupFromUri(context, uri) },
                            onRunInventoryAudit = { settingsVm.runInventoryAuditNow(context) },
                            onClearMessages = settingsVm::clearMessages
                        )
                    }
                }
            }
        }
    }

    // Allow viewing recent receipt directly from Dashboard as well
    if (currentRoute == BizTrackRoutes.DASHBOARD) {
        salesState.completedSaleReceipt?.let { receipt ->
            ReceiptDialog(
                saleWithItems = receipt,
                business = dashboardState.business,
                onDismiss = salesVm::dismissReceipt
            )
        }
    }
}
