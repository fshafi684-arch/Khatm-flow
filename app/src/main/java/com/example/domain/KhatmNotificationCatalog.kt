package com.example.domain

import com.example.model.AppLanguage
import com.example.model.KhatmNotificationAction
import com.example.model.KhatmNotificationItem
import com.example.model.PrayerSlot
import com.example.model.PrayerTimesCache
import java.util.Calendar

/**
 * Curated, KhatmFlow-specific Islamic & Quran reading notifications, guides,
 * and seasonal reminders (no third-party ads or donation links).
 */
object KhatmNotificationCatalog {

    fun buildNotifications(
        language: AppLanguage,
        ramadanCountdownDays: Int,
        isFridayToday: Boolean,
        completedPrayersToday: Int,
        totalPrayers: Int = 5,
        fiveDailyEnabled: Boolean,
        currentDateLabel: String
    ): List<KhatmNotificationItem> {
        val items = mutableListOf<KhatmNotificationItem>()

        // Dynamic daily 5-times-a-day reading reminder card
        val fiveTitle = when (language) {
            AppLanguage.ENGLISH -> "5× Daily Quran Reminder: $completedPrayersToday/$totalPrayers Done Today"
            AppLanguage.AMHARIC -> "የቀን 5× የቁርዓን ማስታወሻ፡ ዛሬ $completedPrayersToday/$totalPrayers ተጠናቋል"
            AppLanguage.OROMIC -> "Yaadachiisa Qur'aanaa Guyyaatti 5×: $completedPrayersToday/$totalPrayers"
            AppLanguage.ARABIC -> "تذكير القراءة ٥ مرات يومياً: تم $completedPrayersToday/$totalPrayers اليوم"
        }
        val fiveBtn = if (fiveDailyEnabled) {
            when (language) {
                AppLanguage.ENGLISH -> "Read Next Portion"
                AppLanguage.AMHARIC -> "ቀጣዩን አንብብ"
                AppLanguage.OROMIC -> "Itti Aanu Dubbisi"
                AppLanguage.ARABIC -> "اقرأ الورد القادم"
            }
        } else {
            when (language) {
                AppLanguage.ENGLISH -> "Enable 5× Reminders"
                AppLanguage.AMHARIC -> "ማስታወሻ አብራ"
                AppLanguage.OROMIC -> "Yaadachiisa Bani"
                AppLanguage.ARABIC -> "تفعيل التذكيرات"
            }
        }
        items.add(
            KhatmNotificationItem(
                id = "daily_5x_reading_checkin",
                title = fiveTitle,
                dateLabel = currentDateLabel,
                buttonLabel = fiveBtn,
                action = if (fiveDailyEnabled) {
                    KhatmNotificationAction.OPEN_CURRENT_READING
                } else {
                    KhatmNotificationAction.OPEN_REMINDERS_SETTINGS
                },
                isPinned = true
            )
        )

        if (isFridayToday) {
            items.add(
                KhatmNotificationItem(
                    id = "jumuah_kahf_live",
                    title = "Jumu'ah Mubarak! Read Surah Al-Kahf Today",
                    dateLabel = currentDateLabel,
                    buttonLabel = "Open Surah Al-Kahf",
                    action = KhatmNotificationAction.OPEN_SURAH_PAGE,
                    targetPage = QuranSpotCheckCatalog.SURAH_AL_KAHF_START_PAGE,
                    isPinned = true
                )
            )
        }

        items.addAll(
            listOf(
                KhatmNotificationItem(
                    id = "guide_daily_habit",
                    title = "Build a Daily Quran Reading Habit",
                    dateLabel = "2026 M12 20",
                    buttonLabel = "Learn More",
                    action = KhatmNotificationAction.OPEN_GUIDE,
                    guideHeading = "The 5-Prayer Quran Habit",
                    guideBody = "Pair your Quran reading with all five daily prayers:\n\n" +
                        "• Fajr: 2 pages before + 2 pages after\n" +
                        "• Dhuhr: 2 pages before + 2 pages after\n" +
                        "• Asr: 2 pages before + 2 pages after\n" +
                        "• Maghrib: 2 pages before + 2 pages after\n" +
                        "• Isha: 2 pages before + 2 pages after\n\n" +
                        "That equals 1 full Juz (20 pages) every single day with calm consistency."
                ),
                KhatmNotificationItem(
                    id = "ramadan_countdown_prep",
                    title = "Are You Ready for Ramadan? ($ramadanCountdownDays Days Left)",
                    dateLabel = "2026 M12 18",
                    buttonLabel = "Start Ramadan Prep",
                    action = KhatmNotificationAction.OPEN_ROADMAP_TAB
                ),
                KhatmNotificationItem(
                    id = "before_sleep_mulk",
                    title = "Tonight's Sunnah: Read Surah Al-Mulk Before Sleep",
                    dateLabel = "2026 M12 15",
                    buttonLabel = "Open Surah Al-Mulk",
                    action = KhatmNotificationAction.OPEN_SURAH_PAGE,
                    targetPage = 562
                ),
                KhatmNotificationItem(
                    id = "duas_after_salah",
                    title = "Don't Miss These Duas After Salah!",
                    dateLabel = "2026 M12 10",
                    buttonLabel = "Read Duas",
                    action = KhatmNotificationAction.OPEN_GUIDE,
                    guideHeading = "Short Adhkar After Every Prayer",
                    guideBody = "1. Astaghfirullah (3×)\n" +
                        "2. Allahumma antas-salam wa minkas-salam, tabarakta ya dhal-jalali wal-ikram.\n" +
                        "3. SubhanAllah (33×), Alhamdulillah (33×), Allahu Akbar (34×).\n" +
                        "4. Ayatul Kursi (Surah Al-Baqarah 2:255).\n\n" +
                        "Then read your scheduled KhatmFlow prayer pages while your heart is still present."
                ),
                KhatmNotificationItem(
                    id = "last_two_baqarah",
                    title = "Protection at Night: Last 2 Verses of Al-Baqarah",
                    dateLabel = "2026 M12 05",
                    buttonLabel = "Open Page 49",
                    action = KhatmNotificationAction.OPEN_SURAH_PAGE,
                    targetPage = 49
                ),
                KhatmNotificationItem(
                    id = "eight_mushaf_styles",
                    title = "Choose Your Favorite Mushaf Script (8 Editions)",
                    dateLabel = "2026 M11 28",
                    buttonLabel = "Select Mushaf",
                    action = KhatmNotificationAction.OPEN_MUSHAF_SELECTOR
                ),
                KhatmNotificationItem(
                    id = "offline_audio_reciters",
                    title = "Listen While You Follow Along Offline",
                    dateLabel = "2026 M11 21",
                    buttonLabel = "Open Reciters",
                    action = KhatmNotificationAction.OPEN_AUDIO_MANAGER
                ),
                KhatmNotificationItem(
                    id = "family_group_khatm",
                    title = "Start a 30-Juz Family Group Khatm Circle",
                    dateLabel = "2026 M11 14",
                    buttonLabel = "Open Group Khatm",
                    action = KhatmNotificationAction.OPEN_GROUP_TAB
                ),
                KhatmNotificationItem(
                    id = "ayyam_al_beed_fasting",
                    title = "Reminder: Ayyam Al-Beed Fasting (13th, 14th & 15th)",
                    dateLabel = "2026 M11 11",
                    buttonLabel = "Learn More",
                    action = KhatmNotificationAction.OPEN_GUIDE,
                    guideHeading = "The Three White Days",
                    guideBody = "Fasting the 13th, 14th, and 15th of every Hijri month is a beloved Sunnah comparable in reward to fasting the entire month.\n\n" +
                        "Pair these peaceful days with an extra 10 minutes of Quran recitation after Fajr and Maghrib."
                ),
                KhatmNotificationItem(
                    id = "surah_yaseen_morning",
                    title = "Start Your Morning with Surah Yaseen",
                    dateLabel = "2026 M11 02",
                    buttonLabel = "Open Surah Yaseen",
                    action = KhatmNotificationAction.OPEN_SURAH_PAGE,
                    targetPage = 440
                ),
                KhatmNotificationItem(
                    id = "guide_finish_ramadan",
                    title = "8 Effective Ways to Complete Quran Recitation",
                    dateLabel = "2026 M10 20",
                    buttonLabel = "View Tips",
                    action = KhatmNotificationAction.OPEN_GUIDE,
                    guideHeading = "8 Ways to Complete Your Khatm",
                    guideBody = "1. Split each Juz evenly across the 5 daily prayers.\n" +
                        "2. Set a fixed daily reminder at Fajr, Dhuhr, Asr, Maghrib & Isha.\n" +
                        "3. Keep your Mushaf or KhatmFlow reader open to your exact page.\n" +
                        "4. Listen to audio recitation during commutes.\n" +
                        "5. Read with a family member or Group Khatm circle.\n" +
                        "6. Don't panic if you miss a day—recalibrate calmly.\n" +
                        "7. Review Surah Al-Kahf every Friday for steady bonus pages.\n" +
                        "8. Renew your intention before every sitting."
                ),
                KhatmNotificationItem(
                    id = "guide_jumuah_virtues",
                    title = "Jumu'ah: The Best Day of the Week for Reflection",
                    dateLabel = "2026 M10 09",
                    buttonLabel = "Open Surah Al-Kahf",
                    action = KhatmNotificationAction.OPEN_SURAH_PAGE,
                    targetPage = QuranSpotCheckCatalog.SURAH_AL_KAHF_START_PAGE
                ),
                KhatmNotificationItem(
                    id = "guide_laylatul_qadr",
                    title = "Laylatul Qadr: Seek a Night Better Than 1000 Months",
                    dateLabel = "2026 M09 22",
                    buttonLabel = "Read Guide",
                    action = KhatmNotificationAction.OPEN_GUIDE,
                    guideHeading = "Preparing for the Last 10 Nights",
                    guideBody = "Seek Laylatul Qadr in the odd nights of the last ten nights of Ramadan (21st, 23rd, 25th, 27th, and 29th).\n\n" +
                        "Key Dua:\n\"Allahumma innaka 'afuwwun tuhibbul-'afwa fa'fu 'anni.\"\n\n" +
                        "Divide the night gently between Salah, Quran recitation, quiet dua, and reflection."
                ),
                KhatmNotificationItem(
                    id = "guide_itikaf",
                    title = "Learn I'tikaf Virtues and Quiet Reflection Tips",
                    dateLabel = "2026 M09 10",
                    buttonLabel = "Learn More",
                    action = KhatmNotificationAction.OPEN_GUIDE,
                    guideHeading = "Stepping Back for I'tikaf",
                    guideBody = "Even a short period of focused retreat in the mosque helps reset distractions and deepen your connection with the Quran.\n\n" +
                        "Bring a clear target (for example, completing 1–3 Juz per day) and use Pause Mode if traveling or caring for family."
                ),
                KhatmNotificationItem(
                    id = "guide_travellers",
                    title = "Tips for Travellers Keeping Up Their Khatm",
                    dateLabel = "2026 M08 24",
                    buttonLabel = "Read Tips",
                    action = KhatmNotificationAction.OPEN_GUIDE,
                    guideHeading = "Quran on the Go",
                    guideBody = "• Download your favorite Mushaf edition and reciter Surahs offline before departing.\n" +
                        "• Switch to Audio during flights or long drives.\n" +
                        "• Use KhatmFlow's Pause Schedule toggle if a travel day is hectic—your plan waits safely without guilt."
                ),
                KhatmNotificationItem(
                    id = "guide_rajab_shaban",
                    title = "Rajab & Sha'ban: Plant Seeds Before Ramadan",
                    dateLabel = "2026 M08 07",
                    buttonLabel = "Learn More",
                    action = KhatmNotificationAction.OPEN_GUIDE,
                    guideHeading = "Warming Up for Ramadan",
                    guideBody = "Start with 4–6 pages a day in Rajab, raise gently to 10 pages in Sha'ban, and by the 1st of Ramadan reading 1 Juz daily feels natural instead of overwhelming."
                ),
                KhatmNotificationItem(
                    id = "guide_ashura_fasting",
                    title = "Ashura Fasting: A Day of Mercy & Gratitude",
                    dateLabel = "2026 M06 23",
                    buttonLabel = "Learn More",
                    action = KhatmNotificationAction.OPEN_GUIDE,
                    guideHeading = "The 10th of Muharram (Ashura)",
                    guideBody = "Fasting the Day of Ashura (ideally paired with the 9th or 11th of Muharram) is a cherished Sunnah of gratitude.\n\n" +
                        "Make extra istighfar and keep your 5 daily Quran reading windows steady throughout the day."
                ),
                KhatmNotificationItem(
                    id = "guide_day_of_arafah",
                    title = "Day of Arafah: A Chance for Mercy & Dua",
                    dateLabel = "2026 M05 19",
                    buttonLabel = "Day of Arafah",
                    action = KhatmNotificationAction.OPEN_GUIDE,
                    guideHeading = "Making the Most of Arafah",
                    guideBody = "The 9th of Dhul Hijjah is the pinnacle of Hajj and a day of abundant forgiveness for those fasting at home.\n\n" +
                        "Keep your heart anchored with \"La ilaha illallahu wahdahu la sharika lah...\" and steady Quran recitation between prayers."
                ),
                KhatmNotificationItem(
                    id = "guide_dhul_hijjah",
                    title = "Best 10 Days of the Year: Dhul Hijjah Guide",
                    dateLabel = "2026 M05 14",
                    buttonLabel = "Dhul Hijjah Guide",
                    action = KhatmNotificationAction.OPEN_GUIDE,
                    guideHeading = "First 10 Days of Dhul Hijjah",
                    guideBody = "Good deeds in these ten days are uniquely beloved to Allah.\n\n" +
                        "• Increase Tahleel, Takbeer & Tahmeed.\n" +
                        "• Fast as many of the first 9 days as you are able.\n" +
                        "• Read a consistent daily portion of the Quran across all 5 prayers."
                ),
                KhatmNotificationItem(
                    id = "guide_muharram_year",
                    title = "Reflect on a New Hijri Year with Intention",
                    dateLabel = "2026 M04 28",
                    buttonLabel = "Check Roadmap",
                    action = KhatmNotificationAction.OPEN_ROADMAP_TAB
                ),
                KhatmNotificationItem(
                    id = "guide_pause_without_guilt",
                    title = "Need a Rest Day? Pause Your Schedule Safely",
                    dateLabel = "2026 M04 12",
                    buttonLabel = "Learn More",
                    action = KhatmNotificationAction.OPEN_GUIDE,
                    guideHeading = "Consistent, Never Overwhelmed",
                    guideBody = "Life happens—illness, travel, or busy days. Toggle \"Pause Schedule\" on your Today screen anytime. You won't accumulate missed pages, and when you resume you can choose to either recalculate gently or extend your target date."
                ),
                KhatmNotificationItem(
                    id = "guide_ramadan_spirit",
                    title = "Keep the Ramadan Spirit Alive All Year",
                    dateLabel = "2026 M04 09",
                    buttonLabel = "View Roadmap",
                    action = KhatmNotificationAction.OPEN_ROADMAP_TAB
                )
            )
        )

        return items
    }

    /**
     * Resolves the 5 daily prayer-slot reminder times (HH:MM in 24h format), gently offset
     * +10 minutes after each prayer start so users are reminded right after Salah to read.
     */
    fun buildFiveDailyReminderTimes(prayerTimes: PrayerTimesCache?): Map<PrayerSlot, Pair<Int, Int>> {
        val defaults = mapOf(
            PrayerSlot.FAJR to (5 to 30),
            PrayerSlot.DHUHR to (12 to 45),
            PrayerSlot.ASR to (16 to 0),
            PrayerSlot.MAGHRIB to (18 to 30),
            PrayerSlot.ISHA to (20 to 0)
        )
        if (prayerTimes == null) return defaults

        return PrayerSlot.entries.associateWith { slot ->
            val raw = prayerTimes.timings24h[slot]
            val parsedMinutes = raw?.let(PrayerTimesHelper::parseMinutesOfDay)
            if (parsedMinutes != null) {
                val shifted = (parsedMinutes + 10) % (24 * 60)
                (shifted / 60) to (shifted % 60)
            } else {
                defaults.getValue(slot)
            }
        }
    }

    fun formatCompactDateLabel(calendar: Calendar = Calendar.getInstance()): String {
        val y = calendar.get(Calendar.YEAR)
        val m = (calendar.get(Calendar.MONTH) + 1).toString().padStart(2, '0')
        val d = calendar.get(Calendar.DAY_OF_MONTH).toString().padStart(2, '0')
        return "$y M$m $d"
    }
}
