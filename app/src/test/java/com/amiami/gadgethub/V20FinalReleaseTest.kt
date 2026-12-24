package com.amiami.gadgethub

import com.amiami.gadgethub.data.AiCompletedDeviceIdsCodec
import com.amiami.gadgethub.data.AudioFitType
import com.amiami.gadgethub.data.AudioSpecIconKey
import com.amiami.gadgethub.data.AudioSpecs
import com.amiami.gadgethub.data.AudioSubtype
import com.amiami.gadgethub.data.CategorySpecsCodec
import com.amiami.gadgethub.data.DeviceCategory
import com.amiami.gadgethub.data.DeviceEntity
import com.amiami.gadgethub.data.DeviceOwnershipStatus
import com.amiami.gadgethub.data.PcSpecIconKey
import com.amiami.gadgethub.data.PcSpecs
import com.amiami.gadgethub.data.PcSubtype
import com.amiami.gadgethub.data.WatchSpecIconKey
import com.amiami.gadgethub.ui.icons.AppIcons
import com.amiami.gadgethub.ui.icons.AudioIcons
import com.amiami.gadgethub.ui.icons.OsStyleIcons
import com.amiami.gadgethub.ui.icons.PcIcons
import com.amiami.gadgethub.ui.icons.WatchIcons
import com.amiami.gadgethub.util.AiErrorFormatter
import com.amiami.gadgethub.util.AiSpecCompletenessEvaluator
import com.amiami.gadgethub.util.CutoutOptions
import com.amiami.gadgethub.util.DeviceDetailSpecSplitter
import com.amiami.gadgethub.util.DeviceImageProcessor
import com.amiami.gadgethub.util.TapEraseSeed
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.net.SocketTimeoutException
import java.net.UnknownHostException

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class V20FinalReleaseTest {

    @Test
    fun versionMetadata_isBumpedToCurrentRelease() {
        assertEquals("2.2-beta4", BuildConfig.VERSION_NAME)
        assertEquals(11, BuildConfig.VERSION_CODE)
    }

    @Test
    fun aiErrorFormatter_mapsAllHttpAndNetworkErrorsToJapaneseGuidance() {
        val e503 = AiErrorFormatter.format("HTTP 503 UNAVAILABLE: This model is currently experiencing high demand.")
        assertEquals(503, e503.httpCode)
        assertTrue(e503.title.contains("503"))
        assertTrue(e503.suggestOpenAiSettings)

        val e429 = AiErrorFormatter.format("HTTP 429 RESOURCE_EXHAUSTED: Quota exceeded")
        assertEquals(429, e429.httpCode)
        assertTrue(e429.title.contains("429"))
        assertTrue(e429.suggestOpenAiSettings)

        val e401 = AiErrorFormatter.format("HTTP 401 UNAUTHENTICATED: API_KEY_INVALID")
        assertEquals(401, e401.httpCode)
        assertTrue(e401.title.contains("401"))
        assertTrue(e401.suggestOpenAiSettings)

        val e403 = AiErrorFormatter.format("HTTP 403 PERMISSION_DENIED")
        assertEquals(403, e403.httpCode)
        assertTrue(e403.title.contains("403"))
        assertTrue(e403.suggestOpenAiSettings)

        val e404 = AiErrorFormatter.format("HTTP 404 NOT_FOUND: models/gemini-x not found")
        assertEquals(404, e404.httpCode)
        assertTrue(e404.title.contains("404"))
        assertTrue(e404.suggestOpenAiSettings)

        val e400 = AiErrorFormatter.format("HTTP 400 INVALID_ARGUMENT: Search grounding unsupported")
        assertEquals(400, e400.httpCode)
        assertTrue(e400.title.contains("400"))
        assertTrue(e400.suggestOpenAiSettings)

        val e500 = AiErrorFormatter.format("HTTP 500 INTERNAL server error")
        assertEquals(500, e500.httpCode)
        assertFalse(e500.suggestOpenAiSettings)

        val eOffline = AiErrorFormatter.format(UnknownHostException("Unable to resolve host"))
        assertTrue(eOffline.title.contains("ネットワーク"))
        assertFalse(eOffline.suggestOpenAiSettings)

        val eTimeout = AiErrorFormatter.format(SocketTimeoutException("Read timed out"))
        assertTrue(eTimeout.title.contains("タイムアウト"))
        assertFalse(eTimeout.suggestOpenAiSettings)

        val eParse = AiErrorFormatter.format("JSON parse error: unexpected EOF")
        assertTrue(eParse.title.contains("読み取れませんでした"))
    }

    @Test
    fun detailSubtitle_deduplicatesStatusAndRepeatedTokens() {
        val earphones = DeviceEntity(
            id = 1L,
            name = "WF-1000XM5",
            category = DeviceCategory.EARPHONES.name,
            ownershipStatus = DeviceOwnershipStatus.OWNED.name,
            role = "持ってる",
            colorName = "ブラック",
            categorySpecsJson = CategorySpecsCodec.encodeAudioSpecs(
                AudioSpecs(
                    subtype = AudioSubtype.TWS.name,
                    fitType = AudioFitType.CANAL.name,
                ),
            ).orEmpty(),
        )
        val subtitle = DeviceDetailSpecSplitter.buildDetailSubtitle(earphones)
        val tokens = subtitle.split(" · ")
        assertEquals("持ってる", tokens.first())
        assertEquals(1, tokens.count { it == "持ってる" })
        assertTrue(tokens.contains("完全ワイヤレス"))
        assertTrue(tokens.contains("カナル型"))
        assertTrue(tokens.contains("ブラック"))
    }

    @Test
    fun aiSpecCompletenessEvaluator_respectsCategorySubtypesAndCompletedIds() {
        val wiredEarphones = DeviceEntity(
            id = 10L,
            name = "IER-M9",
            category = DeviceCategory.EARPHONES.name,
            categorySpecsJson = CategorySpecsCodec.encodeAudioSpecs(
                AudioSpecs(
                    subtype = AudioSubtype.WIRED_EARPHONE.name,
                    fitType = AudioFitType.CANAL.name,
                    driverConfig = "5BAドライバー",
                    wiredTerminal = "3.5mm / 4.4mm",
                ),
            ).orEmpty(),
        )
        assertTrue(AiSpecCompletenessEvaluator.missingCoreFields(wiredEarphones).isEmpty())
        assertFalse(
            AiSpecCompletenessEvaluator.shouldShowAiCompletion(
                device = wiredEarphones,
                aiEnabled = true,
                completedDeviceIds = emptySet(),
            ),
        )

        val desktopPc = DeviceEntity(
            id = 11L,
            name = "Custom RTX PC",
            category = DeviceCategory.PC.name,
            categorySpecsJson = CategorySpecsCodec.encodePcSpecs(
                PcSpecs(
                    subtype = PcSubtype.DESKTOP_TOWER.name,
                    cpuModel = "Ryzen 7 9800X3D",
                    gpuModel = "RTX 5080",
                    memoryCapacityGb = "32",
                    storageSummary = "2TB NVMe SSD",
                    osType = "Windows 11 Pro",
                ),
            ).orEmpty(),
        )
        assertTrue(AiSpecCompletenessEvaluator.missingCoreFields(desktopPc).isEmpty())
        assertFalse(
            AiSpecCompletenessEvaluator.shouldShowAiCompletion(
                device = desktopPc,
                aiEnabled = true,
                completedDeviceIds = emptySet(),
            ),
        )

        val incompletePhone = DeviceEntity(
            id = 12L,
            name = "Pixel 9 Pro",
            category = DeviceCategory.SMARTPHONE.name,
            soc = "Tensor G4",
        )
        assertTrue(AiSpecCompletenessEvaluator.hasMissingCoreSpecs(incompletePhone))
        assertTrue(
            AiSpecCompletenessEvaluator.shouldShowAiCompletion(
                device = incompletePhone,
                aiEnabled = true,
                completedDeviceIds = emptySet(),
            ),
        )
        assertFalse(
            AiSpecCompletenessEvaluator.shouldShowAiCompletion(
                device = incompletePhone,
                aiEnabled = true,
                completedDeviceIds = setOf(12L),
            ),
        )

        val encoded = AiCompletedDeviceIdsCodec.serialize(setOf(12L, 42L))
        assertEquals(setOf(12L, 42L), AiCompletedDeviceIdsCodec.deserialize(encoded))
    }

    @Test
    fun cutoutProcessor_handlesOffWhiteBackdropInteriorWhitesAndTapErase() {
        val w = 40
        val h = 40
        val offWhite = 0xFFF1F1F3.toInt()
        val darkSubject = 0xFF1F2430.toInt()
        val interiorWhite = 0xFFFCFCFC.toInt()
        val pixels = IntArray(w * h) { offWhite }

        // Put a dark corner artifact in top-left 2x2 to prove 8-patch median sampling stays resilient
        for (y in 0..1) {
            for (x in 0..1) {
                pixels[y * w + x] = 0xFF303030.toInt()
            }
        }

        // Draw a thick dark ring (e.g. smartwatch strap / bezel) from (10..29, 10..29)
        for (y in 10..29) {
            for (x in 10..29) {
                pixels[y * w + x] = darkSubject
            }
        }
        // Enclosed interior white pocket (15..24, 15..24)
        for (y in 15..24) {
            for (x in 15..24) {
                pixels[y * w + x] = interiorWhite
            }
        }

        // 1) Exterior-only mode removes off-white backdrop but preserves enclosed interior white
        val exteriorOnly = DeviceImageProcessor.processPixels(
            srcPixels = pixels,
            width = w,
            height = h,
            options = CutoutOptions(
                applyCutout = true,
                tolerance = 0.32f,
                edgeSmoothness = 0.35f,
                autoCrop = false,
                removeInteriorWhites = false,
            ),
        )
        assertEquals(0, (exteriorOnly.pixels[5 * w + 35] ushr 24) and 0xFF) // exterior off-white cleared
        assertTrue(((exteriorOnly.pixels[12 * w + 12] ushr 24) and 0xFF) > 200) // subject kept
        assertTrue(((exteriorOnly.pixels[20 * w + 20] ushr 24) and 0xFF) > 200) // interior white preserved

        // 2) Interior white removal clears the enclosed pocket too
        val withInteriorRemoved = DeviceImageProcessor.processPixels(
            srcPixels = pixels,
            width = w,
            height = h,
            options = CutoutOptions(
                applyCutout = true,
                tolerance = 0.32f,
                edgeSmoothness = 0.35f,
                autoCrop = false,
                removeInteriorWhites = true,
            ),
        )
        assertEquals(0, (withInteriorRemoved.pixels[20 * w + 20] ushr 24) and 0xFF) // interior pocket cleared
        assertTrue(((withInteriorRemoved.pixels[12 * w + 12] ushr 24) and 0xFF) > 200) // subject still intact

        // 3) Tap-to-erase seed at center (0.5, 0.5) erases only the enclosed interior pocket
        val withTapErase = DeviceImageProcessor.processPixels(
            srcPixels = pixels,
            width = w,
            height = h,
            options = CutoutOptions(
                applyCutout = true,
                tolerance = 0.32f,
                edgeSmoothness = 0.35f,
                autoCrop = false,
                removeInteriorWhites = false,
                tapEraseSeeds = listOf(TapEraseSeed(xNorm = 0.5f, yNorm = 0.5f, tolerance = 0.25f)),
            ),
        )
        assertEquals(0, (withTapErase.pixels[20 * w + 20] ushr 24) and 0xFF) // tapped pocket cleared
        assertTrue(((withTapErase.pixels[12 * w + 12] ushr 24) and 0xFF) > 200) // dark ring intact
    }

    @Test
    fun officialMaterialSymbolsIcons_instantiateWithoutPathErrors() {
        AudioSpecIconKey.entries.forEach { key ->
            assertNotNull(AudioIcons.forSpecKey(key))
        }
        WatchSpecIconKey.entries.forEach { key ->
            assertNotNull(WatchIcons.forSpecKey(key))
        }
        PcSpecIconKey.entries.forEach { key ->
            assertNotNull(PcIcons.forSpecKey(key))
        }

        val coreIcons = listOf(
            AppIcons.Style,
            AppIcons.Brush,
            AppIcons.Restore,
            AppIcons.Payments,
            AppIcons.GraphicEq,
            AppIcons.SpatialAudio,
            AppIcons.Bluetooth,
            AppIcons.Headphones,
            AppIcons.Watch,
            AppIcons.Laptop,
            AppIcons.Computer,
            AppIcons.Storage,
            AppIcons.BatteryFull,
            AppIcons.WaterDrop,
            AppIcons.Wifi,
            AppIcons.GeminiSparkle,
            OsStyleIcons.CpuChip,
            OsStyleIcons.DualLensCamera,
            OsStyleIcons.RamModule,
            OsStyleIcons.StorageGrid,
            OsStyleIcons.BatteryCapsule,
            OsStyleIcons.ColorOsCpuChip,
            OsStyleIcons.ColorOsRamChip,
        )
        coreIcons.forEach { icon ->
            assertNotNull(icon)
        }
    }
}
