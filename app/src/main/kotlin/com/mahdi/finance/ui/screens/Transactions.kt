package com.mahdi.finance.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.mahdi.finance.R
import com.mahdi.finance.data.TxnType
import com.mahdi.finance.data.db.JournalEntryEntity
import com.mahdi.finance.data.db.JournalLineEntity
import com.mahdi.finance.data.db.TxnEntity
import com.mahdi.finance.data.db.TxnVersionEntity
import com.mahdi.finance.ui.Fmt
import com.mahdi.finance.ui.components.Amount
import com.mahdi.finance.ui.components.ConfirmDialog
import com.mahdi.finance.ui.components.EmptyState
import com.mahdi.finance.ui.components.KeyValue
import com.mahdi.finance.ui.components.MfCard
import com.mahdi.finance.ui.components.MfTopBar
import com.mahdi.finance.ui.components.SectionTitle
import com.mahdi.finance.ui.components.TextInput
import com.mahdi.finance.ui.components.errorText
import com.mahdi.finance.ui.components.isArabic
import com.mahdi.finance.ui.main.MainViewModel
import com.mahdi.finance.ui.main.Routes
import com.mahdi.finance.ui.theme.Mf

@Composable
fun TransactionsScreen(vm: MainViewModel, nav: NavHostController) {
    val ui by vm.ui.collectAsState()
    val hide by vm.prefs.hideBalances.collectAsState()
    var q by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("") }
    val list by remember(q, type) { vm.live { it.txns().list(q.trim(), type, 500) } }.collectAsState(emptyList())
    Column(Modifier.fillMaxSize()) {
        MfTopBar(stringResource(R.string.transactions), { nav.popBackStack() })
        Column(Modifier.padding(horizontal = 16.dp)) {
            TextInput(stringResource(R.string.search), q, { q = it })
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(selected = type == "", onClick = { type = "" }, label = { Text(stringResource(R.string.all)) })
                listOf(TxnType.EXPENSE, TxnType.INCOME, TxnType.TRANSFER, TxnType.EXCHANGE, TxnType.WORK, TxnType.WAGE_PAYMENT, TxnType.ADVANCE, TxnType.DEBT, TxnType.INVEST)
                    .forEach { t -> FilterChip(selected = type == t.name, onClick = { type = t.name }, label = { Text(typeLabel(t.name)) }) }
            }
        }
        LazyColumn(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (list.isEmpty()) item { EmptyState(stringResource(R.string.no_transactions)) }
            items(list, key = { it.id }) { t -> TxnRow(t, ui, hide) { nav.navigate(Routes.txn(t.id)) } }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

private data class EntryView(val entry: JournalEntryEntity, val lines: List<JournalLineEntity>)

@Composable
fun TransactionDetailScreen(vm: MainViewModel, nav: NavHostController, id: Long) {
    val ui by vm.ui.collectAsState()
    val hide by vm.prefs.hideBalances.collectAsState()
    var reload by remember { mutableIntStateOf(0) }
    var txn by remember { mutableStateOf<TxnEntity?>(null) }
    var entries by remember { mutableStateOf<List<EntryView>>(emptyList()) }
    var versions by remember { mutableStateOf<List<TxnVersionEntity>>(emptyList()) }
    var confirmDelete by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val ar = isArabic()

    LaunchedEffect(id, reload) {
        vm.read { db ->
            txn = db.txns().byId(id)
            entries = db.ledger().entriesOfTxn(id).map { EntryView(it, db.ledger().lines(it.id)) }
            versions = db.txns().versions(id)
        }
    }
    val t = txn
    Column(Modifier.fillMaxSize()) {
        MfTopBar(t?.let { typeLabel(it.userType) } ?: "", { nav.popBackStack() })
        if (t == null) return@Column
        LazyColumn(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                MfCard {
                    Amount(if (t.direction == 0) t.amountMinor else t.direction * t.amountMinor, ui.unit(t.currencyCode), hide, signed = t.direction != 0, big = true)
                    if (t.currencyCode != ui.book.code) KeyValue(stringResource(R.string.book_value), Fmt.money(t.bookAmountMinor, ui.book, hide))
                    KeyValue(stringResource(R.string.date), Fmt.digits(t.txnDate))
                    ui.byId[t.accountId]?.let { KeyValue(stringResource(R.string.account), ui.name(it, ar)) }
                    ui.byId[t.counterAccountId]?.let { KeyValue(stringResource(R.string.counter_account), ui.name(it, ar)) }
                    t.note?.takeIf { it.isNotBlank() }?.let { KeyValue(stringResource(R.string.note_optional), it) }
                    KeyValue(stringResource(R.string.version), Fmt.digits(t.currentVersion.toString()))
                    if (t.deletedAt != null) Text(stringResource(R.string.deleted_state), color = Mf.warning)
                }
            }
            item {
                error?.let { Text(errorText(it), color = Mf.negative) }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (t.deletedAt == null) {
                        Button(onClick = { nav.navigate(Routes.form(TxnType.valueOf(t.userType), t.id)) }, Modifier.weight(1f)) { Text(stringResource(R.string.edit)) }
                        OutlinedButton(onClick = { confirmDelete = true }, Modifier.weight(1f)) { Text(stringResource(R.string.delete)) }
                    } else {
                        Button(onClick = { vm.write({ reload++ }, { error = it }) { undoDelete(id) } }, Modifier.weight(1f)) { Text(stringResource(R.string.undo_delete)) }
                    }
                }
                Text(stringResource(R.string.correction_note), color = Mf.textTertiary, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp))
            }
            item { SectionTitle(stringResource(R.string.journal_entries)) }
            items(entries, key = { it.entry.id }) { ev ->
                MfCard {
                    val e = ev.entry
                    Text(
                        "#" + Fmt.digits(e.entryNo.toString()) + " · " + Fmt.digits(e.entryDate) + " · " + e.status +
                            if (e.reversalOfId != null) " · " + stringResource(R.string.reversal) else "",
                        color = if (e.reversalOfId != null) Mf.textTertiary else Mf.textSecondary,
                        style = MaterialTheme.typography.labelMedium,
                    )
                    ev.lines.forEach { l ->
                        val a = ui.byId[l.accountId]
                        val amt = Fmt.money(l.amountMinor, ui.unit(l.currencyCode), hide)
                        val bookPart = if (l.currencyCode != ui.book.code) " = " + Fmt.money(l.bookAmountMinor, ui.book, hide) else ""
                        KeyValue((if (l.side == "D") "Dr " else "   Cr ") + ui.name(a, ar), amt + bookPart)
                    }
                }
            }
            if (versions.size > 1) {
                item { SectionTitle(stringResource(R.string.history)) }
                items(versions, key = { it.id }) { v ->
                    Text(Fmt.digits("v${v.version} · ") + v.reason + " · " + Fmt.digits(java.time.Instant.ofEpochMilli(v.changedAt).toString().take(16).replace('T', ' ')), color = Mf.textSecondary)
                    HorizontalDivider(color = Mf.outline)
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
    if (confirmDelete) {
        ConfirmDialog(
            stringResource(R.string.delete), stringResource(R.string.delete_confirm), stringResource(R.string.delete),
            onConfirm = { vm.write({ reload++ }, { error = it }) { delete(id) } },
            onDismiss = { confirmDelete = false },
        )
    }
}
