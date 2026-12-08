package com.cuppie.cupfin.ui.shell

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import com.cuppie.cupfin.ui.Tab
import com.cuppie.cupfin.ui.theme.CupFinColors
import com.cuppie.cupfin.ui.theme.Glyphs
import com.cuppie.cupfin.ui.theme.PathIcons
import com.cuppie.cupfin.ui.theme.Springs
import kotlin.math.abs
import kotlin.math.min

private val tabs = listOf(
    Triple(Tab.Home, "Главная", Glyphs.Home),
    Triple(Tab.History, "История", Glyphs.History),
    Triple(Tab.Subscriptions, "Подписки", Glyphs.Subscriptions),
)

/** Left edge of each tab button inside the pill, in dp (HANDOFF §6, variant B). */
private val tabLeft = listOf(16f, 106f, 196f)

/**
 * Floating pill with three tab icons. The black indicator slides on a fast spatial spring and
 * stretches with its speed; the icon under it turns white. Everything that moves is read in the
 * draw phase, so the slide never recomposes the bar.
 */
@Composable
fun TabPill(selected: Tab, onSelect: (Tab) -> Unit, modifier: Modifier = Modifier) {
    val navX = remember { Animatable(tabLeft[selected.ordinal]) }
    val slide = Springs.spatialFast<Float>()
    LaunchedEffect(selected) { navX.animateTo(tabLeft[selected.ordinal], slide) }

    Box(
        modifier
            .size(276.dp, 72.dp)
            .clip(RoundedCornerShape(36.dp))
            .drawBehind {
                drawRect(CupFinColors.Tonal)
                // Stretch up to 18 dp with speed (dp/s ÷ 60), centred on the indicator.
                val stretch = min(18f, abs(navX.velocity) / 60f)
                drawRoundRect(
                    color = CupFinColors.Accent,
                    topLeft = Offset((navX.value - stretch / 2f).dp.toPx(), 12.dp.toPx()),
                    size = Size((64f + stretch).dp.toPx(), 48.dp.toPx()),
                    cornerRadius = CornerRadius(24.dp.toPx()),
                )
            },
    ) {
        tabs.forEachIndexed { i, (tab, label, path) ->
            val painter = rememberVectorPainter(PathIcons.vector(path, 2.2f))
            Box(
                Modifier
                    .offset(x = tabLeft[i].dp, y = 12.dp)
                    .size(64.dp, 48.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .selectable(
                        selected = tab == selected,
                        onClick = { onSelect(tab) },
                        role = Role.Tab,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    )
                    .semantics { contentDescription = label }
                    .drawBehind {
                        // White when the indicator is over this icon, fading out within 45 dp.
                        val t = (1f - abs(navX.value - tabLeft[i]) / 45f).coerceIn(0f, 1f)
                        val iconPx = 24.dp.toPx()
                        translate((size.width - iconPx) / 2f, (size.height - iconPx) / 2f) {
                            with(painter) {
                                draw(Size(iconPx, iconPx), colorFilter = ColorFilter.tint(lerp(CupFinColors.TextTertiary, CupFinColors.OnAccent, t)))
                            }
                        }
                    },
            )
        }
    }
}
