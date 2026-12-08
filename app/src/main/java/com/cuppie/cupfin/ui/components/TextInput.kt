package com.cuppie.cupfin.ui.components

import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.cuppie.cupfin.ui.theme.CupFinColors

/**
 * A one-line text field with a grey [placeholder] in the same [style]. With a [container] colour it is
 * a pill (fully rounded, text inset by [inset]); without one it is bare text, for fields that sit inside
 * a row of their own. [label] is what a screen reader says.
 */
@Composable
fun TextInput(
    state: TextFieldState,
    placeholder: String,
    label: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    container: Color = Color.Transparent,
    inset: Dp = 0.dp,
    inputTransformation: InputTransformation? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    onKeyboardAction: KeyboardActionHandler? = null,
    outputTransformation: OutputTransformation? = null,
) {
    val pill = container != Color.Transparent
    BasicTextField(
        state = state,
        modifier = modifier.semantics { contentDescription = label },
        textStyle = style.copy(color = CupFinColors.Accent),
        lineLimits = TextFieldLineLimits.SingleLine,
        inputTransformation = inputTransformation,
        outputTransformation = outputTransformation,
        keyboardOptions = keyboardOptions,
        onKeyboardAction = onKeyboardAction,
        cursorBrush = SolidColor(CupFinColors.Accent),
        decorator = { field ->
            Box(
                if (pill) Modifier.fillMaxSize().clip(RoundedCornerShape(50)).background(container).padding(horizontal = inset) else Modifier,
                contentAlignment = Alignment.CenterStart,
            ) {
                if (state.text.isEmpty()) Text(placeholder, style = style, color = CupFinColors.TextSecondary)
                field()
            }
        },
    )
}
