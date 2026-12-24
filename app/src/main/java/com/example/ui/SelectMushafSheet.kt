package com.example.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.BundledQuranRepository
import com.example.data.MushafDownloadProgress
import com.example.model.MushafType
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.ScheherazadeNewFontFamily
import kotlinx.coroutines.launch

@Immutable
data class MushafEditionVisuals(
    val bannerOuter: Color,
    val bannerAccent: Color,
    val bannerInnerBg: Color,
    val bannerText: Color,
    val pageFrameColor: Color,
    val hasOuterFrame: Boolean,
    val usesDoubleFrame: Boolean,
    val useOrnamentalBanner: Boolean,
    val previewBg: Color,
    val previewInk: Color,
    val verseMarkerBg: Color,
    val verseMarkerBorder: Color,
    val verseMarkerText: Color
)

@DrawableRes
fun mushafPreviewDrawableFor(type: MushafType): Int? = when (type) {
    MushafType.UNICODE_TEXT -> null
    MushafType.CLASSIC_MADANI -> R.drawable.mushaf_preview_classic_madani
    MushafType.INDOPAK_NASKH -> R.drawable.mushaf_preview_indopak_naskh
    MushafType.MADANI_TAJWEED -> R.drawable.mushaf_preview_madani_tajweed
    MushafType.MADANI_1440 -> R.drawable.mushaf_preview_madani_1440
    MushafType.WARSH -> R.drawable.mushaf_preview_warsh
    MushafType.QALOON -> R.drawable.mushaf_preview_qaloon
    MushafType.SHEMERLY -> R.drawable.mushaf_preview_shemerly
}

fun mushafShortChipLabel(type: MushafType): String = when (type) {
    MushafType.UNICODE_TEXT -> "1. Unicode"
    MushafType.CLASSIC_MADANI -> "2. Classic 1405"
    MushafType.INDOPAK_NASKH -> "3. IndoPak"
    MushafType.MADANI_TAJWEED -> "4. Tajweed"
    MushafType.MADANI_1440 -> "5. Madani 1440"
    MushafType.WARSH -> "6. Warsh"
    MushafType.QALOON -> "7. Qaloon"
    MushafType.SHEMERLY -> "8. Shemerly"
}

fun mushafEditionVisualsFor(type: MushafType, isDark: Boolean): MushafEditionVisuals {
    return when (type) {
        MushafType.UNICODE_TEXT -> MushafEditionVisuals(
            bannerOuter = if (isDark) Color(0xFF3E4E42) else Color(0xFFD5E6D8),
            bannerAccent = if (isDark) Color(0xFF5B8C68) else Color(0xFF2E7D4F),
            bannerInnerBg = if (isDark) Color(0xFF1E2420) else Color(0xFFF6FAF7),
            bannerText = if (isDark) Color(0xFFEDEDED) else Color(0xFF1E1E1E),
            pageFrameColor = Color.Transparent,
            hasOuterFrame = false,
            usesDoubleFrame = false,
            useOrnamentalBanner = false,
            previewBg = if (isDark) Color(0xFF181818) else Color(0xFFF8F8F6),
            previewInk = if (isDark) Color(0xFFEDEDED) else Color(0xFF1E1E1E),
            verseMarkerBg = if (isDark) Color(0xFF263B2C) else Color(0xFFDCEEE1),
            verseMarkerBorder = if (isDark) Color(0xFF538E61) else Color(0xFF8BC09A),
            verseMarkerText = if (isDark) Color(0xFFC2E8CB) else Color(0xFF1E5631)
        )
        MushafType.CLASSIC_MADANI -> MushafEditionVisuals(
            bannerOuter = if (isDark) Color(0xFFBFBFBF) else Color(0xFF1E1E1E),
            bannerAccent = if (isDark) Color(0xFF8C8C8C) else Color(0xFF4F4F4F),
            bannerInnerBg = if (isDark) Color(0xFF1A1A1A) else Color(0xFFFFFFFF),
            bannerText = if (isDark) Color(0xFFF2F2F2) else Color(0xFF141414),
            pageFrameColor = if (isDark) Color(0xFF666666) else Color(0xFF2A2A2A),
            hasOuterFrame = true,
            usesDoubleFrame = false,
            useOrnamentalBanner = true,
            previewBg = if (isDark) Color(0xFF161616) else Color(0xFFFFFFFF),
            previewInk = if (isDark) Color(0xFFF0F0F0) else Color(0xFF141414),
            verseMarkerBg = if (isDark) Color(0xFF252525) else Color(0xFFF2F2F2),
            verseMarkerBorder = if (isDark) Color(0xFF9A9A9A) else Color(0xFF2D2D2D),
            verseMarkerText = if (isDark) Color(0xFFEEEEEE) else Color(0xFF141414)
        )
        MushafType.INDOPAK_NASKH -> MushafEditionVisuals(
            // Exact warm olive-gold geometric border & black-ink IndoPak Naskh from screenshot
            bannerOuter = if (isDark) Color(0xFFB3A67D) else Color(0xFF8C8058),
            bannerAccent = if (isDark) Color(0xFF8D815E) else Color(0xFFB5A982),
            bannerInnerBg = if (isDark) Color(0xFF242119) else Color(0xFFFCFBF6),
            bannerText = if (isDark) Color(0xFFF5F0E1) else Color(0xFF14130F),
            pageFrameColor = if (isDark) Color(0xFF9E916B) else Color(0xFF8C8058),
            hasOuterFrame = true,
            usesDoubleFrame = true,
            useOrnamentalBanner = true,
            previewBg = if (isDark) Color(0xFF1A1813) else Color(0xFFFEFEFB),
            previewInk = if (isDark) Color(0xFFF4EFE2) else Color(0xFF12110E),
            verseMarkerBg = if (isDark) Color(0xFF2C291E) else Color(0xFFF3EFE2),
            verseMarkerBorder = if (isDark) Color(0xFFB3A67D) else Color(0xFF7B704D),
            verseMarkerText = if (isDark) Color(0xFFF5F0E1) else Color(0xFF1B1912)
        )
        MushafType.MADANI_TAJWEED -> MushafEditionVisuals(
            // Exact emerald green & warm orange accents from Tajweed screenshot
            bannerOuter = Color(0xFF178A3E),
            bannerAccent = Color(0xFFE66D1F),
            bannerInnerBg = if (isDark) Color(0xFF13261A) else Color(0xFFF4FCF6),
            bannerText = if (isDark) Color(0xFFE7F7EC) else Color(0xFF113822),
            pageFrameColor = if (isDark) Color(0xFF2E9A52) else Color(0xFF1E8742),
            hasOuterFrame = true,
            usesDoubleFrame = false,
            useOrnamentalBanner = true,
            previewBg = if (isDark) Color(0xFF121814) else Color(0xFFFFFFFF),
            previewInk = if (isDark) Color(0xFFEDF2EE) else Color(0xFF161616),
            verseMarkerBg = if (isDark) Color(0xFF1C3827) else Color(0xFFE5F5EA),
            verseMarkerBorder = Color(0xFF1E8742),
            verseMarkerText = if (isDark) Color(0xFFC2EED0) else Color(0xFF14522D)
        )
        MushafType.MADANI_1440 -> MushafEditionVisuals(
            // Exact turquoise/cyan floral banner & rose/pink medallions from Madani 1440 screenshot
            bannerOuter = Color(0xFF1FA6CB),
            bannerAccent = Color(0xFFD65A8E),
            bannerInnerBg = if (isDark) Color(0xFF13262C) else Color(0xFFF3FBFE),
            bannerText = if (isDark) Color(0xFFE5F6FA) else Color(0xFF133A46),
            pageFrameColor = if (isDark) Color(0xFF33B2D4) else Color(0xFF1FA6CB),
            hasOuterFrame = true,
            usesDoubleFrame = false,
            useOrnamentalBanner = true,
            previewBg = if (isDark) Color(0xFF12171A) else Color(0xFFFFFFFF),
            previewInk = if (isDark) Color(0xFFEDF2F4) else Color(0xFF16181A),
            verseMarkerBg = if (isDark) Color(0xFF361C28) else Color(0xFFFCEBF2),
            verseMarkerBorder = Color(0xFFD65A8E),
            verseMarkerText = if (isDark) Color(0xFFF8CFE0) else Color(0xFF8C2552)
        )
        MushafType.WARSH -> MushafEditionVisuals(
            // Exact slate-grey ornamental banner & terracotta accents from Warsh screenshot
            bannerOuter = if (isDark) Color(0xFF9EA2A6) else Color(0xFF6B6F73),
            bannerAccent = Color(0xFFC65A48),
            bannerInnerBg = if (isDark) Color(0xFF1E1F21) else Color(0xFFF8F9FA),
            bannerText = if (isDark) Color(0xFFF0F1F2) else Color(0xFF1C1E20),
            pageFrameColor = if (isDark) Color(0xFF85898D) else Color(0xFF6B6F73),
            hasOuterFrame = true,
            usesDoubleFrame = false,
            useOrnamentalBanner = true,
            previewBg = if (isDark) Color(0xFF161718) else Color(0xFFFFFFFF),
            previewInk = if (isDark) Color(0xFFEEEEF0) else Color(0xFF181818),
            verseMarkerBg = if (isDark) Color(0xFF2E2220) else Color(0xFFF6ECEA),
            verseMarkerBorder = Color(0xFFC65A48),
            verseMarkerText = if (isDark) Color(0xFFF2D2CC) else Color(0xFF6E2A20)
        )
        MushafType.QALOON -> MushafEditionVisuals(
            // Exact charcoal banner & crimson-pink accents from Qaloon screenshot
            bannerOuter = if (isDark) Color(0xFFB598A3) else Color(0xFF4F494B),
            bannerAccent = Color(0xFFD13F6F),
            bannerInnerBg = if (isDark) Color(0xFF24181D) else Color(0xFFFDF6F8),
            bannerText = if (isDark) Color(0xFFF6E9EE) else Color(0xFF331822),
            pageFrameColor = if (isDark) Color(0xFFC96B8C) else Color(0xFFD13F6F),
            hasOuterFrame = true,
            usesDoubleFrame = false,
            useOrnamentalBanner = true,
            previewBg = if (isDark) Color(0xFF181416) else Color(0xFFFFFFFF),
            previewInk = if (isDark) Color(0xFFF2ECEE) else Color(0xFF1A1618),
            verseMarkerBg = if (isDark) Color(0xFF381C26) else Color(0xFFFBE9EF),
            verseMarkerBorder = Color(0xFFD13F6F),
            verseMarkerText = if (isDark) Color(0xFFF8D0DF) else Color(0xFF7A1D3D)
        )
        MushafType.SHEMERLY -> MushafEditionVisuals(
            // Exact warm apricot/orange-gold border from Shemerly screenshot
            bannerOuter = Color(0xFFE09F55),
            bannerAccent = Color(0xFFC47A2E),
            bannerInnerBg = if (isDark) Color(0xFF2B2014) else Color(0xFFFFF5E6),
            bannerText = if (isDark) Color(0xFFF8EBD5) else Color(0xFF4F2F0A),
            pageFrameColor = Color(0xFFE09F55),
            hasOuterFrame = true,
            usesDoubleFrame = true,
            useOrnamentalBanner = true,
            previewBg = if (isDark) Color(0xFF1B160F) else Color(0xFFFFFFFF),
            previewInk = if (isDark) Color(0xFFF3EADD) else Color(0xFF1E170E),
            verseMarkerBg = if (isDark) Color(0xFF352716) else Color(0xFFFDF0DB),
            verseMarkerBorder = Color(0xFFE09F55),
            verseMarkerText = if (isDark) Color(0xFFF6DEB8) else Color(0xFF6B3E0B)
        )
    }
}

/**
 * Retained ornamental Surah header cartouche used by Unicode text Mushaf reader pages.
 */
@Composable
fun OrnamentalSurahCartouche(
    surahNumber: Int,
    arabicName: String,
    englishName: String,
    ayahCountLabel: String?,
    visuals: MushafEditionVisuals,
    fontFamily: FontFamily,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val height: Dp = if (compact) 40.dp else 54.dp
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .background(visuals.bannerInnerBg, RoundedCornerShape(4.dp)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            val outerStroke = if (compact) 2.5f else 3.5f
            val innerInset = if (compact) 5f else 7f

            drawRect(
                color = visuals.bannerOuter,
                style = Stroke(width = outerStroke)
            )
            drawRect(
                color = visuals.bannerAccent,
                topLeft = Offset(innerInset, innerInset),
                size = androidx.compose.ui.geometry.Size(
                    (w - innerInset * 2).coerceAtLeast(1f),
                    (h - innerInset * 2).coerceAtLeast(1f)
                ),
                style = Stroke(width = 1.5f)
            )

            val wingW = (w * 0.16f).coerceIn(32f, 92f)
            val leftPath = Path().apply {
                moveTo(innerInset, innerInset)
                lineTo(wingW, innerInset)
                lineTo(wingW + 14f, h / 2f)
                lineTo(wingW, h - innerInset)
                lineTo(innerInset, h - innerInset)
                close()
            }
            val rightPath = Path().apply {
                moveTo(w - innerInset, innerInset)
                lineTo(w - wingW, innerInset)
                lineTo(w - wingW - 14f, h / 2f)
                lineTo(w - wingW, h - innerInset)
                lineTo(w - innerInset, h - innerInset)
                close()
            }
            drawPath(leftPath, color = visuals.bannerOuter.copy(alpha = 0.88f))
            drawPath(rightPath, color = visuals.bannerOuter.copy(alpha = 0.88f))

            val diamondR = if (compact) 4.5f else 6f
            val leftCx = (innerInset + wingW) * 0.5f
            val rightCx = w - leftCx
            listOf(leftCx, rightCx).forEach { cx ->
                val cy = h / 2f
                val dPath = Path().apply {
                    moveTo(cx, cy - diamondR)
                    lineTo(cx + diamondR, cy)
                    lineTo(cx, cy + diamondR)
                    lineTo(cx - diamondR, cy)
                    close()
                }
                drawPath(dPath, color = visuals.bannerInnerBg.copy(alpha = 0.9f))
                drawPath(dPath, color = visuals.bannerAccent, style = Stroke(width = 1.2f))
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (compact) 46.dp else 64.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        text = arabicName.ifBlank { englishName },
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = fontFamily,
                            fontSize = if (compact) 16.sp else 21.sp,
                            fontWeight = FontWeight.Bold,
                            lineHeight = if (compact) 20.sp else 26.sp
                        ),
                        color = visuals.bannerText,
                        maxLines = 1
                    )
                }
                if (!compact && englishName.isNotBlank()) {
                    Text(
                        text = buildString {
                            append("$surahNumber. $englishName")
                            if (!ayahCountLabel.isNullOrBlank()) append(" • $ayahCountLabel")
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = visuals.bannerText.copy(alpha = 0.72f),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * Full-screen "Select Mushaf" dialog (avoids nested bottom-sheet scroll conflicts inside
 * the Quran reader) displaying all 8 editions with a quick-jump strip, numbered cards,
 * authentic printed page previews, and offline download/cache management.
 */
@Composable
fun SelectMushafSheet(
    currentMushafType: MushafType,
    isDark: Boolean,
    cachedCounts: Map<String, Int> = emptyMap(),
    downloadProgress: MushafDownloadProgress? = null,
    onDownloadAll: (MushafType) -> Unit = {},
    onClearCache: (MushafType) -> Unit = {},
    onSave: (MushafType) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val editions = remember { MushafType.entries }
    var pendingSelection by remember(currentMushafType) { mutableStateOf(currentMushafType) }
    val activeAccent = Color(0xFF2E7D4F)
    val listState = rememberLazyListState()
    val chipRowState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .testTag("select_mushaf_dialog"),
            color = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                // Top bar with Close × and centered title + count
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("select_mushaf_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = strings.actionClose
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = strings.selectMushafTitle,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "${editions.size} editions • tap any chip to jump",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                    Spacer(modifier = Modifier.size(48.dp))
                }

                // Always-visible horizontal quick-jump strip listing all 8 Mushaf types
                LazyRow(
                    state = chipRowState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("select_mushaf_quick_jump_row"),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(
                        items = editions,
                        key = { _, edition -> "chip_${edition.code}" }
                    ) { index, edition ->
                        val selected = pendingSelection == edition
                        Surface(
                            onClick = {
                                pendingSelection = edition
                                coroutineScope.launch {
                                    listState.animateScrollToItem(index)
                                    chipRowState.animateScrollToItem(index)
                                }
                            },
                            shape = CircleShape,
                            color = if (selected) {
                                activeAccent
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                            },
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (selected) activeAccent else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("mushaf_quick_chip_${edition.code}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = mushafShortChipLabel(edition),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                    ),
                                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // Independent full-height LazyColumn of all 8 numbered Mushaf editions
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("select_mushaf_list"),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    itemsIndexed(
                        items = editions,
                        key = { _, edition -> edition.code }
                    ) { index, edition ->
                        val selected = pendingSelection == edition
                        val cachedCount = cachedCounts[edition.code] ?: 0
                        val activeDownload = downloadProgress?.takeIf { it.editionCode == edition.code }
                        MushafEditionPreviewCard(
                            indexNumber = index + 1,
                            totalEditions = editions.size,
                            edition = edition,
                            selected = selected,
                            accentColor = activeAccent,
                            cachedCount = cachedCount,
                            activeDownload = activeDownload,
                            isAnyDownloading = downloadProgress != null,
                            onSelect = { pendingSelection = edition },
                            onDownloadAll = { onDownloadAll(edition) },
                            onClearCache = { onClearCache(edition) }
                        )
                    }
                    item {
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }

                // Sticky bottom Cancel | Save action bar
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("select_mushaf_cancel_button")
                    ) {
                        Text(
                            text = strings.actionCancel,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Button(
                        onClick = {
                            onSave(pendingSelection)
                            onDismiss()
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = activeAccent,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(vertical = 12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("select_mushaf_save_button")
                    ) {
                        Text(
                            text = strings.actionSave,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MushafEditionPreviewCard(
    indexNumber: Int,
    totalEditions: Int,
    edition: MushafType,
    selected: Boolean,
    accentColor: Color,
    cachedCount: Int,
    activeDownload: MushafDownloadProgress?,
    isAnyDownloading: Boolean,
    onSelect: () -> Unit,
    onDownloadAll: () -> Unit,
    onClearCache: () -> Unit
) {
    val previewRes = mushafPreviewDrawableFor(edition)

    Surface(
        onClick = onSelect,
        shape = RoundedCornerShape(14.dp),
        color = Color.Transparent,
        border = if (selected) {
            BorderStroke(2.dp, accentColor)
        } else {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
        },
        modifier = Modifier
            .fillMaxWidth()
            .testTag("mushaf_edition_card_${edition.code}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = if (selected) {
                        Icons.Filled.RadioButtonChecked
                    } else {
                        Icons.Filled.RadioButtonUnchecked
                    },
                    contentDescription = null,
                    tint = if (selected) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .size(22.dp)
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = edition.displayName,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            shape = CircleShape,
                            color = if (selected) {
                                accentColor.copy(alpha = 0.14f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            }
                        ) {
                            Text(
                                text = "$indexNumber/$totalEditions",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (selected) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = edition.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Real printed Mushaf preview image for all 7 scanned editions, or authentic Unicode preview
            if (previewRes != null) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color.White,
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Image(
                        painter = painterResource(id = previewRes),
                        contentDescription = edition.displayName,
                        contentScale = ContentScale.FillWidth,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                    )
                }
            } else {
                UnicodeTextMushafPreview(accentColor = accentColor)
            }

            // Compact offline availability & download/clear footer row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (!edition.isScannedEdition) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Built-in offline • ${edition.totalPages} pages",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                            color = accentColor
                        )
                    }
                } else {
                    val statusText = when {
                        activeDownload != null ->
                            "Saving ${activeDownload.completed}/${activeDownload.total} pages..."
                        cachedCount >= edition.totalPages ->
                            "Saved offline • ${edition.totalPages}/${edition.totalPages} pages"
                        cachedCount > 0 ->
                            "Cached $cachedCount/${edition.totalPages} pages • Streams rest"
                        else ->
                            "Authentic print • ${edition.totalPages} pages (saves offline)"
                    }
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (cachedCount >= edition.totalPages) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                            color = if (cachedCount > 0) accentColor else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (cachedCount > 0 && activeDownload == null) {
                            IconButton(
                                onClick = onClearCache,
                                modifier = Modifier.testTag("clear_mushaf_cache_${edition.code}")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteOutline,
                                    contentDescription = "Clear cached pages for ${edition.displayName}",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        if (cachedCount < edition.totalPages) {
                            IconButton(
                                onClick = onDownloadAll,
                                enabled = !isAnyDownloading,
                                modifier = Modifier.testTag("download_mushaf_all_${edition.code}")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Download,
                                    contentDescription = "Download all pages for ${edition.displayName}",
                                    tint = if (!isAnyDownloading) accentColor else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (activeDownload != null && activeDownload.total > 0) {
                LinearProgressIndicator(
                    progress = { (activeDownload.completed.toFloat() / activeDownload.total).coerceIn(0f, 1f) },
                    color = accentColor,
                    trackColor = accentColor.copy(alpha = 0.16f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(CircleShape)
                )
            }
        }
    }
}

/**
 * Clean light-paper preview matching the "Mushaf Unicode Text" card in the user's screenshot:
 * exact extracted calligraphic Bismillah + Surah Al-Ma'un verses with subtle dark-red Tajweed
 * accent and crisp non-overlapping soft-green verse markers (Arabic digits 1..7).
 */
@Composable
private fun UnicodeTextMushafPreview(accentColor: Color) {
    val previewBg = Color(0xFFF8F8F6)
    val ink = Color(0xFF1E1E1E)
    val tajweedRed = Color(0xFFB71C1C)
    val pillBg = Color(0xFFDCEEE1)
    val pillText = Color(0xFF1E5631)

    val inlineMarkers = remember {
        (1..7).associate { num ->
            val key = "ayah_$num"
            key to InlineTextContent(
                placeholder = Placeholder(
                    width = 28.sp,
                    height = 24.sp,
                    placeholderVerticalAlign = PlaceholderVerticalAlign.TextCenter
                )
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 3.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(19.dp)
                            .background(pillBg, CircleShape)
                            .border(0.6.dp, accentColor.copy(alpha = 0.45f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = num.toString(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                lineHeight = 11.sp
                            ),
                            color = pillText,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }

    val previewText = remember {
        buildAnnotatedString {
            append("أَرَءَيْتَ ٱلَّذِى يُكَذِّبُ بِٱلدِّينِ\u00A0")
            appendInlineContent("ayah_1", "1")
            append("\u00A0فَذَٰلِكَ ٱلَّذِى يَدُعُّ ٱلْيَتِيمَ\u00A0")
            appendInlineContent("ayah_2", "2")
            append("\nوَلَا يَحُضُّ عَلَىٰ طَعَامِ ٱلْمِسْكِينِ\u00A0")
            appendInlineContent("ayah_3", "3")
            append("\u00A0فَوَيْلٌ لِّلْمُصَلِّينَ\u00A0")
            appendInlineContent("ayah_4", "4")
            append("\nٱلَّذِينَ هُمْ عَن ")
            withStyle(SpanStyle(color = tajweedRed)) { append("صَ") }
            append("لَاتِهِمْ سَاهُونَ\u00A0")
            appendInlineContent("ayah_5", "5")
            append("\u00A0ٱلَّذِينَ هُمْ يُرَآءُونَ\u00A0")
            appendInlineContent("ayah_6", "6")
            append("\nوَيَمْنَعُونَ ٱلْمَاعُونَ\u00A0")
            appendInlineContent("ayah_7", "7")
        }
    }

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = previewBg,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_bismillah_calligraphy),
                contentDescription = BundledQuranRepository.BISMILLAH_DISPLAY,
                colorFilter = ColorFilter.tint(ink),
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth(0.62f)
                    .height(48.dp)
            )
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Text(
                    text = previewText,
                    inlineContent = inlineMarkers,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontFamily = AmiriFontFamily,
                        fontSize = 15.sp,
                        lineHeight = 32.sp
                    ),
                    color = ink,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
