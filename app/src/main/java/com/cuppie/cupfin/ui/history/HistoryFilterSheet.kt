package com.cuppie.cupfin.ui.history

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.cuppie.cupfin.data.Categories
import com.cuppie.cupfin.data.Direction
import com.cuppie.cupfin.domain.DirFilter
import com.cuppie.cupfin.domain.effectiveCategories
import com.cuppie.cupfin.ui.layer.BottomSheet
import com.cuppie.cupfin.ui.components.SegmentedSwitch
import com.cuppie.cupfin.ui.components.tint
import com.cuppie.cupfin.ui.theme.CupFinColors
import com.cuppie.cupfin.ui.theme.Glyphs
import com.cuppie.cupfin.ui.theme.PathIcons
import com.cuppie.cupfin.ui.theme.Springs
import com.cuppie.cupfin.ui.theme.cupText
import kotlinx.coroutines.launch

/**
 * The filter sheet's draft (HANDOFF §10): it edits a copy of the applied direction and categories,
 * which reaches the list only on "Готово"; a swipe down or a tap outside throws it away.
 */
@Stable
class FilterDraft {
    var open by mutableStateOf(false)
        private set
    var dir by mutableStateOf(DirFilter.All)
    var cats by mutableStateOf<Set<String>>(emptySet())

    fun show(dir: DirFilter, cats: Set<String>) {
        this.dir = dir
        this.cats = cats
        open = true
    }

    fun close() { open = false }

    /** Of the picked categories, those of the current direction. */
    val effective: Set<String> get() = effectiveCategories(dir, cats)
}

private val ChipText = cupText(13, 700, lineHeight = 16)

/**
 * Фильтр as a bottom sheet: direction switch, then chips of the categories that occur in the history.
 * With "Все" the chips are grouped under Расходы / Доходы; with one direction "Все" leads the row.
 * The chip area keeps one height (that of the "Все" view, at most 488 dp) so the sheet never jumps.
 */
@Composable
fun HistoryFilterSheet(draft: FilterDraft, categoryIds: List<String>, onApply: () -> Unit) {
    val scope = rememberCoroutineScope()
    val slide = remember { Animatable(0f) }
    val fade = remember { Animatable(1f) }
    val fast = Springs.spatialFast<Float>()
    val effects = Springs.effects<Float>()
    val measurer = rememberTextMeasurer()
    val out = remember(categoryIds) { categoryIds.filter { Categories[it].direction == Direction.Out } }
    val inc = remember(categoryIds) { categoryIds.filter { Categories[it].direction == Direction.In } }

    BottomSheet(open = draft.open, onDismiss = draft::close) {
        Column(Modifier.padding(horizontal = 16.dp).navigationBarsPadding().padding(bottom = 24.dp)) {
            Text("Фильтр", style = cupText(20, 800, lineHeight = 28, letterSpacingPx = -0.3f), modifier = Modifier.padding(horizontal = 4.dp))
            SegmentedSwitch(
                DirFilter.entries.map { it.label },
                draft.dir.ordinal,
                { i ->
                    val from = draft.dir.ordinal
                    if (i != from) {
                        draft.dir = DirFilter.entries[i]
                        // The new chip set comes in from the side the switch moved to, and fades in.
                        scope.launch {
                            slide.snapTo(if (i > from) 40f else -40f)
                            fade.snapTo(0f)
                            launch { fade.animateTo(1f, effects) }
                            slide.animateTo(0f, fast)
                        }
                    }
                },
                Modifier.padding(top = 12.dp).fillMaxWidth(),
            )
            Column(
                Modifier
                    .padding(top = 12.dp)
                    .layout { m, c ->
                        // Height of the "Все" view, worked out from the chips' text widths.
                        val gap = 8.dp.toPx()
                        val rowH = 40.dp.toPx()
                        fun rows(ids: List<String>): Int {
                            var n = if (ids.isEmpty()) 0 else 1
                            var x = 0f
                            for (id in ids) {
                                val w = 44.dp.toPx() + measurer.measure(Categories[id].name, ChipText, maxLines = 1).size.width
                                if (x > 0f && x + gap + w > c.maxWidth) { n++; x = w } else x += (if (x > 0f) gap else 0f) + w
                            }
                            return n
                        }
                        fun group(ids: List<String>) = if (ids.isEmpty()) 0f else gap + 36.dp.toPx() + rows(ids) * (rowH + gap) - gap
                        val h = (rowH + group(out) + group(inc)).coerceAtMost(488.dp.toPx()).toInt()
                        val p = m.measure(Constraints.fixed(c.maxWidth, h))
                        layout(c.maxWidth, h) { p.place(0, 0) }
                    }
                    .verticalScroll(rememberScrollState())
                    .graphicsLayer {
                        translationX = slide.value * density
                        alpha = fade.value
                    },
            ) {
                val dir = draft.dir
                val allOn = draft.effective.isEmpty()
                // A new direction swaps the whole set; its chips start at their values without animating.
                key(dir) {
                    val allChip = @Composable {
                        FilterChip("Все", Glyphs.Lines, null, allOn) { draft.cats = draft.cats - draft.effective }
                    }
                    val catChip = @Composable { id: String ->
                        val c = Categories[id]
                        FilterChip(c.name, c.icon, c.tint, id in draft.cats) {
                            draft.cats = if (id in draft.cats) draft.cats - id else draft.cats + id
                        }
                    }
                    when (dir) {
                        DirFilter.All -> {
                            allChip()
                            if (out.isNotEmpty()) { GroupHeading("Расходы"); Chips { out.forEach { catChip(it) } } }
                            if (inc.isNotEmpty()) { GroupHeading("Доходы"); Chips { inc.forEach { catChip(it) } } }
                        }
                        DirFilter.Out -> { Spacer(Modifier.height(8.dp)); Chips { allChip(); out.forEach { catChip(it) } } }
                        DirFilter.In -> { Spacer(Modifier.height(8.dp)); Chips { allChip(); inc.forEach { catChip(it) } } }
                    }
                }
            }
            val n = draft.effective.size
            Box(
                Modifier
                    .padding(top = 8.dp)
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(CupFinColors.Accent)
                    .clickable(role = Role.Button, onClick = onApply),
                contentAlignment = Alignment.Center,
            ) { Text(if (n == 0) "Готово" else "Готово · выбрано $n", style = cupText(15, 700), color = Color.White) }
        }
    }
}

@Composable
private fun GroupHeading(text: String) {
    Box(Modifier.padding(top = 8.dp, bottom = 8.dp).height(28.dp).padding(horizontal = 4.dp), contentAlignment = Alignment.BottomStart) {
        Text(text.uppercase(), style = cupText(13, 800, letterSpacingPx = 0.4f), color = CupFinColors.TextSecondary)
    }
}

@Composable
private fun Chips(content: @Composable () -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { content() }
}

/**
 * 40 dp chip: grey with the category's coloured icon, black with white text and icon when picked.
 * Rounder when picked (radius on the fast spatial spring, colour on effects); both read while drawing.
 */
@Composable
private fun FilterChip(name: String, icon: String, iconColor: Color?, selected: Boolean, onClick: () -> Unit) {
    val shape by animateFloatAsState(if (selected) 1f else 0f, Springs.spatialFast(), label = "chipShape")
    val colour by animateFloatAsState(if (selected) 1f else 0f, Springs.effects(), label = "chipColour")
    val painter = rememberVectorPainter(PathIcons.vector(icon, 2.3f))
    Row(
        Modifier
            .height(40.dp)
            .toggleable(value = selected, onValueChange = { onClick() }, role = Role.Checkbox, interactionSource = null, indication = null)
            .drawBehind {
                val c = colour.coerceIn(0f, 1f)
                val r = (12f + 8f * shape).coerceAtLeast(8f).dp.toPx()
                drawRoundRect(lerp(CupFinColors.Tonal, CupFinColors.Accent, c), cornerRadius = CornerRadius(r))
            }
            .padding(start = 10.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(16.dp).drawBehind {
                val c = colour.coerceIn(0f, 1f)
                val tint = lerp(iconColor ?: CupFinColors.Accent, Color.White, c)
                with(painter) { draw(Size(size.width, size.height), colorFilter = ColorFilter.tint(tint)) }
            },
        )
        Spacer(Modifier.size(6.dp))
        BasicText(name, style = ChipText, maxLines = 1, color = { lerp(CupFinColors.Accent, Color.White, colour.coerceIn(0f, 1f)) })
    }
}
