package com.amiami.gadgethub.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import org.json.JSONArray
import org.json.JSONObject

data class AiChatSourceLink(
    val title: String,
    val url: String,
)

@Entity(tableName = "ai_chat_threads")
data class AiChatThreadEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "ai_chat_messages",
    indices = [Index(value = ["threadId"])],
)
data class AiChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val threadId: Long,
    val role: String, // "user" or "model"
    val text: String,
    val thoughtText: String = "",
    val imagePathsJson: String = "[]",
    val sourcesJson: String = "[]",
    val isError: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
) {
    val isUser: Boolean
        get() = role == ROLE_USER

    val imagePaths: List<String>
        get() = AiChatCodec.decodeStringList(imagePathsJson)

    val sources: List<AiChatSourceLink>
        get() = AiChatCodec.decodeSources(sourcesJson)

    companion object {
        const val ROLE_USER = "user"
        const val ROLE_MODEL = "model"
    }
}

object AiChatCodec {
    fun encodeStringList(items: List<String>): String {
        val arr = JSONArray()
        items.filter { it.isNotBlank() }.forEach { arr.put(it) }
        return arr.toString()
    }

    fun decodeStringList(raw: String): List<String> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val v = arr.optString(i).trim()
                    if (v.isNotEmpty()) add(v)
                }
            }
        }.getOrDefault(emptyList())
    }

    fun encodeSources(sources: List<AiChatSourceLink>): String {
        val arr = JSONArray()
        sources.forEach { link ->
            if (link.url.isNotBlank()) {
                arr.put(
                    JSONObject().apply {
                        put("title", link.title)
                        put("url", link.url)
                    },
                )
            }
        }
        return arr.toString()
    }

    fun decodeSources(raw: String): List<AiChatSourceLink> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val url = obj.optString("url").trim()
                    if (url.startsWith("https://", ignoreCase = true) || url.startsWith("http://", ignoreCase = true)) {
                        val title = obj.optString("title").trim().ifBlank { url }
                        add(AiChatSourceLink(title = title, url = url))
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    /**
     * Generates a concise 1-line thread title from the first user prompt or photo attachment.
     */
    fun deriveThreadTitle(text: String, imageCount: Int): String {
        val cleaned = text
            .replace('\n', ' ')
            .replace(Regex("\\s+"), " ")
            .trim()
        return when {
            cleaned.isNotEmpty() -> if (cleaned.length > 36) "${cleaned.take(36)}…" else cleaned
            imageCount > 0 -> "画像についての質問"
            else -> "新しいチャット"
        }
    }

    /**
     * Builds a compact, sanitized summary of user devices to attach as optional AI context.
     * Strictly excludes API keys, `imagePath`, and local file URIs.
     */
    fun buildOwnedDevicesContext(devices: List<DeviceEntity>): String {
        if (devices.isEmpty()) return ""
        val active = devices
            .filterNot { it.isArchived }
            .sortedWith(
                compareBy<DeviceEntity> {
                    when (it.statusEnum) {
                        DeviceOwnershipStatus.OWNED -> 0
                        DeviceOwnershipStatus.WISHLIST -> 1
                        DeviceOwnershipStatus.PAST -> 2
                    }
                }.thenByDescending { it.updatedAt },
            )
            .take(15)
        if (active.isEmpty()) return ""

        return buildString {
            appendLine("【ユーザーの登録端末一覧（参考コンテキスト）】")
            active.forEach { d ->
                val details = buildList {
                    add(d.statusEnum.label)
                    add(d.categoryEnum.label)
                    if (d.role.isNotBlank()) add("用途:${d.role.trim()}")
                    if (d.osRom.isNotBlank()) add("OS:${d.osRom.trim()}")
                    if (d.soc.isNotBlank()) add("SoC:${d.soc.trim()}")
                    if (d.memoryStorage.isNotBlank()) add("RAM/容量:${d.memoryStorage.trim()}")
                    if (d.battery.isNotBlank()) add("電池:${d.battery.trim()}")
                    if (d.weight.isNotBlank()) add("重さ:${d.weight.trim()}")
                    if (d.felicaSupport.isNotBlank()) add("FeliCa:${d.felicaSupport.trim()}")
                    if (d.referencePrice.isNotBlank()) add("参考価格:${d.referencePrice.trim()}")
                }.joinToString(" / ")
                appendLine("- ${d.name.trim()}（$details）")
            }
        }.trim()
    }
}
