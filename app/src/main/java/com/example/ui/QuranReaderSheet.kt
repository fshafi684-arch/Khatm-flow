package com.example.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.scrollBy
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.KeyboardDoubleArrowDown
import androidx.compose.material.icons.filled.KeyboardDoubleArrowUp
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.OfflineAudioStorageSnapshot
import com.example.audio.ReciterCatalog
import com.example.data.BundledQuranIndex
import com.example.data.TefsirStoreState
import com.example.domain.QuranSpotCheckCatalog
import com.example.model.ArabicFontOption
import com.example.model.MushafPageTint
import com.example.model.ReaderDisplayMode
import com.example.model.TefsirLanguage
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Monochrome continuous-scroll Quran reader matching the user's reference screenshots:
 * - Top bar: Back arrow, "1. Al-Fatihah, Juz 1 ▼" jump selector, Contents icon, Display Options icon.
 * - Body: Continuous vertical LazyColumn with slim "Juz X : Page Y" / "Page Y" page divider banners,
 *   pinch-to-zoom scaling, and seamless switching between Mushaf mode and Tefsir (Translation) mode.
 * - Auto Scroll: Smooth hands-free vertical scrolling (levels 1–20), pauses on drag, keeps screen on,
 *   and transforms the bottom bar into the Auto Scroll control strip.
 * - Bottom bar: Contents | Auto Scroll | Audio | Done (transforms into Auto Scroll bar when active).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuranReaderSheet(
    readerState: QuranReaderUiState,
    quranIndex: BundledQuranIndex?,
    readerDisplayMode: ReaderDisplayMode,
    mushafZoomScale: Float,
    mushafPageTint: MushafPageTint,
    tefsirLanguage: TefsirLanguage,
    tefsirState: TefsirStoreState,
    arabicFont: ArabicFontOption,
    arabicFontSizeSp: Float,
    tefsirFontSizeSp: Float,
    autoScrollSpeedLevel: Int,
    verifiedMadaniPages: Set<Int>,
    playbackState: AudioPlaybackUiState,
    downloadState: OfflineAudioStorageSnapshot,
    onSetReaderDisplayMode: (ReaderDisplayMode) -> Unit,
    onSetMushafZoomScale: (Float) -> Unit,
    onSetMushafPageTint: (MushafPageTint) -> Unit,
    onSelectTefsirLanguage: (TefsirLanguage) -> Unit,
    onDownloadTefsirLanguage: (TefsirLanguage) -> Unit,
    onSelectArabicFont: (ArabicFontOption) -> Unit,
    onSetArabicFontSizeSp: (Float) -> Unit,
    onSetTefsirFontSizeSp: (Float) -> Unit,
    onSetAutoScrollSpeedLevel: (Int) -> Unit,
    onMarkPageVerified: (Int) -> Unit,
    onSelectPageIndex: (Int) -> Unit,
    onJumpToMadaniPage: (Int) -> Unit,
    onPlayOrPauseSurah: (Int) -> Unit,
    onUpdateAudioRange: (Int, Int, Int, Int) -> Unit,
    onPlaySurahRange: (Int, Int, Int, Int) -> Unit,
    onCycleAudioSpeed: () -> Unit,
    onDownloadSurahsBatch: (List<Int>, String) -> Unit,
    onOpenAudioManager: () -> Unit,
    onOpenSettings: (() -> Unit)? = null,
    onRetry: () -> Unit,
    onFinishAndMarkComplete: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val palette = remember(mushafPageTint) { mushafPaletteForTint(mushafPageTint) }
    val coroutineScope = rememberCoroutineScope()
    val view = LocalView.current

    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = readerState.selectedPageIndex.coerceIn(0, readerState.madaniPages.lastIndex.coerceAtLeast(0))
    )

    var showJumpDialog by remember { mutableStateOf(false) }
    var showDisplayMenu by remember { mutableStateOf(false) }
    var showAudioSheet by remember { mutableStateOf(false) }

    // Local pinch zoom multiplier layered on top of arabicFontSizeSp
    var zoomScale by remember { mutableFloatStateOf(mushafZoomScale.coerceIn(0.85f, 2.0f)) }
    val effectiveArabicSizeSp = (arabicFontSizeSp * zoomScale).coerceIn(16f, 48f)

    // Auto Scroll state
    var isAutoScrollMode by remember { mutableStateOf(false) }
    var isAutoScrollPaused by remember { mutableStateOf(false) }
    var autoScrollElapsedSeconds by remember { mutableIntStateOf(0) }
    var lastUserDragged by remember { mutableStateOf(false) }

    // Keep screen on only while actively auto-scrolling
    val keepAwake = isAutoScrollMode && !isAutoScrollPaused
    DisposableEffect(view, keepAwake) {
        val prev = view.keepScreenOn
        if (keepAwake) {
            view.keepScreenOn = true
        }
        onDispose {
            view.keepScreenOn = prev
        }
    }

    // Smooth auto-scroll driver + elapsed timer
    LaunchedEffect(isAutoScrollMode, isAutoScrollPaused, autoScrollSpeedLevel) {
        if (!isAutoScrollMode || isAutoScrollPaused) return@LaunchedEffect
        var tickAccumMs = 0L
        val frameDelayMs = 16L
        while (isAutoScrollMode && !isAutoScrollPaused) {
            val pxPerTick = 0.25f + (autoScrollSpeedLevel.coerceIn(1, 20) * 0.22f)
            val consumed = listState.scrollBy(pxPerTick)
            if (consumed == 0f && !listState.canScrollForward) {
                isAutoScrollPaused = true
                break
            }
            delay(frameDelayMs)
            tickAccumMs += frameDelayMs
            if (tickAccumMs >= 1000L) {
                autoScrollElapsedSeconds += 1
                tickAccumMs -= 1000L
            }
        }
    }

    // Sync jump changes from ViewModel into LazyColumn
    LaunchedEffect(readerState.selectedPageIndex, readerState.madaniPages.size) {
        val targetIdx = readerState.selectedPageIndex.coerceIn(0, readerState.madaniPages.lastIndex.coerceAtLeast(0))
        val visibleIdx = listState.firstVisibleItemIndex
        if (kotlin.math.abs(targetIdx - visibleIdx) > 1) {
            listState.scrollToItem(targetIdx)
        }
    }

    // Derive the currently visible Madani page, Juz, and Surah dynamically as user scrolls
    val visibleListIndex by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex.coerceIn(0, readerState.madaniPages.lastIndex.coerceAtLeast(0))
        }
    }
    val currentPageNum = readerState.madaniPages.getOrElse(visibleListIndex) { readerState.currentMadaniPage }
    val currentPageContent = readerState.loadedPages[currentPageNum] ?: quranIndex?.getPage(currentPageNum)
    val currentJuz = quranIndex?.juzForPage(currentPageNum)
        ?: currentPageContent?.ayahs?.firstOrNull()?.juzNumber
        ?: 1
    val primarySurahNumber = currentPageContent?.ayahs?.firstOrNull()?.surahNumber
        ?: quranIndex?.surahsOnPage(currentPageNum)?.firstOrNull()
        ?: 1
    val primarySurahInfo = remember(primarySurahNumber) {
        QuranSpotCheckCatalog.surahs.firstOrNull { it.number == primarySurahNumber }
    }
    val headerTitle = remember(primarySurahNumber, primarySurahInfo, currentJuz, strings.juzWord) {
        val name = primarySurahInfo?.englishName ?: "Surah $primarySurahNumber"
        "$primarySurahNumber. $name, ${strings.juzWord} $currentJuz"
    }

    // Update ViewModel page index & run 20s dwell verification timer for the visible page
    var secondsOnPage by remember(currentPageNum) { mutableIntStateOf(0) }
    val isPageVerified = currentPageNum in verifiedMadaniPages
    LaunchedEffect(visibleListIndex) {
        if (visibleListIndex != readerState.selectedPageIndex) {
            onSelectPageIndex(visibleListIndex)
        }
    }
    LaunchedEffect(currentPageNum, currentPageContent != null) {
        if (currentPageContent != null && currentPageNum !in verifiedMadaniPages) {
            while (secondsOnPage < 20) {
                delay(1_000L)
                secondsOnPage += 1
            }
            onMarkPageVerified(currentPageNum)
        }
    }

    val activeTefsirMap = tefsirState.loadedMaps[tefsirLanguage]
    val isTefsirDownloading = tefsirLanguage in tefsirState.downloadingLanguages

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.pageBackground,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.96f)
                .background(palette.pageBackground)
                .navigationBarsPadding()
        ) {
            // Top Reference Monochrome Chrome Bar
            Surface(
                color = palette.chromeBackground,
                contentColor = palette.chromeContent
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("close_quran_reader_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = strings.actionClose,
                                tint = palette.chromeContent
                            )
                        }

                        // Jump selector title: "1. Al-Fatihah, Juz 1 ▼"
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clickable { showJumpDialog = true }
                                .padding(horizontal = 6.dp)
                                .testTag("mushaf_open_jump_button"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = headerTitle,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Medium
                                ),
                                color = palette.chromeContent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Icon(
                                imageVector = Icons.Filled.ArrowDropDown,
                                contentDescription = strings.mushafJumpTitle,
                                tint = palette.chromeContent,
                                modifier = Modifier.size(20.dp)
                            )
                            if (isPageVerified) {
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.Filled.Verified,
                                    contentDescription = strings.readerVerifiedBadge,
                                    tint = palette.inkMuted,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }

                        IconButton(
                            onClick = { showJumpDialog = true },
                            modifier = Modifier.testTag("reader_header_contents_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.FormatListBulleted,
                                contentDescription = strings.readerContentsLabel,
                                tint = palette.chromeContent
                            )
                        }

                        IconButton(
                            onClick = { showDisplayMenu = true },
                            modifier = Modifier.testTag("reader_display_options_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Tune,
                                contentDescription = strings.displayOptionsTitle,
                                tint = palette.chromeContent
                            )
                        }
                    }
                    HorizontalDivider(color = palette.divider)
                }
            }

            // Main Continuous Scrolling Surface (Mushaf or Tefsir Mode)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(palette.pageBackground)
                    .pointerInput(Unit) {
                        // Two-finger pinch zoom adjusts font scale cleanly without blocking vertical scroll.
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            do {
                                val event = awaitPointerEvent()
                                val pointerCount = event.changes.count { it.pressed }
                                if (pointerCount >= 2) {
                                    val zoomChange = event.calculateZoom()
                                    if (zoomChange != 1f) {
                                        val updated = (zoomScale * zoomChange).coerceIn(0.85f, 2.0f)
                                        zoomScale = updated
                                        onSetMushafZoomScale(updated)
                                    }
                                } else if (pointerCount == 1 && isAutoScrollMode && !isAutoScrollPaused) {
                                    val moved = event.changes.any {
                                        val dx = it.position.x - it.previousPosition.x
                                        val dy = it.position.y - it.previousPosition.y
                                        (dx * dx + dy * dy) > 144f
                                    }
                                    if (moved) {
                                        lastUserDragged = true
                                        isAutoScrollPaused = true
                                    }
                                }
                            } while (event.changes.any { it.pressed })
                        }
                    }
            ) {
                when {
                    readerState.madaniPages.isNotEmpty() && (quranIndex != null || readerState.loadedPages.isNotEmpty()) -> {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("quran_continuous_list"),
                            contentPadding = PaddingValues(bottom = 24.dp)
                        ) {
                            itemsIndexed(
                                items = readerState.madaniPages,
                                key = { _, page -> page }
                            ) { index, pageNum ->
                                val pageContent = remember(pageNum, readerState.loadedPages, quranIndex) {
                                    readerState.loadedPages[pageNum] ?: quranIndex?.getPage(pageNum)
                                }
                                if (pageContent != null) {
                                    val pageJuz = remember(pageNum, quranIndex, pageContent) {
                                        quranIndex?.juzForPage(pageNum)
                                            ?: pageContent.ayahs.firstOrNull()?.juzNumber
                                            ?: 1
                                    }
                                    val prevJuz = remember(index, readerState.madaniPages, quranIndex) {
                                        if (index == 0) -1 else quranIndex?.juzForPage(readerState.madaniPages[index - 1]) ?: -1
                                    }
                                    val showJuzInBanner = index == 0 || pageJuz != prevJuz

                                    if (readerDisplayMode == ReaderDisplayMode.MUSHAF) {
                                        ContinuousMushafPageItem(
                                            content = pageContent,
                                            madaniPage = pageNum,
                                            juzNumber = pageJuz,
                                            showJuzInBanner = showJuzInBanner,
                                            palette = palette,
                                            arabicFont = arabicFont,
                                            effectiveArabicSizeSp = effectiveArabicSizeSp
                                        )
                                    } else {
                                        ContinuousTefsirPageItem(
                                            content = pageContent,
                                            madaniPage = pageNum,
                                            juzNumber = pageJuz,
                                            showJuzInBanner = showJuzInBanner,
                                            palette = palette,
                                            arabicFont = arabicFont,
                                            effectiveArabicSizeSp = effectiveArabicSizeSp,
                                            tefsirLanguage = tefsirLanguage,
                                            tefsirMap = activeTefsirMap,
                                            tefsirFontSizeSp = tefsirFontSizeSp,
                                            isTefsirDownloading = isTefsirDownloading
                                        )
                                    }
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(220.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator(
                                            color = palette.inkMuted,
                                            strokeWidth = 2.dp
                                        )
                                    }
                                }
                            }
                        }
                    }

                    readerState.isLoading -> {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CircularProgressIndicator(color = palette.inkPrimary)
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Loading ${strings.pageSingular} $currentPageNum...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.inkMuted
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
                                color = palette.inkMuted,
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

                // Subtle bottom-end status badge (dwell countdown or zoom reset chip when zoomed)
                if (zoomScale > 1.08f || zoomScale < 0.92f) {
                    Surface(
                        onClick = {
                            zoomScale = 1.0f
                            onSetMushafZoomScale(1.0f)
                        },
                        shape = CircleShape,
                        color = palette.chromeBackground.copy(alpha = 0.92f),
                        border = BorderStroke(1.dp, palette.divider),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(14.dp)
                            .heightIn(min = 48.dp)
                            .testTag("mushaf_zoom_reset_chip")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 14.dp)
                        ) {
                            Text(
                                text = "${(zoomScale * 100).roundToInt()}% • ${strings.mushafZoomReset}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.chromeContent
                            )
                        }
                    }
                } else if (!isPageVerified && currentPageContent != null && !isAutoScrollMode) {
                    Surface(
                        shape = CircleShape,
                        color = palette.chromeBackground.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, palette.divider),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(12.dp)
                    ) {
                        Text(
                            text = "${(20 - secondsOnPage).coerceAtLeast(1)}s",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.inkMuted,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                // Subtle centered Auto Scroll status pill when paused by user drag
                if (isAutoScrollMode && lastUserDragged && isAutoScrollPaused) {
                    Surface(
                        onClick = {
                            lastUserDragged = false
                            isAutoScrollPaused = false
                        },
                        shape = CircleShape,
                        color = palette.chromeBackground.copy(alpha = 0.94f),
                        border = BorderStroke(1.dp, palette.divider),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 14.dp)
                            .heightIn(min = 48.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = null,
                                tint = palette.chromeContent,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = strings.autoScrollPausedLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.chromeContent
                            )
                        }
                    }
                }
            }

            // Slim Active Audio Mini-Strip (visible only when a Surah is loaded/playing)
            if (playbackState.activeSurahNumber != null) {
                val activeSurah = playbackState.activeSurahNumber
                val sInfo = remember(activeSurah) {
                    QuranSpotCheckCatalog.surahs.firstOrNull { it.number == activeSurah }
                }
                val activeReciter = ReciterCatalog.findById(playbackState.selectedReciterId)
                val isOfflineReady = activeSurah in downloadState.downloadedSurahs(activeReciter.id)

                Surface(
                    color = palette.chromeBackground,
                    border = BorderStroke(0.5.dp, palette.divider)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable { showAudioSheet = true }
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { onPlayOrPauseSurah(activeSurah) },
                            modifier = Modifier.testTag("reader_mini_audio_toggle")
                        ) {
                            when {
                                playbackState.isBuffering -> {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = palette.chromeContent
                                    )
                                }
                                playbackState.isPlaying -> {
                                    Icon(
                                        imageVector = Icons.Filled.Pause,
                                        contentDescription = "Pause",
                                        tint = palette.chromeContent
                                    )
                                }
                                else -> {
                                    Icon(
                                        imageVector = Icons.Filled.PlayArrow,
                                        contentDescription = "Play",
                                        tint = palette.chromeContent
                                    )
                                }
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = sInfo?.let { "${it.number}. ${it.englishName}" } ?: "Surah $activeSurah",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.chromeContent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${activeReciter.shortName} • ${if (isOfflineReady || playbackState.isPlayingOfflineFile) strings.audioOfflineReady else strings.audioStreamingOnline}",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.inkMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (!isOfflineReady) {
                            IconButton(
                                onClick = {
                                    onDownloadSurahsBatch(listOf(activeSurah), "Surah $activeSurah")
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Download,
                                    contentDescription = strings.audioDownloadSurah,
                                    tint = palette.chromeContent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        } else {
                            Icon(
                                imageVector = Icons.Filled.GraphicEq,
                                contentDescription = null,
                                tint = palette.inkMuted,
                                modifier = Modifier
                                    .padding(horizontal = 12.dp)
                                    .size(18.dp)
                            )
                        }
                    }
                }
            }

            playbackState.errorMessage?.let { err ->
                Surface(color = MaterialTheme.colorScheme.errorContainer) {
                    Text(
                        text = err,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            HorizontalDivider(color = palette.divider)

            // Bottom 4-Action Reference Bar <-> Auto Scroll Control Bar
            Surface(
                color = palette.chromeBackground,
                contentColor = palette.chromeContent
            ) {
                AnimatedContent(
                    targetState = isAutoScrollMode,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "reader_bottom_bar_mode"
                ) { autoScrollActive ->
                    if (autoScrollActive) {
                        AutoScrollControlBar(
                            isPaused = isAutoScrollPaused,
                            elapsedSeconds = autoScrollElapsedSeconds,
                            speedLevel = autoScrollSpeedLevel,
                            palette = palette,
                            onTogglePause = {
                                lastUserDragged = false
                                isAutoScrollPaused = !isAutoScrollPaused
                            },
                            onScrollToTop = {
                                coroutineScope.launch { listState.animateScrollToItem(0) }
                            },
                            onDecreaseSpeed = {
                                onSetAutoScrollSpeedLevel((autoScrollSpeedLevel - 1).coerceAtLeast(1))
                            },
                            onIncreaseSpeed = {
                                onSetAutoScrollSpeedLevel((autoScrollSpeedLevel + 1).coerceAtMost(20))
                            },
                            onClose = {
                                isAutoScrollMode = false
                                isAutoScrollPaused = false
                                lastUserDragged = false
                                autoScrollElapsedSeconds = 0
                            }
                        )
                    } else {
                        ReaderBottomActionBar(
                            palette = palette,
                            onContentsClick = { showJumpDialog = true },
                            onAutoScrollClick = {
                                isAutoScrollMode = true
                                isAutoScrollPaused = false
                                lastUserDragged = false
                                autoScrollElapsedSeconds = 0
                            },
                            onAudioClick = { showAudioSheet = true },
                            onDoneClick = onFinishAndMarkComplete
                        )
                    }
                }
            }
        }
    }

    if (showJumpDialog) {
        MushafJumpDialog(
            currentMadaniPage = currentPageNum,
            quranIndex = quranIndex,
            onJumpToPage = { page ->
                val idx = readerState.madaniPages.indexOf(page)
                if (idx >= 0) {
                    coroutineScope.launch { listState.scrollToItem(idx) }
                }
                onJumpToMadaniPage(page)
            },
            onDismiss = { showJumpDialog = false }
        )
    }

    if (showDisplayMenu) {
        DisplayOptionsMenuSheet(
            readerDisplayMode = readerDisplayMode,
            tefsirLanguage = tefsirLanguage,
            tefsirState = tefsirState,
            arabicFont = arabicFont,
            arabicFontSizeSp = arabicFontSizeSp,
            tefsirFontSizeSp = tefsirFontSizeSp,
            mushafPageTint = mushafPageTint,
            onSetReaderDisplayMode = onSetReaderDisplayMode,
            onSelectTefsirLanguage = onSelectTefsirLanguage,
            onDownloadTefsirLanguage = onDownloadTefsirLanguage,
            onSelectArabicFont = onSelectArabicFont,
            onSetArabicFontSizeSp = onSetArabicFontSizeSp,
            onSetTefsirFontSizeSp = onSetTefsirFontSizeSp,
            onSetMushafPageTint = onSetMushafPageTint,
            onOpenSettings = onOpenSettings,
            onDismiss = { showDisplayMenu = false }
        )
    }

    if (showAudioSheet) {
        AudioRangeSheet(
            currentSurahOnPage = primarySurahNumber,
            playbackState = playbackState,
            onUpdateAudioRange = onUpdateAudioRange,
            onPlaySurahRange = onPlaySurahRange,
            onCycleSpeed = onCycleAudioSpeed,
            onDownloadRangeOffline = { surahs ->
                val label = if (surahs.size == 1) {
                    "Surah ${surahs.first()}"
                } else {
                    "Surahs ${surahs.first()}–${surahs.last()}"
                }
                onDownloadSurahsBatch(surahs, label)
            },
            onOpenAudioManager = onOpenAudioManager,
            onDismiss = { showAudioSheet = false }
        )
    }
}

@Composable
private fun ReaderBottomActionBar(
    palette: MushafPalette,
    onContentsClick: () -> Unit,
    onAutoScrollClick: () -> Unit,
    onAudioClick: () -> Unit,
    onDoneClick: () -> Unit
) {
    val strings = LocalAppStrings.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .padding(horizontal = 4.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        ReaderNavActionItem(
            icon = Icons.AutoMirrored.Filled.FormatListBulleted,
            label = strings.readerContentsLabel,
            tint = palette.chromeContent,
            onClick = onContentsClick,
            modifier = Modifier
                .weight(1f)
                .testTag("reader_bottom_contents")
        )
        ReaderNavActionItem(
            icon = Icons.Filled.KeyboardDoubleArrowDown,
            label = strings.autoScrollLabel,
            tint = palette.chromeContent,
            onClick = onAutoScrollClick,
            modifier = Modifier
                .weight(1f)
                .testTag("reader_bottom_auto_scroll")
        )
        ReaderNavActionItem(
            icon = Icons.Filled.PlayArrow,
            label = strings.audioTabLabel,
            tint = palette.chromeContent,
            onClick = onAudioClick,
            modifier = Modifier
                .weight(1f)
                .testTag("reader_bottom_audio")
        )
        ReaderNavActionItem(
            icon = Icons.Filled.Check,
            label = strings.readerFinishBrowse,
            tint = palette.chromeContent,
            onClick = onDoneClick,
            modifier = Modifier
                .weight(1f)
                .testTag("finish_mark_complete_button")
        )
    }
}

@Composable
private fun ReaderNavActionItem(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .heightIn(min = 52.dp)
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun AutoScrollControlBar(
    isPaused: Boolean,
    elapsedSeconds: Int,
    speedLevel: Int,
    palette: MushafPalette,
    onTogglePause: () -> Unit,
    onScrollToTop: () -> Unit,
    onDecreaseSpeed: () -> Unit,
    onIncreaseSpeed: () -> Unit,
    onClose: () -> Unit
) {
    val strings = LocalAppStrings.current
    val elapsedMinutes = (elapsedSeconds / 60)
    val elapsedLabel = if (elapsedMinutes >= 1) {
        "$elapsedMinutes ${strings.autoScrollMinShort} | $speedLevel"
    } else {
        "${elapsedSeconds}s | $speedLevel"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        IconButton(
            onClick = onTogglePause,
            modifier = Modifier.testTag("auto_scroll_pause_toggle")
        ) {
            Icon(
                imageVector = if (isPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                contentDescription = if (isPaused) "Resume Auto Scroll" else "Pause Auto Scroll",
                tint = palette.chromeContent
            )
        }

        IconButton(
            onClick = onScrollToTop,
            modifier = Modifier.testTag("auto_scroll_top_button")
        ) {
            Icon(
                imageVector = Icons.Filled.KeyboardDoubleArrowUp,
                contentDescription = "Scroll to top",
                tint = palette.chromeContent
            )
        }

        IconButton(
            onClick = onDecreaseSpeed,
            enabled = speedLevel > 1,
            modifier = Modifier.testTag("auto_scroll_slower_button")
        ) {
            Icon(
                imageVector = Icons.Filled.Remove,
                contentDescription = "Decrease scroll speed",
                tint = if (speedLevel > 1) palette.chromeContent else palette.inkMuted.copy(alpha = 0.4f)
            )
        }

        Text(
            text = elapsedLabel,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
            color = palette.chromeContent,
            maxLines = 1,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .weight(1f)
                .testTag("auto_scroll_speed_readout")
        )

        IconButton(
            onClick = onIncreaseSpeed,
            enabled = speedLevel < 20,
            modifier = Modifier.testTag("auto_scroll_faster_button")
        ) {
            Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = "Increase scroll speed",
                tint = if (speedLevel < 20) palette.chromeContent else palette.inkMuted.copy(alpha = 0.4f)
            )
        }

        IconButton(
            onClick = onClose,
            modifier = Modifier.testTag("auto_scroll_close_button")
        ) {
            Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = strings.actionClose,
                tint = palette.chromeContent
            )
        }
    }
}
