package com.amiami.gadgethub.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Pending image attachment chosen via Photo Picker (`PickVisualMedia`) before sending.
 * Holds a small, already-resized software-decoded JPEG payload and an in-memory preview bitmap.
 */
data class PendingChatImage(
    val id: String = UUID.randomUUID().toString(),
    val jpegBytes: ByteArray,
    val previewBitmap: Bitmap,
    val mimeType: String = "image/jpeg",
) {
    fun toBase64(): String = Base64.encodeToString(jpegBytes, Base64.NO_WRAP)

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is PendingChatImage) return false
        return id == other.id
    }

    override fun hashCode(): Int = id.hashCode()
}

/**
 * Safe image loader & storage helper for AI Chat photo attachments.
 *
 * - Always reads URIs via `contentResolver.openInputStream(uri)` (never treats `uri.path` as a File)
 * - Always decodes software bitmaps (`Bitmap.Config.ARGB_8888`) with downsampling to avoid OOM/hardware-bitmap crashes
 * - Persists compressed thumbnails strictly inside `context.filesDir/ai_chat_images/` (excluded from JSON backups)
 */
object AiChatImageHelper {
    private const val DIR_NAME = "ai_chat_images"
    private const val MAX_EDGE_PX = 1024
    private const val MAX_PREVIEW_EDGE_PX = 360
    private const val MAX_JPEG_BYTES = 420 * 1024

    suspend fun loadPendingImageFromUri(
        context: Context,
        uri: Uri,
    ): Result<PendingChatImage> = withContext(Dispatchers.IO) {
        runCatching {
            val rawBytes = context.contentResolver.openInputStream(uri)?.use { input ->
                val out = ByteArrayOutputStream()
                val buf = ByteArray(16 * 1024)
                var total = 0
                val maxReadBytes = 20 * 1024 * 1024
                while (true) {
                    val read = input.read(buf)
                    if (read == -1) break
                    total += read
                    if (total > maxReadBytes) {
                        throw IllegalArgumentException("画像サイズが大きすぎます")
                    }
                    out.write(buf, 0, read)
                }
                out.toByteArray()
            } ?: throw IllegalStateException("画像を読み込めませんでした")

            if (rawBytes.isEmpty()) {
                throw IllegalStateException("空の画像ファイルです")
            }

            // Pass 1: Read bounds only
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
            val srcW = bounds.outWidth
            val srcH = bounds.outHeight
            if (srcW <= 0 || srcH <= 0) {
                throw IllegalStateException("画像形式を読み取れませんでした")
            }

            var inSampleSize = 1
            while ((srcW / inSampleSize) > MAX_EDGE_PX * 2 || (srcH / inSampleSize) > MAX_EDGE_PX * 2) {
                inSampleSize *= 2
            }

            // Pass 2: Decode software ARGB_8888 bitmap
            val decodeOpts = BitmapFactory.Options().apply {
                this.inSampleSize = inSampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
                inMutable = false
            }
            val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts)
                ?: throw IllegalStateException("画像のデコードに失敗しました")

            val resized = scaleDownIfNeeded(decoded, MAX_EDGE_PX)
            if (resized !== decoded) {
                decoded.recycle()
            }

            val jpegBytes = compressWithinLimit(resized, MAX_JPEG_BYTES)
            val preview = scaleDownIfNeeded(resized, MAX_PREVIEW_EDGE_PX)
            if (preview !== resized) {
                resized.recycle()
            }

            PendingChatImage(
                jpegBytes = jpegBytes,
                previewBitmap = preview,
                mimeType = "image/jpeg",
            )
        }
    }

    suspend fun saveManagedChatImages(
        context: Context,
        images: List<PendingChatImage>,
    ): List<String> = withContext(Dispatchers.IO) {
        if (images.isEmpty()) return@withContext emptyList()
        val dir = File(context.filesDir, DIR_NAME).apply { mkdirs() }
        images.mapNotNull { img ->
            runCatching {
                val file = File(dir, "chat_${img.id}.jpg")
                file.writeBytes(img.jpegBytes)
                file.absolutePath
            }.getOrNull()
        }
    }

    suspend fun readFileAsBase64(path: String): String? = withContext(Dispatchers.IO) {
        if (path.isBlank()) return@withContext null
        runCatching {
            val file = File(path)
            if (!file.exists() || !file.isFile) return@runCatching null
            val bytes = file.readBytes()
            if (bytes.isEmpty() || bytes.size > 1024 * 1024) return@runCatching null
            Base64.encodeToString(bytes, Base64.NO_WRAP)
        }.getOrNull()
    }

    suspend fun decodeThumbnailFromPath(path: String): Bitmap? = withContext(Dispatchers.IO) {
        if (path.isBlank()) return@withContext null
        runCatching {
            val file = File(path)
            if (!file.exists() || !file.isFile) return@runCatching null
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
            val opts = BitmapFactory.Options().apply {
                inPreferredConfig = Bitmap.Config.ARGB_8888
                inSampleSize = DeviceImageProcessor.calculateInSampleSize(
                    bounds.outWidth,
                    bounds.outHeight,
                    MAX_PREVIEW_EDGE_PX,
                )
            }
            BitmapFactory.decodeFile(file.absolutePath, opts)
        }.getOrNull()
    }

    suspend fun deleteManagedImages(context: Context, paths: List<String>) = withContext(Dispatchers.IO) {
        if (paths.isEmpty()) return@withContext
        val dir = File(context.filesDir, DIR_NAME).canonicalFile
        paths.forEach { rawPath ->
            runCatching {
                val f = File(rawPath).canonicalFile
                if (f.parentFile == dir && f.exists()) {
                    f.delete()
                }
            }
        }
    }

    private fun scaleDownIfNeeded(src: Bitmap, maxEdge: Int): Bitmap {
        val longest = max(src.width, src.height)
        if (longest <= maxEdge) return src
        val scale = maxEdge.toFloat() / longest.toFloat()
        val targetW = (src.width * scale).roundToInt().coerceAtLeast(1)
        val targetH = (src.height * scale).roundToInt().coerceAtLeast(1)
        val matrix = Matrix().apply { postScale(targetW.toFloat() / src.width, targetH.toFloat() / src.height) }
        return Bitmap.createBitmap(src, 0, 0, src.width, src.height, matrix, true)
    }

    private fun compressWithinLimit(bitmap: Bitmap, maxBytes: Int): ByteArray {
        var quality = 84
        val out = ByteArrayOutputStream()
        while (quality >= 42) {
            out.reset()
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
            if (out.size() <= maxBytes) {
                return out.toByteArray()
            }
            quality -= 12
        }
        return out.toByteArray()
    }
}
