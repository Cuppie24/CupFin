package com.cuppie.cupfin.ui.accounts

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.cuppie.cupfin.data.Account
import com.cuppie.cupfin.data.AccountIcons
import com.cuppie.cupfin.ui.layer.BackGesture
import com.cuppie.cupfin.ui.layer.Scrim
import com.cuppie.cupfin.ui.layer.castShadow
import com.cuppie.cupfin.ui.layer.consumeTaps
import com.cuppie.cupfin.ui.layer.rememberReveal
import com.cuppie.cupfin.ui.layer.shown
import com.cuppie.cupfin.ui.theme.CupFinColors
import com.cuppie.cupfin.ui.theme.PathIcon
import com.cuppie.cupfin.ui.theme.Springs
import com.cuppie.cupfin.ui.theme.cupText

/**
 * HANDOFF §10a / §11.3: the account pill of the add and subscription forms (172 × 48, grey like the
 * comment button): the account's icon and name. Shown only with two or more accounts.
 */
@Composable
fun AccountPicker(selected: Account, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .width(172.dp)
            .height(48.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(CupFinColors.Tonal)
            .clickable(role = Role.DropdownList, onClick = onOpen)
            .semantics { contentDescription = "Счёт: ${selected.name}" }
            .padding(start = 16.dp, end = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        PathIcon(AccountIcons[selected.icon], size = 18.dp, strokeWidth = 2.4f)
        Text(selected.name, style = cupText(15, 700), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/**
 * The picker's list: the form darkens to 40 % and a white card springs open just above the pill
 * ([anchor], in the overlay's own coordinates), from its bottom-right corner (scale 0.9 → 1 + fade).
 * A row or a tap outside closes it; back closes it first.
 */
@Composable
fun AccountPickerCard(
    open: Boolean,
    anchor: Rect?,
    accounts: List<Account>,
    balances: Map<Long, Long>,
    selectedId: Long,
    onDismiss: () -> Unit,
    onPick: (Account) -> Unit,
) {
    val reveal = rememberReveal(open, Springs.spatialFast())
    BackGesture(open, reveal.back, onDismiss)
    if (!reveal.shown(open) || anchor == null) return
    val shape = RoundedCornerShape(28.dp)
    Box(Modifier.fillMaxSize()) {
        Scrim({ 0.4f * reveal.fade.value.coerceIn(0f, 1f) }, if (open) onDismiss else null)
        Column(
            Modifier
                // Right edge on the pill's right edge, bottom 8 dp above its top.
                .layout { m, c ->
                    val p = m.measure(c.copy(minWidth = 0, minHeight = 0))
                    layout(c.maxWidth, c.maxHeight) {
                        p.place((anchor.right - p.width).toInt(), (anchor.top - 8.dp.toPx() - p.height).toInt())
                    }
                }
                .width(260.dp)
                .graphicsLayer {
                    val s = (0.9f + 0.1f * reveal.move.value) * (1f - 0.05f * reveal.back.value.coerceIn(0f, 1f))
                    scaleX = s
                    scaleY = s
                    alpha = reveal.fade.value.coerceIn(0f, 1f)
                    transformOrigin = TransformOrigin(1f, 1f)
                    castShadow(16.dp, shape)
                }
                .background(CupFinColors.Card, shape)
                .consumeTaps()
                .padding(6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            AccountRows(accounts, balances, selectedId, open, onPick)
        }
    }
}
