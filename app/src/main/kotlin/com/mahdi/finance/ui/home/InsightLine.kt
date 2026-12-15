package com.mahdi.finance.ui.home

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.mahdi.finance.R
import com.mahdi.finance.data.TxnType
import com.mahdi.finance.ledger.Insight
import com.mahdi.finance.ledger.Upcoming
import com.mahdi.finance.ui.add.QuickRequest
import com.mahdi.finance.ui.design.Dates
import com.mahdi.finance.ui.design.Ic
import com.mahdi.finance.ui.design.IconBadge
import com.mahdi.finance.ui.design.TextAction
import com.mahdi.finance.ui.design.Visuals
import com.mahdi.finance.ui.design.glass
import com.mahdi.finance.ui.design.isAr
import com.mahdi.finance.ui.design.moneyString
import com.mahdi.finance.ui.design.percentText
import com.mahdi.finance.ui.design.plain
import com.mahdi.finance.ui.design.rich
import com.mahdi.finance.ui.main.Dashboard
import com.mahdi.finance.ui.main.LedgerUi
import com.mahdi.finance.ui.main.Routes
import com.mahdi.finance.ui.main.goTab
import com.mahdi.finance.ui.theme.Mf
import com.mahdi.finance.ui.theme.MfType
import kotlin.math.abs

/** An insight in words, with its glyph, tone and the one action that answers it. */
class InsightView(val text: AnnotatedString, val icon: ImageVector, val tint: Color, val verb: String?, val onVerb: (() -> Unit)?)

@Composable
fun insightView(i: Insight, ui: LedgerUi, d: Dashboard, hide: Boolean, nav: NavHostController, quick: (QuickRequest) -> Unit): InsightView {
    val book = ui.book
    val st = MfType.body
    fun m(minor: Long, code: String? = null) = moneyString(minor, ui.unit(code ?: book.code), st, hide, color = Mf.textPrimary)
    val pay = stringResource(R.string.verb_pay)
    val collect = stringResource(R.string.verb_collect)
    val view = stringResource(R.string.verb_view)
    return when (i) {
        is Insight.CashBelowZero -> InsightView(
            rich(stringResource(R.string.ins_cash_below), m(abs(i.availableMinor))), Ic.Warning, Mf.negative, view,
        ) { nav.navigate("accounts") }
        is Insight.RatesMissing -> InsightView(
            rich(stringResource(R.string.ins_rates), plain(i.codes.sorted().joinToString(if (isAr()) "، " else ", "))), Ic.Exchange, Mf.warning,
            stringResource(R.string.verb_update_rate),
        ) { nav.navigate("currencies") }
        is Insight.DueSoon -> {
            val u = i.item
            val whenText = plain(Dates.relativeInline(u.date, d.today))
            val amount = m(u.amountMinor ?: 0L, u.currency)
            val cp = d.obligations.firstOrNull { it.kind == u.kind && it.refId == u.refId }?.counterpartyId
            val tint = if (i.daysLeft <= 3) Mf.warning else Mf.textSecondary
            when (u.kind) {
                Upcoming.Kind.DEBT_TO_REPAY -> InsightView(rich(stringResource(R.string.ins_repay), plain(u.title), amount, whenText), Ic.Handshake, tint, pay) {
                    nav.navigate(Routes.form(TxnType.DEBT, extra = "REPAY" + (cp?.let { ":$it" } ?: "")))
                }
                Upcoming.Kind.DEBT_TO_COLLECT -> InsightView(rich(stringResource(R.string.ins_collect), plain(u.title), amount, whenText), Ic.Handshake, tint, collect) {
                    nav.navigate(Routes.form(TxnType.DEBT, extra = "COLLECT" + (cp?.let { ":$it" } ?: "")))
                }
                Upcoming.Kind.ADVANCE_TO_REPAY -> InsightView(rich(stringResource(R.string.ins_advance), plain(u.title), amount, whenText), Ic.Hourglass, tint, pay) {
                    nav.navigate(Routes.form(TxnType.ADVANCE_REPAY, extra = cp?.toString()))
                }
                Upcoming.Kind.GOAL_DATE -> InsightView(rich(stringResource(R.string.ins_goal_date), plain(u.title), whenText), Ic.Target, Mf.textSecondary, view) {
                    nav.goTab(Routes.PLAN)
                }
                Upcoming.Kind.PLANNED_WORK -> InsightView(rich(stringResource(R.string.ins_work), plain(u.title), whenText), Ic.Timer, Mf.textSecondary, view) {
                    nav.navigate("employers")
                }
            }
        }
        is Insight.BudgetOver -> InsightView(
            rich(stringResource(R.string.ins_budget_over), plain(Visuals.categoryName(ui.byId[i.use.categoryId])), m(i.use.spentMinor - i.use.limitMinor)),
            Ic.Warning, Mf.negative, view,
        ) { nav.goTab(Routes.PLAN) }
        is Insight.BudgetAtRisk -> InsightView(
            rich(stringResource(R.string.ins_budget_risk), plain(Visuals.categoryName(ui.byId[i.use.categoryId]))),
            Ic.Pie, Mf.warning, view,
        ) { nav.goTab(Routes.PLAN) }
        is Insight.SpendingChange -> {
            val pct = plain(percentText(abs(i.percent).toDouble()))
            val top = i.topCategoryId?.let { ui.byId[it] }
            val text = when {
                i.percent > 0 && top != null -> rich(stringResource(R.string.ins_spend_up), pct, plain(Visuals.categoryName(top)))
                i.percent > 0 -> rich(stringResource(R.string.ins_spend_up_plain), pct)
                else -> rich(stringResource(R.string.ins_spend_down), pct)
            }
            InsightView(text, if (i.percent > 0) Ic.TrendUp else Ic.TrendDown, if (i.percent > 0) Mf.warning else Mf.positive, view) { nav.navigate(Routes.ANALYSIS) }
        }
        is Insight.IncomeChange -> {
            val pct = plain(percentText(abs(i.percent).toDouble()))
            val month = plain(Dates.month(i.month.monthValue))
            val text = if (i.percent > 0) rich(stringResource(R.string.ins_income_up), month, pct) else rich(stringResource(R.string.ins_income_down), month, pct)
            InsightView(text, if (i.percent > 0) Ic.TrendUp else Ic.TrendDown, if (i.percent > 0) Mf.positive else Mf.textSecondary, view) { nav.navigate(Routes.ANALYSIS) }
        }
        is Insight.Uncollected -> InsightView(
            rich(stringResource(R.string.ins_uncollected), plain(i.receivable.name), m(i.receivable.amountMinor, i.receivable.currency)),
            Ic.Briefcase, Mf.textSecondary, collect,
        ) { nav.navigate(Routes.form(TxnType.WAGE_PAYMENT, extra = i.receivable.counterpartyId.toString())) }
        is Insight.GoalProgress -> InsightView(
            rich(stringResource(R.string.ins_goal), plain(percentText(i.percent.toDouble())), plain(i.goal.name)),
            Ic.Target, Mf.gold, view,
        ) { nav.goTab(Routes.PLAN) }
        else -> InsightView(plain(""), Ic.Info, Mf.textSecondary, null, null)
    }
}

/**
 * One insight. As the strip it sits under the header in a glass band (the one thing that most
 * needs attention); otherwise it is a plain line in the attention list.
 */
@Composable
fun InsightLine(i: Insight, ui: LedgerUi, d: Dashboard, hide: Boolean, nav: NavHostController, quick: (QuickRequest) -> Unit, strip: Boolean) {
    val v = insightView(i, ui, d, hide, nav, quick)
    if (v.text.isEmpty()) return
    if (strip) {
        Row(
            Modifier
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .fillMaxWidth()
                .glass(RoundedCornerShape(18.dp), level = 0.8f)
                .heightIn(min = 56.dp)
                .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp)
                .semantics { liveRegion = LiveRegionMode.Polite }
                .testTag("alert_line"),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(v.icon, null, tint = v.tint, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(12.dp))
            Text(v.text, style = MfType.body, color = Mf.textSecondary, modifier = Modifier.weight(1f))
            if (v.verb != null && v.onVerb != null) TextAction(v.verb, v.onVerb, color = Mf.gold)
        }
    } else {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(start = 20.dp, end = 8.dp, top = 6.dp, bottom = 6.dp).testTag("insight"),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconBadge(v.icon, size = 40.dp, tint = v.tint)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) { Text(v.text, style = MfType.body, color = Mf.textSecondary) }
            if (v.verb != null && v.onVerb != null) TextAction(v.verb, v.onVerb)
        }
    }
}
