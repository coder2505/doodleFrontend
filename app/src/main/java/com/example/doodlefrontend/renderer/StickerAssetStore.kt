package com.example.doodlefrontend.renderer

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Decodes user-picked images with EXIF orientation normalization, downscales them to
 * `<= 720px` on the longest edge, persists WebP files under `filesDir/doodle_assets/`,
 * and caches decoded Compose [ImageBitmap] instances for stutter-free canvas rendering.
 */
@Singleton
class StickerAssetStore @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    data class ImportedSticker(
        val assetId: String,
        val aspectRatio: Float
    )

    private val composeBitmapCache = LruCache<String, ImageBitmap>(12)

    private fun assetsDir(): File = File(context.filesDir, ASSETS_DIR_NAME).apply {
        if (!exists()) mkdirs()
    }

    fun resolveStickerFile(assetId: String): File? {
        if (!SAFE_ASSET_ID_REGEX.matches(assetId)) return null
        return File(assetsDir(), "$assetId.webp")
    }

    fun getCachedComposeBitmap(assetId: String): ImageBitmap? =
        composeBitmapCache.get(assetId)

    fun loadComposeBitmap(assetId: String): ImageBitmap? {
        composeBitmapCache.get(assetId)?.let { return it }
        val file = resolveStickerFile(assetId) ?: return null
        if (!file.exists()) return null
        val decoded = BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap() ?: return null
        composeBitmapCache.put(assetId, decoded)
        return decoded
    }

    fun importFromUri(uri: Uri): ImportedSticker? {
        val bitmap = decodeNormalizedBitmap(uri) ?: return null
        return try {
            val width = bitmap.width.coerceAtLeast(1)
            val height = bitmap.height.coerceAtLeast(1)
            val aspectRatio = width.toFloat() / height.toFloat()

            val baos = ByteArrayOutputStream()
            val compressFormat = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Bitmap.CompressFormat.WEBP_LOSSY
            } else {
                @Suppress("DEPRECATION")
                Bitmap.CompressFormat.WEBP
            }
            if (!bitmap.compress(compressFormat, WEBP_QUALITY, baos)) {
                return null
            }

            val bytes = baos.toByteArray()
            val assetId = sha256Prefix(bytes)
            val targetFile = File(assetsDir(), "$assetId.webp")
            if (!targetFile.exists()) {
                val tempFile = File(assetsDir(), "$assetId.tmp")
                tempFile.writeBytes(bytes)
                if (!tempFile.renameTo(targetFile)) {
                    targetFile.writeBytes(bytes)
                    tempFile.delete()
                }
            }
            bitmap.copy(Bitmap.Config.ARGB_8888, false)?.let { cachedCopy ->
                composeBitmapCache.put(assetId, cachedCopy.asImageBitmap())
            }
            ImportedSticker(assetId = assetId, aspectRatio = aspectRatio)
        } finally {
            bitmap.recycle()
        }
    }

    private fun decodeNormalizedBitmap(uri: Uri): Bitmap? {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                decodeWithImageDecoder(uri)
            } else {
                decodeWithLegacyExif(uri)
            }
        }.getOrNull()
    }

    private fun decodeWithImageDecoder(uri: Uri): Bitmap? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return null
        val source = ImageDecoder.createSource(context.contentResolver, uri)
        return ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val srcW = info.size.width.coerceAtLeast(1)
            val srcH = info.size.height.coerceAtLeast(1)
            val maxDim = max(srcW, srcH)
            if (maxDim > MAX_LONGEST_EDGE_PX) {
                val scale = MAX_LONGEST_EDGE_PX.toFloat() / maxDim.toFloat()
                decoder.setTargetSize(
                    (srcW * scale).roundToInt().coerceAtLeast(1),
                    (srcH * scale).roundToInt().coerceAtLeast(1)
                )
            }
        }
    }

    private fun decodeWithLegacyExif(uri: Uri): Bitmap? {
        val resolver = context.contentResolver
        val orientation = resolver.openInputStream(uri)?.use { stream ->
            ExifInterface(stream).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        } ?: ExifInterface.ORIENTATION_NORMAL

        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        }
        val rawW = boundsOpts.outWidth
        val rawH = boundsOpts.outHeight
        if (rawW <= 0 || rawH <= 0) return null

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = calculateInSampleSize(rawW, rawH, MAX_LONGEST_EDGE_PX, MAX_LONGEST_EDGE_PX)
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val sampled = resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return null

        val oriented = applyExifMatrix(sampled, orientation)
        if (oriented !== sampled) {
            sampled.recycle()
        }

        val maxDim = max(oriented.width, oriented.height)
        if (maxDim <= MAX_LONGEST_EDGE_PX) return oriented

        val scale = MAX_LONGEST_EDGE_PX.toFloat() / maxDim.toFloat()
        val targetW = (oriented.width * scale).roundToInt().coerceAtLeast(1)
        val targetH = (oriented.height * scale).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(oriented, targetW, targetH, true).also { scaled ->
            if (scaled !== oriented) oriented.recycle()
        }
    }

    private fun applyExifMatrix(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.setScale(-1f, 1f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.setRotate(180f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> {
                matrix.setRotate(180f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.setRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.setRotate(90f)
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.setRotate(-90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.setRotate(-90f)
            else -> return bitmap
        }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    private fun sha256Prefix(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.take(16).joinToString("") { "%02x".format(it) }
    }

    companion object {
        const val ASSETS_DIR_NAME = "doodle_assets"
        const val MAX_LONGEST_EDGE_PX = 720
        const val WEBP_QUALITY = 80
        val SAFE_ASSET_ID_REGEX = Regex("^[a-zA-Z0-9_-]{1,128}$")

        fun calculateInSampleSize(
            rawWidth: Int,
            rawHeight: Int,
            reqWidth: Int,
            reqHeight: Int
        ): Int {
            var inSampleSize = 1
            if (rawHeight > reqHeight || rawWidth > reqWidth) {
                val halfHeight = rawHeight / 2
                val halfWidth = rawWidth / 2
                while (halfHeight / inSampleSize >= reqHeight && halfWidth / inSampleSize >= reqWidth) {
                    inSampleSize *= 2
                }
            }
            return inSampleSize.coerceAtLeast(1)
        }
    }
}
