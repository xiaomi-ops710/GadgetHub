package com.amiami.gadgethub

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.test.core.app.ApplicationProvider
import com.amiami.gadgethub.data.AiChatCodec
import com.amiami.gadgethub.data.AiChatMessageEntity
import com.amiami.gadgethub.data.AiChatThreadEntity
import com.amiami.gadgethub.data.AppSettings
import com.amiami.gadgethub.data.BackupArchiveFormat
import com.amiami.gadgethub.data.DeviceCategory
import com.amiami.gadgethub.data.DeviceEntity
import com.amiami.gadgethub.data.DeviceIllustrationPreset
import com.amiami.gadgethub.data.DeviceOwnershipStatus
import com.amiami.gadgethub.data.GadgetZipBackupManager
import com.amiami.gadgethub.data.HistoryEventType
import com.amiami.gadgethub.data.IllustrationCutoutType
import com.amiami.gadgethub.data.IllustrationDeviceType
import com.amiami.gadgethub.data.IllustrationFrameColor
import com.amiami.gadgethub.data.OwnershipHistoryEntity
import com.amiami.gadgethub.util.AppDeepLinkDestination
import com.amiami.gadgethub.util.AppDeepLinks
import com.amiami.gadgethub.util.AppShortcutManager
import com.amiami.gadgethub.util.CompareTableExportOptions
import com.amiami.gadgethub.util.DeviceCardExportOptions
import com.amiami.gadgethub.util.DeviceIllustrationBitmapRenderer
import com.amiami.gadgethub.util.ExportAspectRatio
import com.amiami.gadgethub.util.GadgetStatisticsCalculator
import com.amiami.gadgethub.util.SocFamily
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.file.Files
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class V13FeaturesTest {

    // ===== 1. GadgetStatisticsCalculator Tests =====

    @Test
    fun classifySocFamily_mapsMajorChipsetFamiliesAccurately() {
        assertEquals(SocFamily.SNAPDRAGON, GadgetStatisticsCalculator.classifySocFamily("Snapdragon 8 Elite"))
        assertEquals(SocFamily.SNAPDRAGON, GadgetStatisticsCalculator.classifySocFamily("Qualcomm SM8650-AB"))
        assertEquals(SocFamily.DIMENSITY, GadgetStatisticsCalculator.classifySocFamily("MediaTek Dimensity 9400"))
        assertEquals(SocFamily.DIMENSITY, GadgetStatisticsCalculator.classifySocFamily("Helio G99"))
        assertEquals(SocFamily.APPLE, GadgetStatisticsCalculator.classifySocFamily("Apple A18 Pro"))
        assertEquals(SocFamily.APPLE, GadgetStatisticsCalculator.classifySocFamily("M4 Chip"))
        assertEquals(SocFamily.TENSOR, GadgetStatisticsCalculator.classifySocFamily("Google Tensor G4"))
        assertEquals(SocFamily.EXYNOS, GadgetStatisticsCalculator.classifySocFamily("Samsung Exynos 2400"))
        assertEquals(SocFamily.KIRIN, GadgetStatisticsCalculator.classifySocFamily("HiSilicon Kirin 9010"))
        assertEquals(SocFamily.OTHER_OR_UNSET, GadgetStatisticsCalculator.classifySocFamily(""))
        assertEquals(SocFamily.OTHER_OR_UNSET, GadgetStatisticsCalculator.classifySocFamily("Unisoc T616"))
    }

    @Test
    fun computeStatistics_handlesEmptyDatasetGracefullyWithNullAverages() {
        val snapshot = GadgetStatisticsCalculator.computeStatistics(
            devices = emptyList(),
            history = emptyList(),
        )
        assertEquals(0, snapshot.totalDeviceCount)
        assertEquals(0, snapshot.ownedCount)
        assertNull(snapshot.totalPurchaseYen)
        assertNull(snapshot.totalRecoveryYen)
        assertNull(snapshot.netSpendYen)
        assertNull(snapshot.recoveryRatePercent)
        assertNull(snapshot.averageUsageMonths)
        assertTrue(snapshot.manufacturerShares.isEmpty())
        assertTrue(snapshot.yearlyFinance.isEmpty())
        assertTrue(snapshot.longestCompanions.isEmpty())
    }

    @Test
    fun computeStatistics_aggregatesFinanceManufacturersSocAndCompanions() {
        val devices = listOf(
            DeviceEntity(
                id = 1L,
                name = "iPhone 16 Pro",
                category = DeviceCategory.SMARTPHONE.name,
                ownershipStatus = DeviceOwnershipStatus.OWNED.name,
                isOwned = true,
                soc = "Apple A18 Pro",
                purchasePriceYen = 160_000,
                resalePriceYen = 0,
                purchaseDate = "2024/09",
                usageMonthsManual = 18,
            ),
            DeviceEntity(
                id = 2L,
                name = "Xiaomi 14 Ultra",
                category = DeviceCategory.SMARTPHONE.name,
                ownershipStatus = DeviceOwnershipStatus.PAST.name,
                isOwned = false,
                soc = "Snapdragon 8 Gen 3",
                purchasePriceYen = 180_000,
                resalePriceYen = 120_000,
                purchaseDate = "2024/03",
                usageMonthsManual = 10,
            ),
            DeviceEntity(
                id = 3L,
                name = "Pixel 9",
                category = DeviceCategory.SMARTPHONE.name,
                ownershipStatus = DeviceOwnershipStatus.OWNED.name,
                isOwned = true,
                soc = "Google Tensor G4",
                purchasePriceYen = 120_000,
                resalePriceYen = 0,
                purchaseDate = "2025/01",
                usageMonthsManual = 24,
            ),
            DeviceEntity(
                id = 4L,
                name = "OPPO Find X8",
                category = DeviceCategory.SMARTPHONE.name,
                ownershipStatus = DeviceOwnershipStatus.WISHLIST.name,
                isOwned = false,
                soc = "Dimensity 9400",
            ),
        )
        val history = listOf(
            OwnershipHistoryEntity(
                id = 10L,
                deviceName = "Xiaomi 14 Ultra",
                linkedDeviceId = 2L,
                startDate = "2024/03",
                endDate = "2025/01",
                isCurrent = false,
                eventType = HistoryEventType.SOLD.name,
            ),
        )

        val stat = GadgetStatisticsCalculator.computeStatistics(devices, history)
        assertEquals(4, stat.totalDeviceCount)
        assertEquals(2, stat.ownedCount)
        assertEquals(1, stat.pastCount)
        assertEquals(1, stat.wishlistCount)
        assertEquals(460_000, stat.totalPurchaseYen)
        assertEquals(120_000, stat.totalRecoveryYen)
        assertEquals(340_000, stat.netSpendYen)
        assertEquals(26, stat.recoveryRatePercent) // 120000 / 460000 = 26.08%

        // Yearly aggregation (2024 has iPhone 16 Pro + Xiaomi 14 Ultra; 2025 has Pixel 9)
        val y2024 = stat.yearlyFinance.firstOrNull { it.year == 2024 }
        val y2025 = stat.yearlyFinance.firstOrNull { it.year == 2025 }
        assertNotNull(y2024)
        assertNotNull(y2025)
        assertEquals(340_000, y2024!!.purchaseTotalYen)
        assertEquals(120_000, y2024.recoveryTotalYen)
        assertEquals(220_000, y2024.netSpendYen)
        assertEquals(120_000, y2025!!.purchaseTotalYen)
        assertEquals(0, y2025.recoveryTotalYen)

        // Longest companion ranking: Pixel 9 (24m) > iPhone 16 Pro (18m) > Xiaomi 14 Ultra (10m)
        assertTrue(stat.longestCompanions.size >= 3)
        assertEquals("Pixel 9", stat.longestCompanions.first().device.name)
        assertEquals(24, stat.longestCompanions.first().usageMonths)
    }

    // ===== 2. Full ZIP Backup & Security (Zip Slip / API Key Exclusion / Image Path Remapping) =====

    @Test
    fun zipBackup_roundTripPreservesDataImagesPresetAndExcludesApiKey() = runBlocking {
        val tempRoot = Files.createTempDirectory("gadgethub_zip_test").toFile()
        try {
            val photoFile = File(tempRoot, "orig_device_photo.png").apply {
                writeBytes(byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 1, 2, 3, 4))
            }
            val heroFile = File(tempRoot, "orig_hero_bg.jpg").apply {
                writeBytes(byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte(), 5, 6, 7))
            }
            val chatImgFile = File(tempRoot, "orig_chat_img.png").apply {
                writeBytes(byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 9, 8, 7, 6))
            }

            val presetUri = DeviceIllustrationPreset(
                deviceType = IllustrationDeviceType.SMARTPHONE,
                cutout = IllustrationCutoutType.DYNAMIC_ISLAND,
                frameColor = IllustrationFrameColor.BLUE,
            ).toUriString()

            val devices = listOf(
                DeviceEntity(
                    id = 11L,
                    name = "Photo Device",
                    category = DeviceCategory.SMARTPHONE.name,
                    ownershipStatus = DeviceOwnershipStatus.OWNED.name,
                    isOwned = true,
                    imagePath = photoFile.absolutePath,
                ),
                DeviceEntity(
                    id = 12L,
                    name = "Preset Device",
                    category = DeviceCategory.SMARTPHONE.name,
                    ownershipStatus = DeviceOwnershipStatus.OWNED.name,
                    isOwned = true,
                    imagePath = presetUri,
                ),
            )
            val settings = AppSettings(
                colorOsHeroBgPath = heroFile.absolutePath,
                colorOsHeroBgScrimAlpha = 0.42f,
            )
            val thread = AiChatThreadEntity(id = 77L, title = "カメラ比較", createdAt = 1000L, updatedAt = 2000L)
            val msg = AiChatMessageEntity(
                id = 1L,
                threadId = 77L,
                role = AiChatMessageEntity.ROLE_USER,
                text = "この端末どう？",
                imagePathsJson = AiChatCodec.encodeStringList(listOf(chatImgFile.absolutePath)),
                createdAt = 1500L,
            )

            val zipOut = ByteArrayOutputStream()
            val exportedImagesCount = GadgetZipBackupManager.exportFullBackupZip(
                devices = devices,
                compareSlots = emptyList(),
                settings = settings,
                ownershipHistory = emptyList(),
                chatThreads = listOf(thread to listOf(msg)),
                outputStream = zipOut,
            ).getOrThrow()

            assertEquals(3, exportedImagesCount) // 1 device photo + 1 hero bg + 1 chat img (preset NOT duplicated)

            val zipBytes = zipOut.toByteArray()
            assertTrue(GadgetZipBackupManager.hasZipMagicHeader(zipBytes))

            // Verify API key string is never written anywhere in the ZIP bytes
            val rawAscii = String(zipBytes, Charsets.ISO_8859_1)
            assertFalse(rawAscii.contains("AIza"))
            assertFalse(rawAscii.contains("geminiApiKey"))

            // Inspect ZIP into staging directory
            val stagingDir = File(tempRoot, "staging").apply { mkdirs() }
            val inspected = GadgetZipBackupManager.inspectZipInputStream(
                inputStream = ByteArrayInputStream(zipBytes),
                stagingRoot = stagingDir,
            ).getOrThrow()

            assertEquals(BackupArchiveFormat.ZIP, inspected.format)
            assertEquals(2, inspected.payload.devices.size)
            assertEquals(3, inspected.imageCount)
            assertEquals(1, inspected.chatThreads.size)
            assertNotNull(inspected.colorOsHeroBgEntry)
            assertEquals(0.42f, inspected.colorOsHeroBgScrimAlpha ?: 0f, 0.001f)

            // Preset URI preserved verbatim
            val presetRec = inspected.payload.devices.first { it.entity.name == "Preset Device" }
            assertEquals(presetUri, presetRec.entity.imagePath)

            // Local photo remapped to a brand-new UUID filename inside target dir (NOT original path)
            val devEntry = inspected.deviceImageEntries[11L]
            assertNotNull(devEntry)
            val restoredDir = File(tempRoot, "restored_internal").apply { mkdirs() }
            val remappedPath = GadgetZipBackupManager.copyStagedImageToInternalDir(
                stagingRoot = inspected.extractedImagesDir,
                entryRelativePath = devEntry!!,
                targetDir = restoredDir,
                filePrefix = "dev_restore",
            )
            assertNotNull(remappedPath)
            assertNotEquals(photoFile.absolutePath, remappedPath)
            assertTrue(File(remappedPath!!).canonicalPath.startsWith(restoredDir.canonicalPath))
            assertTrue(File(remappedPath).exists())

            inspected.cleanupStaging()
            assertFalse(stagingDir.exists())
        } finally {
            tempRoot.deleteRecursively()
        }
    }

    @Test
    fun zipBackup_rejectsZipSlipAndMaliciousEntryPaths() {
        assertNull(GadgetZipBackupManager.validateZipEntryPath("../evil.png"))
        assertNull(GadgetZipBackupManager.validateZipEntryPath("images/../../etc/passwd"))
        assertNull(GadgetZipBackupManager.validateZipEntryPath("/etc/passwd"))
        assertNull(GadgetZipBackupManager.validateZipEntryPath("C:\\Windows\\evil.png"))
        assertNull(GadgetZipBackupManager.validateZipEntryPath("images/test\u0000.png"))
        assertNull(GadgetZipBackupManager.validateZipEntryPath("unexpected_root_file.sh"))
        assertEquals("manifest.json", GadgetZipBackupManager.validateZipEntryPath("manifest.json"))
        assertEquals("images/devices/dev_1.png", GadgetZipBackupManager.validateZipEntryPath("images/devices/dev_1.png"))

        // Verify inspectZipInputStream throws on a crafted Zip Slip archive
        val tempRoot = Files.createTempDirectory("gadgethub_zipslip_test").toFile()
        try {
            val maliciousZip = ByteArrayOutputStream()
            ZipOutputStream(maliciousZip).use { zos ->
                zos.putNextEntry(ZipEntry("images/../../escaped.png"))
                zos.write("pwned".toByteArray())
                zos.closeEntry()
            }
            val stagingDir = File(tempRoot, "staging").apply { mkdirs() }
            val result = GadgetZipBackupManager.inspectZipInputStream(
                inputStream = ByteArrayInputStream(maliciousZip.toByteArray()),
                stagingRoot = stagingDir,
            )
            assertTrue(result.isFailure)
        } finally {
            tempRoot.deleteRecursively()
        }
    }

    // ===== 3. Dynamic App Shortcuts (AI ON = 4, AI OFF = 3) =====

    @Test
    fun appShortcuts_includesAiWhenEnabledAndExcludesImmediatelyWhenDisabled() {
        val enabledSpecs = AppShortcutManager.buildShortcutSpecs(aiEnabled = true)
        assertEquals(4, enabledSpecs.size)
        assertTrue(enabledSpecs.any { it.id == AppShortcutManager.SHORTCUT_ID_NEWS })
        assertTrue(enabledSpecs.any { it.id == AppShortcutManager.SHORTCUT_ID_COMPARE })
        assertTrue(enabledSpecs.any { it.id == AppShortcutManager.SHORTCUT_ID_ADD })
        assertTrue(enabledSpecs.any { it.id == AppShortcutManager.SHORTCUT_ID_AI })

        val disabledSpecs = AppShortcutManager.buildShortcutSpecs(aiEnabled = false)
        assertEquals(3, disabledSpecs.size)
        assertFalse(disabledSpecs.any { it.id == AppShortcutManager.SHORTCUT_ID_AI })
    }

    // ===== 4. Deep Links Parsing & One-Shot Consumption =====

    @Test
    fun appDeepLinks_roundTripsAllDestinationsAndClearsIntentAfterConsumption() {
        val context: Context = ApplicationProvider.getApplicationContext()

        val detailIntent = AppDeepLinks.createIntent(context, AppDeepLinkDestination.DeviceDetail(42L))
        assertEquals(AppDeepLinkDestination.DeviceDetail(42L), AppDeepLinks.parseIntent(detailIntent))
        AppDeepLinks.clearIntent(detailIntent)
        assertNull(AppDeepLinks.parseIntent(detailIntent))
        assertEquals(Intent.ACTION_MAIN, detailIntent.action)

        val addIntent = AppDeepLinks.createIntent(context, AppDeepLinkDestination.AddDevice(DeviceCategory.SMARTPHONE))
        assertEquals(AppDeepLinkDestination.AddDevice(DeviceCategory.SMARTPHONE), AppDeepLinks.parseIntent(addIntent))

        val returnIntent = AppDeepLinks.createIntent(context, AppDeepLinkDestination.ReturnSettings)
        assertEquals(AppDeepLinkDestination.ReturnSettings, AppDeepLinks.parseIntent(returnIntent))

        val newsIntent = AppDeepLinks.createIntent(context, AppDeepLinkDestination.News)
        assertEquals(AppDeepLinkDestination.News, AppDeepLinks.parseIntent(newsIntent))

        val statsIntent = AppDeepLinks.createIntent(context, AppDeepLinkDestination.Statistics)
        assertEquals(AppDeepLinkDestination.Statistics, AppDeepLinks.parseIntent(statsIntent))
    }

    // ===== 5. PNG Share Export Privacy Defaults & Preset Bitmap Renderer =====

    @Test
    fun shareExportOptions_defaultPrivacyTogglesAreOffAndPresetRendersCleanBitmap() {
        val deviceDefaults = DeviceCardExportOptions()
        assertFalse(deviceDefaults.includeCost)
        assertFalse(deviceDefaults.includeMemo)
        assertEquals(ExportAspectRatio.PORTRAIT_4_5, deviceDefaults.aspectRatio)

        val compareDefaults = CompareTableExportOptions()
        assertFalse(compareDefaults.includePrice)
        assertFalse(compareDefaults.diffOnly)

        val preset = DeviceIllustrationPreset(
            deviceType = IllustrationDeviceType.SMARTPHONE,
            cutout = IllustrationCutoutType.CENTER_PUNCH,
            frameColor = IllustrationFrameColor.BLACK,
        )
        val bitmap: Bitmap = DeviceIllustrationBitmapRenderer.renderPresetToBitmap(preset, 240, 240)
        assertEquals(240, bitmap.width)
        assertEquals(240, bitmap.height)
        bitmap.recycle()
    }
}
