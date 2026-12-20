package com.amiami.gadgethub.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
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
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalToggleButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.rememberSliderState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.amiami.gadgethub.ui.haptics.rememberAppHaptics
import com.amiami.gadgethub.ui.icons.AppIcons

/**
 * Android 16 / Material 3 Expressive grouped segmented list item corner geometry.
 * Outer corners are generous (24dp), adjacent inner corners are crisp (4dp),
 * separated by a 2dp gap showing the background through (zero double borders).
 */
fun segmentedItemShape(
    index: Int,
    count: Int,
    outerRadius: Dp = 24.dp,
    innerRadius: Dp = 4.dp,
): Shape {
    if (count <= 1) return RoundedCornerShape(outerRadius)
    val top = if (index == 0) outerRadius else innerRadius
    val bottom = if (index == count - 1) outerRadius else innerRadius
    return RoundedCornerShape(
        topStart = top,
        topEnd = top,
        bottomStart = bottom,
        bottomEnd = bottom,
    )
}

/**
 * Material 3 Expressive Switch:
 * - Thick track synced to the active accent color (primary / onPrimary).
 * - Unchecked: clean smaller circle thumb (default M3E thumb behavior when thumbContent is null).
 * - Checked: expanded thumb with crisp spring-animated Check icon inside.
 * - Automatically fires API-level-safe toggle haptics on change.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val haptics = rememberAppHaptics()
    val motionScheme = MaterialTheme.motionScheme

    Switch(
        checked = checked,
        onCheckedChange = { next ->
            haptics.toggle(next)
            onCheckedChange(next)
        },
        enabled = enabled,
        modifier = modifier,
        thumbContent = {
            AnimatedContent(
                targetState = checked,
                transitionSpec = {
                    (scaleIn(motionScheme.fastSpatialSpec(), initialScale = 0.5f) +
                        fadeIn(motionScheme.fastEffectsSpec()))
                        .togetherWith(
                            scaleOut(motionScheme.fastSpatialSpec(), targetScale = 0.5f) +
                                fadeOut(motionScheme.fastEffectsSpec()),
                        )
                },
                label = "expressive_switch_thumb",
            ) { isChecked ->
                if (isChecked) {
                    Icon(
                        imageVector = AppIcons.Check,
                        contentDescription = null,
                        modifier = Modifier.size(SwitchDefaults.IconSize),
                    )
                } else {
                    Box(modifier = Modifier.size(0.dp))
                }
            }
        },
        colors = SwitchDefaults.colors(
            checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
            checkedTrackColor = MaterialTheme.colorScheme.primary,
            checkedIconColor = MaterialTheme.colorScheme.primary,
            uncheckedThumbColor = MaterialTheme.colorScheme.outline,
            uncheckedTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            uncheckedBorderColor = MaterialTheme.colorScheme.outline,
        ),
    )
}

/**
 * Material 3 Expressive Connected ButtonGroup with morphing toggle button corners
 * and built-in selection haptic feedback.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun <T> ExpressiveConnectedButtonGroup(
    options: List<T>,
    selectedOption: T,
    labelProvider: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    optionTestTag: (T) -> String = { "" },
    enabledProvider: (T) -> Boolean = { true },
    compact: Boolean = false,
) {
    val haptics = rememberAppHaptics()

    ButtonGroup(
        overflowIndicator = { menuState ->
            ButtonGroupDefaults.OverflowIndicator(menuState = menuState)
        },
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
        modifier = modifier.fillMaxWidth(),
    ) {
        options.forEachIndexed { index, option ->
            val label = labelProvider(option)
            val isSelected = option == selectedOption
            val isEnabled = enabledProvider(option)
            val tag = optionTestTag(option)
            customItem(
                buttonGroupContent = {
                    val shapes = when {
                        options.size <= 1 -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                        index == 0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                        index == options.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                        else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                    }
                    FilledTonalToggleButton(
                        checked = isSelected,
                        enabled = isEnabled,
                        onCheckedChange = { checked ->
                            if (checked && option != selectedOption) {
                                haptics.selectionTick()
                                onSelect(option)
                            }
                        },
                        shapes = shapes,
                        contentPadding = if (compact) {
                            androidx.compose.foundation.layout.PaddingValues(
                                horizontal = 6.dp,
                                vertical = 8.dp,
                            )
                        } else {
                            androidx.compose.material3.ButtonDefaults.ContentPadding
                        },
                        modifier = Modifier
                            .weight(1f)
                            .then(if (tag.isNotBlank()) Modifier.testTag(tag) else Modifier),
                    ) {
                        Text(
                            text = label,
                            style = if (compact) {
                                MaterialTheme.typography.labelMedium
                            } else {
                                MaterialTheme.typography.labelLarge
                            },
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        )
                    }
                },
                menuContent = { menuState ->
                    DropdownMenuItem(
                        text = { Text(label) },
                        enabled = isEnabled,
                        onClick = {
                            haptics.selectionTick()
                            onSelect(option)
                            menuState.dismiss()
                        },
                    )
                },
            )
        }
    }
}

/**
 * Material 3 Expressive FilterChip whose corner radius morphs smoothly with spring motion
 * between rounded-rectangle (unselected) and full pill (selected).
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
) {
    val haptics = rememberAppHaptics()
    val interactionSource = remember { MutableInteractionSource() }
    val cornerRadius by animateDpAsState(
        targetValue = if (selected) 20.dp else 11.dp,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "expressive_chip_corner",
    )

    FilterChip(
        selected = selected,
        onClick = {
            haptics.selectionTick()
            onClick()
        },
        interactionSource = interactionSource,
        label = {
            Text(
                text = label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            )
        },
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        shape = RoundedCornerShape(cornerRadius),
        border = null,
        colors = FilterChipDefaults.filterChipColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
            selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
            selectedTrailingIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
        modifier = modifier.expressivePressScale(interactionSource, pressedScale = 0.96f),
    )
}

/**
 * Material 3 Expressive Slider built on [SliderState]:
 * - Thick rounded track (14dp) with crisp gap around the thumb (`thumbTrackGapSize = 6.dp`).
 * - Vertical pill thumb handle (4dp × 32dp) that smoothly widens on drag/press.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
) {
    val sliderState = rememberSliderState(value, steps, valueRange)
    LaunchedEffect(value) {
        if (kotlin.math.abs(sliderState.value - value) > 0.01f) {
            sliderState.value = value
        }
    }

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isDragged by interactionSource.collectIsDraggedAsState()
    val thumbWidth by animateDpAsState(
        targetValue = if (isPressed || isDragged) 6.dp else 4.dp,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "expressive_slider_thumb_width",
    )
    val thumbHeight by animateDpAsState(
        targetValue = if (isPressed || isDragged) 36.dp else 32.dp,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "expressive_slider_thumb_height",
    )

    val sliderColors = SliderDefaults.colors(
        thumbColor = MaterialTheme.colorScheme.primary,
        activeTrackColor = MaterialTheme.colorScheme.primary,
        inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
        activeTickColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.5f),
        inactiveTickColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
    )

    Slider(
        state = sliderState,
        onValueChange = { nextValue ->
            sliderState.value = nextValue
            onValueChange(nextValue)
        },
        enabled = enabled,
        interactionSource = interactionSource,
        colors = sliderColors,
        thumb = {
            Box(
                modifier = Modifier
                    .width(20.dp)
                    .height(38.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .width(thumbWidth)
                        .height(thumbHeight)
                        .clip(CircleShape)
                        .background(
                            if (enabled) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                            },
                        ),
                )
            }
        },
        track = { state ->
            SliderDefaults.Track(
                sliderState = state,
                enabled = enabled,
                colors = sliderColors,
                drawStopIndicator = null,
                thumbTrackGapSize = 6.dp,
                trackInsideCornerSize = 4.dp,
                modifier = Modifier.height(14.dp),
            )
        },
        modifier = modifier,
    )
}

/**
 * Android 16 / Pixel Settings grouped row item (no outer border, clean 24dp/4dp segmented corners).
 */
@Composable
fun ExpressiveSettingsRow(
    title: String,
    shape: Shape,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    leadingIcon: ImageVector? = null,
    iconContainerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    iconTint: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier
                        .expressivePressScale(interactionSource, pressedScale = 0.985f)
                        .clip(shape)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = androidx.compose.material3.ripple(),
                            onClick = onClick,
                        )
                } else {
                    Modifier
                },
            ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (leadingIcon != null) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(iconContainerColor),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (trailing != null) {
                trailing()
            }
        }
    }
}

/**
 * Material 3 Expressive loading state using [LoadingIndicator].
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveLoadingBox(
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        LoadingIndicator(
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
fun ExpressiveSectionLabel(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier.padding(start = 8.dp, top = 4.dp, bottom = 6.dp),
    )
}
