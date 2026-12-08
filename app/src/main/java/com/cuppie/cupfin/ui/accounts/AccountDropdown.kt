package com.cuppie.cupfin.ui.accounts

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.cuppie.cupfin.data.Account
import com.cuppie.cupfin.data.AccountIcons
import com.cuppie.cupfin.ui.layer.castShadow
import com.cuppie.cupfin.ui.layer.rememberReveal
import com.cuppie.cupfin.ui.layer.shown
import com.cuppie.cupfin.ui.theme.CupFinColors
import com.cuppie.cupfin.ui.theme.Glyphs
import com.cuppie.cupfin.ui.theme.PathIcon
import com.cuppie.cupfin.ui.theme.Springs
import com.cuppie.cupfin.ui.theme.cupText

/** Room around the list inside its popup window, so the shadow is not cut off at the window edge. */
private val SHADOW_ROOM = 24.dp

/**
 * HANDOFF §10a: the grey account field of the transfer and delete sheets: icon disc, optional caption
 * ("Откуда"), name, balance and a chevron that turns over while the list is open. A tap opens a white
 * list of [accounts] under the field, or above it when there is no room below; the selected one is black.
 */
@Composable
fun AccountDropdown(
    caption: String?,
    selected: Account,
    accounts: List<Account>,
    balances: Map<Long, Long>,
    open: Boolean,
    onOpen: () -> Unit,
    onDismiss: () -> Unit,
    onPick: (Account) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
) {
    val turn by animateFloatAsState(if (open) 180f else 0f, Springs.spatialFast(), label = "chevron")
    var width by remember { mutableIntStateOf(0) }
    Box(modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(60.dp)
                .onSizeChanged { width = it.width }
                .clip(RoundedCornerShape(30.dp))
                .background(CupFinColors.Tonal)
                .clickable(role = Role.DropdownList, onClick = onOpen)
                .semantics { contentDescription = "$label: ${selected.name}" }
                .padding(start = 10.dp, end = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(Modifier.size(40.dp).background(CupFinColors.Card, CircleShape), contentAlignment = Alignment.Center) {
                PathIcon(AccountIcons[selected.icon], size = 20.dp, strokeWidth = 2.2f)
            }
            Column(Modifier.weight(1f)) {
                if (caption != null) Text(caption, style = cupText(12, 700, lineHeight = 16), color = CupFinColors.TextSecondary)
                Text(selected.name, style = cupText(16, 700, lineHeight = 22), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text(
                signedDigits(balances[selected.id] ?: selected.start),
                style = cupText(14, 600, tabular = true),
                color = CupFinColors.TextSecondary,
            )
            PathIcon(Glyphs.ChevronDown, size = 14.dp, strokeWidth = 2.8f, modifier = Modifier.graphicsLayer { rotationZ = turn })
        }
        AccountList(open, accounts, balances, selected.id, width, onDismiss, onPick)
    }
}

/** The list under (or over) its field; it stays composed while it springs closed. */
@Composable
private fun AccountList(
    open: Boolean,
    accounts: List<Account>,
    balances: Map<Long, Long>,
    selectedId: Long,
    widthPx: Int,
    onDismiss: () -> Unit,
    onPick: (Account) -> Unit,
) {
    val reveal = rememberReveal(open, Springs.spatialFast())
    if (!reveal.shown(open)) return
    val density = LocalDensity.current
    val room = with(density) { SHADOW_ROOM.roundToPx() }
    val gap = with(density) { 8.dp.roundToPx() }
    // HANDOFF §10a: up when the list (54 per account + padding) does not fit below.
    val listHeight = with(density) { (accounts.size * 54 + 12 + 16).dp.roundToPx() }
    var up by remember { mutableIntStateOf(0) }
    val provider = remember(room, gap, listHeight) {
        object : PopupPositionProvider {
            override fun calculatePosition(anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection, popupContentSize: IntSize): IntOffset {
                val flip = windowSize.height - anchorBounds.bottom < listHeight
                up = if (flip) 1 else 0
                val y = if (flip) anchorBounds.top - gap - popupContentSize.height + room else anchorBounds.bottom + gap - room
                return IntOffset(anchorBounds.left - room, y)
            }
        }
    }
    Popup(popupPositionProvider = provider, onDismissRequest = onDismiss, properties = PopupProperties(focusable = open)) {
        Column(
            Modifier
                .padding(SHADOW_ROOM)
                .width(with(density) { widthPx.toDp() })
                .graphicsLayer {
                    val m = reveal.move.value
                    val s = 0.92f + 0.08f * m
                    scaleX = s
                    scaleY = s
                    alpha = reveal.fade.value.coerceIn(0f, 1f)
                    transformOrigin = TransformOrigin(0.5f, if (up == 1) 1f else 0f)
                    castShadow(16.dp, RoundedCornerShape(28.dp))
                }
                .background(CupFinColors.Card)
                .padding(6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            AccountRows(accounts, balances, selectedId, open, onPick)
        }
    }
}

/** The rows of an account list: icon, name, balance; the selected one is black. */
@Composable
fun AccountRows(accounts: List<Account>, balances: Map<Long, Long>, selectedId: Long, enabled: Boolean, onPick: (Account) -> Unit) {
    accounts.forEach { a ->
        val on = a.id == selectedId
        val ink = if (on) CupFinColors.OnAccent else CupFinColors.Accent
        Row(
            Modifier
                .fillMaxWidth()
                .height(52.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(if (on) CupFinColors.Accent else CupFinColors.Card)
                .clickable(enabled = enabled, role = Role.Button) { onPick(a) }
                .padding(start = 12.dp, end = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PathIcon(AccountIcons[a.icon], size = 20.dp, strokeWidth = 2.2f, tint = ink)
            Text(a.name, style = cupText(16, 700), color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Text(
                signedDigits(balances[a.id] ?: a.start),
                style = cupText(13, 600, tabular = true),
                color = ink.copy(alpha = 0.7f),
            )
        }
    }
}

/** Dims a sheet's content while one of its lists is open (HANDOFF §10a: scrim 0.3 over the sheet). */
@Composable
fun dimWhile(open: Boolean): () -> Float {
    val a by animateFloatAsState(if (open) 0.3f else 0f, Springs.effects(), label = "sheetDim")
    return { a }
}

