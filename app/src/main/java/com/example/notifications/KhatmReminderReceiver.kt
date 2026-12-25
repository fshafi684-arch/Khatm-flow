package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.PlanPreferencesRepository
import com.example.domain.DateHelper
import com.example.domain.PacingCalculator
import com.example.domain.PrayerTimesHelper
import com.example.domain.ReadingCoachHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class KhatmReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val kind = intent.getStringExtra(KhatmNotificationHelper.EXTRA_REMINDER_KIND)
            ?: KhatmNotificationHelper.KIND_EVENING_CHECK

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = PlanPreferencesRepository(context.applicationContext)
                val state = repo.persistedStateFlow.first()
                val settings = state.settings
                val plan = state.plan

                if (!settings.notificationsEnabled || plan == null || plan.isPaused) {
                    return@launch
                }

                val effectiveToday = DateHelper.addDays(DateHelper.todayIso(), state.simulatedDayOffset)
                val normalized = PacingCalculator.normalizeForDate(plan, effectiveToday)
                val summary = PacingCalculator.calculateSummary(normalized, effectiveToday)
                val firstName = settings.userFirstName

                val slotFromKind = KhatmNotificationHelper.prayerSlotForKind(kind)
                when {
                    slotFromKind != null -> {
                        if (settings.fiveDailyRemindersEnabled &&
                            !summary.isKhatmComplete &&
                            slotFromKind !in normalized.completedPrayers &&
                            !normalized.singleDailyCompleted
                        ) {
                            val assignment = summary.prayerAssignments.firstOrNull { it.slot == slotFromKind }
                            val rangeLabel = assignment?.takeIf { it.pageCount > 0 }?.let {
                                "${it.startPage}–${it.endPage}"
                            }
                            KhatmNotificationHelper.postPrayerSlotReadingNotification(
                                context = context.applicationContext,
                                language = settings.appLanguage,
                                firstName = firstName,
                                slot = slotFromKind,
                                pagesRangeLabel = rangeLabel,
                                completedCount = normalized.completedPrayers.size,
                                totalSlots = 5
                            )
                        }
                    }

                    kind == KhatmNotificationHelper.KIND_JUMUAH_KAHF -> {
                        if (settings.jumuahKahfReminderEnabled && ReadingCoachHelper.isFriday()) {
                            KhatmNotificationHelper.postJumuahKahfNotification(
                                context = context.applicationContext,
                                language = settings.appLanguage,
                                firstName = firstName
                            )
                        }
                    }

                    kind == KhatmNotificationHelper.KIND_EVENING_CHECK -> {
                        if (settings.missedPrayerReminderEnabled && !summary.isKhatmComplete) {
                            val nowMinutes = PrayerTimesHelper.currentLocalMinutesOfDay()
                            val missed = ReadingCoachHelper.missedPrayersSoFarToday(
                                plan = normalized,
                                prayerTimes = state.prayerTimesCache,
                                nowMinutes = nowMinutes
                            )
                            val remainingPages = (summary.todayEndPage - normalized.currentPage).coerceAtLeast(0)
                            if (missed.isNotEmpty() || remainingPages > 0) {
                                KhatmNotificationHelper.postMissedPrayerNotification(
                                    context = context.applicationContext,
                                    language = settings.appLanguage,
                                    firstName = firstName,
                                    missedPrayers = missed,
                                    remainingTodayPages = remainingPages
                                )
                            }
                        }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
