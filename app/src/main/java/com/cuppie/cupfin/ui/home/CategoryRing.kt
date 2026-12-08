package com.cuppie.cupfin.ui.home

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.graphics.lerp
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.runtime.rememberUpdatedState
import kotlin.math.atan2
import kotlin.math.sqrt
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.cuppie.cupfin.domain.headline
import com.cuppie.cupfin.ui.theme.CupFinColors
import com.cuppie.cupfin.ui.theme.PathIcons
import com.cuppie.cupfin.ui.theme.Springs
import com.cuppie.cupfin.ui.theme.cupText
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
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
/** The widest a chosen category's name may be in the ring's hole. */
private const val NAME_W = 104f

/** The cap's angular radius: each body starts this much before its start angle, hidden under the previous cap. */
private val DG = (CAP / R * 180f / PI).toFloat()

/** The gap left for the white rim where the first segment starts at the top. */
private val HG = (2.5f / R * 180f / PI).toFloat()

// HANDOFF §8.3: badges and percentages only on segments large enough to hold them. A badge sits on
// the segment's own cap; it fits when it clears the previous segment's cap and rim, which reach
// CAP_RIM past that segment's end: badge + rim + 1.5 dp of air, as an angle (about 21°).
private val ICON_MIN_DEG = ((BADGE + CAP_RIM + 1.5f) / R * 180f / PI).toFloat()

/** The thin line between two straight (small) segments, as an angle: the rim's 2.5 dp. */
private val SEP_DEG = (2.5f / R * 180f / PI).toFloat()
private const val LABEL_MIN_DEG = 14f

// A short segment's body shows only where its cap and the previous cap's rim leave the ring's edge
// uncovered. Below about 9° that is two hairline slivers along the rim, which read as an outline, so the
// body is left out; from 9° to 15° it widens in, and from 15° on it is full width and fills the waist
// between the two caps (without it a 6 % segment would be a loose circle).
private const val BODY_MIN_DEG = 9f
private const val BODY_FULL_DEG = 15f

/** One ring segment: a category, or several small ones together (HANDOFF §8.3). */
data class RingItem(val key: String, val name: String, val amount: Long, val color: Color, val icon: String)

/** [share] follows the animation; [target] is the final share, which decides whether a badge or label fits. */
private class Seg(val slot: Int, val start: Float, val end: Float, val share: Float, val target: Float)

/**
 * Thick ring of one direction's categories, [items] largest first (the small ones grouped, see
 * [com.cuppie.cupfin.domain.ringParts]). Each segment ends in a rounded cap that overlaps the start of
 * the next one, with a thin white rim on the overlapping side only and a white badge with the
 * category icon. The geometry took the prototype five attempts; it is kept exactly: a body runs from
 * (start − DG) to (end − DG), so its cap ends exactly at its end angle, and the closing joint at the top
 * needs three pieces (see below).
 *
 * Animation (HANDOFF §5.3, the heaviest one): the clockwise reveal runs on the default spatial
 * spring, values re-spring on the slow spatial spring. Everything is read in the draw phase.
 */
@Composable
fun CategoryRing(
    items: List<RingItem>,
    total: Long,
    replayKey: String,
    description: String,
    selected: String?,
    onSelect: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Replay the reveal on first show and on a period change, not on a tab switch.
    var shownKey by rememberSaveable { mutableStateOf<String?>(null) }
    val replay = shownKey != replayKey
    // One value per category ever shown here, so a category that leaves springs to 0 while the others
    // grow into its place. A new one starts at 0 and springs in (or snaps, under a replayed sweep).
    val values = remember { HashMap<String, Animatable<Float, AnimationVector1D>>() }
    val firstShow = values.isEmpty() && !replay
    for (it in items) values.getOrPut(it.key) { Animatable(if (firstShow) it.amount.toFloat() else 0f) }
    val sweep = remember { Animatable(if (replay) 0f else 1f) }
    val center = remember { Animatable(if (replay) 0f else total.toFloat()) }

    // HANDOFF §5.1: the ring has its own slower spring, for the sweep and the values alike.
    val reveal = Springs.ring<Float>()
    val valueSpec = reveal
    val countSpec = Springs.effectsSlow<Float>()
    LaunchedEffect(replayKey) {
        if (shownKey != replayKey) {
            sweep.snapTo(0f)
            shownKey = replayKey
        }
        sweep.animateTo(1f, reveal)
    }
    // A period change replays the sweep: the values jump to the new period, so the sweep alone moves the
    // ring. Springing them too let the old period's categories (not drawn, but still in the sum) shrink
    // under the sweep: a single category then crept in slowly and shot round at the end.
    val replaying = replay
    LaunchedEffect(items, total) {
        val targets = items.associate { it.key to it.amount.toFloat() }
        coroutineScope {
            for ((key, a) in values.entries.toList()) {
                val v = targets[key] ?: 0f
                launch { if (replaying) a.snapTo(v) else a.animateTo(v, valueSpec) }
            }
        }
    }

    // A tapped segment (HANDOFF §8.3): the others fade towards the card, the centre shows its name and
    // amount. The fade is a colour blend, not alpha, so overlapping caps stay solid.
    val chosen = items.firstOrNull { it.key == selected }
    val fades = remember { HashMap<String, Animatable<Float, AnimationVector1D>>() }
    for (it in items) fades.getOrPut(it.key) { Animatable(0f) }
    val fadeSpec = Springs.effects<Float>()
    LaunchedEffect(chosen?.key, items) {
        for ((key, a) in fades.entries.toList()) launch { a.animateTo(if (chosen == null || key == chosen.key) 0f else 1f, fadeSpec) }
    }
    val centreTarget = chosen?.amount ?: total
    LaunchedEffect(centreTarget) { center.animateTo(centreTarget.toFloat(), countSpec) }

    val measurer = rememberTextMeasurer(cacheSize = 24)
    val pctStyle = cupText(13, 700, lineHeight = 18, tabular = true).copy(color = CupFinColors.TextSecondary)
    val totalStyle = cupText(26, 800, lineHeight = 30, letterSpacingPx = -0.8f, tabular = true).copy(color = CupFinColors.Accent)
    val unitStyle = cupText(12, 700).copy(color = CupFinColors.TextSecondary)
    val nameStyle = cupText(13, 700, lineHeight = 18).copy(color = CupFinColors.Accent)
    val icons = items.map { key(it.key) { rememberVectorPainter(PathIcons.vector(it.icon, 2.5f)) } }
    val colors = items.map { it.color }

    // Largest first, clockwise from the top, like the legend; [items] come in their final order, so the
    // order holds for the whole animation (sorting by the animated values swapped two arcs, and their
    // colours, the moment one grew past the other).
    fun segments(): List<Seg> {
        var sum = 0f
        for (a in values.values) sum += a.value.coerceAtLeast(0f)
        if (sum <= 0f) sum = 1f
        val sw = sweep.value.coerceIn(0f, 1f)
        val targetSum = items.sumOf { it.amount }.toFloat().takeIf { it > 0f } ?: 1f
        var ang = -90f
        // A category that left the period draws nothing while its value springs to 0; it sits after
        // the others, so its shrinking share is a closing gap at the top.
        return items.mapIndexed { i, item ->
            val x = values[item.key]?.value?.coerceAtLeast(0f) ?: 0f
            val st = ang
            val en = ang + x / sum * 360f * sw
            ang = en
            Seg(i, st, en, x / sum, item.amount / targetSum)
        }
    }

    // A tap on a segment, its cap or its percentage selects it; on the selected one, in the middle or
    // outside the ring clears the choice.
    val onTap by rememberUpdatedState { at: Offset, widthPx: Int ->
        val key = hitSegment(at, widthPx, segments())?.let { items[it.slot].key }
        onSelect(if (key == selected) null else key)
    }

    Canvas(
        modifier
            .size(BOX.dp)
            .pointerInput(Unit) { detectTapGestures { onTap(it, size.width) } }
            .semantics { contentDescription = description },
    ) {
        val k = size.width / BOX
        val segs = segments()
        if (sweep.value < 0.02f || segs.isEmpty()) return@Canvas
        fun pt(angle: Float, r: Float) = Offset(
            (C + r * cos(angle.rad())) * k,
            (C + r * sin(angle.rad())) * k,
        )
        val ringBox = Size(2 * R * k, 2 * R * k)
        val ringTopLeft = Offset((C - R) * k, (C - R) * k)
        fun arc(color: Color, from: Float, to: Float, width: Float = 1f) {
            if (to > from) drawArc(color, from, to - from, useCenter = false, topLeft = ringTopLeft, size = ringBox, style = Stroke(STROKE * k * width))
        }
        fun frontHalf(color: Color, at: Float, r: Float) {
            val c = pt(at, R)
            drawArc(color, at, 180f, useCenter = true, topLeft = c - Offset(r * k, r * k), size = Size(2 * r * k, 2 * r * k))
        }
        // The others fade towards the card while one is chosen.
        val card = CupFinColors.Card
        fun fade(s: Seg) = fades[items[s.slot].key]?.value ?: 0f
        fun colorOf(s: Seg) = fade(s).let { f -> if (f <= 0f) colors[s.slot] else lerp(colors[s.slot], card, 0.7f * f) }
        // HANDOFF §8.3: only a segment big enough for its badge gets the round end; by the final share,
        // so a segment keeps its shape while the ring sweeps in.
        fun flat(s: Seg) = s.target * 360f < ICON_MIN_DEG
        val first = segs.first()
        val last = segs.last()

        // HANDOFF §8.3, the closing joint, piece 1: an underlay in the first segment's colour beneath
        // everything in the zone of the last cap, so the corners around that cap are filled while small
        // segments near the joint stay on top.
        arc(colorOf(first), -90f - DG - 3f, -90f + HG + 0.6f)

        // Back to front: each cap lies over the start of the next segment.
        for ((index, s) in segs.withIndex().reversed()) {
            val color = colorOf(s)
            // Where this body starts: the first at the top (just past the rim gap); after a round end,
            // under that cap; after a straight piece, right at its separator.
            val prevFlat = index > 0 && flat(segs[index - 1])
            val from = when {
                s === first -> s.start + HG
                prevFlat -> s.start
                else -> s.start - DG
            }
            if (flat(s)) {
                // Too small for a round end and badge (it would be all cap, a bead): a straight piece of
                // the ring, with a thin separator in the rim colour over the next segment's start.
                arc(color, from, s.end)
                arc(CupFinColors.OnAccent, s.end - SEP_DEG / 2f, s.end + SEP_DEG / 2f)
                continue
            }
            val capAt = s.end - DG
            val cap = pt(capAt, R)
            // Piece 3: the first segment's rim is only the front half; a full one would cut the underlay.
            if (s === first) frontHalf(CupFinColors.OnAccent, capAt, CAP_RIM) else drawCircle(CupFinColors.OnAccent, CAP_RIM * k, cap)
            // A body whose start hides under the previous cap narrows away while it is tiny (see
            // BODY_MIN_DEG); after a straight piece nothing covers it, so it stays full width.
            val width = if (s === first || prevFlat) 1f else ((s.end - s.start - BODY_MIN_DEG) / (BODY_FULL_DEG - BODY_MIN_DEG)).coerceIn(0f, 1f)
            if (width > 0f) arc(color, from, capAt, width)
            drawCircle(color, CAP * k, cap)
        }

        // Piece 2: the last cap redrawn over everything, since a small first segment's cap reaches back
        // past the top. If the last segment is shorter than a cap, only the part its neighbour's cap
        // does not cover (a crescent), or it would hide its small neighbours.
        if (sweep.value > 0.985f && last !== first && !flat(last)) {
            val capAt = last.end - DG
            val arcLen = (last.end - last.start) * PI.toFloat() / 180f * R
            // The crescent is cut by the previous cap; after a straight piece there is none to cut by.
            if (arcLen < CAP + CAP_RIM && !flat(segs[segs.size - 2])) {
                val c1 = pt(capAt, R)
                val c0 = pt(last.start - DG, R)
                for ((r, color) in listOf(CAP_RIM to CupFinColors.OnAccent, CAP to colorOf(last))) {
                    // The rim only on the cap's front half, as everywhere else: a full one is drawn over
                    // this segment's own body and cuts its cap off into a loose circle.
                    val shape = if (r == CAP_RIM) Path().apply {
                        moveTo(c1.x, c1.y)
                        arcTo(Rect(c1, r * k), capAt, 180f, false)
                        close()
                    } else Path().apply { addOval(Rect(c1, r * k)) }
                    val crescent = Path().apply {
                        op(
                            shape,
                            Path().apply { addOval(Rect(c0, CAP_RIM * k)) },
                            PathOperation.Difference,
                        )
                    }
                    drawPath(crescent, color)
                }
            } else {
                frontHalf(CupFinColors.OnAccent, capAt, CAP_RIM)
                frontHalf(colorOf(last), capAt, CAP)
            }
        }

        for (s in segs) {
            val sweepDeg = s.target * 360f
            if (sweepDeg >= ICON_MIN_DEG) {
                val cap = pt(s.end - DG, R)
                drawCircle(CupFinColors.OnAccent, BADGE * k, cap)
                translate(cap.x - ICON / 2 * k, cap.y - ICON / 2 * k) {
                    with(icons[s.slot]) { draw(Size(ICON * k, ICON * k), colorFilter = ColorFilter.tint(CupFinColors.Accent)) }
                }
            }
            if (sweepDeg >= LABEL_MIN_DEG) {
                val label = measurer.measure("${(s.share * 100).roundToInt()}%", pctStyle)
                val at = pt((s.start + s.end) / 2f, LABEL_R)
                drawText(label, topLeft = Offset(at.x - label.size.width / 2f, at.y - label.size.height / 2f), alpha = 1f - 0.6f * fade(s))
            }
        }

        val sum = headline(center.value.toDouble(), centreTarget)
        if (chosen != null) {
            val name = measurer.measure(
                chosen.name, nameStyle, overflow = TextOverflow.Ellipsis, maxLines = 1,
                constraints = Constraints(maxWidth = (NAME_W * k).roundToInt()),
            )
            drawCentre(name, 86f, k)
        }
        drawCentre(measurer.measure(sum.number, totalStyle), 106f, k)
        drawCentre(measurer.measure(sum.unit, unitStyle), 136f, k)
    }
}

/** The segment under [at] (pixels in a ring [widthPx] wide): by angle, from the ring's hole out to its labels. */
private fun hitSegment(at: Offset, widthPx: Int, segs: List<Seg>): Seg? {
    val k = widthPx / BOX
    val dx = at.x / k - C
    val dy = at.y / k - C
    val r = sqrt(dx * dx + dy * dy)
    if (r < R - CAP_RIM || r > LABEL_R + 14f) return null
    var a = atan2(dy, dx) * 180f / PI.toFloat()
    if (a < -90f) a += 360f
    return segs.lastOrNull { a >= it.start && it.end > it.start } ?: segs.firstOrNull()
}

private fun Float.rad() = this * PI.toFloat() / 180f

private fun DrawScope.drawCentre(layout: androidx.compose.ui.text.TextLayoutResult, top: Float, k: Float) {
    drawText(layout, topLeft = Offset((size.width - layout.size.width) / 2f, top * k))
}

