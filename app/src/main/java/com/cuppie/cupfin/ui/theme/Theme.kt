package com.cuppie.cupfin.ui.theme

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// HANDOFF §4.2: one accent colour (black); neutrals for surfaces and text.
object CupFinColors {
    val Accent = Color(0xFF1B1B1F)
    val Page = Color(0xFFF3F3F9)
    val Card = Color(0xFFFFFFFF)
    val Tonal = Color(0xFFE3E2EA)
    val TonalStrong = Color(0xFFD2D1DA)
    val Track = Color(0xFFECECF2)
    val TrackStrong = Color(0xFFDCDBE6)
    val TextSecondary = Color(0xFF5C5D68)
    val TextTertiary = Color(0xFF45464F)
    val Disabled = Color(0xFFA9AAB5)
    val Destructive = Color(0xFFB3261E)

    /** HANDOFF §10: income amounts. */
    val Income = Color(0xFF0B7A32)

    /** HANDOFF §8.1: green and red that stay readable on the black (selected) row. */
    val OnAccentGreen = Color(0xFF7EE2A0)
    val OnAccentRed = Color(0xFFFF9B93)

    /** HANDOFF §5.2: weekends in both calendars. */
    val Weekend = Color(0xFFCC3D33)

}

private val LightColors = lightColorScheme(
    primary = CupFinColors.Accent,
    onPrimary = Color.White,
    secondary = CupFinColors.Accent,
    onSecondary = Color.White,
    background = CupFinColors.Page,
    onBackground = CupFinColors.Accent,
    surface = CupFinColors.Card,
    onSurface = CupFinColors.Accent,
    surfaceContainer = CupFinColors.Tonal,
    surfaceContainerHigh = CupFinColors.TonalStrong,
    onSurfaceVariant = CupFinColors.TextSecondary,
    outline = CupFinColors.Disabled,
    error = CupFinColors.Destructive,
    onError = Color.White,
)

/** App theme. HANDOFF §5.1: the Expressive motion scheme is the base for all animation. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CupFinTheme(content: @Composable () -> Unit) {
    MaterialExpressiveTheme(
        colorScheme = LightColors,
        motionScheme = MotionScheme.expressive(),
        typography = CupFinTypography,
        content = content,
    )
}
