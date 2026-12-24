package com.amiami.gadgethub.util

import android.content.Context
import android.os.Build
import com.amiami.gadgethub.BuildConfig
import org.json.JSONObject
import java.io.PrintWriter
import java.io.StringWriter
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class CrashReportRecord(
    val timestampMs: Long,
    val appVersionName: String,
    val appVersionCode: Int,
    val androidVersion: String,
    val sdkInt: Int,
    val deviceModel: String,
    val threadName: String,
    val exceptionClass: String,
    val message: String,
    val stackTrace: String,
) {
    fun toJson(): String = JSONObject().apply {
        put("timestampMs", timestampMs)
        put("appVersionName", appVersionName)
        put("appVersionCode", appVersionCode)
        put("androidVersion", androidVersion)
        put("sdkInt", sdkInt)
        put("deviceModel", deviceModel)
        put("threadName", threadName)
        put("exceptionClass", exceptionClass)
        put("message", message)
        put("stackTrace", stackTrace)
    }.toString()

    companion object {
        fun fromJson(raw: String?): CrashReportRecord? {
            if (raw.isNullOrBlank()) return null
            return runCatching {
                val obj = JSONObject(raw)
                val stack = obj.optString("stackTrace").trim()
                val exClass = obj.optString("exceptionClass").trim()
                if (stack.isEmpty() && exClass.isEmpty()) return null
                CrashReportRecord(
                    timestampMs = obj.optLong("timestampMs", 0L),
                    appVersionName = obj.optString("appVersionName").ifBlank { BuildConfig.VERSION_NAME },
                    appVersionCode = obj.optInt("appVersionCode", BuildConfig.VERSION_CODE),
                    androidVersion = obj.optString("androidVersion").ifBlank { Build.VERSION.RELEASE.orEmpty() },
                    sdkInt = obj.optInt("sdkInt", Build.VERSION.SDK_INT),
                    deviceModel = obj.optString("deviceModel").ifBlank { "${Build.MANUFACTURER} ${Build.MODEL}".trim() },
                    threadName = obj.optString("threadName").ifBlank { "unknown" },
                    exceptionClass = exClass.ifBlank { "Throwable" },
                    message = obj.optString("message"),
                    stackTrace = stack,
                )
            }.getOrNull()
        }
    }
}

/**
 * Redacts sensitive tokens, API keys, emails, and user filesystem paths from crash logs
 * before persisting or sharing them via clipboard / GitHub Issues.
 */
object CrashReportSanitizer {
    private val GEMINI_KEY_REGEX = Regex("""AIza[0-9A-Za-z_\-]{20,}""")
    private val BEARER_TOKEN_REGEX = Regex("""(?i)(Bearer\s+)[A-Za-z0-9._\-]{12,}""")
    private val API_KEY_PARAM_REGEX = Regex("""(?i)([?&](?:key|api_key|apikey|token|access_token|auth)=)[^&\s]+""")
    private val EMAIL_REGEX = Regex("""[A-Za-z0-9._%+\-]+@[A-Za-z0-9.\-]+\.[A-Za-z]{2,}""")
    private val USER_PATH_REGEX = Regex("""/data/user/\d+/[^\s:)\]]+""")
    private val STORAGE_PATH_REGEX = Regex("""/storage/emulated/\d+/[^\s:)\]]+""")
    private val MAC_ADDRESS_REGEX = Regex("""\b([0-9A-Fa-f]{2}:){5}[0-9A-Fa-f]{2}\b""")

    fun sanitize(raw: String, maxChars: Int = 8_000): String {
        if (raw.isBlank()) return ""
        var cleaned = raw
            .replace(GEMINI_KEY_REGEX, "[REDACTED_API_KEY]")
            .replace(BEARER_TOKEN_REGEX, "$1[REDACTED_TOKEN]")
            .replace(API_KEY_PARAM_REGEX, "$1[REDACTED]")
            .replace(EMAIL_REGEX, "[REDACTED_EMAIL]")
            .replace(USER_PATH_REGEX, "/data/user/[REDACTED]")
            .replace(STORAGE_PATH_REGEX, "/storage/[REDACTED]")
            .replace(MAC_ADDRESS_REGEX, "[REDACTED_MAC]")
        if (cleaned.length > maxChars) {
            cleaned = cleaned.take(maxChars) + "\n... (truncated)"
        }
        return cleaned
    }
}

/**
 * Synchronous crash report persistence using [android.content.SharedPreferences.Editor.commit]
 * so uncaught exceptions are reliably saved before the process dies.
 */
object CrashReportStore {
    private const val PREFS_NAME = "gadgethub_crash_reporter"
    private const val KEY_PENDING_REPORT = "pending_crash_report_json"
    private const val GITHUB_ISSUES_NEW_BASE = "https://github.com/xiaomi-ops710/GadgetHub/issues/new"
    private const val MAX_GITHUB_URL_BODY_CHARS = 2_400

    fun captureFromThrowable(
        threadName: String,
        throwable: Throwable,
        nowMs: Long = System.currentTimeMillis(),
    ): CrashReportRecord {
        val sw = StringWriter()
        throwable.printStackTrace(PrintWriter(sw))
        val rawStack = sw.toString()
        val sanitizedStack = CrashReportSanitizer.sanitize(rawStack, maxChars = 6_000)
        val sanitizedMsg = CrashReportSanitizer.sanitize(throwable.message.orEmpty(), maxChars = 400)
        val model = listOf(Build.MANUFACTURER.orEmpty().trim(), Build.MODEL.orEmpty().trim())
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase(Locale.ROOT) }
            .joinToString(" ")
            .ifBlank { "Android" }

        return CrashReportRecord(
            timestampMs = nowMs,
            appVersionName = BuildConfig.VERSION_NAME,
            appVersionCode = BuildConfig.VERSION_CODE,
            androidVersion = Build.VERSION.RELEASE.orEmpty().ifBlank { "unknown" },
            sdkInt = Build.VERSION.SDK_INT,
            deviceModel = model,
            threadName = threadName.ifBlank { "main" },
            exceptionClass = throwable::class.java.name,
            message = sanitizedMsg,
            stackTrace = sanitizedStack,
        )
    }

    fun savePendingSync(context: Context, record: CrashReportRecord): Boolean {
        return runCatching {
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit().putString(KEY_PENDING_REPORT, record.toJson()).commit()
        }.getOrDefault(false)
    }

    fun loadPending(context: Context): CrashReportRecord? {
        return runCatching {
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            CrashReportRecord.fromJson(prefs.getString(KEY_PENDING_REPORT, null))
        }.getOrNull()
    }

    fun clearPending(context: Context) {
        runCatching {
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit().remove(KEY_PENDING_REPORT).apply()
        }
    }

    fun buildPlainTextReport(record: CrashReportRecord): String {
        val formattedTime = runCatching {
            SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date(record.timestampMs))
        }.getOrDefault(record.timestampMs.toString())
        return buildString {
            appendLine("=== GadgetHub Crash Report ===")
            appendLine("App Version: v${record.appVersionName} (${record.appVersionCode})")
            appendLine("Android: ${record.androidVersion} (API ${record.sdkInt})")
            appendLine("Device: ${record.deviceModel}")
            appendLine("Thread: ${record.threadName}")
            appendLine("Time: $formattedTime")
            appendLine("Exception: ${record.exceptionClass}")
            if (record.message.isNotBlank()) {
                appendLine("Message: ${record.message}")
            }
            appendLine()
            appendLine("Stack Trace:")
            append(record.stackTrace)
        }.trim()
    }

    fun buildGitHubIssueUrl(record: CrashReportRecord): String {
        val shortClass = record.exceptionClass.substringAfterLast('.')
        val title = "[Crash] v${record.appVersionName}: $shortClass".take(120)
        val rawBody = buildString {
            appendLine("## 発生状況（任意で記入してください）")
            appendLine("直前に行っていた操作：")
            appendLine()
            appendLine("## 端末・環境情報")
            appendLine("- App: `v${record.appVersionName}` (code `${record.appVersionCode}`)")
            appendLine("- Android: `${record.androidVersion}` (API `${record.sdkInt}`)")
            appendLine("- Device: `${record.deviceModel}`")
            appendLine("- Thread: `${record.threadName}`")
            appendLine()
            appendLine("## スタックトレース")
            appendLine("```")
            appendLine(record.stackTrace.take(MAX_GITHUB_URL_BODY_CHARS))
            appendLine("```")
        }.trim()
        val encodedTitle = URLEncoder.encode(title, Charsets.UTF_8.name())
        val encodedBody = URLEncoder.encode(rawBody, Charsets.UTF_8.name())
        return "$GITHUB_ISSUES_NEW_BASE?labels=bug&title=$encodedTitle&body=$encodedBody"
    }
}
