package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.audio.OfflineAudioDownloadManager
import com.example.audio.OfflineAudioStorageSnapshot
import com.example.audio.ReciterCatalog
import com.example.data.BundledQuranIndex
import com.example.domain.QuranSpotCheckCatalog
import com.example.ui.theme.AmiriFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AudioManagerSheet(
    playbackState: AudioPlaybackUiState,
    downloadState: OfflineAudioStorageSnapshot,
    quranIndex: BundledQuranIndex?,
    onSelectReciter: (String) -> Unit,
    onPlayOrPauseSurah: (Int) -> Unit,
    onDownloadSurah: (String, Int) -> Unit,
    onDownloadJuz: (String, Int, List<Int>) -> Unit,
    onDeleteSurah: (String, Int) -> Unit,
    onDeleteJuz: (String, Int, List<Int>) -> Unit,
    onClearReciterDownloads: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val selectedReciter = ReciterCatalog.findById(playbackState.selectedReciterId)
    val downloadedForReciter = downloadState.downloadedSurahs(selectedReciter.id)
    val offlineForReciter = downloadState.offlineSurahs(selectedReciter.id)
    val bytesForReciter = downloadState.totalBytesForReciter(selectedReciter.id)

    var activeTab by remember { mutableIntStateOf(0) } // 0 = Surahs, 1 = Juz
    var searchQuery by remember { mutableStateOf("") }
    var filterDownloadedOnly by remember { mutableStateOf(false) }
    var confirmClearDialog by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
                .navigationBarsPadding()
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 8.dp, top = 16.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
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
                                imageVector = Icons.Filled.GraphicEq,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = strings.audioRecitersTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${selectedReciter.displayName} • ${offlineForReciter.size}/114",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_audio_manager_button")
                ) {
                    Icon(Icons.Filled.Close, contentDescription = strings.actionClose)
                }
            }

            // Reciter Picker Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ReciterCatalog.reciters.forEach { reciter ->
                    val isSelected = reciter.id == selectedReciter.id
                    val count = downloadState.offlineSurahs(reciter.id).size
                    val bytes = downloadState.totalBytesForReciter(reciter.id)
                    Surface(
                        onClick = { onSelectReciter(reciter.id) },
                        shape = MaterialTheme.shapes.medium,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .width(210.dp)
                            .testTag("reciter_card_${reciter.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = reciter.shortName,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (reciter.isFeatured) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.secondaryContainer
                                    ) {
                                        Text(
                                            text = strings.audioFeaturedLabel,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                    }
                                }
                            }
                            Text(
                                text = reciter.arabicName,
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = AmiriFontFamily),
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1
                            )
                            val storageSuffix = if (bytes > 0L) " (${OfflineAudioDownloadManager.formatBytes(bytes)})" else if (reciter.bundledOfflineSurahs.isNotEmpty()) " • ${strings.audioBuiltInLabel}" else ""
                            Text(
                                text = "${reciter.styleLabel} • $count/114$storageSuffix",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Tabs
            TabRow(selectedTabIndex = activeTab, modifier = Modifier.padding(top = 4.dp)) {
                Tab(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    text = { Text(strings.audioSurahsTab, maxLines = 1) },
                    modifier = Modifier.testTag("audio_tab_surahs")
                )
                Tab(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    text = { Text(strings.audioJuzTab, maxLines = 1) },
                    modifier = Modifier.testTag("audio_tab_juz")
                )
            }

            if (activeTab == 0) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(strings.audioSearchSurahHint) },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("audio_surah_search_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !filterDownloadedOnly,
                            onClick = { filterDownloadedOnly = false },
                            label = { Text(strings.audioFilterAll) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            )
                        )
                        FilterChip(
                            selected = filterDownloadedOnly,
                            onClick = { filterDownloadedOnly = true },
                            label = { Text("${strings.audioFilterDownloaded} (${offlineForReciter.size})") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            )
                        )
                    }
                }

                val q = searchQuery.trim().lowercase()
                val filteredSurahs = remember(q, filterDownloadedOnly, offlineForReciter) {
                    QuranSpotCheckCatalog.surahs.filter { info ->
                        val matchesQuery = q.isEmpty() ||
                            info.englishName.lowercase().contains(q) ||
                            info.arabicName.contains(q) ||
                            info.number.toString() == q
                        val matchesFilter = !filterDownloadedOnly || info.number in offlineForReciter
                        matchesQuery && matchesFilter
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredSurahs, key = { it.number }) { surah ->
                        val isDownloaded = surah.number in downloadedForReciter
                        val isBundled = selectedReciter.isBundledOffline(surah.number)
                        val isOfflineReady = isDownloaded || isBundled
                        val isActivePlaying = playbackState.activeSurahNumber == surah.number &&
                            playbackState.selectedReciterId == selectedReciter.id &&
                            playbackState.isPlaying
                        val progress = downloadState.activeProgress(selectedReciter.id, surah.number)

                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 56.dp)
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                IconButton(
                                    onClick = { onPlayOrPauseSurah(surah.number) },
                                    modifier = Modifier.testTag("audio_play_surah_${surah.number}")
                                ) {
                                    Icon(
                                        imageVector = if (isActivePlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                        contentDescription = if (isActivePlaying) "Pause" else "Play",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${surah.number}. ${surah.englishName}",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = surah.arabicName,
                                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = AmiriFontFamily),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        if (isOfflineReady) {
                                            Icon(
                                                imageVector = Icons.Filled.CheckCircle,
                                                contentDescription = if (isBundled && !isDownloaded) strings.audioBuiltInLabel else strings.audioDownloadedLabel,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                text = if (isBundled && !isDownloaded) strings.audioBuiltInLabel else strings.audioOfflineReady,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }

                                when {
                                    progress != null -> {
                                        Box(
                                            modifier = Modifier.size(48.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (progress in 0.01f..0.99f) {
                                                CircularProgressIndicator(
                                                    progress = { progress },
                                                    modifier = Modifier.size(22.dp),
                                                    strokeWidth = 2.5.dp
                                                )
                                            } else {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(22.dp),
                                                    strokeWidth = 2.5.dp
                                                )
                                            }
                                        }
                                    }
                                    isDownloaded -> {
                                        IconButton(
                                            onClick = { onDeleteSurah(selectedReciter.id, surah.number) },
                                            modifier = Modifier.testTag("audio_delete_surah_${surah.number}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.DeleteOutline,
                                                contentDescription = "Delete Surah ${surah.number}",
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                    isBundled -> {
                                        Box(
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("audio_builtin_surah_${surah.number}"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.CheckCircle,
                                                contentDescription = strings.audioBuiltInLabel,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    else -> {
                                        IconButton(
                                            onClick = { onDownloadSurah(selectedReciter.id, surah.number) },
                                            modifier = Modifier.testTag("audio_download_surah_${surah.number}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Download,
                                                contentDescription = "${strings.audioDownloadSurah} ${surah.englishName}",
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items((1..30).toList(), key = { it }) { juzNumber ->
                        val surahsInJuz = remember(quranIndex, juzNumber) {
                            quranIndex?.surahsInJuz(juzNumber).orEmpty()
                        }
                        val doneCount = surahsInJuz.count { it in offlineForReciter }
                        val hasUserDownload = surahsInJuz.any { it in downloadedForReciter }
                        val allDone = surahsInJuz.isNotEmpty() && doneCount == surahsInJuz.size
                        val isBusy = surahsInJuz.any { downloadState.activeProgress(selectedReciter.id, it) != null }

                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${strings.juzWord} $juzNumber",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                    )
                                    val previewNames = surahsInJuz.take(3).mapNotNull { num ->
                                        QuranSpotCheckCatalog.surahs.firstOrNull { it.number == num }?.englishName
                                    }.joinToString(", ")
                                    val suffix = if (surahsInJuz.size > 3) " +${surahsInJuz.size - 3}" else ""
                                    Text(
                                        text = "$doneCount/${surahsInJuz.size} • $previewNames$suffix",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                when {
                                    isBusy -> {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(24.dp),
                                            strokeWidth = 2.5.dp
                                        )
                                    }
                                    allDone && hasUserDownload -> {
                                        IconButton(
                                            onClick = { onDeleteJuz(selectedReciter.id, juzNumber, surahsInJuz) },
                                            modifier = Modifier.testTag("audio_delete_juz_$juzNumber")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.DeleteOutline,
                                                contentDescription = "Remove Juz $juzNumber",
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                    allDone -> {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            modifier = Modifier
                                                .padding(horizontal = 8.dp)
                                                .testTag("audio_builtin_juz_$juzNumber")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.CheckCircle,
                                                contentDescription = strings.audioBuiltInLabel,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = strings.audioBuiltInLabel,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.primary,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                    else -> {
                                        OutlinedButton(
                                            onClick = { onDownloadJuz(selectedReciter.id, juzNumber, surahsInJuz) },
                                            enabled = surahsInJuz.isNotEmpty(),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("audio_download_juz_$juzNumber")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Download,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(strings.audioDownloadJuz, maxLines = 1)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Storage Summary Footer
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Surface(color = MaterialTheme.colorScheme.surface) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Storage,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Column {
                            Text(
                                text = "${strings.audioStorageUsed}: ${OfflineAudioDownloadManager.formatBytes(downloadState.totalBytesAll())}",
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${selectedReciter.shortName}: ${OfflineAudioDownloadManager.formatBytes(bytesForReciter)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }

                    TextButton(
                        onClick = { confirmClearDialog = true },
                        enabled = downloadedForReciter.isNotEmpty(),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("audio_clear_reciter_button")
                    ) {
                        Text(
                            text = strings.audioClearReciter,
                            color = if (downloadedForReciter.isNotEmpty()) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                            }
                        )
                    }
                }
            }
        }
    }

    if (confirmClearDialog) {
        AlertDialog(
            onDismissRequest = { confirmClearDialog = false },
            title = { Text(strings.audioClearConfirmTitle) },
            text = {
                Text("${selectedReciter.displayName} (${downloadedForReciter.size} Surahs • ${OfflineAudioDownloadManager.formatBytes(bytesForReciter)})")
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirmClearDialog = false
                        onClearReciterDownloads(selectedReciter.id)
                    }
                ) {
                    Text(strings.actionReset)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearDialog = false }) {
                    Text(strings.actionCancel)
                }
            }
        )
    }
}
