package com.cuppie.cupfin.ui.shell

import androidx.compose.runtime.getValue
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.cuppie.cupfin.ui.theme.CupFinColors
import com.cuppie.cupfin.ui.theme.Glyphs
import com.cuppie.cupfin.ui.theme.PathIcon
import com.cuppie.cupfin.ui.theme.Springs
import com.cuppie.cupfin.ui.theme.cupText

/**
 * The header row shared by the tabs (HANDOFF §7): period pill on the left, settings gear on the
 * right. It lies above the pages and does not slide with them. On Подписки the pill fades out and
 * the page shows its own title in its place.
 */
@Composable
fun SharedHeader(
    periodLabel: String,
    showPeriod: Boolean,
    periodOpen: Boolean,
    gearHidden: () -> Boolean,
    /** A green dot on the gear: an update is waiting in Настройки. */
    badge: Boolean,
    onPeriodClick: () -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pillAlpha by animateFloatAsState(if (showPeriod) 1f else 0f, Springs.effects(), label = "pillAlpha")
    val chevron by animateFloatAsState(if (periodOpen) 180f else 0f, Springs.spatialFast(), label = "chevron")

    Row(
        modifier.fillMaxWidth().height(48.dp).padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            Modifier
                .graphicsLayer { alpha = pillAlpha }
                .widthIn(max = 270.dp)
                .height(48.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(CupFinColors.Tonal)
                .clickable(enabled = showPeriod, role = Role.Button, onClick = onPeriodClick)
                .padding(start = 20.dp, end = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                periodLabel,
                style = cupText(16, 700),
                color = CupFinColors.Accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            PathIcon(Glyphs.ChevronDown, size = 16.dp, strokeWidth = 2.8f, modifier = Modifier.graphicsLayer { rotationZ = chevron })
        }
        Spacer(Modifier.weight(1f))
        // Hidden while Настройки is on screen: the gear morph below stands in for it.
        Box(
            Modifier
                .graphicsLayer { alpha = if (gearHidden()) 0f else 1f }
                .size(48.dp)
                .clip(CircleShape)
                .background(CupFinColors.Tonal)
                .clickable(role = Role.Button, onClick = onSettingsClick)
                .semantics { contentDescription = "Настройки" },
            contentAlignment = Alignment.Center,
        ) {
            PathIcon(Glyphs.Gear, size = 24.dp, strokeWidth = 2f)
            if (badge) Box(Modifier.align(Alignment.TopEnd).padding(top = 9.dp, end = 9.dp).size(10.dp).background(CupFinColors.Income, CircleShape))
        }
    }
}

/**
 * HANDOFF §5.2, gear → back button: opening Настройки, the header's gear travels from the top right to the
 * back button's place at the top left while its icon turns into the back arrow (pointing right, the way
 * the page leaves): the two icons cross-fade while turning together through 180°. Driven by the page's
 * own slide, so it follows the finger on a swipe back and reverses on close. Only drawn while the page
 * is on screen; everything moves in the layer, nothing recomposes per frame.
 *
 * [fromY] and [toY] are how far the header and the settings page have scrolled away.
 */
@Composable
fun GearMorph(progress: () -> Float, fromY: () -> Float, toY: () -> Float, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .layout { m, c ->
                val btn = 48.dp.roundToPx()
                val p = m.measure(Constraints.fixed(btn, btn))
                val startX = c.maxWidth - 20.dp.toPx() - btn
                val endX = 16.dp.toPx()
                layout(c.maxWidth, btn) {
                    p.placeWithLayer(0, 0) {
                        val t = progress()
                        translationX = startX + (endX - startX) * t
                        translationY = fromY() + (toY() - fromY()) * t
                        alpha = if (t > 0.003f) 1f else 0f
                    }
                }
            }
            .clip(CircleShape)
            .background(CupFinColors.Tonal)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = "Назад" },
        contentAlignment = Alignment.Center,
    ) {
        PathIcon(
            Glyphs.Gear, size = 24.dp, strokeWidth = 2f,
            modifier = Modifier.graphicsLayer {
                val t = progress()
                alpha = (1f - t).coerceIn(0f, 1f)
                rotationZ = 180f * t
            },
        )
        PathIcon(
            Glyphs.ChevronRight, size = 22.dp, strokeWidth = 2.6f,
            modifier = Modifier.graphicsLayer {
                val t = progress()
                alpha = t.coerceIn(0f, 1f)
                rotationZ = 180f * (1f - t.coerceAtMost(1f))
            },
        )
    }
}
