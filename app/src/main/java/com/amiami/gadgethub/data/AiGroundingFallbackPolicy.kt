package com.amiami.gadgethub.data

/**
 * Unified policy for Gemini Google Search grounding (`tools: [{ "google_search": {} }]`)
 * fallback behavior across Spec Fetch, Editor Auto-Fill, Compare, Share Import, and AI Chat.
 *
 * Guarantees:
 * - When a grounded call fails with HTTP 429 / RESOURCE_EXHAUSTED / 400 / 403 (quota or unsupported),
 *   we drop grounding ONCE and retry plain generation without `google_search`.
 * - If the primary model also fails and we fall back to `3.5 Flash-Lite`, we NEVER re-enable
 *   grounding after grounding has already failed (avoiding redundant 429 loops).
 * - Whenever grounding was dropped, callers must keep `groundingSources` empty and show an honest notice.
 */
object AiGroundingFallbackPolicy {
    const val GROUNDING_FALLBACK_NOTICE =
        "Web検索の上限（または非対応）のため、検索なしで取得しました。最新価格・発売情報など目安値はご確認ください"

    const val DUPLICATE_TAP_COOLDOWN_MS = 700L

    fun shouldFallbackWithoutGrounding(
        usedGrounding: Boolean,
        httpStatusCode: Int?,
        errorBody: String = "",
    ): Boolean {
        if (!usedGrounding) return false
        if (httpStatusCode == 429 || httpStatusCode == 400) return true
        val upper = errorBody.uppercase()
        if (httpStatusCode == 403 && (
                upper.contains("GROUNDING") ||
                    upper.contains("GOOGLE_SEARCH") ||
                    upper.contains("SEARCH") ||
                    upper.contains("TOOL")
                )
        ) {
            return true
        }
        return upper.contains("RESOURCE_EXHAUSTED") ||
            upper.contains("GOOGLE_SEARCH") ||
            upper.contains("GROUNDING")
    }

    fun allowGroundingOnModelFallback(
        initialGroundingRequested: Boolean,
        groundingAlreadyFailed: Boolean,
    ): Boolean = initialGroundingRequested && !groundingAlreadyFailed

    fun composeFallbackNotice(
        groundingDropped: Boolean,
        switchedToFlashLite: Boolean,
        fallbackModelId: String,
    ): String? = when {
        groundingDropped && switchedToFlashLite ->
            "${GeminiModelPolicy.formatFallbackNotice(fallbackModelId)}・検索上限のため検索なしで取得"
        groundingDropped -> GROUNDING_FALLBACK_NOTICE
        switchedToFlashLite -> GeminiModelPolicy.formatFallbackNotice(fallbackModelId)
        else -> null
    }

    fun isWithinDuplicateCooldown(
        lastQueryKey: String,
        newQueryKey: String,
        lastRequestElapsedMs: Long,
        nowElapsedMs: Long,
        cooldownMs: Long = DUPLICATE_TAP_COOLDOWN_MS,
    ): Boolean {
        if (lastQueryKey.isBlank() || lastQueryKey != newQueryKey) return false
        val delta = nowElapsedMs - lastRequestElapsedMs
        return delta in 0L until cooldownMs
    }
}
