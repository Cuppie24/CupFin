package com.cuppie.cupfin.ui.layer

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.cuppie.cupfin.ui.components.PillButton
import com.cuppie.cupfin.ui.theme.CupFinColors
import com.cuppie.cupfin.ui.theme.Springs
import com.cuppie.cupfin.ui.theme.cupText

/**
 * A delete confirmation (HANDOFF §11.3, the user's exact wording): the dialog grows slightly on the
 * fast spatial spring while the page behind darkens to 50 %. A tap outside or back cancels.
 */
@Composable
fun ConfirmDialog(
    open: Boolean,
    title: String,
    pane: String,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
    message: String = "Это действие нельзя отменить.",
    confirm: String = "Удалить",
    cancel: String = "Отмена",
    confirmColor: Color = CupFinColors.Destructive,
) {
    val reveal = rememberReveal(open, Springs.spatialFast())
    BackGesture(open, reveal.back, onCancel)
    if (!reveal.shown(open)) return
    // Keep the text while the dialog fades out after what it named is gone.
    val shownTitle = remember { arrayOf(title, message) }
    if (open) {
        shownTitle[0] = title
        shownTitle[1] = message
    }

    Box(modifier.fillMaxSize()) {
        Scrim({ 0.5f * reveal.fade.value.coerceIn(0f, 1f) }, if (open) onCancel else null)
        Column(
            Modifier
                .align(Alignment.Center)
                .width(320.dp)
                .graphicsLayer {
                    alpha = (reveal.fade.value * 1.5f).coerceIn(0f, 1f)
                    // Pops in from 90 %; the back gesture shrinks it a little further.
                    val s = (0.9f + 0.1f * reveal.move.value) * (1f - 0.05f * reveal.back.value.coerceIn(0f, 1f))
                    scaleX = s
                    scaleY = s
                }
                .background(CupFinColors.Card, RoundedCornerShape(32.dp))
                .consumeTaps()
                .semantics { paneTitle = pane }
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(shownTitle[0], style = cupText(22, 800, letterSpacingPx = -0.4f))
            Text(shownTitle[1], style = cupText(15, 600, lineHeight = 21), color = CupFinColors.TextTertiary)
            Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val text = cupText(16, 700)
                PillButton(cancel, onCancel, Modifier.weight(1f), 52.dp, CupFinColors.Tonal, CupFinColors.Accent, text)
                PillButton(confirm, onConfirm, Modifier.weight(1f), 52.dp, confirmColor, CupFinColors.OnAccent, text)
            }
        }
    }
}
