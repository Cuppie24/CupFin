package com.cuppie.cupfin.ui.components

import com.cuppie.cupfin.data.Transfer
import com.cuppie.cupfin.domain.groupDigits
import com.cuppie.cupfin.ui.theme.Glyphs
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.cuppie.cupfin.data.Categories
import com.cuppie.cupfin.data.Direction
import com.cuppie.cupfin.data.Transaction
import com.cuppie.cupfin.domain.signedAmount
import com.cuppie.cupfin.ui.theme.CupFinColors
import com.cuppie.cupfin.ui.theme.PathIcon
import com.cuppie.cupfin.ui.theme.cupText
import java.time.format.DateTimeFormatter

val hhmm: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

/** Category icon in its own colour on a grey tile (HANDOFF §4.2). */
@Composable
fun CategoryTile(icon: String, tileSize: Dp, iconSize: Dp, color: Color = CupFinColors.Accent) {
    Box(
        Modifier.size(tileSize).clip(RoundedCornerShape(14.dp)).background(CupFinColors.Tonal),
        contentAlignment = Alignment.Center,
    ) { PathIcon(icon, size = iconSize, tint = color) }
}

/** HANDOFF §10: income amounts are green, with their "+" sign; expenses stay black. */
fun amountColor(d: Direction): Color = if (d == Direction.In) CupFinColors.Income else CupFinColors.Accent

/**
 * Icon, category, "time · comment", signed amount: shared by Главная and История. With two or more
 * accounts [account] goes between the time and the comment (HANDOFF §10a). [day], when given, comes first
 * (Главная's recent rows, which are not grouped by day).
 */
@Composable
fun TransactionContent(t: Transaction, tileSize: Dp = 40.dp, iconSize: Dp = 20.dp, modifier: Modifier = Modifier, account: String? = null, day: String? = null) {
    val cat = Categories[t.categoryId]
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        CategoryTile(cat.icon, tileSize, iconSize, cat.tint)
        Column(Modifier.weight(1f)) {
            // HANDOFF §10: an operation has no name of its own, only its category and comment.
            Text(cat.name, style = cupText(16, 700, lineHeight = 22), maxLines = 1, overflow = TextOverflow.Ellipsis)
            val sub = listOfNotNull(day, t.time.format(hhmm), account, t.comment.takeIf { it.isNotEmpty() }).joinToString(" · ")
            Text(sub, style = cupText(13, 600, lineHeight = 18), color = CupFinColors.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text(signedAmount(t.amount, t.direction), style = cupText(16, 800, tabular = true), maxLines = 1, color = amountColor(t.direction))
    }
}

/** HANDOFF §10a: a transfer's row: two-arrow icon, "Перевод", "time · From → To · comment", amount without a sign. */
@Composable
fun TransferContent(t: Transfer, from: String, to: String, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        CategoryTile(Glyphs.Transfer, 40.dp, 20.dp)
        Column(Modifier.weight(1f)) {
            Text("Перевод", style = cupText(16, 700, lineHeight = 22), maxLines = 1)
            val sub = listOfNotNull(t.time.format(hhmm), "$from → $to", t.comment.takeIf { it.isNotEmpty() }).joinToString(" · ")
            Text(sub, style = cupText(13, 600, lineHeight = 18), color = CupFinColors.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text(groupDigits(t.amount), style = cupText(16, 800, tabular = true), maxLines = 1)
    }
}
