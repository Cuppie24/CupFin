package com.cuppie.cupfin.ui.home

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.animation.animateColorAsState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.unit.dp
import com.cuppie.cupfin.data.Account
import com.cuppie.cupfin.domain.DirFilter
import com.cuppie.cupfin.domain.MINUS
import com.cuppie.cupfin.domain.plural
import com.cuppie.cupfin.domain.currencySign
import com.cuppie.cupfin.domain.groupDigits
import com.cuppie.cupfin.domain.headline
import com.cuppie.cupfin.domain.shortSum
import com.cuppie.cupfin.ui.theme.CupFinColors
import com.cuppie.cupfin.ui.theme.Glyphs
import com.cuppie.cupfin.ui.theme.PathIcon
import com.cuppie.cupfin.ui.theme.Springs
import com.cuppie.cupfin.ui.theme.cupText
import java.time.LocalDate
import kotlin.math.abs

/** "2 счёта · 1 скрыт": the accounts the balance counts, and how many are hidden (if any). */
fun accountsCaption(accounts: List<Account>): String {
    val hidden = accounts.count { it.hidden }
    val shown = accounts.size - hidden
    return "$shown ${plural(shown, "счёт", "счёта", "счетов")}" + if (hidden > 0) " · $hidden ${plural(hidden, "скрыт", "скрыто", "скрыто")}" else ""
}

/**
 * "Баланс · 2 счёта ›" and the counting sum of the accounts that are not hidden (a tap opens Счета),
 * then this month's money out and in as one split bar with its two labels. A tap on either half or
 * its label opens История with that direction only ([onOpenDirection]).
 */
@Composable
fun BalanceBlock(balance: Long, accounts: String, out: Long, inc: Long, caption: String, onOpenAccounts: () -> Unit, onOpenDirection: (DirFilter) -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 28.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        val aria = "Баланс ${groupDigits(balance)} $currencySign, ${accounts.replace(" · ", ", ")}, открыть счета"
        Column(
            Modifier
                .clickable(interactionSource = null, indication = null, onClick = onOpenAccounts)
                .clearAndSetSemantics {
                    contentDescription = aria
                    role = Role.Button
                    onClick { onOpenAccounts(); true }
                },
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Баланс · $accounts", style = cupText(15, 700), color = CupFinColors.TextSecondary)
                PathIcon(Glyphs.ChevronRight, size = 14.dp, strokeWidth = 2.8f, tint = CupFinColors.TextSecondary)
            }
            CountingTotal(balance)
        }
        Text(
            caption,
            style = cupText(13, 700),
            color = CupFinColors.TextSecondary,
            modifier = Modifier.padding(top = 10.dp),
        )
        // A tap on the bar opens the half under the finger; each label opens its own side.
        val open by rememberUpdatedState(onOpenDirection)
        val outShare by rememberUpdatedState(
            when {
                out + inc <= 0L -> 0.5f
                out <= 0L -> 0f
                inc <= 0L -> 1f
                else -> out.toFloat() / (out + inc)
            },
        )
        val outLabel = "Расходы ${shortSum(out)}"
        val inLabel = "Доходы ${shortSum(inc)}"
        MoneyBar(
            out, inc,
            Modifier.pointerInput(Unit) {
                detectTapGestures { p -> open(if (p.x < size.width * outShare) DirFilter.Out else DirFilter.In) }
            },
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                outLabel, style = cupText(14, 800, tabular = true), color = CupFinColors.Accent,
                modifier = Modifier.clickable(interactionSource = null, indication = null) { open(DirFilter.Out) }.clearAndSetSemantics {
                    contentDescription = "$outLabel, открыть в истории"
                    role = Role.Button
                    onClick { open(DirFilter.Out); true }
                },
            )
            Text(
                inLabel, style = cupText(14, 800, tabular = true), color = CupFinColors.Income,
                modifier = Modifier.clickable(interactionSource = null, indication = null) { open(DirFilter.In) }.clearAndSetSemantics {
                    contentDescription = "$inLabel, открыть в истории"
                    role = Role.Button
                    onClick { open(DirFilter.In); true }
                },
            )
        }
    }
}

/**
 * The number counts on a slow effects spring: on a spatial spring it would overshoot and come
 * back. Only this row recomposes while it counts. A negative balance gets a "−" and
 * turns red, the colour changing on the effects spring.
 */
@Composable
private fun CountingTotal(target: Long) {
    // Counts from 0 on first show and from the old value on change, but not again on a tab switch.
    var settled by rememberSaveable { mutableFloatStateOf(0f) }
    val value = remember { Animatable(settled) }
    val spec = Springs.effectsSlow<Float>()
    LaunchedEffect(target) {
        value.animateTo(target.toFloat(), spec)
        settled = target.toFloat()
    }
    val h = headline(abs(value.value.toDouble()), abs(target))
    val color by animateColorAsState(if (target < 0) CupFinColors.Destructive else CupFinColors.Accent, Springs.effects(), label = "balance")
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            (if (target < 0) MINUS.toString() else "") + h.number,
            style = cupText(84, 800, lineHeight = 84, letterSpacingPx = -4f, tabular = true),
            color = color,
            modifier = Modifier.alignByBaseline(),
        )
        Text(h.unit, style = cupText(22, 800), color = color, modifier = Modifier.alignByBaseline())
    }
}

/**
 * 20 dp bar: expenses (black) on the left, income (green) on the right, by their shares, 3 dp apart.
 * Neither side gets thinner than a 20 dp circle; a side that is zero goes away with the gap; with no
 * money either way both halves are grey. The share moves on the default spatial spring, drawn only.
 */
@Composable
private fun MoneyBar(out: Long, income: Long, modifier: Modifier = Modifier) {
    val sum = out + income
    val share = if (sum > 0) out.toFloat() / sum else 0.5f
    var settled by rememberSaveable { mutableFloatStateOf(0.5f) }
    val f = remember { Animatable(settled) }
    val spec = Springs.spatial<Float>()
    LaunchedEffect(share) {
        f.animateTo(share, spec)
        settled = share
    }
    Spacer(
        modifier
            .fillMaxWidth()
            .height(20.dp)
            .drawBehind {
                val w = size.width
                val h = size.height
                val r = CornerRadius(h / 2f)
                val gap = 3.dp.toPx()
                when {
                    sum <= 0L -> {
                        val half = (w - gap) / 2f
                        drawRoundRect(CupFinColors.TrackStrong, size = Size(half, h), cornerRadius = r)
                        drawRoundRect(CupFinColors.TrackStrong, Offset(half + gap, 0f), Size(w - half - gap, h), r)
                    }
                    out <= 0L -> drawRoundRect(CupFinColors.Income, cornerRadius = r)
                    income <= 0L -> drawRoundRect(CupFinColors.Accent, cornerRadius = r)
                    else -> {
                        val left = (w * f.value).coerceIn(h, w - h - gap)
                        drawRoundRect(CupFinColors.Accent, size = Size(left, h), cornerRadius = r)
                        drawRoundRect(CupFinColors.Income, Offset(left + gap, 0f), Size(w - left - gap, h), r)
                    }
                }
            },
    )
}
