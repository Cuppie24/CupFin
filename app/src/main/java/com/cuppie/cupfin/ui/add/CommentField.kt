package com.cuppie.cupfin.ui.add

import androidx.compose.runtime.getValue
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.maxLength
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.cuppie.cupfin.data.COMMENT_MAX
import com.cuppie.cupfin.ui.components.CircleButton
import com.cuppie.cupfin.ui.layer.BackGesture
import com.cuppie.cupfin.ui.layer.Scrim
import com.cuppie.cupfin.ui.layer.consumeTaps
import com.cuppie.cupfin.ui.layer.rememberReveal
import com.cuppie.cupfin.ui.layer.shown
import com.cuppie.cupfin.ui.theme.CupFinColors
import com.cuppie.cupfin.ui.theme.Glyphs
import com.cuppie.cupfin.ui.theme.PathIcon
import com.cuppie.cupfin.ui.theme.Springs
import com.cuppie.cupfin.ui.theme.cupText

private const val NOTE_ICON = "M4 5h16v11H9l-5 4z"
private const val CHECK_ICON = "M5 12l5 5 9-10"

/** HANDOFF §9: the comment line between the tiles and the keypad; "Добавить комментарий" or the comment. */
@Composable
fun CommentRow(form: AddFormState, modifier: Modifier = Modifier) {
    val text = form.comment.text.toString().trim()
    val has = text.isNotEmpty()
    Row(
        modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(CupFinColors.Tonal)
            .clickable(role = Role.Button, onClick = form::openNote)
            .semantics { contentDescription = if (has) "Комментарий: $text" else "Добавить комментарий" }
            .padding(start = 16.dp, end = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        PathIcon(if (has) NOTE_ICON else Glyphs.Plus, size = 18.dp, strokeWidth = 2.4f)
        Text(
            if (has) text else "Добавить комментарий",
            style = cupText(15, if (has) 600 else 700),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * The comment's floating field: a white pill over the form darkened to 70 %, with a round black ✓.
 * It grows from 92 % on the fast spatial spring and fades in on effects; the keyboard opens with it.
 * Back (after the keyboard) shrinks it with the edge swipe and closes it.
 */
@Composable
fun NoteOverlay(form: AddFormState, top: Dp) {
    val reveal = rememberReveal(form.noteOpen, Springs.spatialFast())
    val focus = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    LaunchedEffect(form.noteOpen) { if (!form.noteOpen) focusManager.clearFocus() }
    BackGesture(form.noteOpen, reveal.back, form::closeNote)
    if (!reveal.shown(form.noteOpen)) return
    LaunchedEffect(form.noteOpen) { if (form.noteOpen) focus.requestFocus() }

    Box(Modifier.fillMaxSize()) {
        Scrim({ 0.7f * reveal.fade.value.coerceIn(0f, 1f) }, if (form.noteOpen) form::closeNote else null)
        Row(
            Modifier
                .padding(start = 16.dp, end = 16.dp, top = top)
                .fillMaxWidth()
                .height(60.dp)
                .graphicsLayer {
                    alpha = reveal.fade.value.coerceIn(0f, 1f)
                    val s = (0.92f + 0.08f * reveal.move.value) * (1f - 0.05f * reveal.back.value.coerceIn(0f, 1f))
                    scaleX = s
                    scaleY = s
                }
                .shadow(16.dp, RoundedCornerShape(30.dp), ambientColor = CupFinColors.Accent, spotColor = CupFinColors.Accent)
                .background(Color.White, RoundedCornerShape(30.dp))
                .consumeTaps()
                .padding(start = 20.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BasicTextField(
                state = form.comment,
                modifier = Modifier.weight(1f).focusRequester(focus).semantics { contentDescription = "Комментарий" },
                textStyle = cupText(17, 600).copy(color = CupFinColors.Accent),
                lineLimits = TextFieldLineLimits.SingleLine,
                inputTransformation = InputTransformation.maxLength(COMMENT_MAX),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                onKeyboardAction = { form.closeNote() },
                cursorBrush = SolidColor(CupFinColors.Accent),
                decorator = { field ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (form.comment.text.isEmpty()) Text("Комментарий", style = cupText(17, 600), color = CupFinColors.TextSecondary)
                        field()
                    }
                },
            )
            CircleButton(
                CHECK_ICON, "Готово", form::closeNote,
                container = CupFinColors.Accent, tint = Color.White, iconSize = 20.dp, strokeWidth = 2.8f,
            )
        }
    }
}
