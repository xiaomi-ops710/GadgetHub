package com.amiami.gadgethub.util

import com.amiami.gadgethub.data.DeviceEntity
import kotlin.math.roundToInt

data class ParsedMemoryStorage(
    val ramPrimary: String = "",
    val ramExtension: String? = null,
    val storageLabel: String = "",
    val storageUsedRatio: Float? = null,
) {
    val formattedRam: String
        get() = when {
            ramPrimary.isNotBlank() && !ramExtension.isNullOrBlank() -> "$ramPrimary + $ramExtension"
            ramPrimary.isNotBlank() -> ramPrimary
            else -> ""
        }
}

/**
 * Pure helper for cleanly presenting [DeviceEntity] specs across Nothing OS,
 * ColorOS 17, and HyperOS detail layouts without fabricating dummy values.
 */
object DeviceDetailSpecSplitter {

    private val STANDARD_RAM_GB = setOf(2, 3, 4, 6, 8, 10, 12, 16, 18, 24, 32)

    private val RAM_EXTENSION_REGEX = Regex(
        """(\d+(?:\.\d+)?)\s*(?:GB)?\s*\+\s*(\d+(?:\.\d+)?)\s*GB""",
        RegexOption.IGNORE_CASE,
    )

    private val CAPACITY_TOKEN_REGEX = Regex(
        """(\d+(?:\.\d+)?)\s*(GB|TB)""",
        RegexOption.IGNORE_CASE,
    )

    /**
     * Strips placeholder markers like "要確認" / "未確認" / "未設定" while preserving real text.
     */
    fun cleanValue(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        val stripped = trimmed
            .replace("（要確認）", "")
            .replace("(要確認)", "")
            .replace("（未確認）", "")
            .replace("(未確認)", "")
            .trim()
        val lower = stripped.lowercase()
        if (stripped.isEmpty() ||
            lower == "要確認" ||
            lower == "未確認" ||
            lower == "未設定" ||
            lower == "なし" ||
            lower == "プリセット候補" ||
            lower == "-" ||
            lower == "—"
        ) {
            return ""
        }
        return stripped
    }

    /**
     * Cleans return-due-date values, treating placeholders like "なし", "返却なし", "返却 なし" as unset.
     */
    fun cleanReturnDate(raw: String): String {
        val cleaned = cleanValue(raw)
        if (cleaned.isEmpty()) return ""
        val compact = cleaned
            .replace(" ", "")
            .replace("　", "")
            .lowercase()
        val unsetTokens = setOf(
            "なし",
            "無し",
            "返却なし",
            "返却無し",
            "返却予定なし",
            "返却予定無し",
            "未設定",
            "未定",
            "none",
            "n/a",
        )
        return if (compact in unsetTokens) "" else cleaned
    }

    /**
     * Cleans SIM / eSIM display strings, treating placeholders like "なし", "未設定", "SIMなし" as empty.
     */
    fun cleanSimValue(raw: String): String {
        val cleaned = cleanValue(raw)
        if (cleaned.isEmpty()) return ""
        val compact = cleaned
            .replace(" ", "")
            .replace("　", "")
            .lowercase()
        val unsetTokens = setOf(
            "なし",
            "無し",
            "simなし",
            "sim無し",
            "未挿入",
            "未設定",
            "未確認",
            "要確認",
            "none",
            "n/a",
        )
        return if (compact in unsetTokens) "" else cleaned
    }

    /**
     * Normalizes plain Japanese yen expressions (e.g. "24,000円", "9800円", "約124,800円〜")
     * into consistent "¥24,000" / "¥9,800" / "約¥124,800〜" formatting while preserving notes/suffixes.
     */
    fun formatPriceDisplay(raw: String): String {
        val cleaned = cleanValue(raw)
        if (cleaned.isEmpty()) return ""
        val yenPattern = Regex("""(^|[^\d¥￥])(\d{1,3}(?:,\d{3})+|\d{3,})円""")
        val normalized = yenPattern.replace(cleaned) { match ->
            val prefix = match.groupValues[1]
            val numeric = match.groupValues[2].replace(",", "").toLongOrNull()
            if (numeric != null) {
                "$prefix¥${String.format(java.util.Locale.JAPAN, "%,d", numeric)}"
            } else {
                match.value
            }
        }
        val symbolPattern = Regex("""[¥￥]\s*(\d{4,})(?!\d)""")
        return symbolPattern.replace(normalized) { match ->
            val numeric = match.groupValues[1].toLongOrNull()
            if (numeric != null) {
                "¥${String.format(java.util.Locale.JAPAN, "%,d", numeric)}"
            } else {
                match.value
            }
        }
    }

    /**
     * Extracts the secondary ROM/UI portion from an OS string like "Android 15 / CustomUI 2.0" -> "CustomUI 2.0".
     */
    fun extractSecondaryRom(osRom: String): String {
        val cleanOs = cleanValue(osRom)
        if (cleanOs.isEmpty()) return ""
        val parts = cleanOs
            .split("/", "／", "|")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        return if (parts.size >= 2) {
            parts.drop(1).joinToString(" / ")
        } else {
            ""
        }
    }

    /**
     * Formats multi-lens camera text cleanly so narrow 2-column Bento tiles or 3-column compare cells
     * never wrap awkwardly with a trailing "+" (e.g. "64MP + 8MP + 2MP" -> "64 + 8 + 2MP").
     */
    fun formatCompactCameraSpec(raw: String): String {
        val cleaned = cleanValue(raw)
        if (cleaned.isEmpty()) return ""
        val parts = cleaned
            .split("+", "＋")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        if (parts.size <= 1) return cleaned

        val mpRegex = Regex("""^(\d+(?:\.\d+)?)\s*MP$""", RegexOption.IGNORE_CASE)
        val mpValues = parts.map { mpRegex.matchEntire(it)?.groupValues?.get(1) }
        return if (mpValues.all { it != null }) {
            mpValues.filterNotNull().joinToString("\u00A0+\u00A0") + "MP"
        } else {
            parts.joinToString("\u00A0/\u00A0")
        }
    }

    /**
     * Splits a combined `memoryStorage` string (e.g. "12GB / 256GB", "8GB + 6GB / 256GB",
     * "32.4 GB / 64.0 GB", "512GB") into RAM, optional extended RAM, storage text,
     * and an optional real storage usage ratio.
     *
     * Never fabricates a usage ratio when only RAM/ROM or total capacity is provided.
     */
    fun parseMemoryAndStorage(raw: String): ParsedMemoryStorage {
        val cleaned = cleanValue(raw)
        if (cleaned.isEmpty()) return ParsedMemoryStorage()

        val slashParts = cleaned.split("/", "／").map { it.trim() }.filter { it.isNotEmpty() }

        // Case 1: Two slash-separated parts: either "RAM / Storage" OR "Used Storage / Total Storage"
        if (slashParts.size >= 2) {
            val first = slashParts[0]
            val second = slashParts.drop(1).joinToString(" / ")

            val extMatch = RAM_EXTENSION_REGEX.find(first)
            if (extMatch != null) {
                val baseVal = extMatch.groupValues[1]
                val extVal = extMatch.groupValues[2]
                return ParsedMemoryStorage(
                    ramPrimary = "${baseVal}GB",
                    ramExtension = "${extVal}GB",
                    storageLabel = second,
                    storageUsedRatio = null,
                )
            }

            val firstCap = parseCapacityGb(first)
            val secondCap = parseCapacityGb(second)

            if (firstCap != null && secondCap != null && secondCap > 0f) {
                val firstHasDecimal = first.contains('.')
                val looksLikeRamSize = !firstHasDecimal &&
                    firstCap.roundToInt() in STANDARD_RAM_GB &&
                    secondCap >= 32f &&
                    !first.contains("使用") &&
                    !second.contains("合計")

                if (looksLikeRamSize) {
                    return ParsedMemoryStorage(
                        ramPrimary = first,
                        ramExtension = null,
                        storageLabel = second,
                        storageUsedRatio = null,
                    )
                }

                // Real "used / total" storage pair (e.g. "32.4 GB / 64.0 GB" or "245.5GB/256GB")
                if (firstCap in 0.1f..secondCap) {
                    return ParsedMemoryStorage(
                        ramPrimary = "",
                        ramExtension = null,
                        storageLabel = "$first / $second",
                        storageUsedRatio = (firstCap / secondCap).coerceIn(0.02f, 1f),
                    )
                }
            }

            return ParsedMemoryStorage(
                ramPrimary = first,
                ramExtension = null,
                storageLabel = second,
                storageUsedRatio = null,
            )
        }

        // Case 2: Extended RAM without slash (e.g. "8GB + 6GB")
        val extOnly = RAM_EXTENSION_REGEX.find(cleaned)
        if (extOnly != null) {
            return ParsedMemoryStorage(
                ramPrimary = "${extOnly.groupValues[1]}GB",
                ramExtension = "${extOnly.groupValues[2]}GB",
                storageLabel = "",
                storageUsedRatio = null,
            )
        }

        // Case 3: Plus-separated "12GB+256GB" (RAM + Storage where second >= 64GB)
        val plusParts = cleaned.split("+").map { it.trim() }.filter { it.isNotEmpty() }
        if (plusParts.size == 2) {
            val firstCap = parseCapacityGb(plusParts[0])
            val secondCap = parseCapacityGb(plusParts[1])
            if (firstCap != null && secondCap != null &&
                firstCap.roundToInt() in STANDARD_RAM_GB &&
                secondCap >= 64f
            ) {
                return ParsedMemoryStorage(
                    ramPrimary = plusParts[0],
                    ramExtension = null,
                    storageLabel = plusParts[1],
                    storageUsedRatio = null,
                )
            }
        }

        // Case 4: Single token — classify by magnitude (<= 32GB -> RAM, >= 64GB or TB -> Storage)
        val singleCap = parseCapacityGb(cleaned)
        if (singleCap != null) {
            return if (singleCap <= 32f && cleaned.contains("RAM", ignoreCase = true)) {
                ParsedMemoryStorage(ramPrimary = cleaned)
            } else if (singleCap >= 64f) {
                ParsedMemoryStorage(storageLabel = cleaned)
            } else {
                ParsedMemoryStorage(ramPrimary = cleaned)
            }
        }

        return ParsedMemoryStorage(storageLabel = cleaned)
    }

    /**
     * Derives the hero OS/ROM headline and subtle secondary caption from real [DeviceEntity] data.
     */
    fun resolveHeroOsHeadline(device: DeviceEntity): Pair<String, String> {
        val os = cleanValue(device.osRom)
        val model = cleanValue(device.modelNumber)
        val role = cleanValue(device.role)
        val category = device.categoryEnum.label

        if (os.isNotEmpty()) {
            // Split "Android 15 / CustomROM" or "HyperOS 2.0 (Android 15)" cleanly if verbose
            val slashParts = os.split("/", "／", "|").map { it.trim() }.filter { it.isNotEmpty() }
            if (slashParts.size >= 2) {
                val secondary = listOfNotNull(
                    slashParts.drop(1).joinToString(" · "),
                    model.takeIf { it.isNotEmpty() },
                ).joinToString(" · ")
                return slashParts[0] to secondary
            }
            val sub = listOfNotNull(
                model.takeIf { it.isNotEmpty() },
                role.takeIf { it.isNotEmpty() },
            ).ifEmpty { listOf(category) }.joinToString(" · ")
            return os to sub
        }

        val fallbackTitle = device.name.ifBlank { category }
        val fallbackSub = listOfNotNull(
            model.takeIf { it.isNotEmpty() },
            role.takeIf { it.isNotEmpty() },
            device.statusEnum.label,
        ).distinct().joinToString(" · ")
        return fallbackTitle to fallbackSub
    }

    /**
     * Splits an OS/ROM label into up to 2 lines (brand on line 1, version on line 2)
     * for the Nothing OS hero Ndot card:
     * - "CustomUI 2.0" -> ["CustomUI", "2.0"]
     * - "NOTHING OS 4.1" -> ["NOTHING OS", "4.1"]
     * - "HyperOS 2.0" -> ["HyperOS", "2.0"]
     * - "iOS 18.3" -> ["iOS", "18.3"]
     * - "CustomUI2.0" -> ["CustomUI", "2.0"]
     * - Short single tokens without a version remain a single line.
     */
    fun splitOsBrandAndVersion(osText: String): List<String> {
        val cleaned = cleanValue(osText)
        if (cleaned.isEmpty()) return emptyList()

        // Prefer splitting at the last whitespace boundary before a version-like token
        val spaceVersionMatch = Regex("""^(.+?)\s+([vV]?\d[\w.\-+]*.*)$""").find(cleaned)
        if (spaceVersionMatch != null) {
            val brand = spaceVersionMatch.groupValues[1].trim()
            val version = spaceVersionMatch.groupValues[2].trim()
            if (brand.isNotEmpty() && version.isNotEmpty()) {
                return listOf(brand, version)
            }
        }

        // Next, handle attached brand+version without space (e.g. "CustomUI2.0", "iOS18")
        val attachedVersionMatch = Regex("""^([A-Za-z][A-Za-z\s]*?)(\d[\d.\-+]*)$""").find(cleaned)
        if (attachedVersionMatch != null) {
            val brand = attachedVersionMatch.groupValues[1].trim()
            val version = attachedVersionMatch.groupValues[2].trim()
            if (brand.isNotEmpty() && version.isNotEmpty()) {
                return listOf(brand, version)
            }
        }

        // If multi-word and long, split cleanly at the last space
        if (cleaned.length > 11) {
            val lastSpace = cleaned.lastIndexOf(' ')
            if (lastSpace in 2 until cleaned.length - 1) {
                return listOf(
                    cleaned.substring(0, lastSpace).trim(),
                    cleaned.substring(lastSpace + 1).trim(),
                )
            }
        }

        return listOf(cleaned)
    }

    /**
     * Deduplicates dot/bullet-separated subtitle parts so tokens such as ownership status
     * (e.g. "持ってる") or subtype labels never appear twice in the same header line.
     */
    fun deduplicateParts(rawParts: List<String?>, forbiddenExact: Set<String> = emptySet()): List<String> {
        val seen = linkedSetOf<String>()
        val forbiddenKeys = forbiddenExact.map { it.trim().lowercase() }.toSet()
        val result = mutableListOf<String>()
        rawParts.forEach { raw ->
            val trimmed = raw?.trim().orEmpty()
            if (trimmed.isEmpty()) return@forEach
            val subTokens = trimmed.split("·", "・")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
            subTokens.forEach { token ->
                val cleaned = cleanValue(token)
                if (cleaned.isEmpty()) return@forEach
                val key = cleaned.lowercase()
                if (key in forbiddenKeys) return@forEach
                if (seen.add(key)) {
                    result += cleaned
                }
            }
        }
        return result
    }

    /**
     * Builds the deduplicated hero subtitle line for [DeviceDetailScreen], ensuring the
     * ownership status label appears at most once at the start.
     */
    fun buildDetailSubtitle(device: DeviceEntity): String {
        val statusLabel = device.statusEnum.label
        val allStatusLabels = com.amiami.gadgethub.data.DeviceOwnershipStatus.entries
            .map { it.label }
            .toSet()
        val categorySummary = when {
            device.isEarphones -> device.audioSpecs.formatHeroHeadline().takeIf { it.isNotBlank() }
            device.isSmartwatch -> device.watchSpecs.formatHeroHeadline(device.osRom).takeIf { it.isNotBlank() }
            device.isPc -> device.pcSpecs.formatHeroHeadline(device.osRom).takeIf { it.isNotBlank() }
            else -> null
        }
        val extraTokens = deduplicateParts(
            rawParts = listOf(
                categorySummary,
                device.role,
                device.colorName,
                device.modelNumber,
            ),
            forbiddenExact = allStatusLabels,
        )
        return (listOf(statusLabel) + extraTokens).joinToString(" · ")
    }

    private fun parseCapacityGb(text: String): Float? {
        val match = CAPACITY_TOKEN_REGEX.find(text) ?: return null
        val value = match.groupValues[1].toFloatOrNull() ?: return null
        val unit = match.groupValues[2].uppercase()
        return if (unit == "TB") value * 1024f else value
    }
}
