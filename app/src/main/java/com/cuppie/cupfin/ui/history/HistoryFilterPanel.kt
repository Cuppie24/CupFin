package com.cuppie.cupfin.ui.history

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.cuppie.cupfin.data.Categories
import com.cuppie.cupfin.domain.DirFilter
import com.cuppie.cupfin.ui.common.SegmentedSwitch
import com.cuppie.cupfin.ui.theme.CupFinColors
import com.cuppie.cupfin.ui.theme.PathIcons
import com.cuppie.cupfin.ui.theme.Springs
import com.cuppie.cupfin.ui.theme.cupText

private const val ALL_ICON = "M4 6h16M4 12h16M4 18h16"

/**
 * История's filter overlay (HANDOFF §10): direction switch, a grid of the categories that occur in
 * the history (several can be picked, "Все" clears them), and Готово.
 */
@Composable
fun HistoryFilterPanel(
    dir: DirFilter,
    onDir: (DirFilter) -> Unit,
    categoryIds: List<String>,
    selected: Set<String>,
    onToggle: (String?) -> Unit,
    onDone: () -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(16.dp)) {
        SegmentedSwitch(DirFilter.entries.map { it.label }, dir.ordinal, { onDir(DirFilter.entries[it]) })
        // Scrolls only if the categories outgrow the screen; usually it fits.
        Column(
            Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(top = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val tiles: List<String?> = listOf(null) + categoryIds
            tiles.chunked(4).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { id ->
                        val name = if (id == null) "Все" else Categories[id].name
                        val icon = if (id == null) ALL_ICON else Categories[id].icon
                        val on = if (id == null) selected.isEmpty() else id in selected
                        FilterTile(name, icon, on, { onToggle(id) }, Modifier.weight(1f))
                    }
                    repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
        Box(
            Modifier
                .padding(top = 8.dp)
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(CupFinColors.Accent)
                .clickable(role = Role.Button, onClick = onDone),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                if (selected.isEmpty()) "Готово" else "Готово · выбрано ${selected.size}",
                style = cupText(15, 700),
                color = Color.White,
            )
        }
    }
}

/**
 * 80 dp category tile: selected is black and rounder. Shape follows the fast spatial spring and
 * colour the effects spring (HANDOFF §10); both are read only while drawing, and the label is
 * measured once per size, so a selection change redraws the tile without recomposing it.
 */
@Composable
private fun FilterTile(name: String, icon: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val shape by animateFloatAsState(if (selected) 1f else 0f, Springs.spatialFast(), label = "tileShape")
    val colour by animateFloatAsState(if (selected) 1f else 0f, Springs.effects(), label = "tileColour")
    val painter = rememberVectorPainter(PathIcons.vector(icon, 2.1f))
    val measurer = rememberTextMeasurer()
    val style = cupText(12, 700, lineHeight = 16).copy(textAlign = TextAlign.Center)

    Box(
        modifier
            .height(80.dp)
            .toggleable(value = selected, onValueChange = { onClick() }, role = Role.Checkbox, interactionSource = null, indication = null)
            .semantics { contentDescription = name }
            .drawWithCache {
                val label = measurer.measure(
                    name, style, overflow = TextOverflow.Ellipsis, maxLines = 2,
                    constraints = Constraints(maxWidth = (size.width - 4.dp.toPx()).toInt().coerceAtLeast(0)),
                )
                val iconPx = 26.dp.toPx()
                val gap = 6.dp.toPx()
                val top = (size.height - iconPx - gap - label.size.height) / 2f
                onDrawBehind {
                    val c = colour.coerceIn(0f, 1f)
                    val r = (20f + 12f * shape).coerceIn(10f, 40f).dp.toPx()
                    drawRoundRect(lerp(CupFinColors.Tonal, CupFinColors.Accent, c), cornerRadius = CornerRadius(r))
                    val fg = lerp(CupFinColors.Accent, Color.White, c)
                    translate((size.width - iconPx) / 2f, top) {
                        with(painter) { draw(Size(iconPx, iconPx), colorFilter = ColorFilter.tint(fg)) }
                    }
                    drawText(label, color = fg, topLeft = Offset((size.width - label.size.width) / 2f, top + iconPx + gap))
                }
            },
    )
}
