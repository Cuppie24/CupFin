package com.cuppie.cupfin.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.insert
import androidx.compose.foundation.text.input.maxLength
import androidx.compose.foundation.text.input.then
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.cuppie.cupfin.domain.currencySign
import com.cuppie.cupfin.ui.theme.CupFinColors
import com.cuppie.cupfin.ui.theme.cupText

/** A sheet's title: 20/800, 4 dp in from the content edge. */
@Composable
fun SheetTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = cupText(20, 800, lineHeight = 28, letterSpacingPx = -0.3f),
        modifier = modifier.padding(horizontal = 4.dp),
    )
}

/** Small uppercase grey section label inside a sheet ("КАТЕГОРИЯ", "СУММА"). */
@Composable
fun SheetLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(),
        style = cupText(13, 800, letterSpacingPx = 0.4f),
        color = CupFinColors.TextSecondary,
        modifier = modifier.padding(top = 16.dp).padding(horizontal = 4.dp),
    )
}

/** Digits only, at most 12 of them. */
val DigitsOnly: InputTransformation = InputTransformation.maxLength(12).then {
    if (asCharSequence().any { !it.isDigit() }) revertAllChanges()
}

/** Shows "1500000" as "1 500 000" without changing what is stored. */
val GroupedDigits = OutputTransformation {
    var i = length - 3
    while (i > 0) {
        insert(i, " ")
        i -= 3
    }
}

fun TextFieldState.amount(): Long = text.toString().toLongOrNull() ?: 0L

/**
 * 56 dp grey amount field with the currency sign: digits only, grouped, numeric keyboard. Put the
 * focus requester in [inputModifier].
 */
@Composable
fun AmountField(
    state: TextFieldState,
    label: String,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
    inputModifier: Modifier = Modifier,
) {
    Row(
        modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(CupFinColors.Tonal)
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        TextInput(
            state, "0", label, cupText(22, 800, tabular = true),
            inputModifier.weight(1f),
            inputTransformation = DigitsOnly,
            outputTransformation = GroupedDigits,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
            onKeyboardAction = { onDone() },
        )
        Text(currencySign, style = cupText(16, 700), color = CupFinColors.TextSecondary)
    }
}
