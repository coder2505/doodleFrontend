package com.example.doodlefrontend.views.updatetext.frames

import android.graphics.Path
import android.graphics.RectF
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.doodlefrontend.model.StickerFrame
import com.example.doodlefrontend.model.StickerPayload
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

fun buildStarFramePath(bounds: RectF): Path {
    val outerR = (min(bounds.width(), bounds.height()) / 2f).coerceAtLeast(0f)
    if (outerR <= 0f) return Path()

    val innerR = outerR * 0.52f
    val cx = bounds.centerX()
    val cy = bounds.centerY() + outerR * 0.09f
    val vertexCount = 10
    val xs = FloatArray(vertexCount)
    val ys = FloatArray(vertexCount)

    for (i in 0 until vertexCount) {
        val r = if (i % 2 == 0) outerR else innerR
        val angle = -PI / 2.0 + i * (PI / 5.0)
        xs[i] = cx + (r * cos(angle)).toFloat()
        ys[i] = cy + (r * sin(angle)).toFloat()
    }

    return Path().apply {
        for (i in 0 until vertexCount) {
            val prev = (i + vertexCount - 1) % vertexCount
            val next = (i + 1) % vertexCount
            val round = if (i % 2 == 0) 0.22f else 0.18f

            val inX = xs[i] + (xs[prev] - xs[i]) * round
            val inY = ys[i] + (ys[prev] - ys[i]) * round
            val outX = xs[i] + (xs[next] - xs[i]) * round
            val outY = ys[i] + (ys[next] - ys[i]) * round

            if (i == 0) moveTo(inX, inY) else lineTo(inX, inY)
            quadTo(xs[i], ys[i], outX, outY)
        }
        close()
    }
}

@Composable
fun StarFrameOverlay(
    borderColorHex: String?,
    borderWidthFraction: Float = StickerPayload.DEFAULT_BORDER_WIDTH_FRACTION,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.frameBorderModifier(
            frame = StickerFrame.STAR,
            borderColorHex = borderColorHex,
            borderWidthFraction = borderWidthFraction,
            cornerRadiusFraction = 0f
        )
    )
}
