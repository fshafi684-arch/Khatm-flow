package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.Park
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DuaCategory
import com.example.data.DuaDhikrCatalog
import com.example.data.DuaItem
import com.example.model.AppLanguage
import com.example.ui.theme.DeepEmerald

@Composable
fun DuaDhikrScreen(
    language: AppLanguage,
    bookmarkedIds: Set<String>,
    onToggleBookmark: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<DuaCategory?>(null) }
    var showBookmarksOnly by remember { mutableStateOf(false) }
    val dhikrCounts = remember { mutableStateMapOf<String, Int>() }
    val context = LocalContext.current

    BackHandler {
        when {
            selectedCategory != null -> selectedCategory = null
            showBookmarksOnly -> showBookmarksOnly = false
            else -> onDismiss()
        }
    }

    val isListMode = selectedCategory != null || showBookmarksOnly || searchQuery.isNotBlank()
    val filteredItems = remember(selectedCategory, showBookmarksOnly, searchQuery, bookmarkedIds) {
        val base = when {
            searchQuery.isNotBlank() -> DuaDhikrCatalog.search(searchQuery)
            selectedCategory != null -> DuaDhikrCatalog.itemsForCategory(selectedCategory!!)
            else -> DuaDhikrCatalog.items
        }
        if (showBookmarksOnly) base.filter { it.id in bookmarkedIds } else base
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .testTag("dua_dhikr_screen")
    ) {
        // Emerald Top Bar matching Screenshot 7
        Surface(color = DeepEmerald, contentColor = Color.White) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        when {
                            selectedCategory != null -> selectedCategory = null
                            showBookmarksOnly -> showBookmarksOnly = false
                            else -> onDismiss()
                        }
                    },
                    modifier = Modifier.testTag("dua_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White
                    )
                }

                Text(
                    text = when {
                        showBookmarksOnly -> IslamicToolsStrings.bookmarksTitle(language)
                        selectedCategory != null -> selectedCategory!!.localizedTitle(language)
                        else -> IslamicToolsStrings.duaDhikrHeader(language)
                    },
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                IconButton(
                    onClick = { showBookmarksOnly = !showBookmarksOnly },
                    modifier = Modifier.testTag("dua_bookmarks_filter_button")
                ) {
                    Icon(
                        imageVector = if (showBookmarksOnly) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                        contentDescription = IslamicToolsStrings.bookmarksTitle(language),
                        tint = Color.White
                    )
                }
            }
        }

        // Pill Search Bar matching Screenshot 7
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = {
                Text(
                    text = IslamicToolsStrings.duaSearchPlaceholder(language),
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Filled.Close, contentDescription = "Clear search")
                    }
                }
            },
            singleLine = true,
            shape = CircleShape,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                focusedBorderColor = DeepEmerald,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .testTag("dua_search_input")
        )

        Crossfade(
            targetState = isListMode,
            modifier = Modifier.weight(1f),
            label = "dua_view_mode"
        ) { showList ->
            if (!showList) {
                // 3-Column Colorful Category Grid matching Screenshot 7
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(DuaCategory.entries, key = { it.id }) { category ->
                        val count = remember(category) { DuaDhikrCatalog.itemsForCategory(category).size }
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { selectedCategory = category }
                                .padding(bottom = 4.dp)
                                .testTag("dua_category_${category.id}")
                        ) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = Color(category.bgColorHex),
                                shadowElevation = 1.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1f)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = iconForDuaCategory(category),
                                        contentDescription = category.localizedTitle(language),
                                        tint = Color(category.accentHex),
                                        modifier = Modifier.size(44.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = category.localizedTitle(language),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onBackground,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "$count",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                if (filteredItems.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (showBookmarksOnly) {
                                if (language == AppLanguage.AMHARIC) "ምንም የተቀመጠ ዱዓ የለም።" else "No bookmarked duas yet."
                            } else {
                                if (language == AppLanguage.AMHARIC) "ምንም ውጤት አልተገኘም።" else "No matching duas found."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filteredItems, key = { it.id }) { item ->
                            val currentCount = dhikrCounts[item.id] ?: 0
                            DuaItemCard(
                                item = item,
                                language = language,
                                isBookmarked = item.id in bookmarkedIds,
                                count = currentCount,
                                onIncrementCount = {
                                    dhikrCounts[item.id] = currentCount + 1
                                },
                                onResetCount = { dhikrCounts[item.id] = 0 },
                                onToggleBookmark = { onToggleBookmark(item.id) },
                                onCopy = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    val copyText = "${item.arabic}\n\n${item.transliteration}\n\n${item.localizedMeaning(language)}\n(${item.reference})"
                                    cm.setPrimaryClip(ClipData.newPlainText(item.titleEn, copyText))
                                    onShowMessage(
                                        if (language == AppLanguage.AMHARIC) "ዱዓው ተቀድቷል" else "Dua copied"
                                    )
                                }
                            )
                        }
                        item { Spacer(modifier = Modifier.height(16.dp)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun DuaItemCard(
    item: DuaItem,
    language: AppLanguage,
    isBookmarked: Boolean,
    count: Int,
    onIncrementCount: () -> Unit,
    onResetCount: () -> Unit,
    onToggleBookmark: () -> Unit,
    onCopy: () -> Unit
) {
    val reachedTarget = count >= item.targetCount
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (reachedTarget && count > 0) 1.5.dp else 1.dp,
            color = if (reachedTarget && count > 0) DeepEmerald else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dua_card_${item.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.localizedTitle(language),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = item.reference,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(onClick = onCopy) {
                    Icon(
                        imageVector = Icons.Filled.ContentCopy,
                        contentDescription = "Copy dua",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(onClick = onToggleBookmark) {
                    Icon(
                        imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                        contentDescription = "Toggle bookmark",
                        tint = if (isBookmarked) DeepEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = item.arabic,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        lineHeight = 38.sp,
                        fontSize = 23.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.End,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                )
            }

            Text(
                text = item.transliteration,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text(
                text = item.localizedMeaning(language),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            // Interactive Dhikr Tap Counter
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onIncrementCount,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (reachedTarget) DeepEmerald else MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("dua_counter_btn_${item.id}")
                ) {
                    Text(
                        text = "$count / ${item.targetCount}",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }

                if (count > 0) {
                    IconButton(onClick = onResetCount) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Reset counter",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

private fun iconForDuaCategory(category: DuaCategory): ImageVector = when (category) {
    DuaCategory.MORNING_EVENING -> Icons.Filled.WbSunny
    DuaCategory.SALAH -> Icons.Filled.SelfImprovement
    DuaCategory.HOME_FAMILY -> Icons.Filled.Home
    DuaCategory.FOOD_DRINK -> Icons.Filled.Restaurant
    DuaCategory.GOOD_ETIQUETTE -> Icons.Filled.VolunteerActivism
    DuaCategory.PRAISING_ALLAH -> Icons.Filled.Star
    DuaCategory.TRAVEL -> Icons.Filled.DirectionsCar
    DuaCategory.JOY_DISTRESS -> Icons.Filled.EmojiEmotions
    DuaCategory.NATURE -> Icons.Filled.Park
    DuaCategory.SICKNESS_DEATH -> Icons.Filled.LocalHospital
    DuaCategory.HAJJ_UMRAH -> Icons.Filled.Mosque
}
