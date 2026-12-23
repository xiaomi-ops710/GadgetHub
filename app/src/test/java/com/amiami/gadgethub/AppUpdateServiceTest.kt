package com.amiami.gadgethub

import android.content.Context
import android.provider.Settings
import androidx.test.core.app.ApplicationProvider
import com.amiami.gadgethub.data.ApkInstallerHelper
import com.amiami.gadgethub.data.AppUpdateService
import com.amiami.gadgethub.data.AppVersionComparator
import com.amiami.gadgethub.data.GitHubApkAsset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.nio.file.Files

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AppUpdateServiceTest {

    @Test
    fun buildConfig_hasPackageNameAndVersion2_2Beta3() {
        assertEquals("com.amiami.gadgethub", BuildConfig.APPLICATION_ID)
        assertEquals("2.2-beta3", BuildConfig.VERSION_NAME)
        assertEquals(10, BuildConfig.VERSION_CODE)
        assertEquals("v2.2-beta3", AppVersionComparator.formatDisplayVersion(BuildConfig.VERSION_NAME))
    }

    @Test
    fun formatDisplayVersion_prefixesSingleVWithoutDuplicating() {
        assertEquals("v1.0", AppVersionComparator.formatDisplayVersion("1.0"))
        assertEquals("v1.0", AppVersionComparator.formatDisplayVersion("v1.0"))
        assertEquals("v1.0", AppVersionComparator.formatDisplayVersion("V1.0"))
        assertEquals("v1.0", AppVersionComparator.formatDisplayVersion("vv1.0"))
        assertEquals("v2.3.4", AppVersionComparator.formatDisplayVersion("  v2.3.4  "))
        assertEquals("v0.0", AppVersionComparator.formatDisplayVersion(""))
    }

    @Test
    fun versionComparison_usesNumericSegmentsWithZeroPadding() {
        assertTrue(AppVersionComparator.isNewer("v1.1", "1.0"))
        assertTrue(AppVersionComparator.isNewer("v1.10", "v1.2"))
        assertTrue(AppVersionComparator.compare("v1.10", "v1.2") > 0)
        assertEquals(0, AppVersionComparator.compare("v1.0", "v1.0.0"))
        assertFalse(AppVersionComparator.isNewer("v1.0.0", "1.0"))
        assertFalse(AppVersionComparator.isNewer("v1.0", "1.0"))
        assertFalse(AppVersionComparator.isNewer("v0.9.9", "1.0"))
        assertTrue(AppVersionComparator.isNewer("V2.0.0-beta.1", "v1.9.9"))
        assertTrue(AppVersionComparator.compare("1.2-rc1", "v1.2.0") < 0)
    }

    @Test
    fun parseLatestReleaseJson_selectsReleaseUniversalApkAndValidatesUrls() {
        val sampleJson = """
            {
              "tag_name": "v1.2",
              "name": "GadgetHub v1.2",
              "body": "- 機能改善\n- バグ修正",
              "html_url": "https://github.com/xiaomi-ops710/GadgetHub/releases/tag/v1.2",
              "published_at": "2026-12-20T00:00:00Z",
              "assets": [
                {
                  "name": "app-debug.apk",
                  "size": 10000000,
                  "content_type": "application/vnd.android.package-archive",
                  "browser_download_url": "https://github.com/xiaomi-ops710/GadgetHub/releases/download/v1.2/app-debug.apk"
                },
                {
                  "name": "gadgethub-v1.2-universal-release.apk",
                  "size": 12582912,
                  "content_type": "application/vnd.android.package-archive",
                  "browser_download_url": "https://github.com/xiaomi-ops710/GadgetHub/releases/download/v1.2/gadgethub-v1.2-universal-release.apk"
                }
              ]
            }
        """.trimIndent()

        val parsed = AppUpdateService.parseLatestReleaseJson(sampleJson)
        assertNotNull(parsed)
        parsed!!
        assertEquals("v1.2", parsed.tagName)
        assertEquals("v1.2", parsed.displayVersion)
        assertEquals("https://github.com/xiaomi-ops710/GadgetHub/releases/tag/v1.2", parsed.htmlUrl)
        assertEquals("gadgethub-v1.2-universal-release.apk", parsed.apkAsset?.name)
        assertEquals("12.0 MB", AppUpdateService.formatFileSize(parsed.apkAsset!!.sizeBytes))
    }

    @Test
    fun parseLatestReleaseJson_handlesMissingApkAndUnsafeHtmlUrl() {
        val sampleJson = """
            {
              "tag_name": "1.1",
              "name": "",
              "body": "",
              "html_url": "http://malicious.example.com/fake",
              "assets": []
            }
        """.trimIndent()

        val parsed = AppUpdateService.parseLatestReleaseJson(sampleJson)
        assertNotNull(parsed)
        parsed!!
        assertEquals("v1.1", parsed.displayVersion)
        assertEquals(AppUpdateService.FALLBACK_RELEASES_WEB_URL, parsed.htmlUrl)
        assertNull(parsed.apkAsset)
    }

    @Test
    fun selectBestApkAsset_ignoresNonHttpsAndNonApkAssets() {
        val result = AppUpdateService.selectBestApkAsset(
            listOf(
                GitHubApkAsset("checksums.txt", 128, "https://github.com/a/b/checksums.txt", "text/plain"),
                GitHubApkAsset("insecure.apk", 1024, "http://github.com/a/b/insecure.apk", "application/vnd.android.package-archive"),
            ),
        )
        assertNull(result)
    }

    @Test
    fun mapHttpErrorMessage_returnsClearJapaneseMessages() {
        assertTrue(AppUpdateService.mapHttpErrorMessage(404).contains("未公開"))
        assertTrue(AppUpdateService.mapHttpErrorMessage(403).contains("アクセス制限"))
        assertTrue(AppUpdateService.mapHttpErrorMessage(429).contains("アクセス制限"))
        assertTrue(AppUpdateService.mapHttpErrorMessage(500).contains("500"))
    }

    @Test
    fun downloadHelpers_sanitizeFileNameValidateZipHeaderAndCleanupStaleFiles() {
        assertEquals("app-release.apk", AppUpdateService.sanitizeApkFileName("../evil/app-release.apk"))
        assertEquals("update_1.apk", AppUpdateService.sanitizeApkFileName("update 1"))
        assertEquals(
            "5.0 MB / 10.0 MB",
            AppUpdateService.formatDownloadProgressMb(5L * 1024 * 1024, 10L * 1024 * 1024),
        )
        assertEquals(
            "2.5 MB",
            AppUpdateService.formatDownloadProgressMb((2.5 * 1024 * 1024).toLong(), null),
        )

        val tempCache = Files.createTempDirectory("gadgethub_updates_test").toFile()
        try {
            val updatesDir = AppUpdateService.updatesDir(tempCache)
            val validApk = File(updatesDir, "keep.apk").apply {
                writeBytes(byteArrayOf(0x50, 0x4B, 0x03, 0x04, 0x14, 0x00))
            }
            val invalidFile = File(updatesDir, "old.apk").apply {
                writeText("<html>404</html>")
            }
            val stalePart = File(updatesDir, "interrupted.apk.part").apply {
                writeBytes(byteArrayOf(0x01, 0x02))
            }

            assertTrue(AppUpdateService.hasValidZipHeader(validApk))
            assertFalse(AppUpdateService.hasValidZipHeader(invalidFile))

            AppUpdateService.cleanupOldUpdates(tempCache, keepFile = validApk)
            assertTrue(validApk.exists())
            assertFalse(invalidFile.exists())
            assertFalse(stalePart.exists())
        } finally {
            tempCache.deleteRecursively()
        }
    }

    @Test
    fun apkInstallerHelper_buildsUnknownSourcesSettingsIntentForPackage() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val intent = ApkInstallerHelper.buildUnknownSourcesSettingsIntent(context)
        assertEquals(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, intent.action)
        assertEquals("package:${context.packageName}", intent.data?.toString())
    }
}
