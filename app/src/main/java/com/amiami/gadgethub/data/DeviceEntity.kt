package com.amiami.gadgethub.data

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class DeviceCategory(val label: String) {
    SMARTPHONE("スマホ"),
    TABLET("タブレット"),
    EARPHONES("イヤホン"),
    SMARTWATCH("スマートウォッチ"),
    PC("パソコン"),
    CANDIDATE("検討候補");

    val isAudioCategory: Boolean
        get() = this == EARPHONES

    val isWatchCategory: Boolean
        get() = this == SMARTWATCH

    val isPcCategory: Boolean
        get() = this == PC

    val isMobileCategory: Boolean
        get() = this == SMARTPHONE || this == TABLET || this == CANDIDATE

    /**
     * Categories whose devices have mobile SoCs included in the Statistics Mobile SoC chart.
     * Excludes audio gear (Phase 1), smartwatches (Phase 2), and PCs (tracked in dedicated PC CPU chart).
     */
    val supportsSocStats: Boolean
        get() = this == SMARTPHONE || this == TABLET || this == CANDIDATE

    val supportsPcCpuStats: Boolean
        get() = this == PC

    val selectableForEditor: Boolean
        get() = this != CANDIDATE

    companion object {
        fun fromName(raw: String): DeviceCategory {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) return SMARTPHONE
            return entries.firstOrNull {
                it.name.equals(trimmed, ignoreCase = true) || it.label == trimmed
            } ?: when {
                trimmed.equals("COMPUTER", ignoreCase = true) ||
                    trimmed.equals("LAPTOP", ignoreCase = true) ||
                    trimmed.equals("DESKTOP", ignoreCase = true) ||
                    trimmed.equals("MINI_PC", ignoreCase = true) ||
                    trimmed.contains("パソコン") ||
                    trimmed.contains("ノートPC", ignoreCase = true) ||
                    trimmed.contains("デスクトップ") ||
                    trimmed.contains("ミニPC", ignoreCase = true) -> PC
                trimmed.equals("WATCH", ignoreCase = true) ||
                    trimmed.equals("WEARABLE", ignoreCase = true) ||
                    trimmed.contains("ウォッチ") ||
                    trimmed.contains("スマートバンド") ||
                    trimmed.contains("腕時計") ||
                    trimmed.contains("watch", ignoreCase = true) -> SMARTWATCH
                trimmed.equals("AUDIO", ignoreCase = true) ||
                    trimmed.equals("HEADPHONES", ignoreCase = true) ||
                    trimmed.contains("イヤホン") ||
                    trimmed.contains("ヘッドホン") -> EARPHONES
                trimmed.contains("タブレット") -> TABLET
                else -> SMARTPHONE
            }
        }
    }
}

enum class DeviceOwnershipStatus(val label: String) {
    OWNED("持ってる"),
    WISHLIST("ほしい"),
    PAST("持ってた");

    companion object {
        fun fromRaw(raw: String?, legacyIsOwned: Boolean = true): DeviceOwnershipStatus {
            val normalized = raw?.trim().orEmpty()
            return when {
                normalized.equals(OWNED.name, ignoreCase = true) -> OWNED
                normalized.equals(WISHLIST.name, ignoreCase = true) ||
                    normalized.equals("CANDIDATE", ignoreCase = true) -> WISHLIST
                normalized.equals(PAST.name, ignoreCase = true) ||
                    normalized.equals("ARCHIVED", ignoreCase = true) -> PAST
                else -> if (legacyIsOwned) OWNED else WISHLIST
            }
        }
    }
}

enum class DisposalMethod(val label: String) {
    SOLD("売却"),
    RETURNED("返却"),
    TRADE_IN("下取り"),
    OTHER("その他");

    companion object {
        fun fromRaw(raw: String?): DisposalMethod? {
            val trimmed = raw?.trim().orEmpty()
            if (trimmed.isEmpty()) return null
            return entries.firstOrNull {
                it.name.equals(trimmed, ignoreCase = true) || it.label == trimmed
            }
        }
    }
}

enum class DeviceDetailStyle(
    val label: String,
    val subtitle: String,
) {
    STANDARD("標準", "M3E・Pixelスタイル"),
    NOTHING_OS("Nothing OS", "ドット文字・ベントー構成"),
    COLOR_OS_17("ColorOS 17", "流体グラデ・個別カード"),
    HYPER_OS("HyperOS", "全面グラデ・フロストガラス");

    companion object {
        fun fromName(raw: String?): DeviceDetailStyle =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: STANDARD

        fun fromOverrideRaw(raw: String?): DeviceDetailStyle? {
            val trimmed = raw?.trim().orEmpty()
            if (trimmed.isEmpty()) return null
            return entries.firstOrNull { it.name.equals(trimmed, ignoreCase = true) }
        }
    }
}

@Entity(tableName = "devices")
data class DeviceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val category: String = DeviceCategory.SMARTPHONE.name,
    val isOwned: Boolean = true,
    val ownershipStatus: String = "",
    val role: String = "",
    val manufacturer: String = "",
    val modelNumber: String = "",
    val osRom: String = "",
    val displaySpec: String = "",
    val soc: String = "",
    val memoryStorage: String = "",
    val battery: String = "",
    val charging: String = "",
    val chargingLimitMemo: String = "",
    val weight: String = "",
    val simInfo: String = "",
    val felicaSupport: String = "",
    val speaker: String = "",
    val waterResistance: String = "",
    val cameraRear: String = "",
    val cameraFront: String = "",
    val referencePrice: String = "",
    val colorName: String = "",
    val colorHex: Long = 0xFF3A6EA5L,
    val customRomMemo: String = "",
    val returnDueDate: String = "",
    val disposalDate: String = "",
    val disposalMethod: String = "",
    val salePriceMemo: String = "",
    val purchaseDate: String = "",
    val purchasePriceYen: Int? = null,
    val resalePriceYen: Int? = null,
    val usageMonthsManual: Int? = null,
    val freeMemo: String = "",
    val needsVerification: Boolean = false,
    val isArchived: Boolean = false,
    val imagePath: String = "",
    val isAiDraft: Boolean = false,
    val detailStyleOverride: String = "",
    val categorySpecsJson: String? = null,
    val updatedAt: Long = System.currentTimeMillis(),
) {
    val categoryEnum: DeviceCategory
        get() = DeviceCategory.fromName(category)

    val isEarphones: Boolean
        get() = categoryEnum == DeviceCategory.EARPHONES

    val isSmartwatch: Boolean
        get() = categoryEnum == DeviceCategory.SMARTWATCH

    val isPc: Boolean
        get() = categoryEnum == DeviceCategory.PC

    val audioSpecs: AudioSpecs
        get() = if (categorySpecsJson.isNullOrBlank()) AudioSpecs() else CategorySpecsCodec.decodeAudioSpecs(categorySpecsJson)

    val watchSpecs: WatchSpecs
        get() = if (categorySpecsJson.isNullOrBlank()) WatchSpecs() else CategorySpecsCodec.decodeWatchSpecs(categorySpecsJson)

    val pcSpecs: PcSpecs
        get() = if (categorySpecsJson.isNullOrBlank()) PcSpecs() else CategorySpecsCodec.decodePcSpecs(categorySpecsJson)

    val statusEnum: DeviceOwnershipStatus
        get() = DeviceOwnershipStatus.fromRaw(ownershipStatus, legacyIsOwned = isOwned)

    val disposalMethodEnum: DisposalMethod?
        get() = DisposalMethod.fromRaw(disposalMethod)

    val detailStyleOverrideEnum: DeviceDetailStyle?
        get() = DeviceDetailStyle.fromOverrideRaw(detailStyleOverride)

    val cameraSummary: String
        get() = formatCameraSummary(cameraRear, cameraFront)

    val disposalSummary: String
        get() = listOfNotNull(
            disposalDate.trim().takeIf { it.isNotEmpty() },
            disposalMethodEnum?.label ?: disposalMethod.trim().takeIf { it.isNotEmpty() },
            salePriceMemo.trim().takeIf { it.isNotEmpty() },
        ).joinToString(" · ")

    val isIllustrationPreset: Boolean
        get() = DeviceIllustrationPreset.isPresetUri(imagePath)

    val hasLocalPhotoImage: Boolean
        get() = imagePath.isNotBlank() && !isIllustrationPreset
}

/**
 * Editable spec snapshot used inside comparison slots (owned devices, preset matches,
 * manual custom inputs, and Step 3 AI spec draft results).
 */
data class CompareSpecDraft(
    val name: String = "",
    val category: DeviceCategory = DeviceCategory.SMARTPHONE,
    val manufacturer: String = "",
    val releaseOrPurchaseYear: String = "",
    val displaySpec: String = "",
    val soc: String = "",
    val memoryStorage: String = "",
    val battery: String = "",
    val charging: String = "",
    val weight: String = "",
    val felicaSupport: String = "",
    val speaker: String = "",
    val osRom: String = "",
    val referencePrice: String = "",
    val simInfo: String = "",
    val waterResistance: String = "",
    val cameraRear: String = "",
    val cameraFront: String = "",
    val notes: String = "",
    val audioSpecs: AudioSpecs = AudioSpecs(),
    val watchSpecs: WatchSpecs = WatchSpecs(),
    val pcSpecs: PcSpecs = PcSpecs(),
) {
    val cameraSummary: String
        get() = formatCameraSummary(cameraRear, cameraFront)

    val isEarphones: Boolean
        get() = category == DeviceCategory.EARPHONES

    val isSmartwatch: Boolean
        get() = category == DeviceCategory.SMARTWATCH

    val isPc: Boolean
        get() = category == DeviceCategory.PC
}

fun formatCameraSummary(
    cameraRear: String,
    cameraFront: String,
    separator: String = " / ",
): String {
    val rear = cameraRear.trim()
    val front = cameraFront.trim()
    return buildList {
        if (rear.isNotEmpty()) add("背面: $rear")
        if (front.isNotEmpty()) add("前面: $front")
    }.joinToString(separator)
}

fun DeviceEntity.toCompareSpecDraft(): CompareSpecDraft {
    val parsedAudio = audioSpecs
    val parsedWatch = watchSpecs
    val parsedPc = pcSpecs
    val year = when {
        isEarphones && parsedAudio.releaseYear.isNotBlank() -> parsedAudio.releaseYear
        isSmartwatch && parsedWatch.releaseYear.isNotBlank() -> parsedWatch.releaseYear
        isPc && parsedPc.releaseYear.isNotBlank() -> parsedPc.releaseYear
        else -> purchaseDate.take(4).takeIf { it.length == 4 && it.all(Char::isDigit) }.orEmpty()
    }
    return CompareSpecDraft(
        name = name,
        category = categoryEnum,
        manufacturer = manufacturer,
        releaseOrPurchaseYear = year,
        displaySpec = when {
            isSmartwatch -> parsedWatch.formatDisplaySummary(displaySpec)
            isPc -> parsedPc.formatDisplaySummary(displaySpec)
            else -> displaySpec
        },
        soc = when {
            isSmartwatch -> parsedWatch.soc.ifBlank { soc }
            isPc -> parsedPc.formatCompactCpuLabel(soc)
            else -> soc
        },
        memoryStorage = when {
            isSmartwatch -> parsedWatch.memoryStorage.ifBlank { memoryStorage }
            isPc -> parsedPc.formatCompactMemoryStorage(memoryStorage)
            else -> memoryStorage
        },
        battery = when {
            isSmartwatch -> parsedWatch.formatBatterySummary(battery)
            isPc -> parsedPc.formatPowerOrBatterySummary(battery, charging)
            else -> battery
        },
        charging = when {
            isSmartwatch -> parsedWatch.formatChargingSummary(charging)
            isPc -> parsedPc.chargingLabel.ifBlank { parsedPc.psuAdapterSpec }.ifBlank { charging }
            else -> charging
        },
        weight = when {
            isEarphones -> parsedAudio.formatWeightSummary(weight)
            isSmartwatch -> parsedWatch.formatWeightSummary(weight)
            isPc -> parsedPc.formatWeightSummary(weight)
            else -> weight
        },
        felicaSupport = if (isSmartwatch) parsedWatch.nfcPaymentLabel.ifBlank { felicaSupport } else felicaSupport,
        speaker = if (isPc) parsedPc.speakerMicMemo.ifBlank { speaker } else speaker,
        osRom = when {
            isSmartwatch -> parsedWatch.watchOsLabel.ifBlank { osRom }
            isPc -> parsedPc.osLabel.ifBlank { osRom }
            else -> osRom
        },
        referencePrice = referencePrice,
        simInfo = simInfo,
        waterResistance = when {
            isEarphones -> parsedAudio.waterResistance.ifBlank { waterResistance }
            isSmartwatch -> parsedWatch.waterDurability.ifBlank { waterResistance }
            else -> waterResistance
        },
        cameraRear = cameraRear,
        cameraFront = cameraFront,
        notes = freeMemo,
        audioSpecs = parsedAudio,
        watchSpecs = parsedWatch,
        pcSpecs = parsedPc,
    )
}
