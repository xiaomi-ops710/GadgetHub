package com.amiami.gadgethub.data

import android.content.Context
import android.net.Uri
import com.amiami.gadgethub.BuildConfig
import com.amiami.gadgethub.util.DeviceImageProcessor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

enum class BackupArchiveFormat(val label: String) {
    ZIP("まるごとZIP（画像含む）"),
    JSON("軽量JSON"),
}

data class BackupChatThreadRecord(
    val legacyId: Long,
    val title: String,
    val createdAt: Long,
    val updatedAt: Long,
    val messages: List<BackupChatMessageRecord>,
)

data class BackupChatMessageRecord(
    val role: String,
    val text: String,
    val thoughtText: String,
    val imageEntryKeys: List<String>,
    val sourcesJson: String,
    val isError: Boolean,
    val createdAt: Long,
)

data class InspectedBackupBundle(
    val format: BackupArchiveFormat,
    val payload: GadgetBackupPayload,
    val chatThreads: List<BackupChatThreadRecord> = emptyList(),
    val deviceImageEntries: Map<Long, String> = emptyMap(),
    val colorOsHeroBgEntry: String? = null,
    val colorOsHeroBgScrimAlpha: Float? = null,
    val extractedImagesDir: File? = null,
    val imageCount: Int = 0,
) {
    fun cleanupStaging() {
        runCatching { extractedImagesDir?.deleteRecursively() }
    }
}

/**
 * Full ZIP backup & secure restore engine using standard `java.util.zip` (zero new dependencies).
 *
 * Security invariants:
 * 1. NEVER exports or restores Gemini API keys.
 * 2. Strict Zip Slip protection (canonicalPath prefix check + path traversal rejection).
 * 3. Strict ZIP bomb protection (entry count cap + total uncompressed byte limit).
 * 4. Remaps all restored image files into fresh UUID filenames inside app internal `filesDir`
 *    (never trusts raw filesystem paths from backup archives; preserves `preset://` URIs verbatim).
 */
object GadgetZipBackupManager {
    const val ZIP_FORMAT_VERSION = 1
    const val MAX_ZIP_ENTRIES = 500
    const val MAX_UNCOMPRESSED_BYTES = 150L * 1024L * 1024L // 150 MB safety cap
    const val MAX_JSON_ENTRY_BYTES = 12 * 1024 * 1024 // 12 MB per JSON entry

    const val ENTRY_MANIFEST = "manifest.json"
    const val ENTRY_DATA_JSON = "data.json"
    const val ENTRY_CHAT_JSON = "chat_history.json"
    private const val DIR_IMAGES_PREFIX = "images/"
    private const val AI_CHAT_IMAGES_DIR = "ai_chat_images"
    private const val RESTORE_STAGING_ROOT = "zip_restore_staging"

    fun defaultZipFileName(nowMillis: Long = System.currentTimeMillis()): String {
        val formatter = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).apply {
            timeZone = TimeZone.getDefault()
        }
        return "gadgethub_full_backup_${formatter.format(Date(nowMillis))}.zip"
    }

    /**
     * Pure validation helper (directly unit-testable) preventing Zip Slip & unsafe paths.
     * Returns normalized relative path or null if rejected.
     */
    fun validateZipEntryPath(rawName: String): String? {
        if (rawName.isBlank() || rawName.contains('\u0000')) return null
        val normalized = rawName.replace('\\', '/').trim()
        if (normalized.startsWith("/") || normalized.startsWith("~")) return null
        if (Regex("^[A-Za-z]:").containsMatchIn(normalized)) return null
        val segments = normalized.split('/').filter { it.isNotEmpty() }
        if (segments.isEmpty()) return null
        if (segments.any { it == ".." || it == "." }) return null
        val canonicalRel = segments.joinToString("/")
        val allowed = canonicalRel == ENTRY_MANIFEST ||
            canonicalRel == ENTRY_DATA_JSON ||
            canonicalRel == ENTRY_CHAT_JSON ||
            canonicalRel.startsWith(DIR_IMAGES_PREFIX)
        return if (allowed) canonicalRel else null
    }

    /**
     * Pure helper verifying that a resolved target file stays strictly inside [rootDir].
     */
    fun resolveSafeChildFile(rootDir: File, validatedRelativePath: String): File? {
        val safeRel = validateZipEntryPath(validatedRelativePath) ?: return null
        val rootCanonical = rootDir.canonicalPath
        val target = File(rootDir, safeRel)
        val targetCanonical = target.canonicalPath
        return if (targetCanonical.startsWith(rootCanonical + File.separator)) target else null
    }

    /**
     * Detects ZIP magic header (`PK\x03\x04` or `PK\x05\x06`).
     */
    fun hasZipMagicHeader(headerBytes: ByteArray): Boolean {
        if (headerBytes.size < 4) return false
        return headerBytes[0] == 0x50.toByte() &&
            headerBytes[1] == 0x4B.toByte() &&
            ((headerBytes[2] == 0x03.toByte() && headerBytes[3] == 0x04.toByte()) ||
                (headerBytes[2] == 0x05.toByte() && headerBytes[3] == 0x06.toByte()))
    }

    /**
     * Writes a complete ZIP backup archive (JSON metadata + device photos + ColorOS hero BG + AI chat images)
     * to [outputStream]. Strictly EXCLUDES Gemini API keys.
     */
    suspend fun exportFullBackupZip(
        devices: List<DeviceEntity>,
        compareSlots: List<PersistedCompareSlot>,
        settings: AppSettings,
        ownershipHistory: List<OwnershipHistoryEntity>,
        chatThreads: List<Pair<AiChatThreadEntity, List<AiChatMessageEntity>>>,
        outputStream: OutputStream,
        exportedAtIso: String = formatIsoUtc(System.currentTimeMillis()),
        onProgress: (phaseLabel: String, percent: Int) -> Unit = { _, _ -> },
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            onProgress("バックアップデータを準備中…", 5)
            val deviceImageEntries = linkedMapOf<Long, String>()
            val imageFilesToWrite = linkedMapOf<String, File>()
            var imageCounter = 0

            // 1. Collect device local photos (preserve preset:// URIs inside data.json without binary duplication)
            devices.forEach { device ->
                if (device.hasLocalPhotoImage) {
                    val file = File(device.imagePath)
                    if (file.exists() && file.isFile && file.length() in 1L..(25L * 1024L * 1024L)) {
                        val ext = sanitizeImageExtension(file.extension)
                        val entryPath = "images/devices/dev_${device.id}_${++imageCounter}.$ext"
                        deviceImageEntries[device.id] = entryPath
                        imageFilesToWrite[entryPath] = file
                    }
                }
            }

            // 2. Collect ColorOS custom hero background if present
            var colorOsHeroEntry: String? = null
            if (settings.colorOsHeroBgPath.isNotBlank()) {
                val heroFile = File(settings.colorOsHeroBgPath)
                if (heroFile.exists() && heroFile.isFile && heroFile.length() in 1L..(25L * 1024L * 1024L)) {
                    val ext = sanitizeImageExtension(heroFile.extension, defaultExt = "jpg")
                    val entryPath = "images/hero/coloros_hero_${++imageCounter}.$ext"
                    colorOsHeroEntry = entryPath
                    imageFilesToWrite[entryPath] = heroFile
                }
            }

            // 3. Collect AI chat threads, messages & attached images
            val chatJsonRoot = JSONArray()
            chatThreads.forEach { (thread, messages) ->
                val msgArray = JSONArray()
                messages.forEach { msg ->
                    val remappedEntries = JSONArray()
                    msg.imagePaths.forEach { path ->
                        val file = File(path)
                        if (file.exists() && file.isFile && file.length() in 1L..(15L * 1024L * 1024L)) {
                            val ext = sanitizeImageExtension(file.extension, defaultExt = "jpg")
                            val entryPath = "images/chat/chat_${msg.id}_${++imageCounter}.$ext"
                            imageFilesToWrite[entryPath] = file
                            remappedEntries.put(entryPath)
                        }
                    }
                    msgArray.put(
                        JSONObject().apply {
                            put("role", msg.role)
                            put("text", msg.text)
                            put("thoughtText", msg.thoughtText)
                            put("imageEntries", remappedEntries)
                            put("sourcesJson", msg.sourcesJson)
                            put("isError", msg.isError)
                            put("createdAt", msg.createdAt)
                        },
                    )
                }
                chatJsonRoot.put(
                    JSONObject().apply {
                        put("id", thread.id)
                        put("title", thread.title)
                        put("createdAt", thread.createdAt)
                        put("updatedAt", thread.updatedAt)
                        put("messages", msgArray)
                    },
                )
            }

            val dataJson = GadgetBackupManager.exportToJson(
                devices = devices,
                compareSlots = compareSlots,
                settings = settings,
                ownershipHistory = ownershipHistory,
                exportedAtIso = exportedAtIso,
            )

            val manifestJson = JSONObject().apply {
                put("formatVersion", ZIP_FORMAT_VERSION)
                put("appId", GadgetBackupManager.APP_ID)
                put("appVersion", BuildConfig.VERSION_NAME)
                put("createdAt", exportedAtIso)
                put("apiKeyExcluded", true)
                put("imageCount", imageFilesToWrite.size)
                put("colorOsHeroBgScrimAlpha", settings.colorOsHeroBgScrimAlpha.toDouble())
                if (colorOsHeroEntry != null) {
                    put("colorOsHeroBgEntry", colorOsHeroEntry)
                }
                put(
                    "deviceImageEntries",
                    JSONObject().apply {
                        deviceImageEntries.forEach { (devId, entry) ->
                            put(devId.toString(), entry)
                        }
                    },
                )
            }.toString(2)

            onProgress("データを書き出し中…", 20)
            val totalImages = imageFilesToWrite.size
            ZipOutputStream(outputStream).use { zos ->
                writeStringZipEntry(zos, ENTRY_MANIFEST, manifestJson)
                writeStringZipEntry(zos, ENTRY_DATA_JSON, dataJson)
                if (chatThreads.isNotEmpty()) {
                    writeStringZipEntry(zos, ENTRY_CHAT_JSON, chatJsonRoot.toString(2))
                }
                var writtenImages = 0
                imageFilesToWrite.forEach { (entryPath, file) ->
                    zos.putNextEntry(ZipEntry(entryPath))
                    FileInputStream(file).use { fis ->
                        fis.copyTo(zos, bufferSize = 16 * 1024)
                    }
                    zos.closeEntry()
                    writtenImages++
                    val pct = if (totalImages > 0) {
                        20 + ((writtenImages * 75) / totalImages)
                    } else {
                        95
                    }
                    onProgress("画像を保存中（$writtenImages / $totalImages 枚）", pct.coerceIn(20, 95))
                }
                zos.finish()
            }
            onProgress("ZIPアーカイブを完了しています…", 100)
            imageFilesToWrite.size
        }
    }

    /**
     * Auto-detects whether the chosen URI is a full `.zip` archive or legacy `.json` backup,
     * validates Zip Slip & ZIP bomb constraints, and prepares an [InspectedBackupBundle] preview.
     */
    suspend fun inspectBackupUri(
        context: Context,
        uri: Uri,
    ): Result<InspectedBackupBundle> = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val header = ByteArray(4)
        val headerRead = runCatching {
            resolver.openInputStream(uri)?.use { it.read(header) } ?: -1
        }.getOrDefault(-1)

        if (headerRead <= 0) {
            return@withContext Result.failure(IllegalArgumentException("バックアップファイルを読み込めませんでした。"))
        }

        val isZip = hasZipMagicHeader(header)
        if (!isZip) {
            val rawJson = runCatching {
                resolver.openInputStream(uri)?.use { readBoundedUtf8(it, GadgetBackupManager.MAX_BACKUP_BYTES) }
            }.getOrElse { err ->
                return@withContext Result.failure(err)
            } ?: return@withContext Result.failure(IllegalArgumentException("JSONファイルを開けませんでした。"))

            return@withContext GadgetBackupManager.parseBackupJson(rawJson).map { payload ->
                InspectedBackupBundle(
                    format = BackupArchiveFormat.JSON,
                    payload = payload,
                )
            }
        }

        // Full ZIP inspection & safe extraction into staging cache dir
        val stagingRoot = File(context.cacheDir, "$RESTORE_STAGING_ROOT/${UUID.randomUUID()}").apply { mkdirs() }
        val result = runCatching {
            resolver.openInputStream(uri)?.use { stream ->
                inspectZipInputStream(stream, stagingRoot).getOrThrow()
            } ?: throw IllegalArgumentException("ZIPファイルを開けませんでした。")
        }
        if (result.isFailure) {
            runCatching { stagingRoot.deleteRecursively() }
        }
        result
    }

    /**
     * Pure stream-based ZIP extractor & validator (directly unit-testable on JVM!).
     */
    fun inspectZipInputStream(
        inputStream: InputStream,
        stagingRoot: File,
    ): Result<InspectedBackupBundle> = runCatching {
        if (!stagingRoot.exists()) stagingRoot.mkdirs()

        var entryCount = 0
        var totalUncompressedBytes = 0L
        var manifestRaw: String? = null
        var dataJsonRaw: String? = null
        var chatJsonRaw: String? = null
        val extractedImageRelPaths = linkedSetOf<String>()

        ZipInputStream(inputStream).use { zis ->
            val buffer = ByteArray(16 * 1024)
            while (true) {
                val entry = zis.nextEntry ?: break
                entryCount++
                if (entryCount > MAX_ZIP_ENTRIES) {
                    throw IllegalArgumentException("ZIP内のファイル数が上限（${MAX_ZIP_ENTRIES}件）を超えています。")
                }
                if (entry.isDirectory) {
                    zis.closeEntry()
                    continue
                }

                val safeRel = validateZipEntryPath(entry.name)
                    ?: throw SecurityException("不正なパスを含むZIPエントリを検出しました: ${entry.name}")

                when (safeRel) {
                    ENTRY_MANIFEST, ENTRY_DATA_JSON, ENTRY_CHAT_JSON -> {
                        val out = ByteArrayOutputStream()
                        var entryBytes = 0L
                        while (true) {
                            val read = zis.read(buffer)
                            if (read == -1) break
                            entryBytes += read
                            totalUncompressedBytes += read
                            if (entryBytes > MAX_JSON_ENTRY_BYTES || totalUncompressedBytes > MAX_UNCOMPRESSED_BYTES) {
                                throw IllegalArgumentException("バックアップ容量が安全上限を超えています。")
                            }
                            out.write(buffer, 0, read)
                        }
                        val text = out.toString(Charsets.UTF_8.name())
                        when (safeRel) {
                            ENTRY_MANIFEST -> manifestRaw = text
                            ENTRY_DATA_JSON -> dataJsonRaw = text
                            ENTRY_CHAT_JSON -> chatJsonRaw = text
                        }
                    }

                    else -> {
                        val outFile = resolveSafeChildFile(stagingRoot, safeRel)
                            ?: throw SecurityException("ZIP展開先の安全性チェックに失敗しました: $safeRel")
                        outFile.parentFile?.mkdirs()
                        FileOutputStream(outFile).use { fos ->
                            while (true) {
                                val read = zis.read(buffer)
                                if (read == -1) break
                                totalUncompressedBytes += read
                                if (totalUncompressedBytes > MAX_UNCOMPRESSED_BYTES) {
                                    throw IllegalArgumentException("展開サイズが安全上限（150MB）を超えました。")
                                }
                                fos.write(buffer, 0, read)
                            }
                        }
                        extractedImageRelPaths += safeRel
                    }
                }
                zis.closeEntry()
            }
        }

        val dataRaw = dataJsonRaw
            ?: throw IllegalArgumentException("ZIP内に data.json が見つかりませんでした。")
        val payload = GadgetBackupManager.parseBackupJson(dataRaw).getOrThrow()

        val deviceImageMap = linkedMapOf<Long, String>()
        var heroBgEntry: String? = null
        var heroBgScrim: Float? = null

        manifestRaw?.let { raw ->
            val obj = JSONObject(raw)
            val appId = obj.optString("appId")
            if (appId.isNotBlank() && appId != GadgetBackupManager.APP_ID) {
                throw IllegalArgumentException("このアプリのZIPバックアップではありません。")
            }
            val mapObj = obj.optJSONObject("deviceImageEntries")
            if (mapObj != null) {
                val keys = mapObj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val devId = key.toLongOrNull() ?: continue
                    val entryPath = validateZipEntryPath(mapObj.optString(key)) ?: continue
                    if (entryPath in extractedImageRelPaths) {
                        deviceImageMap[devId] = entryPath
                    }
                }
            }
            val rawHero = obj.optString("colorOsHeroBgEntry")
            val validHero = validateZipEntryPath(rawHero)
            if (validHero != null && validHero in extractedImageRelPaths) {
                heroBgEntry = validHero
            }
            if (obj.has("colorOsHeroBgScrimAlpha") && !obj.isNull("colorOsHeroBgScrimAlpha")) {
                heroBgScrim = obj.optDouble("colorOsHeroBgScrimAlpha", 0.34).toFloat().coerceIn(0f, 0.75f)
            }
        }

        val chatThreads = parseChatThreads(chatJsonRaw, extractedImageRelPaths)

        InspectedBackupBundle(
            format = BackupArchiveFormat.ZIP,
            payload = payload,
            chatThreads = chatThreads,
            deviceImageEntries = deviceImageMap,
            colorOsHeroBgEntry = heroBgEntry,
            colorOsHeroBgScrimAlpha = heroBgScrim,
            extractedImagesDir = stagingRoot,
            imageCount = extractedImageRelPaths.size,
        )
    }

    /**
     * Copies a verified staged image entry into the app's private internal storage directory with a
     * brand-new safe UUID filename (never preserving raw filesystem paths from the archive).
     */
    fun copyStagedImageToInternalDir(
        stagingRoot: File?,
        entryRelativePath: String,
        targetDir: File,
        filePrefix: String,
    ): String? {
        if (stagingRoot == null) return null
        val src = resolveSafeChildFile(stagingRoot, entryRelativePath) ?: return null
        if (!src.exists() || !src.isFile || src.length() <= 0L) return null
        if (!targetDir.exists()) targetDir.mkdirs()

        val ext = sanitizeImageExtension(src.extension)
        val safeName = "${filePrefix}_${System.currentTimeMillis()}_${UUID.randomUUID().toString().replace("-", "").take(10)}.$ext"
        val dst = File(targetDir, safeName)
        if (!dst.canonicalPath.startsWith(targetDir.canonicalPath + File.separator)) return null

        return runCatching {
            src.inputStream().use { input ->
                dst.outputStream().use { output ->
                    input.copyTo(output, bufferSize = 16 * 1024)
                }
            }
            dst.absolutePath
        }.getOrNull()
    }

    fun getDeviceImagesDir(context: Context): File = DeviceImageProcessor.getDeviceImagesDir(context)

    fun getColorOsHeroBgDir(context: Context): File = DeviceImageProcessor.getColorOsHeroBgDir(context)

    fun getAiChatImagesDir(context: Context): File =
        File(context.filesDir, AI_CHAT_IMAGES_DIR).apply { mkdirs() }

    private fun parseChatThreads(
        rawJson: String?,
        validImageEntries: Set<String>,
    ): List<BackupChatThreadRecord> {
        if (rawJson.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(rawJson)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val title = obj.optString("title").trim().ifBlank { "チャット履歴" }
                    val msgArr = obj.optJSONArray("messages") ?: JSONArray()
                    val messages = buildList {
                        for (m in 0 until msgArr.length()) {
                            val mo = msgArr.optJSONObject(m) ?: continue
                            val imgEntriesArr = mo.optJSONArray("imageEntries")
                            val imgKeys = buildList {
                                if (imgEntriesArr != null) {
                                    for (k in 0 until imgEntriesArr.length()) {
                                        val valid = validateZipEntryPath(imgEntriesArr.optString(k))
                                        if (valid != null && valid in validImageEntries) add(valid)
                                    }
                                }
                            }
                            add(
                                BackupChatMessageRecord(
                                    role = mo.optString("role", AiChatMessageEntity.ROLE_USER),
                                    text = mo.optString("text", ""),
                                    thoughtText = mo.optString("thoughtText", ""),
                                    imageEntryKeys = imgKeys,
                                    sourcesJson = mo.optString("sourcesJson", "[]"),
                                    isError = mo.optBoolean("isError", false),
                                    createdAt = mo.optLong("createdAt", System.currentTimeMillis()),
                                ),
                            )
                        }
                    }
                    add(
                        BackupChatThreadRecord(
                            legacyId = obj.optLong("id", 0L),
                            title = title,
                            createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                            updatedAt = obj.optLong("updatedAt", System.currentTimeMillis()),
                            messages = messages,
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun writeStringZipEntry(zos: ZipOutputStream, entryName: String, content: String) {
        zos.putNextEntry(ZipEntry(entryName))
        zos.write(content.toByteArray(Charsets.UTF_8))
        zos.closeEntry()
    }

    private fun readBoundedUtf8(input: InputStream, maxBytes: Int): String {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(16 * 1024)
        var total = 0
        while (true) {
            val read = input.read(buf)
            if (read == -1) break
            total += read
            if (total > maxBytes) {
                throw IllegalArgumentException("ファイルサイズが大きすぎます（10MB上限）。")
            }
            out.write(buf, 0, read)
        }
        return out.toString(Charsets.UTF_8.name())
    }

    private fun sanitizeImageExtension(rawExt: String, defaultExt: String = "png"): String {
        val lower = rawExt.lowercase(Locale.US).trim()
        return when (lower) {
            "png", "jpg", "jpeg", "webp" -> lower
            else -> defaultExt
        }
    }

    private fun formatIsoUtc(millis: Long): String {
        val formatter = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return formatter.format(Date(millis))
    }
}
