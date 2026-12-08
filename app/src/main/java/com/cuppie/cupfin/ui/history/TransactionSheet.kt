package com.cuppie.cupfin.ui.history

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.cuppie.cupfin.data.Categories
import com.cuppie.cupfin.data.Direction
import com.cuppie.cupfin.data.Transaction
import com.cuppie.cupfin.domain.MINUS
import com.cuppie.cupfin.domain.dayHeader
import com.cuppie.cupfin.domain.groupDigits
import com.cuppie.cupfin.ui.layer.BottomSheet
import com.cuppie.cupfin.ui.layer.SheetMotion
import com.cuppie.cupfin.ui.components.amountColor
import com.cuppie.cupfin.ui.components.hhmm
import com.cuppie.cupfin.ui.components.tint
import com.cuppie.cupfin.ui.theme.CupFinColors
import com.cuppie.cupfin.ui.theme.PathIcon
import com.cuppie.cupfin.ui.theme.cupText
import java.time.LocalDate

private const val TRASH_ICON = "M4 7h16M10 11v6M14 11v6M6 7l1 13h10l1-13M9 7V4h6v3"

/**
 * A transaction's details (HANDOFF §10): opened by a tap on a row in История. The red bin asks to
 * delete it; "Изменить" opens the form filled with it, growing from that button, with this sheet
 * left underneath.
 */
@Composable
fun TransactionSheet(
    open: Boolean,
    t: Transaction?,
    today: LocalDate,
    onDismiss: () -> Unit,
    onDelete: () -> Unit,
    onEdit: (Transaction, Rect?) -> Unit,
    motion: SheetMotion = remember { SheetMotion() },
) {
    val editBounds = remember { arrayOfNulls<Rect>(1) }
    BottomSheet(open = open && t != null, onDismiss = onDismiss, motion = motion) {
        if (t == null) return@BottomSheet
        val c = Categories[t.categoryId]
        Column(Modifier.padding(horizontal = 16.dp).navigationBarsPadding().padding(bottom = 24.dp)) {
            Row(Modifier.padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Box(Modifier.size(52.dp).background(CupFinColors.Tonal, RoundedCornerShape(18.dp)), contentAlignment = Alignment.Center) {
                    PathIcon(c.icon, size = 24.dp, tint = c.tint)
                }
                Column(Modifier.weight(1f)) {
                    Text(t.title, style = cupText(20, 800, lineHeight = 26, letterSpacingPx = -0.3f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        c.name + " · " + if (t.direction == Direction.In) "доход" else "расход",
                        style = cupText(14, 600, lineHeight = 20),
                        color = CupFinColors.TextSecondary,
                    )
                }
                Box(
                    Modifier
                        .offset(x = 3.dp)
                        .size(44.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .clickable(role = Role.Button, onClick = onDelete)
                        .semantics { contentDescription = "Удалить операцию" },
                    contentAlignment = Alignment.Center,
                ) { PathIcon(TRASH_ICON, size = 22.dp, tint = CupFinColors.Destructive) }
            }
            val sign = if (t.direction == Direction.In) '+' else MINUS
            Text(
                buildAnnotatedString {
                    append(sign + groupDigits(t.amount))
                    withStyle(SpanStyle(fontSize = 20.sp, letterSpacing = 0.em)) { append(" сум") }
                },
                style = cupText(44, 800, lineHeight = 52, tabular = true).copy(letterSpacing = (-0.04).em),
                color = amountColor(t.direction),
                maxLines = 1,
                modifier = Modifier.padding(top = 18.dp),
            )
            Text(
                dayHeader(t.date, today) + ", " + t.time.format(hhmm),
                style = cupText(15, 600, lineHeight = 20),
                color = CupFinColors.TextSecondary,
                modifier = Modifier.padding(top = 4.dp),
            )
            if (t.comment.isNotEmpty()) {
                Column(
                    Modifier
                        .padding(top = 16.dp)
                        .fillMaxWidth()
                        .background(CupFinColors.Page, RoundedCornerShape(20.dp))
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                ) {
                    Text("Комментарий", style = cupText(13, 700, lineHeight = 18), color = CupFinColors.TextSecondary)
                    Text(t.comment, style = cupText(16, 600, lineHeight = 22), modifier = Modifier.padding(top = 2.dp))
                }
            }
            Box(
                Modifier
                    .padding(top = 16.dp)
                    .fillMaxWidth()
                    .height(52.dp)
                    .onGloballyPositioned { editBounds[0] = it.boundsInRoot() }
                    .clip(RoundedCornerShape(26.dp))
                    .background(CupFinColors.Accent)
                    .clickable(role = Role.Button) { onEdit(t, editBounds[0]) },
                contentAlignment = Alignment.Center,
            ) { Text("Изменить", style = cupText(16, 700), color = Color.White) }
        }
    }
}
