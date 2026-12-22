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
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import com.amiami.gadgethub.data.DeviceIllustrationPreset
import com.amiami.gadgethub.data.IllustrationWatchBandMaterial
import com.amiami.gadgethub.data.IllustrationWatchBezel
import com.amiami.gadgethub.data.IllustrationWatchFace
import com.amiami.gadgethub.data.IllustrationWatchShape
import com.amiami.gadgethub.data.IllustrationWatchSideParts
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * High-precision pure vector Compose [DrawScope] renderer for Smartwatch illustration presets.
 * Draws realistic lugs, tapered textured straps (silicone / stitched leather / metal link /
 * milanese mesh / nylon loop), metallic bezels (slim / graduated / tough), side crowns/buttons,
 * crisp watch faces, and subtle glass reflection without any glow halo.
 */
internal fun DrawScope.drawWatchPresetIllustration(preset: DeviceIllustrationPreset) {
    val w = size.width
    val h = size.height
    if (w <= 4f || h <= 4f) return

    val u = min(w, h)
    val cx = w / 2f
    val cy = h / 2f

    val caseBase = Color(preset.frameColor.frameArgb)
    val caseLight = Color(preset.frameColor.frameHighlightArgb)
    val caseDark = lerp(caseBase, Color.Black, 0.34f)
    val isLightCase = caseBase.luminance() > 0.56f
    val rimColor = if (isLightCase) Color.Black.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.24f)

    val bandBase = Color(preset.watchBandColor.primaryArgb)
    val bandDark = Color(preset.watchBandColor.secondaryArgb)
    val bandLight = lerp(bandBase, Color.White, 0.22f)

    // Case geometry based on watch shape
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

    // 1. Subtle grounded shadow beneath watch (no glow halo)
    drawOval(
        color = Color.Black.copy(alpha = 0.12f),
        topLeft = Offset(cx - caseW * 0.48f, bandBottomY - u * 0.03f),
        size = Size(caseW * 0.96f, u * 0.065f),
    )

    // 2. Top & bottom straps with realistic taper & material texture
    drawWatchStrap(
        cx = cx,
        startY = cy - caseH * 0.36f,
        endY = bandTopY,
        startW = bandTopW,
        endW = bandEndW,
        material = preset.watchBandMaterial,
        bandBase = bandBase,
        bandLight = bandLight,
        bandDark = bandDark,
        u = u,
        isTop = true,
    )
    drawWatchStrap(
        cx = cx,
        startY = cy + caseH * 0.36f,
        endY = bandBottomY,
        startW = bandTopW,
        endW = bandEndW,
        material = preset.watchBandMaterial,
        bandBase = bandBase,
        bandLight = bandLight,
        bandDark = bandDark,
        u = u,
        isTop = false,
    )

    // 3. Metallic lugs for round/cushion watches
    if (preset.watchShape == IllustrationWatchShape.ROUND || preset.watchShape == IllustrationWatchShape.CUSHION) {
        val lugW = (bandTopW * 0.20f).coerceAtLeast(u * 0.036f)
        val lugH = caseH * 0.16f
        val lugOffsetX = bandTopW * 0.5f + lugW * 0.25f
        val topLugY = cy - caseH * 0.52f
        val botLugY = cy + caseH * 0.52f - lugH
        listOf(-lugOffsetX - lugW * 0.5f, lugOffsetX - lugW * 0.5f).forEach { dx ->
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(caseLight, caseBase, caseDark), topLugY, topLugY + lugH),
                topLeft = Offset(cx + dx, topLugY),
                size = Size(lugW, lugH),
                cornerRadius = CornerRadius(lugW * 0.4f, lugW * 0.4f),
            )
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(caseDark, caseBase, caseLight), botLugY, botLugY + lugH),
                topLeft = Offset(cx + dx, botLugY),
                size = Size(lugW, lugH),
                cornerRadius = CornerRadius(lugW * 0.4f, lugW * 0.4f),
            )
        }
    }

    // 4. Side hardware (Crown / Buttons / Tough Guard + Orange Action Button)
    drawWatchSideParts(
        cx = cx,
        cy = cy,
        caseW = caseW,
        caseH = caseH,
        sideParts = preset.watchSideParts,
        caseBase = caseBase,
        caseLight = caseLight,
        caseDark = caseDark,
        u = u,
    )

    // 5. Outer watch case with metallic bevel gradient
    val caseLeft = cx - caseW / 2f
    val caseTop = cy - caseH / 2f
    if (preset.watchShape == IllustrationWatchShape.ROUND) {
        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(caseLight, caseBase, caseDark),
                start = Offset(caseLeft, caseTop),
                end = Offset(caseLeft + caseW, caseTop + caseH),
            ),
            radius = caseW / 2f,
            center = Offset(cx, cy),
        )
        drawCircle(
            color = rimColor,
            radius = caseW / 2f - u * 0.004f,
            center = Offset(cx, cy),
            style = Stroke(width = (u * 0.011f).coerceIn(0.9f, 2.2f)),
        )
    } else {
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(caseLight, caseBase, caseDark),
                start = Offset(caseLeft, caseTop),
                end = Offset(caseLeft + caseW, caseTop + caseH),
            ),
            topLeft = Offset(caseLeft, caseTop),
            size = Size(caseW, caseH),
            cornerRadius = CornerRadius(caseCorner, caseCorner),
        )
        drawRoundRect(
            color = rimColor,
            topLeft = Offset(caseLeft + u * 0.004f, caseTop + u * 0.004f),
            size = Size(caseW - u * 0.008f, caseH - u * 0.008f),
            cornerRadius = CornerRadius(caseCorner, caseCorner),
            style = Stroke(width = (u * 0.011f).coerceIn(0.9f, 2.2f)),
        )
    }

    // 6. Bezel treatment (Slim / Graduated Rotating Bezel / Tough Bumper)
    val bezelThickness = when (preset.watchBezel) {
        IllustrationWatchBezel.SLIM -> min(caseW, caseH) * 0.072f
        IllustrationWatchBezel.GRADUATED -> min(caseW, caseH) * 0.118f
        IllustrationWatchBezel.TOUGH -> min(caseW, caseH) * 0.132f
    }

    if (preset.watchBezel == IllustrationWatchBezel.GRADUATED) {
        val bezelInset = min(caseW, caseH) * 0.025f
        val bezelRingColor = if (isLightCase) Color(0xFF2B3038) else lerp(caseDark, Color.Black, 0.35f)
        if (preset.watchShape == IllustrationWatchShape.ROUND) {
            drawCircle(
                color = bezelRingColor,
                radius = caseW / 2f - bezelInset,
                center = Offset(cx, cy),
            )
            // 12 precision minute ticks around bezel
            val outerTickR = caseW / 2f - bezelInset - u * 0.006f
            val innerTickR = caseW / 2f - bezelThickness + u * 0.006f
            for (i in 0 until 12) {
                val rad = (i * 30.0 - 90.0) * PI / 180.0
                val major = i % 3 == 0
                drawLine(
                    color = if (i == 0) Color(0xFFFF7A2F) else Color.White.copy(alpha = if (major) 0.82f else 0.45f),
                    start = Offset(cx + (cos(rad) * innerTickR).toFloat(), cy + (sin(rad) * innerTickR).toFloat()),
                    end = Offset(cx + (cos(rad) * outerTickR).toFloat(), cy + (sin(rad) * outerTickR).toFloat()),
                    strokeWidth = (u * if (major) 0.012f else 0.007f).coerceAtLeast(0.8f),
                    cap = StrokeCap.Round,
                )
            }
        } else {
            drawRoundRect(
                color = bezelRingColor,
                topLeft = Offset(caseLeft + bezelInset, caseTop + bezelInset),
                size = Size(caseW - bezelInset * 2f, caseH - bezelInset * 2f),
                cornerRadius = CornerRadius((caseCorner - bezelInset).coerceAtLeast(4f), (caseCorner - bezelInset).coerceAtLeast(4f)),
            )
        }
    } else if (preset.watchBezel == IllustrationWatchBezel.TOUGH) {
        val screwColor = lerp(caseLight, Color.White, 0.35f)
        val screwR = (u * 0.012f).coerceIn(1.0f, 3.0f)
        val dx = caseW * 0.34f
        val dy = caseH * 0.34f
        listOf(
            Offset(cx - dx, cy - dy),
            Offset(cx + dx, cy - dy),
            Offset(cx - dx, cy + dy),
            Offset(cx + dx, cy + dy),
        ).forEach { pos ->
            drawCircle(color = caseDark, radius = screwR * 1.45f, center = pos)
            drawCircle(color = screwColor, radius = screwR * 0.72f, center = pos)
        }
    }

    // 7. Recessed AMOLED glass display
    val screenW = (caseW - bezelThickness * 2f).coerceAtLeast(8f)
    val screenH = (caseH - bezelThickness * 2f).coerceAtLeast(8f)
    val screenLeft = cx - screenW / 2f
    val screenTop = cy - screenH / 2f
    val screenCorner = if (preset.watchShape == IllustrationWatchShape.ROUND) {
        screenW / 2f
    } else {
        (caseCorner - bezelThickness * 0.78f).coerceAtLeast(4f)
    }

    val screenPath = Path().apply {
        addRoundRect(
            RoundRect(
                rect = Rect(screenLeft, screenTop, screenLeft + screenW, screenTop + screenH),
                cornerRadius = CornerRadius(screenCorner, screenCorner),
            ),
        )
    }

    clipPath(screenPath) {
        // Deep OLED dial backdrop
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF0E131B), Color(0xFF07090E)),
                startY = screenTop,
                endY = screenTop + screenH,
            ),
            topLeft = Offset(screenLeft, screenTop),
            size = Size(screenW, screenH),
        )

        // Watch face artwork
        drawWatchFace(
            face = preset.watchFace,
            cx = cx,
            cy = cy,
            screenW = screenW,
            screenH = screenH,
            accentColor = Color(preset.frameColor.accentOrbArgb),
            isNarrow = preset.watchShape == IllustrationWatchShape.RECTANGLE,
        )

        // Crisp subtle diagonal sapphire glass reflection
        drawLine(
            color = Color.White.copy(alpha = 0.085f),
            start = Offset(screenLeft + screenW * 0.08f, screenTop),
            end = Offset(screenLeft + screenW * 0.72f, screenTop + screenH),
            strokeWidth = min(screenW, screenH) * 0.16f,
        )
    }

    // Crisp inner glass rim
    drawRoundRect(
        color = Color.White.copy(alpha = 0.14f),
        topLeft = Offset(screenLeft, screenTop),
        size = Size(screenW, screenH),
        cornerRadius = CornerRadius(screenCorner, screenCorner),
        style = Stroke(width = (u * 0.008f).coerceIn(0.7f, 1.6f)),
    )
}

private fun DrawScope.drawWatchStrap(
    cx: Float,
    startY: Float,
    endY: Float,
    startW: Float,
    endW: Float,
    material: IllustrationWatchBandMaterial,
    bandBase: Color,
    bandLight: Color,
    bandDark: Color,
    u: Float,
    isTop: Boolean,
) {
    val topY = min(startY, endY)
    val botY = kotlin.math.max(startY, endY)
    val topW = if (isTop) endW else startW
    val botW = if (isTop) startW else endW
    val tipR = (u * 0.025f).coerceAtLeast(2f)

    val strapPath = Path().apply {
        moveTo(cx - topW / 2f + if (isTop) tipR else 0f, topY)
        lineTo(cx + topW / 2f - if (isTop) tipR else 0f, topY)
        if (isTop) {
            quadraticTo(cx + topW / 2f, topY, cx + topW / 2f, topY + tipR)
        }
        lineTo(cx + botW / 2f, botY - if (!isTop) tipR else 0f)
        if (!isTop) {
            quadraticTo(cx + botW / 2f, botY, cx + botW / 2f - tipR, botY)
        }
        lineTo(cx - botW / 2f + if (!isTop) tipR else 0f, botY)
        if (!isTop) {
            quadraticTo(cx - botW / 2f, botY, cx - botW / 2f, botY - tipR)
        }
        lineTo(cx - topW / 2f, topY + if (isTop) tipR else 0f)
        if (isTop) {
            quadraticTo(cx - topW / 2f, topY, cx - topW / 2f + tipR, topY)
        }
        close()
    }

    drawPath(
        path = strapPath,
        brush = Brush.horizontalGradient(
            colors = listOf(bandDark, bandBase, bandLight, bandBase, bandDark),
            startX = cx - startW / 2f,
            endX = cx + startW / 2f,
        ),
    )

    clipPath(strapPath) {
        val len = (botY - topY).coerceAtLeast(1f)
        when (material) {
            IllustrationWatchBandMaterial.SPORT_SILICONE -> {
                // Center sports groove + subtle buckle holes on bottom strap
                drawLine(
                    color = bandDark.copy(alpha = 0.42f),
                    start = Offset(cx, topY + len * 0.14f),
                    end = Offset(cx, botY - len * 0.14f),
                    strokeWidth = (startW * 0.08f).coerceAtLeast(1.1f),
                    cap = StrokeCap.Round,
                )
                if (!isTop) {
                    val holeR = (startW * 0.065f).coerceIn(1.2f, 3.2f)
                    listOf(0.56f, 0.72f, 0.86f).forEach { frac ->
                        drawCircle(
                            color = bandDark.copy(alpha = 0.75f),
                            radius = holeR,
                            center = Offset(cx, topY + len * frac),
                        )
                    }
                }
            }
            IllustrationWatchBandMaterial.LEATHER -> {
                // Fine saddle stitching along left & right edges
                val stitchColor = if (bandBase.luminance() > 0.5f) {
                    Color.Black.copy(alpha = 0.28f)
                } else {
                    Color(0xFFE8D8C0).copy(alpha = 0.62f)
                }
                val steps = 5
                for (i in 1 until steps) {
                    val f0 = i.toFloat() / steps.toFloat()
                    val y0 = topY + len * f0
                    val y1 = (y0 + len * 0.085f).coerceAtMost(botY - 2f)
                    val curW = topW + (botW - topW) * f0
                    val inset = curW * 0.14f
                    drawLine(stitchColor, Offset(cx - curW / 2f + inset, y0), Offset(cx - curW / 2f + inset, y1), strokeWidth = (u * 0.008f).coerceAtLeast(0.8f), cap = StrokeCap.Round)
                    drawLine(stitchColor, Offset(cx + curW / 2f - inset, y0), Offset(cx + curW / 2f - inset, y1), strokeWidth = (u * 0.008f).coerceAtLeast(0.8f), cap = StrokeCap.Round)
                }
            }
            IllustrationWatchBandMaterial.METAL_LINK -> {
                // Horizontal link seams + polished center link dividers
                val segments = 4
                for (i in 1 until segments) {
                    val yLine = topY + len * (i.toFloat() / segments.toFloat())
                    drawLine(bandDark.copy(alpha = 0.68f), Offset(cx - startW / 2f, yLine), Offset(cx + startW / 2f, yLine), strokeWidth = (u * 0.010f).coerceAtLeast(0.9f))
                    drawLine(Color.White.copy(alpha = 0.25f), Offset(cx - startW / 2f, yLine + u * 0.007f), Offset(cx + startW / 2f, yLine + u * 0.007f), strokeWidth = (u * 0.006f).coerceAtLeast(0.6f))
                }
                val centerSpan = endW * 0.24f
                drawLine(bandDark.copy(alpha = 0.45f), Offset(cx - centerSpan, topY), Offset(cx - centerSpan, botY), strokeWidth = (u * 0.008f).coerceAtLeast(0.7f))
                drawLine(bandDark.copy(alpha = 0.45f), Offset(cx + centerSpan, topY), Offset(cx + centerSpan, botY), strokeWidth = (u * 0.008f).coerceAtLeast(0.7f))
            }
            IllustrationWatchBandMaterial.MILANESE -> {
                // Fine diagonal metallic weave crosshatch
                val step = (u * 0.032f).coerceAtLeast(2.4f)
                var offset = -startW
                while (offset < startW + len) {
                    drawLine(
                        color = Color.White.copy(alpha = 0.16f),
                        start = Offset(cx - startW / 2f + offset, topY),
                        end = Offset(cx - startW / 2f + offset - len * 0.55f, botY),
                        strokeWidth = (u * 0.005f).coerceAtLeast(0.6f),
                    )
                    drawLine(
                        color = bandDark.copy(alpha = 0.28f),
                        start = Offset(cx - startW / 2f + offset, topY),
                        end = Offset(cx - startW / 2f + offset + len * 0.55f, botY),
                        strokeWidth = (u * 0.005f).coerceAtLeast(0.6f),
                    )
                    offset += step
                }
            }
            IllustrationWatchBandMaterial.NYLON_LOOP -> {
                // Horizontal ribbed fabric ridges
                val ribs = 7
                for (i in 1 until ribs) {
                    val yRib = topY + len * (i.toFloat() / ribs.toFloat())
                    drawLine(
                        color = if (i % 2 == 0) Color.White.copy(alpha = 0.15f) else bandDark.copy(alpha = 0.34f),
                        start = Offset(cx - startW / 2f, yRib),
                        end = Offset(cx + startW / 2f, yRib),
                        strokeWidth = (u * 0.011f).coerceAtLeast(0.9f),
                    )
                }
            }
        }
    }

    // Subtle strap edge outline
    drawPath(
        path = strapPath,
        color = bandDark.copy(alpha = 0.40f),
        style = Stroke(width = (u * 0.008f).coerceIn(0.7f, 1.5f)),
    )
}

private fun DrawScope.drawWatchSideParts(
    cx: Float,
    cy: Float,
    caseW: Float,
    caseH: Float,
    sideParts: IllustrationWatchSideParts,
    caseBase: Color,
    caseLight: Color,
    caseDark: Color,
    u: Float,
) {
    if (sideParts == IllustrationWatchSideParts.NONE) return
    val rightEdge = cx + caseW / 2f
    val leftEdge = cx - caseW / 2f

    when (sideParts) {
        IllustrationWatchSideParts.CROWN -> {
            val crownW = (u * 0.052f).coerceAtLeast(3.2f)
            val crownH = caseH * 0.22f
            val crownTop = cy - caseH * 0.22f
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(caseLight, caseBase, caseDark), crownTop, crownTop + crownH),
                topLeft = Offset(rightEdge - crownW * 0.22f, crownTop),
                size = Size(crownW, crownH),
                cornerRadius = CornerRadius(crownW * 0.42f, crownW * 0.42f),
            )
            // Fine knurled crown ridges
            for (i in 1..3) {
                val yLine = crownTop + crownH * (i / 4f)
                drawLine(
                    color = caseDark.copy(alpha = 0.6f),
                    start = Offset(rightEdge + crownW * 0.12f, yLine),
                    end = Offset(rightEdge + crownW * 0.68f, yLine),
                    strokeWidth = (u * 0.006f).coerceAtLeast(0.7f),
                )
            }
            // Secondary flat side pill button
            val btnW = (u * 0.028f).coerceAtLeast(2.0f)
            val btnH = caseH * 0.18f
            drawRoundRect(
                color = caseBase,
                topLeft = Offset(rightEdge - btnW * 0.2f, cy + caseH * 0.07f),
                size = Size(btnW, btnH),
                cornerRadius = CornerRadius(btnW * 0.45f, btnW * 0.45f),
            )
        }
        IllustrationWatchSideParts.ONE_BUTTON -> {
            val btnW = (u * 0.036f).coerceAtLeast(2.4f)
            val btnH = caseH * 0.21f
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(caseLight, caseBase, caseDark), cy - btnH / 2f, cy + btnH / 2f),
                topLeft = Offset(rightEdge - btnW * 0.2f, cy - btnH / 2f),
                size = Size(btnW, btnH),
                cornerRadius = CornerRadius(btnW * 0.45f, btnW * 0.45f),
            )
        }
        IllustrationWatchSideParts.TWO_BUTTONS -> {
            val btnW = (u * 0.038f).coerceAtLeast(2.4f)
            val btnH = caseH * 0.16f
            listOf(cy - caseH * 0.24f, cy + caseH * 0.08f).forEach { yPos ->
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(caseLight, caseBase, caseDark), yPos, yPos + btnH),
                    topLeft = Offset(rightEdge - btnW * 0.2f, yPos),
                    size = Size(btnW, btnH),
                    cornerRadius = CornerRadius(btnW * 0.45f, btnW * 0.45f),
                )
            }
        }
        IllustrationWatchSideParts.TOUGH_ORANGE -> {
            // Right crown guard housing + ribbed crown
            val guardW = (u * 0.058f).coerceAtLeast(3.5f)
            val guardH = caseH * 0.44f
            drawRoundRect(
                color = caseBase,
                topLeft = Offset(rightEdge - guardW * 0.35f, cy - guardH / 2f),
                size = Size(guardW * 0.72f, guardH),
                cornerRadius = CornerRadius(guardW * 0.3f, guardW * 0.3f),
            )
            val crownH = caseH * 0.20f
            drawRoundRect(
                color = Color(0xFFFF6A1F),
                topLeft = Offset(rightEdge + guardW * 0.12f, cy - caseH * 0.18f),
                size = Size(guardW * 0.60f, crownH),
                cornerRadius = CornerRadius(guardW * 0.28f, guardW * 0.28f),
            )
            // Left international orange action button
            val actW = (u * 0.038f).coerceAtLeast(2.4f)
            val actH = caseH * 0.22f
            drawRoundRect(
                color = Color(0xFFFF6A1F),
                topLeft = Offset(leftEdge - actW * 0.75f, cy - actH / 2f),
                size = Size(actW, actH),
                cornerRadius = CornerRadius(actW * 0.45f, actW * 0.45f),
            )
        }
        IllustrationWatchSideParts.NONE -> Unit
    }
}

private fun DrawScope.drawWatchFace(
    face: IllustrationWatchFace,
    cx: Float,
    cy: Float,
    screenW: Float,
    screenH: Float,
    accentColor: Color,
    isNarrow: Boolean,
) {
    val minS = min(screenW, screenH)
    when (face) {
        IllustrationWatchFace.DIGITAL -> {
            // Subtle date pill at top
            val pillW = screenW * 0.42f
            val pillH = minS * 0.12f
            drawRoundRect(
                color = accentColor.copy(alpha = 0.22f),
                topLeft = Offset(cx - pillW / 2f, cy - screenH * 0.32f),
                size = Size(pillW, pillH),
                cornerRadius = CornerRadius(pillH / 2f, pillH / 2f),
            )
            // Clean 7-segment style "10:09" bars (vector-only, crisp at all sizes)
            val digitColor = Color(0xFFF3F6FA)
            val stroke = (minS * 0.068f).coerceIn(1.3f, 5.5f)
            if (isNarrow) {
                // Stacked HH / MM for narrow smart bands
                drawTwoDigitsVector(cx, cy - screenH * 0.06f, screenW * 0.56f, screenH * 0.19f, 1, 0, digitColor, stroke)
                drawTwoDigitsVector(cx, cy + screenH * 0.19f, screenW * 0.56f, screenH * 0.19f, 0, 9, accentColor, stroke)
            } else {
                drawTwoDigitsVector(cx - screenW * 0.20f, cy + screenH * 0.02f, screenW * 0.32f, screenH * 0.25f, 1, 0, digitColor, stroke)
                // Colon
                val dotR = (stroke * 0.48f).coerceAtLeast(1f)
                drawCircle(accentColor, dotR, Offset(cx, cy - screenH * 0.03f))
                drawCircle(accentColor, dotR, Offset(cx, cy + screenH * 0.07f))
                drawTwoDigitsVector(cx + screenW * 0.20f, cy + screenH * 0.02f, screenW * 0.32f, screenH * 0.25f, 0, 9, digitColor, stroke)
                // Bottom step progress bar
                val barW = screenW * 0.46f
                val barH = (minS * 0.055f).coerceAtLeast(1.6f)
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.16f),
                    topLeft = Offset(cx - barW / 2f, cy + screenH * 0.27f),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(barH / 2f, barH / 2f),
                )
                drawRoundRect(
                    color = accentColor,
                    topLeft = Offset(cx - barW / 2f, cy + screenH * 0.27f),
                    size = Size(barW * 0.72f, barH),
                    cornerRadius = CornerRadius(barH / 2f, barH / 2f),
                )
            }
        }
        IllustrationWatchFace.ANALOG -> {
            val r = minS * 0.40f
            // 12 hour indices
            for (i in 0 until 12) {
                val rad = (i * 30.0 - 90.0) * PI / 180.0
                val isCardinal = i % 3 == 0
                val innerR = r * if (isCardinal) 0.78f else 0.86f
                drawLine(
                    color = Color.White.copy(alpha = if (isCardinal) 0.90f else 0.46f),
                    start = Offset(cx + (cos(rad) * innerR).toFloat(), cy + (sin(rad) * innerR).toFloat()),
                    end = Offset(cx + (cos(rad) * r).toFloat(), cy + (sin(rad) * r).toFloat()),
                    strokeWidth = (minS * if (isCardinal) 0.042f else 0.024f).coerceAtLeast(0.9f),
                    cap = StrokeCap.Round,
                )
            }
            // Hour hand (10:10 classic watch pose)
            val hourRad = (-150.0) * PI / 180.0
            drawLine(
                color = Color.White,
                start = Offset(cx, cy),
                end = Offset(cx + (cos(hourRad) * r * 0.50f).toFloat(), cy + (sin(hourRad) * r * 0.50f).toFloat()),
                strokeWidth = (minS * 0.056f).coerceAtLeast(1.5f),
                cap = StrokeCap.Round,
            )
            // Minute hand
            val minRad = (-32.0) * PI / 180.0
            drawLine(
                color = Color(0xFFE6ECF5),
                start = Offset(cx, cy),
                end = Offset(cx + (cos(minRad) * r * 0.74f).toFloat(), cy + (sin(minRad) * r * 0.74f).toFloat()),
                strokeWidth = (minS * 0.040f).coerceAtLeast(1.2f),
                cap = StrokeCap.Round,
            )
            // Accent second hand
            val secRad = (138.0) * PI / 180.0
            drawLine(
                color = accentColor,
                start = Offset(cx, cy),
                end = Offset(cx + (cos(secRad) * r * 0.78f).toFloat(), cy + (sin(secRad) * r * 0.78f).toFloat()),
                strokeWidth = (minS * 0.022f).coerceAtLeast(0.8f),
                cap = StrokeCap.Round,
            )
            drawCircle(color = accentColor, radius = (minS * 0.055f).coerceAtLeast(1.6f), center = Offset(cx, cy))
        }
        IllustrationWatchFace.ACTIVITY_RING -> {
            val rings = listOf(
                Triple(minS * 0.37f, Color(0xFFFF3B6B), 285f),
                Triple(minS * 0.27f, Color(0xFF4CD964), 235f),
                Triple(minS * 0.17f, Color(0xFF38C6FF), 195f),
            )
            val ringW = (minS * 0.072f).coerceAtLeast(1.6f)
            rings.forEach { (rad, color, sweep) ->
                val topLeft = Offset(cx - rad, cy - rad)
                val arcSize = Size(rad * 2f, rad * 2f)
                drawArc(
                    color = color.copy(alpha = 0.20f),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = ringW, cap = StrokeCap.Round),
                )
                drawArc(
                    color = color,
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = ringW, cap = StrokeCap.Round),
                )
            }
        }
        IllustrationWatchFace.OUTDOOR -> {
            val r = minS * 0.40f
            // Compass ring + cardinal dots
            drawCircle(
                color = Color(0xFF34D399).copy(alpha = 0.36f),
                radius = r,
                center = Offset(cx, cy),
                style = Stroke(width = (minS * 0.025f).coerceAtLeast(1f)),
            )
            // North pointer triangle (orange)
            val northPath = Path().apply {
                moveTo(cx, cy - r * 0.94f)
                lineTo(cx - r * 0.16f, cy - r * 0.62f)
                lineTo(cx + r * 0.16f, cy - r * 0.62f)
                close()
            }
            drawPath(northPath, color = Color(0xFFFF6A1F))
            // Center digital altitude/time lines
            val barH = (minS * 0.075f).coerceAtLeast(1.6f)
            drawRoundRect(
                color = Color(0xFFF3F6FA),
                topLeft = Offset(cx - r * 0.46f, cy - barH * 1.1f),
                size = Size(r * 0.92f, barH),
                cornerRadius = CornerRadius(barH / 2f, barH / 2f),
            )
            // Elevation sparkline below
            val spark = Path().apply {
                moveTo(cx - r * 0.52f, cy + r * 0.36f)
                lineTo(cx - r * 0.24f, cy + r * 0.18f)
                lineTo(cx + r * 0.04f, cy + r * 0.26f)
                lineTo(cx + r * 0.30f, cy + r * 0.08f)
                lineTo(cx + r * 0.52f, cy + r * 0.22f)
            }
            drawPath(
                path = spark,
                color = Color(0xFF34D399),
                style = Stroke(width = (minS * 0.036f).coerceAtLeast(1.1f), cap = StrokeCap.Round),
            )
        }
        IllustrationWatchFace.MINIMAL -> {
            val r = minS * 0.38f
            // 4 ultra-clean cardinal dots
            listOf(
                Offset(cx, cy - r),
                Offset(cx + r, cy),
                Offset(cx, cy + r),
                Offset(cx - r, cy),
            ).forEach { dot ->
                drawCircle(color = Color.White.copy(alpha = 0.68f), radius = (minS * 0.030f).coerceAtLeast(1f), center = dot)
            }
            // Minimalist thin hands
            val hRad = (-145.0) * PI / 180.0
            val mRad = (-25.0) * PI / 180.0
            drawLine(
                color = Color.White,
                start = Offset(cx, cy),
                end = Offset(cx + (cos(hRad) * r * 0.52f).toFloat(), cy + (sin(hRad) * r * 0.52f).toFloat()),
                strokeWidth = (minS * 0.042f).coerceAtLeast(1.2f),
                cap = StrokeCap.Round,
            )
            drawLine(
                color = accentColor,
                start = Offset(cx, cy),
                end = Offset(cx + (cos(mRad) * r * 0.76f).toFloat(), cy + (sin(mRad) * r * 0.76f).toFloat()),
                strokeWidth = (minS * 0.030f).coerceAtLeast(1.0f),
                cap = StrokeCap.Round,
            )
            drawCircle(color = Color.White, radius = (minS * 0.042f).coerceAtLeast(1.3f), center = Offset(cx, cy))
        }
    }
}

private fun DrawScope.drawTwoDigitsVector(
    cx: Float,
    cy: Float,
    totalW: Float,
    digitH: Float,
    leftDigit: Int,
    rightDigit: Int,
    color: Color,
    strokeW: Float,
) {
    val gap = totalW * 0.14f
    val singleW = (totalW - gap) / 2f
    drawSingleDigit(cx - gap / 2f - singleW, cy - digitH / 2f, singleW, digitH, leftDigit, color, strokeW)
    drawSingleDigit(cx + gap / 2f, cy - digitH / 2f, singleW, digitH, rightDigit, color, strokeW)
}

private fun DrawScope.drawSingleDigit(
    x: Float,
    y: Float,
    w: Float,
    h: Float,
    digit: Int,
    color: Color,
    strokeW: Float,
) {
    val midY = y + h / 2f
    when (digit) {
        1 -> {
            drawLine(color, Offset(x + w * 0.65f, y), Offset(x + w * 0.65f, y + h), strokeWidth = strokeW, cap = StrokeCap.Round)
        }
        0 -> {
            drawRoundRect(
                color = color,
                topLeft = Offset(x, y),
                size = Size(w, h),
                cornerRadius = CornerRadius(w * 0.36f, w * 0.36f),
                style = Stroke(width = strokeW),
            )
        }
        9 -> {
            drawRoundRect(
                color = color,
                topLeft = Offset(x, y),
                size = Size(w, h * 0.54f),
                cornerRadius = CornerRadius(w * 0.32f, w * 0.32f),
                style = Stroke(width = strokeW),
            )
            drawLine(color, Offset(x + w, y + h * 0.25f), Offset(x + w, y + h * 0.82f), strokeWidth = strokeW, cap = StrokeCap.Round)
            drawLine(color, Offset(x + w, y + h * 0.85f), Offset(x + w * 0.15f, y + h), strokeWidth = strokeW, cap = StrokeCap.Round)
        }
        else -> {
            drawLine(color, Offset(x, midY), Offset(x + w, midY), strokeWidth = strokeW, cap = StrokeCap.Round)
        }
    }
}
