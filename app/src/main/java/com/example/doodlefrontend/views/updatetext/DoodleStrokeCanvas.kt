package com.example.doodlefrontend.views.updatetext

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.doodlefrontend.model.DoodleStroke
import com.example.doodlefrontend.utils.DoodleColorUtils

fun DrawScope.drawDoodleStrokes(
    strokes: List<DoodleStroke>,
    boxSidePx: Float = size.minDimension
) {
    if (boxSidePx <= 0f) return
    strokes.forEach { stroke ->
        val points = stroke.points
        if (points.isEmpty()) return@forEach
        val strokeColor = DoodleColorUtils.parseColor(stroke.colorHex, Color.Black)
        val strokePx = (stroke.strokeWidthFraction * boxSidePx).coerceAtLeast(1f)
        if (points.size == 1) {
            val p = points.first()
            drawCircle(
                color = strokeColor,
                radius = strokePx / 2f,
                center = Offset(p.x * boxSidePx, p.y * boxSidePx)
            )
        } else {
            val path = Path().apply {
                val first = points.first()
                moveTo(first.x * boxSidePx, first.y * boxSidePx)
                for (i in 1 until points.size) {
                    val p = points[i]
                    lineTo(p.x * boxSidePx, p.y * boxSidePx)
                }
            }
            drawPath(
                path = path,
                color = strokeColor,
                style = Stroke(
                    width = strokePx,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }
    }
}
