package com.example.ui

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.ReadingStreakSummary
import com.example.domain.StreakCelebrationEvent
import com.example.model.AppLanguage
import com.example.ui.theme.BrushedGold
import com.example.ui.theme.DeepEmerald
import com.example.ui.theme.DeepEmeraldDark
import com.example.ui.theme.EmeraldSoftContainer
import com.example.ui.theme.EmeraldSoftText
import com.example.ui.theme.GoldDeepText
import com.example.ui.theme.GoldSoftContainer
import com.example.ui.theme.NightEmeraldContainer
import com.example.ui.theme.NightEmeraldText
import com.example.ui.theme.NightGoldContainer
import com.example.ui.theme.NightGoldText
import com.example.ui.theme.NightSoftEmerald
import com.example.ui.theme.NightSoftGold
import com.example.ui.theme.PlusJakartaSansFontFamily
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private object ReadingStreakStrings {
    fun title(language: AppLanguage): String = when (language) {
        AppLanguage.AMHARIC -> "የንባብ ተከታታይነት"
        AppLanguage.OROMIC -> "Itti fufinsa dubbisa"
        AppLanguage.ARABIC -> "سلسلة القراءة اليومية"
        AppLanguage.ENGLISH -> "Reading Streak"
    }

    fun dayCount(count: Int, language: AppLanguage): String = when (language) {
        AppLanguage.AMHARIC -> "$count ቀን"
        AppLanguage.OROMIC -> "Guyyaa $count"
        AppLanguage.ARABIC -> if (count == 1) "يوم واحد" else "$count أيام"
        AppLanguage.ENGLISH -> if (count == 1) "1 day" else "$count days"
    }

    fun best(count: Int, language: AppLanguage): String = when (language) {
        AppLanguage.AMHARIC -> "ምርጥ: $count"
        AppLanguage.OROMIC -> "Hunda caalu: $count"
        AppLanguage.ARABIC -> "الأفضل: $count"
        AppLanguage.ENGLISH -> "Best: $count"
    }

    fun doneToday(language: AppLanguage): String = when (language) {
        AppLanguage.AMHARIC -> "ዛሬ ተጠናቋል"
        AppLanguage.OROMIC -> "Har'a xumurame"
        AppLanguage.ARABIC -> "مكتمل اليوم"
        AppLanguage.ENGLISH -> "Done today"
    }

    fun keepAlive(language: AppLanguage, hasStreak: Boolean): String = when (language) {
        AppLanguage.AMHARIC -> if (hasStreak) "ቀጥልበት" else "ዛሬ ጀምር"
        AppLanguage.OROMIC -> if (hasStreak) "Itti fufi" else "Har'a jalqabi"
        AppLanguage.ARABIC -> if (hasStreak) "حافظ عليها" else "ابدأ اليوم"
        AppLanguage.ENGLISH -> if (hasStreak) "Keep it alive" else "Start today"
    }

    fun nextGoal(current: Int, next: Int, language: AppLanguage): String = when (language) {
        AppLanguage.AMHARIC -> "ለ$next ቀን ባጅ $current/$next"
        AppLanguage.OROMIC -> "Mallattoo guyyaa $next: $current/$next"
        AppLanguage.ARABIC -> "$current/$next نحو وسام $next يومًا"
        AppLanguage.ENGLISH -> "$current/$next to $next-day badge"
    }

    fun totalDays(language: AppLanguage): String = when (language) {
        AppLanguage.AMHARIC -> "ጠቅላላ ቀናት"
        AppLanguage.OROMIC -> "Guyyoota waliigalaa"
        AppLanguage.ARABIC -> "إجمالي الأيام"
        AppLanguage.ENGLISH -> "Total Days"
    }

    fun currentLabel(language: AppLanguage): String = when (language) {
        AppLanguage.AMHARIC -> "አሁን"
        AppLanguage.OROMIC -> "Amma"
        AppLanguage.ARABIC -> "الحالية"
        AppLanguage.ENGLISH -> "Current"
    }

    fun bestLabel(language: AppLanguage): String = when (language) {
        AppLanguage.AMHARIC -> "ምርጥ"
        AppLanguage.OROMIC -> "Hunda caalu"
        AppLanguage.ARABIC -> "الأفضل"
        AppLanguage.ENGLISH -> "Best"
    }

    fun last28Days(language: AppLanguage): String = when (language) {
        AppLanguage.AMHARIC -> "ያለፉት 28 ቀናት"
        AppLanguage.OROMIC -> "Guyyoota 28 darban"
        AppLanguage.ARABIC -> "آخر 28 يومًا"
        AppLanguage.ENGLISH -> "Last 28 days"
    }

    fun milestones(language: AppLanguage): String = when (language) {
        AppLanguage.AMHARIC -> "ምዕራፎች"
        AppLanguage.OROMIC -> "Sadarkaalee"
        AppLanguage.ARABIC -> "الأوسمة"
        AppLanguage.ENGLISH -> "Milestones"
    }

    fun consistencyQuote(language: AppLanguage): String = when (language) {
        AppLanguage.AMHARIC -> "“በአላህ ዘንድ እጅግ የተወደዱ ስራዎች ትንሽ ቢሆኑም ቀጣይነት ያላቸው ናቸው።”"
        AppLanguage.OROMIC -> "“Hojiiwwan Allaah biratti jaallatamoon yoo xiqqaa ta'anillee kan itti fufanidha.”"
        AppLanguage.ARABIC -> "«أَحَبُّ الأَعْمَالِ إِلَى اللَّهِ أَدْوَمُهَا وَإِنْ قَلَّ»"
        AppLanguage.ENGLISH -> "“The most beloved deeds to Allah are those done consistently, even if small.”"
    }

    fun celebrationTitle(isKhatm: Boolean, language: AppLanguage): String = when {
        isKhatm -> when (language) {
            AppLanguage.AMHARIC -> "አልሐምዱሊላህ! ኸትም ተጠናቋል"
            AppLanguage.OROMIC -> "Alhamdulillah! Khatmiin xumurame"
            AppLanguage.ARABIC -> "الحمد لله! أتممت الختمة"
            AppLanguage.ENGLISH -> "Alhamdulillah! Khatm Complete"
        }
        else -> when (language) {
            AppLanguage.AMHARIC -> "ማሻአላህ! የዛሬ ግብ ተጠናቋል"
            AppLanguage.OROMIC -> "Maashaa Allaah! Galmi har'aa xumurame"
            AppLanguage.ARABIC -> "ما شاء الله! اكتمل ورد اليوم"
            AppLanguage.ENGLISH -> "MashaAllah! Daily Goal Complete"
        }
    }

    fun celebrationSubtitle(language: AppLanguage): String = when (language) {
        AppLanguage.AMHARIC -> "የዛሬውን የቁርአን ንባብዎን በተሳካ ሁኔታ ጨርሰዋል።"
        AppLanguage.OROMIC -> "Dubbisa Qur'aanaa har'aa milkiin xumurtaniittu."
        AppLanguage.ARABIC -> "لقد أتممت وردك القرآني لهذا اليوم بفضل الله."
        AppLanguage.ENGLISH -> "You completed today's Quran reading goal."
    }

    fun milestoneBadge(days: Int, language: AppLanguage): String = when (language) {
        AppLanguage.AMHARIC -> "የ$days ቀን ተከታታይነት ባጅ!"
        AppLanguage.OROMIC -> "Mallattoo guyyaa $days!"
        AppLanguage.ARABIC -> "وسام الاستمرار لـ $days يومًا!"
        AppLanguage.ENGLISH -> "$days-Day Streak Milestone!"
    }

    fun newRecordBadge(language: AppLanguage): String = when (language) {
        AppLanguage.AMHARIC -> "አዲስ የግል ምርጥ!"
        AppLanguage.OROMIC -> "Galmee haaraa!"
        AppLanguage.ARABIC -> "رقم قياسي جديد!"
        AppLanguage.ENGLISH -> "New Best Streak!"
    }

    fun continueCta(language: AppLanguage): String = when (language) {
        AppLanguage.AMHARIC -> "ቀጥል"
        AppLanguage.OROMIC -> "Itti fufi"
        AppLanguage.ARABIC -> "متابعة"
        AppLanguage.ENGLISH -> "Continue"
    }
}

@Composable
fun DailyReadingStreakCard(
    streak: ReadingStreakSummary,
    appLanguage: AppLanguage,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    var showDetailSheet by remember { mutableStateOf(false) }

    val emeraldMain = if (isDark) NightSoftEmerald else DeepEmerald
    val goldMain = if (isDark) NightSoftGold else BrushedGold
    val emeraldBg = if (isDark) NightEmeraldContainer else EmeraldSoftContainer
    val emeraldText = if (isDark) NightEmeraldText else EmeraldSoftText
    val goldBg = if (isDark) NightGoldContainer else GoldSoftContainer
    val goldText = if (isDark) NightGoldText else GoldDeepText

    val infiniteTransition = rememberInfiniteTransition(label = "streak_flame_pulse")
    val flameScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (streak.isTodayCompleted) 1.09f else 1.03f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "flame_scale"
    )
    val animatedProgress by animateFloatAsState(
        targetValue = streak.progressToNextMilestone,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "milestone_progress"
    )

    Surface(
        shape = RoundedCornerShape(25.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (streak.isTodayCompleted) emeraldMain.copy(alpha = 0.30f)
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.72f)
        ),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(25.dp))
            .clickable { showDetailSheet = true }
            .testTag("reading_streak_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(if (streak.currentStreak > 0) goldBg else MaterialTheme.colorScheme.surfaceVariant)
                        .border(
                            width = 1.dp,
                            color = if (streak.currentStreak > 0) goldMain.copy(alpha = 0.5f)
                            else MaterialTheme.colorScheme.outlineVariant,
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocalFireDepartment,
                        contentDescription = null,
                        tint = if (streak.currentStreak > 0) goldMain else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .size(26.dp)
                            .scale(if (streak.currentStreak > 0) flameScale else 1f)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = ReadingStreakStrings.title(appLanguage),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = ReadingStreakStrings.dayCount(streak.currentStreak, appLanguage),
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            style = TextStyle(fontFeatureSettings = "tnum")
                        )
                        if (streak.longestStreak > 0) {
                            Surface(
                                shape = RoundedCornerShape(99.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.EmojiEvents,
                                        contentDescription = null,
                                        tint = goldMain,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = ReadingStreakStrings.best(streak.longestStreak, appLanguage),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = if (streak.isTodayCompleted) emeraldBg else goldBg
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (streak.isTodayCompleted) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = emeraldText,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                        Text(
                            text = if (streak.isTodayCompleted) {
                                ReadingStreakStrings.doneToday(appLanguage)
                            } else {
                                ReadingStreakStrings.keepAlive(appLanguage, streak.currentStreak > 0)
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (streak.isTodayCompleted) emeraldText else goldText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Rolling 7-day completion strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                streak.last7Days.forEach { day ->
                    val circleScale by animateFloatAsState(
                        targetValue = if (day.isCompleted) 1f else 0.94f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "day_scale_${day.dateIso}"
                    )
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .scale(circleScale)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        day.isCompleted -> emeraldMain
                                        day.isToday -> goldBg
                                        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                    }
                                )
                                .border(
                                    width = if (day.isToday && !day.isCompleted) 1.5.dp else 0.dp,
                                    color = if (day.isToday && !day.isCompleted) goldMain else Color.Transparent,
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (day.isCompleted) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = day.dateIso,
                                    tint = if (isDark) DeepEmeraldDark else Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            } else {
                                Text(
                                    text = day.dayOfMonth.toString(),
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontWeight = if (day.isToday) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 11.5.sp,
                                    color = if (day.isToday) goldText else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Text(
                            text = day.weekdayLetter,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (day.isToday) FontWeight.Bold else FontWeight.Normal
                            ),
                            color = if (day.isToday) MaterialTheme.colorScheme.onSurface
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Next milestone progress strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = ReadingStreakStrings.nextGoal(
                                streak.currentStreak,
                                streak.nextMilestoneDays,
                                appLanguage
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(99.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(animatedProgress)
                                .height(5.dp)
                                .clip(RoundedCornerShape(99.dp))
                                .background(
                                    Brush.horizontalGradient(listOf(emeraldMain, goldMain))
                                )
                        )
                    }
                }
            }
        }
    }

    if (showDetailSheet) {
        ReadingStreakDetailSheet(
            streak = streak,
            appLanguage = appLanguage,
            isDark = isDark,
            onDismiss = { showDetailSheet = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReadingStreakDetailSheet(
    streak: ReadingStreakSummary,
    appLanguage: AppLanguage,
    isDark: Boolean,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val emeraldMain = if (isDark) NightSoftEmerald else DeepEmerald
    val goldMain = if (isDark) NightSoftGold else BrushedGold
    val emeraldBg = if (isDark) NightEmeraldContainer else EmeraldSoftContainer
    val goldBg = if (isDark) NightGoldContainer else GoldSoftContainer

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(goldBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocalFireDepartment,
                        contentDescription = null,
                        tint = goldMain,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Text(
                    text = ReadingStreakStrings.title(appLanguage),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
            }

            // Key Stats Trio
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StreakStatTile(
                    label = ReadingStreakStrings.currentLabel(appLanguage),
                    value = streak.currentStreak.toString(),
                    accent = goldMain,
                    modifier = Modifier.weight(1f)
                )
                StreakStatTile(
                    label = ReadingStreakStrings.bestLabel(appLanguage),
                    value = streak.longestStreak.toString(),
                    accent = emeraldMain,
                    modifier = Modifier.weight(1f)
                )
                StreakStatTile(
                    label = ReadingStreakStrings.totalDays(appLanguage),
                    value = streak.totalCompletedDays.toString(),
                    accent = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
            }

            // 28-Day Rolling Heatmap Calendar (4 rows x 7 columns)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = ReadingStreakStrings.last28Days(appLanguage),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                )
                val rows = streak.last28Days.chunked(7)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    rows.forEach { week ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            week.forEach { day ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(34.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(
                                            when {
                                                day.isCompleted -> emeraldMain
                                                day.isToday -> goldBg
                                                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                            }
                                        )
                                        .border(
                                            width = if (day.isToday) 1.5.dp else 0.dp,
                                            color = if (day.isToday) goldMain else Color.Transparent,
                                            shape = RoundedCornerShape(9.dp)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = day.dayOfMonth.toString(),
                                        fontSize = 11.sp,
                                        fontWeight = if (day.isCompleted || day.isToday) FontWeight.Bold else FontWeight.Normal,
                                        color = when {
                                            day.isCompleted -> if (isDark) DeepEmeraldDark else Color.White
                                            day.isToday -> goldMain
                                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Milestone Badges Grid
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = ReadingStreakStrings.milestones(appLanguage),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                )
                val badgeDays = listOf(3, 7, 14, 30, 40, 100)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    badgeDays.forEach { milestone ->
                        val unlocked = streak.longestStreak >= milestone
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (unlocked) emeraldBg
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                )
                                .border(
                                    width = if (unlocked) 1.dp else 0.dp,
                                    color = if (unlocked) goldMain.copy(alpha = 0.6f) else Color.Transparent,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .padding(vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = if (unlocked) Icons.Rounded.AutoAwesome else Icons.Rounded.EmojiEvents,
                                contentDescription = null,
                                tint = if (unlocked) goldMain else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "${milestone}d",
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = if (unlocked) MaterialTheme.colorScheme.onSurface
                                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                            )
                        }
                    }
                }
            }

            // Prophetic encouragement quote
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = emeraldBg.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = ReadingStreakStrings.consistencyQuote(appLanguage),
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
    }
}

@Composable
private fun StreakStatTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                fontFamily = PlusJakartaSansFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 22.sp,
                color = accent,
                style = TextStyle(fontFeatureSettings = "tnum")
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private data class CelebrationParticle(
    val angleRad: Float,
    val speed: Float,
    val sizeDp: Float,
    val spinSpeed: Float,
    val initialRotation: Float,
    val driftSeed: Float,
    val color: Color,
    val shapeType: Int // 0 = ribbon, 1 = diamond, 2 = dot, 3 = 8-point Islamic star
)

/**
 * Full-screen celebratory burst overlay with confetti ribbons, Islamic 8-point stars,
 * expanding golden ripple rings, and an animated rolling streak counter.
 */
@Composable
fun DailyGoalCelebrationOverlay(
    event: StreakCelebrationEvent?,
    appLanguage: AppLanguage,
    isDark: Boolean,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    BackHandler(enabled = event != null, onBack = onDismiss)
    AnimatedVisibility(
        visible = event != null,
        enter = fadeIn(tween(220)),
        exit = fadeOut(tween(220))
    ) {
        val currentEvent = event ?: return@AnimatedVisibility
        val burstProgress = remember(currentEvent.eventId) { Animatable(0f) }
        var rolledStreak by remember(currentEvent.eventId) {
            mutableStateOf((currentEvent.streakDays - 1).coerceAtLeast(0))
        }
        val animatedStreak by animateIntAsState(
            targetValue = rolledStreak,
            animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
            label = "celebration_streak_roll"
        )

        val particles = remember(currentEvent.eventId) {
            val rng = Random(currentEvent.eventId)
            val palette = listOf(
                Color(0xFFE6BE6A), // Brushed gold
                Color(0xFFF6D98B), // Soft gold shine
                Color(0xFF2FA87A), // Emerald
                Color(0xFF176B58), // Deep emerald
                Color(0xFF44C7C4), // Teal shimmer
                Color(0xFFFBF7EE), // Warm cream
                Color(0xFFE89E36)  // Warm amber
            )
            List(72) { idx ->
                CelebrationParticle(
                    angleRad = (rng.nextFloat() * 2f * PI.toFloat()),
                    speed = 0.25f + rng.nextFloat() * 0.95f,
                    sizeDp = 5f + rng.nextFloat() * 7.5f,
                    spinSpeed = (rng.nextFloat() - 0.5f) * 720f,
                    initialRotation = rng.nextFloat() * 360f,
                    driftSeed = rng.nextFloat() * 2f * PI.toFloat(),
                    color = palette[idx % palette.size],
                    shapeType = idx % 4
                )
            }
        }

        LaunchedEffect(currentEvent.eventId) {
            // Tactile double-pulse haptic feedback on completing daily goal
            runCatching {
                val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    context.getSystemService(VibratorManager::class.java)?.defaultVibrator
                } else {
                    @Suppress("DEPRECATION")
                    context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                }
                if (vibrator != null && vibrator.hasVibrator()) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        vibrator.vibrate(
                            VibrationEffect.createWaveform(longArrayOf(0L, 45L, 65L, 80L), -1)
                        )
                    } else {
                        @Suppress("DEPRECATION")
                        vibrator.vibrate(80L)
                    }
                }
            }
            rolledStreak = currentEvent.streakDays
            burstProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 2600, easing = LinearEasing)
            )
        }

        val goldMain = if (isDark) NightSoftGold else BrushedGold
        val emeraldMain = if (isDark) NightSoftEmerald else DeepEmerald

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF041410).copy(alpha = 0.80f))
                .clickable(onClick = onDismiss)
                .testTag("streak_celebration_overlay"),
            contentAlignment = Alignment.Center
        ) {
            // Native 60fps Canvas confetti + Islamic star burst + expanding golden ripples
            Canvas(modifier = Modifier.fillMaxSize()) {
                if (size.minDimension <= 2f) return@Canvas
                val p = burstProgress.value
                val cx = size.width * 0.5f
                val cy = size.height * 0.42f
                val maxR = size.minDimension * 0.62f

                // Warm radial aura behind celebration card
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            goldMain.copy(alpha = 0.24f * (1f - p * 0.35f)),
                            emeraldMain.copy(alpha = 0.14f),
                            Color.Transparent
                        ),
                        center = Offset(cx, cy),
                        radius = (size.minDimension * 0.65f).coerceAtLeast(16f)
                    ),
                    radius = (size.minDimension * 0.65f).coerceAtLeast(16f),
                    center = Offset(cx, cy)
                )

                // Expanding concentric golden ripple rings
                listOf(0f, 0.14f).forEach { delay ->
                    val rp = ((p - delay) / 0.52f).coerceIn(0f, 1f)
                    if (rp > 0f && rp < 1f) {
                        val eased = 1f - (1f - rp) * (1f - rp) * (1f - rp)
                        drawCircle(
                            color = goldMain.copy(alpha = (1f - rp) * 0.55f),
                            radius = size.minDimension * (0.12f + eased * 0.50f),
                            center = Offset(cx, cy),
                            style = Stroke(width = (1f - rp) * 5.dp.toPx())
                        )
                    }
                }

                // Confetti & Islamic 8-point star particles
                val gravity = size.height * 0.42f
                val fadeOutStart = 0.68f
                val globalAlpha = if (p > fadeOutStart) {
                    (1f - (p - fadeOutStart) / (1f - fadeOutStart)).coerceIn(0f, 1f)
                } else {
                    1f
                }

                particles.forEach { pt ->
                    val easedBurst = 1f - (1f - p) * (1f - p) * (1f - p)
                    val dist = easedBurst * maxR * pt.speed
                    val swayX = sin(p * 7f + pt.driftSeed) * 18.dp.toPx()
                    val px = cx + cos(pt.angleRad) * dist + swayX
                    val py = cy + sin(pt.angleRad) * dist + p * p * gravity
                    val s = pt.sizeDp.dp.toPx()
                    val rot = pt.initialRotation + pt.spinSpeed * p
                    val c = pt.color.copy(alpha = globalAlpha)

                    rotate(degrees = rot, pivot = Offset(px, py)) {
                        when (pt.shapeType) {
                            0 -> drawRect(
                                color = c,
                                topLeft = Offset(px - s * 0.6f, py - s * 0.25f),
                                size = Size(s * 1.2f, s * 0.5f)
                            )
                            1 -> {
                                val diamond = Path().apply {
                                    moveTo(px, py - s * 0.65f)
                                    lineTo(px + s * 0.45f, py)
                                    lineTo(px, py + s * 0.65f)
                                    lineTo(px - s * 0.45f, py)
                                    close()
                                }
                                drawPath(diamond, color = c)
                            }
                            2 -> drawCircle(color = c, radius = s * 0.36f, center = Offset(px, py))
                            else -> drawEightPointStar(px, py, s * 0.68f, c)
                        }
                    }
                }
            }

            // Celebratory Center Card (stops backdrop click propagation)
            AnimatedVisibility(
                visible = true,
                enter = scaleIn(
                    initialScale = 0.72f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                ) + fadeIn(tween(220))
            ) {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = if (isDark) Color(0xFF0E241E) else Color(0xFFFDFBF6),
                    border = BorderStroke(1.5.dp, goldMain.copy(alpha = 0.65f)),
                    shadowElevation = 18.dp,
                    modifier = Modifier
                        .padding(horizontal = 28.dp)
                        .fillMaxWidth()
                        .clickable(enabled = false) {}
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(78.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(listOf(emeraldMain, DeepEmeraldDark))
                                )
                                .border(2.5.dp, goldMain, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (currentEvent.milestoneDays != null || currentEvent.isKhatmComplete) {
                                    Icons.Rounded.AutoAwesome
                                } else {
                                    Icons.Rounded.LocalFireDepartment
                                },
                                contentDescription = null,
                                tint = goldMain,
                                modifier = Modifier.size(40.dp)
                            )
                        }

                        Text(
                            text = ReadingStreakStrings.celebrationTitle(
                                currentEvent.isKhatmComplete,
                                appLanguage
                            ),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )

                        Text(
                            text = ReadingStreakStrings.celebrationSubtitle(appLanguage),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(2.dp))

                        // Rolling Animated Streak Counter
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = animatedStreak.toString(),
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 58.sp,
                                lineHeight = 58.sp,
                                color = goldMain,
                                style = TextStyle(fontFeatureSettings = "tnum")
                            )
                            Text(
                                text = ReadingStreakStrings.dayCount(currentEvent.streakDays, appLanguage),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = emeraldMain
                            )
                        }

                        val highlightBadge = when {
                            currentEvent.milestoneDays != null ->
                                ReadingStreakStrings.milestoneBadge(currentEvent.milestoneDays, appLanguage)
                            currentEvent.isNewRecord && currentEvent.streakDays >= 2 ->
                                ReadingStreakStrings.newRecordBadge(appLanguage)
                            else -> null
                        }
                        if (highlightBadge != null) {
                            Surface(
                                shape = RoundedCornerShape(99.dp),
                                color = if (isDark) NightGoldContainer else GoldSoftContainer,
                                border = BorderStroke(1.dp, goldMain.copy(alpha = 0.55f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.EmojiEvents,
                                        contentDescription = null,
                                        tint = goldMain,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = highlightBadge,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (isDark) NightGoldText else GoldDeepText
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Button(
                            onClick = onDismiss,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = emeraldMain,
                                contentColor = if (isDark) DeepEmeraldDark else Color.White
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("streak_celebration_continue")
                        ) {
                            Text(
                                text = ReadingStreakStrings.continueCta(appLanguage),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawEightPointStar(
    cx: Float,
    cy: Float,
    outerR: Float,
    color: Color
) {
    val innerR = outerR * 0.44f
    val path = Path()
    for (i in 0 until 16) {
        val angle = i * (PI / 8.0)
        val r = if (i % 2 == 0) outerR else innerR
        val x = cx + (cos(angle) * r).toFloat()
        val y = cy + (sin(angle) * r).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, color = color)
}
