package com.mahdi.finance.ui.design

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import com.mahdi.finance.ui.theme.Mf
import com.mahdi.finance.ui.theme.MfType
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/*
 * Instruments. Every chart here draws in absolute coordinates, so time runs left to right in
 * both languages (a rising line reads as rising). Marks follow one grammar: 2dp lines with round
 * joins, ≥8dp markers with a surface ring, thin columns with rounded data ends, hairline axes,
 * dashed only for what is expected or projected. Labels use text inks, never the series colour.
 */

/** The "now" light: a soft halo, a surface ring and a gold core. Shared by every instrument. */
fun DrawScope.drawNow(c: Offset, scale: Float = 1f, color: Color = Mf.gold) {
    val r = 4.5.dp.toPx() * scale
    drawCircle(Brush.radialGradient(listOf(color.copy(alpha = 0.38f), color.copy(alpha = 0.0f)), center = c, radius = r * 5f), radius = r * 5f, center = c)
    drawCircle(Mf.bg, radius = r + 2.dp.toPx(), center = c)
    drawCircle(color, radius = r, center = c)
    drawCircle(Mf.goldBright.copy(alpha = 0.9f), radius = r * 0.45f, center = c)
}

private fun DrawScope.label(tm: TextMeasurer, text: String, style: TextStyle, x: Float, y: Float, color: Color, align: Float = 0.5f) {
    val r = tm.measure(text, style.copy(color = color))
    val left = (x - r.size.width * align).coerceIn(0f, max(0f, size.width - r.size.width))
    drawText(r, topLeft = Offset(left, y))
}

/**
 * Net position over time ending at a glowing "now", optionally continued by a dashed projection
 * and a faint cone spanning the best and worst pace seen in the history. [selected] is the scrubbed
 * point (teal hairline); dragging or tapping reports the nearest index, release reports null.
 */
@Composable
fun Trajectory(
    values: List<Long>,
    axis: List<String>,
    modifier: Modifier = Modifier,
    projection: Long? = null,
    coneLow: Long? = null,
    coneHigh: Long? = null,
    projectionLabel: String? = null,
    selected: Int? = null,
    onSelect: (Int?) -> Unit = {},
    description: String = "",
    height: Dp = 176.dp,
    valueLabel: ((Long) -> String)? = null,
) {
    val tm = rememberTextMeasurer()
    val haptic = LocalHapticFeedback.current
    val n = values.size
    val style = MfType.micro
    val futureShare = if (projection != null) 0.22f else 0.04f
    fun xOf(i: Int, w: Float) = if (n <= 1) w * (1f - futureShare) else i * (w * (1f - futureShare)) / (n - 1)
    fun indexAt(x: Float, w: Float): Int = if (n <= 1) 0 else ((x / (w * (1f - futureShare))) * (n - 1)).let { kotlin.math.round(it).toInt() }.coerceIn(0, n - 1)
    val last = remember { intArrayOf(-1) }
    Canvas(
        modifier
            .fillMaxWidth()
            .height(height)
            .semantics { contentDescription = description }
            .pointerInput(n) {
                detectTapGestures(onPress = { o ->
                    val i = indexAt(o.x, size.width.toFloat())
                    onSelect(i)
                    tryAwaitRelease()
                    onSelect(null)
                })
            }
            .pointerInput(n) {
                detectHorizontalDragGestures(
                    onDragStart = { o -> last[0] = indexAt(o.x, size.width.toFloat()); onSelect(last[0]) },
                    onDragEnd = { last[0] = -1; onSelect(null) },
                    onDragCancel = { last[0] = -1; onSelect(null) },
                ) { change, _ ->
                    val i = indexAt(change.position.x, size.width.toFloat())
                    if (i != last[0]) {
                        last[0] = i
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelect(i)
                    }
                }
            },
    ) {
        if (n == 0) return@Canvas
        val axisH = 22.dp.toPx()
        val plotTop = 14.dp.toPx()
        val plotBottom = size.height - axisH - 10.dp.toPx()
        val all = values + listOfNotNull(projection, coneLow, coneHigh)
        var lo = all.min().toDouble()
        var hi = all.max().toDouble()
        if (hi - lo < 1.0) { hi += 1.0; lo -= 1.0 }
        val pad = (hi - lo) * 0.14
        lo -= pad; hi += pad
        fun yOf(v: Long) = (plotBottom - ((v - lo) / (hi - lo)) * (plotBottom - plotTop)).toFloat()
        val w = size.width
        val pts = values.mapIndexed { i, v -> Offset(xOf(i, w), yOf(v)) }
        val now = pts.last()

        // Horizon: a hairline floor and the "now" plumb line.
        val floorY = plotBottom + 6.dp.toPx()
        drawLine(Mf.outline, Offset(0f, floorY), Offset(w, floorY), 1.dp.toPx())
        // Scale: the highest and lowest recorded values as faint guides, so a small change never
        // looks like a cliff (the range is fitted to the data, not to zero).
        if (valueLabel != null && n > 1) {
            val hiV = values.max()
            val loV = values.min()
            listOf(hiV, loV).distinct().forEach { v ->
                val y = yOf(v)
                drawLine(Mf.outline.copy(alpha = 0.7f), Offset(0f, y), Offset(w, y), 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(1.dp.toPx(), 4.dp.toPx())))
                // On a dark plate, so the reading stays legible where the line passes under it.
                val r = tm.measure(valueLabel(v), style.copy(color = Mf.textTertiary))
                val top = max(0f, y - 15.dp.toPx())
                drawRoundRect(Mf.bg.copy(alpha = 0.82f), Offset(0f, top - 1.dp.toPx()), Size(r.size.width + 8.dp.toPx(), r.size.height + 2.dp.toPx()), CornerRadius(4.dp.toPx()))
                drawText(r, topLeft = Offset(4.dp.toPx(), top))
            }
        }
        drawLine(Brush.verticalGradient(listOf(Mf.gold.copy(alpha = 0.0f), Mf.gold.copy(alpha = 0.55f)), startY = now.y, endY = floorY), Offset(now.x, now.y), Offset(now.x, floorY), 1.dp.toPx())

        // Area wash and the line itself (cool past warming into gold).
        val line = Path().apply {
            moveTo(pts[0].x, pts[0].y)
            for (i in 1 until pts.size) {
                val p0 = pts[i - 1]
                val p1 = pts[i]
                val cx = (p0.x + p1.x) / 2f
                cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
            }
        }
        if (pts.size > 1) {
            val area = Path().apply { addPath(line); lineTo(now.x, floorY); lineTo(pts[0].x, floorY); close() }
            drawPath(area, Brush.verticalGradient(listOf(Mf.gold.copy(alpha = 0.10f), Color.Transparent), startY = plotTop, endY = floorY))
            drawPath(
                line,
                Brush.horizontalGradient(listOf(Mf.textTertiary.copy(alpha = 0.7f), Mf.textSecondary, Mf.gold), startX = 0f, endX = now.x),
                style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }

        // Projection: cone first (very faint), then the dashed path to the projected point.
        if (projection != null) {
            val endX = w - 10.dp.toPx()
            if (coneLow != null && coneHigh != null) {
                val cone = Path().apply { moveTo(now.x, now.y); lineTo(endX, yOf(coneHigh)); lineTo(endX, yOf(coneLow)); close() }
                drawPath(cone, Brush.horizontalGradient(listOf(Mf.gold.copy(alpha = 0.10f), Mf.gold.copy(alpha = 0.02f)), startX = now.x, endX = endX))
            }
            val pe = Offset(endX, yOf(projection))
            drawLine(Mf.gold.copy(alpha = 0.65f), now, pe, 1.5.dp.toPx(), cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx())))
            drawCircle(Mf.bg, 4.dp.toPx(), pe)
            drawCircle(Mf.gold.copy(alpha = 0.8f), 4.dp.toPx(), pe, style = Stroke(1.5.dp.toPx()))
        }

        // Scrub: teal hairline and marker on the chosen point.
        if (selected != null && selected in pts.indices) {
            val p = pts[selected]
            drawLine(Mf.teal.copy(alpha = 0.6f), Offset(p.x, plotTop - 6.dp.toPx()), Offset(p.x, floorY), 1.dp.toPx())
            drawCircle(Mf.bg, 6.dp.toPx(), p)
            drawCircle(Mf.teal, 4.dp.toPx(), p)
        }
        drawNow(now)

        // Axis labels: first, "now", projection; sparse by design.
        val ly = floorY + 6.dp.toPx()
        axis.forEachIndexed { i, s ->
            if (s.isEmpty()) return@forEachIndexed
            val x = when {
                i < n -> xOf(i, w)
                else -> w - 10.dp.toPx()
            }
            val isNow = i == n - 1
            label(tm, s, style, x, ly, if (isNow) Mf.gold else Mf.textTertiary, if (i == 0) 0f else if (i >= n) 1f else 0.5f)
        }
        if (projection != null && projectionLabel != null) {
            // At the projected end, above the cone, so it names the point and never sits on the line.
            val above = yOf(coneHigh ?: projection)
            label(tm, projectionLabel, style, w - 10.dp.toPx(), max(0f, above - 20.dp.toPx()), Mf.textSecondary, 1f)
        }
    }
}

/** A step on the known-future cash path. */
data class PathStep(val day: Int, val delta: Long, val expected: Boolean)

/**
 * Cash from today to the end of the horizon, stepping at each known payment: down for what you
 * will pay (solid), up for what you expect to receive (dashed, it is not certain). Starts at the
 * "now" light. Days run left to right.
 */
@Composable
fun CashPath(start: Long, steps: List<PathStep>, days: Int, modifier: Modifier = Modifier, description: String = "", height: Dp = 92.dp) {
    Canvas(modifier.fillMaxWidth().height(height).semantics { contentDescription = description }) {
        val w = size.width
        val top = 10.dp.toPx()
        val bottom = size.height - 12.dp.toPx()
        val sorted = steps.sortedBy { it.day }
        var run = start
        val levels = mutableListOf(start)
        sorted.forEach { run += it.delta; levels += run }
        val lo = min(0L, levels.min()).toDouble()
        val hi = levels.max().toDouble().let { if (it - lo < 1) lo + 1 else it }
        fun y(v: Long) = (bottom - ((v - lo) / (hi - lo)) * (bottom - top)).toFloat()
        val x0 = 8.dp.toPx()
        val x1 = w - 8.dp.toPx()
        fun x(d: Int) = x0 + (x1 - x0) * (d.toFloat() / max(1, days))
        // Zero line if the path dips toward it.
        if (lo < 0) drawLine(Mf.negative.copy(alpha = 0.35f), Offset(x0, y(0)), Offset(x1, y(0)), 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 3.dp.toPx())))
        drawLine(Mf.hairline, Offset(x0, bottom + 6.dp.toPx()), Offset(x1, bottom + 6.dp.toPx()), 1.dp.toPx())
        // A faint wash under the path: the height of the money itself, down to zero.
        val wash = Path().apply {
            var c = start
            var px = x0
            moveTo(x0, y(start))
            sorted.forEach { st ->
                val sx = x(st.day).coerceAtLeast(px)
                lineTo(sx, y(c))
                c += st.delta
                lineTo(sx, y(c))
                px = sx
            }
            lineTo(x1, y(c))
            lineTo(x1, y(max(0L, lo.toLong())))
            lineTo(x0, y(max(0L, lo.toLong())))
            close()
        }
        drawPath(wash, Brush.verticalGradient(listOf(Mf.gold.copy(alpha = 0.09f), Color.Transparent), startY = top, endY = bottom))
        var cur = start
        var cx = x0
        val stroke = 2.dp.toPx()
        sorted.forEach { s ->
            val sx = x(s.day).coerceAtLeast(cx)
            drawLine(Mf.textSecondary, Offset(cx, y(cur)), Offset(sx, y(cur)), stroke, cap = StrokeCap.Round)
            val next = cur + s.delta
            val c = if (s.delta >= 0) Mf.inMark else Mf.outMark
            drawLine(
                c, Offset(sx, y(cur)), Offset(sx, y(next)), stroke, cap = StrokeCap.Round,
                pathEffect = if (s.expected) PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx())) else null,
            )
            drawCircle(c, 3.dp.toPx(), Offset(sx, bottom + 6.dp.toPx()))
            cur = next
            cx = sx
        }
        drawLine(Mf.textSecondary, Offset(cx, y(cur)), Offset(x1, y(cur)), stroke, cap = StrokeCap.Round)
        drawCircle(Mf.bg, 5.dp.toPx(), Offset(x1, y(cur)))
        drawCircle(Mf.textPrimary, 3.5.dp.toPx(), Offset(x1, y(cur)))
        drawNow(Offset(x0, y(start)), 0.85f)
    }
}

/**
 * Bullet bar: one measure against its own track, with an optional notch for a reference value
 * (same point last month, a limit). Fill over the reference is drawn in the alert colour.
 */
@Composable
fun BulletBar(value: Long, scaleMax: Long, color: Color, modifier: Modifier = Modifier, reference: Long? = null, limit: Long? = null, thickness: Dp = 8.dp) {
    Canvas(modifier.fillMaxWidth().height(thickness + 8.dp)) {
        val h = thickness.toPx()
        val cy = size.height / 2f
        val w = size.width
        val rtl = layoutDirection == androidx.compose.ui.unit.LayoutDirection.Rtl
        val m = max(1L, max(scaleMax, max(value, max(reference ?: 0L, limit ?: 0L)))).toFloat()
        fun px(v: Long) = (v.coerceAtLeast(0L) / m) * w
        fun at(x: Float) = if (rtl) w - x else x
        drawRoundRect(Color.White.copy(alpha = 0.06f), Offset(0f, cy - h / 2), Size(w, h), CornerRadius(h / 2))
        val fw = px(value)
        if (fw > 0f) {
            val left = if (rtl) w - fw else 0f
            drawRoundRect(color, Offset(left, cy - h / 2), Size(max(fw, h), h), CornerRadius(h / 2))
            if (limit != null && value > limit) {
                val lw = px(limit)
                val l2 = if (rtl) w - fw else lw
                drawRoundRect(Mf.outMark, Offset(l2, cy - h / 2), Size(fw - lw, h), CornerRadius(h / 2))
            }
        }
        reference?.let {
            val x = at(px(it))
            drawLine(Mf.textPrimary.copy(alpha = 0.85f), Offset(x, cy - h / 2 - 4.dp.toPx()), Offset(x, cy + h / 2 + 4.dp.toPx()), 2.dp.toPx(), cap = StrokeCap.Round)
        }
        limit?.let {
            val x = at(px(it))
            drawLine(Mf.textSecondary, Offset(x, cy - h / 2 - 3.dp.toPx()), Offset(x, cy + h / 2 + 3.dp.toPx()), 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 2.dp.toPx())))
        }
    }
}

/** A bucket of the income/spending instrument. */
data class FlowCol(val label: String, val income: Long, val spending: Long)

/**
 * Paired columns per period: money in (left of the pair) and money out, sharing one baseline.
 * The chosen period stays lit; the others recede. Tap picks a period.
 */
@Composable
fun FlowColumns(cols: List<FlowCol>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier, description: String = "", height: Dp = 132.dp) {
    val tm = rememberTextMeasurer()
    val haptic = LocalHapticFeedback.current
    Canvas(
        modifier.fillMaxWidth().height(height).semantics { contentDescription = description }
            .pointerInput(cols.size) {
                detectTapGestures { o ->
                    if (cols.isEmpty()) return@detectTapGestures
                    val slot = size.width.toFloat() / cols.size
                    val i = (o.x / slot).toInt().coerceIn(0, cols.lastIndex)
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSelect(i)
                }
            },
    ) {
        if (cols.isEmpty()) return@Canvas
        val slot = size.width / cols.size
        // Axis labels must never run together ("تشرين الأولتشرين الثاني"): one line if every
        // label fits its slot, else two lines, else only every k-th label plus the chosen one.
        val wide = cols.maxOf { tm.measure(it.label, MfType.micro).size.width }.toFloat()
        val fits1 = wide <= slot - 4.dp.toPx()
        val wrapped = cols.map { tm.measure(it.label, MfType.micro, constraints = Constraints(maxWidth = max(1, (slot - 2.dp.toPx()).toInt())), maxLines = 2) }
        val fits2 = !fits1 && wrapped.indices.none { k -> wrapped[k].hasVisualOverflow || wrapped[k].lineCount > cols[k].label.trim().split(' ').size } && wrapped.all { r -> (0 until r.lineCount).all { r.getLineRight(it) - r.getLineLeft(it) <= slot - 2.dp.toPx() } }
        val every = if (fits1 || fits2) 1 else kotlin.math.ceil(wide / (slot - 4.dp.toPx())).toInt().coerceAtLeast(2)
        val axisH = if (fits2) 32.dp.toPx() else 20.dp.toPx()
        val base = size.height - axisH
        val top = 6.dp.toPx()
        val m = max(1L, cols.maxOf { max(it.income, it.spending) }).toFloat()
        val bw = min(10.dp.toPx(), slot / 3.2f)
        val gap = 2.dp.toPx()
        val r = min(4.dp.toPx(), bw / 2)
        drawLine(Mf.outline, Offset(0f, base), Offset(size.width, base), 1.dp.toPx())
        cols.forEachIndexed { i, c ->
            val on = i == selected
            val cx = slot * i + slot / 2f
            val a = if (on) 1f else 0.55f
            // Rounded data end, square foot: the rect runs past the baseline and is clipped there.
            clipRect(bottom = base) {
                if (c.income > 0) {
                    val h = max(2.dp.toPx(), (c.income / m) * (base - top))
                    drawRoundRect(Mf.inMark.copy(alpha = a), Offset(cx - bw - gap / 2, base - h), Size(bw, h + r), CornerRadius(r))
                }
                if (c.spending > 0) {
                    val h = max(2.dp.toPx(), (c.spending / m) * (base - top))
                    drawRoundRect(Mf.outMark.copy(alpha = a), Offset(cx + gap / 2, base - h), Size(bw, h + r), CornerRadius(r))
                }
            }
            if (on) drawLine(Mf.teal, Offset(cx - bw - 4.dp.toPx(), base + 2.dp.toPx()), Offset(cx + bw + 4.dp.toPx(), base + 2.dp.toPx()), 2.dp.toPx(), cap = StrokeCap.Round)
            val tc = if (on) Mf.textPrimary else Mf.textTertiary
            when {
                fits2 -> {
                    val r = tm.measure(c.label, MfType.micro.copy(color = tc, textAlign = TextAlign.Center), constraints = Constraints.fixedWidth(max(1, (slot - 2.dp.toPx()).toInt())), maxLines = 2)
                    drawText(r, topLeft = Offset(slot * i + 1.dp.toPx(), base + 5.dp.toPx()))
                }
                on || (cols.lastIndex - i) % every == 0 && abs(i - selected) >= every -> label(tm, c.label, MfType.micro, cx, base + 5.dp.toPx(), tc)
            }
        }
    }
}

/**
 * Spending per day across a month, with today lit and future days carrying pips for known
 * payments. Tap a day to pick it (null clears).
 */
@Composable
fun DayStrip(
    values: List<Long>,
    today: Int,
    modifier: Modifier = Modifier,
    selected: Int? = null,
    onSelect: (Int?) -> Unit = {},
    pips: Set<Int> = emptySet(),
    description: String = "",
    height: Dp = 72.dp,
) {
    val haptic = LocalHapticFeedback.current
    Canvas(
        modifier.fillMaxWidth().height(height).semantics { contentDescription = description }
            .pointerInput(values.size, selected) {
                detectTapGestures { o ->
                    if (values.isEmpty()) return@detectTapGestures
                    val slot = size.width.toFloat() / values.size
                    val i = (o.x / slot).toInt().coerceIn(0, values.lastIndex)
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSelect(if (i == selected || i > today) null else i)
                }
            },
    ) {
        if (values.isEmpty()) return@Canvas
        val base = size.height - 10.dp.toPx()
        val top = 4.dp.toPx()
        val slot = size.width / values.size
        val bw = min(6.dp.toPx(), slot * 0.55f)
        val m = max(1L, values.max()).toFloat()
        drawLine(Mf.hairline, Offset(0f, base), Offset(size.width, base), 1.dp.toPx())
        values.forEachIndexed { i, v ->
            val cx = slot * i + slot / 2f
            if (i > today) {
                if (i in pips) drawCircle(Mf.textSecondary, 2.5.dp.toPx(), Offset(cx, base - 3.dp.toPx()))
                else drawCircle(Mf.hairline, 1.5.dp.toPx(), Offset(cx, base - 2.dp.toPx()))
                return@forEachIndexed
            }
            if (v > 0) {
                val h = max(2.dp.toPx(), (v / m) * (base - top))
                val on = selected == null || selected == i
                val rr = min(3.dp.toPx(), bw / 2)
                clipRect(bottom = base) {
                    drawRoundRect(Mf.outMark.copy(alpha = if (on) 0.9f else 0.3f), Offset(cx - bw / 2, base - h), Size(bw, h + rr), CornerRadius(rr))
                }
            }
            if (selected == i) drawLine(Mf.teal, Offset(cx - bw, base + 3.dp.toPx()), Offset(cx + bw, base + 3.dp.toPx()), 2.dp.toPx(), cap = StrokeCap.Round)
        }
        if (today in values.indices) drawNow(Offset(slot * today + slot / 2f, base + 0.dp.toPx()), 0.7f)
    }
}

/** Thin progress line (budgets, goals). Over 100% the overshoot turns to the alert colour. */
@Composable
fun Progress(fraction: Float, modifier: Modifier = Modifier, color: Color = Mf.gold, thickness: Dp = 6.dp, marker: Float? = null) {
    Canvas(modifier.fillMaxWidth().height(thickness + 6.dp)) {
        val h = thickness.toPx()
        val cy = size.height / 2
        val w = size.width
        val rtl = layoutDirection == androidx.compose.ui.unit.LayoutDirection.Rtl
        drawRoundRect(Color.White.copy(alpha = 0.06f), Offset(0f, cy - h / 2), Size(w, h), CornerRadius(h / 2))
        val f = fraction.coerceAtLeast(0f)
        val fw = min(1f, f) * w
        if (fw > 0f) drawRoundRect(if (f > 1f) Mf.outMark else color, Offset(if (rtl) w - fw else 0f, cy - h / 2), Size(max(fw, h), h), CornerRadius(h / 2))
        marker?.let {
            val x = (it.coerceIn(0f, 1f) * w).let { v -> if (rtl) w - v else v }
            drawLine(Mf.textPrimary.copy(alpha = 0.7f), Offset(x, cy - h / 2 - 3.dp.toPx()), Offset(x, cy + h / 2 + 3.dp.toPx()), 1.5.dp.toPx(), cap = StrokeCap.Round)
        }
    }
}

/** A ring for a goal: the arc is the share reached, starting at twelve o'clock, clockwise. */
@Composable
fun Ring(fraction: Float, modifier: Modifier = Modifier, size: Dp = 52.dp, color: Color = Mf.gold, stroke: Dp = 4.dp) {
    Canvas(modifier.size(size)) {
        val s = stroke.toPx()
        val d = this.size.minDimension - s
        val tl = Offset(s / 2, s / 2)
        drawArc(Color.White.copy(alpha = 0.07f), 0f, 360f, false, tl, Size(d, d), style = Stroke(s))
        val sweep = 360f * fraction.coerceIn(0f, 1f)
        if (sweep > 0f) drawArc(color, -90f, sweep, false, tl, Size(d, d), style = Stroke(s, cap = StrokeCap.Round))
    }
}

/** One whole split into parts (thin segmented bar, 2dp surface gaps, rounded ends). */
@Composable
fun Composition(parts: List<Pair<Long, Color>>, modifier: Modifier = Modifier, thickness: Dp = 10.dp) {
    Canvas(modifier.fillMaxWidth().height(thickness)) {
        val total = parts.sumOf { abs(it.first) }.toFloat()
        if (total <= 0f) return@Canvas
        val gap = 2.dp.toPx()
        val h = size.height
        val rtl = layoutDirection == androidx.compose.ui.unit.LayoutDirection.Rtl
        val visible = parts.filter { it.first > 0 }
        val usable = size.width - gap * (visible.size - 1)
        var x = 0f
        visible.forEachIndexed { i, (v, c) ->
            val pw = max(h * 0.6f, usable * (v / total))
            val left = if (rtl) size.width - x - pw else x
            val first = i == 0
            val lastOne = i == visible.lastIndex
            val rr = CornerRadius(h / 2)
            if (first || lastOne) drawRoundRect(c, Offset(left, 0f), Size(pw, h), rr) else drawRect(c, Offset(left, 0f), Size(pw, h))
            if (first && !lastOne) drawRect(c, Offset(if (rtl) left else left + pw / 2, 0f), Size(pw / 2, h))
            if (lastOne && !first) drawRect(c, Offset(if (rtl) left + pw / 2 else left, 0f), Size(pw / 2, h))
            x += pw + gap
        }
    }
}
