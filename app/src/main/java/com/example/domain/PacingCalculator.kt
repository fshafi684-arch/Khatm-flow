package com.example.domain

import com.example.model.DashboardSummary
import com.example.model.DailySplitMode
import com.example.model.JuzCardStatus
import com.example.model.JuzRoadmapItem
import com.example.model.PaceStatus
import com.example.model.PrayerReadingAssignment
import com.example.model.PrayerSlot
import com.example.model.ReadingPlan
import com.example.model.RecalibrationPreview
import com.example.model.ResumePausePreview
import java.util.Locale
import kotlin.math.ceil

/**
 * Modular pacing, expected-vs-actual tracking, auto-recalibration, pause mode,
 * and 30-Juz roadmap math for KhatmFlow.
 */
object PacingCalculator {

    private val madaniJuzStartPages = intArrayOf(
        1, 22, 42, 62, 82, 102, 121, 142, 162, 182,
        201, 222, 242, 262, 282, 302, 322, 342, 362, 382,
        402, 422, 442, 462, 482, 502, 522, 542, 562, 582
    )

    fun calculateTotalPages(mushafPages: Int, khatmCount: Int): Int {
        return mushafPages.coerceAtLeast(1) * khatmCount.coerceIn(1, 3)
    }

    fun calculateOriginalDailyPages(
        totalPages: Int,
        startDateIso: String,
        targetDateIso: String
    ): Double {
        val totalDays = DateHelper.daysBetween(startDateIso, targetDateIso).coerceAtLeast(1)
        return totalPages.toDouble() / totalDays.toDouble()
    }

    fun getJuzPageRange(juzNumber: Int, mushafPages: Int): IntRange {
        val safeJuz = juzNumber.coerceIn(1, 30)
        val safeMushaf = mushafPages.coerceAtLeast(30)
        if (safeMushaf == 604) {
            val start = madaniJuzStartPages[safeJuz - 1]
            val end = if (safeJuz == 30) 604 else madaniJuzStartPages[safeJuz] - 1
            return start..end
        }
        val start = ((safeJuz - 1) * safeMushaf) / 30 + 1
        val end = if (safeJuz == 30) safeMushaf else (safeJuz * safeMushaf) / 30
        return start..end.coerceAtLeast(start)
    }

    fun calculateJuz(pageInMushaf: Int, mushafPages: Int): Int {
        val safeMushaf = mushafPages.coerceAtLeast(1)
        val clampedPage = pageInMushaf.coerceIn(1, safeMushaf)
        if (safeMushaf == 604) {
            var juz = 1
            for (i in madaniJuzStartPages.indices) {
                if (clampedPage >= madaniJuzStartPages[i]) {
                    juz = i + 1
                } else {
                    break
                }
            }
            return juz
        }
        return (((clampedPage - 1) * 30) / safeMushaf + 1).coerceIn(1, 30)
    }

    /**
     * Rolls over daily prayer checkboxes / anchor page when the calendar day changes.
     */
    fun normalizeForDate(plan: ReadingPlan, todayIso: String): ReadingPlan {
        if (plan.dailyAnchorDateIso == todayIso) return plan
        return plan.copy(
            dailyAnchorDateIso = todayIso,
            dailyStartPage = plan.currentPage,
            completedPrayers = emptySet(),
            singleDailyCompleted = false
        )
    }

    fun calculatePausedDays(plan: ReadingPlan, todayIso: String): Int {
        if (!plan.isPaused) return 0
        val pausedAt = plan.pausedAtDateIso ?: return 0
        return DateHelper.daysBetween(pausedAt, todayIso).coerceAtLeast(0)
    }

    fun calculateSummary(plan: ReadingPlan, todayIso: String): DashboardSummary {
        val normalized = normalizeForDate(plan, todayIso)
        val safeMushaf = normalized.mushafPages.coerceAtLeast(1)
        val safeKhatms = normalized.khatmCount.coerceIn(1, 3)
        val totalPages = calculateTotalPages(safeMushaf, safeKhatms)
        val currentPage = normalized.currentPage.coerceIn(0, totalPages)
        val remainingPages = (totalPages - currentPage).coerceAtLeast(0)
        val isComplete = currentPage >= totalPages

        val daysLeft = DateHelper.daysBetween(todayIso, normalized.targetDateIso).coerceAtLeast(0)
        val effectiveDays = daysLeft.coerceAtLeast(1)

        val pausedDays = calculatePausedDays(normalized, todayIso)

        // Expected Progress vs Actual Progress (excluding any days spent in Pause Mode)
        val rawDaysElapsed = DateHelper.daysBetween(normalized.startDateIso, todayIso).coerceAtLeast(0)
        val activeDaysElapsed = (rawDaysElapsed - pausedDays).coerceAtLeast(0)
        val expectedRaw = normalized.expectedBaselinePage + (activeDaysElapsed * normalized.originalDailyPages)
        val expectedPageToday = ceil(expectedRaw).toInt().coerceIn(0, totalPages)
        val deltaPages = currentPage - expectedPageToday

        val paceStatus = when {
            normalized.isPaused -> PaceStatus.Paused
            isComplete && deltaPages >= 0 -> if (deltaPages > 0) PaceStatus.Ahead(deltaPages) else PaceStatus.OnTrack
            deltaPages > 0 -> PaceStatus.Ahead(deltaPages)
            deltaPages < 0 -> PaceStatus.Behind(-deltaPages)
            else -> PaceStatus.OnTrack
        }

        // Trigger recalibration banner only when NOT paused and behind by >= 1 day's pages
        val oneDayWorthPages = normalized.originalDailyPages.toInt().coerceAtLeast(1)
        val isBehindAtLeastOneDay =
            !normalized.isPaused && !isComplete && deltaPages < 0 && (-deltaPages) >= oneDayWorthPages

        val recalibrationPreview = if (isBehindAtLeastOneDay) {
            val redistributedDaily = remainingPages.toDouble() / effectiveDays.toDouble()
            val extendedTargetIso = calculateExtendedTargetDate(
                todayIso = todayIso,
                remainingPages = remainingPages,
                comfortableDailyPages = normalized.originalDailyPages,
                currentDaysLeft = daysLeft
            )
            RecalibrationPreview(
                redistributedPagesPerDay = redistributedDaily,
                extendedTargetDateIso = extendedTargetIso,
                currentPacePagesPerDay = normalized.originalDailyPages
            )
        } else {
            null
        }

        // Today's target pages
        val dailyStartPage = normalized.dailyStartPage.coerceIn(0, totalPages)
        val remainingFromStartOfDay = (totalPages - dailyStartPage).coerceAtLeast(0)
        val exactPagesPerDay = remainingFromStartOfDay.toDouble() / effectiveDays.toDouble()
        val todayTargetPages = if (remainingFromStartOfDay == 0) {
            0
        } else {
            ceil(exactPagesPerDay).toInt().coerceIn(1, remainingFromStartOfDay)
        }

        val todayStartPage = if (todayTargetPages > 0) dailyStartPage + 1 else dailyStartPage
        val todayEndPage = (dailyStartPage + todayTargetPages).coerceAtMost(totalPages)

        val prayerAssignments = buildPrayerAssignments(
            dailyStartPage = dailyStartPage,
            todayTargetPages = todayTargetPages,
            completedPrayers = normalized.completedPrayers
        )

        val progressFraction = (currentPage.toFloat() / totalPages.toFloat()).coerceIn(0f, 1f)
        val progressPercent = progressFraction * 100f
        val progressFormatted = when {
            currentPage == 0 -> "0%"
            isComplete -> "100%"
            progressPercent < 10f -> String.format(Locale.US, "%.1f%%", progressPercent)
            else -> "${progressPercent.toInt()}%"
        }

        val currentKhatmNumber = if (currentPage == 0) {
            1
        } else {
            ((currentPage - 1) / safeMushaf + 1).coerceIn(1, safeKhatms)
        }

        val pageInCurrentMushaf = if (currentPage == 0) {
            1
        } else {
            ((currentPage - 1) % safeMushaf) + 1
        }

        val currentJuz = if (isComplete) {
            30
        } else {
            calculateJuz(pageInCurrentMushaf, safeMushaf)
        }

        return DashboardSummary(
            totalPages = totalPages,
            currentPage = currentPage,
            remainingPages = remainingPages,
            progressFraction = progressFraction,
            progressFormatted = progressFormatted,
            currentJuz = currentJuz,
            currentKhatmNumber = currentKhatmNumber,
            pageInCurrentMushaf = pageInCurrentMushaf,
            daysLeft = daysLeft,
            daysElapsed = activeDaysElapsed,
            pausedDays = pausedDays,
            isPaused = normalized.isPaused,
            expectedPageToday = expectedPageToday,
            paceStatus = paceStatus,
            showRecalibrationBanner = isBehindAtLeastOneDay,
            recalibrationPreview = recalibrationPreview,
            exactPagesPerDay = exactPagesPerDay,
            todayTargetPages = todayTargetPages,
            todayStartPage = todayStartPage,
            todayEndPage = todayEndPage,
            prayerAssignments = prayerAssignments,
            isKhatmComplete = isComplete
        )
    }

    fun buildJuzRoadmap(
        plan: ReadingPlan,
        summary: DashboardSummary,
        khatmNumber: Int,
        todayIso: String
    ): List<JuzRoadmapItem> {
        val safeMushaf = plan.mushafPages.coerceAtLeast(30)
        val safeKhatm = khatmNumber.coerceIn(1, plan.khatmCount.coerceIn(1, 3))
        val khatmOffset = (safeKhatm - 1) * safeMushaf
        val currentPage = summary.currentPage
        val pacePerDay = summary.exactPagesPerDay.coerceAtLeast(1.0)

        return (1..30).map { juzNum ->
            val mushafRange = getJuzPageRange(juzNum, safeMushaf)
            val absStart = khatmOffset + mushafRange.first
            val absEnd = khatmOffset + mushafRange.last
            val totalInJuz = (absEnd - absStart + 1).coerceAtLeast(1)

            val status = when {
                currentPage >= absEnd -> JuzCardStatus.COMPLETED
                currentPage >= absStart -> JuzCardStatus.IN_PROGRESS
                else -> JuzCardStatus.UPCOMING
            }

            val pagesRead = when (status) {
                JuzCardStatus.COMPLETED -> totalInJuz
                JuzCardStatus.IN_PROGRESS -> (currentPage - absStart + 1).coerceIn(0, totalInJuz)
                JuzCardStatus.UPCOMING -> 0
            }

            val progressFraction = (pagesRead.toFloat() / totalInJuz.toFloat()).coerceIn(0f, 1f)

            val estimatedDateIso = if (status == JuzCardStatus.UPCOMING) {
                val pagesAfterToday = (absEnd - summary.todayEndPage).coerceAtLeast(0)
                val extraDays = if (summary.todayTargetPages > 0) {
                    ceil(pagesAfterToday.toDouble() / pacePerDay).toInt()
                } else {
                    ceil((absEnd - currentPage).toDouble() / pacePerDay).toInt()
                }
                DateHelper.addDays(todayIso, extraDays.coerceAtLeast(0))
            } else {
                null
            }

            JuzRoadmapItem(
                juzNumber = juzNum,
                khatmNumber = safeKhatm,
                mushafStartPage = mushafRange.first,
                mushafEndPage = mushafRange.last,
                absoluteStartPage = absStart,
                absoluteEndPage = absEnd,
                totalPagesInJuz = totalInJuz,
                pagesReadInJuz = pagesRead,
                progressFraction = progressFraction,
                status = status,
                estimatedCompletionDateIso = estimatedDateIso
            )
        }
    }

    fun pauseSchedule(plan: ReadingPlan, todayIso: String): ReadingPlan {
        if (plan.isPaused) return plan
        return plan.copy(
            isPaused = true,
            pausedAtDateIso = todayIso
        )
    }

    fun buildResumePausePreview(plan: ReadingPlan, todayIso: String): ResumePausePreview {
        val pausedDays = calculatePausedDays(plan, todayIso)
        val totalPages = calculateTotalPages(plan.mushafPages, plan.khatmCount)
        val currentPage = plan.currentPage.coerceIn(0, totalPages)
        val remainingPages = (totalPages - currentPage).coerceAtLeast(0)
        val remainingDays = DateHelper.daysBetween(todayIso, plan.targetDateIso).coerceAtLeast(1)
        val recalculatedDaily = remainingPages.toDouble() / remainingDays.toDouble()
        val extendedTarget = DateHelper.addDays(plan.targetDateIso, pausedDays)

        return ResumePausePreview(
            pausedDays = pausedDays,
            recalculatedDailyPages = recalculatedDaily,
            originalTargetDateIso = plan.targetDateIso,
            extendedTargetDateIso = extendedTarget,
            comfortableDailyPages = plan.originalDailyPages
        )
    }

    fun resumeWithRecalculatedPace(plan: ReadingPlan, todayIso: String): ReadingPlan {
        val totalPages = calculateTotalPages(plan.mushafPages, plan.khatmCount)
        val currentPage = plan.currentPage.coerceIn(0, totalPages)
        val remainingPages = (totalPages - currentPage).coerceAtLeast(0)
        val remainingDays = DateHelper.daysBetween(todayIso, plan.targetDateIso).coerceAtLeast(1)
        val newDailyPace = remainingPages.toDouble() / remainingDays.toDouble()

        return plan.copy(
            isPaused = false,
            pausedAtDateIso = null,
            startDateIso = todayIso,
            expectedBaselinePage = currentPage,
            originalDailyPages = newDailyPace,
            dailyAnchorDateIso = todayIso,
            dailyStartPage = currentPage,
            completedPrayers = emptySet(),
            singleDailyCompleted = false
        )
    }

    fun resumeWithExtendedTargetDate(plan: ReadingPlan, todayIso: String): ReadingPlan {
        val pausedDays = calculatePausedDays(plan, todayIso)
        val shiftedStart = DateHelper.addDays(plan.startDateIso, pausedDays)
        val shiftedTarget = DateHelper.addDays(plan.targetDateIso, pausedDays)

        return plan.copy(
            isPaused = false,
            pausedAtDateIso = null,
            startDateIso = shiftedStart,
            targetDateIso = shiftedTarget,
            dailyAnchorDateIso = todayIso,
            dailyStartPage = plan.currentPage,
            completedPrayers = emptySet(),
            singleDailyCompleted = false
        )
    }

    private fun calculateExtendedTargetDate(
        todayIso: String,
        remainingPages: Int,
        comfortableDailyPages: Double,
        currentDaysLeft: Int
    ): String {
        val safePace = comfortableDailyPages.coerceAtLeast(1.0)
        val daysNeeded = ceil(remainingPages.toDouble() / safePace).toInt().coerceAtLeast(1)
        val targetDaysFromToday = maxOf(daysNeeded, currentDaysLeft + 1)
        return DateHelper.addDays(todayIso, targetDaysFromToday)
    }

    fun redistributeMissedPages(plan: ReadingPlan, todayIso: String): ReadingPlan {
        val totalPages = calculateTotalPages(plan.mushafPages, plan.khatmCount)
        val currentPage = plan.currentPage.coerceIn(0, totalPages)
        val remainingPages = (totalPages - currentPage).coerceAtLeast(0)
        val remainingDays = DateHelper.daysBetween(todayIso, plan.targetDateIso).coerceAtLeast(1)
        val newDailyPace = remainingPages.toDouble() / remainingDays.toDouble()

        return plan.copy(
            startDateIso = todayIso,
            expectedBaselinePage = currentPage,
            originalDailyPages = newDailyPace,
            dailyAnchorDateIso = todayIso,
            dailyStartPage = currentPage,
            completedPrayers = emptySet(),
            singleDailyCompleted = false
        )
    }

    fun extendTargetDate(plan: ReadingPlan, todayIso: String): ReadingPlan {
        val totalPages = calculateTotalPages(plan.mushafPages, plan.khatmCount)
        val currentPage = plan.currentPage.coerceIn(0, totalPages)
        val remainingPages = (totalPages - currentPage).coerceAtLeast(0)
        val currentDaysLeft = DateHelper.daysBetween(todayIso, plan.targetDateIso).coerceAtLeast(0)
        val newTargetDateIso = calculateExtendedTargetDate(
            todayIso = todayIso,
            remainingPages = remainingPages,
            comfortableDailyPages = plan.originalDailyPages,
            currentDaysLeft = currentDaysLeft
        )

        return plan.copy(
            targetDateIso = newTargetDateIso,
            startDateIso = todayIso,
            expectedBaselinePage = currentPage,
            dailyAnchorDateIso = todayIso,
            dailyStartPage = currentPage,
            completedPrayers = emptySet(),
            singleDailyCompleted = false
        )
    }

    fun buildPrayerAssignments(
        dailyStartPage: Int,
        todayTargetPages: Int,
        completedPrayers: Set<PrayerSlot>
    ): List<PrayerReadingAssignment> {
        val slots = PrayerSlot.entries
        val baseCount = todayTargetPages / slots.size
        val remainder = todayTargetPages % slots.size

        var cursor = dailyStartPage
        return slots.mapIndexed { index, slot ->
            val count = baseCount + if (index < remainder) 1 else 0
            val start = if (count > 0) cursor + 1 else cursor
            val end = cursor + count
            cursor = end
            PrayerReadingAssignment(
                slot = slot,
                startPage = start,
                endPage = end,
                pageCount = count,
                isCompleted = slot in completedPrayers
            )
        }
    }

    fun togglePrayer(plan: ReadingPlan, slot: PrayerSlot, todayIso: String): ReadingPlan {
        if (plan.isPaused) return plan
        val normalized = normalizeForDate(plan, todayIso)
        val totalPages = calculateTotalPages(normalized.mushafPages, normalized.khatmCount)
        val summary = calculateSummary(normalized, todayIso)
        val targetSlot = summary.prayerAssignments.find { it.slot == slot }
        if (targetSlot == null || targetSlot.pageCount == 0) return normalized

        val updatedSet = if (slot in normalized.completedPrayers) {
            normalized.completedPrayers - slot
        } else {
            normalized.completedPrayers + slot
        }

        val pagesReadToday = summary.prayerAssignments
            .filter { it.slot in updatedSet }
            .sumOf { it.pageCount }

        val updatedPage = (normalized.dailyStartPage + pagesReadToday).coerceIn(0, totalPages)
        return normalized.copy(
            completedPrayers = updatedSet,
            currentPage = updatedPage
        )
    }

    fun toggleSingleDaily(plan: ReadingPlan, todayIso: String): ReadingPlan {
        if (plan.isPaused) return plan
        val normalized = normalizeForDate(plan, todayIso)
        val totalPages = calculateTotalPages(normalized.mushafPages, normalized.khatmCount)
        val summary = calculateSummary(normalized, todayIso)
        val nextCompleted = !normalized.singleDailyCompleted
        val updatedPage = if (nextCompleted) {
            (normalized.dailyStartPage + summary.todayTargetPages).coerceIn(0, totalPages)
        } else {
            normalized.dailyStartPage.coerceIn(0, totalPages)
        }
        return normalized.copy(
            singleDailyCompleted = nextCompleted,
            currentPage = updatedPage
        )
    }

    fun setManualCurrentPage(plan: ReadingPlan, newPage: Int, todayIso: String): ReadingPlan {
        val totalPages = calculateTotalPages(plan.mushafPages, plan.khatmCount)
        val clamped = newPage.coerceIn(0, totalPages)
        return plan.copy(
            currentPage = clamped,
            dailyAnchorDateIso = todayIso,
            dailyStartPage = clamped,
            completedPrayers = emptySet(),
            singleDailyCompleted = false
        )
    }

    fun createPlan(
        khatmCount: Int,
        targetDateIso: String,
        mushafPages: Int,
        splitMode: DailySplitMode,
        todayIso: String
    ): ReadingPlan {
        val safeMushaf = mushafPages.coerceAtLeast(1)
        val safeKhatms = khatmCount.coerceIn(1, 3)
        val totalPages = calculateTotalPages(safeMushaf, safeKhatms)
        val originalDaily = calculateOriginalDailyPages(totalPages, todayIso, targetDateIso)
        return ReadingPlan(
            khatmCount = safeKhatms,
            targetDateIso = targetDateIso,
            mushafPages = safeMushaf,
            splitMode = splitMode,
            currentPage = 0,
            startDateIso = todayIso,
            originalDailyPages = originalDaily,
            expectedBaselinePage = 0,
            dailyAnchorDateIso = todayIso,
            dailyStartPage = 0,
            completedPrayers = emptySet(),
            singleDailyCompleted = false,
            isPaused = false,
            pausedAtDateIso = null
        )
    }

    fun createDemoPlan(todayIso: String): ReadingPlan {
        val targetIso = if (DateHelper.daysBetween(todayIso, DateHelper.RAMADAN_START_ISO) > 0) {
            DateHelper.RAMADAN_START_ISO
        } else {
            DateHelper.addDays(todayIso, 30)
        }
        return createPlan(
            khatmCount = 2,
            targetDateIso = targetIso,
            mushafPages = 604,
            splitMode = DailySplitMode.FIVE_PRAYERS,
            todayIso = todayIso
        )
    }
}
