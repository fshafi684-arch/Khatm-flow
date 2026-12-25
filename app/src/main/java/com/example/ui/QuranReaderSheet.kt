package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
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
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.KeyboardDoubleArrowDown
import androidx.compose.material.icons.filled.KeyboardDoubleArrowUp
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Replay10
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
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.runtime.mutableLongStateOf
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
import com.example.data.MushafDownloadProgress
import com.example.data.MushafPageRepository
import com.example.data.TefsirStoreState
import com.example.domain.QuranSpotCheckCatalog
import com.example.model.ArabicFontOption
import com.example.model.MushafPageTint
import com.example.model.MushafType
import com.example.model.ReaderDisplayMode
import com.example.model.ReaderViewUnit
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
    mushafType: MushafType = MushafType.UNICODE_TEXT,
    readerViewUnit: ReaderViewUnit = ReaderViewUnit.PAGE,
    showArabicText: Boolean = true,
    showTranslationText: Boolean = false,
    showTafsirText: Boolean = false,
    tajweedEnabled: Boolean = false,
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
    mushafPageRepository: MushafPageRepository? = null,
    mushafCachedCounts: Map<String, Int> = emptyMap(),
    mushafDownloadProgress: MushafDownloadProgress? = null,
    onSetReaderDisplayMode: (ReaderDisplayMode) -> Unit,
    onSetMushafType: (MushafType) -> Unit = {},
    onDownloadJuzMushaf: (MushafType, Int) -> Unit = { _, _ -> },
    onDownloadAllMushaf: (MushafType) -> Unit = {},
    onCancelMushafDownload: () -> Unit = {},
    onClearMushafCache: (MushafType) -> Unit = {},
    onSetReaderViewUnit: (ReaderViewUnit) -> Unit = {},
    onToggleArabicText: (Boolean) -> Unit = {},
    onToggleTranslationText: (Boolean) -> Unit = {},
    onToggleTafsirText: (Boolean) -> Unit = {},
    onToggleTajweed: (Boolean) -> Unit = {},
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
    onSeekAudioTo: (Long) -> Unit,
    onSkipAudioBy: (Long) -> Unit,
    onStopAudio: () -> Unit,
    onUpdateAudioRange: (Int, Int, Int, Int) -> Unit,
    onPlaySurahRange: (Int, Int, Int, Int) -> Unit,
    onCycleAudioSpeed: () -> Unit,
    onDownloadSurahsBatch: (List<Int>, String) -> Unit,
    onOpenAudioManager: () -> Unit,
    onOpenSettings: (() -> Unit)? = null,
    bookmarkedMadaniPages: Set<Int> = emptySet(),
    onToggleBookmarkCurrentPage: (madaniPage: Int, surahNumber: Int) -> Unit = { _, _ -> },
    onPageViewed: (Int) -> Unit = {},
    onRetry: () -> Unit,
    onFinishAndMarkComplete: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val palette = remember(mushafPageTint) { mushafPaletteForTint(mushafPageTint) }
    val coroutineScope = rememberCoroutineScope()
    val view = LocalView.current

    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = readerState.selectedPageIndex.coerceIn(0, readerState.madaniPages.lastIndex.coerceAtLeast(0))
    )

    var showJumpDialog by remember { mutableStateOf(false) }
    var showDisplayMenu by remember { mutableStateOf(false) }
    var showSelectMushafSheet by remember { mutableStateOf(false) }
    var showTajweedRulesSheet by remember { mutableStateOf(false) }
    var showAudioSheet by remember { mutableStateOf(false) }
    val isDarkReader = mushafPageTint == MushafPageTint.NIGHT
    val showAyahCardLayout = showTranslationText || showTafsirText || !showArabicText || readerDisplayMode == ReaderDisplayMode.AYAH_CARDS && (showTranslationText || showTafsirText)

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
    val currentHizb = quranIndex?.hizbForPage(currentPageNum) ?: (((currentJuz - 1) * 2) + 1)
    val headerTitle = remember(primarySurahNumber, primarySurahInfo, currentJuz, currentHizb, readerViewUnit, strings.juzWord, strings.drawerViewUnitHizb) {
        val name = primarySurahInfo?.englishName ?: "Surah $primarySurahNumber"
        when (readerViewUnit) {
            ReaderViewUnit.HIZB -> "$primarySurahNumber. $name, ${strings.drawerViewUnitHizb} $currentHizb"
            ReaderViewUnit.PAGE -> "$primarySurahNumber. $name, p.$currentPageNum"
            else -> "$primarySurahNumber. $name, ${strings.juzWord} $currentJuz"
        }
    }

    // Update ViewModel page index & run 20s dwell verification timer for the visible page
    var secondsOnPage by remember(currentPageNum) { mutableIntStateOf(0) }
    val isPageVerified = currentPageNum in verifiedMadaniPages
    LaunchedEffect(visibleListIndex) {
        if (visibleListIndex != readerState.selectedPageIndex) {
            onSelectPageIndex(visibleListIndex)
        }
    }
    LaunchedEffect(currentPageNum) {
        onPageViewed(currentPageNum)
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

    BackHandler(
        enabled = !showDisplayMenu &&
            !showJumpDialog &&
            !showSelectMushafSheet &&
            !showTajweedRulesSheet &&
            !showAudioSheet,
        onBack = onDismiss
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.chromeBackground)
            .pointerInput(Unit) { detectTapGestures { } }
            .safeDrawingPadding()
            .testTag("quran_reader_full_page")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.pageBackground)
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

                        val isBookmarkedHere = currentPageNum in bookmarkedMadaniPages
                        IconButton(
                            onClick = { onToggleBookmarkCurrentPage(currentPageNum, primarySurahNumber) },
                            modifier = Modifier.testTag("reader_bookmark_page_button")
                        ) {
                            Icon(
                                imageVector = if (isBookmarkedHere) Icons.Filled.Bookmark else Icons.Filled.BookmarkAdd,
                                contentDescription = "Bookmark page $currentPageNum",
                                tint = if (isBookmarkedHere) Color(0xFF00A878) else palette.chromeContent
                            )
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

            val useScannedMushaf = mushafType.isScannedEdition && !showAyahCardLayout && mushafPageRepository != null

            // Main Continuous Scrolling Surface (Real Scanned Mushaf, Unicode Mushaf, or Tefsir Mode)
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

                                    val pageHizb = remember(pageNum, quranIndex, pageJuz) {
                                        quranIndex?.hizbForPage(pageNum) ?: (((pageJuz - 1) * 2) + 1)
                                    }
                                    if (useScannedMushaf && mushafPageRepository != null) {
                                        RealMushafPageItem(
                                            edition = mushafType,
                                            madaniPage = pageNum,
                                            juzNumber = pageJuz,
                                            showJuzInBanner = showJuzInBanner,
                                            pageTint = mushafPageTint,
                                            palette = palette,
                                            repository = mushafPageRepository,
                                            onSwitchToUnicode = { onSetMushafType(MushafType.UNICODE_TEXT) }
                                        )
                                    } else if (!showAyahCardLayout) {
                                        ContinuousMushafPageItem(
                                            content = pageContent,
                                            madaniPage = pageNum,
                                            juzNumber = pageJuz,
                                            hizbNumber = pageHizb,
                                            viewUnit = readerViewUnit,
                                            showJuzInBanner = showJuzInBanner,
                                            palette = palette,
                                            mushafType = mushafType,
                                            tajweedEnabled = tajweedEnabled,
                                            isDark = isDarkReader,
                                            arabicFont = arabicFont,
                                            effectiveArabicSizeSp = effectiveArabicSizeSp
                                        )
                                    } else {
                                        ContinuousTefsirPageItem(
                                            content = pageContent,
                                            madaniPage = pageNum,
                                            juzNumber = pageJuz,
                                            hizbNumber = pageHizb,
                                            viewUnit = readerViewUnit,
                                            showJuzInBanner = showJuzInBanner,
                                            palette = palette,
                                            mushafType = mushafType,
                                            showArabicText = showArabicText,
                                            showTranslationText = showTranslationText,
                                            showTafsirText = showTafsirText,
                                            tajweedEnabled = tajweedEnabled,
                                            isDark = isDarkReader,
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

                        // Slim right-edge vertical pill scroll progress indicator matching Screenshot 1
                        val scrollFraction by remember {
                            derivedStateOf {
                                val layoutInfo = listState.layoutInfo
                                val total = layoutInfo.totalItemsCount
                                if (total <= 1) return@derivedStateOf 0f
                                val visibleItem = layoutInfo.visibleItemsInfo.firstOrNull()
                                val partial = if (visibleItem != null && visibleItem.size > 0) {
                                    (-visibleItem.offset).toFloat() / visibleItem.size.toFloat()
                                } else 0f
                                ((visibleItem?.index ?: 0) + partial).div((total - 1).coerceAtLeast(1)).coerceIn(0f, 1f)
                            }
                        }
                        if (readerState.madaniPages.size > 1 || listState.canScrollForward || listState.canScrollBackward) {
                            BoxWithConstraints(
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .fillMaxHeight()
                                    .padding(vertical = 12.dp, horizontal = 4.dp)
                                    .width(6.dp)
                                    .testTag("reader_scroll_indicator")
                            ) {
                                val thumbHeight = 52.dp
                                val trackTravel = (maxHeight - thumbHeight).coerceAtLeast(0.dp)
                                Box(
                                    modifier = Modifier
                                        .padding(top = trackTravel * scrollFraction)
                                        .width(5.dp)
                                        .height(thumbHeight)
                                        .background(
                                            color = palette.inkMuted.copy(alpha = 0.55f),
                                            shape = CircleShape
                                        )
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

            // Two-row Monochrome Audio Scrub Bar (visible when a Surah is loaded/playing)
            AnimatedVisibility(
                visible = playbackState.activeSurahNumber != null,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                val activeSurah = playbackState.activeSurahNumber
                if (activeSurah != null) {
                    val activeReciter = ReciterCatalog.findById(playbackState.selectedReciterId)
                    val isOfflineReady = downloadState.isOfflineAvailable(activeReciter.id, activeSurah)
                    ReaderAudioScrubBar(
                        activeSurah = activeSurah,
                        reciterShortName = activeReciter.shortName,
                        isOfflineReady = isOfflineReady || playbackState.isPlayingOfflineFile,
                        playbackState = playbackState,
                        palette = palette,
                        onOpenAudioSheet = { showAudioSheet = true },
                        onPlayOrPause = { onPlayOrPauseSurah(activeSurah) },
                        onSeekTo = onSeekAudioTo,
                        onSkipBy = onSkipAudioBy,
                        onDownloadSurah = {
                            onDownloadSurahsBatch(listOf(activeSurah), "Surah $activeSurah")
                        },
                        onStopAndClose = onStopAudio
                    )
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

        // Right-side Reader Display Options Drawer overlaying the live Mushaf page
        ReaderDisplayDrawer(
            visible = showDisplayMenu,
            readerViewUnit = readerViewUnit,
            showArabicText = showArabicText,
            showTranslationText = showTranslationText,
            showTafsirText = showTafsirText,
            tajweedEnabled = tajweedEnabled,
            mushafType = mushafType,
            mushafCachedCounts = mushafCachedCounts,
            tefsirLanguage = tefsirLanguage,
            tefsirState = tefsirState,
            arabicFont = arabicFont,
            arabicFontSizeSp = arabicFontSizeSp,
            tefsirFontSizeSp = tefsirFontSizeSp,
            mushafPageTint = mushafPageTint,
            onSetReaderViewUnit = { unit ->
                onSetReaderViewUnit(unit)
                val targetMode = if (showTranslationText || showTafsirText) ReaderDisplayMode.AYAH_CARDS else ReaderDisplayMode.MUSHAF
                onSetReaderDisplayMode(targetMode)
            },
            onToggleArabicText = onToggleArabicText,
            onToggleTranslationText = onToggleTranslationText,
            onToggleTafsirText = onToggleTafsirText,
            onToggleTajweed = onToggleTajweed,
            onSelectTefsirLanguage = onSelectTefsirLanguage,
            onDownloadTefsirLanguage = onDownloadTefsirLanguage,
            onOpenSelectMushaf = { showSelectMushafSheet = true },
            onOpenTajweedRules = { showTajweedRulesSheet = true },
            onSelectArabicFont = onSelectArabicFont,
            onSetArabicFontSizeSp = onSetArabicFontSizeSp,
            onSetTefsirFontSizeSp = onSetTefsirFontSizeSp,
            onSetMushafPageTint = onSetMushafPageTint,
            onOpenSettings = onOpenSettings,
            onDismiss = { showDisplayMenu = false }
        )
    }

    if (showJumpDialog) {
        MushafJumpDialog(
            currentMadaniPage = currentPageNum,
            quranIndex = quranIndex,
            initialViewUnit = readerViewUnit,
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

    if (showSelectMushafSheet) {
        SelectMushafSheet(
            currentMushafType = mushafType,
            isDark = isDarkReader,
            cachedCounts = mushafCachedCounts,
            downloadProgress = mushafDownloadProgress,
            onDownloadAll = onDownloadAllMushaf,
            onClearCache = onClearMushafCache,
            onSave = { selected ->
                onSetMushafType(selected)
            },
            onDismiss = { showSelectMushafSheet = false }
        )
    }

    if (showTajweedRulesSheet) {
        TajweedRulesSheet(
            isDark = isDarkReader,
            onDismiss = { showTajweedRulesSheet = false }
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

@Composable
private fun ReaderAudioScrubBar(
    activeSurah: Int,
    reciterShortName: String,
    isOfflineReady: Boolean,
    playbackState: AudioPlaybackUiState,
    palette: MushafPalette,
    onOpenAudioSheet: () -> Unit,
    onPlayOrPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSkipBy: (Long) -> Unit,
    onDownloadSurah: () -> Unit,
    onStopAndClose: () -> Unit
) {
    val strings = LocalAppStrings.current
    val surahInfo = remember(activeSurah) {
        QuranSpotCheckCatalog.surahs.firstOrNull { it.number == activeSurah }
    }
    val surahTitle = remember(activeSurah, surahInfo) {
        val name = surahInfo?.englishName ?: "Surah $activeSurah"
        "$activeSurah. $name"
    }
    val sourceLabel = if (isOfflineReady) strings.audioOfflineReady else strings.audioStreamingOnline

    val durationMs = playbackState.durationMs
    val hasDuration = durationMs > 0L

    var isDragging by remember(activeSurah) { mutableStateOf(false) }
    var dragPositionMs by remember(activeSurah) { mutableLongStateOf(0L) }

    val displayPositionMs = if (isDragging) {
        clampSeekPositionMs(dragPositionMs, durationMs)
    } else {
        clampSeekPositionMs(playbackState.positionMs, durationMs)
    }

    val sliderValue = if (hasDuration) {
        displayPositionMs.toFloat().coerceIn(0f, durationMs.toFloat())
    } else {
        0f
    }

    Surface(
        color = palette.chromeBackground,
        border = BorderStroke(0.5.dp, palette.divider),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("reader_mini_audio_bar")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp)
        ) {
            // Row 1: Play/Pause, Surah • Qari (Offline/Online), optional Download, Close
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onPlayOrPause,
                    modifier = Modifier.testTag("reader_mini_audio_toggle")
                ) {
                    if (playbackState.isBuffering) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = palette.chromeContent
                        )
                    } else {
                        Icon(
                            imageVector = if (playbackState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (playbackState.isPlaying) strings.audioPauseLabel else strings.audioPlayButton,
                            tint = palette.chromeContent,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clickable(onClick = onOpenAudioSheet)
                        .padding(horizontal = 4.dp, vertical = 4.dp)
                        .testTag("reader_mini_audio_info"),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = surahTitle,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.chromeContent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$reciterShortName • $sourceLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (!isOfflineReady) {
                    IconButton(
                        onClick = onDownloadSurah,
                        modifier = Modifier.testTag("reader_mini_audio_download")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Download,
                            contentDescription = strings.audioDownloadSurah,
                            tint = palette.chromeContent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                IconButton(
                    onClick = onStopAndClose,
                    modifier = Modifier.testTag("reader_mini_audio_close")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = strings.audioStopClose,
                        tint = palette.chromeContent,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Row 2: Rewind 10s, elapsed timestamp, draggable slider, total duration, Forward 10s
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { onSkipBy(-10_000L) },
                    enabled = hasDuration,
                    modifier = Modifier.testTag("reader_mini_audio_rewind")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Replay10,
                        contentDescription = strings.audioRewind10s,
                        tint = if (hasDuration) palette.chromeContent else palette.inkMuted.copy(alpha = 0.4f),
                        modifier = Modifier.size(20.dp)
                    )
                }

                Text(
                    text = formatAudioTimeMs(displayPositionMs),
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.inkMuted,
                    maxLines = 1,
                    modifier = Modifier
                        .padding(end = 4.dp)
                        .testTag("reader_mini_audio_elapsed")
                )

                Slider(
                    value = sliderValue,
                    onValueChange = { raw ->
                        if (hasDuration) {
                            isDragging = true
                            dragPositionMs = clampSeekPositionMs(raw.toLong(), durationMs)
                        }
                    },
                    onValueChangeFinished = {
                        if (hasDuration) {
                            val target = clampSeekPositionMs(dragPositionMs, durationMs)
                            isDragging = false
                            onSeekTo(target)
                        } else {
                            isDragging = false
                        }
                    },
                    valueRange = if (hasDuration) 0f..durationMs.toFloat() else 0f..1f,
                    enabled = hasDuration,
                    colors = SliderDefaults.colors(
                        thumbColor = palette.chromeContent,
                        activeTrackColor = palette.chromeContent,
                        inactiveTrackColor = palette.divider,
                        disabledThumbColor = palette.inkMuted.copy(alpha = 0.4f),
                        disabledActiveTrackColor = palette.inkMuted.copy(alpha = 0.3f),
                        disabledInactiveTrackColor = palette.divider.copy(alpha = 0.6f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("reader_mini_audio_slider")
                )

                Text(
                    text = if (hasDuration) formatAudioTimeMs(durationMs) else "--:--",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.inkMuted,
                    maxLines = 1,
                    modifier = Modifier
                        .padding(start = 4.dp)
                        .testTag("reader_mini_audio_duration")
                )

                IconButton(
                    onClick = { onSkipBy(10_000L) },
                    enabled = hasDuration,
                    modifier = Modifier.testTag("reader_mini_audio_forward")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Forward10,
                        contentDescription = strings.audioForward10s,
                        tint = if (hasDuration) palette.chromeContent else palette.inkMuted.copy(alpha = 0.4f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

internal fun clampSeekPositionMs(targetMs: Long, durationMs: Long): Long {
    if (durationMs <= 0L) return 0L
    return targetMs.coerceIn(0L, durationMs)
}

internal fun formatAudioTimeMs(ms: Long): String {
    val totalSeconds = (ms.coerceAtLeast(0L)) / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        "%d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%d:%02d".format(minutes, seconds)
    }
}

