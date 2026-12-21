package com.amiami.gadgethub.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.amiami.gadgethub.data.DeviceCategory
import com.amiami.gadgethub.data.DeviceEntity
import com.amiami.gadgethub.data.DeviceOwnershipStatus
import com.amiami.gadgethub.data.HistoryEventType
import com.amiami.gadgethub.data.OwnershipHistoryEntity
import com.amiami.gadgethub.data.OwnershipHistoryFormatter
import com.amiami.gadgethub.ui.components.DeviceArtwork
import com.amiami.gadgethub.ui.components.ExpressiveConnectedButtonGroup
import com.amiami.gadgethub.ui.components.ExpressiveFilterChip
import com.amiami.gadgethub.ui.components.expressivePressScale
import com.amiami.gadgethub.ui.components.segmentedItemShape
import com.amiami.gadgethub.ui.haptics.rememberAppHaptics
import com.amiami.gadgethub.ui.icons.AppIcons
import com.amiami.gadgethub.ui.theme.DefaultDeviceColorSwatches

private enum class HistorySortOrder(val label: String) {
    NEWEST("新しい順"),
    OLDEST("古い順"),
}

private enum class HistoryFilter(val label: String) {
    ALL("すべて"),
    PAST("持ってた"),
    CURRENT("持ってる"),
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun OwnershipHistoryScreen(
    entries: List<OwnershipHistoryEntity>,
    allDevices: List<DeviceEntity>,
    onBack: () -> Unit,
    onSaveEntry: (OwnershipHistoryEntity) -> Unit,
    onDeleteEntry: (OwnershipHistoryEntity) -> Unit,
    onImportFromDevices: () -> Unit,
    onOpenStatistics: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    val haptics = rememberAppHaptics()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    var sortOrder by remember { mutableStateOf(HistorySortOrder.NEWEST) }
    var activeFilter by remember { mutableStateOf(HistoryFilter.ALL) }
    var showAddChoiceSheet by remember { mutableStateOf(false) }
    var editorTarget by remember { mutableStateOf<OwnershipHistoryEntity?>(null) }
    var isEditorOpen by remember { mutableStateOf(false) }

    val deviceById = remember(allDevices) { allDevices.associateBy { it.id } }
    val importableCount = remember(allDevices) {
        allDevices.count {
            it.statusEnum == DeviceOwnershipStatus.OWNED || it.statusEnum == DeviceOwnershipStatus.PAST
        }
    }

    val averageMonths = remember(entries) {
        OwnershipHistoryFormatter.computeAverageMonths(entries)
    }

    val visibleEntries = remember(entries, sortOrder, activeFilter) {
        val filtered = when (activeFilter) {
            HistoryFilter.ALL -> entries
            HistoryFilter.PAST -> entries.filter { !it.isCurrent }
            HistoryFilter.CURRENT -> entries.filter { it.isCurrent }
        }
        val sorted = filtered.sortedWith(
            compareBy<OwnershipHistoryEntity> { OwnershipHistoryFormatter.sortKey(it) }
                .thenBy { it.id },
        )
        if (sortOrder == HistorySortOrder.NEWEST) sorted.reversed() else sorted
    }

    val latestEntryId = remember(entries) {
        entries.maxWithOrNull(
            compareBy<OwnershipHistoryEntity> { OwnershipHistoryFormatter.sortKey(it) }
                .thenBy { it.id },
        )?.id
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection)
            .testTag("history_screen"),
        contentWindowInsets = WindowInsets.statusBars,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            LargeFlexibleTopAppBar(
                navigationIcon = {
                    IconButton(
                        onClick = {
                            haptics.selectionTick()
                            onBack()
                        },
                        modifier = Modifier.testTag("history_back_button"),
                    ) {
                        Icon(
                            imageVector = AppIcons.ArrowBack,
                            contentDescription = "戻る",
                            modifier = Modifier.size(22.dp),
                        )
                    }
                },
                title = {
                    Text(
                        text = "持ち物履歴",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                actions = {
                    IconButton(
                        onClick = {
                            haptics.selectionTick()
                            onOpenStatistics()
                        },
                        modifier = Modifier.testTag("history_statistics_action"),
                    ) {
                        Icon(
                            imageVector = AppIcons.BarChart,
                            contentDescription = "統計ダッシュボードを開く",
                            modifier = Modifier.size(22.dp),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                ),
                scrollBehavior = scrollBehavior,
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    haptics.selectionTick()
                    showAddChoiceSheet = true
                },
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                shape = CircleShape,
                modifier = Modifier
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .testTag("history_fab_add"),
            ) {
                Icon(
                    imageVector = AppIcons.Add,
                    contentDescription = "年表に追加",
                    modifier = Modifier.size(24.dp),
                )
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp)
                    .windowInsetsPadding(WindowInsets.navigationBars),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 8.dp,
                    bottom = 128.dp,
                ),
                verticalArrangement = Arrangement.Top,
            ) {
                // Clean top summary card (always visible; shows 0台 / — safely when empty)
                item(key = "history_summary") {
                    Surface(
                        shape = MaterialTheme.shapes.extraLarge,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 14.dp)
                            .testTag("history_summary_card"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 18.dp),
                            horizontalArrangement = Arrangement.spacedBy(20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = "累計台数",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = "${entries.size}台",
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum",
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = "平均使用期間",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = if (averageMonths != null) {
                                        OwnershipHistoryFormatter.formatDurationJapanese(averageMonths)
                                    } else {
                                        "—"
                                    },
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum",
                                    ),
                                    color = if (averageMonths != null) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                if (entries.isEmpty()) {
                    item(key = "history_empty_state") {
                        Surface(
                            shape = MaterialTheme.shapes.extraLarge,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp)
                                .testTag("history_empty_state"),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp, vertical = 36.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = AppIcons.History,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(28.dp),
                                    )
                                }
                                Text(
                                    text = "最初の1台を追加",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Button(
                                        onClick = {
                                            haptics.selectionTick()
                                            editorTarget = null
                                            isEditorOpen = true
                                        },
                                        modifier = Modifier.testTag("history_empty_manual_add_button"),
                                    ) {
                                        Icon(
                                            imageVector = AppIcons.Add,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text("手動で追加")
                                    }
                                    if (importableCount > 0) {
                                        FilledTonalButton(
                                            onClick = {
                                                haptics.confirm()
                                                onImportFromDevices()
                                            },
                                            modifier = Modifier.testTag("history_empty_import_button"),
                                        ) {
                                            Text("一覧から取り込む")
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {

                    // Compact Sort toggle + Filter chips row
                    item(key = "history_controls") {
                        Column(
                            modifier = Modifier.padding(bottom = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    HistoryFilter.entries.forEach { filter ->
                                        ExpressiveFilterChip(
                                            selected = activeFilter == filter,
                                            onClick = { activeFilter = filter },
                                            label = filter.label,
                                            modifier = Modifier.testTag("history_filter_${filter.name.lowercase()}"),
                                        )
                                    }
                                }
                                Surface(
                                    onClick = {
                                        haptics.selectionTick()
                                        sortOrder = if (sortOrder == HistorySortOrder.NEWEST) {
                                            HistorySortOrder.OLDEST
                                        } else {
                                            HistorySortOrder.NEWEST
                                        }
                                    },
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("history_sort_toggle"),
                                ) {
                                    Text(
                                        text = sortOrder.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    )
                                }
                            }
                        }
                    }

                    if (visibleEntries.isEmpty()) {
                        item(key = "history_filtered_empty") {
                            Surface(
                                shape = MaterialTheme.shapes.large,
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = "該当する履歴はありません",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                )
                            }
                        }
                    } else {
                        itemsIndexed(
                            items = visibleEntries,
                            key = { _, item -> item.id },
                        ) { index, entry ->
                            val linkedDevice = entry.linkedDeviceId?.let { deviceById[it] }
                            val isAccentNode = (entry.isCurrent && entry.eventTypeEnum == HistoryEventType.MAIN) ||
                                entry.id == latestEntryId
                            TimelineHistoryRow(
                                entry = entry,
                                linkedDevice = linkedDevice,
                                isFirst = index == 0,
                                isLast = index == visibleEntries.lastIndex,
                                isAccentNode = isAccentNode,
                                onClick = {
                                    haptics.selectionTick()
                                    editorTarget = entry
                                    isEditorOpen = true
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddChoiceSheet) {
        HistoryAddActionSheet(
            importableCount = importableCount,
            onDismiss = { showAddChoiceSheet = false },
            onManualAdd = {
                showAddChoiceSheet = false
                editorTarget = null
                isEditorOpen = true
            },
            onImportFromDevices = {
                showAddChoiceSheet = false
                haptics.confirm()
                onImportFromDevices()
            },
        )
    }

    if (isEditorOpen) {
        HistoryEntryEditorSheet(
            initialEntry = editorTarget,
            onDismiss = { isEditorOpen = false },
            onSave = { updated ->
                onSaveEntry(updated)
                isEditorOpen = false
            },
            onDelete = editorTarget?.let { target ->
                {
                    onDeleteEntry(target)
                    isEditorOpen = false
                }
            },
        )
    }
}

@Composable
private fun TimelineHistoryRow(
    entry: OwnershipHistoryEntity,
    linkedDevice: DeviceEntity?,
    isFirst: Boolean,
    isLast: Boolean,
    isAccentNode: Boolean,
    onClick: () -> Unit,
) {
    val (axisYear, axisMonth) = remember(entry.startDate, entry.endDate) {
        OwnershipHistoryFormatter.formatAxisParts(entry)
    }
    val periodLine = remember(entry) {
        OwnershipHistoryFormatter.formatPeriodLine(entry)
    }
    val interactionSource = remember { MutableInteractionSource() }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .testTag("history_timeline_row_${entry.id}"),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Left date axis (tabular numerals)
        Column(
            modifier = Modifier
                .width(50.dp)
                .padding(top = 14.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = axisYear,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum",
                ),
                color = if (isAccentNode) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                maxLines = 1,
            )
            if (axisMonth.isNotEmpty()) {
                Text(
                    text = axisMonth,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFeatureSettings = "tnum",
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }

        // Center vertical rail + circular node
        Box(
            modifier = Modifier
                .width(20.dp)
                .fillMaxHeight(),
            contentAlignment = Alignment.TopCenter,
        ) {
            // Top connector segment
            if (!isFirst) {
                Box(
                    modifier = Modifier
                        .width(1.5.dp)
                        .height(22.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.85f)),
                )
            }
            // Bottom connector segment (spans uninterrupted through the inter-card padding)
            if (!isLast) {
                Box(
                    modifier = Modifier
                        .padding(top = 22.dp)
                        .width(1.5.dp)
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.85f)),
                )
            }
            // Node circle
            Box(
                modifier = Modifier
                    .padding(top = 15.dp)
                    .size(if (isAccentNode) 14.dp else 10.dp)
                    .clip(CircleShape)
                    .background(
                        if (isAccentNode) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.background
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(if (isAccentNode) 8.dp else 7.dp)
                        .clip(CircleShape)
                        .background(
                            if (isAccentNode) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outline
                            },
                        ),
                )
            }
        }

        // Right clean borderless rounded card
        Surface(
            onClick = onClick,
            interactionSource = interactionSource,
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier
                .weight(1f)
                .padding(bottom = if (isLast) 0.dp else 14.dp)
                .expressivePressScale(interactionSource, pressedScale = 0.98f)
                .testTag("history_card_${entry.id}"),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DeviceArtwork(
                    imagePath = linkedDevice?.imagePath.orEmpty(),
                    category = linkedDevice?.categoryEnum ?: entry.categoryEnum,
                    colorHex = linkedDevice?.colorHex ?: entry.colorHex,
                    contentDescription = entry.deviceName,
                    containerWidth = 38.dp,
                    containerHeight = 46.dp,
                    silhouetteHeight = 32.dp,
                    imagePadding = 3.dp,
                    shape = RoundedCornerShape(10.dp),
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    showContainerWhenSilhouette = true,
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = entry.deviceName,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        Surface(
                            shape = CircleShape,
                            color = if (isAccentNode) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                        ) {
                            Text(
                                text = entry.eventTypeEnum.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isAccentNode) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }

                    if (periodLine.isNotEmpty()) {
                        Text(
                            text = periodLine,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFeatureSettings = "tnum",
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    val displayMemo = remember(entry.memo, entry.eventTypeEnum) {
                        val trimmed = entry.memo.trim()
                        if (trimmed.isEmpty() ||
                            trimmed.equals(entry.eventTypeEnum.label.trim(), ignoreCase = true)
                        ) {
                            ""
                        } else {
                            com.amiami.gadgethub.util.DeviceDetailSpecSplitter.formatPriceDisplay(trimmed)
                                .ifBlank { trimmed }
                        }
                    }
                    if (displayMemo.isNotEmpty()) {
                        Text(
                            text = displayMemo,
                            style = MaterialTheme.typography.bodySmall.copy(
                                lineHeight = 18.sp,
                                fontFeatureSettings = "tnum",
                            ),
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HistoryAddActionSheet(
    importableCount: Int,
    onDismiss: () -> Unit,
    onManualAdd: () -> Unit,
    onImportFromDevices: () -> Unit,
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
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "年表に追加",
                style = MaterialTheme.typography.titleLarge,
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Surface(
                    onClick = onManualAdd,
                    shape = segmentedItemShape(0, if (importableCount > 0) 2 else 1),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("history_sheet_manual_add"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = AppIcons.Add,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "手動で自由追加",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "一覧にない昔の端末も記録できます",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                if (importableCount > 0) {
                    Surface(
                        onClick = onImportFromDevices,
                        shape = segmentedItemShape(1, 2),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("history_sheet_batch_import"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.secondaryContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = AppIcons.Devices,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "一覧から一括取り込み",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "「持ってる / 持ってた」端末を重複なしで追加（対象 ${importableCount}台）",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private enum class HistoryOwnershipOption(val label: String, val isCurrent: Boolean) {
    CURRENT("持ってる", true),
    PAST("持ってた", false),
}

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
    ExperimentalLayoutApi::class,
)
@Composable
private fun HistoryEntryEditorSheet(
    initialEntry: OwnershipHistoryEntity?,
    onDismiss: () -> Unit,
    onSave: (OwnershipHistoryEntity) -> Unit,
    onDelete: (() -> Unit)?,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptics = rememberAppHaptics()

    var deviceName by remember(initialEntry) { mutableStateOf(initialEntry?.deviceName ?: "") }
    var ownershipOption by remember(initialEntry) {
        mutableStateOf(
            if (initialEntry?.isCurrent == true) {
                HistoryOwnershipOption.CURRENT
            } else {
                HistoryOwnershipOption.PAST
            },
        )
    }
    var eventType by remember(initialEntry) {
        mutableStateOf(initialEntry?.eventTypeEnum ?: HistoryEventType.MAIN)
    }
    var startDate by remember(initialEntry) { mutableStateOf(initialEntry?.startDate ?: "") }
    var endDate by remember(initialEntry) { mutableStateOf(initialEntry?.endDate ?: "") }
    var memo by remember(initialEntry) { mutableStateOf(initialEntry?.memo ?: "") }
    var colorHex by remember(initialEntry) {
        mutableLongStateOf(initialEntry?.colorHex ?: 0xFF3A6EA5L)
    }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = if (initialEntry == null) "履歴を追加" else "履歴を編集",
                style = MaterialTheme.typography.headlineSmall,
            )

            OutlinedTextField(
                value = deviceName,
                onValueChange = { deviceName = it },
                label = { Text("端末名（必須）") },
                placeholder = { Text("例: 以前使っていた機種名") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("history_editor_name_input"),
            )

            ExpressiveConnectedButtonGroup(
                options = HistoryOwnershipOption.entries,
                selectedOption = ownershipOption,
                labelProvider = { it.label },
                onSelect = { ownershipOption = it },
                compact = true,
                optionTestTag = { "history_editor_status_${it.name.lowercase()}" },
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "イベント・状態",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    HistoryEventType.entries.forEach { type ->
                        ExpressiveFilterChip(
                            selected = eventType == type,
                            onClick = { eventType = type },
                            label = type.label,
                            modifier = Modifier.testTag("history_event_${type.name.lowercase()}"),
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = startDate,
                    onValueChange = { startDate = it },
                    label = { Text("開始年月") },
                    placeholder = { Text("例: 2024-09") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("history_editor_start_input"),
                )
                OutlinedTextField(
                    value = endDate,
                    onValueChange = { endDate = it },
                    label = { Text(if (ownershipOption.isCurrent) "終了予定（任意）" else "終了年月") },
                    placeholder = { Text(if (ownershipOption.isCurrent) "例: 2027-02" else "例: 2026-03") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("history_editor_end_input"),
                )
            }

            OutlinedTextField(
                value = memo,
                onValueChange = { memo = it },
                label = { Text("思い出・運用メモ（任意）") },
                placeholder = { Text("例: 初FeliCa機、バッテリー交換して3年愛用") },
                minLines = 2,
                maxLines = 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("history_editor_memo_input"),
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                items(DefaultDeviceColorSwatches, key = { it.name }) { swatch ->
                    val selected = swatch.colorHex == colorHex
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color(swatch.colorHex))
                            .border(
                                width = if (selected) 2.5.dp else 1.dp,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                },
                                shape = CircleShape,
                            )
                            .clickable {
                                haptics.selectionTick()
                                colorHex = swatch.colorHex
                            }
                            .semantics { contentDescription = "カラー ${swatch.name}" },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (selected) {
                            Icon(
                                imageVector = AppIcons.Check,
                                contentDescription = null,
                                tint = if (swatch.colorHex == 0xFFD9DFE6L || swatch.colorHex == 0xFFE3E7EEL) {
                                    Color.Black
                                } else {
                                    Color.White
                                },
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }

            if (onDelete != null) {
                TextButton(
                    onClick = {
                        haptics.selectionTick()
                        showDeleteConfirm = true
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("history_editor_delete_button"),
                ) {
                    Icon(
                        imageVector = AppIcons.Delete,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("この履歴を削除", color = MaterialTheme.colorScheme.error)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                ) {
                    Text("キャンセル")
                }
                Button(
                    onClick = {
                        val trimmed = deviceName.trim()
                        if (trimmed.isNotEmpty()) {
                            haptics.confirm()
                            onSave(
                                OwnershipHistoryEntity(
                                    id = initialEntry?.id ?: 0L,
                                    linkedDeviceId = initialEntry?.linkedDeviceId,
                                    deviceName = trimmed,
                                    startDate = startDate.trim(),
                                    endDate = endDate.trim(),
                                    isCurrent = ownershipOption.isCurrent,
                                    eventType = eventType.name,
                                    memo = memo.trim(),
                                    colorHex = colorHex,
                                    category = initialEntry?.category ?: DeviceCategory.SMARTPHONE.name,
                                ),
                            )
                        }
                    },
                    enabled = deviceName.isNotBlank(),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("history_editor_save_button"),
                ) {
                    Text("保存する")
                }
            }
        }
    }

    if (showDeleteConfirm && onDelete != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            icon = { Icon(AppIcons.Delete, contentDescription = null) },
            title = { Text("履歴を削除しますか？") },
            text = { Text("「$deviceName」を年表から削除します。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        haptics.reject()
                        showDeleteConfirm = false
                        onDelete()
                    },
                ) {
                    Text("削除", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("キャンセル")
                }
            },
        )
    }
}
