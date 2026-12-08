package com.cuppie.cupfin.ui.components

import androidx.compose.runtime.getValue
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.combinedClickable
import androidx.compose.ui.semantics.selected
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.cuppie.cupfin.ui.theme.CupFinColors
import com.cuppie.cupfin.ui.theme.PathIcons
import com.cuppie.cupfin.ui.theme.Springs
import com.cuppie.cupfin.ui.theme.cupText

/**
 * 80 dp category tile (add form, "Ещё", Категории): selected is black and rounder. The icon is drawn in
 * the category's colour, white when selected (HANDOFF §4.2). Shape follows the
 * fast spatial spring and colour the effects spring (HANDOFF §9, §10); both are read only while drawing, and the label is
 * measured once per size, so a selection change redraws the tile without recomposing it.
 */
@Composable
fun CategoryToggleTile(
    name: String,
    icon: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    radiusOn: Float = 32f,
    role: Role = Role.Checkbox,
    iconColor: Color = CupFinColors.Accent,
    onLongClick: (() -> Unit)? = null,
) {
    val shape by animateFloatAsState(if (selected) 1f else 0f, Springs.spatialFast(), label = "tileShape")
    val colour by animateFloatAsState(if (selected) 1f else 0f, Springs.effects(), label = "tileColour")
    val painter = rememberVectorPainter(PathIcons.vector(icon, 2.1f))
    val measurer = rememberTextMeasurer()
    val style = cupText(12, 700, lineHeight = 16).copy(textAlign = TextAlign.Center)

    Box(
        modifier
            .height(80.dp)
            .then(
                if (onLongClick == null) {
                    Modifier.toggleable(value = selected, onValueChange = { onClick() }, role = role, interactionSource = null, indication = null)
                } else {
                    // A long press opens the quick-tile editor (HANDOFF §9).
                    Modifier
                        .combinedClickable(interactionSource = null, indication = null, role = role, onLongClick = onLongClick, onClick = onClick)
                        .semantics { this.selected = selected }
                },
            )
            .semantics { contentDescription = name }
            .drawWithCache {
                val label = measurer.measure(
                    name, style, overflow = TextOverflow.Ellipsis, maxLines = 2,
                    constraints = Constraints(maxWidth = (size.width - 4.dp.toPx()).toInt().coerceAtLeast(0)),
                )
                val iconPx = 26.dp.toPx()
                val gap = 6.dp.toPx()
                val top = (size.height - iconPx - gap - label.size.height) / 2f
                onDrawBehind {
                    val c = colour.coerceIn(0f, 1f)
                    val r = (20f + (radiusOn - 20f) * shape).coerceIn(8f, 40f).dp.toPx()
                    drawRoundRect(lerp(CupFinColors.Tonal, CupFinColors.Accent, c), cornerRadius = CornerRadius(r))
                    val fg = lerp(CupFinColors.Accent, CupFinColors.OnAccent, c)
                    translate((size.width - iconPx) / 2f, top) {
                        with(painter) { draw(Size(iconPx, iconPx), colorFilter = ColorFilter.tint(lerp(iconColor, CupFinColors.OnAccent, c))) }
                    }
                    drawText(label, color = fg, topLeft = Offset((size.width - label.size.width) / 2f, top + iconPx + gap))
                }
            },
    )
}
