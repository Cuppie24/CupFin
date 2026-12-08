package com.cuppie.cupfin.ui.accounts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import com.cuppie.cupfin.data.Account
import com.cuppie.cupfin.ui.components.AmountField
import com.cuppie.cupfin.ui.components.PillButton
import com.cuppie.cupfin.ui.components.SheetLabel
import com.cuppie.cupfin.ui.components.SheetTitle
import com.cuppie.cupfin.ui.components.amount
import com.cuppie.cupfin.ui.layer.BottomSheet
import com.cuppie.cupfin.ui.theme.CupFinColors
import com.cuppie.cupfin.ui.theme.cupText
import kotlinx.coroutines.android.awaitFrame

/** Which of the two transfer fields has its list open. */
enum class TransferList { None, From, To }

/** Перевод (HANDOFF §10a): from the main account to the first other one, then the amount. */
@Stable
class TransferDraft {
    var open by mutableStateOf(false)
        private set
    var from by mutableLongStateOf(0L)
    var to by mutableLongStateOf(0L)
    var list by mutableStateOf(TransferList.None)
    val amount = TextFieldState()

    fun show(accounts: List<Account>) {
        val main = accounts.firstOrNull { it.main } ?: accounts.first()
        from = main.id
        to = accounts.first { it.id != main.id }.id
        list = TransferList.None
        amount.clearText()
        open = true
    }

    fun close() {
        open = false
        list = TransferList.None
    }

    /** Picking the account already in the other field swaps the two. */
    fun pick(field: TransferList, id: Long) {
        if (field == TransferList.From) {
            if (id == to) to = from
            from = id
        } else {
            if (id == from) from = to
            to = id
        }
        list = TransferList.None
    }

    val ready: Boolean get() = amount.amount() > 0 && from != to
}

/** Откуда and Куда as account dropdowns, Сумма with the keyboard up at once, and Перевести. */
@Composable
fun TransferSheet(draft: TransferDraft, accounts: List<Account>, balances: Map<Long, Long>, onTransfer: (from: Long, to: Long, amount: Long) -> Unit) {
    val focus = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    LaunchedEffect(draft.open) {
        if (draft.open) {
            awaitFrame()
            runCatching { focus.requestFocus() }
        }
    }
    // The keyboard goes down while a list is open, so the list has the room it measured.
    LaunchedEffect(draft.list) { if (draft.list != TransferList.None) focusManager.clearFocus() }
    val dim = dimWhile(draft.list != TransferList.None)
    fun send() {
        if (draft.ready) onTransfer(draft.from, draft.to, draft.amount.amount())
    }

    BottomSheet(open = draft.open, onDismiss = draft::close, dragEnabled = draft.list == TransferList.None) {
        if (accounts.size < 2) return@BottomSheet
        val from = accounts.firstOrNull { it.id == draft.from } ?: accounts.first()
        val to = accounts.firstOrNull { it.id == draft.to } ?: accounts.last()
        Column(
            Modifier
                .drawWithContent {
                    drawContent()
                    val d = dim()
                    if (d > 0f) drawRect(CupFinColors.Scrim, alpha = d)
                }
                .padding(horizontal = 16.dp)
                .navigationBarsPadding()
                .imePadding()
                .padding(bottom = 24.dp),
        ) {
            SheetTitle("Перевод", Modifier.padding(top = 4.dp))
            Column(Modifier.padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AccountDropdown(
                    caption = "Откуда", selected = from, accounts = accounts, balances = balances,
                    open = draft.list == TransferList.From,
                    onOpen = { draft.list = TransferList.From },
                    onDismiss = { draft.list = TransferList.None },
                    onPick = { draft.pick(TransferList.From, it.id) },
                    label = "Откуда",
                )
                AccountDropdown(
                    caption = "Куда", selected = to, accounts = accounts, balances = balances,
                    open = draft.list == TransferList.To,
                    onOpen = { draft.list = TransferList.To },
                    onDismiss = { draft.list = TransferList.None },
                    onPick = { draft.pick(TransferList.To, it.id) },
                    label = "Куда",
                )
            }
            SheetLabel("Сумма")
            AmountField(draft.amount, "Сумма перевода", ::send, Modifier.padding(top = 8.dp), Modifier.focusRequester(focus))
            PillButton(
                "Перевести", ::send,
                Modifier.padding(top = 22.dp).fillMaxWidth().alpha(if (draft.ready) 1f else 0.35f),
                height = 52.dp, style = cupText(16, 700), enabled = draft.ready,
            )
        }
    }
}
