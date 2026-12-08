package com.cuppie.cupfin.ui.settings

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.cuppie.cupfin.ui.common.BackGesture
import com.cuppie.cupfin.ui.shell.BACK_SHRINK
import com.cuppie.cupfin.ui.shell.BackCorner
import com.cuppie.cupfin.ui.theme.CupFinColors
import com.cuppie.cupfin.ui.theme.Glyphs
import com.cuppie.cupfin.ui.theme.PathIcon
import com.cuppie.cupfin.ui.theme.Springs
import com.cuppie.cupfin.ui.theme.cupText
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlin.math.abs

/** A sub-screen's slide: 0 = off to the right, 1 = in place. Shared with the gear morph and the bottom bar. */
@Stable
class PageMotion {
    val slide = Animatable(0f)

    /** Progress per second handed from a swipe release to the spring that follows it. */
    var flingVelocity = 0f
}

/**
 * HANDOFF §5.2, sub-screens: the page slides in from the right edge across the full width and leaves the
 * same way, a pure slide on the default spatial spring. Swiping right anywhere on it drags it with the
 * finger; release past 120 dp or faster than 700 dp/s closes it, otherwise it springs back. The edge
 * back gesture shrinks it (Material predictive back). Only composed while open or moving.
 */
@Composable
fun SlidePage(
    open: Boolean,
    onClose: () -> Unit,
    motion: PageMotion,
    modifier: Modifier = Modifier,
    swipeEnabled: Boolean = true,
    onCovering: (Boolean) -> Unit = {},
    content: @Composable () -> Unit,
) {
    val slide = motion.slide
    val back = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val spatial = Springs.spatial<Float>()
    // True while the page is settled over the whole screen, so what is under it need not be drawn.
    val covering = rememberUpdatedState(onCovering)
    val isOpen = rememberUpdatedState(open)
    val close by rememberUpdatedState(onClose)
    val canSwipe by rememberUpdatedState(swipeEnabled && open)
    LaunchedEffect(Unit) {
        snapshotFlow { isOpen.value && slide.value >= 0.999f && back.value == 0f }
            .distinctUntilChanged()
            .collect { covering.value(it) }
    }
    LaunchedEffect(open) {
        if (open) back.snapTo(0f)
        val v = motion.flingVelocity
        motion.flingVelocity = 0f
        slide.animateTo(if (open) 1f else 0f, spatial, initialVelocity = v)
    }
    val visible by remember { derivedStateOf { slide.value > 0.003f } }
    if (!open && !visible) return
    // Edge swipe: the page shrinks and moves a little right, the tabs showing around it.
    BackGesture(enabled = open, progress = back, onBack = onClose)

    Box(
        modifier
            .fillMaxSize()
            .graphicsLayer {
                val b = back.value.coerceIn(0f, 1f)
                translationX = size.width * (1f - slide.value).coerceAtLeast(0f) + 36.dp.toPx() * b
                scaleX = 1f - BACK_SHRINK * b
                scaleY = 1f - BACK_SHRINK * b
                shape = BackCorner
                clip = b > 0f
            }
            .background(CupFinColors.Page)
            .pointerInput(Unit) {
                val closeDistance = 120.dp.toPx()
                val closeSpeed = 700.dp.toPx()
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    if (!canSwipe) return@awaitEachGesture
                    // Rightward and mostly horizontal past the touch slop: the page takes the gesture.
                    val start = awaitTouchSlopOrCancellation(down.id) { change, over ->
                        if (over.x > 0f && abs(over.x) > abs(over.y) * 1.2f) change.consume()
                    } ?: return@awaitEachGesture
                    val w = size.width.toFloat()
                    val tracker = VelocityTracker()
                    var d = 0f
                    scope.launch { slide.stop() }
                    horizontalDrag(start.id) { change ->
                        d += change.positionChange().x
                        tracker.addPosition(change.uptimeMillis, change.position)
                        val x = d.coerceAtLeast(0f)
                        scope.launch { slide.snapTo(1f - x / w) }
                        change.consume()
                    }
                    val v = tracker.calculateVelocity().x
                    if (d > closeDistance || v > closeSpeed) {
                        motion.flingVelocity = -v / w
                        close()
                    } else {
                        scope.launch { slide.animateTo(1f, spatial, initialVelocity = -v / w) }
                    }
                }
            }
            // Nothing underneath reacts while the page is up.
            .pointerInput(Unit) { detectTapGestures { } },
    ) { content() }
}

/**
 * 48 dp title row. Месячные лимиты and Категории have a round back button whose arrow points right,
 * since these pages close by sliding right (HANDOFF §5.2); on Настройки the header's gear becomes that
 * button, so the row only leaves room for it ([onBack] = null). [trailing] sits at the right end.
 */
@Composable
fun PageTitle(title: String, backLabel: String, onBack: (() -> Unit)?, trailing: (@Composable () -> Unit)? = null) {
    Row(Modifier.height(48.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        if (onBack != null) RoundIconButton(Glyphs.ChevronRight, backLabel, onBack) else Spacer(Modifier.width(48.dp))
        Text(title, style = cupText(24, 800, letterSpacingPx = -0.5f), maxLines = 1, modifier = Modifier.weight(1f))
        trailing?.invoke()
    }
}

/** 48 dp grey circle with an icon (back, "+"). */
@Composable
fun RoundIconButton(glyph: String, label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(48.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(CupFinColors.Tonal)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) { PathIcon(glyph, size = 22.dp, strokeWidth = 2.6f) }
}
