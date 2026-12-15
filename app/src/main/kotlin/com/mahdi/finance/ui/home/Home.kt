package com.mahdi.finance.ui.home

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.mahdi.finance.R
import com.mahdi.finance.data.TxnType
import com.mahdi.finance.ledger.Flows
import com.mahdi.finance.ledger.Upcoming
import com.mahdi.finance.money.CurrencyUnit
import com.mahdi.finance.money.Money
import com.mahdi.finance.ui.Fmt
import com.mahdi.finance.ui.add.QuickRequest
import com.mahdi.finance.ui.design.Atmosphere
import com.mahdi.finance.ui.design.BulletBar
import com.mahdi.finance.ui.design.CashPath
import com.mahdi.finance.ui.design.Chip
import com.mahdi.finance.ui.design.ChipRow
import com.mahdi.finance.ui.design.Dates
import com.mahdi.finance.ui.design.Empty
import com.mahdi.finance.ui.design.FlowCol
import com.mahdi.finance.ui.design.FlowColumns
import com.mahdi.finance.ui.design.Ic
import com.mahdi.finance.ui.design.IconBadge
import com.mahdi.finance.ui.design.MoneyText
import com.mahdi.finance.ui.design.PathStep
import com.mahdi.finance.ui.design.RoundIconButton
import com.mahdi.finance.ui.design.SectionHeader
import com.mahdi.finance.ui.design.TextAction
import com.mahdi.finance.ui.design.Trajectory
import com.mahdi.finance.ui.design.Money2
import com.mahdi.finance.ui.design.moneyString
import com.mahdi.finance.ui.design.percentText
import com.mahdi.finance.ui.design.plain
import com.mahdi.finance.ui.design.rich
import com.mahdi.finance.ui.design.well
import com.mahdi.finance.ui.design.console
import com.mahdi.finance.ui.design.isAr
import com.mahdi.finance.ui.main.Dashboard
import com.mahdi.finance.ui.main.LedgerUi
import com.mahdi.finance.ui.main.MainViewModel
import com.mahdi.finance.ui.main.Routes
import com.mahdi.finance.ui.main.goTab
import com.mahdi.finance.ui.theme.Mf
import com.mahdi.finance.ui.theme.MfType
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

/** Home sections the user can hide (Settings → Customize Home). */
object HomeSections {
    const val ACTIONS = "actions"
    const val WORTH = "worth"
    const val ATTENTION = "attention"
    const val FLOW = "flow"
    const val UPCOMING = "upcoming"
    val ALL = listOf(ACTIONS, WORTH, ATTENTION, FLOW, UPCOMING)
}

@Composable
fun HomeScreen(vm: MainViewModel, nav: NavHostController, quick: (QuickRequest) -> Unit) {
    val ui by vm.ui.collectAsState()
    val dash by vm.dashboard.collectAsState()
    val hide by vm.prefs.hideBalances.collectAsState()
    val hidden by vm.prefs.homeHidden.collectAsState()
    val d = dash
    val today = d?.today ?: LocalDate.now()
    val fresh = d != null && d.days.isEmpty() && d.trajectory.size <= 1

    Atmosphere {
        LazyColumn(Modifier.fillMaxSize().testTag("home"), contentPadding = PaddingValues(bottom = 128.dp)) {
            item { Header(today, hide, onHide = { vm.prefs.setHide(!hide) }, onMore = { nav.navigate(Routes.MORE) }) }
            if (d != null) {
                val alert = d.insights.firstOrNull { it.rank <= 25 }
                if (alert != null) item { InsightLine(alert, ui, d, hide, nav, quick, strip = true) }
            }
            item { AvailableHero(ui, d, hide) { nav.navigate("accounts") } }
            if (HomeSections.ACTIONS !in hidden) item { QuickActions(quick) }
            if (fresh) item { Empty(stringResource(R.string.home_welcome), Modifier.padding(top = 8.dp)) }
            if (d != null && !fresh) {
                if (HomeSections.WORTH !in hidden) item { WorthBlock(ui, d, hide) { nav.goTab(Routes.WEALTH) } }
                val rest = d.insights.filter { it.rank > 25 }.take(3)
                if (HomeSections.ATTENTION !in hidden && rest.isNotEmpty()) {
                    item { Column { Spacer(Modifier.height(28.dp)); SectionHeader(stringResource(R.string.attention)) } }
                    rest.forEach { i -> item { InsightLine(i, ui, d, hide, nav, quick, strip = false) } }
                }
                if (HomeSections.FLOW !in hidden) item { FlowBlock(ui.book, d, hide) { nav.navigate(Routes.ANALYSIS) } }
                if (HomeSections.UPCOMING !in hidden) item { UpcomingBlock(ui, d, hide, nav, quick) }
            }
            item {
                Box(Modifier.fillMaxWidth().padding(top = 24.dp), contentAlignment = Alignment.Center) {
                    TextAction(stringResource(R.string.customize_home), { nav.navigate("settings") }, Modifier.testTag("customize_home"), color = Mf.textSecondary)
                }
            }
        }
    }
}

@Composable
private fun Header(today: LocalDate, hide: Boolean, onHide: () -> Unit, onMore: () -> Unit) {
    Row(Modifier.fillMaxWidth().statusBarsPadding().padding(start = 20.dp, end = 8.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(Dates.full(today), style = MfType.bodyStrong, color = Mf.textSecondary, modifier = Modifier.weight(1f))
        Row(
            Modifier.heightIn(min = 48.dp).clickable(role = Role.Switch, onClick = onHide).padding(horizontal = 10.dp).testTag("toggle_hide"),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(if (hide) Ic.EyeOff else Ic.Eye, null, tint = Mf.textSecondary, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(if (hide) R.string.show_amounts else R.string.hide_amounts), style = MfType.caption, color = Mf.textSecondary)
        }
        RoundIconButton(Ic.Settings, stringResource(R.string.more_menu), onMore, Modifier.testTag("open_more"))
    }
}

@Composable
private fun AvailableHero(ui: LedgerUi, d: Dashboard?, hide: Boolean, onOpen: () -> Unit) {
    val ac = ui.availableCash
    val book = ui.book
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp).console().clickable(onClick = onOpen)
            .padding(horizontal = 18.dp, vertical = 16.dp).testTag("available"),
    ) {
        Text(stringResource(R.string.available_now), style = MfType.body, color = Mf.textSecondary)
        Spacer(Modifier.height(2.dp))
        MoneyText(
            ac.availableMinor, book, MfType.hero.copy(fontSize = MfType.hero.fontSize * 1.12f), masked = hide,
            color = if (ac.availableMinor < 0) Mf.negative else Mf.textPrimary, currencyScale = 0.36f,
        )
        Spacer(Modifier.height(4.dp))
        val small = MfType.caption
        if (ac.allocationsMinor > 0) {
            Text(
                rich(
                    stringResource(R.string.available_sub_alloc),
                    moneyString(ac.liquidMinor, book, small, hide, color = Mf.textSecondary, currencyColor = Mf.textTertiary),
                    moneyString(ac.allocationsMinor, book, small, hide, color = Mf.textSecondary, currencyColor = Mf.textTertiary),
                ),
                style = small, color = Mf.textTertiary,
            )
        } else {
            Text(stringResource(R.string.available_sub_plain), style = small, color = Mf.textTertiary)
        }
        val out = d?.outlook?.dueOutMinor ?: 0L
        if (out > 0) {
            Spacer(Modifier.height(6.dp))
            Text(
                rich(stringResource(R.string.after_due), moneyString(ac.availableMinor - out, book, MfType.body, hide, color = Mf.textPrimary)),
                style = MfType.body, color = Mf.textSecondary,
            )
        }
        // Earned vs spent answered on the first screen, not only in the chart further down.
        if (d != null) {
            val m = Flows.total(d.days, YearMonth.from(d.today).atDay(1), d.today)
            if (m.incomeMinor > 0 || m.expenseMinor > 0) {
                Spacer(Modifier.height(6.dp))
                Text(
                    rich(
                        stringResource(R.string.home_month_line),
                        plain(Dates.month(d.today.monthValue)),
                        moneyString(m.incomeMinor, book, MfType.body, hide, color = Mf.positive),
                        moneyString(m.expenseMinor, book, MfType.body, hide, color = Mf.textPrimary),
                    ),
                    style = MfType.body, color = Mf.textSecondary,
                )
                // Earned is not the same as received: say how much of it is still to be paid.
                val unpaid = ui.accounts.filter { it.subtype == "RECEIVABLE_EMPLOYMENT" && (it.currencyCode ?: book.code) == book.code }
                    .fold(0L) { s, a -> Money.add(s, ui.balance(a.id).amountMinor.coerceAtLeast(0L)) }
                if (unpaid > 0) {
                    Text(
                        rich(stringResource(R.string.home_unpaid_line), moneyString(unpaid, book, MfType.caption, hide, color = Mf.textSecondary)),
                        style = MfType.caption, color = Mf.textTertiary,
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickActions(quick: (QuickRequest) -> Unit) {
    // Four equal keys: every everyday kind of entry is one tap from Home, none scrolled away.
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ActionKey("−", Mf.negative, stringResource(R.string.act_expense), "qa_expense", Modifier.weight(1f)) { quick(QuickRequest(TxnType.EXPENSE)) }
        ActionKey("+", Mf.positive, stringResource(R.string.act_income), "qa_income", Modifier.weight(1f)) { quick(QuickRequest(TxnType.INCOME)) }
        ActionKey(null, Mf.textSecondary, stringResource(R.string.act_transfer), "qa_transfer", Modifier.weight(1f)) { quick(QuickRequest(TxnType.TRANSFER)) }
        ActionKey(null, Mf.textSecondary, stringResource(R.string.act_work), "qa_work", Modifier.weight(1f)) { quick(QuickRequest(TxnType.WORK)) }
    }
}

@Composable
private fun ActionKey(sign: String?, signColor: Color, label: String, tag: String, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier.heightIn(min = 68.dp).well(RoundedCornerShape(18.dp)).clickable(role = Role.Button, onClick = onClick).padding(vertical = 10.dp, horizontal = 4.dp).testTag(tag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(Modifier.size(22.dp), contentAlignment = Alignment.Center) {
            if (sign != null) {
                Text(sign, style = MfType.figure, color = signColor)
            } else {
                Icon(if (tag == "qa_work") Ic.Timer else Ic.Transfer, null, tint = signColor, modifier = Modifier.size(20.dp))
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(label, style = MfType.caption, color = Mf.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun WorthBlock(ui: LedgerUi, d: Dashboard, hide: Boolean, onOpen: () -> Unit) {
    val book = ui.book
    val nw = ui.netWorth
    var sel by remember { mutableStateOf<Int?>(null) }
    val pts = d.trajectory
    Column(Modifier.fillMaxWidth().padding(top = 22.dp)) {
        Row(Modifier.fillMaxWidth().clickable(onClick = onOpen).padding(horizontal = 20.dp), verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.net_worth_plain), style = MfType.body, color = Mf.textSecondary)
                MoneyText(nw.marketMinor, book, MfType.figureLarge, masked = hide)
            }
        }
        // Change line, or the scrubbed month while a finger is on the chart.
        val s = sel
        Box(Modifier.padding(horizontal = 20.dp).heightIn(min = 24.dp)) {
            if (s != null && s in pts.indices) {
                val p = pts[s]
                val label = if (s == pts.lastIndex) stringResource(R.string.today_word) else Dates.month(p.date.monthValue)
                Text(
                    rich(stringResource(R.string.worth_at), plain(label), moneyString(p.minor, book, MfType.caption, hide, color = Mf.teal)),
                    style = MfType.caption, color = Mf.teal,
                )
            } else if (d.monthChangeMinor != null) {
                val ch = d.monthChangeMinor
                val up = ch >= 0
                val c = if (up) Mf.positive else Mf.negative
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(if (up) "▲ " else "▼ ", style = MfType.caption, color = c)
                    MoneyText(kotlin.math.abs(ch), book, MfType.figureSmall, masked = hide, color = c, showCurrency = false)
                    d.monthChangePercent?.let { Text("  (" + percentText(it, signed = true) + ")", style = MfType.caption, color = c) }
                    Text("  " + stringResource(R.string.vs_last_month), style = MfType.caption, color = Mf.textTertiary)
                }
            }
        }
        if (pts.size >= 2) {
            val axis = pts.mapIndexed { i, p ->
                when (i) {
                    0 -> Dates.monthShort(p.date.monthValue)
                    pts.lastIndex -> stringResource(R.string.today_word)
                    else -> ""
                }
            } + listOfNotNull(d.projection?.let { Dates.monthShort(it.date.monthValue) })
            val proj = d.projection
            Trajectory(
                values = pts.map { it.minor },
                axis = axis,
                projection = proj?.minor,
                coneLow = proj?.lowMinor,
                coneHigh = proj?.highMinor,
                projectionLabel = proj?.let { stringResource(R.string.estimate) + " ≈ " + if (hide) Money2.masked() else Money2.compact(it.minor, book) },
                selected = sel,
                onSelect = { sel = it },
                description = stringResource(R.string.net_worth_plain),
                valueLabel = { v -> if (hide) Money2.masked() else Money2.compact(v, book) },
                modifier = Modifier.padding(horizontal = 12.dp).testTag("trajectory"),
            )
        } else {
            Text(stringResource(R.string.worth_empty), style = MfType.caption, color = Mf.textTertiary, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
        }
        Text(
            rich(
                stringResource(R.string.own_owe),
                moneyString(nw.totalAssetsMinor, book, MfType.caption, hide, color = Mf.textSecondary),
                moneyString(nw.totalLiabilitiesMinor, book, MfType.caption, hide, color = Mf.textSecondary),
            ),
            style = MfType.caption, color = Mf.textTertiary,
            modifier = Modifier.padding(horizontal = 20.dp).clickable(onClick = onOpen).padding(vertical = 6.dp),
        )
    }
}

@Composable
private fun FlowBlock(book: CurrencyUnit, d: Dashboard, hide: Boolean, onDetails: () -> Unit) {
    var mode by remember { mutableIntStateOf(1) }
    val today = d.today
    val month = YearMonth.from(today)
    data class B(val label: String, val title: String, val from: LocalDate, val to: LocalDate, val refFrom: LocalDate?, val refTo: LocalDate?)
    val buckets: List<B> = remember(mode, today) {
        when (mode) {
            0 -> {
                // Weeks of this month: 1–7, 8–14, … up to today.
                val out = mutableListOf<B>()
                var start = month.atDay(1)
                while (!start.isAfter(today)) {
                    val end = minOf(start.plusDays(6), month.atEndOfMonth())
                    out += B(Fmt.digits(start.dayOfMonth.toString()) + "–" + Fmt.digits(end.dayOfMonth.toString()), "", start, minOf(end, today), start.minusDays(7), minOf(end, today).minusDays(7))
                    start = end.plusDays(1)
                }
                out
            }
            else -> {
                val k = if (mode == 1) 6 else 12
                (k - 1 downTo 0).map { i ->
                    val ym = month.minusMonths(i.toLong())
                    val end = if (i == 0) today else ym.atEndOfMonth()
                    val prev = ym.minusMonths(1)
                    val refEnd = if (i == 0) prev.atDay(minOf(today.dayOfMonth, prev.lengthOfMonth())) else prev.atEndOfMonth()
                    B(Dates.monthShort(ym.monthValue), Dates.month(ym.monthValue), ym.atDay(1), end, prev.atDay(1), refEnd)
                }
            }
        }
    }
    var sel by remember(mode) { mutableIntStateOf(buckets.lastIndex) }
    val cols = buckets.map { b ->
        val t = Flows.total(d.days, b.from, b.to)
        FlowCol(b.label, t.incomeMinor, t.expenseMinor)
    }
    val i = sel.coerceIn(0, cols.lastIndex.coerceAtLeast(0))
    Column(Modifier.fillMaxWidth().padding(top = 28.dp)) {
        SectionHeader(stringResource(R.string.flow_title), action = stringResource(R.string.details), onAction = onDetails)
        Spacer(Modifier.height(4.dp))
        ChipRow {
            listOf(R.string.period_weeks, R.string.period_6m, R.string.period_12m).forEachIndexed { k, r ->
                Chip(stringResource(r), mode == k, { mode = k }, Modifier.testTag("period_$k"))
            }
        }
        if (cols.isEmpty()) return@Column
        val b = buckets[i]
        val c = cols[i]
        val ref = if (b.refFrom != null && b.refTo != null) Flows.total(d.days, b.refFrom, b.refTo) else null
        val scale = maxOf(c.income, c.spending, ref?.incomeMinor ?: 0L, ref?.expenseMinor ?: 0L)
        val title = when {
            mode == 0 -> stringResource(R.string.week_n, Fmt.digits((i + 1).toString()))
            i == cols.lastIndex -> stringResource(R.string.so_far, b.title)
            else -> b.title
        }
        Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
            Text(title, style = MfType.bodyStrong, color = Mf.textPrimary)
            Spacer(Modifier.height(8.dp))
            FlowLine(stringResource(R.string.income_word), c.income, book, hide, Mf.positive)
            BulletBar(c.income, scale, Mf.inMark, reference = ref?.incomeMinor)
            Spacer(Modifier.height(6.dp))
            FlowLine(stringResource(R.string.spending_word), c.spending, book, hide, Mf.negative)
            BulletBar(c.spending, scale, Mf.outMark, reference = ref?.expenseMinor)
            Spacer(Modifier.height(8.dp))
            val diff = c.income - c.spending
            val sentence = when {
                diff > 0 -> rich(stringResource(R.string.earn_more), moneyString(diff, book, MfType.body, hide, color = Mf.textPrimary))
                diff < 0 -> rich(stringResource(R.string.spend_more), moneyString(-diff, book, MfType.body, hide, color = Mf.textPrimary))
                else -> plain(stringResource(R.string.flow_even))
            }
            Text(sentence, style = MfType.body, color = Mf.textSecondary)
            if (ref != null) Text(stringResource(R.string.notch_note), style = MfType.micro, color = Mf.textTertiary, modifier = Modifier.padding(top = 2.dp))
        }
        FlowColumns(cols, i, { sel = it }, Modifier.padding(horizontal = 12.dp).testTag("flow_chart"), description = stringResource(R.string.flow_title))
        if (cols.size > 1) Text(stringResource(R.string.flow_tap_hint), style = MfType.micro, color = Mf.textTertiary, modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp))
    }
}

@Composable
private fun FlowLine(label: String, minor: Long, book: CurrencyUnit, hide: Boolean, color: Color) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MfType.caption, color = Mf.textSecondary, modifier = Modifier.weight(1f))
        MoneyText(minor, book, MfType.figureSmall, masked = hide, color = color)
    }
}

@Composable
private fun UpcomingBlock(ui: LedgerUi, d: Dashboard, hide: Boolean, nav: NavHostController, quick: (QuickRequest) -> Unit) {
    val today = d.today
    val book = ui.book
    Column(Modifier.fillMaxWidth().padding(top = 28.dp)) {
        SectionHeader(stringResource(R.string.upcoming_title), sub = stringResource(R.string.upcoming_sub), action = stringResource(R.string.verb_view), onAction = { nav.goTab(Routes.PLAN) })
        val o = d.outlook
        val inWindow = d.upcoming.filter { !it.date.isAfter(today.plusDays(Dashboard.HORIZON_DAYS.toLong())) }
        if (inWindow.isEmpty()) {
            Empty(stringResource(R.string.nothing_upcoming), action = stringResource(R.string.add_debt_or_date), onAction = { nav.goTab(Routes.PLAN) }, icon = Ic.CalendarCheck)
            return@Column
        }
        if (o.items.isNotEmpty()) {
            val steps = o.items.mapNotNull { u ->
                val a = u.amountMinor
                val code = u.currency
                val v = when {
                    a == null || code == null -> null
                    code == book.code -> a
                    else -> ui.rateMap[code]?.let { r -> com.mahdi.finance.money.Money.convert(a, ui.unit(code), book, r) }
                }
                v?.let { PathStep(ChronoUnit.DAYS.between(today, u.date).toInt(), if (u.inflow) it else -it, expected = u.inflow) }
            }
            CashPath(ui.availableCash.availableMinor, steps, Dashboard.HORIZON_DAYS, Modifier.padding(horizontal = 12.dp, vertical = 8.dp), description = stringResource(R.string.upcoming_title))
            Text(
                rich(stringResource(R.string.path_end), moneyString(o.projectedMinor, book, MfType.body, hide, color = Mf.textPrimary), plain(Dates.dayMonth(today.plusDays(Dashboard.HORIZON_DAYS.toLong())))),
                style = MfType.body, color = Mf.textSecondary, modifier = Modifier.padding(horizontal = 20.dp),
            )
            com.mahdi.finance.ui.plan.NotCountedNote(ui, d)
        }
        inWindow.take(4).forEach { u -> UpcomingRow(u, ui, d, hide, nav) }
    }
}

@Composable
fun UpcomingRow(u: Upcoming, ui: LedgerUi, d: Dashboard, hide: Boolean, nav: NavHostController) {
    val today = d.today
    val (icon, title) = when (u.kind) {
        Upcoming.Kind.DEBT_TO_REPAY -> Ic.Handshake to stringResource(R.string.up_repay, u.title)
        Upcoming.Kind.DEBT_TO_COLLECT -> Ic.Handshake to stringResource(R.string.up_collect, u.title)
        Upcoming.Kind.ADVANCE_TO_REPAY -> Ic.Hourglass to stringResource(R.string.up_advance, u.title)
        Upcoming.Kind.PLANNED_WORK -> Ic.Timer to stringResource(R.string.up_work, u.title)
        Upcoming.Kind.GOAL_DATE -> Ic.Target to stringResource(R.string.up_goal, u.title)
    }
    val verb = verbFor(u, d, nav)
    val sep = if (isAr()) "، " else ", "
    val whenText = Dates.relative(u.date, today) + if (u.date.isAfter(today.plusDays(1))) sep + Dates.dayMonth(u.date) else ""
    Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(start = 20.dp, end = 8.dp, top = 6.dp, bottom = 6.dp).testTag("upcoming_row"), verticalAlignment = Alignment.CenterVertically) {
        IconBadge(icon, size = 40.dp)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MfType.body, color = Mf.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(whenText, style = MfType.caption, color = Mf.textTertiary, maxLines = 1)
                val amt = u.amountMinor
                val code = u.currency
                if (amt != null && code != null) {
                    Text(sep, style = MfType.caption, color = Mf.textTertiary)
                    if (u.kind == Upcoming.Kind.PLANNED_WORK) {
                        // Work earns a wage owed to you; it is not cash arriving that day.
                        Text(rich(stringResource(R.string.up_earns), moneyString(amt, ui.unit(code), MfType.caption, hide, color = Mf.textSecondary)), style = MfType.caption, color = Mf.textTertiary, maxLines = 1)
                    } else {
                        MoneyText(if (u.inflow) amt else -amt, ui.unit(code), MfType.caption, masked = hide, signed = true, color = if (u.inflow) Mf.positive else Mf.textSecondary)
                    }
                }
            }
        }
        if (verb != null) TextAction(verb.first, verb.second)
    }
}

/** The one verb that answers an upcoming item (pay a debt, record a collection), or null. */
@Composable
fun verbFor(u: Upcoming, d: Dashboard, nav: NavHostController): Pair<String, () -> Unit>? {
    val cp = d.obligations.firstOrNull { it.kind == u.kind && it.refId == u.refId }?.counterpartyId
    val suffix = cp?.let { ":$it" } ?: ""
    return when (u.kind) {
        Upcoming.Kind.DEBT_TO_REPAY -> stringResource(R.string.verb_pay) to { nav.navigate(Routes.form(TxnType.DEBT, extra = "REPAY$suffix")) }
        Upcoming.Kind.DEBT_TO_COLLECT -> stringResource(R.string.verb_collect) to { nav.navigate(Routes.form(TxnType.DEBT, extra = "COLLECT$suffix")) }
        Upcoming.Kind.ADVANCE_TO_REPAY -> stringResource(R.string.verb_pay) to { nav.navigate(Routes.form(TxnType.ADVANCE_REPAY, extra = cp?.toString())) }
        Upcoming.Kind.PLANNED_WORK -> null
        Upcoming.Kind.GOAL_DATE -> null
    }
}
