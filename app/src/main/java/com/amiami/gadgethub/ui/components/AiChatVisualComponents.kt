package com.amiami.gadgethub.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.amiami.gadgethub.ui.icons.AppIcons
import com.amiami.gadgethub.util.AiChatImageHelper
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class AuroraColorPair(
    val primary: Color,
    val secondary: Color,
)

// Native Gemini 4-hue thinking aurora cycle (Dark):
// Royal Blue -> Emerald -> Olive Gold -> Plum Violet
private val AuroraDarkCycle = listOf(
    AuroraColorPair(primary = Color(0xFF1546A6), secondary = Color(0xFF2563EB)),
    AuroraColorPair(primary = Color(0xFF0B6B40), secondary = Color(0xFF10855A)),
    AuroraColorPair(primary = Color(0xFF6B5E14), secondary = Color(0xFF8A6818)),
    AuroraColorPair(primary = Color(0xFF542770), secondary = Color(0xFF3E2A8A)),
)

// Crisp, clearly visible 4-hue counterparts for Light theme while preserving text readability:
// Clear Blue -> Emerald Green -> Warm Amber Gold -> Violet Plum
private val AuroraLightCycle = listOf(
    AuroraColorPair(primary = Color(0xFF3B82F6), secondary = Color(0xFF60A5FA)),
    AuroraColorPair(primary = Color(0xFF10B981), secondary = Color(0xFF34D399)),
    AuroraColorPair(primary = Color(0xFFD4B01C), secondary = Color(0xFFF59E0B)),
    AuroraColorPair(primary = Color(0xFF8B5CF6), secondary = Color(0xFFC084FC)),
)

/**
 * Gemini-inspired atmospheric backdrop:
 * - Idle empty screen: pure dark/light canvas with a subtle ambient glow rising from the bottom
 * - While generating (and glow enabled): upper-to-mid radial aurora smoothly crossfading across
 *   blue, emerald green, warm amber gold, and violet plum, melting cleanly into background toward bottom.
 */
@Composable
fun AiChatAtmosphereBackground(
    isDark: Boolean,
    isGenerating: Boolean,
    isEmptyState: Boolean,
    glowEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val baseColor = if (isDark) Color(0xFF000000) else Color(0xFFFAFBFD)

    var colorIndex by remember { mutableIntStateOf(0) }
    LaunchedEffect(isGenerating, glowEnabled) {
        if (isGenerating && glowEnabled) {
            colorIndex = 0
            while (true) {
                delay(2_600L)
                colorIndex = (colorIndex + 1) % AuroraDarkCycle.size
            }
        }
    }

    val cycle = if (isDark) AuroraDarkCycle else AuroraLightCycle
    val activePair = cycle[colorIndex % cycle.size]

    val primaryAurora by animateColorAsState(
        targetValue = activePair.primary,
        animationSpec = tween(durationMillis = 2_450, easing = FastOutSlowInEasing),
        label = "ai_aurora_primary",
    )
    val secondaryAurora by animateColorAsState(
        targetValue = activePair.secondary,
        animationSpec = tween(durationMillis = 2_450, easing = FastOutSlowInEasing),
        label = "ai_aurora_secondary",
    )
    val auroraAlpha by animateFloatAsState(
        targetValue = if (isGenerating && glowEnabled) {
            if (isDark) 0.72f else 0.34f
        } else {
            0f
        },
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "ai_aurora_alpha",
    )
    val bottomGlowAlpha by animateFloatAsState(
        targetValue = when {
            isGenerating && glowEnabled -> 0f
            isEmptyState -> if (isDark) 0.34f else 0.24f
            else -> 0f
        },
        animationSpec = tween(durationMillis = 600),
        label = "ai_bottom_glow_alpha",
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(color = baseColor)

        // Subtle bottom dark-blue / light-blue ambient glow on the initial empty screen
        if (bottomGlowAlpha > 0.01f) {
            val bottomTint = if (isDark) Color(0xFF172C6E) else Color(0xFF93C5FD)
            val radius = maxOf(size.width, size.height) * 0.78f
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        bottomTint.copy(alpha = bottomGlowAlpha),
                        bottomTint.copy(alpha = bottomGlowAlpha * 0.35f),
                        Color.Transparent,
                    ),
                    center = Offset(size.width * 0.5f, size.height * 1.02f),
                    radius = radius,
                ),
            )
        }

        // Upper-to-mid atmospheric aurora that melts smoothly into black/white toward the bottom
        if (auroraAlpha > 0.01f) {
            val primaryRadius = maxOf(size.width, size.height) * 0.84f
            drawRect(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to primaryAurora.copy(alpha = auroraAlpha),
                        0.36f to secondaryAurora.copy(alpha = auroraAlpha * 0.74f),
                        0.68f to primaryAurora.copy(alpha = auroraAlpha * 0.26f),
                        1.0f to Color.Transparent,
                    ),
                    center = Offset(size.width * 0.44f, size.height * 0.14f),
                    radius = primaryRadius,
                ),
            )
            // Soft off-center bloom for multi-dimensional Gemini depth
            drawRect(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to secondaryAurora.copy(alpha = auroraAlpha * 0.62f),
                        0.50f to primaryAurora.copy(alpha = auroraAlpha * 0.22f),
                        1.0f to Color.Transparent,
                    ),
                    center = Offset(size.width * 0.82f, size.height * 0.28f),
                    radius = size.width * 0.92f,
                ),
            )
        }
    }
}

private data class ThinkingDotsFormation(
    val dot0: Offset,
    val dot1: Offset,
    val dot2: Offset,
    val addRotationDeg: Float = 0f,
    val dotScale: Float = 1.0f,
    val driftAmplitude: Float = 0.65f,
    val durationMs: Int = 620,
    val useSpringExpand: Boolean = false,
    val holdMs: Long = 70L,
)

// Dynamic continuous 8-step choreography in dp offsets around (0, 0).
// Every formation keeps all 3 dots separated (minimum condense radius ~2.3dp, never 0),
// rotation adds cumulatively (+720° per full loop) without snapping back, and the rhythm
// alternates snappy inward condenses with bouncy outward expansions (~1.2-1.4s per beat).
private val ThinkingDotFormations = listOf(
    // 0: Wide rising diagonal line (/)
    ThinkingDotsFormation(
        dot0 = Offset(-9.0f, 4.6f),
        dot1 = Offset(0.0f, 0.0f),
        dot2 = Offset(9.0f, -4.6f),
        addRotationDeg = 0f,
        dotScale = 1.0f,
        driftAmplitude = 0.65f,
        durationMs = 600,
        useSpringExpand = false,
        holdMs = 80L,
    ),
    // 1: Flowing horizontal wave across the canvas
    ThinkingDotsFormation(
        dot0 = Offset(-9.2f, 1.5f),
        dot1 = Offset(0.0f, -2.8f),
        dot2 = Offset(9.2f, 1.5f),
        addRotationDeg = 0f,
        dotScale = 1.04f,
        driftAmplitude = 0.72f,
        durationMs = 580,
        useSpringExpand = false,
        holdMs = 60L,
    ),
    // 2: Snappy condense into compact triangle (radius ~2.4dp; 3 distinct dots preserved)
    ThinkingDotsFormation(
        dot0 = Offset(-2.1f, 1.25f),
        dot1 = Offset(0.0f, -2.4f),
        dot2 = Offset(2.1f, 1.25f),
        addRotationDeg = 120f,
        dotScale = 0.78f,
        driftAmplitude = 0.22f,
        durationMs = 520,
        useSpringExpand = false,
        holdMs = 45L,
    ),
    // 3: Spin + big bouncy bloom into upright triangle (∴, radius ~8.8dp; total rot = 360°)
    ThinkingDotsFormation(
        dot0 = Offset(-7.6f, 4.4f),
        dot1 = Offset(0.0f, -8.8f),
        dot2 = Offset(7.6f, 4.4f),
        addRotationDeg = 240f,
        dotScale = 1.12f,
        driftAmplitude = 0.68f,
        durationMs = 740,
        useSpringExpand = true,
        holdMs = 85L,
    ),
    // 4: Second snappy condense (radius ~2.3dp)
    ThinkingDotsFormation(
        dot0 = Offset(-2.0f, 1.18f),
        dot1 = Offset(0.0f, -2.3f),
        dot2 = Offset(2.0f, 1.18f),
        addRotationDeg = 60f,
        dotScale = 0.78f,
        driftAmplitude = 0.20f,
        durationMs = 500,
        useSpringExpand = false,
        holdMs = 45L,
    ),
    // 5: Spin through inverted (▽) into big sideways triangle (▷, total rot = 570° ≡ 210°)
    ThinkingDotsFormation(
        dot0 = Offset(-7.7f, 4.45f),
        dot1 = Offset(0.0f, -8.9f),
        dot2 = Offset(7.7f, 4.45f),
        addRotationDeg = 150f,
        dotScale = 1.12f,
        driftAmplitude = 0.68f,
        durationMs = 740,
        useSpringExpand = true,
        holdMs = 85L,
    ),
    // 6: Sweep open into falling diagonal (\) while completing 720° cumulative rotation
    ThinkingDotsFormation(
        dot0 = Offset(-9.0f, -4.6f),
        dot1 = Offset(0.0f, 0.0f),
        dot2 = Offset(9.0f, 4.6f),
        addRotationDeg = 150f,
        dotScale = 1.02f,
        driftAmplitude = 0.65f,
        durationMs = 660,
        useSpringExpand = true,
        holdMs = 65L,
    ),
    // 7: Soft inverse wave gliding smoothly back to rising diagonal (/)
    ThinkingDotsFormation(
        dot0 = Offset(-9.2f, -1.4f),
        dot1 = Offset(0.0f, 2.6f),
        dot2 = Offset(9.2f, -1.4f),
        addRotationDeg = 0f,
        dotScale = 1.0f,
        driftAmplitude = 0.70f,
        durationMs = 580,
        useSpringExpand = false,
        holdMs = 55L,
    ),
)

/**
 * Dynamic continuous morphing 3-dot Gemini thinking indicator drawn inside a single Canvas.
 *
 * - Never swaps composables or resets dot positions when formations or adjacent text change.
 * - Continuously alternates wide diagonal/wave spreads, snappy inward condenses (never collapsing
 *   to 0), and springy rotating triangular blooms with cumulative rotation and dot scale coupling.
 * - When [glowEnabled] is false, falls back to a calm low-motion horizontal pulse.
 */
@Composable
fun GeminiThinkingDots(
    active: Boolean,
    dotColor: Color,
    glowEnabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val dot0Anim = remember { Animatable(ThinkingDotFormations[0].dot0, Offset.VectorConverter) }
    val dot1Anim = remember { Animatable(ThinkingDotFormations[0].dot1, Offset.VectorConverter) }
    val dot2Anim = remember { Animatable(ThinkingDotFormations[0].dot2, Offset.VectorConverter) }
    val groupRotationAnim = remember { Animatable(0f) }
    val dotScaleAnim = remember { Animatable(1.0f) }
    val driftAmpAnim = remember { Animatable(0.65f) }

    LaunchedEffect(active, glowEnabled) {
        if (!active) return@LaunchedEffect

        if (!glowEnabled) {
            // Calm, minimal-movement subtle horizontal triad when glow/motion effect is OFF
            val calmOffsetSpec = tween<Offset>(durationMillis = 520, easing = FastOutSlowInEasing)
            val calmFloatSpec = tween<Float>(durationMillis = 520, easing = FastOutSlowInEasing)
            coroutineScope {
                launch { dot0Anim.animateTo(Offset(-7.2f, 0f), calmOffsetSpec) }
                launch { dot1Anim.animateTo(Offset(0f, 0f), calmOffsetSpec) }
                launch { dot2Anim.animateTo(Offset(7.2f, 0f), calmOffsetSpec) }
                launch { dotScaleAnim.animateTo(0.95f, calmFloatSpec) }
                launch { driftAmpAnim.animateTo(0f, calmFloatSpec) }
            }
            return@LaunchedEffect
        }

        var formationIdx = 0
        var targetRotation = groupRotationAnim.value
        delay(120L)
        while (true) {
            formationIdx = (formationIdx + 1) % ThinkingDotFormations.size
            val next = ThinkingDotFormations[formationIdx]
            targetRotation += next.addRotationDeg

            val offsetSpec = if (next.useSpringExpand) {
                spring<Offset>(
                    dampingRatio = 0.72f,
                    stiffness = Spring.StiffnessLow,
                )
            } else {
                tween<Offset>(durationMillis = next.durationMs, easing = FastOutSlowInEasing)
            }
            val rotSpec = if (next.useSpringExpand) {
                spring<Float>(
                    dampingRatio = 0.78f,
                    stiffness = Spring.StiffnessLow,
                )
            } else {
                tween<Float>(durationMillis = next.durationMs, easing = FastOutSlowInEasing)
            }
            val scaleSpec = if (next.useSpringExpand) {
                spring<Float>(
                    dampingRatio = 0.72f,
                    stiffness = Spring.StiffnessLow,
                )
            } else {
                tween<Float>(durationMillis = next.durationMs, easing = FastOutSlowInEasing)
            }

            coroutineScope {
                launch { dot0Anim.animateTo(next.dot0, offsetSpec) }
                launch { dot1Anim.animateTo(next.dot1, offsetSpec) }
                launch { dot2Anim.animateTo(next.dot2, offsetSpec) }
                launch { dotScaleAnim.animateTo(next.dotScale, scaleSpec) }
                launch { driftAmpAnim.animateTo(next.driftAmplitude, tween(next.durationMs)) }
                if (next.addRotationDeg != 0f) {
                    launch { groupRotationAnim.animateTo(targetRotation, rotSpec) }
                }
            }
            if (next.holdMs > 0L) {
                delay(next.holdMs)
            }
        }
    }

    val driftPhase by if (active) {
        val transition = rememberInfiniteTransition(label = "gemini_dots_drift")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = if (glowEnabled) 1_650 else 1_900,
                    easing = LinearEasing,
                ),
                repeatMode = RepeatMode.Restart,
            ),
            label = "gemini_dots_drift_phase",
        )
    } else {
        remember { mutableStateOf(0f) }
    }

    Box(
        modifier = modifier
            .size(26.dp)
            .testTag("ai_thinking_dots"),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val baseRadius = 1.65.dp.toPx() // 3.3.dp crisp dot diameter
            val rotRad = groupRotationAnim.value * (PI / 180.0)
            val cosR = cos(rotRad).toFloat()
            val sinR = sin(rotRad).toFloat()
            val currentDriftAmp = driftAmpAnim.value
            val formationScale = dotScaleAnim.value

            val basePositions = arrayOf(dot0Anim.value, dot1Anim.value, dot2Anim.value)
            for (i in 0 until 3) {
                val p = basePositions[i]
                // Rotate current formation around (0, 0) using cumulative angle
                val rx = p.x * cosR - p.y * sinR
                val ry = p.x * sinR + p.y * cosR

                val phaseOffset = i * 2.094395f // 120° phase shift per dot
                val wave = ((sin(driftPhase + phaseOffset) + 1f) * 0.5f)

                val driftX = if (glowEnabled) cos(driftPhase + phaseOffset * 0.9f) * currentDriftAmp else 0f
                val driftY = if (glowEnabled) sin(driftPhase * 1.15f + phaseOffset) * (currentDriftAmp * 1.1f) else 0f

                val scale = if (glowEnabled) {
                    (formationScale * (0.93f + 0.14f * wave)).coerceIn(0.72f, 1.22f)
                } else {
                    0.88f + 0.14f * wave
                }
                val alpha = if (glowEnabled) {
                    0.82f + 0.18f * wave
                } else {
                    0.42f + 0.52f * wave
                }

                drawCircle(
                    color = dotColor.copy(alpha = alpha.coerceIn(0.35f, 1f)),
                    radius = baseRadius * scale,
                    center = Offset(
                        x = cx + (rx + driftX).dp.toPx(),
                        y = cy + (ry + driftY).dp.toPx(),
                    ),
                )
            }
        }
    }
}

/**
 * Collapsible "思考プロセス" disclosure shown ONLY when actual thought text was returned by Gemini.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CollapsibleThoughtSection(
    thoughtText: String,
    isDark: Boolean,
    modifier: Modifier = Modifier,
) {
    if (thoughtText.isBlank()) return
    var expanded by remember(thoughtText) { mutableStateOf(false) }
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "thought_chevron_rot",
    )
    val mutedColor = if (isDark) Color(0xFF9AA3B2) else MaterialTheme.colorScheme.onSurfaceVariant
    val panelColor = if (isDark) Color(0xFF15171C) else MaterialTheme.colorScheme.surfaceContainerLow

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(12.dp))
                .clickable { expanded = !expanded }
                .padding(horizontal = 4.dp, vertical = 6.dp)
                .testTag("ai_thought_toggle"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = "思考プロセス",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                color = mutedColor,
            )
            Icon(
                imageVector = AppIcons.KeyboardArrowDown,
                contentDescription = if (expanded) "思考プロセスを閉じる" else "思考プロセスを開く",
                tint = mutedColor,
                modifier = Modifier
                    .size(18.dp)
                    .graphicsLayer { rotationZ = chevronRotation },
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) +
                fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()),
            exit = shrinkVertically(MaterialTheme.motionScheme.fastSpatialSpec()) +
                fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()),
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = panelColor,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = thoughtText,
                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 20.sp),
                    color = mutedColor,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                )
            }
        }
    }
}

/**
 * Clean lightweight Markdown renderer for AI answers:
 * supports headings (#/##/###), horizontal rules (--- / ***), bold (**text**),
 * inline code (`code`), bullet & numbered lists, and fenced code blocks (```).
 */
@Composable
fun AiChatMarkdownContent(
    text: String,
    textColor: Color,
    mutedColor: Color,
    codeBgColor: Color,
    modifier: Modifier = Modifier,
) {
    val blocks = remember(text) { parseMarkdownBlocks(text) }

    Column(
        modifier = modifier.fillMaxWidth(),
    ) {
        blocks.forEachIndexed { index, block ->
            if (index > 0) {
                val prev = blocks[index - 1]
                val spacerHeight = when {
                    block is MarkdownBlock.Divider || prev is MarkdownBlock.Divider -> 0.dp
                    block is MarkdownBlock.BulletItem && prev is MarkdownBlock.BulletItem -> 6.dp
                    block is MarkdownBlock.Heading -> 14.dp
                    else -> 11.dp
                }
                if (spacerHeight > 0.dp) {
                    Spacer(modifier = Modifier.height(spacerHeight))
                }
            }

            when (block) {
                is MarkdownBlock.Divider -> {
                    HorizontalDivider(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        thickness = 1.dp,
                        color = textColor.copy(alpha = 0.14f),
                    )
                }

                is MarkdownBlock.Heading -> {
                    Text(
                        text = buildInlineAnnotatedString(block.text, textColor, codeBgColor),
                        style = when (block.level) {
                            1 -> MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold)
                            2 -> MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                            else -> MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                        },
                        color = textColor,
                    )
                }

                is MarkdownBlock.Paragraph -> {
                    Text(
                        text = buildInlineAnnotatedString(block.text, textColor, codeBgColor),
                        style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 26.sp),
                        color = textColor,
                    )
                }

                is MarkdownBlock.BulletItem -> {
                    val isDotMarker = block.marker == "・"
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = if (isDotMarker) 2.dp else 4.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Text(
                            text = block.marker,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                lineHeight = 26.sp,
                                fontWeight = if (isDotMarker) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = mutedColor,
                            modifier = Modifier.padding(end = if (isDotMarker) 6.dp else 8.dp),
                        )
                        Text(
                            text = buildInlineAnnotatedString(block.text, textColor, codeBgColor),
                            style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 26.sp),
                            color = textColor,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                is MarkdownBlock.CodeBlock -> {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = codeBgColor,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            if (block.language.isNotBlank()) {
                                Text(
                                    text = block.language,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = mutedColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text(
                                text = block.code,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    lineHeight = 19.sp,
                                ),
                                color = textColor,
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                            )
                        }
                    }
                }
            }
        }
    }
}

private sealed interface MarkdownBlock {
    data object Divider : MarkdownBlock
    data class Heading(val level: Int, val text: String) : MarkdownBlock
    data class Paragraph(val text: String) : MarkdownBlock
    data class BulletItem(val marker: String, val text: String) : MarkdownBlock
    data class CodeBlock(val language: String, val code: String) : MarkdownBlock
}

private val horizontalRuleRegex = Regex("""^([-*_])(?:\s*\1){2,}$""")
private val numberedListRegex = Regex("""^(\d+\.)\s+(.+)$""")
private val headingRegex = Regex("""^(#{1,3})\s+(.+)$""")
private val bulletRegex = Regex("""^[-*•・]\s+(.+)$""")

private fun parseMarkdownBlocks(raw: String): List<MarkdownBlock> {
    val lines = raw.replace("\r\n", "\n").split('\n')
    val blocks = mutableListOf<MarkdownBlock>()
    val paragraphLines = mutableListOf<String>()
    var inCodeFence = false
    var codeLang = ""
    val codeLines = mutableListOf<String>()

    fun flushParagraph() {
        if (paragraphLines.isNotEmpty()) {
            blocks += MarkdownBlock.Paragraph(paragraphLines.joinToString("\n"))
            paragraphLines.clear()
        }
    }

    for (line in lines) {
        val trimmed = line.trim()
        if (trimmed.startsWith("```")) {
            if (!inCodeFence) {
                flushParagraph()
                inCodeFence = true
                codeLang = trimmed.removePrefix("```").trim()
                codeLines.clear()
            } else {
                blocks += MarkdownBlock.CodeBlock(
                    language = codeLang,
                    code = codeLines.joinToString("\n"),
                )
                inCodeFence = false
                codeLang = ""
                codeLines.clear()
            }
            continue
        }

        if (inCodeFence) {
            codeLines += line
            continue
        }

        if (trimmed.isEmpty()) {
            flushParagraph()
            continue
        }

        if (horizontalRuleRegex.matches(trimmed)) {
            flushParagraph()
            blocks += MarkdownBlock.Divider
            continue
        }

        val headingMatch = headingRegex.matchEntire(trimmed)
        if (headingMatch != null) {
            flushParagraph()
            blocks += MarkdownBlock.Heading(
                level = headingMatch.groupValues[1].length,
                text = headingMatch.groupValues[2].trim(),
            )
            continue
        }

        val bulletMatch = bulletRegex.matchEntire(trimmed)
        if (bulletMatch != null) {
            flushParagraph()
            blocks += MarkdownBlock.BulletItem(
                marker = "・",
                text = bulletMatch.groupValues[1].trim(),
            )
            continue
        }

        val numberMatch = numberedListRegex.matchEntire(trimmed)
        if (numberMatch != null) {
            flushParagraph()
            blocks += MarkdownBlock.BulletItem(
                marker = numberMatch.groupValues[1],
                text = numberMatch.groupValues[2].trim(),
            )
            continue
        }

        paragraphLines += trimmed
    }

    if (inCodeFence && codeLines.isNotEmpty()) {
        blocks += MarkdownBlock.CodeBlock(language = codeLang, code = codeLines.joinToString("\n"))
    }
    flushParagraph()
    return blocks
}

private val inlineTokenRegex = Regex("""(\*\*[^*]+\*\*|`[^`]+`)""")

private fun buildInlineAnnotatedString(
    input: String,
    textColor: Color,
    codeBgColor: Color,
): AnnotatedString = buildAnnotatedString {
    var cursor = 0
    for (match in inlineTokenRegex.findAll(input)) {
        if (match.range.first > cursor) {
            append(input.substring(cursor, match.range.first))
        }
        val token = match.value
        when {
            token.startsWith("**") && token.endsWith("**") && token.length > 4 -> {
                withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = textColor)) {
                    append(token.substring(2, token.length - 2))
                }
            }
            token.startsWith("`") && token.endsWith("`") && token.length > 2 -> {
                withStyle(
                    SpanStyle(
                        fontFamily = FontFamily.Monospace,
                        background = codeBgColor,
                        color = textColor,
                    ),
                ) {
                    append(" ${token.substring(1, token.length - 1)} ")
                }
            }
            else -> append(token)
        }
        cursor = match.range.last + 1
    }
    if (cursor < input.length) {
        append(input.substring(cursor))
    }
}

/**
 * Displays saved local chat photo thumbnails above a sent user bubble.
 */
@Composable
fun ChatMessageImageRow(
    imagePaths: List<String>,
    modifier: Modifier = Modifier,
) {
    if (imagePaths.isEmpty()) return
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        imagePaths.take(3).forEach { path ->
            val bitmap by produceState<Bitmap?>(initialValue = null, key1 = path) {
                value = AiChatImageHelper.decodeThumbnailFromPath(path)
            }
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center,
            ) {
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap!!.asImageBitmap(),
                        contentDescription = "添付画像",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Icon(
                        imageVector = AppIcons.PhotoLibrary,
                        contentDescription = "添付画像",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
    }
}
