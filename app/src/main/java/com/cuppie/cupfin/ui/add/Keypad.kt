package com.cuppie.cupfin.ui.add

import androidx.compose.runtime.getValue
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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

private val rows = listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"))

/**
 * Custom keypad: 1–9; then 000 and the "," separator sharing the first column, 0 and backspace.
 * Keys have no background; pressing shows a soft grey rounded square at once, which springs out to a pill while fading. Holding backspace
 * deletes on touch-down, then after 400 ms one digit every 90 ms.
 */
@Composable
fun Keypad(keyHeight: Dp, onKey: (String) -> Unit, onDelete: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { k -> DigitKey(k, keyHeight, onKey, Modifier.weight(1f)) }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            // 000 and "," split the first column, so the 0 and backspace stay under 8 and 9.
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                DigitKey("000", keyHeight, onKey, Modifier.weight(1f), size = 22)
                Key("Запятая", keyHeight, repeat = false, onFire = { onKey(",") }, modifier = Modifier.weight(1f)) {
                    Text(",", style = cupText(28, 700, tabular = true))
                }
            }
            DigitKey("0", keyHeight, onKey, Modifier.weight(1f))
            Key("Стереть", keyHeight, repeat = true, onFire = onDelete, modifier = Modifier.weight(1f)) {
                PathIcon(Glyphs.Backspace, size = 26.dp)
            }
        }
    }
}

@Composable
private fun DigitKey(k: String, height: Dp, onKey: (String) -> Unit, modifier: Modifier, size: Int = 28) {
    Key(k, height, repeat = false, onFire = { onKey(k) }, modifier = modifier) {
        Text(k, style = cupText(size, 700, tabular = true))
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
