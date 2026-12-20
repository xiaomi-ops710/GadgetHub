package com.amiami.gadgethub.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.amiami.gadgethub.ui.icons.AppIcons
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Reusable Material 3 Expressive scalloped / cookie shape.
 * Uses smooth polar cosine modulation so curves stay organic and crisp at any DPI.
 */
fun expressiveScallopShape(
    lobes: Int = 10,
    depthFraction: Float = 0.062f,
): Shape = GenericShape { size, _ ->
    val cx = size.width / 2f
    val cy = size.height / 2f
    val baseRadius = (min(size.width, size.height) / 2f) * (1f - depthFraction)
    val amplitude = (min(size.width, size.height) / 2f) * depthFraction
    val steps = (lobes * 14).coerceAtLeast(72)
    for (i in 0..steps) {
        val theta = (2.0 * PI * i) / steps
        val r = baseRadius + amplitude * cos(lobes * theta).toFloat()
        val x = cx + r * cos(theta).toFloat()
        val y = cy + r * sin(theta).toFloat()
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

/**
 * Material 3 Expressive theme preview illustration inspired by Android 16 / Pixel "Wallpaper & style".
 * Smoothly animates colors whenever Light / Dark / Pure Black / Dynamic Color / Accent Preset changes.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun M3EThemePreviewIllustration(
    isDark: Boolean,
    accentLabel: String,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme

    val backdropColor by animateColorAsState(
        targetValue = scheme.surfaceContainerLow,
        animationSpec = motion.defaultEffectsSpec(),
        label = "m3e_preview_backdrop",
    )
    val phoneBg by animateColorAsState(
        targetValue = scheme.background,
        animationSpec = motion.defaultEffectsSpec(),
        label = "m3e_preview_phone_bg",
    )
    val phoneStroke by animateColorAsState(
        targetValue = scheme.outlineVariant,
        animationSpec = motion.defaultEffectsSpec(),
        label = "m3e_preview_phone_stroke",
    )
    val cardSurface by animateColorAsState(
        targetValue = scheme.surfaceContainer,
        animationSpec = motion.defaultEffectsSpec(),
        label = "m3e_preview_card",
    )
    val primaryColor by animateColorAsState(
        targetValue = scheme.primary,
        animationSpec = motion.defaultEffectsSpec(),
        label = "m3e_preview_primary",
    )
    val onPrimaryColor by animateColorAsState(
        targetValue = scheme.onPrimary,
        animationSpec = motion.defaultEffectsSpec(),
        label = "m3e_preview_on_primary",
    )
    val primaryContainerColor by animateColorAsState(
        targetValue = scheme.primaryContainer,
        animationSpec = motion.defaultEffectsSpec(),
        label = "m3e_preview_primary_container",
    )
    val onPrimaryContainerColor by animateColorAsState(
        targetValue = scheme.onPrimaryContainer,
        animationSpec = motion.defaultEffectsSpec(),
        label = "m3e_preview_on_primary_container",
    )
    val secondaryContainerColor by animateColorAsState(
        targetValue = scheme.secondaryContainer,
        animationSpec = motion.defaultEffectsSpec(),
        label = "m3e_preview_secondary_container",
    )
    val tertiaryContainerColor by animateColorAsState(
        targetValue = scheme.tertiaryContainer,
        animationSpec = motion.defaultEffectsSpec(),
        label = "m3e_preview_tertiary_container",
    )
    val dockSurface by animateColorAsState(
        targetValue = if (isDark) scheme.surfaceContainerHigh else scheme.surfaceContainerLowest,
        animationSpec = motion.defaultEffectsSpec(),
        label = "m3e_preview_dock",
    )

    val scallopShape = expressiveScallopShape(lobes = 8, depthFraction = 0.068f)

    Surface(
        shape = RoundedCornerShape(28.dp),
        color = backdropColor,
        modifier = modifier
            .fillMaxWidth()
            .testTag("settings_live_preview_card"),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 18.dp),
            contentAlignment = Alignment.Center,
        ) {
            // Subtle ambient M3E geometric backdrop accents
            Canvas(
                modifier = Modifier
                    .matchParentSize(),
            ) {
                drawCircle(
                    color = primaryContainerColor.copy(alpha = if (isDark) 0.28f else 0.55f),
                    radius = size.minDimension * 0.34f,
                    center = Offset(size.width * 0.12f, size.height * 0.22f),
                )
                drawCircle(
                    color = tertiaryContainerColor.copy(alpha = if (isDark) 0.24f else 0.52f),
                    radius = size.minDimension * 0.30f,
                    center = Offset(size.width * 0.90f, size.height * 0.80f),
                )
            }

            // Centered miniature Android 16 smartphone illustration
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = phoneBg,
                tonalElevation = 1.dp,
                shadowElevation = if (isDark) 0.dp else 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 264.dp)
                    .border(
                        width = 1.5.dp,
                        color = phoneStroke,
                        shape = RoundedCornerShape(26.dp),
                    ),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp),
                ) {
                    // Minimal status bar + camera punch-hole
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .width(22.dp)
                                .height(5.dp)
                                .clip(CircleShape)
                                .background(scheme.onSurfaceVariant.copy(alpha = 0.45f)),
                        )
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(scheme.outlineVariant),
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(scheme.onSurfaceVariant.copy(alpha = 0.42f)),
                            )
                            Box(
                                modifier = Modifier
                                    .width(12.dp)
                                    .height(5.dp)
                                    .clip(CircleShape)
                                    .background(scheme.onSurfaceVariant.copy(alpha = 0.48f)),
                            )
                        }
                    }

                    // Mini header: abstract brand title skeleton + active palette pill
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(scallopShape)
                                    .background(primaryColor),
                            )
                            Box(
                                modifier = Modifier
                                    .width(64.dp)
                                    .height(8.dp)
                                    .clip(CircleShape)
                                    .background(scheme.onSurface.copy(alpha = 0.78f)),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(primaryContainerColor)
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                        ) {
                            Text(
                                text = accentLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = onPrimaryContainerColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    // Main Expressive hero widget (scalloped emblem + abstract skeleton + wavy progress)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = cardSurface,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(scallopShape)
                                    .background(primaryContainerColor),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = AppIcons.Devices,
                                    contentDescription = null,
                                    tint = onPrimaryContainerColor,
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.72f)
                                        .height(7.dp)
                                        .clip(CircleShape)
                                        .background(scheme.onSurface.copy(alpha = 0.72f)),
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.46f)
                                        .height(5.dp)
                                        .clip(CircleShape)
                                        .background(scheme.onSurfaceVariant.copy(alpha = 0.42f)),
                                )
                                LinearWavyProgressIndicator(
                                    progress = { 0.68f },
                                    color = primaryColor,
                                    trackColor = scheme.surfaceContainerHighest,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 1.dp),
                                )
                            }
                        }
                    }

                    // Dual M3E tonal tiles: mini toggle card + tri-tone color harmony card
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = cardSurface,
                            modifier = Modifier.weight(1f),
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                verticalArrangement = Arrangement.spacedBy(7.dp),
                            ) {
                                // Mini M3E switch (checked)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(30.dp)
                                            .height(17.dp)
                                            .clip(CircleShape)
                                            .background(primaryColor)
                                            .padding(2.dp),
                                        contentAlignment = Alignment.CenterEnd,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(13.dp)
                                                .clip(CircleShape)
                                                .background(onPrimaryColor),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = AppIcons.Check,
                                                contentDescription = null,
                                                tint = primaryColor,
                                                modifier = Modifier.size(9.dp),
                                            )
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(14.dp)
                                            .clip(CircleShape)
                                            .background(secondaryContainerColor),
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.76f)
                                        .height(5.dp)
                                        .clip(CircleShape)
                                        .background(scheme.onSurfaceVariant.copy(alpha = 0.42f)),
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = cardSurface,
                            modifier = Modifier.weight(1f),
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                verticalArrangement = Arrangement.spacedBy(7.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(17.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(secondaryContainerColor),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(17.dp)
                                            .clip(CircleShape)
                                            .background(tertiaryContainerColor),
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.64f)
                                        .height(5.dp)
                                        .clip(CircleShape)
                                        .background(scheme.onSurfaceVariant.copy(alpha = 0.42f)),
                                )
                            }
                        }
                    }

                    // Miniature floating capsule dock
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 1.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = dockSurface,
                            shadowElevation = if (isDark) 0.dp else 1.dp,
                            modifier = Modifier.border(
                                width = 1.dp,
                                color = phoneStroke.copy(alpha = 0.65f),
                                shape = CircleShape,
                            ),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(primaryColor)
                                        .padding(horizontal = 9.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = AppIcons.Home,
                                        contentDescription = null,
                                        tint = onPrimaryColor,
                                        modifier = Modifier.size(11.dp),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .width(18.dp)
                                            .height(4.dp)
                                            .clip(CircleShape)
                                            .background(onPrimaryColor.copy(alpha = 0.9f)),
                                    )
                                }
                                Icon(
                                    imageVector = AppIcons.Devices,
                                    contentDescription = null,
                                    tint = scheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .padding(horizontal = 4.dp)
                                        .size(11.dp),
                                )
                                Icon(
                                    imageVector = AppIcons.CompareArrows,
                                    contentDescription = null,
                                    tint = scheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .padding(horizontal = 4.dp)
                                        .size(11.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
