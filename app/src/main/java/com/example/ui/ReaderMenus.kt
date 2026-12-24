package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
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
 * Right-side overlay Reader Display Drawer matching the user's reference screenshot:
 * - Slides over the live Mushaf surface with a translucent scrim so font, Tajweed,
 *   Mushaf edition, and content layer changes preview immediately behind the drawer.
 * - Omits fundraising cards and unbacked Word-by-Word toggles so every control works offline.
 */
@Composable
fun ReaderDisplayDrawer(
    visible: Boolean,
    readerViewUnit: com.example.model.ReaderViewUnit,
    showArabicText: Boolean,
    showTranslationText: Boolean,
    showTafsirText: Boolean,
    tajweedEnabled: Boolean,
    mushafType: com.example.model.MushafType,
    mushafCachedCounts: Map<String, Int> = emptyMap(),
    tefsirLanguage: TefsirLanguage,
    tefsirState: TefsirStoreState,
    arabicFont: ArabicFontOption,
    arabicFontSizeSp: Float,
    tefsirFontSizeSp: Float,
    mushafPageTint: MushafPageTint,
    onSetReaderViewUnit: (com.example.model.ReaderViewUnit) -> Unit,
    onToggleArabicText: (Boolean) -> Unit,
    onToggleTranslationText: (Boolean) -> Unit,
    onToggleTafsirText: (Boolean) -> Unit,
    onToggleTajweed: (Boolean) -> Unit,
    onSelectTefsirLanguage: (TefsirLanguage) -> Unit,
    onDownloadTefsirLanguage: (TefsirLanguage) -> Unit,
    onOpenSelectMushaf: () -> Unit,
    onOpenTajweedRules: () -> Unit,
    onSelectArabicFont: (ArabicFontOption) -> Unit,
    onSetArabicFontSizeSp: (Float) -> Unit,
    onSetTefsirFontSizeSp: (Float) -> Unit,
    onSetMushafPageTint: (MushafPageTint) -> Unit,
    onOpenSettings: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val accentGreen = Color(0xFF2E7D4F)
    val neutralBg = MaterialTheme.colorScheme.surface
    val neutralInk = MaterialTheme.colorScheme.onSurface
    val neutralMuted = MaterialTheme.colorScheme.onSurfaceVariant
    val neutralDivider = MaterialTheme.colorScheme.outlineVariant

    var showTafsirPicker by remember { mutableStateOf(false) }
    var showFontPicker by remember { mutableStateOf(false) }

    val activeTextLayerCount =
        (if (showArabicText) 1 else 0) +
            (if (showTranslationText) 1 else 0) +
            (if (showTafsirText) 1 else 0)
    val effectiveTajweed = tajweedEnabled || mushafType.enablesTajweedByDefault

    androidx.compose.animation.AnimatedVisibility(
        visible = visible,
        enter = androidx.compose.animation.fadeIn(),
        exit = androidx.compose.animation.fadeOut()
    ) {
        androidx.activity.compose.BackHandler(enabled = visible, onBack = onDismiss)

        Box(modifier = Modifier.fillMaxSize()) {
            // Scrim over live Mushaf page
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.36f))
                    .clickable(onClick = onDismiss)
                    .testTag("display_drawer_scrim")
            )

            // Right-side drawer panel
            Surface(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxWidth(0.84f)
                    .widthIn(max = 360.dp)
                    .fillMaxHeight()
                    .testTag("reader_display_drawer"),
                color = neutralBg,
                contentColor = neutralInk,
                shadowElevation = 12.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .navigationBarsPadding()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Drawer header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.displayOptionsTitle,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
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

                    // === VIEW SECTION ===
                    Text(
                        text = strings.displayViewSection,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = neutralMuted
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            DrawerRadioItem(
                                label = strings.drawerViewUnitSurah,
                                selected = readerViewUnit == com.example.model.ReaderViewUnit.SURAH,
                                accentColor = accentGreen,
                                onClick = { onSetReaderViewUnit(com.example.model.ReaderViewUnit.SURAH) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("drawer_view_surah")
                            )
                            DrawerRadioItem(
                                label = strings.mushafJumpPageTab,
                                selected = readerViewUnit == com.example.model.ReaderViewUnit.PAGE,
                                accentColor = accentGreen,
                                onClick = { onSetReaderViewUnit(com.example.model.ReaderViewUnit.PAGE) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("drawer_view_page")
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth()) {
                            DrawerRadioItem(
                                label = strings.mushafJumpJuzTab,
                                selected = readerViewUnit == com.example.model.ReaderViewUnit.JUZ,
                                accentColor = accentGreen,
                                onClick = { onSetReaderViewUnit(com.example.model.ReaderViewUnit.JUZ) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("drawer_view_juz")
                            )
                            DrawerRadioItem(
                                label = strings.drawerViewUnitHizb,
                                selected = readerViewUnit == com.example.model.ReaderViewUnit.HIZB,
                                accentColor = accentGreen,
                                onClick = { onSetReaderViewUnit(com.example.model.ReaderViewUnit.HIZB) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("drawer_view_hizb")
                            )
                        }
                    }

                    HorizontalDivider(color = neutralDivider)

                    // === CONTENT SECTION ===
                    Text(
                        text = strings.drawerContentSection,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = neutralMuted
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            DrawerCheckboxItem(
                                label = strings.drawerArabicLabel,
                                checked = showArabicText,
                                enabled = !showArabicText || activeTextLayerCount > 1,
                                accentColor = accentGreen,
                                onCheckedChange = onToggleArabicText,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("drawer_content_arabic")
                            )
                            DrawerCheckboxItem(
                                label = strings.drawerTafsirLabel,
                                checked = showTafsirText,
                                enabled = !showTafsirText || activeTextLayerCount > 1,
                                accentColor = accentGreen,
                                onCheckedChange = onToggleTafsirText,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("drawer_content_tafsir")
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth()) {
                            DrawerCheckboxItem(
                                label = strings.drawerTranslationLabel,
                                checked = showTranslationText,
                                enabled = !showTranslationText || activeTextLayerCount > 1,
                                accentColor = accentGreen,
                                onCheckedChange = onToggleTranslationText,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("drawer_content_translation")
                            )
                            DrawerCheckboxItem(
                                label = strings.drawerTajweedLabel,
                                checked = effectiveTajweed,
                                enabled = true,
                                accentColor = accentGreen,
                                onCheckedChange = onToggleTajweed,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("drawer_content_tajweed")
                            )
                        }
                    }

                    // Translations row
                    DrawerActionRow(
                        title = strings.drawerTranslationsTitle,
                        subtitle = if (showTranslationText) "1 Selected • Saheeh International" else "Off • Saheeh International",
                        onClick = {
                            onToggleTranslationText(!showTranslationText || activeTextLayerCount == 1)
                        },
                        modifier = Modifier.testTag("drawer_row_translations")
                    )

                    // Tafsir expandable row
                    DrawerActionRow(
                        title = strings.drawerTafsirLabel,
                        subtitle = tefsirLanguage.displayName,
                        trailingIcon = Icons.Filled.ArrowDropDown,
                        onClick = { showTafsirPicker = !showTafsirPicker },
                        modifier = Modifier.testTag("drawer_row_tafsir")
                    )
                    androidx.compose.animation.AnimatedVisibility(visible = showTafsirPicker) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 6.dp, bottom = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            TefsirLanguage.entries.forEach { lang ->
                                val selected = tefsirLanguage == lang
                                val isDownloaded = lang.isBundledOffline || lang in tefsirState.downloadedLanguages
                                val isDownloading = lang in tefsirState.downloadingLanguages

                                Surface(
                                    onClick = {
                                        onSelectTefsirLanguage(lang)
                                        if (!showTafsirText) onToggleTafsirText(true)
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) accentGreen.copy(alpha = 0.08f) else Color.Transparent,
                                    border = BorderStroke(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) accentGreen else neutralDivider
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("display_tefsir_lang_${lang.code}")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = lang.displayName,
                                                style = MaterialTheme.typography.bodySmall.copy(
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
                                        when {
                                            isDownloading -> {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(16.dp),
                                                    strokeWidth = 2.dp,
                                                    color = accentGreen
                                                )
                                            }
                                            isDownloaded -> {
                                                Icon(
                                                    imageVector = Icons.Filled.Check,
                                                    contentDescription = strings.tefsirSavedOffline,
                                                    tint = accentGreen,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                            else -> {
                                                OutlinedButton(
                                                    onClick = { onDownloadTefsirLanguage(lang) },
                                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                                    modifier = Modifier
                                                        .heightIn(min = 48.dp)
                                                        .testTag("download_tefsir_${lang.code}")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Download,
                                                        contentDescription = strings.tefsirDownloadOffline,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Mushaf Type row -> Opens SelectMushafSheet
                    val mushafSubtitle = if (mushafType.isScannedEdition) {
                        val cached = mushafCachedCounts[mushafType.code] ?: 0
                        "${mushafType.displayName} • $cached/${mushafType.totalPages} offline"
                    } else {
                        "${mushafType.displayName} • Offline"
                    }
                    DrawerActionRow(
                        title = strings.mushafTypeLabel,
                        subtitle = mushafSubtitle,
                        trailingIcon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        onClick = onOpenSelectMushaf,
                        modifier = Modifier.testTag("drawer_row_mushaf_type")
                    )

                    // Tajweed Rules row -> Opens TajweedRulesSheet
                    DrawerActionRow(
                        title = strings.tajweedRulesTitle,
                        subtitle = strings.tajweedRulesSubtitle,
                        trailingIcon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        onClick = onOpenTajweedRules,
                        modifier = Modifier.testTag("drawer_row_tajweed_rules")
                    )

                    HorizontalDivider(color = neutralDivider)

                    // === FONT SECTION ===
                    Text(
                        text = strings.displayFontSection,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = neutralMuted
                    )

                    DrawerActionRow(
                        title = strings.arabicFontLabel,
                        subtitle = "${arabicFont.displayName} • ${arabicFont.styleTag} (${ArabicFontOption.entries.size} fonts)",
                        trailingIcon = Icons.Filled.ArrowDropDown,
                        onClick = { showFontPicker = !showFontPicker },
                        modifier = Modifier.testTag("drawer_row_arabic_font")
                    )
                    androidx.compose.animation.AnimatedVisibility(visible = showFontPicker) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 4.dp, bottom = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ArabicFontOption.entries.forEach { fontOption ->
                                val selected = arabicFont == fontOption
                                Surface(
                                    onClick = { onSelectArabicFont(fontOption) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 56.dp)
                                        .testTag("display_font_${fontOption.name.lowercase()}"),
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) accentGreen.copy(alpha = 0.08f) else Color.Transparent,
                                    border = BorderStroke(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) accentGreen else neutralDivider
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
                                                style = MaterialTheme.typography.bodySmall.copy(
                                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                                ),
                                                color = neutralInk,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = fontOption.styleTag,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (selected) accentGreen else neutralMuted,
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
                                            color = neutralInk,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Arabic Font Size Slider
                    Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                        Text(
                            text = strings.arabicFontSizeLabel,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = neutralInk
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Slider(
                                value = arabicFontSizeSp.coerceIn(18f, 36f),
                                onValueChange = onSetArabicFontSizeSp,
                                valueRange = 18f..36f,
                                colors = SliderDefaults.colors(
                                    thumbColor = accentGreen,
                                    activeTrackColor = accentGreen,
                                    inactiveTrackColor = neutralDivider
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("display_arabic_size_slider")
                            )
                            Text(
                                text = "${arabicFontSizeSp.roundToInt()}",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = neutralMuted,
                                modifier = Modifier.width(26.dp)
                            )
                        }
                    }

                    // Translation / Tafsir Font Size Slider
                    Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                        Text(
                            text = strings.translationFontSizeLabel,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = neutralInk
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Slider(
                                value = tefsirFontSizeSp.coerceIn(12f, 22f),
                                onValueChange = onSetTefsirFontSizeSp,
                                valueRange = 12f..22f,
                                colors = SliderDefaults.colors(
                                    thumbColor = accentGreen,
                                    activeTrackColor = accentGreen,
                                    inactiveTrackColor = neutralDivider
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("display_tefsir_size_slider")
                            )
                            Text(
                                text = "${tefsirFontSizeSp.roundToInt()}",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = neutralMuted,
                                modifier = Modifier.width(26.dp)
                            )
                        }
                    }

                    HorizontalDivider(color = neutralDivider)

                    // Compact Page Surface Tint selector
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
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) neutralBg else neutralInk
                                    )
                                }
                            }
                        }
                    }

                    // Settings row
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
                                .padding(horizontal = 4.dp, vertical = 6.dp)
                                .testTag("drawer_open_settings_row"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Settings,
                                contentDescription = null,
                                tint = accentGreen,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = strings.settingsTitle,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = accentGreen
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
    }
}

@Composable
private fun DrawerRadioItem(
    label: String,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = if (selected) Icons.Filled.RadioButtonChecked else Icons.Filled.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (selected) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
            ),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun DrawerCheckboxItem(
    label: String,
    checked: Boolean,
    enabled: Boolean,
    accentColor: Color,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        androidx.compose.material3.Checkbox(
            checked = checked,
            onCheckedChange = if (enabled) onCheckedChange else null,
            enabled = enabled,
            colors = androidx.compose.material3.CheckboxDefaults.colors(
                checkedColor = accentColor,
                checkmarkColor = Color.White
            ),
            modifier = Modifier.size(28.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = if (checked) FontWeight.Medium else FontWeight.Normal
            ),
            color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun DrawerActionRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    trailingIcon: ImageVector? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 2.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (trailingIcon != null) {
            Icon(
                imageVector = trailingIcon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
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
