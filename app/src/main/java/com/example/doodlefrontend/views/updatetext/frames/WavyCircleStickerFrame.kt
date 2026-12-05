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

fun buildWavyCircleFramePath(bounds: RectF): Path {
    val outerR = (min(bounds.width(), bounds.height()) / 2f).coerceAtLeast(0f)
    if (outerR <= 0f) return Path()

    val cx = bounds.centerX()
    val cy = bounds.centerY()
    val waveCount = 12
    val amplitude = outerR * 0.075f
    val midR = outerR - amplitude
    val sampleCount = waveCount * 8
    val xs = FloatArray(sampleCount)
    val ys = FloatArray(sampleCount)

    for (i in 0 until sampleCount) {
        val theta = (2.0 * PI * i) / sampleCount
        val r = midR + amplitude * cos(waveCount * theta)
        xs[i] = cx + (r * cos(theta)).toFloat()
        ys[i] = cy + (r * sin(theta)).toFloat()
    }

    return Path().apply {
        moveTo((xs[sampleCount - 1] + xs[0]) / 2f, (ys[sampleCount - 1] + ys[0]) / 2f)
        for (i in 0 until sampleCount) {
            val next = (i + 1) % sampleCount
            quadTo(xs[i], ys[i], (xs[i] + xs[next]) / 2f, (ys[i] + ys[next]) / 2f)
        }
        close()
    }
}

@Composable
fun WavyCircleFrameOverlay(
    borderColorHex: String?,
    borderWidthFraction: Float = StickerPayload.DEFAULT_BORDER_WIDTH_FRACTION,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.frameBorderModifier(
            frame = StickerFrame.WAVY_CIRCLE,
            borderColorHex = borderColorHex,
            borderWidthFraction = borderWidthFraction,
            cornerRadiusFraction = 0f
        )
    )
}
