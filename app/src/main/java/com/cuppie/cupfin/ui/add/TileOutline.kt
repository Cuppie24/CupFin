package com.cuppie.cupfin.ui.add

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

/**
 * The dashed outline of a 20 dp-rounded tile (2 dp stroke, 6 on / 4 off): "Ещё" and the free places in
 * the quick-tile editor. Drawn inside [topLeft] + [size] (the whole draw area by default).
 */
fun DrawScope.dashedTile(color: Color, topLeft: Offset = Offset.Zero, size: Size = this.size, alpha: Float = 1f) {
    val w = 2.dp.toPx()
    drawRoundRect(
        color,
        topLeft = topLeft + Offset(w / 2, w / 2),
        size = Size(size.width - w, size.height - w),
        cornerRadius = CornerRadius(20.dp.toPx() - w / 2),
        style = Stroke(w, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()))),
        alpha = alpha,
    )
}
