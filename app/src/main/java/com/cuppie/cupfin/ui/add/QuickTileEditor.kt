package com.cuppie.cupfin.ui.add

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector2D
import androidx.compose.animation.core.VectorConverter
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.VectorPainter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.cuppie.cupfin.data.Categories
import com.cuppie.cupfin.data.Category
import com.cuppie.cupfin.data.QuickTiles
import com.cuppie.cupfin.ui.components.tint
import com.cuppie.cupfin.ui.components.PillButton
import com.cuppie.cupfin.ui.layer.BackGesture
import com.cuppie.cupfin.ui.layer.Scrim
import com.cuppie.cupfin.ui.layer.backShrink
import com.cuppie.cupfin.ui.theme.CupFinColors
import com.cuppie.cupfin.ui.theme.Glyphs
import com.cuppie.cupfin.ui.theme.PathIcon
import com.cuppie.cupfin.ui.theme.PathIcons
import com.cuppie.cupfin.ui.theme.Springs
import com.cuppie.cupfin.ui.theme.cupText
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

private const val LAST = "__last"
private const val MORE = "__more"
private const val LAST_ICON = "M12 21a9 9 0 1 0 0-18 9 9 0 0 0 0 18zM12 7v5l3 2"
private const val DOTS_ICON = "M6 12h.01M12 12h.01M18 12h.01"

/** Progress of the quick-tile editor and where the form's grid is, to start the tiles from it. */
@Stable
class TileEditMotion {
    val open = Animatable(0f)
    val fade = Animatable(0f)

    /** Predictive-back progress (0…1). */
    val back = Animatable(0f)
    val visible: Boolean get() = abs(open.value) > 0.004f || fade.value > 0.004f
    var root: LayoutCoordinates? = null
    var grid: LayoutCoordinates? = null
}

/** Tile positions, in pixels of the form. In edit mode the pinned group sits at the top, the rest below. */
private class Geo(
    val left: Float, val stepX: Float, val stepY: Float, val tileW: Float,
    val closedTop: Float, val openTop: Float, val openBottom: Float, val offBottom: Float,
) {
    fun pos(i: Int, y0: Float) = Offset(left + (i % 4) * stepX, y0 + (i / 4) * stepY)

    /** Where each tile goes. Closed = where it is in the form's grid (the rest out of view below). */
    fun layout(open: Boolean, q: QuickTiles, all: List<String>): Map<String, Offset> {
        val pins = q.pins.filter { it in all }
        val lastShown = q.lastOn && q.lastId != null && q.lastId !in pins
        val first = if (open) q.lastOn else lastShown
        val shown = if (open) pins else pins.take(QuickTiles.QUICK_SLOTS - if (first) 1 else 0)
        val slots = (if (first) listOf(LAST) else emptyList()) + shown
        val others = (if (open && !q.lastOn) listOf(LAST) else emptyList()) + all.filter { it !in shown }
        val top = if (open) openTop else closedTop
        val bottom = if (open) openBottom else offBottom
        val out = HashMap<String, Offset>()
        slots.forEachIndexed { i, k -> out[k] = pos(i, top) }
        others.forEachIndexed { j, k -> out[k] = pos(j, bottom) }
        if (!open && !lastShown) out[LAST] = pos(0, offBottom + stepY)
        out[MORE] = pos(QuickTiles.QUICK_SLOTS, top)
        return out
    }
}

/**
 * HANDOFF §9, quick-category edit mode, opened by a long press on a tile or "Ещё". The form darkens to
 * 70 %; the pinned tiles move up and the rest of the categories come in below. A tap pins a lower tile
 * into the first free place, × unpins, a drag reorders or (dropped below) unpins. "Последняя" stands for
 * the last-used category and is never dragged. Every change is saved at once; Готово or a tap outside
 * closes, and the tiles glide back into the form's grid.
 */
@Composable
fun QuickTileEditor(form: AddFormState, motion: TileEditMotion, top: Dp, modifier: Modifier = Modifier) {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val spatial = Springs.spatial<Float>()
    val effects = Springs.effects<Float>()
    val glide = Springs.spatial<Offset>()
    val fast = Springs.spatialFast<Offset>()
    val positions = remember { HashMap<String, Animatable<Offset, AnimationVector2D>>() }
    var geo by remember { mutableStateOf<Geo?>(null) }
    var dragKey by remember { mutableStateOf<String?>(null) }
    var preview by remember { mutableStateOf<List<String>?>(null) }
    val all = form.categories.map { it.id }

    fun anim(k: String) = positions.getOrPut(k) { Animatable(Offset(0f, 1e6f), Offset.VectorConverter) }

    /** Moves every tile (but the one under the finger) to its place for [q] in edit mode. */
    fun reflow(q: QuickTiles) {
        val g = geo ?: return
        g.layout(true, q, all).forEach { (k, p) -> if (k != dragKey) scope.launch { anim(k).animateTo(p, fast) } }
    }

    fun save(q: QuickTiles) {
        form.setQuick(q)
        reflow(q)
    }

    LaunchedEffect(form.editTiles) {
        if (form.editTiles) {
            motion.back.snapTo(0f)
            val root = motion.root ?: return@LaunchedEffect
            val grid = motion.grid ?: return@LaunchedEffect
            if (!root.isAttached || !grid.isAttached) return@LaunchedEffect
            val p = root.localPositionOf(grid, Offset.Zero)
            val g = with(density) {
                val gap = 8.dp.toPx()
                val w = (grid.size.width - 3 * gap) / 4f
                val openBottom = top.toPx() + 260.dp.toPx()
                Geo(p.x, w + gap, 88.dp.toPx(), w, p.y, top.toPx() + 48.dp.toPx(), openBottom, root.size.height + 40.dp.toPx())
            }
            geo = g
            val q = form.quick
            g.layout(false, q, all).forEach { (k, o) -> anim(k).snapTo(o) }
            coroutineScope {
                g.layout(true, q, all).forEach { (k, o) -> launch { anim(k).animateTo(o, glide) } }
                launch { motion.open.animateTo(1f, spatial) }
                motion.fade.animateTo(1f, effects)
            }
        } else {
            dragKey = null
            preview = null
            val g = geo ?: return@LaunchedEffect
            coroutineScope {
                g.layout(false, form.quick, all).forEach { (k, o) -> launch { anim(k).animateTo(o, glide) } }
                launch { motion.open.animateTo(0f, spatial) }
                launch { motion.back.animateTo(0f, spatial) }
                motion.fade.animateTo(0f, effects)
            }
        }
    }

    BackGesture(form.editTiles, motion.back, form::closeTileEditor)
    val shown by remember { derivedStateOf { form.editTiles || motion.visible } }
    val g = geo
    if (!shown || g == null) return

    val q = form.quick
    val fade = { motion.fade.value.coerceIn(0f, 1f) }
    val tileW = with(density) { g.tileW.toDp() }
    val lastShown = q.lastOn && q.lastId != null && q.lastId !in q.pins
    val measurer = rememberTextMeasurer()

    Box(modifier.fillMaxSize()) {
        Scrim({ 0.7f * fade() }, if (form.editTiles) form::closeTileEditor else null)
        // The tiles, Готово and the dashed outlines of free places in the pinned group (and of the one
        // being dragged); the back gesture shrinks them over the scrim.
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { backShrink(motion.back.value) }
                .drawBehind {
                    val f = fade()
                    if (f <= 0f) return@drawBehind
                    val firstSlots = if (q.lastOn) 1 else 0
                    val cur = preview ?: q.pins
                    val used = firstSlots + cur.size
                    val hole = dragKey?.let { k -> cur.indexOf(k).takeIf { it >= 0 }?.plus(firstSlots) } ?: -1
                    val w = 2.dp.toPx()
                    for (i in 0 until QuickTiles.QUICK_SLOTS) {
                        if (i < used && i != hole) continue
                        val o = g.pos(i, g.openTop)
                        drawRoundRect(
                            Color.White,
                            topLeft = o + Offset(w / 2, w / 2),
                            size = Size(g.tileW - w, 80.dp.toPx() - w),
                            cornerRadius = CornerRadius(20.dp.toPx() - w / 2),
                            style = Stroke(w, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()))),
                            alpha = 0.5f * f,
                        )
                    }
                },
        ) {
        MoreGhost(form.moreCount, tileW, fade, { anim(MORE).value })

        (listOf(LAST) + all).forEach { k ->
            key(k) {
                val special = k == LAST
                val cat: Category? = if (special) null else Categories[k]
                val inTop = if (special) q.lastOn else k in q.pins
                val alt = if (special && lastShown) Categories[q.lastId!!] else null
                val realK = if (special) q.lastId else k
                val selected = (if (special) lastShown else inTop) && realK == form.category
                val name = cat?.name ?: "Последняя"
                EditTile(
                    name = name,
                    icon = cat?.icon ?: LAST_ICON,
                    iconColor = cat?.tint ?: CupFinColors.Accent,
                    alt = alt,
                    selected = selected,
                    inTop = inTop,
                    dragging = dragKey == k,
                    fade = fade,
                    width = tileW,
                    measurer = measurer,
                    pos = { anim(k).value },
                    label = if (special) "Последняя выбранная категория" + if (inTop) "" else ": вернуть" else name + if (inTop) ": закреплена" else ": закрепить",
                    onUnpin = {
                        val cq = form.quick
                        save(if (special) cq.copy(lastOn = false) else cq.copy(pins = cq.pins - k))
                    },
                    onTap = {
                        val cq = form.quick
                        if (!form.editTiles) return@EditTile
                        if (special) {
                            if (!cq.lastOn && cq.pins.size < QuickTiles.QUICK_SLOTS) save(cq.copy(lastOn = true))
                        } else if (k !in cq.pins && cq.pins.size < cq.pinSlots) {
                            save(cq.copy(pins = cq.pins + k))
                        }
                    },
                    gesture = if (special || !form.editTiles) Modifier else Modifier.pointerInput(k, g) {
                        awaitEachGesture {
                            val down = awaitFirstDown()
                            val start = anim(k).value
                            val slop = awaitTouchSlopOrCancellation(down.id) { c, _ -> c.consume() } ?: return@awaitEachGesture
                            dragKey = k
                            var at = start + (slop.position - down.position)
                            scope.launch { anim(k).snapTo(at) }
                            val cq = form.quick
                            val base = cq.pins - k
                            val firstSlots = if (cq.lastOn) 1 else 0
                            fun follow() {
                                var next = base
                                if (at.y + 40.dp.toPx() < g.openTop + 194.dp.toPx() && (k in cq.pins || cq.pins.size < cq.pinSlots)) {
                                    val col = ((at.x - g.left) / g.stepX).roundToInt().coerceIn(0, 3)
                                    val row = ((at.y - g.openTop) / g.stepY).roundToInt().coerceIn(0, 1)
                                    val i = (row * 4 + col - firstSlots).coerceIn(0, base.size)
                                    next = base.take(i) + k + base.drop(i)
                                }
                                if (next != (preview ?: cq.pins)) {
                                    preview = next
                                    reflow(cq.copy(pins = next))
                                }
                            }
                            follow()
                            drag(slop.id) { c ->
                                at += c.positionChange()
                                c.consume()
                                scope.launch { anim(k).snapTo(at) }
                                follow()
                            }
                            val next = preview ?: cq.pins
                            dragKey = null
                            preview = null
                            save(cq.copy(pins = next))
                        }
                    },
                )
            }
        }

        PillButton(
            "Готово", form::closeTileEditor,
            Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(start = 16.dp, end = 16.dp, bottom = 24.dp)
                .fillMaxWidth()
                .graphicsLayer { alpha = fade() },
            height = 56.dp, container = Color.White, contentColor = CupFinColors.Accent,
            style = cupText(16, 800), enabled = form.editTiles,
        )
        }
    }
}

@Composable
private fun MoreGhost(count: Int, width: Dp, fade: () -> Float, pos: () -> Offset) {
    val painter = rememberVectorPainter(PathIcons.vector(DOTS_ICON, 3f))
    val measurer = rememberTextMeasurer()
    val style = cupText(12, 700, lineHeight = 16).copy(textAlign = TextAlign.Center)
    Box(
        Modifier
            .offset { pos().round() }
            .size(width, 80.dp)
            .graphicsLayer { alpha = 1f - 0.55f * fade() }
            .drawWithCache {
                val label = measure(measurer, "Ещё $count", style, size.width)
                onDrawBehind {
                    val w = 2.dp.toPx()
                    drawRoundRect(
                        CupFinColors.Disabled,
                        topLeft = Offset(w / 2, w / 2),
                        size = Size(size.width - w, size.height - w),
                        cornerRadius = CornerRadius(20.dp.toPx() - w / 2),
                        style = Stroke(w, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()))),
                    )
                    val fg = lerp(CupFinColors.Accent, Color.White, fade())
                    tileContent(painter, label, fg, fg, 1f)
                }
            },
    )
}

@Composable
private fun EditTile(
    name: String,
    icon: String,
    iconColor: Color,
    alt: Category?,
    selected: Boolean,
    inTop: Boolean,
    dragging: Boolean,
    fade: () -> Float,
    width: Dp,
    measurer: TextMeasurer,
    pos: () -> Offset,
    label: String,
    onUnpin: () -> Unit,
    onTap: () -> Unit,
    gesture: Modifier,
) {
    val painter = rememberVectorPainter(PathIcons.vector(icon, 2.1f))
    val altPainter = rememberVectorPainter(PathIcons.vector(alt?.icon ?: icon, 2.1f))
    val style = cupText(12, 700, lineHeight = 16).copy(textAlign = TextAlign.Center)
    Box(
        Modifier
            .zIndex(if (dragging) 3f else 1f)
            .offset { pos().round() }
            .size(width, 80.dp)
            .graphicsLayer {
                val s = if (dragging) 1.08f else 1f
                scaleX = s
                scaleY = s
                shadowElevation = if (dragging) 14.dp.toPx() else 0f
                shape = RoundedCornerShape(20.dp)
            },
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .pointerInput(onTap) { detectTapGestures { onTap() } }
                // After the tap detector, so a drag (which consumes the moves) cancels the tap.
                .then(gesture)
                .semantics {
                    contentDescription = label
                    onClick { onTap(); true }
                }
                .drawWithCache {
                    val main = measure(measurer, name, style, size.width)
                    val altLabel = alt?.let { measure(measurer, it.name, style, size.width) }
                    onDrawBehind {
                        val f = fade()
                        val back = 1f - f
                        // Leaving edit mode, each tile turns back into how the grid shows it (the chosen one black).
                        val bg = lerp(CupFinColors.Tonal, if (selected) CupFinColors.Accent else CupFinColors.Tonal, back)
                        val fg = lerp(CupFinColors.Accent, if (selected) Color.White else CupFinColors.Accent, back)
                        val r = 20f + (if (selected) 14f else 0f) * back
                        drawRoundRect(bg, cornerRadius = CornerRadius(r.dp.toPx()))
                        if (alt != null && altLabel != null) {
                            // "Последняя" turns into the last-used category itself.
                            tileContent(painter, main, CupFinColors.Accent, fg, f)
                            tileContent(altPainter, altLabel, lerp(alt.tint, if (selected) Color.White else alt.tint, back), fg, back)
                        } else {
                            tileContent(painter, main, lerp(iconColor, if (selected) Color.White else iconColor, back), fg, 1f)
                        }
                    }
                },
        )
        if (inTop) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 8.dp, y = (-8).dp)
                    .size(30.dp)
                    .graphicsLayer {
                        val f = fade()
                        alpha = f
                        val s = 0.6f + 0.4f * f
                        scaleX = s
                        scaleY = s
                    }
                    .clip(RoundedCornerShape(15.dp))
                    .background(CupFinColors.Accent)
                    .border(2.dp, Color.White, RoundedCornerShape(15.dp))
                    .clickable(role = Role.Button, onClick = onUnpin)
                    .semantics { contentDescription = "Убрать: $name" },
                contentAlignment = Alignment.Center,
            ) { PathIcon(Glyphs.Close, size = 12.dp, strokeWidth = 3.4f, tint = Color.White) }
        }
    }
}

private fun measure(measurer: TextMeasurer, text: String, style: androidx.compose.ui.text.TextStyle, width: Float): TextLayoutResult =
    measurer.measure(
        text, style, overflow = TextOverflow.Ellipsis, maxLines = 1,
        constraints = Constraints(maxWidth = (width - 8f).toInt().coerceAtLeast(0)),
    )

/** A 26 dp icon above a 12 sp label, centred in the tile. */
private fun DrawScope.tileContent(painter: VectorPainter, label: TextLayoutResult, iconTint: Color, textColor: Color, alpha: Float) {
    if (alpha <= 0f) return
    val iconPx = 26.dp.toPx()
    val gap = 6.dp.toPx()
    val top = (size.height - iconPx - gap - label.size.height) / 2f
    translate((size.width - iconPx) / 2f, top) {
        with(painter) { draw(Size(iconPx, iconPx), alpha = alpha, colorFilter = ColorFilter.tint(iconTint)) }
    }
    drawText(label, color = textColor, alpha = alpha, topLeft = Offset((size.width - label.size.width) / 2f, top + iconPx + gap))
}

private fun Offset.round() = IntOffset(x.roundToInt(), y.roundToInt())
