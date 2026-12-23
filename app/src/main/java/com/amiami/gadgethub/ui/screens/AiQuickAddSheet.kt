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
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalUriHandler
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
import com.amiami.gadgethub.ui.components.ExpressiveTopBarIconButton
import com.amiami.gadgethub.ui.components.deviceCategoryIcon
import com.amiami.gadgethub.ui.haptics.rememberAppHaptics
import com.amiami.gadgethub.ui.icons.AppIcons
import com.amiami.gadgethub.ui.icons.AudioIcons
import com.amiami.gadgethub.ui.icons.PcIcons
import com.amiami.gadgethub.ui.icons.WatchIcons
import com.amiami.gadgethub.util.AiErrorFormatter
import com.amiami.gadgethub.util.ShareReceiveHelper
import com.amiami.gadgethub.util.SharedGadgetPayload

private data class AiQuickExample(
    val label: String,
    val query: String = label,
    val variantHint: String = "",
    val hintCategory: DeviceCategory?,
)

private val AiQuickExamples = listOf(
    AiQuickExample("Xiaomi 15", hintCategory = DeviceCategory.SMARTPHONE),
    AiQuickExample("AirPods Pro 2", hintCategory = DeviceCategory.EARPHONES),
    AiQuickExample("Apple Watch Series 10", hintCategory = DeviceCategory.SMARTWATCH),
    AiQuickExample("MacBook Air 13 M4", query = "MacBook Air 13 M4", variantHint = "16GB / 512GB", hintCategory = DeviceCategory.PC),
)

private val AiPcQuickExamples = listOf(
    AiQuickExample(
        label = "ThinkPad X1 Carbon Gen 12",
        query = "ThinkPad X1 Carbon Gen 12",
        variantHint = "Core Ultra 7 / 32GB / 1TB",
        hintCategory = DeviceCategory.PC,
    ),
    AiQuickExample(
        label = "MacBook Air 13 M4",
        query = "MacBook Air 13 M4",
        variantHint = "16GB / 512GB",
        hintCategory = DeviceCategory.PC,
    ),
    AiQuickExample(
        label = "GMKtec NucBox K8 Plus",
        query = "GMKtec NucBox K8 Plus",
        variantHint = "Ryzen 7 8845HS / 32GB / 1TB",
        hintCategory = DeviceCategory.PC,
    ),
)

private data class AiCategoryHintOption(
    val label: String,
    val category: DeviceCategory?,
    val icon: ImageVector,
    val testTag: String,
)

private data class AiPreviewSpecCell(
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
fun AiQuickAddSheet(
    hasGeminiApiKey: Boolean,
    geminiGroundingEnabled: Boolean = false,
    initialSharedPayload: SharedGadgetPayload? = null,
    onFetchAiSpecDraft: (
        deviceName: String,
        targetCategory: DeviceCategory?,
        variantHint: String,
        onStage: (String) -> Unit,
        onComplete: (Result<AiDeviceSpecDraft>) -> Unit,
    ) -> Unit,
    onFetchAiSpecDraftWithoutGrounding: ((
        deviceName: String,
        targetCategory: DeviceCategory?,
        variantHint: String,
        onStage: (String) -> Unit,
        onComplete: (Result<AiDeviceSpecDraft>) -> Unit,
    ) -> Unit)? = null,
    onCancelAiFetch: () -> Unit,
    onOpenSettings: () -> Unit,
    onSaveDirect: (DeviceEntity) -> Unit,
    onEditBeforeSave: (DeviceEntity) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptics = rememberAppHaptics()
    val clipboard = LocalClipboardManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val uriHandler = LocalUriHandler.current

    var queryText by remember(initialSharedPayload) {
        mutableStateOf(initialSharedPayload?.suggestedQuery.orEmpty())
    }
    var variantHintText by remember(initialSharedPayload) { mutableStateOf("") }
    var categoryHint by remember { mutableStateOf<DeviceCategory?>(null) }
    var isFetchingSharedMeta by remember(initialSharedPayload) { mutableStateOf(false) }
    var isFetching by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf("機種名から公開スペックを取得しています…") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var lastRequestUsedGrounding by remember { mutableStateOf(geminiGroundingEnabled) }
    var draft by remember { mutableStateOf<AiDeviceSpecDraft?>(null) }
    var selectedCategory by remember { mutableStateOf(DeviceCategory.SMARTPHONE) }
    var selectedStatus by remember { mutableStateOf(DeviceOwnershipStatus.OWNED) }
    var sharedAutoTriggered by remember(initialSharedPayload) { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose { onCancelAiFetch() }
    }

    fun startFetch(
        rawQuery: String,
        hint: DeviceCategory?,
        rawVariantHint: String,
        forceWithoutGrounding: Boolean = false,
    ) {
        val clean = rawQuery.trim()
        val cleanHint = rawVariantHint.trim()
        if (clean.isNotEmpty() && !isFetching) {
            keyboardController?.hide()
            haptics.selectionTick()
            isFetching = true
            errorMessage = null
            lastRequestUsedGrounding = if (forceWithoutGrounding) false else geminiGroundingEnabled
            statusText = when {
                forceWithoutGrounding -> "Web検索なしでスペックを取得しています…"
                hint == DeviceCategory.PC -> "PC構成の公式スペックを取得しています…"
                else -> "スペックを取得しています…"
            }
            val fetcher = if (forceWithoutGrounding && onFetchAiSpecDraftWithoutGrounding != null) {
                onFetchAiSpecDraftWithoutGrounding
            } else {
                onFetchAiSpecDraft
            }
            fetcher(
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

    LaunchedEffect(initialSharedPayload) {
        val payload = initialSharedPayload ?: return@LaunchedEffect
        if (sharedAutoTriggered) return@LaunchedEffect
        sharedAutoTriggered = true

        var resolvedQuery = payload.suggestedQuery.trim()
        var resolvedHint = ""
        val sharedUrl = payload.url
        if (!sharedUrl.isNullOrBlank() && ShareReceiveHelper.isSafePublicHttpUrl(sharedUrl)) {
            isFetchingSharedMeta = true
            try {
                val metaResult = ShareReceiveHelper.fetchPageMetadataWithTimeout(sharedUrl)
                resolvedQuery = ShareReceiveHelper.refineQueryWithMetadata(payload, metaResult.metadata)
                resolvedHint = ShareReceiveHelper.buildAiHintFromSharedPayload(payload, metaResult.metadata)
            } finally {
                isFetchingSharedMeta = false
            }
        } else {
            resolvedHint = ShareReceiveHelper.buildAiHintFromSharedPayload(payload, null)
        }

        if (resolvedQuery.isNotBlank()) {
            queryText = resolvedQuery
        }
        if (resolvedHint.isNotBlank()) {
            variantHintText = resolvedHint
        }
        if (hasGeminiApiKey && resolvedQuery.isNotBlank()) {
            startFetch(resolvedQuery, categoryHint, resolvedHint, false)
        }
    }

    val hintOptions = remember {
        listOf(
            AiCategoryHintOption("自動判定", null, AppIcons.Apps, "ai_quick_hint_auto"),
            AiCategoryHintOption("スマホ・タブレット", DeviceCategory.SMARTPHONE, AppIcons.Devices, "ai_quick_hint_mobile"),
            AiCategoryHintOption("イヤホン", DeviceCategory.EARPHONES, AppIcons.Headphones, "ai_quick_hint_earphones"),
            AiCategoryHintOption("スマートウォッチ", DeviceCategory.SMARTWATCH, AppIcons.Watch, "ai_quick_hint_smartwatch"),
            AiCategoryHintOption("パソコン", DeviceCategory.PC, AppIcons.Laptop, "ai_quick_hint_pc"),
        )
    }

    ModalBottomSheet(
        onDismissRequest = {
            onCancelAiFetch()
            onDismiss()
        },
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(40.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = AppIcons.Tune,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "AIで端末を追加",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "機種名を入れるだけでカテゴリ・スペックを自動整理",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                ExpressiveTopBarIconButton(
                    icon = AppIcons.Close,
                    contentDescription = "閉じる",
                    onClick = {
                        onCancelAiFetch()
                        onDismiss()
                    },
                    modifier = Modifier.testTag("ai_quick_add_close"),
                )
            }

            if (initialSharedPayload != null) {
                val hostLabel = remember(initialSharedPayload.url) {
                    initialSharedPayload.url?.let { raw ->
                        runCatching { java.net.URL(raw).host }.getOrNull()
                    }?.takeIf { it.isNotBlank() } ?: "共有テキスト"
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ai_quick_add_shared_banner"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = AppIcons.Share,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(18.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isFetchingSharedMeta) {
                                    "共有ページの情報を確認しています…"
                                } else {
                                    "共有から取り込み（$hostLabel）"
                                },
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val previewLine = initialSharedPayload.url ?: initialSharedPayload.suggestedQuery
                            if (previewLine.isNotBlank()) {
                                Text(
                                    text = previewLine,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        if (isFetchingSharedMeta) {
                            CircularWavyProgressIndicator(
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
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
                            text = "設定画面でAPIキーを登録すると、機種名からスマホ・イヤホン・スマートウォッチ・パソコンの公開スペックを自動取得できます。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.9f),
                        )
                        FilledTonalButton(
                            onClick = {
                                onCancelAiFetch()
                                onOpenSettings()
                            },
                            modifier = Modifier.testTag("ai_quick_add_open_settings"),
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
            } else {
                // Search Bar Card
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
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
                            placeholder = {
                                Text(
                                    if (categoryHint == DeviceCategory.PC) {
                                        "例: ThinkPad X1 Carbon Gen 12 / MacBook Air 13 M4"
                                    } else {
                                        "例: Xiaomi 15 / AirPods Pro 2 / MacBook Air 13 M4"
                                    },
                                )
                            },
                            label = { Text("機種名を入力") },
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
                                            modifier = Modifier.testTag("ai_quick_add_clear"),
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
                                        modifier = Modifier.testTag("ai_quick_add_paste"),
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
                                .testTag("ai_quick_add_input"),
                        )

                        // Optional PC Configuration / SKU Hint Input
                        AnimatedVisibility(
                            visible = categoryHint == DeviceCategory.PC || selectedCategory == DeviceCategory.PC,
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically(),
                        ) {
                            OutlinedTextField(
                                value = variantHintText,
                                onValueChange = { variantHintText = it },
                                label = { Text("構成・型番ヒント（任意）") },
                                placeholder = { Text("例: Core Ultra 7 / 32GB / 1TB / 2024") },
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
                                            modifier = Modifier.testTag("ai_quick_add_variant_hint_clear"),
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
                                    .testTag("ai_quick_add_variant_hint"),
                            )
                        }

                        // Category Hint Row
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "カテゴリ指定（通常は自動判定でOK）",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                hintOptions.forEach { option ->
                                    val selected = categoryHint == option.category
                                    FilterChip(
                                        selected = selected,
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
                        }

                        // Subtle Grounding Recommendation for PCs when Grounding is OFF
                        AnimatedVisibility(
                            visible = categoryHint == DeviceCategory.PC && !geminiGroundingEnabled,
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically(),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("ai_quick_pc_grounding_tip"),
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
                                        text = "PCの型番・ポート精度を高めるには、設定でGoogle検索グラウンディングONをおすすめします",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.weight(1f),
                                    )
                                    TextButton(
                                        onClick = {
                                            onCancelAiFetch()
                                            onOpenSettings()
                                        },
                                        modifier = Modifier.testTag("ai_quick_pc_grounding_open_settings"),
                                    ) {
                                        Text("設定")
                                    }
                                }
                            }
                        }

                        // Primary Fetch CTA
                        Button(
                            onClick = { startFetch(queryText, categoryHint, variantHintText) },
                            enabled = queryText.isNotBlank() && !isFetching,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("ai_quick_add_fetch_button"),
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

                // Example Chips (visible before result or while idle)
                AnimatedVisibility(
                    visible = !isFetching && draft == null,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    val activeExamples = if (categoryHint == DeviceCategory.PC) {
                        AiPcQuickExamples
                    } else {
                        AiQuickExamples
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (categoryHint == DeviceCategory.PC) {
                                "PC入力例（構成付きでタップ検索）"
                            } else {
                                "入力例（タップしてすぐ検索）"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            activeExamples.forEachIndexed { idx, example ->
                                SuggestionChip(
                                    onClick = {
                                        queryText = example.query
                                        variantHintText = example.variantHint
                                        val nextHint = if (categoryHint == DeviceCategory.PC) {
                                            DeviceCategory.PC
                                        } else {
                                            null
                                        }
                                        startFetch(example.query, nextHint, example.variantHint)
                                    },
                                    label = {
                                        val chipText = if (example.variantHint.isNotBlank() && categoryHint == DeviceCategory.PC) {
                                            "${example.label}（${example.variantHint.substringBefore(" /")}）"
                                        } else {
                                            example.label
                                        }
                                        Text(chipText)
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = deviceCategoryIcon(
                                                example.hintCategory ?: DeviceCategory.SMARTPHONE,
                                            ),
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    },
                                    modifier = Modifier.testTag("ai_quick_example_$idx"),
                                )
                            }
                        }
                    }
                }

                // Loading State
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
                            .testTag("ai_quick_add_loading"),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                CircularWavyProgressIndicator(
                                    modifier = Modifier.size(32.dp),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = statusText,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = "「${queryText.trim()}」の公開スペックを整理しています",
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
                                    modifier = Modifier.testTag("ai_quick_add_cancel_fetch"),
                                ) {
                                    Text("中止")
                                }
                            }
                            LinearWavyProgressIndicator(modifier = Modifier.fillMaxWidth())
                        }
                    }
                }

                // Error State
                AnimatedVisibility(
                    visible = !isFetching && errorMessage != null,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    val rawError = errorMessage.orEmpty()
                    val formatted = remember(rawError, lastRequestUsedGrounding) {
                        AiErrorFormatter.format(rawError, usedGrounding = lastRequestUsedGrounding)
                    }
                    var showTechnicalDetail by remember(rawError) { mutableStateOf(false) }

                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_quick_add_error"),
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
                                    modifier = Modifier.testTag("ai_quick_add_error_detail_toggle"),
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
                                            modifier = Modifier
                                                .padding(10.dp)
                                                .testTag("ai_quick_add_error_technical_detail"),
                                        )
                                    }
                                }
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                if (formatted.suggestRetryWithoutGrounding &&
                                    onFetchAiSpecDraftWithoutGrounding != null
                                ) {
                                    Button(
                                        onClick = { startFetch(queryText, categoryHint, variantHintText, true) },
                                        modifier = Modifier.testTag("ai_quick_add_retry_no_grounding"),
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
                                    onClick = { startFetch(queryText, categoryHint, variantHintText, false) },
                                    modifier = Modifier.testTag("ai_quick_add_retry"),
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
                                        modifier = Modifier.testTag("ai_quick_add_error_open_settings"),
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

                // Candidate Disambiguation Card (shown when PC query matches multiple generations/SKUs)
                val currentDraft = draft
                AnimatedVisibility(
                    visible = !isFetching && currentDraft != null &&
                        currentDraft.needsDisambiguation && currentDraft.candidates.isNotEmpty(),
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    if (currentDraft != null) {
                        AiPcDisambiguationCard(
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

                // Result Preview Card
                AnimatedVisibility(
                    visible = !isFetching && currentDraft != null,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    if (currentDraft != null) {
                        val previewPreset = remember(currentDraft, selectedCategory) {
                            currentDraft.inferIllustrationPreset(selectedCategory)
                        }
                        val specCells = remember(currentDraft, selectedCategory) {
                            buildAiPreviewSpecCells(currentDraft, selectedCategory)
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
                                .testTag("ai_quick_add_preview_card"),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                // Hero Summary Row with Auto-Generated Illustration Preview
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(18.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                        modifier = Modifier.size(width = 86.dp, height = 98.dp),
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
                                                    text = "自動判定: ${selectedCategory.label}",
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
                                        val metaParts = listOfNotNull(
                                            currentDraft.manufacturer.takeIf { it.isNotBlank() },
                                            currentDraft.referencePrice.takeIf { it.isNotBlank() },
                                        )
                                        if (metaParts.isNotEmpty()) {
                                            Text(
                                                text = metaParts.joinToString(" · "),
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

                                if (currentDraft.matchedModelName.isNotBlank() ||
                                    currentDraft.variantNote.isNotBlank() ||
                                    currentDraft.confidence.isNotBlank()
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                            ) {
                                                Text(
                                                    text = "参照構成",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary,
                                                )
                                                val confLabel = when (currentDraft.confidence.uppercase()) {
                                                    "HIGH" -> "精度: 高"
                                                    "MEDIUM" -> "精度: 中"
                                                    "LOW" -> "精度: 低"
                                                    else -> ""
                                                }
                                                if (confLabel.isNotBlank()) {
                                                    Surface(
                                                        shape = CircleShape,
                                                        color = when (currentDraft.confidence.uppercase()) {
                                                            "HIGH" -> MaterialTheme.colorScheme.primaryContainer
                                                            "LOW" -> MaterialTheme.colorScheme.errorContainer
                                                            else -> MaterialTheme.colorScheme.secondaryContainer
                                                        },
                                                    ) {
                                                        Text(
                                                            text = confLabel,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.SemiBold,
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                        )
                                                    }
                                                }
                                            }
                                            if (currentDraft.matchedModelName.isNotBlank()) {
                                                Text(
                                                    text = currentDraft.matchedModelName,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                )
                                            }
                                            if (currentDraft.variantNote.isNotBlank()) {
                                                Text(
                                                    text = currentDraft.variantNote,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                    }
                                }

                                if (currentDraft.didFallbackToFlashLite || !currentDraft.fallbackNotice.isNullOrBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.72f),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("ai_quick_add_fallback_notice"),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Icon(
                                                imageVector = AppIcons.SwapHoriz,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Text(
                                                text = currentDraft.fallbackNotice
                                                    ?: "混雑または上限のため ${currentDraft.resolvedModelId.ifBlank { "3.5 Flash-Lite" }} に自動切替して取得しました",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                            )
                                        }
                                    }
                                }

                                if (currentDraft.summaryMemo.isNotBlank()) {
                                    Text(
                                        text = currentDraft.summaryMemo,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }

                                // Editable Category & Ownership Status Selectors
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = "登録カテゴリ（タップで変更）",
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
                                            FilterChip(
                                                selected = selectedCategory == cat,
                                                onClick = {
                                                    haptics.selectionTick()
                                                    selectedCategory = cat
                                                },
                                                label = { Text(cat.label) },
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = deviceCategoryIcon(cat),
                                                        contentDescription = null,
                                                        modifier = Modifier.size(15.dp),
                                                    )
                                                },
                                                modifier = Modifier.testTag("ai_quick_preview_cat_${cat.name.lowercase()}"),
                                            )
                                        }
                                    }
                                }

                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = "ステータス",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        DeviceOwnershipStatus.entries.forEach { st ->
                                            FilterChip(
                                                selected = selectedStatus == st,
                                                onClick = {
                                                    haptics.selectionTick()
                                                    selectedStatus = st
                                                },
                                                label = { Text(st.label) },
                                                modifier = Modifier.testTag("ai_quick_status_${st.name.lowercase()}"),
                                            )
                                        }
                                    }
                                }

                                // Compact Spec Grid
                                if (specCells.isNotEmpty()) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        specCells.chunked(2).forEach { rowPair ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                rowPair.forEach { cell ->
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
                                                                horizontalArrangement = Arrangement.spacedBy(5.dp),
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
                                                                    overflow = TextOverflow.Ellipsis,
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
                                                if (rowPair.size == 1) {
                                                    Spacer(Modifier.weight(1f))
                                                }
                                            }
                                        }
                                    }
                                }

                                if (currentDraft.groundingSources.isNotEmpty()) {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = "参照ソース",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            currentDraft.groundingSources.forEachIndexed { idx, src ->
                                                SuggestionChip(
                                                    onClick = {
                                                        runCatching { uriHandler.openUri(src.url) }
                                                    },
                                                    label = {
                                                        Text(
                                                            text = src.title.take(28),
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                        )
                                                    },
                                                    modifier = Modifier.testTag("ai_quick_source_$idx"),
                                                )
                                            }
                                        }
                                    }
                                }

                                if (currentDraft.fallbackNotice != null) {
                                    Text(
                                        text = currentDraft.fallbackNotice,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.tertiary,
                                    )
                                }

                                Text(
                                    text = "※ AIが取得した公開スペックの目安です。構成違いがある場合は編集画面で調整してください。",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )

                                // Action Buttons
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            haptics.selectionTick()
                                            val rawBuilt = currentDraft.toNewDeviceEntity(
                                                overrideCategory = selectedCategory,
                                                ownershipStatus = selectedStatus,
                                            )
                                            val sharedUrl = initialSharedPayload?.url
                                            val built = if (!sharedUrl.isNullOrBlank() && !rawBuilt.freeMemo.contains(sharedUrl)) {
                                                rawBuilt.copy(
                                                    freeMemo = listOf(rawBuilt.freeMemo.trim(), "参照URL: $sharedUrl")
                                                        .filter { it.isNotBlank() }
                                                        .joinToString("\n"),
                                                )
                                            } else {
                                                rawBuilt
                                            }
                                            onEditBeforeSave(built)
                                        },
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("ai_quick_add_edit_button"),
                                    ) {
                                        Text(
                                            text = "詳細を編集して追加",
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Button(
                                        onClick = {
                                            haptics.confirm()
                                            val rawBuilt = currentDraft.toNewDeviceEntity(
                                                overrideCategory = selectedCategory,
                                                ownershipStatus = selectedStatus,
                                            )
                                            val sharedUrl = initialSharedPayload?.url
                                            val built = if (!sharedUrl.isNullOrBlank() && !rawBuilt.freeMemo.contains(sharedUrl)) {
                                                rawBuilt.copy(
                                                    freeMemo = listOf(rawBuilt.freeMemo.trim(), "参照URL: $sharedUrl")
                                                        .filter { it.isNotBlank() }
                                                        .joinToString("\n"),
                                                )
                                            } else {
                                                rawBuilt
                                            }
                                            onSaveDirect(built)
                                        },
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("ai_quick_add_save_button"),
                                    ) {
                                        Icon(
                                            imageVector = AppIcons.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = "このまま追加",
                                            fontWeight = FontWeight.Bold,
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
}

@Composable
private fun AiPcDisambiguationCard(
    candidates: List<AiPcCandidate>,
    onSelectCandidate: (AiPcCandidate) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ai_quick_disambiguation_card"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = AppIcons.Laptop,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(18.dp),
                )
                Column {
                    Text(
                        text = "どの世代・構成ですか？",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                    Text(
                        text = "近い構成をタップすると単一モデルに絞って再取得します",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f),
                    )
                }
            }
            candidates.forEachIndexed { idx, candidate ->
                Surface(
                    onClick = { onSelectCandidate(candidate) },
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ai_quick_candidate_$idx"),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = candidate.label,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            if (candidate.year.isNotBlank()) {
                                Text(
                                    text = candidate.year,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                        val sub = listOf(candidate.cpu, candidate.ramStorage, candidate.gpuOrDisplay)
                            .filter { it.isNotBlank() }
                            .joinToString(" · ")
                        if (sub.isNotBlank()) {
                            Text(
                                text = sub,
                                style = MaterialTheme.typography.labelSmall,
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

private fun buildAiPreviewSpecCells(
    draft: AiDeviceSpecDraft,
    category: DeviceCategory,
): List<AiPreviewSpecCell> = when (category) {
    DeviceCategory.PC -> {
        val p = draft.pcSpecs
        if (p != null && !p.isEmpty()) {
            p.buildPrimaryTiles(
                fallbackSoc = draft.soc,
                fallbackMemoryStorage = draft.memoryStorage,
                fallbackDisplay = draft.displaySpec,
                fallbackOs = draft.osRom,
                fallbackWeight = draft.weight,
                fallbackBattery = draft.battery,
            ).take(6).map { tile ->
                AiPreviewSpecCell(
                    label = tile.label,
                    value = tile.value,
                    icon = PcIcons.forSpecKey(tile.iconKey),
                )
            }
        } else {
            listOfNotNull(
                draft.soc.takeIf { it.isNotBlank() }?.let { AiPreviewSpecCell("CPU", it, AppIcons.Memory) },
                draft.memoryStorage.takeIf { it.isNotBlank() }?.let { AiPreviewSpecCell("メモリ / SSD", it, AppIcons.Storage) },
                draft.displaySpec.takeIf { it.isNotBlank() }?.let { AiPreviewSpecCell("ディスプレイ", it, AppIcons.Monitor) },
                draft.osRom.takeIf { it.isNotBlank() }?.let { AiPreviewSpecCell("OS", it, AppIcons.Laptop) },
                draft.weight.takeIf { it.isNotBlank() }?.let { AiPreviewSpecCell("重量", it, AppIcons.Scale) },
            ).take(6)
        }
    }
    DeviceCategory.SMARTWATCH -> {
        val w = draft.watchSpecs
        if (w != null && !w.isEmpty()) {
            w.buildPrimaryTiles(
                fallbackOs = draft.osRom,
                fallbackDisplay = draft.displaySpec,
                fallbackBattery = draft.battery,
                fallbackWater = draft.waterResistance,
                fallbackWeight = draft.weight,
            ).take(6).map { tile ->
                AiPreviewSpecCell(
                    label = tile.label,
                    value = tile.value,
                    icon = WatchIcons.forSpecKey(tile.iconKey),
                )
            }
        } else {
            listOfNotNull(
                draft.osRom.takeIf { it.isNotBlank() }?.let { AiPreviewSpecCell("OS", it, AppIcons.Smartphone) },
                draft.displaySpec.takeIf { it.isNotBlank() }?.let { AiPreviewSpecCell("画面", it, AppIcons.Display) },
                draft.battery.takeIf { it.isNotBlank() }?.let { AiPreviewSpecCell("バッテリー", it, AppIcons.BatteryFull) },
                draft.waterResistance.takeIf { it.isNotBlank() }?.let { AiPreviewSpecCell("防水・耐久", it, AppIcons.WaterDrop) },
                draft.weight.takeIf { it.isNotBlank() }?.let { AiPreviewSpecCell("重量", it, AppIcons.Scale) },
            ).take(6)
        }
    }
    DeviceCategory.EARPHONES -> {
        val a = draft.audioSpecs
        if (a != null && !a.isEmpty()) {
            a.buildPrimaryTiles(
                fallbackWater = draft.waterResistance,
                fallbackWeight = draft.weight,
            ).take(6).map { tile ->
                AiPreviewSpecCell(
                    label = tile.label,
                    value = tile.value,
                    icon = AudioIcons.forSpecKey(tile.iconKey),
                )
            }
        } else {
            listOfNotNull(
                draft.waterResistance.takeIf { it.isNotBlank() }?.let { AiPreviewSpecCell("防水", it, AppIcons.WaterDrop) },
                draft.weight.takeIf { it.isNotBlank() }?.let { AiPreviewSpecCell("重量", it, AppIcons.Scale) },
            )
        }
    }
    else -> listOfNotNull(
        draft.soc.takeIf { it.isNotBlank() }?.let { AiPreviewSpecCell("SoC", it, AppIcons.Memory) },
        draft.memoryStorage.takeIf { it.isNotBlank() }?.let { AiPreviewSpecCell("メモリ / 容量", it, AppIcons.Storage) },
        draft.displaySpec.takeIf { it.isNotBlank() }?.let { AiPreviewSpecCell("ディスプレイ", it, AppIcons.Display) },
        draft.battery.takeIf { it.isNotBlank() }?.let { AiPreviewSpecCell("バッテリー", it, AppIcons.BatteryFull) },
        draft.cameraRear.takeIf { it.isNotBlank() }?.let { AiPreviewSpecCell("カメラ", it, AppIcons.PhotoCamera) },
        draft.weight.takeIf { it.isNotBlank() }?.let { AiPreviewSpecCell("重量", it, AppIcons.Scale) },
        draft.felicaSupport.takeIf { it.isNotBlank() }?.let { AiPreviewSpecCell("FeliCa", it, AppIcons.Contactless) },
        draft.osRom.takeIf { it.isNotBlank() }?.let { AiPreviewSpecCell("OS", it, AppIcons.Smartphone) },
    ).take(6)
}
