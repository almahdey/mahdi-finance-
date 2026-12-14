package com.mahdi.finance.ui.design

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import com.mahdi.finance.R
import com.mahdi.finance.data.TxnType
import com.mahdi.finance.data.db.TxnEntity
import com.mahdi.finance.money.CurrencyUnit
import com.mahdi.finance.ui.main.LedgerUi

/** How a transaction reads to a person: no ledger words, one sign, one tone. */
data class TxnFace(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    /** Signed in the direction of the user's cash (+ in, − out); 0 sign for neutral moves. */
    val amountMinor: Long,
    val unit: CurrencyUnit,
    val tone: Tone,
) {
    /** EARN and SPEND are income and spending; MOVE is everything that is neither (transfers, debts...). */
    enum class Tone { EARN, SPEND, MOVE }
}

@Composable
fun describe(t: TxnEntity, ui: LedgerUi): TxnFace {
    val acc = ui.byId[t.accountId]
    val counter = ui.byId[t.counterAccountId]
    val unit = ui.unit(t.currencyCode)
    val accName = ui.name(acc, isAr())
    val cpName = (counter?.counterpartyId ?: acc?.counterpartyId)?.let { id -> ui.counterparties.firstOrNull { it.id == id }?.name }.orEmpty()
    val note = t.note?.takeIf { it.isNotBlank() }
    val signed = if (t.direction == 0) t.amountMinor else t.direction * t.amountMinor
    return when (t.userType) {
        TxnType.EXPENSE.name -> TxnFace(
            note ?: Visuals.categoryName(counter), joinSub(if (note != null) Visuals.categoryName(counter) else null, accName),
            Visuals.categoryIcon(counter), -t.amountMinor, unit, TxnFace.Tone.SPEND,
        )
        TxnType.INCOME.name -> TxnFace(
            note ?: Visuals.categoryName(counter), joinSub(if (note != null) Visuals.categoryName(counter) else null, stringResource(R.string.into_x, accName)),
            Visuals.categoryIcon(counter), t.amountMinor, unit, TxnFace.Tone.EARN,
        )
        TxnType.TRANSFER.name -> TxnFace(
            stringResource(R.string.from_to, accName, ui.name(counter, isAr())), note ?: stringResource(R.string.not_spending),
            Ic.Transfer, t.amountMinor, unit, TxnFace.Tone.MOVE,
        )
        TxnType.EXCHANGE.name -> TxnFace(
            stringResource(R.string.exchange_title), stringResource(R.string.from_to, accName, ui.name(counter, isAr())),
            Ic.Exchange, t.amountMinor, unit, TxnFace.Tone.MOVE,
        )
        TxnType.WORK.name -> TxnFace(
            stringResource(R.string.work_title), stringResource(R.string.work_sub, cpName),
            Ic.Timer, t.amountMinor, unit, TxnFace.Tone.EARN,
        )
        TxnType.WAGE_PAYMENT.name -> TxnFace(
            // Pay for hours already counted as income when they were worked: say so, or the
            // month reads "earned 462,000" next to "received 1,032,000".
            stringResource(R.string.wage_from, cpName), joinSub(stringResource(R.string.wage_counted), accName),
            Ic.Briefcase, t.amountMinor, unit, TxnFace.Tone.MOVE,
        )
        TxnType.ADVANCE.name -> TxnFace(
            stringResource(R.string.advance_received), joinSub(stringResource(R.string.from_x, cpName), accName),
            Ic.Hourglass, t.amountMinor, unit, TxnFace.Tone.MOVE,
        )
        TxnType.ADVANCE_REPAY.name -> TxnFace(
            stringResource(R.string.advance_repaid), joinSub(cpName, accName),
            Ic.Hourglass, -t.amountMinor, unit, TxnFace.Tone.MOVE,
        )
        TxnType.DEBT.name -> {
            val payable = counter?.subtype == "LOAN_PAYABLE"
            val title = when {
                payable && t.direction > 0 -> stringResource(R.string.debt_borrowed, cpName)
                payable -> stringResource(R.string.debt_repaid, cpName)
                t.direction < 0 -> stringResource(R.string.debt_lent, cpName)
                else -> stringResource(R.string.debt_collected, cpName)
            }
            TxnFace(title, joinSub(note, accName), Ic.Handshake, signed, unit, TxnFace.Tone.MOVE)
        }
        TxnType.INVEST.name -> TxnFace(
            stringResource(if (t.direction < 0) R.string.invest_buy else R.string.invest_sell, ui.name(counter, isAr())), joinSub(note, accName),
            Ic.ChartUp, signed, unit, TxnFace.Tone.MOVE,
        )
        TxnType.INVEST_INCOME.name -> TxnFace(
            stringResource(R.string.invest_income_title), joinSub(Visuals.categoryName(counter), accName),
            Ic.Coins, t.amountMinor, unit, TxnFace.Tone.EARN,
        )
        else -> TxnFace(stringResource(R.string.opening_title), accName, Ic.Flag, signed, unit, TxnFace.Tone.MOVE)
    }
}

private fun joinSub(a: String?, b: String?): String = listOfNotNull(a?.takeIf { it.isNotBlank() }, b?.takeIf { it.isNotBlank() }).joinToString(if (isAr()) "، " else ", ")

fun isAr(): Boolean = com.mahdi.finance.ui.Fmt.arabicLayout
