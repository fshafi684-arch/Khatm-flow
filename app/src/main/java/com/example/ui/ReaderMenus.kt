package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.TefsirStoreState
import com.example.domain.QuranSpotCheckCatalog
import com.example.model.ArabicFontOption
import com.example.model.MushafPageTint
import com.example.model.ReaderDisplayMode
import com.example.model.TefsirLanguage
import com.example.ui.theme.arabicFontFamilyFor
import kotlin.math.roundToInt

/**
 * Clean monochrome Display & Tefsir options menu inspired by the user's reference layout.
 * Controls Mushaf vs Tefsir mode, Tefsir language (with offline download trigger),
 * bundled Arabic font selection, font size sliders, and neutral page surface tint.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DisplayOptionsMenuSheet(
    readerDisplayMode: ReaderDisplayMode,
    tefsirLanguage: TefsirLanguage,
    tefsirState: TefsirStoreState,
    arabicFont: ArabicFontOption,
    arabicFontSizeSp: Float,
    tefsirFontSizeSp: Float,
    mushafPageTint: MushafPageTint,
    onSetReaderDisplayMode: (ReaderDisplayMode) -> Unit,
    onSelectTefsirLanguage: (TefsirLanguage) -> Unit,
    onDownloadTefsirLanguage: (TefsirLanguage) -> Unit,
    onSelectArabicFont: (ArabicFontOption) -> Unit,
    onSetArabicFontSizeSp: (Float) -> Unit,
    onSetTefsirFontSizeSp: (Float) -> Unit,
    onSetMushafPageTint: (MushafPageTint) -> Unit,
    onOpenSettings: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val neutralBg = MaterialTheme.colorScheme.surface
    val neutralInk = MaterialTheme.colorScheme.onSurface
    val neutralMuted = MaterialTheme.colorScheme.onSurfaceVariant
    val neutralDivider = MaterialTheme.colorScheme.outlineVariant

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = neutralBg,
        contentColor = neutralInk
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.displayOptionsTitle,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = neutralInk
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("display_menu_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = strings.actionClose,
                        tint = neutralInk
                    )
                }
            }

            // View Mode (Mushaf / Tefsir)
            Text(
                text = strings.displayViewSection,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = neutralInk
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MonochromeRadioOption(
                    label = strings.readerModeMushaf,
                    selected = readerDisplayMode == ReaderDisplayMode.MUSHAF,
                    onClick = { onSetReaderDisplayMode(ReaderDisplayMode.MUSHAF) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("display_menu_mode_mushaf")
                )
                MonochromeRadioOption(
                    label = strings.readerModeTefsir,
                    selected = readerDisplayMode == ReaderDisplayMode.AYAH_CARDS,
                    onClick = { onSetReaderDisplayMode(ReaderDisplayMode.AYAH_CARDS) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("display_menu_mode_tefsir")
                )
            }

            HorizontalDivider(color = neutralDivider)

            // Tefsir Language selector with offline download support
            Text(
                text = strings.tefsirLanguageTitle,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = neutralInk
            )
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                TefsirLanguage.entries.forEach { lang ->
                    val selected = tefsirLanguage == lang
                    val isDownloaded = lang.isBundledOffline || lang in tefsirState.downloadedLanguages
                    val isDownloading = lang in tefsirState.downloadingLanguages

                    Surface(
                        onClick = { onSelectTefsirLanguage(lang) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("display_tefsir_lang_${lang.code}"),
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) neutralInk.copy(alpha = 0.08f) else Color.Transparent,
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) neutralInk else neutralDivider
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = if (selected) {
                                        Icons.Filled.RadioButtonChecked
                                    } else {
                                        Icons.Filled.RadioButtonUnchecked
                                    },
                                    contentDescription = null,
                                    tint = if (selected) neutralInk else neutralMuted,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = lang.displayName,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                        ),
                                        color = neutralInk,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = lang.attribution,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = neutralMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            when {
                                isDownloading -> {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp,
                                            color = neutralInk
                                        )
                                        Text(
                                            text = strings.tefsirDownloading,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = neutralMuted
                                        )
                                    }
                                }
                                isDownloaded -> {
                                    Surface(
                                        shape = CircleShape,
                                        color = neutralInk.copy(alpha = 0.08f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Check,
                                                contentDescription = null,
                                                tint = neutralInk,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Text(
                                                text = strings.tefsirSavedOffline,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = neutralInk
                                            )
                                        }
                                    }
                                }
                                else -> {
                                    OutlinedButton(
                                        onClick = { onDownloadTefsirLanguage(lang) },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        border = BorderStroke(1.dp, neutralInk.copy(alpha = 0.5f)),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("download_tefsir_${lang.code}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Download,
                                            contentDescription = strings.tefsirDownloadOffline,
                                            tint = neutralInk,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = strings.tefsirDownloadOffline,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = neutralInk
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = neutralDivider)

            // Arabic Font Selection
            Text(
                text = strings.arabicFontLabel,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = neutralInk
            )
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ArabicFontOption.entries.forEach { fontOption ->
                    val selected = arabicFont == fontOption
                    Surface(
                        onClick = { onSelectArabicFont(fontOption) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("display_font_${fontOption.name.lowercase()}"),
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) neutralInk.copy(alpha = 0.08f) else Color.Transparent,
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) neutralInk else neutralDivider
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = if (selected) {
                                        Icons.Filled.CheckCircle
                                    } else {
                                        Icons.Filled.RadioButtonUnchecked
                                    },
                                    contentDescription = null,
                                    tint = if (selected) neutralInk else neutralMuted,
                                    modifier = Modifier.size(19.dp)
                                )
                                Text(
                                    text = fontOption.displayName,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                    ),
                                    color = neutralInk
                                )
                            }
                            Text(
                                text = fontOption.sampleText,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = arabicFontFamilyFor(fontOption),
                                    fontSize = 20.sp
                                ),
                                color = neutralInk
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = neutralDivider)

            // Font Size Sliders
            Text(
                text = strings.displayFontSection,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = neutralInk
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.arabicFontSizeLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = neutralInk
                    )
                    Text(
                        text = "${arabicFontSizeSp.roundToInt()}",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = neutralMuted
                    )
                }
                Slider(
                    value = arabicFontSizeSp.coerceIn(18f, 36f),
                    onValueChange = onSetArabicFontSizeSp,
                    valueRange = 18f..36f,
                    colors = SliderDefaults.colors(
                        thumbColor = neutralInk,
                        activeTrackColor = neutralInk,
                        inactiveTrackColor = neutralDivider
                    ),
                    modifier = Modifier.testTag("display_arabic_size_slider")
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.tefsirFontSizeLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = neutralInk
                    )
                    Text(
                        text = "${tefsirFontSizeSp.roundToInt()}",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = neutralMuted
                    )
                }
                Slider(
                    value = tefsirFontSizeSp.coerceIn(12f, 22f),
                    onValueChange = onSetTefsirFontSizeSp,
                    valueRange = 12f..22f,
                    colors = SliderDefaults.colors(
                        thumbColor = neutralInk,
                        activeTrackColor = neutralInk,
                        inactiveTrackColor = neutralDivider
                    ),
                    modifier = Modifier.testTag("display_tefsir_size_slider")
                )
            }

            HorizontalDivider(color = neutralDivider)

            // Monochrome Surface Tint
            Text(
                text = strings.audioReaderDefaultTint,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = neutralInk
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
                    val selected = mushafPageTint == tint
                    Surface(
                        onClick = { onSetMushafPageTint(tint) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("display_tint_${tint.name.lowercase()}"),
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) neutralInk else Color.Transparent,
                        border = BorderStroke(1.dp, if (selected) neutralInk else neutralDivider)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) neutralBg else neutralInk
                            )
                        }
                    }
                }
            }

            if (onOpenSettings != null) {
                HorizontalDivider(color = neutralDivider)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable {
                            onDismiss()
                            onOpenSettings()
                        }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Settings,
                        contentDescription = null,
                        tint = neutralInk,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = strings.settingsTitle,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = neutralInk
                    )
                }
            }
        }
    }
}

@Composable
private fun MonochromeRadioOption(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val neutralInk = MaterialTheme.colorScheme.onSurface
    val neutralMuted = MaterialTheme.colorScheme.onSurfaceVariant
    val neutralDivider = MaterialTheme.colorScheme.outlineVariant

    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp),
        shape = RoundedCornerShape(10.dp),
        color = if (selected) neutralInk.copy(alpha = 0.08f) else Color.Transparent,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) neutralInk else neutralDivider
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = if (selected) {
                    Icons.Filled.RadioButtonChecked
                } else {
                    Icons.Filled.RadioButtonUnchecked
                },
                contentDescription = null,
                tint = if (selected) neutralInk else neutralMuted,
                modifier = Modifier.size(19.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                ),
                color = neutralInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Clean monochrome Audio range bottom sheet mirroring the user's reference screenshot:
 * Start Range Surah, End Range Surah, Qari picker row, Repeat selection, Repeat Surah,
 * Playback Speed, Offline Download Range button, and full-width Play button.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AudioRangeSheet(
    currentSurahOnPage: Int,
    playbackState: AudioPlaybackUiState,
    onUpdateAudioRange: (startSurah: Int, endSurah: Int, repeatSelectionCount: Int, repeatSurahCount: Int) -> Unit,
    onPlaySurahRange: (startSurah: Int, endSurah: Int, repeatSelectionCount: Int, repeatSurahCount: Int) -> Unit,
    onCycleSpeed: () -> Unit,
    onDownloadRangeOffline: (List<Int>) -> Unit,
    onOpenAudioManager: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val neutralBg = MaterialTheme.colorScheme.surface
    val neutralInk = MaterialTheme.colorScheme.onSurface
    val neutralMuted = MaterialTheme.colorScheme.onSurfaceVariant
    val neutralDivider = MaterialTheme.colorScheme.outlineVariant

    var startSurah by remember {
        mutableIntStateOf(
            if (playbackState.activeSurahNumber != null) playbackState.rangeStartSurah else currentSurahOnPage.coerceIn(1, 114)
        )
    }
    var endSurah by remember {
        mutableIntStateOf(
            if (playbackState.activeSurahNumber != null) {
                playbackState.rangeEndSurah.coerceAtLeast(startSurah)
            } else {
                currentSurahOnPage.coerceIn(1, 114)
            }
        )
    }
    var repeatSelection by remember { mutableIntStateOf(playbackState.repeatSelectionCount) }
    var repeatSurah by remember { mutableIntStateOf(playbackState.repeatSurahCount) }

    var showStartMenu by remember { mutableStateOf(false) }
    var showEndMenu by remember { mutableStateOf(false) }
    var showRepeatSelMenu by remember { mutableStateOf(false) }
    var showRepeatSurahMenu by remember { mutableStateOf(false) }

    val startInfo = remember(startSurah) {
        QuranSpotCheckCatalog.surahs.firstOrNull { it.number == startSurah }
    }
    val endInfo = remember(endSurah) {
        QuranSpotCheckCatalog.surahs.firstOrNull { it.number == endSurah }
    }
    val activeReciter = playbackState.activeReciter

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = neutralBg,
        contentColor = neutralInk
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = strings.audioSheetTitle,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                color = neutralInk,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(bottom = 8.dp)
            )

            // Start Range row
            Box {
                AudioSheetOptionRow(
                    icon = Icons.Filled.SkipPrevious,
                    label = strings.audioStartRangeLabel,
                    value = startInfo?.let { "${it.number}. ${it.englishName}" } ?: "Surah $startSurah",
                    trailingIcon = Icons.Filled.ArrowDropDown,
                    onClick = { showStartMenu = true },
                    modifier = Modifier.testTag("audio_range_start_row")
                )
                DropdownMenu(
                    expanded = showStartMenu,
                    onDismissRequest = { showStartMenu = false },
                    modifier = Modifier.height(320.dp)
                ) {
                    QuranSpotCheckCatalog.surahs.forEach { surah ->
                        DropdownMenuItem(
                            text = { Text("${surah.number}. ${surah.englishName}") },
                            onClick = {
                                startSurah = surah.number
                                if (endSurah < startSurah) endSurah = startSurah
                                onUpdateAudioRange(startSurah, endSurah, repeatSelection, repeatSurah)
                                showStartMenu = false
                            }
                        )
                    }
                }
            }

            // End Range row
            Box {
                AudioSheetOptionRow(
                    icon = Icons.Filled.SkipNext,
                    label = strings.audioEndRangeLabel,
                    value = endInfo?.let { "${it.number}. ${it.englishName}" } ?: "Surah $endSurah",
                    trailingIcon = Icons.Filled.ArrowDropDown,
                    onClick = { showEndMenu = true },
                    modifier = Modifier.testTag("audio_range_end_row")
                )
                DropdownMenu(
                    expanded = showEndMenu,
                    onDismissRequest = { showEndMenu = false },
                    modifier = Modifier.height(320.dp)
                ) {
                    QuranSpotCheckCatalog.surahs.filter { it.number >= startSurah }.forEach { surah ->
                        DropdownMenuItem(
                            text = { Text("${surah.number}. ${surah.englishName}") },
                            onClick = {
                                endSurah = surah.number
                                onUpdateAudioRange(startSurah, endSurah, repeatSelection, repeatSurah)
                                showEndMenu = false
                            }
                        )
                    }
                }
            }

            // Qari picker row -> opens AudioManagerSheet with Noreen Mohammad Siddiq & offline downloads
            AudioSheetOptionRow(
                icon = Icons.Filled.Groups,
                label = strings.audioQariLabel,
                value = activeReciter.shortName,
                trailingIcon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                onClick = {
                    onDismiss()
                    onOpenAudioManager()
                },
                modifier = Modifier.testTag("audio_range_qari_row")
            )

            // Repeat selection row
            Box {
                val repLabel = if (repeatSelection == 0) {
                    strings.audioLoopLabel
                } else {
                    "$repeatSelection ${strings.audioTimesSuffix}"
                }
                AudioSheetOptionRow(
                    icon = Icons.Filled.Repeat,
                    label = strings.audioRepeatSelectionLabel,
                    value = repLabel,
                    trailingIcon = Icons.Filled.ArrowDropDown,
                    onClick = { showRepeatSelMenu = true },
                    modifier = Modifier.testTag("audio_range_repeat_selection_row")
                )
                DropdownMenu(
                    expanded = showRepeatSelMenu,
                    onDismissRequest = { showRepeatSelMenu = false }
                ) {
                    listOf(1, 2, 3, 5, 0).forEach { count ->
                        val text = if (count == 0) strings.audioLoopLabel else "$count ${strings.audioTimesSuffix}"
                        DropdownMenuItem(
                            text = { Text(text) },
                            onClick = {
                                repeatSelection = count
                                onUpdateAudioRange(startSurah, endSurah, repeatSelection, repeatSurah)
                                showRepeatSelMenu = false
                            }
                        )
                    }
                }
            }

            // Repeat Surah row
            Box {
                AudioSheetOptionRow(
                    icon = Icons.Filled.RepeatOne,
                    label = strings.audioRepeatSurahLabel,
                    value = "$repeatSurah ${strings.audioTimesSuffix}",
                    trailingIcon = Icons.Filled.ArrowDropDown,
                    onClick = { showRepeatSurahMenu = true },
                    modifier = Modifier.testTag("audio_range_repeat_surah_row")
                )
                DropdownMenu(
                    expanded = showRepeatSurahMenu,
                    onDismissRequest = { showRepeatSurahMenu = false }
                ) {
                    listOf(1, 2, 3, 5).forEach { count ->
                        DropdownMenuItem(
                            text = { Text("$count ${strings.audioTimesSuffix}") },
                            onClick = {
                                repeatSurah = count
                                onUpdateAudioRange(startSurah, endSurah, repeatSelection, repeatSurah)
                                showRepeatSurahMenu = false
                            }
                        )
                    }
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 8.dp),
                color = neutralDivider
            )

            // Secondary row: Speed + Offline Download Range shortcut
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onCycleSpeed,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("audio_range_speed_button"),
                    border = BorderStroke(1.dp, neutralDivider)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Speed,
                        contentDescription = strings.audioSpeedLabel,
                        tint = neutralInk,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${formatAudioSpeed(playbackState.playbackSpeed)}×",
                        color = neutralInk,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                OutlinedButton(
                    onClick = {
                        val rangeList = (startSurah..endSurah).toList()
                        onDownloadRangeOffline(rangeList)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("audio_range_download_button"),
                    border = BorderStroke(1.dp, neutralDivider)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Download,
                        contentDescription = null,
                        tint = neutralInk,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = strings.audioDownloadRangeButton,
                        color = neutralInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Primary Play button (monochrome high-contrast)
            Button(
                onClick = {
                    onPlaySurahRange(startSurah, endSurah, repeatSelection, repeatSurah)
                    onDismiss()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("audio_range_play_button"),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = neutralInk,
                    contentColor = neutralBg
                )
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = strings.audioPlayButton,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                )
            }

            // Helpful subtle link to open full offline manager
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable {
                        onDismiss()
                        onOpenAudioManager()
                    },
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.audioManageRecitersShort,
                    style = MaterialTheme.typography.labelMedium,
                    color = neutralMuted
                )
            }
        }
    }
}

@Composable
private fun AudioSheetOptionRow(
    icon: ImageVector,
    label: String,
    value: String,
    trailingIcon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val neutralInk = MaterialTheme.colorScheme.onSurface
    val neutralMuted = MaterialTheme.colorScheme.onSurfaceVariant

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = neutralMuted,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = neutralInk
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = neutralMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Icon(
                imageVector = trailingIcon,
                contentDescription = null,
                tint = neutralMuted,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

internal fun formatAudioSpeed(speed: Float): String = when {
    kotlin.math.abs(speed - 0.75f) < 0.01f -> "0.75"
    kotlin.math.abs(speed - 1.25f) < 0.01f -> "1.25"
    kotlin.math.abs(speed - 1.5f) < 0.01f -> "1.5"
    else -> "1"
}
