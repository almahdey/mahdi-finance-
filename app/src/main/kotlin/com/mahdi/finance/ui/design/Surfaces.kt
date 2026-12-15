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
import androidx.compose.ui.graphics.StrokeCap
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

/**
 * The instrument console: the one framed surface on Home. Layered glass (no backdrop blur on
 * Android Compose), a gold bloom behind the reading, a light edge along the top, and four
 * corner brackets like the frame of a head-up display. Used once per screen at most.
 */
fun Modifier.console(shape: Shape = RoundedCornerShape(26.dp)): Modifier = this
    .clip(shape)
    .drawBehind {
        val rtl = layoutDirection == LayoutDirection.Rtl
        // Depth: graphite glass, darker towards the bottom.
        drawRect(Brush.verticalGradient(listOf(Color(0xFF161C29).copy(alpha = 0.86f), Color(0xFF0B0F17).copy(alpha = 0.78f))))
        // Bloom behind the number, on the reading side.
        drawRect(
            Brush.radialGradient(
                listOf(Mf.gold.copy(alpha = 0.16f), Mf.gold.copy(alpha = 0.04f), Color.Transparent),
                center = Offset(if (rtl) size.width * 0.72f else size.width * 0.28f, size.height * 0.34f),
                radius = size.width * 0.62f,
            ),
        )
        // Cool counter-light from the far corner.
        drawRect(
            Brush.radialGradient(
                listOf(Mf.electric.copy(alpha = 0.07f), Color.Transparent),
                center = Offset(if (rtl) 0f else size.width, size.height),
                radius = size.width * 0.55f,
            ),
        )
        // Top edge light.
        drawLine(
            Brush.horizontalGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.16f), Color.Transparent)),
            Offset(size.width * 0.08f, 0.5.dp.toPx()), Offset(size.width * 0.92f, 0.5.dp.toPx()), 1.dp.toPx(),
        )
        // Corner brackets.
        val l = 14.dp.toPx()
        val i = 9.dp.toPx()
        val w = 1.5.dp.toPx()
        val c = Mf.gold.copy(alpha = 0.55f)
        listOf(Offset(i, i) to Offset(1f, 1f), Offset(size.width - i, i) to Offset(-1f, 1f), Offset(i, size.height - i) to Offset(1f, -1f), Offset(size.width - i, size.height - i) to Offset(-1f, -1f))
            .forEach { (p, d) ->
                drawLine(c, p, Offset(p.x + d.x * l, p.y), w, cap = StrokeCap.Round)
                drawLine(c, p, Offset(p.x, p.y + d.y * l), w, cap = StrokeCap.Round)
            }
    }
    .border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.10f), Color.White.copy(alpha = 0.02f))), shape)
