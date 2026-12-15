package com.mahdi.finance.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.mahdi.finance.R
import com.mahdi.finance.ledger.ChartOfAccounts
import com.mahdi.finance.data.AdvanceForm
import com.mahdi.finance.data.AdvanceRepayForm
import com.mahdi.finance.data.DebtForm
import com.mahdi.finance.data.ExchangeForm
import com.mahdi.finance.data.ExpenseForm
import com.mahdi.finance.data.IncomeForm
import com.mahdi.finance.data.InvestForm
import com.mahdi.finance.data.InvestIncomeForm
import com.mahdi.finance.data.OpeningForm
import com.mahdi.finance.data.TransferForm
import com.mahdi.finance.data.TxnForm
import com.mahdi.finance.data.TxnType
import com.mahdi.finance.data.WagePaymentForm
import com.mahdi.finance.data.WorkForm
import com.mahdi.finance.data.db.AccountEntity
import com.mahdi.finance.data.db.CounterpartyEntity
import com.mahdi.finance.ledger.Workflows
import com.mahdi.finance.money.CurrencyUnit
import com.mahdi.finance.money.Money
import com.mahdi.finance.money.Rate
import com.mahdi.finance.money.Ratio
import com.mahdi.finance.ui.Fmt
import com.mahdi.finance.ui.components.AccountPicker
import com.mahdi.finance.ui.components.AmountField
import com.mahdi.finance.ui.components.DateField
import com.mahdi.finance.ui.components.KeyValue
import com.mahdi.finance.ui.components.MfCard
import com.mahdi.finance.ui.components.MfTopBar
import com.mahdi.finance.ui.components.Picker
import com.mahdi.finance.ui.components.TextInput
import com.mahdi.finance.ui.components.errorText
import com.mahdi.finance.ui.components.isArabic
import com.mahdi.finance.ui.main.LedgerUi
import com.mahdi.finance.ui.main.MainViewModel
import com.mahdi.finance.ui.theme.Mf

private fun parseOk(text: String, unit: CurrencyUnit): Long? = (Fmt.parse(text, unit) as? Fmt.Parsed.Ok)?.minor

private class FormState {
    var amount by mutableStateOf("")
    var amount2 by mutableStateOf("")
    var fee by mutableStateOf("")
    var account by mutableStateOf<Long?>(null)
    var account2 by mutableStateOf<Long?>(null)
    var category by mutableStateOf<Long?>(null)
    var counterparty by mutableStateOf<Long?>(null)
    var date by mutableStateOf(today())
    var note by mutableStateOf("")
    var rate by mutableStateOf("")
    var hours by mutableStateOf("")
    var minutes by mutableStateOf("")
    var hourly by mutableStateOf("")
    var planned by mutableStateOf(false)
    var action by mutableStateOf("BORROW")
    var method by mutableStateOf("OFFSET_WAGES")
    var dueDate by mutableStateOf("")
    var excess by mutableStateOf<String?>(null)
    var quantity by mutableStateOf("")
    var asset by mutableStateOf<Long?>(null)
    var loaded by mutableStateOf(false)
}

@Composable
private fun titleFor(type: TxnType): String = typeLabel(type.name)

@Composable
fun TxnFormScreen(vm: MainViewModel, nav: NavHostController, type: TxnType, txnId: Long?, extra: String) {
    val ui by vm.ui.collectAsState()
    val assets by vm.assets.collectAsState()
    val s = remember { FormState() }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var newCp by remember { mutableStateOf<String?>(null) }
    val book = ui.book

    LaunchedEffect(txnId, ui.ready) {
        if (!ui.ready || s.loaded) return@LaunchedEffect
        s.loaded = true
        if (txnId != null) vm.read { vm.service.currentForm(txnId) }?.let { load(s, it, ui) }
        else {
            if (type == TxnType.EXPENSE || type == TxnType.INCOME || type == TxnType.TRANSFER) s.account = ui.cashLike.firstOrNull()?.id
            extra.toLongOrNull()?.let {
                when (type) {
                    TxnType.WORK, TxnType.WAGE_PAYMENT, TxnType.ADVANCE, TxnType.ADVANCE_REPAY -> s.counterparty = it
                    TxnType.INVEST -> s.asset = it
                    else -> s.account = it
                }
            }
            // Debt actions arrive as "REPAY" or "REPAY:<counterpartyId>" from contextual verbs.
            if (type == TxnType.DEBT && extra.isNotEmpty() && extra.toLongOrNull() == null) {
                s.action = extra.substringBefore(':')
                extra.substringAfter(':', "").toLongOrNull()?.let { s.counterparty = it }
            }
            if (s.account == null && type in setOf(TxnType.WAGE_PAYMENT, TxnType.ADVANCE, TxnType.ADVANCE_REPAY, TxnType.DEBT, TxnType.INVEST_INCOME)) {
                s.account = ui.cashLike.firstOrNull()?.id
            }
            if (type == TxnType.INVEST_INCOME && txnId == null) s.action = ChartOfAccounts.DIVIDENDS
        }
    }

    fun acc(id: Long?) = id?.let { ui.byId[it] }
    fun unitOf(id: Long?) = acc(id)?.let { ui.ccy(it) } ?: book

    val employers = ui.counterparties.filter { it.kind == "EMPLOYER" }
    val people = ui.counterparties
    val ar = isArabic()

    Column(Modifier.fillMaxSize().imePadding()) {
        MfTopBar(if (txnId != null) stringResource(R.string.edit) + " · " + titleFor(type) else titleFor(type), onBack = { nav.popBackStack() })
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            when (type) {
                TxnType.EXPENSE -> {
                    AmountField(stringResource(R.string.amount), s.amount, { s.amount = it }, unitOf(s.account))
                    AccountPicker(stringResource(R.string.category), ui, ui.expenseCategories, s.category, { s.category = it })
                    AccountPicker(stringResource(R.string.paid_from), ui, ui.payAccounts, s.account, { s.account = it })
                    RateField(ui, unitOf(s.account), s)
                }
                TxnType.INCOME -> {
                    AmountField(stringResource(R.string.amount), s.amount, { s.amount = it }, unitOf(s.account))
                    AccountPicker(stringResource(R.string.category), ui, ui.incomeCategories, s.category, { s.category = it })
                    AccountPicker(stringResource(R.string.received_into), ui, ui.cashLike, s.account, { s.account = it })
                    RateField(ui, unitOf(s.account), s)
                    Text(stringResource(R.string.wage_income_hint), color = Mf.textTertiary, style = MaterialTheme.typography.bodySmall)
                }
                TxnType.TRANSFER -> {
                    AccountPicker(stringResource(R.string.from_account), ui, ui.moneyAccounts, s.account, { s.account = it })
                    val ccy = acc(s.account)?.currencyCode
                    AccountPicker(stringResource(R.string.to_account), ui, ui.moneyAccounts.filter { it.id != s.account && (ccy == null || it.currencyCode == ccy) }, s.account2, { s.account2 = it })
                    AmountField(stringResource(R.string.amount), s.amount, { s.amount = it }, unitOf(s.account))
                    AmountField(stringResource(R.string.fee_optional), s.fee, { s.fee = it }, unitOf(s.account), required = false)
                    RateField(ui, unitOf(s.account), s, optional = true)
                    Text(stringResource(R.string.transfer_note), color = Mf.textTertiary, style = MaterialTheme.typography.bodySmall)
                }
                TxnType.EXCHANGE -> {
                    AccountPicker(stringResource(R.string.from_account), ui, ui.cashLike, s.account, { s.account = it })
                    AmountField(stringResource(R.string.amount_given), s.amount, { s.amount = it }, unitOf(s.account))
                    val ccy = acc(s.account)?.currencyCode
                    AccountPicker(stringResource(R.string.to_account), ui, ui.cashLike.filter { it.currencyCode != ccy }, s.account2, { s.account2 = it })
                    AmountField(stringResource(R.string.amount_received), s.amount2, { s.amount2 = it }, unitOf(s.account2))
                    val u1 = unitOf(s.account)
                    val u2 = unitOf(s.account2)
                    if (s.account2 != null && u1.code != book.code && u2.code != book.code) RateField(ui, u2, s)
                    val g = parseOk(s.amount, u1)
                    val r = parseOk(s.amount2, u2)
                    if (g != null && r != null && g > 0 && r > 0 && s.account2 != null) {
                        val (foreign, fu, bookAmt) = if (u1.code == book.code) Triple(r, u2, g) else Triple(g, u1, r)
                        if (u1.code == book.code || u2.code == book.code) {
                            val implied = Ratio.of(bookAmt) / Ratio.of(foreign) * Ratio.pow10(fu.exponent - book.exponent)
                            Text(stringResource(R.string.implied_rate, fu.code, Fmt.number(Money.round(implied * Ratio.of(100)), 2), book.code), color = Mf.textSecondary)
                        }
                    }
                }
                TxnType.OPENING -> {
                    AccountPicker(stringResource(R.string.account), ui, ui.accounts.filter { !it.isPlaceholder && it.currencyCode != null && it.subtype !in setOf("INVESTMENT", "DIGITAL_ASSET") }, s.account, { s.account = it })
                    AmountField(stringResource(R.string.amount), s.amount, { s.amount = it }, unitOf(s.account))
                    RateField(ui, unitOf(s.account), s)
                    Text(stringResource(R.string.opening_note), color = Mf.textTertiary, style = MaterialTheme.typography.bodySmall)
                }
                TxnType.WORK -> {
                    CounterpartyPicker(stringResource(R.string.employer), employers, s.counterparty, { id ->
                        s.counterparty = id
                        ui.counterparties.firstOrNull { it.id == id }?.let { c -> c.defaultRateMinor?.let { s.hourly = Fmt.editable(it, ui.unit(c.defaultCurrency).exponent) } }
                    }) { newCp = "EMPLOYER" }
                    val cp = ui.counterparties.firstOrNull { it.id == s.counterparty }
                    val unit = ui.unit(cp?.defaultCurrency ?: book.code)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextInput(stringResource(R.string.hours), s.hours, { s.hours = it.filter(Char::isDigit) }, Modifier.weight(1f), KeyboardType.Number)
                        TextInput(stringResource(R.string.minutes), s.minutes, { s.minutes = it.filter(Char::isDigit) }, Modifier.weight(1f), KeyboardType.Number)
                    }
                    AmountField(stringResource(R.string.hourly_rate), s.hourly, { s.hourly = it }, unit)
                    val mins = (s.hours.toLongOrNull() ?: 0) * 60 + (s.minutes.toLongOrNull() ?: 0)
                    val rateMinor = parseOk(s.hourly, unit)
                    if (rateMinor != null && mins > 0) {
                        MfCard { KeyValue(stringResource(R.string.gross_wage), Fmt.money(Workflows(DummyCtx(book)).wageGross(mins, rateMinor), unit)) }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.planned_session), Modifier.weight(1f))
                        Switch(checked = s.planned, onCheckedChange = { s.planned = it }, enabled = txnId == null)
                    }
                    Text(stringResource(if (s.planned) R.string.planned_note else R.string.completed_note), color = Mf.textTertiary, style = MaterialTheme.typography.bodySmall)
                    if (!s.planned) RateField(ui, unit, s)
                }
                TxnType.WAGE_PAYMENT -> {
                    CounterpartyPicker(stringResource(R.string.employer), employers, s.counterparty, { s.counterparty = it }) { newCp = "EMPLOYER" }
                    AccountPicker(stringResource(R.string.received_into), ui, ui.cashLike, s.account, { s.account = it })
                    val unit = unitOf(s.account)
                    val rec = ui.accounts.firstOrNull { it.counterpartyId == s.counterparty && it.subtype == "RECEIVABLE_EMPLOYMENT" && it.currencyCode == unit.code }
                    val adv = ui.accounts.firstOrNull { it.counterpartyId == s.counterparty && it.subtype == "ADVANCE_LIABILITY" && it.currencyCode == unit.code }
                    val open = rec?.let { ui.balance(it.id).amountMinor } ?: 0
                    val advOut = adv?.let { -ui.balance(it.id).amountMinor } ?: 0
                    MfCard {
                        KeyValue(stringResource(R.string.earned_unpaid), Fmt.money(open, unit))
                        KeyValue(stringResource(R.string.advance_outstanding), Fmt.money(advOut, unit))
                    }
                    AmountField(stringResource(R.string.amount_received), s.amount, { s.amount = it }, unit)
                    AmountField(stringResource(R.string.advance_offset), s.amount2, { s.amount2 = it }, unit, required = false)
                    val total = (parseOk(s.amount, unit) ?: 0) + (parseOk(s.amount2, unit) ?: 0)
                    if (total > open) {
                        Text(stringResource(R.string.overpayment_question, Fmt.money(total - open, unit)), color = Mf.warning)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("ADVANCE" to R.string.excess_advance, "BONUS" to R.string.excess_bonus, "REFUNDABLE" to R.string.excess_refund).forEach { (k, l) ->
                                FilterChip(selected = s.excess == k, onClick = { s.excess = k }, label = { Text(stringResource(l)) })
                            }
                        }
                    }
                    RateField(ui, unit, s)
                }
                TxnType.ADVANCE, TxnType.ADVANCE_REPAY -> {
                    CounterpartyPicker(stringResource(R.string.advance_source), people, s.counterparty, { s.counterparty = it }) { newCp = "EMPLOYER" }
                    AccountPicker(stringResource(if (type == TxnType.ADVANCE) R.string.received_into else R.string.paid_from), ui, ui.cashLike, s.account, { s.account = it })
                    AmountField(stringResource(R.string.amount), s.amount, { s.amount = it }, unitOf(s.account))
                    if (type == TxnType.ADVANCE) {
                        Text(stringResource(R.string.settlement_method))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(selected = s.method == "OFFSET_WAGES", onClick = { s.method = "OFFSET_WAGES" }, label = { Text(stringResource(R.string.offset_wages)) })
                            FilterChip(selected = s.method == "REPAY_CASH", onClick = { s.method = "REPAY_CASH" }, label = { Text(stringResource(R.string.repay_cash)) })
                        }
                        DateField(stringResource(R.string.expected_settlement), s.dueDate.ifEmpty { "—" }) { s.dueDate = it }
                        Text(stringResource(R.string.advance_note), color = Mf.textTertiary, style = MaterialTheme.typography.bodySmall)
                    }
                    RateField(ui, unitOf(s.account), s)
                }
                TxnType.DEBT -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf("BORROW" to R.string.debt_borrow, "REPAY" to R.string.debt_repay, "LEND" to R.string.debt_lend, "COLLECT" to R.string.debt_collect).forEach { (k, l) ->
                            FilterChip(selected = s.action == k, onClick = { s.action = k }, label = { Text(stringResource(l)) }, enabled = txnId == null)
                        }
                    }
                    CounterpartyPicker(stringResource(R.string.person), people, s.counterparty, { s.counterparty = it }) { newCp = "PERSON" }
                    AccountPicker(stringResource(if (s.action == "BORROW" || s.action == "COLLECT") R.string.received_into else R.string.paid_from), ui, ui.cashLike, s.account, { s.account = it })
                    AmountField(stringResource(R.string.principal), s.amount, { s.amount = it }, unitOf(s.account))
                    if (s.action == "REPAY" || s.action == "COLLECT") AmountField(stringResource(R.string.interest_optional), s.amount2, { s.amount2 = it }, unitOf(s.account), required = false)
                    if (s.action == "BORROW" || s.action == "LEND") DateField(stringResource(R.string.due_date), s.dueDate.ifEmpty { "—" }) { s.dueDate = it }
                    RateField(ui, unitOf(s.account), s)
                }
                TxnType.INVEST -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(selected = s.action != "SELL", onClick = { s.action = "BUY" }, label = { Text(stringResource(R.string.buy)) })
                        FilterChip(selected = s.action == "SELL", onClick = { s.action = "SELL" }, label = { Text(stringResource(R.string.sell)) })
                    }
                    Picker(stringResource(R.string.holding), assets, assets.firstOrNull { it.id == s.asset }, { "${it.symbol} · ${it.name}" }, { s.asset = it.id })
                    val a = assets.firstOrNull { it.id == s.asset }
                    AccountPicker(stringResource(if (s.action == "SELL") R.string.received_into else R.string.paid_from), ui, ui.cashLike.filter { a == null || it.currencyCode == a.quoteCurrency }, s.account, { s.account = it })
                    TextInput(stringResource(R.string.quantity), s.quantity, { s.quantity = it }, keyboard = KeyboardType.Decimal)
                    AmountField(stringResource(if (s.action == "SELL") R.string.net_proceeds else R.string.total_cost), s.amount, { s.amount = it }, unitOf(s.account))
                    RateField(ui, unitOf(s.account), s)
                    if (assets.isEmpty()) TextButton(onClick = { nav.navigate("investments") }) { Text(stringResource(R.string.add_holding)) }
                }
                TxnType.INVEST_INCOME -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(selected = s.action == ChartOfAccounts.DIVIDENDS, onClick = { s.action = ChartOfAccounts.DIVIDENDS }, label = { Text(stringResource(R.string.dividend)) })
                        FilterChip(selected = s.action == ChartOfAccounts.INTEREST_INCOME, onClick = { s.action = ChartOfAccounts.INTEREST_INCOME }, label = { Text(stringResource(R.string.interest)) })
                    }
                    AccountPicker(stringResource(R.string.received_into), ui, ui.cashLike, s.account, { s.account = it })
                    AmountField(stringResource(R.string.amount), s.amount, { s.amount = it }, unitOf(s.account))
                    RateField(ui, unitOf(s.account), s)
                }
            }
            DateField(stringResource(R.string.date), s.date) { s.date = it }
            TextInput(stringResource(R.string.note_optional), s.note, { s.note = it })
            error?.let { Text(errorText(it), color = Mf.negative) }
            Button(
                enabled = !busy,
                onClick = {
                    error = null
                    val f = buildForm(type, s, ui, assets.firstOrNull { it.id == s.asset }?.quoteCurrency)
                    if (f == null) {
                        error = "REQUIRED"
                    } else if (type == TxnType.WORK && s.planned && txnId == null) {
                        val w = f as WorkForm
                        busy = true
                        vm.write({ nav.popBackStack() }, { error = it; busy = false }) {
                            planSession(w.counterpartyId, w.date, w.workedMinutes, w.rateMinor, w.currency, w.note)
                        }
                    } else {
                        busy = true
                        vm.save(f, txnId, { nav.popBackStack() }, { error = it; busy = false })
                    }
                },
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
            ) { Text(stringResource(R.string.save)) }
            Spacer(Modifier.height(40.dp))
        }
    }

    newCp?.let { kind ->
        NewCounterpartyDialog(kind, book, ui, onDismiss = { newCp = null }) { name, k, rateMinor, ccy ->
            vm.write({ newCp = null }) { createCounterparty(name, k, rateMinor, ccy) }
        }
    }
}

/** Minimal context for preview-only calculations (wage gross needs no ledger data). */
private class DummyCtx(override val book: CurrencyUnit) : com.mahdi.finance.ledger.LedgerContext {
    override fun account(id: Long) = throw IllegalStateException()
    override fun accountByCode(code: String) = throw IllegalStateException()
    override fun balance(accountId: Long) = com.mahdi.finance.ledger.Balance.ZERO
}

@Composable
private fun RateField(ui: LedgerUi, unit: CurrencyUnit, s: FormState, optional: Boolean = false) {
    if (unit.code == ui.book.code) return
    val latest = ui.rates[unit.code]
    LaunchedEffect(unit.code) { if (s.rate.isEmpty() && latest != null) s.rate = latest.rate }
    val bad = s.rate.isNotBlank() && Rate.parseOrNull(s.rate.trim()) == null
    TextInput(
        stringResource(R.string.rate_label, unit.code, ui.book.code), s.rate, { s.rate = it }, keyboard = KeyboardType.Decimal,
        supporting = when {
            bad -> stringResource(R.string.err_rate)
            latest != null -> stringResource(R.string.rate_latest, latest.rate, latest.rateDate)
            optional -> stringResource(R.string.rate_optional)
            else -> stringResource(R.string.rate_required)
        },
    )
}

@Composable
private fun CounterpartyPicker(label: String, items: List<CounterpartyEntity>, selected: Long?, onSelect: (Long) -> Unit, onNew: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Picker(label, items, items.firstOrNull { it.id == selected }, { it.name }, { onSelect(it.id) }, Modifier.weight(1f))
        TextButton(onClick = onNew) { Text(stringResource(R.string.new_short)) }
    }
}

@Composable
fun NewCounterpartyDialog(kind: String, book: CurrencyUnit, ui: LedgerUi, onDismiss: () -> Unit, onCreate: (String, String, Long?, String) -> Unit) {
    var name by remember { mutableStateOf("") }
    var k by remember { mutableStateOf(kind) }
    var ccy by remember { mutableStateOf(book.code) }
    var rate by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.new_counterparty)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                TextInput(stringResource(R.string.name), name, { name = it })
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = k == "EMPLOYER", onClick = { k = "EMPLOYER" }, label = { Text(stringResource(R.string.employer)) })
                    FilterChip(selected = k == "PERSON", onClick = { k = "PERSON" }, label = { Text(stringResource(R.string.person)) })
                }
                Picker(stringResource(R.string.currency), ui.currencies.filter { it.isActive }, ui.currencies.firstOrNull { it.code == ccy }, { it.code }, { ccy = it.code })
                if (k == "EMPLOYER") AmountField(stringResource(R.string.hourly_rate), rate, { rate = it }, ui.unit(ccy), required = false)
            }
        },
        confirmButton = {
            TextButton(enabled = name.isNotBlank(), onClick = { onCreate(name.trim(), k, parseOk(rate, ui.unit(ccy)), ccy) }) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

private fun load(s: FormState, f: TxnForm, ui: LedgerUi) {
    fun ed(minor: Long, accountId: Long?) = Fmt.editable(minor, (accountId?.let { ui.byId[it] }?.let { ui.ccy(it) } ?: ui.book).exponent)
    s.date = f.date
    s.note = f.note.orEmpty()
    when (f) {
        is ExpenseForm -> { s.amount = ed(f.amountMinor, f.payFromAccountId); s.account = f.payFromAccountId; s.category = f.expenseAccountId; s.rate = f.rate.orEmpty() }
        is IncomeForm -> { s.amount = ed(f.amountMinor, f.depositAccountId); s.account = f.depositAccountId; s.category = f.incomeAccountId; s.rate = f.rate.orEmpty() }
        is TransferForm -> { s.amount = ed(f.amountMinor, f.fromAccountId); s.fee = if (f.feeMinor > 0) ed(f.feeMinor, f.fromAccountId) else ""; s.account = f.fromAccountId; s.account2 = f.toAccountId; s.rate = f.rate.orEmpty() }
        is ExchangeForm -> { s.account = f.fromAccountId; s.account2 = f.toAccountId; s.amount = ed(f.givenMinor, f.fromAccountId); s.amount2 = ed(f.receivedMinor, f.toAccountId); s.rate = f.receivedRate.orEmpty() }
        is OpeningForm -> { s.account = f.accountId; s.amount = ed(f.amountMinor, f.accountId); s.rate = f.rate.orEmpty() }
        is WorkForm -> { s.counterparty = f.counterpartyId; s.hours = (f.workedMinutes / 60).toString(); s.minutes = (f.workedMinutes % 60).toString(); s.hourly = Fmt.editable(f.rateMinor, ui.unit(f.currency).exponent); s.rate = f.rate.orEmpty() }
        is WagePaymentForm -> { s.counterparty = f.counterpartyId; s.account = f.depositAccountId; s.amount = ed(f.receivedMinor, f.depositAccountId); s.amount2 = if (f.advanceOffsetMinor > 0) ed(f.advanceOffsetMinor, f.depositAccountId) else ""; s.excess = f.excess; s.rate = f.rate.orEmpty() }
        is AdvanceForm -> { s.counterparty = f.counterpartyId; s.account = f.depositAccountId; s.amount = ed(f.amountMinor, f.depositAccountId); s.method = f.settlementMethod; s.dueDate = f.expectedSettlementDate.orEmpty(); s.rate = f.rate.orEmpty() }
        is AdvanceRepayForm -> { s.counterparty = f.counterpartyId; s.account = f.payFromAccountId; s.amount = ed(f.amountMinor, f.payFromAccountId); s.rate = f.rate.orEmpty() }
        is DebtForm -> { s.action = f.action; s.counterparty = f.counterpartyId; s.account = f.cashAccountId; s.amount = ed(f.principalMinor, f.cashAccountId); s.amount2 = if (f.interestMinor > 0) ed(f.interestMinor, f.cashAccountId) else ""; s.dueDate = f.dueDate.orEmpty(); s.rate = f.rate.orEmpty() }
        is InvestIncomeForm -> { s.action = f.incomeCode; s.account = f.depositAccountId; s.amount = ed(f.amountMinor, f.depositAccountId); s.rate = f.rate.orEmpty() }
        is InvestForm -> { s.action = f.action; s.asset = f.assetId; s.account = f.cashAccountId; s.quantity = f.quantity; s.amount = ed(f.cashMinor, f.cashAccountId); s.rate = f.rate.orEmpty() }
        else -> Unit
    }
}

/** Builds the form from the UI state; null when a required field is missing or invalid. */
private fun buildForm(type: TxnType, s: FormState, ui: LedgerUi, assetCcy: String?): TxnForm? {
    fun unit(id: Long?): CurrencyUnit = id?.let { ui.byId[it] }?.let { ui.ccy(it) } ?: ui.book
    fun amt(text: String, id: Long?) = parseOk(text, unit(id))?.takeIf { it > 0 }
    fun opt(text: String, id: Long?) = if (text.isBlank()) 0L else parseOk(text, unit(id))?.takeIf { it >= 0 }
    val rate = s.rate.trim().takeIf { it.isNotEmpty() }?.let { Rate.parseOrNull(it)?.canonical ?: return null }
    val note = s.note.trim().takeIf { it.isNotEmpty() }
    return when (type) {
        TxnType.EXPENSE -> ExpenseForm(s.category ?: return null, s.account ?: return null, amt(s.amount, s.account) ?: return null, rate, s.date, note)
        TxnType.INCOME -> IncomeForm(s.category ?: return null, s.account ?: return null, amt(s.amount, s.account) ?: return null, rate, s.date, note)
        TxnType.TRANSFER -> TransferForm(s.account ?: return null, s.account2 ?: return null, amt(s.amount, s.account) ?: return null, opt(s.fee, s.account) ?: return null, rate, s.date, note)
        TxnType.EXCHANGE -> ExchangeForm(s.account ?: return null, amt(s.amount, s.account) ?: return null, s.account2 ?: return null, amt(s.amount2, s.account2) ?: return null, rate, s.date, note)
        TxnType.OPENING -> OpeningForm(s.account ?: return null, amt(s.amount, s.account) ?: return null, rate, s.date, note)
        TxnType.WORK -> {
            val cp = ui.counterparties.firstOrNull { it.id == s.counterparty } ?: return null
            val ccy = cp.defaultCurrency ?: ui.book.code
            val mins = (s.hours.toLongOrNull() ?: 0) * 60 + (s.minutes.toLongOrNull() ?: 0)
            if (mins <= 0) return null
            WorkForm(cp.id, mins, parseOk(s.hourly, ui.unit(ccy))?.takeIf { it > 0 } ?: return null, ccy, rate, date = s.date, note = note)
        }
        TxnType.WAGE_PAYMENT -> {
            val received = opt(s.amount, s.account) ?: return null
            val offset = opt(s.amount2, s.account) ?: return null
            if (received + offset <= 0) return null
            WagePaymentForm(s.counterparty ?: return null, s.account, received, offset, s.excess, rate, s.date, note)
        }
        TxnType.ADVANCE -> AdvanceForm(s.counterparty ?: return null, s.account ?: return null, amt(s.amount, s.account) ?: return null, s.method, s.dueDate.takeIf { it.length == 10 }, rate, s.date, note)
        TxnType.ADVANCE_REPAY -> AdvanceRepayForm(s.counterparty ?: return null, s.account ?: return null, amt(s.amount, s.account) ?: return null, rate, s.date, note)
        TxnType.DEBT -> DebtForm(
            s.action, s.counterparty ?: return null, s.account ?: return null, amt(s.amount, s.account) ?: return null,
            opt(s.amount2, s.account) ?: return null, unit(s.account).code, rate, s.dueDate.takeIf { it.length == 10 }, s.date, note,
        )
        TxnType.INVEST -> InvestForm(s.action.takeIf { it == "SELL" } ?: "BUY", s.asset ?: return null, s.account ?: return null, s.quantity.trim().ifEmpty { return null }, amt(s.amount, s.account) ?: return null, rate, s.date, note).also { if (assetCcy != null && unit(s.account).code != assetCcy) return null }
        TxnType.INVEST_INCOME -> InvestIncomeForm(s.action.takeIf { it == ChartOfAccounts.INTEREST_INCOME } ?: ChartOfAccounts.DIVIDENDS, s.account ?: return null, amt(s.amount, s.account) ?: return null, rate, s.date, note)
    }
}

@Suppress("unused")
private fun AccountEntity.label(ar: Boolean) = if (ar) nameAr else nameEn
