package com.example.domain

import android.icu.util.IslamicCalendar
import android.icu.util.TimeZone
import android.os.Build
import java.time.LocalDate
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField
import java.util.Locale

/**
 * Official Umm al-Qura Hijri calendar helper with optional live Aladhan API cache override.
 * Compatible with Android API 24+ and pure JVM unit tests.
 */
object HijriCalendarHelper {

    private val hijriMonths = arrayOf(
        "Muharram",
        "Safar",
        "Rabi al-Awwal",
        "Rabi al-Thani",
        "Jumada al-Ula",
        "Jumada al-Akhirah",
        "Rajab",
        "Sha'ban",
        "Ramadan",
        "Shawwal",
        "Dhu al-Qi'dah",
        "Dhu al-Hijjah"
    )

    data class HijriDate(
        val year: Int,
        val month: Int,
        val day: Int
    ) {
        val monthName: String
            get() = hijriMonths.getOrElse(month - 1) { "" }

        fun formatted(): String = "$day $monthName $year AH"
    }

    data class SyncedHijriCache(
        val gregorianIso: String,
        val hijriDate: HijriDate,
        val source: String = "Umm al-Qura (Synced)",
        val syncedAtMillis: Long = 0L
    )

    /**
     * Converts an ISO Gregorian date ("YYYY-MM-DD") into the official Umm al-Qura HijriDate.
     * Prefers an exact live-synced Aladhan UAQ cache entry when available for [gregorianIso],
     * then falls back to Android ICU ISLAMIC_UMALQURA (API 24+), then java.time HijrahDate
     * (Umm al-Qura on API 26+ / JVM tests), and finally tabular civil arithmetic.
     */
    fun toHijri(
        gregorianIso: String,
        syncedCache: SyncedHijriCache? = null
    ): HijriDate {
        if (syncedCache != null && syncedCache.gregorianIso == gregorianIso) {
            return syncedCache.hijriDate
        }

        val (gy, gm, gd) = DateHelper.parseIso(gregorianIso) ?: return HijriDate(1448, 1, 1)

        // 1. Official Umm al-Qura via Android ICU (API 24+ devices)
        computeViaAndroidIcu(gy, gm, gd)?.let { return it }

        // 2. Official Umm al-Qura via java.time.chrono.HijrahDate (API 26+ & JVM unit tests)
        computeViaJavaTime(gy, gm, gd)?.let { return it }

        // 3. Last-resort fallback (tabular arithmetic)
        return computeTabularFallback(gy, gm, gd)
    }

    /**
     * Returns true when the displayed date comes directly from a live Aladhan UAQ sync
     * matching [gregorianIso].
     */
    fun isLiveSyncedForDate(gregorianIso: String, syncedCache: SyncedHijriCache?): Boolean {
        return syncedCache != null && syncedCache.gregorianIso == gregorianIso
    }

    /**
     * Converts "YYYY-MM-DD" to "DD-MM-YYYY" as required by Aladhan's /v1/gToH/{date} endpoint.
     */
    fun toAladhanDateParam(gregorianIso: String): String {
        val (gy, gm, gd) = DateHelper.parseIso(gregorianIso) ?: return gregorianIso
        return String.format(Locale.US, "%02d-%02d-%04d", gd, gm, gy)
    }

    /**
     * Days remaining until Ramadan starts ([ramadanStartIso], defaulting to Umm al-Qura 1 Ramadan 1448 AH = 2027-02-08).
     */
    fun daysUntilRamadan(
        gregorianIso: String,
        ramadanStartIso: String = DateHelper.RAMADAN_START_ISO
    ): Int {
        return DateHelper.daysBetween(gregorianIso, ramadanStartIso).coerceAtLeast(0)
    }

    private fun computeViaAndroidIcu(gy: Int, gm: Int, gd: Int): HijriDate? {
        return try {
            val gregorian = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"))
            gregorian.clear()
            gregorian.set(gy, gm - 1, gd, 12, 0, 0)
            val cal = IslamicCalendar(TimeZone.getTimeZone("UTC"))
            cal.calculationType = IslamicCalendar.CalculationType.ISLAMIC_UMALQURA
            cal.timeInMillis = gregorian.timeInMillis
            val hy = cal.get(IslamicCalendar.YEAR)
            val hm = cal.get(IslamicCalendar.MONTH) + 1
            val hd = cal.get(IslamicCalendar.DAY_OF_MONTH)
            if (hy in 1300..1600 && hm in 1..12 && hd in 1..30) {
                HijriDate(year = hy, month = hm, day = hd)
            } else {
                null
            }
        } catch (_: Throwable) {
            null
        }
    }

    private fun computeViaJavaTime(gy: Int, gm: Int, gd: Int): HijriDate? {
        return try {
            // Avoid referencing java.time directly on API < 26 Android runtime
            val sdk = try {
                Build.VERSION.SDK_INT
            } catch (_: Throwable) {
                0
            }
            if (sdk in 1 until Build.VERSION_CODES.O) return null

            val localDate = LocalDate.of(gy, gm, gd)
            val hijrah = HijrahDate.from(localDate)
            HijriDate(
                year = hijrah.get(ChronoField.YEAR),
                month = hijrah.get(ChronoField.MONTH_OF_YEAR),
                day = hijrah.get(ChronoField.DAY_OF_MONTH)
            )
        } catch (_: Throwable) {
            null
        }
    }

    private fun computeTabularFallback(gy: Int, gm: Int, gd: Int): HijriDate {
        val a = (14 - gm) / 12
        val y = gy + 4800 - a
        val m = gm + 12 * a - 3
        val jdn = gd + (153 * m + 2) / 5 + 365 * y + y / 4 - y / 100 + y / 400 - 32045

        val l0 = jdn - 1948440 + 10632
        val n = (l0 - 1) / 10631
        val l1 = l0 - 10631 * n + 354
        val j = ((10985 - l1) / 5316) * ((50 * l1) / 17719) + (l1 / 5670) * ((43 * l1) / 15238)
        val l2 = l1 - ((30 - j) / 15) * ((17719 * j) / 50) - (j / 16) * ((15238 * j) / 43) + 29
        val hm = (24 * l2) / 709
        val hd = l2 - (709 * hm) / 24
        val hy = 30 * n + j - 30

        return HijriDate(
            year = hy,
            month = hm.coerceIn(1, 12),
            day = hd.coerceIn(1, 30)
        )
    }
}
