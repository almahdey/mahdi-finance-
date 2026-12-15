package com.mahdi.finance.ui.add

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.mahdi.finance.R
import com.mahdi.finance.data.ExpenseForm
import com.mahdi.finance.data.IncomeForm
import com.mahdi.finance.data.TransferForm
import com.mahdi.finance.data.TxnForm
import com.mahdi.finance.data.TxnType
import com.mahdi.finance.data.WorkForm
import com.mahdi.finance.data.db.AccountEntity
import com.mahdi.finance.data.db.CounterpartyEntity
import com.mahdi.finance.money.CurrencyUnit
import com.mahdi.finance.money.Money
import com.mahdi.finance.money.Ratio
import com.mahdi.finance.ui.Fmt
import com.mahdi.finance.ui.components.errorText
import com.mahdi.finance.ui.design.blockTouches
import com.mahdi.finance.ui.design.AmountEntry
import com.mahdi.finance.ui.design.Atmosphere
import com.mahdi.finance.ui.design.Dates
import com.mahdi.finance.ui.design.GoldButton
import com.mahdi.finance.ui.design.Ic
import com.mahdi.finance.ui.design.Keypad
import com.mahdi.finance.ui.design.ListRow
import com.mahdi.finance.ui.design.Money2
import com.mahdi.finance.ui.design.MoneyText
import com.mahdi.finance.ui.design.RoundIconButton
import com.mahdi.finance.ui.design.Sheet
import com.mahdi.finance.ui.design.TextAction
import com.mahdi.finance.ui.design.Visuals
import com.mahdi.finance.ui.design.closeLabel
import com.mahdi.finance.ui.design.isAr
import com.mahdi.finance.ui.design.moneyPlain
import com.mahdi.finance.ui.design.moneyString
import com.mahdi.finance.ui.design.rich
import com.mahdi.finance.ui.design.well
import com.mahdi.finance.ui.main.LedgerUi
import com.mahdi.finance.ui.main.MainViewModel
import com.mahdi.finance.ui.main.Routes
import com.mahdi.finance.ui.theme.Mf
import com.mahdi.finance.ui.theme.MfType
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/** What Quick Add opens with: the kind of entry and, from contextual verbs, a category or account. */
data class QuickRequest(val type: TxnType = TxnType.EXPENSE, val categoryId: Long? = null, val accountId: Long? = null)

private val MODES = listOf(TxnType.EXPENSE, TxnType.INCOME, TxnType.TRANSFER, TxnType.WORK)
private val HOURS = CurrencyUnit("HRS", 2)

private enum class Pick { ACCOUNT, ACCOUNT2, CATEGORIES, EMPLOYER, NOTE, DATE, MORE }

/**
 * Quick Add: the amount first, then one tap for the category, then save. Everything else
 * (account, date, note) is prefilled from the last entry of the same kind and changes in one tap.
 * The save button says exactly what will be recorded; a short undo follows every save.
 */
@Composable
fun QuickAddOverlay(vm: MainViewModel, nav: NavHostController, req: QuickRequest, onClose: () -> Unit) {
    val ui by vm.ui.collectAsState()
    val hide by vm.prefs.hideBalances.collectAsState()
    var type by remember { mutableStateOf(if (req.type in MODES) req.type else TxnType.EXPENSE) }
    val entry = remember { AmountEntry() }
    val rateEntry = remember { AmountEntry() }
    var rateFocus by remember { mutableStateOf(false) }
    var category by remember { mutableStateOf(req.categoryId) }
    var account by remember { mutableStateOf<Long?>(null) }
    var account2 by remember { mutableStateOf<Long?>(null) }
    var employer by remember { mutableStateOf<Long?>(null) }
    var date by remember { mutableStateOf(LocalDate.now()) }
    var note by remember { mutableStateOf("") }
    var pick by remember { mutableStateOf<Pick?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }

    // Defaults per kind: the last account used for this kind, else the first cash-like one.
    // The chosen values below are user overrides; when null the default applies.
    val accounts = if (type == TxnType.TRANSFER) ui.moneyAccounts else ui.payAccounts
    val lastAcc = vm.prefs.lastAccount(type.name)
    val accountId: Long? = account?.takeIf { id -> accounts.any { it.id == id } }
        ?: accounts.firstOrNull { it.id == lastAcc }?.id
        ?: req.accountId?.takeIf { id -> accounts.any { it.id == id } }
        ?: ui.cashLike.firstOrNull()?.id
        ?: accounts.firstOrNull()?.id
    val lastTo = vm.prefs.lastAccount("TRANSFER_TO")
    // The default destination has the same currency: a cross-currency move is an exchange and
    // would open on "use exchange" instead of a transfer ready to save.
    val fromCcy = accountId?.let { ui.byId[it] }?.currencyCode
    val account2Id: Long? = account2?.takeIf { id -> id != accountId && ui.moneyAccounts.any { it.id == id } }
        ?: ui.moneyAccounts.firstOrNull { it.id == lastTo && it.id != accountId && it.currencyCode == fromCcy }?.id
        ?: ui.moneyAccounts.firstOrNull { it.id != accountId && it.currencyCode == fromCcy }?.id
        ?: ui.moneyAccounts.firstOrNull { it.id != accountId }?.id
    val employers = ui.counterparties.filter { it.kind == "EMPLOYER" && !it.archived }
    val lastEmp = vm.prefs.lastAccount("WORK")
    val employerId: Long? = employer?.takeIf { id -> employers.any { it.id == id } }
        ?: employers.firstOrNull { it.id == lastEmp }?.id
        ?: employers.firstOrNull()?.id
    val cp: CounterpartyEntity? = employers.firstOrNull { it.id == employerId }
    val workUnit = ui.unit(cp?.defaultCurrency ?: ui.book.code)
    LaunchedEffect(cp?.id, type) {
        val r = cp?.defaultRateMinor
        if (type == TxnType.WORK && rateEntry.text.isEmpty() && r != null) rateEntry.text = Fmt.editable(r, workUnit.exponent)
    }

    val acc = accountId?.let { ui.byId[it] }
    val acc2 = account2Id?.let { ui.byId[it] }
    val unit = if (type == TxnType.WORK) HOURS else acc?.let { ui.ccy(it) } ?: ui.book
    val minor = entry.minor(unit)
    val categories = if (type == TxnType.INCOME) ui.incomeCategories else ui.expenseCategories
    val catAcc = categories.firstOrNull { it.id == category }
    val moneyCode = if (type == TxnType.WORK) workUnit.code else unit.code
    val rate: String? = if (moneyCode == ui.book.code) null else ui.rates[moneyCode]?.rate
    val rateMissing = moneyCode != ui.book.code && rate == null
    val minutes = if (type == TxnType.WORK) minor?.let { it * 60 / 100 } else null
    val hourly = rateEntry.minor(workUnit)
    val gross = if (minutes != null && hourly != null) Money.round(Ratio.of(minutes) * Ratio.of(hourly) / Ratio.of(60)) else null

    fun close() {
        pick = null
        onClose()
    }

    fun buildForm(): TxnForm? {
        val d = date.toString()
        val n = note.trim().takeIf { it.isNotEmpty() }
        val a = minor ?: return null
        return when (type) {
            TxnType.EXPENSE -> ExpenseForm(category ?: return null, accountId ?: return null, a, rate, d, n)
            TxnType.INCOME -> IncomeForm(category ?: return null, accountId ?: return null, a, rate, d, n)
            TxnType.TRANSFER -> {
                if (accountId == account2Id) return null
                if (acc?.currencyCode != acc2?.currencyCode) return null
                TransferForm(accountId ?: return null, account2Id ?: return null, a, 0, rate, d, n)
            }
            TxnType.WORK -> {
                val c = cp ?: return null
                val m = minutes?.takeIf { it > 0 } ?: return null
                WorkForm(c.id, m, hourly ?: return null, workUnit.code, rate, date = d, note = n)
            }
            else -> null
        }
    }

    // Labels that depend on the state.
    val sameCcy = type != TxnType.TRANSFER || acc?.currencyCode == acc2?.currencyCode
    val catName = catAcc?.let { Visuals.categoryName(it) }
    val amountText = minor?.let { if (type == TxnType.WORK) Fmt.digits(entry.text) else moneyPlain(it, unit) }
    val saveLabel = when {
        type == TxnType.WORK && cp == null -> stringResource(R.string.qa_add_employer)
        minor == null -> stringResource(if (type == TxnType.WORK) R.string.qa_enter_hours else R.string.qa_enter_amount)
        (type == TxnType.EXPENSE || type == TxnType.INCOME) && catName == null -> stringResource(R.string.qa_pick_category)
        type == TxnType.TRANSFER && accountId == account2Id -> stringResource(R.string.qa_same_account)
        !sameCcy -> stringResource(R.string.qa_diff_ccy)
        type == TxnType.WORK && hourly == null -> stringResource(R.string.qa_hourly_rate)
        type == TxnType.EXPENSE -> stringResource(R.string.qa_save_on, amountText.orEmpty(), catName.orEmpty())
        type == TxnType.INCOME -> stringResource(R.string.qa_save_from, amountText.orEmpty(), catName.orEmpty())
        type == TxnType.TRANSFER -> stringResource(R.string.qa_save_move, amountText.orEmpty())
        else -> stringResource(R.string.qa_save_work, amountText.orEmpty())
    }
    val form = buildForm()
    val savedText = when (type) {
        TxnType.EXPENSE -> stringResource(R.string.qa_saved_expense, amountText.orEmpty())
        TxnType.INCOME -> stringResource(R.string.qa_saved_income, amountText.orEmpty())
        TxnType.TRANSFER -> stringResource(R.string.qa_saved_transfer, amountText.orEmpty())
        else -> stringResource(R.string.qa_saved_work, amountText.orEmpty())
    }
    val undoLabel = stringResource(R.string.undo)
    val errText = error?.let { errorText(it) }

    val shown = remember { MutableTransitionState(false).apply { targetState = true } }
    Box(
        Modifier
            .fillMaxSize()
            .background(Mf.bg)
            .blockTouches()
            .testTag("quick_add"),
    ) {
        AnimatedVisibility(shown, enter = slideInVertically(tween(220)) { it / 8 } + fadeIn(tween(160))) {
            Atmosphere(warm = 0.7f) {
                Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
                    // ---- Kind row: close, the four everyday kinds, and the rest.
                    Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 8.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        RoundIconButton(Ic.Close, closeLabel(), { close() }, Modifier.testTag("qa_close"))
                        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                            MODES.forEach { t ->
                                KindTab(
                                    stringResource(
                                        when (t) {
                                            TxnType.EXPENSE -> R.string.act_expense
                                            TxnType.INCOME -> R.string.act_income
                                            TxnType.TRANSFER -> R.string.act_transfer
                                            else -> R.string.act_work
                                        },
                                    ),
                                    type == t, "qa_mode_${t.name.lowercase()}",
                                ) {
                                    if (type != t) {
                                        // Hours and money are different quantities: a typed amount never carries over.
                                        if ((type == TxnType.WORK) != (t == TxnType.WORK)) entry.clear()
                                        type = t
                                        if (req.categoryId == null || t != req.type) category = null
                                        account = null
                                        account2 = null
                                        rateFocus = false
                                        error = null
                                    }
                                }
                            }
                        }
                        // Other kinds (exchange, debts, investments…) behind a glyph, so it never reads as a fifth tab.
                        RoundIconButton(Ic.Dots, stringResource(R.string.qa_other_kinds), { pick = Pick.MORE }, Modifier.testTag("qa_more"))
                    }

                    // ---- Scrollable middle: prompt, amount, consequence, context, category.
                    Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                        Spacer(Modifier.height(14.dp))
                        Text(
                            stringResource(
                                when (type) {
                                    TxnType.EXPENSE -> R.string.qa_spent_prompt
                                    TxnType.INCOME -> R.string.qa_income_prompt
                                    TxnType.TRANSFER -> R.string.qa_transfer_prompt
                                    else -> R.string.qa_work_prompt
                                },
                            ),
                            style = MfType.body, color = Mf.textSecondary, modifier = Modifier.padding(horizontal = 24.dp),
                        )
                        AmountDisplay(entry, type, unit, !rateFocus, Modifier.padding(horizontal = 24.dp).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { rateFocus = false })
                        Consequence(type, ui, acc, acc2, minor, unit, gross, workUnit, hide)

                        if (type == TxnType.WORK && cp == null) {
                            Column(Modifier.fillMaxWidth().padding(24.dp)) {
                                Text(stringResource(R.string.qa_no_employer), style = MfType.body, color = Mf.textSecondary)
                                TextAction(stringResource(R.string.qa_add_employer), { close(); nav.navigate("employers") })
                            }
                        }

                        // Context chips: one tap each.
                        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            when (type) {
                                TxnType.TRANSFER -> {
                                    // Two pods, labelled, with what each holds now; the arrow follows reading direction.
                                    AccountPod(stringResource(R.string.qa_from), acc, ui, hide, Modifier.weight(1f), "qa_account") { pick = Pick.ACCOUNT }
                                    Icon(Ic.ChevronForward, null, tint = Mf.textSecondary, modifier = Modifier.padding(horizontal = 6.dp).size(20.dp))
                                    AccountPod(stringResource(R.string.qa_to), acc2, ui, hide, Modifier.weight(1f), "qa_account2") { pick = Pick.ACCOUNT2 }
                                }
                                TxnType.WORK -> {
                                    ContextChip(Ic.Briefcase, cp?.name ?: stringResource(R.string.qa_add_employer), Modifier.weight(1f), "qa_employer") { pick = Pick.EMPLOYER }
                                    Spacer(Modifier.width(8.dp))
                                    RateChip(rateEntry, workUnit, rateFocus, Modifier.weight(1f)) { rateFocus = !rateFocus }
                                }
                                else -> ContextChip(Visuals.accountIcon(acc), ui.name(acc, isAr()), Modifier.weight(1f), "qa_account") { pick = Pick.ACCOUNT }
                            }
                        }
                        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                            val today = LocalDate.now()
                            ContextChip(Ic.Calendar, if (date == today) stringResource(R.string.today_word) else Dates.relative(date, today) + if (isAr()) "، " + Dates.dayMonth(date) else ", " + Dates.dayMonth(date), Modifier.weight(1f), "qa_date") { pick = Pick.DATE }
                            Spacer(Modifier.width(8.dp))
                            ContextChip(Ic.Note, note.ifBlank { stringResource(R.string.qa_note) }, Modifier.weight(1f), "qa_note", quiet = note.isBlank()) { pick = Pick.NOTE }
                        }

                        if (rateMissing) {
                            Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Ic.Warning, null, tint = Mf.warning, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(R.string.qa_rate_missing, moneyCode), style = MfType.caption, color = Mf.textSecondary, modifier = Modifier.weight(1f))
                                TextAction(stringResource(R.string.qa_add_rate), { close(); nav.navigate("currencies") })
                            }
                        }
                        if (!sameCcy) {
                            Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(stringResource(R.string.qa_diff_ccy), style = MfType.caption, color = Mf.textSecondary, modifier = Modifier.weight(1f))
                                TextAction(stringResource(R.string.qa_use_exchange), { close(); nav.navigate(Routes.form(TxnType.EXCHANGE)) })
                            }
                        }

                        if (type == TxnType.EXPENSE || type == TxnType.INCOME) {
                            CategoryGrid(vm, ui, type, categories, category, onPick = { category = it }, onAll = { pick = Pick.CATEGORIES })
                        }
                        if (errText != null) {
                            Text(errText, style = MfType.caption, color = Mf.negative, modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp).testTag("qa_error"))
                        }
                        Spacer(Modifier.height(8.dp))
                    }

                    // ---- Keypad and the one action.
                    Keypad(if (rateFocus) rateEntry else entry, if (rateFocus) workUnit else unit, Modifier.padding(horizontal = 16.dp), keyHeight = 54.dp)
                    Spacer(Modifier.height(10.dp))
                    GoldButton(
                        saveLabel,
                        onClick = {
                            val f = form
                            if (f != null && !saving && !rateMissing) {
                                saving = true
                                error = null
                                val t = type
                                val a = accountId
                                val a2 = account2Id
                                val c = category
                                val e = employerId
                                vm.record(f, savedText, undoLabel, onDone = {
                                    when (t) {
                                        TxnType.WORK -> e?.let { vm.prefs.setLastAccount("WORK", it) }
                                        TxnType.TRANSFER -> {
                                            a?.let { vm.prefs.setLastAccount("TRANSFER", it) }
                                            a2?.let { vm.prefs.setLastAccount("TRANSFER_TO", it) }
                                        }
                                        else -> {
                                            a?.let { vm.prefs.setLastAccount(t.name, it) }
                                            c?.let { vm.prefs.pushRecentCategory(t.name, it) }
                                        }
                                    }
                                    close()
                                }, onError = {
                                    saving = false
                                    error = it
                                })
                            } else if (type == TxnType.WORK && cp == null) {
                                close()
                                nav.navigate("employers")
                            }
                        },
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 10.dp).testTag("qa_save"),
                        enabled = (form != null && !rateMissing && !saving) || (type == TxnType.WORK && cp == null),
                    )
                }
            }
        }

        when (pick) {
            Pick.ACCOUNT, Pick.ACCOUNT2 -> {
                val second = pick == Pick.ACCOUNT2
                val list = if (type == TxnType.TRANSFER) ui.moneyAccounts else ui.payAccounts
                Sheet(
                    { pick = null },
                    stringResource(
                        when {
                            type == TxnType.TRANSFER && second -> R.string.qa_to
                            type == TxnType.TRANSFER -> R.string.qa_from
                            type == TxnType.INCOME -> R.string.qa_into
                            else -> R.string.qa_pay_from
                        },
                    ),
                ) {
                    AccountList(ui, list, if (second) account2Id else accountId, hide) { id ->
                        if (second) account2 = id else account = id
                        pick = null
                    }
                }
            }
            Pick.EMPLOYER -> Sheet({ pick = null }, stringResource(R.string.qa_employer)) {
                LazyColumn {
                    items(employers, key = { it.id }) { c ->
                        ListRow(c.name, icon = Ic.Briefcase, iconTint = if (c.id == employerId) Mf.teal else Mf.textSecondary, onClick = {
                            employer = c.id
                            rateEntry.text = c.defaultRateMinor?.let { Fmt.editable(it, ui.unit(c.defaultCurrency ?: ui.book.code).exponent) }.orEmpty()
                            pick = null
                        })
                    }
                    item { ListRow(stringResource(R.string.qa_add_employer), icon = Ic.Plus, iconTint = Mf.gold, onClick = { close(); nav.navigate("employers") }) }
                }
            }
            Pick.CATEGORIES -> Sheet({ pick = null }, stringResource(R.string.qa_all_categories)) {
                LazyVerticalGrid(GridCells.Fixed(4), Modifier.weight(1f, fill = false).padding(horizontal = 12.dp)) {
                    items(categories, key = { it.id }) { c ->
                        CategoryTile(c, c.id == category) {
                            category = c.id
                            pick = null
                        }
                    }
                }
                TextAction(stringResource(R.string.qa_manage_categories), { close(); nav.navigate("categories") }, Modifier.padding(horizontal = 12.dp))
            }
            Pick.NOTE -> Sheet({ pick = null }, stringResource(R.string.qa_note)) {
                var draft by remember { mutableStateOf(note) }
                OutlinedTextField(
                    draft, { draft = it.take(120) },
                    Modifier.fillMaxWidth().padding(horizontal = 20.dp).testTag("qa_note_field"),
                    placeholder = { Text(stringResource(R.string.qa_note_hint)) }, singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Mf.gold, cursorColor = Mf.gold),
                )
                Spacer(Modifier.height(12.dp))
                GoldButton(stringResource(R.string.qa_done), { note = draft; pick = null }, Modifier.fillMaxWidth().padding(horizontal = 20.dp).testTag("qa_note_done"))
            }
            Pick.DATE -> QuickDate(date, { date = it; pick = null }, { pick = null })
            Pick.MORE -> Sheet({ pick = null }, stringResource(R.string.qa_other_kinds)) {
                LazyColumn {
                    val more = listOf(
                        Triple(TxnType.EXCHANGE, R.string.exchange_title, Ic.Exchange),
                        Triple(TxnType.WAGE_PAYMENT, R.string.wage_received, Ic.Briefcase),
                        Triple(TxnType.DEBT, R.string.qa_kind_debt, Ic.Handshake),
                        Triple(TxnType.ADVANCE, R.string.advance_received, Ic.Hourglass),
                        Triple(TxnType.ADVANCE_REPAY, R.string.advance_repaid, Ic.Hourglass),
                        Triple(TxnType.INVEST, R.string.qa_kind_invest, Ic.ChartUp),
                        Triple(TxnType.INVEST_INCOME, R.string.invest_income_title, Ic.Coins),
                        Triple(TxnType.OPENING, R.string.opening_title, Ic.Flag),
                    )
                    items(more, key = { it.first.name }) { (t, label, icon) ->
                        ListRow(stringResource(label), icon = icon, onClick = { close(); nav.navigate(Routes.form(t)) }, modifier = Modifier.testTag("qa_kind_${t.name.lowercase()}"))
                    }
                }
            }
            null -> Unit
        }
    }
}

@Composable
private fun KindTab(text: String, on: Boolean, tag: String, onClick: () -> Unit) {
    Column(
        Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Tab, onClick = onClick)
            .semantics { selected = on }
            .padding(horizontal = 9.dp)
            .testTag(tag),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(12.dp))
        Text(text, style = if (on) MfType.bodyStrong else MfType.body, color = if (on) Mf.textPrimary else Mf.textTertiary, maxLines = 1)
        Spacer(Modifier.height(5.dp))
        Box(Modifier.size(width = 16.dp, height = 2.dp).clip(RoundedCornerShape(1.dp)).background(if (on) Mf.gold else Color.Transparent))
    }
}

@Composable
private fun AmountDisplay(entry: AmountEntry, type: TxnType, unit: CurrencyUnit, active: Boolean, modifier: Modifier) {
    val sign = when (type) {
        TxnType.EXPENSE -> "−"
        TxnType.INCOME -> "+"
        else -> ""
    }
    val color = when {
        entry.text.isEmpty() -> Mf.textTertiary
        type == TxnType.EXPENSE -> Mf.negative
        type == TxnType.INCOME -> Mf.positive
        else -> Mf.textPrimary
    }
    Row(modifier.fillMaxWidth().padding(vertical = 2.dp).testTag("qa_amount"), verticalAlignment = Alignment.Bottom) {
        Text(
            buildAmount(sign, entry.display()),
            style = MfType.hero.copy(fontFamily = if (Fmt.arabicDigits) com.mahdi.finance.ui.theme.Readex else MfType.hero.fontFamily),
            color = if (active) color else color.copy(alpha = 0.55f), maxLines = 1,
        )
        Spacer(Modifier.width(8.dp))
        Text(
            if (type == TxnType.WORK) stringResource(R.string.qa_hours_unit) else Money2.label(unit.code),
            style = MfType.body, color = Mf.textTertiary, modifier = Modifier.padding(bottom = 8.dp),
        )
    }
}

// The sign sits inside the isolate, so Arabic shows "−25,000" like every other screen.
private fun buildAmount(sign: String, n: String): String = Fmt.LRI + sign + n + Fmt.PDI

@Composable
private fun Consequence(type: TxnType, ui: LedgerUi, acc: AccountEntity?, acc2: AccountEntity?, minor: Long?, unit: CurrencyUnit, gross: Long?, workUnit: CurrencyUnit, hide: Boolean) {
    val book = ui.book
    val avail = ui.availableCash.availableMinor
    fun toBook(m: Long, u: CurrencyUnit): Long? = if (u.code == book.code) m else ui.rateMap[u.code]?.let { Money.convert(m, u, book, it) }
    val st = MfType.caption
    val text = when (type) {
        TxnType.EXPENSE -> {
            val v = minor?.let { toBook(it, unit) } ?: 0L
            if (acc?.isLiquid == true) rich(stringResource(R.string.qa_left_after), moneyString(Money.subtract(avail, v), book, st, hide, color = if (avail - v < 0) Mf.negative else Mf.textPrimary)) else null
        }
        TxnType.INCOME -> {
            val v = minor?.let { toBook(it, unit) } ?: 0L
            rich(stringResource(R.string.qa_becomes), moneyString(Money.add(avail, v), book, st, hide, color = Mf.textPrimary))
        }
        TxnType.TRANSFER -> rich(stringResource(R.string.not_spending))
        else -> gross?.let { rich(stringResource(R.string.qa_earned), moneyString(it, workUnit, st, hide, color = Mf.positive)) }
    }
    if (text != null) Text(text, style = st, color = Mf.textSecondary, modifier = Modifier.padding(horizontal = 24.dp).testTag("qa_consequence"))
}

@Composable
private fun AccountPod(label: String, a: AccountEntity?, ui: LedgerUi, hide: Boolean, modifier: Modifier, tag: String, onClick: () -> Unit) {
    Column(
        modifier
            .heightIn(min = 76.dp)
            .well(RoundedCornerShape(16.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag(tag),
    ) {
        Text(label, style = MfType.micro, color = Mf.textTertiary)
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 2.dp)) {
            Icon(Visuals.accountIcon(a), null, tint = Mf.textSecondary, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(ui.name(a, isAr()), style = MfType.caption, color = Mf.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Icon(Ic.ChevronDown, null, tint = Mf.textTertiary, modifier = Modifier.size(14.dp))
        }
        if (a != null) MoneyText(ui.balance(a.id).amountMinor, ui.ccy(a), MfType.micro, masked = hide, color = Mf.textSecondary, modifier = Modifier.padding(top = 2.dp))
    }
}

@Composable
private fun ContextChip(icon: ImageVector, text: String, modifier: Modifier, tag: String, quiet: Boolean = false, onClick: () -> Unit) {
    Row(
        modifier
            .heightIn(min = 48.dp)
            .well(RoundedCornerShape(14.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = Mf.textSecondary, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(text, style = MfType.caption, color = if (quiet) Mf.textTertiary else Mf.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        Icon(Ic.ChevronDown, null, tint = Mf.textTertiary, modifier = Modifier.size(14.dp))
    }
}

@Composable
private fun RateChip(rateEntry: AmountEntry, unit: CurrencyUnit, focus: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Row(
        modifier
            .heightIn(min = 48.dp)
            .well(RoundedCornerShape(14.dp))
            .border(1.dp, if (focus) Mf.teal else Color.Transparent, RoundedCornerShape(14.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp)
            .testTag("qa_rate"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Ic.Timer, null, tint = if (focus) Mf.teal else Mf.textSecondary, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        val m = rateEntry.minor(unit)
        Text(
            if (m != null) stringResource(R.string.qa_per_hour, moneyPlain(m, unit)) else stringResource(R.string.qa_hourly_rate),
            style = MfType.caption, color = if (m != null) Mf.textPrimary else Mf.textTertiary, maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun CategoryGrid(vm: MainViewModel, ui: LedgerUi, type: TxnType, categories: List<AccountEntity>, selected: Long?, onPick: (Long) -> Unit, onAll: () -> Unit) {
    val recent = remember(type) { vm.prefs.recentCategories(type.name) }
    val ordered = (recent.mapNotNull { id -> categories.firstOrNull { it.id == id } } + categories).distinctBy { it.id }
    // Seven quick picks; the selected one always shows, even if it came from "all categories".
    val sel = categories.firstOrNull { it.id == selected }
    val shown = (listOfNotNull(sel?.takeIf { s -> ordered.take(7).none { it.id == s.id } }) + ordered).distinctBy { it.id }.take(7)
    Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp).testTag("qa_categories")) {
        Text(stringResource(R.string.qa_category), style = MfType.caption, color = Mf.textTertiary, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
        val cells = shown.map<AccountEntity, AccountEntity?> { it } + listOf(null)
        cells.chunked(4).forEach { row ->
            Row(Modifier.fillMaxWidth()) {
                row.forEach { c ->
                    Box(Modifier.weight(1f)) {
                        if (c != null) CategoryTile(c, c.id == selected) { onPick(c.id) }
                        else AllTile(onAll)
                    }
                }
                repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun CategoryTile(c: AccountEntity, on: Boolean, onClick: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(4.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (on) Mf.teal.copy(alpha = 0.12f) else Color.Transparent)
            .border(1.dp, if (on) Mf.teal.copy(alpha = 0.7f) else Color.Transparent, RoundedCornerShape(16.dp))
            .clickable(role = Role.RadioButton, onClick = onClick)
            .semantics { selected = on }
            .padding(vertical = 8.dp)
            .testTag("qa_cat_${c.code}"),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(Visuals.categoryIcon(c), null, tint = if (on) Mf.teal else Mf.textSecondary, modifier = Modifier.size(26.dp))
        Spacer(Modifier.height(6.dp))
        Text(Visuals.categoryName(c), style = MfType.micro, color = if (on) Mf.textPrimary else Mf.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
    }
}

@Composable
private fun AllTile(onClick: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(4.dp).clip(RoundedCornerShape(16.dp)).clickable(role = Role.Button, onClick = onClick).padding(vertical = 8.dp).testTag("qa_all_categories"),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(Ic.Dots, null, tint = Mf.textTertiary, modifier = Modifier.size(26.dp))
        Spacer(Modifier.height(6.dp))
        Text(stringResource(R.string.qa_all_categories), style = MfType.micro, color = Mf.textTertiary, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun AccountList(ui: LedgerUi, list: List<AccountEntity>, selected: Long?, hide: Boolean, onPick: (Long) -> Unit) {
    LazyColumn {
        items(list, key = { it.id }) { a ->
            ListRow(
                ui.name(a, isAr()),
                icon = Visuals.accountIcon(a),
                iconTint = if (a.id == selected) Mf.teal else Mf.textSecondary,
                onClick = { onPick(a.id) },
                modifier = Modifier.testTag("pick_account_${a.id}"),
            ) {
                MoneyText(ui.balance(a.id).amountMinor, ui.ccy(a), MfType.figureSmall, masked = hide, color = Mf.textSecondary)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QuickDate(date: LocalDate, onPick: (LocalDate) -> Unit, onDismiss: () -> Unit) {
    val state = rememberDatePickerState(initialSelectedDateMillis = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli())
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                state.selectedDateMillis?.let { onPick(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()) } ?: onDismiss()
            }) { Text(stringResource(R.string.ok), color = Mf.gold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel), color = Mf.textSecondary) } },
    ) { DatePicker(state = state) }
}
