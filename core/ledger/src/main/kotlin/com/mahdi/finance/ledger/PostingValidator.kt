package com.mahdi.finance.ledger

import com.mahdi.finance.ledger.AccountSubtype.*

/**
 * Validates a draft before posting: structure, balance (INV-01/02), book-currency identity,
 * placeholder/currency rules and the account-kind posting matrix (03 §5). The database
 * triggers T0–T4 re-check the balance rules as the last line of defence.
 */
object PostingValidator {
    private val CASHLIKE = setOf(CASH, BANK, WALLET)
    private val FX_CODES = setOf(ChartOfAccounts.FX_GAIN, ChartOfAccounts.FX_LOSS)

    private data class Rule(val debit: (Account) -> Boolean, val credit: (Account) -> Boolean)

    private fun sub(vararg s: AccountSubtype): (Account) -> Boolean = { it.subtype in s }
    private fun code(vararg c: String): (Account) -> Boolean = { it.code in c }
    private infix fun ((Account) -> Boolean).or(o: (Account) -> Boolean): (Account) -> Boolean = { this(it) || o(it) }

    private val cash = sub(CASH, BANK, WALLET)
    private val any: (Account) -> Boolean = { true }
    private val wageIncome: (Account) -> Boolean = { it.code.startsWith("4110") || it.code == ChartOfAccounts.OVERTIME_BONUS }

    private val MATRIX: Map<EntryKind, Rule> = mapOf(
        EntryKind.TRANSFER to Rule(
            sub(CASH, BANK, WALLET, TERM_DEPOSIT, CREDIT_CARD, PAYABLE) or code(ChartOfAccounts.BANK_FEES),
            sub(CASH, BANK, WALLET, TERM_DEPOSIT, CREDIT_CARD),
        ),
        EntryKind.FX_CONVERSION to Rule(cash or code(ChartOfAccounts.BANK_FEES), cash),
        EntryKind.WORK_ACCRUAL to Rule(sub(RECEIVABLE_EMPLOYMENT), wageIncome),
        EntryKind.WAGE_SETTLEMENT to Rule(
            cash or sub(ADVANCE_LIABILITY),
            sub(RECEIVABLE_EMPLOYMENT, ADVANCE_LIABILITY) or code(ChartOfAccounts.OVERTIME_BONUS, ChartOfAccounts.OTHER_RECEIVABLES, ChartOfAccounts.BILLS_PAYABLE),
        ),
        EntryKind.ADVANCE_RECEIPT to Rule(cash, sub(ADVANCE_LIABILITY)),
        EntryKind.ADVANCE_REPAYMENT to Rule(sub(ADVANCE_LIABILITY), cash),
        EntryKind.INCOME to Rule(sub(CASH, BANK, WALLET, RECEIVABLE_OTHER), sub(AccountSubtype.INCOME)),
        EntryKind.EXPENSE to Rule(sub(AccountSubtype.EXPENSE), sub(CASH, BANK, WALLET, CREDIT_CARD, PAYABLE)),
        EntryKind.DEBT_BORROW to Rule(cash, sub(LOAN_PAYABLE)),
        EntryKind.DEBT_REPAY to Rule(sub(LOAN_PAYABLE) or code(ChartOfAccounts.INTEREST_EXPENSE), cash),
        EntryKind.DEBT_LEND to Rule(sub(RECEIVABLE_LOAN), cash),
        EntryKind.DEBT_COLLECT to Rule(cash, sub(RECEIVABLE_LOAN) or code(ChartOfAccounts.INTEREST_INCOME)),
        EntryKind.DEBT_WRITEOFF to Rule(code(ChartOfAccounts.BAD_DEBTS), sub(RECEIVABLE_LOAN, RECEIVABLE_EMPLOYMENT)),
        EntryKind.INVEST_BUY to Rule(sub(INVESTMENT, DIGITAL_ASSET, FIXED_ASSET), cash),
        EntryKind.INVEST_SELL to Rule(cash or code(ChartOfAccounts.REALIZED_LOSS), sub(INVESTMENT, DIGITAL_ASSET, FIXED_ASSET) or code(ChartOfAccounts.REALIZED_GAIN)),
        EntryKind.INVEST_INCOME to Rule(cash, code(ChartOfAccounts.DIVIDENDS, ChartOfAccounts.INTEREST_INCOME)),
        EntryKind.OPENING_BALANCE to Rule({ it.type.balanceSheet }, { it.type.balanceSheet }),
        EntryKind.ADJUSTMENT to Rule(any, any),
        EntryKind.REVERSAL to Rule(any, any),
    )

    fun validate(entry: DraftEntry, ctx: LedgerContext, guard: DoubleCountGuard? = null) {
        val lines = entry.lines
        if (lines.size < 2) throw LedgerException(LedgerError.TOO_FEW_LINES)
        var dBook = 0L
        var cBook = 0L
        for (l in lines) {
            if (l.amountMinor <= 0) throw LedgerException(LedgerError.NON_POSITIVE_AMOUNT)
            if (l.bookAmountMinor < 0) throw LedgerException(LedgerError.NEGATIVE_BOOK)
            if (l.currency == ctx.book.code && l.amountMinor != l.bookAmountMinor) {
                throw LedgerException(LedgerError.BOOK_CCY_MISMATCH)
            }
            val a = ctx.account(l.accountId)
            if (a.isPlaceholder) throw LedgerException(LedgerError.PLACEHOLDER_ACCOUNT, a.code)
            if (a.archived && entry.kind != EntryKind.REVERSAL) throw LedgerException(LedgerError.ARCHIVED_ACCOUNT, a.code)
            if (a.type.balanceSheet && a.currency != null && a.currency != l.currency) {
                throw LedgerException(LedgerError.ACCOUNT_CURRENCY_MISMATCH, a.code)
            }
            val rule = MATRIX.getValue(entry.kind)
            val fxLine = a.code in FX_CODES
            val ok = fxLine || if (l.side == Side.D) rule.debit(a) else rule.credit(a)
            if (!ok) throw LedgerException(LedgerError.KIND_NOT_ALLOWED, "${entry.kind} ${l.side} ${a.code}")
            if (l.side == Side.D) dBook = Math.addExact(dBook, l.bookAmountMinor) else cBook = Math.addExact(cBook, l.bookAmountMinor)
        }
        if (dBook != cBook) throw LedgerException(LedgerError.UNBALANCED, "$dBook != $cBook")
        if (lines.map { it.currency }.toSet().size == 1) {
            val d = lines.filter { it.side == Side.D }.sumOf { it.amountMinor }
            val c = lines.filter { it.side == Side.C }.sumOf { it.amountMinor }
            if (d != c) throw LedgerException(LedgerError.UNBALANCED_CURRENCY)
        }
        if (entry.kind == EntryKind.TRANSFER || entry.kind == EntryKind.FX_CONVERSION) {
            val accounts = lines.map { it.accountId }.toSet()
            if (accounts.size < 2) throw LedgerException(LedgerError.SAME_ACCOUNT)
        }
        if (entry.kind == EntryKind.INCOME && guard != null) {
            for (l in lines.filter { it.side == Side.C }) {
                val a = ctx.account(l.accountId)
                if (a.code.startsWith("4110") && a.counterpartyId != null && guard.hasOpenEmploymentReceivable(a.counterpartyId)) {
                    throw LedgerException(LedgerError.POSSIBLE_DOUBLE_RECOGNITION, a.code)
                }
            }
        }
    }

    fun interface DoubleCountGuard {
        fun hasOpenEmploymentReceivable(counterpartyId: Long): Boolean
    }
}
