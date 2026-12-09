package com.cuppie.cupfin.ui.theme

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.spring
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable

/**
 * The only animation specs the app uses (HANDOFF §5.1), all read from the theme's Expressive motion
 * scheme so the values are Material's own tokens rather than hand-copied numbers.
 *
 * - Position, size, shape → spatial (may overshoot).
 * - Colour, opacity, counting numbers → effects (never overshoot), on a separate spring from any
 *   size change of the same element.
 *
 * Same component ⇒ same spec, always.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
object Springs {
    /** Small things: keys, switches, tab indicator, bars. */
    @Composable @ReadOnlyComposable
    fun <T> spatialFast(): FiniteAnimationSpec<T> = MaterialTheme.motionScheme.fastSpatialSpec()

    /** Sheets, panels, form expansion, page slides. */
    @Composable @ReadOnlyComposable
    fun <T> spatial(): FiniteAnimationSpec<T> = MaterialTheme.motionScheme.defaultSpatialSpec()

    /** Other slow values. */
    @Composable @ReadOnlyComposable
    fun <T> spatialSlow(): FiniteAnimationSpec<T> = MaterialTheme.motionScheme.slowSpatialSpec()

    /** The category ring's sweep and segment values: slower on purpose (HANDOFF §5.1, "make the ring animation slower"). */
    fun <T> ring(): FiniteAnimationSpec<T> = spring(dampingRatio = 0.9f, stiffness = 90f)

    /** A highlight that lingers as it fades (История's row from Главная): no bounce, ≈1 s, slower than [effectsSlow] on purpose. */
    fun <T> fadeAway(): FiniteAnimationSpec<T> = spring(dampingRatio = 1f, stiffness = 25f)

    /** Colour and opacity. */
    @Composable @ReadOnlyComposable
    fun <T> effects(): FiniteAnimationSpec<T> = MaterialTheme.motionScheme.defaultEffectsSpec()

    /** Counting numbers, page cross-fades. */
    @Composable @ReadOnlyComposable
    fun <T> effectsSlow(): FiniteAnimationSpec<T> = MaterialTheme.motionScheme.slowEffectsSpec()
}
