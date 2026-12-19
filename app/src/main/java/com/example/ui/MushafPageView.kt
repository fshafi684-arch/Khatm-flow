package com.example.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BundledQuranIndex
import com.example.data.BundledQuranRepository
import com.example.domain.QuranSpotCheckCatalog
import com.example.model.MushafPageTint
import com.example.model.QuranAyahItem
import com.example.model.QuranPageContent
import com.example.ui.theme.AmiriFontFamily
import kotlin.math.roundToInt

@Immutable
data class MushafPalette(
    val pageBackground: Color,
    val frameBorder: Color,
    val innerBorder: Color,
    val inkPrimary: Color,
    val inkMuted: Color,
    val markerAccent: Color,
    val bannerBackground: Color,
    val bannerText: Color
)

fun mushafPaletteForTint(tint: MushafPageTint): MushafPalette = when (tint) {
    MushafPageTint.PARCHMENT -> MushafPalette(
        pageBackground = Color(0xFFFBF6EA),
        frameBorder = Color(0xFFB8934A),
        innerBorder = Color(0xFFD9C79E),
        inkPrimary = Color(0xFF1A231E),
        inkMuted = Color(0xFF5D5748),
        markerAccent = Color(0xFF9C762C),
        bannerBackground = Color(0xFFEFE5CC),
        bannerText = Color(0xFF0E4730)
    )
    MushafPageTint.SEPIA -> MushafPalette(
        pageBackground = Color(0xFFEFE3C8),
        frameBorder = Color(0xFF9C7735),
        innerBorder = Color(0xFFCBB58C),
        inkPrimary = Color(0xFF2B2118),
        inkMuted = Color(0xFF665341),
        markerAccent = Color(0xFF8C6220),
        bannerBackground = Color(0xFFE3D1AB),
        bannerText = Color(0xFF2B2118)
    )
    MushafPageTint.NIGHT -> MushafPalette(
        pageBackground = Color(0xFF121C17),
        frameBorder = Color(0xFFD4B46A),
        innerBorder = Color(0xFF2E4739),
        inkPrimary = Color(0xFFECE6D6),
        inkMuted = Color(0xFF9EAFA3),
        markerAccent = Color(0xFFE2C379),
        bannerBackground = Color(0xFF1B2B23),
        bannerText = Color(0xFFE7CC88)
    )
}

private sealed interface MushafBlock {
    data class SurahBanner(
        val surahNumber: Int,
        val arabicName: String,
        val englishName: String,
        val showBismillah: Boolean
    ) : MushafBlock

    data class AyahRun(val ayahs: List<QuranAyahItem>) : MushafBlock
}

private fun buildMushafBlocks(ayahs: List<QuranAyahItem>): List<MushafBlock> {
    val blocks = mutableListOf<MushafBlock>()
    val currentRun = mutableListOf<QuranAyahItem>()

    fun flushRun() {
        if (currentRun.isNotEmpty()) {
            blocks.add(MushafBlock.AyahRun(currentRun.toList()))
            currentRun.clear()
        }
    }

    for (ayah in ayahs) {
        if (ayah.numberInSurah == 1) {
            flushRun()
            blocks.add(
                MushafBlock.SurahBanner(
                    surahNumber = ayah.surahNumber,
                    arabicName = ayah.surahArabicName,
                    englishName = ayah.surahEnglishName,
                    showBismillah = ayah.surahNumber != 1 && ayah.surahNumber != 9
                )
            )
        }
        currentRun.add(ayah)
    }
    flushRun()
    return blocks
}

@Composable
fun MushafPageView(
    content: QuranPageContent,
    madaniPage: Int,
    juzNumber: Int,
    tint: MushafPageTint,
    persistedZoom: Float,
    canGoPrev: Boolean,
    canGoNext: Boolean,
    onZoomCommitted: (Float) -> Unit,
    onGoPrevPage: () -> Unit,
    onGoNextPage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val palette = remember(tint) { mushafPaletteForTint(tint) }
    val blocks = remember(content.pageNumber, content.ayahs) { buildMushafBlocks(content.ayahs) }

    var scale by remember { mutableFloatStateOf(persistedZoom.coerceIn(1.0f, 2.5f)) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(persistedZoom) {
        if (kotlin.math.abs(scale - persistedZoom) > 0.05f) {
            scale = persistedZoom.coerceIn(1.0f, 2.5f)
            if (scale <= 1.02f) {
                offsetX = 0f
                offsetY = 0f
            }
        }
    }

    LaunchedEffect(madaniPage) {
        offsetX = 0f
        offsetY = 0f
    }

    val animatedScale by animateFloatAsState(targetValue = scale, label = "mushaf_zoom_scale")
    val scrollState = rememberScrollState()
    LaunchedEffect(madaniPage) { scrollState.scrollTo(0) }

    val primarySurahName = content.ayahs.firstOrNull()?.surahArabicName.orEmpty()
    val primarySurahEnglish = content.ayahs.firstOrNull()?.surahEnglishName.orEmpty()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.pageBackground)
            .pointerInput(madaniPage, scale) {
                detectTapGestures(
                    onDoubleTap = {
                        val next = if (scale > 1.2f) 1.0f else 1.5f
                        scale = next
                        if (next <= 1.02f) {
                            offsetX = 0f
                            offsetY = 0f
                        }
                        onZoomCommitted(next)
                    }
                )
            }
            .pointerInput(madaniPage) {
                detectTransformGestures { _, pan, zoom, _ ->
                    if (zoom != 1f || scale > 1.02f) {
                        val updatedScale = (scale * zoom).coerceIn(1.0f, 2.5f)
                        scale = updatedScale
                        if (updatedScale > 1.02f) {
                            val maxX = size.width * (updatedScale - 1f) * 0.5f
                            val maxY = size.height * (updatedScale - 1f) * 0.35f
                            offsetX = (offsetX + pan.x).coerceIn(-maxX, maxX)
                            offsetY = (offsetY + pan.y).coerceIn(-maxY, maxY)
                        } else {
                            offsetX = 0f
                            offsetY = 0f
                        }
                        onZoomCommitted(updatedScale)
                    }
                }
            }
            .pointerInput(madaniPage, scale, canGoPrev, canGoNext) {
                if (scale <= 1.02f) {
                    var totalDrag = 0f
                    detectHorizontalDragGestures(
                        onDragStart = { totalDrag = 0f },
                        onDragEnd = {
                            val threshold = 110f
                            if (totalDrag > threshold && canGoNext) {
                                // RTL Mushaf turn: swipe right -> next page
                                onGoNextPage()
                            } else if (totalDrag < -threshold && canGoPrev) {
                                // RTL Mushaf turn: swipe left -> previous page
                                onGoPrevPage()
                            }
                            totalDrag = 0f
                        },
                        onHorizontalDrag = { _, dragAmount -> totalDrag += dragAmount }
                    )
                }
            }
    ) {
        // Framed Authentic Mushaf Page
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 8.dp)
                .graphicsLayer {
                    scaleX = animatedScale
                    scaleY = animatedScale
                    translationX = offsetX
                    translationY = offsetY
                }
        ) {
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("mushaf_page_frame"),
                shape = RoundedCornerShape(10.dp),
                color = palette.pageBackground,
                border = BorderStroke(1.5.dp, palette.frameBorder)
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(4.dp),
                    shape = RoundedCornerShape(7.dp),
                    color = palette.pageBackground,
                    border = BorderStroke(0.75.dp, palette.innerBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        // Top Mushaf Running Header
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${strings.juzWord} $juzNumber",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.inkMuted
                            )
                            Text(
                                text = if (primarySurahName.isNotBlank()) primarySurahName else primarySurahEnglish,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = AmiriFontFamily,
                                    fontSize = 16.sp
                                ),
                                color = palette.markerAccent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "$madaniPage / 604",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.inkMuted
                            )
                        }

                        HorizontalDivider(
                            modifier = Modifier.padding(top = 6.dp, bottom = 10.dp),
                            color = palette.frameBorder.copy(alpha = 0.55f)
                        )

                        // Scrollable Mushaf Script Area
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .verticalScroll(scrollState)
                                .padding(bottom = 52.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            blocks.forEach { block ->
                                when (block) {
                                    is MushafBlock.SurahBanner -> {
                                        SurahHeaderBanner(block = block, palette = palette)
                                    }
                                    is MushafBlock.AyahRun -> {
                                        val isFatihaCenter = block.ayahs.all { it.surahNumber == 1 }
                                        MushafContinuousText(
                                            ayahs = block.ayahs,
                                            palette = palette,
                                            centered = isFatihaCenter
                                        )
                                    }
                                }
                            }
                        }

                        // Ornate Bottom Page Number Medallion
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            HorizontalDivider(
                                modifier = Modifier.weight(1f),
                                color = palette.innerBorder
                            )
                            Surface(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                shape = CircleShape,
                                color = palette.bannerBackground,
                                border = BorderStroke(1.dp, palette.frameBorder.copy(alpha = 0.7f))
                            ) {
                                Text(
                                    text = BundledQuranRepository.toArabicIndicDigits(madaniPage),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = AmiriFontFamily,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = palette.bannerText
                                )
                            }
                            HorizontalDivider(
                                modifier = Modifier.weight(1f),
                                color = palette.innerBorder
                            )
                        }
                    }
                }
            }
        }

        // Compact Floating Zoom Pill
        Surface(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 18.dp, bottom = 14.dp),
            shape = CircleShape,
            color = palette.bannerBackground.copy(alpha = 0.96f),
            border = BorderStroke(1.dp, palette.frameBorder.copy(alpha = 0.65f)),
            shadowElevation = 2.dp
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 2.dp)
            ) {
                IconButton(
                    onClick = {
                        val next = (scale - 0.15f).coerceIn(1.0f, 2.5f)
                        scale = next
                        if (next <= 1.02f) {
                            offsetX = 0f
                            offsetY = 0f
                        }
                        onZoomCommitted(next)
                    },
                    enabled = scale > 1.01f,
                    modifier = Modifier.testTag("mushaf_zoom_out_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Remove,
                        contentDescription = "Zoom out",
                        tint = if (scale > 1.01f) palette.bannerText else palette.inkMuted.copy(alpha = 0.4f),
                        modifier = Modifier.size(18.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(CircleShape)
                        .pointerInput(scale) {
                            detectTapGestures {
                                scale = 1.0f
                                offsetX = 0f
                                offsetY = 0f
                                onZoomCommitted(1.0f)
                            }
                        }
                        .padding(horizontal = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${(scale * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.bannerText,
                        modifier = Modifier.testTag("mushaf_zoom_label")
                    )
                }

                IconButton(
                    onClick = {
                        val next = (scale + 0.15f).coerceIn(1.0f, 2.5f)
                        scale = next
                        onZoomCommitted(next)
                    },
                    enabled = scale < 2.49f,
                    modifier = Modifier.testTag("mushaf_zoom_in_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = "Zoom in",
                        tint = if (scale < 2.49f) palette.bannerText else palette.inkMuted.copy(alpha = 0.4f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Subtle hint at bottom-start when at default zoom
        if (scale <= 1.02f) {
            Text(
                text = strings.mushafSwipeHint,
                style = MaterialTheme.typography.labelSmall,
                color = palette.inkMuted.copy(alpha = 0.78f),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 20.dp, bottom = 24.dp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SurahHeaderBanner(
    block: MushafBlock.SurahBanner,
    palette: MushafPalette
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            color = palette.bannerBackground,
            border = BorderStroke(1.25.dp, palette.frameBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = palette.pageBackground,
                    border = BorderStroke(1.dp, palette.frameBorder.copy(alpha = 0.7f))
                ) {
                    Text(
                        text = block.surahNumber.toString(),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.bannerText
                    )
                }

                Text(
                    text = block.arabicName,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = AmiriFontFamily,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = palette.bannerText,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = block.englishName,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (block.showBismillah) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Text(
                    text = BundledQuranRepository.BISMILLAH_DISPLAY,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = AmiriFontFamily,
                        fontSize = 22.sp,
                        lineHeight = 38.sp
                    ),
                    color = palette.inkPrimary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun MushafContinuousText(
    ayahs: List<QuranAyahItem>,
    palette: MushafPalette,
    centered: Boolean
) {
    val annotated = remember(ayahs, palette.inkPrimary, palette.markerAccent) {
        buildAnnotatedString {
            ayahs.forEachIndexed { idx, ayah ->
                val text = BundledQuranRepository.stripLeadingBismillahForMushaf(
                    surahNumber = ayah.surahNumber,
                    numberInSurah = ayah.numberInSurah,
                    rawArabicText = ayah.arabicText
                )
                withStyle(SpanStyle(color = palette.inkPrimary)) {
                    append(text)
                }
                val marker = " ﴿${BundledQuranRepository.toArabicIndicDigits(ayah.numberInSurah)}﴾"
                withStyle(
                    SpanStyle(
                        color = palette.markerAccent,
                        fontSize = 18.sp
                    )
                ) {
                    append(marker)
                }
                if (idx < ayahs.lastIndex) {
                    append("  ")
                }
            }
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Text(
            text = annotated,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            style = MaterialTheme.typography.headlineSmall.copy(
                fontFamily = AmiriFontFamily,
                fontSize = 23.sp,
                lineHeight = 46.sp
            ),
            textAlign = if (centered) TextAlign.Center else TextAlign.Justify
        )
    }
}

@Composable
fun MushafJumpDialog(
    currentMadaniPage: Int,
    quranIndex: BundledQuranIndex?,
    onJumpToPage: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var pageInput by remember { mutableStateOf(currentMadaniPage.toString()) }
    var surahSearch by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.mushafJumpTitle) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TabRow(selectedTabIndex = selectedTab) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text(strings.mushafJumpPageTab, maxLines = 1) }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text(strings.mushafJumpSurahTab, maxLines = 1) }
                    )
                    Tab(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        text = { Text(strings.mushafJumpJuzTab, maxLines = 1) }
                    )
                }

                when (selectedTab) {
                    0 -> {
                        val parsed = pageInput.toIntOrNull()
                        val valid = parsed != null && parsed in 1..604
                        OutlinedTextField(
                            value = pageInput,
                            onValueChange = { pageInput = it.filter(Char::isDigit).take(3) },
                            label = { Text("${strings.pageSingular} (1 – 604)") },
                            singleLine = true,
                            isError = pageInput.isNotEmpty() && !valid,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number,
                                imeAction = ImeAction.Go
                            ),
                            keyboardActions = KeyboardActions(
                                onGo = {
                                    if (valid && parsed != null) {
                                        onJumpToPage(parsed)
                                        onDismiss()
                                    }
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("mushaf_jump_page_input")
                        )
                        Button(
                            onClick = {
                                if (parsed != null) {
                                    onJumpToPage(parsed.coerceIn(1, 604))
                                    onDismiss()
                                }
                            },
                            enabled = valid,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("mushaf_jump_confirm_button"),
                            contentPadding = PaddingValues(vertical = 12.dp)
                        ) {
                            Text(strings.mushafJumpButton)
                        }
                    }

                    1 -> {
                        OutlinedTextField(
                            value = surahSearch,
                            onValueChange = { surahSearch = it },
                            placeholder = { Text(strings.audioSearchSurahHint) },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        val query = surahSearch.trim().lowercase()
                        val filtered = remember(query) {
                            QuranSpotCheckCatalog.surahs.filter { info ->
                                query.isEmpty() ||
                                    info.englishName.lowercase().contains(query) ||
                                    info.arabicName.contains(query) ||
                                    info.number.toString() == query
                            }
                        }
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(260.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            items(filtered, key = { it.number }) { surah ->
                                val startPage = quranIndex?.startPageForSurah(surah.number) ?: surah.startPage
                                Surface(
                                    onClick = {
                                        onJumpToPage(startPage)
                                        onDismiss()
                                    },
                                    shape = MaterialTheme.shapes.small,
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${surah.number}. ${surah.englishName}",
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                                            )
                                            Text(
                                                text = "${strings.pageSingular} $startPage",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = surah.arabicName,
                                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = AmiriFontFamily),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    2 -> {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(260.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items((1..30).toList(), key = { it }) { juz ->
                                val startPage = quranIndex?.startPageForJuz(juz) ?: ((juz - 1) * 20 + 2).coerceAtLeast(1)
                                Surface(
                                    onClick = {
                                        onJumpToPage(startPage)
                                        onDismiss()
                                    },
                                    shape = MaterialTheme.shapes.small,
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${strings.juzWord} $juz",
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                                        )
                                        Text(
                                            text = "${strings.pageSingular} $startPage",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.actionClose)
            }
        }
    )
}
