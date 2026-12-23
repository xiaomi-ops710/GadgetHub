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
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.amiami.gadgethub.data.GeminiModelPolicy
import com.amiami.gadgethub.data.GeminiModelTier
import com.amiami.gadgethub.data.RssFeedSource
import com.amiami.gadgethub.ui.components.ExpressiveSectionLabel
import com.amiami.gadgethub.ui.components.ExpressiveSettingsRow
import com.amiami.gadgethub.ui.components.ExpressiveSwitch
import com.amiami.gadgethub.ui.components.RssSourceManagerSheet
import com.amiami.gadgethub.ui.components.segmentedItemShape
import com.amiami.gadgethub.ui.haptics.rememberAppHaptics
import com.amiami.gadgethub.ui.icons.AppIcons

/**
 * Settings screen section: AI連携
 *
 * Clean Android 16 / Pixel Settings Expressive Segmented List:
 * 1. AI機能を使う (master switch; hides sub-rows & app-wide AI actions when OFF)
 * 2. APIキー (1-line status; tap opens clean modal sheet)
 * 3. モデル (1-line current model ID; tap opens dynamic ListModels sheet)
 * 4. 失敗時は設定モデルも切替 (toggle: OFF = temporary 3.5 Flash-Lite fallback, ON = persist switched model)
 * 5. 最新情報を検索して補完 (Google Search Grounding switch)
 * 6. ボタンの発光演出 (Neural Expressive glow switch)
 * 7. 接続テスト (standard list row with compact inline result text)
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
    onToggleAiAutoFallbackPersist: (Boolean) -> Unit = {},
    onToggleGrounding: (Boolean) -> Unit,
    onFetchModels: () -> Unit,
    onTestConnection: () -> Unit,
) {
    val haptics = rememberAppHaptics()
    val motion = MaterialTheme.motionScheme
    var showApiKeySheet by remember { mutableStateOf(false) }
    var showModelSheet by remember { mutableStateOf(false) }
    val expandedRowCount = 7

    Column {
        ExpressiveSectionLabel("AI連携")

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            // Row 0: Master AI toggle (only 1 AI logo in Settings)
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
                    count = if (settings.aiEnabled) expandedRowCount else 1,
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
                        shape = segmentedItemShape(index = 1, count = expandedRowCount),
                        onClick = {
                            haptics.selectionTick()
                            showApiKeySheet = true
                        },
                        modifier = Modifier.testTag("settings_api_key_row"),
                    )

                    // Row 2: モデル
                    ExpressiveSettingsRow(
                        title = "モデル",
                        subtitle = settings.geminiModelId.ifBlank { GeminiModelPolicy.DEFAULT_FALLBACK_MODEL_ID },
                        leadingIcon = AppIcons.Memory,
                        iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                        shape = segmentedItemShape(index = 2, count = expandedRowCount),
                        onClick = {
                            haptics.selectionTick()
                            showModelSheet = true
                        },
                        modifier = Modifier.testTag("settings_model_row"),
                    )

                    // Row 3: 自動フォールバック時の設定モデル切替
                    ExpressiveSettingsRow(
                        title = "代替時に設定モデルも変更",
                        subtitle = if (settings.aiAutoFallbackPersistModel) {
                            "3.5 Flash-Liteへ自動切替後、設定も更新"
                        } else {
                            "応答失敗時のみ一時的に3.5 Flash-Liteを使用"
                        },
                        leadingIcon = AppIcons.SwapHoriz,
                        iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                        shape = segmentedItemShape(index = 3, count = expandedRowCount),
                        onClick = {
                            val next = !settings.aiAutoFallbackPersistModel
                            haptics.toggle(next)
                            onToggleAiAutoFallbackPersist(next)
                        },
                        trailing = {
                            ExpressiveSwitch(
                                checked = settings.aiAutoFallbackPersistModel,
                                onCheckedChange = onToggleAiAutoFallbackPersist,
                                modifier = Modifier.testTag("settings_ai_fallback_persist_switch"),
                            )
                        },
                        modifier = Modifier.testTag("settings_ai_fallback_persist_row"),
                    )

                    // Row 4: 最新情報を検索して補完
                    ExpressiveSettingsRow(
                        title = "最新情報を検索して補完",
                        subtitle = "無料枠や一部モデルでは上限（HTTP 429）時に自動で検索なし取得へ切り替わります",
                        leadingIcon = AppIcons.Search,
                        iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                        shape = segmentedItemShape(index = 4, count = expandedRowCount),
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

                    // Row 5: ボタンの発光演出
                    ExpressiveSettingsRow(
                        title = "ボタンの発光演出",
                        leadingIcon = AppIcons.Flare,
                        iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                        shape = segmentedItemShape(index = 5, count = expandedRowCount),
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

                    // Row 6: 接続テスト
                    Surface(
                        shape = segmentedItemShape(index = 6, count = expandedRowCount),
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
                .navigationBarsPadding()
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
    var autoFetchRequested by remember { mutableStateOf(false) }

    // Automatically fetch live models from ListModels API when sheet opens and cache is empty
    LaunchedEffect(hasApiKey, availableModels.isEmpty()) {
        if (hasApiKey && availableModels.isEmpty() && !isLoadingModels && !autoFetchRequested) {
            autoFetchRequested = true
            onFetchModels()
        }
    }

    val displayedModels = remember(availableModels) {
        if (availableModels.isNotEmpty()) {
            availableModels
        } else {
            GeminiModelPolicy.offlineFallbackPresets
        }
    }
    val showingLiveModels = availableModels.isNotEmpty()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.testTag("settings_gemini_model_sheet"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Geminiモデル",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    )
                    Text(
                        text = if (showingLiveModels) {
                            "APIキーで利用可能な最新モデル（${displayedModels.size}件）"
                        } else if (hasApiKey) {
                            "最新の推奨プリセット（更新ボタンで一覧を取得）"
                        } else {
                            "APIキー設定後に利用可能なモデルを自動取得できます"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(
                    onClick = {
                        haptics.selectionTick()
                        onFetchModels()
                    },
                    enabled = hasApiKey && !isLoadingModels,
                    modifier = Modifier.testTag("settings_fetch_models_button"),
                ) {
                    if (isLoadingModels) {
                        LoadingIndicator(modifier = Modifier.size(22.dp))
                    } else {
                        Icon(
                            imageVector = AppIcons.Refresh,
                            contentDescription = "モデル一覧を再取得",
                            tint = if (hasApiKey) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                            },
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = modelDraft,
                    onValueChange = { modelDraft = it },
                    placeholder = { Text("例: ${GeminiModelPolicy.DEFAULT_FALLBACK_MODEL_ID}") },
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

            if (isLoadingModels && availableModels.isEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 20.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LoadingIndicator(modifier = Modifier.size(26.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "利用可能なモデルを取得しています…",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    itemsIndexed(displayedModels, key = { _, m -> m.id }) { index, model ->
                        val selected = model.id == currentModelId
                        Surface(
                            shape = segmentedItemShape(index, displayedModels.size),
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
                                }
                                .testTag("settings_model_option_${model.id}"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = model.id,
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontWeight = FontWeight.SemiBold,
                                            ),
                                            color = if (selected) {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            },
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false),
                                        )
                                        GeminiTierBadge(tier = model.tier, selected = selected)
                                    }
                                    if (model.displayName.isNotBlank() && model.displayName != model.id) {
                                        Text(
                                            text = model.displayName,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (selected) {
                                                MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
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

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "混雑や一時エラー時は自動で 3.5 Flash-Lite へフォールバックします（401/403やオフライン時は再試行しません）。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                )
            }
        }
    }
}

@Composable
private fun GeminiTierBadge(
    tier: GeminiModelTier,
    selected: Boolean,
) {
    val container = when (tier) {
        GeminiModelTier.FAST_LITE -> if (selected) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
        } else {
            MaterialTheme.colorScheme.tertiaryContainer
        }
        GeminiModelTier.STANDARD -> if (selected) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
        } else {
            MaterialTheme.colorScheme.secondaryContainer
        }
        GeminiModelTier.HIGH_PERF -> if (selected) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
        } else {
            MaterialTheme.colorScheme.primaryContainer
        }
    }
    val content = when (tier) {
        GeminiModelTier.FAST_LITE -> if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onTertiaryContainer
        GeminiModelTier.STANDARD -> if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSecondaryContainer
        GeminiModelTier.HIGH_PERF -> if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onPrimaryContainer
    }
    Surface(
        shape = CircleShape,
        color = container,
    ) {
        Text(
            text = tier.label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = content,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
        )
    }
}

/**
 * Settings screen section: ニュース（RSS）
 *
 * Consolidated clean M3E Segmented List:
 * 1. RSSソース (1 compact summary row opening the shared RssSourceManagerSheet)
 * 2. NGワード除外
 * 3. 今すぐ更新 / キャッシュ削除
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsRssNewsSection(
    feeds: List<RssFeedSource>,
    ngWords: List<String> = emptyList(),
    isRefreshingNews: Boolean,
    onToggleFeed: (String, Boolean) -> Unit,
    onAddFeed: (name: String, url: String, category: String) -> Unit,
    onUpdateFeed: (feedId: String, name: String, url: String, category: String) -> Unit = { _, _, _, _ -> },
    onRemoveFeed: (String) -> Unit,
    onMoveFeed: (feedId: String, moveUp: Boolean) -> Unit = { _, _ -> },
    onResetDefaultFeeds: () -> Unit = {},
    onAddNgWord: (String) -> Unit = {},
    onRemoveNgWord: (String) -> Unit = {},
    onRefreshNews: () -> Unit,
    onClearImageCache: () -> Unit,
) {
    val haptics = rememberAppHaptics()
    var showRssManagerSheet by remember { mutableStateOf(false) }
    var showAddNgWordDialog by remember { mutableStateOf(false) }
    val enabledCount = feeds.count { it.enabled }

    Column {
        ExpressiveSectionLabel("ニュース（RSS）")
        val totalRows = 3
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            // Row 0: Consolidated RSS sources summary row
            ExpressiveSettingsRow(
                title = "RSSソース",
                subtitle = "登録中 ${feeds.size}件・有効 ${enabledCount}件",
                leadingIcon = AppIcons.RssFeed,
                iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
                iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                shape = segmentedItemShape(0, totalRows),
                onClick = {
                    haptics.selectionTick()
                    showRssManagerSheet = true
                },
                trailing = {
                    Icon(
                        imageVector = AppIcons.ChevronRight,
                        contentDescription = "RSSソースを管理",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                },
                modifier = Modifier.testTag("settings_rss_sources_row"),
            )

            // Row 1: NG Word Exclusion
            Surface(
                shape = segmentedItemShape(1, totalRows),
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

            // Row 2: Refresh & Clear Cache actions
            Surface(
                shape = segmentedItemShape(2, totalRows),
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

    if (showRssManagerSheet) {
        RssSourceManagerSheet(
            feeds = feeds,
            onToggleFeed = onToggleFeed,
            onAddFeed = onAddFeed,
            onUpdateFeed = onUpdateFeed,
            onRemoveFeed = onRemoveFeed,
            onMoveFeed = onMoveFeed,
            onResetDefaultFeeds = onResetDefaultFeeds,
            onDismiss = { showRssManagerSheet = false },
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
