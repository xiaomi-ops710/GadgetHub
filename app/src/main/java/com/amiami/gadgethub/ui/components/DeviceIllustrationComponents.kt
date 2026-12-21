package com.amiami.gadgethub.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.amiami.gadgethub.data.DeviceIllustrationPreset
import com.amiami.gadgethub.data.IllustrationCutoutType
import com.amiami.gadgethub.data.IllustrationDeviceType
import com.amiami.gadgethub.data.IllustrationFrameColor
import com.amiami.gadgethub.data.IllustrationFrameStyle
import com.amiami.gadgethub.data.IllustrationOrientation
import com.amiami.gadgethub.ui.haptics.rememberAppHaptics
import com.amiami.gadgethub.ui.icons.AppIcons
import kotlin.math.min

/**
 * Pure vector/Canvas device illustration renderer.
 * Zero disk I/O and zero bitmap allocations — stays razor-sharp at every size (thumbnails to hero)
 * and renders effortlessly on Android 7.0 (API 24) and low-RAM devices.
 */
@Composable
fun DeviceIllustrationCanvas(
    preset: DeviceIllustrationPreset,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
) {
    val semanticsModifier = if (contentDescription != null) {
        modifier.semantics { this.contentDescription = contentDescription }
    } else {
        modifier
    }

    Canvas(modifier = semanticsModifier) {
        if (size.width <= 2f || size.height <= 2f) return@Canvas

        val isTablet = preset.deviceType == IllustrationDeviceType.TABLET
        val isLandscape = preset.orientation == IllustrationOrientation.LANDSCAPE
        val isClassic = preset.frameStyle == IllustrationFrameStyle.CLASSIC

        // Natural hardware aspect ratio (width / height)
        val targetAspect = when {
            !isTablet && !isLandscape -> 0.485f
            !isTablet && isLandscape -> 2.06f
            isTablet && !isLandscape -> 0.72f
            else -> 1.39f
        }

        val availW = size.width * 0.92f
        val availH = size.height * 0.92f
        val availAspect = availW / availH

        val bodyW: Float
        val bodyH: Float
        if (availAspect > targetAspect) {
            bodyH = availH
            bodyW = bodyH * targetAspect
        } else {
            bodyW = availW
            bodyH = bodyW / targetAspect
        }

        val left = (size.width - bodyW) / 2f
        val top = (size.height - bodyH) / 2f
        val shortSide = min(bodyW, bodyH)
        val outerRadius = shortSide * if (isTablet) 0.085f else if (isClassic) 0.145f else 0.18f

        val frameBase = Color(preset.frameColor.frameArgb)
        val frameHighlight = Color(preset.frameColor.frameHighlightArgb)
        val isLightFrame = frameBase.luminance() > 0.55f
        val bezelInnerColor = if (isLightFrame) Color(0xFF20242A) else Color(0xFF0E1014)

        // Subtle side hardware buttons (power + volume)
        val btnThickness = (shortSide * 0.022f).coerceIn(1.1f, 3.2f)
        if (!isLandscape) {
            val rightX = left + bodyW
            drawRoundRect(
                color = frameHighlight.copy(alpha = 0.85f),
                topLeft = Offset(rightX - btnThickness * 0.25f, top + bodyH * 0.22f),
                size = Size(btnThickness, bodyH * 0.12f),
                cornerRadius = CornerRadius(btnThickness, btnThickness),
            )
            drawRoundRect(
                color = frameBase.copy(alpha = 0.92f),
                topLeft = Offset(rightX - btnThickness * 0.25f, top + bodyH * 0.37f),
                size = Size(btnThickness, bodyH * 0.075f),
                cornerRadius = CornerRadius(btnThickness, btnThickness),
            )
        } else {
            drawRoundRect(
                color = frameHighlight.copy(alpha = 0.85f),
                topLeft = Offset(left + bodyW * 0.22f, top - btnThickness * 0.75f),
                size = Size(bodyW * 0.12f, btnThickness),
                cornerRadius = CornerRadius(btnThickness, btnThickness),
            )
        }

        // Outer metallic/anodized frame body
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(frameHighlight, frameBase, frameBase),
                start = Offset(left, top),
                end = Offset(left + bodyW, top + bodyH),
            ),
            topLeft = Offset(left, top),
            size = Size(bodyW, bodyH),
            cornerRadius = CornerRadius(outerRadius, outerRadius),
        )

        // Crisp subtle rim highlight
        val rimStroke = (shortSide * 0.018f).coerceIn(0.8f, 2.2f)
        drawRoundRect(
            color = if (isLightFrame) Color.Black.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.20f),
            topLeft = Offset(left + rimStroke / 2f, top + rimStroke / 2f),
            size = Size(bodyW - rimStroke, bodyH - rimStroke),
            cornerRadius = CornerRadius(outerRadius, outerRadius),
            style = Stroke(width = rimStroke),
        )

        // Inner dark front glass (for full-screen bezel or classic black/white front plate)
        val shellInset = (shortSide * 0.032f).coerceIn(1.2f, 4.2f)
        val frontPlateColor = if (isClassic && isLightFrame) {
            Color(0xFFF6F7FA)
        } else {
            bezelInnerColor
        }
        val plateRadius = (outerRadius - shellInset * 0.65f).coerceAtLeast(2f)
        drawRoundRect(
            color = frontPlateColor,
            topLeft = Offset(left + shellInset, top + shellInset),
            size = Size(bodyW - shellInset * 2f, bodyH - shellInset * 2f),
            cornerRadius = CornerRadius(plateRadius, plateRadius),
        )

        // Screen rect computation
        val sideBezel = shortSide * if (isTablet) 0.062f else if (isClassic) 0.065f else 0.056f
        val endBezel = if (isClassic) {
            shortSide * if (isTablet) 0.135f else 0.205f
        } else {
            sideBezel
        }

        val screenLeft: Float
        val screenTop: Float
        val screenW: Float
        val screenH: Float
        if (isClassic && isLandscape) {
            screenLeft = left + endBezel
            screenTop = top + sideBezel
            screenW = (bodyW - endBezel * 2f).coerceAtLeast(4f)
            screenH = (bodyH - sideBezel * 2f).coerceAtLeast(4f)
        } else {
            screenLeft = left + sideBezel
            screenTop = top + endBezel
            screenW = (bodyW - sideBezel * 2f).coerceAtLeast(4f)
            screenH = (bodyH - endBezel * 2f).coerceAtLeast(4f)
        }

        val screenRadius = if (isClassic) {
            (shortSide * 0.025f).coerceIn(1.5f, 5f)
        } else {
            (outerRadius - sideBezel * 0.72f).coerceAtLeast(3f)
        }

        val screenPath = Path().apply {
            addRoundRect(
                RoundRect(
                    rect = Rect(screenLeft, screenTop, screenLeft + screenW, screenTop + screenH),
                    cornerRadius = CornerRadius(screenRadius, screenRadius),
                ),
            )
        }

        // Clipped screen wallpaper + ambient orbs + subtle reflection + cutout
        clipPath(screenPath) {
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(preset.frameColor.wallpaperTopArgb),
                        Color(preset.frameColor.wallpaperMidArgb),
                        Color(preset.frameColor.wallpaperBottomArgb),
                    ),
                    start = Offset(screenLeft, screenTop),
                    end = Offset(screenLeft + screenW, screenTop + screenH),
                ),
                topLeft = Offset(screenLeft, screenTop),
                size = Size(screenW, screenH),
            )

            // Layered abstract wallpaper orbs
            val orbColor = Color(preset.frameColor.accentOrbArgb)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(orbColor.copy(alpha = 0.55f), Color.Transparent),
                    center = Offset(screenLeft + screenW * 0.28f, screenTop + screenH * 0.34f),
                    radius = min(screenW, screenH) * 0.72f,
                ),
                radius = min(screenW, screenH) * 0.72f,
                center = Offset(screenLeft + screenW * 0.28f, screenTop + screenH * 0.34f),
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = 0.24f), Color.Transparent),
                    center = Offset(screenLeft + screenW * 0.78f, screenTop + screenH * 0.72f),
                    radius = min(screenW, screenH) * 0.60f,
                ),
                radius = min(screenW, screenH) * 0.60f,
                center = Offset(screenLeft + screenW * 0.78f, screenTop + screenH * 0.72f),
            )

            // Subtle diagonal glass highlight
            drawLine(
                color = Color.White.copy(alpha = 0.10f),
                start = Offset(screenLeft + screenW * 0.12f, screenTop),
                end = Offset(screenLeft + screenW * 0.75f, screenTop + screenH),
                strokeWidth = min(screenW, screenH) * 0.18f,
            )

            // Bottom gesture pill for full-screen devices
            if (!isClassic) {
                val barW = screenW * if (isTablet) 0.24f else 0.34f
                val barH = (shortSide * 0.018f).coerceIn(1.2f, 3.2f)
                val barY = screenTop + screenH - barH * 2.4f
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.72f),
                    topLeft = Offset(screenLeft + (screenW - barW) / 2f, barY),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(barH, barH),
                )
            }

            // Front camera cutout (drawn strictly inside full-screen displays)
            val cutoutColor = Color(0xFF0A0C0F)
            val lensTint = Color(0xFF284C72)
            when (preset.effectiveCutout) {
                IllustrationCutoutType.LEFT_PUNCH -> {
                    val r = (shortSide * if (isTablet) 0.022f else 0.033f).coerceIn(1.8f, 6.2f)
                    val cx = screenLeft + screenW * if (isLandscape) 0.12f else 0.19f
                    val cy = screenTop + r * 2.1f
                    drawCircle(color = cutoutColor, radius = r, center = Offset(cx, cy))
                    drawCircle(color = lensTint, radius = r * 0.36f, center = Offset(cx - r * 0.15f, cy - r * 0.15f))
                }

                IllustrationCutoutType.CENTER_PUNCH -> {
                    val r = (shortSide * if (isTablet) 0.022f else 0.033f).coerceIn(1.8f, 6.2f)
                    val cx = screenLeft + screenW / 2f
                    val cy = screenTop + r * 2.1f
                    drawCircle(color = cutoutColor, radius = r, center = Offset(cx, cy))
                    drawCircle(color = lensTint, radius = r * 0.36f, center = Offset(cx - r * 0.15f, cy - r * 0.15f))
                }

                IllustrationCutoutType.TEARDROP -> {
                    val dropW = (shortSide * if (isTablet) 0.10f else 0.17f).coerceIn(7f, 28f)
                    val dropH = (shortSide * if (isTablet) 0.055f else 0.088f).coerceIn(4f, 15f)
                    val cx = screenLeft + screenW / 2f
                    val dropPath = Path().apply {
                        moveTo(cx - dropW * 0.78f, screenTop - 1f)
                        cubicTo(
                            cx - dropW * 0.42f,
                            screenTop,
                            cx - dropW * 0.42f,
                            screenTop + dropH,
                            cx,
                            screenTop + dropH,
                        )
                        cubicTo(
                            cx + dropW * 0.42f,
                            screenTop + dropH,
                            cx + dropW * 0.42f,
                            screenTop,
                            cx + dropW * 0.78f,
                            screenTop - 1f,
                        )
                        close()
                    }
                    drawPath(path = dropPath, color = cutoutColor)
                    val lensR = (dropH * 0.28f).coerceIn(1.4f, 4.5f)
                    drawCircle(
                        color = lensTint,
                        radius = lensR,
                        center = Offset(cx, screenTop + dropH * 0.56f),
                    )
                }

                IllustrationCutoutType.DYNAMIC_ISLAND -> {
                    val pillW = (shortSide * if (isTablet) 0.18f else 0.29f).coerceIn(11f, 46f)
                    val pillH = (shortSide * if (isTablet) 0.045f else 0.072f).coerceIn(3.5f, 12.5f)
                    val pillLeft = screenLeft + (screenW - pillW) / 2f
                    val pillTop = screenTop + pillH * 0.68f
                    drawRoundRect(
                        color = cutoutColor,
                        topLeft = Offset(pillLeft, pillTop),
                        size = Size(pillW, pillH),
                        cornerRadius = CornerRadius(pillH / 2f, pillH / 2f),
                    )
                    val lensR = (pillH * 0.24f).coerceIn(1.1f, 3.4f)
                    drawCircle(
                        color = lensTint,
                        radius = lensR,
                        center = Offset(pillLeft + pillW - pillH * 0.55f, pillTop + pillH / 2f),
                    )
                }

                IllustrationCutoutType.NONE -> Unit
            }
        }

        // Classic bezel hardware accents (earpiece/camera + optional circular home button)
        if (isClassic) {
            val detailColor = if (isLightFrame) Color(0xFF495057) else Color(0xFF5A6270)
            if (!isLandscape) {
                // Top bezel: speaker + camera dot
                val topBezelCenterY = top + (screenTop - top) * 0.56f
                val spkW = bodyW * 0.16f
                val spkH = (shortSide * 0.018f).coerceIn(1.2f, 3.0f)
                drawRoundRect(
                    color = detailColor,
                    topLeft = Offset(left + (bodyW - spkW) / 2f, topBezelCenterY - spkH / 2f),
                    size = Size(spkW, spkH),
                    cornerRadius = CornerRadius(spkH, spkH),
                )
                drawCircle(
                    color = detailColor,
                    radius = (shortSide * 0.017f).coerceIn(1.1f, 3.2f),
                    center = Offset(left + bodyW / 2f - spkW * 0.85f, topBezelCenterY),
                )

                // Bottom bezel: optional circular home button
                if (preset.classicHomeButton) {
                    val bottomCenterY = screenTop + screenH + (top + bodyH - (screenTop + screenH)) * 0.48f
                    val homeR = (endBezel * 0.30f).coerceIn(2.6f, 11f)
                    drawCircle(
                        color = if (isLightFrame) Color(0xFFE3E7EE) else Color(0xFF1A1E24),
                        radius = homeR,
                        center = Offset(left + bodyW / 2f, bottomCenterY),
                    )
                    drawCircle(
                        color = detailColor.copy(alpha = 0.72f),
                        radius = homeR,
                        center = Offset(left + bodyW / 2f, bottomCenterY),
                        style = Stroke(width = (homeR * 0.16f).coerceIn(0.8f, 1.8f)),
                    )
                }
            } else {
                // Landscape classic: camera dot on left bezel, optional home button on right bezel
                val leftCenterX = left + (screenLeft - left) * 0.52f
                drawCircle(
                    color = detailColor,
                    radius = (shortSide * 0.020f).coerceIn(1.2f, 3.4f),
                    center = Offset(leftCenterX, top + bodyH / 2f),
                )
                if (preset.classicHomeButton) {
                    val rightCenterX = screenLeft + screenW + (left + bodyW - (screenLeft + screenW)) * 0.48f
                    val homeR = (endBezel * 0.28f).coerceIn(2.6f, 11f)
                    drawCircle(
                        color = if (isLightFrame) Color(0xFFE3E7EE) else Color(0xFF1A1E24),
                        radius = homeR,
                        center = Offset(rightCenterX, top + bodyH / 2f),
                    )
                    drawCircle(
                        color = detailColor.copy(alpha = 0.72f),
                        radius = homeR,
                        center = Offset(rightCenterX, top + bodyH / 2f),
                        style = Stroke(width = (homeR * 0.16f).coerceIn(0.8f, 1.8f)),
                    )
                }
            }
        }
    }
}

/**
 * Material 3 Expressive modal sheet for creating or editing a pure-vector [DeviceIllustrationPreset].
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DeviceIllustrationBuilderSheet(
    initialPreset: DeviceIllustrationPreset,
    onDismiss: () -> Unit,
    onApply: (DeviceIllustrationPreset) -> Unit,
) {
    val haptics = rememberAppHaptics()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var draft by remember(initialPreset) { mutableStateOf(initialPreset) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .testTag("illustration_builder_sheet"),
        ) {
            // Sticky top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    IconButton(
                        onClick = {
                            haptics.selectionTick()
                            onDismiss()
                        },
                        modifier = Modifier.testTag("illustration_builder_close_button"),
                    ) {
                        Icon(
                            imageVector = AppIcons.Close,
                            contentDescription = "閉じる",
                        )
                    }
                    Text(
                        text = "端末イラストを作成",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Button(
                    onClick = {
                        haptics.confirm()
                        onApply(draft)
                    },
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.testTag("illustration_builder_apply_button"),
                ) {
                    Text("適用")
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Live preview stage
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 18.dp, horizontal = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        DeviceIllustrationCanvas(
                            preset = draft,
                            contentDescription = "端末イラストのライブプレビュー",
                            modifier = Modifier
                                .size(width = 188.dp, height = 136.dp)
                                .testTag("illustration_live_preview"),
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                        ) {
                            Text(
                                text = draft.summaryLabel(),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                            )
                        }
                    }
                }

                // 1-tap curated presets
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "おすすめプリセット",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(end = 8.dp),
                    ) {
                        items(
                            items = DeviceIllustrationPreset.QuickPresets,
                            key = { it.first },
                            contentType = { "quick_preset" },
                        ) { (label, preset) ->
                            val selected = draft == preset
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainer
                                },
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                    },
                                ),
                                onClick = {
                                    haptics.selectionTick()
                                    draft = preset
                                },
                                modifier = Modifier.testTag("illustration_quick_preset_$label"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    DeviceIllustrationCanvas(
                                        preset = preset,
                                        modifier = Modifier.size(width = 28.dp, height = 28.dp),
                                    )
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                    )
                                }
                            }
                        }
                    }
                }

                // Type & Orientation
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "タイプ",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            IllustrationDeviceType.entries.forEachIndexed { index, type ->
                                SegmentedButton(
                                    selected = draft.deviceType == type,
                                    onClick = {
                                        haptics.selectionTick()
                                        draft = draft.copy(deviceType = type)
                                    },
                                    shape = SegmentedButtonDefaults.itemShape(
                                        index = index,
                                        count = IllustrationDeviceType.entries.size,
                                    ),
                                    modifier = Modifier.testTag("illustration_type_${type.name.lowercase()}"),
                                ) {
                                    Text(type.label, maxLines = 1)
                                }
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "向き",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            IllustrationOrientation.entries.forEachIndexed { index, orient ->
                                SegmentedButton(
                                    selected = draft.orientation == orient,
                                    onClick = {
                                        haptics.selectionTick()
                                        draft = draft.copy(orientation = orient)
                                    },
                                    shape = SegmentedButtonDefaults.itemShape(
                                        index = index,
                                        count = IllustrationOrientation.entries.size,
                                    ),
                                    modifier = Modifier.testTag("illustration_orient_${orient.name.lowercase()}"),
                                ) {
                                    Text(orient.label, maxLines = 1)
                                }
                            }
                        }
                    }
                }

                // Frame style
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "フレームスタイル",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        IllustrationFrameStyle.entries.forEachIndexed { index, style ->
                            SegmentedButton(
                                selected = draft.frameStyle == style,
                                onClick = {
                                    haptics.selectionTick()
                                    draft = draft.copy(frameStyle = style)
                                },
                                shape = SegmentedButtonDefaults.itemShape(
                                    index = index,
                                    count = IllustrationFrameStyle.entries.size,
                                ),
                                modifier = Modifier.testTag("illustration_frame_${style.name.lowercase()}"),
                            ) {
                                Text(style.label, maxLines = 1)
                            }
                        }
                    }
                }

                // Classic home button option
                AnimatedVisibility(
                    visible = draft.frameStyle == IllustrationFrameStyle.CLASSIC,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "丸型ホームボタン",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                )
                                Text(
                                    text = "クラシックベゼル下部にボタンを表示",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = draft.classicHomeButton,
                                onCheckedChange = { checked ->
                                    haptics.toggle(checked)
                                    draft = draft.copy(classicHomeButton = checked)
                                },
                                modifier = Modifier.testTag("illustration_classic_home_switch"),
                            )
                        }
                    }
                }

                // Front camera cutout (for Full-Screen style)
                AnimatedVisibility(
                    visible = draft.frameStyle == IllustrationFrameStyle.FULL_SCREEN,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "上部インカメラ形状",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            IllustrationCutoutType.entries.forEach { cutout ->
                                FilterChip(
                                    selected = draft.cutout == cutout,
                                    onClick = {
                                        haptics.selectionTick()
                                        draft = draft.copy(cutout = cutout)
                                    },
                                    label = { Text(cutout.label) },
                                    modifier = Modifier.testTag("illustration_cutout_${cutout.name.lowercase()}"),
                                )
                            }
                        }
                    }
                }

                // Frame color palette
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "フレームカラー",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = draft.frameColor.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        IllustrationFrameColor.entries.forEach { colorPreset ->
                            val selected = draft.frameColor == colorPreset
                            val swatchColor = Color(colorPreset.frameArgb)
                            val checkTint = if (swatchColor.luminance() > 0.55f) Color(0xFF1A1C1E) else Color.White
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .clickable(
                                        role = Role.RadioButton,
                                        onClickLabel = colorPreset.label,
                                    ) {
                                        haptics.selectionTick()
                                        draft = draft.copy(frameColor = colorPreset)
                                    }
                                    .testTag("illustration_color_${colorPreset.name.lowercase()}"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(swatchColor)
                                        .border(
                                            width = if (selected) 2.5.dp else 1.dp,
                                            color = if (selected) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.outlineVariant
                                            },
                                            shape = CircleShape,
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (selected) {
                                        Icon(
                                            imageVector = AppIcons.Check,
                                            contentDescription = "${colorPreset.label}を選択中",
                                            tint = checkTint,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}
