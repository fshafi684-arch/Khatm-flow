package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.TasbihSavedState
import com.example.model.AppLanguage
import com.example.ui.theme.BrushedGold
import com.example.ui.theme.DeepEmerald
import com.example.ui.theme.DeepEmeraldDark
import com.example.ui.theme.NightSoftGold
import kotlinx.coroutines.delay
import java.util.Locale

private data class TasbihPhrase(
    val arabic: String,
    val labelEn: String,
    val labelAm: String
)

private val tasbihPhrases = listOf(
    TasbihPhrase("سُبْحَانَ اللَّهِ", "SubhanAllah", "ሱብሓነላህ"),
    TasbihPhrase("الْحَمْدُ لِلَّهِ", "Alhamdulillah", "አልሐምዱሊላህ"),
    TasbihPhrase("اللَّهُ أَكْبَرُ", "Allahu Akbar", "አላሁ አክበር"),
    TasbihPhrase("أَسْتَغْفِرُ اللَّهَ", "Astaghfirullah", "አስተግፊሩላህ"),
    TasbihPhrase("لَا إِلَٰهَ إِلَّا اللَّهُ", "La ilaha illallah", "ላ ኢላሀ ኢለላህ")
)

private val targetPresets = listOf(33, 99, 100, 0) // 0 == infinite

@Composable
fun TasbihCounterScreen(
    language: AppLanguage,
    savedState: TasbihSavedState,
    onUpdateState: (TasbihSavedState) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)

    val haptic = LocalHapticFeedback.current
    val activeIndex = savedState.phraseIndex.coerceIn(0, tasbihPhrases.lastIndex)
    val activePhrase = tasbihPhrases[activeIndex]
    val count = savedState.count.coerceAtLeast(0)
    val target = savedState.targetCount.coerceAtLeast(0)
    val setNumber = savedState.totalSets.coerceAtLeast(0) + 1

    var elapsedSeconds by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1_000L)
            elapsedSeconds += 1
        }
    }

    val progressFraction = if (target > 0) {
        (count.toFloat() / target.toFloat()).coerceIn(0f, 1f)
    } else {
        ((count % 33).toFloat() / 33f)
    }
    val animatedProgress by animateFloatAsState(
        targetValue = progressFraction,
        animationSpec = spring(stiffness = 260f, dampingRatio = 0.85f),
        label = "tasbih_ring"
    )
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_arch_pattern_accent_1798284604116)
    } else {
        null
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0B4F4A), DeepEmeraldDark, Color(0xFF062724))
                )
            )
            .safeDrawingPadding()
            .testTag("tasbih_counter_screen")
    ) {
        // Subtle ornamental Islamic arch texture along upper edge
        AsyncImage(
            model = R.drawable.img_arch_pattern_accent_1798284604116,
            contentDescription = null,
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            alignment = Alignment.TopCenter,
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .alpha(0.26f)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 58.dp)
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("tasbih_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White
                    )
                }
                Text(
                    text = IslamicToolsStrings.tasbihCounterHeader(language),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        elapsedSeconds = 0
                        onUpdateState(savedState.copy(count = 0, totalSets = 0))
                    },
                    modifier = Modifier.testTag("tasbih_reset_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = IslamicToolsStrings.tasbihReset(language),
                        tint = Color.White.copy(alpha = 0.9f)
                    )
                }
            }

            // Set & Range metadata row (Reference 3)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = IslamicToolsStrings.tasbihSetLabel(language, setNumber),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                    color = Color.White.copy(alpha = 0.78f)
                )
                Text(
                    text = IslamicToolsStrings.tasbihRangeLabel(language, target),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                    color = NightSoftGold
                )
            }

            // Phrase Selector Pills
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                tasbihPhrases.forEachIndexed { idx, phrase ->
                    val selected = idx == activeIndex
                    Surface(
                        shape = CircleShape,
                        color = if (selected) BrushedGold else Color.White.copy(alpha = 0.12f),
                        border = BorderStroke(
                            1.dp,
                            if (selected) BrushedGold else Color.White.copy(alpha = 0.18f)
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(CircleShape)
                            .clickable {
                                onUpdateState(savedState.copy(phraseIndex = idx, count = 0))
                            }
                            .testTag("tasbih_phrase_$idx")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = if (language == AppLanguage.AMHARIC) phrase.labelAm else phrase.labelEn,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (selected) Color(0xFF1F1803) else Color.White
                            )
                        }
                    }
                }
            }

            // Arabic Dhikr & Timer
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(horizontal = 24.dp)
            ) {
                Text(
                    text = activePhrase.arabic,
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 48.sp
                    ),
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.14f)
                ) {
                    val hrs = elapsedSeconds / 3600
                    val mins = (elapsedSeconds % 3600) / 60
                    val secs = elapsedSeconds % 60
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = String.format(Locale.US, "%d:%02d:%02d", hrs, mins, secs),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = Color.White.copy(alpha = 0.9f),
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // Oversized Circular Tap Counter Ring (038-style Reference 3)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth(0.68f)
                    .aspectRatio(1f)
                    .clip(CircleShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(bounded = true, color = NightSoftGold),
                        onClick = {
                            if (target > 0 && count + 1 >= target) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onUpdateState(
                                    savedState.copy(
                                        count = 0,
                                        totalSets = savedState.totalSets + 1
                                    )
                                )
                            } else {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onUpdateState(savedState.copy(count = count + 1))
                            }
                        }
                    )
                    .testTag("tasbih_tap_circle")
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeW = 14.dp.toPx()
                    val pad = strokeW / 2f + 6.dp.toPx()
                    val arcSize = Size(size.width - pad * 2f, size.height - pad * 2f)
                    drawCircle(
                        color = Color.White.copy(alpha = 0.08f),
                        radius = size.minDimension / 2f - strokeW,
                        center = Offset(size.width / 2f, size.height / 2f)
                    )
                    drawArc(
                        color = Color.White.copy(alpha = 0.16f),
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(pad, pad),
                        size = arcSize,
                        style = Stroke(width = strokeW, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = NightSoftGold,
                        startAngle = -90f,
                        sweepAngle = animatedProgress * 360f,
                        useCenter = false,
                        topLeft = Offset(pad, pad),
                        size = arcSize,
                        style = Stroke(width = strokeW, cap = StrokeCap.Round)
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = IslamicToolsStrings.tasbihCounterHeader(language),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.72f)
                    )
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = String.format(Locale.US, "%03d", count),
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontSize = 62.sp,
                                fontWeight = FontWeight.Light,
                                fontFeatureSettings = "tnum",
                                letterSpacing = 2.sp
                            ),
                            color = NightSoftGold
                        )
                    }
                    Text(
                        text = IslamicToolsStrings.tasbihTapHint(language),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.62f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    )
                }
            }

            // Target Preset Chips (33 / 99 / 100 / ∞)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                targetPresets.forEach { preset ->
                    val selected = target == preset
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) DeepEmerald else Color.White.copy(alpha = 0.10f),
                        border = BorderStroke(
                            1.dp,
                            if (selected) NightSoftGold else Color.White.copy(alpha = 0.18f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                onUpdateState(savedState.copy(targetCount = preset, count = 0))
                            }
                            .testTag("tasbih_target_$preset")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = if (preset == 0) "∞" else "$preset",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (selected) NightSoftGold else Color.White
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}
