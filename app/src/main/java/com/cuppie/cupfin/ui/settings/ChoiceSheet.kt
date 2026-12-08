package com.cuppie.cupfin.ui.settings

import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.cuppie.cupfin.data.ThemeMode
import com.cuppie.cupfin.ui.layer.BottomSheet
import com.cuppie.cupfin.ui.theme.CupFinColors
import com.cuppie.cupfin.ui.theme.cupText
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Which Общие setting the choice sheet is showing. */
enum class ChoiceKind(val title: String) { Theme("Тема") }

@Stable
class SettingsChoice {
    var open by mutableStateOf(false)
        private set
    var kind by mutableStateOf(ChoiceKind.Theme)
        private set

    fun show(k: ChoiceKind) {
        kind = k
        open = true
    }

    fun close() {
        open = false
    }
}

/**
 * HANDOFF §12, the Общие choice sheet: a list of options, the current one filled with the accent. A tap
 * applies at once and the sheet closes 140 ms later, so the change is seen before it goes. [onTheme]
 * gets the tap point in root coordinates, where the theme reveal starts.
 */
@Composable
fun ChoiceSheet(
    choice: SettingsChoice,
    theme: ThemeMode,
    onTheme: (ThemeMode, Offset) -> Unit,
) {
    val scope = rememberCoroutineScope()
    fun closeSoon() {
        scope.launch {
            delay(140)
            choice.close()
        }
    }
    BottomSheet(open = choice.open, onDismiss = choice::close) {
        Column(Modifier.padding(horizontal = 16.dp).navigationBarsPadding().padding(bottom = 24.dp)) {
            Text(
                choice.kind.title,
                style = cupText(20, 800, lineHeight = 28, letterSpacingPx = -0.3f),
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 0.dp).padding(bottom = 12.dp),
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                when (choice.kind) {
                    ChoiceKind.Theme -> ThemeMode.entries.forEach { mode ->
                        ChoiceRow(
                            name = mode.label,
                            subtitle = if (mode == ThemeMode.System) "Следует за настройкой телефона" else null,
                            selected = mode == theme,
                        ) { at ->
                            onTheme(mode, at)
                            closeSoon()
                        }
                    }
                }
            }
        }
    }
}

/** One option: 56 dp, rounded 24, the selected one on the accent. [onPick] gets the tap in root coordinates. */
@Composable
private fun ChoiceRow(
    name: String,
    subtitle: String?,
    selected: Boolean,
    tag: String? = null,
    onPick: (Offset) -> Unit,
) {
    val content = if (selected) CupFinColors.OnAccent else CupFinColors.Accent
    val pick by rememberUpdatedState(onPick)
    val box = remember { arrayOfNulls<LayoutCoordinates>(1) }
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(if (selected) CupFinColors.Accent else CupFinColors.Card)
            .onGloballyPositioned { box[0] = it }
            .pointerInput(Unit) {
                detectTapGestures { local -> pick((box[0]?.positionInRoot() ?: Offset.Zero) + local) }
            }
            .semantics(mergeDescendants = true) {
                role = Role.RadioButton
                this.selected = selected
            }
            .padding(horizontal = 18.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(name, style = cupText(16, 700, lineHeight = 22), color = content)
            if (subtitle != null) {
                Text(subtitle, style = cupText(13, 600, lineHeight = 18), color = content, modifier = Modifier.alpha(0.7f))
            }
        }
        if (tag != null) Text(tag, style = cupText(16, 800), color = content, modifier = Modifier.alpha(0.8f))
    }
}
