package com.example.ui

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.LiveGroupCircle
import com.example.domain.ChallengeEvaluator
import com.example.domain.ChallengeStandings
import com.example.domain.MushafSpotCheckQuestion
import com.example.domain.QuranSpotCheckCatalog
import com.example.domain.RankedChallengeParticipant
import com.example.model.ChallengeAntiCheatMode
import com.example.model.ChallengeFairPaceMode
import com.example.model.ChallengeGenderRole
import com.example.model.ChallengeStatus
import com.example.model.GroupCircleType
import com.example.ui.theme.BrushedGold
import com.example.ui.theme.DeepEmerald
import com.example.ui.theme.EmeraldSoftContainer
import com.example.ui.theme.EmeraldSoftText
import com.example.ui.theme.GoldDeepText
import com.example.ui.theme.GoldSoftContainer
import com.example.ui.theme.NightAmberContainer
import com.example.ui.theme.NightAmberText
import com.example.ui.theme.NightEmeraldContainer
import com.example.ui.theme.NightEmeraldText
import com.example.ui.theme.NightGoldContainer
import com.example.ui.theme.NightGoldText
import com.example.ui.theme.NightSoftEmerald
import com.example.ui.theme.NightSoftGold
import com.example.ui.theme.SoftAmberContainer
import com.example.ui.theme.SoftAmberText
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateCircleOrChallengeDialog(
    defaultDisplayName: String,
    isSubmitting: Boolean,
    onCreateShared: (name: String, seedSample: Boolean) -> Unit,
    onCreateChallenge: (
        name: String,
        durationDays: Int,
        mushafPages: Int,
        antiCheatMode: ChallengeAntiCheatMode,
        allowLateJoin: Boolean,
        fairPaceMode: ChallengeFairPaceMode,
        creatorDisplayName: String,
        creatorGenderRole: ChallengeGenderRole
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    var selectedType by remember { mutableStateOf(GroupCircleType.CHALLENGE_30_JUZ) }
    var name by remember { mutableStateOf("Family Ramadan Khatm") }
    var seedSample by remember { mutableStateOf(false) }

    var durationDaysText by remember { mutableStateOf("30") }
    var mushafPages by remember { mutableStateOf(604) }
    var antiCheatMode by remember { mutableStateOf(ChallengeAntiCheatMode.MUSHAF_SPOT_CHECK) }
    var fairPaceMode by remember { mutableStateOf(ChallengeFairPaceMode.COMPETE_ON_RANK) }
    var allowLateJoin by remember { mutableStateOf(false) }
    val firstName = remember(defaultDisplayName) {
        defaultDisplayName.trim().substringBefore(" ").ifBlank { "Me" }.take(24)
    }
    var creatorName by remember { mutableStateOf(firstName) }
    var creatorGender by remember { mutableStateOf(ChallengeGenderRole.BROTHER) }

    val parsedDuration = durationDaysText.toIntOrNull()?.coerceIn(1, 90) ?: 30
    val isChallengeValid = name.trim().isNotEmpty() &&
        creatorName.trim().isNotEmpty() &&
        (durationDaysText.toIntOrNull() ?: 0) in 1..90

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.groupCreateCircle) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Mode Selection Cards
                listOf(
                    GroupCircleType.CHALLENGE_30_JUZ to (strings.challengeModeCompeteTitle to strings.challengeModeCompeteSubtitle),
                    GroupCircleType.SHARED_JUZ to (strings.challengeModeSharedTitle to strings.challengeModeSharedSubtitle)
                ).forEach { (type, labels) ->
                    val selected = selectedType == type
                    Surface(
                        onClick = { selectedType = type },
                        shape = MaterialTheme.shapes.medium,
                        color = if (selected) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                        },
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("circle_mode_${type.name.lowercase()}")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = labels.first,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = labels.second,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(60) },
                    label = { Text("Name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_circle_name_input")
                )

                if (selectedType == GroupCircleType.SHARED_JUZ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Checkbox(
                            checked = seedSample,
                            onCheckedChange = { seedSample = it }
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Pre-fill with sample claims for testing",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                } else {
                    OutlinedTextField(
                        value = creatorName,
                        onValueChange = { creatorName = it.take(28) },
                        label = { Text(strings.challengeYourNameLabel) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_challenge_creator_name_input")
                    )

                    Text(
                        text = strings.challengeGenderLabel,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ChallengeGenderRole.entries.forEach { role ->
                            FilterChip(
                                selected = creatorGender == role,
                                onClick = { creatorGender = role },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("create_role_${role.name.lowercase()}"),
                                label = {
                                    Text(
                                        if (role == ChallengeGenderRole.BROTHER) {
                                            strings.challengeRoleBrother
                                        } else {
                                            strings.challengeRoleSister
                                        }
                                    )
                                }
                            )
                        }
                    }

                    Text(
                        text = strings.challengeDurationLabel,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(7, 15, 30).forEach { days ->
                            FilterChip(
                                selected = durationDaysText == days.toString(),
                                onClick = { durationDaysText = days.toString() },
                                label = { Text("${days}d") }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = durationDaysText,
                        onValueChange = { durationDaysText = it.filter { ch -> ch.isDigit() }.take(2) },
                        label = { Text(strings.challengeDurationLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_challenge_duration_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(604 to strings.preset604Madani, 540 to strings.preset540IndoPak).forEach { (pages, label) ->
                            FilterChip(
                                selected = mushafPages == pages,
                                onClick = { mushafPages = pages },
                                modifier = Modifier.weight(1f),
                                label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                            )
                        }
                    }

                    Text(
                        text = strings.challengeAntiCheatLabel,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            ChallengeAntiCheatMode.MUSHAF_SPOT_CHECK to strings.challengeAntiCheatMushaf,
                            ChallengeAntiCheatMode.IN_APP_VERIFIED to strings.challengeAntiCheatInApp
                        ).forEach { (mode, label) ->
                            FilterChip(
                                selected = antiCheatMode == mode,
                                onClick = { antiCheatMode = mode },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text(label) }
                            )
                        }
                    }

                    Text(
                        text = strings.challengeFairPaceLabel,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            ChallengeFairPaceMode.COMPETE_ON_RANK to strings.challengeFairPaceRank,
                            ChallengeFairPaceMode.HONOR_BADGE to strings.challengeFairPaceHonor
                        ).forEach { (mode, label) ->
                            FilterChip(
                                selected = fairPaceMode == mode,
                                onClick = { fairPaceMode = mode },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text(label) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.challengeLateJoinLabel,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = allowLateJoin,
                            onCheckedChange = { allowLateJoin = it }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (selectedType == GroupCircleType.SHARED_JUZ) {
                        onCreateShared(name, seedSample)
                    } else {
                        onCreateChallenge(
                            name,
                            parsedDuration,
                            mushafPages,
                            antiCheatMode,
                            allowLateJoin,
                            fairPaceMode,
                            creatorName,
                            creatorGender
                        )
                    }
                },
                enabled = if (selectedType == GroupCircleType.SHARED_JUZ) {
                    name.trim().isNotEmpty() && !isSubmitting
                } else {
                    isChallengeValid && !isSubmitting
                },
                modifier = Modifier.testTag("confirm_create_circle_button")
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.actionCancel)
            }
        }
    )
}

@Composable
fun ChallengeHeaderSummaryCard(
    circle: LiveGroupCircle,
    standings: ChallengeStandings,
    currentUserId: String,
    isDark: Boolean,
    isOnline: Boolean,
    isPendingSync: Boolean,
    isSubmitting: Boolean,
    onEditClick: () -> Unit,
    onViewRulesClick: () -> Unit,
    onCopyInviteCode: () -> Unit,
    onStartChallenge: () -> Unit,
    onRequestEndEarly: () -> Unit,
    onStartNewRound: () -> Unit
) {
    val strings = LocalAppStrings.current
    val isOwner = circle.ownerId == currentUserId
    val statusColor = when (standings.effectiveStatus) {
        ChallengeStatus.LOBBY -> MaterialTheme.colorScheme.secondaryContainer
        ChallengeStatus.ACTIVE -> if (isDark) NightEmeraldContainer else EmeraldSoftContainer
        ChallengeStatus.ENDED -> if (isDark) NightGoldContainer else GoldSoftContainer
    }
    val statusTextColor = when (standings.effectiveStatus) {
        ChallengeStatus.LOBBY -> MaterialTheme.colorScheme.onSecondaryContainer
        ChallengeStatus.ACTIVE -> if (isDark) NightEmeraldText else EmeraldSoftText
        ChallengeStatus.ENDED -> if (isDark) NightGoldText else GoldDeepText
    }
    val statusLabel = when (standings.effectiveStatus) {
        ChallengeStatus.LOBBY -> strings.challengeStatusLobby
        ChallengeStatus.ACTIVE -> "${strings.challengeStatusActive} • ${ChallengeEvaluator.formatCountdown(standings.remainingMillis)}"
        ChallengeStatus.ENDED -> strings.challengeStatusEnded
    }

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
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = circle.circleName,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = statusColor
                        ) {
                            Text(
                                text = statusLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = statusTextColor,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        if (isPendingSync) {
                            Surface(
                                shape = CircleShape,
                                color = if (isDark) NightAmberContainer else SoftAmberContainer
                            ) {
                                Text(
                                    text = strings.challengePendingSyncBadge,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (isDark) NightAmberText else SoftAmberText,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                IconButton(
                    onClick = onEditClick,
                    modifier = Modifier.testTag("edit_challenge_circle_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = "Manage circle",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            // Invite Code & Rules Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    onClick = onCopyInviteCode,
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("copy_challenge_invite_code_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Sync,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = circle.inviteCode,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                OutlinedButton(
                    onClick = onViewRulesClick,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.testTag("view_challenge_rules_button"),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.VerifiedUser,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = strings.challengeViewRules,
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Offline / Deadline Provisional / Locked Notices
            if (!isOnline && standings.effectiveStatus == ChallengeStatus.ACTIVE) {
                ChallengeNoticeStrip(
                    icon = Icons.Filled.CloudOff,
                    message = strings.challengeOfflineBanner,
                    isDark = isDark
                )
            } else if (!isOnline && standings.effectiveStatus == ChallengeStatus.ENDED &&
                circle.parsedChallengeStatus() != ChallengeStatus.ENDED
            ) {
                ChallengeNoticeStrip(
                    icon = Icons.Filled.CloudOff,
                    message = strings.challengeProvisionalBanner,
                    isDark = isDark
                )
            }

            if (standings.effectiveStatus == ChallengeStatus.ENDED) {
                ChallengeNoticeStrip(
                    icon = Icons.Filled.Lock,
                    message = strings.challengeLockedBanner,
                    isDark = isDark
                )
            }

            // Lifecycle Action Controls
            when (standings.effectiveStatus) {
                ChallengeStatus.LOBBY -> {
                    if (isOwner) {
                        Button(
                            onClick = onStartChallenge,
                            enabled = !isSubmitting,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("start_challenge_button"),
                            shape = MaterialTheme.shapes.medium,
                            contentPadding = PaddingValues(vertical = 13.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.challengeStartNow)
                        }
                    } else {
                        Text(
                            text = strings.challengeWaitingOwnerStart,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                ChallengeStatus.ACTIVE -> {
                    if (isOwner) {
                        OutlinedButton(
                            onClick = onRequestEndEarly,
                            enabled = !isSubmitting,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("end_challenge_early_button"),
                            shape = MaterialTheme.shapes.medium,
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Flag,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.challengeEndEarly)
                        }
                    }
                }

                ChallengeStatus.ENDED -> {
                    if (isOwner) {
                        Button(
                            onClick = onStartNewRound,
                            enabled = !isSubmitting,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("start_new_round_button"),
                            shape = MaterialTheme.shapes.medium,
                            contentPadding = PaddingValues(vertical = 13.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.challengeStartNewRound)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChallengeNoticeStrip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    message: String,
    isDark: Boolean
) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = if (isDark) NightAmberContainer.copy(alpha = 0.7f) else SoftAmberContainer.copy(alpha = 0.75f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isDark) NightAmberText else SoftAmberText,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = if (isDark) NightAmberText else SoftAmberText
            )
        }
    }
}

@Composable
fun ChallengeWinnerPodiumCard(
    circleName: String,
    standings: ChallengeStandings,
    isDark: Boolean,
    onShareResults: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val podium = standings.rankedParticipants.take(3)
    val familyTotalText = String.format(Locale.US, "%.1f", standings.familyTotalJuz)

    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = if (isDark) NightGoldContainer.copy(alpha = 0.65f) else GoldSoftContainer.copy(alpha = 0.55f),
        border = BorderStroke(1.5.dp, if (isDark) NightSoftGold else BrushedGold)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (isDark) NightSoftGold else BrushedGold
                ) {
                    Box(
                        modifier = Modifier.size(40.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.EmojiEvents,
                            contentDescription = null,
                            tint = if (isDark) NightGoldContainer else MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Column {
                    Text(
                        text = strings.challengeWinnerTitle,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (isDark) NightGoldText else GoldDeepText
                    )
                    Text(
                        text = "${strings.challengeFamilyTotalLabel}: $familyTotalText ${strings.juzWord}",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isDark) NightGoldText.copy(alpha = 0.85f) else GoldDeepText.copy(alpha = 0.85f)
                    )
                }
            }

            podium.forEach { member ->
                val medal = when (member.rank) {
                    1 -> "1st"
                    2 -> "2nd"
                    else -> "3rd"
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "$medal • ${member.displayName}",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (isDark) NightGoldText else GoldDeepText
                    )
                    val scoreText = if (member.paceProjectionApplied) {
                        "${member.actualPages}p (${strings.challengePaceAdjustedBadge}: ${member.evaluatedPages}p)"
                    } else {
                        "${member.actualPages} / ${member.mushafPages}p (${member.actualPercent}%)"
                    }
                    Text(
                        text = scoreText,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isDark) NightGoldText else GoldDeepText
                    )
                }
            }

            Button(
                onClick = {
                    val shareSummary = buildString {
                        appendLine("🏆 $circleName — ${strings.challengeWinnerTitle}")
                        standings.winner?.let { w ->
                            appendLine("Winner: ${w.displayName} (${w.evaluatedPercent}%)")
                        }
                        appendLine("${strings.challengeFamilyTotalLabel}: $familyTotalText Juz")
                        appendLine()
                        standings.rankedParticipants.forEach { m ->
                            appendLine("#${m.rank} ${m.displayName}: ${m.actualPages}/${m.mushafPages} pages (${m.actualPercent}%)")
                        }
                    }.trim()
                    onShareResults(shareSummary)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("share_challenge_results_button"),
                shape = MaterialTheme.shapes.medium
            ) {
                Icon(
                    imageVector = Icons.Filled.ContentCopy,
                    contentDescription = null,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(strings.challengeShareResults)
            }
        }
    }
}

@Composable
fun ChallengeParticipantLeaderboardCard(
    participant: RankedChallengeParticipant,
    isMe: Boolean,
    isOwner: Boolean,
    challengeEffectiveStatus: ChallengeStatus,
    isDark: Boolean,
    onUpdateProgressClick: () -> Unit,
    onToggleAutoSync: (Boolean) -> Unit,
    onToggleSistersPause: (Boolean) -> Unit
) {
    val strings = LocalAppStrings.current
    val highlightColor = when {
        participant.rank == 1 && participant.actualPages > 0 ->
            if (isDark) NightSoftGold else BrushedGold
        isMe -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.outlineVariant
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = if (isMe) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(if (isMe || participant.rank == 1) 1.5.dp else 1.dp, highlightColor),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("challenge_participant_card_${participant.uid}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (participant.rank == 1 && participant.actualPages > 0) {
                            if (isDark) NightGoldContainer else GoldSoftContainer
                        } else {
                            MaterialTheme.colorScheme.secondaryContainer
                        }
                    ) {
                        Box(
                            modifier = Modifier.size(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "#${participant.rank}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (participant.rank == 1 && participant.actualPages > 0) {
                                    if (isDark) NightGoldText else GoldDeepText
                                } else {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                }
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = participant.displayName,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (isMe) {
                                MiniTagPill(strings.challengeYouBadge, MaterialTheme.colorScheme.primary)
                            }
                            if (isOwner) {
                                MiniTagPill(strings.challengeOwnerBadge, MaterialTheme.colorScheme.secondary)
                            }
                        }
                        Text(
                            text = "${strings.juzWord} ${participant.currentJuz}/30 • ${participant.actualPages}/${participant.mushafPages} ${strings.pagePlural}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Text(
                    text = "${participant.actualPercent}%",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (isDark) NightSoftEmerald else DeepEmerald
                )
            }

            LinearProgressIndicator(
                progress = { (participant.actualPages.toFloat() / participant.mushafPages.coerceAtLeast(1)).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(CircleShape),
                color = if (isDark) NightSoftEmerald else DeepEmerald,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                strokeCap = StrokeCap.Round
            )

            // Discreet Status Badges (Excused Pause / Fair Pace / Honor Badge / Rapid Update Flag)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (participant.paused) {
                    Surface(
                        shape = CircleShape,
                        color = if (isDark) NightAmberContainer else SoftAmberContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PauseCircle,
                                contentDescription = null,
                                tint = if (isDark) NightAmberText else SoftAmberText,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = strings.challengeExcusedPauseBadge,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (isDark) NightAmberText else SoftAmberText
                            )
                        }
                    }
                }

                if (participant.paceProjectionApplied) {
                    MiniTagPill(
                        text = "${strings.challengePaceAdjustedBadge}: ${participant.evaluatedPercent}%",
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                if (participant.fairPaceHonorBadge) {
                    MiniTagPill(
                        text = strings.challengeHonorBadge,
                        color = if (isDark) NightSoftGold else GoldDeepText
                    )
                }

                if (participant.suspiciousFlag) {
                    Icon(
                        imageVector = Icons.Filled.Warning,
                        contentDescription = "Large jump logged",
                        tint = if (isDark) NightAmberText else SoftAmberText,
                        modifier = Modifier.size(15.dp)
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                if (participant.lastDeltaPages != 0 || participant.lastUpdatedAtMillis != null) {
                    val deltaSign = if (participant.lastDeltaPages > 0) "+${participant.lastDeltaPages}p" else ""
                    val ago = formatRelativeUpdate(participant.lastUpdatedAtMillis)
                    Text(
                        text = listOf(deltaSign, ago).filter { it.isNotBlank() }.joinToString(" • "),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Own Controls (only while Challenge is ACTIVE & not expired)
            if (isMe && challengeEffectiveStatus == ChallengeStatus.ACTIVE) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Button(
                    onClick = onUpdateProgressClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("update_challenge_progress_button"),
                    shape = MaterialTheme.shapes.medium,
                    contentPadding = PaddingValues(vertical = 11.dp)
                ) {
                    Text(strings.challengeUpdateProgress)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.challengeAutoSyncLabel,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = participant.autoSyncFromPlan,
                        onCheckedChange = onToggleAutoSync,
                        modifier = Modifier.testTag("challenge_autosync_switch")
                    )
                }

                // STRICT RULE: Excused Pause is strictly ONLY shown and permitted for Sisters
                if (participant.genderRole == ChallengeGenderRole.SISTER) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.challengeExcusedPauseLabel,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold)
                            )
                            Text(
                                text = strings.challengeExcusedPauseSubtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = participant.paused,
                            onCheckedChange = onToggleSistersPause,
                            modifier = Modifier.testTag("sisters_excused_pause_switch")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniTagPill(
    text: String,
    color: androidx.compose.ui.graphics.Color
) {
    Surface(
        shape = CircleShape,
        color = color.copy(alpha = 0.14f)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = color,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UpdateChallengeProgressDialog(
    circle: LiveGroupCircle,
    participant: RankedChallengeParticipant,
    personalPlanPage: Int,
    verifiedMadaniPages: Set<Int>,
    onOpenInAppReaderAtPage: (Int) -> Unit,
    onSubmitProgress: (newPage: Int, updateMethod: String) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val antiCheat = circle.parsedAntiCheatMode()
    val maxPages = circle.challengeMushafPages

    var pageInput by remember(participant.actualPages) {
        mutableStateOf(participant.actualPages.toString())
    }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var spotCheckQuestion by remember { mutableStateOf<MushafSpotCheckQuestion?>(null) }

    val activeSpotCheck = spotCheckQuestion
    if (activeSpotCheck != null) {
        MushafSpotCheckDialog(
            question = activeSpotCheck,
            onPassed = {
                spotCheckQuestion = null
                onSubmitProgress(activeSpotCheck.targetPage, "MUSHAF_SPOT_CHECK")
            },
            onDismiss = { spotCheckQuestion = null }
        )
        return
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.challengeUpdateProgress) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (antiCheat == ChallengeAntiCheatMode.MUSHAF_SPOT_CHECK) {
                        strings.challengeAntiCheatMushaf
                    } else {
                        "${strings.challengeAntiCheatInApp} (${verifiedMadaniPages.size} verified pages)"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = pageInput,
                    onValueChange = {
                        pageInput = it.filter { ch -> ch.isDigit() }.take(4)
                        errorMsg = null
                    },
                    label = { Text("${strings.summaryCurrentPage} (0–$maxPages)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    isError = errorMsg != null,
                    supportingText = errorMsg?.let { err -> { Text(err) } },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("challenge_page_input")
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(1, 5, 10, 20).forEach { step ->
                        FilterChip(
                            selected = false,
                            onClick = {
                                val next = ((pageInput.toIntOrNull() ?: participant.actualPages) + step)
                                    .coerceAtMost(maxPages)
                                pageInput = next.toString()
                                errorMsg = null
                            },
                            label = { Text("+$step") }
                        )
                    }
                    if (personalPlanPage > participant.actualPages) {
                        FilterChip(
                            selected = false,
                            onClick = {
                                pageInput = personalPlanPage.coerceAtMost(maxPages).toString()
                                errorMsg = null
                            },
                            label = { Text("Today: $personalPlanPage") }
                        )
                    }
                }

                if (antiCheat == ChallengeAntiCheatMode.IN_APP_VERIFIED) {
                    OutlinedButton(
                        onClick = {
                            val nextStart = (participant.actualPages + 1).coerceIn(1, maxPages)
                            onOpenInAppReaderAtPage(nextStart)
                            onDismiss()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MenuBook,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.challengeAntiCheatInApp)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val target = pageInput.toIntOrNull()
                    if (target == null || target !in 0..maxPages) {
                        errorMsg = "0–$maxPages"
                        return@Button
                    }

                    if (antiCheat == ChallengeAntiCheatMode.IN_APP_VERIFIED && target > participant.actualPages) {
                        val delta = target - participant.actualPages
                        if (verifiedMadaniPages.size < minOf(delta, 1) && target > personalPlanPage) {
                            errorMsg = strings.challengeAntiCheatInApp
                            return@Button
                        }
                        onSubmitProgress(target, "IN_APP_VERIFIED")
                        return@Button
                    }

                    if (ChallengeEvaluator.isJumpTooFast(
                            previousPage = participant.actualPages,
                            newPage = target,
                            lastUpdatedAtMillis = participant.lastUpdatedAtMillis,
                            nowMillis = System.currentTimeMillis()
                        )
                    ) {
                        errorMsg = strings.challengeJumpTooFastError
                        return@Button
                    }

                    if (ChallengeEvaluator.requiresSpotCheckQuiz(
                            antiCheatMode = antiCheat,
                            previousPage = participant.actualPages,
                            newPage = target
                        )
                    ) {
                        spotCheckQuestion = QuranSpotCheckCatalog.generateSpotCheckQuestion(
                            enteredPage = target,
                            challengeMushafPages = maxPages
                        )
                    } else {
                        onSubmitProgress(target, "MANUAL")
                    }
                },
                modifier = Modifier.testTag("confirm_challenge_page_button")
            ) {
                Text(strings.actionUpdate)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.actionCancel)
            }
        }
    )
}

@Composable
private fun MushafSpotCheckDialog(
    question: MushafSpotCheckQuestion,
    onPassed: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    var wrongSelected by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Shield,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(strings.challengeSpotCheckTitle)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "${strings.challengeSpotCheckBody} (Page ${question.targetPage})",
                    style = MaterialTheme.typography.bodyMedium
                )
                if (wrongSelected) {
                    Text(
                        text = strings.challengeSpotCheckWrong,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                question.options.forEach { option ->
                    OutlinedButton(
                        onClick = {
                            if (option.number == question.correctSurah.number) {
                                wrongSelected = false
                                onPassed()
                            } else {
                                wrongSelected = true
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("spot_check_option_${option.number}"),
                        shape = MaterialTheme.shapes.small
                    ) {
                        Text(
                            text = "${option.number}. ${option.englishName} • ${option.arabicName}",
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.actionCancel)
            }
        }
    )
}

private fun formatRelativeUpdate(updatedAtMillis: Long?): String {
    if (updatedAtMillis == null || updatedAtMillis <= 0L) return ""
    val diffMins = ((System.currentTimeMillis() - updatedAtMillis) / 60_000L).coerceAtLeast(0L)
    return when {
        diffMins < 1L -> "Just now"
        diffMins < 60L -> "${diffMins}m ago"
        diffMins < 1_440L -> "${diffMins / 60L}h ago"
        else -> "${diffMins / 1_440L}d ago"
    }
}
