package com.cuppie.cupfin.ui.home

import com.cuppie.cupfin.domain.isWeekend
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.cuppie.cupfin.domain.Period
import com.cuppie.cupfin.domain.Ru
import com.cuppie.cupfin.domain.groupDigits
import com.cuppie.cupfin.domain.signedNet
import com.cuppie.cupfin.domain.periodLabel
import com.cuppie.cupfin.domain.periodShortcuts
import com.cuppie.cupfin.ui.components.PillButton
import com.cuppie.cupfin.ui.components.DayCell
import com.cuppie.cupfin.ui.components.MonthGrid
import com.cuppie.cupfin.ui.theme.CupFinColors
import com.cuppie.cupfin.ui.theme.Glyphs
import com.cuppie.cupfin.ui.theme.PathIcon
import com.cuppie.cupfin.ui.components.MonthPager
import com.cuppie.cupfin.ui.theme.Springs
import com.cuppie.cupfin.ui.theme.cupText
import java.time.LocalDate
import java.time.YearMonth

private const val MAX_MONTHS_BACK = 143

/**
 * The period picker, "option 2" (HANDOFF §8.1): a list of shortcuts with their totals, and below a
 * divider "Свой период…", which turns the same panel into a month calendar for a custom range.
 */
@Composable
fun PeriodPanel(
    open: Boolean,
    current: Period,
    today: LocalDate,
    totals: List<Long>,
    onPick: (Period) -> Unit,
) {
    var custom by remember { mutableStateOf(false) }
    // A fresh open always starts on the list.
    LaunchedEffect(open) { if (open) custom = false }

    if (!custom) {
        ShortcutList(current, today, totals, onPick, onCustom = { custom = true })
    } else {
        RangeCalendar(current, today, onPick, onBack = { custom = false })
    }
}

@Composable
private fun ShortcutList(current: Period, today: LocalDate, totals: List<Long>, onPick: (Period) -> Unit, onCustom: () -> Unit) {
    val shortcuts = periodShortcuts(today)
    val isCustom = shortcuts.none { it.second == current }
    Column(Modifier.fillMaxWidth().padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        shortcuts.forEachIndexed { i, (name, p) ->
            val selected = p == current
            PanelRow(name, selected = selected, onClick = { onPick(p) }) { fg2 ->
                // HANDOFF §8.1: the period's net, income minus expenses; lighter tones on the black row.
                val net = totals.getOrElse(i) { 0 }
                val color = when {
                    net > 0 -> if (selected) CupFinColors.OnAccentGreen else CupFinColors.Income
                    net < 0 -> if (selected) CupFinColors.OnAccentRed else CupFinColors.Destructive
                    else -> fg2
                }
                Text(signedNet(net), style = cupText(14, 700, tabular = true), color = color, maxLines = 1)
            }
        }
        Box(Modifier.padding(horizontal = 16.dp, vertical = 6.dp).fillMaxWidth().height(1.dp).background(CupFinColors.Tonal))
        PanelRow(
            if (isCustom) "Свой период: ${periodLabel(current, today)}" else "Свой период…",
            selected = isCustom,
            onClick = onCustom,
        ) { fg2 -> PathIcon(Glyphs.ChevronRight, size = 18.dp, strokeWidth = 2.6f, tint = if (isCustom) CupFinColors.OnAccent else CupFinColors.Accent) }
    }
}

/** A 54 dp list row; the selected one is black with white text, colours change on the effects spring. */
@Composable
private fun PanelRow(text: String, selected: Boolean, onClick: () -> Unit, trailing: @Composable (Color) -> Unit) {
    val spec = Springs.effects<Color>()
    val bg by animateColorAsState(if (selected) CupFinColors.Accent else CupFinColors.Card, spec, label = "rowBg")
    val fg by animateColorAsState(if (selected) CupFinColors.OnAccent else CupFinColors.Accent, spec, label = "rowFg")
    val fg2 by animateColorAsState(if (selected) CupFinColors.Tonal else CupFinColors.TextSecondary, spec, label = "rowFg2")
    Row(
        Modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(bg)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(text, style = cupText(16, 700), color = fg, maxLines = 1, modifier = Modifier.weight(1f))
        trailing(fg2)
    }
}

/** Tap the first day, then the last (same day twice = one day); days between show as one band. */
@Composable
private fun RangeCalendar(current: Period, today: LocalDate, onPick: (Period) -> Unit, onBack: () -> Unit) {
    var monthsBack by remember { mutableIntStateOf(0) }
    var first by remember { mutableStateOf<LocalDate?>(null) }
    val month = YearMonth.from(today).minusMonths(monthsBack.toLong())
    val selected = current as? Period.Range

    Column(Modifier.fillMaxWidth().padding(16.dp)) {
        MonthPager(
            today, monthsBack, MAX_MONTHS_BACK, { monthsBack = it },
            subtitle = {
                Text(
                    if (first == null) "Выберите первый день" else "Теперь выберите последний день",
                    style = cupText(13, 700),
                    color = CupFinColors.TextSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp).height(20.dp),
                )
            },
        ) { month ->
            MonthGrid(month) { date, col ->
                val future = date > today
                val inBand = first == null && selected != null && date >= selected.start && date <= selected.end
                val on = date == first || inBand
                val dim = month.lengthOfMonth()
                val leftRound = !inBand || date == selected.start || col == 0 || date.dayOfMonth == 1
                val rightRound = !inBand || date == selected.end || col == 6 || date.dayOfMonth == dim
                DayCell(
                    day = date.dayOfMonth,
                    label = "${date.dayOfMonth} ${Ru.monthGenitive[date.monthValue - 1]}",
                    selected = on,
                    today = date == today,
                    enabled = !future,
                    weekend = date.isWeekend(),
                    shape = RoundedCornerShape(
                        topStart = if (leftRound) 14.dp else 0.dp, bottomStart = if (leftRound) 14.dp else 0.dp,
                        topEnd = if (rightRound) 14.dp else 0.dp, bottomEnd = if (rightRound) 14.dp else 0.dp,
                    ),
                ) {
                    val a = first
                    if (a == null) first = date
                    else onPick(Period.Range(minOf(a, date), maxOf(a, date)))
                }
            }
        }
        PillButton(
            "Назад к списку", onBack, Modifier.padding(top = 8.dp).fillMaxWidth(),
            height = 44.dp, container = CupFinColors.Tonal, contentColor = CupFinColors.Accent,
        )
    }
}
