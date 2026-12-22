package com.amiami.gadgethub.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.graphics.vector.group
import androidx.compose.ui.unit.dp

/**
 * Builds an official Material Symbols Rounded [ImageVector] directly from
 * Google's `viewBox="0 -960 960 960"` SVG path data (`d=...`).
 *
 * Uses `viewportWidth = 960f`, `viewportHeight = 960f`, and `translationY = 960f`
 * so coordinates match the official Material Symbols Rounded geometry 1:1 at `24.dp`
 * without floating-point conversion drift. Supports multi-path strings separated by `||`.
 */
internal fun materialSymbolSvg(
    name: String,
    pathData: String,
): ImageVector = ImageVector.Builder(
    name = name,
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 960f,
    viewportHeight = 960f,
).apply {
    group(translationY = 960f) {
        pathData.split("||").forEach { segment ->
            val trimmed = segment.trim()
            if (trimmed.isNotEmpty()) {
                addPath(
                    pathData = PathParser().parsePathString(trimmed).toNodes(),
                    pathFillType = PathFillType.NonZero,
                    fill = SolidColor(Color.Black),
                )
            }
        }
    }
}.build()
