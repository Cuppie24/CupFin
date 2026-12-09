package com.cuppie.cupfin.ui.accounts

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.dp
import com.cuppie.cupfin.data.Account
import com.cuppie.cupfin.domain.currencySign
import com.cuppie.cupfin.domain.plural
import com.cuppie.cupfin.ui.components.DangerNote
import com.cuppie.cupfin.ui.components.HoldDeleteButton
import com.cuppie.cupfin.ui.components.SheetLabel
import com.cuppie.cupfin.ui.components.SheetTextButton
import com.cuppie.cupfin.ui.components.SheetTitle
import com.cuppie.cupfin.ui.layer.BottomSheet
import com.cuppie.cupfin.ui.theme.CupFinColors
import com.cuppie.cupfin.ui.theme.Springs
import com.cuppie.cupfin.ui.theme.cupText
import kotlin.math.roundToInt

/** The delete sheet's state. It always opens on the merge path. */
@Stable
class AccountDelete {
    var open by mutableStateOf(false)
        private set
    var account by mutableStateOf<Account?>(null)
        private set
    var target by mutableStateOf<Account?>(null)

    /** "Удалить навсегда" was tapped: the alert and the hold button replace the merge field. */
    var forever by mutableStateOf(false)
    var listOpen by mutableStateOf(false)
    var holding by mutableStateOf(false)

    /** "Перенести «…»?" is up. */
    var confirmMerge by mutableStateOf(false)

    fun show(a: Account, accounts: List<Account>) {
        account = a
        target = accounts.firstOrNull { it.id != a.id }
        forever = false
        listOpen = false
        holding = false
        open = true
    }

    fun close() {
        open = false
        listOpen = false
    }
}

fun operationsText(n: Int): String = "$n ${plural(n, "операция", "операции", "операций")}"

private const val HOLD_MS = 1600

/**
 * Удалить «…»?: the merge field ("Перенести операции и баланс в") with "Перенести и
 * удалить", and the small red "Удалить навсегда", which springs the field away for a red alert and a
 * hold-to-delete button (1.6 s; letting go early drains it).
 */
@Composable
fun DeleteAccountSheet(
    state: AccountDelete,
    accounts: List<Account>,
    balances: Map<Long, Long>,
    operations: Int,
    onDeleteForever: (Account) -> Unit,
) {
    val m = remember { Animatable(0f) }
    val spatial = Springs.spatial<Float>()
    LaunchedEffect(state.forever) { m.animateTo(if (state.forever) 1f else 0f, spatial) }
    LaunchedEffect(state.open) { if (state.open) m.snapTo(0f) }
    val dim = dimWhile(state.listOpen)

    BottomSheet(open = state.open, onDismiss = state::close, dragEnabled = !state.listOpen && !state.holding) {
        val a = state.account ?: return@BottomSheet
        val balance = balances[a.id] ?: a.start
        Column(
            Modifier
                .drawWithContent {
                    drawContent()
                    val d = dim()
                    if (d > 0f) drawRect(CupFinColors.Scrim, alpha = d)
                }
                .padding(horizontal = 16.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
        ) {
            SheetTitle("Удалить «${a.name}»?", Modifier.padding(top = 4.dp))
            Text(
                if (operations > 0) "${operationsText(operations)} · ${signedDigits(balance)} $currencySign" else "Операций нет",
                style = cupText(14, 600, lineHeight = 20, tabular = true),
                color = CupFinColors.TextSecondary,
                modifier = Modifier.padding(top = 2.dp).padding(horizontal = 4.dp),
            )
            // Merge: the label and the field fold away as the alert unfolds (one spring for both).
            Column(Modifier.foldBy { 1f - m.value }.graphicsLayer { alpha = (1f - 1.6f * m.value).coerceIn(0f, 1f) }) {
                SheetLabel("Перенести операции и баланс в", Modifier.padding(top = 4.dp))
                val t = state.target
                if (t != null) {
                    AccountDropdown(
                        caption = null,
                        selected = t,
                        accounts = accounts.filter { it.id != a.id },
                        balances = balances,
                        open = state.listOpen,
                        onOpen = { state.listOpen = true },
                        onDismiss = { state.listOpen = false },
                        onPick = {
                            state.target = it
                            state.listOpen = false
                        },
                        label = "Перенести в",
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }
            Box(Modifier.foldBy { m.value }.graphicsLayer { alpha = (1.6f * m.value - 0.6f).coerceIn(0f, 1f) }) {
                DangerNote(
                    (if (operations > 0) "Операции счёта ($operations) пропадут из истории и статистики. " else "") +
                        "Его баланс исчезнет из общего. Отменить нельзя.",
                    modifier = Modifier.padding(top = 12.dp),
                )
            }
            HoldDeleteButton(
                forever = state.forever,
                mode = { m.value },
                mergeLabel = "Перенести и удалить",
                onMerge = { state.confirmMerge = true },
                holdMs = HOLD_MS,
                description = "Удерживайте, чтобы удалить счёт навсегда",
                onHold = { state.holding = it },
                onDone = { onDeleteForever(a) },
                modifier = Modifier.padding(top = 20.dp),
            )
            SheetTextButton(
                if (state.forever) "Отмена" else "Удалить навсегда",
                color = if (state.forever) CupFinColors.TextSecondary else CupFinColors.Destructive,
                onClick = { state.forever = !state.forever },
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }
}

/** Lays the content out at [fraction] of its height (clipped), for the fold between the two modes. */
private fun Modifier.foldBy(fraction: () -> Float): Modifier = clipToBounds().layout { measurable, constraints ->
    val p = measurable.measure(constraints)
    val h = (p.height * fraction().coerceIn(0f, 1f)).roundToInt()
    layout(p.width, h) { p.place(0, 0) }
}

}
