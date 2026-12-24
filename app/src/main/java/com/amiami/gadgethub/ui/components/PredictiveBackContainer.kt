package com.amiami.gadgethub.ui.components

import android.os.Build
import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.amiami.gadgethub.ui.theme.LocalIsLowSpecDevice
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Computed draw-phase transform values for a Predictive Back gesture frame.
 */
data class PredictiveBackTransform(
    val scale: Float,
    val translationX: Float,
    val elevationPx: Float,
    val cornerBucket: Int,
    val isActive: Boolean,
) {
    companion object {
        val Identity = PredictiveBackTransform(
            scale = 1f,
            translationX = 0f,
            elevationPx = 0f,
            cornerBucket = 0,
            isActive = false,
        )
    }
}

/**
 * Pure, unit-testable math & safety rules for Predictive Back visual transforms.
 */
object PredictiveBackMotionMath {
    const val MIN_PREDICTIVE_BACK_API = 34
    const val MAX_SCALE_REDUCTION = 0.08f
    const val MAX_SHIFT_DP = 24f
    const val MAX_ELEVATION_DP = 12f
    const val CORNER_BUCKET_COUNT = 14
    const val CORNER_STEP_DP = 2

    fun shouldEnableVisualTransform(
        sdkInt: Int = Build.VERSION.SDK_INT,
        reduceMotion: Boolean,
        isLowRamDevice: Boolean,
    ): Boolean = sdkInt >= MIN_PREDICTIVE_BACK_API && !reduceMotion && !isLowRamDevice

    fun clampProgress(rawProgress: Float): Float {
        if (!rawProgress.isFinite()) return 0f
        return rawProgress.coerceIn(0f, 1f)
    }

    /**
     * Suppresses sub-pixel finger micro-tremors with a deadband and gentle low-pass filter
     * while snapping cleanly to 0f and 1f endpoints.
     */
    fun smoothProgress(
        previous: Float,
        incoming: Float,
        deadband: Float = 0.002f,
        alpha: Float = 0.48f,
    ): Float {
        val cleanIncoming = clampProgress(incoming)
        val cleanPrev = clampProgress(previous)
        if (cleanIncoming <= 0.0005f) return 0f
        if (cleanIncoming >= 0.999f) return 1f
        val delta = cleanIncoming - cleanPrev
        if (abs(delta) < deadband) return cleanPrev
        return (cleanPrev + delta * alpha.coerceIn(0.1f, 1f)).coerceIn(0f, 1f)
    }

    fun computeTransform(
        progress: Float,
        swipeEdge: Int,
        maxShiftPx: Float,
        maxElevationPx: Float,
        enableVisualTransform: Boolean,
    ): PredictiveBackTransform {
        if (!enableVisualTransform) return PredictiveBackTransform.Identity
        val p = clampProgress(progress)
        if (p <= 0.001f) return PredictiveBackTransform.Identity

        val eased = p * (2f - p) // smooth ease-out quad
        val scale = 1f - (MAX_SCALE_REDUCTION * eased)
        val direction = if (swipeEdge == BackEventCompat.EDGE_RIGHT) -1f else 1f
        // Snap translation to integer pixels to prevent sub-pixel resampling shimmer
        val translationX = (direction * maxShiftPx * eased).roundToInt().toFloat()
        val elevationPx = maxElevationPx * eased
        val cornerBucket = (eased * CORNER_BUCKET_COUNT)
            .roundToInt()
            .coerceIn(0, CORNER_BUCKET_COUNT)
        return PredictiveBackTransform(
            scale = scale,
            translationX = translationX,
            elevationPx = elevationPx,
            cornerBucket = cornerBucket,
            isActive = true,
        )
    }
}

private val PrecomputedCornerShapes: Array<RoundedCornerShape> = Array(
    PredictiveBackMotionMath.CORNER_BUCKET_COUNT + 1,
) { index ->
    RoundedCornerShape((index * PredictiveBackMotionMath.CORNER_STEP_DP).dp)
}

/**
 * Registers a [PredictiveBackHandler] and returns a draw-phase-only [Modifier] that applies a
 * jitter-free Material 3 Expressive scale-down, swipe-edge horizontal offset, and corner-rounding
 * preview while dragging on Android 14+ (API 34+).
 *
 * Anti-jitter guarantees:
 * 1. Progress & swipe edge are NEVER read during Composition — only inside [Modifier.graphicsLayer]
 *    (draw phase), completely eliminating per-frame recomposition and re-layout.
 * 2. Applies [CompositingStrategy.Offscreen] while actively dragging so the entire subtree scales
 *    as a single GPU texture without per-glyph text re-hinting or baseline trembling, restoring
 *    [CompositingStrategy.Auto] when idle.
 * 3. Uses pre-allocated quantized [RoundedCornerShape] buckets (zero per-frame allocations) and
 *    deadband-smoothed progress + smooth spring recovery on cancel.
 * 4. Safely bypasses offscreen/scale transforms on API 24–33, low-RAM devices, or reduced-motion
 *    settings while still handling back navigation reliably.
 */
@Composable
fun rememberPredictiveBackModifier(
    enabled: Boolean = true,
    onBack: () -> Unit,
): Modifier {
    val reduceMotion = rememberShouldReduceMotion()
    val isLowSpec = LocalIsLowSpecDevice.current
    val enableVisualTransform = remember(reduceMotion, isLowSpec) {
        PredictiveBackMotionMath.shouldEnableVisualTransform(
            sdkInt = Build.VERSION.SDK_INT,
            reduceMotion = reduceMotion,
            isLowRamDevice = isLowSpec,
        )
    }

    val latestOnBack by rememberUpdatedState(onBack)
    val latestEnableVisual by rememberUpdatedState(enableVisualTransform)
    val progressAnim = remember { Animatable(0f) }
    val swipeEdgeState = remember { mutableIntStateOf(BackEventCompat.EDGE_LEFT) }
    val recoveryScope = rememberCoroutineScope()
    val recoveryJobHolder = remember { arrayOfNulls<Job>(1) }

    PredictiveBackHandler(enabled = enabled) { progressFlow ->
        recoveryJobHolder[0]?.cancel()
        recoveryJobHolder[0] = null
        try {
            progressFlow.collect { backEvent ->
                if (latestEnableVisual) {
                    swipeEdgeState.intValue = backEvent.swipeEdge
                    val smoothed = PredictiveBackMotionMath.smoothProgress(
                        previous = progressAnim.value,
                        incoming = backEvent.progress,
                    )
                    progressAnim.snapTo(smoothed)
                }
            }
            latestOnBack()
            if (latestEnableVisual && progressAnim.value > 0f) {
                // Smoothly settle back to identity if the host composable remains mounted
                // (e.g., Settings sub-page pop); auto-cancels if the screen exits composition.
                recoveryJobHolder[0] = recoveryScope.launch {
                    progressAnim.animateTo(
                        targetValue = 0f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMedium,
                        ),
                    )
                }
            }
        } catch (_: CancellationException) {
            if (latestEnableVisual && progressAnim.value > 0f) {
                recoveryJobHolder[0] = recoveryScope.launch {
                    progressAnim.animateTo(
                        targetValue = 0f,
                        animationSpec = spring(
                            dampingRatio = 0.85f,
                            stiffness = 420f,
                        ),
                    )
                }
            }
        }
    }

    val density = LocalDensity.current
    val maxShiftPx = remember(density) { with(density) { PredictiveBackMotionMath.MAX_SHIFT_DP.dp.toPx() } }
    val maxElevationPx = remember(density) { with(density) { PredictiveBackMotionMath.MAX_ELEVATION_DP.dp.toPx() } }

    return remember(enableVisualTransform, maxShiftPx, maxElevationPx) {
        if (!enableVisualTransform) {
            Modifier
        } else {
            Modifier.graphicsLayer {
                val transform = PredictiveBackMotionMath.computeTransform(
                    progress = progressAnim.value,
                    swipeEdge = swipeEdgeState.intValue,
                    maxShiftPx = maxShiftPx,
                    maxElevationPx = maxElevationPx,
                    enableVisualTransform = true,
                )
                if (transform.isActive) {
                    compositingStrategy = CompositingStrategy.Offscreen
                    scaleX = transform.scale
                    scaleY = transform.scale
                    translationX = transform.translationX
                    shape = PrecomputedCornerShapes[transform.cornerBucket]
                    clip = transform.cornerBucket > 0
                    shadowElevation = transform.elevationPx
                } else {
                    compositingStrategy = CompositingStrategy.Auto
                    scaleX = 1f
                    scaleY = 1f
                    translationX = 0f
                    shape = RectangleShape
                    clip = false
                    shadowElevation = 0f
                }
            }
        }
    }
}

/**
 * Container wrapper variant of [rememberPredictiveBackModifier].
 */
@Composable
fun PredictiveBackContainer(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    val predictiveModifier = rememberPredictiveBackModifier(
        enabled = enabled,
        onBack = onBack,
    )
    Box(
        modifier = modifier
            .fillMaxSize()
            .then(predictiveModifier),
    ) {
        content()
    }
}
