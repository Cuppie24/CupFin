package com.cuppie.cupfin.ui.accounts

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.cuppie.cupfin.data.Account
import com.cuppie.cupfin.domain.currencySign
import com.cuppie.cupfin.domain.plural
import com.cuppie.cupfin.ui.components.SheetLabel
import com.cuppie.cupfin.ui.components.SheetTitle
import com.cuppie.cupfin.ui.layer.BottomSheet
import com.cuppie.cupfin.ui.theme.CupFinColors
import com.cuppie.cupfin.ui.theme.Glyphs
import com.cuppie.cupfin.ui.theme.PathIcon
import com.cuppie.cupfin.ui.theme.Springs
import com.cuppie.cupfin.ui.theme.cupText
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** The delete sheet's state (HANDOFF §10a). It always opens on the merge path. */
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
 * Удалить «…»? (HANDOFF §10a): the merge field ("Перенести операции и баланс в") with "Перенести и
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
                Row(
                    Modifier
                        .padding(top = 12.dp)
                        .fillMaxWidth()
                        .background(CupFinColors.WarnBg, RoundedCornerShape(20.dp))
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    PathIcon(Glyphs.Warning, size = 22.dp, strokeWidth = 2.2f, tint = CupFinColors.Destructive)
                    Text(
                        (if (operations > 0) "Операции счёта ($operations) пропадут из истории и статистики. " else "") +
                            "Его баланс исчезнет из общего. Отменить нельзя.",
                        style = cupText(14, 600, lineHeight = 20),
                        color = CupFinColors.WarnInk,
                    )
                }
            }
            DeleteButton(
                forever = state.forever,
                mode = { m.value },
                onMerge = { state.confirmMerge = true },
                onHold = { state.holding = it },
                onDone = { onDeleteForever(a) },
                modifier = Modifier.padding(top = 20.dp),
            )
            Box(Modifier.padding(top = 8.dp).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(
                    if (state.forever) "Отмена" else "Удалить навсегда",
                    style = cupText(15, 700),
                    color = if (state.forever) CupFinColors.TextSecondary else CupFinColors.Destructive,
                    modifier = Modifier
                        .height(44.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .clickable(role = Role.Button) { state.forever = !state.forever }
                        .padding(horizontal = 16.dp)
                        .wrapCenter(),
                )
            }
        }
    }
}

/** Lays the content out at [fraction] of its height (clipped), for the fold between the two modes. */
private fun Modifier.foldBy(fraction: () -> Float): Modifier = clipToBounds().layout { measurable, constraints ->
    val p = measurable.measure(constraints)
    val h = (p.height * fraction().coerceIn(0f, 1f)).roundToInt()
    layout(p.width, h) { p.place(0, 0) }
}

/** Centres a single line of text vertically inside its fixed height. */
private fun Modifier.wrapCenter(): Modifier = layout { measurable, constraints ->
    val p = measurable.measure(constraints.copy(minHeight = 0))
    val h = constraints.maxHeight.takeIf { it != Int.MAX_VALUE } ?: p.height
    layout(p.width, h) { p.place(0, (h - p.height) / 2) }
}

/**
 * Black "Перенести и удалить" in merge mode; in delete mode a pale red "Удерживайте, чтобы удалить"
 * that fills with red left to right while held and deletes when full.
 */
@Composable
private fun DeleteButton(
    forever: Boolean,
    mode: () -> Float,
    onMerge: () -> Unit,
    onHold: (Boolean) -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val fill = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    var held by remember { mutableStateOf(false) }
    val press by animateFloatAsState(if (held) 0.97f else 1f, Springs.spatialFast(), label = "holdScale")
    val done by rememberUpdatedState(onDone)
    val drain = Springs.spatialFast<Float>()
    LaunchedEffect(forever) { if (!forever) fill.snapTo(0f) }
    val shape = RoundedCornerShape(26.dp)
    Box(
        modifier
            .fillMaxWidth()
            .height(52.dp)
            .graphicsLayer {
                scaleX = press
                scaleY = press
            }
            .clip(shape)
            .drawBehind {
                val k = mode().coerceIn(0f, 1f)
                drawRect(lerp(CupFinColors.Accent, CupFinColors.HoldBg, k))
                val f = fill.value
                if (f > 0f) drawRect(CupFinColors.Destructive, size = Size(size.width * f, size.height))
            }
            .then(
                if (forever) {
                    Modifier
                        .pointerInput(Unit) {
                            detectTapGestures(onPress = {
                                held = true
                                onHold(true)
                                var job: Job? = null
                                job = scope.launch {
                                    fill.animateTo(1f, tween((HOLD_MS * (1f - fill.value)).roundToInt(), easing = LinearEasing))
                                    done()
                                }
                                tryAwaitRelease()
                                held = false
                                onHold(false)
                                if (fill.value < 1f) {
                                    job.cancel()
                                    scope.launch { fill.animateTo(0f, drain) }
                                }
                            })
                        }
                        .semantics {
                            role = Role.Button
                            contentDescription = "Удерживайте, чтобы удалить счёт навсегда"
                            onClick { done(); true }
                        }
                } else {
                    Modifier.clickable(role = Role.Button, onClick = onMerge)
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (forever) {
            val light = fill.value > 0.45f
            Text(
                if (held) "Не отпускайте…" else "Удерживайте, чтобы удалить",
                style = cupText(16, 700),
                color = if (light) CupFinColors.OnAccent else CupFinColors.WarnInk,
                modifier = Modifier.graphicsLayer { alpha = mode().coerceIn(0f, 1f) },
            )
        } else {
            Text(
                "Перенести и удалить",
                style = cupText(16, 700),
                color = CupFinColors.OnAccent,
                modifier = Modifier.graphicsLayer { alpha = (1f - mode()).coerceIn(0f, 1f) },
            )
        }
    }
}
