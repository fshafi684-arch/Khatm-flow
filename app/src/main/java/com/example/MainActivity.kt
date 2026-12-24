package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.GroupKhatmFirestoreRepository
import com.example.domain.DateHelper
import com.example.domain.PrayerTimesHelper
import com.example.domain.ReadingCoachHelper
import com.example.notifications.KhatmNotificationHelper
import com.example.ui.AudioManagerSheet
import com.example.ui.DashboardScreen
import com.example.ui.DashboardTab
import com.example.ui.GroupAuthGateScreen
import com.example.ui.GroupSyncViewModel
import com.example.ui.KhatmFlowUiState
import com.example.ui.KhatmFlowViewModel
import com.example.ui.LanguageSelectorDialog
import com.example.ui.LiveGroupKhatmScreen
import com.example.ui.LocalAppStrings
import com.example.ui.QuranAudioViewModel
import com.example.ui.QuranReaderSheet
import com.example.ui.RoadmapScreen
import com.example.ui.SettingsDialog
import com.example.ui.SetupScreen
import com.example.ui.attemptAutoSignIn
import com.example.ui.authStateFlow
import com.example.ui.isDeviceOnline
import com.example.ui.signOutGoogleAccount
import com.example.ui.stringsForLanguage
import com.example.ui.theme.KhatmFlowTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private var pendingOpenSurahKahf by mutableStateOf(false)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(KhatmNotificationHelper.EXTRA_OPEN_SURAH_KAHF, false)) {
            pendingOpenSurahKahf = true
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        KhatmNotificationHelper.ensureChannel(this)
        if (intent?.getBooleanExtra(KhatmNotificationHelper.EXTRA_OPEN_SURAH_KAHF, false) == true) {
            pendingOpenSurahKahf = true
        }
        setContent {
            val viewModel: KhatmFlowViewModel = viewModel(
                factory = KhatmFlowViewModel.Factory(applicationContext)
            )
            val audioViewModel: QuranAudioViewModel = viewModel(
                factory = QuranAudioViewModel.Factory(applicationContext)
            )
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val quranReaderState by viewModel.quranReaderState.collectAsStateWithLifecycle()
            val quranIndex by viewModel.quranIndex.collectAsStateWithLifecycle()
            val tefsirState by viewModel.tefsirState.collectAsStateWithLifecycle()
            val verifiedMadaniPages by viewModel.verifiedMadaniPages.collectAsStateWithLifecycle()
            val mushafCachedCounts by viewModel.mushafCachedCounts.collectAsStateWithLifecycle()
            val mushafDownloadProgress by viewModel.mushafDownloadProgress.collectAsStateWithLifecycle()
            val audioPlaybackState by audioViewModel.playbackState.collectAsStateWithLifecycle()
            val audioDownloadState by audioViewModel.downloadState.collectAsStateWithLifecycle()
            var showResetDialog by remember { mutableStateOf(false) }
            var showSettingsDialog by remember { mutableStateOf(false) }
            var showLanguageDialog by remember { mutableStateOf(false) }
            var showAudioManagerSheet by remember { mutableStateOf(false) }
            var showSelectMushafFromSettings by remember { mutableStateOf(false) }
            val snackbarHostState = remember { SnackbarHostState() }
            val coroutineScope = rememberCoroutineScope()
            val context = LocalContext.current
            val credentialManager = remember(context) { CredentialManager.create(context) }
            val currentUser by Firebase.auth.authStateFlow().collectAsStateWithLifecycle(
                initialValue = Firebase.auth.currentUser
            )

            LaunchedEffect(Unit) {
                if (Firebase.auth.currentUser == null) {
                    attemptAutoSignIn(
                        context = context,
                        credentialManager = credentialManager,
                        onAuthSuccess = {},
                        onUnauthenticated = {},
                        scope = coroutineScope
                    )
                }
            }

            LaunchedEffect(uiState.settings.selectedReciterId) {
                audioViewModel.syncSelectedReciter(uiState.settings.selectedReciterId)
            }

            LaunchedEffect(
                uiState.settings.notificationsEnabled,
                uiState.settings.jumuahKahfReminderEnabled,
                uiState.settings.missedPrayerReminderEnabled
            ) {
                KhatmNotificationHelper.scheduleDailyReminders(context, uiState.settings)
            }

            LaunchedEffect(pendingOpenSurahKahf, uiState) {
                if (pendingOpenSurahKahf && uiState !is KhatmFlowUiState.Loading) {
                    viewModel.openSurahAlKahf()
                    pendingOpenSurahKahf = false
                }
            }

            val showMessage: (String) -> Unit = { message ->
                coroutineScope.launch {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(message)
                }
            }

            val resolvedFirstName = remember(uiState.settings.userFirstName, currentUser) {
                ReadingCoachHelper.resolveDisplayFirstName(
                    savedFirstName = uiState.settings.userFirstName,
                    signedInName = currentUser?.displayName ?: currentUser?.email
                )
            }

            val activeLanguage = uiState.settings.appLanguage
            val appStrings = remember(activeLanguage) { stringsForLanguage(activeLanguage) }
            val layoutDirection = if (activeLanguage.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

            KhatmFlowTheme(darkTheme = uiState.settings.darkModeEnabled) {
                CompositionLocalProvider(
                    LocalAppStrings provides appStrings,
                    LocalLayoutDirection provides layoutDirection
                ) {
                    val dashboardState = uiState as? KhatmFlowUiState.Dashboard

                    Box(modifier = Modifier.fillMaxSize()) {
                    Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = MaterialTheme.colorScheme.background,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    bottomBar = {
                        if (dashboardState != null) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface,
                                windowInsets = WindowInsets.navigationBars
                            ) {
                                val todaySelected = dashboardState.selectedTab == DashboardTab.TODAY
                                NavigationBarItem(
                                    selected = todaySelected,
                                    onClick = { viewModel.selectTab(DashboardTab.TODAY) },
                                    modifier = Modifier.testTag("nav_tab_today"),
                                    icon = {
                                        Icon(
                                            imageVector = if (todaySelected) Icons.Filled.Today else Icons.Outlined.Today,
                                            contentDescription = appStrings.tabToday
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = appStrings.tabToday,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                    )
                                )

                                val roadmapSelected = dashboardState.selectedTab == DashboardTab.ROADMAP
                                NavigationBarItem(
                                    selected = roadmapSelected,
                                    onClick = { viewModel.selectTab(DashboardTab.ROADMAP) },
                                    modifier = Modifier.testTag("nav_tab_roadmap"),
                                    icon = {
                                        Icon(
                                            imageVector = if (roadmapSelected) Icons.Filled.GridView else Icons.Outlined.GridView,
                                            contentDescription = appStrings.tabRoadmap
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = appStrings.tabRoadmapShort,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                    )
                                )

                                val groupSelected = dashboardState.selectedTab == DashboardTab.GROUP
                                NavigationBarItem(
                                    selected = groupSelected,
                                    onClick = { viewModel.selectTab(DashboardTab.GROUP) },
                                    modifier = Modifier.testTag("nav_tab_group"),
                                    icon = {
                                        Icon(
                                            imageVector = if (groupSelected) Icons.Filled.Groups else Icons.Outlined.Groups,
                                            contentDescription = appStrings.tabGroupKhatm
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = appStrings.tabGroupKhatm,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                    )
                                )

                                NavigationBarItem(
                                    selected = false,
                                    onClick = {
                                        val targetPage = PrayerTimesHelper.mapToMadaniPage(
                                            dashboardState.plan.currentPage.coerceAtLeast(1),
                                            dashboardState.plan.mushafPages
                                        )
                                        viewModel.openFullMushafBrowser(initialPage = targetPage)
                                    },
                                    alwaysShowLabel = false,
                                    modifier = Modifier.testTag("nav_tab_mushaf"),
                                    icon = {
                                        Icon(
                                            imageVector = Icons.Outlined.MenuBook,
                                            contentDescription = appStrings.openOfflineMushaf
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                    )
                                )

                                NavigationBarItem(
                                    selected = false,
                                    onClick = {
                                        viewModel.ensureBundledQuranLoaded()
                                        showAudioManagerSheet = true
                                    },
                                    alwaysShowLabel = false,
                                    modifier = Modifier.testTag("nav_tab_reciters"),
                                    icon = {
                                        Icon(
                                            imageVector = Icons.Outlined.GraphicEq,
                                            contentDescription = appStrings.audioRecitersTitle
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                    )
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    Crossfade(
                        targetState = uiState,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                        label = "khatmflow_screen_state"
                    ) { state ->
                        when (state) {
                            is KhatmFlowUiState.Loading -> {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }

                            is KhatmFlowUiState.Setup -> {
                                SetupScreen(
                                    draft = state.draft,
                                    currentLanguage = activeLanguage,
                                    onOpenLanguageSelector = { showLanguageDialog = true },
                                    onKhatmCountChange = viewModel::updateKhatmCount,
                                    onTargetDateChange = viewModel::updateTargetDateIso,
                                    onSelectRamadanStart = viewModel::selectRamadanStartDate,
                                    onMushafPagesChange = viewModel::updateMushafPagesInput,
                                    onSelectMushafPreset = viewModel::selectMushafPreset,
                                    currentMushafType = uiState.settings.mushafType,
                                    onOpenSelectMushaf = { showSelectMushafFromSettings = true },
                                    onSplitModeChange = viewModel::updateSplitMode,
                                    onStartPlan = viewModel::createPlanFromSetup,
                                    onTryDemoPlan = viewModel::startDemoPlan
                                )
                            }

                            is KhatmFlowUiState.Dashboard -> {
                                BackHandler(enabled = state.selectedTab != DashboardTab.TODAY) {
                                    viewModel.selectTab(DashboardTab.TODAY)
                                }

                                Crossfade(
                                    targetState = state.selectedTab,
                                    label = "dashboard_tab_crossfade"
                                ) { tab ->
                                    when (tab) {
                                        DashboardTab.TODAY -> {
                                            DashboardScreen(
                                                plan = state.plan,
                                                summary = state.summary,
                                                effectiveDateIso = state.effectiveDateIso,
                                                hijriDateText = state.hijriDateText,
                                                ramadanCountdownDays = state.ramadanCountdownDays,
                                                simulatedDayOffset = state.simulatedDayOffset,
                                                prayerTimes = state.prayerTimes,
                                                nextUpcomingPrayer = state.nextUpcomingPrayer,
                                                missedPrayersToday = state.missedPrayersToday,
                                                isFridayToday = state.isFridayToday,
                                                userFirstName = resolvedFirstName,
                                                appLanguage = activeLanguage,
                                                resumePausePreview = state.resumePausePreview,
                                                pageInputError = state.pageInputError,
                                                onTogglePauseSchedule = viewModel::togglePauseSchedule,
                                                onResumeRecalculate = viewModel::resumeWithRecalculatedPace,
                                                onResumeExtend = viewModel::resumeWithExtendedTargetDate,
                                                onDismissResumeDialog = viewModel::dismissResumeDialog,
                                                onTogglePrayer = viewModel::togglePrayer,
                                                onToggleSingleDaily = viewModel::toggleSingleDailyComplete,
                                                onOpenQuranReader = viewModel::openQuranReader,
                                                onOpenSurahAlKahf = viewModel::openSurahAlKahf,
                                                onUpdateManualPage = viewModel::updateManualPage,
                                                onRedistributeMissedPages = viewModel::redistributeMissedPages,
                                                onExtendTargetDate = viewModel::extendTargetDate,
                                                onSimulateNextDay = viewModel::simulateNextDay,
                                                onResetSimulatedDate = viewModel::resetSimulatedDate,
                                                onClearPageError = viewModel::clearPageInputError,
                                                onOpenLanguageSelector = { showLanguageDialog = true },
                                                onOpenSettings = { showSettingsDialog = true },
                                                onRequestResetPlan = { showResetDialog = true }
                                            )
                                        }

                                        DashboardTab.ROADMAP -> {
                                            RoadmapScreen(
                                                plan = state.plan,
                                                summary = state.summary,
                                                selectedKhatm = state.selectedRoadmapKhatm,
                                                roadmapItems = state.roadmapItems,
                                                onSelectKhatm = viewModel::selectRoadmapKhatm,
                                                onOpenLanguageSelector = { showLanguageDialog = true },
                                                onOpenSettings = { showSettingsDialog = true },
                                                onRequestResetPlan = { showResetDialog = true }
                                            )
                                        }

                                        DashboardTab.GROUP -> {
                                            val user = currentUser
                                            if (user == null) {
                                                GroupAuthGateScreen(
                                                    onOpenLanguageSelector = { showLanguageDialog = true },
                                                    onOpenSettings = { showSettingsDialog = true },
                                                    onRequestResetPlan = { showResetDialog = true }
                                                )
                                            } else {
                                                key(user.uid) {
                                                    val groupSyncViewModel: GroupSyncViewModel = viewModel(
                                                        key = user.uid,
                                                        factory = viewModelFactory {
                                                            initializer {
                                                                val app = checkNotNull(
                                                                    this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY]
                                                                )
                                                                val db = FirebaseFirestore.getInstance(
                                                                    app.getString(R.string.firestore_database_id)
                                                                )
                                                                GroupSyncViewModel(
                                                                    repository = GroupKhatmFirestoreRepository(db),
                                                                    currentUserId = user.uid
                                                                )
                                                            }
                                                        }
                                                    )
                                                    val syncState by groupSyncViewModel.syncState.collectAsStateWithLifecycle()
                                                    val actionError by groupSyncViewModel.actionError.collectAsStateWithLifecycle()
                                                    val pendingChallengeRulesPreview by groupSyncViewModel.pendingChallengeRulesPreview.collectAsStateWithLifecycle()
                                                    val signedInName = uiState.settings.userFirstName.trim().ifBlank {
                                                        user.displayName ?: user.email ?: "Me"
                                                    }

                                                    LaunchedEffect(state.plan.currentPage, syncState.circles) {
                                                        groupSyncViewModel.syncPersonalPlanProgress(state.plan.currentPage)
                                                    }

                                                    LiveGroupKhatmScreen(
                                                        syncState = syncState,
                                                        currentUserId = user.uid,
                                                        signedInDisplayName = signedInName,
                                                        currentLanguage = activeLanguage,
                                                        personalPlanPage = state.plan.currentPage,
                                                        verifiedMadaniPages = verifiedMadaniPages,
                                                        pendingChallengeRulesPreview = pendingChallengeRulesPreview,
                                                        actionError = actionError,
                                                        onSelectCircle = groupSyncViewModel::selectCircle,
                                                        onCreateSharedCircle = { circleName, seedSample ->
                                                            groupSyncViewModel.createSharedCircle(
                                                                circleName = circleName,
                                                                seedSampleClaims = seedSample,
                                                                creatorDisplayName = signedInName,
                                                                onCreated = { code ->
                                                                    showMessage("Live circle created • Code: $code")
                                                                }
                                                            )
                                                        },
                                                        onCreateChallengeCircle = { name, durationDays, mushafPages, antiCheatMode, allowLateJoin, fairPaceMode, creatorDisplayName, creatorGenderRole ->
                                                            groupSyncViewModel.createChallengeCircle(
                                                                circleName = name,
                                                                durationDays = durationDays,
                                                                mushafPages = mushafPages,
                                                                antiCheatMode = antiCheatMode,
                                                                allowLateJoin = allowLateJoin,
                                                                fairPaceMode = fairPaceMode,
                                                                creatorDisplayName = creatorDisplayName,
                                                                creatorGenderRole = creatorGenderRole,
                                                                onCreated = { code ->
                                                                    showMessage("Family Challenge created • Code: $code")
                                                                }
                                                            )
                                                        },
                                                        onJoinByCode = { code ->
                                                            groupSyncViewModel.initiateJoinByCode(
                                                                rawCode = code,
                                                                onJoined = { joinedCode ->
                                                                    showMessage("Joined circle $joinedCode")
                                                                },
                                                                onRequiresRulesAgreement = {}
                                                            )
                                                        },
                                                        onConfirmJoinChallengeWithRules = { circleId, displayName, genderRole, agreed ->
                                                            groupSyncViewModel.confirmJoinChallengeWithRules(
                                                                circleId = circleId,
                                                                displayName = displayName,
                                                                genderRole = genderRole,
                                                                agreedToAllRules = agreed,
                                                                onJoined = { joinedCode ->
                                                                    showMessage("Joined Family Challenge $joinedCode")
                                                                }
                                                            )
                                                        },
                                                        onDismissPendingChallengeRules = groupSyncViewModel::dismissPendingChallengeRules,
                                                        onStartChallenge = {
                                                            groupSyncViewModel.startChallenge {
                                                                showMessage("Challenge started! Countdown active.")
                                                            }
                                                        },
                                                        onEndChallengeEarly = { confirmEnd ->
                                                            if (confirmEnd) {
                                                                groupSyncViewModel.endChallengeEarly(
                                                                    isOnline = isDeviceOnline(context),
                                                                    offlineErrorMessage = appStrings.challengeEndEarlyOfflineError
                                                                ) {
                                                                    showMessage("Challenge ended & results locked")
                                                                }
                                                            }
                                                        },
                                                        onStartNewChallengeRound = {
                                                            groupSyncViewModel.startNewChallengeRound {
                                                                showMessage("New round ready in Lobby")
                                                            }
                                                        },
                                                        onUpdateChallengeProgress = { newPage, method, autoSync ->
                                                            groupSyncViewModel.updateChallengeProgress(
                                                                newPage = newPage,
                                                                updateMethod = method,
                                                                autoSyncFromPlan = autoSync
                                                            ) {
                                                                showMessage("Challenge progress updated to page $newPage")
                                                            }
                                                        },
                                                        onToggleChallengeAutoSync = { enabled ->
                                                            groupSyncViewModel.toggleAutoSyncFromPlan(enabled, state.plan.currentPage)
                                                        },
                                                        onToggleSistersExcusedPause = { paused ->
                                                            groupSyncViewModel.toggleSistersExcusedPause(paused) {
                                                                showMessage(
                                                                    if (paused) "Excused Pause enabled" else "Challenge resumed"
                                                                )
                                                            }
                                                        },
                                                        onOpenInAppReaderAtPage = { page ->
                                                            viewModel.openQuranReaderAtPage(page)
                                                        },
                                                        onClaimJuz = groupSyncViewModel::claimJuz,
                                                        onToggleJuzCompleted = groupSyncViewModel::toggleJuzCompleted,
                                                        onReleaseJuz = groupSyncViewModel::releaseJuz,
                                                        onUpdateCircle = { name, resetClaims ->
                                                            groupSyncViewModel.updateCircle(name, resetClaims) {
                                                                showMessage("Circle updated")
                                                            }
                                                        },
                                                        onLeaveOrDeleteCircle = {
                                                            groupSyncViewModel.leaveOrDeleteActiveCircle { msg ->
                                                                showMessage(msg)
                                                            }
                                                        },
                                                        onClearActionError = groupSyncViewModel::clearActionError,
                                                        onOpenLanguageSelector = { showLanguageDialog = true },
                                                        onOpenSettings = { showSettingsDialog = true },
                                                        onRequestResetPlan = { showResetDialog = true },
                                                        onShowMessage = showMessage
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (showSettingsDialog) {
                    val effectiveIso = dashboardState?.effectiveDateIso ?: DateHelper.todayIso()
                    val prayerTimes = dashboardState?.prayerTimes
                        ?: PrayerTimesHelper.fallbackTimingsForPreset(uiState.settings.cityPreset, effectiveIso)
                    SettingsDialog(
                        settings = uiState.settings,
                        effectiveDateIso = effectiveIso,
                        prayerTimes = prayerTimes,
                        isRefreshingPrayerTimes = dashboardState?.isRefreshingPrayerTimes ?: false,
                        prayerTimesError = dashboardState?.prayerTimesError,
                        signedInUserEmail = currentUser?.email ?: currentUser?.displayName,
                        onSignOut = {
                            signOutGoogleAccount(credentialManager, coroutineScope) {
                                showMessage("Signed out of Google account")
                            }
                        },
                        onUpdateFirstName = viewModel::setUserFirstName,
                        onToggleNotifications = viewModel::setNotificationsEnabled,
                        onToggleJumuahReminder = viewModel::setJumuahKahfReminderEnabled,
                        onToggleMissedPrayerReminder = viewModel::setMissedPrayerReminderEnabled,
                        onSendTestNotification = {
                            if (ReadingCoachHelper.isFriday() && uiState.settings.jumuahKahfReminderEnabled) {
                                KhatmNotificationHelper.postJumuahKahfNotification(
                                    context = context,
                                    language = activeLanguage,
                                    firstName = resolvedFirstName
                                )
                            } else {
                                val missed = dashboardState?.missedPrayersToday?.ifEmpty {
                                    listOf(com.example.model.PrayerSlot.ASR)
                                } ?: listOf(com.example.model.PrayerSlot.FAJR, com.example.model.PrayerSlot.ASR)
                                val remaining = dashboardState?.summary?.todayTargetPages?.coerceAtLeast(4) ?: 10
                                KhatmNotificationHelper.postMissedPrayerNotification(
                                    context = context,
                                    language = activeLanguage,
                                    firstName = resolvedFirstName,
                                    missedPrayers = missed,
                                    remainingTodayPages = remaining
                                )
                            }
                            showMessage("Test reminder sent")
                        },
                        onToggleDarkMode = viewModel::setDarkMode,
                        onSetReaderDisplayMode = viewModel::setReaderDisplayMode,
                        onSetMushafPageTint = viewModel::setMushafPageTint,
                        onOpenSelectMushaf = { showSelectMushafFromSettings = true },
                        tefsirState = tefsirState,
                        onSelectTefsirLanguage = { lang ->
                            viewModel.setTefsirLanguage(lang, showMessage)
                        },
                        onDownloadTefsirLanguage = { lang ->
                            viewModel.downloadTefsirLanguage(lang, showMessage)
                        },
                        onSelectArabicFont = viewModel::setArabicFont,
                        onOpenAudioManager = {
                            viewModel.ensureBundledQuranLoaded()
                            showAudioManagerSheet = true
                        },
                        onSelectLanguage = viewModel::setAppLanguage,
                        onSelectHijriOffset = viewModel::setHijriOffset,
                        onSelectCityPreset = viewModel::selectCityPreset,
                        onFetchManualCity = viewModel::updateManualCityPrayerTimes,
                        onLocationDetected = viewModel::updateLocationCoordinatesPrayerTimes,
                        onGenerateBackupJson = viewModel::buildBackupJson,
                        onRestoreBackupJson = viewModel::restoreBackupJson,
                        onShowMessage = showMessage,
                        onDismiss = { showSettingsDialog = false }
                    )
                }

                if (showLanguageDialog) {
                    LanguageSelectorDialog(
                        currentLanguage = activeLanguage,
                        onSelectLanguage = { language ->
                            viewModel.setAppLanguage(language)
                            showLanguageDialog = false
                        },
                        onDismiss = { showLanguageDialog = false }
                    )
                }

                val activeReader = quranReaderState
                if (activeReader != null) {
                    LaunchedEffect(activeReader.currentMadaniPage, uiState.settings.tefsirLanguage) {
                        viewModel.ensureTefsirLoaded(uiState.settings.tefsirLanguage)
                    }
                    QuranReaderSheet(
                        readerState = activeReader,
                        quranIndex = quranIndex,
                        readerDisplayMode = uiState.settings.readerDisplayMode,
                        mushafType = uiState.settings.mushafType,
                        readerViewUnit = uiState.settings.readerViewUnit,
                        showArabicText = uiState.settings.showArabicText,
                        showTranslationText = uiState.settings.showTranslationText,
                        showTafsirText = uiState.settings.showTafsirText,
                        tajweedEnabled = uiState.settings.tajweedEnabled,
                        mushafZoomScale = uiState.settings.mushafZoomScale,
                        mushafPageTint = uiState.settings.mushafPageTint,
                        tefsirLanguage = uiState.settings.tefsirLanguage,
                        tefsirState = tefsirState,
                        arabicFont = uiState.settings.arabicFont,
                        arabicFontSizeSp = uiState.settings.arabicFontSizeSp,
                        tefsirFontSizeSp = uiState.settings.tefsirFontSizeSp,
                        autoScrollSpeedLevel = uiState.settings.autoScrollSpeedLevel,
                        verifiedMadaniPages = verifiedMadaniPages,
                        playbackState = audioPlaybackState,
                        downloadState = audioDownloadState,
                        mushafPageRepository = viewModel.mushafPageRepository,
                        mushafCachedCounts = mushafCachedCounts,
                        mushafDownloadProgress = mushafDownloadProgress,
                        onSetReaderDisplayMode = { mode ->
                            viewModel.setReaderDisplayMode(mode)
                            if (mode == com.example.model.ReaderDisplayMode.AYAH_CARDS) {
                                viewModel.ensureTefsirLoaded(uiState.settings.tefsirLanguage)
                            }
                        },
                        onSetMushafType = viewModel::setMushafType,
                        onDownloadJuzMushaf = { edition, juz ->
                            viewModel.downloadJuzMushafPages(edition, juz, showMessage)
                        },
                        onDownloadAllMushaf = { edition ->
                            viewModel.downloadAllMushafPages(edition, showMessage)
                        },
                        onCancelMushafDownload = viewModel::cancelMushafDownload,
                        onClearMushafCache = { edition ->
                            viewModel.clearMushafCache(edition, showMessage)
                        },
                        onSetReaderViewUnit = viewModel::setReaderViewUnit,
                        onToggleArabicText = viewModel::setShowArabicText,
                        onToggleTranslationText = viewModel::setShowTranslationText,
                        onToggleTafsirText = viewModel::setShowTafsirText,
                        onToggleTajweed = viewModel::setTajweedEnabled,
                        onSetMushafZoomScale = viewModel::setMushafZoomScale,
                        onSetMushafPageTint = viewModel::setMushafPageTint,
                        onSelectTefsirLanguage = { lang ->
                            viewModel.setTefsirLanguage(lang, showMessage)
                        },
                        onDownloadTefsirLanguage = { lang ->
                            viewModel.downloadTefsirLanguage(lang, showMessage)
                        },
                        onSelectArabicFont = viewModel::setArabicFont,
                        onSetArabicFontSizeSp = viewModel::setArabicFontSizeSp,
                        onSetTefsirFontSizeSp = viewModel::setTefsirFontSizeSp,
                        onSetAutoScrollSpeedLevel = viewModel::setAutoScrollSpeedLevel,
                        onMarkPageVerified = viewModel::markMadaniPageVerified,
                        onSelectPageIndex = viewModel::selectReaderPage,
                        onJumpToMadaniPage = viewModel::jumpReaderToPage,
                        onPlayOrPauseSurah = audioViewModel::playOrPauseSurah,
                        onSeekAudioTo = audioViewModel::seekTo,
                        onSkipAudioBy = audioViewModel::skipBy,
                        onStopAudio = audioViewModel::stopPlayback,
                        onUpdateAudioRange = audioViewModel::updateAudioRange,
                        onPlaySurahRange = { startSurah, endSurah, repeatSel, repeatSurah ->
                            audioViewModel.playSurahRange(
                                startSurah = startSurah,
                                endSurah = endSurah,
                                repeatSelectionCount = repeatSel,
                                repeatSurahCount = repeatSurah
                            )
                        },
                        onCycleAudioSpeed = audioViewModel::cycleSpeed,
                        onDownloadSurahsBatch = { surahs, label ->
                            audioViewModel.downloadSurahsBatch(
                                reciterId = uiState.settings.selectedReciterId,
                                surahNumbers = surahs,
                                label = label,
                                onComplete = showMessage
                            )
                        },
                        onOpenAudioManager = {
                            viewModel.ensureBundledQuranLoaded()
                            showAudioManagerSheet = true
                        },
                        onOpenSettings = { showSettingsDialog = true },
                        onRetry = viewModel::retryReaderPage,
                        onFinishAndMarkComplete = viewModel::finishReadingAndMarkComplete,
                        onDismiss = viewModel::closeQuranReader
                    )
                }
                    }

                if (showAudioManagerSheet) {
                    AudioManagerSheet(
                        playbackState = audioPlaybackState,
                        downloadState = audioDownloadState,
                        quranIndex = quranIndex,
                        onSelectReciter = { reciterId ->
                            viewModel.setSelectedReciterId(reciterId)
                            audioViewModel.selectReciter(reciterId)
                        },
                        onPlayOrPauseSurah = audioViewModel::playOrPauseSurah,
                        onDownloadSurah = { reciterId, surahNum ->
                            audioViewModel.downloadSurah(reciterId, surahNum, showMessage)
                        },
                        onDownloadJuz = { reciterId, juzNum, surahNums ->
                            audioViewModel.downloadSurahsBatch(reciterId, surahNums, "Juz $juzNum", showMessage)
                        },
                        onDeleteSurah = { reciterId, surahNum ->
                            audioViewModel.deleteSurah(reciterId, surahNum, showMessage)
                        },
                        onDeleteJuz = { reciterId, juzNum, surahNums ->
                            audioViewModel.deleteSurahs(reciterId, surahNums, "Juz $juzNum", showMessage)
                        },
                        onClearReciterDownloads = { reciterId ->
                            audioViewModel.deleteAllForReciter(reciterId, showMessage)
                        },
                        onDismiss = { showAudioManagerSheet = false }
                    )
                }

                if (showSelectMushafFromSettings) {
                    com.example.ui.SelectMushafSheet(
                        currentMushafType = uiState.settings.mushafType,
                        isDark = uiState.settings.darkModeEnabled,
                        cachedCounts = mushafCachedCounts,
                        downloadProgress = mushafDownloadProgress,
                        onDownloadAll = { edition ->
                            viewModel.downloadAllMushafPages(edition, showMessage)
                        },
                        onClearCache = { edition ->
                            viewModel.clearMushafCache(edition, showMessage)
                        },
                        onSave = { selected ->
                            viewModel.setMushafType(selected)
                            if (uiState is KhatmFlowUiState.Setup) {
                                viewModel.selectMushafPreset(selected.totalPages)
                            }
                            showMessage("Mushaf set to ${selected.displayName}")
                        },
                        onDismiss = { showSelectMushafFromSettings = false }
                    )
                }

                if (showResetDialog) {
                    AlertDialog(
                        onDismissRequest = { showResetDialog = false },
                        title = { Text(appStrings.resetDialogTitle) },
                        text = { Text(appStrings.resetDialogBody) },
                        confirmButton = {
                            TextButton(
                                onClick = {
                                    showResetDialog = false
                                    viewModel.resetPlan()
                                },
                                modifier = Modifier.testTag("confirm_reset_button")
                            ) {
                                Text(
                                    text = appStrings.actionReset,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { showResetDialog = false }) {
                                Text(appStrings.actionCancel)
                            }
                        }
                    )
                }
                }
            }
        }
    }
}
