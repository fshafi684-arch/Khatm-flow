package com.example.domain

import com.example.model.CityPreset
import com.example.model.PrayerSlot
import com.example.model.PrayerTimesCache
import java.util.Calendar
import java.util.Locale

object PrayerTimesHelper {

    fun cleanRawTiming(raw: String): String {
        val hhmm = raw.trim().substringBefore(" ")
        val parts = hhmm.split(":")
        if (parts.size < 2) return hhmm
        val h = parts[0].toIntOrNull()?.coerceIn(0, 23) ?: return hhmm
        val m = parts[1].toIntOrNull()?.coerceIn(0, 59) ?: return hhmm
        return String.format(Locale.US, "%02d:%02d", h, m)
    }

    fun formatTo12Hour(time24h: String): String {
        val clean = cleanRawTiming(time24h)
        val parts = clean.split(":")
        if (parts.size != 2) return time24h
        val hour24 = parts[0].toIntOrNull() ?: return time24h
        val minute = parts[1].toIntOrNull() ?: return time24h
        val period = if (hour24 < 12) "AM" else "PM"
        val hour12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        return String.format(Locale.US, "%02d:%02d %s", hour12, minute, period)
    }

    /** Formats a 24-hour HH:mm timing into 12-hour hh:mm format without AM/PM text. */
    fun formatTo12HourNoPeriod(time24h: String): String {
        val clean = cleanRawTiming(time24h)
        val parts = clean.split(":")
        if (parts.size != 2) return time24h
        val hour24 = parts[0].toIntOrNull() ?: return time24h
        val minute = parts[1].toIntOrNull() ?: return time24h
        val hour12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        return String.format(Locale.US, "%02d:%02d", hour12, minute)
    }

    fun parseMinutesOfDay(time24h: String): Int? {
        val clean = cleanRawTiming(time24h)
        val parts = clean.split(":")
        if (parts.size != 2) return null
        val h = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        return h * 60 + m
    }

    fun currentLocalMinutesOfDay(): Int {
        val cal = Calendar.getInstance()
        return cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    }

    /**
     * Returns the next upcoming prayer slot relative to [nowMinutes].
     * Wraps cleanly to FAJR after Isha.
     */
    fun findNextUpcomingPrayer(
        timings24h: Map<PrayerSlot, String>,
        nowMinutes: Int
    ): PrayerSlot {
        for (slot in PrayerSlot.entries) {
            val mins = timings24h[slot]?.let(::parseMinutesOfDay) ?: continue
            if (mins > nowMinutes) {
                return slot
            }
        }
        return PrayerSlot.FAJR
    }

    fun fallbackTimingsForPreset(preset: CityPreset, dateIso: String): PrayerTimesCache {
        val map = when (preset) {
            CityPreset.ADDIS_ABABA -> mapOf(
                PrayerSlot.FAJR to "05:18",
                PrayerSlot.DHUHR to "12:24",
                PrayerSlot.ASR to "15:42",
                PrayerSlot.MAGHRIB to "18:10",
                PrayerSlot.ISHA to "19:22"
            )
            CityPreset.MAKKAH -> mapOf(
                PrayerSlot.FAJR to "05:24",
                PrayerSlot.DHUHR to "12:22",
                PrayerSlot.ASR to "15:32",
                PrayerSlot.MAGHRIB to "17:52",
                PrayerSlot.ISHA to "19:22"
            )
            CityPreset.MADINAH -> mapOf(
                PrayerSlot.FAJR to "05:28",
                PrayerSlot.DHUHR to "12:24",
                PrayerSlot.ASR to "15:30",
                PrayerSlot.MAGHRIB to "17:48",
                PrayerSlot.ISHA to "19:18"
            )
            CityPreset.LONDON -> mapOf(
                PrayerSlot.FAJR to "06:04",
                PrayerSlot.DHUHR to "12:02",
                PrayerSlot.ASR to "13:45",
                PrayerSlot.MAGHRIB to "15:54",
                PrayerSlot.ISHA to "17:48"
            )
            CityPreset.NEW_YORK -> mapOf(
                PrayerSlot.FAJR to "05:45",
                PrayerSlot.DHUHR to "11:52",
                PrayerSlot.ASR to "14:18",
                PrayerSlot.MAGHRIB to "16:32",
                PrayerSlot.ISHA to "17:54"
            )
            CityPreset.MANUAL, CityPreset.GPS -> mapOf(
                PrayerSlot.FAJR to "05:20",
                PrayerSlot.DHUHR to "12:20",
                PrayerSlot.ASR to "15:35",
                PrayerSlot.MAGHRIB to "18:00",
                PrayerSlot.ISHA to "19:15"
            )
        }
        return PrayerTimesCache(
            locationLabel = preset.label,
            dateIso = dateIso,
            timings24h = map,
            isFromNetwork = false
        )
    }

    /**
     * Maps an absolute page inside a possibly multi-Khatm or non-604 Mushaf plan
     * into a valid AlQuran Cloud Madani Mushaf page (1..604).
     */
    fun mapToMadaniPage(absolutePage: Int, mushafPages: Int): Int {
        val safeMushaf = mushafPages.coerceAtLeast(1)
        val pageInMushaf = ((absolutePage.coerceAtLeast(1) - 1) % safeMushaf) + 1
        if (safeMushaf == 604) return pageInMushaf.coerceIn(1, 604)
        if (safeMushaf == 1) return 1
        if (pageInMushaf == safeMushaf) return 604
        return (((pageInMushaf - 1) * 603.0) / (safeMushaf - 1) + 1.0)
            .toInt()
            .coerceIn(1, 604)
    }
}
