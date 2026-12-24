package com.amiami.gadgethub

import android.content.Context
import android.view.LayoutInflater
import androidx.activity.BackEventCompat
import androidx.test.core.app.ApplicationProvider
import com.amiami.gadgethub.data.AppUpdateService
import com.amiami.gadgethub.data.AppVersionComparator
import com.amiami.gadgethub.data.UpdateChannel
import com.amiami.gadgethub.data.UpdateChannelPolicy
import com.amiami.gadgethub.ui.components.PredictiveBackMotionMath
import com.amiami.gadgethub.ui.components.PredictiveBackTransform
import com.amiami.gadgethub.ui.screens.AboutChangelogCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class V22StableReleaseTest {

    // 1. Predictive Back progress clamping, deadband smoothing, transform math, and API/low-RAM safety
    @Test
    fun predictiveBackMotionMath_clampsSmoothsAndGuardsLegacyAndLowRamDevices() {
        // Clamping guards NaN, Infinity, negative, and overflow
        assertEquals(0f, PredictiveBackMotionMath.clampProgress(Float.NaN), 0.0001f)
        assertEquals(0f, PredictiveBackMotionMath.clampProgress(Float.POSITIVE_INFINITY), 0.0001f)
        assertEquals(0f, PredictiveBackMotionMath.clampProgress(-0.25f), 0.0001f)
        assertEquals(1f, PredictiveBackMotionMath.clampProgress(1.8f), 0.0001f)
        assertEquals(0.42f, PredictiveBackMotionMath.clampProgress(0.42f), 0.0001f)

        // Smoothing suppresses tiny micro-tremors within deadband and interpolates real movement
        val suppressed = PredictiveBackMotionMath.smoothProgress(previous = 0.25f, incoming = 0.251f)
        assertEquals(0.25f, suppressed, 0.0001f)
        val moved = PredictiveBackMotionMath.smoothProgress(previous = 0.20f, incoming = 0.60f, alpha = 0.5f)
        assertEquals(0.40f, moved, 0.001f)
        assertEquals(0f, PredictiveBackMotionMath.smoothProgress(previous = 0.30f, incoming = 0f), 0.0001f)
        assertEquals(1f, PredictiveBackMotionMath.smoothProgress(previous = 0.85f, incoming = 1f), 0.0001f)

        // API 24-33, reduced-motion, and low-RAM devices safely disable offscreen visual transforms
        assertFalse(PredictiveBackMotionMath.shouldEnableVisualTransform(sdkInt = 24, reduceMotion = false, isLowRamDevice = false))
        assertFalse(PredictiveBackMotionMath.shouldEnableVisualTransform(sdkInt = 33, reduceMotion = false, isLowRamDevice = false))
        assertFalse(PredictiveBackMotionMath.shouldEnableVisualTransform(sdkInt = 35, reduceMotion = true, isLowRamDevice = false))
        assertFalse(PredictiveBackMotionMath.shouldEnableVisualTransform(sdkInt = 35, reduceMotion = false, isLowRamDevice = true))
        assertTrue(PredictiveBackMotionMath.shouldEnableVisualTransform(sdkInt = 34, reduceMotion = false, isLowRamDevice = false))
        assertTrue(PredictiveBackMotionMath.shouldEnableVisualTransform(sdkInt = 36, reduceMotion = false, isLowRamDevice = false))

        // Disabled or near-zero progress returns Identity cleanly
        assertEquals(
            PredictiveBackTransform.Identity,
            PredictiveBackMotionMath.computeTransform(
                progress = 0.5f,
                swipeEdge = BackEventCompat.EDGE_LEFT,
                maxShiftPx = 72f,
                maxElevationPx = 36f,
                enableVisualTransform = false,
            ),
        )
        assertEquals(
            PredictiveBackTransform.Identity,
            PredictiveBackMotionMath.computeTransform(
                progress = 0.0005f,
                swipeEdge = BackEventCompat.EDGE_LEFT,
                maxShiftPx = 72f,
                maxElevationPx = 36f,
                enableVisualTransform = true,
            ),
        )

        // Active drag computes bounded scale, integer-snapped translationX, opposite edge sign, and quantized corner bucket
        val leftTransform = PredictiveBackMotionMath.computeTransform(
            progress = 0.5f,
            swipeEdge = BackEventCompat.EDGE_LEFT,
            maxShiftPx = 72f,
            maxElevationPx = 36f,
            enableVisualTransform = true,
        )
        assertTrue(leftTransform.isActive)
        assertTrue(leftTransform.scale in 0.92f..0.99f)
        assertTrue(leftTransform.translationX > 0f)
        assertEquals(leftTransform.translationX, leftTransform.translationX.toInt().toFloat(), 0.0001f)
        assertTrue(leftTransform.cornerBucket in 1..PredictiveBackMotionMath.CORNER_BUCKET_COUNT)

        val rightTransform = PredictiveBackMotionMath.computeTransform(
            progress = 0.5f,
            swipeEdge = BackEventCompat.EDGE_RIGHT,
            maxShiftPx = 72f,
            maxElevationPx = 36f,
            enableVisualTransform = true,
        )
        assertTrue(rightTransform.translationX < 0f)
        assertEquals(-leftTransform.translationX, rightTransform.translationX, 0.0001f)
    }

    // 2. All 3 Widgets: appwidget-provider XML attributes, RemoteViews-only previewLayout validation, and resource inflation
    @Test
    fun widgetProvidersAndPreviews_haveValidRemoteViewsLayoutsFallbackImagesAndDescriptions() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val inflater = LayoutInflater.from(context)

        // Inflate all 3 preview layouts via standard LayoutInflater and verify fallback previewImages & descriptions resolve
        val previewLayouts = listOf(
            R.layout.widget_preview_return_countdown,
            R.layout.widget_preview_device_spec,
            R.layout.widget_preview_owned_smartphones,
        )
        previewLayouts.forEach { layoutRes ->
            val view = inflater.inflate(layoutRes, null)
            assertNotNull("Expected preview layout to inflate cleanly", view)
        }

        val previewImages = listOf(
            R.drawable.widget_preview_img_return_countdown,
            R.drawable.widget_preview_img_device_spec,
            R.drawable.widget_preview_img_owned_smartphones,
        )
        previewImages.forEach { drawableRes ->
            assertNotNull("Expected fallback previewImage drawable to load", context.getDrawable(drawableRes))
        }

        val descriptions = listOf(
            context.getString(R.string.widget_return_countdown_desc),
            context.getString(R.string.widget_device_spec_desc),
            context.getString(R.string.widget_owned_smartphones_desc),
        )
        descriptions.forEach { desc ->
            assertTrue("Widget description must be non-blank", desc.isNotBlank())
            assertTrue("Widget description should stay concise (<= 30 chars): $desc", desc.length <= 30)
        }

        // Locate app/src/main/res directory for static XML verification
        val resRoot = listOf(
            File("src/main/res"),
            File("app/src/main/res"),
        ).firstOrNull { it.exists() && it.isDirectory }
        assertNotNull("Expected res directory to be readable in unit test workspace", resRoot)

        val providerExpectations = listOf(
            Triple("widget_return_countdown_info.xml", "@layout/widget_preview_return_countdown", "@drawable/widget_preview_img_return_countdown"),
            Triple("widget_device_spec_info.xml", "@layout/widget_preview_device_spec", "@drawable/widget_preview_img_device_spec"),
            Triple("widget_owned_smartphones_info.xml", "@layout/widget_preview_owned_smartphones", "@drawable/widget_preview_img_owned_smartphones"),
        )
        providerExpectations.forEach { (providerFile, expectedLayout, expectedImage) ->
            val xml = File(resRoot!!, "xml/$providerFile").readText()
            assertTrue("$providerFile missing previewLayout=$expectedLayout", xml.contains("android:previewLayout=\"$expectedLayout\""))
            assertTrue("$providerFile missing previewImage=$expectedImage", xml.contains("android:previewImage=\"$expectedImage\""))
            assertTrue("$providerFile missing description", xml.contains("android:description=\"@string/widget_"))
            assertTrue("$providerFile missing tools:targetApi=\"s\"", xml.contains("tools:targetApi=\"s\""))
        }

        // Verify all 3 preview layout XMLs strictly use RemoteViews-compatible tags only
        val forbiddenRemoteViewsTokens = listOf(
            "ConstraintLayout",
            "CardView",
            "MaterialCardView",
            "ComposeView",
            "RecyclerView",
            "ViewPager",
            "androidx.",
            "com.google.android.material.",
            "Glance",
            "com.amiami.gadgethub.",
        )
        val previewFiles = listOf(
            "widget_preview_return_countdown.xml",
            "widget_preview_device_spec.xml",
            "widget_preview_owned_smartphones.xml",
        )
        previewFiles.forEach { layoutFile ->
            val xml = File(resRoot!!, "layout/$layoutFile").readText()
            forbiddenRemoteViewsTokens.forEach { forbidden ->
                assertFalse(
                    "$layoutFile must not contain RemoteViews-incompatible token '$forbidden'",
                    xml.contains(forbidden),
                )
            }
            assertNotEquals(-1, xml.indexOf("LinearLayout"))
        }

        // Also ensure backup rules do not contain domain="cache" (release lint guard)
        val backupXml = File(resRoot!!, "xml/backup_rules.xml").readText()
        val dataExtractionXml = File(resRoot, "xml/data_extraction_rules.xml").readText()
        assertFalse(backupXml.contains("domain=\"cache\""))
        assertFalse(dataExtractionXml.contains("domain=\"cache\""))
    }

    // 3. SemVer, Update Channel transition from v2.2-beta* -> v2.2 stable, Changelog, and Repo identity
    @Test
    fun v22StableRelease_ordersAfterAllBetasAndUpdatesBothChannels() {
        assertEquals("com.amiami.gadgethub", BuildConfig.APPLICATION_ID)
        assertEquals("2.2", BuildConfig.VERSION_NAME)
        assertEquals(12, BuildConfig.VERSION_CODE)
        assertEquals("xiaomi-ops710/GadgetHub", AppUpdateService.UPDATE_REPO)

        assertFalse(AppVersionComparator.isPrereleaseVersion("2.2"))
        assertFalse(UpdateChannelPolicy.isRunningBetaVersion("2.2"))
        assertFalse(UpdateChannelPolicy.shouldShowBetaDowngradeGuidance("2.2", UpdateChannel.STABLE))

        // Full SemVer chain: 2.1 < 2.2-beta1 < 2.2-beta2 < 2.2-beta3 < 2.2-beta4 < 2.2
        val chain = listOf("2.1", "2.2-beta1", "2.2-beta2", "2.2-beta3", "2.2-beta4", "2.2")
        for (i in 0 until chain.lastIndex) {
            val older = chain[i]
            val newer = chain[i + 1]
            assertTrue("Expected $older < $newer", AppVersionComparator.compare(older, newer) < 0)
            assertTrue("Expected $newer to be newer than $older", AppVersionComparator.isNewer(newer, older))
        }

        // Beta users upgrading to stable v2.2 on BOTH Stable and Beta channels
        val releasesJson = """
            [
              {
                "tag_name": "v2.2",
                "name": "v2.2",
                "body": "正式版リリース",
                "draft": false,
                "prerelease": false,
                "html_url": "https://github.com/xiaomi-ops710/GadgetHub/releases/tag/v2.2",
                "assets": [
                  {
                    "name": "gadgethub-v2.2-release.apk",
                    "size": 12345678,
                    "browser_download_url": "https://github.com/xiaomi-ops710/GadgetHub/releases/download/v2.2/gadgethub-v2.2-release.apk"
                  }
                ]
              },
              {
                "tag_name": "v2.2-beta4",
                "name": "v2.2-beta4",
                "body": "Beta 4",
                "draft": false,
                "prerelease": true,
                "html_url": "https://github.com/xiaomi-ops710/GadgetHub/releases/tag/v2.2-beta4",
                "assets": [
                  {
                    "name": "gadgethub-v2.2-beta4-release.apk",
                    "size": 12345000,
                    "browser_download_url": "https://github.com/xiaomi-ops710/GadgetHub/releases/download/v2.2-beta4/gadgethub-v2.2-beta4-release.apk"
                  }
                ]
              }
            ]
        """.trimIndent()

        val stablePick = AppUpdateService.parseReleaseListJson(releasesJson, includePrereleases = false)
        val betaPick = AppUpdateService.parseReleaseListJson(releasesJson, includePrereleases = true)
        assertNotNull(stablePick)
        assertNotNull(betaPick)
        assertEquals("v2.2", stablePick!!.tagName)
        assertEquals("v2.2", betaPick!!.tagName)
        assertTrue(AppVersionComparator.isNewer(stablePick.tagName, "2.2-beta4"))
        assertTrue(AppVersionComparator.isNewer(betaPick.tagName, "2.2-beta4"))
        assertFalse(AppVersionComparator.isNewer(stablePick.tagName, "2.2"))

        // Changelog catalog: Stable hides all betas and puts v2.2 first; Beta also puts v2.2 first
        val stableChangelog = AboutChangelogCatalog.filterForChannel(UpdateChannel.STABLE)
        assertEquals("v2.2", stableChangelog.first().versionTag)
        assertTrue(stableChangelog.first().isLatest)
        assertFalse(stableChangelog.first().isPrerelease)
        assertTrue(stableChangelog.none { it.isPrerelease })
        assertTrue(stableChangelog.none { it.versionTag.contains("beta", ignoreCase = true) })

        val betaChangelog = AboutChangelogCatalog.filterForChannel(UpdateChannel.BETA)
        assertEquals("v2.2", betaChangelog.first().versionTag)
        assertTrue(betaChangelog.first().isLatest)
        assertFalse(betaChangelog.first().isPrerelease)
        assertTrue(betaChangelog.any { it.versionTag == "v2.2-beta4" && it.isPrerelease })
    }
}
