package com.example.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.KhatmNotificationCatalog
import com.example.domain.PrayerTimesHelper
import com.example.model.KhatmNotificationAction
import com.example.model.KhatmNotificationItem
import com.example.model.PrayerSlot
import com.example.model.PrayerTimesCache
import com.example.notifications.KhatmNotificationHelper
import com.example.ui.theme.DeepEmerald
import com.example.ui.theme.EmeraldSoftContainer
import com.example.ui.theme.LocalKhatmDarkTheme
import com.example.ui.theme.NightEmeraldContainer
import com.example.ui.theme.NightEmeraldText
import com.example.ui.theme.NightSoftEmerald
import java.util.Locale

@Composable
fun NotificationsInboxScreen(
    notifications: List<KhatmNotificationItem>,
    readNotificationIds: Set<String>,
    prayerTimes: PrayerTimesCache,
    notificationsEnabled: Boolean,
    fiveDailyRemindersEnabled: Boolean,
    completedPrayersToday: Int,
    onToggleFiveDailyReminders: (Boolean) -> Unit,
    onMarkRead: (String) -> Unit,
    onMarkAllRead: (List<String>) -> Unit,
    onExecuteAction: (KhatmNotificationItem) -> Unit,
    onShowMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val isDark = LocalKhatmDarkTheme.current
    val context = LocalContext.current
    var activeGuideItem by remember { mutableStateOf<KhatmNotificationItem?>(null) }
    var pendingEnableReminder by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted && pendingEnableReminder) {
            onToggleFiveDailyReminders(true)
            onShowMessage("5× daily reading reminders turned on")
        } else if (!granted) {
            onShowMessage("Notification permission denied. Enable it in system settings for reminders.")
        }
        pendingEnableReminder = false
    }

    val headerBg = if (isDark) NightEmeraldContainer else DeepEmerald
    val headerContent = if (isDark) NightEmeraldText else Color.White
    val surfaceBg = MaterialTheme.colorScheme.background
    val badgeBg = if (isDark) NightEmeraldContainer else EmeraldSoftContainer
    val accentGreen = if (isDark) NightSoftEmerald else DeepEmerald
    val unreadDotColor = Color(0xFFD32F2F)

    val unreadCount = remember(notifications, readNotificationIds) {
        notifications.count { it.id !in readNotificationIds }
    }
    val reminderSchedule = remember(prayerTimes) {
        KhatmNotificationCatalog.buildFiveDailyReminderTimes(prayerTimes)
    }
    val activeFiveDaily = notificationsEnabled && fiveDailyRemindersEnabled

    BackHandler(enabled = activeGuideItem == null, onBack = onDismiss)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(headerBg)
            .pointerInput(Unit) { detectTapGestures { } }
            .safeDrawingPadding()
            .testTag("notifications_inbox_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(surfaceBg)
        ) {
            // Top emerald app bar matching the reference screenshot
            Surface(
                color = headerBg,
                contentColor = headerContent,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 58.dp)
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("notifications_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = headerContent
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Notifications",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = headerContent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Compact 5× daily prayer-slot reading reminder banner & toggle
            Surface(
                color = if (isDark) NightEmeraldContainer.copy(alpha = 0.55f) else EmeraldSoftContainer.copy(alpha = 0.55f),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("five_daily_reminder_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.NotificationsActive,
                                contentDescription = null,
                                tint = accentGreen,
                                modifier = Modifier.size(22.dp)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Text(
                                    text = "5× Daily Reading Reminders",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "$completedPrayersToday/5 prayers completed today",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Switch(
                            checked = activeFiveDaily,
                            onCheckedChange = { enable ->
                                if (enable) {
                                    if (KhatmNotificationHelper.hasNotificationPermission(context) ||
                                        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU
                                    ) {
                                        onToggleFiveDailyReminders(true)
                                        onShowMessage("5× daily reading reminders turned on")
                                    } else {
                                        pendingEnableReminder = true
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                } else {
                                    onToggleFiveDailyReminders(false)
                                }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = accentGreen
                            ),
                            modifier = Modifier.testTag("inbox_five_daily_switch")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PrayerSlot.entries.forEach { slot ->
                            val (hour, minute) = reminderSchedule.getValue(slot)
                            val hhmm = String.format(Locale.US, "%02d:%02d", hour, minute)
                            val displayTime = PrayerTimesHelper.formatTo12Hour(hhmm)
                                .replace(" AM", "a")
                                .replace(" PM", "p")
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 3.dp, vertical = 5.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = slot.displayName.take(3),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = accentGreen,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = displayTime,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Clip
                                    )
                                }
                            }
                        }
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Unread summary row + Mark all as read action
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (unreadCount == 1) {
                        "1 New Notification"
                    } else {
                        "$unreadCount New Notifications"
                    },
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.testTag("unread_notifications_count")
                )

                TextButton(
                    onClick = { onMarkAllRead(notifications.map { it.id }) },
                    enabled = unreadCount > 0,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("mark_all_notifications_read_button")
                ) {
                    Text(
                        text = "Mark all as read",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                        color = if (unreadCount > 0) accentGreen else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Notification feed list matching screenshot layout
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("notifications_list"),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(items = notifications, key = { it.id }) { item ->
                    val isRead = item.id in readNotificationIds
                    NotificationFeedRow(
                        item = item,
                        isRead = isRead,
                        badgeBg = badgeBg,
                        accentGreen = accentGreen,
                        unreadDotColor = unreadDotColor,
                        onRowClick = {
                            onMarkRead(item.id)
                            if (item.action == KhatmNotificationAction.OPEN_GUIDE) {
                                activeGuideItem = item
                            }
                        },
                        onActionClick = {
                            onMarkRead(item.id)
                            if (item.action == KhatmNotificationAction.OPEN_GUIDE) {
                                activeGuideItem = item
                            } else {
                                onExecuteAction(item)
                            }
                        }
                    )
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                        modifier = Modifier.padding(start = 68.dp, end = 16.dp)
                    )
                }
            }
        }
    }

    val guide = activeGuideItem
    if (guide != null) {
        AlertDialog(
            onDismissRequest = { activeGuideItem = null },
            title = {
                Text(
                    text = guide.guideHeading ?: guide.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                Text(
                    text = guide.guideBody.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(
                    onClick = { activeGuideItem = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Close", color = accentGreen)
                }
            }
        )
    }
}

@Composable
private fun NotificationFeedRow(
    item: KhatmNotificationItem,
    isRead: Boolean,
    badgeBg: Color,
    accentGreen: Color,
    unreadDotColor: Color,
    onRowClick: () -> Unit,
    onActionClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onRowClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag("notification_item_${item.id}"),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Left circular bell badge
        Surface(
            shape = CircleShape,
            color = badgeBg,
            modifier = Modifier.size(40.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Filled.Notifications,
                    contentDescription = null,
                    tint = accentGreen,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // Title, date, and rounded pill action button
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = if (isRead) FontWeight.Normal else FontWeight.SemiBold
                    ),
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f)
                )

                if (!isRead) {
                    Box(
                        modifier = Modifier
                            .padding(top = 6.dp)
                            .size(8.dp)
                            .background(unreadDotColor, CircleShape)
                            .testTag("notification_unread_dot_${item.id}")
                    )
                }
            }

            Text(
                text = item.dateLabel,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(2.dp))

            OutlinedButton(
                onClick = onActionClick,
                shape = RoundedCornerShape(50),
                border = BorderStroke(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant
                ),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("notification_action_${item.id}")
            ) {
                Text(
                    text = item.buttonLabel,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = accentGreen,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
