package com.amiami.gadgethub.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.amiami.gadgethub.data.DeviceCategory
import com.amiami.gadgethub.data.DeviceOwnershipStatus
import com.amiami.gadgethub.ui.components.CompanionStatusPill
import com.amiami.gadgethub.ui.components.DetailCircleEditButton
import com.amiami.gadgethub.ui.components.DeviceArtwork
import com.amiami.gadgethub.ui.components.ExpressiveTopBarIconButton
import com.amiami.gadgethub.ui.components.NeuralAiDraftChip
import com.amiami.gadgethub.ui.components.SubtleAiCompleteChip
import com.amiami.gadgethub.ui.components.SubtleAiCompletingRow
import com.amiami.gadgethub.ui.haptics.rememberAppHaptics
import com.amiami.gadgethub.ui.icons.AppIcons
import com.amiami.gadgethub.ui.icons.OsStyleIcons
import com.amiami.gadgethub.ui.theme.HyperOsTitleFontFamily
import com.amiami.gadgethub.ui.theme.JetBrainsMonoFontFamily
import com.amiami.gadgethub.ui.theme.LocalIsDarkTheme
import com.amiami.gadgethub.util.DateUtils
import com.amiami.gadgethub.util.DeviceDetailSpecSplitter
import com.amiami.gadgethub.util.EffectiveCostCalculator

private data class HyperOsPalette(
    val glassCard: Color,
    val glassBorder: Color,
    val borderWidthDp: Float,
    val divider: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val chevronTint: Color,
    val heroTitleGradient: List<Color>,
    val heroSubtitleColor: Color,
    val accentBlue: Color,
)

@Composable
internal fun DeviceDetailHyperOsLayout(
    state: DeviceDetailLayoutState,
    actions: DeviceDetailLayoutActions,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val haptics = rememberAppHaptics()
    val device = state.device

    val palette = remember(isDark) {
        if (isDark) {
            HyperOsPalette(
                glassCard = Color.White.copy(alpha = 0.09f),
                glassBorder = Color.White.copy(alpha = 0.08f),
                borderWidthDp = 0.7f,
                divider = Color.White.copy(alpha = 0.075f),
                textPrimary = Color(0xFFF2F4F8),
                textSecondary = Color(0xFFA6B0C8),
                chevronTint = Color(0xFFA6B0C8).copy(alpha = 0.55f),
                heroTitleGradient = listOf(
                    Color(0xFFA7C7F9),
                    Color(0xFFC6C4F0),
                    Color(0xFFAEB4DA),
                ),
                heroSubtitleColor = Color(0xFFB5C0DA),
                accentBlue = Color(0xFF8AB8FF),
            )
        } else {
            HyperOsPalette(
                glassCard = Color.White.copy(alpha = 0.78f),
                glassBorder = Color.White.copy(alpha = 0.55f),
                borderWidthDp = 0.8f,
                divider = Color(0xFF1A1A20).copy(alpha = 0.06f),
                textPrimary = Color(0xFF1A1A20),
                textSecondary = Color(0xFF707480),
                chevronTint = Color(0xFF707480).copy(alpha = 0.55f),
                heroTitleGradient = listOf(
                    Color(0xFF8D5C8E),
                    Color(0xFF84588A),
                    Color(0xFF7C5387),
                ),
                heroSubtitleColor = Color(0xFF756E80),
                accentBlue = Color(0xFF6E4E8C),
            )
        }
    }

    val isEarphones = device.isEarphones
    val isSmartwatch = device.isSmartwatch
    val isPc = device.isPc
    val audioSpecs = remember(device.categorySpecsJson) { device.audioSpecs }
    val watchSpecs = remember(device.categorySpecsJson) { device.watchSpecs }
    val pcSpecs = remember(device.categorySpecsJson) { device.pcSpecs }
    val audioPrimaryTiles = remember(device) {
        if (isEarphones) {
            audioSpecs.buildPrimaryTiles(
                fallbackWater = device.waterResistance,
                fallbackWeight = device.weight,
            )
        } else {
            emptyList()
        }
    }
    val audioDetailedRows = remember(device) {
        if (isEarphones) {
            audioSpecs.buildDetailedRows(
                fallbackWater = device.waterResistance,
                fallbackWeight = device.weight,
            )
        } else {
            emptyList()
        }
    }
    val watchPrimaryTiles = remember(device) {
        if (isSmartwatch) {
            watchSpecs.buildPrimaryTiles(
                fallbackOs = device.osRom,
                fallbackDisplay = device.displaySpec,
                fallbackBattery = device.battery,
                fallbackWater = device.waterResistance,
                fallbackWeight = device.weight,
            )
        } else {
            emptyList()
        }
    }
    val watchDetailedRows = remember(device) {
        if (isSmartwatch) {
            watchSpecs.buildDetailedRows(
                fallbackOs = device.osRom,
                fallbackDisplay = device.displaySpec,
                fallbackSoc = device.soc,
                fallbackMemory = device.memoryStorage,
                fallbackBattery = device.battery,
                fallbackCharging = device.charging,
                fallbackWater = device.waterResistance,
                fallbackWeight = device.weight,
            )
        } else {
            emptyList()
        }
    }
    val pcPrimaryTiles = remember(device) {
        if (isPc) {
            pcSpecs.buildPrimaryTiles(
                fallbackSoc = device.soc,
                fallbackMemoryStorage = device.memoryStorage,
                fallbackDisplay = device.displaySpec,
                fallbackOs = device.osRom,
                fallbackWeight = device.weight,
                fallbackBattery = device.battery,
            )
        } else {
            emptyList()
        }
    }
    val pcDetailedRows = remember(device) {
        if (isPc) {
            pcSpecs.buildDetailedRows(
                fallbackSoc = device.soc,
                fallbackMemoryStorage = device.memoryStorage,
                fallbackDisplay = device.displaySpec,
                fallbackOs = device.osRom,
                fallbackBattery = device.battery,
                fallbackCharging = device.charging,
                fallbackWeight = device.weight,
                fallbackModelNumber = device.modelNumber,
            )
        } else {
            emptyList()
        }
    }

    val parsedMem = remember(device.memoryStorage) {
        DeviceDetailSpecSplitter.parseMemoryAndStorage(device.memoryStorage)
    }
    val (osHeadline, osSubtitle) = remember(device, audioSpecs, watchSpecs, pcSpecs) {
        when {
            isEarphones -> {
                val head = audioSpecs.subtypeShortLabel.ifEmpty { device.manufacturer.ifBlank { "Audio" } }
                val sub = listOfNotNull(
                    audioSpecs.fitTypeLabel.takeIf { it.isNotEmpty() },
                    audioSpecs.formatBluetoothLabel().takeIf { it.isNotEmpty() },
                ).joinToString(" · ")
                head to sub
            }

            isSmartwatch -> {
                val head = watchSpecs.watchOsLabel
                    .ifEmpty { DeviceDetailSpecSplitter.cleanValue(device.osRom) }
                    .ifEmpty { device.manufacturer.ifBlank { "Smartwatch" } }
                val sub = watchSpecs.formatCaseSummary().ifEmpty { watchSpecs.subtypeLabel }
                head to sub
            }

            isPc -> {
                val head = pcSpecs.osLabel
                    .ifEmpty { DeviceDetailSpecSplitter.cleanValue(device.osRom) }
                    .ifEmpty { device.manufacturer.ifBlank { "PC" } }
                val sub = pcSpecs.subtypeLabel.ifEmpty { pcSpecs.formatCompactCpuLabel(device.soc) }
                head to sub
            }

            else -> DeviceDetailSpecSplitter.resolveHeroOsHeadline(device)
        }
    }
    val cleanOs = remember(device.osRom) { DeviceDetailSpecSplitter.cleanValue(device.osRom) }
    val cleanSoc = remember(device.soc) { DeviceDetailSpecSplitter.cleanValue(device.soc) }
    val cleanDisplay = remember(device.displaySpec) { DeviceDetailSpecSplitter.cleanValue(device.displaySpec) }
    val cleanBattery = remember(device.battery) { DeviceDetailSpecSplitter.cleanValue(device.battery) }
    val cleanCharging = remember(device.charging) { DeviceDetailSpecSplitter.cleanValue(device.charging) }
    val cleanCameraRear = remember(device.cameraRear) { DeviceDetailSpecSplitter.cleanValue(device.cameraRear) }
    val cleanCameraFront = remember(device.cameraFront) { DeviceDetailSpecSplitter.cleanValue(device.cameraFront) }
    val cleanWeight = remember(device.weight) { DeviceDetailSpecSplitter.cleanValue(device.weight) }
    val cleanSim = remember(device.simInfo) { DeviceDetailSpecSplitter.cleanSimValue(device.simInfo) }
    val cleanFelica = remember(device.felicaSupport) { DeviceDetailSpecSplitter.cleanValue(device.felicaSupport) }
    val cleanSpeaker = remember(device.speaker) { DeviceDetailSpecSplitter.cleanValue(device.speaker) }
    val cleanWater = remember(device.waterResistance) { DeviceDetailSpecSplitter.cleanValue(device.waterResistance) }
    val cleanPrice = remember(device.referencePrice) { DeviceDetailSpecSplitter.formatPriceDisplay(device.referencePrice) }
    val cleanModel = remember(device.modelNumber) { DeviceDetailSpecSplitter.cleanValue(device.modelNumber) }
    val cleanReturnDate = remember(device.returnDueDate) {
        DeviceDetailSpecSplitter.cleanReturnDate(device.returnDueDate)
    }

    val statusText = remember(device.statusEnum, cleanReturnDate) {
        if (cleanReturnDate.isNotBlank()) {
            val remaining = DateUtils.daysUntilIsoDate(cleanReturnDate)
            if (remaining != null && remaining >= 0) {
                "${device.statusEnum.label}（あと${remaining}日）"
            } else {
                device.statusEnum.label
            }
        } else {
            device.statusEnum.label
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("detail_layout_hyper_os"),
        contentAlignment = Alignment.TopCenter,
    ) {
        // Full-screen multi-layered atmospheric HyperOS gradient (preserves navy/cobalt in dark mode)
        HyperOsFullScreenBackground(
            isDark = isDark,
            modifier = Modifier.fillMaxSize(),
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .statusBarsPadding(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 4.dp,
                bottom = state.bottomContentPadding,
            ),
            verticalArrangement = Arrangement.spacedBy(11.dp),
        ) {
            // Transparent minimal Top Bar
            item(key = "hyperos_topbar") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ExpressiveTopBarIconButton(
                        icon = if (isDark) AppIcons.ArrowBack else OsStyleIcons.ChevronBack,
                        contentDescription = "戻る",
                        onClick = actions.onBack,
                        containerColor = palette.glassCard,
                        contentColor = palette.textPrimary,
                        modifier = Modifier.testTag("detail_back_button"),
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ExpressiveTopBarIconButton(
                            icon = AppIcons.Share,
                            contentDescription = "画像カードで共有",
                            onClick = actions.onRequestExportImage,
                            containerColor = palette.glassCard,
                            contentColor = palette.textPrimary,
                            modifier = Modifier.testTag("detail_share_action"),
                        )
                        ExpressiveTopBarIconButton(
                            icon = AppIcons.Style,
                            contentDescription = "表示スタイルを変更",
                            onClick = actions.onRequestStylePicker,
                            containerColor = palette.glassCard,
                            contentColor = palette.textPrimary,
                            modifier = Modifier.testTag("detail_style_action"),
                        )
                    }
                }
            }

            // Clean Airy HyperOS Hero (no boxed thumbnail above title — authentic generous whitespace)
            item(key = "hyperos_hero") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            top = 48.dp,
                            bottom = 38.dp,
                            start = 16.dp,
                            end = 16.dp,
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    HyperOsTitleText(
                        headline = osHeadline,
                        gradientColors = palette.heroTitleGradient,
                    )

                    if (osSubtitle.isNotEmpty()) {
                        Text(
                            text = osSubtitle,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = HyperOsTitleFontFamily,
                                fontSize = 15.sp,
                                lineHeight = 20.sp,
                                fontWeight = FontWeight.Normal,
                                letterSpacing = 0.2.sp,
                                fontFeatureSettings = "tnum",
                            ),
                            color = palette.heroSubtitleColor,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            if (state.aiEnabled && device.isAiDraft) {
                item(key = "hyperos_ai_draft") {
                    NeuralAiDraftChip(
                        label = "AI下書き · タップで確認済みにする",
                        onClick = {
                            haptics.confirm()
                            actions.onConfirmAiDraft()
                        },
                        modifier = Modifier.testTag("detail_ai_draft_chip"),
                    )
                }
            }

            if (isEarphones || isSmartwatch) {
                item(key = "hyperos_bluetooth_companion") {
                    HyperOsGlassCard(palette = palette) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    haptics.selectionTick()
                                    actions.onRequestBluetoothLink()
                                }
                                .padding(horizontal = 18.dp, vertical = 13.dp)
                                .testTag("detail_bluetooth_link_button"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(
                                    imageVector = AppIcons.Bluetooth,
                                    contentDescription = null,
                                    tint = palette.accentBlue,
                                    modifier = Modifier.size(18.dp),
                                )
                                val link = state.companionLink
                                if (link != null) {
                                    CompanionStatusPill(
                                        link = link,
                                        showConnectionCount = true,
                                    )
                                } else {
                                    Text(
                                        text = "Bluetooth 機器を紐づける",
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = FontWeight.Medium,
                                        ),
                                        color = palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            Text(
                                text = if (state.companionLink != null) "連携設定" else "設定",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.textSecondary,
                            )
                        }
                    }
                }
            }

            // Group 1: Top Frosted Glass Card
            item(key = "hyperos_top_grouped_card") {
                HyperOsGlassCard(palette = palette) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        HyperOsKeyValueChevronRow(
                            label = "デバイス名",
                            value = device.name,
                            palette = palette,
                            showChevron = true,
                            onClick = {
                                haptics.selectionTick()
                                actions.onEdit()
                            },
                        )
                        if (isEarphones) {
                            val typeFit = audioSpecs.formatHeroHeadline()
                            if (typeFit.isNotEmpty()) {
                                HorizontalDivider(
                                    color = palette.divider,
                                    thickness = 0.6.dp,
                                    modifier = Modifier.padding(horizontal = 18.dp),
                                )
                                HyperOsKeyValueChevronRow(
                                    label = "タイプ・装着",
                                    value = typeFit,
                                    palette = palette,
                                    showChevron = true,
                                    onClick = {
                                        haptics.selectionTick()
                                        actions.onEdit()
                                    },
                                )
                            }
                            val connValue = audioSpecs.formatBluetoothLabel()
                                .ifEmpty { DeviceDetailSpecSplitter.cleanValue(audioSpecs.wiredTerminal) }
                            if (connValue.isNotEmpty()) {
                                HorizontalDivider(
                                    color = palette.divider,
                                    thickness = 0.6.dp,
                                    modifier = Modifier.padding(horizontal = 18.dp),
                                )
                                HyperOsKeyValueChevronRow(
                                    label = "接続",
                                    value = connValue,
                                    palette = palette,
                                    showChevron = false,
                                    onClick = null,
                                )
                            }
                        } else if (isSmartwatch) {
                            val caseValue = watchSpecs.formatCaseSummary().ifEmpty { watchSpecs.subtypeLabel }
                            if (caseValue.isNotEmpty()) {
                                HorizontalDivider(
                                    color = palette.divider,
                                    thickness = 0.6.dp,
                                    modifier = Modifier.padding(horizontal = 18.dp),
                                )
                                HyperOsKeyValueChevronRow(
                                    label = "ケース・形状",
                                    value = caseValue,
                                    palette = palette,
                                    showChevron = true,
                                    onClick = {
                                        haptics.selectionTick()
                                        actions.onEdit()
                                    },
                                )
                            }
                            val osVal = watchSpecs.watchOsLabel.ifEmpty { cleanOs }
                            if (osVal.isNotEmpty()) {
                                HorizontalDivider(
                                    color = palette.divider,
                                    thickness = 0.6.dp,
                                    modifier = Modifier.padding(horizontal = 18.dp),
                                )
                                HyperOsKeyValueChevronRow(
                                    label = "OS",
                                    value = osVal,
                                    palette = palette,
                                    showChevron = false,
                                    onClick = null,
                                )
                            }
                        } else if (isPc) {
                            val typeValue = pcSpecs.subtypeLabel.ifEmpty { pcSpecs.osLabel }
                            if (typeValue.isNotEmpty()) {
                                HorizontalDivider(
                                    color = palette.divider,
                                    thickness = 0.6.dp,
                                    modifier = Modifier.padding(horizontal = 18.dp),
                                )
                                HyperOsKeyValueChevronRow(
                                    label = "タイプ",
                                    value = typeValue,
                                    palette = palette,
                                    showChevron = true,
                                    onClick = {
                                        haptics.selectionTick()
                                        actions.onEdit()
                                    },
                                )
                            }
                            val memStorageVal = pcSpecs.formatCompactMemoryStorage(device.memoryStorage)
                            if (memStorageVal.isNotEmpty()) {
                                HorizontalDivider(
                                    color = palette.divider,
                                    thickness = 0.6.dp,
                                    modifier = Modifier.padding(horizontal = 18.dp),
                                )
                                HyperOsKeyValueChevronRow(
                                    label = "メモリ / SSD",
                                    value = memStorageVal,
                                    palette = palette,
                                    showChevron = false,
                                    onClick = null,
                                )
                            }
                        } else {
                            val storageDisplay = parsedMem.storageLabel.ifBlank {
                                DeviceDetailSpecSplitter.cleanValue(device.memoryStorage)
                            }
                            HorizontalDivider(
                                color = palette.divider,
                                thickness = 0.6.dp,
                                modifier = Modifier.padding(horizontal = 18.dp),
                            )
                            HyperOsKeyValueChevronRow(
                                label = "ストレージ",
                                value = storageDisplay.ifEmpty { "—" },
                                palette = palette,
                                showChevron = true,
                                onClick = {
                                    haptics.selectionTick()
                                    actions.onEdit()
                                },
                            )
                            if (cleanOs.isNotEmpty()) {
                                HorizontalDivider(
                                    color = palette.divider,
                                    thickness = 0.6.dp,
                                    modifier = Modifier.padding(horizontal = 18.dp),
                                )
                                HyperOsKeyValueChevronRow(
                                    label = "OS / ROM",
                                    value = cleanOs,
                                    palette = palette,
                                    showChevron = false,
                                    onClick = null,
                                )
                            }
                        }
                        HorizontalDivider(
                            color = palette.divider,
                            thickness = 0.6.dp,
                            modifier = Modifier.padding(horizontal = 18.dp),
                        )
                        HyperOsKeyValueChevronRow(
                            label = "ステータス",
                            value = statusText,
                            palette = palette,
                            showChevron = true,
                            onClick = {
                                haptics.selectionTick()
                                actions.onRequestStatusMenu()
                            },
                            modifier = Modifier.testTag("detail_status_action"),
                        )
                    }
                }
            }

            // Group 2: Hardware Spec Glass Card
            item(key = "hyperos_hardware_card") {
                val ramDisplay = parsedMem.formattedRam.ifBlank {
                    if (parsedMem.storageLabel.isBlank()) {
                        DeviceDetailSpecSplitter.cleanValue(device.memoryStorage)
                    } else {
                        ""
                    }
                }
                val batteryLine = listOfNotNull(
                    cleanBattery.takeIf { it.isNotEmpty() },
                    cleanCharging.takeIf { it.isNotEmpty() },
                ).joinToString(" · ")
                val cameraLines = remember(cleanCameraRear, cleanCameraFront) {
                    buildList {
                        if (cleanCameraRear.isNotEmpty()) add("背面 $cleanCameraRear")
                        if (cleanCameraFront.isNotEmpty()) add("前面 $cleanCameraFront")
                    }
                }

                HyperOsGlassCard(palette = palette) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(15.dp),
                    ) {
                        // Device title heading row + compact borderless right-edge device artwork
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = device.name,
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        fontSize = 21.sp,
                                        lineHeight = 27.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    color = palette.textPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (cleanModel.isNotEmpty()) {
                                    Text(
                                        text = cleanModel,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                        ),
                                        color = palette.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        haptics.selectionTick()
                                        actions.onRequestArtworkMenu()
                                    }
                                    .testTag("detail_device_artwork"),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (device.imagePath.isNotBlank()) {
                                    DeviceArtwork(
                                        imagePath = device.imagePath,
                                        category = device.categoryEnum,
                                        colorHex = device.colorHex,
                                        contentDescription = "${device.name} の画像を変更",
                                        containerWidth = 44.dp,
                                        containerHeight = 54.dp,
                                        silhouetteHeight = 36.dp,
                                        imagePadding = 0.dp,
                                        shape = RoundedCornerShape(10.dp),
                                        containerColor = Color.Transparent,
                                        showContainerWhenSilhouette = false,
                                        decodeMaxSidePx = 480,
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier.size(48.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = when (device.categoryEnum) {
                                                DeviceCategory.TABLET -> AppIcons.Tablet
                                                DeviceCategory.EARPHONES -> AppIcons.Headphones
                                                DeviceCategory.SMARTWATCH -> AppIcons.Watch
                                                DeviceCategory.PC -> AppIcons.Laptop
                                                else -> AppIcons.Smartphone
                                            },
                                            contentDescription = "${device.name} の画像を追加",
                                            tint = palette.textSecondary.copy(alpha = 0.5f),
                                            modifier = Modifier.size(24.dp),
                                        )
                                    }
                                }
                            }
                        }

                        if (isEarphones) {
                            val highlights = audioPrimaryTiles.take(4)
                            if (highlights.isEmpty()) {
                                Text(
                                    text = "スペック未入力（編集またはAI補完で追加）",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.textSecondary.copy(alpha = 0.78f),
                                )
                            } else {
                                highlights.forEach { item ->
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = item.value,
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.Medium,
                                                fontFeatureSettings = "tnum",
                                            ),
                                            color = palette.textPrimary,
                                        )
                                        Text(
                                            text = item.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.textSecondary,
                                        )
                                    }
                                }
                            }
                        } else if (isSmartwatch) {
                            val highlights = watchPrimaryTiles.take(4)
                            if (highlights.isEmpty()) {
                                Text(
                                    text = "スペック未入力（編集またはAI補完で追加）",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.textSecondary.copy(alpha = 0.78f),
                                )
                            } else {
                                highlights.forEach { item ->
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = item.value,
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.Medium,
                                                fontFeatureSettings = "tnum",
                                            ),
                                            color = palette.textPrimary,
                                        )
                                        Text(
                                            text = item.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.textSecondary,
                                        )
                                    }
                                }
                            }
                        } else if (isPc) {
                            val highlights = pcPrimaryTiles.take(4)
                            if (highlights.isEmpty()) {
                                Text(
                                    text = "スペック未入力（編集またはAI補完で追加）",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.textSecondary.copy(alpha = 0.78f),
                                )
                            } else {
                                highlights.forEach { item ->
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = item.value,
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.Medium,
                                                fontFeatureSettings = "tnum",
                                            ),
                                            color = palette.textPrimary,
                                        )
                                        Text(
                                            text = item.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.textSecondary,
                                        )
                                    }
                                }
                            }
                        } else {
                            if (cleanSoc.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = cleanSoc,
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Medium,
                                        ),
                                        color = palette.textPrimary,
                                    )
                                    Text(
                                        text = "CPU",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textSecondary,
                                    )
                                }
                            }

                            if (ramDisplay.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = ramDisplay,
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.Medium,
                                                fontFeatureSettings = "tnum",
                                            ),
                                            color = palette.textPrimary,
                                        )
                                        Icon(
                                            imageVector = AppIcons.Info,
                                            contentDescription = null,
                                            tint = palette.textSecondary.copy(alpha = 0.72f),
                                            modifier = Modifier.size(14.dp),
                                        )
                                    }
                                    Text(
                                        text = "RAM",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textSecondary,
                                    )
                                }
                            }

                            if (batteryLine.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = batteryLine,
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Medium,
                                            fontFeatureSettings = "tnum",
                                        ),
                                        color = palette.textPrimary,
                                    )
                                    Text(
                                        text = "バッテリー・充電",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textSecondary,
                                    )
                                }
                            }

                            // Camera block right below Battery (tappable to edit camera megapixels)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        haptics.selectionTick()
                                        actions.onEdit()
                                    }
                                    .padding(vertical = 4.dp)
                                    .testTag("hyperos_spec_camera_block"),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                if (cameraLines.isNotEmpty()) {
                                    cameraLines.forEach { line ->
                                        Text(
                                            text = line,
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontSize = 15.sp,
                                                lineHeight = 20.sp,
                                                fontWeight = FontWeight.Medium,
                                                fontFeatureSettings = "tnum",
                                            ),
                                            color = palette.textPrimary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                } else {
                                    Text(
                                        text = "未入力",
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Normal,
                                        ),
                                        color = palette.textSecondary.copy(alpha = 0.72f),
                                    )
                                }
                                Text(
                                    text = "カメラ",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary,
                                )
                            }
                        }
                    }
                }
            }

            // Subtle AI Missing Specs Completion (ONLY when AI is enabled and core fields are missing)
            item(key = "hyperos_ai_complete") {
                AnimatedVisibility(
                    visible = state.aiEnabled && (state.hasMissingSpecs || state.isAiCompleting),
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    if (state.isAiCompleting) {
                        SubtleAiCompletingRow(
                            statusText = state.aiStatusMessage ?: "不足スペックを取得中…",
                            onCancel = actions.onCancelAiComplete,
                            containerColor = palette.glassCard,
                            contentColor = palette.textPrimary,
                            secondaryColor = palette.textSecondary,
                            modifier = Modifier.testTag("detail_ai_aurora"),
                        )
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                        ) {
                            SubtleAiCompleteChip(
                                isConfigured = state.hasGeminiApiKey,
                                onClick = {
                                    haptics.selectionTick()
                                    if (state.hasGeminiApiKey) {
                                        actions.onCompleteMissingSpecs()
                                    } else {
                                        actions.onOpenSettings()
                                    }
                                },
                                containerColor = palette.glassCard,
                                contentColor = palette.textPrimary,
                                borderColor = palette.glassBorder,
                                modifier = Modifier.testTag("detail_ai_complete_button"),
                            )
                        }
                    }
                }
            }

            // Lower Individual Floating Glass Spec Cards
            val individualSpecCards = when {
                isEarphones -> {
                    val shownKeys = audioPrimaryTiles.take(4).map { it.key }.toSet()
                    buildList<Pair<String, String>> {
                        audioDetailedRows
                            .filterNot { it.key in shownKeys || it.key == "subtype" || it.key == "fit" }
                            .forEach { add(it.label to it.value) }
                        if (cleanPrice.isNotEmpty()) add("参考価格" to cleanPrice)
                    }
                }

                isSmartwatch -> {
                    val shownKeys = watchPrimaryTiles.take(4).map { it.key }.toSet()
                    buildList<Pair<String, String>> {
                        watchDetailedRows
                            .filterNot { it.key in shownKeys || it.key == "os" }
                            .forEach { add(it.label to it.value) }
                        if (cleanPrice.isNotEmpty()) add("参考価格" to cleanPrice)
                    }
                }

                isPc -> {
                    val shownKeys = pcPrimaryTiles.take(4).map { it.key }.toSet()
                    buildList<Pair<String, String>> {
                        pcDetailedRows
                            .filterNot { it.key in shownKeys || it.key == "subtype" }
                            .forEach { add(it.label to it.value) }
                        if (cleanPrice.isNotEmpty()) add("参考価格" to cleanPrice)
                    }
                }

                else -> {
                    listOf(
                        "画面" to cleanDisplay,
                        "重さ" to cleanWeight,
                        "SIM / eSIM" to cleanSim,
                        "FeliCa" to cleanFelica,
                        "スピーカー" to cleanSpeaker,
                        "防水・防塵" to cleanWater,
                        "参考価格" to cleanPrice,
                    ).filter { it.second.isNotEmpty() }
                }
            }

            individualSpecCards.forEachIndexed { idx, (label, value) ->
                item(key = "hyperos_spec_$idx") {
                    HyperOsGlassCard(palette = palette) {
                        HyperOsKeyValueChevronRow(
                            label = label,
                            value = value,
                            palette = palette,
                            showChevron = false,
                            onClick = null,
                        )
                    }
                }
            }

            // Effective Cost Glass Card (when available)
            state.costSummary?.let { cost ->
                item(key = "hyperos_effective_cost") {
                    HyperOsGlassCard(
                        palette = palette,
                        modifier = Modifier.testTag("detail_effective_cost_card"),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = "実質コスト",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.textSecondary,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("実質総額", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                                    Text(
                                        text = EffectiveCostCalculator.formatYen(cost.netTotalYen),
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFeatureSettings = "tnum",
                                        ),
                                        color = palette.textPrimary,
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("実質月額（目安）", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                                    Text(
                                        text = "${EffectiveCostCalculator.formatYen(cost.monthlyCostYen)}/月",
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFeatureSettings = "tnum",
                                        ),
                                        color = palette.accentBlue,
                                    )
                                }
                            }
                            val breakdown = buildList {
                                add("購入 ${EffectiveCostCalculator.formatYen(cost.purchasePriceYen)}")
                                if (cost.resalePriceYen > 0) {
                                    add("売却・下取り ${EffectiveCostCalculator.formatYen(cost.resalePriceYen)}")
                                }
                                val origin = if (cost.isMonthsEstimated) "自動算出" else "手入力"
                                add("使用 ${cost.usageMonths}か月（$origin）")
                            }.joinToString(" · ")
                            Text(
                                text = breakdown,
                                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                color = palette.textSecondary,
                            )
                        }
                    }
                }
            }

            // Memos Glass Card
            item(key = "hyperos_memos") {
                val memos = buildList {
                    if (device.statusEnum == DeviceOwnershipStatus.PAST && device.disposalSummary.isNotBlank()) {
                        add(Triple("手放した記録", device.disposalSummary, false))
                    }
                    if (!isEarphones && !isSmartwatch && !isPc) {
                        if (device.chargingLimitMemo.isNotBlank()) add(Triple("充電上限", device.chargingLimitMemo, false))
                        if (device.customRomMemo.isNotBlank()) add(Triple("カスタムROM / root / リカバリ", device.customRomMemo, true))
                    } else if ((isSmartwatch || isPc) && device.chargingLimitMemo.isNotBlank()) {
                        add(Triple("充電上限", device.chargingLimitMemo, false))
                    }
                    if (device.freeMemo.isNotBlank()) add(Triple("自由メモ", device.freeMemo, false))
                }
                if (memos.isNotEmpty()) {
                    HyperOsGlassCard(palette = palette) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            memos.forEachIndexed { idx, (label, body, mono) ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 18.dp, vertical = 14.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(label, style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                                    Text(
                                        text = body,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontFamily = if (mono) JetBrainsMonoFontFamily else MaterialTheme.typography.bodyMedium.fontFamily,
                                        ),
                                        color = palette.textPrimary,
                                    )
                                }
                                if (idx < memos.lastIndex) {
                                    HorizontalDivider(
                                        color = palette.divider,
                                        thickness = 0.6.dp,
                                        modifier = Modifier.padding(horizontal = 18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Primary Compare + Circle Edit Action Row
            item(key = "hyperos_primary_actions") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        onClick = {
                            haptics.selectionTick()
                            actions.onSendToCompare()
                        },
                        shape = CircleShape,
                        color = palette.glassCard,
                        contentColor = palette.textPrimary,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .border(palette.borderWidthDp.dp, palette.glassBorder, CircleShape)
                            .testTag("detail_send_to_compare_button"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = AppIcons.CompareArrows,
                                contentDescription = null,
                                tint = palette.textPrimary,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "比較へ送る",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    DetailCircleEditButton(
                        onClick = {
                            haptics.selectionTick()
                            actions.onEdit()
                        },
                        containerColor = palette.glassCard,
                        contentColor = palette.textPrimary,
                        modifier = Modifier
                            .border(palette.borderWidthDp.dp, palette.glassBorder, CircleShape)
                            .testTag("detail_edit_action"),
                    )
                }
            }

            // Action Glass Card (Export, Image, Cutout, Duplicate)
            item(key = "hyperos_actions_card") {
                val actionRows = buildList<Triple<String, String, () -> Unit>> {
                    add(Triple("画像カードで書き出し・共有", "detail_export_image_action", actions.onRequestExportImage))
                    add(
                        Triple(
                            if (device.imagePath.isBlank()) "画像を追加" else "画像を変更",
                            "detail_change_image_button",
                            actions.onRequestArtworkMenu,
                        ),
                    )
                    if (device.hasLocalPhotoImage) {
                        add(Triple("背景を切り抜く", "detail_cutout_image_button", actions.onRequestCutout))
                    }
                    add(Triple("端末を複製", "detail_duplicate_action", actions.onDuplicate))
                }
                HyperOsGlassCard(palette = palette) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        actionRows.forEachIndexed { idx, (label, tag, onClick) ->
                            HyperOsKeyValueChevronRow(
                                label = label,
                                value = "",
                                palette = palette,
                                showChevron = true,
                                onClick = {
                                    haptics.selectionTick()
                                    onClick()
                                },
                                modifier = Modifier.testTag(tag),
                            )
                            if (idx < actionRows.lastIndex) {
                                HorizontalDivider(
                                    color = palette.divider,
                                    thickness = 0.6.dp,
                                    modifier = Modifier.padding(horizontal = 18.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Dedicated HyperOS hero wordmark ("Xiaomi HyperOS" / device OS title) using crisp
 * MiSans-inspired flat geometric sans-serif typography and soft multi-stop gradient brush.
 */
@Composable
private fun HyperOsTitleText(
    headline: String,
    gradientColors: List<Color>,
    modifier: Modifier = Modifier,
) {
    Text(
        text = headline,
        style = MaterialTheme.typography.displaySmall.copy(
            fontFamily = HyperOsTitleFontFamily,
            fontSize = 36.sp,
            lineHeight = 42.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = (-0.2).sp,
            brush = Brush.horizontalGradient(gradientColors),
        ),
        textAlign = TextAlign.Center,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

@Composable
private fun HyperOsGlassCard(
    palette: HyperOsPalette,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(21.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(palette.glassCard)
            .border(palette.borderWidthDp.dp, palette.glassBorder, shape),
    ) {
        content()
    }
}

@Composable
private fun HyperOsKeyValueChevronRow(
    label: String,
    value: String,
    palette: HyperOsPalette,
    showChevron: Boolean,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val useStackedLayout = value.isNotEmpty() && (value.length >= 16 || label.length + value.length >= 24)
    val baseModifier = if (onClick != null) {
        modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 15.dp)
    } else {
        modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .padding(horizontal = 18.dp, vertical = 15.dp)
    }

    if (useStackedLayout) {
        Column(
            modifier = baseModifier,
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (showChevron) {
                    Icon(
                        imageVector = AppIcons.ChevronRight,
                        contentDescription = null,
                        tint = palette.chevronTint,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    fontFeatureSettings = "tnum",
                ),
                color = palette.textSecondary,
                textAlign = TextAlign.Start,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    } else {
        Row(
            modifier = baseModifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                ),
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.weight(1f))
            if (value.isNotEmpty()) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 14.sp,
                        fontFeatureSettings = "tnum",
                    ),
                    color = palette.textSecondary,
                    textAlign = TextAlign.End,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 220.dp),
                )
            }
            if (showChevron) {
                Icon(
                    imageVector = AppIcons.ChevronRight,
                    contentDescription = null,
                    tint = palette.chevronTint,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun HyperOsFullScreenBackground(
    isDark: Boolean,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (isDark) {
            // Multi-layered HyperOS dark atmospheric gradient (preserved even under Pure Black setting):
            // Teal-tinted deep slate navy -> luminous cobalt/royal blue -> midnight indigo -> dark navy
            drawRect(
                brush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to Color(0xFF0C2133),
                        0.26f to Color(0xFF123064),
                        0.56f to Color(0xFF0E1C4A),
                        0.82f to Color(0xFF0B0F25),
                        1.0f to Color(0xFF090C1C),
                    ),
                ),
            )
            // Top-left teal-slate ambient sheen
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF143C54).copy(alpha = 0.62f),
                        Color.Transparent,
                    ),
                    center = Offset(w * 0.14f, h * 0.06f),
                    radius = w * 0.86f,
                ),
                radius = w * 0.86f,
                center = Offset(w * 0.14f, h * 0.06f),
            )
            // Upper-to-mid left/center luminous royal cobalt blue bloom
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF1A438A).copy(alpha = 0.72f),
                        Color(0xFF143270).copy(alpha = 0.36f),
                        Color.Transparent,
                    ),
                    center = Offset(w * 0.24f, h * 0.34f),
                    radius = w * 0.96f,
                ),
                radius = w * 0.96f,
                center = Offset(w * 0.24f, h * 0.34f),
            )
            // Mid-to-lower left deep sapphire indigo bloom behind top frosted cards
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF172D73).copy(alpha = 0.64f),
                        Color.Transparent,
                    ),
                    center = Offset(w * 0.18f, h * 0.64f),
                    radius = w * 0.88f,
                ),
                radius = w * 0.88f,
                center = Offset(w * 0.18f, h * 0.64f),
            )
            // Upper-right & mid-right subtle dark plum / violet shadow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF241345).copy(alpha = 0.68f),
                        Color(0xFF160D30).copy(alpha = 0.32f),
                        Color.Transparent,
                    ),
                    center = Offset(w * 0.94f, h * 0.28f),
                    radius = w * 0.84f,
                ),
                radius = w * 0.84f,
                center = Offset(w * 0.94f, h * 0.28f),
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF1C103A).copy(alpha = 0.62f),
                        Color.Transparent,
                    ),
                    center = Offset(w * 0.88f, h * 0.72f),
                    radius = w * 0.78f,
                ),
                radius = w * 0.78f,
                center = Offset(w * 0.88f, h * 0.72f),
            )
        } else {
            // Authentic HyperOS light pastel gradient: milky lavender -> baby pink mist -> clear pale aqua/blue
            drawRect(
                brush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to Color(0xFFF6F3FC),
                        0.34f to Color(0xFFFAF7FD),
                        0.68f to Color(0xFFE6EFFD),
                        1.0f to Color(0xFFEDF3FD),
                    ),
                ),
            )
            // Upper-left to mid-left soft baby pink / rose mist bloom
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFF6DFEC).copy(alpha = 0.88f),
                        Color(0xFFF8E7F1).copy(alpha = 0.40f),
                        Color.Transparent,
                    ),
                    center = Offset(w * 0.12f, h * 0.36f),
                    radius = w * 0.90f,
                ),
                radius = w * 0.90f,
                center = Offset(w * 0.12f, h * 0.36f),
            )
            // Right to lower-right clear pale aqua / baby blue bloom
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFD5E8FC).copy(alpha = 0.90f),
                        Color(0xFFE5F0FD).copy(alpha = 0.45f),
                        Color.Transparent,
                    ),
                    center = Offset(w * 0.90f, h * 0.58f),
                    radius = w * 0.92f,
                ),
                radius = w * 0.92f,
                center = Offset(w * 0.90f, h * 0.58f),
            )
            // Subtle soft lavender mist at upper-right
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFEBE4FA).copy(alpha = 0.65f),
                        Color.Transparent,
                    ),
                    center = Offset(w * 0.82f, h * 0.14f),
                    radius = w * 0.72f,
                ),
                radius = w * 0.72f,
                center = Offset(w * 0.82f, h * 0.14f),
            )
        }
    }
}
