package com.amiami.gadgethub.ui.components

import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException

/**
 * Registers a [PredictiveBackHandler] and returns a [Modifier] that applies a smooth
 * Material 3 Expressive scale-down, swipe-edge horizontal offset, and corner-rounding
 * preview while dragging on Android 14+ (API 34+).
 *
 * - On gesture cancel, resets cleanly to identity without invoking [onBack].
 * - Respects [rememberShouldReduceMotion] (expressive motion OFF, system animator scale 0,
 *   or low-RAM devices) by bypassing heavy visual transforms while still executing [onBack].
 * - On Android 7.0–13 (API 24–33), behaves cleanly as a standard back handler.
 */
@Composable
fun rememberPredictiveBackModifier(
    enabled: Boolean = true,
    onBack: () -> Unit,
): Modifier {
    val reduceMotion = rememberShouldReduceMotion()
    var backProgress by remember { mutableFloatStateOf(0f) }
    var swipeEdge by remember { mutableIntStateOf(BackEventCompat.EDGE_LEFT) }

    PredictiveBackHandler(enabled = enabled) { progressFlow ->
        try {
            progressFlow.collect { backEvent ->
                swipeEdge = backEvent.swipeEdge
                backProgress = backEvent.progress.coerceIn(0f, 1f)
            }
            backProgress = 0f
            onBack()
        } catch (_: CancellationException) {
            backProgress = 0f
        }
    }

    val density = LocalDensity.current
    val maxShiftPx = with(density) { 24.dp.toPx() }
    val maxElevationPx = with(density) { 12.dp.toPx() }

    return if (!reduceMotion && backProgress > 0.001f) {
        val eased = backProgress * (2f - backProgress) // smooth ease-out quad
        val scale = 1f - (0.08f * eased)
        val direction = if (swipeEdge == BackEventCompat.EDGE_RIGHT) -1f else 1f
        val cornerDp = (28f * eased).dp
        Modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
            translationX = direction * maxShiftPx * eased
            shape = RoundedCornerShape(cornerDp)
            clip = true
            shadowElevation = maxElevationPx * eased
        }
    } else {
        Modifier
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
