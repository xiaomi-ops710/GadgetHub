package com.amiami.gadgethub

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.amiami.gadgethub.data.DefaultRssFeeds
import com.amiami.gadgethub.data.DeviceCategory
import com.amiami.gadgethub.data.DeviceEntity
import com.amiami.gadgethub.data.GeminiSpecService
import com.amiami.gadgethub.data.RssNewsRepository
import com.amiami.gadgethub.data.SecureApiKeyStore
import com.amiami.gadgethub.util.ScoreAxis
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class NeuralRssGeminiTest {

    @Test
    fun parseRss20ExtractsMediaEnclosureAndCategory() {
        val rss20 = """
            <?xml version="1.0" encoding="UTF-8"?>
            <rss version="2.0" xmlns:media="http://search.yahoo.com/mrss/">
              <channel>
                <title>ITmedia Mobile</title>
                <item>
                  <title>Xiaomi新モデルが国内発表、FeliCa対応</title>
                  <link>https://www.itmedia.co.jp/mobile/articles/2605/01/news001.html</link>
                  <description><![CDATA[<p>シャオミ最新モデルの詳細</p>]]></description>
                  <pubDate>Fri, 18 Dec 2026 12:30:00 +0900</pubDate>
                  <enclosure url="https://image.itmedia.co.jp/mobile/2605/xiaomi_sample.jpg" type="image/jpeg" />
                </item>
              </channel>
            </rss>
        """.trimIndent()

        val items = RssNewsRepository.parseRssXml(
            xml = rss20,
            fallbackSourceName = "ITmedia Mobile",
            baseUrl = "https://rss.itmedia.co.jp/rss/2.0/mobile.xml",
        )

        assertEquals(1, items.size)
        val article = items.first()
        assertEquals("Xiaomi新モデルが国内発表、FeliCa対応", article.title)
        assertEquals("Xiaomi", article.category)
        assertEquals("https://image.itmedia.co.jp/mobile/2605/xiaomi_sample.jpg", article.imageUrl)
        assertTrue(article.publishedAt.startsWith("2026-12-18"))
    }

    @Test
    fun parseRss10RdfAndImgInDescription() {
        val rdf = """
            <?xml version="1.0" encoding="UTF-8"?>
            <rdf:RDF
              xmlns:rdf="http://www.w3.org/1999/02/22-rdf-syntax-ns#"
              xmlns="http://purl.org/rss/1.0/"
              xmlns:dc="http://purl.org/dc/elements/1.1/">
              <channel rdf:about="https://k-tai.watch.impress.co.jp/">
                <title>ケータイ Watch</title>
              </channel>
              <item rdf:about="https://k-tai.watch.impress.co.jp/docs/news/200001.html">
                <title>Pixel 10とAndroid 16の新機能まとめ</title>
                <link>https://k-tai.watch.impress.co.jp/docs/news/200001.html</link>
                <description><![CDATA[<img src="/img/ktw/pixel10.png" /> Google最新アップデート]]></description>
                <dc:date>2026-12-18T10:15:00+09:00</dc:date>
              </item>
            </rdf:RDF>
        """.trimIndent()

        val items = RssNewsRepository.parseRssXml(
            xml = rdf,
            fallbackSourceName = "ケータイ Watch",
            baseUrl = "https://k-tai.watch.impress.co.jp/data/rss/1.0/ktw/feed.rdf",
        )

        assertEquals(1, items.size)
        val article = items.first()
        assertEquals("Android", article.category)
        assertEquals("https://k-tai.watch.impress.co.jp/img/ktw/pixel10.png", article.imageUrl)
        assertEquals("Google最新アップデート", article.summary)
    }

    @Test
    fun parseAtomFeedExtractsAlternateLinkAndEnclosureImage() {
        val atom = """
            <?xml version="1.0" encoding="UTF-8"?>
            <feed xmlns="http://www.w3.org/2005/Atom">
              <title>Mobile Feed</title>
              <entry>
                <title>iOS 19のバッテリー最適化とiPhone新機能</title>
                <link rel="alternate" href="https://example.com/ios19" />
                <link rel="enclosure" type="image/webp" href="https://example.com/ios19-hero.webp" />
                <summary>Appleの次期アップデート概要</summary>
                <updated>2026-12-17T08:00:00Z</updated>
              </entry>
            </feed>
        """.trimIndent()

        val items = RssNewsRepository.parseRssXml(
            xml = atom,
            fallbackSourceName = "Mobile Feed",
            baseUrl = "https://example.com/feed.atom",
        )

        assertEquals(1, items.size)
        assertEquals("iOS", items.first().category)
        assertEquals("https://example.com/ios19", items.first().sourceUrl)
        assertEquals("https://example.com/ios19-hero.webp", items.first().imageUrl)
    }

    @Test
    fun extractOgImageSupportsBothAttributeOrdersAndRelativeUrls() {
        val html1 = """
            <html><head>
              <meta content="/assets/hero.jpg" property="og:image" />
            </head></html>
        """.trimIndent()
        assertEquals(
            "https://k-tai.watch.impress.co.jp/assets/hero.jpg",
            RssNewsRepository.extractOgImageUrl(html1, "https://k-tai.watch.impress.co.jp/docs/1.html"),
        )

        val html2 = """
            <html><head>
              <meta name="twitter:image" content="https://cdn.example.com/card.webp">
            </head></html>
        """.trimIndent()
        assertEquals(
            "https://cdn.example.com/card.webp",
            RssNewsRepository.extractOgImageUrl(html2, "https://example.com/post"),
        )
    }

    @Test
    fun parseAvailableModelsFiltersGenerateContentGeminiModels() {
        val raw = """
            {
              "models": [
                {
                  "name": "models/gemini-2.5-flash",
                  "displayName": "Gemini 2.5 Flash",
                  "supportedGenerationMethods": ["generateContent", "countTokens"]
                },
                {
                  "name": "models/text-embedding-004",
                  "displayName": "Text Embedding",
                  "supportedGenerationMethods": ["embedContent"]
                },
                {
                  "name": "models/gemini-2.5-flash-lite",
                  "displayName": "Gemini 2.5 Flash Lite",
                  "supportedGenerationMethods": ["generateContent"]
                }
              ]
            }
        """.trimIndent()

        val models = GeminiSpecService.parseAvailableModelsJson(raw)
        assertEquals(2, models.size)
        assertTrue(models.any { it.id == "gemini-2.5-flash" })
        assertTrue(models.any { it.id == "gemini-2.5-flash-lite" })
        assertFalse(models.any { it.id.contains("embedding") })
    }

    @Test
    fun parseSpecDraftHandlesMarkdownFencedJsonAndMergeBlankOnly() {
        val fenced = """
            検索結果をもとに整理しました。
            ```json
            {
              "name": "Pixel 10 Pro",
              "manufacturer": "Google",
              "category": "SMARTPHONE",
              "osRom": "Android 16",
              "soc": "Tensor G5",
              "memoryStorage": "16GB / 256GB",
              "displaySpec": "6.3型 120Hz フラットOLED",
              "battery": "4870mAh",
              "charging": "有線30W / ワイヤレス対応",
              "speaker": "ステレオスピーカー",
              "weight": "199g",
              "felicaSupport": "対応",
              "simInfo": "nanoSIM + eSIM",
              "waterResistance": "IP68",
              "bandNotes": "n79対応",
              "referencePrice": "約159,900円",
              "colorName": "オブシディアン",
              "colorHex": "#20242A",
              "summaryMemo": "コンパクトな望遠対応フラッグシップ",
              "scores": {
                "display": 5,
                "performance": 4,
                "battery": 4,
                "charging": 3,
                "lightness": 4,
                "felica": 5,
                "speaker": 4,
                "value": 3
              }
            }
            ```
        """.trimIndent()

        val draft = GeminiSpecService.parseSpecDraftJson(fenced, "Pixel 10 Pro")
        assertEquals("Pixel 10 Pro", draft.name)
        assertEquals(DeviceCategory.SMARTPHONE, draft.category)
        assertEquals("Tensor G5", draft.soc)
        assertEquals(5, draft.axisScores[ScoreAxis.FELICA])
        assertEquals(0xFF20242AL, draft.colorHex)

        val existing = DeviceEntity(
            name = "Pixel 10 Pro",
            osRom = "Android 16（実機確認済）",
            soc = "",
            battery = "未確認",
        )
        val merged = draft.mergeIntoDevice(existing, overwriteAll = false)
        assertEquals("Android 16（実機確認済）", merged.osRom)
        assertEquals("Tensor G5", merged.soc)
        assertEquals("4870mAh", merged.battery)
        assertTrue(merged.isAiDraft)
    }

    @Test
    fun secureApiKeyStoreRoundTripAndClear() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = SecureApiKeyStore(context)
        store.clearApiKey()
        assertFalse(store.hasApiKey())

        val sampleKey = listOf("AI", "zaSyTestExampleKey12345").joinToString("")
        store.saveApiKey(sampleKey)
        assertTrue(store.hasApiKey())
        assertEquals(sampleKey, store.getApiKey())

        store.clearApiKey()
        assertFalse(store.hasApiKey())
        assertEquals("", store.getApiKey())
    }

    @Test
    fun geminiHttpErrorFormattingMasksApiKeyAndPreservesStatusDetail() {
        val fakeKey = listOf("AI", "zaSyDummyKeyForRedactionTest9988").joinToString("")
        val body429 = """
            {
              "error": {
                "code": 429,
                "message": "Quota exceeded for key $fakeKey on metric google_search",
                "status": "RESOURCE_EXHAUSTED"
              }
            }
        """.trimIndent()

        val formatted429 = GeminiSpecService.formatHttpError(
            statusCode = 429,
            responseBody = body429,
            target = "gemini-2.5-flash",
            apiKeyToMask = fakeKey,
        )
        assertTrue(formatted429.contains("HTTP 429"))
        assertTrue(formatted429.contains("RESOURCE_EXHAUSTED"))
        assertFalse("API key must never leak in error output", formatted429.contains(fakeKey))
        assertTrue(formatted429.contains("***"))

        val body400 = """
            {
              "error": {
                "code": 400,
                "message": "Tool google_search is not supported with responseMimeType",
                "status": "INVALID_ARGUMENT"
              }
            }
        """.trimIndent()
        val formatted400 = GeminiSpecService.formatHttpError(
            statusCode = 400,
            responseBody = body400,
            target = "gemini-2.5-flash",
        )
        assertTrue(formatted400.contains("HTTP 400"))
        assertTrue(formatted400.contains("INVALID_ARGUMENT"))
        assertFalse(formatted400.contains("429"))
    }

    @Test
    fun parseSpecDraftHandlesNullsNumericFieldsAndProseWithBraces() {
        val messy = """
            以下が最新スペックです（参考: {出典メモ}）。
            ```json
            {
              "name": "POCO F7",
              "manufacturer": null,
              "category": "SMARTPHONE",
              "osRom": "HyperOS 2",
              "soc": "Snapdragon 8s Gen 4",
              "memoryStorage": "12GB / 256GB",
              "displaySpec": null,
              "battery": 6500,
              "charging": "90W",
              "speaker": "null",
              "weight": 215.7,
              "felicaSupport": false,
              "simInfo": ["nanoSIM", "eSIM"],
              "waterResistance": "IP68",
              "referencePrice": null,
              "colorName": "",
              "colorHex": "invalid",
              "summaryMemo": "大容量バッテリーモデル",
              "scores": {
                "display": "4",
                "performance": 5.0,
                "battery": 99,
                "lightness": null
              }
            }
            ```
            補足: 数値は変更される場合があります {注意}。
        """.trimIndent()

        val draft = GeminiSpecService.parseSpecDraftJson(messy, "POCO F7")
        assertEquals("POCO F7", draft.name)
        assertEquals("", draft.manufacturer)
        assertEquals("", draft.displaySpec)
        assertEquals("", draft.speaker)
        assertEquals("6500mAh", draft.battery)
        assertEquals("215.7g", draft.weight)
        assertEquals("非対応", draft.felicaSupport)
        assertEquals("nanoSIM / eSIM", draft.simInfo)
        assertEquals(4, draft.axisScores[ScoreAxis.FLAT_DISPLAY])
        assertEquals(5, draft.axisScores[ScoreAxis.PERFORMANCE])
        assertEquals(5, draft.axisScores[ScoreAxis.BATTERY_CHARGING])
        assertEquals(null, draft.axisScores[ScoreAxis.SIZE_WEIGHT])
    }

    @Test
    fun rssFeedDeserializationFiltersCorruptEntriesAndFallsBack() {
        val mixed = """
            [
              {"id": "null", "name": "null", "url": "javascript:alert(1)", "enabled": true},
              {"id": "valid1", "name": "Custom Tech", "url": "https://example.com/rss.xml", "enabled": false}
            ]
        """.trimIndent()

        val parsed = DefaultRssFeeds.deserialize(mixed)
        assertEquals(1, parsed.size)
        assertEquals("valid1", parsed.first().id)
        assertEquals("Custom Tech", parsed.first().name)
        assertFalse(parsed.first().enabled)

        val broken = DefaultRssFeeds.deserialize("{not valid json")
        assertEquals(DefaultRssFeeds.initial.size, broken.size)
    }
}
