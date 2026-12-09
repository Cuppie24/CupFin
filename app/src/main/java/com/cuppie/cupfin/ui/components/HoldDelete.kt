package com.cuppie.cupfin.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.cuppie.cupfin.ui.theme.CupFinColors
import com.cuppie.cupfin.ui.theme.Glyphs
import com.cuppie.cupfin.ui.theme.PathIcon
import com.cuppie.cupfin.ui.theme.Springs
import com.cuppie.cupfin.ui.theme.cupText
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** The red alert of a permanent delete: warning glyph and red-ink lines on the pale red card. */
@Composable
fun DangerNote(vararg lines: String, modifier: Modifier = Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            .background(CupFinColors.WarnBg, RoundedCornerShape(20.dp))
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        PathIcon(Glyphs.Warning, size = 22.dp, strokeWidth = 2.2f, tint = CupFinColors.Destructive)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            lines.forEach { Text(it, style = cupText(14, 600, lineHeight = 20), color = CupFinColors.WarnInk) }
        }
    }
}

/** A centred one-line text button under a sheet's main button ("Отмена", "Удалить навсегда"). */
@Composable
fun SheetTextButton(text: String, color: Color, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Text(
            text,
            style = cupText(15, 700),
            color = color,
            modifier = Modifier
                .height(44.dp)
                .clip(RoundedCornerShape(22.dp))
                .clickable(role = Role.Button, onClick = onClick)
                .padding(horizontal = 16.dp)
                .wrapCenter(),
        )
    }
}

/** Centres a single line of text vertically inside its fixed height. */
private fun Modifier.wrapCenter(): Modifier = layout { measurable, constraints ->
    val p = measurable.measure(constraints.copy(minHeight = 0))
    val h = constraints.maxHeight.takeIf { it != Int.MAX_VALUE } ?: p.height
    layout(p.width, h) { p.place(0, (h - p.height) / 2) }
}

/**
 * Black [mergeLabel] in merge mode; in delete mode a pale red "Удерживайте, чтобы удалить"
 * that fills with red left to right while held ([holdMs]) and deletes when full; letting go early
 * drains it. Удалить навсегда (счёт) and Удалить все данные (always [forever], [mode] 1).
 */
@Composable
fun HoldDeleteButton(
    forever: Boolean,
    mode: () -> Float,
    mergeLabel: String,
    onMerge: () -> Unit,
    holdMs: Int,
    description: String,
    onHold: (Boolean) -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val fill = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    var held by remember { mutableStateOf(false) }
    val press by animateFloatAsState(if (held) 0.97f else 1f, Springs.spatialFast(), label = "holdScale")
    val done by rememberUpdatedState(onDone)
    val drain = Springs.spatialFast<Float>()
    LaunchedEffect(forever) { if (!forever) fill.snapTo(0f) }
    val shape = RoundedCornerShape(26.dp)
    Box(
        modifier
            .fillMaxWidth()
            .height(52.dp)
            .graphicsLayer {
                scaleX = press
                scaleY = press
            }
            .clip(shape)
            .drawBehind {
                val k = mode().coerceIn(0f, 1f)
                drawRect(lerp(CupFinColors.Accent, CupFinColors.HoldBg, k))
                val f = fill.value
                if (f > 0f) drawRect(CupFinColors.Destructive, size = Size(size.width * f, size.height))
            }
            .then(
                if (forever) {
                    Modifier
                        .pointerInput(Unit) {
                            detectTapGestures(onPress = {
                                held = true
                                onHold(true)
                                var job: Job? = null
                                job = scope.launch {
                                    fill.animateTo(1f, tween((holdMs * (1f - fill.value)).roundToInt(), easing = LinearEasing))
                                    done()
                                }
                                tryAwaitRelease()
                                held = false
                                onHold(false)
                                if (fill.value < 1f) {
                                    job.cancel()
                                    scope.launch { fill.animateTo(0f, drain) }
                                }
                            })
                        }
                        .semantics {
                            role = Role.Button
                            contentDescription = description
                            onClick { done(); true }
                        }
                } else {
                    Modifier.clickable(role = Role.Button, onClick = onMerge)
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (forever) {
            val light = fill.value > 0.45f
            Text(
                if (held) "Не отпускайте…" else "Удерживайте, чтобы удалить",
                style = cupText(16, 700),
                color = if (light) CupFinColors.OnAccent else CupFinColors.WarnInk,
                modifier = Modifier.graphicsLayer { alpha = mode().coerceIn(0f, 1f) },
            )
        } else {
            Text(
                mergeLabel,
                style = cupText(16, 700),
                color = CupFinColors.OnAccent,
                modifier = Modifier.graphicsLayer { alpha = (1f - mode()).coerceIn(0f, 1f) },
            )
        }
    }
}
