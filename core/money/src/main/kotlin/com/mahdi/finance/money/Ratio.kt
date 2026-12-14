package com.mahdi.finance.money

import java.math.BigDecimal
import java.math.BigInteger

/**
 * Exact rational number used for every intermediate money calculation (05 §5.2).
 * Always normalized: gcd(num, den) = 1 and den > 0. No floating point anywhere.
 */
public class Ratio private constructor(public val num: BigInteger, public val den: BigInteger) : Comparable<Ratio> {

    public operator fun plus(o: Ratio): Ratio = of(num * o.den + o.num * den, den * o.den)
    public operator fun minus(o: Ratio): Ratio = of(num * o.den - o.num * den, den * o.den)
    public operator fun times(o: Ratio): Ratio = of(num * o.num, den * o.den)
    public operator fun div(o: Ratio): Ratio {
        if (o.num.signum() == 0) throw ArithmeticException("division by zero")
        return of(num * o.den, den * o.num)
    }
    public operator fun unaryMinus(): Ratio = Ratio(num.negate(), den)

    public fun signum(): Int = num.signum()
    public fun abs(): Ratio = if (num.signum() < 0) -this else this

    /** Floor for non-negative values (used only after sign handling). */
    public fun floorNonNegative(): BigInteger {
        require(num.signum() >= 0)
        return num / den
    }

    /** HALF_EVEN, symmetric around zero (R-1). */
    public fun roundHalfEven(): BigInteger {
        val sign = num.signum()
        val a = num.abs()
        val qr = a.divideAndRemainder(den)
        var q = qr[0]
        val twice = qr[1].shiftLeft(1)
        val c = twice.compareTo(den)
        if (c > 0 || (c == 0 && q.testBit(0))) q += BigInteger.ONE
        return if (sign < 0) q.negate() else q
    }

    override fun compareTo(other: Ratio): Int = (num * other.den).compareTo(other.num * den)
    override fun equals(other: Any?): Boolean = other is Ratio && num == other.num && den == other.den
    override fun hashCode(): Int = 31 * num.hashCode() + den.hashCode()
    override fun toString(): String = if (den == BigInteger.ONE) num.toString() else "$num/$den"

    public companion object {
        public val ZERO: Ratio = Ratio(BigInteger.ZERO, BigInteger.ONE)
        public val ONE: Ratio = Ratio(BigInteger.ONE, BigInteger.ONE)

        public fun of(num: BigInteger, den: BigInteger): Ratio {
            if (den.signum() == 0) throw ArithmeticException("zero denominator")
            var n = num
            var d = den
            if (d.signum() < 0) { n = n.negate(); d = d.negate() }
            val g = n.gcd(d)
            return if (g == BigInteger.ONE || g.signum() == 0) Ratio(n, d) else Ratio(n / g, d / g)
        }

        public fun of(value: Long): Ratio = Ratio(BigInteger.valueOf(value), BigInteger.ONE)
        public fun of(value: BigInteger): Ratio = Ratio(value, BigInteger.ONE)
        public fun of(num: Long, den: Long): Ratio = of(BigInteger.valueOf(num), BigInteger.valueOf(den))

        /** Exact value of a [BigDecimal] (no rounding). */
        public fun of(value: BigDecimal): Ratio =
            if (value.scale() <= 0) of(value.toBigIntegerExact())
            else of(value.unscaledValue(), BigInteger.TEN.pow(value.scale()))

        public fun pow10(exp: Int): Ratio =
            if (exp >= 0) of(BigInteger.TEN.pow(exp)) else of(BigInteger.ONE, BigInteger.TEN.pow(-exp))
    }
}
