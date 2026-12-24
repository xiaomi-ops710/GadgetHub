package com.amiami.gadgethub.bluetooth

import android.Manifest
import android.annotation.SuppressLint
import android.app.PendingIntent
import android.bluetooth.BluetoothClass
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.companion.AssociationInfo
import android.companion.AssociationRequest
import android.companion.BluetoothDeviceFilter
import android.companion.CompanionDeviceManager
import android.companion.ObservingDevicePresenceRequest
import android.content.Context
import android.content.IntentSender
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.amiami.gadgethub.R
import com.amiami.gadgethub.data.AppPreferencesRepository
import com.amiami.gadgethub.data.CompanionConnectionTracker
import com.amiami.gadgethub.data.DeviceCompanionLinkEntity
import com.amiami.gadgethub.data.GadgetDatabase
import com.amiami.gadgethub.notification.AppNotificationChannels
import com.amiami.gadgethub.notification.NotificationDecisionLogic
import com.amiami.gadgethub.util.AppDeepLinkDestination
import com.amiami.gadgethub.util.AppDeepLinks
import kotlinx.coroutines.flow.first
import java.util.Locale

enum class BondedBluetoothDeviceKind {
    EARPHONES,
    WATCH,
    OTHER,
}

data class BondedBluetoothDeviceInfo(
    val name: String,
    val macAddress: String,
    val isCurrentlyConnected: Boolean = false,
    val kind: BondedBluetoothDeviceKind = BondedBluetoothDeviceKind.OTHER,
)

/**
 * Helper managing bonded Bluetooth device listing, CompanionDeviceManager presence
 * observation (API 31–35 & API 36+), telemetry persistence, and silent/low-battery notifications.
 */
object CompanionBluetoothManager {
    const val ACTION_BATTERY_LEVEL_CHANGED = "android.bluetooth.device.action.BATTERY_LEVEL_CHANGED"
    const val EXTRA_BATTERY_LEVEL = "android.bluetooth.device.extra.BATTERY_LEVEL"

    fun hasBluetoothConnectPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_CONNECT,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun isBluetoothEnabled(context: Context): Boolean {
        val adapter = runCatching {
            context.getSystemService(BluetoothManager::class.java)?.adapter
        }.getOrNull() ?: return false
        return runCatching { adapter.isEnabled }.getOrDefault(false)
    }

    @SuppressLint("MissingPermission")
    fun listBondedDevices(context: Context): List<BondedBluetoothDeviceInfo> {
        if (!hasBluetoothConnectPermission(context)) return emptyList()
        val adapter = runCatching {
            context.getSystemService(BluetoothManager::class.java)?.adapter
        }.getOrNull() ?: return emptyList()

        val bonded = runCatching { adapter.bondedDevices }.getOrNull().orEmpty()
        return bonded.mapNotNull { device ->
            val mac = CompanionConnectionTracker.normalizeMacAddress(
                runCatching { device.address }.getOrNull(),
            )
            if (mac.isBlank()) return@mapNotNull null
            val name = runCatching { device.name }.getOrNull()?.trim().orEmpty().ifBlank { mac }
            val btClass = runCatching { device.bluetoothClass }.getOrNull()
            val kind = classifyDeviceKind(
                majorDeviceClass = btClass?.majorDeviceClass,
                deviceClass = btClass?.deviceClass,
                name = name,
            )
            BondedBluetoothDeviceInfo(
                name = name,
                macAddress = mac,
                isCurrentlyConnected = isDeviceCurrentlyConnected(device),
                kind = kind,
            )
        }.sortedWith(
            compareByDescending<BondedBluetoothDeviceInfo> { it.isCurrentlyConnected }
                .thenBy { it.name.lowercase(Locale.ROOT) },
        )
    }

    fun classifyDeviceKind(
        majorDeviceClass: Int?,
        deviceClass: Int?,
        name: String,
    ): BondedBluetoothDeviceKind {
        val lower = name.lowercase(Locale.ROOT)
        if (majorDeviceClass == BluetoothClass.Device.Major.WEARABLE ||
            deviceClass == BluetoothClass.Device.WEARABLE_WRIST_WATCH ||
            lower.contains("watch") ||
            lower.contains("band") ||
            lower.contains("garmin") ||
            lower.contains("fitbit") ||
            lower.contains("amazfit") ||
            lower.contains("ウォッチ") ||
            lower.contains("バンド")
        ) {
            return BondedBluetoothDeviceKind.WATCH
        }
        if (majorDeviceClass == BluetoothClass.Device.Major.AUDIO_VIDEO ||
            deviceClass == BluetoothClass.Device.AUDIO_VIDEO_HEADPHONES ||
            deviceClass == BluetoothClass.Device.AUDIO_VIDEO_WEARABLE_HEADSET ||
            deviceClass == BluetoothClass.Device.AUDIO_VIDEO_HANDSFREE ||
            lower.contains("airpods") ||
            lower.contains("buds") ||
            lower.contains("ear") ||
            lower.contains("wf-") ||
            lower.contains("wh-") ||
            lower.contains("headphone") ||
            lower.contains("pod") ||
            lower.contains("soundcore") ||
            lower.contains("bose") ||
            lower.contains("sennheiser") ||
            lower.contains("イヤホン") ||
            lower.contains("ヘッドホン")
        ) {
            return BondedBluetoothDeviceKind.EARPHONES
        }
        return BondedBluetoothDeviceKind.OTHER
    }

    private fun isDeviceCurrentlyConnected(device: BluetoothDevice): Boolean {
        return runCatching {
            val method = device.javaClass.getMethod("isConnected")
            (method.invoke(device) as? Boolean) == true
        }.getOrDefault(false)
    }

    /**
     * Optionally triggers the system CompanionDeviceManager association dialog on API 26+
     * for a specific device name/address so the OS authorizes presence observation.
     */
    fun requestSystemCompanionAssociation(
        context: Context,
        macAddress: String,
        onIntentSenderReady: (IntentSender) -> Unit,
        onFallbackDirectLink: () -> Unit,
    ) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            onFallbackDirectLink()
            return
        }
        val manager = runCatching {
            context.getSystemService(CompanionDeviceManager::class.java)
        }.getOrNull()
        if (manager == null) {
            onFallbackDirectLink()
            return
        }
        val normalizedMac = CompanionConnectionTracker.normalizeMacAddress(macAddress)
        if (isAlreadyAssociated(manager, normalizedMac)) {
            startObservingPresence(context, normalizedMac)
            onFallbackDirectLink()
            return
        }

        val request = runCatching {
            val filter = BluetoothDeviceFilter.Builder()
                .setAddress(normalizedMac)
                .build()
            AssociationRequest.Builder()
                .addDeviceFilter(filter)
                .setSingleDevice(true)
                .build()
        }.getOrNull()
        if (request == null) {
            onFallbackDirectLink()
            return
        }

        val callback = object : CompanionDeviceManager.Callback() {
            @Deprecated("Deprecated in Java")
            override fun onDeviceFound(chooserLauncher: IntentSender) {
                onIntentSenderReady(chooserLauncher)
            }

            override fun onAssociationPending(intentSender: IntentSender) {
                onIntentSenderReady(intentSender)
            }

            override fun onAssociationCreated(associationInfo: AssociationInfo) {
                startObservingPresence(context, normalizedMac, associationInfo.id)
                onFallbackDirectLink()
            }

            override fun onFailure(error: CharSequence?) {
                onFallbackDirectLink()
            }
        }

        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                manager.associate(request, ContextCompat.getMainExecutor(context), callback)
            } else {
                manager.associate(request, callback, Handler(Looper.getMainLooper()))
            }
        }.onFailure {
            onFallbackDirectLink()
        }
    }

    @Suppress("DEPRECATION")
    private fun isAlreadyAssociated(manager: CompanionDeviceManager, normalizedMac: String): Boolean {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                manager.myAssociations.any { info ->
                    CompanionConnectionTracker.normalizeMacAddress(info.deviceMacAddress?.toString()) == normalizedMac
                }
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                manager.associations.any { mac ->
                    CompanionConnectionTracker.normalizeMacAddress(mac) == normalizedMac
                }
            } else {
                false
            }
        }.getOrDefault(false)
    }

    @Suppress("DEPRECATION")
    private fun findAssociationId(manager: CompanionDeviceManager, normalizedMac: String): Int? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return null
        return runCatching {
            manager.myAssociations.firstOrNull { info ->
                CompanionConnectionTracker.normalizeMacAddress(info.deviceMacAddress?.toString()) == normalizedMac
            }?.id
        }.getOrNull()
    }

    /**
     * Starts CompanionDeviceManager presence observation for an associated device.
     * Uses `ObservingDevicePresenceRequest` on API 36+, and legacy `startObservingDevicePresence(mac)`
     * on API 31–35. Safely no-ops on unsupported OS versions or unassociated devices.
     */
    @Suppress("DEPRECATION")
    fun startObservingPresence(
        context: Context,
        macAddress: String,
        explicitAssociationId: Int? = null,
    ) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        val normalizedMac = CompanionConnectionTracker.normalizeMacAddress(macAddress)
        if (normalizedMac.isBlank()) return
        val manager = runCatching {
            context.getSystemService(CompanionDeviceManager::class.java)
        }.getOrNull() ?: return

        runCatching {
            if (Build.VERSION.SDK_INT >= 36) {
                val assocId = explicitAssociationId ?: findAssociationId(manager, normalizedMac)
                if (assocId != null) {
                    val req = ObservingDevicePresenceRequest.Builder()
                        .setAssociationId(assocId)
                        .build()
                    manager.startObservingDevicePresence(req)
                }
            } else {
                if (isAlreadyAssociated(manager, normalizedMac)) {
                    manager.startObservingDevicePresence(normalizedMac)
                }
            }
        }
    }

    @Suppress("DEPRECATION")
    fun stopObservingPresence(context: Context, macAddress: String) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        val normalizedMac = CompanionConnectionTracker.normalizeMacAddress(macAddress)
        if (normalizedMac.isBlank()) return
        val manager = runCatching {
            context.getSystemService(CompanionDeviceManager::class.java)
        }.getOrNull() ?: return

        runCatching {
            if (Build.VERSION.SDK_INT >= 36) {
                val assocId = findAssociationId(manager, normalizedMac)
                if (assocId != null) {
                    val req = ObservingDevicePresenceRequest.Builder()
                        .setAssociationId(assocId)
                        .build()
                    manager.stopObservingDevicePresence(req)
                }
            } else {
                manager.stopObservingDevicePresence(normalizedMac)
            }
        }
    }

    suspend fun reRegisterAllObservers(context: Context) {
        val db = GadgetDatabase.getInstance(context)
        val links = runCatching { db.companionLinkDao().getAllLinksOnce() }.getOrDefault(emptyList())
        links.forEach { link ->
            startObservingPresence(context, link.macAddress)
        }
    }

    /**
     * Handles an incoming connection event for [macAddress].
     * Updates Room telemetry (with 30s debounce) and posts a quiet connection notification if enabled.
     */
    suspend fun handleDeviceConnected(
        context: Context,
        macAddress: String,
        bluetoothName: String? = null,
        nowMillis: Long = System.currentTimeMillis(),
    ) {
        val normalizedMac = CompanionConnectionTracker.normalizeMacAddress(macAddress)
        if (normalizedMac.isBlank()) return

        val db = GadgetDatabase.getInstance(context)
        val linkDao = db.companionLinkDao()
        val existing = linkDao.getByMacAddress(normalizedMac) ?: return

        val (updated, _) = CompanionConnectionTracker.applyConnectionEvent(
            current = existing,
            nowMillis = nowMillis,
            bluetoothName = bluetoothName,
        )
        linkDao.upsertLink(updated)

        val device = db.deviceDao().getAllDevicesOnce().firstOrNull { it.id == updated.deviceId } ?: return
        val settings = AppPreferencesRepository(context).settingsFlow.first()
        if (settings.effectiveNotifyDeviceConnection) {
            postOrUpdateConnectionNotification(
                context = context,
                deviceId = device.id,
                deviceName = device.name,
                batteryLevel = updated.validBatteryPercent,
            )
        }
    }

    /**
     * Handles an incoming disconnection event for [macAddress].
     * Updates Room telemetry and dismisses the active connection notification for that device.
     */
    suspend fun handleDeviceDisconnected(
        context: Context,
        macAddress: String,
        nowMillis: Long = System.currentTimeMillis(),
    ) {
        val normalizedMac = CompanionConnectionTracker.normalizeMacAddress(macAddress)
        if (normalizedMac.isBlank()) return

        val db = GadgetDatabase.getInstance(context)
        val linkDao = db.companionLinkDao()
        val existing = linkDao.getByMacAddress(normalizedMac) ?: return

        val updated = CompanionConnectionTracker.applyDisconnectionEvent(
            current = existing,
            nowMillis = nowMillis,
        )
        linkDao.upsertLink(updated)

        runCatching {
            NotificationManagerCompat.from(context).cancel(
                AppNotificationChannels.deviceConnectionNotificationId(updated.deviceId),
            )
        }
    }

    /**
     * Handles `android.bluetooth.device.action.BATTERY_LEVEL_CHANGED` for [macAddress].
     * Persists cached overall battery level, silently updates the same connection notification ID,
     * and fires a deduplicated low-battery alert when `<= 20%` and armed.
     */
    suspend fun handleBatteryLevelChanged(
        context: Context,
        macAddress: String,
        rawBatteryLevel: Int,
        nowMillis: Long = System.currentTimeMillis(),
    ) {
        val normalizedMac = CompanionConnectionTracker.normalizeMacAddress(macAddress)
        if (normalizedMac.isBlank()) return

        val db = GadgetDatabase.getInstance(context)
        val linkDao = db.companionLinkDao()
        val existing = linkDao.getByMacAddress(normalizedMac) ?: return

        val result = CompanionConnectionTracker.applyBatteryUpdate(
            current = existing,
            rawBatteryLevel = rawBatteryLevel,
            nowMillis = nowMillis,
        )
        linkDao.upsertLink(result.updated)

        val device = db.deviceDao().getAllDevicesOnce().firstOrNull { it.id == result.updated.deviceId } ?: return
        val settings = AppPreferencesRepository(context).settingsFlow.first()
        if (!settings.effectiveNotifyDeviceConnection) return

        // Update the existing connection notification in-place quietly when connected
        if (result.updated.isConnected) {
            postOrUpdateConnectionNotification(
                context = context,
                deviceId = device.id,
                deviceName = device.name,
                batteryLevel = result.updated.validBatteryPercent,
            )
        }

        // Fire low-battery alert once per charge cycle if enabled & <= 20%
        if (settings.effectiveNotifyLowBatteryAlert && result.shouldTriggerLowBatteryAlert) {
            val pct = result.updated.validBatteryPercent ?: return
            postLowBatteryNotification(
                context = context,
                deviceId = device.id,
                deviceName = device.name,
                batteryPercent = pct,
            )
        }
    }

    @SuppressLint("MissingPermission")
    fun postOrUpdateConnectionNotification(
        context: Context,
        deviceId: Long,
        deviceName: String,
        batteryLevel: Int?,
    ) {
        if (!AppNotificationChannels.hasNotificationPermission(context)) return
        AppNotificationChannels.ensureChannels(context)

        val notifId = AppNotificationChannels.deviceConnectionNotificationId(deviceId)
        val intent = AppDeepLinks.createIntent(context, AppDeepLinkDestination.DeviceDetail(deviceId))
        val pendingIntent = PendingIntent.getActivity(
            context,
            notifId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val body = NotificationDecisionLogic.formatConnectionNotificationBody(batteryLevel)
        val notification = NotificationCompat.Builder(
            context,
            AppNotificationChannels.CHANNEL_DEVICE_CONNECTION,
        )
            .setSmallIcon(R.drawable.ic_widget_bluetooth)
            .setContentTitle(deviceName)
            .setContentText(body)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(notifId, notification)
        }
    }

    @SuppressLint("MissingPermission")
    private fun postLowBatteryNotification(
        context: Context,
        deviceId: Long,
        deviceName: String,
        batteryPercent: Int,
    ) {
        if (!AppNotificationChannels.hasNotificationPermission(context)) return
        AppNotificationChannels.ensureChannels(context)

        val notifId = AppNotificationChannels.lowBatteryNotificationId(deviceId)
        val intent = AppDeepLinks.createIntent(context, AppDeepLinkDestination.DeviceDetail(deviceId))
        val pendingIntent = PendingIntent.getActivity(
            context,
            notifId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(
            context,
            AppNotificationChannels.CHANNEL_DEVICE_CONNECTION,
        )
            .setSmallIcon(R.drawable.ic_widget_battery)
            .setContentTitle("$deviceName の電池残量が少なくなっています")
            .setContentText("残り ${batteryPercent}% です。充電をおすすめします。")
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(notifId, notification)
        }
    }

    @Suppress("DEPRECATION")
    fun extractBluetoothDevice(intent: android.content.Intent): BluetoothDevice? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
        } else {
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
        }
    }
}
