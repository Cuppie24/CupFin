package com.cuppie.cupfin.ui.add

import com.cuppie.cupfin.ui.common.LayerBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.cuppie.cupfin.ui.theme.CupFinColors
import com.cuppie.cupfin.ui.theme.Springs
import com.cuppie.cupfin.ui.theme.cupText
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/** Delete confirmation for the subscription open in the form (HANDOFF §11.3, the user's exact wording). */
@Composable
fun DeleteConfirm(form: AddFormState, onConfirm: () -> Unit, modifier: Modifier = Modifier) {
    // Keep the name while the dialog fades out after the subscription is gone.
    val name = remember { arrayOf("") }
    form.editing?.name?.let { name[0] = it }
    ConfirmDialog(form.confirmDelete, "Удалить «${name[0]}»?", "Удаление подписки", form::cancelDelete, onConfirm, modifier)
}

/**
 * A delete confirmation: the dialog grows slightly on the fast spatial spring while the page behind
 * darkens to 50 %. A tap outside or back cancels.
 */
@Composable
fun ConfirmDialog(open: Boolean, title: String, pane: String, onCancel: () -> Unit, onConfirm: () -> Unit, modifier: Modifier = Modifier) {
    val pop = remember { Animatable(0f) }
    val fade = remember { Animatable(0f) }
    val fast = Springs.spatialFast<Float>()
    val effects = Springs.effects<Float>()
    LaunchedEffect(open) {
        val target = if (open) 1f else 0f
        coroutineScope {
            launch { pop.animateTo(target, fast) }
            fade.animateTo(target, effects)
        }
    }
    LayerBackHandler(open, onCancel)
    val active by remember { derivedStateOf { fade.value > 0.01f } }
    if (!open && !active) return
    val shownTitle = remember { arrayOf(title) }
    if (open) shownTitle[0] = title

    Box(modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .drawBehind { drawRect(CupFinColors.Accent, alpha = 0.5f * fade.value.coerceIn(0f, 1f)) }
                .then(if (open) Modifier.pointerInput(Unit) { detectTapGestures { onCancel() } } else Modifier),
        )
        Column(
            Modifier
                .align(Alignment.Center)
                .width(320.dp)
                .graphicsLayer {
                    alpha = (fade.value * 1.5f).coerceIn(0f, 1f)
                    val s = 0.9f + 0.1f * pop.value
                    scaleX = s
                    scaleY = s
                }
                .background(CupFinColors.Card, RoundedCornerShape(32.dp))
                .pointerInput(Unit) { detectTapGestures { } }
                .semantics { paneTitle = pane }
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(shownTitle[0], style = cupText(22, 800, letterSpacingPx = -0.4f))
            Text("Это действие нельзя отменить.", style = cupText(15, 600, lineHeight = 21), color = CupFinColors.TextTertiary)
            Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DialogButton("Отмена", CupFinColors.Tonal, CupFinColors.Accent, onCancel, Modifier.weight(1f))
                DialogButton("Удалить", CupFinColors.Destructive, Color.White, onConfirm, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun DialogButton(text: String, bg: Color, fg: Color, onClick: () -> Unit, modifier: Modifier) {
    Box(
        modifier
            .height(52.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(bg)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = cupText(16, 700), color = fg) }
}
