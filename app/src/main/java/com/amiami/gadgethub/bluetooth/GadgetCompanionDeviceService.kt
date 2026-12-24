package com.amiami.gadgethub.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.companion.AssociationInfo
import android.companion.CompanionDeviceService
import android.companion.DevicePresenceEvent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.annotation.RequiresApi
import com.amiami.gadgethub.data.AppPreferencesRepository
import com.amiami.gadgethub.data.CompanionConnectionTracker
import com.amiami.gadgethub.notification.AppNotificationChannels
import com.amiami.gadgethub.notification.GadgetWorkScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * CompanionDeviceService listening for OS-managed presence events for associated earphones & watches.
 *
 * CRITICAL Android 16 (API 36+) rule:
 * - Overrides `onDevicePresenceEvent(DevicePresenceEvent)` WITHOUT calling `super` so
 *   deprecated `onDeviceAppeared` / `onDeviceDisappeared` are never double-invoked.
 */
@RequiresApi(Build.VERSION_CODES.S)
class GadgetCompanionDeviceService : CompanionDeviceService() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    @RequiresApi(36)
    override fun onDevicePresenceEvent(event: DevicePresenceEvent) {
        // Do NOT call super.onDevicePresenceEvent(event) — super delegates to deprecated
        // onDeviceAppeared/onDeviceDisappeared and causes double-firing on Android 16+.
        val assocId = event.associationId
        val manager = getSystemService(android.companion.CompanionDeviceManager::class.java) ?: return
        val assoc = runCatching {
            manager.myAssociations.firstOrNull { it.id == assocId }
        }.getOrNull() ?: return
        val mac = CompanionConnectionTracker.normalizeMacAddress(assoc.deviceMacAddress?.toString())
        if (mac.isBlank()) return
        val displayName = assoc.displayName?.toString()

        when (event.event) {
            DevicePresenceEvent.EVENT_BT_CONNECTED,
            DevicePresenceEvent.EVENT_BLE_APPEARED,
            -> {
                serviceScope.launch {
                    CompanionBluetoothManager.handleDeviceConnected(
                        context = applicationContext,
                        macAddress = mac,
                        bluetoothName = displayName,
                    )
                }
            }

            DevicePresenceEvent.EVENT_BT_DISCONNECTED,
            DevicePresenceEvent.EVENT_BLE_DISAPPEARED,
            -> {
                serviceScope.launch {
                    CompanionBluetoothManager.handleDeviceDisconnected(
                        context = applicationContext,
                        macAddress = mac,
                    )
                }
            }
        }
    }

    @Deprecated("Deprecated in Android 16; kept strictly for API 33-35")
    override fun onDeviceAppeared(associationInfo: AssociationInfo) {
        if (Build.VERSION.SDK_INT >= 36) return
        val mac = CompanionConnectionTracker.normalizeMacAddress(associationInfo.deviceMacAddress?.toString())
        if (mac.isBlank()) return
        serviceScope.launch {
            CompanionBluetoothManager.handleDeviceConnected(
                context = applicationContext,
                macAddress = mac,
                bluetoothName = associationInfo.displayName?.toString(),
            )
        }
    }

    @Deprecated("Deprecated in Android 16; kept strictly for API 33-35")
    override fun onDeviceDisappeared(associationInfo: AssociationInfo) {
        if (Build.VERSION.SDK_INT >= 36) return
        val mac = CompanionConnectionTracker.normalizeMacAddress(associationInfo.deviceMacAddress?.toString())
        if (mac.isBlank()) return
        serviceScope.launch {
            CompanionBluetoothManager.handleDeviceDisconnected(
                context = applicationContext,
                macAddress = mac,
            )
        }
    }

    @Deprecated("Deprecated in Android 13; kept strictly for API 31-32")
    override fun onDeviceAppeared(address: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) return
        val mac = CompanionConnectionTracker.normalizeMacAddress(address)
        if (mac.isBlank()) return
        serviceScope.launch {
            CompanionBluetoothManager.handleDeviceConnected(
                context = applicationContext,
                macAddress = mac,
            )
        }
    }

    @Deprecated("Deprecated in Android 13; kept strictly for API 31-32")
    override fun onDeviceDisappeared(address: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) return
        val mac = CompanionConnectionTracker.normalizeMacAddress(address)
        if (mac.isBlank()) return
        serviceScope.launch {
            CompanionBluetoothManager.handleDeviceDisconnected(
                context = applicationContext,
                macAddress = mac,
            )
        }
    }
}

/**
 * Lightweight broadcast receiver capturing Bluetooth ACL connection/disconnection and
 * overall battery level updates (`BATTERY_LEVEL_CHANGED`) for user-linked earphones & watches.
 * Safely handles `goAsync()` with null-safe `pendingResult?.finish()`.
 */
class BluetoothTelemetryReceiver : BroadcastReceiver() {
    @SuppressLint("MissingPermission")
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val device = CompanionBluetoothManager.extractBluetoothDevice(intent) ?: return
        val mac = CompanionConnectionTracker.normalizeMacAddress(
            runCatching { device.address }.getOrNull(),
        )
        if (mac.isBlank()) return
        val btName = if (CompanionBluetoothManager.hasBluetoothConnectPermission(context)) {
            runCatching { device.name }.getOrNull()
        } else {
            null
        }
        val appContext = context.applicationContext
        val pendingResult = goAsync()

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                when (action) {
                    BluetoothDevice.ACTION_ACL_CONNECTED -> {
                        CompanionBluetoothManager.handleDeviceConnected(
                            context = appContext,
                            macAddress = mac,
                            bluetoothName = btName,
                        )
                    }

                    BluetoothDevice.ACTION_ACL_DISCONNECTED -> {
                        CompanionBluetoothManager.handleDeviceDisconnected(
                            context = appContext,
                            macAddress = mac,
                        )
                    }

                    CompanionBluetoothManager.ACTION_BATTERY_LEVEL_CHANGED -> {
                        val rawLevel = intent.getIntExtra(CompanionBluetoothManager.EXTRA_BATTERY_LEVEL, -1)
                        CompanionBluetoothManager.handleBatteryLevelChanged(
                            context = appContext,
                            macAddress = mac,
                            rawBatteryLevel = rawLevel,
                        )
                    }
                }
            } finally {
                pendingResult?.finish()
            }
        }
    }
}

/**
 * Re-registers WorkManager periodic tasks and CompanionDeviceManager observers after reboot
 * or app update without keeping any foreground service alive.
 */
class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) {
            return
        }
        val appContext = context.applicationContext
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                AppNotificationChannels.ensureChannels(appContext)
                val settings = AppPreferencesRepository(appContext).settingsFlow.first()
                GadgetWorkScheduler.syncAppUpdateWork(appContext, settings.effectiveNotifyAppUpdates)
                GadgetWorkScheduler.syncReturnReminderWork(appContext, settings.effectiveNotifyReturnReminders)
                CompanionBluetoothManager.reRegisterAllObservers(appContext)
            } finally {
                pendingResult?.finish()
            }
        }
    }
}
