package com.cuppie.cupfin.ui.history

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cuppie.cupfin.data.Transaction
import com.cuppie.cupfin.domain.DirFilter
import com.cuppie.cupfin.domain.dayHeader
import com.cuppie.cupfin.domain.effectiveCategories
import com.cuppie.cupfin.data.Categories
import com.cuppie.cupfin.ui.theme.PathIcon
import androidx.compose.foundation.layout.FlowRow
import com.cuppie.cupfin.domain.groupDigits
import com.cuppie.cupfin.domain.netLabel
import com.cuppie.cupfin.ui.AppViewModel
import com.cuppie.cupfin.ui.components.TransactionContent
import com.cuppie.cupfin.ui.shell.pagePadding
import com.cuppie.cupfin.ui.theme.CupFinColors
import com.cuppie.cupfin.ui.theme.Glyphs
import com.cuppie.cupfin.ui.theme.PathIcons
import com.cuppie.cupfin.ui.theme.Springs
import com.cuppie.cupfin.ui.theme.cupText

private const val PAGE = 40

/**
 * История (HANDOFF §10): search + one filter button, chips of the active filters, then the
 * filtered history grouped by day with each day's net. A row opens its details sheet. Only the first 40 rows
 * are listed, then "Показать ещё" adds 40 more.
 */
@Composable
fun HistoryScreen(vm: AppViewModel, list: LazyListState, onOpenFilter: () -> Unit) {
    val result by vm.history.collectAsStateWithLifecycle()
    val dir by vm.historyDir.collectAsStateWithLifecycle()
    val cats by vm.historyCategories.collectAsStateWithLifecycle()
    val r = result ?: return
    // A new filter starts over at 40 rows; returning to the tab keeps what was shown.
    var limit by rememberSaveable(r.filter) { mutableIntStateOf(PAGE) }
    val n = minOf(limit, r.list.size)
    val eff = effectiveCategories(dir, cats)
    val active = (if (dir != DirFilter.All) 1 else 0) + eff.size

    LazyColumn(Modifier.fillMaxSize(), state = list, contentPadding = pagePadding()) {
        item(key = "header") { Spacer(Modifier.height(48.dp)) }
        item(key = "search") { SearchRow(vm.historyQuery, active, onOpenFilter) }
        item(key = "filters") { ActiveFilters(dir, eff, vm) }

        for (i in 0 until n) {
            val t = r.list[i]
            val first = i == 0 || r.list[i - 1].date != t.date
            val last = i == n - 1 || r.list[i + 1].date != t.date
            if (first) {
                item(key = "d${t.date}", contentType = "day") {
                    DayHeader(dayHeader(t.date, vm.today), netLabel(r.dayNet[t.date] ?: 0L))
                }
            }
            item(key = t.id, contentType = "row") { HistoryRow(t, first, last) { vm.openDetails(t) } }
        }

        if (r.list.size > n) {
            item(key = "more") {
                Box(
                    Modifier
                        .padding(top = 16.dp)
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .background(CupFinColors.Tonal)
                        .clickable(role = Role.Button) { limit += PAGE },
                    contentAlignment = Alignment.Center,
                ) { Text("Показать ещё · осталось ${groupDigits((r.list.size - n).toLong())}", style = cupText(15, 700)) }
            }
        }
        if (r.list.isEmpty()) {
            item(key = "empty") {
                Text(
                    "Ничего не найдено",
                    style = cupText(15, 600),
                    color = CupFinColors.TextSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 40.dp),
                )
            }
        }
    }
}

@Composable
private fun SearchRow(query: TextFieldState, activeFilters: Int, onOpenFilter: () -> Unit) {
    val focus = LocalFocusManager.current
    Row(Modifier.padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        BasicTextField(
            state = query,
            modifier = Modifier.weight(1f).height(52.dp).semantics { contentDescription = "Поиск по операциям" },
            textStyle = cupText(16, 600).copy(color = CupFinColors.Accent),
            lineLimits = TextFieldLineLimits.SingleLine,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            onKeyboardAction = { focus.clearFocus() },
            cursorBrush = SolidColor(CupFinColors.Accent),
            decorator = { field ->
                Box(
                    Modifier.fillMaxSize().clip(RoundedCornerShape(26.dp)).background(CupFinColors.Tonal).padding(horizontal = 22.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (query.text.isEmpty()) Text("Поиск", style = cupText(16, 600), color = CupFinColors.TextSecondary)
                    field()
                }
            },
        )
        FilterButton(activeFilters, onOpenFilter)
    }
}

/** Round filter button: black with a count badge while filters are active (HANDOFF §10, option 1). */
@Composable
private fun FilterButton(active: Int, onClick: () -> Unit) {
    val on = active > 0
    val bg by animateColorAsState(if (on) CupFinColors.Accent else CupFinColors.Tonal, Springs.effects(), label = "filterBg")
    val fg by animateColorAsState(if (on) Color.White else CupFinColors.Accent, Springs.effects(), label = "filterFg")
    val badge by animateFloatAsState(if (on) 1f else 0f, Springs.spatialFast(), label = "badge")
    // Keep showing the last count while the badge shrinks away.
    val shown = remember { intArrayOf(active) }
    if (on) shown[0] = active
    val painter = rememberVectorPainter(PathIcons.vector(Glyphs.Filter, 2.3f))

    Box(Modifier.size(52.dp)) {
        Box(
            Modifier
                .size(52.dp)
                .clip(RoundedCornerShape(26.dp))
                .clickable(role = Role.Button, onClick = onClick)
                .semantics { contentDescription = if (on) "Фильтры, активно: $active" else "Фильтры" }
                .drawBehind {
                    drawRect(bg)
                    val iconPx = 22.dp.toPx()
                    translate((size.width - iconPx) / 2f, (size.height - iconPx) / 2f) {
                        with(painter) { draw(Size(iconPx, iconPx), colorFilter = ColorFilter.tint(fg)) }
                    }
                },
        )
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .offset(x = 2.dp, y = (-2).dp)
                .graphicsLayer {
                    scaleX = badge
                    scaleY = badge
                    alpha = badge.coerceIn(0f, 1f)
                }
                .heightIn(min = 20.dp)
                .widthIn(min = 20.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color.White)
                .border(2.dp, CupFinColors.Accent, RoundedCornerShape(10.dp))
                .padding(horizontal = 5.dp),
            contentAlignment = Alignment.Center,
        ) { Text(shown[0].toString(), style = cupText(11, 800, lineHeight = 16, tabular = true)) }
    }
}

/**
 * Active filters as black chips under the search row (HANDOFF §10): the direction first, then each
 * category; a tap on a chip removes that filter at once, Сбросить removes all. Grows in on the spatial
 * spring and fades on effects; absent when nothing is filtered.
 */
@Composable
private fun ActiveFilters(dir: DirFilter, cats: Set<String>, vm: AppViewModel) {
    val on = dir != DirFilter.All || cats.isNotEmpty()
    // Keep showing the last chips while the row collapses.
    val last = remember { arrayOf(dir to cats) }
    if (on) last[0] = dir to cats
    val (d, c) = last[0]
    AnimatedVisibility(
        visible = on,
        enter = expandVertically(Springs.spatial()) + fadeIn(Springs.effects()),
        exit = shrinkVertically(Springs.spatial()) + fadeOut(Springs.effects()),
    ) {
        FlowRow(
            Modifier.padding(top = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            if (d != DirFilter.All) ActiveChip(d.label) { vm.setHistoryDir(DirFilter.All) }
            c.forEach { id -> ActiveChip(Categories[id].name) { vm.removeHistoryCategory(id) } }
            Box(
                Modifier
                    .height(32.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(role = Role.Button, onClick = vm::clearHistoryFilters)
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center,
            ) { Text("Сбросить", style = cupText(12, 800)) }
        }
    }
}

@Composable
private fun ActiveChip(name: String, onRemove: () -> Unit) {
    Row(
        Modifier
            .height(32.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(CupFinColors.Accent)
            .clickable(role = Role.Button, onClick = onRemove)
            .semantics { contentDescription = "Убрать фильтр: " + name.lowercase() }
            .padding(start = 12.dp, end = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(name, style = cupText(12, 700), color = Color.White, maxLines = 1)
        PathIcon(Glyphs.Close, size = 12.dp, strokeWidth = 3.2f, tint = Color.White)
    }
}

@Composable
private fun DayHeader(label: String, net: String) {
    Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 20.dp, bottom = 8.dp)) {
        Text(label, style = cupText(17, 800, letterSpacingPx = -0.3f), modifier = Modifier.weight(1f).alignByBaseline())
        Text(net, style = cupText(13, 700, tabular = true), color = CupFinColors.TextSecondary, modifier = Modifier.alignByBaseline())
    }
}

/** 64 dp white row; a day's rows form one card with 28 dp outer corners. */
@Composable
private fun HistoryRow(t: Transaction, first: Boolean, last: Boolean, onClick: () -> Unit) {
    val top = if (first) 28.dp else 0.dp
    val bottom = if (last) 28.dp else 0.dp
    TransactionContent(
        t,
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .background(CupFinColors.Card, RoundedCornerShape(top, top, bottom, bottom))
            .clip(RoundedCornerShape(top, top, bottom, bottom))
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp),
    )
}
