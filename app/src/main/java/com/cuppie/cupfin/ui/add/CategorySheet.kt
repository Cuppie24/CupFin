package com.cuppie.cupfin.ui.add

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.cuppie.cupfin.ui.common.CategoryToggleTile
import com.cuppie.cupfin.ui.common.tint
import com.cuppie.cupfin.ui.theme.CupFinColors
import com.cuppie.cupfin.ui.theme.Springs
import com.cuppie.cupfin.ui.theme.cupText
import kotlinx.coroutines.launch

/**
 * Position of the "Ещё" sheet: 0 = fully open, [closed] = off screen below. Shared with Сохранить,
 * which fades and drops while the sheet is up (HANDOFF §9).
 */
@Stable
class SheetMotion {
    val offset = Animatable(100_000f)
    var closed by mutableFloatStateOf(100_000f)
    /** Finger speed handed from a drag release to the spring that follows it. */
    var flingVelocity = 0f

    /** 0 = closed, 1 = open. */
    val progress: Float get() = if (closed <= 0f) 0f else (1f - offset.value / closed).coerceIn(0f, 1f)
}

/**
 * "Все категории": search and a grid of every category of the current direction. Closes by
 * dragging its header down (over 120 dp or faster than 900 dp/s), and the spring picks up the
 * finger's speed. Pulling up meets 5× resistance.
 */
@Composable
fun CategorySheet(form: AddFormState, motion: SheetMotion, modifier: Modifier = Modifier) {
    val spatial = Springs.spatial<Float>()
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    var heightPx by remember { mutableIntStateOf(0) }

    val focus = LocalFocusManager.current
    LaunchedEffect(form.sheetOpen, heightPx) {
        if (!form.sheetOpen) focus.clearFocus()
        if (heightPx == 0) return@LaunchedEffect
        motion.closed = heightPx + with(density) { 40.dp.toPx() } // past the edge, shadow included
        if (!form.sheetOpen && motion.offset.value > motion.closed) motion.offset.snapTo(motion.closed)
        val v = motion.flingVelocity
        motion.flingVelocity = 0f
        motion.offset.animateTo(if (form.sheetOpen) 0f else motion.closed, spatial, initialVelocity = v)
    }

    val drag = rememberDraggableState { delta ->
        val cur = motion.offset.value
        val minY = -with(density) { 12.dp.toPx() }
        val next = (cur + if (cur + delta < 0f) delta * 0.2f else delta).coerceAtLeast(minY)
        scope.launch { motion.offset.snapTo(next) }
    }

    Column(
        modifier
            .fillMaxSize()
            .onSizeChanged { heightPx = it.height }
            .graphicsLayer { translationY = motion.offset.value }
            .shadow(24.dp, RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp), ambientColor = CupFinColors.Accent, spotColor = CupFinColors.Accent)
            .background(CupFinColors.Card, RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
            .padding(horizontal = 16.dp),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .draggable(
                    drag,
                    Orientation.Vertical,
                    enabled = form.sheetOpen,
                    onDragStopped = { velocity ->
                        val dpPerSec = velocity / density.density
                        val travelled = motion.offset.value / density.density
                        if (travelled > 120f || dpPerSec > 900f) {
                            motion.flingVelocity = velocity
                            form.closeSheet()
                        } else {
                            motion.offset.animateTo(0f, spatial, initialVelocity = velocity)
                        }
                    },
                )
                .padding(top = 10.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                Modifier
                    .align(Alignment.CenterHorizontally)
                    .size(48.dp, 5.dp)
                    .background(CupFinColors.Disabled, RoundedCornerShape(3.dp)),
            )
            Text("Все категории", style = cupText(20, 800, lineHeight = 28, letterSpacingPx = -0.3f))
        }
        BasicTextField(
            state = form.sheetQuery,
            modifier = Modifier.fillMaxWidth().height(52.dp).semantics { contentDescription = "Поиск категории" },
            textStyle = cupText(16, 600).copy(color = CupFinColors.Accent),
            lineLimits = TextFieldLineLimits.SingleLine,
            cursorBrush = SolidColor(CupFinColors.Accent),
            decorator = { field ->
                Box(
                    Modifier.fillMaxSize().clip(RoundedCornerShape(26.dp)).background(CupFinColors.Page).padding(horizontal = 20.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (form.sheetQuery.text.isEmpty()) Text("Поиск", style = cupText(16, 600), color = CupFinColors.TextSecondary)
                    field()
                }
            },
        )
        val q = form.sheetQuery.text.toString().trim().lowercase()
        val shown = form.categories.filter { q.isEmpty() || it.name.lowercase().contains(q) }
        Column(
            Modifier
                .padding(top = 12.dp)
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .imePadding()
                .padding(bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (shown.isEmpty()) {
                Text("Ничего не найдено", style = cupText(15, 600), color = CupFinColors.TextSecondary, modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp))
            }
            shown.chunked(4).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { c ->
                        CategoryToggleTile(
                            c.name, c.icon, c.id == form.category, { form.pickFromSheet(c.id) },
                            Modifier.weight(1f), radiusOn = 34f, role = Role.RadioButton, iconColor = c.tint,
                        )
                    }
                    repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}
