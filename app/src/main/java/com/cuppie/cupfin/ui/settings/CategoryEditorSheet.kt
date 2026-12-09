package com.cuppie.cupfin.ui.settings

import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import com.cuppie.cupfin.ui.components.CircleButton
import com.cuppie.cupfin.ui.theme.Glyphs
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.cuppie.cupfin.data.Categories
import com.cuppie.cupfin.data.Category
import com.cuppie.cupfin.data.Direction
import com.cuppie.cupfin.ui.layer.BottomSheet
import com.cuppie.cupfin.ui.components.SegmentedSwitch
import com.cuppie.cupfin.ui.components.tint
import com.cuppie.cupfin.ui.components.PillButton
import com.cuppie.cupfin.ui.components.TextInput
import com.cuppie.cupfin.ui.theme.CupFinColors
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
 * The editor sheet (HANDOFF §12a): title, a Расход / Доход switch for a new category only, the name with
 * a live preview of the icon in the chosen colour, 30 icons (6 × 5), 14 colours and Сохранить, dimmed and
 * inert while the name is empty.
 */
@Composable
fun CategoryEditorSheet(editor: CategoryEditor, onSave: (Category) -> Unit, onDelete: (String) -> Unit, modifier: Modifier = Modifier) {
    BottomSheet(open = editor.open, onDismiss = editor::close, modifier = modifier) {
        Column(Modifier.padding(horizontal = 16.dp).navigationBarsPadding().imePadding().padding(bottom = 24.dp)) {
            Row(Modifier.heightIn(min = 44.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (editor.id == null) "Новая категория" else "Изменить категорию",
                    style = cupText(20, 800, lineHeight = 28, letterSpacingPx = -0.3f),
                    modifier = Modifier.weight(1f).padding(horizontal = 4.dp),
                )
                // HANDOFF §12b: an existing category can be deleted, except «Другое», where the ring folds the rest.
                val id = editor.id
                if (id != null && id != "other") {
                    CircleButton(Glyphs.Trash, "Удалить категорию", { onDelete(id) }, Modifier.offset(x = 3.dp), tint = CupFinColors.Destructive)
                }
            }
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
                TextInput(
                    editor.name, "Название", "Название категории", cupText(17, 700), Modifier.weight(1f),
                    inputTransformation = InputTransformation.maxLength(Categories.NAME_MAX),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                )
            }
            // Icons and colours scroll when the keyboard leaves too little room for all of them.
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                EditorLabel("Иконка")
                Categories.editorIcons.chunked(6).forEach { row ->
                    Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { path -> IconChoice(path, path == editor.icon, Modifier.weight(1f)) { editor.icon = path } }
                    }
                }
                EditorLabel("Цвет")
                Categories.palette.withIndex().chunked(7).forEach { row ->
                    Row(Modifier.padding(top = 10.dp, start = 4.dp, end = 4.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        row.forEach { (i, c) ->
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
                }
            }
            PillButton(
                "Сохранить", { editor.result()?.let(onSave) },
                Modifier.padding(top = 22.dp).fillMaxWidth().alpha(if (editor.canSave) 1f else 0.4f),
                height = 52.dp, style = cupText(16, 700), enabled = editor.canSave,
            )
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
    val fg by animateColorAsState(if (on) CupFinColors.OnAccent else CupFinColors.Accent, Springs.effects(), label = "iconFg")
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
