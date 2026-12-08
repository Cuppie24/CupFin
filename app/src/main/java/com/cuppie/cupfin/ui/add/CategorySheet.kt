package com.cuppie.cupfin.ui.add

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import com.cuppie.cupfin.ui.components.tint
import com.cuppie.cupfin.ui.layer.BottomSheet
import com.cuppie.cupfin.ui.layer.SheetMotion
import com.cuppie.cupfin.ui.components.TextInput
import com.cuppie.cupfin.ui.theme.CupFinColors
import com.cuppie.cupfin.ui.theme.cupText

/**
 * "Все категории": search and a grid of every category of the current direction, on the shared
 * [BottomSheet] (swipe down, tap above it or back closes it; HANDOFF §5.2, §9). It reaches [top] and has
 * no scrim of its own, the form is already behind it; it stays composed while closed, so opening it
 * composes nothing.
 */
@Composable
fun CategorySheet(form: AddFormState, motion: SheetMotion, top: Dp, modifier: Modifier = Modifier) {
    BottomSheet(
        open = form.sheetOpen,
        onDismiss = form::closeSheet,
        modifier = modifier,
        sheetModifier = Modifier.padding(top = top).fillMaxHeight(),
        motion = motion,
        scrimAlpha = 0f,
        keepComposed = true,
    ) {
        Column(Modifier.weight(1f).padding(horizontal = 16.dp)) {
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
            Column(
                Modifier
                    .padding(top = 12.dp)
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(bottom = 8.dp),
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
        }
    }
}
