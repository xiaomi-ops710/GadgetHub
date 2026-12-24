package com.amiami.gadgethub.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.amiami.gadgethub.data.AiDeviceSpecDraft
import com.amiami.gadgethub.data.AiPcCandidate
import com.amiami.gadgethub.data.DeviceCategory
import com.amiami.gadgethub.data.DeviceEntity
import com.amiami.gadgethub.data.DeviceOwnershipStatus
import com.amiami.gadgethub.ui.components.DeviceIllustrationCanvas
import com.amiami.gadgethub.ui.components.ExpressiveConnectedButtonGroup
import com.amiami.gadgethub.ui.components.ExpressiveFilterChip
import com.amiami.gadgethub.ui.components.ExpressiveSplitActionButton
import com.amiami.gadgethub.ui.components.ExpressiveTopBarIconButton
import com.amiami.gadgethub.ui.components.SplitActionMenuItem
import com.amiami.gadgethub.ui.components.deviceCategoryIcon
import com.amiami.gadgethub.ui.haptics.rememberAppHaptics
import com.amiami.gadgethub.ui.icons.AppIcons
import com.amiami.gadgethub.ui.icons.AudioIcons
import com.amiami.gadgethub.ui.icons.PcIcons
import com.amiami.gadgethub.ui.icons.WatchIcons
import com.amiami.gadgethub.util.AiErrorFormatter
import com.amiami.gadgethub.util.ShareReceiveHelper
import com.amiami.gadgethub.util.SharedGadgetPayload
import com.amiami.gadgethub.util.SharedMetadataFetchOutcome
import com.amiami.gadgethub.util.SharedPageMetadata
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

enum class SharedImportPhase(val stepIndex: Int, val label: String) {
    RECEIVING(0, "共有内容を確認"),
    FETCHING_METADATA(1, "ページ情報取得"),
    ANALYZING_AI(2, "AIで機種解析"),
    READY_PREVIEW(3, "確認して追加"),
    AI_DISABLED_OR_NO_KEY(3, "手動またはAI設定"),
    ERROR(2, "解析エラー"),
}

private data class SharedPreviewSpecCell(
    val label: String,
    val value: String,
    val icon: ImageVector,
)

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
    ExperimentalLayoutApi::class,
)
@Composable
fun SharedGadgetImportSheet(
    payload: SharedGadgetPayload,
    aiEnabled: Boolean,
    hasGeminiApiKey: Boolean,
    geminiGroundingEnabled: Boolean,
    onFetchAiSpecDraft: (
        deviceName: String,
        targetCategory: DeviceCategory?,
        variantHint: String,
        pageContextText: String,
        overrideUseGrounding: Boolean?,
        onStage: (String) -> Unit,
        onComplete: (Result<AiDeviceSpecDraft>) -> Unit,
    ) -> Unit,
    onCancelAiFetch: () -> Unit,
    onSaveDirect: (DeviceEntity) -> Unit,
    onEditBeforeSave: (DeviceEntity) -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptics = rememberAppHaptics()
    val keyboardController = LocalSoftwareKeyboardController.current
    val coroutineScope = rememberCoroutineScope()

    val latestAiEnabled by rememberUpdatedState(aiEnabled)
    val latestHasApiKey by rememberUpdatedState(hasGeminiApiKey)
    val latestGroundingEnabled by rememberUpdatedState(geminiGroundingEnabled)
    val latestOnFetch by rememberUpdatedState(onFetchAiSpecDraft)

    var phase by remember(payload) { mutableStateOf(SharedImportPhase.RECEIVING) }
    var fetchedMeta by remember(payload) { mutableStateOf<SharedPageMetadata?>(null) }
    var metadataNote by remember(payload) { mutableStateOf<String?>(null) }
    var candidateQuery by remember(payload) { mutableStateOf(payload.suggestedQuery.trim()) }
    var variantHint by remember(payload) { mutableStateOf("") }
    var stageMessage by remember(payload) { mutableStateOf("共有内容を確認しています…") }
    var draft by remember(payload) { mutableStateOf<AiDeviceSpecDraft?>(null) }
    var selectedCategory by remember(payload) { mutableStateOf(DeviceCategory.SMARTPHONE) }
    var selectedStatus by remember(payload) { mutableStateOf(DeviceOwnershipStatus.OWNED) }
    var errorMessage by remember(payload) { mutableStateOf<String?>(null) }
    var lastRequestUsedGrounding by remember(payload) { mutableStateOf(geminiGroundingEnabled) }
    var showRawDetails by remember(payload) { mutableStateOf(false) }
    var showReSearchBox by remember(payload) { mutableStateOf(false) }
    var reSearchQuery by remember(payload) { mutableStateOf(payload.suggestedQuery.trim()) }
    var metadataJob by remember(payload) { mutableStateOf<Job?>(null) }

    val domainLabel = remember(payload.url) { ShareReceiveHelper.extractHostLabel(payload.url) }

    val startAiAnalysis: (String, DeviceCategory?, String, Boolean?) -> Unit =
        remember(payload) {
            { rawQuery, hintCat, rawHint, overrideGrounding ->
                val cleanQuery = rawQuery.trim()
                val cleanHint = rawHint.trim()
                if (!latestAiEnabled || !latestHasApiKey) {
                    phase = SharedImportPhase.AI_DISABLED_OR_NO_KEY
                } else if (cleanQuery.isBlank()) {
                    phase = SharedImportPhase.ERROR
                    errorMessage = "共有された内容から機種名を抽出できませんでした。機種名を入力して再検索するか、手動で追加してください。"
                } else {
                    keyboardController?.hide()
                    phase = SharedImportPhase.ANALYZING_AI
                    errorMessage = null
                    showReSearchBox = false
                    val effectiveGrounding = overrideGrounding ?: latestGroundingEnabled
                    lastRequestUsedGrounding = effectiveGrounding
                    stageMessage = if (effectiveGrounding) {
                        "AIがWeb検索とスペック情報を解析しています…"
                    } else {
                        "AIが検索なしでスペック情報を解析しています…"
                    }
                    latestOnFetch(
                        cleanQuery,
                        hintCat,
                        cleanHint,
                        fetchedMeta?.extractedSpecsText.orEmpty(),
                        overrideGrounding,
                        { stage -> stageMessage = stage },
                        { result ->
                            result.onSuccess { fetched ->
                                draft = fetched
                                selectedCategory = fetched.category
                                candidateQuery = fetched.name.ifBlank { cleanQuery }
                                reSearchQuery = candidateQuery
                                errorMessage = null
                                phase = SharedImportPhase.READY_PREVIEW
                                haptics.confirm()
                            }.onFailure { err ->
                                errorMessage = err.message ?: "AIスペック解析に失敗しました"
                                phase = SharedImportPhase.ERROR
                                haptics.reject()
                            }
                        },
                    )
                }
            }
        }

    // Lifecycle-safe metadata + AI bootstrap: keyed ONLY on payload so cold-start API key/settings updates
    // never cancel the coroutine mid-flight or strand the UI on a loading indicator.
    LaunchedEffect(payload) {
        val url = payload.url?.trim().orEmpty()
        var resolvedMeta: SharedPageMetadata? = null
        var resolvedQuery = payload.suggestedQuery.trim()
        var resolvedHint = ShareReceiveHelper.buildAiHintFromSharedPayload(payload, null)

        if (url.isNotBlank() && ShareReceiveHelper.isSafePublicHttpUrl(url)) {
            phase = SharedImportPhase.FETCHING_METADATA
            stageMessage = "共有ページのタイトルと製品名を取得しています（最大6秒）…"
            val job = coroutineScope.launch {
                val metaResult = try {
                    ShareReceiveHelper.fetchPageMetadataWithTimeout(url)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Throwable) {
                    null
                }
                if (metaResult != null) {
                    resolvedMeta = metaResult.metadata
                    fetchedMeta = metaResult.metadata
                    metadataNote = when (metaResult.outcome) {
                        SharedMetadataFetchOutcome.SUCCESS -> null
                        SharedMetadataFetchOutcome.TIMED_OUT ->
                            "ページ取得がタイムアウトしたため、共有テキスト・URLから解析します"
                        SharedMetadataFetchOutcome.FAILED ->
                            "ページ情報を取得できなかったため、共有テキスト・URLから解析します"
                        SharedMetadataFetchOutcome.BLOCKED,
                        SharedMetadataFetchOutcome.SKIPPED,
                        -> null
                    }
                }
            }
            metadataJob = job
            try {
                job.join()
            } finally {
                if (metadataJob === job) {
                    metadataJob = null
                }
            }
            resolvedQuery = ShareReceiveHelper.refineQueryWithMetadata(payload, resolvedMeta)
            resolvedHint = ShareReceiveHelper.buildAiHintFromSharedPayload(payload, resolvedMeta)
        }

        candidateQuery = resolvedQuery
        reSearchQuery = resolvedQuery
        variantHint = resolvedHint

        // Only advance if user didn't already skip straight into AI analysis
        if (phase == SharedImportPhase.RECEIVING || phase == SharedImportPhase.FETCHING_METADATA) {
            if (latestAiEnabled && latestHasApiKey) {
                startAiAnalysis(resolvedQuery, null, resolvedHint, null)
            } else {
                phase = SharedImportPhase.AI_DISABLED_OR_NO_KEY
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            metadataJob?.cancel()
            onCancelAiFetch()
        }
    }

    val handleClose: () -> Unit = {
        metadataJob?.cancel()
        onCancelAiFetch()
        onDismiss()
    }

    BackHandler(onBack = handleClose)

    fun buildDeviceDraft(status: DeviceOwnershipStatus = selectedStatus): DeviceEntity {
        val currentDraft = draft
        return if (currentDraft != null) {
            val base = currentDraft.toNewDeviceEntity(
                overrideCategory = selectedCategory,
                ownershipStatus = status,
            )
            val sharedMemo = payload.combinedMemo
            val mergedMemo = when {
                base.freeMemo.isBlank() -> sharedMemo
                sharedMemo.isBlank() -> base.freeMemo
                base.freeMemo.contains(sharedMemo) -> base.freeMemo
                else -> "${base.freeMemo}\n\n$sharedMemo"
            }
            base.copy(freeMemo = mergedMemo)
        } else {
            ShareReceiveHelper.buildManualDraftDevice(
                payload = payload,
                metadata = fetchedMeta,
                ownershipStatus = status,
            ).copy(
                name = candidateQuery.ifBlank { payload.suggestedQuery.ifBlank { "共有ガジェット" } },
            )
        }
    }

    ModalBottomSheet(
        onDismissRequest = handleClose,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        modifier = Modifier.testTag("shared_gadget_import_sheet"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Header (strictly 1 AI icon max in the entire sheet)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (aiEnabled && hasGeminiApiKey) {
                            AppIcons.GeminiSparkle
                        } else {
                            AppIcons.Share
                        },
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "共有からガジェット追加",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = if (domainLabel.isNotBlank()) {
                            "$domainLabel から受け取った内容を取り込みます"
                        } else {
                            "他アプリから共有された内容を取り込みます"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                ExpressiveTopBarIconButton(
                    icon = AppIcons.Close,
                    contentDescription = "閉じる",
                    onClick = handleClose,
                    modifier = Modifier.testTag("shared_import_close_button"),
                )
            }

            // 4-Step Compact Progress Strip
            SharedImportStepStrip(currentPhase = phase)

            // Receive Card (Source Domain, Title, Candidate Name, Expandable Raw URL/Text)
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("shared_import_receive_card"),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.secondaryContainer,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(
                                    imageVector = AppIcons.OpenInNew,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = domainLabel.ifBlank { "共有テキスト" },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        Spacer(Modifier.weight(1f))
                        TextButton(
                            onClick = { showRawDetails = !showRawDetails },
                            modifier = Modifier.testTag("shared_import_toggle_raw"),
                        ) {
                            Text(
                                text = if (showRawDetails) "詳細を閉じる" else "URL・原文を見る",
                                style = MaterialTheme.typography.labelSmall,
                            )
                        }
                    }

                    val pageTitle = fetchedMeta?.title?.takeIf { it.isNotBlank() }
                        ?: payload.subject?.takeIf { it.isNotBlank() }
                    if (!pageTitle.isNullOrBlank()) {
                        Text(
                            text = pageTitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "抽出候補:",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = candidateQuery.ifBlank { "（未抽出・手動入力できます）" },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    if (!metadataNote.isNullOrBlank()) {
                        Text(
                            text = metadataNote!!,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    AnimatedVisibility(
                        visible = showRawDetails,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically(),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                if (!payload.url.isNullOrBlank()) {
                                    Text(
                                        text = payload.url,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                if (payload.rawText.isNotBlank() && payload.rawText != payload.url) {
                                    Text(
                                        text = payload.rawText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 6,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Phase: Fetching Metadata or Analyzing AI
            AnimatedVisibility(
                visible = phase == SharedImportPhase.RECEIVING ||
                    phase == SharedImportPhase.FETCHING_METADATA ||
                    phase == SharedImportPhase.ANALYZING_AI,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("shared_import_loading_card"),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = stageMessage,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        LinearWavyProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("shared_import_wavy_progress"),
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            if (phase == SharedImportPhase.FETCHING_METADATA) {
                                FilledTonalButton(
                                    onClick = {
                                        haptics.selectionTick()
                                        metadataJob?.cancel()
                                        metadataJob = null
                                        metadataNote = "ページ情報取得をスキップして解析を進めました"
                                        val fallbackQuery = payload.suggestedQuery.trim()
                                        val fallbackHint = ShareReceiveHelper.buildAiHintFromSharedPayload(payload, null)
                                        candidateQuery = fallbackQuery
                                        reSearchQuery = fallbackQuery
                                        variantHint = fallbackHint
                                        if (latestAiEnabled && latestHasApiKey) {
                                            startAiAnalysis(fallbackQuery, null, fallbackHint, null)
                                        } else {
                                            phase = SharedImportPhase.AI_DISABLED_OR_NO_KEY
                                        }
                                    },
                                    modifier = Modifier.testTag("shared_import_skip_metadata_button"),
                                ) {
                                    Text("スキップしてこのままAI解析へ進む")
                                }
                            }
                            OutlinedButton(
                                onClick = handleClose,
                                modifier = Modifier.testTag("shared_import_cancel_button"),
                            ) {
                                Text("キャンセル")
                            }
                        }
                    }
                }
            }

            // Phase: AI Disabled or Missing API Key (Dedicated State Inside the Same Sheet)
            AnimatedVisibility(
                visible = phase == SharedImportPhase.AI_DISABLED_OR_NO_KEY,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("shared_import_ai_disabled_card"),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = AppIcons.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = if (!aiEnabled) {
                                    "AI機能がOFFになっています"
                                } else {
                                    "Gemini APIキーが未設定です"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Text(
                            text = if (!aiEnabled) {
                                "AI機能を有効にすると共有ページからスペックを自動解析できます。このまま機種名とURLを下書き入力して手動追加することもできます。"
                            } else {
                                "設定画面でGemini APIキーを登録すると自動スペック解析が使えます。今は下書きを引き継いで手動追加できます。"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        ExpressiveConnectedButtonGroup(
                            options = DeviceOwnershipStatus.entries,
                            selectedOption = selectedStatus,
                            labelProvider = { it.label },
                            onSelect = { selectedStatus = it },
                            optionTestTag = { "shared_import_manual_status_${it.name.lowercase()}" },
                        )
                        Button(
                            onClick = {
                                haptics.confirm()
                                onEditBeforeSave(buildDeviceDraft(selectedStatus))
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("shared_import_manual_draft_button"),
                        ) {
                            Icon(
                                imageVector = AppIcons.Edit,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("手動で追加（下書き入力）")
                        }
                        FilledTonalButton(
                            onClick = {
                                haptics.selectionTick()
                                onOpenSettings()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("shared_import_open_settings_button"),
                        ) {
                            Icon(
                                imageVector = AppIcons.Settings,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("AI設定を開く")
                        }
                    }
                }
            }

            // Phase: Error State with AiErrorFormatter + Retry Without Grounding
            AnimatedVisibility(
                visible = phase == SharedImportPhase.ERROR && errorMessage != null,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                val rawError = errorMessage.orEmpty()
                val formatted = remember(rawError, lastRequestUsedGrounding) {
                    AiErrorFormatter.format(rawError, usedGrounding = lastRequestUsedGrounding)
                }
                var showTechnical by remember(rawError) { mutableStateOf(false) }

                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("shared_import_error_card"),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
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
                                onClick = { showTechnical = !showTechnical },
                                modifier = Modifier.testTag("shared_import_error_tech_toggle"),
                            ) {
                                Text(
                                    text = if (showTechnical) "技術詳細を隠す" else "技術詳細を表示",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                )
                            }
                            AnimatedVisibility(visible = showTechnical) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.35f),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = formatted.technicalDetail,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.88f),
                                        modifier = Modifier.padding(10.dp),
                                    )
                                }
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (formatted.suggestRetryWithoutGrounding) {
                                Button(
                                    onClick = {
                                        startAiAnalysis(candidateQuery, null, variantHint, false)
                                    },
                                    modifier = Modifier.testTag("shared_import_retry_no_grounding"),
                                ) {
                                    Icon(
                                        imageVector = AppIcons.Refresh,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("検索なしで再試行")
                                }
                            }
                            FilledTonalButton(
                                onClick = {
                                    startAiAnalysis(candidateQuery, null, variantHint, null)
                                },
                                modifier = Modifier.testTag("shared_import_retry_button"),
                            ) {
                                Text("再試行")
                            }
                            OutlinedButton(
                                onClick = { showReSearchBox = true },
                                modifier = Modifier.testTag("shared_import_error_edit_query"),
                            ) {
                                Text("機種名を変えて再検索")
                            }
                            OutlinedButton(
                                onClick = { onEditBeforeSave(buildDeviceDraft(selectedStatus)) },
                                modifier = Modifier.testTag("shared_import_error_manual_add"),
                            ) {
                                Text("手動で追加")
                            }
                            if (formatted.suggestOpenAiSettings) {
                                OutlinedButton(
                                    onClick = onOpenSettings,
                                    modifier = Modifier.testTag("shared_import_error_open_settings"),
                                ) {
                                    Text("AI設定を開く")
                                }
                            }
                        }
                    }
                }
            }

            // Phase: Ready Preview Card
            val currentDraft = draft
            AnimatedVisibility(
                visible = phase == SharedImportPhase.READY_PREVIEW && currentDraft != null,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                if (currentDraft != null) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        // PC Disambiguation Candidates
                        if (currentDraft.needsDisambiguation && currentDraft.candidates.isNotEmpty()) {
                            SharedPcCandidateChipsCard(
                                candidates = currentDraft.candidates,
                                onSelectCandidate = { candidate ->
                                    val refinedHint = candidate.skuHint.ifBlank {
                                        listOf(candidate.cpu, candidate.ramStorage, candidate.year)
                                            .filter { it.isNotBlank() }
                                            .joinToString(" / ")
                                    }
                                    candidateQuery = candidate.label
                                    reSearchQuery = candidate.label
                                    variantHint = refinedHint
                                    startAiAnalysis(candidate.label, DeviceCategory.PC, refinedHint, null)
                                },
                            )
                        }

                        val previewPreset = remember(currentDraft, selectedCategory) {
                            currentDraft.inferIllustrationPreset(selectedCategory)
                        }
                        val specCells = remember(currentDraft, selectedCategory) {
                            buildSharedPreviewSpecCells(currentDraft, selectedCategory)
                        }

                        Surface(
                            shape = RoundedCornerShape(26.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("shared_import_preview_card"),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                // Hero Summary with Auto Illustration
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(18.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                        modifier = Modifier.size(width = 84.dp, height = 96.dp),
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
                                        val filledSpecCount = remember(currentDraft, selectedCategory) {
                                            currentDraft.countFilledSpecFields(selectedCategory)
                                        }
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Surface(
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.primaryContainer,
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                ) {
                                                    Icon(
                                                        imageVector = deviceCategoryIcon(selectedCategory),
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                        modifier = Modifier.size(14.dp),
                                                    )
                                                    Text(
                                                        text = selectedCategory.label,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    )
                                                }
                                            }
                                            if (filledSpecCount > 0) {
                                                Surface(
                                                    shape = CircleShape,
                                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                                    modifier = Modifier.testTag("shared_import_spec_count_badge"),
                                                ) {
                                                    Text(
                                                        text = "取得スペック：${filledSpecCount}項目",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = currentDraft.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        val metaLine = listOfNotNull(
                                            currentDraft.manufacturer.takeIf { it.isNotBlank() },
                                            currentDraft.referencePrice.takeIf { it.isNotBlank() },
                                        ).joinToString(" · ")
                                        if (metaLine.isNotBlank()) {
                                            Text(
                                                text = metaLine,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        if (currentDraft.colorName.isNotBlank()) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(10.dp)
                                                        .clip(CircleShape)
                                                        .background(Color(currentDraft.colorHex)),
                                                )
                                                Text(
                                                    text = currentDraft.colorName,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                    }
                                }

                                // Grounding / Fallback Notice Banner
                                if (currentDraft.didFallbackToFlashLite || !currentDraft.fallbackNotice.isNullOrBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.78f),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("shared_import_fallback_notice"),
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
                                                text = currentDraft.fallbackNotice
                                                    ?: "混雑または上限のため ${currentDraft.resolvedModelId.ifBlank { "3.5 Flash-Lite" }} に切り替えて取得しました",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                            )
                                        }
                                    }
                                }

                                // Category quick switch (M3 1.5.0 ChipShapes via ExpressiveFilterChip)
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = "カテゴリ（タップで変更）",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        listOf(
                                            DeviceCategory.SMARTPHONE,
                                            DeviceCategory.TABLET,
                                            DeviceCategory.EARPHONES,
                                            DeviceCategory.SMARTWATCH,
                                            DeviceCategory.PC,
                                        ).forEach { cat ->
                                            ExpressiveFilterChip(
                                                selected = selectedCategory == cat,
                                                onClick = { selectedCategory = cat },
                                                label = cat.label,
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = deviceCategoryIcon(cat),
                                                        contentDescription = null,
                                                        modifier = Modifier.size(15.dp),
                                                    )
                                                },
                                                modifier = Modifier.testTag("shared_import_cat_${cat.name.lowercase()}"),
                                            )
                                        }
                                    }
                                }

                                // Status Connected ButtonGroup (M3 1.5.0 ButtonGroup)
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = "登録ステータス",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    ExpressiveConnectedButtonGroup(
                                        options = DeviceOwnershipStatus.entries,
                                        selectedOption = selectedStatus,
                                        labelProvider = { it.label },
                                        onSelect = { selectedStatus = it },
                                        optionTestTag = { "shared_import_status_${it.name.lowercase()}" },
                                    )
                                }

                                // Key Specs Summary
                                if (specCells.isNotEmpty()) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        specCells.chunked(2).forEach { pair ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                pair.forEach { cell ->
                                                    Surface(
                                                        shape = RoundedCornerShape(14.dp),
                                                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                                        modifier = Modifier.weight(1f),
                                                    ) {
                                                        Column(
                                                            modifier = Modifier.padding(10.dp),
                                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                                        ) {
                                                            Row(
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                            ) {
                                                                Icon(
                                                                    imageVector = cell.icon,
                                                                    contentDescription = null,
                                                                    tint = MaterialTheme.colorScheme.primary,
                                                                    modifier = Modifier.size(14.dp),
                                                                )
                                                                Text(
                                                                    text = cell.label,
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                    maxLines = 1,
                                                                )
                                                            }
                                                            Text(
                                                                text = cell.value,
                                                                style = MaterialTheme.typography.bodySmall,
                                                                fontWeight = FontWeight.SemiBold,
                                                                maxLines = 2,
                                                                overflow = TextOverflow.Ellipsis,
                                                            )
                                                        }
                                                    }
                                                }
                                                if (pair.size == 1) {
                                                    Spacer(Modifier.weight(1f))
                                                }
                                            }
                                        }
                                    }
                                }

                                // Primary M3 1.5.0 SplitButtonLayout + Secondary Edit & Re-search Actions
                                ExpressiveSplitActionButton(
                                    primaryLabel = "この内容で追加",
                                    primaryIcon = AppIcons.Check,
                                    onPrimaryClick = { onSaveDirect(buildDeviceDraft(selectedStatus)) },
                                    primaryTestTag = "shared_import_save_direct_button",
                                    trailingTestTag = "shared_import_save_split_menu_button",
                                    menuItems = listOf(
                                        SplitActionMenuItem(
                                            label = "「ほしい」として追加",
                                            icon = AppIcons.Bookmark,
                                            testTag = "shared_import_save_wishlist_menu",
                                            onClick = { onSaveDirect(buildDeviceDraft(DeviceOwnershipStatus.WISHLIST)) },
                                        ),
                                        SplitActionMenuItem(
                                            label = "編集画面で確認・調整して保存",
                                            icon = AppIcons.Edit,
                                            testTag = "shared_import_edit_before_save_menu",
                                            onClick = { onEditBeforeSave(buildDeviceDraft(selectedStatus)) },
                                        ),
                                    ),
                                    modifier = Modifier.fillMaxWidth(),
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    FilledTonalButton(
                                        onClick = {
                                            haptics.selectionTick()
                                            onEditBeforeSave(buildDeviceDraft(selectedStatus))
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("shared_import_edit_before_save_button"),
                                    ) {
                                        Icon(
                                            imageVector = AppIcons.Edit,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = "編集画面で確認・調整",
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }

                                TextButton(
                                    onClick = { showReSearchBox = !showReSearchBox },
                                    modifier = Modifier
                                        .align(Alignment.CenterHorizontally)
                                        .testTag("shared_import_toggle_research"),
                                ) {
                                    Icon(
                                        imageVector = AppIcons.Search,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("機種名を変えて再検索")
                                }
                            }
                        }
                    }
                }
            }

            // Inline Re-Search Box
            AnimatedVisibility(
                visible = showReSearchBox,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedTextField(
                            value = reSearchQuery,
                            onValueChange = { reSearchQuery = it },
                            label = { Text("検索する機種名") },
                            placeholder = { Text("例: Xiaomi 15 / AirPods Pro 2 / MacBook Air M4") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(
                                onSearch = {
                                    candidateQuery = reSearchQuery.trim()
                                    startAiAnalysis(candidateQuery, null, variantHint, null)
                                },
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("shared_import_research_input"),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Button(
                                onClick = {
                                    candidateQuery = reSearchQuery.trim()
                                    startAiAnalysis(candidateQuery, null, variantHint, null)
                                },
                                enabled = reSearchQuery.trim().isNotEmpty(),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("shared_import_research_submit"),
                            ) {
                                Text("この機種名で再解析")
                            }
                            if (geminiGroundingEnabled) {
                                OutlinedButton(
                                    onClick = {
                                        candidateQuery = reSearchQuery.trim()
                                        startAiAnalysis(candidateQuery, null, variantHint, false)
                                    },
                                    enabled = reSearchQuery.trim().isNotEmpty(),
                                    modifier = Modifier.testTag("shared_import_research_no_grounding"),
                                ) {
                                    Text("検索なし")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SharedImportStepStrip(currentPhase: SharedImportPhase) {
    val steps = listOf(
        "1. 受信",
        "2. ページ確認",
        "3. AI解析",
        "4. 追加",
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        steps.forEachIndexed { idx, label ->
            val isActive = idx == currentPhase.stepIndex
            val isCompleted = idx < currentPhase.stepIndex
            val bgColor = when {
                isActive && currentPhase == SharedImportPhase.ERROR -> MaterialTheme.colorScheme.errorContainer
                isActive -> MaterialTheme.colorScheme.primaryContainer
                isCompleted -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                else -> MaterialTheme.colorScheme.surfaceContainerHigh
            }
            val fgColor = when {
                isActive && currentPhase == SharedImportPhase.ERROR -> MaterialTheme.colorScheme.onErrorContainer
                isActive -> MaterialTheme.colorScheme.onPrimaryContainer
                isCompleted -> MaterialTheme.colorScheme.onSecondaryContainer
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            }
            Surface(
                shape = CircleShape,
                color = bgColor,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                    color = fgColor,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SharedPcCandidateChipsCard(
    candidates: List<AiPcCandidate>,
    onSelectCandidate: (AiPcCandidate) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("shared_import_pc_candidates_card"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "複数構成が見つかりました（タップで絞り込み）",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                candidates.take(4).forEachIndexed { index, candidate ->
                    val detail = listOf(candidate.cpu, candidate.ramStorage, candidate.year)
                        .filter { it.isNotBlank() }
                        .joinToString(" / ")
                    ExpressiveFilterChip(
                        selected = false,
                        onClick = { onSelectCandidate(candidate) },
                        label = if (detail.isNotBlank()) "${candidate.label} ($detail)" else candidate.label,
                        modifier = Modifier.testTag("shared_import_pc_candidate_$index"),
                    )
                }
            }
        }
    }
}

private fun buildSharedPreviewSpecCells(
    draft: AiDeviceSpecDraft,
    category: DeviceCategory,
): List<SharedPreviewSpecCell> = when (category) {
    DeviceCategory.EARPHONES -> {
        val audio = draft.audioSpecs
        listOfNotNull(
            audio?.subtypeLabel?.takeIf { it.isNotBlank() }?.let {
                SharedPreviewSpecCell("タイプ", it, AppIcons.Headphones)
            },
            audio?.driverConfig?.takeIf { it.isNotBlank() }?.let {
                SharedPreviewSpecCell("ドライバー", it, AudioIcons.GraphicEq)
            },
            audio?.formatAncSummary()?.takeIf { it.isNotBlank() && it != "未設定" }?.let {
                SharedPreviewSpecCell("ANC・外音", it, AudioIcons.NoiseControlOff)
            },
            audio?.formatCodecsSummary()?.takeIf { it.isNotBlank() && it != "未設定" }?.let {
                SharedPreviewSpecCell("コーデック", it, AudioIcons.GraphicEq)
            },
            audio?.formatCompactBatterySummary()?.ifBlank { draft.battery }
                ?.takeIf { it.isNotBlank() && it != "未設定" }?.let {
                    SharedPreviewSpecCell("バッテリー", it, AppIcons.BatteryFull)
                },
            audio?.bluetoothVersion?.takeIf { it.isNotBlank() }?.let {
                SharedPreviewSpecCell("Bluetooth", "BT $it", AppIcons.Bluetooth)
            },
            audio?.waterResistance?.ifBlank { draft.waterResistance }?.takeIf { it.isNotBlank() }?.let {
                SharedPreviewSpecCell("防水防塵", it, AppIcons.WaterDrop)
            },
            audio?.formatCompactWeightLabel()?.ifBlank { draft.weight }?.takeIf { it.isNotBlank() }?.let {
                SharedPreviewSpecCell("重さ", it, AppIcons.Scale)
            },
        ).take(8)
    }

    DeviceCategory.SMARTWATCH -> {
        val watch = draft.watchSpecs
        listOfNotNull(
            watch?.watchOsLabel?.ifBlank { draft.osRom }?.takeIf { it.isNotBlank() }?.let {
                SharedPreviewSpecCell("OS", it, AppIcons.Watch)
            },
            watch?.formatCaseSummary()?.takeIf { it.isNotBlank() && it != "未設定" }?.let {
                SharedPreviewSpecCell("ケース", it, WatchIcons.Watch)
            },
            watch?.formatDisplaySummary()?.ifBlank { draft.displaySpec }?.takeIf { it.isNotBlank() }?.let {
                SharedPreviewSpecCell("ディスプレイ", it, AppIcons.Display)
            },
            watch?.formatBatterySummary()?.ifBlank { draft.battery }
                ?.takeIf { it.isNotBlank() && it != "未設定" }?.let {
                    SharedPreviewSpecCell("バッテリー", it, AppIcons.BatteryFull)
                },
            watch?.nfcPaymentLabel?.ifBlank { draft.felicaSupport }?.takeIf { it.isNotBlank() }?.let {
                SharedPreviewSpecCell("NFC決済", it, AppIcons.Contactless)
            },
            watch?.gpsTypeLabel?.takeIf { it.isNotBlank() }?.let {
                SharedPreviewSpecCell("GPS", it, AppIcons.Public)
            },
            watch?.waterDurability?.ifBlank { draft.waterResistance }?.takeIf { it.isNotBlank() }?.let {
                SharedPreviewSpecCell("防水・耐久", it, AppIcons.WaterDrop)
            },
            watch?.formatCompactWeightLabel()?.ifBlank { draft.weight }?.takeIf { it.isNotBlank() }?.let {
                SharedPreviewSpecCell("重さ", it, AppIcons.Scale)
            },
        ).take(8)
    }

    DeviceCategory.PC -> {
        val pc = draft.pcSpecs
        listOfNotNull(
            pc?.cpuModel?.ifBlank { draft.soc }?.takeIf { it.isNotBlank() }?.let {
                SharedPreviewSpecCell("CPU", it, AppIcons.Memory)
            },
            pc?.formatMemorySummary()?.ifBlank { draft.memoryStorage }
                ?.takeIf { it.isNotBlank() && it != "未設定" }?.let {
                    SharedPreviewSpecCell("メモリ", it, AppIcons.Memory)
                },
            pc?.storageSummary?.takeIf { it.isNotBlank() }?.let {
                SharedPreviewSpecCell("ストレージ", it, AppIcons.Storage)
            },
            pc?.gpuModel?.takeIf { it.isNotBlank() }?.let {
                SharedPreviewSpecCell("GPU", it, PcIcons.Monitor)
            },
            pc?.formatDisplaySummary()?.ifBlank { draft.displaySpec }?.takeIf { it.isNotBlank() }?.let {
                SharedPreviewSpecCell("ディスプレイ", it, AppIcons.Display)
            },
            pc?.osLabel?.ifBlank { draft.osRom }?.takeIf { it.isNotBlank() }?.let {
                SharedPreviewSpecCell("OS", it, AppIcons.Devices)
            },
            pc?.formatPowerOrBatterySummary()?.ifBlank { draft.battery }?.takeIf { it.isNotBlank() }?.let {
                SharedPreviewSpecCell("バッテリー・電源", it, AppIcons.BatteryFull)
            },
            pc?.weightLabel?.ifBlank { draft.weight }?.takeIf { it.isNotBlank() }?.let {
                SharedPreviewSpecCell("重さ", it, AppIcons.Scale)
            },
        ).take(8)
    }

    else -> listOfNotNull(
        draft.soc.takeIf { it.isNotBlank() }?.let {
            SharedPreviewSpecCell("SoC", it, AppIcons.Memory)
        },
        draft.memoryStorage.takeIf { it.isNotBlank() }?.let {
            SharedPreviewSpecCell("RAM / ストレージ", it, AppIcons.Storage)
        },
        draft.displaySpec.takeIf { it.isNotBlank() }?.let {
            SharedPreviewSpecCell("ディスプレイ", it, AppIcons.Display)
        },
        draft.battery.takeIf { it.isNotBlank() }?.let {
            SharedPreviewSpecCell("バッテリー", it, AppIcons.BatteryFull)
        },
        draft.cameraRear.takeIf { it.isNotBlank() }?.let {
            SharedPreviewSpecCell("背面カメラ", it, AppIcons.PhotoCamera)
        },
        draft.weight.takeIf { it.isNotBlank() }?.let {
            SharedPreviewSpecCell("重さ", it, AppIcons.Scale)
        },
        draft.felicaSupport.takeIf { it.isNotBlank() }?.let {
            SharedPreviewSpecCell("FeliCa", it, AppIcons.Contactless)
        },
        draft.waterResistance.takeIf { it.isNotBlank() }?.let {
            SharedPreviewSpecCell("防水防塵", it, AppIcons.WaterDrop)
        },
    ).take(8)
}
