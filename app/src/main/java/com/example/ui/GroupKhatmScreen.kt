package com.example.ui

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.LiveGroupCircle
import com.example.domain.BackupAndGroupHelper
import com.example.model.AppLanguage
import com.example.model.ChallengeAntiCheatMode
import com.example.model.ChallengeFairPaceMode
import com.example.model.ChallengeGenderRole
import com.example.model.ChallengeStatus
import com.example.model.GroupCircleType
import com.example.model.GroupJuzClaim
import com.example.ui.theme.BrushedGold
import com.example.ui.theme.DeepEmerald
import com.example.ui.theme.EmeraldSoftContainer
import com.example.ui.theme.EmeraldSoftText
import com.example.ui.theme.GoldDeepText
import com.example.ui.theme.GoldSoftContainer
import com.example.ui.theme.LocalKhatmDarkTheme
import com.example.ui.theme.NightEmeraldContainer
import com.example.ui.theme.NightEmeraldText
import com.example.ui.theme.NightGoldContainer
import com.example.ui.theme.NightGoldText
import com.example.ui.theme.NightSoftEmerald
import com.example.ui.theme.NightSoftGold
import kotlinx.coroutines.delay

fun isDeviceOnline(context: Context): Boolean {
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
    val network = cm.activeNetwork ?: return false
    val caps = cm.getNetworkCapabilities(network) ?: return false
    return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
}

@Composable
fun GroupAuthGateScreen(
    onOpenLanguageSelector: () -> Unit,
    onOpenSettings: () -> Unit,
    onRequestResetPlan: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    var authError by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            GroupHeaderRow(
                subtitle = strings.groupLiveSyncBadge,
                onOpenLanguageSelector = onOpenLanguageSelector,
                onOpenSettings = onOpenSettings,
                onRequestResetPlan = onRequestResetPlan
            )

            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Box(
                            modifier = Modifier.size(64.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Groups,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }

                    Text(
                        text = strings.groupSignInTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = strings.groupSignInSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    GoogleSignInButton(
                        onAuthSuccess = { authError = null },
                        onAuthError = { msg -> authError = msg }
                    )

                    if (authError != null) {
                        Text(
                            text = authError ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LiveGroupKhatmScreen(
    syncState: GroupSyncUiState,
    currentUserId: String,
    signedInDisplayName: String,
    currentLanguage: AppLanguage,
    personalPlanPage: Int,
    verifiedMadaniPages: Set<Int>,
    pendingChallengeRulesPreview: LiveGroupCircle?,
    actionError: String?,
    onSelectCircle: (String) -> Unit,
    onCreateSharedCircle: (String, Boolean) -> Unit,
    onCreateChallengeCircle: (
        name: String,
        durationDays: Int,
        mushafPages: Int,
        antiCheatMode: ChallengeAntiCheatMode,
        allowLateJoin: Boolean,
        fairPaceMode: ChallengeFairPaceMode,
        creatorDisplayName: String,
        creatorGenderRole: ChallengeGenderRole
    ) -> Unit,
    onJoinByCode: (String) -> Unit,
    onConfirmJoinChallengeWithRules: (
        circleId: String,
        displayName: String,
        genderRole: ChallengeGenderRole,
        agreedToAllRules: Boolean
    ) -> Unit,
    onDismissPendingChallengeRules: () -> Unit,
    onStartChallenge: () -> Unit,
    onEndChallengeEarly: (Boolean) -> Unit,
    onStartNewChallengeRound: () -> Unit,
    onUpdateChallengeProgress: (Int, String, Boolean) -> Unit,
    onToggleChallengeAutoSync: (Boolean) -> Unit,
    onToggleSistersExcusedPause: (Boolean) -> Unit,
    onOpenInAppReaderAtPage: (Int) -> Unit,
    onClaimJuz: (Int, String) -> Unit,
    onToggleJuzCompleted: (Int) -> Unit,
    onReleaseJuz: (Int) -> Unit,
    onUpdateCircle: (String, Boolean) -> Unit,
    onLeaveOrDeleteCircle: () -> Unit,
    onClearActionError: () -> Unit,
    onOpenLanguageSelector: () -> Unit,
    onOpenSettings: () -> Unit,
    onRequestResetPlan: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val isDark = LocalKhatmDarkTheme.current
    val clipboardManager = LocalClipboardManager.current
    val context = LocalContext.current

    var claimingJuz by remember { mutableStateOf<Int?>(null) }
    var editingClaimJuz by remember { mutableStateOf<Int?>(null) }
    var showEditCircleDialog by remember { mutableStateOf(false) }
    var showCreateCircleDialog by remember { mutableStateOf(false) }
    var showJoinCircleDialog by remember { mutableStateOf(false) }
    var showViewRulesDialog by remember { mutableStateOf(false) }
    var showUpdateProgressDialog by remember { mutableStateOf(false) }
    var showEndEarlyConfirmDialog by remember { mutableStateOf(false) }

    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(syncState.activeCircle?.id, syncState.activeCircle?.challengeStatus) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(30_000L)
        }
    }

    val isOnline = remember(nowMillis) { isDeviceOnline(context) }

    val activeLiveCircle = syncState.activeCircle
    val activeType = activeLiveCircle?.parsedCircleType() ?: GroupCircleType.SHARED_JUZ
    val activeUiCircle = remember(activeLiveCircle) { activeLiveCircle?.toUiCircle() }
    val completedCount = remember(activeUiCircle) {
        if (activeUiCircle == null) 0 else (1..30).count { activeUiCircle.claims[it]?.isCompleted == true }
    }
    val claimedCount = remember(activeUiCircle) {
        if (activeUiCircle == null) 0 else (1..30).count { activeUiCircle.claims[it] != null }
    }
    val availableCount = 30 - claimedCount
    val progressFraction = (completedCount / 30f).coerceIn(0f, 1f)

    val challengeStandings = remember(activeLiveCircle, nowMillis) {
        if (activeLiveCircle != null && activeLiveCircle.parsedCircleType() == GroupCircleType.CHALLENGE_30_JUZ) {
            activeLiveCircle.evaluateChallenge(nowMillis)
        } else {
            null
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 152.dp),
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
                .testTag("group_khatm_grid"),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 108.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            item(span = { GridItemSpan(maxLineSpan) }) {
                val headerSubtitle = when {
                    activeLiveCircle == null -> strings.groupLiveSyncBadge
                    activeType == GroupCircleType.CHALLENGE_30_JUZ ->
                        "${activeLiveCircle.memberUids.size} • ${strings.challengeModeCompeteTitle}"
                    else -> "$completedCount / 30 ${strings.juzWord} • ${strings.groupLiveSyncBadge}"
                }
                GroupHeaderRow(
                    subtitle = headerSubtitle,
                    onOpenLanguageSelector = onOpenLanguageSelector,
                    onOpenSettings = onOpenSettings,
                    onRequestResetPlan = onRequestResetPlan
                )
            }

            // Create & Join Action Bar + Circle Selector
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                onClearActionError()
                                showCreateCircleDialog = true
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("open_create_circle_button"),
                            shape = MaterialTheme.shapes.medium,
                            contentPadding = PaddingValues(vertical = 12.dp, horizontal = 12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = strings.groupCreateCircle,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                onClearActionError()
                                showJoinCircleDialog = true
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("open_join_circle_button"),
                            shape = MaterialTheme.shapes.medium,
                            contentPadding = PaddingValues(vertical = 12.dp, horizontal = 12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.GroupAdd,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = strings.groupJoinCircle,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (syncState.circles.isNotEmpty()) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(syncState.circles, key = { it.id }) { item ->
                                val selected = item.id == activeLiveCircle?.id
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSelectCircle(item.id) },
                                    modifier = Modifier.testTag("circle_chip_${item.id}"),
                                    label = {
                                        Text(
                                            text = item.circleName,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                    )
                                )
                            }
                        }
                    }
                }
            }

            if (actionError != null) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.errorContainer
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = actionError,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = onClearActionError) {
                                Text("Dismiss")
                            }
                        }
                    }
                }
            }

            when (val stream = syncState.streamState) {
                is GroupCirclesStreamState.Loading -> {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                                Text(
                                    text = "Connecting to live Group Khatm...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                is GroupCirclesStreamState.Error -> {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.errorContainer
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Sync Connection Issue",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                                Text(
                                    text = stream.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    }
                }

                is GroupCirclesStreamState.Success -> {
                    if (activeLiveCircle == null) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Surface(
                                shape = MaterialTheme.shapes.extraLarge,
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Groups,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(40.dp)
                                    )
                                    Text(
                                        text = strings.groupEmptyTitle,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = strings.groupEmptySubtitle,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    } else if (activeType == GroupCircleType.CHALLENGE_30_JUZ && challengeStandings != null) {
                        // === FAMILY 30-JUZ CHALLENGE MODE ===
                        val isPendingSync = activeLiveCircle.id in syncState.pendingSyncCircleIds
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            ChallengeHeaderSummaryCard(
                                circle = activeLiveCircle,
                                standings = challengeStandings,
                                currentUserId = currentUserId,
                                isDark = isDark,
                                isOnline = isOnline,
                                isPendingSync = isPendingSync,
                                isSubmitting = syncState.isSubmitting,
                                onEditClick = { showEditCircleDialog = true },
                                onViewRulesClick = { showViewRulesDialog = true },
                                onCopyInviteCode = {
                                    clipboardManager.setText(AnnotatedString(activeLiveCircle.inviteCode))
                                    onShowMessage("Invite code ${activeLiveCircle.inviteCode} copied")
                                },
                                onStartChallenge = onStartChallenge,
                                onRequestEndEarly = { showEndEarlyConfirmDialog = true },
                                onStartNewRound = onStartNewChallengeRound
                            )
                        }

                        if (challengeStandings.effectiveStatus == ChallengeStatus.ENDED) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                ChallengeWinnerPodiumCard(
                                    circleName = activeLiveCircle.circleName,
                                    standings = challengeStandings,
                                    isDark = isDark,
                                    onShareResults = { text ->
                                        clipboardManager.setText(AnnotatedString(text))
                                        onShowMessage("Final challenge results copied to clipboard")
                                    }
                                )
                            }
                        }

                        gridItems(
                            items = challengeStandings.rankedParticipants,
                            key = { "participant_${it.uid}" },
                            span = { GridItemSpan(maxLineSpan) }
                        ) { participant ->
                            ChallengeParticipantLeaderboardCard(
                                participant = participant,
                                isMe = participant.uid == currentUserId,
                                isOwner = participant.uid == activeLiveCircle.ownerId,
                                challengeEffectiveStatus = challengeStandings.effectiveStatus,
                                isDark = isDark,
                                onUpdateProgressClick = { showUpdateProgressDialog = true },
                                onToggleAutoSync = onToggleChallengeAutoSync,
                                onToggleSistersPause = onToggleSistersExcusedPause
                            )
                        }

                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    } else if (activeUiCircle != null) {
                        // === SHARED 30-JUZ SPLIT CIRCLE MODE ===
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            CircleSummaryCard(
                                liveCircle = activeLiveCircle,
                                completedCount = completedCount,
                                claimedCount = claimedCount,
                                availableCount = availableCount,
                                progressFraction = progressFraction,
                                isDark = isDark,
                                onEditClick = { showEditCircleDialog = true },
                                onCopyInviteCode = {
                                    clipboardManager.setText(AnnotatedString(activeLiveCircle.inviteCode))
                                    onShowMessage("Invite code ${activeLiveCircle.inviteCode} copied")
                                },
                                onCopyInviteSummary = {
                                    val summaryText = BackupAndGroupHelper.formatGroupShareText(
                                        circle = activeUiCircle,
                                        inviteCode = activeLiveCircle.inviteCode
                                    )
                                    clipboardManager.setText(AnnotatedString(summaryText))
                                    onShowMessage("Group invite summary copied to clipboard")
                                }
                            )
                        }

                        items(count = 30, key = { it + 1 }) { index ->
                            val juzNum = index + 1
                            val claim = activeUiCircle.claims[juzNum]
                            GroupJuzCard(
                                juzNumber = juzNum,
                                claim = claim,
                                isDark = isDark,
                                onClickAvailable = { claimingJuz = juzNum },
                                onMarkCompleted = { onToggleJuzCompleted(juzNum) },
                                onClickClaimed = { editingClaimJuz = juzNum }
                            )
                        }

                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }
                }
            }
        }
    }

    claimingJuz?.let { juzNum ->
        ClaimJuzDialog(
            juzNumber = juzNum,
            defaultReaderName = signedInDisplayName,
            onClaim = { name ->
                onClaimJuz(juzNum, name)
                claimingJuz = null
            },
            onDismiss = { claimingJuz = null }
        )
    }

    editingClaimJuz?.let { juzNum ->
        val existing = activeUiCircle?.claims?.get(juzNum)
        if (existing != null) {
            ManageClaimedJuzDialog(
                juzNumber = juzNum,
                claim = existing,
                onToggleCompleted = {
                    onToggleJuzCompleted(juzNum)
                    editingClaimJuz = null
                },
                onRelease = {
                    onReleaseJuz(juzNum)
                    editingClaimJuz = null
                },
                onDismiss = { editingClaimJuz = null }
            )
        }
    }

    if (showEditCircleDialog && activeLiveCircle != null) {
        val isOwner = activeLiveCircle.ownerId == currentUserId
        EditGroupCircleDialog(
            currentName = activeLiveCircle.circleName,
            isOwner = isOwner,
            isChallengeCircle = activeType == GroupCircleType.CHALLENGE_30_JUZ,
            onSave = { name, resetClaims ->
                onUpdateCircle(name, resetClaims)
                showEditCircleDialog = false
            },
            onLeaveOrDelete = {
                onLeaveOrDeleteCircle()
                showEditCircleDialog = false
            },
            onDismiss = { showEditCircleDialog = false }
        )
    }

    if (showCreateCircleDialog) {
        CreateCircleOrChallengeDialog(
            defaultDisplayName = signedInDisplayName,
            isSubmitting = syncState.isSubmitting,
            onCreateShared = { name, seedSample ->
                onCreateSharedCircle(name, seedSample)
                showCreateCircleDialog = false
            },
            onCreateChallenge = { name, durationDays, mushafPages, antiCheat, allowLate, fairPace, creatorName, role ->
                onCreateChallengeCircle(
                    name,
                    durationDays,
                    mushafPages,
                    antiCheat,
                    allowLate,
                    fairPace,
                    creatorName,
                    role
                )
                showCreateCircleDialog = false
            },
            onDismiss = { showCreateCircleDialog = false }
        )
    }

    if (showJoinCircleDialog) {
        JoinGroupCircleDialog(
            isSubmitting = syncState.isSubmitting,
            onJoin = { code ->
                onJoinByCode(code)
                showJoinCircleDialog = false
            },
            onDismiss = { showJoinCircleDialog = false }
        )
    }

    if (pendingChallengeRulesPreview != null) {
        ChallengeRulesDialog(
            circle = pendingChallengeRulesPreview,
            currentLanguage = currentLanguage,
            isJoinMode = true,
            defaultDisplayName = signedInDisplayName,
            isSubmitting = syncState.isSubmitting,
            onConfirmJoin = { displayName, genderRole, agreedToAll ->
                onConfirmJoinChallengeWithRules(
                    pendingChallengeRulesPreview.id,
                    displayName,
                    genderRole,
                    agreedToAll
                )
            },
            onDismiss = onDismissPendingChallengeRules
        )
    }

    if (showViewRulesDialog && activeLiveCircle != null && activeType == GroupCircleType.CHALLENGE_30_JUZ) {
        ChallengeRulesDialog(
            circle = activeLiveCircle,
            currentLanguage = currentLanguage,
            isJoinMode = false,
            defaultDisplayName = signedInDisplayName,
            isSubmitting = false,
            onConfirmJoin = { _, _, _ -> },
            onDismiss = { showViewRulesDialog = false }
        )
    }

    if (showUpdateProgressDialog && activeLiveCircle != null && challengeStandings != null) {
        val myRanked = challengeStandings.rankedParticipants.firstOrNull { it.uid == currentUserId }
        if (myRanked != null) {
            UpdateChallengeProgressDialog(
                circle = activeLiveCircle,
                participant = myRanked,
                personalPlanPage = personalPlanPage,
                verifiedMadaniPages = verifiedMadaniPages,
                onOpenInAppReaderAtPage = onOpenInAppReaderAtPage,
                onSubmitProgress = { newPage, method ->
                    onUpdateChallengeProgress(newPage, method, myRanked.autoSyncFromPlan)
                    showUpdateProgressDialog = false
                },
                onDismiss = { showUpdateProgressDialog = false }
            )
        }
    }

    if (showEndEarlyConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showEndEarlyConfirmDialog = false },
            title = { Text(strings.challengeEndEarly) },
            text = { Text(strings.challengeLockedBanner) },
            confirmButton = {
                Button(
                    onClick = {
                        showEndEarlyConfirmDialog = false
                        onEndChallengeEarly(isDeviceOnline(context))
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text(strings.challengeEndEarly)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEndEarlyConfirmDialog = false }) {
                    Text(strings.actionCancel)
                }
            }
        )
    }
}

@Composable
private fun GroupHeaderRow(
    subtitle: String,
    onOpenLanguageSelector: () -> Unit,
    onOpenSettings: () -> Unit,
    onRequestResetPlan: () -> Unit
) {
    val strings = LocalAppStrings.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Box(
                    modifier = Modifier.size(38.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Groups,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Column {
                Text(
                    text = strings.tabGroupKhatm,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onOpenLanguageSelector,
                modifier = Modifier.testTag("group_language_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Translate,
                    contentDescription = strings.cdLanguage,
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier.testTag("group_settings_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = strings.cdSettings,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = onRequestResetPlan,
                modifier = Modifier.testTag("group_reset_plan_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.RestartAlt,
                    contentDescription = strings.actionResetPlan,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun CircleSummaryCard(
    liveCircle: LiveGroupCircle,
    completedCount: Int,
    claimedCount: Int,
    availableCount: Int,
    progressFraction: Float,
    isDark: Boolean,
    onEditClick: () -> Unit,
    onCopyInviteCode: () -> Unit,
    onCopyInviteSummary: () -> Unit
) {
    val strings = LocalAppStrings.current
    val liveBg = if (isDark) NightEmeraldContainer else EmeraldSoftContainer
    val liveText = if (isDark) NightEmeraldText else EmeraldSoftText
    val liveDot = if (isDark) NightSoftEmerald else DeepEmerald

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = liveCircle.circleName,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Surface(
                            shape = CircleShape,
                            color = liveBg
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(liveDot)
                                )
                                Text(
                                    text = strings.groupLiveSyncBadge,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = liveText
                                )
                            }
                        }
                    }
                    val memberCount = liveCircle.memberUids.size
                    Text(
                        text = "$completedCount done • ${claimedCount - completedCount} in progress • $availableCount open • $memberCount ${if (memberCount == 1) "member" else "members"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(
                    onClick = onEditClick,
                    modifier = Modifier.testTag("edit_group_circle_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = "Manage circle",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Surface(
                onClick = onCopyInviteCode,
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("copy_invite_code_button")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Sync,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Invite Code: ${liveCircle.inviteCode}",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = "Tap to copy",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            LinearProgressIndicator(
                progress = { progressFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(9.dp)
                    .clip(CircleShape),
                color = if (isDark) NightSoftEmerald else DeepEmerald,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                strokeCap = StrokeCap.Round
            )

            Button(
                onClick = onCopyInviteSummary,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("copy_group_summary_button"),
                shape = MaterialTheme.shapes.medium,
                contentPadding = PaddingValues(vertical = 13.dp, horizontal = 16.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.ContentCopy,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = strings.groupCopySummary,
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun GroupJuzCard(
    juzNumber: Int,
    claim: GroupJuzClaim?,
    isDark: Boolean,
    onClickAvailable: () -> Unit,
    onMarkCompleted: () -> Unit,
    onClickClaimed: () -> Unit
) {
    val strings = LocalAppStrings.current
    val containerColor = when {
        claim == null -> MaterialTheme.colorScheme.surface
        claim.isCompleted -> if (isDark) NightEmeraldContainer else EmeraldSoftContainer.copy(alpha = 0.78f)
        else -> if (isDark) NightGoldContainer.copy(alpha = 0.75f) else GoldSoftContainer.copy(alpha = 0.52f)
    }
    val borderStroke = when {
        claim == null -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        claim.isCompleted -> BorderStroke(
            1.25.dp,
            if (isDark) NightSoftEmerald.copy(alpha = 0.65f) else DeepEmerald.copy(alpha = 0.65f)
        )
        else -> BorderStroke(1.5.dp, if (isDark) NightSoftGold else BrushedGold)
    }

    Surface(
        onClick = {
            if (claim == null) onClickAvailable() else onClickClaimed()
        },
        shape = MaterialTheme.shapes.medium,
        color = containerColor,
        border = borderStroke,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("group_juz_card_$juzNumber")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${strings.juzWord} $juzNumber",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = when {
                        claim == null -> MaterialTheme.colorScheme.onSurface
                        claim.isCompleted -> if (isDark) NightEmeraldText else EmeraldSoftText
                        else -> if (isDark) NightGoldText else GoldDeepText
                    }
                )

                when {
                    claim == null -> Icon(
                        imageVector = Icons.Filled.AddCircleOutline,
                        contentDescription = "Claim Juz $juzNumber",
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.75f),
                        modifier = Modifier.size(18.dp)
                    )
                    claim.isCompleted -> Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = "Juz $juzNumber completed",
                        tint = if (isDark) NightSoftEmerald else DeepEmerald,
                        modifier = Modifier.size(18.dp)
                    )
                    else -> Icon(
                        imageVector = Icons.Filled.Person,
                        contentDescription = null,
                        tint = if (isDark) NightSoftGold else GoldDeepText,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }

            when {
                claim == null -> {
                    Text(
                        text = strings.groupAvailable,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = strings.groupTapToClaim,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                claim.isCompleted -> {
                    Text(
                        text = claim.readerName,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (isDark) NightEmeraldText else EmeraldSoftText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = strings.statusCompleted,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (isDark) NightSoftEmerald else DeepEmerald
                    )
                }
                else -> {
                    Text(
                        text = claim.readerName,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        color = if (isDark) NightGoldText else GoldDeepText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Button(
                        onClick = onMarkCompleted,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("group_mark_completed_$juzNumber"),
                        shape = MaterialTheme.shapes.small,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = strings.groupMarkCompleted,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ClaimJuzDialog(
    juzNumber: Int,
    defaultReaderName: String,
    onClaim: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val firstName = remember(defaultReaderName) {
        defaultReaderName.trim().substringBefore(" ").take(20)
    }
    var readerName by remember { mutableStateOf(firstName) }
    val quickNames = remember(firstName) {
        listOfNotNull(firstName.takeIf { it.isNotBlank() }, "Me", "Mom", "Dad", "Ahmed", "Fatima")
            .distinct()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Claim Juz $juzNumber") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = readerName,
                    onValueChange = { readerName = it.take(28) },
                    label = { Text("Participant Name") },
                    placeholder = { Text("e.g. Me, Mom, Ahmed") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("claim_juz_name_input")
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    quickNames.forEach { preset ->
                        FilterChip(
                            selected = readerName == preset,
                            onClick = { readerName = preset },
                            label = { Text(preset) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onClaim(readerName) },
                enabled = readerName.trim().isNotEmpty(),
                modifier = Modifier.testTag("confirm_claim_juz_button")
            ) {
                Text("Claim Juz")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(LocalAppStrings.current.actionCancel)
            }
        }
    )
}

@Composable
private fun ManageClaimedJuzDialog(
    juzNumber: Int,
    claim: GroupJuzClaim,
    onToggleCompleted: () -> Unit,
    onRelease: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Juz $juzNumber • ${claim.readerName}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (claim.isCompleted) {
                        "Marked completed by ${claim.readerName}."
                    } else {
                        "Currently assigned to ${claim.readerName}."
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
                Button(
                    onClick = onToggleCompleted,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (claim.isCompleted) "Mark In Progress" else "Mark Completed")
                }
                OutlinedButton(
                    onClick = onRelease,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Release Juz (Make Available)")
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(LocalAppStrings.current.actionClose)
            }
        }
    )
}

@Composable
private fun JoinGroupCircleDialog(
    isSubmitting: Boolean,
    onJoin: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var code by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(LocalAppStrings.current.groupJoinCircle) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Enter the invite code shared by your family member or Masjid organizer.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = code,
                    onValueChange = {
                        code = it.uppercase().filter { ch -> ch.isLetterOrDigit() || ch == '-' || ch == '_' }.take(24)
                    },
                    label = { Text("Invite Code") },
                    placeholder = { Text("e.g. KF7X92M4") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("join_circle_code_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onJoin(code) },
                enabled = code.trim().length >= 4 && !isSubmitting,
                modifier = Modifier.testTag("confirm_join_circle_button")
            ) {
                Text("Continue")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(LocalAppStrings.current.actionCancel)
            }
        }
    )
}

@Composable
private fun EditGroupCircleDialog(
    currentName: String,
    isOwner: Boolean,
    isChallengeCircle: Boolean,
    onSave: (String, Boolean) -> Unit,
    onLeaveOrDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(currentName) }
    var resetAllClaims by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Circle Details") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (isOwner && !isChallengeCircle) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it.take(60) },
                        label = { Text("Circle Name") },
                        placeholder = { Text("e.g. Family Ramadan Khatm") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("circle_name_input")
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Checkbox(
                            checked = resetAllClaims,
                            onCheckedChange = { resetAllClaims = it }
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Start fresh (clear all 30 Juz claims)",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    HorizontalDivider()
                } else {
                    Text(
                        text = if (isOwner) {
                            "You are the organizer of this Family Challenge."
                        } else {
                            "Only the circle organizer can rename or reset this group."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                OutlinedButton(
                    onClick = onLeaveOrDelete,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("leave_or_delete_circle_button"),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isOwner) "Delete Circle" else "Leave Circle")
                }
            }
        },
        confirmButton = {
            if (isOwner && !isChallengeCircle) {
                Button(
                    onClick = { onSave(name, resetAllClaims) },
                    enabled = name.trim().isNotEmpty(),
                    modifier = Modifier.testTag("save_circle_button")
                ) {
                    Text("Save")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(LocalAppStrings.current.actionCancel)
            }
        }
    )
}
