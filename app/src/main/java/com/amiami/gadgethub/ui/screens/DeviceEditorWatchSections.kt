package com.amiami.gadgethub.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.amiami.gadgethub.data.WatchBandMaterial
import com.amiami.gadgethub.data.WatchCaseMaterial
import com.amiami.gadgethub.data.WatchCaseShape
import com.amiami.gadgethub.data.WatchChargingType
import com.amiami.gadgethub.data.WatchGpsType
import com.amiami.gadgethub.data.WatchNfcPayment
import com.amiami.gadgethub.data.WatchOsType
import com.amiami.gadgethub.data.WatchPanelType
import com.amiami.gadgethub.data.WatchSensorPresets
import com.amiami.gadgethub.data.WatchSpecs
import com.amiami.gadgethub.data.WatchSubtype
import com.amiami.gadgethub.ui.components.ExpressiveFilterChip
import com.amiami.gadgethub.ui.haptics.rememberAppHaptics
import com.amiami.gadgethub.ui.icons.AppIcons

/**
 * Modular Material 3 Expressive editor sections dedicated to [com.amiami.gadgethub.data.DeviceCategory.SMARTWATCH].
 * All fields are optional so users can record anything from casual smart bands to flagship GPS watches.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DeviceEditorWatchSections(
    watchSpecs: WatchSpecs,
    referencePrice: String,
    onWatchSpecsChange: (WatchSpecs) -> Unit,
    onReferencePriceChange: (String) -> Unit,
    nextTextOptions: KeyboardOptions,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberAppHaptics()
    var customSensorDraft by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("editor_watch_sections"),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // 1. 基本・デザイン
        EditorSectionCard(
            title = "基本・デザイン",
            subtitle = "タイプ・ケース形状・素材・バンド・発売年",
            badgeText = "${watchSpecs.filledFieldCount()}項目",
            icon = AppIcons.Watch,
            iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
            iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
        ) {
            Text(
                text = "タイプ",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                WatchSubtype.entries.forEach { subtype ->
                    val selected = watchSpecs.subtypeEnum == subtype
                    ExpressiveFilterChip(
                        selected = selected,
                        onClick = {
                            haptics.selectionTick()
                            onWatchSpecsChange(
                                watchSpecs.copy(subtype = if (selected) "" else subtype.name),
                            )
                        },
                        label = subtype.shortLabel,
                        modifier = Modifier.testTag("editor_watch_subtype_${subtype.name.lowercase()}"),
                    )
                }
            }

            Text(
                text = "ケース形状",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                WatchCaseShape.entries.forEach { shape ->
                    val selected = watchSpecs.caseShapeEnum == shape
                    ExpressiveFilterChip(
                        selected = selected,
                        onClick = {
                            haptics.selectionTick()
                            onWatchSpecsChange(
                                watchSpecs.copy(caseShape = if (selected) "" else shape.name),
                            )
                        },
                        label = shape.label,
                        modifier = Modifier.testTag("editor_watch_shape_${shape.name.lowercase()}"),
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = watchSpecs.caseSizeMm,
                    onValueChange = { onWatchSpecsChange(watchSpecs.copy(caseSizeMm = it)) },
                    label = { Text("ケースサイズ") },
                    placeholder = { Text("例: 46mm") },
                    singleLine = true,
                    keyboardOptions = nextTextOptions,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("editor_watch_case_size_input"),
                )
                OutlinedTextField(
                    value = watchSpecs.thicknessMm,
                    onValueChange = { onWatchSpecsChange(watchSpecs.copy(thicknessMm = it)) },
                    label = { Text("ケース厚さ") },
                    placeholder = { Text("例: 9.7mm") },
                    singleLine = true,
                    keyboardOptions = nextTextOptions,
                    modifier = Modifier.weight(1f),
                )
            }

            Text(
                text = "ケース素材",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                WatchCaseMaterial.entries.forEach { material ->
                    val selected = watchSpecs.caseMaterialEnum == material
                    ExpressiveFilterChip(
                        selected = selected,
                        onClick = {
                            haptics.selectionTick()
                            onWatchSpecsChange(
                                watchSpecs.copy(caseMaterial = if (selected) "" else material.name),
                            )
                        },
                        label = material.label,
                    )
                }
            }

            Text(
                text = "バンド素材",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                WatchBandMaterial.entries.forEach { band ->
                    val selected = watchSpecs.bandMaterialEnum == band
                    ExpressiveFilterChip(
                        selected = selected,
                        onClick = {
                            haptics.selectionTick()
                            onWatchSpecsChange(
                                watchSpecs.copy(bandMaterial = if (selected) "" else band.name),
                            )
                        },
                        label = band.label,
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = watchSpecs.bandWidthMm,
                    onValueChange = { onWatchSpecsChange(watchSpecs.copy(bandWidthMm = it)) },
                    label = { Text("バンド幅") },
                    placeholder = { Text("例: 22mm") },
                    singleLine = true,
                    keyboardOptions = nextTextOptions,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = watchSpecs.releaseYear,
                    onValueChange = { onWatchSpecsChange(watchSpecs.copy(releaseYear = it)) },
                    label = { Text("発売年") },
                    placeholder = { Text("例: 2024") },
                    singleLine = true,
                    keyboardOptions = nextTextOptions,
                    modifier = Modifier.weight(1f),
                )
            }

            OutlinedTextField(
                value = referencePrice,
                onValueChange = onReferencePriceChange,
                label = { Text("参考価格") },
                placeholder = { Text("例: 59,800円") },
                singleLine = true,
                keyboardOptions = nextTextOptions,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        // 2. ディスプレイ
        EditorSectionCard(
            title = "ディスプレイ",
            subtitle = "画面サイズ・パネル・輝度・常時表示・風防",
            icon = AppIcons.Display,
            iconContainerColor = MaterialTheme.colorScheme.secondaryContainer,
            iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = watchSpecs.displaySizeInch,
                    onValueChange = { onWatchSpecsChange(watchSpecs.copy(displaySizeInch = it)) },
                    label = { Text("画面サイズ") },
                    placeholder = { Text("例: 1.43インチ") },
                    singleLine = true,
                    keyboardOptions = nextTextOptions,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = watchSpecs.resolution,
                    onValueChange = { onWatchSpecsChange(watchSpecs.copy(resolution = it)) },
                    label = { Text("解像度") },
                    placeholder = { Text("例: 466x466") },
                    singleLine = true,
                    keyboardOptions = nextTextOptions,
                    modifier = Modifier.weight(1f),
                )
            }

            Text(
                text = "パネル種別",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                WatchPanelType.entries.forEach { panel ->
                    val selected = watchSpecs.panelTypeEnum == panel
                    ExpressiveFilterChip(
                        selected = selected,
                        onClick = {
                            haptics.selectionTick()
                            onWatchSpecsChange(
                                watchSpecs.copy(panelType = if (selected) "" else panel.name),
                            )
                        },
                        label = panel.label,
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = watchSpecs.maxBrightnessNits,
                    onValueChange = { onWatchSpecsChange(watchSpecs.copy(maxBrightnessNits = it)) },
                    label = { Text("最大輝度") },
                    placeholder = { Text("例: 2000ニト") },
                    singleLine = true,
                    keyboardOptions = nextTextOptions,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = watchSpecs.coverGlass,
                    onValueChange = { onWatchSpecsChange(watchSpecs.copy(coverGlass = it)) },
                    label = { Text("風防 / ガラス") },
                    placeholder = { Text("例: サファイア") },
                    singleLine = true,
                    keyboardOptions = nextTextOptions,
                    modifier = Modifier.weight(1f),
                )
            }

            TriStateWatchFeatureRow(
                label = "常時表示（AOD）",
                value = watchSpecs.alwaysOnDisplay,
                onChange = { onWatchSpecsChange(watchSpecs.copy(alwaysOnDisplay = it)) },
            )
        }

        // 3. OS・性能・接続
        EditorSectionCard(
            title = "OS・性能・接続",
            subtitle = "OS・チップ・NFC/Suica・GPS・通信",
            icon = AppIcons.Memory,
            iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
            iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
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
                WatchOsType.entries.forEach { osType ->
                    val selected = watchSpecs.watchOsEnum == osType
                    ExpressiveFilterChip(
                        selected = selected,
                        onClick = {
                            haptics.selectionTick()
                            onWatchSpecsChange(
                                watchSpecs.copy(watchOs = if (selected) "" else osType.name),
                            )
                        },
                        label = osType.label,
                        modifier = Modifier.testTag("editor_watch_os_${osType.name.lowercase()}"),
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = watchSpecs.soc,
                    onValueChange = { onWatchSpecsChange(watchSpecs.copy(soc = it)) },
                    label = { Text("チップ / SoC") },
                    placeholder = { Text("例: Apple S10 / W5") },
                    singleLine = true,
                    keyboardOptions = nextTextOptions,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = watchSpecs.memoryStorage,
                    onValueChange = { onWatchSpecsChange(watchSpecs.copy(memoryStorage = it)) },
                    label = { Text("メモリ / 容量") },
                    placeholder = { Text("例: 2GB / 32GB") },
                    singleLine = true,
                    keyboardOptions = nextTextOptions,
                    modifier = Modifier.weight(1f),
                )
            }

            OutlinedTextField(
                value = watchSpecs.bluetoothVersion,
                onValueChange = { onWatchSpecsChange(watchSpecs.copy(bluetoothVersion = it)) },
                label = { Text("Bluetoothバージョン") },
                placeholder = { Text("例: 5.3") },
                singleLine = true,
                keyboardOptions = nextTextOptions,
                modifier = Modifier.fillMaxWidth(),
            )

            TriStateWatchFeatureRow(
                label = "Wi-Fi",
                value = watchSpecs.wifiSupport,
                onChange = { onWatchSpecsChange(watchSpecs.copy(wifiSupport = it)) },
            )
            TriStateWatchFeatureRow(
                label = "LTE / eSIM 単体通信",
                value = watchSpecs.lteEsim,
                onChange = { onWatchSpecsChange(watchSpecs.copy(lteEsim = it)) },
            )

            Text(
                text = "NFC・電子決済",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                listOf(
                    WatchNfcPayment.FELICA_SUICA,
                    WatchNfcPayment.NFC_ONLY,
                    WatchNfcPayment.NONE,
                ).forEach { nfc ->
                    val selected = watchSpecs.nfcPaymentEnum == nfc
                    ExpressiveFilterChip(
                        selected = selected,
                        onClick = {
                            haptics.selectionTick()
                            onWatchSpecsChange(
                                watchSpecs.copy(nfcPayment = if (selected) "" else nfc.name),
                            )
                        },
                        label = nfc.label,
                        modifier = Modifier.testTag("editor_watch_nfc_${nfc.name.lowercase()}"),
                    )
                }
            }

            Text(
                text = "GPS・測位",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                listOf(
                    WatchGpsType.DUAL_BAND,
                    WatchGpsType.SINGLE_BAND,
                    WatchGpsType.NONE,
                ).forEach { gps ->
                    val selected = watchSpecs.gpsTypeEnum == gps
                    ExpressiveFilterChip(
                        selected = selected,
                        onClick = {
                            haptics.selectionTick()
                            onWatchSpecsChange(
                                watchSpecs.copy(gpsType = if (selected) "" else gps.name),
                            )
                        },
                        label = gps.label,
                        modifier = Modifier.testTag("editor_watch_gps_${gps.name.lowercase()}"),
                    )
                }
            }
        }

        // 4. ヘルスケア・センサー・通話
        EditorSectionCard(
            title = "ヘルスケア・センサー・通話",
            subtitle = "心拍・SpO2・ECG・睡眠計測・Bluetooth通話",
            icon = AppIcons.MonitorHeart,
            iconContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
            iconTint = MaterialTheme.colorScheme.onTertiaryContainer,
        ) {
            Text(
                text = "対応センサー（複数選択）",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            val normalizedSensors = remember(watchSpecs.sensors) {
                WatchSensorPresets.normalizeList(watchSpecs.sensors)
            }
            val customSensors = remember(normalizedSensors) {
                normalizedSensors.filter { sensor ->
                    WatchSensorPresets.standardSensors.none { it.equals(sensor, ignoreCase = true) }
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                WatchSensorPresets.standardSensors.forEach { sensor ->
                    val selected = normalizedSensors.any { it.equals(sensor, ignoreCase = true) }
                    ExpressiveFilterChip(
                        selected = selected,
                        onClick = {
                            haptics.selectionTick()
                            val next = if (selected) {
                                normalizedSensors.filterNot { it.equals(sensor, ignoreCase = true) }
                            } else {
                                WatchSensorPresets.normalizeList(normalizedSensors + sensor)
                            }
                            onWatchSpecsChange(watchSpecs.copy(sensors = next))
                        },
                        label = sensor,
                    )
                }
                customSensors.forEach { custom ->
                    ExpressiveFilterChip(
                        selected = true,
                        onClick = {
                            haptics.selectionTick()
                            onWatchSpecsChange(
                                watchSpecs.copy(
                                    sensors = normalizedSensors.filterNot { it.equals(custom, ignoreCase = true) },
                                ),
                            )
                        },
                        label = "$custom ×",
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val addCustomSensor: () -> Unit = {
                    val trimmed = customSensorDraft.trim()
                    if (trimmed.isNotEmpty()) {
                        haptics.confirm()
                        onWatchSpecsChange(
                            watchSpecs.copy(
                                sensors = WatchSensorPresets.normalizeList(normalizedSensors + trimmed),
                            ),
                        )
                        customSensorDraft = ""
                    }
                }
                OutlinedTextField(
                    value = customSensorDraft,
                    onValueChange = { customSensorDraft = it },
                    label = { Text("その他のセンサーを追加") },
                    placeholder = { Text("例: 水深計 / 体組成") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { addCustomSensor() }),
                    modifier = Modifier.weight(1f),
                )
                FilledTonalIconButton(
                    onClick = addCustomSensor,
                    enabled = customSensorDraft.isNotBlank(),
                    modifier = Modifier.testTag("editor_watch_add_custom_sensor"),
                ) {
                    Icon(
                        imageVector = AppIcons.Add,
                        contentDescription = "センサーを追加",
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            OutlinedTextField(
                value = watchSpecs.customSensorsNote,
                onValueChange = { onWatchSpecsChange(watchSpecs.copy(customSensorsNote = it)) },
                label = { Text("ヘルスケア・センサー備考") },
                placeholder = { Text("例: ダイビング対応40m / 睡眠時無呼吸通知") },
                singleLine = true,
                keyboardOptions = nextTextOptions,
                modifier = Modifier.fillMaxWidth(),
            )

            TriStateWatchFeatureRow(
                label = "Bluetooth通話（マイク / スピーカー）",
                value = watchSpecs.bluetoothCalling,
                onChange = { onWatchSpecsChange(watchSpecs.copy(bluetoothCalling = it)) },
            )
        }

        // 5. バッテリー・充電・耐久性
        EditorSectionCard(
            title = "バッテリー・充電・耐久性",
            subtitle = "駆動時間・充電方式・防水耐衝撃・重量",
            icon = AppIcons.BatteryFull,
            iconContainerColor = MaterialTheme.colorScheme.secondaryContainer,
            iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = watchSpecs.batteryTypical,
                    onValueChange = { onWatchSpecsChange(watchSpecs.copy(batteryTypical = it)) },
                    label = { Text("通常使用") },
                    placeholder = { Text("例: 最大14日間 / 18時間") },
                    singleLine = true,
                    keyboardOptions = nextTextOptions,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("editor_watch_battery_input"),
                )
                OutlinedTextField(
                    value = watchSpecs.batterySaverOrGps,
                    onValueChange = { onWatchSpecsChange(watchSpecs.copy(batterySaverOrGps = it)) },
                    label = { Text("省電力 / GPS連続") },
                    placeholder = { Text("例: GPS連続40時間") },
                    singleLine = true,
                    keyboardOptions = nextTextOptions,
                    modifier = Modifier.weight(1f),
                )
            }

            Text(
                text = "充電方式",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                listOf(
                    WatchChargingType.MAGNETIC_WIRELESS,
                    WatchChargingType.PROPRIETARY_PIN,
                    WatchChargingType.SOLAR_HYBRID,
                ).forEach { charge ->
                    val selected = watchSpecs.chargingTypeEnum == charge
                    ExpressiveFilterChip(
                        selected = selected,
                        onClick = {
                            haptics.selectionTick()
                            onWatchSpecsChange(
                                watchSpecs.copy(chargingType = if (selected) "" else charge.name),
                            )
                        },
                        label = charge.label,
                    )
                }
            }

            OutlinedTextField(
                value = watchSpecs.fastChargingNote,
                onValueChange = { onWatchSpecsChange(watchSpecs.copy(fastChargingNote = it)) },
                label = { Text("急速充電メモ") },
                placeholder = { Text("例: 30分で80%充電") },
                singleLine = true,
                keyboardOptions = nextTextOptions,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = watchSpecs.waterDurability,
                onValueChange = { onWatchSpecsChange(watchSpecs.copy(waterDurability = it)) },
                label = { Text("防水・耐衝撃等級") },
                placeholder = { Text("例: 5ATM / IP68 / EN13319 / MIL-STD-810H") },
                singleLine = true,
                keyboardOptions = nextTextOptions,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("editor_watch_water_input"),
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = watchSpecs.weightBodyGrams,
                    onValueChange = { onWatchSpecsChange(watchSpecs.copy(weightBodyGrams = it)) },
                    label = { Text("本体重量") },
                    placeholder = { Text("例: 36.4g") },
                    singleLine = true,
                    keyboardOptions = nextTextOptions,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = watchSpecs.weightWithBandGrams,
                    onValueChange = { onWatchSpecsChange(watchSpecs.copy(weightWithBandGrams = it)) },
                    label = { Text("バンド込重量") },
                    placeholder = { Text("例: 58g") },
                    singleLine = true,
                    keyboardOptions = nextTextOptions,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun TriStateWatchFeatureRow(
    label: String,
    value: Boolean?,
    onChange: (Boolean?) -> Unit,
) {
    val haptics = rememberAppHaptics()
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ExpressiveFilterChip(
                selected = value == true,
                onClick = {
                    haptics.selectionTick()
                    onChange(if (value == true) null else true)
                },
                label = "対応",
            )
            ExpressiveFilterChip(
                selected = value == false,
                onClick = {
                    haptics.selectionTick()
                    onChange(if (value == false) null else false)
                },
                label = "非対応",
            )
        }
    }
}
