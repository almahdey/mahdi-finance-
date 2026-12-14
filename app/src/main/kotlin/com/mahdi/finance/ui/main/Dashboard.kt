package com.mahdi.finance.ui.main

import com.mahdi.finance.data.db.AccountDayRow
import com.mahdi.finance.data.db.BudgetEntity
import com.mahdi.finance.data.db.DayNetRow
import com.mahdi.finance.data.db.DebtEntity
import com.mahdi.finance.data.db.GoalEntity
import com.mahdi.finance.data.db.WorkSessionEntity
import com.mahdi.finance.ledger.BudgetUse
import com.mahdi.finance.ledger.DayFlow
import com.mahdi.finance.ledger.GoalUse
import com.mahdi.finance.ledger.Insight
import com.mahdi.finance.ledger.InsightInput
import com.mahdi.finance.ledger.Insights
import com.mahdi.finance.ledger.Outlook
import com.mahdi.finance.ledger.OutlookCalculator
import com.mahdi.finance.ledger.Receivable
import com.mahdi.finance.ledger.Upcoming
import com.mahdi.finance.money.Money
import java.time.LocalDate
import java.time.YearMonth

/** A point of the net-worth trajectory: month end (or today for the last point). */
data class TrajectoryPoint(val date: LocalDate, val minor: Long)

/** Projection of the trajectory at the pace of the recorded months (an estimate, labelled so). */
data class Projection(val date: LocalDate, val minor: Long, val lowMinor: Long, val highMinor: Long)

/** A debt or advance as the plain-language screens need it. */
data class Obligation(
    val kind: Upcoming.Kind,
    val refId: Long,
    val counterpartyId: Long,
    val name: String,
    val outstandingMinor: Long,
    val currency: String,
    val due: LocalDate?,
)

/**
 * Everything Home, Planning and Wealth read, built in one pass from ledger state. Pure: no
 * database access, no clock (today is passed in), so it can be reasoned about and tested.
 */
data class Dashboard(
    val today: LocalDate,
    val days: List<DayFlow>,
    val categoryMonth: Map<Long, Long>,
    val categoryLastMonth: Map<Long, Long>,
    val trajectory: List<TrajectoryPoint>,
    val projection: Projection?,
    val monthChangeMinor: Long?,
    val monthChangePercent: Double?,
    val obligations: List<Obligation>,
    val upcoming: List<Upcoming>,
    val outlook: Outlook,
    val budgets: List<BudgetUse>,
    val goals: List<GoalUse>,
    val uncollected: List<Receivable>,
    val insights: List<Insight>,
) {
    companion object {
        const val HORIZON_DAYS = 30

        fun build(
            ui: LedgerUi,
            pnlRows: List<AccountDayRow>,
            netRows: List<DayNetRow>,
            debts: List<DebtEntity>,
            sessions: List<WorkSessionEntity>,
            goals: List<GoalEntity>,
            budgets: List<BudgetEntity>,
            today: LocalDate,
        ): Dashboard {
            val book = ui.book.code
            fun toBook(minor: Long, ccy: String): Long? =
                if (ccy == book) minor else ui.rateMap[ccy]?.let { Money.convert(minor, ui.unit(ccy), ui.book, it) }

            // ---- Daily flows and category maps (income credit-positive, expense debit-positive).
            val byDay = HashMap<String, LongArray>()
            val catMonth = HashMap<Long, Long>()
            val catLast = HashMap<Long, Long>()
            val month = YearMonth.from(today)
            val last = month.minusMonths(1)
            val lastCut = last.atDay(minOf(today.dayOfMonth, last.lengthOfMonth()))
            for (r in pnlRows) {
                val a = ui.byId[r.accountId] ?: continue
                val d = runCatching { LocalDate.parse(r.day) }.getOrNull() ?: continue
                val arr = byDay.getOrPut(r.day) { LongArray(2) }
                if (a.type == "INCOME") arr[0] = Money.subtract(arr[0], r.book)
                else if (a.type == "EXPENSE") {
                    arr[1] = Money.add(arr[1], r.book)
                    if (!d.isBefore(month.atDay(1)) && !d.isAfter(today)) catMonth[a.id] = Money.add(catMonth[a.id] ?: 0L, r.book)
                    if (!d.isBefore(last.atDay(1)) && !d.isAfter(lastCut)) catLast[a.id] = Money.add(catLast[a.id] ?: 0L, r.book)
                }
            }
            val days = byDay.mapNotNull { (k, v) -> runCatching { DayFlow(LocalDate.parse(k), v[0], v[1]) }.getOrNull() }.sortedBy { it.date }

            // ---- Trajectory: net worth at each month end (recorded values), today at current value.
            val net = netRows.mapNotNull { r -> runCatching { LocalDate.parse(r.day) to r.book }.getOrNull() }.sortedBy { it.first }
            val trajectory = mutableListOf<TrajectoryPoint>()
            if (net.isNotEmpty()) {
                val first = YearMonth.from(net.first().first)
                val start = maxOf(first, month.minusMonths(6))
                var ym = start
                var i = 0
                var run = 0L
                // Sum everything before the first plotted month.
                while (i < net.size && net[i].first.isBefore(start.atDay(1))) { run = Money.add(run, net[i].second); i++ }
                while (ym.isBefore(month)) {
                    val end = ym.atEndOfMonth()
                    while (i < net.size && !net[i].first.isAfter(end)) { run = Money.add(run, net[i].second); i++ }
                    trajectory += TrajectoryPoint(end, run)
                    ym = ym.plusMonths(1)
                }
                trajectory += TrajectoryPoint(today, ui.netWorth.marketMinor)
            }
            val prevEnd = trajectory.getOrNull(trajectory.size - 2)
            val change = if (trajectory.size >= 2 && prevEnd != null) Money.subtract(trajectory.last().minor, prevEnd.minor) else null
            val pct = if (change != null && prevEnd != null && prevEnd.minor > 0) change.toDouble() * 100.0 / prevEnd.minor.toDouble() else null

            // Projection three months ahead at the average monthly pace; cone from the slowest and fastest month.
            val projection = if (trajectory.size >= 4) {
                val steps = trajectory.zipWithNext { a, b -> b.minor - a.minor }
                val avg = (trajectory.last().minor - trajectory.first().minor) / (trajectory.size - 1)
                val now = trajectory.last().minor
                Projection(today.plusMonths(3), now + 3 * avg, now + 3 * steps.min(), now + 3 * steps.max())
            } else null

            // ---- Obligations and upcoming.
            val obligations = mutableListOf<Obligation>()
            debts.groupBy { it.accountId }.forEach { (accId, list) ->
                val bal = ui.balance(accId).amountMinor
                val borrowed = list.first().direction == "BORROWED"
                var left = if (borrowed) -bal else bal
                // Repayments settle the oldest first, so what is left belongs to the newest debts.
                list.sortedByDescending { it.startDate }.forEach { d ->
                    if (left <= 0) return@forEach
                    val o = minOf(left, d.principalMinor)
                    left -= o
                    obligations += Obligation(
                        if (borrowed) Upcoming.Kind.DEBT_TO_REPAY else Upcoming.Kind.DEBT_TO_COLLECT, d.id, d.counterpartyId,
                        ui.counterparties.firstOrNull { it.id == d.counterpartyId }?.name.orEmpty(), o, d.currencyCode,
                        d.dueDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
                    )
                }
            }
            val cashAdv = ui.advances.filter { it.settlementMethod == "REPAY_CASH" }.groupBy { it.counterpartyId }
            cashAdv.forEach { (cp, list) ->
                val acc = ui.accounts.firstOrNull { it.counterpartyId == cp && it.subtype == "ADVANCE_LIABILITY" && it.currencyCode == list.first().currencyCode } ?: return@forEach
                val owed = -ui.balance(acc.id).amountMinor
                if (owed <= 0) return@forEach
                val due = list.mapNotNull { a -> a.expectedSettlementDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() } }.minOrNull()
                obligations += Obligation(Upcoming.Kind.ADVANCE_TO_REPAY, list.first().id, cp, ui.counterparties.firstOrNull { it.id == cp }?.name.orEmpty(), owed, acc.currencyCode ?: book, due)
            }
            val upcoming = mutableListOf<Upcoming>()
            obligations.filter { it.due != null }.forEach { o -> upcoming += Upcoming(o.kind, o.due!!, o.outstandingMinor, o.currency, o.name, o.refId) }
            sessions.filter { it.status == "PLANNED" }.forEach { s ->
                val d = runCatching { LocalDate.parse(s.workDate) }.getOrNull() ?: return@forEach
                if (!d.isBefore(today)) upcoming += Upcoming(Upcoming.Kind.PLANNED_WORK, d, s.grossMinor, s.currencyCode, ui.counterparties.firstOrNull { it.id == s.counterpartyId }?.name.orEmpty(), s.id)
            }
            val allocByGoal = ui.allocations.filter { it.goalId != null }.groupBy { it.goalId!! }
            val goalUses = goals.filter { it.status == "ACTIVE" }.map { g ->
                val allocated = allocByGoal[g.id].orEmpty().fold(0L) { acc, a -> Money.add(acc, toBook(a.amountMinor, a.currencyCode) ?: 0L) }
                val date = g.targetDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
                if (date != null && !date.isBefore(today)) upcoming += Upcoming(Upcoming.Kind.GOAL_DATE, date, null, null, g.name, g.id)
                GoalUse(g.id, g.name, toBook(g.targetMinor, g.currencyCode) ?: g.targetMinor, allocated, date)
            }
            upcoming.sortBy { it.date }
            // The cash path only carries movements with a real cash date (debts and cash advances).
            val cashItems = upcoming.filter { it.kind == Upcoming.Kind.DEBT_TO_REPAY || it.kind == Upcoming.Kind.DEBT_TO_COLLECT || it.kind == Upcoming.Kind.ADVANCE_TO_REPAY }
            val available = ui.availableCash.availableMinor
            val outlook = OutlookCalculator.outlook(available, cashItems, today, HORIZON_DAYS, ::toBook)

            // ---- Budgets (this month, book currency).
            val budgetUses = budgets.filter { it.active }.map { b -> BudgetUse(b.id, b.expenseAccountId, b.limitMinor, catMonth[b.expenseAccountId] ?: 0L) }

            // ---- Earned and not yet paid, per employer.
            val uncollected = ui.accounts.filter { it.subtype == "RECEIVABLE_EMPLOYMENT" }.mapNotNull { a ->
                val v = ui.balance(a.id).amountMinor
                if (v <= 0) null else Receivable(a.counterpartyId ?: 0L, ui.counterparties.firstOrNull { it.id == a.counterpartyId }?.name.orEmpty(), v, a.currencyCode ?: book)
            }

            val insights = Insights.generate(
                InsightInput(
                    today = today,
                    days = days,
                    categoryThisPeriod = catMonth,
                    categoryLastPeriod = catLast,
                    upcoming = upcoming,
                    budgets = budgetUses,
                    goals = goalUses,
                    uncollected = uncollected,
                    availableCashMinor = available,
                    missingRates = ui.netWorth.missingRates + ui.availableCash.missingRates,
                ),
            )

            return Dashboard(
                today, days, catMonth, catLast, trajectory, projection, change, pct, obligations, upcoming, outlook,
                budgetUses, goalUses, uncollected, insights,
            )
        }
    }
}
