package com.amiami.gadgethub

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.amiami.gadgethub.data.DefaultRssFeeds
import com.amiami.gadgethub.data.DeviceCategory
import com.amiami.gadgethub.data.DeviceDetailStyle
import com.amiami.gadgethub.data.DeviceEntity
import com.amiami.gadgethub.data.DeviceOwnershipStatus
import com.amiami.gadgethub.data.GeminiChatService
import com.amiami.gadgethub.data.GeminiModelOption
import com.amiami.gadgethub.data.GeminiModelOptionCodec
import com.amiami.gadgethub.data.GeminiModelPolicy
import com.amiami.gadgethub.data.GeminiModelTier
import com.amiami.gadgethub.data.RssFeedSource
import com.amiami.gadgethub.util.DeviceCardExportOptions
import com.amiami.gadgethub.util.ShareImageExporter
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class V21PolishAndFeaturesTest {

    @Test
    fun versionMetadata_isBumpedToCurrentRelease() {
        assertEquals("2.2-beta4", BuildConfig.VERSION_NAME)
        assertEquals(11, BuildConfig.VERSION_CODE)
    }

    @Test
    fun rssFeedSource_roundTripsCategoryAndStaysBackwardCompatibleWithOldJson() {
        val customFeeds = listOf(
            RssFeedSource(
                id = "custom_1",
                name = "Test Tech Blog",
                url = "https://example.com/rss.xml",
                enabled = true,
                category = "ガジェット",
            ),
            RssFeedSource(
                id = "custom_2",
                name = "Audio Daily",
                url = "https://audio.example.com/feed",
                enabled = false,
                category = "オーディオ",
            ),
        )
        val encoded = DefaultRssFeeds.serialize(customFeeds)
        val decoded = DefaultRssFeeds.deserialize(encoded)
        assertEquals(2, decoded.size)
        assertEquals("ガジェット", decoded[0].category)
        assertEquals("オーディオ", decoded[1].category)
        assertFalse(decoded[1].enabled)

        // Legacy JSON saved prior to v2.1 without a "category" field must still deserialize cleanly
        val legacyJson = """[{"id":"legacy_1","name":"Legacy Feed","url":"https://legacy.example.com/rss","enabled":true}]"""
        val legacyDecoded = DefaultRssFeeds.deserialize(legacyJson)
        assertEquals(1, legacyDecoded.size)
        assertEquals("Legacy Feed", legacyDecoded[0].name)
        assertEquals("", legacyDecoded[0].category)
    }

    @Test
    fun geminiModelPolicy_filtersLegacy25ModelsRanksCurrentModelsAndResolvesFlashLiteFallback() {
        val rawDiscovered = listOf(
            GeminiModelOption("gemini-2.5-flash", "Gemini 2.5 Flash"),
            GeminiModelOption("gemini-2.0-flash", "Gemini 2.0 Flash"),
            GeminiModelOption("text-embedding-004", "Text Embedding"),
            GeminiModelOption("gemini-3.5-pro", "Gemini 3.5 Pro"),
            GeminiModelOption("gemini-3.5-flash", "Gemini 3.5 Flash"),
            GeminiModelOption("gemini-3.5-flash-lite", "Gemini 3.5 Flash-Lite"),
            GeminiModelOption("gemini-3.5-flash-lite-preview", "Gemini 3.5 Flash-Lite Preview"),
        )

        val ranked = GeminiModelPolicy.filterAndRankDiscoveredModels(rawDiscovered)
        // Legacy 2.5 / 2.0 and non-text embedding models are excluded when current models exist
        assertFalse(ranked.any { it.id.contains("2.5") || it.id.contains("2.0") || it.id.contains("embedding") })
        assertTrue(ranked.any { it.id == "gemini-3.5-flash-lite" && it.tier == GeminiModelTier.FAST_LITE })
        assertTrue(ranked.any { it.id == "gemini-3.5-flash" && it.tier == GeminiModelTier.STANDARD })
        assertTrue(ranked.any { it.id == "gemini-3.5-pro" && it.tier == GeminiModelTier.HIGH_PERF })

        // Stable 3.5 Flash-Lite preferred over preview variant
        assertEquals(
            "gemini-3.5-flash-lite",
            GeminiModelPolicy.resolveFlashLiteFallbackModelId(ranked),
        )

        // Codec round-trip
        val encoded = GeminiModelOptionCodec.serialize(ranked)
        val decoded = GeminiModelOptionCodec.deserialize(encoded)
        assertEquals(ranked.size, decoded.size)
        assertEquals(ranked.first().id, decoded.first().id)
        assertEquals(ranked.first().tier, decoded.first().tier)
    }

    @Test
    fun geminiModelPolicy_fallbackGuardMatrixMatchesSafetyRules() {
        val fallbackId = "gemini-3.5-flash-lite"

        // Transient / quota / missing model / empty response -> allow single fallback
        assertTrue(GeminiModelPolicy.shouldFallbackToFlashLite("gemini-3.5-pro", fallbackId, 503))
        assertTrue(GeminiModelPolicy.shouldFallbackToFlashLite("gemini-3.5-pro", fallbackId, 429))
        assertTrue(GeminiModelPolicy.shouldFallbackToFlashLite("gemini-3.5-pro", fallbackId, 404))
        assertTrue(GeminiModelPolicy.shouldFallbackToFlashLite("gemini-3.5-pro", fallbackId, 500))
        assertTrue(
            GeminiModelPolicy.shouldFallbackToFlashLite(
                currentModelId = "gemini-3.5-pro",
                fallbackModelId = fallbackId,
                httpStatusCode = 200,
                isEmptyOrUnusableResponse = true,
            ),
        )

        // Auth / permission / offline / already on 3.5 Flash-Lite -> NEVER retry
        assertFalse(GeminiModelPolicy.shouldFallbackToFlashLite("gemini-3.5-pro", fallbackId, 401))
        assertFalse(GeminiModelPolicy.shouldFallbackToFlashLite("gemini-3.5-pro", fallbackId, 403))
        assertFalse(
            GeminiModelPolicy.shouldFallbackToFlashLite(
                currentModelId = "gemini-3.5-pro",
                fallbackModelId = fallbackId,
                httpStatusCode = null,
                errorMessage = "UnknownHostException: Unable to resolve host",
            ),
        )
        assertFalse(GeminiModelPolicy.shouldFallbackToFlashLite("gemini-3.5-flash-lite", fallbackId, 503))
    }

    @Test
    fun geminiChatService_parsesOnlyRealThoughtSummaryAndRealGroundingLinks() {
        val jsonWithThoughtAndGrounding = """
            {
              "candidates": [
                {
                  "content": {
                    "parts": [
                      { "thought": true, "text": "Comparing SoC efficiency and battery capacity." },
                      { "text": "Xiaomi 15はコンパクトながら大容量バッテリーを備えています。" }
                    ]
                  },
                  "groundingMetadata": {
                    "groundingChunks": [
                      { "web": { "title": "Xiaomi Official", "uri": "https://www.mi.com/global/product/xiaomi-15/" } }
                    ]
                  }
                }
              ]
            }
        """.trimIndent()

        val reply = GeminiChatService.parseChatResponseJson(jsonWithThoughtAndGrounding)
        assertNotNull(reply)
        reply!!
        assertTrue(reply.answerText.contains("Xiaomi 15"))
        assertEquals("Comparing SoC efficiency and battery capacity.", reply.thoughtText)
        assertEquals(1, reply.sources.size)
        assertEquals("Xiaomi Official", reply.sources.first().title)

        val jsonWithoutThought = """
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
        val plainReply = GeminiChatService.parseChatResponseJson(jsonWithoutThought)
        assertNotNull(plainReply)
        assertEquals("", plainReply!!.thoughtText)
        assertTrue(plainReply.sources.isEmpty())
    }

    @Test
    fun shareImageExporter_rendersFourDistinctHighResStylesWithoutCrashing() = runBlocking {
        val samplePhone = DeviceEntity(
            id = 101L,
            name = "Xiaomi 15 Ultra",
            category = DeviceCategory.SMARTPHONE.name,
            ownershipStatus = DeviceOwnershipStatus.OWNED.name,
            manufacturer = "Xiaomi",
            osRom = "HyperOS 2.0",
            soc = "Snapdragon 8 Elite",
            memoryStorage = "16GB / 512GB",
            displaySpec = "6.73インチ AMOLED 120Hz",
            battery = "5410mAh",
            charging = "90W 有線 / 80W ワイヤレス",
            cameraRear = "50MP 1インチ + 200MP 望遠",
            weight = "226g",
            colorName = "ブラック",
            colorHex = 0xFF1F2430L,
        )

        val renderedByStyle = DeviceDetailStyle.entries.associateWith { style ->
            ShareImageExporter.renderDeviceCardBitmap(
                device = samplePhone,
                options = DeviceCardExportOptions(
                    style = style,
                    isDarkTheme = true,
                ),
            )
        }

        renderedByStyle.forEach { (style, bmp) ->
            assertTrue("Expected >=1080px width for $style, got ${bmp.width}", bmp.width >= 1080)
            assertTrue("Expected positive height for $style", bmp.height >= 1200)
        }

        // Verify that the 4 styles produce genuinely distinct visual backgrounds/layouts
        fun samplePixelSignature(bmp: android.graphics.Bitmap): List<Int> = listOf(
            bmp.getPixel(40, 40),
            bmp.getPixel(bmp.width / 2, 160),
            bmp.getPixel(bmp.width / 4, bmp.height / 3),
            bmp.getPixel((bmp.width * 3) / 4, bmp.height / 2),
        )

        val stdSig = samplePixelSignature(renderedByStyle[DeviceDetailStyle.STANDARD]!!)
        val nothingSig = samplePixelSignature(renderedByStyle[DeviceDetailStyle.NOTHING_OS]!!)
        val colorOsSig = samplePixelSignature(renderedByStyle[DeviceDetailStyle.COLOR_OS_17]!!)
        val hyperOsSig = samplePixelSignature(renderedByStyle[DeviceDetailStyle.HYPER_OS]!!)

        assertNotEquals(stdSig, nothingSig)
        assertNotEquals(nothingSig, colorOsSig)
        assertNotEquals(colorOsSig, hyperOsSig)
        assertNotEquals(stdSig, hyperOsSig)

        renderedByStyle.values.forEach { it.recycle() }

        // Also verify audio / watch / PC categories render cleanly across styles without error
        listOf(
            DeviceCategory.EARPHONES to "AirPods Pro 2",
            DeviceCategory.SMARTWATCH to "Apple Watch Series 10",
            DeviceCategory.PC to "MacBook Air 13 M4",
        ).forEach { (cat, title) ->
            val bmp = ShareImageExporter.renderDeviceCardBitmap(
                device = DeviceEntity(
                    id = 200L + cat.ordinal,
                    name = title,
                    category = cat.name,
                    ownershipStatus = DeviceOwnershipStatus.OWNED.name,
                    manufacturer = "Apple",
                ),
                options = DeviceCardExportOptions(
                    style = DeviceDetailStyle.COLOR_OS_17,
                    isDarkTheme = false,
                ),
            )
            assertEquals(1080, bmp.width)
            assertTrue(bmp.height >= 1200)
            bmp.recycle()
        }
    }
}
