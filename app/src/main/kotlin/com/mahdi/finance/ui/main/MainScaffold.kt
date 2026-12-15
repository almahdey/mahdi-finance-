package com.mahdi.finance.ui.main

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.WindowInsets
import com.mahdi.finance.ui.design.LocalSheetsOpen
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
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
import com.mahdi.finance.ui.activity.ActivityScreen
import com.mahdi.finance.ui.activity.TxnDetailScreen
import com.mahdi.finance.ui.add.QuickAddOverlay
import com.mahdi.finance.ui.add.QuickRequest
import com.mahdi.finance.ui.design.Ic
import com.mahdi.finance.ui.design.UndoHost
import com.mahdi.finance.ui.home.HomeScreen
import com.mahdi.finance.ui.more.MoreScreen
import com.mahdi.finance.ui.more.SecurityScreen
import com.mahdi.finance.ui.more.SettingsScreen
import com.mahdi.finance.ui.plan.PlanningScreen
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
import com.mahdi.finance.ui.screens.InvestmentsScreen
import com.mahdi.finance.ui.screens.NewAccountScreen
import com.mahdi.finance.ui.screens.TxnFormScreen
import com.mahdi.finance.ui.theme.Mf
import com.mahdi.finance.ui.theme.MfType
import com.mahdi.finance.ui.wealth.WealthScreen

object Routes {
    const val HOME = "home"
    const val PLAN = "plan"
    const val ACTIVITY = "activity"
    const val WEALTH = "wealth"
    const val MORE = "more"
    const val ANALYSIS = "analysis"
    const val CALENDAR = "calendar"
    val PRIMARY = setOf(HOME, PLAN, ACTIVITY, WEALTH)
    fun form(type: TxnType, txnId: Long? = null, extra: String? = null) =
        "form/${type.name}?txn=${txnId ?: -1}&extra=${extra ?: ""}"
    fun account(id: Long) = "account/$id"
    fun txn(id: Long) = "txn/$id"
    fun employer(id: Long) = "employer/$id"
}

/** Navigation between the primary destinations: one entry each, state kept. */
fun NavHostController.goTab(route: String) = navigate(route) {
    popUpTo(graph.findStartDestination().id) { saveState = true }
    launchSingleTop = true
    restoreState = true
}

private data class Tab(val route: String, val label: Int, val icon: ImageVector, val iconOn: ImageVector, val tag: String)

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun MainScaffold(session: SessionManager, prefs: Prefs, activity: FragmentActivity) {
    val vm: MainViewModel = viewModel { MainViewModel(session, prefs) }
    val nav = rememberNavController()
    var quick by remember { mutableStateOf<QuickRequest?>(null) }
    val backStack by nav.currentBackStackEntryAsState()
    val current = backStack?.destination?.route
    val primary = current == null || current in Routes.PRIMARY
    val openQuick: (QuickRequest) -> Unit = { quick = it }
    val sheets = remember { mutableIntStateOf(0) }

    CompositionLocalProvider(LocalSheetsOpen provides sheets) {
    Box(Modifier.fillMaxSize().background(Mf.bg).semantics { testTagsAsResourceId = true }) {
        NavHost(nav, startDestination = Routes.HOME, modifier = Modifier.fillMaxSize().then(if (primary) Modifier else Modifier.navigationBarsPadding())) {
            composable(Routes.HOME) { HomeScreen(vm, nav, openQuick) }
            composable(Routes.PLAN) { PlanningScreen(vm, nav, openQuick) }
            composable(Routes.ACTIVITY) { ActivityScreen(vm, nav, openQuick) }
            composable(Routes.WEALTH) { WealthScreen(vm, nav, openQuick) }
            composable(Routes.MORE) { MoreScreen(vm, nav, session) }
            composable(Routes.ANALYSIS) { AnalysisScreen(vm, nav) }
            composable(Routes.CALENDAR) { CalendarScreen(vm, nav) }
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
            composable("txn/{id}", arguments = listOf(navArgument("id") { type = NavType.LongType })) { e ->
                TxnDetailScreen(vm, nav, e.arguments!!.getLong("id"))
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

        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth()) {
            UndoHost(vm.undo, Modifier.padding(bottom = 10.dp))
            if (primary && sheets.intValue == 0) CommandBar(current ?: Routes.HOME, onTab = { nav.goTab(it) }, onAdd = { quick = QuickRequest() })
        }

        quick?.let { req ->
            BackHandler { quick = null }
            QuickAddOverlay(vm, nav, req, onClose = { quick = null })
        }

        // Scrolled content never runs under the status icons: an opaque band, then a short fade.
        Column(Modifier.align(Alignment.TopCenter).fillMaxWidth()) {
            Box(Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars).background(Mf.bg))
            Box(Modifier.fillMaxWidth().height(12.dp).background(Brush.verticalGradient(listOf(Mf.bg, Mf.bg.copy(alpha = 0f)))))
        }
    }
    }
}

/**
 * The command bar: four destinations around the gold Add. The active destination wears the
 * "now" light under its label, the same light that marks today on every instrument.
 */
@Composable
private fun CommandBar(current: String, onTab: (String) -> Unit, onAdd: () -> Unit) {
    val tabs = listOf(
        Tab(Routes.HOME, R.string.tab_home, Ic.Home, Ic.HomeFill, "nav_home"),
        Tab(Routes.PLAN, R.string.tab_plan, Ic.Planning, Ic.PlanningFill, "nav_plan"),
        Tab("add", R.string.tab_quick_add, Ic.Plus, Ic.Plus, "nav_add"),
        Tab(Routes.ACTIVITY, R.string.tab_activity, Ic.Activity, Ic.Activity, "nav_activity"),
        Tab(Routes.WEALTH, R.string.tab_wealth, Ic.Wealth, Ic.WealthFill, "nav_wealth"),
    )
    Box(
        Modifier
            .fillMaxWidth()
            .drawBehind {
                // Content fades into the bar instead of meeting an edge.
                drawRect(Brush.verticalGradient(listOf(Color.Transparent, Mf.bg.copy(alpha = 0.92f), Mf.bg), startY = 0f, endY = 28.dp.toPx()))
                drawLine(Color.White.copy(alpha = 0.06f), Offset(0f, 18.dp.toPx()), Offset(size.width, 18.dp.toPx()), 1.dp.toPx())
            }
            .navigationBarsPadding()
            .padding(top = 18.dp, bottom = 6.dp),
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.Bottom) {
            tabs.forEach { t ->
                if (t.route == "add") {
                    Column(
                        Modifier.weight(1f).clip(CircleShape).clickable(role = Role.Button, onClick = onAdd).testTag(t.tag),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            Modifier
                                .offset(y = (-8).dp)
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(Mf.goldMetal)
                                .border(1.dp, Mf.goldBright.copy(alpha = 0.5f), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) { Icon(t.icon, stringResource(t.label), tint = Mf.onGold, modifier = Modifier.size(24.dp)) }
                        Text(stringResource(t.label), style = MfType.micro, color = Mf.gold, modifier = Modifier.offset(y = (-4).dp))
                    }
                } else {
                    val on = current == t.route
                    Column(
                        Modifier
                            .weight(1f)
                            .heightIn(min = 56.dp)
                            .clip(androidx.compose.foundation.shape.RoundedCornerShape(16.dp))
                            .clickable(role = Role.Tab) { onTab(t.route) }
                            .semantics { selected = on }
                            .testTag(t.tag)
                            .padding(top = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(if (on) t.iconOn else t.icon, null, tint = if (on) Mf.textPrimary else Mf.textTertiary, modifier = Modifier.size(24.dp))
                        Spacer(Modifier.height(4.dp))
                        Text(stringResource(t.label), style = MfType.micro, color = if (on) Mf.textPrimary else Mf.textTertiary, maxLines = 1)
                        Spacer(Modifier.height(4.dp))
                        Box(Modifier.size(4.dp).clip(CircleShape).background(if (on) Mf.gold else Color.Transparent))
                    }
                }
            }
        }
    }
}
