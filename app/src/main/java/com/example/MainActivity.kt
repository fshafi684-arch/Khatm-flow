package com.example

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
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
import androidx.compose.material.icons.outlined.Mosque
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
import com.example.domain.KhatmNotificationCatalog
import com.example.domain.PrayerTimesHelper
import com.example.domain.ReadingCoachHelper
import com.example.model.KhatmNotificationAction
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
import com.example.ui.NearbyMosquesScreen
import com.example.ui.NotificationsInboxScreen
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
        // Required for Firebase AI Logic App Check attestation before any UI, ViewModel, or Firebase call.
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        applyImmersiveFullScreen()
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
            val readNotificationIds by viewModel.readNotificationIds.collectAsStateWithLifecycle()
            val readingBookmarks by viewModel.readingBookmarks.collectAsStateWithLifecycle()
            val recentReads by viewModel.recentReads.collectAsStateWithLifecycle()
            val duaBookmarkIds by viewModel.duaBookmarkIds.collectAsStateWithLifecycle()
            val tasbihState by viewModel.tasbihState.collectAsStateWithLifecycle()
            val readingStreakSaved by viewModel.readingStreakSaved.collectAsStateWithLifecycle()
            val streakCelebrationEvent by viewModel.streakCelebrationEvent.collectAsStateWithLifecycle()
            val disabledPrayerReminders by viewModel.disabledPrayerReminders.collectAsStateWithLifecycle()
            val isRefreshingHijri by viewModel.isRefreshingHijri.collectAsStateWithLifecycle()
            val mosqueMapStyle by viewModel.mosqueMapStyle.collectAsStateWithLifecycle()
            val audioPlaybackState by audioViewModel.playbackState.collectAsStateWithLifecycle()
            val audioDownloadState by audioViewModel.downloadState.collectAsStateWithLifecycle()
            var showResetDialog by remember { mutableStateOf(false) }
            var showSettingsDialog by remember { mutableStateOf(false) }
            var showLanguageDialog by remember { mutableStateOf(false) }
            var showNotificationsInbox by remember { mutableStateOf(false) }
            var showNearbyMosques by remember { mutableStateOf(false) }
            var showQuranHub by remember { mutableStateOf(false) }
            var showQibla by remember { mutableStateOf(false) }
            var showDuaDhikr by remember { mutableStateOf(false) }
            var showMuslimAi by remember { mutableStateOf(false) }
            var showBookmarks by remember { mutableStateOf(false) }
            var showTasbih by remember { mutableStateOf(false) }
            var showAsmaulHusna by remember { mutableStateOf(false) }
            var showPrayerTimesSettings by remember { mutableStateOf(false) }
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

            val currentPrayerTimes = (uiState as? KhatmFlowUiState.Dashboard)?.prayerTimes
            LaunchedEffect(
                uiState.settings.notificationsEnabled,
                uiState.settings.fiveDailyRemindersEnabled,
                uiState.settings.jumuahKahfReminderEnabled,
                uiState.settings.missedPrayerReminderEnabled,
                disabledPrayerReminders,
                currentPrayerTimes?.timings24h
            ) {
                KhatmNotificationHelper.scheduleDailyReminders(
                    context = context,
                    settings = uiState.settings,
                    prayerTimes = currentPrayerTimes,
                    disabledPrayerNames = disabledPrayerReminders
                )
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
                    val todayDateLabel = remember { KhatmNotificationCatalog.formatCompactDateLabel() }
                    val inboxNotifications = remember(
                        activeLanguage,
                        dashboardState?.ramadanCountdownDays,
                        dashboardState?.isFridayToday,
                        dashboardState?.plan?.completedPrayers,
                        uiState.settings.fiveDailyRemindersEnabled,
                        todayDateLabel
                    ) {
                        KhatmNotificationCatalog.buildNotifications(
                            language = activeLanguage,
                            ramadanCountdownDays = dashboardState?.ramadanCountdownDays ?: 0,
                            isFridayToday = dashboardState?.isFridayToday ?: ReadingCoachHelper.isFriday(),
                            completedPrayersToday = dashboardState?.plan?.completedPrayers?.size ?: 0,
                            fiveDailyEnabled = uiState.settings.notificationsEnabled && uiState.settings.fiveDailyRemindersEnabled,
                            currentDateLabel = todayDateLabel
                        )
                    }
                    val unreadNotificationsCount = remember(inboxNotifications, readNotificationIds) {
                        inboxNotifications.count { it.id !in readNotificationIds }
                    }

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
                                    selected = showQuranHub,
                                    onClick = {
                                        viewModel.ensureBundledQuranLoaded()
                                        showQuranHub = true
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

                                NavigationBarItem(
                                    selected = showNearbyMosques,
                                    onClick = { showNearbyMosques = true },
                                    alwaysShowLabel = false,
                                    modifier = Modifier.testTag("nav_tab_mosques"),
                                    icon = {
                                        Icon(
                                            imageVector = Icons.Outlined.Mosque,
                                            contentDescription = "Nearby Mosques"
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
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
                                                onOpenQuranReader = { slot, start, end ->
                                                    viewModel.openQuranReader(slot, start, end)
                                                },
                                                onOpenSurahAlKahf = viewModel::openSurahAlKahf,
                                                onUpdateManualPage = viewModel::updateManualPage,
                                                onRedistributeMissedPages = viewModel::redistributeMissedPages,
                                                onExtendTargetDate = viewModel::extendTargetDate,
                                                onSimulateNextDay = viewModel::simulateNextDay,
                                                onResetSimulatedDate = viewModel::resetSimulatedDate,
                                                onClearPageError = viewModel::clearPageInputError,
                                                unreadNotificationsCount = unreadNotificationsCount,
                                                onOpenNotifications = { showNotificationsInbox = true },
                                                onOpenNearbyMosques = { showNearbyMosques = true },
                                                readingBookmarks = readingBookmarks,
                                                onOpenQuranHub = {
                                                    viewModel.ensureBundledQuranLoaded()
                                                    showQuranHub = true
                                                },
                                                onOpenQibla = { showQibla = true },
                                                onOpenDuaDhikr = { showDuaDhikr = true },
                                                readingStreak = com.example.domain.ReadingStreakHelper.calculateSummary(
                                                    completedDatesIso = readingStreakSaved.completedDatesIso,
                                                    effectiveDateIso = state.effectiveDateIso,
                                                    language = activeLanguage
                                                ),
                                                onOpenMuslimAi = { showMuslimAi = true },
                                                onOpenBookmarks = { showBookmarks = true },
                                                onOpenTasbih = { showTasbih = true },
                                                onOpenAsmaulHusna = { showAsmaulHusna = true },
                                                onOpenPrayerTimesSettings = { showPrayerTimesSettings = true },
                                                onResumeBookmark = { bm -> viewModel.openQuranReaderFromBookmark(bm) },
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
                        onToggleFiveDailyReminders = viewModel::setFiveDailyRemindersEnabled,
                        onToggleJumuahReminder = viewModel::setJumuahKahfReminderEnabled,
                        onToggleMissedPrayerReminder = viewModel::setMissedPrayerReminderEnabled,
                        onSendTestNotification = {
                            if (ReadingCoachHelper.isFriday() && uiState.settings.jumuahKahfReminderEnabled) {
                                KhatmNotificationHelper.postJumuahKahfNotification(
                                    context = context,
                                    language = activeLanguage,
                                    firstName = resolvedFirstName
                                )
                            } else if (uiState.settings.fiveDailyRemindersEnabled) {
                                val nextSlot = dashboardState?.nextUpcomingPrayer ?: com.example.model.PrayerSlot.FAJR
                                val assignment = dashboardState?.summary?.prayerAssignments?.firstOrNull { it.slot == nextSlot }
                                val rangeLabel = assignment?.takeIf { it.pageCount > 0 }?.let { "${it.startPage}–${it.endPage}" }
                                KhatmNotificationHelper.postPrayerSlotReadingNotification(
                                    context = context,
                                    language = activeLanguage,
                                    firstName = resolvedFirstName,
                                    slot = nextSlot,
                                    pagesRangeLabel = rangeLabel,
                                    completedCount = dashboardState?.plan?.completedPrayers?.size ?: 0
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
                        hijriDateText = dashboardState?.hijriDateText ?: "",
                        isHijriLiveSynced = dashboardState?.isHijriLiveSynced ?: false,
                        isRefreshingHijri = isRefreshingHijri,
                        onRefreshHijriDate = { viewModel.refreshHijriDate(showMessage) },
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

                if (showNotificationsInbox) {
                    val effectiveIso = dashboardState?.effectiveDateIso ?: DateHelper.todayIso()
                    val prayerTimesForInbox = dashboardState?.prayerTimes
                        ?: PrayerTimesHelper.fallbackTimingsForPreset(uiState.settings.cityPreset, effectiveIso)
                    NotificationsInboxScreen(
                        notifications = inboxNotifications,
                        readNotificationIds = readNotificationIds,
                        prayerTimes = prayerTimesForInbox,
                        notificationsEnabled = uiState.settings.notificationsEnabled,
                        fiveDailyRemindersEnabled = uiState.settings.fiveDailyRemindersEnabled,
                        completedPrayersToday = dashboardState?.plan?.completedPrayers?.size ?: 0,
                        onToggleFiveDailyReminders = viewModel::setFiveDailyRemindersEnabled,
                        onMarkRead = viewModel::markNotificationRead,
                        onMarkAllRead = viewModel::markAllNotificationsRead,
                        onExecuteAction = { item ->
                            when (item.action) {
                                KhatmNotificationAction.OPEN_SURAH_PAGE -> {
                                    showNotificationsInbox = false
                                    viewModel.openFullMushafBrowser(initialPage = item.targetPage ?: 1)
                                }
                                KhatmNotificationAction.OPEN_CURRENT_READING -> {
                                    showNotificationsInbox = false
                                    val dash = dashboardState
                                    if (dash != null) {
                                        val nextSlot = dash.summary.prayerAssignments.firstOrNull { !it.isCompleted && it.pageCount > 0 }
                                        if (nextSlot != null) {
                                            viewModel.openQuranReader(nextSlot.slot, nextSlot.startPage, nextSlot.endPage)
                                        } else {
                                            viewModel.openQuranReaderAtPage(dash.summary.pageInCurrentMushaf.coerceAtLeast(1))
                                        }
                                    } else {
                                        viewModel.openFullMushafBrowser(initialPage = 1)
                                    }
                                }
                                KhatmNotificationAction.OPEN_REMINDERS_SETTINGS -> {
                                    showSettingsDialog = true
                                }
                                KhatmNotificationAction.OPEN_AUDIO_MANAGER -> {
                                    viewModel.ensureBundledQuranLoaded()
                                    showAudioManagerSheet = true
                                }
                                KhatmNotificationAction.OPEN_MUSHAF_SELECTOR -> {
                                    showSelectMushafFromSettings = true
                                }
                                KhatmNotificationAction.OPEN_ROADMAP_TAB -> {
                                    showNotificationsInbox = false
                                    viewModel.selectTab(DashboardTab.ROADMAP)
                                }
                                KhatmNotificationAction.OPEN_GROUP_TAB -> {
                                    showNotificationsInbox = false
                                    viewModel.selectTab(DashboardTab.GROUP)
                                }
                                KhatmNotificationAction.OPEN_GUIDE -> Unit
                            }
                        },
                        onShowMessage = showMessage,
                        onDismiss = { showNotificationsInbox = false }
                    )
                }

                if (showNearbyMosques) {
                    val effectiveIso = dashboardState?.effectiveDateIso ?: DateHelper.todayIso()
                    val prayerTimesForMosques = dashboardState?.prayerTimes
                        ?: PrayerTimesHelper.fallbackTimingsForPreset(uiState.settings.cityPreset, effectiveIso)
                    NearbyMosquesScreen(
                        selectedMapStyle = mosqueMapStyle,
                        savedLat = uiState.settings.detectedLat,
                        savedLon = uiState.settings.detectedLon,
                        cityPreset = uiState.settings.cityPreset,
                        locationLabel = prayerTimesForMosques.locationLabel,
                        onSelectMapStyle = viewModel::setMosqueMapStyle,
                        onLocationDetected = viewModel::updateLocationCoordinatesPrayerTimes,
                        onShowMessage = showMessage,
                        onDismiss = { showNearbyMosques = false },
                        language = activeLanguage
                    )
                }

                if (showQuranHub) {
                    val currentMadani = dashboardState?.let {
                        PrayerTimesHelper.mapToMadaniPage(it.plan.currentPage.coerceAtLeast(1), it.plan.mushafPages)
                    } ?: 1
                    com.example.ui.QuranMushafHubScreen(
                        language = activeLanguage,
                        quranIndex = quranIndex,
                        recentReads = recentReads,
                        bookmarks = readingBookmarks,
                        currentPlanMadaniPage = currentMadani,
                        onOpenPage = { page ->
                            showQuranHub = false
                            viewModel.openFullMushafBrowser(initialPage = page)
                        },
                        onOpenBookmarks = { showBookmarks = true },
                        onDismiss = { showQuranHub = false }
                    )
                }

                if (showQibla) {
                    val effectiveIso = dashboardState?.effectiveDateIso ?: DateHelper.todayIso()
                    val prayerTimesForQibla = dashboardState?.prayerTimes
                        ?: PrayerTimesHelper.fallbackTimingsForPreset(uiState.settings.cityPreset, effectiveIso)
                    com.example.ui.QiblaCompassScreen(
                        language = activeLanguage,
                        savedLat = uiState.settings.detectedLat,
                        savedLon = uiState.settings.detectedLon,
                        cityPreset = uiState.settings.cityPreset,
                        locationLabel = prayerTimesForQibla.locationLabel,
                        onLocationDetected = viewModel::updateLocationCoordinatesPrayerTimes,
                        onShowMessage = showMessage,
                        onDismiss = { showQibla = false }
                    )
                }

                if (showDuaDhikr) {
                    com.example.ui.DuaDhikrScreen(
                        language = activeLanguage,
                        bookmarkedIds = duaBookmarkIds,
                        onToggleBookmark = viewModel::toggleDuaBookmark,
                        onShowMessage = showMessage,
                        onDismiss = { showDuaDhikr = false }
                    )
                }

                if (showMuslimAi) {
                    com.example.ui.MuslimAiScreen(
                        language = activeLanguage,
                        onDismiss = { showMuslimAi = false }
                    )
                }

                if (showBookmarks) {
                    com.example.ui.BookmarksScreen(
                        language = activeLanguage,
                        bookmarks = readingBookmarks,
                        onResumeBookmark = { bm ->
                            showBookmarks = false
                            showQuranHub = false
                            viewModel.openQuranReaderFromBookmark(bm)
                        },
                        onDeleteBookmark = { id ->
                            viewModel.removeReadingBookmark(id)
                            showMessage(com.example.ui.IslamicToolsStrings.bookmarkRemovedToast(activeLanguage))
                        },
                        onDismiss = { showBookmarks = false }
                    )
                }

                if (showTasbih) {
                    com.example.ui.TasbihCounterScreen(
                        language = activeLanguage,
                        savedState = tasbihState,
                        onUpdateState = viewModel::updateTasbihState,
                        onDismiss = { showTasbih = false }
                    )
                }

                if (showAsmaulHusna) {
                    com.example.ui.AsmaulHusnaScreen(
                        language = activeLanguage,
                        onShowMessage = showMessage,
                        onDismiss = { showAsmaulHusna = false }
                    )
                }

                if (showPrayerTimesSettings) {
                    val effectiveIso = dashboardState?.effectiveDateIso ?: DateHelper.todayIso()
                    val prayerTimesForScreen = dashboardState?.prayerTimes
                        ?: PrayerTimesHelper.fallbackTimingsForPreset(uiState.settings.cityPreset, effectiveIso)
                    com.example.ui.PrayerTimesSettingsScreen(
                        language = activeLanguage,
                        prayerTimes = prayerTimesForScreen,
                        masterRemindersEnabled = uiState.settings.notificationsEnabled && uiState.settings.fiveDailyRemindersEnabled,
                        disabledPrayerKeys = disabledPrayerReminders,
                        onTogglePrayerReminder = viewModel::togglePrayerReminderEnabled,
                        onDismiss = { showPrayerTimesSettings = false }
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
                        bookmarkedMadaniPages = readingBookmarks.map { it.madaniPage }.toSet(),
                        onToggleBookmarkCurrentPage = { page, surah ->
                            viewModel.toggleReadingBookmark(
                                madaniPage = page,
                                surahNumber = surah,
                                onSaved = {
                                    showMessage(com.example.ui.IslamicToolsStrings.bookmarkedSavedToast(activeLanguage, page))
                                },
                                onRemoved = {
                                    showMessage(com.example.ui.IslamicToolsStrings.bookmarkRemovedToast(activeLanguage))
                                }
                            )
                        },
                        onPageViewed = viewModel::recordRecentRead,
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
                com.example.ui.DailyGoalCelebrationOverlay(
                    event = streakCelebrationEvent,
                    appLanguage = activeLanguage,
                    isDark = uiState.settings.darkModeEnabled,
                    onDismiss = viewModel::dismissStreakCelebration
                )
                }
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            applyImmersiveFullScreen()
        }
    }

    private fun applyImmersiveFullScreen() {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                window.attributes = window.attributes.apply {
                    layoutInDisplayCutoutMode =
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                }
            }
            val controller = WindowCompat.getInsetsController(window, window.decorView)
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        }
    }
}
