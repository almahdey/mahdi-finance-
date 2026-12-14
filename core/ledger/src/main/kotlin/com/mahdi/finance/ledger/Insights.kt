package com.mahdi.finance.ledger

import com.mahdi.finance.money.Money
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

/*
 * Plain-language read-outs of the user's own recorded data (Home "what needs attention",
 * Planning forecasts). Every insight is derived from posted figures passed in by the caller;
 * nothing is estimated from outside data, and an insight is produced only when its inputs exist.
 * All amounts are minor units; flows are in the book currency.
 */

/** Income and spending (book currency) recorded on one day. */
data class DayFlow(val date: LocalDate, val incomeMinor: Long, val expenseMinor: Long)

data class FlowTotals(val incomeMinor: Long, val expenseMinor: Long) {
    val netMinor: Long get() = Money.subtract(incomeMinor, expenseMinor)
}

/** One bar of an income/spending chart: [start] is the first day the bucket covers. */
data class FlowBucket(val start: LocalDate, val end: LocalDate, val incomeMinor: Long, val expenseMinor: Long)

enum class Granularity { DAY, WEEK, MONTH }

object Flows {
    fun total(days: List<DayFlow>, from: LocalDate, to: LocalDate): FlowTotals {
        var i = 0L
        var e = 0L
        for (d in days) if (!d.date.isBefore(from) && !d.date.isAfter(to)) {
            i = Money.add(i, d.incomeMinor)
            e = Money.add(e, d.expenseMinor)
        }
        return FlowTotals(i, e)
    }

    /** Contiguous buckets covering [from, to] (inclusive); empty buckets are kept so the chart shows gaps. */
    fun buckets(days: List<DayFlow>, from: LocalDate, to: LocalDate, g: Granularity): List<FlowBucket> {
        require(!to.isBefore(from))
        val out = mutableListOf<FlowBucket>()
        var start = from
        while (!start.isAfter(to)) {
            val next = when (g) {
                Granularity.DAY -> start.plusDays(1)
                Granularity.WEEK -> start.plusWeeks(1)
                Granularity.MONTH -> YearMonth.from(start).plusMonths(1).atDay(1)
            }
            val end = minOf(next.minusDays(1), to)
            val t = total(days, start, end)
            out += FlowBucket(start, end, t.incomeMinor, t.expenseMinor)
            start = next
        }
        return out
    }

    /**
     * Month-end spending if the pace so far continues: spent × daysInMonth ÷ daysElapsed.
     * Only from the 7th day on (earlier the pace says nothing) and only when something was spent.
     */
    fun projectedMonthSpend(spentSoFarMinor: Long, today: LocalDate): Long? {
        if (spentSoFarMinor <= 0 || today.dayOfMonth < 7) return null
        val month = YearMonth.from(today)
        return Money.round(
            com.mahdi.finance.money.Ratio.of(spentSoFarMinor) * com.mahdi.finance.money.Ratio.of(month.lengthOfMonth().toLong()) /
                com.mahdi.finance.money.Ratio.of(today.dayOfMonth.toLong()),
        )
    }

    /** Whole-percent change from [before] to [now], rounded half-even; null when [before] is not positive. */
    fun percentChange(before: Long, now: Long): Int? {
        if (before <= 0) return null
        val r = com.mahdi.finance.money.Ratio.of(Money.subtract(now, before)) * com.mahdi.finance.money.Ratio.of(100) /
            com.mahdi.finance.money.Ratio.of(before)
        return Money.round(r).toInt()
    }
}

/** Something expected on a date: money coming in or going out, or a target date. */
data class Upcoming(
    val kind: Kind,
    val date: LocalDate,
    /** Amount in [currency] minor units; null when the item has no amount (e.g. a goal date). */
    val amountMinor: Long?,
    val currency: String?,
    val title: String,
    /** Id of the source row (debt, advance, work session, goal) for the screen to open. */
    val refId: Long,
) {
    enum class Kind { DEBT_TO_REPAY, DEBT_TO_COLLECT, ADVANCE_TO_REPAY, PLANNED_WORK, GOAL_DATE }

    val inflow: Boolean get() = kind == Kind.DEBT_TO_COLLECT || kind == Kind.PLANNED_WORK
}

data class BudgetUse(val budgetId: Long, val categoryId: Long, val limitMinor: Long, val spentMinor: Long)
data class GoalUse(val goalId: Long, val name: String, val targetBookMinor: Long, val allocatedBookMinor: Long, val targetDate: LocalDate?)
data class Receivable(val counterpartyId: Long, val name: String, val amountMinor: Long, val currency: String)

/** Everything the insight rules may look at. Category maps are categoryId → book minor spent. */
data class InsightInput(
    val today: LocalDate,
    val days: List<DayFlow>,
    val categoryThisPeriod: Map<Long, Long> = emptyMap(),
    val categoryLastPeriod: Map<Long, Long> = emptyMap(),
    val upcoming: List<Upcoming> = emptyList(),
    val budgets: List<BudgetUse> = emptyList(),
    val goals: List<GoalUse> = emptyList(),
    val uncollected: List<Receivable> = emptyList(),
    val availableCashMinor: Long? = null,
    val missingRates: Set<String> = emptySet(),
)

sealed interface Insight {
    /** Lower is more urgent. */
    val rank: Int

    /** Spending so far this month vs the same days of last month (≥ 10 % either way). */
    data class SpendingChange(val nowMinor: Long, val beforeMinor: Long, val percent: Int, val topCategoryId: Long?, val topCategoryDeltaMinor: Long) : Insight {
        override val rank get() = if (percent > 0) 30 else 60
    }

    /** Income of the last complete month vs the month before (≥ 10 % either way). */
    data class IncomeChange(val month: YearMonth, val nowMinor: Long, val beforeMinor: Long, val percent: Int) : Insight {
        override val rank get() = 50
    }

    /** Earned from an employer and not yet paid. */
    data class Uncollected(val receivable: Receivable) : Insight {
        override val rank get() = 40
    }

    /** Something due within the next [Insights.UPCOMING_DAYS] days. */
    data class DueSoon(val item: Upcoming, val daysLeft: Int) : Insight {
        override val rank get() = if (daysLeft <= 3) 10 else 20
    }

    data class BudgetOver(val use: BudgetUse) : Insight {
        override val rank get() = 15
    }

    /** At the current pace the budget will be exceeded by month end. */
    data class BudgetAtRisk(val use: BudgetUse, val projectedMinor: Long) : Insight {
        override val rank get() = 25
    }

    data class GoalProgress(val goal: GoalUse, val percent: Int) : Insight {
        override val rank get() = 70
    }

    data class CashBelowZero(val availableMinor: Long) : Insight {
        override val rank get() = 5
    }

    data class RatesMissing(val codes: Set<String>) : Insight {
        override val rank get() = 8
    }
}

object Insights {
    const val UPCOMING_DAYS = 14
    const val CHANGE_THRESHOLD_PERCENT = 10

    fun generate(input: InsightInput): List<Insight> {
        val out = mutableListOf<Insight>()
        val today = input.today

        input.availableCashMinor?.let { if (it < 0) out += Insight.CashBelowZero(it) }
        if (input.missingRates.isNotEmpty()) out += Insight.RatesMissing(input.missingRates)

        // Spending: this month 1..today vs last month 1..same day (capped at its length).
        val month = YearMonth.from(today)
        val last = month.minusMonths(1)
        val now = Flows.total(input.days, month.atDay(1), today).expenseMinor
        val before = Flows.total(input.days, last.atDay(1), last.atDay(minOf(today.dayOfMonth, last.lengthOfMonth()))).expenseMinor
        if (now > 0 && before > 0) {
            val pct = Flows.percentChange(before, now)
            if (pct != null && kotlin.math.abs(pct) >= CHANGE_THRESHOLD_PERCENT) {
                val deltas = (input.categoryThisPeriod.keys + input.categoryLastPeriod.keys).associateWith {
                    Money.subtract(input.categoryThisPeriod[it] ?: 0L, input.categoryLastPeriod[it] ?: 0L)
                }
                val top = if (pct > 0) deltas.maxByOrNull { it.value }?.takeIf { it.value > 0 } else deltas.minByOrNull { it.value }?.takeIf { it.value < 0 }
                out += Insight.SpendingChange(now, before, pct, top?.key, top?.value ?: 0L)
            }
        }

        // Income: last complete month vs the one before.
        val m1 = month.minusMonths(1)
        val m2 = month.minusMonths(2)
        val inc1 = Flows.total(input.days, m1.atDay(1), m1.atEndOfMonth()).incomeMinor
        val inc2 = Flows.total(input.days, m2.atDay(1), m2.atEndOfMonth()).incomeMinor
        if (inc1 > 0 && inc2 > 0) {
            val pct = Flows.percentChange(inc2, inc1)
            if (pct != null && kotlin.math.abs(pct) >= CHANGE_THRESHOLD_PERCENT) out += Insight.IncomeChange(m1, inc1, inc2, pct)
        }

        input.uncollected.filter { it.amountMinor > 0 }.forEach { out += Insight.Uncollected(it) }

        input.upcoming.forEach { u ->
            val days = ChronoUnit.DAYS.between(today, u.date).toInt()
            if (days in 0..UPCOMING_DAYS && u.kind != Upcoming.Kind.PLANNED_WORK) out += Insight.DueSoon(u, days)
        }

        input.budgets.forEach { b ->
            if (b.limitMinor <= 0) return@forEach
            if (b.spentMinor > b.limitMinor) {
                out += Insight.BudgetOver(b)
            } else {
                val p = Flows.projectedMonthSpend(b.spentMinor, today)
                if (p != null && p > b.limitMinor) out += Insight.BudgetAtRisk(b, p)
            }
        }

        input.goals.filter { it.targetBookMinor > 0 && it.allocatedBookMinor > 0 }
            .map { it to (Flows.percentChange(it.targetBookMinor, it.allocatedBookMinor)?.plus(100) ?: 0) }
            .maxByOrNull { it.second }
            ?.let { (g, pct) -> out += Insight.GoalProgress(g, pct.coerceAtMost(100)) }

        return out.sortedBy { it.rank }
    }
}

/** What the next [days] days look like if everything recorded as expected happens. */
data class Outlook(
    val availableNowMinor: Long,
    val expectedInMinor: Long,
    val dueOutMinor: Long,
    val items: List<Upcoming>,
    /** Items whose currency differs from the book and has no rate; they are listed but not summed. */
    val unconverted: List<Upcoming>,
) {
    val projectedMinor: Long get() = Money.subtract(Money.add(availableNowMinor, expectedInMinor), dueOutMinor)
}

object OutlookCalculator {
    /** [toBook] converts an item's amount to the book currency, or returns null when no rate exists. */
    fun outlook(availableNowMinor: Long, upcoming: List<Upcoming>, today: LocalDate, days: Int, toBook: (Long, String) -> Long?): Outlook {
        val window = upcoming.filter { !it.date.isBefore(today) && !it.date.isAfter(today.plusDays(days.toLong())) && it.amountMinor != null }
            .sortedBy { it.date }
        var inflow = 0L
        var outflow = 0L
        val unconverted = mutableListOf<Upcoming>()
        for (u in window) {
            val v = toBook(u.amountMinor!!, u.currency!!)
            if (v == null) {
                unconverted += u
                continue
            }
            if (u.inflow) inflow = Money.add(inflow, v) else outflow = Money.add(outflow, v)
        }
        return Outlook(availableNowMinor, inflow, outflow, window, unconverted)
    }
}
