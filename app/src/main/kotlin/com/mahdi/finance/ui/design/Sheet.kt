package com.mahdi.finance.ui.design

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.mahdi.finance.ui.theme.Mf
import com.mahdi.finance.ui.theme.MfType

/**
 * Number of sheets open in the main shell. The command bar steps aside while one is open, so a
 * sheet's actions are never under it.
 */
val LocalSheetsOpen = staticCompositionLocalOf<MutableIntState?> { null }

/**
 * A panel that rises from the bottom over a dimmed screen. Tapping the dim area, the close
 * glyph or Back dismisses it. Used for pickers and details; never for confirmations of money.
 */
@Composable
fun Sheet(onDismiss: () -> Unit, title: String? = null, modifier: Modifier = Modifier, tag: String = "sheet", content: @Composable ColumnScope.() -> Unit) {
    BackHandler(onBack = onDismiss)
    val open = LocalSheetsOpen.current
    DisposableEffect(open) {
        open?.let { it.intValue += 1 }
        onDispose { open?.let { it.intValue -= 1 } }
    }
    val shown = remember { MutableTransitionState(false).apply { targetState = true } }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val maxH = maxHeight * 0.88f
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.62f))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss),
        )
        AnimatedVisibility(
            visibleState = shown,
            enter = slideInVertically(tween(220)) { it / 5 } + fadeIn(tween(160)),
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            Column(
                modifier
                    .fillMaxWidth()
                    .heightIn(max = maxH)
                    .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .background(Mf.surface1)
                    .glass(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                    .navigationBarsPadding()
                    .padding(bottom = 12.dp)
                    .testTag(tag),
            ) {
                Box(Modifier.fillMaxWidth().padding(top = 10.dp), contentAlignment = Alignment.Center) {
                    Box(Modifier.width(36.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(Mf.outline))
                }
                Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(title.orEmpty(), style = MfType.heading, color = Mf.textPrimary, modifier = Modifier.weight(1f))
                    RoundIconButton(Ic.Close, closeLabel(), onDismiss, Modifier.testTag("sheet_close"))
                }
                Spacer(Modifier.size(4.dp))
                content()
            }
        }
    }
}
