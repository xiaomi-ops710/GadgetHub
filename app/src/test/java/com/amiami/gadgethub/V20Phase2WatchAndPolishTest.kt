package com.amiami.gadgethub

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.RectF
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.amiami.gadgethub.data.AppSettings
import com.amiami.gadgethub.data.AudioSpecs
import com.amiami.gadgethub.data.AudioSubtype
import com.amiami.gadgethub.data.CategorySpecsCodec
import com.amiami.gadgethub.data.CompareSpecDraft
import com.amiami.gadgethub.data.DeviceCategory
import com.amiami.gadgethub.data.DeviceEntity
import com.amiami.gadgethub.data.DeviceIllustrationPreset
import com.amiami.gadgethub.data.DeviceOwnershipStatus
import com.amiami.gadgethub.data.GadgetBackupManager
import com.amiami.gadgethub.data.GadgetDatabase
import com.amiami.gadgethub.data.GeminiSpecService
import com.amiami.gadgethub.data.IllustrationAudioFinish
import com.amiami.gadgethub.data.IllustrationAudioForm
import com.amiami.gadgethub.data.IllustrationAudioLayout
import com.amiami.gadgethub.data.IllustrationAudioTip
import com.amiami.gadgethub.data.IllustrationDeviceType
import com.amiami.gadgethub.data.IllustrationFrameColor
import com.amiami.gadgethub.data.IllustrationWatchBandColor
import com.amiami.gadgethub.data.IllustrationWatchBandMaterial
import com.amiami.gadgethub.data.IllustrationWatchBezel
import com.amiami.gadgethub.data.IllustrationWatchFace
import com.amiami.gadgethub.data.IllustrationWatchShape
import com.amiami.gadgethub.data.IllustrationWatchSideParts
import com.amiami.gadgethub.data.WatchBandMaterial
import com.amiami.gadgethub.data.WatchCaseMaterial
import com.amiami.gadgethub.data.WatchCaseShape
import com.amiami.gadgethub.data.WatchChargingType
import com.amiami.gadgethub.data.WatchGpsType
import com.amiami.gadgethub.data.WatchNfcPayment
import com.amiami.gadgethub.data.WatchOsType
import com.amiami.gadgethub.data.WatchPanelType
import com.amiami.gadgethub.data.WatchSpecs
import com.amiami.gadgethub.data.WatchSubtype
import com.amiami.gadgethub.util.AppShortcutManager
import com.amiami.gadgethub.util.CompareAnalyzer
import com.amiami.gadgethub.util.CompareCategoryMode
import com.amiami.gadgethub.util.DeviceIllustrationBitmapRenderer
import com.amiami.gadgethub.util.EarphoneBitmapRenderer
import com.amiami.gadgethub.util.GadgetStatisticsCalculator
import com.amiami.gadgethub.util.WatchBitmapRenderer
import com.amiami.gadgethub.util.WatchScoreAxis
import com.amiami.gadgethub.widget.WidgetDataLoader
import kotlinx.coroutines.runBlocking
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
class V20Phase2WatchAndPolishTest {

    @Test
    fun watchSpecsCodec_roundTripsFullPayloadAndIsolatesOtherCategoryTypes() {
        val original = WatchSpecs(
            subtype = WatchSubtype.SPORTS_GPS.name,
            caseShape = WatchCaseShape.ROUND.name,
            caseSizeMm = "47",
            thicknessMm = "13.8",
            caseMaterial = WatchCaseMaterial.TITANIUM.name,
            bandWidthMm = "22",
            bandMaterial = WatchBandMaterial.SILICONE.name,
            releaseYear = "2024",
            displaySizeInch = "1.4",
            panelType = WatchPanelType.AMOLED.name,
            resolution = "454 x 454",
            maxBrightnessNits = "2000",
            alwaysOnDisplay = true,
            coverGlass = "サファイアクリスタル",
            watchOs = WatchOsType.GARMIN_OS.name,
            soc = "Garmin Multi-Band GNSS Chip",
            memoryStorage = "32GB",
            bluetoothVersion = "5.3",
            wifiSupport = true,
            lteEsim = false,
            nfcPayment = WatchNfcPayment.FELICA_SUICA.name,
            gpsType = WatchGpsType.DUAL_BAND.name,
            sensors = listOf("心拍数", "血中酸素（SpO2）", "ECG", "気圧高度計", "コンパス"),
            customSensorsNote = "フラッシュライト内蔵",
            bluetoothCalling = true,
            batteryTypical = "最大16日間",
            batterySaverOrGps = "GPS連続47時間",
            chargingType = WatchChargingType.PROPRIETARY_PIN.name,
            fastChargingNote = "1時間で約80%",
            waterDurability = "10ATM / MIL-STD-810",
            weightBodyGrams = "52",
            weightWithBandGrams = "73",
        )

        val encoded = CategorySpecsCodec.encodeWatchSpecs(original)
        assertNotNull(encoded)
        assertTrue(encoded!!.contains("\"type\":\"SMARTWATCH\""))

        val decoded = CategorySpecsCodec.decodeWatchSpecs(encoded)
        assertEquals(WatchSubtype.SPORTS_GPS, decoded.subtypeEnum)
        assertEquals(WatchCaseShape.ROUND, decoded.caseShapeEnum)
        assertEquals("47", decoded.caseSizeMm)
        assertEquals(WatchCaseMaterial.TITANIUM, decoded.caseMaterialEnum)
        assertEquals(WatchPanelType.AMOLED, decoded.panelTypeEnum)
        assertEquals(true, decoded.alwaysOnDisplay)
        assertEquals(WatchOsType.GARMIN_OS, decoded.watchOsEnum)
        assertEquals(true, decoded.wifiSupport)
        assertEquals(false, decoded.lteEsim)
        assertEquals(WatchNfcPayment.FELICA_SUICA, decoded.nfcPaymentEnum)
        assertEquals(WatchGpsType.DUAL_BAND, decoded.gpsTypeEnum)
        assertTrue(decoded.sensors.contains("心電図（ECG）"))
        assertEquals("最大16日間", decoded.batteryTypical)
        assertEquals("10ATM / MIL-STD-810", decoded.waterDurability)
        assertEquals("本体 52g / バンド込 73g", decoded.formatWeightSummary())

        // Empty watch specs encode to null
        assertNull(CategorySpecsCodec.encodeWatchSpecs(WatchSpecs()))

        // Cross-category isolation: AUDIO JSON returns empty WatchSpecs, SMARTWATCH JSON returns empty AudioSpecs
        val audioJson = CategorySpecsCodec.encodeAudioSpecs(
            AudioSpecs(subtype = AudioSubtype.TWS.name, bluetoothVersion = "5.4"),
        )
        assertTrue(CategorySpecsCodec.decodeWatchSpecs(audioJson).isEmpty())
        assertTrue(CategorySpecsCodec.decodeAudioSpecs(encoded).isEmpty())

        // Malformed / partial JSON with nulls does not crash or fabricate values
        assertTrue(CategorySpecsCodec.decodeWatchSpecs(null).isEmpty())
        assertTrue(CategorySpecsCodec.decodeWatchSpecs("{invalid").isEmpty())
        val partial = CategorySpecsCodec.decodeWatchSpecs(
            """{"schema":1,"type":"SMARTWATCH","watchOs":"watchOS","alwaysOnDisplay":null,"sensors":null}""",
        )
        assertEquals(WatchOsType.WATCH_OS, partial.watchOsEnum)
        assertNull(partial.alwaysOnDisplay)
        assertTrue(partial.sensors.isEmpty())
    }

    @Test
    fun backupManager_roundTripsSmartwatchWithWatchSpecsAndPresetUri() {
        val watchPreset = DeviceIllustrationPreset(
            deviceType = IllustrationDeviceType.SMARTWATCH,
            frameColor = IllustrationFrameColor.TITANIUM,
            watchShape = IllustrationWatchShape.SQUARE,
            watchSideParts = IllustrationWatchSideParts.TOUGH_ORANGE,
            watchBezel = IllustrationWatchBezel.TOUGH,
            watchBandMaterial = IllustrationWatchBandMaterial.NYLON_LOOP,
            watchFace = IllustrationWatchFace.OUTDOOR,
            watchBandColor = IllustrationWatchBandColor.ORANGE,
        ).toUriString()

        val watchSpecs = WatchSpecs(
            subtype = WatchSubtype.SPORTS_GPS.name,
            caseShape = WatchCaseShape.SQUARE.name,
            caseSizeMm = "49",
            caseMaterial = WatchCaseMaterial.TITANIUM.name,
            watchOs = WatchOsType.WATCH_OS.name,
            nfcPayment = WatchNfcPayment.FELICA_SUICA.name,
            gpsType = WatchGpsType.DUAL_BAND.name,
            batteryTypical = "最大36時間",
            waterDurability = "100m / EN13319",
        )

        val watch = DeviceEntity(
            id = 20L,
            name = "Apple Watch Ultra 2",
            category = DeviceCategory.SMARTWATCH.name,
            isOwned = true,
            ownershipStatus = DeviceOwnershipStatus.OWNED.name,
            manufacturer = "Apple",
            osRom = "watchOS 11",
            imagePath = watchPreset,
            categorySpecsJson = CategorySpecsCodec.encodeWatchSpecs(watchSpecs),
        )

        val json = GadgetBackupManager.exportToJson(
            devices = listOf(watch),
            compareSlots = emptyList(),
            settings = AppSettings(),
        )
        val parsed = GadgetBackupManager.parseBackupJson(json).getOrThrow()
        assertEquals(1, parsed.devices.size)
        val restored = parsed.devices.first().entity
        assertEquals(DeviceCategory.SMARTWATCH, restored.categoryEnum)
        assertTrue(restored.isSmartwatch)
        assertEquals(watchPreset, restored.imagePath)
        assertEquals("49", restored.watchSpecs.caseSizeMm)
        assertEquals(WatchNfcPayment.FELICA_SUICA, restored.watchSpecs.nfcPaymentEnum)
        assertEquals(WatchGpsType.DUAL_BAND, restored.watchSpecs.gpsTypeEnum)
    }

    @Test
    fun watchIllustrationPreset_roundTripsAllCustomizableParametersAndFallsBackSafely() {
        val sample = DeviceIllustrationPreset(
            deviceType = IllustrationDeviceType.SMARTWATCH,
            frameColor = IllustrationFrameColor.SILVER,
            watchShape = IllustrationWatchShape.CUSHION,
            watchSideParts = IllustrationWatchSideParts.TWO_BUTTONS,
            watchBezel = IllustrationWatchBezel.GRADUATED,
            watchBandMaterial = IllustrationWatchBandMaterial.METAL_LINK,
            watchFace = IllustrationWatchFace.ANALOG,
            watchBandColor = IllustrationWatchBandColor.NAVY,
        )
        val uri = sample.toUriString()
        assertTrue(uri.startsWith("preset://v1?type=SMARTWATCH&"))
        val parsed = DeviceIllustrationPreset.parse(uri)
        assertNotNull(parsed)
        assertEquals(IllustrationDeviceType.SMARTWATCH, parsed!!.deviceType)
        assertEquals(IllustrationFrameColor.SILVER, parsed.frameColor)
        assertEquals(IllustrationWatchShape.CUSHION, parsed.watchShape)
        assertEquals(IllustrationWatchSideParts.TWO_BUTTONS, parsed.watchSideParts)
        assertEquals(IllustrationWatchBezel.GRADUATED, parsed.watchBezel)
        assertEquals(IllustrationWatchBandMaterial.METAL_LINK, parsed.watchBandMaterial)
        assertEquals(IllustrationWatchFace.ANALOG, parsed.watchFace)
        assertEquals(IllustrationWatchBandColor.NAVY, parsed.watchBandColor)

        // Unknown / future parameters fall back safely
        val fallback = DeviceIllustrationPreset.parse(
            "preset://v1?type=SMARTWATCH&color=BAD&wshape=HEX&wside=TRIPLE&wbezel=GOLD&wband=WOOD&wface=HOLO&wbcolor=NEON",
        )
        assertNotNull(fallback)
        assertEquals(IllustrationDeviceType.SMARTWATCH, fallback!!.deviceType)
        assertEquals(IllustrationWatchShape.ROUND, fallback.watchShape)
        assertEquals(IllustrationWatchBandMaterial.SPORT_SILICONE, fallback.watchBandMaterial)
    }

    @Test
    fun bitmapRenderers_renderAllEarphoneAndWatchFormsWithoutError() {
        for (form in IllustrationAudioForm.entries) {
            val preset = DeviceIllustrationPreset(
                deviceType = IllustrationDeviceType.EARPHONES,
                frameColor = IllustrationFrameColor.BLUE,
                audioForm = form,
                audioLayout = if (form.supportsCaseLayout) {
                    IllustrationAudioLayout.BUDS_AND_CASE
                } else {
                    IllustrationAudioLayout.BUDS_ONLY
                },
                audioTip = IllustrationAudioTip.CANAL,
                audioFinish = IllustrationAudioFinish.MATTE,
            )
            val bmp = Bitmap.createBitmap(160, 160, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            EarphoneBitmapRenderer.drawOnCanvas(canvas, preset, RectF(0f, 0f, 160f, 160f))
            assertEquals(160, bmp.width)
            assertEquals(160, bmp.height)
            bmp.recycle()

            val viaDispatcher = DeviceIllustrationBitmapRenderer.renderPresetToBitmap(preset, 128, 128)
            assertEquals(128, viaDispatcher.width)
            assertEquals(128, viaDispatcher.height)
            viaDispatcher.recycle()
        }

        for (shape in IllustrationWatchShape.entries) {
            val preset = DeviceIllustrationPreset(
                deviceType = IllustrationDeviceType.SMARTWATCH,
                frameColor = IllustrationFrameColor.TITANIUM,
                watchShape = shape,
                watchSideParts = IllustrationWatchSideParts.CROWN,
                watchBezel = IllustrationWatchBezel.SLIM,
                watchBandMaterial = IllustrationWatchBandMaterial.SPORT_SILICONE,
                watchFace = IllustrationWatchFace.ACTIVITY_RING,
                watchBandColor = IllustrationWatchBandColor.ORANGE,
            )
            val bmp = Bitmap.createBitmap(160, 160, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            WatchBitmapRenderer.drawOnCanvas(canvas, preset, RectF(0f, 0f, 160f, 160f))
            assertEquals(160, bmp.width)
            assertEquals(160, bmp.height)
            bmp.recycle()

            val viaDispatcher = DeviceIllustrationBitmapRenderer.renderPresetToBitmap(preset, 128, 128)
            assertEquals(128, viaDispatcher.width)
            assertEquals(128, viaDispatcher.height)
            viaDispatcher.recycle()
        }
    }

    @Test
    fun roomV11_persistsSmartphonesEarphonesAndSmartwatchesTogether() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, GadgetDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            runBlocking {
                db.deviceDao().insertDevice(
                    DeviceEntity(
                        name = "Xiaomi 15",
                        category = DeviceCategory.SMARTPHONE.name,
                        isOwned = true,
                        ownershipStatus = DeviceOwnershipStatus.OWNED.name,
                    ),
                )
                db.deviceDao().insertDevice(
                    DeviceEntity(
                        name = "AirPods Pro 2",
                        category = DeviceCategory.EARPHONES.name,
                        isOwned = true,
                        ownershipStatus = DeviceOwnershipStatus.OWNED.name,
                        categorySpecsJson = CategorySpecsCodec.encodeAudioSpecs(
                            AudioSpecs(subtype = AudioSubtype.TWS.name, bluetoothVersion = "5.3"),
                        ),
                    ),
                )
                db.deviceDao().insertDevice(
                    DeviceEntity(
                        name = "Pixel Watch 3",
                        category = DeviceCategory.SMARTWATCH.name,
                        isOwned = true,
                        ownershipStatus = DeviceOwnershipStatus.OWNED.name,
                        manufacturer = "Google",
                        categorySpecsJson = CategorySpecsCodec.encodeWatchSpecs(
                            WatchSpecs(
                                caseShape = WatchCaseShape.ROUND.name,
                                caseSizeMm = "45",
                                watchOs = WatchOsType.WEAR_OS.name,
                                nfcPayment = WatchNfcPayment.FELICA_SUICA.name,
                            ),
                        ),
                    ),
                )

                val all = db.deviceDao().getAllDevicesOnce()
                assertEquals(3, all.size)
                val watch = all.first { it.isSmartwatch }
                assertEquals("Pixel Watch 3", watch.name)
                assertEquals(WatchOsType.WEAR_OS, watch.watchSpecs.watchOsEnum)
                assertEquals("45", watch.watchSpecs.caseSizeMm)
                assertEquals(WatchNfcPayment.FELICA_SUICA, watch.watchSpecs.nfcPaymentEnum)
            }
        } finally {
            db.close()
        }
    }

    @Test
    fun ownedSmartphonesWidgetAndStatistics_handleSmartwatchExclusionsCorrectly() {
        val phone = DeviceEntity(
            id = 1L,
            name = "Pixel 9 Pro",
            category = DeviceCategory.SMARTPHONE.name,
            isOwned = true,
            ownershipStatus = DeviceOwnershipStatus.OWNED.name,
            manufacturer = "Google",
            soc = "Tensor G4",
            purchaseDate = "2024-09-01",
            purchasePriceYen = 159_900,
        )
        val earphone = DeviceEntity(
            id = 2L,
            name = "WF-1000XM5",
            category = DeviceCategory.EARPHONES.name,
            isOwned = true,
            ownershipStatus = DeviceOwnershipStatus.OWNED.name,
            manufacturer = "Sony",
            purchaseDate = "2024-10-01",
            purchasePriceYen = 41_800,
        )
        val watch = DeviceEntity(
            id = 3L,
            name = "Garmin Fenix 8",
            category = DeviceCategory.SMARTWATCH.name,
            isOwned = true,
            ownershipStatus = DeviceOwnershipStatus.OWNED.name,
            manufacturer = "", // Verify watch brand inference -> Garmin
            purchaseDate = "2025-01-15",
            purchasePriceYen = 178_000,
            categorySpecsJson = CategorySpecsCodec.encodeWatchSpecs(
                WatchSpecs(watchOs = WatchOsType.GARMIN_OS.name, caseSizeMm = "47"),
            ),
        )

        val ownedPhones = WidgetDataLoader.filterOwnedSmartphones(listOf(phone, earphone, watch))
        assertEquals(1, ownedPhones.size)
        assertEquals(1L, ownedPhones.first().id)

        val stats = GadgetStatisticsCalculator.computeStatistics(listOf(phone, earphone, watch))
        assertEquals(3, stats.totalDeviceCount)
        assertEquals(2, stats.socExcludedCount)
        assertEquals(1, stats.socShares.sumOf { it.count })
        assertNotNull(stats.categoryShares.firstOrNull { it.label == "スマートウォッチ" && it.count == 1 })
        assertNotNull(stats.manufacturerShares.firstOrNull { it.label == "Garmin" && it.count == 1 })
        assertEquals(379_700, stats.totalPurchaseYen)
    }

    @Test
    fun geminiSpecParser_autoDetectsSmartwatchAndInfersIllustrationPreset() {
        val watchJson = """
            ```json
            {
              "name": "Apple Watch Series 10",
              "manufacturer": "Apple",
              "category": "SMARTWATCH",
              "referencePrice": "¥59,800",
              "colorName": "ジェットブラック",
              "colorHex": "#1F2227",
              "waterResistance": "50m耐水 / IP6X",
              "weight": "36.4g",
              "summaryMemo": "広視野角OLED搭載の薄型モデル",
              "watchSpecs": {
                "subtype": "SMARTWATCH",
                "caseShape": "SQUARE",
                "caseSizeMm": "46",
                "thicknessMm": "9.7",
                "caseMaterial": "ALUMINUM",
                "bandMaterial": "SILICONE",
                "displaySizeInch": "1.96",
                "panelType": "OLED",
                "maxBrightnessNits": "2000",
                "alwaysOnDisplay": true,
                "watchOs": "WATCH_OS",
                "soc": "Apple S10 SiP",
                "bluetoothVersion": "5.3",
                "wifiSupport": true,
                "lteEsim": false,
                "nfcPayment": "FELICA_SUICA",
                "gpsType": "SINGLE_BAND",
                "sensors": ["心拍数", "ECG", "皮膚温", "睡眠計測"],
                "bluetoothCalling": true,
                "batteryTypical": "最大18時間",
                "chargingType": "MAGNETIC_WIRELESS",
                "waterDurability": "50m耐水 / IP6X",
                "weightBodyGrams": "36.4"
              }
            }
            ```
        """.trimIndent()

        // expectedCategory = null verifies automatic category detection
        val draft = GeminiSpecService.parseSpecDraftJson(
            rawText = watchJson,
            fallbackName = "Apple Watch Series 10",
            expectedCategory = null,
        )
        assertEquals(DeviceCategory.SMARTWATCH, draft.category)
        assertEquals("Apple", draft.manufacturer)
        assertNotNull(draft.watchSpecs)
        val parsedWatch = draft.watchSpecs!!
        assertEquals(WatchCaseShape.SQUARE, parsedWatch.caseShapeEnum)
        assertEquals(WatchNfcPayment.FELICA_SUICA, parsedWatch.nfcPaymentEnum)

        val inferredPreset = draft.inferIllustrationPreset()
        assertEquals(IllustrationDeviceType.SMARTWATCH, inferredPreset.deviceType)
        assertEquals(IllustrationWatchShape.SQUARE, inferredPreset.watchShape)
        assertEquals(IllustrationWatchFace.ACTIVITY_RING, inferredPreset.watchFace)

        val entity = draft.toNewDeviceEntity(ownershipStatus = DeviceOwnershipStatus.WISHLIST)
        assertEquals(DeviceCategory.SMARTWATCH, entity.categoryEnum)
        assertEquals(DeviceOwnershipStatus.WISHLIST, entity.statusEnum)
        assertTrue(entity.imagePath.startsWith("preset://v1?type=SMARTWATCH&"))
        assertEquals("46", entity.watchSpecs.caseSizeMm)
    }

    @Test
    fun compareAnalyzer_handlesWatchModeScoringAndMixedFallback() {
        val fenix = CompareSpecDraft(
            name = "Garmin Fenix 8",
            category = DeviceCategory.SMARTWATCH,
            manufacturer = "Garmin",
            referencePrice = "¥178,000",
            watchSpecs = WatchSpecs(
                subtype = WatchSubtype.SPORTS_GPS.name,
                caseShape = WatchCaseShape.ROUND.name,
                caseSizeMm = "47",
                caseMaterial = WatchCaseMaterial.TITANIUM.name,
                panelType = WatchPanelType.AMOLED.name,
                maxBrightnessNits = "2000",
                alwaysOnDisplay = true,
                watchOs = WatchOsType.GARMIN_OS.name,
                nfcPayment = WatchNfcPayment.FELICA_SUICA.name,
                gpsType = WatchGpsType.DUAL_BAND.name,
                sensors = listOf("心拍数", "血中酸素（SpO2）", "心電図（ECG）", "気圧高度計", "コンパス", "睡眠計測"),
                bluetoothCalling = true,
                batteryTypical = "最大16日間",
                waterDurability = "10ATM / MIL-STD-810",
                weightBodyGrams = "52",
            ),
        )
        val band = CompareSpecDraft(
            name = "Smart Band 9",
            category = DeviceCategory.SMARTWATCH,
            manufacturer = "Xiaomi",
            referencePrice = "¥5,480",
            watchSpecs = WatchSpecs(
                subtype = WatchSubtype.SMART_BAND.name,
                caseShape = WatchCaseShape.RECTANGLE.name,
                panelType = WatchPanelType.AMOLED.name,
                maxBrightnessNits = "1200",
                watchOs = WatchOsType.HYPER_OS.name,
                nfcPayment = WatchNfcPayment.NONE.name,
                gpsType = WatchGpsType.NONE.name,
                sensors = listOf("心拍数", "睡眠計測"),
                batteryTypical = "最大21日間",
                waterDurability = "5ATM",
                weightBodyGrams = "15.8",
            ),
        )
        val phone = CompareSpecDraft(name = "Xiaomi 15", category = DeviceCategory.SMARTPHONE)
        val earphone = CompareSpecDraft(name = "AirPods Pro 2", category = DeviceCategory.EARPHONES)

        assertEquals(CompareCategoryMode.WATCH, CompareAnalyzer.resolveCategoryMode(listOf(fenix, band)))
        assertEquals(CompareCategoryMode.MIXED, CompareAnalyzer.resolveCategoryMode(listOf(fenix, phone)))
        assertEquals(CompareCategoryMode.MIXED, CompareAnalyzer.resolveCategoryMode(listOf(fenix, earphone)))

        val fenixScore = CompareAnalyzer.computeWatchScore(fenix)
        val bandScore = CompareAnalyzer.computeWatchScore(band)
        assertEquals(WatchScoreAxis.entries.size, fenixScore.axisScores.size)
        assertTrue(fenixScore.totalScore in 1..100)
        assertTrue(bandScore.totalScore in 1..100)
        assertTrue("Flagship sports watch should outscore basic band", fenixScore.totalScore > bandScore.totalScore)

        val highlights = CompareAnalyzer.buildDifferenceHighlights(listOf(fenix, band))
        assertTrue("Watch comparison should produce difference highlights", highlights.isNotEmpty())
    }

    @Test
    fun appShortcuts_keepConciseNonTruncatingLabelsAndHideAiWhenDisabled() {
        val enabled = AppShortcutManager.buildShortcutSpecs(aiEnabled = true)
        assertEquals(4, enabled.size)
        enabled.forEach { spec ->
            assertTrue("shortLabel '${spec.shortLabel}' should be concise", spec.shortLabel.length <= 6)
            assertTrue("longLabel '${spec.longLabel}' should be concise", spec.longLabel.length <= 10)
        }
        val disabled = AppShortcutManager.buildShortcutSpecs(aiEnabled = false)
        assertEquals(3, disabled.size)
        assertFalse(disabled.any { it.id == AppShortcutManager.SHORTCUT_ID_AI })
    }
}
