package com.amiami.gadgethub.data

import androidx.compose.runtime.Immutable
import com.amiami.gadgethub.util.DeviceDetailSpecSplitter
import org.json.JSONArray
import org.json.JSONObject

enum class PcSubtype(val label: String, val shortLabel: String) {
    LAPTOP("ノートPC", "ノートPC"),
    TWO_IN_ONE("2-in-1", "2-in-1"),
    GAMING_LAPTOP("ゲーミングノート", "ゲーミングノート"),
    DESKTOP_TOWER("デスクトップ（タワー）", "タワーPC"),
    DESKTOP_SFF("省スペースデスクトップ（SFF）", "SFF"),
    ALL_IN_ONE("一体型PC（All-in-One）", "一体型PC"),
    MINI_PC("ミニPC", "ミニPC"),
    PORTABLE_GAMING("ポータブルゲーミングPC", "ポータブルPC"),
    ;

    val isLaptopClass: Boolean
        get() = this == LAPTOP || this == TWO_IN_ONE || this == GAMING_LAPTOP || this == PORTABLE_GAMING

    val isDesktopClass: Boolean
        get() = this == DESKTOP_TOWER || this == DESKTOP_SFF || this == ALL_IN_ONE

    val isMiniPcClass: Boolean
        get() = this == MINI_PC

    val hasBuiltInDisplay: Boolean
        get() = this == LAPTOP || this == TWO_IN_ONE || this == GAMING_LAPTOP || this == ALL_IN_ONE || this == PORTABLE_GAMING

    companion object {
        fun fromRaw(raw: String?): PcSubtype? {
            val trimmed = raw?.trim().orEmpty()
            if (trimmed.isEmpty()) return null
            val lower = trimmed.lowercase()
            return entries.firstOrNull {
                it.name.equals(trimmed, ignoreCase = true) ||
                    it.label.equals(trimmed, ignoreCase = true) ||
                    it.shortLabel.equals(trimmed, ignoreCase = true)
            } ?: when {
                lower.contains("ミニ") || lower.contains("mini pc") || lower.contains("minipc") ||
                    lower.contains("nuc") || lower.contains("mac mini") || lower.contains("mac studio") -> MINI_PC
                lower.contains("ポータブル") || lower.contains("handheld") || lower.contains("ally") ||
                    lower.contains("steam deck") || lower.contains("legion go") -> PORTABLE_GAMING
                lower.contains("一体型") || lower.contains("all-in-one") || lower.contains("aio") ||
                    lower.contains("imac") -> ALL_IN_ONE
                lower.contains("sff") || lower.contains("省スペース") || lower.contains("slim") -> DESKTOP_SFF
                lower.contains("タワー") || lower.contains("デスクトップ") || lower.contains("desktop") ||
                    lower.contains("tower") -> DESKTOP_TOWER
                lower.contains("2-in-1") || lower.contains("2in1") || lower.contains("コンバーチブル") ||
                    lower.contains("convertible") -> TWO_IN_ONE
                lower.contains("ゲーミング") || lower.contains("gaming") -> GAMING_LAPTOP
                lower.contains("ノート") || lower.contains("laptop") || lower.contains("notebook") ||
                    lower.contains("macbook") || lower.contains("thinkpad") -> LAPTOP
                else -> null
            }
        }
    }
}

enum class PcGpuType(val label: String, val shortLabel: String) {
    UNSET("未設定", ""),
    INTEGRATED("内蔵（iGPU）", "iGPU"),
    DEDICATED("外付け専用（dGPU）", "dGPU"),
    HYBRID("両方（iGPU + dGPU）", "iGPU+dGPU"),
    EGPU_DOCK("eGPUドック併用", "eGPU併用"),
    ;

    companion object {
        fun fromRaw(raw: String?): PcGpuType {
            val trimmed = raw?.trim().orEmpty()
            if (trimmed.isEmpty()) return UNSET
            val lower = trimmed.lowercase()
            return entries.firstOrNull {
                it.name.equals(trimmed, ignoreCase = true) ||
                    it.label.equals(trimmed, ignoreCase = true) ||
                    it.shortLabel.equals(trimmed, ignoreCase = true)
            } ?: when {
                lower.contains("egpu") || lower.contains("ドック") -> EGPU_DOCK
                lower.contains("両方") || lower.contains("hybrid") || lower.contains("mux") || lower.contains("optimus") -> HYBRID
                lower.contains("専用") || lower.contains("dgpu") || lower.contains("discrete") || lower.contains("外付け") -> DEDICATED
                lower.contains("内蔵") || lower.contains("igpu") || lower.contains("integrated") || lower.contains("apu") -> INTEGRATED
                else -> UNSET
            }
        }
    }
}

enum class PcMemoryUpgradeability(val label: String, val shortLabel: String) {
    UNSET("未設定", ""),
    UPGRADEABLE("換装可（SO-DIMM/DIMM）", "換装可"),
    SOLDERED("オンボード固定", "オンボード固定"),
    PARTIAL("一部可", "一部増設可"),
    ;

    companion object {
        fun fromRaw(raw: String?): PcMemoryUpgradeability {
            val trimmed = raw?.trim().orEmpty()
            if (trimmed.isEmpty()) return UNSET
            val lower = trimmed.lowercase()
            return entries.firstOrNull {
                it.name.equals(trimmed, ignoreCase = true) ||
                    it.label.equals(trimmed, ignoreCase = true) ||
                    it.shortLabel.equals(trimmed, ignoreCase = true)
            } ?: when {
                lower.contains("一部") || lower.contains("partial") -> PARTIAL
                lower.contains("オンボード") || lower.contains("固定") || lower.contains("solder") ||
                    lower.contains("ユニファイド") || lower.contains("unified") || lower.contains("不可") -> SOLDERED
                lower.contains("換装") || lower.contains("増設") || lower.contains("dimm") ||
                    lower.contains("upgrade") || lower.contains("可") -> UPGRADEABLE
                else -> UNSET
            }
        }
    }
}

enum class PcDisplayPanelType(val label: String) {
    IPS("IPS"),
    OLED("OLED"),
    MINI_LED("Mini-LED"),
    VA("VA"),
    TN("TN"),
    ;

    companion object {
        fun fromRaw(raw: String?): PcDisplayPanelType? {
            val trimmed = raw?.trim().orEmpty()
            if (trimmed.isEmpty()) return null
            val lower = trimmed.lowercase()
            return entries.firstOrNull {
                it.name.equals(trimmed, ignoreCase = true) || it.label.equals(trimmed, ignoreCase = true)
            } ?: when {
                lower.contains("mini-led") || lower.contains("miniled") || lower.contains("liquid retina xdr") -> MINI_LED
                lower.contains("oled") || lower.contains("有機el") || lower.contains("amoled") -> OLED
                lower.contains("ips") || lower.contains("liquid retina") || lower.contains("igzo") -> IPS
                lower.contains("va") -> VA
                lower.contains("tn") -> TN
                else -> null
            }
        }
    }
}

enum class PcDisplayFinish(val label: String) {
    UNSET("未設定"),
    GLOSSY("光沢"),
    MATTE("非光沢（ノングレア）"),
    ;

    companion object {
        fun fromRaw(raw: String?): PcDisplayFinish {
            val trimmed = raw?.trim().orEmpty()
            if (trimmed.isEmpty()) return UNSET
            val lower = trimmed.lowercase()
            return entries.firstOrNull {
                it.name.equals(trimmed, ignoreCase = true) || it.label.equals(trimmed, ignoreCase = true)
            } ?: when {
                lower.contains("非光沢") || lower.contains("ノングレア") || lower.contains("アンチグレア") ||
                    lower.contains("matte") || lower.contains("anti-glare") -> MATTE
                lower.contains("光沢") || lower.contains("グレア") || lower.contains("glossy") -> GLOSSY
                else -> UNSET
            }
        }
    }
}

enum class PcWifiStandard(val label: String) {
    UNSET("未設定"),
    WIFI_5("Wi-Fi 5"),
    WIFI_6("Wi-Fi 6"),
    WIFI_6E("Wi-Fi 6E"),
    WIFI_7("Wi-Fi 7"),
    ;

    companion object {
        fun fromRaw(raw: String?): PcWifiStandard {
            val trimmed = raw?.trim().orEmpty()
            if (trimmed.isEmpty()) return UNSET
            val lower = trimmed.lowercase()
            return entries.firstOrNull {
                it.name.equals(trimmed, ignoreCase = true) || it.label.equals(trimmed, ignoreCase = true)
            } ?: when {
                lower.contains("7") || lower.contains("be") -> WIFI_7
                lower.contains("6e") -> WIFI_6E
                lower.contains("6") || lower.contains("ax") -> WIFI_6
                lower.contains("5") || lower.contains("ac") -> WIFI_5
                else -> UNSET
            }
        }
    }
}

enum class PcWiredLan(val label: String) {
    UNSET("未設定"),
    NONE("なし"),
    GBE_1("1GbE"),
    GBE_2_5("2.5GbE"),
    GBE_5("5GbE"),
    GBE_10("10GbE"),
    ;

    companion object {
        fun fromRaw(raw: String?): PcWiredLan {
            val trimmed = raw?.trim().orEmpty()
            if (trimmed.isEmpty()) return UNSET
            val lower = trimmed.lowercase()
            return entries.firstOrNull {
                it.name.equals(trimmed, ignoreCase = true) || it.label.equals(trimmed, ignoreCase = true)
            } ?: when {
                lower.contains("10g") -> GBE_10
                lower.contains("5g") -> GBE_5
                lower.contains("2.5g") || lower.contains("2500") -> GBE_2_5
                lower.contains("1g") || lower.contains("1000") || lower.contains("rj45") || lower.contains("gigabit") -> GBE_1
                lower.contains("なし") || lower.contains("非対応") || lower == "none" -> NONE
                else -> UNSET
            }
        }
    }
}

enum class PcFormFactor(val label: String) {
    UNSET("未設定"),
    ATX("ATX"),
    MICRO_ATX("Micro-ATX"),
    MINI_ITX("Mini-ITX"),
    PROPRIETARY("専用 / 独自"),
    ;

    companion object {
        fun fromRaw(raw: String?): PcFormFactor {
            val trimmed = raw?.trim().orEmpty()
            if (trimmed.isEmpty()) return UNSET
            val lower = trimmed.lowercase()
            return entries.firstOrNull {
                it.name.equals(trimmed, ignoreCase = true) || it.label.equals(trimmed, ignoreCase = true)
            } ?: when {
                lower.contains("mini-itx") || lower.contains("mini itx") || lower == "itx" -> MINI_ITX
                lower.contains("micro") || lower.contains("m-atx") || lower.contains("matx") -> MICRO_ATX
                lower.contains("atx") -> ATX
                lower.contains("独自") || lower.contains("専用") || lower.contains("proprietary") -> PROPRIETARY
                else -> UNSET
            }
        }
    }
}

enum class PcOsType(val label: String) {
    WIN_11_HOME("Windows 11 Home"),
    WIN_11_PRO("Windows 11 Pro"),
    MACOS("macOS"),
    LINUX("Linux"),
    CHROME_OS("ChromeOS"),
    BAREBONE("OSなし（ベアボーン）"),
    ;

    companion object {
        fun fromRaw(raw: String?): PcOsType? {
            val trimmed = raw?.trim().orEmpty()
            if (trimmed.isEmpty()) return null
            val lower = trimmed.lowercase()
            return entries.firstOrNull {
                it.name.equals(trimmed, ignoreCase = true) || it.label.equals(trimmed, ignoreCase = true)
            } ?: when {
                lower.contains("windows 11 pro") || lower.contains("win 11 pro") || lower.contains("win11 pro") -> WIN_11_PRO
                lower.contains("windows 11") || lower.contains("win 11") || lower.contains("win11") || lower.contains("windows") -> WIN_11_HOME
                lower.contains("macos") || lower.contains("mac os") -> MACOS
                lower.contains("linux") || lower.contains("ubuntu") || lower.contains("fedora") || lower.contains("steamos") -> LINUX
                lower.contains("chrome") -> CHROME_OS
                lower.contains("ベアボーン") || lower.contains("barebone") || lower.contains("osなし") -> BAREBONE
                else -> null
            }
        }
    }
}

enum class PcKeyboardLayout(val label: String) {
    UNSET("未設定"),
    JIS("JIS配列"),
    US("US配列"),
    ;

    companion object {
        fun fromRaw(raw: String?): PcKeyboardLayout {
            val trimmed = raw?.trim().orEmpty()
            if (trimmed.isEmpty()) return UNSET
            val lower = trimmed.lowercase()
            return entries.firstOrNull {
                it.name.equals(trimmed, ignoreCase = true) || it.label.equals(trimmed, ignoreCase = true)
            } ?: when {
                lower.contains("jis") || lower.contains("日本語") -> JIS
                lower.contains("us") || lower.contains("英語") || lower.contains("ansi") -> US
                else -> UNSET
            }
        }
    }
}

enum class PcBiometrics(val label: String) {
    UNSET("未設定"),
    FINGERPRINT("指紋"),
    FACE_IR("顔（IR）"),
    BOTH("指紋 + 顔（IR）"),
    NONE("なし"),
    ;

    companion object {
        fun fromRaw(raw: String?): PcBiometrics {
            val trimmed = raw?.trim().orEmpty()
            if (trimmed.isEmpty()) return UNSET
            val lower = trimmed.lowercase()
            return entries.firstOrNull {
                it.name.equals(trimmed, ignoreCase = true) || it.label.equals(trimmed, ignoreCase = true)
            } ?: when {
                (lower.contains("指紋") || lower.contains("fingerprint") || lower.contains("touch id")) &&
                    (lower.contains("顔") || lower.contains("ir") || lower.contains("face")) -> BOTH
                lower.contains("指紋") || lower.contains("fingerprint") || lower.contains("touch id") -> FINGERPRINT
                lower.contains("顔") || lower.contains("ir") || lower.contains("face") || lower.contains("hello") -> FACE_IR
                lower.contains("なし") || lower == "none" -> NONE
                else -> UNSET
            }
        }
    }
}

enum class PcChargingType(val label: String) {
    UNSET("未設定"),
    USB_PD("USB PD"),
    PROPRIETARY_AC("専用AC"),
    BOTH("USB PD + 専用AC"),
    ;

    companion object {
        fun fromRaw(raw: String?): PcChargingType {
            val trimmed = raw?.trim().orEmpty()
            if (trimmed.isEmpty()) return UNSET
            val lower = trimmed.lowercase()
            return entries.firstOrNull {
                it.name.equals(trimmed, ignoreCase = true) || it.label.equals(trimmed, ignoreCase = true)
            } ?: when {
                (lower.contains("pd") || lower.contains("usb")) &&
                    (lower.contains("専用") || lower.contains("dc") || lower.contains("magsafe")) -> BOTH
                lower.contains("pd") || lower.contains("usb-c") -> USB_PD
                lower.contains("専用") || lower.contains("ac") || lower.contains("dc") -> PROPRIETARY_AC
                else -> UNSET
            }
        }
    }
}

enum class PcCoolingType(val label: String) {
    UNSET("未設定"),
    AIR("空冷"),
    AIO_LIQUID("簡易水冷"),
    VAPOR_CHAMBER("ベイパーチャンバー"),
    FANLESS("ファンレス"),
    ;

    companion object {
        fun fromRaw(raw: String?): PcCoolingType {
            val trimmed = raw?.trim().orEmpty()
            if (trimmed.isEmpty()) return UNSET
            val lower = trimmed.lowercase()
            return entries.firstOrNull {
                it.name.equals(trimmed, ignoreCase = true) || it.label.equals(trimmed, ignoreCase = true)
            } ?: when {
                lower.contains("ファンレス") || lower.contains("fanless") -> FANLESS
                lower.contains("ベイパー") || lower.contains("vapor") -> VAPOR_CHAMBER
                lower.contains("水冷") || lower.contains("liquid") || lower.contains("aio") -> AIO_LIQUID
                lower.contains("空冷") || lower.contains("ファン") || lower.contains("air") -> AIR
                else -> UNSET
            }
        }
    }
}

enum class PcBodyMaterial(val label: String) {
    UNSET("未設定"),
    ALUMINUM("アルミ"),
    MAGNESIUM("マグネシウム合金"),
    GLASS_STEEL("強化ガラス・スチール"),
    RESIN("樹脂"),
    ;

    companion object {
        fun fromRaw(raw: String?): PcBodyMaterial {
            val trimmed = raw?.trim().orEmpty()
            if (trimmed.isEmpty()) return UNSET
            val lower = trimmed.lowercase()
            return entries.firstOrNull {
                it.name.equals(trimmed, ignoreCase = true) || it.label.equals(trimmed, ignoreCase = true)
            } ?: when {
                lower.contains("マグネシウム") || lower.contains("カーボン") || lower.contains("magnesium") -> MAGNESIUM
                lower.contains("ガラス") || lower.contains("スチール") || lower.contains("glass") || lower.contains("steel") -> GLASS_STEEL
                lower.contains("アルミ") || lower.contains("aluminum") || lower.contains("aluminium") -> ALUMINUM
                lower.contains("樹脂") || lower.contains("プラスチック") || lower.contains("resin") || lower.contains("plastic") -> RESIN
                else -> UNSET
            }
        }
    }
}

object PcPortPresets {
    val standardPorts: List<String> = listOf(
        "USB-A",
        "USB-C",
        "USB4",
        "Thunderbolt 4",
        "Thunderbolt 5",
        "OCuLink",
        "HDMI",
        "DisplayPort",
        "SDカード",
        "microSD",
        "3.5mmオーディオ",
        "USB PD給電",
        "DP Alt Mode",
    )

    fun normalizeList(rawPorts: List<String>): List<String> {
        val seen = linkedSetOf<String>()
        val result = mutableListOf<String>()
        rawPorts.forEach { raw ->
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) return@forEach
            val lower = trimmed.lowercase()
            val matched = standardPorts.firstOrNull { it.equals(trimmed, ignoreCase = true) }
                ?: when {
                    lower.contains("thunderbolt 5") || lower == "tb5" -> "Thunderbolt 5"
                    lower.contains("thunderbolt 4") || lower.contains("thunderbolt") || lower == "tb4" -> "Thunderbolt 4"
                    lower.contains("usb4") || lower.contains("usb 4") -> "USB4"
                    lower.contains("oculink") -> "OCuLink"
                    lower.contains("displayport") || lower == "dp" -> "DisplayPort"
                    lower.contains("hdmi") -> "HDMI"
                    lower.contains("microsd") || lower.contains("micro sd") -> "microSD"
                    lower.contains("sd") && !lower.contains("ssd") -> "SDカード"
                    lower.contains("オーディオ") || lower.contains("3.5mm") || lower.contains("イヤホンジャック") -> "3.5mmオーディオ"
                    lower.contains("dp alt") -> "DP Alt Mode"
                    lower.contains("pd") -> "USB PD給電"
                    lower.contains("usb-c") || lower.contains("type-c") -> "USB-C"
                    lower.contains("usb-a") || lower.contains("type-a") -> "USB-A"
                    else -> trimmed
                }
            val key = matched.lowercase()
            if (seen.add(key)) {
                result += matched
            }
        }
        return result
    }
}

enum class PcSpecIconKey {
    LAPTOP,
    COMPUTER,
    MEMORY,
    GPU,
    SPEED,
    STORAGE,
    MONITOR,
    WIFI,
    LAN,
    USB,
    CABLE,
    BOLT,
    BATTERY,
    KEYBOARD,
    FINGERPRINT,
    COOLING,
    SCALE,
    BUILD,
    EVENT,
}

data class PcSpecDisplayItem(
    val key: String,
    val label: String,
    val value: String,
    val iconKey: PcSpecIconKey,
)

/**
 * Rich, fully optional PC specification model (Laptop / Desktop / Mini PC / All-in-One / Handheld PC)
 * serialized into [DeviceEntity.categorySpecsJson] with `"type": "PC"`.
 */
@Immutable
data class PcSpecs(
    // Classification & Identification
    val subtype: String = "",
    val skuModelNumber: String = "",
    val isCustomBuild: Boolean? = null,
    val releaseYear: String = "",
    // CPU / NPU / GPU
    val cpuModel: String = "",
    val cpuCoresThreads: String = "",
    val cpuMaxClockGhz: String = "",
    val cpuTdpWatts: String = "",
    val npuTops: String = "",
    val gpuType: String = "",
    val gpuModel: String = "",
    val gpuVram: String = "",
    val gpuTgpWatts: String = "",
    // Memory, Storage & Motherboard
    val memoryCapacityGb: String = "",
    val memoryType: String = "",
    val memorySpeedMt: String = "",
    val memoryUpgradeability: String = "",
    val memorySlotsMemo: String = "",
    val storageSummary: String = "",
    val storageInterfaceSlots: String = "",
    val motherboardChipset: String = "",
    // Display (Laptop / AiO / Portable Gaming PC)
    val displaySizeInch: String = "",
    val displayResolution: String = "",
    val displayAspectRatio: String = "",
    val displayPanelType: String = "",
    val displayRefreshRateHz: String = "",
    val displayBrightnessNits: String = "",
    val displayColorGamut: String = "",
    val displayFinish: String = "",
    val displayTouch: Boolean? = null,
    // Connectivity, Ports & Expansion
    val wifiStandard: String = "",
    val bluetoothVersion: String = "",
    val wiredLan: String = "",
    val wiredLanNote: String = "",
    val ports: List<String> = emptyList(),
    val portsDetailNote: String = "",
    val pcieExpansionNote: String = "",
    val caseFormFactor: String = "",
    // OS, Input, Camera, Power & Cooling
    val osType: String = "",
    val dualBootMemo: String = "",
    val keyboardLayout: String = "",
    val keyboardBacklight: Boolean? = null,
    val keyboardNumpad: Boolean? = null,
    val biometrics: String = "",
    val webcamResolution: String = "",
    val batteryCapacityWh: String = "",
    val batteryLifeNote: String = "",
    val chargingMethod: String = "",
    val psuAdapterSpec: String = "",
    val coolingType: String = "",
    val speakerMicMemo: String = "",
    // Physical & Upgrade Notes
    val dimensionsMm: String = "",
    val weightLabel: String = "",
    val bodyMaterial: String = "",
    val upgradeHistoryMemo: String = "",
) : CategorySpecs {

    val subtypeEnum: PcSubtype?
        get() = PcSubtype.fromRaw(subtype)

    val gpuTypeEnum: PcGpuType
        get() = PcGpuType.fromRaw(gpuType)

    val memoryUpgradeabilityEnum: PcMemoryUpgradeability
        get() = PcMemoryUpgradeability.fromRaw(memoryUpgradeability)

    val displayPanelTypeEnum: PcDisplayPanelType?
        get() = PcDisplayPanelType.fromRaw(displayPanelType)

    val displayFinishEnum: PcDisplayFinish
        get() = PcDisplayFinish.fromRaw(displayFinish)

    val wifiStandardEnum: PcWifiStandard
        get() = PcWifiStandard.fromRaw(wifiStandard)

    val wiredLanEnum: PcWiredLan
        get() = PcWiredLan.fromRaw(wiredLan)

    val caseFormFactorEnum: PcFormFactor
        get() = PcFormFactor.fromRaw(caseFormFactor)

    val osTypeEnum: PcOsType?
        get() = PcOsType.fromRaw(osType)

    val keyboardLayoutEnum: PcKeyboardLayout
        get() = PcKeyboardLayout.fromRaw(keyboardLayout)

    val biometricsEnum: PcBiometrics
        get() = PcBiometrics.fromRaw(biometrics)

    val chargingMethodEnum: PcChargingType
        get() = PcChargingType.fromRaw(chargingMethod)

    val coolingTypeEnum: PcCoolingType
        get() = PcCoolingType.fromRaw(coolingType)

    val bodyMaterialEnum: PcBodyMaterial
        get() = PcBodyMaterial.fromRaw(bodyMaterial)

    val subtypeLabel: String
        get() = subtypeEnum?.label ?: DeviceDetailSpecSplitter.cleanValue(subtype)

    val subtypeShortLabel: String
        get() = subtypeEnum?.shortLabel ?: DeviceDetailSpecSplitter.cleanValue(subtype)

    val gpuTypeLabel: String
        get() = when {
            gpuTypeEnum != PcGpuType.UNSET -> gpuTypeEnum.label
            else -> DeviceDetailSpecSplitter.cleanValue(gpuType)
        }

    val memoryUpgradeabilityLabel: String
        get() = when {
            memoryUpgradeabilityEnum != PcMemoryUpgradeability.UNSET -> memoryUpgradeabilityEnum.label
            else -> DeviceDetailSpecSplitter.cleanValue(memoryUpgradeability)
        }

    val displayPanelLabel: String
        get() = displayPanelTypeEnum?.label ?: DeviceDetailSpecSplitter.cleanValue(displayPanelType)

    val displayFinishLabel: String
        get() = when {
            displayFinishEnum != PcDisplayFinish.UNSET -> displayFinishEnum.label
            else -> DeviceDetailSpecSplitter.cleanValue(displayFinish)
        }

    val wifiLabel: String
        get() = when {
            wifiStandardEnum != PcWifiStandard.UNSET -> wifiStandardEnum.label
            else -> DeviceDetailSpecSplitter.cleanValue(wifiStandard)
        }

    val wiredLanLabel: String
        get() = when {
            wiredLanEnum != PcWiredLan.UNSET -> wiredLanEnum.label
            else -> DeviceDetailSpecSplitter.cleanValue(wiredLan)
        }

    val osLabel: String
        get() = osTypeEnum?.label ?: DeviceDetailSpecSplitter.cleanValue(osType)

    val keyboardLayoutLabel: String
        get() = when {
            keyboardLayoutEnum != PcKeyboardLayout.UNSET -> keyboardLayoutEnum.label
            else -> DeviceDetailSpecSplitter.cleanValue(keyboardLayout)
        }

    val biometricsLabel: String
        get() = when {
            biometricsEnum != PcBiometrics.UNSET -> biometricsEnum.label
            else -> DeviceDetailSpecSplitter.cleanValue(biometrics)
        }

    val chargingLabel: String
        get() = when {
            chargingMethodEnum != PcChargingType.UNSET -> chargingMethodEnum.label
            else -> DeviceDetailSpecSplitter.cleanValue(chargingMethod)
        }

    val coolingLabel: String
        get() = when {
            coolingTypeEnum != PcCoolingType.UNSET -> coolingTypeEnum.label
            else -> DeviceDetailSpecSplitter.cleanValue(coolingType)
        }

    val bodyMaterialLabel: String
        get() = when {
            bodyMaterialEnum != PcBodyMaterial.UNSET -> bodyMaterialEnum.label
            else -> DeviceDetailSpecSplitter.cleanValue(bodyMaterial)
        }

    val caseFormFactorLabel: String
        get() = when {
            caseFormFactorEnum != PcFormFactor.UNSET -> caseFormFactorEnum.label
            else -> DeviceDetailSpecSplitter.cleanValue(caseFormFactor)
        }

    fun formatCpuSummary(fallbackSoc: String = ""): String {
        val model = DeviceDetailSpecSplitter.cleanValue(cpuModel)
            .ifEmpty { DeviceDetailSpecSplitter.cleanValue(fallbackSoc) }
        val cores = DeviceDetailSpecSplitter.cleanValue(cpuCoresThreads)
        return when {
            model.isNotEmpty() && cores.isNotEmpty() -> "$model（$cores）"
            model.isNotEmpty() -> model
            else -> cores
        }
    }

    fun formatCompactCpuLabel(fallbackSoc: String = ""): String =
        DeviceDetailSpecSplitter.cleanValue(cpuModel)
            .ifEmpty { DeviceDetailSpecSplitter.cleanValue(fallbackSoc) }

    fun formatGpuSummary(): String {
        val model = DeviceDetailSpecSplitter.cleanValue(gpuModel)
        val vram = DeviceDetailSpecSplitter.cleanValue(gpuVram)
        val typeShort = gpuTypeEnum.takeIf { it != PcGpuType.UNSET }?.shortLabel.orEmpty()
        return when {
            model.isNotEmpty() && vram.isNotEmpty() -> "$model ($vram)"
            model.isNotEmpty() -> model
            typeShort.isNotEmpty() -> gpuTypeLabel
            else -> ""
        }
    }

    fun formatMemorySummary(fallbackMemoryStorage: String = ""): String {
        val cap = normalizeUnit(memoryCapacityGb, "GB")
        val type = DeviceDetailSpecSplitter.cleanValue(memoryType)
        val speed = normalizeUnit(memorySpeedMt, "MT/s")
        val parts = buildList {
            if (cap.isNotEmpty()) add(cap)
            if (type.isNotEmpty()) add(type)
            if (speed.isNotEmpty()) add(speed)
        }
        return if (parts.isNotEmpty()) {
            parts.joinToString(" ")
        } else {
            DeviceDetailSpecSplitter.cleanValue(fallbackMemoryStorage)
        }
    }

    fun formatCompactMemoryStorage(fallbackMemoryStorage: String = ""): String {
        val cap = normalizeUnit(memoryCapacityGb, "GB")
        val stor = DeviceDetailSpecSplitter.cleanValue(storageSummary)
        return when {
            cap.isNotEmpty() && stor.isNotEmpty() -> "$cap / $stor"
            cap.isNotEmpty() -> cap
            stor.isNotEmpty() -> stor
            else -> DeviceDetailSpecSplitter.cleanValue(fallbackMemoryStorage)
        }
    }

    fun formatDisplaySummary(fallbackDisplay: String = ""): String {
        val size = formatDisplaySizeLabel()
        val res = DeviceDetailSpecSplitter.cleanValue(displayResolution)
        val panel = displayPanelLabel
        val hz = normalizeUnit(displayRefreshRateHz, "Hz")
        val parts = buildList {
            if (size.isNotEmpty()) add(size)
            if (panel.isNotEmpty()) add(panel)
            if (res.isNotEmpty()) add(res)
            if (hz.isNotEmpty()) add(hz)
        }
        return if (parts.isNotEmpty()) {
            parts.joinToString(" · ")
        } else {
            DeviceDetailSpecSplitter.cleanValue(fallbackDisplay)
        }
    }

    fun formatDisplaySizeLabel(): String {
        val cleaned = DeviceDetailSpecSplitter.cleanValue(displaySizeInch)
        if (cleaned.isEmpty()) return ""
        return if (cleaned.all { it.isDigit() || it == '.' }) "${cleaned}インチ" else cleaned
    }

    fun formatPortsSummary(maxItems: Int = 5): String {
        val normalized = PcPortPresets.normalizeList(ports)
        val detail = DeviceDetailSpecSplitter.cleanValue(portsDetailNote)
        return when {
            normalized.isNotEmpty() -> {
                val base = if (normalized.size <= maxItems) {
                    normalized.joinToString(" / ")
                } else {
                    normalized.take(maxItems).joinToString(" / ") + " +${normalized.size - maxItems}"
                }
                if (detail.isNotEmpty() && maxItems >= 6) "$base（$detail）" else base
            }
            detail.isNotEmpty() -> detail
            else -> ""
        }
    }

    fun formatWirelessSummary(): String {
        val parts = buildList {
            wifiLabel.takeIf { it.isNotEmpty() }?.let { add(it) }
            val bt = DeviceDetailSpecSplitter.cleanValue(bluetoothVersion)
            if (bt.isNotEmpty()) {
                add(if (bt.startsWith("BT", true) || bt.startsWith("Bluetooth", true)) bt else "BT $bt")
            }
            wiredLanLabel.takeIf { it.isNotEmpty() && wiredLanEnum != PcWiredLan.NONE }?.let { add("LAN $it") }
        }
        return parts.joinToString(" · ")
    }

    fun formatPowerOrBatterySummary(fallbackBattery: String = "", fallbackCharging: String = ""): String {
        val wh = normalizeUnit(batteryCapacityWh, "Wh")
        val life = DeviceDetailSpecSplitter.cleanValue(batteryLifeNote)
        val psu = DeviceDetailSpecSplitter.cleanValue(psuAdapterSpec)
        val chg = chargingLabel
        val parts = buildList {
            if (wh.isNotEmpty()) add(wh)
            if (life.isNotEmpty()) add(life)
            if (psu.isNotEmpty()) add(psu)
            if (chg.isNotEmpty() && size < 2) add(chg)
        }
        return if (parts.isNotEmpty()) {
            parts.joinToString(" · ")
        } else {
            listOfNotNull(
                DeviceDetailSpecSplitter.cleanValue(fallbackBattery).takeIf { it.isNotEmpty() },
                DeviceDetailSpecSplitter.cleanValue(fallbackCharging).takeIf { it.isNotEmpty() },
            ).joinToString(" · ")
        }
    }

    fun formatWeightSummary(fallbackWeight: String = ""): String {
        val w = DeviceDetailSpecSplitter.cleanValue(weightLabel)
            .ifEmpty { DeviceDetailSpecSplitter.cleanValue(fallbackWeight) }
        if (w.isEmpty()) return ""
        return if (w.all { it.isDigit() || it == '.' }) {
            val numeric = w.toDoubleOrNull()
            if (numeric != null && numeric < 20.0) "${w}kg" else "${w}g"
        } else {
            w
        }
    }

    fun formatFeatureBadges(): List<String> = buildList {
        if (isCustomBuild == true) add("自作 / カスタム")
        if (gpuTypeEnum == PcGpuType.DEDICATED || gpuTypeEnum == PcGpuType.HYBRID) add("専用GPU")
        if (gpuTypeEnum == PcGpuType.EGPU_DOCK) add("eGPU併用")
        if (memoryUpgradeabilityEnum == PcMemoryUpgradeability.UPGRADEABLE) add("メモリ換装可")
        if (displayTouch == true) add("タッチ対応")
        if (ports.any { it.equals("Thunderbolt 5", true) }) add("TB5")
        else if (ports.any { it.equals("Thunderbolt 4", true) }) add("TB4")
        else if (ports.any { it.equals("USB4", true) }) add("USB4")
        if (ports.any { it.equals("OCuLink", true) }) add("OCuLink")
        if (wifiStandardEnum == PcWifiStandard.WIFI_7) add("Wi-Fi 7")
        if (wiredLanEnum == PcWiredLan.GBE_2_5 || wiredLanEnum == PcWiredLan.GBE_5 || wiredLanEnum == PcWiredLan.GBE_10) {
            add(wiredLanEnum.label)
        }
    }

    fun formatHeroHeadline(fallbackOs: String = ""): String = when {
        subtypeShortLabel.isNotEmpty() && osLabel.isNotEmpty() -> "$subtypeShortLabel · $osLabel"
        subtypeLabel.isNotEmpty() -> subtypeLabel
        osLabel.isNotEmpty() -> osLabel
        fallbackOs.isNotBlank() -> fallbackOs.trim()
        else -> "パソコン"
    }

    fun formatCardSubtitle(fallbackSoc: String = "", fallbackMemoryStorage: String = ""): String {
        val parts = buildList {
            formatCompactCpuLabel(fallbackSoc).takeIf { it.isNotEmpty() }?.let { add(it) }
            formatCompactMemoryStorage(fallbackMemoryStorage).takeIf { it.isNotEmpty() }?.let { add(it) }
            if (size < 3) {
                formatGpuSummary().takeIf { it.isNotEmpty() }?.let { add(it) }
            }
            if (size < 3) {
                subtypeShortLabel.takeIf { it.isNotEmpty() }?.let { add(it) }
            }
        }
        return parts.take(3).joinToString(" · ")
    }

    fun buildPrimaryTiles(
        fallbackOs: String = "",
        fallbackSoc: String = "",
        fallbackMemoryStorage: String = "",
        fallbackDisplay: String = "",
        fallbackBattery: String = "",
        fallbackCharging: String = "",
        fallbackWeight: String = "",
    ): List<PcSpecDisplayItem> = buildList {
        val cpu = formatCompactCpuLabel(fallbackSoc)
        if (cpu.isNotEmpty()) {
            add(PcSpecDisplayItem("cpu", "CPU", cpu, PcSpecIconKey.MEMORY))
        }
        val gpu = formatGpuSummary()
        if (gpu.isNotEmpty()) {
            add(PcSpecDisplayItem("gpu", "GPU", gpu, PcSpecIconKey.GPU))
        }
        val memStor = formatCompactMemoryStorage(fallbackMemoryStorage)
        if (memStor.isNotEmpty()) {
            add(PcSpecDisplayItem("mem_storage", "メモリ / SSD", memStor, PcSpecIconKey.STORAGE))
        }
        val disp = formatDisplaySummary(fallbackDisplay)
        if (disp.isNotEmpty()) {
            add(PcSpecDisplayItem("display", "ディスプレイ", disp, PcSpecIconKey.MONITOR))
        }
        val portsStr = formatPortsSummary(maxItems = 3)
        if (portsStr.isNotEmpty()) {
            add(PcSpecDisplayItem("ports", "主要ポート", portsStr, PcSpecIconKey.USB))
        }
        val osVal = osLabel.ifEmpty { DeviceDetailSpecSplitter.cleanValue(fallbackOs) }
        if (osVal.isNotEmpty()) {
            add(PcSpecDisplayItem("os", "OS", osVal, PcSpecIconKey.COMPUTER))
        }
        val power = formatPowerOrBatterySummary(fallbackBattery, fallbackCharging)
        if (power.isNotEmpty()) {
            add(
                PcSpecDisplayItem(
                    "power",
                    if (subtypeEnum?.isDesktopClass == true || subtypeEnum?.isMiniPcClass == true) "電源" else "バッテリー / 電源",
                    power,
                    if (batteryCapacityWh.isNotBlank()) PcSpecIconKey.BATTERY else PcSpecIconKey.BOLT,
                ),
            )
        }
        val net = formatWirelessSummary()
        if (net.isNotEmpty()) {
            add(PcSpecDisplayItem("network", "通信 / LAN", net, PcSpecIconKey.WIFI))
        }
        val weight = formatWeightSummary(fallbackWeight)
        if (weight.isNotEmpty()) {
            add(PcSpecDisplayItem("weight", "重量", weight, PcSpecIconKey.SCALE))
        }
    }

    fun buildDetailedRows(
        fallbackOs: String = "",
        fallbackSoc: String = "",
        fallbackMemoryStorage: String = "",
        fallbackDisplay: String = "",
        fallbackBattery: String = "",
        fallbackCharging: String = "",
        fallbackWeight: String = "",
        fallbackModelNumber: String = "",
    ): List<PcSpecDisplayItem> = buildList {
        subtypeLabel.takeIf { it.isNotEmpty() }?.let {
            add(PcSpecDisplayItem("subtype", "タイプ", it, if (subtypeEnum?.isLaptopClass == true) PcSpecIconKey.LAPTOP else PcSpecIconKey.COMPUTER))
        }
        DeviceDetailSpecSplitter.cleanValue(skuModelNumber)
            .ifEmpty { DeviceDetailSpecSplitter.cleanValue(fallbackModelNumber) }
            .takeIf { it.isNotEmpty() }?.let {
                add(PcSpecDisplayItem("sku", "正式型番 / SKU", it, PcSpecIconKey.BUILD))
            }
        if (isCustomBuild == true) {
            add(PcSpecDisplayItem("custom_build", "構成種別", "自作PC / カスタム構成", PcSpecIconKey.BUILD))
        }
        formatCpuSummary(fallbackSoc).takeIf { it.isNotEmpty() }?.let {
            add(PcSpecDisplayItem("cpu", "CPU", it, PcSpecIconKey.MEMORY))
        }
        listOfNotNull(
            normalizeUnit(cpuMaxClockGhz, "GHz").takeIf { it.isNotEmpty() }?.let { "最大 $it" },
            normalizeUnit(cpuTdpWatts, "W").takeIf { it.isNotEmpty() }?.let { "TDP $it" },
            normalizeUnit(npuTops, "TOPS").takeIf { it.isNotEmpty() }?.let { "NPU $it" },
        ).joinToString(" · ").takeIf { it.isNotEmpty() }?.let {
            add(PcSpecDisplayItem("cpu_perf", "クロック / TDP / NPU", it, PcSpecIconKey.SPEED))
        }
        formatGpuSummary().takeIf { it.isNotEmpty() }?.let {
            val withTgp = normalizeUnit(gpuTgpWatts, "W").takeIf { t -> t.isNotEmpty() }?.let { t -> "$it · TGP $t" } ?: it
            add(PcSpecDisplayItem("gpu", "GPU", withTgp, PcSpecIconKey.GPU))
        }
        gpuTypeLabel.takeIf { it.isNotEmpty() && gpuModel.isNotBlank() }?.let {
            add(PcSpecDisplayItem("gpu_type", "GPU種別", it, PcSpecIconKey.GPU))
        }
        formatMemorySummary(fallbackMemoryStorage).takeIf { it.isNotEmpty() }?.let {
            add(PcSpecDisplayItem("memory", "メモリ", it, PcSpecIconKey.MEMORY))
        }
        listOfNotNull(
            memoryUpgradeabilityLabel.takeIf { it.isNotEmpty() },
            DeviceDetailSpecSplitter.cleanValue(memorySlotsMemo).takeIf { it.isNotEmpty() },
        ).joinToString(" · ").takeIf { it.isNotEmpty() }?.let {
            add(PcSpecDisplayItem("mem_upgrade", "メモリ増設・スロット", it, PcSpecIconKey.BUILD))
        }
        DeviceDetailSpecSplitter.cleanValue(storageSummary).takeIf { it.isNotEmpty() }?.let {
            add(PcSpecDisplayItem("storage", "ストレージ", it, PcSpecIconKey.STORAGE))
        }
        DeviceDetailSpecSplitter.cleanValue(storageInterfaceSlots).takeIf { it.isNotEmpty() }?.let {
            add(PcSpecDisplayItem("storage_slots", "ストレージ規格・空きスロット", it, PcSpecIconKey.STORAGE))
        }
        DeviceDetailSpecSplitter.cleanValue(motherboardChipset).takeIf { it.isNotEmpty() }?.let {
            add(PcSpecDisplayItem("motherboard", "マザーボード / チップセット", it, PcSpecIconKey.BUILD))
        }
        formatDisplaySummary(fallbackDisplay).takeIf { it.isNotEmpty() }?.let {
            add(PcSpecDisplayItem("display", "ディスプレイ", it, PcSpecIconKey.MONITOR))
        }
        listOfNotNull(
            DeviceDetailSpecSplitter.cleanValue(displayAspectRatio).takeIf { it.isNotEmpty() },
            normalizeUnit(displayBrightnessNits, "nits").takeIf { it.isNotEmpty() }?.let { "最大 $it" },
            DeviceDetailSpecSplitter.cleanValue(displayColorGamut).takeIf { it.isNotEmpty() },
            displayFinishLabel.takeIf { it.isNotEmpty() },
            displayTouch?.let { if (it) "タッチ対応" else "非タッチ" },
        ).joinToString(" · ").takeIf { it.isNotEmpty() }?.let {
            add(PcSpecDisplayItem("display_extra", "画面詳細（輝度・色域・表面）", it, PcSpecIconKey.MONITOR))
        }
        formatWirelessSummary().takeIf { it.isNotEmpty() }?.let {
            add(PcSpecDisplayItem("wireless", "無線 / 有線通信", it, PcSpecIconKey.WIFI))
        }
        DeviceDetailSpecSplitter.cleanValue(wiredLanNote).takeIf { it.isNotEmpty() }?.let {
            add(PcSpecDisplayItem("lan_note", "有線LAN詳細", it, PcSpecIconKey.LAN))
        }
        formatPortsSummary(maxItems = 12).takeIf { it.isNotEmpty() }?.let {
            add(PcSpecDisplayItem("ports", "主要ポート", it, PcSpecIconKey.USB))
        }
        listOfNotNull(
            caseFormFactorLabel.takeIf { it.isNotEmpty() },
            DeviceDetailSpecSplitter.cleanValue(pcieExpansionNote).takeIf { it.isNotEmpty() },
        ).joinToString(" · ").takeIf { it.isNotEmpty() }?.let {
            add(PcSpecDisplayItem("expansion", "フォームファクタ / PCIe拡張", it, PcSpecIconKey.CABLE))
        }
        listOfNotNull(
            osLabel.ifEmpty { DeviceDetailSpecSplitter.cleanValue(fallbackOs) }.takeIf { it.isNotEmpty() },
            DeviceDetailSpecSplitter.cleanValue(dualBootMemo).takeIf { it.isNotEmpty() },
        ).joinToString(" / ").takeIf { it.isNotEmpty() }?.let {
            add(PcSpecDisplayItem("os", "OS", it, PcSpecIconKey.COMPUTER))
        }
        listOfNotNull(
            keyboardLayoutLabel.takeIf { it.isNotEmpty() },
            keyboardBacklight?.let { if (it) "バックライトあり" else "バックライトなし" },
            keyboardNumpad?.let { if (it) "テンキーあり" else "テンキーなし" },
        ).joinToString(" · ").takeIf { it.isNotEmpty() }?.let {
            add(PcSpecDisplayItem("keyboard", "キーボード", it, PcSpecIconKey.KEYBOARD))
        }
        listOfNotNull(
            biometricsLabel.takeIf { it.isNotEmpty() },
            DeviceDetailSpecSplitter.cleanValue(webcamResolution).takeIf { it.isNotEmpty() }?.let { "Webカメラ $it" },
        ).joinToString(" · ").takeIf { it.isNotEmpty() }?.let {
            add(PcSpecDisplayItem("bio_cam", "生体認証 / Webカメラ", it, PcSpecIconKey.FINGERPRINT))
        }
        formatPowerOrBatterySummary(fallbackBattery, fallbackCharging).takeIf { it.isNotEmpty() }?.let {
            add(
                PcSpecDisplayItem(
                    "power",
                    if (subtypeEnum?.isDesktopClass == true || subtypeEnum?.isMiniPcClass == true) "電源ユニット / AC" else "バッテリー / 充電",
                    it,
                    if (batteryCapacityWh.isNotBlank()) PcSpecIconKey.BATTERY else PcSpecIconKey.BOLT,
                ),
            )
        }
        coolingLabel.takeIf { it.isNotEmpty() }?.let {
            add(PcSpecDisplayItem("cooling", "冷却方式", it, PcSpecIconKey.COOLING))
        }
        DeviceDetailSpecSplitter.cleanValue(speakerMicMemo).takeIf { it.isNotEmpty() }?.let {
            add(PcSpecDisplayItem("speaker_mic", "スピーカー / マイク", it, PcSpecIconKey.COMPUTER))
        }
        listOfNotNull(
            DeviceDetailSpecSplitter.cleanValue(dimensionsMm).takeIf { it.isNotEmpty() },
            formatWeightSummary(fallbackWeight).takeIf { it.isNotEmpty() },
            bodyMaterialLabel.takeIf { it.isNotEmpty() },
        ).joinToString(" · ").takeIf { it.isNotEmpty() }?.let {
            add(PcSpecDisplayItem("physical", "サイズ / 重量 / 素材", it, PcSpecIconKey.SCALE))
        }
        DeviceDetailSpecSplitter.cleanValue(upgradeHistoryMemo).takeIf { it.isNotEmpty() }?.let {
            add(PcSpecDisplayItem("upgrade_memo", "パーツ構成・換装履歴", it, PcSpecIconKey.BUILD))
        }
        DeviceDetailSpecSplitter.cleanValue(releaseYear).takeIf { it.isNotEmpty() }?.let {
            add(PcSpecDisplayItem("release_year", "発売年", it, PcSpecIconKey.EVENT))
        }
    }

    override fun filledFieldCount(): Int {
        var count = 0
        listOf(
            subtype, skuModelNumber, releaseYear, cpuModel, cpuCoresThreads, cpuMaxClockGhz,
            cpuTdpWatts, npuTops, gpuType, gpuModel, gpuVram, gpuTgpWatts,
            memoryCapacityGb, memoryType, memorySpeedMt, memoryUpgradeability, memorySlotsMemo,
            storageSummary, storageInterfaceSlots, motherboardChipset,
            displaySizeInch, displayResolution, displayAspectRatio, displayPanelType,
            displayRefreshRateHz, displayBrightnessNits, displayColorGamut, displayFinish,
            wifiStandard, bluetoothVersion, wiredLan, wiredLanNote, portsDetailNote,
            pcieExpansionNote, caseFormFactor, osType, dualBootMemo, keyboardLayout,
            biometrics, webcamResolution, batteryCapacityWh, batteryLifeNote, chargingMethod,
            psuAdapterSpec, coolingType, speakerMicMemo, dimensionsMm, weightLabel,
            bodyMaterial, upgradeHistoryMemo,
        ).forEach { if (it.isNotBlank()) count++ }
        if (ports.isNotEmpty()) count++
        if (isCustomBuild != null) count++
        if (displayTouch != null) count++
        if (keyboardBacklight != null) count++
        if (keyboardNumpad != null) count++
        return count
    }

    override fun isEmpty(): Boolean = filledFieldCount() == 0

    fun mergeWith(incoming: PcSpecs, overwriteAll: Boolean): PcSpecs {
        fun pickStr(existing: String, next: String): String {
            val clean = next.trim()
            if (clean.isEmpty()) return existing
            return if (overwriteAll || existing.isBlank()) clean else existing
        }
        fun pickBool(existing: Boolean?, next: Boolean?): Boolean? {
            if (next == null) return existing
            return if (overwriteAll || existing == null) next else existing
        }
        val mergedPorts = when {
            incoming.ports.isEmpty() -> ports
            overwriteAll || ports.isEmpty() -> PcPortPresets.normalizeList(incoming.ports)
            else -> PcPortPresets.normalizeList(ports + incoming.ports)
        }
        return PcSpecs(
            subtype = pickStr(subtype, incoming.subtype),
            skuModelNumber = pickStr(skuModelNumber, incoming.skuModelNumber),
            isCustomBuild = pickBool(isCustomBuild, incoming.isCustomBuild),
            releaseYear = pickStr(releaseYear, incoming.releaseYear),
            cpuModel = pickStr(cpuModel, incoming.cpuModel),
            cpuCoresThreads = pickStr(cpuCoresThreads, incoming.cpuCoresThreads),
            cpuMaxClockGhz = pickStr(cpuMaxClockGhz, incoming.cpuMaxClockGhz),
            cpuTdpWatts = pickStr(cpuTdpWatts, incoming.cpuTdpWatts),
            npuTops = pickStr(npuTops, incoming.npuTops),
            gpuType = pickStr(gpuType, incoming.gpuType),
            gpuModel = pickStr(gpuModel, incoming.gpuModel),
            gpuVram = pickStr(gpuVram, incoming.gpuVram),
            gpuTgpWatts = pickStr(gpuTgpWatts, incoming.gpuTgpWatts),
            memoryCapacityGb = pickStr(memoryCapacityGb, incoming.memoryCapacityGb),
            memoryType = pickStr(memoryType, incoming.memoryType),
            memorySpeedMt = pickStr(memorySpeedMt, incoming.memorySpeedMt),
            memoryUpgradeability = pickStr(memoryUpgradeability, incoming.memoryUpgradeability),
            memorySlotsMemo = pickStr(memorySlotsMemo, incoming.memorySlotsMemo),
            storageSummary = pickStr(storageSummary, incoming.storageSummary),
            storageInterfaceSlots = pickStr(storageInterfaceSlots, incoming.storageInterfaceSlots),
            motherboardChipset = pickStr(motherboardChipset, incoming.motherboardChipset),
            displaySizeInch = pickStr(displaySizeInch, incoming.displaySizeInch),
            displayResolution = pickStr(displayResolution, incoming.displayResolution),
            displayAspectRatio = pickStr(displayAspectRatio, incoming.displayAspectRatio),
            displayPanelType = pickStr(displayPanelType, incoming.displayPanelType),
            displayRefreshRateHz = pickStr(displayRefreshRateHz, incoming.displayRefreshRateHz),
            displayBrightnessNits = pickStr(displayBrightnessNits, incoming.displayBrightnessNits),
            displayColorGamut = pickStr(displayColorGamut, incoming.displayColorGamut),
            displayFinish = pickStr(displayFinish, incoming.displayFinish),
            displayTouch = pickBool(displayTouch, incoming.displayTouch),
            wifiStandard = pickStr(wifiStandard, incoming.wifiStandard),
            bluetoothVersion = pickStr(bluetoothVersion, incoming.bluetoothVersion),
            wiredLan = pickStr(wiredLan, incoming.wiredLan),
            wiredLanNote = pickStr(wiredLanNote, incoming.wiredLanNote),
            ports = mergedPorts,
            portsDetailNote = pickStr(portsDetailNote, incoming.portsDetailNote),
            pcieExpansionNote = pickStr(pcieExpansionNote, incoming.pcieExpansionNote),
            caseFormFactor = pickStr(caseFormFactor, incoming.caseFormFactor),
            osType = pickStr(osType, incoming.osType),
            dualBootMemo = pickStr(dualBootMemo, incoming.dualBootMemo),
            keyboardLayout = pickStr(keyboardLayout, incoming.keyboardLayout),
            keyboardBacklight = pickBool(keyboardBacklight, incoming.keyboardBacklight),
            keyboardNumpad = pickBool(keyboardNumpad, incoming.keyboardNumpad),
            biometrics = pickStr(biometrics, incoming.biometrics),
            webcamResolution = pickStr(webcamResolution, incoming.webcamResolution),
            batteryCapacityWh = pickStr(batteryCapacityWh, incoming.batteryCapacityWh),
            batteryLifeNote = pickStr(batteryLifeNote, incoming.batteryLifeNote),
            chargingMethod = pickStr(chargingMethod, incoming.chargingMethod),
            psuAdapterSpec = pickStr(psuAdapterSpec, incoming.psuAdapterSpec),
            coolingType = pickStr(coolingType, incoming.coolingType),
            speakerMicMemo = pickStr(speakerMicMemo, incoming.speakerMicMemo),
            dimensionsMm = pickStr(dimensionsMm, incoming.dimensionsMm),
            weightLabel = pickStr(weightLabel, incoming.weightLabel),
            bodyMaterial = pickStr(bodyMaterial, incoming.bodyMaterial),
            upgradeHistoryMemo = pickStr(upgradeHistoryMemo, incoming.upgradeHistoryMemo),
        )
    }

    companion object {
        private fun normalizeUnit(raw: String, unit: String): String {
            val cleaned = DeviceDetailSpecSplitter.cleanValue(raw)
            if (cleaned.isEmpty()) return ""
            return if (cleaned.all { it.isDigit() || it == '.' }) {
                "$cleaned$unit"
            } else {
                cleaned
            }
        }
    }
}

internal object PcSpecsCodec {
    private const val CURRENT_SCHEMA = 1
    const val TYPE_PC = "PC"

    fun encode(specs: PcSpecs): String? {
        if (specs.isEmpty()) return null
        val obj = JSONObject().apply {
            put("schema", CURRENT_SCHEMA)
            put("type", TYPE_PC)
            putIfNonBlank("subtype", specs.subtype)
            putIfNonBlank("skuModelNumber", specs.skuModelNumber)
            specs.isCustomBuild?.let { put("isCustomBuild", it) }
            putIfNonBlank("releaseYear", specs.releaseYear)
            putIfNonBlank("cpuModel", specs.cpuModel)
            putIfNonBlank("cpuCoresThreads", specs.cpuCoresThreads)
            putIfNonBlank("cpuMaxClockGhz", specs.cpuMaxClockGhz)
            putIfNonBlank("cpuTdpWatts", specs.cpuTdpWatts)
            putIfNonBlank("npuTops", specs.npuTops)
            putIfNonBlank("gpuType", specs.gpuType)
            putIfNonBlank("gpuModel", specs.gpuModel)
            putIfNonBlank("gpuVram", specs.gpuVram)
            putIfNonBlank("gpuTgpWatts", specs.gpuTgpWatts)
            putIfNonBlank("memoryCapacityGb", specs.memoryCapacityGb)
            putIfNonBlank("memoryType", specs.memoryType)
            putIfNonBlank("memorySpeedMt", specs.memorySpeedMt)
            putIfNonBlank("memoryUpgradeability", specs.memoryUpgradeability)
            putIfNonBlank("memorySlotsMemo", specs.memorySlotsMemo)
            putIfNonBlank("storageSummary", specs.storageSummary)
            putIfNonBlank("storageInterfaceSlots", specs.storageInterfaceSlots)
            putIfNonBlank("motherboardChipset", specs.motherboardChipset)
            putIfNonBlank("displaySizeInch", specs.displaySizeInch)
            putIfNonBlank("displayResolution", specs.displayResolution)
            putIfNonBlank("displayAspectRatio", specs.displayAspectRatio)
            putIfNonBlank("displayPanelType", specs.displayPanelType)
            putIfNonBlank("displayRefreshRateHz", specs.displayRefreshRateHz)
            putIfNonBlank("displayBrightnessNits", specs.displayBrightnessNits)
            putIfNonBlank("displayColorGamut", specs.displayColorGamut)
            putIfNonBlank("displayFinish", specs.displayFinish)
            specs.displayTouch?.let { put("displayTouch", it) }
            putIfNonBlank("wifiStandard", specs.wifiStandard)
            putIfNonBlank("bluetoothVersion", specs.bluetoothVersion)
            putIfNonBlank("wiredLan", specs.wiredLan)
            putIfNonBlank("wiredLanNote", specs.wiredLanNote)
            val normalizedPorts = PcPortPresets.normalizeList(specs.ports)
            if (normalizedPorts.isNotEmpty()) {
                put("ports", JSONArray().apply { normalizedPorts.forEach { put(it) } })
            }
            putIfNonBlank("portsDetailNote", specs.portsDetailNote)
            putIfNonBlank("pcieExpansionNote", specs.pcieExpansionNote)
            putIfNonBlank("caseFormFactor", specs.caseFormFactor)
            putIfNonBlank("osType", specs.osType)
            putIfNonBlank("dualBootMemo", specs.dualBootMemo)
            putIfNonBlank("keyboardLayout", specs.keyboardLayout)
            specs.keyboardBacklight?.let { put("keyboardBacklight", it) }
            specs.keyboardNumpad?.let { put("keyboardNumpad", it) }
            putIfNonBlank("biometrics", specs.biometrics)
            putIfNonBlank("webcamResolution", specs.webcamResolution)
            putIfNonBlank("batteryCapacityWh", specs.batteryCapacityWh)
            putIfNonBlank("batteryLifeNote", specs.batteryLifeNote)
            putIfNonBlank("chargingMethod", specs.chargingMethod)
            putIfNonBlank("psuAdapterSpec", specs.psuAdapterSpec)
            putIfNonBlank("coolingType", specs.coolingType)
            putIfNonBlank("speakerMicMemo", specs.speakerMicMemo)
            putIfNonBlank("dimensionsMm", specs.dimensionsMm)
            putIfNonBlank("weightLabel", specs.weightLabel)
            putIfNonBlank("bodyMaterial", specs.bodyMaterial)
            putIfNonBlank("upgradeHistoryMemo", specs.upgradeHistoryMemo)
        }
        return obj.toString()
    }

    fun decode(rawJson: String?): PcSpecs {
        val trimmed = rawJson?.trim().orEmpty()
        if (trimmed.isEmpty() || !trimmed.startsWith("{")) return PcSpecs()
        val obj = runCatching { JSONObject(trimmed) }.getOrNull() ?: return PcSpecs()
        val type = cleanStr(obj, "type")
        if (type.isNotEmpty() && !type.equals(TYPE_PC, ignoreCase = true) &&
            !type.equals("COMPUTER", ignoreCase = true) &&
            !type.equals("LAPTOP", ignoreCase = true)
        ) {
            return PcSpecs()
        }
        return decodeFromJsonObject(obj)
    }

    fun decodeFromJsonObject(obj: JSONObject): PcSpecs {
        val subtypeRaw = cleanStr(obj, "subtype")
        val gpuTypeRaw = cleanStr(obj, "gpuType")
        val memUpgRaw = cleanStr(obj, "memoryUpgradeability")
        val panelRaw = cleanStr(obj, "displayPanelType")
        val finishRaw = cleanStr(obj, "displayFinish")
        val wifiRaw = cleanStr(obj, "wifiStandard")
        val lanRaw = cleanStr(obj, "wiredLan")
        val formRaw = cleanStr(obj, "caseFormFactor")
        val osRaw = cleanStr(obj, "osType")
        val kbRaw = cleanStr(obj, "keyboardLayout")
        val bioRaw = cleanStr(obj, "biometrics")
        val chgRaw = cleanStr(obj, "chargingMethod")
        val coolRaw = cleanStr(obj, "coolingType")
        val matRaw = cleanStr(obj, "bodyMaterial")

        return PcSpecs(
            subtype = PcSubtype.fromRaw(subtypeRaw)?.name ?: subtypeRaw,
            skuModelNumber = cleanStr(obj, "skuModelNumber"),
            isCustomBuild = optNullableBool(obj, "isCustomBuild"),
            releaseYear = cleanStr(obj, "releaseYear"),
            cpuModel = cleanStr(obj, "cpuModel"),
            cpuCoresThreads = cleanStr(obj, "cpuCoresThreads"),
            cpuMaxClockGhz = cleanStr(obj, "cpuMaxClockGhz"),
            cpuTdpWatts = cleanStr(obj, "cpuTdpWatts"),
            npuTops = cleanStr(obj, "npuTops"),
            gpuType = PcGpuType.fromRaw(gpuTypeRaw).takeIf { it != PcGpuType.UNSET }?.name ?: gpuTypeRaw,
            gpuModel = cleanStr(obj, "gpuModel"),
            gpuVram = cleanStr(obj, "gpuVram"),
            gpuTgpWatts = cleanStr(obj, "gpuTgpWatts"),
            memoryCapacityGb = cleanStr(obj, "memoryCapacityGb"),
            memoryType = cleanStr(obj, "memoryType"),
            memorySpeedMt = cleanStr(obj, "memorySpeedMt"),
            memoryUpgradeability = PcMemoryUpgradeability.fromRaw(memUpgRaw)
                .takeIf { it != PcMemoryUpgradeability.UNSET }?.name ?: memUpgRaw,
            memorySlotsMemo = cleanStr(obj, "memorySlotsMemo"),
            storageSummary = cleanStr(obj, "storageSummary"),
            storageInterfaceSlots = cleanStr(obj, "storageInterfaceSlots"),
            motherboardChipset = cleanStr(obj, "motherboardChipset"),
            displaySizeInch = cleanStr(obj, "displaySizeInch"),
            displayResolution = cleanStr(obj, "displayResolution"),
            displayAspectRatio = cleanStr(obj, "displayAspectRatio"),
            displayPanelType = PcDisplayPanelType.fromRaw(panelRaw)?.name ?: panelRaw,
            displayRefreshRateHz = cleanStr(obj, "displayRefreshRateHz"),
            displayBrightnessNits = cleanStr(obj, "displayBrightnessNits"),
            displayColorGamut = cleanStr(obj, "displayColorGamut"),
            displayFinish = PcDisplayFinish.fromRaw(finishRaw)
                .takeIf { it != PcDisplayFinish.UNSET }?.name ?: finishRaw,
            displayTouch = optNullableBool(obj, "displayTouch"),
            wifiStandard = PcWifiStandard.fromRaw(wifiRaw)
                .takeIf { it != PcWifiStandard.UNSET }?.name ?: wifiRaw,
            bluetoothVersion = cleanStr(obj, "bluetoothVersion"),
            wiredLan = PcWiredLan.fromRaw(lanRaw)
                .takeIf { it != PcWiredLan.UNSET }?.name ?: lanRaw,
            wiredLanNote = cleanStr(obj, "wiredLanNote"),
            ports = parsePorts(obj.opt("ports")),
            portsDetailNote = cleanStr(obj, "portsDetailNote"),
            pcieExpansionNote = cleanStr(obj, "pcieExpansionNote"),
            caseFormFactor = PcFormFactor.fromRaw(formRaw)
                .takeIf { it != PcFormFactor.UNSET }?.name ?: formRaw,
            osType = PcOsType.fromRaw(osRaw)?.name ?: osRaw,
            dualBootMemo = cleanStr(obj, "dualBootMemo"),
            keyboardLayout = PcKeyboardLayout.fromRaw(kbRaw)
                .takeIf { it != PcKeyboardLayout.UNSET }?.name ?: kbRaw,
            keyboardBacklight = optNullableBool(obj, "keyboardBacklight"),
            keyboardNumpad = optNullableBool(obj, "keyboardNumpad"),
            biometrics = PcBiometrics.fromRaw(bioRaw)
                .takeIf { it != PcBiometrics.UNSET }?.name ?: bioRaw,
            webcamResolution = cleanStr(obj, "webcamResolution"),
            batteryCapacityWh = cleanStr(obj, "batteryCapacityWh"),
            batteryLifeNote = cleanStr(obj, "batteryLifeNote"),
            chargingMethod = PcChargingType.fromRaw(chgRaw)
                .takeIf { it != PcChargingType.UNSET }?.name ?: chgRaw,
            psuAdapterSpec = cleanStr(obj, "psuAdapterSpec"),
            coolingType = PcCoolingType.fromRaw(coolRaw)
                .takeIf { it != PcCoolingType.UNSET }?.name ?: coolRaw,
            speakerMicMemo = cleanStr(obj, "speakerMicMemo"),
            dimensionsMm = cleanStr(obj, "dimensionsMm"),
            weightLabel = cleanStr(obj, "weightLabel"),
            bodyMaterial = PcBodyMaterial.fromRaw(matRaw)
                .takeIf { it != PcBodyMaterial.UNSET }?.name ?: matRaw,
            upgradeHistoryMemo = cleanStr(obj, "upgradeHistoryMemo"),
        )
    }

    private fun parsePorts(raw: Any?): List<String> {
        if (raw == null || raw == JSONObject.NULL) return emptyList()
        val list = when (raw) {
            is JSONArray -> buildList {
                for (i in 0 until raw.length()) {
                    val item = raw.opt(i)
                    if (item != null && item != JSONObject.NULL) {
                        val s = item.toString().trim()
                        if (s.isNotEmpty() && !s.equals("null", ignoreCase = true)) add(s)
                    }
                }
            }
            is String -> raw.split(",", "/", "、", "・", "|")
                .map { it.trim() }
                .filter { it.isNotEmpty() && !it.equals("null", ignoreCase = true) }
            else -> emptyList()
        }
        return PcPortPresets.normalizeList(list)
    }

    private fun JSONObject.putIfNonBlank(key: String, value: String) {
        val cleaned = value.trim()
        if (cleaned.isNotEmpty()) put(key, cleaned)
    }

    private fun cleanStr(obj: JSONObject, key: String): String {
        if (!obj.has(key) || obj.isNull(key)) return ""
        val raw = obj.opt(key) ?: return ""
        if (raw == JSONObject.NULL) return ""
        val text = when (raw) {
            is String -> raw.trim()
            is Double -> if (raw.isNaN() || raw.isInfinite()) "" else if (raw == raw.toLong().toDouble()) raw.toLong().toString() else raw.toString()
            is Number -> raw.toString()
            is Boolean -> ""
            else -> raw.toString().trim()
        }
        return if (text.equals("null", ignoreCase = true) || text.equals("undefined", ignoreCase = true)) "" else text
    }

    private fun optNullableBool(obj: JSONObject, key: String): Boolean? {
        if (!obj.has(key) || obj.isNull(key)) return null
        val raw = obj.opt(key) ?: return null
        if (raw == JSONObject.NULL) return null
        return when (raw) {
            is Boolean -> raw
            is String -> when (raw.trim().lowercase()) {
                "true", "1", "yes", "対応", "あり", "on" -> true
                "false", "0", "no", "非対応", "なし", "off" -> false
                else -> null
            }
            is Number -> raw.toInt() != 0
            else -> null
        }
    }
}
