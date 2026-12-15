package com.mahdi.finance.ui.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.mahdi.finance.R
import com.mahdi.finance.data.TxnType
import com.mahdi.finance.ledger.ChartOfAccounts.Template
import com.mahdi.finance.money.Rate
import com.mahdi.finance.ui.Fmt
import com.mahdi.finance.ui.components.Amount
import com.mahdi.finance.ui.components.AmountField
import com.mahdi.finance.ui.components.EmptyState
import com.mahdi.finance.ui.components.KeyValue
import com.mahdi.finance.ui.components.MfCard
import com.mahdi.finance.ui.components.MfTopBar
import com.mahdi.finance.ui.components.Picker
import com.mahdi.finance.ui.components.SectionTitle
import com.mahdi.finance.ui.components.TextInput
import com.mahdi.finance.ui.components.errorText
import com.mahdi.finance.ui.components.isArabic
import com.mahdi.finance.ui.main.MainViewModel
import com.mahdi.finance.ui.main.Routes
import com.mahdi.finance.ui.theme.Mf
import com.mahdi.finance.ui.theme.MfType
import com.mahdi.finance.ui.design.Visuals
import com.mahdi.finance.ui.design.SectionHeader
import com.mahdi.finance.ui.design.MoneyText
import com.mahdi.finance.ui.design.ListRow
import com.mahdi.finance.ui.design.Ic
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.layout.PaddingValues

/** Claims and debts: a zero balance here means "nothing owed", not an account to show. */
private val OWED_SUBTYPES = setOf("RECEIVABLE_EMPLOYMENT", "RECEIVABLE_LOAN", "RECEIVABLE_OTHER", "ADVANCE_LIABILITY", "PAYABLE", "LOAN_PAYABLE")

@Composable
fun AccountsScreen(vm: MainViewModel, nav: NavHostController) {
    val ui by vm.ui.collectAsState()
    val hide by vm.prefs.hideBalances.collectAsState()
    val ar = isArabic()
    val groups = listOf(
        R.string.grp_cash to setOf("CASH", "BANK", "WALLET", "TERM_DEPOSIT"),
        R.string.grp_receivables to setOf("RECEIVABLE_EMPLOYMENT", "RECEIVABLE_LOAN", "RECEIVABLE_OTHER"),
        R.string.grp_investments to setOf("INVESTMENT", "DIGITAL_ASSET", "FIXED_ASSET"),
        R.string.grp_liabilities to setOf("CREDIT_CARD", "ADVANCE_LIABILITY", "PAYABLE", "LOAN_PAYABLE"),
    )
    val precise by vm.prefs.preciseTerms.collectAsState()
    val assets by vm.assets.collectAsState()
    // Property kind (land, gold, vehicle…) as chosen on Wealth, for the row glyph.
    val settings by remember { vm.live { it.ref().settings() } }.collectAsState(emptyList())
    val kinds = settings.filter { it.key.startsWith("wealth_kind.") }.associate { it.key.removePrefix("wealth_kind.").toLongOrNull() to it.value }
    Column(Modifier.fillMaxSize()) {
        MfTopBar(stringResource(R.string.accounts), { nav.popBackStack() }) {
            IconButton(onClick = { nav.navigate("account_new") }) { Icon(Ic.Plus, stringResource(R.string.add_account), tint = Mf.textPrimary) }
        }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
            groups.forEach { (title, subtypes) ->
                // Empty system accounts ("Other receivables…") and per-person accounts at zero are
                // bookkeeping, not information: shown only with precise terms on.
                val list = ui.accounts.filter { it.subtype in subtypes && !it.isPlaceholder && (!it.archived || ui.balance(it.id).amountMinor != 0L) }
                    .filter { precise || ui.balance(it.id).amountMinor != 0L || it.subtype !in OWED_SUBTYPES }
                if (list.isNotEmpty()) {
                    item(key = "g_$title") { SectionHeader(stringResource(title), Modifier.padding(top = 20.dp, bottom = 2.dp)) }
                    items(list, key = { it.id }) { a ->
                        val b = ui.balance(a.id)
                        val sub = buildList {
                            if (precise) add(a.code)
                            if (a.archived) add(stringResource(R.string.archived))
                        }.joinToString(if (ar) "، " else ", ").ifEmpty { null }
                        ListRow(
                            // Same name as on Wealth: an investment by what it is ("Bitcoin").
                            if (precise) ui.name(a, ar) else assets.firstOrNull { it.accountId == a.id }?.name?.takeIf { it.isNotBlank() } ?: ui.plainName(a, ar),
                            icon = Visuals.accountIcon(a, kinds[a.id]),
                            subtitle = sub,
                            onClick = { nav.navigate(Routes.account(a.id)) },
                            modifier = Modifier.testTag("account_row"),
                        ) {
                            MoneyText(if (a.type == "LIABILITY") -b.amountMinor else b.amountMinor, ui.ccy(a), MfType.figureSmall, masked = hide)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NewAccountScreen(vm: MainViewModel, nav: NavHostController) {
    val ui by vm.ui.collectAsState()
    var kind by remember { mutableStateOf(Template.BANK) }
    var name by remember { mutableStateOf("") }
    var ccy by remember { mutableStateOf(ui.book.code) }
    var opening by remember { mutableStateOf("") }
    var rate by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val ar = isArabic()
    val kinds = listOf(
        Template.CASH to stringResource(R.string.kind_cash), Template.BANK to stringResource(R.string.kind_bank),
        Template.WALLET to stringResource(R.string.kind_wallet), Template.CREDIT_CARD to stringResource(R.string.kind_card),
        Template.TERM_DEPOSIT to stringResource(R.string.kind_deposit), Template.FIXED_ASSET to stringResource(R.string.kind_fixed),
    )
    val unit = ui.unit(ccy)
    Column(Modifier.fillMaxSize()) {
        MfTopBar(stringResource(R.string.add_account), { nav.popBackStack() })
        Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Picker(stringResource(R.string.account_kind), kinds, kinds.first { it.first == kind }, { it.second }, { kind = it.first })
            TextInput(stringResource(R.string.name), name, { name = it })
            Picker(stringResource(R.string.currency), ui.currencies.filter { it.isActive }, ui.currencies.firstOrNull { it.code == ccy }, { it.code + " · " + if (ar) it.nameAr else it.nameEn }, { ccy = it.code })
            AmountField(stringResource(if (kind == Template.CREDIT_CARD) R.string.opening_owed else R.string.opening_balance), opening, { opening = it }, unit, required = false)
            if (ccy != ui.book.code && opening.isNotBlank()) {
                TextInput(stringResource(R.string.rate_label, ccy, ui.book.code), rate, { rate = it }, supporting = ui.rates[ccy]?.let { stringResource(R.string.rate_latest, it.rate, it.rateDate) } ?: stringResource(R.string.rate_required))
            }
            error?.let { Text(errorText(it), color = Mf.negative) }
            Button(
                onClick = {
                    val o = if (opening.isBlank()) 0L else (Fmt.parse(opening, unit) as? Fmt.Parsed.Ok)?.minor
                    val r = rate.trim().ifEmpty { ui.rates[ccy]?.rate.orEmpty() }
                    when {
                        name.isBlank() || o == null -> error = "REQUIRED"
                        ccy != ui.book.code && o > 0 && Rate.parseOrNull(r) == null -> error = "MISSING_RATE"
                        else -> vm.write({ nav.popBackStack() }, { error = it }) { createAccount(kind, name.trim(), ccy, o, r.ifEmpty { null }) }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(R.string.save)) }
        }
    }
}

@Composable
fun AccountDetailScreen(vm: MainViewModel, nav: NavHostController, id: Long) {
    val ui by vm.ui.collectAsState()
    val hide by vm.prefs.hideBalances.collectAsState()
    val txns by remember(id) { vm.live { it.txns().forAccount(id) } }.collectAsState(emptyList())
    val a = ui.byId[id] ?: return
    val ar = isArabic()
    var rename by remember { mutableStateOf(false) }
    val b = ui.balance(id)
    val unit = ui.ccy(a)
    val precise by vm.prefs.preciseTerms.collectAsState()
    Column(Modifier.fillMaxSize()) {
        MfTopBar(if (precise) ui.name(a, ar) else ui.plainName(a, ar), { nav.popBackStack() }) {
            if (!a.isSystem) IconButton(onClick = { rename = true }) { Icon(Icons.Filled.Edit, stringResource(R.string.rename)) }
        }
        LazyColumn(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                MfCard {
                    Amount(if (a.type == "LIABILITY") -b.amountMinor else b.amountMinor, unit, hide, big = true)
                    if (unit.code != ui.book.code) {
                        KeyValue(stringResource(R.string.book_value), Fmt.money(if (a.type == "LIABILITY") -b.bookMinor else b.bookMinor, ui.book, hide))
                        ui.rateMap[unit.code]?.let { r ->
                            val mv = com.mahdi.finance.money.Money.convert(b.amountMinor, unit, ui.book, r)
                            KeyValue(stringResource(R.string.unrealized_fx), Fmt.money(mv - b.bookMinor, ui.book, hide, signed = true))
                        }
                    }
                    if (precise) KeyValue(stringResource(R.string.code), a.code)
                    if (a.type == "ASSET" && a.subtype in setOf("CASH", "BANK", "WALLET", "TERM_DEPOSIT")) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(stringResource(R.string.counts_as_available), Modifier.weight(1f))
                            Switch(checked = a.isLiquid, onCheckedChange = { v -> vm.write { setLiquid(id, v) } })
                        }
                    }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (a.subtype in setOf("CASH", "BANK", "WALLET")) {
                        OutlinedButton(onClick = { nav.navigate(Routes.form(TxnType.EXPENSE, extra = id.toString())) }, Modifier.weight(1f)) { Text(stringResource(R.string.qa_expense)) }
                        OutlinedButton(onClick = { nav.navigate(Routes.form(TxnType.TRANSFER, extra = id.toString())) }, Modifier.weight(1f)) { Text(stringResource(R.string.qa_transfer)) }
                    }
                    if (!a.isSystem && a.counterpartyId == null) {
                        OutlinedButton(onClick = { vm.write { setArchived(id, !a.archived) } }, Modifier.weight(1f)) {
                            Text(stringResource(if (a.archived) R.string.unarchive else R.string.archive))
                        }
                    }
                }
            }
            item { SectionTitle(stringResource(R.string.transactions)) }
            if (txns.isEmpty()) item { EmptyState(stringResource(R.string.no_transactions)) }
            items(txns, key = { it.id }) { t -> TxnRow(t, ui, hide) { nav.navigate(Routes.txn(t.id)) } }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
    if (rename) {
        var en by remember { mutableStateOf(a.nameEn) }
        var arName by remember { mutableStateOf(a.nameAr) }
        AlertDialog(
            onDismissRequest = { rename = false },
            title = { Text(stringResource(R.string.rename)) },
            text = {
                Column {
                    TextInput("English", en, { en = it })
                    TextInput("العربية", arName, { arName = it })
                }
            },
            confirmButton = { TextButton(onClick = { vm.write({ rename = false }) { renameAccount(id, en.trim(), arName.trim()) } }) { Text(stringResource(R.string.save)) } },
            dismissButton = { TextButton(onClick = { rename = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

@Composable
fun CategoriesScreen(vm: MainViewModel, nav: NavHostController) {
    val ui by vm.ui.collectAsState()
    var add by remember { mutableStateOf<String?>(null) }
    val ar = isArabic()
    Column(Modifier.fillMaxSize()) {
        MfTopBar(stringResource(R.string.categories), { nav.popBackStack() })
        LazyColumn(Modifier.padding(horizontal = 16.dp)) {
            item {
                Row {
                    SectionTitle(stringResource(R.string.expenses), Modifier.weight(1f))
                    TextButton(onClick = { add = "EXPENSE" }) { Text(stringResource(R.string.new_short)) }
                }
            }
            items(ui.expenseCategories, key = { it.id }) { a ->
                Text(ui.name(a, ar), Modifier.fillMaxWidth().clickable { nav.navigate(Routes.account(a.id)) }.padding(vertical = 10.dp))
                HorizontalDivider(color = Mf.outline)
            }
            item {
                Row {
                    SectionTitle(stringResource(R.string.income), Modifier.weight(1f))
                    TextButton(onClick = { add = "INCOME" }) { Text(stringResource(R.string.new_short)) }
                }
            }
            items(ui.incomeCategories, key = { it.id }) { a ->
                Text(ui.name(a, ar), Modifier.fillMaxWidth().clickable { nav.navigate(Routes.account(a.id)) }.padding(vertical = 10.dp))
                HorizontalDivider(color = Mf.outline)
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
    add?.let { type ->
        var en by remember { mutableStateOf("") }
        var arName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { add = null },
            title = { Text(stringResource(R.string.new_category)) },
            text = {
                Column {
                    TextInput("English", en, { en = it })
                    TextInput("العربية", arName, { arName = it })
                }
            },
            confirmButton = {
                TextButton(enabled = en.isNotBlank() || arName.isNotBlank(), onClick = {
                    val e = en.trim().ifEmpty { arName.trim() }
                    val r = arName.trim().ifEmpty { en.trim() }
                    vm.write({ add = null }) { createCategory(com.mahdi.finance.ledger.AccountType.valueOf(type), e, r) }
                }) { Text(stringResource(R.string.save)) }
            },
            dismissButton = { TextButton(onClick = { add = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}
