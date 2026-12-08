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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.cuppie.cupfin.ui.components.ringColor
import com.cuppie.cupfin.data.Categories
import com.cuppie.cupfin.domain.groupDigits
import com.cuppie.cupfin.ui.theme.CupFinColors
import com.cuppie.cupfin.ui.theme.Glyphs
import com.cuppie.cupfin.ui.theme.PathIcon
import com.cuppie.cupfin.ui.theme.cupText
import kotlin.math.roundToInt

/**
 * The ring card (HANDOFF §8.3): a Расходы / Доходы switch, the ring of that direction and its
 * single-column legend. [ring] holds all sixteen places; [dir] picks the eight shown.
 */
@Composable
fun CategoryCard(ring: List<Long>, dir: Direction, onDir: (Direction) -> Unit, replayKey: String, onOpen: (Int) -> Unit) {
    val base = if (dir == Direction.Out) 0 else Categories.RING_PLACES
    val slots = ring.subList(base, base + Categories.RING_PLACES)
    val total = slots.sum()
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(32.dp))
            .background(CupFinColors.Card)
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
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            // A new direction draws the ring in again, like a new period.
            CategoryRing(slots, total, "$replayKey/$dir", base = base)
        }
        Column {
            // Largest first, in the ring's order.
            slots.indices.filter { slots[it] > 0 }.sortedWith(compareByDescending<Int> { slots[it] }.thenBy { it }).forEach { i ->
                val place = base + i
                LegendRow(Categories.ringCategory(place).name, slots[i], (slots[i] * 100.0 / total).roundToInt(), place) { onOpen(place) }
            }
        }
    }
}

@Composable
private fun LegendRow(name: String, amount: Long, percent: Int, place: Int, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = "$name: ${groupDigits(amount)} $currencySign, $percent%, открыть в истории" },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(Modifier.size(12.dp).clip(CircleShape).background(ringColor(place)))
        Text(name, style = cupText(14, 700), modifier = Modifier.weight(1f))
        Text(groupDigits(amount), style = cupText(14, 700, tabular = true), color = CupFinColors.TextSecondary, maxLines = 1)
        // HANDOFF §8.3: the share, right-aligned in a fixed column so the percents line up.
        Text("$percent%", style = cupText(14, 700, tabular = true), maxLines = 1, textAlign = TextAlign.End, modifier = Modifier.width(40.dp))
        PathIcon(Glyphs.ChevronRight, size = 14.dp, strokeWidth = 2.8f, tint = CupFinColors.Disabled)
    }
}
