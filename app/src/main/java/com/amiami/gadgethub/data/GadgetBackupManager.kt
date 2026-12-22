package com.amiami.gadgethub.data

import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

enum class BackupRestoreMode {
    OVERWRITE,
    MERGE,
}

data class BackupDeviceRecord(
    val legacyId: Long,
    val entity: DeviceEntity,
)

data class GadgetBackupPayload(
    val schemaVersion: Int,
    val exportedAt: String,
    val devices: List<BackupDeviceRecord>,
    val compareSlots: List<PersistedCompareSlot>,
    val settings: AppSettings?,
    val rssFeeds: List<RssFeedSource>,
    val ownershipHistory: List<OwnershipHistoryEntity> = emptyList(),
    val bookmarkedNews: List<BookmarkedNewsArticle> = emptyList(),
)

object GadgetBackupManager {
    const val CURRENT_SCHEMA_VERSION = 2
    const val APP_ID = "my_gadget_hub"
    const val MAX_BACKUP_BYTES = 10 * 1024 * 1024 // 10 MB safety cap

    fun defaultBackupFileName(nowMillis: Long = System.currentTimeMillis()): String {
        val formatter = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).apply {
            timeZone = TimeZone.getDefault()
        }
        return "my_gadget_hub_backup_${formatter.format(Date(nowMillis))}.json"
    }

    /**
     * Exports durable user data (devices, compare slots, settings, RSS feeds) as structured JSON.
     * Explicitly EXCLUDES Gemini API keys, device image files/paths, and cached news articles.
     */
    fun exportToJson(
        devices: List<DeviceEntity>,
        compareSlots: List<PersistedCompareSlot>,
        settings: AppSettings,
        ownershipHistory: List<OwnershipHistoryEntity> = emptyList(),
        exportedAtIso: String = formatIsoUtc(System.currentTimeMillis()),
    ): String {
        val root = JSONObject().apply {
            put("schemaVersion", CURRENT_SCHEMA_VERSION)
            put("appId", APP_ID)
            put("exportedAt", exportedAtIso)
            put("devices", JSONArray().apply {
                devices.forEach { device ->
                    put(deviceToJson(device))
                }
            })
            put("compareSlots", JSONArray().apply {
                compareSlots.take(3).forEach { slot ->
                    put(PersistedCompareSlotsCodec.toJson(slot))
                }
            })
            put("ownershipHistory", JSONArray().apply {
                ownershipHistory.forEach { entry ->
                    put(historyEntryToJson(entry))
                }
            })
            put("settings", settingsToJson(settings))
            put("rssFeeds", JSONArray().apply {
                settings.rssFeeds.forEach { feed ->
                    put(
                        JSONObject().apply {
                            put("id", feed.id)
                            put("name", feed.name)
                            put("url", feed.url)
                            put("enabled", feed.enabled)
                        },
                    )
                }
            })
            put("bookmarkedNews", JSONArray().apply {
                settings.bookmarkedNews.forEach { article ->
                    put(BookmarkedNewsCodec.toJson(article))
                }
            })
            put("extensions", JSONObject())
        }
        return root.toString(2)
    }

    /**
     * Parses and validates a backup JSON string safely.
     * Ignores unknown fields for forward compatibility and returns a descriptive Japanese error
     * instead of throwing when given malformed, empty, oversized, or unrelated files.
     */
    fun parseBackupJson(rawJson: String): Result<GadgetBackupPayload> {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty()) {
            return Result.failure(IllegalArgumentException("バックアップファイルが空です。"))
        }
        if (trimmed.toByteArray(Charsets.UTF_8).size > MAX_BACKUP_BYTES) {
            return Result.failure(IllegalArgumentException("ファイルサイズが大きすぎます（10MB上限）。"))
        }
        if (!trimmed.startsWith("{")) {
            return Result.failure(IllegalArgumentException("JSON形式のバックアップファイルではありません。"))
        }

        val root = runCatching { JSONObject(trimmed) }.getOrElse {
            return Result.failure(IllegalArgumentException("JSONの解析に失敗しました。ファイルが破損している可能性があります。"))
        }

        val schemaVersion = if (root.has("schemaVersion") && !root.isNull("schemaVersion")) {
            root.optInt("schemaVersion", -1)
        } else {
            -1
        }
        if (schemaVersion <= 0) {
            return Result.failure(IllegalArgumentException("schemaVersionが見つからないか不正です。"))
        }

        val appId = cleanString(root, "appId")
        if (appId.isNotEmpty() && appId != APP_ID) {
            return Result.failure(IllegalArgumentException("このアプリのバックアップファイルではありません（appId不一致）。"))
        }

        val devicesArray = root.optJSONArray("devices")
            ?: return Result.failure(IllegalArgumentException("端末データ（devices）が見つかりませんでした。"))

        val devices = mutableListOf<BackupDeviceRecord>()
        for (i in 0 until devicesArray.length()) {
            val obj = devicesArray.optJSONObject(i) ?: continue
            val record = parseDeviceRecord(obj) ?: continue
            devices += record
        }

        val compareSlots = PersistedCompareSlotsCodec.fromJsonArray(root.optJSONArray("compareSlots"))
        val ownershipHistory = parseHistoryEntries(root.optJSONArray("ownershipHistory"))
        val rssFeeds = parseRssFeeds(root.optJSONArray("rssFeeds"))
        val bookmarkedNews = BookmarkedNewsCodec.fromJsonArray(root.optJSONArray("bookmarkedNews"))
        val settings = parseSettings(root.optJSONObject("settings"), rssFeeds, bookmarkedNews)
        val exportedAt = cleanString(root, "exportedAt")

        return Result.success(
            GadgetBackupPayload(
                schemaVersion = schemaVersion,
                exportedAt = exportedAt,
                devices = devices,
                compareSlots = compareSlots,
                settings = settings,
                rssFeeds = rssFeeds,
                ownershipHistory = ownershipHistory,
                bookmarkedNews = bookmarkedNews,
            ),
        )
    }

    private fun historyEntryToJson(entry: OwnershipHistoryEntity): JSONObject = JSONObject().apply {
        put("id", entry.id)
        if (entry.linkedDeviceId != null) {
            put("linkedDeviceId", entry.linkedDeviceId)
        } else {
            put("linkedDeviceId", JSONObject.NULL)
        }
        put("deviceName", entry.deviceName)
        put("startDate", entry.startDate)
        put("endDate", entry.endDate)
        put("isCurrent", entry.isCurrent)
        put("eventType", entry.eventType)
        put("memo", entry.memo)
        put("colorHex", entry.colorHex)
        put("category", entry.category)
        put("updatedAt", entry.updatedAt)
    }

    private fun parseHistoryEntries(array: JSONArray?): List<OwnershipHistoryEntity> {
        if (array == null) return emptyList()
        val result = mutableListOf<OwnershipHistoryEntity>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val name = cleanString(obj, "deviceName")
            if (name.isEmpty()) continue
            val linkedDeviceId = if (obj.has("linkedDeviceId") && !obj.isNull("linkedDeviceId")) {
                obj.optLong("linkedDeviceId", -1L).takeIf { it > 0L }
            } else {
                null
            }
            val eventType = HistoryEventType.fromRaw(cleanString(obj, "eventType")).name
            val category = DeviceCategory.fromName(cleanString(obj, "category")).name
            result += OwnershipHistoryEntity(
                id = 0L,
                linkedDeviceId = linkedDeviceId,
                deviceName = name,
                startDate = cleanString(obj, "startDate"),
                endDate = cleanString(obj, "endDate"),
                isCurrent = obj.optBoolean("isCurrent", false),
                eventType = eventType,
                memo = cleanString(obj, "memo"),
                colorHex = if (obj.has("colorHex") && !obj.isNull("colorHex")) {
                    obj.optLong("colorHex", 0xFF3A6EA5L)
                } else {
                    0xFF3A6EA5L
                },
                category = category,
                updatedAt = obj.optLong("updatedAt", System.currentTimeMillis()).takeIf { it > 0L }
                    ?: System.currentTimeMillis(),
            )
        }
        return result
    }

    private fun deviceToJson(device: DeviceEntity): JSONObject = JSONObject().apply {
        put("id", device.id)
        put("name", device.name)
        put("category", device.category)
        put("isOwned", device.isOwned)
        put("ownershipStatus", device.ownershipStatus.ifBlank { device.statusEnum.name })
        put("role", device.role)
        put("manufacturer", device.manufacturer)
        put("modelNumber", device.modelNumber)
        put("osRom", device.osRom)
        put("displaySpec", device.displaySpec)
        put("soc", device.soc)
        put("memoryStorage", device.memoryStorage)
        put("battery", device.battery)
        put("charging", device.charging)
        put("chargingLimitMemo", device.chargingLimitMemo)
        put("weight", device.weight)
        put("simInfo", device.simInfo)
        put("felicaSupport", device.felicaSupport)
        put("speaker", device.speaker)
        put("waterResistance", device.waterResistance)
        put("cameraRear", device.cameraRear)
        put("cameraFront", device.cameraFront)
        put("referencePrice", device.referencePrice)
        put("colorName", device.colorName)
        put("colorHex", device.colorHex)
        put("customRomMemo", device.customRomMemo)
        put("returnDueDate", device.returnDueDate)
        put("disposalDate", device.disposalDate)
        put("disposalMethod", device.disposalMethod)
        put("salePriceMemo", device.salePriceMemo)
        put("purchaseDate", device.purchaseDate)
        putNullableInt("purchasePriceYen", device.purchasePriceYen)
        putNullableInt("resalePriceYen", device.resalePriceYen)
        putNullableInt("usageMonthsManual", device.usageMonthsManual)
        put("freeMemo", device.freeMemo)
        put("needsVerification", device.needsVerification)
        put("isArchived", device.isArchived)
        put("isAiDraft", device.isAiDraft)
        put("detailStyleOverride", device.detailStyleOverride)
        if (!device.categorySpecsJson.isNullOrBlank()) {
            put("categorySpecsJson", device.categorySpecsJson)
        }
        put("updatedAt", device.updatedAt)
        // Export pure-vector illustration preset URIs safely; never export local file paths or binary images.
        DeviceIllustrationPreset.parse(device.imagePath)?.let { preset ->
            put("illustrationPreset", preset.toUriString())
        }
    }

    private fun parseDeviceRecord(obj: JSONObject): BackupDeviceRecord? {
        val name = cleanString(obj, "name")
        if (name.isEmpty()) return null

        val legacyId = obj.optLong("id", 0L).coerceAtLeast(0L)
        val rawStatus = cleanString(obj, "ownershipStatus")
        val legacyIsOwned = obj.optBoolean("isOwned", true)
        val resolvedStatus = DeviceOwnershipStatus.fromRaw(rawStatus, legacyIsOwned)
        val category = DeviceCategory.fromName(cleanString(obj, "category")).name

        val entity = DeviceEntity(
            id = 0L,
            name = name,
            category = category,
            isOwned = resolvedStatus == DeviceOwnershipStatus.OWNED,
            ownershipStatus = resolvedStatus.name,
            role = cleanString(obj, "role"),
            manufacturer = cleanString(obj, "manufacturer"),
            modelNumber = cleanString(obj, "modelNumber"),
            osRom = cleanString(obj, "osRom"),
            displaySpec = cleanString(obj, "displaySpec"),
            soc = cleanString(obj, "soc"),
            memoryStorage = cleanString(obj, "memoryStorage"),
            battery = cleanString(obj, "battery"),
            charging = cleanString(obj, "charging"),
            chargingLimitMemo = cleanString(obj, "chargingLimitMemo"),
            weight = cleanString(obj, "weight"),
            simInfo = cleanString(obj, "simInfo"),
            felicaSupport = cleanString(obj, "felicaSupport"),
            speaker = cleanString(obj, "speaker"),
            waterResistance = cleanString(obj, "waterResistance"),
            cameraRear = cleanString(obj, "cameraRear"),
            cameraFront = cleanString(obj, "cameraFront"),
            referencePrice = cleanString(obj, "referencePrice"),
            colorName = cleanString(obj, "colorName"),
            colorHex = if (obj.has("colorHex") && !obj.isNull("colorHex")) {
                obj.optLong("colorHex", 0xFF3A6EA5L)
            } else {
                0xFF3A6EA5L
            },
            customRomMemo = cleanString(obj, "customRomMemo"),
            returnDueDate = cleanString(obj, "returnDueDate"),
            disposalDate = cleanString(obj, "disposalDate"),
            disposalMethod = cleanString(obj, "disposalMethod"),
            salePriceMemo = cleanString(obj, "salePriceMemo"),
            purchaseDate = cleanString(obj, "purchaseDate"),
            purchasePriceYen = optNullableInt(obj, "purchasePriceYen")?.takeIf { it > 0 },
            resalePriceYen = optNullableInt(obj, "resalePriceYen")?.takeIf { it >= 0 },
            usageMonthsManual = optNullableInt(obj, "usageMonthsManual")?.takeIf { it >= 1 },
            freeMemo = cleanString(obj, "freeMemo"),
            needsVerification = obj.optBoolean("needsVerification", false),
            isArchived = obj.optBoolean("isArchived", false),
            imagePath = DeviceIllustrationPreset
                .parse(cleanString(obj, "illustrationPreset"))
                ?.toUriString()
                .orEmpty(), // Only restore validated pure-vector preset URIs; never restore local file paths
            isAiDraft = obj.optBoolean("isAiDraft", false),
            detailStyleOverride = DeviceDetailStyle.fromOverrideRaw(cleanString(obj, "detailStyleOverride"))?.name ?: "",
            categorySpecsJson = CategorySpecsCodec.sanitizeCategorySpecsJson(
                rawJson = cleanString(obj, "categorySpecsJson"),
                category = DeviceCategory.fromName(category),
            ),
            updatedAt = obj.optLong("updatedAt", System.currentTimeMillis()).takeIf { it > 0L }
                ?: System.currentTimeMillis(),
        )
        return BackupDeviceRecord(legacyId = legacyId, entity = entity)
    }

    private fun settingsToJson(settings: AppSettings): JSONObject = JSONObject().apply {
        put("dynamicColorEnabled", settings.dynamicColorEnabled)
        put("accentPreset", settings.accentPreset.name)
        put("themeMode", settings.themeMode.name)
        put("darkBackgroundStyle", settings.darkBackgroundStyle.name)
        put("deviceDetailStyle", settings.deviceDetailStyle.name)
        put("hapticsEnabled", settings.hapticsEnabled)
        put("expressiveMotionEnabled", settings.expressiveMotionEnabled)
        put("aiEnabled", settings.aiEnabled)
        put("neuralGlowEnabled", settings.neuralGlowEnabled)
        put("geminiModelId", settings.geminiModelId)
        put("geminiGroundingEnabled", settings.geminiGroundingEnabled)
        put("newsNgWords", JSONArray().apply {
            settings.newsNgWords.forEach { put(it) }
        })
        put("showReturnCountdown", settings.showReturnCountdown)
        put("returnTargetLabel", settings.returnTargetLabel)
        put("returnTargetDateIso", settings.returnTargetDateIso)
        // Intentionally omits Gemini API key.
    }

    private fun parseSettings(
        obj: JSONObject?,
        rssFeeds: List<RssFeedSource>,
        bookmarkedNews: List<BookmarkedNewsArticle>,
    ): AppSettings? {
        if (obj == null) return null
        val defaults = AppSettings()
        return AppSettings(
            dynamicColorEnabled = obj.optBoolean("dynamicColorEnabled", defaults.dynamicColorEnabled),
            accentPreset = AccentColorPreset.fromName(cleanString(obj, "accentPreset").ifBlank { defaults.accentPreset.name }),
            themeMode = AppThemeMode.fromName(cleanString(obj, "themeMode").ifBlank { defaults.themeMode.name }),
            darkBackgroundStyle = DarkBackgroundStyle.fromName(cleanString(obj, "darkBackgroundStyle").ifBlank { defaults.darkBackgroundStyle.name }),
            deviceDetailStyle = DeviceDetailStyle.fromName(cleanString(obj, "deviceDetailStyle").ifBlank { defaults.deviceDetailStyle.name }),
            hapticsEnabled = obj.optBoolean("hapticsEnabled", defaults.hapticsEnabled),
            expressiveMotionEnabled = obj.optBoolean("expressiveMotionEnabled", defaults.expressiveMotionEnabled),
            aiEnabled = obj.optBoolean("aiEnabled", defaults.aiEnabled),
            neuralGlowEnabled = obj.optBoolean("neuralGlowEnabled", defaults.neuralGlowEnabled),
            geminiModelId = cleanString(obj, "geminiModelId").ifBlank { defaults.geminiModelId },
            geminiGroundingEnabled = obj.optBoolean("geminiGroundingEnabled", defaults.geminiGroundingEnabled),
            rssFeeds = if (rssFeeds.isNotEmpty()) rssFeeds else defaults.rssFeeds,
            newsNgWords = NewsNgWordsCodec.fromJsonArray(obj.optJSONArray("newsNgWords")),
            bookmarkedNews = bookmarkedNews,
            showReturnCountdown = obj.optBoolean("showReturnCountdown", defaults.showReturnCountdown),
            returnTargetLabel = cleanString(obj, "returnTargetLabel").ifBlank { defaults.returnTargetLabel },
            returnTargetDateIso = cleanString(obj, "returnTargetDateIso").ifBlank { defaults.returnTargetDateIso },
        )
    }

    private fun parseRssFeeds(array: JSONArray?): List<RssFeedSource> {
        if (array == null) return emptyList()
        val result = mutableListOf<RssFeedSource>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val id = cleanString(obj, "id").ifBlank { UUID.randomUUID().toString() }
            val name = cleanString(obj, "name")
            val url = cleanString(obj, "url")
            val enabled = obj.optBoolean("enabled", true)
            val validScheme = url.startsWith("https://", ignoreCase = true) ||
                url.startsWith("http://", ignoreCase = true)
            if (name.isNotBlank() && validScheme) {
                result += RssFeedSource(id = id, name = name, url = url, enabled = enabled)
            }
        }
        return result
    }

    private fun JSONObject.putNullableInt(key: String, value: Int?) {
        if (value != null) put(key, value) else put(key, JSONObject.NULL)
    }

    private fun optNullableInt(obj: JSONObject, key: String): Int? {
        if (!obj.has(key) || obj.isNull(key)) return null
        val raw = obj.opt(key) ?: return null
        return when (raw) {
            is Number -> raw.toInt()
            is String -> raw.trim().toIntOrNull()
            else -> null
        }
    }

    private fun cleanString(obj: JSONObject, key: String): String {
        if (!obj.has(key) || obj.isNull(key)) return ""
        val value = obj.opt(key) ?: return ""
        if (value == JSONObject.NULL) return ""
        val text = value.toString().trim()
        return if (text.equals("null", ignoreCase = true)) "" else text
    }

    private fun formatIsoUtc(millis: Long): String {
        val formatter = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return formatter.format(Date(millis))
    }
}
