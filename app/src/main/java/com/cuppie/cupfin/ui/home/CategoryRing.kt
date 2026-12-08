package com.cuppie.cupfin.ui.home

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.cuppie.cupfin.ui.common.ringColor
import com.cuppie.cupfin.data.Categories
import com.cuppie.cupfin.domain.headline
import com.cuppie.cupfin.ui.theme.CupFinColors
import com.cuppie.cupfin.ui.theme.PathIcons
import com.cuppie.cupfin.ui.theme.Springs
import com.cuppie.cupfin.ui.theme.cupText
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

// Geometry in dp, from the prototype's 260 px box (HANDOFF §8.3).
private const val BOX = 260f
private const val C = 130f
private const val R = 80f
private const val STROKE = 28f
private const val CAP = STROKE / 2f
private const val CAP_RIM = 16.5f
private const val BADGE = 10.5f
private const val ICON = 14f
private const val LABEL_R = R + 32f

/** The cap's angular radius: each body starts this much before its start angle, hidden under the previous cap. */
private val DG = (CAP / R * 180f / PI).toFloat()

private class Seg(val slot: Int, val start: Float, val end: Float, val share: Float)

/**
 * Thick ring of the seven ring slots. Each segment ends in a rounded cap that overlaps the start of
 * the next one, with a thin white rim on the overlapping side only and a white badge with the
 * category icon. The geometry took the prototype three attempts; it is kept exactly:
 * a body runs from (start − DG) to (end − DG), so its cap ends exactly at its end angle, and the last
 * segment's cap is redrawn, front half only, over the first segment's start.
 *
 * Animation (HANDOFF §5.3, the heaviest one): the clockwise reveal runs on the default spatial
 * spring, values re-spring on the slow spatial spring. Everything is read in the draw phase.
 */
@Composable
fun CategoryRing(
    slots: List<Long>,
    total: Long,
    replayKey: String,
    onOpen: (slot: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Replay the reveal on first show and on a period change, not on a tab switch.
    var shownKey by rememberSaveable { mutableStateOf<String?>(null) }
    val replay = shownKey != replayKey
    val values = remember { List(slots.size) { i -> Animatable(if (replay) 0f else slots[i].toFloat()) } }
    val sweep = remember { Animatable(if (replay) 0f else 1f) }
    val center = remember { Animatable(if (replay) 0f else total.toFloat()) }

    val reveal = Springs.spatial<Float>()
    val valueSpec = Springs.spatialSlow<Float>()
    val countSpec = Springs.effectsSlow<Float>()
    LaunchedEffect(replayKey) {
        if (shownKey != replayKey) {
            sweep.snapTo(0f)
            shownKey = replayKey
        }
        sweep.animateTo(1f, reveal)
    }
    LaunchedEffect(slots, total) {
        coroutineScope {
            slots.forEachIndexed { i, v -> launch { values[i].animateTo(v.toFloat(), valueSpec) } }
            launch { center.animateTo(total.toFloat(), countSpec) }
        }
    }

    val open = rememberUpdatedState(onOpen)
    val measurer = rememberTextMeasurer(cacheSize = 24)
    val pctStyle = cupText(13, 700, lineHeight = 18, tabular = true).copy(color = CupFinColors.TextSecondary)
    val totalStyle = cupText(26, 800, lineHeight = 30, letterSpacingPx = -0.8f, tabular = true).copy(color = CupFinColors.Accent)
    val unitStyle = cupText(12, 700).copy(color = CupFinColors.TextSecondary)
    val icons = Categories.ringSlots.map { rememberVectorPainter(PathIcons.vector(Categories[it].icon, 2.5f)) }

    fun segments(): List<Seg> {
        val v = values.map { it.value.coerceAtLeast(0f) }
        val sum = v.sum().takeIf { it > 0f } ?: 1f
        val sw = sweep.value.coerceIn(0f, 1f)
        var ang = -90f
        return v.mapIndexedNotNull { i, x ->
            val st = ang
            val en = ang + x / sum * 360f * sw
            ang = en
            if (x <= 0f) null else Seg(i, st, en, x / sum)
        }
    }

    Canvas(
        modifier
            .size(BOX.dp)
            .semantics { contentDescription = "Доли категорий в расходах" }
            .pointerInput(Unit) {
                detectTapGestures { p ->
                    val k = size.width / BOX
                    hitTest(segments(), p.x / k, p.y / k)?.let { open.value(it) }
                }
            },
    ) {
        val k = size.width / BOX
        val segs = segments()
        if (sweep.value < 0.02f || segs.isEmpty()) return@Canvas
        fun pt(angle: Float, r: Float) = Offset(
            (C + r * cos(angle.rad())) * k,
            (C + r * sin(angle.rad())) * k,
        )

        // Back to front: the first segment's cap must lie on top of the second's body, and so on.
        for (s in segs.asReversed()) {
            val color = ringColor(s.slot)
            val cap = pt(s.end - DG, R)
            drawCircle(Color.White, CAP_RIM * k, cap)
            if (s.end - s.start > 0f) {
                drawArc(
                    color = color,
                    startAngle = s.start - DG,
                    sweepAngle = s.end - s.start,
                    useCenter = false,
                    topLeft = Offset((C - R) * k, (C - R) * k),
                    size = Size(2 * R * k, 2 * R * k),
                    style = Stroke(STROKE * k),
                )
            }
            drawCircle(color, CAP * k, cap)
        }

        // Close the ring: the front half of the last cap over the first segment's start.
        if (sweep.value > 0.985f) {
            val last = segs.last()
            val a = last.end - DG
            val cap = pt(a, R)
            for ((r, c) in listOf(CAP_RIM to Color.White, CAP to ringColor(last.slot))) {
                drawArc(c, a, 180f, useCenter = true, topLeft = cap - Offset(r * k, r * k), size = Size(2 * r * k, 2 * r * k))
            }
        }

        for (s in segs) {
            val cap = pt(s.end - DG, R)
            drawCircle(Color.White, BADGE * k, cap)
            translate(cap.x - ICON / 2 * k, cap.y - ICON / 2 * k) {
                with(icons[s.slot]) { draw(Size(ICON * k, ICON * k), colorFilter = ColorFilter.tint(CupFinColors.Accent)) }
            }
            val label = measurer.measure("${(s.share * 100).roundToInt()}%", pctStyle)
            val at = pt((s.start + s.end) / 2f, LABEL_R)
            drawText(label, topLeft = Offset(at.x - label.size.width / 2f, at.y - label.size.height / 2f))
        }

        drawCentre(measurer.measure(headline(center.value.toDouble(), total).number, totalStyle), 106f, k)
        drawCentre(measurer.measure(headline(center.value.toDouble(), total).unit, unitStyle), 136f, k)
    }
}

private fun Float.rad() = this * PI.toFloat() / 180f

private fun DrawScope.drawCentre(layout: androidx.compose.ui.text.TextLayoutResult, top: Float, k: Float) {
    drawText(layout, topLeft = Offset((size.width - layout.size.width) / 2f, top * k))
}

/** Which slot a tap at (x, y) in dp hits: caps and badges first (topmost first), then the arc bodies. */
private fun hitTest(segs: List<Seg>, x: Float, y: Float): Int? {
    for (s in segs) {
        val a = (s.end - DG).rad()
        val cx = C + R * cos(a)
        val cy = C + R * sin(a)
        if (hypot(x - cx, y - cy) <= CAP + 4f) return s.slot
    }
    val r = hypot(x - C, y - C)
    if (r < R - CAP - 6f || r > R + CAP + 6f) return null
    val theta = atan2(y - C, x - C) * 180f / PI.toFloat()
    for (s in segs) {
        val from = s.start - DG
        val rel = ((theta - from) % 360f + 360f) % 360f
        if (rel <= s.end - s.start) return s.slot
    }
    return null
}
