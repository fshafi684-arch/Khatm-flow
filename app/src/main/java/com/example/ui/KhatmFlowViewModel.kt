package com.example.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.BundledQuranIndex
import com.example.data.BundledQuranRepository
import com.example.data.KhatmFlowNetworkClient
import com.example.data.MushafDownloadProgress
import com.example.data.MushafPageRepository
import com.example.data.PlanPreferencesRepository
import com.example.data.QuranPageCacheStore
import com.example.data.TasbihSavedState
import com.example.data.TefsirRepository
import com.example.data.TefsirStoreState
import com.example.domain.BackupAndGroupHelper
import com.example.domain.DateHelper
import com.example.domain.HijriCalendarHelper
import com.example.domain.KhatmFlowBackupData
import com.example.domain.PacingCalculator
import com.example.domain.PrayerTimesHelper
import com.example.domain.QuranSpotCheckCatalog
import com.example.domain.ReadingBookmark
import com.example.domain.ReadingBookmarkCodec
import com.example.domain.ReadingCoachHelper
import com.example.domain.RecentReadEntry
import com.example.model.AppLanguage
import com.example.model.AppSettings
import com.example.model.CityPreset
import com.example.model.DailySplitMode
import com.example.model.DashboardSummary
import com.example.model.GroupJuzClaim
import com.example.model.GroupKhatmCircle
import com.example.model.JuzRoadmapItem
import com.example.model.ArabicFontOption
import com.example.model.MosqueMapStyle
import com.example.model.MushafPageTint
import com.example.model.PrayerSlot
import com.example.model.PrayerTimesCache
import com.example.model.QuranPageContent
import com.example.model.ReaderDisplayMode
import com.example.model.ReadingPlan
import com.example.model.ResumePausePreview
import com.example.model.TefsirLanguage
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class DashboardTab {
    TODAY,
    ROADMAP,
    GROUP
}

data class SetupDraft(
    val khatmCount: Int = 1,
    val targetDateIso: String = DateHelper.RAMADAN_START_ISO,
    val mushafPagesInput: String = "604",
    val splitMode: DailySplitMode = DailySplitMode.FIVE_PRAYERS
) {
    val parsedMushafPages: Int
        get() = mushafPagesInput.toIntOrNull()?.coerceIn(1, 2000) ?: 604

    val isMushafValid: Boolean
        get() = (mushafPagesInput.toIntOrNull() ?: 0) in 1..2000
}

data class QuranReaderUiState(
    val title: String,
    val targetSlot: PrayerSlot?,
    val displayStartPage: Int,
    val displayEndPage: Int,
    val madaniPages: List<Int>,
    val selectedPageIndex: Int = 0,
    val loadedPages: Map<Int, QuranPageContent> = emptyMap(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val isFullBrowser: Boolean = false
) {
    val currentMadaniPage: Int
        get() = madaniPages.getOrElse(selectedPageIndex) { madaniPages.firstOrNull() ?: 1 }
}

sealed interface KhatmFlowUiState {
    val settings: AppSettings

    data class Loading(
        override val settings: AppSettings = AppSettings()
    ) : KhatmFlowUiState

    data class Setup(
        val draft: SetupDraft,
        override val settings: AppSettings
    ) : KhatmFlowUiState

    data class Dashboard(
        val plan: ReadingPlan,
        val summary: DashboardSummary,
        val effectiveDateIso: String,
        val hijriDateText: String,
        val isHijriLiveSynced: Boolean = false,
        val ramadanCountdownDays: Int,
        val simulatedDayOffset: Int,
        val selectedTab: DashboardTab,
        val selectedRoadmapKhatm: Int,
        val roadmapItems: List<JuzRoadmapItem>,
        val groupKhatm: GroupKhatmCircle,
        val prayerTimes: PrayerTimesCache,
        val nextUpcomingPrayer: PrayerSlot,
        val missedPrayersToday: List<PrayerSlot>,
        val isFridayToday: Boolean,
        val isRefreshingPrayerTimes: Boolean,
        val prayerTimesError: String?,
        override val settings: AppSettings,
        val resumePausePreview: ResumePausePreview? = null,
        val pageInputError: String? = null
    ) : KhatmFlowUiState
}

class KhatmFlowViewModel(
    private val repository: PlanPreferencesRepository,
    private val networkClient: KhatmFlowNetworkClient,
    private val quranCacheStore: QuranPageCacheStore,
    private val bundledQuranRepository: BundledQuranRepository,
    private val tefsirRepository: TefsirRepository,
    val mushafPageRepository: MushafPageRepository
) : ViewModel() {

    private val setupDraft = MutableStateFlow(
        SetupDraft(
            khatmCount = 1,
            targetDateIso = defaultTargetDateIso(),
            mushafPagesInput = "604",
            splitMode = DailySplitMode.FIVE_PRAYERS
        )
    )
    private val selectedTab = MutableStateFlow(DashboardTab.TODAY)
    private val selectedRoadmapKhatm = MutableStateFlow<Int?>(null)
    private val resumePausePreview = MutableStateFlow<ResumePausePreview?>(null)
    private val pageInputError = MutableStateFlow<String?>(null)
    private val isRefreshingPrayerTimes = MutableStateFlow(false)
    private val prayerTimesError = MutableStateFlow<String?>(null)
    private val _isRefreshingHijri = MutableStateFlow(false)
    val isRefreshingHijri: StateFlow<Boolean> = _isRefreshingHijri.asStateFlow()

    val mosqueMapStyle: StateFlow<MosqueMapStyle> = repository.mosqueMapStyleCodeFlow
        .map { MosqueMapStyle.fromCode(it) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = MosqueMapStyle.NORMAL
        )

    private val _quranReaderState = MutableStateFlow<QuranReaderUiState?>(null)
    val quranReaderState: StateFlow<QuranReaderUiState?> = _quranReaderState.asStateFlow()

    private val _verifiedMadaniPages = MutableStateFlow<Set<Int>>(emptySet())
    val verifiedMadaniPages: StateFlow<Set<Int>> = _verifiedMadaniPages.asStateFlow()

    private val _quranIndex = MutableStateFlow<BundledQuranIndex?>(null)
    val quranIndex: StateFlow<BundledQuranIndex?> = _quranIndex.asStateFlow()

    private val _tasbihLoaded = MutableStateFlow(false)
    val tasbihLoaded: StateFlow<Boolean> = _tasbihLoaded.asStateFlow()

    val tefsirState: StateFlow<TefsirStoreState> = tefsirRepository.state
    val readNotificationIds: StateFlow<Set<String>> = repository.readNotificationIdsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = emptySet()
        )
    val readingBookmarks: StateFlow<List<ReadingBookmark>> = repository.readingBookmarksFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = emptyList()
        )
    val recentReads: StateFlow<List<RecentReadEntry>> = repository.recentReadsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = emptyList()
        )
    val duaBookmarkIds: StateFlow<Set<String>> = repository.duaBookmarkIdsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = emptySet()
        )
    val tasbihState: StateFlow<TasbihSavedState> = repository.tasbihStateFlow
        .map { state ->
            _tasbihLoaded.value = true
            state
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = TasbihSavedState()
        )
    val disabledPrayerReminders: StateFlow<Set<String>> = repository.disabledPrayerRemindersFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = emptySet()
        )
    val readingStreakSaved: StateFlow<com.example.domain.ReadingStreakSavedData> =
        repository.readingStreakFlow
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.Eagerly,
                initialValue = com.example.domain.ReadingStreakSavedData()
            )
    private val _streakCelebrationEvent =
        MutableStateFlow<com.example.domain.StreakCelebrationEvent?>(null)
    val streakCelebrationEvent: StateFlow<com.example.domain.StreakCelebrationEvent?> =
        _streakCelebrationEvent.asStateFlow()
    private var celebrationSeq = 0L
    val mushafCachedCounts: StateFlow<Map<String, Int>> = mushafPageRepository.cachedCounts
    val mushafDownloadProgress: StateFlow<MushafDownloadProgress?> = mushafPageRepository.downloadProgress
    private var activeMushafDownloadJob: kotlinx.coroutines.Job? = null

    private data class DashboardUiOverlay(
        val tab: DashboardTab,
        val roadmapKhatm: Int?,
        val resumePreview: ResumePausePreview?,
        val pageError: String?,
        val refreshingPrayerTimes: Boolean,
        val prayerError: String?
    )

    private val dashboardOverlay = combine(
        selectedTab,
        selectedRoadmapKhatm,
        resumePausePreview,
        pageInputError,
        isRefreshingPrayerTimes,
        prayerTimesError
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        DashboardUiOverlay(
            tab = values[0] as DashboardTab,
            roadmapKhatm = values[1] as Int?,
            resumePreview = values[2] as ResumePausePreview?,
            pageError = values[3] as String?,
            refreshingPrayerTimes = values[4] as Boolean,
            prayerError = values[5] as String?
        )
    }

    val uiState: StateFlow<KhatmFlowUiState> = combine(
        repository.persistedStateFlow,
        setupDraft,
        dashboardOverlay
    ) { persisted, draft, overlay ->
        val activePlan = persisted.plan
        if (activePlan == null) {
            KhatmFlowUiState.Setup(
                draft = draft,
                settings = persisted.settings
            )
        } else {
            val effectiveTodayIso = DateHelper.addDays(
                DateHelper.todayIso(),
                persisted.simulatedDayOffset
            )
            val normalized = PacingCalculator.normalizeForDate(activePlan, effectiveTodayIso)
            val summary = PacingCalculator.calculateSummary(normalized, effectiveTodayIso)
            val activeKhatm = (overlay.roadmapKhatm ?: summary.currentKhatmNumber)
                .coerceIn(1, normalized.khatmCount.coerceIn(1, 3))
            val roadmapItems = PacingCalculator.buildJuzRoadmap(
                plan = normalized,
                summary = summary,
                khatmNumber = activeKhatm,
                todayIso = effectiveTodayIso
            )
            val hijriDateText = HijriCalendarHelper
                .toHijri(effectiveTodayIso, persisted.syncedHijriCache)
                .formatted()
            val isHijriLiveSynced = HijriCalendarHelper.isLiveSyncedForDate(
                effectiveTodayIso,
                persisted.syncedHijriCache
            )
            val ramadanCountdownDays = HijriCalendarHelper.daysUntilRamadan(effectiveTodayIso)
            val nowMinutes = PrayerTimesHelper.currentLocalMinutesOfDay()
            val nextPrayer = PrayerTimesHelper.findNextUpcomingPrayer(
                timings24h = persisted.prayerTimesCache.timings24h,
                nowMinutes = nowMinutes
            )
            val missedToday = ReadingCoachHelper.missedPrayersSoFarToday(
                plan = normalized,
                prayerTimes = persisted.prayerTimesCache,
                nowMinutes = nowMinutes
            )

            KhatmFlowUiState.Dashboard(
                plan = normalized,
                summary = summary,
                effectiveDateIso = effectiveTodayIso,
                hijriDateText = hijriDateText,
                isHijriLiveSynced = isHijriLiveSynced,
                ramadanCountdownDays = ramadanCountdownDays,
                simulatedDayOffset = persisted.simulatedDayOffset,
                selectedTab = overlay.tab,
                selectedRoadmapKhatm = activeKhatm,
                roadmapItems = roadmapItems,
                groupKhatm = persisted.groupKhatm,
                prayerTimes = persisted.prayerTimesCache,
                nextUpcomingPrayer = nextPrayer,
                missedPrayersToday = missedToday,
                isFridayToday = ReadingCoachHelper.isFriday(),
                isRefreshingPrayerTimes = overlay.refreshingPrayerTimes,
                prayerTimesError = overlay.prayerError,
                settings = persisted.settings,
                resumePausePreview = overlay.resumePreview,
                pageInputError = overlay.pageError
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = KhatmFlowUiState.Loading()
    )

    init {
        refreshPrayerTimesIfStale()
        refreshHijriDateIfStale()
        ensureBundledQuranLoaded()
        viewModelScope.launch {
            mushafPageRepository.refreshCachedCounts()
        }
        viewModelScope.launch {
            tefsirRepository.refreshAvailable()
            val savedLang = repository.persistedStateFlow.first().settings.tefsirLanguage
            if (savedLang.isBundledOffline || savedLang in tefsirRepository.state.value.downloadedLanguages) {
                tefsirRepository.ensureLoaded(savedLang)
            }
        }
    }

    fun ensureBundledQuranLoaded() {
        if (_quranIndex.value != null) return
        viewModelScope.launch {
            runCatching { bundledQuranRepository.getIndex() }
                .onSuccess { index -> _quranIndex.value = index }
        }
    }

    fun ensureTefsirLoaded(language: TefsirLanguage) {
        viewModelScope.launch {
            tefsirRepository.ensureLoaded(language)
        }
    }

    fun downloadTefsirLanguage(language: TefsirLanguage, onComplete: (String) -> Unit) {
        viewModelScope.launch {
            val res = tefsirRepository.downloadLanguage(language)
            res.onSuccess {
                onComplete("${language.displayName} saved offline")
            }.onFailure { err ->
                onComplete("Failed to download ${language.displayName}: ${err.message ?: "check internet"}")
            }
        }
    }

    private fun refreshPrayerTimesIfStale() {
        viewModelScope.launch {
            val persisted = repository.persistedStateFlow.first()
            val realToday = DateHelper.todayIso()
            if (persisted.prayerTimesCache.dateIso != realToday || !persisted.prayerTimesCache.isFromNetwork) {
                fetchPrayerTimesForSettings(persisted.settings)
            }
        }
    }

    private fun refreshHijriDateIfStale() {
        viewModelScope.launch {
            val persisted = repository.persistedStateFlow.first()
            val realToday = DateHelper.todayIso()
            if (persisted.syncedHijriCache?.gregorianIso != realToday) {
                refreshHijriDate()
            }
        }
    }

    fun refreshHijriDate(onFeedback: ((String) -> Unit)? = null) {
        if (_isRefreshingHijri.value) return
        viewModelScope.launch {
            _isRefreshingHijri.value = true
            val realToday = DateHelper.todayIso()
            val result = networkClient.fetchUmmAlQuraHijriDate(realToday)
            result.onSuccess { synced ->
                repository.saveSyncedHijriCache(synced)
                onFeedback?.invoke("Hijri synced: ${synced.hijriDate.formatted()}")
            }.onFailure {
                onFeedback?.invoke("Offline — using built-in Umm al-Qura date")
            }
            _isRefreshingHijri.value = false
        }
    }

    fun setMosqueMapStyle(style: MosqueMapStyle) {
        viewModelScope.launch {
            repository.saveMosqueMapStyleCode(style.code)
        }
    }

    fun updateKhatmCount(count: Int) {
        setupDraft.value = setupDraft.value.copy(khatmCount = count.coerceIn(1, 3))
    }

    fun updateTargetDateIso(isoDate: String) {
        setupDraft.value = setupDraft.value.copy(targetDateIso = isoDate)
    }

    fun selectRamadanStartDate() {
        setupDraft.value = setupDraft.value.copy(targetDateIso = DateHelper.RAMADAN_START_ISO)
    }

    fun updateMushafPagesInput(input: String) {
        val digitsOnly = input.filter { it.isDigit() }.take(4)
        setupDraft.value = setupDraft.value.copy(mushafPagesInput = digitsOnly)
    }

    fun selectMushafPreset(pages: Int) {
        setupDraft.value = setupDraft.value.copy(mushafPagesInput = pages.toString())
    }

    fun updateSplitMode(mode: DailySplitMode) {
        setupDraft.value = setupDraft.value.copy(splitMode = mode)
    }

    fun createPlanFromSetup() {
        val draft = setupDraft.value
        val todayIso = DateHelper.todayIso()
        val newPlan = PacingCalculator.createPlan(
            khatmCount = draft.khatmCount,
            targetDateIso = draft.targetDateIso,
            mushafPages = draft.parsedMushafPages,
            splitMode = draft.splitMode,
            todayIso = todayIso
        )
        resetTransientUi()
        viewModelScope.launch {
            repository.setSimulatedDayOffset(0)
            repository.savePlan(newPlan)
        }
    }

    fun startDemoPlan() {
        val todayIso = DateHelper.todayIso()
        val demoPlan = PacingCalculator.createDemoPlan(todayIso)
        resetTransientUi()
        viewModelScope.launch {
            repository.setSimulatedDayOffset(0)
            repository.savePlan(demoPlan)
        }
    }

    fun selectTab(tab: DashboardTab) {
        selectedTab.value = tab
    }

    fun selectRoadmapKhatm(khatmNumber: Int) {
        selectedRoadmapKhatm.value = khatmNumber
    }

    // Pause Mode
    fun togglePauseSchedule(shouldPause: Boolean) {
        val state = uiState.value as? KhatmFlowUiState.Dashboard ?: return
        if (shouldPause) {
            val paused = PacingCalculator.pauseSchedule(state.plan, state.effectiveDateIso)
            resumePausePreview.value = null
            viewModelScope.launch {
                repository.savePlan(paused)
            }
        } else {
            val preview = PacingCalculator.buildResumePausePreview(state.plan, state.effectiveDateIso)
            if (preview.pausedDays <= 0) {
                val resumed = PacingCalculator.resumeWithExtendedTargetDate(state.plan, state.effectiveDateIso)
                resumePausePreview.value = null
                viewModelScope.launch {
                    repository.savePlan(resumed)
                }
            } else {
                resumePausePreview.value = preview
            }
        }
    }

    fun resumeWithRecalculatedPace() {
        val state = uiState.value as? KhatmFlowUiState.Dashboard ?: return
        val resumed = PacingCalculator.resumeWithRecalculatedPace(state.plan, state.effectiveDateIso)
        resumePausePreview.value = null
        viewModelScope.launch {
            repository.savePlan(resumed)
        }
    }

    fun resumeWithExtendedTargetDate() {
        val state = uiState.value as? KhatmFlowUiState.Dashboard ?: return
        val resumed = PacingCalculator.resumeWithExtendedTargetDate(state.plan, state.effectiveDateIso)
        resumePausePreview.value = null
        viewModelScope.launch {
            repository.savePlan(resumed)
        }
    }

    fun dismissResumeDialog() {
        resumePausePreview.value = null
    }

    fun dismissStreakCelebration() {
        _streakCelebrationEvent.value = null
    }

    private suspend fun syncStreakAfterGoalChange(
        previousPlan: com.example.model.ReadingPlan,
        updatedPlan: com.example.model.ReadingPlan,
        effectiveDateIso: String,
        language: AppLanguage
    ) {
        val prevSummary = PacingCalculator.calculateSummary(previousPlan, effectiveDateIso)
        val nextSummary = PacingCalculator.calculateSummary(updatedPlan, effectiveDateIso)
        val wasComplete = com.example.domain.ReadingStreakHelper.isDailyGoalCompleted(previousPlan, prevSummary)
        val isComplete = com.example.domain.ReadingStreakHelper.isDailyGoalCompleted(updatedPlan, nextSummary)

        val currentStreakData = repository.readingStreakFlow.first()
        val prevStreakSummary = com.example.domain.ReadingStreakHelper.calculateSummary(
            completedDatesIso = currentStreakData.completedDatesIso,
            effectiveDateIso = effectiveDateIso,
            language = language
        )

        if (isComplete) {
            val nextDates = currentStreakData.completedDatesIso + effectiveDateIso
            val shouldCelebrate = (!wasComplete || nextSummary.isKhatmComplete) &&
                currentStreakData.lastCelebratedDateIso != effectiveDateIso
            val nextCelebrated = if (shouldCelebrate) effectiveDateIso else currentStreakData.lastCelebratedDateIso

            repository.saveReadingStreak(
                com.example.domain.ReadingStreakSavedData(
                    completedDatesIso = nextDates,
                    lastCelebratedDateIso = nextCelebrated
                )
            )
            if (shouldCelebrate) {
                val updatedStreakSummary = com.example.domain.ReadingStreakHelper.calculateSummary(
                    completedDatesIso = nextDates,
                    effectiveDateIso = effectiveDateIso,
                    language = language
                )
                celebrationSeq += 1L
                _streakCelebrationEvent.value = com.example.domain.StreakCelebrationEvent(
                    streakDays = updatedStreakSummary.currentStreak,
                    longestStreak = updatedStreakSummary.longestStreak,
                    isNewRecord = updatedStreakSummary.currentStreak > prevStreakSummary.longestStreak,
                    milestoneDays = updatedStreakSummary.milestoneReachedToday,
                    isKhatmComplete = nextSummary.isKhatmComplete,
                    eventId = System.currentTimeMillis() + celebrationSeq
                )
            }
        } else if (wasComplete && effectiveDateIso in currentStreakData.completedDatesIso) {
            val nextDates = currentStreakData.completedDatesIso - effectiveDateIso
            val nextCelebrated = if (currentStreakData.lastCelebratedDateIso == effectiveDateIso) {
                ""
            } else {
                currentStreakData.lastCelebratedDateIso
            }
            repository.saveReadingStreak(
                com.example.domain.ReadingStreakSavedData(
                    completedDatesIso = nextDates,
                    lastCelebratedDateIso = nextCelebrated
                )
            )
        }
    }

    // Reading & Manual Page Actions
    fun togglePrayer(slot: PrayerSlot) {
        val state = uiState.value as? KhatmFlowUiState.Dashboard ?: return
        if (state.plan.isPaused) return
        val updated = PacingCalculator.togglePrayer(state.plan, slot, state.effectiveDateIso)
        pageInputError.value = null
        viewModelScope.launch {
            repository.savePlan(updated)
            syncStreakAfterGoalChange(state.plan, updated, state.effectiveDateIso, state.settings.appLanguage)
        }
    }

    fun toggleSingleDailyComplete() {
        val state = uiState.value as? KhatmFlowUiState.Dashboard ?: return
        if (state.plan.isPaused) return
        val updated = PacingCalculator.toggleSingleDaily(state.plan, state.effectiveDateIso)
        pageInputError.value = null
        viewModelScope.launch {
            repository.savePlan(updated)
            syncStreakAfterGoalChange(state.plan, updated, state.effectiveDateIso, state.settings.appLanguage)
        }
    }

    fun updateManualPage(pageText: String): Boolean {
        val state = uiState.value as? KhatmFlowUiState.Dashboard ?: return false
        val totalPages = PacingCalculator.calculateTotalPages(state.plan.mushafPages, state.plan.khatmCount)
        val parsed = pageText.trim().toIntOrNull()
        if (parsed == null || parsed < 0 || parsed > totalPages) {
            pageInputError.value = "Enter a page between 0 and $totalPages"
            return false
        }
        pageInputError.value = null
        val updated = PacingCalculator.setManualCurrentPage(state.plan, parsed, state.effectiveDateIso)
        viewModelScope.launch {
            repository.savePlan(updated)
        }
        return true
    }

    fun redistributeMissedPages() {
        val state = uiState.value as? KhatmFlowUiState.Dashboard ?: return
        val updated = PacingCalculator.redistributeMissedPages(state.plan, state.effectiveDateIso)
        pageInputError.value = null
        viewModelScope.launch {
            repository.savePlan(updated)
        }
    }

    fun extendTargetDate() {
        val state = uiState.value as? KhatmFlowUiState.Dashboard ?: return
        val updated = PacingCalculator.extendTargetDate(state.plan, state.effectiveDateIso)
        pageInputError.value = null
        viewModelScope.launch {
            repository.savePlan(updated)
        }
    }

    fun simulateNextDay() {
        val state = uiState.value as? KhatmFlowUiState.Dashboard ?: return
        val nextOffset = state.simulatedDayOffset + 1
        pageInputError.value = null
        viewModelScope.launch {
            repository.setSimulatedDayOffset(nextOffset)
        }
    }

    fun resetSimulatedDate() {
        pageInputError.value = null
        viewModelScope.launch {
            repository.setSimulatedDayOffset(0)
        }
    }

    fun clearPageInputError() {
        pageInputError.value = null
    }

    fun resetPlan() {
        resetTransientUi()
        viewModelScope.launch {
            repository.clearPlan()
        }
    }

    // Group Khatm Circle Actions
    fun claimGroupJuz(juzNumber: Int, readerName: String) {
        val state = uiState.value as? KhatmFlowUiState.Dashboard ?: return
        val cleaned = readerName.trim()
        if (juzNumber !in 1..30 || cleaned.isEmpty()) return
        val updatedClaims = state.groupKhatm.claims.toMutableMap()
        updatedClaims[juzNumber] = GroupJuzClaim(readerName = cleaned, isCompleted = false)
        val updatedCircle = state.groupKhatm.copy(claims = updatedClaims)
        viewModelScope.launch {
            repository.saveGroupKhatm(updatedCircle)
        }
    }

    fun toggleGroupJuzCompleted(juzNumber: Int) {
        val state = uiState.value as? KhatmFlowUiState.Dashboard ?: return
        val existing = state.groupKhatm.claims[juzNumber] ?: return
        val updatedClaims = state.groupKhatm.claims.toMutableMap()
        updatedClaims[juzNumber] = existing.copy(isCompleted = !existing.isCompleted)
        val updatedCircle = state.groupKhatm.copy(claims = updatedClaims)
        viewModelScope.launch {
            repository.saveGroupKhatm(updatedCircle)
        }
    }

    fun releaseGroupJuz(juzNumber: Int) {
        val state = uiState.value as? KhatmFlowUiState.Dashboard ?: return
        val updatedClaims = state.groupKhatm.claims.toMutableMap()
        updatedClaims.remove(juzNumber)
        val updatedCircle = state.groupKhatm.copy(claims = updatedClaims)
        viewModelScope.launch {
            repository.saveGroupKhatm(updatedCircle)
        }
    }

    fun updateGroupCircle(circleName: String, resetAllClaims: Boolean) {
        val state = uiState.value as? KhatmFlowUiState.Dashboard ?: return
        val cleanedName = circleName.trim().ifEmpty { "Family Ramadan Khatm" }
        val updatedCircle = GroupKhatmCircle(
            circleName = cleanedName,
            claims = if (resetAllClaims) emptyMap() else state.groupKhatm.claims
        )
        viewModelScope.launch {
            repository.saveGroupKhatm(updatedCircle)
        }
    }

    // Settings, Prayer Times & Location Actions
    fun setAppLanguage(language: AppLanguage) {
        val currentSettings = uiState.value.settings
        if (currentSettings.appLanguage == language) return
        val updated = currentSettings.copy(appLanguage = language)
        viewModelScope.launch {
            repository.saveSettings(updated)
        }
    }

    fun setDarkMode(enabled: Boolean) {
        val currentSettings = uiState.value.settings
        val updated = currentSettings.copy(darkModeEnabled = enabled)
        viewModelScope.launch {
            repository.saveSettings(updated)
        }
    }

    fun setShowQuranTranslation(show: Boolean) {
        val currentSettings = uiState.value.settings
        val updated = currentSettings.copy(showQuranTranslation = show)
        viewModelScope.launch {
            repository.saveSettings(updated)
        }
    }

    fun setUserFirstName(name: String) {
        val currentSettings = uiState.value.settings
        val updated = currentSettings.copy(userFirstName = name.trim().take(24))
        viewModelScope.launch {
            repository.saveSettings(updated)
        }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        val currentSettings = uiState.value.settings
        val updated = currentSettings.copy(notificationsEnabled = enabled)
        viewModelScope.launch {
            repository.saveSettings(updated)
        }
    }

    fun setFiveDailyRemindersEnabled(enabled: Boolean) {
        val currentSettings = uiState.value.settings
        val updated = currentSettings.copy(
            notificationsEnabled = if (enabled) true else currentSettings.notificationsEnabled,
            fiveDailyRemindersEnabled = enabled
        )
        viewModelScope.launch {
            repository.saveSettings(updated)
        }
    }

    fun markNotificationRead(id: String) {
        viewModelScope.launch {
            val current = repository.readNotificationIdsFlow.first()
            if (id in current) return@launch
            repository.saveReadNotificationIds(current + id)
        }
    }

    fun markAllNotificationsRead(allIds: List<String>) {
        viewModelScope.launch {
            val current = repository.readNotificationIdsFlow.first()
            repository.saveReadNotificationIds(current + allIds)
        }
    }

    fun setJumuahKahfReminderEnabled(enabled: Boolean) {
        val currentSettings = uiState.value.settings
        val updated = currentSettings.copy(jumuahKahfReminderEnabled = enabled)
        viewModelScope.launch {
            repository.saveSettings(updated)
        }
    }

    fun setMissedPrayerReminderEnabled(enabled: Boolean) {
        val currentSettings = uiState.value.settings
        val updated = currentSettings.copy(missedPrayerReminderEnabled = enabled)
        viewModelScope.launch {
            repository.saveSettings(updated)
        }
    }

    fun setReaderDisplayMode(mode: ReaderDisplayMode) {
        val currentSettings = uiState.value.settings
        if (currentSettings.readerDisplayMode == mode) return
        val updated = currentSettings.copy(readerDisplayMode = mode)
        viewModelScope.launch {
            repository.saveSettings(updated)
        }
    }

    fun setMushafZoomScale(scale: Float) {
        val clamped = scale.coerceIn(1.0f, 2.5f)
        val currentSettings = uiState.value.settings
        if (kotlin.math.abs(currentSettings.mushafZoomScale - clamped) < 0.01f) return
        val updated = currentSettings.copy(mushafZoomScale = clamped)
        viewModelScope.launch {
            repository.saveSettings(updated)
        }
    }

    fun setMushafPageTint(tint: MushafPageTint) {
        val currentSettings = uiState.value.settings
        if (currentSettings.mushafPageTint == tint) return
        val updated = currentSettings.copy(mushafPageTint = tint)
        viewModelScope.launch {
            repository.saveSettings(updated)
        }
    }

    fun setSelectedReciterId(reciterId: String) {
        val currentSettings = uiState.value.settings
        if (currentSettings.selectedReciterId == reciterId) return
        val updated = currentSettings.copy(selectedReciterId = reciterId)
        viewModelScope.launch {
            repository.saveSettings(updated)
        }
    }

    fun setTefsirLanguage(language: TefsirLanguage, onFeedback: ((String) -> Unit)? = null) {
        val currentSettings = uiState.value.settings
        val updated = currentSettings.copy(tefsirLanguage = language)
        viewModelScope.launch {
            repository.saveSettings(updated)
            val res = tefsirRepository.ensureLoaded(language)
            if (onFeedback != null) {
                res.onFailure {
                    onFeedback("Connect online to download ${language.displayName}")
                }
            }
        }
    }

    fun setArabicFont(font: ArabicFontOption) {
        val currentSettings = uiState.value.settings
        if (currentSettings.arabicFont == font) return
        val updated = currentSettings.copy(arabicFont = font)
        viewModelScope.launch {
            repository.saveSettings(updated)
        }
    }

    fun setArabicFontSizeSp(sizeSp: Float) {
        val clamped = sizeSp.coerceIn(18f, 36f)
        val currentSettings = uiState.value.settings
        if (kotlin.math.abs(currentSettings.arabicFontSizeSp - clamped) < 0.25f) return
        val updated = currentSettings.copy(arabicFontSizeSp = clamped)
        viewModelScope.launch {
            repository.saveSettings(updated)
        }
    }

    fun setTefsirFontSizeSp(sizeSp: Float) {
        val clamped = sizeSp.coerceIn(12f, 22f)
        val currentSettings = uiState.value.settings
        if (kotlin.math.abs(currentSettings.tefsirFontSizeSp - clamped) < 0.25f) return
        val updated = currentSettings.copy(tefsirFontSizeSp = clamped)
        viewModelScope.launch {
            repository.saveSettings(updated)
        }
    }

    fun setAutoScrollSpeedLevel(level: Int) {
        val clamped = level.coerceIn(1, 20)
        val currentSettings = uiState.value.settings
        if (currentSettings.autoScrollSpeedLevel == clamped) return
        val updated = currentSettings.copy(autoScrollSpeedLevel = clamped)
        viewModelScope.launch {
            repository.saveSettings(updated)
        }
    }

    fun setMushafType(mushafType: com.example.model.MushafType) {
        val currentSettings = uiState.value.settings
        val updated = if (mushafType.isScannedEdition) {
            currentSettings.copy(
                mushafType = mushafType,
                arabicFont = mushafType.defaultFont,
                tajweedEnabled = mushafType.enablesTajweedByDefault,
                showArabicText = true,
                showTranslationText = false,
                showTafsirText = false,
                readerDisplayMode = ReaderDisplayMode.MUSHAF
            )
        } else {
            currentSettings.copy(
                mushafType = mushafType,
                arabicFont = mushafType.defaultFont,
                tajweedEnabled = mushafType.enablesTajweedByDefault
            )
        }
        viewModelScope.launch {
            repository.saveSettings(updated)
        }
    }

    fun downloadMushafPages(
        edition: com.example.model.MushafType,
        pages: List<Int>,
        label: String,
        onFeedback: ((String) -> Unit)? = null
    ) {
        if (!edition.isScannedEdition || activeMushafDownloadJob?.isActive == true) return
        activeMushafDownloadJob = viewModelScope.launch {
            mushafPageRepository.downloadPagesOffline(
                edition = edition,
                pages = pages,
                label = label
            ) { downloaded, failed ->
                if (onFeedback != null) {
                    val msg = when {
                        downloaded == 0 && failed == 0 -> "${edition.displayName} $label is already saved offline"
                        failed == 0 -> "Saved $downloaded pages of ${edition.displayName} ($label)"
                        else -> "Saved $downloaded pages ($failed failed — check connection)"
                    }
                    onFeedback(msg)
                }
            }
        }
    }

    fun downloadJuzMushafPages(
        edition: com.example.model.MushafType,
        juzNumber: Int,
        onFeedback: ((String) -> Unit)? = null
    ) {
        val idx = _quranIndex.value
        val madaniStart = idx?.startPageForJuz(juzNumber) ?: ((juzNumber - 1) * 20 + 1).coerceIn(1, 604)
        val madaniEnd = if (juzNumber < 30) {
            ((idx?.startPageForJuz(juzNumber + 1) ?: (madaniStart + 20)) - 1).coerceIn(madaniStart, 604)
        } else {
            604
        }
        val editionStart = edition.mapFromMadaniPage(madaniStart)
        val editionEnd = edition.mapFromMadaniPage(madaniEnd).coerceAtLeast(editionStart)
        downloadMushafPages(
            edition = edition,
            pages = (editionStart..editionEnd).toList(),
            label = "Juz $juzNumber",
            onFeedback = onFeedback
        )
    }

    fun downloadAllMushafPages(
        edition: com.example.model.MushafType,
        onFeedback: ((String) -> Unit)? = null
    ) {
        downloadMushafPages(
            edition = edition,
            pages = (1..edition.totalPages).toList(),
            label = "Full Mushaf",
            onFeedback = onFeedback
        )
    }

    fun cancelMushafDownload() {
        activeMushafDownloadJob?.cancel()
        activeMushafDownloadJob = null
    }

    fun clearMushafCache(
        edition: com.example.model.MushafType,
        onFeedback: ((String) -> Unit)? = null
    ) {
        viewModelScope.launch {
            mushafPageRepository.clearEditionCache(edition)
            onFeedback?.invoke("Cleared cached pages for ${edition.displayName}")
        }
    }

    fun setReaderViewUnit(unit: com.example.model.ReaderViewUnit) {
        val currentSettings = uiState.value.settings
        if (currentSettings.readerViewUnit == unit) return
        val updated = currentSettings.copy(readerViewUnit = unit)
        viewModelScope.launch {
            repository.saveSettings(updated)
        }
    }

    fun setShowArabicText(show: Boolean) {
        val current = uiState.value.settings
        if (!show && !current.showTranslationText && !current.showTafsirText) return
        val updated = current.copy(showArabicText = show)
        viewModelScope.launch { repository.saveSettings(updated) }
    }

    fun setShowTranslationText(show: Boolean) {
        val current = uiState.value.settings
        if (!show && !current.showArabicText && !current.showTafsirText) return
        val updated = current.copy(
            showTranslationText = show,
            readerDisplayMode = if (show || current.showTafsirText) ReaderDisplayMode.AYAH_CARDS else ReaderDisplayMode.MUSHAF
        )
        viewModelScope.launch { repository.saveSettings(updated) }
    }

    fun setShowTafsirText(show: Boolean) {
        val current = uiState.value.settings
        if (!show && !current.showArabicText && !current.showTranslationText) return
        val updated = current.copy(
            showTafsirText = show,
            readerDisplayMode = if (show || current.showTranslationText) ReaderDisplayMode.AYAH_CARDS else ReaderDisplayMode.MUSHAF
        )
        viewModelScope.launch {
            repository.saveSettings(updated)
            if (show) {
                tefsirRepository.ensureLoaded(current.tefsirLanguage)
            }
        }
    }

    fun setTajweedEnabled(enabled: Boolean) {
        val current = uiState.value.settings
        val updated = current.copy(
            tajweedEnabled = enabled,
            // If user explicitly turns Tajweed OFF while on MADANI_TAJWEED, step to CLASSIC_MADANI
            mushafType = if (!enabled && current.mushafType == com.example.model.MushafType.MADANI_TAJWEED) {
                com.example.model.MushafType.CLASSIC_MADANI
            } else {
                current.mushafType
            }
        )
        viewModelScope.launch { repository.saveSettings(updated) }
    }

    fun selectCityPreset(preset: CityPreset) {
        val currentSettings = uiState.value.settings
        val updated = currentSettings.copy(
            cityPreset = preset,
            manualCity = if (preset.apiCity.isNotEmpty()) preset.apiCity else currentSettings.manualCity,
            manualCountry = if (preset.apiCountry.isNotEmpty()) preset.apiCountry else currentSettings.manualCountry
        )
        viewModelScope.launch {
            repository.saveSettings(updated)
            if (preset != CityPreset.MANUAL && preset != CityPreset.GPS) {
                fetchPrayerTimesForSettings(updated)
            }
        }
    }

    fun updateManualCityPrayerTimes(city: String, country: String) {
        val cleanCity = city.trim()
        val cleanCountry = country.trim()
        if (cleanCity.isEmpty() || cleanCountry.isEmpty()) {
            prayerTimesError.value = "Enter both city and country"
            return
        }
        val currentSettings = uiState.value.settings
        val updated = currentSettings.copy(
            cityPreset = CityPreset.MANUAL,
            manualCity = cleanCity,
            manualCountry = cleanCountry
        )
        viewModelScope.launch {
            repository.saveSettings(updated)
            fetchPrayerTimesForSettings(updated)
        }
    }

    fun updateLocationCoordinatesPrayerTimes(latitude: Double, longitude: Double) {
        val currentSettings = uiState.value.settings
        val updated = currentSettings.copy(
            cityPreset = CityPreset.GPS,
            detectedLat = latitude,
            detectedLon = longitude
        )
        viewModelScope.launch {
            repository.saveSettings(updated)
            fetchPrayerTimesForSettings(updated)
        }
    }

    private suspend fun fetchPrayerTimesForSettings(settings: AppSettings) {
        isRefreshingPrayerTimes.value = true
        prayerTimesError.value = null
        val realTodayIso = DateHelper.todayIso()

        val result = when (settings.cityPreset) {
            CityPreset.GPS -> {
                val lat = settings.detectedLat
                val lon = settings.detectedLon
                if (lat != null && lon != null) {
                    networkClient.fetchPrayerTimesByCoordinates(
                        latitude = lat,
                        longitude = lon,
                        locationLabel = "My Location",
                        dateIso = realTodayIso
                    )
                } else {
                    Result.failure(IllegalStateException("Coordinates unavailable"))
                }
            }
            CityPreset.MANUAL -> {
                networkClient.fetchPrayerTimesByCity(
                    city = settings.manualCity,
                    country = settings.manualCountry,
                    locationLabel = "${settings.manualCity}, ${settings.manualCountry}",
                    dateIso = realTodayIso
                )
            }
            else -> {
                networkClient.fetchPrayerTimesByCity(
                    city = settings.cityPreset.apiCity,
                    country = settings.cityPreset.apiCountry,
                    locationLabel = settings.cityPreset.label,
                    dateIso = realTodayIso
                )
            }
        }

        result.onSuccess { freshTimes ->
            repository.savePrayerTimesCache(freshTimes)
            prayerTimesError.value = null
        }.onFailure {
            // Keep existing cache or store preset fallback so it still works offline
            val currentCache = repository.persistedStateFlow.first().prayerTimesCache
            if (!currentCache.isFromNetwork) {
                repository.savePrayerTimesCache(
                    PrayerTimesHelper.fallbackTimingsForPreset(settings.cityPreset, realTodayIso)
                )
            }
            prayerTimesError.value = "Offline — showing cached prayer times"
        }
        isRefreshingPrayerTimes.value = false
    }

    // Offline 604-Page Quran Reader & Mushaf Browser
    fun openQuranReader(
        slot: PrayerSlot?,
        displayStartPage: Int,
        displayEndPage: Int,
        initialMadaniPage: Int? = null
    ) {
        val state = uiState.value as? KhatmFlowUiState.Dashboard ?: return
        val mushafPages = state.plan.mushafPages
        val safeStart = displayStartPage.coerceAtLeast(1)
        val safeEnd = displayEndPage.coerceAtLeast(safeStart)
        val cappedEnd = minOf(safeEnd, safeStart + 29)
        val madaniPages = (safeStart..cappedEnd)
            .map { PrayerTimesHelper.mapToMadaniPage(it, mushafPages) }
            .distinct()

        val initialIndex = if (initialMadaniPage != null) {
            madaniPages.indexOf(initialMadaniPage).takeIf { it >= 0 } ?: 0
        } else 0

        val title = if (slot != null) {
            "${slot.displayName} • Pages $safeStart–$safeEnd"
        } else {
            "Today's Reading • Pages $safeStart–$safeEnd"
        }

        val initialLoaded = _quranIndex.value?.getPages(madaniPages).orEmpty()
        _quranReaderState.value = QuranReaderUiState(
            title = title,
            targetSlot = slot,
            displayStartPage = safeStart,
            displayEndPage = safeEnd,
            madaniPages = madaniPages,
            selectedPageIndex = initialIndex,
            loadedPages = initialLoaded,
            isLoading = initialLoaded.isEmpty(),
            isFullBrowser = false
        )

        loadPagesForReader(madaniPages, targetIndex = initialIndex)
    }

    fun toggleReadingBookmark(
        madaniPage: Int,
        surahNumber: Int,
        ayahNumber: Int? = null,
        onSaved: (() -> Unit)? = null,
        onRemoved: (() -> Unit)? = null
    ) {
        val safePage = madaniPage.coerceIn(1, 604)
        val reader = _quranReaderState.value
        val activeSlot = reader?.takeIf { !it.isFullBrowser }?.targetSlot
        val isDailyGoal = reader != null && !reader.isFullBrowser && activeSlot == null

        val bookmarkId = when {
            activeSlot != null -> ReadingBookmarkCodec.bookmarkIdForSlot(activeSlot)
            isDailyGoal -> ReadingBookmarkCodec.bookmarkIdForDailyGoal()
            ayahNumber != null -> ReadingBookmarkCodec.bookmarkIdForAyah(safePage, surahNumber, ayahNumber)
            else -> ReadingBookmarkCodec.bookmarkIdForGeneralPage(safePage)
        }
        val surahName = QuranSpotCheckCatalog.surahs
            .firstOrNull { it.number == surahNumber }?.englishName ?: "Surah $surahNumber"
        val label = when {
            activeSlot != null -> "${activeSlot.displayName} Reading • p. $safePage"
            isDailyGoal -> "Today's Reading • p. $safePage"
            ayahNumber != null -> "$surahName : $ayahNumber"
            else -> "$surahName • p. $safePage"
        }

        viewModelScope.launch {
            val currentList = repository.readingBookmarksFlow.first()
            val existingExact = currentList.firstOrNull { it.id == bookmarkId && it.madaniPage == safePage }
            val updated = if (existingExact != null) {
                onRemoved?.invoke()
                currentList.filterNot { it.id == bookmarkId }
            } else {
                onSaved?.invoke()
                listOf(
                    ReadingBookmark(
                        id = bookmarkId,
                        label = label,
                        prayerSlot = activeSlot,
                        madaniPage = safePage,
                        displayPage = safePage,
                        surahNumber = surahNumber,
                        ayahNumber = ayahNumber,
                        updatedAtMillis = System.currentTimeMillis()
                    )
                ) + currentList.filterNot { it.id == bookmarkId }
            }
            repository.saveReadingBookmarks(updated)
        }
    }

    fun removeReadingBookmark(id: String) {
        viewModelScope.launch {
            val currentList = repository.readingBookmarksFlow.first()
            repository.saveReadingBookmarks(currentList.filterNot { it.id == id })
        }
    }

    fun openQuranReaderFromBookmark(bookmark: ReadingBookmark) {
        val state = uiState.value as? KhatmFlowUiState.Dashboard
        val slot = bookmark.prayerSlot
        if (slot != null && state != null) {
            val assignment = state.summary.prayerAssignments.firstOrNull { it.slot == slot }
            if (assignment != null && assignment.pageCount > 0) {
                openQuranReader(
                    slot = slot,
                    displayStartPage = assignment.startPage,
                    displayEndPage = assignment.endPage,
                    initialMadaniPage = bookmark.madaniPage
                )
                return
            }
        }
        openFullMushafBrowser(initialPage = bookmark.madaniPage)
    }

    fun recordRecentRead(madaniPage: Int) {
        val safePage = madaniPage.coerceIn(1, 604)
        val surahNum = _quranIndex.value?.surahsOnPage(safePage)?.firstOrNull() ?: return
        val surahName = QuranSpotCheckCatalog.surahs
            .firstOrNull { it.number == surahNum }?.englishName ?: "Surah $surahNum"
        viewModelScope.launch {
            val current = repository.recentReadsFlow.first()
            if (current.firstOrNull()?.surahNumber == surahNum && current.firstOrNull()?.madaniPage == safePage) return@launch
            val updated = (listOf(RecentReadEntry(safePage, surahNum, surahName, System.currentTimeMillis())) +
                current.filterNot { it.surahNumber == surahNum }).take(8)
            repository.saveRecentReads(updated)
        }
    }

    fun toggleDuaBookmark(duaId: String) {
        viewModelScope.launch {
            val current = repository.duaBookmarkIdsFlow.first()
            val updated = if (duaId in current) current - duaId else current + duaId
            repository.saveDuaBookmarkIds(updated)
        }
    }

    fun updateTasbihState(state: TasbihSavedState) {
        viewModelScope.launch {
            repository.saveTasbihState(state)
        }
    }

    fun togglePrayerReminderEnabled(prayerKey: String, enabled: Boolean) {
        viewModelScope.launch {
            val current = repository.disabledPrayerRemindersFlow.first()
            val updated = if (enabled) current - prayerKey else current + prayerKey
            repository.saveDisabledPrayerReminders(updated)
            if (enabled && !uiState.value.settings.fiveDailyRemindersEnabled && prayerKey != "SUNRISE") {
                val updatedSettings = uiState.value.settings.copy(
                    notificationsEnabled = true,
                    fiveDailyRemindersEnabled = true
                )
                repository.saveSettings(updatedSettings)
            }
        }
    }

    fun openSurahAlKahf() {
        val pages = (QuranSpotCheckCatalog.SURAH_AL_KAHF_START_PAGE..QuranSpotCheckCatalog.SURAH_AL_KAHF_END_PAGE).toList()
        val initialLoaded = _quranIndex.value?.getPages(pages).orEmpty()
        _quranReaderState.value = QuranReaderUiState(
            title = "Surah Al-Kahf • Pages 293–304",
            targetSlot = null,
            displayStartPage = QuranSpotCheckCatalog.SURAH_AL_KAHF_START_PAGE,
            displayEndPage = QuranSpotCheckCatalog.SURAH_AL_KAHF_END_PAGE,
            madaniPages = pages,
            selectedPageIndex = 0,
            loadedPages = initialLoaded,
            isLoading = initialLoaded.isEmpty(),
            isFullBrowser = true
        )
        loadPagesForReader(pages, targetIndex = 0)
    }

    fun openFullMushafBrowser(initialPage: Int = 1) {
        val safePage = initialPage.coerceIn(1, 604)
        val allPages = (1..604).toList()
        val windowPages = listOf(safePage - 1, safePage, safePage + 1).filter { it in 1..604 }
        val initialLoaded = _quranIndex.value?.getPages(windowPages).orEmpty()
        _quranReaderState.value = QuranReaderUiState(
            title = "Al-Quran Al-Kareem",
            targetSlot = null,
            displayStartPage = 1,
            displayEndPage = 604,
            madaniPages = allPages,
            selectedPageIndex = safePage - 1,
            loadedPages = initialLoaded,
            isLoading = !initialLoaded.containsKey(safePage),
            isFullBrowser = true
        )
        loadPagesForReader(windowPages, targetIndex = safePage - 1)
    }

    fun openQuranReaderAtPage(displayPage: Int) {
        val state = uiState.value as? KhatmFlowUiState.Dashboard
        val mushafPages = state?.plan?.mushafPages ?: 604
        val madaniPage = PrayerTimesHelper.mapToMadaniPage(displayPage.coerceIn(1, mushafPages), mushafPages)
        openFullMushafBrowser(initialPage = madaniPage)
    }

    fun jumpReaderToPage(madaniPage: Int) {
        val safePage = madaniPage.coerceIn(1, 604)
        val current = _quranReaderState.value ?: run {
            openFullMushafBrowser(safePage)
            return
        }
        val existingIndex = current.madaniPages.indexOf(safePage)
        if (existingIndex >= 0) {
            selectReaderPage(existingIndex)
        } else {
            val allPages = (1..604).toList()
            val windowPages = listOf(safePage - 1, safePage, safePage + 1).filter { it in 1..604 }
            val loadedWindow = _quranIndex.value?.getPages(windowPages).orEmpty()
            val merged = current.loadedPages + loadedWindow
            _quranReaderState.value = current.copy(
                title = "Al-Quran Al-Kareem",
                displayStartPage = 1,
                displayEndPage = 604,
                madaniPages = allPages,
                selectedPageIndex = safePage - 1,
                loadedPages = merged,
                isLoading = !merged.containsKey(safePage),
                errorMessage = null,
                isFullBrowser = true
            )
            loadPagesForReader(windowPages, targetIndex = safePage - 1)
        }
    }

    fun markMadaniPageVerified(madaniPage: Int) {
        if (madaniPage in 1..604) {
            _verifiedMadaniPages.value = _verifiedMadaniPages.value + madaniPage
        }
    }

    fun selectReaderPage(index: Int) {
        val current = _quranReaderState.value ?: return
        val safeIndex = index.coerceIn(0, current.madaniPages.lastIndex.coerceAtLeast(0))
        val targetPage = current.madaniPages.getOrNull(safeIndex) ?: return
        val neighborPages = listOf(
            current.madaniPages.getOrNull(safeIndex - 1),
            targetPage,
            current.madaniPages.getOrNull(safeIndex + 1)
        ).filterNotNull().distinct()
        val missingPages = neighborPages.filter { !current.loadedPages.containsKey(it) }
        val instantBundled = _quranIndex.value?.getPages(missingPages).orEmpty()
        val merged = current.loadedPages + instantBundled

        _quranReaderState.value = current.copy(
            selectedPageIndex = safeIndex,
            loadedPages = merged,
            isLoading = !merged.containsKey(targetPage),
            errorMessage = null
        )

        if (missingPages.any { !merged.containsKey(it) }) {
            loadPagesForReader(missingPages, targetIndex = safeIndex)
        }
    }

    fun retryReaderPage() {
        val current = _quranReaderState.value ?: return
        val pageNum = current.currentMadaniPage
        loadPagesForReader(listOf(pageNum), targetIndex = current.selectedPageIndex)
    }

    private fun loadPagesForReader(pagesToLoad: List<Int>, targetIndex: Int) {
        viewModelScope.launch {
            val index = _quranIndex.value ?: runCatching { bundledQuranRepository.getIndex() }
                .onSuccess { _quranIndex.value = it }
                .getOrNull()

            if (index != null) {
                val bundledPages = index.getPages(pagesToLoad)
                val latest = _quranReaderState.value ?: return@launch
                val merged = latest.loadedPages + bundledPages
                val targetPage = latest.madaniPages.getOrNull(targetIndex) ?: pagesToLoad.first()
                _quranReaderState.value = latest.copy(
                    loadedPages = merged,
                    isLoading = !merged.containsKey(targetPage),
                    errorMessage = if (merged.containsKey(targetPage)) null else "Unable to load Page $targetPage."
                )
                if (merged.containsKey(targetPage)) return@launch
            }

            // Fallback to local cache / network only if bundled asset ever failed to open
            val cachedMap = quranCacheStore.getCachedPages(pagesToLoad)
            val existing = _quranReaderState.value ?: return@launch
            val mergedInitial = existing.loadedPages + cachedMap
            val targetPage = existing.madaniPages.getOrNull(targetIndex) ?: pagesToLoad.first()
            val needsNetworkForTarget = !mergedInitial.containsKey(targetPage)

            _quranReaderState.value = existing.copy(
                loadedPages = mergedInitial,
                isLoading = needsNetworkForTarget,
                errorMessage = null
            )

            val orderedToFetch = buildList {
                if (!mergedInitial.containsKey(targetPage)) add(targetPage)
                pagesToLoad.forEach { p ->
                    if (p != targetPage && !mergedInitial.containsKey(p)) add(p)
                }
            }

            for (pageNum in orderedToFetch) {
                val fetched = networkClient.fetchQuranPage(pageNum)
                val latestState = _quranReaderState.value ?: break
                fetched.onSuccess { content ->
                    quranCacheStore.savePage(content)
                    _quranReaderState.value = latestState.copy(
                        loadedPages = latestState.loadedPages + (pageNum to content),
                        isLoading = false,
                        errorMessage = null
                    )
                }.onFailure {
                    if (pageNum == latestState.currentMadaniPage) {
                        _quranReaderState.value = latestState.copy(
                            isLoading = false,
                            errorMessage = "Unable to load Page $pageNum offline."
                        )
                    }
                    break
                }
            }
            _quranReaderState.value = _quranReaderState.value?.copy(isLoading = false)
        }
    }

    fun finishReadingAndMarkComplete() {
        val reader = _quranReaderState.value ?: return
        val state = uiState.value as? KhatmFlowUiState.Dashboard
        if (!reader.isFullBrowser && state != null && !state.plan.isPaused) {
            val idToClear = if (reader.targetSlot != null) {
                if (reader.targetSlot !in state.plan.completedPrayers) {
                    togglePrayer(reader.targetSlot)
                }
                ReadingBookmarkCodec.bookmarkIdForSlot(reader.targetSlot)
            } else {
                if (!state.plan.singleDailyCompleted) {
                    toggleSingleDailyComplete()
                }
                ReadingBookmarkCodec.bookmarkIdForDailyGoal()
            }
            if (readingBookmarks.value.any { it.id == idToClear }) {
                removeReadingBookmark(idToClear)
            }
        }
        _quranReaderState.value = null
    }

    fun closeQuranReader() {
        _quranReaderState.value = null
    }

    // Backup & Restore
    fun buildBackupJson(): String {
        val state = uiState.value as? KhatmFlowUiState.Dashboard
        val backup = if (state != null) {
            KhatmFlowBackupData(
                plan = state.plan,
                groupKhatm = state.groupKhatm,
                settings = state.settings,
                simulatedDayOffset = state.simulatedDayOffset,
                readingStreak = readingStreakSaved.value,
                tasbihState = tasbihState.value,
                readingBookmarks = readingBookmarks.value,
                recentReads = recentReads.value,
                duaBookmarkIds = duaBookmarkIds.value,
                disabledPrayerReminders = disabledPrayerReminders.value,
                readNotificationIds = readNotificationIds.value
            )
        } else {
            KhatmFlowBackupData(
                plan = null,
                groupKhatm = BackupAndGroupHelper.defaultSampleGroupCircle(),
                settings = uiState.value.settings,
                simulatedDayOffset = 0,
                readingStreak = readingStreakSaved.value,
                tasbihState = tasbihState.value,
                readingBookmarks = readingBookmarks.value,
                recentReads = recentReads.value,
                duaBookmarkIds = duaBookmarkIds.value,
                disabledPrayerReminders = disabledPrayerReminders.value,
                readNotificationIds = readNotificationIds.value
            )
        }
        return BackupAndGroupHelper.exportToJson(backup)
    }

    fun restoreBackupJson(rawJson: String): Result<Unit> {
        val parsed = BackupAndGroupHelper.importFromJson(rawJson)
        return parsed.map { data ->
            resetTransientUi()
            viewModelScope.launch {
                repository.restoreFullBackup(data)
            }
        }
    }

    private fun resetTransientUi() {
        pageInputError.value = null
        resumePausePreview.value = null
        _quranReaderState.value = null
        selectedTab.value = DashboardTab.TODAY
        selectedRoadmapKhatm.value = null
    }

    private fun defaultTargetDateIso(): String {
        val today = DateHelper.todayIso()
        return if (DateHelper.daysBetween(today, DateHelper.RAMADAN_START_ISO) > 0) {
            DateHelper.RAMADAN_START_ISO
        } else {
            DateHelper.addDays(today, 30)
        }
    }

    class Factory(private val context: Context) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val appContext = context.applicationContext
            return KhatmFlowViewModel(
                repository = PlanPreferencesRepository(appContext),
                networkClient = KhatmFlowNetworkClient(),
                quranCacheStore = QuranPageCacheStore(appContext),
                bundledQuranRepository = BundledQuranRepository(appContext),
                tefsirRepository = TefsirRepository(appContext),
                mushafPageRepository = MushafPageRepository(appContext)
            ) as T
        }
    }
}
