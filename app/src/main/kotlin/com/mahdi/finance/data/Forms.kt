package com.mahdi.finance.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * The exact form fields the user entered (txn_version.form_snapshot_json, W-20). "Edit"
 * re-opens the form from this snapshot; the user never sees journal lines.
 * Amounts are minor units of the account currency; rates are canonical decimal text.
 */
@Serializable
sealed interface TxnForm {
    val date: String
    val note: String?
}

@Serializable @SerialName("expense")
data class ExpenseForm(
    val expenseAccountId: Long,
    val payFromAccountId: Long,
    val amountMinor: Long,
    val rate: String? = null,
    override val date: String,
    override val note: String? = null,
) : TxnForm

@Serializable @SerialName("income")
data class IncomeForm(
    val incomeAccountId: Long,
    val depositAccountId: Long,
    val amountMinor: Long,
    val rate: String? = null,
    override val date: String,
    override val note: String? = null,
) : TxnForm

@Serializable @SerialName("transfer")
data class TransferForm(
    val fromAccountId: Long,
    val toAccountId: Long,
    val amountMinor: Long,
    val feeMinor: Long = 0,
    val rate: String? = null,
    override val date: String,
    override val note: String? = null,
) : TxnForm

@Serializable @SerialName("exchange")
data class ExchangeForm(
    val fromAccountId: Long,
    val givenMinor: Long,
    val toAccountId: Long,
    val receivedMinor: Long,
    /** Rate of the received currency to book, needed only when neither leg is the book currency. */
    val receivedRate: String? = null,
    override val date: String,
    override val note: String? = null,
) : TxnForm

@Serializable @SerialName("opening")
data class OpeningForm(
    val accountId: Long,
    val amountMinor: Long,
    val rate: String? = null,
    override val date: String,
    override val note: String? = null,
) : TxnForm

/** A completed work session (W-04). Planned sessions are stored without a transaction. */
@Serializable @SerialName("work")
data class WorkForm(
    val counterpartyId: Long,
    val workedMinutes: Long,
    val rateMinor: Long,
    val currency: String,
    val rate: String? = null,
    val startMinute: Int? = null,
    val endMinute: Int? = null,
    val breakMinutes: Int = 0,
    override val date: String,
    override val note: String? = null,
) : TxnForm

/** Wage payment received from an employer (W-05/W-07). */
@Serializable @SerialName("wage_payment")
data class WagePaymentForm(
    val counterpartyId: Long,
    val depositAccountId: Long?,
    val receivedMinor: Long,
    val advanceOffsetMinor: Long = 0,
    val excess: String? = null,
    val rate: String? = null,
    override val date: String,
    override val note: String? = null,
) : TxnForm

/** Income advance received (W-06): a liability, never income. */
@Serializable @SerialName("advance")
data class AdvanceForm(
    val counterpartyId: Long,
    val depositAccountId: Long,
    val amountMinor: Long,
    val settlementMethod: String = "OFFSET_WAGES",
    val expectedSettlementDate: String? = null,
    val rate: String? = null,
    override val date: String,
    override val note: String? = null,
) : TxnForm

/** Advance repaid in cash (W-08). */
@Serializable @SerialName("advance_repay")
data class AdvanceRepayForm(
    val counterpartyId: Long,
    val payFromAccountId: Long,
    val amountMinor: Long,
    val rate: String? = null,
    override val date: String,
    override val note: String? = null,
) : TxnForm

/** Debts (W-16/W-17). action: BORROW, REPAY, LEND, COLLECT, WRITE_OFF. */
@Serializable @SerialName("debt")
data class DebtForm(
    val action: String,
    val counterpartyId: Long,
    val cashAccountId: Long?,
    val principalMinor: Long,
    val interestMinor: Long = 0,
    val currency: String,
    val rate: String? = null,
    val dueDate: String? = null,
    override val date: String,
    override val note: String? = null,
) : TxnForm

/** Investment purchase (W-09) or sale (W-10); quantity is decimal text in asset units. */
@Serializable @SerialName("invest")
data class InvestForm(
    val action: String,
    val assetId: Long,
    val cashAccountId: Long,
    val quantity: String,
    /** Total cost including fees (BUY) or net proceeds after fees (SELL), cash-account currency. */
    val cashMinor: Long,
    val rate: String? = null,
    override val date: String,
    override val note: String? = null,
) : TxnForm

/** Dividend or interest received on a holding (W-11). */
@Serializable @SerialName("invest_income")
data class InvestIncomeForm(
    val incomeCode: String,
    val depositAccountId: Long,
    val amountMinor: Long,
    val rate: String? = null,
    override val date: String,
    override val note: String? = null,
) : TxnForm

enum class TxnType { EXPENSE, INCOME, TRANSFER, EXCHANGE, OPENING, WORK, WAGE_PAYMENT, ADVANCE, ADVANCE_REPAY, DEBT, INVEST, INVEST_INCOME }

fun TxnForm.type(): TxnType = when (this) {
    is ExpenseForm -> TxnType.EXPENSE
    is IncomeForm -> TxnType.INCOME
    is TransferForm -> TxnType.TRANSFER
    is ExchangeForm -> TxnType.EXCHANGE
    is OpeningForm -> TxnType.OPENING
    is WorkForm -> TxnType.WORK
    is WagePaymentForm -> TxnType.WAGE_PAYMENT
    is AdvanceForm -> TxnType.ADVANCE
    is AdvanceRepayForm -> TxnType.ADVANCE_REPAY
    is DebtForm -> TxnType.DEBT
    is InvestForm -> TxnType.INVEST
    is InvestIncomeForm -> TxnType.INVEST_INCOME
}
