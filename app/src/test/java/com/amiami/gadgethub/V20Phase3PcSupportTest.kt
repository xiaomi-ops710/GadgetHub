package com.amiami.gadgethub

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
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
import com.amiami.gadgethub.data.IllustrationDesktopCase
import com.amiami.gadgethub.data.IllustrationDesktopFront
import com.amiami.gadgethub.data.IllustrationDesktopInterior
import com.amiami.gadgethub.data.IllustrationDesktopSetup
import com.amiami.gadgethub.data.IllustrationDesktopSidePanel
import com.amiami.gadgethub.data.IllustrationDeviceType
import com.amiami.gadgethub.data.IllustrationFrameColor
import com.amiami.gadgethub.data.IllustrationLaptopBezel
import com.amiami.gadgethub.data.IllustrationLaptopFinish
import com.amiami.gadgethub.data.IllustrationLaptopForm
import com.amiami.gadgethub.data.IllustrationLaptopKeyboard
import com.amiami.gadgethub.data.IllustrationLaptopScreen
import com.amiami.gadgethub.data.IllustrationMiniPcFinish
import com.amiami.gadgethub.data.IllustrationMiniPcPlacement
import com.amiami.gadgethub.data.IllustrationMiniPcShape
import com.amiami.gadgethub.data.IllustrationPcLedColor
import com.amiami.gadgethub.data.PcBiometrics
import com.amiami.gadgethub.data.PcBodyMaterial
import com.amiami.gadgethub.data.PcChargingType
import com.amiami.gadgethub.data.PcCoolingType
import com.amiami.gadgethub.data.PcDisplayFinish
import com.amiami.gadgethub.data.PcDisplayPanelType
import com.amiami.gadgethub.data.PcFormFactor
import com.amiami.gadgethub.data.PcGpuType
import com.amiami.gadgethub.data.PcKeyboardLayout
import com.amiami.gadgethub.data.PcMemoryUpgradeability
import com.amiami.gadgethub.data.PcOsType
import com.amiami.gadgethub.data.PcSpecs
import com.amiami.gadgethub.data.PcSubtype
import com.amiami.gadgethub.data.PcWifiStandard
import com.amiami.gadgethub.data.PcWiredLan
import com.amiami.gadgethub.data.WatchOsType
import com.amiami.gadgethub.data.WatchSpecs
import com.amiami.gadgethub.util.CompareAnalyzer
import com.amiami.gadgethub.util.CompareCategoryMode
import com.amiami.gadgethub.util.DeviceIllustrationBitmapRenderer
import com.amiami.gadgethub.util.GadgetStatisticsCalculator
import com.amiami.gadgethub.util.PcBitmapRenderer
import com.amiami.gadgethub.util.PcCpuFamily
import com.amiami.gadgethub.util.PcScoreAxis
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
class V20Phase3PcSupportTest {

    @Test
    fun pcSpecsCodec_roundTripsFullPayloadAndIsolatesOtherCategories() {
        val original = PcSpecs(
            subtype = PcSubtype.LAPTOP.name,
            skuModelNumber = "21KC001UJP",
            isCustomBuild = false,
            releaseYear = "2024",
            cpuModel = "Intel Core Ultra 7 155U",
            cpuCoresThreads = "12コア / 14スレッド",
            cpuMaxClockGhz = "4.8",
            cpuTdpWatts = "15",
            npuTops = "11",
            gpuType = PcGpuType.INTEGRATED.name,
            gpuModel = "Intel Graphics",
            memoryCapacityGb = "32",
            memoryType = "LPDDR5X",
            memorySpeedMt = "6400",
            memoryUpgradeability = PcMemoryUpgradeability.SOLDERED.name,
            storageSummary = "1TB NVMe SSD",
            storageInterfaceSlots = "PCIe 4.0 M.2 2280 ×1",
            displaySizeInch = "14",
            displayResolution = "2880 x 1800",
            displayAspectRatio = "16:10",
            displayPanelType = PcDisplayPanelType.OLED.name,
            displayRefreshRateHz = "120",
            displayBrightnessNits = "400",
            displayColorGamut = "100% DCI-P3",
            displayFinish = PcDisplayFinish.MATTE.name,
            displayTouch = false,
            wifiStandard = PcWifiStandard.WIFI_6E.name,
            bluetoothVersion = "5.3",
            wiredLan = PcWiredLan.NONE.name,
            ports = listOf("Thunderbolt 4", "USB-A", "HDMI", "3.5mmオーディオ"),
            portsDetailNote = "Thunderbolt 4 ×2, USB-A ×2, HDMI 2.1",
            osType = PcOsType.WIN_11_PRO.name,
            keyboardLayout = PcKeyboardLayout.JIS.name,
            keyboardBacklight = true,
            keyboardNumpad = false,
            biometrics = PcBiometrics.BOTH.name,
            webcamResolution = "1080p IR",
            batteryCapacityWh = "57",
            batteryLifeNote = "最大15時間",
            chargingMethod = PcChargingType.USB_PD.name,
            psuAdapterSpec = "65W USB-C PD",
            coolingType = PcCoolingType.AIR.name,
            dimensionsMm = "312.8 x 214.75 x 14.96 mm",
            weightLabel = "1.09kg",
            bodyMaterial = PcBodyMaterial.MAGNESIUM.name,
        )

        val encoded = CategorySpecsCodec.encodePcSpecs(original)
        assertNotNull(encoded)
        assertTrue(encoded!!.contains("\"type\":\"PC\""))

        val decoded = CategorySpecsCodec.decodePcSpecs(encoded)
        assertEquals(PcSubtype.LAPTOP, decoded.subtypeEnum)
        assertEquals("21KC001UJP", decoded.skuModelNumber)
        assertEquals(false, decoded.isCustomBuild)
        assertEquals("Intel Core Ultra 7 155U", decoded.cpuModel)
        assertEquals(PcGpuType.INTEGRATED, decoded.gpuTypeEnum)
        assertEquals("32", decoded.memoryCapacityGb)
        assertEquals(PcMemoryUpgradeability.SOLDERED, decoded.memoryUpgradeabilityEnum)
        assertEquals(PcDisplayPanelType.OLED, decoded.displayPanelTypeEnum)
        assertEquals(PcDisplayFinish.MATTE, decoded.displayFinishEnum)
        assertEquals(false, decoded.displayTouch)
        assertEquals(PcWifiStandard.WIFI_6E, decoded.wifiStandardEnum)
        assertEquals(PcOsType.WIN_11_PRO, decoded.osTypeEnum)
        assertEquals(PcKeyboardLayout.JIS, decoded.keyboardLayoutEnum)
        assertEquals(true, decoded.keyboardBacklight)
        assertEquals(PcBiometrics.BOTH, decoded.biometricsEnum)
        assertEquals(PcBodyMaterial.MAGNESIUM, decoded.bodyMaterialEnum)
        assertTrue(decoded.ports.contains("Thunderbolt 4"))
        assertEquals("1.09kg", decoded.formatWeightSummary())

        // Empty PcSpecs encodes to null
        assertNull(CategorySpecsCodec.encodePcSpecs(PcSpecs()))

        // Cross-category isolation: AUDIO/WATCH JSON -> empty PcSpecs, PC JSON -> empty Audio/Watch
        val audioJson = CategorySpecsCodec.encodeAudioSpecs(
            AudioSpecs(subtype = AudioSubtype.TWS.name, bluetoothVersion = "5.4"),
        )
        val watchJson = CategorySpecsCodec.encodeWatchSpecs(
            WatchSpecs(watchOs = WatchOsType.WATCH_OS.name, caseSizeMm = "46"),
        )
        assertTrue(CategorySpecsCodec.decodePcSpecs(audioJson).isEmpty())
        assertTrue(CategorySpecsCodec.decodePcSpecs(watchJson).isEmpty())
        assertTrue(CategorySpecsCodec.decodeAudioSpecs(encoded).isEmpty())
        assertTrue(CategorySpecsCodec.decodeWatchSpecs(encoded).isEmpty())

        // Null / malformed / partial JSON tolerance
        assertTrue(CategorySpecsCodec.decodePcSpecs(null).isEmpty())
        assertTrue(CategorySpecsCodec.decodePcSpecs("{broken").isEmpty())
        val partial = CategorySpecsCodec.decodePcSpecs(
            """{"schema":1,"type":"PC","cpuModel":"Ryzen 7 8845HS","isCustomBuild":null,"ports":null,"displayTouch":null}""",
        )
        assertEquals("Ryzen 7 8845HS", partial.cpuModel)
        assertNull(partial.isCustomBuild)
        assertNull(partial.displayTouch)
        assertTrue(partial.ports.isEmpty())
    }

    @Test
    fun backupAndRoom_roundTripPcsAlongsideAllExistingCategories() {
        val laptopPreset = DeviceIllustrationPreset(
            deviceType = IllustrationDeviceType.LAPTOP,
            frameColor = IllustrationFrameColor.SILVER,
            laptopForm = IllustrationLaptopForm.CLAMSHELL,
            laptopBezel = IllustrationLaptopBezel.NOTCH,
            laptopScreen = IllustrationLaptopScreen.LIGHT_AURORA,
            laptopKeyboard = IllustrationLaptopKeyboard.WHITE_BACKLIT,
            laptopFinish = IllustrationLaptopFinish.ALUMINUM_MATTE,
        ).toUriString()

        val desktopPreset = DeviceIllustrationPreset(
            deviceType = IllustrationDeviceType.DESKTOP,
            frameColor = IllustrationFrameColor.BLACK,
            desktopCase = IllustrationDesktopCase.PILLARLESS_GLASS,
            desktopSidePanel = IllustrationDesktopSidePanel.CLEAR_GLASS,
            desktopInterior = IllustrationDesktopInterior.AIO_LIQUID,
            desktopFront = IllustrationDesktopFront.MESH_AIRFLOW,
            desktopSetup = IllustrationDesktopSetup.TOWER_ONLY,
            pcLedColor = IllustrationPcLedColor.CYAN,
        ).toUriString()

        val miniPcPreset = DeviceIllustrationPreset(
            deviceType = IllustrationDeviceType.MINI_PC,
            frameColor = IllustrationFrameColor.TITANIUM,
            miniPcShape = IllustrationMiniPcShape.SQUARE_BOX,
            miniPcPlacement = IllustrationMiniPcPlacement.EGPU_DOCK_COMBO,
            miniPcFinish = IllustrationMiniPcFinish.SIDE_VENT_GRILL,
            pcLedColor = IllustrationPcLedColor.BLUE,
        ).toUriString()

        val laptop = DeviceEntity(
            id = 31L,
            name = "MacBook Air 13 (M3)",
            category = DeviceCategory.PC.name,
            isOwned = true,
            ownershipStatus = DeviceOwnershipStatus.OWNED.name,
            manufacturer = "Apple",
            osRom = "macOS",
            imagePath = laptopPreset,
            categorySpecsJson = CategorySpecsCodec.encodePcSpecs(
                PcSpecs(
                    subtype = PcSubtype.LAPTOP.name,
                    cpuModel = "Apple M3",
                    memoryCapacityGb = "16",
                    storageSummary = "512GB SSD",
                    osType = PcOsType.MACOS.name,
                    weightLabel = "1.24kg",
                ),
            ),
        )
        val desktop = DeviceEntity(
            id = 32L,
            name = "自作ゲーミングPC (RTX 4070 SUPER)",
            category = DeviceCategory.PC.name,
            isOwned = true,
            ownershipStatus = DeviceOwnershipStatus.OWNED.name,
            manufacturer = "自作",
            osRom = "Windows 11 Pro",
            imagePath = desktopPreset,
            categorySpecsJson = CategorySpecsCodec.encodePcSpecs(
                PcSpecs(
                    subtype = PcSubtype.DESKTOP_TOWER.name,
                    isCustomBuild = true,
                    cpuModel = "AMD Ryzen 7 9800X3D",
                    gpuType = PcGpuType.DEDICATED.name,
                    gpuModel = "GeForce RTX 4070 SUPER",
                    gpuVram = "12GB",
                    memoryCapacityGb = "32",
                    memoryUpgradeability = PcMemoryUpgradeability.UPGRADEABLE.name,
                    caseFormFactor = PcFormFactor.ATX.name,
                    coolingType = PcCoolingType.AIO_LIQUID.name,
                    psuAdapterSpec = "850W 80+ Gold",
                ),
            ),
        )
        val miniPc = DeviceEntity(
            id = 33L,
            name = "GMKtec NucBox K8 Plus",
            category = DeviceCategory.PC.name,
            isOwned = true,
            ownershipStatus = DeviceOwnershipStatus.OWNED.name,
            manufacturer = "GMKtec",
            osRom = "Windows 11 Pro",
            imagePath = miniPcPreset,
            categorySpecsJson = CategorySpecsCodec.encodePcSpecs(
                PcSpecs(
                    subtype = PcSubtype.MINI_PC.name,
                    cpuModel = "AMD Ryzen 7 8845HS",
                    gpuType = PcGpuType.EGPU_DOCK.name,
                    gpuModel = "Radeon 780M",
                    memoryCapacityGb = "32",
                    wiredLan = PcWiredLan.GBE_2_5.name,
                    ports = listOf("USB4", "OCuLink", "HDMI", "DisplayPort"),
                    weightLabel = "680g",
                ),
            ),
        )

        // JSON Backup export -> import round-trip
        val json = GadgetBackupManager.exportToJson(
            devices = listOf(laptop, desktop, miniPc),
            compareSlots = emptyList(),
            settings = AppSettings(),
        )
        val parsed = GadgetBackupManager.parseBackupJson(json).getOrThrow()
        assertEquals(3, parsed.devices.size)
        val restoredDesktop = parsed.devices.map { it.entity }.first { it.name.contains("RTX 4070") }
        assertEquals(DeviceCategory.PC, restoredDesktop.categoryEnum)
        assertTrue(restoredDesktop.isPc)
        assertEquals(desktopPreset, restoredDesktop.imagePath)
        assertEquals(true, restoredDesktop.pcSpecs.isCustomBuild)
        assertEquals("AMD Ryzen 7 9800X3D", restoredDesktop.pcSpecs.cpuModel)
        assertEquals(PcFormFactor.ATX, restoredDesktop.pcSpecs.caseFormFactorEnum)

        val restoredMini = parsed.devices.map { it.entity }.first { it.name.contains("GMKtec") }
        assertEquals(PcSubtype.MINI_PC, restoredMini.pcSpecs.subtypeEnum)
        assertTrue(restoredMini.pcSpecs.ports.contains("OCuLink"))
        assertEquals(PcWiredLan.GBE_2_5, restoredMini.pcSpecs.wiredLanEnum)

        // Room in-memory database test with all 5 categories
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, GadgetDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            runBlocking {
                db.deviceDao().insertDevice(laptop.copy(id = 0L))
                db.deviceDao().insertDevice(desktop.copy(id = 0L))
                db.deviceDao().insertDevice(miniPc.copy(id = 0L))
                val stored = db.deviceDao().getAllDevicesOnce()
                assertEquals(3, stored.size)
                assertTrue(stored.all { it.isPc })
                assertEquals("Apple M3", stored.first { it.name.contains("MacBook") }.pcSpecs.cpuModel)
            }
        } finally {
            db.close()
        }
    }

    @Test
    fun pcIllustrationPresets_roundTripAllThreeTypesAndFallBackSafely() {
        val laptop = DeviceIllustrationPreset(
            deviceType = IllustrationDeviceType.LAPTOP,
            frameColor = IllustrationFrameColor.NAVY,
            laptopForm = IllustrationLaptopForm.GAMING,
            laptopBezel = IllustrationLaptopBezel.SLIM_FULL,
            laptopScreen = IllustrationLaptopScreen.CODE_TERMINAL,
            laptopKeyboard = IllustrationLaptopKeyboard.RGB_GAMING,
            laptopFinish = IllustrationLaptopFinish.ANODIZED,
            pcLedColor = IllustrationPcLedColor.PURPLE,
        )
        val parsedLaptop = DeviceIllustrationPreset.parse(laptop.toUriString())
        assertNotNull(parsedLaptop)
        assertEquals(IllustrationDeviceType.LAPTOP, parsedLaptop!!.deviceType)
        assertEquals(IllustrationLaptopForm.GAMING, parsedLaptop.laptopForm)
        assertEquals(IllustrationLaptopScreen.CODE_TERMINAL, parsedLaptop.laptopScreen)
        assertEquals(IllustrationLaptopKeyboard.RGB_GAMING, parsedLaptop.laptopKeyboard)
        assertEquals(IllustrationPcLedColor.PURPLE, parsedLaptop.pcLedColor)

        val desktop = DeviceIllustrationPreset(
            deviceType = IllustrationDeviceType.DESKTOP,
            frameColor = IllustrationFrameColor.WHITE,
            desktopCase = IllustrationDesktopCase.SFF_SLIM,
            desktopSidePanel = IllustrationDesktopSidePanel.MESH,
            desktopInterior = IllustrationDesktopInterior.WHITE_FANS,
            desktopFront = IllustrationDesktopFront.WOOD_ACCENT,
            desktopSetup = IllustrationDesktopSetup.MONITOR_AND_TOWER,
            pcLedColor = IllustrationPcLedColor.WHITE,
        )
        val parsedDesktop = DeviceIllustrationPreset.parse(desktop.toUriString())
        assertNotNull(parsedDesktop)
        assertEquals(IllustrationDeviceType.DESKTOP, parsedDesktop!!.deviceType)
        assertEquals(IllustrationDesktopCase.SFF_SLIM, parsedDesktop.desktopCase)
        assertEquals(IllustrationDesktopFront.WOOD_ACCENT, parsedDesktop.desktopFront)
        assertEquals(IllustrationDesktopSetup.MONITOR_AND_TOWER, parsedDesktop.desktopSetup)

        val mini = DeviceIllustrationPreset(
            deviceType = IllustrationDeviceType.MINI_PC,
            frameColor = IllustrationFrameColor.TITANIUM,
            miniPcShape = IllustrationMiniPcShape.ROUNDED_ALUMINUM,
            miniPcPlacement = IllustrationMiniPcPlacement.VERTICAL_STAND,
            miniPcFinish = IllustrationMiniPcFinish.TOP_MESH_SLIT,
            pcLedColor = IllustrationPcLedColor.ORANGE,
        )
        val parsedMini = DeviceIllustrationPreset.parse(mini.toUriString())
        assertNotNull(parsedMini)
        assertEquals(IllustrationDeviceType.MINI_PC, parsedMini!!.deviceType)
        assertEquals(IllustrationMiniPcShape.ROUNDED_ALUMINUM, parsedMini.miniPcShape)
        assertEquals(IllustrationMiniPcPlacement.VERTICAL_STAND, parsedMini.miniPcPlacement)
        assertEquals(IllustrationMiniPcFinish.TOP_MESH_SLIT, parsedMini.miniPcFinish)

        // Unknown parameters fall back cleanly
        val badLaptop = DeviceIllustrationPreset.parse(
            "preset://v1?type=LAPTOP&color=BAD&lform=X&lbezel=Y&lscr=Z&lkb=W&lfin=Q&pled=V",
        )
        assertNotNull(badLaptop)
        assertEquals(IllustrationDeviceType.LAPTOP, badLaptop!!.deviceType)
        assertEquals(IllustrationLaptopForm.CLAMSHELL, badLaptop.laptopForm)

        // Legacy Phone/Earphone/Watch preset URIs remain 100% compatible
        assertEquals(
            IllustrationDeviceType.SMARTPHONE,
            DeviceIllustrationPreset.parse("preset://v1?type=SMARTPHONE&color=BLACK&cam=TRIPLE_BAR")?.deviceType,
        )
        assertEquals(
            IllustrationDeviceType.EARPHONES,
            DeviceIllustrationPreset.parse("preset://v1?type=EARPHONES&color=WHITE&aform=STEM")?.deviceType,
        )
        assertEquals(
            IllustrationDeviceType.SMARTWATCH,
            DeviceIllustrationPreset.parse("preset://v1?type=SMARTWATCH&color=TITANIUM&wshape=ROUND")?.deviceType,
        )
    }

    @Test
    fun pcBitmapRenderer_rendersAllLaptopDesktopAndMiniPcVariantsWithoutError() {
        for (form in IllustrationLaptopForm.entries) {
            val preset = DeviceIllustrationPreset(
                deviceType = IllustrationDeviceType.LAPTOP,
                frameColor = IllustrationFrameColor.SILVER,
                laptopForm = form,
                laptopBezel = IllustrationLaptopBezel.NOTCH,
                laptopScreen = IllustrationLaptopScreen.DARK_GRADIENT,
                laptopKeyboard = IllustrationLaptopKeyboard.RGB_GAMING,
                laptopFinish = IllustrationLaptopFinish.ALUMINUM_MATTE,
                pcLedColor = IllustrationPcLedColor.CYAN,
            )
            val bmp = Bitmap.createBitmap(180, 180, Bitmap.Config.ARGB_8888)
            PcBitmapRenderer.drawOnCanvas(Canvas(bmp), preset, RectF(0f, 0f, 180f, 180f))
            assertEquals(180, bmp.width)
            assertEquals(180, bmp.height)
            bmp.recycle()

            val dispatched = DeviceIllustrationBitmapRenderer.renderPresetToBitmap(preset, 140, 140)
            assertEquals(140, dispatched.width)
            assertEquals(140, dispatched.height)
            dispatched.recycle()
        }

        for (caseType in IllustrationDesktopCase.entries) {
            val preset = DeviceIllustrationPreset(
                deviceType = IllustrationDeviceType.DESKTOP,
                frameColor = IllustrationFrameColor.BLACK,
                desktopCase = caseType,
                desktopSidePanel = IllustrationDesktopSidePanel.CLEAR_GLASS,
                desktopInterior = IllustrationDesktopInterior.RGB_FANS_GPU,
                desktopFront = IllustrationDesktopFront.WOOD_ACCENT,
                desktopSetup = IllustrationDesktopSetup.MONITOR_AND_TOWER,
                pcLedColor = IllustrationPcLedColor.RAINBOW,
            )
            val bmp = Bitmap.createBitmap(180, 180, Bitmap.Config.ARGB_8888)
            PcBitmapRenderer.drawOnCanvas(Canvas(bmp), preset, RectF(0f, 0f, 180f, 180f))
            assertEquals(180, bmp.width)
            assertEquals(180, bmp.height)
            bmp.recycle()
        }

        for (shape in IllustrationMiniPcShape.entries) {
            for (placement in IllustrationMiniPcPlacement.entries) {
                val preset = DeviceIllustrationPreset(
                    deviceType = IllustrationDeviceType.MINI_PC,
                    frameColor = IllustrationFrameColor.TITANIUM,
                    miniPcShape = shape,
                    miniPcPlacement = placement,
                    miniPcFinish = IllustrationMiniPcFinish.CARBON_ACCENT,
                    pcLedColor = IllustrationPcLedColor.CYAN,
                )
                val dispatched = DeviceIllustrationBitmapRenderer.renderPresetToBitmap(preset, 128, 128)
                assertEquals(128, dispatched.width)
                assertEquals(128, dispatched.height)
                dispatched.recycle()
            }
        }
    }

    @Test
    fun geminiSpecParser_parsesPcSingleSkuDisambiguationAndPreservesUserFields() {
        // 1. Single SKU PC response -> auto-detects PC and infers Mini PC illustration
        val miniPcJson = """
            ```json
            {
              "name": "Mac mini (M4)",
              "manufacturer": "Apple",
              "category": "PC",
              "referencePrice": "¥94,800",
              "colorName": "シルバー",
              "colorHex": "#D4D7DC",
              "weight": "670g",
              "confidence": "high",
              "variantNote": "M4 / 16GB / 256GB ベース構成",
              "needsDisambiguation": false,
              "candidates": [],
              "pcSpecs": {
                "subtype": "MINI_PC",
                "skuModelNumber": "MU9D3J/A",
                "isCustomBuild": false,
                "releaseYear": "2024",
                "cpuModel": "Apple M4",
                "cpuCoresThreads": "10コアCPU",
                "npuTops": "38 TOPS",
                "gpuType": "INTEGRATED",
                "gpuModel": "10コアGPU",
                "memoryCapacityGb": "16",
                "memoryType": "ユニファイドメモリ",
                "memoryUpgradeability": "SOLDERED",
                "storageSummary": "256GB SSD",
                "wifiStandard": "WIFI_6E",
                "bluetoothVersion": "5.3",
                "wiredLan": "GBE_1",
                "ports": ["Thunderbolt 4", "USB-C", "HDMI", "3.5mmオーディオ"],
                "osType": "MACOS",
                "weightLabel": "670g",
                "bodyMaterial": "ALUMINUM"
              }
            }
            ```
        """.trimIndent()

        val draft = GeminiSpecService.parseSpecDraftJson(
            rawText = miniPcJson,
            fallbackName = "Mac mini M4",
            expectedCategory = null,
        )
        assertEquals(DeviceCategory.PC, draft.category)
        assertEquals("Apple", draft.manufacturer)
        assertEquals("high", draft.confidence)
        assertFalse(draft.needsDisambiguation)
        assertNotNull(draft.pcSpecs)
        assertEquals(PcSubtype.MINI_PC, draft.pcSpecs!!.subtypeEnum)
        assertEquals("Apple M4", draft.pcSpecs.cpuModel)

        val inferred = draft.inferIllustrationPreset()
        assertEquals(IllustrationDeviceType.MINI_PC, inferred.deviceType)
        assertEquals(IllustrationMiniPcShape.ROUNDED_ALUMINUM, inferred.miniPcShape)

        // 2. Ambiguous PC response with disambiguation candidates
        val ambiguousJson = """
            {
              "name": "ThinkPad X1 Carbon Gen 12",
              "manufacturer": "Lenovo",
              "category": "PC",
              "confidence": "low",
              "needsDisambiguation": true,
              "variantNote": "複数CPU/画面構成が存在",
              "candidates": [
                {
                  "label": "Core Ultra 7 155U / 32GB / 1TB / 2.8K OLED",
                  "cpu": "Intel Core Ultra 7 155U",
                  "ramStorage": "32GB / 1TB SSD",
                  "gpuOrDisplay": "14インチ 2.8K OLED",
                  "year": "2024",
                  "skuHint": "21KC001UJP"
                },
                {
                  "label": "Core Ultra 5 125U / 16GB / 512GB / WUXGA IPS",
                  "cpu": "Intel Core Ultra 5 125U",
                  "ramStorage": "16GB / 512GB SSD",
                  "gpuOrDisplay": "14インチ WUXGA IPS",
                  "year": "2024"
                }
              ],
              "pcSpecs": {
                "subtype": "LAPTOP",
                "cpuModel": "Intel Core Ultra 7 155U"
              }
            }
        """.trimIndent()

        val ambiguous = GeminiSpecService.parseSpecDraftJson(
            rawText = ambiguousJson,
            fallbackName = "ThinkPad X1 Carbon Gen 12",
            expectedCategory = DeviceCategory.PC,
        )
        assertTrue(ambiguous.needsDisambiguation)
        assertEquals(2, ambiguous.candidates.size)
        assertEquals("21KC001UJP", ambiguous.candidates.first().skuHint)

        // 3. mergeIntoDevice(overwriteAll = false) preserves user-entered CPU, RAM, SKU while filling blanks
        val existingPc = DeviceEntity(
            id = 99L,
            name = "Mac mini (M4)",
            category = DeviceCategory.PC.name,
            isOwned = true,
            ownershipStatus = DeviceOwnershipStatus.OWNED.name,
            categorySpecsJson = CategorySpecsCodec.encodePcSpecs(
                PcSpecs(
                    subtype = PcSubtype.MINI_PC.name,
                    skuModelNumber = "CUSTOM-BTO-32G",
                    cpuModel = "Apple M4 Pro",
                    memoryCapacityGb = "32",
                ),
            ),
        )
        val merged = draft.mergeIntoDevice(existingPc, overwriteAll = false)
        assertEquals("CUSTOM-BTO-32G", merged.pcSpecs.skuModelNumber)
        assertEquals("Apple M4 Pro", merged.pcSpecs.cpuModel)
        assertEquals("32", merged.pcSpecs.memoryCapacityGb)
        // Blank fields are filled from AI draft
        assertEquals("256GB SSD", merged.pcSpecs.storageSummary)
        assertEquals(PcWifiStandard.WIFI_6E, merged.pcSpecs.wifiStandardEnum)
        assertTrue(merged.pcSpecs.ports.contains("Thunderbolt 4"))
    }

    @Test
    fun ownedSmartphonesWidgetAndStatistics_separateMobileSocAndPcCpuAndExcludeAudioWatch() {
        val phone = DeviceEntity(
            id = 1L,
            name = "Pixel 9 Pro",
            category = DeviceCategory.SMARTPHONE.name,
            isOwned = true,
            ownershipStatus = DeviceOwnershipStatus.OWNED.name,
            manufacturer = "Google",
            soc = "Tensor G4",
            purchasePriceYen = 159_900,
        )
        val earphone = DeviceEntity(
            id = 2L,
            name = "AirPods Pro 2",
            category = DeviceCategory.EARPHONES.name,
            isOwned = true,
            ownershipStatus = DeviceOwnershipStatus.OWNED.name,
            manufacturer = "Apple",
            purchasePriceYen = 39_800,
        )
        val watch = DeviceEntity(
            id = 3L,
            name = "Garmin Fenix 8",
            category = DeviceCategory.SMARTWATCH.name,
            isOwned = true,
            ownershipStatus = DeviceOwnershipStatus.OWNED.name,
            manufacturer = "Garmin",
            purchasePriceYen = 178_000,
        )
        val intelPc = DeviceEntity(
            id = 4L,
            name = "ThinkPad X1 Carbon Gen 12",
            category = DeviceCategory.PC.name,
            isOwned = true,
            ownershipStatus = DeviceOwnershipStatus.OWNED.name,
            manufacturer = "", // Verify PC brand inference -> Lenovo
            purchasePriceYen = 260_000,
            categorySpecsJson = CategorySpecsCodec.encodePcSpecs(
                PcSpecs(subtype = PcSubtype.LAPTOP.name, cpuModel = "Intel Core Ultra 7 155U"),
            ),
        )
        val amdPc = DeviceEntity(
            id = 5L,
            name = "GMKtec NucBox K8 Plus",
            category = DeviceCategory.PC.name,
            isOwned = true,
            ownershipStatus = DeviceOwnershipStatus.OWNED.name,
            manufacturer = "", // Verify PC brand inference -> GMKtec
            purchasePriceYen = 89_000,
            categorySpecsJson = CategorySpecsCodec.encodePcSpecs(
                PcSpecs(subtype = PcSubtype.MINI_PC.name, cpuModel = "AMD Ryzen 7 8845HS"),
            ),
        )
        val macPc = DeviceEntity(
            id = 6L,
            name = "MacBook Air 13",
            category = DeviceCategory.PC.name,
            isOwned = true,
            ownershipStatus = DeviceOwnershipStatus.OWNED.name,
            manufacturer = "Apple",
            purchasePriceYen = 164_800,
            categorySpecsJson = CategorySpecsCodec.encodePcSpecs(
                PcSpecs(subtype = PcSubtype.LAPTOP.name, cpuModel = "Apple M3"),
            ),
        )
        val armPc = DeviceEntity(
            id = 7L,
            name = "Surface Laptop 7",
            category = DeviceCategory.PC.name,
            isOwned = true,
            ownershipStatus = DeviceOwnershipStatus.OWNED.name,
            manufacturer = "", // Verify PC brand inference -> Microsoft
            purchasePriceYen = 207_680,
            categorySpecsJson = CategorySpecsCodec.encodePcSpecs(
                PcSpecs(subtype = PcSubtype.LAPTOP.name, cpuModel = "Snapdragon X Elite"),
            ),
        )

        val all = listOf(phone, earphone, watch, intelPc, amdPc, macPc, armPc)

        // OwnedSmartphonesWidget MUST exclude PCs, Earphones, and Smartwatches
        val ownedPhones = WidgetDataLoader.filterOwnedSmartphones(all)
        assertEquals(1, ownedPhones.size)
        assertEquals(1L, ownedPhones.first().id)

        // Statistics cleanly separates Mobile SoC vs PC CPU and excludes Earphones/Smartwatches from both
        val stats = GadgetStatisticsCalculator.computeStatistics(all)
        assertEquals(7, stats.totalDeviceCount)
        assertEquals(1, stats.mobileSocDeviceCount)
        assertEquals(1, stats.socShares.sumOf { it.count })
        assertEquals(4, stats.pcCpuDeviceCount)
        assertEquals(4, stats.pcCpuShares.sumOf { it.count })
        assertEquals(2, stats.nonProcessorDeviceCount) // earphone + watch

        assertNotNull(stats.pcCpuShares.firstOrNull { it.label == PcCpuFamily.INTEL.label && it.count == 1 })
        assertNotNull(stats.pcCpuShares.firstOrNull { it.label == PcCpuFamily.AMD_RYZEN.label && it.count == 1 })
        assertNotNull(stats.pcCpuShares.firstOrNull { it.label == PcCpuFamily.APPLE_SILICON.label && it.count == 1 })
        assertNotNull(stats.pcCpuShares.firstOrNull { it.label == PcCpuFamily.SNAPDRAGON_X.label && it.count == 1 })
        assertNotNull(stats.categoryShares.firstOrNull { it.label == "パソコン" && it.count == 4 })
        assertEquals("Lenovo", GadgetStatisticsCalculator.inferManufacturerLabel(intelPc))
        assertEquals("GMKtec", GadgetStatisticsCalculator.inferManufacturerLabel(amdPc))
        assertEquals("Microsoft", GadgetStatisticsCalculator.inferManufacturerLabel(armPc))
    }

    @Test
    fun compareAnalyzer_handlesPcScoringDesktopDisplayExclusionAndMixedMode() {
        val gamingDesktop = CompareSpecDraft(
            name = "自作ゲーミングPC",
            category = DeviceCategory.PC,
            referencePrice = "¥280,000",
            pcSpecs = PcSpecs(
                subtype = PcSubtype.DESKTOP_TOWER.name,
                cpuModel = "AMD Ryzen 7 9800X3D",
                gpuType = PcGpuType.DEDICATED.name,
                gpuModel = "GeForce RTX 4080 SUPER",
                gpuVram = "16GB",
                memoryCapacityGb = "64",
                memoryType = "DDR5",
                memoryUpgradeability = PcMemoryUpgradeability.UPGRADEABLE.name,
                storageSummary = "2TB NVMe SSD",
                wifiStandard = PcWifiStandard.WIFI_7.name,
                wiredLan = PcWiredLan.GBE_2_5.name,
                ports = listOf("USB4", "USB-C", "USB-A", "HDMI", "DisplayPort"),
                coolingType = PcCoolingType.AIO_LIQUID.name,
                weightLabel = "11.5kg",
            ),
        )
        val miniPc = CompareSpecDraft(
            name = "N100 ミニPC",
            category = DeviceCategory.PC,
            referencePrice = "¥28,000",
            pcSpecs = PcSpecs(
                subtype = PcSubtype.MINI_PC.name,
                cpuModel = "Intel N100",
                gpuType = PcGpuType.INTEGRATED.name,
                gpuModel = "Intel UHD Graphics",
                memoryCapacityGb = "16",
                memoryType = "DDR4",
                storageSummary = "512GB SSD",
                wifiStandard = PcWifiStandard.WIFI_6.name,
                wiredLan = PcWiredLan.GBE_1.name,
                ports = listOf("USB-A", "HDMI"),
                weightLabel = "420g",
            ),
        )
        val laptop = CompareSpecDraft(
            name = "ThinkPad X1 Carbon Gen 12",
            category = DeviceCategory.PC,
            referencePrice = "¥260,000",
            pcSpecs = PcSpecs(
                subtype = PcSubtype.LAPTOP.name,
                cpuModel = "Intel Core Ultra 7 155U",
                npuTops = "11",
                memoryCapacityGb = "32",
                displaySizeInch = "14",
                displayPanelType = PcDisplayPanelType.OLED.name,
                displayRefreshRateHz = "120",
                wifiStandard = PcWifiStandard.WIFI_6E.name,
                ports = listOf("Thunderbolt 4", "USB-A", "HDMI"),
                weightLabel = "1.09kg",
            ),
        )

        // Mode detection
        assertEquals(CompareCategoryMode.PC, CompareAnalyzer.resolveCategoryMode(listOf(gamingDesktop, miniPc)))
        assertEquals(CompareCategoryMode.PC, CompareAnalyzer.resolveCategoryMode(listOf(gamingDesktop, laptop)))
        assertEquals(
            CompareCategoryMode.MIXED,
            CompareAnalyzer.resolveCategoryMode(listOf(laptop, CompareSpecDraft(name = "Pixel 9", category = DeviceCategory.SMARTPHONE))),
        )
        assertEquals(
            CompareCategoryMode.MIXED,
            CompareAnalyzer.resolveCategoryMode(listOf(laptop, CompareSpecDraft(name = "WF-1000XM5", category = DeviceCategory.EARPHONES))),
        )
        assertEquals(
            CompareCategoryMode.MIXED,
            CompareAnalyzer.resolveCategoryMode(listOf(laptop, CompareSpecDraft(name = "Apple Watch", category = DeviceCategory.SMARTWATCH))),
        )

        // Desktop + Mini PC -> Display axis excluded (6 axes, no display penalty)
        assertFalse(CompareAnalyzer.shouldIncludePcDisplayAxis(listOf(gamingDesktop, miniPc)))
        val desktopScore = CompareAnalyzer.computePcScore(gamingDesktop, includeDisplayAxis = false)
        val miniScore = CompareAnalyzer.computePcScore(miniPc, includeDisplayAxis = false)
        assertEquals(6, desktopScore.includedAxes.size)
        assertFalse(desktopScore.axisScores.containsKey(PcScoreAxis.DISPLAY))
        assertTrue(desktopScore.totalScore in 1..100)
        assertTrue(miniScore.totalScore in 1..100)
        assertTrue("High-end desktop should outscore entry N100 mini PC", desktopScore.totalScore > miniScore.totalScore)

        // Laptop included -> Display axis enabled (7 axes)
        assertTrue(CompareAnalyzer.shouldIncludePcDisplayAxis(listOf(gamingDesktop, laptop)))
        val laptopScore = CompareAnalyzer.computePcScore(laptop, includeDisplayAxis = true)
        assertEquals(7, laptopScore.includedAxes.size)
        assertTrue(laptopScore.axisScores.containsKey(PcScoreAxis.DISPLAY))

        // PC Difference Highlights
        val highlights = CompareAnalyzer.buildDifferenceHighlights(listOf(gamingDesktop, miniPc))
        assertTrue("PC comparison should produce difference highlights", highlights.isNotEmpty())
        assertTrue(highlights.any { it.contains("メモリ差") })
        assertTrue(highlights.any { it.contains("専用GPU") })
    }
}
