package com.amiami.gadgethub.notification

import android.annotation.SuppressLint
import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.FileProvider
import com.amiami.gadgethub.R
import com.amiami.gadgethub.util.AppDeepLinkDestination
import com.amiami.gadgethub.util.AppDeepLinks
import java.io.File

/**
 * Shared progress notification helper for APK downloads and full ZIP backup / restore.
 *
 * - On Android 16 (API 36+) when `NotificationManagerCompat.canPostPromotedNotifications()` is true,
 *   uses `Notification.ProgressStyle` + `setRequestPromotedOngoing(true)` + `setShortCriticalText(...)`
 *   to surface as a Live Update status chip & progress card.
 * - On Android 7.0–15 (API 24–35) or when promoted notifications are unavailable,
 *   falls back cleanly to `NotificationCompat.Builder.setProgress(...)`.
 */
object ProgressNotificationHelper {
    enum class TaskKind(val notificationId: Int) {
        APK_DOWNLOAD(AppNotificationChannels.NOTIFICATION_ID_APK_DOWNLOAD),
        ZIP_EXPORT(AppNotificationChannels.NOTIFICATION_ID_ZIP_EXPORT),
        ZIP_RESTORE(AppNotificationChannels.NOTIFICATION_ID_ZIP_RESTORE),
    }

    @SuppressLint("MissingPermission")
    fun postProgress(
        context: Context,
        kind: TaskKind,
        title: String,
        contentText: String,
        percent: Int?,
        shortChipLabel: String? = null,
    ) {
        if (!AppNotificationChannels.hasNotificationPermission(context)) return
        AppNotificationChannels.ensureChannels(context)

        val clampedPercent = percent?.coerceIn(0, 100)
        val manager = NotificationManagerCompat.from(context)

        val notification: Notification = if (Build.VERSION.SDK_INT >= 36 && manager.canPostPromotedNotifications()) {
            buildAndroid16LiveUpdateNotification(
                context = context,
                title = title,
                contentText = contentText,
                percent = clampedPercent,
                shortChipLabel = shortChipLabel,
            )
        } else {
            buildCompatProgressNotification(
                context = context,
                title = title,
                contentText = contentText,
                percent = clampedPercent,
            )
        }

        runCatching { manager.notify(kind.notificationId, notification) }
    }

    @SuppressLint("MissingPermission")
    fun postSuccess(
        context: Context,
        kind: TaskKind,
        title: String,
        contentText: String,
        contentIntent: PendingIntent? = null,
    ) {
        if (!AppNotificationChannels.hasNotificationPermission(context)) return
        AppNotificationChannels.ensureChannels(context)

        val builder = NotificationCompat.Builder(context, AppNotificationChannels.CHANNEL_PROGRESS_TASKS)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle(title)
            .setContentText(contentText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(contentText))
            .setOngoing(false)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
        if (contentIntent != null) {
            builder.setContentIntent(contentIntent)
        }
        runCatching {
            NotificationManagerCompat.from(context).notify(kind.notificationId, builder.build())
        }
    }

    @SuppressLint("MissingPermission")
    fun postFailure(
        context: Context,
        kind: TaskKind,
        title: String,
        errorText: String,
    ) {
        if (!AppNotificationChannels.hasNotificationPermission(context)) return
        AppNotificationChannels.ensureChannels(context)

        val builder = NotificationCompat.Builder(context, AppNotificationChannels.CHANNEL_PROGRESS_TASKS)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle(title)
            .setContentText(errorText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(errorText))
            .setOngoing(false)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
        runCatching {
            NotificationManagerCompat.from(context).notify(kind.notificationId, builder.build())
        }
    }

    fun cancel(context: Context, kind: TaskKind) {
        runCatching {
            NotificationManagerCompat.from(context).cancel(kind.notificationId)
        }
    }

    fun buildApkInstallPendingIntent(context: Context, apkFile: File): PendingIntent? {
        if (!apkFile.exists() || apkFile.length() <= 0L) return null
        return runCatching {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile,
            )
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            PendingIntent.getActivity(
                context,
                AppNotificationChannels.NOTIFICATION_ID_APK_DOWNLOAD,
                installIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }.getOrNull()
    }

    fun buildOpenUpdatePendingIntent(context: Context): PendingIntent {
        val intent = AppDeepLinks.createIntent(context, AppDeepLinkDestination.UpdateCheck)
        return PendingIntent.getActivity(
            context,
            AppNotificationChannels.NOTIFICATION_ID_APP_UPDATE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun buildCompatProgressNotification(
        context: Context,
        title: String,
        contentText: String,
        percent: Int?,
    ): Notification {
        return NotificationCompat.Builder(context, AppNotificationChannels.CHANNEL_PROGRESS_TASKS)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle(title)
            .setContentText(contentText)
            .setOnlyAlertOnce(true)
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setProgress(100, percent ?: 0, percent == null)
            .build()
    }

    @androidx.annotation.RequiresApi(36)
    private fun buildAndroid16LiveUpdateNotification(
        context: Context,
        title: String,
        contentText: String,
        percent: Int?,
        shortChipLabel: String?,
    ): Notification {
        val progressStyle = Notification.ProgressStyle().apply {
            setStyledByProgress(true)
            if (percent != null) {
                setProgressSegments(listOf(Notification.ProgressStyle.Segment(100)))
                setProgress(percent)
            } else {
                setProgressIndeterminate(true)
            }
        }
        val chipText = shortChipLabel ?: if (percent != null) "${percent}%" else "処理中"
        return Notification.Builder(context, AppNotificationChannels.CHANNEL_PROGRESS_TASKS)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle(title)
            .setContentText(contentText)
            .setStyle(progressStyle)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setRequestPromotedOngoing(true)
            .setShortCriticalText(chipText)
            .build()
    }
}
