package com.amiami.gadgethub.util

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import com.amiami.gadgethub.data.DeviceIllustrationPreset
import com.amiami.gadgethub.data.IllustrationDesktopCase
import com.amiami.gadgethub.data.IllustrationDesktopFront
import com.amiami.gadgethub.data.IllustrationDesktopInterior
import com.amiami.gadgethub.data.IllustrationDesktopSetup
import com.amiami.gadgethub.data.IllustrationDesktopSidePanel
import com.amiami.gadgethub.data.IllustrationDeviceType
import com.amiami.gadgethub.data.IllustrationLaptopBezel
import com.amiami.gadgethub.data.IllustrationLaptopFinish
import com.amiami.gadgethub.data.IllustrationLaptopForm
import com.amiami.gadgethub.data.IllustrationLaptopKeyboard
import com.amiami.gadgethub.data.IllustrationLaptopScreen
import com.amiami.gadgethub.data.IllustrationMiniPcFinish
import com.amiami.gadgethub.data.IllustrationMiniPcPlacement
import com.amiami.gadgethub.data.IllustrationMiniPcShape
import com.amiami.gadgethub.data.IllustrationPcLedColor
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Pure Android [Canvas] renderer for PC illustration presets (`LAPTOP` / `DESKTOP` / `MINI_PC`),
 * shared by SNS PNG card exports and home-screen Glance widgets.
 * Mirrors [com.amiami.gadgethub.ui.components.drawPcPresetIllustration] with clean contact shadows,
 * zero blurry glow halos, zero brand logos, and non-overlapping multi-item layouts.
 */
object PcBitmapRenderer {

    private data class BodyPalette(
        val base: Int,
        val highlight: Int,
        val shadow: Int,
        val rim: Int,
        val isLight: Boolean,
    )

    fun drawOnCanvas(
        canvas: Canvas,
        preset: DeviceIllustrationPreset,
        bounds: RectF,
    ) {
        if (bounds.width() <= 2f || bounds.height() <= 2f) return
        when (preset.deviceType) {
            IllustrationDeviceType.LAPTOP -> drawLaptop(canvas, preset, bounds)
            IllustrationDeviceType.DESKTOP -> drawDesktop(canvas, preset, bounds)
            IllustrationDeviceType.MINI_PC -> drawMiniPc(canvas, preset, bounds)
            else -> Unit
        }
    }

    private fun bodyPalette(frameArgb: Long, highlightArgb: Long, darkenForResin: Boolean = false): BodyPalette {
        val rawBase = frameArgb.toInt()
        val base = if (darkenForResin) {
            Color.rgb(
                (Color.red(rawBase) * 0.72f).toInt().coerceIn(0, 255),
                (Color.green(rawBase) * 0.72f).toInt().coerceIn(0, 255),
                (Color.blue(rawBase) * 0.72f).toInt().coerceIn(0, 255),
            )
        } else {
            rawBase
        }
        val highlight = if (darkenForResin) {
            Color.rgb(
                (Color.red(base) + 34).coerceAtMost(255),
                (Color.green(base) + 34).coerceAtMost(255),
                (Color.blue(base) + 34).coerceAtMost(255),
            )
        } else {
            highlightArgb.toInt()
        }
        val shadow = Color.rgb(
            (Color.red(base) * 0.62f).toInt().coerceIn(0, 255),
            (Color.green(base) * 0.62f).toInt().coerceIn(0, 255),
            (Color.blue(base) * 0.62f).toInt().coerceIn(0, 255),
        )
        val lum = (0.2126f * Color.red(base) + 0.7152f * Color.green(base) + 0.0722f * Color.blue(base)) / 255f
        val isLight = lum > 0.52f
        val rim = if (isLight) withAlpha(Color.BLACK, 0.16f) else withAlpha(Color.WHITE, 0.20f)
        return BodyPalette(base, highlight, shadow, rim, isLight)
    }

    private fun withAlpha(color: Int, alpha: Float): Int =
        Color.argb((alpha.coerceIn(0f, 1f) * 255f).toInt(), Color.red(color), Color.green(color), Color.blue(color))

    private fun drawContactShadow(canvas: Canvas, cx: Float, bottomY: Float, w: Float, h: Float) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = withAlpha(Color.BLACK, 0.15f) }
        canvas.drawOval(RectF(cx - w / 2f, bottomY - h / 2f, cx + w / 2f, bottomY + h / 2f), p)
    }

    private fun drawScreen(
        canvas: Canvas,
        rect: RectF,
        corner: Float,
        style: IllustrationLaptopScreen,
        accentOrbArgb: Long,
    ) {
        val clip = Path().apply { addRoundRect(rect, corner, corner, Path.Direction.CW) }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        canvas.save()
        canvas.clipPath(clip)
        val l = rect.left
        val t = rect.top
        val w = rect.width()
        val h = rect.height()
        when (style) {
            IllustrationLaptopScreen.OFF -> {
                paint.shader = LinearGradient(
                    l, t, l + w, t + h,
                    intArrayOf(0xFF15181E.toInt(), 0xFF0A0C10.toInt(), 0xFF12161E.toInt()),
                    null,
                    Shader.TileMode.CLAMP,
                )
                canvas.drawRect(rect, paint)
                paint.shader = null
            }
            IllustrationLaptopScreen.LIGHT_AURORA -> {
                paint.shader = LinearGradient(
                    l, t, l + w, t + h,
                    intArrayOf(0xFFD9ECFF.toInt(), 0xFFB5D8FA.toInt(), 0xFFEBD9F8.toInt()),
                    null,
                    Shader.TileMode.CLAMP,
                )
                canvas.drawRect(rect, paint)
                paint.shader = null
                val wave = Path().apply {
                    moveTo(l, t + h * 0.65f)
                    cubicTo(l + w * 0.30f, t + h * 0.32f, l + w * 0.68f, t + h * 0.85f, l + w, t + h * 0.42f)
                    lineTo(l + w, t + h)
                    lineTo(l, t + h)
                    close()
                }
                paint.color = withAlpha(0xFF5FA8F5.toInt(), 0.45f)
                canvas.drawPath(wave, paint)
            }
            IllustrationLaptopScreen.CODE_TERMINAL -> {
                paint.color = 0xFF12161F.toInt()
                canvas.drawRect(rect, paint)
                val barH = (h * 0.11f).coerceAtLeast(2.5f)
                paint.color = 0xFF1D2330.toInt()
                canvas.drawRect(RectF(l, t, l + w, t + barH), paint)
                val dotR = (barH * 0.24f).coerceAtLeast(0.8f)
                paint.color = 0xFFFF5F57.toInt()
                canvas.drawCircle(l + barH * 0.7f, t + barH * 0.5f, dotR, paint)
                paint.color = 0xFFFEBC2E.toInt()
                canvas.drawCircle(l + barH * 1.45f, t + barH * 0.5f, dotR, paint)
                paint.color = 0xFF28C840.toInt()
                canvas.drawCircle(l + barH * 2.2f, t + barH * 0.5f, dotR, paint)

                val sideW = w * 0.18f
                paint.color = 0xFF171C26.toInt()
                canvas.drawRect(RectF(l, t + barH, l + sideW, t + h), paint)
                val lineColors = intArrayOf(
                    0xFF60A5FA.toInt(),
                    0xFF34D399.toInt(),
                    0xFFFBBF24.toInt(),
                    0xFFC084FC.toInt(),
                    0xFF94A3B8.toInt(),
                    0xFF38BDF8.toInt(),
                )
                val widths = floatArrayOf(0.46f, 0.34f, 0.58f, 0.28f, 0.50f, 0.38f)
                val indents = floatArrayOf(0.05f, 0.11f, 0.11f, 0.16f, 0.11f, 0.05f)
                val codeLeft = l + sideW + w * 0.04f
                val codeW = w - sideW - w * 0.10f
                val stepY = (h - barH * 1.8f) / 7f
                val strokeH = (stepY * 0.42f).coerceIn(1.2f, 4f)
                for (i in lineColors.indices) {
                    val ly = t + barH * 1.5f + i * stepY
                    if (ly + strokeH < t + h - 2f) {
                        paint.color = withAlpha(lineColors[i], 0.85f)
                        val x = codeLeft + codeW * indents[i]
                        canvas.drawRoundRect(
                            RectF(x, ly, x + codeW * widths[i], ly + strokeH),
                            strokeH / 2f,
                            strokeH / 2f,
                            paint,
                        )
                    }
                }
            }
            IllustrationLaptopScreen.DARK_GRADIENT -> {
                paint.shader = LinearGradient(
                    l, t, l + w, t + h,
                    intArrayOf(0xFF0E172A.toInt(), 0xFF1E293B.toInt(), 0xFF0F172A.toInt()),
                    null,
                    Shader.TileMode.CLAMP,
                )
                canvas.drawRect(rect, paint)
                paint.shader = null
                val ribbon = Path().apply {
                    moveTo(l, t + h * 0.72f)
                    cubicTo(l + w * 0.34f, t + h * 0.22f, l + w * 0.66f, t + h * 0.84f, l + w, t + h * 0.28f)
                    lineTo(l + w, t + h)
                    lineTo(l, t + h)
                    close()
                }
                paint.color = withAlpha(accentOrbArgb.toInt(), 0.45f)
                canvas.drawPath(ribbon, paint)
            }
        }
        val streak = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = withAlpha(Color.WHITE, 0.08f)
            strokeWidth = min(w, h) * 0.14f
            this.style = Paint.Style.STROKE
        }
        canvas.drawLine(l + w * 0.14f, t, l + w * 0.62f, t + h, streak)
        if (style != IllustrationLaptopScreen.OFF) {
            val dockW = w * 0.30f
            val dockH = (h * 0.045f).coerceIn(1.5f, 4.5f)
            paint.color = withAlpha(Color.WHITE, 0.42f)
            canvas.drawRoundRect(
                RectF(l + (w - dockW) / 2f, t + h - dockH * 2.1f, l + (w + dockW) / 2f, t + h - dockH * 1.1f),
                dockH / 2f,
                dockH / 2f,
                paint,
            )
        }
        canvas.restore()
    }

    private fun drawLaptop(canvas: Canvas, preset: DeviceIllustrationPreset, bounds: RectF) {
        val pal = bodyPalette(
            preset.frameColor.frameArgb,
            preset.frameColor.frameHighlightArgb,
            darkenForResin = preset.laptopFinish == IllustrationLaptopFinish.BLACK_RESIN,
        )
        val unit = min(bounds.width() / 1.48f, bounds.height())
        val cx = bounds.centerX()
        val cy = bounds.centerY()
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }

        if (preset.laptopForm == IllustrationLaptopForm.CLOSED) {
            val lidW = unit * 1.24f
            val lidH = unit * 0.80f
            val left = cx - lidW / 2f
            val top = cy - lidH / 2f
            val r = lidH * 0.075f
            drawContactShadow(canvas, cx, top + lidH + lidH * 0.06f, lidW * 0.96f, lidH * 0.12f)
            paint.shader = LinearGradient(
                left, top, left + lidW, top + lidH,
                intArrayOf(pal.highlight, pal.base, pal.shadow),
                null,
                Shader.TileMode.CLAMP,
            )
            canvas.drawRoundRect(RectF(left, top, left + lidW, top + lidH), r, r, paint)
            paint.shader = null
            val hingeW = lidW * 0.64f
            val hingeH = (lidH * 0.045f).coerceAtLeast(2f)
            paint.color = pal.shadow
            canvas.drawRoundRect(
                RectF(cx - hingeW / 2f, top + hingeH * 0.35f, cx + hingeW / 2f, top + hingeH * 1.35f),
                hingeH / 2f, hingeH / 2f, paint,
            )
            stroke.color = pal.rim
            stroke.strokeWidth = (unit * 0.014f).coerceIn(1f, 2f)
            canvas.drawRoundRect(RectF(left + 0.8f, top + 0.8f, left + lidW - 0.8f, top + lidH - 0.8f), r, r, stroke)
            return
        }

        if (preset.laptopForm == IllustrationLaptopForm.TWO_IN_ONE) {
            val dispW = unit * 1.12f
            val dispH = unit * 0.72f
            val left = cx - dispW / 2f
            val top = cy - dispH * 0.48f
            val r = dispH * 0.06f
            drawContactShadow(canvas, cx, top + dispH + dispH * 0.09f, dispW * 0.96f, dispH * 0.10f)
            val backPath = Path().apply {
                moveTo(left + dispW * 0.08f, top + dispH * 0.04f)
                lineTo(left + dispW * 0.98f, top + dispH * 0.04f)
                lineTo(left + dispW * 1.07f, top + dispH * 0.98f)
                lineTo(left + dispW * 0.88f, top + dispH * 0.98f)
                close()
            }
            paint.color = pal.shadow
            canvas.drawPath(backPath, paint)
            paint.shader = LinearGradient(left, top, left + dispW, top + dispH, intArrayOf(pal.highlight, pal.base), null, Shader.TileMode.CLAMP)
            canvas.drawRoundRect(RectF(left, top, left + dispW, top + dispH), r, r, paint)
            paint.shader = null
            val bInset = dispH * 0.032f
            paint.color = 0xFF0E1014.toInt()
            canvas.drawRoundRect(RectF(left + bInset, top + bInset, left + dispW - bInset, top + dispH - bInset), r * 0.72f, r * 0.72f, paint)
            val sPad = dispH * if (preset.laptopBezel == IllustrationLaptopBezel.CLASSIC) 0.11f else 0.065f
            val screenRect = RectF(left + sPad, top + sPad, left + dispW - sPad, top + dispH - sPad)
            drawScreen(canvas, screenRect, (r * 0.45f).coerceAtLeast(2f), preset.laptopScreen, preset.frameColor.accentOrbArgb)
            return
        }

        val isGaming = preset.laptopForm == IllustrationLaptopForm.GAMING
        val lidW = unit * 1.12f
        val lidH = unit * 0.68f
        val lidLeft = cx - lidW / 2f
        val lidTop = cy - unit * 0.44f
        val lidR = lidH * if (isGaming) 0.04f else 0.065f

        val baseTop = lidTop + lidH + unit * 0.015f
        val baseH = unit * if (isGaming) 0.175f else 0.135f
        val baseTopW = lidW * 1.01f
        val baseBotW = lidW * 1.16f

        drawContactShadow(canvas, cx, baseTop + baseH + unit * 0.03f, baseBotW * 0.96f, unit * 0.07f)

        // Lid
        paint.shader = LinearGradient(lidLeft, lidTop, lidLeft + lidW, lidTop + lidH, intArrayOf(pal.highlight, pal.base, pal.shadow), null, Shader.TileMode.CLAMP)
        canvas.drawRoundRect(RectF(lidLeft, lidTop, lidLeft + lidW, lidTop + lidH), lidR, lidR, paint)
        paint.shader = null

        val frameInset = (lidH * 0.028f).coerceAtLeast(1.2f)
        paint.color = 0xFF0D0F13.toInt()
        canvas.drawRoundRect(
            RectF(lidLeft + frameInset, lidTop + frameInset, lidLeft + lidW - frameInset, lidTop + lidH - frameInset),
            (lidR * 0.72f).coerceAtLeast(1.5f),
            (lidR * 0.72f).coerceAtLeast(1.5f),
            paint,
        )
        val sideBezel = lidW * if (preset.laptopBezel == IllustrationLaptopBezel.CLASSIC) 0.065f else 0.036f
        val topBezel = lidH * if (preset.laptopBezel == IllustrationLaptopBezel.CLASSIC) 0.105f else 0.055f
        val chinBezel = lidH * if (preset.laptopBezel == IllustrationLaptopBezel.CLASSIC) 0.125f else 0.075f
        val screenRect = RectF(lidLeft + sideBezel, lidTop + topBezel, lidLeft + lidW - sideBezel, lidTop + lidH - chinBezel)
        drawScreen(canvas, screenRect, (lidR * 0.35f).coerceAtLeast(1.5f), preset.laptopScreen, preset.frameColor.accentOrbArgb)

        if (preset.laptopBezel == IllustrationLaptopBezel.NOTCH) {
            val nw = (screenRect.width() * 0.13f).coerceAtLeast(8f)
            val nh = (screenRect.height() * 0.055f).coerceAtLeast(2.8f)
            paint.color = 0xFF0A0C0F.toInt()
            canvas.drawRoundRect(RectF(cx - nw / 2f, screenRect.top - 1f, cx + nw / 2f, screenRect.top + nh), nh * 0.45f, nh * 0.45f, paint)
        }

        // Deck trapezoid
        val deckH = baseH * 0.72f
        val deckPath = Path().apply {
            moveTo(cx - baseTopW / 2f, baseTop)
            lineTo(cx + baseTopW / 2f, baseTop)
            lineTo(cx + baseBotW / 2f, baseTop + deckH)
            lineTo(cx - baseBotW / 2f, baseTop + deckH)
            close()
        }
        paint.shader = LinearGradient(0f, baseTop, 0f, baseTop + deckH, intArrayOf(pal.highlight, pal.base), null, Shader.TileMode.CLAMP)
        canvas.drawPath(deckPath, paint)
        paint.shader = null

        val kbW = baseTopW * 0.78f
        val kbTop = baseTop + deckH * 0.16f
        val kbH = deckH * 0.48f
        val rowGap = kbH * 0.14f
        val rowH = ((kbH - rowGap * 2f) / 3f).coerceAtLeast(1.2f)
        for (r in 0..2) {
            val ry = kbTop + r * (rowH + rowGap)
            val rw = kbW + r * (baseBotW - baseTopW) * 0.11f
            val rx = cx - rw / 2f
            if (preset.laptopKeyboard == IllustrationLaptopKeyboard.RGB_GAMING) {
                paint.shader = LinearGradient(
                    rx, ry, rx + rw, ry,
                    intArrayOf(0xFF22D3EE.toInt(), 0xFF818CF8.toInt(), 0xFFEC4899.toInt()),
                    null,
                    Shader.TileMode.CLAMP,
                )
            } else {
                paint.color = when (preset.laptopKeyboard) {
                    IllustrationLaptopKeyboard.WHITE_BACKLIT -> withAlpha(0xFFF1F5F9.toInt(), 0.88f)
                    else -> if (pal.isLight) 0xFF30353D.toInt() else 0xFF22262E.toInt()
                }
            }
            canvas.drawRoundRect(RectF(rx, ry, rx + rw, ry + rowH), rowH / 2f, rowH / 2f, paint)
            paint.shader = null
        }

        val lipTop = baseTop + deckH
        val lipH = baseH - deckH
        paint.shader = LinearGradient(0f, lipTop, 0f, lipTop + lipH, intArrayOf(pal.base, pal.shadow), null, Shader.TileMode.CLAMP)
        canvas.drawRoundRect(RectF(cx - baseBotW / 2f, lipTop, cx + baseBotW / 2f, lipTop + lipH), lipH * 0.55f, lipH * 0.55f, paint)
        paint.shader = null
    }

    private fun drawDesktop(canvas: Canvas, preset: DeviceIllustrationPreset, bounds: RectF) {
        val pal = bodyPalette(preset.frameColor.frameArgb, preset.frameColor.frameHighlightArgb)
        val ledPrimary = preset.pcLedColor.primaryArgb.toInt()
        val ledSecondary = preset.pcLedColor.secondaryArgb.toInt()
        val ledActive = preset.pcLedColor != IllustrationPcLedColor.NONE

        if (preset.desktopCase == IllustrationDesktopCase.ALL_IN_ONE) {
            val unit = min(bounds.width() / 1.36f, bounds.height())
            val monW = unit * 1.18f
            val monH = unit * 0.86f
            val left = bounds.centerX() - monW / 2f
            val top = bounds.centerY() - monH / 2f
            drawMonitor(canvas, RectF(left, top, left + monW, top + monH), pal, preset.frameColor.accentOrbArgb, isAllInOne = true)
            return
        }

        val aspect = when (preset.desktopCase) {
            IllustrationDesktopCase.MID_TOWER -> 0.78f
            IllustrationDesktopCase.SFF_SLIM -> 0.56f
            IllustrationDesktopCase.PILLARLESS_GLASS -> 0.88f
            IllustrationDesktopCase.CUBE -> 1.04f
            IllustrationDesktopCase.ALL_IN_ONE -> 1.38f
        }

        if (preset.desktopSetup == IllustrationDesktopSetup.MONITOR_AND_TOWER) {
            val padX = bounds.width() * 0.04f
            val padY = bounds.height() * 0.08f
            val availW = bounds.width() - padX * 2f
            val availH = bounds.height() - padY * 2f
            val monW = availW * 0.56f
            val monLeft = bounds.left + padX
            val gap = availW * 0.06f
            val towerLeft = monLeft + monW + gap
            val towerAvailW = availW - monW - gap

            val monH = min(availH * 0.84f, monW * 0.72f)
            val monTop = bounds.top + padY + (availH - monH) * 0.55f
            drawMonitor(canvas, RectF(monLeft, monTop, monLeft + monW, monTop + monH), pal, preset.frameColor.accentOrbArgb)

            var tW = towerAvailW
            var tH = tW / aspect
            if (tH > availH * 0.92f) {
                tH = availH * 0.92f
                tW = tH * aspect
            }
            val tLeft = towerLeft + (towerAvailW - tW) / 2f
            val tTop = bounds.top + padY + (availH - tH) * 0.75f
            drawTower(canvas, RectF(tLeft, tTop, tLeft + tW, tTop + tH), preset, pal, ledPrimary, ledSecondary, ledActive)
        } else {
            val availW = bounds.width() * 0.84f
            val availH = bounds.height() * 0.86f
            val tW: Float
            val tH: Float
            if (availW / availH > aspect) {
                tH = availH
                tW = tH * aspect
            } else {
                tW = availW
                tH = tW / aspect
            }
            val left = bounds.centerX() - tW / 2f
            val top = bounds.centerY() - tH / 2f
            drawTower(canvas, RectF(left, top, left + tW, top + tH), preset, pal, ledPrimary, ledSecondary, ledActive)
        }
    }

    private fun drawMonitor(
        canvas: Canvas,
        rect: RectF,
        pal: BodyPalette,
        accentOrbArgb: Long,
        isAllInOne: Boolean = false,
    ) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val cx = rect.centerX()
        val w = rect.width()
        val h = rect.height()
        val panelH = h * 0.76f
        val standH = h * 0.22f
        val r = (panelH * 0.06f).coerceIn(3f, 10f)
        drawContactShadow(canvas, cx, rect.bottom + h * 0.02f, w * 0.54f, h * 0.06f)

        val neckW = w * 0.14f
        paint.color = pal.base
        canvas.drawRect(RectF(cx - neckW / 2f, rect.top + panelH - 2f, cx + neckW / 2f, rect.top + panelH + standH * 0.8f), paint)
        val footW = w * 0.42f
        val footH = (standH * 0.24f).coerceAtLeast(3f)
        paint.color = pal.highlight
        canvas.drawRoundRect(RectF(cx - footW / 2f, rect.bottom - footH, cx + footW / 2f, rect.bottom), footH / 2f, footH / 2f, paint)

        paint.shader = LinearGradient(rect.left, rect.top, rect.right, rect.top + panelH, intArrayOf(pal.highlight, pal.base, pal.shadow), null, Shader.TileMode.CLAMP)
        canvas.drawRoundRect(RectF(rect.left, rect.top, rect.right, rect.top + panelH), r, r, paint)
        paint.shader = null
        val bezel = (panelH * 0.042f).coerceAtLeast(1.8f)
        val chinH = if (isAllInOne) panelH * 0.13f else bezel
        val screenRect = RectF(rect.left + bezel, rect.top + bezel, rect.right - bezel, rect.top + panelH - chinH)
        drawScreen(canvas, screenRect, (r * 0.45f).coerceAtLeast(1.5f), IllustrationLaptopScreen.DARK_GRADIENT, accentOrbArgb)
    }

    private fun drawTower(
        canvas: Canvas,
        rect: RectF,
        preset: DeviceIllustrationPreset,
        pal: BodyPalette,
        ledPrimary: Int,
        ledSecondary: Int,
        ledActive: Boolean,
    ) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
        val w = rect.width()
        val h = rect.height()
        val l = rect.left
        val t = rect.top
        val footH = (h * 0.045f).coerceAtLeast(2.2f)
        val bodyH = h - footH
        val r = (min(w, bodyH) * 0.055f).coerceIn(2.5f, 9f)

        drawContactShadow(canvas, l + w / 2f, t + h + footH * 0.3f, w * 0.96f, (footH * 1.4f).coerceAtLeast(4f))

        paint.color = 0xFF1A1D24.toInt()
        val footW = w * 0.16f
        canvas.drawRoundRect(RectF(l + w * 0.10f, t + bodyH - 1f, l + w * 0.10f + footW, t + h), footH * 0.4f, footH * 0.4f, paint)
        canvas.drawRoundRect(RectF(l + w * 0.90f - footW, t + bodyH - 1f, l + w * 0.90f, t + h), footH * 0.4f, footH * 0.4f, paint)

        paint.shader = LinearGradient(l, t, l + w, t + bodyH, intArrayOf(pal.highlight, pal.base, pal.shadow), null, Shader.TileMode.CLAMP)
        canvas.drawRoundRect(RectF(l, t, l + w, t + bodyH), r, r, paint)
        paint.shader = null

        val isPillarless = preset.desktopCase == IllustrationDesktopCase.PILLARLESS_GLASS
        val frontW = w * if (isPillarless) 0.22f else 0.24f
        val sideW = w - frontW
        val inset = (w * 0.042f).coerceAtLeast(2f)
        val sideRect = RectF(l + inset, t + inset, l + sideW - inset * 0.6f, t + bodyH - inset)
        val frontRect = RectF(l + sideW + inset * 0.15f, t + inset, l + w - inset, t + bodyH - inset)
        val sideCorner = (r * 0.55f).coerceAtLeast(2f)

        if (preset.desktopSidePanel.showsInterior) {
            paint.color = if (preset.desktopSidePanel == IllustrationDesktopSidePanel.SMOKED_GLASS) 0xFF0A0D12.toInt() else 0xFF131822.toInt()
            canvas.drawRoundRect(sideRect, sideCorner, sideCorner, paint)
            val sw = sideRect.width()
            val sh = sideRect.height()
            // Shroud + Mobo + GPU + Fans
            paint.color = 0xFF1F242E.toInt()
            canvas.drawRoundRect(RectF(sideRect.left + sw * 0.04f, sideRect.bottom - sh * 0.24f, sideRect.right - sw * 0.04f, sideRect.bottom - sh * 0.03f), 2.5f, 2.5f, paint)
            paint.color = 0xFF2B313D.toInt()
            canvas.drawRoundRect(RectF(sideRect.left + sw * 0.08f, sideRect.top + sh * 0.52f, sideRect.left + sw * 0.76f, sideRect.top + sh * 0.66f), 2.5f, 2.5f, paint)
            if (ledActive && (preset.desktopInterior == IllustrationDesktopInterior.RGB_FANS_GPU || preset.desktopInterior == IllustrationDesktopInterior.AIO_LIQUID)) {
                paint.color = ledSecondary
                canvas.drawRoundRect(RectF(sideRect.left + sw * 0.14f, sideRect.top + sh * 0.57f, sideRect.left + sw * 0.70f, sideRect.top + sh * 0.61f), 2f, 2f, paint)
            }
            val fanRing = when (preset.desktopInterior) {
                IllustrationDesktopInterior.MINIMAL_SILENT -> 0xFF475569.toInt()
                IllustrationDesktopInterior.WHITE_FANS -> 0xFFF1F5F9.toInt()
                else -> if (ledActive) ledPrimary else 0xFF94A3B8.toInt()
            }
            val fanR = (sw * 0.088f).coerceAtLeast(2.4f)
            val fx = sideRect.left + sw * 0.83f
            stroke.color = fanRing
            stroke.strokeWidth = (fanR * 0.22f).coerceAtLeast(1f)
            for (i in 0..2) {
                val fy = sideRect.top + sh * (0.20f + i * 0.23f)
                paint.color = 0xFF1E2430.toInt()
                canvas.drawCircle(fx, fy, fanR, paint)
                canvas.drawCircle(fx, fy, fanR * 0.82f, stroke)
            }
        } else {
            paint.color = if (preset.desktopSidePanel == IllustrationDesktopSidePanel.MESH) pal.shadow else pal.base
            canvas.drawRoundRect(sideRect, sideCorner, sideCorner, paint)
        }

        // Front panel
        val fCorner = (r * 0.45f).coerceAtLeast(1.5f)
        paint.color = when {
            isPillarless -> 0xFF10141D.toInt()
            preset.desktopFront == IllustrationDesktopFront.WOOD_ACCENT -> 0xFF8C5D3B.toInt()
            preset.desktopFront == IllustrationDesktopFront.MESH_AIRFLOW -> 0xFF171B22.toInt()
            preset.desktopFront == IllustrationDesktopFront.SLIT_LOUVER -> pal.shadow
            else -> pal.highlight
        }
        canvas.drawRoundRect(frontRect, fCorner, fCorner, paint)
        if (ledActive) {
            paint.color = ledPrimary
            canvas.drawCircle(frontRect.centerX(), frontRect.top + frontRect.height() * 0.08f, (frontRect.width() * 0.11f).coerceIn(1.2f, 3.2f), paint)
        }

        stroke.color = pal.rim
        stroke.strokeWidth = 1.2f
        canvas.drawRoundRect(RectF(l + 0.7f, t + 0.7f, l + w - 0.7f, t + bodyH - 0.7f), r, r, stroke)
    }

    private fun drawMiniPc(canvas: Canvas, preset: DeviceIllustrationPreset, bounds: RectF) {
        val pal = bodyPalette(preset.frameColor.frameArgb, preset.frameColor.frameHighlightArgb)
        val ledColor = preset.pcLedColor.primaryArgb.toInt()
        val ledActive = preset.pcLedColor != IllustrationPcLedColor.NONE
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        when (preset.miniPcPlacement) {
            IllustrationMiniPcPlacement.EGPU_DOCK_COMBO -> {
                val padX = bounds.width() * 0.05f
                val availW = bounds.width() - padX * 2f
                val miniW = availW * 0.44f
                val gap = availW * 0.10f
                val dockW = availW * 0.46f
                val miniH = min(bounds.height() * 0.46f, miniW * 0.64f)
                val baseBottomY = bounds.top + bounds.height() * 0.74f
                val cableY = baseBottomY - miniH * 0.34f
                val cablePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0xFF334155.toInt()
                    strokeWidth = (bounds.height() * 0.022f).coerceIn(1.5f, 3.2f)
                }
                canvas.drawLine(bounds.left + padX + miniW - 1f, cableY, bounds.left + padX + miniW + gap + 1f, cableY, cablePaint)
                drawMiniPcBox(
                    canvas,
                    RectF(bounds.left + padX, baseBottomY - miniH, bounds.left + padX + miniW, baseBottomY),
                    preset.miniPcShape,
                    preset.miniPcFinish,
                    pal,
                    ledColor,
                    ledActive,
                    isVertical = false,
                )
                val dockLeft = bounds.left + padX + miniW + gap
                val dockH = min(bounds.height() * 0.62f, dockW * 0.88f)
                val dockRect = RectF(dockLeft, baseBottomY - dockH, dockLeft + dockW, baseBottomY)
                drawEgpuDockBox(canvas, dockRect, pal, ledColor, ledActive)
            }
            IllustrationMiniPcPlacement.VERTICAL_STAND -> {
                val availH = bounds.height() * 0.78f
                val bodyW = min(bounds.width() * 0.40f, availH * 0.46f)
                val bodyH = availH * 0.86f
                val left = bounds.centerX() - bodyW / 2f
                val top = bounds.centerY() - availH / 2f
                val standW = bodyW * 1.48f
                val standH = availH * 0.11f
                val standTop = top + bodyH - standH * 0.25f
                drawContactShadow(canvas, bounds.centerX(), standTop + standH + standH * 0.3f, standW * 1.04f, standH * 0.65f)
                paint.color = 0xFF1F242D.toInt()
                canvas.drawRoundRect(
                    RectF(bounds.centerX() - standW / 2f, standTop, bounds.centerX() + standW / 2f, standTop + standH),
                    standH * 0.5f, standH * 0.5f, paint,
                )
                drawMiniPcBox(canvas, RectF(left, top, left + bodyW, top + bodyH), preset.miniPcShape, preset.miniPcFinish, pal, ledColor, ledActive, isVertical = true)
            }
            IllustrationMiniPcPlacement.HORIZONTAL -> {
                val (wFrac, aspect) = when (preset.miniPcShape) {
                    IllustrationMiniPcShape.SQUARE_BOX -> 0.76f to 1.85f
                    IllustrationMiniPcShape.ROUNDED_ALUMINUM -> 0.80f to 2.25f
                    IllustrationMiniPcShape.TALL_CUBE -> 0.60f to 1.15f
                    IllustrationMiniPcShape.ULTRA_SLIM -> 0.82f to 2.95f
                }
                val availW = bounds.width() * wFrac
                val availH = bounds.height() * 0.72f
                val w: Float
                val h: Float
                if (availW / availH > aspect) {
                    h = availH
                    w = h * aspect
                } else {
                    w = availW
                    h = w / aspect
                }
                val left = bounds.centerX() - w / 2f
                val top = bounds.centerY() - h / 2f + bounds.height() * 0.03f
                drawMiniPcBox(canvas, RectF(left, top, left + w, top + h), preset.miniPcShape, preset.miniPcFinish, pal, ledColor, ledActive, isVertical = false)
            }
        }
    }

    private fun drawMiniPcBox(
        canvas: Canvas,
        rect: RectF,
        shape: IllustrationMiniPcShape,
        finish: IllustrationMiniPcFinish,
        pal: BodyPalette,
        ledColor: Int,
        ledActive: Boolean,
        isVertical: Boolean,
    ) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = pal.rim
            strokeWidth = 1.2f
        }
        val l = rect.left
        val t = rect.top
        val w = rect.width()
        val h = rect.height()
        val corner = when (shape) {
            IllustrationMiniPcShape.ROUNDED_ALUMINUM -> min(w, h) * 0.28f
            IllustrationMiniPcShape.ULTRA_SLIM -> min(w, h) * 0.22f
            IllustrationMiniPcShape.TALL_CUBE -> min(w, h) * 0.14f
            IllustrationMiniPcShape.SQUARE_BOX -> min(w, h) * 0.16f
        }

        if (!isVertical) {
            drawContactShadow(canvas, l + w / 2f, t + h + h * 0.08f, w * 0.94f, (h * 0.14f).coerceAtLeast(3.5f))
            val topPath = Path().apply {
                moveTo(l + w * 0.06f, t)
                lineTo(l + w * 0.94f, t)
                lineTo(l + w, t + h * 0.24f)
                lineTo(l, t + h * 0.24f)
                close()
            }
            paint.color = if (finish == IllustrationMiniPcFinish.TWO_TONE) 0xFF282E38.toInt() else pal.highlight
            canvas.drawPath(topPath, paint)
        }

        val faceTop = if (isVertical) t else t + h * 0.18f
        val faceH = if (isVertical) h else h * 0.82f
        paint.shader = LinearGradient(l, faceTop, l + w, faceTop + faceH, intArrayOf(pal.highlight, pal.base, pal.shadow), null, Shader.TileMode.CLAMP)
        canvas.drawRoundRect(RectF(l, faceTop, l + w, faceTop + faceH), corner, corner, paint)
        paint.shader = null

        val portDark = 0xFF0E1117.toInt()
        if (!isVertical) {
            val cy = faceTop + faceH * 0.54f
            val ph = (faceH * 0.16f).coerceIn(2f, 6.5f)
            val usbAW = (w * 0.095f).coerceAtLeast(3.5f)
            paint.color = portDark
            canvas.drawRoundRect(RectF(l + w * 0.26f, cy - ph / 2f, l + w * 0.26f + usbAW, cy + ph / 2f), 1.2f, 1.2f, paint)
            canvas.drawRoundRect(RectF(l + w * 0.39f, cy - ph / 2f, l + w * 0.39f + usbAW, cy + ph / 2f), 1.2f, 1.2f, paint)
            val usbCW = (w * 0.078f).coerceAtLeast(3f)
            val usbCH = (ph * 0.72f).coerceAtLeast(1.8f)
            canvas.drawRoundRect(RectF(l + w * 0.53f, cy - usbCH / 2f, l + w * 0.53f + usbCW, cy + usbCH / 2f), usbCH / 2f, usbCH / 2f, paint)
            canvas.drawCircle(l + w * 0.67f, cy, (ph * 0.42f).coerceAtLeast(1.2f), paint)
            val pwrR = (ph * 0.68f).coerceIn(2f, 5.2f)
            canvas.drawCircle(l + w * 0.82f, cy, pwrR, paint)
            if (ledActive) {
                paint.color = ledColor
                canvas.drawCircle(l + w * 0.82f, cy, pwrR * 0.46f, paint)
            }
        } else {
            val cx = l + w / 2f
            val pwrR = (w * 0.12f).coerceIn(2.2f, 5.5f)
            paint.color = portDark
            canvas.drawCircle(cx, faceTop + faceH * 0.22f, pwrR, paint)
            if (ledActive) {
                paint.color = ledColor
                canvas.drawCircle(cx, faceTop + faceH * 0.22f, pwrR * 0.48f, paint)
            }
            val slotW = w * 0.34f
            val slotH = (faceH * 0.045f).coerceIn(2f, 4.5f)
            paint.color = portDark
            canvas.drawRoundRect(RectF(cx - slotW / 2f, faceTop + faceH * 0.42f, cx + slotW / 2f, faceTop + faceH * 0.42f + slotH), slotH / 2f, slotH / 2f, paint)
            canvas.drawRoundRect(RectF(cx - slotW / 2f, faceTop + faceH * 0.54f, cx + slotW / 2f, faceTop + faceH * 0.54f + slotH), 1.2f, 1.2f, paint)
        }
        canvas.drawRoundRect(RectF(l + 0.7f, faceTop + 0.7f, l + w - 0.7f, faceTop + faceH - 0.7f), corner, corner, stroke)
    }

    private fun drawEgpuDockBox(canvas: Canvas, rect: RectF, pal: BodyPalette, ledColor: Int, ledActive: Boolean) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
        val r = (min(rect.width(), rect.height()) * 0.10f).coerceIn(3f, 8f)
        drawContactShadow(canvas, rect.centerX(), rect.bottom + rect.height() * 0.06f, rect.width() * 0.94f, (rect.height() * 0.11f).coerceAtLeast(3.5f))
        paint.shader = LinearGradient(rect.left, rect.top, rect.right, rect.bottom, intArrayOf(0xFF2E3440.toInt(), 0xFF13161D.toInt()), null, Shader.TileMode.CLAMP)
        canvas.drawRoundRect(rect, r, r, paint)
        paint.shader = null

        val pad = rect.width() * 0.09f
        val win = RectF(rect.left + pad, rect.top + rect.height() * 0.16f, rect.right - pad, rect.top + rect.height() * 0.76f)
        paint.color = 0xFF0E1117.toInt()
        canvas.drawRoundRect(win, r * 0.55f, r * 0.55f, paint)

        val fanR = min(win.width() * 0.21f, win.height() * 0.36f).coerceAtLeast(3f)
        val fy = win.centerY()
        val ringColor = if (ledActive) ledColor else 0xFF64748B.toInt()
        for (fx in listOf(win.left + win.width() * 0.30f, win.left + win.width() * 0.70f)) {
            paint.color = 0xFF202632.toInt()
            canvas.drawCircle(fx, fy, fanR, paint)
            stroke.color = ringColor
            stroke.strokeWidth = (fanR * 0.18f).coerceAtLeast(1f)
            canvas.drawCircle(fx, fy, fanR * 0.82f, stroke)
            for (b in 0..2) {
                val angle = b * 2.094f
                canvas.drawLine(fx, fy, fx + cos(angle) * fanR * 0.6f, fy + sin(angle) * fanR * 0.6f, stroke)
            }
        }
        if (ledActive) {
            paint.color = ledColor
            canvas.drawRoundRect(
                RectF(rect.left + rect.width() * 0.16f, rect.top + rect.height() * 0.84f, rect.right - rect.width() * 0.16f, rect.top + rect.height() * 0.89f),
                2f, 2f, paint,
            )
        }
        stroke.color = pal.rim
        stroke.strokeWidth = 1.2f
        canvas.drawRoundRect(rect, r, r, stroke)
    }
}
