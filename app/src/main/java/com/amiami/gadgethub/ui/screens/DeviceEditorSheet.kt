package com.amiami.gadgethub.ui.screens

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LinearWavyProgressIndicator
import com.amiami.gadgethub.data.AiDeviceSpecDraft
import com.amiami.gadgethub.data.AiPcCandidate
import com.amiami.gadgethub.data.AudioSpecs
import com.amiami.gadgethub.data.CategorySpecsCodec
import com.amiami.gadgethub.data.DeviceCategory
import com.amiami.gadgethub.data.DeviceCompanionLinkEntity
import com.amiami.gadgethub.data.DeviceEntity
import com.amiami.gadgethub.data.DeviceIllustrationPreset
import com.amiami.gadgethub.data.DeviceOwnershipStatus
import com.amiami.gadgethub.data.DisposalMethod
import com.amiami.gadgethub.data.GeminiSpecService
import com.amiami.gadgethub.data.IllustrationDeviceType
import com.amiami.gadgethub.data.IllustrationOrientation
import com.amiami.gadgethub.data.PcSpecs
import com.amiami.gadgethub.data.WatchSpecs
import com.amiami.gadgethub.ui.components.BluetoothLinkPickerSheet
import com.amiami.gadgethub.ui.components.CompanionStatusPill
import com.amiami.gadgethub.ui.components.DeviceIllustrationBuilderSheet
import com.amiami.gadgethub.ui.components.ExpressiveConnectedButtonGroup
import com.amiami.gadgethub.ui.components.ExpressiveFilterChip
import com.amiami.gadgethub.ui.components.ExpressiveScrollField
import com.amiami.gadgethub.ui.components.UsageMonthsPickerHelper
import com.amiami.gadgethub.ui.components.ExpressiveSuccessCheckBadge
import com.amiami.gadgethub.ui.components.ExpressiveTopBarIconButton
import com.amiami.gadgethub.ui.components.ExpressiveSwitch
import com.amiami.gadgethub.ui.components.NeuralAiDraftChip
import com.amiami.gadgethub.ui.components.deviceCategoryIcon
import com.amiami.gadgethub.ui.haptics.rememberAppHaptics
import com.amiami.gadgethub.ui.icons.AppIcons
import com.amiami.gadgethub.ui.theme.DefaultDeviceColorSwatches
import com.amiami.gadgethub.util.AiErrorFormatter
import com.amiami.gadgethub.util.DeviceImageProcessor
import com.amiami.gadgethub.util.EffectiveCostCalculator
import kotlinx.coroutines.launch

private enum class EditorAiFillMode(val label: String) {
    BLANKS_ONLY("空欄のみ補完"),
    OVERWRITE_ALL("すべて上書き"),
}

private val QuickRoleSuggestions = listOf("メイン", "サブ", "検証用", "自宅用")
private val QuickAudioRoleSuggestions = listOf("メイン", "通勤・通学", "自宅用", "通話・会議", "運動用")
private val QuickWatchRoleSuggestions = listOf("メイン", "ランニング・運動", "睡眠計測", "ビジネス", "アウトドア")
private val QuickPcRoleSuggestions = listOf("メイン", "仕事・開発", "持ち運び用", "ゲーム・動画編集", "自宅サーバー")
private val QuickFeatureTags = listOf("#eSIM", "#おサイフ", "#防水", "#急速充電", "#カスタムROM")
private val QuickAudioFeatureTags = listOf("#LDAC", "#マルチポイント", "#ノイキャン", "#外音取り込み", "#有線対応")
private val QuickWatchFeatureTags = listOf("#Suica対応", "#デュアルGPS", "#AOD常時表示", "#5ATM防水", "#LTE対応")
private val QuickPcFeatureTags = listOf("#USB4", "#Thunderbolt", "#WiFi7", "#2.5GbE", "#メモリ換装済", "#静音")

enum class EditorDismissAction {
    DISMISS_IMMEDIATELY,
    SHOW_DISCARD_CONFIRM,
}

data class EditorDismissUiState(
    val showDiscardConfirm: Boolean = false,
    val shouldReopenSheet: Boolean = false,
    val dismissed: Boolean = false,
)

/**
 * Pure state-transition guard for [DeviceEditorSheet] close/discard confirmation.
 * Ensures swiping down or dismissing with unsaved changes blocks hiding the sheet and that
 * tapping "編集を続ける" reliably restores visibility if the sheet state was already hidden.
 */
object EditorDismissGuard {
    fun onDismissRequested(hasUnsavedChanges: Boolean): EditorDismissAction =
        if (hasUnsavedChanges) {
            EditorDismissAction.SHOW_DISCARD_CONFIRM
        } else {
            EditorDismissAction.DISMISS_IMMEDIATELY
        }

    fun allowSheetStateTransitionToHidden(
        hasUnsavedChanges: Boolean,
        isClosingConfirmed: Boolean,
    ): Boolean = isClosingConfirmed || !hasUnsavedChanges

    fun onContinueEditing(sheetCurrentlyVisible: Boolean): EditorDismissUiState =
        EditorDismissUiState(
            showDiscardConfirm = false,
            shouldReopenSheet = !sheetCurrentlyVisible,
            dismissed = false,
        )

    fun onConfirmDiscard(): EditorDismissUiState =
        EditorDismissUiState(
            showDiscardConfirm = false,
            shouldReopenSheet = false,
            dismissed = true,
        )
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
    companionLink: DeviceCompanionLinkEntity? = null,
    onLinkBluetoothDevice: (deviceId: Long, macAddress: String, bluetoothName: String) -> Unit = { _, _, _ -> },
    onUnlinkBluetoothDevice: (deviceId: Long) -> Unit = {},
    onFetchAiSpecDraft: (
        deviceName: String,
        targetCategory: DeviceCategory,
        variantHint: String,
        existingConstraints: String,
        onStage: (String) -> Unit,
        onComplete: (Result<AiDeviceSpecDraft>) -> Unit,
    ) -> Unit = { _, _, _, _, _, cb -> cb(Result.failure(IllegalStateException("未設定"))) },
    onCancelAiSpecDraft: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onDuplicate: ((DeviceEntity) -> Unit)? = null,
    onDelete: ((DeviceEntity) -> Unit)? = null,
    onDismiss: () -> Unit,
    onSave: (DeviceEntity) -> Unit,
) {
    val isEditing = initialDevice != null && initialDevice.id > 0L
    var showBluetoothLinkSheet by remember { mutableStateOf(false) }
    val haptics = rememberAppHaptics()
    val motionScheme = MaterialTheme.motionScheme
    val scope = rememberCoroutineScope()

    val initialCategory = remember(initialDevice, defaultCategory) {
        val raw = initialDevice?.categoryEnum ?: defaultCategory
        when (raw) {
            DeviceCategory.TABLET -> DeviceCategory.TABLET
            DeviceCategory.EARPHONES -> DeviceCategory.EARPHONES
            DeviceCategory.SMARTWATCH -> DeviceCategory.SMARTWATCH
            DeviceCategory.PC -> DeviceCategory.PC
            else -> DeviceCategory.SMARTPHONE
        }
    }
    val initialStatus = remember(initialDevice, defaultStatus) {
        initialDevice?.statusEnum ?: defaultStatus
    }

    var name by remember(initialDevice) { mutableStateOf(initialDevice?.name ?: "") }
    var nameTouched by remember(initialDevice) { mutableStateOf(false) }
    var category by remember(initialDevice, defaultCategory) { mutableStateOf(initialCategory) }
    var ownershipStatus by remember(initialDevice, defaultStatus) { mutableStateOf(initialStatus) }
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

    var manufacturer by remember(initialDevice) { mutableStateOf(initialDevice?.manufacturer ?: "") }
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
    var cameraRear by remember(initialDevice) { mutableStateOf(initialDevice?.cameraRear ?: "") }
    var cameraFront by remember(initialDevice) { mutableStateOf(initialDevice?.cameraFront ?: "") }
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
    var imagePath by remember(initialDevice) { mutableStateOf(initialDevice?.imagePath ?: "") }
    var isAiDraft by remember(initialDevice) { mutableStateOf(initialDevice?.isAiDraft ?: false) }
    val initialAudioSpecs = remember(initialDevice) {
        initialDevice?.audioSpecs ?: AudioSpecs()
    }
    val initialWatchSpecs = remember(initialDevice) {
        initialDevice?.watchSpecs ?: WatchSpecs()
    }
    val initialPcSpecs = remember(initialDevice) {
        initialDevice?.pcSpecs ?: PcSpecs()
    }
    var audioSpecs by remember(initialDevice) { mutableStateOf(initialAudioSpecs) }
    var watchSpecs by remember(initialDevice) { mutableStateOf(initialWatchSpecs) }
    var pcSpecs by remember(initialDevice) { mutableStateOf(initialPcSpecs) }
    val isEarphones = category == DeviceCategory.EARPHONES
    val isSmartwatch = category == DeviceCategory.SMARTWATCH
    val isPc = category == DeviceCategory.PC
    val isMobileCategory = category == DeviceCategory.SMARTPHONE || category == DeviceCategory.TABLET

    var aiFillMode by remember { mutableStateOf(EditorAiFillMode.BLANKS_ONLY) }
    var aiBarExpanded by remember(initialDevice, startInAiMode) { mutableStateOf(startInAiMode) }
    var aiSearchQuery by remember(initialDevice) { mutableStateOf(initialDevice?.name.orEmpty()) }
    var aiVariantHint by remember(initialDevice) { mutableStateOf("") }
    var aiPcCandidates by remember(initialDevice) { mutableStateOf<List<AiPcCandidate>>(emptyList()) }
    var aiSucceededRecently by remember { mutableStateOf(false) }
    var showExtraBasicInfo by remember(initialDevice) { mutableStateOf(false) }
    var isFetchingAi by remember { mutableStateOf(false) }
    var activeAiToken by remember { mutableLongStateOf(0L) }
    var aiStageText by remember { mutableStateOf("スペックを取得しています…") }
    var aiFeedbackText by remember { mutableStateOf<String?>(null) }
    var aiFeedbackIsError by remember { mutableStateOf(false) }

    var showDetailedSpecs by remember(initialDevice) {
        mutableStateOf(
            initialDevice != null && listOf(
                initialDevice.battery,
                initialDevice.charging,
                initialDevice.weight,
                initialDevice.felicaSupport,
                initialDevice.cameraRear,
                initialDevice.cameraFront,
                initialDevice.speaker,
                initialDevice.waterResistance,
                initialDevice.simInfo,
                initialDevice.referencePrice,
            ).any { it.isNotBlank() },
        )
    }
    var showImagePicker by remember { mutableStateOf(false) }
    var showIllustrationBuilder by remember { mutableStateOf(false) }
    var cutoutSourceBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showDiscardConfirm by remember { mutableStateOf(false) }

    val filledSpecCount by remember {
        derivedStateOf {
            listOf(
                osRom, displaySpec, soc, memoryStorage, battery, charging,
                weight, felicaSupport, cameraRear, cameraFront, speaker,
                waterResistance, simInfo, referencePrice,
            ).count { it.isNotBlank() }
        }
    }

    val hasUnsavedChanges by remember(
        initialDevice,
        initialCategory,
        initialStatus,
        initialAudioSpecs,
        initialWatchSpecs,
        initialPcSpecs,
    ) {
        derivedStateOf {
            if (!isEditing) {
                name.isNotBlank() ||
                    manufacturer.isNotBlank() ||
                    role.isNotBlank() ||
                    modelNumber.isNotBlank() ||
                    imagePath.isNotBlank() ||
                    filledSpecCount > 0 ||
                    audioSpecs.filledFieldCount() > 0 ||
                    watchSpecs.filledFieldCount() > 0 ||
                    pcSpecs.filledFieldCount() > 0 ||
                    freeMemo.isNotBlank() ||
                    customRomMemo.isNotBlank() ||
                    purchasePriceText.isNotBlank()
            } else {
                val base = initialDevice!!
                name != base.name ||
                    category != initialCategory ||
                    ownershipStatus != initialStatus ||
                    manufacturer != base.manufacturer ||
                    role != base.role ||
                    modelNumber != base.modelNumber ||
                    osRom != base.osRom ||
                    displaySpec != base.displaySpec ||
                    soc != base.soc ||
                    memoryStorage != base.memoryStorage ||
                    battery != base.battery ||
                    charging != base.charging ||
                    chargingLimitMemo != base.chargingLimitMemo ||
                    weight != base.weight ||
                    simInfo != base.simInfo ||
                    felicaSupport != base.felicaSupport ||
                    speaker != base.speaker ||
                    waterResistance != base.waterResistance ||
                    cameraRear != base.cameraRear ||
                    cameraFront != base.cameraFront ||
                    referencePrice != base.referencePrice ||
                    colorHex != base.colorHex ||
                    customRomMemo != base.customRomMemo ||
                    returnDueDate != base.returnDueDate ||
                    freeMemo != base.freeMemo ||
                    needsVerification != base.needsVerification ||
                    imagePath != base.imagePath ||
                    audioSpecs != initialAudioSpecs ||
                    watchSpecs != initialWatchSpecs ||
                    pcSpecs != initialPcSpecs ||
                    disposalDate != base.disposalDate ||
                    disposalMethod != base.disposalMethodEnum ||
                    salePriceMemo != base.salePriceMemo ||
                    purchaseDate != base.purchaseDate ||
                    purchasePriceText != (base.purchasePriceYen?.toString() ?: "") ||
                    resalePriceText != (base.resalePriceYen?.toString() ?: "") ||
                    usageMonthsText != (base.usageMonthsManual?.toString() ?: "")
            }
        }
    }

    var isClosingConfirmed by remember { mutableStateOf(false) }
    val hasUnsavedChangesLatest by rememberUpdatedState(hasUnsavedChanges)
    val isClosingConfirmedLatest by rememberUpdatedState(isClosingConfirmed)

    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { targetValue ->
            if (targetValue == SheetValue.Hidden) {
                val allowed = EditorDismissGuard.allowSheetStateTransitionToHidden(
                    hasUnsavedChanges = hasUnsavedChangesLatest,
                    isClosingConfirmed = isClosingConfirmedLatest,
                )
                if (!allowed) {
                    showDiscardConfirm = true
                }
                allowed
            } else {
                true
            }
        },
    )

    val cancelAiAutoFill: () -> Unit = {
        activeAiToken += 1L
        isFetchingAi = false
        onCancelAiSpecDraft()
    }

    val confirmAndDismiss: () -> Unit = {
        val next = EditorDismissGuard.onConfirmDiscard()
        showDiscardConfirm = next.showDiscardConfirm
        isClosingConfirmed = next.dismissed
        cancelAiAutoFill()
        onDismiss()
    }

    val continueEditing: () -> Unit = {
        haptics.selectionTick()
        val next = EditorDismissGuard.onContinueEditing(sheetCurrentlyVisible = sheetState.isVisible)
        showDiscardConfirm = next.showDiscardConfirm
        if (next.shouldReopenSheet) {
            scope.launch {
                runCatching { sheetState.show() }
            }
        }
    }

    val requestClose: () -> Unit = {
        when (EditorDismissGuard.onDismissRequested(hasUnsavedChangesLatest)) {
            EditorDismissAction.SHOW_DISCARD_CONFIRM -> {
                showDiscardConfirm = true
            }
            EditorDismissAction.DISMISS_IMMEDIATELY -> {
                confirmAndDismiss()
            }
        }
    }

    // Belt-and-suspenders recovery: if the discard dialog closes without confirming discard
    // while the underlying ModalBottomSheet transitioned to Hidden (e.g., via back press/scrim),
    // immediately restore the sheet so the edit screen stays open.
    LaunchedEffect(showDiscardConfirm, sheetState.currentValue, isClosingConfirmed) {
        if (!showDiscardConfirm && !isClosingConfirmed && sheetState.currentValue == SheetValue.Hidden) {
            runCatching { sheetState.show() }
        }
    }

    val performSave: () -> Unit = {
        val trimmedName = name.trim()
        if (trimmedName.isEmpty()) {
            nameTouched = true
            haptics.reject()
        } else {
            isClosingConfirmed = true
            haptics.confirm()
            val isPast = ownershipStatus == DeviceOwnershipStatus.PAST
            val encodedCategorySpecs = when (category) {
                DeviceCategory.EARPHONES -> CategorySpecsCodec.encodeAudioSpecs(audioSpecs)
                DeviceCategory.SMARTWATCH -> CategorySpecsCodec.encodeWatchSpecs(watchSpecs)
                DeviceCategory.PC -> CategorySpecsCodec.encodePcSpecs(pcSpecs)
                else -> initialDevice?.categorySpecsJson
            }
            val syncedWater = when (category) {
                DeviceCategory.EARPHONES -> audioSpecs.waterResistance.trim().ifBlank { waterResistance.trim() }
                DeviceCategory.SMARTWATCH -> watchSpecs.waterDurability.trim().ifBlank { waterResistance.trim() }
                DeviceCategory.PC -> ""
                else -> waterResistance.trim()
            }
            val syncedWeight = when (category) {
                DeviceCategory.EARPHONES -> audioSpecs.formatCompactWeightLabel(weight).trim()
                DeviceCategory.SMARTWATCH -> watchSpecs.formatCompactWeightLabel(weight).trim()
                DeviceCategory.PC -> pcSpecs.formatWeightSummary(weight).trim()
                else -> weight.trim()
            }
            val syncedOs = when (category) {
                DeviceCategory.SMARTWATCH -> watchSpecs.watchOsLabel.ifBlank { osRom.trim() }
                DeviceCategory.PC -> pcSpecs.osLabel.ifBlank { osRom.trim() }
                else -> osRom.trim()
            }
            val syncedDisplay = when (category) {
                DeviceCategory.SMARTWATCH -> watchSpecs.formatDisplaySummary(displaySpec).trim()
                DeviceCategory.PC -> pcSpecs.formatDisplaySummary(displaySpec).trim()
                else -> displaySpec.trim()
            }
            val syncedSoc = when (category) {
                DeviceCategory.EARPHONES, DeviceCategory.SMARTWATCH -> ""
                DeviceCategory.PC -> pcSpecs.formatCompactCpuLabel(soc).trim()
                else -> soc.trim()
            }
            val syncedMemoryStorage = when (category) {
                DeviceCategory.EARPHONES, DeviceCategory.SMARTWATCH -> ""
                DeviceCategory.PC -> pcSpecs.formatCompactMemoryStorage(memoryStorage).trim()
                else -> memoryStorage.trim()
            }
            val syncedBattery = when (category) {
                DeviceCategory.SMARTWATCH -> watchSpecs.formatCompactBatteryLabel(battery).trim()
                DeviceCategory.PC -> pcSpecs.formatPowerOrBatterySummary(battery).trim()
                else -> battery.trim()
            }
            val syncedCharging = when (category) {
                DeviceCategory.SMARTWATCH -> watchSpecs.formatChargingSummary(charging).trim()
                DeviceCategory.PC -> pcSpecs.chargingLabel.ifBlank { charging.trim() }
                else -> charging.trim()
            }
            val syncedModelNumber = if (category == DeviceCategory.PC) {
                pcSpecs.skuModelNumber.trim().ifBlank { modelNumber.trim() }
            } else {
                modelNumber.trim()
            }
            val syncedSpeaker = when (category) {
                DeviceCategory.EARPHONES, DeviceCategory.SMARTWATCH -> ""
                DeviceCategory.PC -> pcSpecs.speakerMicMemo.trim().ifBlank { speaker.trim() }
                else -> speaker.trim()
            }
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
                    manufacturer = manufacturer.trim(),
                    modelNumber = syncedModelNumber,
                    osRom = syncedOs,
                    displaySpec = syncedDisplay,
                    soc = syncedSoc,
                    memoryStorage = syncedMemoryStorage,
                    battery = syncedBattery,
                    charging = syncedCharging,
                    chargingLimitMemo = if (isEarphones) "" else chargingLimitMemo.trim(),
                    weight = syncedWeight,
                    simInfo = if (isEarphones || isSmartwatch || isPc) "" else simInfo.trim(),
                    felicaSupport = if (isEarphones || isSmartwatch || isPc) "" else felicaSupport.trim(),
                    speaker = syncedSpeaker,
                    waterResistance = syncedWater,
                    cameraRear = if (isEarphones || isSmartwatch || isPc) "" else cameraRear.trim(),
                    cameraFront = if (isEarphones || isSmartwatch || isPc) "" else cameraFront.trim(),
                    referencePrice = referencePrice.trim(),
                    colorName = colorName,
                    colorHex = colorHex,
                    customRomMemo = if (isEarphones || isSmartwatch || isPc) "" else customRomMemo.trim(),
                    returnDueDate = returnDueDate.trim(),
                    freeMemo = freeMemo.trim(),
                    needsVerification = needsVerification,
                    isArchived = initialDevice?.isArchived ?: false,
                    imagePath = imagePath,
                    isAiDraft = isAiDraft,
                    detailStyleOverride = initialDevice?.detailStyleOverride ?: "",
                    categorySpecsJson = encodedCategorySpecs,
                ),
            )
        }
    }

    val runAiAutoFill: (String?, String?) -> Unit = { overrideQuery, overrideVariant ->
        val query = (overrideQuery ?: aiSearchQuery.ifBlank { name }).trim()
        val variantHint = (overrideVariant ?: aiVariantHint).trim()
        if (!aiEnabled) {
            // AI disabled globally
        } else if (!hasGeminiApiKey) {
            onOpenSettings()
        } else if (query.isNotEmpty() && !isFetchingAi) {
            val token = activeAiToken + 1L
            activeAiToken = token
            isFetchingAi = true
            aiSucceededRecently = false
            aiPcCandidates = emptyList()
            aiStageText = "スペックを取得しています…"
            aiFeedbackText = null
            aiFeedbackIsError = false
            val existingConstraints = if (category == DeviceCategory.PC && aiFillMode == EditorAiFillMode.BLANKS_ONLY) {
                GeminiSpecService.buildExistingPcConstraints(pcSpecs, modelNumber)
            } else {
                ""
            }
            onFetchAiSpecDraft(
                query,
                category,
                variantHint,
                existingConstraints,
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
                        if (draft.name.isNotBlank() && (overwrite || name.isBlank() || startInAiMode)) {
                            name = draft.name.trim()
                            aiSearchQuery = draft.name.trim()
                        }
                        manufacturer = pick(manufacturer, draft.manufacturer)
                        referencePrice = pick(referencePrice, draft.referencePrice)

                        if (category == DeviceCategory.EARPHONES || draft.category == DeviceCategory.EARPHONES) {
                            if (draft.category == DeviceCategory.EARPHONES && startInAiMode) {
                                category = DeviceCategory.EARPHONES
                            }
                            draft.audioSpecs?.let { incomingAudio ->
                                audioSpecs = audioSpecs.mergeWith(incomingAudio, overwriteAll = overwrite)
                            }
                            waterResistance = pick(
                                waterResistance,
                                draft.waterResistance.ifBlank { draft.audioSpecs?.waterResistance.orEmpty() },
                            )
                            weight = pick(
                                weight,
                                draft.weight.ifBlank { draft.audioSpecs?.formatCompactWeightLabel().orEmpty() },
                            )
                        } else if (category == DeviceCategory.SMARTWATCH || draft.category == DeviceCategory.SMARTWATCH) {
                            if (draft.category == DeviceCategory.SMARTWATCH && startInAiMode) {
                                category = DeviceCategory.SMARTWATCH
                            }
                            draft.watchSpecs?.let { incomingWatch ->
                                watchSpecs = watchSpecs.mergeWith(incomingWatch, overwriteAll = overwrite)
                            }
                            osRom = pick(osRom, draft.osRom.ifBlank { draft.watchSpecs?.watchOsLabel.orEmpty() })
                            displaySpec = pick(displaySpec, draft.displaySpec.ifBlank { draft.watchSpecs?.formatDisplaySummary().orEmpty() })
                            battery = pick(battery, draft.battery.ifBlank { draft.watchSpecs?.formatCompactBatteryLabel().orEmpty() })
                            charging = pick(charging, draft.charging.ifBlank { draft.watchSpecs?.formatChargingSummary().orEmpty() })
                            waterResistance = pick(
                                waterResistance,
                                draft.waterResistance.ifBlank { draft.watchSpecs?.waterDurability.orEmpty() },
                            )
                            weight = pick(
                                weight,
                                draft.weight.ifBlank { draft.watchSpecs?.formatCompactWeightLabel().orEmpty() },
                            )
                        } else if (category == DeviceCategory.PC || draft.category == DeviceCategory.PC) {
                            if (draft.category == DeviceCategory.PC && startInAiMode) {
                                category = DeviceCategory.PC
                            }
                            val mergedPc = draft.pcSpecs?.let { incomingPc ->
                                pcSpecs.mergeWith(incomingPc, overwriteAll = overwrite)
                            } ?: pcSpecs
                            pcSpecs = mergedPc
                            modelNumber = pick(modelNumber, mergedPc.skuModelNumber)
                            soc = pick(soc, draft.soc.ifBlank { mergedPc.formatCompactCpuLabel() })
                            memoryStorage = pick(memoryStorage, draft.memoryStorage.ifBlank { mergedPc.formatCompactMemoryStorage() })
                            displaySpec = pick(displaySpec, draft.displaySpec.ifBlank { mergedPc.formatDisplaySummary() })
                            osRom = pick(osRom, draft.osRom.ifBlank { mergedPc.osLabel })
                            battery = pick(battery, draft.battery.ifBlank { mergedPc.formatPowerOrBatterySummary() })
                            charging = pick(charging, draft.charging.ifBlank { mergedPc.chargingLabel })
                            weight = pick(weight, draft.weight.ifBlank { mergedPc.formatWeightSummary() })
                            speaker = pick(speaker, draft.speaker.ifBlank { mergedPc.speakerMicMemo })
                        } else {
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
                            showDetailedSpecs = true
                        }
                        if (draft.colorName.isNotBlank() && (overwrite || colorName.isBlank())) {
                            colorName = draft.colorName.trim()
                            colorHex = draft.colorHex
                        }
                        if (draft.summaryMemo.isNotBlank() && (overwrite || freeMemo.isBlank())) {
                            freeMemo = draft.summaryMemo.trim()
                        }
                        isAiDraft = true
                        aiFeedbackIsError = false
                        aiSucceededRecently = true
                        val hasCandidates = draft.needsDisambiguation && draft.candidates.isNotEmpty()
                        aiPcCandidates = if (hasCandidates) draft.candidates else emptyList()
                        aiFeedbackText = when {
                            !draft.fallbackNotice.isNullOrBlank() -> "スペックを反映しました（${draft.fallbackNotice}）"
                            draft.didFallbackToFlashLite -> "3.5 Flash-Lite でスペックを反映しました"
                            else -> "スペックを反映しました。必要に応じて調整して保存してください"
                        }
                        // Auto-collapse bar on clean fill unless PC candidate disambiguation is needed
                        if (!hasCandidates) {
                            aiBarExpanded = false
                        }
                        haptics.confirm()
                    }.onFailure { err ->
                        aiFeedbackIsError = true
                        aiSucceededRecently = false
                        aiFeedbackText = err.message ?: "AI自動入力に失敗しました"
                        haptics.reject()
                    }
                },
            )
        }
    }

    val openCurrentImageCutout: () -> Unit = {
        if (imagePath.isNotBlank() && !DeviceIllustrationPreset.isPresetUri(imagePath)) {
            scope.launch {
                DeviceImageProcessor.loadBitmapFromFile(imagePath)?.let { bmp ->
                    cutoutSourceBitmap = bmp
                }
            }
        }
    }

    val nextTextOptions = remember { KeyboardOptions(imeAction = ImeAction.Next) }
    val nextNumberOptions = remember {
        KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next)
    }

    ModalBottomSheet(
        onDismissRequest = requestClose,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = null,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .testTag("device_editor_sheet"),
        ) {
            // Sticky Expressive Header (Close + Title + Save)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ExpressiveTopBarIconButton(
                    icon = AppIcons.Close,
                    contentDescription = "閉じる",
                    onClick = requestClose,
                    modifier = Modifier.testTag("editor_close_button"),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when {
                            isEditing -> "端末情報を編集"
                            startInAiMode && aiEnabled -> "AIで端末を追加"
                            else -> "新規端末を追加"
                        },
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (isEditing && initialDevice != null) {
                        Text(
                            text = initialDevice.name,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Button(
                    onClick = performSave,
                    enabled = name.isNotBlank(),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.testTag("editor_save_button"),
                ) {
                    Text("保存")
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

            // Scrollable Expressive Body
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Compact collapsible AI spec fill bar at top (strictly 1 AI logo in entire editor)
                if (aiEnabled) {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = if (aiBarExpanded) {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        } else {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                        },
                        border = BorderStroke(
                            1.dp,
                            if (aiBarExpanded) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                            } else {
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                            },
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("editor_ai_bar"),
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        haptics.selectionTick()
                                        if (!aiBarExpanded && aiSearchQuery.isBlank() && name.isNotBlank()) {
                                            aiSearchQuery = name
                                        }
                                        aiBarExpanded = !aiBarExpanded
                                    }
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                                    .testTag("editor_ai_bar_toggle"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.size(34.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = AppIcons.GeminiSparkle,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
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
                                            text = "AIでスペック補完",
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        ExpressiveSuccessCheckBadge(
                                            visible = aiSucceededRecently && !aiBarExpanded,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                    Text(
                                        text = when {
                                            isFetchingAi -> aiStageText
                                            !aiFeedbackText.isNullOrBlank() && !aiFeedbackIsError -> aiFeedbackText!!
                                            !hasGeminiApiKey -> "設定でAPIキーを入力すると自動補完できます"
                                            else -> "機種名からスペックを自動入力・空欄補完"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (!aiFeedbackText.isNullOrBlank() && !aiFeedbackIsError) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Icon(
                                    imageVector = AppIcons.ExpandMore,
                                    contentDescription = if (aiBarExpanded) "折りたたむ" else "展開する",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .graphicsLayer { rotationZ = if (aiBarExpanded) 180f else 0f },
                                )
                            }

                            AnimatedVisibility(
                                visible = aiBarExpanded,
                                enter = fadeIn(motionScheme.defaultEffectsSpec()) +
                                    expandVertically(motionScheme.defaultSpatialSpec()),
                                exit = fadeOut(motionScheme.fastEffectsSpec()) +
                                    shrinkVertically(motionScheme.fastSpatialSpec()),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    if (!hasGeminiApiKey) {
                                        FilledTonalButton(
                                            onClick = onOpenSettings,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("editor_ai_open_settings"),
                                        ) {
                                            Icon(
                                                imageVector = AppIcons.Settings,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text("設定でAPIキーを入力")
                                        }
                                    } else {
                                        OutlinedTextField(
                                            value = aiSearchQuery,
                                            onValueChange = { aiSearchQuery = it },
                                            label = { Text("検索する機種名") },
                                            placeholder = {
                                                Text(
                                                    when {
                                                        isEarphones -> "例: AirPods Pro 2 / WF-1000XM5"
                                                        isSmartwatch -> "例: Apple Watch Series 10 / Garmin Fenix 8"
                                                        isPc -> "例: ThinkPad X1 Carbon Gen 12 / MacBook Air 13 M4"
                                                        else -> "例: Pixel 9 Pro / Galaxy S25"
                                                    },
                                                )
                                            },
                                            singleLine = true,
                                            enabled = !isFetchingAi,
                                            shape = RoundedCornerShape(14.dp),
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = AppIcons.Search,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            },
                                            trailingIcon = {
                                                if (aiSearchQuery.isNotEmpty() && !isFetchingAi) {
                                                    IconButton(onClick = { aiSearchQuery = "" }) {
                                                        Icon(
                                                            imageVector = AppIcons.Close,
                                                            contentDescription = "クリア",
                                                            modifier = Modifier.size(18.dp),
                                                        )
                                                    }
                                                }
                                            },
                                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                            keyboardActions = KeyboardActions(
                                                onSearch = { runAiAutoFill(null, null) },
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("editor_ai_query_input"),
                                        )

                                        if (isPc) {
                                            OutlinedTextField(
                                                value = aiVariantHint,
                                                onValueChange = { aiVariantHint = it },
                                                label = { Text("構成・型番ヒント（任意）") },
                                                placeholder = { Text("例: Core Ultra 7 / 32GB / 1TB") },
                                                singleLine = true,
                                                enabled = !isFetchingAi,
                                                shape = RoundedCornerShape(14.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("editor_ai_variant_hint"),
                                            )
                                        }

                                        ExpressiveConnectedButtonGroup(
                                            options = EditorAiFillMode.entries,
                                            selectedOption = aiFillMode,
                                            labelProvider = { it.label },
                                            onSelect = { aiFillMode = it },
                                            optionTestTag = { "editor_ai_mode_${it.name.lowercase()}" },
                                            compact = true,
                                        )

                                        if (isFetchingAi) {
                                            Surface(
                                                shape = RoundedCornerShape(16.dp),
                                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("editor_ai_aurora"),
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(12.dp),
                                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                    ) {
                                                        CircularWavyProgressIndicator(
                                                            modifier = Modifier.size(24.dp),
                                                        )
                                                        Text(
                                                            text = aiStageText,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = MaterialTheme.colorScheme.onSurface,
                                                            modifier = Modifier.weight(1f),
                                                        )
                                                        TextButton(
                                                            onClick = cancelAiAutoFill,
                                                            modifier = Modifier.testTag("editor_ai_cancel"),
                                                        ) {
                                                            Text("中止")
                                                        }
                                                    }
                                                    LinearWavyProgressIndicator(modifier = Modifier.fillMaxWidth())
                                                }
                                            }
                                        } else {
                                            Button(
                                                onClick = { runAiAutoFill(null, null) },
                                                enabled = aiSearchQuery.ifBlank { name }.isNotBlank(),
                                                shape = RoundedCornerShape(14.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(48.dp)
                                                    .testTag("editor_ai_fill_button"),
                                            ) {
                                                Icon(
                                                    imageVector = AppIcons.Search,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                                Spacer(Modifier.width(8.dp))
                                                Text("スペックを取得して反映", fontWeight = FontWeight.SemiBold)
                                            }
                                        }

                                        if (aiPcCandidates.isNotEmpty() && !isFetchingAi) {
                                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Text(
                                                    text = "構成候補から絞り込む",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    fontWeight = FontWeight.Bold,
                                                )
                                                aiPcCandidates.take(4).forEachIndexed { idx, candidate ->
                                                    Surface(
                                                        onClick = {
                                                            val nextHint = candidate.skuHint.ifBlank {
                                                                listOf(candidate.cpu, candidate.ramStorage, candidate.year)
                                                                    .filter { it.isNotBlank() }
                                                                    .joinToString(" / ")
                                                            }
                                                            aiSearchQuery = candidate.label
                                                            aiVariantHint = nextHint
                                                            runAiAutoFill(candidate.label, nextHint)
                                                        },
                                                        shape = RoundedCornerShape(12.dp),
                                                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .testTag("editor_ai_pc_candidate_$idx"),
                                                    ) {
                                                        Column(
                                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                            verticalArrangement = Arrangement.spacedBy(2.dp),
                                                        ) {
                                                            Text(
                                                                text = candidate.label,
                                                                style = MaterialTheme.typography.labelLarge,
                                                                fontWeight = FontWeight.SemiBold,
                                                            )
                                                            val sub = listOf(candidate.cpu, candidate.ramStorage, candidate.year)
                                                                .filter { it.isNotBlank() }
                                                                .joinToString(" · ")
                                                            if (sub.isNotBlank()) {
                                                                Text(
                                                                    text = sub,
                                                                    style = MaterialTheme.typography.bodySmall,
                                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis,
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        if (aiFeedbackIsError && !aiFeedbackText.isNullOrBlank() && !isFetchingAi) {
                                            val formatted = remember(aiFeedbackText) {
                                                AiErrorFormatter.format(aiFeedbackText.orEmpty())
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(14.dp),
                                                color = MaterialTheme.colorScheme.errorContainer,
                                                modifier = Modifier.fillMaxWidth(),
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(12.dp),
                                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                                ) {
                                                    Text(
                                                        text = formatted.title,
                                                        style = MaterialTheme.typography.labelLarge,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                                    )
                                                    Text(
                                                        text = formatted.cause,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.9f),
                                                    )
                                                    if (formatted.suggestOpenAiSettings) {
                                                        TextButton(onClick = onOpenSettings) {
                                                            Text(
                                                                text = "AI設定を開く",
                                                                color = MaterialTheme.colorScheme.onErrorContainer,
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
                }

                // Top Visual Preview & Photo / Vector Illustration Picker
                EditorArtworkHeroCard(
                    imagePath = imagePath,
                    category = category,
                    colorHex = colorHex,
                    onPickPhoto = {
                        haptics.selectionTick()
                        showImagePicker = true
                    },
                    onOpenIllustrationBuilder = {
                        haptics.selectionTick()
                        showIllustrationBuilder = true
                    },
                    onCutoutCurrentPhoto = {
                        haptics.selectionTick()
                        openCurrentImageCutout()
                    },
                    onClearArtwork = {
                        haptics.reject()
                        imagePath = ""
                    },
                )

                // Directly above 基本情報:
                // - Phone/Tablet 2-way M3E toggle when editing Smartphone or Tablet (preserves common fields)
                // - Clean tonal category badge when editing Earphones, Smartwatch, or PC
                if (isMobileCategory) {
                    ExpressiveConnectedButtonGroup(
                        options = listOf(DeviceCategory.SMARTPHONE, DeviceCategory.TABLET),
                        selectedOption = category,
                        labelProvider = { it.label },
                        onSelect = { nextCat ->
                            if (category != nextCat) {
                                haptics.selectionTick()
                                category = nextCat
                                val parsed = DeviceIllustrationPreset.parse(imagePath)
                                if (parsed != null && !parsed.isAudioPreset && !parsed.isWatchPreset) {
                                    imagePath = parsed.copy(
                                        deviceType = if (nextCat == DeviceCategory.TABLET) {
                                            IllustrationDeviceType.TABLET
                                        } else {
                                            IllustrationDeviceType.SMARTPHONE
                                        },
                                        orientation = if (nextCat == DeviceCategory.TABLET) {
                                            IllustrationOrientation.LANDSCAPE
                                        } else {
                                            IllustrationOrientation.PORTRAIT
                                        },
                                    ).toUriString()
                                }
                            }
                        },
                        optionTestTag = { "editor_mobile_type_${it.name.lowercase()}" },
                        compact = false,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("editor_mobile_type_toggle"),
                    )
                } else {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("editor_category_header_badge"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = deviceCategoryIcon(category),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = "${category.label}として登録・編集",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                    }
                }

                // Section 1: Simplified 基本情報 (Name, Manufacturer, Ownership Status)
                EditorSectionCard(
                    title = "基本情報",
                    subtitle = "機種名・メーカー・所有ステータス",
                    icon = deviceCategoryIcon(category),
                    iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                ) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = {
                            nameTouched = true
                            name = it
                            if (!aiBarExpanded) aiSearchQuery = it
                        },
                        label = { Text("端末名（必須）") },
                        placeholder = {
                            Text(
                                when {
                                    isEarphones -> "例: AirPods Pro 2 / WF-1000XM5"
                                    isSmartwatch -> "例: Apple Watch Series 10 / Garmin Fenix 8"
                                    isPc -> "例: ThinkPad X1 Carbon Gen 12 / MacBook Air 13 M4"
                                    else -> "例: Pixel 9 Pro / Galaxy S25"
                                },
                            )
                        },
                        isError = nameTouched && name.isBlank(),
                        supportingText = if (nameTouched && name.isBlank()) {
                            { Text("端末名を入力すると保存できます") }
                        } else {
                            null
                        },
                        trailingIcon = {
                            if (name.isNotEmpty()) {
                                IconButton(
                                    onClick = {
                                        nameTouched = true
                                        name = ""
                                    },
                                    modifier = Modifier.testTag("editor_name_clear"),
                                ) {
                                    Icon(
                                        imageVector = AppIcons.Close,
                                        contentDescription = "端末名をクリア",
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        keyboardOptions = nextTextOptions,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("editor_name_input"),
                    )

                    if (isAiDraft) {
                        NeuralAiDraftChip(
                            label = "AI下書き · タップで確定",
                            onClick = { isAiDraft = false },
                        )
                    }

                    // Manufacturer with quick suggestions
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(
                            value = manufacturer,
                            onValueChange = { manufacturer = it },
                            label = { Text("メーカー") },
                            placeholder = {
                                Text(
                                    when {
                                        isEarphones -> "例: Sony / Apple / Sennheiser"
                                        isSmartwatch -> "例: Apple / Garmin / Samsung"
                                        isPc -> "例: Lenovo / Apple / ASUS / GMKtec"
                                        else -> "例: Google / Xiaomi / Samsung"
                                    },
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            keyboardOptions = nextTextOptions,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("editor_manufacturer_input"),
                        )
                        val manufacturerPresets = remember(category) {
                            when (category) {
                                DeviceCategory.EARPHONES -> listOf("Apple", "Sony", "Sennheiser", "BOSE", "Technics")
                                DeviceCategory.SMARTWATCH -> listOf("Apple", "Garmin", "Google", "Samsung", "Xiaomi")
                                DeviceCategory.PC -> listOf("Apple", "Lenovo", "ASUS", "Dell", "HP", "GMKtec")
                                else -> listOf("Google", "Xiaomi", "Samsung", "Apple", "OPPO", "Sony")
                            }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(manufacturerPresets) { preset ->
                                ExpressiveFilterChip(
                                    selected = manufacturer.equals(preset, ignoreCase = true),
                                    onClick = {
                                        manufacturer = if (manufacturer.equals(preset, ignoreCase = true)) "" else preset
                                    },
                                    label = preset,
                                )
                            }
                        }
                    }

                    // Ownership status selector
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "所有ステータス",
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

                    // Animated disposal sub-card for PAST devices
                    AnimatedVisibility(
                        visible = ownershipStatus == DeviceOwnershipStatus.PAST,
                        enter = fadeIn(motionScheme.defaultEffectsSpec()) +
                            expandVertically(motionScheme.defaultSpatialSpec()),
                        exit = fadeOut(motionScheme.fastEffectsSpec()) +
                            shrinkVertically(motionScheme.fastSpatialSpec()),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = "手放した記録（任意）",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    DisposalMethod.entries.forEach { method ->
                                        val selected = disposalMethod == method
                                        ExpressiveFilterChip(
                                            selected = selected,
                                            onClick = { disposalMethod = if (selected) null else method },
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
                                        keyboardOptions = nextTextOptions,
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
                                        keyboardOptions = nextTextOptions,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("editor_sale_price_input"),
                                    )
                                }
                            }
                        }
                    }
                }

                // Section 1B: Collapsible その他の基本情報 (Model number, Role, Color Swatch)
                val extraBasicSummary = remember(colorName, role, modelNumber) {
                    listOfNotNull(
                        "カラー: $colorName",
                        role.trim().takeIf { it.isNotBlank() }?.let { "役割: $it" },
                        modelNumber.trim().takeIf { it.isNotBlank() }?.let { "型番: $it" },
                    ).joinToString(" · ")
                }
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("editor_extra_basic_section"),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    haptics.selectionTick()
                                    showExtraBasicInfo = !showExtraBasicInfo
                                }
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                                .testTag("editor_extra_basic_toggle"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                modifier = Modifier.size(36.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = AppIcons.Tune,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = "その他の基本情報",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = extraBasicSummary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Icon(
                                imageVector = AppIcons.ExpandMore,
                                contentDescription = if (showExtraBasicInfo) "折りたたむ" else "展開する",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .size(20.dp)
                                    .graphicsLayer { rotationZ = if (showExtraBasicInfo) 180f else 0f },
                            )
                        }

                        AnimatedVisibility(
                            visible = showExtraBasicInfo,
                            enter = fadeIn(motionScheme.defaultEffectsSpec()) +
                                expandVertically(motionScheme.defaultSpatialSpec()),
                            exit = fadeOut(motionScheme.fastEffectsSpec()) +
                                shrinkVertically(motionScheme.fastSpatialSpec()),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                OutlinedTextField(
                                    value = modelNumber,
                                    onValueChange = { modelNumber = it },
                                    label = { Text("型番 / コードネーム") },
                                    placeholder = {
                                        Text(
                                            when {
                                                isEarphones -> "例: YY2963"
                                                isSmartwatch -> "例: MWWP3J/A"
                                                isPc -> "例: 21KC003LJP"
                                                else -> "例: A3102"
                                            },
                                        )
                                    },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    keyboardOptions = nextTextOptions,
                                    modifier = Modifier.fillMaxWidth(),
                                )

                                // Role with quick suggestions
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedTextField(
                                        value = role,
                                        onValueChange = { role = it },
                                        label = { Text("役割・用途") },
                                        placeholder = {
                                            Text(
                                                when {
                                                    isEarphones -> "例: 通勤用 / 自宅リスニング"
                                                    isSmartwatch -> "例: 普段使い / ランニング・睡眠計測"
                                                    isPc -> "例: 仕事・開発 / ゲーム・動画編集 / 自宅サーバー"
                                                    else -> "例: メイン / サブ・検証"
                                                },
                                            )
                                        },
                                        singleLine = true,
                                        shape = RoundedCornerShape(14.dp),
                                        keyboardOptions = nextTextOptions,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        val rolePresets = when {
                                            isEarphones -> QuickAudioRoleSuggestions
                                            isSmartwatch -> QuickWatchRoleSuggestions
                                            isPc -> QuickPcRoleSuggestions
                                            else -> QuickRoleSuggestions
                                        }
                                        rolePresets.forEach { presetRole ->
                                            FilterChip(
                                                selected = role.trim() == presetRole,
                                                onClick = {
                                                    haptics.selectionTick()
                                                    role = if (role.trim() == presetRole) "" else presetRole
                                                },
                                                label = { Text(presetRole) },
                                            )
                                        }
                                    }
                                }

                                // Representative color swatch picker
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = "代表カラー: $colorName",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        items(
                                            items = DefaultDeviceColorSwatches,
                                            key = { it.name },
                                            contentType = { "color_swatch" },
                                        ) { swatch ->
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
                                }
                            }
                        }
                    }
                }

                // Section 2: 購入・運用情報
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

                EditorSectionCard(
                    title = "購入・運用情報",
                    subtitle = "実質コスト試算・返却予定・充電管理",
                    icon = AppIcons.Payments,
                    iconContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    iconTint = MaterialTheme.colorScheme.onTertiaryContainer,
                ) {
                    val leadingFieldShape = RoundedCornerShape(
                        topStart = 18.dp,
                        bottomStart = 18.dp,
                        topEnd = 6.dp,
                        bottomEnd = 6.dp,
                    )
                    val trailingFieldShape = RoundedCornerShape(
                        topStart = 6.dp,
                        bottomStart = 6.dp,
                        topEnd = 18.dp,
                        bottomEnd = 18.dp,
                    )
                    var showUsageMonthsWheel by remember { mutableStateOf(false) }
                    val usageMonthOptions = remember {
                        UsageMonthsPickerHelper.buildOptions()
                    }
                    val parsedMonthsIndex = UsageMonthsPickerHelper.parseIndex(usageMonthsText)

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        OutlinedTextField(
                            value = purchasePriceText,
                            onValueChange = { purchasePriceText = it },
                            label = { Text("購入価格（円）") },
                            placeholder = { Text("例: 100000") },
                            shape = leadingFieldShape,
                            keyboardOptions = nextNumberOptions,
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
                            shape = trailingFieldShape,
                            keyboardOptions = nextNumberOptions,
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("editor_resale_price_input"),
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        OutlinedTextField(
                            value = purchaseDate,
                            onValueChange = { purchaseDate = it },
                            label = { Text("購入時期") },
                            placeholder = { Text("例: YYYY-MM") },
                            shape = leadingFieldShape,
                            keyboardOptions = nextTextOptions,
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("editor_purchase_date_input"),
                        )
                        OutlinedTextField(
                            value = usageMonthsText,
                            onValueChange = { usageMonthsText = it },
                            label = { Text("使用月数") },
                            placeholder = {
                                Text(
                                    if (estimatedMonthsPreview != null) {
                                        "自動: ${estimatedMonthsPreview}か月"
                                    } else {
                                        "例: 12"
                                    },
                                )
                            },
                            shape = trailingFieldShape,
                            keyboardOptions = nextNumberOptions,
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("editor_usage_months_input"),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "使用月数をホイールで選択",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        ExpressiveFilterChip(
                            selected = showUsageMonthsWheel,
                            onClick = { showUsageMonthsWheel = !showUsageMonthsWheel },
                            label = if (showUsageMonthsWheel) "閉じる" else "ホイールで選ぶ",
                            modifier = Modifier.testTag("editor_usage_months_wheel_toggle"),
                        )
                    }

                    AnimatedVisibility(visible = showUsageMonthsWheel) {
                        ExpressiveScrollField(
                            label = "使用月数",
                            options = usageMonthOptions,
                            selectedIndex = parsedMonthsIndex,
                            onSelectedIndexChange = { nextIdx ->
                                usageMonthsText = UsageMonthsPickerHelper.indexToText(nextIdx)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("editor_usage_months_scroll_field"),
                        )
                    }

                    if (costPreview != null) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("editor_cost_preview"),
                        ) {
                            Text(
                                text = "実質総額 ${EffectiveCostCalculator.formatYen(costPreview.netTotalYen)} · 月額目安 ${EffectiveCostCalculator.formatYen(costPreview.monthlyCostYen)}/月（${costPreview.usageMonths}か月）",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFeatureSettings = "tnum",
                                ),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = returnDueDate,
                            onValueChange = { returnDueDate = it },
                            label = { Text("返却予定日") },
                            placeholder = { Text("YYYY-MM-DD") },
                            keyboardOptions = nextTextOptions,
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        if (!isEarphones) {
                            OutlinedTextField(
                                value = chargingLimitMemo,
                                onValueChange = { chargingLimitMemo = it },
                                label = { Text("充電上限メモ") },
                                placeholder = { Text("例: 80%上限") },
                                keyboardOptions = nextTextOptions,
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                // Section 3: カテゴリ別スペック（スマホ/タブレット ↔ イヤホン ↔ スマートウォッチ ↔ パソコン）
                AnimatedContent(
                    targetState = when (category) {
                        DeviceCategory.EARPHONES -> DeviceCategory.EARPHONES
                        DeviceCategory.SMARTWATCH -> DeviceCategory.SMARTWATCH
                        DeviceCategory.PC -> DeviceCategory.PC
                        else -> DeviceCategory.SMARTPHONE
                    },
                    transitionSpec = {
                        fadeIn(motionScheme.defaultEffectsSpec()) togetherWith
                            fadeOut(motionScheme.fastEffectsSpec())
                    },
                    label = "editor_category_specs_switch",
                ) { specMode ->
                    when (specMode) {
                        DeviceCategory.EARPHONES -> {
                            DeviceEditorAudioSections(
                                audioSpecs = audioSpecs,
                                referencePrice = referencePrice,
                                onAudioSpecsChange = { audioSpecs = it },
                                onReferencePriceChange = { referencePrice = it },
                                nextTextOptions = nextTextOptions,
                            )
                        }
                        DeviceCategory.SMARTWATCH -> {
                            DeviceEditorWatchSections(
                                watchSpecs = watchSpecs,
                                referencePrice = referencePrice,
                                onWatchSpecsChange = { watchSpecs = it },
                                onReferencePriceChange = { referencePrice = it },
                                nextTextOptions = nextTextOptions,
                            )
                        }
                        DeviceCategory.PC -> {
                            DeviceEditorPcSections(
                                pcSpecs = pcSpecs,
                                referencePrice = referencePrice,
                                onPcSpecsChange = { pcSpecs = it },
                                onReferencePriceChange = { referencePrice = it },
                                nextTextOptions = nextTextOptions,
                            )
                        }
                        else -> {
                            EditorSectionCard(
                            title = "スペック",
                            subtitle = "不明な項目は空欄のまま保存できます",
                            badgeText = "$filledSpecCount / 14",
                            icon = AppIcons.Memory,
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = osRom,
                                    onValueChange = { osRom = it },
                                    label = { Text("OS / ROM") },
                                    singleLine = true,
                                    keyboardOptions = nextTextOptions,
                                    modifier = Modifier.weight(1f),
                                )
                                OutlinedTextField(
                                    value = memoryStorage,
                                    onValueChange = { memoryStorage = it },
                                    label = { Text("メモリ / 容量") },
                                    singleLine = true,
                                    keyboardOptions = nextTextOptions,
                                    modifier = Modifier.weight(1f),
                                )
                            }

                            OutlinedTextField(
                                value = soc,
                                onValueChange = { soc = it },
                                label = { Text("SoC / チップ") },
                                placeholder = { Text("例: Snapdragon / Tensor / Apple A18") },
                                singleLine = true,
                                keyboardOptions = nextTextOptions,
                                modifier = Modifier.fillMaxWidth(),
                            )

                            OutlinedTextField(
                                value = displaySpec,
                                onValueChange = { displaySpec = it },
                                label = { Text("画面") },
                                placeholder = { Text("例: 6.7型 120Hz OLED") },
                                singleLine = true,
                                keyboardOptions = nextTextOptions,
                                modifier = Modifier.fillMaxWidth(),
                            )

                            // Collapsible toggle for remaining 10 detailed spec fields
                            Surface(
                                onClick = {
                                    haptics.selectionTick()
                                    showDetailedSpecs = !showDetailedSpecs
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("editor_toggle_detailed_specs"),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = if (showDetailedSpecs) "詳細スペックを折りたたむ" else "詳細スペックを入力（カメラ・電池・SIM 等）",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    Icon(
                                        imageVector = AppIcons.ExpandMore,
                                        contentDescription = if (showDetailedSpecs) "折りたたむ" else "展開する",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier
                                            .size(20.dp)
                                            .then(
                                                if (showDetailedSpecs) {
                                                    Modifier.graphicsLayer { rotationZ = 180f }
                                                } else {
                                                    Modifier
                                                },
                                            ),
                                    )
                                }
                            }

                            AnimatedVisibility(
                                visible = showDetailedSpecs,
                                enter = fadeIn() + expandVertically(),
                                exit = fadeOut() + shrinkVertically(),
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        OutlinedTextField(
                                            value = battery,
                                            onValueChange = { battery = it },
                                            label = { Text("バッテリー") },
                                            singleLine = true,
                                            keyboardOptions = nextTextOptions,
                                            modifier = Modifier.weight(1f),
                                        )
                                        OutlinedTextField(
                                            value = charging,
                                            onValueChange = { charging = it },
                                            label = { Text("充電") },
                                            singleLine = true,
                                            keyboardOptions = nextTextOptions,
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
                                            keyboardOptions = nextTextOptions,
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
                                            keyboardOptions = nextTextOptions,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("editor_camera_front_input"),
                                        )
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        OutlinedTextField(
                                            value = weight,
                                            onValueChange = { weight = it },
                                            label = { Text("重さ") },
                                            singleLine = true,
                                            keyboardOptions = nextTextOptions,
                                            modifier = Modifier.weight(1f),
                                        )
                                        OutlinedTextField(
                                            value = felicaSupport,
                                            onValueChange = { felicaSupport = it },
                                            label = { Text("FeliCa") },
                                            placeholder = { Text("対応 / 非対応") },
                                            singleLine = true,
                                            keyboardOptions = nextTextOptions,
                                            modifier = Modifier.weight(1f),
                                        )
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        OutlinedTextField(
                                            value = speaker,
                                            onValueChange = { speaker = it },
                                            label = { Text("スピーカー") },
                                            singleLine = true,
                                            keyboardOptions = nextTextOptions,
                                            modifier = Modifier.weight(1f),
                                        )
                                        OutlinedTextField(
                                            value = waterResistance,
                                            onValueChange = { waterResistance = it },
                                            label = { Text("防水・防塵") },
                                            singleLine = true,
                                            keyboardOptions = nextTextOptions,
                                            modifier = Modifier.weight(1f),
                                        )
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        OutlinedTextField(
                                            value = simInfo,
                                            onValueChange = { simInfo = it },
                                            label = { Text("SIM / eSIM") },
                                            placeholder = { Text("nanoSIM + eSIM") },
                                            singleLine = true,
                                            keyboardOptions = nextTextOptions,
                                            modifier = Modifier.weight(1f),
                                        )
                                        OutlinedTextField(
                                            value = referencePrice,
                                            onValueChange = { referencePrice = it },
                                            label = { Text("参考価格") },
                                            placeholder = { Text("例: 99,800円") },
                                            singleLine = true,
                                            keyboardOptions = nextTextOptions,
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                }

                // Section 4: メモ・タグ
                EditorSectionCard(
                    title = "メモ・タグ",
                    subtitle = when {
                        isEarphones -> "音質印象・自由メモ・要確認マーク"
                        isSmartwatch -> "装着感・文字盤・自由メモ・要確認マーク"
                        isPc -> "運用メモ・換装記録・自由メモ・要確認マーク"
                        else -> "カスタムROM・自由メモ・要確認マーク"
                    },
                    icon = AppIcons.Edit,
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        val tagPresets = when {
                            isEarphones -> QuickAudioFeatureTags
                            isSmartwatch -> QuickWatchFeatureTags
                            isPc -> QuickPcFeatureTags
                            else -> QuickFeatureTags
                        }
                        tagPresets.forEach { tag ->
                            val active = freeMemo.contains(tag)
                            FilterChip(
                                selected = active,
                                onClick = {
                                    haptics.selectionTick()
                                    freeMemo = if (active) {
                                        freeMemo.replace(tag, "").replace("  ", " ").trim()
                                    } else {
                                        if (freeMemo.isBlank()) tag else "${freeMemo.trim()} $tag"
                                    }
                                },
                                label = { Text(tag) },
                            )
                        }
                    }

                    if (isMobileCategory) {
                        OutlinedTextField(
                            value = customRomMemo,
                            onValueChange = { customRomMemo = it },
                            label = { Text("カスタムROM / root / リカバリメモ") },
                            minLines = 2,
                            maxLines = 4,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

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
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "要確認マーク",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                            )
                            Text(
                                text = "未確定のスペックや確認事項がある場合に目印を表示",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        ExpressiveSwitch(
                            checked = needsVerification,
                            onCheckedChange = { needsVerification = it },
                        )
                    }
                }

                // Bluetooth Companion link card (Earphones & Smartwatches ONLY)
                if (category == DeviceCategory.EARPHONES || category == DeviceCategory.SMARTWATCH) {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("editor_bluetooth_link_card"),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = AppIcons.Bluetooth,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = "Bluetooth 接続ログ・電池残量連携",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            if (isEditing && initialDevice != null) {
                                if (companionLink != null) {
                                    CompanionStatusPill(
                                        link = companionLink,
                                        showConnectionCount = true,
                                    )
                                } else {
                                    Text(
                                        text = "ペアリング済みのイヤホン・スマートウォッチを紐づけると、接続回数・最終使用日・電池残量（対応機器のみ）を端末内に記録します。",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                FilledTonalButton(
                                    onClick = {
                                        haptics.selectionTick()
                                        showBluetoothLinkSheet = true
                                    },
                                    modifier = Modifier.testTag("editor_bluetooth_link_button"),
                                ) {
                                    Icon(
                                        imageVector = AppIcons.Bluetooth,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        if (companionLink != null) {
                                            "Bluetooth 連携を変更・解除"
                                        } else {
                                            "Bluetooth 機器を紐づける"
                                        },
                                    )
                                }
                            } else {
                                Text(
                                    text = "端末を保存すると、詳細画面または編集画面からペアリング済みの Bluetooth 機器を紐づけられます。",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                // Edit-mode management actions (Duplicate / Delete)
                if (isEditing && initialDevice != null && (onDuplicate != null || onDelete != null)) {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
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
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showDiscardConfirm) {
        AlertDialog(
            onDismissRequest = continueEditing,
            title = { Text("編集内容を破棄しますか？") },
            text = { Text("保存されていない変更は失われます。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        haptics.reject()
                        confirmAndDismiss()
                    },
                    modifier = Modifier.testTag("editor_confirm_discard_button"),
                ) {
                    Text("破棄する", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = continueEditing,
                    modifier = Modifier.testTag("editor_continue_editing_button"),
                ) {
                    Text("編集を続ける")
                }
            },
        )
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
        val isPreset = DeviceIllustrationPreset.isPresetUri(imagePath)
        DeviceImagePickerSheet(
            hasCurrentImage = imagePath.isNotBlank(),
            onDismiss = { showImagePicker = false },
            onBitmapSelected = { bitmap ->
                showImagePicker = false
                cutoutSourceBitmap = bitmap
            },
            onEditCurrentCutout = if (imagePath.isNotBlank() && !isPreset) {
                {
                    showImagePicker = false
                    openCurrentImageCutout()
                }
            } else {
                null
            },
            onOpenIllustrationBuilder = {
                showImagePicker = false
                showIllustrationBuilder = true
            },
            isIllustrationPreset = isPreset,
            onRemoveImage = {
                showImagePicker = false
                imagePath = ""
            },
        )
    }

    if (showIllustrationBuilder) {
        val initialPreset = remember(imagePath, category, colorHex) {
            DeviceIllustrationPreset.parse(imagePath)
                ?: DeviceIllustrationPreset.defaultFor(
                    category = category,
                    colorHex = colorHex,
                )
        }
        DeviceIllustrationBuilderSheet(
            initialPreset = initialPreset,
            onDismiss = { showIllustrationBuilder = false },
            onApply = { preset ->
                showIllustrationBuilder = false
                imagePath = preset.toUriString()
            },
        )
    }

    if (showBluetoothLinkSheet && isEditing && initialDevice != null &&
        (category == DeviceCategory.EARPHONES || category == DeviceCategory.SMARTWATCH)
    ) {
        BluetoothLinkPickerSheet(
            deviceName = name.ifBlank { initialDevice.name },
            currentLink = companionLink,
            onLinkSelected = { mac, btName ->
                onLinkBluetoothDevice(initialDevice.id, mac, btName)
            },
            onUnlink = {
                onUnlinkBluetoothDevice(initialDevice.id)
            },
            onDismiss = { showBluetoothLinkSheet = false },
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
