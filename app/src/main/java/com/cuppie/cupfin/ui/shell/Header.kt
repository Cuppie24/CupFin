package com.cuppie.cupfin.ui.shell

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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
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
    settingsOpen: Boolean,
    onPeriodClick: () -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pillAlpha by animateFloatAsState(if (showPeriod) 1f else 0f, Springs.effects(), label = "pillAlpha")
    val chevron by animateFloatAsState(if (periodOpen) 180f else 0f, Springs.spatialFast(), label = "chevron")
    val gear by animateFloatAsState(if (settingsOpen) 60f else 0f, Springs.spatial(), label = "gear")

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
        Box(
            Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(CupFinColors.Tonal)
                .clickable(role = Role.Button, onClick = onSettingsClick)
                .semantics { contentDescription = "Настройки" },
            contentAlignment = Alignment.Center,
        ) {
            PathIcon(Glyphs.Gear, size = 24.dp, strokeWidth = 2f, modifier = Modifier.graphicsLayer { rotationZ = gear })
        }
    }
}
