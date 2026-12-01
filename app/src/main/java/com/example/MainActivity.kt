package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.LedgerViewModel
import com.example.ui.components.PinLockScreen
import com.example.ui.screens.*
import com.example.ui.theme.AlIdariProTheme

sealed class AppDestination(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    data object Home : AppDestination("home", "الرئيسية", Icons.Default.FolderCopy)
    data object Invoices : AppDestination("invoices", "الفواتير", Icons.Default.ReceiptLong)
    data object Cashboxes : AppDestination("cashboxes", "الصناديق", Icons.Default.AccountBalanceWallet)
    data object Purchases : AppDestination("purchases", "الشراء", Icons.Default.ShoppingBag)
    data object Settings : AppDestination("settings", "الإعدادات", Icons.Default.Settings)
}

object AppRoutes {
    const val FOLDER_DETAIL = "folder/{folderId}"
    const val ACCOUNT_DETAIL = "account/{accountId}"
    const val INVOICE_EDITOR = "invoice_editor?invoiceId={invoiceId}"
    const val WEEKLY_FILTER = "weekly_filter/{filterId}"
    const val STATS = "stats"
    const val PRIVATE_ACCOUNTS = "private_accounts"
    const val TRASH = "trash"

    fun folderDetail(id: String) = "folder/$id"
    fun accountDetail(id: String) = "account/$id"
    fun invoiceEditor(id: String? = null) = if (id == null) "invoice_editor" else "invoice_editor?invoiceId=$id"
    fun weeklyFilter(id: String) = "weekly_filter/$id"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: LedgerViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val isUnlocked by viewModel.isUnlocked.collectAsStateWithLifecycle()
            val snackbarHostState = remember { SnackbarHostState() }

            LaunchedEffect(Unit) {
                viewModel.events.collect { msg ->
                    snackbarHostState.showSnackbar(msg)
                }
            }

            AlIdariProTheme(
                themeMode = uiState.settings.themeMode,
                fontScale = uiState.settings.fontScale
            ) {
                if (uiState.settings.appPinEnabled && !isUnlocked) {
                    PinLockScreen(onSubmitPin = { pin -> viewModel.unlockWithPin(pin) })
                } else {
                    MainAppShell(
                        viewModel = viewModel,
                        snackbarHostState = snackbarHostState
                    )
                }
            }
        }
    }
}

@Composable
private fun MainAppShell(
    viewModel: LedgerViewModel,
    snackbarHostState: SnackbarHostState
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val topDestinations = remember {
        listOf(
            AppDestination.Home,
            AppDestination.Invoices,
            AppDestination.Cashboxes,
            AppDestination.Purchases,
            AppDestination.Settings
        )
    }
    val showTopLevelNav = currentRoute in topDestinations.map { it.route }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 720.dp && showTopLevelNav

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (showTopLevelNav && !useRail) {
                    NavigationBar {
                        topDestinations.forEach { dest ->
                            NavigationBarItem(
                                selected = currentRoute == dest.route,
                                onClick = {
                                    navController.navigate(dest.route) {
                                        popUpTo(AppDestination.Home.route) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = { Icon(dest.icon, contentDescription = dest.label) },
                                label = { Text(dest.label, maxLines = 1) },
                                modifier = Modifier.testTag("nav_${dest.route}")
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
                if (useRail) {
                    NavigationRail {
                        topDestinations.forEach { dest ->
                            NavigationRailItem(
                                selected = currentRoute == dest.route,
                                onClick = {
                                    navController.navigate(dest.route) {
                                        popUpTo(AppDestination.Home.route) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = { Icon(dest.icon, contentDescription = dest.label) },
                                label = { Text(dest.label) }
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = AppDestination.Home.route,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(AppDestination.Home.route) {
                        HomeScreen(
                            uiState = uiState,
                            viewModel = viewModel,
                            onOpenFolder = { fid -> navController.navigate(AppRoutes.folderDetail(fid)) },
                            onOpenAccount = { aid -> navController.navigate(AppRoutes.accountDetail(aid)) },
                            onOpenStats = { navController.navigate(AppRoutes.STATS) },
                            onOpenPrivateAccounts = { navController.navigate(AppRoutes.PRIVATE_ACCOUNTS) }
                        )
                    }
                    composable(AppDestination.Invoices.route) {
                        InvoicesHubScreen(
                            uiState = uiState,
                            viewModel = viewModel,
                            onEditInvoice = { invId -> navController.navigate(AppRoutes.invoiceEditor(invId)) },
                            onOpenWeeklyFilter = { wfId -> navController.navigate(AppRoutes.weeklyFilter(wfId)) }
                        )
                    }
                    composable(AppDestination.Cashboxes.route) {
                        CashboxesScreen(uiState = uiState, viewModel = viewModel)
                    }
                    composable(AppDestination.Purchases.route) {
                        PurchasesScreen(uiState = uiState, viewModel = viewModel)
                    }
                    composable(AppDestination.Settings.route) {
                        SettingsScreen(
                            uiState = uiState,
                            viewModel = viewModel,
                            onOpenTrash = { navController.navigate(AppRoutes.TRASH) }
                        )
                    }
                    composable(
                        route = AppRoutes.FOLDER_DETAIL,
                        arguments = listOf(navArgument("folderId") { type = NavType.StringType })
                    ) { entry ->
                        val fid = entry.arguments?.getString("folderId") ?: ""
                        FolderDetailScreen(
                            folderId = fid,
                            uiState = uiState,
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() },
                            onOpenAccount = { aid -> navController.navigate(AppRoutes.accountDetail(aid)) },
                            onOpenInvoicesTab = {
                                navController.navigate(AppDestination.Invoices.route) {
                                    popUpTo(AppDestination.Home.route) { saveState = true }
                                    launchSingleTop = true
                                }
                            }
                        )
                    }
                    composable(
                        route = AppRoutes.ACCOUNT_DETAIL,
                        arguments = listOf(navArgument("accountId") { type = NavType.StringType })
                    ) { entry ->
                        val aid = entry.arguments?.getString("accountId") ?: ""
                        AccountDetailScreen(
                            accountId = aid,
                            uiState = uiState,
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable(
                        route = AppRoutes.INVOICE_EDITOR,
                        arguments = listOf(navArgument("invoiceId") { nullable = true; defaultValue = null })
                    ) { entry ->
                        val invId = entry.arguments?.getString("invoiceId")
                        InvoiceEditorScreen(
                            invoiceId = invId,
                            uiState = uiState,
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable(
                        route = AppRoutes.WEEKLY_FILTER,
                        arguments = listOf(navArgument("filterId") { type = NavType.StringType })
                    ) { entry ->
                        val wfId = entry.arguments?.getString("filterId") ?: ""
                        WeeklyFilterDetailScreen(
                            filterId = wfId,
                            uiState = uiState,
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable(AppRoutes.STATS) {
                        StatsScreen(
                            uiState = uiState,
                            onBack = { navController.popBackStack() },
                            onOpenAccount = { aid -> navController.navigate(AppRoutes.accountDetail(aid)) }
                        )
                    }
                    composable(AppRoutes.PRIVATE_ACCOUNTS) {
                        PrivateAccountsScreen(
                            uiState = uiState,
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() },
                            onOpenAccount = { aid -> navController.navigate(AppRoutes.accountDetail(aid)) }
                        )
                    }
                    composable(AppRoutes.TRASH) {
                        TrashBinScreen(
                            uiState = uiState,
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() }
                        )
                    }
                }
            }
        }
    }
}
