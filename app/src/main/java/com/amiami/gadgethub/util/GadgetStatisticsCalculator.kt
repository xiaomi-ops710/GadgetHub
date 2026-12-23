package com.amiami.gadgethub.util

import com.amiami.gadgethub.data.DeviceCategory
import com.amiami.gadgethub.data.DeviceCompanionLinkEntity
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

enum class PcCpuFamily(val label: String) {
    INTEL("Intel"),
    AMD_RYZEN("AMD Ryzen"),
    APPLE_SILICON("Apple Silicon"),
    SNAPDRAGON_X("Snapdragon X"),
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

data class FrequentBluetoothDeviceStat(
    val device: DeviceEntity,
    val link: DeviceCompanionLinkEntity,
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
    val socExcludedCount: Int = 0,
    val pcCpuShares: List<StatShareSlice> = emptyList(),
    val mobileSocDeviceCount: Int = 0,
    val pcCpuDeviceCount: Int = 0,
    val nonProcessorDeviceCount: Int = 0,
    val frequentBluetoothDevices: List<FrequentBluetoothDeviceStat> = emptyList(),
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

    fun classifyPcCpuFamily(rawCpu: String): PcCpuFamily {
        val cleaned = DeviceDetailSpecSplitter.cleanValue(rawCpu).lowercase()
        if (cleaned.isEmpty()) return PcCpuFamily.OTHER_OR_UNSET
        return when {
            cleaned.contains("snapdragon x") ||
                cleaned.contains("qualcomm") ||
                cleaned.contains("x elite") ||
                cleaned.contains("x plus") -> PcCpuFamily.SNAPDRAGON_X

            cleaned.contains("apple") ||
                Regex("""\bm[1-9](\s*(pro|max|ultra))?\b""").containsMatchIn(cleaned) -> PcCpuFamily.APPLE_SILICON

            cleaned.contains("ryzen") ||
                cleaned.contains("amd") ||
                cleaned.contains("threadripper") ||
                cleaned.contains("epyc") ||
                cleaned.contains("athlon") -> PcCpuFamily.AMD_RYZEN

            cleaned.contains("intel") ||
                cleaned.contains("core ultra") ||
                Regex("""\bcore\s*i[3579]\b""").containsMatchIn(cleaned) ||
                Regex("""\bi[3579]-\d{4,5}""").containsMatchIn(cleaned) ||
                Regex("""\bcore\s*[3579]\b""").containsMatchIn(cleaned) ||
                Regex("""\bn(95|97|100|150|200|305)\b""").containsMatchIn(cleaned) ||
                cleaned.contains("xeon") ||
                cleaned.contains("celeron") ||
                cleaned.contains("pentium") -> PcCpuFamily.INTEL

            else -> PcCpuFamily.OTHER_OR_UNSET
        }
    }

    fun inferManufacturerLabel(device: DeviceEntity): String {
        val explicit = DeviceDetailSpecSplitter.cleanValue(device.manufacturer)
        if (explicit.isNotEmpty()) return normalizeBrandName(explicit)

        val lowerName = device.name.lowercase()
        return when {
            lowerName.contains("apple watch") || lowerName.contains("airpods") || lowerName.contains("beats") ||
                lowerName.contains("iphone") || lowerName.contains("ipad") ||
                lowerName.contains("macbook") || lowerName.contains("mac mini") ||
                lowerName.contains("mac studio") || lowerName.contains("imac") ||
                lowerName.contains("mac pro") -> "Apple"
            lowerName.contains("thinkpad") || lowerName.contains("ideapad") || lowerName.contains("legion") ||
                lowerName.contains("thinkbook") || lowerName.contains("yoga ") || lowerName.contains("lenovo") -> "Lenovo"
            lowerName.contains("surface") || lowerName.contains("microsoft") -> "Microsoft"
            lowerName.contains("xps ") || lowerName.contains("alienware") || lowerName.contains("inspiron") ||
                lowerName.contains("latitude") || lowerName.contains("optiplex") || lowerName.contains("dell") -> "Dell"
            lowerName.contains("spectre") || lowerName.contains("pavilion") || lowerName.contains("elitebook") ||
                lowerName.contains("probook") || lowerName.contains("omen") || lowerName.contains("envy") ||
                lowerName.startsWith("hp ") || lowerName.contains(" hp ") -> "HP"
            lowerName.contains("gmktec") -> "GMKtec"
            lowerName.contains("minisforum") -> "Minisforum"
            lowerName.contains("beelink") -> "Beelink"
            lowerName.contains("vaio") -> "VAIO"
            lowerName.contains("fmv") || lowerName.contains("lifebook") || lowerName.contains("富士通") ||
                lowerName.contains("fujitsu") -> "富士通"
            lowerName.contains("let's note") || lowerName.contains("lets note") || lowerName.contains("panasonic") -> "Panasonic"
            lowerName.contains("msi ") || lowerName.startsWith("msi") -> "MSI"
            lowerName.contains("acer") || lowerName.contains("swift ") || lowerName.contains("predator") -> "Acer"
            lowerName.contains("razer") || lowerName.contains("blade ") -> "Razer"
            lowerName.contains("gigabyte") || lowerName.contains("aorus") -> "GIGABYTE"
            lowerName.contains("galleria") -> "GALLERIA"
            lowerName.contains("mouse ") || lowerName.contains("g-tune") || lowerName.contains("daiv") -> "Mouse"
            lowerName.contains("pixel") || lowerName.contains("nexus") -> "Google"
            lowerName.contains("fitbit") -> "Fitbit"
            lowerName.contains("galaxy") || lowerName.contains("samsung") -> "Samsung"
            lowerName.contains("garmin") || lowerName.contains("forerunner") || lowerName.contains("fenix") ||
                lowerName.contains("epix") || lowerName.contains("venu ") || lowerName.contains("instinct") -> "Garmin"
            lowerName.contains("amazfit") || lowerName.contains("zepp") -> "Amazfit"
            lowerName.contains("suunto") -> "Suunto"
            lowerName.contains("coros") -> "COROS"
            lowerName.contains("polar ") || lowerName.startsWith("polar") -> "Polar"
            lowerName.contains("casio") || lowerName.contains("g-shock") || lowerName.contains("gshock") -> "Casio"
            lowerName.contains("withings") || lowerName.contains("scanwatch") -> "Withings"
            lowerName.contains("mobvoi") || lowerName.contains("ticwatch") -> "Mobvoi"
            lowerName.contains("xiaomi") || lowerName.contains("redmi") || lowerName.contains("poco") ||
                lowerName.contains("mi band") || lowerName.contains("smart band") -> "Xiaomi"
            lowerName.contains("xperia") || lowerName.contains("wf-") || lowerName.contains("wh-") ||
                lowerName.contains("linkbuds") || lowerName.contains("sony") -> "Sony"
            lowerName.contains("bose") || lowerName.contains("quietcomfort") -> "Bose"
            lowerName.contains("sennheiser") || lowerName.contains("momentum") ||
                Regex("""\bie\s*\d{2,3}""").containsMatchIn(lowerName) -> "Sennheiser"
            lowerName.contains("technics") || lowerName.contains("eah-") -> "Technics"
            lowerName.contains("anker") || lowerName.contains("soundcore") -> "Anker"
            lowerName.contains("audio-technica") || lowerName.contains("ath-") -> "Audio-Technica"
            lowerName.contains("jbl") -> "JBL"
            lowerName.contains("shokz") || lowerName.contains("openrun") || lowerName.contains("openfit") -> "Shokz"
            lowerName.contains("final ") || lowerName.contains("ze8000") || lowerName.contains("ze3000") -> "final"
            lowerName.contains("moondrop") || lowerName.contains("水月雨") -> "Moondrop"
            lowerName.contains("shure") || lowerName.contains("se215") || lowerName.contains("aonic") -> "Shure"
            lowerName.contains("aquos") -> "SHARP"
            lowerName.contains("oppo") || lowerName.contains("find x") || lowerName.contains("reno") || lowerName.contains("enco") -> "OPPO"
            lowerName.contains("oneplus") -> "OnePlus"
            lowerName.contains("nothing") || lowerName.contains("cmf") || lowerName.contains("ear (") -> "Nothing"
            lowerName.contains("zenfone") || lowerName.contains("rog ") || lowerName.contains("rog phone") ||
                lowerName.contains("zenbook") || lowerName.contains("vivobook") || lowerName.contains("tuf ") ||
                lowerName.contains("asus") -> "ASUS"
            lowerName.contains("motorola") || lowerName.contains("moto ") || lowerName.contains("razr") -> "Motorola"
            lowerName.contains("vivo") || lowerName.contains("iqoo") -> "vivo"
            lowerName.contains("huawei") || lowerName.contains("freebuds") ||
                lowerName.contains("watch gt") || lowerName.contains("watch fit") ||
                lowerName.contains("matebook") -> "HUAWEI"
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
        companionLinks: Map<Long, DeviceCompanionLinkEntity> = emptyMap(),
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

        // Mobile SoC family distribution (Smartphones / Tablets / Candidates only)
        val socEligible = distributionTarget.filter { it.categoryEnum.supportsSocStats }
        val socExcludedCount = (distributionTarget.size - socEligible.size).coerceAtLeast(0)
        val socShares = if (socEligible.isEmpty()) {
            emptyList()
        } else {
            val socCounts = SocFamily.entries.mapNotNull { family ->
                val count = socEligible.count { classifySocFamily(it.soc) == family }
                if (count > 0) family.label to count else null
            }.sortedByDescending { it.second }
            val socTotal = socEligible.size.coerceAtLeast(1)
            socCounts.map { (label, count) ->
                StatShareSlice(
                    label = label,
                    count = count,
                    ratio = count.toFloat() / socTotal.toFloat(),
                )
            }
        }

        // PC CPU family distribution (PCs only; Earphones & Smartwatches excluded from both)
        val pcCpuEligible = distributionTarget.filter { it.categoryEnum.supportsPcCpuStats }
        val nonProcessorDeviceCount = distributionTarget.count {
            !it.categoryEnum.supportsSocStats && !it.categoryEnum.supportsPcCpuStats
        }
        val pcCpuShares = if (pcCpuEligible.isEmpty()) {
            emptyList()
        } else {
            val pcCpuCounts = PcCpuFamily.entries.mapNotNull { family ->
                val count = pcCpuEligible.count { device ->
                    val rawCpu = device.pcSpecs.cpuModel.ifBlank { device.soc }
                    classifyPcCpuFamily(rawCpu) == family
                }
                if (count > 0) family.label to count else null
            }.sortedByDescending { it.second }
            val pcTotal = pcCpuEligible.size.coerceAtLeast(1)
            pcCpuCounts.map { (label, count) ->
                StatShareSlice(
                    label = label,
                    count = count,
                    ratio = count.toFloat() / pcTotal.toFloat(),
                )
            }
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

        val frequentBluetoothDevices = activeDevices
            .filter { it.isEarphones || it.isSmartwatch }
            .mapNotNull { device ->
                val link = companionLinks[device.id] ?: return@mapNotNull null
                if (link.connectionCount <= 0) return@mapNotNull null
                FrequentBluetoothDeviceStat(device = device, link = link)
            }
            .sortedWith(
                compareByDescending<FrequentBluetoothDeviceStat> { it.link.connectionCount }
                    .thenByDescending { it.link.lastConnectedAt }
                    .thenBy { it.device.name },
            )
            .take(5)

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
            socExcludedCount = socExcludedCount,
            pcCpuShares = pcCpuShares,
            mobileSocDeviceCount = socEligible.size,
            pcCpuDeviceCount = pcCpuEligible.size,
            nonProcessorDeviceCount = nonProcessorDeviceCount,
            frequentBluetoothDevices = frequentBluetoothDevices,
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
            "apple", "beats" -> "Apple"
            "google" -> "Google"
            "fitbit" -> "Fitbit"
            "samsung" -> "Samsung"
            "garmin", "ガーミン" -> "Garmin"
            "amazfit", "zepp", "アマズフィット" -> "Amazfit"
            "suunto", "スント" -> "Suunto"
            "coros", "カロス" -> "COROS"
            "polar", "ポラール" -> "Polar"
            "casio", "g-shock", "カシオ" -> "Casio"
            "withings", "ウィジングズ" -> "Withings"
            "mobvoi", "ticwatch" -> "Mobvoi"
            "xiaomi", "redmi", "poco" -> "Xiaomi"
            "sony", "ソニー" -> "Sony"
            "bose", "ボーズ" -> "Bose"
            "sennheiser", "ゼンハイザー" -> "Sennheiser"
            "technics", "テクニクス" -> "Technics"
            "anker", "soundcore", "アンカー" -> "Anker"
            "audio-technica", "オーディオテクニカ" -> "Audio-Technica"
            "jbl" -> "JBL"
            "shokz", "ショックス" -> "Shokz"
            "final" -> "final"
            "moondrop", "水月雨" -> "Moondrop"
            "shure", "シュア" -> "Shure"
            "sharp" -> "SHARP"
            "oppo" -> "OPPO"
            "oneplus" -> "OnePlus"
            "nothing", "cmf" -> "Nothing"
            "asus" -> "ASUS"
            "lenovo", "レノボ" -> "Lenovo"
            "dell", "デル" -> "Dell"
            "hp" -> "HP"
            "microsoft", "マイクロソフト" -> "Microsoft"
            "gmktec" -> "GMKtec"
            "minisforum" -> "Minisforum"
            "beelink" -> "Beelink"
            "vaio" -> "VAIO"
            "fujitsu", "富士通" -> "富士通"
            "panasonic", "パナソニック" -> "Panasonic"
            "msi" -> "MSI"
            "acer" -> "Acer"
            "razer" -> "Razer"
            "gigabyte" -> "GIGABYTE"
            "galleria" -> "GALLERIA"
            "mouse", "マウスコンピューター" -> "Mouse"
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
