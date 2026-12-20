package com.amiami.gadgethub.data

import android.util.Xml
import com.amiami.gadgethub.util.ExternalUrlGuard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayOutputStream
import java.io.StringReader
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.URI
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class RssRefreshResult(
    val articles: List<NewsArticleEntity>,
    val succeededFeeds: Int,
    val failedFeeds: Int,
    val errorSummary: String? = null,
)

/**
 * Real RSS 1.0 (RDF) / RSS 2.0 / Atom news fetcher with 2-stage image extraction
 * (feed media/enclosure/img tag -> OGP/Twitter Card HTML meta completion).
 */
object RssNewsRepository {
    private const val USER_AGENT = "MyGadgetHubAndroid/5.0 (RSS Reader; Android)"
    private const val FEED_CONNECT_TIMEOUT_MS = 8_000
    private const val FEED_READ_TIMEOUT_MS = 10_000
    private const val OGP_CONNECT_TIMEOUT_MS = 4_000
    private const val OGP_READ_TIMEOUT_MS = 4_500
    private const val MAX_FEED_BYTES = 2 * 1024 * 1024 // 2 MB
    private const val MAX_OGP_HTML_BYTES = 64 * 1024 // 64 KB (head section is near start)
    private const val MAX_ITEMS_PER_FEED = 18
    private const val MAX_TOTAL_ARTICLES = 40
    private const val MAX_OGP_CONCURRENCY = 4
    private const val MAX_OGP_ARTICLES = 14

    private val IMG_TAG_REGEX = Regex(
        """<img\b[^>]*?\bsrc\s*=\s*["']([^"']+)["']""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
    )
    private val META_TAG_REGEX = Regex(
        """<meta\b[^>]*>""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
    )
    private val ATTR_REGEX = Regex(
        """([a-zA-Z0-9_:-]+)\s*=\s*(?:"([^"]*)"|'([^']*)')""",
    )
    private val HTML_TAG_REGEX = Regex("""<[^>]+>""")
    private val WHITESPACE_REGEX = Regex("""\s+""")

    suspend fun fetchFeeds(feeds: List<RssFeedSource>): RssRefreshResult = withContext(Dispatchers.IO) {
        val activeFeeds = feeds.filter { it.enabled && it.url.isNotBlank() }
        if (activeFeeds.isEmpty()) {
            return@withContext RssRefreshResult(
                articles = emptyList(),
                succeededFeeds = 0,
                failedFeeds = 0,
                errorSummary = "有効なRSSソースがありません。設定からソースをONにしてください。",
            )
        }

        var succeeded = 0
        var failed = 0
        val collected = mutableListOf<NewsArticleEntity>()

        val perFeedResults = coroutineScope {
            activeFeeds.map { feed ->
                async {
                    runCatching {
                        val xml = fetchTextWithSafeguards(
                            rawUrl = feed.url,
                            connectTimeoutMs = FEED_CONNECT_TIMEOUT_MS,
                            readTimeoutMs = FEED_READ_TIMEOUT_MS,
                            maxBytes = MAX_FEED_BYTES,
                        )
                        parseRssXml(
                            xml = xml,
                            fallbackSourceName = feed.name,
                            baseUrl = feed.url,
                        ).take(MAX_ITEMS_PER_FEED)
                    }
                }
            }.awaitAll()
        }

        perFeedResults.forEach { result ->
            result.onSuccess { list ->
                succeeded++
                collected += list
            }.onFailure {
                failed++
            }
        }

        val deduped = collected
            .distinctBy { it.sourceUrl.ifBlank { it.title } }
            .sortedByDescending { it.publishedAt }
            .take(MAX_TOTAL_ARTICLES)

        val errorMsg = when {
            succeeded == 0 -> "ニュースを取得できませんでした（オフラインまたは通信制限中）"
            failed > 0 -> "一部のRSSソース（${failed}件）の取得に失敗しました"
            else -> null
        }

        RssRefreshResult(
            articles = deduped,
            succeededFeeds = succeeded,
            failedFeeds = failed,
            errorSummary = errorMsg,
        )
    }

    /**
     * Stage 2 image completion: fetches OGP / Twitter card image URLs concurrently
     * for articles that did not include an image inside the RSS XML.
     */
    suspend fun enrichMissingOgpImages(
        articles: List<NewsArticleEntity>,
        onImageResolved: suspend (sourceUrl: String, imageUrl: String) -> Unit,
    ) = withContext(Dispatchers.IO) {
        val targets = articles
            .filter { it.imageUrl.isBlank() && it.sourceUrl.startsWith("http", ignoreCase = true) }
            .take(MAX_OGP_ARTICLES)
        if (targets.isEmpty()) return@withContext

        val semaphore = Semaphore(MAX_OGP_CONCURRENCY)
        coroutineScope {
            targets.map { article ->
                async {
                    semaphore.withPermit {
                        runCatching {
                            val html = fetchTextWithSafeguards(
                                rawUrl = article.sourceUrl,
                                connectTimeoutMs = OGP_CONNECT_TIMEOUT_MS,
                                readTimeoutMs = OGP_READ_TIMEOUT_MS,
                                maxBytes = MAX_OGP_HTML_BYTES,
                            )
                            val ogUrl = extractOgImageUrl(html, article.sourceUrl)
                            if (ogUrl.isNotBlank()) {
                                onImageResolved(article.sourceUrl, ogUrl)
                            }
                        }
                    }
                }
            }.awaitAll()
        }
    }

    /**
     * Parses RSS 1.0 (RDF), RSS 2.0, and Atom XML into normalized `NewsArticleEntity` items.
     */
    fun parseRssXml(
        xml: String,
        fallbackSourceName: String,
        baseUrl: String = "",
    ): List<NewsArticleEntity> {
        if (xml.isBlank()) return emptyList()
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, true)
        runCatching { parser.setFeature("http://xmlpull.org/v1/doc/features.html#process-docdecl", false) }
        parser.setInput(StringReader(xml.trimStart('\uFEFF', ' ', '\n', '\r', '\t')))

        val articles = mutableListOf<NewsArticleEntity>()
        var channelTitle = fallbackSourceName.trim()
        var inItem = false
        var isAtomEntry = false

        var title = ""
        var link = ""
        var summary = ""
        var contentEncoded = ""
        var pubDate = ""
        var imageUrl = ""

        fun resetItem() {
            title = ""
            link = ""
            summary = ""
            contentEncoded = ""
            pubDate = ""
            imageUrl = ""
        }

        fun finalizeItem() {
            val cleanTitle = cleanPlainText(title)
            if (cleanTitle.isBlank()) return
            val rawBody = summary.ifBlank { contentEncoded }
            val resolvedImage = imageUrl.ifBlank {
                extractImgSrcFromHtml(rawBody, link.ifBlank { baseUrl })
            }.ifBlank {
                extractImgSrcFromHtml(contentEncoded, link.ifBlank { baseUrl })
            }
            val cleanSummary = cleanPlainText(rawBody).take(220)
            val resolvedLink = resolveHttpUrl(link, baseUrl)
            val sourceName = channelTitle.ifBlank { fallbackSourceName }.ifBlank { "RSS" }
            val normalizedDate = normalizePublishedDate(pubDate)

            articles += NewsArticleEntity(
                title = cleanTitle,
                summary = cleanSummary.ifBlank { cleanTitle },
                category = categorizeArticle(cleanTitle, cleanSummary, sourceName),
                sourceName = sourceName,
                sourceUrl = resolvedLink,
                sourceType = NewsSourceType.RSS_FEED.name,
                publishedAt = normalizedDate,
                imageUrl = resolvedImage,
            )
        }

        runCatching {
            var eventType = parser.eventType
            while (eventType != XmlPullParser.END_DOCUMENT) {
                when (eventType) {
                    XmlPullParser.START_TAG -> {
                        val localName = parser.name?.lowercase().orEmpty()
                        val namespace = parser.namespace?.lowercase().orEmpty()

                        when {
                            localName == "item" -> {
                                inItem = true
                                isAtomEntry = false
                                resetItem()
                            }

                            localName == "entry" -> {
                                inItem = true
                                isAtomEntry = true
                                resetItem()
                            }

                            !inItem && localName == "title" -> {
                                val feedTitle = safeNextText(parser)
                                if (channelTitle.isBlank() && feedTitle.isNotBlank()) {
                                    channelTitle = cleanPlainText(feedTitle)
                                }
                            }

                            inItem -> {
                                when {
                                    localName == "title" -> {
                                        if (title.isBlank()) title = safeNextText(parser)
                                    }

                                    localName == "link" -> {
                                        if (isAtomEntry) {
                                            val rel = parser.getAttributeValue(null, "rel")?.lowercase()
                                            val href = parser.getAttributeValue(null, "href").orEmpty()
                                            val type = parser.getAttributeValue(null, "type")?.lowercase().orEmpty()
                                            if (rel == "enclosure" && type.startsWith("image/") && imageUrl.isBlank()) {
                                                imageUrl = resolveHttpUrl(href, baseUrl)
                                            } else if (href.isNotBlank() && (rel.isNullOrBlank() || rel == "alternate") && link.isBlank()) {
                                                link = href
                                            }
                                        } else {
                                            val textLink = safeNextText(parser)
                                            if (textLink.isNotBlank() && link.isBlank()) {
                                                link = textLink
                                            }
                                        }
                                    }

                                    localName == "description" || localName == "summary" -> {
                                        val value = safeNextText(parser)
                                        if (value.isNotBlank() && summary.isBlank()) {
                                            summary = value
                                        }
                                    }

                                    localName == "encoded" || localName == "content" -> {
                                        if (namespace.contains("media") || localName == "content" && parser.getAttributeValue(null, "url") != null) {
                                            val mediaUrl = parser.getAttributeValue(null, "url").orEmpty()
                                            val mediaType = parser.getAttributeValue(null, "type")?.lowercase().orEmpty()
                                            val medium = parser.getAttributeValue(null, "medium")?.lowercase().orEmpty()
                                            if (imageUrl.isBlank() && mediaUrl.isNotBlank() &&
                                                (mediaType.startsWith("image/") || medium == "image" || looksLikeImageUrl(mediaUrl))
                                            ) {
                                                imageUrl = resolveHttpUrl(mediaUrl, baseUrl)
                                            }
                                        } else {
                                            val value = safeNextText(parser)
                                            if (value.isNotBlank()) {
                                                contentEncoded = value
                                            }
                                        }
                                    }

                                    localName == "thumbnail" -> {
                                        val thumbUrl = parser.getAttributeValue(null, "url").orEmpty()
                                        if (imageUrl.isBlank() && thumbUrl.isNotBlank()) {
                                            imageUrl = resolveHttpUrl(thumbUrl, baseUrl)
                                        }
                                    }

                                    localName == "enclosure" -> {
                                        val encUrl = parser.getAttributeValue(null, "url").orEmpty()
                                        val encType = parser.getAttributeValue(null, "type")?.lowercase().orEmpty()
                                        if (imageUrl.isBlank() && encUrl.isNotBlank() &&
                                            (encType.startsWith("image/") || looksLikeImageUrl(encUrl))
                                        ) {
                                            imageUrl = resolveHttpUrl(encUrl, baseUrl)
                                        }
                                    }

                                    localName == "pubdate" || localName == "date" || localName == "published" || localName == "updated" -> {
                                        val value = safeNextText(parser)
                                        if (value.isNotBlank() && pubDate.isBlank()) {
                                            pubDate = value
                                        }
                                    }
                                }
                            }
                        }
                    }

                    XmlPullParser.END_TAG -> {
                        val localName = parser.name?.lowercase().orEmpty()
                        if (inItem && (localName == "item" || localName == "entry")) {
                            finalizeItem()
                            inItem = false
                        }
                    }
                }
                eventType = parser.next()
            }
        }

        return articles
    }

    /**
     * Extracts `og:image` or `twitter:image` URL from article HTML head markup.
     */
    fun extractOgImageUrl(html: String, baseUrl: String): String {
        if (html.isBlank()) return ""
        var twitterFallback = ""
        for (match in META_TAG_REGEX.findAll(html)) {
            val tag = match.value
            val attrs = mutableMapOf<String, String>()
            for (attr in ATTR_REGEX.findAll(tag)) {
                val key = attr.groupValues[1].lowercase()
                val value = attr.groupValues[2].ifEmpty { attr.groupValues[3] }.trim()
                attrs[key] = value
            }
            val prop = (attrs["property"] ?: attrs["name"] ?: "").lowercase()
            val content = decodeBasicEntities(attrs["content"].orEmpty())
            if (content.isBlank()) continue
            when (prop) {
                "og:image", "og:image:secure_url" -> {
                    val resolved = resolveHttpUrl(content, baseUrl)
                    if (resolved.isNotBlank()) return resolved
                }

                "twitter:image", "twitter:image:src" -> {
                    if (twitterFallback.isBlank()) {
                        twitterFallback = resolveHttpUrl(content, baseUrl)
                    }
                }
            }
        }
        return twitterFallback
    }

    /**
     * Auto-categorizes gadget news titles into the app's existing filter categories.
     */
    fun categorizeArticle(title: String, summary: String, sourceName: String): String {
        val text = "$title $summary $sourceName".lowercase()
        return when {
            listOf("カスタムrom", "custom rom", "lineageos", "crdroid", "magisk", "kernelsu", "root", "bootloader", "twrp")
                .any { it in text } -> "カスタムROM"

            listOf("xiaomi", "redmi", "poco", "hyperos", "シャオミ")
                .any { it in text } -> "Xiaomi"

            listOf("iphone", "ipad", "ios", "ipados", "apple", "airpods", "macbook", "アップル")
                .any { it in text } -> "iOS"

            listOf("発表", "発売", "新機種", "新型", "予約開始", "登場", "レビュー", "フラッグシップ")
                .any { it in text } -> "新機種"

            listOf("android", "pixel", "galaxy", "xperia", "aquos", "oppo", "nothing", "snapdragon", "dimensity", "google", "アンドロイド")
                .any { it in text } -> "Android"

            else -> "その他"
        }
    }

    private fun extractImgSrcFromHtml(html: String, baseUrl: String): String {
        if (html.isBlank()) return ""
        val match = IMG_TAG_REGEX.find(html) ?: return ""
        val raw = decodeBasicEntities(match.groupValues[1].trim())
        // Ignore common 1x1 tracking pixels / feedburner beacons
        if (raw.contains("feedburner", ignoreCase = true) || raw.contains("pixel", ignoreCase = true) && raw.endsWith(".gif")) {
            return ""
        }
        return resolveHttpUrl(raw, baseUrl)
    }

    private fun looksLikeImageUrl(url: String): Boolean {
        val lower = url.substringBefore('?').lowercase()
        return lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".png") || lower.endsWith(".webp")
    }

    private fun resolveHttpUrl(rawUrl: String, baseUrl: String): String {
        val trimmed = rawUrl.trim()
        if (trimmed.isBlank()) return ""
        val candidate = runCatching {
            when {
                trimmed.startsWith("http://", ignoreCase = true) ||
                    trimmed.startsWith("https://", ignoreCase = true) -> trimmed
                trimmed.startsWith("//") -> "https:$trimmed"
                baseUrl.isNotBlank() -> URI(baseUrl).resolve(trimmed).toASCIIString()
                else -> ""
            }
        }.getOrDefault("")
        return if (ExternalUrlGuard.validatePublicHttpUrl(candidate).isSuccess) {
            candidate
        } else {
            ""
        }
    }

    private fun cleanPlainText(raw: String): String {
        if (raw.isBlank()) return ""
        val noTags = HTML_TAG_REGEX.replace(raw, " ")
        return WHITESPACE_REGEX.replace(decodeBasicEntities(noTags), " ").trim()
    }

    private fun decodeBasicEntities(text: String): String = text
        .replace("&amp;", "&")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace("&apos;", "'")
        .replace("&nbsp;", " ")

    private fun safeNextText(parser: XmlPullParser): String = runCatching {
        if (parser.next() == XmlPullParser.TEXT) {
            parser.text.orEmpty()
        } else {
            ""
        }
    }.getOrDefault("")

    private fun normalizePublishedDate(raw: String): String {
        val trimmed = raw.trim()
        val outputFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("Asia/Tokyo")
        }
        if (trimmed.isBlank()) return outputFormat.format(Date())

        val candidatePatterns = listOf(
            "EEE, dd MMM yyyy HH:mm:ss Z",
            "EEE, dd MMM yyyy HH:mm:ss zzz",
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
            "yyyy-MM-dd'T'HH:mm:ssZ",
            "yyyy-MM-dd HH:mm:ss",
            "yyyy-MM-dd",
        )
        for (pattern in candidatePatterns) {
            val parsed = runCatching {
                SimpleDateFormat(pattern, Locale.US).apply { isLenient = true }.parse(trimmed)
            }.getOrNull()
            if (parsed != null) {
                return outputFormat.format(parsed)
            }
        }
        return trimmed.take(16).replace('T', ' ')
    }

    private fun fetchTextWithSafeguards(
        rawUrl: String,
        connectTimeoutMs: Int,
        readTimeoutMs: Int,
        maxBytes: Int,
    ): String {
        var currentUrl = ExternalUrlGuard.validatePublicHttpUrl(rawUrl).getOrThrow()
        var redirects = 0

        while (true) {
            val addresses = InetAddress.getAllByName(currentUrl.host)
            for (addr in addresses) {
                if (addr.isAnyLocalAddress || addr.isLoopbackAddress || addr.isLinkLocalAddress || addr.isSiteLocalAddress) {
                    throw IllegalArgumentException("プライベートネットワーク上のURLには接続できません")
                }
            }

            val conn = (currentUrl.openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                requestMethod = "GET"
                connectTimeout = connectTimeoutMs
                readTimeout = readTimeoutMs
                setRequestProperty("User-Agent", USER_AGENT)
                setRequestProperty("Accept", "application/rss+xml, application/atom+xml, application/xml, text/xml, text/html;q=0.8, */*;q=0.5")
            }

            try {
                val status = conn.responseCode
                if (status in 300..399) {
                    val loc = conn.getHeaderField("Location") ?: error("リダイレクト先がありません")
                    if (++redirects > 4) error("リダイレクトが多すぎます")
                    val resolved = currentUrl.toURI().resolve(loc).toASCIIString()
                    currentUrl = ExternalUrlGuard.validatePublicHttpUrl(resolved).getOrThrow()
                    continue
                }
                if (status !in 200..299) {
                    error("HTTP $status")
                }

                val contentType = conn.contentType.orEmpty()
                val charsetName = extractCharset(contentType) ?: "UTF-8"
                val buffer = ByteArray(8 * 1024)
                val out = ByteArrayOutputStream()
                var total = 0
                conn.inputStream.use { input ->
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        val allowed = (maxBytes - total).coerceAtMost(read)
                        if (allowed > 0) {
                            out.write(buffer, 0, allowed)
                            total += allowed
                        }
                        if (total >= maxBytes) break
                    }
                }
                val bytes = out.toByteArray()
                val charset = runCatching { java.nio.charset.Charset.forName(charsetName) }
                    .getOrDefault(Charsets.UTF_8)
                return String(bytes, charset)
            } finally {
                conn.disconnect()
            }
        }
    }

    private fun extractCharset(contentType: String): String? {
        val idx = contentType.indexOf("charset=", ignoreCase = true)
        if (idx == -1) return null
        return contentType.substring(idx + 8).substringBefore(';').trim().trim('"')
    }
}
