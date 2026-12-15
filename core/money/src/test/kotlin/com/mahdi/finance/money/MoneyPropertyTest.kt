package com.mahdi.finance.money

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import java.math.BigInteger
import java.math.MathContext
import java.math.RoundingMode
import kotlin.random.Random

/** Randomized cross-checks against an independent method (BigDecimal) and model invariants. */
class MoneyPropertyTest {
    private val rnd = Random(20261214)
    private val mc = MathContext(120, RoundingMode.HALF_EVEN)

    private fun randomRate(): String {
        val scale = rnd.nextInt(0, DecimalText.MAX_RATE_SCALE + 1)
        val digits = BigInteger(rnd.nextInt(4, 60), java.util.Random(rnd.nextLong())).add(BigInteger.ONE).toString()
        val padded = digits.padStart(scale + 1, '0')
        val s = if (scale == 0) padded else padded.substring(0, padded.length - scale) + "." + padded.takeLast(scale)
        return s
    }

    @Test
    fun conversionMatchesBigDecimal() {
        val pairs = listOf(CurrencyUnit.USD to CurrencyUnit.IQD, CurrencyUnit.IQD to CurrencyUnit.USD, CurrencyUnit.EUR to CurrencyUnit.USD)
        repeat(20_000) {
            val (from, to) = pairs[it % pairs.size]
            val amount = rnd.nextLong(1, 1_000_000_000_000L)
            val rate = Rate.parseOrNull(randomRate()) ?: return@repeat
            val scale = BigDecimal.ONE.scaleByPowerOfTen(to.exponent - from.exponent)
            for (dir in Money.Direction.entries) {
                val exact = if (dir == Money.Direction.MULTIPLY) {
                    BigDecimal(amount).multiply(BigDecimal(rate.canonical)).multiply(scale)
                } else {
                    BigDecimal(amount).divide(BigDecimal(rate.canonical), mc).multiply(scale)
                }
                val expected = exact.setScale(0, RoundingMode.HALF_EVEN).toBigIntegerExact()
                if (expected.bitLength() <= 63) {
                    assertEquals(expected.toLong(), Money.convert(amount, from, to, rate, dir), "$amount $rate $dir")
                } else {
                    assertThrows(MoneyException::class.java) { Money.convert(amount, from, to, rate, dir) }
                }
            }
        }
    }

    @Test
    fun halfEvenMatchesBigDecimal() {
        repeat(20_000) {
            val num = rnd.nextLong(-1_000_000_000L, 1_000_000_000L)
            val den = rnd.nextLong(1, 10_000)
            val expected = BigDecimal(num).divide(BigDecimal(den), mc).setScale(0, RoundingMode.HALF_EVEN).toLong()
            assertEquals(expected, Money.round(Ratio.of(num, den)))
        }
    }

    @Test
    fun allocationSumsExactlyAndIsFair() {
        repeat(10_000) {
            val n = rnd.nextInt(1, 8)
            val weights = List(n) { rnd.nextLong(0, 1_000_000) }
            if (weights.all { w -> w == 0L }) return@repeat
            val total = rnd.nextLong(0, 10_000_000_000L)
            val parts = Money.allocateLong(total, weights)
            assertEquals(total, parts.sum())
            val sw = weights.sum()
            parts.forEachIndexed { i, p ->
                val exact = Ratio.of(total) * Ratio.of(weights[i], sw)
                assertTrue((Ratio.of(p) - exact).abs() < Ratio.ONE, "share within one unit")
            }
        }
    }

    @Test
    fun poolConservesValue() {
        repeat(5_000) {
            var pool = FxPool.EMPTY
            var fxSum = 0L
            var flows = 0L // book value in minus book value out at transaction values
            repeat(rnd.nextInt(1, 12)) {
                val q = rnd.nextLong(1, 1_000_000)
                val value = q * rnd.nextLong(1250, 1350) / 100
                if (rnd.nextBoolean()) {
                    val s = pool.inflow(q, value)
                    fxSum += s.fx; flows += value; pool = s.pool
                } else {
                    val s = pool.out(q, value)
                    fxSum += s.fx; flows -= value; pool = s.pool
                }
            }
            // Book value of the pool = net transaction-date value + realized gains.
            assertEquals(flows + fxSum, pool.bookMinor)
            if (pool.balanceMinor == 0L) assertEquals(0L, pool.bookMinor)
        }
    }

    @Test
    fun parsingRejectsSignsWhitespaceAndExponents() {
        for (bad in listOf("", "-5", "+5", " 5", "5 ", "1e3", "1.2.3", ".", "abc", "1,5.0,0")) {
            assertThrows(MoneyException::class.java, { DecimalText.parseAmount(bad, CurrencyUnit.USD) }, bad)
        }
        assertEquals(150_000L, DecimalText.parseAmount("1,500.00", CurrencyUnit.USD))
        assertEquals(1500L, DecimalText.parseAmount("١٬٥٠٠", CurrencyUnit.IQD))
        assertEquals(1234L, DecimalText.parseAmount("۱۲٫۳۴", CurrencyUnit.USD))
    }
}
