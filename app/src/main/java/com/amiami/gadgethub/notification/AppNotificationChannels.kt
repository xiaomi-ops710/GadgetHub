package com.amiami.gadgethub.notification

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

/**
 * Centralized Android 8.0+ (API 26+) notification channel registry & permission utilities.
 *
 * Channel importance policy:
 * - `app_updates`: DEFAULT (new release alert)
 * - `return_reminders`: DEFAULT (30 / 7 / 1 day return reminder)
 * - `device_connection`: LOW (silent — opening earbuds case never plays sound or vibrates)
 * - `progress_tasks`: LOW (silent — APK download & ZIP backup/restore progress)
 */
object AppNotificationChannels {
    const val CHANNEL_APP_UPDATES = "app_updates"
    const val CHANNEL_RETURN_REMINDERS = "return_reminders"
    const val CHANNEL_DEVICE_CONNECTION = "device_connection"
    const val CHANNEL_PROGRESS_TASKS = "progress_tasks"

    const val NOTIFICATION_ID_APP_UPDATE = 1001
    const val NOTIFICATION_ID_APK_DOWNLOAD = 2001
    const val NOTIFICATION_ID_ZIP_EXPORT = 2002
    const val NOTIFICATION_ID_ZIP_RESTORE = 2003
    const val NOTIFICATION_ID_RETURN_BASE = 3000
    const val NOTIFICATION_ID_DEVICE_CONNECTION_BASE = 4000
    const val NOTIFICATION_ID_LOW_BATTERY_BASE = 5000

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return

        val appUpdates = NotificationChannel(
            CHANNEL_APP_UPDATES,
            "アプリ更新",
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = "新しいバージョンの公開をお知らせします"
        }

        val returnReminders = NotificationChannel(
            CHANNEL_RETURN_REMINDERS,
            "返却リマインダー",
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = "返却予定日の30日前・7日前・前日にお知らせします"
        }

        val deviceConnection = NotificationChannel(
            CHANNEL_DEVICE_CONNECTION,
            "接続・バッテリー",
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = "紐づけたイヤホン・スマートウォッチの接続状態や電池残量を控えめに表示します"
            setSound(null, null)
            enableVibration(false)
        }

        val progressTasks = NotificationChannel(
            CHANNEL_PROGRESS_TASKS,
            "進行状況（更新・バックアップ）",
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = "更新APKのダウンロードやZIPバックアップ・復元の進行状況を表示します"
            setSound(null, null)
            enableVibration(false)
        }

        manager.createNotificationChannels(
            listOf(appUpdates, returnReminders, deviceConnection, progressTasks),
        )
    }

    fun hasNotificationPermission(context: Context): Boolean {
        val runtimeGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        return runtimeGranted && NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun hasRuntimePostNotificationsPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun openAppNotificationSettings(context: Context) {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
            }
        }.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun openAppDetailsSettings(context: Context) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun deviceConnectionNotificationId(deviceId: Long): Int =
        NOTIFICATION_ID_DEVICE_CONNECTION_BASE + (deviceId.toInt() and 0x3FF)

    fun lowBatteryNotificationId(deviceId: Long): Int =
        NOTIFICATION_ID_LOW_BATTERY_BASE + (deviceId.toInt() and 0x3FF)

    fun returnReminderNotificationId(targetKey: String, daysBefore: Int): Int {
        val hash = (targetKey.hashCode() * 31 + daysBefore) and 0x3FF
        return NOTIFICATION_ID_RETURN_BASE + hash
    }
}
