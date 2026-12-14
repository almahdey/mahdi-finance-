package com.mahdi.finance.ui.design

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mahdi.finance.ui.theme.Mf
import com.mahdi.finance.ui.theme.MfType
import kotlinx.coroutines.delay

/** A short confirmation with an optional undo, shared by the whole session. */
class UndoBus {
    data class Msg(val id: Long, val text: String, val action: String?, val run: (() -> Unit)?)

    var current by mutableStateOf<Msg?>(null)
        private set

    fun show(text: String, action: String? = null, run: (() -> Unit)? = null) {
        current = Msg(System.nanoTime(), text, action, run)
    }

    fun dismiss() {
        current = null
    }
}

/** Floating confirmation pill; stays 6 s, announces itself to TalkBack. */
@Composable
fun UndoHost(bus: UndoBus, modifier: Modifier = Modifier) {
    val m = bus.current
    var shown by remember { mutableStateOf<UndoBus.Msg?>(null) }
    if (m != null) shown = m
    LaunchedEffect(m?.id) {
        if (m != null) {
            delay(6000)
            if (bus.current?.id == m.id) bus.dismiss()
        }
    }
    AnimatedVisibility(
        visible = m != null,
        modifier = modifier,
        enter = fadeIn(tween(160)) + slideInVertically(tween(160)) { it / 2 },
        exit = fadeOut(tween(160)) + slideOutVertically(tween(160)) { it / 2 },
    ) {
        val s = shown ?: return@AnimatedVisibility
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .glass(RoundedCornerShape(20.dp), 1.3f)
                .heightIn(min = 56.dp)
                .padding(start = 16.dp, end = 6.dp)
                .semantics { liveRegion = LiveRegionMode.Polite }
                .testTag("undo_bar"),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Ic.Check, null, tint = Mf.gold, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
            Text(s.text, style = MfType.body, color = Mf.textPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            if (s.action != null && s.run != null) {
                TextAction(s.action, {
                    bus.dismiss()
                    s.run?.invoke()
                }, Modifier.testTag("undo_action"), color = Mf.gold)
            }
        }
    }
}
