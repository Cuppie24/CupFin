package com.cuppie.cupfin.ui.accounts

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cuppie.cupfin.data.Account
import com.cuppie.cupfin.data.AccountIcons
import com.cuppie.cupfin.domain.currencySign
import com.cuppie.cupfin.domain.groupDigits
import com.cuppie.cupfin.domain.visibleBalance
import com.cuppie.cupfin.ui.components.CircleButton
import com.cuppie.cupfin.ui.AppViewModel
import com.cuppie.cupfin.ui.shell.pagePadding
import com.cuppie.cupfin.ui.theme.CupFinColors
import com.cuppie.cupfin.ui.theme.Glyphs
import com.cuppie.cupfin.ui.theme.PathIcon
import com.cuppie.cupfin.ui.theme.Springs
import com.cuppie.cupfin.ui.theme.cupText

/** "1 240 000", or "−35 000" for a negative balance. */
fun signedDigits(v: Long): String = if (v < 0) "−" + groupDigits(-v) else groupDigits(v)

/**
 * Счета: the total of the accounts that are not hidden, the accounts with their balances (tap one to
 * edit it, the eye hides or shows it), "Добавить счёт", and with two or more accounts "Перевести между счетами".
 */
@Composable
fun AccountsScreen(vm: AppViewModel, list: LazyListState, onOpen: (Account?) -> Unit, onTransfer: () -> Unit) {
    val accounts by vm.store.accounts.collectAsStateWithLifecycle()
    val balances by vm.balances.collectAsStateWithLifecycle()
    val total = visibleBalance(accounts, balances)
    val many = accounts.size > 1

    LazyColumn(Modifier.fillMaxSize(), state = list, contentPadding = pagePadding()) {
        // This page has no period, so its title sits where the shared header shows the period pill.
        item(key = "header") {
            Box(Modifier.height(48.dp).padding(horizontal = 4.dp), contentAlignment = Alignment.CenterStart) {
                Text("Счета", style = cupText(28, 800, letterSpacingPx = -0.6f))
            }
        }
        item(key = "summary") {
            Column(
                Modifier
                    .padding(top = 16.dp, bottom = 12.dp)
                    .fillMaxWidth()
                    .background(CupFinColors.Accent, RoundedCornerShape(28.dp))
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val soft = CupFinColors.OnAccent.copy(alpha = 0.9f)
                Text("Всего на счетах", style = cupText(14, 600), color = soft)
                // A negative total is red, in the red that reads on the black card.
                val minus = total < 0
                Row {
                    Text(
                        signedDigits(total),
                        style = cupText(36, 800, lineHeight = 40, letterSpacingPx = -1f, tabular = true),
                        color = if (minus) CupFinColors.OnAccentRed else CupFinColors.OnAccent,
                        modifier = Modifier.alignByBaseline(),
                    )
                    Text(" $currencySign", style = cupText(16, 700), color = if (minus) CupFinColors.OnAccentRed else soft, modifier = Modifier.alignByBaseline())
                }
            }
        }
        item(key = "accounts") {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(CupFinColors.Card)) {
                accounts.forEach { a -> AccountRow(a, balances[a.id] ?: a.start, showMain = many, onEye = { vm.toggleHidden(a) }) { onOpen(a) } }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(60.dp)
                        .clickable(role = Role.Button) { onOpen(null) }
                        .padding(horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                        PathIcon(Glyphs.Plus, size = 20.dp, strokeWidth = 2.6f, tint = CupFinColors.TextSecondary)
                    }
                    Text("Добавить счёт", style = cupText(15, 700), color = CupFinColors.TextSecondary)
                }
            }
        }
        if (many) item(key = "transfer") {
            Row(
                Modifier
                    .padding(top = 12.dp)
                    .fillMaxWidth()
                    .height(60.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(CupFinColors.Card)
                    .clickable(role = Role.Button, onClick = onTransfer)
                    .padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                IconTile(Glyphs.Transfer)
                Text("Перевести между счетами", style = cupText(16, 700))
            }
        }
    }
}

/** 40 dp grey rounded square with a 20 dp icon. */
@Composable
fun IconTile(glyph: String, modifier: Modifier = Modifier) {
    Box(modifier.size(40.dp).background(CupFinColors.Tonal, RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
        PathIcon(glyph, size = 20.dp, strokeWidth = 2.2f)
    }
}

/**
 * One account: the row opens it; the eye beside it hides it (the row fades to 45 %, "Скрыт" under the
 * name) or shows it again. Fade and eye colour move on the effects spring.
 */
@Composable
private fun AccountRow(a: Account, balance: Long, showMain: Boolean, onEye: () -> Unit, onClick: () -> Unit) {
    val main = showMain && a.main
    val sub = listOfNotNull("Основной".takeIf { main }, "Скрыт".takeIf { a.hidden }).joinToString(" · ")
    val fade = animateFloatAsState(if (a.hidden) 0.45f else 1f, Springs.effects(), label = "accountFade")
    val eye by animateColorAsState(if (a.hidden) CupFinColors.TextTertiary else CupFinColors.TextSecondary, Springs.effects(), label = "accountEye")
    Row(Modifier.fillMaxWidth().padding(end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(
            Modifier
                .weight(1f)
                .heightIn(min = 72.dp)
                .clickable(role = Role.Button, onClick = onClick)
                .semantics {
                    contentDescription = "${a.name}: ${signedDigits(balance)} $currencySign" + (if (main) ", основной" else "") + if (a.hidden) ", скрыт" else ""
                }
                .graphicsLayer { alpha = fade.value }
                .padding(start = 18.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            IconTile(AccountIcons[a.icon])
            Column(Modifier.weight(1f)) {
                Text(a.name, style = cupText(16, 700), maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (sub.isNotEmpty()) Text(sub, style = cupText(13, 600, lineHeight = 18), color = CupFinColors.TextSecondary)
            }
            Text(
                signedDigits(balance),
                style = cupText(16, 800, tabular = true),
                color = if (balance < 0) CupFinColors.Destructive else CupFinColors.Accent,
            )
        }
        CircleButton(
            if (a.hidden) Glyphs.EyeOff else Glyphs.Eye,
            (if (a.hidden) "Показать счёт " else "Скрыть счёт ") + a.name,
            onEye,
            tint = eye,
            iconSize = 20.dp,
        )
    }
}
