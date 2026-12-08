package com.cuppie.cupfin.ui.shell

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.cuppie.cupfin.ui.Tab
import com.cuppie.cupfin.ui.theme.CupFinColors
import com.cuppie.cupfin.ui.theme.Springs
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.sign

/** Share of the 72 dp travel the back gesture moves the current page aside before release. */
private const val PEEK = 0.5f

/** Where the previous tab waits under the current one at the start of the back gesture (share of travel). */
private const val BEHIND = 0.25f

/** Material predictive back: the page being left shrinks to 90 % with rounded corners. */
const val BACK_SHRINK = 0.1f
val BackCorner = RoundedCornerShape(32.dp)

/** Per-page motion: slide in units of the 72 dp travel (−1…1) on spatial springs, alpha on effects springs. */
@Stable
private class TabMotion(initial: Tab, private val scope: CoroutineScope) {
    val slide = Tab.entries.map { Animatable(0f) }
    val alpha = Tab.entries.map { Animatable(if (it == initial) 1f else 0f) }

    /** Back-gesture progress (0…1), applied to [leaving] only. */
    val back = Animatable(0f)
    var leaving by mutableStateOf<Tab?>(null)

    private var job: Job? = null

    /**
     * Runs [block] as the only transition. The one before is cancelled first, so its closing steps
     * (hiding the old page, ending the back state) can never land in the middle of the new one.
     * Every transition sets every page it needs, starting from wherever the pages are.
     */
    fun transition(block: suspend CoroutineScope.() -> Unit) {
        job?.cancel()
        job = scope.launch(block = block)
    }

    fun stop() {
        job?.cancel()
        job = null
    }

    suspend fun hideAllBut(a: Int, b: Int = a) {
        for (t in Tab.entries) if (t.ordinal != a && t.ordinal != b) alpha[t.ordinal].snapTo(0f)
    }

    suspend fun resetBack() {
        back.snapTo(0f)
        leaving = null
    }
}

/**
 * The three tab pages, kept composed once built, so a switch only moves layers and never builds a
 * page from scratch (История's first frame used to eat most of the slide). Shared axis X
 * (HANDOFF §5.2): the new page enters from the side it lies on, the old one leaves the other way,
 * 72 dp with a cross-fade. Every page has its own springs, so a switch made mid-animation continues
 * from where each page is. A page that has faded out is measured but not placed: not drawn, not
 * touchable.
 *
 * Predictive back to [backTarget] (Material style): the previous tab is shown underneath, and the
 * current page shrinks and moves [PEEK] of the travel aside with the swipe; releasing carries that
 * motion on out, cancelling springs everything back.
 *
 * Pages not opened yet are built one at a time once the app has been idle for a moment, so even the
 * first visit to a tab is a pure animation.
 */
@Composable
fun TabPages(
    tab: Tab,
    backTarget: Tab?,
    onBack: () -> Unit,
    busy: () -> Boolean,
    onSwipe: (Tab) -> Unit,
    page: @Composable (Tab) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val motion = remember { TabMotion(tab, scope) }
    val travel = with(LocalDensity.current) { 72.dp.toPx() }
    val slideSpec = Springs.spatial<Float>()
    val fadeInSpec = Springs.effectsSlow<Float>()
    val fadeOutSpec = Springs.effects<Float>()

    val built = remember { mutableStateListOf(*Array(Tab.entries.size) { it == tab.ordinal }) }
    LaunchedEffect(Unit) {
        delay(1_000)
        for (t in Tab.entries) {
            if (built[t.ordinal]) continue
            snapshotFlow { busy() }.first { !it }
            built[t.ordinal] = true
            withFrameNanos { }
            delay(250)
        }
    }

    var shown by remember { mutableStateOf(tab) }
    LaunchedEffect(tab) {
        built[tab.ordinal] = true
        val from = shown
        shown = tab
        // A swipe sets [shown] itself, so a tab reached by swiping is already in place here.
        if (from == tab) return@LaunchedEffect
        // Released back gesture: the shrunk page keeps going the way it was moving and fades on the
        // slow effects spring, so the release reads as one continuous motion.
        val released = motion.leaving == from
        val dir = sign((tab.ordinal - from.ordinal).toFloat())
        val i = tab.ordinal
        motion.transition {
            coroutineScope {
                if (motion.alpha[i].value < 0.01f) motion.slide[i].snapTo(dir)
                launch { motion.slide[i].animateTo(0f, slideSpec) }
                launch { motion.alpha[i].animateTo(1f, fadeInSpec) }
                // Back on the page that was shrinking out: it grows back instead of popping.
                if (motion.leaving == tab) launch { motion.back.animateTo(0f, slideSpec) }
                for (t in Tab.entries) {
                    if (t == tab || motion.alpha[t.ordinal].value <= 0f) continue
                    launch { motion.slide[t.ordinal].animateTo(-dir, slideSpec) }
                    launch { motion.alpha[t.ordinal].animateTo(0f, if (released && t == from) fadeInSpec else fadeOutSpec) }
                }
            }
            motion.resetBack()
        }
    }

    val target by rememberUpdatedState(backTarget)
    val back by rememberUpdatedState(onBack)
    val swipeTo by rememberUpdatedState(onSwipe)
    PredictiveBackHandler(enabled = backTarget != null) { events ->
        val to = target
        if (to == null) {
            events.collect { }
            return@PredictiveBackHandler
        }
        val c = shown.ordinal
        val p = to.ordinal
        val dir = sign((p - c).toFloat())
        try {
            // Whatever was still animating stops here, so its ending can't clear the back state
            // mid-gesture (the page would lose its shrink and background, and the one behind would
            // show through it).
            motion.stop()
            motion.hideAllBut(c, p)
            // The previous tab is already fully there underneath (hidden by the current page until it
            // shrinks), just offset a little; release then only has to settle it, not slide it in.
            motion.leaving = shown
            motion.alpha[c].snapTo(1f)
            motion.alpha[p].snapTo(1f)
            events.collect { e ->
                val f = e.progress
                motion.back.snapTo(f)
                motion.slide[c].snapTo(-dir * PEEK * f)
                motion.slide[p].snapTo(dir * BEHIND * (1f - f))
            }
            back()
        } catch (e: CancellationException) {
            motion.transition {
                coroutineScope {
                    launch { motion.back.animateTo(0f, slideSpec) }
                    launch { motion.slide[c].animateTo(0f, slideSpec) }
                    launch { motion.slide[p].animateTo(dir, slideSpec) }
                    launch { motion.alpha[p].animateTo(0f, fadeOutSpec) }
                }
                motion.leaving = null
            }
            throw e
        }
    }

    val onCommit: (Tab) -> Unit = {
        shown = it
        swipeTo(it)
    }
    Box(Modifier.fillMaxSize().tabSwipe(motion, { shown }, built, travel, slideSpec, onCommit)) {
        for (t in Tab.entries) if (built[t.ordinal]) key(t) {
            val i = t.ordinal
            val visible by remember { derivedStateOf { motion.alpha[i].value > 0.001f } }
            Box(
                Modifier
                    .fillMaxSize()
                    .zIndex(
                        when (t) {
                            motion.leaving -> 2f
                            tab -> 1f
                            else -> 0f
                        },
                    )
                    .then(
                        if (visible) {
                            Modifier
                                .graphicsLayer {
                                    translationX = motion.slide[i].value * travel
                                    alpha = motion.alpha[i].value.coerceIn(0f, 1f)
                                    val b = if (motion.leaving == t) motion.back.value.coerceIn(0f, 1f) else 0f
                                    scaleX = 1f - BACK_SHRINK * b
                                    scaleY = 1f - BACK_SHRINK * b
                                    shape = BackCorner
                                    clip = b > 0f
                                    // Fade by drawing each op with alpha instead of an off-screen
                                    // full-screen copy (the trace's worst frames).
                                    compositingStrategy = CompositingStrategy.ModulateAlpha
                                }
                                // The window already paints the page colour; only the shrinking page
                                // needs its own, so the tab behind does not show through it.
                                .drawBehind { if (motion.leaving == t) drawRect(CupFinColors.Page) }
                        } else {
                            Modifier.notPlaced()
                        },
                    ),
            ) { page(t) }
        }
    }
}

/** Measured (so a lazy list keeps its items composed and warm) but never placed: not drawn, not touchable. */
private fun Modifier.notPlaced() = layout { measurable, constraints ->
    val p = measurable.measure(constraints)
    layout(p.width, p.height) { }
}

/**
 * A horizontal swipe on a page moves the pages with the finger, side by side across the full width,
 * with no fade (the tab bar's shared-axis switch is for taps). Release past 22 % of the width, or
 * faster than 500 dp/s, carries on to the neighbour with the finger's speed; otherwise both spring
 * back. Vertical scrolling is untouched: the swipe starts only once the finger has moved sideways
 * past the touch slop. At the first and last tab the page only gives a little.
 */
private fun Modifier.tabSwipe(
    motion: TabMotion,
    current: () -> Tab,
    built: MutableList<Boolean>,
    travel: Float,
    slideSpec: FiniteAnimationSpec<Float>,
    onCommit: (Tab) -> Unit,
) = pointerInput(Unit) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        if (motion.leaving != null) return@awaitEachGesture
        var dx = 0f
        val slop = awaitHorizontalTouchSlopOrCancellation(down.id) { change, over ->
            change.consume()
            dx = over
        } ?: return@awaitEachGesture
        val c = current().ordinal
        val last = Tab.entries.size - 1
        for (n in listOf(c - 1, c + 1)) if (n in 0..last) built[n] = true
        val width = size.width.toFloat().coerceAtLeast(1f)
        val tracker = VelocityTracker()
        tracker.addPosition(slop.uptimeMillis, slop.position)

        // Slide values are in units of the 72 dp travel: a page's offset in px is slide × travel.
        suspend fun place() {
            val dir = if (dx < 0f) 1 else -1
            val n = c + dir
            motion.hideAllBut(c, n)
            motion.alpha[c].snapTo(1f)
            if (n !in 0..last) {
                // Nothing on that side: the page gives a little and comes back.
                motion.slide[c].snapTo(dx * 0.2f / travel)
                return
            }
            motion.slide[c].snapTo(dx / travel)
            motion.slide[n].snapTo((dx + dir * width) / travel)
            motion.alpha[n].snapTo(1f)
        }
        fun apply() = motion.transition { place() }
        apply()
        horizontalDrag(slop.id) { change ->
            dx += change.positionChange().x
            change.consume()
            tracker.addPosition(change.uptimeMillis, change.position)
            apply()
        }
        val v = tracker.calculateVelocity().x
        val dir = if (dx < 0f) 1 else -1
        val n = c + dir
        val commit = n in 0..last && (kotlin.math.abs(dx) / width > 0.22f || v / density * -dir > 500f)
        if (commit) onCommit(Tab.entries[n])
        motion.transition {
            // The last drag step may not have run yet: start from where the finger left the pages.
            place()
            if (commit) {
                coroutineScope {
                    launch { motion.slide[c].animateTo(-dir * width / travel, slideSpec, v / travel) }
                    launch { motion.slide[n].animateTo(0f, slideSpec, v / travel) }
                }
                // The page left behind waits hidden, ready for the next switch.
                motion.alpha[c].snapTo(0f)
                motion.slide[c].snapTo(-dir.toFloat())
            } else {
                coroutineScope {
                    launch { motion.slide[c].animateTo(0f, slideSpec, v / travel) }
                    if (n in 0..last) launch { motion.slide[n].animateTo(dir * width / travel, slideSpec, v / travel) }
                }
                if (n in 0..last) {
                    motion.alpha[n].snapTo(0f)
                    motion.slide[n].snapTo(dir.toFloat())
                }
            }
        }
    }
}
