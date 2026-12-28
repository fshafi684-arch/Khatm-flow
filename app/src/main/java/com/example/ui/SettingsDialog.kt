package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.NightlightRound
import android.os.Build
import com.example.notifications.KhatmNotificationHelper
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.TefsirStoreState
import com.example.domain.HijriCalendarHelper
import com.example.domain.LocationHelper
import com.example.domain.PrayerTimesHelper
import com.example.model.AppLanguage
import com.example.model.AppSettings
import com.example.model.ArabicFontOption
import com.example.model.CityPreset
import com.example.model.MushafPageTint
import com.example.model.PrayerSlot
import com.example.model.PrayerTimesCache
import com.example.model.ReaderDisplayMode
import com.example.model.TefsirLanguage
import com.example.ui.theme.arabicFontFamilyFor
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Download
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsDialog(
    settings: AppSettings,
    effectiveDateIso: String,
    prayerTimes: PrayerTimesCache,
    isRefreshingPrayerTimes: Boolean,
    prayerTimesError: String?,
    signedInUserEmail: String? = null,
    onSignOut: (() -> Unit)? = null,
    onUpdateFirstName: (String) -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    onToggleFiveDailyReminders: (Boolean) -> Unit = {},
    onToggleJumuahReminder: (Boolean) -> Unit,
    onToggleMissedPrayerReminder: (Boolean) -> Unit,
    onSendTestNotification: () -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onToggleDarkMode: (Boolean) -> Unit,
    onSetReaderDisplayMode: (ReaderDisplayMode) -> Unit,
    onSetMushafPageTint: (MushafPageTint) -> Unit,
    onOpenSelectMushaf: () -> Unit = {},
    tefsirState: TefsirStoreState,
    onSelectTefsirLanguage: (TefsirLanguage) -> Unit,
    onDownloadTefsirLanguage: (TefsirLanguage) -> Unit,
    onSelectArabicFont: (ArabicFontOption) -> Unit,
    onOpenAudioManager: () -> Unit,
    hijriDateText: String = "",
    isHijriLiveSynced: Boolean = false,
    isRefreshingHijri: Boolean = false,
    onRefreshHijriDate: () -> Unit = {},
    onSelectCityPreset: (CityPreset) -> Unit,
    onFetchManualCity: (String, String) -> Unit,
    onLocationDetected: (Double, Double) -> Unit,
    onGenerateBackupJson: () -> String,
    onRestoreBackupJson: (String) -> Result<Unit>,
    onShowMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val coroutineScope = rememberCoroutineScope()

    var showRestoreInput by remember { mutableStateOf(false) }
    var restoreText by remember { mutableStateOf("") }
    var restoreError by remember { mutableStateOf<String?>(null) }

    var cityMenuExpanded by remember { mutableStateOf(false) }
    var manualCityText by remember(settings.manualCity) { mutableStateOf(settings.manualCity) }
    var manualCountryText by remember(settings.manualCountry) { mutableStateOf(settings.manualCountry) }
    var detectingLocation by remember { mutableStateOf(false) }
    var locationMessage by remember { mutableStateOf<String?>(null) }
    var firstNameText by remember(settings.userFirstName) { mutableStateOf(settings.userFirstName) }
    var pendingNotificationAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            pendingNotificationAction?.invoke()
        } else {
            onShowMessage("Notification permission denied. Enable in system settings if you want reminders.")
        }
        pendingNotificationAction = null
    }

    val runWithNotificationPermission: (() -> Unit) -> Unit = { action ->
        if (KhatmNotificationHelper.hasNotificationPermission(context)) {
            action()
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pendingNotificationAction = action
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            action()
        }
    }

    val detectCoordinatesAndFetch: () -> Unit = {
        coroutineScope.launch {
            detectingLocation = true
            locationMessage = null
            val coords = LocationHelper.getCurrentCoordinates(context)
            detectingLocation = false
            if (coords != null) {
                onLocationDetected(coords.first, coords.second)
                onShowMessage("Location detected — updating prayer times")
            } else {
                locationMessage = "Could not obtain GPS fix. Try selecting a city preset."
            }
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            detectCoordinatesAndFetch()
        } else {
            locationMessage = "Location permission denied. Choose a city preset or manual entry."
        }
    }

    val previewHijri = remember(effectiveDateIso, hijriDateText) {
        hijriDateText.ifBlank { HijriCalendarHelper.toHijri(effectiveDateIso).formatted() }
    }
    val previewRamadanDays = remember(effectiveDateIso) {
        HijriCalendarHelper.daysUntilRamadan(effectiveDateIso)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.settingsTitle) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 0. Language Selector (Amharic, English, Oromic, Arabic)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Translate,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = strings.languageTitle,
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                    Text(
                        text = strings.languageSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LanguageGridSelector(
                        currentLanguage = settings.appLanguage,
                        onSelectLanguage = onSelectLanguage
                    )
                }

                HorizontalDivider()

                // 0.5 Personal First Name & Notifications
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = strings.settingsFirstNameTitle,
                            style = MaterialTheme.typography.titleSmall
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = firstNameText,
                            onValueChange = { firstNameText = it.take(24) },
                            placeholder = { Text(strings.settingsFirstNameHint) },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_first_name_input")
                        )
                        Button(
                            onClick = {
                                onUpdateFirstName(firstNameText)
                                onShowMessage("Greeting name saved")
                            },
                            modifier = Modifier.testTag("save_first_name_button")
                        ) {
                            Text(strings.actionUpdate)
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(top = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Notifications,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = strings.settingsNotificationsTitle,
                            style = MaterialTheme.typography.titleSmall
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(strings.settingsNotificationsMaster, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                text = strings.settingsNotificationsMasterSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.notificationsEnabled,
                            onCheckedChange = { enable ->
                                if (enable) {
                                    runWithNotificationPermission { onToggleNotifications(true) }
                                } else {
                                    onToggleNotifications(false)
                                }
                            },
                            modifier = Modifier.testTag("notifications_master_switch")
                        )
                    }

                    if (settings.notificationsEnabled) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("5× Daily Reading Reminders", style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    text = "Remind after Fajr, Dhuhr, Asr, Maghrib & Isha",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = settings.fiveDailyRemindersEnabled,
                                onCheckedChange = onToggleFiveDailyReminders,
                                modifier = Modifier.testTag("five_daily_reminder_switch")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(strings.settingsJumuahReminder, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    text = strings.settingsJumuahReminderSubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = settings.jumuahKahfReminderEnabled,
                                onCheckedChange = onToggleJumuahReminder,
                                modifier = Modifier.testTag("jumuah_reminder_switch")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(strings.settingsMissedPrayerReminder, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    text = strings.settingsMissedPrayerReminderSubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = settings.missedPrayerReminderEnabled,
                                onCheckedChange = onToggleMissedPrayerReminder,
                                modifier = Modifier.testTag("missed_prayer_reminder_switch")
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                runWithNotificationPermission {
                                    onSendTestNotification()
                                    onShowMessage("Reminder notification sent")
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("send_test_notification_button"),
                            shape = MaterialTheme.shapes.small,
                            contentPadding = PaddingValues(vertical = 10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.NotificationsActive,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.settingsTestNotification)
                        }
                    }
                }

                HorizontalDivider()

                // 1. Dark Mode Toggle
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DarkMode,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = strings.settingsDarkMode,
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = strings.settingsDarkModeSubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Switch(
                            checked = settings.darkModeEnabled,
                            onCheckedChange = onToggleDarkMode,
                            modifier = Modifier.testTag("dark_mode_switch")
                        )
                    }
                }

                // 1.5 Mushaf Reader & Offline Audio Section
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MenuBook,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = strings.audioSettingsSectionTitle,
                            style = MaterialTheme.typography.titleSmall
                        )
                    }

                    // Mushaf Type selector (all 8 editions with real printed previews)
                    Surface(
                        onClick = onOpenSelectMushaf,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_mushaf_type_button"),
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${strings.mushafTypeLabel} (${com.example.model.MushafType.entries.size} editions)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = settings.mushafType.displayName,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = strings.selectMushafTitle,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Text(
                        text = strings.audioReaderDefaultMode,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            ReaderDisplayMode.MUSHAF to strings.readerModeMushaf,
                            ReaderDisplayMode.AYAH_CARDS to strings.readerModeAyahs
                        ).forEach { (mode, label) ->
                            val selected = settings.readerDisplayMode == mode
                            Surface(
                                onClick = { onSetReaderDisplayMode(mode) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("settings_reader_mode_${mode.name.lowercase()}"),
                                shape = MaterialTheme.shapes.small,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = strings.audioReaderDefaultTint,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            MushafPageTint.PARCHMENT to strings.mushafTintParchment,
                            MushafPageTint.SEPIA to strings.mushafTintSepia,
                            MushafPageTint.NIGHT to strings.mushafTintNight
                        ).forEach { (tint, label) ->
                            val selected = settings.mushafPageTint == tint
                            Surface(
                                onClick = { onSetMushafPageTint(tint) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("settings_mushaf_tint_${tint.name.lowercase()}"),
                                shape = MaterialTheme.shapes.small,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.secondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = strings.tefsirLanguageTitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        TefsirLanguage.entries.forEach { lang ->
                            val selected = settings.tefsirLanguage == lang
                            val isDownloaded = lang.isBundledOffline || lang in tefsirState.downloadedLanguages
                            val isDownloading = lang in tefsirState.downloadingLanguages

                            Surface(
                                onClick = { onSelectTefsirLanguage(lang) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("settings_tefsir_lang_${lang.code}"),
                                shape = MaterialTheme.shapes.small,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.secondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = lang.displayName,
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = lang.attribution,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    when {
                                        isDownloading -> {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                strokeWidth = 2.dp
                                            )
                                        }
                                        isDownloaded -> {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Check,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(13.dp),
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                                Text(
                                                    text = strings.tefsirSavedOffline,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                        else -> {
                                            OutlinedButton(
                                                onClick = { onDownloadTefsirLanguage(lang) },
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .testTag("settings_download_tefsir_${lang.code}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Download,
                                                    contentDescription = strings.tefsirDownloadOffline,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = strings.tefsirDownloadOffline,
                                                    style = MaterialTheme.typography.labelSmall
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Text(
                        text = "${strings.arabicFontLabel} (${ArabicFontOption.entries.size} styles)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        ArabicFontOption.entries.forEach { fontOption ->
                            val selected = settings.arabicFont == fontOption
                            Surface(
                                onClick = { onSelectArabicFont(fontOption) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 56.dp)
                                    .testTag("settings_arabic_font_${fontOption.name.lowercase()}"),
                                shape = MaterialTheme.shapes.small,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(end = 8.dp),
                                        verticalArrangement = Arrangement.spacedBy(1.dp)
                                    ) {
                                        Text(
                                            text = fontOption.displayName,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = fontOption.styleTag,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = fontOption.sampleText,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = arabicFontFamilyFor(fontOption),
                                            fontSize = 19.sp,
                                            lineHeight = (19f * fontOption.lineHeightMultiplier * 0.72f).sp
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onOpenAudioManager()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_manage_audio_button"),
                        shape = MaterialTheme.shapes.small,
                        contentPadding = PaddingValues(vertical = 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.GraphicEq,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.audioManageButton)
                    }
                }

                HorizontalDivider()

                // 2. Prayer Times & Location Section
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = strings.settingsPrayerLocationTitle,
                            style = MaterialTheme.typography.titleSmall
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            val hasFine = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.ACCESS_FINE_LOCATION
                            ) == PackageManager.PERMISSION_GRANTED
                            val hasCoarse = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasFine || hasCoarse) {
                                detectCoordinatesAndFetch()
                            } else {
                                locationPermissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_COARSE_LOCATION,
                                        Manifest.permission.ACCESS_FINE_LOCATION
                                    )
                                )
                            }
                        },
                        enabled = !detectingLocation && !isRefreshingPrayerTimes,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("detect_location_button"),
                        shape = MaterialTheme.shapes.small,
                        contentPadding = PaddingValues(vertical = 12.dp)
                    ) {
                        if (detectingLocation) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.MyLocation,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.settingsDetectLocation)
                    }

                    ExposedDropdownMenuBox(
                        expanded = cityMenuExpanded,
                        onExpandedChange = { cityMenuExpanded = it }
                    ) {
                        OutlinedTextField(
                            value = settings.cityPreset.label,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(strings.settingsCityPreset) },
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = cityMenuExpanded)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .testTag("city_preset_dropdown")
                        )

                        ExposedDropdownMenu(
                            expanded = cityMenuExpanded,
                            onDismissRequest = { cityMenuExpanded = false }
                        ) {
                            listOf(
                                CityPreset.ADDIS_ABABA,
                                CityPreset.MAKKAH,
                                CityPreset.MADINAH,
                                CityPreset.LONDON,
                                CityPreset.NEW_YORK,
                                CityPreset.MANUAL
                            ).forEach { preset ->
                                DropdownMenuItem(
                                    text = { Text(preset.label) },
                                    onClick = {
                                        cityMenuExpanded = false
                                        locationMessage = null
                                        onSelectCityPreset(preset)
                                    },
                                    modifier = Modifier.testTag("city_preset_${preset.name.lowercase()}")
                                )
                            }
                        }
                    }

                    if (settings.cityPreset == CityPreset.MANUAL) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = manualCityText,
                                onValueChange = { manualCityText = it },
                                label = { Text("City") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("manual_city_input")
                            )
                            OutlinedTextField(
                                value = manualCountryText,
                                onValueChange = { manualCountryText = it },
                                label = { Text("Country") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("manual_country_input")
                            )
                        }

                        Button(
                            onClick = { onFetchManualCity(manualCityText, manualCountryText) },
                            enabled = !isRefreshingPrayerTimes,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("fetch_manual_prayer_times_button"),
                            shape = MaterialTheme.shapes.small,
                            contentPadding = PaddingValues(vertical = 11.dp)
                        ) {
                            Text(strings.settingsFetchTimes)
                        }
                    }

                    // Cached Prayer Times Preview Strip
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = prayerTimes.locationLabel,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                if (isRefreshingPrayerTimes) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(14.dp),
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Text(
                                        text = if (prayerTimes.isFromNetwork) "Live • Cached" else "Offline",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            val fajr = prayerTimes.timings24h[PrayerSlot.FAJR]?.let(PrayerTimesHelper::formatTo12HourNoPeriod) ?: "--"
                            val maghrib = prayerTimes.timings24h[PrayerSlot.MAGHRIB]?.let(PrayerTimesHelper::formatTo12HourNoPeriod) ?: "--"
                            Text(
                                text = "Fajr $fajr • Maghrib $maghrib",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            )
                            val notice = locationMessage ?: prayerTimesError
                            if (notice != null) {
                                Text(
                                    text = notice,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    }
                }

                HorizontalDivider()

                // 3. Official Umm al-Qura Hijri Calendar (Auto-Synced)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.NightlightRound,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Hijri Calendar (Umm al-Qura)",
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = if (isHijriLiveSynced) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            }
                        ) {
                            Text(
                                text = if (isHijriLiveSynced) "Auto-Synced" else "Built-in UAQ",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (isHijriLiveSynced) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                    Text(
                        text = "Synced automatically online using the official Saudi Umm al-Qura calendar with built-in offline calculation.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "Hijri Today: $previewHijri",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Text(
                                    text = "Ramadan countdown: $previewRamadanDays days",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                                )
                            }
                            TextButton(
                                onClick = onRefreshHijriDate,
                                enabled = !isRefreshingHijri,
                                modifier = Modifier.testTag("refresh_hijri_button")
                            ) {
                                if (isRefreshingHijri) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Text("Sync")
                                }
                            }
                        }
                    }
                }

                HorizontalDivider()

                // 4. Export / Backup Progress (JSON)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = strings.settingsBackupTitle,
                        style = MaterialTheme.typography.titleSmall
                    )

                    Button(
                        onClick = {
                            val json = onGenerateBackupJson()
                            clipboardManager.setText(AnnotatedString(json))
                            onShowMessage("Backup JSON copied to clipboard")
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("copy_backup_button"),
                        shape = MaterialTheme.shapes.small,
                        contentPadding = PaddingValues(vertical = 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.settingsCopyBackup)
                    }

                    OutlinedButton(
                        onClick = {
                            showRestoreInput = !showRestoreInput
                            restoreError = null
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("toggle_restore_backup_button"),
                        shape = MaterialTheme.shapes.small,
                        contentPadding = PaddingValues(vertical = 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Restore,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.settingsRestoreBackup)
                    }

                    if (showRestoreInput) {
                        OutlinedTextField(
                            value = restoreText,
                            onValueChange = {
                                restoreText = it
                                restoreError = null
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("restore_backup_input"),
                            label = { Text("Paste Backup JSON") },
                            isError = restoreError != null,
                            supportingText = restoreError?.let { err -> { Text(err) } },
                            maxLines = 4
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    clipboardManager.getText()?.text?.let { pasted ->
                                        restoreText = pasted
                                        restoreError = null
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(vertical = 10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ContentPaste,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Paste")
                            }

                            Button(
                                onClick = {
                                    onRestoreBackupJson(restoreText)
                                        .onSuccess {
                                            onShowMessage("Progress restored from backup")
                                            onDismiss()
                                        }
                                        .onFailure {
                                            restoreError = "Invalid backup JSON format"
                                        }
                                },
                                enabled = restoreText.isNotBlank(),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("confirm_restore_backup_button"),
                                contentPadding = PaddingValues(vertical = 10.dp)
                            ) {
                                Text("Restore")
                            }
                        }
                    }
                }

                if (!signedInUserEmail.isNullOrBlank() && onSignOut != null) {
                    HorizontalDivider()

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AccountCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = strings.settingsAccountTitle,
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                        Text(
                            text = signedInUserEmail,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(
                            onClick = {
                                onSignOut()
                                onDismiss()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_sign_out_button"),
                            shape = MaterialTheme.shapes.small,
                            contentPadding = PaddingValues(vertical = 11.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Logout,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.settingsSignOut)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.actionDone)
            }
        }
    )
}
