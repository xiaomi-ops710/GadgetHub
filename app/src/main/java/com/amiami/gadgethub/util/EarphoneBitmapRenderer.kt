package com.amiami.gadgethub.util

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import com.amiami.gadgethub.data.DeviceIllustrationPreset
import com.amiami.gadgethub.data.IllustrationAudioFinish
import com.amiami.gadgethub.data.IllustrationAudioForm
import com.amiami.gadgethub.data.IllustrationAudioLayout
import com.amiami.gadgethub.data.IllustrationAudioTip
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Pure Android Canvas renderer for Earphone [DeviceIllustrationPreset]s, mirroring
 * [com.amiami.gadgethub.ui.components.drawEarphonePresetIllustration] for widgets and
 * 1080px SNS PNG exports.
 *
 * Clean transparent backdrop (no radial halo), zero element overlap, exact L/R symmetry,
 * and sculptural wired IEM shells + Y-splitter + gold plug.
 */
object EarphoneBitmapRenderer {

    private data class Palette(
        val base: Int,
        val hi: Int,
        val shadow: Int,
        val outline: Int,
        val rimHi: Int,
        val accent: Int,
        val darkDetail: Int,
        val tipBase: Int,
        val tipShadow: Int,
        val finish: IllustrationAudioFinish,
    )

    fun drawOnCanvas(
        canvas: Canvas,
        preset: DeviceIllustrationPreset,
        bounds: RectF,
    ) {
        val w = bounds.width()
        val h = bounds.height()
        val minSide = min(w, h)
        if (minSide <= 2f) return

        val base = preset.frameColor.frameArgb.toInt()
        val hi = preset.frameColor.frameHighlightArgb.toInt()
        val shadow = blendColor(base, Color.BLACK, 0.28f)
        val isLight = luminance(base) > 0.56f
        val p = Palette(
            base = base,
            hi = hi,
            shadow = shadow,
            outline = if (isLight) withAlpha(Color.BLACK, 0.22f) else withAlpha(Color.WHITE, 0.24f),
            rimHi = if (isLight) withAlpha(Color.WHITE, 0.72f) else withAlpha(Color.WHITE, 0.30f),
            accent = preset.frameColor.accentOrbArgb.toInt(),
            darkDetail = if (isLight) 0xFF282D36.toInt() else 0xFF0E1015.toInt(),
            tipBase = if (isLight) 0xFFD9DEE8.toInt() else 0xFF2E3440.toInt(),
            tipShadow = if (isLight) 0xFFB5BECC.toInt() else 0xFF1A1E26.toInt(),
            finish = preset.audioFinish,
        )

        val hasCanalTip = preset.audioTip == IllustrationAudioTip.CANAL
        val effectiveLayout = if (preset.audioForm.supportsCaseLayout) {
            preset.audioLayout
        } else {
            IllustrationAudioLayout.BUDS_ONLY
        }

        val cx = bounds.centerX()
        val cy = bounds.centerY()
        val unit = minSide * 0.92f

        when (preset.audioForm) {
            IllustrationAudioForm.TWS_STICK -> drawTwsStick(canvas, cx, cy, unit, effectiveLayout, hasCanalTip, p)
            IllustrationAudioForm.TWS_BEAN -> drawTwsBean(canvas, cx, cy, unit, effectiveLayout, hasCanalTip, p)
            IllustrationAudioForm.OVER_EAR_HEADPHONE -> drawOverEar(canvas, cx, cy, unit, p)
            IllustrationAudioForm.OPEN_EAR_CUFF -> drawOpenEar(canvas, cx, cy, unit, effectiveLayout, p)
            IllustrationAudioForm.WIRED_IEM -> drawWiredIem(canvas, cx, cy, unit, hasCanalTip, p)
        }
    }

    private fun bodyPaint(
        x0: Float,
        y0: Float,
        x1: Float,
        y1: Float,
        p: Palette,
    ): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        shader = when (p.finish) {
            IllustrationAudioFinish.MATTE -> LinearGradient(
                x0, y0, x1, y1,
                intArrayOf(blendColor(p.hi, p.base, 0.25f), p.base, p.shadow),
                null,
                Shader.TileMode.CLAMP,
            )
            IllustrationAudioFinish.GLOSSY -> LinearGradient(
                x0, y0, x1, y1,
                intArrayOf(withAlpha(Color.WHITE, 0.85f), p.hi, p.base, p.shadow),
                null,
                Shader.TileMode.CLAMP,
            )
            IllustrationAudioFinish.SKELETON -> LinearGradient(
                x0, y0, x1, y1,
                intArrayOf(withAlpha(p.hi, 0.42f), withAlpha(p.base, 0.28f), withAlpha(p.shadow, 0.48f)),
                null,
                Shader.TileMode.CLAMP,
            )
        }
    }

    private fun strokePaint(color: Int, width: Float): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        this.color = color
        strokeWidth = width
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    private fun fillPaint(color: Int): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        this.color = color
    }

    private fun drawContactShadow(canvas: Canvas, cx: Float, cy: Float, w: Float, h: Float) {
        canvas.drawOval(
            RectF(cx - w / 2f, cy - h / 2f, cx + w / 2f, cy + h / 2f),
            fillPaint(withAlpha(Color.BLACK, 0.14f)),
        )
    }

    private fun drawCase(
        canvas: Canvas,
        left: Float,
        top: Float,
        w: Float,
        h: Float,
        p: Palette,
        pebbleRatio: Float = 0.30f,
    ) {
        val rect = RectF(left, top, left + w, top + h)
        val radius = min(w, h) * pebbleRatio
        val sw = (min(w, h) * 0.028f).coerceIn(1.1f, 3.6f)

        drawContactShadow(canvas, left + w / 2f, top + h + h * 0.04f, w * 0.76f, (h * 0.10f).coerceAtLeast(2.5f))
        canvas.drawRoundRect(rect, radius, radius, bodyPaint(left, top, left + w, top + h, p))

        if (p.finish == IllustrationAudioFinish.SKELETON) {
            canvas.drawRoundRect(
                RectF(left + w * 0.17f, top + h * 0.42f, left + w * 0.83f, top + h * 0.86f),
                radius * 0.36f,
                radius * 0.36f,
                fillPaint(withAlpha(p.darkDetail, 0.34f)),
            )
            canvas.drawCircle(
                left + w * 0.50f,
                top + h * 0.64f,
                min(w, h) * 0.13f,
                strokePaint(withAlpha(p.accent, 0.52f), sw * 1.15f),
            )
        }

        // Top lid specular highlight
        canvas.drawRoundRect(
            RectF(left + w * 0.14f, top + h * 0.08f, left + w * 0.60f, top + h * 0.18f),
            h * 0.05f,
            h * 0.05f,
            fillPaint(withAlpha(p.rimHi, if (p.finish == IllustrationAudioFinish.GLOSSY) 0.50f else 0.24f)),
        )

        val seamY = top + h * 0.34f
        canvas.drawLine(left + sw * 1.1f, seamY, left + w - sw * 1.1f, seamY, strokePaint(withAlpha(p.darkDetail, 0.28f), sw * 0.95f))
        canvas.drawLine(left + sw * 1.4f, seamY + sw * 0.95f, left + w - sw * 1.4f, seamY + sw * 0.95f, strokePaint(withAlpha(p.rimHi, 0.28f), sw * 0.65f))

        val notchW = w * 0.24f
        val notchH = (h * 0.055f).coerceAtLeast(1.8f)
        canvas.drawRoundRect(
            RectF(left + (w - notchW) / 2f, seamY - notchH * 0.45f, left + (w + notchW) / 2f, seamY + notchH * 0.55f),
            notchH / 2f,
            notchH / 2f,
            fillPaint(withAlpha(p.darkDetail, 0.22f)),
        )

        canvas.drawCircle(
            left + w * 0.50f,
            top + h * 0.54f,
            (min(w, h) * 0.030f).coerceIn(1.4f, 4.4f),
            fillPaint(0xFF34D399.toInt()),
        )
        canvas.drawRoundRect(rect, radius, radius, strokePaint(p.outline, sw))
    }

    private fun drawTwsStick(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        unit: Float,
        layout: IllustrationAudioLayout,
        hasCanalTip: Boolean,
        p: Palette,
    ) {
        val showCase = layout != IllustrationAudioLayout.BUDS_ONLY
        val showBuds = layout != IllustrationAudioLayout.CASE_ONLY

        if (showBuds) {
            val budScale = if (showCase) 0.72f else 1.06f
            val budCenterY = if (showCase) cy - unit * 0.21f else cy - unit * 0.02f
            val budHalfGap = unit * if (showCase) 0.20f else 0.22f

            listOf(-1f, 1f).forEach { dir ->
                val bx = cx + dir * budHalfGap
                canvas.save()
                canvas.rotate(dir * 8f, bx, budCenterY)
                drawSingleStickBud(canvas, bx, budCenterY, unit * budScale, dir, hasCanalTip, p)
                canvas.restore()
            }
        }

        if (showCase) {
            val cw = if (showBuds) unit * 0.56f else unit * 0.72f
            val ch = if (showBuds) unit * 0.37f else unit * 0.62f
            val ct = if (showBuds) cy + unit * 0.09f else cy - ch / 2f
            drawCase(canvas, cx - cw / 2f, ct, cw, ch, p, pebbleRatio = if (showBuds) 0.34f else 0.30f)
        }
    }

    private fun drawSingleStickBud(
        canvas: Canvas,
        bx: Float,
        by: Float,
        scale: Float,
        dir: Float,
        hasCanalTip: Boolean,
        p: Palette,
    ) {
        val sw = (scale * 0.020f).coerceIn(1.0f, 3.2f)
        val headR = scale * 0.125f
        val headY = by - scale * 0.135f
        val stemW = scale * 0.078f
        val stemH = scale * 0.34f
        val stemTop = headY + headR * 0.35f
        val stemLeft = bx - stemW / 2f

        if (hasCanalTip) {
            val nozzleX = bx - dir * headR * 0.92f
            val tipW = headR * 0.88f
            val tipH = headR * 1.24f
            val tipLeft = if (dir > 0f) nozzleX - tipW * 0.78f else nozzleX - tipW * 0.22f
            val tipTop = headY - tipH / 2f
            val tipRect = RectF(tipLeft, tipTop, tipLeft + tipW, tipTop + tipH)
            val tipPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(tipLeft, tipTop, tipLeft + tipW, tipTop + tipH, p.tipBase, p.tipShadow, Shader.TileMode.CLAMP)
            }
            canvas.drawOval(tipRect, tipPaint)
            canvas.drawOval(tipRect, strokePaint(withAlpha(p.outline, 0.65f), sw * 0.8f))
        }

        val stemRect = RectF(stemLeft, stemTop, stemLeft + stemW, stemTop + stemH)
        canvas.drawRoundRect(stemRect, stemW * 0.48f, stemW * 0.48f, bodyPaint(stemRect.left, stemRect.top, stemRect.right, stemRect.bottom, p))

        val capH = stemW * 0.44f
        canvas.drawRoundRect(
            RectF(stemLeft + sw * 0.5f, stemTop + stemH - capH, stemLeft + stemW - sw * 0.5f, stemTop + stemH),
            capH / 2f,
            capH / 2f,
            fillPaint(withAlpha(0xFFB8C0CC.toInt(), 0.85f)),
        )

        if (p.finish == IllustrationAudioFinish.SKELETON) {
            canvas.drawLine(bx, stemTop + stemH * 0.16f, bx, stemTop + stemH * 0.76f, strokePaint(withAlpha(p.darkDetail, 0.52f), stemW * 0.24f))
            canvas.drawCircle(bx, stemTop + stemH * 0.24f, stemW * 0.20f, fillPaint(if (dir > 0f) 0xFFE53935.toInt() else 0xFFF3F4F6.toInt()))
        } else {
            canvas.drawLine(bx - stemW * 0.16f, stemTop + stemH * 0.22f, bx - stemW * 0.16f, stemTop + stemH * 0.66f, strokePaint(withAlpha(p.rimHi, 0.48f), sw * 0.7f))
        }
        canvas.drawRoundRect(stemRect, stemW * 0.48f, stemW * 0.48f, strokePaint(p.outline, sw))

        val headW = headR * 2.28f
        val headH = headR * 1.92f
        val headLeft = bx - headW / 2f - dir * headR * 0.18f
        val headTop = headY - headH / 2f
        val headRect = RectF(headLeft, headTop, headLeft + headW, headTop + headH)
        canvas.drawOval(headRect, bodyPaint(headRect.left, headRect.top, headRect.right, headRect.bottom, p))

        val ventW = headR * 0.54f
        val ventH = headR * 0.30f
        val ventLeft = headLeft + headW * 0.5f - ventW / 2f + dir * headR * 0.14f
        canvas.drawRoundRect(
            RectF(ventLeft, headY - ventH / 2f, ventLeft + ventW, headY + ventH / 2f),
            ventH / 2f,
            ventH / 2f,
            fillPaint(withAlpha(p.darkDetail, 0.78f)),
        )

        if (p.finish == IllustrationAudioFinish.GLOSSY) {
            canvas.drawOval(
                RectF(headLeft + headW * 0.22f, headTop + headH * 0.16f, headLeft + headW * 0.50f, headTop + headH * 0.34f),
                fillPaint(withAlpha(Color.WHITE, 0.52f)),
            )
        }
        canvas.drawOval(headRect, strokePaint(p.outline, sw))
    }

    private fun drawTwsBean(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        unit: Float,
        layout: IllustrationAudioLayout,
        hasCanalTip: Boolean,
        p: Palette,
    ) {
        val showCase = layout != IllustrationAudioLayout.BUDS_ONLY
        val showBuds = layout != IllustrationAudioLayout.CASE_ONLY

        if (showBuds) {
            val scale = if (showCase) 0.78f else 1.12f
            val budY = if (showCase) cy - unit * 0.21f else cy - unit * 0.02f
            val halfGap = unit * if (showCase) 0.21f else 0.23f
            val bw = unit * 0.30f * scale
            val bh = unit * 0.24f * scale
            val sw = (unit * 0.018f).coerceIn(1.0f, 3.2f)

            listOf(-1f, 1f).forEach { dir ->
                val bx = cx + dir * halfGap
                canvas.save()
                canvas.rotate(dir * -14f, bx, budY)

                if (hasCanalTip) {
                    val tipR = bh * 0.36f
                    val tipX = bx - dir * bw * 0.42f
                    val tipY = budY + bh * 0.24f
                    val tipPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        shader = LinearGradient(tipX - tipR, tipY - tipR, tipX + tipR, tipY + tipR, p.tipBase, p.tipShadow, Shader.TileMode.CLAMP)
                    }
                    canvas.drawCircle(tipX, tipY, tipR, tipPaint)
                    canvas.drawCircle(tipX, tipY, tipR, strokePaint(withAlpha(p.outline, 0.65f), sw * 0.75f))
                }

                val r = RectF(bx - bw / 2f, budY - bh / 2f, bx + bw / 2f, budY + bh / 2f)
                canvas.drawRoundRect(r, bh * 0.5f, bh * 0.5f, bodyPaint(r.left, r.top, r.right, r.bottom, p))
                canvas.drawCircle(
                    bx + dir * bw * 0.10f,
                    budY,
                    bh * 0.30f,
                    strokePaint(
                        if (p.finish == IllustrationAudioFinish.SKELETON) withAlpha(p.accent, 0.68f) else withAlpha(p.rimHi, 0.44f),
                        sw * 1.1f,
                    ),
                )
                canvas.drawCircle(
                    bx - dir * bw * 0.22f,
                    budY - bh * 0.14f,
                    (bh * 0.065f).coerceAtLeast(1.2f),
                    fillPaint(withAlpha(p.darkDetail, 0.72f)),
                )
                canvas.drawRoundRect(r, bh * 0.5f, bh * 0.5f, strokePaint(p.outline, sw))
                canvas.restore()
            }
        }

        if (showCase) {
            val cw = if (showBuds) unit * 0.58f else unit * 0.76f
            val ch = if (showBuds) unit * 0.36f else unit * 0.52f
            val ct = if (showBuds) cy + unit * 0.08f else cy - ch / 2f
            drawCase(canvas, cx - cw / 2f, ct, cw, ch, p, pebbleRatio = 0.36f)
        }
    }

    private fun drawOverEar(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        unit: Float,
        p: Palette,
    ) {
        val sw = (unit * 0.018f).coerceIn(1.1f, 3.4f)
        val bandR = unit * 0.35f
        val bandThickness = unit * 0.072f
        val archCenterY = cy - unit * 0.02f

        drawContactShadow(canvas, cx - bandR * 0.84f, cy + unit * 0.40f, unit * 0.24f, unit * 0.055f)
        drawContactShadow(canvas, cx + bandR * 0.84f, cy + unit * 0.40f, unit * 0.24f, unit * 0.055f)

        canvas.drawArc(
            RectF(cx - bandR * 0.90f, archCenterY - bandR * 0.96f, cx + bandR * 0.90f, archCenterY + bandR * 0.84f),
            200f,
            140f,
            false,
            strokePaint(withAlpha(p.darkDetail, 0.82f), bandThickness * 0.58f),
        )

        val bandPaint = strokePaint(p.base, bandThickness).apply {
            shader = LinearGradient(cx - bandR, archCenterY - bandR, cx + bandR, archCenterY, intArrayOf(p.hi, p.base, p.shadow), null, Shader.TileMode.CLAMP)
        }
        canvas.drawArc(
            RectF(cx - bandR, archCenterY - bandR * 1.04f, cx + bandR, archCenterY + bandR * 0.98f),
            186f,
            168f,
            false,
            bandPaint,
        )
        canvas.drawArc(
            RectF(cx - bandR, archCenterY - bandR * 1.07f, cx + bandR, archCenterY + bandR * 0.95f),
            212f,
            116f,
            false,
            strokePaint(withAlpha(p.rimHi, 0.42f), sw * 0.9f),
        )

        val cupW = unit * 0.20f
        val cupH = unit * 0.36f
        val padW = unit * 0.095f
        val cupTop = cy - unit * 0.01f

        listOf(-1f, 1f).forEach { dir ->
            val cupCx = cx + dir * bandR * 0.84f
            val cupCy = cupTop + cupH / 2f

            canvas.drawLine(
                cx + dir * bandR * 0.96f,
                archCenterY - unit * 0.06f,
                cupCx + dir * cupW * 0.08f,
                cupTop + cupH * 0.14f,
                strokePaint(blendColor(p.hi, 0xFFB8C0CC.toInt(), 0.45f), (unit * 0.032f).coerceIn(1.8f, 6.2f)),
            )

            canvas.save()
            canvas.rotate(dir * -7f, cupCx, cupCy)
            val cupLeft = cupCx - cupW / 2f

            val padLeft = if (dir < 0f) cupLeft + cupW * 0.56f else cupLeft - padW + cupW * 0.44f
            val padRect = RectF(padLeft, cupTop + cupH * 0.04f, padLeft + padW, cupTop + cupH * 0.96f)
            val padPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(padRect.left, padRect.top, padRect.right, padRect.bottom, blendColor(p.darkDetail, Color.GRAY, 0.22f), p.darkDetail, Shader.TileMode.CLAMP)
            }
            canvas.drawRoundRect(padRect, padW * 0.5f, padW * 0.5f, padPaint)

            val cupRect = RectF(cupLeft, cupTop, cupLeft + cupW, cupTop + cupH)
            canvas.drawRoundRect(cupRect, cupW * 0.48f, cupW * 0.48f, bodyPaint(cupRect.left, cupRect.top, cupRect.right, cupRect.bottom, p))
            if (p.finish == IllustrationAudioFinish.SKELETON) {
                canvas.drawCircle(cupCx, cupCy, cupW * 0.28f, strokePaint(withAlpha(p.accent, 0.65f), sw * 1.15f))
            } else {
                canvas.drawLine(cupCx + dir * cupW * 0.14f, cupTop + cupH * 0.22f, cupCx + dir * cupW * 0.14f, cupTop + cupH * 0.76f, strokePaint(withAlpha(p.rimHi, 0.45f), sw * 0.9f))
            }
            canvas.drawRoundRect(cupRect, cupW * 0.48f, cupW * 0.48f, strokePaint(p.outline, sw))
            canvas.restore()
        }
    }

    private fun drawOpenEar(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        unit: Float,
        layout: IllustrationAudioLayout,
        p: Palette,
    ) {
        val showCase = layout != IllustrationAudioLayout.BUDS_ONLY
        val showBuds = layout != IllustrationAudioLayout.CASE_ONLY

        if (showBuds) {
            val scale = if (showCase) 0.78f else 1.08f
            val cuffY = if (showCase) cy - unit * 0.21f else cy - unit * 0.02f
            val halfGap = unit * if (showCase) 0.22f else 0.24f
            val r = unit * 0.14f * scale
            val bridgeStroke = (unit * 0.042f * scale).coerceIn(2.0f, 8.5f)
            val sw = (unit * 0.017f).coerceIn(1.0f, 3.0f)

            listOf(-1f, 1f).forEach { dir ->
                val bx = cx + dir * halfGap
                val startAngle = if (dir < 0f) 110f else -70f
                val sweepAngle = 140f
                val arcRect = RectF(bx - r, cuffY - r, bx + r, cuffY + r)

                canvas.drawArc(arcRect, startAngle, sweepAngle, false, strokePaint(p.outline, bridgeStroke + sw * 1.4f))
                val coreBridge = strokePaint(p.base, bridgeStroke).apply {
                    shader = LinearGradient(arcRect.left, arcRect.top, arcRect.right, arcRect.bottom, intArrayOf(p.hi, p.base, p.shadow), null, Shader.TileMode.CLAMP)
                }
                canvas.drawArc(arcRect, startAngle, sweepAngle, false, coreBridge)

                val radTop = Math.toRadians(if (dir < 0f) 250.0 else -70.0)
                val sx = bx + (r * cos(radTop)).toFloat()
                val sy = cuffY + (r * sin(radTop)).toFloat()
                val sphereR = r * 0.56f
                canvas.drawCircle(sx, sy, sphereR, bodyPaint(sx - sphereR, sy - sphereR, sx + sphereR, sy + sphereR, p))
                canvas.drawCircle(sx - dir * sphereR * 0.25f, sy, sphereR * 0.26f, fillPaint(withAlpha(p.darkDetail, 0.68f)))
                canvas.drawCircle(sx, sy, sphereR, strokePaint(p.outline, sw))

                val radBot = Math.toRadians(if (dir < 0f) 110.0 else 70.0)
                val beanCx = bx + (r * cos(radBot)).toFloat()
                val beanCy = cuffY + (r * sin(radBot)).toFloat()
                val beanW = r * 0.92f
                val beanH = r * 0.72f
                val br = RectF(beanCx - beanW / 2f, beanCy - beanH / 2f, beanCx + beanW / 2f, beanCy + beanH / 2f)
                canvas.drawRoundRect(br, beanH * 0.5f, beanH * 0.5f, bodyPaint(br.left, br.top, br.right, br.bottom, p))
                canvas.drawRoundRect(br, beanH * 0.5f, beanH * 0.5f, strokePaint(p.outline, sw))
            }
        }

        if (showCase) {
            val cw = if (showBuds) unit * 0.58f else unit * 0.74f
            val ch = if (showBuds) unit * 0.36f else unit * 0.52f
            val ct = if (showBuds) cy + unit * 0.08f else cy - ch / 2f
            drawCase(canvas, cx - cw / 2f, ct, cw, ch, p, pebbleRatio = 0.35f)
        }
    }

    private fun drawWiredIem(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        unit: Float,
        hasCanalTip: Boolean,
        p: Palette,
    ) {
        val sw = (unit * 0.017f).coerceIn(1.0f, 3.0f)
        val cableColor = if (p.finish == IllustrationAudioFinish.SKELETON) {
            0xFFC8A97E.toInt()
        } else {
            blendColor(p.darkDetail, 0xFF6B7280.toInt(), 0.35f)
        }
        val cableWidth = (unit * 0.025f).coerceIn(1.4f, 4.4f)

        val shellY = cy - unit * 0.20f
        val shellOffsetX = unit * 0.21f
        val splitterY = cy + unit * 0.14f

        val cablePath = Path().apply {
            listOf(-1f, 1f).forEach { dir ->
                val pinX = cx + dir * (shellOffsetX + unit * 0.01f)
                val pinY = shellY - unit * 0.11f
                moveTo(pinX, pinY)
                cubicTo(
                    pinX + dir * unit * 0.05f,
                    pinY - unit * 0.16f,
                    cx + dir * unit * 0.43f,
                    shellY - unit * 0.12f,
                    cx + dir * unit * 0.37f,
                    shellY + unit * 0.10f,
                )
                cubicTo(
                    cx + dir * unit * 0.32f,
                    splitterY - unit * 0.08f,
                    cx + dir * unit * 0.08f,
                    splitterY - unit * 0.04f,
                    cx,
                    splitterY,
                )
            }
            moveTo(cx, splitterY + unit * 0.06f)
            lineTo(cx, cy + unit * 0.28f)
        }
        canvas.drawPath(cablePath, strokePaint(cableColor, cableWidth))

        val splitW = unit * 0.072f
        val splitH = unit * 0.092f
        val splitRect = RectF(cx - splitW / 2f, splitterY - splitH * 0.35f, cx + splitW / 2f, splitterY + splitH * 0.65f)
        canvas.drawRoundRect(
            splitRect,
            splitW * 0.36f,
            splitW * 0.36f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(splitRect.left, splitRect.top, splitRect.right, splitRect.bottom, 0xFFD1D5DB.toInt(), 0xFF6B7280.toInt(), Shader.TileMode.CLAMP)
            },
        )
        canvas.drawCircle(cx, splitterY - splitH * 0.72f, splitW * 0.28f, fillPaint(0xFF9CA3AF.toInt()))

        val barrelW = unit * 0.076f
        val barrelH = unit * 0.12f
        val barrelTop = cy + unit * 0.27f
        val barrelRect = RectF(cx - barrelW / 2f, barrelTop, cx + barrelW / 2f, barrelTop + barrelH)
        canvas.drawRoundRect(
            barrelRect,
            barrelW * 0.28f,
            barrelW * 0.28f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(barrelRect.left, barrelRect.top, barrelRect.right, barrelRect.bottom, 0xFFE5E7EB.toInt(), 0xFF4B5563.toInt(), Shader.TileMode.CLAMP)
            },
        )
        val pinW = unit * 0.026f
        val pinH = unit * 0.095f
        val pinTop = barrelTop + barrelH
        canvas.drawRoundRect(RectF(cx - pinW / 2f, pinTop, cx + pinW / 2f, pinTop + pinH), pinW / 2f, pinW / 2f, fillPaint(0xFFEAB308.toInt()))
        val bandPaint = strokePaint(0xFF1F2937.toInt(), (pinH * 0.11f).coerceAtLeast(1.1f))
        canvas.drawLine(cx - pinW / 2f, pinTop + pinH * 0.34f, cx + pinW / 2f, pinTop + pinH * 0.34f, bandPaint)
        canvas.drawLine(cx - pinW / 2f, pinTop + pinH * 0.64f, cx + pinW / 2f, pinTop + pinH * 0.64f, bandPaint)

        val shellW = unit * 0.23f
        val shellH = unit * 0.21f
        listOf(-1f, 1f).forEach { dir ->
            val sx = cx + dir * shellOffsetX
            canvas.save()
            canvas.rotate(dir * 16f, sx, shellY)

            if (hasCanalTip) {
                val tipW = shellW * 0.44f
                val tipH = shellH * 0.56f
                val tipX = sx - dir * shellW * 0.52f
                val tipY = shellY + shellH * 0.18f
                val tr = RectF(tipX - tipW / 2f, tipY - tipH / 2f, tipX + tipW / 2f, tipY + tipH / 2f)
                canvas.drawOval(
                    tr,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        shader = LinearGradient(tr.left, tr.top, tr.right, tr.bottom, p.tipBase, p.tipShadow, Shader.TileMode.CLAMP)
                    },
                )
                canvas.drawOval(tr, strokePaint(withAlpha(p.outline, 0.65f), sw * 0.75f))
            }

            val shellPath = Path().apply {
                val topX = sx
                val topY = shellY - shellH * 0.50f
                val outerX = sx + dir * shellW * 0.52f
                val outerY = shellY + shellH * 0.04f
                val botX = sx + dir * shellW * 0.06f
                val botY = shellY + shellH * 0.52f
                val innerX = sx - dir * shellW * 0.48f
                val innerY = shellY - shellH * 0.06f

                moveTo(topX, topY)
                cubicTo(sx + dir * shellW * 0.40f, topY, outerX + dir * shellW * 0.08f, shellY - shellH * 0.24f, outerX, outerY)
                cubicTo(outerX - dir * shellW * 0.06f, shellY + shellH * 0.36f, sx + dir * shellW * 0.30f, botY, botX, botY)
                cubicTo(sx - dir * shellW * 0.28f, botY, innerX, shellY + shellH * 0.26f, innerX, innerY)
                cubicTo(innerX, shellY - shellH * 0.36f, sx - dir * shellW * 0.26f, topY, topX, topY)
                close()
            }
            canvas.drawPath(shellPath, bodyPaint(sx - shellW / 2f, shellY - shellH / 2f, sx + shellW / 2f, shellY + shellH / 2f, p))

            if (p.finish == IllustrationAudioFinish.SKELETON) {
                canvas.drawCircle(sx + dir * shellW * 0.05f, shellY + shellH * 0.08f, shellH * 0.19f, fillPaint(withAlpha(0xFFD9B25F.toInt(), 0.88f)))
                canvas.drawRoundRect(
                    RectF(sx - shellW * 0.14f, shellY - shellH * 0.22f, sx + shellW * 0.12f, shellY - shellH * 0.10f),
                    2f,
                    2f,
                    fillPaint(withAlpha(0xFF94A3B8.toInt(), 0.86f)),
                )
            } else {
                canvas.drawLine(
                    sx - dir * shellW * 0.16f,
                    shellY - shellH * 0.16f,
                    sx + dir * shellW * 0.20f,
                    shellY + shellH * 0.16f,
                    strokePaint(withAlpha(p.accent, 0.78f), sw * 1.15f),
                )
            }
            canvas.drawPath(shellPath, strokePaint(p.outline, sw))

            val colW = shellW * 0.24f
            val colH = shellH * 0.14f
            canvas.drawRoundRect(
                RectF(sx - colW / 2f, shellY - shellH * 0.55f, sx + colW / 2f, shellY - shellH * 0.55f + colH),
                colH * 0.4f,
                colH * 0.4f,
                fillPaint(blendColor(p.base, 0xFF9CA3AF.toInt(), 0.5f)),
            )
            canvas.restore()
        }
    }

    private fun luminance(argb: Int): Float {
        val r = Color.red(argb) / 255f
        val g = Color.green(argb) / 255f
        val b = Color.blue(argb) / 255f
        return 0.2126f * r + 0.7152f * g + 0.0722f * b
    }

    private fun withAlpha(argb: Int, alpha: Float): Int {
        val a = (alpha.coerceIn(0f, 1f) * 255f).roundToInt()
        return Color.argb(a, Color.red(argb), Color.green(argb), Color.blue(argb))
    }

    private fun blendColor(from: Int, to: Int, ratio: Float): Int {
        val t = ratio.coerceIn(0f, 1f)
        val r = (Color.red(from) + (Color.red(to) - Color.red(from)) * t).roundToInt()
        val g = (Color.green(from) + (Color.green(to) - Color.green(from)) * t).roundToInt()
        val b = (Color.blue(from) + (Color.blue(to) - Color.blue(from)) * t).roundToInt()
        return Color.rgb(r, g, b)
    }
}
