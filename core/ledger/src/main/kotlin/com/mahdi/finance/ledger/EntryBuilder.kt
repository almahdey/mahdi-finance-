package com.mahdi.finance.ledger

import com.mahdi.finance.money.CurrencyUnit
import com.mahdi.finance.money.FxPool
import com.mahdi.finance.money.Money
import com.mahdi.finance.money.MoneyError
import com.mahdi.finance.money.MoneyException
import com.mahdi.finance.money.Rate
import java.time.LocalDate

/** Read access to the posted ledger that posting rules need. Implemented by the app's repository. */
interface LedgerContext {
    val book: CurrencyUnit
    fun account(id: Long): Account
    fun accountByCode(code: String): Account

    /** Signed (debit-positive) balance over POSTED lines only. */
    fun balance(accountId: Long): Balance

    fun currency(code: String): CurrencyUnit = CurrencyUnit.of(code)
}

/**
 * Builds a balanced [DraftEntry] from transaction-currency lines.
 *
 * - Values each line at the transaction date (R-2), rounding once per (side, currency, rate)
 *   group and allocating (R-5), so the transaction values always balance.
 * - Lines on foreign-currency monetary balance-sheet accounts go through the account's
 *   weighted-average pool (D-19, FX-4, FX-4b): outflows relieve carrying value; inflows that
 *   cross zero close the short position first. Realized FX is posted to 4400 / 5940.
 * - Lines with an explicit book value (cost relief on investments) bypass valuation and pools.
 */
class EntryBuilder(private val ctx: LedgerContext) {
    private class Pending(
        val account: Account,
        val side: Side,
        val amount: Long,
        val currency: String,
        val rate: Rate?,
        val fixedBook: Long?,
        val value: Long?,
        val memo: String?,
    )

    private val pending = mutableListOf<Pending>()

    /**
     * Adds a debit. [value] overrides the transaction-date book value (used when the value is
     * defined by the deal, e.g. a same-currency transfer at carrying value or an exchange).
     */
    fun debit(account: Account, amount: Long, currency: String = account.currency ?: ctx.book.code, rate: Rate? = null, value: Long? = null, memo: String? = null) =
        add(account, Side.D, amount, currency, rate, null, value, memo)

    fun credit(account: Account, amount: Long, currency: String = account.currency ?: ctx.book.code, rate: Rate? = null, value: Long? = null, memo: String? = null) =
        add(account, Side.C, amount, currency, rate, null, value, memo)

    /** A line whose book value is fixed by the caller (e.g. lot cost relieved); no pool, no FX. */
    fun fixed(account: Account, side: Side, amount: Long, currency: String, rate: Rate?, book: Long, memo: String? = null) =
        add(account, side, amount, currency, rate, book, null, memo)

    private fun add(account: Account, side: Side, amount: Long, currency: String, rate: Rate?, fixedBook: Long?, value: Long?, memo: String?): EntryBuilder {
        if (amount <= 0) throw LedgerException(LedgerError.NON_POSITIVE_AMOUNT, account.code)
        val bookCcy = currency == ctx.book.code
        if (bookCcy && value != null && value != amount) throw LedgerException(LedgerError.BOOK_CCY_MISMATCH, account.code)
        pending += Pending(account, side, amount, currency, if (bookCcy) null else rate, fixedBook, if (bookCcy) amount else value, memo)
        return this
    }

    fun build(kind: EntryKind, date: LocalDate, description: String): DraftEntry {
        val book = ctx.book
        // 1. Transaction-date values, grouped by (side, currency, rate) and allocated (R-5).
        val values = LongArray(pending.size)
        pending.forEachIndexed { i, p -> if (p.value != null) values[i] = p.value }
        pending.indices.filter { pending[it].fixedBook == null && pending[it].value == null }
            .groupBy { Triple(pending[it].side, pending[it].currency, pending[it].rate?.canonical) }
            .forEach { (key, idx) ->
                val total = Money.sum(idx.map { pending[it].amount })
                val totalValue = if (key.second == book.code) {
                    total
                } else {
                    val rate = pending[idx.first()].rate ?: throw LedgerException(LedgerError.MISSING_RATE, key.second)
                    Money.convert(total, ctx.currency(key.second), book, rate)
                }
                Money.allocateLong(totalValue, idx.map { pending[it].amount })
                    .forEachIndexed { k, v -> values[idx[k]] = v }
            }
        // 2. Pools and realized FX.
        val pools = HashMap<Long, FxPool>()
        var fx = 0L
        val lines = pending.mapIndexed { i, p ->
            val bookAmount = when {
                p.fixedBook != null -> p.fixedBook
                usesPool(p.account) -> {
                    val pool = pools.getOrPut(p.account.id) { ctx.balance(p.account.id).let { FxPool(it.amountMinor, it.bookMinor) } }
                    val step = try {
                        if (p.side == Side.D) pool.inflow(p.amount, values[i]) else pool.out(p.amount, values[i])
                    } catch (e: MoneyException) {
                        if (e.error == MoneyError.OVERFLOW) throw e else throw LedgerException(LedgerError.UNBALANCED, e.message)
                    }
                    pools[p.account.id] = step.pool
                    fx = Money.add(fx, step.fx)
                    val delta = Money.subtract(step.pool.bookMinor, pool.bookMinor)
                    if (p.side == Side.D) delta else -delta
                }
                else -> values[i]
            }
            if (bookAmount < 0) throw LedgerException(LedgerError.NEGATIVE_BOOK, p.account.code)
            DraftLine(p.account.id, p.side, p.amount, p.currency, p.rate, bookAmount, p.memo)
        }.toMutableList()
        if (fx > 0) {
            lines += DraftLine(ctx.accountByCode(ChartOfAccounts.FX_GAIN).id, Side.C, fx, book.code, null, fx, "FX")
        } else if (fx < 0) {
            lines += DraftLine(ctx.accountByCode(ChartOfAccounts.FX_LOSS).id, Side.D, -fx, book.code, null, -fx, "FX")
        }
        return DraftEntry(kind, date, description, lines)
    }

    private fun usesPool(a: Account): Boolean =
        a.type.balanceSheet && a.currency != null && a.currency != ctx.book.code &&
            a.subtype != AccountSubtype.INVESTMENT && a.subtype != AccountSubtype.DIGITAL_ASSET &&
            a.subtype != AccountSubtype.FIXED_ASSET
}

/** The exact mirror of a posted entry (W-20 step 3): same date, amounts and book values; sides swapped. */
fun mirrorOf(original: DraftEntry, originalId: Long, description: String = "Reversal"): DraftEntry =
    DraftEntry(
        kind = EntryKind.REVERSAL,
        date = original.date,
        description = description,
        lines = original.lines.map { it.copy(side = if (it.side == Side.D) Side.C else Side.D) },
        reversalOfId = originalId,
        isSystemCorrection = true,
    )
