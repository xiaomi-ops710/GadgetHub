package com.amiami.gadgethub.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.amiami.gadgethub.data.PcBiometrics
import com.amiami.gadgethub.data.PcBodyMaterial
import com.amiami.gadgethub.data.PcChargingType
import com.amiami.gadgethub.data.PcCoolingType
import com.amiami.gadgethub.data.PcDisplayFinish
import com.amiami.gadgethub.data.PcDisplayPanelType
import com.amiami.gadgethub.data.PcFormFactor
import com.amiami.gadgethub.data.PcGpuType
import com.amiami.gadgethub.data.PcKeyboardLayout
import com.amiami.gadgethub.data.PcMemoryUpgradeability
import com.amiami.gadgethub.data.PcOsType
import com.amiami.gadgethub.data.PcPortPresets
import com.amiami.gadgethub.data.PcSpecs
import com.amiami.gadgethub.data.PcSubtype
import com.amiami.gadgethub.data.PcWifiStandard
import com.amiami.gadgethub.data.PcWiredLan
import com.amiami.gadgethub.ui.components.ExpressiveFilterChip
import com.amiami.gadgethub.ui.components.ExpressiveSwitch
import com.amiami.gadgethub.ui.haptics.rememberAppHaptics
import com.amiami.gadgethub.ui.icons.AppIcons

/**
 * Modular Material 3 Expressive editor sections dedicated to [com.amiami.gadgethub.data.DeviceCategory.PC].
 * Supports Laptops, 2-in-1s, Gaming Laptops, Desktop Towers, SFF, All-in-One, Mini PCs, and Handheld PCs.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DeviceEditorPcSections(
    pcSpecs: PcSpecs,
    referencePrice: String,
    onPcSpecsChange: (PcSpecs) -> Unit,
    onReferencePriceChange: (String) -> Unit,
    nextTextOptions: KeyboardOptions,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberAppHaptics()
    var customPortDraft by remember { mutableStateOf("") }

    val subtypeEnum = pcSpecs.subtypeEnum
    val autoHasDisplay = subtypeEnum == null || subtypeEnum.hasBuiltInDisplay
    var showDisplaySection by remember {
        mutableStateOf(
            autoHasDisplay || pcSpecs.formatDisplaySummary().isNotBlank(),
        )
    }
    LaunchedEffect(subtypeEnum) {
        if (subtypeEnum != null) {
            showDisplaySection = subtypeEnum.hasBuiltInDisplay || pcSpecs.formatDisplaySummary().isNotBlank()
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("editor_pc_sections"),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // 1. 基本分類・型番
        EditorSectionCard(
            title = "基本分類・型番",
            subtitle = "PCタイプ・正式型番（SKU）・自作/BTO・発売年",
            badgeText = "${pcSpecs.filledFieldCount()}項目",
            icon = AppIcons.Laptop,
            iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
            iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
        ) {
            Text(
                text = "PCタイプ",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                PcSubtype.entries.forEach { st ->
                    val selected = pcSpecs.subtypeEnum == st
                    ExpressiveFilterChip(
                        selected = selected,
                        onClick = {
                            haptics.selectionTick()
                            onPcSpecsChange(pcSpecs.copy(subtype = if (selected) "" else st.name))
                        },
                        label = st.shortLabel,
                        modifier = Modifier.testTag("editor_pc_subtype_${st.name.lowercase()}"),
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = pcSpecs.skuModelNumber,
                    onValueChange = { onPcSpecsChange(pcSpecs.copy(skuModelNumber = it)) },
                    label = { Text("正式型番 / SKU") },
                    placeholder = { Text("例: 21KC003LJP / MC8K4J/A") },
                    singleLine = true,
                    keyboardOptions = nextTextOptions,
                    modifier = Modifier
                        .weight(1.3f)
                        .testTag("editor_pc_sku_input"),
                )
                OutlinedTextField(
                    value = pcSpecs.releaseYear,
                    onValueChange = { onPcSpecsChange(pcSpecs.copy(releaseYear = it)) },
                    label = { Text("発売年") },
                    placeholder = { Text("例: 2025") },
                    singleLine = true,
                    keyboardOptions = nextTextOptions,
                    modifier = Modifier
                        .weight(0.7f)
                        .testTag("editor_pc_release_year_input"),
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = referencePrice,
                    onValueChange = onReferencePriceChange,
                    label = { Text("参考価格") },
                    placeholder = { Text("例: 198,800円") },
                    singleLine = true,
                    keyboardOptions = nextTextOptions,
                    modifier = Modifier.weight(1f),
                )
            }

            PcToggleRow(
                title = "自作PC / BTOカスタム構成",
                subtitle = "パーツ換装やカスタム構成の端末として記録",
                checked = pcSpecs.isCustomBuild == true,
                onCheckedChange = { checked ->
                    onPcSpecsChange(pcSpecs.copy(isCustomBuild = checked))
                },
                testTag = "editor_pc_custom_build_switch",
            )
        }

        // 2. CPU / NPU / GPU
        EditorSectionCard(
            title = "CPU / NPU / GPU",
            subtitle = "プロセッサ・コア数・AI性能・グラフィックス",
            icon = AppIcons.Memory,
            iconContainerColor = MaterialTheme.colorScheme.secondaryContainer,
            iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
        ) {
            OutlinedTextField(
                value = pcSpecs.cpuModel,
                onValueChange = { onPcSpecsChange(pcSpecs.copy(cpuModel = it)) },
                label = { Text("CPU / プロセッサ") },
                placeholder = { Text("例: Intel Core Ultra 7 258V / Ryzen 7 8845HS / Apple M4") },
                singleLine = true,
                keyboardOptions = nextTextOptions,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("editor_pc_cpu_input"),
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = pcSpecs.cpuCoresThreads,
                    onValueChange = { onPcSpecsChange(pcSpecs.copy(cpuCoresThreads = it)) },
                    label = { Text("コア / スレッド") },
                    placeholder = { Text("例: 12コア / 16スレッド") },
                    singleLine = true,
                    keyboardOptions = nextTextOptions,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = pcSpecs.cpuMaxClockGhz,
                    onValueChange = { onPcSpecsChange(pcSpecs.copy(cpuMaxClockGhz = it)) },
                    label = { Text("最大クロック") },
                    placeholder = { Text("例: 5.1GHz") },
                    singleLine = true,
                    keyboardOptions = nextTextOptions,
                    modifier = Modifier.weight(1f),
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = pcSpecs.cpuTdpWatts,
                    onValueChange = { onPcSpecsChange(pcSpecs.copy(cpuTdpWatts = it)) },
                    label = { Text("TDP / PBP") },
                    placeholder = { Text("例: 28W / 65W") },
                    singleLine = true,
                    keyboardOptions = nextTextOptions,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = pcSpecs.npuTops,
                    onValueChange = { onPcSpecsChange(pcSpecs.copy(npuTops = it)) },
                    label = { Text("NPU / AI性能") },
                    placeholder = { Text("例: 47 TOPS") },
                    singleLine = true,
                    keyboardOptions = nextTextOptions,
                    modifier = Modifier.weight(1f),
                )
            }

            Text(
                text = "GPU区分",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                PcGpuType.entries.filter { it != PcGpuType.UNSET }.forEach { gt ->
                    val selected = pcSpecs.gpuTypeEnum == gt
                    ExpressiveFilterChip(
                        selected = selected,
                        onClick = {
                            haptics.selectionTick()
                            onPcSpecsChange(pcSpecs.copy(gpuType = if (selected) "" else gt.name))
                        },
                        label = gt.label,
                        modifier = Modifier.testTag("editor_pc_gpu_type_${gt.name.lowercase()}"),
                    )
                }
            }

            OutlinedTextField(
                value = pcSpecs.gpuModel,
                onValueChange = { onPcSpecsChange(pcSpecs.copy(gpuModel = it)) },
                label = { Text("GPUモデル") },
                placeholder = { Text("例: GeForce RTX 4070 / Radeon 780M / 10コアGPU") },
                singleLine = true,
                keyboardOptions = nextTextOptions,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("editor_pc_gpu_input"),
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = pcSpecs.gpuVram,
                    onValueChange = { onPcSpecsChange(pcSpecs.copy(gpuVram = it)) },
                    label = { Text("VRAM") },
                    placeholder = { Text("例: 12GB GDDR6X") },
                    singleLine = true,
                    keyboardOptions = nextTextOptions,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = pcSpecs.gpuTgpWatts,
                    onValueChange = { onPcSpecsChange(pcSpecs.copy(gpuTgpWatts = it)) },
                    label = { Text("GPU TGP") },
                    placeholder = { Text("例: 115W") },
                    singleLine = true,
                    keyboardOptions = nextTextOptions,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // 3. メモリ・ストレージ・マザーボード
        EditorSectionCard(
            title = "メモリ・ストレージ・マザーボード",
            subtitle = "RAM規格・換装可否・SSD・チップセット",
            icon = AppIcons.Storage,
            iconContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
            iconTint = MaterialTheme.colorScheme.onTertiaryContainer,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = pcSpecs.memoryCapacityGb,
                    onValueChange = { onPcSpecsChange(pcSpecs.copy(memoryCapacityGb = it)) },
                    label = { Text("メモリ容量") },
                    placeholder = { Text("例: 32GB") },
                    singleLine = true,
                    keyboardOptions = nextTextOptions,
                    modifier = Modifier
                        .weight(0.85f)
                        .testTag("editor_pc_ram_input"),
                )
                OutlinedTextField(
                    value = pcSpecs.memoryType,
                    onValueChange = { onPcSpecsChange(pcSpecs.copy(memoryType = it)) },
                    label = { Text("メモリ規格") },
                    placeholder = { Text("例: LPDDR5X / DDR5") },
                    singleLine = true,
                    keyboardOptions = nextTextOptions,
                    modifier = Modifier.weight(1.15f),
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = pcSpecs.memorySpeedMt,
                    onValueChange = { onPcSpecsChange(pcSpecs.copy(memorySpeedMt = it)) },
                    label = { Text("メモリ速度") },
                    placeholder = { Text("例: 7467MT/s") },
                    singleLine = true,
                    keyboardOptions = nextTextOptions,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = pcSpecs.memorySlotsMemo,
                    onValueChange = { onPcSpecsChange(pcSpecs.copy(memorySlotsMemo = it)) },
                    label = { Text("スロット構成") },
                    placeholder = { Text("例: 2スロット（空き1）") },
                    singleLine = true,
                    keyboardOptions = nextTextOptions,
                    modifier = Modifier.weight(1f),
                )
            }

            Text(
                text = "メモリ換装・増設可否",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                PcMemoryUpgradeability.entries.filter { it != PcMemoryUpgradeability.UNSET }.forEach { up ->
                    val selected = pcSpecs.memoryUpgradeabilityEnum == up
                    ExpressiveFilterChip(
                        selected = selected,
                        onClick = {
                            haptics.selectionTick()
                            onPcSpecsChange(pcSpecs.copy(memoryUpgradeability = if (selected) "" else up.name))
                        },
                        label = up.label,
                    )
                }
            }

            OutlinedTextField(
                value = pcSpecs.storageSummary,
                onValueChange = { onPcSpecsChange(pcSpecs.copy(storageSummary = it)) },
                label = { Text("ストレージ構成") },
                placeholder = { Text("例: 1TB NVMe SSD (PCIe 4.0)") },
                singleLine = true,
                keyboardOptions = nextTextOptions,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("editor_pc_storage_input"),
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = pcSpecs.storageInterfaceSlots,
                    onValueChange = { onPcSpecsChange(pcSpecs.copy(storageInterfaceSlots = it)) },
                    label = { Text("M.2 / SATAスロット") },
                    placeholder = { Text("例: M.2 2280 ×2（空き1）") },
                    singleLine = true,
                    keyboardOptions = nextTextOptions,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = pcSpecs.motherboardChipset,
                    onValueChange = { onPcSpecsChange(pcSpecs.copy(motherboardChipset = it)) },
                    label = { Text("マザーボード / チップセット") },
                    placeholder = { Text("例: B650M / Z790") },
                    singleLine = true,
                    keyboardOptions = nextTextOptions,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // 4. ディスプレイ（デスクトップ・ミニPCでは自動折りたたみ）
        EditorSectionCard(
            title = "ディスプレイ",
            subtitle = if (autoHasDisplay) {
                "サイズ・解像度・パネル・リフレッシュレート・色域"
            } else {
                "外付けモニター主体（必要時のみ展開）"
            },
            icon = AppIcons.Monitor,
            iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
            iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
        ) {
            Surface(
                onClick = {
                    haptics.selectionTick()
                    showDisplaySection = !showDisplaySection
                },
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("editor_pc_display_toggle"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = if (showDisplaySection) "ディスプレイ詳細を折りたたむ" else "内蔵ディスプレイ情報を入力",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Icon(
                        imageVector = AppIcons.ExpandMore,
                        contentDescription = if (showDisplaySection) "折りたたむ" else "展開する",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .size(20.dp)
                            .then(
                                if (showDisplaySection) {
                                    Modifier.graphicsLayer { rotationZ = 180f }
                                } else {
                                    Modifier
                                },
                            ),
                    )
                }
            }

            AnimatedVisibility(
                visible = showDisplaySection,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = pcSpecs.displaySizeInch,
                            onValueChange = { onPcSpecsChange(pcSpecs.copy(displaySizeInch = it)) },
                            label = { Text("画面サイズ") },
                            placeholder = { Text("例: 14インチ") },
                            singleLine = true,
                            keyboardOptions = nextTextOptions,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = pcSpecs.displayResolution,
                            onValueChange = { onPcSpecsChange(pcSpecs.copy(displayResolution = it)) },
                            label = { Text("解像度") },
                            placeholder = { Text("例: 2880×1800") },
                            singleLine = true,
                            keyboardOptions = nextTextOptions,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = pcSpecs.displayAspectRatio,
                            onValueChange = { onPcSpecsChange(pcSpecs.copy(displayAspectRatio = it)) },
                            label = { Text("アスペクト比") },
                            placeholder = { Text("例: 16:10") },
                            singleLine = true,
                            keyboardOptions = nextTextOptions,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = pcSpecs.displayRefreshRateHz,
                            onValueChange = { onPcSpecsChange(pcSpecs.copy(displayRefreshRateHz = it)) },
                            label = { Text("リフレッシュレート") },
                            placeholder = { Text("例: 120Hz") },
                            singleLine = true,
                            keyboardOptions = nextTextOptions,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Text(
                        text = "パネル種類",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        PcDisplayPanelType.entries.forEach { panel ->
                            val selected = pcSpecs.displayPanelTypeEnum == panel
                            ExpressiveFilterChip(
                                selected = selected,
                                onClick = {
                                    haptics.selectionTick()
                                    onPcSpecsChange(pcSpecs.copy(displayPanelType = if (selected) "" else panel.name))
                                },
                                label = panel.label,
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = pcSpecs.displayBrightnessNits,
                            onValueChange = { onPcSpecsChange(pcSpecs.copy(displayBrightnessNits = it)) },
                            label = { Text("最大輝度") },
                            placeholder = { Text("例: 500nit") },
                            singleLine = true,
                            keyboardOptions = nextTextOptions,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = pcSpecs.displayColorGamut,
                            onValueChange = { onPcSpecsChange(pcSpecs.copy(displayColorGamut = it)) },
                            label = { Text("色域") },
                            placeholder = { Text("例: DCI-P3 100%") },
                            singleLine = true,
                            keyboardOptions = nextTextOptions,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Text(
                        text = "表面処理",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        PcDisplayFinish.entries.filter { it != PcDisplayFinish.UNSET }.forEach { fin ->
                            val selected = pcSpecs.displayFinishEnum == fin
                            ExpressiveFilterChip(
                                selected = selected,
                                onClick = {
                                    haptics.selectionTick()
                                    onPcSpecsChange(pcSpecs.copy(displayFinish = if (selected) "" else fin.name))
                                },
                                label = fin.label,
                            )
                        }
                    }

                    PcToggleRow(
                        title = "タッチパネル対応",
                        subtitle = "タッチ操作・ペン入力に対応",
                        checked = pcSpecs.displayTouch == true,
                        onCheckedChange = { checked ->
                            onPcSpecsChange(pcSpecs.copy(displayTouch = checked))
                        },
                        testTag = "editor_pc_display_touch_switch",
                    )
                }
            }
        }

        // 5. 通信・ポート・拡張性
        EditorSectionCard(
            title = "通信・ポート・拡張性",
            subtitle = "Wi-Fi・有線LAN・USB/映像端子・PCIe・フォームファクタ",
            icon = AppIcons.Usb,
            iconContainerColor = MaterialTheme.colorScheme.secondaryContainer,
            iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
        ) {
            Text(
                text = "Wi-Fi規格",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                PcWifiStandard.entries.filter { it != PcWifiStandard.UNSET }.forEach { wifi ->
                    val selected = pcSpecs.wifiStandardEnum == wifi
                    ExpressiveFilterChip(
                        selected = selected,
                        onClick = {
                            haptics.selectionTick()
                            onPcSpecsChange(pcSpecs.copy(wifiStandard = if (selected) "" else wifi.name))
                        },
                        label = wifi.label,
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = pcSpecs.bluetoothVersion,
                    onValueChange = { onPcSpecsChange(pcSpecs.copy(bluetoothVersion = it)) },
                    label = { Text("Bluetooth") },
                    placeholder = { Text("例: Bluetooth 5.4") },
                    singleLine = true,
                    keyboardOptions = nextTextOptions,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = pcSpecs.wiredLanNote,
                    onValueChange = { onPcSpecsChange(pcSpecs.copy(wiredLanNote = it)) },
                    label = { Text("有線LAN補足") },
                    placeholder = { Text("例: デュアル2.5GbE") },
                    singleLine = true,
                    keyboardOptions = nextTextOptions,
                    modifier = Modifier.weight(1f),
                )
            }

            Text(
                text = "有線LAN",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                PcWiredLan.entries.filter { it != PcWiredLan.UNSET }.forEach { lan ->
                    val selected = pcSpecs.wiredLanEnum == lan
                    ExpressiveFilterChip(
                        selected = selected,
                        onClick = {
                            haptics.selectionTick()
                            onPcSpecsChange(pcSpecs.copy(wiredLan = if (selected) "" else lan.name))
                        },
                        label = lan.label,
                    )
                }
            }

            Text(
                text = "搭載ポート（複数選択可）",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                val allPorts = remember(pcSpecs.ports) {
                    PcPortPresets.normalizeList(PcPortPresets.standardPorts + pcSpecs.ports)
                }
                allPorts.forEach { port ->
                    val selected = pcSpecs.ports.any { it.equals(port, ignoreCase = true) }
                    ExpressiveFilterChip(
                        selected = selected,
                        onClick = {
                            haptics.selectionTick()
                            val next = if (selected) {
                                pcSpecs.ports.filterNot { it.equals(port, ignoreCase = true) }
                            } else {
                                PcPortPresets.normalizeList(pcSpecs.ports + port)
                            }
                            onPcSpecsChange(pcSpecs.copy(ports = next))
                        },
                        label = port,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = customPortDraft,
                    onValueChange = { customPortDraft = it },
                    label = { Text("ポートを追加") },
                    placeholder = { Text("例: 光デジタル / MagSafe 3") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            val clean = customPortDraft.trim()
                            if (clean.isNotEmpty()) {
                                onPcSpecsChange(pcSpecs.copy(ports = PcPortPresets.normalizeList(pcSpecs.ports + clean)))
                                customPortDraft = ""
                            }
                        },
                    ),
                    modifier = Modifier.weight(1f),
                )
                FilledTonalIconButton(
                    onClick = {
                        val clean = customPortDraft.trim()
                        if (clean.isNotEmpty()) {
                            haptics.selectionTick()
                            onPcSpecsChange(pcSpecs.copy(ports = PcPortPresets.normalizeList(pcSpecs.ports + clean)))
                            customPortDraft = ""
                        }
                    },
                ) {
                    Icon(AppIcons.Add, contentDescription = "ポートを追加")
                }
            }

            OutlinedTextField(
                value = pcSpecs.portsDetailNote,
                onValueChange = { onPcSpecsChange(pcSpecs.copy(portsDetailNote = it)) },
                label = { Text("ポート詳細メモ") },
                placeholder = { Text("例: TB4×2, USB-A×2, HDMI 2.1×1, 3.5mm×1") },
                singleLine = true,
                keyboardOptions = nextTextOptions,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = pcSpecs.pcieExpansionNote,
                onValueChange = { onPcSpecsChange(pcSpecs.copy(pcieExpansionNote = it)) },
                label = { Text("PCIe / 拡張スロット") },
                placeholder = { Text("例: PCIe 5.0 x16 ×1, OCuLink eGPU対応") },
                singleLine = true,
                keyboardOptions = nextTextOptions,
                modifier = Modifier.fillMaxWidth(),
            )

            Text(
                text = "ケース / マザー規格",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                PcFormFactor.entries.filter { it != PcFormFactor.UNSET }.forEach { ff ->
                    val selected = pcSpecs.caseFormFactorEnum == ff
                    ExpressiveFilterChip(
                        selected = selected,
                        onClick = {
                            haptics.selectionTick()
                            onPcSpecsChange(pcSpecs.copy(caseFormFactor = if (selected) "" else ff.name))
                        },
                        label = ff.label,
                    )
                }
            }
        }

        // 6. OS・入力・電源/バッテリー・冷却
        EditorSectionCard(
            title = "OS・入力・電源/バッテリー・冷却",
            subtitle = "OS・キーボード・生体認証・電源/電池・冷却方式",
            icon = AppIcons.Keyboard,
            iconContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
            iconTint = MaterialTheme.colorScheme.onTertiaryContainer,
        ) {
            Text(
                text = "OS",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                PcOsType.entries.forEach { os ->
                    val selected = pcSpecs.osTypeEnum == os
                    ExpressiveFilterChip(
                        selected = selected,
                        onClick = {
                            haptics.selectionTick()
                            onPcSpecsChange(pcSpecs.copy(osType = if (selected) "" else os.name))
                        },
                        label = os.label,
                        modifier = Modifier.testTag("editor_pc_os_${os.name.lowercase()}"),
                    )
                }
            }

            OutlinedTextField(
                value = pcSpecs.dualBootMemo,
                onValueChange = { onPcSpecsChange(pcSpecs.copy(dualBootMemo = it)) },
                label = { Text("デュアルブート / 仮想環境メモ") },
                placeholder = { Text("例: Ubuntu 24.04 / WSL2 / Parallels") },
                singleLine = true,
                keyboardOptions = nextTextOptions,
                modifier = Modifier.fillMaxWidth(),
            )

            Text(
                text = "キーボード配列",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                PcKeyboardLayout.entries.filter { it != PcKeyboardLayout.UNSET }.forEach { kb ->
                    val selected = pcSpecs.keyboardLayoutEnum == kb
                    ExpressiveFilterChip(
                        selected = selected,
                        onClick = {
                            haptics.selectionTick()
                            onPcSpecsChange(pcSpecs.copy(keyboardLayout = if (selected) "" else kb.name))
                        },
                        label = kb.label,
                    )
                }
            }

            PcToggleRow(
                title = "キーボードバックライト",
                subtitle = "白色またはRGBバックライト搭載",
                checked = pcSpecs.keyboardBacklight == true,
                onCheckedChange = { checked ->
                    onPcSpecsChange(pcSpecs.copy(keyboardBacklight = checked))
                },
                testTag = "editor_pc_backlight_switch",
            )
            PcToggleRow(
                title = "テンキー付き",
                subtitle = "独立したテンキーを搭載",
                checked = pcSpecs.keyboardNumpad == true,
                onCheckedChange = { checked ->
                    onPcSpecsChange(pcSpecs.copy(keyboardNumpad = checked))
                },
                testTag = "editor_pc_numpad_switch",
            )

            Text(
                text = "生体認証",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                PcBiometrics.entries.filter { it != PcBiometrics.UNSET }.forEach { bio ->
                    val selected = pcSpecs.biometricsEnum == bio
                    ExpressiveFilterChip(
                        selected = selected,
                        onClick = {
                            haptics.selectionTick()
                            onPcSpecsChange(pcSpecs.copy(biometrics = if (selected) "" else bio.name))
                        },
                        label = bio.label,
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = pcSpecs.webcamResolution,
                    onValueChange = { onPcSpecsChange(pcSpecs.copy(webcamResolution = it)) },
                    label = { Text("Webカメラ") },
                    placeholder = { Text("例: 1080p IR / 12MP") },
                    singleLine = true,
                    keyboardOptions = nextTextOptions,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = pcSpecs.speakerMicMemo,
                    onValueChange = { onPcSpecsChange(pcSpecs.copy(speakerMicMemo = it)) },
                    label = { Text("スピーカー / マイク") },
                    placeholder = { Text("例: 4スピーカー Dolby Atmos") },
                    singleLine = true,
                    keyboardOptions = nextTextOptions,
                    modifier = Modifier.weight(1f),
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = pcSpecs.batteryCapacityWh,
                    onValueChange = { onPcSpecsChange(pcSpecs.copy(batteryCapacityWh = it)) },
                    label = { Text("バッテリー容量") },
                    placeholder = { Text("例: 57Wh / 75Wh") },
                    singleLine = true,
                    keyboardOptions = nextTextOptions,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = pcSpecs.batteryLifeNote,
                    onValueChange = { onPcSpecsChange(pcSpecs.copy(batteryLifeNote = it)) },
                    label = { Text("公称駆動時間") },
                    placeholder = { Text("例: 最大18時間") },
                    singleLine = true,
                    keyboardOptions = nextTextOptions,
                    modifier = Modifier.weight(1f),
                )
            }

            Text(
                text = "充電・給電方式",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                PcChargingType.entries.filter { it != PcChargingType.UNSET }.forEach { ch ->
                    val selected = pcSpecs.chargingMethodEnum == ch
                    ExpressiveFilterChip(
                        selected = selected,
                        onClick = {
                            haptics.selectionTick()
                            onPcSpecsChange(pcSpecs.copy(chargingMethod = if (selected) "" else ch.name))
                        },
                        label = ch.label,
                    )
                }
            }

            OutlinedTextField(
                value = pcSpecs.psuAdapterSpec,
                onValueChange = { onPcSpecsChange(pcSpecs.copy(psuAdapterSpec = it)) },
                label = { Text("電源ユニット / ACアダプター") },
                placeholder = { Text("例: 65W USB-C / 850W 80PLUS Gold") },
                singleLine = true,
                keyboardOptions = nextTextOptions,
                modifier = Modifier.fillMaxWidth(),
            )

            Text(
                text = "冷却方式",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                PcCoolingType.entries.filter { it != PcCoolingType.UNSET }.forEach { cool ->
                    val selected = pcSpecs.coolingTypeEnum == cool
                    ExpressiveFilterChip(
                        selected = selected,
                        onClick = {
                            haptics.selectionTick()
                            onPcSpecsChange(pcSpecs.copy(coolingType = if (selected) "" else cool.name))
                        },
                        label = cool.label,
                    )
                }
            }
        }

        // 7. サイズ・重量・構成メモ
        EditorSectionCard(
            title = "サイズ・重量・構成メモ",
            subtitle = "外形寸法・重量・筐体素材・換装履歴",
            icon = AppIcons.Scale,
            iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
            iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = pcSpecs.dimensionsMm,
                    onValueChange = { onPcSpecsChange(pcSpecs.copy(dimensionsMm = it)) },
                    label = { Text("サイズ (mm)") },
                    placeholder = { Text("例: 312.8×214.7×14.9mm") },
                    singleLine = true,
                    keyboardOptions = nextTextOptions,
                    modifier = Modifier.weight(1.2f),
                )
                OutlinedTextField(
                    value = pcSpecs.weightLabel,
                    onValueChange = { onPcSpecsChange(pcSpecs.copy(weightLabel = it)) },
                    label = { Text("重量") },
                    placeholder = { Text("例: 1.09kg / 680g") },
                    singleLine = true,
                    keyboardOptions = nextTextOptions,
                    modifier = Modifier
                        .weight(0.8f)
                        .testTag("editor_pc_weight_input"),
                )
            }

            Text(
                text = "筐体素材",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                PcBodyMaterial.entries.filter { it != PcBodyMaterial.UNSET }.forEach { mat ->
                    val selected = pcSpecs.bodyMaterialEnum == mat
                    ExpressiveFilterChip(
                        selected = selected,
                        onClick = {
                            haptics.selectionTick()
                            onPcSpecsChange(pcSpecs.copy(bodyMaterial = if (selected) "" else mat.name))
                        },
                        label = mat.label,
                    )
                }
            }

            OutlinedTextField(
                value = pcSpecs.upgradeHistoryMemo,
                onValueChange = { onPcSpecsChange(pcSpecs.copy(upgradeHistoryMemo = it)) },
                label = { Text("構成変更・パーツ換装履歴メモ") },
                placeholder = { Text("例: 2025/02 SSDを2TB (SN850X)に換装") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun PcToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        ExpressiveSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
        )
    }
}
