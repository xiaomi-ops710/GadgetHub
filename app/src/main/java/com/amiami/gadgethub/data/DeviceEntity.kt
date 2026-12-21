package com.amiami.gadgethub.data

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class DeviceCategory(val label: String) {
    SMARTPHONE("スマホ"),
    TABLET("タブレット"),
    CANDIDATE("検討候補");

    companion object {
        fun fromName(raw: String): DeviceCategory =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: SMARTPHONE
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
    val updatedAt: Long = System.currentTimeMillis(),
) {
    val categoryEnum: DeviceCategory
        get() = DeviceCategory.fromName(category)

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
) {
    val cameraSummary: String
        get() = formatCameraSummary(cameraRear, cameraFront)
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

fun DeviceEntity.toCompareSpecDraft(): CompareSpecDraft = CompareSpecDraft(
    name = name,
    displaySpec = displaySpec,
    soc = soc,
    memoryStorage = memoryStorage,
    battery = battery,
    charging = charging,
    weight = weight,
    felicaSupport = felicaSupport,
    speaker = speaker,
    osRom = osRom,
    referencePrice = referencePrice,
    simInfo = simInfo,
    waterResistance = waterResistance,
    cameraRear = cameraRear,
    cameraFront = cameraFront,
    notes = freeMemo,
)
