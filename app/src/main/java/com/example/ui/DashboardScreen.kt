package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.DateHelper
import com.example.domain.PrayerTimesHelper
import com.example.domain.ReadingBookmark
import com.example.domain.ReadingCoachHelper
import com.example.model.AppLanguage
import com.example.model.DailySplitMode
import com.example.model.DashboardSummary
import com.example.model.PaceStatus
import com.example.model.PrayerReadingAssignment
import com.example.model.PrayerSlot
import com.example.model.PrayerTimesCache
import com.example.model.ReadingPlan
import com.example.model.RecalibrationPreview
import com.example.model.ResumePausePreview
import com.example.ui.theme.BrushedGold
import com.example.ui.theme.DeepEmerald
import com.example.ui.theme.DeepEmeraldDark
import com.example.ui.theme.EmeraldSoftContainer
import com.example.ui.theme.EmeraldSoftText
import com.example.ui.theme.GoldDeepText
import com.example.ui.theme.GoldSoftContainer
import com.example.ui.theme.LocalKhatmDarkTheme
import com.example.ui.theme.NightAmberBackground
import com.example.ui.theme.NightAmberBorder
import com.example.ui.theme.NightAmberContainer
import com.example.ui.theme.NightAmberText
import com.example.ui.theme.NightEmeraldContainer
import com.example.ui.theme.NightEmeraldText
import com.example.ui.theme.NightGoldContainer
import com.example.ui.theme.NightGoldText
import com.example.ui.theme.NightSoftEmerald
import com.example.ui.theme.NightSoftGold
import com.example.ui.theme.SoftAmberBackground
import com.example.ui.theme.SoftAmberBorder
import com.example.ui.theme.SoftAmberContainer
import com.example.ui.theme.SoftAmberText
import java.util.Locale

@Composable
fun DashboardScreen(
    plan: ReadingPlan,
    summary: DashboardSummary,
    effectiveDateIso: String,
    hijriDateText: String,
    ramadanCountdownDays: Int,
    simulatedDayOffset: Int,
    prayerTimes: PrayerTimesCache,
    nextUpcomingPrayer: PrayerSlot,
    missedPrayersToday: List<PrayerSlot>,
    isFridayToday: Boolean,
    userFirstName: String,
    appLanguage: AppLanguage,
    resumePausePreview: ResumePausePreview?,
    pageInputError: String?,
    onTogglePauseSchedule: (Boolean) -> Unit,
    onResumeRecalculate: () -> Unit,
    onResumeExtend: () -> Unit,
    onDismissResumeDialog: () -> Unit,
    onTogglePrayer: (PrayerSlot) -> Unit,
    onToggleSingleDaily: () -> Unit,
    onOpenQuranReader: (PrayerSlot?, Int, Int) -> Unit,
    onOpenSurahAlKahf: () -> Unit,
    onUpdateManualPage: (String) -> Boolean,
    onRedistributeMissedPages: () -> Unit,
    onExtendTargetDate: () -> Unit,
    onSimulateNextDay: () -> Unit,
    onResetSimulatedDate: () -> Unit,
    onClearPageError: () -> Unit,
    unreadNotificationsCount: Int = 0,
    onOpenNotifications: () -> Unit = {},
    onOpenNearbyMosques: () -> Unit = {},
    readingBookmarks: List<ReadingBookmark> = emptyList(),
    onOpenQuranHub: () -> Unit = {},
    onOpenQibla: () -> Unit = {},
    onOpenDuaDhikr: () -> Unit = {},
    onOpenMuslimAi: () -> Unit = {},
    onOpenBookmarks: () -> Unit = {},
    onResumeBookmark: (ReadingBookmark) -> Unit = {},
    onOpenLanguageSelector: () -> Unit,
    onOpenSettings: () -> Unit,
    onRequestResetPlan: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val isDark = LocalKhatmDarkTheme.current
    var previewExpanded by remember { mutableStateOf(false) }
    var pageInputText by remember(summary.currentPage) {
        mutableStateOf(summary.currentPage.toString())
    }
    val focusManager = LocalFocusManager.current

    LaunchedEffect(summary.currentPage) {
        pageInputText = summary.currentPage.toString()
    }

    val coachingBanner = remember(appLanguage, userFirstName, summary, missedPrayersToday, isFridayToday) {
        ReadingCoachHelper.buildTodayCoachBanner(
            language = appLanguage,
            firstName = userFirstName,
            summary = summary,
            missedPrayers = missedPrayersToday,
            isFridayToday = isFridayToday
        )
    }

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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header with protected horizontal KhatmFlow brand, Hijri date, and compact action icons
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
                                imageVector = Icons.Filled.MenuBook,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = "KhatmFlow",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Clip
                            )
                        }
                        val targetSubtitle = if (simulatedDayOffset > 0) {
                            "$hijriDateText • Sim +${simulatedDayOffset}d"
                        } else {
                            hijriDateText
                        }
                        Text(
                            text = targetSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (simulatedDayOffset > 0) {
                                if (isDark) NightAmberText else SoftAmberText
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onOpenNotifications,
                        modifier = Modifier.testTag("dashboard_notifications_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Notifications,
                                contentDescription = "Notifications",
                                tint = MaterialTheme.colorScheme.primary
                            )
                            if (unreadNotificationsCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFD32F2F))
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = onOpenLanguageSelector,
                        modifier = Modifier.testTag("dashboard_language_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Translate,
                            contentDescription = strings.cdLanguage,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }

                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = strings.cdSettings,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    IconButton(
                        onClick = onRequestResetPlan,
                        modifier = Modifier.testTag("reset_plan_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.RestartAlt,
                            contentDescription = strings.actionResetPlan,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Personalized Coaching & Jumu'ah Surah Al-Kahf Advice Banner
            CoachingAdviceCard(
                greeting = coachingBanner.greeting,
                message = coachingBanner.message,
                isFridayKahf = coachingBanner.isFridayKahf,
                isDark = isDark,
                openKahfLabel = strings.coachOpenSurahKahf,
                onOpenSurahAlKahf = onOpenSurahAlKahf
            )

            // Pause Schedule Toggle Row
            PauseScheduleCard(
                isPaused = summary.isPaused,
                pausedDays = summary.pausedDays,
                isDark = isDark,
                onTogglePause = onTogglePauseSchedule
            )

            // Calm Reassuring Pause Banner when Paused
            AnimatedVisibility(visible = summary.isPaused) {
                PausedReassuranceBanner(pausedDays = summary.pausedDays, isDark = isDark)
            }

            // Top Summary Card with Pace Status Pill & Ramadan Countdown
            SummaryProgressCard(
                plan = plan,
                summary = summary,
                ramadanCountdownDays = ramadanCountdownDays,
                isDark = isDark
            )

            // Islamic Tools Quick-Access Grid (Al-Quran Hub, Muslim AI, Qibla, Dua & Dhikr, Bookmarks, Nearby Mosques)
            IslamicToolsQuickGridCard(
                language = appLanguage,
                bookmarkCount = readingBookmarks.size,
                onOpenQuranHub = onOpenQuranHub,
                onOpenMuslimAi = onOpenMuslimAi,
                onOpenQibla = onOpenQibla,
                onOpenDuaDhikr = onOpenDuaDhikr,
                onOpenBookmarks = onOpenBookmarks,
                onOpenNearbyMosques = onOpenNearbyMosques
            )

            // Non-Judgmental Recalibration Banner (hidden when Paused, shown when behind >= 1 day)
            AnimatedVisibility(visible = summary.showRecalibrationBanner && summary.recalibrationPreview != null) {
                summary.recalibrationPreview?.let { preview ->
                    val behindPages = (summary.paceStatus as? PaceStatus.Behind)?.pagesBehind ?: 0
                    RecalibrationBanner(
                        behindPages = behindPages,
                        targetDateIso = plan.targetDateIso,
                        preview = preview,
                        isDark = isDark,
                        onRedistributeClick = onRedistributeMissedPages,
                        onExtendClick = onExtendTargetDate
                    )
                }
            }

            // Today's Reading Section (softly dimmed & disabled when Paused)
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.alpha(if (summary.isPaused) 0.48f else 1f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = strings.todaysReadingTitle,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            val subtitleText = when {
                                summary.isPaused -> strings.schedulePaused
                                summary.todayTargetPages > 0 ->
                                    "${summary.todayStartPage}–${summary.todayEndPage} • ${summary.todayTargetPages} ${strings.pagePlural}"
                                else -> strings.statusCompleted
                            }
                            Text(
                                text = subtitleText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (summary.isPaused) {
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text(
                                    text = strings.statusPaused,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else if (plan.splitMode == DailySplitMode.FIVE_PRAYERS && !summary.isKhatmComplete) {
                            val checkedCount = summary.prayerAssignments.count { it.isCompleted }
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Text(
                                    text = "$checkedCount / 5",
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }

                    if (summary.isKhatmComplete) {
                        KhatmCompletedBanner()
                    } else if (plan.splitMode == DailySplitMode.FIVE_PRAYERS) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            summary.prayerAssignments.forEach { assignment ->
                                val rawTime = prayerTimes.timings24h[assignment.slot]
                                val formattedTime = rawTime?.let(PrayerTimesHelper::formatTo12Hour)
                                val isNextUpcoming = !summary.isPaused &&
                                    !assignment.isCompleted &&
                                    assignment.slot == nextUpcomingPrayer &&
                                    assignment.pageCount > 0
                                val slotBookmark = readingBookmarks.firstOrNull { it.prayerSlot == assignment.slot }
                                PrayerAssignmentCard(
                                    assignment = assignment,
                                    prayerTime12h = formattedTime,
                                    isNextUpcoming = isNextUpcoming,
                                    isPaused = summary.isPaused,
                                    isDark = isDark,
                                    bookmarkedPage = slotBookmark?.madaniPage,
                                    language = appLanguage,
                                    onClick = { onTogglePrayer(assignment.slot) },
                                    onReadPagesClick = {
                                        if (slotBookmark != null) {
                                            onResumeBookmark(slotBookmark)
                                        } else {
                                            onOpenQuranReader(
                                                assignment.slot,
                                                assignment.startPage,
                                                assignment.endPage
                                            )
                                        }
                                    }
                                )
                            }
                        }
                    } else {
                        SingleDailyGoalCard(
                            summary = summary,
                            isCompleted = plan.singleDailyCompleted,
                            isPaused = summary.isPaused,
                            onToggleComplete = onToggleSingleDaily,
                            onReadPagesClick = {
                                onOpenQuranReader(
                                    null,
                                    summary.todayStartPage,
                                    summary.todayEndPage
                                )
                            }
                        )
                    }
                }
            }

            // Update Current Page Card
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
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.EditNote,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = strings.updateCurrentPageTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        OutlinedTextField(
                            value = pageInputText,
                            onValueChange = { input ->
                                pageInputText = input.filter { it.isDigit() }.take(5)
                                if (pageInputError != null) onClearPageError()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("manual_page_input"),
                            label = { Text(strings.updateCurrentPageHint) },
                            supportingText = if (pageInputError != null) {
                                { Text(pageInputError) }
                            } else {
                                { Text("0 – ${summary.totalPages}") }
                            },
                            isError = pageInputError != null,
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    if (onUpdateManualPage(pageInputText)) {
                                        focusManager.clearFocus()
                                    }
                                }
                            ),
                            shape = MaterialTheme.shapes.medium,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline
                            )
                        )

                        Button(
                            onClick = {
                                if (onUpdateManualPage(pageInputText)) {
                                    focusManager.clearFocus()
                                }
                            },
                            modifier = Modifier
                                .padding(top = 4.dp)
                                .height(56.dp)
                                .testTag("update_page_button"),
                            shape = MaterialTheme.shapes.medium,
                            contentPadding = PaddingValues(horizontal = 20.dp)
                        ) {
                            Text(
                                text = strings.actionUpdate,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }

            // Collapsible Developer / Preview Time-Travel Controls at the bottom
            PreviewControlsBar(
                expanded = previewExpanded,
                onToggleExpand = { previewExpanded = !previewExpanded },
                effectiveDateIso = effectiveDateIso,
                simulatedDayOffset = simulatedDayOffset,
                isDark = isDark,
                onSimulateNextDay = onSimulateNextDay,
                onResetSimulatedDate = onResetSimulatedDate
            )

            Spacer(modifier = Modifier.height(8.dp))
        }
    }

    if (resumePausePreview != null) {
        ResumeScheduleDialog(
            preview = resumePausePreview,
            onRecalculate = onResumeRecalculate,
            onExtendTargetDate = onResumeExtend,
            onDismiss = onDismissResumeDialog
        )
    }
}

@Composable
private fun PauseScheduleCard(
    isPaused: Boolean,
    pausedDays: Int,
    isDark: Boolean,
    onTogglePause: (Boolean) -> Unit
) {
    val strings = LocalAppStrings.current
    val activeBg = if (isDark) NightEmeraldContainer.copy(alpha = 0.6f) else EmeraldSoftContainer.copy(alpha = 0.5f)
    val activeBorder = if (isDark) NightSoftEmerald.copy(alpha = 0.5f) else DeepEmerald.copy(alpha = 0.45f)

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = if (isPaused) activeBg else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (isPaused) activeBorder else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.SelfImprovement,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = strings.pauseScheduleLabel,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    val subtitle = if (isPaused && pausedDays > 0) {
                        "${strings.statusPaused} (${pausedDays}d)"
                    } else {
                        strings.pauseScheduleSubtitle
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Switch(
                checked = isPaused,
                onCheckedChange = onTogglePause,
                modifier = Modifier.testTag("pause_schedule_switch"),
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = if (isDark) NightSoftEmerald else DeepEmerald
                )
            )
        }
    }
}

@Composable
private fun PausedReassuranceBanner(pausedDays: Int, isDark: Boolean) {
    val strings = LocalAppStrings.current
    val bgColor = if (isDark) NightEmeraldContainer else EmeraldSoftContainer.copy(alpha = 0.72f)
    val borderColor = if (isDark) NightSoftEmerald.copy(alpha = 0.45f) else DeepEmerald.copy(alpha = 0.35f)
    val textColor = if (isDark) NightEmeraldText else EmeraldSoftText
    val iconTint = if (isDark) NightSoftEmerald else DeepEmerald

    Surface(
        shape = MaterialTheme.shapes.large,
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("paused_reassurance_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = iconTint.copy(alpha = 0.16f)
            ) {
                Box(
                    modifier = Modifier.size(38.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.PauseCircle,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = strings.pauseBannerMessage,
                    style = MaterialTheme.typography.titleSmall,
                    color = textColor
                )
                if (pausedDays > 0) {
                    Text(
                        text = "${strings.statusPaused}: ${pausedDays}d",
                        style = MaterialTheme.typography.bodySmall,
                        color = textColor.copy(alpha = 0.85f)
                    )
                }
            }
        }
    }
}

@Composable
private fun ResumeScheduleDialog(
    preview: ResumePausePreview,
    onRecalculate: () -> Unit,
    onExtendTargetDate: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.resumeDialogTitle) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "${strings.statusPaused}: ${preview.pausedDays}d",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Button(
                    onClick = onRecalculate,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("resume_recalculate_button"),
                    shape = MaterialTheme.shapes.medium,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.Start
                    ) {
                        Text(
                            text = strings.resumeOptionRecalculate,
                            style = MaterialTheme.typography.labelLarge
                        )
                        Text(
                            text = String.format(
                                Locale.US,
                                "%s • %.1f %s/d",
                                DateHelper.formatDisplayDate(preview.originalTargetDateIso),
                                preview.recalculatedDailyPages,
                                strings.pagePlural
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                        )
                    }
                }

                OutlinedButton(
                    onClick = onExtendTargetDate,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("resume_extend_button"),
                    shape = MaterialTheme.shapes.medium,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    border = BorderStroke(1.25.dp, MaterialTheme.colorScheme.primary)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.Start
                    ) {
                        Text(
                            text = strings.resumeOptionExtend,
                            style = MaterialTheme.typography.labelLarge
                        )
                        Text(
                            text = "+${preview.pausedDays}d • ${DateHelper.formatDisplayDate(preview.extendedTargetDateIso)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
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

@Composable
private fun SummaryProgressCard(
    plan: ReadingPlan,
    summary: DashboardSummary,
    ramadanCountdownDays: Int,
    isDark: Boolean
) {
    val strings = LocalAppStrings.current
    val animatedProgress by animateFloatAsState(
        targetValue = summary.progressFraction,
        animationSpec = tween(durationMillis = 350),
        label = "khatm_progress"
    )

    val cardBrush = if (isDark) {
        Brush.linearGradient(colors = listOf(Color(0xFF0E3E2A), Color(0xFF0A2A1E)))
    } else {
        Brush.linearGradient(colors = listOf(DeepEmerald, DeepEmeraldDark))
    }

    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        shadowElevation = 2.dp,
        border = BorderStroke(1.dp, (if (isDark) NightSoftGold else BrushedGold).copy(alpha = 0.45f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(brush = cardBrush)
                .padding(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = strings.summaryOverallProgress,
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                        Text(
                            text = summary.progressFormatted,
                            modifier = Modifier.testTag("summary_progress_percent"),
                            style = MaterialTheme.typography.displaySmall,
                            color = Color.White
                        )
                    }

                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PaceStatusPill(paceStatus = summary.paceStatus, isDark = isDark)

                        val metaText = if (plan.khatmCount > 1) {
                            "${strings.khatmSingular} ${summary.currentKhatmNumber}/${plan.khatmCount} • ${ramadanCountdownDays}d"
                        } else {
                            "${ramadanCountdownDays}d"
                        }
                        Text(
                            text = metaText,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFFDE69B)
                        )
                    }
                }

                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(CircleShape)
                        .testTag("overall_progress_bar"),
                    color = if (isDark) NightSoftGold else BrushedGold,
                    trackColor = Color.White.copy(alpha = 0.18f),
                    strokeCap = StrokeCap.Round
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (summary.isPaused) {
                            "${strings.statusPaused}: ${summary.expectedPageToday}"
                        } else {
                            "p. ${summary.expectedPageToday}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.72f)
                    )
                    Text(
                        text = DateHelper.formatDisplayDate(plan.targetDateIso),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }

                HorizontalDivider(color = Color.White.copy(alpha = 0.14f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    SummaryMetric(
                        label = strings.summaryCurrentPage,
                        value = "${summary.currentPage} / ${summary.totalPages}",
                        modifier = Modifier
                            .weight(1f)
                            .testTag("summary_current_page")
                    )
                    SummaryMetric(
                        label = strings.summaryCurrentJuz,
                        value = "${strings.juzWord} ${summary.currentJuz}",
                        modifier = Modifier
                            .weight(0.85f)
                            .testTag("summary_current_juz")
                    )
                    SummaryMetric(
                        label = strings.summaryDaysLeft,
                        value = "${summary.daysLeft}d",
                        modifier = Modifier
                            .weight(0.7f)
                            .testTag("summary_days_left")
                    )
                    SummaryMetric(
                        label = strings.summaryPagesPerDay,
                        value = String.format(Locale.US, "%.1f", summary.exactPagesPerDay),
                        modifier = Modifier
                            .weight(0.85f)
                            .testTag("summary_pages_per_day")
                    )
                }
            }
        }
    }
}

@Composable
private fun PaceStatusPill(paceStatus: PaceStatus, isDark: Boolean) {
    val strings = LocalAppStrings.current
    val style = when (paceStatus) {
        PaceStatus.Paused -> StatusPillStyle(
            bgColor = if (isDark) NightEmeraldContainer else EmeraldSoftContainer,
            textColor = if (isDark) NightEmeraldText else EmeraldSoftText,
            borderColor = if (isDark) NightSoftEmerald else Color(0xFF86C5A2),
            icon = Icons.Filled.PauseCircle,
            text = strings.statusPaused
        )
        PaceStatus.OnTrack -> StatusPillStyle(
            bgColor = if (isDark) NightEmeraldContainer else EmeraldSoftContainer,
            textColor = if (isDark) NightEmeraldText else EmeraldSoftText,
            borderColor = if (isDark) NightSoftEmerald else Color(0xFF86C5A2),
            icon = Icons.Filled.CheckCircle,
            text = strings.statusOnTrack
        )
        is PaceStatus.Ahead -> StatusPillStyle(
            bgColor = if (isDark) NightGoldContainer else GoldSoftContainer,
            textColor = if (isDark) NightGoldText else GoldDeepText,
            borderColor = if (isDark) NightSoftGold else BrushedGold,
            icon = Icons.Filled.TrendingUp,
            text = strings.aheadLabel(paceStatus.pagesAhead)
        )
        is PaceStatus.Behind -> StatusPillStyle(
            bgColor = if (isDark) NightAmberContainer else SoftAmberContainer,
            textColor = if (isDark) NightAmberText else SoftAmberText,
            borderColor = if (isDark) NightAmberBorder else SoftAmberBorder,
            icon = Icons.Filled.Schedule,
            text = strings.behindLabel(paceStatus.pagesBehind)
        )
    }

    Surface(
        shape = CircleShape,
        color = style.bgColor,
        border = BorderStroke(1.dp, style.borderColor),
        modifier = Modifier.testTag("pace_status_pill")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = style.icon,
                contentDescription = null,
                tint = style.textColor,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = style.text,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = style.textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private data class StatusPillStyle(
    val bgColor: Color,
    val textColor: Color,
    val borderColor: Color,
    val icon: ImageVector,
    val text: String
)

@Composable
private fun RecalibrationBanner(
    behindPages: Int,
    targetDateIso: String,
    preview: RecalibrationPreview,
    isDark: Boolean,
    onRedistributeClick: () -> Unit,
    onExtendClick: () -> Unit
) {
    val strings = LocalAppStrings.current
    val bgColor = if (isDark) NightAmberBackground else SoftAmberBackground
    val containerAccent = if (isDark) NightAmberContainer else SoftAmberContainer
    val borderColor = if (isDark) NightAmberBorder else SoftAmberBorder
    val textColor = if (isDark) NightAmberText else SoftAmberText

    Surface(
        shape = MaterialTheme.shapes.large,
        color = bgColor,
        border = BorderStroke(1.dp, borderColor.copy(alpha = 0.7f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("recalibration_banner")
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
                    color = containerAccent
                ) {
                    Box(
                        modifier = Modifier.size(36.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Spa,
                            contentDescription = null,
                            tint = textColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = strings.recalibrationTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = textColor
                    )
                    Text(
                        text = "$behindPages ${strings.pagePlural} ${strings.recalibrationSubtitlePrefix}",
                        style = MaterialTheme.typography.bodySmall,
                        color = textColor.copy(alpha = 0.88f)
                    )
                }
            }

            Button(
                onClick = onRedistributeClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("recalibrate_redistribute_button"),
                shape = MaterialTheme.shapes.medium,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.Start,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = strings.recalibrationOptionA,
                        style = MaterialTheme.typography.labelLarge
                    )
                    Text(
                        text = String.format(
                            Locale.US,
                            "%s • %.1f %s/d",
                            DateHelper.formatDisplayDate(targetDateIso),
                            preview.redistributedPagesPerDay,
                            strings.pagePlural
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                    )
                }
            }

            OutlinedButton(
                onClick = onExtendClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("recalibrate_extend_button"),
                shape = MaterialTheme.shapes.medium,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                border = BorderStroke(1.25.dp, borderColor),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = if (isDark) NightAmberContainer.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.8f),
                    contentColor = textColor
                )
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.Start,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = strings.recalibrationOptionB,
                        style = MaterialTheme.typography.labelLarge,
                        color = textColor
                    )
                    Text(
                        text = String.format(
                            Locale.US,
                            "%.1f %s/d • %s",
                            preview.currentPacePagesPerDay,
                            strings.pagePlural,
                            DateHelper.formatDisplayDate(preview.extendedTargetDateIso)
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = textColor.copy(alpha = 0.85f)
                    )
                }
            }
        }
    }
}

@Composable
private fun PreviewControlsBar(
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    effectiveDateIso: String,
    simulatedDayOffset: Int,
    isDark: Boolean,
    onSimulateNextDay: () -> Unit,
    onResetSimulatedDate: () -> Unit
) {
    val strings = LocalAppStrings.current
    val amberBg = if (isDark) NightAmberContainer else SoftAmberContainer
    val amberText = if (isDark) NightAmberText else SoftAmberText

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Surface(
                onClick = onToggleExpand,
                color = Color.Transparent,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("preview_controls_toggle")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Tune,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = strings.previewControlsTitle,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (simulatedDayOffset > 0) {
                            Surface(
                                shape = CircleShape,
                                color = amberBg
                            ) {
                                Text(
                                    text = "+${simulatedDayOffset}d",
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = amberText
                                )
                            }
                        }
                        Icon(
                            imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = if (expanded) "Collapse preview controls" else "Expand preview controls",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CalendarToday,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        val dateLabel = if (simulatedDayOffset > 0) {
                            "${DateHelper.formatDisplayDate(effectiveDateIso)} (+${simulatedDayOffset}d)"
                        } else {
                            DateHelper.formatDisplayDate(effectiveDateIso)
                        }
                        Text(
                            text = dateLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Button(
                        onClick = onSimulateNextDay,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("simulate_next_day_button"),
                        shape = MaterialTheme.shapes.small,
                        contentPadding = PaddingValues(vertical = 12.dp, horizontal = 14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = amberBg,
                            contentColor = amberText
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Filled.FastForward,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.previewSimulateNextDay,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    OutlinedButton(
                        onClick = onResetSimulatedDate,
                        enabled = simulatedDayOffset > 0,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reset_simulated_date_button"),
                        shape = MaterialTheme.shapes.small,
                        contentPadding = PaddingValues(vertical = 12.dp, horizontal = 14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.RestartAlt,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.previewResetDate,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryMetric(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.72f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PrayerAssignmentCard(
    assignment: PrayerReadingAssignment,
    prayerTime12h: String?,
    isNextUpcoming: Boolean,
    isPaused: Boolean,
    isDark: Boolean,
    bookmarkedPage: Int? = null,
    language: AppLanguage = AppLanguage.AMHARIC,
    onClick: () -> Unit,
    onReadPagesClick: () -> Unit
) {
    val strings = LocalAppStrings.current
    val isDisabled = isPaused || assignment.pageCount == 0
    val nextBg = if (isDark) NightGoldContainer.copy(alpha = 0.25f) else GoldSoftContainer.copy(alpha = 0.28f)
    val nextBorder = if (isDark) NightSoftGold else BrushedGold

    val containerColor by animateColorAsState(
        targetValue = when {
            assignment.isCompleted -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
            isNextUpcoming -> nextBg
            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
        },
        animationSpec = tween(durationMillis = 220),
        label = "prayer_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            assignment.isCompleted -> MaterialTheme.colorScheme.primary
            isNextUpcoming -> nextBorder
            else -> MaterialTheme.colorScheme.outline
        },
        animationSpec = tween(durationMillis = 220),
        label = "prayer_border"
    )

    Surface(
        onClick = onClick,
        enabled = !isDisabled,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("prayer_card_${assignment.slot.name.lowercase()}"),
        shape = MaterialTheme.shapes.medium,
        color = containerColor,
        border = BorderStroke(
            if (assignment.isCompleted || isNextUpcoming) 1.5.dp else 1.dp,
            borderColor
        )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (assignment.isCompleted) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        border = if (assignment.isCompleted) null else BorderStroke(
                            1.dp,
                            if (isNextUpcoming) nextBorder else MaterialTheme.colorScheme.outline
                        )
                    ) {
                        Box(
                            modifier = Modifier.size(38.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = prayerIcon(assignment.slot),
                                contentDescription = null,
                                tint = if (assignment.isCompleted) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.primary
                                },
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val prayerLabel = strings.prayerName(assignment.slot)
                            val titleWithTime = if (prayerTime12h != null) {
                                "$prayerLabel • $prayerTime12h"
                            } else {
                                prayerLabel
                            }
                            Text(
                                text = titleWithTime,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (isNextUpcoming) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (isDark) NightGoldContainer else GoldSoftContainer,
                                    border = BorderStroke(1.dp, nextBorder),
                                    modifier = Modifier.testTag("next_prayer_badge_${assignment.slot.name.lowercase()}")
                                ) {
                                    Text(
                                        text = strings.nextPrayerBadge,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (isDark) NightGoldText else GoldDeepText
                                    )
                                }
                            }
                        }
                        val rangeLabel = when {
                            assignment.pageCount == 0 -> "0 ${strings.pagePlural}"
                            assignment.startPage == assignment.endPage ->
                                "${assignment.startPage} (1 ${strings.pageSingular})"
                            else ->
                                "${assignment.startPage}–${assignment.endPage} (${assignment.pageCount} ${strings.pagePlural})"
                        }
                        Text(
                            text = rangeLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Icon(
                    imageVector = if (assignment.isCompleted) {
                        Icons.Filled.CheckCircle
                    } else {
                        Icons.Outlined.RadioButtonUnchecked
                    },
                    contentDescription = if (assignment.isCompleted) {
                        "${strings.prayerName(assignment.slot)} ${strings.statusCompleted}"
                    } else {
                        strings.prayerName(assignment.slot)
                    },
                    tint = if (assignment.isCompleted) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(24.dp)
                )
            }

            if (assignment.pageCount > 0 && !isPaused) {
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                )
                TextButton(
                    onClick = onReadPagesClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("read_prayer_pages_${assignment.slot.name.lowercase()}"),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Icon(
                        imageVector = if (bookmarkedPage != null) Icons.Filled.Bookmark else Icons.Filled.MenuBook,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (bookmarkedPage != null) {
                            IslamicToolsStrings.resumeFromPage(language, bookmarkedPage)
                        } else {
                            strings.readActionLabel(assignment.startPage, assignment.endPage)
                        },
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun IslamicToolsQuickGridCard(
    language: AppLanguage,
    bookmarkCount: Int,
    onOpenQuranHub: () -> Unit,
    onOpenMuslimAi: () -> Unit,
    onOpenQibla: () -> Unit,
    onOpenDuaDhikr: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenNearbyMosques: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = IslamicToolsStrings.toolsSectionTitle(language),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ToolTile(
                    icon = Icons.Filled.MenuBook,
                    label = IslamicToolsStrings.alQuranHubTitle(language),
                    tint = DeepEmerald,
                    tag = "tool_quran_hub",
                    onClick = onOpenQuranHub,
                    modifier = Modifier.weight(1f)
                )
                ToolTile(
                    icon = Icons.Filled.AutoAwesome,
                    label = IslamicToolsStrings.muslimAiTitle(language),
                    tint = Color(0xFF6B3DF5),
                    tag = "tool_muslim_ai",
                    onClick = onOpenMuslimAi,
                    modifier = Modifier.weight(1f)
                )
                ToolTile(
                    icon = Icons.Filled.Explore,
                    label = IslamicToolsStrings.qiblaTitle(language),
                    tint = Color(0xFF00897B),
                    tag = "tool_qibla",
                    onClick = onOpenQibla,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ToolTile(
                    icon = Icons.Filled.VolunteerActivism,
                    label = IslamicToolsStrings.duaDhikrTitle(language),
                    tint = Color(0xFFD87A00),
                    tag = "tool_dua_dhikr",
                    onClick = onOpenDuaDhikr,
                    modifier = Modifier.weight(1f)
                )
                ToolTile(
                    icon = Icons.Filled.Bookmark,
                    label = if (bookmarkCount > 0) {
                        "${IslamicToolsStrings.bookmarksTitle(language)} ($bookmarkCount)"
                    } else {
                        IslamicToolsStrings.bookmarksTitle(language)
                    },
                    tint = Color(0xFF0097A7),
                    tag = "tool_bookmarks",
                    onClick = onOpenBookmarks,
                    modifier = Modifier.weight(1f)
                )
                ToolTile(
                    icon = Icons.Filled.Mosque,
                    label = IslamicToolsStrings.nearbyMosquesTitle(language),
                    tint = DeepEmerald,
                    tag = "dashboard_nearby_mosques_card",
                    onClick = onOpenNearbyMosques,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun ToolTile(
    icon: ImageVector,
    label: String,
    tint: Color,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = tint.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.22f)),
        modifier = modifier
            .heightIn(min = 72.dp)
            .testTag(tag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(24.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SingleDailyGoalCard(
    summary: DashboardSummary,
    isCompleted: Boolean,
    isPaused: Boolean,
    onToggleComplete: () -> Unit,
    onReadPagesClick: () -> Unit
) {
    val strings = LocalAppStrings.current
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = if (isCompleted) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (isCompleted) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outline
            }
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = if (summary.todayStartPage == summary.todayEndPage) {
                            "${summary.todayStartPage}"
                        } else {
                            "${summary.todayStartPage}–${summary.todayEndPage}"
                        },
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${summary.todayTargetPages} ${strings.pagePlural}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = if (isCompleted) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.secondaryContainer
                    }
                ) {
                    Box(
                        modifier = Modifier.size(40.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isCompleted) Icons.Filled.Check else Icons.Filled.MenuBook,
                            contentDescription = null,
                            tint = if (isCompleted) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            },
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            if (summary.todayTargetPages > 0 && !isPaused) {
                OutlinedButton(
                    onClick = onReadPagesClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("read_single_daily_pages_button"),
                    contentPadding = PaddingValues(vertical = 12.dp),
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                ) {
                    Icon(
                        imageVector = Icons.Filled.MenuBook,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = strings.readActionLabel(summary.todayStartPage, summary.todayEndPage),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            if (isCompleted) {
                OutlinedButton(
                    onClick = onToggleComplete,
                    enabled = !isPaused,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("single_daily_complete_button"),
                    contentPadding = PaddingValues(vertical = 14.dp),
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = strings.completedToday,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            } else {
                Button(
                    onClick = onToggleComplete,
                    enabled = !isPaused,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("single_daily_complete_button"),
                    contentPadding = PaddingValues(vertical = 14.dp),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = strings.markTodayComplete,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun KhatmCompletedBanner() {
    val strings = LocalAppStrings.current
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.secondaryContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.AutoAwesome,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(28.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = strings.khatmCompleteTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Text(
                    text = strings.khatmCompleteSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                )
            }
        }
    }
}

@Composable
private fun CoachingAdviceCard(
    greeting: String,
    message: String,
    isFridayKahf: Boolean,
    isDark: Boolean,
    openKahfLabel: String,
    onOpenSurahAlKahf: () -> Unit
) {
    val bgColor = if (isFridayKahf) {
        if (isDark) NightGoldContainer.copy(alpha = 0.38f) else GoldSoftContainer.copy(alpha = 0.48f)
    } else {
        if (isDark) NightEmeraldContainer.copy(alpha = 0.4f) else EmeraldSoftContainer.copy(alpha = 0.42f)
    }
    val borderColor = if (isFridayKahf) {
        if (isDark) NightSoftGold.copy(alpha = 0.55f) else BrushedGold.copy(alpha = 0.7f)
    } else {
        if (isDark) NightSoftEmerald.copy(alpha = 0.45f) else DeepEmerald.copy(alpha = 0.35f)
    }
    val titleColor = if (isFridayKahf) {
        if (isDark) NightGoldText else GoldDeepText
    } else {
        if (isDark) NightEmeraldText else EmeraldSoftText
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("coaching_advice_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = titleColor,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = greeting,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = titleColor
                )
            }

            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (isFridayKahf) {
                Button(
                    onClick = onOpenSurahAlKahf,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("open_surah_kahf_button"),
                    shape = MaterialTheme.shapes.medium,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.MenuBook,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = openKahfLabel,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

private fun prayerIcon(slot: PrayerSlot): ImageVector = when (slot) {
    PrayerSlot.FAJR -> Icons.Filled.WbTwilight
    PrayerSlot.DHUHR -> Icons.Filled.LightMode
    PrayerSlot.ASR -> Icons.Filled.WbSunny
    PrayerSlot.MAGHRIB -> Icons.Filled.NightsStay
    PrayerSlot.ISHA -> Icons.Filled.Bedtime
}
