package com.mahdi.finance.money

/**
 * Weighted-average book value of one foreign-currency cash/bank/wallet account (D-19, FX-4,
 * FX-4b). [balanceMinor] is in the account currency, [bookMinor] in book currency.
 *
 * A movement that crosses zero is split into a closing part (relieve everything; realized FX)
 * and an opening part (new position at transaction value).
 */
public data class FxPool(val balanceMinor: Long, val bookMinor: Long) {

    /** Result of one movement: new pool, book value relieved, realized FX (gain > 0). */
    public data class Step(val pool: FxPool, val relieved: Long, val fx: Long)

    /** Outflow of [q] units whose transaction-date book value is [value]. */
    public fun out(q: Long, value: Long): Step {
        require(q > 0 && value >= 0)
        val newBalance = Money.subtract(balanceMinor, q)
        if (balanceMinor <= 0) return Step(FxPool(newBalance, Money.subtract(bookMinor, value)), 0, 0)
        val close = minOf(q, balanceMinor)
        val opened = q - close
        val relieved = Money.relieve(bookMinor, close, balanceMinor)
        val (vClose, vOpen) = Money.allocateLong(value, listOf(close, opened))
        val fx = Money.subtract(vClose, relieved)
        val newBook = Money.subtract(Money.subtract(bookMinor, relieved), vOpen)
        return Step(FxPool(newBalance, newBook), relieved, fx)
    }

    /** Inflow of [q] units whose transaction-date book value is [value]. */
    public fun inflow(q: Long, value: Long): Step {
        require(q > 0 && value >= 0)
        val newBalance = Money.add(balanceMinor, q)
        if (balanceMinor >= 0) return Step(FxPool(newBalance, Money.add(bookMinor, value)), 0, 0)
        val short = -balanceMinor
        val close = minOf(q, short)
        val opened = q - close
        val relieved = if (close == short) bookMinor else Money.round(Ratio.of(bookMinor) * Ratio.of(close, short))
        val (vClose, vOpen) = Money.allocateLong(value, listOf(close, opened))
        val fx = Money.subtract(-relieved, vClose)
        val newBook = Money.add(Money.subtract(bookMinor, relieved), vOpen)
        return Step(FxPool(newBalance, newBook), relieved, fx)
    }

    /** Same-currency transfer out: moves carrying value, no FX. Returns (new source pool, moved book). */
    public fun transferOut(q: Long): Pair<FxPool, Long> {
        if (q <= 0 || q > balanceMinor) throw MoneyException(MoneyError.RELIEF_INPUT)
        val moved = Money.relieve(bookMinor, q, balanceMinor)
        return FxPool(balanceMinor - q, Money.subtract(bookMinor, moved)) to moved
    }

    /** Unrealized FX at [rate] (display only, never posted). */
    public fun unrealized(currency: CurrencyUnit, book: CurrencyUnit, rate: Rate): Long =
        Money.subtract(Money.convert(balanceMinor, currency, book, rate), bookMinor)

    public companion object {
        public val EMPTY: FxPool = FxPool(0, 0)
    }
}
