package com.mahdi.finance.ui.activity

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.mahdi.finance.R
import com.mahdi.finance.data.TxnType
import com.mahdi.finance.data.db.TxnEntity
import com.mahdi.finance.money.Money
import com.mahdi.finance.ui.Fmt
import com.mahdi.finance.ui.add.QuickRequest
import com.mahdi.finance.ui.design.Atmosphere
import com.mahdi.finance.ui.design.Chip
import com.mahdi.finance.ui.design.ChipRow
import com.mahdi.finance.ui.design.Dates
import com.mahdi.finance.ui.design.DayStrip
import com.mahdi.finance.ui.design.Empty
import com.mahdi.finance.ui.design.Ic
import com.mahdi.finance.ui.design.IconBadge
import com.mahdi.finance.ui.design.MoneyText
import com.mahdi.finance.ui.design.RoundIconButton
import com.mahdi.finance.ui.design.ScreenTitle
import com.mahdi.finance.ui.design.TextAction
import com.mahdi.finance.ui.design.TxnFace
import com.mahdi.finance.ui.design.describe
import com.mahdi.finance.ui.design.moneyString
import com.mahdi.finance.ui.design.plain
import com.mahdi.finance.ui.design.rich
import com.mahdi.finance.ui.design.well
import com.mahdi.finance.ui.main.LedgerUi
import com.mahdi.finance.ui.main.MainViewModel
import com.mahdi.finance.ui.theme.Mf
import com.mahdi.finance.ui.theme.MfType
import java.time.LocalDate
import java.time.YearMonth

/** The everyday groups the filter offers; each is a set of transaction kinds. */
private enum class Group(val label: Int, val types: Set<String>) {
    ALL(R.string.all, emptySet()),
    SPEND(R.string.spending_word, setOf("EXPENSE")),
    EARN(R.string.income_word, setOf("INCOME", "WORK", "INVEST_INCOME", "WAGE_PAYMENT")),
    MOVE(R.string.f_moves, setOf("TRANSFER", "EXCHANGE")),
    DEBT(R.string.f_debts, setOf("DEBT", "ADVANCE", "ADVANCE_REPAY")),
    INVEST(R.string.f_invest, setOf("INVEST", "INVEST_INCOME")),
}

/**
 * Activity: everything recorded, newest first, grouped by day. A month at a time with a daily
 * spending strip; search reaches every month. Tapping a line opens its plain details.
 */
@Composable
fun ActivityScreen(vm: MainViewModel, nav: NavHostController, quick: (QuickRequest) -> Unit) {
    val ui by vm.ui.collectAsState()
    val hide by vm.prefs.hideBalances.collectAsState()
    val dash by vm.dashboard.collectAsState()
    val today = LocalDate.now()
    var ymText by rememberSaveable { mutableStateOf(YearMonth.from(today).toString()) }
    val ym = YearMonth.parse(ymText)
    var query by rememberSaveable { mutableStateOf("") }
    var searching by rememberSaveable { mutableStateOf(false) }
    var group by rememberSaveable { mutableStateOf(Group.ALL) }
    var day by remember(ymText) { mutableStateOf<Int?>(null) }
    var open by remember { mutableStateOf<Long?>(null) }

    val q = query.trim()
    val monthList by remember(ymText) { vm.live { it.txns().between(ym.atDay(1).toString(), ym.atEndOfMonth().toString()) } }.collectAsState(emptyList())
    val searchList by remember(q) { vm.live { it.txns().list(q, "", 400) } }.collectAsState(emptyList())

    // Faces are built once per composition for the lines in view of the filters.
    val source = if (q.isNotEmpty()) searchList else monthList.asReversed()
    val faced = source.map { it to describe(it, ui) }
    val dayPick = day
    val filtered = faced.filter { (t, _) ->
        (group == Group.ALL || t.userType in group.types) &&
            (dayPick == null || q.isNotEmpty() || t.txnDate == ym.atDay(dayPick + 1).toString())
    }
    // Search also matches the plain names people see (category, account, person), not only notes.
    val shown = if (q.isEmpty()) filtered else (filtered + faced.filter { (t, f) ->
        (group == Group.ALL || t.userType in group.types) && (f.title.contains(q, true) || f.subtitle.contains(q, true))
    }).distinctBy { it.first.id }.sortedWith(compareByDescending<Pair<TxnEntity, TxnFace>> { it.first.txnDate }.thenByDescending { it.first.id })

    // Month summary: spending and income only; moves between your own money are neither.
    var spent = 0L
    var earned = 0L
    val perDay = LongArray(ym.lengthOfMonth())
    monthList.forEach { t ->
        when (t.userType) {
            "EXPENSE" -> {
                spent = Money.add(spent, t.bookAmountMinor)
                val d = runCatching { LocalDate.parse(t.txnDate).dayOfMonth }.getOrNull()
                if (d != null) perDay[d - 1] = Money.add(perDay[d - 1], t.bookAmountMinor)
            }
            "INCOME", "WORK", "INVEST_INCOME" -> earned = Money.add(earned, t.bookAmountMinor)
        }
    }
    val todayIndex = when {
        ym == YearMonth.from(today) -> today.dayOfMonth - 1
        ym.isBefore(YearMonth.from(today)) -> perDay.size
        else -> -1
    }
    val pips = dash?.upcoming.orEmpty().filter { YearMonth.from(it.date) == ym && it.date.isAfter(today) }.map { it.date.dayOfMonth - 1 }.toSet()

    Atmosphere(warm = 0.5f) {
        LazyColumn(Modifier.fillMaxSize().testTag("activity"), contentPadding = PaddingValues(bottom = 128.dp)) {
            item {
                ScreenTitle(stringResource(R.string.tab_activity)) {
                    RoundIconButton(if (searching) Ic.Close else Ic.Search, stringResource(R.string.search), {
                        searching = !searching
                        if (!searching) query = ""
                    }, Modifier.testTag("activity_search"))
                }
            }
            if (searching) item { SearchField(query) { query = it } }
            if (q.isEmpty()) {
                item {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        RoundIconButton(Ic.ChevronBack, stringResource(R.string.prev_month), { ymText = ym.minusMonths(1).toString() }, Modifier.testTag("month_prev"))
                        Text(Dates.monthYear(ym), style = MfType.heading, color = Mf.textPrimary, modifier = Modifier.weight(1f).testTag("month_label"), maxLines = 1)
                        if (ym.isBefore(YearMonth.from(today))) {
                            RoundIconButton(Ic.ChevronForward, stringResource(R.string.next_month), { ymText = ym.plusMonths(1).toString() }, Modifier.testTag("month_next"))
                        }
                    }
                }
                item {
                    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp)) {
                        val st = MfType.body
                        Text(
                            rich(
                                stringResource(R.string.act_summary),
                                moneyString(spent, ui.book, st, hide, color = Mf.textPrimary),
                                moneyString(earned, ui.book, st, hide, color = Mf.positive),
                            ),
                            style = st, color = Mf.textSecondary, modifier = Modifier.testTag("activity_summary"),
                        )
                        Spacer(Modifier.height(10.dp))
                        DayStrip(
                            perDay.toList(), todayIndex, selected = day, onSelect = { day = it }, pips = pips,
                            description = stringResource(R.string.daily_spending), modifier = Modifier.testTag("day_strip"),
                        )
                        // Days run left to right in both languages, like the bars above them.
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Row(Modifier.fillMaxWidth()) {
                                Text(Fmt.digits("1"), style = MfType.micro, color = Mf.textTertiary)
                                Spacer(Modifier.weight(1f))
                                Text(Fmt.digits(ym.lengthOfMonth().toString()), style = MfType.micro, color = Mf.textTertiary)
                            }
                        }
                        if (day == null) Text(stringResource(R.string.strip_caption), style = MfType.micro, color = Mf.textTertiary, modifier = Modifier.padding(top = 2.dp))
                        val dSel = day
                        if (dSel != null) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    rich(stringResource(R.string.day_filter), plain(Dates.dayMonth(ym.atDay(dSel + 1))), moneyString(perDay[dSel], ui.book, MfType.caption, hide, color = Mf.textPrimary)),
                                    style = MfType.caption, color = Mf.teal, modifier = Modifier.weight(1f),
                                )
                                TextAction(stringResource(R.string.clear), { day = null })
                            }
                        }
                    }
                }
            }
            item {
                ChipRow(Modifier.padding(vertical = 8.dp)) {
                    Group.entries.forEach { g -> Chip(stringResource(g.label), group == g, { group = g }, Modifier.testTag("filter_${g.name.lowercase()}")) }
                }
            }
            if (shown.isEmpty()) {
                item {
                    if (q.isNotEmpty()) Empty(stringResource(R.string.no_results), icon = Ic.Search)
                    else Empty(stringResource(R.string.no_activity_month), action = stringResource(R.string.act_expense), onAction = { quick(QuickRequest(TxnType.EXPENSE)) }, icon = Ic.Note)
                }
            }
            // Day groups.
            val byDay = shown.groupBy { it.first.txnDate }
            byDay.forEach { (d, rows) ->
                val date = Dates.parse(d) ?: today
                item(key = "h_$d") { DayHeader(date, today, rows.map { it.second }, ui, hide) }
                items(rows, key = { it.first.id }) { (t, f) -> TxnLine(f, hide) { open = t.id } }
            }
        }
    }
    open?.let { id -> TxnDetailSheet(vm, nav, id) { open = null } }
}

@Composable
private fun SearchField(text: String, onText: (String) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp).heightIn(min = 52.dp).well(RoundedCornerShape(16.dp)).padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Ic.Search, null, tint = Mf.textTertiary, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f)) {
            if (text.isEmpty()) Text(stringResource(R.string.search_hint), style = MfType.body, color = Mf.textTertiary)
            BasicTextField(
                text, onText, singleLine = true, textStyle = MfType.body.copy(color = Mf.textPrimary), cursorBrush = SolidColor(Mf.gold),
                modifier = Modifier.fillMaxWidth().testTag("search_field"),
            )
        }
    }
}

@Composable
private fun DayHeader(date: LocalDate, today: LocalDate, faces: List<TxnFace>, ui: LedgerUi, hide: Boolean) {
    // Earned and spent side by side, never netted: "+43,000" on a day when cash fell reads wrong.
    // Moves between your own accounts count as neither. Book currency only when every line is.
    val same = faces.all { it.unit.code == ui.book.code }
    var earned = 0L
    var spent = 0L
    if (same) faces.forEach { f ->
        if (f.tone != TxnFace.Tone.MOVE) {
            if (f.amountMinor > 0) earned = Money.add(earned, f.amountMinor) else spent = Money.add(spent, -f.amountMinor)
        }
    }
    Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(Dates.heading(date, today), style = MfType.caption, color = Mf.textTertiary, modifier = Modifier.weight(1f))
        if (earned > 0) MoneyText(earned, ui.book, MfType.caption, masked = hide, signed = true, color = Mf.textTertiary, currencyColor = Mf.textTertiary)
        if (earned > 0 && spent > 0) Spacer(Modifier.width(12.dp))
        if (spent > 0) MoneyText(-spent, ui.book, MfType.caption, masked = hide, signed = true, color = Mf.textTertiary, currencyColor = Mf.textTertiary)
    }
}

@Composable
fun TxnLine(f: TxnFace, hide: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).heightIn(min = 64.dp).padding(horizontal = 20.dp, vertical = 8.dp).testTag("txn_row"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconBadge(f.icon, size = 42.dp, tint = if (f.tone == TxnFace.Tone.EARN) Mf.positive else Mf.textSecondary)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(f.title, style = MfType.body, color = Mf.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (f.subtitle.isNotEmpty()) Text(f.subtitle, style = MfType.caption, color = Mf.textTertiary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.width(10.dp))
        MoneyText(
            f.amountMinor, f.unit, MfType.figureSmall, masked = hide, signed = f.tone != TxnFace.Tone.MOVE,
            color = when (f.tone) {
                TxnFace.Tone.EARN -> Mf.positive
                TxnFace.Tone.SPEND -> Mf.textPrimary
                TxnFace.Tone.MOVE -> Mf.textSecondary
            },
        )
    }
}
