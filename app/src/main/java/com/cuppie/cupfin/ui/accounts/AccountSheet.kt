package com.cuppie.cupfin.ui.accounts

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.maxLength
import androidx.compose.foundation.text.input.placeCursorAtEnd
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.cuppie.cupfin.data.Account
import com.cuppie.cupfin.data.AccountIcons
import com.cuppie.cupfin.domain.currencySign
import com.cuppie.cupfin.ui.components.AmountField
import com.cuppie.cupfin.ui.components.CircleButton
import com.cuppie.cupfin.ui.components.PillButton
import com.cuppie.cupfin.ui.components.SheetLabel
import com.cuppie.cupfin.ui.components.SheetTitle
import com.cuppie.cupfin.ui.components.TextInput
import com.cuppie.cupfin.ui.components.Toggle
import com.cuppie.cupfin.ui.components.amount
import com.cuppie.cupfin.ui.layer.BottomSheet
import com.cuppie.cupfin.ui.theme.CupFinColors
import com.cuppie.cupfin.ui.theme.Glyphs
import com.cuppie.cupfin.ui.theme.PathIcon
import com.cuppie.cupfin.ui.theme.Springs
import com.cuppie.cupfin.ui.theme.cupText
import kotlinx.coroutines.android.awaitFrame

/** The account being edited or created in the account sheet (HANDOFF §10a). */
@Stable
class AccountDraft {
    var open by mutableStateOf(false)
        private set

    /** The account being edited; null while creating one. */
    var editing by mutableStateOf<Account?>(null)
        private set
    val name = TextFieldState()
    var icon by mutableStateOf("wallet")
    var main by mutableStateOf(false)

    /** Shown with two or more accounts, or when adding one. */
    var showMain by mutableStateOf(false)
        private set
    var canDelete by mutableStateOf(false)
        private set

    /** The balance when the sheet opened. */
    var current by mutableLongStateOf(0L)
        private set

    /** "Исправить" was confirmed: the balance is an input. */
    var fixing by mutableStateOf(false)
        private set
    val balance = TextFieldState()

    /** "Исправить баланс?" is up. */
    var confirmFix by mutableStateOf(false)

    /** Bumped when the balance field should take the focus. */
    var focusBalance by mutableStateOf(0)
        private set

    fun showNew() {
        editing = null
        name.clearText()
        icon = "wallet"
        main = false
        showMain = true
        canDelete = false
        current = 0
        fixing = false
        balance.clearText()
        open = true
    }

    fun showEdit(a: Account, balanceNow: Long, accounts: Int) {
        editing = a
        name.setTextAndPlaceCursorAtEnd(a.name)
        icon = a.icon
        main = a.main
        showMain = accounts > 1
        canDelete = accounts > 1
        current = balanceNow
        fixing = false
        balance.clearText()
        open = true
    }

    /** After "Исправить": the input starts on the current balance (never below 0), cursor at the end. */
    fun startFix() {
        confirmFix = false
        fixing = true
        balance.setTextAndPlaceCursorAtEnd(maxOf(0L, current).toString())
        focusBalance++
    }

    fun close() {
        open = false
    }

    val ready: Boolean get() = name.text.isNotBlank()

    /** The account to save: a correction moves the starting balance and adds no operation. */
    fun result(): Account {
        val n = name.text.toString().trim()
        val e = editing
        return if (e == null) {
            Account(0, n, icon, balance.amount(), main)
        } else {
            val start = if (fixing) e.start + balance.amount() - current else e.start
            e.copy(name = n, icon = icon, start = start, main = main)
        }
    }
}

private const val NAME_MAX = 24

/**
 * Счёт / Новый счёт (HANDOFF §10a): name with the icon beside it, a row of eight icons, the main-account
 * switch, the balance (the pencil corrects it after a warning; a new account takes a starting balance)
 * and Сохранить. The trash, for an existing account when there are two or more, starts the delete.
 */
@Composable
fun AccountSheet(draft: AccountDraft, onSave: (Account) -> Unit, onDelete: (Account) -> Unit) {
    val nameFocus = remember { FocusRequester() }
    val balanceFocus = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    LaunchedEffect(draft.open) {
        if (draft.open && draft.editing == null) {
            awaitFrame()
            runCatching { nameFocus.requestFocus() }
        }
    }
    LaunchedEffect(draft.focusBalance) {
        if (draft.focusBalance > 0) {
            awaitFrame()
            runCatching { balanceFocus.requestFocus() }
        }
    }
    fun save() {
        if (draft.ready) onSave(draft.result())
    }

    BottomSheet(open = draft.open, onDismiss = draft::close) {
        Column(Modifier.padding(horizontal = 16.dp).navigationBarsPadding().imePadding().padding(bottom = 24.dp)) {
            Row(Modifier.padding(top = 4.dp).fillMaxWidth().height(44.dp), verticalAlignment = Alignment.CenterVertically) {
                SheetTitle(if (draft.editing == null) "Новый счёт" else "Счёт", Modifier.weight(1f))
                val e = draft.editing
                if (e != null && draft.canDelete) {
                    CircleButton(Glyphs.Trash, "Удалить счёт", { onDelete(e) }, tint = CupFinColors.Destructive, iconSize = 22.dp)
                }
            }
            Row(
                Modifier
                    .padding(top = 12.dp)
                    .fillMaxWidth()
                    .height(56.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(CupFinColors.Tonal)
                    .padding(start = 8.dp, end = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(Modifier.size(40.dp).background(CupFinColors.Card, CircleShape), contentAlignment = Alignment.Center) {
                    PathIcon(AccountIcons[draft.icon], size = 20.dp, strokeWidth = 2.2f)
                }
                TextInput(
                    draft.name, "Название", "Название счёта", cupText(17, 700),
                    Modifier.weight(1f).focusRequester(nameFocus),
                    inputTransformation = InputTransformation.maxLength(NAME_MAX),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                    onKeyboardAction = { focusManager.clearFocus() },
                )
            }
            IconPicker(draft.icon) { draft.icon = it }
            if (draft.showMain) {
                Row(
                    Modifier
                        .padding(top = 10.dp)
                        .fillMaxWidth()
                        .heightIn(min = 60.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .background(CupFinColors.Tonal)
                        .padding(start = 18.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Основной счёт", style = cupText(16, 700))
                        Text("Выбран в новой операции", style = cupText(13, 600), color = CupFinColors.TextSecondary)
                    }
                    Toggle(draft.main, { draft.main = !draft.main }, label = "Основной счёт")
                }
            }
            val e = draft.editing
            SheetLabel(if (e == null) "Начальный баланс" else if (draft.fixing) "Новый баланс" else "Баланс")
            if (e != null && !draft.fixing) {
                Row(
                    Modifier.padding(top = 6.dp).fillMaxWidth().padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(Modifier.weight(1f)) {
                        Text(
                            signedDigits(draft.current),
                            style = cupText(32, 800, lineHeight = 40, letterSpacingPx = -1f, tabular = true),
                            color = if (draft.current < 0) CupFinColors.Destructive else CupFinColors.Accent,
                            modifier = Modifier.alignByBaseline(),
                        )
                        Text(" $currencySign", style = cupText(16, 700), modifier = Modifier.alignByBaseline())
                    }
                    CircleButton(
                        Glyphs.Pencil, "Исправить баланс", { draft.confirmFix = true },
                        container = CupFinColors.Tonal, iconSize = 20.dp,
                    )
                }
            } else {
                AmountField(
                    draft.balance, if (e == null) "Начальный баланс" else "Новый баланс", ::save,
                    Modifier.padding(top = 8.dp), Modifier.focusRequester(balanceFocus),
                )
            }
            PillButton(
                "Сохранить", ::save,
                Modifier.padding(top = 22.dp).fillMaxWidth().alpha(if (draft.ready) 1f else 0.35f),
                height = 52.dp, style = cupText(16, 700), enabled = draft.ready,
            )
        }
    }
}

/** Eight account icons in one row; the black highlight springs to the chosen one. */
@Composable
private fun IconPicker(selected: String, onPick: (String) -> Unit) {
    val keys = remember { AccountIcons.paths.keys.toList() }
    val index = keys.indexOf(selected).coerceAtLeast(0)
    val x = remember { Animatable(index.toFloat()) }
    val spring = Springs.spatialFast<Float>()
    LaunchedEffect(index) { x.animateTo(index.toFloat(), spring) }
    Row(
        Modifier
            .padding(top = 10.dp)
            .fillMaxWidth()
            .height(44.dp)
            .drawBehind {
                val gap = 6.dp.toPx()
                val w = (size.width - gap * 7) / 8
                drawRoundRect(
                    CupFinColors.Accent,
                    topLeft = Offset(x.value * (w + gap), 0f),
                    size = Size(w, size.height),
                    cornerRadius = CornerRadius(16.dp.toPx()),
                )
            }
            .selectableGroup()
            .semantics { contentDescription = "Значок счёта" },
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        keys.forEachIndexed { i, k ->
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(16.dp))
                    .selectable(selected = i == index, role = Role.RadioButton) { onPick(k) },
                contentAlignment = Alignment.Center,
            ) {
                PathIcon(AccountIcons[k], size = 20.dp, strokeWidth = 2.1f, tint = if (i == index) CupFinColors.OnAccent else CupFinColors.Accent)
            }
        }
    }
}
