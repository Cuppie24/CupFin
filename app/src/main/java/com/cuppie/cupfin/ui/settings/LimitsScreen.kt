package com.cuppie.cupfin.ui.settings

import com.cuppie.cupfin.ui.components.CircleButton
import com.cuppie.cupfin.ui.components.RoundIconButton
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import com.cuppie.cupfin.domain.currencySign
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.cuppie.cupfin.ui.layer.PageTitle
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cuppie.cupfin.data.Categories
import com.cuppie.cupfin.domain.Ru
import com.cuppie.cupfin.domain.groupDigits
import com.cuppie.cupfin.ui.AppViewModel
import com.cuppie.cupfin.ui.LIMIT_STEP
import com.cuppie.cupfin.ui.components.CategoryTile
import com.cuppie.cupfin.ui.components.tint
import com.cuppie.cupfin.ui.shell.pagePadding
import com.cuppie.cupfin.ui.theme.CupFinColors
import com.cuppie.cupfin.ui.theme.Glyphs
import com.cuppie.cupfin.ui.theme.PathIcon
import com.cuppie.cupfin.ui.theme.Springs
import com.cuppie.cupfin.ui.theme.cupText
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Месячные лимиты (HANDOFF §12): "+" adds a limit for an expense category that has none; the total,
 * then one row per limit with this month's spending in exactly that category. A tap opens that row's
 * editor (one at a time): delete on the left, −/+ in steps of 50 000.
 */
@Composable
fun LimitsScreen(vm: AppViewModel, onBack: () -> Unit, onNew: () -> Unit) {
    val limits by vm.store.limits.collectAsStateWithLifecycle()
    val spent by vm.monthSpent.collectAsStateWithLifecycle()
    var expanded by rememberSaveable { mutableStateOf<String?>(null) }
    val monthName = Ru.monthNominative[vm.today.monthValue - 1].lowercase()

    LazyColumn(Modifier.fillMaxSize(), contentPadding = pagePadding()) {
        item {
            PageTitle("Месячные лимиты", "Назад к настройкам", onBack) {
                // Hidden once every expense category has a limit.
                if (Categories.expense.any { c -> limits.none { it.categoryId == c.id } }) {
                    RoundIconButton(Glyphs.Plus, "Новый лимит", onNew)
                }
            }
        }
        item {
            Column(
                Modifier
                    .padding(top = 16.dp)
                    .fillMaxWidth()
                    .background(CupFinColors.Accent, RoundedCornerShape(28.dp))
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text("Всего в месяц", style = cupText(14, 600), color = CupFinColors.OnAccent.copy(alpha = 0.7f))
                Text("${groupDigits(limits.sumOf { it.amount })} $currencySign", style = cupText(26, 800, letterSpacingPx = -0.5f, tabular = true), color = CupFinColors.OnAccent)
            }
        }
        if (limits.isEmpty()) {
            item {
                Text(
                    "Лимитов пока нет. Нажмите «+» вверху, чтобы добавить первый.",
                    style = cupText(15, 600),
                    color = CupFinColors.TextSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 28.dp),
                )
            }
        }
        if (limits.isNotEmpty()) item {
            Column(
                Modifier
                    .padding(top = 12.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(CupFinColors.Card)
                    .padding(vertical = 6.dp),
            ) {
                limits.forEach { l ->
                    val c = Categories[l.categoryId]
                    key(l.categoryId) {
                        LimitRow(
                            name = c.name,
                            icon = c.icon,
                            color = c.tint,
                            spent = spent?.get(l.categoryId) ?: 0L,
                            limit = l.amount,
                            open = expanded == l.categoryId,
                            onClick = { expanded = if (expanded == l.categoryId) null else l.categoryId },
                            onChange = { vm.changeLimit(l.categoryId, it) },
                            onDelete = { vm.confirmLimitDelete = l.categoryId },
                        )
                    }
                }
            }
        }
        item {
            Text(
                "Нажмите на категорию, чтобы изменить её лимит. Полоса показывает расходы за $monthName.",
                style = cupText(13, 600, lineHeight = 19),
                color = CupFinColors.TextSecondary,
                modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 14.dp),
            )
        }
    }
}

@Composable
private fun LimitRow(
    name: String,
    icon: String,
    color: Color,
    spent: Long,
    limit: Long,
    open: Boolean,
    onClick: () -> Unit,
    onChange: (Long) -> Unit,
    onDelete: () -> Unit,
) {
    val over = spent > limit
    val percent = if (limit > 0) (spent * 100 / limit) else 0L

    // The bar fills from 0 every time the page opens (the page is composed fresh), then follows edits.
    val fill = remember { Animatable(0f) }
    val spatial = Springs.spatial<Float>()
    val target = if (limit > 0) (spent.toFloat() / limit).coerceIn(0f, 1f) else 0f
    LaunchedEffect(target) { fill.animateTo(target, spatial) }

    val grow = remember { Animatable(if (open) 1f else 0f) }
    val fade = remember { Animatable(if (open) 1f else 0f) }
    val effects = Springs.effects<Float>()
    LaunchedEffect(open) {
        val t = if (open) 1f else 0f
        coroutineScope {
            launch { grow.animateTo(t, spatial) }
            fade.animateTo(t, effects)
        }
    }
    val editorVisible by remember { derivedStateOf { grow.value > 0.001f } }

    Column(Modifier.fillMaxWidth()) {
        Column(
            Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onClick)
                .semantics { stateDescription = if (open) "Открыто" else "Закрыто" }
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                CategoryTile(icon, 40.dp, 20.dp, color)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(name, style = cupText(16, 700), maxLines = 1)
                    if (over) {
                        Text("Превышен на ${groupDigits(spent - limit)}", style = cupText(13, 800, tabular = true), color = CupFinColors.Accent, maxLines = 1)
                    } else {
                        Text("${groupDigits(spent)} из ${groupDigits(limit)}", style = cupText(13, 600, tabular = true), color = CupFinColors.TextSecondary, maxLines = 1)
                    }
                }
                Text("$percent%", style = cupText(15, 800, tabular = true), color = if (over) CupFinColors.Accent else CupFinColors.TextSecondary)
            }
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .drawBehind {
                        val r = CornerRadius(size.height / 2f)
                        drawRoundRect(CupFinColors.Track, cornerRadius = r)
                        val w = size.width * fill.value.coerceIn(0f, 1.02f)
                        if (w > 0.5f) drawRoundRect(CupFinColors.Accent, size = Size(w.coerceAtLeast(size.height), size.height), cornerRadius = r)
                    },
            )
        }
        if (open || editorVisible) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .clipToBounds()
                    // Height grows in the layout phase only; no recomposition per frame.
                    .layout { measurable, constraints ->
                        val p = measurable.measure(constraints)
                        val h = (p.height * grow.value).roundToInt().coerceAtLeast(0)
                        layout(p.width, h) { p.place(0, 0) }
                    }
                    .graphicsLayer { alpha = fade.value.coerceIn(0f, 1f) },
            ) {
                LimitEditor(name, limit, onChange, onDelete)
            }
        }
    }
}

@Composable
private fun LimitEditor(name: String, limit: Long, onChange: (Long) -> Unit, onDelete: () -> Unit) {
    val canLower = limit > LIMIT_STEP
    Row(
        Modifier.fillMaxWidth().height(64.dp).padding(start = 18.dp, end = 18.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        CircleButton(Glyphs.Trash, "Удалить лимит: $name", onDelete, Modifier.offset(x = (-10).dp), tint = CupFinColors.Destructive)
        Spacer(Modifier.weight(1f))
        StepButton(
            glyph = Glyphs.Minus,
            label = "Уменьшить лимит",
            bg = CupFinColors.Tonal,
            tint = if (canLower) CupFinColors.Accent else CupFinColors.Disabled,
            enabled = canLower,
        ) { onChange(-LIMIT_STEP) }
        Text(
            groupDigits(limit),
            style = cupText(16, 800, tabular = true),
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier.width(84.dp),
        )
        StepButton(Glyphs.Plus, "Увеличить лимит", CupFinColors.Accent, CupFinColors.OnAccent, enabled = true) { onChange(LIMIT_STEP) }
    }
}

@Composable
private fun StepButton(glyph: String, label: String, bg: Color, tint: Color, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .size(52.dp, 48.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(bg)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) { PathIcon(glyph, size = 20.dp, strokeWidth = 2.6f, tint = tint) }
}
