package com.amiami.gadgethub.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

data class GitHubApkAsset(
    val name: String,
    val sizeBytes: Long,
    val downloadUrl: String,
    val contentType: String = "",
)

data class GitHubReleaseInfo(
    val tagName: String,
    val displayVersion: String,
    val releaseName: String,
    val body: String,
    val htmlUrl: String,
    val publishedAt: String,
    val apkAsset: GitHubApkAsset? = null,
    val isPrerelease: Boolean = false,
    val isDraft: Boolean = false,
)

sealed interface AppUpdateFetchResult {
    data class Success(val release: GitHubReleaseInfo) : AppUpdateFetchResult
    data class Failure(val message: String, val httpCode: Int? = null) : AppUpdateFetchResult
}

sealed interface ApkDownloadResult {
    data class Success(val apkFile: File, val totalBytes: Long) : ApkDownloadResult
    data class Failure(val message: String, val httpCode: Int? = null) : ApkDownloadResult
}

/**
 * Semantic Version comparator and display formatter with full pre-release ordering.
 *
 * - Strips leading `v`/`V` and build metadata (`+build`).
 * - Compares core numeric segments with zero-padding (`v1.10 > v1.2`, `v1.0 == v1.0.0`).
 * - Compares pre-release suffixes (`2.2-alpha1 < 2.2-beta1 < 2.2-beta2 < 2.2-rc1 < 2.2`).
 * - Safely falls back on malformed strings without throwing.
 */
object AppVersionComparator {
    private val PRERELEASE_TOKEN_REGEX = Regex("[A-Za-z]+|\\d+")

    fun formatDisplayVersion(raw: String): String {
        val cleaned = raw.trim().trimStart('v', 'V').trim()
        return if (cleaned.isEmpty()) "v0.0" else "v$cleaned"
    }

    fun isPrereleaseVersion(raw: String): Boolean {
        val normalized = raw.trim().trimStart('v', 'V').substringBefore('+').trim()
        val dashIdx = normalized.indexOf('-')
        if (dashIdx < 0 || dashIdx >= normalized.lastIndex) return false
        return normalized.substring(dashIdx + 1).trim().isNotEmpty()
    }

    fun parseVersionSegments(raw: String): List<Int> {
        val stripped = raw.trim()
            .trimStart('v', 'V')
            .trim()
            .substringBefore('+')
            .substringBefore('-')
            .trim()
        if (stripped.isEmpty()) return listOf(0)

        val parts = stripped.split('.')
        val numbers = parts.map { part ->
            val digits = part.trim().takeWhile { it.isDigit() }
            digits.toIntOrNull() ?: 0
        }
        return numbers.ifEmpty { listOf(0) }
    }

    internal fun parsePrereleaseTokens(raw: String): List<String> {
        val withoutBuild = raw.trim().trimStart('v', 'V').substringBefore('+').trim()
        val dashIdx = withoutBuild.indexOf('-')
        if (dashIdx < 0 || dashIdx >= withoutBuild.lastIndex) return emptyList()
        val suffix = withoutBuild.substring(dashIdx + 1).trim()
        if (suffix.isEmpty()) return emptyList()
        return suffix
            .split('.', '-', '_')
            .flatMap { segment ->
                val trimmed = segment.trim()
                if (trimmed.isEmpty()) {
                    emptyList()
                } else {
                    val matches = PRERELEASE_TOKEN_REGEX.findAll(trimmed).map { it.value.lowercase(Locale.US) }.toList()
                    if (matches.isEmpty()) listOf(trimmed.lowercase(Locale.US)) else matches
                }
            }
    }

    private fun stageRank(token: String): Int? = when (token.lowercase(Locale.US)) {
        "dev", "snapshot" -> 0
        "alpha", "a" -> 1
        "beta", "b" -> 2
        "rc", "pre" -> 3
        else -> null
    }

    private fun comparePrereleaseTokens(tokensA: List<String>, tokensB: List<String>): Int {
        if (tokensA.isEmpty() && tokensB.isEmpty()) return 0
        // Stable release (no pre-release suffix) is always newer than any pre-release of the same core version
        if (tokensA.isEmpty()) return 1
        if (tokensB.isEmpty()) return -1

        val minLen = minOf(tokensA.size, tokensB.size)
        for (i in 0 until minLen) {
            val a = tokensA[i]
            val b = tokensB[i]
            if (a == b) continue

            val intA = a.toIntOrNull()
            val intB = b.toIntOrNull()
            if (intA != null && intB != null) {
                return intA.compareTo(intB)
            }
            if (intA != null) return -1
            if (intB != null) return 1

            val rankA = stageRank(a)
            val rankB = stageRank(b)
            if (rankA != null && rankB != null && rankA != rankB) {
                return rankA.compareTo(rankB)
            }
            return a.compareTo(b)
        }
        return tokensA.size.compareTo(tokensB.size)
    }

    fun compare(versionA: String, versionB: String): Int {
        val segA = parseVersionSegments(versionA)
        val segB = parseVersionSegments(versionB)
        val maxLen = maxOf(segA.size, segB.size)
        for (i in 0 until maxLen) {
            val a = segA.getOrElse(i) { 0 }
            val b = segB.getOrElse(i) { 0 }
            if (a != b) return a.compareTo(b)
        }
        val preA = parsePrereleaseTokens(versionA)
        val preB = parsePrereleaseTokens(versionB)
        return comparePrereleaseTokens(preA, preB)
    }

    fun isNewer(candidateTag: String, currentVersion: String): Boolean {
        return compare(candidateTag, currentVersion) > 0
    }
}

enum class UpdateChannel(val label: String) {
    STABLE("正式版"),
    BETA("ベータ版");

    val receivesBetaUpdates: Boolean
        get() = this == BETA

    companion object {
        fun fromLegacyBetaFlag(receiveBetaUpdates: Boolean): UpdateChannel =
            if (receiveBetaUpdates) BETA else STABLE
    }
}

object UpdateChannelPolicy {
    fun isRunningBetaVersion(currentVersionName: String): Boolean =
        AppVersionComparator.isPrereleaseVersion(currentVersionName)

    /**
     * Returns true when the user is currently running a Beta/Pre-release APK
     * while their selected update channel is set to STABLE (正式版).
     * Android forbids in-place downgrade installation over a newer versionCode,
     * so Settings displays clear guidance and a ZIP backup shortcut.
     */
    fun shouldShowBetaDowngradeGuidance(
        currentVersionName: String,
        selectedChannel: UpdateChannel,
    ): Boolean = isRunningBetaVersion(currentVersionName) && selectedChannel == UpdateChannel.STABLE
}

/**
 * Checks the latest GitHub Release for [UPDATE_REPO] (supporting both Stable and Beta channels),
 * downloads the release APK into `cacheDir/updates/` with redirect following and size/header
 * verification, and cleans up stale files.
 */
object AppUpdateService {
    const val UPDATE_REPO = "xiaomi-ops710/GadgetHub"
    const val LATEST_RELEASE_API_URL = "https://api.github.com/repos/$UPDATE_REPO/releases/latest"
    const val RELEASES_LIST_API_URL = "https://api.github.com/repos/$UPDATE_REPO/releases?per_page=20"
    const val FALLBACK_RELEASES_WEB_URL = "https://github.com/$UPDATE_REPO/releases"
    const val UPDATES_SUBDIR = "updates"

    private const val ACCEPT_HEADER = "application/vnd.github+json"
    private const val USER_AGENT = "GadgetHub-Android"
    private const val CONNECT_TIMEOUT_MS = 15_000
    private const val API_READ_TIMEOUT_MS = 30_000
    private const val DOWNLOAD_READ_TIMEOUT_MS = 60_000
    private const val MAX_REDIRECTS = 5
    private const val MAX_API_RESPONSE_BYTES = 1 * 1024 * 1024 // 1 MB
    private const val MAX_APK_BYTES = 300L * 1024L * 1024L // 300 MB safety cap

    private val REDIRECT_CODES = setOf(301, 302, 303, 307, 308)

    fun updatesDir(cacheDir: File): File = File(cacheDir, UPDATES_SUBDIR).apply { mkdirs() }

    /**
     * Deletes lingering `.part` files and old `.apk` files under `cacheDir/updates/`,
     * optionally preserving [keepFile].
     */
    fun cleanupOldUpdates(cacheDir: File, keepFile: File? = null) {
        val dir = File(cacheDir, UPDATES_SUBDIR)
        if (!dir.exists() || !dir.isDirectory) return
        val keepCanonical = runCatching { keepFile?.canonicalPath }.getOrNull()
        dir.listFiles()?.forEach { file ->
            val fileCanonical = runCatching { file.canonicalPath }.getOrNull()
            if (keepCanonical != null && fileCanonical == keepCanonical) return@forEach
            if (file.name.endsWith(".part", ignoreCase = true) ||
                file.name.endsWith(".apk", ignoreCase = true)
            ) {
                runCatching { file.delete() }
            }
        }
    }

    suspend fun fetchLatestRelease(
        includeBeta: Boolean = false,
        apiUrl: String? = null,
    ): AppUpdateFetchResult = withContext(Dispatchers.IO) {
        val targetUrl = apiUrl ?: if (includeBeta) RELEASES_LIST_API_URL else LATEST_RELEASE_API_URL
        try {
            currentCoroutineContext().ensureActive()
            val connection = (URL(targetUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = API_READ_TIMEOUT_MS
                instanceFollowRedirects = true
                setRequestProperty("Accept", ACCEPT_HEADER)
                setRequestProperty("User-Agent", USER_AGENT)
            }
            val jobHandle = currentCoroutineContext()[Job]?.invokeOnCompletion { cause ->
                if (cause is CancellationException) {
                    runCatching { connection.disconnect() }
                }
            }
            try {
                val statusCode = connection.responseCode
                currentCoroutineContext().ensureActive()
                if (statusCode in 200..299) {
                    val bodyText = connection.inputStream.use { input ->
                        readBoundedUtf8(input, MAX_API_RESPONSE_BYTES)
                    }
                    val trimmedBody = bodyText.trimStart()
                    val parsed = if (trimmedBody.startsWith("[")) {
                        parseReleaseListJson(bodyText, includePrereleases = includeBeta)
                    } else {
                        parseLatestReleaseJson(bodyText)?.takeIf { release ->
                            !release.isDraft && (includeBeta || !release.isPrerelease)
                        }
                    } ?: return@withContext AppUpdateFetchResult.Failure(
                        message = if (includeBeta) {
                            "公開中のリリースが見つかりませんでした"
                        } else {
                            "安定版リリースの読み取りに失敗しました"
                        },
                        httpCode = statusCode,
                    )
                    AppUpdateFetchResult.Success(parsed)
                } else {
                    AppUpdateFetchResult.Failure(
                        message = mapHttpErrorMessage(statusCode),
                        httpCode = statusCode,
                    )
                }
            } finally {
                jobHandle?.dispose()
                runCatching { connection.disconnect() }
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: IOException) {
            AppUpdateFetchResult.Failure(
                message = "ネットワークに接続できませんでした",
                httpCode = null,
            )
        } catch (_: Exception) {
            AppUpdateFetchResult.Failure(
                message = "更新の確認中にエラーが発生しました",
                httpCode = null,
            )
        }
    }

    /**
     * Downloads [asset] to `cacheDir/updates/` via a `.part` temporary file,
     * follows up to [MAX_REDIRECTS] HTTPS redirects (301/302/303/307/308),
     * verifies non-zero size, Content-Length match (when provided), and APK/ZIP header,
     * and renames to `.apk`.
     */
    suspend fun downloadApk(
        asset: GitHubApkAsset,
        cacheDir: File,
        onProgress: (downloadedBytes: Long, totalBytes: Long?) -> Unit,
    ): ApkDownloadResult = withContext(Dispatchers.IO) {
        if (!asset.downloadUrl.startsWith("https://", ignoreCase = true)) {
            return@withContext ApkDownloadResult.Failure("安全なHTTPSのダウンロードURLではありません")
        }

        val dir = updatesDir(cacheDir)
        cleanupOldUpdates(cacheDir, keepFile = null)

        val safeApkName = sanitizeApkFileName(asset.name)
        val partFile = File(dir, "$safeApkName.part")
        val finalFile = File(dir, safeApkName)
        runCatching { partFile.delete() }
        runCatching { finalFile.delete() }

        var activeConnection: HttpURLConnection? = null
        val jobHandle = currentCoroutineContext()[Job]?.invokeOnCompletion { cause ->
            if (cause is CancellationException) {
                runCatching { activeConnection?.disconnect() }
            }
        }

        try {
            currentCoroutineContext().ensureActive()
            var currentUrl = URL(asset.downloadUrl)
            var redirects = 0
            var responseCode: Int

            while (true) {
                currentCoroutineContext().ensureActive()
                if (!currentUrl.protocol.equals("https", ignoreCase = true)) {
                    return@withContext ApkDownloadResult.Failure("HTTPS以外のURLへのリダイレクトは許可されていません")
                }
                val conn = (currentUrl.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = CONNECT_TIMEOUT_MS
                    readTimeout = DOWNLOAD_READ_TIMEOUT_MS
                    instanceFollowRedirects = false
                    setRequestProperty("Accept", "application/octet-stream, application/vnd.android.package-archive")
                    setRequestProperty("User-Agent", USER_AGENT)
                }
                activeConnection = conn
                responseCode = conn.responseCode

                if (responseCode in REDIRECT_CODES) {
                    val location = conn.getHeaderField("Location")?.trim()
                    runCatching { conn.disconnect() }
                    activeConnection = null
                    if (location.isNullOrEmpty()) {
                        return@withContext ApkDownloadResult.Failure("リダイレクト先URLを取得できませんでした")
                    }
                    if (redirects >= MAX_REDIRECTS) {
                        return@withContext ApkDownloadResult.Failure("リダイレクト回数が上限を超えました")
                    }
                    currentUrl = URL(currentUrl, location)
                    redirects++
                    continue
                }
                break
            }

            val conn = activeConnection
                ?: return@withContext ApkDownloadResult.Failure("ダウンロード接続を確立できませんでした")

            if (responseCode !in 200..299) {
                return@withContext ApkDownloadResult.Failure(
                    message = mapHttpErrorMessage(responseCode),
                    httpCode = responseCode,
                )
            }

            val serverContentLength = conn.contentLengthLong.takeIf { it > 0L }
            if (serverContentLength != null && serverContentLength > MAX_APK_BYTES) {
                return@withContext ApkDownloadResult.Failure("APKファイルサイズが上限を超えています")
            }
            val displayTotalBytes = serverContentLength ?: asset.sizeBytes.takeIf { it > 0L }
            onProgress(0L, displayTotalBytes)

            var downloaded = 0L
            var lastEmitTimeMs = 0L
            conn.inputStream.use { input ->
                FileOutputStream(partFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val read = input.read(buffer)
                        if (read <= 0) break
                        downloaded += read
                        if (downloaded > MAX_APK_BYTES) {
                            throw IOException("APK exceeds maximum allowed size")
                        }
                        output.write(buffer, 0, read)
                        val now = System.currentTimeMillis()
                        if (now - lastEmitTimeMs >= 80L) {
                            lastEmitTimeMs = now
                            onProgress(downloaded, displayTotalBytes)
                        }
                    }
                    output.flush()
                }
            }
            onProgress(downloaded, displayTotalBytes)

            val actualLength = partFile.length()
            if (actualLength <= 0L) {
                runCatching { partFile.delete() }
                return@withContext ApkDownloadResult.Failure("ダウンロードされたファイルが空でした")
            }
            if (serverContentLength != null && actualLength != serverContentLength) {
                runCatching { partFile.delete() }
                return@withContext ApkDownloadResult.Failure("ダウンロードが途中で中断されました。再試行してください")
            }
            if (!hasValidZipHeader(partFile)) {
                runCatching { partFile.delete() }
                return@withContext ApkDownloadResult.Failure("有効なAPKファイルではありませんでした")
            }

            if (finalFile.exists()) {
                runCatching { finalFile.delete() }
            }
            val renamed = partFile.renameTo(finalFile)
            if (!renamed) {
                partFile.copyTo(finalFile, overwrite = true)
                runCatching { partFile.delete() }
            }
            if (!finalFile.exists() || finalFile.length() != actualLength) {
                runCatching { partFile.delete() }
                runCatching { finalFile.delete() }
                return@withContext ApkDownloadResult.Failure("ダウンロードファイルの保存に失敗しました")
            }

            ApkDownloadResult.Success(apkFile = finalFile, totalBytes = actualLength)
        } catch (ce: CancellationException) {
            runCatching { partFile.delete() }
            throw ce
        } catch (_: IOException) {
            runCatching { partFile.delete() }
            ApkDownloadResult.Failure("ネットワークに接続できませんでした")
        } catch (_: Exception) {
            runCatching { partFile.delete() }
            ApkDownloadResult.Failure("APKのダウンロードに失敗しました")
        } finally {
            jobHandle?.dispose()
            runCatching { activeConnection?.disconnect() }
        }
    }

    fun sanitizeApkFileName(rawName: String): String {
        val base = rawName.substringAfterLast('/').substringAfterLast('\\').trim()
        val cleaned = base.replace(Regex("[^A-Za-z0-9._-]"), "_")
            .trim('.')
            .ifBlank { "gadgethub-update.apk" }
        return if (cleaned.endsWith(".apk", ignoreCase = true)) cleaned else "$cleaned.apk"
    }

    fun hasValidZipHeader(file: File): Boolean {
        if (!file.exists() || file.length() < 4L) return false
        return runCatching {
            FileInputStream(file).use { fis ->
                val header = ByteArray(4)
                val read = fis.read(header)
                read == 4 &&
                    header[0] == 0x50.toByte() && // 'P'
                    header[1] == 0x4B.toByte() && // 'K'
                    header[2] == 0x03.toByte() &&
                    header[3] == 0x04.toByte()
            }
        }.getOrDefault(false)
    }

    fun mapHttpErrorMessage(statusCode: Int): String = when (statusCode) {
        404 -> "リリース未公開、またはリポジトリが非公開（Private）のため確認できません"
        403, 429 -> "GitHubのアクセス制限に達しました。時間をおいて再試行してください"
        else -> "更新情報を取得できませんでした（HTTP $statusCode）"
    }

    fun parseLatestReleaseJson(rawJson: String): GitHubReleaseInfo? {
        if (rawJson.isBlank()) return null
        return runCatching {
            parseReleaseJsonObject(JSONObject(rawJson))
        }.getOrNull()
    }

    fun parseReleaseListJson(
        rawJson: String,
        includePrereleases: Boolean,
    ): GitHubReleaseInfo? {
        if (rawJson.isBlank()) return null
        return runCatching {
            val array = JSONArray(rawJson)
            val candidates = buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val parsed = parseReleaseJsonObject(obj) ?: continue
                    if (parsed.isDraft) continue
                    if (!includePrereleases && parsed.isPrerelease) continue
                    add(parsed)
                }
            }
            candidates.maxWithOrNull { a, b ->
                AppVersionComparator.compare(a.tagName, b.tagName)
            }
        }.getOrNull()
    }

    private fun parseReleaseJsonObject(root: JSONObject): GitHubReleaseInfo? {
        val tagName = root.optString("tag_name", "").trim()
        if (tagName.isEmpty()) return null

        val releaseName = root.optString("name", "").trim().ifBlank { tagName }
        val body = root.optString("body", "").trim()
        val rawHtmlUrl = root.optString("html_url", "").trim()
        val safeHtmlUrl = if (isSafeReleaseWebUrl(rawHtmlUrl)) rawHtmlUrl else FALLBACK_RELEASES_WEB_URL
        val publishedAt = root.optString("published_at", "").trim()
        val isDraft = root.optBoolean("draft", false)
        val isPrerelease = root.optBoolean("prerelease", false) ||
            AppVersionComparator.isPrereleaseVersion(tagName)

        val assetsArray = root.optJSONArray("assets")
        val parsedAssets = buildList {
            if (assetsArray != null) {
                for (i in 0 until assetsArray.length()) {
                    val obj = assetsArray.optJSONObject(i) ?: continue
                    val assetName = obj.optString("name", "").trim()
                    val downloadUrl = obj.optString("browser_download_url", "").trim()
                    val contentType = obj.optString("content_type", "").trim()
                    val size = obj.optLong("size", -1L)
                    if (assetName.isNotEmpty() && downloadUrl.startsWith("https://", ignoreCase = true)) {
                        add(
                            GitHubApkAsset(
                                name = assetName,
                                sizeBytes = size,
                                downloadUrl = downloadUrl,
                                contentType = contentType,
                            ),
                        )
                    }
                }
            }
        }

        return GitHubReleaseInfo(
            tagName = tagName,
            displayVersion = AppVersionComparator.formatDisplayVersion(tagName),
            releaseName = releaseName,
            body = body,
            htmlUrl = safeHtmlUrl,
            publishedAt = publishedAt,
            apkAsset = selectBestApkAsset(parsedAssets),
            isPrerelease = isPrerelease,
            isDraft = isDraft,
        )
    }

    fun selectBestApkAsset(assets: List<GitHubApkAsset>): GitHubApkAsset? {
        val apkCandidates = assets.filter { asset ->
            (asset.contentType.equals("application/vnd.android.package-archive", ignoreCase = true) ||
                asset.name.endsWith(".apk", ignoreCase = true)) &&
                asset.downloadUrl.startsWith("https://", ignoreCase = true)
        }
        if (apkCandidates.isEmpty()) return null
        return apkCandidates.maxByOrNull { asset ->
            val lower = asset.name.lowercase(Locale.US)
            var score = 0
            if (lower.contains("release")) score += 20
            if (lower.contains("universal")) score += 15
            if (lower.contains("arm64")) score += 5
            if (lower.contains("debug")) score -= 30
            if (lower.contains("unsigned")) score -= 25
            score
        }
    }

    fun isSafeReleaseWebUrl(url: String): Boolean {
        val trimmed = url.trim()
        if (!trimmed.startsWith("https://", ignoreCase = true)) return false
        return runCatching {
            val host = URL(trimmed).host.lowercase(Locale.US)
            host == "github.com" || host.endsWith(".github.com")
        }.getOrDefault(false)
    }

    fun formatFileSize(bytes: Long): String {
        if (bytes <= 0L) return ""
        val mb = bytes / (1024.0 * 1024.0)
        return if (mb >= 1.0) {
            String.format(Locale.US, "%.1f MB", mb)
        } else {
            val kb = bytes / 1024.0
            String.format(Locale.US, "%.0f KB", kb.coerceAtLeast(1.0))
        }
    }

    fun formatDownloadProgressMb(downloadedBytes: Long, totalBytes: Long?): String {
        val downloadedMb = downloadedBytes.coerceAtLeast(0L) / (1024.0 * 1024.0)
        return if (totalBytes != null && totalBytes > 0L) {
            val totalMb = totalBytes / (1024.0 * 1024.0)
            String.format(Locale.US, "%.1f MB / %.1f MB", downloadedMb, totalMb)
        } else {
            String.format(Locale.US, "%.1f MB", downloadedMb)
        }
    }

    private fun readBoundedUtf8(input: java.io.InputStream, maxBytes: Int): String {
        val buffer = ByteArray(8192)
        val out = ByteArrayOutputStream()
        var total = 0
        while (true) {
            val read = input.read(buffer)
            if (read <= 0) break
            total += read
            if (total > maxBytes) {
                throw IOException("Response exceeds maximum allowed size")
            }
            out.write(buffer, 0, read)
        }
        return out.toByteArray().toString(Charsets.UTF_8)
    }
}

/**
 * Helper for API 26+ unknown-sources install permission checks and launching the Android
 * system package installer via [FileProvider].
 */
object ApkInstallerHelper {
    fun canInstallPackages(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching { context.packageManager.canRequestPackageInstalls() }.getOrDefault(false)
        } else {
            true
        }
    }

    fun buildUnknownSourcesSettingsIntent(context: Context): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}"),
            )
        } else {
            Intent(Settings.ACTION_SECURITY_SETTINGS)
        }.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun launchApkInstaller(context: Context, apkFile: File): Result<Unit> = runCatching {
        require(apkFile.exists() && apkFile.length() > 0L) {
            "インストール用のAPKファイルが見つかりませんでした"
        }
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile,
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}
