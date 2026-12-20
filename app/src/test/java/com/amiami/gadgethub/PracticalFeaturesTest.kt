package com.amiami.gadgethub

import com.amiami.gadgethub.data.AccentColorPreset
import com.amiami.gadgethub.data.AiChatCodec
import com.amiami.gadgethub.data.AiChatMessageEntity
import com.amiami.gadgethub.data.AppSettings
import com.amiami.gadgethub.data.AppThemeMode
import com.amiami.gadgethub.data.BookmarkedNewsArticle
import com.amiami.gadgethub.data.CompareSpecDraft
import com.amiami.gadgethub.data.DeviceCategory
import com.amiami.gadgethub.data.DeviceDetailStyle
import com.amiami.gadgethub.data.DeviceEntity
import com.amiami.gadgethub.data.DeviceOwnershipStatus
import com.amiami.gadgethub.data.DisposalMethod
import com.amiami.gadgethub.data.GadgetBackupManager
import com.amiami.gadgethub.data.GeminiChatInlineImage
import com.amiami.gadgethub.data.GeminiChatService
import com.amiami.gadgethub.data.GeminiChatTurn
import com.amiami.gadgethub.data.HistoryEventType
import com.amiami.gadgethub.data.NewsArticleEntity
import com.amiami.gadgethub.data.OwnershipHistoryEntity
import com.amiami.gadgethub.data.OwnershipHistoryFormatter
import com.amiami.gadgethub.data.PersistedCompareSlot
import com.amiami.gadgethub.data.PersistedCompareSlotsCodec
import com.amiami.gadgethub.data.RssFeedSource
import com.amiami.gadgethub.data.toCompareSpecDraft
import com.amiami.gadgethub.ui.CompareDraftSource
import com.amiami.gadgethub.ui.CompareSlotMode
import com.amiami.gadgethub.ui.resolvePersistedCompareSlots
import com.amiami.gadgethub.util.CompareAnalyzer
import com.amiami.gadgethub.util.CompareWeights
import com.amiami.gadgethub.util.DeviceDetailSpecSplitter
import com.amiami.gadgethub.util.EffectiveCostCalculator
import com.amiami.gadgethub.util.NewsSearchFilter
import com.amiami.gadgethub.util.ScoreAxis
import com.amiami.gadgethub.util.ScoreWeightPreset
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PracticalFeaturesTest {

    @Test
    fun compareSlotCodecRoundTripAndPrunesMissingDevicesOnRestore() {
        val persisted = listOf(
            PersistedCompareSlot(selectedDeviceId = 10L, mode = "OWNED_PICKER", modelInputText = "Sample Phone A", source = "OWNED"),
            PersistedCompareSlot(selectedDeviceId = 999L, mode = "OWNED_PICKER", modelInputText = "Deleted Phone", source = "OWNED"),
            PersistedCompareSlot(
                selectedDeviceId = null,
                mode = "MODEL_INPUT",
                modelInputText = "Sample Phone B",
                source = "AI_DRAFT",
                spec = CompareSpecDraft(
                    name = "Sample Phone B",
                    soc = "Sample SoC",
                    battery = "4870mAh",
                    weight = "199g",
                    felicaSupport = "対応",
                ),
            ),
        )

        val rawJson = PersistedCompareSlotsCodec.serialize(persisted)
        val decoded = PersistedCompareSlotsCodec.deserialize(rawJson)
        assertEquals(3, decoded.size)

        val currentDevices = listOf(
            DeviceEntity(
                id = 10L,
                name = "Sample Phone A",
                ownershipStatus = DeviceOwnershipStatus.OWNED.name,
                soc = "Sample Chip A",
                weight = "170g",
            ),
        )

        val restored = resolvePersistedCompareSlots(decoded, currentDevices)
        assertEquals(2, restored.size)
        assertEquals(0, restored[0].slotIndex)
        assertEquals(10L, restored[0].selectedDeviceId)
        assertEquals("Sample Phone A", restored[0].spec.name)
        assertEquals(1, restored[1].slotIndex)
        assertNull(restored[1].selectedDeviceId)
        assertEquals("Sample Phone B", restored[1].spec.name)
        assertEquals(CompareDraftSource.AI_DRAFT, restored[1].source)
        assertEquals(CompareSlotMode.MODEL_INPUT, restored[1].mode)
    }

    @Test
    fun differenceHighlightsComputePopulatedFieldsAndHideWhenUncomparable() {
        val specs = listOf(
            CompareSpecDraft(
                name = "Sample Phone A",
                referencePrice = "124,800円",
                weight = "170g",
                battery = "3561mAh",
                charging = "30W",
                felicaSupport = "対応（Apple Pay）",
            ),
            CompareSpecDraft(
                name = "Sample Phone B",
                referencePrice = "64,800円",
                weight = "215g",
                battery = "6500mAh",
                charging = "90W",
                felicaSupport = "非対応",
            ),
        )

        val highlights = CompareAnalyzer.buildDifferenceHighlights(specs)
        assertTrue(highlights.any { it.contains("価格差 ¥60,000") && it.contains("Sample Phone B") })
        assertTrue(highlights.any { it.contains("重さ差 45g") && it.contains("Sample Phone A") })
        assertTrue(highlights.any { it.contains("電池差 2,939mAh") && it.contains("Sample Phone B") })
        assertTrue(highlights.any { it.contains("FeliCa: Sample Phone Aのみ対応") })

        val clipboard = CompareAnalyzer.formatComparisonClipboardText(
            scoredSpecs = specs.map { it to CompareAnalyzer.computeScore(it, CompareWeights()) },
            highlights = highlights,
            diffRows = listOf("重さ" to listOf("170g", "215g")),
        )
        assertTrue(clipboard.contains("Sample Phone A vs Sample Phone B"))
        assertTrue(clipboard.contains("■ 総合スコア"))
        assertTrue(clipboard.contains("■ 違いの要点"))
        assertTrue(clipboard.contains("■ 主なスペック差分"))

        val uncomparable = listOf(
            CompareSpecDraft(name = "Model A"),
            CompareSpecDraft(name = "Model B"),
        )
        assertTrue(CompareAnalyzer.buildDifferenceHighlights(uncomparable).isEmpty())
    }

    @Test
    fun effectiveCostCalculatorComputesAndHidesWhenIncomplete() {
        val unsetDevice = DeviceEntity(name = "Unset Phone")
        assertNull(EffectiveCostCalculator.calculate(unsetDevice))

        val priceOnlyDevice = DeviceEntity(name = "Price Only", purchasePriceYen = 120_000)
        assertNull(EffectiveCostCalculator.calculate(priceOnlyDevice))

        val manualDevice = DeviceEntity(
            name = "Manual Months Phone",
            purchasePriceYen = 124_800,
            resalePriceYen = 64_800,
            usageMonthsManual = 12,
        )
        val manualSummary = EffectiveCostCalculator.calculate(manualDevice)
        assertNotNull(manualSummary)
        assertEquals(60_000, manualSummary!!.netTotalYen)
        assertEquals(12, manualSummary.usageMonths)
        assertEquals(5_000, manualSummary.monthlyCostYen)
        assertFalse(manualSummary.isMonthsEstimated)

        val nowCal = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 19, 12, 0, 0)
        }
        val autoDateDevice = DeviceEntity(
            name = "Auto Date Phone",
            purchasePriceYen = 100_000,
            resalePriceYen = 40_000,
            purchaseDate = "2025-12",
        )
        val autoSummary = EffectiveCostCalculator.calculate(autoDateDevice, nowMillis = nowCal.timeInMillis)
        assertNotNull(autoSummary)
        assertEquals(60_000, autoSummary!!.netTotalYen)
        assertEquals(12, autoSummary.usageMonths)
        assertEquals(5_000, autoSummary.monthlyCostYen)
        assertTrue(autoSummary.isMonthsEstimated)
    }

    @Test
    fun backupExportExcludesSecretsImagesAndNewsAndRoundTripsCleanly() {
        val secretKey = listOf("AI", "zaSyDummySecretDoNotExport").joinToString("")
        val devices = listOf(
            DeviceEntity(
                id = 7L,
                name = "Sample Phone C",
                category = DeviceCategory.SMARTPHONE.name,
                ownershipStatus = DeviceOwnershipStatus.OWNED.name,
                purchaseDate = "2025-10",
                purchasePriceYen = 159_900,
                resalePriceYen = 80_000,
                usageMonthsManual = 10,
                imagePath = "/data/user/0/com.amiami.gadgethub/files/device_images/sample_c.png",
            ),
        )
        val settings = AppSettings(
            dynamicColorEnabled = false,
            accentPreset = AccentColorPreset.TEAL,
            themeMode = AppThemeMode.DARK,
            aiEnabled = false,
            geminiModelId = "gemini-2.5-flash",
            rssFeeds = listOf(
                RssFeedSource(id = "f1", name = "Test RSS", url = "https://example.com/rss.xml", enabled = true),
            ),
            returnTargetLabel = "Sample Target",
            returnTargetDateIso = "2028-01-15",
        )
        val slots = listOf(
            PersistedCompareSlot(selectedDeviceId = 7L, mode = "OWNED_PICKER", modelInputText = "Sample Phone C", source = "OWNED"),
        )
        val historyEntries = listOf(
            OwnershipHistoryEntity(
                id = 3L,
                linkedDeviceId = 7L,
                deviceName = "Sample Phone C",
                startDate = "2025-10",
                endDate = "",
                isCurrent = true,
                eventType = HistoryEventType.MAIN.name,
                memo = "メイン機",
                colorHex = 0xFF3A6EA5L,
                category = DeviceCategory.SMARTPHONE.name,
            ),
        )

        val exportedJson = GadgetBackupManager.exportToJson(
            devices = devices,
            compareSlots = slots,
            settings = settings,
            ownershipHistory = historyEntries,
            exportedAtIso = "2026-12-19T03:00:00Z",
        )

        // Security & exclusion assertions
        assertFalse(exportedJson.contains(secretKey))
        assertFalse(exportedJson.contains("apiKey", ignoreCase = true))
        assertFalse(exportedJson.contains("imagePath"))
        assertFalse(exportedJson.contains("sample_c.png"))
        assertFalse(exportedJson.contains("newsArticles"))

        val root = JSONObject(exportedJson)
        assertEquals(GadgetBackupManager.CURRENT_SCHEMA_VERSION, root.getInt("schemaVersion"))
        assertEquals(GadgetBackupManager.APP_ID, root.getString("appId"))
        assertTrue(root.has("extensions"))

        val parsed = GadgetBackupManager.parseBackupJson(exportedJson).getOrThrow()
        assertEquals(GadgetBackupManager.CURRENT_SCHEMA_VERSION, parsed.schemaVersion)
        assertEquals(1, parsed.devices.size)
        assertEquals(7L, parsed.devices.first().legacyId)
        assertEquals("Sample Phone C", parsed.devices.first().entity.name)
        assertEquals("", parsed.devices.first().entity.imagePath)
        assertEquals("2025-10", parsed.devices.first().entity.purchaseDate)
        assertEquals(159_900, parsed.devices.first().entity.purchasePriceYen)
        assertEquals(80_000, parsed.devices.first().entity.resalePriceYen)
        assertEquals(10, parsed.devices.first().entity.usageMonthsManual)
        assertEquals(1, parsed.compareSlots.size)
        assertEquals(7L, parsed.compareSlots.first().selectedDeviceId)
        assertEquals(1, parsed.ownershipHistory.size)
        assertEquals(7L, parsed.ownershipHistory.first().linkedDeviceId)
        assertEquals("Sample Phone C", parsed.ownershipHistory.first().deviceName)
        assertTrue(parsed.ownershipHistory.first().isCurrent)
        assertEquals(HistoryEventType.MAIN, parsed.ownershipHistory.first().eventTypeEnum)
        assertEquals(AccentColorPreset.TEAL, parsed.settings?.accentPreset)
        assertFalse(parsed.settings?.aiEnabled ?: true)
        assertEquals(1, parsed.rssFeeds.size)
    }

    @Test
    fun backupParserIsForwardCompatibleAndRejectsCorruptFilesSafely() {
        val futureJson = """
            {
              "schemaVersion": 2,
              "appId": "my_gadget_hub",
              "exportedAt": "2027-05-01T00:00:00Z",
              "futureTopLevelFlag": true,
              "devices": [
                {
                  "id": 1,
                  "name": "Future Phone",
                  "ownershipStatus": "WISHLIST",
                  "purchasePriceYen": 98000,
                  "unknownFutureField": {"nested": [1, 2, 3]}
                }
              ],
              "extensions": { "cloudSyncHint": "v2" }
            }
        """.trimIndent()

        val futureResult = GadgetBackupManager.parseBackupJson(futureJson)
        assertTrue(futureResult.isSuccess)
        assertEquals(2, futureResult.getOrThrow().schemaVersion)
        assertEquals("Future Phone", futureResult.getOrThrow().devices.first().entity.name)
        assertEquals(98_000, futureResult.getOrThrow().devices.first().entity.purchasePriceYen)

        assertTrue(GadgetBackupManager.parseBackupJson("").isFailure)
        assertTrue(GadgetBackupManager.parseBackupJson("not json at all").isFailure)
        assertTrue(GadgetBackupManager.parseBackupJson("[1, 2, 3]").isFailure)
        assertTrue(GadgetBackupManager.parseBackupJson("""{"devices": []}""").isFailure)
        assertTrue(
            GadgetBackupManager.parseBackupJson(
                """{"schemaVersion": 1, "appId": "some_other_app", "devices": []}""",
            ).isFailure,
        )

        // v1 backup without ownershipHistory still parses cleanly
        val v1Json = """
            {
              "schemaVersion": 1,
              "appId": "my_gadget_hub",
              "exportedAt": "2026-12-01T00:00:00Z",
              "devices": [{"id": 1, "name": "Legacy Phone"}]
            }
        """.trimIndent()
        val v1Parsed = GadgetBackupManager.parseBackupJson(v1Json).getOrThrow()
        assertEquals(1, v1Parsed.schemaVersion)
        assertEquals(1, v1Parsed.devices.size)
        assertTrue(v1Parsed.ownershipHistory.isEmpty())
    }

    @Test
    fun ownershipHistoryFormatterCalculatesDurationsAveragesAndDeviceMapping() {
        val nowCal = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 19, 12, 0, 0)
        }
        val pastEntry = OwnershipHistoryEntity(
            deviceName = "Pixel 7",
            startDate = "2023/10",
            endDate = "2025-04",
            isCurrent = false,
            eventType = HistoryEventType.SOLD.name,
        )
        val currentEntry = OwnershipHistoryEntity(
            deviceName = "Sample Current Phone",
            startDate = "2025-12",
            endDate = "",
            isCurrent = true,
            eventType = HistoryEventType.MAIN.name,
        )
        val undatedEntry = OwnershipHistoryEntity(
            deviceName = "Old Feature Phone",
            startDate = "",
            endDate = "",
            isCurrent = false,
        )

        assertEquals(18, OwnershipHistoryFormatter.durationMonths(pastEntry, nowCal.timeInMillis))
        assertEquals(12, OwnershipHistoryFormatter.durationMonths(currentEntry, nowCal.timeInMillis))
        assertNull(OwnershipHistoryFormatter.durationMonths(undatedEntry, nowCal.timeInMillis))

        assertEquals(
            15,
            OwnershipHistoryFormatter.computeAverageMonths(
                listOf(pastEntry, currentEntry, undatedEntry),
                nowCal.timeInMillis,
            ),
        )
        assertNull(OwnershipHistoryFormatter.computeAverageMonths(listOf(undatedEntry), nowCal.timeInMillis))

        assertEquals(
            "2023/10 〜 2025/04 ・ 約1年6か月",
            OwnershipHistoryFormatter.formatPeriodLine(pastEntry, nowCal.timeInMillis),
        )
        assertEquals(
            "2025/12 〜 現在 ・ 約1年",
            OwnershipHistoryFormatter.formatPeriodLine(currentEntry, nowCal.timeInMillis),
        )
        assertEquals("2025-12", OwnershipHistoryFormatter.sortKey(currentEntry))
        assertEquals("2023-10", OwnershipHistoryFormatter.sortKey(pastEntry))
        assertEquals("0000-00", OwnershipHistoryFormatter.sortKey(undatedEntry))

        val pastDevice = DeviceEntity(
            id = 42L,
            name = "Galaxy S23",
            ownershipStatus = DeviceOwnershipStatus.PAST.name,
            purchaseDate = "2023-05",
            disposalDate = "2024-11",
            disposalMethod = DisposalMethod.TRADE_IN.name,
            salePriceMemo = "下取り 50,000円",
        )
        val mapped = OwnershipHistoryFormatter.fromDevice(pastDevice)
        assertEquals(42L, mapped.linkedDeviceId)
        assertEquals("Galaxy S23", mapped.deviceName)
        assertFalse(mapped.isCurrent)
        assertEquals(HistoryEventType.TRADE_IN, mapped.eventTypeEnum)
        assertEquals("2023-05", mapped.startDate)
        assertEquals("2024-11", mapped.endDate)
    }

    @Test
    fun newsSearchFilterHandlesMultiKeywordAndWithCategoryAndSourceFilters() {
        val articles = listOf(
            NewsArticleEntity(
                title = "Google Pixel 10 Pro レビュー：Tensor G5の実力",
                summary = "カメラ性能とバッテリー持ちが大幅に向上",
                category = "Android",
                sourceName = "ギズモード・ジャパン（サンプル）",
                sourceUrl = "https://example.com/1",
                publishedAt = "1時間前",
            ),
            NewsArticleEntity(
                title = "iPhone 17 Air の薄型ボディ詳報",
                summary = "Apple A19チップ搭載で軽量化を実現",
                category = "iOS",
                sourceName = "ケータイ Watch",
                sourceUrl = "https://example.com/2",
                publishedAt = "2時間前",
            ),
            NewsArticleEntity(
                title = "Xiaomi 17 Ultra カメラ検証",
                summary = "1インチセンサーで暗所撮影が強い",
                category = "Android",
                sourceName = "ギズモード・ジャパン",
                sourceUrl = "https://example.com/3",
                publishedAt = "3時間前",
            ),
        )

        assertEquals(
            listOf("ギズモード・ジャパン", "ケータイ Watch"),
            NewsSearchFilter.distinctSources(articles),
        )

        // Case-insensitive AND search with full-width space across title + summary
        val pixelMatches = NewsSearchFilter.filterArticles(
            articles = articles,
            query = "pixel　カメラ",
        )
        assertEquals(1, pixelMatches.size)
        assertEquals("https://example.com/1", pixelMatches.first().sourceUrl)

        // Category + source + keyword combination
        val gizmodoCamera = NewsSearchFilter.filterArticles(
            articles = articles,
            query = "カメラ",
            category = "Android",
            sourceName = "ギズモード・ジャパン",
        )
        assertEquals(2, gizmodoCamera.size)

        // Mismatched category yields empty
        val mismatched = NewsSearchFilter.filterArticles(
            articles = articles,
            query = "Pixel",
            category = "iOS",
        )
        assertTrue(mismatched.isEmpty())
    }

    @Test
    fun geminiChatRequestAndResponseParsingHandlesThoughtsGroundingAndSafeDeviceContext() {
        val devices = listOf(
            DeviceEntity(
                id = 1L,
                name = "Google Pixel 10 Pro",
                ownershipStatus = DeviceOwnershipStatus.OWNED.name,
                soc = "Tensor G5",
                felicaSupport = "対応",
                imagePath = "/data/user/0/secret/device.png",
            ),
            DeviceEntity(
                id = 2L,
                name = "Archived Old Phone",
                ownershipStatus = DeviceOwnershipStatus.PAST.name,
                isArchived = true,
            ),
        )
        val deviceContext = AiChatCodec.buildOwnedDevicesContext(devices)
        assertTrue(deviceContext.contains("Google Pixel 10 Pro"))
        assertTrue(deviceContext.contains("Tensor G5"))
        assertFalse(deviceContext.contains("Archived Old Phone"))
        assertFalse(deviceContext.contains("device.png"))
        assertFalse(deviceContext.contains("/data/user"))

        val reqWithAll = GeminiChatService.buildChatRequestJson(
            turns = listOf(
                GeminiChatTurn(
                    role = AiChatMessageEntity.ROLE_USER,
                    text = "おすすめスマホは？",
                    inlineImages = listOf(GeminiChatInlineImage(base64Data = "ZmFrZQ==")),
                ),
            ),
            useGrounding = true,
            includeThoughts = true,
            ownedDevicesContext = deviceContext,
        )
        assertTrue(reqWithAll.has("system_instruction"))
        assertTrue(reqWithAll.has("tools"))
        assertTrue(reqWithAll.getJSONObject("generationConfig").has("thinkingConfig"))
        assertTrue(
            reqWithAll.getJSONObject("generationConfig")
                .getJSONObject("thinkingConfig")
                .getBoolean("includeThoughts"),
        )
        val userParts = reqWithAll.getJSONArray("contents").getJSONObject(0).getJSONArray("parts")
        assertEquals(2, userParts.length())
        assertEquals("image/jpeg", userParts.getJSONObject(0).getJSONObject("inline_data").getString("mime_type"))
        assertEquals("ZmFrZQ==", userParts.getJSONObject(0).getJSONObject("inline_data").getString("data"))

        val reqFallback = GeminiChatService.buildChatRequestJson(
            turns = listOf(GeminiChatTurn(role = AiChatMessageEntity.ROLE_USER, text = "テスト")),
            useGrounding = false,
            includeThoughts = false,
        )
        assertFalse(reqFallback.has("tools"))
        assertFalse(reqFallback.getJSONObject("generationConfig").has("thinkingConfig"))

        // Response with thought: true + final answer + grounding chunks (filters non-http URLs)
        val responseJson = """
            {
              "candidates": [
                {
                  "content": {
                    "parts": [
                      { "thought": true, "text": "日本版のFeliCaとn79対応を確認して比較する。" },
                      { "text": "## おすすめ比較\n**Pixel 10 Pro** はFeliCa対応です。" }
                    ]
                  },
                  "groundingMetadata": {
                    "groundingChunks": [
                      { "web": { "uri": "https://store.google.com/jp", "title": "Google ストア" } },
                      { "web": { "uri": "javascript:alert(1)", "title": "Bad Link" } }
                    ]
                  }
                }
              ]
            }
        """.trimIndent()
        val parsed = GeminiChatService.parseChatResponseJson(responseJson)
        assertNotNull(parsed)
        assertEquals("日本版のFeliCaとn79対応を確認して比較する。", parsed!!.thoughtText)
        assertTrue(parsed.answerText.contains("Pixel 10 Pro"))
        assertEquals(1, parsed.sources.size)
        assertEquals("Google ストア", parsed.sources.first().title)
        assertEquals("https://store.google.com/jp", parsed.sources.first().url)

        // Response without thought parts produces empty thoughtText (never fabricated)
        val plainResponseJson = """
            {
              "candidates": [
                {
                  "content": {
                    "parts": [
                      { "text": "通常の回答テキストです。" }
                    ]
                  }
                }
              ]
            }
        """.trimIndent()
        val plainParsed = GeminiChatService.parseChatResponseJson(plainResponseJson)
        assertNotNull(plainParsed)
        assertEquals("", plainParsed!!.thoughtText)
        assertEquals("通常の回答テキストです。", plainParsed.answerText)
        assertTrue(plainParsed.sources.isEmpty())
    }

    @Test
    fun deviceDetailStylesAndSpecSplitterHandleAllFormatsWithoutDummyValues() {
        assertEquals(DeviceDetailStyle.STANDARD, DeviceDetailStyle.fromName(null))
        assertEquals(DeviceDetailStyle.STANDARD, DeviceDetailStyle.fromName("UNKNOWN_STYLE"))
        assertEquals(DeviceDetailStyle.NOTHING_OS, DeviceDetailStyle.fromName("nothing_os"))
        assertEquals(DeviceDetailStyle.COLOR_OS_17, DeviceDetailStyle.fromName("COLOR_OS_17"))
        assertEquals(DeviceDetailStyle.HYPER_OS, DeviceDetailStyle.fromName("HYPER_OS"))
        assertNull(DeviceDetailStyle.fromOverrideRaw(""))
        assertNull(DeviceDetailStyle.fromOverrideRaw("INVALID"))
        assertEquals(DeviceDetailStyle.HYPER_OS, DeviceDetailStyle.fromOverrideRaw("HYPER_OS"))

        // RAM / Storage pair must NEVER fabricate a storageUsedRatio bar
        val ramRom = DeviceDetailSpecSplitter.parseMemoryAndStorage("12GB / 256GB")
        assertEquals("12GB", ramRom.ramPrimary)
        assertNull(ramRom.ramExtension)
        assertEquals("256GB", ramRom.storageLabel)
        assertNull(ramRom.storageUsedRatio)

        // Extended RAM + Storage
        val extendedRam = DeviceDetailSpecSplitter.parseMemoryAndStorage("8GB + 6GB / 256GB")
        assertEquals("8GB", extendedRam.ramPrimary)
        assertEquals("6GB", extendedRam.ramExtension)
        assertEquals("256GB", extendedRam.storageLabel)
        assertNull(extendedRam.storageUsedRatio)

        // Explicit used/total capacity parses real usage ratio
        val usedTotal = DeviceDetailSpecSplitter.parseMemoryAndStorage("32.4 GB / 64.0 GB")
        assertNotNull(usedTotal.storageUsedRatio)
        assertEquals(32.4f / 64.0f, usedTotal.storageUsedRatio!!, 0.01f)

        // Single total storage token never fabricates a ratio
        val storageOnly = DeviceDetailSpecSplitter.parseMemoryAndStorage("512GB")
        assertEquals("", storageOnly.ramPrimary)
        assertEquals("512GB", storageOnly.storageLabel)
        assertNull(storageOnly.storageUsedRatio)

        // Quiet placeholder cleanup
        assertEquals("6.67型 AMOLED", DeviceDetailSpecSplitter.cleanValue("6.67型 AMOLED（要確認）"))
        assertEquals("", DeviceDetailSpecSplitter.cleanValue("要確認"))
        assertEquals("", DeviceDetailSpecSplitter.cleanValue("未確認"))

        // Backup round-trip for global deviceDetailStyle and per-device detailStyleOverride
        val styledDevice = DeviceEntity(
            id = 21L,
            name = "Sample Styled Phone",
            osRom = "CustomROM 1.0",
            detailStyleOverride = DeviceDetailStyle.NOTHING_OS.name,
        )
        val styledSettings = AppSettings(deviceDetailStyle = DeviceDetailStyle.HYPER_OS)
        val json = GadgetBackupManager.exportToJson(
            devices = listOf(styledDevice),
            compareSlots = emptyList(),
            settings = styledSettings,
        )
        val parsed = GadgetBackupManager.parseBackupJson(json).getOrThrow()
        assertEquals(DeviceDetailStyle.HYPER_OS, parsed.settings?.deviceDetailStyle)
        assertEquals(DeviceDetailStyle.NOTHING_OS, parsed.devices.first().entity.detailStyleOverrideEnum)

        // Legacy backup without style keys falls back safely
        val legacyJson = """
            {
              "schemaVersion": 2,
              "appId": "my_gadget_hub",
              "devices": [{"id": 1, "name": "Pixel 9"}],
              "settings": {"themeMode": "DARK"}
            }
        """.trimIndent()
        val legacyParsed = GadgetBackupManager.parseBackupJson(legacyJson).getOrThrow()
        assertEquals(DeviceDetailStyle.STANDARD, legacyParsed.settings?.deviceDetailStyle)
        assertNull(legacyParsed.devices.first().entity.detailStyleOverrideEnum)
        assertEquals("", legacyParsed.devices.first().entity.cameraRear)
        assertEquals("", legacyParsed.devices.first().entity.cameraFront)
    }

    @Test
    fun cameraFieldsAndNothingOsTwoLineSplitRoundTripCleanly() {
        // 1. OS brand & version 2-line splitter
        assertEquals(listOf("CustomUI", "2.0"), DeviceDetailSpecSplitter.splitOsBrandAndVersion("CustomUI 2.0"))
        assertEquals(listOf("NOTHING OS", "4.1"), DeviceDetailSpecSplitter.splitOsBrandAndVersion("NOTHING OS 4.1"))
        assertEquals(listOf("HyperOS", "2.0"), DeviceDetailSpecSplitter.splitOsBrandAndVersion("HyperOS 2.0"))
        assertEquals(listOf("iOS", "18.3"), DeviceDetailSpecSplitter.splitOsBrandAndVersion("iOS 18.3"))
        assertEquals(listOf("CustomUI", "2.0"), DeviceDetailSpecSplitter.splitOsBrandAndVersion("CustomUI2.0"))
        assertEquals(listOf("Android"), DeviceDetailSpecSplitter.splitOsBrandAndVersion("Android"))
        assertEquals(emptyList<String>(), DeviceDetailSpecSplitter.splitOsBrandAndVersion("要確認"))

        // 2. Camera summary formatting & DeviceEntity -> CompareSpecDraft mapping
        val deviceWithCamera = DeviceEntity(
            id = 55L,
            name = "Nothing Phone (3a)",
            cameraRear = "50MP + 50MP + 8MP",
            cameraFront = "32MP",
        )
        assertEquals("背面: 50MP + 50MP + 8MP / 前面: 32MP", deviceWithCamera.cameraSummary)
        val draft = deviceWithCamera.toCompareSpecDraft()
        assertEquals("50MP + 50MP + 8MP", draft.cameraRear)
        assertEquals("32MP", draft.cameraFront)
        assertEquals("背面: 50MP + 50MP + 8MP / 前面: 32MP", draft.cameraSummary)

        val rearOnly = DeviceEntity(name = "Pixel 9a", cameraRear = "48MP + 13MP")
        assertEquals("背面: 48MP + 13MP", rearOnly.cameraSummary)
        val emptyCamera = DeviceEntity(name = "No Camera Spec")
        assertEquals("", emptyCamera.cameraSummary)

        // 3. Compare slot codec & JSON backup round-trip for cameraRear/cameraFront
        val slotJson = PersistedCompareSlotsCodec.serialize(
            listOf(
                PersistedCompareSlot(
                    selectedDeviceId = null,
                    mode = "MODEL_INPUT",
                    modelInputText = "Nothing Phone (3a)",
                    source = "AI_DRAFT",
                    spec = draft,
                ),
            ),
        )
        val decodedSlot = PersistedCompareSlotsCodec.deserialize(slotJson).first()
        assertEquals("50MP + 50MP + 8MP", decodedSlot.spec?.cameraRear)
        assertEquals("32MP", decodedSlot.spec?.cameraFront)

        val backupJson = GadgetBackupManager.exportToJson(
            devices = listOf(deviceWithCamera),
            compareSlots = emptyList(),
            settings = AppSettings(
                deviceDetailStyle = DeviceDetailStyle.COLOR_OS_17,
                colorOsHeroBgPath = "/data/user/0/com.amiami.gadgethub/files/coloros_hero_bg/hero_bg_secret.jpg",
                colorOsHeroBgScrimAlpha = 0.42f,
            ),
        )
        assertFalse(backupJson.contains("hero_bg_secret.jpg"))
        assertFalse(backupJson.contains("coloros_hero_bg"))
        val parsedBackup = GadgetBackupManager.parseBackupJson(backupJson).getOrThrow()
        assertEquals(DeviceDetailStyle.COLOR_OS_17, parsedBackup.settings?.deviceDetailStyle)
        assertEquals("", parsedBackup.settings?.colorOsHeroBgPath)
        assertEquals("50MP + 50MP + 8MP", parsedBackup.devices.first().entity.cameraRear)
        assertEquals("32MP", parsedBackup.devices.first().entity.cameraFront)
    }

    @Test
    fun specFormattersCleanUnsetValuesAndNormalizeYenAndCamera() {
        assertEquals("", DeviceDetailSpecSplitter.cleanReturnDate("なし"))
        assertEquals("", DeviceDetailSpecSplitter.cleanReturnDate("返却 なし"))
        assertEquals("2028/01/15", DeviceDetailSpecSplitter.cleanReturnDate("2028/01/15"))

        assertEquals("", DeviceDetailSpecSplitter.cleanSimValue("なし"))
        assertEquals("", DeviceDetailSpecSplitter.cleanSimValue("未設定"))
        assertEquals("nanoSIM + eSIM", DeviceDetailSpecSplitter.cleanSimValue("nanoSIM + eSIM"))

        assertEquals("¥24,000", DeviceDetailSpecSplitter.formatPriceDisplay("24,000円"))
        assertEquals("¥9,800", DeviceDetailSpecSplitter.formatPriceDisplay("9800円"))
        assertEquals("¥124,800", DeviceDetailSpecSplitter.formatPriceDisplay("¥124,800"))

        assertEquals("CustomUI2.0", DeviceDetailSpecSplitter.extractSecondaryRom("Android 15 / CustomUI2.0"))
        assertEquals("", DeviceDetailSpecSplitter.extractSecondaryRom("Android 16"))

        val compactRear = DeviceDetailSpecSplitter.formatCompactCameraSpec("64MP + 8MP + 2MP")
        assertTrue(compactRear.contains("64"))
        assertTrue(compactRear.endsWith("MP"))
    }

    @Test
    fun newsNgWordsShortDateAndBackupRoundTripWorkCorrectly() {
        val articles = listOf(
            NewsArticleEntity(
                id = 1,
                title = "Android 18 Betaの最新機能まとめ",
                summary = "Pixel向け新機能",
                category = "Android",
                sourceName = "ケータイ Watch",
                sourceUrl = "https://example.com/android18",
                publishedAt = "2026/12/20",
            ),
            NewsArticleEntity(
                id = 2,
                title = "PR: 格安SIMキャンペーン告知",
                summary = "期間限定セール",
                category = "その他",
                sourceName = "ITmedia Mobile",
                sourceUrl = "https://example.com/pr-campaign",
                publishedAt = "2026-12-19",
            ),
        )

        val filtered = NewsSearchFilter.excludeNgWords(articles, listOf("PR:", "セール"))
        assertEquals(1, filtered.size)
        assertEquals("https://example.com/android18", filtered.first().sourceUrl)

        assertEquals("12/20", NewsSearchFilter.formatShortMonthDay("2026/12/20"))
        assertEquals("12/19", NewsSearchFilter.formatShortMonthDay("2026-12-19"))

        assertEquals(4, ScoreWeightPreset.entries.size)
        assertEquals(5f, ScoreWeightPreset.FELICA_PRACTICAL.weights.weightOf(ScoreAxis.FELICA), 0.001f)

        val bookmark = BookmarkedNewsArticle(
            title = "Android 18 Betaの最新機能まとめ",
            summary = "Pixel向け新機能",
            sourceName = "ケータイ Watch",
            sourceUrl = "https://example.com/android18",
            publishedAt = "2026/12/20",
            category = "Android",
            savedAt = 123456L,
        )
        val json = GadgetBackupManager.exportToJson(
            devices = emptyList(),
            compareSlots = emptyList(),
            settings = AppSettings(
                newsNgWords = listOf("PR:", "ネタバレ"),
                bookmarkedNews = listOf(bookmark),
                showReturnCountdown = true,
                returnTargetLabel = "契約端末",
                returnTargetDateIso = "2027-06-30",
            ),
        )
        val parsed = GadgetBackupManager.parseBackupJson(json).getOrThrow()
        assertEquals(listOf("PR:", "ネタバレ"), parsed.settings?.newsNgWords)
        assertEquals(1, parsed.bookmarkedNews.size)
        assertEquals("https://example.com/android18", parsed.bookmarkedNews.first().sourceUrl)
        assertEquals(true, parsed.settings?.showReturnCountdown)
        assertEquals("契約端末", parsed.settings?.returnTargetLabel)
        assertEquals("2027-06-30", parsed.settings?.returnTargetDateIso)

        // Old backup JSON without showReturnCountdown key must default safely to false
        val legacyWithoutToggle = """
            {
              "schemaVersion": 2,
              "appId": "my_gadget_hub",
              "devices": [],
              "settings": {
                "themeMode": "SYSTEM",
                "returnTargetLabel": "旧端末",
                "returnTargetDateIso": "2027-03-01"
              }
            }
        """.trimIndent()
        val legacyParsed = GadgetBackupManager.parseBackupJson(legacyWithoutToggle).getOrThrow()
        assertEquals(false, legacyParsed.settings?.showReturnCountdown)
        assertEquals("旧端末", legacyParsed.settings?.returnTargetLabel)
        assertEquals("2027-03-01", legacyParsed.settings?.returnTargetDateIso)
    }
}
