package com.amiami.gadgethub.util

import com.amiami.gadgethub.data.NewsArticleEntity
import com.amiami.gadgethub.data.NewsCategories

object NewsSearchFilter {
    private val whitespaceRegex = Regex("[\\s　]+")

    fun cleanSourceName(raw: String): String =
        raw.replace("（サンプル）", "").trim()

    fun distinctSources(articles: List<NewsArticleEntity>): List<String> =
        articles
            .map { cleanSourceName(it.sourceName) }
            .filter { it.isNotEmpty() }
            .distinct()

    fun excludeNgWords(
        articles: List<NewsArticleEntity>,
        ngWords: List<String>,
    ): List<NewsArticleEntity> {
        val normalizedNg = ngWords
            .map { it.trim().lowercase() }
            .filter { it.isNotEmpty() }
        if (normalizedNg.isEmpty()) return articles
        return articles.filter { article ->
            val titleLower = article.title.lowercase()
            val summaryLower = article.summary.lowercase()
            normalizedNg.none { word ->
                titleLower.contains(word) || summaryLower.contains(word)
            }
        }
    }

    /**
     * Formats an ISO/slash date string like "2026-12-20T09:15:00Z" into compact "MM/dd" ("12/20")
     * so source names in the news metadata line don't get truncated.
     */
    fun formatShortMonthDay(publishedAt: String): String {
        val normalized = publishedAt.trim().take(10).replace("-", "/")
        val parts = normalized.split("/")
        return if (parts.size >= 3 && parts[1].length in 1..2 && parts[2].length in 1..2) {
            "${parts[1].padStart(2, '0')}/${parts[2].padStart(2, '0')}"
        } else {
            normalized
        }
    }

    /**
     * Filters cached/fetched news articles by category, optional source name,
     * NG words, and case-insensitive space-separated AND keywords across title, summary, sourceName, and category.
     */
    fun filterArticles(
        articles: List<NewsArticleEntity>,
        query: String = "",
        category: String = NewsCategories.ALL,
        sourceName: String? = null,
        ngWords: List<String> = emptyList(),
    ): List<NewsArticleEntity> {
        val tokens = query
            .trim()
            .lowercase()
            .split(whitespaceRegex)
            .filter { it.isNotEmpty() }

        val afterNg = excludeNgWords(articles, ngWords)

        return afterNg.filter { article ->
            val matchesCategory = category == NewsCategories.ALL || article.category == category
            if (!matchesCategory) return@filter false

            val cleanedSource = cleanSourceName(article.sourceName)
            val matchesSource = sourceName.isNullOrBlank() || cleanedSource == sourceName
            if (!matchesSource) return@filter false

            if (tokens.isEmpty()) return@filter true

            val haystack = buildString {
                append(article.title)
                append(' ')
                append(article.summary)
                append(' ')
                append(cleanedSource)
                append(' ')
                append(article.category)
            }.lowercase()

            tokens.all { token -> haystack.contains(token) }
        }
    }
}
