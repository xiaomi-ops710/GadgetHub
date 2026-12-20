package com.amiami.gadgethub.util

import com.amiami.gadgethub.data.CompareSpecDraft
import com.amiami.gadgethub.data.DeviceEntity
import kotlin.math.roundToInt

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

    /**
     * Normalizes equivalent hardware spec labels so実質同じ特徴 (e.g. "対応（Apple Pay）" vs "対応",
     * "ステレオ" vs "ステレオスピーカー") are not falsely marked as different.
     */
    fun normalizeForComparison(rowKey: String, rawValue: String): String {
        val cleaned = rawValue.trim()
        if (cleaned.isEmpty()) return ""
        val withoutParens = parensRegex.replace(cleaned, "").trim()
        if (withoutParens.isEmpty() || withoutParens == "要確認" || withoutParens == "未入力" || withoutParens == "未確認") {
            return ""
        }

        val lower = whitespaceRegex.replace(withoutParens.lowercase(), "")
        return when (rowKey) {
            "felica" -> when {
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
                lower.contains("ip68") -> "ip68"
                lower.contains("ip67") -> "ip67"
                lower.contains("ip54") -> "ip54"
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

    /**
     * Builds concise Japanese difference highlights solely from populated numeric/flag spec fields.
     * Returns an empty list when fewer than 2 devices or no comparable differences exist.
     */
    fun buildDifferenceHighlights(specs: List<CompareSpecDraft>): List<String> {
        val validSpecs = specs.filter { it.name.isNotBlank() }
        if (validSpecs.size < 2) return emptyList()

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

        val sb = StringBuilder()
        sb.appendLine("【端末比較サマリー】")
        sb.appendLine(valid.joinToString(" vs ") { it.first.name })
        sb.appendLine()
        sb.appendLine("■ 総合スコア")
        valid.forEach { (spec, score) ->
            sb.appendLine("・${spec.name}: ${score.totalScore}点")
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
