package com.example.doodlefrontend.renderer

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import androidx.core.graphics.drawable.toBitmap
import coil.ImageLoader
import coil.annotation.ExperimentalCoilApi
import coil.disk.DiskCache
import coil.memory.MemoryCache
import coil.request.CachePolicy
import coil.request.ErrorResult
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.example.doodlefrontend.BuildConfig
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteBuffer
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.max

/**
 * Shared Coil cache + bitmap loader for room doodle PNG overlays stored in Supabase Storage.
 * Reads only [BuildConfig.SUPABASE_URL] and [BuildConfig.SUPABASE_BUCKET_NAME] from `.env`.
 */
@Singleton
class DoodleImageCache @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    val imageLoader: ImageLoader = ImageLoader.Builder(context)
        .diskCache {
            DiskCache.Builder()
                .directory(context.cacheDir.resolve("doodle_coil_cache"))
                .maxSizeBytes(100L * 1024L * 1024L)
                .build()
        }
        .memoryCache {
            MemoryCache.Builder(context)
                .maxSizePercent(0.20)
                .build()
        }
        .build()

    fun buildImageUrl(roomName: String?, bitmapHash: String?): String? {
        val baseUrl = BuildConfig.SUPABASE_URL.trim().trimEnd('/')
        val bucket = BuildConfig.SUPABASE_BUCKET_NAME.trim()
        if (baseUrl.isBlank() || bucket.isBlank() || roomName.isNullOrBlank() || bitmapHash.isNullOrBlank()) {
            Log.w(TAG, "Cannot build URL baseSet=${baseUrl.isNotBlank()} bucket=$bucket room=$roomName hash=$bitmapHash")
            return null
        }
        return "$baseUrl/storage/v1/object/public/${Uri.encode(bucket)}/${Uri.encode(roomName)}/${Uri.encode(bitmapHash)}"
    }

    private fun localDiskKey(url: String): String = "local:$url"

    @OptIn(ExperimentalCoilApi::class)
    suspend fun isCached(roomName: String?, bitmapHash: String?): Boolean =
        withContext(Dispatchers.IO) {
            val url = buildImageUrl(roomName, bitmapHash) ?: return@withContext false
            val diskCache = imageLoader.diskCache ?: return@withContext false
            hasSnapshot(diskCache, localDiskKey(url)) || hasSnapshot(diskCache, url)
        }

    @OptIn(ExperimentalCoilApi::class)
    suspend fun cacheUploadedPng(roomName: String, bitmapHash: String, pngBytes: ByteArray) =
        withContext(Dispatchers.IO) {
            if (pngBytes.isEmpty()) return@withContext
            val url = buildImageUrl(roomName, bitmapHash) ?: return@withContext
            val diskCache = imageLoader.diskCache ?: return@withContext
            val editor = diskCache.openEditor(localDiskKey(url)) ?: return@withContext
            var committed = false
            try {
                editor.data.toFile().writeBytes(pngBytes)
                editor.commit()
                committed = true
            } finally {
                if (!committed) {
                    editor.abort()
                }
            }

            BitmapFactory.decodeByteArray(pngBytes, 0, pngBytes.size)?.let { decoded ->
                imageLoader.memoryCache?.set(MemoryCache.Key(url), MemoryCache.Value(decoded))
            }
        }

    @OptIn(ExperimentalCoilApi::class)
    suspend fun ensureCached(roomName: String?, bitmapHash: String?): Boolean =
        withContext(Dispatchers.IO) {
            val url = buildImageUrl(roomName, bitmapHash) ?: return@withContext false
            val diskCache = imageLoader.diskCache
            if (diskCache != null && (hasSnapshot(diskCache, localDiskKey(url)) || hasSnapshot(diskCache, url))) {
                return@withContext true
            }
            val request = ImageRequest.Builder(context)
                .data(url)
                .diskCacheKey(url)
                .memoryCacheKey(url)
                .diskCachePolicy(CachePolicy.ENABLED)
                .networkCachePolicy(CachePolicy.ENABLED)
                .allowHardware(false)
                .build()
            val result = imageLoader.execute(request)
            if (result is ErrorResult) {
                Log.e(TAG, "Coil fetch failed for $url", result.throwable)
            }
            result is SuccessResult
        }

    /**
     * Resolves a Coil display model for Compose `AsyncImage` (local cached [ByteBuffer] for sender
     * if written directly, otherwise the Supabase URL backed by Coil's disk/memory cache).
     */
    @OptIn(ExperimentalCoilApi::class)
    suspend fun resolveDisplayModel(roomName: String?, bitmapHash: String?): Any? =
        withContext(Dispatchers.IO) {
            val url = buildImageUrl(roomName, bitmapHash) ?: return@withContext null
            val diskCache = imageLoader.diskCache
            if (diskCache != null) {
                diskCache.openSnapshot(localDiskKey(url))?.use { snapshot ->
                    val file = snapshot.data.toFile()
                    if (file.exists() && file.length() > 0L) {
                        return@withContext ByteBuffer.wrap(file.readBytes())
                    }
                }
            }
            url
        }

    /**
     * Loads a software `ARGB_8888` [Bitmap] from Coil cache (or network if uncached),
     * downscaled to [maxSidePx] so Glance `RemoteViews` stays within Android Binder limits.
     */
    @OptIn(ExperimentalCoilApi::class)
    suspend fun loadBitmap(
        roomName: String?,
        bitmapHash: String?,
        maxSidePx: Int = DoodleSceneRenderer.EXPORT_SIDE_PX
    ): Bitmap? = withContext(Dispatchers.IO) {
        val url = buildImageUrl(roomName, bitmapHash) ?: return@withContext null
        val safeSide = maxSidePx.coerceIn(DoodleSceneRenderer.MIN_SIDE_PX, DoodleSceneRenderer.EXPORT_SIDE_PX)
        val diskCache = imageLoader.diskCache

        if (diskCache != null) {
            diskCache.openSnapshot(localDiskKey(url))?.use { snapshot ->
                decodeSampledSoftwareBitmap(snapshot.data.toFile(), safeSide)?.let { return@withContext it }
            }
            diskCache.openSnapshot(url)?.use { snapshot ->
                decodeSampledSoftwareBitmap(snapshot.data.toFile(), safeSide)?.let { return@withContext it }
            }
        }

        val request = ImageRequest.Builder(context)
            .data(url)
            .diskCacheKey(url)
            .memoryCacheKey(url)
            .size(safeSide, safeSide)
            .allowHardware(false)
            .build()
        val result = imageLoader.execute(request)
        if (result is ErrorResult) {
            Log.e(TAG, "Coil loadBitmap failed for $url", result.throwable)
            return@withContext null
        }
        (result as? SuccessResult)?.drawable?.toBitmap(config = Bitmap.Config.ARGB_8888)
    }

    companion object {
        private const val TAG = "DoodleImageCache"
    }

    @OptIn(ExperimentalCoilApi::class)
    private fun hasSnapshot(diskCache: DiskCache, key: String): Boolean =
        diskCache.openSnapshot(key)?.use { snapshot ->
            val file = snapshot.data.toFile()
            file.exists() && file.length() > 0L
        } == true

    private fun decodeSampledSoftwareBitmap(file: File, maxSidePx: Int): Bitmap? {
        if (!file.exists() || file.length() <= 0L) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = StickerAssetStore.calculateInSampleSize(
                bounds.outWidth,
                bounds.outHeight,
                maxSidePx,
                maxSidePx
            )
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = BitmapFactory.decodeFile(file.absolutePath, decodeOpts) ?: return null
        val maxDim = max(decoded.width, decoded.height)
        if (maxDim <= maxSidePx) return decoded

        val scale = maxSidePx.toFloat() / maxDim.toFloat()
        val targetW = (decoded.width * scale).toInt().coerceAtLeast(1)
        val targetH = (decoded.height * scale).toInt().coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(decoded, targetW, targetH, true)
        if (scaled !== decoded) decoded.recycle()
        return scaled
    }
}
