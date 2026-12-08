package com.cuppie.cupfin.ui.settings

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.cuppie.cupfin.ui.layer.PageTitle
import com.cuppie.cupfin.ui.components.RoundIconButton
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.maxLength
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.cuppie.cupfin.data.Categories
import com.cuppie.cupfin.data.Category
import com.cuppie.cupfin.data.Direction
import com.cuppie.cupfin.ui.layer.BottomSheet
import com.cuppie.cupfin.ui.components.SegmentedSwitch
import com.cuppie.cupfin.ui.components.tint
import com.cuppie.cupfin.ui.shell.pagePadding
import com.cuppie.cupfin.ui.theme.CupFinColors
import com.cuppie.cupfin.ui.theme.Glyphs
import com.cuppie.cupfin.ui.theme.PathIcon
import com.cuppie.cupfin.ui.theme.Springs
import com.cuppie.cupfin.ui.theme.cupText

/** The category editor's draft (HANDOFF §12a): null [id] = a new category. */
@Stable
class CategoryEditor {
    var open by mutableStateOf(false)
        private set
    var id by mutableStateOf<String?>(null)
        private set
    var dir by mutableStateOf(Direction.Out)
    var icon by mutableStateOf(Categories.editorIcons.first())
    var color by mutableIntStateOf(Categories.palette.first())
    val name = TextFieldState()

    fun edit(c: Category) {
        id = c.id
        dir = c.direction
        icon = c.icon
        color = c.color
        name.setTextAndPlaceCursorAtEnd(c.name)
        open = true
    }

    fun create(d: Direction) {
        id = null
        dir = d
        icon = Categories.editorIcons.first()
        color = Categories.palette.first()
        name.setTextAndPlaceCursorAtEnd("")
        open = true
    }

    fun close() {
        open = false
    }

    val canSave: Boolean get() = name.text.isNotBlank()

    /** The category to store, or null while the name is empty. New ids never clash with the built-in ones. */
    fun result(): Category? {
        val n = name.text.toString().trim().take(Categories.NAME_MAX)
        if (n.isEmpty()) return null
        return Category(id ?: "u${System.currentTimeMillis()}", n, icon, dir, color)
    }
}

/**
 * Категории (HANDOFF §12a): a small "+" in the title row, then Расходы and Доходы as 4-column grids of
 * 80 dp tiles (the category's icon in its colour over its name). A tap opens the editor sheet.
 */
@Composable
fun CategoriesScreen(editor: CategoryEditor, onBack: () -> Unit) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = pagePadding()) {
        item {
            PageTitle("Категории", "Назад к настройкам", onBack) {
                RoundIconButton(Glyphs.Plus, "Новая категория", { editor.create(Direction.Out) })
            }
        }
        for ((title, list) in listOf("Расходы" to Categories.expense, "Доходы" to Categories.income)) {
            item(key = title) { Section(title) }
            items(list.chunked(4), key = { row -> row.first().id }) { row ->
                Row(Modifier.padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { c -> CategoryCell(c, Modifier.weight(1f)) { editor.edit(c) } }
                    repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun CategoryCell(c: Category, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier
            .height(80.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(CupFinColors.Card)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = "Изменить: ${c.name}" }
            .padding(horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
    ) {
        PathIcon(c.icon, size = 26.dp, strokeWidth = 2.1f, tint = c.tint)
        Text(c.name, style = cupText(12, 700, lineHeight = 16), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/**
 * The editor sheet (HANDOFF §12a): title, a Расход / Доход switch for a new category only, the name with
 * a live preview of the icon in the chosen colour, 24 icons (6 × 4), 7 colours and Сохранить, dimmed and
 * inert while the name is empty.
 */
@Composable
fun CategoryEditorSheet(editor: CategoryEditor, onSave: (Category) -> Unit) {
    BottomSheet(open = editor.open, onDismiss = editor::close) {
        Column(Modifier.padding(horizontal = 16.dp).navigationBarsPadding().padding(bottom = 24.dp)) {
            Text(
                if (editor.id == null) "Новая категория" else "Изменить категорию",
                style = cupText(20, 800, lineHeight = 28, letterSpacingPx = -0.3f),
                modifier = Modifier.padding(horizontal = 4.dp),
            )
            if (editor.id == null) {
                SegmentedSwitch(
                    listOf("Расход", "Доход"),
                    editor.dir.ordinal,
                    { editor.dir = Direction.entries[it] },
                    Modifier.padding(top = 12.dp).fillMaxWidth(),
                    height = 48.dp,
                )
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
                    PathIcon(editor.icon, size = 20.dp, tint = Color(editor.color))
                }
                BasicTextField(
                    state = editor.name,
                    modifier = Modifier.weight(1f).semantics { contentDescription = "Название категории" },
                    textStyle = cupText(17, 700).copy(color = CupFinColors.Accent),
                    lineLimits = TextFieldLineLimits.SingleLine,
                    inputTransformation = InputTransformation.maxLength(Categories.NAME_MAX),
                    cursorBrush = SolidColor(CupFinColors.Accent),
                    decorator = { field ->
                        Box(contentAlignment = Alignment.CenterStart) {
                            if (editor.name.text.isEmpty()) Text("Название", style = cupText(17, 700), color = CupFinColors.TextSecondary)
                            field()
                        }
                    },
                )
            }
            EditorLabel("Иконка")
            Categories.editorIcons.chunked(6).forEach { row ->
                Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { path -> IconChoice(path, path == editor.icon, Modifier.weight(1f)) { editor.icon = path } }
                }
            }
            EditorLabel("Цвет")
            Row(Modifier.padding(top = 10.dp, start = 4.dp, end = 4.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Categories.palette.forEachIndexed { i, c ->
                    val on = c == editor.color
                    Box(
                        Modifier
                            .size(40.dp)
                            .then(if (on) Modifier.border(3.dp, CupFinColors.Accent, CircleShape).padding(5.dp) else Modifier)
                            .clip(CircleShape)
                            .background(Color(c))
                            .clickable(role = Role.RadioButton) { editor.color = c }
                            .semantics {
                                contentDescription = "Цвет ${i + 1}"
                                selected = on
                            },
                    )
                }
            }
            Box(
                Modifier
                    .padding(top = 22.dp)
                    .fillMaxWidth()
                    .height(52.dp)
                    .alpha(if (editor.canSave) 1f else 0.4f)
                    .clip(RoundedCornerShape(26.dp))
                    .background(CupFinColors.Accent)
                    .clickable(enabled = editor.canSave, role = Role.Button) { editor.result()?.let(onSave) },
                contentAlignment = Alignment.Center,
            ) { Text("Сохранить", style = cupText(16, 700), color = Color.White) }
        }
    }
}

@Composable
private fun EditorLabel(text: String) {
    Text(
        text.uppercase(),
        style = cupText(13, 800, letterSpacingPx = 0.4f),
        color = CupFinColors.TextSecondary,
        modifier = Modifier.padding(top = 16.dp, start = 4.dp),
    )
}

/** 48 dp icon choice: selected is black with a white icon, colour on the effects spring. */
@Composable
private fun IconChoice(path: String, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val bg by animateColorAsState(if (on) CupFinColors.Accent else CupFinColors.Tonal, Springs.effects(), label = "iconBg")
    val fg by animateColorAsState(if (on) Color.White else CupFinColors.Accent, Springs.effects(), label = "iconFg")
    Box(
        modifier
            .height(48.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .semantics { selected = on },
        contentAlignment = Alignment.Center,
    ) { PathIcon(path, size = 22.dp, tint = fg) }
}
