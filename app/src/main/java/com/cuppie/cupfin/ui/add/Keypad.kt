package com.cuppie.cupfin.ui.add

import androidx.compose.runtime.getValue
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import kotlin.math.roundToInt
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.cuppie.cupfin.ui.theme.CupFinColors
import com.cuppie.cupfin.ui.theme.Glyphs
import com.cuppie.cupfin.ui.theme.PathIcon
import com.cuppie.cupfin.ui.theme.Springs
import com.cuppie.cupfin.ui.theme.cupText
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/** Grid cell of each key, in the order the keys are written: column, row, column span, row span. */
private val cells = listOf(
    Cell(0f, 0), Cell(1f, 0), Cell(2f, 0), Cell(3f, 0), //  1 2 3 C
    Cell(0f, 1), Cell(1f, 1), Cell(2f, 1), Cell(3f, 1, rows = 2), // 4 5 6 Стереть (tall)
    Cell(0f, 2), Cell(1f, 2), Cell(2f, 2), //               7 8 9
    Cell(0f, 3, 1.5f), Cell(1.5f, 3, 1.5f), Cell(3f, 3), // 0 and 000 share three columns, ","
)

private class Cell(val col: Float, val row: Int, val cols: Float = 1f, val rows: Int = 1)

private val GAP = 10.dp

/** The right column (C, backspace, ",") is this much of a digit column's width. */
private const val SIDE = 0.6f

/**
 * Custom keypad, four columns like a calculator, the last one narrower ([SIDE]): 1–9 on the left with 0 and 000 sharing the row
 * under them; on the right C (clears the whole amount), a tall backspace and ",". Keys sit on a light
 * grey rounded square; pressing darkens it at once, which springs out to a pill while fading. Holding backspace deletes on
 * touch-down, then after 400 ms one digit every 90 ms.
 */
@Composable
fun Keypad(keyHeight: Dp, onKey: (String) -> Unit, onDelete: () -> Unit, onClear: () -> Unit, modifier: Modifier = Modifier) {
    Layout(
        content = {
            for (k in listOf("1", "2", "3")) DigitKey(k, keyHeight, onKey, Modifier)
            Key("Очистить", keyHeight, repeat = false, onFire = onClear, modifier = Modifier) {
                Text("C", style = cupText(28, 700))
            }
            for (k in listOf("4", "5", "6")) DigitKey(k, keyHeight, onKey, Modifier)
            Key("Стереть", keyHeight * 2 + GAP, repeat = true, onFire = onDelete, modifier = Modifier) {
                PathIcon(Glyphs.Backspace, size = 26.dp)
            }
            for (k in listOf("7", "8", "9", "0", "000")) DigitKey(k, keyHeight, onKey, Modifier)
            Key("Запятая", keyHeight, repeat = false, onFire = { onKey(",") }, modifier = Modifier) {
                Text(",", style = cupText(28, 700, tabular = true))
            }
        },
        modifier = modifier,
    ) { measurables, constraints ->
        val gap = GAP.roundToPx()
        val h = keyHeight.roundToPx()
        val width = constraints.maxWidth
        val w = (width - 3 * gap) / (3 + SIDE) // a digit column
        fun x(col: Float) = (col * (w + gap)).roundToInt()
        fun y(row: Int) = row * (h + gap)
        val placeables = measurables.mapIndexed { i, m ->
            val c = cells[i]
            val cw = if (c.col >= 3f) width - x(3f) else x(c.col + c.cols) - gap - x(c.col)
            val ch = c.rows * h + (c.rows - 1) * gap
            m.measure(Constraints.fixed(cw, ch))
        }
        layout(width, 4 * h + 3 * gap) {
            placeables.forEachIndexed { i, p -> p.place(x(cells[i].col), y(cells[i].row)) }
        }
    }
}

@Composable
private fun DigitKey(k: String, height: Dp, onKey: (String) -> Unit, modifier: Modifier) {
    Key(k, height, repeat = false, onFire = { onKey(k) }, modifier = modifier) {
        Text(k, style = cupText(28, 700, tabular = true))
    }
}

@Composable
private fun Key(
    label: String,
    height: Dp,
    repeat: Boolean,
    onFire: () -> Unit,
    modifier: Modifier,
    content: @Composable () -> Unit,
) {
    val shape = remember { Animatable(0f) }
    val fade = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val fast = Springs.spatialFast<Float>()
    val effects = Springs.effects<Float>()
    val fire by rememberUpdatedState(onFire)

    Box(
        modifier
            .height(height)
            .drawBehind {
                // At rest: a light grey key with 16 dp corners.
                drawRoundRect(CupFinColors.Track, cornerRadius = CornerRadius(16.dp.toPx()))
                // Pressed: 16 dp corners at 12 % black; released: out to a 35 dp pill, fading.
                val r = maxOf(8f, 35f + (16f - 35f) * shape.value)
                drawRoundRect(
                    CupFinColors.Accent.copy(alpha = 0.12f * fade.value.coerceIn(0f, 1f)),
                    cornerRadius = CornerRadius(r.dp.toPx()),
                )
            }
            .pointerInput(repeat) {
                detectTapGestures(onPress = {
                    scope.launch { shape.snapTo(1f) }
                    scope.launch { fade.snapTo(1f) }
                    val repeater = if (repeat) {
                        scope.launch {
                            fire()
                            delay(400)
                            while (isActive) {
                                fire()
                                delay(90)
                            }
                        }
                    } else {
                        null
                    }
                    val released = tryAwaitRelease()
                    repeater?.cancel()
                    if (!repeat && released) fire()
                    scope.launch { shape.animateTo(0f, fast) }
                    scope.launch { fade.animateTo(0f, effects) }
                })
            }
            .semantics {
                role = Role.Button
                contentDescription = label
                onClick { fire(); true }
            },
        contentAlignment = Alignment.Center,
    ) { content() }
}
