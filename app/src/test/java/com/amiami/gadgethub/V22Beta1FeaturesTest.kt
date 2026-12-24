package com.amiami.gadgethub

import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.amiami.gadgethub.data.AppUpdateService
import com.amiami.gadgethub.data.AppVersionComparator
import com.amiami.gadgethub.tile.QuickSettingsTileRoutes
import com.amiami.gadgethub.util.AppDeepLinkDestination
import com.amiami.gadgethub.util.AppDeepLinks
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class V22Beta1FeaturesTest {

    @Test
    fun versionMetadata_isV22StableWithPrereleaseDetection() {
        assertEquals("com.amiami.gadgethub", BuildConfig.APPLICATION_ID)
        assertEquals("2.2", BuildConfig.VERSION_NAME)
        assertEquals(12, BuildConfig.VERSION_CODE)
        assertFalse(AppVersionComparator.isPrereleaseVersion(BuildConfig.VERSION_NAME))
        assertTrue(AppVersionComparator.isPrereleaseVersion("2.2-beta1"))
        assertFalse(AppVersionComparator.isPrereleaseVersion("2.2"))
        assertFalse(AppVersionComparator.isPrereleaseVersion("v2.1.0"))
        assertTrue(AppVersionComparator.isPrereleaseVersion("v2.2-rc1"))
        assertTrue(AppVersionComparator.isPrereleaseVersion("2.2-alpha.2"))
    }

    @Test
    fun semVerComparator_ordersPrereleasesAndStableCorrectly() {
        // Core & beta progression: 2.1 < 2.2-beta1 < 2.2-beta2 < 2.2-beta3 < 2.2-beta10 < 2.2
        assertTrue(AppVersionComparator.compare("2.1", "2.2-beta1") < 0)
        assertTrue(AppVersionComparator.compare("2.2-beta1", "2.2-beta2") < 0)
        assertTrue(AppVersionComparator.compare("2.2-beta2", "2.2-beta3") < 0)
        assertTrue(AppVersionComparator.compare("2.2-beta3", "2.2-beta10") < 0)
        assertTrue(AppVersionComparator.compare("2.2-beta10", "2.2") < 0)

        // Stage ordering: alpha < beta < rc < stable
        assertTrue(AppVersionComparator.compare("2.2-alpha1", "2.2-beta1") < 0)
        assertTrue(AppVersionComparator.compare("2.2-beta1", "2.2-rc1") < 0)
        assertTrue(AppVersionComparator.compare("2.2-rc1", "2.2") < 0)

        // Normalization & equality
        assertEquals(0, AppVersionComparator.compare("v2.2-beta.1", "2.2-beta1"))
        assertEquals(0, AppVersionComparator.compare("2.2-beta1+build42", "v2.2-beta1"))
        assertTrue(AppVersionComparator.isNewer("v2.2-beta2", "2.2-beta1"))
        assertTrue(AppVersionComparator.isNewer("v2.2", "2.2-beta1"))
        assertFalse(AppVersionComparator.isNewer("v2.1", "2.2-beta1"))

        // Malformed inputs never throw
        assertEquals(0, AppVersionComparator.compare("", ""))
        assertTrue(AppVersionComparator.compare("2.2-beta1", "invalid-tag") > 0)
    }

    @Test
    fun releaseListParser_filtersDraftsAndPrereleasesByChannel() {
        val sampleReleasesJson = """
            [
              {
                "tag_name": "v2.3-beta1",
                "name": "Draft Future Beta",
                "draft": true,
                "prerelease": true,
                "html_url": "https://github.com/xiaomi-ops710/GadgetHub/releases/tag/v2.3-beta1",
                "assets": []
              },
              {
                "tag_name": "v2.2-beta2",
                "name": "GadgetHub v2.2 Beta 2",
                "draft": false,
                "prerelease": true,
                "html_url": "https://github.com/xiaomi-ops710/GadgetHub/releases/tag/v2.2-beta2",
                "assets": [
                  {
                    "name": "gadgethub-v2.2-beta2-release.apk",
                    "size": 14000000,
                    "content_type": "application/vnd.android.package-archive",
                    "browser_download_url": "https://github.com/xiaomi-ops710/GadgetHub/releases/download/v2.2-beta2/gadgethub-v2.2-beta2-release.apk"
                  }
                ]
              },
              {
                "tag_name": "v2.2-beta1",
                "name": "GadgetHub v2.2 Beta 1",
                "draft": false,
                "prerelease": true,
                "html_url": "https://github.com/xiaomi-ops710/GadgetHub/releases/tag/v2.2-beta1",
                "assets": []
              },
              {
                "tag_name": "v2.1",
                "name": "GadgetHub v2.1",
                "draft": false,
                "prerelease": false,
                "html_url": "https://github.com/xiaomi-ops710/GadgetHub/releases/tag/v2.1",
                "assets": []
              }
            ]
        """.trimIndent()

        // Beta OFF -> excludes draft and prerelease -> picks v2.1
        val stableOnly = AppUpdateService.parseReleaseListJson(
            rawJson = sampleReleasesJson,
            includePrereleases = false,
        )
        assertNotNull(stableOnly)
        assertEquals("v2.1", stableOnly!!.tagName)
        assertFalse(stableOnly.isPrerelease)

        // Beta ON -> excludes draft, includes prerelease -> picks highest SemVer v2.2-beta2
        val withBeta = AppUpdateService.parseReleaseListJson(
            rawJson = sampleReleasesJson,
            includePrereleases = true,
        )
        assertNotNull(withBeta)
        assertEquals("v2.2-beta2", withBeta!!.tagName)
        assertTrue(withBeta.isPrerelease)
        assertNotNull(withBeta.apkAsset)
    }

    @Test
    fun shareReceiveHelper_extractsDeviceQueryAndUrlFromCommonApps() {
        val amazonShare = ShareReceiveHelper.parseSharedText(
            subject = "Xiaomi 15 Ultra 16GB/512GB - Amazon.co.jp",
            text = "Xiaomi 15 Ultra 16GB/512GB https://www.amazon.co.jp/dp/B0EXAMPLE123",
        )
        assertNotNull(amazonShare)
        assertEquals("Xiaomi 15 Ultra 16GB/512GB", amazonShare!!.suggestedQuery)
        assertEquals("https://www.amazon.co.jp/dp/B0EXAMPLE123", amazonShare.url)

        val urlOnlyShare = ShareReceiveHelper.parseSharedText(
            subject = null,
            text = "https://kakaku.com/item/J0000045678/。",
        )
        assertNotNull(urlOnlyShare)
        assertEquals("", urlOnlyShare!!.suggestedQuery)
        assertEquals("https://kakaku.com/item/J0000045678/", urlOnlyShare.url)

        val htmlMeta = ShareReceiveHelper.parseHtmlMetadata(
            html = """
                <html><head>
                  <title>価格.com - SONY WF-1000XM5 価格比較</title>
                  <meta property="og:title" content="SONY WF-1000XM5 &amp; ケース" />
                  <meta name="description" content="ノイズキャンセリング対応ワイヤレスイヤホン" />
                </head></html>
            """.trimIndent(),
            resolvedUrl = "https://kakaku.com/item/J0000045678/",
        )
        assertNotNull(htmlMeta)
        assertEquals("SONY WF-1000XM5 & ケース", htmlMeta!!.title)
        assertEquals("ノイズキャンセリング対応ワイヤレスイヤホン", htmlMeta.description)
        assertEquals(
            "SONY WF-1000XM5 & ケース",
            ShareReceiveHelper.refineQueryWithMetadata(urlOnlyShare, htmlMeta),
        )
    }

    @Test
    fun shareReceiveHelper_rejectsPrivateAddressesAndUnsafeSchemes() {
        // Allowed public URLs
        assertTrue(ShareReceiveHelper.isSafePublicHttpUrl("https://www.amazon.co.jp/dp/B012345678"))
        assertTrue(ShareReceiveHelper.isSafePublicHttpUrl("http://example.com/gadget"))

        // Rejected schemes
        assertFalse(ShareReceiveHelper.isSafePublicHttpUrl("javascript:alert(1)"))
        assertFalse(ShareReceiveHelper.isSafePublicHttpUrl("file:///etc/passwd"))
        assertFalse(ShareReceiveHelper.isSafePublicHttpUrl("ftp://example.com/file.txt"))
        assertFalse(ShareReceiveHelper.isSafePublicHttpUrl("content://com.example/item"))
        assertFalse(ShareReceiveHelper.isSafePublicHttpUrl("https://user:pass@example.com/secret"))

        // Rejected localhost / private / loopback / link-local hosts & IP literals
        val blockedUrls = listOf(
            "http://localhost/admin",
            "http://sub.localhost:8080/test",
            "http://printer.local/status",
            "http://metadata.internal/latest",
            "http://127.0.0.1/status",
            "http://127.0.1.1:8080/",
            "http://10.0.0.1/router",
            "http://172.16.0.1/",
            "http://172.31.255.254/",
            "http://192.168.1.1/",
            "http://169.254.169.254/latest/meta-data/",
            "http://0.0.0.0/",
            "http://100.64.0.1/",
            "http://[::1]/",
            "http://[fc00::1]/",
            "http://[fe80::1]/",
        )
        blockedUrls.forEach { url ->
            assertFalse("Expected blocked URL: $url", ShareReceiveHelper.isSafePublicHttpUrl(url))
        }
    }

    @Test
    fun appDeepLinks_parsesAndClearsShareAndQuickTileIntents() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        // ACTION_SEND parsing & clearing
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Pixel 9a")
            putExtra(Intent.EXTRA_TEXT, "Pixel 9a https://store.google.com/jp/product/pixel_9a")
        }
        val parsedShare = AppDeepLinks.parseIntent(shareIntent)
        assertTrue(parsedShare is AppDeepLinkDestination.SharedContent)
        val payload = (parsedShare as AppDeepLinkDestination.SharedContent).payload
        assertEquals("Pixel 9a", payload.suggestedQuery)
        assertEquals("https://store.google.com/jp/product/pixel_9a", payload.url)

        AppDeepLinks.clearIntent(shareIntent)
        assertEquals(Intent.ACTION_MAIN, shareIntent.action)
        assertNull(shareIntent.getStringExtra(Intent.EXTRA_TEXT))
        assertNull(AppDeepLinks.parseIntent(shareIntent))

        // Quick Settings Tile routes & AI OFF branch
        assertEquals(AppDeepLinks.ACTION_OPEN_NEWS, QuickSettingsTileRoutes.ACTION_TILE_NEWS)
        assertEquals(AppDeepLinks.ACTION_OPEN_COMPARE, QuickSettingsTileRoutes.ACTION_TILE_COMPARE)
        assertEquals(AppDeepLinks.ACTION_OPEN_AI_CHAT, QuickSettingsTileRoutes.ACTION_TILE_AI_CHAT)
        assertEquals(AppDeepLinks.ACTION_OPEN_SETTINGS_AI, QuickSettingsTileRoutes.ACTION_TILE_SETTINGS_AI)

        assertEquals(AppDeepLinkDestination.AiChat, QuickSettingsTileRoutes.resolveAiTileDestination(aiEnabled = true))
        assertEquals(AppDeepLinkDestination.SettingsAiGuide, QuickSettingsTileRoutes.resolveAiTileDestination(aiEnabled = false))
        assertNull(QuickSettingsTileRoutes.resolveAiTileSubtitle(aiEnabled = true))
        assertEquals("オフ", QuickSettingsTileRoutes.resolveAiTileSubtitle(aiEnabled = false))

        val newsIntent = AppDeepLinks.createIntent(context, AppDeepLinkDestination.News)
        assertEquals(AppDeepLinkDestination.News, AppDeepLinks.parseIntent(newsIntent))

        val compareIntent = AppDeepLinks.createIntent(context, AppDeepLinkDestination.Compare)
        assertEquals(AppDeepLinkDestination.Compare, AppDeepLinks.parseIntent(compareIntent))

        val settingsAiIntent = AppDeepLinks.createIntent(context, AppDeepLinkDestination.SettingsAiGuide)
        assertEquals(AppDeepLinkDestination.SettingsAiGuide, AppDeepLinks.parseIntent(settingsAiIntent))
    }
}
