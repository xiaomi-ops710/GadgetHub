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
 * Normalized tap-to-erase flood-fill seed on the uncropped source image (`0f..1f`).
 */
data class TapEraseSeed(
    val xNorm: Float,
    val yNorm: Float,
    val tolerance: Float = 0.24f,
)

/**
 * Configuration parameters for white/off-white background cutout, interior pocket removal,
 * tap-to-erase flood-fill, edge feathering/defringing, and auto-cropping.
 */
data class CutoutOptions(
    val applyCutout: Boolean = true,
    /** 0f..1f: higher values treat darker/warmer off-whites and light studio shadows as background. */
    val tolerance: Float = 0.32f,
    /** 0f..1f: controls soft alpha feathering & white-fringe color decontamination along cutout edges. */
    val edgeSmoothness: Float = 0.50f,
    /** Automatically trims transparent margins around the subject with balanced breathing room. */
    val autoCrop: Boolean = true,
    /** Also removes enclosed neutral-white interior gaps (e.g. watch strap holes, headphone arches). */
    val removeInteriorWhites: Boolean = false,
    /** User-tapped flood-fill erase regions applied in source-image normalized coordinates. */
    val tapEraseSeeds: List<TapEraseSeed> = emptyList(),
)

/**
 * Pure pixel-array processing result (kept Android-Bitmap-independent for fast JVM unit testing).
 */
data class ProcessedPixelBuffer(
    val width: Int,
    val height: Int,
    val pixels: IntArray,
    val cropLeft: Int = 0,
    val cropTop: Int = 0,
    val sourceWidth: Int = width,
    val sourceHeight: Int = height,
)

data class ProcessedBitmapResult(
    val bitmap: Bitmap,
    val cropLeft: Int,
    val cropTop: Int,
    val sourceWidth: Int,
    val sourceHeight: Int,
)

/**
 * Pure Kotlin offline image processing & local PNG storage for device artwork.
 *
 * Key algorithm design:
 * 1. Estimates dominant backdrop RGB across 8 perimeter patches (4 corners + 4 edge midpoints),
 *    so a single shadowed corner or watermark does not corrupt background detection.
 * 2. Runs 4-connected BFS from the image perimeter using RGB Euclidean distance + HSV neutral-white
 *    thresholds + gentle gradient step continuity, cleanly cutting off-white / light-gray JPEG backgrounds.
 * 3. Optionally removes enclosed neutral-white interior pockets (`removeInteriorWhites`) for watch
 *    straps, headphone arches, and camera rings while protecting colorful screens.
 * 4. Applies user-tapped flood-fill erase seeds (`tapEraseSeeds`) with Undo/Reset support.
 * 5. Performs multi-source distance feathering and un-premultiplied white-halo defringing along all
 *    newly exposed foreground boundaries.
 * 6. Tightly auto-crops transparent margins while preserving a small balanced padding.
 */
object DeviceImageProcessor {
    const val DEFAULT_MAX_SIDE_PX = 1024
    const val PREVIEW_MAX_SIDE_PX = 768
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
    ): Bitmap = processBitmapWithBounds(source, options, maxSidePx).bitmap

    suspend fun processBitmapWithBounds(
        source: Bitmap,
        options: CutoutOptions,
        maxSidePx: Int = DEFAULT_MAX_SIDE_PX,
    ): ProcessedBitmapResult = withContext(Dispatchers.Default) {
        val normalized = resizeIfNeeded(source, maxSidePx)
        val w = normalized.width
        val h = normalized.height
        if (w <= 0 || h <= 0) {
            return@withContext ProcessedBitmapResult(
                bitmap = normalized,
                cropLeft = 0,
                cropTop = 0,
                sourceWidth = w.coerceAtLeast(1),
                sourceHeight = h.coerceAtLeast(1),
            )
        }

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
        ProcessedBitmapResult(
            bitmap = outBitmap,
            cropLeft = result.cropLeft,
            cropTop = result.cropTop,
            sourceWidth = result.sourceWidth,
            sourceHeight = result.sourceHeight,
        )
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
            val safeW = width.coerceAtLeast(1)
            val safeH = height.coerceAtLeast(1)
            return ProcessedPixelBuffer(safeW, safeH, srcPixels.copyOf(), 0, 0, safeW, safeH)
        }

        val total = width * height
        val out = srcPixels.copyOf(total)
        val tolerance = options.tolerance.coerceIn(0f, 1f)
        val edgeSmoothness = options.edgeSmoothness.coerceIn(0f, 1f)

        val hasCutoutWork = options.applyCutout || options.tapEraseSeeds.isNotEmpty()
        if (hasCutoutWork) {
            applyCutoutPipeline(
                pixels = out,
                width = width,
                height = height,
                applyExteriorCutout = options.applyCutout,
                removeInteriorWhites = options.applyCutout && options.removeInteriorWhites,
                tapEraseSeeds = options.tapEraseSeeds,
                tolerance = tolerance,
                edgeSmoothness = edgeSmoothness,
            )
        }

        return if (options.autoCrop) {
            autoCropPixels(out, width, height)
        } else {
            ProcessedPixelBuffer(
                width = width,
                height = height,
                pixels = out,
                cropLeft = 0,
                cropTop = 0,
                sourceWidth = width,
                sourceHeight = height,
            )
        }
    }

    private fun applyCutoutPipeline(
        pixels: IntArray,
        width: Int,
        height: Int,
        applyExteriorCutout: Boolean,
        removeInteriorWhites: Boolean,
        tapEraseSeeds: List<TapEraseSeed>,
        tolerance: Float,
        edgeSmoothness: Float,
    ) {
        val total = width * height
        val (bgR, bgG, bgB, hasOpaquePerimeter) = estimatePerimeterBackgroundColor(pixels, width, height)
        val bgLum = luminance01(bgR, bgG, bgB)
        val bgSat = hsvSaturation01(bgR, bgG, bgB)
        val isWhiteLikeBackdrop = hasOpaquePerimeter && bgLum >= 0.68f && bgSat <= 0.22f

        // Practical Euclidean RGB threshold tuned so off-white / light-gray JPEGs cut cleanly at 25-45%
        val distThreshold = 16f + tolerance * 144f
        val distThresholdSq = distThreshold * distThreshold
        // Neutral off-white / light-gray studio backdrop criterion
        val whiteLumThreshold = (0.93f - tolerance * 0.34f).coerceIn(0.56f, 0.96f)
        val whiteSatThreshold = (0.09f + tolerance * 0.17f).coerceIn(0.07f, 0.30f)
        // Local neighbor continuity threshold for soft studio gradients along outer edges
        val gradientStepSq = (12f + tolerance * 28f).let { it * it }
        val gradientMinLum = (whiteLumThreshold - 0.08f).coerceAtLeast(0.52f)

        val isBackground = BooleanArray(total)
        val queue = IntArray(total)
        var removedCount = 0

        if (applyExteriorCutout) {
            fun isExteriorCandidate(argb: Int, prevArgb: Int?): Boolean {
                val a = (argb ushr 24) and 0xFF
                if (a < 18) return true
                if (!hasOpaquePerimeter) return false
                val r = (argb ushr 16) and 0xFF
                val g = (argb ushr 8) and 0xFF
                val b = argb and 0xFF

                val dr = (r - bgR).toFloat()
                val dg = (g - bgG).toFloat()
                val db = (b - bgB).toFloat()
                if (dr * dr + dg * dg + db * db <= distThresholdSq) return true

                if (isWhiteLikeBackdrop) {
                    val lum = luminance01(r, g, b)
                    val sat = hsvSaturation01(r, g, b)
                    if (lum >= whiteLumThreshold && sat <= whiteSatThreshold) {
                        return true
                    }
                    // Allow smooth neutral-gray studio shadow transitions adjacent to confirmed background
                    if (prevArgb != null && lum >= gradientMinLum && sat <= whiteSatThreshold * 0.92f) {
                        val pr = (prevArgb ushr 16) and 0xFF
                        val pg = (prevArgb ushr 8) and 0xFF
                        val pb = prevArgb and 0xFF
                        val ndr = (r - pr).toFloat()
                        val ndg = (g - pg).toFloat()
                        val ndb = (b - pb).toFloat()
                        if (ndr * ndr + ndg * ndg + ndb * ndb <= gradientStepSq) {
                            return true
                        }
                    }
                }
                return false
            }

            var head = 0
            var tail = 0
            fun enqueueIfBg(idx: Int, prevArgb: Int?) {
                if (!isBackground[idx] && isExteriorCandidate(pixels[idx], prevArgb)) {
                    isBackground[idx] = true
                    queue[tail++] = idx
                }
            }

            // Seed BFS strictly from all 4 outer edges of the image
            for (x in 0 until width) {
                enqueueIfBg(x, null)
                enqueueIfBg((height - 1) * width + x, null)
            }
            for (y in 1 until height - 1) {
                enqueueIfBg(y * width, null)
                enqueueIfBg(y * width + (width - 1), null)
            }

            // 4-connected BFS prevents leaking diagonally through crisp 1px dark device bezels
            while (head < tail) {
                val idx = queue[head++]
                val curArgb = pixels[idx]
                val x = idx % width
                val y = idx / width

                if (x > 0) enqueueIfBg(idx - 1, curArgb)
                if (x + 1 < width) enqueueIfBg(idx + 1, curArgb)
                if (y > 0) enqueueIfBg(idx - width, curArgb)
                if (y + 1 < height) enqueueIfBg(idx + width, curArgb)
            }

            // Guard: if the entire image was classified as background, keep pixels untouched
            if (tail < total) {
                removedCount = tail
            } else {
                isBackground.fill(false)
            }
        }

        // Optional enclosed neutral-white interior pocket removal (e.g. watch strap loop, headphone arch)
        if (removeInteriorWhites) {
            val interiorLumThreshold = (0.94f - tolerance * 0.24f).coerceIn(0.68f, 0.97f)
            val interiorSatThreshold = (0.06f + tolerance * 0.09f).coerceIn(0.05f, 0.17f)
            val interiorDistSq = (12f + tolerance * 95f).let { it * it }
            val refR = if (isWhiteLikeBackdrop) bgR else 248
            val refG = if (isWhiteLikeBackdrop) bgG else 248
            val refB = if (isWhiteLikeBackdrop) bgB else 248

            fun isInteriorWhite(argb: Int): Boolean {
                val a = (argb ushr 24) and 0xFF
                if (a < 18) return false
                val r = (argb ushr 16) and 0xFF
                val g = (argb ushr 8) and 0xFF
                val b = argb and 0xFF
                val lum = luminance01(r, g, b)
                val sat = hsvSaturation01(r, g, b)
                if (lum < interiorLumThreshold || sat > interiorSatThreshold) return false
                val dr = (r - refR).toFloat()
                val dg = (g - refG).toFloat()
                val db = (b - refB).toFloat()
                return (dr * dr + dg * dg + db * db) <= interiorDistSq || lum >= 0.94f
            }

            // Only clear enclosed neutral-white connected components of meaningful size (>= 9 px)
            // so tiny specular highlights on shiny metal/glass are preserved.
            val visited = BooleanArray(total)
            val componentBuf = IntArray(total)
            val minPocketPixels = 9
            val maxPocketPixels = (total * 0.35f).roundToInt().coerceAtLeast(minPocketPixels)

            for (i in 0 until total) {
                if (isBackground[i] || visited[i]) continue
                if (!isInteriorWhite(pixels[i])) continue

                var cHead = 0
                var cTail = 0
                visited[i] = true
                componentBuf[cTail++] = i

                while (cHead < cTail) {
                    val idx = componentBuf[cHead++]
                    val x = idx % width
                    val y = idx / width

                    fun tryVisit(nIdx: Int) {
                        if (!isBackground[nIdx] && !visited[nIdx] && isInteriorWhite(pixels[nIdx])) {
                            visited[nIdx] = true
                            componentBuf[cTail++] = nIdx
                        }
                    }
                    if (x > 0) tryVisit(idx - 1)
                    if (x + 1 < width) tryVisit(idx + 1)
                    if (y > 0) tryVisit(idx - width)
                    if (y + 1 < height) tryVisit(idx + width)
                }

                if (cTail in minPocketPixels..maxPocketPixels && removedCount + cTail < total) {
                    for (k in 0 until cTail) {
                        isBackground[componentBuf[k]] = true
                    }
                    removedCount += cTail
                }
            }
        }

        // User tap-to-erase flood-fill seeds (applied in order, respecting current tolerance)
        for (seed in tapEraseSeeds) {
            val sx = (seed.xNorm * (width - 1)).roundToInt().coerceIn(0, width - 1)
            val sy = (seed.yNorm * (height - 1)).roundToInt().coerceIn(0, height - 1)
            val seedIdx = sy * width + sx
            if (isBackground[seedIdx]) continue

            val seedArgb = pixels[seedIdx]
            val seedAlpha = (seedArgb ushr 24) and 0xFF
            if (seedAlpha < 18) continue

            val seedR = (seedArgb ushr 16) and 0xFF
            val seedG = (seedArgb ushr 8) and 0xFF
            val seedB = seedArgb and 0xFF
            val seedTol = seed.tolerance.coerceIn(0.05f, 0.90f)
            val seedDist = 14f + seedTol * 126f
            val seedDistSq = seedDist * seedDist
            val seedIsNeutral = hsvSaturation01(seedR, seedG, seedB) <= 0.18f

            var sHead = 0
            var sTail = 0
            val localVisited = BooleanArray(total)
            localVisited[seedIdx] = true
            queue[sTail++] = seedIdx

            while (sHead < sTail) {
                val idx = queue[sHead++]
                val x = idx % width
                val y = idx / width

                fun trySeedNeighbor(nIdx: Int) {
                    if (isBackground[nIdx] || localVisited[nIdx]) return
                    val argb = pixels[nIdx]
                    val a = (argb ushr 24) and 0xFF
                    if (a < 18) return
                    val r = (argb ushr 16) and 0xFF
                    val g = (argb ushr 8) and 0xFF
                    val b = argb and 0xFF
                    val dr = (r - seedR).toFloat()
                    val dg = (g - seedG).toFloat()
                    val db = (b - seedB).toFloat()
                    val withinDist = (dr * dr + dg * dg + db * db) <= seedDistSq
                    val satOk = !seedIsNeutral || hsvSaturation01(r, g, b) <= 0.24f + seedTol * 0.14f
                    if (withinDist && satOk) {
                        localVisited[nIdx] = true
                        queue[sTail++] = nIdx
                    }
                }
                if (x > 0) trySeedNeighbor(idx - 1)
                if (x + 1 < width) trySeedNeighbor(idx + 1)
                if (y > 0) trySeedNeighbor(idx - width)
                if (y + 1 < height) trySeedNeighbor(idx + width)
            }

            // Guard against wiping the entire remaining image in one tap
            if (removedCount + sTail < total) {
                for (k in 0 until sTail) {
                    isBackground[queue[k]] = true
                }
                removedCount += sTail
            }
        }

        if (removedCount <= 0 || removedCount >= total) {
            return
        }

        // Clear all confirmed background pixels to fully transparent
        for (i in 0 until total) {
            if (isBackground[i]) {
                pixels[i] = 0x00000000
            }
        }

        // Soft edge feathering + un-premultiplied white-halo decontamination along all foreground borders
        val featherRadius = (edgeSmoothness * 4f).roundToInt().coerceIn(0, 4)
        if (featherRadius <= 0) return

        val distFromBg = IntArray(total) { -1 }
        var fHead = 0
        var fTail = 0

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

        val softBandMaxDist = distThreshold * (1.40f + edgeSmoothness * 0.90f)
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

                val distanceWeight = d.toFloat() / (featherRadius + 1f)
                val colorProximity = if (dist < softBandMaxDist) {
                    (1f - ((dist - distThreshold).coerceAtLeast(0f) / (softBandMaxDist - distThreshold).coerceAtLeast(1f)))
                        .coerceIn(0f, 1f)
                } else {
                    0f
                }

                // Combine gentle geometric anti-aliasing on d==1 with color-aware halo feathering
                val geometricFactor = if (d == 1) (1f - 0.34f * edgeSmoothness) else 1f
                val haloFactor = 1f - colorProximity * (1f - distanceWeight) * (0.82f * edgeSmoothness + 0.14f)
                val alphaScale = min(geometricFactor, haloFactor).coerceIn(0.06f, 1f)
                val newAlpha = (a * alphaScale).roundToInt().coerceIn(0, 255)

                // Un-premultiplied color defringing removes white/gray halos on dark cards
                var nr = r
                var ng = g
                var nb = b
                if (isWhiteLikeBackdrop && newAlpha in 18..244) {
                    val alpha01 = (newAlpha / 255f).coerceIn(0.22f, 1f)
                    val blend = ((1f - alpha01) * 0.72f * edgeSmoothness).coerceIn(0f, 0.75f)
                    val unR = ((r - (1f - alpha01) * bgR) / alpha01).coerceIn(0f, 255f)
                    val unG = ((g - (1f - alpha01) * bgG) / alpha01).coerceIn(0f, 255f)
                    val unB = ((b - (1f - alpha01) * bgB) / alpha01).coerceIn(0f, 255f)
                    nr = (r + (unR - r) * blend).roundToInt().coerceIn(0, 255)
                    ng = (g + (unG - g) * blend).roundToInt().coerceIn(0, 255)
                    nb = (b + (unB - b) * blend).roundToInt().coerceIn(0, 255)
                }

                pixels[i] = (newAlpha shl 24) or (nr shl 16) or (ng shl 8) or nb
            }
        }
    }

    private data class PerimeterSample(
        val r: Int,
        val g: Int,
        val b: Int,
        val hasOpaque: Boolean,
    )

    /**
     * Samples 8 patches around the outer perimeter (4 corners + 4 edge midpoints) and uses
     * median channel values so a single shadowed corner or watermark never skews background color.
     */
    private fun estimatePerimeterBackgroundColor(
        pixels: IntArray,
        width: Int,
        height: Int,
    ): PerimeterSample {
        val patch = min(4, min(width, height))
        val patchRs = ArrayList<Int>(8)
        val patchGs = ArrayList<Int>(8)
        val patchBs = ArrayList<Int>(8)

        fun samplePatch(startX: Int, startY: Int) {
            var sumR = 0L
            var sumG = 0L
            var sumB = 0L
            var count = 0L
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
            if (count > 0L) {
                patchRs.add((sumR / count).toInt().coerceIn(0, 255))
                patchGs.add((sumG / count).toInt().coerceIn(0, 255))
                patchBs.add((sumB / count).toInt().coerceIn(0, 255))
            }
        }

        val maxX = (width - patch).coerceAtLeast(0)
        val maxY = (height - patch).coerceAtLeast(0)
        val midX = (width / 2 - patch / 2).coerceIn(0, maxX)
        val midY = (height / 2 - patch / 2).coerceIn(0, maxY)

        // 4 corners + 4 edge midpoints
        samplePatch(0, 0)
        samplePatch(maxX, 0)
        samplePatch(0, maxY)
        samplePatch(maxX, maxY)
        samplePatch(midX, 0)
        samplePatch(midX, maxY)
        samplePatch(0, midY)
        samplePatch(maxX, midY)

        if (patchRs.isEmpty()) {
            return PerimeterSample(255, 255, 255, hasOpaque = false)
        }
        patchRs.sort()
        patchGs.sort()
        patchBs.sort()
        val mid = patchRs.size / 2
        return PerimeterSample(
            r = patchRs[mid],
            g = patchGs[mid],
            b = patchBs[mid],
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
            return ProcessedPixelBuffer(width, height, pixels, 0, 0, width, height)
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
            return ProcessedPixelBuffer(width, height, pixels, 0, 0, width, height)
        }

        val cropped = IntArray(newW * newH)
        for (y in 0 until newH) {
            val srcOffset = (cropTop + y) * width + cropLeft
            val dstOffset = y * newW
            System.arraycopy(pixels, srcOffset, cropped, dstOffset, newW)
        }
        return ProcessedPixelBuffer(
            width = newW,
            height = newH,
            pixels = cropped,
            cropLeft = cropLeft,
            cropTop = cropTop,
            sourceWidth = width,
            sourceHeight = height,
        )
    }

    private fun luminance01(r: Int, g: Int, b: Int): Float =
        (0.299f * r + 0.587f * g + 0.114f * b) / 255f

    private fun hsvSaturation01(r: Int, g: Int, b: Int): Float {
        val hi = max(r, max(g, b))
        if (hi <= 0) return 0f
        val lo = min(r, min(g, b))
        return (hi - lo).toFloat() / hi.toFloat()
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
