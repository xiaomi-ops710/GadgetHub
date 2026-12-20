package com.amiami.gadgethub.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.amiami.gadgethub.data.AppSettings
import com.amiami.gadgethub.data.GeminiConnectionTestResult
import com.amiami.gadgethub.data.GeminiModelOption
import com.amiami.gadgethub.data.GeminiSpecService
import com.amiami.gadgethub.data.RssFeedSource
import com.amiami.gadgethub.ui.components.ExpressiveSectionLabel
import com.amiami.gadgethub.ui.components.ExpressiveSettingsRow
import com.amiami.gadgethub.ui.components.ExpressiveSwitch
import com.amiami.gadgethub.ui.components.segmentedItemShape
import com.amiami.gadgethub.ui.haptics.rememberAppHaptics
import com.amiami.gadgethub.ui.icons.AppIcons
import com.amiami.gadgethub.util.ExternalUrlGuard

/**
 * Settings screen section: AI連携
 *
 * Clean Android 16 / Pixel Settings Expressive Segmented List:
 * 1. AI機能を使う (master switch; hides sub-rows & app-wide AI actions when OFF)
 * 2. APIキー (1-line status; tap opens clean modal sheet)
 * 3. モデル (1-line current model ID; tap opens model input + live list sheet)
 * 4. 最新情報を検索して補完 (Google Search Grounding switch)
 * 5. ボタンの発光演出 (Neural Expressive glow switch)
 * 6. 接続テスト (standard list row with compact inline result text)
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SettingsGeminiAiSection(
    settings: AppSettings,
    hasApiKey: Boolean,
    availableModels: List<GeminiModelOption>,
    isLoadingModels: Boolean,
    connectionTestResult: GeminiConnectionTestResult?,
    isTestingConnection: Boolean,
    onToggleAiEnabled: (Boolean) -> Unit,
    onToggleNeuralGlow: (Boolean) -> Unit,
    onSaveApiKey: (String) -> Unit,
    onClearApiKey: () -> Unit,
    onSetModelId: (String) -> Unit,
    onToggleGrounding: (Boolean) -> Unit,
    onFetchModels: () -> Unit,
    onTestConnection: () -> Unit,
) {
    val haptics = rememberAppHaptics()
    val motion = MaterialTheme.motionScheme
    var showApiKeySheet by remember { mutableStateOf(false) }
    var showModelSheet by remember { mutableStateOf(false) }

    Column {
        ExpressiveSectionLabel("AI連携")

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            // Row 0: Master AI toggle (always visible)
            ExpressiveSettingsRow(
                title = "AI機能を使う",
                subtitle = if (settings.aiEnabled) null else "AIボタンと設定を非表示",
                leadingIcon = AppIcons.GeminiSparkle,
                iconContainerColor = if (settings.aiEnabled) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
                iconTint = if (settings.aiEnabled) {
                    Color.White
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                shape = segmentedItemShape(
                    index = 0,
                    count = if (settings.aiEnabled) 6 else 1,
                ),
                onClick = {
                    val next = !settings.aiEnabled
                    haptics.toggle(next)
                    onToggleAiEnabled(next)
                },
                trailing = {
                    ExpressiveSwitch(
                        checked = settings.aiEnabled,
                        onCheckedChange = onToggleAiEnabled,
                        modifier = Modifier.testTag("settings_ai_enabled_switch"),
                    )
                },
                modifier = Modifier.testTag("settings_ai_enabled_row"),
            )

            AnimatedVisibility(
                visible = settings.aiEnabled,
                enter = expandVertically(motion.defaultSpatialSpec()) + fadeIn(motion.defaultEffectsSpec()),
                exit = shrinkVertically(motion.fastSpatialSpec()) + fadeOut(motion.fastEffectsSpec()),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    // Row 1: APIキー
                    ExpressiveSettingsRow(
                        title = "APIキー",
                        subtitle = if (hasApiKey) "設定済み" else "未設定",
                        leadingIcon = AppIcons.Key,
                        iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                        shape = segmentedItemShape(index = 1, count = 6),
                        onClick = {
                            haptics.selectionTick()
                            showApiKeySheet = true
                        },
                        modifier = Modifier.testTag("settings_api_key_row"),
                    )

                    // Row 2: モデル
                    ExpressiveSettingsRow(
                        title = "モデル",
                        subtitle = settings.geminiModelId.ifBlank { "gemini-2.5-flash" },
                        leadingIcon = AppIcons.Memory,
                        iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                        shape = segmentedItemShape(index = 2, count = 6),
                        onClick = {
                            haptics.selectionTick()
                            showModelSheet = true
                        },
                        modifier = Modifier.testTag("settings_model_row"),
                    )

                    // Row 3: 最新情報を検索して補完
                    ExpressiveSettingsRow(
                        title = "最新情報を検索して補完",
                        leadingIcon = AppIcons.Search,
                        iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                        shape = segmentedItemShape(index = 3, count = 6),
                        onClick = {
                            val next = !settings.geminiGroundingEnabled
                            haptics.toggle(next)
                            onToggleGrounding(next)
                        },
                        trailing = {
                            ExpressiveSwitch(
                                checked = settings.geminiGroundingEnabled,
                                onCheckedChange = onToggleGrounding,
                                modifier = Modifier.testTag("settings_gemini_grounding_switch"),
                            )
                        },
                    )

                    // Row 4: ボタンの発光演出
                    ExpressiveSettingsRow(
                        title = "ボタンの発光演出",
                        leadingIcon = AppIcons.Flare,
                        iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                        shape = segmentedItemShape(index = 4, count = 6),
                        onClick = {
                            val next = !settings.neuralGlowEnabled
                            haptics.toggle(next)
                            onToggleNeuralGlow(next)
                        },
                        trailing = {
                            ExpressiveSwitch(
                                checked = settings.neuralGlowEnabled,
                                onCheckedChange = onToggleNeuralGlow,
                                modifier = Modifier.testTag("settings_neural_glow_switch"),
                            )
                        },
                    )

                    // Row 5: 接続テスト (standard clean list item + compact inline status)
                    Surface(
                        shape = segmentedItemShape(index = 5, count = 6),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_gemini_test_button"),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = hasApiKey && !isTestingConnection) {
                                    haptics.selectionTick()
                                    onTestConnection()
                                }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.secondaryContainer),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = AppIcons.NetworkCheck,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = "接続テスト",
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = FontWeight.Medium,
                                        ),
                                        color = if (hasApiKey) {
                                            MaterialTheme.colorScheme.onSurface
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                    )
                                    Text(
                                        text = when {
                                            isTestingConnection -> "確認中..."
                                            !hasApiKey -> "APIキーを設定してください"
                                            else -> "タップして接続を確認"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (isTestingConnection) {
                                    LoadingIndicator(modifier = Modifier.size(22.dp))
                                }
                            }

                            connectionTestResult?.let { result ->
                                val resultColor = when {
                                    !result.isSuccess -> MaterialTheme.colorScheme.error
                                    result.isPartialWarning -> MaterialTheme.colorScheme.tertiary
                                    else -> MaterialTheme.colorScheme.primary
                                }
                                Text(
                                    text = result.message,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontWeight = FontWeight.Medium,
                                    ),
                                    color = resultColor,
                                    modifier = Modifier
                                        .padding(start = 54.dp)
                                        .testTag("settings_gemini_test_result"),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showApiKeySheet) {
        GeminiApiKeyBottomSheet(
            hasApiKey = hasApiKey,
            onDismiss = { showApiKeySheet = false },
            onSave = { key ->
                onSaveApiKey(key)
                showApiKeySheet = false
            },
            onClear = {
                onClearApiKey()
                showApiKeySheet = false
            },
        )
    }

    if (showModelSheet) {
        GeminiModelBottomSheet(
            currentModelId = settings.geminiModelId,
            hasApiKey = hasApiKey,
            availableModels = availableModels,
            isLoadingModels = isLoadingModels,
            onDismiss = { showModelSheet = false },
            onSelectModelId = { modelId ->
                onSetModelId(modelId)
                showModelSheet = false
            },
            onFetchModels = onFetchModels,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GeminiApiKeyBottomSheet(
    hasApiKey: Boolean,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
    onClear: () -> Unit,
) {
    val haptics = rememberAppHaptics()
    var apiKeyDraft by remember { mutableStateOf("") }
    var showApiKeyText by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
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
                text = "Gemini APIキー",
                style = MaterialTheme.typography.headlineSmall,
            )
            Text(
                text = if (hasApiKey) {
                    "端末内に暗号化保存されています。上書きする場合は新しいキーを入力してください。"
                } else {
                    "入力したAPIキーは端末内に暗号化して保存されます。"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
                value = apiKeyDraft,
                onValueChange = { apiKeyDraft = it },
                placeholder = { Text("AIza...") },
                singleLine = true,
                visualTransformation = if (showApiKeyText) {
                    VisualTransformation.None
                } else {
                    PasswordVisualTransformation()
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                trailingIcon = {
                    IconButton(
                        onClick = {
                            haptics.selectionTick()
                            showApiKeyText = !showApiKeyText
                        },
                        modifier = Modifier.testTag("settings_api_key_visibility_toggle"),
                    ) {
                        Icon(
                            imageVector = if (showApiKeyText) {
                                AppIcons.VisibilityOff
                            } else {
                                AppIcons.Visibility
                            },
                            contentDescription = if (showApiKeyText) {
                                "APIキーを隠す"
                            } else {
                                "APIキーを表示"
                            },
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_gemini_api_key_input"),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilledTonalButton(
                    onClick = {
                        haptics.confirm()
                        onSave(apiKeyDraft)
                    },
                    enabled = apiKeyDraft.isNotBlank(),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("settings_save_api_key_button"),
                ) {
                    Text(if (hasApiKey) "更新" else "保存")
                }
                if (hasApiKey) {
                    OutlinedButton(
                        onClick = {
                            haptics.reject()
                            onClear()
                        },
                        modifier = Modifier.testTag("settings_clear_api_key_button"),
                    ) {
                        Text("削除")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun GeminiModelBottomSheet(
    currentModelId: String,
    hasApiKey: Boolean,
    availableModels: List<GeminiModelOption>,
    isLoadingModels: Boolean,
    onDismiss: () -> Unit,
    onSelectModelId: (String) -> Unit,
    onFetchModels: () -> Unit,
) {
    val haptics = rememberAppHaptics()
    var modelDraft by remember(currentModelId) { mutableStateOf(currentModelId) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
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
                text = "Geminiモデル",
                style = MaterialTheme.typography.headlineSmall,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = modelDraft,
                    onValueChange = { modelDraft = it },
                    placeholder = { Text("例: gemini-2.5-flash") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("settings_gemini_model_input"),
                )
                FilledTonalButton(
                    onClick = {
                        haptics.confirm()
                        onSelectModelId(modelDraft)
                    },
                    enabled = modelDraft.isNotBlank(),
                    modifier = Modifier.testTag("settings_save_model_button"),
                ) {
                    Text("適用")
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(GeminiSpecService.suggestedModelHints, key = { it }) { hint ->
                    SuggestionChip(
                        onClick = {
                            haptics.selectionTick()
                            onSelectModelId(hint)
                        },
                        label = { Text(hint) },
                    )
                }
            }

            FilledTonalButton(
                onClick = {
                    haptics.selectionTick()
                    onFetchModels()
                },
                enabled = hasApiKey && !isLoadingModels,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_fetch_models_button"),
            ) {
                Text(if (isLoadingModels) "モデル一覧を取得中..." else "モデル一覧を取得")
            }

            if (isLoadingModels) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LoadingIndicator(modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(10.dp))
                    Text("取得中...", style = MaterialTheme.typography.bodySmall)
                }
            } else if (availableModels.isNotEmpty()) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 280.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    items(availableModels, key = { it.id }) { model ->
                        val selected = model.id == currentModelId
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (selected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    haptics.confirm()
                                    onSelectModelId(model.id)
                                },
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = model.id,
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = FontWeight.SemiBold,
                                        ),
                                    )
                                    if (model.displayName.isNotBlank() && model.displayName != model.id) {
                                        Text(
                                            text = model.displayName,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                if (selected) {
                                    Icon(
                                        imageVector = AppIcons.CheckCircle,
                                        contentDescription = "選択中",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Settings screen section: ニュースソース（RSS）
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsRssNewsSection(
    feeds: List<RssFeedSource>,
    ngWords: List<String> = emptyList(),
    isRefreshingNews: Boolean,
    onToggleFeed: (String, Boolean) -> Unit,
    onAddFeed: (name: String, url: String) -> Unit,
    onRemoveFeed: (String) -> Unit,
    onAddNgWord: (String) -> Unit = {},
    onRemoveNgWord: (String) -> Unit = {},
    onRefreshNews: () -> Unit,
    onClearImageCache: () -> Unit,
) {
    val haptics = rememberAppHaptics()
    var showAddDialog by remember { mutableStateOf(false) }
    var showAddNgWordDialog by remember { mutableStateOf(false) }

    Column {
        ExpressiveSectionLabel("ニュースソース（RSS）")
        val totalRows = feeds.size + 3
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            feeds.forEachIndexed { index, feed ->
                Surface(
                    shape = segmentedItemShape(index, totalRows),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.secondaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = AppIcons.RssFeed,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = feed.name,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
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
                            modifier = Modifier.testTag("settings_rss_toggle_${feed.id}"),
                        )
                        if (feeds.size > 1) {
                            IconButton(
                                onClick = {
                                    haptics.reject()
                                    onRemoveFeed(feed.id)
                                },
                                modifier = Modifier.testTag("settings_rss_delete_${feed.id}"),
                            ) {
                                Icon(
                                    imageVector = AppIcons.Delete,
                                    contentDescription = "${feed.name} を削除",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }

            ExpressiveSettingsRow(
                title = "RSSソースを追加",
                subtitle = "RSS 1.0 / 2.0 / Atom に対応",
                leadingIcon = AppIcons.Add,
                iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
                iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                shape = segmentedItemShape(feeds.size, totalRows),
                onClick = {
                    haptics.selectionTick()
                    showAddDialog = true
                },
                modifier = Modifier.testTag("settings_add_rss_button"),
            )

            // NG Word Exclusion row
            Surface(
                shape = segmentedItemShape(feeds.size + 1, totalRows),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = AppIcons.FilterList,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "NGワード除外",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = if (ngWords.isEmpty()) {
                                    "指定ワードを含む記事を自動で非表示"
                                } else {
                                    "${ngWords.size}件のワードを除外中（タップで削除）"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        TextButton(
                            onClick = {
                                haptics.selectionTick()
                                showAddNgWordDialog = true
                            },
                            modifier = Modifier.testTag("settings_add_ng_word_button"),
                        ) {
                            Text("追加")
                        }
                    }

                    if (ngWords.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.testTag("settings_ng_words_flow"),
                        ) {
                            ngWords.forEach { word ->
                                Surface(
                                    onClick = {
                                        haptics.reject()
                                        onRemoveNgWord(word)
                                    },
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("settings_ng_word_chip_$word"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Text(
                                            text = word,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                        )
                                        Icon(
                                            imageVector = AppIcons.Close,
                                            contentDescription = "「$word」を削除",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(14.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Surface(
                shape = segmentedItemShape(feeds.size + 2, totalRows),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    FilledTonalButton(
                        onClick = {
                            haptics.selectionTick()
                            onRefreshNews()
                        },
                        enabled = !isRefreshingNews,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_refresh_news_button"),
                    ) {
                        Icon(
                            imageVector = AppIcons.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isRefreshingNews) "更新中..." else "今すぐ更新",
                            maxLines = 1,
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            haptics.selectionTick()
                            onClearImageCache()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_clear_news_cache_button"),
                    ) {
                        Text(
                            text = "キャッシュ削除",
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddRssFeedDialog(
            onDismiss = { showAddDialog = false },
            onAdd = { name, url ->
                showAddDialog = false
                onAddFeed(name, url)
            },
        )
    }

    if (showAddNgWordDialog) {
        AddNgWordDialog(
            onDismiss = { showAddNgWordDialog = false },
            onAdd = { word ->
                showAddNgWordDialog = false
                onAddNgWord(word)
            },
        )
    }
}

@Composable
private fun AddNgWordDialog(
    onDismiss: () -> Unit,
    onAdd: (String) -> Unit,
) {
    var input by remember { mutableStateOf("") }
    val haptics = rememberAppHaptics()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("NGワードを追加") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "タイトルまたは要約に含まれる記事をニュース一覧から自動で除外します。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    label = { Text("除外ワード") },
                    placeholder = { Text("例: セール, 広告, PR") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_ng_word_input"),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val trimmed = input.trim()
                    if (trimmed.isNotEmpty()) {
                        haptics.confirm()
                        onAdd(trimmed)
                    }
                },
                enabled = input.trim().isNotEmpty(),
                modifier = Modifier.testTag("add_ng_word_confirm_button"),
            ) {
                Text("追加")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("キャンセル")
            }
        },
    )
}

@Composable
private fun AddRssFeedDialog(
    onDismiss: () -> Unit,
    onAdd: (name: String, url: String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val haptics = rememberAppHaptics()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("RSSソースを追加") },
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
                if (error != null) {
                    Text(
                        text = error ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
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
                        onAdd(resolvedName, trimmedUrl)
                    }
                },
                modifier = Modifier.testTag("add_rss_confirm_button"),
            ) {
                Text("追加")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("キャンセル")
            }
        },
    )
}
