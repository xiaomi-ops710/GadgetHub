package com.amiami.gadgethub.ui.screens

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.amiami.gadgethub.data.AiDeviceSpecDraft
import com.amiami.gadgethub.data.DeviceCategory
import com.amiami.gadgethub.data.DeviceEntity
import com.amiami.gadgethub.data.DeviceOwnershipStatus
import com.amiami.gadgethub.data.DisposalMethod
import com.amiami.gadgethub.ui.components.DeviceArtwork
import com.amiami.gadgethub.ui.components.ExpressiveConnectedButtonGroup
import com.amiami.gadgethub.ui.components.ExpressiveFilterChip
import com.amiami.gadgethub.ui.components.ExpressiveSwitch
import com.amiami.gadgethub.ui.components.NeuralAiDraftChip
import com.amiami.gadgethub.ui.components.NeuralGlowButton
import com.amiami.gadgethub.ui.components.NeuralPromptBar
import com.amiami.gadgethub.ui.components.NeuralThinkingIndicator
import com.amiami.gadgethub.ui.haptics.rememberAppHaptics
import com.amiami.gadgethub.ui.icons.AppIcons
import com.amiami.gadgethub.ui.theme.DefaultDeviceColorSwatches
import com.amiami.gadgethub.util.DeviceImageProcessor
import com.amiami.gadgethub.util.EffectiveCostCalculator
import kotlinx.coroutines.launch

private enum class EditorAiFillMode(val label: String) {
    BLANKS_ONLY("空欄のみ補完"),
    OVERWRITE_ALL("すべて上書き"),
}

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
    ExperimentalLayoutApi::class,
)
@Composable
fun DeviceEditorSheet(
    initialDevice: DeviceEntity?,
    defaultCategory: DeviceCategory = DeviceCategory.SMARTPHONE,
    defaultStatus: DeviceOwnershipStatus = DeviceOwnershipStatus.OWNED,
    startInAiMode: Boolean = false,
    aiEnabled: Boolean = true,
    hasGeminiApiKey: Boolean = false,
    onFetchAiSpecDraft: (
        deviceName: String,
        onStage: (String) -> Unit,
        onComplete: (Result<AiDeviceSpecDraft>) -> Unit,
    ) -> Unit = { _, _, cb -> cb(Result.failure(IllegalStateException("未設定"))) },
    onCancelAiSpecDraft: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onDuplicate: ((DeviceEntity) -> Unit)? = null,
    onDelete: ((DeviceEntity) -> Unit)? = null,
    onDismiss: () -> Unit,
    onSave: (DeviceEntity) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isEditing = initialDevice != null
    val haptics = rememberAppHaptics()
    val motionScheme = MaterialTheme.motionScheme

    var name by remember(initialDevice) { mutableStateOf(initialDevice?.name ?: "") }
    var category by remember(initialDevice, defaultCategory) {
        val raw = initialDevice?.categoryEnum ?: defaultCategory
        mutableStateOf(
            if (raw == DeviceCategory.TABLET) DeviceCategory.TABLET else DeviceCategory.SMARTPHONE,
        )
    }
    var ownershipStatus by remember(initialDevice, defaultStatus) {
        mutableStateOf(initialDevice?.statusEnum ?: defaultStatus)
    }
    var disposalDate by remember(initialDevice) { mutableStateOf(initialDevice?.disposalDate ?: "") }
    var disposalMethod by remember(initialDevice) { mutableStateOf(initialDevice?.disposalMethodEnum) }
    var salePriceMemo by remember(initialDevice) { mutableStateOf(initialDevice?.salePriceMemo ?: "") }
    var purchaseDate by remember(initialDevice) { mutableStateOf(initialDevice?.purchaseDate ?: "") }
    var purchasePriceText by remember(initialDevice) {
        mutableStateOf(initialDevice?.purchasePriceYen?.toString() ?: "")
    }
    var resalePriceText by remember(initialDevice) {
        mutableStateOf(initialDevice?.resalePriceYen?.toString() ?: "")
    }
    var usageMonthsText by remember(initialDevice) {
        mutableStateOf(initialDevice?.usageMonthsManual?.toString() ?: "")
    }

    var role by remember(initialDevice) { mutableStateOf(initialDevice?.role ?: "") }
    var modelNumber by remember(initialDevice) { mutableStateOf(initialDevice?.modelNumber ?: "") }
    var osRom by remember(initialDevice) { mutableStateOf(initialDevice?.osRom ?: "") }
    var displaySpec by remember(initialDevice) { mutableStateOf(initialDevice?.displaySpec ?: "") }
    var soc by remember(initialDevice) { mutableStateOf(initialDevice?.soc ?: "") }
    var memoryStorage by remember(initialDevice) { mutableStateOf(initialDevice?.memoryStorage ?: "") }
    var battery by remember(initialDevice) { mutableStateOf(initialDevice?.battery ?: "") }
    var charging by remember(initialDevice) { mutableStateOf(initialDevice?.charging ?: "") }
    var chargingLimitMemo by remember(initialDevice) {
        mutableStateOf(initialDevice?.chargingLimitMemo ?: "")
    }
    var weight by remember(initialDevice) { mutableStateOf(initialDevice?.weight ?: "") }
    var simInfo by remember(initialDevice) { mutableStateOf(initialDevice?.simInfo ?: "") }
    var felicaSupport by remember(initialDevice) { mutableStateOf(initialDevice?.felicaSupport ?: "") }
    var speaker by remember(initialDevice) { mutableStateOf(initialDevice?.speaker ?: "") }
    var waterResistance by remember(initialDevice) {
        mutableStateOf(initialDevice?.waterResistance ?: "")
    }
    var cameraRear by remember(initialDevice) {
        mutableStateOf(initialDevice?.cameraRear ?: "")
    }
    var cameraFront by remember(initialDevice) {
        mutableStateOf(initialDevice?.cameraFront ?: "")
    }
    var referencePrice by remember(initialDevice) {
        mutableStateOf(initialDevice?.referencePrice ?: "")
    }
    var colorName by remember(initialDevice) {
        mutableStateOf(initialDevice?.colorName?.ifBlank { "ブルー" } ?: "ブルー")
    }
    var colorHex by remember(initialDevice) {
        mutableLongStateOf(initialDevice?.colorHex ?: 0xFF3A6EA5L)
    }
    var customRomMemo by remember(initialDevice) { mutableStateOf(initialDevice?.customRomMemo ?: "") }
    var returnDueDate by remember(initialDevice) { mutableStateOf(initialDevice?.returnDueDate ?: "") }
    var freeMemo by remember(initialDevice) { mutableStateOf(initialDevice?.freeMemo ?: "") }
    var needsVerification by remember(initialDevice) {
        mutableStateOf(initialDevice?.needsVerification ?: false)
    }
    var imagePath by remember(initialDevice) {
        mutableStateOf(initialDevice?.imagePath ?: "")
    }
    var isAiDraft by remember(initialDevice) {
        mutableStateOf(initialDevice?.isAiDraft ?: false)
    }
    var aiFillMode by remember { mutableStateOf(EditorAiFillMode.BLANKS_ONLY) }
    var isFetchingAi by remember { mutableStateOf(false) }
    var activeAiToken by remember { mutableLongStateOf(0L) }
    var aiStageText by remember { mutableStateOf("スペックを取得しています…") }
    var aiFeedbackText by remember { mutableStateOf<String?>(null) }
    var aiFeedbackIsError by remember { mutableStateOf(false) }

    var showImagePicker by remember { mutableStateOf(false) }
    var cutoutSourceBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val cancelAiAutoFill: () -> Unit = {
        activeAiToken += 1L
        isFetchingAi = false
        onCancelAiSpecDraft()
    }

    val runAiAutoFill: () -> Unit = {
        val query = name.trim()
        if (!aiEnabled) {
            // AI disabled globally
        } else if (!hasGeminiApiKey) {
            onOpenSettings()
        } else if (query.isNotEmpty() && !isFetchingAi) {
            val token = activeAiToken + 1L
            activeAiToken = token
            isFetchingAi = true
            aiStageText = "スペックを取得しています…"
            aiFeedbackText = null
            aiFeedbackIsError = false
            onFetchAiSpecDraft(
                query,
                { stage ->
                    if (activeAiToken == token) {
                        aiStageText = stage
                    }
                },
                { result ->
                    if (activeAiToken != token) return@onFetchAiSpecDraft
                    isFetchingAi = false
                    result.onSuccess { draft ->
                        val overwrite = aiFillMode == EditorAiFillMode.OVERWRITE_ALL
                        fun pick(current: String, incoming: String): String {
                            val trimmed = incoming.trim()
                            if (trimmed.isEmpty()) return current
                            val curTrim = current.trim()
                            val isUnfilled = curTrim.isEmpty() || curTrim == "未確認" || curTrim == "要確認"
                            return if (overwrite || isUnfilled) trimmed else current
                        }
                        if (draft.name.isNotBlank() && (overwrite || startInAiMode)) {
                            name = draft.name.trim()
                        }
                        osRom = pick(osRom, draft.osRom)
                        displaySpec = pick(displaySpec, draft.displaySpec)
                        soc = pick(soc, draft.soc)
                        memoryStorage = pick(memoryStorage, draft.memoryStorage)
                        battery = pick(battery, draft.battery)
                        charging = pick(charging, draft.charging)
                        weight = pick(weight, draft.weight)
                        val mergedSim = listOfNotNull(
                            draft.simInfo.trim().takeIf { it.isNotBlank() },
                            draft.bandNotes.trim().takeIf { it.isNotBlank() && !draft.simInfo.contains(it, ignoreCase = true) },
                        ).joinToString(" / ")
                        simInfo = pick(simInfo, mergedSim)
                        felicaSupport = pick(felicaSupport, draft.felicaSupport)
                        speaker = pick(speaker, draft.speaker)
                        waterResistance = pick(waterResistance, draft.waterResistance)
                        cameraRear = pick(cameraRear, draft.cameraRear)
                        cameraFront = pick(cameraFront, draft.cameraFront)
                        referencePrice = pick(referencePrice, draft.referencePrice)
                        if (draft.colorName.isNotBlank() && (overwrite || colorName.isBlank())) {
                            colorName = draft.colorName.trim()
                            colorHex = draft.colorHex
                        }
                        if (draft.summaryMemo.isNotBlank() && (overwrite || freeMemo.isBlank())) {
                            freeMemo = draft.summaryMemo.trim()
                        }
                        isAiDraft = true
                        aiFeedbackIsError = false
                        aiFeedbackText = if (draft.fallbackNotice != null) {
                            "AI下書きを反映しました（${draft.fallbackNotice}）"
                        } else {
                            "AI下書きを反映しました。必要に応じて修正して保存してください。"
                        }
                        haptics.confirm()
                    }.onFailure { err ->
                        aiFeedbackIsError = true
                        aiFeedbackText = err.message ?: "AI自動入力に失敗しました"
                        haptics.reject()
                    }
                },
            )
        }
    }

    val openCurrentImageCutout: () -> Unit = {
        if (imagePath.isNotBlank()) {
            scope.launch {
                DeviceImageProcessor.loadBitmapFromFile(imagePath)?.let { bmp ->
                    cutoutSourceBitmap = bmp
                }
            }
        }
    }

    val nameAndAiSection: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (aiEnabled) {
                Text(
                    text = if (startInAiMode) "機種名を入力してAIでスペック取得" else "端末名（必須） · AI自動入力",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                NeuralPromptBar(
                    value = name,
                    onValueChange = { name = it },
                    placeholder = "例: スマートフォン機種名",
                    onSubmit = runAiAutoFill,
                    isLoading = isFetchingAi,
                    isConfigured = hasGeminiApiKey,
                    inputTestTag = "editor_name_input",
                    submitTestTag = "editor_name_ai_submit",
                )
                if (isFetchingAi) {
                    NeuralThinkingIndicator(
                        statusText = aiStageText,
                        compact = true,
                        onCancel = cancelAiAutoFill,
                        cancelTestTag = "editor_ai_cancel",
                        modifier = Modifier.testTag("editor_ai_aurora"),
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        NeuralGlowButton(
                            text = "AIで下書き入力",
                            onClick = runAiAutoFill,
                            isLoading = false,
                            isConfigured = hasGeminiApiKey,
                            unconfiguredLabel = "設定でAPIキーを入力",
                            enabled = !hasGeminiApiKey || name.isNotBlank(),
                            compact = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("editor_ai_fill_button"),
                        )
                        if (isAiDraft) {
                            NeuralAiDraftChip(
                                label = "AI下書き",
                                onClick = { isAiDraft = false },
                            )
                        }
                    }
                    if (hasGeminiApiKey) {
                        ExpressiveConnectedButtonGroup(
                            options = EditorAiFillMode.entries,
                            selectedOption = aiFillMode,
                            labelProvider = { it.label },
                            onSelect = { aiFillMode = it },
                            optionTestTag = { "editor_ai_mode_${it.name.lowercase()}" },
                            compact = true,
                        )
                    }
                    aiFeedbackText?.let { msg ->
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (aiFeedbackIsError) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                        )
                    }
                }
            } else {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("端末名（必須）") },
                    placeholder = { Text("例: 機種名を入力") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("editor_name_input"),
                )
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = {
            cancelAiAutoFill()
            onDismiss()
        },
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
                text = when {
                    isEditing -> "端末情報を編集"
                    startInAiMode && aiEnabled -> "AIで端末を追加"
                    else -> "新規端末を追加"
                },
                style = MaterialTheme.typography.headlineSmall,
            )

            // Ownership status selector: 持ってる / ほしい / 持ってた
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "ステータス",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                ExpressiveConnectedButtonGroup(
                    options = DeviceOwnershipStatus.entries,
                    selectedOption = ownershipStatus,
                    labelProvider = { it.label },
                    onSelect = { ownershipStatus = it },
                    optionTestTag = { "editor_status_${it.name.lowercase()}" },
                    compact = true,
                    modifier = Modifier.testTag("editor_status_group"),
                )
            }

            // When launched via "AIで追加", surface the AI name & fetch bar immediately at the top
            if (startInAiMode && aiEnabled) {
                nameAndAiSection()
            }

            // Optional disposal fields when status is "持ってた"
            AnimatedVisibility(
                visible = ownershipStatus == DeviceOwnershipStatus.PAST,
                enter = fadeIn(motionScheme.defaultEffectsSpec()) +
                    expandVertically(motionScheme.defaultSpatialSpec()),
                exit = fadeOut(motionScheme.fastEffectsSpec()) +
                    shrinkVertically(motionScheme.fastSpatialSpec()),
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "手放した記録（任意）",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            DisposalMethod.entries.forEach { method ->
                                val selected = disposalMethod == method
                                ExpressiveFilterChip(
                                    selected = selected,
                                    onClick = {
                                        disposalMethod = if (selected) null else method
                                    },
                                    label = method.label,
                                    modifier = Modifier.testTag("editor_disposal_${method.name.lowercase()}"),
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = disposalDate,
                                onValueChange = { disposalDate = it },
                                label = { Text("手放した時期") },
                                placeholder = { Text("例: 2025-10") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("editor_disposal_date_input"),
                            )
                            OutlinedTextField(
                                value = salePriceMemo,
                                onValueChange = { salePriceMemo = it },
                                label = { Text("売却額メモ") },
                                placeholder = { Text("例: 65,000円") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("editor_sale_price_input"),
                            )
                        }
                    }
                }
            }

            // Device artwork & quick image import/cutout card
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    DeviceArtwork(
                        imagePath = imagePath,
                        category = category,
                        colorHex = colorHex,
                        contentDescription = "端末画像プレビュー",
                        containerWidth = 64.dp,
                        containerHeight = 76.dp,
                        silhouetteHeight = 46.dp,
                        imagePadding = 6.dp,
                        shape = RoundedCornerShape(16.dp),
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        showContainerWhenSilhouette = true,
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                haptics.selectionTick()
                                showImagePicker = true
                            },
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = if (imagePath.isBlank()) "端末画像（未設定）" else "端末画像を設定済み",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilledTonalButton(
                                onClick = {
                                    haptics.selectionTick()
                                    showImagePicker = true
                                },
                                modifier = Modifier.testTag("editor_change_image_button"),
                            ) {
                                Text(if (imagePath.isBlank()) "画像を追加" else "変更")
                            }
                            if (imagePath.isNotBlank()) {
                                OutlinedButton(
                                    onClick = {
                                        haptics.selectionTick()
                                        openCurrentImageCutout()
                                    },
                                    modifier = Modifier.testTag("editor_cutout_image_button"),
                                ) {
                                    Text("切り抜き")
                                }
                            }
                        }
                    }
                }
            }

            // Category selection (Smartphone / Tablet)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "フォームファクタ",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    listOf(DeviceCategory.SMARTPHONE, DeviceCategory.TABLET).forEach { item ->
                        ExpressiveFilterChip(
                            selected = category == item,
                            onClick = { category = item },
                            label = item.label,
                            modifier = Modifier.testTag("editor_category_${item.name.lowercase()}"),
                        )
                    }
                }
            }

            if (!(startInAiMode && aiEnabled)) {
                nameAndAiSection()
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = role,
                    onValueChange = { role = it },
                    label = { Text("役割") },
                    placeholder = { Text("メイン / サブ・検証") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = modelNumber,
                    onValueChange = { modelNumber = it },
                    label = { Text("型番 / コードネーム") },
                    placeholder = { Text("例: 型番 / コードネーム") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }

            // Representative color swatch picker
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "代表カラー: $colorName",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(DefaultDeviceColorSwatches, key = { it.name }) { swatch ->
                        val selected = swatch.colorHex == colorHex
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(34.dp)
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
                                    colorName = swatch.name
                                    colorHex = swatch.colorHex
                                }
                                .semantics { contentDescription = "カラー ${swatch.name}" },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = AppIcons.Check,
                                    contentDescription = null,
                                    tint = if (swatch.colorHex == 0xFFD9DFE6L || swatch.colorHex == 0xFFE3E7EEL) Color.Black else Color.White,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider()

            Text(
                text = "スペック情報（不明な項目は空欄でも保存可能）",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = osRom,
                    onValueChange = { osRom = it },
                    label = { Text("OS / ROM") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = memoryStorage,
                    onValueChange = { memoryStorage = it },
                    label = { Text("メモリ / 容量") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }

            OutlinedTextField(
                value = displaySpec,
                onValueChange = { displaySpec = it },
                label = { Text("画面") },
                placeholder = { Text("例: 6.7型 120Hz OLED") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = soc,
                onValueChange = { soc = it },
                label = { Text("SoC") },
                placeholder = { Text("例: SoC名を入力") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = battery,
                    onValueChange = { battery = it },
                    label = { Text("バッテリー") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = charging,
                    onValueChange = { charging = it },
                    label = { Text("充電") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = weight,
                    onValueChange = { weight = it },
                    label = { Text("重さ") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = felicaSupport,
                    onValueChange = { felicaSupport = it },
                    label = { Text("FeliCa") },
                    placeholder = { Text("対応 / 非対応") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = cameraRear,
                    onValueChange = { cameraRear = it },
                    label = { Text("背面カメラ") },
                    placeholder = { Text("例: 50MP + 8MP") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("editor_camera_rear_input"),
                )
                OutlinedTextField(
                    value = cameraFront,
                    onValueChange = { cameraFront = it },
                    label = { Text("前面カメラ") },
                    placeholder = { Text("例: 32MP") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("editor_camera_front_input"),
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = speaker,
                    onValueChange = { speaker = it },
                    label = { Text("スピーカー") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = waterResistance,
                    onValueChange = { waterResistance = it },
                    label = { Text("防水・防塵") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }

            OutlinedTextField(
                value = simInfo,
                onValueChange = { simInfo = it },
                label = { Text("SIM / eSIM") },
                placeholder = { Text("例: nanoSIM + eSIM") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = referencePrice,
                onValueChange = { referencePrice = it },
                label = { Text("参考価格") },
                placeholder = { Text("例: 99,800円") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            HorizontalDivider()

            val estimatedMonthsPreview = remember(purchaseDate, disposalDate, ownershipStatus) {
                EffectiveCostCalculator.estimateMonthsFromPurchaseDate(
                    purchaseDate = purchaseDate,
                    endDate = if (ownershipStatus == DeviceOwnershipStatus.PAST) disposalDate else "",
                )
            }
            val costPreview = remember(
                purchaseDate,
                purchasePriceText,
                resalePriceText,
                usageMonthsText,
                disposalDate,
                salePriceMemo,
                ownershipStatus,
            ) {
                EffectiveCostCalculator.calculate(
                    DeviceEntity(
                        name = name.ifBlank { "preview" },
                        ownershipStatus = ownershipStatus.name,
                        disposalDate = if (ownershipStatus == DeviceOwnershipStatus.PAST) disposalDate.trim() else "",
                        salePriceMemo = if (ownershipStatus == DeviceOwnershipStatus.PAST) salePriceMemo.trim() else "",
                        purchaseDate = purchaseDate.trim(),
                        purchasePriceYen = EffectiveCostCalculator.parseOptionalYen(purchasePriceText)?.takeIf { it > 0 },
                        resalePriceYen = EffectiveCostCalculator.parseOptionalYen(resalePriceText),
                        usageMonthsManual = EffectiveCostCalculator.parseOptionalMonths(usageMonthsText),
                    ),
                )
            }

            Text(
                text = "実質コスト計算（任意）",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = purchasePriceText,
                    onValueChange = { purchasePriceText = it },
                    label = { Text("購入価格（円）") },
                    placeholder = { Text("例: 100000") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("editor_purchase_price_input"),
                )
                OutlinedTextField(
                    value = resalePriceText,
                    onValueChange = { resalePriceText = it },
                    label = { Text("売却・下取り額") },
                    placeholder = { Text("例: 50000") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("editor_resale_price_input"),
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = purchaseDate,
                    onValueChange = { purchaseDate = it },
                    label = { Text("購入時期") },
                    placeholder = { Text("例: YYYY-MM") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("editor_purchase_date_input"),
                )
                OutlinedTextField(
                    value = usageMonthsText,
                    onValueChange = { usageMonthsText = it },
                    label = { Text("使用月数（上書き）") },
                    placeholder = {
                        Text(
                            if (estimatedMonthsPreview != null) {
                                "自動: ${estimatedMonthsPreview}か月"
                            } else {
                                "例: 12"
                            },
                        )
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("editor_usage_months_input"),
                )
            }

            if (costPreview != null) {
                Text(
                    text = "試算: 実質総額 ${EffectiveCostCalculator.formatYen(costPreview.netTotalYen)} · 月額目安 ${EffectiveCostCalculator.formatYen(costPreview.monthlyCostYen)}/月（${costPreview.usageMonths}か月）",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFeatureSettings = "tnum",
                    ),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.testTag("editor_cost_preview"),
                )
            }

            HorizontalDivider()

            Text(
                text = "運用・カスタマイズメモ",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )

            OutlinedTextField(
                value = chargingLimitMemo,
                onValueChange = { chargingLimitMemo = it },
                label = { Text("充電上限メモ") },
                placeholder = { Text("例: 80%上限設定 / ACC制御") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = returnDueDate,
                onValueChange = { returnDueDate = it },
                label = { Text("返却予定日（任意・YYYY-MM-DD）") },
                placeholder = { Text("例: YYYY-MM-DD") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = customRomMemo,
                onValueChange = { customRomMemo = it },
                label = { Text("カスタムROM / root / リカバリメモ") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = freeMemo,
                onValueChange = { freeMemo = it },
                label = { Text("自由メモ") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth(),
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "要確認マーク",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        text = "未確定の項目がある場合に目印を表示",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                ExpressiveSwitch(
                    checked = needsVerification,
                    onCheckedChange = { needsVerification = it },
                )
            }

            if (isEditing && initialDevice != null && (onDuplicate != null || onDelete != null)) {
                HorizontalDivider()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (onDuplicate != null) {
                        OutlinedButton(
                            onClick = {
                                haptics.confirm()
                                onDuplicate(initialDevice)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("editor_duplicate_button"),
                        ) {
                            Icon(
                                imageVector = AppIcons.ContentCopy,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("複製")
                        }
                    }
                    if (onDelete != null) {
                        TextButton(
                            onClick = {
                                haptics.selectionTick()
                                showDeleteConfirm = true
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("editor_delete_button"),
                        ) {
                            Icon(
                                imageVector = AppIcons.Delete,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "削除",
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(4.dp))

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
                        val trimmedName = name.trim()
                        if (trimmedName.isNotEmpty()) {
                            haptics.confirm()
                            val isPast = ownershipStatus == DeviceOwnershipStatus.PAST
                            onSave(
                                DeviceEntity(
                                    id = initialDevice?.id ?: 0L,
                                    name = trimmedName,
                                    category = category.name,
                                    isOwned = ownershipStatus == DeviceOwnershipStatus.OWNED,
                                    ownershipStatus = ownershipStatus.name,
                                    disposalDate = if (isPast) disposalDate.trim() else "",
                                    disposalMethod = if (isPast) (disposalMethod?.name ?: "") else "",
                                    salePriceMemo = if (isPast) salePriceMemo.trim() else "",
                                    purchaseDate = purchaseDate.trim(),
                                    purchasePriceYen = EffectiveCostCalculator.parseOptionalYen(purchasePriceText)?.takeIf { it > 0 },
                                    resalePriceYen = EffectiveCostCalculator.parseOptionalYen(resalePriceText),
                                    usageMonthsManual = EffectiveCostCalculator.parseOptionalMonths(usageMonthsText),
                                    role = role.trim(),
                                    manufacturer = initialDevice?.manufacturer ?: "",
                                    modelNumber = modelNumber.trim(),
                                    osRom = osRom.trim(),
                                    displaySpec = displaySpec.trim(),
                                    soc = soc.trim(),
                                    memoryStorage = memoryStorage.trim(),
                                    battery = battery.trim(),
                                    charging = charging.trim(),
                                    chargingLimitMemo = chargingLimitMemo.trim(),
                                    weight = weight.trim(),
                                    simInfo = simInfo.trim(),
                                    felicaSupport = felicaSupport.trim(),
                                    speaker = speaker.trim(),
                                    waterResistance = waterResistance.trim(),
                                    cameraRear = cameraRear.trim(),
                                    cameraFront = cameraFront.trim(),
                                    referencePrice = referencePrice.trim(),
                                    colorName = colorName,
                                    colorHex = colorHex,
                                    customRomMemo = customRomMemo.trim(),
                                    returnDueDate = returnDueDate.trim(),
                                    freeMemo = freeMemo.trim(),
                                    needsVerification = needsVerification,
                                    isArchived = initialDevice?.isArchived ?: false,
                                    imagePath = imagePath,
                                    isAiDraft = isAiDraft,
                                    detailStyleOverride = initialDevice?.detailStyleOverride ?: "",
                                ),
                            )
                        }
                    },
                    enabled = name.isNotBlank(),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("editor_save_button"),
                ) {
                    Text("保存する")
                }
            }
        }
    }

    if (showDeleteConfirm && initialDevice != null && onDelete != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            icon = { Icon(AppIcons.Delete, contentDescription = null) },
            title = { Text("端末を削除しますか？") },
            text = { Text("「${initialDevice.name}」を削除します。削除直後はスナックバーから元に戻せます。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        haptics.reject()
                        showDeleteConfirm = false
                        onDelete(initialDevice)
                    },
                    modifier = Modifier.testTag("editor_confirm_delete_button"),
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

    if (showImagePicker) {
        DeviceImagePickerSheet(
            hasCurrentImage = imagePath.isNotBlank(),
            onDismiss = { showImagePicker = false },
            onBitmapSelected = { bitmap ->
                showImagePicker = false
                cutoutSourceBitmap = bitmap
            },
            onEditCurrentCutout = if (imagePath.isNotBlank()) {
                {
                    showImagePicker = false
                    openCurrentImageCutout()
                }
            } else {
                null
            },
            onRemoveImage = {
                showImagePicker = false
                imagePath = ""
            },
        )
    }

    cutoutSourceBitmap?.let { bitmap ->
        BackgroundCutoutEditorDialog(
            sourceBitmap = bitmap,
            onDismiss = { cutoutSourceBitmap = null },
            onSaved = { savedPngPath ->
                cutoutSourceBitmap = null
                imagePath = savedPngPath
            },
        )
    }
}
