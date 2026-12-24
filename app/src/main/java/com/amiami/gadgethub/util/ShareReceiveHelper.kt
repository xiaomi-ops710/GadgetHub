package com.amiami.gadgethub.util

import com.amiami.gadgethub.data.DeviceCategory
import com.amiami.gadgethub.data.DeviceEntity
import com.amiami.gadgethub.data.DeviceOwnershipStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.Inet4Address
import java.net.Inet6Address
import java.net.InetAddress
import java.net.URI
import java.net.URL
import java.util.Locale

data class SharedGadgetPayload(
    val subject: String = "",
    val rawText: String = "",
    val url: String? = null,
    val suggestedQuery: String = "",
    val combinedMemo: String = "",
)

data class SharedPageMetadata(
    val title: String = "",
    val description: String = "",
    val resolvedUrl: String = "",
    val extractedSpecsText: String = "",
)

enum class SharedMetadataFetchOutcome {
    SUCCESS,
    TIMED_OUT,
    BLOCKED,
    FAILED,
    SKIPPED,
}

data class SharedMetadataFetchResult(
    val outcome: SharedMetadataFetchOutcome,
    val metadata: SharedPageMetadata? = null,
)

/**
 * Extracts gadget names and URLs from incoming Android Share Sheet (`ACTION_SEND`) payloads,
 * and safely fetches public web page metadata (`<title>`, `og:title`, `meta description`)
 * while blocking non-HTTP(S) schemes and private/local network addresses.
 */
object ShareReceiveHelper {
    private const val CONNECT_TIMEOUT_MS = 3_500
    private const val READ_TIMEOUT_MS = 4_000
    const val OVERALL_METADATA_TIMEOUT_MS = 6_000L
    private const val MAX_REDIRECTS = 3
    private const val MAX_HTML_BYTES = 384 * 1024 // 384 KB
    private const val MAX_EXTRACTED_SPECS_CHARS = 10_000
    private const val USER_AGENT = "GadgetHub-Android/2.2"

    private val URL_REGEX = Regex("""https?://[^\s<>"'`\u3000]+""", RegexOption.IGNORE_CASE)
    private val TRAILING_URL_PUNCTUATION = setOf('.', ',', ')', ']', '}', '>', '、', '。', '」', '』', '）', '】', '！', '？')
    private val REDIRECT_CODES = setOf(301, 302, 303, 307, 308)

    private val TITLE_TAG_REGEX = Regex("""<title[^>]*>(.*?)</title>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
    private val META_TAG_REGEX = Regex("""<meta\s+[^>]*>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
    private val ATTR_REGEX = Regex("""([a-zA-Z0-9:_-]+)\s*=\s*(?:"([^"]*)"|'([^']*)')""")
    private val HEADER_CHARSET_REGEX = Regex("""charset\s*=\s*["']?([a-zA-Z0-9._\-]+)""", RegexOption.IGNORE_CASE)
    private val META_CHARSET_REGEX = Regex("""<meta[^>]+charset\s*=\s*["']?([a-zA-Z0-9._\-]+)""", RegexOption.IGNORE_CASE)
    private val JSON_LD_SCRIPT_REGEX = Regex(
        """<script[^>]*type\s*=\s*["']application/ld\+json["'][^>]*>(.*?)</script>""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
    )
    private val NOISE_BLOCK_REGEX = Regex(
        """<(script|style|noscript|svg|iframe|nav|header|footer|aside)\b[^>]*>.*?</\1>""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
    )
    private val HTML_COMMENT_REGEX = Regex("""<!--.*?-->""", RegexOption.DOT_MATCHES_ALL)
    private val TABLE_ROW_REGEX = Regex("""<tr\b[^>]*>(.*?)</tr>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
    private val TABLE_CELL_REGEX = Regex("""<(?:th|td)\b[^>]*>(.*?)</(?:th|td)>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
    private val DL_BLOCK_REGEX = Regex("""<dl\b[^>]*>(.*?)</dl>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
    private val DT_DD_REGEX = Regex("""<(dt|dd)\b[^>]*>(.*?)</\1>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
    private val LI_TAG_REGEX = Regex("""<li\b[^>]*>(.*?)</li>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
    private val HTML_TAG_REGEX = Regex("""<[^>]+>""")
    private val DEC_ENTITY_REGEX = Regex("""&#(\d{1,7});""")
    private val HEX_ENTITY_REGEX = Regex("""&#[xX]([0-9a-fA-F]{1,6});""")

    private val SITE_SUFFIX_PATTERNS = listOf(
        Regex("""\s*[-|｜:：]\s*Amazon\.co\.jp.*$""", RegexOption.IGNORE_CASE),
        Regex("""^Amazon\.co\.jp\s*[:：]\s*""", RegexOption.IGNORE_CASE),
        Regex("""^Amazon\s*[:：]\s*""", RegexOption.IGNORE_CASE),
        Regex("""\s*[-|｜]\s*価格\.com.*$""", RegexOption.IGNORE_CASE),
        Regex("""^価格\.com\s*[-|｜:：]\s*""", RegexOption.IGNORE_CASE),
        Regex("""\s*[-|｜]\s*ヨドバシ\.com.*$""", RegexOption.IGNORE_CASE),
        Regex("""\s*[-|｜]\s*楽天市場.*$""", RegexOption.IGNORE_CASE),
        Regex("""\s*[-|｜]\s*Yahoo!ショッピング.*$""", RegexOption.IGNORE_CASE),
        Regex("""\s*[-|｜]\s*Apple\s*\(日本\).*$""", RegexOption.IGNORE_CASE),
        Regex("""\s*[-|｜]\s*Google\s*ストア.*$""", RegexOption.IGNORE_CASE),
        Regex("""\s*[-|｜]\s*X\s*$"""),
    )

    fun parseSharedText(subject: String?, text: String?): SharedGadgetPayload? {
        val cleanSubject = subject?.trim().orEmpty().take(300)
        val cleanText = text?.trim().orEmpty().take(2_000)
        if (cleanSubject.isBlank() && cleanText.isBlank()) return null

        val combinedForUrl = listOf(cleanText, cleanSubject).filter { it.isNotBlank() }.joinToString("\n")
        val extractedUrl = extractFirstHttpUrl(combinedForUrl)

        val candidateFromSubject = cleanCandidateTitle(cleanSubject)
        val candidateFromText = cleanCandidateTitle(stripUrls(cleanText))
        val suggestedQuery = when {
            candidateFromSubject.isNotBlank() -> candidateFromSubject
            candidateFromText.isNotBlank() -> candidateFromText
            else -> ""
        }

        val combinedMemo = buildString {
            if (cleanSubject.isNotBlank() && !cleanText.contains(cleanSubject)) {
                append(cleanSubject)
                if (cleanText.isNotBlank()) append("\n")
            }
            if (cleanText.isNotBlank()) {
                append(cleanText)
            }
        }.trim().take(1_000)

        return SharedGadgetPayload(
            subject = cleanSubject,
            rawText = cleanText,
            url = extractedUrl,
            suggestedQuery = suggestedQuery,
            combinedMemo = combinedMemo,
        )
    }

    fun extractFirstHttpUrl(text: String): String? {
        val match = URL_REGEX.find(text) ?: return null
        var candidate = match.value.trim()
        while (candidate.isNotEmpty() && candidate.last() in TRAILING_URL_PUNCTUATION) {
            candidate = candidate.dropLast(1)
        }
        return candidate.takeIf { it.startsWith("http://", ignoreCase = true) || it.startsWith("https://", ignoreCase = true) }
    }

    fun cleanCandidateTitle(raw: String): String {
        if (raw.isBlank()) return ""
        var cleaned = stripUrls(raw)
            .replace(Regex("""#[^\s#]+"""), " ")
            .replace(Regex("""[\r\n\t]+"""), " ")
            .replace(Regex("""\s{2,}"""), " ")
            .trim()
            .trim('"', '\'', '「', '」', '『', '』', '【', '】')
            .trim()

        for (pattern in SITE_SUFFIX_PATTERNS) {
            cleaned = cleaned.replace(pattern, "").trim()
        }
        return cleaned.take(120).trim()
    }

    fun refineQueryWithMetadata(
        payload: SharedGadgetPayload,
        metadata: SharedPageMetadata?,
    ): String {
        val metaTitle = cleanCandidateTitle(metadata?.title.orEmpty())
        val current = payload.suggestedQuery.trim()
        return when {
            current.isBlank() -> metaTitle
            current.length <= 4 && metaTitle.length > current.length -> metaTitle
            else -> current
        }
    }

    fun buildAiHintFromSharedPayload(
        payload: SharedGadgetPayload,
        metadata: SharedPageMetadata?,
    ): String {
        val parts = buildList {
            metadata?.title?.trim()?.takeIf { it.isNotBlank() }?.let { add("ページ名: ${it.take(100)}") }
            metadata?.description?.trim()?.takeIf { it.isNotBlank() }?.let { add("概要: ${it.take(160)}") }
            if (isEmpty()) {
                val stripped = stripUrls(payload.rawText).replace(Regex("""\s+"""), " ").trim()
                if (stripped.isNotBlank() && stripped != payload.suggestedQuery) {
                    add(stripped.take(160))
                }
            }
        }
        return parts.joinToString(" / ").take(300)
    }

    fun extractHostLabel(rawUrl: String?): String {
        val candidate = rawUrl?.trim().orEmpty()
        if (candidate.isEmpty()) return "共有テキスト"
        val host = runCatching { URI(candidate).host }.getOrNull()
            ?.trim()
            ?.removePrefix("www.")
            ?.removePrefix("m.")
        return if (!host.isNullOrBlank()) host else "共有テキスト"
    }

    fun buildManualDraftDevice(
        payload: SharedGadgetPayload,
        metadata: SharedPageMetadata?,
        ownershipStatus: DeviceOwnershipStatus = DeviceOwnershipStatus.OWNED,
    ): DeviceEntity {
        val resolvedName = refineQueryWithMetadata(payload, metadata)
            .ifBlank { payload.suggestedQuery.trim() }
        val memo = buildString {
            metadata?.title?.trim()?.takeIf { it.isNotBlank() && !payload.combinedMemo.contains(it) }?.let {
                append(it)
                if (payload.combinedMemo.isNotBlank()) append("\n")
            }
            if (payload.combinedMemo.isNotBlank()) {
                append(payload.combinedMemo)
            }
        }.trim().take(1_200)
        return DeviceEntity(
            id = 0L,
            name = resolvedName,
            category = DeviceCategory.SMARTPHONE.name,
            isOwned = ownershipStatus == DeviceOwnershipStatus.OWNED,
            ownershipStatus = ownershipStatus.name,
            freeMemo = memo,
        )
    }

    /**
     * Bounded metadata fetch that NEVER hangs beyond [timeoutMs], always returning a structured
     * [SharedMetadataFetchResult] so UI flows can cleanly fall back to shared text/URL.
     */
    suspend fun fetchPageMetadataWithTimeout(
        rawUrl: String?,
        timeoutMs: Long = OVERALL_METADATA_TIMEOUT_MS,
        fetcher: suspend (String) -> SharedPageMetadata? = ::fetchPageMetadataSafely,
    ): SharedMetadataFetchResult {
        val cleanUrl = rawUrl?.trim().orEmpty()
        if (cleanUrl.isEmpty() || !isSafePublicHttpUrl(cleanUrl)) {
            return SharedMetadataFetchResult(SharedMetadataFetchOutcome.BLOCKED, null)
        }
        val safeTimeout = timeoutMs.coerceAtLeast(100L)
        return try {
            var completedInsideTimeout = false
            var fetched: SharedPageMetadata? = null
            withTimeoutOrNull(safeTimeout) {
                fetched = fetcher(cleanUrl)
                completedInsideTimeout = true
            }
            when {
                !completedInsideTimeout -> SharedMetadataFetchResult(SharedMetadataFetchOutcome.TIMED_OUT, null)
                fetched != null -> SharedMetadataFetchResult(SharedMetadataFetchOutcome.SUCCESS, fetched)
                else -> SharedMetadataFetchResult(SharedMetadataFetchOutcome.FAILED, null)
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            SharedMetadataFetchResult(SharedMetadataFetchOutcome.FAILED, null)
        }
    }

    /**
     * Validates that [rawUrl] uses `http` or `https` and does not target localhost,
     * local domains, or private/loopback/link-local IP literals.
     */
    fun isSafePublicHttpUrl(rawUrl: String): Boolean {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty() || trimmed.length > 2_048) return false
        val uri = runCatching { URI(trimmed) }.getOrNull() ?: return false
        val scheme = uri.scheme?.lowercase(Locale.US) ?: return false
        if (scheme != "http" && scheme != "https") return false
        if (!uri.userInfo.isNullOrEmpty()) return false
        val host = uri.host?.trim()?.lowercase(Locale.US) ?: return false
        if (host.isEmpty()) return false
        if (uri.port != -1 && (uri.port !in 1..65535)) return false
        return !isBlockedHostOrLiteral(host)
    }

    fun isBlockedHostOrLiteral(rawHost: String): Boolean {
        val host = rawHost.trim().trim('[', ']').lowercase(Locale.US).trimEnd('.')
        if (host.isEmpty()) return true
        if (host == "localhost" ||
            host.endsWith(".localhost") ||
            host.endsWith(".local") ||
            host.endsWith(".internal") ||
            host.endsWith(".home.arpa") ||
            host.endsWith(".localdomain")
        ) {
            return true
        }
        // Check IPv4 / IPv6 literal directly without triggering DNS resolution
        parseIpLiteralOrNull(host)?.let { inet ->
            return isBlockedInetAddress(inet)
        }
        return false
    }

    fun isBlockedInetAddress(address: InetAddress): Boolean {
        if (address.isAnyLocalAddress ||
            address.isLoopbackAddress ||
            address.isLinkLocalAddress ||
            address.isSiteLocalAddress ||
            address.isMulticastAddress
        ) {
            return true
        }
        val bytes = address.address
        if (address is Inet4Address && bytes.size == 4) {
            return isBlockedIpv4Bytes(bytes)
        }
        if (address is Inet6Address && bytes.size == 16) {
            val b0 = bytes[0].toInt() and 0xFF
            val b1 = bytes[1].toInt() and 0xFF
            // Unique local IPv6: fc00::/7 (fc00..fdff)
            if ((b0 and 0xFE) == 0xFC) return true
            // Link-local IPv6: fe80::/10
            if (b0 == 0xFE && (b1 and 0xC0) == 0x80) return true
            // IPv4-mapped IPv6 ::ffff:a.b.c.d
            val isIpv4Mapped = (0 until 10).all { bytes[it] == 0.toByte() } &&
                bytes[10] == 0xFF.toByte() &&
                bytes[11] == 0xFF.toByte()
            if (isIpv4Mapped) {
                val ipv4 = byteArrayOf(bytes[12], bytes[13], bytes[14], bytes[15])
                if (isBlockedIpv4Bytes(ipv4)) return true
            }
        }
        return false
    }

    private fun isBlockedIpv4Bytes(bytes: ByteArray): Boolean {
        val b0 = bytes[0].toInt() and 0xFF
        val b1 = bytes[1].toInt() and 0xFF
        val b2 = bytes[2].toInt() and 0xFF
        return when {
            b0 == 0 -> true // 0.0.0.0/8
            b0 == 10 -> true // 10.0.0.0/8
            b0 == 127 -> true // 127.0.0.0/8 loopback
            b0 == 169 && b1 == 254 -> true // 169.254.0.0/16 link-local & cloud metadata
            b0 == 172 && b1 in 16..31 -> true // 172.16.0.0/12
            b0 == 192 && b1 == 168 -> true // 192.168.0.0/16
            b0 == 100 && b1 in 64..127 -> true // 100.64.0.0/10 CGNAT
            b0 == 192 && b1 == 0 && b2 == 0 -> true // 192.0.0.0/24
            b0 == 192 && b1 == 0 && b2 == 2 -> true // TEST-NET-1
            b0 == 198 && b1 in 18..19 -> true // benchmarking
            b0 >= 224 -> true // multicast / reserved
            else -> false
        }
    }

    private fun parseIpLiteralOrNull(host: String): InetAddress? {
        // IPv4 dotted decimal
        val ipv4Parts = host.split('.')
        if (ipv4Parts.size == 4 && ipv4Parts.all { part ->
                part.isNotEmpty() && part.length <= 3 && part.all { it.isDigit() }
            }
        ) {
            val nums = ipv4Parts.map { it.toIntOrNull() ?: return null }
            if (nums.all { it in 0..255 }) {
                val raw = ByteArray(4) { i -> nums[i].toByte() }
                return runCatching { InetAddress.getByAddress(raw) }.getOrNull()
            }
            return null
        }
        // IPv6 literal (contains colon)
        if (host.contains(':')) {
            return parseIpv6LiteralOrNull(host)
        }
        return null
    }

    private fun parseIpv6LiteralOrNull(raw: String): InetAddress? {
        val cleaned = raw.substringBefore('%')
        return runCatching {
            // Only call InetAddress.getByName on strictly hex/colon/dot IPv6 syntax so no DNS lookup occurs
            if (!cleaned.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' || it == ':' || it == '.' }) {
                return null
            }
            InetAddress.getByName(cleaned)
        }.getOrNull()
    }

    /**
     * Safely fetches public HTML metadata (`og:title` / `<title>` / `description`) on [Dispatchers.IO].
     * Re-validates URL scheme, host, and resolved DNS addresses before every request and redirect hop.
     */
    suspend fun fetchPageMetadataSafely(rawUrl: String): SharedPageMetadata? = withContext(Dispatchers.IO) {
        if (!isSafePublicHttpUrl(rawUrl)) return@withContext null

        var currentUrl = rawUrl.trim()
        var redirects = 0
        var activeConnection: HttpURLConnection? = null
        val cancelHandle = currentCoroutineContext()[Job]?.invokeOnCompletion { cause ->
            if (cause is CancellationException) {
                runCatching { activeConnection?.disconnect() }
            }
        }
        try {
            while (true) {
                currentCoroutineContext().ensureActive()
                if (!isSafePublicHttpUrl(currentUrl)) return@withContext null

                val urlObj = URL(currentUrl)
                val host = urlObj.host.orEmpty()
                val resolved = runCatching { InetAddress.getAllByName(host) }.getOrNull()
                if (resolved.isNullOrEmpty() || resolved.any { isBlockedInetAddress(it) }) {
                    return@withContext null
                }

                val conn = (urlObj.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = CONNECT_TIMEOUT_MS
                    readTimeout = READ_TIMEOUT_MS
                    instanceFollowRedirects = false
                    setRequestProperty("User-Agent", USER_AGENT)
                    setRequestProperty("Accept", "text/html,application/xhtml+xml;q=0.9,*/*;q=0.1")
                    setRequestProperty("Accept-Language", "ja,en-US;q=0.8,en;q=0.6")
                }
                activeConnection = conn

                val status = conn.responseCode
                if (status in REDIRECT_CODES) {
                    val location = conn.getHeaderField("Location")?.trim()
                    runCatching { conn.disconnect() }
                    activeConnection = null
                    if (location.isNullOrBlank() || redirects >= MAX_REDIRECTS) {
                        return@withContext null
                    }
                    val nextUrl = runCatching { URL(urlObj, location).toString() }.getOrNull()
                        ?: return@withContext null
                    currentUrl = nextUrl
                    redirects++
                    continue
                }

                if (status !in 200..299) return@withContext null
                val contentType = conn.contentType.orEmpty().lowercase(Locale.US)
                if (contentType.isNotBlank() &&
                    !contentType.contains("text/html") &&
                    !contentType.contains("application/xhtml")
                ) {
                    return@withContext null
                }

                val rawBytes = conn.inputStream.use { input ->
                    readBoundedBytes(input, MAX_HTML_BYTES)
                }
                val html = decodeHtmlBytes(rawBytes, conn.contentType)
                return@withContext parseHtmlMetadata(html, resolvedUrl = currentUrl)
            }
            @Suppress("UNREACHABLE_CODE")
            null
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Exception) {
            null
        } finally {
            cancelHandle?.dispose()
            runCatching { activeConnection?.disconnect() }
        }
    }

    internal fun parseHtmlMetadata(html: String, resolvedUrl: String = ""): SharedPageMetadata? {
        if (html.isBlank()) return null
        var ogTitle = ""
        var ogDesc = ""
        var metaDesc = ""

        META_TAG_REGEX.findAll(html).forEach { match ->
            val attrs = mutableMapOf<String, String>()
            ATTR_REGEX.findAll(match.value).forEach { attrMatch ->
                val key = attrMatch.groupValues[1].lowercase(Locale.US)
                val value = attrMatch.groupValues[2].ifEmpty { attrMatch.groupValues[3] }
                attrs[key] = value
            }
            val content = unescapeHtml(attrs["content"].orEmpty()).trim()
            if (content.isEmpty()) return@forEach
            val prop = attrs["property"]?.lowercase(Locale.US).orEmpty()
            val name = attrs["name"]?.lowercase(Locale.US).orEmpty()
            when {
                prop == "og:title" || name == "twitter:title" -> if (ogTitle.isBlank()) ogTitle = content
                prop == "og:description" || name == "twitter:description" -> if (ogDesc.isBlank()) ogDesc = content
                name == "description" -> if (metaDesc.isBlank()) metaDesc = content
            }
        }

        val rawTitleTag = TITLE_TAG_REGEX.find(html)?.groupValues?.getOrNull(1).orEmpty()
        val pageTitle = unescapeHtml(rawTitleTag).replace(Regex("""\s+"""), " ").trim()

        val chosenTitle = ogTitle.ifBlank { pageTitle }.take(180)
        val chosenDesc = ogDesc.ifBlank { metaDesc }.take(300)
        val extractedSpecs = extractStructuredSpecsText(html, MAX_EXTRACTED_SPECS_CHARS)
        if (chosenTitle.isBlank() && chosenDesc.isBlank() && extractedSpecs.isBlank()) return null

        return SharedPageMetadata(
            title = chosenTitle,
            description = chosenDesc,
            resolvedUrl = resolvedUrl,
            extractedSpecsText = extractedSpecs,
        )
    }

    /**
     * Decodes raw HTML bytes using Content-Type header or embedded `<meta charset>` declarations,
     * mapping Japanese legacy charsets (`Shift_JIS` -> `Windows-31J`, `EUC-JP`, `ISO-2022-JP`) safely.
     */
    fun decodeHtmlBytes(bytes: ByteArray, contentTypeHeader: String? = null): String {
        if (bytes.isEmpty()) return ""
        val headerCharset = contentTypeHeader?.let { HEADER_CHARSET_REGEX.find(it)?.groupValues?.getOrNull(1) }
        val headProbe = String(bytes, 0, minOf(bytes.size, 4096), Charsets.ISO_8859_1)
        val metaCharset = META_CHARSET_REGEX.find(headProbe)?.groupValues?.getOrNull(1)
        val rawCharsetName = (headerCharset ?: metaCharset)?.trim().orEmpty()
        val resolvedCharset = resolveJapaneseSafeCharset(rawCharsetName)
        return runCatching { String(bytes, resolvedCharset) }
            .getOrElse { String(bytes, Charsets.UTF_8) }
    }

    private fun resolveJapaneseSafeCharset(rawName: String): java.nio.charset.Charset {
        if (rawName.isBlank()) return Charsets.UTF_8
        val normalized = rawName.lowercase(Locale.US).replace("_", "-")
        val targetName = when {
            normalized == "shift-jis" || normalized == "sjis" || normalized == "x-sjis" ||
                normalized == "ms932" || normalized == "cp932" || normalized == "windows-31j" -> "Windows-31J"
            normalized == "euc-jp" || normalized == "x-euc-jp" -> "EUC-JP"
            normalized == "iso-2022-jp" -> "ISO-2022-JP"
            normalized == "utf-8" || normalized == "utf8" -> "UTF-8"
            else -> rawName
        }
        return runCatching { java.nio.charset.Charset.forName(targetName) }
            .getOrElse { Charsets.UTF_8 }
    }

    /**
     * Extracts structured product specifications from raw HTML (JSON-LD Product, `<table>` spec rows,
     * `<dl>` key-value definitions, informative `<li>` spec bullets, and cleaned body text) up to [maxChars].
     */
    fun extractStructuredSpecsText(html: String, maxChars: Int = MAX_EXTRACTED_SPECS_CHARS): String {
        if (html.isBlank() || maxChars <= 0) return ""
        val sections = mutableListOf<String>()
        val seenLines = LinkedHashSet<String>()

        fun addUniqueLine(target: MutableList<String>, rawLine: String) {
            val cleaned = rawLine.replace(Regex("""\s+"""), " ").trim()
            if (cleaned.length < 3 || cleaned.length > 320) return
            if (seenLines.add(cleaned)) {
                target += cleaned
            }
        }

        // 1. JSON-LD Product / additionalProperty extraction
        val jsonLdLines = mutableListOf<String>()
        JSON_LD_SCRIPT_REGEX.findAll(html).forEach { match ->
            val rawJson = match.groupValues[1].trim()
            if (rawJson.isNotEmpty()) {
                extractJsonLdProductLines(rawJson, jsonLdLines, ::addUniqueLine)
            }
        }
        if (jsonLdLines.isNotEmpty()) {
            sections += "[構造化データ]\n" + jsonLdLines.take(60).joinToString("\n")
        }

        // Strip scripts/styles/navigation/comments before DOM-like table/dl/li parsing
        val cleanedHtml = HTML_COMMENT_REGEX.replace(NOISE_BLOCK_REGEX.replace(html, " "), " ")

        // 2. HTML <table> key-value specification rows
        val tableLines = mutableListOf<String>()
        TABLE_ROW_REGEX.findAll(cleanedHtml).forEach { rowMatch ->
            val cells = TABLE_CELL_REGEX.findAll(rowMatch.groupValues[1])
                .map { stripTagsAndUnescape(it.groupValues[1]) }
                .filter { it.isNotBlank() }
                .toList()
            if (cells.size >= 2) {
                val key = cells[0].take(60)
                val value = cells.drop(1).joinToString(" / ").take(240)
                if (key.isNotBlank() && value.isNotBlank()) {
                    addUniqueLine(tableLines, "$key: $value")
                }
            }
        }
        if (tableLines.isNotEmpty()) {
            sections += "[仕様表]\n" + tableLines.take(120).joinToString("\n")
        }

        // 3. HTML <dl> (<dt>/<dd>) definition lists
        val dlLines = mutableListOf<String>()
        DL_BLOCK_REGEX.findAll(cleanedHtml).forEach { dlMatch ->
            var currentKey = ""
            DT_DD_REGEX.findAll(dlMatch.groupValues[1]).forEach { item ->
                val tag = item.groupValues[1].lowercase(Locale.US)
                val text = stripTagsAndUnescape(item.groupValues[2])
                if (tag == "dt") {
                    currentKey = text.take(60)
                } else if (tag == "dd" && text.isNotBlank()) {
                    if (currentKey.isNotBlank()) {
                        addUniqueLine(dlLines, "$currentKey: ${text.take(240)}")
                    } else {
                        addUniqueLine(dlLines, text.take(240))
                    }
                }
            }
        }
        if (dlLines.isNotEmpty()) {
            sections += "[スペック一覧]\n" + dlLines.take(80).joinToString("\n")
        }

        // 4. Informative <li> spec items
        val liLines = mutableListOf<String>()
        LI_TAG_REGEX.findAll(cleanedHtml).forEach { liMatch ->
            val text = stripTagsAndUnescape(liMatch.groupValues[1])
            if (text.length in 6..220 &&
                (text.contains(":") || text.contains("：") || text.contains("GB") ||
                    text.contains("mAh") || text.contains("Hz") || text.contains("mm") ||
                    text.contains("g") || text.contains("インチ") || text.contains("型") ||
                    text.contains("対応") || text.contains("Bluetooth") || text.contains("CPU") ||
                    text.contains("GPU") || text.contains("OLED") || text.contains("IP"))
            ) {
                addUniqueLine(liLines, "- $text")
            }
        }
        if (liLines.isNotEmpty()) {
            sections += "[主な特徴・箇条書き]\n" + liLines.take(50).joinToString("\n")
        }

        // 5. Fallback cleaned body excerpt if structured sections are sparse
        val currentJoined = sections.joinToString("\n\n")
        if (currentJoined.length < 1_500) {
            val bodyPlain = stripTagsAndUnescape(cleanedHtml)
            if (bodyPlain.length >= 20) {
                val remaining = (maxChars - currentJoined.length - 24).coerceAtLeast(0)
                if (remaining > 80) {
                    sections += "[ページ本文抜粋]\n" + bodyPlain.take(remaining)
                }
            }
        }

        return sections.joinToString("\n\n").trim().take(maxChars)
    }

    private fun extractJsonLdProductLines(
        rawJson: String,
        out: MutableList<String>,
        addLine: (MutableList<String>, String) -> Unit,
    ) {
        runCatching {
            val trimmed = rawJson.trim()
            val roots = mutableListOf<org.json.JSONObject>()
            if (trimmed.startsWith("[")) {
                val arr = org.json.JSONArray(trimmed)
                for (i in 0 until arr.length()) {
                    arr.optJSONObject(i)?.let { roots += it }
                }
            } else if (trimmed.startsWith("{")) {
                val obj = org.json.JSONObject(trimmed)
                val graph = obj.optJSONArray("@graph")
                if (graph != null) {
                    for (i in 0 until graph.length()) {
                        graph.optJSONObject(i)?.let { roots += it }
                    }
                } else {
                    roots += obj
                }
            }
            for (obj in roots) {
                val typeStr = obj.opt("@type")?.toString().orEmpty()
                if (!typeStr.contains("Product", ignoreCase = true) && !obj.has("additionalProperty")) continue
                obj.optString("name").trim().takeIf { it.isNotBlank() }?.let { addLine(out, "製品名: $it") }
                val brand = obj.opt("brand")
                val brandName = when (brand) {
                    is org.json.JSONObject -> brand.optString("name").trim()
                    is String -> brand.trim()
                    else -> ""
                }
                if (brandName.isNotBlank()) addLine(out, "メーカー: $brandName")
                obj.optString("sku").trim().takeIf { it.isNotBlank() }?.let { addLine(out, "型番/SKU: $it") }
                obj.optString("mpn").trim().takeIf { it.isNotBlank() }?.let { addLine(out, "MPN: $it") }
                obj.optString("color").trim().takeIf { it.isNotBlank() }?.let { addLine(out, "カラー: $it") }
                obj.optString("description").trim().takeIf { it.isNotBlank() }?.let {
                    addLine(out, "説明: ${unescapeHtml(it).take(260)}")
                }
                val offers = obj.opt("offers")
                val offerObj = when (offers) {
                    is org.json.JSONObject -> offers
                    is org.json.JSONArray -> offers.optJSONObject(0)
                    else -> null
                }
                val price = offerObj?.opt("price")?.toString()?.trim().orEmpty()
                val currency = offerObj?.optString("priceCurrency")?.trim().orEmpty()
                if (price.isNotBlank()) {
                    addLine(out, "参考価格: $price ${currency.ifBlank { "JPY" }}".trim())
                }
                val props = obj.optJSONArray("additionalProperty")
                if (props != null) {
                    for (i in 0 until props.length()) {
                        val prop = props.optJSONObject(i) ?: continue
                        val k = prop.optString("name").trim()
                        val v = prop.opt("value")?.toString()?.trim().orEmpty()
                        if (k.isNotBlank() && v.isNotBlank()) {
                            addLine(out, "$k: $v")
                        }
                    }
                }
            }
        }
    }

    private fun stripTagsAndUnescape(htmlFragment: String): String {
        val noTags = HTML_TAG_REGEX.replace(htmlFragment, " ")
        return unescapeHtml(noTags).replace(Regex("""\s+"""), " ").trim()
    }

    private fun stripUrls(input: String): String =
        URL_REGEX.replace(input, " ")

    private fun readBoundedBytes(input: java.io.InputStream, maxBytes: Int): ByteArray {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(4096)
        var total = 0
        while (total < maxBytes) {
            val toRead = minOf(buffer.size, maxBytes - total)
            val read = input.read(buffer, 0, toRead)
            if (read <= 0) break
            out.write(buffer, 0, read)
            total += read
        }
        return out.toByteArray()
    }

    internal fun unescapeHtml(text: String): String {
        if (text.isEmpty() || !text.contains('&')) return text
        var out = text
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
            .replace("&nbsp;", " ")
        out = DEC_ENTITY_REGEX.replace(out) { m ->
            val cp = m.groupValues[1].toIntOrNull()
            if (cp != null && Character.isValidCodePoint(cp)) String(Character.toChars(cp)) else m.value
        }
        out = HEX_ENTITY_REGEX.replace(out) { m ->
            val cp = m.groupValues[1].toIntOrNull(16)
            if (cp != null && Character.isValidCodePoint(cp)) String(Character.toChars(cp)) else m.value
        }
        return out
    }
}
