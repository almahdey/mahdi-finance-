package com.mahdi.finance.money

import java.math.BigInteger

/**
 * The approved precision model (05 §5, Rev 3, D-19). All results are exact rationals rounded
 * once with HALF_EVEN. Money is Long minor units; overflow is an error, never a wrap (R-10).
 */
public object Money {
    private val LONG_MIN = BigInteger.valueOf(Long.MIN_VALUE)
    private val LONG_MAX = BigInteger.valueOf(Long.MAX_VALUE)

    public enum class Direction { MULTIPLY, DIVIDE }

    public fun toLong(v: BigInteger): Long {
        if (v < LONG_MIN || v > LONG_MAX) throw MoneyException(MoneyError.OVERFLOW)
        return v.toLong()
    }

    /** R-1: HALF_EVEN of an exact rational, as Long. */
    public fun round(x: Ratio): Long = toLong(x.roundHalfEven())

    /** R-10: checked addition. */
    public fun add(a: Long, b: Long): Long = try {
        Math.addExact(a, b)
    } catch (_: ArithmeticException) {
        throw MoneyException(MoneyError.OVERFLOW)
    }

    public fun subtract(a: Long, b: Long): Long = try {
        Math.subtractExact(a, b)
    } catch (_: ArithmeticException) {
        throw MoneyException(MoneyError.OVERFLOW)
    }

    public fun sum(values: Iterable<Long>): Long = values.fold(0L) { acc, v -> add(acc, v) }

    /**
     * R-2: book = HALF_EVEN(amount_minor × rate × 10^(eTo − eFrom)) for [Direction.MULTIPLY];
     * amount_minor ÷ rate × 10^(eTo − eFrom) for [Direction.DIVIDE] (report translation into
     * a foreign currency using the stored foreign→book rate).
     */
    public fun convert(
        amountMinor: Long,
        from: CurrencyUnit,
        to: CurrencyUnit,
        rate: Rate,
        direction: Direction = Direction.MULTIPLY,
    ): Long = round(convertExact(amountMinor, from, to, rate, direction))

    public fun convertExact(
        amountMinor: Long,
        from: CurrencyUnit,
        to: CurrencyUnit,
        rate: Rate,
        direction: Direction,
    ): Ratio {
        val scale = Ratio.pow10(to.exponent - from.exponent)
        val a = Ratio.of(amountMinor)
        return if (direction == Direction.MULTIPLY) a * rate.ratio * scale else a / rate.ratio * scale
    }

    /** R-3: amount = HALF_EVEN(quantity × unit price) in minor units of [currency]. */
    public fun quantityAmount(quantity: String, unitPrice: String, currency: CurrencyUnit): Long =
        round(DecimalText.ratioOf(quantity) * DecimalText.ratioOf(unitPrice) * Ratio.pow10(currency.exponent))

    /**
     * R-4: largest-remainder allocation of [total] across non-negative [weights]; ties go to
     * the lower index. The result always sums exactly to [total].
     */
    public fun allocate(total: Long, weights: List<Ratio>): List<Long> {
        val s = weights.fold(Ratio.ZERO) { acc, w -> acc + w }
        if (total < 0 || weights.any { it.signum() < 0 } || (s.signum() == 0 && total != 0L)) {
            throw MoneyException(MoneyError.ALLOCATION_INPUT)
        }
        if (s.signum() == 0) return List(weights.size) { 0L }
        val t = Ratio.of(total)
        val shares = weights.map { t * it / s }
        val floors = shares.map { it.floorNonNegative() }.toMutableList()
        val rest = BigInteger.valueOf(total) - floors.fold(BigInteger.ZERO) { a, b -> a + b }
        val order = weights.indices.sortedWith(
            compareByDescending<Int> { shares[it] - Ratio.of(floors[it]) }.thenBy { it },
        )
        for (i in 0 until rest.toInt()) floors[order[i]] = floors[order[i]] + BigInteger.ONE
        return floors.map { toLong(it) }
    }

    public fun allocateLong(total: Long, weights: List<Long>): List<Long> = allocate(total, weights.map { Ratio.of(it) })

    /**
     * R-8: book value relieved when [out] units leave a balance of [balance] units carried at
     * [book]. Emptying the balance relieves exactly all of it.
     */
    public fun relieve(book: Long, out: BigInteger, balance: BigInteger): Long {
        if (out.signum() <= 0 || out > balance) throw MoneyException(MoneyError.RELIEF_INPUT)
        if (out == balance) return book
        return round(Ratio.of(BigInteger.valueOf(book) * out, balance))
    }

    public fun relieve(book: Long, out: Long, balance: Long): Long =
        relieve(book, BigInteger.valueOf(out), BigInteger.valueOf(balance))

    /** Valuation: HALF_EVEN(quantity × price × fx) into minor units of [to]. */
    public fun value(quantityAtomic: BigInteger, asset: AssetUnit, price: Rate, fx: Rate, to: CurrencyUnit): Long =
        round(
            Ratio.of(quantityAtomic, BigInteger.TEN.pow(asset.decimals)) * price.ratio * fx.ratio *
                Ratio.pow10(to.exponent),
        )

    /** R-6: converted display columns that add up: round the exact total once, then allocate. */
    public data class ReportColumn(val lines: List<Long>, val total: Long)

    public fun reportConvert(linesMinor: List<Long>, from: CurrencyUnit, to: CurrencyUnit, rate: Rate): ReportColumn {
        val exact = linesMinor.map { convertExact(it, from, to, rate, Direction.DIVIDE) }
        val totalExact = exact.fold(Ratio.ZERO) { a, b -> a + b }
        val total = round(totalExact)
        if (total < 0 || exact.any { it.signum() < 0 }) {
            // Mixed signs: allocation is defined for non-negative inputs only; round per line.
            return ReportColumn(exact.map { round(it) }, total)
        }
        return ReportColumn(allocate(total, exact), total)
    }

    /** R-7: quantity display truncates to [digits] and marks hidden precision with ≈. */
    public data class QuantityText(val text: String, val approx: Boolean)

    public fun displayQuantity(quantityAtomic: BigInteger, asset: AssetUnit, digits: Int): QuantityText {
        require(digits in 0..asset.decimals)
        val neg = quantityAtomic.signum() < 0
        val q = quantityAtomic.abs()
        val unit = BigInteger.TEN.pow(asset.decimals)
        val (whole, rest) = q.divideAndRemainder(unit).let { it[0] to it[1] }
        val (shown, hidden) = rest.divideAndRemainder(BigInteger.TEN.pow(asset.decimals - digits)).let { it[0] to it[1] }
        val body = if (digits == 0) whole.toString() else "$whole.${shown.toString().padStart(digits, '0')}"
        return QuantityText(if (neg) "-$body" else body, hidden.signum() != 0)
    }
}
