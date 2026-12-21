package com.amiami.gadgethub

import com.amiami.gadgethub.data.AppSettings
import com.amiami.gadgethub.data.DeviceCategory
import com.amiami.gadgethub.data.DeviceEntity
import com.amiami.gadgethub.data.DeviceIllustrationPreset
import com.amiami.gadgethub.data.GadgetBackupManager
import com.amiami.gadgethub.data.IllustrationCutoutType
import com.amiami.gadgethub.data.IllustrationDeviceType
import com.amiami.gadgethub.data.IllustrationFrameColor
import com.amiami.gadgethub.data.IllustrationFrameStyle
import com.amiami.gadgethub.data.IllustrationOrientation
import com.amiami.gadgethub.util.DevicePerformanceProfile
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
class V12FeaturesTest {

    @Test
    fun illustrationPreset_roundTripsAllFieldsThroughUri() {
        val original = DeviceIllustrationPreset(
            deviceType = IllustrationDeviceType.TABLET,
            orientation = IllustrationOrientation.LANDSCAPE,
            cutout = IllustrationCutoutType.DYNAMIC_ISLAND,
            frameStyle = IllustrationFrameStyle.CLASSIC,
            frameColor = IllustrationFrameColor.PURPLE,
            classicHomeButton = false,
        )

        val uri = original.toUriString()
        assertTrue(DeviceIllustrationPreset.isPresetUri(uri))
        assertTrue(uri.startsWith("preset://v1?"))

        val parsed = DeviceIllustrationPreset.parse(uri)
        assertEquals(original, parsed)
        assertEquals(IllustrationCutoutType.NONE, parsed!!.effectiveCutout)
    }

    @Test
    fun illustrationPreset_ignoresLocalFilePathsAndRecoversFromMalformedQuery() {
        assertFalse(DeviceIllustrationPreset.isPresetUri(""))
        assertFalse(DeviceIllustrationPreset.isPresetUri("/data/user/0/com.amiami.gadgethub/files/device.png"))
        assertNull(DeviceIllustrationPreset.parse("/data/user/0/com.amiami.gadgethub/files/device.png"))

        val recovered = DeviceIllustrationPreset.parse("preset://v1?type=UNKNOWN&color=GOLD&home=0&garbage")
        assertNotNull(recovered)
        recovered!!
        assertEquals(IllustrationDeviceType.SMARTPHONE, recovered.deviceType)
        assertEquals(IllustrationFrameColor.GOLD, recovered.frameColor)
        assertFalse(recovered.classicHomeButton)
    }

    @Test
    fun deviceEntity_distinguishesIllustrationPresetFromLocalPhoto() {
        val presetUri = DeviceIllustrationPreset(
            deviceType = IllustrationDeviceType.SMARTPHONE,
            cutout = IllustrationCutoutType.TEARDROP,
            frameColor = IllustrationFrameColor.BLUE,
        ).toUriString()

        val presetDevice = DeviceEntity(name = "Preset Phone", imagePath = presetUri)
        assertTrue(presetDevice.isIllustrationPreset)
        assertFalse(presetDevice.hasLocalPhotoImage)

        val photoDevice = DeviceEntity(name = "Photo Phone", imagePath = "/data/files/img.png")
        assertFalse(photoDevice.isIllustrationPreset)
        assertTrue(photoDevice.hasLocalPhotoImage)

        val emptyDevice = DeviceEntity(name = "Empty Phone", imagePath = "")
        assertFalse(emptyDevice.isIllustrationPreset)
        assertFalse(emptyDevice.hasLocalPhotoImage)
    }

    @Test
    fun backupExportAndRestore_preservesIllustrationPresetWithoutExposingLocalImagePaths() {
        val preset = DeviceIllustrationPreset(
            deviceType = IllustrationDeviceType.SMARTPHONE,
            orientation = IllustrationOrientation.PORTRAIT,
            cutout = IllustrationCutoutType.LEFT_PUNCH,
            frameStyle = IllustrationFrameStyle.FULL_SCREEN,
            frameColor = IllustrationFrameColor.GREEN,
            classicHomeButton = true,
        )
        val presetDevice = DeviceEntity(
            id = 1L,
            name = "Vector Phone",
            category = DeviceCategory.SMARTPHONE.name,
            imagePath = preset.toUriString(),
        )
        val localPhotoDevice = DeviceEntity(
            id = 2L,
            name = "Local Photo Phone",
            category = DeviceCategory.SMARTPHONE.name,
            imagePath = "/data/user/0/com.amiami.gadgethub/files/device_images/secret.png",
        )

        val json = GadgetBackupManager.exportToJson(
            devices = listOf(presetDevice, localPhotoDevice),
            compareSlots = emptyList(),
            settings = AppSettings(),
        )

        // Security invariant: never serialize raw imagePath or local file path
        assertFalse(json.contains("\"imagePath\""))
        assertFalse(json.contains("secret.png"))
        assertTrue(json.contains("\"illustrationPreset\""))

        val parsed = GadgetBackupManager.parseBackupJson(json).getOrThrow()
        assertEquals(2, parsed.devices.size)
        val restoredPreset = parsed.devices.first { it.entity.name == "Vector Phone" }.entity
        val restoredPhoto = parsed.devices.first { it.entity.name == "Local Photo Phone" }.entity

        assertEquals(preset.toUriString(), restoredPreset.imagePath)
        assertEquals("", restoredPhoto.imagePath)
    }

    @Test
    fun backupRestore_rejectsFilePathInjectedIntoIllustrationPresetField() {
        val maliciousJson = """
            {
              "schemaVersion": 2,
              "appId": "my_gadget_hub",
              "devices": [
                {
                  "id": 1,
                  "name": "Injected",
                  "illustrationPreset": "/etc/passwd"
                }
              ]
            }
        """.trimIndent()

        val parsed = GadgetBackupManager.parseBackupJson(maliciousJson).getOrThrow()
        assertEquals(1, parsed.devices.size)
        assertEquals("", parsed.devices.first().entity.imagePath)
    }

    @Test
    fun performanceProfile_scalesMemoryAndThumbnailCapsForLowRamVsFlagship() {
        val lowRam = DevicePerformanceProfile.computeMemoryBudget(
            memoryClassMb = 64,
            isLowRamDevice = true,
        )
        val flagship = DevicePerformanceProfile.computeMemoryBudget(
            memoryClassMb = 512,
            isLowRamDevice = false,
        )

        assertTrue(lowRam.isLowRamDevice)
        assertFalse(flagship.isLowRamDevice)
        assertTrue(lowRam.deviceImageCacheKb < flagship.deviceImageCacheKb)
        assertTrue(lowRam.newsImageCacheKb < flagship.newsImageCacheKb)
        assertTrue(lowRam.maxDeviceThumbPx < flagship.maxDeviceThumbPx)
        assertTrue(lowRam.maxNewsThumbPx < flagship.maxNewsThumbPx)
        assertTrue(lowRam.maxNewsDiskFiles < flagship.maxNewsDiskFiles)
        assertTrue(lowRam.deviceImageCacheKb in 1536..3584)
        assertTrue(flagship.deviceImageCacheKb in 3072..10240)
    }
}
