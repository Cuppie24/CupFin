package com.cuppie.cupfin.ui.history

import com.cuppie.cupfin.domain.currencySign
import androidx.compose.foundation.background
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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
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
import com.cuppie.cupfin.data.Transfer
import com.cuppie.cupfin.domain.MINUS
import com.cuppie.cupfin.domain.dayHeader
import com.cuppie.cupfin.domain.groupDigits
import com.cuppie.cupfin.ui.layer.BottomSheet
import com.cuppie.cupfin.ui.layer.SheetMotion
import com.cuppie.cupfin.ui.components.amountColor
import com.cuppie.cupfin.ui.components.hhmm
import com.cuppie.cupfin.ui.components.tint
import com.cuppie.cupfin.ui.components.CircleButton
import com.cuppie.cupfin.ui.components.PillButton
import com.cuppie.cupfin.ui.theme.CupFinColors
import com.cuppie.cupfin.ui.theme.Glyphs
import com.cuppie.cupfin.ui.theme.PathIcon
import com.cuppie.cupfin.ui.theme.cupText
import java.time.LocalDate


/**
 * A transaction's details (HANDOFF §10): opened by a tap on a row in История. The pencil opens the
 * form filled with it and the red bin asks to delete it; "Повторить" opens a new operation prefilled
 * from it. Either form grows from its button, with this sheet left underneath.
 */
@Composable
fun TransactionSheet(
    open: Boolean,
    t: Transaction?,
    today: LocalDate,
    onDismiss: () -> Unit,
    onDelete: () -> Unit,
    onEdit: (Transaction, Rect?) -> Unit,
    onRepeat: (Transaction, Rect?) -> Unit,
    motion: SheetMotion = remember { SheetMotion() },
    account: String? = null,
) {
    // [0] the pencil, [1] "Повторить": where the form grows from.
    val bounds = remember { arrayOfNulls<Rect>(2) }
    BottomSheet(open = open && t != null, onDismiss = onDismiss, motion = motion) {
        if (t == null) return@BottomSheet
        val c = Categories[t.categoryId]
        Column(Modifier.padding(horizontal = 16.dp).navigationBarsPadding().padding(bottom = 24.dp)) {
            Row(Modifier.padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Box(Modifier.size(52.dp).background(CupFinColors.Tonal, RoundedCornerShape(18.dp)), contentAlignment = Alignment.Center) {
                    PathIcon(c.icon, size = 24.dp, tint = c.tint)
                }
                Column(Modifier.weight(1f)) {
                    Text(c.name, style = cupText(20, 800, lineHeight = 26, letterSpacingPx = -0.3f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        (if (t.direction == Direction.In) "Доход" else "Расход") + (account?.let { " · $it" } ?: ""),
                        style = cupText(14, 600, lineHeight = 20),
                        color = CupFinColors.TextSecondary,
                    )
                }
                Row(Modifier.offset(x = 3.dp)) {
                    CircleButton(
                        Glyphs.Pencil, "Изменить операцию", { onEdit(t, bounds[0]) },
                        Modifier.onGloballyPositioned { bounds[0] = it.boundsInRoot() },
                    )
                    CircleButton(Glyphs.Trash, "Удалить операцию", onDelete, tint = CupFinColors.Destructive)
                }
            }
            val sign = if (t.direction == Direction.In) '+' else MINUS
            Text(
                buildAnnotatedString {
                    append(sign + groupDigits(t.amount))
                    withStyle(SpanStyle(fontSize = 20.sp, letterSpacing = 0.em)) { append(" $currencySign") }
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
            PillButton(
                "Повторить", { onRepeat(t, bounds[1]) },
                Modifier.padding(top = 16.dp).fillMaxWidth().onGloballyPositioned { bounds[1] = it.boundsInRoot() },
                height = 52.dp, style = cupText(16, 700),
            )
        }
    }
}

/**
 * A transfer's details (HANDOFF §10a): "From → To", the amount without a sign, the date, and only the
 * delete icon (a transfer has no "Изменить").
 */
@Composable
fun TransferDetailsSheet(
    open: Boolean,
    t: Transfer?,
    from: String,
    to: String,
    today: LocalDate,
    onDismiss: () -> Unit,
    onDelete: () -> Unit,
) {
    BottomSheet(open = open && t != null, onDismiss = onDismiss) {
        if (t == null) return@BottomSheet
        Column(Modifier.padding(horizontal = 16.dp).navigationBarsPadding().padding(bottom = 24.dp)) {
            Row(Modifier.padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Box(Modifier.size(52.dp).background(CupFinColors.Tonal, RoundedCornerShape(18.dp)), contentAlignment = Alignment.Center) {
                    PathIcon(Glyphs.Transfer, size = 24.dp)
                }
                Column(Modifier.weight(1f)) {
                    Text("Перевод", style = cupText(20, 800, lineHeight = 26, letterSpacingPx = -0.3f), maxLines = 1)
                    Text(
                        "$from → $to",
                        style = cupText(14, 600, lineHeight = 20),
                        color = CupFinColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                CircleButton(Glyphs.Trash, "Удалить перевод", onDelete, Modifier.offset(x = 3.dp), tint = CupFinColors.Destructive)
            }
            Text(
                buildAnnotatedString {
                    append(groupDigits(t.amount))
                    withStyle(SpanStyle(fontSize = 20.sp, letterSpacing = 0.em)) { append(" $currencySign") }
                },
                style = cupText(44, 800, lineHeight = 52, tabular = true).copy(letterSpacing = (-0.04).em),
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
        }
    }
}
