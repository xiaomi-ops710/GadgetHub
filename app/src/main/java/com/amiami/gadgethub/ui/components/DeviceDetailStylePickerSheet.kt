package com.amiami.gadgethub.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.amiami.gadgethub.data.DeviceDetailStyle
import com.amiami.gadgethub.ui.haptics.rememberAppHaptics
import com.amiami.gadgethub.ui.icons.AppIcons
import com.amiami.gadgethub.ui.theme.LocalIsDarkTheme

/**
 * Shared bottom sheet for choosing the Device Detail UI style.
 *
 * - When [allowFollowDefault] is false (Settings): selects global default [DeviceDetailStyle].
 * - When [allowFollowDefault] is true (Device Detail): includes "標準設定に従う" (`null`)
 *   plus per-device override choices for all 4 styles.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeviceDetailStylePickerSheet(
    title: String,
    selectedStyle: DeviceDetailStyle?,
    globalDefaultStyle: DeviceDetailStyle,
    allowFollowDefault: Boolean,
    onSelect: (DeviceDetailStyle?) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptics = rememberAppHaptics()
    val isDark = LocalIsDarkTheme.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
            )

            val totalRows = DeviceDetailStyle.entries.size + if (allowFollowDefault) 1 else 0
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                var rowIndex = 0

                if (allowFollowDefault) {
                    val isSelected = selectedStyle == null
                    StyleChoiceRow(
                        label = "標準設定に従う",
                        subtitle = "現在の設定: ${globalDefaultStyle.label}",
                        previewStyle = globalDefaultStyle,
                        isDark = isDark,
                        selected = isSelected,
                        shape = segmentedItemShape(rowIndex, totalRows),
                        onClick = {
                            haptics.selectionTick()
                            onSelect(null)
                        },
                        modifier = Modifier.testTag("detail_style_option_follow_default"),
                    )
                    rowIndex++
                }

                DeviceDetailStyle.entries.forEach { style ->
                    val isSelected = selectedStyle == style
                    StyleChoiceRow(
                        label = style.label,
                        subtitle = style.subtitle,
                        previewStyle = style,
                        isDark = isDark,
                        selected = isSelected,
                        shape = segmentedItemShape(rowIndex, totalRows),
                        onClick = {
                            haptics.selectionTick()
                            onSelect(style)
                        },
                        modifier = Modifier.testTag("detail_style_option_${style.name.lowercase()}"),
                    )
                    rowIndex++
                }
            }
        }
    }
}

@Composable
private fun StyleChoiceRow(
    label: String,
    subtitle: String,
    previewStyle: DeviceDetailStyle,
    isDark: Boolean,
    selected: Boolean,
    shape: Shape,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = shape,
        color = if (selected) scheme.secondaryContainer else scheme.surfaceContainer,
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            DeviceDetailStyleMiniPreview(
                style = previewStyle,
                isDark = isDark,
                selected = selected,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    ),
                    color = if (selected) scheme.onSecondaryContainer else scheme.onSurface,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (selected) {
                        scheme.onSecondaryContainer.copy(alpha = 0.82f)
                    } else {
                        scheme.onSurfaceVariant
                    },
                )
            }
            if (selected) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(scheme.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = AppIcons.Check,
                        contentDescription = "選択中",
                        tint = scheme.onPrimary,
                        modifier = Modifier.size(16.dp),
                    )
                }
            } else {
                Spacer(Modifier.width(28.dp))
            }
        }
    }
}

/**
 * Miniature 44x58dp live style swatch previewing each OS layout's palette and structure.
 */
@Composable
fun DeviceDetailStyleMiniPreview(
    style: DeviceDetailStyle,
    isDark: Boolean,
    selected: Boolean,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val borderColor = when {
        selected -> scheme.primary
        isDark -> Color.White.copy(alpha = 0.24f)
        else -> scheme.outlineVariant.copy(alpha = 0.7f)
    }

    Box(
        modifier = modifier
            .size(width = 44.dp, height = 58.dp)
            .clip(RoundedCornerShape(12.dp))
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(12.dp),
            ),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            when (style) {
                DeviceDetailStyle.STANDARD -> {
                    val stdBg = if (isDark) Color(0xFF1A1D24) else scheme.background
                    val stdHero = if (isDark) Color(0xFF2E3442) else scheme.surfaceContainerHigh
                    val stdRow = if (isDark) Color(0xFF262B36) else scheme.surfaceContainer
                    drawRect(color = stdBg)
                    drawRoundRect(
                        color = stdHero,
                        topLeft = Offset(w * 0.1f, h * 0.12f),
                        size = Size(w * 0.8f, h * 0.34f),
                        cornerRadius = CornerRadius(6.dp.toPx()),
                    )
                    drawRoundRect(
                        color = scheme.primaryContainer,
                        topLeft = Offset(w * 0.16f, h * 0.32f),
                        size = Size(w * 0.42f, h * 0.08f),
                        cornerRadius = CornerRadius(4.dp.toPx()),
                    )
                    for (i in 0..2) {
                        drawRoundRect(
                            color = stdRow,
                            topLeft = Offset(w * 0.1f, h * (0.54f + i * 0.13f)),
                            size = Size(w * 0.8f, h * 0.1f),
                            cornerRadius = CornerRadius(3.dp.toPx()),
                        )
                    }
                }

                DeviceDetailStyle.NOTHING_OS -> {
                    val bg = if (isDark) Color(0xFF18181D) else Color(0xFFEFEFF2)
                    val card = if (isDark) Color(0xFF303138) else Color(0xFFFFFFFF)
                    val dot = if (isDark) Color(0xFFF5F5F5) else Color(0xFF151518)
                    drawRect(color = bg)
                    // Left 2 stacked Bento cards
                    drawRoundRect(
                        color = card,
                        topLeft = Offset(w * 0.08f, h * 0.14f),
                        size = Size(w * 0.4f, h * 0.22f),
                        cornerRadius = CornerRadius(5.dp.toPx()),
                    )
                    drawRoundRect(
                        color = card,
                        topLeft = Offset(w * 0.08f, h * 0.40f),
                        size = Size(w * 0.4f, h * 0.18f),
                        cornerRadius = CornerRadius(5.dp.toPx()),
                    )
                    // Right tall Bento card
                    drawRoundRect(
                        color = card,
                        topLeft = Offset(w * 0.52f, h * 0.14f),
                        size = Size(w * 0.4f, h * 0.44f),
                        cornerRadius = CornerRadius(5.dp.toPx()),
                    )
                    // Tiny dot-matrix accents in top-left card
                    for (dx in 0..3) {
                        drawCircle(
                            color = dot,
                            radius = 1.dp.toPx(),
                            center = Offset(w * (0.16f + dx * 0.07f), h * 0.22f),
                        )
                    }
                    // Lower 2-col spec grid
                    drawRoundRect(
                        color = card,
                        topLeft = Offset(w * 0.08f, h * 0.64f),
                        size = Size(w * 0.84f, h * 0.26f),
                        cornerRadius = CornerRadius(5.dp.toPx()),
                    )
                }

                DeviceDetailStyle.COLOR_OS_17 -> {
                    val bg = if (isDark) Color(0xFF000000) else Color(0xFFF4F4F7)
                    val card = if (isDark) Color(0xFF1C1C1E) else Color(0xFFFFFFFF)
                    drawRect(color = bg)
                    // Fluid orb hero banner
                    drawRoundRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color(0xFF1E1E5A),
                                Color(0xFF9C46B8),
                                Color(0xFFF28B3C),
                            ),
                            start = Offset(0f, 0f),
                            end = Offset(w, h * 0.5f),
                        ),
                        topLeft = Offset(w * 0.08f, h * 0.1f),
                        size = Size(w * 0.84f, h * 0.44f),
                        cornerRadius = CornerRadius(7.dp.toPx()),
                    )
                    // Frosted pill inside hero
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.28f),
                        topLeft = Offset(w * 0.26f, h * 0.41f),
                        size = Size(w * 0.48f, h * 0.08f),
                        cornerRadius = CornerRadius(4.dp.toPx()),
                    )
                    // Individual cards
                    drawRoundRect(
                        color = card,
                        topLeft = Offset(w * 0.08f, h * 0.60f),
                        size = Size(w * 0.84f, h * 0.13f),
                        cornerRadius = CornerRadius(4.dp.toPx()),
                    )
                    drawRoundRect(
                        color = card,
                        topLeft = Offset(w * 0.08f, h * 0.77f),
                        size = Size(w * 0.84f, h * 0.13f),
                        cornerRadius = CornerRadius(4.dp.toPx()),
                    )
                }

                DeviceDetailStyle.HYPER_OS -> {
                    val bgBrush = if (isDark) {
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF0B1434),
                                Color(0xFF171E4D),
                                Color(0xFF160B2A),
                                Color(0xFF06070D),
                            ),
                        )
                    } else {
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFFF4E4F5),
                                Color(0xFFFDFBFE),
                                Color(0xFFDCEBFF),
                            ),
                        )
                    }
                    drawRect(brush = bgBrush)
                    // Gradient title bar
                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            colors = if (isDark) {
                                listOf(Color(0xFF63A8FF), Color(0xFFA095FF))
                            } else {
                                listOf(Color(0xFF7B488E), Color(0xFFA771B3))
                            },
                        ),
                        topLeft = Offset(w * 0.2f, h * 0.26f),
                        size = Size(w * 0.6f, h * 0.07f),
                        cornerRadius = CornerRadius(3.dp.toPx()),
                    )
                    // Frosted cards
                    val glass = if (isDark) Color.White.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.84f)
                    drawRoundRect(
                        color = glass,
                        topLeft = Offset(w * 0.08f, h * 0.48f),
                        size = Size(w * 0.84f, h * 0.2f),
                        cornerRadius = CornerRadius(5.dp.toPx()),
                    )
                    drawRoundRect(
                        color = glass,
                        topLeft = Offset(w * 0.08f, h * 0.72f),
                        size = Size(w * 0.84f, h * 0.18f),
                        cornerRadius = CornerRadius(5.dp.toPx()),
                    )
                }
            }
        }
    }
}
