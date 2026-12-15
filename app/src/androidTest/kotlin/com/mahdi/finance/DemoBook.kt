package com.mahdi.finance

import com.mahdi.finance.data.DebtForm
import com.mahdi.finance.data.ExchangeForm
import com.mahdi.finance.data.ExpenseForm
import com.mahdi.finance.data.IncomeForm
import com.mahdi.finance.data.InvestForm
import com.mahdi.finance.data.LedgerService
import com.mahdi.finance.data.OpeningForm
import com.mahdi.finance.data.TransferForm
import com.mahdi.finance.data.WagePaymentForm
import com.mahdi.finance.data.WorkForm
import com.mahdi.finance.data.db.MahdiDatabase
import com.mahdi.finance.ledger.AccountType
import com.mahdi.finance.ledger.ChartOfAccounts.Template
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import kotlin.random.Random

/**
 * A realistic six-month book for screenshots and UI checks: wages from hourly work, rent, groceries,
 * transport, a loan, investments with recorded prices, goals and budgets. Everything is posted
 * through [LedgerService], exactly as the forms would. Dates are relative to [today], so the book
 * always looks current. Idempotent.
 */
object DemoBook {
    suspend fun seed(s: LedgerService, db: MahdiDatabase, today: LocalDate = LocalDate.now()) {
        if (db.ref().setting("demo_seeded") != null) return
        val rnd = Random(7)
        val start = YearMonth.from(today).minusMonths(5).atDay(1)
        fun d(x: LocalDate) = x.toString()
        suspend fun code(c: String) = db.accounts().allNow().first { it.code == c }.id

        val cash = db.accounts().allNow().first { it.code.startsWith("1110-") }.id
        s.renameAccount(cash, "Cash", "نقد")
        s.create(OpeningForm(cash, 1_250_000, null, d(start), null))
        val bank = s.createAccount(Template.BANK, "Main", "IQD", 0, null)
        s.renameAccount(bank, "Main bank", "المصرف الرئيسي")
        s.create(OpeningForm(bank, 9_400_000, null, d(start), null))
        val wallet = s.createAccount(Template.WALLET, "Wallet", "IQD", 0, null)
        s.renameAccount(wallet, "Mobile wallet", "المحفظة الإلكترونية")
        s.create(OpeningForm(wallet, 180_000, null, d(start), null))
        s.saveRate("USD", "1310", d(start))
        val usd = s.createAccount(Template.CASH, "USD", "USD", 0, null)
        s.renameAccount(usd, "Dollars", "دولار نقداً")
        s.create(OpeningForm(usd, 250_000, "1310", d(start), null))

        listOf(
            Triple("Land plot", "قطعة أرض", 25_000_000L) to "LAND",
            Triple("Gold", "ذهب", 4_600_000L) to "GOLD",
            Triple("Car", "السيارة", 11_500_000L) to "VEHICLE",
        ).forEach { (t, kind) ->
            val id = s.createAccount(Template.FIXED_ASSET, t.first, "IQD", 0, null)
            s.renameAccount(id, t.first, t.second)
            s.create(OpeningForm(id, t.third, null, d(start), null))
            s.setSetting("wealth_kind.$id", kind)
        }

        val restaurants = s.createCategory(AccountType.EXPENSE, "Restaurants", "مطاعم")
        val rent = code("5100"); val utilities = code("5200"); val food = code("5300"); val transport = code("5400")
        val health = code("5500"); val family = code("5700"); val religious = code("5750"); val personal = code("5800")
        val leisure = code("5850"); val freelance = code("4200")

        val emp = s.createCounterparty("شركة البصرة الهندسية", "EMPLOYER", 12_000, "IQD")
        val ali = s.createCounterparty("علي", "PERSON", null, "IQD")
        val hussein = s.createCounterparty("حسين", "PERSON", null, "IQD")

        var accrued = 0L
        var paid = 0L
        val accruedAtMonthEnd = mutableMapOf<YearMonth, Long>()
        var day = start
        while (!day.isAfter(today)) {
            val dom = day.dayOfMonth
            val thisMonth = YearMonth.from(day) == YearMonth.from(today)
            if (day.dayOfWeek == DayOfWeek.SUNDAY || day.dayOfWeek == DayOfWeek.TUESDAY || day.dayOfWeek == DayOfWeek.THURSDAY) {
                val minutes = 360L + 30L * rnd.nextInt(0, 3)
                s.create(WorkForm(emp, minutes, 12_000, "IQD", date = d(day)))
                accrued += minutes * 12_000 / 60
            }
            if (dom == 10) {
                val due = (accruedAtMonthEnd[YearMonth.from(day).minusMonths(1)] ?: 0L) - paid
                if (due > 0) {
                    s.create(WagePaymentForm(emp, bank, due, 0, null, null, d(day), "راتب الشهر"))
                    paid += due
                }
            }
            if (dom == 1) s.create(ExpenseForm(rent, bank, 450_000, null, d(day), "إيجار الشقة"))
            if (dom == 3) s.create(TransferForm(bank, cash, 900_000, 0, null, d(day), null))
            if (dom == 4) s.create(TransferForm(bank, wallet, 75_000, 0, null, d(day), "شحن المحفظة"))
            if (dom == 5) s.create(ExpenseForm(utilities, cash, 85_000L + 5_000L * rnd.nextInt(0, 7), null, d(day), "كهرباء ومولدة"))
            if (dom == 15) s.create(ExpenseForm(family, cash, 150_000, null, d(day), null))
            val groceryChance = if (thisMonth) 0.42 else 0.24
            if (rnd.nextDouble() < groceryChance) s.create(ExpenseForm(food, cash, 5_000L * rnd.nextInt(7, 19), null, d(day), "سوبرماركت"))
            if (rnd.nextDouble() < 0.13) s.create(ExpenseForm(transport, cash, 5_000L * rnd.nextInt(5, 9), null, d(day), "وقود"))
            if (rnd.nextDouble() < 0.1) s.create(ExpenseForm(restaurants, if (rnd.nextBoolean()) wallet else cash, 1_000L * rnd.nextInt(18, 46), null, d(day), "مطعم"))
            if (dom == 20 && YearMonth.from(day).monthValue % 2 == 0) s.create(ExpenseForm(health, cash, 10_000L * rnd.nextInt(6, 15), null, d(day), "صيدلية"))
            if (dom == 22 && YearMonth.from(day).monthValue % 2 == 1) s.create(ExpenseForm(religious, bank, 75_000, null, d(day), null))
            if (dom == 18) s.create(ExpenseForm(personal, cash, 10_000L * rnd.nextInt(4, 12), null, d(day), "ملابس"))
            if (dom == 12 && YearMonth.from(day) == YearMonth.from(today).minusMonths(2)) s.create(ExpenseForm(leisure, bank, 260_000, null, d(day), "رحلة"))
            if (dom == 25 && YearMonth.from(day).monthValue % 3 == 0) s.create(IncomeForm(freelance, cash, 50_000L * rnd.nextInt(7, 13), null, d(day), "تصميم مخطط"))
            if (day == day.withDayOfMonth(day.lengthOfMonth())) accruedAtMonthEnd[YearMonth.from(day)] = accrued
            day = day.plusDays(1)
        }

        val m1 = YearMonth.from(today).minusMonths(1)
        s.create(ExchangeForm(usd, 30_000, cash, 393_000, null, d(m1.atDay(8)), "تصريف"))
        s.create(DebtForm("BORROW", ali, cash, 500_000, 0, "IQD", null, d(today.plusDays(10)), d(today.minusDays(18)), null))
        s.create(DebtForm("LEND", hussein, cash, 300_000, 0, "IQD", null, d(today.plusDays(40)), d(m1.atDay(12)), null))

        val fund = s.createAsset("EQF", "Equity index fund", "FUND", 4, "USD")
        s.create(InvestForm("BUY", fund, usd, "8", 104_000, "1310", d(start.plusDays(20)), null))
        s.recordPrice(fund, "134.20")
        val btc = s.createAsset("BTC", "Bitcoin", "DIGITAL", 8, "USD")
        s.create(InvestForm("BUY", btc, usd, "0.005", 45_000, "1310", d(m1.atDay(3)), null))
        s.recordPrice(btc, "96500")

        val hajj = s.createGoal("صندوق الحج", 5_000_000, "IQD", d(today.plusMonths(10)))
        s.allocate(hajj, null, bank, 3_100_000)
        val car = s.createGoal("سيارة جديدة", 15_000_000, "IQD", null)
        s.allocate(car, null, bank, 1_500_000)
        s.setBudget(food, 600_000)
        s.setBudget(restaurants, 150_000)
        s.setBudget(transport, 180_000)
        s.planSession(emp, d(today.plusDays(2)), 360, 12_000, "IQD", null)
        s.planSession(emp, d(today.plusDays(5)), 420, 12_000, "IQD", null)
        s.setSetting("demo_seeded", "1")
    }
}
