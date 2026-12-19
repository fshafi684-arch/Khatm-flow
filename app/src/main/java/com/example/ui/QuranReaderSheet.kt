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
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.automirrored.filled.NavigateBefore
import androidx.compose.material.icons.automirrored.filled.NavigateNext
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Verified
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
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.OfflineAudioStorageSnapshot
import com.example.audio.ReciterCatalog
import com.example.data.BundledQuranIndex
import com.example.domain.QuranSpotCheckCatalog
import com.example.model.MushafPageTint
import com.example.model.QuranAyahItem
import com.example.model.ReaderDisplayMode
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.BrushedGold
import com.example.ui.theme.LocalKhatmDarkTheme
import com.example.ui.theme.NightSoftGold
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuranReaderSheet(
    readerState: QuranReaderUiState,
    quranIndex: BundledQuranIndex?,
    readerDisplayMode: ReaderDisplayMode,
    mushafZoomScale: Float,
    mushafPageTint: MushafPageTint,
    showTranslation: Boolean,
    verifiedMadaniPages: Set<Int>,
    playbackState: AudioPlaybackUiState,
    downloadState: OfflineAudioStorageSnapshot,
    onSetReaderDisplayMode: (ReaderDisplayMode) -> Unit,
    onSetMushafZoomScale: (Float) -> Unit,
    onSetMushafPageTint: (MushafPageTint) -> Unit,
    onMarkPageVerified: (Int) -> Unit,
    onToggleTranslation: (Boolean) -> Unit,
    onSelectPageIndex: (Int) -> Unit,
    onJumpToMadaniPage: (Int) -> Unit,
    onPlayOrPauseSurah: (Int) -> Unit,
    onSkipAudioBy: (Long) -> Unit,
    onSeekAudioTo: (Long) -> Unit,
    onCycleAudioSpeed: () -> Unit,
    onToggleAudioRepeat: () -> Unit,
    onDownloadPageAudio: (List<Int>) -> Unit,
    onOpenAudioManager: () -> Unit,
    onRetry: () -> Unit,
    onFinishAndMarkComplete: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isDark = LocalKhatmDarkTheme.current
    val currentPageNum = readerState.currentMadaniPage
    val currentContent = readerState.loadedPages[currentPageNum]
    val isPageVerified = currentPageNum in verifiedMadaniPages
    val currentJuz = quranIndex?.juzForPage(currentPageNum)
        ?: currentContent?.ayahs?.firstOrNull()?.juzNumber
        ?: 1
    val surahsOnCurrentPage = remember(currentPageNum, currentContent, quranIndex) {
        currentContent?.ayahs?.map { it.surahNumber }?.distinct()?.ifEmpty { null }
            ?: quranIndex?.surahsOnPage(currentPageNum)
            ?: emptyList()
    }
    val primarySurahOnPage = surahsOnCurrentPage.firstOrNull() ?: 1
    val activeReciter = ReciterCatalog.findById(playbackState.selectedReciterId)
    val downloadedForReciter = downloadState.downloadedSurahs(activeReciter.id)
    val pageAudioAllOffline = surahsOnCurrentPage.isNotEmpty() && surahsOnCurrentPage.all { it in downloadedForReciter }
    val pageAudioDownloading = surahsOnCurrentPage.any { downloadState.activeProgress(activeReciter.id, it) != null }

    var secondsOnPage by remember(currentPageNum) { mutableIntStateOf(0) }
    var showJumpDialog by remember { mutableStateOf(false) }

    LaunchedEffect(currentPageNum, currentContent != null) {
        if (currentContent != null && currentPageNum !in verifiedMadaniPages) {
            while (secondsOnPage < 20) {
                delay(1_000L)
                secondsOnPage += 1
            }
            onMarkPageVerified(currentPageNum)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.95f)
                .navigationBarsPadding()
        ) {
            // Top Header Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 6.dp, top = 12.dp, bottom = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.MenuBook,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = readerState.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "${strings.juzWord} $currentJuz • ${strings.pageSingular} $currentPageNum",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                            if (isPageVerified) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Verified,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(11.dp)
                                        )
                                        Text(
                                            text = strings.readerVerifiedBadge,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            } else if (currentContent != null) {
                                Text(
                                    text = "• ${(20 - secondsOnPage).coerceAtLeast(1)}s",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                IconButton(
                    onClick = { showJumpDialog = true },
                    modifier = Modifier.testTag("mushaf_open_jump_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = strings.mushafJumpTitle,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_quran_reader_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = strings.actionClose
                    )
                }
            }

            // Mode Toggle (Mushaf / Ayahs) + Tint Chips or Translation Switch
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = readerDisplayMode == ReaderDisplayMode.MUSHAF,
                    onClick = { onSetReaderDisplayMode(ReaderDisplayMode.MUSHAF) },
                    label = { Text(strings.readerModeMushaf, maxLines = 1) },
                    modifier = Modifier.testTag("reader_mode_mushaf_chip"),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                    )
                )
                FilterChip(
                    selected = readerDisplayMode == ReaderDisplayMode.AYAH_CARDS,
                    onClick = { onSetReaderDisplayMode(ReaderDisplayMode.AYAH_CARDS) },
                    label = { Text(strings.readerModeAyahs, maxLines = 1) },
                    modifier = Modifier.testTag("reader_mode_ayahs_chip"),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                    )
                )

                Spacer(modifier = Modifier.width(2.dp))

                if (readerDisplayMode == ReaderDisplayMode.MUSHAF) {
                    MushafPageTint.entries.forEach { tint ->
                        val tintLabel = when (tint) {
                            MushafPageTint.PARCHMENT -> strings.mushafTintParchment
                            MushafPageTint.SEPIA -> strings.mushafTintSepia
                            MushafPageTint.NIGHT -> strings.mushafTintNight
                        }
                        FilterChip(
                            selected = mushafPageTint == tint,
                            onClick = { onSetMushafPageTint(tint) },
                            label = { Text(tintLabel, maxLines = 1) },
                            modifier = Modifier.testTag("mushaf_tint_${tint.name.lowercase()}"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        )
                    }
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = strings.readerShowTranslation,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                        Switch(
                            checked = showTranslation,
                            onCheckedChange = onToggleTranslation,
                            modifier = Modifier.testTag("reader_translation_switch")
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Main Reading Surface
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when {
                    currentContent != null && readerDisplayMode == ReaderDisplayMode.MUSHAF -> {
                        MushafPageView(
                            content = currentContent,
                            madaniPage = currentPageNum,
                            juzNumber = currentJuz,
                            tint = mushafPageTint,
                            persistedZoom = mushafZoomScale,
                            canGoPrev = readerState.selectedPageIndex > 0,
                            canGoNext = readerState.selectedPageIndex < readerState.madaniPages.lastIndex,
                            onZoomCommitted = onSetMushafZoomScale,
                            onGoPrevPage = { onSelectPageIndex(readerState.selectedPageIndex - 1) },
                            onGoNextPage = { onSelectPageIndex(readerState.selectedPageIndex + 1) }
                        )
                    }

                    currentContent != null -> {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("quran_reader_verses_list"),
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(
                                items = currentContent.ayahs,
                                key = { "${it.surahNumber}_${it.numberInSurah}" }
                            ) { ayah ->
                                AyahCard(
                                    ayah = ayah,
                                    showTranslation = showTranslation,
                                    goldAccent = if (isDark) NightSoftGold else BrushedGold
                                )
                            }
                        }
                    }

                    readerState.isLoading -> {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Loading ${strings.pageSingular} $currentPageNum...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    else -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = readerState.errorMessage ?: "Page unavailable offline.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            OutlinedButton(
                                onClick = onRetry,
                                modifier = Modifier.testTag("retry_quran_page_button")
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Retry")
                            }
                        }
                    }
                }
            }

            // Compact Integrated Audio Control Dock
            ReaderAudioDock(
                surahOnPage = primarySurahOnPage,
                surahsOnPage = surahsOnCurrentPage,
                playbackState = playbackState,
                pageAudioAllOffline = pageAudioAllOffline,
                pageAudioDownloading = pageAudioDownloading,
                onPlayOrPauseSurah = onPlayOrPauseSurah,
                onSkipAudioBy = onSkipAudioBy,
                onSeekAudioTo = onSeekAudioTo,
                onCycleSpeed = onCycleAudioSpeed,
                onToggleRepeat = onToggleAudioRepeat,
                onDownloadPageAudio = onDownloadPageAudio,
                onOpenAudioManager = onOpenAudioManager
            )

            // Bottom Prev / Next + Finish / Done CTA
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (readerState.madaniPages.size > 1) {
                        OutlinedButton(
                            onClick = { onSelectPageIndex(readerState.selectedPageIndex - 1) },
                            enabled = readerState.selectedPageIndex > 0,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("reader_prev_page_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.NavigateBefore,
                                contentDescription = strings.mushafPrevPage,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Button(
                        onClick = onFinishAndMarkComplete,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("finish_mark_complete_button"),
                        shape = MaterialTheme.shapes.medium,
                        contentPadding = PaddingValues(vertical = 12.dp, horizontal = 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        val ctaLabel = when {
                            readerState.isFullBrowser -> strings.readerFinishBrowse
                            readerState.targetSlot != null -> strings.readerFinishPrayer
                            else -> strings.readerFinishDaily
                        }
                        Text(
                            text = ctaLabel,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (readerState.madaniPages.size > 1) {
                        OutlinedButton(
                            onClick = { onSelectPageIndex(readerState.selectedPageIndex + 1) },
                            enabled = readerState.selectedPageIndex < readerState.madaniPages.lastIndex,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("reader_next_page_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.NavigateNext,
                                contentDescription = strings.mushafNextPage,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showJumpDialog) {
        MushafJumpDialog(
            currentMadaniPage = currentPageNum,
            quranIndex = quranIndex,
            onJumpToPage = onJumpToMadaniPage,
            onDismiss = { showJumpDialog = false }
        )
    }
}

@Composable
private fun ReaderAudioDock(
    surahOnPage: Int,
    surahsOnPage: List<Int>,
    playbackState: AudioPlaybackUiState,
    pageAudioAllOffline: Boolean,
    pageAudioDownloading: Boolean,
    onPlayOrPauseSurah: (Int) -> Unit,
    onSkipAudioBy: (Long) -> Unit,
    onSeekAudioTo: (Long) -> Unit,
    onCycleSpeed: () -> Unit,
    onToggleRepeat: () -> Unit,
    onDownloadPageAudio: (List<Int>) -> Unit,
    onOpenAudioManager: () -> Unit
) {
    val strings = LocalAppStrings.current
    val targetSurah = playbackState.activeSurahNumber ?: surahOnPage
    val surahInfo = remember(targetSurah) {
        QuranSpotCheckCatalog.surahs.firstOrNull { it.number == targetSurah }
    }
    val activeReciter = playbackState.activeReciter
    val isPlayingTarget = playbackState.activeSurahNumber == targetSurah && playbackState.isPlaying

    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(
                    onClick = { onPlayOrPauseSurah(targetSurah) },
                    modifier = Modifier.testTag("reader_audio_play_pause_button")
                ) {
                    when {
                        playbackState.isBuffering -> {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        }
                        isPlayingTarget -> {
                            Icon(
                                imageVector = Icons.Filled.Pause,
                                contentDescription = "Pause recitation",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        else -> {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = "Play recitation",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = surahInfo?.let { "${it.number}. ${it.englishName}" } ?: "Surah $targetSurah",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Surface(
                            shape = CircleShape,
                            color = if (pageAudioAllOffline || playbackState.isPlayingOfflineFile) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surface
                            }
                        ) {
                            Text(
                                text = if (pageAudioAllOffline || playbackState.isPlayingOfflineFile) {
                                    strings.audioOfflineReady
                                } else {
                                    strings.audioStreamingOnline
                                },
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Surface(
                        onClick = onOpenAudioManager,
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0f),
                        modifier = Modifier.testTag("reader_open_audio_manager_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.GraphicEq,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = activeReciter.shortName,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onCycleSpeed,
                    modifier = Modifier.testTag("reader_audio_speed_button")
                ) {
                    Text(
                        text = "${formatSpeed(playbackState.playbackSpeed)}×",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                IconButton(
                    onClick = onToggleRepeat,
                    modifier = Modifier.testTag("reader_audio_repeat_button")
                ) {
                    Icon(
                        imageVector = if (playbackState.repeatSurah) Icons.Filled.RepeatOne else Icons.Filled.Repeat,
                        contentDescription = "Repeat Surah",
                        tint = if (playbackState.repeatSurah) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(19.dp)
                    )
                }

                IconButton(
                    onClick = { onDownloadPageAudio(surahsOnPage) },
                    enabled = surahsOnPage.isNotEmpty() && !pageAudioDownloading && !pageAudioAllOffline,
                    modifier = Modifier.testTag("reader_download_page_audio_button")
                ) {
                    when {
                        pageAudioDownloading -> {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        }
                        pageAudioAllOffline -> {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = strings.audioDownloadedLabel,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        else -> {
                            Icon(
                                imageVector = Icons.Filled.Download,
                                contentDescription = strings.audioDownloadPage,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            if (playbackState.activeSurahNumber != null && playbackState.durationMs > 0L) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = { onSkipAudioBy(-15_000L) },
                        modifier = Modifier.testTag("reader_audio_rewind_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Replay10,
                            contentDescription = "Rewind",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = formatMs(playbackState.positionMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Slider(
                        value = playbackState.positionMs.toFloat().coerceIn(0f, playbackState.durationMs.toFloat()),
                        onValueChange = { onSeekAudioTo(it.toLong()) },
                        valueRange = 0f..playbackState.durationMs.toFloat(),
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = formatMs(playbackState.durationMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    IconButton(
                        onClick = { onSkipAudioBy(15_000L) },
                        modifier = Modifier.testTag("reader_audio_forward_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Forward10,
                            contentDescription = "Forward",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            playbackState.errorMessage?.let { err ->
                Text(
                    text = err,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp)
                )
            }
        }
    }
}

private fun formatSpeed(speed: Float): String = when {
    kotlin.math.abs(speed - 0.75f) < 0.01f -> "0.75"
    kotlin.math.abs(speed - 1.25f) < 0.01f -> "1.25"
    kotlin.math.abs(speed - 1.5f) < 0.01f -> "1.5"
    else -> "1"
}

private fun formatMs(ms: Long): String {
    val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSeconds / 60L
    val secs = totalSeconds % 60L
    return "%d:%02d".format(mins, secs)
}

@Composable
private fun AyahCard(
    ayah: QuranAyahItem,
    showTranslation: Boolean,
    goldAccent: androidx.compose.ui.graphics.Color
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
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
                Text(
                    text = "${ayah.surahEnglishName} • ${ayah.surahNumber}:${ayah.numberInSurah}",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = ayah.surahArabicName,
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = AmiriFontFamily),
                    color = goldAccent
                )
            }

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Text(
                    text = "${ayah.arabicText} ﴿${ayah.numberInSurah}﴾",
                    modifier = Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = AmiriFontFamily,
                        fontSize = 24.sp,
                        lineHeight = 42.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Start
                )
            }

            if (showTranslation && !ayah.englishText.isNullOrBlank()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                Text(
                    text = ayah.englishText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
