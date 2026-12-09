package com.cuppie.cupfin.ui.add

import com.cuppie.cupfin.data.Account
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.verticalDrag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.cuppie.cupfin.ui.layer.BackGesture
import com.cuppie.cupfin.ui.shell.BACK_SHRINK
import com.cuppie.cupfin.ui.theme.CupFinColors
import com.cuppie.cupfin.ui.theme.Springs
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.min


/** Open progress of the form: [grow] on the default spatial spring, [fade] on effects. Shared with "+". */
@Stable
class FormMotion {
    // State holders, so [openNow] can swap them for finished ones without a coroutine.
    var grow by mutableStateOf(Animatable(0f))
        private set
    var fade by mutableStateOf(Animatable(0f))
        private set

    /**
     * Opened from a widget, the form is simply there, with no transform from "+". Not a
     * suspend call, so it lands before the next frame (before the first one on a cold start).
     */
    fun openNow() {
        grow = Animatable(1f)
        fade = Animatable(1f)
    }

    /** Predictive-back progress (0…1): the open form shrinks with the edge swipe. */
    val back = Animatable(0f)

    /** Swipe down: how far (px) the open form has been pulled down by the finger. */
    val drag = Animatable(0f)

    /** Finger speed (px/s) handed from a swipe-down release to the collapse. */
    var dragVelocity = 0f
    val active: Boolean get() = grow.value > 0.001f || fade.value > 0.001f

    /** Fully open and opaque over the whole screen: nothing under it needs drawing. */
    val covers: Boolean get() = grow.value >= 0.999f && fade.value >= 0.999f && back.value == 0f && drag.value == 0f
}

@Composable
fun rememberFormMotion(form: AddFormState): FormMotion {
    val motion = form.motion
    val open = form.open
    val spatial = Springs.spatial<Float>()
    val effects = Springs.effects<Float>()
    LaunchedEffect(open) {
        val target = if (open) 1f else 0f
        coroutineScope {
            launch { motion.grow.animateTo(target, spatial) }
            motion.fade.animateTo(target, effects)
        }
    }
    return motion
}

/**
 * The add form, opened by a container transform from "+": the black square grows
 * into the full page, keeping rounded corners (24 → 40), and turns page-coloured while the page
 * behind darkens to 55 %. The form is laid out full-screen once and only clipped to the growing
 * rectangle, so the transform never re-measures it.
 */
@Composable
fun AddFormHost(
    form: AddFormState,
    motion: FormMotion,
    today: LocalDate,
    accounts: List<Account>,
    balances: Map<Long, Long>,
    onSave: () -> Unit,
    onManageCategories: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val active by remember { derivedStateOf { motion.active } }
    // Edge swipe on the form itself shrinks it (Material predictive back); on release it collapses
    // into its origin as the shrink springs back, so it lands exactly on "+" or the row.
    val back = motion.back
    val spatial = Springs.spatial<Float>()
    val drag = motion.drag
    LaunchedEffect(form.open) {
        if (form.open) {
            back.snapTo(0f)
            drag.snapTo(0f)
        } else {
            // Closed by a swipe down: the pull springs back to nothing with the finger's speed while the
            // form collapses, so it still lands on its origin.
            val v = motion.dragVelocity
            motion.dragVelocity = 0f
            coroutineScope {
                launch { drag.animateTo(0f, spatial, initialVelocity = v) }
                back.animateTo(0f, spatial)
            }
        }
    }
    if (!form.open && !active) return
    // Each layer inside the form (calendar, category sheet, comment, tile editor, delete dialog)
    // registers its own back while open, after this one, so it takes back first.
    BackGesture(enabled = form.open, progress = back, onBack = form::back)
    val navBottom = WindowInsets.navigationBars.getBottom(LocalDensity.current).toFloat()
    // Swipe down only on the form itself: any layer open inside it (sheet, calendar, comment, accounts,
    // tile editor, delete dialog) keeps its own gestures.
    val canSwipe by rememberUpdatedState(
        form.open && !form.sheetOpen && !form.dateOpen && !form.noteOpen && !form.accountsOpen &&
            !form.editTiles && !form.confirmDelete,
    )
    val focus = LocalFocusManager.current
    val dismiss by rememberUpdatedState {
        focus.clearFocus()
        form.back()
    }

    Box(
        modifier
            .fillMaxSize()
            // On the container, which never moves, so the finger's positions are not shifted by the drag.
            // Only while open: a collapsing form must let touches outside it through.
            .then(if (form.open) Modifier.swipeDownToClose(motion, { canSwipe }, { dismiss() }) else Modifier),
    ) {
        // The scrim is hidden under the form once it covers the screen: skip its full-screen fill then.
        // Pulled down, it lightens with the pull, so the page under the form shows as it will after closing.
        Box(
            Modifier.fillMaxSize().drawBehind {
                if (!motion.covers) {
                    val pull = 1f - (motion.drag.value / size.height).coerceIn(0f, 1f)
                    drawRect(CupFinColors.Accent, alpha = 0.55f * motion.fade.value.coerceIn(0f, 1f) * pull)
                }
            },
        )
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val f = motion.grow.value
                    // From the tapped subscription row, or from "+" (16 dp from the right, 24 dp above
                    // the navigation bar).
                    val o = form.origin
                    val fl = o?.left ?: (size.width - 88.dp.toPx())
                    val ft = o?.top ?: (size.height - navBottom - 96.dp.toPx())
                    val fr = o?.right ?: (size.width - 16.dp.toPx())
                    val fb = o?.bottom ?: (size.height - navBottom - 24.dp.toPx())
                    val r0 = if (o == null) 24f else if (form.originDark) 26f else 22f
                    val rect = RoundRect(
                        left = fl * (1f - f),
                        top = ft * (1f - f),
                        right = fr + (size.width - fr) * f,
                        bottom = fb + (size.height - fb) * f,
                        cornerRadius = CornerRadius((r0 + (40f - r0) * min(1f, f * 2f)).coerceAtLeast(0f).dp.toPx()),
                    )
                    shape = GenericShape { _, _ -> addRoundRect(rect) }
                    clip = true
                    val s = 1f - BACK_SHRINK * back.value.coerceIn(0f, 1f)
                    scaleX = s
                    scaleY = s
                    translationY = drag.value
                    shadowElevation = 12.dp.toPx()
                    // A white row is already on screen: fade the surface in over it quickly.
                    alpha = if (o == null) 1f else (motion.fade.value * 6f).coerceIn(0f, 1f)
                }
                .drawBehind {
                    val from = if (form.origin == null || form.originDark) CupFinColors.Accent else CupFinColors.Card
                    drawRect(lerp(from, CupFinColors.Page, (motion.fade.value * 1.6f).coerceIn(0f, 1f)))
                }
                // Open: swallow stray taps. Closing: nothing inside reacts any more.
                .then(if (form.open) Modifier.pointerInput(Unit) { detectTapGestures { } } else Modifier.blockTouches()),
        ) {
            Box(
                Modifier.fillMaxSize().graphicsLayer {
                    alpha = ((motion.fade.value - 0.25f) / 0.75f).coerceIn(0f, 1f)
                    compositingStrategy = CompositingStrategy.ModulateAlpha
                },
            ) {
                FormContent(form, today, accounts, balances, onSave, onManageCategories)
            }
        }
    }
}

private fun Modifier.blockTouches() = pointerInput(Unit) {
    awaitPointerEventScope {
        while (true) awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
    }
}


/**
 * Swipe down anywhere on the form to close it, like a sheet. A touch that moves less than the touch
 * slop, or mostly sideways, stays a tap for the key or tile under it; past it downwards the form takes
 * the gesture and that control does not fire. The form follows the finger (pulling up meets 5×
 * resistance); release past 120 dp or faster than 900 dp/s closes it, otherwise it springs back with the
 * finger's speed. A form still springing back can be caught again in either direction.
 */
@Composable
private fun Modifier.swipeDownToClose(motion: FormMotion, enabled: () -> Boolean, onClose: () -> Unit): Modifier {
    val scope = rememberCoroutineScope()
    val spatial = Springs.spatial<Float>()
    return pointerInput(Unit) {
        val closeDistance = 120.dp.toPx()
        val closeSpeed = 900.dp.toPx()
        val minY = -12.dp.toPx()
        val drag = motion.drag
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            if (!enabled()) return@awaitEachGesture
            val moving = drag.value > 0.5f
            val start = awaitTouchSlopOrCancellation(down.id) { change, over ->
                val vertical = abs(over.y) > abs(over.x) * 1.2f
                if (vertical && (over.y > 0f || moving)) change.consume()
            } ?: return@awaitEachGesture
            scope.launch { drag.stop() }
            val tracker = VelocityTracker()
            tracker.addPosition(start.uptimeMillis, start.position)
            var y = drag.value
            verticalDrag(start.id) { change ->
                val dy = change.positionChange().y
                y = (y + if (y + dy < 0f) dy * 0.2f else dy).coerceAtLeast(minY)
                val target = y
                scope.launch { drag.snapTo(target) }
                tracker.addPosition(change.uptimeMillis, change.position)
                change.consume()
            }
            // Whether the finger lifted or the gesture was taken away, the drag ends here.
            val v = tracker.calculateVelocity().y
            if (enabled() && (y > closeDistance || v > closeSpeed) && v > -closeSpeed) {
                motion.dragVelocity = v
                onClose()
            } else {
                scope.launch { drag.animateTo(0f, spatial, initialVelocity = v) }
            }
        }
    }
}
