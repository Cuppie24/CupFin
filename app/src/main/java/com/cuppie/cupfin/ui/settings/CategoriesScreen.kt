package com.cuppie.cupfin.ui.settings

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.cuppie.cupfin.ui.layer.PageTitle
import com.cuppie.cupfin.ui.components.RoundIconButton
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.cuppie.cupfin.data.Categories
import com.cuppie.cupfin.data.Category
import com.cuppie.cupfin.data.Direction
import com.cuppie.cupfin.ui.components.tint
import com.cuppie.cupfin.ui.shell.pagePadding
import com.cuppie.cupfin.ui.theme.CupFinColors
import com.cuppie.cupfin.ui.theme.Glyphs
import com.cuppie.cupfin.ui.theme.PathIcon
import com.cuppie.cupfin.ui.theme.cupText

/**
 * Категории (HANDOFF §12a): a small "+" in the title row, then Расходы and Доходы as 4-column grids of
 * 80 dp tiles (the category's icon in its colour over its name). A tap opens the editor sheet.
 */
@Composable
fun CategoriesScreen(editor: CategoryEditor, onBack: () -> Unit) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = pagePadding()) {
        item {
            PageTitle("Категории", "Назад к настройкам", onBack) {
                RoundIconButton(Glyphs.Plus, "Новая категория", { editor.create(Direction.Out) })
            }
        }
        for ((title, list) in listOf("Расходы" to Categories.expense, "Доходы" to Categories.income)) {
            item(key = title) { Section(title) }
            items(list.chunked(4), key = { row -> row.first().id }) { row ->
                Row(Modifier.padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { c -> CategoryCell(c, Modifier.weight(1f)) { editor.edit(c) } }
                    repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun CategoryCell(c: Category, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier
            .height(80.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(CupFinColors.Card)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = "Изменить: ${c.name}" }
            .padding(horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
    ) {
        PathIcon(c.icon, size = 26.dp, strokeWidth = 2.1f, tint = c.tint)
        Text(c.name, style = cupText(12, 700, lineHeight = 16), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

