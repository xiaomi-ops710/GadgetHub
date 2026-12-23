package com.amiami.gadgethub.util

import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLException

/**
 * User-friendly Japanese guidance formatted from raw Gemini API / network / parse errors.
 * Raw English or technical details are preserved in [technicalDetail] behind an expandable toggle.
 */
data class AiFormattedError(
    val title: String,
    val cause: String,
    val actionHint: String,
    val suggestOpenAiSettings: Boolean,
    val httpCode: Int? = null,
    val technicalDetail: String = "",
    val isGroundingRelated: Boolean = false,
    val suggestRetryWithoutGrounding: Boolean = false,
)

object AiErrorFormatter {

    private val HTTP_CODE_REGEX = Regex("""(?i)\b(?:HTTP|status|code)\s*[:=]?\s*(\d{3})\b|\((\d{3})\)""")

    fun format(throwable: Throwable, usedGrounding: Boolean = false): AiFormattedError {
        val raw = throwable.message.orEmpty().trim()
        val isNetworkException = throwable is UnknownHostException ||
            throwable is ConnectException ||
            throwable is NoRouteToHostException ||
            throwable is SSLException
        if (isNetworkException) {
            return AiFormattedError(
                title = "ネットワークに接続できません",
                cause = "オフライン状態か、通信環境が不安定なためAIサーバーへ接続できませんでした。",
                actionHint = "Wi-Fiやモバイル通信の接続状況を確認してから再試行してください。",
                suggestOpenAiSettings = false,
                technicalDetail = raw.ifBlank { throwable::class.java.simpleName },
            )
        }
        if (throwable is SocketTimeoutException) {
            return AiFormattedError(
                title = "応答がタイムアウトしました",
                cause = "AIサーバーからの応答に時間がかかりすぎました。",
                actionHint = "通信環境を確認し、少し時間を置いて再試行してください。",
                suggestOpenAiSettings = false,
                technicalDetail = raw.ifBlank { "SocketTimeoutException" },
            )
        }
        return format(raw, usedGrounding = usedGrounding)
    }

    fun format(rawMessage: String?, usedGrounding: Boolean = false): AiFormattedError {
        val raw = rawMessage.orEmpty().trim()
        val upper = raw.uppercase()
        val httpCode = extractHttpCode(raw)
        val mentionsGroundingTool = upper.contains("GOOGLE_SEARCH") ||
            upper.contains("SEARCH_GROUNDING") ||
            upper.contains("GROUNDING") ||
            raw.contains("検索補完") ||
            raw.contains("Web検索")

        // 1. 503 / UNAVAILABLE / High demand / Overloaded
        if (httpCode == 503 ||
            upper.contains("UNAVAILABLE") ||
            upper.contains("HIGH DEMAND") ||
            upper.contains("OVERLOADED") ||
            upper.contains("SERVICE_UNAVAILABLE")
        ) {
            return AiFormattedError(
                title = "AIサーバーが混み合っています（HTTP 503）",
                cause = "現在このモデルへのアクセスが集中しており、一時的に応答できない状態です。",
                actionHint = "少し時間を置いて再試行するか、AI設定で別モデル（例: gemini-2.5-flash-lite 等）へ切り替えてお試しください。",
                suggestOpenAiSettings = true,
                httpCode = 503,
                technicalDetail = raw,
            )
        }

        // 2. 429 / RESOURCE_EXHAUSTED / Quota / Rate Limit
        if (httpCode == 429 ||
            upper.contains("RESOURCE_EXHAUSTED") ||
            upper.contains("RATE LIMIT") ||
            upper.contains("QUOTA") ||
            raw.contains("クォータ") ||
            raw.contains("レート上限")
        ) {
            if (usedGrounding || mentionsGroundingTool) {
                return AiFormattedError(
                    title = "Web検索連携の上限に達しました（HTTP 429）",
                    cause = "Google検索グラウンディングの無料枠またはレート上限に達しています（APIキー自体は無効ではありません）。",
                    actionHint = "「検索なしで再試行」を試すか、AI設定で「最新情報を検索して補完」をOFFにしてください。",
                    suggestOpenAiSettings = true,
                    httpCode = 429,
                    technicalDetail = raw,
                    isGroundingRelated = true,
                    suggestRetryWithoutGrounding = true,
                )
            }
            return AiFormattedError(
                title = "API利用上限に達しました（HTTP 429）",
                cause = "Gemini APIの利用回数やレート上限（無料枠クォータ）を超過しています。",
                actionHint = "1分ほど待ってから再試行するか、AI設定で別モデル（例: 3.5 Flash-Lite 等）へ切り替えてください。",
                suggestOpenAiSettings = true,
                httpCode = 429,
                technicalDetail = raw,
                isGroundingRelated = false,
                suggestRetryWithoutGrounding = false,
            )
        }

        // 3. 401 / 403 / Auth / API Key Invalid
        if (httpCode == 401 ||
            httpCode == 403 ||
            upper.contains("UNAUTHENTICATED") ||
            upper.contains("PERMISSION_DENIED") ||
            upper.contains("API_KEY_INVALID") ||
            upper.contains("INVALID API KEY") ||
            raw.contains("APIキー")
        ) {
            if (httpCode == 403 && (usedGrounding || mentionsGroundingTool)) {
                return AiFormattedError(
                    title = "Web検索連携が利用できません（HTTP 403）",
                    cause = "現在のAPIキーまたは選択モデルではGoogle検索グラウンディングの利用が制限されています。",
                    actionHint = "「検索なしで再試行」するか、AI設定で「最新情報を検索して補完」をOFFにしてください。",
                    suggestOpenAiSettings = true,
                    httpCode = 403,
                    technicalDetail = raw,
                    isGroundingRelated = true,
                    suggestRetryWithoutGrounding = true,
                )
            }
            val codeSuffix = when (httpCode) {
                401 -> "（HTTP 401）"
                403 -> "（HTTP 403）"
                else -> ""
            }
            return AiFormattedError(
                title = "APIキー認証エラー$codeSuffix",
                cause = "APIキーが未設定・無効、またはこのプロジェクトでの利用権限が制限されています。",
                actionHint = "AI設定画面でAPIキーの入力内容や制限設定を確認してください。",
                suggestOpenAiSettings = true,
                httpCode = httpCode,
                technicalDetail = raw,
            )
        }

        // 4. 404 / NOT_FOUND / Model not found
        if (httpCode == 404 ||
            upper.contains("NOT_FOUND") ||
            upper.contains("MODEL NOT FOUND") ||
            raw.contains("モデル未検出")
        ) {
            return AiFormattedError(
                title = "選択したモデルが見つかりません（HTTP 404）",
                cause = "現在設定されているモデルIDが終了・非対応、または名称が一致していません。",
                actionHint = "AI設定画面で別の利用可能なモデルを選択し直してください。",
                suggestOpenAiSettings = true,
                httpCode = 404,
                technicalDetail = raw,
            )
        }

        // 5. 400 / INVALID_ARGUMENT / FAILED_PRECONDITION
        if (httpCode == 400 ||
            upper.contains("INVALID_ARGUMENT") ||
            upper.contains("FAILED_PRECONDITION") ||
            upper.contains("BAD REQUEST")
        ) {
            val isToolError = usedGrounding || mentionsGroundingTool || upper.contains("TOOL")
            return AiFormattedError(
                title = if (isToolError) "Web検索連携の非対応エラー（HTTP 400）" else "リクエスト設定エラー（HTTP 400）",
                cause = "選択中のモデルが現在のオプション（Google検索グラウンディング等）や入力形式に対応していません。",
                actionHint = if (isToolError) {
                    "「検索なしで再試行」するか、AI設定で検索グラウンディングをOFFにしてください。"
                } else {
                    "AI設定画面で検索グラウンディングをOFFにするか、モデルを変更して再試行してください。"
                },
                suggestOpenAiSettings = true,
                httpCode = 400,
                technicalDetail = raw,
                isGroundingRelated = isToolError,
                suggestRetryWithoutGrounding = isToolError,
            )
        }

        // 6. 500 / 502 / 504 / INTERNAL / DEADLINE_EXCEEDED
        if (httpCode in setOf(500, 502, 504) ||
            upper.contains("DEADLINE_EXCEEDED") ||
            upper.contains("INTERNAL") ||
            upper.contains("BAD GATEWAY") ||
            upper.contains("GATEWAY TIMEOUT")
        ) {
            val codeSuffix = if (httpCode != null) "（HTTP $httpCode）" else ""
            return AiFormattedError(
                title = "AIサーバーで一時的なエラーが発生しました$codeSuffix",
                cause = "サーバー側の処理エラーまたは応答タイムアウトが発生しました。",
                actionHint = "少し時間を置いてからもう一度再試行してください。",
                suggestOpenAiSettings = false,
                httpCode = httpCode,
                technicalDetail = raw,
            )
        }

        // 7. Network / Offline / DNS / Timeout
        if (upper.contains("UNKNOWNHOST") ||
            upper.contains("SOCKETTIMEOUT") ||
            upper.contains("TIMED OUT") ||
            upper.contains("TIMEOUT") ||
            upper.contains("CONNECTEXCEPTION") ||
            upper.contains("FAILED TO CONNECT") ||
            upper.contains("NETWORK") ||
            upper.contains("UNABLE TO RESOLVE HOST") ||
            upper.contains("SSL") ||
            raw.contains("タイムアウト") ||
            raw.contains("通信") ||
            raw.contains("オフライン")
        ) {
            return AiFormattedError(
                title = "ネットワークに接続できません",
                cause = "通信環境が不安定、またはオフライン状態です。",
                actionHint = "Wi-Fiやモバイル通信の接続状況を確認してから再試行してください。",
                suggestOpenAiSettings = false,
                httpCode = httpCode,
                technicalDetail = raw,
            )
        }

        // 8. JSON Parse / Empty Response
        if (upper.contains("JSON") ||
            upper.contains("PARSE") ||
            raw.contains("パース") ||
            raw.contains("解析") ||
            raw.contains("形式") ||
            raw.contains("空の応答") ||
            raw.contains("読み取れ")
        ) {
            return AiFormattedError(
                title = "AIの応答を読み取れませんでした",
                cause = "AIから返されたスペックデータの形式が不完全、または空でした。",
                actionHint = "再試行するか、機種名・型番をもう少し具体的に入力してお試しください。",
                suggestOpenAiSettings = false,
                httpCode = httpCode,
                technicalDetail = raw,
            )
        }

        // 9. Generic fallback
        val codeSuffix = if (httpCode != null) "（HTTP $httpCode）" else ""
        return AiFormattedError(
            title = "スペックを取得できませんでした$codeSuffix",
            cause = "一時的な通信エラーまたはAI設定の問題により取得に失敗しました。",
            actionHint = "通信環境やAI設定を確認のうえ、もう一度お試しください。",
            suggestOpenAiSettings = true,
            httpCode = httpCode,
            technicalDetail = raw,
        )
    }

    private fun extractHttpCode(raw: String): Int? {
        val match = HTTP_CODE_REGEX.find(raw) ?: return null
        val group = match.groupValues.drop(1).firstOrNull { it.isNotBlank() } ?: return null
        return group.toIntOrNull()?.takeIf { it in 400..599 }
    }
}
