package com.amiami.gadgethub.data

import androidx.compose.runtime.Immutable
import com.amiami.gadgethub.util.DeviceDetailSpecSplitter
import org.json.JSONArray
import org.json.JSONObject

/**
 * Extensible marker interface for category-specific hardware specifications stored inside
 * [DeviceEntity.categorySpecsJson].
 *
 * Roadmap:
 * - Phase 1: [AudioSpecs] (`DeviceCategory.EARPHONES`)
 * - Phase 2: SmartwatchSpecs (`DeviceCategory.SMARTWATCH`)
 * - Phase 3: PcSpecs (`DeviceCategory.PC`)
 */
sealed interface CategorySpecs {
    fun isEmpty(): Boolean
    fun filledFieldCount(): Int
}

enum class AudioSubtype(val label: String, val shortLabel: String) {
    TWS("完全ワイヤレス（TWS）", "完全ワイヤレス"),
    WIRELESS_NECKBAND("ワイヤレス（ネックバンド等）", "ワイヤレス"),
    WIRED_EARPHONE("有線イヤホン", "有線イヤホン"),
    WIRELESS_HEADPHONE("ワイヤレスヘッドホン", "ワイヤレスHP"),
    WIRED_HEADPHONE("有線ヘッドホン", "有線HP"),
    OPEN_EAR("オープンイヤー / イヤーカフ", "オープンイヤー"),
    BONE_CONDUCTION("骨伝導", "骨伝導"),
    ;

    companion object {
        fun fromRaw(raw: String?): AudioSubtype? {
            val trimmed = raw?.trim().orEmpty()
            if (trimmed.isEmpty()) return null
            val lower = trimmed.lowercase()
            return entries.firstOrNull {
                it.name.equals(trimmed, ignoreCase = true) ||
                    it.label.equals(trimmed, ignoreCase = true) ||
                    it.shortLabel.equals(trimmed, ignoreCase = true)
            } ?: when {
                lower.contains("tws") || lower.contains("完全ワイヤレス") || lower.contains("true wireless") -> TWS
                lower.contains("骨伝導") || lower.contains("bone") -> BONE_CONDUCTION
                lower.contains("オープン") || lower.contains("イヤーカフ") || lower.contains("open") -> OPEN_EAR
                (lower.contains("ヘッドホン") || lower.contains("headphone")) &&
                    (lower.contains("有線") || lower.contains("wired")) -> WIRED_HEADPHONE
                lower.contains("ヘッドホン") || lower.contains("headphone") -> WIRELESS_HEADPHONE
                lower.contains("有線") || lower.contains("wired") || lower.contains("iem") -> WIRED_EARPHONE
                lower.contains("ネックバンド") || lower.contains("ワイヤレス") || lower.contains("wireless") -> WIRELESS_NECKBAND
                else -> null
            }
        }
    }
}

enum class AudioFitType(val label: String) {
    CANAL("カナル型"),
    INNER_EAR("インナーイヤー型"),
    OVER_EAR("オーバーイヤー"),
    ON_EAR("オンイヤー"),
    OPEN_EAR("オープンイヤー"),
    ;

    companion object {
        fun fromRaw(raw: String?): AudioFitType? {
            val trimmed = raw?.trim().orEmpty()
            if (trimmed.isEmpty()) return null
            val lower = trimmed.lowercase()
            return entries.firstOrNull {
                it.name.equals(trimmed, ignoreCase = true) || it.label.equals(trimmed, ignoreCase = true)
            } ?: when {
                lower.contains("カナル") || lower.contains("in-ear") || lower.contains("canal") -> CANAL
                lower.contains("インナー") || lower.contains("earbud") -> INNER_EAR
                lower.contains("オーバー") || lower.contains("over-ear") || lower.contains("アラウンド") -> OVER_EAR
                lower.contains("オンイヤー") || lower.contains("on-ear") -> ON_EAR
                lower.contains("オープン") || lower.contains("open") || lower.contains("耳掛け") || lower.contains("カフ") -> OPEN_EAR
                else -> null
            }
        }
    }
}

enum class AudioMultipoint(val label: String) {
    UNSET("未設定"),
    NONE("非対応"),
    TWO_DEVICES("2台"),
    THREE_OR_MORE("3台以上"),
    ;

    companion object {
        fun fromRaw(raw: String?): AudioMultipoint {
            val trimmed = raw?.trim().orEmpty()
            if (trimmed.isEmpty()) return UNSET
            val lower = trimmed.lowercase()
            return entries.firstOrNull {
                it.name.equals(trimmed, ignoreCase = true) || it.label.equals(trimmed, ignoreCase = true)
            } ?: when {
                lower.contains("非対応") || lower.contains("なし") || lower == "false" || lower == "no" -> NONE
                lower.contains("3") || lower.contains("以上") -> THREE_OR_MORE
                lower.contains("2") || lower.contains("対応") || lower == "true" || lower == "yes" -> TWO_DEVICES
                else -> UNSET
            }
        }
    }
}

enum class AudioAncType(val label: String) {
    UNSET("未設定"),
    NONE("なし"),
    SUPPORTED("対応"),
    ADAPTIVE("適応型"),
    ;

    companion object {
        fun fromRaw(raw: String?): AudioAncType {
            val trimmed = raw?.trim().orEmpty()
            if (trimmed.isEmpty()) return UNSET
            val lower = trimmed.lowercase()
            return entries.firstOrNull {
                it.name.equals(trimmed, ignoreCase = true) || it.label.equals(trimmed, ignoreCase = true)
            } ?: when {
                lower.contains("非対応") || lower.contains("なし") || lower == "false" || lower == "none" -> NONE
                lower.contains("適応") || lower.contains("adaptive") || lower.contains("アダプティブ") -> ADAPTIVE
                lower.contains("対応") || lower.contains("あり") || lower.contains("anc") || lower == "true" -> SUPPORTED
                else -> UNSET
            }
        }
    }
}

enum class AudioChargingPort(val label: String) {
    UNSET("未設定"),
    USB_C("USB-C"),
    LIGHTNING("Lightning"),
    MICRO_USB("microUSB"),
    PROPRIETARY("専用端子"),
    NONE_WIRED("充電なし（有線）"),
    ;

    companion object {
        fun fromRaw(raw: String?): AudioChargingPort {
            val trimmed = raw?.trim().orEmpty()
            if (trimmed.isEmpty()) return UNSET
            val lower = trimmed.lowercase()
            return entries.firstOrNull {
                it.name.equals(trimmed, ignoreCase = true) || it.label.equals(trimmed, ignoreCase = true)
            } ?: when {
                lower.contains("type-c") || lower.contains("usb-c") || lower.contains("usbc") -> USB_C
                lower.contains("lightning") -> LIGHTNING
                lower.contains("micro") -> MICRO_USB
                lower.contains("専用") || lower.contains("マグネット") -> PROPRIETARY
                lower.contains("充電なし") || lower.contains("有線") || lower.contains("なし") -> NONE_WIRED
                else -> UNSET
            }
        }
    }
}

object AudioCodecPresets {
    val standardCodecs: List<String> = listOf(
        "SBC",
        "AAC",
        "LDAC",
        "aptX",
        "aptX Adaptive",
        "aptX Lossless",
        "LHDC",
        "LC3",
        "LE Audio",
        "有線のみ",
    )

    fun normalizeList(rawCodecs: List<String>): List<String> {
        val seen = linkedSetOf<String>()
        val result = mutableListOf<String>()
        rawCodecs.forEach { raw ->
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) return@forEach
            val matched = standardCodecs.firstOrNull { it.equals(trimmed, ignoreCase = true) } ?: trimmed
            val key = matched.lowercase()
            if (seen.add(key)) {
                result += matched
            }
        }
        return result
    }
}

enum class AudioSpecIconKey {
    HEADPHONES,
    GRAPHIC_EQ,
    BLUETOOTH,
    NOISE_CONTROL,
    HEARING,
    BATTERY,
    BOLT,
    WATER_DROP,
    SCALE,
    MIC,
    CABLE,
    APPS,
    SPATIAL,
    EVENT,
}

data class AudioSpecDisplayItem(
    val key: String,
    val label: String,
    val value: String,
    val iconKey: AudioSpecIconKey,
)

/**
 * Rich, fully optional audio/earphone specification model serialized into
 * [DeviceEntity.categorySpecsJson]. Unset fields remain empty/null so detail cards,
 * widgets, and PNG exports never display blank filler rows.
 */
@Immutable
data class AudioSpecs(
    // Form & Fit
    val subtype: String = "",
    val fitType: String = "",
    val releaseYear: String = "",
    // Acoustic & Driver
    val driverConfig: String = "",
    val frequencyResponse: String = "",
    val impedanceOhm: String = "",
    val sensitivityDb: String = "",
    // Connectivity & Wireless
    val bluetoothVersion: String = "",
    val codecs: List<String> = emptyList(),
    val multipoint: String = "",
    val wiredTerminal: String = "",
    // ANC & Features
    val ancType: String = "",
    val ancMaxDb: String = "",
    val ambientSound: Boolean? = null,
    val ambientSoundNote: String = "",
    val spatialAudio: Boolean? = null,
    val wearDetection: Boolean? = null,
    val lowLatencyMode: Boolean? = null,
    val micCallNote: String = "",
    // Battery & Charging
    val batteryUnitAncOn: String = "",
    val batteryUnitAncOff: String = "",
    val batteryTotalAncOn: String = "",
    val batteryTotalAncOff: String = "",
    val fastChargingNote: String = "",
    val chargingPort: String = "",
    val wirelessCharging: Boolean? = null,
    // Water Resistance, Physical & Other
    val waterResistance: String = "",
    val weightUnitGrams: String = "",
    val weightCaseGrams: String = "",
    val earTipsMemo: String = "",
    val appEqMemo: String = "",
) : CategorySpecs {

    val subtypeEnum: AudioSubtype?
        get() = AudioSubtype.fromRaw(subtype)

    val fitTypeEnum: AudioFitType?
        get() = AudioFitType.fromRaw(fitType)

    val multipointEnum: AudioMultipoint
        get() = AudioMultipoint.fromRaw(multipoint)

    val ancTypeEnum: AudioAncType
        get() = AudioAncType.fromRaw(ancType)

    val chargingPortEnum: AudioChargingPort
        get() = AudioChargingPort.fromRaw(chargingPort)

    val subtypeLabel: String
        get() = subtypeEnum?.label ?: DeviceDetailSpecSplitter.cleanValue(subtype)

    val subtypeShortLabel: String
        get() = subtypeEnum?.shortLabel ?: DeviceDetailSpecSplitter.cleanValue(subtype)

    val fitTypeLabel: String
        get() = fitTypeEnum?.label ?: DeviceDetailSpecSplitter.cleanValue(fitType)

    val multipointLabel: String
        get() = when {
            multipointEnum != AudioMultipoint.UNSET -> multipointEnum.label
            else -> DeviceDetailSpecSplitter.cleanValue(multipoint)
        }

    val chargingPortLabel: String
        get() = when {
            chargingPortEnum != AudioChargingPort.UNSET -> chargingPortEnum.label
            else -> DeviceDetailSpecSplitter.cleanValue(chargingPort)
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

    fun formatShortBluetoothLabel(): String {
        val cleaned = DeviceDetailSpecSplitter.cleanValue(bluetoothVersion)
        if (cleaned.isEmpty()) return ""
        val stripped = cleaned
            .replace("Bluetooth", "", ignoreCase = true)
            .replace("BT", "", ignoreCase = true)
            .trim()
        return if (stripped.isNotEmpty()) "BT $stripped" else cleaned
    }

    fun formatCodecsSummary(maxItems: Int = 6): String {
        val clean = AudioCodecPresets.normalizeList(codecs)
        if (clean.isEmpty()) return ""
        return if (clean.size <= maxItems) {
            clean.joinToString(" / ")
        } else {
            clean.take(maxItems).joinToString(" / ") + " +${clean.size - maxItems}"
        }
    }

    fun formatAncSummary(): String {
        val type = ancTypeEnum
        val db = DeviceDetailSpecSplitter.cleanValue(ancMaxDb)
        val normalizedDb = if (db.isNotEmpty() && db.all { it.isDigit() || it == '.' || it == '-' }) {
            "${db}dB"
        } else {
            db
        }
        return when {
            type == AudioAncType.NONE -> "なし"
            type == AudioAncType.ADAPTIVE && normalizedDb.isNotEmpty() -> "適応型（最大 $normalizedDb）"
            type == AudioAncType.ADAPTIVE -> "適応型 ANC"
            type == AudioAncType.SUPPORTED && normalizedDb.isNotEmpty() -> "対応（最大 $normalizedDb）"
            type == AudioAncType.SUPPORTED -> "対応"
            normalizedDb.isNotEmpty() -> "最大 $normalizedDb"
            else -> DeviceDetailSpecSplitter.cleanValue(ancType)
        }
    }

    fun formatAmbientSummary(): String {
        val note = DeviceDetailSpecSplitter.cleanValue(ambientSoundNote)
        return when {
            ambientSound == true && note.isNotEmpty() -> "対応（$note）"
            ambientSound == true -> "対応"
            ambientSound == false -> "非対応"
            note.isNotEmpty() -> note
            else -> ""
        }
    }

    fun formatUnitBatterySummary(): String {
        val on = DeviceDetailSpecSplitter.cleanValue(batteryUnitAncOn)
        val off = DeviceDetailSpecSplitter.cleanValue(batteryUnitAncOff)
        return when {
            on.isNotEmpty() && off.isNotEmpty() -> "ANC ON $on / OFF $off"
            on.isNotEmpty() -> "ANC ON $on"
            off.isNotEmpty() -> "ANC OFF $off"
            else -> ""
        }
    }

    fun formatTotalBatterySummary(): String {
        val on = DeviceDetailSpecSplitter.cleanValue(batteryTotalAncOn)
        val off = DeviceDetailSpecSplitter.cleanValue(batteryTotalAncOff)
        return when {
            on.isNotEmpty() && off.isNotEmpty() -> "ANC ON $on / OFF $off"
            on.isNotEmpty() -> "ANC ON $on"
            off.isNotEmpty() -> "ANC OFF $off"
            else -> ""
        }
    }

    fun formatCompactBatterySummary(): String {
        val unitBest = DeviceDetailSpecSplitter.cleanValue(batteryUnitAncOff)
            .ifEmpty { DeviceDetailSpecSplitter.cleanValue(batteryUnitAncOn) }
        val totalBest = DeviceDetailSpecSplitter.cleanValue(batteryTotalAncOff)
            .ifEmpty { DeviceDetailSpecSplitter.cleanValue(batteryTotalAncOn) }
        return when {
            unitBest.isNotEmpty() && totalBest.isNotEmpty() -> "単体 $unitBest / 計 $totalBest"
            unitBest.isNotEmpty() -> "単体 $unitBest"
            totalBest.isNotEmpty() -> "ケース計 $totalBest"
            else -> ""
        }
    }

    fun formatChargingSummary(): String {
        val parts = buildList {
            chargingPortLabel.takeIf { it.isNotEmpty() }?.let { add(it) }
            if (wirelessCharging == true) add("Qi ワイヤレス充電")
            DeviceDetailSpecSplitter.cleanValue(fastChargingNote).takeIf { it.isNotEmpty() }?.let { add(it) }
        }
        return parts.joinToString(" · ")
    }

    fun formatWeightSummary(fallbackWeight: String = ""): String {
        val unit = normalizeGrams(weightUnitGrams)
        val caseW = normalizeGrams(weightCaseGrams)
        return when {
            unit.isNotEmpty() && caseW.isNotEmpty() -> "本体 $unit / ケース $caseW"
            unit.isNotEmpty() -> "本体 $unit"
            caseW.isNotEmpty() -> "ケース $caseW"
            else -> DeviceDetailSpecSplitter.cleanValue(fallbackWeight)
        }
    }

    fun formatCompactWeightLabel(fallbackWeight: String = ""): String {
        val unit = normalizeGrams(weightUnitGrams)
        return when {
            unit.isNotEmpty() -> unit
            else -> DeviceDetailSpecSplitter.cleanValue(fallbackWeight)
        }
    }

    fun formatFeatureBadges(): List<String> = buildList {
        if (ancTypeEnum == AudioAncType.ADAPTIVE) add("適応型ANC")
        else if (ancTypeEnum == AudioAncType.SUPPORTED) add("ANC")
        if (ambientSound == true) add("外音取り込み")
        if (spatialAudio == true) add("空間オーディオ")
        if (wearDetection == true) add("装着検出")
        if (lowLatencyMode == true) add("低遅延モード")
        if (wirelessCharging == true) add("ワイヤレス充電")
    }

    fun formatCardSubtitle(fallbackWater: String = ""): String {
        val parts = buildList {
            subtypeShortLabel.takeIf { it.isNotEmpty() }?.let { add(it) }
            formatShortBluetoothLabel().takeIf { it.isNotEmpty() }?.let { add(it) }
            AudioCodecPresets.normalizeList(codecs).firstOrNull {
                it.equals("LDAC", true) || it.contains("aptX", true) || it.equals("LHDC", true) || it.equals("LE Audio", true)
            }?.let { add(it) }
                ?: AudioCodecPresets.normalizeList(codecs).firstOrNull()?.let { add(it) }
            if (ancTypeEnum == AudioAncType.ADAPTIVE || ancTypeEnum == AudioAncType.SUPPORTED) {
                add("ANC")
            }
            val ip = DeviceDetailSpecSplitter.cleanValue(waterResistance).ifEmpty {
                DeviceDetailSpecSplitter.cleanValue(fallbackWater)
            }
            if (size < 3 && ip.isNotEmpty()) add(ip)
        }
        return parts.take(3).joinToString(" · ")
    }

    fun formatHeroHeadline(): String = when {
        subtypeShortLabel.isNotEmpty() && fitTypeLabel.isNotEmpty() -> "$subtypeShortLabel · $fitTypeLabel"
        subtypeLabel.isNotEmpty() -> subtypeLabel
        fitTypeLabel.isNotEmpty() -> fitTypeLabel
        formatBluetoothLabel().isNotEmpty() -> formatBluetoothLabel()
        else -> "イヤホン・オーディオ"
    }

    /**
     * Ordered non-empty highlight tiles for Detail Bento grids, Mini Spec Widget, and PNG exports.
     */
    fun buildPrimaryTiles(
        fallbackWater: String = "",
        fallbackWeight: String = "",
    ): List<AudioSpecDisplayItem> = buildList {
        val driver = DeviceDetailSpecSplitter.cleanValue(driverConfig)
        if (driver.isNotEmpty()) {
            add(AudioSpecDisplayItem("driver", "ドライバー", driver, AudioSpecIconKey.GRAPHIC_EQ))
        }
        val bt = formatBluetoothLabel()
        if (bt.isNotEmpty()) {
            add(AudioSpecDisplayItem("bluetooth", "Bluetooth", bt, AudioSpecIconKey.BLUETOOTH))
        }
        val codecLine = formatCodecsSummary(maxItems = 4)
        if (codecLine.isNotEmpty()) {
            add(AudioSpecDisplayItem("codecs", "対応コーデック", codecLine, AudioSpecIconKey.GRAPHIC_EQ))
        }
        val anc = formatAncSummary()
        if (anc.isNotEmpty()) {
            add(AudioSpecDisplayItem("anc", "ノイズキャンセリング", anc, AudioSpecIconKey.NOISE_CONTROL))
        }
        val batt = formatCompactBatterySummary()
        if (batt.isNotEmpty()) {
            add(AudioSpecDisplayItem("battery", "再生時間", batt, AudioSpecIconKey.BATTERY))
        }
        val ip = DeviceDetailSpecSplitter.cleanValue(waterResistance)
            .ifEmpty { DeviceDetailSpecSplitter.cleanValue(fallbackWater) }
        if (ip.isNotEmpty()) {
            add(AudioSpecDisplayItem("water", "防水・防塵", ip, AudioSpecIconKey.WATER_DROP))
        }
        val weight = formatWeightSummary(fallbackWeight)
        if (weight.isNotEmpty()) {
            add(AudioSpecDisplayItem("weight", "重量", weight, AudioSpecIconKey.SCALE))
        }
        val wired = DeviceDetailSpecSplitter.cleanValue(wiredTerminal)
        if (wired.isNotEmpty()) {
            add(AudioSpecDisplayItem("wired", "有線端子", wired, AudioSpecIconKey.CABLE))
        }
    }

    /**
     * Complete non-empty detail rows for Detail screen sections.
     */
    fun buildDetailedRows(
        fallbackWater: String = "",
        fallbackWeight: String = "",
    ): List<AudioSpecDisplayItem> = buildList {
        subtypeLabel.takeIf { it.isNotEmpty() }?.let {
            add(AudioSpecDisplayItem("subtype", "タイプ", it, AudioSpecIconKey.HEADPHONES))
        }
        fitTypeLabel.takeIf { it.isNotEmpty() }?.let {
            add(AudioSpecDisplayItem("fit", "装着形式", it, AudioSpecIconKey.HEADPHONES))
        }
        DeviceDetailSpecSplitter.cleanValue(driverConfig).takeIf { it.isNotEmpty() }?.let {
            add(AudioSpecDisplayItem("driver", "ドライバー構成", it, AudioSpecIconKey.GRAPHIC_EQ))
        }
        DeviceDetailSpecSplitter.cleanValue(frequencyResponse).takeIf { it.isNotEmpty() }?.let {
            add(AudioSpecDisplayItem("freq", "再生周波数帯域", it, AudioSpecIconKey.GRAPHIC_EQ))
        }
        normalizeUnit(impedanceOhm, "Ω").takeIf { it.isNotEmpty() }?.let {
            add(AudioSpecDisplayItem("impedance", "インピーダンス", it, AudioSpecIconKey.GRAPHIC_EQ))
        }
        normalizeUnit(sensitivityDb, "dB").takeIf { it.isNotEmpty() }?.let {
            add(AudioSpecDisplayItem("sensitivity", "音圧感度", it, AudioSpecIconKey.GRAPHIC_EQ))
        }
        formatBluetoothLabel().takeIf { it.isNotEmpty() }?.let {
            add(AudioSpecDisplayItem("bluetooth", "Bluetooth", it, AudioSpecIconKey.BLUETOOTH))
        }
        formatCodecsSummary(maxItems = 10).takeIf { it.isNotEmpty() }?.let {
            add(AudioSpecDisplayItem("codecs", "対応コーデック", it, AudioSpecIconKey.BLUETOOTH))
        }
        multipointLabel.takeIf { it.isNotEmpty() }?.let {
            add(AudioSpecDisplayItem("multipoint", "マルチポイント", it, AudioSpecIconKey.BLUETOOTH))
        }
        DeviceDetailSpecSplitter.cleanValue(wiredTerminal).takeIf { it.isNotEmpty() }?.let {
            add(AudioSpecDisplayItem("wired", "有線端子・リケーブル", it, AudioSpecIconKey.CABLE))
        }
        formatAncSummary().takeIf { it.isNotEmpty() }?.let {
            add(AudioSpecDisplayItem("anc", "ノイズキャンセリング", it, AudioSpecIconKey.NOISE_CONTROL))
        }
        formatAmbientSummary().takeIf { it.isNotEmpty() }?.let {
            add(AudioSpecDisplayItem("ambient", "外音取り込み", it, AudioSpecIconKey.HEARING))
        }
        spatialAudio?.let {
            add(AudioSpecDisplayItem("spatial", "空間オーディオ", if (it) "対応" else "非対応", AudioSpecIconKey.SPATIAL))
        }
        wearDetection?.let {
            add(AudioSpecDisplayItem("wear", "装着検出", if (it) "対応" else "非対応", AudioSpecIconKey.HEADPHONES))
        }
        lowLatencyMode?.let {
            add(AudioSpecDisplayItem("latency", "低遅延 / ゲームモード", if (it) "対応" else "非対応", AudioSpecIconKey.BOLT))
        }
        DeviceDetailSpecSplitter.cleanValue(micCallNote).takeIf { it.isNotEmpty() }?.let {
            add(AudioSpecDisplayItem("mic", "マイク・通話ノイキャン", it, AudioSpecIconKey.MIC))
        }
        formatUnitBatterySummary().takeIf { it.isNotEmpty() }?.let {
            add(AudioSpecDisplayItem("batt_unit", "本体単体再生", it, AudioSpecIconKey.BATTERY))
        }
        formatTotalBatterySummary().takeIf { it.isNotEmpty() }?.let {
            add(AudioSpecDisplayItem("batt_total", "ケース込み合計再生", it, AudioSpecIconKey.BATTERY))
        }
        DeviceDetailSpecSplitter.cleanValue(fastChargingNote).takeIf { it.isNotEmpty() }?.let {
            add(AudioSpecDisplayItem("fast_charge", "急速充電", it, AudioSpecIconKey.BOLT))
        }
        chargingPortLabel.takeIf { it.isNotEmpty() }?.let {
            add(AudioSpecDisplayItem("charge_port", "充電端子", it, AudioSpecIconKey.CABLE))
        }
        wirelessCharging?.let {
            add(AudioSpecDisplayItem("qi", "ワイヤレス充電（Qi）", if (it) "対応" else "非対応", AudioSpecIconKey.BOLT))
        }
        DeviceDetailSpecSplitter.cleanValue(waterResistance)
            .ifEmpty { DeviceDetailSpecSplitter.cleanValue(fallbackWater) }
            .takeIf { it.isNotEmpty() }
            ?.let {
                add(AudioSpecDisplayItem("water", "防水・防塵", it, AudioSpecIconKey.WATER_DROP))
            }
        formatWeightSummary(fallbackWeight).takeIf { it.isNotEmpty() }?.let {
            add(AudioSpecDisplayItem("weight", "重量", it, AudioSpecIconKey.SCALE))
        }
        DeviceDetailSpecSplitter.cleanValue(earTipsMemo).takeIf { it.isNotEmpty() }?.let {
            add(AudioSpecDisplayItem("eartips", "イヤーピース", it, AudioSpecIconKey.HEADPHONES))
        }
        DeviceDetailSpecSplitter.cleanValue(appEqMemo).takeIf { it.isNotEmpty() }?.let {
            add(AudioSpecDisplayItem("app_eq", "専用アプリ / EQ", it, AudioSpecIconKey.APPS))
        }
        DeviceDetailSpecSplitter.cleanValue(releaseYear).takeIf { it.isNotEmpty() }?.let {
            add(AudioSpecDisplayItem("release_year", "発売年", it, AudioSpecIconKey.EVENT))
        }
    }

    override fun filledFieldCount(): Int {
        var count = 0
        listOf(
            subtype, fitType, releaseYear, driverConfig, frequencyResponse,
            impedanceOhm, sensitivityDb, bluetoothVersion, multipoint, wiredTerminal,
            ancType, ancMaxDb, ambientSoundNote, micCallNote,
            batteryUnitAncOn, batteryUnitAncOff, batteryTotalAncOn, batteryTotalAncOff,
            fastChargingNote, chargingPort, waterResistance,
            weightUnitGrams, weightCaseGrams, earTipsMemo, appEqMemo,
        ).forEach { if (it.isNotBlank()) count++ }
        if (codecs.isNotEmpty()) count++
        if (ambientSound != null) count++
        if (spatialAudio != null) count++
        if (wearDetection != null) count++
        if (lowLatencyMode != null) count++
        if (wirelessCharging != null) count++
        return count
    }

    override fun isEmpty(): Boolean = filledFieldCount() == 0

    fun mergeWith(incoming: AudioSpecs, overwriteAll: Boolean): AudioSpecs {
        fun pickStr(existing: String, next: String): String {
            val clean = next.trim()
            if (clean.isEmpty()) return existing
            return if (overwriteAll || existing.isBlank()) clean else existing
        }
        fun pickBool(existing: Boolean?, next: Boolean?): Boolean? {
            if (next == null) return existing
            return if (overwriteAll || existing == null) next else existing
        }
        val mergedCodecs = when {
            incoming.codecs.isEmpty() -> codecs
            overwriteAll || codecs.isEmpty() -> AudioCodecPresets.normalizeList(incoming.codecs)
            else -> AudioCodecPresets.normalizeList(codecs + incoming.codecs)
        }
        return AudioSpecs(
            subtype = pickStr(subtype, incoming.subtype),
            fitType = pickStr(fitType, incoming.fitType),
            releaseYear = pickStr(releaseYear, incoming.releaseYear),
            driverConfig = pickStr(driverConfig, incoming.driverConfig),
            frequencyResponse = pickStr(frequencyResponse, incoming.frequencyResponse),
            impedanceOhm = pickStr(impedanceOhm, incoming.impedanceOhm),
            sensitivityDb = pickStr(sensitivityDb, incoming.sensitivityDb),
            bluetoothVersion = pickStr(bluetoothVersion, incoming.bluetoothVersion),
            codecs = mergedCodecs,
            multipoint = pickStr(multipoint, incoming.multipoint),
            wiredTerminal = pickStr(wiredTerminal, incoming.wiredTerminal),
            ancType = pickStr(ancType, incoming.ancType),
            ancMaxDb = pickStr(ancMaxDb, incoming.ancMaxDb),
            ambientSound = pickBool(ambientSound, incoming.ambientSound),
            ambientSoundNote = pickStr(ambientSoundNote, incoming.ambientSoundNote),
            spatialAudio = pickBool(spatialAudio, incoming.spatialAudio),
            wearDetection = pickBool(wearDetection, incoming.wearDetection),
            lowLatencyMode = pickBool(lowLatencyMode, incoming.lowLatencyMode),
            micCallNote = pickStr(micCallNote, incoming.micCallNote),
            batteryUnitAncOn = pickStr(batteryUnitAncOn, incoming.batteryUnitAncOn),
            batteryUnitAncOff = pickStr(batteryUnitAncOff, incoming.batteryUnitAncOff),
            batteryTotalAncOn = pickStr(batteryTotalAncOn, incoming.batteryTotalAncOn),
            batteryTotalAncOff = pickStr(batteryTotalAncOff, incoming.batteryTotalAncOff),
            fastChargingNote = pickStr(fastChargingNote, incoming.fastChargingNote),
            chargingPort = pickStr(chargingPort, incoming.chargingPort),
            wirelessCharging = pickBool(wirelessCharging, incoming.wirelessCharging),
            waterResistance = pickStr(waterResistance, incoming.waterResistance),
            weightUnitGrams = pickStr(weightUnitGrams, incoming.weightUnitGrams),
            weightCaseGrams = pickStr(weightCaseGrams, incoming.weightCaseGrams),
            earTipsMemo = pickStr(earTipsMemo, incoming.earTipsMemo),
            appEqMemo = pickStr(appEqMemo, incoming.appEqMemo),
        )
    }

    companion object {
        private fun normalizeGrams(raw: String): String = normalizeUnit(raw, "g")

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

/**
 * Schema-versioned JSON codec for [DeviceEntity.categorySpecsJson].
 * Tolerates missing keys, nulls, legacy payloads, and unknown future fields without throwing.
 */
object CategorySpecsCodec {
    private const val CURRENT_SCHEMA = 1
    private const val TYPE_AUDIO = "AUDIO"

    fun encodeAudioSpecs(specs: AudioSpecs): String? {
        if (specs.isEmpty()) return null
        val obj = JSONObject().apply {
            put("schema", CURRENT_SCHEMA)
            put("type", TYPE_AUDIO)
            putIfNonBlank("subtype", specs.subtype)
            putIfNonBlank("fitType", specs.fitType)
            putIfNonBlank("releaseYear", specs.releaseYear)
            putIfNonBlank("driverConfig", specs.driverConfig)
            putIfNonBlank("frequencyResponse", specs.frequencyResponse)
            putIfNonBlank("impedanceOhm", specs.impedanceOhm)
            putIfNonBlank("sensitivityDb", specs.sensitivityDb)
            putIfNonBlank("bluetoothVersion", specs.bluetoothVersion)
            val normalizedCodecs = AudioCodecPresets.normalizeList(specs.codecs)
            if (normalizedCodecs.isNotEmpty()) {
                put("codecs", JSONArray().apply { normalizedCodecs.forEach { put(it) } })
            }
            putIfNonBlank("multipoint", specs.multipoint)
            putIfNonBlank("wiredTerminal", specs.wiredTerminal)
            putIfNonBlank("ancType", specs.ancType)
            putIfNonBlank("ancMaxDb", specs.ancMaxDb)
            specs.ambientSound?.let { put("ambientSound", it) }
            putIfNonBlank("ambientSoundNote", specs.ambientSoundNote)
            specs.spatialAudio?.let { put("spatialAudio", it) }
            specs.wearDetection?.let { put("wearDetection", it) }
            specs.lowLatencyMode?.let { put("lowLatencyMode", it) }
            putIfNonBlank("micCallNote", specs.micCallNote)
            putIfNonBlank("batteryUnitAncOn", specs.batteryUnitAncOn)
            putIfNonBlank("batteryUnitAncOff", specs.batteryUnitAncOff)
            putIfNonBlank("batteryTotalAncOn", specs.batteryTotalAncOn)
            putIfNonBlank("batteryTotalAncOff", specs.batteryTotalAncOff)
            putIfNonBlank("fastChargingNote", specs.fastChargingNote)
            putIfNonBlank("chargingPort", specs.chargingPort)
            specs.wirelessCharging?.let { put("wirelessCharging", it) }
            putIfNonBlank("waterResistance", specs.waterResistance)
            putIfNonBlank("weightUnitGrams", specs.weightUnitGrams)
            putIfNonBlank("weightCaseGrams", specs.weightCaseGrams)
            putIfNonBlank("earTipsMemo", specs.earTipsMemo)
            putIfNonBlank("appEqMemo", specs.appEqMemo)
        }
        return obj.toString()
    }

    fun decodeAudioSpecs(rawJson: String?): AudioSpecs {
        val trimmed = rawJson?.trim().orEmpty()
        if (trimmed.isEmpty() || !trimmed.startsWith("{")) return AudioSpecs()
        val obj = runCatching { JSONObject(trimmed) }.getOrNull() ?: return AudioSpecs()
        val type = cleanStr(obj, "type")
        if (type.isNotEmpty() && !type.equals(TYPE_AUDIO, ignoreCase = true)) {
            // Belongs to another future category spec (e.g. SMARTWATCH / PC)
            return AudioSpecs()
        }
        return decodeAudioSpecsFromJsonObject(obj)
    }

    fun decodeAudioSpecsFromJsonObject(obj: JSONObject): AudioSpecs {
        val codecs = parseCodecs(obj.opt("codecs"))
        val subtypeRaw = cleanStr(obj, "subtype")
        val fitRaw = cleanStr(obj, "fitType")
        val multipointRaw = cleanStr(obj, "multipoint")
        val ancTypeRaw = cleanStr(obj, "ancType")
        val chargePortRaw = cleanStr(obj, "chargingPort")

        return AudioSpecs(
            subtype = AudioSubtype.fromRaw(subtypeRaw)?.name ?: subtypeRaw,
            fitType = AudioFitType.fromRaw(fitRaw)?.name ?: fitRaw,
            releaseYear = cleanStr(obj, "releaseYear"),
            driverConfig = cleanStr(obj, "driverConfig"),
            frequencyResponse = cleanStr(obj, "frequencyResponse"),
            impedanceOhm = cleanStr(obj, "impedanceOhm"),
            sensitivityDb = cleanStr(obj, "sensitivityDb"),
            bluetoothVersion = cleanStr(obj, "bluetoothVersion"),
            codecs = codecs,
            multipoint = AudioMultipoint.fromRaw(multipointRaw).takeIf { it != AudioMultipoint.UNSET }?.name
                ?: multipointRaw,
            wiredTerminal = cleanStr(obj, "wiredTerminal"),
            ancType = AudioAncType.fromRaw(ancTypeRaw).takeIf { it != AudioAncType.UNSET }?.name
                ?: ancTypeRaw,
            ancMaxDb = cleanStr(obj, "ancMaxDb"),
            ambientSound = optNullableBool(obj, "ambientSound"),
            ambientSoundNote = cleanStr(obj, "ambientSoundNote"),
            spatialAudio = optNullableBool(obj, "spatialAudio"),
            wearDetection = optNullableBool(obj, "wearDetection"),
            lowLatencyMode = optNullableBool(obj, "lowLatencyMode"),
            micCallNote = cleanStr(obj, "micCallNote"),
            batteryUnitAncOn = cleanStr(obj, "batteryUnitAncOn"),
            batteryUnitAncOff = cleanStr(obj, "batteryUnitAncOff"),
            batteryTotalAncOn = cleanStr(obj, "batteryTotalAncOn"),
            batteryTotalAncOff = cleanStr(obj, "batteryTotalAncOff"),
            fastChargingNote = cleanStr(obj, "fastChargingNote"),
            chargingPort = AudioChargingPort.fromRaw(chargePortRaw)
                .takeIf { it != AudioChargingPort.UNSET }?.name
                ?: chargePortRaw,
            wirelessCharging = optNullableBool(obj, "wirelessCharging"),
            waterResistance = cleanStr(obj, "waterResistance"),
            weightUnitGrams = cleanStr(obj, "weightUnitGrams"),
            weightCaseGrams = cleanStr(obj, "weightCaseGrams"),
            earTipsMemo = cleanStr(obj, "earTipsMemo"),
            appEqMemo = cleanStr(obj, "appEqMemo"),
        )
    }

    fun encodeWatchSpecs(specs: WatchSpecs): String? = WatchSpecsCodec.encode(specs)

    fun decodeWatchSpecs(rawJson: String?): WatchSpecs = WatchSpecsCodec.decode(rawJson)

    fun decodeWatchSpecsFromJsonObject(obj: JSONObject): WatchSpecs = WatchSpecsCodec.decodeFromJsonObject(obj)

    fun encodePcSpecs(specs: PcSpecs): String? = PcSpecsCodec.encode(specs)

    fun decodePcSpecs(rawJson: String?): PcSpecs = PcSpecsCodec.decode(rawJson)

    fun decodePcSpecsFromJsonObject(obj: JSONObject): PcSpecs = PcSpecsCodec.decodeFromJsonObject(obj)

    /**
     * Validates and normalizes `categorySpecsJson` during backup import across all categories.
     */
    fun sanitizeCategorySpecsJson(rawJson: String?, category: DeviceCategory): String? {
        val trimmed = rawJson?.trim().orEmpty()
        if (trimmed.isEmpty() || !trimmed.startsWith("{")) return null
        val obj = runCatching { JSONObject(trimmed) }.getOrNull() ?: return null
        return when (category) {
            DeviceCategory.EARPHONES -> encodeAudioSpecs(decodeAudioSpecsFromJsonObject(obj))
            DeviceCategory.SMARTWATCH -> encodeWatchSpecs(decodeWatchSpecsFromJsonObject(obj))
            DeviceCategory.PC -> encodePcSpecs(decodePcSpecsFromJsonObject(obj))
            else -> obj.toString().takeIf { it.length <= 32_768 }
        }
    }

    private fun parseCodecs(raw: Any?): List<String> {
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
        return AudioCodecPresets.normalizeList(list)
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
