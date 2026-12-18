package com.example.domain

import java.util.Calendar
import java.util.Locale

/**
 * Pure Gregorian calendar date utilities compatible with Android minSdk 24+ (no java.time required).
 */
object DateHelper {
    const val RAMADAN_START_ISO = "2027-02-08"
    private const val MILLIS_PER_DAY = 86_400_000L

    private val monthNames = arrayOf(
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    )

    fun todayIso(): String {
        val cal = Calendar.getInstance()
        return formatIso(
            year = cal.get(Calendar.YEAR),
            month = cal.get(Calendar.MONTH) + 1,
            day = cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun formatIso(year: Int, month: Int, day: Int): String {
        return String.format(Locale.US, "%04d-%02d-%02d", year, month, day)
    }

    fun parseIso(isoDate: String): Triple<Int, Int, Int>? {
        val parts = isoDate.trim().split("-")
        if (parts.size != 3) return null
        val y = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        val d = parts[2].toIntOrNull() ?: return null
        if (m !in 1..12 || d !in 1..31) return null
        return Triple(y, m, d)
    }

    /**
     * Howard Hinnant's civil-to-days algorithm (days since 1970-01-01).
     */
    fun toEpochDay(isoDate: String): Long {
        val (year, month, day) = parseIso(isoDate) ?: return 0L
        val y = if (month <= 2) year - 1L else year.toLong()
        val era = (if (y >= 0) y else y - 399) / 400
        val yoe = y - era * 400
        val mAdj = month + if (month > 2) -3 else 9
        val doy = (153L * mAdj + 2) / 5 + day - 1
        val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
        return era * 146097 + doe - 719468
    }

    fun fromEpochDay(epochDay: Long): String {
        val z = epochDay + 719468
        val era = (if (z >= 0) z else z - 146096) / 146097
        val doe = z - era * 146097
        val yoe = (doe - doe / 1460 + doe / 36524 - doe / 146096) / 365
        val y = yoe + era * 400
        val doy = doe - (365 * yoe + yoe / 4 - yoe / 100)
        val mp = (5 * doy + 2) / 153
        val d = (doy - (153 * mp + 2) / 5 + 1).toInt()
        val m = (mp + if (mp < 10) 3 else -9).toInt()
        val year = (y + if (m <= 2) 1 else 0).toInt()
        return formatIso(year, m, d)
    }

    fun epochMillisToIso(utcMillis: Long): String {
        val epochDay = Math.floorDiv(utcMillis, MILLIS_PER_DAY)
        return fromEpochDay(epochDay)
    }

    fun isoToEpochMillis(isoDate: String): Long {
        return toEpochDay(isoDate) * MILLIS_PER_DAY
    }

    fun daysBetween(startIso: String, endIso: String): Int {
        return (toEpochDay(endIso) - toEpochDay(startIso)).toInt()
    }

    fun addDays(isoDate: String, days: Int): String {
        return fromEpochDay(toEpochDay(isoDate) + days)
    }

    fun formatDisplayDate(isoDate: String): String {
        val (_, m, d) = parseIso(isoDate) ?: return isoDate
        val (y, _, _) = parseIso(isoDate) ?: return isoDate
        val monthName = monthNames.getOrElse(m - 1) { "" }
        return "$monthName $d, $y"
    }
}
