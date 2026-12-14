package com.mahdi.finance.ledger

import com.mahdi.finance.money.Rate
import java.time.LocalDate

enum class AccountType(val debitNormal: Boolean, val balanceSheet: Boolean) {
    ASSET(true, true),
    LIABILITY(false, true),
    EQUITY(false, true),
    INCOME(false, false),
    EXPENSE(true, false),
}

enum class AccountSubtype {
    GROUP,
    CASH, BANK, WALLET, TERM_DEPOSIT,
    RECEIVABLE_EMPLOYMENT, RECEIVABLE_LOAN, RECEIVABLE_OTHER,
    INVESTMENT, DIGITAL_ASSET, FIXED_ASSET,
    CREDIT_CARD, ADVANCE_LIABILITY, PAYABLE, LOAN_PAYABLE,
    OPENING_EQUITY, SURPLUS,
    INCOME, EXPENSE;

    val isCashClass: Boolean get() = this == CASH || this == BANK || this == WALLET
}

data class Account(
    val id: Long,
    val code: String,
    val nameEn: String,
    val nameAr: String,
    val type: AccountType,
    val subtype: AccountSubtype,
    /** Required for balance-sheet leaf accounts (single-currency, 03 §1 rule 3). */
    val currency: String?,
    val parentCode: String? = null,
    val counterpartyId: Long? = null,
    val isLiquid: Boolean = false,
    val isRestricted: Boolean = false,
    val isPlaceholder: Boolean = false,
    val isSystem: Boolean = false,
    val archived: Boolean = false,
)

enum class Side { D, C }

enum class EntryKind {
    OPENING_BALANCE, INCOME, EXPENSE, TRANSFER, FX_CONVERSION,
    WORK_ACCRUAL, WAGE_SETTLEMENT, ADVANCE_RECEIPT, ADVANCE_REPAYMENT,
    DEBT_BORROW, DEBT_REPAY, DEBT_LEND, DEBT_COLLECT, DEBT_WRITEOFF,
    INVEST_BUY, INVEST_SELL, INVEST_INCOME,
    ADJUSTMENT, REVERSAL,
}

data class DraftLine(
    val accountId: Long,
    val side: Side,
    /** Transaction-currency amount, > 0. */
    val amountMinor: Long,
    val currency: String,
    /** Rate used to value the line in book currency; null for book-currency lines. */
    val rate: Rate?,
    /** Book-currency value, >= 0. Frozen forever once posted. */
    val bookAmountMinor: Long,
    val memo: String? = null,
)

data class DraftEntry(
    val kind: EntryKind,
    val date: LocalDate,
    val description: String,
    val lines: List<DraftLine>,
    val reversalOfId: Long? = null,
    val isSystemCorrection: Boolean = false,
)

/** Signed balance of one account: debit-positive in both transaction and book currency. */
data class Balance(val amountMinor: Long, val bookMinor: Long) {
    companion object { val ZERO = Balance(0, 0) }
}

class LedgerException(val code: LedgerError, val detail: String? = null) :
    RuntimeException(if (detail == null) code.name else "${code.name}: $detail")

enum class LedgerError {
    UNBALANCED,
    UNBALANCED_CURRENCY,
    TOO_FEW_LINES,
    NON_POSITIVE_AMOUNT,
    NEGATIVE_BOOK,
    BOOK_CCY_MISMATCH,
    PLACEHOLDER_ACCOUNT,
    ARCHIVED_ACCOUNT,
    ACCOUNT_CURRENCY_MISMATCH,
    UNKNOWN_ACCOUNT,
    KIND_NOT_ALLOWED,
    MISSING_RATE,
    POSSIBLE_DOUBLE_RECOGNITION,
    OVERPAYMENT_UNCLASSIFIED,
    SAME_ACCOUNT,
    INSUFFICIENT_QUANTITY,
    OVER_ALLOCATED,
}
