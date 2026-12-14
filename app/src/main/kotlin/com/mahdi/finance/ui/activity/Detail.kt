package com.mahdi.finance.ui.activity

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.mahdi.finance.R
import com.mahdi.finance.data.TxnType
import com.mahdi.finance.data.db.JournalEntryEntity
import com.mahdi.finance.data.db.JournalLineEntity
import com.mahdi.finance.data.db.TxnEntity
import com.mahdi.finance.ui.Fmt
import com.mahdi.finance.ui.components.errorText
import com.mahdi.finance.ui.design.Atmosphere
import com.mahdi.finance.ui.design.Dates
import com.mahdi.finance.ui.design.Hairline
import com.mahdi.finance.ui.design.Ic
import com.mahdi.finance.ui.design.IconBadge
import com.mahdi.finance.ui.design.MoneyText
import com.mahdi.finance.ui.design.QuietButton
import com.mahdi.finance.ui.design.RoundIconButton
import com.mahdi.finance.ui.design.Sheet
import com.mahdi.finance.ui.design.TextAction
import com.mahdi.finance.ui.design.TxnFace
import com.mahdi.finance.ui.design.describe
import com.mahdi.finance.ui.design.isAr
import com.mahdi.finance.ui.design.moneyPlain
import com.mahdi.finance.ui.main.MainViewModel
import com.mahdi.finance.ui.main.Routes
import com.mahdi.finance.ui.theme.Mf
import com.mahdi.finance.ui.theme.MfType

private class Journal(val entry: JournalEntryEntity, val lines: List<JournalLineEntity>)

/** Plain details of one transaction as a sheet over Activity. */
@Composable
fun TxnDetailSheet(vm: MainViewModel, nav: NavHostController, id: Long, onDismiss: () -> Unit) {
    Sheet(onDismiss, null, tag = "txn_detail") {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            TxnDetailBody(vm, nav, id, onDismiss)
        }
    }
}

/** The same details as a page (reached from account history). */
@Composable
fun TxnDetailScreen(vm: MainViewModel, nav: NavHostController, id: Long) {
    Atmosphere(warm = 0.4f) {
        Column(Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState())) {
            RoundIconButton(Ic.ChevronBack, stringResource(R.string.back), { nav.popBackStack() }, Modifier.padding(start = 4.dp, top = 4.dp).testTag("back"))
            TxnDetailBody(vm, nav, id) { nav.popBackStack() }
        }
    }
}

/**
 * What happened, in words: the amount, what it was, from which account, when, and the note.
 * Edit opens the same form used to record it; delete asks once, then offers undo. The ledger
 * entries are shown only when the person has turned on precise accounting terms.
 */
@Composable
private fun ColumnScope.TxnDetailBody(vm: MainViewModel, nav: NavHostController, id: Long, onDone: () -> Unit) {
    val ui by vm.ui.collectAsState()
    val hide by vm.prefs.hideBalances.collectAsState()
    val precise by vm.prefs.preciseTerms.collectAsState()
    var txn by remember { mutableStateOf<TxnEntity?>(null) }
    var journal by remember { mutableStateOf<List<Journal>>(emptyList()) }
    var reload by remember { mutableIntStateOf(0) }
    var confirm by remember { mutableStateOf(false) }
    var showJournal by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(id, reload) {
        vm.read { db ->
            txn = db.txns().byId(id)
            journal = db.ledger().entriesOfTxn(id).map { Journal(it, db.ledger().lines(it.id)) }
        }
    }
    val t = txn ?: return
    val f = describe(t, ui)
    val type = runCatching { TxnType.valueOf(t.userType) }.getOrNull()
    val deleted = t.deletedAt != null
    val locked = type == TxnType.INVEST
    val message = stringResource(R.string.deleted_msg)
    val undoLabel = stringResource(R.string.undo)

    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(f.icon, size = 48.dp, tint = if (f.tone == TxnFace.Tone.EARN) Mf.positive else Mf.textSecondary)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(f.title, style = MfType.heading, color = Mf.textPrimary)
                if (f.subtitle.isNotEmpty()) Text(f.subtitle, style = MfType.caption, color = Mf.textTertiary)
            }
        }
        Spacer(Modifier.height(14.dp))
        MoneyText(
            f.amountMinor, f.unit, MfType.figureLarge, masked = hide, signed = f.tone != TxnFace.Tone.MOVE,
            color = if (f.tone == TxnFace.Tone.EARN) Mf.positive else Mf.textPrimary, modifier = Modifier.testTag("detail_amount"),
        )
        if (t.currencyCode != ui.book.code) {
            Text(stringResource(R.string.in_book, moneyPlain(t.bookAmountMinor, ui.book, hide)), style = MfType.caption, color = Mf.textTertiary)
        }
        Spacer(Modifier.height(14.dp))
        Fact(stringResource(R.string.f_date), Dates.parse(t.txnDate)?.let { Dates.full(it) + yearOf(it) } ?: Fmt.digits(t.txnDate))
        ui.byId[t.accountId]?.let { Fact(stringResource(R.string.f_account), ui.name(it, isAr())) }
        if (type == TxnType.TRANSFER || type == TxnType.EXCHANGE) ui.byId[t.counterAccountId]?.let { Fact(stringResource(R.string.f_to_account), ui.name(it, isAr())) }
        t.note?.takeIf { it.isNotBlank() }?.let { Fact(stringResource(R.string.qa_note), it) }
        if (deleted) Text(stringResource(R.string.deleted_plain), style = MfType.caption, color = Mf.warning, modifier = Modifier.padding(top = 8.dp))
        error?.let { Text(errorText(it), style = MfType.caption, color = Mf.negative, modifier = Modifier.padding(top = 8.dp)) }
    }
    Spacer(Modifier.height(16.dp))

    when {
        deleted -> Row(Modifier.padding(horizontal = 20.dp)) {
            QuietButton(stringResource(R.string.undo_delete), { vm.write({ reload++ }, { error = it }) { undoDelete(id) } }, Modifier.weight(1f), icon = Ic.Undo)
        }
        locked -> Text(stringResource(R.string.invest_locked), style = MfType.caption, color = Mf.textTertiary, modifier = Modifier.padding(horizontal = 20.dp))
        confirm -> Column(Modifier.padding(horizontal = 20.dp).testTag("delete_confirm")) {
            Text(stringResource(R.string.delete_ask), style = MfType.body, color = Mf.textPrimary)
            Spacer(Modifier.height(10.dp))
            Row {
                QuietButton(stringResource(R.string.cancel), { confirm = false }, Modifier.weight(1f))
                Spacer(Modifier.width(10.dp))
                QuietButton(
                    stringResource(R.string.delete), {
                        vm.deleteWithUndo(id, message, undoLabel, onDone = onDone, onError = { error = it; confirm = false })
                    },
                    Modifier.weight(1f).testTag("delete_yes"), icon = Ic.Trash, color = Mf.negative,
                )
            }
        }
        else -> Row(Modifier.padding(horizontal = 20.dp)) {
            QuietButton(stringResource(R.string.edit), {
                onDone()
                type?.let { nav.navigate(Routes.form(it, t.id)) }
            }, Modifier.weight(1f).testTag("detail_edit"), icon = Ic.Edit)
            Spacer(Modifier.width(10.dp))
            QuietButton(stringResource(R.string.delete), { confirm = true }, Modifier.weight(1f).testTag("detail_delete"), icon = Ic.Trash, color = Mf.negative)
        }
    }

    if (precise && journal.isNotEmpty()) {
        Spacer(Modifier.height(12.dp))
        TextAction(stringResource(if (showJournal) R.string.hide_journal else R.string.show_journal), { showJournal = !showJournal }, Modifier.padding(horizontal = 12.dp).testTag("toggle_journal"))
        if (showJournal) {
            journal.forEach { j ->
                Hairline()
                Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) {
                    Text(
                        Fmt.digits("#${j.entry.entryNo}  ${j.entry.entryDate}") + if (j.entry.reversalOfId != null) "  " + stringResource(R.string.reversal) else "",
                        style = MfType.micro, color = Mf.textTertiary,
                    )
                    j.lines.forEach { l ->
                        Row(Modifier.fillMaxWidth().heightIn(min = 28.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                stringResource(if (l.side == "D") R.string.side_debit else R.string.side_credit) + "  " + ui.name(ui.byId[l.accountId], isAr()),
                                style = MfType.caption, color = Mf.textSecondary, modifier = Modifier.weight(1f),
                            )
                            MoneyText(l.amountMinor, ui.unit(l.currencyCode), MfType.caption, masked = hide, color = Mf.textSecondary)
                        }
                    }
                }
            }
        }
    }
    Spacer(Modifier.height(12.dp))
}

private fun yearOf(d: java.time.LocalDate): String = if (d.year == java.time.LocalDate.now().year) "" else " " + Fmt.digits(d.year.toString())

@Composable
private fun Fact(label: String, value: String) {
    Row(Modifier.fillMaxWidth().heightIn(min = 40.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MfType.caption, color = Mf.textTertiary, modifier = Modifier.width(96.dp))
        Text(value, style = MfType.body, color = Mf.textPrimary, modifier = Modifier.weight(1f))
    }
}
