package com.example.doodlefrontend.views.updatetext.frames

import android.graphics.Path
import android.graphics.RectF
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.doodlefrontend.model.StickerFrame
import com.example.doodlefrontend.model.StickerPayload
import kotlin.math.min

fun buildCircleFramePath(bounds: RectF): Path {
    val radius = (min(bounds.width(), bounds.height()) / 2f).coerceAtLeast(0f)
    return Path().apply {
        addCircle(bounds.centerX(), bounds.centerY(), radius, Path.Direction.CW)
    }
}

@Composable
fun CircleFrameOverlay(
    borderColorHex: String?,
    borderWidthFraction: Float = StickerPayload.DEFAULT_BORDER_WIDTH_FRACTION,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.frameBorderModifier(
            frame = StickerFrame.CIRCLE,
            borderColorHex = borderColorHex,
            borderWidthFraction = borderWidthFraction,
            cornerRadiusFraction = 0f
        )
    )
}
