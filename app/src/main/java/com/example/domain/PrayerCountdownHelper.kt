package com.example.domain

import com.example.model.PrayerSlot
import java.util.Calendar
import java.util.Locale

data class LivePrayerCountdown(
    val clockHhMm: String,
    val clockSeconds: String,
    val currentPrayer: PrayerSlot,
    val nextPrayer: PrayerSlot,
    val nextPrayerTime24h: String,
    val hoursRemaining: Int,
    val minutesRemaining: Int,
    val secondsRemaining: Int,
    val isNextDayFajr: Boolean
) {
    fun formattedDelta(): String {
        return when {
            hoursRemaining > 0 -> "± ${hoursRemaining}h ${minutesRemaining}m"
            minutesRemaining > 0 -> "± ${minutesRemaining}m ${String.format(Locale.US, "%02d", secondsRemaining)}s"
            else -> "± ${secondsRemaining}s"
        }
    }

    fun formattedHms(): String {
        return String.format(
            Locale.US,
            "%02d:%02d:%02d",
            hoursRemaining,
            minutesRemaining,
            secondsRemaining
        )
    }
}

data class RamadanCountdown(
    val days: Int,
    val hours: Int,
    val minutes: Int,
    val seconds: Int,
    val isRamadanActive: Boolean
)

data class PrayerWindowItem(
    val key: String,
    val slot: PrayerSlot?,
    val titleEn: String,
    val titleAm: String,
    val titleAr: String,
    val titleOm: String,
    val start24h: String,
    val end24h: String
) {
    fun formattedWindow(): String {
        return "${PrayerTimesHelper.formatTo12HourNoPeriod(start24h)} – ${PrayerTimesHelper.formatTo12HourNoPeriod(end24h)}"
    }
}

object PrayerCountdownHelper {

    fun computeLiveCountdown(
        timings24h: Map<PrayerSlot, String>,
        hourOfDay: Int,
        minute: Int,
        second: Int
    ): LivePrayerCountdown {
        val nowSeconds = (hourOfDay.coerceIn(0, 23) * 3600) +
            (minute.coerceIn(0, 59) * 60) +
            second.coerceIn(0, 59)

        val ordered = PrayerSlot.entries.mapNotNull { slot ->
            val raw = timings24h[slot] ?: return@mapNotNull null
            val mins = PrayerTimesHelper.parseMinutesOfDay(raw) ?: return@mapNotNull null
            Triple(slot, mins * 60, PrayerTimesHelper.cleanRawTiming(raw))
        }

        if (ordered.isEmpty()) {
            return LivePrayerCountdown(
                clockHhMm = formatClock(hourOfDay, minute),
                clockSeconds = String.format(Locale.US, "%02d", second.coerceIn(0, 59)),
                currentPrayer = PrayerSlot.FAJR,
                nextPrayer = PrayerSlot.DHUHR,
                nextPrayerTime24h = "12:24",
                hoursRemaining = 0,
                minutesRemaining = 0,
                secondsRemaining = 0,
                isNextDayFajr = false
            )
        }

        val nextEntry = ordered.firstOrNull { it.second > nowSeconds }
        val isNextDay = nextEntry == null
        val targetEntry = nextEntry ?: ordered.first()
        val currentEntry = ordered.lastOrNull { it.second <= nowSeconds } ?: ordered.last()

        val diffSeconds = if (isNextDay) {
            (86400 - nowSeconds) + targetEntry.second
        } else {
            (targetEntry.second - nowSeconds).coerceAtLeast(0)
        }

        return LivePrayerCountdown(
            clockHhMm = formatClock(hourOfDay, minute),
            clockSeconds = String.format(Locale.US, "%02d", second.coerceIn(0, 59)),
            currentPrayer = currentEntry.first,
            nextPrayer = targetEntry.first,
            nextPrayerTime24h = targetEntry.third,
            hoursRemaining = diffSeconds / 3600,
            minutesRemaining = (diffSeconds % 3600) / 60,
            secondsRemaining = diffSeconds % 60,
            isNextDayFajr = isNextDay
        )
    }

    fun computeLiveCountdownNow(timings24h: Map<PrayerSlot, String>): LivePrayerCountdown {
        val cal = Calendar.getInstance()
        return computeLiveCountdown(
            timings24h = timings24h,
            hourOfDay = cal.get(Calendar.HOUR_OF_DAY),
            minute = cal.get(Calendar.MINUTE),
            second = cal.get(Calendar.SECOND)
        )
    }

    fun computeRamadanCountdown(
        todayIso: String,
        hourOfDay: Int,
        minute: Int,
        second: Int,
        ramadanStartIso: String = DateHelper.RAMADAN_START_ISO
    ): RamadanCountdown {
        val daysRaw = DateHelper.daysBetween(todayIso, ramadanStartIso)
        if (daysRaw <= 0) {
            return RamadanCountdown(days = 0, hours = 0, minutes = 0, seconds = 0, isRamadanActive = true)
        }
        val secondsElapsedToday = (hourOfDay.coerceIn(0, 23) * 3600) +
            (minute.coerceIn(0, 59) * 60) +
            second.coerceIn(0, 59)
        val totalSeconds = (daysRaw.toLong() * 86400L) - secondsElapsedToday.toLong()
        val clamped = totalSeconds.coerceAtLeast(0L)
        val days = (clamped / 86400L).toInt()
        val remAfterDays = (clamped % 86400L).toInt()
        return RamadanCountdown(
            days = days,
            hours = remAfterDays / 3600,
            minutes = (remAfterDays % 3600) / 60,
            seconds = remAfterDays % 60,
            isRamadanActive = false
        )
    }

    fun buildPrayerWindows(timings24h: Map<PrayerSlot, String>): List<PrayerWindowItem> {
        val fajr = PrayerTimesHelper.cleanRawTiming(timings24h[PrayerSlot.FAJR] ?: "05:18")
        val dhuhr = PrayerTimesHelper.cleanRawTiming(timings24h[PrayerSlot.DHUHR] ?: "12:24")
        val asr = PrayerTimesHelper.cleanRawTiming(timings24h[PrayerSlot.ASR] ?: "15:42")
        val maghrib = PrayerTimesHelper.cleanRawTiming(timings24h[PrayerSlot.MAGHRIB] ?: "18:10")
        val isha = PrayerTimesHelper.cleanRawTiming(timings24h[PrayerSlot.ISHA] ?: "19:22")

        val fajrMins = PrayerTimesHelper.parseMinutesOfDay(fajr) ?: 318
        val dhuhrMins = PrayerTimesHelper.parseMinutesOfDay(dhuhr) ?: 744
        val sunriseMins = (fajrMins + 78).coerceAtMost((dhuhrMins - 60).coerceAtLeast(fajrMins + 30))
        val sunrise = minutesTo24h(sunriseMins)
        val fajrEnd = minutesTo24h((sunriseMins - 1).coerceAtLeast(fajrMins))
        val ishaEnd = minutesTo24h((fajrMins - 1 + 1440) % 1440)

        return listOf(
            PrayerWindowItem(
                key = PrayerSlot.FAJR.name,
                slot = PrayerSlot.FAJR,
                titleEn = "Fajr",
                titleAm = "ፈጅር",
                titleAr = "الفجر",
                titleOm = "Fajrii",
                start24h = fajr,
                end24h = fajrEnd
            ),
            PrayerWindowItem(
                key = "SUNRISE",
                slot = null,
                titleEn = "Sunrise",
                titleAm = "ፀሐይ መውጫ",
                titleAr = "الشروق",
                titleOm = "Baha Aduu",
                start24h = sunrise,
                end24h = shiftMinutes(dhuhr, -1)
            ),
            PrayerWindowItem(
                key = PrayerSlot.DHUHR.name,
                slot = PrayerSlot.DHUHR,
                titleEn = "Dhuhr",
                titleAm = "ዙህር",
                titleAr = "الظهر",
                titleOm = "Zuhrii",
                start24h = dhuhr,
                end24h = shiftMinutes(asr, -1)
            ),
            PrayerWindowItem(
                key = PrayerSlot.ASR.name,
                slot = PrayerSlot.ASR,
                titleEn = "Asr",
                titleAm = "ዓስር",
                titleAr = "العصر",
                titleOm = "Asrii",
                start24h = asr,
                end24h = shiftMinutes(maghrib, -1)
            ),
            PrayerWindowItem(
                key = PrayerSlot.MAGHRIB.name,
                slot = PrayerSlot.MAGHRIB,
                titleEn = "Maghrib",
                titleAm = "መግሪብ",
                titleAr = "المغرب",
                titleOm = "Magrib",
                start24h = maghrib,
                end24h = shiftMinutes(isha, -1)
            ),
            PrayerWindowItem(
                key = PrayerSlot.ISHA.name,
                slot = PrayerSlot.ISHA,
                titleEn = "Isha",
                titleAm = "ዒሻእ",
                titleAr = "العشاء",
                titleOm = "Ishaa'ii",
                start24h = isha,
                end24h = ishaEnd
            )
        )
    }

    private fun shiftMinutes(time24h: String, deltaMinutes: Int): String {
        val base = PrayerTimesHelper.parseMinutesOfDay(time24h) ?: return time24h
        return minutesTo24h((base + deltaMinutes + 1440) % 1440)
    }

    private fun minutesTo24h(minutes: Int): String {
        val norm = ((minutes % 1440) + 1440) % 1440
        return String.format(Locale.US, "%02d:%02d", norm / 60, norm % 60)
    }

    private fun formatClock(hour: Int, minute: Int): String {
        return String.format(Locale.US, "%02d:%02d", hour.coerceIn(0, 23), minute.coerceIn(0, 59))
    }
}
