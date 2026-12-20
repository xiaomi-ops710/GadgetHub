package com.amiami.gadgethub.util

import com.amiami.gadgethub.data.DeviceEntity
import com.amiami.gadgethub.data.DeviceOwnershipStatus
import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

data class EffectiveCostSummary(
    val purchasePriceYen: Int,
    val resalePriceYen: Int,
    val netTotalYen: Int,
    val usageMonths: Int,
    val isMonthsEstimated: Boolean,
    val monthlyCostYen: Int,
)

object EffectiveCostCalculator {
    private val manRegex = Regex("(\\d+(?:\\.\\d+)?)\\s*万")
    private val digitsRegex = Regex("(\\d+)")
    private val dateYmdRegex = Regex("(\\d{4})[-/年.](\\d{1,2})(?:[-/月.](\\d{1,2}))?")

    private fun normalizeDigits(raw: String): String {
        val sb = StringBuilder(raw.length)
        for (ch in raw) {
            when {
                ch in '０'..'９' -> sb.append(('0'.code + (ch.code - '０'.code)).toChar())
                ch == '．' -> sb.append('.')
                ch == '，' -> sb.append(',')
                ch == '－' || ch == 'ー' -> sb.append('-')
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    /**
     * Parses optional yen amounts such as "124800", "124,800円", "¥59,800", or "12.5万円".
     * Returns null when blank, negative, or unparseable.
     */
    fun parseOptionalYen(raw: String): Int? {
        val cleaned = normalizeDigits(raw).trim()
        if (cleaned.isEmpty()) return null
        if (cleaned.startsWith("-")) return null

        val compact = cleaned
            .replace(",", "")
            .replace("¥", "")
            .replace("￥", "")
            .replace("円", "")
            .replace("約", "")
            .replace("目安", "")
            .replace("前後", "")
            .trim()
        if (compact.isEmpty()) return null

        val manMatch = manRegex.find(compact)
        if (manMatch != null) {
            val value = manMatch.groupValues[1].toDoubleOrNull() ?: return null
            val yen = (value * 10_000.0).roundToInt()
            return yen.takeIf { it in 0..100_000_000 }
        }

        val digitMatch = digitsRegex.find(compact) ?: return null
        val yen = digitMatch.groupValues[1].toIntOrNull() ?: return null
        return yen.takeIf { it in 0..100_000_000 }
    }

    /**
     * Parses optional usage months override (>= 1). Returns null when blank or invalid.
     */
    fun parseOptionalMonths(raw: String): Int? {
        val cleaned = normalizeDigits(raw)
            .replace("か月", "")
            .replace("ヶ月", "")
            .replace("カ月", "")
            .replace("月", "")
            .trim()
        if (cleaned.isEmpty()) return null
        val parsed = cleaned.toIntOrNull() ?: return null
        return parsed.takeIf { it in 1..600 }
    }

    /**
     * Estimates usage months (>= 1) from purchaseDate ("YYYY-MM" or "YYYY-MM-DD")
     * up to endDate (if valid, e.g., disposalDate for past devices) or nowMillis.
     * Returns null if purchaseDate is blank, invalid, or in the future.
     */
    fun estimateMonthsFromPurchaseDate(
        purchaseDate: String,
        endDate: String = "",
        nowMillis: Long = System.currentTimeMillis(),
    ): Int? {
        val start = parseYearMonthDay(purchaseDate) ?: return null
        val end = parseYearMonthDay(endDate) ?: millisToYearMonthDay(nowMillis)

        val monthDelta = (end.year - start.year) * 12 + (end.month - start.month)
        if (monthDelta < 0) return null
        if (monthDelta == 0 && start.day != null && end.day != null && end.day < start.day) {
            return null
        }
        val adjusted = if (start.day != null && end.day != null && end.day < start.day) {
            monthDelta - 1
        } else {
            monthDelta
        }
        return max(1, adjusted)
    }

    /**
     * Computes effective total and monthly cost ONLY when purchasePriceYen > 0
     * and usage months (manual override or estimated from purchaseDate) >= 1.
     */
    fun calculate(
        device: DeviceEntity,
        nowMillis: Long = System.currentTimeMillis(),
    ): EffectiveCostSummary? {
        val purchase = device.purchasePriceYen?.takeIf { it > 0 } ?: return null
        val manualMonths = device.usageMonthsManual?.takeIf { it >= 1 }
        val endDate = if (device.statusEnum == DeviceOwnershipStatus.PAST) {
            device.disposalDate
        } else {
            ""
        }
        val estimatedMonths = if (manualMonths == null) {
            estimateMonthsFromPurchaseDate(
                purchaseDate = device.purchaseDate,
                endDate = endDate,
                nowMillis = nowMillis,
            )
        } else {
            null
        }
        val resolvedMonths = manualMonths ?: estimatedMonths ?: return null

        val resale = (
            device.resalePriceYen
                ?: if (device.statusEnum == DeviceOwnershipStatus.PAST) {
                    parseOptionalYen(device.salePriceMemo)
                } else {
                    null
                }
            )?.coerceAtLeast(0) ?: 0

        val netTotal = purchase - resale
        val monthly = (netTotal.toDouble() / resolvedMonths.toDouble()).roundToInt()

        return EffectiveCostSummary(
            purchasePriceYen = purchase,
            resalePriceYen = resale,
            netTotalYen = netTotal,
            usageMonths = resolvedMonths,
            isMonthsEstimated = manualMonths == null,
            monthlyCostYen = monthly,
        )
    }

    fun formatYen(amount: Int): String {
        val formatter = NumberFormat.getNumberInstance(Locale.US)
        val formattedAbs = formatter.format(abs(amount))
        return if (amount < 0) "-¥$formattedAbs" else "¥$formattedAbs"
    }

    private data class YearMonthDay(
        val year: Int,
        val month: Int,
        val day: Int?,
    )

    private fun parseYearMonthDay(raw: String): YearMonthDay? {
        val cleaned = normalizeDigits(raw).trim()
        if (cleaned.isEmpty()) return null
        val match = dateYmdRegex.find(cleaned) ?: return null
        val year = match.groupValues[1].toIntOrNull()?.takeIf { it in 1990..2100 } ?: return null
        val month = match.groupValues[2].toIntOrNull()?.takeIf { it in 1..12 } ?: return null
        val day = match.groupValues.getOrNull(3)
            ?.takeIf { it.isNotBlank() }
            ?.toIntOrNull()
            ?.takeIf { it in 1..31 }
        return YearMonthDay(year = year, month = month, day = day)
    }

    private fun millisToYearMonthDay(millis: Long): YearMonthDay {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        return YearMonthDay(
            year = cal.get(Calendar.YEAR),
            month = cal.get(Calendar.MONTH) + 1,
            day = cal.get(Calendar.DAY_OF_MONTH),
        )
    }
}
