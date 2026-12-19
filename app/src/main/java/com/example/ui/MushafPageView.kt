package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BundledQuranIndex
import com.example.data.BundledQuranRepository
import com.example.data.TefsirRepository
import com.example.domain.QuranSpotCheckCatalog
import com.example.model.ArabicFontOption
import com.example.model.MushafPageTint
import com.example.model.QuranAyahItem
import com.example.model.QuranPageContent
import com.example.model.TefsirLanguage
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.arabicFontFamilyFor

/**
 * Strictly monochrome surface palette for Mushaf & Tefsir reading modes.
 * Per user request, reference screenshots are used for layout only — no Tajweed or green colors.
 */
@Immutable
data class MushafPalette(
    val pageBackground: Color,
    val bannerBackground: Color,
    val bannerText: Color,
    val inkPrimary: Color,
    val inkMuted: Color,
    val divider: Color,
    val verseBadgeBackground: Color,
    val verseBadgeText: Color,
    val chromeBackground: Color,
    val chromeContent: Color
)

fun mushafPaletteForTint(tint: MushafPageTint): MushafPalette = when (tint) {
    MushafPageTint.PARCHMENT -> MushafPalette(
        pageBackground = Color(0xFFFAFAFA),
        bannerBackground = Color(0xFFEAEAEA),
        bannerText = Color(0xFF1F1F1F),
        inkPrimary = Color(0xFF141414),
        inkMuted = Color(0xFF5A5A5A),
        divider = Color(0xFFDCDCDC),
        verseBadgeBackground = Color(0xFFE4E4E4),
        verseBadgeText = Color(0xFF1C1C1C),
        chromeBackground = Color(0xFFF2F2F2),
        chromeContent = Color(0xFF181818)
    )
    MushafPageTint.SEPIA -> MushafPalette(
        pageBackground = Color(0xFFF3F0E8),
        bannerBackground = Color(0xFFE2DDD2),
        bannerText = Color(0xFF23201C),
        inkPrimary = Color(0xFF1E1B17),
        inkMuted = Color(0xFF5E584F),
        divider = Color(0xFFD4CFC4),
        verseBadgeBackground = Color(0xFFDDD8CD),
        verseBadgeText = Color(0xFF23201C),
        chromeBackground = Color(0xFFE8E3D9),
        chromeContent = Color(0xFF1F1C18)
    )
    MushafPageTint.NIGHT -> MushafPalette(
        pageBackground = Color(0xFF121212),
        bannerBackground = Color(0xFF232323),
        bannerText = Color(0xFFE6E6E6),
        inkPrimary = Color(0xFFEDEDED),
        inkMuted = Color(0xFFA0A0A0),
        divider = Color(0xFF2C2C2C),
        verseBadgeBackground = Color(0xFF2A2A2A),
        verseBadgeText = Color(0xFFE8E8E8),
        chromeBackground = Color(0xFF1C1C1C),
        chromeContent = Color(0xFFEDEDED)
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

/**
 * Slim full-width monochrome page divider banner matching the reference screenshot:
 * Shows "Juz X : Page Y" when starting a page with a Juz indicator, otherwise "Page Y".
 */
@Composable
fun MushafPageDividerBanner(
    madaniPage: Int,
    juzNumber: Int,
    showJuzPrefix: Boolean,
    palette: MushafPalette,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val label = if (showJuzPrefix) {
        "${strings.juzWord} $juzNumber : ${strings.pageSingular} $madaniPage"
    } else {
        "${strings.pageSingular} $madaniPage"
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(palette.bannerBackground)
            .padding(vertical = 6.dp, horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.2.sp
            ),
            color = palette.bannerText,
            maxLines = 1
        )
    }
}

/**
 * Continuous monochrome Mushaf page item rendered inside the vertical LazyColumn.
 * Uses pure monochrome ink, centered Surah number circle + title/subtitle + Bismillah,
 * and inline circular verse number badges.
 */
@Composable
fun ContinuousMushafPageItem(
    content: QuranPageContent,
    madaniPage: Int,
    juzNumber: Int,
    showJuzInBanner: Boolean,
    palette: MushafPalette,
    arabicFont: ArabicFontOption,
    effectiveArabicSizeSp: Float,
    modifier: Modifier = Modifier
) {
    val blocks = remember(content.pageNumber, content.ayahs) { buildMushafBlocks(content.ayahs) }
    val fontFamily = remember(arabicFont) { arabicFontFamilyFor(arabicFont) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(palette.pageBackground)
    ) {
        MushafPageDividerBanner(
            madaniPage = madaniPage,
            juzNumber = juzNumber,
            showJuzPrefix = showJuzInBanner,
            palette = palette
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            blocks.forEach { block ->
                when (block) {
                    is MushafBlock.SurahBanner -> {
                        MonochromeSurahHeader(
                            block = block,
                            palette = palette,
                            fontFamily = fontFamily,
                            effectiveArabicSizeSp = effectiveArabicSizeSp
                        )
                    }
                    is MushafBlock.AyahRun -> {
                        val isFatihaCenter = block.ayahs.all { it.surahNumber == 1 }
                        MonochromeContinuousAyahText(
                            ayahs = block.ayahs,
                            palette = palette,
                            fontFamily = fontFamily,
                            fontSizeSp = effectiveArabicSizeSp,
                            centered = isFatihaCenter
                        )
                    }
                }
            }
        }
    }
}

/**
 * Continuous monochrome Tefsir (Translation) page item rendered inside the vertical LazyColumn.
 * Displays the same slim page divider banner + Surah header + clean per-ayah cards with
 * Arabic script above and the selected TefsirLanguage (English / Amharic / Oromo / Arabic Muyassar) below.
 */
@Composable
fun ContinuousTefsirPageItem(
    content: QuranPageContent,
    madaniPage: Int,
    juzNumber: Int,
    showJuzInBanner: Boolean,
    palette: MushafPalette,
    arabicFont: ArabicFontOption,
    effectiveArabicSizeSp: Float,
    tefsirLanguage: TefsirLanguage,
    tefsirMap: Map<String, String>?,
    tefsirFontSizeSp: Float,
    isTefsirDownloading: Boolean,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val fontFamily = remember(arabicFont) { arabicFontFamilyFor(arabicFont) }
    val tefsirIsRtl = tefsirLanguage == TefsirLanguage.ARABIC_MUYASSAR

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(palette.pageBackground)
    ) {
        MushafPageDividerBanner(
            madaniPage = madaniPage,
            juzNumber = juzNumber,
            showJuzPrefix = showJuzInBanner,
            palette = palette
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            content.ayahs.forEach { ayah ->
                if (ayah.numberInSurah == 1) {
                    MonochromeSurahHeader(
                        block = MushafBlock.SurahBanner(
                            surahNumber = ayah.surahNumber,
                            arabicName = ayah.surahArabicName,
                            englishName = ayah.surahEnglishName,
                            showBismillah = ayah.surahNumber != 1 && ayah.surahNumber != 9
                        ),
                        palette = palette,
                        fontFamily = fontFamily,
                        effectiveArabicSizeSp = effectiveArabicSizeSp
                    )
                }

                val tefsirText = when (tefsirLanguage) {
                    TefsirLanguage.ENGLISH -> ayah.englishText
                    else -> tefsirMap?.get(TefsirRepository.key(ayah.surahNumber, ayah.numberInSurah))
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = palette.verseBadgeBackground
                        ) {
                            Text(
                                text = "${ayah.surahNumber}:${ayah.numberInSurah}",
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.verseBadgeText
                            )
                        }
                        Text(
                            text = ayah.surahEnglishName,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.inkMuted
                        )
                    }

                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Text(
                            text = ayah.arabicText,
                            modifier = Modifier.fillMaxWidth(),
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = fontFamily,
                                fontSize = effectiveArabicSizeSp.sp,
                                lineHeight = (effectiveArabicSizeSp * 1.9f).sp
                            ),
                            color = palette.inkPrimary,
                            textAlign = TextAlign.Start
                        )
                    }

                    when {
                        !tefsirText.isNullOrBlank() -> {
                            CompositionLocalProvider(
                                LocalLayoutDirection provides if (tefsirIsRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
                            ) {
                                Text(
                                    text = tefsirText,
                                    modifier = Modifier.fillMaxWidth(),
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = if (tefsirIsRtl) fontFamily else MaterialTheme.typography.bodyMedium.fontFamily,
                                        fontSize = tefsirFontSizeSp.sp,
                                        lineHeight = (tefsirFontSizeSp * 1.55f).sp
                                    ),
                                    color = palette.inkMuted,
                                    textAlign = TextAlign.Start
                                )
                            }
                        }
                        isTefsirDownloading -> {
                            Text(
                                text = strings.tefsirDownloading,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.inkMuted
                            )
                        }
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(top = 6.dp),
                        color = palette.divider
                    )
                }
            }
        }
    }
}

@Composable
private fun MonochromeSurahHeader(
    block: MushafBlock.SurahBanner,
    palette: MushafPalette,
    fontFamily: androidx.compose.ui.text.font.FontFamily,
    effectiveArabicSizeSp: Float
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Centered monochrome Surah number circle
        Surface(
            modifier = Modifier.size(28.dp),
            shape = CircleShape,
            color = palette.verseBadgeBackground
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = block.surahNumber.toString(),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.verseBadgeText
                )
            }
        }

        // Surah English Name
        Text(
            text = block.englishName,
            style = MaterialTheme.typography.headlineSmall.copy(
                fontWeight = FontWeight.Medium,
                fontSize = 24.sp
            ),
            color = palette.inkPrimary,
            textAlign = TextAlign.Center
        )

        if (block.arabicName.isNotBlank()) {
            Text(
                text = block.arabicName,
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = fontFamily),
                color = palette.inkMuted,
                textAlign = TextAlign.Center
            )
        }

        if (block.showBismillah) {
            Spacer(modifier = Modifier.height(4.dp))
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Text(
                    text = BundledQuranRepository.BISMILLAH_DISPLAY,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = fontFamily,
                        fontSize = (effectiveArabicSizeSp * 1.1f).coerceIn(22f, 40f).sp,
                        lineHeight = (effectiveArabicSizeSp * 2.0f).sp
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
private fun MonochromeContinuousAyahText(
    ayahs: List<QuranAyahItem>,
    palette: MushafPalette,
    fontFamily: androidx.compose.ui.text.font.FontFamily,
    fontSizeSp: Float,
    centered: Boolean
) {
    val badgeSizeSp = (fontSizeSp * 0.92f).coerceIn(18f, 32f)
    val badgeLabelSp = (fontSizeSp * 0.44f).coerceIn(10f, 15f)

    val (annotated, inlineContent) = remember(ayahs, badgeSizeSp, badgeLabelSp, palette) {
        val inlineMap = mutableMapOf<String, InlineTextContent>()
        val text = buildAnnotatedString {
            ayahs.forEachIndexed { idx, ayah ->
                val cleanText = BundledQuranRepository.stripLeadingBismillahForMushaf(
                    surahNumber = ayah.surahNumber,
                    numberInSurah = ayah.numberInSurah,
                    rawArabicText = ayah.arabicText
                )
                append(cleanText)
                append(" ")
                val tagId = "v_${ayah.surahNumber}_${ayah.numberInSurah}"
                appendInlineContent(tagId, alternateText = " (${ayah.numberInSurah}) ")
                inlineMap[tagId] = InlineTextContent(
                    placeholder = Placeholder(
                        width = (badgeSizeSp * 1.05f).sp,
                        height = badgeSizeSp.sp,
                        placeholderVerticalAlign = PlaceholderVerticalAlign.Center
                    )
                ) {
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 1.dp)
                            .background(palette.verseBadgeBackground, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = ayah.numberInSurah.toString(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = badgeLabelSp.sp,
                                fontWeight = FontWeight.Medium,
                                lineHeight = badgeLabelSp.sp
                            ),
                            color = palette.verseBadgeText,
                            maxLines = 1
                        )
                    }
                }
                if (idx < ayahs.lastIndex) {
                    append(" ")
                }
            }
        }
        text to inlineMap
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Text(
            text = annotated,
            inlineContent = inlineContent,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
            style = MaterialTheme.typography.headlineSmall.copy(
                fontFamily = fontFamily,
                fontSize = fontSizeSp.sp,
                lineHeight = (fontSizeSp * 2.0f).sp,
                color = palette.inkPrimary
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
                                            color = MaterialTheme.colorScheme.onSurface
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
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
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
