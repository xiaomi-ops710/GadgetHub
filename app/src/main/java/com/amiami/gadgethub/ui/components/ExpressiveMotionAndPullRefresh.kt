package com.amiami.gadgethub.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.amiami.gadgethub.ui.haptics.rememberAppHaptics
import com.amiami.gadgethub.ui.icons.AppIcons
import com.amiami.gadgethub.ui.theme.LocalExpressiveMotionEnabled
import com.amiami.gadgethub.ui.theme.LocalIsLowSpecDevice
import com.amiami.gadgethub.util.DevicePerformanceProfile
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Evaluates all motion comfort & API 24-25 / low-RAM safeguards in one place.
 * Returns `true` when expressive motion should be toned down or skipped.
 */
@Composable
fun rememberShouldReduceMotion(): Boolean {
    val context = LocalContext.current
    val expressiveEnabled = LocalExpressiveMotionEnabled.current
    val isLowSpec = LocalIsLowSpecDevice.current
    val systemDisabled = remember(context) {
        DevicePerformanceProfile.isSystemAnimatorDisabled(context)
    }
    val legacyApi = remember { DevicePerformanceProfile.isLegacyApi() }
    return !expressiveEnabled || isLowSpec || systemDisabled || legacyApi
}

/**
 * Signature GadgetHub Material 3 Expressive Pull-to-Refresh container:
 * - Morphs a soft scalloped polygon / pill badge as the user pulls down (`distanceFraction`)
 * - Rotates smoothly with pull distance and fires a crisp haptic tick once when threshold (1.0) is crossed
 * - Seamlessly transitions into M3E [LoadingIndicator] while refreshing
 * - Automatically tones down motion when reduced-motion / low-RAM / legacy API safeguard is active
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressivePullToRefreshBox(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    state: PullToRefreshState = rememberPullToRefreshState(),
    contentAlignment: Alignment = Alignment.TopStart,
    content: @Composable BoxScope.() -> Unit,
) {
    val haptics = rememberAppHaptics()
    val reduceMotion = rememberShouldReduceMotion()
    var thresholdTicked by remember { mutableStateOf(false) }

    val fraction = state.distanceFraction
    LaunchedEffect(fraction, isRefreshing) {
        if (!isRefreshing && fraction >= 1f && !thresholdTicked) {
            thresholdTicked = true
            haptics.selectionTick()
        } else if (fraction < 0.35f && !isRefreshing) {
            thresholdTicked = false
        }
    }

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = {
            haptics.confirm()
            onRefresh()
        },
        state = state,
        modifier = modifier,
        contentAlignment = contentAlignment,
        indicator = {
            ExpressiveMorphingPullIndicator(
                state = state,
                isRefreshing = isRefreshing,
                reduceMotion = reduceMotion,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 10.dp),
            )
        },
        content = content,
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ExpressiveMorphingPullIndicator(
    state: PullToRefreshState,
    isRefreshing: Boolean,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    val pullProgress = state.distanceFraction.coerceIn(0f, 1.45f)
    val visible = isRefreshing || pullProgress > 0.04f
    if (!visible) return

    val targetScale = when {
        isRefreshing -> 1f
        pullProgress <= 0f -> 0f
        else -> (0.42f + (pullProgress.coerceAtMost(1.15f) * 0.58f)).coerceIn(0f, 1.08f)
    }
    val animatedScale by animateFloatAsState(
        targetValue = if (reduceMotion) targetScale.coerceAtMost(1f) else targetScale,
        animationSpec = if (reduceMotion) {
            tween(120)
        } else {
            spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)
        },
        label = "expressive_ptr_scale",
    )

    val translateY = if (isRefreshing) {
        0f
    } else {
        ((pullProgress.coerceAtMost(1.25f) - 0.15f).coerceAtLeast(0f) * 28f)
    }
    val rotationDeg = if (reduceMotion || isRefreshing) 0f else pullProgress * 220f

    val containerColor = if (isRefreshing || pullProgress >= 1f) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerHighest
    }
    val contentColor = if (isRefreshing || pullProgress >= 1f) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.primary
    }

    Box(
        modifier = modifier
            .size(48.dp)
            .graphicsLayer {
                scaleX = animatedScale
                scaleY = animatedScale
                translationY = translateY
                alpha = if (isRefreshing) 1f else (pullProgress * 1.4f).coerceIn(0f, 1f)
            }
            .testTag("expressive_pull_refresh_indicator"),
        contentAlignment = Alignment.Center,
    ) {
        // Soft morphing scalloped polygon container driven continuously by pullProgress
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { rotationZ = rotationDeg },
        ) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val baseRadius = size.minDimension * 0.45f
            val morphFactor = if (isRefreshing) 1f else pullProgress.coerceIn(0f, 1f)
            // Scallop lobes morph gently from subtle circle -> 8-lobe soft cookie -> crisp pill/circle
            val lobeAmp = if (reduceMotion) 0f else baseRadius * 0.12f * sin(morphFactor * PI.toFloat())
            val lobes = 8
            val steps = 64
            val path = Path()
            for (i in 0..steps) {
                val theta = (i.toFloat() / steps) * (2f * PI.toFloat())
                val r = baseRadius + lobeAmp * cos(lobes * theta)
                val x = cx + r * cos(theta)
                val y = cy + r * sin(theta)
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            drawPath(path = path, color = containerColor)
            if (!isRefreshing) {
                val sweep = (pullProgress.coerceIn(0f, 1f) * 300f).coerceAtLeast(24f)
                drawArc(
                    color = contentColor.copy(alpha = 0.28f),
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round),
                )
            }
        }

        AnimatedContent(
            targetState = isRefreshing,
            transitionSpec = {
                (scaleIn(tween(180), initialScale = 0.72f) + fadeIn(tween(180)))
                    .togetherWith(scaleOut(tween(140), targetScale = 0.72f) + fadeOut(tween(140)))
            },
            label = "expressive_ptr_glyph",
        ) { refreshing ->
            if (refreshing) {
                LoadingIndicator(
                    color = contentColor,
                    modifier = Modifier.size(28.dp),
                )
            } else {
                Icon(
                    imageVector = AppIcons.Refresh,
                    contentDescription = "引っ張って更新",
                    tint = contentColor,
                    modifier = Modifier
                        .size(20.dp)
                        .graphicsLayer {
                            rotationZ = if (reduceMotion) 0f else pullProgress * 180f
                        },
                )
            }
        }
    }
}

/**
 * Animates a shape's corner radius softly on press (e.g. squircle <-> circle or rounded card morph).
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun rememberExpressiveMorphShape(
    interactionSource: InteractionSource,
    restingRadius: Dp,
    pressedRadius: Dp,
): Shape {
    val reduceMotion = rememberShouldReduceMotion()
    val pressed by interactionSource.collectIsPressedAsState()
    val radius by animateDpAsState(
        targetValue = if (pressed && !reduceMotion) pressedRadius else restingRadius,
        animationSpec = if (reduceMotion) {
            tween(80)
        } else {
            MaterialTheme.motionScheme.fastSpatialSpec()
        },
        label = "expressive_morph_radius",
    )
    return RoundedCornerShape(radius)
}

/**
 * Smoothly animates an integer counter from 0 (or previous value) to [targetValue] for
 * dashboards and countdown widgets, skipping animation under reduced-motion safeguards.
 */
@Composable
fun rememberAnimatedIntCount(
    targetValue: Int,
    durationMs: Int = 520,
): Int {
    val reduceMotion = rememberShouldReduceMotion()
    val anim = remember { Animatable(if (reduceMotion) targetValue.toFloat() else 0f) }
    LaunchedEffect(targetValue, reduceMotion) {
        if (reduceMotion) {
            anim.snapTo(targetValue.toFloat())
        } else {
            anim.animateTo(
                targetValue = targetValue.toFloat(),
                animationSpec = tween(durationMillis = durationMs, easing = FastOutSlowInEasing),
            )
        }
    }
    return anim.value.roundToInt()
}

/**
 * Compact celebratory check badge with gentle spring pop used on save/copy/update feedback.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveSuccessCheckBadge(
    visible: Boolean,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
) {
    val reduceMotion = rememberShouldReduceMotion()
    val scale by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = if (reduceMotion) {
            tween(100)
        } else {
            spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)
        },
        label = "expressive_success_check_scale",
    )
    if (scale > 0.02f) {
        Surface(
            shape = RoundedCornerShape(50),
            color = containerColor,
            contentColor = contentColor,
            modifier = modifier
                .size(28.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                },
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = AppIcons.Check,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}
