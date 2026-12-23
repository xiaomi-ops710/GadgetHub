package com.amiami.gadgethub.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.amiami.gadgethub.data.DeviceCategory
import com.amiami.gadgethub.data.DeviceCompanionLinkEntity
import com.amiami.gadgethub.data.DeviceEntity
import com.amiami.gadgethub.data.DeviceOwnershipStatus
import com.amiami.gadgethub.ui.DeviceListFilter
import com.amiami.gadgethub.ui.components.CompanionStatusPill
import com.amiami.gadgethub.ui.components.DeviceArtwork
import com.amiami.gadgethub.ui.components.ExpressiveConnectedButtonGroup
import com.amiami.gadgethub.ui.components.ExpressiveFilterChip
import com.amiami.gadgethub.ui.components.FloatingNavScrollBottomClearance
import com.amiami.gadgethub.ui.components.SettingsGearActionButton
import com.amiami.gadgethub.ui.components.expressivePressScale
import com.amiami.gadgethub.ui.haptics.rememberAppHaptics
import com.amiami.gadgethub.ui.icons.AppIcons
import com.amiami.gadgethub.util.CompareAnalyzer
import com.amiami.gadgethub.util.DeviceDetailSpecSplitter
import com.amiami.gadgethub.util.DeviceFeatureTag
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DevicesScreen(
    devices: List<DeviceEntity>,
    totalDeviceCount: Int = devices.size,
    comparedDeviceIds: Set<Long> = emptySet(),
    companionLinksByDeviceId: Map<Long, DeviceCompanionLinkEntity> = emptyMap(),
    archivedCount: Int,
    selectedFilter: DeviceListFilter,
    selectedCategoryFilter: DeviceCategory? = null,
    selectedTags: Set<DeviceFeatureTag>,
    searchQuery: String,
    bottomContentPadding: Dp = FloatingNavScrollBottomClearance,
    onFilterSelected: (DeviceListFilter) -> Unit,
    onCategoryFilterSelected: (DeviceCategory?) -> Unit = {},
    onToggleTag: (DeviceFeatureTag) -> Unit,
    onClearTags: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onDeviceClick: (DeviceEntity) -> Unit,
    onEditDevice: (DeviceEntity) -> Unit,
    onSendToCompare: (DeviceEntity) -> Unit,
    onArchiveDevice: (DeviceEntity) -> Unit,
    onDeleteDevice: (DeviceEntity) -> Unit,
    onAddDevice: () -> Unit = {},
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showTagFilterSheet by remember { mutableStateOf(false) }
    val motionScheme = MaterialTheme.motionScheme
    val haptics = rememberAppHaptics()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.statusBars,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "一覧",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                actions = {
                    IconButton(
                        onClick = {
                            haptics.selectionTick()
                            showTagFilterSheet = true
                        },
                        modifier = Modifier.testTag("devices_tag_filter_button"),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(
                                    if (selectedTags.isNotEmpty()) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerHigh
                                    },
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            BadgedBox(
                                badge = {
                                    if (selectedTags.isNotEmpty()) {
                                        Badge(
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(8.dp),
                                        )
                                    }
                                },
                            ) {
                                Icon(
                                    imageVector = AppIcons.FilterList,
                                    contentDescription = if (selectedTags.isNotEmpty()) {
                                        "特徴タグで絞り込み中（${selectedTags.size}件）"
                                    } else {
                                        "特徴タグで絞り込み"
                                    },
                                    tint = if (selectedTags.isNotEmpty()) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                    SettingsGearActionButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("devices_settings_action"),
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            // Minimal borderless tonal search bar + 4-item compact ButtonGroup segment
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = {
                        Text(
                            text = "機種名・メーカー・OS・コーデックで検索",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = AppIcons.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchQueryChange("") }) {
                                Icon(
                                    imageVector = AppIcons.Close,
                                    contentDescription = "検索文字をクリア",
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = CircleShape,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        disabledIndicatorColor = Color.Transparent,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("devices_search_input"),
                )

                ExpressiveConnectedButtonGroup(
                    options = DeviceListFilter.entries,
                    selectedOption = selectedFilter,
                    labelProvider = { it.label },
                    onSelect = onFilterSelected,
                    optionTestTag = { "device_filter_${it.name.lowercase()}" },
                    compact = true,
                    modifier = Modifier.testTag("devices_filter_button_group"),
                )

                val categoryFilterOptions: List<DeviceCategory?> = remember {
                    listOf(
                        null,
                        DeviceCategory.SMARTPHONE,
                        DeviceCategory.TABLET,
                        DeviceCategory.EARPHONES,
                        DeviceCategory.SMARTWATCH,
                        DeviceCategory.PC,
                    )
                }
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.testTag("devices_category_filter_row"),
                ) {
                    items(
                        items = categoryFilterOptions,
                        key = { it?.name ?: "ALL" },
                    ) { categoryOption ->
                        val isSelected = selectedCategoryFilter == categoryOption
                        val label = categoryOption?.label ?: "すべて"
                        val tagKey = categoryOption?.name?.lowercase() ?: "all"
                        ExpressiveFilterChip(
                            selected = isSelected,
                            onClick = { onCategoryFilterSelected(categoryOption) },
                            label = label,
                            leadingIcon = {
                                val categoryIcon = when (categoryOption) {
                                    null -> AppIcons.Apps
                                    DeviceCategory.SMARTPHONE -> AppIcons.Smartphone
                                    DeviceCategory.TABLET -> AppIcons.Tablet
                                    DeviceCategory.EARPHONES -> AppIcons.Headphones
                                    DeviceCategory.SMARTWATCH -> AppIcons.Watch
                                    DeviceCategory.PC -> AppIcons.Laptop
                                    DeviceCategory.CANDIDATE -> AppIcons.Devices
                                }
                                Icon(
                                    imageVector = categoryIcon,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            modifier = Modifier.testTag("devices_category_filter_$tagKey"),
                        )
                    }
                }

                if (selectedTags.isNotEmpty()) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.testTag("devices_active_tags_row"),
                    ) {
                        items(selectedTags.toList(), key = { it.name }) { tag ->
                            ExpressiveFilterChip(
                                selected = true,
                                onClick = { onToggleTag(tag) },
                                label = tag.label,
                                trailingIcon = {
                                    Icon(
                                        imageVector = AppIcons.Close,
                                        contentDescription = "${tag.label}を解除",
                                        modifier = Modifier.size(14.dp),
                                    )
                                },
                            )
                        }
                        item(key = "clear_tags") {
                            TextButton(
                                onClick = {
                                    haptics.selectionTick()
                                    onClearTags()
                                },
                            ) {
                                Text("解除")
                            }
                        }
                    }
                }
            }

            if (devices.isEmpty()) {
                val hasNoDevicesAtAll = totalDeviceCount == 0 && searchQuery.isBlank() && selectedTags.isEmpty()
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 24.dp, end = 24.dp, bottom = bottomContentPadding),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.testTag("devices_empty_state"),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                            modifier = Modifier.size(64.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = AppIcons.Devices,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(30.dp),
                                )
                            }
                        }
                        Text(
                            text = when {
                                hasNoDevicesAtAll -> "端末がまだ登録されていません"
                                selectedFilter == DeviceListFilter.PAST -> "「持ってた」端末はまだありません"
                                selectedFilter == DeviceListFilter.WISHLIST -> "「ほしい」端末はまだありません"
                                else -> "該当する端末がありません"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        if (hasNoDevicesAtAll) {
                            Text(
                                text = "右下の＋ボタン、または下のボタンから追加できます",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            FilledTonalButton(
                                onClick = {
                                    haptics.selectionTick()
                                    onAddDevice()
                                },
                                modifier = Modifier.testTag("devices_empty_add_button"),
                            ) {
                                Icon(
                                    imageVector = AppIcons.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("端末を追加")
                            }
                        } else if (selectedTags.isNotEmpty()) {
                            TextButton(onClick = onClearTags) {
                                Text("フィルタを解除")
                            }
                        }
                    }
                }
            } else {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useTwoColumns = maxWidth >= 680.dp
                    if (useTwoColumns) {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 10.dp,
                                bottom = bottomContentPadding + 24.dp,
                            ),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            items(devices, key = { it.id }, contentType = { "device_row" }) { device ->
                                SwipeableDeviceRow(
                                    device = device,
                                    isInCompare = device.id in comparedDeviceIds,
                                    companionLink = companionLinksByDeviceId[device.id],
                                    onClick = { onDeviceClick(device) },
                                    onEdit = { onEditDevice(device) },
                                    onSendToCompare = { onSendToCompare(device) },
                                    onArchive = { onArchiveDevice(device) },
                                    onDelete = { onDeleteDevice(device) },
                                    modifier = Modifier.animateItem(
                                        fadeInSpec = motionScheme.defaultEffectsSpec(),
                                        placementSpec = motionScheme.defaultSpatialSpec(),
                                        fadeOutSpec = motionScheme.fastEffectsSpec(),
                                    ),
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 10.dp,
                                bottom = bottomContentPadding + 24.dp,
                            ),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            items(devices, key = { it.id }, contentType = { "device_row" }) { device ->
                                SwipeableDeviceRow(
                                    device = device,
                                    isInCompare = device.id in comparedDeviceIds,
                                    companionLink = companionLinksByDeviceId[device.id],
                                    onClick = { onDeviceClick(device) },
                                    onEdit = { onEditDevice(device) },
                                    onSendToCompare = { onSendToCompare(device) },
                                    onArchive = { onArchiveDevice(device) },
                                    onDelete = { onDeleteDevice(device) },
                                    modifier = Modifier.animateItem(
                                        fadeInSpec = motionScheme.defaultEffectsSpec(),
                                        placementSpec = motionScheme.defaultSpatialSpec(),
                                        fadeOutSpec = motionScheme.fastEffectsSpec(),
                                    ),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showTagFilterSheet) {
        DeviceTagFilterSheet(
            selectedTags = selectedTags,
            archivedCount = archivedCount,
            onToggleTag = onToggleTag,
            onClearTags = onClearTags,
            onDismiss = { showTagFilterSheet = false },
        )
    }
}

@Composable
private fun SwipeableDeviceRow(
    device: DeviceEntity,
    isInCompare: Boolean,
    companionLink: DeviceCompanionLinkEntity?,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onSendToCompare: () -> Unit,
    onArchive: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val dismissState = rememberSwipeToDismissBoxState()
    val haptics = rememberAppHaptics()
    var lastSwipeTarget by remember { mutableStateOf(SwipeToDismissBoxValue.Settled) }

    LaunchedEffect(dismissState.targetValue) {
        val currentTarget = dismissState.targetValue
        if (currentTarget != SwipeToDismissBoxValue.Settled && lastSwipeTarget == SwipeToDismissBoxValue.Settled) {
            haptics.swipeThreshold()
        }
        lastSwipeTarget = currentTarget
    }

    SwipeToDismissBox(
        state = dismissState,
        modifier = modifier,
        onDismiss = { direction ->
            when (direction) {
                SwipeToDismissBoxValue.StartToEnd -> {
                    haptics.confirm()
                    onArchive()
                    scope.launch { dismissState.reset() }
                }

                SwipeToDismissBoxValue.EndToStart -> {
                    haptics.reject()
                    onDelete()
                }

                SwipeToDismissBoxValue.Settled -> Unit
            }
        },
        backgroundContent = {
            val direction = dismissState.dismissDirection
            val isArchiveSwipe = direction == SwipeToDismissBoxValue.StartToEnd
            val bgColor = when (direction) {
                SwipeToDismissBoxValue.StartToEnd -> MaterialTheme.colorScheme.secondaryContainer
                SwipeToDismissBoxValue.EndToStart -> MaterialTheme.colorScheme.errorContainer
                SwipeToDismissBoxValue.Settled -> MaterialTheme.colorScheme.surfaceContainerLow
            }
            val fgColor = when (direction) {
                SwipeToDismissBoxValue.StartToEnd -> MaterialTheme.colorScheme.onSecondaryContainer
                SwipeToDismissBoxValue.EndToStart -> MaterialTheme.colorScheme.onErrorContainer
                SwipeToDismissBoxValue.Settled -> MaterialTheme.colorScheme.onSurfaceVariant
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(MaterialTheme.shapes.large)
                    .background(bgColor)
                    .padding(horizontal = 20.dp),
                contentAlignment = if (isArchiveSwipe) Alignment.CenterStart else Alignment.CenterEnd,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = if (isArchiveSwipe) {
                            if (device.isArchived) AppIcons.Unarchive else AppIcons.Archive
                        } else {
                            AppIcons.Delete
                        },
                        contentDescription = null,
                        tint = fgColor,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = if (isArchiveSwipe) {
                            if (device.isArchived) "戻す" else "保管中へ"
                        } else {
                            "削除"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = fgColor,
                    )
                }
            }
        },
    ) {
        MinimalDeviceListCard(
            device = device,
            isInCompare = isInCompare,
            companionLink = companionLink,
            onClick = onClick,
            onEdit = onEdit,
            onSendToCompare = onSendToCompare,
        )
    }
}

@Composable
private fun MinimalDeviceListCard(
    device: DeviceEntity,
    isInCompare: Boolean,
    companionLink: DeviceCompanionLinkEntity? = null,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onSendToCompare: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val cardHaptics = rememberAppHaptics()

    val line2 = remember(device) {
        when {
            device.isEarphones -> {
                device.audioSpecs.formatCardSubtitle(device.waterResistance)
                    .ifBlank { device.audioSpecs.formatHeroHeadline() }
            }
            device.isSmartwatch -> {
                device.watchSpecs.formatCardSubtitle(device.osRom, device.waterResistance)
                    .ifBlank { device.watchSpecs.formatHeroHeadline(device.osRom) }
            }
            device.isPc -> {
                device.pcSpecs.formatCardSubtitle(device.soc, device.memoryStorage)
                    .ifBlank { device.pcSpecs.formatHeroHeadline(device.osRom) }
            }
            else -> {
                val os = DeviceDetailSpecSplitter.cleanValue(device.osRom).takeIf { it.isNotBlank() }
                val storage = CompareAnalyzer.stripVerificationSuffix(device.memoryStorage)
                    .replace(" / ", "/")
                    .replace(" ／ ", "/")
                    .takeIf { it.isNotBlank() && it != "未確認" }
                listOfNotNull(os, storage).joinToString(" · ")
            }
        }
    }

    val line3 = remember(device) {
        val price = DeviceDetailSpecSplitter.formatPriceDisplay(device.referencePrice).takeIf { it.isNotBlank() }
        val disposal = device.disposalSummary.takeIf { it.isNotBlank() }
        when {
            device.isEarphones -> {
                val audioExtra = device.audioSpecs.formatCompactBatterySummary().takeIf { it.isNotBlank() }
                    ?: device.manufacturer.trim().takeIf { it.isNotBlank() }
                when (device.statusEnum) {
                    DeviceOwnershipStatus.PAST -> disposal ?: audioExtra ?: ""
                    DeviceOwnershipStatus.WISHLIST -> price ?: audioExtra ?: ""
                    DeviceOwnershipStatus.OWNED -> audioExtra ?: ""
                }
            }
            device.isSmartwatch -> {
                val watchExtra = device.watchSpecs.formatFeatureBadges().take(2).joinToString(" · ").takeIf { it.isNotBlank() }
                    ?: device.manufacturer.trim().takeIf { it.isNotBlank() }
                when (device.statusEnum) {
                    DeviceOwnershipStatus.PAST -> disposal ?: watchExtra ?: ""
                    DeviceOwnershipStatus.WISHLIST -> price ?: watchExtra ?: ""
                    DeviceOwnershipStatus.OWNED -> watchExtra ?: ""
                }
            }
            device.isPc -> {
                val pcExtra = device.pcSpecs.formatFeatureBadges().take(2).joinToString(" · ").takeIf { it.isNotBlank() }
                    ?: device.pcSpecs.osLabel.takeIf { it.isNotBlank() }
                    ?: device.manufacturer.trim().takeIf { it.isNotBlank() }
                when (device.statusEnum) {
                    DeviceOwnershipStatus.PAST -> disposal ?: pcExtra ?: ""
                    DeviceOwnershipStatus.WISHLIST -> price ?: pcExtra ?: ""
                    DeviceOwnershipStatus.OWNED -> pcExtra ?: ""
                }
            }
            else -> {
                val sim = DeviceDetailSpecSplitter.cleanSimValue(device.simInfo).takeIf { it.isNotBlank() }
                when (device.statusEnum) {
                    DeviceOwnershipStatus.PAST -> disposal ?: sim ?: ""
                    DeviceOwnershipStatus.WISHLIST -> price ?: sim ?: ""
                    DeviceOwnershipStatus.OWNED -> sim ?: ""
                }
            }
        }
    }

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        modifier = Modifier
            .fillMaxWidth()
            .expressivePressScale(interactionSource, pressedScale = 0.98f)
            .testTag("device_card_${device.id}"),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 4.dp, top = 14.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            DeviceArtwork(
                imagePath = device.imagePath,
                category = device.categoryEnum,
                colorHex = device.colorHex,
                contentDescription = device.name,
                containerWidth = 46.dp,
                containerHeight = 54.dp,
                silhouetteHeight = 40.dp,
                imagePadding = 4.dp,
                shape = RoundedCornerShape(14.dp),
            )

            // Center: Up to 2 lines for long model names
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                val titleText = remember(device.name, device.needsVerification) {
                    buildAnnotatedString {
                        append(device.name)
                        if (device.needsVerification) {
                            append(" ")
                            appendInlineContent("unverified_dot", "•")
                        }
                    }
                }
                val dotColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
                val inlineContent = remember(dotColor) {
                    mapOf(
                        "unverified_dot" to InlineTextContent(
                            placeholder = Placeholder(
                                width = 10.sp,
                                height = 10.sp,
                                placeholderVerticalAlign = PlaceholderVerticalAlign.TextCenter,
                            ),
                        ) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(dotColor),
                                )
                            }
                        },
                    )
                }
                Text(
                    text = titleText,
                    inlineContent = inlineContent,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                if (line2.isNotBlank()) {
                    Text(
                        text = line2,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (line3.isNotBlank()) {
                    Text(
                        text = line3,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (companionLink != null && (device.isEarphones || device.isSmartwatch)) {
                    Spacer(Modifier.height(2.dp))
                    CompanionStatusPill(link = companionLink)
                }
            }

            // Right: Clean Compare + Edit pencil actions (full 48dp IconButton targets, no 3-dot menu)
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = {
                        cardHaptics.confirm()
                        onSendToCompare()
                    },
                    modifier = Modifier.testTag("device_quick_compare_${device.id}"),
                ) {
                    if (isInCompare) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = AppIcons.CompareArrows,
                                contentDescription = "${device.name} は比較中",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    } else {
                        Icon(
                            imageVector = AppIcons.CompareArrows,
                            contentDescription = "${device.name} を比較に追加",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                IconButton(
                    onClick = {
                        cardHaptics.selectionTick()
                        onEdit()
                    },
                    modifier = Modifier.testTag("device_edit_button_${device.id}"),
                ) {
                    Icon(
                        imageVector = AppIcons.Edit,
                        contentDescription = "${device.name} を編集",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun DeviceTagFilterSheet(
    selectedTags: Set<DeviceFeatureTag>,
    archivedCount: Int,
    onToggleTag: (DeviceFeatureTag) -> Unit,
    onClearTags: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp)
                .padding(bottom = 30.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "特徴で絞り込み",
                    style = MaterialTheme.typography.titleLarge,
                )
                if (selectedTags.isNotEmpty()) {
                    TextButton(onClick = onClearTags) {
                        Text("すべて解除")
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DeviceFeatureTag.entries.forEach { tag ->
                    val isSelected = tag in selectedTags
                    val label = if (tag == DeviceFeatureTag.STORED && archivedCount > 0) {
                        "${tag.label} $archivedCount"
                    } else {
                        tag.label
                    }
                    ExpressiveFilterChip(
                        selected = isSelected,
                        onClick = { onToggleTag(tag) },
                        leadingIcon = if (isSelected) {
                            {
                                Icon(
                                    imageVector = AppIcons.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        } else {
                            null
                        },
                        label = label,
                        modifier = Modifier.testTag("device_tag_${tag.name.lowercase()}"),
                    )
                }
            }

            Spacer(Modifier.height(4.dp))
        }
    }
}
