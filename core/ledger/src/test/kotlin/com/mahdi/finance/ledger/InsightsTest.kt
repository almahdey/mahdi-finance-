package com.mahdi.finance.ledger

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.time.YearMonth

class InsightsTest {
    private val today = LocalDate.of(2026, 12, 14)
    private fun d(m: Int, day: Int) = LocalDate.of(2026, m, day)

    @Test
    fun nothingRecordedMeansNoInsights() {
        assertEquals(emptyList<Insight>(), Insights.generate(InsightInput(today, emptyList())))
    }

    @Test
    fun spendingComparesTheSameDaysOfLastMonth() {
        val days = listOf(
            DayFlow(d(11, 3), 0, 500_000),
            DayFlow(d(11, 20), 0, 9_000_000), // after the 14th: not part of the comparison
            DayFlow(d(12, 2), 0, 650_000),
        )
        val i = Insights.generate(InsightInput(today, days, categoryThisPeriod = mapOf(7L to 400_000, 8L to 250_000), categoryLastPeriod = mapOf(7L to 200_000, 8L to 300_000)))
        val s = i.filterIsInstance<Insight.SpendingChange>().single()
        assertEquals(650_000, s.nowMinor)
        assertEquals(500_000, s.beforeMinor)
        assertEquals(30, s.percent)
        assertEquals(7L, s.topCategoryId)
        assertEquals(200_000, s.topCategoryDeltaMinor)
    }

    @Test
    fun smallChangesAreNotReported() {
        val days = listOf(DayFlow(d(11, 3), 0, 1_000_000), DayFlow(d(12, 3), 0, 1_050_000))
        assertTrue(Insights.generate(InsightInput(today, days)).none { it is Insight.SpendingChange })
    }

    @Test
    fun incomeUsesCompleteMonths() {
        val days = listOf(DayFlow(d(10, 25), 1_000_000, 0), DayFlow(d(11, 25), 1_250_000, 0), DayFlow(d(12, 1), 5_000_000, 0))
        val inc = Insights.generate(InsightInput(today, days)).filterIsInstance<Insight.IncomeChange>().single()
        assertEquals(YearMonth.of(2026, 11), inc.month)
        assertEquals(25, inc.percent)
    }

    @Test
    fun dueItemsWithinTwoWeeksOnlyAndUrgentFirst() {
        val up = listOf(
            Upcoming(Upcoming.Kind.DEBT_TO_REPAY, today.plusDays(2), 500_000, "IQD", "Ali", 1),
            Upcoming(Upcoming.Kind.DEBT_TO_REPAY, today.plusDays(20), 100_000, "IQD", "Later", 2),
            Upcoming(Upcoming.Kind.PLANNED_WORK, today.plusDays(1), 80_000, "IQD", "Shift", 3),
        )
        val i = Insights.generate(InsightInput(today, emptyList(), upcoming = up, availableCashMinor = -5))
        assertTrue(i.first() is Insight.CashBelowZero)
        val due = i.filterIsInstance<Insight.DueSoon>()
        assertEquals(listOf(1L), due.map { it.item.refId })
        assertEquals(2, due.single().daysLeft)
    }

    @Test
    fun budgetsOverAndAtRisk() {
        val over = BudgetUse(1, 10, 100_000, 120_000)
        val risk = BudgetUse(2, 11, 100_000, 60_000) // 60k by the 14th → 133k by the 31st
        val fine = BudgetUse(3, 12, 100_000, 20_000)
        val i = Insights.generate(InsightInput(today, emptyList(), budgets = listOf(over, risk, fine)))
        assertEquals(listOf(1L), i.filterIsInstance<Insight.BudgetOver>().map { it.use.budgetId })
        val r = i.filterIsInstance<Insight.BudgetAtRisk>().single()
        assertEquals(2L, r.use.budgetId)
        assertEquals(132_857, r.projectedMinor)
    }

    @Test
    fun projectionNeedsAWeekOfData() {
        assertNull(Flows.projectedMonthSpend(10_000, d(12, 6)))
        assertEquals(31_000, Flows.projectedMonthSpend(7_000, d(12, 7)))
    }

    @Test
    fun bucketsCoverTheRangeAndKeepGaps() {
        val days = listOf(DayFlow(d(12, 1), 10, 0), DayFlow(d(12, 9), 0, 5))
        val b = Flows.buckets(days, d(12, 1), d(12, 14), Granularity.WEEK)
        assertEquals(2, b.size)
        assertEquals(d(12, 8), b[1].start)
        assertEquals(d(12, 14), b[1].end)
        assertEquals(10, b[0].incomeMinor)
        assertEquals(5, b[1].expenseMinor)
        val m = Flows.buckets(days, d(10, 15), d(12, 14), Granularity.MONTH)
        assertEquals(listOf(d(10, 15), d(11, 1), d(12, 1)), m.map { it.start })
    }

    @Test
    fun outlookSumsConvertibleItemsOnly() {
        val up = listOf(
            Upcoming(Upcoming.Kind.PLANNED_WORK, today.plusDays(3), 300_000, "IQD", "Shift", 1),
            Upcoming(Upcoming.Kind.DEBT_TO_REPAY, today.plusDays(5), 100_000, "IQD", "Ali", 2),
            Upcoming(Upcoming.Kind.DEBT_TO_REPAY, today.plusDays(6), 50_00, "EUR", "No rate", 3),
            Upcoming(Upcoming.Kind.DEBT_TO_REPAY, today.plusDays(60), 1, "IQD", "Outside", 4),
        )
        val o = OutlookCalculator.outlook(1_000_000, up, today, 30) { m, c -> if (c == "IQD") m else null }
        assertEquals(300_000, o.expectedInMinor)
        assertEquals(100_000, o.dueOutMinor)
        assertEquals(1_200_000, o.projectedMinor)
        assertEquals(listOf(3L), o.unconverted.map { it.refId })
        assertEquals(3, o.items.size)
    }

    @Test
    fun goalProgressPicksTheMostAdvancedGoal() {
        val g = listOf(GoalUse(1, "Hajj", 1_000_000, 620_000, null), GoalUse(2, "Car", 10_000_000, 100_000, null))
        val p = Insights.generate(InsightInput(today, emptyList(), goals = g)).filterIsInstance<Insight.GoalProgress>().single()
        assertEquals(1L, p.goal.goalId)
        assertEquals(62, p.percent)
    }
}
