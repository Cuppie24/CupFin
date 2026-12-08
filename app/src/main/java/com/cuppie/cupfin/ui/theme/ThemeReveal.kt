package com.cuppie.cupfin.ui.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import kotlin.math.hypot
import kotlin.math.max

/** Where the next theme switch was tapped (root coordinates); the reveal grows from there. */
@Stable
class ThemeReveal {
    var tapOrigin: Offset? = null
    internal var capture by mutableStateOf(false)
    internal var snapshot by mutableStateOf<ImageBitmap?>(null)
    internal var origin = Offset.Zero
    internal val progress = Animatable(0f)
}

val LocalThemeReveal = staticCompositionLocalOf { ThemeReveal() }

private val RevealEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

/**
 * HANDOFF §12, Тема: a switch made by a tap spreads the new theme as a circle from the finger over the
 * old one (650 ms). Cost: one snapshot of the screen at the switch (the content is recorded into a layer
 * for that one frame only), then the old picture is drawn outside a growing circle; nothing runs
 * otherwise. A switch with no tap (the phone's theme changing under "Как в системе") is instant.
 */
@Composable
fun ThemeRevealHost(dark: Boolean, reveal: ThemeReveal, content: @Composable () -> Unit) {
    val layer = rememberGraphicsLayer()
    LaunchedEffect(dark) {
        val target = if (dark) DarkPalette else LightPalette
        val from = reveal.tapOrigin
        reveal.tapOrigin = null
        if (CupFinColors.palette === target) return@LaunchedEffect
        if (from == null) {
            CupFinColors.palette = target
            return@LaunchedEffect
        }
        // Record the next frame, then take the picture from it.
        reveal.capture = true
        withFrameNanos { }
        withFrameNanos { }
        val picture = layer.toImageBitmap()
        reveal.capture = false
        reveal.origin = from
        reveal.progress.snapTo(0f)
        reveal.snapshot = picture
        CupFinColors.palette = target
        try {
            reveal.progress.animateTo(1f, tween(650, easing = RevealEasing))
        } finally {
            reveal.snapshot = null
        }
    }
    Box(
        Modifier
            .fillMaxSize()
            .drawWithContent {
                if (reveal.capture) {
                    layer.record { this@drawWithContent.drawContent() }
                    drawLayer(layer)
                } else {
                    drawContent()
                }
                val old = reveal.snapshot ?: return@drawWithContent
                val o = reveal.origin
                val far = max(
                    max(hypot(o.x, o.y), hypot(size.width - o.x, o.y)),
                    max(hypot(o.x, size.height - o.y), hypot(size.width - o.x, size.height - o.y)),
                )
                val circle = Path().apply { addOval(Rect(o, far * reveal.progress.value)) }
                clipPath(circle, ClipOp.Difference) { drawImage(old) }
            },
    ) { content() }
}

/** The palette for a theme setting, given whether the phone is in dark mode. */
fun paletteDark(mode: com.cuppie.cupfin.data.ThemeMode, systemDark: Boolean): Boolean = when (mode) {
    com.cuppie.cupfin.data.ThemeMode.Light -> false
    com.cuppie.cupfin.data.ThemeMode.Dark -> true
    com.cuppie.cupfin.data.ThemeMode.System -> systemDark
}

