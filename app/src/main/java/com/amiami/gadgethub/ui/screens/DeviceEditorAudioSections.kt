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
import com.amiami.gadgethub.data.AudioAncType
import com.amiami.gadgethub.data.AudioChargingPort
import com.amiami.gadgethub.data.AudioCodecPresets
import com.amiami.gadgethub.data.AudioFitType
import com.amiami.gadgethub.data.AudioMultipoint
import com.amiami.gadgethub.data.AudioSpecs
import com.amiami.gadgethub.data.AudioSubtype
import com.amiami.gadgethub.ui.components.ExpressiveFilterChip
import com.amiami.gadgethub.ui.haptics.rememberAppHaptics
import com.amiami.gadgethub.ui.icons.AppIcons

/**
 * Modular Material 3 Expressive editor sections dedicated to [com.amiami.gadgethub.data.DeviceCategory.EARPHONES].
 * All fields are optional so users can record only what matters (from casual TWS notes to deep IEM specs).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DeviceEditorAudioSections(
    audioSpecs: AudioSpecs,
    referencePrice: String,
    onAudioSpecsChange: (AudioSpecs) -> Unit,
    onReferencePriceChange: (String) -> Unit,
    nextTextOptions: KeyboardOptions,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberAppHaptics()
    var customCodecDraft by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("editor_audio_sections"),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // 1. 形態・装着形式
        EditorSectionCard(
            title = "形態・装着形式",
            subtitle = "タイプ・フィット感・発売年",
            badgeText = "${audioSpecs.filledFieldCount()}項目",
            icon = AppIcons.Headphones,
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
                AudioSubtype.entries.forEach { subtype ->
                    val selected = audioSpecs.subtypeEnum == subtype
                    ExpressiveFilterChip(
                        selected = selected,
                        onClick = {
                            haptics.selectionTick()
                            onAudioSpecsChange(
                                audioSpecs.copy(subtype = if (selected) "" else subtype.name),
                            )
                        },
                        label = subtype.shortLabel,
                        modifier = Modifier.testTag("editor_audio_subtype_${subtype.name.lowercase()}"),
                    )
                }
            }

            Text(
                text = "装着形式",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                AudioFitType.entries.forEach { fit ->
                    val selected = audioSpecs.fitTypeEnum == fit
                    ExpressiveFilterChip(
                        selected = selected,
                        onClick = {
                            haptics.selectionTick()
                            onAudioSpecsChange(
                                audioSpecs.copy(fitType = if (selected) "" else fit.name),
                            )
                        },
                        label = fit.label,
                        modifier = Modifier.testTag("editor_audio_fit_${fit.name.lowercase()}"),
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = audioSpecs.releaseYear,
                    onValueChange = { onAudioSpecsChange(audioSpecs.copy(releaseYear = it)) },
                    label = { Text("発売年") },
                    placeholder = { Text("例: 2024") },
                    singleLine = true,
                    keyboardOptions = nextTextOptions,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = referencePrice,
                    onValueChange = onReferencePriceChange,
                    label = { Text("参考価格") },
                    placeholder = { Text("例: 39,800円") },
                    singleLine = true,
                    keyboardOptions = nextTextOptions,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // 2. 音響・ドライバー
        EditorSectionCard(
            title = "音響・ドライバー",
            subtitle = "ドライバー構成・周波数・インピーダンス（任意）",
            icon = AppIcons.GraphicEq,
            iconContainerColor = MaterialTheme.colorScheme.secondaryContainer,
            iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
        ) {
            OutlinedTextField(
                value = audioSpecs.driverConfig,
                onValueChange = { onAudioSpecsChange(audioSpecs.copy(driverConfig = it)) },
                label = { Text("ドライバー構成") },
                placeholder = { Text("例: 11mm ダイナミック + 1BA / 40mm") },
                singleLine = true,
                keyboardOptions = nextTextOptions,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("editor_audio_driver_input"),
            )
            OutlinedTextField(
                value = audioSpecs.frequencyResponse,
                onValueChange = { onAudioSpecsChange(audioSpecs.copy(frequencyResponse = it)) },
                label = { Text("再生周波数帯域") },
                placeholder = { Text("例: 20Hz - 40,000Hz") },
                singleLine = true,
                keyboardOptions = nextTextOptions,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = audioSpecs.impedanceOhm,
                    onValueChange = { onAudioSpecsChange(audioSpecs.copy(impedanceOhm = it)) },
                    label = { Text("インピーダンス") },
                    placeholder = { Text("例: 32Ω") },
                    singleLine = true,
                    keyboardOptions = nextTextOptions,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = audioSpecs.sensitivityDb,
                    onValueChange = { onAudioSpecsChange(audioSpecs.copy(sensitivityDb = it)) },
                    label = { Text("音圧感度") },
                    placeholder = { Text("例: 105dB/mW") },
                    singleLine = true,
                    keyboardOptions = nextTextOptions,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // 3. 接続・コーデック
        EditorSectionCard(
            title = "接続・コーデック",
            subtitle = "Bluetooth・ハイレゾコーデック・マルチポイント・有線端子",
            icon = AppIcons.Bluetooth,
            iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
            iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = audioSpecs.bluetoothVersion,
                    onValueChange = { onAudioSpecsChange(audioSpecs.copy(bluetoothVersion = it)) },
                    label = { Text("Bluetooth") },
                    placeholder = { Text("例: 5.3 / 5.4") },
                    singleLine = true,
                    keyboardOptions = nextTextOptions,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("editor_audio_bt_input"),
                )
                OutlinedTextField(
                    value = audioSpecs.wiredTerminal,
                    onValueChange = { onAudioSpecsChange(audioSpecs.copy(wiredTerminal = it)) },
                    label = { Text("有線端子 / リケーブル") },
                    placeholder = { Text("例: 3.5mm / 4.4mm / 2pin") },
                    singleLine = true,
                    keyboardOptions = nextTextOptions,
                    modifier = Modifier.weight(1f),
                )
            }

            Text(
                text = "対応コーデック（複数選択）",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            val normalizedCodecs = remember(audioSpecs.codecs) {
                AudioCodecPresets.normalizeList(audioSpecs.codecs)
            }
            val customCodecs = remember(normalizedCodecs) {
                normalizedCodecs.filter { codec ->
                    AudioCodecPresets.standardCodecs.none { it.equals(codec, ignoreCase = true) }
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                AudioCodecPresets.standardCodecs.forEach { codec ->
                    val selected = normalizedCodecs.any { it.equals(codec, ignoreCase = true) }
                    ExpressiveFilterChip(
                        selected = selected,
                        onClick = {
                            haptics.selectionTick()
                            val next = if (selected) {
                                normalizedCodecs.filterNot { it.equals(codec, ignoreCase = true) }
                            } else {
                                AudioCodecPresets.normalizeList(normalizedCodecs + codec)
                            }
                            onAudioSpecsChange(audioSpecs.copy(codecs = next))
                        },
                        label = codec,
                        modifier = Modifier.testTag("editor_audio_codec_${codec.lowercase().replace(" ", "_")}"),
                    )
                }
                customCodecs.forEach { custom ->
                    ExpressiveFilterChip(
                        selected = true,
                        onClick = {
                            haptics.selectionTick()
                            onAudioSpecsChange(
                                audioSpecs.copy(
                                    codecs = normalizedCodecs.filterNot { it.equals(custom, ignoreCase = true) },
                                ),
                            )
                        },
                        label = "$custom ×",
                    )
                }
            }

            // Custom codec quick-add row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val addCustomCodec: () -> Unit = {
                    val trimmed = customCodecDraft.trim()
                    if (trimmed.isNotEmpty()) {
                        haptics.confirm()
                        onAudioSpecsChange(
                            audioSpecs.copy(
                                codecs = AudioCodecPresets.normalizeList(normalizedCodecs + trimmed),
                            ),
                        )
                        customCodecDraft = ""
                    }
                }
                OutlinedTextField(
                    value = customCodecDraft,
                    onValueChange = { customCodecDraft = it },
                    label = { Text("その他のコーデックを追加") },
                    placeholder = { Text("例: SSC / aptX HD") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { addCustomCodec() }),
                    modifier = Modifier.weight(1f),
                )
                FilledTonalIconButton(
                    onClick = addCustomCodec,
                    enabled = customCodecDraft.isNotBlank(),
                    modifier = Modifier.testTag("editor_audio_add_custom_codec"),
                ) {
                    Icon(
                        imageVector = AppIcons.Add,
                        contentDescription = "コーデックを追加",
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            Text(
                text = "マルチポイント",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                listOf(
                    AudioMultipoint.NONE,
                    AudioMultipoint.TWO_DEVICES,
                    AudioMultipoint.THREE_OR_MORE,
                ).forEach { mp ->
                    val selected = audioSpecs.multipointEnum == mp
                    ExpressiveFilterChip(
                        selected = selected,
                        onClick = {
                            haptics.selectionTick()
                            onAudioSpecsChange(
                                audioSpecs.copy(multipoint = if (selected) "" else mp.name),
                            )
                        },
                        label = mp.label,
                    )
                }
            }
        }

        // 4. ノイキャン・機能
        EditorSectionCard(
            title = "ノイキャン・機能",
            subtitle = "ANC・外音取り込み・空間オーディオ・マイク",
            icon = AppIcons.NoiseControlOff,
            iconContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
            iconTint = MaterialTheme.colorScheme.onTertiaryContainer,
        ) {
            Text(
                text = "ノイズキャンセリング（ANC）",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                listOf(
                    AudioAncType.NONE,
                    AudioAncType.SUPPORTED,
                    AudioAncType.ADAPTIVE,
                ).forEach { anc ->
                    val selected = audioSpecs.ancTypeEnum == anc
                    ExpressiveFilterChip(
                        selected = selected,
                        onClick = {
                            haptics.selectionTick()
                            onAudioSpecsChange(
                                audioSpecs.copy(ancType = if (selected) "" else anc.name),
                            )
                        },
                        label = anc.label,
                        modifier = Modifier.testTag("editor_audio_anc_${anc.name.lowercase()}"),
                    )
                }
            }

            OutlinedTextField(
                value = audioSpecs.ancMaxDb,
                onValueChange = { onAudioSpecsChange(audioSpecs.copy(ancMaxDb = it)) },
                label = { Text("ANC 最大低減（任意）") },
                placeholder = { Text("例: -50dB") },
                singleLine = true,
                keyboardOptions = nextTextOptions,
                modifier = Modifier.fillMaxWidth(),
            )

            TriStateAudioFeatureRow(
                label = "外音取り込み",
                value = audioSpecs.ambientSound,
                onChange = { onAudioSpecsChange(audioSpecs.copy(ambientSound = it)) },
            )
            if (audioSpecs.ambientSound == true || audioSpecs.ambientSoundNote.isNotBlank()) {
                OutlinedTextField(
                    value = audioSpecs.ambientSoundNote,
                    onValueChange = { onAudioSpecsChange(audioSpecs.copy(ambientSoundNote = it)) },
                    label = { Text("外音取り込みメモ") },
                    placeholder = { Text("例: 20段階調整 / 会話感知") },
                    singleLine = true,
                    keyboardOptions = nextTextOptions,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            TriStateAudioFeatureRow(
                label = "空間オーディオ",
                value = audioSpecs.spatialAudio,
                onChange = { onAudioSpecsChange(audioSpecs.copy(spatialAudio = it)) },
            )
            TriStateAudioFeatureRow(
                label = "装着検出（着脱自動再生）",
                value = audioSpecs.wearDetection,
                onChange = { onAudioSpecsChange(audioSpecs.copy(wearDetection = it)) },
            )
            TriStateAudioFeatureRow(
                label = "低遅延 / ゲームモード",
                value = audioSpecs.lowLatencyMode,
                onChange = { onAudioSpecsChange(audioSpecs.copy(lowLatencyMode = it)) },
            )

            OutlinedTextField(
                value = audioSpecs.micCallNote,
                onValueChange = { onAudioSpecsChange(audioSpecs.copy(micCallNote = it)) },
                label = { Text("マイク・通話ノイキャン備考") },
                placeholder = { Text("例: 6マイク + AIノイズ低減 / 骨伝導センサー") },
                singleLine = true,
                keyboardOptions = nextTextOptions,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        // 5. バッテリー・充電
        EditorSectionCard(
            title = "バッテリー・充電",
            subtitle = "単体・ケース込み再生時間・急速充電・Qi",
            icon = AppIcons.BatteryFull,
            iconContainerColor = MaterialTheme.colorScheme.secondaryContainer,
            iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = audioSpecs.batteryUnitAncOn,
                    onValueChange = { onAudioSpecsChange(audioSpecs.copy(batteryUnitAncOn = it)) },
                    label = { Text("単体（ANC ON）") },
                    placeholder = { Text("例: 8時間") },
                    singleLine = true,
                    keyboardOptions = nextTextOptions,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = audioSpecs.batteryUnitAncOff,
                    onValueChange = { onAudioSpecsChange(audioSpecs.copy(batteryUnitAncOff = it)) },
                    label = { Text("単体（ANC OFF）") },
                    placeholder = { Text("例: 12時間") },
                    singleLine = true,
                    keyboardOptions = nextTextOptions,
                    modifier = Modifier.weight(1f),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = audioSpecs.batteryTotalAncOn,
                    onValueChange = { onAudioSpecsChange(audioSpecs.copy(batteryTotalAncOn = it)) },
                    label = { Text("ケース込（ON）") },
                    placeholder = { Text("例: 24時間") },
                    singleLine = true,
                    keyboardOptions = nextTextOptions,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = audioSpecs.batteryTotalAncOff,
                    onValueChange = { onAudioSpecsChange(audioSpecs.copy(batteryTotalAncOff = it)) },
                    label = { Text("ケース込（OFF）") },
                    placeholder = { Text("例: 36時間") },
                    singleLine = true,
                    keyboardOptions = nextTextOptions,
                    modifier = Modifier.weight(1f),
                )
            }
            OutlinedTextField(
                value = audioSpecs.fastChargingNote,
                onValueChange = { onAudioSpecsChange(audioSpecs.copy(fastChargingNote = it)) },
                label = { Text("急速充電メモ") },
                placeholder = { Text("例: 5分充電で約1時間再生") },
                singleLine = true,
                keyboardOptions = nextTextOptions,
                modifier = Modifier.fillMaxWidth(),
            )

            Text(
                text = "充電端子",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                listOf(
                    AudioChargingPort.USB_C,
                    AudioChargingPort.LIGHTNING,
                    AudioChargingPort.MICRO_USB,
                    AudioChargingPort.PROPRIETARY,
                    AudioChargingPort.NONE_WIRED,
                ).forEach { port ->
                    val selected = audioSpecs.chargingPortEnum == port
                    ExpressiveFilterChip(
                        selected = selected,
                        onClick = {
                            haptics.selectionTick()
                            onAudioSpecsChange(
                                audioSpecs.copy(chargingPort = if (selected) "" else port.name),
                            )
                        },
                        label = port.label,
                    )
                }
            }

            TriStateAudioFeatureRow(
                label = "ワイヤレス充電（Qi）",
                value = audioSpecs.wirelessCharging,
                onChange = { onAudioSpecsChange(audioSpecs.copy(wirelessCharging = it)) },
            )
        }

        // 6. 防水・物理・その他
        EditorSectionCard(
            title = "防水・物理・その他",
            subtitle = "防水防塵等級・重量・イヤーピース・専用アプリ",
            icon = AppIcons.WaterDrop,
            iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
            iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
        ) {
            OutlinedTextField(
                value = audioSpecs.waterResistance,
                onValueChange = { onAudioSpecsChange(audioSpecs.copy(waterResistance = it)) },
                label = { Text("防水・防塵等級") },
                placeholder = { Text("例: IPX4 / IP55 / IP68") },
                singleLine = true,
                keyboardOptions = nextTextOptions,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("editor_audio_water_input"),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = audioSpecs.weightUnitGrams,
                    onValueChange = { onAudioSpecsChange(audioSpecs.copy(weightUnitGrams = it)) },
                    label = { Text("本体重量") },
                    placeholder = { Text("例: 5.9g / 250g") },
                    singleLine = true,
                    keyboardOptions = nextTextOptions,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = audioSpecs.weightCaseGrams,
                    onValueChange = { onAudioSpecsChange(audioSpecs.copy(weightCaseGrams = it)) },
                    label = { Text("ケース重量") },
                    placeholder = { Text("例: 39g") },
                    singleLine = true,
                    keyboardOptions = nextTextOptions,
                    modifier = Modifier.weight(1f),
                )
            }
            OutlinedTextField(
                value = audioSpecs.earTipsMemo,
                onValueChange = { onAudioSpecsChange(audioSpecs.copy(earTipsMemo = it)) },
                label = { Text("付属・交換イヤーピースメモ") },
                placeholder = { Text("例: AZLA SednaEarfit MAX Mサイズ") },
                singleLine = true,
                keyboardOptions = nextTextOptions,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = audioSpecs.appEqMemo,
                onValueChange = { onAudioSpecsChange(audioSpecs.copy(appEqMemo = it)) },
                label = { Text("専用アプリ / EQ") },
                placeholder = { Text("例: Sound Connect / 10バンドEQ") },
                singleLine = true,
                keyboardOptions = nextTextOptions,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun TriStateAudioFeatureRow(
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
