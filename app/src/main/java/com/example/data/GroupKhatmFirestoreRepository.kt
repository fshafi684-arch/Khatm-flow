package com.example.data

import android.content.Context
import androidx.annotation.Keep
import com.example.R
import com.example.domain.BackupAndGroupHelper
import com.example.domain.ChallengeEvaluator
import com.example.domain.ChallengeParticipantInput
import com.example.domain.ChallengeStandings
import com.example.model.ChallengeAntiCheatMode
import com.example.model.ChallengeFairPaceMode
import com.example.model.ChallengeGenderRole
import com.example.model.ChallengeStatus
import com.example.model.GroupCircleType
import com.example.model.GroupJuzClaim
import com.example.model.GroupKhatmCircle
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.security.SecureRandom
import java.util.Date

@Keep
@IgnoreExtraProperties
data class LiveGroupJuzClaim(
    val readerName: String = "",
    val completed: Boolean = false,
    val claimedByUid: String = ""
)

@Keep
@IgnoreExtraProperties
data class LiveChallengeParticipant(
    val uid: String = "",
    val displayName: String = "",
    val genderRole: String = ChallengeGenderRole.BROTHER.name,
    val agreedToRules: Boolean = false,
    val agreedAt: Timestamp? = null,
    val currentPage: Int = 0,
    val autoSyncFromPlan: Boolean = false,
    val paused: Boolean = false,
    val pausedAt: Timestamp? = null,
    val accumulatedPausedMillis: Long = 0L,
    val finishedAllAt: Timestamp? = null,
    val lastDeltaPages: Int = 0,
    val lastUpdateMethod: String = "MANUAL",
    val lastUpdatedAt: Timestamp? = null
) {
    fun parsedGenderRole(): ChallengeGenderRole =
        ChallengeGenderRole.entries.firstOrNull { it.name == genderRole } ?: ChallengeGenderRole.BROTHER

    fun toEvaluatorInput(): ChallengeParticipantInput = ChallengeParticipantInput(
        uid = uid,
        displayName = displayName.ifBlank { "Reader" },
        genderRole = parsedGenderRole(),
        agreedToRules = agreedToRules,
        currentPage = currentPage,
        autoSyncFromPlan = autoSyncFromPlan,
        paused = paused,
        pausedAtMillis = pausedAt?.toDate()?.time,
        accumulatedPausedMillis = accumulatedPausedMillis.coerceAtLeast(0L),
        finishedAllAtMillis = finishedAllAt?.toDate()?.time,
        lastDeltaPages = lastDeltaPages,
        lastUpdateMethod = lastUpdateMethod,
        lastUpdatedAtMillis = lastUpdatedAt?.toDate()?.time
    )
}

@Keep
@IgnoreExtraProperties
data class LiveGroupCircle(
    @DocumentId val id: String = "",
    val circleName: String = "",
    val inviteCode: String = "",
    val ownerId: String = "",
    val memberUids: List<String> = emptyList(),
    val claims: Map<String, LiveGroupJuzClaim> = emptyMap(),
    val circleType: String = GroupCircleType.SHARED_JUZ.name,
    val challengeStatus: String = ChallengeStatus.LOBBY.name,
    val challengeDurationDays: Int = 30,
    val challengeMushafPages: Int = 604,
    val antiCheatMode: String = ChallengeAntiCheatMode.MUSHAF_SPOT_CHECK.name,
    val allowLateJoin: Boolean = false,
    val fairPaceMode: String = ChallengeFairPaceMode.COMPETE_ON_RANK.name,
    val startedAt: Timestamp? = null,
    val endsAt: Timestamp? = null,
    val participants: Map<String, LiveChallengeParticipant> = emptyMap(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun parsedCircleType(): GroupCircleType =
        GroupCircleType.entries.firstOrNull { it.name == circleType } ?: GroupCircleType.SHARED_JUZ

    fun parsedChallengeStatus(): ChallengeStatus =
        ChallengeStatus.entries.firstOrNull { it.name == challengeStatus } ?: ChallengeStatus.LOBBY

    fun parsedAntiCheatMode(): ChallengeAntiCheatMode =
        ChallengeAntiCheatMode.entries.firstOrNull { it.name == antiCheatMode }
            ?: ChallengeAntiCheatMode.MUSHAF_SPOT_CHECK

    fun parsedFairPaceMode(): ChallengeFairPaceMode =
        ChallengeFairPaceMode.entries.firstOrNull { it.name == fairPaceMode }
            ?: ChallengeFairPaceMode.COMPETE_ON_RANK

    fun evaluateChallenge(nowMillis: Long = System.currentTimeMillis()): ChallengeStandings {
        return ChallengeEvaluator.evaluate(
            rawStatus = parsedChallengeStatus(),
            startedAtMillis = startedAt?.toDate()?.time,
            endsAtMillis = endsAt?.toDate()?.time,
            durationDays = challengeDurationDays,
            mushafPages = challengeMushafPages,
            fairPaceMode = parsedFairPaceMode(),
            participants = participants.values.map { it.toEvaluatorInput() },
            nowMillis = nowMillis
        )
    }

    fun toUiCircle(): GroupKhatmCircle {
        val mappedClaims = claims.entries
            .mapNotNull { (key, value) ->
                val juz = key.toIntOrNull() ?: return@mapNotNull null
                if (juz !in 1..30 || value.readerName.isBlank()) return@mapNotNull null
                juz to GroupJuzClaim(
                    readerName = value.readerName,
                    isCompleted = value.completed
                )
            }
            .sortedBy { it.first }
            .toMap(linkedMapOf())
        return GroupKhatmCircle(
            circleName = circleName.ifBlank { "Family Ramadan Khatm" },
            claims = mappedClaims
        )
    }
}

class GroupKhatmFirestoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val _pendingSyncCircleIds = kotlinx.coroutines.flow.MutableStateFlow<Set<String>>(emptySet())
    val pendingSyncCircleIds: kotlinx.coroutines.flow.StateFlow<Set<String>> = _pendingSyncCircleIds

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        check(!uid.isNullOrBlank()) {
            "User must be signed in with Google before accessing live Group Khatm."
        }
        return uid
    }

    fun observeUserCircles(userId: String): Flow<List<LiveGroupCircle>> = flow {
        require(userId.isNotBlank()) { "Authenticated userId is required." }
        val collectionPath = COLLECTION_CIRCLES
        emitAll(
            db.collection(COLLECTION_CIRCLES)
                .whereArrayContains("memberUids", userId)
                .snapshots()
                .map { querySnapshot ->
                    val pendingIds = mutableSetOf<String>()
                    val parsed = querySnapshot.documents.mapNotNull { doc ->
                        if (doc.metadata.hasPendingWrites()) {
                            pendingIds.add(doc.id)
                        }
                        runCatching {
                            doc.toObject(
                                LiveGroupCircle::class.java,
                                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                            )
                        }.getOrNull()
                    }.sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                    _pendingSyncCircleIds.value = pendingIds
                    parsed
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, collectionPath)
                    }
                    throw error
                }
        )
    }

    suspend fun fetchCirclePreviewByCode(rawCode: String): Result<LiveGroupCircle> {
        val code = rawCode.trim().uppercase().replace(" ", "")
        val docPath = "$COLLECTION_CIRCLES/$code"
        return try {
            requireUserId()
            require(isValidCircleId(code)) {
                "Enter a valid invite code (4+ letters or numbers)."
            }
            val snapshot = db.collection(COLLECTION_CIRCLES).document(code).get().await()
            if (!snapshot.exists()) {
                return Result.failure(IllegalArgumentException("No live circle found for code $code."))
            }
            val circle = snapshot.toObject(
                LiveGroupCircle::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: return Result.failure(IllegalStateException("Unable to read circle details."))
            Result.success(circle)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docPath)
            Result.failure(e)
        }
    }

    suspend fun createSharedCircle(
        circleName: String,
        seedSampleClaims: Boolean,
        creatorDisplayName: String
    ): Result<String> {
        var docPath = COLLECTION_CIRCLES
        return try {
            val uid = requireUserId()
            val cleanName = circleName.trim().take(60)
            require(cleanName.isNotEmpty()) { "Circle name cannot be empty." }

            val inviteCode = generateInviteCode()
            val docRef = db.collection(COLLECTION_CIRCLES).document(inviteCode)
            docPath = docRef.path

            val safeCreatorLabel = creatorDisplayName.trim()
                .substringBefore(" ")
                .ifBlank { "Me" }
                .take(28)

            val initialClaims: Map<String, Map<String, Any>> = if (seedSampleClaims) {
                BackupAndGroupHelper.defaultSampleGroupCircle().claims.entries.associate { (juz, claim) ->
                    juz.toString() to mapOf(
                        "readerName" to if (claim.readerName == "Me") safeCreatorLabel else claim.readerName,
                        "completed" to claim.isCompleted,
                        "claimedByUid" to uid
                    )
                }
            } else {
                emptyMap()
            }

            val payload = mapOf(
                "circleName" to cleanName,
                "inviteCode" to inviteCode,
                "ownerId" to uid,
                "memberUids" to listOf(uid),
                "claims" to initialClaims,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(inviteCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun createChallengeCircle(
        circleName: String,
        durationDays: Int,
        mushafPages: Int,
        antiCheatMode: ChallengeAntiCheatMode,
        allowLateJoin: Boolean,
        fairPaceMode: ChallengeFairPaceMode,
        creatorDisplayName: String,
        creatorGenderRole: ChallengeGenderRole
    ): Result<String> {
        var docPath = COLLECTION_CIRCLES
        return try {
            val uid = requireUserId()
            val cleanName = circleName.trim().take(60)
            require(cleanName.isNotEmpty()) { "Challenge name cannot be empty." }
            val safeDuration = durationDays.coerceIn(1, 90)
            val safeMushaf = mushafPages.coerceIn(100, 1000)
            val safeReader = creatorDisplayName.trim().ifBlank { "Me" }.take(28)

            val inviteCode = generateInviteCode()
            val docRef = db.collection(COLLECTION_CIRCLES).document(inviteCode)
            docPath = docRef.path

            val ownerParticipant = buildParticipantMap(
                uid = uid,
                displayName = safeReader,
                genderRole = creatorGenderRole,
                agreedToRules = true,
                includeAgreedAt = true,
                currentPage = 0,
                autoSyncFromPlan = false,
                paused = false,
                includePausedAt = false,
                accumulatedPausedMillis = 0L,
                includeFinishedAllAt = false,
                lastDeltaPages = 0,
                lastUpdateMethod = "MANUAL",
                includeLastUpdatedAt = true
            )

            val payload = mapOf(
                "circleName" to cleanName,
                "inviteCode" to inviteCode,
                "ownerId" to uid,
                "memberUids" to listOf(uid),
                "claims" to emptyMap<String, Any>(),
                "circleType" to GroupCircleType.CHALLENGE_30_JUZ.name,
                "challengeStatus" to ChallengeStatus.LOBBY.name,
                "challengeDurationDays" to safeDuration,
                "challengeMushafPages" to safeMushaf,
                "antiCheatMode" to antiCheatMode.name,
                "allowLateJoin" to allowLateJoin,
                "fairPaceMode" to fairPaceMode.name,
                "participants" to mapOf(uid to ownerParticipant),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(inviteCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun joinSharedCircleByCode(rawCode: String): Result<String> {
        val code = rawCode.trim().uppercase().replace(" ", "")
        var docPath = "$COLLECTION_CIRCLES/$code"
        return try {
            val uid = requireUserId()
            require(isValidCircleId(code)) {
                "Enter a valid invite code (4+ letters or numbers)."
            }
            val docRef = db.collection(COLLECTION_CIRCLES).document(code)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "memberUids" to FieldValue.arrayUnion(uid),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(code)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(friendlyJoinError(e, code))
        }
    }

    suspend fun joinChallengeWithRulesAgreement(
        circleId: String,
        displayName: String,
        genderRole: ChallengeGenderRole,
        agreedToAllRules: Boolean
    ): Result<String> {
        val code = circleId.trim().uppercase().replace(" ", "")
        var docPath = "$COLLECTION_CIRCLES/$code"
        return try {
            val uid = requireUserId()
            require(isValidCircleId(code)) { "Invalid challenge invite code." }
            require(agreedToAllRules) { "You must read and agree to all challenge rules before joining." }
            val cleanName = displayName.trim().take(28)
            require(cleanName.isNotEmpty()) { "Enter your display name." }

            val participantMap = buildParticipantMap(
                uid = uid,
                displayName = cleanName,
                genderRole = genderRole,
                agreedToRules = true,
                includeAgreedAt = true,
                currentPage = 0,
                autoSyncFromPlan = false,
                paused = false,
                includePausedAt = false,
                accumulatedPausedMillis = 0L,
                includeFinishedAllAt = false,
                lastDeltaPages = 0,
                lastUpdateMethod = "MANUAL",
                includeLastUpdatedAt = true
            )

            val docRef = db.collection(COLLECTION_CIRCLES).document(code)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "memberUids" to FieldValue.arrayUnion(uid),
                    "participants.$uid" to participantMap,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(code)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(friendlyJoinError(e, code))
        }
    }

    suspend fun startChallenge(circleId: String, durationDays: Int): Result<Unit> {
        var docPath = "$COLLECTION_CIRCLES/$circleId"
        return try {
            requireUserId()
            require(isValidCircleId(circleId)) { "Invalid circle ID." }
            val safeDuration = durationDays.coerceIn(1, 90)
            val endsAtDate = Date(System.currentTimeMillis() + safeDuration * 86_400_000L)

            val docRef = db.collection(COLLECTION_CIRCLES).document(circleId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "challengeStatus" to ChallengeStatus.ACTIVE.name,
                    "startedAt" to FieldValue.serverTimestamp(),
                    "endsAt" to Timestamp(endsAtDate),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun endChallengeEarly(circleId: String): Result<Unit> {
        var docPath = "$COLLECTION_CIRCLES/$circleId"
        return try {
            requireUserId()
            require(isValidCircleId(circleId)) { "Invalid circle ID." }
            val docRef = db.collection(COLLECTION_CIRCLES).document(circleId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "challengeStatus" to ChallengeStatus.ENDED.name,
                    "endsAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun startNewChallengeRound(circle: LiveGroupCircle): Result<Unit> {
        var docPath = "$COLLECTION_CIRCLES/${circle.id}"
        return try {
            requireUserId()
            require(isValidCircleId(circle.id)) { "Invalid circle ID." }
            val resetParticipants = circle.memberUids.associateWith { memberUid ->
                val prev = circle.participants[memberUid]
                buildParticipantMap(
                    uid = memberUid,
                    displayName = prev?.displayName?.ifBlank { "Reader" } ?: "Reader",
                    genderRole = prev?.parsedGenderRole() ?: ChallengeGenderRole.BROTHER,
                    agreedToRules = true,
                    includeAgreedAt = false,
                    currentPage = 0,
                    autoSyncFromPlan = prev?.autoSyncFromPlan ?: false,
                    paused = false,
                    includePausedAt = false,
                    accumulatedPausedMillis = 0L,
                    includeFinishedAllAt = false,
                    lastDeltaPages = 0,
                    lastUpdateMethod = "MANUAL",
                    includeLastUpdatedAt = true
                )
            }
            val docRef = db.collection(COLLECTION_CIRCLES).document(circle.id)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "challengeStatus" to ChallengeStatus.LOBBY.name,
                    "startedAt" to FieldValue.delete(),
                    "endsAt" to FieldValue.delete(),
                    "participants" to resetParticipants,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateOwnChallengeProgress(
        circle: LiveGroupCircle,
        newPage: Int,
        updateMethod: String,
        autoSyncFromPlan: Boolean
    ): Result<Unit> {
        var docPath = "$COLLECTION_CIRCLES/${circle.id}"
        return try {
            val uid = requireUserId()
            require(isValidCircleId(circle.id)) { "Invalid circle ID." }
            val current = circle.participants[uid]
                ?: return Result.failure(IllegalStateException("Join the challenge before updating progress."))
            val maxPages = circle.challengeMushafPages.coerceAtLeast(1)
            val clampedNew = newPage.coerceIn(0, maxPages)
            val delta = clampedNew - current.currentPage

            val reachedFullNow = clampedNew >= maxPages && current.finishedAllAt == null
            val alreadyFinished = clampedNew >= maxPages && current.finishedAllAt != null

            val participantMap = mutableMapOf<String, Any>(
                "uid" to uid,
                "displayName" to current.displayName.ifBlank { "Me" }.take(28),
                "genderRole" to current.parsedGenderRole().name,
                "agreedToRules" to true,
                "currentPage" to clampedNew,
                "autoSyncFromPlan" to autoSyncFromPlan,
                "paused" to (current.paused && current.parsedGenderRole() == ChallengeGenderRole.SISTER),
                "accumulatedPausedMillis" to current.accumulatedPausedMillis.coerceAtLeast(0L),
                "lastDeltaPages" to delta,
                "lastUpdateMethod" to updateMethod,
                "lastUpdatedAt" to FieldValue.serverTimestamp()
            )
            current.agreedAt?.let { participantMap["agreedAt"] = it }
            if (current.paused && current.parsedGenderRole() == ChallengeGenderRole.SISTER && current.pausedAt != null) {
                participantMap["pausedAt"] = current.pausedAt
            }
            if (reachedFullNow) {
                participantMap["finishedAllAt"] = FieldValue.serverTimestamp()
            } else if (alreadyFinished && current.finishedAllAt != null) {
                participantMap["finishedAllAt"] = current.finishedAllAt
            }

            val docRef = db.collection(COLLECTION_CIRCLES).document(circle.id)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "participants.$uid" to participantMap,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(friendlyChallengeWriteError(e))
        }
    }

    suspend fun toggleSistersExcusedPause(
        circle: LiveGroupCircle,
        shouldPause: Boolean
    ): Result<Unit> {
        var docPath = "$COLLECTION_CIRCLES/${circle.id}"
        return try {
            val uid = requireUserId()
            val current = circle.participants[uid]
                ?: return Result.failure(IllegalStateException("Participant not found."))
            if (current.parsedGenderRole() != ChallengeGenderRole.SISTER) {
                return Result.failure(
                    IllegalStateException("Excused Pause in Family Challenge is only enabled for Sisters.")
                )
            }

            val nowMillis = System.currentTimeMillis()
            val updatedAccumulated = if (!shouldPause && current.paused && current.pausedAt != null) {
                val delta = (nowMillis - current.pausedAt.toDate().time).coerceAtLeast(0L)
                current.accumulatedPausedMillis.coerceAtLeast(0L) + delta
            } else {
                current.accumulatedPausedMillis.coerceAtLeast(0L)
            }

            val participantMap = mutableMapOf<String, Any>(
                "uid" to uid,
                "displayName" to current.displayName.ifBlank { "Me" }.take(28),
                "genderRole" to ChallengeGenderRole.SISTER.name,
                "agreedToRules" to true,
                "currentPage" to current.currentPage.coerceIn(0, circle.challengeMushafPages),
                "autoSyncFromPlan" to current.autoSyncFromPlan,
                "paused" to shouldPause,
                "accumulatedPausedMillis" to updatedAccumulated,
                "lastDeltaPages" to current.lastDeltaPages,
                "lastUpdateMethod" to current.lastUpdateMethod.ifBlank { "MANUAL" },
                "lastUpdatedAt" to FieldValue.serverTimestamp()
            )
            current.agreedAt?.let { participantMap["agreedAt"] = it }
            current.finishedAllAt?.let { participantMap["finishedAllAt"] = it }
            if (shouldPause) {
                participantMap["pausedAt"] = FieldValue.serverTimestamp()
            }

            val docRef = db.collection(COLLECTION_CIRCLES).document(circle.id)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "participants.$uid" to participantMap,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(friendlyChallengeWriteError(e))
        }
    }

    suspend fun claimJuz(
        circleId: String,
        juzNumber: Int,
        readerName: String
    ): Result<Unit> {
        var docPath = "$COLLECTION_CIRCLES/$circleId"
        return try {
            val uid = requireUserId()
            require(isValidCircleId(circleId)) { "Invalid circle ID." }
            require(juzNumber in 1..30) { "Juz must be between 1 and 30." }
            val cleanedReader = readerName.trim().take(28)
            require(cleanedReader.isNotEmpty()) { "Participant name cannot be empty." }

            val docRef = db.collection(COLLECTION_CIRCLES).document(circleId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "claims.$juzNumber" to mapOf(
                        "readerName" to cleanedReader,
                        "completed" to false,
                        "claimedByUid" to uid
                    ),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleJuzCompleted(
        circleId: String,
        juzNumber: Int,
        completed: Boolean
    ): Result<Unit> {
        var docPath = "$COLLECTION_CIRCLES/$circleId"
        return try {
            requireUserId()
            require(isValidCircleId(circleId)) { "Invalid circle ID." }
            require(juzNumber in 1..30) { "Juz must be between 1 and 30." }

            val docRef = db.collection(COLLECTION_CIRCLES).document(circleId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "claims.$juzNumber.completed" to completed,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun releaseJuz(circleId: String, juzNumber: Int): Result<Unit> {
        var docPath = "$COLLECTION_CIRCLES/$circleId"
        return try {
            requireUserId()
            require(isValidCircleId(circleId)) { "Invalid circle ID." }
            require(juzNumber in 1..30) { "Juz must be between 1 and 30." }

            val docRef = db.collection(COLLECTION_CIRCLES).document(circleId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "claims.$juzNumber" to FieldValue.delete(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateCircleDetails(
        circleId: String,
        circleName: String,
        resetAllClaims: Boolean
    ): Result<Unit> {
        var docPath = "$COLLECTION_CIRCLES/$circleId"
        return try {
            requireUserId()
            require(isValidCircleId(circleId)) { "Invalid circle ID." }
            val cleanName = circleName.trim().take(60)
            require(cleanName.isNotEmpty()) { "Circle name cannot be empty." }

            val docRef = db.collection(COLLECTION_CIRCLES).document(circleId)
            docPath = docRef.path
            val updates = mutableMapOf<String, Any>(
                "circleName" to cleanName,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (resetAllClaims) {
                updates["claims"] = emptyMap<String, Any>()
            }
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun leaveCircle(circle: LiveGroupCircle): Result<Unit> {
        var docPath = "$COLLECTION_CIRCLES/${circle.id}"
        return try {
            val uid = requireUserId()
            require(isValidCircleId(circle.id)) { "Invalid circle ID." }
            val docRef = db.collection(COLLECTION_CIRCLES).document(circle.id)
            docPath = docRef.path
            val updates = mutableMapOf<String, Any>(
                "memberUids" to FieldValue.arrayRemove(uid),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (circle.parsedCircleType() == GroupCircleType.CHALLENGE_30_JUZ && circle.participants.containsKey(uid)) {
                updates["participants.$uid"] = FieldValue.delete()
            }
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCircle(circleId: String): Result<Unit> {
        var docPath = "$COLLECTION_CIRCLES/$circleId"
        return try {
            requireUserId()
            require(isValidCircleId(circleId)) { "Invalid circle ID." }
            val docRef = db.collection(COLLECTION_CIRCLES).document(circleId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    private fun buildParticipantMap(
        uid: String,
        displayName: String,
        genderRole: ChallengeGenderRole,
        agreedToRules: Boolean,
        includeAgreedAt: Boolean,
        currentPage: Int,
        autoSyncFromPlan: Boolean,
        paused: Boolean,
        includePausedAt: Boolean,
        accumulatedPausedMillis: Long,
        includeFinishedAllAt: Boolean,
        lastDeltaPages: Int,
        lastUpdateMethod: String,
        includeLastUpdatedAt: Boolean
    ): Map<String, Any> = buildMap {
        put("uid", uid)
        put("displayName", displayName)
        put("genderRole", genderRole.name)
        put("agreedToRules", agreedToRules)
        if (includeAgreedAt) put("agreedAt", FieldValue.serverTimestamp())
        put("currentPage", currentPage)
        put("autoSyncFromPlan", autoSyncFromPlan)
        put("paused", paused && genderRole == ChallengeGenderRole.SISTER)
        if (includePausedAt && genderRole == ChallengeGenderRole.SISTER) {
            put("pausedAt", FieldValue.serverTimestamp())
        }
        put("accumulatedPausedMillis", accumulatedPausedMillis.coerceAtLeast(0L))
        if (includeFinishedAllAt) put("finishedAllAt", FieldValue.serverTimestamp())
        put("lastDeltaPages", lastDeltaPages)
        put("lastUpdateMethod", lastUpdateMethod)
        if (includeLastUpdatedAt) put("lastUpdatedAt", FieldValue.serverTimestamp())
    }

    private fun friendlyJoinError(e: Exception, code: String): Exception {
        val firestoreEx = e as? FirebaseFirestoreException
        return when (firestoreEx?.code) {
            FirebaseFirestoreException.Code.NOT_FOUND ->
                IllegalArgumentException("No live circle found for code $code.")
            FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                IllegalArgumentException("Could not join circle $code. Joins may be locked or circle is full.")
            else -> e
        }
    }

    private fun friendlyChallengeWriteError(e: Exception): Exception {
        val firestoreEx = e as? FirebaseFirestoreException
        return if (firestoreEx?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
            IllegalStateException("Challenge is locked or already ended by server deadline.")
        } else {
            e
        }
    }

    companion object {
        const val COLLECTION_CIRCLES = "group_circles"
        private const val CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        private val random = SecureRandom()
        private val validIdRegex = Regex("^[a-zA-Z0-9_\\-]+$")

        fun isValidCircleId(id: String): Boolean {
            return id.length in 4..128 && validIdRegex.matches(id)
        }

        fun generateInviteCode(): String {
            val suffix = buildString(6) {
                repeat(6) {
                    append(CODE_ALPHABET[random.nextInt(CODE_ALPHABET.length)])
                }
            }
            return "KF$suffix"
        }
    }
}
