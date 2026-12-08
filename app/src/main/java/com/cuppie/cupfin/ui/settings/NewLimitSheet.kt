package com.cuppie.cupfin.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.insert
import androidx.compose.foundation.text.input.maxLength
import androidx.compose.foundation.text.input.then
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.cuppie.cupfin.data.Categories
import com.cuppie.cupfin.data.Category
import com.cuppie.cupfin.data.Limit
import com.cuppie.cupfin.domain.currencySign
import com.cuppie.cupfin.ui.components.PillButton
import com.cuppie.cupfin.ui.components.TextInput
import com.cuppie.cupfin.ui.components.tint
import com.cuppie.cupfin.ui.layer.BottomSheet
import com.cuppie.cupfin.ui.theme.CupFinColors
import com.cuppie.cupfin.ui.theme.PathIcon
import com.cuppie.cupfin.ui.theme.cupText
import kotlinx.coroutines.android.awaitFrame

/** The "Новый лимит" draft (HANDOFF §12): an expense category without a limit and an amount. */
@Stable
class NewLimit {
    var open by mutableStateOf(false)
        private set
    var category by mutableStateOf<String?>(null)
    val amount = TextFieldState()

    /** Opens on the first category that has no limit yet, with an empty amount. */
    fun show(free: List<Category>) {
        category = free.firstOrNull()?.id
        amount.clearText()
        open = true
    }

    fun close() {
        open = false
    }

    val value: Long get() = amount.text.toString().toLongOrNull() ?: 0L
}

/** Digits only, at most 12 of them. */
private val digitsOnly = InputTransformation.maxLength(12).then {
    if (asCharSequence().any { !it.isDigit() }) revertAllChanges()
}

/** Shows "1500000" as "1 500 000" without changing what is stored. */
private val groupedDigits = OutputTransformation {
    var i = length - 3
    while (i > 0) {
        insert(i, " ")
        i -= 3
    }
}

/**
 * HANDOFF §12, Новый лимит: КАТЕГОРИЯ, a grid of the expense categories that have no limit (the chosen
 * one black), ЛИМИТ НА МЕСЯЦ with the keyboard up at once, and "Добавить", inactive until a category
 * and at least 1 000 are set. The new limit goes to the end of the list.
 */
@Composable
fun NewLimitSheet(draft: NewLimit, limits: List<Limit>, onAdd: (Limit) -> Unit) {
    val free = Categories.expense.filter { c -> limits.none { it.categoryId == c.id } }
    val focus = remember { FocusRequester() }
    LaunchedEffect(draft.open) {
        if (draft.open) {
            awaitFrame()
            runCatching { focus.requestFocus() }
        }
    }
    val cat = draft.category?.takeIf { id -> free.any { it.id == id } }
    val ready = cat != null && draft.value >= 1_000
    fun add() {
        if (ready) onAdd(Limit(cat!!, draft.value))
    }

    BottomSheet(open = draft.open, onDismiss = draft::close) {
        Column(Modifier.padding(horizontal = 16.dp).navigationBarsPadding().imePadding().padding(bottom = 24.dp)) {
            Text(
                "Новый лимит",
                style = cupText(20, 800, lineHeight = 28, letterSpacingPx = -0.3f),
                modifier = Modifier.padding(horizontal = 4.dp),
            )
            Label("Категория")
            Column(
                Modifier.padding(top = 8.dp).heightIn(max = 260.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                free.chunked(4).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { c -> FreeTile(c, c.id == cat, Modifier.weight(1f)) { draft.category = c.id } }
                        repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
            Label("Лимит на месяц")
            Row(
                Modifier
                    .padding(top = 8.dp)
                    .fillMaxWidth()
                    .height(56.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(CupFinColors.Tonal)
                    .padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TextInput(
                    draft.amount, "0", "Лимит на месяц", cupText(22, 800, tabular = true),
                    Modifier.weight(1f).focusRequester(focus),
                    inputTransformation = digitsOnly,
                    outputTransformation = groupedDigits,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                    onKeyboardAction = { add() },
                )
                Text(currencySign, style = cupText(16, 700), color = CupFinColors.TextSecondary)
            }
            PillButton(
                "Добавить", ::add,
                Modifier.padding(top = 22.dp).fillMaxWidth().alpha(if (ready) 1f else 0.35f),
                height = 52.dp, style = cupText(16, 700), enabled = ready,
            )
        }
    }
}

@Composable
private fun Label(text: String) {
    Text(
        text.uppercase(),
        style = cupText(13, 800, letterSpacingPx = 0.4f),
        color = CupFinColors.TextSecondary,
        modifier = Modifier.padding(top = 16.dp).padding(horizontal = 4.dp),
    )
}

/** 76 dp tile: the category's icon over its name; the chosen one black with a white icon. */
@Composable
private fun FreeTile(c: Category, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier
            .height(76.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(if (on) CupFinColors.Accent else CupFinColors.Tonal)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { selected = on }
            .padding(horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
    ) {
        PathIcon(c.icon, size = 24.dp, strokeWidth = 2.1f, tint = if (on) CupFinColors.OnAccent else c.tint)
        Text(
            c.name,
            style = cupText(12, 700, lineHeight = 16),
            color = if (on) CupFinColors.OnAccent else CupFinColors.Accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
