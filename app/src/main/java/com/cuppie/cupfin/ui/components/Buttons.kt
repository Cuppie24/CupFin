package com.cuppie.cupfin.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.cuppie.cupfin.ui.theme.CupFinColors
import com.cuppie.cupfin.ui.theme.PathIcon
import com.cuppie.cupfin.ui.theme.cupText

/** A pill with centred text: black by default (Готово, Изменить, Сохранить); tonal or red in dialogs. */
@Composable
fun PillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 48.dp,
    container: Color = CupFinColors.Accent,
    contentColor: Color = CupFinColors.OnAccent,
    style: TextStyle = cupText(15, 700),
    enabled: Boolean = true,
) {
    Box(
        modifier
            .height(height)
            .clip(RoundedCornerShape(height / 2))
            .background(container)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = style, color = contentColor, maxLines = 1) }
}

/**
 * A round icon button: transparent by default (the red bin), filled for back, "+" and ✓. [label] is
 * what a screen reader says.
 */
@Composable
fun CircleButton(
    glyph: String,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    container: Color = Color.Transparent,
    tint: Color = CupFinColors.Accent,
    iconSize: Dp = 22.dp,
    strokeWidth: Float = 2.2f,
) {
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            .background(container)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) { PathIcon(glyph, size = iconSize, strokeWidth = strokeWidth, tint = tint) }
}

/** 48 dp grey circle (back, "+" on a page title). */
@Composable
fun RoundIconButton(glyph: String, label: String, onClick: () -> Unit, modifier: Modifier = Modifier) =
    CircleButton(glyph, label, onClick, modifier, size = 48.dp, container = CupFinColors.Tonal, strokeWidth = 2.6f)
