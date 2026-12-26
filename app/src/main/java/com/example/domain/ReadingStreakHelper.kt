package com.example.domain

import com.example.model.AppLanguage
import com.example.model.DailySplitMode
import com.example.model.DashboardSummary
import com.example.model.ReadingPlan
import java.util.Calendar

data class StreakDayItem(
    val dateIso: String,
    val dayOfMonth: Int,
    val weekdayLetter: String,
    val isCompleted: Boolean,
    val isToday: Boolean
)

data class ReadingStreakSummary(
    val currentStreak: Int,
    val longestStreak: Int,
    val totalCompletedDays: Int,
    val isTodayCompleted: Boolean,
    val last7Days: List<StreakDayItem>,
    val last28Days: List<StreakDayItem>,
    val nextMilestoneDays: Int,
    val progressToNextMilestone: Float,
    val milestoneReachedToday: Int?
)

data class StreakCelebrationEvent(
    val streakDays: Int,
    val longestStreak: Int,
    val isNewRecord: Boolean,
    val milestoneDays: Int?,
    val isKhatmComplete: Boolean,
    val eventId: Long
)

data class ReadingStreakSavedData(
    val completedDatesIso: Set<String> = emptySet(),
    val lastCelebratedDateIso: String = ""
)

/**
 * Pure domain engine for calculating daily Quran reading streaks, rolling calendars,
 * milestone badges, and celebration triggers. Works cleanly on Android minSdk 24+.
 */
object ReadingStreakHelper {
    val MILESTONES: List<Int> = listOf(3, 7, 14, 21, 30, 40, 60, 90, 100, 365)

    fun isDailyGoalCompleted(plan: ReadingPlan, summary: DashboardSummary): Boolean {
        if (plan.isPaused) return false
        if (summary.isKhatmComplete) return true
        return when (plan.splitMode) {
            DailySplitMode.SINGLE_DAILY -> plan.singleDailyCompleted
            DailySplitMode.FIVE_PRAYERS -> {
                val activeAssignments = summary.prayerAssignments.filter { it.pageCount > 0 }
                activeAssignments.isNotEmpty() && activeAssignments.all { it.isCompleted }
            }
        }
    }

    fun calculateSummary(
        completedDatesIso: Set<String>,
        effectiveDateIso: String,
        language: AppLanguage = AppLanguage.ENGLISH
    ): ReadingStreakSummary {
        val validEpochDays = completedDatesIso
            .filter { DateHelper.parseIso(it) != null }
            .map { DateHelper.toEpochDay(it) }
            .toSortedSet()

        val todayEpoch = DateHelper.toEpochDay(effectiveDateIso)
        val isTodayCompleted = todayEpoch in validEpochDays

        // Current streak stays alive if completed today OR yesterday (grace until end of today)
        val startEpoch = when {
            isTodayCompleted -> todayEpoch
            (todayEpoch - 1L) in validEpochDays -> todayEpoch - 1L
            else -> null
        }
        var currentStreak = 0
        if (startEpoch != null) {
            var cursor = startEpoch
            while (cursor in validEpochDays) {
                currentStreak += 1
                cursor -= 1L
            }
        }

        // Longest consecutive streak across entire recorded history
        var longestStreak = 0
        var run = 0
        var prev: Long? = null
        for (day in validEpochDays) {
            run = if (prev != null && day == prev + 1L) run + 1 else 1
            if (run > longestStreak) longestStreak = run
            prev = day
        }

        val last7Days = (6 downTo 0).map { offset ->
            buildDayItem(todayEpoch - offset, todayEpoch, validEpochDays, language)
        }
        val last28Days = (27 downTo 0).map { offset ->
            buildDayItem(todayEpoch - offset, todayEpoch, validEpochDays, language)
        }

        val nextMilestone = MILESTONES.firstOrNull { it > currentStreak } ?: MILESTONES.last()
        val prevMilestone = MILESTONES.lastOrNull { it <= currentStreak } ?: 0
        val progressToNext = if (currentStreak >= MILESTONES.last()) {
            1f
        } else {
            val span = (nextMilestone - prevMilestone).coerceAtLeast(1)
            ((currentStreak - prevMilestone).toFloat() / span.toFloat()).coerceIn(0f, 1f)
        }

        val milestoneToday = if (isTodayCompleted && currentStreak in MILESTONES) {
            currentStreak
        } else {
            null
        }

        return ReadingStreakSummary(
            currentStreak = currentStreak,
            longestStreak = longestStreak,
            totalCompletedDays = validEpochDays.size,
            isTodayCompleted = isTodayCompleted,
            last7Days = last7Days,
            last28Days = last28Days,
            nextMilestoneDays = nextMilestone,
            progressToNextMilestone = progressToNext,
            milestoneReachedToday = milestoneToday
        )
    }

    private fun buildDayItem(
        epochDay: Long,
        todayEpoch: Long,
        completedEpochDays: Set<Long>,
        language: AppLanguage
    ): StreakDayItem {
        val iso = DateHelper.fromEpochDay(epochDay)
        val parsed = DateHelper.parseIso(iso)
        val dayOfMonth = parsed?.third ?: 1
        val cal = Calendar.getInstance()
        if (parsed != null) {
            cal.set(parsed.first, parsed.second - 1, parsed.third, 12, 0, 0)
        }
        val weekday = cal.get(Calendar.DAY_OF_WEEK)
        return StreakDayItem(
            dateIso = iso,
            dayOfMonth = dayOfMonth,
            weekdayLetter = shortWeekdayLabel(weekday, language),
            isCompleted = epochDay in completedEpochDays,
            isToday = epochDay == todayEpoch
        )
    }

    private fun shortWeekdayLabel(calendarDayOfWeek: Int, language: AppLanguage): String =
        when (language) {
            AppLanguage.AMHARIC -> when (calendarDayOfWeek) {
                Calendar.MONDAY -> "ሰ"
                Calendar.TUESDAY -> "ማ"
                Calendar.WEDNESDAY -> "ረ"
                Calendar.THURSDAY -> "ሐ"
                Calendar.FRIDAY -> "ዓ"
                Calendar.SATURDAY -> "ቅ"
                else -> "እ"
            }
            AppLanguage.ARABIC -> when (calendarDayOfWeek) {
                Calendar.MONDAY -> "ن"
                Calendar.TUESDAY -> "ث"
                Calendar.WEDNESDAY -> "ر"
                Calendar.THURSDAY -> "خ"
                Calendar.FRIDAY -> "ج"
                Calendar.SATURDAY -> "س"
                else -> "ح"
            }
            AppLanguage.OROMIC -> when (calendarDayOfWeek) {
                Calendar.MONDAY -> "W"
                Calendar.TUESDAY -> "K"
                Calendar.WEDNESDAY -> "R"
                Calendar.THURSDAY -> "K"
                Calendar.FRIDAY -> "J"
                Calendar.SATURDAY -> "S"
                else -> "D"
            }
            AppLanguage.ENGLISH -> when (calendarDayOfWeek) {
                Calendar.MONDAY -> "M"
                Calendar.TUESDAY -> "T"
                Calendar.WEDNESDAY -> "W"
                Calendar.THURSDAY -> "T"
                Calendar.FRIDAY -> "F"
                Calendar.SATURDAY -> "S"
                else -> "S"
            }
        }

    fun encodeDatesCsv(dates: Set<String>): String =
        dates.filter { DateHelper.parseIso(it) != null }.sorted().joinToString(",")

    fun decodeDatesCsv(csv: String): Set<String> {
        if (csv.isBlank()) return emptySet()
        return csv.split(",")
            .map { it.trim() }
            .filter { DateHelper.parseIso(it) != null }
            .toSet()
    }
}
