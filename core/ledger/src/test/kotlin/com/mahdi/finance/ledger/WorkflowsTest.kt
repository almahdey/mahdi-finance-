package com.mahdi.finance.ledger

import com.mahdi.finance.ledger.ChartOfAccounts.Template
import com.mahdi.finance.money.CurrencyUnit
import com.mahdi.finance.money.Rate
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.time.LocalDate
import kotlin.random.Random

class WorkflowsTest {
    private val d = LocalDate.of(2026, 4, 1)
    private fun r(s: String) = Rate.parse(s)

    private fun ledger() = InMemoryLedger()

    private fun assertInvariants(l: InMemoryLedger) {
        assertEquals(0L, l.trialBalance(), "INV-03")
        val assets = l.bookTotal(AccountType.ASSET)
        val liabilities = -l.bookTotal(AccountType.LIABILITY)
        val equity = -l.bookTotal(AccountType.EQUITY)
        val income = -l.bookTotal(AccountType.INCOME)
        val expense = l.bookTotal(AccountType.EXPENSE)
        assertEquals(assets - liabilities, equity + income - expense, "INV-04")
    }

    @Test
    fun advanceScenarioOneMonthEmployerA() {
        val l = ledger()
        val w = Workflows(l)
        val cash = l.leaf(Template.CASH, "IQD", "IQD")
        val bank = l.leaf(Template.BANK, "A", "IQD")
        val recv = l.leaf(Template.EMPLOYMENT_RECEIVABLE, "A", "IQD", 1)
        val adv = l.leaf(Template.ADVANCE_LIABILITY, "A", "IQD", 1)
        val wage = l.leaf(Template.WAGE_INCOME, "A", null, 1)

        l.post(w.advanceReceipt(cash, adv, 300_000, null, d, "advance"))
        // INV-ADV: no income, net worth unchanged.
        assertEquals(0L, l.bookTotal(AccountType.INCOME))
        assertEquals(0L, PositionCalculator.netWorth(l.positions(), CurrencyUnit.IQD, emptyMap()).bookMinor)

        repeat(5) { l.post(w.workAccrual(recv, wage, w.wageGross(8 * 60, 25_000), null, d.plusDays(1L + it), "session")) }
        val bridge = PositionCalculator.advanceBridge(l.balance(adv.id), l.balance(recv.id))
        assertEquals(AdvanceBridge.Status.COVERED, bridge.status)
        assertEquals(300_000L, bridge.covered)

        l.post(w.wageSettlement(recv, bank, 700_000, adv, 300_000, null, null, d.plusDays(9), "net pay"))
        assertEquals(1_000_000L, -l.balance(wage.id).bookMinor)
        assertEquals(0L, l.balance(recv.id).amountMinor)
        assertEquals(0L, l.balance(adv.id).amountMinor)
        assertEquals(1_000_000L, l.balance(cash.id).amountMinor + l.balance(bank.id).amountMinor)
        assertEquals(1_000_000L, PositionCalculator.netWorth(l.positions(), CurrencyUnit.IQD, emptyMap()).bookMinor)
        assertInvariants(l)
    }

    @Test
    fun overpaymentIsNeverIncomeByDefault() {
        val l = ledger()
        val w = Workflows(l)
        val bank = l.leaf(Template.BANK, "A", "IQD")
        val recv = l.leaf(Template.EMPLOYMENT_RECEIVABLE, "A", "IQD", 1)
        val adv = l.leaf(Template.ADVANCE_LIABILITY, "A", "IQD", 1)
        val wage = l.leaf(Template.WAGE_INCOME, "A", null, 1)
        l.post(w.workAccrual(recv, wage, 200_000, null, d, "s"))
        val e = assertThrows<LedgerException> { w.wageSettlement(recv, bank, 250_000, adv, 0, null, null, d, "p") }
        assertEquals(LedgerError.OVERPAYMENT_UNCLASSIFIED, e.code)
        l.post(w.wageSettlement(recv, bank, 250_000, adv, 0, Workflows.ExcessTreatment.ADVANCE, null, d, "p"))
        assertEquals(-50_000L, l.balance(adv.id).amountMinor)
        assertEquals(200_000L, -l.balance(wage.id).bookMinor)
        assertInvariants(l)
    }

    @Test
    fun doubleRecognitionGuard() {
        val l = ledger()
        val recv = l.leaf(Template.EMPLOYMENT_RECEIVABLE, "A", "IQD", 7)
        val wage = l.leaf(Template.WAGE_INCOME, "A", null, 7)
        val bank = l.leaf(Template.BANK, "A", "IQD")
        val guard = PostingValidator.DoubleCountGuard { id -> l.balance(recv.id).amountMinor > 0 && id == 7L }
        val w = Workflows(l, guard)
        l.post(w.workAccrual(recv, wage, 100_000, null, d, "s"))
        val e = assertThrows<LedgerException> { w.income(bank, wage, 100_000, null, d, "salary again") }
        assertEquals(LedgerError.POSSIBLE_DOUBLE_RECOGNITION, e.code)
    }

    @Test
    fun investmentSaleRealizedGainW10() {
        val l = ledger()
        val w = Workflows(l)
        val bankUsd = l.leaf(Template.BANK, "USD", "USD")
        val fund = l.leaf(Template.INVESTMENT, "F", "USD")
        l.post(w.openingBalance(bankUsd, 100_000, r("1310"), d, "open")) // USD 1,000.00 @1310
        val buy1 = l.post(w.investBuy(fund, bankUsd, 12_600, r("1310"), d, "lot 1"))
        assertEquals(165_060L, buy1.lines.first { it.accountId == fund.id }.bookAmountMinor)
        // Sale per W-10: carrying value relieved USD 196.50 / 258,120 (lot engine output).
        l.post(w.openingBalance(fund, 14_100, r("1320"), d, "lot 2 stand-in")) // book 186,120
        val sale = l.post(w.investSell(fund, bankUsd, 22_400, 19_650, 258_120, r("1315"), d, "sell 15"))
        val gain = sale.lines.first { l.account(it.accountId).code == ChartOfAccounts.REALIZED_GAIN }
        assertEquals(36_440L, gain.bookAmountMinor)
        assertEquals(294_560L, sale.lines.first { it.accountId == bankUsd.id }.bookAmountMinor)
        assertEquals(93_060L, l.balance(fund.id).bookMinor)
        assertInvariants(l)
    }

    @Test
    fun receivableSettledAtDifferentRateW15() {
        val l = ledger()
        val w = Workflows(l)
        val recv = l.leaf(Template.EMPLOYMENT_RECEIVABLE, "B", "USD", 2)
        val wage = l.leaf(Template.WAGE_INCOME, "B", null, 2)
        val bank = l.leaf(Template.BANK, "USD", "USD")
        l.post(w.workAccrual(recv, wage, 50_000, r("1310"), d, "accrual"))
        assertEquals(655_000L, l.balance(recv.id).bookMinor)
        val pay = l.post(w.wageSettlement(recv, bank, 50_000, null, 0, null, r("1320"), d, "paid"))
        val gain = pay.lines.single { l.account(it.accountId).code == ChartOfAccounts.FX_GAIN }
        assertEquals(5_000L, gain.bookAmountMinor)
        assertEquals(660_000L, l.balance(bank.id).bookMinor)
        assertEquals(Balance(0, 0), l.balance(recv.id))
        assertInvariants(l)
    }

    @Test
    fun exchangeUsdToEurRealizesLossW14() {
        val l = ledger()
        val w = Workflows(l)
        val usd = l.leaf(Template.BANK, "USD", "USD")
        val eur = l.leaf(Template.CASH, "EUR", "EUR")
        l.post(w.openingBalance(usd, 50_000, r("1315"), d, "open"))
        assertEquals(657_500L, l.balance(usd.id).bookMinor)
        val e = l.post(w.exchange(usd, 50_000, eur, 46_000, r("1420"), null, d, "USD→EUR"))
        assertEquals(653_200L, l.balance(eur.id).bookMinor)
        assertEquals(4_300L, e.lines.single { l.account(it.accountId).code == ChartOfAccounts.FX_LOSS }.bookAmountMinor)
        assertEquals(Balance(0, 0), l.balance(usd.id))
        assertInvariants(l)
    }

    @Test
    fun buyUsdWithDinarsHasNoGainOrLoss() {
        val l = ledger()
        val w = Workflows(l)
        val iqd = l.leaf(Template.CASH, "IQD", "IQD")
        val usd = l.leaf(Template.CASH, "USD", "USD")
        l.post(w.openingBalance(iqd, 2_000_000, null, d, "open"))
        val e = l.post(w.exchange(iqd, 1_320_000, usd, 100_000, null, null, d, "buy USD"))
        assertEquals(2, e.lines.size)
        assertEquals(1_320_000L, l.balance(usd.id).bookMinor)
        assertInvariants(l)
    }

    @Test
    fun sameCurrencyTransferMovesCarryingValueWithoutFx() {
        val l = ledger()
        val w = Workflows(l)
        val a = l.leaf(Template.CASH, "USD", "USD")
        val b = l.leaf(Template.BANK, "USD", "USD")
        l.post(w.openingBalance(a, 100_000, r("1320"), d, "in 1"))
        l.post(w.openingBalance(a, 100_000, r("1300"), d, "in 2"))
        val t = l.post(w.transfer(a, b, 30_000, 0, null, d, "move"))
        assertEquals(2, t.lines.size)
        assertEquals(393_000L, l.balance(b.id).bookMinor)
        assertEquals(2_620_000L - 393_000L, l.balance(a.id).bookMinor)
        assertInvariants(l)
    }

    @Test
    fun foreignExpenseRelievesAverageBookAndPostsFx() {
        val l = ledger()
        val w = Workflows(l)
        val usd = l.leaf(Template.CASH, "USD", "USD")
        val food = l.accountByCode("5300")
        l.post(w.openingBalance(usd, 100_000, r("1300"), d, "open")) // 1,300,000
        val e = l.post(w.expense(food, usd, 10_000, r("1320"), d, "dinner")) // value 132,000; relief 130,000
        assertEquals(132_000L, e.lines.single { it.accountId == food.id }.bookAmountMinor)
        assertEquals(2_000L, e.lines.single { l.account(it.accountId).code == ChartOfAccounts.FX_GAIN }.bookAmountMinor)
        assertEquals(1_170_000L, l.balance(usd.id).bookMinor)
        assertInvariants(l)
    }

    @Test
    fun validatorRejectsStructuralErrors() {
        val l = ledger()
        val w = Workflows(l)
        val cash = l.leaf(Template.CASH, "IQD", "IQD")
        val bank = l.leaf(Template.BANK, "A", "IQD")
        val food = l.accountByCode("5300")
        val group = l.accountByCode("5000")
        fun line(a: Account, s: Side, amt: Long, book: Long = amt) = DraftLine(a.id, s, amt, "IQD", null, book)
        fun v(kind: EntryKind, vararg ls: DraftLine) = PostingValidator.validate(DraftEntry(kind, d, "x", ls.toList()), l)

        assertEquals(LedgerError.TOO_FEW_LINES, assertThrows<LedgerException> { v(EntryKind.EXPENSE, line(food, Side.D, 5)) }.code)
        assertEquals(LedgerError.UNBALANCED, assertThrows<LedgerException> { v(EntryKind.EXPENSE, line(food, Side.D, 5), line(cash, Side.C, 4)) }.code)
        assertEquals(LedgerError.BOOK_CCY_MISMATCH, assertThrows<LedgerException> { v(EntryKind.EXPENSE, line(food, Side.D, 5, 6), line(cash, Side.C, 5, 6)) }.code)
        assertEquals(LedgerError.PLACEHOLDER_ACCOUNT, assertThrows<LedgerException> { v(EntryKind.EXPENSE, line(group, Side.D, 5), line(cash, Side.C, 5)) }.code)
        // Transfers must not create income or expenses (INV-05).
        assertEquals(LedgerError.KIND_NOT_ALLOWED, assertThrows<LedgerException> { v(EntryKind.TRANSFER, line(food, Side.D, 5), line(cash, Side.C, 5)) }.code)
        assertEquals(LedgerError.SAME_ACCOUNT, assertThrows<LedgerException> { w.transfer(cash, cash, 5, 0, null, d, "x") }.code)
        assertEquals(LedgerError.MISSING_RATE, assertThrows<LedgerException> {
            w.expense(food, l.leaf(Template.CASH, "USD", "USD"), 100, null, d, "x")
        }.code)
        v(EntryKind.TRANSFER, line(bank, Side.D, 5), line(cash, Side.C, 5))
    }

    @Test
    fun reversalNetsToZero() {
        val l = ledger()
        val w = Workflows(l)
        val usd = l.leaf(Template.CASH, "USD", "USD")
        val food = l.accountByCode("5300")
        l.post(w.openingBalance(usd, 100_000, r("1300"), d, "open"))
        val before = l.positions().associate { it.account.id to it.balance }
        val e = l.post(w.expense(food, usd, 10_000, r("1320"), d, "dinner"))
        l.post(mirrorOf(e, 99))
        assertEquals(before, l.positions().associate { it.account.id to it.balance })
    }

    @Test
    fun wageGrossRoundsOnceHalfEven() {
        val w = Workflows(ledger())
        assertEquals(24_998L, w.wageGross(450, 3_333)) // 7.5 h × 3,333 = 24,997.5 → 24,998 (QA-01)
        assertEquals(200_000L, w.wageGross(480, 25_000))
        assertEquals(0L, w.wageGross(0, 25_000))
    }

    @Test
    fun availableCashWorkedExample() {
        val l = ledger()
        val w = Workflows(l)
        val cash = l.leaf(Template.CASH, "IQD", "IQD")
        val bank = l.leaf(Template.BANK, "A", "IQD")
        val card = l.leaf(Template.CREDIT_CARD, "C", "IQD")
        val recv = l.leaf(Template.EMPLOYMENT_RECEIVABLE, "A", "IQD", 1)
        val wage = l.leaf(Template.WAGE_INCOME, "A", null, 1)
        l.post(w.openingBalance(cash, 300_000, null, d, "o"))
        l.post(w.openingBalance(bank, 2_000_000, null, d, "o"))
        l.post(w.openingBalance(card, 150_000, null, d, "o"))
        l.post(w.workAccrual(recv, wage, 400_000, null, d, "earned, unpaid"))
        val ac = PositionCalculator.availableCash(l.positions(), CurrencyUnit.IQD, emptyMap(), 500_000, 750_000, 0)
        assertEquals(900_000L, ac.availableMinor) // receivable 400,000 is not available cash
    }

    @Test
    fun randomWorkflowSequencesKeepInvariants() {
        val rnd = Random(42)
        repeat(300) {
            val l = ledger()
            val w = Workflows(l)
            val iqd = l.leaf(Template.CASH, "IQD", "IQD")
            val usd = l.leaf(Template.BANK, "USD", "USD")
            val usd2 = l.leaf(Template.WALLET, "USD", "USD")
            val food = l.accountByCode("5300")
            val inc = l.accountByCode("4200")
            repeat(rnd.nextInt(1, 25)) {
                val rate = Rate.parse("${rnd.nextInt(1250, 1400)}.${rnd.nextInt(0, 100)}")
                val amt = rnd.nextLong(1, 500_000)
                try {
                    when (rnd.nextInt(6)) {
                        0 -> l.post(w.income(usd, inc, amt, rate, d, "i"))
                        1 -> l.post(w.expense(food, usd, amt, rate, d, "e"))
                        2 -> l.post(w.exchange(iqd, amt * 13, usd, amt, null, null, d, "x"))
                        3 -> l.post(w.exchange(usd, amt, iqd, amt * 13, null, null, d, "x"))
                        4 -> l.post(w.transfer(usd, usd2, amt, rnd.nextLong(0, 100), rate, d, "t"))
                        else -> l.post(w.income(iqd, inc, amt, null, d, "i"))
                    }
                } catch (e: LedgerException) {
                    assertTrue(e.code == LedgerError.NEGATIVE_BOOK, "unexpected ${e.code}")
                }
                assertInvariants(l)
                for (a in listOf(usd, usd2)) if (l.balance(a.id).amountMinor == 0L) assertEquals(0L, l.balance(a.id).bookMinor)
            }
        }
    }
}
