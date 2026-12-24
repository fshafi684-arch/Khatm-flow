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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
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
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.BundledQuranRepository
import com.example.data.MushafDownloadProgress
import com.example.model.MushafType
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.ScheherazadeNewFontFamily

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

fun mushafEditionVisualsFor(type: MushafType, isDark: Boolean): MushafEditionVisuals {
    return when (type) {
        MushafType.UNICODE_TEXT -> MushafEditionVisuals(
            bannerOuter = if (isDark) Color(0xFF3A3A3A) else Color(0xFFDCDCDC),
            bannerAccent = if (isDark) Color(0xFF6B6B6B) else Color(0xFF9E9E9E),
            bannerInnerBg = if (isDark) Color(0xFF202020) else Color(0xFFF4F4F4),
            bannerText = if (isDark) Color(0xFFEDEDED) else Color(0xFF1A1A1A),
            pageFrameColor = Color.Transparent,
            hasOuterFrame = false,
            usesDoubleFrame = false,
            useOrnamentalBanner = false,
            previewBg = if (isDark) Color(0xFF181818) else Color(0xFFFAFAFA),
            previewInk = if (isDark) Color(0xFFEDEDED) else Color(0xFF1A1A1A),
            verseMarkerBg = if (isDark) Color(0xFF263B2C) else Color(0xFFE3F0E6),
            verseMarkerBorder = if (isDark) Color(0xFF4F8A5B) else Color(0xFF9BC4A2),
            verseMarkerText = if (isDark) Color(0xFFB7DFBF) else Color(0xFF20542B)
        )
        MushafType.CLASSIC_MADANI -> MushafEditionVisuals(
            bannerOuter = if (isDark) Color(0xFFBFBFBF) else Color(0xFF262626),
            bannerAccent = if (isDark) Color(0xFF8C8C8C) else Color(0xFF555555),
            bannerInnerBg = if (isDark) Color(0xFF1A1A1A) else Color(0xFFFFFFFF),
            bannerText = if (isDark) Color(0xFFF2F2F2) else Color(0xFF141414),
            pageFrameColor = if (isDark) Color(0xFF5A5A5A) else Color(0xFF3B3B3B),
            hasOuterFrame = true,
            usesDoubleFrame = false,
            useOrnamentalBanner = true,
            previewBg = if (isDark) Color(0xFF161616) else Color(0xFFFCFCFA),
            previewInk = if (isDark) Color(0xFFF0F0F0) else Color(0xFF141414),
            verseMarkerBg = if (isDark) Color(0xFF252525) else Color(0xFFF2F2F0),
            verseMarkerBorder = if (isDark) Color(0xFF9A9A9A) else Color(0xFF3D3D3D),
            verseMarkerText = if (isDark) Color(0xFFEEEEEE) else Color(0xFF141414)
        )
        MushafType.INDOPAK_NASKH -> MushafEditionVisuals(
            bannerOuter = if (isDark) Color(0xFFA6926A) else Color(0xFF4E4026),
            bannerAccent = if (isDark) Color(0xFF7D6B4A) else Color(0xFF8C7245),
            bannerInnerBg = if (isDark) Color(0xFF242018) else Color(0xFFFAF5EA),
            bannerText = if (isDark) Color(0xFFF4ECDA) else Color(0xFF1C170D),
            pageFrameColor = if (isDark) Color(0xFF8A7652) else Color(0xFF5C4B2D),
            hasOuterFrame = true,
            usesDoubleFrame = true,
            useOrnamentalBanner = true,
            previewBg = if (isDark) Color(0xFF1B1812) else Color(0xFFFBF7EE),
            previewInk = if (isDark) Color(0xFFF2ECDE) else Color(0xFF14110A),
            verseMarkerBg = if (isDark) Color(0xFF2C261B) else Color(0xFFF4ECDA),
            verseMarkerBorder = if (isDark) Color(0xFFA6926A) else Color(0xFF5C4B2D),
            verseMarkerText = if (isDark) Color(0xFFF2ECDE) else Color(0xFF1C170D)
        )
        MushafType.MADANI_TAJWEED -> MushafEditionVisuals(
            bannerOuter = Color(0xFF1B6E41),
            bannerAccent = Color(0xFF43A067),
            bannerInnerBg = if (isDark) Color(0xFF13261B) else Color(0xFFF4FBF6),
            bannerText = if (isDark) Color(0xFFE7F7EC) else Color(0xFF113822),
            pageFrameColor = if (isDark) Color(0xFF2E7D4F) else Color(0xFF237A4B),
            hasOuterFrame = true,
            usesDoubleFrame = false,
            useOrnamentalBanner = true,
            previewBg = if (isDark) Color(0xFF121814) else Color(0xFFFFFFFF),
            previewInk = if (isDark) Color(0xFFEDF2EE) else Color(0xFF1A1A1A),
            verseMarkerBg = if (isDark) Color(0xFF1C3827) else Color(0xFFE4F4EA),
            verseMarkerBorder = Color(0xFF2E7D4F),
            verseMarkerText = if (isDark) Color(0xFFC2EED0) else Color(0xFF14522D)
        )
        MushafType.MADANI_1440 -> MushafEditionVisuals(
            bannerOuter = Color(0xFF1F7A8C),
            bannerAccent = Color(0xFFB55D7E),
            bannerInnerBg = if (isDark) Color(0xFF132328) else Color(0xFFF4FAFB),
            bannerText = if (isDark) Color(0xFFE3F4F7) else Color(0xFF113B44),
            pageFrameColor = if (isDark) Color(0xFF3E8E9E) else Color(0xFF2A8596),
            hasOuterFrame = true,
            usesDoubleFrame = false,
            useOrnamentalBanner = true,
            previewBg = if (isDark) Color(0xFF121719) else Color(0xFFFCFDFE),
            previewInk = if (isDark) Color(0xFFEDF2F4) else Color(0xFF182024),
            verseMarkerBg = if (isDark) Color(0xFF1B353B) else Color(0xFFE3F2F5),
            verseMarkerBorder = Color(0xFF2A8596),
            verseMarkerText = if (isDark) Color(0xFFBFE9F0) else Color(0xFF134E5A)
        )
        MushafType.WARSH -> MushafEditionVisuals(
            bannerOuter = if (isDark) Color(0xFFA0988A) else Color(0xFF4F463B),
            bannerAccent = if (isDark) Color(0xFF7D7568) else Color(0xFF7C7062),
            bannerInnerBg = if (isDark) Color(0xFF1F1D1A) else Color(0xFFF9F7F4),
            bannerText = if (isDark) Color(0xFFF0EDE8) else Color(0xFF1E1A15),
            pageFrameColor = if (isDark) Color(0xFF7A7266) else Color(0xFF5D5347),
            hasOuterFrame = true,
            usesDoubleFrame = false,
            useOrnamentalBanner = true,
            previewBg = if (isDark) Color(0xFF171614) else Color(0xFFFCFBFA),
            previewInk = if (isDark) Color(0xFFEEECE8) else Color(0xFF181512),
            verseMarkerBg = if (isDark) Color(0xFF2A2621) else Color(0xFFEFEDE9),
            verseMarkerBorder = if (isDark) Color(0xFF8C8478) else Color(0xFF5D5347),
            verseMarkerText = if (isDark) Color(0xFFEEECE8) else Color(0xFF2A241E)
        )
        MushafType.QALOON -> MushafEditionVisuals(
            bannerOuter = Color(0xFF9C5570),
            bannerAccent = Color(0xFFC58BA1),
            bannerInnerBg = if (isDark) Color(0xFF24181D) else Color(0xFFFCF6F8),
            bannerText = if (isDark) Color(0xFFF5E6EC) else Color(0xFF421C2B),
            pageFrameColor = if (isDark) Color(0xFFA6667E) else Color(0xFF9C5570),
            hasOuterFrame = true,
            usesDoubleFrame = false,
            useOrnamentalBanner = true,
            previewBg = if (isDark) Color(0xFF181416) else Color(0xFFFFFCFD),
            previewInk = if (isDark) Color(0xFFF2ECEE) else Color(0xFF1D1518),
            verseMarkerBg = if (isDark) Color(0xFF332028) else Color(0xFFF7E9EE),
            verseMarkerBorder = Color(0xFF9C5570),
            verseMarkerText = if (isDark) Color(0xFFF5D8E3) else Color(0xFF4A2030)
        )
        MushafType.SHEMERLY -> MushafEditionVisuals(
            bannerOuter = Color(0xFFC68A3E),
            bannerAccent = Color(0xFFE0B167),
            bannerInnerBg = if (isDark) Color(0xFF292014) else Color(0xFFFFF8EC),
            bannerText = if (isDark) Color(0xFFF8EBD5) else Color(0xFF4B2F0C),
            pageFrameColor = if (isDark) Color(0xFFB88440) else Color(0xFFC89146),
            hasOuterFrame = true,
            usesDoubleFrame = true,
            useOrnamentalBanner = true,
            previewBg = if (isDark) Color(0xFF1B160F) else Color(0xFFFFFCF5),
            previewInk = if (isDark) Color(0xFFF3EADD) else Color(0xFF23180B),
            verseMarkerBg = if (isDark) Color(0xFF332616) else Color(0xFFFDF0D7),
            verseMarkerBorder = Color(0xFFC68A3E),
            verseMarkerText = if (isDark) Color(0xFFF5DEBA) else Color(0xFF5A370C)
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
 * Full-height "Select Mushaf" modal sheet displaying authentic printed Mushaf previews
 * for all 7 scanned editions (Classic Madani 1405, Naskh IndoPak, Madani Tajweed,
 * Madani 1440, Warsh, Qaloon, Shemerly) plus the offline adjustable Unicode Text Mushaf.
 */
@OptIn(ExperimentalMaterial3Api::class)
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
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var pendingSelection by remember(currentMushafType) { mutableStateOf(currentMushafType) }
    val activeAccent = Color(0xFF2E7D4F)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.95f)
                .navigationBarsPadding()
        ) {
            // Top bar with Close × and centered title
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
                        text = "${MushafType.entries.size} editions • scroll to view all",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
                Spacer(modifier = Modifier.size(48.dp))
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Scrollable list of all 8 Mushaf editions
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("select_mushaf_list"),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                items(
                    items = MushafType.entries,
                    key = { it.code }
                ) { edition ->
                    val selected = pendingSelection == edition
                    val cachedCount = cachedCounts[edition.code] ?: 0
                    val activeDownload = downloadProgress?.takeIf { it.editionCode == edition.code }
                    MushafEditionPreviewCard(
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

@Composable
private fun MushafEditionPreviewCard(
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
                    Text(
                        text = edition.displayName,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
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
 * bold calligraphic Bismillah + Surah Al-Ma'un verses with subtle red Tajweed accent + green
 * rounded inline verse markers.
 */
@Composable
private fun UnicodeTextMushafPreview(accentColor: Color) {
    val previewBg = Color(0xFFF9F9F7)
    val ink = Color(0xFF1E1E1E)
    val tajweedRed = Color(0xFFB71C1C)
    val pillBg = Color(0xFFDCEEE1)
    val pillText = Color(0xFF1F5432)

    val inlineMarkers = remember {
        (1..7).associate { num ->
            val key = "ayah_$num"
            val arabicNum = BundledQuranRepository.toArabicIndicDigits(num)
            key to InlineTextContent(
                placeholder = Placeholder(
                    width = 20.sp,
                    height = 20.sp,
                    placeholderVerticalAlign = PlaceholderVerticalAlign.TextCenter
                )
            ) {
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .background(pillBg, CircleShape)
                        .border(0.6.dp, accentColor.copy(alpha = 0.45f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = arabicNum,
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

    val previewText = remember {
        buildAnnotatedString {
            append("أَرَءَيْتَ ٱلَّذِى يُكَذِّبُ بِٱلدِّينِ ")
            appendInlineContent("ayah_1", "1")
            append(" فَذَٰلِكَ ٱلَّذِى يَدُعُّ ٱلْيَتِيمَ ")
            appendInlineContent("ayah_2", "2")
            append("\nوَلَا يَحُضُّ عَلَىٰ طَعَامِ ٱلْمِسْكِينِ ")
            appendInlineContent("ayah_3", "3")
            append(" فَوَيْلٌ لِّلْمُصَلِّينَ ")
            appendInlineContent("ayah_4", "4")
            append("\nٱلَّذِينَ هُمْ عَن ")
            withStyle(SpanStyle(color = tajweedRed)) { append("صَ") }
            append("لَاتِهِمْ سَاهُونَ ")
            appendInlineContent("ayah_5", "5")
            append(" ٱلَّذِينَ هُمْ يُرَآءُونَ ")
            appendInlineContent("ayah_6", "6")
            append("\nوَيَمْنَعُونَ ٱلْمَاعُونَ ")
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
                .padding(horizontal = 12.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Text(
                    text = BundledQuranRepository.BISMILLAH_DISPLAY,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = ScheherazadeNewFontFamily,
                        fontSize = 23.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 32.sp
                    ),
                    color = ink,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = previewText,
                    inlineContent = inlineMarkers,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontFamily = AmiriFontFamily,
                        fontSize = 15.5.sp,
                        lineHeight = 29.sp
                    ),
                    color = ink,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
