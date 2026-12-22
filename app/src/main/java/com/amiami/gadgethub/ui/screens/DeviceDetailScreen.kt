package com.amiami.gadgethub.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SplitButtonDefaults
import androidx.compose.material3.SplitButtonLayout
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.animation.Crossfade
import androidx.compose.ui.unit.dp
import com.amiami.gadgethub.data.DeviceDetailStyle
import com.amiami.gadgethub.data.DeviceEntity
import com.amiami.gadgethub.data.DeviceOwnershipStatus
import com.amiami.gadgethub.ui.components.ColorOsHeroBackgroundSheet
import com.amiami.gadgethub.ui.components.DeviceArtwork
import com.amiami.gadgethub.ui.components.DeviceCardExportSheet
import com.amiami.gadgethub.ui.components.DeviceDetailStylePickerSheet
import com.amiami.gadgethub.ui.components.ExpressiveSectionLabel
import com.amiami.gadgethub.ui.components.ExpressiveTopBarIconButton
import com.amiami.gadgethub.ui.components.NeuralAiDraftChip
import com.amiami.gadgethub.ui.components.NeuralGlowButton
import com.amiami.gadgethub.ui.components.NeuralThinkingIndicator
import com.amiami.gadgethub.ui.components.segmentedItemShape
import com.amiami.gadgethub.ui.haptics.rememberAppHaptics
import com.amiami.gadgethub.data.PcSpecDisplayItem
import com.amiami.gadgethub.data.PcSpecIconKey
import com.amiami.gadgethub.data.WatchSpecDisplayItem
import com.amiami.gadgethub.data.WatchSpecIconKey
import com.amiami.gadgethub.ui.icons.AppIcons
import com.amiami.gadgethub.ui.icons.AudioIcons
import com.amiami.gadgethub.ui.icons.PcIcons
import com.amiami.gadgethub.ui.icons.WatchIcons
import com.amiami.gadgethub.ui.theme.JetBrainsMonoFontFamily
import com.amiami.gadgethub.util.DateUtils
import com.amiami.gadgethub.util.DeviceDetailSpecSplitter
import com.amiami.gadgethub.util.DeviceImageProcessor
import com.amiami.gadgethub.util.EffectiveCostCalculator
import com.amiami.gadgethub.util.EffectiveCostSummary
import kotlinx.coroutines.launch

internal data class DeviceDetailLayoutState(
    val device: DeviceEntity,
    val pureBlackDark: Boolean,
    val aiEnabled: Boolean,
    val hasGeminiApiKey: Boolean,
    val hasMissingSpecs: Boolean,
    val isAiCompleting: Boolean,
    val aiStatusMessage: String?,
    val costSummary: EffectiveCostSummary?,
    val bottomContentPadding: Dp,
    val colorOsHeroBgPath: String = "",
    val colorOsHeroBgScrimAlpha: Float = 0.34f,
)

internal data class DeviceDetailLayoutActions(
    val onBack: () -> Unit,
    val onEdit: () -> Unit,
    val onRequestDelete: () -> Unit,
    val onRequestStylePicker: () -> Unit,
    val onRequestStatusMenu: () -> Unit,
    val onSendToCompare: () -> Unit,
    val onDuplicate: () -> Unit,
    val onRequestImagePicker: () -> Unit,
    val onRequestCutout: () -> Unit,
    val onRequestExportImage: () -> Unit = {},
    val onRequestColorOsHeroBgPicker: () -> Unit = {},
    val onCompleteMissingSpecs: () -> Unit,
    val onCancelAiComplete: () -> Unit,
    val onConfirmAiDraft: () -> Unit,
    val onOpenSettings: () -> Unit,
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DeviceDetailScreen(
    device: DeviceEntity,
    defaultDetailStyle: DeviceDetailStyle = DeviceDetailStyle.STANDARD,
    pureBlackDark: Boolean = false,
    colorOsHeroBgPath: String = "",
    colorOsHeroBgScrimAlpha: Float = 0.34f,
    aiEnabled: Boolean = true,
    hasGeminiApiKey: Boolean = false,
    isAiCompleting: Boolean = false,
    aiStatusMessage: String? = null,
    bottomContentPadding: Dp = 32.dp,
    onBack: () -> Unit,
    onEditClick: (DeviceEntity) -> Unit,
    onDeleteConfirm: (DeviceEntity) -> Unit,
    onSendToCompare: (DeviceEntity) -> Unit,
    onDuplicateClick: (DeviceEntity) -> Unit,
    onChangeStatus: (DeviceEntity, DeviceOwnershipStatus) -> Unit = { _, _ -> },
    onUpdateDeviceImage: (DeviceEntity, String) -> Unit,
    onSelectStyleOverride: (DeviceEntity, DeviceDetailStyle?) -> Unit = { _, _ -> },
    onUpdateColorOsHeroBgPath: (String) -> Unit = {},
    onUpdateColorOsHeroBgScrimAlpha: (Float) -> Unit = {},
    onResetColorOsHeroBackground: () -> Unit = {},
    onCompleteMissingSpecs: (DeviceEntity) -> Unit = {},
    onCancelAiComplete: () -> Unit = {},
    onConfirmAiDraft: (DeviceEntity) -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onNotifyMessage: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var showDeleteDialog by remember { mutableStateOf(false) }
    var splitMenuExpanded by remember { mutableStateOf(false) }
    var showImagePicker by remember { mutableStateOf(false) }
    var showIllustrationBuilder by remember { mutableStateOf(false) }
    var showStylePicker by remember { mutableStateOf(false) }
    var showStatusPicker by remember { mutableStateOf(false) }
    var showColorOsHeroBgSheet by remember { mutableStateOf(false) }
    var showExportSheet by remember { mutableStateOf(false) }
    var cutoutSourceBitmap by remember { mutableStateOf<Bitmap?>(null) }
    val haptics = rememberAppHaptics()
    val scope = rememberCoroutineScope()
    val effectiveStyle = device.detailStyleOverrideEnum ?: defaultDetailStyle

    var wasCompleting by remember { mutableStateOf(false) }
    LaunchedEffect(isAiCompleting) {
        if (wasCompleting && !isAiCompleting) {
            haptics.confirm()
        }
        wasCompleting = isAiCompleting
    }

    val hasMissingSpecs = remember(device) {
        if (device.isEarphones) {
            val audio = device.audioSpecs
            audio.subtype.isBlank() ||
                audio.driverConfig.isBlank() ||
                (audio.bluetoothVersion.isBlank() && audio.wiredTerminal.isBlank()) ||
                audio.codecs.isEmpty() ||
                audio.ancType.isBlank() ||
                (audio.batteryUnitAncOn.isBlank() && audio.batteryUnitAncOff.isBlank() && audio.wiredTerminal.isBlank()) ||
                (audio.waterResistance.isBlank() && device.waterResistance.isBlank()) ||
                (audio.weightUnitGrams.isBlank() && device.weight.isBlank())
        } else if (device.isSmartwatch) {
            val watch = device.watchSpecs
            (watch.watchOs.isBlank() && device.osRom.isBlank()) ||
                (watch.displaySizeInch.isBlank() && watch.panelType.isBlank() && device.displaySpec.isBlank()) ||
                (watch.batteryTypical.isBlank() && device.battery.isBlank()) ||
                watch.gpsType.isBlank() ||
                watch.nfcPayment.isBlank() ||
                (watch.waterDurability.isBlank() && device.waterResistance.isBlank()) ||
                (watch.weightBodyGrams.isBlank() && watch.weightWithBandGrams.isBlank() && device.weight.isBlank())
        } else if (device.isPc) {
            val pc = device.pcSpecs
            (pc.cpuModel.isBlank() && device.soc.isBlank()) ||
                (pc.memoryCapacityGb.isBlank() && device.memoryStorage.isBlank()) ||
                pc.storageSummary.isBlank() ||
                (pc.osType.isBlank() && device.osRom.isBlank()) ||
                pc.gpuModel.isBlank() ||
                pc.wifiStandard.isBlank() ||
                (pc.weightLabel.isBlank() && device.weight.isBlank())
        } else {
            listOf(
                device.osRom,
                device.displaySpec,
                device.soc,
                device.memoryStorage,
                device.battery,
                device.charging,
                device.weight,
                device.simInfo,
                device.felicaSupport,
                device.speaker,
                device.waterResistance,
                device.cameraRear,
                device.referencePrice,
            ).any { raw ->
                val t = raw.trim()
                t.isEmpty() || t == "未確認" || t == "要確認" || t.startsWith("要確認")
            }
        }
    }

    val openCutoutForCurrentImage: () -> Unit = {
        if (device.hasLocalPhotoImage) {
            scope.launch {
                val bmp = DeviceImageProcessor.loadBitmapFromFile(device.imagePath)
                if (bmp != null) {
                    cutoutSourceBitmap = bmp
                }
            }
        }
    }

    BackHandler(onBack = onBack)

    val costSummary = remember(device) {
        EffectiveCostCalculator.calculate(device)
    }

    val subtitleLine = remember(device) {
        listOfNotNull(
            device.statusEnum.label,
            when {
                device.isEarphones -> device.audioSpecs.formatHeroHeadline().takeIf { it.isNotBlank() }
                device.isSmartwatch -> device.watchSpecs.formatHeroHeadline(device.osRom).takeIf { it.isNotBlank() }
                device.isPc -> device.pcSpecs.formatHeroHeadline(device.osRom).takeIf { it.isNotBlank() }
                else -> null
            },
            device.role.takeIf { it.isNotBlank() },
            device.colorName.takeIf { it.isNotBlank() },
            device.modelNumber.takeIf { it.isNotBlank() && it != "要確認" && it != "プリセット候補" },
        ).joinToString(" · ")
    }

    val layoutState = DeviceDetailLayoutState(
        device = device,
        pureBlackDark = pureBlackDark,
        aiEnabled = aiEnabled,
        hasGeminiApiKey = hasGeminiApiKey,
        hasMissingSpecs = hasMissingSpecs,
        isAiCompleting = isAiCompleting,
        aiStatusMessage = aiStatusMessage,
        costSummary = costSummary,
        bottomContentPadding = bottomContentPadding,
        colorOsHeroBgPath = colorOsHeroBgPath,
        colorOsHeroBgScrimAlpha = colorOsHeroBgScrimAlpha,
    )
    val layoutActions = DeviceDetailLayoutActions(
        onBack = onBack,
        onEdit = { onEditClick(device) },
        onRequestDelete = { showDeleteDialog = true },
        onRequestStylePicker = { showStylePicker = true },
        onRequestStatusMenu = { showStatusPicker = true },
        onSendToCompare = { onSendToCompare(device) },
        onDuplicate = { onDuplicateClick(device) },
        onRequestImagePicker = { showImagePicker = true },
        onRequestCutout = openCutoutForCurrentImage,
        onRequestExportImage = { showExportSheet = true },
        onRequestColorOsHeroBgPicker = {
            if (effectiveStyle == DeviceDetailStyle.COLOR_OS_17) {
                showColorOsHeroBgSheet = true
            }
        },
        onCompleteMissingSpecs = { onCompleteMissingSpecs(device) },
        onCancelAiComplete = onCancelAiComplete,
        onConfirmAiDraft = { onConfirmAiDraft(device) },
        onOpenSettings = onOpenSettings,
    )

    Crossfade(
        targetState = effectiveStyle,
        label = "device_detail_style_transition",
        modifier = modifier.fillMaxSize(),
    ) { style ->
        when (style) {
            DeviceDetailStyle.NOTHING_OS -> {
                DeviceDetailNothingOsLayout(
                    state = layoutState,
                    actions = layoutActions,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            DeviceDetailStyle.COLOR_OS_17 -> {
                DeviceDetailColorOsLayout(
                    state = layoutState,
                    actions = layoutActions,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            DeviceDetailStyle.HYPER_OS -> {
                DeviceDetailHyperOsLayout(
                    state = layoutState,
                    actions = layoutActions,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            DeviceDetailStyle.STANDARD -> {
    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .testTag("detail_layout_standard"),
        contentWindowInsets = WindowInsets.statusBars,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                navigationIcon = {
                    ExpressiveTopBarIconButton(
                        icon = AppIcons.ArrowBack,
                        contentDescription = "戻る",
                        onClick = onBack,
                        modifier = Modifier.testTag("detail_back_button"),
                    )
                },
                title = {
                    Text(
                        text = device.name,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                actions = {
                    ExpressiveTopBarIconButton(
                        icon = AppIcons.Share,
                        contentDescription = "端末カードを画像書き出し",
                        onClick = { showExportSheet = true },
                        modifier = Modifier.testTag("detail_export_image_action"),
                    )
                    ExpressiveTopBarIconButton(
                        icon = AppIcons.Palette,
                        contentDescription = "表示スタイルを変更",
                        onClick = { showStylePicker = true },
                        modifier = Modifier.testTag("detail_style_action"),
                    )
                    ExpressiveTopBarIconButton(
                        icon = AppIcons.Edit,
                        contentDescription = "端末情報を編集",
                        onClick = { onEditClick(device) },
                        modifier = Modifier.testTag("detail_edit_action"),
                    )
                    ExpressiveTopBarIconButton(
                        icon = AppIcons.Delete,
                        contentDescription = "端末を削除",
                        onClick = { showDeleteDialog = true },
                        modifier = Modifier.testTag("detail_delete_action"),
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = bottomContentPadding,
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Borderless tonal hero summary
            item(key = "hero") {
                Surface(
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            DeviceArtwork(
                                imagePath = device.imagePath,
                                category = device.categoryEnum,
                                colorHex = device.colorHex,
                                contentDescription = "${device.name} の画像を変更",
                                containerWidth = 76.dp,
                                containerHeight = 92.dp,
                                silhouetteHeight = 54.dp,
                                imagePadding = 6.dp,
                                shape = RoundedCornerShape(20.dp),
                                showContainerWhenSilhouette = true,
                                decodeMaxSidePx = 768,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(20.dp))
                                    .clickable {
                                        haptics.selectionTick()
                                        showImagePicker = true
                                    }
                                    .testTag("detail_device_artwork"),
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = device.name,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = subtitleLine,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (device.returnDueDate.isNotBlank()) {
                                    val remaining = DateUtils.daysUntilIsoDate(device.returnDueDate)
                                    val returnText = if (remaining != null && remaining >= 0) {
                                        "返却予定 ${device.returnDueDate.replace("-", "/")}（あと${remaining}日）"
                                    } else {
                                        "返却予定 ${device.returnDueDate.replace("-", "/")}"
                                    }
                                    Text(
                                        text = returnText,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFeatureSettings = "tnum",
                                        ),
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                if (aiEnabled && device.isAiDraft) {
                                    Spacer(Modifier.height(2.dp))
                                    NeuralAiDraftChip(
                                        label = "AI下書き · タップで確認済みにする",
                                        onClick = {
                                            haptics.confirm()
                                            onConfirmAiDraft(device)
                                        },
                                        modifier = Modifier.testTag("detail_ai_draft_chip"),
                                    )
                                }
                            }
                        }

                        Box {
                            SplitButtonLayout(
                                leadingButton = {
                                    SplitButtonDefaults.LeadingButton(
                                        onClick = {
                                            haptics.confirm()
                                            onSendToCompare(device)
                                        },
                                        modifier = Modifier.testTag("detail_send_to_compare_button"),
                                    ) {
                                        Icon(
                                            imageVector = AppIcons.CompareArrows,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text("比較へ送る")
                                    }
                                },
                                trailingButton = {
                                    SplitButtonDefaults.TrailingButton(
                                        checked = splitMenuExpanded,
                                        onCheckedChange = {
                                            haptics.selectionTick()
                                            splitMenuExpanded = it
                                        },
                                        modifier = Modifier.testTag("detail_split_menu_button"),
                                    ) {
                                        Icon(
                                            imageVector = AppIcons.KeyboardArrowDown,
                                            contentDescription = "端末の操作メニュー",
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                },
                            )

                            DropdownMenu(
                                expanded = splitMenuExpanded,
                                onDismissRequest = { splitMenuExpanded = false },
                            ) {
                                DropdownMenuItem(
                                    leadingIcon = {
                                        Icon(
                                            imageVector = AppIcons.Share,
                                            contentDescription = null,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    },
                                    text = { Text("画像カードで書き出し・共有") },
                                    onClick = {
                                        haptics.selectionTick()
                                        splitMenuExpanded = false
                                        showExportSheet = true
                                    },
                                )
                                DropdownMenuItem(
                                    leadingIcon = {
                                        Icon(
                                            imageVector = AppIcons.ContentCopy,
                                            contentDescription = null,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    },
                                    text = { Text("端末を複製") },
                                    onClick = {
                                        haptics.confirm()
                                        splitMenuExpanded = false
                                        onDuplicateClick(device)
                                    },
                                )
                                DeviceOwnershipStatus.entries
                                    .filter { it != device.statusEnum }
                                    .forEach { targetStatus ->
                                        DropdownMenuItem(
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = AppIcons.vector(AppIcons.SwapHoriz),
                                                    contentDescription = null,
                                                    modifier = Modifier.size(20.dp),
                                                )
                                            },
                                            text = { Text("「${targetStatus.label}」へ変更") },
                                            onClick = {
                                                haptics.selectionTick()
                                                splitMenuExpanded = false
                                                onChangeStatus(device, targetStatus)
                                            },
                                        )
                                    }
                                DropdownMenuItem(
                                    leadingIcon = {
                                        Icon(
                                            imageVector = AppIcons.PhotoLibrary,
                                            contentDescription = null,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    },
                                    text = { Text("画像を変更・追加") },
                                    onClick = {
                                        haptics.selectionTick()
                                        splitMenuExpanded = false
                                        showImagePicker = true
                                    },
                                )
                                if (device.hasLocalPhotoImage) {
                                    DropdownMenuItem(
                                        leadingIcon = {
                                            Icon(
                                                imageVector = AppIcons.ContentCut,
                                                contentDescription = null,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        },
                                        text = { Text("背景を切り抜く") },
                                        onClick = {
                                            haptics.selectionTick()
                                            splitMenuExpanded = false
                                            openCutoutForCurrentImage()
                                        },
                                    )
                                }
                            }
                        }

                        // Dedicated quick image actions row (clean, borderless tonal buttons)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FilledTonalButton(
                                onClick = {
                                    haptics.selectionTick()
                                    showImagePicker = true
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("detail_change_image_button"),
                            ) {
                                Icon(
                                    imageVector = AppIcons.PhotoLibrary,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(if (device.imagePath.isBlank()) "画像・イラスト" else "見た目を変更")
                            }
                            if (device.hasLocalPhotoImage) {
                                OutlinedButton(
                                    onClick = {
                                        haptics.selectionTick()
                                        openCutoutForCurrentImage()
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("detail_cutout_image_button"),
                                ) {
                                    Icon(
                                        imageVector = AppIcons.ContentCut,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("背景を切り抜く")
                                }
                            } else if (device.isIllustrationPreset) {
                                OutlinedButton(
                                    onClick = {
                                        haptics.selectionTick()
                                        showIllustrationBuilder = true
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("detail_edit_illustration_button"),
                                ) {
                                    Icon(
                                        imageVector = AppIcons.Palette,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("イラストを調整")
                                }
                            }
                        }
                    }
                }
            }

            // Optional Effective Cost card — shown ONLY when purchase price & usage months are calculable
            if (costSummary != null) {
                item(key = "effective_cost") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ExpressiveSectionLabel("実質コスト")
                        Surface(
                            shape = MaterialTheme.shapes.extraLarge,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("detail_effective_cost_card"),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Text(
                                            text = "実質総額",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Text(
                                            text = EffectiveCostCalculator.formatYen(costSummary.netTotalYen),
                                            style = MaterialTheme.typography.titleLarge.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontFeatureSettings = "tnum",
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Text(
                                            text = "実質月額（目安）",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Text(
                                            text = "${EffectiveCostCalculator.formatYen(costSummary.monthlyCostYen)}/月",
                                            style = MaterialTheme.typography.titleLarge.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontFeatureSettings = "tnum",
                                            ),
                                            color = MaterialTheme.colorScheme.primary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                val breakdownLine = buildList {
                                    add("購入 ${EffectiveCostCalculator.formatYen(costSummary.purchasePriceYen)}")
                                    if (costSummary.resalePriceYen > 0) {
                                        add("売却・下取り ${EffectiveCostCalculator.formatYen(costSummary.resalePriceYen)}")
                                    }
                                    val monthsOrigin = if (costSummary.isMonthsEstimated) "自動算出" else "手入力"
                                    add("使用 ${costSummary.usageMonths}か月（$monthsOrigin）")
                                }.joinToString(" · ")
                                Text(
                                    text = breakdownLine,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFeatureSettings = "tnum",
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            // Full Specifications (Android 16 Expressive Segmented List)
            item(key = "specs") {
                val audioItems = remember(device) {
                    if (device.isEarphones) {
                        val base = device.audioSpecs.buildDetailedRows(
                            fallbackWater = device.waterResistance,
                            fallbackWeight = device.weight,
                        )
                        val priceText = DeviceDetailSpecSplitter.formatPriceDisplay(device.referencePrice)
                            .ifBlank { DeviceDetailSpecSplitter.cleanValue(device.referencePrice) }
                        if (priceText.isNotEmpty()) {
                            base + com.amiami.gadgethub.data.AudioSpecDisplayItem(
                                key = "price",
                                label = "参考価格",
                                value = priceText,
                                iconKey = com.amiami.gadgethub.data.AudioSpecIconKey.EVENT,
                            )
                        } else {
                            base
                        }
                    } else {
                        emptyList()
                    }
                }
                val watchItems = remember(device) {
                    if (device.isSmartwatch) {
                        val base = device.watchSpecs.buildDetailedRows(
                            fallbackOs = device.osRom,
                            fallbackDisplay = device.displaySpec,
                            fallbackSoc = device.soc,
                            fallbackMemory = device.memoryStorage,
                            fallbackBattery = device.battery,
                            fallbackCharging = device.charging,
                            fallbackWater = device.waterResistance,
                            fallbackWeight = device.weight,
                        )
                        val priceText = DeviceDetailSpecSplitter.formatPriceDisplay(device.referencePrice)
                            .ifBlank { DeviceDetailSpecSplitter.cleanValue(device.referencePrice) }
                        if (priceText.isNotEmpty()) {
                            base + WatchSpecDisplayItem(
                                key = "price",
                                label = "参考価格",
                                value = priceText,
                                iconKey = WatchSpecIconKey.EVENT,
                            )
                        } else {
                            base
                        }
                    } else {
                        emptyList()
                    }
                }
                val pcItems = remember(device) {
                    if (device.isPc) {
                        val base = device.pcSpecs.buildDetailedRows(
                            fallbackSoc = device.soc,
                            fallbackMemoryStorage = device.memoryStorage,
                            fallbackDisplay = device.displaySpec,
                            fallbackOs = device.osRom,
                            fallbackBattery = device.battery,
                            fallbackCharging = device.charging,
                            fallbackWeight = device.weight,
                            fallbackModelNumber = device.modelNumber,
                        )
                        val priceText = DeviceDetailSpecSplitter.formatPriceDisplay(device.referencePrice)
                            .ifBlank { DeviceDetailSpecSplitter.cleanValue(device.referencePrice) }
                        if (priceText.isNotEmpty()) {
                            base + PcSpecDisplayItem(
                                key = "price",
                                label = "参考価格",
                                value = priceText,
                                iconKey = PcSpecIconKey.EVENT,
                            )
                        } else {
                            base
                        }
                    } else {
                        emptyList()
                    }
                }
                val mobileRows = remember(device) {
                    if (device.isEarphones || device.isSmartwatch || device.isPc) {
                        emptyList()
                    } else {
                        buildList {
                            add("OS / ROM" to device.osRom)
                            add("画面" to device.displaySpec)
                            add("SoC" to device.soc)
                            if (device.cameraSummary.isNotBlank()) {
                                add("カメラ" to device.cameraSummary)
                            }
                            add("メモリ / 容量" to device.memoryStorage)
                            add("バッテリー" to device.battery)
                            add("充電" to device.charging)
                            add("重さ" to device.weight)
                            add(
                                "SIM / eSIM" to DeviceDetailSpecSplitter
                                    .cleanSimValue(device.simInfo)
                                    .ifBlank { "—" },
                            )
                            add("FeliCa" to device.felicaSupport)
                            add("スピーカー" to device.speaker)
                            add("防水・防塵" to device.waterResistance)
                            add(
                                "参考価格" to DeviceDetailSpecSplitter
                                    .formatPriceDisplay(device.referencePrice)
                                    .ifBlank { device.referencePrice.ifBlank { "—" } },
                            )
                        }
                    }
                }
                val specSectionTitle = when {
                    device.isEarphones -> "オーディオスペック"
                    device.isSmartwatch -> "ウォッチスペック"
                    device.isPc -> "PCスペック"
                    else -> "スペック"
                }
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ExpressiveSectionLabel(specSectionTitle)
                    if (aiEnabled && (hasMissingSpecs || isAiCompleting)) {
                        if (isAiCompleting) {
                            NeuralThinkingIndicator(
                                statusText = aiStatusMessage ?: "不足スペックを取得しています…",
                                compact = true,
                                onCancel = onCancelAiComplete,
                                cancelTestTag = "detail_ai_cancel",
                                modifier = Modifier.testTag("detail_ai_aurora"),
                            )
                        } else {
                            NeuralGlowButton(
                                text = "不足項目をAIで補完",
                                onClick = {
                                    if (hasGeminiApiKey) {
                                        onCompleteMissingSpecs(device)
                                    } else {
                                        onOpenSettings()
                                    }
                                },
                                isLoading = false,
                                isConfigured = hasGeminiApiKey,
                                unconfiguredLabel = "設定でAPIキーを入力（不足項目をAI補完）",
                                compact = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("detail_ai_complete_button"),
                            )
                        }
                    }
                    when {
                        device.isEarphones -> {
                            if (audioItems.isEmpty()) {
                                Surface(
                                    shape = MaterialTheme.shapes.extraLarge,
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = "スペック未入力（右上の編集またはAI補完から追加できます）",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
                                    )
                                }
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    audioItems.forEachIndexed { index, item ->
                                        Surface(
                                            shape = segmentedItemShape(index, audioItems.size),
                                            color = MaterialTheme.colorScheme.surfaceContainer,
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            ) {
                                                Icon(
                                                    imageVector = AudioIcons.forSpecKey(item.iconKey),
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                                SpecKeyValueRow(
                                                    label = item.label,
                                                    value = item.value,
                                                    isMuted = false,
                                                    modifier = Modifier.weight(1f),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        device.isSmartwatch -> {
                            if (watchItems.isEmpty()) {
                                Surface(
                                    shape = MaterialTheme.shapes.extraLarge,
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = "スペック未入力（右上の編集またはAI補完から追加できます）",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
                                    )
                                }
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    watchItems.forEachIndexed { index, item ->
                                        Surface(
                                            shape = segmentedItemShape(index, watchItems.size),
                                            color = MaterialTheme.colorScheme.surfaceContainer,
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            ) {
                                                Icon(
                                                    imageVector = WatchIcons.forSpecKey(item.iconKey),
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                                SpecKeyValueRow(
                                                    label = item.label,
                                                    value = item.value,
                                                    isMuted = false,
                                                    modifier = Modifier.weight(1f),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        device.isPc -> {
                            if (pcItems.isEmpty()) {
                                Surface(
                                    shape = MaterialTheme.shapes.extraLarge,
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = "スペック未入力（右上の編集またはAI補完から追加できます）",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
                                    )
                                }
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    pcItems.forEachIndexed { index, item ->
                                        Surface(
                                            shape = segmentedItemShape(index, pcItems.size),
                                            color = MaterialTheme.colorScheme.surfaceContainer,
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            ) {
                                                Icon(
                                                    imageVector = PcIcons.forSpecKey(item.iconKey),
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                                SpecKeyValueRow(
                                                    label = item.label,
                                                    value = item.value,
                                                    isMuted = false,
                                                    modifier = Modifier.weight(1f),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        else -> {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                mobileRows.forEachIndexed { index, (label, value) ->
                                    Surface(
                                        shape = segmentedItemShape(index, mobileRows.size),
                                        color = MaterialTheme.colorScheme.surfaceContainer,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        SpecKeyValueRow(
                                            label = label,
                                            value = value.ifBlank { "未確認" },
                                            isMuted = value.isBlank() || value.contains("要確認"),
                                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Charging, Custom ROM & Free memos (Android 16 Expressive Segmented List)
            item(key = "memos") {
                val memos = buildList {
                    if (device.statusEnum == DeviceOwnershipStatus.PAST && device.disposalSummary.isNotBlank()) {
                        add(Triple("手放した記録", device.disposalSummary, false))
                    }
                    if (!device.isEarphones && !device.isSmartwatch && !device.isPc) {
                        add(Triple("充電上限", device.chargingLimitMemo.ifBlank { "未設定" }, false))
                        add(
                            Triple(
                                "カスタムROM / root / リカバリ",
                                device.customRomMemo.ifBlank { "記録なし" },
                                device.customRomMemo.isNotBlank(),
                            ),
                        )
                    } else if ((device.isSmartwatch || device.isPc) && device.chargingLimitMemo.isNotBlank()) {
                        add(Triple("充電上限", device.chargingLimitMemo, false))
                    }
                    add(Triple("自由メモ", device.freeMemo.ifBlank { "なし" }, false))
                }
                Column {
                    ExpressiveSectionLabel("メモ・運用記録")
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        memos.forEachIndexed { index, (label, body, mono) ->
                            Surface(
                                shape = segmentedItemShape(index, memos.size),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                MemoRowBlock(
                                    label = label,
                                    body = body,
                                    monospace = mono,
                                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Bottom edit action
            item(key = "footer_actions") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    FilledTonalButton(
                        onClick = { onEditClick(device) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("detail_bottom_edit_button"),
                    ) {
                        Icon(
                            imageVector = AppIcons.Edit,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("編集")
                    }
                    TextButton(
                        onClick = { showDeleteDialog = true },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("detail_bottom_delete_button"),
                    ) {
                        Icon(
                            imageVector = AppIcons.Delete,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("削除")
                    }
                }
            }
        }
    }
            }
        }
    }

    if (showStylePicker) {
        DeviceDetailStylePickerSheet(
            title = "この端末の表示スタイル",
            selectedStyle = device.detailStyleOverrideEnum,
            globalDefaultStyle = defaultDetailStyle,
            allowFollowDefault = true,
            onSelect = { chosen ->
                showStylePicker = false
                onSelectStyleOverride(device, chosen)
            },
            onDismiss = { showStylePicker = false },
        )
    }

    if (showStatusPicker) {
        AlertDialog(
            onDismissRequest = { showStatusPicker = false },
            title = { Text("ステータスを変更") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    DeviceOwnershipStatus.entries.forEach { targetStatus ->
                        val isCurrent = targetStatus == device.statusEnum
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isCurrent) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    haptics.selectionTick()
                                    showStatusPicker = false
                                    onChangeStatus(device, targetStatus)
                                },
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = targetStatus.label,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                    ),
                                    color = if (isCurrent) {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                )
                                if (isCurrent) {
                                    Icon(
                                        imageVector = AppIcons.Check,
                                        contentDescription = "選択中",
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showStatusPicker = false }) {
                    Text("閉じる")
                }
            },
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            icon = { Icon(AppIcons.Delete, contentDescription = null) },
            title = { Text("端末を削除しますか？") },
            text = { Text("「${device.name}」を削除します。削除直後はスナックバーから元に戻せます。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        haptics.reject()
                        showDeleteDialog = false
                        onDeleteConfirm(device)
                    },
                    modifier = Modifier.testTag("confirm_delete_device_button"),
                ) {
                    Text("削除")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("キャンセル")
                }
            },
        )
    }

    if (showImagePicker) {
        DeviceImagePickerSheet(
            hasCurrentImage = device.imagePath.isNotBlank(),
            onDismiss = { showImagePicker = false },
            onBitmapSelected = { bitmap ->
                showImagePicker = false
                cutoutSourceBitmap = bitmap
            },
            onEditCurrentCutout = if (device.hasLocalPhotoImage) {
                {
                    showImagePicker = false
                    openCutoutForCurrentImage()
                }
            } else {
                null
            },
            onOpenIllustrationBuilder = {
                showImagePicker = false
                showIllustrationBuilder = true
            },
            isIllustrationPreset = device.isIllustrationPreset,
            onRemoveImage = {
                showImagePicker = false
                onUpdateDeviceImage(device, "")
            },
        )
    }

    if (showIllustrationBuilder) {
        val initialPreset = remember(device.imagePath, device.category, device.colorHex) {
            com.amiami.gadgethub.data.DeviceIllustrationPreset.parse(device.imagePath)
                ?: com.amiami.gadgethub.data.DeviceIllustrationPreset.defaultFor(
                    category = device.categoryEnum,
                    colorHex = device.colorHex,
                )
        }
        com.amiami.gadgethub.ui.components.DeviceIllustrationBuilderSheet(
            initialPreset = initialPreset,
            onDismiss = { showIllustrationBuilder = false },
            onApply = { preset ->
                showIllustrationBuilder = false
                onUpdateDeviceImage(device, preset.toUriString())
            },
        )
    }

    if (showExportSheet) {
        DeviceCardExportSheet(
            device = device,
            initialStyle = effectiveStyle,
            onDismiss = { showExportSheet = false },
            onStatusMessage = onNotifyMessage,
        )
    }

    if (showColorOsHeroBgSheet && effectiveStyle == DeviceDetailStyle.COLOR_OS_17) {
        val (previewOsHeadline, previewOsSubtitle) = remember(device) {
            DeviceDetailSpecSplitter.resolveHeroOsHeadline(device)
        }
        ColorOsHeroBackgroundSheet(
            currentBgPath = colorOsHeroBgPath,
            currentScrimAlpha = colorOsHeroBgScrimAlpha,
            previewOsHeadline = previewOsHeadline,
            previewOsSubtitle = previewOsSubtitle,
            previewStatusLabel = device.statusEnum.label,
            onSelectNewBgPath = onUpdateColorOsHeroBgPath,
            onChangeScrimAlpha = onUpdateColorOsHeroBgScrimAlpha,
            onResetDefault = onResetColorOsHeroBackground,
            onDismiss = { showColorOsHeroBgSheet = false },
        )
    }

    cutoutSourceBitmap?.let { bitmap ->
        BackgroundCutoutEditorDialog(
            sourceBitmap = bitmap,
            onDismiss = { cutoutSourceBitmap = null },
            onSaved = { savedPngPath ->
                cutoutSourceBitmap = null
                onUpdateDeviceImage(device, savedPngPath)
            },
        )
    }
}

@Composable
private fun SpecKeyValueRow(
    label: String,
    value: String,
    isMuted: Boolean,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(96.dp),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = if (isMuted) FontWeight.Normal else FontWeight.Medium,
            ),
            color = if (isMuted) {
                MaterialTheme.colorScheme.onSurfaceVariant
            } else {
                MaterialTheme.colorScheme.onSurface
            },
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun MemoRowBlock(
    label: String,
    body: String,
    monospace: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontFamily = if (monospace) {
                    JetBrainsMonoFontFamily
                } else {
                    MaterialTheme.typography.bodyMedium.fontFamily
                },
            ),
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
