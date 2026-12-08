package com.cuppie.cupfin.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.cuppie.cupfin.ui.theme.CupFinColors
import com.cuppie.cupfin.ui.theme.Springs
import com.cuppie.cupfin.ui.theme.cupText
import kotlin.math.abs
import kotlin.math.min

/**
 * A pill of equal options with one black indicator that slides on the fast spatial spring and
 * stretches with its speed, like the tab bar. The indicator and the label colours are drawn from
 * the animated position, so the slide never recomposes.
 */
@Composable
fun SegmentedSwitch(
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 52.dp,
    textSize: Int = 15,
) {
    val x = remember { Animatable(selected.toFloat()) }
    val slide = Springs.spatialFast<Float>()
    LaunchedEffect(selected) { x.animateTo(selected.toFloat(), slide) }

    Row(
        modifier
            .height(height)
            .clip(RoundedCornerShape(height / 2))
            .drawBehind {
                drawRect(CupFinColors.Tonal)
                val pad = 4.dp.toPx()
                val step = (size.width - 2 * pad + pad) / options.size // segment width + gap
                val segW = step - pad
                // Velocity is in options per second; stretch up to 14 dp, as the prototype's /70 rule.
                val stretch = min(14.dp.toPx(), abs(x.velocity) * step / 70f)
                drawRoundRect(
                    color = CupFinColors.Accent,
                    topLeft = Offset(pad + x.value * step - stretch / 2f, pad),
                    size = Size(segW + stretch, size.height - 2 * pad),
                    cornerRadius = CornerRadius(size.height / 2f - pad),
                )
            }
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEachIndexed { i, label ->
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(height / 2))
                    .selectable(
                        selected = i == selected,
                        onClick = { onSelect(i) },
                        role = Role.Tab,
                        interactionSource = null,
                        indication = null,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                BasicText(
                    label,
                    style = cupText(textSize, 700),
                    maxLines = 1,
                    // White while the indicator is under this label, fading out half a segment away.
                    color = { lerp(CupFinColors.Accent, CupFinColors.OnAccent, (1f - 2f * abs(x.value - i)).coerceIn(0f, 1f)) },
                )
            }
        }
    }
}
