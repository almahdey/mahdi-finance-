package com.mahdi.finance.ui.wealth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.mahdi.finance.R
import com.mahdi.finance.data.TxnType
import com.mahdi.finance.data.db.AccountEntity
import com.mahdi.finance.money.Money
import com.mahdi.finance.ui.Fmt
import com.mahdi.finance.ui.add.QuickRequest
import com.mahdi.finance.ui.design.Atmosphere
import com.mahdi.finance.ui.design.Composition
import com.mahdi.finance.ui.design.Dates
import com.mahdi.finance.ui.design.Empty
import com.mahdi.finance.ui.design.Ic
import com.mahdi.finance.ui.design.ListRow
import com.mahdi.finance.ui.design.MoneyText
import com.mahdi.finance.ui.design.RoundIconButton
import com.mahdi.finance.ui.design.ScreenTitle
import com.mahdi.finance.ui.design.SectionHeader
import com.mahdi.finance.ui.design.Sheet
import com.mahdi.finance.ui.design.TextAction
import com.mahdi.finance.ui.design.Visuals
import com.mahdi.finance.ui.design.isAr
import com.mahdi.finance.ui.design.moneyString
import com.mahdi.finance.ui.design.rich
import com.mahdi.finance.ui.main.LedgerUi
import com.mahdi.finance.ui.main.MainViewModel
import com.mahdi.finance.ui.main.Routes
import com.mahdi.finance.ui.theme.Mf
import com.mahdi.finance.ui.theme.MfType

/** What a holding is, in the words people use. Order is fixed (it is also the colour order). */
private enum class Kind(val label: Int, val color: Color) {
    // Categorical identities, validated in this order on the #05070C field (OKLCH L 0.48–0.70,
    // chroma >= 0.10, adjacent colour-blind ΔE >= 13, normal-vision ΔE >= 15). Teal stays free
    // for the selected state; the legend names every colour.
    CASH(R.string.w_cash, Color(0xFFB7933F)),
    INVEST(R.string.w_invest, Color(0xFF488ACB)),
    DIGITAL(R.string.w_digital, Color(0xFFC97152)),
    PROPERTY(R.string.w_property, Color(0xFF8C6EBD)),
    OWED(R.string.w_owed, Color(0xFF29A987)),
}

private val FIXED_KINDS = listOf("LAND", "PROPERTY", "GOLD", "VEHICLE", "BUSINESS", "OTHER")

private class Holding(val account: AccountEntity, val kind: Kind, val nativeMinor: Long, val bookMinor: Long, val asOf: String?)

/**
 * Wealth: what you own and what you owe, by kind. Values are what the records say (cost for
 * investments and property, the latest rate you entered for foreign money); nothing is fetched.
 */
@Composable
fun WealthScreen(vm: MainViewModel, nav: NavHostController, quick: (QuickRequest) -> Unit) {
    val ui by vm.ui.collectAsState()
    val hide by vm.prefs.hideBalances.collectAsState()
    val settings by remember { vm.live { it.ref().settings() } }.collectAsState(emptyList())
    val last by remember { vm.live { it.ledger().lastMovement() } }.collectAsState(emptyList())
    val prices by vm.prices.collectAsState()
    val assets by vm.assets.collectAsState()
    var kindFor by remember { mutableStateOf<AccountEntity?>(null) }

    val kinds = settings.filter { it.key.startsWith("wealth_kind.") }.associate { it.key.removePrefix("wealth_kind.").toLongOrNull() to it.value }
    val lastByAcc = last.associate { it.accountId to it.day }
    val book = ui.book

    fun toBook(a: AccountEntity): Long {
        val b = ui.balance(a.id)
        val code = a.currencyCode ?: book.code
        return if (code == book.code) b.amountMinor else ui.rateMap[code]?.let { Money.convert(b.amountMinor, ui.unit(code), book, it) } ?: b.bookMinor
    }

    val holdings = ui.accounts.filter { !it.archived && it.type == "ASSET" && !it.isPlaceholder }.mapNotNull { a ->
        val kind = when (a.subtype) {
            "CASH", "BANK", "WALLET", "TERM_DEPOSIT" -> Kind.CASH
            "INVESTMENT" -> Kind.INVEST
            "DIGITAL_ASSET" -> Kind.DIGITAL
            "FIXED_ASSET" -> Kind.PROPERTY
            "RECEIVABLE_EMPLOYMENT", "RECEIVABLE_LOAN" -> Kind.OWED
            else -> null
        } ?: return@mapNotNull null
        val native = ui.balance(a.id).amountMinor
        if (native == 0L && kind != Kind.CASH) return@mapNotNull null
        Holding(a, kind, native, toBook(a), lastByAcc[a.id])
    }
    val debts = ui.accounts.filter { !it.archived && it.type == "LIABILITY" && !it.isPlaceholder && ui.balance(it.id).amountMinor != 0L }
    val nw = ui.netWorth

    Atmosphere(warm = 0.8f) {
        LazyColumn(Modifier.fillMaxSize().testTag("wealth"), contentPadding = PaddingValues(bottom = 128.dp)) {
            item {
                ScreenTitle(stringResource(R.string.tab_wealth)) {
                    RoundIconButton(Ic.Plus, stringResource(R.string.add_holding_plain), { nav.navigate("account_new") }, Modifier.testTag("wealth_add"))
                }
            }
            item {
                Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
                    Text(stringResource(R.string.net_worth_plain), style = MfType.body, color = Mf.textSecondary)
                    MoneyText(nw.marketMinor, book, MfType.hero, masked = hide, color = if (nw.marketMinor < 0) Mf.negative else Mf.textPrimary, currencyScale = 0.36f)
                    Text(
                        rich(stringResource(R.string.own_owe), moneyString(nw.totalAssetsMinor, book, MfType.caption, hide, color = Mf.textSecondary), moneyString(nw.totalLiabilitiesMinor, book, MfType.caption, hide, color = Mf.textSecondary)),
                        style = MfType.caption, color = Mf.textTertiary,
                    )
                    if (nw.missingRates.isNotEmpty()) {
                        Text(stringResource(R.string.ins_rates, nw.missingRates.sorted().joinToString(if (isAr()) "، " else ", ")), style = MfType.caption, color = Mf.warning, modifier = Modifier.padding(top = 4.dp))
                    }
                }
            }
            // Composition of what you own.
            val byKind = Kind.entries.associateWith { k -> holdings.filter { it.kind == k }.fold(0L) { s, h -> Money.add(s, h.bookMinor.coerceAtLeast(0L)) } }
            val total = byKind.values.sum()
            if (total > 0) {
                item {
                    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp).testTag("composition")) {
                        Composition(Kind.entries.map { byKind.getValue(it) to it.color }, thickness = 12.dp)
                        Spacer(Modifier.height(12.dp))
                        // One row per kind: the full name never truncates, and the share lines up.
                        Kind.entries.filter { byKind.getValue(it) > 0 }.forEach { k ->
                            Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(8.dp).clip(CircleShape).background(k.color))
                                Spacer(Modifier.width(10.dp))
                                Text(stringResource(k.label), style = MfType.caption, color = Mf.textSecondary, modifier = Modifier.weight(1f))
                                Text(com.mahdi.finance.ui.design.percentText(byKind.getValue(k).toDouble() * 100.0 / total), style = MfType.caption, color = Mf.textPrimary, maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
            }
            if (holdings.isEmpty() && debts.isEmpty()) {
                item { Empty(stringResource(R.string.worth_empty), action = stringResource(R.string.add_holding_plain), onAction = { nav.navigate("account_new") }, icon = Ic.Wealth) }
            }
            Kind.entries.forEach { k ->
                val list = holdings.filter { it.kind == k }
                if (list.isEmpty()) return@forEach
                item(key = "k_${k.name}") {
                    Column {
                    Spacer(Modifier.height(16.dp))
                    SectionHeader(
                        stringResource(k.label),
                        sub = when (k) {
                            Kind.INVEST, Kind.DIGITAL -> stringResource(R.string.at_cost)
                            Kind.PROPERTY -> stringResource(R.string.at_recorded)
                            else -> null
                        },
                        action = when (k) {
                            Kind.INVEST, Kind.DIGITAL -> stringResource(R.string.manage)
                            Kind.OWED -> stringResource(R.string.manage)
                            else -> null
                        },
                        onAction = when (k) {
                            Kind.INVEST, Kind.DIGITAL -> ({ nav.navigate("investments") })
                            Kind.OWED -> ({ nav.navigate("debts") })
                            else -> null
                        },
                    )
                    }
                }
                list.forEach { h ->
                    item(key = "h_${h.account.id}") {
                        val a = h.account
                        val fixedKind = kinds[a.id]
                        val asset = assets.firstOrNull { it.accountId == a.id }
                        val price = asset?.let { s -> prices.firstOrNull { it.assetId == s.id } }
                        val sub = buildList {
                            if (h.kind == Kind.PROPERTY) add(fixedKind?.let { stringResource(kindLabel(it)) } ?: stringResource(R.string.set_kind))
                            if (price != null && asset != null) {
                                add(stringResource(R.string.last_price_on, priceText(price.price, price.quoteCurrency), Dates.dayMonth(java.time.Instant.ofEpochMilli(price.observedAt).atZone(java.time.ZoneId.systemDefault()).toLocalDate())))
                            } else {
                                Dates.parse(h.asOf)?.let { add(stringResource(if (h.kind == Kind.PROPERTY) R.string.valued_on else R.string.as_of, Dates.dayMonth(it))) }
                            }
                        }.joinToString(if (isAr()) "، " else ", ")
                        ListRow(
                            // An investment is named by what it is ("Bitcoin"), not by its ledger account.
                            asset?.name?.takeIf { it.isNotBlank() } ?: ui.plainName(a, isAr()),
                            icon = if (h.kind == Kind.PROPERTY) Visuals.wealthIcon(fixedKind) else Visuals.accountIcon(a),
                            subtitle = sub,
                            onClick = { if (h.kind == Kind.PROPERTY) kindFor = a else nav.navigate(Routes.account(a.id)) },
                            modifier = Modifier.testTag("holding_row"),
                        ) {
                            Column(horizontalAlignment = Alignment.End) {
                                MoneyText(h.nativeMinor, ui.ccy(a), MfType.figureSmall, masked = hide)
                                if (ui.ccy(a).code != book.code) MoneyText(h.bookMinor, book, MfType.micro, masked = hide, color = Mf.textTertiary)
                            }
                        }
                    }
                }
            }
            if (debts.isNotEmpty()) {
                item {
                    Column {
                        Spacer(Modifier.height(16.dp))
                        SectionHeader(stringResource(R.string.w_owe), action = stringResource(R.string.manage), onAction = { nav.navigate("debts") })
                    }
                }
                debts.forEach { a ->
                    item(key = "d_${a.id}") {
                        val owed = -ui.balance(a.id).amountMinor
                        val cp = a.counterpartyId
                        ListRow(
                            ui.plainName(a, isAr()), icon = Visuals.accountIcon(a), onClick = { nav.navigate(Routes.account(a.id)) }, modifier = Modifier.testTag("debt_row"),
                        ) {
                            MoneyText(owed, ui.ccy(a), MfType.figureSmall, masked = hide, color = Mf.textPrimary)
                            if (owed > 0 && cp != null && (a.subtype == "LOAN_PAYABLE" || a.subtype == "ADVANCE_LIABILITY")) {
                                TextAction(stringResource(R.string.verb_pay), {
                                    if (a.subtype == "LOAN_PAYABLE") nav.navigate(Routes.form(TxnType.DEBT, extra = "REPAY:$cp"))
                                    else nav.navigate(Routes.form(TxnType.ADVANCE_REPAY, extra = cp.toString()))
                                })
                            } else if (owed > 0 && a.subtype == "CREDIT_CARD") {
                                TextAction(stringResource(R.string.verb_pay), { quick(QuickRequest(TxnType.TRANSFER)) })
                            }
                        }
                    }
                }
            }
            item {
                Text(stringResource(R.string.wealth_note), style = MfType.caption, color = Mf.textTertiary, modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp))
            }
        }
    }

    kindFor?.let { a ->
        Sheet({ kindFor = null }, ui.name(a, isAr())) {
            Text(stringResource(R.string.kind_question), style = MfType.body, color = Mf.textSecondary, modifier = Modifier.padding(horizontal = 20.dp))
            FIXED_KINDS.forEach { k ->
                ListRow(stringResource(kindLabel(k)), icon = Visuals.wealthIcon(k), iconTint = if (kinds[a.id] == k) Mf.teal else Mf.textSecondary, onClick = {
                    vm.write({ kindFor = null }) { setSetting("wealth_kind.${a.id}", k) }
                }, modifier = Modifier.testTag("kind_$k"))
            }
            TextAction(stringResource(R.string.open_history), { kindFor = null; nav.navigate(Routes.account(a.id)) }, Modifier.padding(horizontal = 12.dp))
        }
    }
}

private fun kindLabel(k: String): Int = when (k) {
    "LAND" -> R.string.k_land
    "PROPERTY" -> R.string.k_property
    "GOLD" -> R.string.k_gold
    "VEHICLE" -> R.string.k_vehicle
    "BUSINESS" -> R.string.k_business
    else -> R.string.k_other
}

/** A recorded unit price as entered (exact decimal text), grouped, with the currency label. */
private fun priceText(price: String, code: String): String {
    val int = price.substringBefore('.')
    val frac = price.substringAfter('.', "")
    val grouped = int.reversed().chunked(3).joinToString(",").reversed() + if (frac.isNotEmpty()) ".$frac" else ""
    val n = Fmt.LRI + Fmt.digits(grouped) + Fmt.PDI
    val label = com.mahdi.finance.ui.design.Money2.label(code)
    return if (Fmt.arabicLayout) "$n\u00A0$label" else "$label\u00A0$n"
}
