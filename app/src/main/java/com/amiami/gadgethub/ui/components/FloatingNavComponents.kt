package com.amiami.gadgethub.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingActionButtonMenu
import androidx.compose.material3.FloatingActionButtonMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleFloatingActionButton
import androidx.compose.material3.ToggleFloatingActionButtonDefaults
import androidx.compose.material3.ToggleFloatingActionButtonDefaults.animateIcon
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.amiami.gadgethub.data.DeviceCategory
import com.amiami.gadgethub.data.DeviceOwnershipStatus
import com.amiami.gadgethub.ui.AppTab
import com.amiami.gadgethub.ui.haptics.rememberAppHaptics
import com.amiami.gadgethub.ui.icons.AppIcons
import com.amiami.gadgethub.ui.theme.LocalExpressiveMotionEnabled
import com.amiami.gadgethub.ui.theme.LocalIsDarkTheme

// 60dp capsule at 14dp bottom inset -> center at 44dp above nav bar.
// Matches 56dp ToggleFloatingActionButton inside FloatingActionButtonMenu (16dp built-in bottom inset -> center at 44dp).
val FloatingNavBarHeight = 60.dp
val FloatingNavBarBottomGap = 14.dp
val FloatingFabButtonSize = 56.dp
val FloatingNavScrollBottomClearance = 148.dp

fun appTabIcon(tab: AppTab): ImageVector = when (tab) {
    AppTab.HOME -> AppIcons.Home
    AppTab.DEVICES -> AppIcons.Devices
    AppTab.COMPARE -> AppIcons.CompareArrows
}

/**
 * Pixel "Now Playing" inspired compact floating pill capsule.
 * - Opaque surface so scrolled content behind never muddies readability.
 * - Unselected tabs: crisp icon only (48dp touch target, no pill background, no label).
 * - Selected tab: bright primary pill with contrasting onPrimary icon + tab label,
 *   expanding smoothly with MotionScheme.expressive() spatial spring.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun FloatingPillTabBar(
    selectedTab: AppTab,
    onSelectTab: (AppTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val haptics = rememberAppHaptics()
    val capsuleColor = if (isDark) {
        MaterialTheme.colorScheme.surfaceContainerHigh
    } else {
        MaterialTheme.colorScheme.surfaceContainerLowest
    }

    Surface(
        modifier = modifier
            .wrapContentWidth()
            .height(FloatingNavBarHeight)
            .testTag("floating_pill_tab_bar"),
        shape = CircleShape,
        color = capsuleColor,
        tonalElevation = 0.dp,
        shadowElevation = if (isDark) 10.dp else 8.dp,
        border = BorderStroke(
            width = 0.75.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.45f else 0.75f),
        ),
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 6.dp, vertical = 6.dp)
                .animateContentSize(
                    animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            AppTab.entries.forEach { tab ->
                val isSelected = tab == selectedTab
                val interactionSource = remember { MutableInteractionSource() }

                val pillColor by animateColorAsState(
                    targetValue = if (isSelected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        Color.Transparent
                    },
                    animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
                    label = "tab_pill_bg_${tab.name}",
                )
                val contentColor by animateColorAsState(
                    targetValue = if (isSelected) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
                    label = "tab_content_color_${tab.name}",
                )
                val iconScale by animateFloatAsState(
                    targetValue = if (isSelected) 1.04f else 0.96f,
                    animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                    label = "tab_icon_scale_${tab.name}",
                )

                Row(
                    modifier = Modifier
                        .expressivePressScale(interactionSource, pressedScale = 0.94f)
                        .height(48.dp)
                        .widthIn(min = 48.dp)
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .background(pillColor)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = ripple(bounded = true),
                            onClick = {
                                if (!isSelected) {
                                    haptics.tabSwitch()
                                }
                                onSelectTab(tab)
                            },
                        )
                        .padding(horizontal = if (isSelected) 16.dp else 13.dp)
                        .semantics {
                            role = Role.Tab
                            selected = isSelected
                            contentDescription = tab.label
                        }
                        .testTag("nav_tab_${tab.name.lowercase()}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = appTabIcon(tab),
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier
                            .size(22.dp)
                            .scale(iconScale),
                    )
                    AnimatedVisibility(
                        visible = isSelected,
                        enter = fadeIn(
                            animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
                        ) + expandHorizontally(
                            animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                            expandFrom = Alignment.Start,
                        ),
                        exit = fadeOut(
                            animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                        ) + shrinkHorizontally(
                            animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                            shrinkTowards = Alignment.Start,
                        ),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = contentColor,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Clip,
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AddDeviceFabMenu(
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    aiEnabled: Boolean = true,
    onAddWithAi: () -> Unit = {},
    onAddDevice: (DeviceCategory, DeviceOwnershipStatus) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberAppHaptics()
    val expressiveMotionEnabled = LocalExpressiveMotionEnabled.current
    var isFabPressed by remember { mutableStateOf(false) }

    // M3E shape morphing: idle rounded square (16dp) -> full circle (28dp) while pressed or expanded
    val morphCornerRadius by animateDpAsState(
        targetValue = if (isFabPressed || expanded) FloatingFabButtonSize / 2 else 16.dp,
        animationSpec = if (expressiveMotionEnabled) {
            MaterialTheme.motionScheme.fastSpatialSpec()
        } else {
            snap()
        },
        label = "devices_fab_morph_corner",
    )

    FloatingActionButtonMenu(
        expanded = expanded,
        modifier = modifier,
        button = {
            ToggleFloatingActionButton(
                checked = expanded,
                onCheckedChange = { next ->
                    haptics.toggle(next)
                    onExpandedChange(next)
                },
                containerSize = ToggleFloatingActionButtonDefaults.containerSize(
                    initialSize = FloatingFabButtonSize,
                    finalSize = FloatingFabButtonSize,
                ),
                containerCornerRadius = ToggleFloatingActionButtonDefaults.containerCornerRadius(
                    initialSize = morphCornerRadius,
                    finalSize = FloatingFabButtonSize / 2,
                ),
                containerColor = ToggleFloatingActionButtonDefaults.containerColor(
                    initialColor = MaterialTheme.colorScheme.primary,
                    finalColor = MaterialTheme.colorScheme.primaryContainer,
                ),
                modifier = Modifier
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            isFabPressed = true
                            try {
                                waitForUpOrCancellation()
                            } finally {
                                isFabPressed = false
                            }
                        }
                    }
                    .semantics {
                        stateDescription = if (expanded) "展開中" else "収納中"
                        contentDescription = if (expanded) "追加メニューを閉じる" else "端末追加メニューを開く"
                    }
                    .testTag("add_device_fab"),
            ) {
                val showClose by remember {
                    derivedStateOf { checkedProgress > 0.5f }
                }
                Icon(
                    imageVector = if (showClose) AppIcons.Close else AppIcons.Add,
                    contentDescription = null,
                    modifier = Modifier.animateIcon(
                        checkedProgress = { checkedProgress },
                        color = ToggleFloatingActionButtonDefaults.iconColor(
                            initialColor = MaterialTheme.colorScheme.onPrimary,
                            finalColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                    ),
                )
            }
        },
    ) {
        if (aiEnabled) {
            FloatingActionButtonMenuItem(
                onClick = {
                    haptics.selectionTick()
                    onExpandedChange(false)
                    onAddWithAi()
                },
                text = { Text("AIで追加") },
                icon = {
                    Icon(
                        imageVector = AppIcons.GeminiSparkle,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp),
                    )
                },
                containerColor = Color(0xFF1A1E29),
                contentColor = Color.White,
                modifier = Modifier.testTag("fab_menu_add_with_ai"),
            )
        }
        FloatingActionButtonMenuItem(
            onClick = {
                haptics.selectionTick()
                onExpandedChange(false)
                onAddDevice(DeviceCategory.SMARTPHONE, DeviceOwnershipStatus.OWNED)
            },
            text = { Text("スマホ・タブレットを追加") },
            icon = {
                Icon(
                    imageVector = AppIcons.Devices,
                    contentDescription = null,
                )
            },
            modifier = Modifier.testTag("fab_menu_add_mobile"),
        )
        FloatingActionButtonMenuItem(
            onClick = {
                haptics.selectionTick()
                onExpandedChange(false)
                onAddDevice(DeviceCategory.SMARTWATCH, DeviceOwnershipStatus.OWNED)
            },
            text = { Text("スマートウォッチを追加") },
            icon = {
                Icon(
                    imageVector = AppIcons.Watch,
                    contentDescription = null,
                )
            },
            modifier = Modifier.testTag("fab_menu_add_smartwatch"),
        )
        FloatingActionButtonMenuItem(
            onClick = {
                haptics.selectionTick()
                onExpandedChange(false)
                onAddDevice(DeviceCategory.EARPHONES, DeviceOwnershipStatus.OWNED)
            },
            text = { Text("イヤホンを追加") },
            icon = {
                Icon(
                    imageVector = AppIcons.Headphones,
                    contentDescription = null,
                )
            },
            modifier = Modifier.testTag("fab_menu_add_earphones"),
        )
        FloatingActionButtonMenuItem(
            onClick = {
                haptics.selectionTick()
                onExpandedChange(false)
                onAddDevice(DeviceCategory.PC, DeviceOwnershipStatus.OWNED)
            },
            text = { Text("パソコンを追加") },
            icon = {
                Icon(
                    imageVector = AppIcons.Laptop,
                    contentDescription = null,
                )
            },
            modifier = Modifier.testTag("fab_menu_add_pc"),
        )
    }
}
