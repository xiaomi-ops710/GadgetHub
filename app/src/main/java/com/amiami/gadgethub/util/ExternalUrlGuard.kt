package com.amiami.gadgethub.util

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.URI
import java.net.URL

/**
 * Shared SSRF-safe public HTTP(S) URL validator and bounded bitmap downloader
 * used strictly for RSS feeds, OGP metadata, and cached news thumbnails.
 */
object ExternalUrlGuard {
    private const val USER_AGENT = "MyGadgetHubAndroid/5.0 (RSS Reader; Android)"
    private const val CONNECT_TIMEOUT_MS = 8_000
    private const val READ_TIMEOUT_MS = 12_000
    private const val MAX_IMAGE_BYTES = 8 * 1024 * 1024 // 8 MB
    private const val MAX_REDIRECTS = 5

    fun validatePublicHttpUrl(rawUrl: String): Result<URL> {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) {
            return Result.failure(IllegalArgumentException("URLを入力してください"))
        }
        return runCatching {
            val uri = URI(trimmed)
            val scheme = uri.scheme?.lowercase()
            require(scheme == "https" || scheme == "http") {
                "http:// または https:// で始まるURLを入力してください"
            }
            val host = uri.host?.lowercase()?.trim()
            require(!host.isNullOrBlank()) {
                "有効なURL形式ではありません"
            }
            require(!isBlockedHostName(host)) {
                "ローカル・プライベートアドレスのURLは接続できません"
            }
            URL(uri.toASCIIString())
        }
    }

    suspend fun downloadBoundedBitmap(
        rawUrl: String,
        maxSidePx: Int = 640,
    ): Result<Bitmap> = withContext(Dispatchers.IO) {
        runCatching {
            val bytes = fetchBytes(rawUrl = rawUrl, maxBytes = MAX_IMAGE_BYTES)
            if (bytes.isEmpty()) error("画像データが空でした")

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                error("対応していない画像形式です")
            }

            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = DeviceImageProcessor.calculateInSampleSize(
                    bounds.outWidth,
                    bounds.outHeight,
                    maxSidePx,
                )
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)
                ?: error("画像のデコードに失敗しました")

            DeviceImageProcessor.resizeIfNeeded(decoded, maxSidePx)
        }
    }

    private fun fetchBytes(rawUrl: String, maxBytes: Int): ByteArray {
        var currentUrl = validatePublicHttpUrl(rawUrl).getOrThrow()
        var redirects = 0

        while (true) {
            verifyResolvedHostIsPublic(currentUrl.host)

            val connection = (currentUrl.openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("User-Agent", USER_AGENT)
                setRequestProperty("Accept", "image/webp, image/png, image/jpeg, image/*;q=0.8")
            }

            try {
                val status = connection.responseCode
                if (status in 300..399) {
                    val location = connection.getHeaderField("Location")
                        ?: error("リダイレクト先が不明でした")
                    if (++redirects > MAX_REDIRECTS) {
                        error("リダイレクト回数が上限を超えました")
                    }
                    val resolved = currentUrl.toURI().resolve(location).toString()
                    currentUrl = validatePublicHttpUrl(resolved).getOrThrow()
                    continue
                }

                if (status !in 200..299) {
                    error("画像の取得に失敗しました（HTTP $status）")
                }

                val contentLength = connection.contentLengthLong
                if (contentLength > maxBytes) {
                    error("画像サイズが大きすぎます")
                }

                val buffer = ByteArray(8 * 1024)
                val out = ByteArrayOutputStream()
                var totalRead = 0
                connection.inputStream.use { input ->
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        totalRead += read
                        if (totalRead > maxBytes) {
                            error("画像サイズが大きすぎます")
                        }
                        out.write(buffer, 0, read)
                    }
                }
                return out.toByteArray()
            } finally {
                connection.disconnect()
            }
        }
    }

    private fun verifyResolvedHostIsPublic(host: String) {
        val addresses = runCatching { InetAddress.getAllByName(host) }.getOrElse {
            throw IllegalStateException("サーバーへ接続できませんでした")
        }
        for (addr in addresses) {
            if (
                addr.isAnyLocalAddress ||
                addr.isLoopbackAddress ||
                addr.isLinkLocalAddress ||
                addr.isSiteLocalAddress ||
                addr.isMulticastAddress
            ) {
                throw IllegalArgumentException("プライベートネットワーク上のURLは接続できません")
            }
        }
    }

    private fun isBlockedHostName(host: String): Boolean {
        if (host == "localhost" || host.endsWith(".localhost") || host.endsWith(".local")) return true
        if (host == "127.0.0.1" || host == "::1" || host == "0.0.0.0") return true
        if (host.startsWith("169.254.") || host.startsWith("10.") || host.startsWith("192.168.")) return true
        return false
    }
}
