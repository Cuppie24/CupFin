package com.cuppie.cupfin.ui.home

import com.cuppie.cupfin.domain.currencySign
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.cuppie.cupfin.domain.Bucket
import com.cuppie.cupfin.domain.MAX_BARS
import com.cuppie.cupfin.domain.groupDigits
import com.cuppie.cupfin.ui.theme.CupFinColors
import com.cuppie.cupfin.ui.theme.Springs
import com.cuppie.cupfin.ui.theme.cupText
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val MIN_H = 14f
private const val MAX_H = 108f

/** Bars whose buckets adapt to the period (HANDOFF §8.4). */
@Composable
fun BarChart(title: String, buckets: List<Bucket>, totals: List<Long>, defaultBar: Int, replayKey: String) {
    val many = buckets.size > 8
    var shownKey by rememberSaveable { mutableStateOf<String?>(null) }
    val replay = shownKey != replayKey
    var selected by rememberSaveable(replayKey) { mutableIntStateOf(defaultBar) }
    val sel = selected.coerceIn(0, buckets.lastIndex)

    val maxV = (totals.maxOrNull() ?: 0L).coerceAtLeast(1L).toFloat()
    fun target(i: Int) = if (i < totals.size) maxOf(MIN_H, totals[i] / maxV * MAX_H) else MIN_H

    val heights = remember { List(MAX_BARS) { i -> Animatable(if (replay) MIN_H else target(i)) } }
    val shape = remember { List(MAX_BARS) { i -> Animatable(if (i == sel) 1f else 0f) } }
    val tone = remember { List(MAX_BARS) { i -> Animatable(if (i == sel) 1f else 0f) } }

    val grow = Springs.spatialFast<Float>()
    val effects = Springs.effects<Float>()

    // Entrance: bars grow in staggered, ≈45 ms apart (≈28 ms with more than 8 bars).
    LaunchedEffect(replayKey, totals) {
        val stagger = shownKey != replayKey
        shownKey = replayKey
        coroutineScope {
            for (i in 0 until MAX_BARS) launch {
                if (stagger) {
                    heights[i].snapTo(MIN_H)
                    delay(60L + i * if (many) 28L else 45L)
                }
                heights[i].animateTo(target(i), grow)
            }
        }
    }
    LaunchedEffect(sel) {
        coroutineScope {
            for (i in 0 until MAX_BARS) {
                launch { shape[i].animateTo(if (i == sel) 1f else 0f, grow) }
                launch { tone[i].animateTo(if (i == sel) 1f else 0f, effects) }
            }
        }
    }

    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(32.dp))
            .background(CupFinColors.Card)
            .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Bottom) {
            Text(title, style = cupText(17, 800), maxLines = 1, modifier = Modifier.alignByBaseline())
            Spacer(Modifier.weight(1f))
            Text(
                "${buckets[sel].full} · ${groupDigits(totals[sel])}",
                style = cupText(13, 700, tabular = true),
                color = CupFinColors.TextSecondary,
                maxLines = 1,
                modifier = Modifier.alignByBaseline(),
            )
        }
        Row(Modifier.fillMaxWidth().height(132.dp), horizontalArrangement = Arrangement.spacedBy(if (many) 4.dp else 8.dp)) {
            buckets.forEachIndexed { i, b ->
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .selectable(
                            selected = i == sel,
                            onClick = { selected = i },
                            role = Role.Tab,
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        )
                        .semantics { contentDescription = "${b.full}: ${groupDigits(totals[i])} $currencySign" },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.Bottom),
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .drawBehind {
                                // Selected: widens to 116 % and tightens its corners (spatial), darkens (effects).
                                val p = shape[i].value
                                val w = size.width * (1f + 0.16f * p)
                                val h = maxOf(6f, heights[i].value).dp.toPx().coerceAtMost(size.height)
                                val r = (if (many) 8f + (6f - 8f) * p else 14f + (10f - 14f) * p).coerceAtLeast(0f).dp.toPx()
                                val base = if (totals[i] == 0L) CupFinColors.Tonal else CupFinColors.TonalStrong
                                drawRoundRect(
                                    color = lerp(base, CupFinColors.Accent, tone[i].value.coerceIn(0f, 1f)),
                                    topLeft = Offset((size.width - w) / 2f, size.height - h),
                                    size = Size(w, h),
                                    cornerRadius = CornerRadius(r),
                                )
                            },
                    )
                    Text(
                        b.label,
                        style = cupText(if (many) 11 else 12, if (i == sel) 800 else 700, lineHeight = 16),
                        color = if (i == sel) CupFinColors.Accent else CupFinColors.TextSecondary,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}
