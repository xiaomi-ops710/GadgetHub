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
    private const val MAX_HTML_BYTES = 128 * 1024 // 128 KB
    private const val USER_AGENT = "GadgetHub-Android/2.2"

    private val URL_REGEX = Regex("""https?://[^\s<>"'`\u3000]+""", RegexOption.IGNORE_CASE)
    private val TRAILING_URL_PUNCTUATION = setOf('.', ',', ')', ']', '}', '>', '、', '。', '」', '』', '）', '】', '！', '？')
    private val REDIRECT_CODES = setOf(301, 302, 303, 307, 308)

    private val TITLE_TAG_REGEX = Regex("""<title[^>]*>(.*?)</title>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
    private val META_TAG_REGEX = Regex("""<meta\s+[^>]*>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
    private val ATTR_REGEX = Regex("""([a-zA-Z0-9:_-]+)\s*=\s*(?:"([^"]*)"|'([^']*)')""")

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

                val html = conn.inputStream.use { input ->
                    readBoundedText(input, MAX_HTML_BYTES)
                }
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
        if (chosenTitle.isBlank() && chosenDesc.isBlank()) return null

        return SharedPageMetadata(
            title = chosenTitle,
            description = chosenDesc,
            resolvedUrl = resolvedUrl,
        )
    }

    private fun stripUrls(input: String): String =
        URL_REGEX.replace(input, " ")

    private fun readBoundedText(input: java.io.InputStream, maxBytes: Int): String {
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
        return out.toByteArray().toString(Charsets.UTF_8)
    }

    private fun unescapeHtml(text: String): String {
        return text
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
            .replace("&nbsp;", " ")
    }
}
