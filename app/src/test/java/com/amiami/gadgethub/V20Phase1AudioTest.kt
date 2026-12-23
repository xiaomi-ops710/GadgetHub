package com.amiami.gadgethub

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.amiami.gadgethub.data.AppSettings
import com.amiami.gadgethub.data.AudioAncType
import com.amiami.gadgethub.data.AudioChargingPort
import com.amiami.gadgethub.data.AudioFitType
import com.amiami.gadgethub.data.AudioMultipoint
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
import com.amiami.gadgethub.util.AudioScoreAxis
import com.amiami.gadgethub.util.CompareAnalyzer
import com.amiami.gadgethub.util.CompareCategoryMode
import com.amiami.gadgethub.util.GadgetStatisticsCalculator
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
class V20Phase1AudioTest {

    @Test
    fun audioSpecsCodec_roundTripsFullPayloadAndToleratesMalformedOrFutureJson() {
        val original = AudioSpecs(
            subtype = AudioSubtype.TWS.name,
            fitType = AudioFitType.CANAL.name,
            releaseYear = "2024",
            driverConfig = "8.4mm ダイナミック",
            frequencyResponse = "20Hz - 40,000Hz",
            impedanceOhm = "16",
            sensitivityDb = "104",
            bluetoothVersion = "5.3",
            codecs = listOf("sbc", "AAC", "ldac", "LDAC", "LC3"),
            multipoint = AudioMultipoint.TWO_DEVICES.name,
            wiredTerminal = "",
            ancType = AudioAncType.ADAPTIVE.name,
            ancMaxDb = "-48dB",
            ambientSound = true,
            ambientSoundNote = "20段階外音コントロール",
            spatialAudio = true,
            wearDetection = true,
            lowLatencyMode = false,
            micCallNote = "骨伝導センサー + AIノイズ低減",
            batteryUnitAncOn = "8時間",
            batteryUnitAncOff = "12時間",
            batteryTotalAncOn = "24時間",
            batteryTotalAncOff = "36時間",
            fastChargingNote = "3分充電で60分再生",
            chargingPort = AudioChargingPort.USB_C.name,
            wirelessCharging = true,
            waterResistance = "IPX4",
            weightUnitGrams = "5.9g",
            weightCaseGrams = "39g",
            earTipsMemo = "ノイズアイソレーションイヤーピース M",
            appEqMemo = "Sound Connect（5バンドEQ）",
        )

        val encoded = CategorySpecsCodec.encodeAudioSpecs(original)
        assertNotNull(encoded)
        val decoded = CategorySpecsCodec.decodeAudioSpecs(encoded)

        assertEquals(AudioSubtype.TWS, decoded.subtypeEnum)
        assertEquals(AudioFitType.CANAL, decoded.fitTypeEnum)
        assertEquals("2024", decoded.releaseYear)
        assertEquals("8.4mm ダイナミック", decoded.driverConfig)
        assertEquals(listOf("SBC", "AAC", "LDAC", "LC3"), decoded.codecs)
        assertEquals(AudioMultipoint.TWO_DEVICES, decoded.multipointEnum)
        assertEquals(AudioAncType.ADAPTIVE, decoded.ancTypeEnum)
        assertEquals("-48dB", decoded.ancMaxDb)
        assertEquals(true, decoded.ambientSound)
        assertEquals(true, decoded.spatialAudio)
        assertEquals(true, decoded.wearDetection)
        assertEquals(false, decoded.lowLatencyMode)
        assertEquals(AudioChargingPort.USB_C, decoded.chargingPortEnum)
        assertEquals(true, decoded.wirelessCharging)
        assertEquals("IPX4", decoded.waterResistance)
        assertEquals("5.9g", decoded.weightUnitGrams)
        assertEquals("39g", decoded.weightCaseGrams)

        // Empty specs encode to null (no bloated empty JSON stored in DB)
        assertNull(CategorySpecsCodec.encodeAudioSpecs(AudioSpecs()))

        // Missing keys, nulls, malformed JSON, and future category types decode safely to empty AudioSpecs
        assertTrue(CategorySpecsCodec.decodeAudioSpecs(null).isEmpty())
        assertTrue(CategorySpecsCodec.decodeAudioSpecs("").isEmpty())
        assertTrue(CategorySpecsCodec.decodeAudioSpecs("{broken json").isEmpty())
        assertTrue(CategorySpecsCodec.decodeAudioSpecs("""{"schema":1,"type":"SMARTWATCH","caseSizeMm":"44"}""").isEmpty())

        val partial = CategorySpecsCodec.decodeAudioSpecs("""{"schema":1,"type":"AUDIO","bluetoothVersion":"5.4","ancType":null,"ambientSound":null}""")
        assertEquals("5.4", partial.bluetoothVersion)
        assertEquals(AudioAncType.UNSET, partial.ancTypeEnum)
        assertNull(partial.ambientSound)
        assertTrue(partial.codecs.isEmpty())
    }

    @Test
    fun backupManager_exportsAndRestoresEarphonesAndPreservesLegacyV14Backups() {
        val audioSpecs = AudioSpecs(
            subtype = AudioSubtype.WIRELESS_HEADPHONE.name,
            fitType = AudioFitType.OVER_EAR.name,
            bluetoothVersion = "5.3",
            codecs = listOf("SBC", "AAC", "LDAC"),
            ancType = AudioAncType.ADAPTIVE.name,
            batteryUnitAncOn = "30時間",
        )
        val earphonePreset = DeviceIllustrationPreset(
            deviceType = IllustrationDeviceType.EARPHONES,
            frameColor = IllustrationFrameColor.SILVER,
            audioForm = IllustrationAudioForm.OVER_EAR_HEADPHONE,
            audioLayout = IllustrationAudioLayout.BUDS_ONLY,
            audioTip = IllustrationAudioTip.CANAL,
            audioFinish = IllustrationAudioFinish.MATTE,
        ).toUriString()

        val earphone = DeviceEntity(
            id = 10L,
            name = "WH-1000XM5",
            category = DeviceCategory.EARPHONES.name,
            isOwned = true,
            ownershipStatus = DeviceOwnershipStatus.OWNED.name,
            manufacturer = "Sony",
            waterResistance = "非対応",
            weight = "250g",
            imagePath = earphonePreset,
            categorySpecsJson = CategorySpecsCodec.encodeAudioSpecs(audioSpecs),
        )

        val exported = GadgetBackupManager.exportToJson(
            devices = listOf(earphone),
            compareSlots = emptyList(),
            settings = AppSettings(),
        )
        val parsed = GadgetBackupManager.parseBackupJson(exported).getOrThrow()
        assertEquals(1, parsed.devices.size)
        val restored = parsed.devices.first().entity
        assertEquals(DeviceCategory.EARPHONES, restored.categoryEnum)
        assertEquals(earphonePreset, restored.imagePath)
        assertEquals(AudioSubtype.WIRELESS_HEADPHONE, restored.audioSpecs.subtypeEnum)
        assertEquals(listOf("SBC", "AAC", "LDAC"), restored.audioSpecs.codecs)
        assertEquals("30時間", restored.audioSpecs.batteryUnitAncOn)

        // Legacy v1.4 JSON backup (no categorySpecsJson field at all) restores cleanly
        val legacyV14Json = """
            {
              "schemaVersion": 2,
              "appId": "my_gadget_hub",
              "exportedAt": "2026-01-15T00:00:00Z",
              "devices": [
                {
                  "id": 1,
                  "name": "Pixel 9 Pro",
                  "category": "SMARTPHONE",
                  "isOwned": true,
                  "ownershipStatus": "OWNED",
                  "manufacturer": "Google",
                  "soc": "Tensor G4",
                  "memoryStorage": "16GB / 256GB",
                  "osRom": "Android 15"
                }
              ],
              "compareSlots": [],
              "settings": {},
              "rssFeeds": []
            }
        """.trimIndent()
        val legacyParsed = GadgetBackupManager.parseBackupJson(legacyV14Json).getOrThrow()
        assertEquals(1, legacyParsed.devices.size)
        val legacyDevice = legacyParsed.devices.first().entity
        assertEquals("Pixel 9 Pro", legacyDevice.name)
        assertEquals(DeviceCategory.SMARTPHONE, legacyDevice.categoryEnum)
        assertNull(legacyDevice.categorySpecsJson)
    }

    @Test
    fun earphoneIllustrationPreset_roundTripsAllFormsLayoutsTipsFinishesAndFallsBackSafely() {
        for (form in IllustrationAudioForm.entries) {
            for (layout in IllustrationAudioLayout.entries) {
                for (tip in IllustrationAudioTip.entries) {
                    for (finish in IllustrationAudioFinish.entries) {
                        val preset = DeviceIllustrationPreset(
                            deviceType = IllustrationDeviceType.EARPHONES,
                            frameColor = IllustrationFrameColor.TITANIUM,
                            audioForm = form,
                            audioLayout = layout,
                            audioTip = tip,
                            audioFinish = finish,
                        )
                        val uri = preset.toUriString()
                        assertTrue(uri.startsWith("preset://v1?type=EARPHONES&"))
                        val parsed = DeviceIllustrationPreset.parse(uri)
                        assertNotNull(parsed)
                        assertEquals(IllustrationDeviceType.EARPHONES, parsed!!.deviceType)
                        assertEquals(IllustrationFrameColor.TITANIUM, parsed.frameColor)
                        assertEquals(form, parsed.audioForm)
                        assertEquals(layout, parsed.audioLayout)
                        assertEquals(tip, parsed.audioTip)
                        assertEquals(finish, parsed.audioFinish)
                    }
                }
            }
        }

        // Invalid / unknown parameters fall back safely to valid defaults
        val fallback = DeviceIllustrationPreset.parse(
            "preset://v1?type=EARPHONES&color=UNKNOWN_HEX&aform=FUTURE_FORM&alayout=BAD&atip=NONE&afinish=CHROME",
        )
        assertNotNull(fallback)
        assertEquals(IllustrationDeviceType.EARPHONES, fallback!!.deviceType)
        assertEquals(IllustrationFrameColor.BLACK, fallback.frameColor)
        assertEquals(IllustrationAudioForm.TWS_STICK, fallback.audioForm)
        assertEquals(IllustrationAudioLayout.BUDS_AND_CASE, fallback.audioLayout)
        assertEquals(IllustrationAudioTip.CANAL, fallback.audioTip)
        assertEquals(IllustrationAudioFinish.MATTE, fallback.audioFinish)

        // Legacy smartphone preset URI remains fully compatible
        val legacyPhone = DeviceIllustrationPreset.parse(
            "preset://v1?type=SMARTPHONE&orient=PORTRAIT&cutout=DYNAMIC_ISLAND&frame=FULL_SCREEN&color=SILVER&home=0",
        )
        assertNotNull(legacyPhone)
        assertEquals(IllustrationDeviceType.SMARTPHONE, legacyPhone!!.deviceType)
        assertEquals(IllustrationFrameColor.SILVER, legacyPhone.frameColor)
    }

    @Test
    fun roomMigration_10To11_preservesExistingSmartphoneAndSupportsEarphonesCategorySpecsJson() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "test_gadget_hub_migration_10_11_${System.nanoTime()}.db"
        context.deleteDatabase(dbName)

        // 1. Seed a real v10 SQLite database (exact schema prior to categorySpecsJson)
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(10) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS `devices` (
                                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                                `name` TEXT NOT NULL,
                                `category` TEXT NOT NULL,
                                `isOwned` INTEGER NOT NULL,
                                `ownershipStatus` TEXT NOT NULL,
                                `role` TEXT NOT NULL,
                                `manufacturer` TEXT NOT NULL,
                                `modelNumber` TEXT NOT NULL,
                                `osRom` TEXT NOT NULL,
                                `displaySpec` TEXT NOT NULL,
                                `soc` TEXT NOT NULL,
                                `memoryStorage` TEXT NOT NULL,
                                `battery` TEXT NOT NULL,
                                `charging` TEXT NOT NULL,
                                `chargingLimitMemo` TEXT NOT NULL,
                                `weight` TEXT NOT NULL,
                                `simInfo` TEXT NOT NULL,
                                `felicaSupport` TEXT NOT NULL,
                                `speaker` TEXT NOT NULL,
                                `waterResistance` TEXT NOT NULL,
                                `cameraRear` TEXT NOT NULL,
                                `cameraFront` TEXT NOT NULL,
                                `referencePrice` TEXT NOT NULL,
                                `colorName` TEXT NOT NULL,
                                `colorHex` INTEGER NOT NULL,
                                `customRomMemo` TEXT NOT NULL,
                                `returnDueDate` TEXT NOT NULL,
                                `disposalDate` TEXT NOT NULL,
                                `disposalMethod` TEXT NOT NULL,
                                `salePriceMemo` TEXT NOT NULL,
                                `purchaseDate` TEXT NOT NULL,
                                `purchasePriceYen` INTEGER,
                                `resalePriceYen` INTEGER,
                                `usageMonthsManual` INTEGER,
                                `freeMemo` TEXT NOT NULL,
                                `needsVerification` INTEGER NOT NULL,
                                `isArchived` INTEGER NOT NULL,
                                `imagePath` TEXT NOT NULL,
                                `isAiDraft` INTEGER NOT NULL,
                                `detailStyleOverride` TEXT NOT NULL,
                                `updatedAt` INTEGER NOT NULL
                            )
                            """.trimIndent(),
                        )
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS `news_articles` (
                                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                                `title` TEXT NOT NULL,
                                `summary` TEXT NOT NULL,
                                `category` TEXT NOT NULL,
                                `sourceName` TEXT NOT NULL,
                                `sourceType` TEXT NOT NULL,
                                `sourceUrl` TEXT NOT NULL,
                                `publishedAt` TEXT NOT NULL,
                                `imageUrl` TEXT NOT NULL
                            )
                            """.trimIndent(),
                        )
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS `ownership_history` (
                                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                                `linkedDeviceId` INTEGER,
                                `deviceName` TEXT NOT NULL,
                                `startDate` TEXT NOT NULL,
                                `endDate` TEXT NOT NULL,
                                `isCurrent` INTEGER NOT NULL,
                                `eventType` TEXT NOT NULL,
                                `memo` TEXT NOT NULL,
                                `colorHex` INTEGER NOT NULL,
                                `category` TEXT NOT NULL,
                                `updatedAt` INTEGER NOT NULL
                            )
                            """.trimIndent(),
                        )
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS `ai_chat_threads` (
                                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                                `title` TEXT NOT NULL,
                                `createdAt` INTEGER NOT NULL,
                                `updatedAt` INTEGER NOT NULL
                            )
                            """.trimIndent(),
                        )
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS `ai_chat_messages` (
                                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                                `threadId` INTEGER NOT NULL,
                                `role` TEXT NOT NULL,
                                `text` TEXT NOT NULL,
                                `thoughtText` TEXT NOT NULL,
                                `imagePathsJson` TEXT NOT NULL,
                                `sourcesJson` TEXT NOT NULL,
                                `isError` INTEGER NOT NULL,
                                `createdAt` INTEGER NOT NULL
                            )
                            """.trimIndent(),
                        )
                        db.execSQL(
                            "CREATE INDEX IF NOT EXISTS `index_ai_chat_messages_threadId` ON `ai_chat_messages` (`threadId`)",
                        )
                        db.execSQL(
                            """
                            INSERT INTO devices (
                                id, name, category, isOwned, ownershipStatus, role, manufacturer, modelNumber,
                                osRom, displaySpec, soc, memoryStorage, battery, charging, chargingLimitMemo,
                                weight, simInfo, felicaSupport, speaker, waterResistance, cameraRear, cameraFront,
                                referencePrice, colorName, colorHex, customRomMemo, returnDueDate, disposalDate,
                                disposalMethod, salePriceMemo, purchaseDate, purchasePriceYen, resalePriceYen,
                                usageMonthsManual, freeMemo, needsVerification, isArchived, imagePath, isAiDraft,
                                detailStyleOverride, updatedAt
                            ) VALUES (
                                1, 'Galaxy S25 Ultra', 'SMARTPHONE', 1, 'OWNED', 'メイン', 'Samsung', 'SC-52F',
                                'Android 15', '6.9型 120Hz', 'Snapdragon 8 Elite', '12GB / 256GB', '5000mAh', '45W', '',
                                '218g', 'nanoSIM + eSIM', '対応', 'ステレオ', 'IP68', '200MP', '12MP',
                                '¥199,800', 'チタニウム', 4281994917, '', '', '',
                                '', '', '2025-02-14', 199800, NULL,
                                NULL, '', 0, 0, '', 0,
                                '', 1700000000000
                            )
                            """.trimIndent(),
                        )
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build(),
        )
        helper.writableDatabase.close()
        helper.close()

        // 2. Open with Room at current version (v12) using MIGRATION_10_11 -> MIGRATION_11_12
        val migratedDb = Room.databaseBuilder(context, GadgetDatabase::class.java, dbName)
            .addMigrations(GadgetDatabase.MIGRATION_10_11, GadgetDatabase.MIGRATION_11_12)
            .allowMainThreadQueries()
            .build()

        try {
            runBlocking {
                val existing = migratedDb.deviceDao().getAllDevicesOnce()
                assertEquals(1, existing.size)
                assertEquals("Galaxy S25 Ultra", existing.first().name)
                assertEquals(DeviceCategory.SMARTPHONE, existing.first().categoryEnum)
                assertNull(existing.first().categorySpecsJson)

                // 3. Insert an Earphones device with categorySpecsJson and verify round-trip
                val audioJson = CategorySpecsCodec.encodeAudioSpecs(
                    AudioSpecs(
                        subtype = AudioSubtype.TWS.name,
                        fitType = AudioFitType.CANAL.name,
                        bluetoothVersion = "5.3",
                        codecs = listOf("SBC", "AAC", "LDAC"),
                        ancType = AudioAncType.ADAPTIVE.name,
                    ),
                )
                migratedDb.deviceDao().insertDevice(
                    DeviceEntity(
                        name = "WF-1000XM5",
                        category = DeviceCategory.EARPHONES.name,
                        isOwned = true,
                        ownershipStatus = DeviceOwnershipStatus.OWNED.name,
                        manufacturer = "Sony",
                        categorySpecsJson = audioJson,
                    ),
                )

                val allAfter = migratedDb.deviceDao().getAllDevicesOnce()
                assertEquals(2, allAfter.size)
                val earphone = allAfter.first { it.isEarphones }
                assertEquals("WF-1000XM5", earphone.name)
                assertEquals("5.3", earphone.audioSpecs.bluetoothVersion)
                assertEquals(listOf("SBC", "AAC", "LDAC"), earphone.audioSpecs.codecs)
                assertEquals(AudioAncType.ADAPTIVE, earphone.audioSpecs.ancTypeEnum)
            }
        } finally {
            migratedDb.close()
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun statisticsCalculator_excludesEarphonesFromSocSharesWhileKeepingCategoryManufacturerAndFinance() {
        val phone = DeviceEntity(
            id = 1L,
            name = "Xiaomi 15",
            category = DeviceCategory.SMARTPHONE.name,
            isOwned = true,
            ownershipStatus = DeviceOwnershipStatus.OWNED.name,
            manufacturer = "Xiaomi",
            soc = "Snapdragon 8 Elite",
            purchaseDate = "2025-03-01",
            purchasePriceYen = 120_000,
        )
        val tablet = DeviceEntity(
            id = 2L,
            name = "iPad Air M2",
            category = DeviceCategory.TABLET.name,
            isOwned = true,
            ownershipStatus = DeviceOwnershipStatus.OWNED.name,
            manufacturer = "Apple",
            soc = "Apple M2",
            purchaseDate = "2024-06-01",
            purchasePriceYen = 90_000,
        )
        val earphone = DeviceEntity(
            id = 3L,
            name = "WF-1000XM5",
            category = DeviceCategory.EARPHONES.name,
            isOwned = true,
            ownershipStatus = DeviceOwnershipStatus.OWNED.name,
            manufacturer = "", // Verify audio brand inference ("WF-1000XM5" -> "Sony")
            soc = "",
            purchaseDate = "2025-01-10",
            purchasePriceYen = 41_800,
            categorySpecsJson = CategorySpecsCodec.encodeAudioSpecs(
                AudioSpecs(subtype = AudioSubtype.TWS.name, bluetoothVersion = "5.3"),
            ),
        )

        val stats = GadgetStatisticsCalculator.computeStatistics(listOf(phone, tablet, earphone))

        assertEquals(3, stats.totalDeviceCount)
        assertEquals(1, stats.socExcludedCount)
        assertEquals(2, stats.socShares.sumOf { it.count })
        assertTrue(stats.socShares.none { it.label == "その他・未入力" })

        // Category shares include Earphones
        val earphoneCat = stats.categoryShares.firstOrNull { it.label == "イヤホン" }
        assertNotNull(earphoneCat)
        assertEquals(1, earphoneCat!!.count)

        // Manufacturer shares include inferred Sony
        val sonyShare = stats.manufacturerShares.firstOrNull { it.label == "Sony" }
        assertNotNull(sonyShare)
        assertEquals(1, sonyShare!!.count)

        // Finance totals include Earphones purchase price
        assertEquals(251_800, stats.totalPurchaseYen)
        assertEquals(3, stats.pricedDeviceCount)
    }

    @Test
    fun ownedSmartphonesWidgetFilter_excludesEarphonesTabletsWishlistPastAndArchived() {
        val ownedPhone = DeviceEntity(
            id = 1L,
            name = "Pixel 9",
            category = DeviceCategory.SMARTPHONE.name,
            isOwned = true,
            ownershipStatus = DeviceOwnershipStatus.OWNED.name,
        )
        val ownedEarphone = DeviceEntity(
            id = 2L,
            name = "AirPods Pro 2",
            category = DeviceCategory.EARPHONES.name,
            isOwned = true,
            ownershipStatus = DeviceOwnershipStatus.OWNED.name,
        )
        val ownedTablet = DeviceEntity(
            id = 3L,
            name = "iPad mini",
            category = DeviceCategory.TABLET.name,
            isOwned = true,
            ownershipStatus = DeviceOwnershipStatus.OWNED.name,
        )
        val wishlistPhone = DeviceEntity(
            id = 4L,
            name = "Xiaomi 15 Ultra",
            category = DeviceCategory.SMARTPHONE.name,
            isOwned = false,
            ownershipStatus = DeviceOwnershipStatus.WISHLIST.name,
        )
        val pastPhone = DeviceEntity(
            id = 5L,
            name = "Pixel 7",
            category = DeviceCategory.SMARTPHONE.name,
            isOwned = false,
            ownershipStatus = DeviceOwnershipStatus.PAST.name,
        )
        val archivedPhone = DeviceEntity(
            id = 6L,
            name = "Old Phone",
            category = DeviceCategory.SMARTPHONE.name,
            isOwned = true,
            ownershipStatus = DeviceOwnershipStatus.OWNED.name,
            isArchived = true,
        )

        val result = WidgetDataLoader.filterOwnedSmartphones(
            listOf(ownedPhone, ownedEarphone, ownedTablet, wishlistPhone, pastPhone, archivedPhone),
        )
        assertEquals(1, result.size)
        assertEquals(1L, result.first().id)
    }

    @Test
    fun geminiSpecParser_parsesEarphoneFullAndPartialJsonWithoutFabricatingNullFields() {
        val fullResponse = """
            ```json
            {
              "name": "AirPods Pro (第2世代)",
              "manufacturer": "Apple",
              "category": "EARPHONES",
              "referencePrice": "¥39,800",
              "colorName": "ホワイト",
              "colorHex": "#ECEFF4",
              "waterResistance": "IP54",
              "weight": "5.3g",
              "summaryMemo": "適応型オーディオ対応の定番TWS",
              "audioSpecs": {
                "subtype": "TWS",
                "fitType": "CANAL",
                "releaseYear": "2023",
                "driverConfig": "Appleカスタム高偏位ドライバ",
                "bluetoothVersion": "5.3",
                "codecs": ["SBC", "AAC"],
                "multipoint": "NONE",
                "ancType": "ADAPTIVE",
                "ambientSound": true,
                "spatialAudio": true,
                "wearDetection": true,
                "batteryUnitAncOn": "6時間",
                "batteryTotalAncOn": "30時間",
                "chargingPort": "USB_C",
                "wirelessCharging": true,
                "waterResistance": "IP54",
                "weightUnitGrams": "5.3g",
                "weightCaseGrams": "50.8g"
              }
            }
            ```
        """.trimIndent()

        val fullDraft = GeminiSpecService.parseSpecDraftJson(
            rawText = fullResponse,
            fallbackName = "AirPods Pro",
            expectedCategory = DeviceCategory.EARPHONES,
        )
        assertEquals(DeviceCategory.EARPHONES, fullDraft.category)
        assertEquals("Apple", fullDraft.manufacturer)
        assertEquals("IP54", fullDraft.waterResistance)
        assertNotNull(fullDraft.audioSpecs)
        val audio = fullDraft.audioSpecs!!
        assertEquals(AudioSubtype.TWS, audio.subtypeEnum)
        assertEquals("5.3", audio.bluetoothVersion)
        assertEquals(listOf("SBC", "AAC"), audio.codecs)
        assertEquals(AudioAncType.ADAPTIVE, audio.ancTypeEnum)
        assertEquals(true, audio.ambientSound)
        assertEquals(true, audio.wirelessCharging)

        // Partial JSON with nulls keeps unset fields empty/null (never "null" or fabricated values)
        val partialResponse = """
            {
              "name": "Custom IEM Test",
              "manufacturer": null,
              "category": "EARPHONES",
              "audioSpecs": {
                "subtype": "WIRED_EARPHONE",
                "driverConfig": "1DD + 2BA",
                "wiredTerminal": "4.4mm / 0.78mm 2pin",
                "bluetoothVersion": null,
                "ancType": null,
                "ambientSound": null,
                "codecs": null
              }
            }
        """.trimIndent()
        val partialDraft = GeminiSpecService.parseSpecDraftJson(
            rawText = partialResponse,
            fallbackName = "Custom IEM Test",
            expectedCategory = DeviceCategory.EARPHONES,
        )
        assertEquals(DeviceCategory.EARPHONES, partialDraft.category)
        assertEquals("", partialDraft.manufacturer)
        assertEquals("", partialDraft.soc)
        val partialAudio = partialDraft.audioSpecs!!
        assertEquals(AudioSubtype.WIRED_EARPHONE, partialAudio.subtypeEnum)
        assertEquals("1DD + 2BA", partialAudio.driverConfig)
        assertEquals("4.4mm / 0.78mm 2pin", partialAudio.wiredTerminal)
        assertEquals("", partialAudio.bluetoothVersion)
        assertEquals(AudioAncType.UNSET, partialAudio.ancTypeEnum)
        assertNull(partialAudio.ambientSound)
        assertTrue(partialAudio.codecs.isEmpty())
    }

    @Test
    fun compareAnalyzer_resolvesCategoryModesAndComputesAudioScore() {
        val tws1 = CompareSpecDraft(
            name = "WF-1000XM5",
            category = DeviceCategory.EARPHONES,
            manufacturer = "Sony",
            referencePrice = "¥41,800",
            audioSpecs = AudioSpecs(
                subtype = AudioSubtype.TWS.name,
                driverConfig = "8.4mm ダイナミック",
                bluetoothVersion = "5.3",
                codecs = listOf("SBC", "AAC", "LDAC", "LC3"),
                multipoint = AudioMultipoint.TWO_DEVICES.name,
                ancType = AudioAncType.ADAPTIVE.name,
                ancMaxDb = "-48dB",
                ambientSound = true,
                spatialAudio = true,
                wearDetection = true,
                batteryUnitAncOn = "8時間",
                batteryTotalAncOn = "24時間",
                wirelessCharging = true,
                waterResistance = "IPX4",
                weightUnitGrams = "5.9g",
            ),
        )
        val tws2 = CompareSpecDraft(
            name = "Budget TWS",
            category = DeviceCategory.EARPHONES,
            manufacturer = "Anker",
            referencePrice = "¥7,990",
            audioSpecs = AudioSpecs(
                subtype = AudioSubtype.TWS.name,
                bluetoothVersion = "5.2",
                codecs = listOf("SBC", "AAC"),
                ancType = AudioAncType.NONE.name,
                batteryUnitAncOff = "6時間",
                waterResistance = "IPX4",
            ),
        )
        val phone = CompareSpecDraft(
            name = "Pixel 9",
            category = DeviceCategory.SMARTPHONE,
            manufacturer = "Google",
            soc = "Tensor G4",
        )

        assertEquals(CompareCategoryMode.AUDIO, CompareAnalyzer.resolveCategoryMode(listOf(tws1, tws2)))
        assertEquals(CompareCategoryMode.MIXED, CompareAnalyzer.resolveCategoryMode(listOf(tws1, phone)))
        assertEquals(CompareCategoryMode.MOBILE, CompareAnalyzer.resolveCategoryMode(listOf(phone)))

        val score1 = CompareAnalyzer.computeAudioScore(tws1)
        val score2 = CompareAnalyzer.computeAudioScore(tws2)
        assertEquals(AudioScoreAxis.entries.size, score1.axisScores.size)
        assertTrue(score1.totalScore in 1..100)
        assertTrue(score2.totalScore in 1..100)
        assertTrue("Flagship TWS should outscore basic TWS", score1.totalScore > score2.totalScore)
    }
}
