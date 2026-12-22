package com.amiami.gadgethub.ui.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.luminance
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
 * Pure Compose DrawScope vector illustration renderer for all 3 PC form factors:
 * - [IllustrationDeviceType.LAPTOP] (Clamshell, Gaming, 2-in-1 Tent, Closed Top View)
 * - [IllustrationDeviceType.DESKTOP] (Mid-Tower, SFF, Pillarless Glass, Cube, All-in-One, + Monitor combo)
 * - [IllustrationDeviceType.MINI_PC] (Square Box, Rounded Aluminum, Tall Cube, Ultra-Slim, Vertical Stand, + eGPU Dock)
 *
 * Design principles:
 * - Transparent background + crisp subtle contact shadow only (no blurry glow blobs, no brand logos).
 * - Clean non-overlapping multi-item spacing for Monitor+Tower and MiniPC+eGPU layouts.
 * - Razor-sharp from 28dp preset thumbnails up to full detail hero cards.
 */
fun DrawScope.drawPcPresetIllustration(preset: DeviceIllustrationPreset) {
    if (size.width <= 2f || size.height <= 2f) return
    when (preset.deviceType) {
        IllustrationDeviceType.LAPTOP -> drawLaptopIllustration(preset)
        IllustrationDeviceType.DESKTOP -> drawDesktopIllustration(preset)
        IllustrationDeviceType.MINI_PC -> drawMiniPcIllustration(preset)
        else -> Unit
    }
}

private data class PcPalette(
    val base: Color,
    val highlight: Color,
    val shadow: Color,
    val rim: Color,
    val isLight: Boolean,
)

private fun pcBodyPalette(
    frameArgb: Long,
    highlightArgb: Long,
    darkenForResin: Boolean = false,
): PcPalette {
    val rawBase = Color(frameArgb)
    val base = if (darkenForResin) {
        Color(
            red = (rawBase.red * 0.72f).coerceIn(0f, 1f),
            green = (rawBase.green * 0.72f).coerceIn(0f, 1f),
            blue = (rawBase.blue * 0.72f).coerceIn(0f, 1f),
            alpha = 1f,
        )
    } else {
        rawBase
    }
    val highlight = if (darkenForResin) {
        Color(
            red = (base.red + 0.14f).coerceAtMost(1f),
            green = (base.green + 0.14f).coerceAtMost(1f),
            blue = (base.blue + 0.14f).coerceAtMost(1f),
            alpha = 1f,
        )
    } else {
        Color(highlightArgb)
    }
    val shadow = Color(
        red = (base.red * 0.62f).coerceIn(0f, 1f),
        green = (base.green * 0.62f).coerceIn(0f, 1f),
        blue = (base.blue * 0.62f).coerceIn(0f, 1f),
        alpha = 1f,
    )
    val isLight = base.luminance() > 0.52f
    val rim = if (isLight) Color.Black.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.20f)
    return PcPalette(base, highlight, shadow, rim, isLight)
}

private fun DrawScope.drawContactShadow(cx: Float, bottomY: Float, width: Float, height: Float) {
    drawOval(
        color = Color.Black.copy(alpha = 0.15f),
        topLeft = Offset(cx - width / 2f, bottomY - height / 2f),
        size = Size(width, height),
    )
}

private fun DrawScope.drawScreenContent(
    screenRect: Rect,
    cornerRadius: Float,
    screenStyle: IllustrationLaptopScreen,
    accentOrbArgb: Long,
) {
    val path = Path().apply {
        addRoundRect(RoundRect(screenRect, CornerRadius(cornerRadius, cornerRadius)))
    }
    clipPath(path) {
        val w = screenRect.width
        val h = screenRect.height
        val l = screenRect.left
        val t = screenRect.top
        when (screenStyle) {
            IllustrationLaptopScreen.OFF -> {
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFF15181E), Color(0xFF0A0C10), Color(0xFF12161E)),
                        start = Offset(l, t),
                        end = Offset(l + w, t + h),
                    ),
                    topLeft = Offset(l, t),
                    size = Size(w, h),
                )
            }
            IllustrationLaptopScreen.LIGHT_AURORA -> {
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFFD9ECFF), Color(0xFFB5D8FA), Color(0xFFEBD9F8)),
                        start = Offset(l, t),
                        end = Offset(l + w, t + h),
                    ),
                    topLeft = Offset(l, t),
                    size = Size(w, h),
                )
                // Clean layered aurora ribbon
                val wave = Path().apply {
                    moveTo(l, t + h * 0.65f)
                    cubicTo(l + w * 0.30f, t + h * 0.32f, l + w * 0.68f, t + h * 0.85f, l + w, t + h * 0.42f)
                    lineTo(l + w, t + h)
                    lineTo(l, t + h)
                    close()
                }
                drawPath(
                    path = wave,
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFF5FA8F5).copy(alpha = 0.48f), Color(0xFF9C7AF0).copy(alpha = 0.38f)),
                        start = Offset(l, t + h * 0.4f),
                        end = Offset(l + w, t + h),
                    ),
                )
            }
            IllustrationLaptopScreen.CODE_TERMINAL -> {
                drawRect(color = Color(0xFF12161F), topLeft = Offset(l, t), size = Size(w, h))
                // Top window bar
                val barH = (h * 0.11f).coerceAtLeast(2.5f)
                drawRect(color = Color(0xFF1D2330), topLeft = Offset(l, t), size = Size(w, barH))
                val dotR = (barH * 0.24f).coerceAtLeast(0.8f)
                drawCircle(Color(0xFFFF5F57), dotR, Offset(l + barH * 0.7f, t + barH * 0.5f))
                drawCircle(Color(0xFFFEBC2E), dotR, Offset(l + barH * 1.45f, t + barH * 0.5f))
                drawCircle(Color(0xFF28C840), dotR, Offset(l + barH * 2.2f, t + barH * 0.5f))
                // Sidebar + crisp syntax lines
                val sideW = w * 0.18f
                drawRect(color = Color(0xFF171C26), topLeft = Offset(l, t + barH), size = Size(sideW, h - barH))
                val lineColors = listOf(
                    Color(0xFF60A5FA),
                    Color(0xFF34D399),
                    Color(0xFFFBBF24),
                    Color(0xFFC084FC),
                    Color(0xFF94A3B8),
                    Color(0xFF38BDF8),
                )
                val lineWidths = listOf(0.46f, 0.34f, 0.58f, 0.28f, 0.50f, 0.38f)
                val lineIndents = listOf(0.05f, 0.11f, 0.11f, 0.16f, 0.11f, 0.05f)
                val codeLeft = l + sideW + w * 0.04f
                val codeW = w - sideW - w * 0.10f
                val stepY = (h - barH * 1.8f) / 7f
                val strokeH = (stepY * 0.42f).coerceIn(1.2f, 4f)
                for (i in lineColors.indices) {
                    val ly = t + barH * 1.5f + i * stepY
                    if (ly + strokeH < t + h - 2f) {
                        drawRoundRect(
                            color = lineColors[i].copy(alpha = 0.85f),
                            topLeft = Offset(codeLeft + codeW * lineIndents[i], ly),
                            size = Size(codeW * lineWidths[i], strokeH),
                            cornerRadius = CornerRadius(strokeH / 2f, strokeH / 2f),
                        )
                    }
                }
            }
            IllustrationLaptopScreen.DARK_GRADIENT -> {
                val accent = Color(accentOrbArgb)
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFF0E172A), Color(0xFF1E293B), Color(0xFF0F172A)),
                        start = Offset(l, t),
                        end = Offset(l + w, t + h),
                    ),
                    topLeft = Offset(l, t),
                    size = Size(w, h),
                )
                val ribbon = Path().apply {
                    moveTo(l, t + h * 0.72f)
                    cubicTo(l + w * 0.34f, t + h * 0.22f, l + w * 0.66f, t + h * 0.84f, l + w, t + h * 0.28f)
                    lineTo(l + w, t + h)
                    lineTo(l, t + h)
                    close()
                }
                drawPath(
                    path = ribbon,
                    brush = Brush.linearGradient(
                        colors = listOf(accent.copy(alpha = 0.52f), Color(0xFF38BDF8).copy(alpha = 0.24f)),
                        start = Offset(l, t + h * 0.25f),
                        end = Offset(l + w, t + h),
                    ),
                )
            }
        }
        // Subtle crisp glass reflection streak
        drawLine(
            color = Color.White.copy(alpha = if (screenStyle == IllustrationLaptopScreen.OFF) 0.09f else 0.08f),
            start = Offset(l + w * 0.14f, t),
            end = Offset(l + w * 0.62f, t + h),
            strokeWidth = min(w, h) * 0.14f,
        )
        // Minimal bottom taskbar pill (when screen is ON)
        if (screenStyle != IllustrationLaptopScreen.OFF) {
            val dockW = w * 0.30f
            val dockH = (h * 0.045f).coerceIn(1.5f, 4.5f)
            drawRoundRect(
                color = Color.White.copy(alpha = 0.42f),
                topLeft = Offset(l + (w - dockW) / 2f, t + h - dockH * 2.1f),
                size = Size(dockW, dockH),
                cornerRadius = CornerRadius(dockH / 2f, dockH / 2f),
            )
        }
    }
}

// =====================================================================
// 1. LAPTOP RENDERER
// =====================================================================
private fun DrawScope.drawLaptopIllustration(preset: DeviceIllustrationPreset) {
    val pal = pcBodyPalette(
        frameArgb = preset.frameColor.frameArgb,
        highlightArgb = preset.frameColor.frameHighlightArgb,
        darkenForResin = preset.laptopFinish == IllustrationLaptopFinish.BLACK_RESIN,
    )
    val unit = min(size.width / 1.48f, size.height)
    val cx = size.width / 2f
    val cy = size.height / 2f

    when (preset.laptopForm) {
        IllustrationLaptopForm.CLOSED -> {
            // Crisp closed clamshell top view (no brand logo!)
            val lidW = unit * 1.24f
            val lidH = unit * 0.80f
            val left = cx - lidW / 2f
            val top = cy - lidH / 2f
            val r = lidH * 0.075f
            drawContactShadow(cx, top + lidH + lidH * 0.06f, lidW * 0.96f, lidH * 0.12f)
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(pal.highlight, pal.base, pal.shadow),
                    start = Offset(left, top),
                    end = Offset(left + lidW, top + lidH),
                ),
                topLeft = Offset(left, top),
                size = Size(lidW, lidH),
                cornerRadius = CornerRadius(r, r),
            )
            // Anodized hairline sheen
            if (preset.laptopFinish == IllustrationLaptopFinish.ANODIZED) {
                drawLine(
                    color = Color.White.copy(alpha = 0.16f),
                    start = Offset(left + lidW * 0.08f, top + lidH * 0.14f),
                    end = Offset(left + lidW * 0.92f, top + lidH * 0.14f),
                    strokeWidth = (lidH * 0.02f).coerceAtLeast(1f),
                )
            }
            // Subtle hinge bar at top edge + thumb opening notch at bottom edge
            val hingeW = lidW * 0.64f
            val hingeH = (lidH * 0.045f).coerceAtLeast(2f)
            drawRoundRect(
                color = pal.shadow,
                topLeft = Offset(cx - hingeW / 2f, top + hingeH * 0.35f),
                size = Size(hingeW, hingeH),
                cornerRadius = CornerRadius(hingeH / 2f, hingeH / 2f),
            )
            val notchW = lidW * 0.16f
            val notchH = (lidH * 0.03f).coerceAtLeast(1.5f)
            drawRoundRect(
                color = pal.shadow.copy(alpha = 0.7f),
                topLeft = Offset(cx - notchW / 2f, top + lidH - notchH * 1.4f),
                size = Size(notchW, notchH),
                cornerRadius = CornerRadius(notchH / 2f, notchH / 2f),
            )
            drawRoundRect(
                color = pal.rim,
                topLeft = Offset(left + 0.8f, top + 0.8f),
                size = Size(lidW - 1.6f, lidH - 1.6f),
                cornerRadius = CornerRadius(r, r),
                style = Stroke(width = (unit * 0.014f).coerceIn(1f, 2f)),
            )
            return
        }

        IllustrationLaptopForm.TWO_IN_ONE -> {
            // 2-in-1 Tent Mode: sleek angled rear leg + crisp floating display panel
            val dispW = unit * 1.12f
            val dispH = unit * 0.72f
            val left = cx - dispW / 2f
            val top = cy - dispH * 0.48f
            val r = dispH * 0.06f
            drawContactShadow(cx, top + dispH + dispH * 0.09f, dispW * 0.96f, dispH * 0.10f)
            // Rear angled keyboard tent support peeking behind right/top edge
            val backPath = Path().apply {
                moveTo(left + dispW * 0.08f, top + dispH * 0.04f)
                lineTo(left + dispW * 0.98f, top + dispH * 0.04f)
                lineTo(left + dispW * 1.07f, top + dispH * 0.98f)
                lineTo(left + dispW * 0.88f, top + dispH * 0.98f)
                close()
            }
            drawPath(path = backPath, color = pal.shadow)
            // Outer display housing
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(pal.highlight, pal.base),
                    start = Offset(left, top),
                    end = Offset(left + dispW, top + dispH),
                ),
                topLeft = Offset(left, top),
                size = Size(dispW, dispH),
                cornerRadius = CornerRadius(r, r),
            )
            drawRoundRect(
                color = pal.rim,
                topLeft = Offset(left + 0.8f, top + 0.8f),
                size = Size(dispW - 1.6f, dispH - 1.6f),
                cornerRadius = CornerRadius(r, r),
                style = Stroke(width = (unit * 0.014f).coerceIn(1f, 2f)),
            )
            // Black glass bezel + screen
            val bezelInset = dispH * 0.032f
            drawRoundRect(
                color = Color(0xFF0E1014),
                topLeft = Offset(left + bezelInset, top + bezelInset),
                size = Size(dispW - bezelInset * 2f, dispH - bezelInset * 2f),
                cornerRadius = CornerRadius(r * 0.72f, r * 0.72f),
            )
            val sPad = dispH * if (preset.laptopBezel == IllustrationLaptopBezel.CLASSIC) 0.11f else 0.065f
            val screenRect = Rect(left + sPad, top + sPad, left + dispW - sPad, top + dispH - sPad)
            drawScreenContent(screenRect, (r * 0.45f).coerceAtLeast(2f), preset.laptopScreen, preset.frameColor.accentOrbArgb)
            drawLaptopBezelCamera(screenRect, preset.laptopBezel, top + bezelInset)
            return
        }

        else -> {
            // CLAMSHELL or GAMING laptop (open front-angled workstation)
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

            drawContactShadow(cx, baseTop + baseH + unit * 0.03f, baseBotW * 0.96f, unit * 0.07f)

            // 1) Lid outer chassis
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(pal.highlight, pal.base, pal.shadow),
                    start = Offset(lidLeft, lidTop),
                    end = Offset(lidLeft + lidW, lidTop + lidH),
                ),
                topLeft = Offset(lidLeft, lidTop),
                size = Size(lidW, lidH),
                cornerRadius = CornerRadius(lidR, lidR),
            )
            // Inner black display glass
            val frameInset = (lidH * 0.028f).coerceAtLeast(1.2f)
            drawRoundRect(
                color = Color(0xFF0D0F13),
                topLeft = Offset(lidLeft + frameInset, lidTop + frameInset),
                size = Size(lidW - frameInset * 2f, lidH - frameInset * 2f),
                cornerRadius = CornerRadius((lidR * 0.72f).coerceAtLeast(1.5f), (lidR * 0.72f).coerceAtLeast(1.5f)),
            )
            // Screen bounds
            val sideBezel = lidW * if (preset.laptopBezel == IllustrationLaptopBezel.CLASSIC) 0.065f else 0.036f
            val topBezel = lidH * if (preset.laptopBezel == IllustrationLaptopBezel.CLASSIC) 0.105f else 0.055f
            val chinBezel = lidH * if (preset.laptopBezel == IllustrationLaptopBezel.CLASSIC) 0.125f else 0.075f
            val screenRect = Rect(
                left = lidLeft + sideBezel,
                top = lidTop + topBezel,
                right = lidLeft + lidW - sideBezel,
                bottom = lidTop + lidH - chinBezel,
            )
            drawScreenContent(
                screenRect = screenRect,
                cornerRadius = (lidR * 0.35f).coerceAtLeast(1.5f),
                screenStyle = preset.laptopScreen,
                accentOrbArgb = preset.frameColor.accentOrbArgb,
            )
            drawLaptopBezelCamera(screenRect, preset.laptopBezel, lidTop + frameInset)

            // Lid rim
            drawRoundRect(
                color = pal.rim,
                topLeft = Offset(lidLeft + 0.6f, lidTop + 0.6f),
                size = Size(lidW - 1.2f, lidH - 1.2f),
                cornerRadius = CornerRadius(lidR, lidR),
                style = Stroke(width = (unit * 0.012f).coerceIn(0.9f, 1.8f)),
            )

            // 2) Hinge bar
            val hingeW = lidW * 0.74f
            val hingeH = (unit * 0.026f).coerceAtLeast(1.8f)
            drawRoundRect(
                color = Color(0xFF15181E),
                topLeft = Offset(cx - hingeW / 2f, lidTop + lidH - hingeH * 0.35f),
                size = Size(hingeW, hingeH),
                cornerRadius = CornerRadius(hingeH / 2f, hingeH / 2f),
            )

            // 3) Keyboard deck trapezoid (perspective)
            val deckH = baseH * 0.72f
            val deckPath = Path().apply {
                moveTo(cx - baseTopW / 2f, baseTop)
                lineTo(cx + baseTopW / 2f, baseTop)
                lineTo(cx + baseBotW / 2f, baseTop + deckH)
                lineTo(cx - baseBotW / 2f, baseTop + deckH)
                close()
            }
            drawPath(
                path = deckPath,
                brush = Brush.verticalGradient(
                    colors = listOf(pal.highlight, pal.base),
                    startY = baseTop,
                    endY = baseTop + deckH,
                ),
            )

            // Keyboard rows (crisp geometric bars)
            val kbW = baseTopW * 0.78f
            val kbLeft = cx - kbW / 2f
            val kbTop = baseTop + deckH * 0.16f
            val kbH = deckH * 0.48f
            val rowCount = 3
            val rowGap = kbH * 0.14f
            val rowH = (kbH - rowGap * (rowCount - 1)) / rowCount
            val rgbColors = listOf(Color(0xFF22D3EE), Color(0xFFA855F7), Color(0xFFEC4899), Color(0xFF38BDF8))
            for (r in 0 until rowCount) {
                val ry = kbTop + r * (rowH + rowGap)
                val expand = r * (baseBotW - baseTopW) * 0.11f
                val rw = kbW + expand
                val rx = cx - rw / 2f
                val keyColor = when (preset.laptopKeyboard) {
                    IllustrationLaptopKeyboard.STANDARD -> if (pal.isLight) Color(0xFF30353D) else Color(0xFF22262E)
                    IllustrationLaptopKeyboard.WHITE_BACKLIT -> Color(0xFFF1F5F9).copy(alpha = 0.88f)
                    IllustrationLaptopKeyboard.RGB_GAMING -> rgbColors[r % rgbColors.size].copy(alpha = 0.90f)
                }
                if (preset.laptopKeyboard == IllustrationLaptopKeyboard.RGB_GAMING) {
                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(Color(0xFF22D3EE), Color(0xFF818CF8), Color(0xFFEC4899)),
                            startX = rx,
                            endX = rx + rw,
                        ),
                        topLeft = Offset(rx, ry),
                        size = Size(rw, rowH.coerceAtLeast(1.2f)),
                        cornerRadius = CornerRadius(rowH / 2f, rowH / 2f),
                    )
                } else {
                    drawRoundRect(
                        color = keyColor,
                        topLeft = Offset(rx, ry),
                        size = Size(rw, rowH.coerceAtLeast(1.2f)),
                        cornerRadius = CornerRadius(rowH / 2f, rowH / 2f),
                    )
                }
            }

            // Trackpad
            val tpW = baseBotW * 0.22f
            val tpH = (deckH * 0.22f).coerceAtLeast(1.5f)
            drawRoundRect(
                color = pal.shadow.copy(alpha = 0.55f),
                topLeft = Offset(cx - tpW / 2f, baseTop + deckH * 0.72f),
                size = Size(tpW, tpH),
                cornerRadius = CornerRadius(tpH / 2f, tpH / 2f),
            )

            // 4) Front lip edge
            val lipH = baseH - deckH
            val lipTop = baseTop + deckH
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(pal.base, pal.shadow),
                    startY = lipTop,
                    endY = lipTop + lipH,
                ),
                topLeft = Offset(cx - baseBotW / 2f, lipTop),
                size = Size(baseBotW, lipH),
                cornerRadius = CornerRadius(lipH * 0.55f, lipH * 0.55f),
            )
            // Front thumb cutout
            val thumbW = baseBotW * 0.13f
            drawRoundRect(
                color = pal.shadow.copy(alpha = 0.85f),
                topLeft = Offset(cx - thumbW / 2f, lipTop),
                size = Size(thumbW, lipH * 0.55f),
                cornerRadius = CornerRadius(lipH * 0.3f, lipH * 0.3f),
            )
            // Gaming rear exhaust fins & RGB front accent bar
            if (isGaming) {
                val ventW = baseBotW * 0.10f
                val ventH = (lipH * 0.36f).coerceAtLeast(1.2f)
                val ventColor = if (preset.laptopKeyboard == IllustrationLaptopKeyboard.RGB_GAMING) {
                    Color(0xFF22D3EE)
                } else {
                    Color(0xFFEF4444)
                }
                drawRoundRect(
                    color = ventColor.copy(alpha = 0.85f),
                    topLeft = Offset(cx - baseBotW * 0.44f, lipTop + (lipH - ventH) / 2f),
                    size = Size(ventW, ventH),
                    cornerRadius = CornerRadius(ventH / 2f, ventH / 2f),
                )
                drawRoundRect(
                    color = ventColor.copy(alpha = 0.85f),
                    topLeft = Offset(cx + baseBotW * 0.34f, lipTop + (lipH - ventH) / 2f),
                    size = Size(ventW, ventH),
                    cornerRadius = CornerRadius(ventH / 2f, ventH / 2f),
                )
            }
        }
    }
}

private fun DrawScope.drawLaptopBezelCamera(
    screenRect: Rect,
    bezel: IllustrationLaptopBezel,
    bezelTopY: Float,
) {
    val cx = (screenRect.left + screenRect.right) / 2f
    when (bezel) {
        IllustrationLaptopBezel.NOTCH -> {
            val nw = (screenRect.width * 0.13f).coerceAtLeast(8f)
            val nh = (screenRect.height * 0.055f).coerceAtLeast(2.8f)
            drawRoundRect(
                color = Color(0xFF0A0C0F),
                topLeft = Offset(cx - nw / 2f, screenRect.top - 1f),
                size = Size(nw, nh),
                cornerRadius = CornerRadius(nh * 0.45f, nh * 0.45f),
            )
            drawCircle(
                color = Color(0xFF2B4C72),
                radius = (nh * 0.24f).coerceAtLeast(0.8f),
                center = Offset(cx, screenRect.top + nh * 0.48f),
            )
        }
        else -> {
            val dotY = (bezelTopY + screenRect.top) / 2f
            drawCircle(
                color = Color(0xFF334155),
                radius = (screenRect.height * 0.016f).coerceIn(1f, 2.5f),
                center = Offset(cx, dotY),
            )
        }
    }
}

// =====================================================================
// 2. DESKTOP RENDERER
// =====================================================================
private fun DrawScope.drawDesktopIllustration(preset: DeviceIllustrationPreset) {
    val pal = pcBodyPalette(preset.frameColor.frameArgb, preset.frameColor.frameHighlightArgb)
    val ledPrimary = Color(preset.pcLedColor.primaryArgb)
    val ledSecondary = Color(preset.pcLedColor.secondaryArgb)
    val ledActive = preset.pcLedColor != IllustrationPcLedColor.NONE

    if (preset.desktopCase == IllustrationDesktopCase.ALL_IN_ONE) {
        drawAllInOneDesktop(pal, preset.frameColor.accentOrbArgb)
        return
    }

    val isCombo = preset.desktopSetup == IllustrationDesktopSetup.MONITOR_AND_TOWER
    if (isCombo) {
        // Guaranteed zero-overlap side-by-side layout: Monitor on left (57%), clear gap (6%), Tower on right (33%)
        val padX = size.width * 0.04f
        val padY = size.height * 0.08f
        val availW = size.width - padX * 2f
        val availH = size.height - padY * 2f

        val monW = availW * 0.56f
        val monLeft = padX
        val gap = availW * 0.06f
        val towerLeft = monLeft + monW + gap
        val towerAvailW = availW - monW - gap

        // Draw monitor on left
        val monH = min(availH * 0.84f, monW * 0.72f)
        val monTop = padY + (availH - monH) * 0.55f
        drawDesktopMonitor(
            left = monLeft,
            top = monTop,
            width = monW,
            height = monH,
            pal = pal,
            accentOrbArgb = preset.frameColor.accentOrbArgb,
        )

        // Draw tower on right
        val towerAspect = desktopCaseAspect(preset.desktopCase)
        var tW = towerAvailW
        var tH = tW / towerAspect
        if (tH > availH * 0.92f) {
            tH = availH * 0.92f
            tW = tH * towerAspect
        }
        val tLeft = towerLeft + (towerAvailW - tW) / 2f
        val tTop = padY + (availH - tH) * 0.75f
        drawDesktopTower(
            rect = Rect(tLeft, tTop, tLeft + tW, tTop + tH),
            preset = preset,
            pal = pal,
            ledPrimary = ledPrimary,
            ledSecondary = ledSecondary,
            ledActive = ledActive,
        )
    } else {
        // Centered Tower Only
        val aspect = desktopCaseAspect(preset.desktopCase)
        val availW = size.width * 0.84f
        val availH = size.height * 0.86f
        val tW: Float
        val tH: Float
        if (availW / availH > aspect) {
            tH = availH
            tW = tH * aspect
        } else {
            tW = availW
            tH = tW / aspect
        }
        val left = (size.width - tW) / 2f
        val top = (size.height - tH) / 2f
        drawDesktopTower(
            rect = Rect(left, top, left + tW, top + tH),
            preset = preset,
            pal = pal,
            ledPrimary = ledPrimary,
            ledSecondary = ledSecondary,
            ledActive = ledActive,
        )
    }
}

private fun desktopCaseAspect(caseType: IllustrationDesktopCase): Float = when (caseType) {
    IllustrationDesktopCase.MID_TOWER -> 0.78f
    IllustrationDesktopCase.SFF_SLIM -> 0.56f
    IllustrationDesktopCase.PILLARLESS_GLASS -> 0.88f
    IllustrationDesktopCase.CUBE -> 1.04f
    IllustrationDesktopCase.ALL_IN_ONE -> 1.38f
}

private fun DrawScope.drawAllInOneDesktop(pal: PcPalette, accentOrbArgb: Long) {
    val unit = min(size.width / 1.36f, size.height)
    val monW = unit * 1.18f
    val monH = unit * 0.86f
    val left = (size.width - monW) / 2f
    val top = (size.height - monH) / 2f
    drawDesktopMonitor(left, top, monW, monH, pal, accentOrbArgb, isAllInOne = true)
}

private fun DrawScope.drawDesktopMonitor(
    left: Float,
    top: Float,
    width: Float,
    height: Float,
    pal: PcPalette,
    accentOrbArgb: Long,
    isAllInOne: Boolean = false,
) {
    val cx = left + width / 2f
    val panelH = height * 0.76f
    val standH = height * 0.22f
    val r = (panelH * 0.06f).coerceIn(3f, 10f)

    drawContactShadow(cx, top + height + height * 0.02f, width * 0.54f, height * 0.06f)

    // Stand neck + flat base foot
    val neckW = width * 0.14f
    val neckTop = top + panelH - 2f
    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(pal.shadow, pal.highlight, pal.base),
            startX = cx - neckW / 2f,
            endX = cx + neckW / 2f,
        ),
        topLeft = Offset(cx - neckW / 2f, neckTop),
        size = Size(neckW, standH * 0.82f),
    )
    val footW = width * 0.42f
    val footH = (standH * 0.24f).coerceAtLeast(3f)
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(pal.highlight, pal.base),
            start = Offset(cx - footW / 2f, top + height - footH),
            end = Offset(cx + footW / 2f, top + height),
        ),
        topLeft = Offset(cx - footW / 2f, top + height - footH),
        size = Size(footW, footH),
        cornerRadius = CornerRadius(footH / 2f, footH / 2f),
    )

    // Monitor outer housing
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(pal.highlight, pal.base, pal.shadow),
            start = Offset(left, top),
            end = Offset(left + width, top + panelH),
        ),
        topLeft = Offset(left, top),
        size = Size(width, panelH),
        cornerRadius = CornerRadius(r, r),
    )
    val bezel = (panelH * 0.042f).coerceAtLeast(1.8f)
    val chinH = if (isAllInOne) panelH * 0.13f else bezel
    drawRoundRect(
        color = Color(0xFF0E1015),
        topLeft = Offset(left + bezel * 0.65f, top + bezel * 0.65f),
        size = Size(width - bezel * 1.3f, panelH - chinH - bezel * 0.35f),
        cornerRadius = CornerRadius((r * 0.65f).coerceAtLeast(1.5f), (r * 0.65f).coerceAtLeast(1.5f)),
    )
    val screenRect = Rect(
        left = left + bezel,
        top = top + bezel,
        right = left + width - bezel,
        bottom = top + panelH - chinH,
    )
    drawScreenContent(screenRect, (r * 0.45f).coerceAtLeast(1.5f), IllustrationLaptopScreen.DARK_GRADIENT, accentOrbArgb)
    // Rim highlight
    drawRoundRect(
        color = pal.rim,
        topLeft = Offset(left + 0.7f, top + 0.7f),
        size = Size(width - 1.4f, panelH - 1.4f),
        cornerRadius = CornerRadius(r, r),
        style = Stroke(width = 1.2f),
    )
}

private fun DrawScope.drawDesktopTower(
    rect: Rect,
    preset: DeviceIllustrationPreset,
    pal: PcPalette,
    ledPrimary: Color,
    ledSecondary: Color,
    ledActive: Boolean,
) {
    val w = rect.width
    val h = rect.height
    val l = rect.left
    val t = rect.top
    val footH = (h * 0.045f).coerceAtLeast(2.2f)
    val bodyH = h - footH
    val r = (min(w, bodyH) * 0.055f).coerceIn(2.5f, 9f)

    // Contact shadow
    drawContactShadow(l + w / 2f, t + h + footH * 0.3f, w * 0.96f, (footH * 1.4f).coerceAtLeast(4f))

    // Case feet
    val footW = w * 0.16f
    drawRoundRect(
        color = Color(0xFF1A1D24),
        topLeft = Offset(l + w * 0.10f, t + bodyH - 1f),
        size = Size(footW, footH + 1f),
        cornerRadius = CornerRadius(footH * 0.4f, footH * 0.4f),
    )
    drawRoundRect(
        color = Color(0xFF1A1D24),
        topLeft = Offset(l + w * 0.90f - footW, t + bodyH - 1f),
        size = Size(footW, footH + 1f),
        cornerRadius = CornerRadius(footH * 0.4f, footH * 0.4f),
    )

    // Outer chassis body
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(pal.highlight, pal.base, pal.shadow),
            start = Offset(l, t),
            end = Offset(l + w, t + bodyH),
        ),
        topLeft = Offset(l, t),
        size = Size(w, bodyH),
        cornerRadius = CornerRadius(r, r),
    )

    // Split left = side panel (74%), right = front bezel/intake face (26%)
    val isPillarless = preset.desktopCase == IllustrationDesktopCase.PILLARLESS_GLASS
    val frontW = w * if (isPillarless) 0.22f else 0.24f
    val sideW = w - frontW
    val inset = (w * 0.042f).coerceAtLeast(2f)

    val sideRect = Rect(
        left = l + inset,
        top = t + inset,
        right = l + sideW - if (isPillarless) inset * 0.25f else inset * 0.8f,
        bottom = t + bodyH - inset,
    )
    val frontRect = Rect(
        left = l + sideW + if (isPillarless) 0f else inset * 0.2f,
        top = t + inset,
        right = l + w - inset,
        bottom = t + bodyH - inset,
    )

    // 1) Side panel interior / glass / mesh / solid
    val sideCorner = (r * 0.55f).coerceAtLeast(2f)
    when (preset.desktopSidePanel) {
        IllustrationDesktopSidePanel.CLEAR_GLASS,
        IllustrationDesktopSidePanel.SMOKED_GLASS,
        -> {
            val bgDark = if (preset.desktopSidePanel == IllustrationDesktopSidePanel.SMOKED_GLASS) {
                Color(0xFF0A0D12)
            } else {
                Color(0xFF131822)
            }
            drawRoundRect(
                color = bgDark,
                topLeft = Offset(sideRect.left, sideRect.top),
                size = Size(sideRect.width, sideRect.height),
                cornerRadius = CornerRadius(sideCorner, sideCorner),
            )
            // Draw crisp internal PC components
            drawTowerInteriorComponents(
                sideRect = sideRect,
                interior = preset.desktopInterior,
                ledPrimary = ledPrimary,
                ledSecondary = ledSecondary,
                ledActive = ledActive,
                isSmoked = preset.desktopSidePanel == IllustrationDesktopSidePanel.SMOKED_GLASS,
            )
            // Subtle diagonal glass highlight
            val glassPath = Path().apply {
                addRoundRect(RoundRect(sideRect, CornerRadius(sideCorner, sideCorner)))
            }
            clipPath(glassPath) {
                drawLine(
                    color = Color.White.copy(alpha = if (preset.desktopSidePanel == IllustrationDesktopSidePanel.SMOKED_GLASS) 0.06f else 0.11f),
                    start = Offset(sideRect.left + sideRect.width * 0.15f, sideRect.top),
                    end = Offset(sideRect.left + sideRect.width * 0.72f, sideRect.bottom),
                    strokeWidth = sideRect.width * 0.16f,
                )
            }
        }
        IllustrationDesktopSidePanel.MESH -> {
            drawRoundRect(
                color = pal.shadow.copy(alpha = 0.78f),
                topLeft = Offset(sideRect.left, sideRect.top),
                size = Size(sideRect.width, sideRect.height),
                cornerRadius = CornerRadius(sideCorner, sideCorner),
            )
            // Fine crisp perforated airflow lines
            val cols = 6
            val stepX = sideRect.width / (cols + 1)
            for (c in 1..cols) {
                val x = sideRect.left + c * stepX
                drawLine(
                    color = Color.Black.copy(alpha = 0.25f),
                    start = Offset(x, sideRect.top + sideRect.height * 0.08f),
                    end = Offset(x, sideRect.bottom - sideRect.height * 0.08f),
                    strokeWidth = (sideRect.width * 0.025f).coerceIn(0.8f, 2f),
                )
            }
        }
        IllustrationDesktopSidePanel.SOLID -> {
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(pal.highlight.copy(alpha = 0.5f), pal.base),
                    startY = sideRect.top,
                    endY = sideRect.bottom,
                ),
                topLeft = Offset(sideRect.left, sideRect.top),
                size = Size(sideRect.width, sideRect.height),
                cornerRadius = CornerRadius(sideCorner, sideCorner),
            )
            drawRoundRect(
                color = pal.rim,
                topLeft = Offset(sideRect.left, sideRect.top),
                size = Size(sideRect.width, sideRect.height),
                cornerRadius = CornerRadius(sideCorner, sideCorner),
                style = Stroke(width = 1f),
            )
        }
    }

    // 2) Front panel style
    val frontCorner = (r * 0.45f).coerceAtLeast(1.5f)
    if (isPillarless) {
        // Pillarless front glass pane showing subtle vertical edge + fan rings
        drawRoundRect(
            color = Color(0xFF10141D),
            topLeft = Offset(frontRect.left, frontRect.top),
            size = Size(frontRect.width, frontRect.height),
            cornerRadius = CornerRadius(frontCorner, frontCorner),
        )
        val ledBar = if (ledActive) ledPrimary else Color.White.copy(alpha = 0.25f)
        for (i in 0..2) {
            val fy = frontRect.top + frontRect.height * (0.20f + i * 0.26f)
            drawRoundRect(
                color = ledBar.copy(alpha = 0.72f),
                topLeft = Offset(frontRect.left + frontRect.width * 0.22f, fy),
                size = Size(frontRect.width * 0.56f, (frontRect.height * 0.14f).coerceAtLeast(2.5f)),
                cornerRadius = CornerRadius(2f, 2f),
            )
        }
    } else {
        when (preset.desktopFront) {
            IllustrationDesktopFront.WOOD_ACCENT -> {
                drawRoundRect(
                    color = Color(0xFF2B2018),
                    topLeft = Offset(frontRect.left, frontRect.top),
                    size = Size(frontRect.width, frontRect.height),
                    cornerRadius = CornerRadius(frontCorner, frontCorner),
                )
                // Warm vertical walnut slats (North-inspired clean aesthetic)
                val slats = 4
                val slatW = frontRect.width / (slats * 1.65f)
                val gapX = (frontRect.width - slats * slatW) / (slats + 1)
                for (i in 0 until slats) {
                    val sx = frontRect.left + gapX + i * (slatW + gapX)
                    drawRoundRect(
                        color = if (i % 2 == 0) Color(0xFF9A6842) else Color(0xFF835534),
                        topLeft = Offset(sx, frontRect.top + frontRect.height * 0.04f),
                        size = Size(slatW, frontRect.height * 0.92f),
                        cornerRadius = CornerRadius(slatW * 0.3f, slatW * 0.3f),
                    )
                }
            }
            IllustrationDesktopFront.MESH_AIRFLOW -> {
                drawRoundRect(
                    color = Color(0xFF171B22),
                    topLeft = Offset(frontRect.left, frontRect.top),
                    size = Size(frontRect.width, frontRect.height),
                    cornerRadius = CornerRadius(frontCorner, frontCorner),
                )
                val stripes = 9
                val stepY = frontRect.height / (stripes + 1)
                for (i in 1..stripes) {
                    val sy = frontRect.top + i * stepY
                    drawLine(
                        color = Color.White.copy(alpha = 0.12f),
                        start = Offset(frontRect.left + frontRect.width * 0.15f, sy),
                        end = Offset(frontRect.right - frontRect.width * 0.15f, sy),
                        strokeWidth = 1f,
                    )
                }
            }
            IllustrationDesktopFront.SLIT_LOUVER -> {
                drawRoundRect(
                    color = pal.shadow,
                    topLeft = Offset(frontRect.left, frontRect.top),
                    size = Size(frontRect.width, frontRect.height),
                    cornerRadius = CornerRadius(frontCorner, frontCorner),
                )
                for (i in 0..2) {
                    val lx = frontRect.left + frontRect.width * (0.24f + i * 0.25f)
                    drawLine(
                        color = Color.Black.copy(alpha = 0.45f),
                        start = Offset(lx, frontRect.top + frontRect.height * 0.10f),
                        end = Offset(lx, frontRect.bottom - frontRect.height * 0.10f),
                        strokeWidth = (frontRect.width * 0.09f).coerceAtLeast(1.1f),
                        cap = StrokeCap.Round,
                    )
                }
            }
            IllustrationDesktopFront.FLAT_MINIMAL -> {
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(pal.highlight, pal.base),
                        startY = frontRect.top,
                        endY = frontRect.bottom,
                    ),
                    topLeft = Offset(frontRect.left, frontRect.top),
                    size = Size(frontRect.width, frontRect.height),
                    cornerRadius = CornerRadius(frontCorner, frontCorner),
                )
            }
        }
        // Subtle front power LED dot at top of front panel
        if (ledActive) {
            drawCircle(
                color = ledPrimary,
                radius = (frontRect.width * 0.11f).coerceIn(1.2f, 3.2f),
                center = Offset(frontRect.center.x, frontRect.top + frontRect.height * 0.08f),
            )
        }
    }

    // Outer chassis rim
    drawRoundRect(
        color = pal.rim,
        topLeft = Offset(l + 0.7f, t + 0.7f),
        size = Size(w - 1.4f, bodyH - 1.4f),
        cornerRadius = CornerRadius(r, r),
        style = Stroke(width = (min(w, bodyH) * 0.014f).coerceIn(0.9f, 1.8f)),
    )
}

private fun DrawScope.drawTowerInteriorComponents(
    sideRect: Rect,
    interior: IllustrationDesktopInterior,
    ledPrimary: Color,
    ledSecondary: Color,
    ledActive: Boolean,
    isSmoked: Boolean,
) {
    val alphaScale = if (isSmoked) 0.72f else 1f
    val l = sideRect.left
    val t = sideRect.top
    val w = sideRect.width
    val h = sideRect.height

    // PSU shroud at bottom
    val shroudH = h * 0.21f
    drawRoundRect(
        color = Color(0xFF1F242E).copy(alpha = alphaScale),
        topLeft = Offset(l + w * 0.04f, t + h - shroudH - h * 0.03f),
        size = Size(w * 0.92f, shroudH),
        cornerRadius = CornerRadius(2.5f, 2.5f),
    )

    // Motherboard backplate
    drawRoundRect(
        color = Color(0xFF1B202A).copy(alpha = alphaScale),
        topLeft = Offset(l + w * 0.08f, t + h * 0.08f),
        size = Size(w * 0.56f, h * 0.62f),
        cornerRadius = CornerRadius(3f, 3f),
    )

    // Horizontal GPU card + LED accent stripe
    val gpuTop = t + h * 0.52f
    val gpuH = h * 0.14f
    val gpuW = w * 0.68f
    drawRoundRect(
        color = Color(0xFF2B313D).copy(alpha = alphaScale),
        topLeft = Offset(l + w * 0.08f, gpuTop),
        size = Size(gpuW, gpuH),
        cornerRadius = CornerRadius(2.5f, 2.5f),
    )
    if (ledActive && (interior == IllustrationDesktopInterior.RGB_FANS_GPU || interior == IllustrationDesktopInterior.AIO_LIQUID)) {
        drawRoundRect(
            brush = Brush.horizontalGradient(
                colors = listOf(ledPrimary.copy(alpha = alphaScale), ledSecondary.copy(alpha = alphaScale)),
                startX = l + w * 0.14f,
                endX = l + w * 0.70f,
            ),
            topLeft = Offset(l + w * 0.14f, gpuTop + gpuH * 0.34f),
            size = Size(gpuW * 0.80f, (gpuH * 0.26f).coerceAtLeast(1.4f)),
            cornerRadius = CornerRadius(2f, 2f),
        )
    }

    // CPU Cooler / AIO block + RAM sticks
    val cpuCx = l + w * 0.34f
    val cpuCy = t + h * 0.30f
    val cpuR = (min(w, h) * 0.12f).coerceAtLeast(3f)
    if (interior == IllustrationDesktopInterior.AIO_LIQUID) {
        // Curved AIO tubes up to top radiator
        val tubePath = Path().apply {
            moveTo(cpuCx + cpuR * 0.5f, cpuCy - cpuR * 0.4f)
            cubicTo(cpuCx + w * 0.18f, t + h * 0.12f, cpuCx + w * 0.28f, t + h * 0.10f, l + w * 0.54f, t + h * 0.07f)
        }
        drawPath(
            path = tubePath,
            color = Color(0xFF334155).copy(alpha = alphaScale),
            style = Stroke(width = (w * 0.032f).coerceIn(1.2f, 3f), cap = StrokeCap.Round),
        )
        // Radiator bar at top
        drawRoundRect(
            color = Color(0xFF282E38).copy(alpha = alphaScale),
            topLeft = Offset(l + w * 0.14f, t + h * 0.04f),
            size = Size(w * 0.64f, h * 0.055f),
            cornerRadius = CornerRadius(2f, 2f),
        )
        // Circular AIO pump ring
        drawCircle(color = Color(0xFF0F131A), radius = cpuR, center = Offset(cpuCx, cpuCy))
        drawCircle(
            color = (if (ledActive) ledPrimary else Color(0xFF94A3B8)).copy(alpha = 0.92f * alphaScale),
            radius = cpuR * 0.78f,
            center = Offset(cpuCx, cpuCy),
            style = Stroke(width = (cpuR * 0.22f).coerceAtLeast(1.1f)),
        )
    } else {
        // Air cooler heatsink block
        drawRoundRect(
            color = Color(0xFF313845).copy(alpha = alphaScale),
            topLeft = Offset(cpuCx - cpuR, cpuCy - cpuR),
            size = Size(cpuR * 2f, cpuR * 2f),
            cornerRadius = CornerRadius(3f, 3f),
        )
    }

    // RAM sticks next to CPU
    val ramColor = when {
        interior == IllustrationDesktopInterior.RGB_FANS_GPU && ledActive -> ledSecondary.copy(alpha = 0.9f * alphaScale)
        interior == IllustrationDesktopInterior.WHITE_FANS -> Color(0xFFE2E8F0).copy(alpha = 0.85f * alphaScale)
        else -> Color(0xFF475569).copy(alpha = alphaScale)
    }
    for (rIdx in 0..1) {
        drawRoundRect(
            color = ramColor,
            topLeft = Offset(l + w * (0.50f + rIdx * 0.055f), t + h * 0.19f),
            size = Size((w * 0.032f).coerceAtLeast(1.2f), h * 0.21f),
            cornerRadius = CornerRadius(1f, 1f),
        )
    }

    // Intake / Exhaust Fans
    val fanRingColor = when (interior) {
        IllustrationDesktopInterior.MINIMAL_SILENT -> Color(0xFF475569).copy(alpha = 0.65f * alphaScale)
        IllustrationDesktopInterior.WHITE_FANS -> Color(0xFFF1F5F9).copy(alpha = 0.92f * alphaScale)
        IllustrationDesktopInterior.RGB_FANS_GPU,
        IllustrationDesktopInterior.AIO_LIQUID,
        -> (if (ledActive) ledPrimary else Color(0xFF94A3B8)).copy(alpha = 0.92f * alphaScale)
    }
    val fanR = (w * 0.088f).coerceAtLeast(2.4f)
    val fanX = l + w * 0.83f
    for (i in 0..2) {
        val fy = t + h * (0.20f + i * 0.23f)
        drawCircle(color = Color(0xFF1E2430), radius = fanR, center = Offset(fanX, fy))
        drawCircle(
            color = fanRingColor,
            radius = fanR * 0.84f,
            center = Offset(fanX, fy),
            style = Stroke(width = (fanR * 0.22f).coerceAtLeast(1f)),
        )
        drawCircle(color = fanRingColor.copy(alpha = 0.6f), radius = fanR * 0.24f, center = Offset(fanX, fy))
    }
}

// =====================================================================
// 3. MINI PC RENDERER
// =====================================================================
private fun DrawScope.drawMiniPcIllustration(preset: DeviceIllustrationPreset) {
    val pal = pcBodyPalette(preset.frameColor.frameArgb, preset.frameColor.frameHighlightArgb)
    val ledColor = Color(preset.pcLedColor.primaryArgb)
    val ledActive = preset.pcLedColor != IllustrationPcLedColor.NONE

    when (preset.miniPcPlacement) {
        IllustrationMiniPcPlacement.EGPU_DOCK_COMBO -> {
            // Non-overlapping side-by-side layout: Mini PC on left (44%), clear gap (10%), eGPU Dock on right (40%)
            val padX = size.width * 0.05f
            val availW = size.width - padX * 2f
            val miniW = availW * 0.44f
            val gap = availW * 0.10f
            val dockW = availW * 0.46f

            val miniH = min(size.height * 0.46f, miniW * 0.64f)
            val baseBottomY = size.height * 0.74f

            // Subtle OCuLink / USB4 cable connecting behind the gap
            val cableY = baseBottomY - miniH * 0.34f
            drawLine(
                color = Color(0xFF334155).copy(alpha = 0.75f),
                start = Offset(padX + miniW - 1f, cableY),
                end = Offset(padX + miniW + gap + 1f, cableY),
                strokeWidth = (size.height * 0.022f).coerceIn(1.5f, 3.2f),
                cap = StrokeCap.Round,
            )

            // Left: Mini PC chassis
            drawMiniPcUnit(
                rect = Rect(padX, baseBottomY - miniH, padX + miniW, baseBottomY),
                shape = preset.miniPcShape,
                finish = preset.miniPcFinish,
                pal = pal,
                ledColor = ledColor,
                ledActive = ledActive,
                isVertical = false,
            )

            // Right: External GPU Dock box (taller with visible dual cooling fans + LED bar)
            val dockLeft = padX + miniW + gap
            val dockH = min(size.height * 0.62f, dockW * 0.88f)
            val dockRect = Rect(dockLeft, baseBottomY - dockH, dockLeft + dockW, baseBottomY)
            drawEgpuDock(dockRect, pal, ledColor, ledActive)
        }

        IllustrationMiniPcPlacement.VERTICAL_STAND -> {
            val availH = size.height * 0.78f
            val bodyW = min(size.width * 0.40f, availH * 0.46f)
            val bodyH = availH * 0.86f
            val left = (size.width - bodyW) / 2f
            val top = (size.height - availH) / 2f
            // Stand cradle at bottom
            val standW = bodyW * 1.48f
            val standH = availH * 0.11f
            val standTop = top + bodyH - standH * 0.25f
            drawContactShadow(size.width / 2f, standTop + standH + standH * 0.3f, standW * 1.04f, standH * 0.65f)
            drawRoundRect(
                color = Color(0xFF1F242D),
                topLeft = Offset(size.width / 2f - standW / 2f, standTop),
                size = Size(standW, standH),
                cornerRadius = CornerRadius(standH * 0.5f, standH * 0.5f),
            )
            drawMiniPcUnit(
                rect = Rect(left, top, left + bodyW, top + bodyH),
                shape = preset.miniPcShape,
                finish = preset.miniPcFinish,
                pal = pal,
                ledColor = ledColor,
                ledActive = ledActive,
                isVertical = true,
            )
        }

        IllustrationMiniPcPlacement.HORIZONTAL -> {
            val (targetWFrac, aspect) = when (preset.miniPcShape) {
                IllustrationMiniPcShape.SQUARE_BOX -> 0.76f to 1.85f
                IllustrationMiniPcShape.ROUNDED_ALUMINUM -> 0.80f to 2.25f
                IllustrationMiniPcShape.TALL_CUBE -> 0.60f to 1.15f
                IllustrationMiniPcShape.ULTRA_SLIM -> 0.82f to 2.95f
            }
            val availW = size.width * targetWFrac
            val availH = size.height * 0.72f
            val w: Float
            val h: Float
            if (availW / availH > aspect) {
                h = availH
                w = h * aspect
            } else {
                w = availW
                h = w / aspect
            }
            val left = (size.width - w) / 2f
            val top = (size.height - h) / 2f + size.height * 0.03f
            drawMiniPcUnit(
                rect = Rect(left, top, left + w, top + h),
                shape = preset.miniPcShape,
                finish = preset.miniPcFinish,
                pal = pal,
                ledColor = ledColor,
                ledActive = ledActive,
                isVertical = false,
            )
        }
    }
}

private fun DrawScope.drawMiniPcUnit(
    rect: Rect,
    shape: IllustrationMiniPcShape,
    finish: IllustrationMiniPcFinish,
    pal: PcPalette,
    ledColor: Color,
    ledActive: Boolean,
    isVertical: Boolean,
) {
    val l = rect.left
    val t = rect.top
    val w = rect.width
    val h = rect.height
    val corner = when (shape) {
        IllustrationMiniPcShape.ROUNDED_ALUMINUM -> min(w, h) * 0.28f
        IllustrationMiniPcShape.ULTRA_SLIM -> min(w, h) * 0.22f
        IllustrationMiniPcShape.TALL_CUBE -> min(w, h) * 0.14f
        IllustrationMiniPcShape.SQUARE_BOX -> min(w, h) * 0.16f
    }

    if (!isVertical) {
        // Contact shadow + subtle bottom rubber base pad
        drawContactShadow(l + w / 2f, t + h + h * 0.08f, w * 0.94f, (h * 0.14f).coerceAtLeast(3.5f))
        val padW = w * 0.78f
        val padH = (h * 0.09f).coerceAtLeast(2f)
        drawRoundRect(
            color = Color(0xFF14171D),
            topLeft = Offset(l + (w - padW) / 2f, t + h - padH * 0.35f),
            size = Size(padW, padH),
            cornerRadius = CornerRadius(padH / 2f, padH / 2f),
        )
    }

    // Subtle 3D top bevel lid (for horizontal perspective depth)
    if (!isVertical) {
        val topPlateH = h * 0.24f
        val topPath = Path().apply {
            moveTo(l + w * 0.06f, t)
            lineTo(l + w * 0.94f, t)
            lineTo(l + w, t + topPlateH)
            lineTo(l, t + topPlateH)
            close()
        }
        drawPath(
            path = topPath,
            color = if (finish == IllustrationMiniPcFinish.TWO_TONE) {
                Color(0xFF282E38)
            } else {
                pal.highlight
            },
        )
        // Top mesh vent slits
        if (finish == IllustrationMiniPcFinish.TOP_MESH_SLIT) {
            val vents = 6
            val vGap = (w * 0.64f) / vents
            for (i in 0 until vents) {
                val vx = l + w * 0.18f + i * vGap
                drawLine(
                    color = Color.Black.copy(alpha = 0.28f),
                    start = Offset(vx, t + topPlateH * 0.30f),
                    end = Offset(vx + vGap * 0.55f, t + topPlateH * 0.72f),
                    strokeWidth = 1.2f,
                    cap = StrokeCap.Round,
                )
            }
        }
    }

    // Main front chassis face
    val faceTop = if (isVertical) t else t + h * 0.18f
    val faceH = if (isVertical) h else h * 0.82f
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(pal.highlight, pal.base, pal.shadow),
            start = Offset(l, faceTop),
            end = Offset(l + w, faceTop + faceH),
        ),
        topLeft = Offset(l, faceTop),
        size = Size(w, faceH),
        cornerRadius = CornerRadius(corner, corner),
    )

    // Carbon diagonal accent band or side vent grill
    when (finish) {
        IllustrationMiniPcFinish.CARBON_ACCENT -> {
            drawRoundRect(
                color = Color(0xFF171A21).copy(alpha = 0.82f),
                topLeft = Offset(l + w * 0.06f, faceTop + faceH * 0.14f),
                size = Size(w * 0.88f, faceH * 0.24f),
                cornerRadius = CornerRadius(3f, 3f),
            )
        }
        IllustrationMiniPcFinish.SIDE_VENT_GRILL -> {
            val grillW = w * 0.14f
            for (i in 0..3) {
                val gy = faceTop + faceH * (0.24f + i * 0.16f)
                drawLine(
                    color = Color.Black.copy(alpha = 0.42f),
                    start = Offset(l + w * 0.07f, gy),
                    end = Offset(l + w * 0.07f + grillW, gy),
                    strokeWidth = (faceH * 0.055f).coerceIn(1f, 2.2f),
                    cap = StrokeCap.Round,
                )
            }
        }
        IllustrationMiniPcFinish.TWO_TONE -> {
            drawRoundRect(
                color = pal.shadow.copy(alpha = 0.68f),
                topLeft = Offset(l + w * 0.03f, faceTop + faceH * 0.55f),
                size = Size(w * 0.94f, faceH * 0.42f),
                cornerRadius = CornerRadius(corner * 0.7f, corner * 0.7f),
            )
        }
        else -> Unit
    }

    // Crisp Front I/O Ports (USB-A, USB-C, 3.5mm audio, Power button + LED)
    val portDark = Color(0xFF0E1117)
    val portCenterY = faceTop + faceH * 0.54f
    if (!isVertical) {
        val portH = (faceH * 0.16f).coerceIn(2f, 6.5f)
        // 2x USB-A rectangular ports
        val usbAW = (w * 0.095f).coerceAtLeast(3.5f)
        drawRoundRect(
            color = portDark,
            topLeft = Offset(l + w * 0.26f, portCenterY - portH / 2f),
            size = Size(usbAW, portH),
            cornerRadius = CornerRadius(1.2f, 1.2f),
        )
        drawRoundRect(
            color = Color(0xFF2563EB).copy(alpha = 0.75f),
            topLeft = Offset(l + w * 0.27f, portCenterY - portH * 0.22f),
            size = Size(usbAW * 0.8f, portH * 0.44f),
            cornerRadius = CornerRadius(0.8f, 0.8f),
        )
        drawRoundRect(
            color = portDark,
            topLeft = Offset(l + w * 0.39f, portCenterY - portH / 2f),
            size = Size(usbAW, portH),
            cornerRadius = CornerRadius(1.2f, 1.2f),
        )
        // USB-C / USB4 pill port
        val usbCW = (w * 0.078f).coerceAtLeast(3f)
        val usbCH = (portH * 0.72f).coerceAtLeast(1.8f)
        drawRoundRect(
            color = portDark,
            topLeft = Offset(l + w * 0.53f, portCenterY - usbCH / 2f),
            size = Size(usbCW, usbCH),
            cornerRadius = CornerRadius(usbCH / 2f, usbCH / 2f),
        )
        // 3.5mm audio jack circle
        drawCircle(
            color = portDark,
            radius = (portH * 0.42f).coerceAtLeast(1.2f),
            center = Offset(l + w * 0.67f, portCenterY),
        )
        // Power button + status LED
        val pwrR = (portH * 0.68f).coerceIn(2f, 5.2f)
        val pwrX = l + w * 0.82f
        drawCircle(
            color = if (pal.isLight) Color(0xFF2C313A) else Color(0xFF15181E),
            radius = pwrR,
            center = Offset(pwrX, portCenterY),
        )
        if (ledActive) {
            drawCircle(
                color = ledColor,
                radius = pwrR * 0.46f,
                center = Offset(pwrX, portCenterY),
            )
        }
    } else {
        // Vertical stand front I/O column
        val cx = l + w / 2f
        val pwrR = (w * 0.12f).coerceIn(2.2f, 5.5f)
        drawCircle(color = portDark, radius = pwrR, center = Offset(cx, faceTop + faceH * 0.22f))
        if (ledActive) {
            drawCircle(color = ledColor, radius = pwrR * 0.48f, center = Offset(cx, faceTop + faceH * 0.22f))
        }
        val slotW = w * 0.34f
        val slotH = (faceH * 0.045f).coerceIn(2f, 4.5f)
        drawRoundRect(
            color = portDark,
            topLeft = Offset(cx - slotW / 2f, faceTop + faceH * 0.42f),
            size = Size(slotW, slotH),
            cornerRadius = CornerRadius(slotH / 2f, slotH / 2f),
        )
        drawRoundRect(
            color = portDark,
            topLeft = Offset(cx - slotW / 2f, faceTop + faceH * 0.54f),
            size = Size(slotW, slotH),
            cornerRadius = CornerRadius(1.2f, 1.2f),
        )
        drawCircle(color = portDark, radius = (slotH * 0.6f).coerceAtLeast(1.3f), center = Offset(cx, faceTop + faceH * 0.68f))
    }

    // Crisp chassis rim
    drawRoundRect(
        color = pal.rim,
        topLeft = Offset(l + 0.7f, faceTop + 0.7f),
        size = Size(w - 1.4f, faceH - 1.4f),
        cornerRadius = CornerRadius(corner, corner),
        style = Stroke(width = (min(w, h) * 0.016f).coerceIn(0.9f, 1.8f)),
    )
}

private fun DrawScope.drawEgpuDock(
    rect: Rect,
    pal: PcPalette,
    ledColor: Color,
    ledActive: Boolean,
) {
    val l = rect.left
    val t = rect.top
    val w = rect.width
    val h = rect.height
    val r = (min(w, h) * 0.10f).coerceIn(3f, 8f)

    drawContactShadow(l + w / 2f, t + h + h * 0.06f, w * 0.94f, (h * 0.11f).coerceAtLeast(3.5f))

    // Dock enclosure
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFF2E3440), Color(0xFF1D222B), Color(0xFF13161D)),
            start = Offset(l, t),
            end = Offset(l + w, t + h),
        ),
        topLeft = Offset(l, t),
        size = Size(w, h),
        cornerRadius = CornerRadius(r, r),
    )

    // Side mesh grille window + dual GPU fan silhouettes
    val winPad = w * 0.09f
    val winRect = Rect(l + winPad, t + h * 0.16f, l + w - winPad, t + h * 0.76f)
    drawRoundRect(
        color = Color(0xFF0E1117),
        topLeft = Offset(winRect.left, winRect.top),
        size = Size(winRect.width, winRect.height),
        cornerRadius = CornerRadius(r * 0.55f, r * 0.55f),
    )
    val fanR = min(winRect.width * 0.21f, winRect.height * 0.36f).coerceAtLeast(3f)
    val fanY = winRect.center.y
    val leftFanX = winRect.left + winRect.width * 0.30f
    val rightFanX = winRect.left + winRect.width * 0.70f
    for (fx in listOf(leftFanX, rightFanX)) {
        drawCircle(color = Color(0xFF202632), radius = fanR, center = Offset(fx, fanY))
        drawCircle(
            color = (if (ledActive) ledColor else Color(0xFF64748B)).copy(alpha = 0.82f),
            radius = fanR * 0.82f,
            center = Offset(fx, fanY),
            style = Stroke(width = (fanR * 0.18f).coerceAtLeast(1f)),
        )
        // 3 clean blades
        for (b in 0..2) {
            val angle = b * 2.094f
            drawLine(
                color = Color(0xFF475569),
                start = Offset(fx, fanY),
                end = Offset(fx + cos(angle) * fanR * 0.62f, fanY + sin(angle) * fanR * 0.62f),
                strokeWidth = (fanR * 0.18f).coerceAtLeast(1f),
                cap = StrokeCap.Round,
            )
        }
    }

    // Bottom horizontal LED accent bar
    if (ledActive) {
        drawRoundRect(
            color = ledColor.copy(alpha = 0.90f),
            topLeft = Offset(l + w * 0.16f, t + h * 0.84f),
            size = Size(w * 0.68f, (h * 0.045f).coerceAtLeast(1.8f)),
            cornerRadius = CornerRadius(2f, 2f),
        )
    }

    drawRoundRect(
        color = pal.rim,
        topLeft = Offset(l + 0.7f, t + 0.7f),
        size = Size(w - 1.4f, h - 1.4f),
        cornerRadius = CornerRadius(r, r),
        style = Stroke(width = 1.2f),
    )
}
