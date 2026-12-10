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
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.cuppie.cupfin.domain.DECIMAL
import com.cuppie.cupfin.domain.amountInput
import com.cuppie.cupfin.domain.currencySign
import com.cuppie.cupfin.domain.parseAmount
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

/**
 * An amount as typed: at most 12 whole digits, then one separator and at most two digits.
 * "." and "," both work and are kept as ",".
 */
val AmountInput = InputTransformation {
    for (i in 0 until length) if (charAt(i) == '.') replace(i, i + 1, DECIMAL.toString())
    val t = asCharSequence()
    val sep = t.indexOf(DECIMAL)
    val whole = if (sep < 0) t.length else sep
    val ok = t.all { it.isDigit() || it == DECIMAL } && t.count { it == DECIMAL } <= 1 &&
        whole <= 12 && (sep < 0 || t.length - sep - 1 <= 2)
    if (!ok) revertAllChanges()
}

/** Shows "1500000,5" as "1 500 000,5" without changing what is stored. */
val GroupedDigits = OutputTransformation {
    val sep = asCharSequence().indexOf(DECIMAL)
    var i = (if (sep < 0) length else sep) - 3
    while (i > 0) {
        insert(i, " ")
        i -= 3
    }
}

/** The field's amount in hundredths. */
fun TextFieldState.amount(): Long = parseAmount(text)

/** Fills the field with [minor] hundredths as the user would type it. */
fun TextFieldState.setAmount(minor: Long) = setTextAndPlaceCursorAtEnd(amountInput(minor).ifEmpty { "0" })

/**
 * 56 dp grey amount field with the currency sign: digits and two decimals ("." or ","), grouped, decimal keyboard. Put the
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
            inputTransformation = AmountInput,
            outputTransformation = GroupedDigits,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
            onKeyboardAction = { onDone() },
        )
        Text(currencySign, style = cupText(16, 700), color = CupFinColors.TextSecondary)
    }
}
