package com.mahdi.finance.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import com.mahdi.finance.data.TxnType
import com.mahdi.finance.data.db.CounterpartyEntity
import com.mahdi.finance.data.db.WorkSessionEntity
import com.mahdi.finance.ledger.AdvanceBridge
import com.mahdi.finance.ledger.PositionCalculator
import com.mahdi.finance.ui.Fmt
import com.mahdi.finance.ui.components.AmountField
import com.mahdi.finance.ui.components.DateField
import com.mahdi.finance.ui.components.EmptyState
import com.mahdi.finance.ui.components.KeyValue
import com.mahdi.finance.ui.components.MfCard
import com.mahdi.finance.ui.components.MfTopBar
import com.mahdi.finance.ui.components.SectionTitle
import com.mahdi.finance.ui.components.TextInput
import com.mahdi.finance.ui.components.errorText
import com.mahdi.finance.ui.main.LedgerUi
import com.mahdi.finance.ui.main.MainViewModel
import com.mahdi.finance.ui.main.Routes
import com.mahdi.finance.ui.theme.Mf
import java.time.LocalDate

/** Bridge per currency for one employer: advance liability (2120-X) vs earned unpaid (1210-X). */
private data class EmployerBridge(val currency: String, val bridge: AdvanceBridge)

private fun bridgesOf(ui: LedgerUi, cpId: Long): List<EmployerBridge> {
    val own = ui.accounts.filter { it.counterpartyId == cpId }
    val currencies = own.mapNotNull { it.currencyCode }.toSortedSet()
    return currencies.map { c ->
        val adv = own.firstOrNull { it.subtype == "ADVANCE_LIABILITY" && it.currencyCode == c }
        val rec = own.firstOrNull { it.subtype == "RECEIVABLE_EMPLOYMENT" && it.currencyCode == c }
        EmployerBridge(c, PositionCalculator.advanceBridge(adv?.let { ui.balance(it.id) } ?: com.mahdi.finance.ledger.Balance.ZERO, rec?.let { ui.balance(it.id) } ?: com.mahdi.finance.ledger.Balance.ZERO))
    }
}

private fun hm(minutes: Long): String = Fmt.digits("%d:%02d".format(minutes / 60, minutes % 60))

@Composable
private fun BridgeCard(ui: LedgerUi, b: EmployerBridge, hide: Boolean) {
    val unit = ui.unit(b.currency)
    KeyValue(stringResource(R.string.earned_unpaid), Fmt.money(b.bridge.earnedUnpaid, unit, hide))
    KeyValue(stringResource(R.string.advance_outstanding), Fmt.money(b.bridge.advanceOutstanding, unit, hide))
    if (b.bridge.status != AdvanceBridge.Status.NONE) {
        KeyValue(stringResource(R.string.bridge_uncovered_amount), Fmt.money(b.bridge.uncovered, unit, hide), if (b.bridge.uncovered > 0) Mf.warning else Mf.positive)
        Text(bridgeStatus(b.bridge), color = if (b.bridge.status == AdvanceBridge.Status.COVERED) Mf.positive else Mf.warning, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
fun EmployersScreen(vm: MainViewModel, nav: NavHostController) {
    val ui by vm.ui.collectAsState()
    val hide by vm.prefs.hideBalances.collectAsState()
    var add by remember { mutableStateOf(false) }
    val employers = ui.counterparties.filter { it.kind == "EMPLOYER" && !it.archived }
    Column(Modifier.fillMaxSize()) {
        MfTopBar(stringResource(R.string.employers), { nav.popBackStack() }) {
            IconButton(onClick = { add = true }) { Icon(Icons.Filled.Add, stringResource(R.string.new_counterparty)) }
        }
        LazyColumn(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (employers.isEmpty()) item { EmptyState(stringResource(R.string.no_employers)) }
            items(employers, key = { it.id }) { cp ->
                MfCard(onClick = { nav.navigate(Routes.employer(cp.id)) }) {
                    Text(cp.name, style = MaterialTheme.typography.titleMedium)
                    cp.defaultRateMinor?.let { KeyValue(stringResource(R.string.hourly_rate), Fmt.money(it, ui.unit(cp.defaultCurrency), hide)) }
                    bridgesOf(ui, cp.id).forEach { BridgeCard(ui, it, hide) }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
    if (add) {
        NewCounterpartyDialog("EMPLOYER", ui.book, ui, onDismiss = { add = false }) { name, k, rate, ccy ->
            vm.write({ add = false }) { createCounterparty(name, k, rate, ccy) }
        }
    }
}

@Composable
fun EmployerDetailScreen(vm: MainViewModel, nav: NavHostController, id: Long) {
    val ui by vm.ui.collectAsState()
    val hide by vm.prefs.hideBalances.collectAsState()
    val sessions by vm.sessions.collectAsState()
    val cp: CounterpartyEntity = ui.counterparties.firstOrNull { it.id == id } ?: return
    var editRate by remember { mutableStateOf(false) }
    var plan by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val mine = sessions.filter { it.counterpartyId == id && it.status != "CANCELLED" }.sortedByDescending { it.workDate }
    val unit = ui.unit(cp.defaultCurrency)

    Column(Modifier.fillMaxSize()) {
        MfTopBar(cp.name, { nav.popBackStack() })
        LazyColumn(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                MfCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            KeyValue(stringResource(R.string.hourly_rate), cp.defaultRateMinor?.let { Fmt.money(it, unit, hide) } ?: "—")
                        }
                        TextButton(onClick = { editRate = true }) { Text(stringResource(R.string.edit)) }
                    }
                    Text(stringResource(R.string.rate_history_note), color = Mf.textTertiary, style = MaterialTheme.typography.bodySmall)
                    bridgesOf(ui, id).forEach { BridgeCard(ui, it, hide) }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = { nav.navigate(Routes.form(TxnType.WORK, extra = id.toString())) }, Modifier.weight(1f)) { Text(stringResource(R.string.qa_work)) }
                    OutlinedButton(onClick = { nav.navigate(Routes.form(TxnType.WAGE_PAYMENT, extra = id.toString())) }, Modifier.weight(1f)) { Text(stringResource(R.string.qa_wage_payment)) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = { nav.navigate(Routes.form(TxnType.ADVANCE, extra = id.toString())) }, Modifier.weight(1f)) { Text(stringResource(R.string.qa_advance)) }
                    OutlinedButton(onClick = { plan = true }, Modifier.weight(1f)) { Text(stringResource(R.string.planned_session)) }
                }
                error?.let { Text(errorText(it), color = Mf.negative) }
            }
            item { SectionTitle(stringResource(R.string.work_sessions)) }
            if (mine.isEmpty()) item { EmptyState(stringResource(R.string.no_sessions)) }
            items(mine, key = { it.id }) { s -> SessionRow(vm, ui, s, hide) { error = it } }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
    if (editRate) {
        var text by remember { mutableStateOf(cp.defaultRateMinor?.let { Fmt.editable(it, unit.exponent) } ?: "") }
        AlertDialog(
            onDismissRequest = { editRate = false },
            title = { Text(stringResource(R.string.hourly_rate)) },
            text = {
                Column {
                    AmountField(stringResource(R.string.hourly_rate), text, { text = it }, unit)
                    Text(stringResource(R.string.rate_history_note), color = Mf.textTertiary, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val v = (Fmt.parse(text, unit) as? Fmt.Parsed.Ok)?.minor
                    if (v != null && v > 0) vm.write({ editRate = false }, { error = it }) { updateCounterpartyRate(id, v) }
                }) { Text(stringResource(R.string.save)) }
            },
            dismissButton = { TextButton(onClick = { editRate = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
    if (plan) {
        var date by remember { mutableStateOf(LocalDate.now().plusDays(1).toString()) }
        var hours by remember { mutableStateOf("") }
        var mins by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { plan = false },
            title = { Text(stringResource(R.string.planned_session)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    DateField(stringResource(R.string.date), date) { date = it }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TextInput(stringResource(R.string.hours), hours, { hours = it.filter(Char::isDigit).take(3) }, Modifier.weight(1f), KeyboardType.Number)
                        TextInput(stringResource(R.string.minutes), mins, { mins = it.filter(Char::isDigit).take(2) }, Modifier.weight(1f), KeyboardType.Number)
                    }
                    Text(stringResource(R.string.planned_note), color = Mf.textTertiary, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val total = (hours.toLongOrNull() ?: 0) * 60 + (mins.toLongOrNull() ?: 0)
                    val rate = cp.defaultRateMinor
                    when {
                        total <= 0 -> error = "REQUIRED"
                        rate == null -> error = "REQUIRED"
                        else -> vm.write({ plan = false }, { error = it }) { planSession(id, date, total, rate, cp.defaultCurrency ?: ui.book.code, null) }
                    }
                }) { Text(stringResource(R.string.save)) }
            },
            dismissButton = { TextButton(onClick = { plan = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

@Composable
private fun SessionRow(vm: MainViewModel, ui: LedgerUi, s: WorkSessionEntity, hide: Boolean, onError: (String) -> Unit) {
    val unit = ui.unit(s.currencyCode)
    MfCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(Fmt.digits(s.workDate) + " · " + hm(s.workedMinutes))
                Text(
                    stringResource(R.string.at_rate, Fmt.money(s.rateAmountMinor, unit, hide)) + " · " +
                        stringResource(if (s.status == "PLANNED") R.string.status_planned else R.string.status_completed),
                    color = if (s.status == "PLANNED") Mf.warning else Mf.textSecondary, style = MaterialTheme.typography.bodySmall,
                )
            }
            Text(Fmt.money(s.grossMinor, unit, hide), color = if (s.status == "PLANNED") Mf.textTertiary else Mf.textPrimary)
        }
        if (s.status == "PLANNED") {
            Row {
                TextButton(onClick = {
                    val rate = if (s.currencyCode == ui.book.code) null else ui.rates[s.currencyCode]?.rate
                    vm.write(onError = onError) { completePlanned(s.id, rate) }
                }) { Text(stringResource(R.string.mark_completed)) }
                TextButton(onClick = { vm.write(onError = onError) { cancelPlanned(s.id) } }) { Text(stringResource(R.string.cancel_session)) }
            }
        }
    }
}

@Composable
fun AdvanceBridgeScreen(vm: MainViewModel, nav: NavHostController) {
    val ui by vm.ui.collectAsState()
    val hide by vm.prefs.hideBalances.collectAsState()
    val employers = ui.counterparties.filter { cp -> cp.kind == "EMPLOYER" && bridgesOf(ui, cp.id).any { it.bridge.status != AdvanceBridge.Status.NONE || it.bridge.earnedUnpaid > 0 } }
    Column(Modifier.fillMaxSize()) {
        MfTopBar(stringResource(R.string.advance_bridge), { nav.popBackStack() })
        LazyColumn(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item { Text(stringResource(R.string.advance_note), color = Mf.textSecondary, style = MaterialTheme.typography.bodySmall) }
            if (employers.isEmpty()) item { EmptyState(stringResource(R.string.no_advances)) }
            items(employers, key = { it.id }) { cp ->
                MfCard(onClick = { nav.navigate(Routes.employer(cp.id)) }) {
                    Text(cp.name, style = MaterialTheme.typography.titleMedium)
                    bridgesOf(ui, cp.id).forEach { BridgeCard(ui, it, hide) }
                    ui.advances.filter { it.counterpartyId == cp.id }.sortedByDescending { it.receivedDate }.take(5).forEach { a ->
                        KeyValue(
                            Fmt.digits(a.receivedDate) + " · " + stringResource(if (a.settlementMethod == "REPAY_CASH") R.string.repay_cash else R.string.offset_wages),
                            Fmt.money(a.amountMinor, ui.unit(a.currencyCode), hide),
                        )
                        a.expectedSettlementDate?.let { Text(stringResource(R.string.expected_settlement) + ": " + Fmt.digits(it), color = Mf.textTertiary, style = MaterialTheme.typography.bodySmall) }
                    }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = { nav.navigate(Routes.form(TxnType.ADVANCE)) }, Modifier.weight(1f)) { Text(stringResource(R.string.qa_advance)) }
                    OutlinedButton(onClick = { nav.navigate(Routes.form(TxnType.ADVANCE_REPAY)) }, Modifier.weight(1f)) { Text(stringResource(R.string.qa_advance_repay)) }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
fun DebtsScreen(vm: MainViewModel, nav: NavHostController) {
    val ui by vm.ui.collectAsState()
    val hide by vm.prefs.hideBalances.collectAsState()
    val debts by vm.debts.collectAsState()
    val today = LocalDate.now().toString()
    Column(Modifier.fillMaxSize()) {
        MfTopBar(stringResource(R.string.debts), { nav.popBackStack() })
        LazyColumn(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = { nav.navigate(Routes.form(TxnType.DEBT, extra = "BORROW")) }, Modifier.weight(1f)) { Text(stringResource(R.string.debt_borrow)) }
                    OutlinedButton(onClick = { nav.navigate(Routes.form(TxnType.DEBT, extra = "LEND")) }, Modifier.weight(1f)) { Text(stringResource(R.string.debt_lend)) }
                }
            }
            listOf("BORROWED" to R.string.i_owe, "LENT" to R.string.owed_to_me).forEach { (dir, title) ->
                val list = debts.filter { it.direction == dir }
                if (list.isNotEmpty()) {
                    item { SectionTitle(stringResource(title)) }
                    items(list, key = { it.id }) { d ->
                        val unit = ui.unit(d.currencyCode)
                        val bal = ui.balance(d.accountId).amountMinor
                        // Outstanding is read from the sub-ledger account, so repayments are never double counted.
                        val outstanding = if (dir == "BORROWED") -bal else bal
                        val overdue = d.dueDate != null && d.dueDate < today && outstanding > 0
                        MfCard {
                            Text(ui.counterparties.firstOrNull { it.id == d.counterpartyId }?.name.orEmpty(), style = MaterialTheme.typography.titleMedium)
                            KeyValue(stringResource(R.string.principal), Fmt.money(d.principalMinor, unit, hide))
                            KeyValue(stringResource(R.string.outstanding), Fmt.money(outstanding, unit, hide), if (outstanding > 0) Mf.warning else Mf.positive)
                            d.dueDate?.let { KeyValue(stringResource(R.string.due_date), Fmt.digits(it), if (overdue) Mf.negative else Mf.textPrimary) }
                            if (outstanding > 0) {
                                TextButton(onClick = { nav.navigate(Routes.form(TxnType.DEBT, extra = if (dir == "BORROWED") "REPAY" else "COLLECT")) }) {
                                    Text(stringResource(if (dir == "BORROWED") R.string.debt_repay else R.string.debt_collect))
                                }
                            }
                        }
                    }
                }
            }
            if (debts.isEmpty()) item { EmptyState(stringResource(R.string.no_debts)) }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}
