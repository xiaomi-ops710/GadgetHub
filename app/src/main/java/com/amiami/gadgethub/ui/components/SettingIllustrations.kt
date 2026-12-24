package com.amiami.gadgethub.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.amiami.gadgethub.ui.icons.AppIcons

enum class SettingIllustrationType {
    NOTIFICATIONS,
    AI_ASSISTANT,
    APPEARANCE,
    APP_UPDATE,
    DATA_BACKUP,
    NEWS_RSS,
    HOME_AND_TILES,
}

/**
 * Reusable Android 16 / Material 3 Expressive procedural hero illustration banner.
 * Adapts automatically to Light, Dark, Pure Black, Dynamic Color, and Accent Presets
 * without hardcoded hex colors.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SettingHeroIllustrationBanner(
    type: SettingIllustrationType,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    isActive: Boolean = true,
) {
    val scheme = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme

    val backdropColor by animateColorAsState(
        targetValue = if (isActive) scheme.surfaceContainerLow else scheme.surfaceContainerLowest,
        animationSpec = motion.defaultEffectsSpec(),
        label = "setting_illustration_backdrop",
    )
    val primaryBlob by animateColorAsState(
        targetValue = if (isActive) scheme.primaryContainer else scheme.surfaceContainerHigh,
        animationSpec = motion.defaultEffectsSpec(),
        label = "setting_illustration_primary_blob",
    )
    val secondaryBlob by animateColorAsState(
        targetValue = if (isActive) scheme.secondaryContainer else scheme.surfaceContainer,
        animationSpec = motion.defaultEffectsSpec(),
        label = "setting_illustration_secondary_blob",
    )
    val tertiaryBlob by animateColorAsState(
        targetValue = if (isActive) scheme.tertiaryContainer else scheme.surfaceContainerHigh,
        animationSpec = motion.defaultEffectsSpec(),
        label = "setting_illustration_tertiary_blob",
    )
    val emblemBg by animateColorAsState(
        targetValue = if (isActive) scheme.primary else scheme.surfaceContainerHighest,
        animationSpec = motion.defaultEffectsSpec(),
        label = "setting_illustration_emblem_bg",
    )
    val emblemFg by animateColorAsState(
        targetValue = if (isActive) scheme.onPrimary else scheme.onSurfaceVariant,
        animationSpec = motion.defaultEffectsSpec(),
        label = "setting_illustration_emblem_fg",
    )

    val centerIcon: ImageVector = when (type) {
        SettingIllustrationType.NOTIFICATIONS -> AppIcons.Notifications
        SettingIllustrationType.AI_ASSISTANT -> AppIcons.GeminiSparkle
        SettingIllustrationType.APPEARANCE -> AppIcons.Palette
        SettingIllustrationType.APP_UPDATE -> AppIcons.SystemUpdate
        SettingIllustrationType.DATA_BACKUP -> AppIcons.FolderZip
        SettingIllustrationType.NEWS_RSS -> AppIcons.RssFeed
        SettingIllustrationType.HOME_AND_TILES -> AppIcons.Tune
    }

    val badgeShape = when (type) {
        SettingIllustrationType.NOTIFICATIONS -> expressiveScallopShape(lobes = 10, depthFraction = 0.068f)
        SettingIllustrationType.AI_ASSISTANT -> expressiveScallopShape(lobes = 8, depthFraction = 0.085f)
        SettingIllustrationType.APP_UPDATE -> expressiveScallopShape(lobes = 12, depthFraction = 0.055f)
        SettingIllustrationType.DATA_BACKUP -> RoundedCornerShape(24.dp)
        SettingIllustrationType.NEWS_RSS -> RoundedCornerShape(22.dp)
        SettingIllustrationType.APPEARANCE -> expressiveScallopShape(lobes = 9, depthFraction = 0.072f)
        SettingIllustrationType.HOME_AND_TILES -> RoundedCornerShape(22.dp)
    }

    Surface(
        shape = RoundedCornerShape(28.dp),
        color = backdropColor,
        modifier = modifier
            .fillMaxWidth()
            .testTag("setting_illustration_${type.name.lowercase()}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(126.dp),
                contentAlignment = Alignment.Center,
            ) {
                SettingIllustrationBackdropCanvas(
                    type = type,
                    primaryBlob = primaryBlob,
                    secondaryBlob = secondaryBlob,
                    tertiaryBlob = tertiaryBlob,
                    accentStroke = if (isActive) scheme.primary.copy(alpha = 0.32f) else scheme.outlineVariant,
                    cardSurface = scheme.surfaceContainerHigh,
                    subtleInk = scheme.onSurfaceVariant.copy(alpha = 0.28f),
                    modifier = Modifier.fillMaxSize(),
                )

                // Focal M3E emblem
                Box(
                    modifier = Modifier
                        .size(74.dp)
                        .clip(badgeShape)
                        .background(emblemBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = centerIcon,
                        contentDescription = null,
                        tint = emblemFg,
                        modifier = Modifier.size(34.dp),
                    )
                }

                // Category-specific floating mini accent pills
                when (type) {
                    SettingIllustrationType.NOTIFICATIONS -> {
                        FloatingAccentChip(
                            icon = AppIcons.Bluetooth,
                            container = tertiaryBlob,
                            tint = if (isActive) scheme.onTertiaryContainer else scheme.onSurfaceVariant,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 12.dp, end = 24.dp),
                        )
                        FloatingAccentChip(
                            icon = AppIcons.Today,
                            container = secondaryBlob,
                            tint = if (isActive) scheme.onSecondaryContainer else scheme.onSurfaceVariant,
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(bottom = 10.dp, start = 26.dp),
                        )
                    }

                    SettingIllustrationType.AI_ASSISTANT -> {
                        FloatingAccentChip(
                            icon = AppIcons.Public,
                            container = tertiaryBlob,
                            tint = if (isActive) scheme.onTertiaryContainer else scheme.onSurfaceVariant,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 10.dp, end = 24.dp),
                        )
                        FloatingAccentChip(
                            icon = AppIcons.Devices,
                            container = secondaryBlob,
                            tint = if (isActive) scheme.onSecondaryContainer else scheme.onSurfaceVariant,
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(bottom = 10.dp, start = 28.dp),
                        )
                    }

                    SettingIllustrationType.APP_UPDATE -> {
                        FloatingAccentChip(
                            icon = AppIcons.CheckCircle,
                            container = tertiaryBlob,
                            tint = if (isActive) scheme.onTertiaryContainer else scheme.onSurfaceVariant,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 12.dp, end = 26.dp),
                        )
                    }

                    SettingIllustrationType.DATA_BACKUP -> {
                        FloatingAccentChip(
                            icon = AppIcons.DataObject,
                            container = secondaryBlob,
                            tint = if (isActive) scheme.onSecondaryContainer else scheme.onSurfaceVariant,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 12.dp, end = 26.dp),
                        )
                        FloatingAccentChip(
                            icon = AppIcons.Restore,
                            container = tertiaryBlob,
                            tint = if (isActive) scheme.onTertiaryContainer else scheme.onSurfaceVariant,
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(bottom = 10.dp, start = 26.dp),
                        )
                    }

                    SettingIllustrationType.NEWS_RSS -> {
                        FloatingAccentChip(
                            icon = AppIcons.Newspaper,
                            container = secondaryBlob,
                            tint = if (isActive) scheme.onSecondaryContainer else scheme.onSurfaceVariant,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 12.dp, end = 26.dp),
                        )
                    }

                    SettingIllustrationType.APPEARANCE -> {
                        FloatingAccentChip(
                            icon = AppIcons.Style,
                            container = tertiaryBlob,
                            tint = if (isActive) scheme.onTertiaryContainer else scheme.onSurfaceVariant,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 12.dp, end = 26.dp),
                        )
                    }

                    SettingIllustrationType.HOME_AND_TILES -> {
                        FloatingAccentChip(
                            icon = AppIcons.Today,
                            container = secondaryBlob,
                            tint = if (isActive) scheme.onSecondaryContainer else scheme.onSurfaceVariant,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 12.dp, end = 26.dp),
                        )
                    }
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = scheme.onSurface,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun FloatingAccentChip(
    icon: ImageVector,
    container: Color,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = CircleShape,
        color = container,
        tonalElevation = 1.dp,
        modifier = modifier.size(34.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun SettingIllustrationBackdropCanvas(
    type: SettingIllustrationType,
    primaryBlob: Color,
    secondaryBlob: Color,
    tertiaryBlob: Color,
    accentStroke: Color,
    cardSurface: Color,
    subtleInk: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f

        // Layered soft tonal circles for M3E depth
        drawCircle(
            color = primaryBlob.copy(alpha = 0.52f),
            radius = h * 0.44f,
            center = Offset(cx - w * 0.16f, cy - h * 0.08f),
        )
        drawCircle(
            color = tertiaryBlob.copy(alpha = 0.48f),
            radius = h * 0.34f,
            center = Offset(cx + w * 0.18f, cy + h * 0.14f),
        )
        drawCircle(
            color = secondaryBlob.copy(alpha = 0.44f),
            radius = h * 0.24f,
            center = Offset(cx + w * 0.22f, cy - h * 0.22f),
        )

        when (type) {
            SettingIllustrationType.NOTIFICATIONS -> {
                // Sound / notification pulse rings
                drawCircle(
                    color = accentStroke,
                    radius = h * 0.37f,
                    center = Offset(cx, cy),
                    style = Stroke(width = 2.dp.toPx()),
                )
                drawCircle(
                    color = accentStroke.copy(alpha = accentStroke.alpha * 0.55f),
                    radius = h * 0.47f,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.5.dp.toPx()),
                )
                // Mini notification banner cards on left & right
                drawRoundRect(
                    color = cardSurface,
                    topLeft = Offset(cx - w * 0.38f, cy - h * 0.26f),
                    size = Size(w * 0.19f, h * 0.22f),
                    cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
                )
                drawRoundRect(
                    color = subtleInk,
                    topLeft = Offset(cx - w * 0.35f, cy - h * 0.17f),
                    size = Size(w * 0.12f, 4.dp.toPx()),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                )
            }

            SettingIllustrationType.APP_UPDATE -> {
                // Orbit ring + clean progress pill below center
                drawCircle(
                    color = accentStroke,
                    radius = h * 0.42f,
                    center = Offset(cx, cy),
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
                )
                drawRoundRect(
                    color = cardSurface,
                    topLeft = Offset(cx - w * 0.36f, cy + h * 0.18f),
                    size = Size(w * 0.18f, 10.dp.toPx()),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                )
                drawRoundRect(
                    color = accentStroke,
                    topLeft = Offset(cx + w * 0.19f, cy - h * 0.28f),
                    size = Size(w * 0.14f, 8.dp.toPx()),
                    cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()),
                )
            }

            SettingIllustrationType.AI_ASSISTANT -> {
                // Soft chat bubble silhouettes
                drawRoundRect(
                    color = cardSurface,
                    topLeft = Offset(cx - w * 0.38f, cy - h * 0.28f),
                    size = Size(w * 0.21f, h * 0.24f),
                    cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
                )
                drawRoundRect(
                    color = cardSurface,
                    topLeft = Offset(cx + w * 0.18f, cy + h * 0.08f),
                    size = Size(w * 0.20f, h * 0.22f),
                    cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
                )
                drawCircle(
                    color = accentStroke,
                    radius = h * 0.40f,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.6.dp.toPx()),
                )
            }

            SettingIllustrationType.DATA_BACKUP,
            SettingIllustrationType.NEWS_RSS,
            SettingIllustrationType.APPEARANCE,
            SettingIllustrationType.HOME_AND_TILES,
            -> {
                // Clean M3E floating pill & card silhouettes
                drawRoundRect(
                    color = cardSurface,
                    topLeft = Offset(cx - w * 0.36f, cy - h * 0.22f),
                    size = Size(w * 0.18f, h * 0.20f),
                    cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
                )
                drawRoundRect(
                    color = cardSurface,
                    topLeft = Offset(cx + w * 0.19f, cy + h * 0.06f),
                    size = Size(w * 0.18f, h * 0.20f),
                    cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
                )
                drawCircle(
                    color = accentStroke,
                    radius = h * 0.39f,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.6.dp.toPx()),
                )
            }
        }
    }
}
