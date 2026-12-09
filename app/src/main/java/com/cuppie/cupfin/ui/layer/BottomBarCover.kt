package com.cuppie.cupfin.ui.layer

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * How far the bottom bar (tab pill and "+") is out of view right now, 0…1, for whatever sits just above
 * it (the toast, HANDOFF §5.4).
 *
 * Nobody lists the layers that hide the bar by hand: each layer reports its own motion while it is
 * composed, and this is the largest of them. [SlidePage] reports its slide (a full-screen page covers the
 * bar, and Настройки slides it away), [BottomSheet] its progress (a sheet covers the bar's strip). Layers
 * built on those two get it for free; a hand-built layer that hides the bar calls [HidesBottomBar].
 */
@Stable
class BottomBarCover {
    private val layers = mutableStateListOf<() -> Float>()

    /** 0 = the bar is fully in view, 1 = fully hidden. Reads animation state: read it in the draw phase. */
    val hidden: Float
        get() {
            var m = 0f
            for (i in layers.indices) m = maxOf(m, layers[i]().coerceIn(0f, 1f))
            return m
        }

    internal fun add(layer: () -> Float) = layers.add(layer)
    internal fun remove(layer: () -> Float) = layers.remove(layer)
}

/** Outside [AppShell] (previews, tests) layers report to this one, which nothing reads. */
private val Unread = BottomBarCover()

val LocalBottomBarCover = staticCompositionLocalOf { Unread }

/** Reports that this layer hides the bottom bar by [amount] (0…1, read in the draw phase) while composed. */
@Composable
fun HidesBottomBar(amount: () -> Float) {
    val cover = LocalBottomBarCover.current
    val current by rememberUpdatedState(amount)
    val layer = remember { { current() } }
    DisposableEffect(cover) {
        cover.add(layer)
        onDispose { cover.remove(layer) }
    }
}
