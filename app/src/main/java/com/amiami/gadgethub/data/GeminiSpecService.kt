package com.amiami.gadgethub.data

import com.amiami.gadgethub.util.ScoreAxis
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
import kotlin.math.roundToInt

data class GeminiModelOption(
    val id: String,
    val displayName: String,
    val description: String = "",
)

data class GeminiConnectionTestResult(
    val isSuccess: Boolean,
    val message: String,
    val isPartialWarning: Boolean = false,
)

data class AiDeviceSpecDraft(
    val name: String,
    val manufacturer: String = "",
    val category: DeviceCategory = DeviceCategory.SMARTPHONE,
    val osRom: String = "",
    val soc: String = "",
    val memoryStorage: String = "",
    val displaySpec: String = "",
    val battery: String = "",
    val charging: String = "",
    val speaker: String = "",
    val weight: String = "",
    val felicaSupport: String = "",
    val simInfo: String = "",
    val waterResistance: String = "",
    val cameraRear: String = "",
    val cameraFront: String = "",
    val bandNotes: String = "",
    val referencePrice: String = "",
    val colorName: String = "",
    val colorHex: Long = 0xFF3A6EA5L,
    val summaryMemo: String = "",
    val axisScores: Map<ScoreAxis, Int> = emptyMap(),
    val fallbackNotice: String? = null,
) {
    fun toCompareSpecDraft(): CompareSpecDraft = CompareSpecDraft(
        name = name,
        displaySpec = displaySpec,
        soc = soc,
        memoryStorage = memoryStorage,
        battery = battery,
        charging = charging,
        weight = weight,
        felicaSupport = felicaSupport,
        speaker = speaker,
        osRom = osRom,
        referencePrice = referencePrice,
        simInfo = listOfNotNull(
            simInfo.takeIf { it.isNotBlank() },
            bandNotes.takeIf { it.isNotBlank() && !simInfo.contains(it, ignoreCase = true) },
        ).joinToString(" / "),
        waterResistance = waterResistance,
        cameraRear = cameraRear,
        cameraFront = cameraFront,
        notes = summaryMemo,
    )

    fun mergeIntoDevice(
        base: DeviceEntity,
        overwriteAll: Boolean,
    ): DeviceEntity {
        fun pick(existing: String, incoming: String): String {
            val cleanIn = incoming.trim()
            if (cleanIn.isBlank()) return existing
            val existingMissing = existing.isBlank() || existing == "未確認" || existing == "要確認"
            return if (overwriteAll || existingMissing) cleanIn else existing
        }

        val simMerged = listOfNotNull(
            simInfo.takeIf { it.isNotBlank() },
            bandNotes.takeIf { it.isNotBlank() && !simInfo.contains(it, ignoreCase = true) },
        ).joinToString(" / ")

        return base.copy(
            name = base.name.ifBlank { name },
            manufacturer = pick(base.manufacturer, manufacturer),
            category = if (overwriteAll && base.categoryEnum != DeviceCategory.CANDIDATE) category.name else base.category,
            osRom = pick(base.osRom, osRom),
            soc = pick(base.soc, soc),
            memoryStorage = pick(base.memoryStorage, memoryStorage),
            displaySpec = pick(base.displaySpec, displaySpec),
            battery = pick(base.battery, battery),
            charging = pick(base.charging, charging),
            speaker = pick(base.speaker, speaker),
            weight = pick(base.weight, weight),
            felicaSupport = pick(base.felicaSupport, felicaSupport),
            simInfo = pick(base.simInfo, simMerged),
            waterResistance = pick(base.waterResistance, waterResistance),
            cameraRear = pick(base.cameraRear, cameraRear),
            cameraFront = pick(base.cameraFront, cameraFront),
            referencePrice = pick(base.referencePrice, referencePrice),
            colorName = pick(base.colorName, colorName),
            colorHex = if (overwriteAll || base.colorHex == 0xFF3A6EA5L) colorHex else base.colorHex,
            freeMemo = pick(base.freeMemo, summaryMemo),
            isAiDraft = true,
            updatedAt = System.currentTimeMillis(),
        )
    }
}

/**
 * Direct Gemini REST API client (`generativelanguage.googleapis.com/v1beta`) authenticated via
 * the user-entered `x-goog-api-key` header.
 *
 * Never logs or exposes the API key in exceptions or user-facing error messages.
 */
object GeminiSpecService {
    private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta"
    private const val CONNECT_TIMEOUT_MS = 15_000
    private const val READ_TIMEOUT_MS = 30_000
    private const val MAX_RESPONSE_BYTES = 2 * 1024 * 1024

    val suggestedModelHints = listOf(
        "gemini-2.5-flash",
        "gemini-2.5-flash-lite",
        "gemini-2.5-pro",
    )

    suspend fun listAvailableModels(apiKey: String): Result<List<GeminiModelOption>> =
        withContext(Dispatchers.IO) {
            val cleanKey = apiKey.trim()
            if (cleanKey.isEmpty()) {
                return@withContext Result.failure(IllegalStateException("設定でAPIキーを入力してください"))
            }

            try {
                val response = executeHttp(
                    url = "$BASE_URL/models?pageSize=100",
                    method = "GET",
                    apiKey = cleanKey,
                    jsonBody = null,
                )
                if (response.statusCode !in 200..299) {
                    throw IllegalStateException(
                        formatHttpError(
                            statusCode = response.statusCode,
                            responseBody = response.body,
                            target = "モデル一覧",
                            apiKeyToMask = cleanKey,
                        ),
                    )
                }
                Result.success(parseAvailableModelsJson(response.body))
            } catch (ce: CancellationException) {
                throw ce
            } catch (err: Throwable) {
                Result.failure(err)
            }
        }

    /**
     * Tests the exact configured `generateContent` endpoint + model ID.
     * When `useGrounding` is ON, diagnoses BOTH plain generation and `google_search` grounding
     * separately so quota/support differences are immediately visible.
     */
    suspend fun testConnection(
        apiKey: String,
        modelId: String,
        useGrounding: Boolean = false,
    ): GeminiConnectionTestResult = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        val cleanModel = modelId.trim().removePrefix("models/")
        if (cleanKey.isEmpty()) {
            return@withContext GeminiConnectionTestResult(false, "APIキーが未入力です")
        }
        if (cleanModel.isEmpty()) {
            return@withContext GeminiConnectionTestResult(false, "モデルIDを入力してください")
        }

        val encodedModel = URLEncoder.encode(cleanModel, Charsets.UTF_8.name())
        val endpoint = "$BASE_URL/models/$encodedModel:generateContent"

        val plainPayload = JSONObject().apply {
            put(
                "contents",
                JSONArray().put(
                    JSONObject().apply {
                        put("parts", JSONArray().put(JSONObject().put("text", "OKとだけ返答してください。")))
                    },
                ),
            )
            put("generationConfig", JSONObject().put("maxOutputTokens", 16))
        }

        runCatching {
            val plainResp = executeHttp(
                url = endpoint,
                method = "POST",
                apiKey = cleanKey,
                jsonBody = plainPayload.toString(),
            )
            if (plainResp.statusCode !in 200..299) {
                val detail = formatHttpError(
                    statusCode = plainResp.statusCode,
                    responseBody = plainResp.body,
                    target = cleanModel,
                    apiKeyToMask = cleanKey,
                )
                return@runCatching GeminiConnectionTestResult(
                    isSuccess = false,
                    message = "通常生成エラー: $detail",
                )
            }

            if (!useGrounding) {
                return@runCatching GeminiConnectionTestResult(
                    isSuccess = true,
                    message = "通常生成: OK（$cleanModel）※検索補完はOFF",
                )
            }

            val groundingPayload = JSONObject().apply {
                put(
                    "contents",
                    JSONArray().put(
                        JSONObject().apply {
                            put("parts", JSONArray().put(JSONObject().put("text", "現在の西暦年を4桁の数字のみで答えてください。")))
                        },
                    ),
                )
                put("tools", JSONArray().put(JSONObject().put("google_search", JSONObject())))
                put("generationConfig", JSONObject().put("maxOutputTokens", 24))
            }

            val groundingResp = executeHttp(
                url = endpoint,
                method = "POST",
                apiKey = cleanKey,
                jsonBody = groundingPayload.toString(),
            )

            if (groundingResp.statusCode in 200..299) {
                GeminiConnectionTestResult(
                    isSuccess = true,
                    message = "通常生成: OK / 検索補完(google_search): OK（$cleanModel）",
                )
            } else {
                val detail = formatHttpError(
                    statusCode = groundingResp.statusCode,
                    responseBody = groundingResp.body,
                    target = "$cleanModel (検索補完)",
                    apiKeyToMask = cleanKey,
                )
                GeminiConnectionTestResult(
                    isSuccess = true,
                    isPartialWarning = true,
                    message = "通常生成: OK（$cleanModel）\n検索補完: $detail\n→ 検索補完OFFで安定利用できます（ONでも自動で通常生成へ切替）",
                )
            }
        }.getOrElse { err ->
            if (err is CancellationException) throw err
            val reason = sanitizeErrorText(err.message.orEmpty(), cleanKey).take(80)
            GeminiConnectionTestResult(
                isSuccess = false,
                message = "通信エラー（${err::class.java.simpleName}${if (reason.isNotBlank()) ": $reason" else ""}）",
            )
        }
    }

    suspend fun fetchDeviceSpec(
        apiKey: String,
        modelId: String,
        deviceName: String,
        useGrounding: Boolean,
        onStageChange: (String) -> Unit = {},
    ): Result<AiDeviceSpecDraft> = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        val cleanModel = modelId.trim().removePrefix("models/").ifBlank { "gemini-2.5-flash" }
        val targetDevice = deviceName.trim()
        if (cleanKey.isEmpty()) {
            return@withContext Result.failure(IllegalStateException("設定画面でGemini APIキーを入力してください"))
        }
        if (targetDevice.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("機種名を入力してください"))
        }

        try {
            currentCoroutineContext().ensureActive()
            onStageChange("スペックを取得しています…")

            val encodedModel = URLEncoder.encode(cleanModel, Charsets.UTF_8.name())
            val endpoint = "$BASE_URL/models/$encodedModel:generateContent"

            // Avoid combining google_search with responseMimeType=application/json on initial call,
            // since Gemini REST v1beta frequently rejects that combo with HTTP 400 (wasting RPM quota).
            val firstPayload = buildSpecRequestJson(
                deviceName = targetDevice,
                useGrounding = useGrounding,
                enforceJsonMimeType = !useGrounding,
            )
            var response = executeHttp(
                url = endpoint,
                method = "POST",
                apiKey = cleanKey,
                jsonBody = firstPayload.toString(),
            )
            currentCoroutineContext().ensureActive()
            var fallbackNotice: String? = null

            // Single safe fallback: if google_search returns 429 (grounding quota) or 400 (unsupported),
            // retry ONCE without google_search (never loops or retries more than once).
            if (useGrounding && (response.statusCode == 429 || response.statusCode == 400)) {
                val firstCode = response.statusCode
                val firstApiErr = parseApiErrorDetail(response.body, cleanKey)
                val shortReason = firstApiErr.status.ifBlank { "HTTP $firstCode" }
                onStageChange("検索なしで再取得しています…")

                val fallbackPayload = buildSpecRequestJson(
                    deviceName = targetDevice,
                    useGrounding = false,
                    enforceJsonMimeType = true,
                )
                response = executeHttp(
                    url = endpoint,
                    method = "POST",
                    apiKey = cleanKey,
                    jsonBody = fallbackPayload.toString(),
                )
                currentCoroutineContext().ensureActive()
                if (response.statusCode in 200..299) {
                    fallbackNotice = "検索補完が制限（HTTP $firstCode / $shortReason）のため、検索なしで取得しました"
                }
            }

            if (response.statusCode !in 200..299) {
                throw IllegalStateException(
                    formatHttpError(
                        statusCode = response.statusCode,
                        responseBody = response.body,
                        target = cleanModel,
                        apiKeyToMask = cleanKey,
                    ),
                )
            }

            onStageChange("スペックを整理しています…")
            val textOutput = extractCandidateText(response.body)
                ?: throw IllegalStateException("AIからの応答が空でした。別のモデルまたは手動入力をお試しください。")

            Result.success(
                parseSpecDraftJson(textOutput, targetDevice).copy(fallbackNotice = fallbackNotice),
            )
        } catch (ce: CancellationException) {
            throw ce
        } catch (err: Throwable) {
            val sanitized = sanitizeErrorText(err.message.orEmpty(), cleanKey)
            Result.failure(
                IllegalStateException(
                    sanitized.ifBlank { "AI通信エラー（${err::class.java.simpleName}）" },
                ),
            )
        }
    }

    /**
     * Pure JSON parser for `GET /v1beta/models` response (unit-testable).
     */
    fun parseAvailableModelsJson(rawJson: String): List<GeminiModelOption> {
        if (rawJson.isBlank()) return emptyList()
        val root = JSONObject(rawJson)
        val array = root.optJSONArray("models") ?: return emptyList()
        val list = mutableListOf<GeminiModelOption>()

        for (i in 0 until array.length()) {
            val item = array.optJSONObject(i) ?: continue
            val methods = item.optJSONArray("supportedGenerationMethods") ?: continue
            var supportsGenerate = false
            for (m in 0 until methods.length()) {
                if (methods.optString(m) == "generateContent") {
                    supportsGenerate = true
                    break
                }
            }
            if (!supportsGenerate) continue

            val rawName = item.optString("name").trim()
            val id = rawName.removePrefix("models/")
            if (id.isBlank() || !id.contains("gemini", ignoreCase = true)) continue
            val displayName = item.optString("displayName").trim().ifBlank { id }
            val description = item.optString("description").trim()
            list += GeminiModelOption(id = id, displayName = displayName, description = description)
        }

        return list.sortedWith(
            compareByDescending<GeminiModelOption> { it.id.contains("flash", ignoreCase = true) }
                .thenByDescending { it.id },
        )
    }

    /**
     * Extracts and parses device spec JSON even when wrapped in ```json ... ``` markdown fences,
     * surrounded by grounding prose, or containing mixed numeric/boolean/null JSON fields.
     */
    fun parseSpecDraftJson(rawText: String, fallbackName: String): AiDeviceSpecDraft {
        val jsonSlice = extractJsonObjectSlice(rawText)
            ?: throw IllegalStateException("AIの応答をスペック形式に変換できませんでした")

        val obj = runCatching { JSONObject(jsonSlice) }.getOrElse {
            throw IllegalStateException("AIの応答JSONの解析に失敗しました")
        }
        val resolvedName = safeOptString(obj, "name").ifBlank { fallbackName }
        val categoryStr = safeOptString(obj, "category").uppercase()
        val category = when {
            categoryStr.contains("TABLET") || categoryStr.contains("タブレット") -> DeviceCategory.TABLET
            else -> DeviceCategory.SMARTPHONE
        }

        val hexRaw = safeOptString(obj, "colorHex")
        val parsedHex = parseHexColorOrDefault(hexRaw, 0xFF3A6EA5L)

        val scoresObj = obj.optJSONObject("scores")
        val scores = mutableMapOf<ScoreAxis, Int>()
        if (scoresObj != null) {
            mapOf(
                ScoreAxis.FELICA to listOf("felica"),
                ScoreAxis.FLAT_DISPLAY to listOf("flatDisplay", "display"),
                ScoreAxis.SPEAKER to listOf("speaker"),
                ScoreAxis.PERFORMANCE to listOf("performance"),
                ScoreAxis.BATTERY_CHARGING to listOf("batteryCharging", "battery", "charging"),
                ScoreAxis.SIZE_WEIGHT to listOf("sizeWeight", "lightness", "weight"),
                ScoreAxis.LONG_UPDATES to listOf("longUpdates", "updates"),
                ScoreAxis.VALUE_PRICE to listOf("valuePrice", "value"),
            ).forEach { (axis, keys) ->
                val v = safeOptScore(scoresObj, *keys.toTypedArray())
                if (v in 1..5) scores[axis] = v
            }
        }

        val rawBattery = safeOptString(obj, "battery")
        val normalizedBattery = if (rawBattery.isNotBlank() && rawBattery.all { it.isDigit() }) {
            "${rawBattery}mAh"
        } else {
            rawBattery
        }
        val rawWeight = safeOptString(obj, "weight")
        val normalizedWeight = if (rawWeight.isNotBlank() && rawWeight.all { it.isDigit() || it == '.' }) {
            "${rawWeight}g"
        } else {
            rawWeight
        }

        return AiDeviceSpecDraft(
            name = resolvedName,
            manufacturer = safeOptString(obj, "manufacturer"),
            category = category,
            osRom = safeOptString(obj, "osRom"),
            soc = safeOptString(obj, "soc"),
            memoryStorage = safeOptString(obj, "memoryStorage"),
            displaySpec = safeOptString(obj, "displaySpec"),
            battery = normalizedBattery,
            charging = safeOptString(obj, "charging"),
            speaker = safeOptString(obj, "speaker"),
            weight = normalizedWeight,
            felicaSupport = safeOptString(obj, "felicaSupport"),
            simInfo = safeOptString(obj, "simInfo"),
            waterResistance = safeOptString(obj, "waterResistance"),
            cameraRear = safeOptString(obj, "cameraRear"),
            cameraFront = safeOptString(obj, "cameraFront"),
            bandNotes = safeOptString(obj, "bandNotes"),
            referencePrice = safeOptString(obj, "referencePrice"),
            colorName = safeOptString(obj, "colorName"),
            colorHex = parsedHex,
            summaryMemo = safeOptString(obj, "summaryMemo"),
            axisScores = scores,
        )
    }

    private fun safeOptString(obj: JSONObject, key: String): String {
        if (!obj.has(key) || obj.isNull(key)) return ""
        val raw = obj.opt(key) ?: return ""
        return when (raw) {
            JSONObject.NULL -> ""
            is String -> {
                val trimmed = raw.trim()
                if (trimmed.equals("null", ignoreCase = true) || trimmed.equals("undefined", ignoreCase = true)) {
                    ""
                } else {
                    trimmed
                }
            }
            is Boolean -> if (raw) "対応" else "非対応"
            is Int, is Long -> raw.toString()
            is Double -> {
                if (raw.isNaN() || raw.isInfinite()) {
                    ""
                } else if (raw == raw.toLong().toDouble()) {
                    raw.toLong().toString()
                } else {
                    raw.toString()
                }
            }
            is Number -> raw.toString()
            is JSONArray -> buildList {
                for (i in 0 until raw.length()) {
                    val elem = raw.opt(i)
                    if (elem != null && elem != JSONObject.NULL) {
                        val s = elem.toString().trim()
                        if (s.isNotEmpty() && !s.equals("null", ignoreCase = true)) add(s)
                    }
                }
            }.joinToString(" / ")
            else -> ""
        }
    }

    private fun safeOptScore(scoresObj: JSONObject, vararg keys: String): Int {
        for (k in keys) {
            if (!scoresObj.has(k) || scoresObj.isNull(k)) continue
            val value = scoresObj.opt(k) ?: continue
            val parsed: Int? = when (value) {
                is Int -> value
                is Long -> value.toInt()
                is Double -> if (value.isNaN() || value.isInfinite()) null else value.roundToInt()
                is Number -> value.toDouble().roundToInt()
                is String -> value.trim().toDoubleOrNull()?.roundToInt()
                else -> null
            }
            if (parsed != null && parsed > 0) return parsed.coerceIn(1, 5)
        }
        return -1
    }

    private fun buildSpecRequestJson(
        deviceName: String,
        useGrounding: Boolean,
        enforceJsonMimeType: Boolean,
    ): JSONObject {
        val prompt = """
            あなたはガジェット・スマートフォン/タブレットのスペック整理アシスタントです。
            機種名「$deviceName」の代表的な公開スペックを、自然な日本語で以下の厳密なJSONオブジェクト1つのみで出力してください。
            不確かな項目は空文字 "" にするか末尾に「（目安）」を付けてください。余計な前置きや解説は不要です。

            {
              "name": "正式な機種名",
              "manufacturer": "メーカー名",
              "category": "SMARTPHONE または TABLET",
              "osRom": "OSの目安（例: Android 15 / iOS 18）",
              "soc": "SoC名（例: Snapdragon 8 Elite）",
              "memoryStorage": "代表的なRAM/ストレージ構成（例: 12GB / 256GB）",
              "displaySpec": "画面サイズ・リフレッシュレート・フラット/エッジ有無（例: 6.3型 120Hz フラットOLED）",
              "battery": "電池容量（例: 4700mAh）",
              "charging": "充電仕様（例: 有線27W / ワイヤレス対応）",
              "speaker": "スピーカー特徴（例: ステレオスピーカー）",
              "weight": "重さ（例: 199g）",
              "felicaSupport": "対応 / 非対応 / 地域により異なる",
              "simInfo": "eSIM/SIM構成目安（例: nanoSIM + eSIM対応）",
              "waterResistance": "防水防塵等級（例: IP68）",
              "cameraRear": "背面カメラ構成（例: 50MP + 8MP + 2MP）",
              "cameraFront": "前面カメラ画素数（例: 32MP）",
              "bandNotes": "日本の対応バンド備考（例: n79対応など。不明なら空文字）",
              "referencePrice": "日本参考価格目安（例: 約128,900円）",
              "colorName": "代表カラー名（日本語）",
              "colorHex": "#RRGGBB形式の代表カラー",
              "summaryMemo": "特徴を60文字以内で簡潔に",
              "scores": {
                "felica": 1〜5の整数,
                "flatDisplay": 1〜5の整数,
                "speaker": 1〜5の整数,
                "performance": 1〜5の整数,
                "batteryCharging": 1〜5の整数,
                "sizeWeight": 1〜5の整数,
                "longUpdates": 1〜5の整数,
                "valuePrice": 1〜5の整数
              }
            }
        """.trimIndent()

        return JSONObject().apply {
            put(
                "contents",
                JSONArray().put(
                    JSONObject().apply {
                        put("parts", JSONArray().put(JSONObject().put("text", prompt)))
                    },
                ),
            )
            if (useGrounding) {
                put("tools", JSONArray().put(JSONObject().put("google_search", JSONObject())))
            }
            val genConfig = JSONObject().apply {
                put("temperature", 0.2)
                if (enforceJsonMimeType) {
                    put("responseMimeType", "application/json")
                }
            }
            put("generationConfig", genConfig)
        }
    }

    private fun extractCandidateText(responseBody: String): String? {
        val root = JSONObject(responseBody)
        val candidates = root.optJSONArray("candidates") ?: return null
        if (candidates.length() == 0) return null
        val content = candidates.optJSONObject(0)?.optJSONObject("content") ?: return null
        val parts = content.optJSONArray("parts") ?: return null
        val sb = StringBuilder()
        for (i in 0 until parts.length()) {
            val text = parts.optJSONObject(i)?.optString("text").orEmpty()
            if (text.isNotBlank()) sb.append(text)
        }
        return sb.toString().trim().takeIf { it.isNotBlank() }
    }

    private fun extractJsonObjectSlice(raw: String): String? {
        val fencedRegex = Regex("""```(?:json)?\s*([\s\S]*?)```""", RegexOption.IGNORE_CASE)
        for (match in fencedRegex.findAll(raw)) {
            val candidate = findFirstValidJsonObject(match.groupValues[1])
            if (candidate != null) return candidate
        }

        val stripped = raw
            .trim()
            .replace(Regex("""```(?:json)?""", RegexOption.IGNORE_CASE), "")
            .replace("```", "")
            .trim()

        findFirstValidJsonObject(stripped)?.let { return it }

        val firstBrace = stripped.indexOf('{')
        val lastBrace = stripped.lastIndexOf('}')
        if (firstBrace != -1 && lastBrace > firstBrace) {
            return stripped.substring(firstBrace, lastBrace + 1)
        }
        return null
    }

    /**
     * Brace-depth-aware scanner respecting JSON string quotes and escape sequences.
     * Skips non-JSON prose braces (e.g. `{note}`) and returns the first parseable JSONObject slice.
     */
    private fun findFirstValidJsonObject(text: String): String? {
        var startIdx = -1
        var depth = 0
        var inString = false
        var escaped = false

        for (i in text.indices) {
            val ch = text[i]
            if (inString) {
                if (escaped) {
                    escaped = false
                } else if (ch == '\\') {
                    escaped = true
                } else if (ch == '"') {
                    inString = false
                }
                continue
            }
            when (ch) {
                '"' -> inString = true
                '{' -> {
                    if (depth == 0) startIdx = i
                    depth++
                }
                '}' -> {
                    if (depth > 0) {
                        depth--
                        if (depth == 0 && startIdx != -1) {
                            val slice = text.substring(startIdx, i + 1)
                            if (runCatching { JSONObject(slice) }.isSuccess) {
                                return slice
                            }
                            startIdx = -1
                        }
                    }
                }
            }
        }
        return null
    }

    private fun parseHexColorOrDefault(raw: String, fallback: Long): Long {
        val cleaned = raw.trim().removePrefix("#").removePrefix("0x").removePrefix("0X")
        return when (cleaned.length) {
            6 -> cleaned.toLongOrNull(16)?.let { 0xFF000000L or it } ?: fallback
            8 -> cleaned.toLongOrNull(16) ?: fallback
            else -> fallback
        }
    }

    data class ApiErrorDetail(
        val status: String,
        val message: String,
    )

    private val API_KEY_PATTERN = Regex("""AIza[0-9A-Za-z\-_]{10,}""")

    /**
     * Parses `error.status` and `error.message` from Gemini REST error JSON while masking any API key.
     */
    fun parseApiErrorDetail(responseBody: String, apiKeyToMask: String = ""): ApiErrorDetail {
        if (responseBody.isBlank()) return ApiErrorDetail("", "")
        return runCatching {
            val errObj = JSONObject(responseBody).optJSONObject("error")
            val status = errObj?.optString("status")?.trim().orEmpty()
            val rawMsg = errObj?.optString("message")?.trim().orEmpty()
            ApiErrorDetail(
                status = sanitizeErrorText(status, apiKeyToMask).take(40),
                message = sanitizeErrorText(rawMsg, apiKeyToMask)
                    .replace('\n', ' ')
                    .replace(Regex("""\s+"""), " ")
                    .take(120),
            )
        }.getOrDefault(ApiErrorDetail("", ""))
    }

    /**
     * Formats HTTP status + masked Gemini API error.status / error.message into a concise UI string.
     */
    fun formatHttpError(
        statusCode: Int,
        responseBody: String,
        target: String,
        apiKeyToMask: String = "",
    ): String {
        val detail = parseApiErrorDetail(responseBody, apiKeyToMask)
        val header = when (statusCode) {
            400 -> "リクエストエラー (HTTP 400)"
            401 -> "認証エラー (HTTP 401)"
            403 -> "権限/キー制限エラー (HTTP 403)"
            404 -> "モデル未検出: $target (HTTP 404)"
            429 -> "クォータ/レート上限 (HTTP 429)"
            in 500..599 -> "サーバー側エラー (HTTP $statusCode)"
            else -> "APIエラー (HTTP $statusCode)"
        }
        val statusTag = if (detail.status.isNotBlank()) " [${detail.status}]" else ""
        val msgPart = if (detail.message.isNotBlank()) " ${detail.message}" else ""
        return "$header$statusTag$msgPart".trim()
    }

    fun sanitizeErrorText(raw: String, apiKeyToMask: String = ""): String {
        var out = raw
        if (apiKeyToMask.isNotBlank()) {
            out = out.replace(apiKeyToMask, "***")
        }
        out = API_KEY_PATTERN.replace(out, "AIza***")
        return out
    }

    private data class HttpResponse(
        val statusCode: Int,
        val body: String,
    )

    private suspend fun executeHttp(
        url: String,
        method: String,
        apiKey: String,
        jsonBody: String?,
    ): HttpResponse {
        val ctx = currentCoroutineContext()
        ctx.ensureActive()

        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            setRequestProperty("x-goog-api-key", apiKey)
            setRequestProperty("Accept", "application/json")
            if (jsonBody != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            }
        }

        val cancelHandle = ctx[Job]?.invokeOnCompletion { cause ->
            if (cause is CancellationException) {
                runCatching { conn.disconnect() }
            }
        }

        try {
            if (jsonBody != null) {
                conn.outputStream.use { out ->
                    out.write(jsonBody.toByteArray(Charsets.UTF_8))
                }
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
