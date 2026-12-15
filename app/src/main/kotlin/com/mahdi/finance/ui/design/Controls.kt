package com.mahdi.finance.ui.design

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mahdi.finance.R
import com.mahdi.finance.ui.theme.Mf
import com.mahdi.finance.ui.theme.MfType

private val Pill = RoundedCornerShape(50)

/** The primary action: metallic gold, dark ink. One per screen at most. */
@Composable
fun GoldButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, icon: ImageVector? = null) {
    Row(
        modifier
            .heightIn(min = 56.dp)
            .clip(Pill)
            .background(if (enabled) Mf.goldMetal else Brush.linearGradient(listOf(Mf.surface3, Mf.surface3)))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, null, tint = if (enabled) Mf.onGold else Mf.textTertiary, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = MfType.bodyStrong, color = if (enabled) Mf.onGold else Mf.textTertiary, maxLines = 1)
    }
}

/** Secondary action: a quiet recess with light text. */
@Composable
fun QuietButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null, color: Color = Mf.textPrimary, enabled: Boolean = true) {
    Row(
        modifier
            .heightIn(min = 48.dp)
            .well(Pill)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, null, tint = color, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = MfType.bodyStrong, color = if (enabled) color else Mf.textTertiary, maxLines = 1)
    }
}

/**
 * Inline text action, e.g. "See all". Light ink by default: gold is kept for the primary action,
 * the "now" marker and the one alert that needs attention. Has a 48dp touch height.
 */
@Composable
fun TextAction(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, color: Color = Mf.textPrimary) {
    Box(
        modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = MfType.bodyStrong, color = color, maxLines = 1) }
}

/**
 * Selectable chip. Selection is a data state, so it lights up teal (never colour alone: the
 * chip also gains an edge and the semantics say selected).
 */
@Composable
fun Chip(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null, accent: Color = Mf.teal) {
    Row(
        modifier
            .heightIn(min = 44.dp)
            .clip(Pill)
            .background(if (selected) accent.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.045f))
            .border(1.dp, if (selected) accent.copy(alpha = 0.55f) else Color.Transparent, Pill)
            .clickable(role = Role.Tab, onClick = onClick)
            .semantics { this.selected = selected }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, null, tint = if (selected) accent else Mf.textSecondary, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = MfType.body, color = if (selected) accent else Mf.textPrimary, maxLines = 1)
    }
}

/** A row of chips that scrolls sideways when it does not fit. */
@Composable
fun ChipRow(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    Row(
        modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

/** Segmented switch for a mode (not data): the chosen segment is raised, ink stays light. */
@Composable
fun Segmented(options: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier, tags: List<String>? = null) {
    Row(modifier.fillMaxWidth().well(Pill).padding(4.dp)) {
        options.forEachIndexed { i, label ->
            val on = i == selected
            Box(
                Modifier
                    .weight(1f)
                    .heightIn(min = 44.dp)
                    .clip(Pill)
                    .background(if (on) Mf.surface3 else Color.Transparent)
                    .border(1.dp, if (on) Color.White.copy(alpha = 0.10f) else Color.Transparent, Pill)
                    .clickable(role = Role.Tab) { onSelect(i) }
                    .semantics { this.selected = on }
                    .let { m -> tags?.getOrNull(i)?.let { m.testTag(it) } ?: m },
                contentAlignment = Alignment.Center,
            ) {
                Text(label, style = if (on) MfType.bodyStrong else MfType.body, color = if (on) Mf.textPrimary else Mf.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
            }
        }
    }
}

/**
 * A row's leading glyph. No disc and no border (a container per row is the template look):
 * the glyph stands alone in a fixed slot so text columns still line up. The slot never carries
 * colour; the glyph may. [ring] draws a hairline circle when one item must stand out.
 */
@Composable
fun IconBadge(icon: ImageVector, modifier: Modifier = Modifier, size: Dp = 44.dp, tint: Color = Mf.textSecondary, ring: Color? = null) {
    Box(
        modifier
            .size(size)
            .then(if (ring != null) Modifier.border(1.dp, ring, CircleShape) else Modifier),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, null, tint = tint, modifier = Modifier.size(size * 0.52f)) }
}

/** Section heading on the atmosphere (no box), with an optional trailing action. */
@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier, action: String? = null, onAction: (() -> Unit)? = null, sub: String? = null) {
    Row(modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MfType.heading, color = Mf.textPrimary)
            if (sub != null) Text(sub, style = MfType.caption, color = Mf.textTertiary)
        }
        if (action != null && onAction != null) TextAction(action, onAction)
    }
}

/** Title of a primary destination: large, quiet, leading-aligned. */
@Composable
fun ScreenTitle(title: String, modifier: Modifier = Modifier, trailing: @Composable RowScope.() -> Unit = {}) {
    Row(
        modifier.fillMaxWidth().statusBarsPadding().padding(start = 20.dp, end = 8.dp, top = 12.dp, bottom = 4.dp).defaultMinSize(minHeight = 56.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = MfType.display, color = Mf.textPrimary, modifier = Modifier.weight(1f))
        trailing()
    }
}

/** A round 48dp icon button with a glyph and a spoken label. */
@Composable
fun RoundIconButton(icon: ImageVector, label: String, onClick: () -> Unit, modifier: Modifier = Modifier, tint: Color = Mf.textSecondary) {
    Box(
        modifier.size(48.dp).clip(CircleShape).clickable(role = Role.Button, onClick = onClick).semantics { role = Role.Button },
        contentAlignment = Alignment.Center,
    ) { Icon(icon, label, tint = tint, modifier = Modifier.size(22.dp)) }
}

/** A tappable line: glyph, title and detail on the leading side, anything on the trailing side. */
@Composable
fun ListRow(
    title: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    iconTint: Color = Mf.textSecondary,
    subtitle: String? = null,
    onClick: (() -> Unit)? = null,
    chevron: Boolean = false,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier
            .fillMaxWidth()
            .let { if (onClick != null) it.clickable(onClick = onClick) else it }
            .heightIn(min = 64.dp)
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            IconBadge(icon, tint = iconTint)
            Spacer(Modifier.width(14.dp))
        }
        Column(Modifier.weight(1f)) {
            // Two lines before an ellipsis: names (employers, people) carry the meaning of the row.
            Text(title, style = MfType.body, color = Mf.textPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (subtitle != null) Text(subtitle, style = MfType.caption, color = Mf.textTertiary, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.width(10.dp))
        trailing()
        // Opens another page: a quiet chevron (auto-mirrored in Arabic).
        if (chevron) Icon(Ic.ChevronForward, null, tint = Mf.textTertiary, modifier = Modifier.size(18.dp))
    }
}

/** A settings line with a switch; the whole line toggles. */
@Composable
fun SwitchRow(title: String, checked: Boolean, onChange: (Boolean) -> Unit, modifier: Modifier = Modifier, subtitle: String? = null, icon: ImageVector? = null, enabled: Boolean = true) {
    Row(
        modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, role = Role.Switch) { onChange(!checked) }
            .heightIn(min = 64.dp)
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            IconBadge(icon)
            Spacer(Modifier.width(14.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MfType.body, color = if (enabled) Mf.textPrimary else Mf.textTertiary)
            if (subtitle != null) Text(subtitle, style = MfType.caption, color = Mf.textTertiary)
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = null,
            enabled = enabled,
            colors = SwitchDefaults.colors(
                // On is a selected state (teal); off stays clearly visible, not a ghost.
                checkedThumbColor = Mf.bg,
                checkedTrackColor = Mf.teal,
                checkedBorderColor = Mf.teal,
                uncheckedThumbColor = Mf.textSecondary,
                uncheckedTrackColor = Mf.surface2,
                uncheckedBorderColor = Mf.textTertiary,
            ),
        )
    }
}

/** A thin rule used sparingly between groups. */
@Composable
fun Hairline(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().padding(horizontal = 20.dp).height(1.dp).background(Mf.hairline))
}

/** A short, honest empty state: what is missing and the one action that fixes it. */
@Composable
fun Empty(text: String, modifier: Modifier = Modifier, action: String? = null, onAction: (() -> Unit)? = null, icon: ImageVector = Ic.SparkleFill) {
    Column(modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, null, tint = Mf.goldDim, modifier = Modifier.size(28.dp))
        Spacer(Modifier.height(10.dp))
        Text(text, style = MfType.body, color = Mf.textSecondary, textAlign = TextAlign.Center)
        if (action != null && onAction != null) {
            Spacer(Modifier.height(8.dp))
            TextAction(action, onAction)
        }
    }
}

@Composable
fun closeLabel(): String = stringResource(R.string.close)
