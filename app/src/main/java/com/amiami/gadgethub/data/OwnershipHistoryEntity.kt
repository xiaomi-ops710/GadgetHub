package com.amiami.gadgethub.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.Calendar
import kotlin.math.max
import kotlin.math.roundToInt

enum class HistoryEventType(val label: String) {
    MAIN("メイン"),
    SUB("サブ"),
    PURCHASE("購入"),
    RETURNED("返却"),
    SOLD("売却"),
    TRADE_IN("下取り"),
    BROKEN("故障"),
    OTHER("その他");

    companion object {
        fun fromRaw(raw: String?): HistoryEventType {
            val trimmed = raw?.trim().orEmpty()
            return entries.firstOrNull {
                it.name.equals(trimmed, ignoreCase = true) || it.label == trimmed
            } ?: MAIN
        }
    }
}

@Entity(tableName = "ownership_history")
data class OwnershipHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val linkedDeviceId: Long? = null,
    val deviceName: String,
    val startDate: String = "",
    val endDate: String = "",
    val isCurrent: Boolean = false,
    val eventType: String = HistoryEventType.MAIN.name,
    val memo: String = "",
    val colorHex: Long = 0xFF3A6EA5L,
    val category: String = DeviceCategory.SMARTPHONE.name,
    val updatedAt: Long = System.currentTimeMillis(),
) {
    val eventTypeEnum: HistoryEventType
        get() = HistoryEventType.fromRaw(eventType)

    val categoryEnum: DeviceCategory
        get() = DeviceCategory.fromName(category)
}

object OwnershipHistoryFormatter {
    private val ymRegex = Regex("(\\d{4})[-/年.](\\d{1,2})")
    private val yearOnlyRegex = Regex("^(\\d{4})$")

    data class YearMonth(val year: Int, val month: Int)

    fun parseYearMonth(raw: String): YearMonth? {
        val cleaned = normalizeDigits(raw).trim()
        if (cleaned.isEmpty()) return null
        val ym = ymRegex.find(cleaned)
        if (ym != null) {
            val year = ym.groupValues[1].toIntOrNull()?.takeIf { it in 1990..2100 } ?: return null
            val month = ym.groupValues[2].toIntOrNull()?.takeIf { it in 1..12 } ?: return null
            return YearMonth(year, month)
        }
        val yearOnly = yearOnlyRegex.find(cleaned)
        if (yearOnly != null) {
            val year = yearOnly.groupValues[1].toIntOrNull()?.takeIf { it in 1990..2100 } ?: return null
            return YearMonth(year, 1)
        }
        return null
    }

    fun sortKey(entry: OwnershipHistoryEntity): String {
        val primary = parseYearMonth(entry.startDate) ?: parseYearMonth(entry.endDate)
        return if (primary != null) {
            "%04d-%02d".format(primary.year, primary.month)
        } else {
            "0000-00"
        }
    }

    fun formatAxisParts(entry: OwnershipHistoryEntity): Pair<String, String> {
        val ym = parseYearMonth(entry.startDate) ?: parseYearMonth(entry.endDate)
        return if (ym != null) {
            "%04d".format(ym.year) to "%02d月".format(ym.month)
        } else {
            "—" to ""
        }
    }

    fun durationMonths(
        entry: OwnershipHistoryEntity,
        nowMillis: Long = System.currentTimeMillis(),
    ): Int? {
        val start = parseYearMonth(entry.startDate) ?: return null
        val end = parseYearMonth(entry.endDate) ?: if (entry.isCurrent) {
            val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
            YearMonth(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1)
        } else {
            return null
        }
        val delta = (end.year - start.year) * 12 + (end.month - start.month)
        if (delta < 0) return null
        return max(1, delta)
    }

    fun computeAverageMonths(
        entries: List<OwnershipHistoryEntity>,
        nowMillis: Long = System.currentTimeMillis(),
    ): Int? {
        val durations = entries.mapNotNull { durationMonths(it, nowMillis) }
        if (durations.isEmpty()) return null
        return durations.average().roundToInt().coerceAtLeast(1)
    }

    fun formatDurationJapanese(months: Int): String {
        val safe = months.coerceAtLeast(1)
        val years = safe / 12
        val remMonths = safe % 12
        return when {
            years > 0 && remMonths > 0 -> "約${years}年${remMonths}か月"
            years > 0 -> "約${years}年"
            else -> "約${remMonths}か月"
        }
    }

    fun formatPeriodLine(
        entry: OwnershipHistoryEntity,
        nowMillis: Long = System.currentTimeMillis(),
    ): String {
        val startYm = parseYearMonth(entry.startDate)
        val endYm = parseYearMonth(entry.endDate)
        val startText = startYm?.let { "%04d/%02d".format(it.year, it.month) } ?: ""
        val endText = when {
            endYm != null -> "%04d/%02d".format(endYm.year, endYm.month)
            entry.isCurrent -> "現在"
            else -> ""
        }
        val range = when {
            startText.isNotEmpty() && endText.isNotEmpty() -> "$startText 〜 $endText"
            startText.isNotEmpty() -> "$startText〜"
            endText.isNotEmpty() && endText != "現在" -> "〜 $endText"
            entry.isCurrent -> "現在使用中"
            else -> ""
        }
        val months = durationMonths(entry, nowMillis)
        return when {
            range.isNotEmpty() && months != null -> "$range ・ ${formatDurationJapanese(months)}"
            range.isNotEmpty() -> range
            else -> ""
        }
    }

    fun fromDevice(device: DeviceEntity): OwnershipHistoryEntity {
        val isCurrent = device.statusEnum == DeviceOwnershipStatus.OWNED
        val eventType = when {
            !isCurrent -> when (device.disposalMethodEnum) {
                DisposalMethod.SOLD -> HistoryEventType.SOLD
                DisposalMethod.RETURNED -> HistoryEventType.RETURNED
                DisposalMethod.TRADE_IN -> HistoryEventType.TRADE_IN
                DisposalMethod.OTHER -> HistoryEventType.OTHER
                null -> HistoryEventType.SOLD
            }
            device.role.contains("サブ") -> HistoryEventType.SUB
            else -> HistoryEventType.MAIN
        }
        val start = device.purchaseDate.trim()
        val end = when {
            !isCurrent -> device.disposalDate.trim()
            device.returnDueDate.isNotBlank() -> device.returnDueDate.trim()
            else -> ""
        }
        val memo = buildList {
            if (device.role.isNotBlank()) add(device.role.trim())
            if (!isCurrent && device.salePriceMemo.isNotBlank()) add(device.salePriceMemo.trim())
            if (device.freeMemo.isNotBlank()) add(device.freeMemo.trim())
        }.firstOrNull().orEmpty()

        return OwnershipHistoryEntity(
            linkedDeviceId = device.id.takeIf { it > 0L },
            deviceName = device.name.trim(),
            startDate = start,
            endDate = end,
            isCurrent = isCurrent,
            eventType = eventType.name,
            memo = memo.take(80),
            colorHex = device.colorHex,
            category = device.category,
        )
    }

    private fun normalizeDigits(raw: String): String {
        val sb = StringBuilder(raw.length)
        for (ch in raw) {
            when {
                ch in '０'..'９' -> sb.append(('0'.code + (ch.code - '０'.code)).toChar())
                ch == '／' -> sb.append('/')
                ch == '－' || ch == 'ー' -> sb.append('-')
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }
}
