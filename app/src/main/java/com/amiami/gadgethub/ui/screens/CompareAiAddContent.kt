package com.amiami.gadgethub.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.amiami.gadgethub.data.AiDeviceSpecDraft
import com.amiami.gadgethub.data.AiPcCandidate
import com.amiami.gadgethub.data.DeviceCategory
import com.amiami.gadgethub.ui.components.DeviceIllustrationCanvas
import com.amiami.gadgethub.ui.components.ExpressiveTopBarIconButton
import com.amiami.gadgethub.ui.components.deviceCategoryIcon
import com.amiami.gadgethub.ui.haptics.rememberAppHaptics
import com.amiami.gadgethub.ui.icons.AppIcons
import com.amiami.gadgethub.util.AiErrorFormatter

private data class CompareAiCategoryOption(
    val label: String,
    val category: DeviceCategory?,
    val icon: ImageVector,
    val testTag: String,
)

/**
 * M3E refreshed "AIで追加" content inside CompareAddDeviceSheet.
 * Matches AiQuickAddSheet polish while keeping strictly at most 1 AI logo visible on screen.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)
@Composable
internal fun CompareAiAddContent(
    initialCategoryHint: DeviceCategory?,
    hasGeminiApiKey: Boolean,
    geminiGroundingEnabled: Boolean,
    onFetchAiSpecDraft: (
        deviceName: String,
        targetCategory: DeviceCategory?,
        variantHint: String,
        onStage: (String) -> Unit,
        onComplete: (Result<AiDeviceSpecDraft>) -> Unit,
    ) -> Unit,
    onCancelAiFetch: () -> Unit,
    onAddDraftToCompare: (AiDeviceSpecDraft) -> Unit,
    onBackToChoose: () -> Unit,
    onOpenSettings: () -> Unit,
    onClose: () -> Unit,
) {
    val haptics = rememberAppHaptics()
    val clipboard = LocalClipboardManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    var queryText by remember { mutableStateOf("") }
    var variantHintText by remember { mutableStateOf("") }
    var categoryHint by remember(initialCategoryHint) { mutableStateOf(initialCategoryHint) }
    var isFetching by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf("機種名から公開スペックを取得しています…") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var draft by remember { mutableStateOf<AiDeviceSpecDraft?>(null) }
    var selectedCategory by remember {
        mutableStateOf(initialCategoryHint ?: DeviceCategory.SMARTPHONE)
    }

    DisposableEffect(Unit) {
        onDispose { onCancelAiFetch() }
    }

    val startFetch: (String, DeviceCategory?, String) -> Unit = { rawQuery, hint, rawVariantHint ->
        val clean = rawQuery.trim()
        val cleanHint = rawVariantHint.trim()
        if (clean.isNotEmpty() && !isFetching) {
            keyboardController?.hide()
            haptics.selectionTick()
            isFetching = true
            errorMessage = null
            statusText = if (hint == DeviceCategory.PC) {
                "PC構成の公式スペックを取得しています…"
            } else {
                "公開スペックを取得しています…"
            }
            onFetchAiSpecDraft(
                clean,
                hint,
                cleanHint,
                { stage -> statusText = stage },
                { result ->
                    isFetching = false
                    result.onSuccess { fetched ->
                        draft = fetched
                        selectedCategory = fetched.category
                        errorMessage = null
                        haptics.confirm()
                    }.onFailure { err ->
                        errorMessage = err.message ?: "AIスペック取得に失敗しました"
                        haptics.reject()
                    }
                },
            )
        }
    }

    val hintOptions = remember {
        listOf(
            CompareAiCategoryOption("自動判定", null, AppIcons.Apps, "compare_ai_hint_auto"),
            CompareAiCategoryOption("スマホ・タブレット", DeviceCategory.SMARTPHONE, AppIcons.Devices, "compare_ai_hint_mobile"),
            CompareAiCategoryOption("イヤホン", DeviceCategory.EARPHONES, AppIcons.Headphones, "compare_ai_hint_earphones"),
            CompareAiCategoryOption("スマートウォッチ", DeviceCategory.SMARTWATCH, AppIcons.Watch, "compare_ai_hint_smartwatch"),
            CompareAiCategoryOption("パソコン", DeviceCategory.PC, AppIcons.Laptop, "compare_ai_hint_pc"),
        )
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Header (strictly no AI logo here; single AI logo lives on primary fetch CTA)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ExpressiveTopBarIconButton(
                icon = AppIcons.ArrowBack,
                contentDescription = "選択画面に戻る",
                onClick = {
                    if (isFetching) onCancelAiFetch()
                    onBackToChoose()
                },
                modifier = Modifier.testTag("compare_ai_add_back"),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "AIで比較へ追加",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "プレビュー確認してから比較表に追加できます",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            ExpressiveTopBarIconButton(
                icon = AppIcons.Close,
                contentDescription = "閉じる",
                onClick = {
                    if (isFetching) onCancelAiFetch()
                    onClose()
                },
                modifier = Modifier.testTag("compare_ai_add_close"),
            )
        }

        if (!hasGeminiApiKey) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "Gemini APIキーが未設定です",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                    Text(
                        text = "設定でAPIキーを登録すると、未登録の機種も機種名からスペックを取得してそのまま比較できます。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.9f),
                    )
                    FilledTonalButton(
                        onClick = {
                            onCancelAiFetch()
                            onOpenSettings()
                        },
                        modifier = Modifier.testTag("compare_ai_open_settings"),
                    ) {
                        Icon(
                            imageVector = AppIcons.Settings,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("設定でAPIキーを入力")
                    }
                }
            }
            return
        }

        // Input Card
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
            ),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = queryText,
                    onValueChange = { queryText = it },
                    label = { Text("比較したい機種名") },
                    placeholder = {
                        Text(
                            when (categoryHint) {
                                DeviceCategory.PC -> "例: MacBook Air 13 M4 / ThinkPad X1 Carbon"
                                DeviceCategory.EARPHONES -> "例: AirPods Pro 2 / WF-1000XM5"
                                DeviceCategory.SMARTWATCH -> "例: Apple Watch Series 10 / Pixel Watch 3"
                                else -> "例: Xiaomi 15 / Galaxy S25 Ultra / iPhone 16 Pro"
                            },
                        )
                    },
                    singleLine = true,
                    enabled = !isFetching,
                    shape = RoundedCornerShape(16.dp),
                    leadingIcon = {
                        Icon(
                            imageVector = AppIcons.Search,
                            contentDescription = null,
                        )
                    },
                    trailingIcon = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (queryText.isNotEmpty() && !isFetching) {
                                IconButton(
                                    onClick = { queryText = "" },
                                    modifier = Modifier.testTag("compare_add_ai_clear"),
                                ) {
                                    Icon(
                                        imageVector = AppIcons.Close,
                                        contentDescription = "入力をクリア",
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                            IconButton(
                                onClick = {
                                    val clipText = clipboard.getText()?.text?.trim().orEmpty()
                                    if (clipText.isNotEmpty()) {
                                        haptics.selectionTick()
                                        queryText = clipText.lines().first().take(80)
                                    }
                                },
                                enabled = !isFetching,
                                modifier = Modifier.testTag("compare_add_ai_paste"),
                            ) {
                                Icon(
                                    imageVector = AppIcons.ContentPaste,
                                    contentDescription = "クリップボードから貼り付け",
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = { startFetch(queryText, categoryHint, variantHintText) },
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("compare_add_ai_input"),
                )

                // Optional PC / variant hint
                AnimatedVisibility(
                    visible = categoryHint == DeviceCategory.PC || selectedCategory == DeviceCategory.PC,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    OutlinedTextField(
                        value = variantHintText,
                        onValueChange = { variantHintText = it },
                        label = { Text("構成・型番ヒント（任意）") },
                        placeholder = { Text("例: Core Ultra 7 / 32GB / 1TB") },
                        singleLine = true,
                        enabled = !isFetching,
                        shape = RoundedCornerShape(16.dp),
                        leadingIcon = {
                            Icon(
                                imageVector = AppIcons.DeveloperBoard,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        trailingIcon = {
                            if (variantHintText.isNotEmpty() && !isFetching) {
                                IconButton(
                                    onClick = { variantHintText = "" },
                                    modifier = Modifier.testTag("compare_add_ai_variant_clear"),
                                ) {
                                    Icon(
                                        imageVector = AppIcons.Close,
                                        contentDescription = "構成ヒントをクリア",
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = { startFetch(queryText, categoryHint, variantHintText) },
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("compare_add_ai_variant_hint"),
                    )
                }

                // Category Hint Chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    hintOptions.forEach { option ->
                        FilterChip(
                            selected = categoryHint == option.category,
                            onClick = {
                                haptics.selectionTick()
                                categoryHint = option.category
                            },
                            enabled = !isFetching,
                            label = { Text(option.label) },
                            leadingIcon = {
                                Icon(
                                    imageVector = option.icon,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            modifier = Modifier.testTag(option.testTag),
                        )
                    }
                }

                // Grounding tip for PCs
                AnimatedVisibility(
                    visible = categoryHint == DeviceCategory.PC && !geminiGroundingEnabled,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = AppIcons.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "PCの型番精度を高めるにはGoogle検索グラウンディングONがおすすめです",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(
                                onClick = {
                                    onCancelAiFetch()
                                    onOpenSettings()
                                },
                            ) {
                                Text("設定")
                            }
                        }
                    }
                }

                // Single AI logo in this entire sheet lives right here on the primary CTA
                Button(
                    onClick = { startFetch(queryText, categoryHint, variantHintText) },
                    enabled = queryText.isNotBlank() && !isFetching,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("compare_add_ai_button"),
                ) {
                    Icon(
                        imageVector = AppIcons.GeminiSparkle,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (draft == null) "AIでスペックを取得" else "もう一度取得する",
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }

        // Loading Card
        AnimatedVisibility(
            visible = isFetching,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("compare_add_ai_aurora"),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CircularWavyProgressIndicator(modifier = Modifier.size(30.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "「${queryText.trim()}」のスペックを整理しています",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        TextButton(
                            onClick = {
                                onCancelAiFetch()
                                isFetching = false
                            },
                            modifier = Modifier.testTag("compare_add_ai_cancel"),
                        ) {
                            Text("中止")
                        }
                    }
                    LinearWavyProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
            }
        }

        // Structured Error Card
        AnimatedVisibility(
            visible = !isFetching && errorMessage != null,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            val rawError = errorMessage.orEmpty()
            val formatted = remember(rawError) { AiErrorFormatter.format(rawError) }
            var showTechnicalDetail by remember(rawError) { mutableStateOf(false) }

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("compare_add_ai_error"),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = AppIcons.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = formatted.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Text(
                        text = formatted.cause,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.92f),
                    )
                    Text(
                        text = formatted.actionHint,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                    )
                    if (formatted.technicalDetail.isNotBlank()) {
                        TextButton(
                            onClick = { showTechnicalDetail = !showTechnicalDetail },
                        ) {
                            Text(
                                text = if (showTechnicalDetail) "詳細を隠す" else "詳細を表示",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                            )
                        }
                        AnimatedVisibility(visible = showTechnicalDetail) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.35f),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = formatted.technicalDetail,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f),
                                    modifier = Modifier.padding(10.dp),
                                )
                            }
                        }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        FilledTonalButton(
                            onClick = { startFetch(queryText, categoryHint, variantHintText) },
                            modifier = Modifier.testTag("compare_add_ai_retry"),
                        ) {
                            Icon(
                                imageVector = AppIcons.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("再試行")
                        }
                        if (formatted.suggestOpenAiSettings) {
                            OutlinedButton(
                                onClick = {
                                    onCancelAiFetch()
                                    onOpenSettings()
                                },
                                modifier = Modifier.testTag("compare_add_ai_error_settings"),
                            ) {
                                Icon(
                                    imageVector = AppIcons.Settings,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("AI設定を開く")
                            }
                        }
                    }
                }
            }
        }

        // PC Candidate Disambiguation Picker
        val currentDraft = draft
        AnimatedVisibility(
            visible = !isFetching && currentDraft != null &&
                currentDraft.needsDisambiguation && currentDraft.candidates.isNotEmpty(),
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            if (currentDraft != null) {
                ComparePcCandidateCard(
                    candidates = currentDraft.candidates,
                    onSelectCandidate = { candidate ->
                        queryText = candidate.label
                        variantHintText = candidate.skuHint.ifBlank {
                            listOf(candidate.cpu, candidate.ramStorage, candidate.year)
                                .filter { it.isNotBlank() }
                                .joinToString(" / ")
                        }
                        categoryHint = DeviceCategory.PC
                        startFetch(queryText, DeviceCategory.PC, variantHintText)
                    },
                )
            }
        }

        // Pre-add Preview Card
        AnimatedVisibility(
            visible = !isFetching && currentDraft != null,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            if (currentDraft != null) {
                val previewPreset = remember(currentDraft, selectedCategory) {
                    currentDraft.inferIllustrationPreset(selectedCategory)
                }
                val highlightPairs = remember(currentDraft, selectedCategory) {
                    buildComparePreviewHighlights(currentDraft, selectedCategory)
                }

                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("compare_add_ai_preview_card"),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                modifier = Modifier.size(width = 74.dp, height = 84.dp),
                            ) {
                                DeviceIllustrationCanvas(
                                    preset = previewPreset,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(6.dp),
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            imageVector = deviceCategoryIcon(selectedCategory),
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(13.dp),
                                        )
                                        Text(
                                            text = selectedCategory.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        )
                                    }
                                }
                                Text(
                                    text = currentDraft.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                val meta = listOfNotNull(
                                    currentDraft.manufacturer.takeIf { it.isNotBlank() },
                                    currentDraft.referencePrice.takeIf { it.isNotBlank() },
                                ).joinToString(" · ")
                                if (meta.isNotBlank()) {
                                    Text(
                                        text = meta,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }

                        if (currentDraft.didFallbackToFlashLite || !currentDraft.fallbackNotice.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.72f),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = AppIcons.SwapHoriz,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.size(15.dp),
                                    )
                                    Text(
                                        text = currentDraft.fallbackNotice
                                            ?: "${currentDraft.resolvedModelId.ifBlank { "3.5 Flash-Lite" }} に自動切替して取得しました",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    )
                                }
                            }
                        }

                        if (highlightPairs.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                highlightPairs.chunked(2).forEach { rowItems ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        rowItems.forEach { (label, value) ->
                                            Surface(
                                                shape = RoundedCornerShape(14.dp),
                                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                                modifier = Modifier.weight(1f),
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                                ) {
                                                    Text(
                                                        text = label,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    )
                                                    Text(
                                                        text = value,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                            }
                                        }
                                        if (rowItems.size == 1) {
                                            Spacer(Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }

                        // Confirm Add to Compare CTA
                        Button(
                            onClick = {
                                haptics.confirm()
                                onAddDraftToCompare(currentDraft.copy(category = selectedCategory))
                            },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("compare_add_ai_confirm_button"),
                        ) {
                            Icon(
                                imageVector = AppIcons.CompareArrows,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("この端末を比較に追加", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ComparePcCandidateCard(
    candidates: List<AiPcCandidate>,
    onSelectCandidate: (AiPcCandidate) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("compare_add_ai_pc_candidates"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "複数の構成候補があります（タップで再取得）",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
            candidates.take(4).forEachIndexed { idx, candidate ->
                Surface(
                    onClick = { onSelectCandidate(candidate) },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("compare_ai_pc_candidate_$idx"),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = candidate.label,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        val desc = listOf(candidate.cpu, candidate.ramStorage, candidate.gpuOrDisplay, candidate.year)
                            .filter { it.isNotBlank() }
                            .joinToString(" · ")
                        if (desc.isNotBlank()) {
                            Text(
                                text = desc,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun buildComparePreviewHighlights(
    draft: AiDeviceSpecDraft,
    category: DeviceCategory,
): List<Pair<String, String>> = when (category) {
    DeviceCategory.EARPHONES -> listOfNotNull(
        draft.audioSpecs?.driverConfig?.takeIf { it.isNotBlank() }?.let { "ドライバー" to it },
        draft.audioSpecs?.formatAncSummary()?.takeIf { it.isNotBlank() }?.let { "ANC" to it },
        draft.audioSpecs?.formatCodecsSummary(4)?.takeIf { it.isNotBlank() }?.let { "コーデック" to it },
        draft.audioSpecs?.formatUnitBatterySummary()?.takeIf { it.isNotBlank() }?.let { "再生時間" to it },
    ).take(4)

    DeviceCategory.SMARTWATCH -> listOfNotNull(
        draft.watchSpecs?.formatDisplaySummary(draft.displaySpec)?.takeIf { it.isNotBlank() }?.let { "画面" to it },
        draft.watchSpecs?.watchOsLabel?.takeIf { it.isNotBlank() }?.let { "OS" to it },
        draft.watchSpecs?.formatBatterySummary(draft.battery)?.takeIf { it.isNotBlank() }?.let { "バッテリー" to it },
        draft.watchSpecs?.nfcPaymentLabel?.takeIf { it.isNotBlank() }?.let { "決済" to it },
    ).take(4)

    DeviceCategory.PC -> listOfNotNull(
        draft.pcSpecs?.formatCpuSummary(draft.soc)?.takeIf { it.isNotBlank() }?.let { "CPU" to it },
        draft.pcSpecs?.formatMemorySummary(draft.memoryStorage)?.takeIf { it.isNotBlank() }?.let { "メモリ" to it },
        draft.pcSpecs?.storageSummary?.takeIf { it.isNotBlank() }?.let { "ストレージ" to it },
        draft.pcSpecs?.formatDisplaySummary(draft.displaySpec)?.takeIf { it.isNotBlank() }?.let { "画面" to it },
    ).take(4)

    else -> listOfNotNull(
        draft.soc.takeIf { it.isNotBlank() }?.let { "SoC" to it },
        draft.displaySpec.takeIf { it.isNotBlank() }?.let { "画面" to it },
        draft.memoryStorage.takeIf { it.isNotBlank() }?.let { "メモリ/容量" to it },
        draft.battery.takeIf { it.isNotBlank() }?.let { "バッテリー" to it },
    ).take(4)
}
