package com.amiami.gadgethub.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.UUID

private val Context.appPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "gadget_hub_preferences",
)

enum class AppThemeMode(val label: String) {
    SYSTEM("システム"),
    LIGHT("ライト"),
    DARK("ダーク");

    companion object {
        fun fromName(raw: String?): AppThemeMode =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: SYSTEM
    }
}

enum class DarkBackgroundStyle(val label: String) {
    STANDARD("標準ダーク"),
    PURE_BLACK("ピュア黒");

    companion object {
        fun fromName(raw: String?): DarkBackgroundStyle =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: STANDARD
    }
}

enum class AccentColorPreset(val label: String) {
    PIXEL_BLUE("Pixel Blue"),
    SAGE_GREEN("Sage Green"),
    TEAL("Teal"),
    AMBER("Amber"),
    CORAL("Coral"),
    ROSE("Rose"),
    LAVENDER("Lavender"),
    MONOCHROME_SLATE("Slate");

    companion object {
        fun fromName(raw: String?): AccentColorPreset =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PIXEL_BLUE
    }
}

enum class GeminiThinkingLevel(
    val label: String,
    val subtitle: String,
    val thinkingBudget: Int?,
) {
    AUTO("自動", "モデルにおまかせ", null),
    LOW("軽量", "素早く簡潔に回答", 512),
    MEDIUM("標準", "バランス重視で推論", 2048),
    HIGH("熟考", "深く丁寧に比較・分析", 8192);

    companion object {
        fun fromName(raw: String?): GeminiThinkingLevel =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: AUTO
    }
}

data class RssFeedSource(
    val id: String,
    val name: String,
    val url: String,
    val enabled: Boolean = true,
    val category: String = "",
)

object DefaultRssFeeds {
    val initial: List<RssFeedSource> = listOf(
        RssFeedSource(
            id = "ktai_watch",
            name = "ケータイ Watch",
            url = "https://k-tai.watch.impress.co.jp/data/rss/1.0/ktw/feed.rdf",
            enabled = true,
            category = "スマホ",
        ),
        RssFeedSource(
            id = "itmedia_mobile",
            name = "ITmedia Mobile",
            url = "https://rss.itmedia.co.jp/rss/2.0/mobile.xml",
            enabled = true,
            category = "スマホ",
        ),
    )

    fun serialize(feeds: List<RssFeedSource>): String {
        val array = JSONArray()
        feeds.forEach { feed ->
            array.put(
                JSONObject().apply {
                    put("id", feed.id)
                    put("name", feed.name)
                    put("url", feed.url)
                    put("enabled", feed.enabled)
                    if (feed.category.isNotBlank()) {
                        put("category", feed.category.trim())
                    }
                },
            )
        }
        return array.toString()
    }

    fun deserialize(raw: String?): List<RssFeedSource> {
        if (raw.isNullOrBlank()) return initial
        return runCatching {
            val array = JSONArray(raw)
            val result = mutableListOf<RssFeedSource>()
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val id = obj.optString("id").takeUnless { it.isBlank() || it.equals("null", ignoreCase = true) }
                    ?: UUID.randomUUID().toString()
                val name = obj.optString("name").trim().takeUnless { it.equals("null", ignoreCase = true) }.orEmpty()
                val url = obj.optString("url").trim().takeUnless { it.equals("null", ignoreCase = true) }.orEmpty()
                val enabled = obj.optBoolean("enabled", true)
                val category = obj.optString("category").trim().takeUnless { it.equals("null", ignoreCase = true) }.orEmpty()
                val validScheme = url.startsWith("https://", ignoreCase = true) ||
                    url.startsWith("http://", ignoreCase = true)
                if (name.isNotBlank() && validScheme) {
                    result += RssFeedSource(id = id, name = name, url = url, enabled = enabled, category = category)
                }
            }
            if (result.isEmpty()) initial else result
        }.getOrDefault(initial)
    }
}

data class PersistedCompareSlot(
    val selectedDeviceId: Long? = null,
    val mode: String = "OWNED_PICKER",
    val modelInputText: String = "",
    val source: String = "EMPTY",
    val spec: CompareSpecDraft = CompareSpecDraft(),
)

object PersistedCompareSlotsCodec {
    fun serialize(slots: List<PersistedCompareSlot>): String {
        val array = JSONArray()
        slots.take(3).forEach { slot ->
            array.put(toJson(slot))
        }
        return array.toString()
    }

    fun toJson(slot: PersistedCompareSlot): JSONObject = JSONObject().apply {
        if (slot.selectedDeviceId != null) {
            put("selectedDeviceId", slot.selectedDeviceId)
        } else {
            put("selectedDeviceId", JSONObject.NULL)
        }
        put("mode", slot.mode)
        put("modelInputText", slot.modelInputText)
        put("source", slot.source)
        if (slot.selectedDeviceId == null && slot.spec.name.isNotBlank()) {
            put(
                "spec",
                JSONObject().apply {
                    put("name", slot.spec.name)
                    put("category", slot.spec.category.name)
                    if (slot.spec.manufacturer.isNotBlank()) put("manufacturer", slot.spec.manufacturer)
                    if (slot.spec.releaseOrPurchaseYear.isNotBlank()) put("releaseOrPurchaseYear", slot.spec.releaseOrPurchaseYear)
                    put("displaySpec", slot.spec.displaySpec)
                    put("soc", slot.spec.soc)
                    put("memoryStorage", slot.spec.memoryStorage)
                    put("battery", slot.spec.battery)
                    put("charging", slot.spec.charging)
                    put("weight", slot.spec.weight)
                    put("felicaSupport", slot.spec.felicaSupport)
                    put("speaker", slot.spec.speaker)
                    put("osRom", slot.spec.osRom)
                    put("referencePrice", slot.spec.referencePrice)
                    put("simInfo", slot.spec.simInfo)
                    put("waterResistance", slot.spec.waterResistance)
                    put("cameraRear", slot.spec.cameraRear)
                    put("cameraFront", slot.spec.cameraFront)
                    put("notes", slot.spec.notes)
                    val encodedCategorySpecs = when (slot.spec.category) {
                        DeviceCategory.EARPHONES -> CategorySpecsCodec.encodeAudioSpecs(slot.spec.audioSpecs)
                        DeviceCategory.SMARTWATCH -> CategorySpecsCodec.encodeWatchSpecs(slot.spec.watchSpecs)
                        DeviceCategory.PC -> CategorySpecsCodec.encodePcSpecs(slot.spec.pcSpecs)
                        else -> CategorySpecsCodec.encodeAudioSpecs(slot.spec.audioSpecs)
                            ?: CategorySpecsCodec.encodeWatchSpecs(slot.spec.watchSpecs)
                            ?: CategorySpecsCodec.encodePcSpecs(slot.spec.pcSpecs)
                    }
                    encodedCategorySpecs?.let { encoded ->
                        put("categorySpecsJson", encoded)
                    }
                },
            )
        }
    }

    fun deserialize(raw: String?): List<PersistedCompareSlot> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            fromJsonArray(array)
        }.getOrDefault(emptyList())
    }

    fun fromJsonArray(array: JSONArray?): List<PersistedCompareSlot> {
        if (array == null) return emptyList()
        val result = mutableListOf<PersistedCompareSlot>()
        for (i in 0 until array.length()) {
            if (result.size >= 3) break
            val obj = array.optJSONObject(i) ?: continue
            val deviceId = if (obj.has("selectedDeviceId") && !obj.isNull("selectedDeviceId")) {
                obj.optLong("selectedDeviceId", -1L).takeIf { it > 0L }
            } else {
                null
            }
            val mode = cleanJsonString(obj, "mode").ifBlank { "OWNED_PICKER" }
            val modelInputText = cleanJsonString(obj, "modelInputText")
            val source = cleanJsonString(obj, "source").ifBlank { "EMPTY" }
            val specObj = obj.optJSONObject("spec")
            val spec = if (specObj != null) {
                val category = DeviceCategory.fromName(cleanJsonString(specObj, "category"))
                val rawCategorySpecs = cleanJsonString(specObj, "categorySpecsJson")
                val audioSpecs = CategorySpecsCodec.decodeAudioSpecs(rawCategorySpecs)
                val watchSpecs = CategorySpecsCodec.decodeWatchSpecs(rawCategorySpecs)
                val pcSpecs = CategorySpecsCodec.decodePcSpecs(rawCategorySpecs)
                CompareSpecDraft(
                    name = cleanJsonString(specObj, "name"),
                    category = category,
                    manufacturer = cleanJsonString(specObj, "manufacturer"),
                    releaseOrPurchaseYear = cleanJsonString(specObj, "releaseOrPurchaseYear"),
                    displaySpec = cleanJsonString(specObj, "displaySpec"),
                    soc = cleanJsonString(specObj, "soc"),
                    memoryStorage = cleanJsonString(specObj, "memoryStorage"),
                    battery = cleanJsonString(specObj, "battery"),
                    charging = cleanJsonString(specObj, "charging"),
                    weight = cleanJsonString(specObj, "weight"),
                    felicaSupport = cleanJsonString(specObj, "felicaSupport"),
                    speaker = cleanJsonString(specObj, "speaker"),
                    osRom = cleanJsonString(specObj, "osRom"),
                    referencePrice = cleanJsonString(specObj, "referencePrice"),
                    simInfo = cleanJsonString(specObj, "simInfo"),
                    waterResistance = cleanJsonString(specObj, "waterResistance"),
                    cameraRear = cleanJsonString(specObj, "cameraRear"),
                    cameraFront = cleanJsonString(specObj, "cameraFront"),
                    notes = cleanJsonString(specObj, "notes"),
                    audioSpecs = audioSpecs,
                    watchSpecs = watchSpecs,
                    pcSpecs = pcSpecs,
                )
            } else {
                CompareSpecDraft()
            }
            if (deviceId != null || spec.name.isNotBlank()) {
                result += PersistedCompareSlot(
                    selectedDeviceId = deviceId,
                    mode = mode,
                    modelInputText = modelInputText,
                    source = source,
                    spec = spec,
                )
            }
        }
        return result
    }

    private fun cleanJsonString(obj: JSONObject, key: String): String {
        if (!obj.has(key) || obj.isNull(key)) return ""
        val value = obj.opt(key) ?: return ""
        if (value == JSONObject.NULL) return ""
        val text = value.toString().trim()
        return if (text.equals("null", ignoreCase = true)) "" else text
    }
}

data class BookmarkedNewsArticle(
    val title: String,
    val summary: String,
    val sourceName: String,
    val sourceUrl: String,
    val publishedAt: String,
    val category: String,
    val imageUrl: String = "",
    val savedAt: Long = System.currentTimeMillis(),
) {
    fun toNewsArticleEntity(): NewsArticleEntity {
        val stableNegativeId = -kotlin.math.abs(sourceUrl.hashCode().toLong()).let { if (it == 0L) 1L else it }
        return NewsArticleEntity(
            id = stableNegativeId,
            title = title,
            summary = summary,
            sourceName = sourceName,
            sourceUrl = sourceUrl,
            publishedAt = publishedAt,
            category = category,
            imageUrl = imageUrl,
            sourceType = NewsSourceType.RSS_FEED.name,
        )
    }
}

fun NewsArticleEntity.toBookmarkedNewsArticle(): BookmarkedNewsArticle = BookmarkedNewsArticle(
    title = title,
    summary = summary,
    sourceName = sourceName,
    sourceUrl = sourceUrl,
    publishedAt = publishedAt,
    category = category,
    imageUrl = imageUrl,
    savedAt = System.currentTimeMillis(),
)

object NewsNgWordsCodec {
    fun serialize(words: List<String>): String {
        val array = JSONArray()
        words.map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }
            .forEach { array.put(it) }
        return array.toString()
    }

    fun deserialize(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            fromJsonArray(array)
        }.getOrDefault(emptyList())
    }

    fun fromJsonArray(array: JSONArray?): List<String> {
        if (array == null) return emptyList()
        val result = mutableListOf<String>()
        for (i in 0 until array.length()) {
            val word = array.optString(i).trim()
            if (word.isNotEmpty() && !word.equals("null", ignoreCase = true)) {
                result += word
            }
        }
        return result.distinctBy { it.lowercase() }
    }
}

object BookmarkedNewsCodec {
    fun serialize(articles: List<BookmarkedNewsArticle>): String {
        val array = JSONArray()
        articles.distinctBy { it.sourceUrl.trim() }.forEach { article ->
            if (article.sourceUrl.isBlank() || article.title.isBlank()) return@forEach
            array.put(toJson(article))
        }
        return array.toString()
    }

    fun toJson(article: BookmarkedNewsArticle): JSONObject = JSONObject().apply {
        put("title", article.title)
        put("summary", article.summary)
        put("sourceName", article.sourceName)
        put("sourceUrl", article.sourceUrl)
        put("publishedAt", article.publishedAt)
        put("category", article.category)
        put("imageUrl", article.imageUrl)
        put("savedAt", article.savedAt)
    }

    fun deserialize(raw: String?): List<BookmarkedNewsArticle> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            fromJsonArray(JSONArray(raw))
        }.getOrDefault(emptyList())
    }

    fun fromJsonArray(array: JSONArray?): List<BookmarkedNewsArticle> {
        if (array == null) return emptyList()
        val result = mutableListOf<BookmarkedNewsArticle>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val url = obj.optString("sourceUrl").trim()
                .takeUnless { it.equals("null", ignoreCase = true) }.orEmpty()
            val title = obj.optString("title").trim()
                .takeUnless { it.equals("null", ignoreCase = true) }.orEmpty()
            if (url.isBlank() || title.isBlank()) continue
            result += BookmarkedNewsArticle(
                title = title,
                summary = obj.optString("summary").takeUnless { it.equals("null", ignoreCase = true) }.orEmpty(),
                sourceName = obj.optString("sourceName").takeUnless { it.equals("null", ignoreCase = true) }.orEmpty(),
                sourceUrl = url,
                publishedAt = obj.optString("publishedAt").takeUnless { it.equals("null", ignoreCase = true) }.orEmpty(),
                category = obj.optString("category", "その他")
                    .takeUnless { it.isBlank() || it.equals("null", ignoreCase = true) }
                    ?: "その他",
                imageUrl = obj.optString("imageUrl").takeUnless { it.equals("null", ignoreCase = true) }.orEmpty(),
                savedAt = obj.optLong("savedAt", 0L),
            )
        }
        return result.distinctBy { it.sourceUrl }
    }
}

object AiCompletedDeviceIdsCodec {
    fun serialize(ids: Set<Long>): String {
        val array = JSONArray()
        ids.filter { it > 0L }.sorted().forEach { array.put(it) }
        return array.toString()
    }

    fun deserialize(raw: String?): Set<Long> {
        if (raw.isNullOrBlank()) return emptySet()
        return runCatching {
            val array = JSONArray(raw)
            buildSet {
                for (i in 0 until array.length()) {
                    val id = array.optLong(i, -1L)
                    if (id > 0L) add(id)
                }
            }
        }.getOrDefault(emptySet())
    }
}

object StringSetJsonCodec {
    fun serialize(items: Set<String>): String {
        val array = JSONArray()
        items.map { it.trim() }.filter { it.isNotEmpty() }.sorted().forEach { array.put(it) }
        return array.toString()
    }

    fun deserialize(raw: String?): Set<String> {
        if (raw.isNullOrBlank()) return emptySet()
        return runCatching {
            val array = JSONArray(raw)
            buildSet {
                for (i in 0 until array.length()) {
                    val v = array.optString(i).trim()
                    if (v.isNotEmpty() && !v.equals("null", ignoreCase = true)) {
                        add(v)
                    }
                }
            }
        }.getOrDefault(emptySet())
    }
}

data class AppSettings(
    val dynamicColorEnabled: Boolean = true,
    val accentPreset: AccentColorPreset = AccentColorPreset.PIXEL_BLUE,
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val darkBackgroundStyle: DarkBackgroundStyle = DarkBackgroundStyle.STANDARD,
    val deviceDetailStyle: DeviceDetailStyle = DeviceDetailStyle.STANDARD,
    val colorOsHeroBgPath: String = "",
    val colorOsHeroBgScrimAlpha: Float = 0.34f,
    val hapticsEnabled: Boolean = true,
    val expressiveMotionEnabled: Boolean = true,
    val aiEnabled: Boolean = false,
    val neuralGlowEnabled: Boolean = true,
    val geminiModelId: String = GeminiModelPolicy.DEFAULT_FALLBACK_MODEL_ID,
    val geminiGroundingEnabled: Boolean = false,
    val geminiThinkingLevel: GeminiThinkingLevel = GeminiThinkingLevel.AUTO,
    val pinnedAiChatThreadIds: Set<Long> = emptySet(),
    val aiAutoFallbackPersistModel: Boolean = false,
    val cachedGeminiModels: List<GeminiModelOption> = emptyList(),
    val rssFeeds: List<RssFeedSource> = DefaultRssFeeds.initial,
    val newsNgWords: List<String> = emptyList(),
    val bookmarkedNews: List<BookmarkedNewsArticle> = emptyList(),
    val showReturnCountdown: Boolean = false,
    val returnTargetLabel: String = "",
    val returnTargetDateIso: String = "",
    val aiCompletedDeviceIds: Set<Long> = emptySet(),
    val receiveBetaUpdates: Boolean = false,
    val notificationsMasterEnabled: Boolean = true,
    val notifyAppUpdates: Boolean = false,
    val notifyReturnReminders: Boolean = false,
    val notifyDeviceConnection: Boolean = false,
    val notifyLowBatteryAlert: Boolean = true,
    val lastNotifiedUpdateVersion: String = "",
    val notifiedReturnMilestones: Set<String> = emptySet(),
) {
    val updateChannel: UpdateChannel
        get() = UpdateChannel.fromLegacyBetaFlag(receiveBetaUpdates)

    val effectiveNotifyAppUpdates: Boolean
        get() = notificationsMasterEnabled && notifyAppUpdates

    val effectiveNotifyReturnReminders: Boolean
        get() = notificationsMasterEnabled && notifyReturnReminders

    val effectiveNotifyDeviceConnection: Boolean
        get() = notificationsMasterEnabled && notifyDeviceConnection

    val effectiveNotifyLowBatteryAlert: Boolean
        get() = notificationsMasterEnabled && notifyDeviceConnection && notifyLowBatteryAlert
}

class AppPreferencesRepository(private val context: Context) {
    private object Keys {
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color_enabled")
        val ACCENT_PRESET = stringPreferencesKey("accent_preset")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DARK_BACKGROUND_STYLE = stringPreferencesKey("dark_background_style")
        val DEVICE_DETAIL_STYLE = stringPreferencesKey("device_detail_style")
        val COLOROS_HERO_BG_PATH = stringPreferencesKey("coloros_hero_bg_path")
        val COLOROS_HERO_BG_SCRIM = androidx.datastore.preferences.core.floatPreferencesKey("coloros_hero_bg_scrim_alpha")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val EXPRESSIVE_MOTION_ENABLED = booleanPreferencesKey("expressive_motion_enabled")
        val AI_ENABLED = booleanPreferencesKey("ai_enabled")
        val NEURAL_GLOW_ENABLED = booleanPreferencesKey("neural_glow_enabled")
        val GEMINI_MODEL_ID = stringPreferencesKey("gemini_model_id")
        val GEMINI_GROUNDING_ENABLED = booleanPreferencesKey("gemini_grounding_enabled")
        val GEMINI_THINKING_LEVEL = stringPreferencesKey("gemini_thinking_level")
        val PINNED_AI_CHAT_THREAD_IDS_JSON = stringPreferencesKey("pinned_ai_chat_thread_ids_json")
        val AI_AUTO_FALLBACK_PERSIST = booleanPreferencesKey("ai_auto_fallback_persist")
        val CACHED_GEMINI_MODELS_JSON = stringPreferencesKey("cached_gemini_models_json")
        val RSS_FEEDS_JSON = stringPreferencesKey("rss_feeds_json")
        val NEWS_NG_WORDS_JSON = stringPreferencesKey("news_ng_words_json")
        val BOOKMARKED_NEWS_JSON = stringPreferencesKey("bookmarked_news_json")
        val SHOW_RETURN_COUNTDOWN = booleanPreferencesKey("show_return_countdown")
        val RETURN_TARGET_LABEL = stringPreferencesKey("return_target_label")
        val RETURN_TARGET_DATE = stringPreferencesKey("return_target_date_iso")
        val INITIAL_SEED_DONE = booleanPreferencesKey("initial_seed_done")
        val COMPARE_SLOTS_JSON = stringPreferencesKey("compare_slots_json")
        val AI_COMPLETED_DEVICE_IDS_JSON = stringPreferencesKey("ai_completed_device_ids_json")
        val RECEIVE_BETA_UPDATES = booleanPreferencesKey("receive_beta_updates")
        val NOTIFICATIONS_MASTER_ENABLED = booleanPreferencesKey("notifications_master_enabled")
        val NOTIFY_APP_UPDATES = booleanPreferencesKey("notify_app_updates")
        val NOTIFY_RETURN_REMINDERS = booleanPreferencesKey("notify_return_reminders")
        val NOTIFY_DEVICE_CONNECTION = booleanPreferencesKey("notify_device_connection")
        val NOTIFY_LOW_BATTERY_ALERT = booleanPreferencesKey("notify_low_battery_alert")
        val LAST_NOTIFIED_UPDATE_VERSION = stringPreferencesKey("last_notified_update_version")
        val NOTIFIED_RETURN_MILESTONES_JSON = stringPreferencesKey("notified_return_milestones_json")
    }

    val settingsFlow: Flow<AppSettings> = context.appPreferencesDataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { prefs ->
            AppSettings(
                dynamicColorEnabled = prefs[Keys.DYNAMIC_COLOR] ?: true,
                accentPreset = AccentColorPreset.fromName(prefs[Keys.ACCENT_PRESET]),
                themeMode = AppThemeMode.fromName(prefs[Keys.THEME_MODE]),
                darkBackgroundStyle = DarkBackgroundStyle.fromName(prefs[Keys.DARK_BACKGROUND_STYLE]),
                deviceDetailStyle = DeviceDetailStyle.fromName(prefs[Keys.DEVICE_DETAIL_STYLE]),
                colorOsHeroBgPath = prefs[Keys.COLOROS_HERO_BG_PATH].orEmpty(),
                colorOsHeroBgScrimAlpha = (prefs[Keys.COLOROS_HERO_BG_SCRIM] ?: 0.34f).coerceIn(0f, 0.75f),
                hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
                expressiveMotionEnabled = prefs[Keys.EXPRESSIVE_MOTION_ENABLED] ?: true,
                aiEnabled = prefs[Keys.AI_ENABLED] ?: false,
                neuralGlowEnabled = prefs[Keys.NEURAL_GLOW_ENABLED] ?: true,
                geminiModelId = prefs[Keys.GEMINI_MODEL_ID]?.ifBlank { GeminiModelPolicy.DEFAULT_FALLBACK_MODEL_ID }
                    ?: GeminiModelPolicy.DEFAULT_FALLBACK_MODEL_ID,
                geminiGroundingEnabled = prefs[Keys.GEMINI_GROUNDING_ENABLED] ?: false,
                geminiThinkingLevel = GeminiThinkingLevel.fromName(prefs[Keys.GEMINI_THINKING_LEVEL]),
                pinnedAiChatThreadIds = AiCompletedDeviceIdsCodec.deserialize(prefs[Keys.PINNED_AI_CHAT_THREAD_IDS_JSON]),
                aiAutoFallbackPersistModel = prefs[Keys.AI_AUTO_FALLBACK_PERSIST] ?: false,
                cachedGeminiModels = GeminiModelOptionCodec.deserialize(prefs[Keys.CACHED_GEMINI_MODELS_JSON]),
                rssFeeds = DefaultRssFeeds.deserialize(prefs[Keys.RSS_FEEDS_JSON]),
                newsNgWords = NewsNgWordsCodec.deserialize(prefs[Keys.NEWS_NG_WORDS_JSON]),
                bookmarkedNews = BookmarkedNewsCodec.deserialize(prefs[Keys.BOOKMARKED_NEWS_JSON]),
                showReturnCountdown = prefs[Keys.SHOW_RETURN_COUNTDOWN] ?: false,
                returnTargetLabel = prefs[Keys.RETURN_TARGET_LABEL].orEmpty(),
                returnTargetDateIso = prefs[Keys.RETURN_TARGET_DATE].orEmpty(),
                aiCompletedDeviceIds = AiCompletedDeviceIdsCodec.deserialize(prefs[Keys.AI_COMPLETED_DEVICE_IDS_JSON]),
                receiveBetaUpdates = prefs[Keys.RECEIVE_BETA_UPDATES] ?: false,
                notificationsMasterEnabled = prefs[Keys.NOTIFICATIONS_MASTER_ENABLED] ?: true,
                notifyAppUpdates = prefs[Keys.NOTIFY_APP_UPDATES] ?: false,
                notifyReturnReminders = prefs[Keys.NOTIFY_RETURN_REMINDERS] ?: false,
                notifyDeviceConnection = prefs[Keys.NOTIFY_DEVICE_CONNECTION] ?: false,
                notifyLowBatteryAlert = prefs[Keys.NOTIFY_LOW_BATTERY_ALERT] ?: true,
                lastNotifiedUpdateVersion = prefs[Keys.LAST_NOTIFIED_UPDATE_VERSION].orEmpty(),
                notifiedReturnMilestones = StringSetJsonCodec.deserialize(prefs[Keys.NOTIFIED_RETURN_MILESTONES_JSON]),
            )
        }

    suspend fun isInitialSeedDone(): Boolean {
        return context.appPreferencesDataStore.data
            .catch { exception ->
                if (exception is IOException) emit(emptyPreferences()) else throw exception
            }
            .first()[Keys.INITIAL_SEED_DONE] ?: false
    }

    suspend fun markInitialSeedDone() {
        context.appPreferencesDataStore.edit { prefs ->
            prefs[Keys.INITIAL_SEED_DONE] = true
        }
    }

    suspend fun setDynamicColorEnabled(enabled: Boolean) {
        context.appPreferencesDataStore.edit { prefs ->
            prefs[Keys.DYNAMIC_COLOR] = enabled
        }
    }

    suspend fun setAccentPreset(preset: AccentColorPreset) {
        context.appPreferencesDataStore.edit { prefs ->
            prefs[Keys.ACCENT_PRESET] = preset.name
            prefs[Keys.DYNAMIC_COLOR] = false
        }
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.appPreferencesDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }

    suspend fun setDarkBackgroundStyle(style: DarkBackgroundStyle) {
        context.appPreferencesDataStore.edit { prefs ->
            prefs[Keys.DARK_BACKGROUND_STYLE] = style.name
        }
    }

    suspend fun setDeviceDetailStyle(style: DeviceDetailStyle) {
        context.appPreferencesDataStore.edit { prefs ->
            prefs[Keys.DEVICE_DETAIL_STYLE] = style.name
        }
    }

    suspend fun setColorOsHeroBgPath(path: String) {
        context.appPreferencesDataStore.edit { prefs ->
            prefs[Keys.COLOROS_HERO_BG_PATH] = path
        }
    }

    suspend fun setColorOsHeroBgScrimAlpha(alpha: Float) {
        context.appPreferencesDataStore.edit { prefs ->
            prefs[Keys.COLOROS_HERO_BG_SCRIM] = alpha.coerceIn(0f, 0.75f)
        }
    }

    suspend fun resetColorOsHeroBackground() {
        context.appPreferencesDataStore.edit { prefs ->
            prefs[Keys.COLOROS_HERO_BG_PATH] = ""
            prefs[Keys.COLOROS_HERO_BG_SCRIM] = 0.34f
        }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.appPreferencesDataStore.edit { prefs ->
            prefs[Keys.HAPTICS_ENABLED] = enabled
        }
    }

    suspend fun setExpressiveMotionEnabled(enabled: Boolean) {
        context.appPreferencesDataStore.edit { prefs ->
            prefs[Keys.EXPRESSIVE_MOTION_ENABLED] = enabled
        }
    }

    suspend fun setAiEnabled(enabled: Boolean) {
        context.appPreferencesDataStore.edit { prefs ->
            prefs[Keys.AI_ENABLED] = enabled
        }
    }

    suspend fun setNeuralGlowEnabled(enabled: Boolean) {
        context.appPreferencesDataStore.edit { prefs ->
            prefs[Keys.NEURAL_GLOW_ENABLED] = enabled
        }
    }

    suspend fun setGeminiModelId(modelId: String) {
        val cleaned = modelId.trim().removePrefix("models/")
        if (cleaned.isEmpty()) return
        context.appPreferencesDataStore.edit { prefs ->
            prefs[Keys.GEMINI_MODEL_ID] = cleaned
        }
    }

    suspend fun setGeminiGroundingEnabled(enabled: Boolean) {
        context.appPreferencesDataStore.edit { prefs ->
            prefs[Keys.GEMINI_GROUNDING_ENABLED] = enabled
        }
    }

    suspend fun setGeminiThinkingLevel(level: GeminiThinkingLevel) {
        context.appPreferencesDataStore.edit { prefs ->
            prefs[Keys.GEMINI_THINKING_LEVEL] = level.name
        }
    }

    suspend fun togglePinnedAiChatThread(threadId: Long) {
        if (threadId <= 0L) return
        context.appPreferencesDataStore.edit { prefs ->
            val current = AiCompletedDeviceIdsCodec.deserialize(prefs[Keys.PINNED_AI_CHAT_THREAD_IDS_JSON])
            val updated = if (threadId in current) current - threadId else current + threadId
            prefs[Keys.PINNED_AI_CHAT_THREAD_IDS_JSON] = AiCompletedDeviceIdsCodec.serialize(updated)
        }
    }

    suspend fun unpinAiChatThread(threadId: Long) {
        if (threadId <= 0L) return
        context.appPreferencesDataStore.edit { prefs ->
            val current = AiCompletedDeviceIdsCodec.deserialize(prefs[Keys.PINNED_AI_CHAT_THREAD_IDS_JSON])
            if (threadId in current) {
                prefs[Keys.PINNED_AI_CHAT_THREAD_IDS_JSON] = AiCompletedDeviceIdsCodec.serialize(current - threadId)
            }
        }
    }

    suspend fun setAiAutoFallbackPersistModel(persist: Boolean) {
        context.appPreferencesDataStore.edit { prefs ->
            prefs[Keys.AI_AUTO_FALLBACK_PERSIST] = persist
        }
    }

    suspend fun saveCachedGeminiModels(models: List<GeminiModelOption>) {
        context.appPreferencesDataStore.edit { prefs ->
            prefs[Keys.CACHED_GEMINI_MODELS_JSON] = GeminiModelOptionCodec.serialize(models)
        }
    }

    suspend fun saveRssFeeds(feeds: List<RssFeedSource>) {
        context.appPreferencesDataStore.edit { prefs ->
            prefs[Keys.RSS_FEEDS_JSON] = DefaultRssFeeds.serialize(feeds)
        }
    }

    suspend fun saveNewsNgWords(words: List<String>) {
        context.appPreferencesDataStore.edit { prefs ->
            prefs[Keys.NEWS_NG_WORDS_JSON] = NewsNgWordsCodec.serialize(words)
        }
    }

    suspend fun saveBookmarkedNews(articles: List<BookmarkedNewsArticle>) {
        context.appPreferencesDataStore.edit { prefs ->
            prefs[Keys.BOOKMARKED_NEWS_JSON] = BookmarkedNewsCodec.serialize(articles)
        }
    }

    suspend fun setShowReturnCountdown(enabled: Boolean) {
        context.appPreferencesDataStore.edit { prefs ->
            prefs[Keys.SHOW_RETURN_COUNTDOWN] = enabled
        }
    }

    suspend fun setReturnTarget(label: String, dateIso: String) {
        context.appPreferencesDataStore.edit { prefs ->
            prefs[Keys.RETURN_TARGET_LABEL] = label.trim()
            prefs[Keys.RETURN_TARGET_DATE] = dateIso.trim()
        }
    }

    suspend fun setReceiveBetaUpdates(enabled: Boolean) {
        context.appPreferencesDataStore.edit { prefs ->
            prefs[Keys.RECEIVE_BETA_UPDATES] = enabled
        }
    }

    suspend fun setNotificationsMasterEnabled(enabled: Boolean) {
        context.appPreferencesDataStore.edit { prefs ->
            prefs[Keys.NOTIFICATIONS_MASTER_ENABLED] = enabled
        }
    }

    suspend fun setNotifyAppUpdates(enabled: Boolean) {
        context.appPreferencesDataStore.edit { prefs ->
            prefs[Keys.NOTIFY_APP_UPDATES] = enabled
        }
    }

    suspend fun setNotifyReturnReminders(enabled: Boolean) {
        context.appPreferencesDataStore.edit { prefs ->
            prefs[Keys.NOTIFY_RETURN_REMINDERS] = enabled
        }
    }

    suspend fun setNotifyDeviceConnection(enabled: Boolean) {
        context.appPreferencesDataStore.edit { prefs ->
            prefs[Keys.NOTIFY_DEVICE_CONNECTION] = enabled
        }
    }

    suspend fun setNotifyLowBatteryAlert(enabled: Boolean) {
        context.appPreferencesDataStore.edit { prefs ->
            prefs[Keys.NOTIFY_LOW_BATTERY_ALERT] = enabled
        }
    }

    suspend fun setLastNotifiedUpdateVersion(versionTag: String) {
        context.appPreferencesDataStore.edit { prefs ->
            prefs[Keys.LAST_NOTIFIED_UPDATE_VERSION] = versionTag.trim()
        }
    }

    suspend fun saveNotifiedReturnMilestones(keys: Set<String>) {
        context.appPreferencesDataStore.edit { prefs ->
            prefs[Keys.NOTIFIED_RETURN_MILESTONES_JSON] = StringSetJsonCodec.serialize(keys)
        }
    }

    suspend fun pruneNotifiedReturnMilestonesForTarget(targetKey: String, newDateIso: String) {
        context.appPreferencesDataStore.edit { prefs ->
            val current = StringSetJsonCodec.deserialize(prefs[Keys.NOTIFIED_RETURN_MILESTONES_JSON])
            val prefix = "$targetKey|"
            val keepPrefix = if (newDateIso.isNotBlank()) "$targetKey|${newDateIso.trim()}|" else null
            val updated = current.filterTo(linkedSetOf()) { entry ->
                !entry.startsWith(prefix) || (keepPrefix != null && entry.startsWith(keepPrefix))
            }
            if (updated != current) {
                prefs[Keys.NOTIFIED_RETURN_MILESTONES_JSON] = StringSetJsonCodec.serialize(updated)
            }
        }
    }

    suspend fun resetAppearanceDefaults() {
        context.appPreferencesDataStore.edit { prefs ->
            prefs[Keys.DYNAMIC_COLOR] = true
            prefs[Keys.ACCENT_PRESET] = AccentColorPreset.PIXEL_BLUE.name
            prefs[Keys.THEME_MODE] = AppThemeMode.SYSTEM.name
            prefs[Keys.DARK_BACKGROUND_STYLE] = DarkBackgroundStyle.STANDARD.name
            prefs[Keys.DEVICE_DETAIL_STYLE] = DeviceDetailStyle.STANDARD.name
            prefs[Keys.HAPTICS_ENABLED] = true
            prefs[Keys.EXPRESSIVE_MOTION_ENABLED] = true
            prefs[Keys.NEURAL_GLOW_ENABLED] = true
        }
    }

    suspend fun getSavedCompareSlots(): List<PersistedCompareSlot> {
        val raw = context.appPreferencesDataStore.data
            .catch { exception ->
                if (exception is IOException) emit(emptyPreferences()) else throw exception
            }
            .first()[Keys.COMPARE_SLOTS_JSON]
        return PersistedCompareSlotsCodec.deserialize(raw)
    }

    suspend fun saveCompareSlots(slots: List<PersistedCompareSlot>) {
        context.appPreferencesDataStore.edit { prefs ->
            prefs[Keys.COMPARE_SLOTS_JSON] = PersistedCompareSlotsCodec.serialize(slots)
        }
    }

    suspend fun markAiSpecCompleted(deviceId: Long) {
        if (deviceId <= 0L) return
        context.appPreferencesDataStore.edit { prefs ->
            val current = AiCompletedDeviceIdsCodec.deserialize(prefs[Keys.AI_COMPLETED_DEVICE_IDS_JSON])
            prefs[Keys.AI_COMPLETED_DEVICE_IDS_JSON] = AiCompletedDeviceIdsCodec.serialize(current + deviceId)
        }
    }

    suspend fun unmarkAiSpecCompleted(deviceId: Long) {
        if (deviceId <= 0L) return
        context.appPreferencesDataStore.edit { prefs ->
            val current = AiCompletedDeviceIdsCodec.deserialize(prefs[Keys.AI_COMPLETED_DEVICE_IDS_JSON])
            if (deviceId in current) {
                prefs[Keys.AI_COMPLETED_DEVICE_IDS_JSON] = AiCompletedDeviceIdsCodec.serialize(current - deviceId)
            }
        }
    }

    suspend fun applySettingsSnapshot(settings: AppSettings) {
        context.appPreferencesDataStore.edit { prefs ->
            prefs[Keys.DYNAMIC_COLOR] = settings.dynamicColorEnabled
            prefs[Keys.ACCENT_PRESET] = settings.accentPreset.name
            prefs[Keys.THEME_MODE] = settings.themeMode.name
            prefs[Keys.DARK_BACKGROUND_STYLE] = settings.darkBackgroundStyle.name
            prefs[Keys.DEVICE_DETAIL_STYLE] = settings.deviceDetailStyle.name
            prefs[Keys.HAPTICS_ENABLED] = settings.hapticsEnabled
            prefs[Keys.EXPRESSIVE_MOTION_ENABLED] = settings.expressiveMotionEnabled
            prefs[Keys.AI_ENABLED] = settings.aiEnabled
            prefs[Keys.NEURAL_GLOW_ENABLED] = settings.neuralGlowEnabled
            prefs[Keys.GEMINI_MODEL_ID] = settings.geminiModelId.ifBlank { GeminiModelPolicy.DEFAULT_FALLBACK_MODEL_ID }
            prefs[Keys.GEMINI_GROUNDING_ENABLED] = settings.geminiGroundingEnabled
            prefs[Keys.GEMINI_THINKING_LEVEL] = settings.geminiThinkingLevel.name
            prefs[Keys.AI_AUTO_FALLBACK_PERSIST] = settings.aiAutoFallbackPersistModel
            prefs[Keys.RSS_FEEDS_JSON] = DefaultRssFeeds.serialize(settings.rssFeeds)
            prefs[Keys.NEWS_NG_WORDS_JSON] = NewsNgWordsCodec.serialize(settings.newsNgWords)
            prefs[Keys.BOOKMARKED_NEWS_JSON] = BookmarkedNewsCodec.serialize(settings.bookmarkedNews)
            prefs[Keys.SHOW_RETURN_COUNTDOWN] = settings.showReturnCountdown
            prefs[Keys.RETURN_TARGET_LABEL] = settings.returnTargetLabel.trim()
            prefs[Keys.RETURN_TARGET_DATE] = settings.returnTargetDateIso.trim()
            if (settings.aiCompletedDeviceIds.isNotEmpty()) {
                prefs[Keys.AI_COMPLETED_DEVICE_IDS_JSON] =
                    AiCompletedDeviceIdsCodec.serialize(settings.aiCompletedDeviceIds)
            }
            if (settings.pinnedAiChatThreadIds.isNotEmpty()) {
                prefs[Keys.PINNED_AI_CHAT_THREAD_IDS_JSON] =
                    AiCompletedDeviceIdsCodec.serialize(settings.pinnedAiChatThreadIds)
            }
            prefs[Keys.RECEIVE_BETA_UPDATES] = settings.receiveBetaUpdates
            prefs[Keys.NOTIFICATIONS_MASTER_ENABLED] = settings.notificationsMasterEnabled
        }
    }
}
