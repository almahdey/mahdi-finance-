package com.mahdi.finance.ui.main

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.RequestQuote
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.mahdi.finance.Prefs
import com.mahdi.finance.R
import com.mahdi.finance.data.TxnType
import com.mahdi.finance.security.SessionManager
import com.mahdi.finance.ui.screens.AccountDetailScreen
import com.mahdi.finance.ui.screens.AccountsScreen
import com.mahdi.finance.ui.screens.AdvanceBridgeScreen
import com.mahdi.finance.ui.screens.AnalysisScreen
import com.mahdi.finance.ui.screens.BackupScreen
import com.mahdi.finance.ui.screens.BudgetsScreen
import com.mahdi.finance.ui.screens.CalendarScreen
import com.mahdi.finance.ui.screens.CategoriesScreen
import com.mahdi.finance.ui.screens.CurrenciesScreen
import com.mahdi.finance.ui.screens.DebtsScreen
import com.mahdi.finance.ui.screens.EmployerDetailScreen
import com.mahdi.finance.ui.screens.EmployersScreen
import com.mahdi.finance.ui.screens.GoalsScreen
import com.mahdi.finance.ui.screens.HomeScreen
import com.mahdi.finance.ui.screens.InvestmentsScreen
import com.mahdi.finance.ui.screens.MoreScreen
import com.mahdi.finance.ui.screens.NewAccountScreen
import com.mahdi.finance.ui.screens.SecurityScreen
import com.mahdi.finance.ui.screens.SettingsScreen
import com.mahdi.finance.ui.screens.TransactionDetailScreen
import com.mahdi.finance.ui.screens.TransactionsScreen
import com.mahdi.finance.ui.screens.TxnFormScreen
import com.mahdi.finance.ui.theme.Mf

object Routes {
    const val HOME = "home"
    const val ANALYSIS = "analysis"
    const val CALENDAR = "calendar"
    const val MORE = "more"
    fun form(type: TxnType, txnId: Long? = null, extra: String? = null) =
        "form/${type.name}?txn=${txnId ?: -1}&extra=${extra ?: ""}"
    fun account(id: Long) = "account/$id"
    fun txn(id: Long) = "txn/$id"
    fun employer(id: Long) = "employer/$id"
}

private data class Tab(val route: String, val label: Int, val icon: ImageVector)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScaffold(session: SessionManager, prefs: Prefs, activity: FragmentActivity) {
    val vm: MainViewModel = viewModel { MainViewModel(session, prefs) }
    val nav = rememberNavController()
    var quickAdd by remember { mutableStateOf(false) }
    val backStack by nav.currentBackStackEntryAsState()
    val current = backStack?.destination?.route
    val tabs = listOf(
        Tab(Routes.HOME, R.string.tab_home, Icons.Filled.Home),
        Tab(Routes.ANALYSIS, R.string.tab_analysis, Icons.Filled.BarChart),
        Tab("quick", R.string.tab_quick_add, Icons.Filled.Add),
        Tab(Routes.CALENDAR, R.string.tab_calendar, Icons.Filled.CalendarMonth),
        Tab(Routes.MORE, R.string.tab_more, Icons.Filled.MoreHoriz),
    )
    val showBar = current in setOf(Routes.HOME, Routes.ANALYSIS, Routes.CALENDAR, Routes.MORE)

    Scaffold(
        containerColor = Mf.bg,
        bottomBar = {
            if (showBar) {
                NavigationBar(containerColor = Mf.surface1) {
                    tabs.forEach { t ->
                        if (t.route == "quick") {
                            NavigationBarItem(
                                selected = false,
                                onClick = { quickAdd = true },
                                icon = {
                                    Box(Modifier.size(46.dp).clip(CircleShape).background(Mf.gold), contentAlignment = Alignment.Center) {
                                        Icon(t.icon, stringResource(t.label), tint = Mf.bg)
                                    }
                                },
                                label = { Text(stringResource(t.label)) },
                            )
                        } else {
                            NavigationBarItem(
                                selected = current == t.route,
                                onClick = {
                                    nav.navigate(t.route) {
                                        popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = { Icon(t.icon, null) },
                                label = { Text(stringResource(t.label)) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = Mf.gold, selectedTextColor = Mf.gold, indicatorColor = Mf.surface3,
                                    unselectedIconColor = Mf.textSecondary, unselectedTextColor = Mf.textSecondary,
                                ),
                            )
                        }
                    }
                }
            }
        },
    ) { pad ->
        NavHost(nav, startDestination = Routes.HOME, modifier = Modifier.padding(pad)) {
            composable(Routes.HOME) { HomeScreen(vm, nav) }
            composable(Routes.ANALYSIS) { AnalysisScreen(vm, nav) }
            composable(Routes.CALENDAR) { CalendarScreen(vm, nav) }
            composable(Routes.MORE) { MoreScreen(vm, nav, session) }
            composable(
                "form/{type}?txn={txn}&extra={extra}",
                arguments = listOf(
                    navArgument("type") { type = NavType.StringType },
                    navArgument("txn") { type = NavType.LongType; defaultValue = -1L },
                    navArgument("extra") { type = NavType.StringType; defaultValue = "" },
                ),
            ) { e ->
                val type = TxnType.valueOf(e.arguments?.getString("type") ?: "EXPENSE")
                val txn = e.arguments?.getLong("txn")?.takeIf { it > 0 }
                TxnFormScreen(vm, nav, type, txn, e.arguments?.getString("extra").orEmpty())
            }
            composable("accounts") { AccountsScreen(vm, nav) }
            composable("account_new") { NewAccountScreen(vm, nav) }
            composable("account/{id}", arguments = listOf(navArgument("id") { type = NavType.LongType })) { e ->
                AccountDetailScreen(vm, nav, e.arguments!!.getLong("id"))
            }
            composable("transactions") { TransactionsScreen(vm, nav) }
            composable("txn/{id}", arguments = listOf(navArgument("id") { type = NavType.LongType })) { e ->
                TransactionDetailScreen(vm, nav, e.arguments!!.getLong("id"))
            }
            composable("employers") { EmployersScreen(vm, nav) }
            composable("employer/{id}", arguments = listOf(navArgument("id") { type = NavType.LongType })) { e ->
                EmployerDetailScreen(vm, nav, e.arguments!!.getLong("id"))
            }
            composable("advances") { AdvanceBridgeScreen(vm, nav) }
            composable("debts") { DebtsScreen(vm, nav) }
            composable("goals") { GoalsScreen(vm, nav) }
            composable("budgets") { BudgetsScreen(vm, nav) }
            composable("investments") { InvestmentsScreen(vm, nav) }
            composable("currencies") { CurrenciesScreen(vm, nav) }
            composable("categories") { CategoriesScreen(vm, nav) }
            composable("security") { SecurityScreen(vm, nav, session, activity) }
            composable("settings") { SettingsScreen(vm, nav, activity) }
            composable("backup") { BackupScreen(vm, nav) }
        }
    }

    if (quickAdd) {
        ModalBottomSheet(onDismissRequest = { quickAdd = false }, containerColor = Mf.surface2) {
            QuickAddHub(nav) { quickAdd = false }
        }
    }
}

private data class QuickItem(val type: TxnType, val label: Int, val icon: ImageVector)

@Composable
private fun QuickAddHub(nav: NavHostController, close: () -> Unit) {
    val items = listOf(
        QuickItem(TxnType.EXPENSE, R.string.qa_expense, Icons.Filled.ShoppingCart),
        QuickItem(TxnType.INCOME, R.string.qa_income, Icons.AutoMirrored.Filled.TrendingUp),
        QuickItem(TxnType.TRANSFER, R.string.qa_transfer, Icons.Filled.SwapHoriz),
        QuickItem(TxnType.EXCHANGE, R.string.qa_exchange, Icons.Filled.CurrencyExchange),
        QuickItem(TxnType.WORK, R.string.qa_work, Icons.Filled.Timer),
        QuickItem(TxnType.WAGE_PAYMENT, R.string.qa_wage_payment, Icons.Filled.Payments),
        QuickItem(TxnType.ADVANCE, R.string.qa_advance, Icons.Filled.RequestQuote),
        QuickItem(TxnType.DEBT, R.string.qa_debt, Icons.Filled.Handshake),
        QuickItem(TxnType.INVEST, R.string.qa_invest, Icons.AutoMirrored.Filled.ShowChart),
        QuickItem(TxnType.INVEST_INCOME, R.string.qa_invest_income, Icons.Filled.Savings),
        QuickItem(TxnType.OPENING, R.string.qa_opening, Icons.Filled.AccountBalanceWallet),
    )
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).navigationBarsPadding()) {
        Text(stringResource(R.string.quick_add_title), style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(12.dp))
        LazyVerticalGrid(columns = GridCells.Fixed(4), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(items) { q ->
                Column(
                    Modifier.clip(RoundedCornerShape(14.dp)).background(Mf.surface1).clickable {
                        close()
                        nav.navigate(Routes.form(q.type))
                    }.padding(vertical = 14.dp, horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(q.icon, null, tint = if (q.type == TxnType.EXPENSE) Mf.gold else Mf.textPrimary)
                    Spacer(Modifier.height(6.dp))
                    Text(stringResource(q.label), style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center, maxLines = 2)
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
fun MaskToggleRow(vm: MainViewModel) {
    val hide by vm.prefs.hideBalances.collectAsState()
    Row(Modifier.clickable { vm.prefs.setHide(!hide) }, verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(if (hide) R.string.show_balances else R.string.hide_balances), color = Mf.textSecondary, style = MaterialTheme.typography.labelMedium)
        Spacer(Modifier.width(4.dp))
    }
}
