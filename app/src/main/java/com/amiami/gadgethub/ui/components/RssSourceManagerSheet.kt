package com.amiami.gadgethub.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.amiami.gadgethub.data.RssFeedSource
import com.amiami.gadgethub.ui.haptics.rememberAppHaptics
import com.amiami.gadgethub.ui.icons.AppIcons
import com.amiami.gadgethub.util.ExternalUrlGuard

val RssFeedCategoryPresets = listOf("総合", "スマホ", "パソコン", "オーディオ", "ウェアラブル", "レビュー")

/**
 * Shared Material 3 Expressive RSS Source Manager ModalBottomSheet.
 * Accessible from both Settings ("RSSソース") and the News screen top bar (left of Refresh).
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun RssSourceManagerSheet(
    feeds: List<RssFeedSource>,
    onToggleFeed: (String, Boolean) -> Unit,
    onAddFeed: (name: String, url: String, category: String) -> Unit,
    onUpdateFeed: (feedId: String, name: String, url: String, category: String) -> Unit,
    onRemoveFeed: (String) -> Unit,
    onMoveFeed: (feedId: String, moveUp: Boolean) -> Unit,
    onResetDefaultFeeds: () -> Unit,
    onDismiss: () -> Unit,
) {
    val haptics = rememberAppHaptics()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showAddDialog by remember { mutableStateOf(false) }
    var editingFeed by remember { mutableStateOf<RssFeedSource?>(null) }
    var pendingDeleteFeed by remember { mutableStateOf<RssFeedSource?>(null) }
    var showResetConfirm by remember { mutableStateOf(false) }

    val enabledCount = feeds.count { it.enabled }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.testTag("rss_source_manager_sheet"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Header row with title, count summary, and circular close button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "RSSソース管理",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "登録中 ${feeds.size}件・有効 ${enabledCount}件",
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag("rss_manager_summary_text"),
                    )
                }
                ExpressiveTopBarIconButton(
                    icon = AppIcons.Close,
                    contentDescription = "閉じる",
                    onClick = onDismiss,
                    modifier = Modifier.testTag("rss_manager_close_button"),
                )
            }

            if (feeds.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.secondaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = AppIcons.RssFeed,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                        Text(
                            text = "RSSソースが登録されていません",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "お気に入りのガジェット系サイトを追加するとニュースに反映されます",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 390.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    contentPadding = PaddingValues(vertical = 2.dp),
                ) {
                    itemsIndexed(
                        items = feeds,
                        key = { _, feed -> feed.id },
                    ) { index, feed ->
                        Surface(
                            shape = segmentedItemShape(index, feeds.size, outerRadius = 22.dp, innerRadius = 6.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateItem()
                                .testTag("rss_manager_item_${feed.id}"),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 14.dp, end = 10.dp, top = 12.dp, bottom = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (feed.enabled) {
                                                    MaterialTheme.colorScheme.primaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.surfaceContainerHighest
                                                },
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = AppIcons.RssFeed,
                                            contentDescription = null,
                                            tint = if (feed.enabled) {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            modifier = Modifier.size(19.dp),
                                        )
                                    }

                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Text(
                                                text = feed.name,
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    fontWeight = FontWeight.SemiBold,
                                                ),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false),
                                            )
                                            if (feed.category.isNotBlank()) {
                                                Surface(
                                                    shape = CircleShape,
                                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                                ) {
                                                    Text(
                                                        text = feed.category,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                        maxLines = 1,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = feed.url,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }

                                    ExpressiveSwitch(
                                        checked = feed.enabled,
                                        onCheckedChange = { enabled -> onToggleFeed(feed.id, enabled) },
                                        modifier = Modifier.testTag("rss_manager_toggle_${feed.id}"),
                                    )
                                }

                                // Compact action row: move up, move down, edit, delete (all 48dp touch targets)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.End,
                                ) {
                                    if (feeds.size > 1) {
                                        IconButton(
                                            onClick = {
                                                haptics.selectionTick()
                                                onMoveFeed(feed.id, true)
                                            },
                                            enabled = index > 0,
                                            modifier = Modifier.testTag("rss_manager_up_${feed.id}"),
                                        ) {
                                            Icon(
                                                imageVector = AppIcons.KeyboardArrowDown,
                                                contentDescription = "${feed.name} を上へ移動",
                                                tint = if (index > 0) {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                                                },
                                                modifier = Modifier
                                                    .size(20.dp)
                                                    .graphicsLayer { rotationZ = 180f },
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                haptics.selectionTick()
                                                onMoveFeed(feed.id, false)
                                            },
                                            enabled = index < feeds.lastIndex,
                                            modifier = Modifier.testTag("rss_manager_down_${feed.id}"),
                                        ) {
                                            Icon(
                                                imageVector = AppIcons.KeyboardArrowDown,
                                                contentDescription = "${feed.name} を下へ移動",
                                                tint = if (index < feeds.lastIndex) {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                                                },
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                    }

                                    IconButton(
                                        onClick = {
                                            haptics.selectionTick()
                                            editingFeed = feed
                                        },
                                        modifier = Modifier.testTag("rss_manager_edit_${feed.id}"),
                                    ) {
                                        Icon(
                                            imageVector = AppIcons.Edit,
                                            contentDescription = "${feed.name} を編集",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }

                                    if (feeds.size > 1) {
                                        IconButton(
                                            onClick = {
                                                haptics.selectionTick()
                                                pendingDeleteFeed = feed
                                            },
                                            modifier = Modifier.testTag("rss_manager_delete_${feed.id}"),
                                        ) {
                                            Icon(
                                                imageVector = AppIcons.Delete,
                                                contentDescription = "${feed.name} を削除",
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Bottom action bar: Add new source + Reset to defaults
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilledTonalButton(
                    onClick = {
                        haptics.selectionTick()
                        showAddDialog = true
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("rss_manager_add_button"),
                ) {
                    Icon(
                        imageVector = AppIcons.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("RSSソースを追加", maxLines = 1)
                }
                OutlinedButton(
                    onClick = {
                        haptics.selectionTick()
                        showResetConfirm = true
                    },
                    modifier = Modifier.testTag("rss_manager_reset_button"),
                ) {
                    Icon(
                        imageVector = AppIcons.RestartAlt,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("既定に戻す", maxLines = 1)
                }
            }
        }
    }

    if (showAddDialog) {
        RssFeedEditorDialog(
            initialFeed = null,
            onDismiss = { showAddDialog = false },
            onSave = { name, url, category ->
                showAddDialog = false
                onAddFeed(name, url, category)
            },
        )
    }

    editingFeed?.let { feed ->
        RssFeedEditorDialog(
            initialFeed = feed,
            onDismiss = { editingFeed = null },
            onSave = { name, url, category ->
                editingFeed = null
                onUpdateFeed(feed.id, name, url, category)
            },
        )
    }

    pendingDeleteFeed?.let { feed ->
        AlertDialog(
            onDismissRequest = { pendingDeleteFeed = null },
            title = { Text("RSSソースを削除") },
            text = { Text("「${feed.name}」を一覧から削除しますか？") },
            confirmButton = {
                TextButton(
                    onClick = {
                        haptics.reject()
                        onRemoveFeed(feed.id)
                        pendingDeleteFeed = null
                    },
                ) {
                    Text("削除", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteFeed = null }) {
                    Text("キャンセル")
                }
            },
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("既定のRSSソースに戻す") },
            text = { Text("現在のソース一覧をアプリ標準のRSSソースにリセットしますか？") },
            confirmButton = {
                TextButton(
                    onClick = {
                        haptics.confirm()
                        showResetConfirm = false
                        onResetDefaultFeeds()
                    },
                ) {
                    Text("リセット")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text("キャンセル")
                }
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RssFeedEditorDialog(
    initialFeed: RssFeedSource?,
    onDismiss: () -> Unit,
    onSave: (name: String, url: String, category: String) -> Unit,
) {
    val isEditing = initialFeed != null
    var name by remember(initialFeed) { mutableStateOf(initialFeed?.name.orEmpty()) }
    var url by remember(initialFeed) { mutableStateOf(initialFeed?.url.orEmpty()) }
    var category by remember(initialFeed) { mutableStateOf(initialFeed?.category.orEmpty()) }
    var error by remember { mutableStateOf<String?>(null) }
    val haptics = rememberAppHaptics()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isEditing) "RSSソースを編集" else "RSSソースを追加") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("サイト名") },
                    placeholder = { Text("例: テック系ニュースサイト") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_rss_name_input"),
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = {
                        url = it
                        error = null
                    },
                    label = { Text("RSS / Atom URL") },
                    placeholder = { Text("https://example.com/feed.xml") },
                    singleLine = true,
                    isError = error != null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_rss_url_input"),
                )
                AnimatedVisibility(
                    visible = error != null,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut(),
                ) {
                    Text(
                        text = error.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "カテゴリタグ（任意）",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        RssFeedCategoryPresets.forEach { preset ->
                            ExpressiveFilterChip(
                                selected = category == preset,
                                onClick = {
                                    category = if (category == preset) "" else preset
                                },
                                label = preset,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val trimmedUrl = url.trim()
                    val validation = ExternalUrlGuard.validatePublicHttpUrl(trimmedUrl)
                    if (validation.isFailure) {
                        haptics.reject()
                        error = validation.exceptionOrNull()?.message ?: "有効なURLを入力してください"
                    } else {
                        haptics.confirm()
                        val resolvedName = name.trim().ifBlank {
                            validation.getOrNull()?.host ?: "カスタムRSS"
                        }
                        onSave(resolvedName, trimmedUrl, category.trim())
                    }
                },
                modifier = Modifier.testTag("add_rss_confirm_button"),
            ) {
                Text(if (isEditing) "保存" else "追加")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("キャンセル")
            }
        },
    )
}
