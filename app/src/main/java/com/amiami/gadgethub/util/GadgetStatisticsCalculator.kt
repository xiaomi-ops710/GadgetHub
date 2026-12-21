package com.amiami.gadgethub.util

import com.amiami.gadgethub.data.DeviceCategory
import com.amiami.gadgethub.data.DeviceEntity
import com.amiami.gadgethub.data.DeviceOwnershipStatus
import com.amiami.gadgethub.data.OwnershipHistoryEntity
import com.amiami.gadgethub.data.OwnershipHistoryFormatter
import kotlin.math.roundToInt

enum class SocFamily(val label: String) {
    SNAPDRAGON("Snapdragon"),
    DIMENSITY("Dimensity"),
    APPLE("Apple"),
    TENSOR("Tensor"),
    EXYNOS("Exynos"),
    KIRIN("Kirin"),
    OTHER_OR_UNSET("その他・未入力"),
}

data class StatShareSlice(
    val label: String,
    val count: Int,
    val ratio: Float,
)

data class YearlyFinanceStat(
    val year: Int,
    val deviceCount: Int,
    val purchaseTotalYen: Int,
    val recoveryTotalYen: Int,
    val netSpendYen: Int,
)

data class CompanionRankingItem(
    val device: DeviceEntity,
    val usageMonths: Int,
    val durationLabel: String,
    val isEstimated: Boolean,
)

data class GadgetStatisticsSnapshot(
    val totalDeviceCount: Int,
    val ownedCount: Int,
    val pastCount: Int,
    val wishlistCount: Int,
    val pricedDeviceCount: Int,
    val totalPurchaseYen: Int?,
    val totalRecoveryYen: Int?,
    val netSpendYen: Int?,
    val recoveryRatePercent: Int?,
    val usageSampleCount: Int,
    val averageUsageMonths: Int?,
    val manufacturerShares: List<StatShareSlice>,
    val socShares: List<StatShareSlice>,
    val yearlyFinance: List<YearlyFinanceStat>,
    val categoryShares: List<StatShareSlice>,
    val longestCompanions: List<CompanionRankingItem>,
)

/**
 * Pure Kotlin statistics aggregation & SoC family classifier for the M3E Statistics Dashboard.
 * Safe to run on [kotlinx.coroutines.Dispatchers.Default] and deterministically unit-testable.
 */
object GadgetStatisticsCalculator {

    private val yearRegex = Regex("(19\\d{2}|20\\d{2}|2100)")

    fun classifySocFamily(rawSoc: String): SocFamily {
        val cleaned = DeviceDetailSpecSplitter.cleanValue(rawSoc).lowercase()
        if (cleaned.isEmpty()) return SocFamily.OTHER_OR_UNSET
        return when {
            cleaned.contains("snapdragon") ||
                cleaned.contains("qualcomm") ||
                Regex("""\bsd\s*[4678]""").containsMatchIn(cleaned) ||
                Regex("""\bsm\d{4}""").containsMatchIn(cleaned) -> SocFamily.SNAPDRAGON

            cleaned.contains("dimensity") ||
                cleaned.contains("mediatek") ||
                cleaned.contains("helio") ||
                Regex("""\bmt\d{4}""").containsMatchIn(cleaned) -> SocFamily.DIMENSITY

            cleaned.contains("apple") ||
                Regex("""\ba\d{1,2}(\s*(pro|bionic|fusion|x|z))?\b""").containsMatchIn(cleaned) ||
                Regex("""\bm[1-9](\s*(pro|max|ultra))?\b""").containsMatchIn(cleaned) -> SocFamily.APPLE

            cleaned.contains("tensor") -> SocFamily.TENSOR

            cleaned.contains("exynos") -> SocFamily.EXYNOS

            cleaned.contains("kirin") || cleaned.contains("hisilicon") -> SocFamily.KIRIN

            else -> SocFamily.OTHER_OR_UNSET
        }
    }

    fun inferManufacturerLabel(device: DeviceEntity): String {
        val explicit = DeviceDetailSpecSplitter.cleanValue(device.manufacturer)
        if (explicit.isNotEmpty()) return normalizeBrandName(explicit)

        val lowerName = device.name.lowercase()
        return when {
            lowerName.contains("iphone") || lowerName.contains("ipad") || lowerName.contains("mac") -> "Apple"
            lowerName.contains("pixel") || lowerName.contains("nexus") -> "Google"
            lowerName.contains("galaxy") || lowerName.contains("samsung") -> "Samsung"
            lowerName.contains("xiaomi") || lowerName.contains("redmi") || lowerName.contains("poco") -> "Xiaomi"
            lowerName.contains("xperia") -> "Sony"
            lowerName.contains("aquos") -> "SHARP"
            lowerName.contains("oppo") || lowerName.contains("find x") || lowerName.contains("reno") -> "OPPO"
            lowerName.contains("oneplus") -> "OnePlus"
            lowerName.contains("nothing") || lowerName.contains("cmf") -> "Nothing"
            lowerName.contains("zenfone") || lowerName.contains("rog phone") -> "ASUS"
            lowerName.contains("motorola") || lowerName.contains("moto ") || lowerName.contains("razr") -> "Motorola"
            lowerName.contains("vivo") || lowerName.contains("iqoo") -> "vivo"
            lowerName.contains("huawei") -> "HUAWEI"
            lowerName.contains("honor") -> "HONOR"
            lowerName.contains("arrows") -> "FCNT"
            lowerName.contains("libero") || lowerName.contains("nubia") || lowerName.contains("redmagic") -> "ZTE"
            else -> "未設定"
        }
    }

    fun computeStatistics(
        devices: List<DeviceEntity>,
        history: List<OwnershipHistoryEntity> = emptyList(),
        nowMillis: Long = System.currentTimeMillis(),
    ): GadgetStatisticsSnapshot {
        val activeDevices = devices.filterNot { it.isArchived }
        val ownedAndPast = activeDevices.filter { it.statusEnum != DeviceOwnershipStatus.WISHLIST }

        val ownedCount = activeDevices.count { it.statusEnum == DeviceOwnershipStatus.OWNED }
        val pastCount = activeDevices.count { it.statusEnum == DeviceOwnershipStatus.PAST }
        val wishlistCount = activeDevices.count { it.statusEnum == DeviceOwnershipStatus.WISHLIST }

        // Financial aggregation (only across devices with registered purchasePriceYen > 0, never fabricating 0s)
        var pricedCount = 0
        var purchaseSum = 0L
        var recoverySum = 0L
        val yearlyAccumulator = linkedMapOf<Int, MutableYearly>()

        ownedAndPast.forEach { device ->
            val purchase = device.purchasePriceYen?.takeIf { it > 0 }
            val resale = resolveRecoveryYen(device)
            if (purchase != null) {
                pricedCount++
                purchaseSum += purchase
                recoverySum += resale
            } else if (resale > 0) {
                recoverySum += resale
            }

            val purchaseYear = extractYear(device.purchaseDate)
            if (purchaseYear != null && (purchase != null || resale > 0)) {
                val bucket = yearlyAccumulator.getOrPut(purchaseYear) { MutableYearly() }
                bucket.count++
                bucket.purchase += (purchase ?: 0).toLong()
                bucket.recovery += resale.toLong()
            }
        }

        val totalPurchaseYen = if (pricedCount > 0) purchaseSum.coerceAtMost(Int.MAX_VALUE.toLong()).toInt() else null
        val totalRecoveryYen = if (pricedCount > 0 || recoverySum > 0L) {
            recoverySum.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
        } else {
            null
        }
        val netSpendYen = if (totalPurchaseYen != null) {
            (purchaseSum - recoverySum).coerceIn(Int.MIN_VALUE.toLong(), Int.MAX_VALUE.toLong()).toInt()
        } else {
            null
        }
        val recoveryRatePercent = if (purchaseSum > 0L && recoverySum > 0L) {
            ((recoverySum.toDouble() / purchaseSum.toDouble()) * 100.0).roundToInt().coerceIn(0, 999)
        } else if (purchaseSum > 0L) {
            0
        } else {
            null
        }

        // Usage duration calculation (combine devices + fallback to history for average months)
        val companionItems = ownedAndPast.mapNotNull { device ->
            val resolved = resolveDeviceUsageMonths(device, nowMillis) ?: return@mapNotNull null
            CompanionRankingItem(
                device = device,
                usageMonths = resolved.first,
                durationLabel = OwnershipHistoryFormatter.formatDurationJapanese(resolved.first),
                isEstimated = resolved.second,
            )
        }.sortedWith(
            compareByDescending<CompanionRankingItem> { it.usageMonths }
                .thenBy { it.device.name },
        )

        val usageSamples: List<Int> = if (companionItems.isNotEmpty()) {
            companionItems.map { it.usageMonths }
        } else {
            history.mapNotNull { OwnershipHistoryFormatter.durationMonths(it, nowMillis) }
        }
        val averageUsageMonths = if (usageSamples.isNotEmpty()) {
            usageSamples.average().roundToInt().coerceAtLeast(1)
        } else {
            null
        }

        // Manufacturer distribution (Owned + Past, or all active if owned+past is empty)
        val distributionTarget = ownedAndPast.ifEmpty { activeDevices }
        val manufacturerShares = buildTopShares(
            labels = distributionTarget.map { inferManufacturerLabel(it) },
            maxDistinctSlices = 5,
            otherLabel = "その他",
        )

        // SoC family distribution
        val socCounts = SocFamily.entries.mapNotNull { family ->
            val count = distributionTarget.count { classifySocFamily(it.soc) == family }
            if (count > 0) family.label to count else null
        }.sortedByDescending { it.second }
        val socTotal = distributionTarget.size.coerceAtLeast(1)
        val socShares = socCounts.map { (label, count) ->
            StatShareSlice(
                label = label,
                count = count,
                ratio = count.toFloat() / socTotal.toFloat(),
            )
        }

        // Category breakdown (across all active devices)
        val activeTotal = activeDevices.size.coerceAtLeast(1)
        val categoryShares = DeviceCategory.entries.mapNotNull { cat ->
            val count = activeDevices.count { it.categoryEnum == cat }
            if (count > 0) {
                StatShareSlice(
                    label = cat.label,
                    count = count,
                    ratio = count.toFloat() / activeTotal.toFloat(),
                )
            } else {
                null
            }
        }

        val yearlyFinance = yearlyAccumulator.entries
            .sortedBy { it.key }
            .map { (year, acc) ->
                val p = acc.purchase.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
                val r = acc.recovery.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
                YearlyFinanceStat(
                    year = year,
                    deviceCount = acc.count,
                    purchaseTotalYen = p,
                    recoveryTotalYen = r,
                    netSpendYen = p - r,
                )
            }

        return GadgetStatisticsSnapshot(
            totalDeviceCount = activeDevices.size,
            ownedCount = ownedCount,
            pastCount = pastCount,
            wishlistCount = wishlistCount,
            pricedDeviceCount = pricedCount,
            totalPurchaseYen = totalPurchaseYen,
            totalRecoveryYen = totalRecoveryYen,
            netSpendYen = netSpendYen,
            recoveryRatePercent = recoveryRatePercent,
            usageSampleCount = usageSamples.size,
            averageUsageMonths = averageUsageMonths,
            manufacturerShares = manufacturerShares,
            socShares = socShares,
            yearlyFinance = yearlyFinance,
            categoryShares = categoryShares,
            longestCompanions = companionItems.take(5),
        )
    }

    private fun resolveRecoveryYen(device: DeviceEntity): Int {
        val explicit = device.resalePriceYen?.takeIf { it >= 0 }
        if (explicit != null) return explicit
        if (device.statusEnum == DeviceOwnershipStatus.PAST) {
            return EffectiveCostCalculator.parseOptionalYen(device.salePriceMemo)?.coerceAtLeast(0) ?: 0
        }
        return 0
    }

    private fun resolveDeviceUsageMonths(device: DeviceEntity, nowMillis: Long): Pair<Int, Boolean>? {
        device.usageMonthsManual?.takeIf { it >= 1 }?.let { return it to false }
        val endDate = if (device.statusEnum == DeviceOwnershipStatus.PAST) device.disposalDate else ""
        val estimated = EffectiveCostCalculator.estimateMonthsFromPurchaseDate(
            purchaseDate = device.purchaseDate,
            endDate = endDate,
            nowMillis = nowMillis,
        ) ?: return null
        return estimated to true
    }

    private fun extractYear(rawDate: String): Int? {
        val match = yearRegex.find(rawDate) ?: return null
        return match.groupValues[1].toIntOrNull()?.takeIf { it in 1995..2100 }
    }

    private fun buildTopShares(
        labels: List<String>,
        maxDistinctSlices: Int,
        otherLabel: String,
    ): List<StatShareSlice> {
        if (labels.isEmpty()) return emptyList()
        val total = labels.size.toFloat()
        val grouped = labels.groupingBy { it }.eachCount().entries
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })

        if (grouped.size <= maxDistinctSlices) {
            return grouped.map { (label, count) ->
                StatShareSlice(label = label, count = count, ratio = count / total)
            }
        }

        val top = grouped.take(maxDistinctSlices)
        val restCount = grouped.drop(maxDistinctSlices).sumOf { it.value }
        return buildList {
            top.forEach { (label, count) ->
                add(StatShareSlice(label = label, count = count, ratio = count / total))
            }
            if (restCount > 0) {
                add(StatShareSlice(label = otherLabel, count = restCount, ratio = restCount / total))
            }
        }
    }

    private fun normalizeBrandName(raw: String): String {
        val trimmed = raw.trim()
        return when (trimmed.lowercase()) {
            "apple" -> "Apple"
            "google" -> "Google"
            "samsung" -> "Samsung"
            "xiaomi", "redmi", "poco" -> "Xiaomi"
            "sony" -> "Sony"
            "sharp" -> "SHARP"
            "oppo" -> "OPPO"
            "oneplus" -> "OnePlus"
            "nothing" -> "Nothing"
            "asus" -> "ASUS"
            "motorola" -> "Motorola"
            "huawei" -> "HUAWEI"
            else -> trimmed
        }
    }

    private data class MutableYearly(
        var count: Int = 0,
        var purchase: Long = 0L,
        var recovery: Long = 0L,
    )
}
