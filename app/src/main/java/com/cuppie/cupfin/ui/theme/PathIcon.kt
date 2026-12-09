package com.cuppie.cupfin.ui.theme

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The prototype's icons are stroked SVG paths on a 24×24 grid. They are parsed once per
 * (path, stroke width) and cached, so drawing an icon never re-parses.
 */
object PathIcons {
    private val cache = HashMap<Pair<String, Float>, ImageVector>()

    fun vector(pathData: String, strokeWidth: Float): ImageVector = cache.getOrPut(pathData to strokeWidth) {
        ImageVector.Builder(defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
            .addPath(
                pathData = PathParser().parsePathString(pathData).toNodes(),
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = strokeWidth,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
            .build()
    }
}

/** A stroked path icon tinted with [tint]. Decorative: the surrounding control carries the label. */
@Composable
fun PathIcon(
    pathData: String,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
    strokeWidth: Float = 2.2f,
    tint: Color = CupFinColors.Accent,
) {
    val vector = remember(pathData, strokeWidth) { PathIcons.vector(pathData, strokeWidth) }
    Icon(vector, contentDescription = null, modifier = modifier.size(size), tint = tint)
}

/** Shared icon paths that are not categories. */
object Glyphs {
    const val Home = "M3 11l9-8 9 8v9a2 2 0 0 1-2 2h-4v-6H9v6H5a2 2 0 0 1-2-2z"
    const val History = "M12 7v5l3 2M3.5 12a8.5 8.5 0 1 0 2.6-6.1M3 4v4h4"
    const val Subscriptions = "M5 10h14a2 2 0 0 1 2 2v7a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-7a2 2 0 0 1 2-2zM6 6.5h12M8.5 3h7"
    const val Plus = "M12 5v14M5 12h14"
    const val Eye = "M2 12s3.5-7 10-7 10 7 10 7-3.5 7-10 7S2 12 2 12zM12 15a3 3 0 1 0 0-6 3 3 0 0 0 0 6z"
    const val EyeOff = "M3 3l18 18M10.6 5.1A10.4 10.4 0 0 1 12 5c6.5 0 10 7 10 7a17 17 0 0 1-3.1 4M6.6 6.6C3.9 8.4 2 12 2 12s3.5 7 10 7c1.9 0 3.6-.6 5-1.4M9.9 9.9a3 3 0 0 0 4.2 4.2"
    const val Minus = "M5 12h14"
    const val ChevronDown = "M6 9l6 6 6-6"
    const val ChevronRight = "M9 5l7 7-7 7"
    const val Cloud = "M7 18a4 4 0 0 1-.6-7.96A6 6 0 0 1 18 9a4.5 4.5 0 0 1-.5 9zM12 11v5M9.5 13.5L12 11l2.5 2.5"
    const val Export = "M12 15V4M7 9l5-5 5 5M5 20h14"
    const val Import = "M12 4v11M7 10l5 5 5-5M5 20h14"
    const val ChevronLeft = "M15 5l-7 7 7 7"
    const val Filter = "M4 7h10M18 7h2M4 17h2M10 17h10M16 4.5v5M8 14.5v5"
    const val Close = "M6 6l12 12M18 6L6 18"
    const val Lines = "M4 6h16M4 12h16M4 18h16"
    const val Gear = "M12 15a3 3 0 1 0 0-6 3 3 0 0 0 0 6zM19.4 15a1.7 1.7 0 0 0 .3 1.8l.1.1a2 2 0 1 1-2.8 2.8l-.1-.1a1.7 1.7 0 0 0-1.8-.3 1.7 1.7 0 0 0-1 1.5V21a2 2 0 1 1-4 0v-.1a1.7 1.7 0 0 0-1.1-1.5 1.7 1.7 0 0 0-1.8.3l-.1.1a2 2 0 1 1-2.8-2.8l.1-.1a1.7 1.7 0 0 0 .3-1.8 1.7 1.7 0 0 0-1.5-1H3a2 2 0 1 1 0-4h.1a1.7 1.7 0 0 0 1.5-1.1 1.7 1.7 0 0 0-.3-1.8l-.1-.1a2 2 0 1 1 2.8-2.8l.1.1a1.7 1.7 0 0 0 1.8.3h.1a1.7 1.7 0 0 0 1-1.5V3a2 2 0 1 1 4 0v.1a1.7 1.7 0 0 0 1 1.5 1.7 1.7 0 0 0 1.8-.3l.1-.1a2 2 0 1 1 2.8 2.8l-.1.1a1.7 1.7 0 0 0-.3 1.8v.1a1.7 1.7 0 0 0 1.5 1H21a2 2 0 1 1 0 4h-.1a1.7 1.7 0 0 0-1.5 1z"
    const val Trash = "M4 7h16M10 11v6M14 11v6M6 7l1 12a2 2 0 0 0 2 2h6a2 2 0 0 0 2-2l1-12M9 7V4h6v3"
    const val More = "M6 12h.01M12 12h.01M18 12h.01"
    const val Note = "M4 5h16v11H9l-5 4z"
    const val Check = "M5 12l5 5 9-10"
    const val Calendar = "M5 6h14a1 1 0 0 1 1 1v12a1 1 0 0 1-1 1H5a1 1 0 0 1-1-1V7a1 1 0 0 1 1-1zM4 10h16M8 3v4M16 3v4"
    const val Backspace = "M9 6h11v12H9l-5-6zM13 10l4 4M17 10l-4 4"
    const val Clock = "M12 21a9 9 0 1 0 0-18 9 9 0 0 0 0 18zM12 7v5l3 2"
    const val Lock = "M7 11V8a5 5 0 0 1 10 0v3M6 11h12a1 1 0 0 1 1 1v8a1 1 0 0 1-1 1H6a1 1 0 0 1-1-1v-8a1 1 0 0 1 1-1zM12 15v2"
    const val Wallet = "M3 7a2 2 0 0 1 2-2h13v4M3 7v11a2 2 0 0 0 2 2h15V9H5a2 2 0 0 1-2-2zM16 14h.01"
    const val Categories = "M4 4h6v6H4zM14 4h6v6h-6zM4 14h6v6H4zM14 14h6v6h-6z"
    const val Templates = "M12 3l9 5-9 5-9-5zM3 13l9 5 9-5"
    const val Transfer = "M7 7h12l-3-3M17 17H5l3 3"
    const val Pencil = "M4 20h4L19 9a2.8 2.8 0 0 0-4-4L4 16v4zM13.5 6.5l4 4"
    const val Warning = "M12 3l10 18H2zM12 10v5M12 18h.01"
}
