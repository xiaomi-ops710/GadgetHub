package com.amiami.gadgethub.util

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import com.amiami.gadgethub.data.DeviceIllustrationPreset
import com.amiami.gadgethub.data.IllustrationWatchBandMaterial
import com.amiami.gadgethub.data.IllustrationWatchBezel
import com.amiami.gadgethub.data.IllustrationWatchFace
import com.amiami.gadgethub.data.IllustrationWatchShape
import com.amiami.gadgethub.data.IllustrationWatchSideParts
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Pure Android [Canvas] renderer for Smartwatch illustration presets used by widgets and
 * high-resolution PNG SNS exports. Mirrors [drawWatchPresetIllustration] visually.
 */
internal object WatchBitmapRenderer {

    fun drawOnCanvas(
        canvas: Canvas,
        preset: DeviceIllustrationPreset,
        bounds: RectF,
    ) {
        val w = bounds.width()
        val h = bounds.height()
        if (w <= 4f || h <= 4f) return

        val u = min(w, h)
        val cx = bounds.centerX()
        val cy = bounds.centerY()

        val caseBase = preset.frameColor.frameArgb.toInt()
        val caseLight = preset.frameColor.frameHighlightArgb.toInt()
        val caseDark = blend(caseBase, Color.BLACK, 0.34f)
        val isLightCase = luminance(caseBase) > 0.56f
        val rimColor = if (isLightCase) withAlpha(Color.BLACK, 0.20f) else withAlpha(Color.WHITE, 0.24f)

        val bandBase = preset.watchBandColor.primaryArgb.toInt()
        val bandDark = preset.watchBandColor.secondaryArgb.toInt()
        val bandLight = blend(bandBase, Color.WHITE, 0.22f)

        val caseW: Float
        val caseH: Float
        val caseCorner: Float
        when (preset.watchShape) {
            IllustrationWatchShape.ROUND -> {
                caseW = u * 0.52f
                caseH = u * 0.52f
                caseCorner = caseW / 2f
            }
            IllustrationWatchShape.SQUARE -> {
                caseW = u * 0.45f
                caseH = u * 0.52f
                caseCorner = caseW * 0.25f
            }
            IllustrationWatchShape.RECTANGLE -> {
                caseW = u * 0.30f
                caseH = u * 0.54f
                caseCorner = caseW * 0.36f
            }
            IllustrationWatchShape.CUSHION -> {
                caseW = u * 0.52f
                caseH = u * 0.53f
                caseCorner = caseW * 0.32f
            }
        }

        val bandTopY = cy - u * 0.465f
        val bandBottomY = cy + u * 0.465f
        val bandTopW = when (preset.watchShape) {
            IllustrationWatchShape.RECTANGLE -> caseW * 0.72f
            IllustrationWatchShape.ROUND -> caseW * 0.48f
            else -> caseW * 0.58f
        }
        val bandEndW = bandTopW * 0.88f

        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        // Subtle grounded shadow (no glow halo)
        fill.color = withAlpha(Color.BLACK, 0.12f)
        canvas.drawOval(
            RectF(cx - caseW * 0.48f, bandBottomY - u * 0.03f, cx + caseW * 0.48f, bandBottomY + u * 0.035f),
            fill,
        )

        // Top & bottom straps
        drawStrap(canvas, cx, cy - caseH * 0.36f, bandTopY, bandTopW, bandEndW, preset.watchBandMaterial, bandBase, bandLight, bandDark, u, true, fill, stroke)
        drawStrap(canvas, cx, cy + caseH * 0.36f, bandBottomY, bandTopW, bandEndW, preset.watchBandMaterial, bandBase, bandLight, bandDark, u, false, fill, stroke)

        // Lugs
        if (preset.watchShape == IllustrationWatchShape.ROUND || preset.watchShape == IllustrationWatchShape.CUSHION) {
            val lugW = max(bandTopW * 0.20f, u * 0.036f)
            val lugH = caseH * 0.16f
            val lugOffsetX = bandTopW * 0.5f + lugW * 0.25f
            val topLugY = cy - caseH * 0.52f
            val botLugY = cy + caseH * 0.52f - lugH
            listOf(-lugOffsetX - lugW * 0.5f, lugOffsetX - lugW * 0.5f).forEach { dx ->
                fill.shader = LinearGradient(cx + dx, topLugY, cx + dx, topLugY + lugH, intArrayOf(caseLight, caseBase, caseDark), null, Shader.TileMode.CLAMP)
                canvas.drawRoundRect(RectF(cx + dx, topLugY, cx + dx + lugW, topLugY + lugH), lugW * 0.4f, lugW * 0.4f, fill)
                fill.shader = LinearGradient(cx + dx, botLugY, cx + dx, botLugY + lugH, intArrayOf(caseDark, caseBase, caseLight), null, Shader.TileMode.CLAMP)
                canvas.drawRoundRect(RectF(cx + dx, botLugY, cx + dx + lugW, botLugY + lugH), lugW * 0.4f, lugW * 0.4f, fill)
            }
            fill.shader = null
        }

        // Side parts
        drawSideParts(canvas, cx, cy, caseW, caseH, preset.watchSideParts, caseBase, caseLight, caseDark, u, fill, stroke)

        // Outer watch case
        val caseLeft = cx - caseW / 2f
        val caseTop = cy - caseH / 2f
        val caseRect = RectF(caseLeft, caseTop, caseLeft + caseW, caseTop + caseH)
        fill.shader = LinearGradient(caseLeft, caseTop, caseLeft + caseW, caseTop + caseH, intArrayOf(caseLight, caseBase, caseDark), null, Shader.TileMode.CLAMP)
        if (preset.watchShape == IllustrationWatchShape.ROUND) {
            canvas.drawCircle(cx, cy, caseW / 2f, fill)
            fill.shader = null
            stroke.color = rimColor
            stroke.strokeWidth = (u * 0.011f).coerceIn(0.9f, 2.4f)
            canvas.drawCircle(cx, cy, caseW / 2f - u * 0.004f, stroke)
        } else {
            canvas.drawRoundRect(caseRect, caseCorner, caseCorner, fill)
            fill.shader = null
            stroke.color = rimColor
            stroke.strokeWidth = (u * 0.011f).coerceIn(0.9f, 2.4f)
            canvas.drawRoundRect(
                RectF(caseLeft + u * 0.004f, caseTop + u * 0.004f, caseLeft + caseW - u * 0.004f, caseTop + caseH - u * 0.004f),
                caseCorner,
                caseCorner,
                stroke,
            )
        }

        // Bezel
        val bezelThickness = when (preset.watchBezel) {
            IllustrationWatchBezel.SLIM -> min(caseW, caseH) * 0.072f
            IllustrationWatchBezel.GRADUATED -> min(caseW, caseH) * 0.118f
            IllustrationWatchBezel.TOUGH -> min(caseW, caseH) * 0.132f
        }
        if (preset.watchBezel == IllustrationWatchBezel.GRADUATED) {
            val bezelInset = min(caseW, caseH) * 0.025f
            fill.color = if (isLightCase) 0xFF2B3038.toInt() else blend(caseDark, Color.BLACK, 0.35f)
            if (preset.watchShape == IllustrationWatchShape.ROUND) {
                canvas.drawCircle(cx, cy, caseW / 2f - bezelInset, fill)
                val outerTickR = caseW / 2f - bezelInset - u * 0.006f
                val innerTickR = caseW / 2f - bezelThickness + u * 0.006f
                for (i in 0 until 12) {
                    val rad = (i * 30.0 - 90.0) * PI / 180.0
                    val major = i % 3 == 0
                    stroke.color = if (i == 0) 0xFFFF7A2F.toInt() else withAlpha(Color.WHITE, if (major) 0.82f else 0.45f)
                    stroke.strokeWidth = max(u * if (major) 0.012f else 0.007f, 0.8f)
                    canvas.drawLine(
                        cx + (cos(rad) * innerTickR).toFloat(),
                        cy + (sin(rad) * innerTickR).toFloat(),
                        cx + (cos(rad) * outerTickR).toFloat(),
                        cy + (sin(rad) * outerTickR).toFloat(),
                        stroke,
                    )
                }
            } else {
                val r = max(caseCorner - bezelInset, 4f)
                canvas.drawRoundRect(
                    RectF(caseLeft + bezelInset, caseTop + bezelInset, caseLeft + caseW - bezelInset, caseTop + caseH - bezelInset),
                    r,
                    r,
                    fill,
                )
            }
        } else if (preset.watchBezel == IllustrationWatchBezel.TOUGH) {
            val screwColor = blend(caseLight, Color.WHITE, 0.35f)
            val screwR = (u * 0.012f).coerceIn(1.0f, 3.0f)
            val dx = caseW * 0.34f
            val dy = caseH * 0.34f
            listOf(cx - dx to cy - dy, cx + dx to cy - dy, cx - dx to cy + dy, cx + dx to cy + dy).forEach { (sx, sy) ->
                fill.color = caseDark
                canvas.drawCircle(sx, sy, screwR * 1.45f, fill)
                fill.color = screwColor
                canvas.drawCircle(sx, sy, screwR * 0.72f, fill)
            }
        }

        // Screen
        val screenW = max(caseW - bezelThickness * 2f, 8f)
        val screenH = max(caseH - bezelThickness * 2f, 8f)
        val screenLeft = cx - screenW / 2f
        val screenTop = cy - screenH / 2f
        val screenRect = RectF(screenLeft, screenTop, screenLeft + screenW, screenTop + screenH)
        val screenCorner = if (preset.watchShape == IllustrationWatchShape.ROUND) screenW / 2f else max(caseCorner - bezelThickness * 0.78f, 4f)
        val screenPath = Path().apply { addRoundRect(screenRect, screenCorner, screenCorner, Path.Direction.CW) }

        canvas.save()
        canvas.clipPath(screenPath)
        fill.shader = LinearGradient(screenLeft, screenTop, screenLeft, screenTop + screenH, 0xFF0E131B.toInt(), 0xFF07090E.toInt(), Shader.TileMode.CLAMP)
        canvas.drawRect(screenRect, fill)
        fill.shader = null

        drawWatchFace(
            canvas = canvas,
            face = preset.watchFace,
            cx = cx,
            cy = cy,
            screenW = screenW,
            screenH = screenH,
            accentColor = preset.frameColor.accentOrbArgb.toInt(),
            isNarrow = preset.watchShape == IllustrationWatchShape.RECTANGLE,
            fill = fill,
            stroke = stroke,
        )

        stroke.color = withAlpha(Color.WHITE, 0.085f)
        stroke.strokeWidth = min(screenW, screenH) * 0.16f
        canvas.drawLine(screenLeft + screenW * 0.08f, screenTop, screenLeft + screenW * 0.72f, screenTop + screenH, stroke)
        canvas.restore()

        stroke.color = withAlpha(Color.WHITE, 0.14f)
        stroke.strokeWidth = (u * 0.008f).coerceIn(0.7f, 1.6f)
        canvas.drawRoundRect(screenRect, screenCorner, screenCorner, stroke)
    }

    private fun drawStrap(
        canvas: Canvas,
        cx: Float,
        startY: Float,
        endY: Float,
        startW: Float,
        endW: Float,
        material: IllustrationWatchBandMaterial,
        bandBase: Int,
        bandLight: Int,
        bandDark: Int,
        u: Float,
        isTop: Boolean,
        fill: Paint,
        stroke: Paint,
    ) {
        val topY = min(startY, endY)
        val botY = max(startY, endY)
        val topW = if (isTop) endW else startW
        val botW = if (isTop) startW else endW
        val tipR = max(u * 0.025f, 2f)

        val path = Path().apply {
            moveTo(cx - topW / 2f + if (isTop) tipR else 0f, topY)
            lineTo(cx + topW / 2f - if (isTop) tipR else 0f, topY)
            if (isTop) quadTo(cx + topW / 2f, topY, cx + topW / 2f, topY + tipR)
            lineTo(cx + botW / 2f, botY - if (!isTop) tipR else 0f)
            if (!isTop) quadTo(cx + botW / 2f, botY, cx + botW / 2f - tipR, botY)
            lineTo(cx - botW / 2f + if (!isTop) tipR else 0f, botY)
            if (!isTop) quadTo(cx - botW / 2f, botY, cx - botW / 2f, botY - tipR)
            lineTo(cx - topW / 2f, topY + if (isTop) tipR else 0f)
            if (isTop) quadTo(cx - topW / 2f, topY, cx - topW / 2f + tipR, topY)
            close()
        }

        fill.shader = LinearGradient(
            cx - startW / 2f,
            topY,
            cx + startW / 2f,
            topY,
            intArrayOf(bandDark, bandBase, bandLight, bandBase, bandDark),
            null,
            Shader.TileMode.CLAMP,
        )
        canvas.drawPath(path, fill)
        fill.shader = null

        canvas.save()
        canvas.clipPath(path)
        val len = max(botY - topY, 1f)
        when (material) {
            IllustrationWatchBandMaterial.SPORT_SILICONE -> {
                stroke.color = withAlpha(bandDark, 0.42f)
                stroke.strokeWidth = max(startW * 0.08f, 1.1f)
                canvas.drawLine(cx, topY + len * 0.14f, cx, botY - len * 0.14f, stroke)
                if (!isTop) {
                    fill.color = withAlpha(bandDark, 0.75f)
                    val holeR = (startW * 0.065f).coerceIn(1.2f, 3.2f)
                    listOf(0.56f, 0.72f, 0.86f).forEach { frac ->
                        canvas.drawCircle(cx, topY + len * frac, holeR, fill)
                    }
                }
            }
            IllustrationWatchBandMaterial.LEATHER -> {
                stroke.color = if (luminance(bandBase) > 0.5f) withAlpha(Color.BLACK, 0.28f) else withAlpha(0xFFE8D8C0.toInt(), 0.62f)
                stroke.strokeWidth = max(u * 0.008f, 0.8f)
                for (i in 1 until 5) {
                    val f = i / 5f
                    val y0 = topY + len * f
                    val y1 = min(y0 + len * 0.085f, botY - 2f)
                    val curW = topW + (botW - topW) * f
                    val inset = curW * 0.14f
                    canvas.drawLine(cx - curW / 2f + inset, y0, cx - curW / 2f + inset, y1, stroke)
                    canvas.drawLine(cx + curW / 2f - inset, y0, cx + curW / 2f - inset, y1, stroke)
                }
            }
            IllustrationWatchBandMaterial.METAL_LINK -> {
                for (i in 1 until 4) {
                    val yLine = topY + len * (i / 4f)
                    stroke.color = withAlpha(bandDark, 0.68f)
                    stroke.strokeWidth = max(u * 0.010f, 0.9f)
                    canvas.drawLine(cx - startW / 2f, yLine, cx + startW / 2f, yLine, stroke)
                    stroke.color = withAlpha(Color.WHITE, 0.25f)
                    stroke.strokeWidth = max(u * 0.006f, 0.6f)
                    canvas.drawLine(cx - startW / 2f, yLine + u * 0.007f, cx + startW / 2f, yLine + u * 0.007f, stroke)
                }
                val centerSpan = endW * 0.24f
                stroke.color = withAlpha(bandDark, 0.45f)
                stroke.strokeWidth = max(u * 0.008f, 0.7f)
                canvas.drawLine(cx - centerSpan, topY, cx - centerSpan, botY, stroke)
                canvas.drawLine(cx + centerSpan, topY, cx + centerSpan, botY, stroke)
            }
            IllustrationWatchBandMaterial.MILANESE -> {
                val step = max(u * 0.032f, 2.4f)
                stroke.strokeWidth = max(u * 0.005f, 0.6f)
                var offset = -startW
                while (offset < startW + len) {
                    stroke.color = withAlpha(Color.WHITE, 0.16f)
                    canvas.drawLine(cx - startW / 2f + offset, topY, cx - startW / 2f + offset - len * 0.55f, botY, stroke)
                    stroke.color = withAlpha(bandDark, 0.28f)
                    canvas.drawLine(cx - startW / 2f + offset, topY, cx - startW / 2f + offset + len * 0.55f, botY, stroke)
                    offset += step
                }
            }
            IllustrationWatchBandMaterial.NYLON_LOOP -> {
                stroke.strokeWidth = max(u * 0.011f, 0.9f)
                for (i in 1 until 7) {
                    val yRib = topY + len * (i / 7f)
                    stroke.color = if (i % 2 == 0) withAlpha(Color.WHITE, 0.15f) else withAlpha(bandDark, 0.34f)
                    canvas.drawLine(cx - startW / 2f, yRib, cx + startW / 2f, yRib, stroke)
                }
            }
        }
        canvas.restore()

        stroke.color = withAlpha(bandDark, 0.40f)
        stroke.strokeWidth = (u * 0.008f).coerceIn(0.7f, 1.5f)
        canvas.drawPath(path, stroke)
    }

    private fun drawSideParts(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        caseW: Float,
        caseH: Float,
        sideParts: IllustrationWatchSideParts,
        caseBase: Int,
        caseLight: Int,
        caseDark: Int,
        u: Float,
        fill: Paint,
        stroke: Paint,
    ) {
        if (sideParts == IllustrationWatchSideParts.NONE) return
        val rightEdge = cx + caseW / 2f
        val leftEdge = cx - caseW / 2f
        when (sideParts) {
            IllustrationWatchSideParts.CROWN -> {
                val crownW = max(u * 0.052f, 3.2f)
                val crownH = caseH * 0.22f
                val crownTop = cy - caseH * 0.22f
                fill.shader = LinearGradient(rightEdge, crownTop, rightEdge, crownTop + crownH, intArrayOf(caseLight, caseBase, caseDark), null, Shader.TileMode.CLAMP)
                canvas.drawRoundRect(RectF(rightEdge - crownW * 0.22f, crownTop, rightEdge + crownW * 0.78f, crownTop + crownH), crownW * 0.42f, crownW * 0.42f, fill)
                fill.shader = null
                stroke.color = withAlpha(caseDark, 0.6f)
                stroke.strokeWidth = max(u * 0.006f, 0.7f)
                for (i in 1..3) {
                    val yLine = crownTop + crownH * (i / 4f)
                    canvas.drawLine(rightEdge + crownW * 0.12f, yLine, rightEdge + crownW * 0.68f, yLine, stroke)
                }
                val btnW = max(u * 0.028f, 2.0f)
                val btnH = caseH * 0.18f
                fill.color = caseBase
                canvas.drawRoundRect(RectF(rightEdge - btnW * 0.2f, cy + caseH * 0.07f, rightEdge + btnW * 0.8f, cy + caseH * 0.07f + btnH), btnW * 0.45f, btnW * 0.45f, fill)
            }
            IllustrationWatchSideParts.ONE_BUTTON -> {
                val btnW = max(u * 0.036f, 2.4f)
                val btnH = caseH * 0.21f
                fill.color = caseBase
                canvas.drawRoundRect(RectF(rightEdge - btnW * 0.2f, cy - btnH / 2f, rightEdge + btnW * 0.8f, cy + btnH / 2f), btnW * 0.45f, btnW * 0.45f, fill)
            }
            IllustrationWatchSideParts.TWO_BUTTONS -> {
                val btnW = max(u * 0.038f, 2.4f)
                val btnH = caseH * 0.16f
                fill.color = caseBase
                listOf(cy - caseH * 0.24f, cy + caseH * 0.08f).forEach { yPos ->
                    canvas.drawRoundRect(RectF(rightEdge - btnW * 0.2f, yPos, rightEdge + btnW * 0.8f, yPos + btnH), btnW * 0.45f, btnW * 0.45f, fill)
                }
            }
            IllustrationWatchSideParts.TOUGH_ORANGE -> {
                val guardW = max(u * 0.058f, 3.5f)
                val guardH = caseH * 0.44f
                fill.color = caseBase
                canvas.drawRoundRect(RectF(rightEdge - guardW * 0.35f, cy - guardH / 2f, rightEdge + guardW * 0.37f, cy + guardH / 2f), guardW * 0.3f, guardW * 0.3f, fill)
                fill.color = 0xFFFF6A1F.toInt()
                canvas.drawRoundRect(RectF(rightEdge + guardW * 0.12f, cy - caseH * 0.18f, rightEdge + guardW * 0.72f, cy + caseH * 0.02f), guardW * 0.28f, guardW * 0.28f, fill)
                val actW = max(u * 0.038f, 2.4f)
                val actH = caseH * 0.22f
                canvas.drawRoundRect(RectF(leftEdge - actW * 0.75f, cy - actH / 2f, leftEdge + actW * 0.25f, cy + actH / 2f), actW * 0.45f, actW * 0.45f, fill)
            }
            IllustrationWatchSideParts.NONE -> Unit
        }
    }

    private fun drawWatchFace(
        canvas: Canvas,
        face: IllustrationWatchFace,
        cx: Float,
        cy: Float,
        screenW: Float,
        screenH: Float,
        accentColor: Int,
        isNarrow: Boolean,
        fill: Paint,
        stroke: Paint,
    ) {
        val minS = min(screenW, screenH)
        when (face) {
            IllustrationWatchFace.DIGITAL -> {
                val pillW = screenW * 0.42f
                val pillH = minS * 0.12f
                fill.color = withAlpha(accentColor, 0.22f)
                canvas.drawRoundRect(RectF(cx - pillW / 2f, cy - screenH * 0.32f, cx + pillW / 2f, cy - screenH * 0.32f + pillH), pillH / 2f, pillH / 2f, fill)
                val digitColor = 0xFFF3F6FA.toInt()
                val sw = (minS * 0.068f).coerceIn(1.3f, 5.5f)
                if (isNarrow) {
                    drawTwoDigits(canvas, cx, cy - screenH * 0.06f, screenW * 0.56f, screenH * 0.19f, 1, 0, digitColor, sw, stroke)
                    drawTwoDigits(canvas, cx, cy + screenH * 0.19f, screenW * 0.56f, screenH * 0.19f, 0, 9, accentColor, sw, stroke)
                } else {
                    drawTwoDigits(canvas, cx - screenW * 0.20f, cy + screenH * 0.02f, screenW * 0.32f, screenH * 0.25f, 1, 0, digitColor, sw, stroke)
                    fill.color = accentColor
                    val dotR = max(sw * 0.48f, 1f)
                    canvas.drawCircle(cx, cy - screenH * 0.03f, dotR, fill)
                    canvas.drawCircle(cx, cy + screenH * 0.07f, dotR, fill)
                    drawTwoDigits(canvas, cx + screenW * 0.20f, cy + screenH * 0.02f, screenW * 0.32f, screenH * 0.25f, 0, 9, digitColor, sw, stroke)
                    val barW = screenW * 0.46f
                    val barH = max(minS * 0.055f, 1.6f)
                    fill.color = withAlpha(Color.WHITE, 0.16f)
                    canvas.drawRoundRect(RectF(cx - barW / 2f, cy + screenH * 0.27f, cx + barW / 2f, cy + screenH * 0.27f + barH), barH / 2f, barH / 2f, fill)
                    fill.color = accentColor
                    canvas.drawRoundRect(RectF(cx - barW / 2f, cy + screenH * 0.27f, cx - barW / 2f + barW * 0.72f, cy + screenH * 0.27f + barH), barH / 2f, barH / 2f, fill)
                }
            }
            IllustrationWatchFace.ANALOG -> {
                val r = minS * 0.40f
                for (i in 0 until 12) {
                    val rad = (i * 30.0 - 90.0) * PI / 180.0
                    val cardinal = i % 3 == 0
                    val innerR = r * if (cardinal) 0.78f else 0.86f
                    stroke.color = withAlpha(Color.WHITE, if (cardinal) 0.90f else 0.46f)
                    stroke.strokeWidth = max(minS * if (cardinal) 0.042f else 0.024f, 0.9f)
                    canvas.drawLine(cx + (cos(rad) * innerR).toFloat(), cy + (sin(rad) * innerR).toFloat(), cx + (cos(rad) * r).toFloat(), cy + (sin(rad) * r).toFloat(), stroke)
                }
                val hRad = (-150.0) * PI / 180.0
                stroke.color = Color.WHITE
                stroke.strokeWidth = max(minS * 0.056f, 1.5f)
                canvas.drawLine(cx, cy, cx + (cos(hRad) * r * 0.50f).toFloat(), cy + (sin(hRad) * r * 0.50f).toFloat(), stroke)
                val mRad = (-32.0) * PI / 180.0
                stroke.color = 0xFFE6ECF5.toInt()
                stroke.strokeWidth = max(minS * 0.040f, 1.2f)
                canvas.drawLine(cx, cy, cx + (cos(mRad) * r * 0.74f).toFloat(), cy + (sin(mRad) * r * 0.74f).toFloat(), stroke)
                val sRad = (138.0) * PI / 180.0
                stroke.color = accentColor
                stroke.strokeWidth = max(minS * 0.022f, 0.8f)
                canvas.drawLine(cx, cy, cx + (cos(sRad) * r * 0.78f).toFloat(), cy + (sin(sRad) * r * 0.78f).toFloat(), stroke)
                fill.color = accentColor
                canvas.drawCircle(cx, cy, max(minS * 0.055f, 1.6f), fill)
            }
            IllustrationWatchFace.ACTIVITY_RING -> {
                val rings = listOf(
                    Triple(minS * 0.37f, 0xFFFF3B6B.toInt(), 285f),
                    Triple(minS * 0.27f, 0xFF4CD964.toInt(), 235f),
                    Triple(minS * 0.17f, 0xFF38C6FF.toInt(), 195f),
                )
                stroke.strokeWidth = max(minS * 0.072f, 1.6f)
                rings.forEach { (rad, color, sweep) ->
                    val rect = RectF(cx - rad, cy - rad, cx + rad, cy + rad)
                    stroke.color = withAlpha(color, 0.20f)
                    canvas.drawArc(rect, 0f, 360f, false, stroke)
                    stroke.color = color
                    canvas.drawArc(rect, -90f, sweep, false, stroke)
                }
            }
            IllustrationWatchFace.OUTDOOR -> {
                val r = minS * 0.40f
                stroke.color = withAlpha(0xFF34D399.toInt(), 0.36f)
                stroke.strokeWidth = max(minS * 0.025f, 1f)
                canvas.drawCircle(cx, cy, r, stroke)
                fill.color = 0xFFFF6A1F.toInt()
                val north = Path().apply {
                    moveTo(cx, cy - r * 0.94f)
                    lineTo(cx - r * 0.16f, cy - r * 0.62f)
                    lineTo(cx + r * 0.16f, cy - r * 0.62f)
                    close()
                }
                canvas.drawPath(north, fill)
                val barH = max(minS * 0.075f, 1.6f)
                fill.color = 0xFFF3F6FA.toInt()
                canvas.drawRoundRect(RectF(cx - r * 0.46f, cy - barH * 1.1f, cx + r * 0.46f, cy - barH * 0.1f), barH / 2f, barH / 2f, fill)
                stroke.color = 0xFF34D399.toInt()
                stroke.strokeWidth = max(minS * 0.036f, 1.1f)
                val spark = Path().apply {
                    moveTo(cx - r * 0.52f, cy + r * 0.36f)
                    lineTo(cx - r * 0.24f, cy + r * 0.18f)
                    lineTo(cx + r * 0.04f, cy + r * 0.26f)
                    lineTo(cx + r * 0.30f, cy + r * 0.08f)
                    lineTo(cx + r * 0.52f, cy + r * 0.22f)
                }
                canvas.drawPath(spark, stroke)
            }
            IllustrationWatchFace.MINIMAL -> {
                val r = minS * 0.38f
                fill.color = withAlpha(Color.WHITE, 0.68f)
                val dotR = max(minS * 0.030f, 1f)
                canvas.drawCircle(cx, cy - r, dotR, fill)
                canvas.drawCircle(cx + r, cy, dotR, fill)
                canvas.drawCircle(cx, cy + r, dotR, fill)
                canvas.drawCircle(cx - r, cy, dotR, fill)
                val hRad = (-145.0) * PI / 180.0
                val mRad = (-25.0) * PI / 180.0
                stroke.color = Color.WHITE
                stroke.strokeWidth = max(minS * 0.042f, 1.2f)
                canvas.drawLine(cx, cy, cx + (cos(hRad) * r * 0.52f).toFloat(), cy + (sin(hRad) * r * 0.52f).toFloat(), stroke)
                stroke.color = accentColor
                stroke.strokeWidth = max(minS * 0.030f, 1.0f)
                canvas.drawLine(cx, cy, cx + (cos(mRad) * r * 0.76f).toFloat(), cy + (sin(mRad) * r * 0.76f).toFloat(), stroke)
                fill.color = Color.WHITE
                canvas.drawCircle(cx, cy, max(minS * 0.042f, 1.3f), fill)
            }
        }
    }

    private fun drawTwoDigits(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        totalW: Float,
        digitH: Float,
        leftDigit: Int,
        rightDigit: Int,
        color: Int,
        sw: Float,
        stroke: Paint,
    ) {
        val gap = totalW * 0.14f
        val singleW = (totalW - gap) / 2f
        drawSingleDigit(canvas, cx - gap / 2f - singleW, cy - digitH / 2f, singleW, digitH, leftDigit, color, sw, stroke)
        drawSingleDigit(canvas, cx + gap / 2f, cy - digitH / 2f, singleW, digitH, rightDigit, color, sw, stroke)
    }

    private fun drawSingleDigit(
        canvas: Canvas,
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        digit: Int,
        color: Int,
        sw: Float,
        stroke: Paint,
    ) {
        stroke.color = color
        stroke.strokeWidth = sw
        when (digit) {
            1 -> canvas.drawLine(x + w * 0.65f, y, x + w * 0.65f, y + h, stroke)
            0 -> canvas.drawRoundRect(RectF(x, y, x + w, y + h), w * 0.36f, w * 0.36f, stroke)
            9 -> {
                canvas.drawRoundRect(RectF(x, y, x + w, y + h * 0.54f), w * 0.32f, w * 0.32f, stroke)
                canvas.drawLine(x + w, y + h * 0.25f, x + w, y + h * 0.82f, stroke)
                canvas.drawLine(x + w, y + h * 0.85f, x + w * 0.15f, y + h, stroke)
            }
            else -> canvas.drawLine(x, y + h / 2f, x + w, y + h / 2f, stroke)
        }
    }

    private fun luminance(argb: Int): Float =
        0.2126f * (Color.red(argb) / 255f) + 0.7152f * (Color.green(argb) / 255f) + 0.0722f * (Color.blue(argb) / 255f)

    private fun withAlpha(color: Int, alpha: Float): Int =
        Color.argb((alpha.coerceIn(0f, 1f) * 255f).toInt(), Color.red(color), Color.green(color), Color.blue(color))

    private fun blend(a: Int, b: Int, ratio: Float): Int {
        val t = ratio.coerceIn(0f, 1f)
        return Color.argb(
            255,
            (Color.red(a) * (1f - t) + Color.red(b) * t).toInt().coerceIn(0, 255),
            (Color.green(a) * (1f - t) + Color.green(b) * t).toInt().coerceIn(0, 255),
            (Color.blue(a) * (1f - t) + Color.blue(b) * t).toInt().coerceIn(0, 255),
        )
    }
}
