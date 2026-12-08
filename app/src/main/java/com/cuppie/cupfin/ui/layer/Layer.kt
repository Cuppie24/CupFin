package com.cuppie.cupfin.ui.layer

import androidx.compose.runtime.getValue
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.input.pointer.pointerInput
import com.cuppie.cupfin.ui.theme.CupFinColors
import com.cuppie.cupfin.ui.theme.Springs
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.abs

/*
 * The building blocks every layer (sheet, dialog, dropdown, floating field, editor) is made of:
 * a [Reveal] for its open/close springs, a [Scrim] under it, [consumeTaps] on its surface, and
 * [BackGesture] with [backShrink] for predictive back.
 */

/**
 * A layer's open progress: [move] (position, size, scale) on a spatial spring and [fade] on the
 * effects spring, both 0 = closed, 1 = open; [back] is the predictive-back progress. Read them in the
 * draw or layout phase only.
 */
@Stable
class Reveal {
    val move = Animatable(0f)
    val fade = Animatable(0f)
    val back = Animatable(0f)

    /** Still on screen: open, or closing. */
    val visible: Boolean get() = abs(move.value) > 0.001f || fade.value > 0.001f
}

/** A [Reveal] that springs to [open]: [move] on [moveSpec] (default spatial), [fade] on effects. */
@Composable
fun rememberReveal(open: Boolean, moveSpec: FiniteAnimationSpec<Float> = Springs.spatial()): Reveal {
    val reveal = remember { Reveal() }
    val fadeSpec = Springs.effects<Float>()
    val spatial = Springs.spatial<Float>()
    LaunchedEffect(open) {
        val target = if (open) 1f else 0f
        if (open) reveal.back.snapTo(0f)
        coroutineScope {
            launch { reveal.move.animateTo(target, moveSpec) }
            if (!open) launch { reveal.back.animateTo(0f, spatial) }
            reveal.fade.animateTo(target, fadeSpec)
        }
    }
    return reveal
}

/**
 * Whether a layer should be composed: while [open] and until its close animation ends. Read through
 * derivedStateOf, so the animation frames do not recompose the caller.
 */
@Composable
fun Reveal.shown(open: Boolean): Boolean {
    val visible by remember(this) { derivedStateOf { visible } }
    return open || visible
}

/**
 * Full-screen darkening under a layer. A tap on it calls [onTap] and never reaches what is
 * underneath; with [onTap] = null it lets touches through (while the layer is closing).
 */
@Composable
fun Scrim(alpha: () -> Float, onTap: (() -> Unit)?, modifier: Modifier = Modifier) {
    val tap by rememberUpdatedState(onTap)
    Box(
        modifier
            .fillMaxSize()
            .drawBehind {
                val a = alpha()
                if (a > 0f) drawRect(CupFinColors.Accent, alpha = a)
            }
            .then(if (onTap != null) Modifier.pointerInput(Unit) { detectTapGestures { tap?.invoke() } } else Modifier),
    )
}

/** Swallows taps that miss a layer's controls, so they neither close it nor reach what is under it. */
fun Modifier.consumeTaps(): Modifier = pointerInput(Unit) { detectTapGestures { } }

/**
 * Predictive back inside a layer's own graphicsLayer: it shrinks by up to [amount] towards [origin] as
 * the edge swipe goes on ([back] = 0…1).
 */
fun GraphicsLayerScope.backShrink(back: Float, amount: Float = 0.05f, origin: TransformOrigin = TransformOrigin.Center) {
    val s = 1f - amount * back.coerceIn(0f, 1f)
    scaleX = s
    scaleY = s
    transformOrigin = origin
}

/**
 * A soft shadow cast by this graphicsLayer itself, in the accent colour, with the content clipped to
 * [shape]. Use it instead of Modifier.shadow on anything that fades: a faded layer is drawn through an
 * off-screen buffer the size of its bounds, which would cut a separate shadow off at a square edge.
 */
fun GraphicsLayerScope.castShadow(elevation: Dp, shape: Shape) {
    shadowElevation = elevation.toPx()
    this.shape = shape
    clip = true
    ambientShadowColor = CupFinColors.Accent
    spotShadowColor = CupFinColors.Accent
}
