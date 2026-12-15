package com.mahdi.finance.ledger

import com.mahdi.finance.money.Money
import com.mahdi.finance.money.Rate
import com.mahdi.finance.money.Ratio
import java.time.LocalDate

/**
 * Posting rules for the user workflows (04 W-01…W-17). Each function returns a balanced,
 * validated [DraftEntry]; nothing is written here. The app posts it in one DB transaction.
 */
class Workflows(private val ctx: LedgerContext, private val guard: PostingValidator.DoubleCountGuard? = null) {

    private fun builder() = EntryBuilder(ctx)
    private fun code(c: String) = ctx.accountByCode(c)

    private fun DraftEntry.validated(): DraftEntry {
        PostingValidator.validate(this, ctx, guard)
        return this
    }

    private fun ccyOf(a: Account) = a.currency ?: ctx.book.code

    /** Book value of [amount] of [currency] at [rate] (R-2); identity for the book currency. */
    fun valueOf(amount: Long, currency: String, rate: Rate?): Long =
        if (currency == ctx.book.code) amount
        else Money.convert(amount, ctx.currency(currency), ctx.book, rate ?: throw LedgerException(LedgerError.MISSING_RATE, currency))

    /** W-01: opening balance against 3100. Liabilities are entered as positive amounts owed. */
    fun openingBalance(account: Account, amount: Long, rate: Rate?, date: LocalDate, description: String): DraftEntry {
        val ccy = ccyOf(account)
        val v = valueOf(amount, ccy, rate)
        val b = builder()
        if (account.type.debitNormal) {
            b.debit(account, amount, ccy, rate, value = v)
            if (v > 0) b.credit(code(ChartOfAccounts.OPENING_EQUITY), v)
        } else {
            if (v > 0) b.debit(code(ChartOfAccounts.OPENING_EQUITY), v)
            b.credit(account, amount, ccy, rate, value = v)
        }
        return b.build(EntryKind.OPENING_BALANCE, date, description).validated()
    }

    /** W-02: income earned and received at the same time. */
    fun income(deposit: Account, incomeAccount: Account, amount: Long, rate: Rate?, date: LocalDate, description: String): DraftEntry {
        val ccy = ccyOf(deposit)
        return builder()
            .debit(deposit, amount, ccy, rate)
            .credit(incomeAccount, amount, ccy, rate)
            .build(EntryKind.INCOME, date, description).validated()
    }

    /** W-03: expense paid from cash/bank/wallet, charged to a card, or recorded as payable. */
    fun expense(expenseAccount: Account, payFrom: Account, amount: Long, rate: Rate?, date: LocalDate, description: String): DraftEntry {
        val ccy = ccyOf(payFrom)
        return builder()
            .debit(expenseAccount, amount, ccy, rate)
            .credit(payFrom, amount, ccy, rate)
            .build(EntryKind.EXPENSE, date, description).validated()
    }

    /**
     * W-13: transfer between owned accounts in the same currency. Book value moves at carrying
     * value (no FX) while the source holds enough; beyond that, FX-4b applies and [rate] is needed.
     */
    fun transfer(from: Account, to: Account, amount: Long, fee: Long, rate: Rate?, date: LocalDate, description: String): DraftEntry {
        if (from.id == to.id) throw LedgerException(LedgerError.SAME_ACCOUNT)
        val ccy = ccyOf(from)
        if (ccyOf(to) != ccy) throw LedgerException(LedgerError.ACCOUNT_CURRENCY_MISMATCH, "use exchange")
        val bal = ctx.balance(from.id)
        val moved = when {
            ccy == ctx.book.code -> amount
            bal.amountMinor in amount..Long.MAX_VALUE && bal.amountMinor > 0 -> Money.relieve(bal.bookMinor, amount, bal.amountMinor)
            else -> valueOf(amount, ccy, rate)
        }
        val b = builder()
            .debit(to, amount, ccy, rate, value = moved)
            .credit(from, amount, ccy, rate, value = moved)
        if (fee > 0) {
            b.debit(code(ChartOfAccounts.BANK_FEES), fee, ccy, rate)
            b.credit(from, fee, ccy, rate)
        }
        return b.build(EntryKind.TRANSFER, date, description).validated()
    }

    /**
     * W-14: currency exchange. The transaction value is the book-currency leg when there is one,
     * otherwise the received leg at [receivedRate]. The given leg is relieved at average book
     * value; the difference is realized FX.
     */
    fun exchange(
        from: Account,
        givenAmount: Long,
        to: Account,
        receivedAmount: Long,
        receivedRate: Rate?,
        givenRate: Rate?,
        date: LocalDate,
        description: String,
    ): DraftEntry {
        val a = ccyOf(from)
        val bCcy = ccyOf(to)
        if (a == bCcy) throw LedgerException(LedgerError.ACCOUNT_CURRENCY_MISMATCH, "same currency")
        val book = ctx.book.code
        val v = when (book) {
            a -> givenAmount
            bCcy -> receivedAmount
            else -> valueOf(receivedAmount, bCcy, receivedRate)
        }
        return builder()
            .debit(to, receivedAmount, bCcy, receivedRate, value = v)
            .credit(from, givenAmount, a, givenRate, value = v)
            .build(EntryKind.FX_CONVERSION, date, description).validated()
    }

    /** Gross wage of a work session: HALF_EVEN(minutes × hourly rate ÷ 60) (R-3). */
    fun wageGross(workedMinutes: Long, hourlyRateMinor: Long, multiplier: Ratio = Ratio.ONE): Long {
        require(workedMinutes >= 0 && hourlyRateMinor >= 0)
        return Money.round(Ratio.of(workedMinutes) * Ratio.of(hourlyRateMinor) * multiplier / Ratio.of(60))
    }

    /** W-04: completed work session accrual. PLANNED sessions never post (INV-06/07). */
    fun workAccrual(receivable: Account, wageIncome: Account, gross: Long, rate: Rate?, date: LocalDate, description: String): DraftEntry {
        val ccy = ccyOf(receivable)
        return builder()
            .debit(receivable, gross, ccy, rate)
            .credit(wageIncome, gross, ccy, rate)
            .build(EntryKind.WORK_ACCRUAL, date, description).validated()
    }

    enum class ExcessTreatment { ADVANCE, BONUS, REFUNDABLE }

    /**
     * W-05 / W-07: wage payment against the employer's open receivable, optionally net of an
     * income advance offset. Excess over the open receivable is never auto-classified as income:
     * [excess] must say what it is, otherwise OVERPAYMENT_UNCLASSIFIED.
     */
    fun wageSettlement(
        receivable: Account,
        payTo: Account?,
        received: Long,
        advance: Account?,
        advanceOffset: Long,
        excess: ExcessTreatment?,
        rate: Rate?,
        date: LocalDate,
        description: String,
    ): DraftEntry {
        val ccy = ccyOf(receivable)
        require(received >= 0 && advanceOffset >= 0 && received + advanceOffset > 0)
        val open = maxOf(0L, ctx.balance(receivable.id).amountMinor)
        val total = Money.add(received, advanceOffset)
        val toReceivable = minOf(total, open)
        val over = total - toReceivable
        val b = builder()
        if (received > 0) b.debit(payTo ?: throw LedgerException(LedgerError.UNKNOWN_ACCOUNT, "payTo"), received, ccy, rate)
        if (advanceOffset > 0) b.debit(advance ?: throw LedgerException(LedgerError.UNKNOWN_ACCOUNT, "advance"), advanceOffset, ccy, rate)
        if (toReceivable > 0) b.credit(receivable, toReceivable, ccy, rate)
        if (over > 0) {
            val target = when (excess ?: throw LedgerException(LedgerError.OVERPAYMENT_UNCLASSIFIED, "$over")) {
                ExcessTreatment.ADVANCE -> advance ?: throw LedgerException(LedgerError.UNKNOWN_ACCOUNT, "advance")
                ExcessTreatment.BONUS -> code(ChartOfAccounts.OVERTIME_BONUS)
                ExcessTreatment.REFUNDABLE -> code(ChartOfAccounts.OTHER_RECEIVABLES)
            }
            b.credit(target, over, ccy, rate)
        }
        return b.build(EntryKind.WAGE_SETTLEMENT, date, description).validated()
    }

    /** W-06: income advance received — a liability, never income (INV-ADV). */
    fun advanceReceipt(deposit: Account, advance: Account, amount: Long, rate: Rate?, date: LocalDate, description: String): DraftEntry =
        builder().debit(deposit, amount, ccyOf(deposit), rate).credit(advance, amount, ccyOf(deposit), rate)
            .build(EntryKind.ADVANCE_RECEIPT, date, description).validated()

    /** W-08: advance repaid in cash. */
    fun advanceRepayment(advance: Account, payFrom: Account, amount: Long, rate: Rate?, date: LocalDate, description: String): DraftEntry =
        builder().debit(advance, amount, ccyOf(payFrom), rate).credit(payFrom, amount, ccyOf(payFrom), rate)
            .build(EntryKind.ADVANCE_REPAYMENT, date, description).validated()

    /** W-16: borrow. */
    fun borrow(deposit: Account, loan: Account, amount: Long, rate: Rate?, date: LocalDate, description: String): DraftEntry =
        builder().debit(deposit, amount, ccyOf(deposit), rate).credit(loan, amount, ccyOf(deposit), rate)
            .build(EntryKind.DEBT_BORROW, date, description).validated()

    /** W-16: installment = principal + interest. */
    fun repayDebt(loan: Account, payFrom: Account, principal: Long, interest: Long, rate: Rate?, date: LocalDate, description: String): DraftEntry {
        val ccy = ccyOf(payFrom)
        val b = builder()
        if (principal > 0) b.debit(loan, principal, ccy, rate)
        if (interest > 0) b.debit(code(ChartOfAccounts.INTEREST_EXPENSE), interest, ccy, rate)
        b.credit(payFrom, Money.add(principal, interest), ccy, rate)
        return b.build(EntryKind.DEBT_REPAY, date, description).validated()
    }

    /** W-17: lend. */
    fun lend(loanReceivable: Account, payFrom: Account, amount: Long, rate: Rate?, date: LocalDate, description: String): DraftEntry =
        builder().debit(loanReceivable, amount, ccyOf(payFrom), rate).credit(payFrom, amount, ccyOf(payFrom), rate)
            .build(EntryKind.DEBT_LEND, date, description).validated()

    /** W-17: collect. */
    fun collectDebt(loanReceivable: Account, deposit: Account, principal: Long, interest: Long, rate: Rate?, date: LocalDate, description: String): DraftEntry {
        val ccy = ccyOf(deposit)
        val b = builder().debit(deposit, Money.add(principal, interest), ccy, rate)
        if (principal > 0) b.credit(loanReceivable, principal, ccy, rate)
        if (interest > 0) b.credit(code(ChartOfAccounts.INTEREST_INCOME), interest, ccy, rate)
        return b.build(EntryKind.DEBT_COLLECT, date, description).validated()
    }

    /** W-17 / W-05: write off an uncollectible receivable (income is not reversed). */
    fun writeOff(receivable: Account, amount: Long, rate: Rate?, date: LocalDate, description: String): DraftEntry {
        val ccy = ccyOf(receivable)
        return builder().debit(code(ChartOfAccounts.BAD_DEBTS), amount, ccy, rate).credit(receivable, amount, ccy, rate)
            .build(EntryKind.DEBT_WRITEOFF, date, description).validated()
    }

    /** W-09: purchase; fees are capitalized into cost. */
    fun investBuy(holding: Account, payFrom: Account, costIncludingFees: Long, rate: Rate?, date: LocalDate, description: String): DraftEntry {
        val ccy = ccyOf(payFrom)
        return builder().debit(holding, costIncludingFees, ccy, rate).credit(payFrom, costIncludingFees, ccy, rate)
            .build(EntryKind.INVEST_BUY, date, description).validated()
    }

    /**
     * W-10: sale. [costRelieved] / [costRelievedBook] come from the lot engine (FIFO or average).
     * Realized result = net proceeds (book) − carrying value relieved (book) (INV-10).
     */
    fun investSell(
        holding: Account,
        deposit: Account,
        netProceeds: Long,
        costRelieved: Long,
        costRelievedBook: Long,
        rate: Rate?,
        date: LocalDate,
        description: String,
    ): DraftEntry {
        val ccy = ccyOf(deposit)
        val v = valueOf(netProceeds, ccy, rate)
        val b = builder()
            .debit(deposit, netProceeds, ccy, rate, value = v)
            .fixed(holding, Side.C, costRelieved, ccyOf(holding), rate, costRelievedBook)
        val result = Money.subtract(v, costRelievedBook)
        if (result > 0) b.credit(code(ChartOfAccounts.REALIZED_GAIN), result)
        if (result < 0) b.debit(code(ChartOfAccounts.REALIZED_LOSS), -result)
        return b.build(EntryKind.INVEST_SELL, date, description).validated()
    }

    /** W-11: dividends and interest (cash returns). */
    fun investIncome(deposit: Account, incomeAccount: Account, amount: Long, rate: Rate?, date: LocalDate, description: String): DraftEntry {
        val ccy = ccyOf(deposit)
        return builder().debit(deposit, amount, ccy, rate).credit(incomeAccount, amount, ccy, rate)
            .build(EntryKind.INVEST_INCOME, date, description).validated()
    }
}
