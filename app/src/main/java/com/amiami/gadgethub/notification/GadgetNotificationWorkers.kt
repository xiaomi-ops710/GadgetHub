package com.amiami.gadgethub.notification

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.amiami.gadgethub.BuildConfig
import com.amiami.gadgethub.R
import com.amiami.gadgethub.data.AppPreferencesRepository
import com.amiami.gadgethub.data.AppUpdateFetchResult
import com.amiami.gadgethub.data.AppUpdateService
import com.amiami.gadgethub.data.GadgetDatabase
import com.amiami.gadgethub.util.AppDeepLinkDestination
import com.amiami.gadgethub.util.AppDeepLinks
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

/**
 * Periodic WorkManager worker checking GitHub Releases according to the user's selected
 * Update Channel (`正式版` / `ベータ版`) and posting a deduplicated local notification
 * when a newer version is available.
 */
class AppUpdateCheckWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    @SuppressLint("MissingPermission")
    override suspend fun doWork(): Result {
        val prefs = AppPreferencesRepository(applicationContext)
        val settings = prefs.settingsFlow.first()
        if (!settings.effectiveNotifyAppUpdates) return Result.success()
        if (!AppNotificationChannels.hasNotificationPermission(applicationContext)) return Result.success()

        AppNotificationChannels.ensureChannels(applicationContext)

        val fetchResult = AppUpdateService.fetchLatestRelease(
            includeBeta = settings.receiveBetaUpdates,
        )
        val release = when (fetchResult) {
            is AppUpdateFetchResult.Success -> fetchResult.release
            is AppUpdateFetchResult.Failure -> return Result.retry()
        }

        val shouldNotify = NotificationDecisionLogic.shouldNotifyAppUpdate(
            candidateTag = release.tagName,
            currentVersion = BuildConfig.VERSION_NAME,
            lastNotifiedVersion = settings.lastNotifiedUpdateVersion,
        )
        if (!shouldNotify) return Result.success()

        val betaSuffix = if (release.isPrerelease) "（Beta）" else ""
        val title = "ガジェットハブ ${release.displayVersion}$betaSuffix が公開されました"
        val body = if (release.isPrerelease) {
            "新しいベータ版アップデートが利用可能です。タップして更新を確認できます。"
        } else {
            "新しい正式版アップデートが利用可能です。タップして更新を確認できます。"
        }

        val pendingIntent = ProgressNotificationHelper.buildOpenUpdatePendingIntent(applicationContext)
        val notification = NotificationCompat.Builder(
            applicationContext,
            AppNotificationChannels.CHANNEL_APP_UPDATES,
        )
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        runCatching {
            NotificationManagerCompat.from(applicationContext).notify(
                AppNotificationChannels.NOTIFICATION_ID_APP_UPDATE,
                notification,
            )
            prefs.setLastNotifiedUpdateVersion(release.tagName)
        }
        return Result.success()
    }
}

/**
 * Daily WorkManager worker inspecting both the global return target (`returnTargetDateIso`)
 * and individual devices' `returnDueDate`, firing exact 30 / 7 / 1 day milestone alerts
 * without duplicates.
 */
class ReturnReminderWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    @SuppressLint("MissingPermission")
    override suspend fun doWork(): Result {
        val prefs = AppPreferencesRepository(applicationContext)
        val settings = prefs.settingsFlow.first()
        if (!settings.effectiveNotifyReturnReminders) return Result.success()
        if (!AppNotificationChannels.hasNotificationPermission(applicationContext)) return Result.success()

        AppNotificationChannels.ensureChannels(applicationContext)

        val targets = mutableListOf<ReturnReminderTarget>()
        if (settings.returnTargetDateIso.isNotBlank()) {
            targets += ReturnReminderTarget(
                targetKey = GLOBAL_RETURN_TARGET_KEY,
                label = settings.returnTargetLabel
                    .replace("返却目標", "")
                    .trim()
                    .ifBlank { "返却予定の端末" },
                dateIso = settings.returnTargetDateIso,
                deviceId = null,
            )
        }

        val devices = GadgetDatabase.getInstance(applicationContext).deviceDao().getAllDevicesOnce()
        devices.forEach { device ->
            if (!device.isArchived && device.returnDueDate.isNotBlank()) {
                targets += ReturnReminderTarget(
                    targetKey = deviceReturnTargetKey(device.id),
                    label = device.name,
                    dateIso = device.returnDueDate,
                    deviceId = device.id,
                )
            }
        }

        if (targets.isEmpty()) return Result.success()

        val todayEpochDay = NotificationDecisionLogic.currentLocalEpochDay()
        val alerts = NotificationDecisionLogic.evaluateReturnMilestones(
            targets = targets,
            todayEpochDay = todayEpochDay,
            alreadyNotifiedKeys = settings.notifiedReturnMilestones,
        )
        if (alerts.isEmpty()) return Result.success()

        val updatedNotifiedKeys = settings.notifiedReturnMilestones.toMutableSet()
        val manager = NotificationManagerCompat.from(applicationContext)

        alerts.forEach { alert ->
            val destination = if (alert.target.deviceId != null) {
                AppDeepLinkDestination.DeviceDetail(alert.target.deviceId)
            } else {
                AppDeepLinkDestination.Home
            }
            val intent = AppDeepLinks.createIntent(applicationContext, destination)
            val notifId = AppNotificationChannels.returnReminderNotificationId(
                targetKey = alert.target.targetKey,
                daysBefore = alert.daysBefore,
            )
            val pendingIntent = PendingIntent.getActivity(
                applicationContext,
                notifId,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            val notification = NotificationCompat.Builder(
                applicationContext,
                AppNotificationChannels.CHANNEL_RETURN_REMINDERS,
            )
                .setSmallIcon(R.drawable.ic_widget_event)
                .setContentTitle(alert.title)
                .setContentText(alert.body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(alert.body))
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .build()

            runCatching {
                manager.notify(notifId, notification)
                updatedNotifiedKeys += alert.dedupeKey
            }
        }

        prefs.saveNotifiedReturnMilestones(updatedNotifiedKeys)
        return Result.success()
    }

    companion object {
        const val GLOBAL_RETURN_TARGET_KEY = "global_return"
        fun deviceReturnTargetKey(deviceId: Long): String = "device_$deviceId"
    }
}

/**
 * Schedules or cancels GadgetHub's periodic WorkManager tasks cleanly based on settings.
 */
object GadgetWorkScheduler {
    const val WORK_APP_UPDATE_CHECK = "gadgethub_periodic_app_update_check"
    const val WORK_RETURN_REMINDER = "gadgethub_periodic_return_reminder"

    fun syncAppUpdateWork(context: Context, enabled: Boolean) {
        val workManager = runCatching { WorkManager.getInstance(context) }.getOrNull() ?: return
        if (!enabled) {
            workManager.cancelUniqueWork(WORK_APP_UPDATE_CHECK)
            return
        }
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = PeriodicWorkRequestBuilder<AppUpdateCheckWorker>(
            12L,
            TimeUnit.HOURS,
        )
            .setConstraints(constraints)
            .build()
        workManager.enqueueUniquePeriodicWork(
            WORK_APP_UPDATE_CHECK,
            ExistingPeriodicWorkPolicy.KEEP,
            request,
        )
    }

    fun syncReturnReminderWork(context: Context, enabled: Boolean) {
        val workManager = runCatching { WorkManager.getInstance(context) }.getOrNull() ?: return
        if (!enabled) {
            workManager.cancelUniqueWork(WORK_RETURN_REMINDER)
            return
        }
        val request = PeriodicWorkRequestBuilder<ReturnReminderWorker>(
            24L,
            TimeUnit.HOURS,
        ).build()
        workManager.enqueueUniquePeriodicWork(
            WORK_RETURN_REMINDER,
            ExistingPeriodicWorkPolicy.KEEP,
            request,
        )
    }
}
