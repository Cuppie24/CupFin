package com.cuppie.cupfin.ui.theme

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

/** HANDOFF §4.2: every colour is a role; light and dark are two values of the same roles. */
@Immutable
class Palette(
    val ink: Color,
    val onInk: Color,
    val onInk2: Color,
    val surface: Color,
    val bg: Color,
    val s2: Color,
    val ink2: Color,
    val ink3: Color,
    val line: Color,
    val track: Color,
    val knob: Color,
    val ece: Color,
    val dcd: Color,
    val red: Color,
    val green: Color,
    val onInkRed: Color,
    val onInkGreen: Color,
    val wk: Color,
    val warnBg: Color,
    val warnInk: Color,
    val holdBg: Color,
    val scrim: Color,
    val isDark: Boolean,
)

val LightPalette = Palette(
    ink = Color(0xFF1B1B1F), onInk = Color(0xFFFFFFFF), onInk2 = Color(0xFFE3E2EA),
    surface = Color(0xFFFFFFFF), bg = Color(0xFFF3F3F9), s2 = Color(0xFFE3E2EA),
    ink2 = Color(0xFF5C5D68), ink3 = Color(0xFF45464F), line = Color(0xFFA9AAB5),
    track = Color(0xFFD2D1DA), knob = Color(0xFFFFFFFF), ece = Color(0xFFECECF2), dcd = Color(0xFFDCDBE6),
    red = Color(0xFFB3261E), green = Color(0xFF0B7A32), onInkRed = Color(0xFFFF9B93), onInkGreen = Color(0xFF7EE2A0),
    wk = Color(0xFFCC3D33), warnBg = Color(0xFFFBE9E7), warnInk = Color(0xFF8C1D18), holdBg = Color(0xFFF4C7C3),
    scrim = Color(0xFF1B1B1F), isDark = false,
)

val DarkPalette = Palette(
    ink = Color(0xFFE9E8F2), onInk = Color(0xFF16161A), onInk2 = Color(0xFF45464F),
    surface = Color(0xFF1F1F25), bg = Color(0xFF111115), s2 = Color(0xFF2D2D35),
    ink2 = Color(0xFFA3A4B1), ink3 = Color(0xFFC3C4CF), line = Color(0xFF5E5F6B),
    track = Color(0xFF45454E), knob = Color(0xFF16161A), ece = Color(0xFF2A2A31), dcd = Color(0xFF3A3A43),
    red = Color(0xFFFFB4AB), green = Color(0xFF78DC94), onInkRed = Color(0xFFB3261E), onInkGreen = Color(0xFF0B7A32),
    wk = Color(0xFFFF8A80), warnBg = Color(0xFF3A1B19), warnInk = Color(0xFFFFDAD6), holdBg = Color(0xFF5A2622),
    scrim = Color(0xFF000000), isDark = true,
)

/**
 * The colour roles under the app's own names. Each reads the current [palette], a snapshot state, so a
 * theme switch redraws exactly what uses a colour and nothing else; between switches a read costs a
 * field access. "Ink is the only accent" (HANDOFF §4.2): in dark the accent is the near-white ink.
 */
object CupFinColors {
    var palette by mutableStateOf(LightPalette)

    /** ink: text and the accent fill (black buttons, selected chips, switches on, the black cards). */
    val Accent: Color get() = palette.ink

    /** onInk: text and icons on the accent. */
    val OnAccent: Color get() = palette.onInk

    /** onInk2: secondary text on a selected (accent) row. */
    val OnAccent2: Color get() = palette.onInk2

    /** bg: the page; inputs inside sheets. */
    val Page: Color get() = palette.bg

    /** surface: cards, sheets, dialogs. */
    val Card: Color get() = palette.surface

    /** s2: fields, unselected chips, nav bar, category tile backs. */
    val Tonal: Color get() = palette.s2

    /** track: switch off-track. */
    val TonalStrong: Color get() = palette.track
    val Knob: Color get() = palette.knob

    /** ece / dcd: progress tracks, the empty money in/out bar. */
    val Track: Color get() = palette.ece
    val TrackStrong: Color get() = palette.dcd

    val TextSecondary: Color get() = palette.ink2
    val TextTertiary: Color get() = palette.ink3

    /** line: handles, dashed outlines, chevrons. */
    val Disabled: Color get() = palette.line

    val Destructive: Color get() = palette.red

    /** HANDOFF §10: income amounts. */
    val Income: Color get() = palette.green

    /** HANDOFF §8.1: green and red that stay readable on the accent (selected) row. */
    val OnAccentGreen: Color get() = palette.onInkGreen
    val OnAccentRed: Color get() = palette.onInkRed

    /** HANDOFF §5.2: weekends in both calendars. */
    val Weekend: Color get() = palette.wk

    /** The red alert box and the hold-to-delete button. */
    val WarnBg: Color get() = palette.warnBg
    val WarnInk: Color get() = palette.warnInk
    val HoldBg: Color get() = palette.holdBg

    /** Dimming behind sheets and dialogs (same opacities in both themes). */
    val Scrim: Color get() = palette.scrim

    /** Shadows keep their light-theme colour; in dark they are barely visible, which is intended. */
    val Shadow = Color(0xFF1B1B1F)
}

/** App theme. HANDOFF §5.1: the Expressive motion scheme is the base for all animation. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CupFinTheme(content: @Composable () -> Unit) {
    val p = CupFinColors.palette
    val scheme = if (p.isDark) {
        darkColorScheme(
            primary = p.ink, onPrimary = p.onInk, secondary = p.ink, onSecondary = p.onInk,
            background = p.bg, onBackground = p.ink, surface = p.surface, onSurface = p.ink,
            surfaceContainer = p.s2, surfaceContainerHigh = p.track, onSurfaceVariant = p.ink2,
            outline = p.line, error = p.red, onError = p.onInk,
        )
    } else {
        lightColorScheme(
            primary = p.ink, onPrimary = p.onInk, secondary = p.ink, onSecondary = p.onInk,
            background = p.bg, onBackground = p.ink, surface = p.surface, onSurface = p.ink,
            surfaceContainer = p.s2, surfaceContainerHigh = p.track, onSurfaceVariant = p.ink2,
            outline = p.line, error = p.red, onError = p.onInk,
        )
    }
    MaterialExpressiveTheme(
        colorScheme = scheme,
        motionScheme = MotionScheme.expressive(),
        typography = CupFinTypography,
    ) {
        // Text without a colour of its own is ink, in both themes.
        CompositionLocalProvider(LocalContentColor provides p.ink, content = content)
    }
}
