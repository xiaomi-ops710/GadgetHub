package com.amiami.gadgethub.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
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
import com.amiami.gadgethub.ui.components.NeuralAiDraftChip
import com.amiami.gadgethub.ui.components.SubtleAiCompleteChip
import com.amiami.gadgethub.ui.components.SubtleAiCompletingRow
import com.amiami.gadgethub.ui.components.mobileSpecIconForKey
import com.amiami.gadgethub.ui.haptics.rememberAppHaptics
import com.amiami.gadgethub.ui.icons.AppIcons
import com.amiami.gadgethub.ui.icons.AudioIcons
import com.amiami.gadgethub.ui.icons.OsStyleIcons
import com.amiami.gadgethub.ui.icons.PcIcons
import com.amiami.gadgethub.ui.icons.WatchIcons
import com.amiami.gadgethub.ui.theme.ColorOsTitleFontFamily
import com.amiami.gadgethub.ui.theme.JetBrainsMonoFontFamily
import com.amiami.gadgethub.ui.theme.LocalIsDarkTheme
import com.amiami.gadgethub.util.DateUtils
import com.amiami.gadgethub.util.DeviceDetailSpecSplitter
import com.amiami.gadgethub.util.DeviceImageProcessor
import com.amiami.gadgethub.util.EffectiveCostCalculator

private data class ColorOsPalette(
    val background: Color,
    val card: Color,
    val pillBg: Color,
    val pillText: Color,
    val divider: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val iconTint: Color,
    val topCircleBg: Color,
    val topCircleBorder: Color,
    val storageTrack: Color,
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun DeviceDetailColorOsLayout(
    state: DeviceDetailLayoutState,
    actions: DeviceDetailLayoutActions,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val haptics = rememberAppHaptics()
    val device = state.device

    val palette = remember(isDark) {
        if (isDark) {
            ColorOsPalette(
                background = Color(0xFF000000),
                card = Color(0xFF19191B),
                pillBg = Color(0xFF2E2E32),
                pillText = Color(0xFFC8C8D0),
                divider = Color.White.copy(alpha = 0.08f),
                textPrimary = Color(0xFFFFFFFF),
                textSecondary = Color(0xFF8E8E95),
                iconTint = Color(0xFF9B9BA1),
                topCircleBg = Color(0xFF232325),
                topCircleBorder = Color.White.copy(alpha = 0.08f),
                storageTrack = Color(0xFF2C2C30),
            )
        } else {
            ColorOsPalette(
                background = Color(0xFFF4F4F6),
                card = Color(0xFFFFFFFF),
                pillBg = Color(0xFFEFEFF3),
                pillText = Color(0xFF5A5A63),
                divider = Color.Black.copy(alpha = 0.07f),
                textPrimary = Color(0xFF121215),
                textSecondary = Color(0xFF7E7E85),
                iconTint = Color(0xFF7E7E85),
                topCircleBg = Color(0xFFFFFFFF),
                topCircleBorder = Color(0xFFE5E5EB),
                storageTrack = Color(0xFFE9E9EE),
            )
        }
    }

    val isEarphones = device.isEarphones
    val isSmartwatch = device.isSmartwatch
    val isPc = device.isPc
    val audioSpecs = remember(device.categorySpecsJson) { device.audioSpecs }
    val watchSpecs = remember(device.categorySpecsJson) { device.watchSpecs }
    val pcSpecs = remember(device.categorySpecsJson) { device.pcSpecs }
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
    val cleanRole = remember(device.role) { DeviceDetailSpecSplitter.cleanValue(device.role) }
    val cleanColor = remember(device.colorName) { DeviceDetailSpecSplitter.cleanValue(device.colorName) }
    val cleanReturnDate = remember(device.returnDueDate) {
        DeviceDetailSpecSplitter.cleanReturnDate(device.returnDueDate)
    }

    val statusPillText = remember(device.statusEnum, cleanReturnDate) {
        if (cleanReturnDate.isNotBlank()) {
            val remaining = DateUtils.daysUntilIsoDate(cleanReturnDate)
            if (remaining != null && remaining >= 0) {
                "${device.statusEnum.label} · 返却まで${remaining}日"
            } else {
                device.statusEnum.label
            }
        } else {
            device.statusEnum.label
        }
    }

    val cardShape = RoundedCornerShape(20.dp)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
            .testTag("detail_layout_color_os_17"),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .statusBarsPadding(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 6.dp,
                bottom = state.bottomContentPadding,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // ColorOS Top Bar: circular back button (#232325 dark / #FFFFFF light) + left-aligned title
            item(key = "coloros_topbar") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        ColorOsCircleActionButton(
                            icon = AppIcons.ArrowBack,
                            contentDescription = "戻る",
                            palette = palette,
                            onClick = {
                                haptics.selectionTick()
                                actions.onBack()
                            },
                            modifier = Modifier.testTag("detail_back_button"),
                        )
                        Text(
                            text = "デバイスについて",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontSize = 20.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        ColorOsCircleActionButton(
                            icon = AppIcons.Style,
                            contentDescription = "表示スタイルを変更",
                            palette = palette,
                            onClick = {
                                haptics.selectionTick()
                                actions.onRequestStylePicker()
                            },
                            modifier = Modifier.testTag("detail_style_action"),
                        )
                    }
                }
            }

            // ColorOS 17 Hero Banner: clean custom photo or vibrant fluid orb gradient (NO top-right thumb)
            item(key = "coloros_hero_banner") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(276.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .combinedClickable(
                            onClick = {},
                            onLongClick = {
                                haptics.confirm()
                                actions.onRequestColorOsHeroBgPicker()
                            },
                        )
                        .testTag("coloros_hero_banner"),
                ) {
                    ColorOsHeroBannerBackground(
                        customBgPath = state.colorOsHeroBgPath,
                        scrimAlpha = state.colorOsHeroBgScrimAlpha,
                        modifier = Modifier.fillMaxSize(),
                    )

                    // Centered OS/ROM Geometric Title + Subtitle + Luminous Glass Pill
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 24.dp, vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Spacer(Modifier.height(14.dp))

                        val heroSubtitle = remember(osHeadline, osSubtitle, device.name) {
                            DeviceDetailSpecSplitter.deduplicateParts(
                                listOf(
                                    osHeadline.takeUnless { it.equals(device.name, ignoreCase = true) },
                                    osSubtitle,
                                ),
                            ).joinToString(" · ")
                        }
                        ColorOsTitleText(
                            osHeadline = device.name,
                            osSubtitle = heroSubtitle,
                            compact = false,
                        )

                        ColorOsGlassStatusPill(
                            text = statusPillText,
                            onClick = {
                                haptics.selectionTick()
                                actions.onRequestStatusMenu()
                            },
                            modifier = Modifier.testTag("detail_status_action"),
                        )
                    }

                    // Quiet miniature translucent hero background customize button tucked in bottom-right
                    IconButton(
                        onClick = {
                            haptics.selectionTick()
                            actions.onRequestColorOsHeroBgPicker()
                        },
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(4.dp)
                            .testTag("coloros_hero_bg_edit_button"),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.22f))
                                .border(
                                    width = 0.75.dp,
                                    color = Color.White.copy(alpha = 0.28f),
                                    shape = CircleShape,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = AppIcons.Wallpaper,
                                contentDescription = "ヒーロー背景を変更",
                                tint = Color.White.copy(alpha = 0.84f),
                                modifier = Modifier.size(15.dp),
                            )
                        }
                    }
                }
            }

            if (state.aiEnabled && device.isAiDraft) {
                item(key = "coloros_ai_draft") {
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
                item(key = "coloros_bluetooth_companion") {
                    Surface(
                        shape = cardShape,
                        color = palette.card,
                        onClick = {
                            haptics.selectionTick()
                            actions.onRequestBluetoothLink()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("detail_bluetooth_link_button"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 13.dp),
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
                                    tint = palette.iconTint,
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
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontSize = 14.5.sp,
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

            // Card 1: Device Name (with fine pencil) + Storage (or Audio Connection / Watch Case)
            item(key = "coloros_name_storage_card") {
                val secondaryLabel = when {
                    isEarphones -> "接続"
                    isSmartwatch -> "ケース・画面"
                    isPc -> "メモリ / ストレージ"
                    else -> "ストレージ"
                }
                val secondaryText = when {
                    isEarphones -> audioSpecs.formatBluetoothLabel()
                        .ifEmpty { DeviceDetailSpecSplitter.cleanValue(audioSpecs.wiredTerminal) }
                        .ifEmpty { audioSpecs.subtypeLabel }
                    isSmartwatch -> watchSpecs.formatCaseSummary()
                        .ifEmpty { watchSpecs.formatDisplaySummary(device.displaySpec) }
                        .ifEmpty { watchSpecs.subtypeLabel }
                    isPc -> pcSpecs.formatCompactMemoryStorage(device.memoryStorage)
                        .ifEmpty { pcSpecs.subtypeLabel }
                    else -> parsedMem.storageLabel.ifBlank {
                        DeviceDetailSpecSplitter.cleanValue(device.memoryStorage)
                    }
                }
                Surface(
                    shape = cardShape,
                    color = palette.card,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    haptics.selectionTick()
                                    actions.onEdit()
                                }
                                .padding(horizontal = 18.dp, vertical = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "デバイス名",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                ),
                                color = palette.textPrimary,
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.widthIn(max = 228.dp),
                            ) {
                                Text(
                                    text = device.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Icon(
                                    imageVector = OsStyleIcons.ColorOsEditPencil,
                                    contentDescription = "デバイス名を編集",
                                    tint = palette.iconTint,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }

                        HorizontalDivider(
                            color = palette.divider,
                            thickness = 0.6.dp,
                            modifier = Modifier.padding(horizontal = 18.dp),
                        )

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = secondaryLabel,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Medium,
                                    ),
                                    color = palette.textPrimary,
                                )
                                Text(
                                    text = secondaryText.ifEmpty { "—" },
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFeatureSettings = "tnum",
                                    ),
                                    color = palette.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            // ONLY draw segmented bar for mobile storage when actual used/total numbers exist
                            if (!isEarphones && !isSmartwatch && !isPc) {
                                parsedMem.storageUsedRatio?.let { ratio ->
                                    ColorOsStorageUsageBar(
                                        usedRatio = ratio,
                                        trackColor = palette.storageTrack,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(7.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Card 2: Model Card (with compact device photo thumbnail on right edge when uploaded)
            item(key = "coloros_model_card") {
                val subLine = remember(device, audioSpecs, watchSpecs, pcSpecs, cleanOs, cleanRole, cleanColor) {
                    DeviceDetailSpecSplitter.deduplicateParts(
                        listOf(
                            when {
                                isEarphones -> audioSpecs.formatCardSubtitle(device.waterResistance)
                                isSmartwatch -> watchSpecs.formatCardSubtitle(device.osRom, device.waterResistance)
                                isPc -> pcSpecs.formatCardSubtitle(device.soc, device.memoryStorage)
                                else -> cleanOs
                            },
                            cleanRole,
                            cleanColor,
                        ),
                    ).joinToString(" · ")
                }

                Surface(
                    shape = cardShape,
                    color = palette.card,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(cardShape)
                        .clickable {
                            haptics.selectionTick()
                            actions.onRequestArtworkMenu()
                        }
                        .testTag("detail_device_artwork"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = device.name,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontSize = 17.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    color = palette.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                if (cleanModel.isNotEmpty()) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(palette.pillBg)
                                            .padding(horizontal = 7.dp, vertical = 2.5.dp),
                                    ) {
                                        Text(
                                            text = cleanModel,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontWeight = FontWeight.Medium,
                                            ),
                                            color = palette.pillText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                            if (subLine.isNotEmpty()) {
                                Text(
                                    text = subLine,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        if (device.imagePath.isNotBlank()) {
                            DeviceArtwork(
                                imagePath = device.imagePath,
                                category = device.categoryEnum,
                                colorHex = device.colorHex,
                                contentDescription = "${device.name} の画像を変更",
                                containerWidth = 44.dp,
                                containerHeight = 54.dp,
                                silhouetteHeight = 36.dp,
                                imagePadding = 2.dp,
                                shape = RoundedCornerShape(10.dp),
                                containerColor = Color.Transparent,
                                showContainerWhenSilhouette = false,
                                decodeMaxSidePx = 512,
                            )
                        } else {
                            Icon(
                                imageVector = when (device.categoryEnum) {
                                    DeviceCategory.TABLET -> OsStyleIcons.TabletOutline
                                    DeviceCategory.EARPHONES -> AppIcons.Headphones
                                    DeviceCategory.SMARTWATCH -> AppIcons.Watch
                                    DeviceCategory.PC -> AppIcons.Laptop
                                    else -> OsStyleIcons.ColorOsPhoneOutline
                                },
                                contentDescription = "端末画像を設定",
                                tint = palette.iconTint,
                                modifier = Modifier.size(26.dp),
                            )
                        }
                    }
                }
            }

            if (isEarphones) {
                val card1ExcludedKeys = when {
                    audioSpecs.formatBluetoothLabel().isNotEmpty() -> setOf("bluetooth")
                    DeviceDetailSpecSplitter.cleanValue(audioSpecs.wiredTerminal).isNotEmpty() -> setOf("wired")
                    else -> setOf("subtype")
                }
                val primaryAudioTiles = audioSpecs.buildPrimaryTiles(
                    fallbackWater = device.waterResistance,
                    fallbackWeight = device.weight,
                ).filterNot { it.key in card1ExcludedKeys }
                val featuredAudioTiles = primaryAudioTiles.take(2)
                featuredAudioTiles.forEachIndexed { idx, tile ->
                    item(key = "coloros_audio_feature_$idx") {
                        Surface(
                            shape = cardShape,
                            color = palette.card,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 17.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = tile.value,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontSize = 17.5.sp,
                                            lineHeight = 23.sp,
                                            fontWeight = FontWeight.SemiBold,
                                        ),
                                        color = palette.textPrimary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = tile.label,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textSecondary,
                                    )
                                }
                                Icon(
                                    imageVector = AudioIcons.forSpecKey(tile.iconKey),
                                    contentDescription = null,
                                    tint = palette.iconTint,
                                    modifier = Modifier.size(26.dp),
                                )
                            }
                        }
                    }
                }

                // Remaining audio specs in ColorOS vertical stacked card (with icons)
                item(key = "coloros_vertical_specs_card") {
                    val excludedKeys = card1ExcludedKeys + featuredAudioTiles.map { it.key }.toSet()
                    val remainingSpecs = buildList<Triple<ImageVector, String, String>> {
                        audioDetailedRows
                            .filterNot { it.key in excludedKeys }
                            .forEach { add(Triple(AudioIcons.forSpecKey(it.iconKey), it.label, it.value)) }
                        if (cleanPrice.isNotEmpty()) add(Triple(AppIcons.Payments, "参考価格", cleanPrice))
                    }
                    if (remainingSpecs.isNotEmpty()) {
                        Surface(
                            shape = cardShape,
                            color = palette.card,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("coloros_vertical_specs_card"),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 18.dp),
                                verticalArrangement = Arrangement.spacedBy(18.dp),
                            ) {
                                remainingSpecs.forEach { (icon, label, value) ->
                                    ColorOsVerticalSpecBlock(
                                        icon = icon,
                                        label = label,
                                        lines = listOf(value),
                                        palette = palette,
                                    )
                                }
                            }
                        }
                    }
                }
            } else if (isSmartwatch) {
                val card1ExcludedKeys = when {
                    watchSpecs.formatCaseSummary().isNotEmpty() -> setOf("case")
                    watchSpecs.formatDisplaySummary(device.displaySpec).isNotEmpty() -> setOf("display")
                    else -> setOf("subtype")
                }
                val primaryWatchTiles = watchSpecs.buildPrimaryTiles(
                    fallbackOs = device.osRom,
                    fallbackDisplay = device.displaySpec,
                    fallbackBattery = device.battery,
                    fallbackWater = device.waterResistance,
                    fallbackWeight = device.weight,
                ).filterNot { it.key in card1ExcludedKeys }
                val featuredWatchTiles = primaryWatchTiles.take(2)
                featuredWatchTiles.forEachIndexed { idx, tile ->
                    item(key = "coloros_watch_feature_$idx") {
                        Surface(
                            shape = cardShape,
                            color = palette.card,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 17.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = tile.value,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontSize = 17.5.sp,
                                            lineHeight = 23.sp,
                                            fontWeight = FontWeight.SemiBold,
                                        ),
                                        color = palette.textPrimary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = tile.label,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textSecondary,
                                    )
                                }
                                Icon(
                                    imageVector = WatchIcons.forSpecKey(tile.iconKey),
                                    contentDescription = null,
                                    tint = palette.iconTint,
                                    modifier = Modifier.size(26.dp),
                                )
                            }
                        }
                    }
                }

                // Remaining smartwatch specs in ColorOS vertical stacked card (with icons)
                item(key = "coloros_vertical_specs_card") {
                    val excludedKeys = card1ExcludedKeys + featuredWatchTiles.map { it.key }.toSet()
                    val remainingSpecs = buildList<Triple<ImageVector, String, String>> {
                        watchDetailedRows
                            .filterNot { it.key in excludedKeys }
                            .forEach { add(Triple(WatchIcons.forSpecKey(it.iconKey), it.label, it.value)) }
                        if (cleanPrice.isNotEmpty()) add(Triple(AppIcons.Payments, "参考価格", cleanPrice))
                    }
                    if (remainingSpecs.isNotEmpty()) {
                        Surface(
                            shape = cardShape,
                            color = palette.card,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("coloros_vertical_specs_card"),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 18.dp),
                                verticalArrangement = Arrangement.spacedBy(18.dp),
                            ) {
                                remainingSpecs.forEach { (icon, label, value) ->
                                    ColorOsVerticalSpecBlock(
                                        icon = icon,
                                        label = label,
                                        lines = listOf(value),
                                        palette = palette,
                                    )
                                }
                            }
                        }
                    }
                }
            } else if (isPc) {
                val card1ExcludedKeys = if (pcSpecs.formatCompactMemoryStorage(device.memoryStorage).isNotEmpty()) {
                    setOf("mem_storage")
                } else {
                    setOf("subtype")
                }
                val primaryPcTiles = pcSpecs.buildPrimaryTiles(
                    fallbackSoc = device.soc,
                    fallbackMemoryStorage = device.memoryStorage,
                    fallbackDisplay = device.displaySpec,
                    fallbackOs = device.osRom,
                    fallbackWeight = device.weight,
                    fallbackBattery = device.battery,
                ).filterNot { it.key in card1ExcludedKeys }
                val featuredPcTiles = primaryPcTiles.take(2)
                featuredPcTiles.forEachIndexed { idx, tile ->
                    item(key = "coloros_pc_feature_$idx") {
                        Surface(
                            shape = cardShape,
                            color = palette.card,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 17.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = tile.value,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontSize = 17.5.sp,
                                            lineHeight = 23.sp,
                                            fontWeight = FontWeight.SemiBold,
                                        ),
                                        color = palette.textPrimary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = tile.label,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textSecondary,
                                    )
                                }
                                Icon(
                                    imageVector = PcIcons.forSpecKey(tile.iconKey),
                                    contentDescription = null,
                                    tint = palette.iconTint,
                                    modifier = Modifier.size(26.dp),
                                )
                            }
                        }
                    }
                }

                // Remaining PC specs in ColorOS vertical stacked card (with icons)
                item(key = "coloros_vertical_specs_card") {
                    val excludedKeys = card1ExcludedKeys + featuredPcTiles.map { it.key }.toSet()
                    val remainingSpecs = buildList<Triple<ImageVector, String, String>> {
                        pcDetailedRows
                            .filterNot { it.key in excludedKeys }
                            .forEach { add(Triple(PcIcons.forSpecKey(it.iconKey), it.label, it.value)) }
                        if (cleanPrice.isNotEmpty()) add(Triple(AppIcons.Payments, "参考価格", cleanPrice))
                    }
                    if (remainingSpecs.isNotEmpty()) {
                        Surface(
                            shape = cardShape,
                            color = palette.card,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("coloros_vertical_specs_card"),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 18.dp),
                                verticalArrangement = Arrangement.spacedBy(18.dp),
                            ) {
                                remainingSpecs.forEach { (icon, label, value) ->
                                    ColorOsVerticalSpecBlock(
                                        icon = icon,
                                        label = label,
                                        lines = listOf(value),
                                        palette = palette,
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                // Card 3: Processor (SoC) Card with refined 3-pin/side square IC icon
                item(key = "coloros_soc_card") {
                    Surface(
                        shape = cardShape,
                        color = palette.card,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 17.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = cleanSoc.ifEmpty { "—" },
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontSize = 17.5.sp,
                                        lineHeight = 23.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    color = palette.textPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "プロセッサ",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary,
                                )
                            }
                            Icon(
                                imageVector = OsStyleIcons.ColorOsCpuChip,
                                contentDescription = null,
                                tint = palette.iconTint,
                                modifier = Modifier.size(26.dp),
                            )
                        }
                    }
                }

                // Card 4: RAM Card with bottom-pin memory icon & subtle "RAM >" label
                item(key = "coloros_ram_card") {
                    val ramDisplay = parsedMem.ramPrimary.ifBlank {
                        if (parsedMem.storageLabel.isBlank()) {
                            DeviceDetailSpecSplitter.cleanValue(device.memoryStorage)
                        } else {
                            ""
                        }
                    }
                    Surface(
                        shape = cardShape,
                        color = palette.card,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 17.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = ramDisplay.ifEmpty { "—" },
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontSize = 17.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            fontFeatureSettings = "tnum",
                                        ),
                                        color = palette.textPrimary,
                                    )
                                    if (!parsedMem.ramExtension.isNullOrBlank()) {
                                        Text(
                                            text = "+",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = palette.textSecondary,
                                        )
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(palette.pillBg)
                                                .padding(horizontal = 7.dp, vertical = 2.5.dp),
                                        ) {
                                            Text(
                                                text = parsedMem.ramExtension,
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontFeatureSettings = "tnum",
                                                ),
                                                color = palette.pillText,
                                            )
                                        }
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = "RAM",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textSecondary,
                                    )
                                    Icon(
                                        imageVector = AppIcons.ChevronRight,
                                        contentDescription = null,
                                        tint = palette.textSecondary,
                                        modifier = Modifier.size(15.dp),
                                    )
                                }
                            }
                            Icon(
                                imageVector = OsStyleIcons.ColorOsRamChip,
                                contentDescription = null,
                                tint = palette.iconTint,
                                modifier = Modifier.size(26.dp),
                            )
                        }
                    }
                }

                // Native Japanese ColorOS 17 Vertical Stacked Specs Card (left-aligned label -> bold value blocks)
                item(key = "coloros_vertical_specs_card") {
                    val cameraLines = remember(cleanCameraRear, cleanCameraFront) {
                        buildList {
                            if (cleanCameraRear.isNotEmpty()) add("背面：$cleanCameraRear")
                            if (cleanCameraFront.isNotEmpty()) add("前面：$cleanCameraFront")
                        }
                    }
                    val batteryLines = remember(cleanBattery, cleanCharging) {
                        buildList {
                            if (cleanBattery.isNotEmpty()) add(cleanBattery)
                            if (cleanCharging.isNotEmpty()) add("充電：$cleanCharging")
                        }
                    }
                    val otherSpecs = remember(cleanSim, cleanFelica, cleanWeight, cleanSpeaker, cleanWater, cleanPrice) {
                        listOf(
                            Triple("sim", "SIM / eSIM", cleanSim),
                            Triple("felica", "FeliCa", cleanFelica),
                            Triple("weight", "重さ", cleanWeight),
                            Triple("speaker", "スピーカー", cleanSpeaker),
                            Triple("water", "防水・防塵", cleanWater),
                            Triple("price", "参考価格", cleanPrice),
                        ).filter { it.third.isNotEmpty() }
                    }

                    val hasAnyVerticalSpec = cameraLines.isNotEmpty() ||
                        batteryLines.isNotEmpty() ||
                        cleanDisplay.isNotEmpty() ||
                        otherSpecs.isNotEmpty()

                    if (hasAnyVerticalSpec) {
                        Surface(
                            shape = cardShape,
                            color = palette.card,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("coloros_vertical_specs_card"),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 18.dp),
                                verticalArrangement = Arrangement.spacedBy(18.dp),
                            ) {
                                // Camera block (always shown if populated, tappable to edit)
                                if (cameraLines.isNotEmpty()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable {
                                                haptics.selectionTick()
                                                actions.onEdit()
                                            },
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        verticalAlignment = Alignment.Top,
                                    ) {
                                        Icon(
                                            imageVector = AppIcons.PhotoCamera,
                                            contentDescription = null,
                                            tint = palette.iconTint,
                                            modifier = Modifier
                                                .padding(top = 2.dp)
                                                .size(18.dp),
                                        )
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                            ) {
                                                Text(
                                                    text = "カメラ",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = palette.textSecondary,
                                                )
                                                Icon(
                                                    imageVector = AppIcons.ChevronRight,
                                                    contentDescription = null,
                                                    tint = palette.textSecondary,
                                                    modifier = Modifier.size(15.dp),
                                                )
                                            }
                                            cameraLines.forEach { line ->
                                                Text(
                                                    text = line,
                                                    style = MaterialTheme.typography.titleSmall.copy(
                                                        fontSize = 15.5.sp,
                                                        lineHeight = 22.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        fontFeatureSettings = "tnum",
                                                    ),
                                                    color = palette.textPrimary,
                                                )
                                            }
                                        }
                                    }
                                }

                                // Battery + Charging vertical block
                                if (batteryLines.isNotEmpty()) {
                                    ColorOsVerticalSpecBlock(
                                        icon = mobileSpecIconForKey("battery", device.categoryEnum),
                                        label = "バッテリー",
                                        lines = batteryLines,
                                        palette = palette,
                                    )
                                }

                                // Display vertical block
                                if (cleanDisplay.isNotEmpty()) {
                                    ColorOsVerticalSpecBlock(
                                        icon = mobileSpecIconForKey("display", device.categoryEnum),
                                        label = "ディスプレイ",
                                        lines = listOf(cleanDisplay),
                                        palette = palette,
                                    )
                                }

                                // Other major hardware items with icons in matching vertical rhythm
                                otherSpecs.forEach { (key, label, value) ->
                                    ColorOsVerticalSpecBlock(
                                        icon = mobileSpecIconForKey(key, device.categoryEnum),
                                        label = label,
                                        lines = listOf(value),
                                        palette = palette,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Subtle AI Missing Specs Completion (ONLY when AI is enabled and core fields are missing)
            item(key = "coloros_ai_complete") {
                AnimatedVisibility(
                    visible = state.aiEnabled && (state.hasMissingSpecs || state.isAiCompleting),
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    if (state.isAiCompleting) {
                        SubtleAiCompletingRow(
                            statusText = state.aiStatusMessage ?: "不足スペックを取得中…",
                            onCancel = actions.onCancelAiComplete,
                            containerColor = palette.card,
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
                                containerColor = palette.card,
                                contentColor = palette.textPrimary,
                                borderColor = palette.divider,
                                modifier = Modifier.testTag("detail_ai_complete_button"),
                            )
                        }
                    }
                }
            }

            // Effective Cost Card (when available)
            state.costSummary?.let { cost ->
                item(key = "coloros_effective_cost") {
                    Surface(
                        shape = cardShape,
                        color = palette.card,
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
                            Text(
                                text = "実質コスト",
                                style = MaterialTheme.typography.bodySmall,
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
                                        color = Color(0xFF4F8DFF),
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

            // Memos Card
            item(key = "coloros_memos") {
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
                    Surface(
                        shape = cardShape,
                        color = palette.card,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            memos.forEachIndexed { idx, (label, body, mono) ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 18.dp, vertical = 14.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(label, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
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
            item(key = "coloros_primary_actions") {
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
                        color = palette.card,
                        contentColor = palette.textPrimary,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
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
                        containerColor = palette.card,
                        contentColor = palette.textPrimary,
                        modifier = Modifier.testTag("detail_edit_action"),
                    )
                }
            }

            // ColorOS Management & Actions Card (single card with hairline 0.08f dividers)
            item(key = "coloros_actions_card") {
                val actionRows = buildList<Triple<String, String, () -> Unit>> {
                    add(Triple("画像カードで書き出し・共有", "detail_export_image_action", actions.onRequestExportImage))
                    add(
                        Triple(
                            if (device.imagePath.isBlank()) "端末画像を追加" else "端末画像を変更",
                            "detail_change_image_button",
                            actions.onRequestArtworkMenu,
                        ),
                    )
                    if (device.hasLocalPhotoImage) {
                        add(Triple("背景を切り抜く", "detail_cutout_image_button", actions.onRequestCutout))
                    }
                    // Exclusive to ColorOS 17 style
                    add(
                        Triple(
                            "ヒーロー背景を変更",
                            "coloros_change_hero_bg_row",
                            actions.onRequestColorOsHeroBgPicker,
                        ),
                    )
                    add(Triple("端末を複製", "detail_duplicate_action", actions.onDuplicate))
                }
                Surface(
                    shape = cardShape,
                    color = palette.card,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        actionRows.forEachIndexed { idx, (label, tag, onClick) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        haptics.selectionTick()
                                        onClick()
                                    }
                                    .padding(horizontal = 18.dp, vertical = 15.dp)
                                    .testTag(tag),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Medium,
                                    ),
                                    color = palette.textPrimary,
                                )
                                Icon(
                                    imageVector = AppIcons.ChevronRight,
                                    contentDescription = null,
                                    tint = palette.iconTint,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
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
 * Renders either the user's custom ColorOS 17 hero photo (with black scrim for legibility)
 * or seamlessly falls back to the vibrant default fluid orb gradient when unset or missing.
 */
@Composable
internal fun ColorOsHeroBannerBackground(
    customBgPath: String,
    scrimAlpha: Float,
    modifier: Modifier = Modifier,
) {
    val loadedBitmap by produceState<ImageBitmap?>(initialValue = null, key1 = customBgPath) {
        value = if (customBgPath.isBlank()) {
            null
        } else {
            DeviceImageProcessor.loadBitmapFromFile(
                path = customBgPath,
                maxSidePx = DeviceImageProcessor.COLOROS_HERO_MAX_SIDE_PX,
            )?.asImageBitmap()
        }
    }

    Box(modifier = modifier) {
        val customBmp = loadedBitmap
        if (customBmp != null) {
            Image(
                bitmap = customBmp,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            // Adjustable dark scrim + subtle vertical readability vignette
            val safeAlpha = scrimAlpha.coerceIn(0f, 0.75f)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = (safeAlpha * 0.85f).coerceIn(0f, 0.75f)),
                                Color.Black.copy(alpha = safeAlpha),
                                Color.Black.copy(alpha = (safeAlpha * 1.1f).coerceIn(0f, 0.80f)),
                            ),
                        ),
                    ),
            )
        } else {
            ColorOsFluidOrbCanvas(modifier = Modifier.fillMaxSize())
        }
    }
}

/**
 * ColorOS 17 dedicated geometric title renderer.
 * Always renders the device name intact (never splitting model numbers like "iPhone 16 Pro")
 * with adaptive font sizing across short and long gadget names.
 */
@Composable
internal fun ColorOsTitleText(
    osHeadline: String,
    osSubtitle: String,
    compact: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val cleanTitle = osHeadline.trim()
    val titleFontSize = when {
        compact && cleanTitle.length > 18 -> 20.sp
        compact && cleanTitle.length > 12 -> 24.sp
        compact -> 27.sp
        cleanTitle.length > 20 -> 23.sp
        cleanTitle.length > 13 -> 28.sp
        else -> 34.sp
    }
    val titleLineHeight = when {
        compact && cleanTitle.length > 18 -> 25.sp
        compact && cleanTitle.length > 12 -> 29.sp
        compact -> 32.sp
        cleanTitle.length > 20 -> 29.sp
        cleanTitle.length > 13 -> 34.sp
        else -> 40.sp
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp),
    ) {
        Text(
            text = cleanTitle,
            style = MaterialTheme.typography.displaySmall.copy(
                fontFamily = ColorOsTitleFontFamily,
                fontSize = titleFontSize,
                lineHeight = titleLineHeight,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.4.sp,
            ),
            color = Color.White,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (osSubtitle.isNotBlank()) {
            Text(
                text = osSubtitle,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = ColorOsTitleFontFamily,
                    fontSize = if (compact) 13.sp else 14.5.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.25.sp,
                    fontFeatureSettings = "tnum",
                ),
                color = Color.White.copy(alpha = 0.88f),
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Luminous frosted glass pill badge matching ColorOS 17's "Version up to date" pill.
 */
@Composable
internal fun ColorOsGlassStatusPill(
    text: String,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val glassFill = Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.25f),
            Color.White.copy(alpha = 0.16f),
        ),
    )
    val glassRim = Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.62f),
            Color.White.copy(alpha = 0.16f),
            Color.White.copy(alpha = 0.38f),
        ),
    )
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(glassFill)
            .border(width = 0.9.dp, brush = glassRim, shape = CircleShape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 24.dp, vertical = 10.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(
                fontFamily = ColorOsTitleFontFamily,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.2.sp,
                fontFeatureSettings = "tnum",
            ),
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ColorOsVerticalSpecBlock(
    icon: ImageVector,
    label: String,
    lines: List<String>,
    palette: ColorOsPalette,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = palette.iconTint,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(18.dp),
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary,
            )
            lines.forEach { line ->
                Text(
                    text = line,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 15.5.sp,
                        lineHeight = 22.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = "tnum",
                    ),
                    color = palette.textPrimary,
                )
            }
        }
    }
}

@Composable
private fun ColorOsCircleActionButton(
    icon: ImageVector,
    contentDescription: String,
    palette: ColorOsPalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    IconButton(
        onClick = onClick,
        modifier = modifier,
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(palette.topCircleBg)
                .border(0.8.dp, palette.topCircleBorder, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = palette.textPrimary,
                modifier = Modifier.size(19.dp),
            )
        }
    }
}

/**
 * Dimensional overlapping fluid orb gradient inspired by ColorOS 17:
 * Deep navy (#17133B) -> indigo violet (#5B49A8) -> vivid magenta (#C94FA0)
 * -> glowing orange & golden amber (#FF6B1A / #FF9F38) with silky luminous rim curves.
 */
@Composable
private fun ColorOsFluidOrbCanvas(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        // 1. Rich midnight navy-indigo foundation
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color(0xFF17133B),
                    Color(0xFF231D58),
                    Color(0xFF141036),
                ),
                start = Offset(0f, 0f),
                end = Offset(w, h),
            ),
        )

        // 2. Soft diagonal upper atmospheric indigo-violet light sweep
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFF8C72D8).copy(alpha = 0.62f),
                    Color(0xFF5B49A8).copy(alpha = 0.34f),
                    Color.Transparent,
                ),
                center = Offset(w * 0.25f, h * 0.26f),
                radius = w * 0.72f,
            ),
            radius = w * 0.72f,
            center = Offset(w * 0.25f, h * 0.26f),
        )

        // 3. Large hero translucent orb (upper-right / center-right): violet -> magenta -> fiery orange-gold
        val heroCenter = Offset(w * 0.70f, h * 0.44f)
        val heroRadius = w * 0.56f
        drawCircle(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.00f to Color(0xFFFFB24A),
                    0.34f to Color(0xFFFF6B1A),
                    0.66f to Color(0xFFC94FA0),
                    0.88f to Color(0xFF6B54BA).copy(alpha = 0.78f),
                    1.00f to Color(0xFF47378F).copy(alpha = 0.12f),
                ),
                center = Offset(w * 0.76f, h * 0.62f),
                radius = heroRadius * 1.15f,
            ),
            radius = heroRadius,
            center = heroCenter,
        )
        // Silky translucent luminous rim arc on upper-right orb
        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color(0xFFD6C2FF).copy(alpha = 0.52f),
                    Color(0xFFFF9F38).copy(alpha = 0.40f),
                    Color.Transparent,
                ),
                start = Offset(heroCenter.x - heroRadius, heroCenter.y - heroRadius),
                end = Offset(heroCenter.x + heroRadius, heroCenter.y + heroRadius),
            ),
            radius = heroRadius,
            center = heroCenter,
            style = Stroke(width = 1.4.dp.toPx()),
        )

        // 4. Overlapping lower-left glowing amber -> coral orange -> rose violet orb
        val leftOrbCenter = Offset(w * 0.26f, h * 0.90f)
        val leftOrbRadius = w * 0.52f
        drawCircle(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.00f to Color(0xFFFF9F38),
                    0.38f to Color(0xFFFF6B1A),
                    0.72f to Color(0xFFD25596),
                    0.94f to Color(0xFF7D63C9).copy(alpha = 0.72f),
                    1.00f to Color(0xFF4A3B9A).copy(alpha = 0.10f),
                ),
                center = Offset(w * 0.20f, h * 0.76f),
                radius = leftOrbRadius * 1.12f,
            ),
            radius = leftOrbRadius,
            center = leftOrbCenter,
        )
        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color(0xFFFFD18A).copy(alpha = 0.62f),
                    Color(0xFFFF8838).copy(alpha = 0.22f),
                    Color.Transparent,
                ),
                start = Offset(leftOrbCenter.x - leftOrbRadius * 0.5f, leftOrbCenter.y - leftOrbRadius),
                end = Offset(leftOrbCenter.x + leftOrbRadius, leftOrbCenter.y + leftOrbRadius * 0.4f),
            ),
            radius = leftOrbRadius,
            center = leftOrbCenter,
            style = Stroke(width = 1.3.dp.toPx()),
        )

        // 5. Lower-right layered lavender-indigo translucent sheen wave
        drawOval(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color(0xFFB59CF2).copy(alpha = 0.56f),
                    Color(0xFF6B54C4).copy(alpha = 0.44f),
                    Color(0xFF423494).copy(alpha = 0.24f),
                ),
                start = Offset(w * 0.28f, h * 0.64f),
                end = Offset(w * 1.05f, h * 1.08f),
            ),
            topLeft = Offset(w * 0.26f, h * 0.64f),
            size = Size(w * 0.92f, h * 0.64f),
        )
    }
}

@Composable
private fun ColorOsStorageUsageBar(
    usedRatio: Float,
    trackColor: Color,
    modifier: Modifier = Modifier,
) {
    val clamped = usedRatio.coerceIn(0.04f, 1f)
    val primaryFraction = (clamped * 0.22f).coerceAtLeast(0.03f)
    val skyFraction = (clamped * 0.26f).coerceAtLeast(0.03f)
    val lightFraction = (clamped - primaryFraction - skyFraction).coerceAtLeast(0.02f)

    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(trackColor),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth(clamped)
                .fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(1.5.dp),
        ) {
            Box(
                modifier = Modifier
                    .weight(primaryFraction)
                    .fillMaxSize()
                    .background(Color(0xFF2D5BFF)),
            )
            Box(
                modifier = Modifier
                    .weight(skyFraction)
                    .fillMaxSize()
                    .background(Color(0xFF3E9BFF)),
            )
            Box(
                modifier = Modifier
                    .weight(lightFraction)
                    .fillMaxSize()
                    .background(Color(0xFFBAC8E6)),
            )
        }
    }
}
