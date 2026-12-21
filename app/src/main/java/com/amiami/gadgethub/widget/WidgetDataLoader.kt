package com.amiami.gadgethub.widget

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Bitmap
import androidx.glance.appwidget.updateAll
import com.amiami.gadgethub.data.AppPreferencesRepository
import com.amiami.gadgethub.data.AppSettings
import com.amiami.gadgethub.data.DeviceCategory
import com.amiami.gadgethub.data.DeviceEntity
import com.amiami.gadgethub.data.DeviceOwnershipStatus
import com.amiami.gadgethub.data.GadgetDatabase
import com.amiami.gadgethub.util.DateUtils
import com.amiami.gadgethub.util.DeviceDetailSpecSplitter
import com.amiami.gadgethub.util.DeviceIllustrationBitmapRenderer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ReturnWidgetSnapshot(
    val isEnabled: Boolean,
    val targetLabel: String,
    val targetDateIso: String,
    val formattedDate: String,
    val daysRemaining: Long?,
    val progressRatio: Float,
)

data class DeviceMiniWidgetSnapshot(
    val device: DeviceEntity?,
    val artworkBitmap: Bitmap?,
    val osLine: String,
    val socLine: String,
    val memLine: String,
    val batteryLine: String,
    val displayLine: String,
)

data class OwnedSmartphoneRowSnapshot(
    val id: Long,
    val name: String,
    val subtitle: String,
    val roleBadge: String,
    val thumbnail: Bitmap?,
)

object WidgetPreferencesStore {
    private const val PREFS_NAME = "gadget_hub_widget_prefs"
    private const val KEY_DEVICE_PREFIX = "widget_device_id_"

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun saveSelectedDeviceId(context: Context, appWidgetId: Int, deviceId: Long) {
        prefs(context).edit().putLong("$KEY_DEVICE_PREFIX$appWidgetId", deviceId).apply()
    }

    fun getSelectedDeviceId(context: Context, appWidgetId: Int): Long? {
        val value = prefs(context).getLong("$KEY_DEVICE_PREFIX$appWidgetId", -1L)
        return value.takeIf { it > 0L }
    }

    fun removeWidgetBinding(context: Context, appWidgetId: Int) {
        prefs(context).edit().remove("$KEY_DEVICE_PREFIX$appWidgetId").apply()
    }
}

object WidgetDataLoader {

    suspend fun loadReturnSnapshot(context: Context): ReturnWidgetSnapshot = withContext(Dispatchers.IO) {
        val settings: AppSettings = runCatching {
            AppPreferencesRepository(context.applicationContext).settingsFlow.first()
        }.getOrDefault(AppSettings())

        val enabled = settings.showReturnCountdown && settings.returnTargetDateIso.isNotBlank()
        val days = if (enabled) DateUtils.daysUntilIsoDate(settings.returnTargetDateIso) else null
        val formattedDate = if (settings.returnTargetDateIso.isNotBlank()) {
            DateUtils.formatJapaneseDate(settings.returnTargetDateIso)
        } else {
            ""
        }
        // Expressive progress indicator ratio: shows urgency smoothly over a 365-day window
        val ratio = when {
            days == null -> 0f
            days <= 0L -> 1f
            else -> (1f - (days.coerceAtMost(365L) / 365f)).coerceIn(0.08f, 1f)
        }
        ReturnWidgetSnapshot(
            isEnabled = enabled,
            targetLabel = settings.returnTargetLabel.ifBlank { "返却予定の端末" },
            targetDateIso = settings.returnTargetDateIso,
            formattedDate = formattedDate,
            daysRemaining = days,
            progressRatio = ratio,
        )
    }

    suspend fun loadDeviceMiniSnapshot(
        context: Context,
        appWidgetId: Int,
        artworkSizePx: Int = 280,
    ): DeviceMiniWidgetSnapshot = withContext(Dispatchers.IO) {
        val dao = GadgetDatabase.getInstance(context.applicationContext).deviceDao()
        val boundId = WidgetPreferencesStore.getSelectedDeviceId(context, appWidgetId)
        val device = boundId?.let { dao.getDeviceById(it) }
            ?: dao.getAllDevicesOnce()
                .filterNot { it.isArchived }
                .firstOrNull { it.statusEnum == DeviceOwnershipStatus.OWNED }
        if (device == null) {
            return@withContext DeviceMiniWidgetSnapshot(
                device = null,
                artworkBitmap = null,
                osLine = "",
                socLine = "",
                memLine = "",
                batteryLine = "",
                displayLine = "",
            )
        }
        val safeArtSize = artworkSizePx.coerceIn(120, 360)
        val art = DeviceIllustrationBitmapRenderer.loadOrRenderDeviceArtwork(device, safeArtSize)
        val parsedMem = DeviceDetailSpecSplitter.parseMemoryAndStorage(device.memoryStorage)
        val memSummary = listOfNotNull(
            parsedMem.formattedRam.takeIf { it.isNotBlank() },
            parsedMem.storageLabel.takeIf { it.isNotBlank() },
        ).joinToString(" / ").ifBlank { DeviceDetailSpecSplitter.cleanValue(device.memoryStorage) }

        DeviceMiniWidgetSnapshot(
            device = device,
            artworkBitmap = art,
            osLine = DeviceDetailSpecSplitter.cleanValue(device.osRom),
            socLine = DeviceDetailSpecSplitter.cleanValue(device.soc),
            memLine = memSummary,
            batteryLine = listOfNotNull(
                DeviceDetailSpecSplitter.cleanValue(device.battery).takeIf { it.isNotEmpty() },
                DeviceDetailSpecSplitter.cleanValue(device.charging).takeIf { it.isNotEmpty() },
            ).joinToString(" · "),
            displayLine = DeviceDetailSpecSplitter.cleanValue(device.displaySpec),
        )
    }

    /**
     * Loads ALL owned smartphones (no truncation limit!) with strictly bounded lightweight thumbnails
     * (`112px` for large collections, `128px` otherwise) so RemoteViews binder IPC never triggers
     * TransactionTooLargeException even with 20+ devices.
     */
    suspend fun loadOwnedSmartphones(context: Context): List<OwnedSmartphoneRowSnapshot> = withContext(Dispatchers.IO) {
        val allDevices = runCatching {
            GadgetDatabase.getInstance(context.applicationContext).deviceDao().getAllDevicesOnce()
        }.getOrDefault(emptyList())

        val ownedPhones = allDevices
            .filter {
                !it.isArchived &&
                    it.statusEnum == DeviceOwnershipStatus.OWNED &&
                    it.categoryEnum == DeviceCategory.SMARTPHONE
            }
            .sortedWith(
                compareBy<DeviceEntity> { if (it.role.contains("メイン")) 0 else 1 }
                    .thenByDescending { it.updatedAt },
            )

        // Adaptive thumbnail budget keeps total RemoteViews parcel safely under Android's 1MB Binder cap
        val thumbSizePx = when {
            ownedPhones.size > 16 -> 84
            ownedPhones.size > 10 -> 104
            else -> 128
        }

        ownedPhones.map { device ->
            val subParts = listOfNotNull(
                DeviceDetailSpecSplitter.cleanValue(device.soc).takeIf { it.isNotEmpty() },
                DeviceDetailSpecSplitter.cleanValue(device.memoryStorage).takeIf { it.isNotEmpty() },
                DeviceDetailSpecSplitter.cleanValue(device.colorName).takeIf { it.isNotEmpty() },
            ).take(2).joinToString(" · ")
            val thumb = DeviceIllustrationBitmapRenderer.loadOrRenderDeviceArtwork(device, thumbSizePx)
            OwnedSmartphoneRowSnapshot(
                id = device.id,
                name = device.name,
                subtitle = subParts.ifBlank { DeviceDetailSpecSplitter.cleanValue(device.osRom).ifBlank { "タップして詳細を表示" } },
                roleBadge = DeviceDetailSpecSplitter.cleanValue(device.role),
                thumbnail = thumb,
            )
        }
    }
}

/**
 * Triggers non-blocking asynchronous Glance widget updates whenever app data or settings change.
 */
object GadgetWidgetUpdater {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun refreshAll(context: Context) {
        val appContext = context.applicationContext
        scope.launch {
            runCatching { ReturnCountdownWidget().updateAll(appContext) }
            runCatching { DeviceMiniSpecWidget().updateAll(appContext) }
            runCatching { OwnedSmartphonesWidget().updateAll(appContext) }
        }
    }
}
