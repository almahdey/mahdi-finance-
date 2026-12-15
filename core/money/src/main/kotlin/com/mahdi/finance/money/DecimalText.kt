package com.mahdi.finance.money

import java.math.BigInteger

/**
 * Parsing of user-typed numbers (R-9). Accepts Western, Arabic-Indic (U+0660–0669) and
 * Extended Arabic-Indic (U+06F0–06F9) digits; `.` or `٫` as the decimal separator; `,` or `٬`
 * as grouping in the integer part (amounts only). No sign, no exponent, no whitespace.
 * Excess decimals are an error (PRECISION), never rounded.
 */
public object DecimalText {
    private const val ARABIC_DECIMAL = '٫'
    private const val ARABIC_GROUPING = '٬'
    public const val MAX_RATE_SCALE: Int = 18
    public const val MAX_RATE_DIGITS: Int = 38

    internal data class Parts(val intPart: String, val fracPart: String)

    private fun mapDigit(c: Char): Char = when (c) {
        in '٠'..'٩' -> '0' + (c - '٠')
        in '۰'..'۹' -> '0' + (c - '۰')
        else -> c
    }

    internal fun split(text: String, allowGrouping: Boolean): Parts {
        val s = buildString(text.length) { text.forEach { append(mapDigit(it)) } }
        if (s.isEmpty()) throw MoneyException(MoneyError.FORMAT)
        var sepIndex = -1
        for (i in s.indices) {
            if (s[i] == '.' || s[i] == ARABIC_DECIMAL) {
                if (sepIndex >= 0) throw MoneyException(MoneyError.FORMAT)
                sepIndex = i
            }
        }
        var intPart = if (sepIndex >= 0) s.substring(0, sepIndex) else s
        val fracPart = if (sepIndex >= 0) s.substring(sepIndex + 1) else ""
        if (allowGrouping) intPart = intPart.filter { it != ',' && it != ARABIC_GROUPING }
        if (intPart.isEmpty()) throw MoneyException(MoneyError.FORMAT)
        if (!intPart.all { it in '0'..'9' } || !fracPart.all { it in '0'..'9' }) {
            throw MoneyException(MoneyError.FORMAT)
        }
        return Parts(intPart, fracPart)
    }

    /** Parses an exact count of 10^-exponent units, unbounded (asset quantities: wei, satoshi). */
    public fun parseUnits(text: String, exponent: Int): BigInteger {
        val p = split(text, allowGrouping = true)
        val frac = p.fracPart.trimEnd('0')
        if (frac.length > exponent) throw MoneyException(MoneyError.PRECISION)
        val whole = BigInteger(p.intPart).multiply(BigInteger.TEN.pow(exponent))
        return if (exponent == 0) whole else whole + BigInteger(frac.padEnd(exponent, '0').ifEmpty { "0" })
    }

    /** Parses a fiat amount into Long minor units of [unit] (R-9, R-10). */
    public fun parseAmount(text: String, unit: CurrencyUnit): Long = Money.toLong(parseUnits(text, unit.exponent))

    /** Parses an asset quantity into atomic units (BigInteger, never Long: ETH has 18 decimals). */
    public fun parseQuantity(text: String, asset: AssetUnit): BigInteger = parseUnits(text, asset.decimals)

    /**
     * Canonical form of a rate or price: > 0, at most 18 fractional digits, at most 38
     * significant digits, no grouping, trailing fractional zeros and leading zeros removed.
     */
    public fun canonicalRate(text: String): String {
        val p = split(text, allowGrouping = false)
        val frac = p.fracPart.trimEnd('0')
        val int = p.intPart.trimStart('0').ifEmpty { "0" }
        if (int == "0" && frac.isEmpty()) throw MoneyException(MoneyError.NON_POSITIVE)
        if (frac.length > MAX_RATE_SCALE) throw MoneyException(MoneyError.SCALE)
        if ((int + frac).trimStart('0').length > MAX_RATE_DIGITS) throw MoneyException(MoneyError.SIZE)
        return if (frac.isEmpty()) int else "$int.$frac"
    }

    /** Exact value of a plain non-negative decimal string (already validated text). */
    internal fun ratioOf(text: String): Ratio {
        val p = split(text, allowGrouping = false)
        val digits = p.intPart + p.fracPart
        return Ratio.of(BigInteger(digits), BigInteger.TEN.pow(p.fracPart.length))
    }
}
