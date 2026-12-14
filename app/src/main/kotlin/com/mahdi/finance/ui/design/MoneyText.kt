package com.mahdi.finance.ui.design

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.mahdi.finance.data.LedgerService
import com.mahdi.finance.money.CurrencyUnit
import com.mahdi.finance.ui.Fmt
import com.mahdi.finance.ui.theme.Mf
import com.mahdi.finance.ui.theme.Readex
import java.math.BigDecimal
import java.math.RoundingMode

/** Display helpers for money (exact: everything starts from stored minor units). */
object Money2 {
    /** Arabic shows the familiar symbol (د.ع, $); English shows the ISO code. */
    fun label(code: String, arabic: Boolean = Fmt.arabicLayout): String =
        if (arabic) LedgerService.CURRENCY_NAMES[code]?.first ?: code else code

    /** Grouped number with a true minus sign; no currency. */
    fun number(minor: Long, unit: CurrencyUnit, signed: Boolean = false): String {
        val n = Fmt.number(kotlin.math.abs(minor), unit.exponent)
        return when {
            minor < 0 -> "−$n"
            signed && minor > 0 -> "+$n"
            else -> n
        }
    }

    /**
     * Short form for axes and dense readouts: 1.4M / ١٫٤ مليون. One decimal, half-even, display
     * only. Values under ten thousand stay exact.
     */
    fun compact(minor: Long, unit: CurrencyUnit, arabic: Boolean = Fmt.arabicLayout): String {
        val v = BigDecimal.valueOf(minor).movePointLeft(unit.exponent)
        val a = v.abs()
        val (div, en, ar) = when {
            a >= BigDecimal("1000000000") -> Triple(BigDecimal("1000000000"), "B", " مليار")
            a >= BigDecimal("1000000") -> Triple(BigDecimal("1000000"), "M", " مليون")
            a >= BigDecimal("10000") -> Triple(BigDecimal("1000"), "K", " ألف")
            else -> return number(minor, unit)
        }
        val q = a.divide(div, 1, RoundingMode.HALF_EVEN).stripTrailingZeros().toPlainString()
        val body = Fmt.digits(q) + if (arabic) ar else en
        return if (minor < 0) "−$body" else body
    }

    fun masked(): String = "•••••"
}

/**
 * An amount as a number in the figures face (Saira, tabular) with a quieter currency label in the
 * text face. The number is a direction isolate, so RTL text never reorders it; in Arabic the label
 * follows the number (reads 42,460,000 د.ع), in English it precedes it (IQD 42,460,000).
 * With Arabic-Indic digits on, the number uses Readex (Saira has no Arabic-Indic digits).
 */
@Composable
fun MoneyText(
    minor: Long,
    unit: CurrencyUnit,
    style: TextStyle,
    modifier: Modifier = Modifier,
    masked: Boolean = false,
    signed: Boolean = false,
    color: Color = Mf.textPrimary,
    currencyColor: Color = Mf.textTertiary,
    showCurrency: Boolean = true,
    compact: Boolean = false,
    currencyScale: Float = 0.42f,
    minCurrencySize: TextUnit = TextUnit.Unspecified,
) {
    Text(
        moneyString(minor, unit, style, masked, signed, color, currencyColor, showCurrency, compact, currencyScale, minCurrencySize),
        style = style,
        modifier = modifier,
        maxLines = 1,
        softWrap = false,
    )
}

fun moneyString(
    minor: Long,
    unit: CurrencyUnit,
    style: TextStyle,
    masked: Boolean = false,
    signed: Boolean = false,
    color: Color = Mf.textPrimary,
    currencyColor: Color = Mf.textTertiary,
    showCurrency: Boolean = true,
    compact: Boolean = false,
    currencyScale: Float = 0.42f,
    minCurrencySize: TextUnit = TextUnit.Unspecified,
): AnnotatedString {
    val ar = Fmt.arabicLayout
    val num = when {
        masked -> Money2.masked()
        compact -> Money2.compact(minor, unit, ar).let { if (signed && minor > 0) "+$it" else it }
        else -> Money2.number(minor, unit, signed)
    }
    val numStyle = SpanStyle(color = color, fontFamily = if (Fmt.arabicDigits) Readex else style.fontFamily)
    var curSize = (style.fontSize.value * currencyScale).coerceAtLeast(11f)
    if (minCurrencySize != TextUnit.Unspecified) curSize = curSize.coerceAtLeast(minCurrencySize.value)
    val big = style.fontSize.value >= 26f
    val curStyle = SpanStyle(
        color = currencyColor,
        fontFamily = Readex,
        fontWeight = FontWeight.Normal,
        fontSize = curSize.sp,
    )
    return buildAnnotatedString {
        val label = Money2.label(unit.code, ar)
        if (showCurrency && !ar) {
            withStyle(curStyle) { append(label) }
            append(if (big) "\u00A0\u00A0" else "\u00A0") // never breaks between code and number
        }
        withStyle(numStyle) { append(Fmt.LRI); append(num); append(Fmt.PDI) }
        if (showCurrency && ar) {
            append(if (big) "\u00A0\u00A0" else "\u00A0") // never breaks between code and number
            withStyle(curStyle) { append(label) }
        }
    }
}

/** Plain-text version for content descriptions and running text. */
fun moneyPlain(minor: Long, unit: CurrencyUnit, masked: Boolean = false, signed: Boolean = false): String {
    val ar = Fmt.arabicLayout
    val n = if (masked) Money2.masked() else Money2.number(minor, unit, signed)
    val l = Money2.label(unit.code, ar)
    return if (ar) "${Fmt.LRI}$n${Fmt.PDI}\u00A0$l" else "$l\u00A0${Fmt.LRI}$n${Fmt.PDI}"
}

/** Percent with one decimal at most, e.g. 18% / ١٨٪. */
fun percentText(p: Double, signed: Boolean = false): String {
    val r = BigDecimal(p).setScale(if (kotlin.math.abs(p) < 10) 1 else 0, RoundingMode.HALF_EVEN).stripTrailingZeros().toPlainString()
    val s = (if (signed && p > 0) "+" else "") + r.replace("-", "−")
    // Isolated left-to-right, so a sign never jumps to the far side inside Arabic text.
    return Fmt.LRI + Fmt.digits(s) + (if (Fmt.arabicDigits) "٪" else "%") + Fmt.PDI
}
