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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.domain.DateHelper
import com.example.domain.PrayerCountdownHelper
import com.example.domain.PrayerTimesHelper
import com.example.model.AppLanguage
import com.example.model.PrayerSlot
import com.example.model.PrayerTimesCache
import com.example.ui.theme.BrushedGold
import com.example.ui.theme.DeepEmerald
import com.example.ui.theme.DeepEmeraldDark
import com.example.ui.theme.DeepTealTop
import com.example.ui.theme.NightSoftGold
import com.example.ui.theme.PlayfairDisplayFontFamily
import kotlinx.coroutines.delay
import java.util.Calendar
import java.util.Locale

@Composable
fun rememberCurrentTickMillis(): Long {
    var tick by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1_000L)
            tick = System.currentTimeMillis()
        }
    }
    return tick
}

@Composable
fun DashboardCurvedPrayerHero(
    appLanguage: AppLanguage,
    effectiveDateIso: String,
    hijriDateText: String,
    simulatedDayOffset: Int,
    prayerTimes: PrayerTimesCache,
    unreadNotificationsCount: Int,
    onOpenNotifications: () -> Unit,
    onOpenLanguageSelector: () -> Unit,
    onOpenSettings: () -> Unit,
    onRequestResetPlan: () -> Unit,
    onOpenPrayerTimesSettings: () -> Unit,
    onSelectPrayerSlot: (PrayerSlot) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val tickMillis = rememberCurrentTickMillis()
    val cal = remember(tickMillis) {
        Calendar.getInstance().apply { timeInMillis = tickMillis }
    }
    val liveCountdown = remember(prayerTimes.timings24h, tickMillis / 1000L) {
        PrayerCountdownHelper.computeLiveCountdown(
            timings24h = prayerTimes.timings24h,
            hourOfDay = cal.get(Calendar.HOUR_OF_DAY),
            minute = cal.get(Calendar.MINUTE),
            second = cal.get(Calendar.SECOND)
        )
    }
    val gregorianLabel = remember(effectiveDateIso) {
        DateHelper.formatDisplayDate(effectiveDateIso)
    }
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_hero_mosque_teal_1798284602189)
    } else {
        null
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("dashboard_hero_header"),
        shape = RoundedCornerShape(bottomStart = 30.dp, bottomEnd = 30.dp),
        color = DeepEmeraldDark,
        shadowElevation = 4.dp
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Subtle generated mosque silhouette backdrop
            AsyncImage(
                model = R.drawable.img_hero_mosque_teal_1798284602189,
                contentDescription = null,
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .matchParentSize()
                    .alpha(0.50f)
            )
            // Deep teal atmospheric gradient overlay for crisp text legibility
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                DeepTealTop.copy(alpha = 0.80f),
                                DeepEmerald.copy(alpha = 0.72f),
                                DeepEmeraldDark.copy(alpha = 0.90f)
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Top Brand + Compact Actions Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(15.dp),
                            color = Color.White.copy(alpha = 0.16f)
                        ) {
                            Box(
                                modifier = Modifier.size(36.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.MenuBook,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Column {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = "KhatmFlow",
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontFamily = PlayfairDisplayFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 22.sp,
                                        lineHeight = 26.sp,
                                        letterSpacing = 0.1.sp
                                    ),
                                    color = Color.White,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Clip
                                )
                            }
                            Text(
                                text = prayerTimes.locationLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.82f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onOpenNotifications,
                            modifier = Modifier.testTag("dashboard_notifications_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Notifications,
                                    contentDescription = "Notifications",
                                    tint = Color.White
                                )
                                if (unreadNotificationsCount > 0) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .size(9.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFFFF6B57))
                                    )
                                }
                            }
                        }
                        IconButton(
                            onClick = onOpenLanguageSelector,
                            modifier = Modifier.testTag("dashboard_language_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Translate,
                                contentDescription = strings.cdLanguage,
                                tint = Color.White
                            )
                        }
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier.testTag("settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Settings,
                                contentDescription = strings.cdSettings,
                                tint = Color.White.copy(alpha = 0.92f)
                            )
                        }
                        IconButton(
                            onClick = onRequestResetPlan,
                            modifier = Modifier.testTag("reset_plan_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.RestartAlt,
                                contentDescription = strings.actionResetPlan,
                                tint = Color.White.copy(alpha = 0.86f)
                            )
                        }
                    }
                }

                // Translucent Inner Live Clock & Date Card (BekalIslam-inspired)
                Surface(
                    shape = RoundedCornerShape(25.dp),
                    color = Color.Black.copy(alpha = 0.22f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenPrayerTimesSettings)
                        .testTag("hero_live_clock_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = gregorianLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.88f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (simulatedDayOffset > 0) "$hijriDateText • +${simulatedDayOffset}d" else hijriDateText,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = NightSoftGold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Row(
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = PrayerTimesHelper.formatTo12HourNoPeriod(liveCountdown.clockHhMm),
                                    style = MaterialTheme.typography.displayLarge.copy(
                                        fontSize = 46.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.sp,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = Color.White
                                )
                                Text(
                                    text = ":${liveCountdown.clockSeconds}",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Medium,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = Color.White.copy(alpha = 0.72f),
                                    modifier = Modifier.padding(bottom = 8.dp)
                                )
                            }
                        }

                        val nextPrayerName = IslamicToolsStrings.prayerWordLabel(
                            appLanguage,
                            liveCountdown.nextPrayer.name
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.White.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = IslamicToolsStrings.countdownUntil(
                                    appLanguage,
                                    nextPrayerName,
                                    liveCountdown.formattedDelta()
                                ),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Medium,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = Color.White.copy(alpha = 0.96f),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // 5-Prayer Horizontal Icon Strip (active next prayer glows warm gold)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp, bottom = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    PrayerSlot.entries.forEach { slot ->
                        val isNext = slot == liveCountdown.nextPrayer
                        val rawTime = prayerTimes.timings24h[slot] ?: "--:--"
                        val shortTime = if (rawTime == "--:--") {
                            rawTime
                        } else {
                            PrayerTimesHelper.formatTo12HourNoPeriod(rawTime)
                        }
                        val icon = when (slot) {
                            PrayerSlot.FAJR -> Icons.Filled.WbTwilight
                            PrayerSlot.DHUHR -> Icons.Filled.WbSunny
                            PrayerSlot.ASR -> Icons.Filled.LightMode
                            PrayerSlot.MAGHRIB -> Icons.Filled.WbTwilight
                            PrayerSlot.ISHA -> Icons.Filled.Bedtime
                        }
                        val tint = if (isNext) NightSoftGold else Color.White.copy(alpha = 0.92f)
                        val labelColor = if (isNext) NightSoftGold else Color.White.copy(alpha = 0.78f)
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (isNext) BrushedGold.copy(alpha = 0.22f) else Color.Transparent
                                )
                                .clickable { onSelectPrayerSlot(slot) }
                                .padding(vertical = 8.dp, horizontal = 2.dp)
                                .testTag("hero_prayer_${slot.name.lowercase(Locale.US)}"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = tint,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = IslamicToolsStrings.prayerWordLabel(appLanguage, slot.name),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (isNext) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = labelColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = shortTime,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (isNext) FontWeight.Bold else FontWeight.Normal,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = tint,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TasbihFeatureBanner(
    language: AppLanguage,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_tasbih_banner_art_1798284602006)
    } else {
        null
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(126.dp)
            .clickable(onClick = onClick)
            .testTag("dashboard_tasbih_banner"),
        shape = RoundedCornerShape(25.dp),
        color = Color(0xFFF3E2AE),
        shadowElevation = 2.dp
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AsyncImage(
                model = R.drawable.img_tasbih_banner_art_1798284602006,
                contentDescription = IslamicToolsStrings.tasbihBannerTitle(language),
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                alignment = Alignment.CenterEnd,
                modifier = Modifier.fillMaxSize()
            )
            // Soft horizontal scrim across left 68% so artwork seam blends seamlessly
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            0.0f to Color(0xFFF5E3A8).copy(alpha = 0.96f),
                            0.46f to Color(0xFFE9D89E).copy(alpha = 0.88f),
                            0.64f to Color(0xFFD6CE9E).copy(alpha = 0.55f),
                            0.82f to Color.Transparent
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(horizontal = 18.dp, vertical = 14.dp)
                    .fillMaxWidth(0.64f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = IslamicToolsStrings.tasbihBannerTag(language),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = Color(0xFF423A1C),
                    maxLines = 1
                )
                Text(
                    text = IslamicToolsStrings.tasbihBannerTitle(language),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        lineHeight = 20.sp
                    ),
                    color = Color(0xFF142426),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xFF142426)
                ) {
                    Text(
                        text = IslamicToolsStrings.tasbihBannerCta(language),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

private data class ToolGridItem(
    val label: String,
    val icon: ImageVector? = null,
    val iconRes: Int? = null,
    val customIcon: (@Composable (Color) -> Unit)? = null,
    val iconTint: Color,
    val badgeBg: Color,
    val testTag: String,
    val badgeCount: Int = 0,
    val onClick: () -> Unit
)

@Composable
fun EnhancedIslamicToolsGrid(
    language: AppLanguage,
    bookmarkCount: Int,
    onOpenQuranHub: () -> Unit,
    onOpenMuslimAi: () -> Unit,
    onOpenQibla: () -> Unit,
    onOpenDuaDhikr: () -> Unit,
    onOpenTasbih: () -> Unit,
    onOpenAsmaulHusna: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenNearbyMosques: () -> Unit,
    modifier: Modifier = Modifier
) {
    val items = listOf(
        ToolGridItem(
            label = IslamicToolsStrings.alQuranHubTitle(language),
            icon = Icons.Filled.MenuBook,
            iconTint = Color(0xFF0B5E54),
            badgeBg = Color(0xFFD9F0EA),
            testTag = "tool_quran_hub",
            onClick = onOpenQuranHub
        ),
        ToolGridItem(
            label = IslamicToolsStrings.muslimAiTitle(language),
            iconRes = R.drawable.ic_muslim_ai_turban,
            iconTint = Color(0xFF6D28D9),
            badgeBg = Color(0xFFEDE9FE),
            testTag = "tool_muslim_ai",
            onClick = onOpenMuslimAi
        ),
        ToolGridItem(
            label = IslamicToolsStrings.qiblaTitle(language),
            icon = Icons.Filled.Explore,
            iconTint = Color(0xFF15803D),
            badgeBg = Color(0xFFDCFCE7),
            testTag = "tool_qibla",
            onClick = onOpenQibla
        ),
        ToolGridItem(
            label = IslamicToolsStrings.duaDhikrTitle(language),
            icon = Icons.Filled.VolunteerActivism,
            iconTint = Color(0xFFC2410C),
            badgeBg = Color(0xFFFFEDD5),
            testTag = "tool_dua_dhikr",
            onClick = onOpenDuaDhikr
        ),
        ToolGridItem(
            label = IslamicToolsStrings.tasbihTitle(language),
            iconRes = R.drawable.ic_tasbih_hanging,
            iconTint = Color(0xFFB45309),
            badgeBg = Color(0xFFFEF3C7),
            testTag = "tool_tasbih",
            onClick = onOpenTasbih
        ),
        ToolGridItem(
            label = IslamicToolsStrings.asmaulHusnaTitle(language),
            customIcon = { tint ->
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        text = "الله",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = com.example.ui.theme.AmiriFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            lineHeight = 22.sp
                        ),
                        color = tint,
                        maxLines = 1,
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                }
            },
            iconTint = Color(0xFF0F766E),
            badgeBg = Color(0xFFCCFBF1),
            testTag = "tool_asmaul_husna",
            onClick = onOpenAsmaulHusna
        ),
        ToolGridItem(
            label = IslamicToolsStrings.bookmarksTitle(language),
            icon = Icons.Filled.Bookmark,
            iconTint = Color(0xFF1D4ED8),
            badgeBg = Color(0xFFDBEAFE),
            testTag = "tool_bookmarks",
            badgeCount = bookmarkCount,
            onClick = onOpenBookmarks
        ),
        ToolGridItem(
            label = IslamicToolsStrings.nearbyMosquesTitle(language),
            icon = Icons.Filled.Mosque,
            iconTint = Color(0xFFBE185D),
            badgeBg = Color(0xFFFCE7F3),
            testTag = "tool_mosques",
            onClick = onOpenNearbyMosques
        )
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = IslamicToolsStrings.toolsSectionTitle(language),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(horizontal = 2.dp)
        )
        items.chunked(4).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowItems.forEach { item ->
                    Surface(
                        shape = RoundedCornerShape(21.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.72f)),
                        shadowElevation = 1.dp,
                        modifier = Modifier
                            .weight(1f)
                            .clickable(onClick = item.onClick)
                            .testTag(item.testTag)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Box(contentAlignment = Alignment.TopEnd) {
                                Surface(
                                    shape = RoundedCornerShape(17.dp),
                                    color = item.badgeBg
                                ) {
                                    Box(
                                        modifier = Modifier.size(44.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        when {
                                            item.customIcon != null -> item.customIcon.invoke(item.iconTint)
                                            item.iconRes != null -> Icon(
                                                painter = painterResource(id = item.iconRes),
                                                contentDescription = item.label,
                                                tint = item.iconTint,
                                                modifier = Modifier.size(25.dp)
                                            )
                                            item.icon != null -> Icon(
                                                imageVector = item.icon,
                                                contentDescription = item.label,
                                                tint = item.iconTint,
                                                modifier = Modifier.size(23.dp)
                                            )
                                        }
                                    }
                                }
                                if (item.badgeCount > 0) {
                                    Surface(
                                        shape = CircleShape,
                                        color = DeepEmerald
                                    ) {
                                        Text(
                                            text = item.badgeCount.coerceAtMost(99).toString(),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.sp
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                lineHeight = 13.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RamadanCountdownTimerCard(
    language: AppLanguage,
    effectiveDateIso: String,
    onOpenPrayerTimesSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tickMillis = rememberCurrentTickMillis()
    val cal = remember(tickMillis) {
        Calendar.getInstance().apply { timeInMillis = tickMillis }
    }
    val countdown = remember(effectiveDateIso, tickMillis / 1000L) {
        PrayerCountdownHelper.computeRamadanCountdown(
            todayIso = effectiveDateIso,
            hourOfDay = cal.get(Calendar.HOUR_OF_DAY),
            minute = cal.get(Calendar.MINUTE),
            second = cal.get(Calendar.SECOND)
        )
    }

    if (countdown.isRamadanActive) return

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("ramadan_countdown_card"),
        shape = RoundedCornerShape(25.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = IslamicToolsStrings.ramadanCountdownTitle(language),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.clickable(onClick = onOpenPrayerTimesSettings)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = IslamicToolsStrings.prayerTimesTitle(language),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1
                        )
                    }
                }
            }

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CountdownBoxTile(
                        value = countdown.days,
                        label = IslamicToolsStrings.daysShort(language),
                        modifier = Modifier.weight(1f)
                    )
                    CountdownBoxTile(
                        value = countdown.hours,
                        label = IslamicToolsStrings.hoursShort(language),
                        modifier = Modifier.weight(1f)
                    )
                    CountdownBoxTile(
                        value = countdown.minutes,
                        label = IslamicToolsStrings.minutesShort(language),
                        modifier = Modifier.weight(1f)
                    )
                    CountdownBoxTile(
                        value = countdown.seconds,
                        label = IslamicToolsStrings.secondsShort(language),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun CountdownBoxTile(
    value: Int,
    label: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(17.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = String.format(Locale.US, "%02d", value.coerceAtLeast(0)),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
