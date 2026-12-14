package com.mahdi.finance.ui

import com.mahdi.finance.money.CurrencyUnit
import com.mahdi.finance.money.DecimalText
import com.mahdi.finance.money.MoneyException
import java.math.BigInteger

/** Exact display of stored minor units (no floating point): IQD whole dinars, USD 2 decimals. */
object Fmt {
    const val LRI = '⁦'
    const val PDI = '⁩'
    var arabicDigits: Boolean = false
    var arabicLayout: Boolean = false

    fun number(minor: Long, exponent: Int, grouping: Boolean = true): String {
        val neg = minor < 0
        val abs = BigInteger.valueOf(minor).abs().toString().padStart(exponent + 1, '0')
        val intPart = abs.substring(0, abs.length - exponent)
        val frac = abs.substring(abs.length - exponent)
        val grouped = if (grouping) intPart.reversed().chunked(3).joinToString(",").reversed() else intPart
        val s = (if (neg) "-" else "") + grouped + (if (exponent > 0) ".$frac" else "")
        return digits(s)
    }

    fun digits(s: String): String = if (!arabicDigits) s else buildString {
        s.forEach { c ->
            append(
                when (c) {
                    in '0'..'9' -> '٠' + (c - '0')
                    '.' -> '٫'
                    ',' -> '٬'
                    else -> c
                },
            )
        }
    }

    /** Amount with currency code; the number is a direction isolate so RTL text never reorders it. */
    fun money(minor: Long, unit: CurrencyUnit, masked: Boolean = false, signed: Boolean = false): String {
        if (masked) return if (arabicLayout) "••••• ${unit.code}" else "${unit.code} •••••"
        val n = number(minor, unit.exponent)
        val body = if (signed && minor > 0) "+$n" else n
        return if (arabicLayout) "$LRI$body$PDI ${unit.code}" else "${unit.code} $LRI$body$PDI"
    }

    /** Plain editable text for a minor amount (no grouping, Western digits). */
    fun editable(minor: Long, exponent: Int): String {
        val abs = BigInteger.valueOf(minor).abs().toString().padStart(exponent + 1, '0')
        val i = abs.substring(0, abs.length - exponent)
        val f = abs.substring(abs.length - exponent).trimEnd('0')
        return if (f.isEmpty()) i else "$i.$f"
    }

    sealed interface Parsed {
        data class Ok(val minor: Long) : Parsed
        data class Err(val code: String) : Parsed
        data object Empty : Parsed
    }

    /** R-9 parsing; whitespace is trimmed before parsing. */
    fun parse(text: String, unit: CurrencyUnit): Parsed {
        val t = text.trim().replace(" ", "")
        if (t.isEmpty()) return Parsed.Empty
        return try {
            Parsed.Ok(DecimalText.parseAmount(t, unit))
        } catch (e: MoneyException) {
            Parsed.Err(e.error.name)
        }
    }
}
