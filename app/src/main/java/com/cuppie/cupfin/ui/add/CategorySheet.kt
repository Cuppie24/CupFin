package com.cuppie.cupfin.ui.add

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.cuppie.cupfin.ui.components.CategoryToggleTile
import com.cuppie.cupfin.ui.components.ShortcutLink
import com.cuppie.cupfin.ui.components.tint
import com.cuppie.cupfin.ui.layer.BottomSheet
import com.cuppie.cupfin.ui.layer.SheetMotion
import com.cuppie.cupfin.ui.components.TextInput
import com.cuppie.cupfin.ui.theme.CupFinColors
import com.cuppie.cupfin.ui.theme.cupText

/**
 * "Все категории": search and a grid of every category of the current direction, on the shared
 * [BottomSheet] (swipe down, tap the dimmed form above it or back closes it; HANDOFF §5.2, §9). As tall as
 * its content, never above [top]; the grid scrolls past 520 dp and keeps the full list's height while
 * searching, so the sheet does not jump as tiles are filtered out. It stays composed while closed, so
 * opening it composes nothing.
 */
@Composable
fun CategorySheet(form: AddFormState, motion: SheetMotion, top: Dp, onManage: () -> Unit, modifier: Modifier = Modifier) {
    BottomSheet(
        open = form.sheetOpen,
        onDismiss = form::closeSheet,
        modifier = modifier,
        sheetModifier = Modifier.padding(top = top).heightIn(max = 756.dp),
        motion = motion,
        scrimAlpha = 0.3f,
        keepComposed = true,
    ) {
        Column(Modifier.weight(1f, fill = false).padding(horizontal = 16.dp).navigationBarsPadding().imePadding()) {
            Text(
                "Все категории",
                style = cupText(20, 800, lineHeight = 28, letterSpacingPx = -0.3f),
                modifier = Modifier.padding(bottom = 12.dp),
            )
            TextInput(
                form.sheetQuery, "Поиск", "Поиск категории", cupText(16, 600), Modifier.fillMaxWidth().height(52.dp),
                container = CupFinColors.Page, inset = 20.dp,
            )
            val q = form.sheetQuery.text.toString().trim().lowercase()
            val shown = form.categories.filter { q.isEmpty() || it.name.lowercase().contains(q) }
            // The full list's height (80 dp tiles, 8 dp gaps), capped at 520 dp; shrinks only if the
            // keyboard leaves less room.
            val rows = (form.categories.size + 3) / 4
            val gridHeight = (rows * 80 + (rows - 1).coerceAtLeast(0) * 8).coerceAtMost(520).dp
            Column(
                Modifier
                    .padding(top = 12.dp)
                    .weight(1f, fill = false)
                    .heightIn(min = gridHeight, max = gridHeight)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (shown.isEmpty()) {
                    Text("Ничего не найдено", style = cupText(15, 600), color = CupFinColors.TextSecondary, modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp))
                }
                shown.chunked(4).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { c ->
                            CategoryToggleTile(
                                c.name, c.icon, c.id == form.category, { form.pickFromSheet(c.id) },
                                Modifier.weight(1f), radiusOn = 34f, role = Role.RadioButton, iconColor = c.tint,
                            )
                        }
                        repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
            // HANDOFF §12: straight to Настройки → Категории; Back comes back here with the draft.
            ShortcutLink("Изменить категории", onManage, Modifier.padding(top = 6.dp))
        }
    }
}
