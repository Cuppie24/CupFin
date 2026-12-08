package com.cuppie.cupfin.ui.add

import com.cuppie.cupfin.ui.layer.LayerBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.ui.layout.onPlaced
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.maxLengthTrim
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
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
import com.cuppie.cupfin.ui.layer.BackGesture
import com.cuppie.cupfin.ui.components.CategoryToggleTile
import com.cuppie.cupfin.ui.shell.BACK_SHRINK
import com.cuppie.cupfin.ui.components.SegmentedSwitch
import com.cuppie.cupfin.ui.theme.CupFinColors
import com.cuppie.cupfin.ui.theme.PathIcon
import com.cuppie.cupfin.ui.theme.Springs
import com.cuppie.cupfin.ui.theme.cupText
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.math.min
import kotlin.math.roundToInt

private const val MORE_ICON = "M6 12h.01M12 12h.01M18 12h.01"
private const val TRASH_ICON = "M4 7h16M10 11v6M14 11v6M6 7l1 12a2 2 0 0 0 2 2h6a2 2 0 0 0 2-2l1-12M9 7V4h6v3"

/** Open progress of the form: [grow] on the default spatial spring, [fade] on effects. Shared with "+". */
@Stable
class FormMotion {
    val grow = Animatable(0f)
    val fade = Animatable(0f)

    /** Predictive-back progress (0…1): the open form shrinks with the edge swipe. */
    val back = Animatable(0f)
    val active: Boolean get() = grow.value > 0.001f || fade.value > 0.001f

    /** Fully open and opaque over the whole screen: nothing under it needs drawing. */
    val covers: Boolean get() = grow.value >= 0.999f && fade.value >= 0.999f && back.value == 0f
}

@Composable
fun rememberFormMotion(open: Boolean): FormMotion {
    val motion = remember { FormMotion() }
    val spatial = Springs.spatial<Float>()
    val effects = Springs.effects<Float>()
    LaunchedEffect(open) {
        val target = if (open) 1f else 0f
        coroutineScope {
            launch { motion.grow.animateTo(target, spatial) }
            motion.fade.animateTo(target, effects)
        }
    }
    return motion
}

/**
 * The add form, opened by a container transform from "+" (HANDOFF §5.2, §9): the black square grows
 * into the full page, keeping rounded corners (24 → 40), and turns page-coloured while the page
 * behind darkens to 55 %. The form is laid out full-screen once and only clipped to the growing
 * rectangle, so the transform never re-measures it.
 */
@Composable
fun AddFormHost(form: AddFormState, motion: FormMotion, today: LocalDate, onSave: () -> Unit, modifier: Modifier = Modifier) {
    val active by remember { derivedStateOf { motion.active } }
    // Edge swipe on the form itself shrinks it (Material predictive back); on release it collapses
    // into its origin as the shrink springs back, so it lands exactly on "+" or the row.
    val back = motion.back
    val spatial = Springs.spatial<Float>()
    LaunchedEffect(form.open) { if (form.open) back.snapTo(0f) else back.animateTo(0f, spatial) }
    if (!form.open && !active) return
    val layered = form.dateOpen || form.sheetOpen || form.noteOpen || form.editTiles
    BackGesture(enabled = form.open && !layered, progress = back, onBack = form::back)
    // The calendar or the category sheet closes on release, without a gesture preview.
    LayerBackHandler(enabled = form.open && layered, onBack = form::back)
    val navBottom = WindowInsets.navigationBars.getBottom(LocalDensity.current).toFloat()

    Box(modifier.fillMaxSize()) {
        // The scrim is hidden under the form once it covers the screen: skip its full-screen fill then.
        Box(Modifier.fillMaxSize().drawBehind { if (!motion.covers) drawRect(CupFinColors.Accent, alpha = 0.55f * motion.fade.value.coerceIn(0f, 1f)) })
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val f = motion.grow.value
                    // From the tapped subscription row, or from "+" (16 dp from the right, 24 dp above
                    // the navigation bar).
                    val o = form.origin
                    val fl = o?.left ?: (size.width - 88.dp.toPx())
                    val ft = o?.top ?: (size.height - navBottom - 96.dp.toPx())
                    val fr = o?.right ?: (size.width - 16.dp.toPx())
                    val fb = o?.bottom ?: (size.height - navBottom - 24.dp.toPx())
                    val r0 = if (o == null) 24f else if (form.originDark) 26f else 22f
                    val rect = RoundRect(
                        left = fl * (1f - f),
                        top = ft * (1f - f),
                        right = fr + (size.width - fr) * f,
                        bottom = fb + (size.height - fb) * f,
                        cornerRadius = CornerRadius((r0 + (40f - r0) * min(1f, f * 2f)).coerceAtLeast(0f).dp.toPx()),
                    )
                    shape = GenericShape { _, _ -> addRoundRect(rect) }
                    clip = true
                    val s = 1f - BACK_SHRINK * back.value.coerceIn(0f, 1f)
                    scaleX = s
                    scaleY = s
                    shadowElevation = 12.dp.toPx()
                    // A white row is already on screen: fade the surface in over it quickly.
                    alpha = if (o == null) 1f else (motion.fade.value * 6f).coerceIn(0f, 1f)
                }
                .drawBehind {
                    val from = if (form.origin == null || form.originDark) CupFinColors.Accent else CupFinColors.Card
                    drawRect(lerp(from, CupFinColors.Page, (motion.fade.value * 1.6f).coerceIn(0f, 1f)))
                }
                // Open: swallow stray taps. Closing: nothing inside reacts any more.
                .then(if (form.open) Modifier.pointerInput(Unit) { detectTapGestures { } } else Modifier.blockTouches()),
        ) {
            Box(
                Modifier.fillMaxSize().graphicsLayer {
                    alpha = ((motion.fade.value - 0.25f) / 0.75f).coerceIn(0f, 1f)
                    compositingStrategy = CompositingStrategy.ModulateAlpha
                },
            ) {
                FormContent(form, today, onSave)
            }
        }
    }
}

private fun Modifier.blockTouches() = pointerInput(Unit) {
    awaitPointerEventScope {
        while (true) awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
    }
}

@Composable
private fun FormContent(form: AddFormState, today: LocalDate, onSave: () -> Unit) {
    val sheet = remember { SheetMotion() }
    val tileEdit = remember { TileEditMotion() }
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val sub = form.mode == FormMode.Subscription
    Box(Modifier.fillMaxSize().onPlaced { tileEdit.root = it }) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(top = 2.dp)) {
            if (sub) {
                // Subscription mode (HANDOFF §11.3): a hero title, and a name field where the switch was;
                // everything below moves down 48 dp.
                Text(
                    if (form.editing != null) "Изменить подписку" else "Новая подписка",
                    style = cupText(26, 800, lineHeight = 40, letterSpacingPx = -0.6f),
                    maxLines = 1,
                    modifier = Modifier.padding(start = 20.dp, end = 64.dp).height(40.dp),
                )
                NameField(form, Modifier.padding(start = 16.dp, top = 8.dp).size(198.dp, 44.dp))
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
            if (!sub) CommentRow(form, Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp))
            // The keypad sits just above Сохранить; on tall screens its keys grow (58 dp under the
            // comment line in the prototype's 844 dp frame) instead of leaving a hole above it.
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(top = 12.dp), contentAlignment = Alignment.BottomCenter) {
                val keyHeight = ((maxHeight - 30.dp) / 4).coerceIn(52.dp, 80.dp)
                Keypad(keyHeight, onKey = form::type, onDelete = { form.backspace() }, modifier = Modifier.padding(horizontal = 16.dp))
            }
            // Room for Сохранить: 28 dp gap, the 72 dp button, 24 dp to the edge.
            Spacer(Modifier.height(124.dp))
        }
        // Above the date pill, which is composed last so its calendar can darken the whole form; the two
        // are never open together.
        CategorySheet(form, sheet, Modifier.zIndex(1f).padding(top = top + 40.dp))
        SaveButton(
            onSave, sheet, enabled = !form.sheetOpen,
            modifier = Modifier.align(Alignment.BottomStart).navigationBarsPadding().padding(start = 16.dp, bottom = 24.dp),
        )
        if (sub && form.editing != null) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = top, end = 13.dp)
                    .size(44.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .clickable(role = Role.Button, onClick = form::askDelete)
                    .semantics { contentDescription = "Удалить подписку" },
                contentAlignment = Alignment.Center,
            ) { PathIcon(TRASH_ICON, size = 22.dp, tint = CupFinColors.Destructive) }
        }
        DateField(
            form, today,
            label = if (sub) subDayLabel(form.subDay, today) else formDateLabel(form.date, today),
            top = top + if (sub) 50.dp else 2.dp,
        )
        if (!sub) NoteOverlay(form, top = top + 188.dp)
        QuickTileEditor(form, tileEdit, top, Modifier.zIndex(2f))
    }
}

/**
 * The amount on the page background with "сум". It must never wrap: the type steps down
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
        Text("сум", style = cupText(20, 800), modifier = Modifier.alignByBaseline())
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
            .drawBehind {
                val w = 2.dp.toPx()
                drawRoundRect(
                    CupFinColors.Disabled,
                    topLeft = Offset(w / 2, w / 2),
                    size = Size(size.width - w, size.height - w),
                    cornerRadius = CornerRadius(20.dp.toPx() - w / 2),
                    style = Stroke(w, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()))),
                )
            }
            // A long press opens the editor too: with nothing pinned it is the only way in.
            .combinedClickable(role = Role.Button, onLongClick = onLongClick, onClick = onClick)
            .semantics { contentDescription = "Ещё $count категорий" },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
    ) {
        PathIcon(MORE_ICON, size = 26.dp, strokeWidth = 3f)
        Text("Ещё $count", style = cupText(12, 700, lineHeight = 16), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Where the navigation pill was. Fades and drops while the category sheet is up. */
@Composable
private fun SaveButton(onSave: () -> Unit, sheet: SheetMotion, enabled: Boolean, modifier: Modifier) {
    val shape = RoundedCornerShape(36.dp)
    Box(
        modifier
            .graphicsLayer {
                val p = sheet.progress
                alpha = 1f - (p * 2.5f).coerceIn(0f, 1f)
                translationY = p * 60.dp.toPx()
            }
            .size(276.dp, 72.dp)
            .shadow(12.dp, shape, ambientColor = CupFinColors.Accent, spotColor = CupFinColors.Accent)
            .background(CupFinColors.Accent, shape)
            .clip(shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onSave),
        contentAlignment = Alignment.Center,
    ) { Text("Сохранить", style = cupText(18, 800), color = Color.White) }
}

@Composable
private fun NameField(form: AddFormState, modifier: Modifier) {
    val focus = LocalFocusManager.current
    BasicTextField(
        state = form.subName,
        modifier = modifier.semantics { contentDescription = "Название подписки" },
        textStyle = cupText(15, 700).copy(color = CupFinColors.Accent),
        lineLimits = TextFieldLineLimits.SingleLine,
        inputTransformation = InputTransformation.maxLengthTrim(MAX_NAME),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
        onKeyboardAction = { focus.clearFocus() },
        cursorBrush = SolidColor(CupFinColors.Accent),
        decorator = { field ->
            Box(
                Modifier.fillMaxSize().clip(RoundedCornerShape(22.dp)).background(CupFinColors.Tonal).padding(horizontal = 18.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (form.subName.text.isEmpty()) Text("Название", style = cupText(15, 700), color = CupFinColors.TextSecondary)
                field()
            }
        },
    )
}
