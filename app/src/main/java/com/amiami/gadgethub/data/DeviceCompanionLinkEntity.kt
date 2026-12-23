package com.amiami.gadgethub.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import com.amiami.gadgethub.notification.NotificationDecisionLogic
import kotlinx.coroutines.flow.Flow
import java.util.Locale

/**
 * Local-only Bluetooth / CompanionDeviceManager link & connection telemetry for
 * EARPHONES and SMARTWATCH devices.
 *
 * Intentionally excluded from cross-device JSON/ZIP backups so MAC addresses remain
 * strictly local to this handset and restoring on another phone never crashes.
 */
@Entity(
    tableName = "device_companion_links",
    indices = [Index(value = ["macAddress"])],
)
data class DeviceCompanionLinkEntity(
    @PrimaryKey val deviceId: Long,
    val macAddress: String,
    val bluetoothName: String = "",
    val isConnected: Boolean = false,
    val batteryLevel: Int? = null,
    val batteryUpdatedAt: Long = 0L,
    val lastConnectedAt: Long = 0L,
    val connectionCount: Int = 0,
    val lastEventAt: Long = 0L,
    val lowBatteryAlertArmed: Boolean = true,
) {
    val normalizedMac: String
        get() = CompanionConnectionTracker.normalizeMacAddress(macAddress)

    val validBatteryPercent: Int?
        get() = batteryLevel?.takeIf { it in 0..100 }
}

data class CompanionBatteryUpdateResult(
    val updated: DeviceCompanionLinkEntity,
    val shouldTriggerLowBatteryAlert: Boolean,
)

/**
 * Pure, JVM unit-testable state transitions for Bluetooth connection logs,
 * 30-second duplicate-event debouncing, and low-battery hysteresis.
 */
object CompanionConnectionTracker {
    const val CONNECTION_DEBOUNCE_MS = 30_000L

    fun normalizeMacAddress(raw: String?): String =
        raw?.trim()?.uppercase(Locale.ROOT).orEmpty()

    /**
     * Applies a connection event. Increments [DeviceCompanionLinkEntity.connectionCount]
     * only if the device was not already connected AND at least [debounceMs] elapsed since
     * the previous connection stamp, preventing double-counts from rapid reconnects or
     * simultaneous CompanionDeviceService + ACL_CONNECTED broadcasts.
     */
    fun applyConnectionEvent(
        current: DeviceCompanionLinkEntity,
        nowMillis: Long,
        bluetoothName: String? = null,
        debounceMs: Long = CONNECTION_DEBOUNCE_MS,
    ): Pair<DeviceCompanionLinkEntity, Boolean> {
        val cleanName = bluetoothName?.trim().orEmpty().ifBlank { current.bluetoothName }
        val withinDebounce = current.lastConnectedAt > 0L && (nowMillis - current.lastConnectedAt) < debounceMs
        val shouldIncrement = !current.isConnected && !withinDebounce
        val updated = current.copy(
            bluetoothName = cleanName,
            isConnected = true,
            lastConnectedAt = if (shouldIncrement || current.lastConnectedAt == 0L) nowMillis else current.lastConnectedAt,
            connectionCount = if (shouldIncrement) current.connectionCount + 1 else current.connectionCount,
            lastEventAt = nowMillis,
        )
        return updated to shouldIncrement
    }

    /**
     * Applies a disconnection event, clearing transient `isConnected` and re-arming the
     * low-battery alert for the next listening/wearing session.
     */
    fun applyDisconnectionEvent(
        current: DeviceCompanionLinkEntity,
        nowMillis: Long,
    ): DeviceCompanionLinkEntity {
        return current.copy(
            isConnected = false,
            lastEventAt = nowMillis,
            lowBatteryAlertArmed = true,
        )
    }

    /**
     * Applies an overall battery level update from `BATTERY_LEVEL_CHANGED`.
     * Unknown values (`< 0` or `> 100`) are stored as `null` (never rendered as `--%`).
     */
    fun applyBatteryUpdate(
        current: DeviceCompanionLinkEntity,
        rawBatteryLevel: Int,
        nowMillis: Long,
    ): CompanionBatteryUpdateResult {
        val validLevel = rawBatteryLevel.takeIf { it in 0..100 }
        val triggerAlert = NotificationDecisionLogic.shouldEmitLowBatteryAlert(
            batteryPercent = validLevel,
            alertArmed = current.lowBatteryAlertArmed,
        )
        val nextArmed = NotificationDecisionLogic.nextLowBatteryAlertArmed(
            batteryPercent = validLevel,
            currentlyArmed = current.lowBatteryAlertArmed,
        )
        val updated = current.copy(
            batteryLevel = validLevel,
            batteryUpdatedAt = if (validLevel != null) nowMillis else current.batteryUpdatedAt,
            lastEventAt = nowMillis,
            lowBatteryAlertArmed = nextArmed,
        )
        return CompanionBatteryUpdateResult(
            updated = updated,
            shouldTriggerLowBatteryAlert = triggerAlert,
        )
    }
}

@Dao
interface DeviceCompanionLinkDao {
    @Query("SELECT * FROM device_companion_links ORDER BY connectionCount DESC, lastConnectedAt DESC")
    fun observeAllLinks(): Flow<List<DeviceCompanionLinkEntity>>

    @Query("SELECT * FROM device_companion_links")
    suspend fun getAllLinksOnce(): List<DeviceCompanionLinkEntity>

    @Query("SELECT * FROM device_companion_links WHERE deviceId = :deviceId LIMIT 1")
    suspend fun getByDeviceId(deviceId: Long): DeviceCompanionLinkEntity?

    @Query("SELECT * FROM device_companion_links WHERE UPPER(macAddress) = UPPER(:macAddress) LIMIT 1")
    suspend fun getByMacAddress(macAddress: String): DeviceCompanionLinkEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLink(link: DeviceCompanionLinkEntity)

    @Query("DELETE FROM device_companion_links WHERE deviceId = :deviceId")
    suspend fun deleteByDeviceId(deviceId: Long)

    @Query("DELETE FROM device_companion_links WHERE UPPER(macAddress) = UPPER(:macAddress) AND deviceId != :keepDeviceId")
    suspend fun deleteOtherLinksWithMac(macAddress: String, keepDeviceId: Long)

    @Query("DELETE FROM device_companion_links")
    suspend fun deleteAllLinks()
}
