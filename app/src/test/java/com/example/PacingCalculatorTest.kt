package com.example

import com.example.domain.DateHelper
import com.example.domain.PacingCalculator
import com.example.model.DailySplitMode
import com.example.model.PaceStatus
import com.example.model.PrayerSlot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PacingCalculatorTest {

    @Test
    fun dateHelper_calculatesDaysBetweenRamadanCorrectly() {
        val days = DateHelper.daysBetween("2026-12-16", DateHelper.RAMADAN_START_ISO)
        assertEquals(54, days)
        assertEquals("Feb 8, 2027", DateHelper.formatDisplayDate(DateHelper.RAMADAN_START_ISO))
    }

    @Test
    fun demoPlan_splits23PagesAcrossFivePrayersEvenly() {
        val today = "2026-12-16"
        val demo = PacingCalculator.createDemoPlan(today)
        val summary = PacingCalculator.calculateSummary(demo, today)

        assertEquals(1208, summary.totalPages)
        assertEquals(54, summary.daysLeft)
        assertEquals(23, summary.todayTargetPages)
        assertEquals(1, summary.todayStartPage)
        assertEquals(23, summary.todayEndPage)
        assertEquals(1, summary.currentJuz)
        assertEquals(PaceStatus.OnTrack, summary.paceStatus)
        assertFalse(summary.showRecalibrationBanner)

        val assignments = summary.prayerAssignments
        assertEquals(5, assignments.size)
        assertEquals(1..5, assignments[0].startPage..assignments[0].endPage)
        assertEquals(6..10, assignments[1].startPage..assignments[1].endPage)
        assertEquals(11..15, assignments[2].startPage..assignments[2].endPage)
        assertEquals(16..19, assignments[3].startPage..assignments[3].endPage)
        assertEquals(20..23, assignments[4].startPage..assignments[4].endPage)
        assertEquals(23, assignments.sumOf { it.pageCount })
    }

    @Test
    fun togglingPrayers_updatesCurrentPageAndShowsAheadStatus() {
        val today = "2026-12-16"
        var plan = PacingCalculator.createDemoPlan(today)

        plan = PacingCalculator.togglePrayer(plan, PrayerSlot.FAJR, today)
        assertEquals(5, plan.currentPage)

        val summaryAfterFajr = PacingCalculator.calculateSummary(plan, today)
        assertEquals(PaceStatus.Ahead(5), summaryAfterFajr.paceStatus)

        plan = PacingCalculator.togglePrayer(plan, PrayerSlot.MAGHRIB, today)
        assertEquals(9, plan.currentPage)

        plan = PacingCalculator.togglePrayer(plan, PrayerSlot.FAJR, today)
        assertEquals(4, plan.currentPage)
    }

    @Test
    fun singleDailyGoal_completesAndRevertsCleanly() {
        val today = "2026-12-16"
        val plan = PacingCalculator.createPlan(
            khatmCount = 1,
            targetDateIso = "2026-12-26",
            mushafPages = 540,
            splitMode = DailySplitMode.SINGLE_DAILY,
            todayIso = today
        )
        val completed = PacingCalculator.toggleSingleDaily(plan, today)
        assertTrue(completed.singleDailyCompleted)
        assertEquals(54, completed.currentPage)

        val reverted = PacingCalculator.toggleSingleDaily(completed, today)
        assertFalse(reverted.singleDailyCompleted)
        assertEquals(0, reverted.currentPage)
    }

    @Test
    fun manualPageUpdate_updatesKhatmAndJuzCorrectly() {
        val today = "2026-12-16"
        val plan = PacingCalculator.createDemoPlan(today)
        val updated = PacingCalculator.setManualCurrentPage(plan, 626, today)
        val summary = PacingCalculator.calculateSummary(updated, today)

        assertEquals(626, summary.currentPage)
        assertEquals(2, summary.currentKhatmNumber)
        assertEquals(22, summary.pageInCurrentMushaf)
        assertEquals(2, summary.currentJuz)
    }

    @Test
    fun simulatedMissedDay_triggersBehindStatusAndRecalibrationBanner() {
        val startDay = "2026-12-16"
        val plan = PacingCalculator.createDemoPlan(startDay)
        val nextDay = DateHelper.addDays(startDay, 1)

        val summary = PacingCalculator.calculateSummary(plan, nextDay)
        assertEquals(1, summary.daysElapsed)
        assertEquals(23, summary.expectedPageToday)
        assertEquals(PaceStatus.Behind(23), summary.paceStatus)
        assertTrue(summary.showRecalibrationBanner)
    }

    @Test
    fun optionA_redistributeMissedPages_keepsTargetDateAndUpdatesDailyPace() {
        val startDay = "2026-12-16"
        val plan = PacingCalculator.createPlan(
            khatmCount = 1,
            targetDateIso = "2026-12-26",
            mushafPages = 100,
            splitMode = DailySplitMode.FIVE_PRAYERS,
            todayIso = startDay
        )
        // Simulate 2 missed days (10 pages/day originally -> 20 pages behind, 8 days remaining)
        val day2 = DateHelper.addDays(startDay, 2)
        val behindSummary = PacingCalculator.calculateSummary(plan, day2)
        assertEquals(PaceStatus.Behind(20), behindSummary.paceStatus)
        assertTrue(behindSummary.showRecalibrationBanner)

        val redistributed = PacingCalculator.redistributeMissedPages(plan, day2)
        val afterSummary = PacingCalculator.calculateSummary(redistributed, day2)

        assertEquals("2026-12-26", redistributed.targetDateIso)
        assertEquals(12.5, afterSummary.exactPagesPerDay, 0.01)
        assertEquals(13, afterSummary.todayTargetPages)
        assertEquals(PaceStatus.OnTrack, afterSummary.paceStatus)
        assertFalse(afterSummary.showRecalibrationBanner)
    }

    @Test
    fun optionB_extendTargetDate_keepsComfortablePaceAndShiftsDateForward() {
        val startDay = "2026-12-16"
        val plan = PacingCalculator.createPlan(
            khatmCount = 1,
            targetDateIso = "2026-12-26",
            mushafPages = 100,
            splitMode = DailySplitMode.FIVE_PRAYERS,
            todayIso = startDay
        )
        // Miss 2 full days -> 100 pages left at 10 pages/day = 10 days needed from 2026-12-18 -> 2026-12-28
        val day2 = DateHelper.addDays(startDay, 2)
        val extended = PacingCalculator.extendTargetDate(plan, day2)
        val afterSummary = PacingCalculator.calculateSummary(extended, day2)

        assertEquals("2026-12-28", extended.targetDateIso)
        assertEquals(10.0, afterSummary.exactPagesPerDay, 0.01)
        assertEquals(10, afterSummary.todayTargetPages)
        assertEquals(PaceStatus.OnTrack, afterSummary.paceStatus)
        assertFalse(afterSummary.showRecalibrationBanner)
    }

    @Test
    fun pauseMode_doesNotAccumulateMissedDaysOrShowBehindBanner() {
        val startDay = "2026-12-16"
        val plan = PacingCalculator.createDemoPlan(startDay)
        val paused = PacingCalculator.pauseSchedule(plan, startDay)

        val threeDaysLater = DateHelper.addDays(startDay, 3)
        val summary = PacingCalculator.calculateSummary(paused, threeDaysLater)

        assertTrue(summary.isPaused)
        assertEquals(3, summary.pausedDays)
        assertEquals(PaceStatus.Paused, summary.paceStatus)
        assertFalse(summary.showRecalibrationBanner)
        assertEquals(0, summary.expectedPageToday)
    }

    @Test
    fun resumeFromPause_supportsRecalculateOrExtendTargetDate() {
        val startDay = "2026-12-16"
        val plan = PacingCalculator.createPlan(
            khatmCount = 1,
            targetDateIso = "2026-12-26",
            mushafPages = 100,
            splitMode = DailySplitMode.FIVE_PRAYERS,
            todayIso = startDay
        )
        val paused = PacingCalculator.pauseSchedule(plan, startDay)
        val resumeDay = DateHelper.addDays(startDay, 2) // 2 paused days, 8 days left before Dec 26

        val preview = PacingCalculator.buildResumePausePreview(paused, resumeDay)
        assertEquals(2, preview.pausedDays)
        assertEquals("2026-12-28", preview.extendedTargetDateIso)
        assertEquals(12.5, preview.recalculatedDailyPages, 0.01)

        val recalculated = PacingCalculator.resumeWithRecalculatedPace(paused, resumeDay)
        assertFalse(recalculated.isPaused)
        assertEquals("2026-12-26", recalculated.targetDateIso)
        assertEquals(13, PacingCalculator.calculateSummary(recalculated, resumeDay).todayTargetPages)

        val extended = PacingCalculator.resumeWithExtendedTargetDate(paused, resumeDay)
        assertFalse(extended.isPaused)
        assertEquals("2026-12-28", extended.targetDateIso)
        assertEquals(10, PacingCalculator.calculateSummary(extended, resumeDay).todayTargetPages)
    }

    @Test
    fun juzRoadmap_scalesMadaniAndIndoPakAndTracksStatusAcrossKhatms() {
        val today = "2026-12-16"
        // Madani 604 ranges
        assertEquals(1..21, PacingCalculator.getJuzPageRange(1, 604))
        assertEquals(22..41, PacingCalculator.getJuzPageRange(2, 604))
        assertEquals(582..604, PacingCalculator.getJuzPageRange(30, 604))

        // Indo-Pak 540 ranges
        assertEquals(1..18, PacingCalculator.getJuzPageRange(1, 540))
        assertEquals(523..540, PacingCalculator.getJuzPageRange(30, 540))

        // Multi-Khatm Demo Plan at page 615 (Khatm 1 complete, Khatm 2 Juz 1 in progress at p.11/21)
        val demo = PacingCalculator.setManualCurrentPage(PacingCalculator.createDemoPlan(today), 615, today)
        val summary = PacingCalculator.calculateSummary(demo, today)

        val khatm1Roadmap = PacingCalculator.buildJuzRoadmap(demo, summary, 1, today)
        assertEquals(30, khatm1Roadmap.size)
        assertTrue(khatm1Roadmap.all { it.status == com.example.model.JuzCardStatus.COMPLETED })

        val khatm2Roadmap = PacingCalculator.buildJuzRoadmap(demo, summary, 2, today)
        assertEquals(com.example.model.JuzCardStatus.IN_PROGRESS, khatm2Roadmap[0].status)
        assertEquals(11, khatm2Roadmap[0].pagesReadInJuz)
        assertEquals(21, khatm2Roadmap[0].totalPagesInJuz)
        assertEquals(com.example.model.JuzCardStatus.UPCOMING, khatm2Roadmap[1].status)
        assertTrue(khatm2Roadmap[1].estimatedCompletionDateIso != null)
    }

    @Test
    fun hijriCalendar_usesOfficialUmmAlQuraAndSyncedCache() {
        val dec24 = com.example.domain.HijriCalendarHelper.toHijri("2026-12-24")
        assertEquals(1448, dec24.year)
        assertEquals(7, dec24.month)
        assertEquals(15, dec24.day)
        assertEquals("15 Rajab 1448 AH", dec24.formatted())

        val ramadanStart = com.example.domain.HijriCalendarHelper.toHijri("2027-02-08")
        assertEquals(1448, ramadanStart.year)
        assertEquals(9, ramadanStart.month)
        assertEquals(1, ramadanStart.day)
        assertEquals("1 Ramadan 1448 AH", ramadanStart.formatted())

        val eidAlFitr = com.example.domain.HijriCalendarHelper.toHijri("2027-03-09")
        assertEquals(1448, eidAlFitr.year)
        assertEquals(10, eidAlFitr.month)
        assertEquals(1, eidAlFitr.day)

        assertEquals(46, com.example.domain.HijriCalendarHelper.daysUntilRamadan("2026-12-24"))
        assertEquals(54, com.example.domain.HijriCalendarHelper.daysUntilRamadan("2026-12-16"))
        assertEquals("24-12-2026", com.example.domain.HijriCalendarHelper.toAladhanDateParam("2026-12-24"))

        val synced = com.example.domain.HijriCalendarHelper.SyncedHijriCache(
            gregorianIso = "2026-12-24",
            hijriDate = com.example.domain.HijriCalendarHelper.HijriDate(1448, 7, 16)
        )
        assertEquals("16 Rajab 1448 AH", com.example.domain.HijriCalendarHelper.toHijri("2026-12-24", synced).formatted())
        assertEquals("15 Rajab 1448 AH", com.example.domain.HijriCalendarHelper.toHijri("2026-12-24", null).formatted())
        assertTrue(com.example.domain.HijriCalendarHelper.isLiveSyncedForDate("2026-12-24", synced))
    }

    @Test
    fun aladhanHijriAndOverpassMosques_parseCleanly() {
        val sampleAladhan = """
            {"code":200,"status":"OK","data":{"hijri":{"day":"15","month":{"number":7,"en":"Rajab"},"year":"1448"}}}
        """.trimIndent()
        val parsedHijri = com.example.data.KhatmFlowNetworkClient.parseAladhanHijri(sampleAladhan, "2026-12-24")
        assertEquals("15 Rajab 1448 AH", parsedHijri.hijriDate.formatted())
        assertEquals("2026-12-24", parsedHijri.gregorianIso)

        val sampleOverpass = """
            {
              "elements": [
                {
                  "type": "way",
                  "id": 2002,
                  "center": {"lat": 9.0350, "lon": 38.7525},
                  "tags": {"name": "Far Mosque", "addr:street": "Bole Road", "female": "yes"}
                },
                {
                  "type": "node",
                  "id": 1001,
                  "lat": 9.0200,
                  "lon": 38.7526,
                  "tags": {
                    "name": "Anwar Grand Mosque",
                    "name:ar": "جامع الأنوار",
                    "ablution": "yes",
                    "wheelchair": "yes",
                    "addr:city": "Addis Ababa"
                  }
                },
                {
                  "type": "node",
                  "id": 1001,
                  "lat": 9.0200,
                  "lon": 38.7526,
                  "tags": {"name": "Duplicate Anwar"}
                }
              ]
            }
        """.trimIndent()
        val mosques = com.example.data.OverpassMosquesRepository.parseOverpassResponse(sampleOverpass, 9.0192, 38.7525)
        assertEquals(2, mosques.size)
        assertEquals("Anwar Grand Mosque", mosques[0].name)
        assertEquals("جامع الأنوار", mosques[0].arabicName)
        assertTrue(mosques[0].hasWudu)
        assertTrue(mosques[0].wheelchairAccessible)
        assertEquals("Far Mosque", mosques[1].name)
        assertTrue(mosques[1].hasWomenSection)
        assertTrue(mosques[0].distanceMeters < mosques[1].distanceMeters)
        assertEquals(com.example.model.MosqueMapStyle.EMERALD, com.example.model.MosqueMapStyle.fromCode("EMERALD"))
    }

    @Test
    fun groupKhatmAndBackupJson_roundTripsCleanly() {
        val today = "2026-12-16"
        val plan = PacingCalculator.setManualCurrentPage(PacingCalculator.createDemoPlan(today), 45, today)
        val circle = com.example.domain.BackupAndGroupHelper.defaultSampleGroupCircle()
        val summaryText = com.example.domain.BackupAndGroupHelper.formatGroupShareText(circle)
        assertTrue(summaryText.contains("Family Ramadan Khatm"))
        assertTrue(summaryText.contains("6/30 Juz complete"))
        assertTrue(summaryText.contains("Available Juz"))

        val backup = com.example.domain.KhatmFlowBackupData(
            plan = plan,
            groupKhatm = circle,
            settings = com.example.model.AppSettings(darkModeEnabled = true, hijriOffsetDays = 1),
            simulatedDayOffset = 2
        )
        val json = com.example.domain.BackupAndGroupHelper.exportToJson(backup)
        val restored = com.example.domain.BackupAndGroupHelper.importFromJson(json).getOrThrow()

        assertEquals(45, restored.plan?.currentPage)
        assertEquals(true, restored.settings.darkModeEnabled)
        assertEquals(0, restored.settings.hijriOffsetDays)
        assertEquals(2, restored.simulatedDayOffset)
        assertEquals("Family Ramadan Khatm", restored.groupKhatm.circleName)
        assertEquals(10, restored.groupKhatm.claims.size)
    }

    @Test
    fun prayerTimesHelper_formatsCleanlyAndIdentifiesNextUpcomingPrayer() {
        assertEquals("05:18", com.example.domain.PrayerTimesHelper.cleanRawTiming("05:18 (EAT)"))
        assertEquals("05:18 AM", com.example.domain.PrayerTimesHelper.formatTo12Hour("05:18 (EAT)"))
        assertEquals("12:24 PM", com.example.domain.PrayerTimesHelper.formatTo12Hour("12:24"))
        assertEquals("06:10 PM", com.example.domain.PrayerTimesHelper.formatTo12Hour("18:10"))
        assertEquals("12:15", com.example.domain.PrayerTimesHelper.formatTo12HourNoPeriod("00:15"))
        assertEquals("05:18", com.example.domain.PrayerTimesHelper.formatTo12HourNoPeriod("05:18 (EAT)"))
        assertEquals("12:24", com.example.domain.PrayerTimesHelper.formatTo12HourNoPeriod("12:24"))
        assertEquals("03:42", com.example.domain.PrayerTimesHelper.formatTo12HourNoPeriod("15:42"))
        assertEquals("06:10", com.example.domain.PrayerTimesHelper.formatTo12HourNoPeriod("18:10"))

        val sampleTimes = com.example.domain.PrayerTimesHelper.fallbackTimingsForPreset(
            com.example.model.CityPreset.ADDIS_ABABA,
            "2026-12-16"
        ).timings24h

        // 04:30 -> FAJR
        assertEquals(
            PrayerSlot.FAJR,
            com.example.domain.PrayerTimesHelper.findNextUpcomingPrayer(sampleTimes, 4 * 60 + 30)
        )
        // 13:00 -> ASR (15:42)
        assertEquals(
            PrayerSlot.ASR,
            com.example.domain.PrayerTimesHelper.findNextUpcomingPrayer(sampleTimes, 13 * 60)
        )
        // 21:00 (after Isha 19:22) -> wraps to FAJR
        assertEquals(
            PrayerSlot.FAJR,
            com.example.domain.PrayerTimesHelper.findNextUpcomingPrayer(sampleTimes, 21 * 60)
        )

        // Multi-Khatm & Indo-Pak to Madani page mapping
        assertEquals(1, com.example.domain.PrayerTimesHelper.mapToMadaniPage(605, 604))
        assertEquals(604, com.example.domain.PrayerTimesHelper.mapToMadaniPage(540, 540))
    }

    @Test
    fun networkParsers_parseAladhanAndAlQuranPayloads() {
        val aladhanPayload = """
            {
              "code": 200,
              "data": {
                "timings": {
                  "Fajr": "05:18 (EAT)",
                  "Dhuhr": "12:24 (EAT)",
                  "Asr": "15:42 (EAT)",
                  "Maghrib": "18:10 (EAT)",
                  "Isha": "19:22 (EAT)"
                }
              }
            }
        """.trimIndent()

        val parsedTimes = com.example.data.KhatmFlowNetworkClient.parseAladhanTimings(
            rawJson = aladhanPayload,
            locationLabel = "Addis Ababa, Ethiopia",
            dateIso = "2026-12-16"
        )
        assertEquals("05:18", parsedTimes.timings24h[PrayerSlot.FAJR])
        assertEquals("19:22", parsedTimes.timings24h[PrayerSlot.ISHA])
        assertTrue(parsedTimes.isFromNetwork)

        val uthmaniPayload = """
            {
              "code": 200,
              "data": {
                "ayahs": [
                  {
                    "number": 1,
                    "text": "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ",
                    "numberInSurah": 1,
                    "surah": {
                      "number": 1,
                      "name": "سُورَةُ ٱلْفَاتِحَةِ",
                      "englishName": "Al-Faatiha"
                    }
                  }
                ]
              }
            }
        """.trimIndent()
        val englishPayload = """
            {
              "code": 200,
              "data": {
                "ayahs": [
                  {
                    "number": 1,
                    "text": "In the name of Allah, the Entirely Merciful, the Especially Merciful."
                  }
                ]
              }
            }
        """.trimIndent()

        val parsedPage = com.example.data.KhatmFlowNetworkClient.parseAlQuranPage(
            uthmaniJson = uthmaniPayload,
            englishJson = englishPayload,
            pageNumber = 1
        )
        assertEquals(1, parsedPage.pageNumber)
        assertEquals(1, parsedPage.ayahs.size)
        assertEquals("Al-Faatiha", parsedPage.ayahs[0].surahEnglishName)
        assertTrue(parsedPage.ayahs[0].englishText?.contains("Merciful") == true)
    }

    @Test
    fun liveGroupCircle_inviteCodeValidationAndShareSummary_workCorrectly() {
        val code = com.example.data.GroupKhatmFirestoreRepository.generateInviteCode()
        assertTrue(code.startsWith("KF"))
        assertEquals(8, code.length)
        assertTrue(com.example.data.GroupKhatmFirestoreRepository.isValidCircleId(code))
        assertFalse(com.example.data.GroupKhatmFirestoreRepository.isValidCircleId("ab"))
        assertFalse(com.example.data.GroupKhatmFirestoreRepository.isValidCircleId("BAD/ID"))

        val circle = com.example.domain.BackupAndGroupHelper.defaultSampleGroupCircle()
        val liveInviteSummary = com.example.domain.BackupAndGroupHelper.formatGroupShareText(
            circle = circle,
            inviteCode = "KF84M2P9"
        )
        assertTrue(liveInviteSummary.contains("Live Invite Code: KF84M2P9"))
        assertTrue(liveInviteSummary.contains("Join by Code (KF84M2P9)"))
    }

    @Test
    fun appLanguage_resolvesCodesTranslationsRtlAndBackupRoundTrip() {
        assertEquals(com.example.model.AppLanguage.ENGLISH, com.example.model.AppLanguage.fromCode("en"))
        assertEquals(com.example.model.AppLanguage.AMHARIC, com.example.model.AppLanguage.fromCode("am"))
        assertEquals(com.example.model.AppLanguage.OROMIC, com.example.model.AppLanguage.fromCode("om"))
        assertEquals(com.example.model.AppLanguage.ARABIC, com.example.model.AppLanguage.fromCode("ar"))
        assertEquals(com.example.model.AppLanguage.AMHARIC, com.example.model.AppLanguage.fromCode("unknown"))

        assertFalse(com.example.model.AppLanguage.ENGLISH.isRtl)
        assertFalse(com.example.model.AppLanguage.AMHARIC.isRtl)
        assertFalse(com.example.model.AppLanguage.OROMIC.isRtl)
        assertTrue(com.example.model.AppLanguage.ARABIC.isRtl)

        val en = com.example.ui.stringsForLanguage(com.example.model.AppLanguage.ENGLISH)
        val am = com.example.ui.stringsForLanguage(com.example.model.AppLanguage.AMHARIC)
        val om = com.example.ui.stringsForLanguage(com.example.model.AppLanguage.OROMIC)
        val ar = com.example.ui.stringsForLanguage(com.example.model.AppLanguage.ARABIC)

        assertEquals("Today", en.tabToday)
        assertEquals("ዛሬ", am.tabToday)
        assertEquals("Har'a", om.tabToday)
        assertEquals("اليوم", ar.tabToday)
        assertEquals(4, setOf(en.todaysReadingTitle, am.todaysReadingTitle, om.todaysReadingTitle, ar.todaysReadingTitle).size)

        val backup = com.example.domain.KhatmFlowBackupData(
            plan = PacingCalculator.createDemoPlan("2026-12-16"),
            groupKhatm = com.example.domain.BackupAndGroupHelper.defaultSampleGroupCircle(),
            settings = com.example.model.AppSettings(
                appLanguage = com.example.model.AppLanguage.OROMIC,
                userFirstName = "Fatima",
                notificationsEnabled = true,
                jumuahKahfReminderEnabled = true,
                missedPrayerReminderEnabled = false
            ),
            simulatedDayOffset = 0
        )
        val json = com.example.domain.BackupAndGroupHelper.exportToJson(backup)
        val restored = com.example.domain.BackupAndGroupHelper.importFromJson(json).getOrThrow()
        assertEquals(com.example.model.AppLanguage.OROMIC, restored.settings.appLanguage)
        assertEquals("Fatima", restored.settings.userFirstName)
        assertTrue(restored.settings.notificationsEnabled)
        assertTrue(restored.settings.jumuahKahfReminderEnabled)
        assertFalse(restored.settings.missedPrayerReminderEnabled)
    }

    @Test
    fun challengeEvaluator_enforcesSistersOnlyPauseAndFairPaceRanking() {
        val dayMs = 86_400_000L
        val startMs = 1_700_000_000_000L
        val endMs = startMs + 10 * dayMs // 10-day challenge, minActiveDays = 2.5

        // Sister read 400 pages across 6 active days (66.67 pages/day), paused 4 days (capped at 3.5d = 35% of 10d) -> projects to 604 pages
        val sisterInput = com.example.domain.ChallengeParticipantInput(
            uid = "u_sister",
            displayName = "Amina",
            genderRole = com.example.model.ChallengeGenderRole.SISTER,
            agreedToRules = true,
            currentPage = 400,
            autoSyncFromPlan = false,
            paused = false,
            pausedAtMillis = null,
            accumulatedPausedMillis = 4 * dayMs,
            finishedAllAtMillis = null,
            lastDeltaPages = 15,
            lastUpdateMethod = "MANUAL",
            lastUpdatedAtMillis = startMs + 6 * dayMs
        )
        // Brother tries to have accumulatedPausedMillis set (must be ignored by evaluator!)
        val brotherInput = com.example.domain.ChallengeParticipantInput(
            uid = "u_brother",
            displayName = "Yusuf",
            genderRole = com.example.model.ChallengeGenderRole.BROTHER,
            agreedToRules = true,
            currentPage = 420,
            autoSyncFromPlan = false,
            paused = true,
            pausedAtMillis = startMs + 6 * dayMs,
            accumulatedPausedMillis = 4 * dayMs,
            finishedAllAtMillis = null,
            lastDeltaPages = 15,
            lastUpdateMethod = "MANUAL",
            lastUpdatedAtMillis = startMs + 7 * dayMs
        )

        val standingsRankMode = com.example.domain.ChallengeEvaluator.evaluate(
            rawStatus = com.example.model.ChallengeStatus.ACTIVE,
            startedAtMillis = startMs,
            endsAtMillis = endMs,
            durationDays = 10,
            mushafPages = 604,
            fairPaceMode = com.example.model.ChallengeFairPaceMode.COMPETE_ON_RANK,
            participants = listOf(brotherInput, sisterInput),
            nowMillis = endMs + 1_000L // past deadline -> locks to ENDED
        )

        assertEquals(com.example.model.ChallengeStatus.ENDED, standingsRankMode.effectiveStatus)
        assertEquals(0L, standingsRankMode.remainingMillis)
        assertEquals("Amina", standingsRankMode.winner?.displayName)

        val amina = standingsRankMode.rankedParticipants.first { it.uid == "u_sister" }
        val yusuf = standingsRankMode.rankedParticipants.first { it.uid == "u_brother" }
        assertTrue(amina.paceProjectionApplied)
        assertEquals(604, amina.evaluatedPages)
        assertFalse(yusuf.paused)
        assertEquals(0.0, yusuf.excusedPausedDays, 0.001)
        assertEquals(420, yusuf.evaluatedPages)

        // Honor badge mode keeps raw page order (Yusuf 1st) and grants Amina honor badge
        val standingsHonorMode = com.example.domain.ChallengeEvaluator.evaluate(
            rawStatus = com.example.model.ChallengeStatus.ENDED,
            startedAtMillis = startMs,
            endsAtMillis = endMs,
            durationDays = 10,
            mushafPages = 604,
            fairPaceMode = com.example.model.ChallengeFairPaceMode.HONOR_BADGE,
            participants = listOf(brotherInput, sisterInput),
            nowMillis = endMs
        )
        assertEquals("Yusuf", standingsHonorMode.winner?.displayName)
        val aminaHonor = standingsHonorMode.rankedParticipants.first { it.uid == "u_sister" }
        assertTrue(aminaHonor.fairPaceHonorBadge)
    }

    @Test
    fun challengeEvaluator_antiCheatChecksWorkCleanly() {
        assertTrue(
            com.example.domain.ChallengeEvaluator.requiresSpotCheckQuiz(
                com.example.model.ChallengeAntiCheatMode.MUSHAF_SPOT_CHECK,
                previousPage = 10,
                newPage = 15
            )
        )
        assertFalse(
            com.example.domain.ChallengeEvaluator.requiresSpotCheckQuiz(
                com.example.model.ChallengeAntiCheatMode.MUSHAF_SPOT_CHECK,
                previousPage = 10,
                newPage = 14
            )
        )
        assertFalse(
            com.example.domain.ChallengeEvaluator.requiresSpotCheckQuiz(
                com.example.model.ChallengeAntiCheatMode.IN_APP_VERIFIED,
                previousPage = 10,
                newPage = 50
            )
        )

        val now = 1_700_000_000_000L
        assertTrue(com.example.domain.ChallengeEvaluator.isJumpTooFast(10, 75, now - 3_600_000L, now))
        assertTrue(com.example.domain.ChallengeEvaluator.isJumpTooFast(10, 45, now - 5 * 60_000L, now))
        assertFalse(com.example.domain.ChallengeEvaluator.isJumpTooFast(10, 25, now - 3_600_000L, now))
    }

    @Test
    fun quranSpotCheckAndReadingCoach_localizeAndGenerateQuestionsCleanly() {
        assertEquals(293, com.example.domain.QuranSpotCheckCatalog.SURAH_AL_KAHF_START_PAGE)
        assertEquals(304, com.example.domain.QuranSpotCheckCatalog.SURAH_AL_KAHF_END_PAGE)

        val kahfQ = com.example.domain.QuranSpotCheckCatalog.generateSpotCheckQuestion(
            enteredPage = 295,
            challengeMushafPages = 604
        )
        assertEquals(18, kahfQ.correctSurah.number)
        assertEquals("Al-Kahf", kahfQ.correctSurah.englishName)
        assertEquals(4, kahfQ.options.size)
        assertEquals(4, kahfQ.options.distinctBy { it.number }.size)
        assertTrue(kahfQ.options.any { it.number == 18 })

        val today = "2026-12-16"
        val plan = PacingCalculator.createDemoPlan(today)
        val summary = PacingCalculator.calculateSummary(plan, today)
        val sampleTimes = com.example.domain.PrayerTimesHelper.fallbackTimingsForPreset(
            com.example.model.CityPreset.ADDIS_ABABA,
            today
        ).timings24h
        val missed = com.example.domain.ReadingCoachHelper.missedPrayersSoFarToday(
            plan = plan,
            prayerTimes = com.example.model.PrayerTimesCache(
                locationLabel = "Addis Ababa",
                dateIso = today,
                timings24h = sampleTimes
            ),
            nowMinutes = 16 * 60 + 15 // after Fajr, Dhuhr, Asr + 25m
        )
        assertTrue(missed.contains(PrayerSlot.FAJR))
        assertTrue(missed.contains(PrayerSlot.DHUHR))
        assertTrue(missed.contains(PrayerSlot.ASR))
        assertFalse(missed.contains(PrayerSlot.MAGHRIB))

        val pausedMissed = com.example.domain.ReadingCoachHelper.missedPrayersSoFarToday(
            plan = plan.copy(isPaused = true),
            prayerTimes = com.example.model.PrayerTimesCache(
                locationLabel = "Addis Ababa",
                dateIso = today,
                timings24h = sampleTimes
            ),
            nowMinutes = 16 * 60 + 15
        )
        assertTrue(pausedMissed.isEmpty())

        val bannerFridayEn = com.example.domain.ReadingCoachHelper.buildTodayCoachBanner(
            language = com.example.model.AppLanguage.ENGLISH,
            firstName = "bilal",
            summary = summary,
            missedPrayers = missed,
            isFridayToday = true
        )
        assertTrue(bannerFridayEn.greeting.contains("Assalamu Alaikum, bilal"))
        assertTrue(bannerFridayEn.isFridayKahf)
        assertTrue(bannerFridayEn.message.contains("Surah Al-Kahf"))

        val bannerAr = com.example.domain.ReadingCoachHelper.buildTodayCoachBanner(
            language = com.example.model.AppLanguage.ARABIC,
            firstName = "سارة",
            summary = summary,
            missedPrayers = listOf(PrayerSlot.ASR),
            isFridayToday = false
        )
        assertTrue(bannerAr.greeting.contains("السلام عليكم"))
        assertTrue(bannerAr.greeting.contains("سارة"))
        assertTrue(bannerAr.message.contains("العصر"))

        val sampleCircle = com.example.data.LiveGroupCircle(
            id = "KF123456",
            circleName = "Test Family",
            challengeDurationDays = 30,
            challengeMushafPages = 604
        )
        com.example.model.AppLanguage.entries.forEach { lang ->
            val rules = com.example.ui.buildLocalizedChallengeRules(sampleCircle, lang)
            assertEquals(6, rules.size)
            assertTrue(rules.all { it.title.isNotBlank() && it.body.isNotBlank() })
        }
    }

    @Test
    fun bundledOfflineQuran_hasAll604Pages114SurahsAndCleanBismillah() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val index = context.assets.open(com.example.data.BundledQuranRepository.ASSET_NAME).use { stream ->
            com.example.data.BundledQuranRepository.parseJsonStream(stream)
        }
        assertEquals(604, index.pages.size)
        assertEquals(114, index.surahStartPages.size)
        assertEquals(30, index.juzStartPages.size)
        assertEquals(293, index.startPageForSurah(18))
        assertTrue(index.surahsOnPage(293).contains(18))
        assertTrue(index.surahsInJuz(30).contains(114))

        val page1First = index.getPage(1)?.ayahs?.first()
        assertTrue(page1First != null)
        assertFalse(page1First!!.arabicText.startsWith("\uFEFF"))

        // Surah 2 verse 1 should strip Bismillah prefix for Mushaf display
        val baqarahFirst = index.getPage(2)?.ayahs?.first()
        assertTrue(baqarahFirst != null)
        val strippedBaqarah = com.example.data.BundledQuranRepository.stripLeadingBismillahForMushaf(
            surahNumber = baqarahFirst!!.surahNumber,
            numberInSurah = baqarahFirst.numberInSurah,
            rawArabicText = baqarahFirst.arabicText
        )
        assertFalse(strippedBaqarah.startsWith(com.example.data.BundledQuranRepository.BISMILLAH_DISPLAY))
        assertTrue(strippedBaqarah.isNotBlank())

        // Surah 1 verse 1 keeps Bismillah as Ayah 1
        val fatihaStripped = com.example.data.BundledQuranRepository.stripLeadingBismillahForMushaf(
            surahNumber = 1,
            numberInSurah = 1,
            rawArabicText = page1First.arabicText
        )
        assertTrue(fatihaStripped.startsWith(com.example.data.BundledQuranRepository.BISMILLAH_DISPLAY))

        // Arabic-Indic digit conversion
        assertEquals("٦٠٤", com.example.data.BundledQuranRepository.toArabicIndicDigits(604))
    }

    @Test
    fun reciterCatalogAndReaderSettingsBackup_workCorrectly() {
        val defaultReciter = com.example.audio.ReciterCatalog.findById("alzain")
        assertEquals("alzain", defaultReciter.id)
        assertTrue(defaultReciter.isFeatured)
        assertTrue(defaultReciter.buildSurahUrl(18).endsWith("018.mp3"))
        assertEquals(5, com.example.audio.ReciterCatalog.reciters.size)

        val noreen = com.example.audio.ReciterCatalog.findById("noreen")
        assertEquals("noreen", noreen.id)
        assertTrue(noreen.isFeatured)
        assertTrue(noreen.buildSurahUrl(18).endsWith("noreen-siddiq/r1/018.mp3"))

        val backup = com.example.domain.KhatmFlowBackupData(
            plan = PacingCalculator.createDemoPlan("2026-12-16"),
            groupKhatm = com.example.domain.BackupAndGroupHelper.defaultSampleGroupCircle(),
            settings = com.example.model.AppSettings(
                readerDisplayMode = com.example.model.ReaderDisplayMode.AYAH_CARDS,
                mushafZoomScale = 1.45f,
                mushafPageTint = com.example.model.MushafPageTint.NIGHT,
                selectedReciterId = "noreen",
                tefsirLanguage = com.example.model.TefsirLanguage.AMHARIC,
                arabicFont = com.example.model.ArabicFontOption.SCHEHERAZADE_NEW,
                arabicFontSizeSp = 28f,
                tefsirFontSizeSp = 17f,
                autoScrollSpeedLevel = 11
            ),
            simulatedDayOffset = 0
        )
        val json = com.example.domain.BackupAndGroupHelper.exportToJson(backup)
        val restored = com.example.domain.BackupAndGroupHelper.importFromJson(json).getOrThrow()
        assertEquals(com.example.model.ReaderDisplayMode.AYAH_CARDS, restored.settings.readerDisplayMode)
        assertEquals(1.45f, restored.settings.mushafZoomScale, 0.01f)
        assertEquals(com.example.model.MushafPageTint.NIGHT, restored.settings.mushafPageTint)
        assertEquals("noreen", restored.settings.selectedReciterId)
        assertEquals(com.example.model.TefsirLanguage.AMHARIC, restored.settings.tefsirLanguage)
        assertEquals(com.example.model.ArabicFontOption.SCHEHERAZADE_NEW, restored.settings.arabicFont)
        assertEquals(28f, restored.settings.arabicFontSizeSp, 0.01f)
        assertEquals(17f, restored.settings.tefsirFontSizeSp, 0.01f)
        assertEquals(11, restored.settings.autoScrollSpeedLevel)
    }

    @Test
    fun bundledAmharicTefsir_andAudioRangeQueue_workCorrectly() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val amMap = context.assets.open(com.example.data.TefsirRepository.AMHARIC_ASSET_NAME).use { stream ->
            com.example.data.TefsirRepository.parseCompactJsonMap(stream)
        }
        assertEquals(6236, amMap.size)
        assertTrue(!amMap["1:1"].isNullOrBlank())
        assertTrue(!amMap["18:1"].isNullOrBlank())

        val queue = com.example.ui.QuranAudioViewModel.buildSurahRangeQueue(
            startSurah = 1,
            endSurah = 3,
            repeatSurahCount = 2,
            repeatSelectionCount = 2
        )
        assertEquals(listOf(1, 1, 2, 2, 3, 3, 1, 1, 2, 2, 3, 3), queue)
    }

    @Test
    fun audioScrubHelpers_formatAndClampSafely() {
        assertEquals("0:00", com.example.ui.formatAudioTimeMs(0L))
        assertEquals("0:00", com.example.ui.formatAudioTimeMs(-5_000L))
        assertEquals("1:05", com.example.ui.formatAudioTimeMs(65_000L))
        assertEquals("1:01:01", com.example.ui.formatAudioTimeMs(3_661_000L))

        assertEquals(0L, com.example.ui.clampSeekPositionMs(-10_000L, 120_000L))
        assertEquals(45_000L, com.example.ui.clampSeekPositionMs(45_000L, 120_000L))
        assertEquals(120_000L, com.example.ui.clampSeekPositionMs(180_000L, 120_000L))
        assertEquals(0L, com.example.ui.clampSeekPositionMs(30_000L, 0L))
        assertEquals(0L, com.example.ui.clampSeekPositionMs(30_000L, -100L))
    }

    @Test
    fun bundledOfflineReciterAudio_assetsAndResolverWorkCorrectly() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val noreen = com.example.audio.ReciterCatalog.findById("noreen")
        val alafasy = com.example.audio.ReciterCatalog.findById("alafasy")
        val alzain = com.example.audio.ReciterCatalog.findById("alzain")

        val expectedSurahs = setOf(1) + (67..114).toSet()
        assertEquals(expectedSurahs, noreen.bundledOfflineSurahs)
        assertEquals(expectedSurahs, alafasy.bundledOfflineSurahs)
        assertTrue(alzain.bundledOfflineSurahs.isEmpty())

        // Verify all 98 bundled .ogg files exist in Android AssetManager and are non-empty
        for (reciter in listOf(noreen, alafasy)) {
            for (surah in expectedSurahs) {
                val assetPath = reciter.bundledAssetPath(surah)!!
                val bytes = context.assets.open(assetPath).use { it.readBytes() }
                assertTrue("Expected non-empty asset $assetPath", bytes.size > 4000)
            }
        }

        // Source priority: LocalDownload -> BundledAsset -> OnlineStream
        assertTrue(
            com.example.audio.ReciterCatalog.resolveAudioSource(noreen, 67, "/data/067.mp3")
                is com.example.audio.ResolvedAudioSource.LocalDownload
        )
        val bundledRes = com.example.audio.ReciterCatalog.resolveAudioSource(noreen, 67, null)
        assertTrue(bundledRes is com.example.audio.ResolvedAudioSource.BundledAsset)
        assertEquals("asset:///quran_audio/noreen/067.ogg", (bundledRes as com.example.audio.ResolvedAudioSource.BundledAsset).assetUri)
        assertTrue(
            com.example.audio.ReciterCatalog.resolveAudioSource(noreen, 18, null)
                is com.example.audio.ResolvedAudioSource.OnlineStream
        )
        assertTrue(
            com.example.audio.ReciterCatalog.resolveAudioSource(alzain, 67, null)
                is com.example.audio.ResolvedAudioSource.OnlineStream
        )

        // Batch download skips built-in and already-downloaded Surahs
        val targets = com.example.audio.OfflineAudioDownloadManager.filterDownloadTargets(
            reciter = alafasy,
            requestedSurahs = listOf(1, 65, 66, 67, 68, 114),
            alreadyDownloaded = setOf(65)
        )
        assertEquals(listOf(66), targets)

        // Storage snapshot counts built-in Surahs as offline-available without marking them deletable
        val snapshot = com.example.audio.OfflineAudioStorageSnapshot(
            downloadedByReciter = mapOf("noreen" to mapOf(18 to 10_000_000L))
        )
        assertTrue(snapshot.isOfflineAvailable("noreen", 1))
        assertTrue(snapshot.isOfflineAvailable("noreen", 18))
        assertFalse(snapshot.isOfflineAvailable("noreen", 19))
        assertEquals(50, snapshot.offlineSurahs("noreen").size)
        assertEquals(setOf(18), snapshot.downloadedSurahs("noreen"))
    }

    @Test
    fun tajweedHelper_preservesExactArabicTextAndProducesRealRuleSpans() {
        val sampleAyah = "أَرَءَيْتَ ٱلَّذِى يُكَذِّبُ بِٱلدِّينِ فَوَيْلٌ لِّلْمُصَلِّينَ ٱلَّذِينَ هُمْ عَن صَلَاتِهِمْ سَاهُونَ ٱلَّذِينَ هُمْ يُرَآءُونَ"
        val lightAnnotated = com.example.ui.TajweedHelper.annotateTajweed(sampleAyah, isDark = false)
        val darkAnnotated = com.example.ui.TajweedHelper.annotateTajweed(sampleAyah, isDark = true)

        assertEquals(sampleAyah, lightAnnotated.text)
        assertEquals(sampleAyah, darkAnnotated.text)
        assertTrue("Expected Tajweed color spans on Surah Al-Ma'un text", lightAnnotated.spanStyles.isNotEmpty())
        assertEquals(lightAnnotated.spanStyles.size, darkAnnotated.spanStyles.size)

        // Verify Ghunnah / Qalqalah / Madd / Waqf rules trigger on authentic Arabic examples
        val qalqalahSample = "لَمْ يَلِدْ وَلَمْ يُولَدْ ۚ إِنَّ شَانِئَكَ"
        val qAnnotated = com.example.ui.TajweedHelper.annotateTajweed(qalqalahSample, isDark = false)
        assertEquals(qalqalahSample, qAnnotated.text)
        assertTrue("Expected >= 4 Tajweed spans (2 Qalqalah + Waqf + Ghunnah), got ${qAnnotated.spanStyles.size}", qAnnotated.spanStyles.size >= 4)
    }

    @Test
    fun mushafType_hizbBoundaries_andBackupRoundTrip_workCorrectly() {
        val context = org.robolectric.RuntimeEnvironment.getApplication()
        val index = context.assets.open(com.example.data.BundledQuranRepository.ASSET_NAME).use {
            com.example.data.BundledQuranRepository.parseJsonStream(it)
        }

        // Hizb 1..60 start pages must be strictly non-decreasing within 1..604
        var prev = 0
        for (hizb in 1..60) {
            val start = index.startPageForHizb(hizb)
            assertTrue("Hizb $hizb start $start out of bounds", start in 1..604)
            assertTrue("Hizb $hizb start $start < prev $prev", start >= prev)
            assertEquals(hizb, index.hizbForPage(start).coerceIn(1, 60))
            prev = start
        }
        assertEquals(1, index.startPageForHizb(1))
        assertEquals(1, index.hizbForPage(1))
        assertEquals(60, index.hizbForPage(604))

        // Backup round-trip for new settings
        val backup = com.example.domain.KhatmFlowBackupData(
            plan = PacingCalculator.createDemoPlan("2026-12-16"),
            groupKhatm = com.example.domain.BackupAndGroupHelper.defaultSampleGroupCircle(),
            settings = com.example.model.AppSettings(
                mushafType = com.example.model.MushafType.MADANI_TAJWEED,
                readerViewUnit = com.example.model.ReaderViewUnit.HIZB,
                showArabicText = true,
                showTranslationText = true,
                showTafsirText = true,
                tajweedEnabled = true
            ),
            simulatedDayOffset = 0
        )
        val json = com.example.domain.BackupAndGroupHelper.exportToJson(backup)
        val restored = com.example.domain.BackupAndGroupHelper.importFromJson(json).getOrThrow()
        assertEquals(com.example.model.MushafType.MADANI_TAJWEED, restored.settings.mushafType)
        assertEquals(com.example.model.ReaderViewUnit.HIZB, restored.settings.readerViewUnit)
        assertTrue(restored.settings.showArabicText)
        assertTrue(restored.settings.showTranslationText)
        assertTrue(restored.settings.showTafsirText)
        assertTrue(restored.settings.tajweedEnabled)
    }

    @Test
    fun allEightMushafEditions_urlsPreviewsAndMapping_workCorrectly() {
        val entries = com.example.model.MushafType.entries
        assertEquals(8, entries.size)
        assertEquals(8, entries.map { it.code }.distinct().size)

        entries.forEach { edition ->
            assertTrue("Blank displayName for ${edition.code}", edition.displayName.isNotBlank())
            assertTrue("Blank subtitle for ${edition.code}", edition.subtitle.isNotBlank())
            assertTrue("Invalid totalPages for ${edition.code}", edition.totalPages in 500..610)
            if (edition == com.example.model.MushafType.UNICODE_TEXT) {
                assertFalse(edition.isScannedEdition)
                assertEquals(null, edition.pageUrlFor(1))
                assertEquals(null, com.example.ui.mushafPreviewDrawableFor(edition))
            } else {
                assertTrue("Expected scanned edition: ${edition.code}", edition.isScannedEdition)
                val firstUrl = edition.pageUrlFor(1)
                val lastUrl = edition.pageUrlFor(edition.totalPages)
                assertTrue("Expected https first URL for ${edition.code}: $firstUrl", firstUrl?.startsWith("https://") == true)
                assertTrue("Expected https last URL for ${edition.code}: $lastUrl", lastUrl?.startsWith("https://") == true)
                assertTrue("Expected bundled preview drawable for ${edition.code}", com.example.ui.mushafPreviewDrawableFor(edition) != null)
            }

            // Bounds checks for madani <-> edition page mapping
            assertEquals(1, edition.mapFromMadaniPage(1))
            assertEquals(edition.totalPages, edition.mapFromMadaniPage(604))
            assertEquals(1, edition.mapToMadaniPage(1))
            assertEquals(604, edition.mapToMadaniPage(edition.totalPages))
            for (madani in listOf(1, 20, 150, 293, 450, 604)) {
                val mapped = edition.mapFromMadaniPage(madani)
                assertTrue("Mapped $mapped out of bounds for ${edition.code}", mapped in 1..edition.totalPages)
                val back = edition.mapToMadaniPage(mapped)
                assertTrue("Reverse mapped $back out of bounds for ${edition.code}", back in 1..604)
            }
        }

        // Exact ordered 8 Mushaf editions matching the reference screenshot
        assertEquals(
            listOf(
                "Mushaf Unicode Text",
                "Classic Madani Mushaf",
                "Naskh (Indopak)",
                "Madani Mushaf with Tajweed",
                "Madani Mushaf (1440)",
                "Warsh",
                "Qaloon",
                "Shemerly"
            ),
            entries.map { it.displayName }
        )
        assertTrue(com.example.model.MushafType.MADANI_1440.subtitle.contains("Hijri 1440"))
        assertEquals(
            "Important Note: This version is for those who read the riwaya of Warsh. If you don't understand what it means, please download Madani/Naskh Indopak mushaf instead.",
            com.example.model.MushafType.WARSH.subtitle
        )
        assertEquals(
            "Important Note: This version is for those who read the riwaya of Qaloon. If you don't understand what it means, please download Madani/Naskh Indopak mushaf instead.",
            com.example.model.MushafType.QALOON.subtitle
        )
        assertEquals(
            "Shemerly print, popular in Egypt and a few other countries.",
            com.example.model.MushafType.SHEMERLY.subtitle
        )

        // Quick-jump chip labels must be unique and numbered 1..8
        val chipLabels = entries.map { com.example.ui.mushafShortChipLabel(it) }
        assertEquals(8, chipLabels.distinct().size)
        chipLabels.forEachIndexed { idx, label ->
            assertTrue("Expected chip label '$label' to start with '${idx + 1}. '", label.startsWith("${idx + 1}. "))
        }
        assertEquals("1. Unicode", chipLabels.first())
        assertEquals("8. Shemerly", chipLabels.last())

        // IndoPak v2 release serves 548 pages numbered 002.webp..549.webp
        assertTrue(com.example.model.MushafType.INDOPAK_NASKH.pageUrlFor(1)!!.endsWith("/002.webp"))
        assertTrue(com.example.model.MushafType.INDOPAK_NASKH.pageUrlFor(548)!!.endsWith("/549.webp"))

        // Shemerly has 522 pages on Archive.org
        assertEquals(522, com.example.model.MushafType.SHEMERLY.totalPages)
        assertTrue(com.example.model.MushafType.SHEMERLY.pageUrlFor(522)!!.endsWith("/522.png"))

        // Backup round-trips for newly added Warsh and Qaloon riwayas
        listOf(com.example.model.MushafType.WARSH, com.example.model.MushafType.QALOON).forEach { riwaya ->
            val backup = com.example.domain.KhatmFlowBackupData(
                plan = PacingCalculator.createDemoPlan("2026-12-16"),
                groupKhatm = com.example.domain.BackupAndGroupHelper.defaultSampleGroupCircle(),
                settings = com.example.model.AppSettings(mushafType = riwaya),
                simulatedDayOffset = 0
            )
            val json = com.example.domain.BackupAndGroupHelper.exportToJson(backup)
            val restored = com.example.domain.BackupAndGroupHelper.importFromJson(json).getOrThrow()
            assertEquals(riwaya, restored.settings.mushafType)
        }
    }

    @Test
    fun expandedQuranFontsAndEditionVisuals_areDistinctAndValid() {
        val fonts = com.example.model.ArabicFontOption.entries
        assertEquals(11, fonts.size)
        assertEquals(11, fonts.map { it.displayName }.distinct().size)
        assertEquals(11, fonts.map { it.styleTag }.distinct().size)
        fonts.forEach { font ->
            assertTrue("Sample text blank for ${font.name}", font.sampleText.isNotBlank())
            assertTrue("Line height multiplier out of range for ${font.name}", font.lineHeightMultiplier in 2.0f..3.0f)
            // Confirm Compose FontFamily mapping succeeds for every option
            com.example.ui.theme.arabicFontFamilyFor(font)
        }
        assertTrue(
            com.example.model.ArabicFontOption.NOTO_NASTALIQ_URDU.lineHeightMultiplier >
                com.example.model.ArabicFontOption.AMIRI.lineHeightMultiplier
        )

        // Confirm screenshot-matched key edition colors
        val madani1440 = com.example.ui.mushafEditionVisualsFor(com.example.model.MushafType.MADANI_1440, isDark = false)
        assertTrue("Madani 1440 banner outer should be turquoise/cyan", madani1440.bannerOuter.blue > madani1440.bannerOuter.red)
        assertTrue("Madani 1440 accent should be pink/rose", madani1440.bannerAccent.red > madani1440.bannerAccent.green)

        val unicodeVisuals = com.example.ui.mushafEditionVisualsFor(com.example.model.MushafType.UNICODE_TEXT, isDark = false)
        assertTrue("Unicode verse marker should be soft green", unicodeVisuals.verseMarkerBg.green > unicodeVisuals.verseMarkerBg.red)

        // Backup round-trip for a newly added Quranic font
        val backup = com.example.domain.KhatmFlowBackupData(
            plan = PacingCalculator.createDemoPlan("2026-12-16"),
            groupKhatm = com.example.domain.BackupAndGroupHelper.defaultSampleGroupCircle(),
            settings = com.example.model.AppSettings(arabicFont = com.example.model.ArabicFontOption.AMIRI_QURAN),
            simulatedDayOffset = 0
        )
        val restored = com.example.domain.BackupAndGroupHelper.importFromJson(
            com.example.domain.BackupAndGroupHelper.exportToJson(backup)
        ).getOrThrow()
        assertEquals(com.example.model.ArabicFontOption.AMIRI_QURAN, restored.settings.arabicFont)
    }

    @Test
    fun mushafPageRepository_recolorsMadani1440AndIndoPakWithoutTouchingInkOrPaper() {
        val black = 0xFF000000.toInt()
        val white = 0xFFFFFFFF.toInt()
        val gold = 0xFFC8A040.toInt()
        val lavender = 0xFF9A78C8.toInt()
        val teal = 0xFF20889A.toInt()

        // Ink and paper must remain untouched
        assertEquals(black, com.example.data.MushafPageRepository.recolorPixelForEdition(black, com.example.model.MushafType.MADANI_1440))
        assertEquals(white, com.example.data.MushafPageRepository.recolorPixelForEdition(white, com.example.model.MushafType.MADANI_1440))
        assertEquals(black, com.example.data.MushafPageRepository.recolorPixelForEdition(black, com.example.model.MushafType.INDOPAK_NASKH))
        assertEquals(white, com.example.data.MushafPageRepository.recolorPixelForEdition(white, com.example.model.MushafType.INDOPAK_NASKH))

        // Madani 1440: gold frame -> turquoise/cyan (blue > red), lavender floral -> rose/pink (red > green)
        val madaniFrame = com.example.data.MushafPageRepository.recolorPixelForEdition(gold, com.example.model.MushafType.MADANI_1440)
        val mfR = (madaniFrame ushr 16) and 0xFF
        val mfB = madaniFrame and 0xFF
        assertTrue("Expected Madani 1440 frame to shift cyan (b > r), got r=$mfR b=$mfB", mfB > mfR)

        val madaniFloral = com.example.data.MushafPageRepository.recolorPixelForEdition(lavender, com.example.model.MushafType.MADANI_1440)
        val mflR = (madaniFloral ushr 16) and 0xFF
        val mflG = (madaniFloral ushr 8) and 0xFF
        assertTrue("Expected Madani 1440 floral to shift rose/pink (r > g), got r=$mflR g=$mflG", mflR > mflG)

        // IndoPak Naskh: cyan/teal border -> warm olive-gold (red > blue)
        val indopakBorder = com.example.data.MushafPageRepository.recolorPixelForEdition(teal, com.example.model.MushafType.INDOPAK_NASKH)
        val ibR = (indopakBorder ushr 16) and 0xFF
        val ibB = indopakBorder and 0xFF
        assertTrue("Expected IndoPak border to shift olive-gold (r > b), got r=$ibR b=$ibB", ibR > ibB)

        // Other editions leave pixels untouched
        assertEquals(gold, com.example.data.MushafPageRepository.recolorPixelForEdition(gold, com.example.model.MushafType.MADANI_TAJWEED))
        assertEquals(teal, com.example.data.MushafPageRepository.recolorPixelForEdition(teal, com.example.model.MushafType.UNICODE_TEXT))
    }

    @Test
    fun notificationsInboxAndFiveDailyReminders_workAcrossLanguagesAndBackup() {
        val items = com.example.domain.KhatmNotificationCatalog.buildNotifications(
            language = com.example.model.AppLanguage.ENGLISH,
            ramadanCountdownDays = 46,
            isFridayToday = true,
            completedPrayersToday = 2,
            fiveDailyEnabled = true,
            currentDateLabel = "2026 M12 24"
        )
        assertTrue("Expected >= 20 notification items, got ${items.size}", items.size >= 20)
        assertEquals(items.size, items.map { it.id }.distinct().size)
        assertTrue(items.any { it.id == "daily_5x_reading_checkin" && it.title.contains("2/5") })
        assertTrue(items.any { it.id == "jumuah_kahf_live" && it.targetPage == 293 })
        items.forEach { item ->
            assertTrue("Blank title for ${item.id}", item.title.isNotBlank())
            assertTrue("Blank button for ${item.id}", item.buttonLabel.isNotBlank())
            assertTrue("Blank date for ${item.id}", item.dateLabel.isNotBlank())
            if (item.action == com.example.model.KhatmNotificationAction.OPEN_GUIDE) {
                assertTrue("Blank guideHeading for ${item.id}", !item.guideHeading.isNullOrBlank())
                assertTrue("Blank guideBody for ${item.id}", !item.guideBody.isNullOrBlank())
            }
            if (item.action == com.example.model.KhatmNotificationAction.OPEN_SURAH_PAGE) {
                assertTrue("Invalid targetPage for ${item.id}", (item.targetPage ?: 0) in 1..604)
            }
        }

        // 5x daily prayer reminder schedule: +10 min after each prayer start, defaults when null
        val defaults = com.example.domain.KhatmNotificationCatalog.buildFiveDailyReminderTimes(null)
        assertEquals(5, defaults.size)
        val cache = com.example.model.PrayerTimesCache(
            locationLabel = "Addis Ababa",
            dateIso = "2026-12-24",
            timings24h = mapOf(
                PrayerSlot.FAJR to "05:18",
                PrayerSlot.DHUHR to "12:24",
                PrayerSlot.ASR to "15:42",
                PrayerSlot.MAGHRIB to "18:10",
                PrayerSlot.ISHA to "23:55"
            )
        )
        val shifted = com.example.domain.KhatmNotificationCatalog.buildFiveDailyReminderTimes(cache)
        assertEquals(5 to 28, shifted[PrayerSlot.FAJR])
        assertEquals(12 to 34, shifted[PrayerSlot.DHUHR])
        assertEquals(15 to 52, shifted[PrayerSlot.ASR])
        assertEquals(18 to 20, shifted[PrayerSlot.MAGHRIB])
        assertEquals(0 to 5, shifted[PrayerSlot.ISHA])

        // Round-trip alarm action kinds & localized copy for all 4 languages
        PrayerSlot.entries.forEach { slot ->
            val kind = com.example.notifications.KhatmNotificationHelper.kindForPrayerSlot(slot)
            assertEquals(slot, com.example.notifications.KhatmNotificationHelper.prayerSlotForKind(kind))
            com.example.model.AppLanguage.entries.forEach { lang ->
                val (title, body) = com.example.domain.ReadingCoachHelper.buildPrayerSlotNotificationCopy(
                    language = lang,
                    firstName = "Amina",
                    slot = slot,
                    pagesRangeLabel = "1–4",
                    completedCount = 3
                )
                assertTrue(title.isNotBlank() && body.contains("3/5"))
            }
        }

        // Backup round-trips fiveDailyRemindersEnabled = false
        val backup = com.example.domain.KhatmFlowBackupData(
            plan = PacingCalculator.createDemoPlan("2026-12-24"),
            groupKhatm = com.example.domain.BackupAndGroupHelper.defaultSampleGroupCircle(),
            settings = com.example.model.AppSettings(fiveDailyRemindersEnabled = false),
            simulatedDayOffset = 0
        )
        val restored = com.example.domain.BackupAndGroupHelper.importFromJson(
            com.example.domain.BackupAndGroupHelper.exportToJson(backup)
        ).getOrThrow()
        assertFalse(restored.settings.fiveDailyRemindersEnabled)
    }

    @Test
    fun amharicDefaultLanguage_andTefsirDefault_areAmharic() {
        assertEquals(com.example.model.AppLanguage.AMHARIC, com.example.model.AppLanguage.fromCode(null))
        assertEquals(com.example.model.AppLanguage.AMHARIC, com.example.model.AppLanguage.fromCode(""))
        assertEquals(com.example.model.AppLanguage.AMHARIC, com.example.model.AppSettings().appLanguage)
        assertEquals(com.example.model.TefsirLanguage.AMHARIC, com.example.model.TefsirLanguage.fromCode(null))
        assertEquals(com.example.model.TefsirLanguage.AMHARIC, com.example.model.AppSettings().tefsirLanguage)
        // Explicit English remains preserved when requested
        assertEquals(com.example.model.AppLanguage.ENGLISH, com.example.model.AppLanguage.fromCode("en"))
    }

    @Test
    fun qiblaCalculator_computesAccurateBearingAndDistance() {
        // Addis Ababa (9.03, 38.74) -> Makkah (21.4225, 39.8262): ~4.8° N, ~1,383 km
        val addisBearing = com.example.domain.QiblaCalculator.bearingDegreesFromNorth(9.03, 38.74)
        val addisDist = com.example.domain.QiblaCalculator.distanceToKaabaKm(9.03, 38.74)
        assertTrue("Expected Addis bearing ~4..8 deg, got $addisBearing", addisBearing in 3.0..9.0)
        assertTrue("Expected Addis distance ~1370..1400 km, got $addisDist", addisDist in 1360.0..1410.0)
        assertEquals("N", com.example.domain.QiblaCalculator.cardinalDirectionLabel(addisBearing))

        // London (51.5074, -0.1278) -> Makkah: ~119° SE
        val londonBearing = com.example.domain.QiblaCalculator.bearingDegreesFromNorth(51.5074, -0.1278)
        assertTrue("Expected London bearing ~115..123 deg, got $londonBearing", londonBearing in 115.0..123.0)
        assertEquals("SE", com.example.domain.QiblaCalculator.cardinalDirectionLabel(londonBearing))

        // Wrap-around relative angle (-180..180]
        val delta = com.example.domain.QiblaCalculator.relativeQiblaAngle(355f, 5.0)
        assertTrue("Expected shortest positive turn +10 deg, got $delta", kotlin.math.abs(delta - 10f) < 0.01f)
    }

    @Test
    fun duaDhikrCatalog_coversAll11CategoriesAndSearchWorks() {
        val categories = com.example.data.DuaCategory.entries
        assertEquals(11, categories.size)
        categories.forEach { cat ->
            val count = com.example.data.DuaDhikrCatalog.itemsForCategory(cat).size
            assertTrue("Expected at least 1 dua in ${cat.name}", count >= 1)
        }
        assertTrue(com.example.data.DuaDhikrCatalog.search("Kursi").isNotEmpty())
        assertTrue(com.example.data.DuaDhikrCatalog.search("ሶላት").isNotEmpty())
    }

    @Test
    fun readingBookmarkCodec_roundTripsPrayerSlotBookmarksAndRecentReads() {
        val bookmarks = listOf(
            com.example.domain.ReadingBookmark(
                id = com.example.domain.ReadingBookmarkCodec.bookmarkIdForSlot(PrayerSlot.FAJR),
                label = "Fajr Reading • p. 4",
                prayerSlot = PrayerSlot.FAJR,
                madaniPage = 4,
                displayPage = 4,
                surahNumber = 2,
                ayahNumber = null,
                updatedAtMillis = 2000L
            ),
            com.example.domain.ReadingBookmark(
                id = com.example.domain.ReadingBookmarkCodec.bookmarkIdForAyah(42, 2, 255),
                label = "Al-Baqarah : 255",
                prayerSlot = null,
                madaniPage = 42,
                displayPage = 42,
                surahNumber = 2,
                ayahNumber = 255,
                updatedAtMillis = 1000L
            )
        )
        val decoded = com.example.domain.ReadingBookmarkCodec.decodeBookmarks(
            com.example.domain.ReadingBookmarkCodec.encodeBookmarks(bookmarks)
        )
        assertEquals(2, decoded.size)
        assertEquals(PrayerSlot.FAJR, decoded[0].prayerSlot)
        assertEquals(4, decoded[0].madaniPage)
        assertEquals(255, decoded[1].ayahNumber)

        val recent = listOf(
            com.example.domain.RecentReadEntry(293, 18, "Al-Kahf", 5000L)
        )
        val decodedRecent = com.example.domain.ReadingBookmarkCodec.decodeRecentReads(
            com.example.domain.ReadingBookmarkCodec.encodeRecentReads(recent)
        )
        assertEquals(1, decodedRecent.size)
        assertEquals("Al-Kahf", decodedRecent[0].surahEnglishName)
    }

    @Test
    fun overpassQuery_includesMultipleMosqueTagsAndNominatimFallbackParsesCleanly() {
        val query = com.example.data.OverpassMosquesRepository.buildOverpassQuery(9.0192, 38.7525, 3000)
        assertTrue(query.contains("\"religion\"=\"muslim\""))
        assertTrue(query.contains("\"building\"=\"mosque\""))
        assertTrue(query.contains("\"amenity\"=\"mosque\""))

        val nominatimUrl = com.example.data.OverpassMosquesRepository.buildNominatimSearchUrl(9.0192, 38.7525, 3000, "mosque")
        assertTrue(nominatimUrl.contains("nominatim.openstreetmap.org/search"))
        assertTrue(nominatimUrl.contains("bounded=1"))

        val sampleNominatim = """
            [
              {
                "osm_type": "way",
                "osm_id": 2002,
                "lat": "9.0300",
                "lon": "38.7600",
                "name": "Bole Mosque",
                "display_name": "Bole Mosque, Bole, Addis Ababa, Ethiopia",
                "namedetails": {"name:ar": "مسجد بولي"},
                "address": {"road": "Bole Road", "city": "Addis Ababa"},
                "extratags": {"ablution": "yes", "wheelchair": "yes"}
              },
              {
                "osm_type": "node",
                "osm_id": 2001,
                "lat": "9.0200",
                "lon": "38.7530",
                "name": "Anwar Mosque",
                "display_name": "Anwar Mosque, Merkato, Addis Ababa, Ethiopia"
              },
              {
                "osm_type": "node",
                "osm_id": 2001,
                "lat": "9.0200",
                "lon": "38.7530",
                "name": "Duplicate Anwar"
              },
              {
                "osm_type": "node",
                "osm_id": 9999,
                "lat": "9.2500",
                "lon": "38.9500",
                "name": "Too Far Mosque"
              }
            ]
        """.trimIndent()

        val parsed = com.example.data.OverpassMosquesRepository.parseNominatimResponse(
            rawJson = sampleNominatim,
            originLat = 9.0192,
            originLon = 38.7525,
            maxDistanceMeters = 5000.0
        )
        assertEquals(2, parsed.size)
        assertEquals("Anwar Mosque", parsed[0].name)
        assertEquals("Bole Mosque", parsed[1].name)
        assertEquals("مسجد بولي", parsed[1].arabicName)
        assertTrue(parsed[1].hasWudu)
        assertTrue(parsed[1].wheelchairAccessible)
        assertTrue(parsed[0].distanceMeters < parsed[1].distanceMeters)
    }

    @Test
    fun qiblaCalculator_shortestAngleDeltaAndUnwrapAvoidWrapAroundSpin() {
        val cw = com.example.domain.QiblaCalculator.shortestAngleDelta(359f, 1f)
        assertTrue("Expected +2 deg across North, got $cw", kotlin.math.abs(cw - 2f) < 0.01f)

        val ccw = com.example.domain.QiblaCalculator.shortestAngleDelta(1f, 359f)
        assertTrue("Expected -2 deg across North, got $ccw", kotlin.math.abs(ccw + 2f) < 0.01f)

        val unwrappedFromNeg = com.example.domain.QiblaCalculator.unwrapAngle(-719f, -1f)
        assertTrue("Expected -721 deg, got $unwrappedFromNeg", kotlin.math.abs(unwrappedFromNeg + 721f) < 0.01f)

        val unwrappedForward = com.example.domain.QiblaCalculator.unwrapAngle(355f, 5f)
        assertTrue("Expected 365 deg, got $unwrappedForward", kotlin.math.abs(unwrappedForward - 365f) < 0.01f)
    }

    @Test
    fun prayerCountdownHelper_computesLiveDeltaWrapAndRamadanTimer() {
        val timings = mapOf(
            PrayerSlot.FAJR to "05:18",
            PrayerSlot.DHUHR to "12:24",
            PrayerSlot.ASR to "15:42",
            PrayerSlot.MAGHRIB to "18:10",
            PrayerSlot.ISHA to "19:22"
        )
        val midday = com.example.domain.PrayerCountdownHelper.computeLiveCountdown(
            timings24h = timings,
            hourOfDay = 10,
            minute = 43,
            second = 0
        )
        assertEquals("10:43", midday.clockHhMm)
        assertEquals(PrayerSlot.FAJR, midday.currentPrayer)
        assertEquals(PrayerSlot.DHUHR, midday.nextPrayer)
        assertEquals(1, midday.hoursRemaining)
        assertEquals(41, midday.minutesRemaining)
        assertEquals("± 1h 41m", midday.formattedDelta())

        val night = com.example.domain.PrayerCountdownHelper.computeLiveCountdown(
            timings24h = timings,
            hourOfDay = 23,
            minute = 18,
            second = 0
        )
        assertTrue(night.isNextDayFajr)
        assertEquals(PrayerSlot.FAJR, night.nextPrayer)
        assertEquals(6, night.hoursRemaining)
        assertEquals(0, night.minutesRemaining)

        val ramadan = com.example.domain.PrayerCountdownHelper.computeRamadanCountdown(
            todayIso = "2027-02-01",
            hourOfDay = 12,
            minute = 0,
            second = 0,
            ramadanStartIso = "2027-02-08"
        )
        assertFalse(ramadan.isRamadanActive)
        assertEquals(6, ramadan.days)
        assertEquals(12, ramadan.hours)
        assertEquals(0, ramadan.minutes)

        val windows = com.example.domain.PrayerCountdownHelper.buildPrayerWindows(timings)
        assertEquals(6, windows.size)
        assertEquals("SUNRISE", windows[1].key)
    }

    @Test
    fun asmaulHusnaCatalog_containsAll99NamesAndFiltersCorrectly() {
        assertEquals(99, com.example.data.AsmaulHusnaCatalog.names.size)
        assertEquals(1, com.example.data.AsmaulHusnaCatalog.names.first().number)
        assertEquals(99, com.example.data.AsmaulHusnaCatalog.names.last().number)
        assertTrue(com.example.data.AsmaulHusnaCatalog.names.all { it.arabic.isNotBlank() && it.meaningAm.isNotBlank() })

        val mercHits = com.example.data.AsmaulHusnaCatalog.filter("Merciful")
        assertTrue(mercHits.size >= 2)
        assertEquals("Ar-Rahman", mercHits.first().transliteration)

        val numHit = com.example.data.AsmaulHusnaCatalog.filter("93")
        assertEquals(1, numHit.size)
        assertEquals("An-Nur", numHit.first().transliteration)
    }

    @Test
    fun muslimAiFormatter_stripsRawMarkdownClutterAndPreservesCleanStructure() {
        val raw = """
            ## How to Perform Wudu
            ===
            **Begin with intention** and say Bismillah.
            - Wash your **hands** three times
            * Rinse your *mouth* gently
            1. Wash your face
            2) Wash arms up to elbows
            > Cleanliness is part of faith.
            ---
            ***
            Remember to be mindful ÷ calm.
        """.trimIndent()

        val blocks = com.example.ui.parseAiResponseBlocks(raw)
        assertTrue(blocks.any { it is com.example.ui.AiTextBlock.Heading && it.text == "How to Perform Wudu" })
        assertTrue(blocks.count { it is com.example.ui.AiTextBlock.Bullet } == 2)
        assertTrue(blocks.count { it is com.example.ui.AiTextBlock.Numbered } == 2)
        assertTrue(blocks.any { it is com.example.ui.AiTextBlock.Quote && it.text == "Cleanliness is part of faith." })

        val plainCheck = blocks.joinToString("\n") { block ->
            val t = when (block) {
                is com.example.ui.AiTextBlock.Heading -> block.text
                is com.example.ui.AiTextBlock.Bullet -> block.text
                is com.example.ui.AiTextBlock.Numbered -> block.text
                is com.example.ui.AiTextBlock.Quote -> block.text
                is com.example.ui.AiTextBlock.Paragraph -> block.text
            }
            com.example.ui.parseInlineFormatting(t).plainText
        }
        assertFalse("Should not contain ##", plainCheck.contains("##"))
        assertFalse("Should not contain **", plainCheck.contains("**"))
        assertFalse("Should not contain ===", plainCheck.contains("==="))
        assertFalse("Should not contain ---", plainCheck.contains("---"))
        assertFalse("Should not contain ÷", plainCheck.contains("÷"))
        assertFalse("Should not contain >", plainCheck.contains(">"))
    }

    @Test
    fun tasbihCatalog_containsSevenDistinctDhikrThemesWithValidAudioPitch() {
        val materials = com.example.ui.TasbihMaterial.entries
        assertEquals(4, materials.size)
        assertEquals(4, materials.map { it.beadDrawableRes }.distinct().size)
        assertEquals(4, materials.map { it.imameDrawableRes }.distinct().size)
        assertEquals(4, materials.map { it.cordDrawableRes }.distinct().size)
        assertEquals(4, materials.map { it.clickSoundRes }.distinct().size)
        assertEquals(com.example.ui.TasbihMaterial.KUKA_WOOD, com.example.ui.TasbihMaterial.fromCode("unknown"))
        assertEquals(com.example.ui.TasbihMaterial.AMBER, com.example.ui.TasbihMaterial.fromCode("amber"))
        assertEquals(com.example.ui.TasbihMaterial.OLTU_STONE, com.example.ui.TasbihMaterial.fromCode("oltu_stone"))
        assertEquals(com.example.ui.TasbihMaterial.TURQUOISE, com.example.ui.TasbihMaterial.fromCode("turquoise"))
        assertEquals(6, com.example.ui.TasbihMaterial.KUKA_WOOD.clickSoundVariations.size)
        assertEquals(5, com.example.ui.TasbihMaterial.AMBER.clickSoundVariations.size)
        assertEquals(6, com.example.ui.TasbihMaterial.OLTU_STONE.clickSoundVariations.size)
        assertEquals(6, com.example.ui.TasbihMaterial.TURQUOISE.clickSoundVariations.size)

        val specA = com.example.ui.TasbihTurquoiseRenderer.specForSlot(1)
        val specB = com.example.ui.TasbihTurquoiseRenderer.specForSlot(3)
        assertEquals(specA, com.example.ui.TasbihTurquoiseRenderer.specForSlot(1))
        assertTrue("Distinct slots should have unique features", specA != specB)
        val rotated = com.example.ui.TasbihTurquoiseRenderer.rotateSpherePoint(
            com.example.ui.SpherePoint(0f, 0f, 1f),
            rotY = 0.4f,
            rotX = 0.5f
        )
        val normSq = rotated.x * rotated.x + rotated.y * rotated.y + rotated.z * rotated.z
        assertEquals(1.0f, normSq, 0.001f)
        assertEquals(0f, com.example.ui.TasbihTurquoiseRenderer.swayAtY(0f, 1000f, 20f), 0.001f)
        assertTrue(com.example.ui.TasbihTurquoiseRenderer.swayAtY(500f, 1000f, 20f) > 19f)
        assertTrue(com.example.ui.TasbihMaterial.TURQUOISE.dividerHeightToWidth <= 0.36f)
        assertEquals(7, com.example.ui.TasbihMaterial.TURQUOISE.beadVariantDrawables.size)
        assertTrue(com.example.data.TasbihSavedState().voiceOverEnabled)

        val items = com.example.ui.TasbihDhikrCatalog.items
        assertEquals(11, items.size)
        assertEquals(11, items.map { it.id }.distinct().size)
        items.forEach { item ->
            assertTrue("Blank English title for ${item.id}", item.titleEn.isNotBlank())
            assertTrue("Blank Amharic title for ${item.id}", item.titleAm.isNotBlank())
            assertTrue("Invalid target for ${item.id}", item.totalTarget in 0..100)
        }
    }

    @Test
    fun tasbihStrandEngine_supportsAfterPrayerStagesImameMarkersAndScrubbing() {
        val afterPrayer = com.example.ui.TasbihDhikrCatalog.byIndex(0)
        assertTrue(afterPrayer.isAfterPrayerRitual)
        assertEquals(99, afterPrayer.totalTarget)

        // Stage 1: Subhanallah (0..32)
        val s25 = com.example.ui.TasbihStrandEngine.displayState(
            afterPrayer, 25, com.example.model.AppLanguage.ENGLISH
        )
        assertEquals("Subhanallah", s25.activeTransliteration)
        assertEquals(25, s25.displayCount)
        assertEquals(33, s25.displayTarget)
        assertFalse(s25.isComplete)
        assertFalse(s25.showClosingDua)
        assertEquals(25f / 33f, s25.segmentFractions[0], 0.001f)
        assertEquals(0f, s25.segmentFractions[1], 0.001f)

        // Stage 2: Alhamdulillah (33..65)
        val s40 = com.example.ui.TasbihStrandEngine.displayState(
            afterPrayer, 40, com.example.model.AppLanguage.ENGLISH
        )
        assertEquals("Alhamdulillah", s40.activeTransliteration)
        assertEquals(7, s40.displayCount)
        assertEquals(1f, s40.segmentFractions[0], 0.001f)
        assertEquals(7f / 33f, s40.segmentFractions[1], 0.001f)

        // Stage 3: Allahu Akbar (66..98)
        val s94 = com.example.ui.TasbihStrandEngine.displayState(
            afterPrayer, 94, com.example.model.AppLanguage.ENGLISH
        )
        assertEquals("Allahu Akbar", s94.activeTransliteration)
        assertEquals(28, s94.displayCount)
        assertEquals(1f, s94.segmentFractions[0], 0.001f)
        assertEquals(1f, s94.segmentFractions[1], 0.001f)
        assertEquals(28f / 33f, s94.segmentFractions[2], 0.001f)

        // Completion (99): displays 33 Complete + closing dua revealed!
        val s99 = com.example.ui.TasbihStrandEngine.displayState(
            afterPrayer, 99, com.example.model.AppLanguage.ENGLISH
        )
        assertEquals(33, s99.displayCount)
        assertTrue(s99.isComplete)
        assertTrue(s99.showClosingDua)
        assertTrue(s99.segmentFractions.all { it == 1f })

        // Start imame sits at slot 0; end imame sits directly AFTER counting bead 99 (slot 102) and does not count
        val lower0 = com.example.ui.TasbihStrandEngine.lowerStackTopToDown(0, 99)
        assertEquals(com.example.ui.StrandPiece.IMAME, lower0.first())
        val upper99 = com.example.ui.TasbihStrandEngine.upperStackBottomToUp(99, 99)
        assertEquals(com.example.ui.StrandPiece.IMAME, upper99.first())
        val lowerEndImame = com.example.ui.TasbihStrandEngine.lowerStackBySlot(102, 99)
        assertEquals(com.example.ui.StrandPiece.IMAME, lowerEndImame.first())
        assertEquals(99, com.example.ui.TasbihStrandEngine.countForSlot(102, 99))

        // Flat disk partition beads sit BETWEEN every 33 counting beads (slots 34, 68, 102) and do NOT count
        assertEquals(com.example.ui.StrandPiece.BEAD, com.example.ui.TasbihStrandEngine.lowerStackTopToDown(33, 99).first())
        assertEquals(com.example.ui.StrandPiece.DISK_DIVIDER, com.example.ui.TasbihStrandEngine.upperStackBottomToUp(33, 99).first())
        assertEquals(com.example.ui.StrandPiece.DISK_DIVIDER, com.example.ui.TasbihStrandEngine.lowerStackBySlot(34, 99).first())
        assertEquals(33, com.example.ui.TasbihStrandEngine.countForSlot(34, 99))
        assertEquals(com.example.ui.StrandPiece.DISK_DIVIDER, com.example.ui.TasbihStrandEngine.lowerStackTopToDown(34, 99)[1])
        assertEquals(com.example.ui.StrandPiece.DISK_DIVIDER, com.example.ui.TasbihStrandEngine.upperStackBottomToUp(66, 99).first())
        assertEquals(com.example.ui.StrandPiece.DISK_DIVIDER, com.example.ui.TasbihStrandEngine.lowerStackBySlot(68, 99).first())
        assertEquals(66, com.example.ui.TasbihStrandEngine.countForSlot(68, 99))
        assertEquals(com.example.ui.StrandPiece.DISK_DIVIDER, com.example.ui.TasbihStrandEngine.upperStackBottomToUp(33, 100).first())
        assertEquals(com.example.ui.StrandPiece.IMAME, com.example.ui.TasbihStrandEngine.upperStackBottomToUp(100, 100).first())
        assertEquals(com.example.ui.StrandPiece.IMAME, com.example.ui.TasbihStrandEngine.lowerStackBySlot(104, 100).first())
        assertEquals(com.example.ui.StrandPiece.DISK_DIVIDER, com.example.ui.TasbihStrandEngine.upperStackBottomToUp(99, 0).first())

        // Continuous scrubbing math (both pulling down +N and pushing up -N)
        val (downSteps, downRem) = com.example.ui.TasbihStrandEngine.consumeScrubDelta(250f, 100f)
        assertEquals(2, downSteps)
        assertEquals(50f, downRem, 0.001f)
        val (upSteps, upRem) = com.example.ui.TasbihStrandEngine.consumeScrubDelta(-120f, 100f)
        assertEquals(-2, upSteps)
        assertEquals(80f, upRem, 0.001f)

        // Per-dhikr counts map round-trip
        val encoded = com.example.ui.TasbihStrandEngine.encodeCountsMap(
            mapOf("after_prayer" to 25, "subhanallah" to 0, "astaghfirullah" to 42)
        )
        val decoded = com.example.ui.TasbihStrandEngine.decodeCountsMap(encoded)
        assertEquals(25, decoded["after_prayer"])
        assertEquals(42, decoded["astaghfirullah"])
        assertFalse(decoded.containsKey("subhanallah"))
    }

    @Test
    fun readingStreakHelper_tracksConsecutiveDaysGraceLongestMilestoneAndGoalCompletion() {
        val today = "2026-12-26"

        // Empty history
        val empty = com.example.domain.ReadingStreakHelper.calculateSummary(emptySet(), today)
        assertEquals(0, empty.currentStreak)
        assertEquals(0, empty.longestStreak)
        assertEquals(0, empty.totalCompletedDays)
        assertFalse(empty.isTodayCompleted)
        assertEquals(7, empty.last7Days.size)
        assertEquals(28, empty.last28Days.size)
        assertEquals(3, empty.nextMilestoneDays)

        // Grace day: yesterday completed keeps streak alive even before today's reading
        val graceDates = setOf("2026-12-23", "2026-12-24", "2026-12-25")
        val grace = com.example.domain.ReadingStreakHelper.calculateSummary(graceDates, today)
        assertEquals(3, grace.currentStreak)
        assertEquals(3, grace.longestStreak)
        assertFalse(grace.isTodayCompleted)
        assertEquals(7, grace.nextMilestoneDays)

        // Completing today on day 7 hits 7-day milestone!
        val weekDates = setOf(
            "2026-12-20", "2026-12-21", "2026-12-22", "2026-12-23",
            "2026-12-24", "2026-12-25", "2026-12-26"
        )
        val week = com.example.domain.ReadingStreakHelper.calculateSummary(weekDates, today)
        assertEquals(7, week.currentStreak)
        assertEquals(7, week.longestStreak)
        assertTrue(week.isTodayCompleted)
        assertEquals(7, week.milestoneReachedToday)
        assertEquals(14, week.nextMilestoneDays)

        // Broken gap resets current streak but preserves historical longest streak
        val brokenDates = setOf(
            "2026-12-10", "2026-12-11", "2026-12-12", "2026-12-13", "2026-12-14",
            "2026-12-26"
        )
        val broken = com.example.domain.ReadingStreakHelper.calculateSummary(brokenDates, today)
        assertEquals(1, broken.currentStreak)
        assertEquals(5, broken.longestStreak)
        assertEquals(6, broken.totalCompletedDays)

        // CSV round-trip ignores invalid entries
        val csv = com.example.domain.ReadingStreakHelper.encodeDatesCsv(setOf("2026-12-26", "bad-date", "2026-12-24"))
        assertEquals("2026-12-24,2026-12-26", csv)
        assertEquals(setOf("2026-12-24", "2026-12-26"), com.example.domain.ReadingStreakHelper.decodeDatesCsv(csv))

        // Daily goal completion detection for Five Prayers & Single Daily modes
        var plan = PacingCalculator.createDemoPlan(today)
        assertFalse(
            com.example.domain.ReadingStreakHelper.isDailyGoalCompleted(
                plan,
                PacingCalculator.calculateSummary(plan, today)
            )
        )
        PrayerSlot.entries.forEach { slot ->
            plan = PacingCalculator.togglePrayer(plan, slot, today)
        }
        assertTrue(
            com.example.domain.ReadingStreakHelper.isDailyGoalCompleted(
                plan,
                PacingCalculator.calculateSummary(plan, today)
            )
        )
    }

    @Test
    fun tasbihVoiceOverCatalog_mapsAllDhikrsToRealMaleRecordings() {
        val standalone = com.example.ui.TasbihDhikrCatalog.items.filter {
            it.id != "after_prayer" && it.id != "free_count"
        }
        assertEquals(9, standalone.size)
        val mapped = standalone.map { com.example.ui.TasbihVoiceOverCatalog.rawResFor(it.id) }
        assertTrue(mapped.all { it != null })
        assertEquals(9, mapped.toSet().size)
        assertEquals(
            com.example.ui.TasbihVoiceOverCatalog.allDhikrRawResources.toSet(),
            mapped.filterNotNull().toSet()
        )
        assertEquals(
            com.example.R.raw.dhikr_subhanallah,
            com.example.ui.TasbihVoiceOverCatalog.rawResFor("after_prayer", 0)
        )
        assertEquals(
            com.example.R.raw.dhikr_alhamdulillah,
            com.example.ui.TasbihVoiceOverCatalog.rawResFor("after_prayer", 1)
        )
        assertEquals(
            com.example.R.raw.dhikr_allahu_akbar,
            com.example.ui.TasbihVoiceOverCatalog.rawResFor("after_prayer", 2)
        )
        assertEquals(null, com.example.ui.TasbihVoiceOverCatalog.rawResFor("free_count"))
    }
}
