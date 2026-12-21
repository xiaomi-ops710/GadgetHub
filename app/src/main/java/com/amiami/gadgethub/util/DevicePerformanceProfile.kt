package com.amiami.gadgethub.util

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.provider.Settings

/**
 * Runtime device capability & memory budget profile to keep the app responsive and OOM-free
 * across both flagship devices and older/low-RAM Android 7.0 (API 24) hardware without removing features.
 */
data class DeviceMemoryBudget(
    val memoryClassMb: Int,
    val isLowRamDevice: Boolean,
    val deviceImageCacheKb: Int,
    val newsImageCacheKb: Int,
    val maxDeviceThumbPx: Int,
    val maxNewsThumbPx: Int,
    val maxNewsDiskFiles: Int,
)

object DevicePerformanceProfile {
    @Volatile
    private var cachedBudget: DeviceMemoryBudget? = null

    fun isLegacyApi(): Boolean = Build.VERSION.SDK_INT < Build.VERSION_CODES.O

    fun isBlurSafeApi(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    fun isSystemAnimatorDisabled(context: Context): Boolean = runCatching {
        val scale = Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        )
        scale <= 0f
    }.getOrDefault(false)

    fun memoryBudget(context: Context): DeviceMemoryBudget {
        cachedBudget?.let { return it }
        val am = runCatching {
            context.applicationContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        }.getOrNull()
        val memClass = (am?.memoryClass ?: 128).coerceAtLeast(32)
        val isLowRam = (am?.isLowRamDevice == true) || memClass <= 128
        val computed = computeMemoryBudget(memoryClassMb = memClass, isLowRamDevice = isLowRam)
        cachedBudget = computed
        return computed
    }

    /**
     * Pure calculation exposed for deterministic unit testing across low-RAM and flagship profiles.
     */
    fun computeMemoryBudget(memoryClassMb: Int, isLowRamDevice: Boolean): DeviceMemoryBudget {
        val safeMemMb = memoryClassMb.coerceAtLeast(32)
        val totalKb = safeMemMb * 1024
        val deviceCacheKb = if (isLowRamDevice) {
            (totalKb / 28).coerceIn(1536, 3584)
        } else {
            (totalKb / 18).coerceIn(3072, 10240)
        }
        val newsCacheKb = if (isLowRamDevice) {
            (totalKb / 34).coerceIn(1280, 3072)
        } else {
            (totalKb / 22).coerceIn(2560, 8192)
        }
        return DeviceMemoryBudget(
            memoryClassMb = safeMemMb,
            isLowRamDevice = isLowRamDevice,
            deviceImageCacheKb = deviceCacheKb,
            newsImageCacheKb = newsCacheKb,
            maxDeviceThumbPx = if (isLowRamDevice) 384 else 512,
            maxNewsThumbPx = if (isLowRamDevice) 440 else 640,
            maxNewsDiskFiles = if (isLowRamDevice) 44 else 80,
        )
    }
}
