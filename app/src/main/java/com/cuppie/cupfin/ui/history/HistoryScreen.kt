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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.withFrameNanos
import androidx.compose.animation.core.Animatable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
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
import com.cuppie.cupfin.data.Transfer
import com.cuppie.cupfin.data.DELETED_ACCOUNT
import com.cuppie.cupfin.ui.components.TransferContent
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
import com.cuppie.cupfin.ui.components.PillButton
import com.cuppie.cupfin.ui.components.TextInput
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
    val accounts by vm.store.accounts.collectAsStateWithLifecycle()
    val names = remember(accounts) { accounts.associate { it.id to it.name } }
    val many = accounts.size > 1
    val mainId = accounts.firstOrNull { it.main }?.id ?: 0L
    // A new filter starts over at 40 rows; returning to the tab keeps what was shown.
    var limit by rememberSaveable(r.filter) { mutableIntStateOf(PAGE) }
    val n = minOf(limit, r.list.size)
    val eff = effectiveCategories(dir, cats)
    val active = (if (dir != DirFilter.All) 1 else 0) + eff.size

    // A tap on Главная's recent operations: scroll to that row (unless it is already in view) and
    // highlight it for a moment. Waits for the unfiltered list, which arrives a moment after the tap.
    val glow = remember { Animatable(0f) }
    var glowId by remember { mutableStateOf<Long?>(null) }
    val scope = rememberCoroutineScope()
    val fadeIn = Springs.effects<Float>()
    val fadeOut = Springs.effectsSlow<Float>()
    LaunchedEffect(vm.historyFlash, r) {
        val id = vm.historyFlash ?: return@LaunchedEffect
        val at = r.list.indexOfFirst { it is Transaction && it.id == id }
        if (at < 0) return@LaunchedEffect
        if (at >= limit) limit = at + 1
        vm.flashPlayed() // ends this effect; the work runs in [scope]
        scope.launch {
            glowId = id
            glow.snapTo(0f)
            withFrameNanos { } // the row is laid out before it is looked for
            val days = r.list.subList(0, at + 1).map { it.date }.distinct().size
            val row = HEAD_ITEMS + at + days
            val info = list.layoutInfo
            val shown = info.visibleItemsInfo.firstOrNull { it.index == row }
            val inView = shown != null && shown.offset >= 0 && shown.offset + shown.size <= info.viewportEndOffset - info.afterContentPadding
            launch { if (!inView) list.animateScrollToItem((row - 1).coerceAtLeast(0)) }
            glow.animateTo(1f, fadeIn)
            delay(1_200)
            glow.animateTo(0f, fadeOut)
            glowId = null
        }
    }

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
            when (t) {
                is Transaction -> item(key = "t${t.id}", contentType = "row") {
                    HistoryRow(
                        t, first, last, if (many) names[t.accountId] ?: names[mainId] else null,
                        glow = if (glowId == t.id) ({ glow.value }) else null,
                    ) { vm.openDetails(t) }
                }
                is Transfer -> item(key = "x${t.id}", contentType = "row") {
                    TransferRow(t, names[t.from] ?: DELETED_ACCOUNT, names[t.to] ?: DELETED_ACCOUNT, first, last) { vm.openTransfer(t) }
                }
            }
        }

        if (r.list.size > n) {
            item(key = "more") {
                PillButton(
                    "Показать ещё · осталось ${groupDigits((r.list.size - n).toLong())}", { limit += PAGE },
                    Modifier.padding(top = 16.dp).fillMaxWidth(),
                    height = 52.dp, container = CupFinColors.Tonal, contentColor = CupFinColors.Accent,
                )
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
        TextInput(
            query, "Поиск", "Поиск по операциям", cupText(16, 600), Modifier.weight(1f).height(52.dp),
            container = CupFinColors.Tonal, inset = 22.dp,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            onKeyboardAction = { focus.clearFocus() },
        )
        FilterButton(activeFilters, onOpenFilter)
    }
}

/** Round filter button: black with a count badge while filters are active (HANDOFF §10, option 1). */
@Composable
private fun FilterButton(active: Int, onClick: () -> Unit) {
    val on = active > 0
    val bg by animateColorAsState(if (on) CupFinColors.Accent else CupFinColors.Tonal, Springs.effects(), label = "filterBg")
    val fg by animateColorAsState(if (on) CupFinColors.OnAccent else CupFinColors.Accent, Springs.effects(), label = "filterFg")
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
                .background(CupFinColors.Card)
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
        Text(name, style = cupText(12, 700), color = CupFinColors.OnAccent, maxLines = 1)
        PathIcon(Glyphs.Close, size = 12.dp, strokeWidth = 3.2f, tint = CupFinColors.OnAccent)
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
private fun HistoryRow(t: Transaction, first: Boolean, last: Boolean, account: String?, glow: (() -> Float)?, onClick: () -> Unit) {
    // The highlight is read while drawing, so its fade repaints this row only.
    val m = if (glow == null) rowModifier(first, last, onClick)
    else rowModifier(first, last, onClick, Modifier.drawBehind { drawRect(CupFinColors.TonalStrong.copy(alpha = glow())) })
    TransactionContent(t, modifier = m, account = account)
}

/** A transfer in the same day card: icon, "Перевод", From → To, amount without a sign (HANDOFF §16). */
@Composable
private fun TransferRow(t: Transfer, from: String, to: String, first: Boolean, last: Boolean, onClick: () -> Unit) {
    TransferContent(t, from, to, rowModifier(first, last, onClick))
}

/** Items before the first day header: the header spacer, search and filter chips. */
private const val HEAD_ITEMS = 3

private fun rowModifier(first: Boolean, last: Boolean, onClick: () -> Unit, highlight: Modifier = Modifier): Modifier {
    val top = if (first) 28.dp else 0.dp
    val bottom = if (last) 28.dp else 0.dp
    val shape = RoundedCornerShape(top, top, bottom, bottom)
    return Modifier
        .fillMaxWidth()
        .height(64.dp)
        .background(CupFinColors.Card, shape)
        .clip(shape)
        .then(highlight)
        .clickable(onClick = onClick)
        .padding(horizontal = 18.dp)
}
