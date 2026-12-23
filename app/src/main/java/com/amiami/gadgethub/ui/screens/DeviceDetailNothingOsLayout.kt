package com.amiami.gadgethub.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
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
import com.amiami.gadgethub.ui.components.segmentedItemShape
import com.amiami.gadgethub.ui.haptics.rememberAppHaptics
import com.amiami.gadgethub.ui.icons.AppIcons
import com.amiami.gadgethub.ui.icons.AudioIcons
import com.amiami.gadgethub.ui.icons.DotMatrixText
import com.amiami.gadgethub.ui.icons.OsStyleIcons
import com.amiami.gadgethub.ui.icons.PcIcons
import com.amiami.gadgethub.ui.icons.WatchIcons
import com.amiami.gadgethub.ui.theme.JetBrainsMonoFontFamily
import com.amiami.gadgethub.ui.theme.LocalIsDarkTheme
import com.amiami.gadgethub.util.DateUtils
import com.amiami.gadgethub.util.DeviceDetailSpecSplitter
import com.amiami.gadgethub.util.EffectiveCostCalculator

private data class NothingPalette(
    val background: Color,
    val card: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val iconTint: Color,
    val topBarActionTint: Color,
    val accentDot: Color,
)

@Composable
internal fun DeviceDetailNothingOsLayout(
    state: DeviceDetailLayoutState,
    actions: DeviceDetailLayoutActions,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val haptics = rememberAppHaptics()
    val device = state.device

    val palette = remember(isDark, state.pureBlackDark) {
        if (isDark) {
            NothingPalette(
                background = if (state.pureBlackDark) Color(0xFF000000) else Color(0xFF141416),
                card = Color(0xFF262629),
                textPrimary = Color(0xFFF5F5F7),
                textSecondary = Color(0xFF9E9EA6),
                iconTint = Color(0xFFE0E0E5),
                topBarActionTint = Color(0xFFB8B8C0),
                accentDot = Color(0xFFE1262A),
            )
        } else {
            NothingPalette(
                background = Color(0xFFF0F0F2),
                card = Color(0xFFFFFFFF),
                textPrimary = Color(0xFF121215),
                textSecondary = Color(0xFF686870),
                iconTint = Color(0xFF222228),
                topBarActionTint = Color(0xFF4C4C54),
                accentDot = Color(0xFFD9262A),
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
    val (osHeadline, _) = remember(device, audioSpecs, watchSpecs, pcSpecs) {
        when {
            isEarphones -> {
                val topTitle = audioSpecs.formatShortBluetoothLabel()
                    .ifEmpty { audioSpecs.subtypeShortLabel }
                    .ifEmpty { "AUDIO" }
                topTitle to ""
            }

            isSmartwatch -> {
                val topTitle = watchSpecs.watchOsLabel
                    .ifEmpty { DeviceDetailSpecSplitter.cleanValue(device.osRom) }
                    .ifEmpty { "WATCH" }
                topTitle to ""
            }

            isPc -> {
                val topTitle = pcSpecs.osLabel
                    .ifEmpty { DeviceDetailSpecSplitter.cleanValue(device.osRom) }
                    .ifEmpty { pcSpecs.subtypeShortLabel }
                    .ifEmpty { "PC" }
                topTitle to ""
            }

            else -> DeviceDetailSpecSplitter.resolveHeroOsHeadline(device)
        }
    }
    val secondaryRomLabel = remember(device.osRom, audioSpecs, watchSpecs, pcSpecs) {
        when {
            isEarphones -> audioSpecs.formatHeroHeadline()
            isSmartwatch -> watchSpecs.formatCaseSummary().ifEmpty { watchSpecs.subtypeShortLabel }
            isPc -> pcSpecs.subtypeLabel.ifEmpty { pcSpecs.formatCompactCpuLabel(device.soc) }
            else -> DeviceDetailSpecSplitter.extractSecondaryRom(device.osRom)
        }
    }
    val osLines = remember(osHeadline, isEarphones, isSmartwatch, isPc) {
        if (isEarphones) {
            listOf(osHeadline)
        } else {
            DeviceDetailSpecSplitter.splitOsBrandAndVersion(osHeadline)
        }
    }
    val cleanSoc = remember(device.soc) { DeviceDetailSpecSplitter.cleanValue(device.soc) }
    val cleanDisplay = remember(device.displaySpec) { DeviceDetailSpecSplitter.cleanValue(device.displaySpec) }
    val cleanBattery = remember(device.battery) { DeviceDetailSpecSplitter.cleanValue(device.battery) }
    val cleanCharging = remember(device.charging) { DeviceDetailSpecSplitter.cleanValue(device.charging) }
    val cleanCameraRear = remember(device.cameraRear) { DeviceDetailSpecSplitter.formatCompactCameraSpec(device.cameraRear) }
    val cleanCameraFront = remember(device.cameraFront) { DeviceDetailSpecSplitter.formatCompactCameraSpec(device.cameraFront) }
    val cleanSpeaker = remember(device.speaker) { DeviceDetailSpecSplitter.cleanValue(device.speaker) }
    val cleanWeight = remember(device.weight) { DeviceDetailSpecSplitter.cleanValue(device.weight) }
    val cleanSim = remember(device.simInfo) { DeviceDetailSpecSplitter.cleanSimValue(device.simInfo) }
    val cleanFelica = remember(device.felicaSupport) { DeviceDetailSpecSplitter.cleanValue(device.felicaSupport) }
    val cleanWater = remember(device.waterResistance) { DeviceDetailSpecSplitter.cleanValue(device.waterResistance) }
    val cleanPrice = remember(device.referencePrice) { DeviceDetailSpecSplitter.formatPriceDisplay(device.referencePrice) }
    val cleanModel = remember(device.modelNumber) { DeviceDetailSpecSplitter.cleanValue(device.modelNumber) }
    val cleanColor = remember(device.colorName) { DeviceDetailSpecSplitter.cleanValue(device.colorName) }
    val cleanRole = remember(device.role) { DeviceDetailSpecSplitter.cleanValue(device.role) }
    val cleanReturnDate = remember(device.returnDueDate) {
        DeviceDetailSpecSplitter.cleanReturnDate(device.returnDueDate)
    }

    val cameraDisplayText = remember(cleanCameraRear, cleanCameraFront) {
        buildList {
            if (cleanCameraRear.isNotEmpty()) add("背面\u00A0$cleanCameraRear")
            if (cleanCameraFront.isNotEmpty()) add("前面\u00A0$cleanCameraFront")
        }.joinToString("\n")
    }

    val returnLabel = remember(cleanReturnDate) {
        if (cleanReturnDate.isBlank()) {
            ""
        } else {
            val remaining = DateUtils.daysUntilIsoDate(cleanReturnDate)
            if (remaining != null && remaining >= 0) {
                "返却 ${cleanReturnDate.replace("-", "/")}（あと${remaining}日）"
            } else {
                "返却 ${cleanReturnDate.replace("-", "/")}"
            }
        }
    }

    val bottomLeftMeta = remember(device.statusEnum, cleanModel, returnLabel) {
        buildList {
            add(device.statusEnum.label)
            if (returnLabel.isNotEmpty()) {
                add(returnLabel)
            } else if (cleanModel.isNotEmpty()) {
                add(cleanModel)
            }
        }.joinToString(" · ")
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
            .testTag("detail_layout_nothing_os"),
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
                top = 4.dp,
                bottom = state.bottomContentPadding,
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Minimal flat top bar with generous spacing & quiet action icons
            item(key = "nothing_topbar") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ExpressiveTopBarIconButton(
                            icon = AppIcons.ArrowBack,
                            contentDescription = "戻る",
                            onClick = actions.onBack,
                            containerColor = palette.card,
                            contentColor = palette.textPrimary,
                            modifier = Modifier.testTag("detail_back_button"),
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ExpressiveTopBarIconButton(
                                icon = AppIcons.Share,
                                contentDescription = "画像カードで共有",
                                onClick = actions.onRequestExportImage,
                                containerColor = palette.card,
                                contentColor = palette.topBarActionTint,
                                iconSize = 18.dp,
                                modifier = Modifier.testTag("detail_share_action"),
                            )
                            ExpressiveTopBarIconButton(
                                icon = AppIcons.Style,
                                contentDescription = "表示スタイルを変更",
                                onClick = actions.onRequestStylePicker,
                                containerColor = palette.card,
                                contentColor = palette.topBarActionTint,
                                iconSize = 18.dp,
                                modifier = Modifier.testTag("detail_style_action"),
                            )
                        }
                    }

                    Text(
                        text = "デバイス情報",
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontSize = 32.sp,
                            lineHeight = 38.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.5).sp,
                        ),
                        color = palette.textPrimary,
                        modifier = Modifier.padding(start = 4.dp, end = 4.dp, bottom = 2.dp),
                    )
                }
            }

            // Native-style 3-piece connected Bento Hero (Canvas sculpted silhouette + 3 exact hit zones)
            item(key = "nothing_bento_hero") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(254.dp)
                        .testTag("nothing_connected_bento"),
                ) {
                    // Sculpted connected background shape (Left-top & Left-bottom bridged seamlessly + Right tall card)
                    NothingConnectedBentoCanvas(
                        cardColor = palette.card,
                        modifier = Modifier.fillMaxSize(),
                    )

                    // Interactive content overlay aligned cleanly to the 3 sculpted zones
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        // Left column: Top-left (OS / Red Dot) + Bottom-left (Status / Device Name)
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        ) {
                            // Top-left interactive zone (OS / ROM + signature red dot)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp, bottomStart = 20.dp, bottomEnd = 20.dp))
                                    .clickable {
                                        haptics.selectionTick()
                                        actions.onRequestStatusMenu()
                                    }
                                    .padding(start = 18.dp, end = 16.dp, top = 18.dp, bottom = 16.dp),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(bottom = 14.dp),
                                    verticalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    DotMatrixText(
                                        text = osHeadline,
                                        explicitLines = osLines,
                                        color = palette.textPrimary,
                                        dotSize = 1.65.dp,
                                        dotGap = 0.88.dp,
                                        maxCharsPerLine = 12,
                                        maxLines = 2,
                                        fallbackStyle = TextStyle(
                                            fontSize = 17.sp,
                                            lineHeight = 22.sp,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                    )
                                    if (secondaryRomLabel.isNotEmpty()) {
                                        Text(
                                            text = secondaryRomLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 11.5.sp,
                                                lineHeight = 14.sp,
                                                fontWeight = FontWeight.Medium,
                                            ),
                                            color = palette.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }

                                // Iconic Nothing red accent dot at bottom-left
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .size(7.5.dp)
                                        .clip(CircleShape)
                                        .background(palette.accentDot),
                                )
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            // Bottom-left interactive zone (quiet status + bold device name)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 26.dp, bottomEnd = 26.dp))
                                    .clickable {
                                        haptics.selectionTick()
                                        actions.onEdit()
                                    }
                                    .padding(start = 18.dp, end = 16.dp, top = 14.dp, bottom = 18.dp),
                            ) {
                                Column(
                                    modifier = Modifier.align(Alignment.BottomStart),
                                    verticalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    Text(
                                        text = bottomLeftMeta,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFeatureSettings = "tnum",
                                        ),
                                        color = palette.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = device.name,
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontSize = 19.sp,
                                            lineHeight = 23.sp,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = palette.textPrimary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }

                        // Right tall interactive zone (Device photo / monochrome Glyph-style silhouette)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(26.dp))
                                .clickable {
                                    haptics.selectionTick()
                                    actions.onRequestArtworkMenu()
                                }
                                .padding(14.dp)
                                .testTag("detail_device_artwork"),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (device.imagePath.isNotBlank()) {
                                DeviceArtwork(
                                    imagePath = device.imagePath,
                                    category = device.categoryEnum,
                                    colorHex = device.colorHex,
                                    contentDescription = "${device.name} の画像を変更",
                                    containerWidth = 150.dp,
                                    containerHeight = 216.dp,
                                    silhouetteHeight = 144.dp,
                                    imagePadding = 2.dp,
                                    shape = RoundedCornerShape(16.dp),
                                    containerColor = Color.Transparent,
                                    showContainerWhenSilhouette = false,
                                    decodeMaxSidePx = 1024,
                                )
                            } else {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    if (isEarphones) {
                                        Icon(
                                            imageVector = AppIcons.Headphones,
                                            contentDescription = "オーディオ画像を追加",
                                            tint = palette.textPrimary.copy(alpha = 0.65f),
                                            modifier = Modifier.size(64.dp),
                                        )
                                    } else if (isSmartwatch) {
                                        Icon(
                                            imageVector = AppIcons.Watch,
                                            contentDescription = "スマートウォッチ画像を追加",
                                            tint = palette.textPrimary.copy(alpha = 0.65f),
                                            modifier = Modifier.size(64.dp),
                                        )
                                    } else if (isPc) {
                                        Icon(
                                            imageVector = AppIcons.Laptop,
                                            contentDescription = "PC画像を追加",
                                            tint = palette.textPrimary.copy(alpha = 0.65f),
                                            modifier = Modifier.size(64.dp),
                                        )
                                    } else {
                                        NothingMonochromeDeviceGraphic(
                                            isTablet = device.categoryEnum == DeviceCategory.TABLET,
                                            strokeColor = palette.textPrimary.copy(alpha = 0.28f),
                                            accentColor = palette.textPrimary.copy(alpha = 0.72f),
                                            redDotColor = palette.accentDot,
                                            modifier = Modifier.size(width = 96.dp, height = 170.dp),
                                        )
                                    }
                                    Text(
                                        text = "画像を追加",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textSecondary,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (state.aiEnabled && device.isAiDraft) {
                item(key = "nothing_ai_draft") {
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
                item(key = "nothing_bluetooth_companion") {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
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
                                .padding(horizontal = 16.dp, vertical = 12.dp),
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
                                text = if (state.companionLink != null) "変更" else "設定",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.textSecondary,
                            )
                        }
                    }
                }
            }

            // 2×3 Hardware Spec Grid
            item(key = "nothing_spec_grid") {
                if (isEarphones) {
                    val gridTiles = audioPrimaryTiles.take(6)
                    if (gridTiles.isNotEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(24.dp))
                                .background(palette.background),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            gridTiles.chunked(2).forEach { pair ->
                                val left = pair[0]
                                val right = pair.getOrNull(1)
                                NothingSpecGridRow(
                                    leftIcon = AudioIcons.forSpecKey(left.iconKey),
                                    leftLabel = left.label,
                                    leftValue = left.value,
                                    rightIcon = right?.let { AudioIcons.forSpecKey(it.iconKey) } ?: AppIcons.Headphones,
                                    rightLabel = right?.label ?: "装着形式",
                                    rightValue = right?.value ?: audioSpecs.fitTypeLabel.ifEmpty { audioSpecs.subtypeShortLabel.ifEmpty { "—" } },
                                    palette = palette,
                                )
                            }
                        }
                    }
                } else if (isSmartwatch) {
                    val gridTiles = watchPrimaryTiles.take(6)
                    if (gridTiles.isNotEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(24.dp))
                                .background(palette.background),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            gridTiles.chunked(2).forEach { pair ->
                                val left = pair[0]
                                val right = pair.getOrNull(1)
                                NothingSpecGridRow(
                                    leftIcon = WatchIcons.forSpecKey(left.iconKey),
                                    leftLabel = left.label,
                                    leftValue = left.value,
                                    rightIcon = right?.let { WatchIcons.forSpecKey(it.iconKey) } ?: AppIcons.Watch,
                                    rightLabel = right?.label ?: "ケース",
                                    rightValue = right?.value ?: watchSpecs.formatCaseSummary().ifEmpty { watchSpecs.subtypeShortLabel.ifEmpty { "—" } },
                                    palette = palette,
                                )
                            }
                        }
                    }
                } else if (isPc) {
                    val gridTiles = pcPrimaryTiles.take(6)
                    if (gridTiles.isNotEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(24.dp))
                                .background(palette.background),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            gridTiles.chunked(2).forEach { pair ->
                                val left = pair[0]
                                val right = pair.getOrNull(1)
                                NothingSpecGridRow(
                                    leftIcon = PcIcons.forSpecKey(left.iconKey),
                                    leftLabel = left.label,
                                    leftValue = left.value,
                                    rightIcon = right?.let { PcIcons.forSpecKey(it.iconKey) } ?: AppIcons.Laptop,
                                    rightLabel = right?.label ?: "タイプ",
                                    rightValue = right?.value ?: pcSpecs.subtypeShortLabel.ifEmpty { "—" },
                                    palette = palette,
                                )
                            }
                        }
                    }
                } else {
                    val ramValue = parsedMem.formattedRam.ifBlank {
                        if (parsedMem.storageLabel.isBlank()) {
                            DeviceDetailSpecSplitter.cleanValue(device.memoryStorage)
                        } else {
                            ""
                        }
                    }
                    val storageValue = parsedMem.storageLabel

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .background(palette.background),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        NothingSpecGridRow(
                            leftIcon = OsStyleIcons.CpuChip,
                            leftLabel = "プロセッサ",
                            leftValue = cleanSoc.ifEmpty { "—" },
                            rightIcon = OsStyleIcons.DualLensCamera,
                            rightLabel = "カメラ",
                            rightValue = cameraDisplayText.ifEmpty { "—" },
                            rightOnClick = {
                                haptics.selectionTick()
                                actions.onEdit()
                            },
                            rightTestTag = "nothing_spec_camera_cell",
                            palette = palette,
                        )
                        NothingSpecGridRow(
                            leftIcon = OsStyleIcons.RamModule,
                            leftLabel = "RAM",
                            leftValue = ramValue.ifEmpty { "—" },
                            rightIcon = OsStyleIcons.StorageGrid,
                            rightLabel = "ストレージ",
                            rightValue = storageValue.ifEmpty { "—" },
                            palette = palette,
                        )
                        NothingSpecGridRow(
                            leftIcon = OsStyleIcons.BatteryCapsule,
                            leftLabel = "バッテリー",
                            leftValue = cleanBattery.ifEmpty { "—" },
                            rightIcon = if (device.categoryEnum == DeviceCategory.TABLET) {
                                OsStyleIcons.TabletOutline
                            } else {
                                OsStyleIcons.PunchHoleDisplay
                            },
                            rightLabel = "画面",
                            rightValue = cleanDisplay.ifEmpty { "—" },
                            palette = palette,
                        )
                    }
                }
            }

            // Subtle AI Missing Specs Completion (ONLY when AI is enabled and core fields are missing)
            item(key = "nothing_ai_complete") {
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
                                borderColor = palette.textSecondary.copy(alpha = 0.22f),
                                modifier = Modifier.testTag("detail_ai_complete_button"),
                            )
                        }
                    }
                }
            }

            // Optional Effective Cost card
            state.costSummary?.let { cost ->
                item(key = "nothing_effective_cost") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        NothingSectionHeader("実質コスト", palette)
                        Surface(
                            shape = RoundedCornerShape(24.dp),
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
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "実質総額",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = palette.textSecondary,
                                        )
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
                                        Text(
                                            text = "実質月額（目安）",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = palette.textSecondary,
                                        )
                                        Text(
                                            text = "${EffectiveCostCalculator.formatYen(cost.monthlyCostYen)}/月",
                                            style = MaterialTheme.typography.titleLarge.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontFeatureSettings = "tnum",
                                            ),
                                            color = palette.textPrimary,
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
            }

            // Lower Grouped Detail List ("デバイスの詳細", matching native Nothing OS structure)
            item(key = "nothing_device_details_group") {
                if (isEarphones) {
                    val primaryKeys = audioPrimaryTiles.take(6).map { it.key }.toSet()
                    val audioRows = buildList<Pair<String, String>> {
                        audioDetailedRows
                            .filterNot { it.key in primaryKeys }
                            .forEach { add(it.label to it.value) }
                        if (cleanPrice.isNotEmpty()) add("参考価格" to cleanPrice)
                        if (cleanRole.isNotEmpty()) add("用途・役割" to cleanRole)
                        if (cleanColor.isNotEmpty()) add("カラー" to cleanColor)
                        if (returnLabel.isNotEmpty()) add("返却予定" to returnLabel)
                    }
                    if (audioRows.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            NothingSectionHeader("オーディオの詳細", palette)
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                audioRows.forEachIndexed { idx, (label, value) ->
                                    Surface(
                                        shape = segmentedItemShape(
                                            index = idx,
                                            count = audioRows.size,
                                            outerRadius = 24.dp,
                                            innerRadius = 4.dp,
                                        ),
                                        color = palette.card,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 18.dp, vertical = 14.dp),
                                            verticalArrangement = Arrangement.spacedBy(3.dp),
                                        ) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                                                color = palette.textPrimary,
                                            )
                                            Text(
                                                text = value,
                                                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                                color = palette.textSecondary,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else if (isSmartwatch) {
                    val primaryKeys = watchPrimaryTiles.take(6).map { it.key }.toSet()
                    val watchRows = buildList<Pair<String, String>> {
                        watchDetailedRows
                            .filterNot { it.key in primaryKeys }
                            .forEach { add(it.label to it.value) }
                        if (cleanPrice.isNotEmpty()) add("参考価格" to cleanPrice)
                        if (cleanRole.isNotEmpty()) add("用途・役割" to cleanRole)
                        if (cleanColor.isNotEmpty()) add("カラー" to cleanColor)
                        if (returnLabel.isNotEmpty()) add("返却予定" to returnLabel)
                    }
                    if (watchRows.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            NothingSectionHeader("ウォッチの詳細", palette)
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                watchRows.forEachIndexed { idx, (label, value) ->
                                    Surface(
                                        shape = segmentedItemShape(
                                            index = idx,
                                            count = watchRows.size,
                                            outerRadius = 24.dp,
                                            innerRadius = 4.dp,
                                        ),
                                        color = palette.card,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 18.dp, vertical = 14.dp),
                                            verticalArrangement = Arrangement.spacedBy(3.dp),
                                        ) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                                                color = palette.textPrimary,
                                            )
                                            Text(
                                                text = value,
                                                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                                color = palette.textSecondary,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else if (isPc) {
                    val primaryKeys = pcPrimaryTiles.take(6).map { it.key }.toSet()
                    val pcRows = buildList<Pair<String, String>> {
                        pcDetailedRows
                            .filterNot { it.key in primaryKeys }
                            .forEach { add(it.label to it.value) }
                        if (cleanPrice.isNotEmpty()) add("参考価格" to cleanPrice)
                        if (cleanRole.isNotEmpty()) add("用途・役割" to cleanRole)
                        if (cleanColor.isNotEmpty()) add("カラー" to cleanColor)
                        if (returnLabel.isNotEmpty()) add("返却予定" to returnLabel)
                    }
                    if (pcRows.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            NothingSectionHeader("PCの詳細", palette)
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                pcRows.forEachIndexed { idx, (label, value) ->
                                    Surface(
                                        shape = segmentedItemShape(
                                            index = idx,
                                            count = pcRows.size,
                                            outerRadius = 24.dp,
                                            innerRadius = 4.dp,
                                        ),
                                        color = palette.card,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 18.dp, vertical = 14.dp),
                                            verticalArrangement = Arrangement.spacedBy(3.dp),
                                        ) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                                                color = palette.textPrimary,
                                            )
                                            Text(
                                                text = value,
                                                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                                color = palette.textSecondary,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    val extraRows = buildList<Pair<String, String>> {
                        if (cleanSpeaker.isNotEmpty()) add("スピーカー" to cleanSpeaker)
                        if (cleanCharging.isNotEmpty()) add("充電" to cleanCharging)
                        if (cleanPrice.isNotEmpty()) add("参考価格" to cleanPrice)
                        if (cleanRole.isNotEmpty()) add("用途・役割" to cleanRole)
                        if (cleanColor.isNotEmpty()) add("カラー" to cleanColor)
                        if (returnLabel.isNotEmpty()) add("返却予定" to returnLabel)
                    }
                    val totalSegments = 2 + extraRows.size
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        NothingSectionHeader("デバイスの詳細", palette)
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            // Split row 1: SIM / eSIM | FeliCa
                            NothingSplitListRow(
                                leftTitle = "SIM / eSIM",
                                leftValue = cleanSim.ifEmpty { "—" },
                                rightTitle = "FeliCa",
                                rightValue = cleanFelica.ifEmpty { "—" },
                                shape = segmentedItemShape(0, totalSegments, outerRadius = 24.dp, innerRadius = 4.dp),
                                palette = palette,
                            )
                            // Split row 2: 重さ | 防水・防塵
                            NothingSplitListRow(
                                leftTitle = "重さ",
                                leftValue = cleanWeight.ifEmpty { "—" },
                                rightTitle = "防水・防塵",
                                rightValue = cleanWater.ifEmpty { "—" },
                                shape = segmentedItemShape(1, totalSegments, outerRadius = 24.dp, innerRadius = 4.dp),
                                palette = palette,
                            )
                            extraRows.forEachIndexed { idx, (label, value) ->
                                Surface(
                                    shape = segmentedItemShape(
                                        index = idx + 2,
                                        count = totalSegments,
                                        outerRadius = 24.dp,
                                        innerRadius = 4.dp,
                                    ),
                                    color = palette.card,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 18.dp, vertical = 14.dp),
                                        verticalArrangement = Arrangement.spacedBy(3.dp),
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                                            color = palette.textPrimary,
                                        )
                                        Text(
                                            text = value,
                                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                            color = palette.textSecondary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Memos & Operation Notes
            item(key = "nothing_memos") {
                val memos = buildList {
                    if (device.statusEnum == DeviceOwnershipStatus.PAST && device.disposalSummary.isNotBlank()) {
                        add(Triple("手放した記録", device.disposalSummary, false))
                    }
                    if (!isEarphones && !isSmartwatch && !isPc) {
                        if (device.chargingLimitMemo.isNotBlank()) {
                            add(Triple("充電上限", device.chargingLimitMemo, false))
                        }
                        if (device.customRomMemo.isNotBlank()) {
                            add(Triple("カスタムROM / root / リカバリ", device.customRomMemo, true))
                        }
                    } else if ((isSmartwatch || isPc) && device.chargingLimitMemo.isNotBlank()) {
                        add(Triple("充電上限", device.chargingLimitMemo, false))
                    }
                    if (device.freeMemo.isNotBlank()) {
                        add(Triple("自由メモ", device.freeMemo, false))
                    }
                }
                if (memos.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        NothingSectionHeader("メモ・運用記録", palette)
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            memos.forEachIndexed { index, (label, body, mono) ->
                                Surface(
                                    shape = segmentedItemShape(
                                        index = index,
                                        count = memos.size,
                                        outerRadius = 24.dp,
                                        innerRadius = 4.dp,
                                    ),
                                    color = palette.card,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 18.dp, vertical = 14.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                                            color = palette.textPrimary,
                                        )
                                        Text(
                                            text = body,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontFamily = if (mono) JetBrainsMonoFontFamily else MaterialTheme.typography.bodySmall.fontFamily,
                                            ),
                                            color = palette.textSecondary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Primary Compare + Circle Edit Action Row
            item(key = "nothing_primary_actions") {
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
                                tint = palette.iconTint,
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

            // Nothing-styled grouped action list
            item(key = "nothing_actions") {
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
                    add(Triple("ステータスを変更（現在: ${device.statusEnum.label}）", "detail_status_action", actions.onRequestStatusMenu))
                    add(Triple("端末を複製", "detail_duplicate_action", actions.onDuplicate))
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    NothingSectionHeader("操作", palette)
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        actionRows.forEachIndexed { idx, (label, tag, onClick) ->
                            val shape = segmentedItemShape(
                                index = idx,
                                count = actionRows.size,
                                outerRadius = 24.dp,
                                innerRadius = 4.dp,
                            )
                            Surface(
                                shape = shape,
                                color = palette.card,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(shape)
                                    .clickable {
                                        haptics.selectionTick()
                                        onClick()
                                    }
                                    .testTag(tag),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 18.dp, vertical = 15.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                                        color = palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Icon(
                                        imageVector = AppIcons.ChevronRight,
                                        contentDescription = null,
                                        tint = palette.textSecondary,
                                        modifier = Modifier.size(18.dp),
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
 * Draws the authentic Nothing OS 3-piece connected Bento silhouette:
 * - Left-top and Left-bottom form one continuous card joined in the center by a seamless
 *   bridge (~33% width) framed by symmetrical rounded horizontal U-shaped notches from both
 *   the left edge and the central vertical gutter.
 * - Right tall card sits alongside across a sleek vertical groove with matching large
 *   26.dp rounded corners.
 */
@Composable
private fun NothingConnectedBentoCanvas(
    cardColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        val verticalGap = 7.dp.toPx()
        val leftW = (w - verticalGap) / 2f
        val rightX = leftW + verticalGap
        val rightW = w - rightX

        val outerR = minOf(26.dp.toPx(), leftW * 0.24f, h * 0.14f)
        val splitY = h * 0.5f
        val notchHalfH = 3.2.dp.toPx()
        val topBottomY = splitY - notchHalfH
        val botTopY = splitY + notchHalfH

        val notchOuterCorner = minOf(20.dp.toPx(), leftW * 0.16f, (topBottomY - outerR).coerceAtLeast(6f))
        val notchTipR = notchHalfH
        val bridgeLeft = (leftW * 0.34f).coerceAtLeast(notchOuterCorner + notchTipR + 4.dp.toPx())
        val bridgeRight = (leftW * 0.66f).coerceAtMost(leftW - notchOuterCorner - notchTipR - 4.dp.toPx())

        // 1) Continuous sculpted twin-card path for the left column (Top-left + Bridge + Bottom-left)
        val leftPath = Path().apply {
            // Top edge + top-right outer corner
            moveTo(outerR, 0f)
            lineTo(leftW - outerR, 0f)
            arcTo(
                rect = Rect(leftW - 2 * outerR, 0f, leftW, 2 * outerR),
                startAngleDegrees = -90f,
                sweepAngleDegrees = 90f,
                forceMoveTo = false,
            )

            // Right side of top-left down to right horizontal notch
            lineTo(leftW, topBottomY - notchOuterCorner)
            arcTo(
                rect = Rect(leftW - 2 * notchOuterCorner, topBottomY - 2 * notchOuterCorner, leftW, topBottomY),
                startAngleDegrees = 0f,
                sweepAngleDegrees = 90f,
                forceMoveTo = false,
            )

            // Right horizontal U-notch curving smoothly around the right side of the bridge
            lineTo(bridgeRight + notchTipR, topBottomY)
            arcTo(
                rect = Rect(bridgeRight, topBottomY, bridgeRight + 2 * notchTipR, botTopY),
                startAngleDegrees = -90f,
                sweepAngleDegrees = -180f,
                forceMoveTo = false,
            )
            lineTo(leftW - notchOuterCorner, botTopY)

            // Top-right corner of bottom-left curving down to bottom-right outer corner
            arcTo(
                rect = Rect(leftW - 2 * notchOuterCorner, botTopY, leftW, botTopY + 2 * notchOuterCorner),
                startAngleDegrees = -90f,
                sweepAngleDegrees = 90f,
                forceMoveTo = false,
            )
            lineTo(leftW, h - outerR)
            arcTo(
                rect = Rect(leftW - 2 * outerR, h - 2 * outerR, leftW, h),
                startAngleDegrees = 0f,
                sweepAngleDegrees = 90f,
                forceMoveTo = false,
            )

            // Bottom edge + bottom-left outer corner
            lineTo(outerR, h)
            arcTo(
                rect = Rect(0f, h - 2 * outerR, 2 * outerR, h),
                startAngleDegrees = 90f,
                sweepAngleDegrees = 90f,
                forceMoveTo = false,
            )

            // Left side of bottom-left up to left horizontal notch
            lineTo(0f, botTopY + notchOuterCorner)
            arcTo(
                rect = Rect(0f, botTopY, 2 * notchOuterCorner, botTopY + 2 * notchOuterCorner),
                startAngleDegrees = 180f,
                sweepAngleDegrees = 90f,
                forceMoveTo = false,
            )

            // Left horizontal U-notch curving smoothly around the left side of the bridge
            lineTo(bridgeLeft - notchTipR, botTopY)
            arcTo(
                rect = Rect(bridgeLeft - 2 * notchTipR, topBottomY, bridgeLeft, botTopY),
                startAngleDegrees = 90f,
                sweepAngleDegrees = -180f,
                forceMoveTo = false,
            )
            lineTo(notchOuterCorner, topBottomY)

            // Bottom-left corner of top-left curving up to top-left outer corner
            arcTo(
                rect = Rect(0f, topBottomY - 2 * notchOuterCorner, 2 * notchOuterCorner, topBottomY),
                startAngleDegrees = 90f,
                sweepAngleDegrees = 90f,
                forceMoveTo = false,
            )
            lineTo(0f, outerR)
            arcTo(
                rect = Rect(0f, 0f, 2 * outerR, 2 * outerR),
                startAngleDegrees = 180f,
                sweepAngleDegrees = 90f,
                forceMoveTo = false,
            )
            close()
        }
        drawPath(path = leftPath, color = cardColor)

        // 2) Right tall rounded card across the sleek vertical groove
        drawRoundRect(
            color = cardColor,
            topLeft = Offset(rightX, 0f),
            size = Size(rightW, h),
            cornerRadius = CornerRadius(outerR, outerR),
        )
    }
}

@Composable
private fun NothingSectionHeader(
    title: String,
    palette: NothingPalette,
) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge.copy(
            fontWeight = FontWeight.Medium,
        ),
        color = palette.textSecondary,
        modifier = Modifier.padding(horizontal = 6.dp),
    )
}

@Composable
private fun NothingSpecGridRow(
    leftIcon: ImageVector,
    leftLabel: String,
    leftValue: String,
    rightIcon: ImageVector,
    rightLabel: String,
    rightValue: String,
    palette: NothingPalette,
    leftOnClick: (() -> Unit)? = null,
    rightOnClick: (() -> Unit)? = null,
    leftTestTag: String? = null,
    rightTestTag: String? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        NothingSpecCell(
            icon = leftIcon,
            label = leftLabel,
            value = leftValue,
            palette = palette,
            onClick = leftOnClick,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .then(if (leftTestTag != null) Modifier.testTag(leftTestTag) else Modifier),
        )
        NothingSpecCell(
            icon = rightIcon,
            label = rightLabel,
            value = rightValue,
            palette = palette,
            onClick = rightOnClick,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .then(if (rightTestTag != null) Modifier.testTag(rightTestTag) else Modifier),
        )
    }
}

@Composable
private fun NothingSpecCell(
    icon: ImageVector,
    label: String,
    value: String,
    palette: NothingPalette,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .background(palette.card)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 18.dp, vertical = 16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = palette.iconTint,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                ),
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFeatureSettings = "tnum",
                    lineHeight = 18.sp,
                ),
                color = palette.textSecondary,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun NothingSplitListRow(
    leftTitle: String,
    leftValue: String,
    rightTitle: String,
    rightValue: String,
    shape: Shape,
    palette: NothingPalette,
) {
    Surface(
        shape = shape,
        color = palette.card,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = leftTitle,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = leftValue,
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    color = palette.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = rightTitle,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = rightValue,
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    color = palette.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun NothingMonochromeDeviceGraphic(
    isTablet: Boolean,
    strokeColor: Color,
    accentColor: Color,
    redDotColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val inset = if (isTablet) 4.dp.toPx() else 6.dp.toPx()
        val bodyW = w - inset * 2
        val bodyH = if (isTablet) h * 0.82f else h - inset * 2
        val topY = (h - bodyH) / 2f
        val corner = if (isTablet) 14.dp.toPx() else 18.dp.toPx()

        // Outer monochrome frame
        drawRoundRect(
            color = strokeColor,
            topLeft = Offset(inset, topY),
            size = Size(bodyW, bodyH),
            cornerRadius = CornerRadius(corner),
            style = Stroke(width = 1.5.dp.toPx()),
        )
        // Subtle dual camera rings top-left
        val camR = 6.dp.toPx()
        drawCircle(
            color = strokeColor,
            radius = camR,
            center = Offset(inset + 16.dp.toPx(), topY + 18.dp.toPx()),
            style = Stroke(width = 1.35.dp.toPx()),
        )
        drawCircle(
            color = strokeColor,
            radius = camR,
            center = Offset(inset + 16.dp.toPx(), topY + 34.dp.toPx()),
            style = Stroke(width = 1.35.dp.toPx()),
        )
        // Signature minimal red dot indicator
        drawCircle(
            color = redDotColor,
            radius = 2.4.dp.toPx(),
            center = Offset(inset + bodyW - 14.dp.toPx(), topY + 20.dp.toPx()),
        )
        // Minimal concentric Glyph-inspired ring in center
        val center = Offset(w / 2f, topY + bodyH * 0.54f)
        val coilR = bodyW * 0.30f
        drawArc(
            color = accentColor,
            startAngle = -55f,
            sweepAngle = 215f,
            useCenter = false,
            topLeft = Offset(center.x - coilR, center.y - coilR),
            size = Size(coilR * 2f, coilR * 2f),
            style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round),
        )
        // Bottom glyph bar
        drawLine(
            color = accentColor,
            start = Offset(w / 2f, topY + bodyH - 28.dp.toPx()),
            end = Offset(w / 2f, topY + bodyH - 14.dp.toPx()),
            strokeWidth = 2.4.dp.toPx(),
            cap = StrokeCap.Round,
        )
    }
}
