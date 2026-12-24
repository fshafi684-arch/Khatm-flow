package com.example.ui

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.MushafDownloadProgress
import com.example.data.MushafPageRepository
import com.example.model.MushafPageTint
import com.example.model.MushafType

/**
 * Compact status strip shown at the top of the reader when any authentic scanned Mushaf
 * edition is active. Displays offline cached page count, active download progress,
 * and a one-tap Download Juz button.
 */
@Composable
fun RealMushafStatusBar(
    edition: MushafType,
    currentJuz: Int,
    cachedCount: Int,
    downloadProgress: MushafDownloadProgress?,
    palette: MushafPalette,
    onDownloadCurrentJuz: () -> Unit,
    onCancelDownload: () -> Unit,
    onOpenSelectMushaf: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeForEdition = downloadProgress?.takeIf { it.editionCode == edition.code }
    val accentGreen = Color(0xFF2E7D4F)

    Surface(
        color = palette.bannerBackground.copy(alpha = 0.85f),
        modifier = modifier
            .fillMaxWidth()
            .testTag("real_mushaf_status_bar")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = edition.displayName,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.bannerText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val subtitle = if (activeForEdition != null) {
                        "${activeForEdition.label}: ${activeForEdition.completed}/${activeForEdition.total}"
                    } else {
                        "$cachedCount/${edition.totalPages} pages cached offline"
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                when {
                    activeForEdition != null -> {
                        TextButton(
                            onClick = onCancelDownload,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("cancel_mushaf_download_button")
                        ) {
                            Text(
                                text = "Cancel",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.bannerText
                            )
                        }
                    }
                    cachedCount < edition.totalPages -> {
                        OutlinedButton(
                            onClick = onDownloadCurrentJuz,
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            border = BorderStroke(1.dp, accentGreen.copy(alpha = 0.65f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = accentGreen),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("download_current_juz_mushaf_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Download,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Juz $currentJuz",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                            )
                        }
                    }
                    else -> {
                        TextButton(
                            onClick = onOpenSelectMushaf,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text(
                                text = "Offline",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = accentGreen
                            )
                        }
                    }
                }
            }
            if (activeForEdition != null && activeForEdition.total > 0) {
                LinearProgressIndicator(
                    progress = { (activeForEdition.completed.toFloat() / activeForEdition.total).coerceIn(0f, 1f) },
                    color = accentGreen,
                    trackColor = palette.divider,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(CircleShape)
                )
            }
            HorizontalDivider(color = palette.divider)
        }
    }
}

/**
 * Renders an authentic scanned printed Mushaf page fetched & cached by [MushafPageRepository].
 * Supports natural Parchment view, warm Sepia tint, and comfortable inverted Night mode.
 */
@Composable
fun RealMushafPageItem(
    edition: MushafType,
    madaniPage: Int,
    juzNumber: Int,
    showJuzInBanner: Boolean,
    pageTint: MushafPageTint,
    palette: MushafPalette,
    repository: MushafPageRepository,
    onSwitchToUnicode: () -> Unit,
    modifier: Modifier = Modifier
) {
    val editionPage = remember(edition, madaniPage) { edition.mapFromMadaniPage(madaniPage) }
    var retryKey by remember(edition, editionPage) { mutableIntStateOf(0) }
    var bitmap by remember(edition, editionPage) {
        mutableStateOf<Bitmap?>(repository.getMemoryCachedBitmap(edition, editionPage))
    }
    var isLoading by remember(edition, editionPage, retryKey) {
        mutableStateOf(bitmap == null)
    }
    var errorMessage by remember(edition, editionPage, retryKey) {
        mutableStateOf<String?>(null)
    }

    LaunchedEffect(edition, editionPage, retryKey) {
        val mem = repository.getMemoryCachedBitmap(edition, editionPage)
        if (mem != null) {
            bitmap = mem
            isLoading = false
            errorMessage = null
            return@LaunchedEffect
        }
        isLoading = true
        errorMessage = null
        repository.loadPageBitmap(edition, editionPage)
            .onSuccess { loaded ->
                bitmap = loaded
                isLoading = false
                errorMessage = null
            }
            .onFailure { err ->
                isLoading = false
                errorMessage = err.message ?: "Unable to load page offline."
            }
    }

    val colorFilter = remember(pageTint) {
        when (pageTint) {
            MushafPageTint.PARCHMENT -> null
            MushafPageTint.SEPIA -> ColorFilter.colorMatrix(
                ColorMatrix(
                    floatArrayOf(
                        0.96f, 0f, 0f, 0f, 0f,
                        0f, 0.92f, 0f, 0f, 0f,
                        0f, 0f, 0.82f, 0f, 0f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
            MushafPageTint.NIGHT -> ColorFilter.colorMatrix(
                ColorMatrix(
                    floatArrayOf(
                        -0.88f, 0f, 0f, 0f, 232f,
                        0f, -0.88f, 0f, 0f, 232f,
                        0f, 0f, -0.88f, 0f, 232f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        }
    }

    val paperBg = when (pageTint) {
        MushafPageTint.PARCHMENT -> Color.White
        MushafPageTint.SEPIA -> Color(0xFFF3ECE0)
        MushafPageTint.NIGHT -> Color(0xFF171717)
    }

    val bannerLabel = buildString {
        if (showJuzInBanner) append("Juz $juzNumber : ")
        append("Page $editionPage")
        if (edition.totalPages != 604) {
            append(" / ${edition.totalPages}")
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(paperBg)
    ) {
        // Slim divider banner matching the reader aesthetic
        Surface(
            color = palette.bannerBackground,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = bannerLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                color = palette.bannerText,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            )
        }

        val currentBitmap = bitmap
        when {
            currentBitmap != null -> {
                Image(
                    bitmap = currentBitmap.asImageBitmap(),
                    contentDescription = "${edition.displayName} page $editionPage",
                    contentScale = ContentScale.FillWidth,
                    colorFilter = colorFilter,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(paperBg)
                        .padding(vertical = 4.dp)
                        .testTag("real_mushaf_page_image_$editionPage")
                )
            }
            isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(0.65f)
                        .background(paperBg),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(
                            color = palette.inkPrimary,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(32.dp)
                        )
                        Text(
                            text = "Loading ${edition.displayName}\nPage $editionPage...",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.inkMuted,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
            else -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(0.75f)
                        .background(paperBg)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CloudOff,
                            contentDescription = null,
                            tint = palette.inkMuted,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = "Page $editionPage isn't cached offline yet.",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.inkPrimary,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = errorMessage ?: "Connect to internet to load and save this printed page for offline reading.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.inkMuted,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = { retryKey += 1 },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("retry_real_mushaf_page_$editionPage")
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Retry")
                            }
                            TextButton(
                                onClick = onSwitchToUnicode,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("fallback_unicode_mushaf_$editionPage")
                            ) {
                                Text("Offline Text")
                            }
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = palette.divider)
    }
}
