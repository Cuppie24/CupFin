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
import com.cuppie.cupfin.domain.dayLabel
import java.time.LocalDate
import com.cuppie.cupfin.ui.components.TransactionContent
import com.cuppie.cupfin.ui.theme.CupFinColors
import com.cuppie.cupfin.ui.theme.Springs
import com.cuppie.cupfin.ui.theme.cupText

/**
 * The period's newest transactions (HANDOFF §8.5), rows as in История: one card, 28 dp outer corners.
 * A tap opens История, which scrolls to that row and highlights it. The row just saved ([justSaved]) pops from
 * 90 % on the fast spatial spring, once.
 */
@Composable
fun RecentCard(items: List<Transaction>, today: LocalDate, justSaved: Long?, onPopped: () -> Unit, onOpen: (Transaction) -> Unit) {
    Column {
        Text(
            "Последние операции",
            style = cupText(17, 800, letterSpacingPx = -0.3f),
            modifier = Modifier.padding(start = 4.dp, top = 10.dp, bottom = 8.dp),
        )
        Column(Modifier.clip(RoundedCornerShape(28.dp)).background(CupFinColors.Card)) {
            items.forEach { t -> key(t.id) { RecentRow(t, recentDay(t.date, today), justSaved, onPopped) { onOpen(t) } } }
        }
    }
}

@Composable
private fun RecentRow(t: Transaction, day: String?, justSaved: Long?, onPopped: () -> Unit, onClick: () -> Unit) {
    val pop = remember { Animatable(1f) }
    val fast = Springs.spatialFast<Float>()
    LaunchedEffect(t.id, justSaved) {
        if (justSaved != null && t.id == justSaved) {
            onPopped()
            pop.snapTo(0.9f)
            pop.animateTo(1f, fast)
        }
    }
    TransactionContent(
        t,
        day = day,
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

/** No day for today's rows, "Вчера", else the date ("5 декабря"). */
private fun recentDay(date: LocalDate, today: LocalDate): String? = when (date) {
    today -> null
    today.minusDays(1) -> "Вчера"
    else -> dayLabel(date, today)
}
