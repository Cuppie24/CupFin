package com.cuppie.cupfin.ui.add

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.cuppie.cupfin.domain.Ru
import com.cuppie.cupfin.domain.monthLabel
import com.cuppie.cupfin.ui.home.DayCell
import com.cuppie.cupfin.ui.home.MonthGrid
import com.cuppie.cupfin.ui.home.NavButton
import com.cuppie.cupfin.ui.theme.CupFinColors
import com.cuppie.cupfin.ui.theme.Glyphs
import com.cuppie.cupfin.ui.theme.PathIcon
import com.cuppie.cupfin.ui.theme.Springs
import com.cuppie.cupfin.ui.theme.cupText
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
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

/**
 * The date pill in the form's top-right corner. It grows in place into a month calendar over a
 * 40 % scrim (HANDOFF §9): size on the default spatial spring, contents cross-fading on effects,
 * with the pill's own row hidden while open. Picking a day closes it.
 */
@Composable
fun DateField(form: AddFormState, today: LocalDate, label: String, top: Dp, modifier: Modifier = Modifier) {
    val grow = remember { Animatable(0f) }
    val fade = remember { Animatable(0f) }
    val spatial = Springs.spatial<Float>()
    val effects = Springs.effects<Float>()
    var monthsBack by remember { mutableIntStateOf(0) }

    LaunchedEffect(form.dateOpen) {
        if (form.dateOpen) {
            monthsBack = ChronoUnit.MONTHS.between(YearMonth.from(form.date), YearMonth.from(today)).toInt().coerceIn(0, FORM_MONTHS_BACK)
        }
        val target = if (form.dateOpen) 1f else 0f
        coroutineScope {
            launch { grow.animateTo(target, spatial) }
            fade.animateTo(target, effects)
        }
    }
    val active by remember { derivedStateOf { grow.value > 0.001f || fade.value > 0.001f } }

    Box(modifier.fillMaxSize()) {
        if (form.dateOpen || active) {
            Box(
                Modifier
                    .fillMaxSize()
                    .drawBehind { drawRect(CupFinColors.Accent, alpha = 0.4f * fade.value.coerceIn(0f, 1f)) }
                    .then(if (form.dateOpen) Modifier.pointerInput(Unit) { detectTapGestures { form.closeDate() } } else Modifier),
            )
        }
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
                        if (form.dateOpen || active) {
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
    val month = YearMonth.from(today).minusMonths(monthsBack.toLong())
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NavButton(Glyphs.ChevronLeft, "Предыдущий месяц", enabled = monthsBack < FORM_MONTHS_BACK) { onMonth(monthsBack + 1) }
            Text(monthLabel(month, today), style = cupText(16, 800), textAlign = TextAlign.Center, maxLines = 1, modifier = Modifier.weight(1f))
            NavButton(Glyphs.ChevronRight, "Следующий месяц", enabled = monthsBack > 0) { onMonth(monthsBack - 1) }
        }
        Row(Modifier.fillMaxWidth().height(20.dp)) {
            Ru.weekdayShort.forEach {
                Text(it, style = cupText(12, 700), color = CupFinColors.TextTertiary, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
            }
        }
        MonthGrid(month) { date, _ ->
            DayCell(
                day = date.dayOfMonth,
                label = "${date.dayOfMonth} ${Ru.monthGenitive[date.monthValue - 1]}",
                selected = date == form.date,
                today = date == today,
                enabled = date <= today,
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
