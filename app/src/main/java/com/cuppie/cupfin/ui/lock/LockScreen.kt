package com.cuppie.cupfin.ui.lock

import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.cuppie.cupfin.ui.components.PillButton
import com.cuppie.cupfin.ui.layer.consumeTaps
import com.cuppie.cupfin.ui.theme.CupFinColors
import com.cuppie.cupfin.ui.theme.Glyphs
import com.cuppie.cupfin.ui.theme.PathIcon
import com.cuppie.cupfin.ui.theme.Springs
import com.cuppie.cupfin.ui.theme.cupText

/**
 * Covers the app while [lock] is locked and asks for the fingerprint, face or PIN by itself once.
 * If the prompt is dismissed, Разблокировать asks again. Unlocking fades the cover away; then it
 * leaves the composition, so an unlocked app pays nothing for it.
 */
@Composable
fun LockScreen(lock: AppLock) {
    val activity = LocalActivity.current as ComponentActivity
    val alpha = remember { Animatable(if (lock.locked) 1f else 0f) }
    val fadeSpec = Springs.effects<Float>()
    LaunchedEffect(lock.locked) {
        if (lock.locked) alpha.snapTo(1f) else alpha.animateTo(0f, fadeSpec)
    }
    val shown by remember { derivedStateOf { lock.locked || alpha.value > 0f } }
    if (!shown) return

    fun ask() {
        // The screen lock was removed since: there is nothing left to check against.
        if (!lock.available(activity)) {
            lock.unlock()
            return
        }
        lock.authenticate(activity) { ok -> if (ok) lock.unlock() }
    }
    LifecycleResumeEffect(lock.locked) {
        if (lock.locked && lock.askOnShow) {
            lock.askOnShow = false
            ask()
        }
        onPauseOrDispose { }
    }
    // Registered last, so back leaves the app instead of reaching a sheet under the cover.
    BackHandler(enabled = lock.locked) { activity.moveTaskToBack(true) }

    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer { this.alpha = alpha.value.coerceIn(0f, 1f) }
            .background(CupFinColors.Page)
            .consumeTaps(),
    ) {
        Column(
            Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(Modifier.size(72.dp).background(CupFinColors.Accent, CircleShape), contentAlignment = Alignment.Center) {
                PathIcon(Glyphs.Lock, size = 30.dp, tint = CupFinColors.OnAccent)
            }
            Text("CupFin", style = cupText(22, 800, letterSpacingPx = -0.3f))
        }
        PillButton(
            "Разблокировать",
            onClick = { if (lock.locked) ask() },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(start = 24.dp, end = 24.dp, bottom = 24.dp)
                .fillMaxWidth(),
            height = 56.dp,
            style = cupText(16, 800),
        )
    }
}
