package com.cuppie.cupfin.ui.add

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.cuppie.cupfin.domain.Ru
import com.cuppie.cupfin.ui.home.DayCell
import com.cuppie.cupfin.ui.home.MonthGrid
import com.cuppie.cupfin.ui.components.MonthPager
import com.cuppie.cupfin.ui.layer.BackGesture
import com.cuppie.cupfin.ui.layer.Scrim
import com.cuppie.cupfin.ui.layer.backShrink
import com.cuppie.cupfin.ui.layer.rememberReveal
import com.cuppie.cupfin.ui.layer.shown
import androidx.compose.ui.graphics.TransformOrigin
import com.cuppie.cupfin.ui.theme.CupFinColors
import com.cuppie.cupfin.ui.theme.Glyphs
import com.cuppie.cupfin.ui.theme.PathIcon
import com.cuppie.cupfin.ui.theme.cupText
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import kotlin.math.max
import kotlin.math.roundToInt

private const val CALENDAR_ICON = "M5 6h14a1 1 0 0 1 1 1v12a1 1 0 0 1-1 1H5a1 1 0 0 1-1-1V7a1 1 0 0 1 1-1zM4 10h16M8 3v4M16 3v4"
private const val FORM_MONTHS_BACK = 11

/** "Сегодня", "Вчера", else "Пт, 4 дек". */
fun formDateLabel(date: LocalDate, today: LocalDate): String = when (date) {
    today -> "Сегодня"
    today.minusDays(1) -> "Вчера"
    else -> "${Ru.weekdayShort[date.dayOfWeek.value - 1]}, ${date.dayOfMonth} ${Ru.monthShort[date.monthValue - 1]}"
}

/** HANDOFF §11.3: the charge day; today, yesterday and tomorrow by name, else "10-го числа". */
fun subDayLabel(day: Int, today: LocalDate): String = when (day) {
    today.dayOfMonth -> "Сегодня"
    today.minusDays(1).dayOfMonth -> "Вчера"
    today.plusDays(1).dayOfMonth -> "Завтра"
    else -> "$day-го числа"
}

/**
 * The date pill in the form's top-right corner. It grows in place into a month calendar over a
 * 40 % scrim (HANDOFF §9): size on the default spatial spring, contents cross-fading on effects,
 * with the pill's own row hidden while open. Picking a day closes it.
 */
@Composable
fun DateField(form: AddFormState, today: LocalDate, label: String, top: Dp, modifier: Modifier = Modifier) {
    val reveal = rememberReveal(form.dateOpen)
    val grow = reveal.move
    val fade = reveal.fade
    var monthsBack by remember { mutableIntStateOf(0) }
    LaunchedEffect(form.dateOpen) {
        if (form.dateOpen) {
            monthsBack = ChronoUnit.MONTHS.between(YearMonth.from(form.date), YearMonth.from(today)).toInt().coerceIn(0, FORM_MONTHS_BACK)
        }
    }
    BackGesture(form.dateOpen, reveal.back, form::closeDate)
    val active = reveal.shown(form.dateOpen)

    Box(modifier.fillMaxSize()) {
        if (active) Scrim({ 0.4f * fade.value.coerceIn(0f, 1f) }, if (form.dateOpen) form::closeDate else null)
        Layout(
            contents = listOf(
                {
                    // The pill row: icon, label, chevron (turns over as the card opens).
                    Row(
                        Modifier
                            .graphicsLayer { alpha = (1f - fade.value * 2f).coerceIn(0f, 1f) }
                            .clickable(enabled = !form.dateOpen, role = Role.Button, onClick = form::openDate)
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    ) {
                        PathIcon(CALENDAR_ICON, size = 18.dp)
                        Text(label, style = cupText(15, 700), maxLines = 1)
                        PathIcon(Glyphs.ChevronDown, size = 14.dp, strokeWidth = 2.8f, modifier = Modifier.graphicsLayer { rotationZ = 180f * grow.value })
                    }
                },
                {
                    Box(Modifier.graphicsLayer { alpha = fade.value.coerceIn(0f, 1f) }) {
                        if (active) {
                            if (form.mode == FormMode.Subscription) DayOfMonthGrid(form)
                            else FormCalendar(form, today, monthsBack, onMonth = { monthsBack = it })
                        }
                    }
                },
            ),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(start = 16.dp, end = 16.dp, top = top)
                .graphicsLayer {
                    val p = grow.value
                    shape = RoundedCornerShape((22f + 6f * p.coerceIn(0f, 1f)).dp)
                    clip = true
                    shadowElevation = 16.dp.toPx() * fade.value.coerceIn(0f, 1f)
                    backShrink(reveal.back.value, origin = TransformOrigin(1f, 0f))
                }
                .background(CupFinColors.Tonal),
        ) { (pillM, calM), c ->
            val full = c.maxWidth
            val pillW = 148.dp.roundToPx()
            val pillH = 44.dp.roundToPx()
            val pill = pillM.first().measure(Constraints.fixed(pillW, pillH))
            val inset = 10.dp.roundToPx()
            val cal = calM.first().measure(Constraints(minWidth = full - 2 * inset, maxWidth = full - 2 * inset))
            val p = grow.value
            val w = (pillW + (full - pillW) * p).roundToInt().coerceIn(pillW, full)
            val openH = 12.dp.roundToPx() + cal.height + 12.dp.roundToPx()
            val h = max(pillH, (pillH + (openH - pillH) * p).roundToInt())
            layout(w, h) {
                pill.place(w - pill.width, 0)
                val top = (52.dp.toPx() + (12.dp.toPx() - 52.dp.toPx()) * p).roundToInt()
                cal.place(w - inset - cal.width, top)
            }
        }
    }
}

@Composable
private fun FormCalendar(form: AddFormState, today: LocalDate, monthsBack: Int, onMonth: (Int) -> Unit) {
    MonthPager(today, monthsBack, FORM_MONTHS_BACK, onMonth, Modifier.padding(top = 6.dp)) { month ->
        MonthGrid(month) { date, col ->
            DayCell(
                day = date.dayOfMonth,
                label = "${date.dayOfMonth} ${Ru.monthGenitive[date.monthValue - 1]}",
                selected = date == form.date,
                today = date == today,
                enabled = date <= today,
                weekend = col >= 5,
                shape = RoundedCornerShape(14.dp),
            ) { form.pickDate(date) }
        }
    }
}

/** Subscription mode: any day of the month, 1–31 (HANDOFF §11.3). */
@Composable
private fun DayOfMonthGrid(form: AddFormState) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Box(Modifier.fillMaxWidth().height(48.dp), contentAlignment = Alignment.Center) {
            Text("День списания", style = cupText(16, 800))
        }
        for (week in 0 until 5) {
            Row(Modifier.fillMaxWidth()) {
                for (c in 0 until 7) {
                    val day = week * 7 + c + 1
                    Box(Modifier.weight(1f).height(44.dp)) {
                        if (day <= 31) {
                            DayCell(
                                day = day,
                                label = "$day-го числа",
                                selected = day == form.subDay,
                                today = false,
                                enabled = true,
                                shape = RoundedCornerShape(14.dp),
                            ) { form.pickDay(day) }
                        }
                    }
                }
            }
        }
    }
}
