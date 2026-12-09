package com.example.doodlefrontend.renderer

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.createBitmap
import androidx.core.graphics.withSave
import com.example.doodlefrontend.model.CanvasElement
import com.example.doodlefrontend.model.DoodleFont
import com.example.doodlefrontend.model.DoodlePayload
import com.example.doodlefrontend.model.ElementType
import com.example.doodlefrontend.model.StickerPayload
import com.example.doodlefrontend.model.TextPayload
import com.example.doodlefrontend.utils.DoodleColorUtils
import com.example.doodlefrontend.views.updatetext.frames.buildFramePath
import com.example.doodlefrontend.views.updatetext.frames.clampStickerImageTransform
import com.example.doodlefrontend.views.updatetext.frames.drawStickerFrameBorder
import com.example.doodlefrontend.views.updatetext.frames.frameClipBounds
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.EnumMap
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.ceil
import kotlin.math.roundToInt


@Singleton
class DoodleSceneRenderer @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    private val typefaceCache = EnumMap<DoodleFont, Typeface>(DoodleFont::class.java)
    private val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    fun renderToBitmap(elements: List<CanvasElement>, sidePx: Int): Bitmap {
        val safeSide = sidePx.coerceIn(MIN_SIDE_PX, EXPORT_SIDE_PX)
        val bitmap = createBitmap(safeSide, safeSide, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        elements.forEach { element ->
            canvas.withSave {
                canvas.translate(element.transform.x * safeSide, element.transform.y * safeSide)
                canvas.rotate(element.transform.rotationDeg)
                canvas.scale(element.transform.scale, element.transform.scale)

                when (element.type) {
                    ElementType.TEXT -> element.text?.let { drawText(canvas, it, safeSide) }
                    ElementType.STICKER -> element.sticker?.let {
                        drawSticker(canvas, it, safeSide, element.transform.scale)
                    }
                    ElementType.DOODLE -> element.doodle?.let { drawDoodle(canvas, it, safeSide) }
                    ElementType.UNKNOWN -> Unit
                }
            }
        }
        return bitmap
    }


    fun renderToPngBytes(
        elements: List<CanvasElement>,
        maxBytes: Int = DEFAULT_MAX_PNG_BYTES
    ): ByteArray {
        val primaryBytes = encodePng(elements, EXPORT_SIDE_PX)
        if (primaryBytes.size <= maxBytes) return primaryBytes
        return encodePng(elements, MAX_SIDE_PX)
    }

    private fun encodePng(elements: List<CanvasElement>, sidePx: Int): ByteArray {
        val bitmap = renderToBitmap(elements, sidePx)
        return try {
            ByteArrayOutputStream().use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                out.toByteArray()
            }
        } finally {
            bitmap.recycle()
        }
    }

    private fun drawText(canvas: Canvas, text: TextPayload, sidePx: Int) {
        if (text.content.isBlank()) return

        val paint = TextPaint(
            Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG or Paint.LINEAR_TEXT_FLAG
        ).apply {
            hinting = Paint.HINTING_OFF
            typeface = getTypeface(text.font)
            color = DoodleColorUtils.parseColor(text.colorHex, Color.Black).toArgb()
            textSize = (text.sizeFraction * sidePx).coerceAtLeast(1f)
        }

        val maxWidthPx = (text.maxWidthFraction * sidePx).roundToInt().coerceAtLeast(1)
        val align = when (text.alignment.uppercase()) {
            "LEFT", "START" -> Layout.Alignment.ALIGN_NORMAL
            "RIGHT", "END" -> Layout.Alignment.ALIGN_OPPOSITE
            else -> Layout.Alignment.ALIGN_CENTER
        }

        var layout = StaticLayout.Builder
            .obtain(text.content, 0, text.content.length, paint, maxWidthPx)
            .setAlignment(align)
            .setIncludePad(false)
            .build()

        // Match shrink-wrapped Box centering for non-centered alignments when text is narrower than maxWidthPx.
        if (align != Layout.Alignment.ALIGN_CENTER && layout.lineCount > 0) {
            val widestLine = (0 until layout.lineCount).maxOf { layout.getLineWidth(it) }
            val tightWidth = ceil(widestLine).toInt().coerceIn(1, maxWidthPx)
            if (tightWidth < layout.width) {
                layout = StaticLayout.Builder
                    .obtain(text.content, 0, text.content.length, paint, tightWidth)
                    .setAlignment(align)
                    .setIncludePad(false)
                    .build()
            }
        }

        canvas.withSave {
            canvas.translate(-layout.width / 2f, -layout.height / 2f)
            layout.draw(canvas)
        }
    }

    private fun drawDoodle(canvas: Canvas, doodle: DoodlePayload, sidePx: Int) {
        if (doodle.strokes.isEmpty()) return
        val frameSide = doodle.baseWidthFraction * sidePx
        val halfSide = frameSide / 2f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        doodle.strokes.forEach { stroke ->
            if (stroke.points.isEmpty()) return@forEach
            val strokePx = (stroke.strokeWidthFraction * frameSide).coerceAtLeast(1f)
            paint.color = DoodleColorUtils.parseColor(stroke.colorHex, Color.Black).toArgb()
            if (stroke.points.size == 1) {
                val p = stroke.points.first()
                paint.style = Paint.Style.FILL
                canvas.drawCircle(
                    p.x * frameSide - halfSide,
                    p.y * frameSide - halfSide,
                    strokePx / 2f,
                    paint
                )
            } else {
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = strokePx
                val path = android.graphics.Path()
                val first = stroke.points.first()
                path.moveTo(first.x * frameSide - halfSide, first.y * frameSide - halfSide)
                for (i in 1 until stroke.points.size) {
                    val p = stroke.points[i]
                    path.lineTo(p.x * frameSide - halfSide, p.y * frameSide - halfSide)
                }
                canvas.drawPath(path, paint)
            }
        }
    }

    private fun drawSticker(
        canvas: Canvas,
        sticker: StickerPayload,
        sidePx: Int,
        elementScale: Float
    ) {
        if (!StickerAssetStore.SAFE_ASSET_ID_REGEX.matches(sticker.assetId)) return
        val file = File(File(context.filesDir, StickerAssetStore.ASSETS_DIR_NAME), "${sticker.assetId}.webp")
        if (!file.exists()) return

        val frameSide = sticker.baseWidthFraction * sidePx
        val imageTransform = clampStickerImageTransform(
            aspectRatio = sticker.aspectRatio,
            offsetX = sticker.imageOffsetX,
            offsetY = sticker.imageOffsetY,
            scale = sticker.resolvedImageScale()
        )
        val targetDecodeSize = (frameSide * elementScale.coerceAtLeast(0.1f) * imageTransform.scale)
            .roundToInt()
            .coerceAtLeast(1)

        val decoded = decodeDownsampledBitmap(file, targetDecodeSize, targetDecodeSize) ?: return
        try {
            val halfSide = frameSide / 2f
            val dstRect = RectF(-halfSide, -halfSide, halfSide, halfSide)
            val imgHalfW = halfSide * imageTransform.baseScaleX * imageTransform.scale
            val imgHalfH = halfSide * imageTransform.baseScaleY * imageTransform.scale
            val cx = imageTransform.offsetX * frameSide
            val cy = imageTransform.offsetY * frameSide
            val imageRect = RectF(cx - imgHalfW, cy - imgHalfH, cx + imgHalfW, cy + imgHalfH)

            val frame = sticker.resolvedFrame()
            val borderColorHex = sticker.resolvedBorderColorHex()
            val borderWidthFraction = sticker.resolvedBorderWidthFraction()
            val clipBounds = frameClipBounds(dstRect, borderColorHex, borderWidthFraction)
            val clipPath = buildFramePath(frame, clipBounds, sticker.cornerRadiusFraction)

            canvas.withSave {
                canvas.clipPath(clipPath)
                canvas.drawBitmap(decoded, null, imageRect, bitmapPaint)
            }
            drawStickerFrameBorder(
                canvas = canvas,
                bounds = dstRect,
                frame = frame,
                borderColorHex = borderColorHex,
                borderWidthFraction = borderWidthFraction,
                cornerRadiusFraction = sticker.cornerRadiusFraction
            )
        } finally {
            decoded.recycle()
        }
    }

    private fun decodeDownsampledBitmap(file: File, reqWidth: Int, reqHeight: Int): Bitmap? {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, boundsOpts)
        if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return null

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = StickerAssetStore.calculateInSampleSize(
                boundsOpts.outWidth,
                boundsOpts.outHeight,
                reqWidth,
                reqHeight
            )
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return BitmapFactory.decodeFile(file.absolutePath, decodeOpts)
    }

    private fun getTypeface(font: DoodleFont): Typeface {
        typefaceCache[font]?.let { return it }
        val loaded = runCatching { ResourcesCompat.getFont(context, font.fontRes) }.getOrNull()
            ?: Typeface.DEFAULT
        typefaceCache[font] = loaded
        return loaded
    }

    companion object {
        const val MIN_SIDE_PX = 64
        const val MAX_SIDE_PX = 512
        const val EXPORT_SIDE_PX = 800
        const val DEFAULT_MAX_PNG_BYTES = 900 * 1024
    }
}
