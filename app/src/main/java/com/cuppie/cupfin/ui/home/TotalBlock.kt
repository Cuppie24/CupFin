package com.cuppie.cupfin.ui.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
 * then this month's money out and in as one split bar with its two labels. A tap on the black side
 * or "Расходы" opens История filtered to expenses, on the green side or "Доходы" to income.
 */
@Composable
fun BalanceBlock(
    balance: Long,
    accounts: String,
    out: Long,
    inc: Long,
    caption: String,
    onOpenDir: (DirFilter) -> Unit,
    onOpenAccounts: () -> Unit,
) {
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
        MoneyFlow(out, inc, onOpenDir)
    }
}

/**
 * The bar and its two labels, one tap area: on the bar the side under the finger decides, on the
 * labels the half. For TalkBack the two labels are the buttons; the bar itself is decoration.
 */
@Composable
private fun MoneyFlow(out: Long, inc: Long, onOpenDir: (DirFilter) -> Unit) {
    // The bar's share lives here so a tap can tell which side is under the finger mid-animation.
    var settled by rememberSaveable { mutableFloatStateOf(0.5f) }
    val share = remember { Animatable(settled) }
    val outText = "Расходы ${shortSum(out)}"
    val incText = "Доходы ${shortSum(inc)}"
    Column(
        Modifier
            .fillMaxWidth()
            .pointerInput(out, inc) {
                detectTapGestures { p ->
                    val barH = 20.dp.toPx()
                    val w = size.width.toFloat()
                    val split = when {
                        p.y > barH + 3.dp.toPx() -> w / 2f
                        out + inc <= 0L -> w / 2f
                        out <= 0L -> 0f
                        inc <= 0L -> w
                        else -> (w * share.value).coerceIn(barH, w - barH - 3.dp.toPx())
                    }
                    onOpenDir(if (p.x < split) DirFilter.Out else DirFilter.In)
                }
            },
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        MoneyBar(out, inc, share, { settled = it }, Modifier.clearAndSetSemantics { })
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                outText,
                style = cupText(14, 800, tabular = true),
                color = CupFinColors.Accent,
                modifier = Modifier.clearAndSetSemantics {
                    contentDescription = "$outText, открыть в истории"
                    role = Role.Button
                    onClick { onOpenDir(DirFilter.Out); true }
                },
            )
            Text(
                incText,
                style = cupText(14, 800, tabular = true),
                color = CupFinColors.Income,
                modifier = Modifier.clearAndSetSemantics {
                    contentDescription = "$incText, открыть в истории"
                    role = Role.Button
                    onClick { onOpenDir(DirFilter.In); true }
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
private fun MoneyBar(out: Long, income: Long, f: Animatable<Float, AnimationVector1D>, onSettled: (Float) -> Unit, modifier: Modifier = Modifier) {
    val sum = out + income
    val share = if (sum > 0) out.toFloat() / sum else 0.5f
    val spec = Springs.spatial<Float>()
    LaunchedEffect(share) {
        f.animateTo(share, spec)
        onSettled(share)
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
