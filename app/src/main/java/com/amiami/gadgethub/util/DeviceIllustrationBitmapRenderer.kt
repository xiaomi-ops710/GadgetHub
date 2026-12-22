package com.amiami.gadgethub.util

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import com.amiami.gadgethub.data.DeviceEntity
import com.amiami.gadgethub.data.DeviceIllustrationPreset
import com.amiami.gadgethub.data.IllustrationCutoutType
import com.amiami.gadgethub.data.IllustrationDeviceType
import com.amiami.gadgethub.data.IllustrationFrameStyle
import com.amiami.gadgethub.data.IllustrationOrientation
import java.io.File
import kotlin.math.max
import kotlin.math.min

/**
 * Pure Android Canvas renderer for [DeviceIllustrationPreset] and safe bounded loader for local
 * device photos. Shared by both high-res PNG SNS exports and lightweight home-screen widgets
 * (avoiding Compose UI-thread dependencies and TransactionTooLargeException OOMs).
 */
object DeviceIllustrationBitmapRenderer {

    fun loadOrRenderDeviceArtwork(
        device: DeviceEntity,
        targetSizePx: Int,
    ): Bitmap? {
        val safeSize = targetSizePx.coerceIn(48, 1200)
        val preset = DeviceIllustrationPreset.parse(device.imagePath)
        if (preset != null) {
            return renderPresetToBitmap(preset, safeSize, safeSize)
        }
        if (device.imagePath.isNotBlank()) {
            decodeBoundedFileBitmap(device.imagePath, safeSize)?.let { return it }
        }
        return null
    }

    fun decodeBoundedFileBitmap(path: String, maxDimensionPx: Int): Bitmap? {
        val trimmed = path.trim()
        if (trimmed.isEmpty() || DeviceIllustrationPreset.isPresetUri(trimmed)) return null
        val file = File(trimmed)
        if (!file.exists() || !file.isFile) return null
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            val rawW = bounds.outWidth
            val rawH = bounds.outHeight
            if (rawW <= 0 || rawH <= 0) return null

            var inSampleSize = 1
            val target = maxDimensionPx.coerceAtLeast(48)
            while ((rawW / inSampleSize) > target * 2 || (rawH / inSampleSize) > target * 2) {
                inSampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply {
                this.inSampleSize = inSampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val decoded = BitmapFactory.decodeFile(file.absolutePath, decodeOpts) ?: return null
            val maxSide = max(decoded.width, decoded.height)
            if (maxSide <= target) {
                decoded
            } else {
                val scale = target.toFloat() / maxSide.toFloat()
                val newW = (decoded.width * scale).toInt().coerceAtLeast(1)
                val newH = (decoded.height * scale).toInt().coerceAtLeast(1)
                val scaled = Bitmap.createScaledBitmap(decoded, newW, newH, true)
                if (scaled !== decoded) decoded.recycle()
                scaled
            }
        }.getOrNull()
    }

    fun renderPresetToBitmap(
        preset: DeviceIllustrationPreset,
        widthPx: Int,
        heightPx: Int,
    ): Bitmap {
        val w = widthPx.coerceIn(32, 1400)
        val h = heightPx.coerceIn(32, 1400)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawPresetOnCanvas(
            canvas = canvas,
            preset = preset,
            bounds = RectF(0f, 0f, w.toFloat(), h.toFloat()),
        )
        return bitmap
    }

    fun drawPresetOnCanvas(
        canvas: Canvas,
        preset: DeviceIllustrationPreset,
        bounds: RectF,
    ) {
        val width = bounds.width()
        val height = bounds.height()
        if (width <= 2f || height <= 2f) return

        if (preset.deviceType == IllustrationDeviceType.EARPHONES) {
            EarphoneBitmapRenderer.drawOnCanvas(canvas, preset, bounds)
            return
        }
        if (preset.deviceType == IllustrationDeviceType.SMARTWATCH) {
            WatchBitmapRenderer.drawOnCanvas(canvas, preset, bounds)
            return
        }
        if (preset.deviceType.isPcType) {
            PcBitmapRenderer.drawOnCanvas(canvas, preset, bounds)
            return
        }

        val isTablet = preset.deviceType == IllustrationDeviceType.TABLET
        val isLandscape = preset.orientation == IllustrationOrientation.LANDSCAPE
        val isClassic = preset.frameStyle == IllustrationFrameStyle.CLASSIC

        val targetAspect = when {
            !isTablet && !isLandscape -> 0.485f
            !isTablet && isLandscape -> 2.06f
            isTablet && !isLandscape -> 0.72f
            else -> 1.39f
        }

        val availW = width * 0.92f
        val availH = height * 0.92f
        val availAspect = availW / availH

        val bodyW: Float
        val bodyH: Float
        if (availAspect > targetAspect) {
            bodyH = availH
            bodyW = bodyH * targetAspect
        } else {
            bodyW = availW
            bodyH = bodyW / targetAspect
        }

        val left = bounds.left + (width - bodyW) / 2f
        val top = bounds.top + (height - bodyH) / 2f
        val shortSide = min(bodyW, bodyH)
        val outerRadius = shortSide * if (isTablet) 0.085f else if (isClassic) 0.145f else 0.18f

        val frameBase = preset.frameColor.frameArgb.toInt()
        val frameHighlight = preset.frameColor.frameHighlightArgb.toInt()
        val isLightFrame = colorLuminance(frameBase) > 0.55f
        val bezelInnerColor = if (isLightFrame) 0xFF20242A.toInt() else 0xFF0E1014.toInt()

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        // Side hardware buttons
        val btnThickness = (shortSide * 0.022f).coerceIn(1.2f, shortSide * 0.04f)
        if (!isLandscape) {
            val rightX = left + bodyW
            paint.color = withAlpha(frameHighlight, 0.85f)
            canvas.drawRoundRect(
                RectF(rightX - btnThickness * 0.25f, top + bodyH * 0.22f, rightX + btnThickness * 0.75f, top + bodyH * 0.34f),
                btnThickness,
                btnThickness,
                paint,
            )
            paint.color = withAlpha(frameBase, 0.92f)
            canvas.drawRoundRect(
                RectF(rightX - btnThickness * 0.25f, top + bodyH * 0.37f, rightX + btnThickness * 0.75f, top + bodyH * 0.445f),
                btnThickness,
                btnThickness,
                paint,
            )
        } else {
            paint.color = withAlpha(frameHighlight, 0.85f)
            canvas.drawRoundRect(
                RectF(left + bodyW * 0.22f, top - btnThickness * 0.75f, left + bodyW * 0.34f, top + btnThickness * 0.25f),
                btnThickness,
                btnThickness,
                paint,
            )
        }

        // Outer metallic/anodized frame body
        val bodyRect = RectF(left, top, left + bodyW, top + bodyH)
        paint.shader = LinearGradient(
            left,
            top,
            left + bodyW,
            top + bodyH,
            intArrayOf(frameHighlight, frameBase, frameBase),
            null,
            Shader.TileMode.CLAMP,
        )
        canvas.drawRoundRect(bodyRect, outerRadius, outerRadius, paint)
        paint.shader = null

        // Rim highlight
        val rimStroke = (shortSide * 0.018f).coerceIn(1f, shortSide * 0.028f)
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = rimStroke
            color = if (isLightFrame) withAlpha(Color.BLACK, 0.16f) else withAlpha(Color.WHITE, 0.20f)
        }
        canvas.drawRoundRect(
            RectF(
                left + rimStroke / 2f,
                top + rimStroke / 2f,
                left + bodyW - rimStroke / 2f,
                top + bodyH - rimStroke / 2f,
            ),
            outerRadius,
            outerRadius,
            strokePaint,
        )

        // Inner front plate
        val shellInset = (shortSide * 0.032f).coerceIn(1.5f, shortSide * 0.05f)
        val frontPlateColor = if (isClassic && isLightFrame) 0xFFF6F7FA.toInt() else bezelInnerColor
        val plateRadius = (outerRadius - shellInset * 0.65f).coerceAtLeast(2f)
        paint.color = frontPlateColor
        canvas.drawRoundRect(
            RectF(left + shellInset, top + shellInset, left + bodyW - shellInset, top + bodyH - shellInset),
            plateRadius,
            plateRadius,
            paint,
        )

        // Screen rect
        val sideBezel = shortSide * if (isTablet) 0.062f else if (isClassic) 0.065f else 0.056f
        val endBezel = if (isClassic) {
            shortSide * if (isTablet) 0.135f else 0.205f
        } else {
            sideBezel
        }

        val screenLeft: Float
        val screenTop: Float
        val screenW: Float
        val screenH: Float
        if (isClassic && isLandscape) {
            screenLeft = left + endBezel
            screenTop = top + sideBezel
            screenW = (bodyW - endBezel * 2f).coerceAtLeast(4f)
            screenH = (bodyH - sideBezel * 2f).coerceAtLeast(4f)
        } else {
            screenLeft = left + sideBezel
            screenTop = top + endBezel
            screenW = (bodyW - sideBezel * 2f).coerceAtLeast(4f)
            screenH = (bodyH - endBezel * 2f).coerceAtLeast(4f)
        }

        val screenRadius = if (isClassic) {
            (shortSide * 0.025f).coerceIn(1.5f, 8f)
        } else {
            (outerRadius - sideBezel * 0.72f).coerceAtLeast(3f)
        }

        val screenRect = RectF(screenLeft, screenTop, screenLeft + screenW, screenTop + screenH)
        val screenPath = Path().apply {
            addRoundRect(screenRect, screenRadius, screenRadius, Path.Direction.CW)
        }

        canvas.save()
        canvas.clipPath(screenPath)

        // Wallpaper gradient
        paint.shader = LinearGradient(
            screenLeft,
            screenTop,
            screenLeft + screenW,
            screenTop + screenH,
            intArrayOf(
                preset.frameColor.wallpaperTopArgb.toInt(),
                preset.frameColor.wallpaperMidArgb.toInt(),
                preset.frameColor.wallpaperBottomArgb.toInt(),
            ),
            null,
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(screenRect, paint)
        paint.shader = null

        // Ambient wallpaper orbs
        val orbColor = preset.frameColor.accentOrbArgb.toInt()
        val orbR1 = (min(screenW, screenH) * 0.72f).coerceAtLeast(4f)
        val orbX1 = screenLeft + screenW * 0.28f
        val orbY1 = screenTop + screenH * 0.34f
        paint.shader = RadialGradient(
            orbX1,
            orbY1,
            orbR1,
            intArrayOf(withAlpha(orbColor, 0.55f), Color.TRANSPARENT),
            null,
            Shader.TileMode.CLAMP,
        )
        canvas.drawCircle(orbX1, orbY1, orbR1, paint)

        val orbR2 = (min(screenW, screenH) * 0.60f).coerceAtLeast(4f)
        val orbX2 = screenLeft + screenW * 0.78f
        val orbY2 = screenTop + screenH * 0.72f
        paint.shader = RadialGradient(
            orbX2,
            orbY2,
            orbR2,
            intArrayOf(withAlpha(Color.WHITE, 0.24f), Color.TRANSPARENT),
            null,
            Shader.TileMode.CLAMP,
        )
        canvas.drawCircle(orbX2, orbY2, orbR2, paint)
        paint.shader = null

        // Subtle diagonal glass highlight
        val reflectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = withAlpha(Color.WHITE, 0.10f)
            strokeWidth = min(screenW, screenH) * 0.18f
            style = Paint.Style.STROKE
        }
        canvas.drawLine(
            screenLeft + screenW * 0.12f,
            screenTop,
            screenLeft + screenW * 0.75f,
            screenTop + screenH,
            reflectionPaint,
        )

        // Bottom gesture bar
        if (!isClassic) {
            val barW = screenW * if (isTablet) 0.24f else 0.34f
            val barH = (shortSide * 0.018f).coerceIn(1.4f, shortSide * 0.025f)
            val barY = screenTop + screenH - barH * 2.4f
            paint.color = withAlpha(Color.WHITE, 0.72f)
            canvas.drawRoundRect(
                RectF(screenLeft + (screenW - barW) / 2f, barY, screenLeft + (screenW + barW) / 2f, barY + barH),
                barH,
                barH,
                paint,
            )
        }

        // Camera cutout
        val cutoutColor = 0xFF0A0C0F.toInt()
        val lensTint = 0xFF284C72.toInt()
        when (preset.effectiveCutout) {
            IllustrationCutoutType.LEFT_PUNCH -> {
                val r = (shortSide * if (isTablet) 0.022f else 0.033f).coerceIn(1.8f, shortSide * 0.05f)
                val cx = screenLeft + screenW * if (isLandscape) 0.12f else 0.19f
                val cy = screenTop + r * 2.1f
                paint.color = cutoutColor
                canvas.drawCircle(cx, cy, r, paint)
                paint.color = lensTint
                canvas.drawCircle(cx - r * 0.15f, cy - r * 0.15f, r * 0.36f, paint)
            }

            IllustrationCutoutType.CENTER_PUNCH -> {
                val r = (shortSide * if (isTablet) 0.022f else 0.033f).coerceIn(1.8f, shortSide * 0.05f)
                val cx = screenLeft + screenW / 2f
                val cy = screenTop + r * 2.1f
                paint.color = cutoutColor
                canvas.drawCircle(cx, cy, r, paint)
                paint.color = lensTint
                canvas.drawCircle(cx - r * 0.15f, cy - r * 0.15f, r * 0.36f, paint)
            }

            IllustrationCutoutType.TEARDROP -> {
                val dropW = (shortSide * if (isTablet) 0.10f else 0.17f).coerceAtLeast(6f)
                val dropH = (shortSide * if (isTablet) 0.055f else 0.088f).coerceAtLeast(3.5f)
                val cx = screenLeft + screenW / 2f
                val dropPath = Path().apply {
                    moveTo(cx - dropW * 0.78f, screenTop - 1f)
                    cubicTo(cx - dropW * 0.42f, screenTop, cx - dropW * 0.42f, screenTop + dropH, cx, screenTop + dropH)
                    cubicTo(cx + dropW * 0.42f, screenTop + dropH, cx + dropW * 0.42f, screenTop, cx + dropW * 0.78f, screenTop - 1f)
                    close()
                }
                paint.color = cutoutColor
                canvas.drawPath(dropPath, paint)
                paint.color = lensTint
                canvas.drawCircle(cx, screenTop + dropH * 0.56f, (dropH * 0.28f).coerceAtLeast(1.2f), paint)
            }

            IllustrationCutoutType.DYNAMIC_ISLAND -> {
                val pillW = (shortSide * if (isTablet) 0.18f else 0.29f).coerceAtLeast(10f)
                val pillH = (shortSide * if (isTablet) 0.045f else 0.072f).coerceAtLeast(3.5f)
                val pillLeft = screenLeft + (screenW - pillW) / 2f
                val pillTop = screenTop + pillH * 0.68f
                paint.color = cutoutColor
                canvas.drawRoundRect(
                    RectF(pillLeft, pillTop, pillLeft + pillW, pillTop + pillH),
                    pillH / 2f,
                    pillH / 2f,
                    paint,
                )
                paint.color = lensTint
                canvas.drawCircle(pillLeft + pillW - pillH * 0.55f, pillTop + pillH / 2f, (pillH * 0.24f).coerceAtLeast(1.1f), paint)
            }

            IllustrationCutoutType.NONE -> Unit
        }

        canvas.restore()

        // Classic hardware accents
        if (isClassic) {
            val detailColor = if (isLightFrame) 0xFF495057.toInt() else 0xFF5A6270.toInt()
            if (!isLandscape) {
                val topBezelCenterY = top + (screenTop - top) * 0.56f
                val spkW = bodyW * 0.16f
                val spkH = (shortSide * 0.018f).coerceAtLeast(1.2f)
                paint.color = detailColor
                canvas.drawRoundRect(
                    RectF(left + (bodyW - spkW) / 2f, topBezelCenterY - spkH / 2f, left + (bodyW + spkW) / 2f, topBezelCenterY + spkH / 2f),
                    spkH,
                    spkH,
                    paint,
                )
                canvas.drawCircle(left + bodyW / 2f - spkW * 0.85f, topBezelCenterY, (shortSide * 0.017f).coerceAtLeast(1.1f), paint)
                if (preset.classicHomeButton) {
                    val bottomCenterY = screenTop + screenH + (top + bodyH - (screenTop + screenH)) * 0.48f
                    val homeR = (endBezel * 0.30f).coerceAtLeast(2.6f)
                    paint.color = if (isLightFrame) 0xFFE3E7EE.toInt() else 0xFF1A1E24.toInt()
                    canvas.drawCircle(left + bodyW / 2f, bottomCenterY, homeR, paint)
                    strokePaint.color = withAlpha(detailColor, 0.72f)
                    strokePaint.strokeWidth = (homeR * 0.16f).coerceAtLeast(0.8f)
                    canvas.drawCircle(left + bodyW / 2f, bottomCenterY, homeR, strokePaint)
                }
            } else {
                val leftCenterX = left + (screenLeft - left) * 0.52f
                paint.color = detailColor
                canvas.drawCircle(leftCenterX, top + bodyH / 2f, (shortSide * 0.020f).coerceAtLeast(1.2f), paint)
                if (preset.classicHomeButton) {
                    val rightCenterX = screenLeft + screenW + (left + bodyW - (screenLeft + screenW)) * 0.48f
                    val homeR = (endBezel * 0.28f).coerceAtLeast(2.6f)
                    paint.color = if (isLightFrame) 0xFFE3E7EE.toInt() else 0xFF1A1E24.toInt()
                    canvas.drawCircle(rightCenterX, top + bodyH / 2f, homeR, paint)
                    strokePaint.color = withAlpha(detailColor, 0.72f)
                    strokePaint.strokeWidth = (homeR * 0.16f).coerceAtLeast(0.8f)
                    canvas.drawCircle(rightCenterX, top + bodyH / 2f, homeR, strokePaint)
                }
            }
        }
    }

    private fun colorLuminance(argb: Int): Float {
        val r = Color.red(argb) / 255f
        val g = Color.green(argb) / 255f
        val b = Color.blue(argb) / 255f
        return 0.2126f * r + 0.7152f * g + 0.0722f * b
    }

    private fun withAlpha(color: Int, alphaFraction: Float): Int {
        val a = (alphaFraction.coerceIn(0f, 1f) * 255f).toInt()
        return Color.argb(a, Color.red(color), Color.green(color), Color.blue(color))
    }
}
