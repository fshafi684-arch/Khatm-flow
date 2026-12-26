package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.example.ui.theme.BrushedGold
import com.example.ui.theme.DeepEmerald

private data class PastelCardTheme(
    val startColor: Color,
    val endColor: Color,
    val titleColor: Color,
    val badgeBg: Color,
    val badgeFg: Color
)

private fun pastelThemeFor(category: DuaCategory): PastelCardTheme = when (category) {
    DuaCategory.MORNING_EVENING -> PastelCardTheme(
        startColor = Color(0xFFFFE5D0),
        endColor = Color(0xFFFFCAA6),
        titleColor = Color(0xFF4A2511),
        badgeBg = Color.White.copy(alpha = 0.65f),
        badgeFg = Color(0xFF7A3B17)
    )
    DuaCategory.SALAH -> PastelCardTheme(
        startColor = Color(0xFF333B70),
        endColor = Color(0xFF1F244D),
        titleColor = Color.White,
        badgeBg = Color.White.copy(alpha = 0.18f),
        badgeFg = Color.White
    )
    DuaCategory.HOME_FAMILY -> PastelCardTheme(
        startColor = Color(0xFFDCEFD8),
        endColor = Color(0xFFBCDDB7),
        titleColor = Color(0xFF1D4422),
        badgeBg = Color.White.copy(alpha = 0.65f),
        badgeFg = Color(0xFF1D4422)
    )
    DuaCategory.FOOD_DRINK -> PastelCardTheme(
        startColor = Color(0xFFFFEBD6),
        endColor = Color(0xFFFCD2AD),
        titleColor = Color(0xFF5D2F10),
        badgeBg = Color.White.copy(alpha = 0.65f),
        badgeFg = Color(0xFF7C3F14)
    )
    DuaCategory.GOOD_ETIQUETTE -> PastelCardTheme(
        startColor = Color(0xFFD9EEFF),
        endColor = Color(0xFFB5DCFF),
        titleColor = Color(0xFF0E3A5E),
        badgeBg = Color.White.copy(alpha = 0.65f),
        badgeFg = Color(0xFF0E3A5E)
    )
    DuaCategory.PRAISING_ALLAH -> PastelCardTheme(
        startColor = Color(0xFFECE3FF),
        endColor = Color(0xFFD3C2FA),
        titleColor = Color(0xFF371C6E),
        badgeBg = Color.White.copy(alpha = 0.68f),
        badgeFg = Color(0xFF371C6E)
    )
    DuaCategory.TRAVEL -> PastelCardTheme(
        startColor = Color(0xFFE2E7EE),
        endColor = Color(0xFFC8D2DE),
        titleColor = Color(0xFF233040),
        badgeBg = Color.White.copy(alpha = 0.65f),
        badgeFg = Color(0xFF233040)
    )
    DuaCategory.JOY_DISTRESS -> PastelCardTheme(
        startColor = Color(0xFFFFF3C4),
        endColor = Color(0xFFFDE28A),
        titleColor = Color(0xFF543C00),
        badgeBg = Color.White.copy(alpha = 0.65f),
        badgeFg = Color(0xFF543C00)
    )
    DuaCategory.NATURE -> PastelCardTheme(
        startColor = Color(0xFFD3F4F6),
        endColor = Color(0xFFA7E3EA),
        titleColor = Color(0xFF09424B),
        badgeBg = Color.White.copy(alpha = 0.65f),
        badgeFg = Color(0xFF09424B)
    )
    DuaCategory.SICKNESS_DEATH -> PastelCardTheme(
        startColor = Color(0xFFFCE0E6),
        endColor = Color(0xFFF5BAC8),
        titleColor = Color(0xFF5F182A),
        badgeBg = Color.White.copy(alpha = 0.65f),
        badgeFg = Color(0xFF5F182A)
    )
    DuaCategory.HAJJ_UMRAH -> PastelCardTheme(
        startColor = Color(0xFFF2E6D2),
        endColor = Color(0xFFDEC8A8),
        titleColor = Color(0xFF3C2D1B),
        badgeBg = Color.White.copy(alpha = 0.68f),
        badgeFg = Color(0xFF3C2D1B)
    )
}

/**
 * Pastel Illustrated Dua & Dhikr Library matching Reference 5:
 * - Deep teal-emerald header with search toggle and saved count
 * - Pill segmented toggle ("Main" / "Saved")
 * - Mixed full-width & 2-column pastel cards with flat right-aligned vector illustrations
 * - Preserves full Arabic/transliteration/Amharic/English list, copy, bookmark, and tap counters
 */
@Composable
fun DuaDhikrScreen(
    language: AppLanguage,
    bookmarkedIds: Set<String>,
    onToggleBookmark: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var searchVisible by remember { mutableStateOf(false) }
    var selectedCategory by remember { mutableStateOf<DuaCategory?>(null) }
    var showBookmarksOnly by remember { mutableStateOf(false) }
    val dhikrCounts = remember { mutableStateMapOf<String, Int>() }
    val context = LocalContext.current

    BackHandler {
        when {
            selectedCategory != null -> selectedCategory = null
            searchVisible -> {
                searchQuery = ""
                searchVisible = false
            }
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
        // Deep Teal-Emerald Header
        Surface(color = DeepEmerald, contentColor = Color.White, shadowElevation = 2.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 58.dp)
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
                    text = selectedCategory?.localizedTitle(language)
                        ?: IslamicToolsStrings.duaDhikrHeader(language),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                IconButton(
                    onClick = {
                        searchVisible = !searchVisible
                        if (!searchVisible) searchQuery = ""
                    },
                    modifier = Modifier.testTag("dua_search_toggle_button")
                ) {
                    Icon(
                        imageVector = if (searchVisible) Icons.Filled.Close else Icons.Filled.Search,
                        contentDescription = "Search duas",
                        tint = Color.White
                    )
                }
            }
        }

        // Collapsible Search Bar
        AnimatedVisibility(visible = searchVisible || searchQuery.isNotBlank()) {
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
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .testTag("dua_search_input")
            )
        }

        // Pill Segmented Toggle ("Main" / "Saved") matching Reference 5
        if (selectedCategory == null && searchQuery.isBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(4.dp)) {
                        DuaSegmentPill(
                            label = IslamicToolsStrings.duaTabMain(language),
                            selected = !showBookmarksOnly,
                            onClick = { showBookmarksOnly = false },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("dua_tab_main")
                        )
                        DuaSegmentPill(
                            label = "${IslamicToolsStrings.duaTabSaved(language)} (${bookmarkedIds.size})",
                            selected = showBookmarksOnly,
                            onClick = { showBookmarksOnly = true },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("dua_tab_saved")
                        )
                    }
                }
            }
        }

        Crossfade(
            targetState = isListMode,
            modifier = Modifier.weight(1f),
            label = "dua_view_mode"
        ) { showList ->
            if (!showList) {
                // Mixed Full-Width & 2-Column Pastel Illustrated Cards (Reference 5)
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    // Row 1: Full-width Morning & Evening
                    item {
                        PastelDuaCategoryCard(
                            category = DuaCategory.MORNING_EVENING,
                            language = language,
                            isWide = true,
                            onClick = { selectedCategory = DuaCategory.MORNING_EVENING }
                        )
                    }
                    // Row 2: Salah | Home & Family
                    item {
                        DuaCategoryRowPair(
                            left = DuaCategory.SALAH,
                            right = DuaCategory.HOME_FAMILY,
                            language = language,
                            onSelect = { selectedCategory = it }
                        )
                    }
                    // Row 3: Food & Drink | Good Etiquette
                    item {
                        DuaCategoryRowPair(
                            left = DuaCategory.FOOD_DRINK,
                            right = DuaCategory.GOOD_ETIQUETTE,
                            language = language,
                            onSelect = { selectedCategory = it }
                        )
                    }
                    // Row 4: Full-width Praising Allah
                    item {
                        PastelDuaCategoryCard(
                            category = DuaCategory.PRAISING_ALLAH,
                            language = language,
                            isWide = true,
                            onClick = { selectedCategory = DuaCategory.PRAISING_ALLAH }
                        )
                    }
                    // Row 5: Travel | Joy & Distress
                    item {
                        DuaCategoryRowPair(
                            left = DuaCategory.TRAVEL,
                            right = DuaCategory.JOY_DISTRESS,
                            language = language,
                            onSelect = { selectedCategory = it }
                        )
                    }
                    // Row 6: Nature | Sickness & Death
                    item {
                        DuaCategoryRowPair(
                            left = DuaCategory.NATURE,
                            right = DuaCategory.SICKNESS_DEATH,
                            language = language,
                            onSelect = { selectedCategory = it }
                        )
                    }
                    // Row 7: Full-width Hajj & Umrah
                    item {
                        PastelDuaCategoryCard(
                            category = DuaCategory.HAJJ_UMRAH,
                            language = language,
                            isWide = true,
                            onClick = { selectedCategory = DuaCategory.HAJJ_UMRAH }
                        )
                    }
                    item { Spacer(modifier = Modifier.height(16.dp)) }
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
                                IslamicToolsStrings.duaNoSavedHint(language)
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
                                onIncrementCount = { dhikrCounts[item.id] = currentCount + 1 },
                                onResetCount = { dhikrCounts[item.id] = 0 },
                                onToggleBookmark = { onToggleBookmark(item.id) },
                                onCopy = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    val copyText = "${item.arabic}\n\n${item.transliteration}\n\n${item.localizedMeaning(language)}\n(${item.reference})"
                                    cm.setPrimaryClip(ClipData.newPlainText(item.titleEn, copyText))
                                    onShowMessage(IslamicToolsStrings.copiedToast(language))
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
private fun DuaSegmentPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = CircleShape,
        color = if (selected) DeepEmerald else Color.Transparent,
        modifier = modifier
            .heightIn(min = 44.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DuaCategoryRowPair(
    left: DuaCategory,
    right: DuaCategory,
    language: AppLanguage,
    onSelect: (DuaCategory) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        PastelDuaCategoryCard(
            category = left,
            language = language,
            isWide = false,
            onClick = { onSelect(left) },
            modifier = Modifier.weight(1f)
        )
        PastelDuaCategoryCard(
            category = right,
            language = language,
            isWide = false,
            onClick = { onSelect(right) },
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun PastelDuaCategoryCard(
    category: DuaCategory,
    language: AppLanguage,
    isWide: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val theme = remember(category) { pastelThemeFor(category) }
    val count = remember(category) { DuaDhikrCatalog.itemsForCategory(category).size }

    Surface(
        shape = RoundedCornerShape(22.dp),
        shadowElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .height(if (isWide) 114.dp else 124.dp)
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .testTag("dua_category_${category.id}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.linearGradient(listOf(theme.startColor, theme.endColor)))
        ) {
            // Flat vector illustration anchored on the right edge
            DuaFlatIllustration(
                category = category,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(if (isWide) 116.dp else 82.dp)
                    .padding(end = if (isWide) 8.dp else 2.dp, bottom = 0.dp)
            )

            Column(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .fillMaxWidth(if (isWide) 0.65f else 0.90f)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = theme.badgeBg
                ) {
                    Text(
                        text = "$count",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = theme.badgeFg,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
                Text(
                    text = category.localizedTitle(language),
                    style = if (isWide) {
                        MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                    } else {
                        MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                    },
                    color = theme.titleColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = if (isWide) 22.sp else 18.sp
                )
            }
        }
    }
}

@Composable
private fun DuaFlatIllustration(category: DuaCategory, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        when (category) {
            DuaCategory.MORNING_EVENING -> {
                // Soft sunrise sun + layered rolling hills
                drawCircle(
                    color = Color(0xFFFFB74D).copy(alpha = 0.9f),
                    radius = w * 0.24f,
                    center = Offset(w * 0.56f, h * 0.52f)
                )
                val hill1 = Path().apply {
                    moveTo(0f, h)
                    quadraticTo(w * 0.35f, h * 0.58f, w * 0.72f, h * 0.85f)
                    lineTo(w, h * 0.72f)
                    lineTo(w, h)
                    close()
                }
                drawPath(hill1, color = Color(0xFFE08B55).copy(alpha = 0.55f))
                val hill2 = Path().apply {
                    moveTo(w * 0.20f, h)
                    quadraticTo(w * 0.65f, h * 0.68f, w, h * 0.86f)
                    lineTo(w, h)
                    close()
                }
                drawPath(hill2, color = Color(0xFFB55D30).copy(alpha = 0.55f))
            }
            DuaCategory.SALAH -> {
                // Crescent moon + stars + mosque dome silhouette
                drawCircle(color = Color(0xFFFFE082), radius = w * 0.16f, center = Offset(w * 0.66f, h * 0.26f))
                drawCircle(color = Color(0xFF28305E), radius = w * 0.135f, center = Offset(w * 0.72f, h * 0.23f))
                drawCircle(color = Color.White.copy(alpha = 0.8f), radius = 3f, center = Offset(w * 0.36f, h * 0.24f))
                drawCircle(color = Color.White.copy(alpha = 0.7f), radius = 2.5f, center = Offset(w * 0.24f, h * 0.42f))
                drawCircle(
                    color = Color(0xFF535D9B).copy(alpha = 0.75f),
                    radius = w * 0.28f,
                    center = Offset(w * 0.58f, h * 0.96f)
                )
            }
            DuaCategory.HOME_FAMILY -> {
                // Cozy flat house silhouette
                val roof = Path().apply {
                    moveTo(w * 0.22f, h * 0.56f)
                    lineTo(w * 0.58f, h * 0.28f)
                    lineTo(w * 0.94f, h * 0.56f)
                    close()
                }
                drawPath(roof, color = Color(0xFF3E7A45).copy(alpha = 0.65f))
                drawRect(
                    color = Color(0xFF66A56C).copy(alpha = 0.7f),
                    topLeft = Offset(w * 0.30f, h * 0.55f),
                    size = Size(w * 0.56f, h * 0.45f)
                )
                drawRoundRect(
                    color = Color(0xFFFFF3C4).copy(alpha = 0.85f),
                    topLeft = Offset(w * 0.50f, h * 0.72f),
                    size = Size(w * 0.16f, h * 0.28f),
                    cornerRadius = CornerRadius(8f, 8f)
                )
            }
            DuaCategory.FOOD_DRINK -> {
                // Warm bowl + steam curls
                drawArc(
                    color = Color(0xFFD98245).copy(alpha = 0.75f),
                    startAngle = 0f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = Offset(w * 0.18f, h * 0.44f),
                    size = Size(w * 0.68f, h * 0.72f)
                )
                drawLine(
                    color = Color(0xFFB56028).copy(alpha = 0.55f),
                    start = Offset(w * 0.42f, h * 0.34f),
                    end = Offset(w * 0.44f, h * 0.54f),
                    strokeWidth = 3.dp.toPx()
                )
                drawLine(
                    color = Color(0xFFB56028).copy(alpha = 0.55f),
                    start = Offset(w * 0.60f, h * 0.28f),
                    end = Offset(w * 0.58f, h * 0.50f),
                    strokeWidth = 3.dp.toPx()
                )
            }
            DuaCategory.GOOD_ETIQUETTE -> {
                // Overlapping serene halo circles
                drawCircle(color = Color(0xFF4FA8E8).copy(alpha = 0.42f), radius = w * 0.30f, center = Offset(w * 0.68f, h * 0.70f))
                drawCircle(color = Color(0xFF1F7DC0).copy(alpha = 0.42f), radius = w * 0.19f, center = Offset(w * 0.48f, h * 0.76f))
                drawCircle(color = Color.White.copy(alpha = 0.55f), radius = w * 0.10f, center = Offset(w * 0.68f, h * 0.42f))
            }
            DuaCategory.PRAISING_ALLAH -> {
                // Eight-pointed Islamic star rosette
                val cx = w * 0.56f
                val cy = h * 0.52f
                val star = Path().apply {
                    for (i in 0 until 16) {
                        val r = if (i % 2 == 0) w * 0.36f else w * 0.18f
                        val ang = (i * 22.5) * Math.PI / 180.0
                        val px = cx + (r * kotlin.math.cos(ang)).toFloat()
                        val py = cy + (r * kotlin.math.sin(ang)).toFloat()
                        if (i == 0) moveTo(px, py) else lineTo(px, py)
                    }
                    close()
                }
                drawPath(star, color = Color(0xFF7B4EC9).copy(alpha = 0.38f))
                drawCircle(color = Color(0xFF5D34A8).copy(alpha = 0.28f), radius = w * 0.13f, center = Offset(cx, cy))
            }
            DuaCategory.TRAVEL -> {
                // Winding path + mountain peaks
                val m1 = Path().apply {
                    moveTo(w * 0.10f, h)
                    lineTo(w * 0.50f, h * 0.44f)
                    lineTo(w * 0.90f, h)
                    close()
                }
                drawPath(m1, color = Color(0xFF60748E).copy(alpha = 0.45f))
                val m2 = Path().apply {
                    moveTo(w * 0.36f, h)
                    lineTo(w * 0.76f, h * 0.54f)
                    lineTo(w, h)
                    close()
                }
                drawPath(m2, color = Color(0xFF3E4F66).copy(alpha = 0.55f))
            }
            DuaCategory.JOY_DISTRESS -> {
                // Radiant warm sun ring
                drawCircle(color = Color(0xFFF5B700).copy(alpha = 0.48f), radius = w * 0.32f, center = Offset(w * 0.68f, h * 0.64f))
                drawCircle(color = Color(0xFFF5B700).copy(alpha = 0.35f), radius = w * 0.44f, center = Offset(w * 0.68f, h * 0.64f), style = Stroke(width = 3.dp.toPx()))
            }
            DuaCategory.NATURE -> {
                // Soft leaf + water waves
                val leaf = Path().apply {
                    moveTo(w * 0.34f, h * 0.92f)
                    quadraticTo(w * 0.26f, h * 0.36f, w * 0.80f, h * 0.30f)
                    quadraticTo(w * 0.88f, h * 0.82f, w * 0.34f, h * 0.92f)
                    close()
                }
                drawPath(leaf, color = Color(0xFF1A96A8).copy(alpha = 0.45f))
                drawLine(color = Color.White.copy(alpha = 0.7f), start = Offset(w * 0.34f, h * 0.90f), end = Offset(w * 0.72f, h * 0.40f), strokeWidth = 2.dp.toPx())
            }
            DuaCategory.SICKNESS_DEATH -> {
                // Gentle heart halo
                val heart = Path().apply {
                    moveTo(w * 0.58f, h * 0.88f)
                    cubicTo(w * 0.14f, h * 0.64f, w * 0.26f, h * 0.24f, w * 0.58f, h * 0.48f)
                    cubicTo(w * 0.90f, h * 0.24f, w * 1.02f, h * 0.64f, w * 0.58f, h * 0.88f)
                    close()
                }
                drawPath(heart, color = Color(0xFFD65A7A).copy(alpha = 0.48f))
            }
            DuaCategory.HAJJ_UMRAH -> {
                // Minimalist Kaaba silhouette with gold kiswah band
                drawRoundRect(
                    color = Color(0xFF28221D).copy(alpha = 0.82f),
                    topLeft = Offset(w * 0.30f, h * 0.36f),
                    size = Size(w * 0.48f, h * 0.64f),
                    cornerRadius = CornerRadius(6f, 6f)
                )
                drawRect(
                    color = BrushedGold,
                    topLeft = Offset(w * 0.30f, h * 0.52f),
                    size = Size(w * 0.48f, h * 0.10f)
                )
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
