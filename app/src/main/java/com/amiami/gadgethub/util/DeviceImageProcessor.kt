package com.amiami.gadgethub.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Configuration parameters for exterior white-background cutout and auto-cropping.
 */
data class CutoutOptions(
    val applyCutout: Boolean = true,
    /** 0f..1f: higher values treat slightly darker/warmer whites near the perimeter as background. */
    val tolerance: Float = 0.28f,
    /** 0f..1f: controls soft alpha feathering & white-fringe reduction along cutout edges. */
    val edgeSmoothness: Float = 0.45f,
    /** Automatically trims transparent margins around the subject with balanced breathing room. */
    val autoCrop: Boolean = true,
)

/**
 * Pure pixel-array processing result (kept Android-Bitmap-independent for fast JVM unit testing).
 */
data class ProcessedPixelBuffer(
    val width: Int,
    val height: Int,
    val pixels: IntArray,
)

/**
 * Pure Kotlin offline image processing & local PNG storage for device artwork.
 *
 * Key algorithm design:
 * 1. Computes reference backdrop RGB from the 4 corners.
 * 2. Runs 4-connected BFS starting ONLY from the image perimeter (outer edges), so bright
 *    screens or white phone bodies enclosed by a bezel are never erased.
 * 3. Applies multi-source distance feathering and subtle white-fringe decontamination along
 *    the subject boundary.
 * 4. Tightly auto-crops transparent margins while preserving a small balanced padding.
 */
object DeviceImageProcessor {
    const val DEFAULT_MAX_SIDE_PX = 1024
    const val COLOROS_HERO_MAX_SIDE_PX = 1440
    private const val DEVICE_IMAGES_DIR = "device_images"
    private const val COLOROS_HERO_BG_DIR = "coloros_hero_bg"

    fun ensureMutableSoftwareArgb8888(source: Bitmap): Bitmap {
        val isHardware = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            source.config == Bitmap.Config.HARDWARE
        if (!isHardware && source.config == Bitmap.Config.ARGB_8888 && source.isMutable) {
            source.setHasAlpha(true)
            return source
        }
        val copied = source.copy(Bitmap.Config.ARGB_8888, true)
            ?: error("Bitmapのソフトウェア変換に失敗しました")
        copied.setHasAlpha(true)
        return copied
    }

    fun resizeIfNeeded(source: Bitmap, maxSidePx: Int = DEFAULT_MAX_SIDE_PX): Bitmap {
        val safeMax = maxSidePx.coerceAtLeast(64)
        val softwareSource = ensureMutableSoftwareArgb8888(source)
        val w = softwareSource.width
        val h = softwareSource.height
        if (w <= 0 || h <= 0) return softwareSource
        val longest = max(w, h)
        if (longest <= safeMax) {
            return softwareSource
        }
        val scale = safeMax.toFloat() / longest.toFloat()
        val targetW = (w * scale).roundToInt().coerceAtLeast(1)
        val targetH = (h * scale).roundToInt().coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(softwareSource, targetW, targetH, true)
        return ensureMutableSoftwareArgb8888(scaled)
    }

    suspend fun processBitmap(
        source: Bitmap,
        options: CutoutOptions,
        maxSidePx: Int = DEFAULT_MAX_SIDE_PX,
    ): Bitmap = withContext(Dispatchers.Default) {
        val normalized = resizeIfNeeded(source, maxSidePx)
        val w = normalized.width
        val h = normalized.height
        if (w <= 0 || h <= 0) return@withContext normalized

        val srcPixels = IntArray(w * h)
        normalized.getPixels(srcPixels, 0, w, 0, 0, w, h)

        val result = processPixels(
            srcPixels = srcPixels,
            width = w,
            height = h,
            options = options,
        )

        val outBitmap = Bitmap.createBitmap(result.width, result.height, Bitmap.Config.ARGB_8888)
        outBitmap.setHasAlpha(true)
        outBitmap.setPixels(result.pixels, 0, result.width, 0, 0, result.width, result.height)
        outBitmap
    }

    /**
     * Core pure-Kotlin pixel pipeline (directly testable on JVM without Android graphics).
     */
    fun processPixels(
        srcPixels: IntArray,
        width: Int,
        height: Int,
        options: CutoutOptions,
    ): ProcessedPixelBuffer {
        if (width <= 0 || height <= 0 || srcPixels.size < width * height) {
            return ProcessedPixelBuffer(width.coerceAtLeast(1), height.coerceAtLeast(1), srcPixels.copyOf())
        }

        val total = width * height
        val out = srcPixels.copyOf(total)

        if (options.applyCutout) {
            applyExteriorFloodFillCutout(
                pixels = out,
                width = width,
                height = height,
                tolerance = options.tolerance.coerceIn(0f, 1f),
                edgeSmoothness = options.edgeSmoothness.coerceIn(0f, 1f),
            )
        }

        return if (options.autoCrop) {
            autoCropPixels(out, width, height)
        } else {
            ProcessedPixelBuffer(width, height, out)
        }
    }

    private fun applyExteriorFloodFillCutout(
        pixels: IntArray,
        width: Int,
        height: Int,
        tolerance: Float,
        edgeSmoothness: Float,
    ) {
        val total = width * height
        val (bgR, bgG, bgB, hasOpaqueCorner) = estimateCornerBackgroundColor(pixels, width, height)
        val bgLum = luminance01(bgR, bgG, bgB)
        val bgSat = saturation01(bgR, bgG, bgB)
        val isWhiteLikeBackdrop = hasOpaqueCorner && bgLum >= 0.72f && bgSat <= 0.18f

        // Max Euclidean RGB distance is ~441.67; map tolerance 0..1 to a practical 12..140 range.
        val distThreshold = 12f + tolerance * 128f
        val distThresholdSq = distThreshold * distThreshold
        // Secondary white-leaning criterion for light studio gradients/shadows near corners.
        val whiteLumThreshold = (0.94f - tolerance * 0.30f).coerceIn(0.58f, 0.96f)
        val whiteSatThreshold = (0.08f + tolerance * 0.16f).coerceIn(0.06f, 0.28f)

        fun isBackgroundCandidate(argb: Int): Boolean {
            val a = (argb ushr 24) and 0xFF
            if (a < 18) return true
            if (!hasOpaqueCorner) return false
            val r = (argb ushr 16) and 0xFF
            val g = (argb ushr 8) and 0xFF
            val b = argb and 0xFF

            val dr = (r - bgR).toFloat()
            val dg = (g - bgG).toFloat()
            val db = (b - bgB).toFloat()
            val distSq = dr * dr + dg * dg + db * db
            if (distSq <= distThresholdSq) return true

            if (isWhiteLikeBackdrop) {
                val lum = luminance01(r, g, b)
                val sat = saturation01(r, g, b)
                if (lum >= whiteLumThreshold && sat <= whiteSatThreshold) {
                    return true
                }
            }
            return false
        }

        val isBackground = BooleanArray(total)
        val queue = IntArray(total)
        var head = 0
        var tail = 0

        fun enqueueIfBg(idx: Int) {
            if (!isBackground[idx] && isBackgroundCandidate(pixels[idx])) {
                isBackground[idx] = true
                queue[tail++] = idx
            }
        }

        // Seed BFS strictly from all 4 outer edges of the image
        for (x in 0 until width) {
            enqueueIfBg(x)
            enqueueIfBg((height - 1) * width + x)
        }
        for (y in 1 until height - 1) {
            enqueueIfBg(y * width)
            enqueueIfBg(y * width + (width - 1))
        }

        // 4-connected BFS prevents leaking diagonally through crisp 1px dark device borders
        while (head < tail) {
            val idx = queue[head++]
            val x = idx % width
            val y = idx / width

            if (x > 0) enqueueIfBg(idx - 1)
            if (x + 1 < width) enqueueIfBg(idx + 1)
            if (y > 0) enqueueIfBg(idx - width)
            if (y + 1 < height) enqueueIfBg(idx + width)
        }

        // Guard: if the entire image got classified as background (e.g. pure white image or extreme tolerance),
        // avoid producing a completely empty image by keeping the original pixels untouched.
        if (tail >= total) {
            return
        }

        // Clear confirmed exterior background pixels to fully transparent
        for (i in 0 until total) {
            if (isBackground[i]) {
                pixels[i] = 0x00000000
            }
        }

        // Soft edge feathering + subtle white-fringe decontamination along the foreground border
        val featherRadius = (edgeSmoothness * 4f).roundToInt().coerceIn(0, 4)
        if (featherRadius <= 0 || tail == 0) return

        val distFromBg = IntArray(total) { -1 }
        var fHead = 0
        var fTail = 0

        // Multi-source BFS inward into foreground pixels adjacent to the exterior background
        for (i in 0 until total) {
            if (!isBackground[i]) {
                val x = i % width
                val y = i / width
                val touchesBg =
                    (x > 0 && isBackground[i - 1]) ||
                        (x + 1 < width && isBackground[i + 1]) ||
                        (y > 0 && isBackground[i - width]) ||
                        (y + 1 < height && isBackground[i + width])
                if (touchesBg) {
                    distFromBg[i] = 1
                    queue[fTail++] = i
                }
            }
        }

        while (fHead < fTail) {
            val idx = queue[fHead++]
            val d = distFromBg[idx]
            if (d >= featherRadius) continue
            val nextD = d + 1
            val x = idx % width
            val y = idx / width

            fun visitFg(nIdx: Int) {
                if (!isBackground[nIdx] && distFromBg[nIdx] == -1) {
                    distFromBg[nIdx] = nextD
                    queue[fTail++] = nIdx
                }
            }
            if (x > 0) visitFg(idx - 1)
            if (x + 1 < width) visitFg(idx + 1)
            if (y > 0) visitFg(idx - width)
            if (y + 1 < height) visitFg(idx + width)
        }

        val softBandMaxDist = distThreshold * (1.35f + edgeSmoothness * 0.85f)
        for (i in 0 until total) {
            val d = distFromBg[i]
            if (d in 1..featherRadius) {
                val argb = pixels[i]
                val a = (argb ushr 24) and 0xFF
                if (a == 0) continue
                val r = (argb ushr 16) and 0xFF
                val g = (argb ushr 8) and 0xFF
                val b = argb and 0xFF

                val dr = (r - bgR).toFloat()
                val dg = (g - bgG).toFloat()
                val db = (b - bgB).toFloat()
                val dist = sqrt(dr * dr + dg * dg + db * db)

                // Edge pixels closer to background color get stronger alpha feathering
                val distanceWeight = d.toFloat() / (featherRadius + 1f)
                val colorProximity = if (dist < softBandMaxDist) {
                    (1f - ((dist - distThreshold).coerceAtLeast(0f) / (softBandMaxDist - distThreshold).coerceAtLeast(1f)))
                        .coerceIn(0f, 1f)
                } else {
                    0f
                }

                // Combine gentle geometric anti-aliasing on d==1 with color-aware halo feathering
                val geometricFactor = if (d == 1) (1f - 0.30f * edgeSmoothness) else 1f
                val haloFactor = 1f - colorProximity * (1f - distanceWeight) * (0.78f * edgeSmoothness + 0.12f)
                val alphaScale = min(geometricFactor, haloFactor).coerceIn(0.08f, 1f)
                val newAlpha = (a * alphaScale).roundToInt().coerceIn(0, 255)

                // Subtle white-halo decontamination for semi-transparent edge pixels on dark cards
                val dehaloStrength = if (isWhiteLikeBackdrop && newAlpha < 235) {
                    (1f - newAlpha / 255f) * 0.35f * edgeSmoothness
                } else {
                    0f
                }
                val nr = (r - (bgR - r).coerceAtLeast(0) * dehaloStrength).roundToInt().coerceIn(0, 255)
                val ng = (g - (bgG - g).coerceAtLeast(0) * dehaloStrength).roundToInt().coerceIn(0, 255)
                val nb = (b - (bgB - b).coerceAtLeast(0) * dehaloStrength).roundToInt().coerceIn(0, 255)

                pixels[i] = (newAlpha shl 24) or (nr shl 16) or (ng shl 8) or nb
            }
        }
    }

    private data class CornerSample(
        val r: Int,
        val g: Int,
        val b: Int,
        val hasOpaque: Boolean,
    )

    private fun estimateCornerBackgroundColor(
        pixels: IntArray,
        width: Int,
        height: Int,
    ): CornerSample {
        val patch = min(4, min(width, height))
        var sumR = 0L
        var sumG = 0L
        var sumB = 0L
        var count = 0L

        fun sampleRect(startX: Int, startY: Int) {
            for (y in startY until (startY + patch).coerceAtMost(height)) {
                val rowOffset = y * width
                for (x in startX until (startX + patch).coerceAtMost(width)) {
                    val argb = pixels[rowOffset + x]
                    val a = (argb ushr 24) and 0xFF
                    if (a >= 200) {
                        sumR += (argb ushr 16) and 0xFF
                        sumG += (argb ushr 8) and 0xFF
                        sumB += argb and 0xFF
                        count++
                    }
                }
            }
        }

        sampleRect(0, 0)
        sampleRect((width - patch).coerceAtLeast(0), 0)
        sampleRect(0, (height - patch).coerceAtLeast(0))
        sampleRect((width - patch).coerceAtLeast(0), (height - patch).coerceAtLeast(0))

        if (count == 0L) {
            return CornerSample(255, 255, 255, hasOpaque = false)
        }
        return CornerSample(
            r = (sumR / count).toInt().coerceIn(0, 255),
            g = (sumG / count).toInt().coerceIn(0, 255),
            b = (sumB / count).toInt().coerceIn(0, 255),
            hasOpaque = true,
        )
    }

    private fun autoCropPixels(
        pixels: IntArray,
        width: Int,
        height: Int,
    ): ProcessedPixelBuffer {
        var minX = width
        var minY = height
        var maxX = -1
        var maxY = -1

        for (y in 0 until height) {
            val rowOffset = y * width
            for (x in 0 until width) {
                val alpha = (pixels[rowOffset + x] ushr 24) and 0xFF
                if (alpha > 12) {
                    if (x < minX) minX = x
                    if (x > maxX) maxX = x
                    if (y < minY) minY = y
                    if (y > maxY) maxY = y
                }
            }
        }

        if (maxX < minX || maxY < minY) {
            return ProcessedPixelBuffer(width, height, pixels)
        }

        val contentW = maxX - minX + 1
        val contentH = maxY - minY + 1
        // Leave a small breathing margin (~4% of content size, bounded 6..24px)
        val margin = (max(contentW, contentH) * 0.04f).roundToInt().coerceIn(6, 24)

        val cropLeft = (minX - margin).coerceAtLeast(0)
        val cropTop = (minY - margin).coerceAtLeast(0)
        val cropRight = (maxX + margin).coerceAtMost(width - 1)
        val cropBottom = (maxY + margin).coerceAtMost(height - 1)

        val newW = (cropRight - cropLeft + 1).coerceAtLeast(1)
        val newH = (cropBottom - cropTop + 1).coerceAtLeast(1)

        if (newW == width && newH == height) {
            return ProcessedPixelBuffer(width, height, pixels)
        }

        val cropped = IntArray(newW * newH)
        for (y in 0 until newH) {
            val srcOffset = (cropTop + y) * width + cropLeft
            val dstOffset = y * newW
            System.arraycopy(pixels, srcOffset, cropped, dstOffset, newW)
        }
        return ProcessedPixelBuffer(newW, newH, cropped)
    }

    private fun luminance01(r: Int, g: Int, b: Int): Float =
        (0.299f * r + 0.587f * g + 0.114f * b) / 255f

    private fun saturation01(r: Int, g: Int, b: Int): Float {
        val hi = max(r, max(g, b))
        val lo = min(r, min(g, b))
        return (hi - lo) / 255f
    }

    fun getDeviceImagesDir(context: Context): File {
        val dir = File(context.filesDir, DEVICE_IMAGES_DIR)
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return dir
    }

    /**
     * Saves the bitmap as lossless transparent PNG inside `filesDir/device_images/`.
     */
    suspend fun saveDeviceImagePng(
        context: Context,
        bitmap: Bitmap,
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val dir = getDeviceImagesDir(context)
            if (!dir.exists() && !dir.mkdirs()) {
                return@withContext Result.failure(
                    IllegalStateException("保存フォルダの作成に失敗しました（device_images）"),
                )
            }
            val fileName = "device_${System.currentTimeMillis()}_${UUID.randomUUID().toString().replace("-", "").take(8)}.png"
            val outFile = File(dir, fileName)
            val baseCanonical = dir.canonicalPath + File.separator
            require(outFile.canonicalPath.startsWith(baseCanonical)) {
                "保存先パスが不正です"
            }

            val prepared = resizeIfNeeded(bitmap, DEFAULT_MAX_SIDE_PX)
            FileOutputStream(outFile).use { stream ->
                val ok = prepared.compress(Bitmap.CompressFormat.PNG, 100, stream)
                check(ok) { "PNGの書き出しに失敗しました" }
                stream.flush()
            }
            Result.success(outFile.absolutePath)
        } catch (e: Throwable) {
            val detail = e.message?.take(60)?.ifBlank { null } ?: "詳細不明"
            Result.failure(
                IllegalStateException("画像の保存に失敗しました（${e::class.java.simpleName}: $detail）", e),
            )
        }
    }

    /**
     * Safely deletes a previously saved image only if it resides inside `filesDir/device_images/`.
     */
    fun deleteManagedImageIfExists(context: Context, path: String) {
        if (path.isBlank()) return
        runCatching {
            val dir = getDeviceImagesDir(context)
            val target = File(path)
            val baseCanonical = dir.canonicalPath + File.separator
            if (target.exists() && target.isFile && target.canonicalPath.startsWith(baseCanonical)) {
                target.delete()
            }
        }
    }

    fun getColorOsHeroBgDir(context: Context): File {
        val dir = File(context.filesDir, COLOROS_HERO_BG_DIR)
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return dir
    }

    /**
     * Imports a user-selected photo for the ColorOS 17 hero background strictly via
     * `contentResolver.openInputStream(uri)` (never `File(uri.path)`) into a software
     * `ARGB_8888` Bitmap, resizes to [maxSidePx], and saves as compressed JPEG inside
     * `filesDir/coloros_hero_bg/`.
     */
    suspend fun importColorOsHeroBackground(
        context: Context,
        uri: Uri,
        maxSidePx: Int = COLOROS_HERO_MAX_SIDE_PX,
    ): Result<String> = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        try {
            // Decode strictly through ContentResolver.openInputStream into a software Bitmap
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            val boundsStream = resolver.openInputStream(uri)
                ?: return@withContext Result.failure(
                    IllegalStateException("背景画像のストリーム取得に失敗しました"),
                )
            boundsStream.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }

            val sampleSize = if (bounds.outWidth > 0 && bounds.outHeight > 0) {
                calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxSidePx)
            } else {
                1
            }

            val decodeOptions = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
                inMutable = true
            }
            val decodeStream = resolver.openInputStream(uri)
                ?: return@withContext Result.failure(
                    IllegalStateException("背景画像の再読み込みに失敗しました"),
                )
            var decoded: Bitmap? = decodeStream.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOptions)
            }

            // Fallback to ImageDecoder (software allocator) if format is HEIF/AVIF on API 28+
            if (decoded == null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val source = ImageDecoder.createSource(resolver, uri)
                decoded = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    decoder.isMutableRequired = true
                    val srcW = info.size.width
                    val srcH = info.size.height
                    val longest = max(srcW, srcH)
                    if (longest > maxSidePx && srcW > 0 && srcH > 0) {
                        val scale = maxSidePx.toFloat() / longest.toFloat()
                        decoder.setTargetSize(
                            (srcW * scale).roundToInt().coerceAtLeast(1),
                            (srcH * scale).roundToInt().coerceAtLeast(1),
                        )
                    }
                }
            }

            val sourceBitmap = decoded
                ?: return@withContext Result.failure(
                    IllegalStateException("選択した画像をデコードできませんでした"),
                )

            val prepared = resizeIfNeeded(sourceBitmap, maxSidePx)
            val dir = getColorOsHeroBgDir(context)
            if (!dir.exists() && !dir.mkdirs()) {
                return@withContext Result.failure(
                    IllegalStateException("保存フォルダの作成に失敗しました（coloros_hero_bg）"),
                )
            }
            val fileName = "hero_bg_${System.currentTimeMillis()}_${UUID.randomUUID().toString().replace("-", "").take(8)}.jpg"
            val outFile = File(dir, fileName)
            val baseCanonical = dir.canonicalPath + File.separator
            require(outFile.canonicalPath.startsWith(baseCanonical)) {
                "保存先パスが不正です"
            }

            FileOutputStream(outFile).use { stream ->
                val ok = prepared.compress(Bitmap.CompressFormat.JPEG, 88, stream)
                check(ok) { "JPEGの書き出しに失敗しました" }
                stream.flush()
            }
            Result.success(outFile.absolutePath)
        } catch (e: Throwable) {
            val detail = e.message?.take(60)?.ifBlank { null } ?: "詳細不明"
            Result.failure(
                IllegalStateException("背景画像の保存に失敗しました（${e::class.java.simpleName}: $detail）", e),
            )
        }
    }

    /**
     * Safely deletes a previously saved ColorOS hero background only inside `filesDir/coloros_hero_bg/`.
     */
    fun deleteColorOsHeroBgIfExists(context: Context, path: String) {
        if (path.isBlank()) return
        runCatching {
            val dir = getColorOsHeroBgDir(context)
            val target = File(path)
            val baseCanonical = dir.canonicalPath + File.separator
            if (target.exists() && target.isFile && target.canonicalPath.startsWith(baseCanonical)) {
                target.delete()
            }
        }
    }

    /**
     * Safely decodes a photo picked via Android Photo Picker (`PickVisualMedia`) strictly via
     * `ContentResolver` (never `File(uri.path)`), guaranteeing a mutable software `ARGB_8888` Bitmap
     * safe for pixel-level background cutout processing.
     */
    suspend fun loadBitmapFromUri(
        context: Context,
        uri: Uri,
        maxSidePx: Int = DEFAULT_MAX_SIDE_PX,
    ): Result<Bitmap> = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        var imageDecoderError: Throwable? = null

        // Primary path on API 28+: ImageDecoder handles HEIF/HEIC/WebP/EXIF rotation cleanly
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            try {
                val source = ImageDecoder.createSource(resolver, uri)
                val decoded = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    decoder.isMutableRequired = true
                    val srcW = info.size.width
                    val srcH = info.size.height
                    val longest = max(srcW, srcH)
                    if (longest > maxSidePx && srcW > 0 && srcH > 0) {
                        val scale = maxSidePx.toFloat() / longest.toFloat()
                        decoder.setTargetSize(
                            (srcW * scale).roundToInt().coerceAtLeast(1),
                            (srcH * scale).roundToInt().coerceAtLeast(1),
                        )
                    }
                }
                return@withContext Result.success(ensureMutableSoftwareArgb8888(decoded))
            } catch (e: Throwable) {
                imageDecoderError = e
            }
        }

        // Fallback path (API < 28 or if ImageDecoder failed): strict 2-pass openInputStream
        try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            val boundsStream = resolver.openInputStream(uri)
                ?: return@withContext Result.failure(
                    IllegalStateException(
                        buildUriErrorMessage("ストリーム取得失敗（openInputStream=null）", imageDecoderError),
                    ),
                )
            boundsStream.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }

            val sampleSize = if (bounds.outWidth > 0 && bounds.outHeight > 0) {
                calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxSidePx)
            } else {
                1
            }

            val decodeOptions = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
                inMutable = true
            }
            val decodeStream = resolver.openInputStream(uri)
                ?: return@withContext Result.failure(
                    IllegalStateException(
                        buildUriErrorMessage("再オープン時のストリーム取得失敗", imageDecoderError),
                    ),
                )
            val decoded = decodeStream.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOptions)
            } ?: return@withContext Result.failure(
                IllegalStateException(
                    buildUriErrorMessage(
                        "デコード結果null（形式: ${resolver.getType(uri) ?: "不明"}）",
                        imageDecoderError,
                    ),
                ),
            )

            Result.success(resizeIfNeeded(decoded, maxSidePx))
        } catch (e: Throwable) {
            val detail = e.message?.take(60)?.ifBlank { null } ?: "詳細不明"
            Result.failure(
                IllegalStateException(
                    "画像読み込みエラー（${e::class.java.simpleName}: $detail）",
                    e,
                ),
            )
        }
    }

    private fun buildUriErrorMessage(primaryReason: String, priorError: Throwable?): String {
        val prior = priorError?.let {
            val msg = it.message?.take(40)?.ifBlank { null }
            if (msg != null) " / ${it::class.java.simpleName}: $msg" else " / ${it::class.java.simpleName}"
        }.orEmpty()
        return "画像を読み込めませんでした（$primaryReason$prior）"
    }

    /**
     * Safely loads an existing local device image (supports PNG, JPEG, WebP).
     */
    suspend fun loadBitmapFromFile(
        path: String,
        maxSidePx: Int = DEFAULT_MAX_SIDE_PX,
    ): Bitmap? = withContext(Dispatchers.IO) {
        if (path.isBlank()) return@withContext null
        runCatching {
            val file = File(path)
            if (!file.exists() || !file.isFile) return@runCatching null
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null

            val options = BitmapFactory.Options().apply {
                inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxSidePx)
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            BitmapFactory.decodeFile(file.absolutePath, options)?.let { bmp ->
                resizeIfNeeded(bmp, maxSidePx)
            }
        }.getOrNull()
    }

    fun calculateInSampleSize(width: Int, height: Int, maxSidePx: Int): Int {
        if (width <= 0 || height <= 0 || maxSidePx <= 0) return 1
        var sample = 1
        val longest = max(width, height)
        while ((longest / (sample * 2)) >= maxSidePx) {
            sample *= 2
        }
        return sample.coerceAtLeast(1)
    }

    /**
     * Convenience helper for tests/preview to check if a pixel color is considered opaque.
     */
    fun hasVisibleAlpha(argb: Int): Boolean = abs((argb ushr 24) and 0xFF) > 12

    fun argb(a: Int, r: Int, g: Int, b: Int): Int = Color.argb(a, r, g, b)
}
