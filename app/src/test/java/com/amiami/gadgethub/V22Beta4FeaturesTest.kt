package com.amiami.gadgethub

import android.bluetooth.BluetoothClass
import com.amiami.gadgethub.bluetooth.BondedBluetoothDeviceKind
import com.amiami.gadgethub.bluetooth.CompanionBluetoothManager
import com.amiami.gadgethub.data.AiChatMessageEntity
import com.amiami.gadgethub.data.AiDeviceSpecDraft
import com.amiami.gadgethub.data.AppSettings
import com.amiami.gadgethub.data.AppVersionComparator
import com.amiami.gadgethub.data.AudioSpecs
import com.amiami.gadgethub.data.DeviceCategory
import com.amiami.gadgethub.data.DeviceCompanionLinkEntity
import com.amiami.gadgethub.data.GeminiChatService
import com.amiami.gadgethub.data.GeminiChatTurn
import com.amiami.gadgethub.data.GeminiModelOption
import com.amiami.gadgethub.data.GeminiSpecService
import com.amiami.gadgethub.data.GeminiThinkingLevel
import com.amiami.gadgethub.data.PcSpecs
import com.amiami.gadgethub.data.UpdateChannel
import com.amiami.gadgethub.data.WatchSpecs
import com.amiami.gadgethub.ui.components.UsageMonthsPickerHelper
import com.amiami.gadgethub.ui.components.formatCompanionLinkBarLabel
import com.amiami.gadgethub.ui.screens.AboutChangelogCatalog
import com.amiami.gadgethub.ui.screens.formatCompactGeminiModelLabel
import com.amiami.gadgethub.util.CrashReportRecord
import com.amiami.gadgethub.util.CrashReportSanitizer
import com.amiami.gadgethub.util.CrashReportStore
import com.amiami.gadgethub.util.ShareReceiveHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.nio.charset.Charset

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class V22Beta4FeaturesTest {

    // 1. Version metadata & SemVer progression for v2.2-beta4
    @Test
    fun versionMetadata_isBumpedTo2_2Beta4AndOrdersCorrectly() {
        assertEquals("com.amiami.gadgethub", BuildConfig.APPLICATION_ID)
        assertEquals("2.2", BuildConfig.VERSION_NAME)
        assertEquals(12, BuildConfig.VERSION_CODE)
        assertFalse(AppVersionComparator.isPrereleaseVersion(BuildConfig.VERSION_NAME))
        assertTrue(AppVersionComparator.compare("2.2-beta3", "2.2-beta4") < 0)
        assertTrue(AppVersionComparator.compare("2.2-beta4", "2.2") < 0)
    }

    // 2. Crash Reporter: Sanitizer redacts secrets/PII, JSON round-trip, GitHub Issue URL
    @Test
    fun crashReporter_sanitizesSensitiveDataAndBuildsIssueUrl() {
        val sensitive = """
            java.lang.IllegalStateException: Failed calling https://generativelanguage.googleapis.com/v1beta?key=secret_query_token_999
            x-goog-api-key: AIzaSyA1234567890abcdefghij1234567890
            Authorization: Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.payload.sig
            user=tester.user@example.com mac=AA:BB:CC:DD:EE:FF
            path=/data/user/0/com.amiami.gadgethub/files/secret.png
            ext=/storage/emulated/0/Download/private.zip
        """.trimIndent()

        val sanitized = CrashReportSanitizer.sanitize(sensitive)
        assertFalse(sanitized.contains("secret_query_token_999"))
        assertFalse(sanitized.contains("AIzaSyA1234567890"))
        assertFalse(sanitized.contains("eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9"))
        assertFalse(sanitized.contains("tester.user@example.com"))
        assertFalse(sanitized.contains("AA:BB:CC:DD:EE:FF"))
        assertFalse(sanitized.contains("secret.png"))
        assertFalse(sanitized.contains("private.zip"))
        assertTrue(sanitized.contains("?key=[REDACTED]"))
        assertTrue(sanitized.contains("[REDACTED_API_KEY]"))
        assertTrue(sanitized.contains("[REDACTED_TOKEN]"))
        assertTrue(sanitized.contains("[REDACTED_EMAIL]"))
        assertTrue(sanitized.contains("[REDACTED_MAC]"))

        val record = CrashReportRecord(
            timestampMs = 1_760_000_000_000L,
            appVersionName = "2.2-beta4",
            appVersionCode = 11,
            androidVersion = "16",
            sdkInt = 36,
            deviceModel = "Google Pixel 10",
            threadName = "main",
            exceptionClass = "java.lang.IllegalArgumentException",
            message = "Invalid height constraint",
            stackTrace = "java.lang.IllegalArgumentException: Invalid height constraint\n\tat com.amiami.gadgethub.MainActivity.onCreate(MainActivity.kt:42)",
        )
        val roundTripped = CrashReportRecord.fromJson(record.toJson())
        assertNotNull(roundTripped)
        assertEquals(record.exceptionClass, roundTripped!!.exceptionClass)
        assertEquals(record.appVersionName, roundTripped.appVersionName)
        assertEquals(record.stackTrace, roundTripped.stackTrace)

        val issueUrl = CrashReportStore.buildGitHubIssueUrl(record)
        assertTrue(issueUrl.startsWith("https://github.com/xiaomi-ops710/GadgetHub/issues/new?labels=bug"))
        assertTrue(issueUrl.contains("IllegalArgumentException"))
        assertTrue(issueUrl.contains("2.2-beta4"))

        val plain = CrashReportStore.buildPlainTextReport(record)
        assertTrue(plain.contains("GadgetHub Crash Report"))
        assertTrue(plain.contains("v2.2-beta4 (11)"))
    }

    // 3. Usage Months Picker Helper: bounded options, clamping, formatting
    @Test
    fun usageMonthsPickerHelper_clampsAndFormatsSafely() {
        val options = UsageMonthsPickerHelper.buildOptions()
        assertEquals(UsageMonthsPickerHelper.MAX_MONTHS + 1, options.size)
        assertEquals("自動", options.first())
        assertEquals("1か月", options[1])
        assertEquals("${UsageMonthsPickerHelper.MAX_MONTHS}か月", options.last())

        assertEquals(0, UsageMonthsPickerHelper.parseIndex(""))
        assertEquals(0, UsageMonthsPickerHelper.parseIndex("abc"))
        assertEquals(0, UsageMonthsPickerHelper.parseIndex("-5"))
        assertEquals(24, UsageMonthsPickerHelper.parseIndex("24"))
        assertEquals(UsageMonthsPickerHelper.MAX_MONTHS, UsageMonthsPickerHelper.parseIndex("999"))

        assertEquals("", UsageMonthsPickerHelper.indexToText(0))
        assertEquals("", UsageMonthsPickerHelper.indexToText(-10))
        assertEquals("18", UsageMonthsPickerHelper.indexToText(18))
        assertEquals(UsageMonthsPickerHelper.MAX_MONTHS.toString(), UsageMonthsPickerHelper.indexToText(500))
    }

    // 4. Web URL HTML decoding (UTF-8 & Shift_JIS) & Structured Spec Extraction
    @Test
    fun shareReceiveHelper_decodesJapaneseCharsetsAndExtractsStructuredSpecs() {
        val jpHtml = """
            <!DOCTYPE html>
            <html>
            <head>
              <meta charset="Shift_JIS">
              <title>Sony WF-1000XM5 仕様</title>
              <script type="application/ld+json">
                {"@context":"https://schema.org","@type":"Product","name":"WF-1000XM5","brand":{"@type":"Brand","name":"Sony"},"description":"世界最高ノイズキャンセリング完全ワイヤレス"}
              </script>
            </head>
            <body>
              <table>
                <tr><th>ドライバーユニット</th><td>8.4mm ダイナミックドライバーX</td></tr>
                <tr><th>Bluetooth</th><td>バージョン5.3 / LDAC・AAC・SBC・LC3</td></tr>
                <tr><th>防滴性能</th><td>IPX4</td></tr>
              </table>
              <dl>
                <dt>本体質量</dt><dd>約5.9g × 2</dd>
                <dt>連続再生時間</dt><dd>最大8時間（NCオン）</dd>
              </dl>
              <ul>
                <li>マルチポイント接続対応（2台同時接続）</li>
              </ul>
            </body>
            </html>
        """.trimIndent()

        // Shift_JIS byte decoding
        val sjisBytes = jpHtml.toByteArray(Charset.forName("Windows-31J"))
        val decodedSjis = ShareReceiveHelper.decodeHtmlBytes(sjisBytes, "text/html; charset=Shift_JIS")
        assertTrue(decodedSjis.contains("ドライバーユニット"))
        assertTrue(decodedSjis.contains("本体質量"))

        // UTF-8 byte decoding
        val utf8Bytes = jpHtml.replace("Shift_JIS", "UTF-8").toByteArray(Charsets.UTF_8)
        val decodedUtf8 = ShareReceiveHelper.decodeHtmlBytes(utf8Bytes, "text/html; charset=utf-8")
        assertTrue(decodedUtf8.contains("WF-1000XM5"))

        // Structured extraction includes JSON-LD + table + dl + li
        val extracted = ShareReceiveHelper.extractStructuredSpecsText(decodedUtf8, maxChars = 10_000)
        assertTrue(extracted.contains("WF-1000XM5"))
        assertTrue(extracted.contains("8.4mm ダイナミックドライバーX"))
        assertTrue(extracted.contains("IPX4"))
        assertTrue(extracted.contains("約5.9g × 2"))
        assertTrue(extracted.contains("最大8時間（NCオン）"))
    }

    // 5. GeminiSpecService: Web Page Context injection across all 5 categories, countFilledSpecFields, alias parsing
    @Test
    fun geminiSpecService_injectsPageContextAndCountsFilledFieldsAcrossCategories() {
        val pageContext = "製品名: ThinkPad X1 Carbon Gen 13 / CPU: Core Ultra 7 258V / メモリ: 32GB / SSD: 1TB"
        val promptBlock = GeminiSpecService.formatWebPageContextPromptBlock(pageContext)
        assertTrue(promptBlock.contains("Core Ultra 7 258V"))
        assertTrue(promptBlock.contains("最優先"))

        val categories = listOf<DeviceCategory?>(
            null,
            DeviceCategory.SMARTPHONE,
            DeviceCategory.TABLET,
            DeviceCategory.EARPHONES,
            DeviceCategory.SMARTWATCH,
            DeviceCategory.PC,
        )
        categories.forEach { cat ->
            val payload = GeminiSpecService.buildPayloadForCategory(
                targetCategory = cat,
                deviceName = "Test Device",
                variantHint = "",
                existingConstraints = "",
                useGrounding = false,
                enforceJsonMimeType = true,
                pageContextText = pageContext,
            )
            assertTrue(
                "Expected pageContextText to be embedded for category=$cat",
                payload.toString().contains("Core Ultra 7 258V"),
            )
        }

        // Alias key parsing for Smartphone
        val aliasJson = """
            {
              "name": "Pixel 10 Pro",
              "brand": "Google",
              "category": "SMARTPHONE",
              "os": "Android 16",
              "chipset": "Tensor G5",
              "ramStorage": "16GB / 256GB",
              "display": "6.3インチ LTPO OLED 120Hz",
              "batteryCapacity": "4870mAh",
              "ipRating": "IP68",
              "price": "約174,900円"
            }
        """.trimIndent()
        val parsedPhone = GeminiSpecService.parseSpecDraftJson(aliasJson, fallbackName = "Pixel 10 Pro")
        assertEquals("Google", parsedPhone.manufacturer)
        assertEquals("Android 16", parsedPhone.osRom)
        assertEquals("Tensor G5", parsedPhone.soc)
        assertEquals("16GB / 256GB", parsedPhone.memoryStorage)
        assertEquals("IP68", parsedPhone.waterResistance)
        assertTrue(parsedPhone.countFilledSpecFields() >= 7)

        // Category-specific filled counts
        val audioDraft = AiDeviceSpecDraft(
            name = "WF-1000XM5",
            category = DeviceCategory.EARPHONES,
            manufacturer = "Sony",
            audioSpecs = AudioSpecs(
                subtype = "TWS",
                ancType = "ADAPTIVE",
                driverConfig = "8.4mm",
                bluetoothVersion = "5.3",
                codecs = listOf("LDAC", "AAC"),
            ),
        )
        assertEquals(6, audioDraft.countFilledSpecFields())

        val watchDraft = AiDeviceSpecDraft(
            name = "Pixel Watch 4",
            category = DeviceCategory.SMARTWATCH,
            manufacturer = "Google",
            watchSpecs = WatchSpecs(
                watchOs = "WEAR_OS",
                caseSizeMm = "45mm",
                nfcPayment = "FELICA_SUICA",
                batteryTypical = "36時間",
            ),
        )
        assertEquals(5, watchDraft.countFilledSpecFields())

        val pcDraft = AiDeviceSpecDraft(
            name = "ThinkPad X1 Carbon",
            category = DeviceCategory.PC,
            manufacturer = "Lenovo",
            pcSpecs = PcSpecs(
                subtype = "LAPTOP",
                cpuModel = "Core Ultra 7 258V",
                memoryCapacityGb = "32GB",
                storageSummary = "1TB SSD",
                wifiStandard = "WIFI_7",
            ),
        )
        assertEquals(6, pcDraft.countFilledSpecFields())
    }

    // 6. GeminiThinkingLevel & GeminiChatService thinkingBudget payload
    @Test
    fun geminiChatService_appliesThinkingBudgetByThinkingLevel() {
        val turns = listOf(GeminiChatTurn(role = AiChatMessageEntity.ROLE_USER, text = "おすすめスマホは？"))

        val autoReq = GeminiChatService.buildChatRequestJson(
            turns = turns,
            useGrounding = false,
            includeThoughts = true,
            thinkingLevel = GeminiThinkingLevel.AUTO,
        )
        val autoThinking = autoReq.getJSONObject("generationConfig").getJSONObject("thinkingConfig")
        assertTrue(autoThinking.getBoolean("includeThoughts"))
        assertFalse(autoThinking.has("thinkingBudget"))

        val lowReq = GeminiChatService.buildChatRequestJson(
            turns = turns,
            useGrounding = false,
            includeThoughts = true,
            thinkingLevel = GeminiThinkingLevel.LOW,
        )
        assertEquals(512, lowReq.getJSONObject("generationConfig").getJSONObject("thinkingConfig").getInt("thinkingBudget"))

        val medReq = GeminiChatService.buildChatRequestJson(
            turns = turns,
            useGrounding = false,
            includeThoughts = true,
            thinkingLevel = GeminiThinkingLevel.MEDIUM,
        )
        assertEquals(2048, medReq.getJSONObject("generationConfig").getJSONObject("thinkingConfig").getInt("thinkingBudget"))

        val highReq = GeminiChatService.buildChatRequestJson(
            turns = turns,
            useGrounding = false,
            includeThoughts = true,
            thinkingLevel = GeminiThinkingLevel.HIGH,
        )
        assertEquals(8192, highReq.getJSONObject("generationConfig").getJSONObject("thinkingConfig").getInt("thinkingBudget"))

        assertEquals(GeminiThinkingLevel.AUTO, GeminiThinkingLevel.fromName("unknown"))
        assertEquals(GeminiThinkingLevel.HIGH, GeminiThinkingLevel.fromName("HIGH"))
    }

    // 7. Bluetooth device kind classification & status bar label formatting
    @Test
    fun bluetoothHelper_classifiesDeviceKindAndFormatsBarLabel() {
        assertEquals(
            BondedBluetoothDeviceKind.WATCH,
            CompanionBluetoothManager.classifyDeviceKind(
                majorDeviceClass = BluetoothClass.Device.Major.WEARABLE,
                deviceClass = BluetoothClass.Device.WEARABLE_WRIST_WATCH,
                name = "My Device",
            ),
        )
        assertEquals(
            BondedBluetoothDeviceKind.WATCH,
            CompanionBluetoothManager.classifyDeviceKind(null, null, "Garmin Forerunner 965"),
        )
        assertEquals(
            BondedBluetoothDeviceKind.EARPHONES,
            CompanionBluetoothManager.classifyDeviceKind(null, null, "AirPods Pro 2"),
        )
        assertEquals(
            BondedBluetoothDeviceKind.EARPHONES,
            CompanionBluetoothManager.classifyDeviceKind(
                majorDeviceClass = BluetoothClass.Device.Major.AUDIO_VIDEO,
                deviceClass = BluetoothClass.Device.AUDIO_VIDEO_HEADPHONES,
                name = "WH-1000XM5",
            ),
        )
        assertEquals(
            BondedBluetoothDeviceKind.OTHER,
            CompanionBluetoothManager.classifyDeviceKind(null, null, "Keychron K3"),
        )

        val connectedWithBattery = DeviceCompanionLinkEntity(
            deviceId = 1L,
            macAddress = "AA:BB:CC:DD:EE:FF",
            bluetoothName = "AirPods Pro 2",
            isConnected = true,
            batteryLevel = 84,
            connectionCount = 5,
        )
        val connectedLabel = formatCompanionLinkBarLabel(connectedWithBattery, showConnectionCount = true)
        assertTrue(connectedLabel.contains("接続中"))
        assertTrue(connectedLabel.contains("84%"))
        assertTrue(connectedLabel.contains("5回"))

        val disconnected = connectedWithBattery.copy(isConnected = false, batteryLevel = null, lastConnectedAt = 0L, connectionCount = 0)
        assertEquals("Bluetooth連携済み", formatCompanionLinkBarLabel(disconnected, showConnectionCount = false))
        assertEquals("Bluetooth 機器を紐づける", formatCompanionLinkBarLabel(null))
    }

    // 8. Master Notifications Switch gates all effectiveNotify* properties
    @Test
    fun notificationsMasterSwitch_gatesAllEffectiveSubNotifications() {
        val allOn = AppSettings(
            notificationsMasterEnabled = true,
            notifyAppUpdates = true,
            notifyReturnReminders = true,
            notifyDeviceConnection = true,
            notifyLowBatteryAlert = true,
        )
        assertTrue(allOn.effectiveNotifyAppUpdates)
        assertTrue(allOn.effectiveNotifyReturnReminders)
        assertTrue(allOn.effectiveNotifyDeviceConnection)
        assertTrue(allOn.effectiveNotifyLowBatteryAlert)

        val masterOff = allOn.copy(notificationsMasterEnabled = false)
        assertFalse(masterOff.effectiveNotifyAppUpdates)
        assertFalse(masterOff.effectiveNotifyReturnReminders)
        assertFalse(masterOff.effectiveNotifyDeviceConnection)
        assertFalse(masterOff.effectiveNotifyLowBatteryAlert)
    }

    // 9. Compact model label formatter & v2.2-beta4 Changelog catalog
    @Test
    fun modelLabelAndChangelog_formatCorrectlyForV22Beta4() {
        val models = listOf(
            GeminiModelOption(id = "gemini-2.5-flash", displayName = "Gemini 2.5 Flash"),
            GeminiModelOption(id = "gemini-2.5-pro", displayName = "Gemini 2.5 Pro"),
        )
        assertEquals("2.5 Flash", formatCompactGeminiModelLabel("gemini-2.5-flash", models))
        assertEquals("2.5 Pro", formatCompactGeminiModelLabel("models/gemini-2.5-pro", models))

        val betaLog = AboutChangelogCatalog.filterForChannel(UpdateChannel.BETA)
        assertEquals("v2.2", betaLog.first().versionTag)
        assertTrue(betaLog.first().isLatest)
        assertFalse(betaLog.first().isPrerelease)
        assertTrue(betaLog.any { it.versionTag == "v2.2-beta4" && it.isPrerelease })

        val stableLog = AboutChangelogCatalog.filterForChannel(UpdateChannel.STABLE)
        assertEquals("v2.2", stableLog.first().versionTag)
        assertTrue(stableLog.none { it.versionTag == "v2.2-beta4" })
        assertNull(stableLog.firstOrNull { it.isPrerelease })
    }
}
