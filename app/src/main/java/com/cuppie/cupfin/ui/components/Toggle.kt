package com.cuppie.cupfin.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.cuppie.cupfin.ui.theme.CupFinColors
import com.cuppie.cupfin.ui.theme.Springs
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.min

/**
 * The app's switch: a 56×32 track in a 60×44 touch area. The thumb slides on the fast spatial
 * spring and stretches with its speed; the track colour follows the effects spring. Drawn only.
 */
@Composable
fun Toggle(checked: Boolean, onToggle: () -> Unit, label: String, modifier: Modifier = Modifier) {
    val pos = remember { Animatable(if (checked) 1f else 0f) }
    val colour = remember { Animatable(if (checked) 1f else 0f) }
    val fast = Springs.spatialFast<Float>()
    val effects = Springs.effects<Float>()
    LaunchedEffect(checked) {
        val target = if (checked) 1f else 0f
        coroutineScope {
            launch { pos.animateTo(target, fast) }
            colour.animateTo(target, effects)
        }
    }
    Box(
        modifier
            .size(60.dp, 44.dp)
            .toggleable(checked, interactionSource = null, indication = null, role = Role.Switch, onValueChange = { onToggle() })
            .semantics { contentDescription = label }
            .drawBehind {
                drawRoundRect(
                    lerp(CupFinColors.TonalStrong, CupFinColors.Accent, colour.value.coerceIn(0f, 1f)),
                    topLeft = Offset(2.dp.toPx(), 6.dp.toPx()),
                    size = Size(56.dp.toPx(), 32.dp.toPx()),
                    cornerRadius = CornerRadius(16.dp.toPx()),
                )
                val stretch = min(10f, abs(pos.velocity) * 3f)
                drawRoundRect(
                    CupFinColors.Knob,
                    topLeft = Offset((6f + 24f * pos.value - stretch / 2f).dp.toPx(), 10.dp.toPx()),
                    size = Size((24f + stretch).dp.toPx(), 24.dp.toPx()),
                    cornerRadius = CornerRadius(12.dp.toPx()),
                )
            },
    )
}
