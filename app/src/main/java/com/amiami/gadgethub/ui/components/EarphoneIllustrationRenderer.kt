package com.amiami.gadgethub.ui.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import com.amiami.gadgethub.data.DeviceIllustrationPreset
import com.amiami.gadgethub.data.IllustrationAudioFinish
import com.amiami.gadgethub.data.IllustrationAudioForm
import com.amiami.gadgethub.data.IllustrationAudioLayout
import com.amiami.gadgethub.data.IllustrationAudioTip
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * High-craft pure Compose Canvas vector renderer for all 5 earphone/headphone forms,
 * 3 TWS layouts, 2 ear-tip types, and 3 surface finishes (Matte / Glossy / Skeleton).
 *
 * Design guarantees:
 * - Clean transparent background with only subtle grounded contact shadows (no radial halo blur).
 * - Zero overlap between buds and charging case in BUDS_AND_CASE layouts.
 * - Strict mirror symmetry on L/R earbuds, open-ear cuffs, headphones, and wired IEMs.
 * - Ergonomic monitor shell + memory wire + Y-splitter + gold-plated plug for wired IEMs.
 */
internal fun DrawScope.drawEarphonePresetIllustration(
    preset: DeviceIllustrationPreset,
) {
    val minSide = min(size.width, size.height)
    if (minSide <= 2f) return

    val base = Color(preset.frameColor.frameArgb)
    val hi = Color(preset.frameColor.frameHighlightArgb)
    val shadow = lerp(base, Color.Black, 0.28f)
    val isLight = base.luminance() > 0.56f
    val outline = if (isLight) Color.Black.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.24f)
    val rimHi = if (isLight) Color.White.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.30f)
    val accent = Color(preset.frameColor.accentOrbArgb)
    val darkDetail = if (isLight) Color(0xFF282D36) else Color(0xFF0E1015)
    val tipBase = if (isLight) Color(0xFFD9DEE8) else Color(0xFF2E3440)
    val tipShadow = if (isLight) Color(0xFFB5BECC) else Color(0xFF1A1E26)
    val finish = preset.audioFinish
    val hasCanalTip = preset.audioTip == IllustrationAudioTip.CANAL
    val effectiveLayout = if (preset.audioForm.supportsCaseLayout) {
        preset.audioLayout
    } else {
        IllustrationAudioLayout.BUDS_ONLY
    }

    val cx = size.width / 2f
    val cy = size.height / 2f
    val unit = minSide * 0.92f
    val palette = AudioDrawPalette(
        base = base,
        hi = hi,
        shadow = shadow,
        outline = outline,
        rimHi = rimHi,
        accent = accent,
        darkDetail = darkDetail,
        tipBase = tipBase,
        tipShadow = tipShadow,
        isLight = isLight,
        finish = finish,
    )

    when (preset.audioForm) {
        IllustrationAudioForm.TWS_STICK -> drawTwsStick(cx, cy, unit, effectiveLayout, hasCanalTip, palette)
        IllustrationAudioForm.TWS_BEAN -> drawTwsBean(cx, cy, unit, effectiveLayout, hasCanalTip, palette)
        IllustrationAudioForm.OVER_EAR_HEADPHONE -> drawOverEarHeadphone(cx, cy, unit, palette)
        IllustrationAudioForm.OPEN_EAR_CUFF -> drawOpenEarCuff(cx, cy, unit, effectiveLayout, palette)
        IllustrationAudioForm.WIRED_IEM -> drawWiredIem(cx, cy, unit, hasCanalTip, palette)
    }
}

private data class AudioDrawPalette(
    val base: Color,
    val hi: Color,
    val shadow: Color,
    val outline: Color,
    val rimHi: Color,
    val accent: Color,
    val darkDetail: Color,
    val tipBase: Color,
    val tipShadow: Color,
    val isLight: Boolean,
    val finish: IllustrationAudioFinish,
)

private fun audioSurfaceBrush(
    topLeft: Offset,
    bottomRight: Offset,
    p: AudioDrawPalette,
): Brush = when (p.finish) {
    IllustrationAudioFinish.MATTE -> Brush.linearGradient(
        colors = listOf(lerp(p.hi, p.base, 0.25f), p.base, p.shadow),
        start = topLeft,
        end = bottomRight,
    )
    IllustrationAudioFinish.GLOSSY -> Brush.linearGradient(
        colors = listOf(Color.White.copy(alpha = 0.85f), p.hi, p.base, p.shadow),
        start = topLeft,
        end = bottomRight,
    )
    IllustrationAudioFinish.SKELETON -> Brush.linearGradient(
        colors = listOf(p.hi.copy(alpha = 0.42f), p.base.copy(alpha = 0.28f), p.shadow.copy(alpha = 0.48f)),
        start = topLeft,
        end = bottomRight,
    )
}

private fun DrawScope.drawContactShadow(
    cx: Float,
    cy: Float,
    w: Float,
    h: Float,
) {
    drawOval(
        color = Color.Black.copy(alpha = 0.14f),
        topLeft = Offset(cx - w / 2f, cy - h / 2f),
        size = Size(w, h),
    )
}

private fun DrawScope.drawChargingCase(
    left: Float,
    top: Float,
    w: Float,
    h: Float,
    p: AudioDrawPalette,
    pebbleRatio: Float = 0.30f,
) {
    val radius = min(w, h) * pebbleRatio
    val sw = (min(w, h) * 0.028f).coerceIn(1f, 2.4f)

    // Subtle grounded contact shadow beneath case
    drawContactShadow(
        cx = left + w / 2f,
        cy = top + h + h * 0.04f,
        w = w * 0.76f,
        h = (h * 0.10f).coerceAtLeast(2.5f),
    )

    // Outer shell
    drawRoundRect(
        brush = audioSurfaceBrush(Offset(left, top), Offset(left + w, top + h), p),
        topLeft = Offset(left, top),
        size = Size(w, h),
        cornerRadius = CornerRadius(radius, radius),
    )

    // Skeleton internal wireless coil + battery cell
    if (p.finish == IllustrationAudioFinish.SKELETON) {
        drawRoundRect(
            color = p.darkDetail.copy(alpha = 0.34f),
            topLeft = Offset(left + w * 0.17f, top + h * 0.42f),
            size = Size(w * 0.66f, h * 0.44f),
            cornerRadius = CornerRadius(radius * 0.36f, radius * 0.36f),
        )
        drawCircle(
            color = p.accent.copy(alpha = 0.52f),
            radius = min(w, h) * 0.13f,
            center = Offset(left + w * 0.50f, top + h * 0.64f),
            style = Stroke(width = sw * 1.15f),
        )
    }

    // Top inner specular highlight along lid crest
    drawRoundRect(
        color = p.rimHi.copy(alpha = if (p.finish == IllustrationAudioFinish.GLOSSY) 0.50f else 0.24f),
        topLeft = Offset(left + w * 0.14f, top + h * 0.08f),
        size = Size(w * 0.46f, h * 0.10f),
        cornerRadius = CornerRadius(h * 0.05f, h * 0.05f),
    )

    // Recessed lid seam
    val seamY = top + h * 0.34f
    drawLine(
        color = p.darkDetail.copy(alpha = 0.28f),
        start = Offset(left + sw * 1.1f, seamY),
        end = Offset(left + w - sw * 1.1f, seamY),
        strokeWidth = sw * 0.95f,
    )
    drawLine(
        color = p.rimHi.copy(alpha = 0.28f),
        start = Offset(left + sw * 1.4f, seamY + sw * 0.95f),
        end = Offset(left + w - sw * 1.4f, seamY + sw * 0.95f),
        strokeWidth = sw * 0.65f,
    )

    // Subtle thumb-notch pill at center of seam
    val notchW = w * 0.24f
    val notchH = (h * 0.055f).coerceAtLeast(1.8f)
    drawRoundRect(
        color = p.darkDetail.copy(alpha = 0.22f),
        topLeft = Offset(left + (w - notchW) / 2f, seamY - notchH * 0.45f),
        size = Size(notchW, notchH),
        cornerRadius = CornerRadius(notchH / 2f, notchH / 2f),
    )

    // Status LED dot
    drawCircle(
        color = Color(0xFF34D399),
        radius = (min(w, h) * 0.030f).coerceIn(1.2f, 3.2f),
        center = Offset(left + w * 0.50f, top + h * 0.54f),
    )

    // Crisp rim outline
    drawRoundRect(
        color = p.outline,
        topLeft = Offset(left, top),
        size = Size(w, h),
        cornerRadius = CornerRadius(radius, radius),
        style = Stroke(width = sw),
    )
}

private fun DrawScope.drawTwsStick(
    cx: Float,
    cy: Float,
    unit: Float,
    layout: IllustrationAudioLayout,
    hasCanalTip: Boolean,
    p: AudioDrawPalette,
) {
    val showCase = layout != IllustrationAudioLayout.BUDS_ONLY
    val showBuds = layout != IllustrationAudioLayout.CASE_ONLY

    if (showBuds) {
        val budScale = if (showCase) 0.72f else 1.06f
        val budCenterY = if (showCase) cy - unit * 0.21f else cy - unit * 0.02f
        val budHalfGap = unit * if (showCase) 0.20f else 0.22f

        // Strictly symmetric L (-1f) & R (+1f) stick buds with generous separation
        listOf(-1f, 1f).forEach { dir ->
            val bx = cx + dir * budHalfGap
            withTransform({
                rotate(degrees = dir * 8f, pivot = Offset(bx, budCenterY))
            }) {
                drawSingleStickBud(
                    bx = bx,
                    by = budCenterY,
                    scale = unit * budScale,
                    dir = dir,
                    hasCanalTip = hasCanalTip,
                    p = p,
                )
            }
        }
    }

    if (showCase) {
        val caseW = if (showBuds) unit * 0.56f else unit * 0.72f
        val caseH = if (showBuds) unit * 0.37f else unit * 0.62f
        val caseTop = if (showBuds) cy + unit * 0.09f else cy - caseH / 2f
        drawChargingCase(
            left = cx - caseW / 2f,
            top = caseTop,
            w = caseW,
            h = caseH,
            p = p,
            pebbleRatio = if (showBuds) 0.34f else 0.30f,
        )
    }
}

private fun DrawScope.drawSingleStickBud(
    bx: Float,
    by: Float,
    scale: Float,
    dir: Float,
    hasCanalTip: Boolean,
    p: AudioDrawPalette,
) {
    val sw = (scale * 0.020f).coerceIn(0.9f, 2.2f)
    val headR = scale * 0.125f
    val headY = by - scale * 0.135f
    val stemW = scale * 0.078f
    val stemH = scale * 0.34f
    val stemTop = headY + headR * 0.35f
    val stemLeft = bx - stemW / 2f

    // Silicone ear-tip + angled acoustic nozzle (drawn behind head for depth)
    if (hasCanalTip) {
        val nozzleX = bx - dir * headR * 0.92f
        val tipW = headR * 0.88f
        val tipH = headR * 1.24f
        val tipLeft = if (dir > 0f) nozzleX - tipW * 0.78f else nozzleX - tipW * 0.22f
        val tipTop = headY - tipH / 2f
        drawOval(
            brush = Brush.linearGradient(
                colors = listOf(p.tipBase, p.tipShadow),
                start = Offset(tipLeft, tipTop),
                end = Offset(tipLeft + tipW, tipTop + tipH),
            ),
            topLeft = Offset(tipLeft, tipTop),
            size = Size(tipW, tipH),
        )
        drawOval(
            color = p.outline.copy(alpha = 0.65f),
            topLeft = Offset(tipLeft, tipTop),
            size = Size(tipW, tipH),
            style = Stroke(width = sw * 0.8f),
        )
    }

    // Tapered stem body
    drawRoundRect(
        brush = audioSurfaceBrush(
            Offset(stemLeft, stemTop),
            Offset(stemLeft + stemW, stemTop + stemH),
            p,
        ),
        topLeft = Offset(stemLeft, stemTop),
        size = Size(stemW, stemH),
        cornerRadius = CornerRadius(stemW * 0.48f, stemW * 0.48f),
    )

    // Metallic charging contact band at stem bottom
    val capH = stemW * 0.44f
    drawRoundRect(
        color = Color(0xFFB8C0CC).copy(alpha = 0.85f),
        topLeft = Offset(stemLeft + sw * 0.5f, stemTop + stemH - capH),
        size = Size(stemW - sw, capH),
        cornerRadius = CornerRadius(capH / 2f, capH / 2f),
    )

    // Skeleton internal stem circuit + L/R indicator dot
    if (p.finish == IllustrationAudioFinish.SKELETON) {
        drawLine(
            color = p.darkDetail.copy(alpha = 0.52f),
            start = Offset(bx, stemTop + stemH * 0.16f),
            end = Offset(bx, stemTop + stemH * 0.76f),
            strokeWidth = stemW * 0.24f,
            cap = StrokeCap.Round,
        )
        drawCircle(
            color = if (dir > 0f) Color(0xFFE53935) else Color(0xFFF3F4F6),
            radius = stemW * 0.20f,
            center = Offset(bx, stemTop + stemH * 0.24f),
        )
    } else {
        // Subtle force-sensor groove on stem
        drawLine(
            color = p.rimHi.copy(alpha = 0.48f),
            start = Offset(bx - stemW * 0.16f, stemTop + stemH * 0.22f),
            end = Offset(bx - stemW * 0.16f, stemTop + stemH * 0.66f),
            strokeWidth = sw * 0.7f,
            cap = StrokeCap.Round,
        )
    }

    drawRoundRect(
        color = p.outline,
        topLeft = Offset(stemLeft, stemTop),
        size = Size(stemW, stemH),
        cornerRadius = CornerRadius(stemW * 0.48f, stemW * 0.48f),
        style = Stroke(width = sw),
    )

    // Sculpted acoustic head chamber
    val headW = headR * 2.28f
    val headH = headR * 1.92f
    val headLeft = bx - headW / 2f - dir * headR * 0.18f
    val headTop = headY - headH / 2f
    drawOval(
        brush = audioSurfaceBrush(
            Offset(headLeft, headTop),
            Offset(headLeft + headW, headTop + headH),
            p,
        ),
        topLeft = Offset(headLeft, headTop),
        size = Size(headW, headH),
    )

    // Dark acoustic vent grille
    val ventW = headR * 0.54f
    val ventH = headR * 0.30f
    drawRoundRect(
        color = p.darkDetail.copy(alpha = 0.78f),
        topLeft = Offset(headLeft + headW * 0.5f - ventW / 2f + dir * headR * 0.14f, headY - ventH / 2f),
        size = Size(ventW, ventH),
        cornerRadius = CornerRadius(ventH / 2f, ventH / 2f),
    )

    // Glossy specular dot on bud head
    if (p.finish == IllustrationAudioFinish.GLOSSY) {
        drawOval(
            color = Color.White.copy(alpha = 0.52f),
            topLeft = Offset(headLeft + headW * 0.22f, headTop + headH * 0.16f),
            size = Size(headW * 0.28f, headH * 0.18f),
        )
    }

    drawOval(
        color = p.outline,
        topLeft = Offset(headLeft, headTop),
        size = Size(headW, headH),
        style = Stroke(width = sw),
    )
}

private fun DrawScope.drawTwsBean(
    cx: Float,
    cy: Float,
    unit: Float,
    layout: IllustrationAudioLayout,
    hasCanalTip: Boolean,
    p: AudioDrawPalette,
) {
    val showCase = layout != IllustrationAudioLayout.BUDS_ONLY
    val showBuds = layout != IllustrationAudioLayout.CASE_ONLY

    if (showBuds) {
        val scale = if (showCase) 0.78f else 1.12f
        val budY = if (showCase) cy - unit * 0.21f else cy - unit * 0.02f
        val halfGap = unit * if (showCase) 0.21f else 0.23f
        val bw = unit * 0.30f * scale
        val bh = unit * 0.24f * scale
        val sw = (unit * 0.018f).coerceIn(0.9f, 2.3f)

        listOf(-1f, 1f).forEach { dir ->
            val bx = cx + dir * halfGap
            withTransform({
                rotate(degrees = dir * -14f, pivot = Offset(bx, budY))
            }) {
                // Silicone ear-tip tucked behind inner edge
                if (hasCanalTip) {
                    val tipR = bh * 0.36f
                    val tipX = bx - dir * bw * 0.42f
                    val tipY = budY + bh * 0.24f
                    drawCircle(
                        brush = Brush.linearGradient(
                            colors = listOf(p.tipBase, p.tipShadow),
                            start = Offset(tipX - tipR, tipY - tipR),
                            end = Offset(tipX + tipR, tipY + tipR),
                        ),
                        radius = tipR,
                        center = Offset(tipX, tipY),
                    )
                    drawCircle(
                        color = p.outline.copy(alpha = 0.65f),
                        radius = tipR,
                        center = Offset(tipX, tipY),
                        style = Stroke(width = sw * 0.75f),
                    )
                }

                // Ergonomic bean shell
                val left = bx - bw / 2f
                val top = budY - bh / 2f
                drawRoundRect(
                    brush = audioSurfaceBrush(Offset(left, top), Offset(left + bw, top + bh), p),
                    topLeft = Offset(left, top),
                    size = Size(bw, bh),
                    cornerRadius = CornerRadius(bh * 0.50f, bh * 0.50f),
                )

                // Outer capacitive touch medallion + metallic ring
                val touchR = bh * 0.30f
                val touchX = bx + dir * bw * 0.10f
                drawCircle(
                    color = if (p.finish == IllustrationAudioFinish.SKELETON) {
                        p.accent.copy(alpha = 0.68f)
                    } else {
                        p.rimHi.copy(alpha = 0.44f)
                    },
                    radius = touchR,
                    center = Offset(touchX, budY),
                    style = Stroke(width = sw * 1.1f),
                )

                // Tiny mic port
                drawCircle(
                    color = p.darkDetail.copy(alpha = 0.72f),
                    radius = (bh * 0.065f).coerceAtLeast(1.1f),
                    center = Offset(bx - dir * bw * 0.22f, budY - bh * 0.14f),
                )

                drawRoundRect(
                    color = p.outline,
                    topLeft = Offset(left, top),
                    size = Size(bw, bh),
                    cornerRadius = CornerRadius(bh * 0.50f, bh * 0.50f),
                    style = Stroke(width = sw),
                )
            }
        }
    }

    if (showCase) {
        val cw = if (showBuds) unit * 0.58f else unit * 0.76f
        val ch = if (showBuds) unit * 0.36f else unit * 0.52f
        val ct = if (showBuds) cy + unit * 0.08f else cy - ch / 2f
        drawChargingCase(cx - cw / 2f, ct, cw, ch, p, pebbleRatio = 0.36f)
    }
}

private fun DrawScope.drawOverEarHeadphone(
    cx: Float,
    cy: Float,
    unit: Float,
    p: AudioDrawPalette,
) {
    val sw = (unit * 0.018f).coerceIn(1f, 2.4f)
    val bandR = unit * 0.35f
    val bandThickness = unit * 0.072f
    val archCenterY = cy - unit * 0.02f

    // Grounded contact shadows below left & right cups
    drawContactShadow(cx - bandR * 0.84f, cy + unit * 0.40f, unit * 0.24f, unit * 0.055f)
    drawContactShadow(cx + bandR * 0.84f, cy + unit * 0.40f, unit * 0.24f, unit * 0.055f)

    // Inner cushioned headband padding (slightly smaller radius)
    drawArc(
        color = p.darkDetail.copy(alpha = 0.82f),
        startAngle = 200f,
        sweepAngle = 140f,
        useCenter = false,
        topLeft = Offset(cx - bandR * 0.90f, archCenterY - bandR * 0.96f),
        size = Size(bandR * 1.80f, bandR * 1.80f),
        style = Stroke(width = bandThickness * 0.58f, cap = StrokeCap.Round),
    )

    // Outer sculpted headband arch
    drawArc(
        brush = audioSurfaceBrush(
            Offset(cx - bandR, archCenterY - bandR),
            Offset(cx + bandR, archCenterY),
            p,
        ),
        startAngle = 186f,
        sweepAngle = 168f,
        useCenter = false,
        topLeft = Offset(cx - bandR, archCenterY - bandR * 1.04f),
        size = Size(bandR * 2f, bandR * 2.02f),
        style = Stroke(width = bandThickness, cap = StrokeCap.Round),
    )

    // Specular rim highlight along top of headband
    drawArc(
        color = p.rimHi.copy(alpha = 0.42f),
        startAngle = 212f,
        sweepAngle = 116f,
        useCenter = false,
        topLeft = Offset(cx - bandR, archCenterY - bandR * 1.07f),
        size = Size(bandR * 2f, bandR * 2.02f),
        style = Stroke(width = sw * 0.9f, cap = StrokeCap.Round),
    )

    val cupW = unit * 0.20f
    val cupH = unit * 0.36f
    val padW = unit * 0.095f
    val cupTop = cy - unit * 0.01f

    listOf(-1f, 1f).forEach { dir ->
        val cupCx = cx + dir * bandR * 0.84f
        val cupCy = cupTop + cupH / 2f

        // Brushed-metal slider arm + yoke
        val armStart = Offset(cx + dir * bandR * 0.96f, archCenterY - unit * 0.06f)
        val armEnd = Offset(cupCx + dir * cupW * 0.08f, cupTop + cupH * 0.14f)
        drawLine(
            color = lerp(p.hi, Color(0xFFB8C0CC), 0.45f),
            start = armStart,
            end = armEnd,
            strokeWidth = (unit * 0.032f).coerceIn(1.6f, 4.8f),
            cap = StrokeCap.Round,
        )

        withTransform({
            rotate(degrees = dir * -7f, pivot = Offset(cupCx, cupCy))
        }) {
            val cupLeft = cupCx - cupW / 2f

            // Plush inner ear cushion pad (facing center)
            val padLeft = if (dir < 0f) cupLeft + cupW * 0.56f else cupLeft - padW + cupW * 0.44f
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(lerp(p.darkDetail, Color.Gray, 0.22f), p.darkDetail),
                    start = Offset(padLeft, cupTop),
                    end = Offset(padLeft + padW, cupTop + cupH),
                ),
                topLeft = Offset(padLeft, cupTop + cupH * 0.04f),
                size = Size(padW, cupH * 0.92f),
                cornerRadius = CornerRadius(padW * 0.5f, padW * 0.5f),
            )

            // Outer dimensional earcup shell
            drawRoundRect(
                brush = audioSurfaceBrush(
                    Offset(cupLeft, cupTop),
                    Offset(cupLeft + cupW, cupTop + cupH),
                    p,
                ),
                topLeft = Offset(cupLeft, cupTop),
                size = Size(cupW, cupH),
                cornerRadius = CornerRadius(cupW * 0.48f, cupW * 0.48f),
            )

            // Recessed accent detail or transparent driver cone
            if (p.finish == IllustrationAudioFinish.SKELETON) {
                drawCircle(
                    color = p.accent.copy(alpha = 0.65f),
                    radius = cupW * 0.28f,
                    center = Offset(cupCx, cupCy),
                    style = Stroke(width = sw * 1.15f),
                )
            } else {
                drawLine(
                    color = p.rimHi.copy(alpha = 0.45f),
                    start = Offset(cupCx + dir * cupW * 0.14f, cupTop + cupH * 0.22f),
                    end = Offset(cupCx + dir * cupW * 0.14f, cupTop + cupH * 0.76f),
                    strokeWidth = sw * 0.9f,
                    cap = StrokeCap.Round,
                )
            }

            drawRoundRect(
                color = p.outline,
                topLeft = Offset(cupLeft, cupTop),
                size = Size(cupW, cupH),
                cornerRadius = CornerRadius(cupW * 0.48f, cupW * 0.48f),
                style = Stroke(width = sw),
            )
        }
    }
}

private fun DrawScope.drawOpenEarCuff(
    cx: Float,
    cy: Float,
    unit: Float,
    layout: IllustrationAudioLayout,
    p: AudioDrawPalette,
) {
    val showCase = layout != IllustrationAudioLayout.BUDS_ONLY
    val showBuds = layout != IllustrationAudioLayout.CASE_ONLY

    if (showBuds) {
        val scale = if (showCase) 0.78f else 1.08f
        val cuffY = if (showCase) cy - unit * 0.21f else cy - unit * 0.02f
        val halfGap = unit * if (showCase) 0.22f else 0.24f
        val r = unit * 0.14f * scale
        val bridgeStroke = (unit * 0.042f * scale).coerceIn(2.0f, 7.0f)
        val sw = (unit * 0.017f).coerceIn(0.9f, 2.2f)

        // Mathematically exact mirror symmetry:
        // Left cuff (dir = -1): C-bridge bows LEFT (startAngle = 110°, sweep = 140° -> 110°..250°)
        // Right cuff (dir = +1): C-bridge bows RIGHT (startAngle = -70°, sweep = 140° -> -70°..+70°)
        listOf(-1f, 1f).forEach { dir ->
            val bx = cx + dir * halfGap
            val startAngle = if (dir < 0f) 110f else -70f
            val sweepAngle = 140f

            // Tapered C-bridge outer outline + metallic core
            drawArc(
                color = p.outline,
                startAngle = startAngle,
                sweepAngle = sweepAngle,
                useCenter = false,
                topLeft = Offset(bx - r, cuffY - r),
                size = Size(r * 2f, r * 2f),
                style = Stroke(width = bridgeStroke + sw * 1.4f, cap = StrokeCap.Round),
            )
            drawArc(
                brush = audioSurfaceBrush(
                    Offset(bx - r, cuffY - r),
                    Offset(bx + r, cuffY + r),
                    p,
                ),
                startAngle = startAngle,
                sweepAngle = sweepAngle,
                useCenter = false,
                topLeft = Offset(bx - r, cuffY - r),
                size = Size(r * 2f, r * 2f),
                style = Stroke(width = bridgeStroke, cap = StrokeCap.Round),
            )

            // Upper-inner acoustic sphere (speaker ball pointing inward symmetrically)
            val radTop = Math.toRadians(if (dir < 0f) 250.0 else -70.0)
            val sx = bx + (r * cos(radTop)).toFloat()
            val sy = cuffY + (r * sin(radTop)).toFloat()
            val sphereR = r * 0.56f
            drawCircle(
                brush = audioSurfaceBrush(
                    Offset(sx - sphereR, sy - sphereR),
                    Offset(sx + sphereR, sy + sphereR),
                    p,
                ),
                radius = sphereR,
                center = Offset(sx, sy),
            )
            // Speaker grille dot facing inward
            drawCircle(
                color = p.darkDetail.copy(alpha = 0.68f),
                radius = sphereR * 0.26f,
                center = Offset(sx - dir * sphereR * 0.25f, sy),
            )
            drawCircle(
                color = p.outline,
                radius = sphereR,
                center = Offset(sx, sy),
                style = Stroke(width = sw),
            )

            // Lower-inner ergonomic comfort bean (battery module)
            val radBot = Math.toRadians(if (dir < 0f) 110.0 else 70.0)
            val beanCx = bx + (r * cos(radBot)).toFloat()
            val beanCy = cuffY + (r * sin(radBot)).toFloat()
            val beanW = r * 0.92f
            val beanH = r * 0.72f
            val beanLeft = beanCx - beanW / 2f
            val beanTop = beanCy - beanH / 2f
            drawRoundRect(
                brush = audioSurfaceBrush(
                    Offset(beanLeft, beanTop),
                    Offset(beanLeft + beanW, beanTop + beanH),
                    p,
                ),
                topLeft = Offset(beanLeft, beanTop),
                size = Size(beanW, beanH),
                cornerRadius = CornerRadius(beanH * 0.5f, beanH * 0.5f),
            )
            drawRoundRect(
                color = p.outline,
                topLeft = Offset(beanLeft, beanTop),
                size = Size(beanW, beanH),
                cornerRadius = CornerRadius(beanH * 0.5f, beanH * 0.5f),
                style = Stroke(width = sw),
            )
        }
    }

    if (showCase) {
        val cw = if (showBuds) unit * 0.58f else unit * 0.74f
        val ch = if (showBuds) unit * 0.36f else unit * 0.52f
        val ct = if (showBuds) cy + unit * 0.08f else cy - ch / 2f
        drawChargingCase(cx - cw / 2f, ct, cw, ch, p, pebbleRatio = 0.35f)
    }
}

private fun DrawScope.drawWiredIem(
    cx: Float,
    cy: Float,
    unit: Float,
    hasCanalTip: Boolean,
    p: AudioDrawPalette,
) {
    val sw = (unit * 0.017f).coerceIn(0.9f, 2.2f)
    val cableColor = if (p.finish == IllustrationAudioFinish.SKELETON) {
        Color(0xFFC8A97E) // Braided copper/gold audiophile cable
    } else {
        lerp(p.darkDetail, Color(0xFF6B7280), 0.35f)
    }
    val cableWidth = (unit * 0.025f).coerceIn(1.3f, 3.6f)

    val shellY = cy - unit * 0.20f
    val shellOffsetX = unit * 0.21f
    val splitterY = cy + unit * 0.14f

    // 1. Over-ear memory-wire ear hooks sweeping smoothly down to central Y-splitter
    val cablePath = Path().apply {
        listOf(-1f, 1f).forEach { dir ->
            val pinX = cx + dir * (shellOffsetX + unit * 0.01f)
            val pinY = shellY - unit * 0.11f
            moveTo(pinX, pinY)
            // Graceful ear-hook arch going up and outward around ear
            cubicTo(
                pinX + dir * unit * 0.05f,
                pinY - unit * 0.16f,
                cx + dir * unit * 0.43f,
                shellY - unit * 0.12f,
                cx + dir * unit * 0.37f,
                shellY + unit * 0.10f,
            )
            // Sweep down to Y-splitter
            cubicTo(
                cx + dir * unit * 0.32f,
                splitterY - unit * 0.08f,
                cx + dir * unit * 0.08f,
                splitterY - unit * 0.04f,
                cx,
                splitterY,
            )
        }
        // Main stem cable down to plug
        moveTo(cx, splitterY + unit * 0.06f)
        lineTo(cx, cy + unit * 0.28f)
    }
    drawPath(
        path = cablePath,
        color = cableColor,
        style = Stroke(width = cableWidth, cap = StrokeCap.Round, join = StrokeJoin.Round),
    )

    // 2. Metallic cylindrical Y-splitter + tiny chin slider bead
    val splitW = unit * 0.072f
    val splitH = unit * 0.092f
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFFD1D5DB), Color(0xFF6B7280)),
            start = Offset(cx - splitW / 2f, splitterY - splitH * 0.35f),
            end = Offset(cx + splitW / 2f, splitterY + splitH * 0.65f),
        ),
        topLeft = Offset(cx - splitW / 2f, splitterY - splitH * 0.35f),
        size = Size(splitW, splitH),
        cornerRadius = CornerRadius(splitW * 0.36f, splitW * 0.36f),
    )
    drawCircle(
        color = Color(0xFF9CA3AF),
        radius = splitW * 0.28f,
        center = Offset(cx, splitterY - splitH * 0.72f),
    )

    // 3. Detailed 3.5mm / 4.4mm metallic audio plug + gold TRS tip at bottom
    val barrelW = unit * 0.076f
    val barrelH = unit * 0.12f
    val barrelTop = cy + unit * 0.27f
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFFE5E7EB), Color(0xFF4B5563)),
            start = Offset(cx - barrelW / 2f, barrelTop),
            end = Offset(cx + barrelW / 2f, barrelTop + barrelH),
        ),
        topLeft = Offset(cx - barrelW / 2f, barrelTop),
        size = Size(barrelW, barrelH),
        cornerRadius = CornerRadius(barrelW * 0.28f, barrelW * 0.28f),
    )
    // Gold plug shaft
    val pinW = unit * 0.026f
    val pinH = unit * 0.095f
    val pinTop = barrelTop + barrelH
    drawRoundRect(
        color = Color(0xFFEAB308),
        topLeft = Offset(cx - pinW / 2f, pinTop),
        size = Size(pinW, pinH),
        cornerRadius = CornerRadius(pinW / 2f, pinW / 2f),
    )
    // Dark TRS insulator bands
    drawLine(
        color = Color(0xFF1F2937),
        start = Offset(cx - pinW / 2f, pinTop + pinH * 0.34f),
        end = Offset(cx + pinW / 2f, pinTop + pinH * 0.34f),
        strokeWidth = (pinH * 0.11f).coerceAtLeast(1f),
    )
    drawLine(
        color = Color(0xFF1F2937),
        start = Offset(cx - pinW / 2f, pinTop + pinH * 0.64f),
        end = Offset(cx + pinW / 2f, pinTop + pinH * 0.64f),
        strokeWidth = (pinH * 0.11f).coerceAtLeast(1f),
    )

    // 4. Sculptural custom-molded ergonomic IEM shells (left & right mirrored, tilted outward)
    val shellW = unit * 0.23f
    val shellH = unit * 0.21f
    listOf(-1f, 1f).forEach { dir ->
        val sx = cx + dir * shellOffsetX
        withTransform({
            rotate(degrees = dir * 16f, pivot = Offset(sx, shellY))
        }) {
            // Angled inner acoustic nozzle + silicone tip
            if (hasCanalTip) {
                val tipW = shellW * 0.44f
                val tipH = shellH * 0.56f
                val tipX = sx - dir * shellW * 0.52f
                val tipY = shellY + shellH * 0.18f
                drawOval(
                    brush = Brush.linearGradient(
                        colors = listOf(p.tipBase, p.tipShadow),
                        start = Offset(tipX - tipW / 2f, tipY - tipH / 2f),
                        end = Offset(tipX + tipW / 2f, tipY + tipH / 2f),
                    ),
                    topLeft = Offset(tipX - tipW / 2f, tipY - tipH / 2f),
                    size = Size(tipW, tipH),
                )
                drawOval(
                    color = p.outline.copy(alpha = 0.65f),
                    topLeft = Offset(tipX - tipW / 2f, tipY - tipH / 2f),
                    size = Size(tipW, tipH),
                    style = Stroke(width = sw * 0.75f),
                )
            }

            // Custom ergonomic monitor teardrop-triangular shell path (mirrored by dir)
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
                cubicTo(
                    sx + dir * shellW * 0.40f,
                    topY,
                    outerX + dir * shellW * 0.08f,
                    shellY - shellH * 0.24f,
                    outerX,
                    outerY,
                )
                cubicTo(
                    outerX - dir * shellW * 0.06f,
                    shellY + shellH * 0.36f,
                    sx + dir * shellW * 0.30f,
                    botY,
                    botX,
                    botY,
                )
                cubicTo(
                    sx - dir * shellW * 0.28f,
                    botY,
                    innerX,
                    shellY + shellH * 0.26f,
                    innerX,
                    innerY,
                )
                cubicTo(
                    innerX,
                    shellY - shellH * 0.36f,
                    sx - dir * shellW * 0.26f,
                    topY,
                    topX,
                    topY,
                )
                close()
            }

            drawPath(
                path = shellPath,
                brush = audioSurfaceBrush(
                    Offset(sx - shellW / 2f, shellY - shellH / 2f),
                    Offset(sx + shellW / 2f, shellY + shellH / 2f),
                    p,
                ),
            )

            // Precision faceplate interior (BA + DD armatures for Skeleton, metallic trim otherwise)
            if (p.finish == IllustrationAudioFinish.SKELETON) {
                // Golden dynamic driver coil
                drawCircle(
                    color = Color(0xFFD9B25F).copy(alpha = 0.88f),
                    radius = shellH * 0.19f,
                    center = Offset(sx + dir * shellW * 0.05f, shellY + shellH * 0.08f),
                )
                // Twin balanced armature rectangular blocks
                drawRoundRect(
                    color = Color(0xFF94A3B8).copy(alpha = 0.86f),
                    topLeft = Offset(sx - shellW * 0.14f, shellY - shellH * 0.22f),
                    size = Size(shellW * 0.26f, shellH * 0.12f),
                    cornerRadius = CornerRadius(2f, 2f),
                )
            } else {
                // Diagonal sculptural faceplate ridge + accent jewel
                drawLine(
                    color = p.accent.copy(alpha = 0.78f),
                    start = Offset(sx - dir * shellW * 0.16f, shellY - shellH * 0.16f),
                    end = Offset(sx + dir * shellW * 0.20f, shellY + shellH * 0.16f),
                    strokeWidth = sw * 1.15f,
                    cap = StrokeCap.Round,
                )
            }

            drawPath(
                path = shellPath,
                color = p.outline,
                style = Stroke(width = sw, join = StrokeJoin.Round),
            )

            // 2-pin connector collar on top edge
            val colW = shellW * 0.24f
            val colH = shellH * 0.14f
            drawRoundRect(
                color = lerp(p.base, Color(0xFF9CA3AF), 0.5f),
                topLeft = Offset(sx - colW / 2f, shellY - shellH * 0.55f),
                size = Size(colW, colH),
                cornerRadius = CornerRadius(colH * 0.4f, colH * 0.4f),
            )
        }
    }
}
