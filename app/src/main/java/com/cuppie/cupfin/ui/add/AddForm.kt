package com.cuppie.cupfin.ui.add

import com.cuppie.cupfin.domain.currencySign
import androidx.compose.runtime.getValue
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.ui.layout.onPlaced
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.maxLengthTrim
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.layout.LayoutCoordinates
import com.cuppie.cupfin.data.Account
import com.cuppie.cupfin.ui.accounts.AccountPicker
import com.cuppie.cupfin.ui.accounts.AccountPickerCard
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.zIndex
import com.cuppie.cupfin.data.Categories
import com.cuppie.cupfin.data.Direction
import com.cuppie.cupfin.data.QuickTiles as QuickTilesModel
import com.cuppie.cupfin.ui.components.tint
import com.cuppie.cupfin.ui.layer.SheetMotion
import com.cuppie.cupfin.domain.groupDigits
import com.cuppie.cupfin.ui.components.CategoryToggleTile
import com.cuppie.cupfin.ui.components.SegmentedSwitch
import com.cuppie.cupfin.ui.components.CircleButton
import com.cuppie.cupfin.ui.components.TextInput
import com.cuppie.cupfin.ui.layer.castShadow
import com.cuppie.cupfin.ui.theme.CupFinColors
import com.cuppie.cupfin.ui.theme.Glyphs
import com.cuppie.cupfin.ui.theme.PathIcon
import com.cuppie.cupfin.ui.theme.Springs
import com.cuppie.cupfin.ui.theme.cupText
import java.time.LocalDate
import kotlin.math.roundToInt

@Composable
internal fun FormContent(form: AddFormState, today: LocalDate, accounts: List<Account>, balances: Map<Long, Long>, onSave: () -> Unit, onManageCategories: () -> Unit) {
    val many = accounts.size > 1
    var root by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var pill by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val sheet = form.sheetMotion
    val tileEdit = remember { TileEditMotion() }
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val sub = form.mode == FormMode.Subscription
    val tpl = form.mode == FormMode.Template
    val head = sub || tpl
    Box(Modifier.fillMaxSize().onPlaced { tileEdit.root = it; root = it }) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(top = 2.dp)) {
            if (head) {
                // Subscription and template mode (HANDOFF §11.3, §11a.3): a hero title, and a name field
                // where the switch was; everything below moves down 48 dp. Templates have no date, so
                // a compact Расход/Доход switch takes the date pill's place.
                Text(
                    when {
                        tpl -> if (form.editingTemplate != null) "Изменить шаблон" else "Новый шаблон"
                        else -> if (form.editing != null) "Изменить подписку" else "Новая подписка"
                    },
                    style = cupText(26, 800, lineHeight = 40, letterSpacingPx = -0.6f),
                    maxLines = 1,
                    modifier = Modifier.padding(start = 20.dp, end = 64.dp).height(40.dp),
                )
                Row(Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp)) {
                    NameField(
                        if (tpl) form.templateName else form.subName,
                        if (tpl) "Название шаблона" else "Название подписки",
                        Modifier.size(198.dp, 44.dp),
                    )
                    if (tpl) {
                        Spacer(Modifier.weight(1f))
                        SegmentedSwitch(
                            listOf("Расход", "Доход"),
                            form.dir.ordinal,
                            { form.setDirection(Direction.entries[it]) },
                            Modifier.width(158.dp),
                            height = 44.dp,
                            textSize = 14,
                        )
                    }
                }
            } else {
                SegmentedSwitch(
                    listOf("Расход", "Доход"),
                    form.dir.ordinal,
                    { form.setDirection(Direction.entries[it]) },
                    Modifier.padding(start = 16.dp).width(198.dp),
                    height = 44.dp,
                )
            }
            AmountLine(form.amount, income = form.dir == Direction.In, Modifier.padding(start = 20.dp, end = 20.dp, top = 6.dp))
            Text(
                "Категория",
                style = cupText(15, 700, lineHeight = 20),
                color = CupFinColors.TextSecondary,
                modifier = Modifier.padding(start = 20.dp, top = 20.dp),
            )
            QuickTileGrid(
                form,
                Modifier
                    .padding(start = 16.dp, end = 16.dp, top = 8.dp)
                    .onPlaced { tileEdit.grid = it }
                    // The editor draws these tiles itself while it is up.
                    .graphicsLayer { alpha = if (tileEdit.visible) 0f else 1f },
            )
            // HANDOFF §10a / §11.3: with two or more accounts the comment button shrinks and the account
            // pill sits to its right; the subscription form has the pill alone, right-aligned.
            val picked = if (many) accounts.firstOrNull { it.id == form.account } ?: accounts.firstOrNull { it.main } ?: accounts.first() else null
            if (picked != null) {
                Row(Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!head) CommentRow(form, Modifier.weight(1f), short = true) else Spacer(Modifier.weight(1f))
                    AccountPicker(picked, form::openAccounts, Modifier.onPlaced { pill = it })
                }
            } else if (!head) {
                CommentRow(form, Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp))
            }
            // The keypad sits just above Сохранить; on tall screens its keys grow (58 dp under the
            // comment line in the prototype's 844 dp frame) instead of leaving a hole above it.
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(top = 12.dp), contentAlignment = Alignment.BottomCenter) {
                val keyHeight = ((maxHeight - 30.dp) / 4).coerceIn(if (head && many) 50.dp else 52.dp, 80.dp)
                Keypad(keyHeight, onKey = form::type, onDelete = { form.backspace() }, modifier = Modifier.padding(horizontal = 16.dp))
            }
            // Room for Создать / Сохранить: 28 dp gap, the 72 dp button, 24 dp to the edge.
            Spacer(Modifier.height(124.dp))
        }
        // Above the date pill, which is composed last so its calendar can darken the whole form; the two
        // are never open together.
        CategorySheet(form, sheet, top = top + 40.dp, onManage = onManageCategories, modifier = Modifier.zIndex(1f))
        // "Создать" for something new, "Сохранить" for an edit. Fixed while the form is open: closing an
        // edit clears it, and the label must not flip during the collapse.
        val label = remember { mutableStateOf("Создать") }
        val want = if (form.creating) "Создать" else "Сохранить"
        if (form.open && label.value != want) label.value = want
        SaveButton(
            label.value, onSave, sheet, enabled = !form.sheetOpen,
            modifier = Modifier.align(Alignment.BottomStart).navigationBarsPadding().padding(start = 16.dp, bottom = 24.dp),
        )
        if (sub && form.editing != null || tpl && form.editingTemplate != null) {
            CircleButton(
                Glyphs.Trash, if (tpl) "Удалить шаблон" else "Удалить подписку", form::askDelete,
                Modifier.align(Alignment.TopEnd).padding(top = top, end = 13.dp),
                tint = CupFinColors.Destructive,
            )
        }
        if (!tpl) {
            DateField(
                form, today,
                label = if (sub) subDayLabel(form.subDay) else formDateLabel(form.date, today),
                top = top + if (sub) 50.dp else 2.dp,
            )
        }
        if (!head) NoteOverlay(form, top = top + 188.dp)
        QuickTileEditor(form, tileEdit, top, Modifier.zIndex(2f))
        if (many) {
            val r = root
            val p = pill
            AccountPickerCard(
                form.accountsOpen,
                if (r != null && p != null && p.isAttached) r.localBoundingBoxOf(p) else null,
                accounts, balances, form.account,
                onDismiss = form::closeAccounts,
                onPick = { form.pickAccount(it.id) },
            )
        }
    }
}

/**
 * The amount on the page background with the currency sign. It must never wrap: the type steps down
 * 64 → 56 → 49 → 43 for 7, 8 and 9 digits on the fast spatial spring. The text is laid out once
 * at 64 and scaled from its baseline in the layout phase, so a step never recomposes.
 */
@Composable
private fun AmountLine(amount: String, income: Boolean, modifier: Modifier = Modifier) {
    val target = when (amount.length) {
        in 0..6 -> 64f
        7 -> 56f
        8 -> 49f
        else -> 43f
    }
    val size = remember { Animatable(target) }
    val fast = Springs.spatialFast<Float>()
    LaunchedEffect(target) { size.animateTo(target, fast) }
    val text = (if (income) "+" else "") + if (amount.isEmpty()) "0" else groupDigits(amount.toLong())

    Row(
        modifier.height(72.dp).semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text,
            style = cupText(64, 800, lineHeight = 72, tabular = true).copy(letterSpacing = (-0.04).em),
            color = if (amount.isEmpty()) CupFinColors.Disabled else CupFinColors.Accent,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier
                .alignByBaseline()
                .layout { measurable, constraints ->
                    val p = measurable.measure(constraints.copy(minWidth = 0, maxWidth = Constraints.Infinity))
                    val s = size.value.coerceIn(30f, 70f) / 64f
                    val baseline = p[FirstBaseline]
                    layout((p.width * s).roundToInt(), p.height, mapOf(FirstBaseline to baseline)) {
                        p.placeWithLayer(0, 0) {
                            val k = size.value.coerceIn(30f, 70f) / 64f
                            scaleX = k
                            scaleY = k
                            transformOrigin = TransformOrigin(0f, baseline.toFloat() / p.height)
                        }
                    }
                },
        )
        Text(currencySign, style = cupText(20, 800), modifier = Modifier.alignByBaseline())
    }
}

/** Seven quick tiles and "Ещё N", always two rows of four (HANDOFF §9). */
@Composable
private fun QuickTileGrid(form: AddFormState, modifier: Modifier = Modifier) {
    val tiles = form.visibleTiles
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (r in 0 until 2) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (c in 0 until 4) {
                    val i = r * 4 + c
                    when {
                        i < tiles.size && i < QuickTilesModel.QUICK_SLOTS -> key(tiles[i]) {
                            val cat = Categories[tiles[i]]
                            CategoryToggleTile(
                                cat.name, cat.icon, cat.id == form.category, { form.pick(cat.id) },
                                Modifier.weight(1f), radiusOn = 34f, role = Role.RadioButton, iconColor = cat.tint,
                                onLongClick = form::openTileEditor,
                            )
                        }
                        i == QuickTilesModel.QUICK_SLOTS -> MoreTile(form.moreCount, form::openSheet, form::openTileEditor, Modifier.weight(1f))
                        else -> Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun MoreTile(count: Int, onClick: () -> Unit, onLongClick: () -> Unit, modifier: Modifier) {
    Column(
        modifier
            .height(80.dp)
            .clip(RoundedCornerShape(20.dp))
            .drawBehind { dashedTile(CupFinColors.Disabled) }
            // A long press opens the editor too: with nothing pinned it is the only way in.
            .combinedClickable(role = Role.Button, onLongClick = onLongClick, onClick = onClick)
            .semantics { contentDescription = "Ещё $count категорий" },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
    ) {
        PathIcon(Glyphs.More, size = 26.dp, strokeWidth = 3f)
        Text("Ещё $count", style = cupText(12, 700, lineHeight = 16), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Where the navigation pill was. Fades and drops while the category sheet is up. */
@Composable
private fun SaveButton(label: String, onSave: () -> Unit, sheet: SheetMotion, enabled: Boolean, modifier: Modifier) {
    val shape = RoundedCornerShape(36.dp)
    Box(
        modifier
            .graphicsLayer {
                val p = sheet.progress
                alpha = 1f - (p * 2.5f).coerceIn(0f, 1f)
                translationY = p * 60.dp.toPx()
                castShadow(12.dp, shape)
            }
            .size(276.dp, 72.dp)
            .background(CupFinColors.Accent, shape)
            .clip(shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onSave),
        contentAlignment = Alignment.Center,
    ) { Text(label, style = cupText(18, 800), color = CupFinColors.OnAccent) }
}

@Composable
private fun NameField(state: TextFieldState, label: String, modifier: Modifier) {
    val focus = LocalFocusManager.current
    TextInput(
        state, "Название", label, cupText(15, 700), modifier,
        container = CupFinColors.Tonal, inset = 18.dp,
        inputTransformation = InputTransformation.maxLengthTrim(MAX_NAME),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
        onKeyboardAction = { focus.clearFocus() },
    )
}
