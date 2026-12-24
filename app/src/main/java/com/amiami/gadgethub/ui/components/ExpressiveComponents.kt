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
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilledTonalToggleButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SplitButtonDefaults
import androidx.compose.material3.SplitButtonLayout
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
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
 * Material 3 (1.5.0) Expressive FilterChip using official [FilterChipDefaults.shapes]
 * ([androidx.compose.material3.ChipShapes]) so corner geometry morphs natively across
 * unselected, pressed, and selected states.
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
        shapes = FilterChipDefaults.shapes(
            shape = RoundedCornerShape(11.dp),
            selectedShape = CircleShape,
            pressedShape = RoundedCornerShape(16.dp),
        ),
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
 * Pure, unit-testable helper for usage months wheel selection bounds and parsing.
 */
object UsageMonthsPickerHelper {
    const val MAX_MONTHS = 60

    fun buildOptions(maxMonths: Int = MAX_MONTHS): List<String> {
        val safeMax = maxMonths.coerceAtLeast(1)
        return buildList(safeMax + 1) {
            add("自動")
            for (m in 1..safeMax) {
                add("${m}か月")
            }
        }
    }

    fun parseIndex(rawText: String, maxMonths: Int = MAX_MONTHS): Int {
        val safeMax = maxMonths.coerceAtLeast(1)
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) return 0
        val parsed = trimmed.toIntOrNull() ?: return 0
        return parsed.coerceIn(0, safeMax)
    }

    fun indexToText(index: Int, maxMonths: Int = MAX_MONTHS): String {
        val safeMax = maxMonths.coerceAtLeast(1)
        val clamped = index.coerceIn(0, safeMax)
        return if (clamped <= 0) "" else clamped.toString()
    }
}

/**
 * Crash-proof Material 3 Expressive bounded snap-wheel picker with accessible `-`/`+` steppers.
 * Uses a strictly bounded [LazyColumn] height (`156.dp`) so it never throws unbounded/0-height
 * constraint crashes inside scrollable [ModalBottomSheet] + [AnimatedVisibility] containers.
 */
@Composable
fun ExpressiveScrollField(
    label: String,
    options: List<String>,
    selectedIndex: Int,
    onSelectedIndexChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    if (options.isEmpty()) return
    val clampedIndex = selectedIndex.coerceIn(0, options.lastIndex)
    val haptics = rememberAppHaptics()
    val coroutineScope = rememberCoroutineScope()
    val itemHeight = 44.dp
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = clampedIndex)
    val snapFling = rememberSnapFlingBehavior(lazyListState = listState)

    LaunchedEffect(clampedIndex, options.size) {
        if (!listState.isScrollInProgress && listState.firstVisibleItemIndex != clampedIndex) {
            listState.scrollToItem(clampedIndex)
        }
    }

    LaunchedEffect(listState, options.size, enabled) {
        snapshotFlow { listState.isScrollInProgress }
            .distinctUntilChanged()
            .filter { !it }
            .collect {
                if (!enabled) return@collect
                val layoutInfo = listState.layoutInfo
                val centerY = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2
                val centeredItem = layoutInfo.visibleItemsInfo.minByOrNull { item ->
                    kotlin.math.abs((item.offset + item.size / 2) - centerY)
                }
                val resolved = (centeredItem?.index ?: listState.firstVisibleItemIndex)
                    .coerceIn(0, options.lastIndex)
                if (resolved != selectedIndex.coerceIn(0, options.lastIndex)) {
                    haptics.selectionTick()
                    onSelectedIndexChange(resolved)
                }
            }
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilledTonalIconButton(
                onClick = {
                    val next = (clampedIndex - 1).coerceAtLeast(0)
                    if (next != clampedIndex) {
                        haptics.selectionTick()
                        onSelectedIndexChange(next)
                        coroutineScope.launch { listState.animateScrollToItem(next) }
                    }
                },
                enabled = enabled && clampedIndex > 0,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ),
                modifier = Modifier.testTag("scroll_field_decrement"),
            ) {
                Icon(
                    imageVector = AppIcons.Remove,
                    contentDescription = "${label}を1つ減らす",
                    modifier = Modifier.size(18.dp),
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(156.dp),
                contentAlignment = Alignment.Center,
            ) {
                // Center highlight pill behind active option
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(itemHeight)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)),
                )

                LazyColumn(
                    state = listState,
                    flingBehavior = snapFling,
                    userScrollEnabled = enabled,
                    contentPadding = PaddingValues(vertical = 56.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    itemsIndexed(
                        items = options,
                        key = { idx, _ -> idx },
                    ) { index, text ->
                        val isSelected = index == clampedIndex
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(itemHeight)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(enabled = enabled) {
                                    if (index != clampedIndex) {
                                        haptics.selectionTick()
                                        onSelectedIndexChange(index)
                                    }
                                    coroutineScope.launch { listState.animateScrollToItem(index) }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = text,
                                style = if (isSelected) {
                                    MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum",
                                    )
                                } else {
                                    MaterialTheme.typography.bodyMedium.copy(
                                        fontFeatureSettings = "tnum",
                                    )
                                },
                                color = when {
                                    !enabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                                    isSelected -> MaterialTheme.colorScheme.onPrimaryContainer
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            FilledTonalIconButton(
                onClick = {
                    val next = (clampedIndex + 1).coerceAtMost(options.lastIndex)
                    if (next != clampedIndex) {
                        haptics.selectionTick()
                        onSelectedIndexChange(next)
                        coroutineScope.launch { listState.animateScrollToItem(next) }
                    }
                },
                enabled = enabled && clampedIndex < options.lastIndex,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ),
                modifier = Modifier.testTag("scroll_field_increment"),
            ) {
                Icon(
                    imageVector = AppIcons.Add,
                    contentDescription = "${label}を1つ増やす",
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

data class SplitActionMenuItem(
    val label: String,
    val icon: ImageVector? = null,
    val testTag: String = "",
    val onClick: () -> Unit,
)

/**
 * Material 3 (1.5.0) [SplitButtonLayout] with primary leading action and dropdown trailing button.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveSplitActionButton(
    primaryLabel: String,
    onPrimaryClick: () -> Unit,
    menuItems: List<SplitActionMenuItem>,
    modifier: Modifier = Modifier,
    primaryIcon: ImageVector? = null,
    enabled: Boolean = true,
    primaryTestTag: String = "",
    trailingTestTag: String = "",
    trailingContentDescription: String = "その他の追加オプション",
) {
    val haptics = rememberAppHaptics()
    var menuExpanded by remember { mutableStateOf(false) }
    val chevronRotation by animateFloatAsState(
        targetValue = if (menuExpanded) 180f else 0f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "split_button_chevron_rotation",
    )

    Box(modifier = modifier) {
        SplitButtonLayout(
            modifier = Modifier.fillMaxWidth(),
            leadingButton = {
                SplitButtonDefaults.LeadingButton(
                    onClick = {
                        haptics.confirm()
                        onPrimaryClick()
                    },
                    enabled = enabled,
                    modifier = if (primaryTestTag.isNotBlank()) Modifier.testTag(primaryTestTag) else Modifier,
                ) {
                    if (primaryIcon != null) {
                        Icon(
                            imageVector = primaryIcon,
                            contentDescription = null,
                            modifier = Modifier.size(SplitButtonDefaults.LeadingIconSize),
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        text = primaryLabel,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            },
            trailingButton = {
                SplitButtonDefaults.TrailingButton(
                    checked = menuExpanded,
                    onCheckedChange = { next ->
                        haptics.selectionTick()
                        menuExpanded = next
                    },
                    enabled = enabled && menuItems.isNotEmpty(),
                    modifier = if (trailingTestTag.isNotBlank()) Modifier.testTag(trailingTestTag) else Modifier,
                ) {
                    Icon(
                        imageVector = AppIcons.ExpandMore,
                        contentDescription = trailingContentDescription,
                        modifier = Modifier
                            .size(SplitButtonDefaults.TrailingIconSize)
                            .graphicsLayer { rotationZ = chevronRotation },
                    )
                }
            },
        )

        DropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
        ) {
            menuItems.forEach { item ->
                DropdownMenuItem(
                    text = { Text(item.label) },
                    leadingIcon = item.icon?.let { icon ->
                        {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    },
                    onClick = {
                        menuExpanded = false
                        haptics.selectionTick()
                        item.onClick()
                    },
                    modifier = if (item.testTag.isNotBlank()) Modifier.testTag(item.testTag) else Modifier,
                )
            }
        }
    }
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
