package com.mahdi.finance.ui.design

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.mahdi.finance.ui.theme.Mf

/**
 * The backdrop of every primary screen: deep space with two faint light sources, warm gold
 * above the leading edge (where the eye starts) and a cold electric haze low on the trailing side.
 * Drawn once behind the content; nothing animates.
 */
@Composable
fun Atmosphere(modifier: Modifier = Modifier, warm: Float = 1f, content: @Composable BoxScope.() -> Unit) {
    Box(
        modifier.fillMaxSize().background(Mf.bg).drawBehind {
            val rtl = layoutDirection == LayoutDirection.Rtl
            val lead = if (rtl) size.width else 0f
            val trail = size.width - lead
            drawRect(
                Brush.radialGradient(
                    listOf(Mf.gold.copy(alpha = 0.11f * warm), Mf.gold.copy(alpha = 0.03f * warm), Color.Transparent),
                    center = Offset(lead * 0.8f + trail * 0.2f, -size.width * 0.15f),
                    radius = size.width * 1.15f,
                ),
            )
            drawRect(
                Brush.radialGradient(
                    listOf(Mf.electric.copy(alpha = 0.055f), Color.Transparent),
                    center = Offset(trail, size.height * 0.78f),
                    radius = size.width * 1.0f,
                ),
            )
        },
        content = content,
    )
}

/**
 * A plane of tinted glass: a faint top-lit fill and a light edge that is bright on top and
 * disappears toward the bottom. Used for sheets and the few panels that must float; most
 * content sits directly on the atmosphere without a container.
 */
fun Modifier.glass(shape: Shape = RoundedCornerShape(24.dp), level: Float = 1f): Modifier = this
    .clip(shape)
    .background(Brush.verticalGradient(listOf(Color(0xFF1A2130).copy(alpha = 0.78f * level), Color(0xFF111620).copy(alpha = 0.70f * level))))
    .border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.13f), Color.White.copy(alpha = 0.025f))), shape)

/** A quiet well for inputs and chips: no edge light, just a darker recess. */
fun Modifier.well(shape: Shape = RoundedCornerShape(16.dp)): Modifier = this
    .clip(shape)
    .background(Color.White.copy(alpha = 0.045f))

/** Gold glass edge for the one element that needs attention. */
fun Modifier.goldEdge(shape: Shape = RoundedCornerShape(24.dp)): Modifier = this
    .border(1.dp, Brush.verticalGradient(listOf(Mf.gold.copy(alpha = 0.55f), Mf.gold.copy(alpha = 0.05f))), shape)

/**
 * Stops touches from reaching whatever lies beneath an overlay. Unlike an empty `clickable`, it
 * adds no semantics, so TalkBack still reads the overlay's content item by item.
 */
fun Modifier.blockTouches(): Modifier = pointerInput(Unit) { detectTapGestures { } }
