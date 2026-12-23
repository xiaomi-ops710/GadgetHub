package com.amiami.gadgethub.data

import org.json.JSONArray
import org.json.JSONObject

enum class GeminiModelTier(val label: String) {
    FAST_LITE("軽量・高速"),
    STANDARD("標準"),
    HIGH_PERF("高性能"),
}

/**
 * Centralized Gemini model discovery, classification, and automatic fallback policy.
 *
 * - Removes legacy 1.x / 2.0 / 2.5 hardcoded recommendations in favor of dynamic `ListModels`
 *   discovery filtered to `generateContent`-capable current Gemini models.
 * - Provides safe, bounded 1-time fallback to `3.5 Flash-Lite` (resolved dynamically from
 *   `ListModels` when available) on transient/model errors without retrying auth/offline errors.
 */
object GeminiModelPolicy {
    const val FALLBACK_DISPLAY_NAME = "3.5 Flash-Lite"
    const val DEFAULT_FALLBACK_MODEL_ID = "gemini-3.5-flash-lite"

    /**
     * Minimal offline/pre-key fallback presets containing only current-generation models
     * (no retired 1.x / 2.0 / 2.5 series).
     */
    val offlineFallbackPresets: List<GeminiModelOption> = listOf(
        GeminiModelOption(
            id = DEFAULT_FALLBACK_MODEL_ID,
            displayName = "Gemini 3.5 Flash-Lite",
            description = "高速・安定の標準フォールバックモデル",
            tier = GeminiModelTier.FAST_LITE,
        ),
        GeminiModelOption(
            id = "gemini-3.5-flash",
            displayName = "Gemini 3.5 Flash",
            description = "バランス重視の標準モデル",
            tier = GeminiModelTier.STANDARD,
        ),
        GeminiModelOption(
            id = "gemini-3.5-pro",
            displayName = "Gemini 3.5 Pro",
            description = "高度な分析・詳細比較向けモデル",
            tier = GeminiModelTier.HIGH_PERF,
        ),
    )

    private val LEGACY_OR_NON_TEXT_TOKENS = listOf(
        "embedding",
        "aqa",
        "imagen",
        "veo",
        "tts",
        "audio-only",
        "robotics",
        "computer-use",
        "bisheng",
        "gemma",
        "learnlm",
        "gemini-1.0",
        "gemini-1.5",
        "gemini-pro-vision",
        "gemini-2.0",
        "gemini-2.5",
    )

    fun isRecommendedCurrentModel(id: String): Boolean {
        val lower = id.trim().removePrefix("models/").lowercase()
        if (lower.isEmpty() || !lower.contains("gemini")) return false
        if (LEGACY_OR_NON_TEXT_TOKENS.any { lower.contains(it) }) return false
        return true
    }

    fun classifyTier(id: String, displayName: String = ""): GeminiModelTier {
        val text = "$id $displayName".lowercase()
        return when {
            text.contains("lite") || text.contains("nano") || text.contains("8b") -> GeminiModelTier.FAST_LITE
            text.contains("pro") || text.contains("ultra") || text.contains("thinking") -> GeminiModelTier.HIGH_PERF
            else -> GeminiModelTier.STANDARD
        }
    }

    fun sortRecommendedModels(models: List<GeminiModelOption>): List<GeminiModelOption> {
        return models
            .distinctBy { it.id.lowercase() }
            .sortedWith(
                compareByDescending<GeminiModelOption> { isFlashLite35Model(it.id) }
                    .thenBy { it.tier.ordinal }
                    .thenByDescending { extractMajorMinorVersion(it.id) }
                    .thenBy { it.id.contains("exp", ignoreCase = true) }
                    .thenBy { it.id },
            )
    }

    /**
     * Filters raw `ListModels` results to active `generateContent` Gemini models, prioritizing
     * current models (dropping retired 1.x/2.x if newer models exist; if an API key ONLY has
     * older models available, preserves them rather than returning an empty list).
     */
    fun filterAndRankDiscoveredModels(raw: List<GeminiModelOption>): List<GeminiModelOption> {
        if (raw.isEmpty()) return emptyList()
        val enriched = raw.map { option ->
            option.copy(tier = classifyTier(option.id, option.displayName))
        }
        val currentOnly = enriched.filter { isRecommendedCurrentModel(it.id) }
        val usable = if (currentOnly.isNotEmpty()) {
            currentOnly
        } else {
            enriched.filter { opt ->
                val lower = opt.id.lowercase()
                lower.contains("gemini") &&
                    !lower.contains("embedding") &&
                    !lower.contains("imagen") &&
                    !lower.contains("veo") &&
                    !lower.contains("tts")
            }
        }
        return sortRecommendedModels(usable)
    }

    fun isFlashLite35Model(modelId: String): Boolean {
        val lower = modelId.trim().removePrefix("models/").lowercase()
        return lower.contains("3.5") && lower.contains("flash") && lower.contains("lite")
    }

    /**
     * Resolves the exact `3.5 Flash-Lite` model ID from cached/discovered `ListModels` results,
     * falling back cleanly to [DEFAULT_FALLBACK_MODEL_ID].
     */
    fun resolveFlashLiteFallbackModelId(discoveredModels: List<GeminiModelOption>): String {
        val candidates = discoveredModels.filter { isFlashLite35Model(it.id) }
        if (candidates.isEmpty()) return DEFAULT_FALLBACK_MODEL_ID
        return candidates
            .sortedWith(
                compareBy<GeminiModelOption> { it.id.contains("preview", ignoreCase = true) || it.id.contains("exp", ignoreCase = true) }
                    .thenBy { it.id.length },
            )
            .first()
            .id
    }

    /**
     * Guard deciding whether a failed request may safely perform a SINGLE automatic fallback to
     * `3.5 Flash-Lite`.
     *
     * Never retries:
     * - When already running the fallback model
     * - HTTP 401 / 403 (invalid API key or permission denied)
     * - Offline / DNS / connection refused errors
     */
    fun shouldFallbackToFlashLite(
        currentModelId: String,
        fallbackModelId: String,
        httpStatusCode: Int?,
        errorMessage: String = "",
        isEmptyOrUnusableResponse: Boolean = false,
    ): Boolean {
        val normCurrent = currentModelId.trim().removePrefix("models/").lowercase()
        val normFallback = fallbackModelId.trim().removePrefix("models/").lowercase()
        if (normCurrent.isEmpty() || normFallback.isEmpty()) return false
        if (normCurrent == normFallback || isFlashLite35Model(normCurrent)) return false

        if (isEmptyOrUnusableResponse) return true

        val lowerMsg = errorMessage.lowercase()
        if (lowerMsg.contains("unknownhost") ||
            lowerMsg.contains("unable to resolve host") ||
            lowerMsg.contains("network is unreachable") ||
            lowerMsg.contains("failed to connect") ||
            lowerMsg.contains("api_key_invalid") ||
            lowerMsg.contains("api key not valid")
        ) {
            return false
        }

        return when (httpStatusCode) {
            401, 403 -> false
            404, 429, 500, 502, 503, 504 -> true
            400 -> lowerMsg.contains("model") ||
                lowerMsg.contains("not supported") ||
                lowerMsg.contains("not found") ||
                lowerMsg.contains("unsupported")
            null -> lowerMsg.contains("deadline_exceeded") ||
                lowerMsg.contains("timeout") ||
                lowerMsg.contains("timed out") ||
                lowerMsg.contains("unavailable") ||
                lowerMsg.contains("resource_exhausted") ||
                lowerMsg.contains("応答が空") ||
                lowerMsg.contains("変換できませんでした")
            else -> httpStatusCode in 500..599
        }
    }

    fun formatFallbackNotice(resolvedModelId: String): String {
        val label = if (isFlashLite35Model(resolvedModelId)) FALLBACK_DISPLAY_NAME else resolvedModelId
        return "応答できないため、自動で $label に切り替えて再取得しました"
    }

    private fun extractMajorMinorVersion(id: String): Double {
        val match = Regex("""gemini-(\d+)(?:\.(\d+))?""", RegexOption.IGNORE_CASE).find(id) ?: return 0.0
        val major = match.groupValues[1].toIntOrNull() ?: 0
        val minor = match.groupValues.getOrNull(2)?.toIntOrNull() ?: 0
        return major * 100.0 + minor
    }
}

object GeminiModelOptionCodec {
    fun serialize(models: List<GeminiModelOption>): String {
        val array = JSONArray()
        models.forEach { m ->
            if (m.id.isBlank()) return@forEach
            array.put(
                JSONObject().apply {
                    put("id", m.id)
                    put("displayName", m.displayName)
                    put("description", m.description)
                    put("tier", m.tier.name)
                },
            )
        }
        return array.toString()
    }

    fun deserialize(raw: String?): List<GeminiModelOption> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val id = obj.optString("id").trim()
                    if (id.isEmpty()) continue
                    val displayName = obj.optString("displayName").trim().ifBlank { id }
                    val description = obj.optString("description").trim()
                    val tierName = obj.optString("tier").trim()
                    val tier = GeminiModelTier.entries.firstOrNull { it.name == tierName }
                        ?: GeminiModelPolicy.classifyTier(id, displayName)
                    add(
                        GeminiModelOption(
                            id = id,
                            displayName = displayName,
                            description = description,
                            tier = tier,
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
