package com.cuppie.cupfin.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.cuppie.cupfin.data.Categories
import com.cuppie.cupfin.data.Transaction
import com.cuppie.cupfin.domain.signedAmount
import com.cuppie.cupfin.ui.theme.CupFinColors
import com.cuppie.cupfin.ui.theme.PathIcon
import com.cuppie.cupfin.ui.theme.cupText
import java.time.format.DateTimeFormatter

private val hhmm = DateTimeFormatter.ofPattern("HH:mm")

/** Black-on-grey category icon tile; categories are never coloured outside the ring (HANDOFF §4.2). */
@Composable
fun CategoryTile(icon: String, tileSize: Dp, iconSize: Dp) {
    Box(
        Modifier.size(tileSize).clip(RoundedCornerShape(14.dp)).background(CupFinColors.Tonal),
        contentAlignment = Alignment.Center,
    ) { PathIcon(icon, size = iconSize) }
}

/** Icon, title, "category · time", signed amount: shared by Главная and История. */
@Composable
fun TransactionContent(t: Transaction, tileSize: Dp = 40.dp, iconSize: Dp = 20.dp, modifier: Modifier = Modifier) {
    val cat = Categories[t.categoryId]
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        CategoryTile(cat.icon, tileSize, iconSize)
        Column(Modifier.weight(1f)) {
            Text(t.title, style = cupText(16, 700, lineHeight = 22), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${cat.name} · ${t.time.format(hhmm)}", style = cupText(13, 600, lineHeight = 18), color = CupFinColors.TextSecondary)
        }
        Text(signedAmount(t.amount, t.direction), style = cupText(16, 800, tabular = true), maxLines = 1)
    }
}
