package com.cuppie.cupfin.ui.layer

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.cuppie.cupfin.ui.theme.CupFinColors
import com.cuppie.cupfin.ui.theme.Springs
import kotlinx.coroutines.launch

/** Position of a bottom sheet: 0 = fully open, [closed] = off screen below. */
@Stable
class SheetMotion {
    val offset = Animatable(100_000f)
    var closed by mutableFloatStateOf(100_000f)

    /** Finger speed handed from a drag release to the spring that follows it. */
    var flingVelocity = 0f

    /** 0 = closed, 1 = open. */
    val progress: Float get() = if (closed <= 0f) 0f else (1f - offset.value / closed).coerceIn(0f, 1f)
}

val SheetShape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)

/**
 * HANDOFF §5.2, swipe-to-dismiss: the sheet follows a downward drag that starts anywhere on it. A touch
 * that moves less than the touch slop stays a tap for the control under it; past it the sheet takes
 * the gesture and that control does not fire. A scrolled list inside scrolls back to its top first
 * and only then moves the sheet (nested scroll). Release past 120 dp or faster than 900 dp/s closes,
 * otherwise the sheet springs back with the finger's speed. Pulling up meets 5× resistance.
 */
@Composable
fun Modifier.sheetDrag(motion: SheetMotion, enabled: Boolean, onDismiss: () -> Unit): Modifier {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val spatial = Springs.spatial<Float>()
    val dismiss by rememberUpdatedState(onDismiss)
    val on by rememberUpdatedState(enabled)

    fun moveBy(delta: Float): Float {
        val cur = motion.offset.value
        val minY = -with(density) { 12.dp.toPx() }
        val next = (cur + if (cur + delta < 0f) delta * 0.2f else delta).coerceAtLeast(minY)
        scope.launch { motion.offset.snapTo(next) }
        return next - cur
    }

    suspend fun settle(velocity: Float) {
        val dpPerSec = velocity / density.density
        val travelled = motion.offset.value / density.density
        if (travelled > 120f || dpPerSec > 900f) {
            motion.flingVelocity = velocity
            dismiss()
        } else {
            motion.offset.animateTo(0f, spatial, initialVelocity = velocity)
        }
    }

    val nested = remember {
        object : NestedScrollConnection {
            // Finger up while the sheet is pulled down: bring the sheet back before the list scrolls.
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (!on || source != NestedScrollSource.UserInput) return Offset.Zero
                return if (available.y < 0f && motion.offset.value > 0f) Offset(0f, moveBy(available.y.coerceAtLeast(-motion.offset.value))) else Offset.Zero
            }

            // Finger down with the list already at its top: the rest moves the sheet.
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (!on || source != NestedScrollSource.UserInput || available.y <= 0f) return Offset.Zero
                return Offset(0f, moveBy(available.y))
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (!on || motion.offset.value <= 0.5f) return Velocity.Zero
                settle(available.y)
                return available
            }
        }
    }
    val drag = rememberDraggableState { moveBy(it) }
    return this
        .nestedScroll(nested)
        .draggable(drag, Orientation.Vertical, enabled = enabled, onDragStopped = { settle(it) })
}

/**
 * The bottom sheet ("mini app", HANDOFF §5.2, §10, §12a): slides up over a 40 % scrim on the default
 * spatial spring; a tap outside closes it without reaching what is underneath; a swipe down anywhere
 * on it closes it; the back gesture shrinks it a little and closes it on release.
 *
 * [modifier] goes on the full-screen container (zIndex and the like), [sheetModifier] on the sheet.
 * [keepComposed] keeps a heavy sheet composed off screen while closed, so opening it composes nothing. With
 * [dragEnabled] off the sheet ignores swipes (a list open on it, a button being held).
 */
@Composable
fun BottomSheet(
    open: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    sheetModifier: Modifier = Modifier,
    motion: SheetMotion = remember { SheetMotion() },
    scrimAlpha: Float = 0.4f,
    keepComposed: Boolean = false,
    dragEnabled: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val density = LocalDensity.current
    val spatial = Springs.spatial<Float>()
    var heightPx by remember { mutableIntStateOf(0) }
    val back = remember { Animatable(0f) }
    val focus = LocalFocusManager.current

    // Closing takes the keyboard with it. Only on the change itself: a closed sheet that stays composed
    // (the form's category sheet) is resized when the keyboard opens, and clearing focus then would shut
    // the keyboard of whatever field just opened it.
    val wasOpen = remember { booleanArrayOf(open) }
    LaunchedEffect(open) {
        if (wasOpen[0] && !open) focus.clearFocus()
        wasOpen[0] = open
    }
    LaunchedEffect(open, heightPx) {
        if (heightPx == 0) return@LaunchedEffect
        motion.closed = heightPx + with(density) { 40.dp.toPx() } // past the edge, shadow included
        if (motion.offset.value > motion.closed) motion.offset.snapTo(motion.closed)
        if (open) back.snapTo(0f)
        val v = motion.flingVelocity
        motion.flingVelocity = 0f
        motion.offset.animateTo(if (open) 0f else motion.closed, spatial, initialVelocity = v)
    }
    BackGesture(open, back, onDismiss)
    // A sheet covers the bottom bar's strip: the toast drops into the bar's place while it is up.
    HidesBottomBar { motion.progress }

    val visible by remember { derivedStateOf { motion.progress > 0.001f } }
    if (!open && !visible && !keepComposed) return

    Box(modifier.fillMaxSize()) {
        Scrim({ scrimAlpha * motion.progress }, if (open) onDismiss else null)
        Column(
            sheetModifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .onSizeChanged { heightPx = it.height }
                .graphicsLayer {
                    translationY = motion.offset.value
                    backShrink(back.value, origin = TransformOrigin(0.5f, 1f))
                    castShadow(24.dp, SheetShape)
                }
                .background(CupFinColors.Card, SheetShape)
                .consumeTaps()
                .sheetDrag(motion, open && dragEnabled, onDismiss),
        ) {
            SheetHandle()
            content()
        }
    }
}

@Composable
fun SheetHandle() {
    Box(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 12.dp), contentAlignment = Alignment.Center) {
        Box(Modifier.size(48.dp, 5.dp).background(CupFinColors.Disabled, RoundedCornerShape(3.dp)))
    }
}
