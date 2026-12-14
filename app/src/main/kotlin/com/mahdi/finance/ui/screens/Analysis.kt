package com.mahdi.finance.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.mahdi.finance.R
import com.mahdi.finance.money.Money
import com.mahdi.finance.ui.Fmt
import com.mahdi.finance.ui.components.KeyValue
import com.mahdi.finance.ui.components.MfCard
import com.mahdi.finance.ui.components.SectionTitle
import com.mahdi.finance.ui.components.isArabic
import com.mahdi.finance.ui.main.LedgerUi
import com.mahdi.finance.ui.main.MainViewModel
import com.mahdi.finance.ui.main.Routes
import com.mahdi.finance.ui.theme.Mf
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale

@Composable
private fun MonthSwitcher(month: YearMonth, onChange: (YearMonth) -> Unit) {
    val locale = LocalConfiguration.current.locales[0]
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = { onChange(month.minusMonths(1)) }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, null) }
        Text(
            month.month.getDisplayName(TextStyle.FULL, locale) + " " + Fmt.digits(month.year.toString()),
            Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium,
        )
        IconButton(onClick = { onChange(month.plusMonths(1)) }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null) }
    }
}

/** Horizontal share bar; length is proportional to the value (no 3-D, no pie distortions). */
@Composable
private fun ShareBar(label: String, value: Long, max: Long, color: Color, ui: LedgerUi, hide: Boolean, onClick: (() -> Unit)? = null) {
    Column(Modifier.fillMaxWidth().let { if (onClick != null) it.clickable(onClick = onClick) else it }.padding(vertical = 5.dp)) {
        Row {
            Text(label, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(Fmt.money(value, ui.book, hide), color = Mf.textSecondary)
        }
        Spacer(Modifier.height(4.dp))
        Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(Mf.surface3)) {
            val f = if (max > 0) (value.toDouble() / max.toDouble()).toFloat().coerceIn(0f, 1f) else 0f
            Box(Modifier.fillMaxWidth(f).fillMaxHeight().clip(RoundedCornerShape(4.dp)).background(color))
        }
    }
}

@Composable
fun AnalysisScreen(vm: MainViewModel, nav: NavHostController) {
    val ui by vm.ui.collectAsState()
    val hide by vm.prefs.hideBalances.collectAsState()
    var month by remember { mutableStateOf(YearMonth.now()) }
    val pnl by remember(month) { vm.live { it.ledger().pnl(month.atDay(1).toString(), month.atEndOfMonth().toString()) } }.collectAsState(emptyList())
    val trendFrom = remember(month) { month.minusMonths(5) }
    val daily by remember(month) { vm.live { it.ledger().daily(trendFrom.atDay(1).toString(), month.atEndOfMonth().toString()) } }.collectAsState(emptyList())
    val ar = isArabic()

    val expenses = pnl.mapNotNull { r -> ui.byId[r.accountId]?.takeIf { it.type == "EXPENSE" }?.let { it to r.book } }.filter { it.second != 0L }.sortedByDescending { it.second }
    val incomes = pnl.mapNotNull { r -> ui.byId[r.accountId]?.takeIf { it.type == "INCOME" }?.let { it to -r.book } }.filter { it.second != 0L }.sortedByDescending { it.second }
    val totalExp = expenses.fold(0L) { a, b -> Money.add(a, b.second) }
    val totalInc = incomes.fold(0L) { a, b -> Money.add(a, b.second) }
    val months = (0..5).map { trendFrom.plusMonths(it.toLong()) }
    val byMonth = months.associateWith { m ->
        val key = m.toString()
        daily.filter { it.day.startsWith(key) }.fold(0L to 0L) { (i, e), d -> Money.add(i, d.income) to Money.add(e, d.expense) }
    }
    val trendMax = byMonth.values.maxOfOrNull { maxOf(it.first, it.second) } ?: 0L

    LazyColumn(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Text(stringResource(R.string.tab_analysis), style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(top = 12.dp)) }
        item { MonthSwitcher(month) { month = it } }
        item {
            MfCard {
                KeyValue(stringResource(R.string.income), Fmt.money(totalInc, ui.book, hide), Mf.positive)
                KeyValue(stringResource(R.string.expenses), Fmt.money(totalExp, ui.book, hide), Mf.negative)
                val net = Money.subtract(totalInc, totalExp)
                KeyValue(stringResource(R.string.net_result), Fmt.money(net, ui.book, hide, signed = true), if (net >= 0) Mf.positive else Mf.negative)
                if (totalInc > 0) {
                    val rate = (net.toDouble() * 100.0 / totalInc.toDouble())
                    KeyValue(stringResource(R.string.savings_rate), if (hide) "••" else Fmt.digits("%.1f%%".format(Locale.ROOT, rate)))
                }
            }
        }
        item {
            MfCard {
                Text(stringResource(R.string.six_month_trend), style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth().height(120.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.Bottom) {
                    months.forEach { m ->
                        val (inc, exp) = byMonth[m] ?: (0L to 0L)
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                            Row(Modifier.height(96.dp), verticalAlignment = Alignment.Bottom) {
                                val hi = if (trendMax > 0 && !hide) (inc.toDouble() / trendMax).toFloat().coerceIn(0f, 1f) else 0f
                                val he = if (trendMax > 0 && !hide) (exp.toDouble() / trendMax).toFloat().coerceIn(0f, 1f) else 0f
                                Box(Modifier.width(8.dp).fillMaxHeight(maxOf(hi, 0.01f)).clip(RoundedCornerShape(2.dp)).background(Mf.positive))
                                Spacer(Modifier.width(3.dp))
                                Box(Modifier.width(8.dp).fillMaxHeight(maxOf(he, 0.01f)).clip(RoundedCornerShape(2.dp)).background(Mf.negative))
                            }
                            Text(Fmt.digits(m.monthValue.toString()), style = MaterialTheme.typography.labelSmall, color = Mf.textSecondary)
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Legend(Mf.positive, stringResource(R.string.income))
                    Legend(Mf.negative, stringResource(R.string.expenses))
                }
            }
        }
        if (expenses.isNotEmpty()) {
            item { SectionTitle(stringResource(R.string.spending_by_category)) }
            item {
                MfCard {
                    val max = expenses.first().second
                    expenses.forEachIndexed { i, (a, v) -> ShareBar(ui.name(a, ar), v, max, Mf.series[i % Mf.series.size], ui, hide) { nav.navigate(Routes.account(a.id)) } }
                }
            }
        }
        if (incomes.isNotEmpty()) {
            item { SectionTitle(stringResource(R.string.income_by_source)) }
            item {
                MfCard {
                    val max = incomes.first().second
                    incomes.forEach { (a, v) -> ShareBar(ui.name(a, ar), v, max, Mf.positive, ui, hide) { nav.navigate(Routes.account(a.id)) } }
                }
            }
        }
        item { SectionTitle(stringResource(R.string.balance_sheet)) }
        item {
            MfCard {
                val nw = ui.netWorth
                KeyValue(stringResource(R.string.total_assets), Fmt.money(nw.totalAssetsMinor, ui.book, hide))
                KeyValue(stringResource(R.string.total_liabilities), Fmt.money(nw.totalLiabilitiesMinor, ui.book, hide))
                KeyValue(stringResource(R.string.net_worth), Fmt.money(nw.marketMinor, ui.book, hide), Mf.gold)
                if (nw.unrealizedFxMinor != 0L) KeyValue(stringResource(R.string.unrealized_fx), Fmt.money(nw.unrealizedFxMinor, ui.book, hide, signed = true))
                if (!nw.complete) WarningLine(stringResource(R.string.missing_rates, nw.missingRates.joinToString(", ")))
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun Legend(color: Color, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(4.dp))
        Text(text, style = MaterialTheme.typography.labelSmall, color = Mf.textSecondary)
    }
}

// ------------------------------------------------------------------------------------------- calendar

@Composable
fun CalendarScreen(vm: MainViewModel, nav: NavHostController) {
    val ui by vm.ui.collectAsState()
    val hide by vm.prefs.hideBalances.collectAsState()
    val sessions by vm.sessions.collectAsState()
    val debts by vm.debts.collectAsState()
    var month by remember { mutableStateOf(YearMonth.now()) }
    var selected by remember { mutableStateOf(LocalDate.now()) }
    val from = month.atDay(1).toString()
    val to = month.atEndOfMonth().toString()
    val daily by remember(month) { vm.live { it.ledger().daily(from, to) } }.collectAsState(emptyList())
    val txns by remember(month) { vm.live { it.txns().between(from, to) } }.collectAsState(emptyList())
    val planned = sessions.filter { it.status == "PLANNED" }
    val dayMap = daily.associateBy { it.day }

    // Events that are forecasts, never cash (INV-07): planned sessions, due dates, expected settlements.
    fun eventsOn(d: String): List<Pair<Color, String>> = buildList {
        planned.filter { it.workDate == d }.forEach { s ->
            add(Mf.forecast to (ui.counterparties.firstOrNull { it.id == s.counterpartyId }?.name.orEmpty() + " · " + Fmt.money(s.grossMinor, ui.unit(s.currencyCode), hide)))
        }
        debts.filter { it.dueDate == d }.forEach { x ->
            add(Mf.warning to (ui.counterparties.firstOrNull { it.id == x.counterpartyId }?.name.orEmpty() + " · " + Fmt.money(x.principalMinor, ui.unit(x.currencyCode), hide)))
        }
        ui.advances.filter { it.expectedSettlementDate == d }.forEach { a ->
            add(Mf.warning to (ui.counterparties.firstOrNull { it.id == a.counterpartyId }?.name.orEmpty() + " · " + Fmt.money(a.amountMinor, ui.unit(a.currencyCode), hide)))
        }
    }

    val locale = LocalConfiguration.current.locales[0]
    val first = WeekFields.of(locale).firstDayOfWeek
    val lead = ((month.atDay(1).dayOfWeek.value - first.value) + 7) % 7
    val cells: List<LocalDate?> = List(lead) { null } + (1..month.lengthOfMonth()).map { month.atDay(it) }
    val weekdays = (0..6).map { DayOfWeek.of(((first.value - 1 + it) % 7) + 1).getDisplayName(TextStyle.NARROW, locale) }

    LazyColumn(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item { Text(stringResource(R.string.tab_calendar), style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(top = 12.dp)) }
        item { MonthSwitcher(month) { month = it; selected = it.atDay(1) } }
        item {
            Column {
                Row(Modifier.fillMaxWidth()) { weekdays.forEach { Text(it, Modifier.weight(1f), textAlign = TextAlign.Center, color = Mf.textTertiary, style = MaterialTheme.typography.labelSmall) } }
                cells.chunked(7).forEach { week ->
                    Row(Modifier.fillMaxWidth()) {
                        (0 until 7).forEach { i ->
                            val d = week.getOrNull(i)
                            Box(Modifier.weight(1f).aspectRatio(1f).padding(2.dp)) {
                                if (d != null) {
                                    val ds = d.toString()
                                    val t = dayMap[ds]
                                    val ev = eventsOn(ds)
                                    val isSel = d == selected
                                    Column(
                                        Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp))
                                            .background(if (isSel) Mf.surface3 else Mf.surface1)
                                            .let { if (d == LocalDate.now()) it.border(1.dp, Mf.gold, RoundedCornerShape(8.dp)) else it }
                                            .clickable { selected = d },
                                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                                    ) {
                                        Text(Fmt.digits(d.dayOfMonth.toString()), style = MaterialTheme.typography.labelMedium)
                                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                            if ((t?.income ?: 0) > 0) Dot(Mf.positive)
                                            if ((t?.expense ?: 0) > 0) Dot(Mf.negative)
                                            ev.map { it.first }.distinct().forEach { Dot(it) }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 6.dp)) {
                    Legend(Mf.positive, stringResource(R.string.income))
                    Legend(Mf.negative, stringResource(R.string.expenses))
                    Legend(Mf.forecast, stringResource(R.string.planned_short))
                    Legend(Mf.warning, stringResource(R.string.due_short))
                }
            }
        }
        val sel = selected.toString()
        item { SectionTitle(Fmt.digits(sel)) }
        val ev = eventsOn(sel)
        if (ev.isNotEmpty()) {
            item {
                MfCard {
                    ev.forEach { (c, text) -> Row(verticalAlignment = Alignment.CenterVertically) { Dot(c); Spacer(Modifier.width(8.dp)); Text(text) } }
                    Text(stringResource(R.string.forecast_note), color = Mf.textTertiary, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }
        val dayTxns = txns.filter { it.txnDate == sel }
        items(dayTxns, key = { it.id }) { t -> TxnRow(t, ui, hide) { nav.navigate(Routes.txn(t.id)) } }
        if (ev.isEmpty() && dayTxns.isEmpty()) item { Text(stringResource(R.string.nothing_this_day), color = Mf.textTertiary) }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun Dot(c: Color) = Box(Modifier.size(5.dp).clip(CircleShape).background(c))
