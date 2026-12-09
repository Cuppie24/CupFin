package com.cuppie.cupfin.widget

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.createFontFamilyResolver
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import com.cuppie.cupfin.domain.Headline
import com.cuppie.cupfin.ui.home.RING_BADGE
import com.cuppie.cupfin.ui.home.RING_ICON
import com.cuppie.cupfin.ui.home.RING_REACH
import com.cuppie.cupfin.ui.home.badgeCentre
import com.cuppie.cupfin.ui.home.drawRingSegments
import com.cuppie.cupfin.ui.home.finishedSegments
import com.cuppie.cupfin.ui.theme.Palette
import com.cuppie.cupfin.ui.theme.cupText

/** One ring segment for the widget: its amount, colour and icon path. */
class Slice(val amount: Long, val color: Color, val icon: String)

/**
 * Bitmaps for the widgets. A widget cannot draw, so the ring and the stroked icons are drawn here with
 * the app's own drawing code and shown as images.
 */
object WidgetArt {
    private fun bitmap(context: Context, w: Int, h: Int, draw: DrawScope.() -> Unit): Bitmap {
        val bmp = Bitmap.createBitmap(w.coerceAtLeast(1), h.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        val density = Density(context.resources.displayMetrics.density, 1f)
        CanvasDrawScope().draw(density, LayoutDirection.Ltr, Canvas(bmp.asImageBitmap()), Size(w.toFloat(), h.toFloat()), draw)
        return bmp
    }

    /**
     * The category ring of Главная (HANDOFF §8.3), finished, [sizePx] square, on a transparent background:
     * the rims are cut out, so it sits on the widget's card exactly as on the app's. Badges on the segments
     * that hold one; [centre] (the month's expenses) in the hole unless null.
     */
    fun ring(context: Context, sizePx: Int, slices: List<Slice>, p: Palette, centre: Headline?): Bitmap = bitmap(context, sizePx, sizePx) {
        val k = sizePx / (2 * RING_REACH)
        val c = sizePx / 2f
        val segs = finishedSegments(slices.map { it.amount })
        if (segs.isEmpty()) return@bitmap
        drawRingSegments(segs, k, c, c, closed = true, rim = Color.Black, rimBlend = BlendMode.Clear) { slices[it.slot].color }
        for (s in segs) {
            val at = badgeCentre(s, k, c, c) ?: continue
            drawCircle(p.onInk, RING_BADGE * k, at)
            icon(slices[s.slot].icon, p.ink, RING_ICON * k, at - Offset(RING_ICON * k / 2, RING_ICON * k / 2), 2.5f)
        }
        if (centre != null) {
            // As in the app's hole: the number 24 units above the centre, the unit 6 below; type scaled with the ring.
            val measurer = TextMeasurer(createFontFamilyResolver(context), this, LayoutDirection.Ltr)
            val s = k / density
            val number = measurer.measure(centre.number, cupText(26, 800, letterSpacingPx = -0.8f, tabular = true).copy(color = p.ink, fontSize = (26 * s).sp, lineHeight = (30 * s).sp))
            val unit = measurer.measure(centre.unit, cupText(12, 700).copy(color = p.ink2, fontSize = (12 * s).sp))
            drawText(number, topLeft = Offset(c - number.size.width / 2f, c - 24 * k))
            drawText(unit, topLeft = Offset(c - unit.size.width / 2f, c + 6 * k))
        }
    }

    /** A stroked 24-unit path icon, [sizePx] square, in [color]. */
    fun icon(context: Context, path: String, color: Color, sizePx: Int, stroke: Float = 2.2f): Bitmap = bitmap(context, sizePx, sizePx) {
        icon(path, color, sizePx.toFloat(), Offset.Zero, stroke)
    }

    private fun DrawScope.icon(path: String, color: Color, sizePx: Float, topLeft: Offset, stroke: Float) {
        val p = PathParser().parsePathString(path).toPath()
        translate(topLeft.x, topLeft.y) {
            scale(sizePx / 24f, pivot = Offset.Zero) {
                drawPath(p, color, style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
    }
}
