package com.amiami.gadgethub.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.ceil

object DateUtils {
    private const val ISO_PATTERN = "yyyy-MM-dd"

    fun daysUntilIsoDate(isoDate: String): Long? {
        val targetMillis = parseIsoToLocalMidnight(isoDate) ?: return null
        val todayCal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val diffMillis = targetMillis - todayCal.timeInMillis
        return ceil(diffMillis.toDouble() / 86_400_000.0).toLong()
    }

    fun isoDateToUtcMillis(isoDate: String): Long? {
        return try {
            val sdf = SimpleDateFormat(ISO_PATTERN, Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
                isLenient = false
            }
            sdf.parse(isoDate)?.time
        } catch (_: Exception) {
            null
        }
    }

    fun utcMillisToIsoDate(utcMillis: Long): String {
        val sdf = SimpleDateFormat(ISO_PATTERN, Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return sdf.format(Date(utcMillis))
    }

    fun formatJapaneseDate(isoDate: String): String {
        val parts = isoDate.split("-")
        if (parts.size != 3) return isoDate
        val y = parts[0].toIntOrNull() ?: return isoDate
        val m = parts[1].toIntOrNull() ?: return isoDate
        val d = parts[2].toIntOrNull() ?: return isoDate
        return "${y}年${m}月${d}日"
    }

    private fun parseIsoToLocalMidnight(isoDate: String): Long? {
        val parts = isoDate.split("-")
        if (parts.size != 3) return null
        val year = parts[0].toIntOrNull() ?: return null
        val month = parts[1].toIntOrNull() ?: return null
        val day = parts[2].toIntOrNull() ?: return null
        return Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
}
