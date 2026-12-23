package com.amiami.gadgethub.notification

import com.amiami.gadgethub.data.AppVersionComparator
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class ReturnReminderTarget(
    val targetKey: String,
    val label: String,
    val dateIso: String,
    val deviceId: Long? = null,
)

data class ReturnReminderAlert(
    val target: ReturnReminderTarget,
    val daysBefore: Int,
    val dedupeKey: String,
) {
    val title: String
        get() = when (daysBefore) {
            1 -> "明日が返却予定日です"
            7 -> "返却予定日まであと7日です"
            30 -> "返却予定日まであと30日です"
            else -> "返却予定日まであと${daysBefore}日です"
        }

    val body: String
        get() {
            val cleanName = target.label.trim().ifBlank { "返却予定の端末" }
            val formattedDate = target.dateIso.trim().replace("-", "/")
            return "「$cleanName」の返却予定日（$formattedDate）が近づいています。"
        }
}

/**
 * Pure, JVM unit-testable notification decision & formatting logic for v2.2-beta2.
 */
object NotificationDecisionLogic {
    val RETURN_REMINDER_MILESTONES_DAYS = listOf(30, 7, 1)
    const val LOW_BATTERY_THRESHOLD_PERCENT = 20
    const val LOW_BATTERY_REARM_PERCENT = 30

    /**
     * Returns true iff [candidateTag] is strictly newer than [currentVersion]
     * AND has not already been notified as [lastNotifiedVersion].
     */
    fun shouldNotifyAppUpdate(
        candidateTag: String,
        currentVersion: String,
        lastNotifiedVersion: String,
    ): Boolean {
        if (candidateTag.isBlank()) return false
        if (!AppVersionComparator.isNewer(candidateTag, currentVersion)) return false
        if (lastNotifiedVersion.isNotBlank() &&
            AppVersionComparator.compare(candidateTag, lastNotifiedVersion) <= 0
        ) {
            return false
        }
        return true
    }

    /**
     * Parses `YYYY-MM-DD` or `YYYY/MM/DD` into days since Unix epoch (1970-01-01) using
     * Howard Hinnant's civil-date algorithm (API 24+ safe, timezone-independent).
     */
    fun parseIsoDateToEpochDay(raw: String): Long? {
        val cleaned = raw.trim().replace('/', '-')
        val parts = cleaned.split('-')
        if (parts.size != 3) return null
        val year = parts[0].toIntOrNull() ?: return null
        val month = parts[1].toIntOrNull() ?: return null
        val day = parts[2].toIntOrNull() ?: return null
        if (year !in 1970..2200 || month !in 1..12 || day !in 1..31) return null
        // Validate actual calendar date (e.g., reject 2026-02-30)
        val maxDay = when (month) {
            2 -> if (isLeapYear(year)) 29 else 28
            4, 6, 9, 11 -> 30
            else -> 31
        }
        if (day > maxDay) return null
        return civilToEpochDay(year, month, day)
    }

    fun currentLocalEpochDay(nowMillis: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance(TimeZone.getDefault()).apply { timeInMillis = nowMillis }
        return civilToEpochDay(
            year = cal.get(Calendar.YEAR),
            month = cal.get(Calendar.MONTH) + 1,
            day = cal.get(Calendar.DAY_OF_MONTH),
        )
    }

    fun returnMilestoneDedupeKey(targetKey: String, dateIso: String, daysBefore: Int): String =
        "${targetKey.trim()}|${dateIso.trim().replace('/', '-')}|$daysBefore"

    /**
     * Evaluates all return targets and returns ONLY exact 30 / 7 / 1 day milestone alerts
     * that have not yet been sent. Skips blank, invalid, or past dates cleanly.
     */
    fun evaluateReturnMilestones(
        targets: List<ReturnReminderTarget>,
        todayEpochDay: Long,
        alreadyNotifiedKeys: Set<String>,
    ): List<ReturnReminderAlert> {
        val alerts = mutableListOf<ReturnReminderAlert>()
        for (target in targets) {
            val dueEpochDay = parseIsoDateToEpochDay(target.dateIso) ?: continue
            val remainingDays = (dueEpochDay - todayEpochDay).toInt()
            if (remainingDays !in RETURN_REMINDER_MILESTONES_DAYS) continue
            val key = returnMilestoneDedupeKey(target.targetKey, target.dateIso, remainingDays)
            if (key in alreadyNotifiedKeys) continue
            alerts += ReturnReminderAlert(
                target = target,
                daysBefore = remainingDays,
                dedupeKey = key,
            )
        }
        return alerts
    }

    /**
     * Prunes stored milestone keys for [targetKey] when its due date is changed or cleared,
     * so editing a date allows fresh reminders for the new date while keeping other targets intact.
     */
    fun pruneNotifiedReturnKeys(
        existingKeys: Set<String>,
        targetKey: String,
        newDateIso: String,
    ): Set<String> {
        val cleanTarget = targetKey.trim()
        val cleanDate = newDateIso.trim().replace('/', '-')
        val prefix = "$cleanTarget|"
        val keepPrefix = if (cleanDate.isNotBlank()) "$cleanTarget|$cleanDate|" else null
        return existingKeys.filterTo(linkedSetOf()) { entry ->
            !entry.startsWith(prefix) || (keepPrefix != null && entry.startsWith(keepPrefix))
        }
    }

    /**
     * Determines whether a low-battery alert should fire.
     * Fires only when battery is valid (0..100), <= threshold (20%), AND alert is currently armed.
     */
    fun shouldEmitLowBatteryAlert(
        batteryPercent: Int?,
        alertArmed: Boolean,
        thresholdPercent: Int = LOW_BATTERY_THRESHOLD_PERCENT,
    ): Boolean {
        if (!alertArmed) return false
        if (batteryPercent == null || batteryPercent !in 0..100) return false
        return batteryPercent <= thresholdPercent
    }

    /**
     * Computes the next armed state with hysteresis:
     * - Once <= 20% fires, disarms (false) so 20% -> 19% -> 18% never spams.
     * - Re-arms (true) once battery recovers >= 30% (charged).
     */
    fun nextLowBatteryAlertArmed(
        batteryPercent: Int?,
        currentlyArmed: Boolean,
        thresholdPercent: Int = LOW_BATTERY_THRESHOLD_PERCENT,
        rearmPercent: Int = LOW_BATTERY_REARM_PERCENT,
    ): Boolean {
        if (batteryPercent == null || batteryPercent !in 0..100) return currentlyArmed
        return when {
            batteryPercent <= thresholdPercent -> false
            batteryPercent >= rearmPercent -> true
            else -> currentlyArmed
        }
    }

    /**
     * Formats compact status text for linked Bluetooth devices.
     * - Never renders `"--%"` when battery is unknown (`null` or outside `0..100`).
     * - Connected + valid battery → `"接続中 • 80%"`
     * - Connected + unknown battery → `"接続中"`
     * - Disconnected + lastConnectedAt > 0 → `"最終使用：今日"` / `"最終使用：昨日"` / `"最終使用：3日前"` / `"最終使用：MM/dd"`
     * - Disconnected + never connected → `"Bluetooth連携済み"`
     */
    fun formatConnectionStatusPill(
        isConnected: Boolean,
        batteryLevel: Int?,
        lastConnectedAt: Long,
        nowMillis: Long = System.currentTimeMillis(),
    ): String {
        val validBattery = batteryLevel?.takeIf { it in 0..100 }
        if (isConnected) {
            return if (validBattery != null) {
                "接続中 • ${validBattery}%"
            } else {
                "接続中"
            }
        }
        if (lastConnectedAt <= 0L) {
            return "Bluetooth連携済み"
        }
        val todayDay = currentLocalEpochDay(nowMillis)
        val lastDay = currentLocalEpochDay(lastConnectedAt)
        val diffDays = (todayDay - lastDay).coerceAtLeast(0L)
        return when {
            diffDays == 0L -> "最終使用：今日"
            diffDays == 1L -> "最終使用：昨日"
            diffDays in 2L..6L -> "最終使用：${diffDays}日前"
            else -> {
                val fmt = SimpleDateFormat("M/d", Locale.JAPAN).apply {
                    timeZone = TimeZone.getDefault()
                }
                "最終使用：${fmt.format(Date(lastConnectedAt))}"
            }
        }
    }

    /**
     * Formats the notification content text for a connected earphone/watch.
     * Always clean and omits unknown battery (never shows `--%`).
     */
    fun formatConnectionNotificationBody(batteryLevel: Int?): String {
        val validBattery = batteryLevel?.takeIf { it in 0..100 }
        return if (validBattery != null) {
            "接続中 • バッテリー ${validBattery}%"
        } else {
            "接続中"
        }
    }

    private fun isLeapYear(year: Int): Boolean =
        (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)

    private fun civilToEpochDay(year: Int, month: Int, day: Int): Long {
        val y = year - if (month <= 2) 1 else 0
        val era = (if (y >= 0) y else y - 399) / 400
        val yoe = y - era * 400
        val doy = (153 * (month + if (month > 2) -3 else 9) + 2) / 5 + day - 1
        val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
        return era * 146097L + doe - 719468L
    }
}
