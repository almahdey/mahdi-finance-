package com.mahdi.finance.ui.design

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.mahdi.finance.money.CurrencyUnit
import com.mahdi.finance.ui.Fmt
import com.mahdi.finance.ui.theme.Mf
import com.mahdi.finance.ui.theme.MfType
import com.mahdi.finance.ui.theme.Readex

/**
 * Amount being typed on the keypad. Holds plain ASCII text ("25000", "12.5"); the minor value
 * comes from the same R-9 parser as every other field, so nothing is rounded on the way in.
 */
class AmountEntry(initial: String = "") {
    var text by mutableStateOf(initial)

    fun minor(unit: CurrencyUnit): Long? = (Fmt.parse(text, unit) as? Fmt.Parsed.Ok)?.minor?.takeIf { it > 0 }

    fun press(key: Char, unit: CurrencyUnit) {
        val int = text.substringBefore('.')
        val frac = if (text.contains('.')) text.substringAfter('.') else null
        when (key) {
            '.' -> if (unit.exponent > 0 && frac == null) text = (if (int.isEmpty()) "0" else int) + "."
            'k' -> if (frac == null && int.isNotEmpty() && int != "0" && int.length <= 9 && unit.code != "HRS") text = int + "000"
            else -> {
                if (frac != null) {
                    if (frac.length < unit.exponent) text += key
                } else if (int.length < (if (unit.code == "HRS") 3 else 12)) {
                    text = if (int == "0") key.toString() else int + key
                }
            }
        }
    }

    fun back() {
        text = text.dropLast(1)
    }

    fun clear() {
        text = ""
    }

    /** The typed amount with grouping, for display ("25,000", "12.5"). */
    fun display(): String {
        if (text.isEmpty()) return Fmt.digits("0")
        val int = text.substringBefore('.').ifEmpty { "0" }
        val grouped = int.reversed().chunked(3).joinToString(",").reversed()
        val s = if (text.contains('.')) grouped + "." + text.substringAfter('.') else grouped
        return Fmt.digits(s)
    }
}

/**
 * Number pad laid out like a phone dialler in both languages (1 2 3 on top, left to right).
 * Whole-unit currencies get a "000" key in place of the decimal point.
 */
@Composable
fun Keypad(entry: AmountEntry, unit: CurrencyUnit, modifier: Modifier = Modifier, keyHeight: Dp = 60.dp) {
    val haptic = LocalHapticFeedback.current
    val rows = listOf(listOf('1', '2', '3'), listOf('4', '5', '6'), listOf('7', '8', '9'), listOf(if (unit.exponent == 0) 'k' else '.', '0', '<'))
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            rows.forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { k ->
                        Box(
                            Modifier
                                .weight(1f)
                                .height(keyHeight)
                                .clip(RoundedCornerShape(18.dp))
                                .background(if (k == 'k' || k == '<' || k == '.') Color.Transparent else Color.White.copy(alpha = 0.045f))
                                .clickable(role = Role.Button) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    if (k == '<') entry.back() else entry.press(k, unit)
                                }
                                .testTag("key_$k"),
                            contentAlignment = Alignment.Center,
                        ) {
                            when (k) {
                                '<' -> Icon(Ic.Backspace, "⌫", tint = Mf.textSecondary, modifier = Modifier.size(26.dp))
                                'k' -> Text(Fmt.digits("000"), style = MfType.figure, color = Mf.textSecondary)
                                else -> Text(
                                    Fmt.digits(k.toString()),
                                    style = if (Fmt.arabicDigits) MfType.figure.copy(fontFamily = Readex) else MfType.figure.copy(fontSize = MfType.figure.fontSize * 1.3f),
                                    color = Mf.textPrimary,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
