package com.cuppie.cupfin.ui.common

import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.draw.drawBehind
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.dp
import com.cuppie.cupfin.ui.theme.CupFinColors
import com.cuppie.cupfin.ui.theme.Springs
import kotlin.math.roundToInt

/**
 * The app's dropdown-like overlay (HANDOFF §5.2, asked for three times): it opens above the
 * content, darkens the background to 40 % black, and closes on an outside tap that never reaches
 * what is underneath. The panel grows to its content's height on the default spatial spring and
 * follows later height changes (e.g. list ↔ calendar); its content fades on the effects spring.
 * Height is applied in the layout phase only.
 */
@Composable
fun DropdownOverlay(
    open: Boolean,
    onDismiss: () -> Unit,
    panelModifier: Modifier,
    content: @Composable () -> Unit,
) {
    val fade = remember { Animatable(0f) }
    val height = remember { Animatable(0f) }
    var contentHeight by remember { mutableStateOf(0) }
    val effects = Springs.effects<Float>()
    val spatial = Springs.spatial<Float>()

    val back = remember { Animatable(0f) }
    LaunchedEffect(open) {
        if (open) back.snapTo(0f) else back.animateTo(0f, spatial)
    }
    LaunchedEffect(open) { fade.animateTo(if (open) 1f else 0f, effects) }
    LaunchedEffect(open, contentHeight) { height.animateTo(if (open) contentHeight.toFloat() else 0f, spatial) }
    // Edge swipe shrinks the panel towards its top edge; release closes it as an outside tap would.
    BackGesture(enabled = open, progress = back, onBack = onDismiss)

    // Read through derivedStateOf so the fade itself does not recompose the panel every frame.
    val visible by remember { derivedStateOf { fade.value > 0f || height.value > 0f } }
    if (!open && !visible) return

    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .drawBehind { drawRect(CupFinColors.Accent, alpha = 0.4f * fade.value.coerceIn(0f, 1f)) }
                .then(if (open) Modifier.pointerInput(Unit) { detectTapGestures { onDismiss() } } else Modifier),
        )
        Box(
            panelModifier
                .layout { measurable, constraints ->
                    // Bounded by the space below the panel's top, so tall content can scroll inside.
                    val p = measurable.measure(constraints.copy(minHeight = 0))
                    if (p.height != contentHeight) contentHeight = p.height
                    val h = height.value.coerceAtLeast(0f).roundToInt()
                    layout(p.width, h) { p.place(0, 0) }
                }
                .graphicsLayer {
                    val s = 1f - 0.1f * back.value.coerceIn(0f, 1f)
                    scaleX = s
                    scaleY = s
                    transformOrigin = TransformOrigin(0.5f, 0f)
                }
                .clip(RoundedCornerShape(28.dp))
                // Swallow taps inside the panel that miss its controls, so they do not close it.
                .pointerInput(Unit) { detectTapGestures { } },
        ) {
            Box(
                Modifier
                    .graphicsLayer { alpha = fade.value }
                    .clip(RoundedCornerShape(28.dp))
                    .background(CupFinColors.Card),
            ) { content() }
        }
    }
}
