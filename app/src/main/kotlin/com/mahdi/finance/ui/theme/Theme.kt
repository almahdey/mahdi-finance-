package com.mahdi.finance.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mahdi.finance.R

/**
 * "Command center" tokens. Deep-space black and graphite carry the interface; metallic gold is the
 * signature (brand, primary action, the present moment); electric blue and teal appear only on a
 * selected data state; green and red only for money moving in or out, always with a sign or word.
 */
object Mf {
    val bg = Color(0xFF05070C)
    val bgDeep = Color(0xFF020306)
    val surface1 = Color(0xFF0D1119)
    val surface2 = Color(0xFF131925)
    val surface3 = Color(0xFF1B2231)
    val outline = Color(0x1FFFFFFF)
    val hairline = Color(0x12FFFFFF)
    val textPrimary = Color(0xFFEEECE6)
    val textSecondary = Color(0xFFA4AAB6)
    val textTertiary = Color(0xFF747C8A)
    val gold = Color(0xFFD9B670)
    val goldBright = Color(0xFFF4DFA8)
    val goldDim = Color(0xFF8C6E39)
    val onGold = Color(0xFF1C1405)
    val positive = Color(0xFF41D49B)
    val negative = Color(0xFFFF6E7A)
    val warning = Color(0xFFF2B451)
    /** Chart marks for money in / out: kept inside the dark-mode lightness band; always paired with labels. */
    val inMark = Color(0xFF2FB487)
    val outMark = Color(0xFFE5525E)
    val electric = Color(0xFF5E9BFF)
    val teal = Color(0xFF38D7C9)
    val forecast = electric
    val series = listOf(gold, electric, teal, Color(0xFFB79CFF), Color(0xFFF08A5D), positive, Color(0xFFD9CFA9), Color(0xFF8A93A3))

    /** Metallic gold, lit from the top-leading corner. */
    val goldMetal: Brush get() = Brush.linearGradient(listOf(goldBright, gold, Color(0xFFA9843F)))
}

val Readex = FontFamily(
    Font(R.font.readex_light, FontWeight.Light),
    Font(R.font.readex_regular, FontWeight.Normal),
    Font(R.font.readex_medium, FontWeight.Medium),
    Font(R.font.readex_semibold, FontWeight.SemiBold),
)

/** Numerals only (tabular, slightly condensed). Has no Arabic glyphs: labels stay in [Readex]. */
val Saira = FontFamily(
    Font(R.font.saira_light, FontWeight.Light),
    Font(R.font.saira_regular, FontWeight.Normal),
    Font(R.font.saira_medium, FontWeight.Medium),
    Font(R.font.saira_semibold, FontWeight.SemiBold),
)

private val trim = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None)

private fun t(size: Int, weight: FontWeight, line: Int, family: FontFamily = Readex, tracking: Double = 0.0) =
    TextStyle(fontFamily = family, fontWeight = weight, fontSize = size.sp, lineHeight = line.sp, letterSpacing = tracking.sp, lineHeightStyle = trim)

/** Type scale: one family for words, one for figures. */
object MfType {
    val hero = t(44, FontWeight.Light, 50, Saira).copy(fontFeatureSettings = "tnum")
    val figureLarge = t(30, FontWeight.Light, 36, Saira).copy(fontFeatureSettings = "tnum")
    val figure = t(20, FontWeight.Normal, 26, Saira).copy(fontFeatureSettings = "tnum")
    val figureSmall = t(15, FontWeight.Medium, 20, Saira).copy(fontFeatureSettings = "tnum")
    val display = t(28, FontWeight.Medium, 36)
    val title = t(22, FontWeight.Medium, 30)
    val heading = t(17, FontWeight.Medium, 24)
    val body = t(15, FontWeight.Normal, 22)
    val bodyStrong = t(15, FontWeight.Medium, 22)
    val caption = t(13, FontWeight.Normal, 18)
    val micro = t(12, FontWeight.Normal, 16)
}

private val scheme = darkColorScheme(
    primary = Mf.gold,
    onPrimary = Mf.onGold,
    primaryContainer = Mf.goldDim,
    onPrimaryContainer = Mf.textPrimary,
    secondary = Mf.teal,
    onSecondary = Mf.bg,
    secondaryContainer = Mf.surface3,
    onSecondaryContainer = Mf.textPrimary,
    tertiary = Mf.electric,
    background = Mf.bg,
    onBackground = Mf.textPrimary,
    surface = Mf.bg,
    onSurface = Mf.textPrimary,
    surfaceVariant = Mf.surface2,
    onSurfaceVariant = Mf.textSecondary,
    surfaceContainerLowest = Mf.bg,
    surfaceContainerLow = Mf.surface1,
    surfaceContainer = Mf.surface1,
    surfaceContainerHigh = Mf.surface2,
    surfaceContainerHighest = Mf.surface3,
    surfaceBright = Mf.surface3,
    outline = Mf.outline,
    outlineVariant = Mf.hairline,
    error = Mf.negative,
    onError = Mf.bg,
    scrim = Color(0xCC000000),
)

private val typography = Typography().let { d ->
    fun TextStyle.r(w: FontWeight? = null) = copy(fontFamily = Readex, fontWeight = w ?: fontWeight, lineHeightStyle = trim)
    d.copy(
        displayLarge = d.displayLarge.r(FontWeight.Light),
        displayMedium = d.displayMedium.r(FontWeight.Light),
        displaySmall = MfType.figureLarge,
        headlineLarge = d.headlineLarge.r(FontWeight.Normal),
        headlineMedium = d.headlineMedium.r(FontWeight.Normal),
        headlineSmall = MfType.title,
        titleLarge = MfType.title,
        titleMedium = MfType.heading,
        titleSmall = d.titleSmall.r(FontWeight.Medium),
        bodyLarge = MfType.body,
        bodyMedium = d.bodyMedium.r(),
        bodySmall = MfType.caption,
        labelLarge = d.labelLarge.r(FontWeight.Medium),
        labelMedium = d.labelMedium.r(FontWeight.Medium),
        labelSmall = MfType.micro,
    )
}

/** Kept for screens that show an inline amount in running text. */
val AmountStyle = TextStyle(fontFamily = Saira, fontFeatureSettings = "tnum", fontWeight = FontWeight.Normal)

@Composable
fun MahdiTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = scheme,
        typography = typography,
        shapes = Shapes(
            extraSmall = RoundedCornerShape(8.dp),
            small = RoundedCornerShape(12.dp),
            medium = RoundedCornerShape(18.dp),
            large = RoundedCornerShape(26.dp),
            extraLarge = RoundedCornerShape(32.dp),
        ),
        content = content,
    )
}
