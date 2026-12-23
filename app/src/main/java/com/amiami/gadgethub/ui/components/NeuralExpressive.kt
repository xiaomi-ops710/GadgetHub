package com.amiami.gadgethub.ui.components

import android.graphics.BlurMaskFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.SweepGradient
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.amiami.gadgethub.ui.haptics.rememberAppHaptics
import com.amiami.gadgethub.ui.icons.AppIcons
import com.amiami.gadgethub.ui.theme.LocalIsDarkTheme

/**
 * Global toggle controlling animated Neural Expressive glow & aurora effects.
 * When false, AI controls fall back to calm, static high-contrast borders for accessibility/battery.
 */
val LocalNeuralGlowEnabled = staticCompositionLocalOf { true }

object NeuralColors {
    val Blue = Color(0xFF4285F4)
    val PurpleBlue = Color(0xFF8B7CFF)
    val CoralRed = Color(0xFFEA5E53)
    val Amber = Color(0xFFF9AB00)
    val Green = Color(0xFF34A853)

    val DeepNavySurface = Color(0xFF101524)
    val DeepNavyBannerStart = Color(0xFF0A0F1F)
    val DeepNavyBannerMid = Color(0xFF132042)
    val DeepNavyBannerEnd = Color(0xFF0A1021)
    val RimBlue = Color(0xFF6BA6FF)

    val LightTintSurface = Color(0xFFF6F8FF)

    val SweepRingColors = listOf(
        Blue,
        PurpleBlue,
        CoralRed,
        Amber,
        Green,
        Blue,
    )

    val SweepRingIntColors = intArrayOf(
        Blue.toArgb(),
        PurpleBlue.toArgb(),
        CoralRed.toArgb(),
        Amber.toArgb(),
        Green.toArgb(),
        Blue.toArgb(),
    )
}

/**
 * Symmetric rounded 4-pointed Gemini sparkle rendered via `AppIcons.GeminiSparkle`.
 * Monochrome white by default for dark/accent surfaces; callers on light surfaces pass a
 * high-contrast tint.
 */
@Composable
fun NeuralSparkleIcon(
    modifier: Modifier = Modifier,
    size: Dp = 20.dp,
    animated: Boolean = false,
    muted: Boolean = false,
    tint: Color = Color.White,
) {
    val glowEnabled = LocalNeuralGlowEnabled.current
    val runAnim = animated && glowEnabled

    val angle by if (runAnim) {
        val transition = rememberInfiniteTransition(label = "neural_sparkle_rot")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3600, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "neural_sparkle_angle",
        )
    } else {
        remember { mutableStateOf(0f) }
    }

    val pulse by if (runAnim) {
        val transition = rememberInfiniteTransition(label = "neural_sparkle_pulse")
        transition.animateFloat(
            initialValue = 0.92f,
            targetValue = 1.10f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "neural_sparkle_scale",
        )
    } else {
        remember { mutableStateOf(1f) }
    }

    val resolvedTint = if (muted) tint.copy(alpha = 0.56f) else tint

    Icon(
        imageVector = AppIcons.GeminiSparkle,
        contentDescription = null,
        tint = resolvedTint,
        modifier = modifier
            .size(size)
            .graphicsLayer {
                rotationZ = angle
                scaleX = pulse
                scaleY = pulse
            },
    )
}

/**
 * Draws a softly glowing 4-color SweepGradient rounded border strictly aligned to the pill/card
 * bounds. Only the `SweepGradient` shader matrix rotates—the rounded rectangle shape itself is
 * NEVER rotated. Falls back cleanly to a static non-rotated gradient border if native drawing fails.
 */
internal fun Modifier.neuralGlowBorder(
    cornerRadius: Dp,
    active: Boolean,
    intensity: Float,
    angleDegrees: Float,
    isDark: Boolean,
    glowEnabled: Boolean,
    allowBlur: Boolean = com.amiami.gadgethub.util.DevicePerformanceProfile.isBlurSafeApi(),
): Modifier = drawWithCache {
    val maxRadius = minOf(size.width, size.height) / 2f
    val radiusPx = cornerRadius.toPx().coerceAtMost(maxRadius)
    val baseStroke = if (active) 1.8.dp.toPx() else 1.2.dp.toPx()
    val blurRadiusPx = if (isDark) 5.5.dp.toPx() else 3.5.dp.toPx()
    val cx = size.width / 2f
    val cy = size.height / 2f

    val cachedBlurFilter = if (allowBlur) {
        BlurMaskFilter(blurRadiusPx.coerceAtLeast(1f), BlurMaskFilter.Blur.NORMAL)
    } else {
        null
    }
    val nativeGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = baseStroke * if (allowBlur) {
            if (isDark) 2.0f else 1.5f
        } else {
            if (isDark) 2.4f else 1.8f
        }
        maskFilter = cachedBlurFilter
    }
    val nativeRimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = baseStroke
    }
    val matrix = Matrix()
    val shader = if (size.width > 0f && size.height > 0f) {
        SweepGradient(cx, cy, NeuralColors.SweepRingIntColors, null)
    } else {
        null
    }

    onDrawWithContent {
        drawContent()

        if (intensity <= 0.01f || size.width <= 2f || size.height <= 2f) return@onDrawWithContent

        val effectiveAlpha = (intensity * if (isDark) 0.92f else 0.72f).coerceIn(0f, 1f)
        val haloAlpha = (intensity * if (allowBlur) {
            if (isDark) 0.36f else 0.18f
        } else {
            if (isDark) 0.24f else 0.14f
        }).coerceIn(0f, 1f)
        val halfStroke = baseStroke / 2f
        val left = halfStroke
        val top = halfStroke
        val right = (size.width - halfStroke).coerceAtLeast(left + 1f)
        val bottom = (size.height - halfStroke).coerceAtLeast(top + 1f)
        val clampedRadius = radiusPx.coerceAtMost(minOf(right - left, bottom - top) / 2f)

        val nativeDrawn = if (shader != null) {
            runCatching {
                // Rotate ONLY the gradient colors via localMatrix; keep the rounded-rect geometry fixed.
                matrix.setRotate(if (glowEnabled) angleDegrees else 28f, cx, cy)
                shader.setLocalMatrix(matrix)

                drawIntoCanvas { canvas ->
                    if (glowEnabled && haloAlpha > 0.02f) {
                        nativeGlowPaint.shader = shader
                        nativeGlowPaint.alpha = (haloAlpha * 255).toInt().coerceIn(0, 255)
                        canvas.nativeCanvas.drawRoundRect(
                            left,
                            top,
                            right,
                            bottom,
                            clampedRadius,
                            clampedRadius,
                            nativeGlowPaint,
                        )
                    }

                    nativeRimPaint.shader = shader
                    nativeRimPaint.alpha = (effectiveAlpha * 255).toInt().coerceIn(0, 255)
                    nativeRimPaint.maskFilter = null
                    canvas.nativeCanvas.drawRoundRect(
                        left,
                        top,
                        right,
                        bottom,
                        clampedRadius,
                        clampedRadius,
                        nativeRimPaint,
                    )
                }
            }.isSuccess
        } else {
            false
        }

        if (!nativeDrawn) {
            // Safe static non-rotated fallback (never rotates the RoundRect shape)
            drawStaticGradientStroke(
                radiusPx = clampedRadius,
                strokeWidth = baseStroke,
                alpha = effectiveAlpha,
            )
        }
    }
}

private fun DrawScope.drawStaticGradientStroke(
    radiusPx: Float,
    strokeWidth: Float,
    alpha: Float,
) {
    val inset = strokeWidth / 2f
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = NeuralColors.SweepRingColors.map { it.copy(alpha = alpha) },
            start = Offset.Zero,
            end = Offset(size.width, size.height),
        ),
        topLeft = Offset(inset, inset),
        size = Size(
            (size.width - strokeWidth).coerceAtLeast(1f),
            (size.height - strokeWidth).coerceAtLeast(1f),
        ),
        cornerRadius = CornerRadius(radiusPx, radiusPx),
        style = Stroke(width = strokeWidth),
    )
}

/**
 * Primary Neural Expressive AI Action Button.
 *
 * - Rotating 4-color rim glow around a deep navy surface (dark) or clean tinted white (light)
 * - Left-aligned 4-color `NeuralSparkleIcon`
 * - Muted calm presentation when API key is not configured
 * - Spring press feedback + `AppHaptics`
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun NeuralGlowButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
    isConfigured: Boolean = true,
    unconfiguredLabel: String = "設定でAPIキーを入力",
    enabled: Boolean = true,
    compact: Boolean = false,
) {
    val isDark = LocalIsDarkTheme.current
    val glowEnabled = LocalNeuralGlowEnabled.current
    val haptics = rememberAppHaptics()
    val interactionSource = remember { MutableInteractionSource() }

    val shouldAnimate = glowEnabled && (isConfigured || isLoading) && enabled
    val rotation by if (shouldAnimate) {
        val transition = rememberInfiniteTransition(label = "neural_btn_rot")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = if (isLoading) 1800 else 6500,
                    easing = LinearEasing,
                ),
                repeatMode = RepeatMode.Restart,
            ),
            label = "neural_btn_angle",
        )
    } else {
        remember { mutableStateOf(35f) }
    }

    val glowIntensity by animateFloatAsState(
        targetValue = when {
            !enabled -> 0.18f
            !isConfigured -> 0.25f
            isLoading -> 1.0f
            glowEnabled -> 0.85f
            else -> 0.52f
        },
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "neural_btn_intensity",
    )

    val surfaceColor = when {
        !isConfigured -> MaterialTheme.colorScheme.surfaceContainerHigh
        isDark -> NeuralColors.DeepNavySurface
        else -> NeuralColors.LightTintSurface
    }
    val contentColor = when {
        !isConfigured -> MaterialTheme.colorScheme.onSurfaceVariant
        isDark -> Color(0xFFF0F4FF)
        else -> Color(0xFF14213D)
    }

    val displayText = when {
        isLoading -> text
        !isConfigured -> unconfiguredLabel
        else -> text
    }

    Box(
        modifier = modifier
            .heightIn(min = if (compact) 44.dp else 48.dp)
            .expressivePressScale(interactionSource, pressedScale = 0.96f)
            .neuralGlowBorder(
                cornerRadius = 100.dp,
                active = isConfigured || isLoading,
                intensity = glowIntensity,
                angleDegrees = rotation,
                isDark = isDark,
                glowEnabled = glowEnabled,
            )
            .clip(CircleShape)
            .background(surfaceColor)
            .clickable(
                enabled = enabled && !isLoading,
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    haptics.selectionTick()
                    onClick()
                },
            )
            .padding(
                horizontal = if (compact) 14.dp else 18.dp,
                vertical = if (compact) 10.dp else 12.dp,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            NeuralSparkleIcon(
                size = if (compact) 18.dp else 20.dp,
                animated = isLoading,
                muted = !isConfigured,
                tint = if (isDark && isConfigured) Color.White else contentColor,
            )
            Text(
                text = displayText,
                style = if (compact) {
                    MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                } else {
                    MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                },
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Full-pill Neural Expressive prompt/search bar.
 *
 * Calm and minimal at rest; raises an animated 4-color glowing border strictly while focused,
 * typing, or actively fetching from AI.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun NeuralPromptBar(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
    isConfigured: Boolean = true,
    enabled: Boolean = true,
    showLeadingSparkle: Boolean = true,
    inputTestTag: String = "neural_prompt_input",
    submitTestTag: String = "neural_prompt_submit",
) {
    val isDark = LocalIsDarkTheme.current
    val glowEnabled = LocalNeuralGlowEnabled.current
    val haptics = rememberAppHaptics()
    var isFocused by remember { mutableStateOf(false) }

    val isActive = !isLoading && (isFocused || value.isNotBlank())
    val shouldAnimate = glowEnabled && isActive

    val rotation by if (shouldAnimate) {
        val transition = rememberInfiniteTransition(label = "neural_prompt_rot")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = 5200,
                    easing = LinearEasing,
                ),
                repeatMode = RepeatMode.Restart,
            ),
            label = "neural_prompt_angle",
        )
    } else {
        remember { mutableStateOf(20f) }
    }

    val glowIntensity by animateFloatAsState(
        targetValue = when {
            isLoading -> 0f
            isActive && isConfigured -> if (glowEnabled) 0.90f else 0.55f
            isActive -> 0.45f
            else -> 0f
        },
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "neural_prompt_glow_alpha",
    )

    val containerBg = when {
        isLoading -> MaterialTheme.colorScheme.surfaceContainerHigh
        isDark && isActive -> NeuralColors.DeepNavySurface
        isDark -> MaterialTheme.colorScheme.surfaceContainerHigh
        isActive -> NeuralColors.LightTintSurface
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val restingOutline = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .neuralGlowBorder(
                cornerRadius = 100.dp,
                active = isActive,
                intensity = glowIntensity,
                angleDegrees = rotation,
                isDark = isDark,
                glowEnabled = glowEnabled,
            )
            .drawWithCache {
                onDrawWithContent {
                    drawContent()
                    if (glowIntensity < 0.08f) {
                        val stroke = 1.dp.toPx()
                        drawRoundRect(
                            color = restingOutline,
                            topLeft = Offset(stroke / 2f, stroke / 2f),
                            size = Size(size.width - stroke, size.height - stroke),
                            cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
                            style = Stroke(width = stroke),
                        )
                    }
                }
            }
            .clip(CircleShape)
            .background(containerBg)
            .padding(start = 16.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (showLeadingSparkle) {
                NeuralSparkleIcon(
                    size = 20.dp,
                    animated = false,
                    muted = isLoading || (!isActive && !isConfigured),
                    tint = if (isDark) Color.White else MaterialTheme.colorScheme.onSurface,
                )
            } else {
                Icon(
                    imageVector = AppIcons.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = if (value.isEmpty() || isLoading) 10.dp else 0.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    enabled = enabled && !isLoading,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = if (isLoading) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            if (value.isNotBlank() && !isLoading) {
                                haptics.selectionTick()
                                onSubmit()
                            }
                        },
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { isFocused = it.isFocused }
                        .testTag(inputTestTag),
                )
            }

            if (value.isNotEmpty() && !isLoading && enabled) {
                IconButton(
                    onClick = {
                        haptics.selectionTick()
                        onValueChange("")
                    },
                    modifier = Modifier.testTag("${inputTestTag}_clear"),
                ) {
                    Icon(
                        imageVector = AppIcons.Close,
                        contentDescription = "入力をクリア",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

/**
 * Clean, high-contrast progress card shown during Gemini spec fetching.
 * Contains zero overlapping orbs or gradient blobs behind text, plus an optional Cancel button.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun NeuralThinkingIndicator(
    statusText: String,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    onCancel: (() -> Unit)? = null,
    cancelTestTag: String = "neural_cancel_button",
) {
    val isDark = LocalIsDarkTheme.current
    val haptics = rememberAppHaptics()

    val containerColor = if (isDark) Color(0xFF121A2E) else Color(0xFFEAF0FF)
    val contentColor = if (isDark) Color(0xFFF2F6FF) else Color(0xFF14213D)
    val indicatorColor = if (isDark) Color(0xFF8AB4F8) else MaterialTheme.colorScheme.primary
    val borderColor = if (isDark) {
        NeuralColors.RimBlue.copy(alpha = 0.34f)
    } else {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = containerColor,
        contentColor = contentColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = 16.dp,
                    end = if (onCancel != null) 8.dp else 16.dp,
                    top = if (compact) 12.dp else 16.dp,
                    bottom = if (compact) 12.dp else 16.dp,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            LoadingIndicator(
                color = indicatorColor,
                modifier = Modifier.size(28.dp),
            )
            Text(
                text = statusText,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                color = contentColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (onCancel != null) {
                TextButton(
                    onClick = {
                        haptics.selectionTick()
                        onCancel()
                    },
                    modifier = Modifier.testTag(cancelTestTag),
                ) {
                    Text(
                        text = "キャンセル",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isDark) Color(0xFFBFD4FF) else MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

/**
 * Animated visibility wrapper around `NeuralThinkingIndicator`.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun NeuralAuroraOverlay(
    visible: Boolean,
    statusText: String,
    modifier: Modifier = Modifier,
    compact: Boolean = true,
    onCancel: (() -> Unit)? = null,
    cancelTestTag: String = "neural_cancel_button",
) {
    val motion = MaterialTheme.motionScheme
    AnimatedVisibility(
        visible = visible,
        enter = expandVertically(motion.defaultSpatialSpec()) + fadeIn(motion.defaultEffectsSpec()),
        exit = shrinkVertically(motion.fastSpatialSpec()) + fadeOut(motion.fastEffectsSpec()),
        modifier = modifier,
    ) {
        NeuralThinkingIndicator(
            statusText = statusText,
            compact = compact,
            onCancel = onCancel,
            cancelTestTag = cancelTestTag,
        )
    }
}

/**
 * Calm, understated AI Draft indicator chip (tappable to confirm/review).
 */
@Composable
fun NeuralAiDraftChip(
    label: String = "AI下書き",
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val chipContentColor = if (isDark) Color(0xFFBFD4FF) else Color(0xFF1D4696)
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (isDark) Color(0xFF17223B) else Color(0xFFEAF0FF),
        contentColor = chipContentColor,
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector = AppIcons.EditNote,
                contentDescription = null,
                tint = chipContentColor,
                modifier = Modifier.size(13.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                maxLines = 1,
            )
        }
    }
}
