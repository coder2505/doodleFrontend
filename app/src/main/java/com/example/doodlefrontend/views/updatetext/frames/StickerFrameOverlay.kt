package com.example.doodlefrontend.views.updatetext.frames

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.min
import com.example.doodlefrontend.model.StickerFrame
import com.example.doodlefrontend.model.StickerPayload
import com.example.doodlefrontend.utils.DoodleColorUtils
import kotlin.math.max
import kotlin.math.min

data class StickerImageTransform(
    val baseScaleX: Float,
    val baseScaleY: Float,
    val scale: Float,
    val offsetX: Float,
    val offsetY: Float
)

fun clampStickerImageTransform(
    aspectRatio: Float,
    offsetX: Float,
    offsetY: Float,
    scale: Float
): StickerImageTransform {
    val safeAspect = aspectRatio.takeIf { it.isFinite() && it > 0.05f } ?: 1f
    val baseScaleX = max(1f, safeAspect)
    val baseScaleY = max(1f, 1f / safeAspect)
    val safeScale = scale.takeIf { it.isFinite() }?.coerceIn(1f, 3f) ?: 1f
    val maxX = ((baseScaleX * safeScale) - 1f).coerceAtLeast(0f) / 2f
    val maxY = ((baseScaleY * safeScale) - 1f).coerceAtLeast(0f) / 2f
    val safeX = offsetX.takeIf { it.isFinite() }?.coerceIn(-maxX, maxX) ?: 0f
    val safeY = offsetY.takeIf { it.isFinite() }?.coerceIn(-maxY, maxY) ?: 0f
    return StickerImageTransform(baseScaleX, baseScaleY, safeScale, safeX, safeY)
}

fun buildFramePath(
    frame: StickerFrame,
    bounds: RectF,
    cornerRadiusFraction: Float = 0.08f
): Path = when (frame) {
    StickerFrame.SQUARE -> buildSquareFramePath(bounds, cornerRadiusFraction)
    StickerFrame.CIRCLE -> buildCircleFramePath(bounds)
    StickerFrame.STAR -> buildStarFramePath(bounds)
    StickerFrame.WAVY_CIRCLE -> buildWavyCircleFramePath(bounds)
}

private fun borderStrokePx(
    sidePx: Float,
    borderColorHex: String?,
    borderWidthFraction: Float
): Float {
    if (borderColorHex.isNullOrBlank() || borderColorHex == StickerPayload.NO_BORDER || sidePx <= 0f) {
        return 0f
    }
    return (sidePx * borderWidthFraction).coerceIn(1.5f, sidePx * 0.14f)
}

private fun insetRect(bounds: RectF, insetPx: Float): RectF {
    val safe = insetPx.coerceIn(0f, min(bounds.width(), bounds.height()) / 2f)
    return RectF(bounds.left + safe, bounds.top + safe, bounds.right - safe, bounds.bottom - safe)
}

internal fun Modifier.frameBorderModifier(
    frame: StickerFrame,
    borderColorHex: String?,
    borderWidthFraction: Float,
    cornerRadiusFraction: Float
): Modifier = drawWithCache {
    val strokePx = borderStrokePx(min(size.width, size.height), borderColorHex, borderWidthFraction)
    if (strokePx <= 0f || borderColorHex == null) {
        onDrawBehind { }
    } else {
        val bounds = insetRect(RectF(0f, 0f, size.width, size.height), strokePx / 2f)
        val path = buildFramePath(frame, bounds, cornerRadiusFraction).asComposePath()
        val color = DoodleColorUtils.parseColor(borderColorHex, Color.Black)
        val stroke = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)
        onDrawBehind {
            drawPath(path = path, color = color, style = stroke)
        }
    }
}

fun createFrameClipShape(
    frame: StickerFrame,
    borderColorHex: String?,
    borderWidthFraction: Float,
    cornerRadiusFraction: Float
): Shape = object : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val strokePx = borderStrokePx(min(size.width, size.height), borderColorHex, borderWidthFraction)
        val bounds = insetRect(RectF(0f, 0f, size.width, size.height), strokePx / 2f)
        return Outline.Generic(buildFramePath(frame, bounds, cornerRadiusFraction).asComposePath())
    }
}

fun frameClipBounds(
    bounds: RectF,
    borderColorHex: String?,
    borderWidthFraction: Float
): RectF {
    val strokePx = borderStrokePx(min(bounds.width(), bounds.height()), borderColorHex, borderWidthFraction)
    return insetRect(bounds, strokePx / 2f)
}

fun drawStickerFrameBorder(
    canvas: Canvas,
    bounds: RectF,
    frame: StickerFrame,
    borderColorHex: String?,
    borderWidthFraction: Float,
    cornerRadiusFraction: Float
) {
    val strokePx = borderStrokePx(min(bounds.width(), bounds.height()), borderColorHex, borderWidthFraction)
    if (strokePx <= 0f || borderColorHex == null) return

    val path = buildFramePath(frame, insetRect(bounds, strokePx / 2f), cornerRadiusFraction)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        strokeWidth = strokePx
        color = DoodleColorUtils.parseColor(borderColorHex, Color.Black).toArgb()
    }
    canvas.drawPath(path, paint)
}

/**
 * Renders the frame-specific overlay composable over a sticker box.
 */
@Composable
fun StickerFrameOverlay(
    frame: StickerFrame,
    borderColorHex: String?,
    borderWidthFraction: Float = StickerPayload.DEFAULT_BORDER_WIDTH_FRACTION,
    cornerRadiusFraction: Float = 0.08f,
    modifier: Modifier = Modifier
) {
    when (frame) {
        StickerFrame.SQUARE -> SquareFrameOverlay(
            borderColorHex = borderColorHex,
            borderWidthFraction = borderWidthFraction,
            cornerRadiusFraction = cornerRadiusFraction,
            modifier = modifier
        )
        StickerFrame.CIRCLE -> CircleFrameOverlay(
            borderColorHex = borderColorHex,
            borderWidthFraction = borderWidthFraction,
            modifier = modifier
        )
        StickerFrame.STAR -> StarFrameOverlay(
            borderColorHex = borderColorHex,
            borderWidthFraction = borderWidthFraction,
            modifier = modifier
        )
        StickerFrame.WAVY_CIRCLE -> WavyCircleFrameOverlay(
            borderColorHex = borderColorHex,
            borderWidthFraction = borderWidthFraction,
            modifier = modifier
        )
    }
}

/**
 * Clips [bitmap] to [frame], applies [imageOffsetX]/[imageOffsetY]/[imageScale], and places the
 * matching [StickerFrameOverlay] over the box.
 */
@Composable
fun FramedStickerBox(
    bitmap: ImageBitmap?,
    contentDescription: String?,
    frame: StickerFrame,
    borderColorHex: String?,
    aspectRatio: Float = 1f,
    imageOffsetX: Float = 0f,
    imageOffsetY: Float = 0f,
    imageScale: Float = 1f,
    borderWidthFraction: Float = StickerPayload.DEFAULT_BORDER_WIDTH_FRACTION,
    cornerRadiusFraction: Float = 0.08f,
    modifier: Modifier = Modifier
) {
    val clipShape = remember(frame, borderColorHex, borderWidthFraction, cornerRadiusFraction) {
        createFrameClipShape(frame, borderColorHex, borderWidthFraction, cornerRadiusFraction)
    }
    val imageTransform = remember(aspectRatio, imageOffsetX, imageOffsetY, imageScale) {
        clampStickerImageTransform(aspectRatio, imageOffsetX, imageOffsetY, imageScale)
    }

    Box(modifier = modifier) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .clip(clipShape),
            contentAlignment = Alignment.Center
        ) {
            if (bitmap != null) {
                val sideDp = min(maxWidth, maxHeight)
                val sidePx = min(constraints.maxWidth, constraints.maxHeight).toFloat()
                Image(
                    bitmap = bitmap,
                    contentDescription = contentDescription,
                    contentScale = ContentScale.FillBounds,
                    modifier = Modifier
                        .requiredSize(
                            width = sideDp * imageTransform.baseScaleX,
                            height = sideDp * imageTransform.baseScaleY
                        )
                        .graphicsLayer {
                            scaleX = imageTransform.scale
                            scaleY = imageTransform.scale
                            translationX = imageTransform.offsetX * sidePx
                            translationY = imageTransform.offsetY * sidePx
                        }
                )
            }
        }
        StickerFrameOverlay(
            frame = frame,
            borderColorHex = borderColorHex,
            borderWidthFraction = borderWidthFraction,
            cornerRadiusFraction = cornerRadiusFraction,
            modifier = Modifier.fillMaxSize()
        )
    }
}
