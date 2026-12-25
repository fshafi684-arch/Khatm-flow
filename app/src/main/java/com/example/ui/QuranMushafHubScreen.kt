package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BundledQuranIndex
import com.example.domain.QuranSpotCheckCatalog
import com.example.domain.ReadingBookmark
import com.example.domain.RecentReadEntry
import com.example.model.AppLanguage
import com.example.ui.theme.DeepEmerald

/**
 * Al-Quran / Offline Mushaf Hub matching Screenshot 4:
 * - Emerald header with search toggle and bookmarks shortcut
 * - Last Read chips
 * - Quick Links chips (AL-MULK, AL-KAHF, AYATUL KURSI, YASEEN, AL-FATIHAH)
 * - Surah / Juz segmented tabs
 * - Star-badge Surah number list with Arabic name and ayah count
 */
@Composable
fun QuranMushafHubScreen(
    language: AppLanguage,
    quranIndex: BundledQuranIndex?,
    recentReads: List<RecentReadEntry>,
    bookmarks: List<ReadingBookmark>,
    currentPlanMadaniPage: Int,
    onOpenPage: (Int) -> Unit,
    onOpenBookmarks: () -> Unit,
    onDismiss: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Surah, 1 = Juz
    var searchQuery by remember { mutableStateOf("") }
    var showSearch by remember { mutableStateOf(false) }

    BackHandler {
        if (showSearch) {
            showSearch = false
            searchQuery = ""
        } else {
            onDismiss()
        }
    }

    val allSurahs = remember { QuranSpotCheckCatalog.surahs }
    val filteredSurahs = remember(searchQuery, allSurahs) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) allSurahs else allSurahs.filter {
            it.englishName.lowercase().contains(q) ||
                it.arabicName.contains(q) ||
                it.number.toString() == q
        }
    }

    val lastReadChips = remember(recentReads, currentPlanMadaniPage, quranIndex) {
        if (recentReads.isNotEmpty()) {
            recentReads.take(4)
        } else {
            val safePage = currentPlanMadaniPage.coerceIn(1, 604)
            val currentSurah = quranIndex?.surahsOnPage(safePage)?.firstOrNull() ?: 1
            val info = allSurahs.firstOrNull { it.number == currentSurah }
            listOf(
                RecentReadEntry(safePage, currentSurah, info?.englishName ?: "Al-Fatihah"),
                RecentReadEntry(1, 1, "Al-Fatihah"),
                RecentReadEntry(293, 18, "Al-Kahf")
            ).distinctBy { it.surahNumber }
        }
    }

    val quickLinks = remember {
        listOf(
            "AL-MULK" to 562,
            "AL-KAHF" to 293,
            "AYATUL KURSI" to 42,
            "YASEEN" to 440,
            "AL-FATIHAH" to 1
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .testTag("quran_mushaf_hub_screen")
    ) {
        // Emerald Top Header matching Screenshot 4
        Surface(color = DeepEmerald, contentColor = Color.White) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("mushaf_hub_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White
                    )
                }

                Text(
                    text = IslamicToolsStrings.alQuranHeader(language),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                IconButton(
                    onClick = { showSearch = !showSearch },
                    modifier = Modifier.testTag("mushaf_hub_search_toggle")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = "Search",
                        tint = Color.White
                    )
                }

                IconButton(
                    onClick = onOpenBookmarks,
                    modifier = Modifier.testTag("mushaf_hub_bookmarks_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Bookmark,
                        contentDescription = IslamicToolsStrings.bookmarksTitle(language),
                        tint = Color.White
                    )
                }
            }
        }

        if (showSearch) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(IslamicToolsStrings.searchSurahOrJuz(language)) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear")
                        }
                    }
                },
                singleLine = true,
                shape = CircleShape,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = DeepEmerald,
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .testTag("mushaf_hub_search_input")
            )
        }

        // Last Read Section
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 14.dp, bottom = 6.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = IslamicToolsStrings.lastRead(language),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onBackground
                )
                if (bookmarks.isNotEmpty()) {
                    Text(
                        text = "${IslamicToolsStrings.bookmarksTitle(language)} (${bookmarks.size})",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = DeepEmerald,
                        modifier = Modifier
                            .clickable(onClick = onOpenBookmarks)
                            .padding(vertical = 4.dp, horizontal = 6.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                lastReadChips.forEach { entry ->
                    Surface(
                        onClick = { onOpenPage(entry.madaniPage) },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MenuBook,
                                contentDescription = null,
                                tint = DeepEmerald,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "${entry.surahNumber}. ${entry.surahEnglishName.uppercase()}",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 0.3.sp
                                ),
                                color = DeepEmerald
                            )
                        }
                    }
                }
            }
        }

        // Quick Links Section
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp, bottom = 12.dp)
        ) {
            Text(
                text = IslamicToolsStrings.quickLinks(language),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                quickLinks.forEach { (label, startPage) ->
                    Surface(
                        onClick = { onOpenPage(startPage) },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = DeepEmerald
                            )
                        }
                    }
                }
            }
        }

        // Surah / Juz Segmented Tabs matching Screenshot 4
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth()) {
                val tabs = listOf(
                    IslamicToolsStrings.tabSurah(language),
                    IslamicToolsStrings.tabJuz(language)
                )
                tabs.forEachIndexed { idx, label ->
                    val selected = selectedTab == idx
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clickable { selectedTab = idx }
                            .testTag("mushaf_hub_tab_$idx"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (selected) DeepEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 10.dp)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.75f)
                                .height(3.dp)
                                .clip(RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp))
                                .background(if (selected) DeepEmerald else Color.Transparent)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        if (selectedTab == 0) {
            LazyColumn(
                contentPadding = PaddingValues(vertical = 4.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                items(filteredSurahs, key = { it.number }) { surah ->
                    val startPage = remember(surah.number, quranIndex) {
                        quranIndex?.startPageForSurah(surah.number) ?: surah.startPage
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 64.dp)
                            .clickable { onOpenPage(startPage) }
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                            .testTag("mushaf_hub_surah_${surah.number}"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Octagonal Islamic Star Badge
                        StarNumberBadge(number = surah.number)
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = surah.englishName,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = DeepEmerald,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Page $startPage",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = surah.arabicName,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                                color = DeepEmerald
                            )
                            val startJuz = remember(startPage, quranIndex) {
                                quranIndex?.juzForPage(startPage) ?: (((startPage - 1) / 20) + 1).coerceIn(1, 30)
                            }
                            Text(
                                text = "${IslamicToolsStrings.tabJuz(language)} $startJuz",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }
        } else {
            val juzList = remember { (1..30).toList() }
            LazyColumn(
                contentPadding = PaddingValues(vertical = 4.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                items(juzList, key = { it }) { juzNum ->
                    val startPage = remember(juzNum, quranIndex) {
                        quranIndex?.startPageForJuz(juzNum) ?: ((juzNum - 1) * 20 + 1).coerceIn(1, 604)
                    }
                    val firstSurahNum = remember(startPage, quranIndex) {
                        quranIndex?.surahsOnPage(startPage)?.firstOrNull() ?: 1
                    }
                    val firstSurah = remember(firstSurahNum) {
                        allSurahs.firstOrNull { it.number == firstSurahNum }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 64.dp)
                            .clickable { onOpenPage(startPage) }
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                            .testTag("mushaf_hub_juz_$juzNum"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StarNumberBadge(number = juzNum)
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${IslamicToolsStrings.tabJuz(language)} $juzNum",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = DeepEmerald
                            )
                            Text(
                                text = "${firstSurah?.englishName ?: ""} • Page $startPage",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = firstSurah?.arabicName ?: "",
                            style = MaterialTheme.typography.titleMedium,
                            color = DeepEmerald
                        )
                    }
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun StarNumberBadge(number: Int) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(38.dp)
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(DeepEmerald.copy(alpha = 0.16f))
        )
        Box(
            modifier = Modifier
                .size(28.dp)
                .rotate(45f)
                .clip(RoundedCornerShape(5.dp))
                .background(DeepEmerald.copy(alpha = 0.16f))
        )
        Text(
            text = number.toString(),
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = DeepEmerald
        )
    }
}
