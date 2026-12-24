package com.amiami.gadgethub.data

import com.amiami.gadgethub.util.ScoreAxis
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.math.roundToInt

data class GeminiModelOption(
    val id: String,
    val displayName: String,
    val description: String = "",
    val tier: GeminiModelTier = GeminiModelPolicy.classifyTier(id, displayName),
)

data class GeminiConnectionTestResult(
    val isSuccess: Boolean,
    val message: String,
    val isPartialWarning: Boolean = false,
)

data class AiPcCandidate(
    val label: String,
    val cpu: String = "",
    val ramStorage: String = "",
    val gpuOrDisplay: String = "",
    val year: String = "",
    val skuHint: String = "",
)

data class AiGroundingSource(
    val title: String,
    val url: String,
)

data class AiDeviceSpecDraft(
    val name: String,
    val manufacturer: String = "",
    val category: DeviceCategory = DeviceCategory.SMARTPHONE,
    val osRom: String = "",
    val soc: String = "",
    val memoryStorage: String = "",
    val displaySpec: String = "",
    val battery: String = "",
    val charging: String = "",
    val speaker: String = "",
    val weight: String = "",
    val felicaSupport: String = "",
    val simInfo: String = "",
    val waterResistance: String = "",
    val cameraRear: String = "",
    val cameraFront: String = "",
    val bandNotes: String = "",
    val referencePrice: String = "",
    val colorName: String = "",
    val colorHex: Long = 0xFF3A6EA5L,
    val summaryMemo: String = "",
    val axisScores: Map<ScoreAxis, Int> = emptyMap(),
    val audioSpecs: AudioSpecs? = null,
    val watchSpecs: WatchSpecs? = null,
    val pcSpecs: PcSpecs? = null,
    val matchedModelName: String = "",
    val variantNote: String = "",
    val confidence: String = "",
    val needsDisambiguation: Boolean = false,
    val candidates: List<AiPcCandidate> = emptyList(),
    val groundingSources: List<AiGroundingSource> = emptyList(),
    val fallbackNotice: String? = null,
    val resolvedModelId: String = "",
    val didFallbackToFlashLite: Boolean = false,
) {
    fun countFilledSpecFields(overrideCategory: DeviceCategory = category): Int {
        return when (overrideCategory) {
            DeviceCategory.EARPHONES -> {
                val a = audioSpecs
                listOfNotNull(
                    manufacturer.takeIf { it.isNotBlank() },
                    referencePrice.takeIf { it.isNotBlank() },
                    a?.subtypeLabel?.takeIf { it.isNotBlank() },
                    a?.fitTypeLabel?.takeIf { it.isNotBlank() },
                    a?.driverConfig?.takeIf { it.isNotBlank() },
                    a?.bluetoothVersion?.takeIf { it.isNotBlank() },
                    a?.codecs?.takeIf { it.isNotEmpty() }?.joinToString(),
                    a?.formatAncSummary()?.takeIf { it.isNotBlank() },
                    a?.batteryUnitAncOn?.takeIf { it.isNotBlank() },
                    a?.batteryTotalAncOn?.takeIf { it.isNotBlank() },
                    a?.waterResistance?.ifBlank { waterResistance }?.takeIf { it.isNotBlank() },
                    a?.weightUnitGrams?.ifBlank { weight }?.takeIf { it.isNotBlank() },
                    a?.chargingPortLabel?.takeIf { it.isNotBlank() },
                ).size
            }
            DeviceCategory.SMARTWATCH -> {
                val w = watchSpecs
                listOfNotNull(
                    manufacturer.takeIf { it.isNotBlank() },
                    referencePrice.takeIf { it.isNotBlank() },
                    w?.watchOsLabel?.ifBlank { osRom }?.takeIf { it.isNotBlank() },
                    w?.caseSizeMm?.takeIf { it.isNotBlank() },
                    w?.displaySizeInch?.ifBlank { displaySpec }?.takeIf { it.isNotBlank() },
                    w?.panelTypeLabel?.takeIf { it.isNotBlank() },
                    w?.soc?.ifBlank { soc }?.takeIf { it.isNotBlank() },
                    w?.nfcPaymentLabel?.ifBlank { felicaSupport }?.takeIf { it.isNotBlank() },
                    w?.gpsTypeLabel?.takeIf { it.isNotBlank() },
                    w?.batteryTypical?.ifBlank { battery }?.takeIf { it.isNotBlank() },
                    w?.waterDurability?.ifBlank { waterResistance }?.takeIf { it.isNotBlank() },
                    w?.weightBodyGrams?.ifBlank { weight }?.takeIf { it.isNotBlank() },
                    w?.sensors?.takeIf { it.isNotEmpty() }?.joinToString(),
                ).size
            }
            DeviceCategory.PC -> {
                val p = pcSpecs
                listOfNotNull(
                    manufacturer.takeIf { it.isNotBlank() },
                    referencePrice.takeIf { it.isNotBlank() },
                    p?.subtypeLabel?.takeIf { it.isNotBlank() },
                    p?.cpuModel?.ifBlank { soc }?.takeIf { it.isNotBlank() },
                    p?.gpuModel?.takeIf { it.isNotBlank() },
                    p?.memoryCapacityGb?.ifBlank { memoryStorage }?.takeIf { it.isNotBlank() },
                    p?.storageSummary?.takeIf { it.isNotBlank() },
                    p?.formatDisplaySummary()?.ifBlank { displaySpec }?.takeIf { it.isNotBlank() },
                    p?.osLabel?.ifBlank { osRom }?.takeIf { it.isNotBlank() },
                    p?.wifiLabel?.takeIf { it.isNotBlank() },
                    p?.ports?.takeIf { it.isNotEmpty() }?.joinToString(),
                    p?.formatPowerOrBatterySummary()?.ifBlank { battery }?.takeIf { it.isNotBlank() },
                    p?.weightLabel?.ifBlank { weight }?.takeIf { it.isNotBlank() },
                ).size
            }
            else -> listOf(
                manufacturer,
                osRom,
                soc,
                memoryStorage,
                displaySpec,
                battery,
                charging,
                speaker,
                weight,
                felicaSupport,
                simInfo,
                waterResistance,
                cameraRear,
                cameraFront,
                referencePrice,
            ).count { it.isNotBlank() }
        }
    }

    fun toCompareSpecDraft(): CompareSpecDraft = CompareSpecDraft(
        name = name,
        category = category,
        manufacturer = manufacturer,
        releaseOrPurchaseYear = audioSpecs?.releaseYear?.takeIf { it.isNotBlank() }
            ?: watchSpecs?.releaseYear?.takeIf { it.isNotBlank() }
            ?: pcSpecs?.releaseYear.orEmpty(),
        displaySpec = displaySpec.ifBlank {
            pcSpecs?.formatDisplaySummary()?.takeIf { it.isNotBlank() }
                ?: watchSpecs?.formatDisplaySummary().orEmpty()
        },
        soc = soc.ifBlank {
            pcSpecs?.formatCompactCpuLabel()?.takeIf { it.isNotBlank() }
                ?: watchSpecs?.soc.orEmpty()
        },
        memoryStorage = memoryStorage.ifBlank {
            pcSpecs?.formatCompactMemoryStorage()?.takeIf { it.isNotBlank() }
                ?: watchSpecs?.memoryStorage.orEmpty()
        },
        battery = battery.ifBlank {
            pcSpecs?.formatPowerOrBatterySummary()?.takeIf { it.isNotBlank() }
                ?: watchSpecs?.formatCompactBatteryLabel().orEmpty()
        },
        charging = charging.ifBlank {
            pcSpecs?.chargingLabel?.takeIf { it.isNotBlank() }
                ?: watchSpecs?.formatChargingSummary().orEmpty()
        },
        weight = weight.ifBlank {
            audioSpecs?.formatWeightSummary()?.takeIf { it.isNotBlank() }
                ?: watchSpecs?.formatCompactWeightLabel()?.takeIf { it.isNotBlank() }
                ?: pcSpecs?.formatWeightSummary().orEmpty()
        },
        felicaSupport = felicaSupport.ifBlank { watchSpecs?.nfcPaymentLabel.orEmpty() },
        speaker = speaker.ifBlank { pcSpecs?.speakerMicMemo.orEmpty() },
        osRom = osRom.ifBlank {
            pcSpecs?.osLabel?.takeIf { it.isNotBlank() }
                ?: watchSpecs?.watchOsLabel.orEmpty()
        },
        referencePrice = referencePrice,
        simInfo = listOfNotNull(
            simInfo.takeIf { it.isNotBlank() },
            bandNotes.takeIf { it.isNotBlank() && !simInfo.contains(it, ignoreCase = true) },
        ).joinToString(" / "),
        waterResistance = waterResistance.ifBlank {
            audioSpecs?.waterResistance?.takeIf { it.isNotBlank() }
                ?: watchSpecs?.waterDurability.orEmpty()
        },
        cameraRear = cameraRear,
        cameraFront = cameraFront,
        notes = summaryMemo,
        audioSpecs = audioSpecs ?: AudioSpecs(),
        watchSpecs = watchSpecs ?: WatchSpecs(),
        pcSpecs = pcSpecs ?: PcSpecs(),
    )

    fun inferIllustrationPreset(overrideCategory: DeviceCategory = category): DeviceIllustrationPreset {
        val frameColor = IllustrationFrameColor.closestForColorHex(colorHex)
        val lowerName = "$manufacturer $name $colorName".lowercase()
        return when (overrideCategory) {
            DeviceCategory.SMARTWATCH -> {
                val w = watchSpecs ?: WatchSpecs()
                val shape = when (w.caseShapeEnum) {
                    WatchCaseShape.SQUARE -> IllustrationWatchShape.SQUARE
                    WatchCaseShape.RECTANGLE -> IllustrationWatchShape.RECTANGLE
                    WatchCaseShape.CUSHION -> IllustrationWatchShape.CUSHION
                    WatchCaseShape.ROUND -> IllustrationWatchShape.ROUND
                    null -> when {
                        w.subtypeEnum == WatchSubtype.SMART_BAND || lowerName.contains("band") || lowerName.contains("バンド") ->
                            IllustrationWatchShape.RECTANGLE
                        lowerName.contains("apple watch") || lowerName.contains("bip") || lowerName.contains("fit 3") ||
                            lowerName.contains("fit 4") || lowerName.contains("versa") || lowerName.contains("sense") ->
                            IllustrationWatchShape.SQUARE
                        lowerName.contains("ultra") && lowerName.contains("galaxy") ->
                            IllustrationWatchShape.CUSHION
                        else -> IllustrationWatchShape.ROUND
                    }
                }
                val isTough = lowerName.contains("ultra") || lowerName.contains("fenix") ||
                    lowerName.contains("instinct") || lowerName.contains("t-rex") ||
                    lowerName.contains("g-shock") || w.subtypeEnum == WatchSubtype.SPORTS_GPS
                val sideParts = when {
                    shape == IllustrationWatchShape.RECTANGLE -> IllustrationWatchSideParts.NONE
                    isTough -> IllustrationWatchSideParts.TOUGH_ORANGE
                    lowerName.contains("apple watch") || lowerName.contains("pixel watch") -> IllustrationWatchSideParts.CROWN
                    lowerName.contains("garmin") || lowerName.contains("galaxy watch") -> IllustrationWatchSideParts.TWO_BUTTONS
                    else -> IllustrationWatchSideParts.CROWN
                }
                val bezel = when {
                    isTough -> IllustrationWatchBezel.TOUGH
                    shape == IllustrationWatchShape.ROUND && (lowerName.contains("classic") || lowerName.contains("gt")) ->
                        IllustrationWatchBezel.GRADUATED
                    else -> IllustrationWatchBezel.SLIM
                }
                val bandMaterial = when (w.bandMaterialEnum) {
                    WatchBandMaterial.LEATHER -> IllustrationWatchBandMaterial.LEATHER
                    WatchBandMaterial.METAL_LINK -> IllustrationWatchBandMaterial.METAL_LINK
                    WatchBandMaterial.MILANESE -> IllustrationWatchBandMaterial.MILANESE
                    WatchBandMaterial.NYLON -> IllustrationWatchBandMaterial.NYLON_LOOP
                    else -> IllustrationWatchBandMaterial.SPORT_SILICONE
                }
                val watchFace = when {
                    isTough -> IllustrationWatchFace.OUTDOOR
                    w.subtypeEnum == WatchSubtype.HYBRID -> IllustrationWatchFace.ANALOG
                    lowerName.contains("apple watch") -> IllustrationWatchFace.ACTIVITY_RING
                    shape == IllustrationWatchShape.ROUND && bandMaterial == IllustrationWatchBandMaterial.LEATHER ->
                        IllustrationWatchFace.ANALOG
                    else -> IllustrationWatchFace.DIGITAL
                }
                val bandColor = when {
                    isTough && (lowerName.contains("ultra") || lowerName.contains("orange") || lowerName.contains("オレンジ")) ->
                        IllustrationWatchBandColor.ORANGE
                    bandMaterial == IllustrationWatchBandMaterial.LEATHER -> IllustrationWatchBandColor.BROWN
                    bandMaterial == IllustrationWatchBandMaterial.METAL_LINK -> IllustrationWatchBandColor.SILVER
                    bandMaterial == IllustrationWatchBandMaterial.MILANESE && frameColor == IllustrationFrameColor.GOLD ->
                        IllustrationWatchBandColor.GOLD
                    frameColor == IllustrationFrameColor.NAVY || frameColor == IllustrationFrameColor.BLUE ->
                        IllustrationWatchBandColor.NAVY
                    frameColor == IllustrationFrameColor.WHITE -> IllustrationWatchBandColor.WHITE
                    frameColor == IllustrationFrameColor.GREEN -> IllustrationWatchBandColor.OLIVE
                    else -> IllustrationWatchBandColor.BLACK
                }
                DeviceIllustrationPreset(
                    deviceType = IllustrationDeviceType.SMARTWATCH,
                    frameColor = if (w.caseMaterialEnum == WatchCaseMaterial.TITANIUM) {
                        IllustrationFrameColor.TITANIUM
                    } else {
                        frameColor
                    },
                    watchShape = shape,
                    watchSideParts = sideParts,
                    watchBezel = bezel,
                    watchBandMaterial = bandMaterial,
                    watchFace = watchFace,
                    watchBandColor = bandColor,
                )
            }
            DeviceCategory.EARPHONES -> {
                val a = audioSpecs ?: AudioSpecs()
                val form = when (a.subtypeEnum) {
                    AudioSubtype.WIRELESS_HEADPHONE, AudioSubtype.WIRED_HEADPHONE ->
                        IllustrationAudioForm.OVER_EAR_HEADPHONE
                    AudioSubtype.OPEN_EAR, AudioSubtype.BONE_CONDUCTION ->
                        IllustrationAudioForm.OPEN_EAR_CUFF
                    AudioSubtype.WIRED_EARPHONE ->
                        IllustrationAudioForm.WIRED_IEM
                    else -> when {
                        lowerName.contains("wf-1000") || lowerName.contains("buds2") ||
                            lowerName.contains("buds fe") || lowerName.contains("pixel buds") ||
                            lowerName.contains("momentum true") -> IllustrationAudioForm.TWS_BEAN
                        else -> IllustrationAudioForm.TWS_STICK
                    }
                }
                val tip = if (a.fitTypeEnum == AudioFitType.INNER_EAR || a.fitTypeEnum == AudioFitType.OPEN_EAR) {
                    IllustrationAudioTip.INNER_EAR
                } else {
                    IllustrationAudioTip.CANAL
                }
                val finish = when {
                    lowerName.contains("nothing") || lowerName.contains("transparent") || lowerName.contains("クリア") ->
                        IllustrationAudioFinish.SKELETON
                    lowerName.contains("airpods") -> IllustrationAudioFinish.GLOSSY
                    else -> IllustrationAudioFinish.MATTE
                }
                DeviceIllustrationPreset(
                    deviceType = IllustrationDeviceType.EARPHONES,
                    frameColor = frameColor,
                    audioForm = form,
                    audioLayout = if (form.supportsCaseLayout) {
                        IllustrationAudioLayout.BUDS_AND_CASE
                    } else {
                        IllustrationAudioLayout.BUDS_ONLY
                    },
                    audioTip = tip,
                    audioFinish = finish,
                )
            }
            DeviceCategory.PC -> {
                val p = pcSpecs ?: PcSpecs()
                val subtype = p.subtypeEnum
                when {
                    subtype == PcSubtype.MINI_PC ||
                        lowerName.contains("mac mini") || lowerName.contains("mac studio") ||
                        lowerName.contains("nuc") || lowerName.contains("gmktec") ||
                        lowerName.contains("minisforum") || lowerName.contains("beelink") ||
                        lowerName.contains("ミニpc") || lowerName.contains("mini pc") -> {
                        val isMacMiniStyle = lowerName.contains("mac mini") || lowerName.contains("mac studio")
                        val isEgpu = p.gpuTypeEnum == PcGpuType.EGPU_DOCK || lowerName.contains("egpu")
                        DeviceIllustrationPreset(
                            deviceType = IllustrationDeviceType.MINI_PC,
                            frameColor = if (isMacMiniStyle) IllustrationFrameColor.SILVER else frameColor,
                            miniPcShape = if (isMacMiniStyle) {
                                IllustrationMiniPcShape.ROUNDED_ALUMINUM
                            } else {
                                IllustrationMiniPcShape.SQUARE_BOX
                            },
                            miniPcPlacement = if (isEgpu) {
                                IllustrationMiniPcPlacement.EGPU_DOCK_COMBO
                            } else {
                                IllustrationMiniPcPlacement.HORIZONTAL
                            },
                            miniPcFinish = if (isMacMiniStyle) {
                                IllustrationMiniPcFinish.ALUMINUM_FLAT
                            } else {
                                IllustrationMiniPcFinish.SIDE_VENT_GRILL
                            },
                            pcLedColor = if (isMacMiniStyle) IllustrationPcLedColor.WHITE else IllustrationPcLedColor.CYAN,
                        )
                    }
                    subtype == PcSubtype.ALL_IN_ONE || lowerName.contains("imac") || lowerName.contains("一体型") -> {
                        DeviceIllustrationPreset(
                            deviceType = IllustrationDeviceType.DESKTOP,
                            frameColor = frameColor,
                            desktopCase = IllustrationDesktopCase.ALL_IN_ONE,
                            desktopSidePanel = IllustrationDesktopSidePanel.SOLID,
                            desktopInterior = IllustrationDesktopInterior.MINIMAL_SILENT,
                            desktopFront = IllustrationDesktopFront.FLAT_MINIMAL,
                            desktopSetup = IllustrationDesktopSetup.TOWER_ONLY,
                            pcLedColor = IllustrationPcLedColor.NONE,
                        )
                    }
                    subtype == PcSubtype.DESKTOP_TOWER || subtype == PcSubtype.DESKTOP_SFF ||
                        lowerName.contains("デスクトップ") || lowerName.contains("tower") ||
                        lowerName.contains("galleria") || lowerName.contains("omen desktop") ||
                        lowerName.contains("自作") -> {
                        val isSff = subtype == PcSubtype.DESKTOP_SFF || lowerName.contains("sff") || lowerName.contains("itx")
                        val isGamingTower = lowerName.contains("gaming") || lowerName.contains("rog") ||
                            lowerName.contains("galleria") || p.gpuTypeEnum == PcGpuType.DEDICATED
                        DeviceIllustrationPreset(
                            deviceType = IllustrationDeviceType.DESKTOP,
                            frameColor = frameColor,
                            desktopCase = if (isSff) IllustrationDesktopCase.SFF_SLIM else IllustrationDesktopCase.MID_TOWER,
                            desktopSidePanel = if (isGamingTower) {
                                IllustrationDesktopSidePanel.CLEAR_GLASS
                            } else {
                                IllustrationDesktopSidePanel.SMOKED_GLASS
                            },
                            desktopInterior = when {
                                p.coolingTypeEnum == PcCoolingType.AIO_LIQUID -> IllustrationDesktopInterior.AIO_LIQUID
                                isGamingTower -> IllustrationDesktopInterior.RGB_FANS_GPU
                                else -> IllustrationDesktopInterior.MINIMAL_SILENT
                            },
                            desktopFront = IllustrationDesktopFront.MESH_AIRFLOW,
                            desktopSetup = IllustrationDesktopSetup.TOWER_ONLY,
                            pcLedColor = if (isGamingTower) IllustrationPcLedColor.CYAN else IllustrationPcLedColor.WHITE,
                        )
                    }
                    else -> {
                        val isGaming = subtype == PcSubtype.GAMING_LAPTOP ||
                            lowerName.contains("rog") || lowerName.contains("legion") ||
                            lowerName.contains("omen") || lowerName.contains("razer blade") ||
                            lowerName.contains("alienware") || lowerName.contains("ゲーミング")
                        val isTwoInOne = subtype == PcSubtype.TWO_IN_ONE ||
                            lowerName.contains("2-in-1") || lowerName.contains("yoga") || lowerName.contains("360")
                        val isMacBook = lowerName.contains("macbook")
                        DeviceIllustrationPreset(
                            deviceType = IllustrationDeviceType.LAPTOP,
                            frameColor = if (isMacBook && frameColor == IllustrationFrameColor.BLUE) {
                                IllustrationFrameColor.SILVER
                            } else {
                                frameColor
                            },
                            laptopForm = when {
                                isTwoInOne -> IllustrationLaptopForm.TWO_IN_ONE
                                isGaming -> IllustrationLaptopForm.GAMING
                                else -> IllustrationLaptopForm.CLAMSHELL
                            },
                            laptopBezel = if (isMacBook) IllustrationLaptopBezel.NOTCH else IllustrationLaptopBezel.SLIM_FULL,
                            laptopScreen = if (isMacBook) {
                                IllustrationLaptopScreen.LIGHT_AURORA
                            } else {
                                IllustrationLaptopScreen.DARK_GRADIENT
                            },
                            laptopKeyboard = when {
                                isGaming -> IllustrationLaptopKeyboard.RGB_GAMING
                                p.keyboardBacklight == false -> IllustrationLaptopKeyboard.STANDARD
                                else -> IllustrationLaptopKeyboard.WHITE_BACKLIT
                            },
                            laptopFinish = when (p.bodyMaterialEnum) {
                                PcBodyMaterial.RESIN -> IllustrationLaptopFinish.BLACK_RESIN
                                PcBodyMaterial.MAGNESIUM -> IllustrationLaptopFinish.ANODIZED
                                else -> if (lowerName.contains("thinkpad")) {
                                    IllustrationLaptopFinish.BLACK_RESIN
                                } else {
                                    IllustrationLaptopFinish.ALUMINUM_MATTE
                                }
                            },
                        )
                    }
                }
            }
            DeviceCategory.TABLET -> DeviceIllustrationPreset(
                deviceType = IllustrationDeviceType.TABLET,
                orientation = IllustrationOrientation.LANDSCAPE,
                cutout = IllustrationCutoutType.NONE,
                frameStyle = IllustrationFrameStyle.FULL_SCREEN,
                frameColor = frameColor,
                classicHomeButton = false,
            )
            else -> {
                val isIphoneDynamic = lowerName.contains("iphone") &&
                    (lowerName.contains("14 pro") || lowerName.contains("15") ||
                        lowerName.contains("16") || lowerName.contains("17"))
                DeviceIllustrationPreset(
                    deviceType = IllustrationDeviceType.SMARTPHONE,
                    orientation = IllustrationOrientation.PORTRAIT,
                    cutout = if (isIphoneDynamic) {
                        IllustrationCutoutType.DYNAMIC_ISLAND
                    } else {
                        IllustrationCutoutType.CENTER_PUNCH
                    },
                    frameStyle = IllustrationFrameStyle.FULL_SCREEN,
                    frameColor = frameColor,
                    classicHomeButton = false,
                )
            }
        }
    }

    fun toNewDeviceEntity(
        overrideCategory: DeviceCategory = category,
        ownershipStatus: DeviceOwnershipStatus = DeviceOwnershipStatus.OWNED,
    ): DeviceEntity {
        val presetUri = inferIllustrationPreset(overrideCategory).toUriString()
        val base = DeviceEntity(
            id = 0L,
            name = name.trim(),
            category = overrideCategory.name,
            isOwned = ownershipStatus == DeviceOwnershipStatus.OWNED,
            ownershipStatus = ownershipStatus.name,
            role = ownershipStatus.label,
            imagePath = presetUri,
            colorName = colorName.ifBlank { "ブルー" },
            colorHex = colorHex,
            isAiDraft = true,
        )
        return mergeIntoDevice(base = base, overwriteAll = true).copy(
            category = overrideCategory.name,
            ownershipStatus = ownershipStatus.name,
            isOwned = ownershipStatus == DeviceOwnershipStatus.OWNED,
            imagePath = presetUri,
        )
    }

    fun mergeIntoDevice(
        base: DeviceEntity,
        overwriteAll: Boolean,
    ): DeviceEntity {
        fun pick(existing: String, incoming: String): String {
            val cleanIn = incoming.trim()
            if (cleanIn.isBlank()) return existing
            val existingMissing = existing.isBlank() || existing == "未確認" || existing == "要確認"
            return if (overwriteAll || existingMissing) cleanIn else existing
        }

        val simMerged = listOfNotNull(
            simInfo.takeIf { it.isNotBlank() },
            bandNotes.takeIf { it.isNotBlank() && !simInfo.contains(it, ignoreCase = true) },
        ).joinToString(" / ")

        val incomingAudio = audioSpecs
        val incomingWatch = watchSpecs
        val incomingPc = pcSpecs
        val targetIsAudio = base.isEarphones || category == DeviceCategory.EARPHONES
        val targetIsWatch = !targetIsAudio && (base.isSmartwatch || category == DeviceCategory.SMARTWATCH)
        val targetIsPc = !targetIsAudio && !targetIsWatch && (base.isPc || category == DeviceCategory.PC)

        val mergedPc = if (targetIsPc && incomingPc != null) {
            base.pcSpecs.mergeWith(incomingPc, overwriteAll = overwriteAll)
        } else {
            null
        }

        val mergedCategorySpecsJson = when {
            targetIsAudio && incomingAudio != null -> {
                val merged = base.audioSpecs.mergeWith(incomingAudio, overwriteAll = overwriteAll)
                CategorySpecsCodec.encodeAudioSpecs(merged) ?: base.categorySpecsJson
            }
            targetIsWatch && incomingWatch != null -> {
                val merged = base.watchSpecs.mergeWith(incomingWatch, overwriteAll = overwriteAll)
                CategorySpecsCodec.encodeWatchSpecs(merged) ?: base.categorySpecsJson
            }
            targetIsPc && mergedPc != null -> {
                CategorySpecsCodec.encodePcSpecs(mergedPc) ?: base.categorySpecsJson
            }
            else -> base.categorySpecsJson
        }

        val effectiveWater = waterResistance.ifBlank {
            when {
                targetIsAudio -> incomingAudio?.waterResistance.orEmpty()
                targetIsWatch -> incomingWatch?.waterDurability.orEmpty()
                else -> ""
            }
        }
        val effectiveWeight = weight.ifBlank {
            when {
                targetIsAudio -> incomingAudio?.formatCompactWeightLabel().orEmpty()
                targetIsWatch -> incomingWatch?.formatCompactWeightLabel().orEmpty()
                targetIsPc -> mergedPc?.formatWeightSummary().orEmpty()
                else -> ""
            }
        }
        val effectiveOs = when {
            targetIsAudio -> base.osRom
            targetIsWatch -> pick(base.osRom, osRom.ifBlank { incomingWatch?.watchOsLabel.orEmpty() })
            targetIsPc -> pick(base.osRom, osRom.ifBlank { mergedPc?.osLabel.orEmpty() })
            else -> pick(base.osRom, osRom)
        }
        val effectiveSoc = when {
            targetIsAudio || targetIsWatch -> base.soc
            targetIsPc -> pick(base.soc, soc.ifBlank { mergedPc?.formatCompactCpuLabel().orEmpty() })
            else -> pick(base.soc, soc)
        }
        val effectiveMemStorage = when {
            targetIsAudio || targetIsWatch -> base.memoryStorage
            targetIsPc -> pick(base.memoryStorage, memoryStorage.ifBlank { mergedPc?.formatCompactMemoryStorage().orEmpty() })
            else -> pick(base.memoryStorage, memoryStorage)
        }
        val effectiveDisplay = when {
            targetIsAudio -> base.displaySpec
            targetIsWatch -> pick(base.displaySpec, displaySpec.ifBlank { incomingWatch?.formatDisplaySummary().orEmpty() })
            targetIsPc -> pick(base.displaySpec, displaySpec.ifBlank { mergedPc?.formatDisplaySummary().orEmpty() })
            else -> pick(base.displaySpec, displaySpec)
        }
        val effectiveBattery = when {
            targetIsAudio -> base.battery
            targetIsWatch -> pick(base.battery, battery.ifBlank { incomingWatch?.formatCompactBatteryLabel().orEmpty() })
            targetIsPc -> pick(base.battery, battery.ifBlank { mergedPc?.formatPowerOrBatterySummary().orEmpty() })
            else -> pick(base.battery, battery)
        }
        val effectiveCharging = when {
            targetIsAudio -> base.charging
            targetIsWatch -> pick(base.charging, charging.ifBlank { incomingWatch?.formatChargingSummary().orEmpty() })
            targetIsPc -> pick(base.charging, charging.ifBlank { mergedPc?.chargingLabel.orEmpty() })
            else -> pick(base.charging, charging)
        }
        val effectiveModelNumber = if (targetIsPc) {
            pick(base.modelNumber, mergedPc?.skuModelNumber.orEmpty())
        } else {
            base.modelNumber
        }

        return base.copy(
            name = base.name.ifBlank { name },
            manufacturer = pick(base.manufacturer, manufacturer),
            category = if (overwriteAll && base.categoryEnum != DeviceCategory.CANDIDATE) category.name else base.category,
            modelNumber = effectiveModelNumber,
            osRom = effectiveOs,
            soc = effectiveSoc,
            memoryStorage = effectiveMemStorage,
            displaySpec = effectiveDisplay,
            battery = effectiveBattery,
            charging = effectiveCharging,
            speaker = if (targetIsAudio || targetIsWatch) base.speaker else pick(base.speaker, speaker.ifBlank { mergedPc?.speakerMicMemo.orEmpty() }),
            weight = pick(base.weight, effectiveWeight),
            felicaSupport = if (targetIsAudio || targetIsWatch || targetIsPc) base.felicaSupport else pick(base.felicaSupport, felicaSupport),
            simInfo = if (targetIsAudio || targetIsWatch || targetIsPc) base.simInfo else pick(base.simInfo, simMerged),
            waterResistance = if (targetIsPc) base.waterResistance else pick(base.waterResistance, effectiveWater),
            cameraRear = if (targetIsAudio || targetIsWatch || targetIsPc) base.cameraRear else pick(base.cameraRear, cameraRear),
            cameraFront = if (targetIsAudio || targetIsWatch || targetIsPc) base.cameraFront else pick(base.cameraFront, cameraFront),
            referencePrice = pick(base.referencePrice, referencePrice),
            colorName = pick(base.colorName, colorName),
            colorHex = if (overwriteAll || base.colorHex == 0xFF3A6EA5L) colorHex else base.colorHex,
            freeMemo = pick(base.freeMemo, summaryMemo),
            categorySpecsJson = mergedCategorySpecsJson,
            isAiDraft = true,
            updatedAt = System.currentTimeMillis(),
        )
    }
}

/**
 * Direct Gemini REST API client (`generativelanguage.googleapis.com/v1beta`) authenticated via
 * the user-entered `x-goog-api-key` header.
 *
 * Never logs or exposes the API key in exceptions or user-facing error messages.
 */
object GeminiSpecService {
    private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta"
    private const val CONNECT_TIMEOUT_MS = 15_000
    private const val READ_TIMEOUT_MS = 30_000
    private const val MAX_RESPONSE_BYTES = 2 * 1024 * 1024

    val suggestedModelHints: List<String> = GeminiModelPolicy.offlineFallbackPresets.map { it.id }

    suspend fun listAvailableModels(apiKey: String): Result<List<GeminiModelOption>> =
        withContext(Dispatchers.IO) {
            val cleanKey = apiKey.trim()
            if (cleanKey.isEmpty()) {
                return@withContext Result.failure(IllegalStateException("設定でAPIキーを入力してください"))
            }

            try {
                val response = executeHttp(
                    url = "$BASE_URL/models?pageSize=100",
                    method = "GET",
                    apiKey = cleanKey,
                    jsonBody = null,
                )
                if (response.statusCode !in 200..299) {
                    throw IllegalStateException(
                        formatHttpError(
                            statusCode = response.statusCode,
                            responseBody = response.body,
                            target = "モデル一覧",
                            apiKeyToMask = cleanKey,
                        ),
                    )
                }
                Result.success(parseAvailableModelsJson(response.body))
            } catch (ce: CancellationException) {
                throw ce
            } catch (err: Throwable) {
                Result.failure(err)
            }
        }

    /**
     * Tests the exact configured `generateContent` endpoint + model ID.
     * When `useGrounding` is ON, diagnoses BOTH plain generation and `google_search` grounding
     * separately so quota/support differences are immediately visible.
     */
    suspend fun testConnection(
        apiKey: String,
        modelId: String,
        useGrounding: Boolean = false,
    ): GeminiConnectionTestResult = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        val cleanModel = modelId.trim().removePrefix("models/")
        if (cleanKey.isEmpty()) {
            return@withContext GeminiConnectionTestResult(false, "APIキーが未入力です")
        }
        if (cleanModel.isEmpty()) {
            return@withContext GeminiConnectionTestResult(false, "モデルIDを入力してください")
        }

        val encodedModel = URLEncoder.encode(cleanModel, Charsets.UTF_8.name())
        val endpoint = "$BASE_URL/models/$encodedModel:generateContent"

        val plainPayload = JSONObject().apply {
            put(
                "contents",
                JSONArray().put(
                    JSONObject().apply {
                        put("parts", JSONArray().put(JSONObject().put("text", "OKとだけ返答してください。")))
                    },
                ),
            )
            put("generationConfig", JSONObject().put("maxOutputTokens", 16))
        }

        runCatching {
            val plainResp = executeHttp(
                url = endpoint,
                method = "POST",
                apiKey = cleanKey,
                jsonBody = plainPayload.toString(),
            )
            if (plainResp.statusCode !in 200..299) {
                val detail = formatHttpError(
                    statusCode = plainResp.statusCode,
                    responseBody = plainResp.body,
                    target = cleanModel,
                    apiKeyToMask = cleanKey,
                )
                return@runCatching GeminiConnectionTestResult(
                    isSuccess = false,
                    message = "通常生成エラー: $detail",
                )
            }

            if (!useGrounding) {
                return@runCatching GeminiConnectionTestResult(
                    isSuccess = true,
                    message = "通常生成: OK（$cleanModel）※検索補完はOFF",
                )
            }

            val groundingPayload = JSONObject().apply {
                put(
                    "contents",
                    JSONArray().put(
                        JSONObject().apply {
                            put("parts", JSONArray().put(JSONObject().put("text", "現在の西暦年を4桁の数字のみで答えてください。")))
                        },
                    ),
                )
                put("tools", JSONArray().put(JSONObject().put("google_search", JSONObject())))
                put("generationConfig", JSONObject().put("maxOutputTokens", 24))
            }

            val groundingResp = executeHttp(
                url = endpoint,
                method = "POST",
                apiKey = cleanKey,
                jsonBody = groundingPayload.toString(),
            )

            if (groundingResp.statusCode in 200..299) {
                GeminiConnectionTestResult(
                    isSuccess = true,
                    message = "通常生成: OK / 検索補完(google_search): OK（$cleanModel）",
                )
            } else {
                val detail = formatHttpError(
                    statusCode = groundingResp.statusCode,
                    responseBody = groundingResp.body,
                    target = "$cleanModel (検索補完)",
                    apiKeyToMask = cleanKey,
                )
                GeminiConnectionTestResult(
                    isSuccess = true,
                    isPartialWarning = true,
                    message = "通常生成: OK（$cleanModel）\n検索補完: $detail\n→ 検索補完OFFで安定利用できます（ONでも自動で通常生成へ切替）",
                )
            }
        }.getOrElse { err ->
            if (err is CancellationException) throw err
            val reason = sanitizeErrorText(err.message.orEmpty(), cleanKey).take(80)
            GeminiConnectionTestResult(
                isSuccess = false,
                message = "通信エラー（${err::class.java.simpleName}${if (reason.isNotBlank()) ": $reason" else ""}）",
            )
        }
    }

    fun buildExistingPcConstraints(device: DeviceEntity): String =
        buildExistingPcConstraints(device.pcSpecs, device.modelNumber)

    fun buildExistingPcConstraints(pcSpecs: PcSpecs, fallbackModelNumber: String = ""): String {
        val items = buildList {
            pcSpecs.skuModelNumber.ifBlank { fallbackModelNumber }.takeIf { it.isNotBlank() }?.let { add("正式型番/SKU: $it") }
            pcSpecs.subtypeLabel.takeIf { it.isNotBlank() }?.let { add("タイプ: $it") }
            pcSpecs.cpuModel.takeIf { it.isNotBlank() }?.let { add("CPU: $it") }
            pcSpecs.gpuModel.takeIf { it.isNotBlank() }?.let { add("GPU: $it") }
            pcSpecs.formatMemorySummary().takeIf { it.isNotBlank() }?.let { add("メモリ: $it") }
            pcSpecs.storageSummary.takeIf { it.isNotBlank() }?.let { add("ストレージ: $it") }
            pcSpecs.formatDisplaySummary().takeIf { it.isNotBlank() }?.let { add("ディスプレイ: $it") }
            pcSpecs.osLabel.takeIf { it.isNotBlank() }?.let { add("OS: $it") }
        }
        return items.joinToString(" / ")
    }

    private data class SpecAttemptOutcome(
        val result: Result<AiDeviceSpecDraft>,
        val lastHttpCode: Int?,
        val groundingDropped: Boolean,
    )

    suspend fun fetchDeviceSpec(
        apiKey: String,
        modelId: String,
        deviceName: String,
        useGrounding: Boolean,
        targetCategory: DeviceCategory? = null,
        variantHint: String = "",
        existingConstraints: String = "",
        pageContextText: String = "",
        fallbackModelId: String = GeminiModelPolicy.DEFAULT_FALLBACK_MODEL_ID,
        onStageChange: (String) -> Unit = {},
    ): Result<AiDeviceSpecDraft> = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        val cleanModel = modelId.trim().removePrefix("models/")
            .ifBlank { GeminiModelPolicy.DEFAULT_FALLBACK_MODEL_ID }
        val cleanFallback = fallbackModelId.trim().removePrefix("models/")
            .ifBlank { GeminiModelPolicy.DEFAULT_FALLBACK_MODEL_ID }
        val targetDevice = deviceName.trim()
        if (cleanKey.isEmpty()) {
            return@withContext Result.failure(IllegalStateException("設定画面でGemini APIキーを入力してください"))
        }
        if (targetDevice.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("機種名を入力してください"))
        }

        suspend fun attemptWithModel(
            activeModel: String,
            allowGrounding: Boolean,
            stageLabel: String,
        ): SpecAttemptOutcome {
            var lastHttpCode: Int? = null
            var groundingDropped = false
            var finalUsedGrounding = allowGrounding
            return try {
                currentCoroutineContext().ensureActive()
                onStageChange(stageLabel)

                val encodedModel = URLEncoder.encode(activeModel, Charsets.UTF_8.name())
                val endpoint = "$BASE_URL/models/$encodedModel:generateContent"

                val firstPayload = buildPayloadForCategory(
                    targetCategory = targetCategory,
                    deviceName = targetDevice,
                    variantHint = variantHint.trim(),
                    existingConstraints = existingConstraints.trim(),
                    pageContextText = pageContextText.trim(),
                    useGrounding = allowGrounding,
                    enforceJsonMimeType = !allowGrounding,
                )
                var response = executeHttp(
                    url = endpoint,
                    method = "POST",
                    apiKey = cleanKey,
                    jsonBody = firstPayload.toString(),
                )
                lastHttpCode = response.statusCode
                currentCoroutineContext().ensureActive()
                var notice: String? = null

                if (AiGroundingFallbackPolicy.shouldFallbackWithoutGrounding(
                        usedGrounding = allowGrounding,
                        httpStatusCode = response.statusCode,
                        errorBody = response.body,
                    )
                ) {
                    groundingDropped = true
                    finalUsedGrounding = false
                    onStageChange("検索なしで再取得しています…")

                    val fallbackPayload = buildPayloadForCategory(
                        targetCategory = targetCategory,
                        deviceName = targetDevice,
                        variantHint = variantHint.trim(),
                        existingConstraints = existingConstraints.trim(),
                        pageContextText = pageContextText.trim(),
                        useGrounding = false,
                        enforceJsonMimeType = true,
                    )
                    response = executeHttp(
                        url = endpoint,
                        method = "POST",
                        apiKey = cleanKey,
                        jsonBody = fallbackPayload.toString(),
                    )
                    lastHttpCode = response.statusCode
                    currentCoroutineContext().ensureActive()
                    if (response.statusCode in 200..299) {
                        notice = AiGroundingFallbackPolicy.GROUNDING_FALLBACK_NOTICE
                    }
                }

                if (response.statusCode !in 200..299) {
                    throw IllegalStateException(
                        formatHttpError(
                            statusCode = response.statusCode,
                            responseBody = response.body,
                            target = activeModel,
                            apiKeyToMask = cleanKey,
                        ),
                    )
                }

                onStageChange("スペックを整理しています…")
                val textOutput = extractCandidateText(response.body)
                    ?: throw IllegalStateException("AIからの応答が空でした。別のモデルまたは手動入力をお試しください。")
                val groundingSources = if (finalUsedGrounding) {
                    extractGroundingSources(response.body)
                } else {
                    emptyList()
                }

                val draft = parseSpecDraftJson(
                    rawText = textOutput,
                    fallbackName = targetDevice,
                    expectedCategory = targetCategory,
                ).copy(
                    groundingSources = groundingSources,
                    fallbackNotice = notice,
                    resolvedModelId = activeModel,
                )
                SpecAttemptOutcome(
                    result = Result.success(draft),
                    lastHttpCode = response.statusCode,
                    groundingDropped = groundingDropped,
                )
            } catch (ce: CancellationException) {
                throw ce
            } catch (err: Throwable) {
                val sanitized = sanitizeErrorText(err.message.orEmpty(), cleanKey)
                SpecAttemptOutcome(
                    result = Result.failure(
                        IllegalStateException(
                            sanitized.ifBlank { "AI通信エラー（${err::class.java.simpleName}）" },
                        ),
                    ),
                    lastHttpCode = lastHttpCode,
                    groundingDropped = groundingDropped,
                )
            }
        }

        val firstOutcome = attemptWithModel(
            activeModel = cleanModel,
            allowGrounding = useGrounding,
            stageLabel = if (useGrounding) "Web検索でスペックを調査中…" else "スペックを取得しています…",
        )
        if (firstOutcome.result.isSuccess) return@withContext firstOutcome.result

        val firstErrorMsg = firstOutcome.result.exceptionOrNull()?.message.orEmpty()
        val canFallback = GeminiModelPolicy.shouldFallbackToFlashLite(
            currentModelId = cleanModel,
            fallbackModelId = cleanFallback,
            httpStatusCode = firstOutcome.lastHttpCode,
            errorMessage = firstErrorMsg,
            isEmptyOrUnusableResponse = firstOutcome.lastHttpCode in 200..299,
        )
        if (!canFallback) return@withContext firstOutcome.result

        val allowGroundingOnFallback = AiGroundingFallbackPolicy.allowGroundingOnModelFallback(
            initialGroundingRequested = useGrounding,
            groundingAlreadyFailed = firstOutcome.groundingDropped,
        )
        val retryOutcome = attemptWithModel(
            activeModel = cleanFallback,
            allowGrounding = allowGroundingOnFallback,
            stageLabel = "${GeminiModelPolicy.FALLBACK_DISPLAY_NAME} に切り替えて再取得中…",
        )
        val combinedGroundingDropped = firstOutcome.groundingDropped || retryOutcome.groundingDropped
        retryOutcome.result.map { draft ->
            draft.copy(
                groundingSources = if (combinedGroundingDropped) emptyList() else draft.groundingSources,
                fallbackNotice = AiGroundingFallbackPolicy.composeFallbackNotice(
                    groundingDropped = combinedGroundingDropped,
                    switchedToFlashLite = true,
                    fallbackModelId = cleanFallback,
                ),
                resolvedModelId = cleanFallback,
                didFallbackToFlashLite = true,
            )
        }
    }

    /**
     * Pure JSON parser for `GET /v1beta/models` response (unit-testable).
     * Filters strictly to `generateContent`-capable models and ranks current models via [GeminiModelPolicy].
     */
    fun parseAvailableModelsJson(rawJson: String): List<GeminiModelOption> {
        if (rawJson.isBlank()) return emptyList()
        val root = JSONObject(rawJson)
        val array = root.optJSONArray("models") ?: return emptyList()
        val list = mutableListOf<GeminiModelOption>()

        for (i in 0 until array.length()) {
            val item = array.optJSONObject(i) ?: continue
            val methods = item.optJSONArray("supportedGenerationMethods") ?: continue
            var supportsGenerate = false
            for (m in 0 until methods.length()) {
                if (methods.optString(m) == "generateContent") {
                    supportsGenerate = true
                    break
                }
            }
            if (!supportsGenerate) continue

            val rawName = item.optString("name").trim()
            val id = rawName.removePrefix("models/")
            if (id.isBlank() || !id.contains("gemini", ignoreCase = true)) continue
            val displayName = item.optString("displayName").trim().ifBlank { id }
            val description = item.optString("description").trim()
            list += GeminiModelOption(
                id = id,
                displayName = displayName,
                description = description,
                tier = GeminiModelPolicy.classifyTier(id, displayName),
            )
        }

        return GeminiModelPolicy.filterAndRankDiscoveredModels(list)
    }

    /**
     * Extracts and parses device spec JSON even when wrapped in ```json ... ``` markdown fences,
     * surrounded by grounding prose, or containing mixed numeric/boolean/null JSON fields.
     * Supports both mobile (Smartphone/Tablet) and Earphones/Audio schemas cleanly.
     */
    fun parseSpecDraftJson(
        rawText: String,
        fallbackName: String,
        expectedCategory: DeviceCategory? = null,
    ): AiDeviceSpecDraft {
        val jsonSlice = extractJsonObjectSlice(rawText)
            ?: throw IllegalStateException("AIの応答をスペック形式に変換できませんでした")

        val obj = runCatching { JSONObject(jsonSlice) }.getOrElse {
            throw IllegalStateException("AIの応答JSONの解析に失敗しました")
        }
        val resolvedName = safeOptString(obj, "name").ifBlank { fallbackName }
        val categoryStr = safeOptString(obj, "category").uppercase()
        val hasAudioBlock = obj.optJSONObject("audioSpecs") != null ||
            obj.has("bluetoothVersion") && (obj.has("driverConfig") || obj.has("ancType")) ||
            obj.has("driverConfig") ||
            obj.has("ancType")
        val hasWatchBlock = obj.optJSONObject("watchSpecs") != null ||
            obj.has("watchOs") ||
            obj.has("caseSizeMm") ||
            obj.has("gpsType") ||
            obj.has("nfcPayment") ||
            obj.has("batteryTypical")
        val hasPcBlock = obj.optJSONObject("pcSpecs") != null ||
            obj.has("cpuModel") ||
            obj.has("gpuModel") ||
            obj.has("skuModelNumber") ||
            obj.has("motherboardChipset") ||
            obj.has("memoryCapacityGb")
        val category = when {
            categoryStr == "PC" ||
                categoryStr.contains("LAPTOP") ||
                categoryStr.contains("DESKTOP") ||
                categoryStr.contains("MINI_PC") ||
                categoryStr.contains("COMPUTER") ||
                categoryStr.contains("パソコン") ||
                categoryStr.contains("ノート") -> DeviceCategory.PC
            categoryStr.contains("WATCH") ||
                categoryStr.contains("WEARABLE") ||
                categoryStr.contains("ウォッチ") ||
                categoryStr.contains("バンド") -> DeviceCategory.SMARTWATCH
            categoryStr.contains("EARPHONE") ||
                categoryStr.contains("AUDIO") ||
                categoryStr.contains("HEADPHONE") ||
                categoryStr.contains("イヤホン") ||
                categoryStr.contains("ヘッドホン") -> DeviceCategory.EARPHONES
            expectedCategory == DeviceCategory.PC -> DeviceCategory.PC
            expectedCategory == DeviceCategory.SMARTWATCH -> DeviceCategory.SMARTWATCH
            expectedCategory == DeviceCategory.EARPHONES -> DeviceCategory.EARPHONES
            hasPcBlock && expectedCategory == null -> DeviceCategory.PC
            hasWatchBlock && expectedCategory == null -> DeviceCategory.SMARTWATCH
            hasAudioBlock && expectedCategory == null -> DeviceCategory.EARPHONES
            categoryStr.contains("TABLET") || categoryStr.contains("タブレット") -> DeviceCategory.TABLET
            else -> DeviceCategory.SMARTPHONE
        }

        val hexRaw = safeOptString(obj, "colorHex")
        val parsedHex = parseHexColorOrDefault(hexRaw, 0xFF3A6EA5L)

        val matchedModelName = safeOptString(obj, "matchedModelName")
        val variantNote = safeOptString(obj, "variantNote")
        val confidence = safeOptString(obj, "confidence").lowercase().let {
            when (it) {
                "high", "高" -> "high"
                "medium", "中" -> "medium"
                "low", "低" -> "low"
                else -> ""
            }
        }
        val candidates = parsePcCandidates(obj.optJSONArray("candidates"))
        val needsDisambiguation = (obj.optBoolean("needsDisambiguation", false)) && candidates.isNotEmpty()

        if (category == DeviceCategory.PC) {
            val pcSource = obj.optJSONObject("pcSpecs") ?: obj
            val parsedPc = CategorySpecsCodec.decodePcSpecsFromJsonObject(pcSource)
            val cpuFallback = safeOptString(obj, "soc").ifBlank { parsedPc.formatCompactCpuLabel() }
            val memFallback = safeOptString(obj, "memoryStorage").ifBlank { parsedPc.formatCompactMemoryStorage() }
            val dispFallback = safeOptString(obj, "displaySpec").ifBlank { parsedPc.formatDisplaySummary() }
            val osFallback = safeOptString(obj, "osRom").ifBlank { parsedPc.osLabel }
            val weightFallback = safeOptString(obj, "weight").ifBlank { parsedPc.formatWeightSummary() }
            val powerFallback = safeOptString(obj, "battery").ifBlank { parsedPc.formatPowerOrBatterySummary() }
            return AiDeviceSpecDraft(
                name = resolvedName,
                manufacturer = safeOptString(obj, "manufacturer"),
                category = DeviceCategory.PC,
                osRom = osFallback,
                soc = cpuFallback,
                memoryStorage = memFallback,
                displaySpec = dispFallback,
                battery = powerFallback,
                charging = safeOptString(obj, "charging").ifBlank { parsedPc.chargingLabel },
                speaker = safeOptString(obj, "speaker").ifBlank { parsedPc.speakerMicMemo },
                weight = weightFallback,
                referencePrice = safeOptString(obj, "referencePrice"),
                colorName = safeOptString(obj, "colorName"),
                colorHex = parsedHex,
                summaryMemo = safeOptString(obj, "summaryMemo"),
                pcSpecs = parsedPc,
                matchedModelName = matchedModelName.ifBlank { resolvedName },
                variantNote = variantNote,
                confidence = confidence,
                needsDisambiguation = needsDisambiguation,
                candidates = candidates,
            )
        }

        if (category == DeviceCategory.SMARTWATCH) {
            val watchSource = obj.optJSONObject("watchSpecs") ?: obj
            val parsedWatch = CategorySpecsCodec.decodeWatchSpecsFromJsonObject(watchSource)
            val water = safeOptString(obj, "waterResistance").ifBlank { parsedWatch.waterDurability }
            val normalizedWatch = if (parsedWatch.waterDurability.isBlank() && water.isNotBlank()) {
                parsedWatch.copy(waterDurability = water)
            } else {
                parsedWatch
            }
            val weightText = safeOptString(obj, "weight").ifBlank {
                normalizedWatch.formatCompactWeightLabel()
            }
            return AiDeviceSpecDraft(
                name = resolvedName,
                manufacturer = safeOptString(obj, "manufacturer"),
                category = DeviceCategory.SMARTWATCH,
                osRom = safeOptString(obj, "osRom").ifBlank { normalizedWatch.watchOsLabel },
                displaySpec = safeOptString(obj, "displaySpec").ifBlank { normalizedWatch.formatDisplaySummary() },
                battery = safeOptString(obj, "battery").ifBlank { normalizedWatch.formatCompactBatteryLabel() },
                charging = safeOptString(obj, "charging").ifBlank { normalizedWatch.formatChargingSummary() },
                weight = weightText,
                waterResistance = water,
                referencePrice = safeOptString(obj, "referencePrice"),
                colorName = safeOptString(obj, "colorName"),
                colorHex = parsedHex,
                summaryMemo = safeOptString(obj, "summaryMemo"),
                watchSpecs = normalizedWatch,
                matchedModelName = matchedModelName,
                variantNote = variantNote,
                confidence = confidence,
            )
        }

        if (category == DeviceCategory.EARPHONES) {
            val audioSource = obj.optJSONObject("audioSpecs") ?: obj
            val parsedAudio = CategorySpecsCodec.decodeAudioSpecsFromJsonObject(audioSource)
            val water = safeOptString(obj, "waterResistance").ifBlank { parsedAudio.waterResistance }
            val normalizedAudio = if (parsedAudio.waterResistance.isBlank() && water.isNotBlank()) {
                parsedAudio.copy(waterResistance = water)
            } else {
                parsedAudio
            }
            val weightText = safeOptString(obj, "weight").ifBlank {
                normalizedAudio.formatCompactWeightLabel()
            }
            return AiDeviceSpecDraft(
                name = resolvedName,
                manufacturer = safeOptString(obj, "manufacturer"),
                category = DeviceCategory.EARPHONES,
                weight = weightText,
                waterResistance = water,
                referencePrice = safeOptString(obj, "referencePrice"),
                colorName = safeOptString(obj, "colorName"),
                colorHex = parsedHex,
                summaryMemo = safeOptString(obj, "summaryMemo"),
                audioSpecs = normalizedAudio,
                matchedModelName = matchedModelName,
                variantNote = variantNote,
                confidence = confidence,
            )
        }

        val scoresObj = obj.optJSONObject("scores")
        val scores = mutableMapOf<ScoreAxis, Int>()
        if (scoresObj != null) {
            mapOf(
                ScoreAxis.FELICA to listOf("felica"),
                ScoreAxis.FLAT_DISPLAY to listOf("flatDisplay", "display"),
                ScoreAxis.SPEAKER to listOf("speaker"),
                ScoreAxis.PERFORMANCE to listOf("performance"),
                ScoreAxis.BATTERY_CHARGING to listOf("batteryCharging", "battery", "charging"),
                ScoreAxis.SIZE_WEIGHT to listOf("sizeWeight", "lightness", "weight"),
                ScoreAxis.LONG_UPDATES to listOf("longUpdates", "updates"),
                ScoreAxis.VALUE_PRICE to listOf("valuePrice", "value"),
            ).forEach { (axis, keys) ->
                val v = safeOptScore(scoresObj, *keys.toTypedArray())
                if (v in 1..5) scores[axis] = v
            }
        }

        val rawBattery = safeOptFirstString(obj, "battery", "batteryCapacity")
        val normalizedBattery = if (rawBattery.isNotBlank() && rawBattery.all { it.isDigit() }) {
            "${rawBattery}mAh"
        } else {
            rawBattery
        }
        val rawWeight = safeOptFirstString(obj, "weight", "mass")
        val normalizedWeight = if (rawWeight.isNotBlank() && rawWeight.all { it.isDigit() || it == '.' }) {
            "${rawWeight}g"
        } else {
            rawWeight
        }

        return AiDeviceSpecDraft(
            name = resolvedName,
            manufacturer = safeOptFirstString(obj, "manufacturer", "brand", "maker"),
            category = category,
            osRom = safeOptFirstString(obj, "osRom", "os"),
            soc = safeOptFirstString(obj, "soc", "chipset", "processor", "cpu"),
            memoryStorage = safeOptFirstString(obj, "memoryStorage", "ramStorage", "memory"),
            displaySpec = safeOptFirstString(obj, "displaySpec", "display", "screen"),
            battery = normalizedBattery,
            charging = safeOptFirstString(obj, "charging", "chargingSpec"),
            speaker = safeOptFirstString(obj, "speaker", "speakers"),
            weight = normalizedWeight,
            felicaSupport = safeOptFirstString(obj, "felicaSupport", "felica"),
            simInfo = safeOptFirstString(obj, "simInfo", "sim"),
            waterResistance = safeOptFirstString(obj, "waterResistance", "ipRating"),
            cameraRear = safeOptFirstString(obj, "cameraRear", "rearCamera", "mainCamera"),
            cameraFront = safeOptFirstString(obj, "cameraFront", "frontCamera", "selfieCamera"),
            bandNotes = safeOptFirstString(obj, "bandNotes", "bands"),
            referencePrice = safeOptFirstString(obj, "referencePrice", "price"),
            colorName = safeOptFirstString(obj, "colorName", "color"),
            colorHex = parsedHex,
            summaryMemo = safeOptFirstString(obj, "summaryMemo", "summary", "memo"),
            axisScores = scores,
        )
    }

    private fun safeOptFirstString(obj: JSONObject, vararg keys: String): String {
        for (key in keys) {
            val value = safeOptString(obj, key)
            if (value.isNotBlank()) return value
        }
        return ""
    }

    private fun safeOptString(obj: JSONObject, key: String): String {
        if (!obj.has(key) || obj.isNull(key)) return ""
        val raw = obj.opt(key) ?: return ""
        return when (raw) {
            JSONObject.NULL -> ""
            is String -> {
                val trimmed = raw.trim()
                if (trimmed.equals("null", ignoreCase = true) || trimmed.equals("undefined", ignoreCase = true)) {
                    ""
                } else {
                    trimmed
                }
            }
            is Boolean -> if (raw) "対応" else "非対応"
            is Int, is Long -> raw.toString()
            is Double -> {
                if (raw.isNaN() || raw.isInfinite()) {
                    ""
                } else if (raw == raw.toLong().toDouble()) {
                    raw.toLong().toString()
                } else {
                    raw.toString()
                }
            }
            is Number -> raw.toString()
            is JSONArray -> buildList {
                for (i in 0 until raw.length()) {
                    val elem = raw.opt(i)
                    if (elem != null && elem != JSONObject.NULL) {
                        val s = elem.toString().trim()
                        if (s.isNotEmpty() && !s.equals("null", ignoreCase = true)) add(s)
                    }
                }
            }.joinToString(" / ")
            else -> ""
        }
    }

    private fun safeOptScore(scoresObj: JSONObject, vararg keys: String): Int {
        for (k in keys) {
            if (!scoresObj.has(k) || scoresObj.isNull(k)) continue
            val value = scoresObj.opt(k) ?: continue
            val parsed: Int? = when (value) {
                is Int -> value
                is Long -> value.toInt()
                is Double -> if (value.isNaN() || value.isInfinite()) null else value.roundToInt()
                is Number -> value.toDouble().roundToInt()
                is String -> value.trim().toDoubleOrNull()?.roundToInt()
                else -> null
            }
            if (parsed != null && parsed > 0) return parsed.coerceIn(1, 5)
        }
        return -1
    }

    internal fun formatWebPageContextPromptBlock(pageContextText: String): String {
        val cleaned = pageContextText.trim().take(10_000)
        if (cleaned.isEmpty()) return ""
        return """

            【共有Webページから抽出した仕様テキスト（最優先で各専用JSONフィールドへ正確にマッピングすること。summaryMemoに丸投げせず、該当フィールドを漏れなく埋めること）】
            $cleaned
        """.trimIndent()
    }

    private fun buildSpecRequestJson(
        deviceName: String,
        useGrounding: Boolean,
        enforceJsonMimeType: Boolean,
        pageContextText: String = "",
    ): JSONObject {
        val webContextBlock = formatWebPageContextPromptBlock(pageContextText)
        val prompt = """
            あなたはガジェット・スマートフォン/タブレットのスペック整理アシスタントです。
            機種名「$deviceName」の代表的な公開スペックを、自然な日本語で以下の厳密なJSONオブジェクト1つのみで出力してください。
            不確かな項目は空文字 "" にするか末尾に「（目安）」を付けてください。余計な前置きや解説は不要です。$webContextBlock

            {
              "name": "正式な機種名",
              "manufacturer": "メーカー名",
              "category": "SMARTPHONE または TABLET",
              "osRom": "OSの目安（例: Android 15 / iOS 18）",
              "soc": "SoC名（例: Snapdragon 8 Elite）",
              "memoryStorage": "代表的なRAM/ストレージ構成（例: 12GB / 256GB）",
              "displaySpec": "画面サイズ・リフレッシュレート・フラット/エッジ有無（例: 6.3型 120Hz フラットOLED）",
              "battery": "電池容量（例: 4700mAh）",
              "charging": "充電仕様（例: 有線27W / ワイヤレス対応）",
              "speaker": "スピーカー特徴（例: ステレオスピーカー）",
              "weight": "重さ（例: 199g）",
              "felicaSupport": "対応 / 非対応 / 地域により異なる",
              "simInfo": "eSIM/SIM構成目安（例: nanoSIM + eSIM対応）",
              "waterResistance": "防水防塵等級（例: IP68）",
              "cameraRear": "背面カメラ構成（例: 50MP + 8MP + 2MP）",
              "cameraFront": "前面カメラ画素数（例: 32MP）",
              "bandNotes": "日本の対応バンド備考（例: n79対応など。不明なら空文字）",
              "referencePrice": "日本参考価格目安（例: 約128,900円）",
              "colorName": "代表カラー名（日本語）",
              "colorHex": "#RRGGBB形式の代表カラー",
              "summaryMemo": "特徴を60文字以内で簡潔に",
              "scores": {
                "felica": 1〜5の整数,
                "flatDisplay": 1〜5の整数,
                "speaker": 1〜5の整数,
                "performance": 1〜5の整数,
                "batteryCharging": 1〜5の整数,
                "sizeWeight": 1〜5の整数,
                "longUpdates": 1〜5の整数,
                "valuePrice": 1〜5の整数
              }
            }
        """.trimIndent()

        return JSONObject().apply {
            put(
                "contents",
                JSONArray().put(
                    JSONObject().apply {
                        put("parts", JSONArray().put(JSONObject().put("text", prompt)))
                    },
                ),
            )
            if (useGrounding) {
                put("tools", JSONArray().put(JSONObject().put("google_search", JSONObject())))
            }
            val genConfig = JSONObject().apply {
                put("temperature", 0.2)
                if (enforceJsonMimeType) {
                    put("responseMimeType", "application/json")
                }
            }
            put("generationConfig", genConfig)
        }
    }

    private fun buildAudioSpecRequestJson(
        deviceName: String,
        useGrounding: Boolean,
        enforceJsonMimeType: Boolean,
        pageContextText: String = "",
    ): JSONObject {
        val webContextBlock = formatWebPageContextPromptBlock(pageContextText)
        val prompt = """
            あなたはイヤホン・ヘッドホン・オーディオ機器のスペック整理アシスタントです。
            機種名「$deviceName」の公開スペックを、自然な日本語で以下の厳密なJSONオブジェクト1つのみで出力してください。
            重要: 不明・未公開の項目は推測や創作をせず、必ず null または空文字 ""（配列なら []）にしてください。余計な前置きや解説は不要です。$webContextBlock

            {
              "name": "正式な機種名",
              "manufacturer": "メーカー名（例: Sony / Apple / Sennheiser / Nothing）",
              "category": "EARPHONES",
              "referencePrice": "日本参考価格目安（例: 約39,800円、不明なら空文字）",
              "colorName": "代表カラー名（日本語）",
              "colorHex": "#RRGGBB形式の代表カラー",
              "summaryMemo": "音質や機能の特徴を60文字以内で簡潔に",
              "audioSpecs": {
                "subtype": "TWS / WIRELESS_NECKBAND / WIRED_EARPHONE / WIRELESS_HEADPHONE / WIRED_HEADPHONE / OPEN_EAR / BONE_CONDUCTION のいずれか（不明なら空文字）",
                "fitType": "CANAL / INNER_EAR / OVER_EAR / ON_EAR / OPEN_EAR のいずれか（不明なら空文字）",
                "releaseYear": "発売年（例: 2024）",
                "driverConfig": "ドライバー構成（例: 11mm ダイナミック + 6mm 平面磁界型）",
                "frequencyResponse": "再生周波数帯域（例: 20Hz - 40,000Hz）",
                "impedanceOhm": "インピーダンス（有線等で公開されている場合のみ、例: 32Ω）",
                "sensitivityDb": "音圧感度（公開されている場合のみ、例: 105dB/mW）",
                "bluetoothVersion": "Bluetoothバージョン（例: 5.3、有線のみなら空文字）",
                "codecs": ["SBC", "AAC", "LDAC"],
                "multipoint": "NONE / TWO_DEVICES / THREE_OR_MORE のいずれか（不明なら空文字）",
                "wiredTerminal": "有線端子・リケーブル規格（例: 3.5mm / 4.4mmバランス / MMCX / 2pin / USB-C DAC、非対応なら空文字）",
                "ancType": "NONE / SUPPORTED / ADAPTIVE のいずれか（不明なら空文字）",
                "ancMaxDb": "ANC最大低減値（公式公開がある場合のみ、例: -50dB）",
                "ambientSound": true または false または null,
                "ambientSoundNote": "外音取り込みの特徴（例: 適応型外部音取り込み / 20段階調整、不明なら空文字）",
                "spatialAudio": true または false または null,
                "wearDetection": true または false または null,
                "lowLatencyMode": true または false または null,
                "micCallNote": "マイク・通話ノイキャン備考（例: 6マイク + AI通話ノイズ低減）",
                "batteryUnitAncOn": "本体単体再生時間 ANC ON（例: 8時間）",
                "batteryUnitAncOff": "本体単体再生時間 ANC OFF（例: 12時間）",
                "batteryTotalAncOn": "ケース込み合計再生時間 ANC ON（例: 24時間）",
                "batteryTotalAncOff": "ケース込み合計再生時間 ANC OFF（例: 36時間）",
                "fastChargingNote": "急速充電目安（例: 5分充電で約1時間再生）",
                "chargingPort": "USB_C / LIGHTNING / MICRO_USB / PROPRIETARY / NONE_WIRED のいずれか（不明なら空文字）",
                "wirelessCharging": true または false または null,
                "waterResistance": "防水・防塵等級（例: IPX4 / IP55）",
                "weightUnitGrams": "本体重量（例: 5.9g または 250g）",
                "weightCaseGrams": "ケース重量（例: 39g、ヘッドホンや有線なら空文字）",
                "earTipsMemo": "付属イヤーピース備考（例: ポリウレタンフォーム SS/S/M/L）",
                "appEqMemo": "専用アプリ / EQ（例: Sound Connect / 5バンドEQ）"
              }
            }
        """.trimIndent()

        return JSONObject().apply {
            put(
                "contents",
                JSONArray().put(
                    JSONObject().apply {
                        put("parts", JSONArray().put(JSONObject().put("text", prompt)))
                    },
                ),
            )
            if (useGrounding) {
                put("tools", JSONArray().put(JSONObject().put("google_search", JSONObject())))
            }
            val genConfig = JSONObject().apply {
                put("temperature", 0.2)
                if (enforceJsonMimeType) {
                    put("responseMimeType", "application/json")
                }
            }
            put("generationConfig", genConfig)
        }
    }

    internal fun buildPayloadForCategory(
        targetCategory: DeviceCategory?,
        deviceName: String,
        variantHint: String,
        existingConstraints: String,
        useGrounding: Boolean,
        enforceJsonMimeType: Boolean,
        pageContextText: String = "",
    ): JSONObject = when (targetCategory) {
        null -> buildAutoDetectSpecRequestJson(
            deviceName = deviceName,
            variantHint = variantHint,
            existingConstraints = existingConstraints,
            useGrounding = useGrounding,
            enforceJsonMimeType = enforceJsonMimeType,
            pageContextText = pageContextText,
        )
        DeviceCategory.EARPHONES -> buildAudioSpecRequestJson(
            deviceName = deviceName,
            useGrounding = useGrounding,
            enforceJsonMimeType = enforceJsonMimeType,
            pageContextText = pageContextText,
        )
        DeviceCategory.SMARTWATCH -> buildWatchSpecRequestJson(
            deviceName = deviceName,
            useGrounding = useGrounding,
            enforceJsonMimeType = enforceJsonMimeType,
            pageContextText = pageContextText,
        )
        DeviceCategory.PC -> buildPcSpecRequestJson(
            deviceName = deviceName,
            variantHint = variantHint,
            existingConstraints = existingConstraints,
            useGrounding = useGrounding,
            enforceJsonMimeType = enforceJsonMimeType,
            pageContextText = pageContextText,
        )
        else -> buildSpecRequestJson(
            deviceName = deviceName,
            useGrounding = useGrounding,
            enforceJsonMimeType = enforceJsonMimeType,
            pageContextText = pageContextText,
        )
    }

    private fun buildPcSpecRequestJson(
        deviceName: String,
        variantHint: String,
        existingConstraints: String,
        useGrounding: Boolean,
        enforceJsonMimeType: Boolean,
        pageContextText: String = "",
    ): JSONObject {
        val webContextBlock = formatWebPageContextPromptBlock(pageContextText)
        val hintSection = buildString {
            if (variantHint.isNotBlank()) {
                append("\n追加の構成・型番ヒント: 「$variantHint」")
            }
            if (existingConstraints.isNotBlank()) {
                append("\nユーザーが既に入力済みの固定条件（必ずこの構成と矛盾させずに不足項目のみ補完すること）: $existingConstraints")
            }
            if (webContextBlock.isNotBlank()) {
                append("\n")
                append(webContextBlock)
            }
        }
        val prompt = """
            あなたはパソコン（ノートPC・2-in-1・ゲーミングノート・デスクトップPC・省スペースSFF・一体型PC・ミニPC・ポータブルゲーミングPC）の厳密なスペック調査アシスタントです。
            対象機種: 「$deviceName」$hintSection

            【最重要ルール（精度厳守）】
            1. 必ず実在する1つの具体的な構成（SKU / 世代）に統一して出力すること。下位構成の価格と上位構成のGPU・OLED・大容量RAMなどを混在させてはならない。
            2. Google検索が利用可能な場合はメーカー公式の日本語仕様表・公式製品ページを最優先に参照すること。
            3. 未公開・不明・構成により不定で特定できない項目は、絶対に推測・捏造せず必ず null または空文字 ""（配列なら []）にすること。
            4. 入力がシリーズ名のみで世代や主要構成（CPU / 画面 / GPU / 発売年）が複数に分かれる曖昧な場合（例: 「ThinkPad X1 Carbon」「MacBook Pro 14」「Surface Laptop」「GMKtec NucBox」等で型番・世代・CPU指定がない場合、かつ固定条件もない場合）は:
               - "needsDisambiguation": true を設定し、"candidates" に実在する代表的な世代・構成候補を3〜5件挙げること。
               - 同時に、その中でも最も代表的な1構成をベースとして pcSpecs も埋めること。
            5. 世代・CPU・型番が特定できている場合、または固定条件がある場合は "needsDisambiguation": false、"candidates": [] とすること。
            6. 余計な前置きや解説は不要。厳密なJSONオブジェクト1つのみ出力すること。

            {
              "name": "正式な製品名（世代や画面サイズを含む）",
              "manufacturer": "メーカー名（例: Lenovo / Apple / ASUS / Dell / HP / Microsoft / GMKtec / Minisforum / VAIO / MSI / 自作 等）",
              "category": "PC",
              "matchedModelName": "参照した具体的な世代・モデル名（例: ThinkPad X1 Carbon Gen 12 / MacBook Air 13インチ M4 2025）",
              "variantNote": "どの構成を基準にしたかの簡潔な注記（例: Core Ultra 7 155U / 16GB / 512GB / WUXGA IPS構成、不明なら空文字）",
              "confidence": "high / medium / low のいずれか",
              "needsDisambiguation": false,
              "candidates": [
                {
                  "label": "候補の正式名称・世代（例: ThinkPad X1 Carbon Gen 12 (2024) Core Ultra 7）",
                  "cpu": "CPU名（例: Core Ultra 7 155U）",
                  "ramStorage": "メモリ/SSD（例: 16GB / 512GB）",
                  "gpuOrDisplay": "GPUまたは画面（例: 14型 OLED 2.8K）",
                  "year": "発売年（例: 2024）",
                  "skuHint": "型番・SKUや構成識別ヒント（例: 21KC / Core Ultra 7 155U / 16GB）"
                }
              ],
              "referencePrice": "参照構成の日本参考価格目安（例: 約198,800円、不明なら空文字）",
              "colorName": "代表カラー名（日本語）",
              "colorHex": "#RRGGBB形式の代表カラー",
              "summaryMemo": "参照構成の特徴を60文字以内で簡潔に",
              "pcSpecs": {
                "subtype": "LAPTOP / TWO_IN_ONE / GAMING_LAPTOP / DESKTOP_TOWER / DESKTOP_SFF / ALL_IN_ONE / MINI_PC / PORTABLE_GAMING のいずれか",
                "skuModelNumber": "正式型番・SKU（特定できる場合のみ、例: 21KC000JJP / MW123J/A）",
                "isCustomBuild": false,
                "releaseYear": "発売年（例: 2025）",
                "cpuModel": "正確なCPUモデル名（例: Apple M4 / Intel Core Ultra 7 155H / AMD Ryzen 7 8845HS）",
                "cpuCoresThreads": "コア/スレッド数（例: 10コア / 14コア20スレッド）",
                "cpuMaxClockGhz": "最大クロック（公開されている場合のみ、例: 4.8GHz）",
                "cpuTdpWatts": "TDP / ベース電力（公開されている場合のみ、例: 28W）",
                "npuTops": "NPU性能（公開されている場合のみ、例: 38 TOPS / 45 TOPS）",
                "gpuType": "INTEGRATED / DEDICATED / HYBRID / EGPU_DOCK のいずれか",
                "gpuModel": "GPUモデル名（例: Apple 10コアGPU / Intel Arc Graphics / NVIDIA GeForce RTX 4060 Laptop）",
                "gpuVram": "VRAM容量（専用GPUの場合のみ、例: 8GB GDDR6）",
                "gpuTgpWatts": "最大TGP（公開されている場合のみ、例: 115W）",
                "memoryCapacityGb": "メモリ容量（例: 16GB / 32GB）",
                "memoryType": "メモリ規格（例: LPDDR5X / DDR5 / ユニファイドメモリ）",
                "memorySpeedMt": "メモリ速度（公開されている場合のみ、例: 7467MT/s / 5600MT/s）",
                "memoryUpgradeability": "UPGRADEABLE / SOLDERED / PARTIAL のいずれか",
                "memorySlotsMemo": "スロット構成備考（例: SO-DIMM×2 空き1 / オンボード増設不可）",
                "storageSummary": "ストレージ構成（例: 512GB NVMe SSD / 1TB SSD）",
                "storageInterfaceSlots": "規格・空きスロット（例: PCIe Gen4 M.2 2280×2 空き1）",
                "motherboardChipset": "マザーボード/チップセット（デスクトップ等で公開されている場合のみ）",
                "displaySizeInch": "画面サイズ（デスクトップ本体/ミニPCは空文字、例: 14インチ）",
                "displayResolution": "解像度（例: 1920x1200 / 2880x1800）",
                "displayAspectRatio": "アスペクト比（例: 16:10）",
                "displayPanelType": "IPS / OLED / MINI_LED / VA / TN のいずれか（内蔵画面なしなら空文字）",
                "displayRefreshRateHz": "リフレッシュレート（例: 60Hz / 120Hz）",
                "displayBrightnessNits": "最大輝度（例: 400nits / 500nits）",
                "displayColorGamut": "色域（例: 100% sRGB / DCI-P3 100%）",
                "displayFinish": "GLOSSY / MATTE のいずれか（不明や画面なしなら空文字）",
                "displayTouch": true または false または null,
                "wifiStandard": "WIFI_5 / WIFI_6 / WIFI_6E / WIFI_7 のいずれか",
                "bluetoothVersion": "Bluetoothバージョン（例: 5.3）",
                "wiredLan": "NONE / GBE_1 / GBE_2_5 / GBE_5 / GBE_10 のいずれか",
                "wiredLanNote": "有線LAN補足（例: デュアル2.5GbE、なければ空文字）",
                "ports": ["USB-A", "USB-C", "USB4", "Thunderbolt 4", "Thunderbolt 5", "OCuLink", "HDMI", "DisplayPort", "SDカード", "microSD", "3.5mmオーディオ", "USB PD給電", "DP Alt Mode のうち該当するもののみ"],
                "portsDetailNote": "ポート詳細（例: Thunderbolt 4×2 / USB-A 3.2×2 / HDMI 2.1×1）",
                "pcieExpansionNote": "PCIe拡張スロット等（デスクトップの場合のみ）",
                "caseFormFactor": "ATX / MICRO_ATX / MINI_ITX / PROPRIETARY のいずれか（デスクトップ/ミニPC向け、ノートは空文字）",
                "osType": "WIN_11_HOME / WIN_11_PRO / MACOS / LINUX / CHROME_OS / BAREBONE のいずれか",
                "dualBootMemo": "デュアルブート等（通常は空文字）",
                "keyboardLayout": "JIS / US のいずれか（ノートPC向け、デスクトップ/ミニPCは空文字）",
                "keyboardBacklight": true または false または null,
                "keyboardNumpad": true または false または null,
                "biometrics": "FINGERPRINT / FACE_IR / BOTH / NONE のいずれか",
                "webcamResolution": "Webカメラ解像度（例: 1080p FHD / 12MP センターフレーム）",
                "batteryCapacityWh": "バッテリー容量（ノートPC向け、例: 57Wh）",
                "batteryLifeNote": "駆動時間目安（例: 最大18時間）",
                "chargingMethod": "USB_PD / PROPRIETARY_AC / BOTH のいずれか",
                "psuAdapterSpec": "電源ユニット/ACアダプタ（例: 65W USB-C / 750W 80PLUS Gold）",
                "coolingType": "AIR / AIO_LIQUID / VAPOR_CHAMBER / FANLESS のいずれか",
                "speakerMicMemo": "スピーカー/マイク（例: 4スピーカー / Dolby Atmos）",
                "dimensionsMm": "本体サイズ（例: 312.8×214.75×14.96mm）",
                "weightLabel": "本体重量（例: 1.09kg / 670g）",
                "bodyMaterial": "ALUMINUM / MAGNESIUM / GLASS_STEEL / RESIN のいずれか"
              }
            }
        """.trimIndent()

        return wrapPromptAsGeminiRequest(prompt, useGrounding, enforceJsonMimeType)
    }

    private fun wrapPromptAsGeminiRequest(
        prompt: String,
        useGrounding: Boolean,
        enforceJsonMimeType: Boolean,
    ): JSONObject = JSONObject().apply {
        put(
            "contents",
            JSONArray().put(
                JSONObject().apply {
                    put("parts", JSONArray().put(JSONObject().put("text", prompt)))
                },
            ),
        )
        if (useGrounding) {
            put("tools", JSONArray().put(JSONObject().put("google_search", JSONObject())))
        }
        val genConfig = JSONObject().apply {
            put("temperature", 0.2)
            if (enforceJsonMimeType) {
                put("responseMimeType", "application/json")
            }
        }
        put("generationConfig", genConfig)
    }

    private fun buildWatchSpecRequestJson(
        deviceName: String,
        useGrounding: Boolean,
        enforceJsonMimeType: Boolean,
        pageContextText: String = "",
    ): JSONObject {
        val webContextBlock = formatWebPageContextPromptBlock(pageContextText)
        val prompt = """
            あなたはスマートウォッチ・スマートバンド・スポーツGPSウォッチのスペック整理アシスタントです。
            機種名「$deviceName」の公開スペックを、自然な日本語で以下の厳密なJSONオブジェクト1つのみで出力してください。
            重要: 不明・未公開の項目は推測や創作をせず、必ず null または空文字 ""（配列なら []）にしてください。余計な前置きや解説は不要です。$webContextBlock

            {
              "name": "正式な機種名",
              "manufacturer": "メーカー名（例: Apple / Garmin / Samsung / Google / Xiaomi / Huawei / Amazfit）",
              "category": "SMARTWATCH",
              "referencePrice": "日本参考価格目安（例: 約59,800円、不明なら空文字）",
              "colorName": "代表カラー名（日本語）",
              "colorHex": "#RRGGBB形式の代表カラー",
              "summaryMemo": "特徴を60文字以内で簡潔に",
              "watchSpecs": {
                "subtype": "SMARTWATCH / SMART_BAND / SPORTS_GPS / HYBRID のいずれか（不明なら空文字）",
                "caseShape": "ROUND / SQUARE / RECTANGLE / CUSHION のいずれか（不明なら空文字）",
                "caseSizeMm": "ケースサイズ（例: 46mm または 42mm/46mm）",
                "thicknessMm": "ケース厚さ（例: 9.7mm）",
                "caseMaterial": "ALUMINUM / STAINLESS_STEEL / TITANIUM / CERAMIC / RESIN_CARBON のいずれか（不明なら空文字）",
                "bandWidthMm": "バンド幅（例: 22mm、独自規格なら空文字）",
                "bandMaterial": "SILICONE / LEATHER / NYLON / METAL_LINK / MILANESE のいずれか（不明なら空文字）",
                "releaseYear": "発売年（例: 2024）",
                "displaySizeInch": "画面サイズ（例: 1.43インチ）",
                "panelType": "AMOLED / OLED / LCD / MIP のいずれか（不明なら空文字）",
                "resolution": "解像度（例: 466x466）",
                "maxBrightnessNits": "最大輝度（例: 2000ニト）",
                "alwaysOnDisplay": true または false または null,
                "coverGlass": "風防・カバーガラス（例: サファイアクリスタル / Ion-Xガラス / Gorilla Glass）",
                "watchOs": "WEAR_OS / WATCH_OS / HYPER_OS / HARMONY_OS / ZEPP_OS / GARMIN_OS / PROPRIETARY のいずれか（不明なら空文字）",
                "soc": "チップ/SoC名（例: Apple S10 / Snapdragon W5 Gen 1）",
                "memoryStorage": "メモリ/ストレージ（例: 2GB / 32GB または 64GB）",
                "bluetoothVersion": "Bluetoothバージョン（例: 5.3）",
                "wifiSupport": true または false または null,
                "lteEsim": true または false または null,
                "nfcPayment": "FELICA_SUICA / NFC_ONLY / NONE のいずれか（日本版Suica/FeliCa対応ならFELICA_SUICA、不明なら空文字）",
                "gpsType": "DUAL_BAND / SINGLE_BAND / NONE のいずれか（L1+L5デュアル周波数GPSならDUAL_BAND、不明なら空文字）",
                "sensors": ["心拍数", "血中酸素（SpO2）", "心電図（ECG）", "皮膚温", "気圧高度計", "コンパス", "睡眠計測"],
                "customSensorsNote": "その他センサー備考（例: 水深計・水温センサー、なければ空文字）",
                "bluetoothCalling": true または false または null,
                "batteryTypical": "通常使用バッテリー駆動時間（例: 最大18時間 / 最大14日間）",
                "batterySaverOrGps": "省電力またはGPS連続使用時間（例: 低電力36時間 / GPS連続40時間）",
                "chargingType": "MAGNETIC_WIRELESS / PROPRIETARY_PIN / SOLAR_HYBRID のいずれか（不明なら空文字）",
                "fastChargingNote": "急速充電目安（例: 30分で80%充電）",
                "waterDurability": "防水・耐衝撃等級（例: 5ATM / IP68 / MIL-STD-810H）",
                "weightBodyGrams": "本体重量（例: 36.4g）",
                "weightWithBandGrams": "バンド込み重量（例: 58g）"
              }
            }
        """.trimIndent()

        return wrapPromptAsGeminiRequest(prompt, useGrounding, enforceJsonMimeType)
    }

    private fun buildAutoDetectSpecRequestJson(
        deviceName: String,
        variantHint: String,
        existingConstraints: String,
        useGrounding: Boolean,
        enforceJsonMimeType: Boolean,
        pageContextText: String = "",
    ): JSONObject {
        val webContextBlock = formatWebPageContextPromptBlock(pageContextText)
        val extraHint = buildString {
            if (variantHint.isNotBlank()) append("\n追加ヒント: 「$variantHint」")
            if (existingConstraints.isNotBlank()) append("\n既存固定条件: $existingConstraints")
            if (webContextBlock.isNotBlank()) append("\n").append(webContextBlock)
        }
        val prompt = """
            あなたはガジェット（スマホ・タブレット・イヤホン/ヘッドホン・スマートウォッチ/スマートバンド・パソコン）のスペック整理アシスタントです。
            機種名「$deviceName」$extraHint のカテゴリを自動判定し、自然な日本語で以下の厳密なJSONオブジェクト1つのみで出力してください。
            重要: 不明・未公開の項目は推測や創作をせず、必ず null または空文字 ""（配列なら []）にしてください。余計な前置きや解説は不要です。

            1) スマホ・タブレットの場合: category を "SMARTPHONE" または "TABLET" にし、モバイル項目を埋める。
            2) イヤホン・ヘッドホンの場合: category を "EARPHONES" にし、"audioSpecs" オブジェクトを埋める。
            3) スマートウォッチ・スマートバンドの場合: category を "SMARTWATCH" にし、"watchSpecs" オブジェクトを埋める。
            4) パソコン（ノートPC / 2-in-1 / ゲーミングノート / デスクトップ / 一体型 / ミニPC / ポータブルPC）の場合:
               - category を "PC" にし、"pcSpecs" オブジェクトを1つの実在構成（SKU/世代）で矛盾なく埋めること（下位構成の価格と上位構成のGPU/画面を混在させない）。
               - シリーズ名のみで世代や構成が複数ある曖昧な場合は "needsDisambiguation": true とし、"candidates" に実在候補を3〜5件挙げること。

            {
              "name": "正式な機種名",
              "manufacturer": "メーカー名",
              "category": "SMARTPHONE / TABLET / EARPHONES / SMARTWATCH / PC のいずれか",
              "matchedModelName": "参照した具体的なモデル/世代名（PC等で特に記載）",
              "variantNote": "参照した構成の簡潔な注記（例: Core Ultra 7 / 16GB / 512GB）",
              "confidence": "high / medium / low",
              "needsDisambiguation": false,
              "candidates": [
                {
                  "label": "候補名・世代",
                  "cpu": "CPU",
                  "ramStorage": "メモリ/SSD",
                  "gpuOrDisplay": "GPUまたは画面",
                  "year": "発売年",
                  "skuHint": "型番/構成ヒント"
                }
              ],
              "referencePrice": "日本参考価格目安（例: 約98,000円）",
              "colorName": "代表カラー名（日本語）",
              "colorHex": "#RRGGBB形式の代表カラー",
              "summaryMemo": "特徴を60文字以内で簡潔に",
              "osRom": "スマホ/タブレット用OS（例: Android 15）",
              "soc": "スマホ/タブレット用SoC（例: Snapdragon 8 Elite）",
              "memoryStorage": "スマホ/タブレット用RAM/ストレージ（例: 12GB / 256GB）",
              "displaySpec": "スマホ/タブレット用ディスプレイ（例: 6.36型 120Hz OLED）",
              "battery": "スマホ/タブレット用電池容量（例: 5240mAh）",
              "charging": "スマホ/タブレット用充電仕様（例: 有線90W / ワイヤレス50W）",
              "speaker": "スピーカー特徴",
              "weight": "重さ（例: 191g）",
              "felicaSupport": "対応 / 非対応",
              "simInfo": "nanoSIM + eSIM対応",
              "waterResistance": "防水防塵等級（例: IP68）",
              "cameraRear": "背面カメラ構成",
              "cameraFront": "前面カメラ画素数",
              "bandNotes": "日本対応バンド備考",
              "audioSpecs": {
                "subtype": "TWS / WIRELESS_NECKBAND / WIRED_EARPHONE / WIRELESS_HEADPHONE / WIRED_HEADPHONE / OPEN_EAR / BONE_CONDUCTION",
                "fitType": "CANAL / INNER_EAR / OVER_EAR / ON_EAR / OPEN_EAR",
                "releaseYear": "発売年",
                "driverConfig": "ドライバー構成",
                "bluetoothVersion": "Bluetoothバージョン",
                "codecs": ["SBC", "AAC", "LDAC"],
                "multipoint": "NONE / TWO_DEVICES / THREE_OR_MORE",
                "ancType": "NONE / SUPPORTED / ADAPTIVE",
                "ancMaxDb": "ANC最大低減値",
                "ambientSound": true,
                "spatialAudio": true,
                "batteryUnitAncOn": "単体ANC ON",
                "batteryTotalAncOn": "ケース込ANC ON",
                "chargingPort": "USB_C / LIGHTNING / PROPRIETARY / NONE_WIRED",
                "wirelessCharging": true,
                "waterResistance": "IPX4",
                "weightUnitGrams": "5.3g",
                "weightCaseGrams": "40g"
              },
              "watchSpecs": {
                "subtype": "SMARTWATCH / SMART_BAND / SPORTS_GPS / HYBRID",
                "caseShape": "ROUND / SQUARE / RECTANGLE / CUSHION",
                "caseSizeMm": "46mm",
                "thicknessMm": "9.7mm",
                "caseMaterial": "ALUMINUM / STAINLESS_STEEL / TITANIUM / CERAMIC / RESIN_CARBON",
                "bandWidthMm": "22mm",
                "bandMaterial": "SILICONE / LEATHER / NYLON / METAL_LINK / MILANESE",
                "releaseYear": "2024",
                "displaySizeInch": "1.43インチ",
                "panelType": "AMOLED / OLED / LCD / MIP",
                "resolution": "466x466",
                "maxBrightnessNits": "2000ニト",
                "alwaysOnDisplay": true,
                "coverGlass": "サファイアクリスタル",
                "watchOs": "WEAR_OS / WATCH_OS / HYPER_OS / HARMONY_OS / ZEPP_OS / GARMIN_OS / PROPRIETARY",
                "soc": "チップ名",
                "memoryStorage": "ストレージ",
                "bluetoothVersion": "5.3",
                "wifiSupport": true,
                "lteEsim": false,
                "nfcPayment": "FELICA_SUICA / NFC_ONLY / NONE",
                "gpsType": "DUAL_BAND / SINGLE_BAND / NONE",
                "sensors": ["心拍数", "血中酸素（SpO2）", "睡眠計測"],
                "bluetoothCalling": true,
                "batteryTypical": "最大14日間",
                "batterySaverOrGps": "GPS連続40時間",
                "chargingType": "MAGNETIC_WIRELESS / PROPRIETARY_PIN / SOLAR_HYBRID",
                "fastChargingNote": "急速充電目安",
                "waterDurability": "5ATM / IP68",
                "weightBodyGrams": "36g",
                "weightWithBandGrams": "54g"
              },
              "pcSpecs": {
                "subtype": "LAPTOP / TWO_IN_ONE / GAMING_LAPTOP / DESKTOP_TOWER / DESKTOP_SFF / ALL_IN_ONE / MINI_PC / PORTABLE_GAMING",
                "skuModelNumber": "正式型番/SKU",
                "releaseYear": "2025",
                "cpuModel": "CPU名",
                "cpuCoresThreads": "コア/スレッド",
                "cpuMaxClockGhz": "最大クロック",
                "cpuTdpWatts": "TDP",
                "npuTops": "NPU TOPS",
                "gpuType": "INTEGRATED / DEDICATED / HYBRID / EGPU_DOCK",
                "gpuModel": "GPU名",
                "gpuVram": "VRAM",
                "memoryCapacityGb": "16GB",
                "memoryType": "LPDDR5X / DDR5",
                "memoryUpgradeability": "UPGRADEABLE / SOLDERED / PARTIAL",
                "storageSummary": "512GB NVMe SSD",
                "storageInterfaceSlots": "M.2スロット等",
                "displaySizeInch": "14インチ",
                "displayResolution": "1920x1200",
                "displayPanelType": "IPS / OLED / MINI_LED / VA / TN",
                "displayRefreshRateHz": "60Hz",
                "displayBrightnessNits": "400nits",
                "displayFinish": "GLOSSY / MATTE",
                "wifiStandard": "WIFI_6E / WIFI_7",
                "bluetoothVersion": "5.3",
                "wiredLan": "NONE / GBE_1 / GBE_2_5 / GBE_5 / GBE_10",
                "ports": ["USB-A", "USB-C", "Thunderbolt 4", "HDMI"],
                "portsDetailNote": "ポート構成備考",
                "osType": "WIN_11_HOME / WIN_11_PRO / MACOS / LINUX / CHROME_OS / BAREBONE",
                "keyboardLayout": "JIS / US",
                "keyboardBacklight": true,
                "biometrics": "FINGERPRINT / FACE_IR / BOTH / NONE",
                "batteryCapacityWh": "57Wh",
                "batteryLifeNote": "最大18時間",
                "chargingMethod": "USB_PD / PROPRIETARY_AC / BOTH",
                "psuAdapterSpec": "65W USB-C",
                "coolingType": "AIR / AIO_LIQUID / VAPOR_CHAMBER / FANLESS",
                "dimensionsMm": "幅×奥行×高さ",
                "weightLabel": "1.24kg",
                "bodyMaterial": "ALUMINUM / MAGNESIUM / GLASS_STEEL / RESIN"
              }
            }
        """.trimIndent()

        return wrapPromptAsGeminiRequest(prompt, useGrounding, enforceJsonMimeType)
    }

    private fun parsePcCandidates(arr: JSONArray?): List<AiPcCandidate> {
        if (arr == null || arr.length() == 0) return emptyList()
        val result = mutableListOf<AiPcCandidate>()
        for (i in 0 until arr.length().coerceAtMost(6)) {
            val item = arr.optJSONObject(i) ?: continue
            val label = safeOptString(item, "label")
            if (label.isBlank()) continue
            result += AiPcCandidate(
                label = label,
                cpu = safeOptString(item, "cpu"),
                ramStorage = safeOptString(item, "ramStorage"),
                gpuOrDisplay = safeOptString(item, "gpuOrDisplay"),
                year = safeOptString(item, "year"),
                skuHint = safeOptString(item, "skuHint"),
            )
        }
        return result
    }

    internal fun extractGroundingSources(responseBody: String): List<AiGroundingSource> {
        if (responseBody.isBlank()) return emptyList()
        return runCatching {
            val root = JSONObject(responseBody)
            val candidates = root.optJSONArray("candidates") ?: return emptyList()
            if (candidates.length() == 0) return emptyList()
            val meta = candidates.optJSONObject(0)?.optJSONObject("groundingMetadata") ?: return emptyList()
            val chunks = meta.optJSONArray("groundingChunks") ?: return emptyList()
            val seen = linkedSetOf<String>()
            val sources = mutableListOf<AiGroundingSource>()
            for (i in 0 until chunks.length()) {
                val web = chunks.optJSONObject(i)?.optJSONObject("web") ?: continue
                val url = web.optString("uri").trim()
                if (url.isBlank() || !url.startsWith("http", ignoreCase = true)) continue
                if (!seen.add(url)) continue
                val title = web.optString("title").trim().ifBlank { url }
                sources += AiGroundingSource(title = title, url = url)
                if (sources.size >= 4) break
            }
            sources
        }.getOrDefault(emptyList())
    }

    private fun extractCandidateText(responseBody: String): String? {
        val root = JSONObject(responseBody)
        val candidates = root.optJSONArray("candidates") ?: return null
        if (candidates.length() == 0) return null
        val content = candidates.optJSONObject(0)?.optJSONObject("content") ?: return null
        val parts = content.optJSONArray("parts") ?: return null
        val sb = StringBuilder()
        for (i in 0 until parts.length()) {
            val text = parts.optJSONObject(i)?.optString("text").orEmpty()
            if (text.isNotBlank()) sb.append(text)
        }
        return sb.toString().trim().takeIf { it.isNotBlank() }
    }

    private fun extractJsonObjectSlice(raw: String): String? {
        val fencedRegex = Regex("""```(?:json)?\s*([\s\S]*?)```""", RegexOption.IGNORE_CASE)
        for (match in fencedRegex.findAll(raw)) {
            val candidate = findFirstValidJsonObject(match.groupValues[1])
            if (candidate != null) return candidate
        }

        val stripped = raw
            .trim()
            .replace(Regex("""```(?:json)?""", RegexOption.IGNORE_CASE), "")
            .replace("```", "")
            .trim()

        findFirstValidJsonObject(stripped)?.let { return it }

        val firstBrace = stripped.indexOf('{')
        val lastBrace = stripped.lastIndexOf('}')
        if (firstBrace != -1 && lastBrace > firstBrace) {
            return stripped.substring(firstBrace, lastBrace + 1)
        }
        return null
    }

    /**
     * Brace-depth-aware scanner respecting JSON string quotes and escape sequences.
     * Skips non-JSON prose braces (e.g. `{note}`) and returns the first parseable JSONObject slice.
     */
    private fun findFirstValidJsonObject(text: String): String? {
        var startIdx = -1
        var depth = 0
        var inString = false
        var escaped = false

        for (i in text.indices) {
            val ch = text[i]
            if (inString) {
                if (escaped) {
                    escaped = false
                } else if (ch == '\\') {
                    escaped = true
                } else if (ch == '"') {
                    inString = false
                }
                continue
            }
            when (ch) {
                '"' -> inString = true
                '{' -> {
                    if (depth == 0) startIdx = i
                    depth++
                }
                '}' -> {
                    if (depth > 0) {
                        depth--
                        if (depth == 0 && startIdx != -1) {
                            val slice = text.substring(startIdx, i + 1)
                            if (runCatching { JSONObject(slice) }.isSuccess) {
                                return slice
                            }
                            startIdx = -1
                        }
                    }
                }
            }
        }
        return null
    }

    private fun parseHexColorOrDefault(raw: String, fallback: Long): Long {
        val cleaned = raw.trim().removePrefix("#").removePrefix("0x").removePrefix("0X")
        return when (cleaned.length) {
            6 -> cleaned.toLongOrNull(16)?.let { 0xFF000000L or it } ?: fallback
            8 -> cleaned.toLongOrNull(16) ?: fallback
            else -> fallback
        }
    }

    data class ApiErrorDetail(
        val status: String,
        val message: String,
    )

    private val API_KEY_PATTERN = Regex("""AIza[0-9A-Za-z\-_]{10,}""")

    /**
     * Parses `error.status` and `error.message` from Gemini REST error JSON while masking any API key.
     */
    fun parseApiErrorDetail(responseBody: String, apiKeyToMask: String = ""): ApiErrorDetail {
        if (responseBody.isBlank()) return ApiErrorDetail("", "")
        return runCatching {
            val errObj = JSONObject(responseBody).optJSONObject("error")
            val status = errObj?.optString("status")?.trim().orEmpty()
            val rawMsg = errObj?.optString("message")?.trim().orEmpty()
            ApiErrorDetail(
                status = sanitizeErrorText(status, apiKeyToMask).take(40),
                message = sanitizeErrorText(rawMsg, apiKeyToMask)
                    .replace('\n', ' ')
                    .replace(Regex("""\s+"""), " ")
                    .take(120),
            )
        }.getOrDefault(ApiErrorDetail("", ""))
    }

    /**
     * Formats HTTP status + masked Gemini API error.status / error.message into a concise UI string.
     */
    fun formatHttpError(
        statusCode: Int,
        responseBody: String,
        target: String,
        apiKeyToMask: String = "",
    ): String {
        val detail = parseApiErrorDetail(responseBody, apiKeyToMask)
        val header = when (statusCode) {
            400 -> "リクエストエラー (HTTP 400)"
            401 -> "認証エラー (HTTP 401)"
            403 -> "権限/キー制限エラー (HTTP 403)"
            404 -> "モデル未検出: $target (HTTP 404)"
            429 -> "クォータ/レート上限 (HTTP 429)"
            in 500..599 -> "サーバー側エラー (HTTP $statusCode)"
            else -> "APIエラー (HTTP $statusCode)"
        }
        val statusTag = if (detail.status.isNotBlank()) " [${detail.status}]" else ""
        val msgPart = if (detail.message.isNotBlank()) " ${detail.message}" else ""
        return "$header$statusTag$msgPart".trim()
    }

    fun sanitizeErrorText(raw: String, apiKeyToMask: String = ""): String {
        var out = raw
        if (apiKeyToMask.isNotBlank()) {
            out = out.replace(apiKeyToMask, "***")
        }
        out = API_KEY_PATTERN.replace(out, "AIza***")
        return out
    }

    private data class HttpResponse(
        val statusCode: Int,
        val body: String,
    )

    private suspend fun executeHttp(
        url: String,
        method: String,
        apiKey: String,
        jsonBody: String?,
    ): HttpResponse {
        val ctx = currentCoroutineContext()
        ctx.ensureActive()

        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            setRequestProperty("x-goog-api-key", apiKey)
            setRequestProperty("Accept", "application/json")
            if (jsonBody != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            }
        }

        val cancelHandle = ctx[Job]?.invokeOnCompletion { cause ->
            if (cause is CancellationException) {
                runCatching { conn.disconnect() }
            }
        }

        try {
            if (jsonBody != null) {
                conn.outputStream.use { out ->
                    out.write(jsonBody.toByteArray(Charsets.UTF_8))
                }
            }
            ctx.ensureActive()
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val bodyText = if (stream != null) {
                val out = ByteArrayOutputStream()
                val buf = ByteArray(8 * 1024)
                var total = 0
                stream.use { input ->
                    while (true) {
                        ctx.ensureActive()
                        val read = input.read(buf)
                        if (read == -1) break
                        val allowed = (MAX_RESPONSE_BYTES - total).coerceAtMost(read)
                        if (allowed > 0) {
                            out.write(buf, 0, allowed)
                            total += allowed
                        }
                        if (total >= MAX_RESPONSE_BYTES) break
                    }
                }
                out.toString(Charsets.UTF_8.name())
            } else {
                ""
            }
            ctx.ensureActive()
            return HttpResponse(code, bodyText)
        } finally {
            cancelHandle?.dispose()
            runCatching { conn.disconnect() }
        }
    }
}
