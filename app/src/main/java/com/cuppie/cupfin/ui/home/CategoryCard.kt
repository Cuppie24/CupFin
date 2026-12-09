package com.cuppie.cupfin.ui.home

import com.cuppie.cupfin.data.Direction
import com.cuppie.cupfin.ui.components.SegmentedSwitch
import com.cuppie.cupfin.domain.currencySign
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.cuppie.cupfin.ui.components.tint
import com.cuppie.cupfin.domain.REST_KEY
import com.cuppie.cupfin.domain.categoryShares
import com.cuppie.cupfin.domain.ringParts
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.cuppie.cupfin.ui.components.CategoryTile
import androidx.compose.ui.graphics.Color
import com.cuppie.cupfin.data.Categories
import com.cuppie.cupfin.domain.groupDigits
import com.cuppie.cupfin.ui.theme.CupFinColors
import com.cuppie.cupfin.ui.theme.Glyphs
import com.cuppie.cupfin.ui.theme.PathIcon
import com.cuppie.cupfin.ui.theme.cupText
import kotlin.math.roundToInt

/**
 * The ring card (HANDOFF §8.3): a Расходы / Доходы switch, the ring of that direction and its
 * single-column legend. The ring has a segment per category, except that several small ones share
 * the grey "Остальное"; the legend lists every category, the grouped ones with a grey icon.
 */
@Composable
fun CategoryCard(
    spent: Map<String, Long>,
    income: Map<String, Long>,
    dir: Direction,
    onDir: (Direction) -> Unit,
    replayKey: String,
    selectionKey: Int,
    onOpen: (String) -> Unit,
) {
    val amounts = if (dir == Direction.Out) spent else income
    val catalog = Categories.all // the names, icons and colours below follow catalogue edits
    val shares = remember(amounts, catalog) { categoryShares(amounts, Categories::rank) }
    val parts = remember(shares) { ringParts(shares) }
    val total = shares.sumOf { it.second }
    // The tapped segment; a new period or direction, or leaving Главная ([selectionKey]), starts with none.
    var selected by remember(replayKey, dir, selectionKey) { mutableStateOf<String?>(null) }
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(32.dp))
            .background(CupFinColors.Card)
            // A tap anywhere on the card that nothing else takes (around the ring, the padding, between
            // rows) clears the selection; segments, the switch and the rows handle their own taps first.
            .pointerInput(Unit) { detectTapGestures { selected = null } }
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SegmentedSwitch(listOf("Расходы", "Доходы"), dir.ordinal, { onDir(Direction.entries[it]) }, Modifier.fillMaxWidth(), height = 44.dp)
        if (total <= 0) {
            Text(
                if (dir == Direction.Out) "За этот период расходов нет" else "За этот период доходов нет",
                style = cupText(15, 600),
                color = CupFinColors.TextSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
            )
            return@Column
        }
        val items = remember(parts, catalog) {
            parts.map { p ->
                if (p.key == REST_KEY) RingItem(REST_KEY, "Остальное", p.amount, REST_COLOR, REST_ICON)
                else Categories[p.key].let { RingItem(p.key, it.name, p.amount, it.tint, it.icon) }
            }
        }
        val grouped = parts.lastOrNull()?.takeIf { it.key == REST_KEY }?.ids.orEmpty().toSet()
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            // A new direction draws the ring in again, like a new period.
            CategoryRing(
                items, total, "$replayKey/$dir",
                description = if (dir == Direction.Out) "Доли категорий в расходах" else "Доли категорий в доходах",
                selected = selected,
                onSelect = { selected = it },
            )
        }
        Column {
            // Every category, largest first, in the ring's order.
            shares.forEach { (id, amount) ->
                val c = Categories[id]
                LegendRow(c.name, c.icon, amount, (amount * 100.0 / total).roundToInt(), if (id in grouped) REST_COLOR else c.tint) { onOpen(id) }
            }
        }
    }
}

/** The segment of several small categories: a neutral grey, apart from Без категории's darker one. */
internal val REST_COLOR = Color(0xFFB4B5C0)
internal const val REST_ICON = "M12 3l9 5-9 5-9-5zM3 13l9 5 9-5M3 17.5l9 5 9-5"

@Composable
private fun LegendRow(name: String, icon: String, amount: Long, percent: Int, color: Color, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = "$name: ${groupDigits(amount)} $currencySign, $percent%, открыть в истории" },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // The category's icon in its ring colour (grey when it is grouped into Остальное).
        CategoryTile(icon, 32.dp, 18.dp, color)
        Text(name, style = cupText(14, 700), modifier = Modifier.weight(1f))
        Text(groupDigits(amount), style = cupText(14, 700, tabular = true), color = CupFinColors.TextSecondary, maxLines = 1)
        // HANDOFF §8.3: the share, right-aligned in a fixed column so the percents line up.
        Text("$percent%", style = cupText(14, 700, tabular = true), maxLines = 1, textAlign = TextAlign.End, modifier = Modifier.width(40.dp))
        PathIcon(Glyphs.ChevronRight, size = 14.dp, strokeWidth = 2.8f, tint = CupFinColors.Disabled)
    }
}
