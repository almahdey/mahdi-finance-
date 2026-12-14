package com.mahdi.finance.ui.screens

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.mahdi.finance.R
import com.mahdi.finance.data.TxnType
import com.mahdi.finance.data.db.AssetEntity
import com.mahdi.finance.data.db.GoalEntity
import com.mahdi.finance.money.AssetUnit
import com.mahdi.finance.money.Money
import com.mahdi.finance.money.Rate
import com.mahdi.finance.ui.Fmt
import com.mahdi.finance.ui.components.AccountPicker
import com.mahdi.finance.ui.components.AmountField
import com.mahdi.finance.ui.components.DateField
import com.mahdi.finance.ui.components.EmptyState
import com.mahdi.finance.ui.components.KeyValue
import com.mahdi.finance.ui.components.MfCard
import com.mahdi.finance.ui.components.MfTopBar
import com.mahdi.finance.ui.components.Picker
import com.mahdi.finance.ui.components.SectionTitle
import com.mahdi.finance.ui.components.TextInput
import com.mahdi.finance.ui.components.errorText
import com.mahdi.finance.ui.components.isArabic
import com.mahdi.finance.ui.main.LedgerUi
import com.mahdi.finance.ui.main.MainViewModel
import com.mahdi.finance.ui.main.Routes
import com.mahdi.finance.ui.theme.Mf
import java.math.BigInteger
import java.time.LocalDate
import java.time.YearMonth

/** Book value of an amount, or null when the needed rate has not been entered (never guessed). */
private fun LedgerUi.toBook(amountMinor: Long, code: String): Long? =
    if (code == book.code) amountMinor else rateMap[code]?.let { Money.convert(amountMinor, unit(code), book, it) }

private fun parseMinor(text: String, ui: LedgerUi, code: String): Long? = (Fmt.parse(text, ui.unit(code)) as? Fmt.Parsed.Ok)?.minor

// ------------------------------------------------------------------------------------------- goals

@Composable
fun GoalsScreen(vm: MainViewModel, nav: NavHostController) {
    val ui by vm.ui.collectAsState()
    val hide by vm.prefs.hideBalances.collectAsState()
    val goals by vm.goals.collectAsState()
    var add by remember { mutableStateOf(false) }
    var allocateTo by remember { mutableStateOf<GoalEntity?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    val ar = isArabic()
    Column(Modifier.fillMaxSize()) {
        MfTopBar(stringResource(R.string.goals), { nav.popBackStack() }) {
            IconButton(onClick = { add = true }) { Icon(Icons.Filled.Add, stringResource(R.string.new_goal)) }
        }
        LazyColumn(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item { Text(stringResource(R.string.goal_note), color = Mf.textSecondary, style = MaterialTheme.typography.bodySmall) }
            error?.let { item { Text(errorText(it), color = Mf.negative) } }
            if (goals.isEmpty()) item { EmptyState(stringResource(R.string.no_goals)) }
            items(goals, key = { it.id }) { g ->
                val allocs = ui.allocations.filter { it.goalId == g.id }
                val targetBook = ui.toBook(g.targetMinor, g.currencyCode)
                val allocBook = allocs.map { ui.toBook(it.amountMinor, it.currencyCode) }
                val complete = targetBook != null && allocBook.all { it != null }
                val sumBook = allocBook.filterNotNull().fold(0L) { a, b -> Money.add(a, b) }
                MfCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(g.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        Text(stringResource(if (g.status == "ACTIVE") R.string.status_active else R.string.status_closed), color = Mf.textTertiary, style = MaterialTheme.typography.labelSmall)
                    }
                    KeyValue(stringResource(R.string.target), Fmt.money(g.targetMinor, ui.unit(g.currencyCode), hide))
                    g.targetDate?.let { KeyValue(stringResource(R.string.target_date), Fmt.digits(it)) }
                    KeyValue(stringResource(R.string.allocated), Fmt.money(sumBook, ui.book, hide))
                    if (complete && targetBook != null && targetBook > 0) {
                        LinearProgressIndicator(progress = { (sumBook.toDouble() / targetBook.toDouble()).toFloat().coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp), color = Mf.gold, trackColor = Mf.surface3)
                    } else if (!complete) {
                        WarningLine(stringResource(R.string.missing_rates, g.currencyCode))
                    }
                    allocs.forEach { a ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(ui.name(ui.byId[a.sourceAccountId], ar), Modifier.weight(1f), color = Mf.textSecondary)
                            Text(Fmt.money(a.amountMinor, ui.unit(a.currencyCode), hide))
                            if (g.status == "ACTIVE") TextButton(onClick = { vm.write(onError = { error = it }) { releaseAllocation(a.id) } }) { Text(stringResource(R.string.release)) }
                        }
                    }
                    if (g.status == "ACTIVE") {
                        Row {
                            TextButton(onClick = { allocateTo = g }) { Text(stringResource(R.string.allocate)) }
                            TextButton(onClick = { vm.write(onError = { error = it }) { setGoalStatus(g.id, "DONE") } }) { Text(stringResource(R.string.close_goal)) }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
    if (add) {
        var name by remember { mutableStateOf("") }
        var ccy by remember { mutableStateOf(ui.book.code) }
        var amount by remember { mutableStateOf("") }
        var date by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { add = false },
            title = { Text(stringResource(R.string.new_goal)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextInput(stringResource(R.string.name), name, { name = it })
                    Picker(stringResource(R.string.currency), ui.currencies.filter { it.isActive }, ui.currencies.firstOrNull { it.code == ccy }, { it.code }, { ccy = it.code })
                    AmountField(stringResource(R.string.target), amount, { amount = it }, ui.unit(ccy))
                    DateField(stringResource(R.string.target_date), date.ifEmpty { LocalDate.now().plusMonths(6).toString() }) { date = it }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val m = parseMinor(amount, ui, ccy)
                    if (name.isBlank() || m == null) error = "REQUIRED"
                    else vm.write({ add = false }, { error = it }) { createGoal(name.trim(), m, ccy, date.ifEmpty { null }) }
                }) { Text(stringResource(R.string.save)) }
            },
            dismissButton = { TextButton(onClick = { add = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
    allocateTo?.let { g ->
        var source by remember { mutableStateOf<Long?>(null) }
        var amount by remember { mutableStateOf("") }
        val sources = ui.cashLike.filter { it.isLiquid }
        val unit = source?.let { ui.byId[it] }?.let { ui.ccy(it) } ?: ui.book
        AlertDialog(
            onDismissRequest = { allocateTo = null },
            title = { Text(stringResource(R.string.allocate) + " · " + g.name) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    AccountPicker(stringResource(R.string.from_account), ui, sources, source, { source = it }, hide)
                    AmountField(stringResource(R.string.amount), amount, { amount = it }, unit)
                    Text(stringResource(R.string.allocation_note), color = Mf.textTertiary, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val src = source
                    val m = (Fmt.parse(amount, unit) as? Fmt.Parsed.Ok)?.minor
                    if (src == null || m == null) error = "REQUIRED"
                    else vm.write({ allocateTo = null }, { error = it; allocateTo = null }) { allocate(g.id, null, src, m) }
                }) { Text(stringResource(R.string.save)) }
            },
            dismissButton = { TextButton(onClick = { allocateTo = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

// ------------------------------------------------------------------------------------------- budgets

@Composable
fun BudgetsScreen(vm: MainViewModel, nav: NavHostController) {
    val ui by vm.ui.collectAsState()
    val hide by vm.prefs.hideBalances.collectAsState()
    val budgets by vm.budgets.collectAsState()
    val month = remember { YearMonth.now() }
    val pnl by remember { vm.live { it.ledger().pnl(month.atDay(1).toString(), month.atEndOfMonth().toString()) } }.collectAsState(emptyList())
    var add by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val ar = isArabic()
    Column(Modifier.fillMaxSize()) {
        MfTopBar(stringResource(R.string.budgets), { nav.popBackStack() }) {
            IconButton(onClick = { add = true }) { Icon(Icons.Filled.Add, stringResource(R.string.new_budget)) }
        }
        LazyColumn(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item { Text(stringResource(R.string.budget_note, Fmt.digits(month.toString())), color = Mf.textSecondary, style = MaterialTheme.typography.bodySmall) }
            error?.let { item { Text(errorText(it), color = Mf.negative) } }
            if (budgets.isEmpty()) item { EmptyState(stringResource(R.string.no_budgets)) }
            items(budgets, key = { it.id }) { b ->
                val spent = pnl.firstOrNull { it.accountId == b.expenseAccountId }?.book ?: 0L
                val left = Money.subtract(b.limitMinor, spent)
                MfCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(ui.name(ui.byId[b.expenseAccountId], ar), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        TextButton(onClick = { vm.write(onError = { error = it }) { removeBudget(b.id) } }) { Text(stringResource(R.string.remove)) }
                    }
                    LinearProgressIndicator(
                        progress = { if (b.limitMinor > 0) (spent.toDouble() / b.limitMinor.toDouble()).toFloat().coerceIn(0f, 1f) else 0f },
                        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                        color = if (left < 0) Mf.negative else Mf.gold, trackColor = Mf.surface3,
                    )
                    KeyValue(stringResource(R.string.spent), Fmt.money(spent, ui.book, hide))
                    KeyValue(stringResource(R.string.limit), Fmt.money(b.limitMinor, ui.book, hide))
                    KeyValue(stringResource(if (left < 0) R.string.over_budget else R.string.remaining), Fmt.money(if (left < 0) -left else left, ui.book, hide), if (left < 0) Mf.negative else Mf.positive)
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
    if (add) {
        var cat by remember { mutableStateOf<Long?>(null) }
        var amount by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { add = false },
            title = { Text(stringResource(R.string.new_budget)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    AccountPicker(stringResource(R.string.category), ui, ui.expenseCategories, cat, { cat = it })
                    AmountField(stringResource(R.string.limit), amount, { amount = it }, ui.book)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val c = cat
                    val m = parseMinor(amount, ui, ui.book.code)
                    if (c == null || m == null) error = "REQUIRED" else vm.write({ add = false }, { error = it }) { setBudget(c, m) }
                }) { Text(stringResource(R.string.save)) }
            },
            dismissButton = { TextButton(onClick = { add = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

// ------------------------------------------------------------------------------------------- investments

@Composable
fun InvestmentsScreen(vm: MainViewModel, nav: NavHostController) {
    val ui by vm.ui.collectAsState()
    val hide by vm.prefs.hideBalances.collectAsState()
    val assets by vm.assets.collectAsState()
    val lots by vm.lots.collectAsState()
    val prices by vm.prices.collectAsState()
    var add by remember { mutableStateOf(false) }
    var priceFor by remember { mutableStateOf<AssetEntity?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxSize()) {
        MfTopBar(stringResource(R.string.investments), { nav.popBackStack() }) {
            IconButton(onClick = { add = true }) { Icon(Icons.Filled.Add, stringResource(R.string.add_holding)) }
        }
        LazyColumn(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item { Text(stringResource(R.string.price_note), color = Mf.textSecondary, style = MaterialTheme.typography.bodySmall) }
            error?.let { item { Text(errorText(it), color = Mf.negative) } }
            if (assets.isEmpty()) item { EmptyState(stringResource(R.string.no_holdings)) }
            items(assets, key = { it.id }) { a ->
                val mine = lots.filter { it.assetId == a.id }
                val qty = mine.fold(BigInteger.ZERO) { acc, l -> acc + BigInteger(l.remainingQuantityAtomic) }
                val costBook = mine.fold(0L) { acc, l -> Money.add(acc, l.remainingCostBookMinor) }
                val unit = AssetUnit(a.symbol, a.decimals)
                val quote = ui.unit(a.quoteCurrency)
                val price = prices.firstOrNull { it.assetId == a.id }
                val fx = if (a.quoteCurrency == ui.book.code) Rate.parse("1") else ui.rateMap[a.quoteCurrency]
                val marketBook = if (price != null && fx != null) Money.value(qty, unit, Rate.parse(price.price), fx, ui.book) else null
                val q = Money.displayQuantity(qty, unit, minOf(a.decimals, 8))
                MfCard {
                    Text("${a.symbol} · ${a.name}", style = MaterialTheme.typography.titleMedium)
                    KeyValue(stringResource(R.string.quantity), (if (q.approx) "≈" else "") + Fmt.digits(q.text))
                    KeyValue(stringResource(R.string.cost_basis), Fmt.money(costBook, ui.book, hide))
                    if (price != null) {
                        KeyValue(stringResource(R.string.last_price), Fmt.digits(price.price) + " " + quote.code + " · " + Fmt.digits(java.time.Instant.ofEpochMilli(price.observedAt).toString().take(10)))
                    } else {
                        WarningLine(stringResource(R.string.no_price))
                    }
                    if (marketBook != null) {
                        KeyValue(stringResource(R.string.market_value), Fmt.money(marketBook, ui.book, hide))
                        val un = Money.subtract(marketBook, costBook)
                        KeyValue(stringResource(R.string.unrealized), Fmt.money(un, ui.book, hide, signed = true), if (un >= 0) Mf.positive else Mf.negative)
                    } else if (price != null) {
                        WarningLine(stringResource(R.string.missing_rates, a.quoteCurrency))
                    }
                    Row {
                        TextButton(onClick = { nav.navigate(Routes.form(TxnType.INVEST, extra = a.id.toString())) }) { Text(stringResource(R.string.buy) + " / " + stringResource(R.string.sell)) }
                        TextButton(onClick = { priceFor = a }) { Text(stringResource(R.string.record_price)) }
                    }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
    if (add) {
        var symbol by remember { mutableStateOf("") }
        var name by remember { mutableStateOf("") }
        var cls by remember { mutableStateOf("STOCK") }
        var decimals by remember { mutableStateOf("4") }
        var ccy by remember { mutableStateOf("USD") }
        AlertDialog(
            onDismissRequest = { add = false },
            title = { Text(stringResource(R.string.add_holding)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextInput(stringResource(R.string.symbol), symbol, { symbol = it.uppercase().take(12) })
                    TextInput(stringResource(R.string.name), name, { name = it })
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("STOCK" to R.string.cls_stock, "FUND" to R.string.cls_fund, "DIGITAL" to R.string.cls_digital, "OTHER" to R.string.cls_other).forEach { (k, l) ->
                            FilterChip(selected = cls == k, onClick = { cls = k; if (k == "DIGITAL") decimals = "8" }, label = { Text(stringResource(l)) })
                        }
                    }
                    TextInput(stringResource(R.string.decimals), decimals, { decimals = it.filter(Char::isDigit).take(2) }, keyboard = KeyboardType.Number)
                    Picker(stringResource(R.string.quote_currency), ui.currencies.filter { it.isActive }, ui.currencies.firstOrNull { it.code == ccy }, { it.code }, { ccy = it.code })
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val d = decimals.toIntOrNull()
                    if (symbol.isBlank() || d == null || d !in 0..18) error = "REQUIRED"
                    else vm.write({ add = false }, { error = it }) { createAsset(symbol.trim(), name.trim().ifEmpty { symbol.trim() }, cls, d, ccy) }
                }) { Text(stringResource(R.string.save)) }
            },
            dismissButton = { TextButton(onClick = { add = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
    priceFor?.let { a ->
        var p by remember { mutableStateOf("") }
        val bad = p.isNotBlank() && Rate.parseOrNull(p.trim()) == null
        AlertDialog(
            onDismissRequest = { priceFor = null },
            title = { Text(stringResource(R.string.record_price) + " · " + a.symbol) },
            text = {
                Column {
                    TextInput(stringResource(R.string.price_per_unit, a.quoteCurrency), p, { p = it }, keyboard = KeyboardType.Decimal, supporting = if (bad) stringResource(R.string.err_rate) else stringResource(R.string.price_manual))
                }
            },
            confirmButton = {
                TextButton(enabled = p.isNotBlank() && !bad, onClick = { vm.write({ priceFor = null }, { error = it; priceFor = null }) { recordPrice(a.id, p.trim()) } }) { Text(stringResource(R.string.save)) }
            },
            dismissButton = { TextButton(onClick = { priceFor = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

// ------------------------------------------------------------------------------------------- currencies & rates

@Composable
fun CurrenciesScreen(vm: MainViewModel, nav: NavHostController) {
    val ui by vm.ui.collectAsState()
    var rateFor by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    val ar = isArabic()
    val used = ui.accounts.mapNotNull { it.currencyCode }.toSet()
    Column(Modifier.fillMaxSize()) {
        MfTopBar(stringResource(R.string.currencies_rates), { nav.popBackStack() })
        LazyColumn(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item { Text(stringResource(R.string.rates_note, ui.book.code), color = Mf.textSecondary, style = MaterialTheme.typography.bodySmall) }
            error?.let { item { Text(errorText(it), color = Mf.negative) } }
            item { SectionTitle(stringResource(R.string.active)) }
            items(ui.currencies.filter { it.isActive }, key = { "a" + it.code }) { c ->
                MfCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("${c.code} · ${if (ar) c.nameAr else c.nameEn}")
                            if (c.code == ui.book.code) {
                                Text(stringResource(R.string.book_currency), color = Mf.gold, style = MaterialTheme.typography.bodySmall)
                            } else {
                                val r = ui.rates[c.code]
                                Text(
                                    r?.let { stringResource(R.string.rate_latest, Fmt.digits(it.rate), Fmt.digits(it.rateDate)) } ?: stringResource(R.string.no_rate),
                                    color = if (r == null) Mf.warning else Mf.textSecondary, style = MaterialTheme.typography.bodySmall,
                                )
                            }
                        }
                        if (c.code != ui.book.code) {
                            TextButton(onClick = { rateFor = c.code }) { Text(stringResource(R.string.update_rate)) }
                            Switch(checked = true, enabled = c.code !in used, onCheckedChange = { vm.write(onError = { error = it }) { setCurrencyActive(c.code, false) } })
                        }
                    }
                }
            }
            item { SectionTitle(stringResource(R.string.inactive)) }
            items(ui.currencies.filter { !it.isActive }, key = { "i" + it.code }) { c ->
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("${c.code} · ${if (ar) c.nameAr else c.nameEn}", Modifier.weight(1f))
                    Switch(checked = false, onCheckedChange = { vm.write(onError = { error = it }) { setCurrencyActive(c.code, true) } })
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
    rateFor?.let { code ->
        var r by remember { mutableStateOf("") }
        var date by remember { mutableStateOf(LocalDate.now().toString()) }
        val bad = r.isNotBlank() && Rate.parseOrNull(r.trim()) == null
        AlertDialog(
            onDismissRequest = { rateFor = null },
            title = { Text(stringResource(R.string.update_rate) + " · " + code) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextInput(stringResource(R.string.rate_label, code, ui.book.code), r, { r = it }, keyboard = KeyboardType.Decimal, supporting = if (bad) stringResource(R.string.err_rate) else null)
                    DateField(stringResource(R.string.date), date) { date = it }
                }
            },
            confirmButton = {
                TextButton(enabled = r.isNotBlank() && !bad, onClick = { vm.write({ rateFor = null }, { error = it; rateFor = null }) { saveRate(code, r.trim(), date) } }) { Text(stringResource(R.string.save)) }
            },
            dismissButton = { TextButton(onClick = { rateFor = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

