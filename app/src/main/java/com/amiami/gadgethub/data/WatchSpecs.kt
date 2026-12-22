package com.amiami.gadgethub.data

import androidx.compose.runtime.Immutable
import com.amiami.gadgethub.util.DeviceDetailSpecSplitter
import org.json.JSONArray
import org.json.JSONObject

enum class WatchSubtype(val label: String, val shortLabel: String) {
    SMARTWATCH("スマートウォッチ", "スマートウォッチ"),
    SMART_BAND("スマートバンド", "スマートバンド"),
    SPORTS_GPS("スポーツ・GPSウォッチ", "スポーツGPS"),
    HYBRID("ハイブリッドウォッチ", "ハイブリッド"),
    ;

    companion object {
        fun fromRaw(raw: String?): WatchSubtype? {
            val trimmed = raw?.trim().orEmpty()
            if (trimmed.isEmpty()) return null
            val lower = trimmed.lowercase()
            return entries.firstOrNull {
                it.name.equals(trimmed, ignoreCase = true) ||
                    it.label.equals(trimmed, ignoreCase = true) ||
                    it.shortLabel.equals(trimmed, ignoreCase = true)
            } ?: when {
                lower.contains("バンド") || lower.contains("band") || lower.contains("tracker") -> SMART_BAND
                lower.contains("スポーツ") || lower.contains("gps") || lower.contains("running") ||
                    lower.contains("outdoor") || lower.contains("multisport") -> SPORTS_GPS
                lower.contains("ハイブリッド") || lower.contains("hybrid") -> HYBRID
                lower.contains("ウォッチ") || lower.contains("watch") -> SMARTWATCH
                else -> null
            }
        }
    }
}

enum class WatchCaseShape(val label: String) {
    ROUND("丸型"),
    SQUARE("スクエア"),
    RECTANGLE("縦長"),
    CUSHION("クッション"),
    ;

    companion object {
        fun fromRaw(raw: String?): WatchCaseShape? {
            val trimmed = raw?.trim().orEmpty()
            if (trimmed.isEmpty()) return null
            val lower = trimmed.lowercase()
            return entries.firstOrNull {
                it.name.equals(trimmed, ignoreCase = true) || it.label.equals(trimmed, ignoreCase = true)
            } ?: when {
                lower.contains("丸") || lower.contains("円") || lower.contains("round") || lower.contains("circle") -> ROUND
                lower.contains("クッション") || lower.contains("cushion") || lower.contains("octa") -> CUSHION
                lower.contains("縦長") || lower.contains("長方形") || lower.contains("rect") || lower.contains("band") -> RECTANGLE
                lower.contains("スクエア") || lower.contains("四角") || lower.contains("角") || lower.contains("square") -> SQUARE
                else -> null
            }
        }
    }
}

enum class WatchCaseMaterial(val label: String) {
    ALUMINUM("アルミ"),
    STAINLESS_STEEL("ステンレス"),
    TITANIUM("チタン"),
    CERAMIC("セラミック"),
    RESIN_CARBON("樹脂・カーボン"),
    ;

    companion object {
        fun fromRaw(raw: String?): WatchCaseMaterial? {
            val trimmed = raw?.trim().orEmpty()
            if (trimmed.isEmpty()) return null
            val lower = trimmed.lowercase()
            return entries.firstOrNull {
                it.name.equals(trimmed, ignoreCase = true) || it.label.equals(trimmed, ignoreCase = true)
            } ?: when {
                lower.contains("チタン") || lower.contains("titanium") -> TITANIUM
                lower.contains("ステンレス") || lower.contains("stainless") || lower.contains("steel") -> STAINLESS_STEEL
                lower.contains("セラミック") || lower.contains("ceramic") -> CERAMIC
                lower.contains("樹脂") || lower.contains("ポリマー") || lower.contains("カーボン") ||
                    lower.contains("resin") || lower.contains("polymer") || lower.contains("carbon") -> RESIN_CARBON
                lower.contains("アルミ") || lower.contains("aluminum") || lower.contains("aluminium") -> ALUMINUM
                else -> null
            }
        }
    }
}

enum class WatchBandMaterial(val label: String) {
    SILICONE("シリコン"),
    LEATHER("レザー"),
    NYLON("ナイロン"),
    METAL_LINK("メタル"),
    MILANESE("ミラネーゼ"),
    ;

    companion object {
        fun fromRaw(raw: String?): WatchBandMaterial? {
            val trimmed = raw?.trim().orEmpty()
            if (trimmed.isEmpty()) return null
            val lower = trimmed.lowercase()
            return entries.firstOrNull {
                it.name.equals(trimmed, ignoreCase = true) || it.label.equals(trimmed, ignoreCase = true)
            } ?: when {
                lower.contains("ミラネーゼ") || lower.contains("milanese") || lower.contains("メッシュ") -> MILANESE
                lower.contains("レザー") || lower.contains("革") || lower.contains("leather") -> LEATHER
                lower.contains("ナイロン") || lower.contains("ファブリック") || lower.contains("ループ") ||
                    lower.contains("nylon") || lower.contains("fabric") -> NYLON
                lower.contains("メタル") || lower.contains("チタン") || lower.contains("ステンレス") ||
                    lower.contains("リンク") || lower.contains("metal") || lower.contains("link") -> METAL_LINK
                lower.contains("シリコン") || lower.contains("フルオロ") || lower.contains("エラストマー") ||
                    lower.contains("スポーツ") || lower.contains("silicone") || lower.contains("fluoro") -> SILICONE
                else -> null
            }
        }
    }
}

enum class WatchPanelType(val label: String) {
    AMOLED("AMOLED"),
    OLED("OLED"),
    LCD("液晶"),
    MIP("MIP反射型"),
    ;

    companion object {
        fun fromRaw(raw: String?): WatchPanelType? {
            val trimmed = raw?.trim().orEmpty()
            if (trimmed.isEmpty()) return null
            val lower = trimmed.lowercase()
            return entries.firstOrNull {
                it.name.equals(trimmed, ignoreCase = true) || it.label.equals(trimmed, ignoreCase = true)
            } ?: when {
                lower.contains("amoled") -> AMOLED
                lower.contains("oled") || lower.contains("有機el") || lower.contains("retina") -> OLED
                lower.contains("mip") || lower.contains("反射") || lower.contains("transflective") -> MIP
                lower.contains("lcd") || lower.contains("液晶") || lower.contains("tft") || lower.contains("ips") -> LCD
                else -> null
            }
        }
    }
}

enum class WatchOsType(val label: String) {
    WEAR_OS("Wear OS"),
    WATCH_OS("watchOS"),
    HYPER_OS("HyperOS"),
    HARMONY_OS("HarmonyOS"),
    ZEPP_OS("Zepp OS"),
    GARMIN_OS("Garmin OS"),
    PROPRIETARY("独自OS"),
    ;

    companion object {
        fun fromRaw(raw: String?): WatchOsType? {
            val trimmed = raw?.trim().orEmpty()
            if (trimmed.isEmpty()) return null
            val lower = trimmed.lowercase()
            return entries.firstOrNull {
                it.name.equals(trimmed, ignoreCase = true) || it.label.equals(trimmed, ignoreCase = true)
            } ?: when {
                lower.contains("wear os") || lower.contains("wearos") -> WEAR_OS
                lower.contains("watchos") || lower.contains("watch os") -> WATCH_OS
                lower.contains("hyperos") || lower.contains("hyper os") -> HYPER_OS
                lower.contains("harmonyos") || lower.contains("harmony os") -> HARMONY_OS
                lower.contains("zepp") -> ZEPP_OS
                lower.contains("garmin") -> GARMIN_OS
                lower.contains("独自") || lower.contains("rtos") || lower.contains("proprietary") -> PROPRIETARY
                else -> null
            }
        }
    }
}

enum class WatchNfcPayment(val label: String, val shortLabel: String) {
    UNSET("未設定", ""),
    FELICA_SUICA("FeliCa・Suica対応", "Suica対応"),
    NFC_ONLY("NFCのみ", "NFC"),
    NONE("非対応", "非対応"),
    ;

    companion object {
        fun fromRaw(raw: String?): WatchNfcPayment {
            val trimmed = raw?.trim().orEmpty()
            if (trimmed.isEmpty()) return UNSET
            val lower = trimmed.lowercase()
            return entries.firstOrNull {
                it.name.equals(trimmed, ignoreCase = true) ||
                    it.label.equals(trimmed, ignoreCase = true) ||
                    it.shortLabel.equals(trimmed, ignoreCase = true)
            } ?: when {
                lower.contains("felica") || lower.contains("suica") || lower.contains("pasmo") ||
                    lower.contains("おサイフ") || lower.contains("quicpay") || lower.contains("id") -> FELICA_SUICA
                lower.contains("非対応") || lower.contains("なし") || lower == "false" || lower == "none" -> NONE
                lower.contains("nfc") || lower.contains("pay") || lower == "true" -> NFC_ONLY
                else -> UNSET
            }
        }
    }
}

enum class WatchGpsType(val label: String, val shortLabel: String) {
    UNSET("未設定", ""),
    NONE("なし", "GPSなし"),
    SINGLE_BAND("内蔵GPS", "内蔵GPS"),
    DUAL_BAND("デュアルバンドGPS", "L1+L5 GPS"),
    ;

    companion object {
        fun fromRaw(raw: String?): WatchGpsType {
            val trimmed = raw?.trim().orEmpty()
            if (trimmed.isEmpty()) return UNSET
            val lower = trimmed.lowercase()
            return entries.firstOrNull {
                it.name.equals(trimmed, ignoreCase = true) ||
                    it.label.equals(trimmed, ignoreCase = true) ||
                    it.shortLabel.equals(trimmed, ignoreCase = true)
            } ?: when {
                lower.contains("デュアル") || lower.contains("dual") || lower.contains("l1+l5") ||
                    lower.contains("マルチバンド") || lower.contains("multi-band") -> DUAL_BAND
                lower.contains("なし") || lower.contains("非対応") || lower == "false" || lower == "none" -> NONE
                lower.contains("gps") || lower.contains("gnss") || lower.contains("内蔵") || lower == "true" -> SINGLE_BAND
                else -> UNSET
            }
        }
    }
}

enum class WatchChargingType(val label: String) {
    UNSET("未設定"),
    MAGNETIC_WIRELESS("マグネット・ワイヤレス"),
    PROPRIETARY_PIN("専用接点"),
    SOLAR_HYBRID("ソーラー併用"),
    ;

    companion object {
        fun fromRaw(raw: String?): WatchChargingType {
            val trimmed = raw?.trim().orEmpty()
            if (trimmed.isEmpty()) return UNSET
            val lower = trimmed.lowercase()
            return entries.firstOrNull {
                it.name.equals(trimmed, ignoreCase = true) || it.label.equals(trimmed, ignoreCase = true)
            } ?: when {
                lower.contains("ソーラー") || lower.contains("solar") -> SOLAR_HYBRID
                lower.contains("マグネット") || lower.contains("ワイヤレス") || lower.contains("wireless") ||
                    lower.contains("magnetic") || lower.contains("qi") -> MAGNETIC_WIRELESS
                lower.contains("ピン") || lower.contains("接点") || lower.contains("専用") ||
                    lower.contains("pin") || lower.contains("proprietary") -> PROPRIETARY_PIN
                else -> UNSET
            }
        }
    }
}

object WatchSensorPresets {
    val standardSensors: List<String> = listOf(
        "心拍数",
        "血中酸素（SpO2）",
        "心電図（ECG）",
        "皮膚温",
        "血圧目安",
        "気圧高度計",
        "コンパス",
        "転倒・衝突検出",
        "睡眠計測",
        "ストレス計測",
    )

    fun normalizeList(rawSensors: List<String>): List<String> {
        val seen = linkedSetOf<String>()
        val result = mutableListOf<String>()
        rawSensors.forEach { raw ->
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) return@forEach
            val lower = trimmed.lowercase()
            val matched = standardSensors.firstOrNull { it.equals(trimmed, ignoreCase = true) }
                ?: when {
                    lower.contains("心拍") || lower.contains("heart rate") || lower == "hr" -> "心拍数"
                    lower.contains("spo2") || lower.contains("血中酸素") || lower.contains("oxygen") -> "血中酸素（SpO2）"
                    lower.contains("ecg") || lower.contains("心電図") -> "心電図（ECG）"
                    lower.contains("皮膚温") || lower.contains("体温") || lower.contains("skin temp") || lower.contains("temperature") -> "皮膚温"
                    lower.contains("血圧") || lower.contains("blood pressure") -> "血圧目安"
                    lower.contains("気圧") || lower.contains("高度") || lower.contains("barometer") || lower.contains("altimeter") -> "気圧高度計"
                    lower.contains("コンパス") || lower.contains("方位") || lower.contains("compass") -> "コンパス"
                    lower.contains("転倒") || lower.contains("衝突") || lower.contains("fall") || lower.contains("crash") -> "転倒・衝突検出"
                    lower.contains("睡眠") || lower.contains("sleep") -> "睡眠計測"
                    lower.contains("ストレス") || lower.contains("stress") -> "ストレス計測"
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

enum class WatchSpecIconKey {
    WATCH,
    DISPLAY,
    BRIGHTNESS,
    OS,
    CHIP,
    BLUETOOTH,
    WIFI,
    CELLULAR,
    CONTACTLESS,
    LOCATION,
    HEART,
    CALL,
    BATTERY,
    BOLT,
    WATER_DROP,
    SCALE,
    SHIELD,
    EVENT,
}

data class WatchSpecDisplayItem(
    val key: String,
    val label: String,
    val value: String,
    val iconKey: WatchSpecIconKey,
)

/**
 * Rich, fully optional smartwatch specification model serialized into
 * [DeviceEntity.categorySpecsJson] with `"type": "SMARTWATCH"`.
 */
@Immutable
data class WatchSpecs(
    // Basic & Design
    val subtype: String = "",
    val caseShape: String = "",
    val caseSizeMm: String = "",
    val thicknessMm: String = "",
    val caseMaterial: String = "",
    val bandWidthMm: String = "",
    val bandMaterial: String = "",
    val releaseYear: String = "",
    // Display
    val displaySizeInch: String = "",
    val panelType: String = "",
    val resolution: String = "",
    val maxBrightnessNits: String = "",
    val alwaysOnDisplay: Boolean? = null,
    val coverGlass: String = "",
    // OS, Performance & Connectivity
    val watchOs: String = "",
    val soc: String = "",
    val memoryStorage: String = "",
    val bluetoothVersion: String = "",
    val wifiSupport: Boolean? = null,
    val lteEsim: Boolean? = null,
    val nfcPayment: String = "",
    val gpsType: String = "",
    // Health, Sensors & Calling
    val sensors: List<String> = emptyList(),
    val customSensorsNote: String = "",
    val bluetoothCalling: Boolean? = null,
    // Battery, Charging & Durability
    val batteryTypical: String = "",
    val batterySaverOrGps: String = "",
    val chargingType: String = "",
    val fastChargingNote: String = "",
    val waterDurability: String = "",
    val weightBodyGrams: String = "",
    val weightWithBandGrams: String = "",
) : CategorySpecs {

    val subtypeEnum: WatchSubtype?
        get() = WatchSubtype.fromRaw(subtype)

    val caseShapeEnum: WatchCaseShape?
        get() = WatchCaseShape.fromRaw(caseShape)

    val caseMaterialEnum: WatchCaseMaterial?
        get() = WatchCaseMaterial.fromRaw(caseMaterial)

    val bandMaterialEnum: WatchBandMaterial?
        get() = WatchBandMaterial.fromRaw(bandMaterial)

    val panelTypeEnum: WatchPanelType?
        get() = WatchPanelType.fromRaw(panelType)

    val watchOsEnum: WatchOsType?
        get() = WatchOsType.fromRaw(watchOs)

    val nfcPaymentEnum: WatchNfcPayment
        get() = WatchNfcPayment.fromRaw(nfcPayment)

    val gpsTypeEnum: WatchGpsType
        get() = WatchGpsType.fromRaw(gpsType)

    val chargingTypeEnum: WatchChargingType
        get() = WatchChargingType.fromRaw(chargingType)

    val subtypeLabel: String
        get() = subtypeEnum?.label ?: DeviceDetailSpecSplitter.cleanValue(subtype)

    val subtypeShortLabel: String
        get() = subtypeEnum?.shortLabel ?: DeviceDetailSpecSplitter.cleanValue(subtype)

    val caseShapeLabel: String
        get() = caseShapeEnum?.label ?: DeviceDetailSpecSplitter.cleanValue(caseShape)

    val caseMaterialLabel: String
        get() = caseMaterialEnum?.label ?: DeviceDetailSpecSplitter.cleanValue(caseMaterial)

    val bandMaterialLabel: String
        get() = bandMaterialEnum?.label ?: DeviceDetailSpecSplitter.cleanValue(bandMaterial)

    val panelTypeLabel: String
        get() = panelTypeEnum?.label ?: DeviceDetailSpecSplitter.cleanValue(panelType)

    val watchOsLabel: String
        get() = watchOsEnum?.label ?: DeviceDetailSpecSplitter.cleanValue(watchOs)

    val nfcPaymentLabel: String
        get() = when {
            nfcPaymentEnum != WatchNfcPayment.UNSET -> nfcPaymentEnum.label
            else -> DeviceDetailSpecSplitter.cleanValue(nfcPayment)
        }

    val gpsTypeLabel: String
        get() = when {
            gpsTypeEnum != WatchGpsType.UNSET -> gpsTypeEnum.label
            else -> DeviceDetailSpecSplitter.cleanValue(gpsType)
        }

    val chargingTypeLabel: String
        get() = when {
            chargingTypeEnum != WatchChargingType.UNSET -> chargingTypeEnum.label
            else -> DeviceDetailSpecSplitter.cleanValue(chargingType)
        }

    fun formatCaseSizeLabel(): String = normalizeUnit(caseSizeMm, "mm")

    fun formatThicknessLabel(): String = normalizeUnit(thicknessMm, "mm")

    fun formatBandWidthLabel(): String = normalizeUnit(bandWidthMm, "mm")

    fun formatDisplaySizeLabel(): String {
        val cleaned = DeviceDetailSpecSplitter.cleanValue(displaySizeInch)
        if (cleaned.isEmpty()) return ""
        return if (cleaned.all { it.isDigit() || it == '.' }) "${cleaned}インチ" else cleaned
    }

    fun formatBrightnessLabel(): String {
        val cleaned = DeviceDetailSpecSplitter.cleanValue(maxBrightnessNits)
        if (cleaned.isEmpty()) return ""
        return if (cleaned.all { it.isDigit() || it == '.' }) "${cleaned}ニト" else cleaned
    }

    fun formatDisplaySummary(fallbackDisplay: String = ""): String {
        val parts = buildList {
            formatDisplaySizeLabel().takeIf { it.isNotEmpty() }?.let { add(it) }
            panelTypeLabel.takeIf { it.isNotEmpty() }?.let { add(it) }
            formatBrightnessLabel().takeIf { it.isNotEmpty() }?.let { add("最大$it") }
        }
        return if (parts.isNotEmpty()) {
            parts.joinToString(" · ")
        } else {
            DeviceDetailSpecSplitter.cleanValue(fallbackDisplay)
        }
    }

    fun formatCaseSummary(): String {
        val parts = buildList {
            formatCaseSizeLabel().takeIf { it.isNotEmpty() }?.let { add(it) }
            caseShapeLabel.takeIf { it.isNotEmpty() }?.let { add(it) }
            caseMaterialLabel.takeIf { it.isNotEmpty() }?.let { add(it) }
        }
        return parts.joinToString(" · ")
    }

    fun formatBandSummary(): String {
        val parts = buildList {
            bandMaterialLabel.takeIf { it.isNotEmpty() }?.let { add(it) }
            formatBandWidthLabel().takeIf { it.isNotEmpty() }?.let { add("幅$it") }
        }
        return parts.joinToString(" · ")
    }

    fun formatBluetoothLabel(): String {
        val cleaned = DeviceDetailSpecSplitter.cleanValue(bluetoothVersion)
        if (cleaned.isEmpty()) return ""
        return if (cleaned.startsWith("Bluetooth", ignoreCase = true) || cleaned.startsWith("BT", ignoreCase = true)) {
            cleaned
        } else {
            "Bluetooth $cleaned"
        }
    }

    fun formatSensorsSummary(maxItems: Int = 6): String {
        val normalized = WatchSensorPresets.normalizeList(sensors)
        val note = DeviceDetailSpecSplitter.cleanValue(customSensorsNote)
        val combined = buildList {
            addAll(normalized)
            if (note.isNotEmpty()) add(note)
        }
        if (combined.isEmpty()) return ""
        return if (combined.size <= maxItems) {
            combined.joinToString(" / ")
        } else {
            combined.take(maxItems).joinToString(" / ") + " +${combined.size - maxItems}"
        }
    }

    fun formatBatterySummary(fallbackBattery: String = ""): String {
        val typical = DeviceDetailSpecSplitter.cleanValue(batteryTypical)
        val saver = DeviceDetailSpecSplitter.cleanValue(batterySaverOrGps)
        return when {
            typical.isNotEmpty() && saver.isNotEmpty() -> "$typical / $saver"
            typical.isNotEmpty() -> typical
            saver.isNotEmpty() -> saver
            else -> DeviceDetailSpecSplitter.cleanValue(fallbackBattery)
        }
    }

    fun formatCompactBatteryLabel(fallbackBattery: String = ""): String {
        val typical = DeviceDetailSpecSplitter.cleanValue(batteryTypical)
        return when {
            typical.isNotEmpty() -> typical
            else -> DeviceDetailSpecSplitter.cleanValue(batterySaverOrGps)
                .ifEmpty { DeviceDetailSpecSplitter.cleanValue(fallbackBattery) }
        }
    }

    fun formatChargingSummary(fallbackCharging: String = ""): String {
        val parts = buildList {
            chargingTypeLabel.takeIf { it.isNotEmpty() }?.let { add(it) }
            DeviceDetailSpecSplitter.cleanValue(fastChargingNote).takeIf { it.isNotEmpty() }?.let { add(it) }
        }
        return if (parts.isNotEmpty()) parts.joinToString(" · ") else DeviceDetailSpecSplitter.cleanValue(fallbackCharging)
    }

    fun formatWeightSummary(fallbackWeight: String = ""): String {
        val body = normalizeUnit(weightBodyGrams, "g")
        val full = normalizeUnit(weightWithBandGrams, "g")
        return when {
            body.isNotEmpty() && full.isNotEmpty() -> "本体 $body / バンド込 $full"
            body.isNotEmpty() -> "本体 $body"
            full.isNotEmpty() -> "バンド込 $full"
            else -> DeviceDetailSpecSplitter.cleanValue(fallbackWeight)
        }
    }

    fun formatCompactWeightLabel(fallbackWeight: String = ""): String {
        val body = normalizeUnit(weightBodyGrams, "g")
        return when {
            body.isNotEmpty() -> body
            else -> normalizeUnit(weightWithBandGrams, "g")
                .ifEmpty { DeviceDetailSpecSplitter.cleanValue(fallbackWeight) }
        }
    }

    fun formatFeatureBadges(): List<String> = buildList {
        if (alwaysOnDisplay == true) add("AOD常時表示")
        if (nfcPaymentEnum == WatchNfcPayment.FELICA_SUICA) add("FeliCa/Suica")
        else if (nfcPaymentEnum == WatchNfcPayment.NFC_ONLY) add("NFC")
        if (gpsTypeEnum == WatchGpsType.DUAL_BAND) add("デュアルGPS")
        else if (gpsTypeEnum == WatchGpsType.SINGLE_BAND) add("内蔵GPS")
        if (lteEsim == true) add("LTE/eSIM")
        if (wifiSupport == true) add("Wi-Fi")
        if (bluetoothCalling == true) add("Bluetooth通話")
    }

    fun formatHeroHeadline(fallbackOs: String = ""): String = when {
        formatCaseSizeLabel().isNotEmpty() && watchOsLabel.isNotEmpty() ->
            "${formatCaseSizeLabel()} · $watchOsLabel"
        subtypeShortLabel.isNotEmpty() && formatCaseSizeLabel().isNotEmpty() ->
            "$subtypeShortLabel · ${formatCaseSizeLabel()}"
        watchOsLabel.isNotEmpty() -> watchOsLabel
        subtypeLabel.isNotEmpty() -> subtypeLabel
        fallbackOs.isNotBlank() -> fallbackOs.trim()
        else -> "スマートウォッチ"
    }

    fun formatCardSubtitle(fallbackOs: String = "", fallbackWater: String = ""): String {
        val parts = buildList {
            formatCaseSizeLabel().takeIf { it.isNotEmpty() }?.let { add(it) }
            watchOsLabel.ifEmpty { DeviceDetailSpecSplitter.cleanValue(fallbackOs) }
                .takeIf { it.isNotEmpty() }?.let { add(it) }
            formatCompactBatteryLabel().takeIf { it.isNotEmpty() }?.let { add(it) }
            if (size < 3 && nfcPaymentEnum == WatchNfcPayment.FELICA_SUICA) {
                add("Suica対応")
            }
            if (size < 3 && gpsTypeEnum != WatchGpsType.UNSET && gpsTypeEnum != WatchGpsType.NONE) {
                add(gpsTypeEnum.shortLabel)
            }
            val water = DeviceDetailSpecSplitter.cleanValue(waterDurability)
                .ifEmpty { DeviceDetailSpecSplitter.cleanValue(fallbackWater) }
            if (size < 3 && water.isNotEmpty()) {
                add(water)
            }
        }
        return parts.take(3).joinToString(" · ")
    }

    fun buildPrimaryTiles(
        fallbackOs: String = "",
        fallbackDisplay: String = "",
        fallbackBattery: String = "",
        fallbackWater: String = "",
        fallbackWeight: String = "",
    ): List<WatchSpecDisplayItem> = buildList {
        val osVal = watchOsLabel.ifEmpty { DeviceDetailSpecSplitter.cleanValue(fallbackOs) }
        if (osVal.isNotEmpty()) {
            add(WatchSpecDisplayItem("os", "OS", osVal, WatchSpecIconKey.OS))
        }
        val disp = formatDisplaySummary(fallbackDisplay)
        if (disp.isNotEmpty()) {
            add(WatchSpecDisplayItem("display", "ディスプレイ", disp, WatchSpecIconKey.DISPLAY))
        }
        val batt = formatCompactBatteryLabel(fallbackBattery)
        if (batt.isNotEmpty()) {
            add(WatchSpecDisplayItem("battery", "バッテリー", batt, WatchSpecIconKey.BATTERY))
        }
        val gps = gpsTypeLabel
        if (gps.isNotEmpty()) {
            add(WatchSpecDisplayItem("gps", "GPS・測位", gps, WatchSpecIconKey.LOCATION))
        }
        val pay = nfcPaymentLabel
        if (pay.isNotEmpty()) {
            add(WatchSpecDisplayItem("nfc", "NFC・決済", pay, WatchSpecIconKey.CONTACTLESS))
        }
        val water = DeviceDetailSpecSplitter.cleanValue(waterDurability)
            .ifEmpty { DeviceDetailSpecSplitter.cleanValue(fallbackWater) }
        if (water.isNotEmpty()) {
            add(WatchSpecDisplayItem("water", "防水・耐久", water, WatchSpecIconKey.WATER_DROP))
        }
        val caseVal = formatCaseSummary()
        if (caseVal.isNotEmpty()) {
            add(WatchSpecDisplayItem("case", "ケース", caseVal, WatchSpecIconKey.WATCH))
        }
        val sensorsVal = formatSensorsSummary(maxItems = 3)
        if (sensorsVal.isNotEmpty()) {
            add(WatchSpecDisplayItem("sensors", "センサー", sensorsVal, WatchSpecIconKey.HEART))
        }
        val weight = formatWeightSummary(fallbackWeight)
        if (weight.isNotEmpty()) {
            add(WatchSpecDisplayItem("weight", "重量", weight, WatchSpecIconKey.SCALE))
        }
    }

    fun buildDetailedRows(
        fallbackOs: String = "",
        fallbackDisplay: String = "",
        fallbackSoc: String = "",
        fallbackMemory: String = "",
        fallbackBattery: String = "",
        fallbackCharging: String = "",
        fallbackWater: String = "",
        fallbackWeight: String = "",
    ): List<WatchSpecDisplayItem> = buildList {
        subtypeLabel.takeIf { it.isNotEmpty() }?.let {
            add(WatchSpecDisplayItem("subtype", "タイプ", it, WatchSpecIconKey.WATCH))
        }
        formatCaseSummary().takeIf { it.isNotEmpty() }?.let {
            add(WatchSpecDisplayItem("case", "ケース形状・サイズ・素材", it, WatchSpecIconKey.WATCH))
        }
        formatThicknessLabel().takeIf { it.isNotEmpty() }?.let {
            add(WatchSpecDisplayItem("thickness", "ケース厚さ", it, WatchSpecIconKey.WATCH))
        }
        formatBandSummary().takeIf { it.isNotEmpty() }?.let {
            add(WatchSpecDisplayItem("band", "バンド", it, WatchSpecIconKey.WATCH))
        }
        formatDisplaySummary(fallbackDisplay).takeIf { it.isNotEmpty() }?.let {
            add(WatchSpecDisplayItem("display", "ディスプレイ", it, WatchSpecIconKey.DISPLAY))
        }
        DeviceDetailSpecSplitter.cleanValue(resolution).takeIf { it.isNotEmpty() }?.let {
            add(WatchSpecDisplayItem("resolution", "解像度", it, WatchSpecIconKey.DISPLAY))
        }
        alwaysOnDisplay?.let {
            add(WatchSpecDisplayItem("aod", "常時表示（AOD）", if (it) "対応" else "非対応", WatchSpecIconKey.BRIGHTNESS))
        }
        DeviceDetailSpecSplitter.cleanValue(coverGlass).takeIf { it.isNotEmpty() }?.let {
            add(WatchSpecDisplayItem("glass", "風防・カバーガラス", it, WatchSpecIconKey.SHIELD))
        }
        watchOsLabel.ifEmpty { DeviceDetailSpecSplitter.cleanValue(fallbackOs) }
            .takeIf { it.isNotEmpty() }?.let {
                add(WatchSpecDisplayItem("os", "OS", it, WatchSpecIconKey.OS))
            }
        DeviceDetailSpecSplitter.cleanValue(soc).ifEmpty { DeviceDetailSpecSplitter.cleanValue(fallbackSoc) }
            .takeIf { it.isNotEmpty() }?.let {
                add(WatchSpecDisplayItem("soc", "チップ・SoC", it, WatchSpecIconKey.CHIP))
            }
        DeviceDetailSpecSplitter.cleanValue(memoryStorage).ifEmpty { DeviceDetailSpecSplitter.cleanValue(fallbackMemory) }
            .takeIf { it.isNotEmpty() }?.let {
                add(WatchSpecDisplayItem("memory", "メモリ / ストレージ", it, WatchSpecIconKey.CHIP))
            }
        formatBluetoothLabel().takeIf { it.isNotEmpty() }?.let {
            add(WatchSpecDisplayItem("bluetooth", "Bluetooth", it, WatchSpecIconKey.BLUETOOTH))
        }
        wifiSupport?.let {
            add(WatchSpecDisplayItem("wifi", "Wi-Fi", if (it) "対応" else "非対応", WatchSpecIconKey.WIFI))
        }
        lteEsim?.let {
            add(WatchSpecDisplayItem("lte", "LTE / eSIM", if (it) "対応" else "非対応", WatchSpecIconKey.CELLULAR))
        }
        nfcPaymentLabel.takeIf { it.isNotEmpty() }?.let {
            add(WatchSpecDisplayItem("nfc", "NFC・電子決済", it, WatchSpecIconKey.CONTACTLESS))
        }
        gpsTypeLabel.takeIf { it.isNotEmpty() }?.let {
            add(WatchSpecDisplayItem("gps", "GPS・測位", it, WatchSpecIconKey.LOCATION))
        }
        formatSensorsSummary(maxItems = 12).takeIf { it.isNotEmpty() }?.let {
            add(WatchSpecDisplayItem("sensors", "健康・環境センサー", it, WatchSpecIconKey.HEART))
        }
        bluetoothCalling?.let {
            add(WatchSpecDisplayItem("calling", "Bluetooth通話（マイク/スピーカー）", if (it) "対応" else "非対応", WatchSpecIconKey.CALL))
        }
        formatBatterySummary(fallbackBattery).takeIf { it.isNotEmpty() }?.let {
            add(WatchSpecDisplayItem("battery", "バッテリー駆動時間", it, WatchSpecIconKey.BATTERY))
        }
        formatChargingSummary(fallbackCharging).takeIf { it.isNotEmpty() }?.let {
            add(WatchSpecDisplayItem("charging", "充電方式・急速充電", it, WatchSpecIconKey.BOLT))
        }
        DeviceDetailSpecSplitter.cleanValue(waterDurability)
            .ifEmpty { DeviceDetailSpecSplitter.cleanValue(fallbackWater) }
            .takeIf { it.isNotEmpty() }?.let {
                add(WatchSpecDisplayItem("water", "防水・耐衝撃等級", it, WatchSpecIconKey.WATER_DROP))
            }
        formatWeightSummary(fallbackWeight).takeIf { it.isNotEmpty() }?.let {
            add(WatchSpecDisplayItem("weight", "重量", it, WatchSpecIconKey.SCALE))
        }
        DeviceDetailSpecSplitter.cleanValue(releaseYear).takeIf { it.isNotEmpty() }?.let {
            add(WatchSpecDisplayItem("release_year", "発売年", it, WatchSpecIconKey.EVENT))
        }
    }

    override fun filledFieldCount(): Int {
        var count = 0
        listOf(
            subtype, caseShape, caseSizeMm, thicknessMm, caseMaterial, bandWidthMm, bandMaterial,
            releaseYear, displaySizeInch, panelType, resolution, maxBrightnessNits, coverGlass,
            watchOs, soc, memoryStorage, bluetoothVersion, nfcPayment, gpsType, customSensorsNote,
            batteryTypical, batterySaverOrGps, chargingType, fastChargingNote, waterDurability,
            weightBodyGrams, weightWithBandGrams,
        ).forEach { if (it.isNotBlank()) count++ }
        if (sensors.isNotEmpty()) count++
        if (alwaysOnDisplay != null) count++
        if (wifiSupport != null) count++
        if (lteEsim != null) count++
        if (bluetoothCalling != null) count++
        return count
    }

    override fun isEmpty(): Boolean = filledFieldCount() == 0

    fun mergeWith(incoming: WatchSpecs, overwriteAll: Boolean): WatchSpecs {
        fun pickStr(existing: String, next: String): String {
            val clean = next.trim()
            if (clean.isEmpty()) return existing
            return if (overwriteAll || existing.isBlank()) clean else existing
        }
        fun pickBool(existing: Boolean?, next: Boolean?): Boolean? {
            if (next == null) return existing
            return if (overwriteAll || existing == null) next else existing
        }
        val mergedSensors = when {
            incoming.sensors.isEmpty() -> sensors
            overwriteAll || sensors.isEmpty() -> WatchSensorPresets.normalizeList(incoming.sensors)
            else -> WatchSensorPresets.normalizeList(sensors + incoming.sensors)
        }
        return WatchSpecs(
            subtype = pickStr(subtype, incoming.subtype),
            caseShape = pickStr(caseShape, incoming.caseShape),
            caseSizeMm = pickStr(caseSizeMm, incoming.caseSizeMm),
            thicknessMm = pickStr(thicknessMm, incoming.thicknessMm),
            caseMaterial = pickStr(caseMaterial, incoming.caseMaterial),
            bandWidthMm = pickStr(bandWidthMm, incoming.bandWidthMm),
            bandMaterial = pickStr(bandMaterial, incoming.bandMaterial),
            releaseYear = pickStr(releaseYear, incoming.releaseYear),
            displaySizeInch = pickStr(displaySizeInch, incoming.displaySizeInch),
            panelType = pickStr(panelType, incoming.panelType),
            resolution = pickStr(resolution, incoming.resolution),
            maxBrightnessNits = pickStr(maxBrightnessNits, incoming.maxBrightnessNits),
            alwaysOnDisplay = pickBool(alwaysOnDisplay, incoming.alwaysOnDisplay),
            coverGlass = pickStr(coverGlass, incoming.coverGlass),
            watchOs = pickStr(watchOs, incoming.watchOs),
            soc = pickStr(soc, incoming.soc),
            memoryStorage = pickStr(memoryStorage, incoming.memoryStorage),
            bluetoothVersion = pickStr(bluetoothVersion, incoming.bluetoothVersion),
            wifiSupport = pickBool(wifiSupport, incoming.wifiSupport),
            lteEsim = pickBool(lteEsim, incoming.lteEsim),
            nfcPayment = pickStr(nfcPayment, incoming.nfcPayment),
            gpsType = pickStr(gpsType, incoming.gpsType),
            sensors = mergedSensors,
            customSensorsNote = pickStr(customSensorsNote, incoming.customSensorsNote),
            bluetoothCalling = pickBool(bluetoothCalling, incoming.bluetoothCalling),
            batteryTypical = pickStr(batteryTypical, incoming.batteryTypical),
            batterySaverOrGps = pickStr(batterySaverOrGps, incoming.batterySaverOrGps),
            chargingType = pickStr(chargingType, incoming.chargingType),
            fastChargingNote = pickStr(fastChargingNote, incoming.fastChargingNote),
            waterDurability = pickStr(waterDurability, incoming.waterDurability),
            weightBodyGrams = pickStr(weightBodyGrams, incoming.weightBodyGrams),
            weightWithBandGrams = pickStr(weightWithBandGrams, incoming.weightWithBandGrams),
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

internal object WatchSpecsCodec {
    private const val CURRENT_SCHEMA = 1
    const val TYPE_SMARTWATCH = "SMARTWATCH"

    fun encode(specs: WatchSpecs): String? {
        if (specs.isEmpty()) return null
        val obj = JSONObject().apply {
            put("schema", CURRENT_SCHEMA)
            put("type", TYPE_SMARTWATCH)
            putIfNonBlank("subtype", specs.subtype)
            putIfNonBlank("caseShape", specs.caseShape)
            putIfNonBlank("caseSizeMm", specs.caseSizeMm)
            putIfNonBlank("thicknessMm", specs.thicknessMm)
            putIfNonBlank("caseMaterial", specs.caseMaterial)
            putIfNonBlank("bandWidthMm", specs.bandWidthMm)
            putIfNonBlank("bandMaterial", specs.bandMaterial)
            putIfNonBlank("releaseYear", specs.releaseYear)
            putIfNonBlank("displaySizeInch", specs.displaySizeInch)
            putIfNonBlank("panelType", specs.panelType)
            putIfNonBlank("resolution", specs.resolution)
            putIfNonBlank("maxBrightnessNits", specs.maxBrightnessNits)
            specs.alwaysOnDisplay?.let { put("alwaysOnDisplay", it) }
            putIfNonBlank("coverGlass", specs.coverGlass)
            putIfNonBlank("watchOs", specs.watchOs)
            putIfNonBlank("soc", specs.soc)
            putIfNonBlank("memoryStorage", specs.memoryStorage)
            putIfNonBlank("bluetoothVersion", specs.bluetoothVersion)
            specs.wifiSupport?.let { put("wifiSupport", it) }
            specs.lteEsim?.let { put("lteEsim", it) }
            putIfNonBlank("nfcPayment", specs.nfcPayment)
            putIfNonBlank("gpsType", specs.gpsType)
            val normalizedSensors = WatchSensorPresets.normalizeList(specs.sensors)
            if (normalizedSensors.isNotEmpty()) {
                put("sensors", JSONArray().apply { normalizedSensors.forEach { put(it) } })
            }
            putIfNonBlank("customSensorsNote", specs.customSensorsNote)
            specs.bluetoothCalling?.let { put("bluetoothCalling", it) }
            putIfNonBlank("batteryTypical", specs.batteryTypical)
            putIfNonBlank("batterySaverOrGps", specs.batterySaverOrGps)
            putIfNonBlank("chargingType", specs.chargingType)
            putIfNonBlank("fastChargingNote", specs.fastChargingNote)
            putIfNonBlank("waterDurability", specs.waterDurability)
            putIfNonBlank("weightBodyGrams", specs.weightBodyGrams)
            putIfNonBlank("weightWithBandGrams", specs.weightWithBandGrams)
        }
        return obj.toString()
    }

    fun decode(rawJson: String?): WatchSpecs {
        val trimmed = rawJson?.trim().orEmpty()
        if (trimmed.isEmpty() || !trimmed.startsWith("{")) return WatchSpecs()
        val obj = runCatching { JSONObject(trimmed) }.getOrNull() ?: return WatchSpecs()
        val type = cleanStr(obj, "type")
        if (type.isNotEmpty() && !type.equals(TYPE_SMARTWATCH, ignoreCase = true) &&
            !type.equals("WATCH", ignoreCase = true)
        ) {
            return WatchSpecs()
        }
        return decodeFromJsonObject(obj)
    }

    fun decodeFromJsonObject(obj: JSONObject): WatchSpecs {
        val subtypeRaw = cleanStr(obj, "subtype")
        val caseShapeRaw = cleanStr(obj, "caseShape")
        val caseMaterialRaw = cleanStr(obj, "caseMaterial")
        val bandMaterialRaw = cleanStr(obj, "bandMaterial")
        val panelTypeRaw = cleanStr(obj, "panelType")
        val watchOsRaw = cleanStr(obj, "watchOs")
        val nfcRaw = cleanStr(obj, "nfcPayment")
        val gpsRaw = cleanStr(obj, "gpsType")
        val chargingRaw = cleanStr(obj, "chargingType")

        return WatchSpecs(
            subtype = WatchSubtype.fromRaw(subtypeRaw)?.name ?: subtypeRaw,
            caseShape = WatchCaseShape.fromRaw(caseShapeRaw)?.name ?: caseShapeRaw,
            caseSizeMm = cleanStr(obj, "caseSizeMm"),
            thicknessMm = cleanStr(obj, "thicknessMm"),
            caseMaterial = WatchCaseMaterial.fromRaw(caseMaterialRaw)?.name ?: caseMaterialRaw,
            bandWidthMm = cleanStr(obj, "bandWidthMm"),
            bandMaterial = WatchBandMaterial.fromRaw(bandMaterialRaw)?.name ?: bandMaterialRaw,
            releaseYear = cleanStr(obj, "releaseYear"),
            displaySizeInch = cleanStr(obj, "displaySizeInch"),
            panelType = WatchPanelType.fromRaw(panelTypeRaw)?.name ?: panelTypeRaw,
            resolution = cleanStr(obj, "resolution"),
            maxBrightnessNits = cleanStr(obj, "maxBrightnessNits"),
            alwaysOnDisplay = optNullableBool(obj, "alwaysOnDisplay"),
            coverGlass = cleanStr(obj, "coverGlass"),
            watchOs = WatchOsType.fromRaw(watchOsRaw)?.name ?: watchOsRaw,
            soc = cleanStr(obj, "soc"),
            memoryStorage = cleanStr(obj, "memoryStorage"),
            bluetoothVersion = cleanStr(obj, "bluetoothVersion"),
            wifiSupport = optNullableBool(obj, "wifiSupport"),
            lteEsim = optNullableBool(obj, "lteEsim"),
            nfcPayment = WatchNfcPayment.fromRaw(nfcRaw).takeIf { it != WatchNfcPayment.UNSET }?.name ?: nfcRaw,
            gpsType = WatchGpsType.fromRaw(gpsRaw).takeIf { it != WatchGpsType.UNSET }?.name ?: gpsRaw,
            sensors = parseSensors(obj.opt("sensors")),
            customSensorsNote = cleanStr(obj, "customSensorsNote"),
            bluetoothCalling = optNullableBool(obj, "bluetoothCalling"),
            batteryTypical = cleanStr(obj, "batteryTypical"),
            batterySaverOrGps = cleanStr(obj, "batterySaverOrGps"),
            chargingType = WatchChargingType.fromRaw(chargingRaw).takeIf { it != WatchChargingType.UNSET }?.name ?: chargingRaw,
            fastChargingNote = cleanStr(obj, "fastChargingNote"),
            waterDurability = cleanStr(obj, "waterDurability"),
            weightBodyGrams = cleanStr(obj, "weightBodyGrams"),
            weightWithBandGrams = cleanStr(obj, "weightWithBandGrams"),
        )
    }

    private fun parseSensors(raw: Any?): List<String> {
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
        return WatchSensorPresets.normalizeList(list)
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
