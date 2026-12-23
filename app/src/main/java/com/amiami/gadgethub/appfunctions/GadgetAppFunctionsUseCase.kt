package com.amiami.gadgethub.appfunctions

import com.amiami.gadgethub.data.DeviceCategory
import com.amiami.gadgethub.data.DeviceEntity
import com.amiami.gadgethub.data.DeviceOwnershipStatus
import com.amiami.gadgethub.util.AppDeepLinkDestination

data class ResolvedAppFunctionScreen(
    val canonicalName: String,
    val description: String,
    val destination: AppDeepLinkDestination,
)

/**
 * Pure, JVM-testable business logic for GadgetHub AppFunctions.
 *
 * Security & privacy contract:
 * - Never exposes Gemini API keys, private settings, purchase/resale prices, return due dates,
 *   free-form personal memos, or local file paths.
 * - Exposes only non-sensitive hardware catalog metadata and explicit allowlisted screen routes.
 */
object GadgetAppFunctionsUseCase {
    const val DEFAULT_SEARCH_LIMIT = 10
    const val MAX_SEARCH_LIMIT = 25

    fun searchDevices(
        devices: List<DeviceEntity>,
        query: String? = null,
        category: String? = null,
        status: String? = null,
        limit: Int? = null,
    ): GadgetSearchResult {
        val cleanQuery = query?.trim().orEmpty()
        val parsedCategory = parseCategoryFilter(category)
        val parsedStatus = parseStatusFilter(status)
        val effectiveLimit = (limit?.takeIf { it > 0 } ?: DEFAULT_SEARCH_LIMIT)
            .coerceIn(1, MAX_SEARCH_LIMIT)

        val activeDevices = devices.filter { !it.isArchived }
        val filtered = activeDevices.filter { device ->
            val categoryMatches = when (parsedCategory) {
                null -> true
                DeviceCategory.SMARTPHONE ->
                    device.categoryEnum == DeviceCategory.SMARTPHONE || device.categoryEnum == DeviceCategory.CANDIDATE
                else -> device.categoryEnum == parsedCategory
            }
            val statusMatches = parsedStatus == null || device.statusEnum == parsedStatus
            val queryMatches = if (cleanQuery.isBlank()) {
                true
            } else {
                val needle = cleanQuery.lowercase()
                buildSearchHaystack(device).contains(needle)
            }
            categoryMatches && statusMatches && queryMatches
        }.sortedWith(
            compareBy<DeviceEntity> { statusSortOrder(it.statusEnum) }
                .thenByDescending { it.updatedAt }
                .thenBy { it.name.lowercase() },
        )

        val summaries = filtered.take(effectiveLimit).map { toSummaryItem(it) }
        return GadgetSearchResult(
            totalMatchedCount = filtered.size,
            items = summaries,
        )
    }

    fun getDeviceKeySpecs(
        devices: List<DeviceEntity>,
        deviceId: Long? = null,
        deviceName: String? = null,
    ): GadgetKeySpecsResult {
        val validId = deviceId?.takeIf { it > 0L }
        val cleanName = deviceName?.trim().orEmpty()
        if (validId == null && cleanName.isBlank()) {
            throw IllegalArgumentException("deviceId または deviceName のいずれかを指定してください。")
        }

        val target = when {
            validId != null -> devices.firstOrNull { it.id == validId }
            else -> {
                val needle = cleanName.lowercase()
                devices.firstOrNull { it.name.equals(cleanName, ignoreCase = true) }
                    ?: devices.firstOrNull { it.name.lowercase().contains(needle) }
                    ?: devices.firstOrNull { "${it.manufacturer} ${it.name}".lowercase().contains(needle) }
            }
        } ?: throw NoSuchElementException(
            if (validId != null) {
                "ID=$validId の登録ガジェットが見つかりませんでした。"
            } else {
                "「$cleanName」に一致する登録ガジェットが見つかりませんでした。"
            },
        )

        val specs = buildSafeKeySpecs(target)
        val summary = buildString {
            append(target.name)
            if (target.manufacturer.isNotBlank()) {
                append("（").append(target.manufacturer).append("）")
            }
            append(" / ").append(target.categoryEnum.label)
            append(" / ").append(target.statusEnum.label)
            val topSpecs = specs.take(3).joinToString("・") { "${it.label}: ${it.value}" }
            if (topSpecs.isNotBlank()) {
                append(" — ").append(topSpecs)
            }
        }

        return GadgetKeySpecsResult(
            id = target.id,
            name = target.name,
            manufacturer = target.manufacturer,
            category = target.categoryEnum.label,
            status = target.statusEnum.label,
            summary = summary,
            specs = specs,
        )
    }

    fun resolveOpenScreenDestination(
        screenName: String,
        deviceId: Long? = null,
        aiEnabled: Boolean = true,
    ): ResolvedAppFunctionScreen {
        val normalized = screenName.trim().lowercase()
        return when (normalized) {
            "home", "ホーム" -> ResolvedAppFunctionScreen(
                canonicalName = "home",
                description = "ガジェットハブのホーム画面を開きます",
                destination = AppDeepLinkDestination.Home,
            )

            "compare", "比較" -> ResolvedAppFunctionScreen(
                canonicalName = "compare",
                description = "ガジェット比較画面を開きます",
                destination = AppDeepLinkDestination.Compare,
            )

            "news", "ニュース" -> ResolvedAppFunctionScreen(
                canonicalName = "news",
                description = "ガジェットニュース画面を開きます",
                destination = AppDeepLinkDestination.News,
            )

            "statistics", "stats", "統計" -> ResolvedAppFunctionScreen(
                canonicalName = "statistics",
                description = "統計ダッシュボードを開きます",
                destination = AppDeepLinkDestination.Statistics,
            )

            "ai_chat", "aichat", "chat", "ai", "aiチャット" -> {
                if (aiEnabled) {
                    ResolvedAppFunctionScreen(
                        canonicalName = "ai_chat",
                        description = "AIガジェット相談チャット画面を開きます",
                        destination = AppDeepLinkDestination.AiChat,
                    )
                } else {
                    ResolvedAppFunctionScreen(
                        canonicalName = "home",
                        description = "AI機能がOFFのためホーム画面を開きます",
                        destination = AppDeepLinkDestination.Home,
                    )
                }
            }

            "device_detail", "detail", "詳細" -> {
                val validId = deviceId?.takeIf { it > 0L }
                    ?: throw IllegalArgumentException("device_detail を開くには有効な deviceId が必要です。")
                ResolvedAppFunctionScreen(
                    canonicalName = "device_detail",
                    description = "選択したガジェットの詳細画面を開きます",
                    destination = AppDeepLinkDestination.DeviceDetail(validId),
                )
            }

            else -> throw IllegalArgumentException(
                "未対応または非公開の画面名です: '$screenName'（指定可能: home, compare, news, ai_chat, statistics, device_detail）",
            )
        }
    }

    internal fun parseCategoryFilter(raw: String?): DeviceCategory? {
        val normalized = raw?.trim().orEmpty().lowercase()
        if (normalized.isBlank() || normalized == "all" || normalized == "すべて") return null
        return when {
            normalized in setOf("smartphone", "phone", "mobile", "スマホ", "スマートフォン") -> DeviceCategory.SMARTPHONE
            normalized in setOf("tablet", "ipad", "タブレット") -> DeviceCategory.TABLET
            normalized in setOf("earphones", "audio", "headphone", "headphones", "tws", "イヤホン", "ヘッドホン") ->
                DeviceCategory.EARPHONES
            normalized in setOf("smartwatch", "watch", "wearable", "スマートウォッチ", "ウォッチ") ->
                DeviceCategory.SMARTWATCH
            normalized in setOf("pc", "laptop", "desktop", "computer", "パソコン", "ノートpc") ->
                DeviceCategory.PC
            else -> throw IllegalArgumentException(
                "無効なカテゴリです: '$raw'（smartphone / tablet / earphones / smartwatch / pc のいずれかを指定してください）",
            )
        }
    }

    internal fun parseStatusFilter(raw: String?): DeviceOwnershipStatus? {
        val normalized = raw?.trim().orEmpty().lowercase()
        if (normalized.isBlank() || normalized == "all" || normalized == "すべて") return null
        return when (normalized) {
            "owned", "持ってる", "所持", "所持中" -> DeviceOwnershipStatus.OWNED
            "wishlist", "want", "candidate", "ほしい", "欲しい", "検討中" -> DeviceOwnershipStatus.WISHLIST
            "past", "previous", "持ってた", "過去" -> DeviceOwnershipStatus.PAST
            else -> throw IllegalArgumentException(
                "無効なステータスです: '$raw'（owned / wishlist / past のいずれかを指定してください）",
            )
        }
    }

    private fun statusSortOrder(status: DeviceOwnershipStatus): Int = when (status) {
        DeviceOwnershipStatus.OWNED -> 0
        DeviceOwnershipStatus.WISHLIST -> 1
        DeviceOwnershipStatus.PAST -> 2
    }

    private fun buildSearchHaystack(device: DeviceEntity): String = buildString {
        append(device.name).append(' ')
        append(device.manufacturer).append(' ')
        append(device.categoryEnum.label).append(' ')
        append(device.role).append(' ')
        append(device.soc).append(' ')
        append(device.osRom).append(' ')
        if (device.isEarphones) {
            val a = device.audioSpecs
            append(a.subtypeLabel).append(' ').append(a.formatCodecsSummary()).append(' ').append(a.formatAncSummary())
        } else if (device.isSmartwatch) {
            val w = device.watchSpecs
            append(w.watchOsLabel).append(' ').append(w.caseSizeMm).append(' ').append(w.nfcPaymentLabel)
        } else if (device.isPc) {
            val p = device.pcSpecs
            append(p.subtypeLabel).append(' ').append(p.cpuModel).append(' ').append(p.gpuModel).append(' ')
            append(p.storageSummary).append(' ').append(p.osLabel)
        }
    }.lowercase()

    private fun toSummaryItem(device: DeviceEntity): GadgetSummaryItem {
        val highlight = buildSafeKeySpecs(device)
            .take(2)
            .joinToString(" · ") { "${it.label}: ${it.value}" }
        return GadgetSummaryItem(
            id = device.id,
            name = device.name,
            manufacturer = device.manufacturer,
            category = device.categoryEnum.label,
            status = device.statusEnum.label,
            role = device.role,
            keyHighlight = highlight,
        )
    }

    private fun buildSafeKeySpecs(device: DeviceEntity): List<GadgetSpecEntry> {
        val list = mutableListOf<GadgetSpecEntry>()
        fun addIfPresent(label: String, value: String?) {
            val clean = value?.trim().orEmpty()
            if (clean.isNotBlank() && clean != "未設定" && clean != "-") {
                list += GadgetSpecEntry(label = label, value = clean)
            }
        }

        when {
            device.isEarphones -> {
                val a = device.audioSpecs
                addIfPresent("タイプ", a.subtypeLabel)
                addIfPresent("ANC・外音", a.formatAncSummary())
                addIfPresent("対応コーデック", a.formatCodecsSummary())
                addIfPresent("バッテリー", a.formatCompactBatterySummary().ifBlank { device.battery })
                addIfPresent("ドライバー", a.driverConfig)
                addIfPresent("Bluetooth", a.bluetoothVersion)
                addIfPresent("防塵防水", a.waterResistance.ifBlank { device.waterResistance })
            }

            device.isSmartwatch -> {
                val w = device.watchSpecs
                addIfPresent("OS", w.watchOsLabel)
                addIfPresent("ケース", w.formatCaseSummary())
                addIfPresent("バッテリー", w.formatBatterySummary().ifBlank { device.battery })
                addIfPresent("NFC決済", w.nfcPaymentLabel)
                addIfPresent("GPS", w.gpsTypeLabel)
                addIfPresent("センサー", w.formatSensorsSummary())
                addIfPresent("防水・耐久", w.waterDurability.ifBlank { device.waterResistance })
            }

            device.isPc -> {
                val p = device.pcSpecs
                addIfPresent("タイプ", p.subtypeLabel)
                addIfPresent("CPU", p.cpuModel)
                addIfPresent("GPU", p.gpuModel)
                addIfPresent("メモリ", p.formatMemorySummary())
                addIfPresent("ストレージ", p.storageSummary)
                addIfPresent("OS", p.osLabel)
                addIfPresent("ディスプレイ", device.displaySpec)
                addIfPresent("ポート", p.formatPortsSummary())
            }

            else -> {
                addIfPresent("SoC", device.soc)
                addIfPresent("RAM / ストレージ", device.memoryStorage)
                addIfPresent("ディスプレイ", device.displaySpec)
                addIfPresent("バッテリー", device.battery)
                addIfPresent("カメラ", device.cameraSummary)
                addIfPresent("OS / ROM", device.osRom)
                addIfPresent("重量", device.weight)
                addIfPresent("防水防塵", device.waterResistance)
            }
        }
        return list
    }
}
