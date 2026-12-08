package com.cuppie.cupfin.ui.home

import com.cuppie.cupfin.domain.currencySign
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp
import com.cuppie.cupfin.domain.HomeStats
import com.cuppie.cupfin.domain.groupDigits
import com.cuppie.cupfin.domain.headline
import com.cuppie.cupfin.ui.theme.CupFinColors
import com.cuppie.cupfin.ui.theme.Springs
import com.cuppie.cupfin.ui.theme.cupText
import kotlin.math.roundToLong

/** "Потрачено", the big counting number, and the budget line (HANDOFF §8.2). */
@Composable
fun TotalBlock(s: HomeStats, monthlyBudget: Long) {
    Column(
        Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 28.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text("Потрачено", style = cupText(15, 700), color = CupFinColors.TextSecondary)
        CountingTotal(s.total)

        if (s.isMonth) {
            Spacer(Modifier.height(4.dp))
            BudgetBar(fraction = if (monthlyBudget > 0) s.total.toFloat() / monthlyBudget else 1f)
        }
        val left: String
        val right: String
        if (s.isMonth) {
            left = "из ${groupDigits(monthlyBudget)} $currencySign"
            right = if (s.total <= monthlyBudget) "осталось ${groupDigits(monthlyBudget - s.total)}"
            else "перерасход ${groupDigits(s.total - monthlyBudget)}"
        } else {
            left = "${s.days} дн."
            right = "в среднем ${groupDigits((s.total.toDouble() / s.days / 1000).roundToLong() * 1000)} в день"
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(left, style = cupText(13, 700, tabular = true), color = CupFinColors.TextSecondary)
            Text(right, style = cupText(13, 700, tabular = true), color = CupFinColors.TextSecondary)
        }
    }
}

/**
 * The number counts on a slow effects spring: on a spatial spring it would overshoot and come
 * back (HANDOFF §5.1). Only this row recomposes while it counts.
 */
@Composable
private fun CountingTotal(target: Long) {
    // Counts from 0 on first show and from the old total on change, but not again on a tab switch.
    var settled by rememberSaveable { mutableFloatStateOf(0f) }
    val value = remember { Animatable(settled) }
    val spec = Springs.effectsSlow<Float>()
    LaunchedEffect(target) {
        value.animateTo(target.toFloat(), spec)
        settled = target.toFloat()
    }
    val h = headline(value.value.toDouble(), target)
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            h.number,
            style = cupText(84, 800, lineHeight = 84, letterSpacingPx = -4f, tabular = true),
            color = CupFinColors.Accent,
            modifier = Modifier.alignByBaseline(),
        )
        Text(h.unit, style = cupText(22, 800), color = CupFinColors.Accent, modifier = Modifier.alignByBaseline())
    }
}

/** 20 dp bar of spent vs. monthly budget; the fill moves on the default spatial spring, drawn without relayout. */
@Composable
private fun BudgetBar(fraction: Float) {
    var settled by rememberSaveable { mutableFloatStateOf(0f) }
    val f = remember { Animatable(settled) }
    val spec = Springs.spatial<Float>()
    LaunchedEffect(fraction) {
        val to = fraction.coerceIn(0f, 1f)
        f.animateTo(to, spec)
        settled = to
    }
    Spacer(
        Modifier
            .fillMaxWidth()
            .height(20.dp)
            .drawBehind {
                val r = CornerRadius(10.dp.toPx())
                drawRoundRect(CupFinColors.TrackStrong, cornerRadius = r)
                val w = size.width * f.value.coerceIn(0f, 1f)
                if (w > 0f) drawRoundRect(CupFinColors.Accent, size = Size(maxOf(w, size.height), size.height), cornerRadius = r)
            },
    )
}
