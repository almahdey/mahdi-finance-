package com.mahdi.finance.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.mahdi.finance.R
import com.mahdi.finance.data.TxnType
import com.mahdi.finance.data.db.TxnEntity
import com.mahdi.finance.ledger.AdvanceBridge
import com.mahdi.finance.ledger.PositionCalculator
import com.mahdi.finance.ui.Fmt
import com.mahdi.finance.ui.components.Amount
import com.mahdi.finance.ui.components.EmptyState
import com.mahdi.finance.ui.components.KeyValue
import com.mahdi.finance.ui.components.Label
import com.mahdi.finance.ui.components.MfCard
import com.mahdi.finance.ui.components.SectionTitle
import com.mahdi.finance.ui.components.isArabic
import com.mahdi.finance.ui.main.LedgerUi
import com.mahdi.finance.ui.main.MainViewModel
import com.mahdi.finance.ui.main.Routes
import com.mahdi.finance.ui.theme.Mf
import java.time.LocalDate
import java.time.YearMonth

@Composable
fun HomeScreen(vm: MainViewModel, nav: NavHostController) {
    val ui by vm.ui.collectAsState()
    val hide by vm.prefs.hideBalances.collectAsState()
    val month = remember { YearMonth.now() }
    val pnl by remember { vm.live { it.ledger().pnl(month.atDay(1).toString(), month.atEndOfMonth().toString()) } }.collectAsState(emptyList())
    val recent by remember { vm.live { it.txns().list("", "", 6) } }.collectAsState(emptyList())
    val book = ui.book
    val income = pnl.filter { ui.byId[it.accountId]?.type == "INCOME" }.sumOf { -it.book }
    val expense = pnl.filter { ui.byId[it.accountId]?.type == "EXPENSE" }.sumOf { it.book }
    val ar = isArabic()

    LazyColumn(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("MAHDI FINANCE", color = Mf.gold, fontWeight = FontWeight.SemiBold, letterSpacing = 2.sp)
                    Text(stringResource(R.string.tagline), color = Mf.textTertiary, style = MaterialTheme.typography.labelSmall)
                }
                IconButton(onClick = { vm.prefs.setHide(!hide) }) {
                    Icon(if (hide) Icons.Filled.VisibilityOff else Icons.Filled.Visibility, stringResource(if (hide) R.string.show_balances else R.string.hide_balances), tint = Mf.textSecondary)
                }
            }
        }
        item {
            val nw = ui.netWorth
            MfCard(onClick = { nav.navigate("accounts") }) {
                Label(stringResource(R.string.net_worth))
                Spacer(Modifier.height(4.dp))
                Amount(nw.marketMinor, book, hide, big = true)
                Box(Modifier.padding(top = 6.dp).width(48.dp).height(2.dp).background(Mf.gold))
                Spacer(Modifier.height(8.dp))
                KeyValue(stringResource(R.string.total_assets), Fmt.money(nw.totalAssetsMinor, book, hide))
                KeyValue(stringResource(R.string.total_liabilities), Fmt.money(nw.totalLiabilitiesMinor, book, hide))
                if (nw.unrealizedFxMinor != 0L) KeyValue(stringResource(R.string.unrealized_fx), Fmt.money(nw.unrealizedFxMinor, book, hide, signed = true))
                if (!nw.complete) WarningLine(stringResource(R.string.missing_rates, nw.missingRates.joinToString()))
            }
        }
        item {
            val ac = ui.availableCash
            MfCard {
                Label(stringResource(R.string.available_cash))
                Spacer(Modifier.height(4.dp))
                Amount(ac.availableMinor, book, hide, color = if (ac.availableMinor < 0) Mf.negative else Mf.textPrimary, modifier = Modifier, big = false)
                Spacer(Modifier.height(6.dp))
                KeyValue(stringResource(R.string.liquid_balances), Fmt.money(ac.liquidMinor, book, hide))
                if (ac.allocationsMinor != 0L) KeyValue(stringResource(R.string.allocated), "−" + Fmt.money(ac.allocationsMinor, book, hide))
                if (ac.commitmentsMinor != 0L) KeyValue(stringResource(R.string.commitments), "−" + Fmt.money(ac.commitmentsMinor, book, hide))
                Text(stringResource(R.string.available_cash_note), color = Mf.textTertiary, style = MaterialTheme.typography.bodySmall)
                if (ac.availableMinor < 0) WarningLine(stringResource(R.string.available_negative))
            }
        }
        item {
            MfCard(onClick = { nav.navigate(Routes.ANALYSIS) }) {
                Label(stringResource(R.string.this_month))
                Spacer(Modifier.height(6.dp))
                Row {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.income), color = Mf.textSecondary, style = MaterialTheme.typography.bodySmall)
                        Amount(income, book, hide, color = Mf.positive)
                    }
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.expenses), color = Mf.textSecondary, style = MaterialTheme.typography.bodySmall)
                        Amount(expense, book, hide, color = Mf.negative)
                    }
                }
                Spacer(Modifier.height(4.dp))
                KeyValue(stringResource(R.string.net_result), Fmt.money(income - expense, book, hide, signed = true), if (income - expense >= 0) Mf.positive else Mf.negative)
            }
        }
        val bridges = ui.counterparties.mapNotNull { cp ->
            val adv = ui.accounts.firstOrNull { it.counterpartyId == cp.id && it.subtype == "ADVANCE_LIABILITY" } ?: return@mapNotNull null
            val rec = ui.accounts.firstOrNull { it.counterpartyId == cp.id && it.subtype == "RECEIVABLE_EMPLOYMENT" }
            val b = PositionCalculator.advanceBridge(ui.balance(adv.id), rec?.let { ui.balance(it.id) } ?: com.mahdi.finance.ledger.Balance.ZERO)
            if (b.advanceOutstanding > 0) Triple(cp.name, b, ui.ccy(adv)) else null
        }
        if (bridges.isNotEmpty()) {
            item {
                MfCard(onClick = { nav.navigate("advances") }) {
                    Label(stringResource(R.string.advance_bridge))
                    bridges.forEach { (name, b, unit) ->
                        KeyValue(name, Fmt.money(b.advanceOutstanding, unit, hide))
                        Text(bridgeStatus(b), color = if (b.status == AdvanceBridge.Status.COVERED) Mf.positive else Mf.warning, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SectionTitle(stringResource(R.string.accounts), Modifier.weight(1f))
                TextButton(onClick = { nav.navigate("accounts") }) { Text(stringResource(R.string.see_all)) }
            }
            MfCard {
                val list = ui.moneyAccounts
                if (list.isEmpty()) EmptyState(stringResource(R.string.no_accounts))
                list.forEachIndexed { i, a ->
                    Row(Modifier.fillMaxWidth().clickable { nav.navigate(Routes.account(a.id)) }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(ui.name(a, ar), modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Amount(ui.balance(a.id).amountMinor, ui.ccy(a), hide)
                    }
                    if (i < list.lastIndex) HorizontalDivider(color = Mf.outline)
                }
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SectionTitle(stringResource(R.string.recent), Modifier.weight(1f))
                TextButton(onClick = { nav.navigate("transactions") }) { Text(stringResource(R.string.see_all)) }
            }
        }
        if (recent.isEmpty()) item { EmptyState(stringResource(R.string.no_transactions)) }
        items(recent, key = { it.id }) { t -> TxnRow(t, ui, hide) { nav.navigate(Routes.txn(t.id)) } }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
fun WarningLine(text: String) {
    Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Filled.Warning, null, tint = Mf.warning, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(text, color = Mf.warning, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
fun bridgeStatus(b: AdvanceBridge): String = when (b.status) {
    AdvanceBridge.Status.COVERED -> stringResource(R.string.bridge_covered)
    AdvanceBridge.Status.PARTIAL -> stringResource(R.string.bridge_partial)
    AdvanceBridge.Status.UNCOVERED -> stringResource(R.string.bridge_uncovered)
    AdvanceBridge.Status.NONE -> ""
}

@Composable
fun typeLabel(type: String): String = stringResource(
    when (type) {
        TxnType.EXPENSE.name -> R.string.qa_expense
        TxnType.INCOME.name -> R.string.qa_income
        TxnType.TRANSFER.name -> R.string.qa_transfer
        TxnType.EXCHANGE.name -> R.string.qa_exchange
        TxnType.WORK.name -> R.string.qa_work
        TxnType.WAGE_PAYMENT.name -> R.string.qa_wage_payment
        TxnType.ADVANCE.name -> R.string.qa_advance
        TxnType.ADVANCE_REPAY.name -> R.string.qa_advance_repay
        TxnType.DEBT.name -> R.string.qa_debt
        TxnType.INVEST.name -> R.string.qa_invest
        TxnType.INVEST_INCOME.name -> R.string.qa_invest_income
        else -> R.string.qa_opening
    },
)

@Composable
fun TxnRow(t: TxnEntity, ui: LedgerUi, hide: Boolean, onClick: () -> Unit) {
    val ar = isArabic()
    val counter = ui.byId[t.counterAccountId]
    val account = ui.byId[t.accountId]
    val title = when (t.userType) {
        TxnType.TRANSFER.name, TxnType.EXCHANGE.name -> "${ui.name(account, ar)} → ${ui.name(counter, ar)}"
        else -> ui.name(counter, ar).ifEmpty { ui.name(account, ar) }.ifEmpty { typeLabel(t.userType) }
    }
    val icon = when (t.direction) { 1 -> Icons.Filled.ArrowDownward; -1 -> Icons.Filled.ArrowUpward; else -> Icons.Filled.SwapHoriz }
    val color = when (t.direction) { 1 -> Mf.positive; -1 -> Mf.negative; else -> Mf.textSecondary }
    Row(
        Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).background(Mf.surface1).clickable(onClick = onClick).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(36.dp).clip(CircleShape).background(Mf.surface3), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = color, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                listOfNotNull(Fmt.digits(t.txnDate), typeLabel(t.userType), t.note?.takeIf { it.isNotBlank() }).joinToString(" · "),
                color = Mf.textSecondary, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        val signed = t.direction * t.amountMinor
        Amount(if (t.direction == 0) t.amountMinor else signed, ui.unit(t.currencyCode), hide, signed = t.direction != 0)
    }
}

fun today(): String = LocalDate.now().toString()
