package com.amiami.gadgethub.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest

/**
 * Lightweight Coroutine + LruCache + `filesDir/news_image_cache/` news thumbnail loader.
 *
 * Avoids Coil 3 / Kotlin 2.4 version conflicts while guaranteeing public-URL validation,
 * bounded downsampling, disk persistence across restarts, and clean cache clearing from Settings.
 */
object NewsImageCache {
    private const val CACHE_DIR_NAME = "news_image_cache"
    private const val DEFAULT_CACHE_KB = 4096

    @Volatile
    private var memoryCache: LruCache<String, ImageBitmap>? = null

    private fun cacheFor(context: Context): LruCache<String, ImageBitmap> {
        memoryCache?.let { return it }
        return synchronized(this) {
            memoryCache ?: createCache(
                DevicePerformanceProfile.memoryBudget(context).newsImageCacheKb,
            ).also { memoryCache = it }
        }
    }

    private fun createCache(maxSizeKb: Int): LruCache<String, ImageBitmap> {
        val safeKb = maxSizeKb.coerceAtLeast(1024)
        return object : LruCache<String, ImageBitmap>(safeKb) {
            override fun sizeOf(key: String, value: ImageBitmap): Int {
                val bytes = value.width.toLong() * value.height.toLong() * 4L
                return ((bytes + 1023L) / 1024L).toInt().coerceAtLeast(1)
            }
        }
    }

    fun getCacheDir(context: Context): File {
        val dir = File(context.filesDir, CACHE_DIR_NAME)
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    suspend fun loadNewsImage(context: Context, imageUrl: String): ImageBitmap? {
        val trimmed = imageUrl.trim()
        if (trimmed.isBlank()) return null

        val budget = DevicePerformanceProfile.memoryBudget(context)
        val cache = cacheFor(context)
        cache.get(trimmed)?.let { return it }

        return withContext(Dispatchers.IO) {
            runCatching {
                val cacheFile = cacheFileForUrl(context, trimmed)
                if (cacheFile != null && cacheFile.exists()) {
                    if (cacheFile.length() > 0L) {
                        val diskBitmap = decodeFileBounded(cacheFile, budget.maxNewsThumbPx)
                        if (diskBitmap != null) {
                            val img = diskBitmap.asImageBitmap()
                            cache.put(trimmed, img)
                            return@runCatching img
                        }
                    }
                    // Delete corrupt or empty cached file so we never repeatedly fail decoding it
                    runCatching { cacheFile.delete() }
                }

                val downloaded = ExternalUrlGuard
                    .downloadBoundedBitmap(trimmed, maxSidePx = budget.maxNewsThumbPx)
                    .getOrNull() ?: return@runCatching null

                if (cacheFile != null) {
                    runCatching {
                        FileOutputStream(cacheFile).use { out ->
                            downloaded.compress(Bitmap.CompressFormat.JPEG, 82, out)
                        }
                        pruneDiskCacheIfNeeded(getCacheDir(context), budget.maxNewsDiskFiles)
                    }
                }

                val img = downloaded.asImageBitmap()
                cache.put(trimmed, img)
                img
            }.getOrNull()
        }
    }

    suspend fun clearCache(context: Context): Int = withContext(Dispatchers.IO) {
        memoryCache?.evictAll()
        val dir = getCacheDir(context)
        var removed = 0
        dir.listFiles()?.forEach { file ->
            if (file.isFile && file.delete()) {
                removed++
            }
        }
        removed
    }

    private fun cacheFileForUrl(context: Context, url: String): File? = runCatching {
        val dir = getCacheDir(context)
        val hash = sha256Hex(url)
        val file = File(dir, "thumb_$hash.jpg")
        val baseCanonical = dir.canonicalPath + File.separator
        if (file.canonicalPath.startsWith(baseCanonical)) file else null
    }.getOrNull()

    private fun decodeFileBounded(file: File, maxThumbSidePx: Int): Bitmap? = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
        val opts = BitmapFactory.Options().apply {
            inSampleSize = DeviceImageProcessor.calculateInSampleSize(
                bounds.outWidth,
                bounds.outHeight,
                maxThumbSidePx,
            )
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        BitmapFactory.decodeFile(file.absolutePath, opts)
    }.getOrNull()

    private fun pruneDiskCacheIfNeeded(dir: File, maxDiskFiles: Int) {
        val files = dir.listFiles()?.filter { it.isFile } ?: return
        if (files.size <= maxDiskFiles) return
        files.sortedBy { it.lastModified() }
            .take(files.size - maxDiskFiles)
            .forEach { it.delete() }
    }

    private fun sha256Hex(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }.take(32)
    }
}

@Composable
fun rememberNewsImageBitmap(imageUrl: String): ImageBitmap? {
    val context = LocalContext.current
    var bitmap by remember(imageUrl) { mutableStateOf<ImageBitmap?>(null) }

    LaunchedEffect(imageUrl) {
        bitmap = if (imageUrl.isBlank()) {
            null
        } else {
            NewsImageCache.loadNewsImage(context, imageUrl)
        }
    }
    return bitmap
}
