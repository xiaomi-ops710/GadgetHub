package com.amiami.gadgethub.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.amiami.gadgethub.data.DeviceCategory
import com.amiami.gadgethub.ui.haptics.rememberAppHaptics
import com.amiami.gadgethub.ui.icons.AppIcons
import com.amiami.gadgethub.util.DateUtils

fun deviceCategoryIcon(category: DeviceCategory): ImageVector = when (category) {
    DeviceCategory.SMARTPHONE -> AppIcons.Smartphone
    DeviceCategory.TABLET -> AppIcons.Tablet
    DeviceCategory.EARPHONES -> AppIcons.Headphones
    DeviceCategory.SMARTWATCH -> AppIcons.Watch
    DeviceCategory.PC -> AppIcons.Laptop
    DeviceCategory.CANDIDATE -> AppIcons.BookmarkAdd
}

/**
 * Tactile Material 3 Expressive spring scale feedback on press.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
fun Modifier.expressivePressScale(
    interactionSource: InteractionSource,
    pressedScale: Float = 0.97f,
): Modifier = composed {
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "expressive_press_scale",
    )
    graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Unified Android Settings / Material 3 Expressive top-bar icon button.
 * Renders a 40dp circular tonal container inside a full 48dp accessible touch target
 * with circular ripple and tactile spring press scale.
 */
@Composable
fun ExpressiveTopBarIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    iconSize: Dp = 20.dp,
    visualSize: Dp = 40.dp,
    triggerHaptic: Boolean = true,
) {
    val haptics = rememberAppHaptics()
    val interactionSource = remember { MutableInteractionSource() }
    IconButton(
        onClick = {
            if (triggerHaptic) haptics.selectionTick()
            onClick()
        },
        enabled = enabled,
        interactionSource = interactionSource,
        modifier = modifier.expressivePressScale(interactionSource, pressedScale = 0.92f),
    ) {
        Box(
            modifier = Modifier
                .size(visualSize)
                .clip(CircleShape)
                .background(
                    if (enabled) containerColor else containerColor.copy(alpha = 0.48f),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (enabled) contentColor else contentColor.copy(alpha = 0.42f),
                modifier = Modifier.size(iconSize),
            )
        }
    }
}

/**
 * Unified Pixel-style top-right Settings gear button (Material Symbols Rounded 8-tooth gear
 * inside a circular tonal container, keeping a full 48dp accessible touch target).
 */
@Composable
fun SettingsGearActionButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ExpressiveTopBarIconButton(
        icon = AppIcons.Settings,
        contentDescription = "表示とテーマ設定",
        onClick = onClick,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    )
}

/**
 * Minimal geometric smartphone / tablet illustration drawn on Canvas using the device's
 * representative color. Replaces heavy badges and icon clutter with calm hardware clarity.
 */
@Composable
fun MinimalDeviceSilhouette(
    category: DeviceCategory,
    colorHex: Long,
    modifier: Modifier = Modifier,
    height: Dp = 40.dp,
) {
    val bodyColor = Color(colorHex)
    val screenTint = MaterialTheme.colorScheme.surfaceContainerLowest
    val detailColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.22f)
    val width = when (category) {
        DeviceCategory.TABLET -> height * 0.82f
        DeviceCategory.EARPHONES -> height * 0.86f
        DeviceCategory.SMARTWATCH -> height * 0.68f
        DeviceCategory.PC -> height * 1.12f
        else -> height * 0.56f
    }

    Canvas(
        modifier = modifier
            .width(width)
            .height(height),
    ) {
        val w = size.width
        val h = size.height
        if (category == DeviceCategory.PC) {
            val lidW = w * 0.84f
            val lidH = h * 0.62f
            val lidLeft = (w - lidW) / 2f
            val lidTop = h * 0.12f
            val lidR = lidH * 0.12f
            drawRoundRect(
                color = bodyColor,
                topLeft = Offset(lidLeft, lidTop),
                size = Size(lidW, lidH),
                cornerRadius = CornerRadius(lidR, lidR),
            )
            val bezel = (lidH * 0.12f).coerceAtLeast(1.8.dp.toPx())
            drawRoundRect(
                color = screenTint.copy(alpha = 0.88f),
                topLeft = Offset(lidLeft + bezel, lidTop + bezel),
                size = Size(lidW - bezel * 2f, lidH - bezel * 2f),
                cornerRadius = CornerRadius((lidR * 0.5f).coerceAtLeast(1.dp.toPx()), (lidR * 0.5f).coerceAtLeast(1.dp.toPx())),
            )
            val baseH = (h * 0.13f).coerceAtLeast(3.dp.toPx())
            drawRoundRect(
                color = bodyColor.copy(alpha = 0.90f),
                topLeft = Offset(w * 0.03f, lidTop + lidH + h * 0.03f),
                size = Size(w * 0.94f, baseH),
                cornerRadius = CornerRadius(baseH / 2f, baseH / 2f),
            )
            return@Canvas
        }
        if (category == DeviceCategory.SMARTWATCH) {
            val strapW = w * 0.44f
            drawRoundRect(
                color = bodyColor.copy(alpha = 0.65f),
                topLeft = Offset((w - strapW) / 2f, h * 0.04f),
                size = Size(strapW, h * 0.92f),
                cornerRadius = CornerRadius(strapW * 0.25f, strapW * 0.25f),
            )
            val dialR = (minOf(w, h) * 0.37f)
            val cx = w / 2f
            val cy = h / 2f
            drawCircle(color = bodyColor, radius = dialR, center = Offset(cx, cy))
            drawCircle(color = screenTint.copy(alpha = 0.90f), radius = dialR * 0.78f, center = Offset(cx, cy))
            // Minimal watch hands
            drawLine(
                color = bodyColor,
                start = Offset(cx, cy),
                end = Offset(cx, cy - dialR * 0.44f),
                strokeWidth = 1.6.dp.toPx(),
            )
            drawLine(
                color = bodyColor.copy(alpha = 0.75f),
                start = Offset(cx, cy),
                end = Offset(cx + dialR * 0.36f, cy + dialR * 0.14f),
                strokeWidth = 1.4.dp.toPx(),
            )
            return@Canvas
        }
        if (category == DeviceCategory.EARPHONES) {
            val caseW = w * 0.78f
            val caseH = h * 0.62f
            val left = (w - caseW) / 2f
            val top = (h - caseH) / 2f + h * 0.08f
            val r = caseH * 0.34f
            drawRoundRect(
                color = bodyColor,
                topLeft = Offset(left, top),
                size = Size(caseW, caseH),
                cornerRadius = CornerRadius(r, r),
            )
            drawLine(
                color = screenTint.copy(alpha = 0.72f),
                start = Offset(left + 2.dp.toPx(), top + caseH * 0.35f),
                end = Offset(left + caseW - 2.dp.toPx(), top + caseH * 0.35f),
                strokeWidth = 1.4.dp.toPx(),
            )
            // Twin earbud crowns peeking above the case
            val budR = (w * 0.13f).coerceAtLeast(3.dp.toPx())
            drawCircle(color = bodyColor.copy(alpha = 0.88f), radius = budR, center = Offset(w * 0.35f, top - budR * 0.32f))
            drawCircle(color = bodyColor.copy(alpha = 0.88f), radius = budR, center = Offset(w * 0.65f, top - budR * 0.32f))
            drawCircle(color = screenTint.copy(alpha = 0.9f), radius = (w * 0.045f).coerceAtLeast(1.4.dp.toPx()), center = Offset(w / 2f, top + caseH * 0.56f))
            return@Canvas
        }

        val outerRadius = if (category == DeviceCategory.TABLET) w * 0.14f else w * 0.22f
        val bezel = (w * 0.11f).coerceAtLeast(2.dp.toPx())

        drawRoundRect(
            color = bodyColor,
            topLeft = Offset.Zero,
            size = Size(w, h),
            cornerRadius = CornerRadius(outerRadius, outerRadius),
        )

        val innerRadius = (outerRadius - bezel * 0.65f).coerceAtLeast(2f)
        drawRoundRect(
            color = screenTint.copy(alpha = 0.88f),
            topLeft = Offset(bezel, bezel),
            size = Size(w - bezel * 2f, h - bezel * 2f),
            cornerRadius = CornerRadius(innerRadius, innerRadius),
        )

        if (category == DeviceCategory.TABLET) {
            drawCircle(
                color = detailColor,
                radius = (w * 0.045f).coerceAtLeast(1.4.dp.toPx()),
                center = Offset(w / 2f, bezel * 1.9f),
            )
        } else {
            val pillW = w * 0.26f
            val pillH = (h * 0.055f).coerceAtLeast(1.8.dp.toPx())
            drawRoundRect(
                color = detailColor,
                topLeft = Offset((w - pillW) / 2f, bezel * 1.6f),
                size = Size(pillW, pillH),
                cornerRadius = CornerRadius(pillH / 2f, pillH / 2f),
            )
        }

        drawRoundRect(
            color = bodyColor.copy(alpha = 0.45f),
            topLeft = Offset(0.5f, 0.5f),
            size = Size(w - 1f, h - 1f),
            cornerRadius = CornerRadius(outerRadius, outerRadius),
            style = Stroke(width = 1.dp.toPx()),
        )
    }
}

@Composable
fun TonalBadge(
    text: String,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.secondaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onSecondaryContainer,
    icon: ImageVector? = null,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(100),
        color = containerColor,
        contentColor = contentColor,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(13.dp),
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun ColorDotIndicator(
    colorHex: Long,
    modifier: Modifier = Modifier,
    size: Dp = 10.dp,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Color(colorHex)),
    )
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    actionIcon: ImageVector? = null,
    onActionClick: (() -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (actionLabel != null && onActionClick != null) {
            TextButton(onClick = onActionClick) {
                if (actionIcon != null) {
                    Icon(
                        imageVector = actionIcon,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                }
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReturnTargetEditorDialog(
    currentLabel: String,
    currentDateIso: String,
    onDismiss: () -> Unit,
    onConfirm: (label: String, dateIso: String) -> Unit,
) {
    var labelText by remember(currentLabel) { mutableStateOf(currentLabel) }
    var dateIso by remember(currentDateIso) { mutableStateOf(currentDateIso) }
    var showDatePicker by remember { mutableStateOf(false) }
    val haptics = rememberAppHaptics()

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = AppIcons.Today,
                contentDescription = null,
            )
        },
        title = { Text("返却予定の設定") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = labelText,
                    onValueChange = { labelText = it },
                    label = { Text("対象端末・ラベル") },
                    placeholder = { Text("例: メイン端末 返却目標") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("return_label_input"),
                )
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column {
                            Text(
                                text = "返却目標日",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = dateIso.ifBlank { "未設定" }.replace("-", "/"),
                                style = MaterialTheme.typography.titleSmall,
                                color = if (dateIso.isBlank()) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                            )
                        }
                        FilledTonalButton(
                            onClick = { showDatePicker = true },
                            modifier = Modifier.testTag("open_date_picker_button"),
                        ) {
                            Text("日付選択")
                        }
                    }
                }
                if (dateIso.isNotBlank() || labelText.isNotBlank()) {
                    TextButton(
                        onClick = {
                            haptics.selectionTick()
                            onConfirm("", "")
                        },
                        modifier = Modifier.testTag("clear_return_target_button"),
                    ) {
                        Text(
                            text = "未設定に戻す",
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    haptics.confirm()
                    onConfirm(labelText.trim(), dateIso.trim())
                },
                modifier = Modifier.testTag("confirm_return_target_button"),
            ) {
                Text("保存")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("キャンセル")
            }
        },
    )

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = DateUtils.isoDateToUtcMillis(dateIso),
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            dateIso = DateUtils.utcMillisToIsoDate(millis)
                        }
                        showDatePicker = false
                    },
                ) {
                    Text("決定")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("キャンセル")
                }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }
}
