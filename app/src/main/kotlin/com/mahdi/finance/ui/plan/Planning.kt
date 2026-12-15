package com.mahdi.finance.ui.plan

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.mahdi.finance.R
import com.mahdi.finance.data.TxnType
import com.mahdi.finance.ledger.BudgetUse
import com.mahdi.finance.ledger.Flows
import com.mahdi.finance.ledger.GoalUse
import com.mahdi.finance.ledger.Upcoming
import com.mahdi.finance.money.Money
import com.mahdi.finance.ui.add.QuickRequest
import com.mahdi.finance.ui.design.Atmosphere
import com.mahdi.finance.ui.design.CashPath
import com.mahdi.finance.ui.design.Dates
import com.mahdi.finance.ui.design.Empty
import com.mahdi.finance.ui.design.Hairline
import com.mahdi.finance.ui.design.Ic
import com.mahdi.finance.ui.design.IconBadge
import com.mahdi.finance.ui.design.ListRow
import com.mahdi.finance.ui.design.MoneyText
import com.mahdi.finance.ui.design.PathStep
import com.mahdi.finance.ui.design.Progress
import com.mahdi.finance.ui.design.Ring
import com.mahdi.finance.ui.design.ScreenTitle
import com.mahdi.finance.ui.design.SectionHeader
import com.mahdi.finance.ui.design.TextAction
import com.mahdi.finance.ui.design.Visuals
import com.mahdi.finance.ui.design.moneyString
import com.mahdi.finance.ui.design.percentText
import com.mahdi.finance.ui.design.plain
import com.mahdi.finance.ui.design.rich
import com.mahdi.finance.ui.home.UpcomingRow
import com.mahdi.finance.ui.main.Dashboard
import com.mahdi.finance.ui.main.LedgerUi
import com.mahdi.finance.ui.main.MainViewModel
import com.mahdi.finance.ui.main.Routes
import com.mahdi.finance.ui.theme.Mf
import com.mahdi.finance.ui.theme.MfType
import java.time.YearMonth
import java.time.temporal.ChronoUnit

/**
 * Planning: this month against its limits, what you are saving toward, what you owe and are
 * owed, and what the next 30 days look like. Every line ends in the action that answers it.
 */
@Composable
fun PlanningScreen(vm: MainViewModel, nav: NavHostController, quick: (QuickRequest) -> Unit) {
    val ui by vm.ui.collectAsState()
    val dash by vm.dashboard.collectAsState()
    val hide by vm.prefs.hideBalances.collectAsState()
    val d = dash

    Atmosphere(warm = 0.6f) {
        LazyColumn(Modifier.fillMaxSize().testTag("planning"), contentPadding = PaddingValues(bottom = 128.dp)) {
            item { ScreenTitle(stringResource(R.string.tab_plan)) }
            if (d == null) return@LazyColumn
            item { MonthBlock(ui, d, hide) }

            // ---- Spending limits.
            item {
                SectionHeader(stringResource(R.string.limits_title), sub = stringResource(R.string.limits_sub), action = stringResource(R.string.manage), onAction = { nav.navigate("budgets") }, modifier = Modifier.padding(top = 20.dp))
            }
            if (d.budgets.isEmpty()) {
                item { Empty(stringResource(R.string.no_limits), action = stringResource(R.string.add_limit), onAction = { nav.navigate("budgets") }, icon = Ic.Pie) }
            } else {
                d.budgets.sortedByDescending { if (it.limitMinor > 0) it.spentMinor.toDouble() / it.limitMinor else 0.0 }.forEach { b ->
                    item(key = "b_${b.budgetId}") { BudgetLine(b, ui, d, hide, quick) }
                }
            }

            // ---- Goals.
            item {
                SectionHeader(stringResource(R.string.goals_title), action = stringResource(R.string.manage), onAction = { nav.navigate("goals") }, modifier = Modifier.padding(top = 20.dp))
            }
            if (d.goals.isEmpty()) {
                item { Empty(stringResource(R.string.no_goals_plain), action = stringResource(R.string.add_goal), onAction = { nav.navigate("goals") }, icon = Ic.Target) }
            } else {
                d.goals.forEach { g -> item(key = "g_${g.goalId}") { GoalLine(g, ui, d, hide) { nav.navigate("goals") } } }
            }

            // ---- What you owe and what you are owed.
            val owe = d.obligations.filter { it.kind == Upcoming.Kind.DEBT_TO_REPAY || it.kind == Upcoming.Kind.ADVANCE_TO_REPAY }
            val owed = d.obligations.filter { it.kind == Upcoming.Kind.DEBT_TO_COLLECT }
            item {
                SectionHeader(stringResource(R.string.commitments_title), sub = stringResource(R.string.commitments_sub), action = stringResource(R.string.manage), onAction = { nav.navigate("debts") }, modifier = Modifier.padding(top = 20.dp))
            }
            if (owe.isEmpty() && owed.isEmpty() && d.uncollected.isEmpty()) {
                item { Empty(stringResource(R.string.no_commitments), icon = Ic.Handshake) }
            }
            owe.forEach { o ->
                item(key = "o_${o.kind}_${o.refId}") {
                    val cp = o.counterpartyId
                    ObligationLine(
                        if (o.kind == Upcoming.Kind.ADVANCE_TO_REPAY) Ic.Hourglass else Ic.Handshake,
                        stringResource(if (o.kind == Upcoming.Kind.ADVANCE_TO_REPAY) R.string.you_owe_advance else R.string.you_owe_x, o.name),
                        o.due?.let { Dates.relative(it, d.today) }, o.outstandingMinor, o.currency, ui, hide, false,
                        stringResource(R.string.verb_pay),
                    ) {
                        if (o.kind == Upcoming.Kind.ADVANCE_TO_REPAY) nav.navigate(Routes.form(TxnType.ADVANCE_REPAY, extra = cp.toString()))
                        else nav.navigate(Routes.form(TxnType.DEBT, extra = "REPAY:$cp"))
                    }
                }
            }
            owed.forEach { o ->
                item(key = "r_${o.refId}") {
                    ObligationLine(
                        Ic.Handshake, stringResource(R.string.owes_you_x, o.name), o.due?.let { Dates.relative(it, d.today) },
                        o.outstandingMinor, o.currency, ui, hide, true, stringResource(R.string.verb_collect),
                    ) { nav.navigate(Routes.form(TxnType.DEBT, extra = "COLLECT:${o.counterpartyId}")) }
                }
            }

            // ---- Expected income: earned and unpaid, and planned work.
            val planned = d.upcoming.filter { it.kind == Upcoming.Kind.PLANNED_WORK }
            if (d.uncollected.isNotEmpty() || planned.isNotEmpty()) {
                item {
                    SectionHeader(stringResource(R.string.expected_title), action = stringResource(R.string.manage), onAction = { nav.navigate("employers") }, modifier = Modifier.padding(top = 20.dp))
                }
                d.uncollected.forEach { r ->
                    item(key = "u_${r.counterpartyId}_${r.currency}") {
                        ObligationLine(
                            Ic.Briefcase, stringResource(R.string.earned_unpaid, r.name), null, r.amountMinor, r.currency, ui, hide, true,
                            stringResource(R.string.verb_collect),
                        ) { nav.navigate(Routes.form(TxnType.WAGE_PAYMENT, extra = r.counterpartyId.toString())) }
                    }
                }
                planned.take(5).forEach { u -> item(key = "p_${u.refId}") { UpcomingRow(u, ui, d, hide, nav) } }
            }

            // ---- The next 30 days.
            item { OutlookBlock(ui, d, hide) }
            item {
                Column(Modifier.fillMaxWidth().padding(top = 16.dp)) {
                    Hairline()
                    ListRow(stringResource(R.string.calendar_title), icon = Ic.Calendar, onClick = { nav.navigate(Routes.CALENDAR) })
                    ListRow(stringResource(R.string.work_and_wages), icon = Ic.Briefcase, onClick = { nav.navigate("employers") })
                    ListRow(stringResource(R.string.advances_plain), icon = Ic.Hourglass, onClick = { nav.navigate("advances") })
                }
            }
        }
    }
}

@Composable
private fun MonthBlock(ui: LedgerUi, d: Dashboard, hide: Boolean) {
    val today = d.today
    val month = YearMonth.from(today)
    val spent = Flows.total(d.days, month.atDay(1), today).expenseMinor
    val limits = d.budgets.fold(0L) { a, b -> Money.add(a, b.limitMinor) }
    // Only spending in categories that have a limit is measured against the limits.
    val limitedSpent = d.budgets.fold(0L) { a, b -> Money.add(a, b.spentMinor) }
    val dayShare = today.dayOfMonth.toFloat() / month.lengthOfMonth()
    val st = MfType.body
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp).testTag("month_plan")) {
        Text(Dates.monthYear(month, withYear = false), style = MfType.caption, color = Mf.textTertiary)
        Spacer(Modifier.height(4.dp))
        MoneyText(spent, ui.book, MfType.figureLarge, masked = hide)
        Text(stringResource(R.string.spent_so_far), style = st, color = Mf.textSecondary)
        // A recorded reference, not an extrapolation: one large payment early in the month (rent)
        // would make any "at this pace" estimate wrong.
        val prev = month.minusMonths(1)
        val lastMonth = Flows.total(d.days, prev.atDay(1), prev.atEndOfMonth()).expenseMinor
        if (lastMonth > 0) {
            Text(
                rich(stringResource(R.string.last_month_total), moneyString(lastMonth, ui.book, MfType.caption, hide, color = Mf.textSecondary)),
                style = MfType.caption, color = Mf.textTertiary, modifier = Modifier.padding(top = 2.dp),
            )
        }
        if (limits > 0) {
            Spacer(Modifier.height(14.dp))
            Text(
                rich(stringResource(R.string.limits_used), moneyString(limitedSpent, ui.book, st, hide, color = Mf.textPrimary), moneyString(limits, ui.book, st, hide, color = Mf.textPrimary)),
                style = st, color = Mf.textSecondary,
            )
            Spacer(Modifier.height(8.dp))
            Progress(
                limitedSpent.toFloat() / limits,
                color = when {
                    limitedSpent > limits -> Mf.negative
                    limitedSpent.toFloat() / limits > dayShare + 0.1f -> Mf.negative.copy(alpha = 0.8f)
                    else -> Mf.textSecondary
                },
                thickness = 8.dp,
                marker = dayShare,
            )
            Text(stringResource(R.string.marker_today), style = MfType.micro, color = Mf.textTertiary, modifier = Modifier.padding(top = 4.dp))
        }
    }
}

@Composable
private fun BudgetLine(b: BudgetUse, ui: LedgerUi, d: Dashboard, hide: Boolean, quick: (QuickRequest) -> Unit) {
    val c = ui.byId[b.categoryId]
    val f = if (b.limitMinor > 0) b.spentMinor.toFloat() / b.limitMinor else 0f
    val today = d.today
    val dayShare = today.dayOfMonth.toFloat() / YearMonth.from(today).lengthOfMonth()
    val left = Money.subtract(b.limitMinor, b.spentMinor)
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp).testTag("budget_row")) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(Visuals.categoryIcon(c), size = 40.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(Visuals.categoryName(c), style = MfType.body, color = Mf.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val st = MfType.caption
                Text(
                    if (left >= 0) rich(stringResource(R.string.left_of), moneyString(left, ui.book, st, hide, color = Mf.textSecondary), moneyString(b.limitMinor, ui.book, st, hide, color = Mf.textTertiary))
                    else rich(stringResource(R.string.over_by), moneyString(-left, ui.book, st, hide, color = Mf.negative)),
                    style = st, color = Mf.textTertiary,
                )
            }
            TextAction(stringResource(R.string.verb_add_expense), { quick(QuickRequest(TxnType.EXPENSE, categoryId = b.categoryId)) }, Modifier.testTag("budget_record"))
        }
        Spacer(Modifier.height(8.dp))
        // Neutral while on pace; red once spending runs ahead of the month (green means money in).
        Progress(f, color = if (f > 1f) Mf.negative else if (f > dayShare + 0.1f) Mf.negative.copy(alpha = 0.8f) else Mf.textSecondary, marker = dayShare)
    }
}

@Composable
private fun GoalLine(g: GoalUse, ui: LedgerUi, d: Dashboard, hide: Boolean, onOpen: () -> Unit) {
    val f = if (g.targetBookMinor > 0) g.allocatedBookMinor.toFloat() / g.targetBookMinor else 0f
    val remaining = Money.subtract(g.targetBookMinor, g.allocatedBookMinor).coerceAtLeast(0L)
    Row(Modifier.fillMaxWidth().clickable(onClick = onOpen).padding(horizontal = 20.dp, vertical = 10.dp).testTag("goal_row"), verticalAlignment = Alignment.CenterVertically) {
        Box(contentAlignment = Alignment.Center) {
            Ring(f, size = 48.dp, color = Mf.textSecondary)
            Text(percentText((f * 100).toDouble().coerceAtMost(999.0)), style = MfType.micro, color = Mf.textSecondary)
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(g.name, style = MfType.body, color = Mf.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            val st = MfType.caption
            Text(rich(stringResource(R.string.saved_of), moneyString(g.allocatedBookMinor, ui.book, st, hide, color = Mf.textSecondary), moneyString(g.targetBookMinor, ui.book, st, hide, color = Mf.textTertiary)), style = st, color = Mf.textTertiary)
            val date = g.targetDate
            if (date != null && remaining > 0) {
                val months = ChronoUnit.MONTHS.between(YearMonth.from(d.today), YearMonth.from(date)).coerceAtLeast(1L)
                Text(
                    rich(stringResource(R.string.goal_monthly), moneyString(remaining / months, ui.book, st, hide, color = Mf.textPrimary), plain(Dates.monthYear(YearMonth.from(date)))),
                    style = st, color = Mf.textTertiary,
                )
            }
        }
    }
}

@Composable
private fun ObligationLine(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    whenText: String?,
    amount: Long,
    currency: String,
    ui: LedgerUi,
    hide: Boolean,
    inflow: Boolean,
    verb: String,
    onVerb: () -> Unit,
) {
    Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(start = 20.dp, end = 8.dp, top = 6.dp, bottom = 6.dp).testTag("obligation_row"), verticalAlignment = Alignment.CenterVertically) {
        IconBadge(icon, size = 40.dp, tint = if (inflow) Mf.positive else Mf.textSecondary)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MfType.body, color = Mf.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(verticalAlignment = Alignment.CenterVertically) {
                MoneyText(amount, ui.unit(currency), MfType.caption, masked = hide, color = if (inflow) Mf.positive else Mf.textSecondary)
                if (whenText != null) Text("  " + whenText, style = MfType.caption, color = Mf.textTertiary, maxLines = 1)
            }
        }
        TextAction(verb, onVerb)
    }
}

@Composable
private fun OutlookBlock(ui: LedgerUi, d: Dashboard, hide: Boolean) {
    val today = d.today
    val book = ui.book
    val o = d.outlook
    Column(Modifier.fillMaxWidth().padding(top = 24.dp).testTag("outlook")) {
        SectionHeader(stringResource(R.string.outlook_title), sub = stringResource(R.string.upcoming_sub))
        val steps = o.items.mapNotNull { u ->
            val a = u.amountMinor
            val code = u.currency
            val v = when {
                a == null || code == null -> null
                code == book.code -> a
                else -> ui.rateMap[code]?.let { r -> Money.convert(a, ui.unit(code), book, r) }
            }
            v?.let { PathStep(ChronoUnit.DAYS.between(today, u.date).toInt(), if (u.inflow) it else -it, expected = u.inflow) }
        }
        CashPath(ui.availableCash.availableMinor, steps, Dashboard.HORIZON_DAYS, Modifier.padding(horizontal = 12.dp, vertical = 8.dp), description = stringResource(R.string.outlook_title))
        val st = MfType.body
        Text(
            rich(stringResource(R.string.path_end), moneyString(o.projectedMinor, book, st, hide, color = if (o.projectedMinor < 0) Mf.negative else Mf.textPrimary), plain(Dates.dayMonth(today.plusDays(Dashboard.HORIZON_DAYS.toLong())))),
            style = st, color = Mf.textSecondary, modifier = Modifier.padding(horizontal = 20.dp),
        )
        if (o.expectedInMinor > 0) {
            Text(
                rich(stringResource(R.string.outlook_split), moneyString(o.expectedInMinor, book, MfType.caption, hide, color = Mf.positive), moneyString(o.dueOutMinor, book, MfType.caption, hide, color = Mf.textPrimary)),
                style = MfType.caption, color = Mf.textTertiary, modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
            )
        } else if (o.dueOutMinor > 0) {
            Text(
                rich(stringResource(R.string.outlook_due_only), moneyString(o.dueOutMinor, book, MfType.caption, hide, color = Mf.textPrimary)),
                style = MfType.caption, color = Mf.textTertiary, modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
            )
        }
        NotCountedNote(ui, d)
        if (o.unconverted.isNotEmpty()) {
            Text(stringResource(R.string.outlook_unconverted), style = MfType.caption, color = Mf.warning, modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp))
        }
    }
}

/** Says why listed earnings are missing from the cash figures (they are not cash yet). */
@Composable
internal fun NotCountedNote(ui: LedgerUi, d: Dashboard) {
    val planned = d.upcoming.any { it.kind == com.mahdi.finance.ledger.Upcoming.Kind.PLANNED_WORK }
    val unpaid = ui.accounts.any { it.subtype == "RECEIVABLE_EMPLOYMENT" && ui.balance(it.id).amountMinor > 0 }
    if (planned || unpaid) {
        Text(stringResource(R.string.outlook_not_counted), style = MfType.caption, color = Mf.textTertiary, modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp))
    }
}
