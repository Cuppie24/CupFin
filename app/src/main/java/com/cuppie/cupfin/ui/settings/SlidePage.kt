package com.cuppie.cupfin.ui.settings

import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.graphics.CompositingStrategy
import com.cuppie.cupfin.ui.common.BackGesture
import kotlinx.coroutines.flow.distinctUntilChanged
import com.cuppie.cupfin.ui.shell.BACK_SHRINK
import com.cuppie.cupfin.ui.shell.BackCorner
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.cuppie.cupfin.ui.theme.CupFinColors
import com.cuppie.cupfin.ui.theme.Glyphs
import com.cuppie.cupfin.ui.theme.PathIcon
import com.cuppie.cupfin.ui.theme.Springs
import com.cuppie.cupfin.ui.theme.cupText
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/**
 * A full page that slides in from the right (72 dp on the default spatial spring) while fading in
 * on the slow effects spring, over the tabs but under the bottom bar (HANDOFF §12). Only composed
 * while open or animating; back closes it.
 */
@Composable
fun SlidePage(
    open: Boolean,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    onCovering: (Boolean) -> Unit = {},
    content: @Composable () -> Unit,
) {
    val slide = remember { Animatable(0f) }
    val fade = remember { Animatable(0f) }
    val back = remember { Animatable(0f) }
    // True while the page is settled and opaque over the whole screen, so what is under it need not be drawn.
    val covering = rememberUpdatedState(onCovering)
    val isOpen = rememberUpdatedState(open)
    LaunchedEffect(Unit) {
        snapshotFlow { isOpen.value && slide.value >= 0.999f && fade.value >= 0.999f && back.value == 0f }
            .distinctUntilChanged()
            .collect { covering.value(it) }
    }
    val spatial = Springs.spatial<Float>()
    val effectsSlow = Springs.effectsSlow<Float>()
    LaunchedEffect(open) {
        val target = if (open) 1f else 0f
        if (open) back.snapTo(0f)
        coroutineScope {
            launch { slide.animateTo(target, spatial) }
            fade.animateTo(target, effectsSlow)
        }
    }
    val visible by remember { derivedStateOf { fade.value > 0.01f } }
    if (!open && !visible) return
    // Edge swipe: the page shrinks and moves half its travel right, the tabs showing around it;
    // release closes it with the usual slide (the page leaves still shrunk).
    BackGesture(enabled = open, progress = back, onBack = onClose)

    Box(
        modifier
            .fillMaxSize()
            .graphicsLayer {
                val b = back.value.coerceIn(0f, 1f)
                translationX = 72.dp.toPx() * (1f - slide.value + 0.5f * b)
                alpha = (fade.value * 1.6f).coerceIn(0f, 1f)
                scaleX = 1f - BACK_SHRINK * b
                scaleY = 1f - BACK_SHRINK * b
                shape = BackCorner
                clip = b > 0f
                compositingStrategy = CompositingStrategy.ModulateAlpha
            }
            .background(CupFinColors.Page)
            // Nothing underneath reacts while the page is up.
            .pointerInput(Unit) { detectTapGestures { } },
    ) { content() }
}

/** 48 dp title row: round back button and the page title. */
@Composable
fun PageTitle(title: String, backLabel: String, onBack: () -> Unit) {
    Row(Modifier.height(48.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(
            Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(CupFinColors.Tonal)
                .clickable(role = Role.Button, onClick = onBack)
                .semantics { contentDescription = backLabel },
            contentAlignment = Alignment.Center,
        ) { PathIcon(Glyphs.ChevronLeft, size = 22.dp, strokeWidth = 2.6f) }
        Text(title, style = cupText(24, 800, letterSpacingPx = -0.5f), maxLines = 1)
    }
}
