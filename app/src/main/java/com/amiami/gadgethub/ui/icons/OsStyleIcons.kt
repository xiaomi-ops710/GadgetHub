package com.amiami.gadgethub.ui.icons

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Dedicated minimal monoline icons for Nothing OS, ColorOS 17, and HyperOS
 * device detail styles. Kept separate from AppIcons.kt so existing Material Symbols
 * Rounded definitions remain completely untouched.
 */
object OsStyleIcons {

    val CpuChip: ImageVector by lazy {
        ImageVector.Builder(
            name = "os_cpu_chip",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.35f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                // Center chip body (rounded square 7.2..16.8)
                moveTo(9f, 7.2f)
                lineTo(15f, 7.2f)
                quadTo(16.8f, 7.2f, 16.8f, 9f)
                lineTo(16.8f, 15f)
                quadTo(16.8f, 16.8f, 15f, 16.8f)
                lineTo(9f, 16.8f)
                quadTo(7.2f, 16.8f, 7.2f, 15f)
                lineTo(7.2f, 9f)
                quadTo(7.2f, 7.2f, 9f, 7.2f)
                close()
                // 4 single centered pins (top, bottom, left, right) matching Nothing OS
                moveTo(12f, 4.2f); lineTo(12f, 7.2f)
                moveTo(12f, 16.8f); lineTo(12f, 19.8f)
                moveTo(4.2f, 12f); lineTo(7.2f, 12f)
                moveTo(16.8f, 12f); lineTo(19.8f, 12f)
            }
        }.build()
    }

    val DualLensCamera: ImageVector by lazy {
        ImageVector.Builder(
            name = "os_dual_lens_camera",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.35f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                // Balanced horizontal dual rings (oo) matching Nothing OS Kamera icon
                // Left lens circle (cx=8.3, cy=12, r=2.65)
                moveTo(10.95f, 12f)
                arcTo(2.65f, 2.65f, 0f, true, true, 5.65f, 12f)
                arcTo(2.65f, 2.65f, 0f, true, true, 10.95f, 12f)
                close()
                // Right lens circle (cx=15.7, cy=12, r=2.65)
                moveTo(18.35f, 12f)
                arcTo(2.65f, 2.65f, 0f, true, true, 13.05f, 12f)
                arcTo(2.65f, 2.65f, 0f, true, true, 18.35f, 12f)
                close()
            }
        }.build()
    }

    val RamModule: ImageVector by lazy {
        ImageVector.Builder(
            name = "os_ram_module",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.35f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                // Sleek horizontal RAM body (4.2..19.8, 7.6..16.4)
                moveTo(5.6f, 7.6f)
                lineTo(18.4f, 7.6f)
                quadTo(19.8f, 7.6f, 19.8f, 9f)
                lineTo(19.8f, 15f)
                quadTo(19.8f, 16.4f, 18.4f, 16.4f)
                lineTo(5.6f, 16.4f)
                quadTo(4.2f, 16.4f, 4.2f, 15f)
                lineTo(4.2f, 9f)
                quadTo(4.2f, 7.6f, 5.6f, 7.6f)
                close()
                // Fine top contacts
                moveTo(8.2f, 5.2f); lineTo(8.2f, 7.6f)
                moveTo(12f, 5.2f); lineTo(12f, 7.6f)
                moveTo(15.8f, 5.2f); lineTo(15.8f, 7.6f)
                // Fine bottom contacts
                moveTo(8.2f, 16.4f); lineTo(8.2f, 18.8f)
                moveTo(12f, 16.4f); lineTo(12f, 18.8f)
                moveTo(15.8f, 16.4f); lineTo(15.8f, 18.8f)
            }
        }.build()
    }

    val StorageGrid: ImageVector by lazy {
        ImageVector.Builder(
            name = "os_storage_grid",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.35f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                // Top-left fine rounded square (4.5..10.5)
                moveTo(5.9f, 4.5f); lineTo(9.1f, 4.5f); quadTo(10.5f, 4.5f, 10.5f, 5.9f)
                lineTo(10.5f, 9.1f); quadTo(10.5f, 10.5f, 9.1f, 10.5f)
                lineTo(5.9f, 10.5f); quadTo(4.5f, 10.5f, 4.5f, 9.1f)
                lineTo(4.5f, 5.9f); quadTo(4.5f, 4.5f, 5.9f, 4.5f); close()
                // Top-right fine rounded square (13.5..19.5)
                moveTo(14.9f, 4.5f); lineTo(18.1f, 4.5f); quadTo(19.5f, 4.5f, 19.5f, 5.9f)
                lineTo(19.5f, 9.1f); quadTo(19.5f, 10.5f, 18.1f, 10.5f)
                lineTo(14.9f, 10.5f); quadTo(13.5f, 10.5f, 13.5f, 9.1f)
                lineTo(13.5f, 5.9f); quadTo(13.5f, 4.5f, 14.9f, 4.5f); close()
                // Bottom-left fine rounded square
                moveTo(5.9f, 13.5f); lineTo(9.1f, 13.5f); quadTo(10.5f, 13.5f, 10.5f, 14.9f)
                lineTo(10.5f, 18.1f); quadTo(10.5f, 19.5f, 9.1f, 19.5f)
                lineTo(5.9f, 19.5f); quadTo(4.5f, 19.5f, 4.5f, 18.1f)
                lineTo(4.5f, 14.9f); quadTo(4.5f, 13.5f, 5.9f, 13.5f); close()
                // Bottom-right fine rounded square
                moveTo(14.9f, 13.5f); lineTo(18.1f, 13.5f); quadTo(19.5f, 13.5f, 19.5f, 14.9f)
                lineTo(19.5f, 18.1f); quadTo(19.5f, 19.5f, 18.1f, 19.5f)
                lineTo(14.9f, 19.5f); quadTo(13.5f, 19.5f, 13.5f, 18.1f)
                lineTo(13.5f, 14.9f); quadTo(13.5f, 13.5f, 14.9f, 13.5f); close()
            }
        }.build()
    }

    val BatteryCapsule: ImageVector by lazy {
        ImageVector.Builder(
            name = "os_battery_capsule",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.35f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(5.4f, 7.5f)
                lineTo(16.8f, 7.5f)
                quadTo(18.6f, 7.5f, 18.6f, 9.3f)
                lineTo(18.6f, 14.7f)
                quadTo(18.6f, 16.5f, 16.8f, 16.5f)
                lineTo(5.4f, 16.5f)
                quadTo(3.6f, 16.5f, 3.6f, 14.7f)
                lineTo(3.6f, 9.3f)
                quadTo(3.6f, 7.5f, 5.4f, 7.5f)
                close()
                // Fine right terminal nub
                moveTo(20.8f, 10.2f)
                lineTo(20.8f, 13.8f)
            }
        }.build()
    }

    val PunchHoleDisplay: ImageVector by lazy {
        ImageVector.Builder(
            name = "os_punch_hole_display",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.35f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(8.6f, 3.2f)
                lineTo(15.4f, 3.2f)
                quadTo(17.2f, 3.2f, 17.2f, 5f)
                lineTo(17.2f, 19f)
                quadTo(17.2f, 20.8f, 15.4f, 20.8f)
                lineTo(8.6f, 20.8f)
                quadTo(6.8f, 20.8f, 6.8f, 19f)
                lineTo(6.8f, 5f)
                quadTo(6.8f, 3.2f, 8.6f, 3.2f)
                close()
            }
            path(
                fill = SolidColor(Color.Black),
                stroke = null,
            ) {
                moveTo(12.85f, 6.2f)
                arcTo(0.85f, 0.85f, 0f, true, true, 11.15f, 6.2f)
                arcTo(0.85f, 0.85f, 0f, true, true, 12.85f, 6.2f)
                close()
            }
        }.build()
    }

    val TabletOutline: ImageVector by lazy {
        ImageVector.Builder(
            name = "os_tablet_outline",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.35f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(5.6f, 3.6f)
                lineTo(18.4f, 3.6f)
                quadTo(20.2f, 3.6f, 20.2f, 5.4f)
                lineTo(20.2f, 18.6f)
                quadTo(20.2f, 20.4f, 18.4f, 20.4f)
                lineTo(5.6f, 20.4f)
                quadTo(3.8f, 20.4f, 3.8f, 18.6f)
                lineTo(3.8f, 5.4f)
                quadTo(3.8f, 3.6f, 5.6f, 3.6f)
                close()
                moveTo(10.5f, 18f)
                lineTo(13.5f, 18f)
            }
        }.build()
    }

    val InfoCircle: ImageVector by lazy {
        ImageVector.Builder(
            name = "os_info_circle",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.6f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(21f, 12f)
                arcTo(9f, 9f, 0f, true, true, 3f, 12f)
                arcTo(9f, 9f, 0f, true, true, 21f, 12f)
                close()
                moveTo(12f, 11f)
                lineTo(12f, 16f)
            }
            path(
                fill = SolidColor(Color.Black),
                stroke = null,
            ) {
                moveTo(13f, 8.2f)
                arcTo(1f, 1f, 0f, true, true, 11f, 8.2f)
                arcTo(1f, 1f, 0f, true, true, 13f, 8.2f)
                close()
            }
        }.build()
    }

    val ChevronRight: ImageVector by lazy {
        ImageVector.Builder(
            name = "os_chevron_right",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(9.5f, 6.5f)
                lineTo(15f, 12f)
                lineTo(9.5f, 17.5f)
            }
        }.build()
    }

    val ChevronBack: ImageVector by lazy {
        ImageVector.Builder(
            name = "os_chevron_back",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(15f, 5.5f)
                lineTo(8.5f, 12f)
                lineTo(15f, 18.5f)
            }
        }.build()
    }

    /**
     * Ultra-fine tall smartphone outline matching ColorOS 17 Model card right-edge icon.
     */
    val ColorOsPhoneOutline: ImageVector by lazy {
        ImageVector.Builder(
            name = "coloros_phone_outline",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.35f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                // Tall crisp phone silhouette (7.2..16.8, 3.2..20.8)
                moveTo(8.8f, 3.2f)
                lineTo(15.2f, 3.2f)
                quadTo(16.8f, 3.2f, 16.8f, 4.8f)
                lineTo(16.8f, 19.2f)
                quadTo(16.8f, 20.8f, 15.2f, 20.8f)
                lineTo(8.8f, 20.8f)
                quadTo(7.2f, 20.8f, 7.2f, 19.2f)
                lineTo(7.2f, 4.8f)
                quadTo(7.2f, 3.2f, 8.8f, 3.2f)
                close()
                // Subtle minimal bottom gesture bar
                moveTo(10.8f, 18.4f)
                lineTo(13.2f, 18.4f)
            }
        }.build()
    }

    /**
     * Refined ColorOS 17 Processor icon: crisp square IC with inner core square
     * and 3 short uniform pins on all 4 sides (1.35f fine stroke).
     */
    val ColorOsCpuChip: ImageVector by lazy {
        ImageVector.Builder(
            name = "coloros_cpu_chip",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.35f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                // Outer square body (6.2..17.8)
                moveTo(7.6f, 6.2f)
                lineTo(16.4f, 6.2f)
                quadTo(17.8f, 6.2f, 17.8f, 7.6f)
                lineTo(17.8f, 16.4f)
                quadTo(17.8f, 17.8f, 16.4f, 17.8f)
                lineTo(7.6f, 17.8f)
                quadTo(6.2f, 17.8f, 6.2f, 16.4f)
                lineTo(6.2f, 7.6f)
                quadTo(6.2f, 6.2f, 7.6f, 6.2f)
                close()
                // Inner core die square (9.4..14.6)
                moveTo(10.1f, 9.4f)
                lineTo(13.9f, 9.4f)
                quadTo(14.6f, 9.4f, 14.6f, 10.1f)
                lineTo(14.6f, 13.9f)
                quadTo(14.6f, 14.6f, 13.9f, 14.6f)
                lineTo(10.1f, 14.6f)
                quadTo(9.4f, 14.6f, 9.4f, 13.9f)
                lineTo(9.4f, 10.1f)
                quadTo(9.4f, 9.4f, 10.1f, 9.4f)
                close()
                // 3 short top pins
                moveTo(9f, 3.6f); lineTo(9f, 6.2f)
                moveTo(12f, 3.6f); lineTo(12f, 6.2f)
                moveTo(15f, 3.6f); lineTo(15f, 6.2f)
                // 3 short bottom pins
                moveTo(9f, 17.8f); lineTo(9f, 20.4f)
                moveTo(12f, 17.8f); lineTo(12f, 20.4f)
                moveTo(15f, 17.8f); lineTo(15f, 20.4f)
                // 3 short left pins
                moveTo(3.6f, 9f); lineTo(6.2f, 9f)
                moveTo(3.6f, 12f); lineTo(6.2f, 12f)
                moveTo(3.6f, 15f); lineTo(6.2f, 15f)
                // 3 short right pins
                moveTo(17.8f, 9f); lineTo(20.4f, 9f)
                moveTo(17.8f, 12f); lineTo(20.4f, 12f)
                moveTo(17.8f, 15f); lineTo(20.4f, 15f)
            }
        }.build()
    }

    /**
     * Refined ColorOS 17 RAM icon: sleek horizontal memory stick with fine
     * bottom contact pins (1.35f fine stroke).
     */
    val ColorOsRamChip: ImageVector by lazy {
        ImageVector.Builder(
            name = "coloros_ram_chip",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.35f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                // Horizontal RAM stick (4..20, 6.8..15.4)
                moveTo(5.4f, 6.8f)
                lineTo(18.6f, 6.8f)
                quadTo(20f, 6.8f, 20f, 8.2f)
                lineTo(20f, 14f)
                quadTo(20f, 15.4f, 18.6f, 15.4f)
                lineTo(5.4f, 15.4f)
                quadTo(4f, 15.4f, 4f, 14f)
                lineTo(4f, 8.2f)
                quadTo(4f, 6.8f, 5.4f, 6.8f)
                close()
                // Subtle internal memory module lines
                moveTo(7.5f, 11.1f); lineTo(10.2f, 11.1f)
                moveTo(13.8f, 11.1f); lineTo(16.5f, 11.1f)
                // Fine bottom pins
                moveTo(6.8f, 15.4f); lineTo(6.8f, 18.2f)
                moveTo(9.4f, 15.4f); lineTo(9.4f, 18.2f)
                moveTo(12f, 15.4f); lineTo(12f, 18.2f)
                moveTo(14.6f, 15.4f); lineTo(14.6f, 18.2f)
                moveTo(17.2f, 15.4f); lineTo(17.2f, 18.2f)
            }
        }.build()
    }

    /**
     * Sleek fine-stroke diagonal pencil icon matching ColorOS 17 Device name edit row.
     */
    val ColorOsEditPencil: ImageVector by lazy {
        ImageVector.Builder(
            name = "coloros_edit_pencil",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.4f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(15.6f, 4.9f)
                lineTo(19.1f, 8.4f)
                lineTo(8.6f, 18.9f)
                lineTo(4.6f, 19.4f)
                lineTo(5.1f, 15.4f)
                close()
                moveTo(13.4f, 7.1f)
                lineTo(16.9f, 10.6f)
            }
        }.build()
    }
}

/**
 * 5x7 dot-matrix text renderer for the Nothing OS hero card.
 *
 * - Renders ASCII letters/digits/symbols as crisp circular dots on Canvas (Ndot aesthetic).
 * - Supports pre-split [explicitLines] (e.g. ["Android", "15"] or ["NOTHING OS", "4.1"]).
 * - Automatically falls back to bold geometric sans-serif when text contains Japanese/CJK
 *   characters so text never breaks or turns into missing glyphs.
 * - Designed so dropping in a bundled `res/font/ndot.ttf` later only requires swapping this composable.
 */
@Composable
fun DotMatrixText(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
    explicitLines: List<String>? = null,
    dotSize: Dp = 1.65.dp,
    dotGap: Dp = 0.88.dp,
    maxCharsPerLine: Int = 12,
    maxLines: Int = 2,
    fallbackStyle: TextStyle = TextStyle(
        fontSize = 18.sp,
        lineHeight = 23.sp,
        fontWeight = FontWeight.Bold,
    ),
) {
    val cleanExplicit = remember(explicitLines) {
        explicitLines?.map { it.trim() }?.filter { it.isNotEmpty() }?.take(maxLines)
    }
    val normalized = remember(text, cleanExplicit) {
        if (!cleanExplicit.isNullOrEmpty()) cleanExplicit.joinToString("\n") else text.trim()
    }
    val canRenderAsDots = remember(normalized) {
        normalized.isNotEmpty() && normalized.all { ch ->
            ch == '\n' || (ch.code in 32..126 && (ch == ' ' || DOT_MATRIX_GLYPHS.containsKey(ch.uppercaseChar())))
        }
    }

    if (!canRenderAsDots) {
        Text(
            text = normalized,
            style = fallbackStyle,
            color = color,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            modifier = modifier,
        )
        return
    }

    val lines = remember(normalized, cleanExplicit, maxCharsPerLine, maxLines) {
        if (!cleanExplicit.isNullOrEmpty()) {
            cleanExplicit.map { it.uppercase().take(maxCharsPerLine) }
        } else {
            wrapDotLines(normalized.uppercase(), maxCharsPerLine, maxLines)
        }
    }

    val maxLineLen = (lines.maxOfOrNull { it.length } ?: 1).coerceAtLeast(1)
    // Scale dots gently when a line is wide (10–12 chars) so text stays crisp without clipping inside the left card
    val scaleFactor = if (maxLineLen > 10) (10f / maxLineLen.toFloat()).coerceIn(0.76f, 1f) else 1f
    val effectiveDotSize = dotSize * scaleFactor
    val effectiveDotGap = dotGap * scaleFactor
    val cellStep = effectiveDotSize + effectiveDotGap
    val charCols = 5
    val charSpacingCols = 1
    val totalCols = maxLineLen * charCols + (maxLineLen - 1) * charSpacingCols
    val rowCount = lines.size
    val charRows = 7
    val lineGapRows = 3
    val totalRows = rowCount * charRows + (rowCount - 1) * lineGapRows

    val canvasWidth = cellStep * totalCols
    val canvasHeight = cellStep * totalRows

    Box(
        modifier = modifier.semantics {
            contentDescription = normalized.replace('\n', ' ')
        },
    ) {
        Canvas(modifier = Modifier.size(width = canvasWidth, height = canvasHeight)) {
            val stepPx = cellStep.toPx()
            val radiusPx = (effectiveDotSize.toPx() / 2f).coerceAtLeast(1f)

            lines.forEachIndexed { lineIdx, line ->
                val yOffsetRows = lineIdx * (charRows + lineGapRows)
                line.forEachIndexed { charIdx, ch ->
                    val glyph = DOT_MATRIX_GLYPHS[ch] ?: return@forEachIndexed
                    val xOffsetCols = charIdx * (charCols + charSpacingCols)
                    glyph.forEachIndexed { r, rowBits ->
                        for (c in 0 until charCols) {
                            if (c < rowBits.length && rowBits[c] == '1') {
                                val cx = (xOffsetCols + c) * stepPx + radiusPx
                                val cy = (yOffsetRows + r) * stepPx + radiusPx
                                drawCircle(
                                    color = color,
                                    radius = radiusPx,
                                    center = Offset(cx, cy),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun wrapDotLines(text: String, maxCharsPerLine: Int, maxLines: Int): List<String> {
    if (text.length <= maxCharsPerLine || maxLines <= 1) {
        return listOf(text.take(maxCharsPerLine))
    }
    val words = text.split(Regex("\\s+")).filter { it.isNotEmpty() }
    val result = mutableListOf<String>()
    var current = StringBuilder()

    for (word in words) {
        if (current.isEmpty()) {
            if (word.length <= maxCharsPerLine) {
                current.append(word)
            } else {
                result += word.take(maxCharsPerLine)
                if (result.size >= maxLines) return result
                val remainder = word.drop(maxCharsPerLine)
                if (remainder.isNotEmpty()) current.append(remainder.take(maxCharsPerLine))
            }
        } else if (current.length + 1 + word.length <= maxCharsPerLine) {
            current.append(' ').append(word)
        } else {
            result += current.toString()
            if (result.size >= maxLines) return result
            current = StringBuilder(word.take(maxCharsPerLine))
        }
    }
    if (current.isNotEmpty() && result.size < maxLines) {
        result += current.toString().take(maxCharsPerLine)
    }
    return result.ifEmpty { listOf(text.take(maxCharsPerLine)) }
}

private val DOT_MATRIX_GLYPHS: Map<Char, List<String>> = mapOf(
    'A' to listOf("01110", "10001", "10001", "11111", "10001", "10001", "10001"),
    'B' to listOf("11110", "10001", "10001", "11110", "10001", "10001", "11110"),
    'C' to listOf("01110", "10001", "10000", "10000", "10000", "10001", "01110"),
    'D' to listOf("11110", "10001", "10001", "10001", "10001", "10001", "11110"),
    'E' to listOf("11111", "10000", "10000", "11110", "10000", "10000", "11111"),
    'F' to listOf("11111", "10000", "10000", "11110", "10000", "10000", "10000"),
    'G' to listOf("01110", "10001", "10000", "10111", "10001", "10001", "01110"),
    'H' to listOf("10001", "10001", "10001", "11111", "10001", "10001", "10001"),
    'I' to listOf("01110", "00100", "00100", "00100", "00100", "00100", "01110"),
    'J' to listOf("00111", "00010", "00010", "00010", "10010", "10010", "01100"),
    'K' to listOf("10001", "10010", "10100", "11000", "10100", "10010", "10001"),
    'L' to listOf("10000", "10000", "10000", "10000", "10000", "10000", "11111"),
    'M' to listOf("10001", "11011", "10101", "10101", "10001", "10001", "10001"),
    'N' to listOf("10001", "11001", "10101", "10011", "10001", "10001", "10001"),
    'O' to listOf("01110", "10001", "10001", "10001", "10001", "10001", "01110"),
    'P' to listOf("11110", "10001", "10001", "11110", "10000", "10000", "10000"),
    'Q' to listOf("01110", "10001", "10001", "10001", "10101", "10010", "01101"),
    'R' to listOf("11110", "10001", "10001", "11110", "10100", "10010", "10001"),
    'S' to listOf("01111", "10000", "10000", "01110", "00001", "00001", "11110"),
    'T' to listOf("11111", "00100", "00100", "00100", "00100", "00100", "00100"),
    'U' to listOf("10001", "10001", "10001", "10001", "10001", "10001", "01110"),
    'V' to listOf("10001", "10001", "10001", "10001", "10001", "01010", "00100"),
    'W' to listOf("10001", "10001", "10001", "10101", "10101", "11011", "10001"),
    'X' to listOf("10001", "10001", "01010", "00100", "01010", "10001", "10001"),
    'Y' to listOf("10001", "10001", "01010", "00100", "00100", "00100", "00100"),
    'Z' to listOf("11111", "00001", "00010", "00100", "01000", "10000", "11111"),
    '0' to listOf("01110", "10001", "10011", "10101", "11001", "10001", "01110"),
    '1' to listOf("00100", "01100", "00100", "00100", "00100", "00100", "01110"),
    '2' to listOf("01110", "10001", "00001", "00110", "01000", "10000", "11111"),
    '3' to listOf("11110", "00001", "00001", "01110", "00001", "00001", "11110"),
    '4' to listOf("00010", "00110", "01010", "10010", "11111", "00010", "00010"),
    '5' to listOf("11111", "10000", "11110", "00001", "00001", "10001", "01110"),
    '6' to listOf("01110", "10000", "11110", "10001", "10001", "10001", "01110"),
    '7' to listOf("11111", "00001", "00010", "00100", "01000", "01000", "01000"),
    '8' to listOf("01110", "10001", "10001", "01110", "10001", "10001", "01110"),
    '9' to listOf("01110", "10001", "10001", "01111", "00001", "00001", "01110"),
    '.' to listOf("00000", "00000", "00000", "00000", "00000", "01100", "01100"),
    ':' to listOf("00000", "00100", "00100", "00000", "00100", "00100", "00000"),
    '-' to listOf("00000", "00000", "00000", "11111", "00000", "00000", "00000"),
    '+' to listOf("00000", "00100", "00100", "11111", "00100", "00100", "00000"),
    '/' to listOf("00001", "00010", "00010", "00100", "01000", "01000", "10000"),
    '|' to listOf("00100", "00100", "00100", "00100", "00100", "00100", "00100"),
    '_' to listOf("00000", "00000", "00000", "00000", "00000", "00000", "11111"),
    '(' to listOf("00010", "00100", "01000", "01000", "01000", "00100", "00010"),
    ')' to listOf("01000", "00100", "00010", "00010", "00010", "00100", "01000"),
    '&' to listOf("01100", "10010", "10100", "01000", "10101", "10010", "01101"),
    ',' to listOf("00000", "00000", "00000", "00000", "00100", "00100", "01000"),
)
