package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.GroupKhatmFirestoreRepository
import com.example.data.LiveGroupCircle
import com.example.model.ChallengeAntiCheatMode
import com.example.model.ChallengeFairPaceMode
import com.example.model.ChallengeGenderRole
import com.example.model.ChallengeStatus
import com.example.model.GroupCircleType
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface GroupCirclesStreamState {
    data object Loading : GroupCirclesStreamState
    data class Success(val circles: List<LiveGroupCircle>) : GroupCirclesStreamState
    data class Error(val message: String) : GroupCirclesStreamState
}

data class GroupSyncUiState(
    val streamState: GroupCirclesStreamState = GroupCirclesStreamState.Loading,
    val selectedCircleId: String? = null,
    val isSubmitting: Boolean = false,
    val pendingSyncCircleIds: Set<String> = emptySet()
) {
    val circles: List<LiveGroupCircle>
        get() = (streamState as? GroupCirclesStreamState.Success)?.circles ?: emptyList()

    val activeCircle: LiveGroupCircle?
        get() = circles.firstOrNull { it.id == selectedCircleId } ?: circles.firstOrNull()
}

class GroupSyncViewModel(
    private val repository: GroupKhatmFirestoreRepository,
    private val currentUserId: String
) : ViewModel() {

    private val selectedCircleId = MutableStateFlow<String?>(null)
    private val isSubmitting = MutableStateFlow(false)

    private val _actionError = MutableStateFlow<String?>(null)
    val actionError: StateFlow<String?> = _actionError.asStateFlow()

    private val _pendingChallengeRulesPreview = MutableStateFlow<LiveGroupCircle?>(null)
    val pendingChallengeRulesPreview: StateFlow<LiveGroupCircle?> =
        _pendingChallengeRulesPreview.asStateFlow()

    private val streamState: StateFlow<GroupCirclesStreamState> = repository
        .observeUserCircles(currentUserId)
        .map<List<LiveGroupCircle>, GroupCirclesStreamState> { circles ->
            GroupCirclesStreamState.Success(circles)
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing live group circles", rootError)
            emit(
                GroupCirclesStreamState.Error(
                    rootError.localizedMessage ?: "Failed to connect to live Group Khatm."
                )
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = GroupCirclesStreamState.Loading
        )

    val syncState: StateFlow<GroupSyncUiState> = combine(
        streamState,
        selectedCircleId,
        isSubmitting,
        repository.pendingSyncCircleIds
    ) { stream, selectedId, submitting, pendingIds ->
        GroupSyncUiState(
            streamState = stream,
            selectedCircleId = selectedId,
            isSubmitting = submitting,
            pendingSyncCircleIds = pendingIds
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = GroupSyncUiState()
    )

    fun selectCircle(circleId: String) {
        selectedCircleId.value = circleId
    }

    fun clearActionError() {
        _actionError.value = null
    }

    fun dismissPendingChallengeRules() {
        _pendingChallengeRulesPreview.value = null
    }

    fun createSharedCircle(
        circleName: String,
        seedSampleClaims: Boolean,
        creatorDisplayName: String,
        onCreated: (String) -> Unit
    ) {
        viewModelScope.launch {
            isSubmitting.value = true
            _actionError.value = null
            repository.createSharedCircle(circleName, seedSampleClaims, creatorDisplayName)
                .onSuccess { newCode ->
                    selectedCircleId.value = newCode
                    onCreated(newCode)
                }
                .onFailure { err ->
                    _actionError.value = err.localizedMessage ?: "Unable to create live circle."
                }
            isSubmitting.value = false
        }
    }

    fun createChallengeCircle(
        circleName: String,
        durationDays: Int,
        mushafPages: Int,
        antiCheatMode: ChallengeAntiCheatMode,
        allowLateJoin: Boolean,
        fairPaceMode: ChallengeFairPaceMode,
        creatorDisplayName: String,
        creatorGenderRole: ChallengeGenderRole,
        onCreated: (String) -> Unit
    ) {
        viewModelScope.launch {
            isSubmitting.value = true
            _actionError.value = null
            repository.createChallengeCircle(
                circleName = circleName,
                durationDays = durationDays,
                mushafPages = mushafPages,
                antiCheatMode = antiCheatMode,
                allowLateJoin = allowLateJoin,
                fairPaceMode = fairPaceMode,
                creatorDisplayName = creatorDisplayName,
                creatorGenderRole = creatorGenderRole
            )
                .onSuccess { newCode ->
                    selectedCircleId.value = newCode
                    onCreated(newCode)
                }
                .onFailure { err ->
                    _actionError.value = err.localizedMessage ?: "Unable to create Family Challenge."
                }
            isSubmitting.value = false
        }
    }

    /**
     * Fetches the circle by invite code first.
     * - If already a member, switches directly to it.
     * - If it's a Shared Juz circle, joins directly.
     * - If it's a 30-Juz Challenge, stores preview in [pendingChallengeRulesPreview] so the user
     *   must read and agree to every rule (and select Brother/Sister) before joining.
     */
    fun initiateJoinByCode(
        rawCode: String,
        onJoined: (String) -> Unit,
        onRequiresRulesAgreement: (LiveGroupCircle) -> Unit
    ) {
        val normalized = rawCode.trim().uppercase().replace(" ", "")
        val alreadyMember = syncState.value.circles.any { it.id == normalized }
        if (alreadyMember) {
            selectedCircleId.value = normalized
            onJoined(normalized)
            return
        }

        viewModelScope.launch {
            isSubmitting.value = true
            _actionError.value = null
            repository.fetchCirclePreviewByCode(normalized)
                .onSuccess { preview ->
                    when (preview.parsedCircleType()) {
                        GroupCircleType.SHARED_JUZ -> {
                            repository.joinSharedCircleByCode(normalized)
                                .onSuccess { joinedCode ->
                                    selectedCircleId.value = joinedCode
                                    onJoined(joinedCode)
                                }
                                .onFailure { err ->
                                    _actionError.value =
                                        err.localizedMessage ?: "Could not join circle $normalized."
                                }
                        }

                        GroupCircleType.CHALLENGE_30_JUZ -> {
                            _pendingChallengeRulesPreview.value = preview
                            onRequiresRulesAgreement(preview)
                        }
                    }
                }
                .onFailure { err ->
                    _actionError.value =
                        err.localizedMessage ?: "No live circle found for code $normalized."
                }
            isSubmitting.value = false
        }
    }

    fun confirmJoinChallengeWithRules(
        circleId: String,
        displayName: String,
        genderRole: ChallengeGenderRole,
        agreedToAllRules: Boolean,
        onJoined: (String) -> Unit
    ) {
        viewModelScope.launch {
            isSubmitting.value = true
            _actionError.value = null
            repository.joinChallengeWithRulesAgreement(
                circleId = circleId,
                displayName = displayName,
                genderRole = genderRole,
                agreedToAllRules = agreedToAllRules
            )
                .onSuccess { joinedCode ->
                    _pendingChallengeRulesPreview.value = null
                    selectedCircleId.value = joinedCode
                    onJoined(joinedCode)
                }
                .onFailure { err ->
                    _actionError.value =
                        err.localizedMessage ?: "Could not join challenge $circleId."
                }
            isSubmitting.value = false
        }
    }

    fun startChallenge(onStarted: () -> Unit) {
        val circle = syncState.value.activeCircle ?: return
        viewModelScope.launch {
            isSubmitting.value = true
            _actionError.value = null
            repository.startChallenge(circle.id, circle.challengeDurationDays)
                .onSuccess { onStarted() }
                .onFailure { err ->
                    _actionError.value = err.localizedMessage ?: "Unable to start challenge."
                }
            isSubmitting.value = false
        }
    }

    fun endChallengeEarly(isOnline: Boolean, offlineErrorMessage: String, onEnded: () -> Unit) {
        val circle = syncState.value.activeCircle ?: return
        if (!isOnline) {
            _actionError.value = offlineErrorMessage
            return
        }
        viewModelScope.launch {
            isSubmitting.value = true
            _actionError.value = null
            repository.endChallengeEarly(circle.id)
                .onSuccess { onEnded() }
                .onFailure { err ->
                    _actionError.value = err.localizedMessage ?: "Unable to end challenge early."
                }
            isSubmitting.value = false
        }
    }

    fun startNewChallengeRound(onReset: () -> Unit) {
        val circle = syncState.value.activeCircle ?: return
        viewModelScope.launch {
            isSubmitting.value = true
            _actionError.value = null
            repository.startNewChallengeRound(circle)
                .onSuccess { onReset() }
                .onFailure { err ->
                    _actionError.value = err.localizedMessage ?: "Unable to start new round."
                }
            isSubmitting.value = false
        }
    }

    fun updateChallengeProgress(
        newPage: Int,
        updateMethod: String,
        autoSyncFromPlan: Boolean,
        onUpdated: () -> Unit
    ) {
        val circle = syncState.value.activeCircle ?: return
        viewModelScope.launch {
            isSubmitting.value = true
            _actionError.value = null
            repository.updateOwnChallengeProgress(
                circle = circle,
                newPage = newPage,
                updateMethod = updateMethod,
                autoSyncFromPlan = autoSyncFromPlan
            )
                .onSuccess { onUpdated() }
                .onFailure { err ->
                    _actionError.value = err.localizedMessage ?: "Failed to update progress."
                }
            isSubmitting.value = false
        }
    }

    fun toggleSistersExcusedPause(shouldPause: Boolean, onUpdated: () -> Unit = {}) {
        val circle = syncState.value.activeCircle ?: return
        viewModelScope.launch {
            isSubmitting.value = true
            _actionError.value = null
            repository.toggleSistersExcusedPause(circle, shouldPause)
                .onSuccess { onUpdated() }
                .onFailure { err ->
                    _actionError.value = err.localizedMessage ?: "Failed to update pause status."
                }
            isSubmitting.value = false
        }
    }

    fun toggleAutoSyncFromPlan(enabled: Boolean, personalCurrentPage: Int) {
        val circle = syncState.value.activeCircle ?: return
        val me = circle.participants[currentUserId] ?: return
        val targetPage = if (enabled && personalCurrentPage > me.currentPage) {
            personalCurrentPage.coerceIn(0, circle.challengeMushafPages)
        } else {
            me.currentPage
        }
        val method = if (enabled && targetPage != me.currentPage) "AUTO_SYNC" else me.lastUpdateMethod
        viewModelScope.launch {
            repository.updateOwnChallengeProgress(
                circle = circle,
                newPage = targetPage,
                updateMethod = method,
                autoSyncFromPlan = enabled
            ).onFailure { err ->
                _actionError.value = err.localizedMessage ?: "Failed to toggle auto-sync."
            }
        }
    }

    fun syncPersonalPlanProgress(personalCurrentPage: Int) {
        val nowMillis = System.currentTimeMillis()
        val candidates = syncState.value.circles.filter { circle ->
            if (circle.parsedCircleType() != GroupCircleType.CHALLENGE_30_JUZ) return@filter false
            if (circle.parsedChallengeStatus() != ChallengeStatus.ACTIVE) return@filter false
            val endsAtMillis = circle.endsAt?.toDate()?.time
            if (endsAtMillis != null && nowMillis >= endsAtMillis) return@filter false
            val me = circle.participants[currentUserId] ?: return@filter false
            val targetPage = personalCurrentPage.coerceIn(0, circle.challengeMushafPages)
            me.autoSyncFromPlan && !me.paused && me.currentPage != targetPage
        }
        if (candidates.isEmpty()) return

        viewModelScope.launch {
            candidates.forEach { circle ->
                val targetPage = personalCurrentPage.coerceIn(0, circle.challengeMushafPages)
                repository.updateOwnChallengeProgress(
                    circle = circle,
                    newPage = targetPage,
                    updateMethod = "AUTO_SYNC",
                    autoSyncFromPlan = true
                )
            }
        }
    }

    fun claimJuz(juzNumber: Int, readerName: String) {
        val circle = syncState.value.activeCircle ?: return
        viewModelScope.launch {
            repository.claimJuz(circle.id, juzNumber, readerName)
                .onFailure { err ->
                    _actionError.value = err.localizedMessage ?: "Failed to claim Juz $juzNumber."
                }
        }
    }

    fun toggleJuzCompleted(juzNumber: Int) {
        val circle = syncState.value.activeCircle ?: return
        val current = circle.claims[juzNumber.toString()] ?: return
        viewModelScope.launch {
            repository.toggleJuzCompleted(circle.id, juzNumber, !current.completed)
                .onFailure { err ->
                    _actionError.value = err.localizedMessage ?: "Failed to update Juz $juzNumber."
                }
        }
    }

    fun releaseJuz(juzNumber: Int) {
        val circle = syncState.value.activeCircle ?: return
        viewModelScope.launch {
            repository.releaseJuz(circle.id, juzNumber)
                .onFailure { err ->
                    _actionError.value = err.localizedMessage ?: "Failed to release Juz $juzNumber."
                }
        }
    }

    fun updateCircle(circleName: String, resetAllClaims: Boolean, onUpdated: () -> Unit) {
        val circle = syncState.value.activeCircle ?: return
        viewModelScope.launch {
            isSubmitting.value = true
            repository.updateCircleDetails(circle.id, circleName, resetAllClaims)
                .onSuccess { onUpdated() }
                .onFailure { err ->
                    _actionError.value = err.localizedMessage ?: "Failed to update circle."
                }
            isSubmitting.value = false
        }
    }

    fun leaveOrDeleteActiveCircle(onDone: (String) -> Unit) {
        val circle = syncState.value.activeCircle ?: return
        val isOwner = circle.ownerId == currentUserId
        viewModelScope.launch {
            isSubmitting.value = true
            val result = if (isOwner) {
                repository.deleteCircle(circle.id)
            } else {
                repository.leaveCircle(circle)
            }
            result
                .onSuccess {
                    selectedCircleId.value = null
                    onDone(if (isOwner) "Circle deleted" else "Left circle")
                }
                .onFailure { err ->
                    _actionError.value = err.localizedMessage ?: "Action failed."
                }
            isSubmitting.value = false
        }
    }

    private companion object {
        const val TAG = "GroupSyncVM"
    }
}
