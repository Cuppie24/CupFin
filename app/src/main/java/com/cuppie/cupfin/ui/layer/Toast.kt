package com.cuppie.cupfin.ui.layer

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.cuppie.cupfin.ui.theme.CupFinColors
import com.cuppie.cupfin.ui.theme.Glyphs
import com.cuppie.cupfin.ui.theme.PathIcon
import com.cuppie.cupfin.ui.theme.Springs
import com.cuppie.cupfin.ui.theme.cupText
import kotlinx.coroutines.delay

/** What a toast confirms: something saved (a green check) or something removed (a red bin). */
enum class ToastKind { Done, Deleted }

data class ToastMessage(val id: Long, val text: String, val kind: ToastKind)

/** The one toast on screen (HANDOFF §5.4). A new one replaces the current one. */
@Stable
class Toasts {
    var current by mutableStateOf<ToastMessage?>(null)
        private set
    private var seq = 0L

    fun show(text: String, kind: ToastKind = ToastKind.Done) {
        current = ToastMessage(++seq, text, kind)
    }

    fun dismiss(id: Long) {
        if (current?.id == id) current = null
    }
}

private const val SHOW_MS = 2_200L

/**
 * A dark pill just above the tab bar, where Material puts snackbars: it rises in from below on the spatial spring (scaling up from
 * 90 %, with the spring's small overshoot) while it fades in on the effects spring, stays [SHOW_MS],
 * then sinks away. A tap dismisses it. A toast that replaces a visible one swaps its text with a
 * quick pop instead of leaving and coming back. Animation is read in the draw phase only.
 *
 * Its height follows the bottom bar actually on screen ([LocalBottomBarCover]): while a page or a sheet
 * hides the tab bar and "+", the toast drops by as much into their place, moving with that layer.
 */
@Composable
fun ToastHost(toasts: Toasts, modifier: Modifier = Modifier) {
    val bar = LocalBottomBarCover.current
    val msg = toasts.current
    val reveal = rememberReveal(open = msg != null)
    // The last message, kept on screen while the pill rises away.
    var shown by remember { mutableStateOf<ToastMessage?>(null) }
    val pop = remember { Animatable(1f) }
    val fast = Springs.spatialFast<Float>()
    LaunchedEffect(msg?.id) {
        val m = msg ?: return@LaunchedEffect
        val replacing = shown != null && reveal.fade.value > 0.5f
        shown = m
        if (replacing) {
            pop.snapTo(0.94f)
            pop.animateTo(1f, fast)
        }
        delay(SHOW_MS)
        toasts.dismiss(m.id)
    }
    val m = shown ?: return
    if (!reveal.shown(msg != null)) return
    // 108 dp: just above the floating tab bar (24 dp margin + 72 dp bar + 12 dp gap).
    // With the bar gone it sits where the bar was: 24 dp above the system navigation.
    Box(
        modifier
            .graphicsLayer { translationY = bar.hidden * (108 - 24).dp.toPx() }
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(bottom = 108.dp, start = 20.dp, end = 20.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Row(
            Modifier
                .graphicsLayer {
                    val p = reveal.move.value
                    translationY = (1f - p) * (size.height + 24.dp.toPx())
                    val s = (0.9f + 0.1f * p) * pop.value
                    scaleX = s
                    scaleY = s
                    transformOrigin = TransformOrigin(0.5f, 1f)
                    alpha = reveal.fade.value.coerceIn(0f, 1f)
                    castShadow(10.dp, CircleShape)
                }
                .background(CupFinColors.Accent, CircleShape)
                .clickable(remember { MutableInteractionSource() }, indication = null) { toasts.dismiss(m.id) }
                .widthIn(min = 160.dp)
                .height(52.dp)
                .padding(start = 8.dp, end = 20.dp)
                .semantics { liveRegion = LiveRegionMode.Polite },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val done = m.kind == ToastKind.Done
            Box(
                Modifier.size(36.dp).background(if (done) CupFinColors.Income else CupFinColors.Destructive, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                PathIcon(if (done) Glyphs.Check else Glyphs.Trash, size = 18.dp, strokeWidth = 2.8f, tint = Color.White)
            }
            Text(m.text, style = cupText(15, 700), color = CupFinColors.OnAccent, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
