package com.amiami.gadgethub

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.amiami.gadgethub.util.CutoutOptions
import com.amiami.gadgethub.util.DeviceImageProcessor
import com.amiami.gadgethub.util.ExternalUrlGuard
import kotlinx.coroutines.test.runTest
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DeviceImageCutoutTest {

    @Test
    fun `exterior BFS removes outer white background while preserving inner white screen`() {
        val w = 60
        val h = 80
        val pixels = IntArray(w * h) { Color.WHITE }

        // Draw a dark phone bezel rectangle at x in 15..44, y in 15..64 with a pure white screen inside
        for (y in 15..64) {
            for (x in 15..44) {
                val isBezel = x <= 18 || x >= 41 || y <= 18 || y >= 61
                pixels[y * w + x] = if (isBezel) Color.rgb(28, 30, 34) else Color.WHITE
            }
        }

        val result = DeviceImageProcessor.processPixels(
            srcPixels = pixels,
            width = w,
            height = h,
            options = CutoutOptions(
                applyCutout = true,
                tolerance = 0.28f,
                edgeSmoothness = 0.4f,
                autoCrop = false,
            ),
        )

        // Outer corner must be fully transparent
        val cornerAlpha = (result.pixels[0] ushr 24) and 0xFF
        assertEquals("Outer white corner should be transparent", 0, cornerAlpha)

        // Center of the white phone screen (30, 40) must remain 100% opaque white
        val screenCenter = result.pixels[40 * w + 30]
        val screenAlpha = (screenCenter ushr 24) and 0xFF
        assertEquals("Interior white screen must stay fully opaque", 255, screenAlpha)
    }

    @Test
    fun `autoCrop trims transparent margins and preserves balanced padding`() {
        val w = 120
        val h = 120
        val pixels = IntArray(w * h) { Color.WHITE }

        // Place a 40x60 dark device in the center
        for (y in 30 until 90) {
            for (x in 40 until 80) {
                pixels[y * w + x] = Color.rgb(35, 50, 75)
            }
        }

        val result = DeviceImageProcessor.processPixels(
            srcPixels = pixels,
            width = w,
            height = h,
            options = CutoutOptions(
                applyCutout = true,
                tolerance = 0.25f,
                edgeSmoothness = 0.35f,
                autoCrop = true,
            ),
        )

        assertTrue("Cropped width should be smaller than source", result.width < w)
        assertTrue("Cropped height should be smaller than source", result.height < h)
        assertTrue("Cropped width should keep small margin around 40px subject", result.width in 48..76)
        assertTrue("Cropped height should keep small margin around 60px subject", result.height in 68..96)
    }

    @Test
    fun `all white image does not crash or return empty dimensions`() {
        val pixels = IntArray(20 * 20) { Color.WHITE }
        val result = DeviceImageProcessor.processPixels(
            srcPixels = pixels,
            width = 20,
            height = 20,
            options = CutoutOptions(applyCutout = true, tolerance = 0.9f, autoCrop = true),
        )
        assertEquals(20, result.width)
        assertEquals(20, result.height)
    }

    @Test
    fun `external URL validator enforces public http and https schemes`() {
        assertTrue(
            ExternalUrlGuard.validatePublicHttpUrl("https://k-tai.watch.impress.co.jp/test.png").isSuccess,
        )
        assertFalse(
            ExternalUrlGuard.validatePublicHttpUrl("file:///etc/passwd").isSuccess,
        )
        assertFalse(
            ExternalUrlGuard.validatePublicHttpUrl("javascript:alert(1)").isSuccess,
        )
        assertFalse(
            ExternalUrlGuard.validatePublicHttpUrl("http://127.0.0.1/internal.png").isSuccess,
        )
        assertFalse(
            ExternalUrlGuard.validatePublicHttpUrl("http://localhost:8080/a.jpg").isSuccess,
        )
        assertFalse(
            ExternalUrlGuard.validatePublicHttpUrl("http://192.168.1.1/cam.jpg").isSuccess,
        )
    }

    @Test
    fun `ensureMutableSoftwareArgb8888 converts immutable bitmap and loadBitmapFromUri surfaces concrete error`() = runTest {
        val immutable = Bitmap.createBitmap(16, 16, Bitmap.Config.RGB_565).copy(Bitmap.Config.RGB_565, false)
        val software = DeviceImageProcessor.ensureMutableSoftwareArgb8888(immutable)
        assertEquals(Bitmap.Config.ARGB_8888, software.config)
        assertTrue("Converted bitmap must be mutable for BFS cutout", software.isMutable)

        val context = ApplicationProvider.getApplicationContext<Context>()
        val missingFile = File(context.cacheDir, "nonexistent_device_image_999.png")
        if (missingFile.exists()) missingFile.delete()
        val missingResult = DeviceImageProcessor.loadBitmapFromUri(
            context = context,
            uri = Uri.fromFile(missingFile),
        )
        assertTrue("Missing file URI should fail cleanly", missingResult.isFailure)
        val msg = missingResult.exceptionOrNull()?.message.orEmpty()
        assertTrue("Failure should include a descriptive reason", msg.contains("読み込めませんでした") || msg.contains("読み込みエラー"))
    }

    @Test
    fun `save transparent PNG to filesDir device_images and fallback cleanly on missing path`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val source = Bitmap.createBitmap(48, 64, Bitmap.Config.ARGB_8888).apply {
            setHasAlpha(true)
            eraseColor(Color.WHITE)
            for (y in 12 until 52) {
                for (x in 12 until 36) {
                    setPixel(x, y, Color.rgb(42, 92, 168))
                }
            }
        }

        val cutout = DeviceImageProcessor.processBitmap(
            source = source,
            options = CutoutOptions(applyCutout = true, autoCrop = true),
        )
        val savedPath = DeviceImageProcessor.saveDeviceImagePng(context, cutout).getOrThrow()
        assertTrue("Saved file must be inside device_images dir", savedPath.contains("device_images"))
        assertTrue("Saved file must be PNG", savedPath.endsWith(".png"))
        assertTrue("Saved file must exist on disk", File(savedPath).exists())

        val reloaded = DeviceImageProcessor.loadBitmapFromFile(savedPath)
        assertNotNull("Saved PNG should reload cleanly", reloaded)

        // Delete managed file & confirm safe fallback (null) when path no longer exists
        DeviceImageProcessor.deleteManagedImageIfExists(context, savedPath)
        assertFalse("Managed file should be deleted", File(savedPath).exists())
        assertNull("Missing path should safely return null", DeviceImageProcessor.loadBitmapFromFile(savedPath))
        assertNull("Blank path should safely return null", DeviceImageProcessor.loadBitmapFromFile(""))
    }
}
