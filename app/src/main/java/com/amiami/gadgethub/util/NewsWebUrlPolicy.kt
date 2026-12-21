package com.amiami.gadgethub.util

import java.net.URI
import java.util.Locale

enum class NewsWebUrlAction {
    LOAD_IN_WEBVIEW,
    OPEN_EXTERNAL_APP,
    BLOCK,
}

/**
 * Pure URL classification policy for the in-app News WebView.
 * - Only public `http`/`https` URLs are allowed to load inside WebView.
 * - `mailto:` and `tel:` are delegated safely to external apps.
 * - `javascript:`, `file:`, `content:`, `data:`, `intent:`, local/private hosts,
 *   and malformed URLs are strictly blocked.
 */
object NewsWebUrlPolicy {

    fun classify(rawUrl: String?): NewsWebUrlAction {
        val trimmed = rawUrl?.trim().orEmpty()
        if (trimmed.isEmpty()) return NewsWebUrlAction.BLOCK
        if (trimmed.any { it.isISOControl() || it.isWhitespace() }) return NewsWebUrlAction.BLOCK

        val colonIndex = trimmed.indexOf(':')
        if (colonIndex <= 0) return NewsWebUrlAction.BLOCK
        val scheme = trimmed.substring(0, colonIndex).lowercase(Locale.ROOT)

        return when (scheme) {
            "http", "https" -> {
                if (ExternalUrlGuard.validatePublicHttpUrl(trimmed).isSuccess) {
                    NewsWebUrlAction.LOAD_IN_WEBVIEW
                } else {
                    NewsWebUrlAction.BLOCK
                }
            }
            "mailto", "tel" -> {
                val remainder = trimmed.substring(colonIndex + 1).trim()
                if (remainder.isNotEmpty()) NewsWebUrlAction.OPEN_EXTERNAL_APP else NewsWebUrlAction.BLOCK
            }
            else -> NewsWebUrlAction.BLOCK
        }
    }

    fun extractHostLabel(rawUrl: String?): String {
        val trimmed = rawUrl?.trim().orEmpty()
        if (trimmed.isEmpty()) return ""
        return runCatching {
            val host = URI(trimmed).host.orEmpty()
            host.removePrefix("www.")
        }.getOrDefault("")
    }
}
