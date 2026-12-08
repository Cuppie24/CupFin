package com.cuppie.cupfin.ui.components

import com.cuppie.cupfin.domain.WeekStart
import androidx.compose.runtime.getValue
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.cuppie.cupfin.domain.Ru
import com.cuppie.cupfin.domain.monthLabel
import com.cuppie.cupfin.ui.theme.CupFinColors
import com.cuppie.cupfin.ui.theme.Springs
import com.cuppie.cupfin.ui.theme.cupText
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.abs

/**
 * HANDOFF §5.2: a calendar that changes month by swiping, no arrow buttons. While dragging, the day grid
 * follows the finger with the neighbouring month beside it; releasing past about a fifth of the width,
 * or with a flick, completes the turn on the default spatial spring carrying the finger's velocity,
 * otherwise it springs back. Toward the future past the current month it rubber-bands. The height
 * follows the month's number of weeks. A swipe never selects the day under the finger.
 *
 * Only the grid's offset changes per frame (a layer translation); months are recomposed only when the
 * neighbour first appears and when the turn commits.
 */
@Composable
fun MonthPager(
    today: LocalDate,
    monthsBack: Int,
    maxBack: Int,
    onMonthsBack: (Int) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: (@Composable () -> Unit)? = null,
    grid: @Composable (YearMonth) -> Unit,
) {
    val offset = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val spring = Springs.spatial<Float>()
    val back by rememberUpdatedState(monthsBack)
    val setBack by rememberUpdatedState(onMonthsBack)
    val flick = with(LocalDensity.current) { 500.dp.toPx() }
    val current = YearMonth.from(today).minusMonths(monthsBack.toLong())

    fun canPrev() = back < maxBack
    fun canNext() = back > 0

    Column(
        modifier
            .fillMaxWidth()
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    // Horizontal past the touch slop (and more horizontal than vertical) takes the gesture.
                    val start = awaitTouchSlopOrCancellation(down.id) { change, over ->
                        if (abs(over.x) > abs(over.y) * 1.2f) change.consume()
                    } ?: return@awaitEachGesture
                    val tracker = VelocityTracker()
                    var raw = 0f
                    var d = 0f
                    scope.launch { offset.stop() }
                    horizontalDrag(start.id) { change ->
                        raw += change.positionChange().x
                        tracker.addPosition(change.uptimeMillis, change.position)
                        d = if ((raw > 0 && !canPrev()) || (raw < 0 && !canNext())) raw * 0.25f else raw
                        scope.launch { offset.snapTo(d) }
                        change.consume()
                    }
                    val w = size.width.toFloat()
                    val v = tracker.calculateVelocity().x
                    scope.launch {
                        when {
                            d > 0 && canPrev() && (d > w * 0.22f || v > flick) -> {
                                setBack(back + 1)
                                offset.snapTo(d - w)
                            }
                            d < 0 && canNext() && (d < -w * 0.22f || v < -flick) -> {
                                setBack(back - 1)
                                offset.snapTo(d + w)
                            }
                        }
                        offset.animateTo(0f, spring, initialVelocity = v)
                    }
                }
            },
    ) {
        Text(
            monthLabel(current, today),
            style = cupText(16, 800),
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp)
                .semantics {
                    // Swiping is the only visible way to change month: keep one for screen readers.
                    customActions = listOfNotNull(
                        CustomAccessibilityAction("Предыдущий месяц") { if (canPrev()) { setBack(back + 1); true } else false },
                        CustomAccessibilityAction("Следующий месяц") { if (canNext()) { setBack(back - 1); true } else false },
                    )
                },
        )
        subtitle?.invoke()
        WeekdayRow()
        val showPrev by remember { derivedStateOf { offset.value > 0.5f } }
        val showNext by remember { derivedStateOf { offset.value < -0.5f } }
        val neighbour = when {
            showPrev && canPrev() -> current.minusMonths(1)
            showNext && canNext() -> current.plusMonths(1)
            else -> null
        }
        Layout(
            content = {
                key(current) { Box(Modifier.graphicsLayer { translationX = offset.value }) { grid(current) } }
                if (neighbour != null) {
                    key(neighbour) {
                        Box(
                            Modifier.graphicsLayer {
                                translationX = offset.value + if (neighbour < current) -size.width else size.width
                            },
                        ) { grid(neighbour) }
                    }
                }
            },
            modifier = Modifier.fillMaxWidth().clipToBounds().animateContentSize(Springs.spatial()),
        ) { measurables, constraints ->
            val placeables = measurables.map { it.measure(constraints.copy(minHeight = 0)) }
            // The height is the current month's; a taller neighbour is clipped until it becomes current.
            layout(constraints.maxWidth, placeables.first().height) {
                placeables.forEach { it.place(0, 0) }
            }
        }
    }
}

/** Пн … Вс from the week start on; Saturday and Sunday in red (HANDOFF §5.2, §12). */
@Composable
fun WeekdayRow() {
    Row(Modifier.fillMaxWidth().height(24.dp), verticalAlignment = Alignment.CenterVertically) {
        WeekStart.names.forEachIndexed { i, d ->
            Text(
                d,
                style = cupText(12, 700),
                color = if (d == "Сб" || d == "Вс") CupFinColors.Weekend else CupFinColors.TextTertiary,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/** Month grid from the week start; [cell] gets the date and its column (0 = the first day of the week). */
@Composable
fun MonthGrid(month: YearMonth, cell: @Composable (LocalDate, Int) -> Unit) {
    val lead = WeekStart.column(month.atDay(1).dayOfWeek)
    val days = month.lengthOfMonth()
    val weeks = (lead + days + 6) / 7
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        for (w in 0 until weeks) {
            Row(Modifier.fillMaxWidth()) {
                for (c in 0 until 7) {
                    val n = w * 7 + c - lead + 1
                    Box(Modifier.weight(1f).height(44.dp)) {
                        if (n in 1..days) cell(month.atDay(n), c)
                    }
                }
            }
        }
    }
}

/** Selected = black; today = black outline; future days dimmed and disabled. */
@Composable
fun DayCell(
    day: Int,
    label: String,
    selected: Boolean,
    today: Boolean,
    enabled: Boolean,
    weekend: Boolean = false,
    shape: RoundedCornerShape = RoundedCornerShape(14.dp),
    onClick: () -> Unit,
) {
    val s = if (selected) shape else RoundedCornerShape(22.dp)
    Box(
        Modifier
            .fillMaxSize()
            .alpha(if (enabled) 1f else 0.3f)
            .clip(s)
            .background(if (selected) CupFinColors.Accent else Color.Transparent)
            .then(if (today && !selected) Modifier.border(2.dp, CupFinColors.Accent, s) else Modifier)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Text(day.toString(), style = cupText(16, 700, tabular = true), color = when {
            selected -> CupFinColors.OnAccent
            weekend -> CupFinColors.Weekend
            else -> CupFinColors.Accent
        })
    }
}
