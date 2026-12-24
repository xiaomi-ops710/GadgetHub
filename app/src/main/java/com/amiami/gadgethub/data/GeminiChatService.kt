package com.amiami.gadgethub.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class GeminiChatInlineImage(
    val mimeType: String = "image/jpeg",
    val base64Data: String,
)

data class GeminiChatTurn(
    val role: String, // "user" or "model"
    val text: String,
    val inlineImages: List<GeminiChatInlineImage> = emptyList(),
)

data class GeminiChatReply(
    val answerText: String,
    val thoughtText: String = "",
    val sources: List<AiChatSourceLink> = emptyList(),
    val fallbackNotice: String? = null,
    val resolvedModelId: String = "",
    val didFallbackToFlashLite: Boolean = false,
)

/**
 * Multi-turn Gemini REST API chat client (`generativelanguage.googleapis.com/v1beta`).
 *
 * - Reuses `x-goog-api-key` header and error formatting/masking from [GeminiSpecService]
 * - Connects in 15s / reads in 45s with immediate cancellation disconnect
 * - Requests `thinkingConfig.includeThoughts = true` and falls back ONCE without it on HTTP 400
 * - Supports `google_search` grounding with a single bounded fallback on HTTP 429/400 (no infinite retries)
 * - Performs a single bounded fallback to `3.5 Flash-Lite` when the active model fails or returns empty
 */
object GeminiChatService {
    private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta"
    private const val CONNECT_TIMEOUT_MS = 15_000
    private const val READ_TIMEOUT_MS = 45_000
    private const val MAX_RESPONSE_BYTES = 4 * 1024 * 1024
    const val MAX_HISTORY_TURNS = 18

    private val BASE_SYSTEM_INSTRUCTION = """
        あなたは「ガジェットハブ」アプリ内の、スマートフォン・タブレット・周辺機器に詳しい日本語のガジェット専門アシスタントです。
        以下のルールに従って、分かりやすく簡潔かつ実践的に回答してください。
        - 回答は日本語で行い、見出し・箇条書き・太字を適度に使って読みやすく整理する。
        - 日本国内での利用に関わる違い（FeliCa／おサイフケータイ対応の有無、ドコモn79など日本キャリア向け対応バンド差、技適、eSIM／物理SIM構成）が関係する機種では簡潔に触れる。
        - 最新の価格・発売日・在庫・キャリア割引など変動する情報は、検索結果で裏付けがない限り「目安」「変動する可能性があります」と明記し、不確かな数値を断定しない。
        - 添付画像がある場合は、写っている端末や設定画面・スペック表記を丁寧に読み取って回答に活かす。
    """.trimIndent()

    suspend fun sendChat(
        apiKey: String,
        modelId: String,
        turns: List<GeminiChatTurn>,
        useGrounding: Boolean,
        ownedDevicesContext: String = "",
        thinkingLevel: GeminiThinkingLevel = GeminiThinkingLevel.AUTO,
        fallbackModelId: String = GeminiModelPolicy.DEFAULT_FALLBACK_MODEL_ID,
        onStatusStage: (String) -> Unit = {},
    ): Result<GeminiChatReply> = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        val cleanModel = modelId.trim().removePrefix("models/")
            .ifBlank { GeminiModelPolicy.DEFAULT_FALLBACK_MODEL_ID }
        val cleanFallback = fallbackModelId.trim().removePrefix("models/")
            .ifBlank { GeminiModelPolicy.DEFAULT_FALLBACK_MODEL_ID }
        if (cleanKey.isEmpty()) {
            return@withContext Result.failure(IllegalStateException("設定画面でGemini APIキーを入力してください"))
        }
        if (turns.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("質問を入力してください"))
        }

        data class ChatAttemptOutcome(
            val result: Result<GeminiChatReply>,
            val lastHttpCode: Int?,
            val groundingDropped: Boolean,
        )

        suspend fun attemptWithModel(
            activeModel: String,
            allowGrounding: Boolean,
        ): ChatAttemptOutcome {
            var lastHttpCode: Int? = null
            var groundingDropped = false
            return try {
                currentCoroutineContext().ensureActive()
                val encodedModel = URLEncoder.encode(activeModel, Charsets.UTF_8.name())
                val endpoint = "$BASE_URL/models/$encodedModel:generateContent"

                var includeThoughts = true
                var groundingActive = allowGrounding
                var triedDropThoughts = false
                var triedDropGrounding = false
                val notices = mutableListOf<String>()

                var response: HttpResponse
                while (true) {
                    currentCoroutineContext().ensureActive()
                    val payload = buildChatRequestJson(
                        turns = turns.takeLast(MAX_HISTORY_TURNS),
                        useGrounding = groundingActive,
                        includeThoughts = includeThoughts,
                        ownedDevicesContext = ownedDevicesContext,
                        thinkingLevel = thinkingLevel,
                    )
                    response = executeHttp(
                        url = endpoint,
                        apiKey = cleanKey,
                        jsonBody = payload.toString(),
                    )
                    lastHttpCode = response.statusCode
                    currentCoroutineContext().ensureActive()

                    if (response.statusCode in 200..299) {
                        break
                    }

                    val errDetail = GeminiSpecService.parseApiErrorDetail(response.body, cleanKey)
                    val lowerMsg = errDetail.message.lowercase()
                    val mentionsThinking = lowerMsg.contains("thinking") || lowerMsg.contains("includethoughts")

                    if (includeThoughts && !triedDropThoughts && response.statusCode == 400 &&
                        (mentionsThinking || !groundingActive)
                    ) {
                        triedDropThoughts = true
                        includeThoughts = false
                        continue
                    }

                    if (!triedDropGrounding && AiGroundingFallbackPolicy.shouldFallbackWithoutGrounding(
                            usedGrounding = groundingActive,
                            httpStatusCode = response.statusCode,
                            errorBody = response.body,
                        )
                    ) {
                        triedDropGrounding = true
                        groundingDropped = true
                        groundingActive = false
                        if (includeThoughts && !triedDropThoughts && response.statusCode == 400 && mentionsThinking) {
                            triedDropThoughts = true
                            includeThoughts = false
                        }
                        onStatusStage("検索なしで再取得しています…")
                        notices += AiGroundingFallbackPolicy.GROUNDING_FALLBACK_NOTICE
                        continue
                    }

                    if (includeThoughts && !triedDropThoughts && response.statusCode == 400) {
                        triedDropThoughts = true
                        includeThoughts = false
                        continue
                    }

                    throw IllegalStateException(
                        GeminiSpecService.formatHttpError(
                            statusCode = response.statusCode,
                            responseBody = response.body,
                            target = activeModel,
                            apiKeyToMask = cleanKey,
                        ),
                    )
                }

                val parsed = parseChatResponseJson(response.body)
                    ?: throw IllegalStateException("AIからの応答が空でした。表現を変えるか別のモデルでお試しください。")

                ChatAttemptOutcome(
                    result = Result.success(
                        parsed.copy(
                            sources = if (groundingActive) parsed.sources else emptyList(),
                            fallbackNotice = notices.firstOrNull(),
                            resolvedModelId = activeModel,
                        ),
                    ),
                    lastHttpCode = response.statusCode,
                    groundingDropped = groundingDropped,
                )
            } catch (ce: CancellationException) {
                throw ce
            } catch (err: Throwable) {
                val sanitized = GeminiSpecService.sanitizeErrorText(err.message.orEmpty(), cleanKey)
                ChatAttemptOutcome(
                    result = Result.failure(
                        IllegalStateException(
                            sanitized.ifBlank { "AI通信エラー（${err::class.java.simpleName}）" },
                        ),
                    ),
                    lastHttpCode = lastHttpCode,
                    groundingDropped = groundingDropped,
                )
            }
        }

        val firstOutcome = attemptWithModel(
            activeModel = cleanModel,
            allowGrounding = useGrounding,
        )
        if (firstOutcome.result.isSuccess) return@withContext firstOutcome.result

        val firstErrorMsg = firstOutcome.result.exceptionOrNull()?.message.orEmpty()
        val canFallback = GeminiModelPolicy.shouldFallbackToFlashLite(
            currentModelId = cleanModel,
            fallbackModelId = cleanFallback,
            httpStatusCode = firstOutcome.lastHttpCode,
            errorMessage = firstErrorMsg,
            isEmptyOrUnusableResponse = firstOutcome.lastHttpCode in 200..299,
        )
        if (!canFallback) return@withContext firstOutcome.result

        val allowGroundingOnFallback = AiGroundingFallbackPolicy.allowGroundingOnModelFallback(
            initialGroundingRequested = useGrounding,
            groundingAlreadyFailed = firstOutcome.groundingDropped,
        )
        onStatusStage("${GeminiModelPolicy.FALLBACK_DISPLAY_NAME} に切り替えて再取得中…")
        val retryOutcome = attemptWithModel(
            activeModel = cleanFallback,
            allowGrounding = allowGroundingOnFallback,
        )
        val combinedGroundingDropped = firstOutcome.groundingDropped || retryOutcome.groundingDropped
        retryOutcome.result.map { reply ->
            reply.copy(
                sources = if (combinedGroundingDropped) emptyList() else reply.sources,
                fallbackNotice = AiGroundingFallbackPolicy.composeFallbackNotice(
                    groundingDropped = combinedGroundingDropped,
                    switchedToFlashLite = true,
                    fallbackModelId = cleanFallback,
                ),
                resolvedModelId = cleanFallback,
                didFallbackToFlashLite = true,
            )
        }
    }

    /**
     * Pure request builder (unit-testable).
     */
    fun buildChatRequestJson(
        turns: List<GeminiChatTurn>,
        useGrounding: Boolean,
        includeThoughts: Boolean,
        ownedDevicesContext: String = "",
        thinkingLevel: GeminiThinkingLevel = GeminiThinkingLevel.AUTO,
    ): JSONObject {
        val systemText = buildString {
            append(BASE_SYSTEM_INSTRUCTION)
            if (ownedDevicesContext.isNotBlank()) {
                append("\n\n")
                append(ownedDevicesContext)
            }
        }

        val contentsArray = JSONArray()
        turns.forEach { turn ->
            val parts = JSONArray()
            turn.inlineImages.forEach { img ->
                if (img.base64Data.isNotBlank()) {
                    parts.put(
                        JSONObject().put(
                            "inline_data",
                            JSONObject().apply {
                                put("mime_type", img.mimeType)
                                put("data", img.base64Data)
                            },
                        ),
                    )
                }
            }
            val cleanText = turn.text.trim()
            if (cleanText.isNotEmpty()) {
                parts.put(JSONObject().put("text", cleanText))
            } else if (parts.length() > 0) {
                parts.put(JSONObject().put("text", "添付した画像について教えてください。"))
            }
            if (parts.length() > 0) {
                contentsArray.put(
                    JSONObject().apply {
                        put("role", if (turn.role == AiChatMessageEntity.ROLE_MODEL) "model" else "user")
                        put("parts", parts)
                    },
                )
            }
        }

        return JSONObject().apply {
            put(
                "system_instruction",
                JSONObject().put(
                    "parts",
                    JSONArray().put(JSONObject().put("text", systemText)),
                ),
            )
            put("contents", contentsArray)
            if (useGrounding) {
                put("tools", JSONArray().put(JSONObject().put("google_search", JSONObject())))
            }
            val genConfig = JSONObject().apply {
                put("temperature", 0.7)
                if (includeThoughts) {
                    val thinkingObj = JSONObject().apply {
                        put("includeThoughts", true)
                        thinkingLevel.thinkingBudget?.let { budget ->
                            put("thinkingBudget", budget)
                        }
                    }
                    put("thinkingConfig", thinkingObj)
                }
            }
            put("generationConfig", genConfig)
        }
    }

    /**
     * Pure response parser separating `thought: true` parts from final answer text
     * and extracting `groundingMetadata.groundingChunks` web sources (unit-testable).
     */
    fun parseChatResponseJson(responseBody: String): GeminiChatReply? {
        if (responseBody.isBlank()) return null
        val root = JSONObject(responseBody)
        val candidates = root.optJSONArray("candidates") ?: return null
        if (candidates.length() == 0) return null
        val firstCandidate = candidates.optJSONObject(0) ?: return null
        val content = firstCandidate.optJSONObject("content") ?: return null
        val parts = content.optJSONArray("parts") ?: return null

        val answerSb = StringBuilder()
        val thoughtSb = StringBuilder()

        for (i in 0 until parts.length()) {
            val part = parts.optJSONObject(i) ?: continue
            val text = part.optString("text", "")
            if (text.isEmpty()) continue
            val isThought = part.optBoolean("thought", false)
            if (isThought) {
                if (thoughtSb.isNotEmpty()) thoughtSb.append("\n")
                thoughtSb.append(text.trim())
            } else {
                answerSb.append(text)
            }
        }

        val answer = answerSb.toString().trim()
        if (answer.isEmpty()) return null

        val sources = extractGroundingSources(firstCandidate.optJSONObject("groundingMetadata"))
        return GeminiChatReply(
            answerText = answer,
            thoughtText = thoughtSb.toString().trim(),
            sources = sources,
        )
    }

    private fun extractGroundingSources(groundingMetadata: JSONObject?): List<AiChatSourceLink> {
        if (groundingMetadata == null) return emptyList()
        val chunks = groundingMetadata.optJSONArray("groundingChunks") ?: return emptyList()
        val seen = LinkedHashSet<String>()
        val result = mutableListOf<AiChatSourceLink>()
        for (i in 0 until chunks.length()) {
            val chunk = chunks.optJSONObject(i) ?: continue
            val web = chunk.optJSONObject("web") ?: continue
            val uri = web.optString("uri").trim()
            if (!(uri.startsWith("https://", ignoreCase = true) || uri.startsWith("http://", ignoreCase = true))) {
                continue
            }
            if (!seen.add(uri)) continue
            val title = web.optString("title").trim().ifBlank {
                runCatching { URL(uri).host.removePrefix("www.") }.getOrDefault(uri)
            }
            result += AiChatSourceLink(title = title, url = uri)
            if (result.size >= 6) break
        }
        return result
    }

    private data class HttpResponse(
        val statusCode: Int,
        val body: String,
    )

    private suspend fun executeHttp(
        url: String,
        apiKey: String,
        jsonBody: String,
    ): HttpResponse {
        val ctx = currentCoroutineContext()
        ctx.ensureActive()

        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            doOutput = true
            setRequestProperty("x-goog-api-key", apiKey)
            setRequestProperty("Accept", "application/json")
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
        }

        val cancelHandle = ctx[Job]?.invokeOnCompletion { cause ->
            if (cause is CancellationException) {
                runCatching { conn.disconnect() }
            }
        }

        try {
            conn.outputStream.use { out ->
                out.write(jsonBody.toByteArray(Charsets.UTF_8))
            }
            ctx.ensureActive()
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val bodyText = if (stream != null) {
                val out = ByteArrayOutputStream()
                val buf = ByteArray(8 * 1024)
                var total = 0
                stream.use { input ->
                    while (true) {
                        ctx.ensureActive()
                        val read = input.read(buf)
                        if (read == -1) break
                        val allowed = (MAX_RESPONSE_BYTES - total).coerceAtMost(read)
                        if (allowed > 0) {
                            out.write(buf, 0, allowed)
                            total += allowed
                        }
                        if (total >= MAX_RESPONSE_BYTES) break
                    }
                }
                out.toString(Charsets.UTF_8.name())
            } else {
                ""
            }
            ctx.ensureActive()
            return HttpResponse(code, bodyText)
        } finally {
            cancelHandle?.dispose()
            runCatching { conn.disconnect() }
        }
    }
}
