package com.cuppie.cupfin.ui.settings

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import com.cuppie.cupfin.data.AppSettings
import com.cuppie.cupfin.domain.Currencies
import com.cuppie.cupfin.domain.Currency
import com.cuppie.cupfin.ui.components.TextInput
import java.time.DayOfWeek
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
enum class ChoiceKind(val title: String) {
    Currency("Валюта"),
    WeekStart("Начало недели"),
    Theme("Тема"),
}

@Stable
class SettingsChoice {
    var open by mutableStateOf(false)
        private set
    var kind by mutableStateOf(ChoiceKind.Theme)
        private set

    /** Валюта's search; empty each time the sheet opens. */
    val query = TextFieldState()

    fun show(k: ChoiceKind) {
        kind = k
        query.clearText()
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
    settings: AppSettings,
    onCurrency: (Currency) -> Unit,
    onWeekStart: (DayOfWeek) -> Unit,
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
        Column(Modifier.padding(horizontal = 16.dp).navigationBarsPadding().imePadding().padding(bottom = 24.dp)) {
            Text(
                choice.kind.title,
                style = cupText(20, 800, lineHeight = 28, letterSpacingPx = -0.3f),
                modifier = Modifier.padding(horizontal = 4.dp),
            )
            when (choice.kind) {
                ChoiceKind.Currency -> CurrencyList(choice.query, settings.currency) {
                    onCurrency(it)
                    closeSoon()
                }
                ChoiceKind.WeekStart -> Options {
                    listOf(DayOfWeek.MONDAY to "Понедельник", DayOfWeek.SUNDAY to "Воскресенье").forEach { (day, name) ->
                        ChoiceRow(name, null, selected = day == settings.weekStart) {
                            onWeekStart(day)
                            closeSoon()
                        }
                    }
                }
                ChoiceKind.Theme -> Options {
                    ThemeMode.entries.forEach { mode ->
                        ChoiceRow(
                            name = mode.label,
                            subtitle = if (mode == ThemeMode.System) "Следует за настройкой телефона" else null,
                            selected = mode == settings.theme,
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

@Composable
private fun Options(content: @Composable () -> Unit) {
    Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) { content() }
}

/** Search by name, code or sign; at most 392 dp of list, scrolling inside the sheet. */
@Composable
private fun CurrencyList(query: TextFieldState, current: Currency, onPick: (Currency) -> Unit) {
    val found by remember {
        derivedStateOf {
            val q = query.text.toString().trim().lowercase()
            if (q.isEmpty()) Currencies.all else Currencies.all.filter { it.matches(q) }
        }
    }
    TextInput(
        query, "Поиск: название, код или значок", "Поиск валюты", cupText(15, 600),
        Modifier.padding(top = 12.dp).fillMaxWidth().height(48.dp),
        container = CupFinColors.Page, inset = 18.dp,
    )
    if (found.isEmpty()) {
        Text(
            "Ничего не найдено",
            style = cupText(15, 600),
            color = CupFinColors.TextSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 24.dp),
        )
    } else {
        LazyColumn(
            Modifier.padding(top = 12.dp).heightIn(max = 392.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            items(found, key = { it.code }) { c ->
                ChoiceRow(c.name, c.code, selected = c.code == current.code, tag = c.sign) { onPick(c) }
            }
        }
    }
    Text(
        "Суммы не пересчитываются по курсу — меняется только значок валюты.",
        style = cupText(13, 600, lineHeight = 18),
        color = CupFinColors.TextSecondary,
        modifier = Modifier.padding(top = 12.dp).padding(horizontal = 4.dp),
    )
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
            .background(if (selected) CupFinColors.Accent else Color.Transparent)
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
