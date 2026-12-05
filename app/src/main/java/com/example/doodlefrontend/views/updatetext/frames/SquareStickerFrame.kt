package com.example.doodlefrontend.views.updatetext.frames

import android.graphics.Path
import android.graphics.RectF
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.doodlefrontend.model.StickerFrame
import com.example.doodlefrontend.model.StickerPayload
import kotlin.math.min

fun buildSquareFramePath(bounds: RectF, cornerRadiusFraction: Float = 0.08f): Path {
    val side = min(bounds.width(), bounds.height()).coerceAtLeast(0f)
    val half = side / 2f
    val rect = RectF(bounds.centerX() - half, bounds.centerY() - half, bounds.centerX() + half, bounds.centerY() + half)
    val radius = (side * cornerRadiusFraction.coerceIn(0f, 0.45f)).coerceAtLeast(0f)
    return Path().apply {
        addRoundRect(rect, radius, radius, Path.Direction.CW)
    }
}

@Composable
fun SquareFrameOverlay(
    borderColorHex: String?,
    borderWidthFraction: Float = StickerPayload.DEFAULT_BORDER_WIDTH_FRACTION,
    cornerRadiusFraction: Float = 0.08f,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.frameBorderModifier(
            frame = StickerFrame.SQUARE,
            borderColorHex = borderColorHex,
            borderWidthFraction = borderWidthFraction,
            cornerRadiusFraction = cornerRadiusFraction
        )
    )
}
