package com.cuppie.cupfin.ui.history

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.cuppie.cupfin.data.Categories
import com.cuppie.cupfin.domain.DirFilter
import com.cuppie.cupfin.ui.common.CategoryToggleTile
import com.cuppie.cupfin.ui.common.SegmentedSwitch
import com.cuppie.cupfin.ui.theme.CupFinColors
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
        SegmentedSwitch(DirFilter.entries.map { it.label }, dir.ordinal, { onDir(DirFilter.entries[it]) }, Modifier.fillMaxWidth())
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
                        CategoryToggleTile(name, icon, on, { onToggle(id) }, Modifier.weight(1f))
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
