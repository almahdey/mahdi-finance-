package com.mahdi.finance.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** "Dark Premium" tokens (06 §3.1). Gold is a restrained accent, never a gain/loss colour. */
object Mf {
    val bg = Color(0xFF0E0F11)
    val surface1 = Color(0xFF16181B)
    val surface2 = Color(0xFF1E2125)
    val surface3 = Color(0xFF262A2F)
    val outline = Color(0xFF33383F)
    val textPrimary = Color(0xFFECEDEE)
    val textSecondary = Color(0xFFA3A8AF)
    val textTertiary = Color(0xFF6B7178)
    val gold = Color(0xFFC9A45C)
    val goldBright = Color(0xFFE2C27D)
    val goldDim = Color(0xFF8C7340)
    val positive = Color(0xFF4FB286)
    val negative = Color(0xFFE0645C)
    val warning = Color(0xFFE08A3C)
    val forecast = Color(0xFF7FA7D9)
    val series = listOf(gold, Color(0xFF7FA7D9), Color(0xFF4FB286), Color(0xFFB98ACF), Color(0xFFE08A3C), Color(0xFF5FB7C4), Color(0xFFD3C4A0), Color(0xFF8F96A0))
}

private val scheme = darkColorScheme(
    primary = Mf.gold,
    onPrimary = Color(0xFF1A1407),
    primaryContainer = Mf.goldDim,
    onPrimaryContainer = Mf.textPrimary,
    secondary = Mf.textSecondary,
    onSecondary = Mf.bg,
    secondaryContainer = Mf.surface3,
    onSecondaryContainer = Mf.textPrimary,
    tertiary = Mf.forecast,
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
    outline = Mf.outline,
    outlineVariant = Mf.outline,
    error = Mf.negative,
    onError = Mf.bg,
)

private val typography = Typography().let { t ->
    t.copy(
        displaySmall = t.displaySmall.copy(fontWeight = FontWeight.SemiBold, fontSize = 34.sp, fontFeatureSettings = "tnum"),
        headlineSmall = t.headlineSmall.copy(fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"),
        titleLarge = t.titleLarge.copy(fontWeight = FontWeight.SemiBold, fontSize = 21.sp, fontFeatureSettings = "tnum"),
        titleMedium = t.titleMedium.copy(fontWeight = FontWeight.Medium),
        bodyLarge = t.bodyLarge.copy(fontFeatureSettings = "tnum"),
        bodyMedium = t.bodyMedium.copy(fontFeatureSettings = "tnum"),
    )
}

val AmountStyle = TextStyle(fontFeatureSettings = "tnum", fontWeight = FontWeight.Medium)

@Composable
fun MahdiTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = scheme,
        typography = typography,
        shapes = Shapes(
            small = RoundedCornerShape(10.dp),
            medium = RoundedCornerShape(16.dp),
            large = RoundedCornerShape(22.dp),
        ),
        content = content,
    )
}
