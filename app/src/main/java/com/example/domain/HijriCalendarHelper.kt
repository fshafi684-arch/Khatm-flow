package com.example.domain

/**
 * Pure Gregorian-to-Hijri (Tabular/Kuwaiti civil) calendar converter with moon-sighting offset
 * (-1, 0, +1 days), compatible with Android API 24+.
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

    /**
     * Converts an ISO Gregorian date ("YYYY-MM-DD") plus moon-sighting offset (-1..+1)
     * into a HijriDate.
     */
    fun toHijri(gregorianIso: String, offsetDays: Int = 0): HijriDate {
        val adjustedIso = DateHelper.addDays(gregorianIso, offsetDays.coerceIn(-1, 1))
        val (gy, gm, gd) = DateHelper.parseIso(adjustedIso) ?: return HijriDate(1448, 1, 1)

        // Julian Day Number for Gregorian date
        val a = (14 - gm) / 12
        val y = gy + 4800 - a
        val m = gm + 12 * a - 3
        val jdn = gd + (153 * m + 2) / 5 + 365 * y + y / 4 - y / 100 + y / 400 - 32045

        // Kuwaiti / Astronomical civil Islamic calendar conversion from JDN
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

    /**
     * Adjusts the Ramadan Start countdown based on local moon-sighting offset:
     * +1 Hijri day means Ramadan arrives 1 day earlier; -1 Hijri day means 1 day later.
     */
    fun daysUntilRamadan(gregorianIso: String, offsetDays: Int): Int {
        val baseDays = DateHelper.daysBetween(gregorianIso, DateHelper.RAMADAN_START_ISO)
        return (baseDays - offsetDays.coerceIn(-1, 1)).coerceAtLeast(0)
    }
}
