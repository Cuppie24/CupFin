package com.cuppie.cupfin.ui.common

import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import com.cuppie.cupfin.ui.theme.Springs
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/**
 * Predictive back (Android 14+): while the edge swipe is held, [progress] follows it from 0 to 1 so
 * the caller can shrink what is about to close; releasing calls [onBack], cancelling springs
 * [progress] back to 0 on the default spatial spring. Where the system reports back only on release,
 * [progress] stays 0 and [onBack] runs as before.
 *
 * The handler is registered only while [enabled], so the layer opened last always takes back first
 * (the system asks the most recently added handler), whatever order the layers were composed in.
 */
@Composable
fun BackGesture(enabled: Boolean, progress: Animatable<Float, AnimationVector1D>, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    val spring = Springs.spatial<Float>()
    val back by rememberUpdatedState(onBack)
    if (!enabled) return
    PredictiveBackHandler(true) { events ->
        try {
            events.collect { progress.snapTo(it.progress) }
            back()
        } catch (e: CancellationException) {
            scope.launch { progress.animateTo(0f, spring) }
            throw e
        }
    }
}

/** Back on release only, registered while [enabled] so the layer opened last takes it first. */
@Composable
fun LayerBackHandler(enabled: Boolean, onBack: () -> Unit) {
    if (enabled) BackHandler(true, onBack)
}
