package com.example.domain

import com.example.model.ChallengeAntiCheatMode
import com.example.model.ChallengeFairPaceMode
import com.example.model.ChallengeGenderRole
import com.example.model.ChallengeStatus
import kotlin.math.roundToInt

data class ChallengeParticipantInput(
    val uid: String,
    val displayName: String,
    val genderRole: ChallengeGenderRole,
    val agreedToRules: Boolean,
    val currentPage: Int,
    val autoSyncFromPlan: Boolean,
    val paused: Boolean,
    val pausedAtMillis: Long?,
    val accumulatedPausedMillis: Long,
    val finishedAllAtMillis: Long?,
    val lastDeltaPages: Int,
    val lastUpdateMethod: String,
    val lastUpdatedAtMillis: Long?
)

data class RankedChallengeParticipant(
    val rank: Int,
    val uid: String,
    val displayName: String,
    val genderRole: ChallengeGenderRole,
    val actualPages: Int,
    val evaluatedPages: Int,
    val mushafPages: Int,
    val actualPercent: Int,
    val evaluatedPercent: Int,
    val currentJuz: Int,
    val completedFullKhatm: Boolean,
    val paused: Boolean,
    val excusedPausedDays: Double,
    val activeDays: Double,
    val activePacePagesPerDay: Double,
    val paceProjectionApplied: Boolean,
    val fairPaceHonorBadge: Boolean,
    val lastDeltaPages: Int,
    val lastUpdateMethod: String,
    val lastUpdatedAtMillis: Long?,
    val autoSyncFromPlan: Boolean,
    val suspiciousFlag: Boolean
)

data class ChallengeStandings(
    val effectiveStatus: ChallengeStatus,
    val remainingMillis: Long,
    val elapsedMillis: Long,
    val familyTotalJuz: Double,
    val rankedParticipants: List<RankedChallengeParticipant>,
    val winner: RankedChallengeParticipant?
)

/**
 * Pure ranking, time-lock, sisters-only excused pause evaluation, and anti-cheat speed checks
 * for the Family 30-Juz Challenge.
 */
object ChallengeEvaluator {

    private const val DAY_MILLIS = 86_400_000L
    private const val HOUR_MILLIS = 3_600_000L

    fun evaluate(
        rawStatus: ChallengeStatus,
        startedAtMillis: Long?,
        endsAtMillis: Long?,
        durationDays: Int,
        mushafPages: Int,
        fairPaceMode: ChallengeFairPaceMode,
        participants: List<ChallengeParticipantInput>,
        nowMillis: Long
    ): ChallengeStandings {
        val safeMushaf = mushafPages.coerceAtLeast(1)
        val safeDuration = durationDays.coerceIn(1, 90)
        val effectiveEnd = endsAtMillis ?: startedAtMillis?.plus(safeDuration * DAY_MILLIS)

        val effectiveStatus = when {
            rawStatus == ChallengeStatus.ENDED -> ChallengeStatus.ENDED
            rawStatus == ChallengeStatus.ACTIVE && effectiveEnd != null && nowMillis >= effectiveEnd ->
                ChallengeStatus.ENDED
            else -> rawStatus
        }

        val referenceNow = when {
            effectiveEnd != null && effectiveStatus == ChallengeStatus.ENDED -> minOf(nowMillis, effectiveEnd)
            else -> nowMillis
        }

        val elapsedMillis = if (startedAtMillis != null && effectiveStatus != ChallengeStatus.LOBBY) {
            (referenceNow - startedAtMillis).coerceAtLeast(0L)
        } else {
            0L
        }

        val remainingMillis = if (effectiveStatus == ChallengeStatus.ACTIVE && effectiveEnd != null) {
            (effectiveEnd - nowMillis).coerceAtLeast(0L)
        } else {
            0L
        }

        val minActiveDaysRequired = minOf(3.0, safeDuration * 0.25).coerceAtLeast(1.0)
        val maxExcusedDaysCap = minOf(10.0, (safeDuration * 0.35).coerceAtLeast(2.0))

        val evaluatedRaw = participants.map { p ->
            val clampedPages = p.currentPage.coerceIn(0, safeMushaf)
            val currentJuz = if (clampedPages <= 0) {
                1
            } else {
                (((clampedPages - 1) * 30) / safeMushaf + 1).coerceIn(1, 30)
            }

            // Only Sisters can accrue excused pause days in Challenge evaluation
            val rawPausedMillis = if (p.genderRole == ChallengeGenderRole.SISTER) {
                val ongoingPause = if (p.paused && p.pausedAtMillis != null) {
                    (referenceNow - p.pausedAtMillis).coerceAtLeast(0L)
                } else {
                    0L
                }
                (p.accumulatedPausedMillis.coerceAtLeast(0L) + ongoingPause).coerceAtMost(elapsedMillis)
            } else {
                0L
            }

            val pausedDays = rawPausedMillis.toDouble() / DAY_MILLIS.toDouble()
            val totalElapsedDays = elapsedMillis.toDouble() / DAY_MILLIS.toDouble()
            val activeMillis = (elapsedMillis - rawPausedMillis).coerceAtLeast(0L)
            val activeDays = activeMillis.toDouble() / DAY_MILLIS.toDouble()

            // Wait until >= 0.5 active day so Day-1 micro-bursts don't distort pace;
            // and require minActiveDaysRequired for final projection
            val paceDenominatorDays = activeDays.coerceAtLeast(1.0)
            val activePace = if (clampedPages > 0 && totalElapsedDays > 0.0) {
                clampedPages.toDouble() / paceDenominatorDays
            } else {
                0.0
            }

            val canProject = p.genderRole == ChallengeGenderRole.SISTER &&
                pausedDays >= 0.5 &&
                activeDays >= minActiveDaysRequired &&
                clampedPages > 0 &&
                clampedPages < safeMushaf

            val cappedExcusedDays = pausedDays.coerceAtMost(maxExcusedDaysCap)
            val projectedPages = if (canProject) {
                (clampedPages + activePace * cappedExcusedDays)
                    .roundToInt()
                    .coerceIn(clampedPages, safeMushaf)
            } else {
                clampedPages
            }

            val suspicious = isSuspiciousUpdate(
                deltaPages = p.lastDeltaPages,
                updateMethod = p.lastUpdateMethod
            )

            EvaluatedIntermediate(
                input = p,
                actualPages = clampedPages,
                projectedPages = projectedPages,
                currentJuz = currentJuz,
                pausedDays = pausedDays,
                activeDays = activeDays,
                activePace = activePace,
                projectionApplied = canProject && projectedPages > clampedPages,
                suspiciousFlag = suspicious
            )
        }

        val sorted = when (fairPaceMode) {
            ChallengeFairPaceMode.COMPETE_ON_RANK -> {
                evaluatedRaw.sortedWith(
                    compareByDescending<EvaluatedIntermediate> { it.projectedPages }
                        .thenByDescending { it.actualPages }
                        .thenBy { it.input.finishedAllAtMillis ?: Long.MAX_VALUE }
                        .thenBy { it.input.lastUpdatedAtMillis ?: Long.MAX_VALUE }
                        .thenBy { it.input.displayName.lowercase() }
                )
            }
            ChallengeFairPaceMode.HONOR_BADGE -> {
                evaluatedRaw.sortedWith(
                    compareByDescending<EvaluatedIntermediate> { it.actualPages >= safeMushaf }
                        .thenBy { if (it.actualPages >= safeMushaf) (it.input.finishedAllAtMillis ?: Long.MAX_VALUE) else Long.MAX_VALUE }
                        .thenByDescending { it.actualPages }
                        .thenByDescending { it.projectedPages }
                        .thenBy { it.input.lastUpdatedAtMillis ?: Long.MAX_VALUE }
                        .thenBy { it.input.displayName.lowercase() }
                )
            }
        }

        val topActual = sorted.maxOfOrNull { it.actualPages } ?: 0
        val ranked = sorted.mapIndexed { index, item ->
            val actualPct = ((item.actualPages.toDouble() / safeMushaf) * 100.0).roundToInt().coerceIn(0, 100)
            val evalPct = ((item.projectedPages.toDouble() / safeMushaf) * 100.0).roundToInt().coerceIn(0, 100)
            val honorBadge = fairPaceMode == ChallengeFairPaceMode.HONOR_BADGE &&
                item.projectionApplied &&
                item.projectedPages >= maxOf(safeMushaf, topActual) &&
                item.actualPages < safeMushaf

            RankedChallengeParticipant(
                rank = index + 1,
                uid = item.input.uid,
                displayName = item.input.displayName,
                genderRole = item.input.genderRole,
                actualPages = item.actualPages,
                evaluatedPages = item.projectedPages,
                mushafPages = safeMushaf,
                actualPercent = actualPct,
                evaluatedPercent = evalPct,
                currentJuz = item.currentJuz,
                completedFullKhatm = item.actualPages >= safeMushaf,
                paused = item.input.genderRole == ChallengeGenderRole.SISTER && item.input.paused,
                excusedPausedDays = item.pausedDays,
                activeDays = item.activeDays,
                activePacePagesPerDay = item.activePace,
                paceProjectionApplied = item.projectionApplied,
                fairPaceHonorBadge = honorBadge,
                lastDeltaPages = item.input.lastDeltaPages,
                lastUpdateMethod = item.input.lastUpdateMethod,
                lastUpdatedAtMillis = item.input.lastUpdatedAtMillis,
                autoSyncFromPlan = item.input.autoSyncFromPlan,
                suspiciousFlag = item.suspiciousFlag
            )
        }

        val familyTotalJuz = ranked.sumOf { (it.actualPages.toDouble() / safeMushaf.toDouble()) * 30.0 }
        val winner = if (effectiveStatus == ChallengeStatus.ENDED) {
            ranked.firstOrNull { it.actualPages > 0 || it.evaluatedPages > 0 }
        } else {
            null
        }

        return ChallengeStandings(
            effectiveStatus = effectiveStatus,
            remainingMillis = remainingMillis,
            elapsedMillis = elapsedMillis,
            familyTotalJuz = familyTotalJuz,
            rankedParticipants = ranked,
            winner = winner
        )
    }

    /**
     * Checks if a physical Mushaf jump requires a spot-check verification quiz (+5 pages or more).
     */
    fun requiresSpotCheckQuiz(
        antiCheatMode: ChallengeAntiCheatMode,
        previousPage: Int,
        newPage: Int
    ): Boolean {
        return antiCheatMode == ChallengeAntiCheatMode.MUSHAF_SPOT_CHECK &&
            (newPage - previousPage) >= 5
    }

    /**
     * Checks if a progress jump exceeds realistic single-session pace (e.g. > 35 pages in one jump
     * or > 30 pages within 15 minutes of last update).
     */
    fun isJumpTooFast(
        previousPage: Int,
        newPage: Int,
        lastUpdatedAtMillis: Long?,
        nowMillis: Long
    ): Boolean {
        val delta = newPage - previousPage
        if (delta <= 0) return false
        if (delta > 60) return true
        if (lastUpdatedAtMillis != null) {
            val elapsedMinutes = ((nowMillis - lastUpdatedAtMillis).coerceAtLeast(0L)) / 60_000.0
            if (elapsedMinutes < 15.0 && delta > 30) return true
            if (elapsedMinutes < 5.0 && delta > 15) return true
        }
        return false
    }

    private fun isSuspiciousUpdate(deltaPages: Int, updateMethod: String): Boolean {
        if (updateMethod == "IN_APP_VERIFIED") return false
        return deltaPages >= 45
    }

    fun formatCountdown(remainingMillis: Long): String {
        if (remainingMillis <= 0L) return "0h 0m"
        val days = remainingMillis / DAY_MILLIS
        val hours = (remainingMillis % DAY_MILLIS) / HOUR_MILLIS
        val minutes = (remainingMillis % HOUR_MILLIS) / 60_000L
        return when {
            days > 0 -> "${days}d ${hours}h"
            hours > 0 -> "${hours}h ${minutes}m"
            else -> "${minutes}m"
        }
    }

    private data class EvaluatedIntermediate(
        val input: ChallengeParticipantInput,
        val actualPages: Int,
        val projectedPages: Int,
        val currentJuz: Int,
        val pausedDays: Double,
        val activeDays: Double,
        val activePace: Double,
        val projectionApplied: Boolean,
        val suspiciousFlag: Boolean
    )
}
