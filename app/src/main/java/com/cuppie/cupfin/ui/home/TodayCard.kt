package com.cuppie.cupfin.ui.home

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.cuppie.cupfin.data.Transaction
import androidx.compose.foundation.layout.Row
import com.cuppie.cupfin.domain.netLabel
import com.cuppie.cupfin.ui.components.TransactionContent
import com.cuppie.cupfin.ui.theme.CupFinColors
import com.cuppie.cupfin.ui.theme.Springs
import com.cuppie.cupfin.ui.theme.cupText

/**
 * Today's transactions, headed like a day in История: "Сегодня" and the day's net on the
 * right; rows as in История: one card, 28 dp outer corners. A tap opens История, which scrolls to that row
 * and highlights it. The row just saved ([justSaved]) pops from 90 % on the fast spatial spring, once.
 */
@Composable
fun TodayCard(items: List<Transaction>, net: Long, justSaved: Long?, onPopped: () -> Unit, onOpen: (Transaction) -> Unit) {
    Column {
        Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 10.dp, bottom = 8.dp)) {
            Text("Сегодня", style = cupText(17, 800, letterSpacingPx = -0.3f), modifier = Modifier.weight(1f).alignByBaseline())
            Text(netLabel(net), style = cupText(13, 700, tabular = true), color = CupFinColors.TextSecondary, modifier = Modifier.alignByBaseline())
        }
        Column(Modifier.clip(RoundedCornerShape(28.dp)).background(CupFinColors.Card)) {
            items.forEach { t -> key(t.id) { TodayRow(t, justSaved, onPopped) { onOpen(t) } } }
        }
    }
}

@Composable
private fun TodayRow(t: Transaction, justSaved: Long?, onPopped: () -> Unit, onClick: () -> Unit) {
    val pop = remember { Animatable(1f) }
    val fast = Springs.spatialFast<Float>()
    // Cleared only after the pop ends: clearing [justSaved] first changed this effect's key, which
    // cancelled the pop right after the snap and left the row at 90 %. If anything else cancels it,
    // the next run springs the row back to full size.
    LaunchedEffect(t.id, justSaved) {
        if (justSaved != null && t.id == justSaved) {
            pop.snapTo(0.9f)
            pop.animateTo(1f, fast)
            onPopped()
        } else if (pop.value != 1f) {
            pop.animateTo(1f, fast)
        }
    }
    TransactionContent(
        t,
        day = null,
        modifier = Modifier
            .graphicsLayer {
                scaleX = pop.value
                scaleY = pop.value
            }
            .fillMaxWidth()
            .height(64.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp),
    )
}
