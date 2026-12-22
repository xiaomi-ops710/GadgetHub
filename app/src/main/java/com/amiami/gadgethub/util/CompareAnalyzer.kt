package com.amiami.gadgethub.util

import com.amiami.gadgethub.data.AudioAncType
import com.amiami.gadgethub.data.AudioMultipoint
import com.amiami.gadgethub.data.CompareSpecDraft
import com.amiami.gadgethub.data.DeviceCategory
import com.amiami.gadgethub.data.DeviceEntity
import com.amiami.gadgethub.data.PcCoolingType
import com.amiami.gadgethub.data.PcDisplayPanelType
import com.amiami.gadgethub.data.PcGpuType
import com.amiami.gadgethub.data.PcMemoryUpgradeability
import com.amiami.gadgethub.data.PcSubtype
import com.amiami.gadgethub.data.PcWifiStandard
import com.amiami.gadgethub.data.PcWiredLan
import com.amiami.gadgethub.data.WatchGpsType
import com.amiami.gadgethub.data.WatchNfcPayment
import com.amiami.gadgethub.data.WatchPanelType
import kotlin.math.roundToInt

enum class CompareCategoryMode {
    MOBILE,
    AUDIO,
    WATCH,
    PC,
    MIXED,
}

enum class AudioScoreAxis(val label: String) {
    DRIVER_ACOUSTICS("音質・ドライバー"),
    ANC_AMBIENT("ANC・外音"),
    CODECS_BT("コーデック・接続"),
    BATTERY("バッテリー"),
    PORTABILITY_WATER("携帯性・防水"),
    FEATURES("機能性"),
    VALUE_PRICE("価格コスパ"),
}

data class AudioScoreSummary(
    val totalScore: Int,
    val axisScores: Map<AudioScoreAxis, Int>,
)

enum class WatchScoreAxis(val label: String) {
    DISPLAY("ディスプレイ"),
    BATTERY("バッテリー"),
    GPS("GPS・測位"),
    HEALTH("ヘルスケア"),
    PAYMENT_CONNECTIVITY("決済・通信"),
    DURABILITY("耐久性"),
    VALUE("コスパ"),
}

data class WatchScoreSummary(
    val totalScore: Int,
    val axisScores: Map<WatchScoreAxis, Int>,
)

enum class PcScoreAxis(val label: String) {
    CPU("CPU・NPU"),
    GPU("GPU・描画"),
    MEMORY_EXPANSION("メモリ・拡張性"),
    DISPLAY("ディスプレイ"),
    CONNECTIVITY_PORTS("通信・ポート"),
    PORTABILITY_COMPACTNESS("携帯性・省スペース"),
    VALUE("コスパ"),
}

data class PcScoreSummary(
    val totalScore: Int,
    val axisScores: Map<PcScoreAxis, Int>,
    val includedAxes: List<PcScoreAxis> = PcScoreAxis.entries,
)

enum class ScoreAxis(val label: String) {
    FELICA("FeliCa"),
    FLAT_DISPLAY("フラット画面"),
    SPEAKER("スピーカー音質"),
    PERFORMANCE("処理性能"),
    BATTERY_CHARGING("電池・充電"),
    SIZE_WEIGHT("サイズ・重さ"),
    LONG_UPDATES("長期アプデ"),
    VALUE_PRICE("価格コスパ"),
}

data class CompareWeights(
    val values: Map<ScoreAxis, Float> = ScoreAxis.entries.associateWith { 3f },
) {
    fun weightOf(axis: ScoreAxis): Float = values[axis] ?: 3f

    fun updated(axis: ScoreAxis, value: Float): CompareWeights =
        copy(values = values + (axis to value.coerceIn(0f, 5f)))
}

enum class ScoreWeightPreset(
    val label: String,
    val weights: CompareWeights,
) {
    BALANCED(
        label = "バランス",
        weights = CompareWeights(
            ScoreAxis.entries.associateWith { 3f },
        ),
    ),
    FELICA_PRACTICAL(
        label = "FeliCa・実用",
        weights = CompareWeights(
            mapOf(
                ScoreAxis.FELICA to 5f,
                ScoreAxis.FLAT_DISPLAY to 3f,
                ScoreAxis.SPEAKER to 2f,
                ScoreAxis.PERFORMANCE to 3f,
                ScoreAxis.BATTERY_CHARGING to 4f,
                ScoreAxis.SIZE_WEIGHT to 4f,
                ScoreAxis.LONG_UPDATES to 4f,
                ScoreAxis.VALUE_PRICE to 4f,
            ),
        ),
    ),
    PERFORMANCE_GAME(
        label = "性能・ゲーム",
        weights = CompareWeights(
            mapOf(
                ScoreAxis.FELICA to 1f,
                ScoreAxis.FLAT_DISPLAY to 5f,
                ScoreAxis.SPEAKER to 4f,
                ScoreAxis.PERFORMANCE to 5f,
                ScoreAxis.BATTERY_CHARGING to 4f,
                ScoreAxis.SIZE_WEIGHT to 2f,
                ScoreAxis.LONG_UPDATES to 3f,
                ScoreAxis.VALUE_PRICE to 3f,
            ),
        ),
    ),
    BATTERY_AUDIO(
        label = "電池・音質",
        weights = CompareWeights(
            mapOf(
                ScoreAxis.FELICA to 3f,
                ScoreAxis.FLAT_DISPLAY to 4f,
                ScoreAxis.SPEAKER to 5f,
                ScoreAxis.PERFORMANCE to 3f,
                ScoreAxis.BATTERY_CHARGING to 5f,
                ScoreAxis.SIZE_WEIGHT to 2f,
                ScoreAxis.LONG_UPDATES to 3f,
                ScoreAxis.VALUE_PRICE to 3f,
            ),
        ),
    );

    fun matches(current: CompareWeights): Boolean =
        ScoreAxis.entries.all { axis ->
            current.weightOf(axis).roundToInt() == weights.weightOf(axis).roundToInt()
        }
}

data class DeviceScoreSummary(
    val totalScore: Int,
    val axisScores: Map<ScoreAxis, Int>,
)

object CompareAnalyzer {
    private val parensRegex = Regex("[（(][^）)]*[）)]")
    private val whitespaceRegex = Regex("[\\s　]+")
    private val numberRegex = Regex("(\\d{3,5})")
    private val gramRegex = Regex("(\\d{2,3})\\s*g", RegexOption.IGNORE_CASE)
    private val wattRegex = Regex("(\\d{2,3})\\s*W", RegexOption.IGNORE_CASE)
    private val priceRegex = Regex("(\\d{1,3}(?:,\\d{3})+)")
    private val audioGramRegex = Regex("(\\d{1,4}(?:\\.\\d{1,2})?)\\s*g", RegexOption.IGNORE_CASE)
    private val hoursRegex = Regex("(\\d{1,3}(?:\\.\\d{1,2})?)\\s*(?:時間|h|hr|hrs)", RegexOption.IGNORE_CASE)
    private val ancDbRegex = Regex("-?(\\d{1,2}(?:\\.\\d)?)\\s*dB", RegexOption.IGNORE_CASE)

    private val daysRegex = Regex("(\\d{1,3}(?:\\.\\d{1,2})?)\\s*(?:日間|日|days?|d\\b)", RegexOption.IGNORE_CASE)
    private val nitsRegex = Regex("(\\d{3,4})\\s*(?:ニト|nits?)", RegexOption.IGNORE_CASE)
    private val pcKgRegex = Regex("(\\d{1,2}(?:\\.\\d{1,3})?)\\s*kg", RegexOption.IGNORE_CASE)
    private val pcGramRegex = Regex("(\\d{2,5}(?:\\.\\d{1,2})?)\\s*g\\b", RegexOption.IGNORE_CASE)
    private val pcGbRegex = Regex("(\\d{1,4})\\s*GB", RegexOption.IGNORE_CASE)
    private val pcTbRegex = Regex("(\\d{1,2}(?:\\.\\d{1,2})?)\\s*TB", RegexOption.IGNORE_CASE)
    private val hzRegex = Regex("(\\d{2,3})\\s*Hz", RegexOption.IGNORE_CASE)
    private val topsRegex = Regex("(\\d{1,3})\\s*TOPS", RegexOption.IGNORE_CASE)

    fun resolveCategoryMode(specs: List<CompareSpecDraft>): CompareCategoryMode {
        val valid = specs.filter { it.name.isNotBlank() }
        if (valid.isEmpty()) return CompareCategoryMode.MOBILE
        val buckets = valid.map { spec ->
            when (spec.category) {
                DeviceCategory.EARPHONES -> CompareCategoryMode.AUDIO
                DeviceCategory.SMARTWATCH -> CompareCategoryMode.WATCH
                DeviceCategory.PC -> CompareCategoryMode.PC
                else -> CompareCategoryMode.MOBILE
            }
        }.toSet()
        return if (buckets.size > 1) CompareCategoryMode.MIXED else buckets.first()
    }

    /**
     * Normalizes equivalent hardware spec labels so実質同じ特徴 (e.g. "対応（Apple Pay）" vs "対応",
     * "ステレオ" vs "ステレオスピーカー") are not falsely marked as different.
     */
    fun normalizeForComparison(rowKey: String, rawValue: String): String {
        val cleaned = rawValue.trim()
        if (cleaned.isEmpty()) return ""
        val withoutParens = parensRegex.replace(cleaned, "").trim()
        if (withoutParens.isEmpty() || withoutParens == "要確認" || withoutParens == "未入力" || withoutParens == "未確認" || withoutParens == "—") {
            return ""
        }

        val lower = whitespaceRegex.replace(withoutParens.lowercase(), "")
        return when (rowKey) {
            "felica", "audio_ambient", "audio_spatial", "watch_aod", "watch_lte", "watch_calling",
            "pc_touch", "pc_backlight", "pc_custom" -> when {
                lower.contains("非対応") || lower.contains("なし") || lower == "×" -> "非対応"
                lower.contains("対応") || lower.contains("あり") || lower == "○" -> "対応"
                else -> lower
            }

            "speaker" -> when {
                lower.contains("bose") || lower.contains("2.1") -> "bose2.1ch"
                lower.contains("モノラル") || lower.contains("mono") -> "モノラル"
                lower.contains("ステレオ") || lower.contains("デュアル") || lower.contains("stereo") -> "ステレオ"
                else -> lower
            }

            "water" -> when {
                lower.contains("en13319") || lower.contains("100m") || lower.contains("10atm") -> "10atm"
                lower.contains("5atm") || lower.contains("50m") -> "5atm"
                lower.contains("ip68") -> "ip68"
                lower.contains("ip67") -> "ip67"
                lower.contains("ip55") -> "ip55"
                lower.contains("ip54") -> "ip54"
                lower.contains("ipx7") -> "ipx7"
                lower.contains("ipx5") -> "ipx5"
                lower.contains("ipx4") -> "ipx4"
                lower.contains("非対応") -> "非対応"
                else -> lower
            }

            else -> lower
                .replace("約", "")
                .replace("目安", "")
                .replace("前後", "")
                .replace("スピーカー", "")
        }
    }

    /**
     * Returns concise cell display text so Japanese words don't wrap awkwardly in narrow columns,
     * and normalizes price ("¥") and unset SIM ("—") formats consistently.
     */
    fun formatCellDisplay(rowKey: String, rawValue: String): String {
        val trimmed = rawValue.trim()
        if (trimmed.isEmpty()) return "未入力"
        return when (rowKey) {
            "speaker" -> trimmed
                .replace("ステレオスピーカー", "ステレオ")
                .replace("Bose 2.1chスピーカー", "Bose 2.1ch")
            "display" -> trimmed
                .replace("フラット", "平面")
            "price" -> DeviceDetailSpecSplitter.formatPriceDisplay(trimmed).ifBlank { "未入力" }
            "sim" -> DeviceDetailSpecSplitter.cleanSimValue(trimmed).ifBlank { "—" }
            "camera" -> trimmed
                .replace("背面: ", "背面 ")
                .replace("前面: ", "前面 ")
            else -> trimmed
        }
    }

    fun hasMeaningfulDifference(rowKey: String, rawValues: List<String>): Boolean {
        val normalized = rawValues
            .map { normalizeForComparison(rowKey, it) }
            .filter { it.isNotEmpty() }
            .distinct()
        return normalized.size > 1
    }

    /**
     * Strips redundant "（要確認）" suffix in compact list preview rows when the card
     * already carries a subtle verification badge.
     */
    fun stripVerificationSuffix(raw: String): String {
        val stripped = raw
            .replace("（詳細要確認）", "")
            .replace("（要確認）", "")
            .replace("（RAM要確認）", "")
            .trim()
        return if (stripped == "要確認" || stripped.isEmpty()) "未確認" else stripped
    }

    fun computeScore(spec: CompareSpecDraft, weights: CompareWeights): DeviceScoreSummary {
        if (spec.name.isBlank()) {
            return DeviceScoreSummary(0, ScoreAxis.entries.associateWith { 0 })
        }

        val axisScores = mapOf(
            ScoreAxis.FELICA to scoreFelica(spec.felicaSupport),
            ScoreAxis.FLAT_DISPLAY to scoreFlatDisplay(spec.displaySpec),
            ScoreAxis.SPEAKER to scoreSpeaker(spec.speaker),
            ScoreAxis.PERFORMANCE to scorePerformance(spec.soc),
            ScoreAxis.BATTERY_CHARGING to scoreBatteryCharging(spec.battery, spec.charging),
            ScoreAxis.SIZE_WEIGHT to scoreSizeWeight(spec.weight, spec.displaySpec),
            ScoreAxis.LONG_UPDATES to scoreLongUpdates(spec.osRom, spec.name),
            ScoreAxis.VALUE_PRICE to scoreValuePrice(spec.referencePrice, spec.soc),
        )

        var weightedSum = 0f
        var weightTotal = 0f
        for (axis in ScoreAxis.entries) {
            val w = weights.weightOf(axis)
            weightedSum += (axisScores[axis] ?: 50) * w
            weightTotal += w
        }
        val total = if (weightTotal <= 0f) {
            axisScores.values.average().roundToInt()
        } else {
            (weightedSum / weightTotal).roundToInt().coerceIn(0, 100)
        }
        return DeviceScoreSummary(totalScore = total, axisScores = axisScores)
    }

    private fun scoreFelica(raw: String): Int {
        val norm = normalizeForComparison("felica", raw)
        return when (norm) {
            "対応" -> 96
            "非対応" -> 22
            else -> 50
        }
    }

    private fun scoreFlatDisplay(raw: String): Int {
        val lower = raw.lowercase()
        if (lower.isBlank() || lower == "要確認") return 55
        var score = 62
        if (lower.contains("フラット") || lower.contains("平面") || lower.contains("iphone") || lower.contains("oled")) {
            score += 18
        }
        if (lower.contains("185hz") || lower.contains("144hz")) score += 16
        else if (lower.contains("120hz")) score += 12
        else if (lower.contains("60hz")) score -= 6
        if (lower.contains("oled") || lower.contains("amoled")) score += 4
        return score.coerceIn(30, 100)
    }

    private fun scoreSpeaker(raw: String): Int {
        val norm = normalizeForComparison("speaker", raw)
        return when (norm) {
            "bose2.1ch" -> 98
            "ステレオ" -> 76
            "モノラル" -> 38
            else -> 55
        }
    }

    private fun scorePerformance(raw: String): Int {
        val lower = raw.lowercase()
        return when {
            lower.contains("elite gen 5") || lower.contains("dimensity 9500") -> 98
            lower.contains("9400") || lower.contains("a18") || lower.contains("elite") -> 90
            lower.contains("7+ gen 2") || lower.contains("a14") -> 74
            lower.contains("720g") -> 48
            lower.isBlank() || lower.contains("要確認") -> 55
            else -> 70
        }
    }

    private fun scoreBatteryCharging(battery: String, charging: String): Int {
        val mah = numberRegex.find(battery)?.groupValues?.getOrNull(1)?.toIntOrNull()
        val watt = wattRegex.find(charging)?.groupValues?.getOrNull(1)?.toIntOrNull()
        val hasWireless = charging.contains("ワイヤレス") || charging.contains("MagSafe", ignoreCase = true)

        var score = when {
            mah == null -> 58
            mah >= 8000 -> 96
            mah >= 6800 -> 90
            mah >= 5400 -> 78
            mah >= 4800 -> 70
            else -> 58
        }
        if (watt != null) {
            score += when {
                watt >= 90 -> 6
                watt >= 60 -> 3
                watt <= 20 -> -6
                else -> 0
            }
        }
        if (hasWireless) score += 4
        return score.coerceIn(30, 100)
    }

    private fun scoreSizeWeight(weight: String, display: String): Int {
        val grams = gramRegex.find(weight)?.groupValues?.getOrNull(1)?.toIntOrNull()
        if (grams != null) {
            return when {
                grams <= 175 -> 95
                grams <= 195 -> 84
                grams <= 212 -> 72
                grams <= 222 -> 64
                grams <= 245 -> 52
                else -> 36 // Tablet-class weight
            }
        }
        return if (display.contains("10.")) 40 else 62
    }

    private fun scoreLongUpdates(osRom: String, name: String): Int {
        val combined = "$osRom $name".lowercase()
        return when {
            combined.contains("ios") || combined.contains("ipados") -> 94
            combined.contains("hyperos 3") -> 86
            combined.contains("hyperos 2") -> 78
            combined.contains("crdroid") || combined.contains("カスタムrom") -> 72
            else -> 64
        }
    }

    private fun scoreValuePrice(priceRaw: String, soc: String): Int {
        val numbers = priceRegex.findAll(priceRaw)
            .mapNotNull { it.groupValues[1].replace(",", "").toIntOrNull() }
            .toList()
        if (numbers.isEmpty()) return 62
        val avgPrice = numbers.average()
        val perf = scorePerformance(soc)
        val baseValue = when {
            avgPrice <= 80_000 -> 92
            avgPrice <= 115_000 -> 84
            avgPrice <= 135_000 -> 74
            avgPrice <= 155_000 -> 66
            else -> 54
        }
        val bonus = if (perf >= 90) 6 else 0
        return (baseValue + bonus).coerceIn(30, 100)
    }

    private val weightDecimalRegex = Regex("(\\d{2,4}(?:\\.\\d{1,2})?)\\s*g", RegexOption.IGNORE_CASE)
    private val batteryMahRegex = Regex("(\\d{1,2},\\d{3}|\\d{3,5})\\s*mAh", RegexOption.IGNORE_CASE)
    private val manPriceRegex = Regex("(\\d+(?:\\.\\d+)?)\\s*万(?:円)?")
    private val plainYenPriceRegex = Regex("(\\d{5,7})\\s*円")

    fun parsePriceYen(raw: String): Int? {
        val cleaned = raw.trim()
        if (cleaned.isEmpty()) return null
        val commaNumbers = priceRegex.findAll(cleaned)
            .mapNotNull { it.groupValues[1].replace(",", "").toIntOrNull() }
            .filter { it in 5_000..5_000_000 }
            .toList()
        if (commaNumbers.isNotEmpty()) {
            return commaNumbers.average().roundToInt()
        }
        val manMatch = manPriceRegex.find(cleaned)
        if (manMatch != null) {
            val man = manMatch.groupValues[1].toDoubleOrNull()
            if (man != null && man in 0.5..500.0) {
                return (man * 10_000.0).roundToInt()
            }
        }
        val plainMatch = plainYenPriceRegex.find(cleaned)
        if (plainMatch != null) {
            return plainMatch.groupValues[1].toIntOrNull()?.takeIf { it in 5_000..5_000_000 }
        }
        return null
    }

    fun parseWeightGrams(raw: String): Double? {
        val match = weightDecimalRegex.find(raw.replace(",", "")) ?: return null
        return match.groupValues[1].toDoubleOrNull()?.takeIf { it in 50.0..2000.0 }
    }

    fun parseBatteryMah(raw: String): Int? {
        val mahMatch = batteryMahRegex.find(raw)
        if (mahMatch != null) {
            return mahMatch.groupValues[1].replace(",", "").toIntOrNull()?.takeIf { it in 500..30_000 }
        }
        return numberRegex.find(raw.replace(",", ""))
            ?.groupValues
            ?.getOrNull(1)
            ?.toIntOrNull()
            ?.takeIf { it in 1_000..30_000 }
    }

    fun parseChargingWatts(raw: String): Int? {
        val matches = wattRegex.findAll(raw)
            .mapNotNull { it.groupValues[1].toIntOrNull() }
            .filter { it in 5..300 }
            .toList()
        return matches.maxOrNull()
    }

    fun parseAudioWeightGrams(raw: String): Double? {
        val cleaned = raw.replace(",", "").trim()
        if (cleaned.isEmpty()) return null
        val match = audioGramRegex.find(cleaned)
        if (match != null) {
            return match.groupValues[1].toDoubleOrNull()?.takeIf { it in 1.0..1500.0 }
        }
        return cleaned.toDoubleOrNull()?.takeIf { it in 1.0..1500.0 }
    }

    fun parseHours(raw: String): Double? {
        val cleaned = raw.trim()
        if (cleaned.isEmpty()) return null
        val match = hoursRegex.find(cleaned)
        if (match != null) {
            return match.groupValues[1].toDoubleOrNull()?.takeIf { it in 0.5..200.0 }
        }
        return cleaned.toDoubleOrNull()?.takeIf { it in 0.5..200.0 }
    }

    fun parseAncMaxDb(raw: String): Double? {
        val cleaned = raw.trim()
        if (cleaned.isEmpty()) return null
        val match = ancDbRegex.find(cleaned)
        if (match != null) {
            return match.groupValues[1].toDoubleOrNull()?.takeIf { it in 10.0..70.0 }
        }
        return cleaned.replace("-", "").toDoubleOrNull()?.takeIf { it in 10.0..70.0 }
    }

    fun computeAudioScore(spec: CompareSpecDraft): AudioScoreSummary {
        if (spec.name.isBlank()) {
            return AudioScoreSummary(0, AudioScoreAxis.entries.associateWith { 0 })
        }
        val audio = spec.audioSpecs
        val driverLower = audio.driverConfig.lowercase()
        val driverScore = when {
            driverLower.contains("ハイブリッド") || driverLower.contains("平面") || driverLower.contains("planar") || driverLower.contains("ba") -> 90
            driverLower.contains("デュアル") || driverLower.contains("dual") || driverLower.contains("同軸") -> 84
            driverLower.isNotBlank() -> 74
            else -> 58
        }
        val ancDb = parseAncMaxDb(audio.ancMaxDb)
        var ancScore = when (audio.ancTypeEnum) {
            AudioAncType.ADAPTIVE -> 88
            AudioAncType.SUPPORTED -> 78
            AudioAncType.NONE -> 32
            AudioAncType.UNSET -> 55
        }
        if (ancDb != null) {
            ancScore += when {
                ancDb >= 50.0 -> 10
                ancDb >= 45.0 -> 6
                ancDb >= 40.0 -> 3
                else -> 0
            }
        }
        if (audio.ambientSound == true) ancScore += 4
        ancScore = ancScore.coerceIn(25, 100)

        val codecList = audio.codecs.map { it.lowercase() }
        var codecScore = 58
        if (codecList.any { it.contains("ldac") || it.contains("lossless") || it.contains("lhdc") }) codecScore += 24
        else if (codecList.any { it.contains("aptx adaptive") || it.contains("aptx") || it.contains("lc3") || it.contains("le audio") }) codecScore += 16
        else if (codecList.any { it.contains("aac") || it.contains("有線") }) codecScore += 8
        if (audio.bluetoothVersion.contains("5.4") || audio.bluetoothVersion.contains("5.3")) codecScore += 8
        else if (audio.bluetoothVersion.contains("5.2")) codecScore += 4
        when (audio.multipointEnum) {
            AudioMultipoint.THREE_OR_MORE -> codecScore += 10
            AudioMultipoint.TWO_DEVICES -> codecScore += 6
            else -> Unit
        }
        codecScore = codecScore.coerceIn(35, 100)

        val unitHours = parseHours(audio.batteryUnitAncOff) ?: parseHours(audio.batteryUnitAncOn)
        val totalHours = parseHours(audio.batteryTotalAncOff) ?: parseHours(audio.batteryTotalAncOn)
        var batteryScore = when {
            unitHours != null && unitHours >= 10.0 -> 90
            unitHours != null && unitHours >= 7.0 -> 80
            unitHours != null && unitHours >= 5.0 -> 70
            unitHours != null -> 56
            else -> 60
        }
        if (totalHours != null && totalHours >= 30.0) batteryScore += 8
        else if (totalHours != null && totalHours >= 24.0) batteryScore += 4
        if (audio.wirelessCharging == true) batteryScore += 4
        batteryScore = batteryScore.coerceIn(30, 100)

        val waterNorm = normalizeForComparison("water", audio.waterResistance.ifBlank { spec.waterResistance })
        var portabilityScore = when (waterNorm) {
            "ip68", "ip67" -> 92
            "ip55", "ip54", "ipx7" -> 84
            "ipx5", "ipx4" -> 74
            "非対応" -> 48
            else -> 60
        }
        val unitGrams = parseAudioWeightGrams(audio.weightUnitGrams)
        if (unitGrams != null) {
            portabilityScore += when {
                unitGrams <= 5.0 -> 8
                unitGrams <= 6.5 -> 4
                unitGrams >= 260.0 -> -6
                else -> 0
            }
        }
        portabilityScore = portabilityScore.coerceIn(30, 100)

        var featureScore = 54
        if (audio.spatialAudio == true) featureScore += 12
        if (audio.wearDetection == true) featureScore += 12
        if (audio.lowLatencyMode == true) featureScore += 10
        if (audio.wirelessCharging == true) featureScore += 8
        if (audio.appEqMemo.isNotBlank()) featureScore += 6
        featureScore = featureScore.coerceIn(40, 100)

        val priceYen = parsePriceYen(spec.referencePrice)
        val valueScore = when {
            priceYen == null -> 64
            priceYen <= 10_000 -> 92
            priceYen <= 22_000 -> 84
            priceYen <= 38_000 -> 74
            priceYen <= 55_000 -> 66
            else -> 56
        }

        val axisScores = mapOf(
            AudioScoreAxis.DRIVER_ACOUSTICS to driverScore,
            AudioScoreAxis.ANC_AMBIENT to ancScore,
            AudioScoreAxis.CODECS_BT to codecScore,
            AudioScoreAxis.BATTERY to batteryScore,
            AudioScoreAxis.PORTABILITY_WATER to portabilityScore,
            AudioScoreAxis.FEATURES to featureScore,
            AudioScoreAxis.VALUE_PRICE to valueScore,
        )
        val total = axisScores.values.average().roundToInt().coerceIn(0, 100)
        return AudioScoreSummary(totalScore = total, axisScores = axisScores)
    }

    fun parseWatchBatteryDays(raw: String): Double? {
        val cleaned = raw.trim()
        if (cleaned.isEmpty()) return null
        val dayMatch = daysRegex.find(cleaned)
        if (dayMatch != null) {
            return dayMatch.groupValues[1].toDoubleOrNull()?.takeIf { it in 0.25..120.0 }
        }
        val hourMatch = hoursRegex.find(cleaned)
        if (hourMatch != null) {
            val hours = hourMatch.groupValues[1].toDoubleOrNull()?.takeIf { it in 4.0..2000.0 }
            if (hours != null) return hours / 24.0
        }
        return null
    }

    fun parseDisplayNits(raw: String): Int? {
        val cleaned = raw.replace(",", "").trim()
        if (cleaned.isEmpty()) return null
        val match = nitsRegex.find(cleaned)
        if (match != null) {
            return match.groupValues[1].toIntOrNull()?.takeIf { it in 200..6000 }
        }
        return cleaned.toIntOrNull()?.takeIf { it in 200..6000 }
    }

    fun computeWatchScore(spec: CompareSpecDraft): WatchScoreSummary {
        if (spec.name.isBlank()) {
            return WatchScoreSummary(0, WatchScoreAxis.entries.associateWith { 0 })
        }
        val watch = spec.watchSpecs

        var displayScore = when (watch.panelTypeEnum) {
            WatchPanelType.OLED -> 84
            WatchPanelType.AMOLED -> 82
            WatchPanelType.MIP -> 72
            WatchPanelType.LCD -> 60
            null -> if (spec.displaySpec.isNotBlank()) 68 else 56
        }
        val nits = parseDisplayNits(watch.maxBrightnessNits)
        if (nits != null) {
            displayScore += when {
                nits >= 2500 -> 12
                nits >= 1500 -> 8
                nits >= 1000 -> 4
                else -> 0
            }
        }
        if (watch.alwaysOnDisplay == true) displayScore += 6
        if (watch.coverGlass.contains("サファイア", ignoreCase = true) || watch.coverGlass.contains("sapphire", ignoreCase = true)) {
            displayScore += 4
        }
        displayScore = displayScore.coerceIn(30, 100)

        val batteryDays = parseWatchBatteryDays(watch.batteryTypical.ifBlank { spec.battery })
        var batteryScore = when {
            batteryDays == null -> 60
            batteryDays >= 14.0 -> 96
            batteryDays >= 7.0 -> 88
            batteryDays >= 3.0 -> 78
            batteryDays >= 1.5 -> 68
            else -> 56
        }
        if (watch.fastChargingNote.isNotBlank() || spec.charging.contains("急速")) {
            batteryScore += 4
        }
        batteryScore = batteryScore.coerceIn(30, 100)

        val gpsScore = when (watch.gpsTypeEnum) {
            WatchGpsType.DUAL_BAND -> 96
            WatchGpsType.SINGLE_BAND -> 80
            WatchGpsType.NONE -> 28
            WatchGpsType.UNSET -> 56
        }

        val normalizedSensors = watch.sensors.distinct()
        var healthScore = when {
            normalizedSensors.size >= 8 -> 94
            normalizedSensors.size >= 6 -> 86
            normalizedSensors.size >= 4 -> 76
            normalizedSensors.size >= 2 -> 66
            normalizedSensors.isNotEmpty() -> 58
            else -> 54
        }
        if (normalizedSensors.any { it.contains("心電図") || it.contains("ECG", true) }) healthScore += 4
        if (normalizedSensors.any { it.contains("皮膚温") }) healthScore += 2
        healthScore = healthScore.coerceIn(30, 100)

        var payConnScore = when (watch.nfcPaymentEnum) {
            WatchNfcPayment.FELICA_SUICA -> 84
            WatchNfcPayment.NFC_ONLY -> 68
            WatchNfcPayment.NONE -> 38
            WatchNfcPayment.UNSET -> 54
        }
        if (watch.lteEsim == true) payConnScore += 10
        if (watch.wifiSupport == true) payConnScore += 4
        if (watch.bluetoothCalling == true) payConnScore += 4
        payConnScore = payConnScore.coerceIn(28, 100)

        val waterLower = watch.waterDurability.ifBlank { spec.waterResistance }.lowercase()
        var durabilityScore = when {
            waterLower.contains("en13319") || waterLower.contains("10atm") || waterLower.contains("100m") -> 92
            waterLower.contains("5atm") || waterLower.contains("50m") -> 80
            waterLower.contains("ip68") || waterLower.contains("ip6x") -> 74
            waterLower.isNotBlank() -> 66
            else -> 56
        }
        if (waterLower.contains("mil-std") || waterLower.contains("mil")) durabilityScore += 6
        val materialLower = watch.caseMaterial.lowercase()
        if (materialLower.contains("titanium") || materialLower.contains("チタン")) durabilityScore += 6
        else if (materialLower.contains("steel") || materialLower.contains("ステンレス")) durabilityScore += 3
        durabilityScore = durabilityScore.coerceIn(30, 100)

        val priceYen = parsePriceYen(spec.referencePrice)
        val valueScore = when {
            priceYen == null -> 64
            priceYen <= 15_000 -> 94
            priceYen <= 35_000 -> 86
            priceYen <= 65_000 -> 76
            priceYen <= 105_000 -> 66
            else -> 56
        }

        val axisScores = mapOf(
            WatchScoreAxis.DISPLAY to displayScore,
            WatchScoreAxis.BATTERY to batteryScore,
            WatchScoreAxis.GPS to gpsScore,
            WatchScoreAxis.HEALTH to healthScore,
            WatchScoreAxis.PAYMENT_CONNECTIVITY to payConnScore,
            WatchScoreAxis.DURABILITY to durabilityScore,
            WatchScoreAxis.VALUE to valueScore,
        )
        val total = axisScores.values.average().roundToInt().coerceIn(0, 100)
        return WatchScoreSummary(totalScore = total, axisScores = axisScores)
    }

    /**
     * Returns true when at least one valid compared PC has a built-in display or display specs.
     * When comparing Desktop Towers / SFF / Mini PCs without built-in screens, returns false so
     * the Display axis is excluded instead of penalizing headless systems.
     */
    fun shouldIncludePcDisplayAxis(specs: List<CompareSpecDraft>): Boolean {
        val validPcs = specs.filter { it.name.isNotBlank() && it.isPc }
        if (validPcs.isEmpty()) return true
        return validPcs.any { spec ->
            val subtype = spec.pcSpecs.subtypeEnum
            spec.pcSpecs.formatDisplaySummary(spec.displaySpec).isNotBlank() ||
                subtype?.hasBuiltInDisplay == true
        }
    }

    fun parsePcWeightGrams(raw: String): Double? {
        val cleaned = raw.replace(",", "").trim()
        if (cleaned.isEmpty()) return null
        val kgMatch = pcKgRegex.find(cleaned)
        if (kgMatch != null) {
            val kg = kgMatch.groupValues[1].toDoubleOrNull()
            if (kg != null && kg in 0.1..50.0) return kg * 1000.0
        }
        val gMatch = pcGramRegex.find(cleaned)
        if (gMatch != null) {
            val g = gMatch.groupValues[1].toDoubleOrNull()
            if (g != null && g in 100.0..50_000.0) return g
        }
        val plain = cleaned.toDoubleOrNull() ?: return null
        return when {
            plain in 0.2..30.0 -> plain * 1000.0
            plain in 100.0..50_000.0 -> plain
            else -> null
        }
    }

    fun parsePcRamGb(raw: String): Int? {
        val cleaned = raw.replace(",", "").trim()
        if (cleaned.isEmpty()) return null
        val gbMatch = pcGbRegex.find(cleaned)
        if (gbMatch != null) {
            return gbMatch.groupValues[1].toIntOrNull()?.takeIf { it in 4..1024 }
        }
        return cleaned.toIntOrNull()?.takeIf { it in 4..1024 }
    }

    fun parsePcStorageGb(raw: String): Int? {
        val cleaned = raw.replace(",", "").trim()
        if (cleaned.isEmpty()) return null
        val tbMatch = pcTbRegex.find(cleaned)
        if (tbMatch != null) {
            val tb = tbMatch.groupValues[1].toDoubleOrNull()
            if (tb != null && tb in 0.5..64.0) return (tb * 1024.0).roundToInt()
        }
        val gbMatch = pcGbRegex.find(cleaned)
        if (gbMatch != null) {
            return gbMatch.groupValues[1].toIntOrNull()?.takeIf { it in 64..65536 }
        }
        return null
    }

    private fun parseDisplayHz(raw: String): Int? {
        val cleaned = raw.trim()
        if (cleaned.isEmpty()) return null
        val match = hzRegex.find(cleaned)
        if (match != null) {
            return match.groupValues[1].toIntOrNull()?.takeIf { it in 50..540 }
        }
        return cleaned.toIntOrNull()?.takeIf { it in 50..540 }
    }

    private fun parseNpuTops(raw: String): Int? {
        val cleaned = raw.trim()
        if (cleaned.isEmpty()) return null
        val match = topsRegex.find(cleaned)
        if (match != null) {
            return match.groupValues[1].toIntOrNull()?.takeIf { it in 1..500 }
        }
        return cleaned.toIntOrNull()?.takeIf { it in 1..500 }
    }

    fun computePcScore(
        spec: CompareSpecDraft,
        includeDisplayAxis: Boolean = true,
    ): PcScoreSummary {
        val includedAxes = if (includeDisplayAxis) {
            PcScoreAxis.entries
        } else {
            PcScoreAxis.entries.filter { it != PcScoreAxis.DISPLAY }
        }
        if (spec.name.isBlank()) {
            return PcScoreSummary(0, includedAxes.associateWith { 0 }, includedAxes)
        }
        val pc = spec.pcSpecs

        // 1. CPU & NPU
        val cpuLower = pc.cpuModel.ifBlank { spec.soc }.lowercase()
        var cpuScore = when {
            cpuLower.contains("m4 max") || cpuLower.contains("m4 ultra") || cpuLower.contains("m3 max") ||
                cpuLower.contains("m3 ultra") || cpuLower.contains("9950x") || cpuLower.contains("9900x") ||
                cpuLower.contains("9800x3d") || cpuLower.contains("7950x") || cpuLower.contains("ultra 9") ||
                cpuLower.contains("i9-14") || cpuLower.contains("i9-13") || cpuLower.contains("ai 9 hx 370") -> 94
            cpuLower.contains("m4 pro") || cpuLower.contains("m3 pro") || cpuLower.contains("m4") ||
                cpuLower.contains("m2 max") || cpuLower.contains("ryzen 9") || cpuLower.contains("ryzen 7") ||
                cpuLower.contains("ryzen ai 9") || cpuLower.contains("ryzen ai 7") ||
                cpuLower.contains("ultra 7") || cpuLower.contains("core i7") || cpuLower.contains("snapdragon x elite") -> 86
            cpuLower.contains("m3") || cpuLower.contains("m2") || cpuLower.contains("ryzen 5") ||
                cpuLower.contains("ultra 5") || cpuLower.contains("core i5") || cpuLower.contains("snapdragon x plus") -> 76
            cpuLower.contains("m1") || cpuLower.contains("ryzen 3") || cpuLower.contains("core i3") -> 66
            cpuLower.contains("n100") || cpuLower.contains("n150") || cpuLower.contains("n97") || cpuLower.contains("celeron") -> 52
            cpuLower.isNotBlank() -> 72
            else -> 58
        }
        val npuTops = parseNpuTops(pc.npuTops)
        if (npuTops != null) {
            cpuScore += when {
                npuTops >= 45 -> 6
                npuTops >= 30 -> 4
                npuTops >= 15 -> 2
                else -> 0
            }
        }
        cpuScore = cpuScore.coerceIn(35, 100)

        // 2. GPU & Graphics
        val gpuLower = pc.gpuModel.lowercase()
        var gpuScore = when {
            gpuLower.contains("5090") || gpuLower.contains("5080") || gpuLower.contains("4090") ||
                gpuLower.contains("4080") || gpuLower.contains("7900 xtx") || gpuLower.contains("9070 xt") -> 98
            gpuLower.contains("5070") || gpuLower.contains("4070") || gpuLower.contains("7900") ||
                gpuLower.contains("7800") || gpuLower.contains("3090") || gpuLower.contains("3080") -> 90
            gpuLower.contains("5060") || gpuLower.contains("4060") || gpuLower.contains("4050") ||
                gpuLower.contains("7700") || gpuLower.contains("7600") || gpuLower.contains("3070") ||
                gpuLower.contains("3060") || gpuLower.contains("b580") -> 82
            gpuLower.contains("890m") || gpuLower.contains("880m") || gpuLower.contains("780m") ||
                gpuLower.contains("arc 140v") || gpuLower.contains("arc 130v") || gpuLower.contains("arc") ||
                gpuLower.contains("m4 max") || gpuLower.contains("m4 pro") || gpuLower.contains("m3 max") -> 74
            pc.gpuTypeEnum == PcGpuType.DEDICATED || pc.gpuTypeEnum == PcGpuType.HYBRID -> 80
            pc.gpuTypeEnum == PcGpuType.EGPU_DOCK -> 76
            gpuLower.isNotBlank() || pc.gpuTypeEnum == PcGpuType.INTEGRATED -> 64
            else -> 58
        }
        val vramGb = parsePcRamGb(pc.gpuVram)
        if (vramGb != null) {
            gpuScore += when {
                vramGb >= 16 -> 6
                vramGb >= 12 -> 4
                vramGb >= 8 -> 2
                else -> 0
            }
        }
        gpuScore = gpuScore.coerceIn(35, 100)

        // 3. Memory & Expansion
        val ramGb = parsePcRamGb(pc.memoryCapacityGb.ifBlank { spec.memoryStorage })
        var memScore = when {
            ramGb == null -> 60
            ramGb >= 64 -> 94
            ramGb >= 32 -> 86
            ramGb >= 24 -> 80
            ramGb >= 16 -> 72
            ramGb >= 12 -> 64
            else -> 52
        }
        when (pc.memoryUpgradeabilityEnum) {
            PcMemoryUpgradeability.UPGRADEABLE -> memScore += 8
            PcMemoryUpgradeability.PARTIAL -> memScore += 4
            else -> Unit
        }
        val memTypeLower = pc.memoryType.lowercase()
        if (memTypeLower.contains("lpddr5x") || memTypeLower.contains("ddr5") || memTypeLower.contains("ユニファイド")) {
            memScore += 3
        }
        val storageGb = parsePcStorageGb(pc.storageSummary.ifBlank { spec.memoryStorage })
        if (storageGb != null) {
            memScore += when {
                storageGb >= 2048 -> 6
                storageGb >= 1024 -> 4
                storageGb >= 512 -> 2
                else -> 0
            }
        }
        if (pc.storageInterfaceSlots.contains("2") || pc.storageInterfaceSlots.contains("空き")) {
            memScore += 3
        }
        memScore = memScore.coerceIn(35, 100)

        // 4. Display (only averaged if includeDisplayAxis == true)
        var displayScore = when (pc.displayPanelTypeEnum) {
            PcDisplayPanelType.OLED -> 88
            PcDisplayPanelType.MINI_LED -> 90
            PcDisplayPanelType.IPS -> 76
            PcDisplayPanelType.VA -> 70
            PcDisplayPanelType.TN -> 56
            null -> if (pc.formatDisplaySummary(spec.displaySpec).isNotBlank()) 72 else 58
        }
        val refreshHz = parseDisplayHz(pc.displayRefreshRateHz.ifBlank { spec.displaySpec })
        if (refreshHz != null) {
            displayScore += when {
                refreshHz >= 240 -> 10
                refreshHz >= 120 -> 7
                refreshHz >= 90 -> 4
                else -> 0
            }
        }
        val nits = parseDisplayNits(pc.displayBrightnessNits)
        if (nits != null) {
            displayScore += when {
                nits >= 600 -> 6
                nits >= 400 -> 3
                else -> 0
            }
        }
        val gamutLower = pc.displayColorGamut.lowercase()
        if (gamutLower.contains("dci-p3") || gamutLower.contains("p3") || gamutLower.contains("adobe")) {
            displayScore += 4
        }
        displayScore = displayScore.coerceIn(35, 100)

        // 5. Connectivity & Ports
        var connScore = when (pc.wifiStandardEnum) {
            PcWifiStandard.WIFI_7 -> 82
            PcWifiStandard.WIFI_6E -> 76
            PcWifiStandard.WIFI_6 -> 70
            PcWifiStandard.WIFI_5 -> 58
            PcWifiStandard.UNSET -> 62
        }
        connScore += when (pc.wiredLanEnum) {
            PcWiredLan.GBE_10 -> 12
            PcWiredLan.GBE_5 -> 10
            PcWiredLan.GBE_2_5 -> 8
            PcWiredLan.GBE_1 -> 4
            else -> 0
        }
        val portSet = pc.ports.map { it.lowercase() }
        if (portSet.any { it.contains("thunderbolt 5") }) connScore += 10
        else if (portSet.any { it.contains("thunderbolt 4") || it.contains("usb4") }) connScore += 7
        if (portSet.any { it.contains("oculink") }) connScore += 6
        if (portSet.size >= 5) connScore += 5
        else if (portSet.size >= 3) connScore += 2
        connScore = connScore.coerceIn(35, 100)

        // 6. Portability / Compactness
        val weightGrams = parsePcWeightGrams(pc.weightLabel.ifBlank { spec.weight })
        val subtype = pc.subtypeEnum
        var portabilityScore = when {
            subtype == PcSubtype.MINI_PC -> when {
                weightGrams != null && weightGrams <= 700.0 -> 94
                weightGrams != null && weightGrams <= 1200.0 -> 88
                else -> 84
            }
            subtype == PcSubtype.DESKTOP_SFF -> 76
            subtype == PcSubtype.DESKTOP_TOWER -> {
                var s = 60
                if (pc.coolingTypeEnum == PcCoolingType.AIO_LIQUID || pc.coolingTypeEnum == PcCoolingType.AIR) s += 8
                if (pc.pcieExpansionNote.isNotBlank() || pc.motherboardChipset.isNotBlank()) s += 8
                s
            }
            subtype == PcSubtype.ALL_IN_ONE -> 72
            subtype == PcSubtype.PORTABLE_GAMING -> when {
                weightGrams != null && weightGrams <= 650.0 -> 92
                weightGrams != null && weightGrams <= 800.0 -> 84
                else -> 76
            }
            else -> when { // Laptop / 2-in-1 / Gaming Laptop / Unset
                weightGrams == null -> 64
                weightGrams <= 1050.0 -> 96
                weightGrams <= 1350.0 -> 88
                weightGrams <= 1650.0 -> 78
                weightGrams <= 2100.0 -> 66
                else -> 54
            }
        }
        if (subtype?.isLaptopClass == true && pc.batteryCapacityWh.isNotBlank()) {
            val wh = pc.batteryCapacityWh.filter { it.isDigit() || it == '.' }.toDoubleOrNull()
            if (wh != null && wh >= 70.0) portabilityScore += 4
        }
        portabilityScore = portabilityScore.coerceIn(35, 100)

        // 7. Value
        val priceYen = parsePriceYen(spec.referencePrice)
        val perfBaseline = ((cpuScore + gpuScore) / 2.0).roundToInt()
        val baseValue = when {
            priceYen == null -> 64
            priceYen <= 80_000 -> 94
            priceYen <= 140_000 -> 86
            priceYen <= 220_000 -> 76
            priceYen <= 340_000 -> 66
            else -> 56
        }
        val valueBonus = if (perfBaseline >= 86) 6 else if (perfBaseline >= 78) 3 else 0
        val valueScore = (baseValue + valueBonus).coerceIn(35, 100)

        val allAxisScores = mapOf(
            PcScoreAxis.CPU to cpuScore,
            PcScoreAxis.GPU to gpuScore,
            PcScoreAxis.MEMORY_EXPANSION to memScore,
            PcScoreAxis.DISPLAY to displayScore,
            PcScoreAxis.CONNECTIVITY_PORTS to connScore,
            PcScoreAxis.PORTABILITY_COMPACTNESS to portabilityScore,
            PcScoreAxis.VALUE to valueScore,
        )
        val filteredScores = includedAxes.associateWith { allAxisScores[it] ?: 60 }
        val total = filteredScores.values.average().roundToInt().coerceIn(0, 100)
        return PcScoreSummary(
            totalScore = total,
            axisScores = filteredScores,
            includedAxes = includedAxes,
        )
    }

    /**
     * Builds concise Japanese difference highlights solely from populated numeric/flag spec fields.
     * Automatically adapts to MOBILE, AUDIO, WATCH, PC, or MIXED category modes.
     */
    fun buildDifferenceHighlights(specs: List<CompareSpecDraft>): List<String> {
        val validSpecs = specs.filter { it.name.isNotBlank() }
        if (validSpecs.size < 2) return emptyList()

        return when (resolveCategoryMode(validSpecs)) {
            CompareCategoryMode.AUDIO -> buildAudioDifferenceHighlights(validSpecs)
            CompareCategoryMode.WATCH -> buildWatchDifferenceHighlights(validSpecs)
            CompareCategoryMode.PC -> buildPcDifferenceHighlights(validSpecs)
            CompareCategoryMode.MIXED -> buildMixedDifferenceHighlights(validSpecs)
            CompareCategoryMode.MOBILE -> buildMobileDifferenceHighlights(validSpecs)
        }
    }

    private fun buildMobileDifferenceHighlights(validSpecs: List<CompareSpecDraft>): List<String> {
        val highlights = mutableListOf<String>()

        val prices = validSpecs.mapNotNull { spec ->
            parsePriceYen(spec.referencePrice)?.let { spec.name to it }
        }
        if (prices.size >= 2) {
            val min = prices.minBy { it.second }
            val max = prices.maxBy { it.second }
            val diff = max.second - min.second
            if (diff >= 1_000) {
                highlights += "価格差 ${EffectiveCostCalculator.formatYen(diff)}（最安 ${shortenName(min.first)}）"
            }
        }

        val weights = validSpecs.mapNotNull { spec ->
            parseWeightGrams(spec.weight)?.let { spec.name to it }
        }
        if (weights.size >= 2) {
            val min = weights.minBy { it.second }
            val max = weights.maxBy { it.second }
            val diff = (max.second - min.second).roundToInt()
            if (diff >= 5) {
                highlights += "重さ差 ${diff}g（最軽量 ${shortenName(min.first)}）"
            }
        }

        val batteries = validSpecs.mapNotNull { spec ->
            parseBatteryMah(spec.battery)?.let { spec.name to it }
        }
        if (batteries.size >= 2) {
            val min = batteries.minBy { it.second }
            val max = batteries.maxBy { it.second }
            val diff = max.second - min.second
            if (diff >= 200) {
                val formattedDiff = java.text.NumberFormat.getNumberInstance(java.util.Locale.US).format(diff)
                highlights += "電池差 ${formattedDiff}mAh（最大 ${shortenName(max.first)}）"
            }
        }

        val felicaStates = validSpecs.mapNotNull { spec ->
            val norm = normalizeForComparison("felica", spec.felicaSupport)
            if (norm == "対応" || norm == "非対応") spec.name to (norm == "対応") else null
        }
        if (felicaStates.size >= 2) {
            val supported = felicaStates.filter { it.second }
            val unsupported = felicaStates.filterNot { it.second }
            if (supported.isNotEmpty() && unsupported.isNotEmpty()) {
                val names = supported.joinToString("・") { shortenName(it.first) }
                highlights += "FeliCa: ${names}のみ対応"
            }
        }

        if (highlights.size < 3) {
            val watts = validSpecs.mapNotNull { spec ->
                parseChargingWatts(spec.charging)?.let { spec.name to it }
            }
            if (watts.size >= 2) {
                val min = watts.minBy { it.second }
                val max = watts.maxBy { it.second }
                val diff = max.second - min.second
                if (diff >= 15) {
                    highlights += "充電差 ${diff}W（最速 ${shortenName(max.first)}）"
                }
            }
        }

        return highlights.take(4)
    }

    private fun buildAudioDifferenceHighlights(validSpecs: List<CompareSpecDraft>): List<String> {
        val highlights = mutableListOf<String>()

        val prices = validSpecs.mapNotNull { spec ->
            parsePriceYen(spec.referencePrice)?.let { spec.name to it }
        }
        if (prices.size >= 2) {
            val min = prices.minBy { it.second }
            val max = prices.maxBy { it.second }
            val diff = max.second - min.second
            if (diff >= 1_000) {
                highlights += "価格差 ${EffectiveCostCalculator.formatYen(diff)}（最安 ${shortenName(min.first)}）"
            }
        }

        val unitHours = validSpecs.mapNotNull { spec ->
            val h = parseHours(spec.audioSpecs.batteryUnitAncOn)
                ?: parseHours(spec.audioSpecs.batteryUnitAncOff)
            h?.let { spec.name to it }
        }
        if (unitHours.size >= 2) {
            val min = unitHours.minBy { it.second }
            val max = unitHours.maxBy { it.second }
            val diff = max.second - min.second
            if (diff >= 1.0) {
                val diffLabel = if (diff % 1.0 == 0.0) "${diff.toInt()}時間" else String.format(java.util.Locale.US, "%.1f時間", diff)
                highlights += "単体再生差 $diffLabel（最長 ${shortenName(max.first)}）"
            }
        }

        val ancSupport = validSpecs.mapNotNull { spec ->
            when (spec.audioSpecs.ancTypeEnum) {
                AudioAncType.ADAPTIVE, AudioAncType.SUPPORTED -> spec.name to true
                AudioAncType.NONE -> spec.name to false
                AudioAncType.UNSET -> null
            }
        }
        if (ancSupport.size >= 2) {
            val supported = ancSupport.filter { it.second }
            val unsupported = ancSupport.filterNot { it.second }
            if (supported.isNotEmpty() && unsupported.isNotEmpty()) {
                val names = supported.joinToString("・") { shortenName(it.first) }
                highlights += "ANC: ${names}のみ対応"
            }
        }

        val hiResCodecHolders = validSpecs.filter { spec ->
            spec.audioSpecs.codecs.any {
                it.equals("LDAC", true) || it.contains("Lossless", true) || it.equals("LHDC", true) || it.contains("aptX Adaptive", true)
            }
        }
        if (hiResCodecHolders.isNotEmpty() && hiResCodecHolders.size < validSpecs.size && validSpecs.all { it.audioSpecs.codecs.isNotEmpty() }) {
            val names = hiResCodecHolders.joinToString("・") { shortenName(it.name) }
            highlights += "高音質コーデック: ${names}が対応"
        }

        if (highlights.size < 4) {
            val weights = validSpecs.mapNotNull { spec ->
                val g = parseAudioWeightGrams(spec.audioSpecs.weightUnitGrams)
                    ?: parseAudioWeightGrams(spec.weight)
                g?.let { spec.name to it }
            }
            if (weights.size >= 2) {
                val min = weights.minBy { it.second }
                val max = weights.maxBy { it.second }
                val diff = max.second - min.second
                if (diff >= 0.8) {
                    val diffStr = if (diff >= 10.0) "${diff.roundToInt()}g" else String.format(java.util.Locale.US, "%.1fg", diff)
                    highlights += "重さ差 $diffStr（最軽量 ${shortenName(min.first)}）"
                }
            }
        }

        return highlights.take(4)
    }

    private fun buildWatchDifferenceHighlights(validSpecs: List<CompareSpecDraft>): List<String> {
        val highlights = mutableListOf<String>()

        val prices = validSpecs.mapNotNull { spec ->
            parsePriceYen(spec.referencePrice)?.let { spec.name to it }
        }
        if (prices.size >= 2) {
            val min = prices.minBy { it.second }
            val max = prices.maxBy { it.second }
            val diff = max.second - min.second
            if (diff >= 1_000) {
                highlights += "価格差 ${EffectiveCostCalculator.formatYen(diff)}（最安 ${shortenName(min.first)}）"
            }
        }

        val batteryDays = validSpecs.mapNotNull { spec ->
            parseWatchBatteryDays(spec.watchSpecs.batteryTypical.ifBlank { spec.battery })?.let { spec.name to it }
        }
        if (batteryDays.size >= 2) {
            val min = batteryDays.minBy { it.second }
            val max = batteryDays.maxBy { it.second }
            val diff = max.second - min.second
            if (diff >= 1.0) {
                val diffStr = if (diff >= 2.0) "${diff.roundToInt()}日" else String.format(java.util.Locale.US, "%.1f日", diff)
                highlights += "バッテリー差 約$diffStr（最長 ${shortenName(max.first)}）"
            }
        }

        val felicaHolders = validSpecs.filter { it.watchSpecs.nfcPaymentEnum == WatchNfcPayment.FELICA_SUICA }
        val nonFelica = validSpecs.filter {
            it.watchSpecs.nfcPaymentEnum != WatchNfcPayment.UNSET &&
                it.watchSpecs.nfcPaymentEnum != WatchNfcPayment.FELICA_SUICA
        }
        if (felicaHolders.isNotEmpty() && nonFelica.isNotEmpty()) {
            val names = felicaHolders.joinToString("・") { shortenName(it.name) }
            highlights += "FeliCa/Suica: ${names}のみ対応"
        }

        val dualGps = validSpecs.filter { it.watchSpecs.gpsTypeEnum == WatchGpsType.DUAL_BAND }
        val otherGps = validSpecs.filter {
            it.watchSpecs.gpsTypeEnum != WatchGpsType.UNSET &&
                it.watchSpecs.gpsTypeEnum != WatchGpsType.DUAL_BAND
        }
        if (dualGps.isNotEmpty() && otherGps.isNotEmpty() && highlights.size < 4) {
            val names = dualGps.joinToString("・") { shortenName(it.name) }
            highlights += "デュアルバンドGPS: ${names}が対応"
        }

        if (highlights.size < 4) {
            val weights = validSpecs.mapNotNull { spec ->
                val g = parseAudioWeightGrams(spec.watchSpecs.weightBodyGrams)
                    ?: parseAudioWeightGrams(spec.weight)
                g?.let { spec.name to it }
            }
            if (weights.size >= 2) {
                val min = weights.minBy { it.second }
                val max = weights.maxBy { it.second }
                val diff = max.second - min.second
                if (diff >= 3.0) {
                    highlights += "重さ差 ${diff.roundToInt()}g（最軽量 ${shortenName(min.first)}）"
                }
            }
        }

        return highlights.take(4)
    }

    private fun buildPcDifferenceHighlights(validSpecs: List<CompareSpecDraft>): List<String> {
        val highlights = mutableListOf<String>()

        val prices = validSpecs.mapNotNull { spec ->
            parsePriceYen(spec.referencePrice)?.let { spec.name to it }
        }
        if (prices.size >= 2) {
            val min = prices.minBy { it.second }
            val max = prices.maxBy { it.second }
            val diff = max.second - min.second
            if (diff >= 3_000) {
                highlights += "価格差 ${EffectiveCostCalculator.formatYen(diff)}（最安 ${shortenName(min.first)}）"
            }
        }

        val rams = validSpecs.mapNotNull { spec ->
            parsePcRamGb(spec.pcSpecs.memoryCapacityGb.ifBlank { spec.memoryStorage })?.let { spec.name to it }
        }
        if (rams.size >= 2) {
            val min = rams.minBy { it.second }
            val max = rams.maxBy { it.second }
            val diff = max.second - min.second
            if (diff >= 8) {
                highlights += "メモリ差 ${diff}GB（最大 ${shortenName(max.first)} ${max.second}GB）"
            }
        }

        val weights = validSpecs.mapNotNull { spec ->
            parsePcWeightGrams(spec.pcSpecs.weightLabel.ifBlank { spec.weight })?.let { spec.name to it }
        }
        if (weights.size >= 2) {
            val min = weights.minBy { it.second }
            val max = weights.maxBy { it.second }
            val diffG = (max.second - min.second).roundToInt()
            if (diffG >= 100) {
                val diffStr = if (diffG >= 1000) {
                    String.format(java.util.Locale.US, "%.2fkg", diffG / 1000.0)
                } else {
                    "${diffG}g"
                }
                highlights += "重さ差 $diffStr（最軽量 ${shortenName(min.first)}）"
            }
        }

        val dgpuHolders = validSpecs.filter {
            it.pcSpecs.gpuTypeEnum == PcGpuType.DEDICATED || it.pcSpecs.gpuTypeEnum == PcGpuType.HYBRID
        }
        val igpuOnly = validSpecs.filter { it.pcSpecs.gpuTypeEnum == PcGpuType.INTEGRATED }
        if (dgpuHolders.isNotEmpty() && igpuOnly.isNotEmpty() && highlights.size < 4) {
            val names = dgpuHolders.joinToString("・") { shortenName(it.name) }
            highlights += "専用GPU: ${names}が搭載"
        }

        val highSpeedPortHolders = validSpecs.filter { spec ->
            spec.pcSpecs.ports.any {
                it.equals("Thunderbolt 5", true) || it.equals("Thunderbolt 4", true) || it.equals("USB4", true)
            }
        }
        if (highSpeedPortHolders.isNotEmpty() && highSpeedPortHolders.size < validSpecs.size &&
            validSpecs.all { it.pcSpecs.ports.isNotEmpty() } && highlights.size < 4
        ) {
            val names = highSpeedPortHolders.joinToString("・") { shortenName(it.name) }
            highlights += "USB4 / Thunderbolt: ${names}が対応"
        }

        return highlights.take(4)
    }

    private fun buildMixedDifferenceHighlights(validSpecs: List<CompareSpecDraft>): List<String> {
        val highlights = mutableListOf<String>()
        val prices = validSpecs.mapNotNull { spec ->
            parsePriceYen(spec.referencePrice)?.let { spec.name to it }
        }
        if (prices.size >= 2) {
            val min = prices.minBy { it.second }
            val max = prices.maxBy { it.second }
            val diff = max.second - min.second
            if (diff >= 1_000) {
                highlights += "価格差 ${EffectiveCostCalculator.formatYen(diff)}（最安 ${shortenName(min.first)}）"
            }
        }
        return highlights.take(3)
    }

    /**
     * Formats comparison results (device names, weighted scores, key highlights, and spec diffs)
     * into clean plain text suitable for clipboard sharing.
     */
    fun formatComparisonClipboardText(
        scoredSpecs: List<Pair<CompareSpecDraft, DeviceScoreSummary>>,
        highlights: List<String>,
        diffRows: List<Pair<String, List<String>>>,
    ): String {
        val valid = scoredSpecs.filter { it.first.name.isNotBlank() }
        if (valid.isEmpty()) return ""
        return formatFlexibleComparisonClipboardText(
            specsWithScores = valid.map { (spec, score) -> spec to score.totalScore },
            highlights = highlights,
            diffRows = diffRows,
            headerTitle = "【端末比較サマリー】",
        )
    }

    fun formatFlexibleComparisonClipboardText(
        specsWithScores: List<Pair<CompareSpecDraft, Int?>>,
        highlights: List<String>,
        diffRows: List<Pair<String, List<String>>>,
        headerTitle: String = "【ガジェット比較サマリー】",
    ): String {
        val valid = specsWithScores.filter { it.first.name.isNotBlank() }
        if (valid.isEmpty()) return ""

        val sb = StringBuilder()
        sb.appendLine(headerTitle)
        sb.appendLine(valid.joinToString(" vs ") { it.first.name })

        val hasScores = valid.any { it.second != null }
        if (hasScores) {
            sb.appendLine()
            sb.appendLine("■ 総合スコア")
            valid.forEach { (spec, score) ->
                if (score != null) {
                    sb.appendLine("・${spec.name}: ${score}点")
                }
            }
        }

        if (highlights.isNotEmpty()) {
            sb.appendLine()
            sb.appendLine("■ 違いの要点")
            highlights.forEach { line ->
                sb.appendLine("・$line")
            }
        }

        if (diffRows.isNotEmpty()) {
            sb.appendLine()
            sb.appendLine("■ 主なスペック差分")
            diffRows.forEach { (label, values) ->
                val paired = valid.indices.joinToString(" / ") { idx ->
                    val name = shortenName(valid[idx].first.name)
                    val value = values.getOrNull(idx).orEmpty().ifBlank { "未入力" }
                    "$name: $value"
                }
                sb.appendLine("・$label: $paired")
            }
        }

        return sb.toString().trimEnd()
    }

    private fun shortenName(name: String): String {
        val trimmed = name.trim()
        return if (trimmed.length > 26) trimmed.take(25) + "…" else trimmed
    }
}

enum class DeviceFeatureTag(val label: String) {
    MAIN("メイン"),
    SUB("サブ"),
    CUSTOM_ROM("カスタムROM"),
    FELICA("FeliCa"),
    ESIM("eSIM"),
    STORED("保管中");

    fun matches(device: DeviceEntity): Boolean = when (this) {
        MAIN -> device.role.contains("メイン")
        SUB -> device.role.contains("サブ")
        CUSTOM_ROM -> device.osRom.contains("カスタムROM") ||
            device.osRom.contains("Lineage", ignoreCase = true) ||
            device.osRom.contains("AOSP", ignoreCase = true) ||
            device.osRom.contains("Custom", ignoreCase = true) ||
            device.customRomMemo.contains("ブートローダー") ||
            device.customRomMemo.contains("root", ignoreCase = true) ||
            device.customRomMemo.isNotBlank()
        FELICA -> CompareAnalyzer.normalizeForComparison("felica", device.felicaSupport) == "対応"
        ESIM -> device.simInfo.contains("eSIM", ignoreCase = true)
        STORED -> device.isArchived || device.role.contains("保管")
    }
}
