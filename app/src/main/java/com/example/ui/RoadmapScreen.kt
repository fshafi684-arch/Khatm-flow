package com.example.ui

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.DateHelper
import com.example.model.DashboardSummary
import com.example.model.JuzCardStatus
import com.example.model.JuzRoadmapItem
import com.example.model.ReadingPlan
import com.example.ui.theme.BrushedGold
import com.example.ui.theme.DeepEmerald
import com.example.ui.theme.EmeraldSoftContainer
import com.example.ui.theme.EmeraldSoftText
import com.example.ui.theme.GoldDeepText
import com.example.ui.theme.GoldSoftContainer
import com.example.ui.theme.LocalKhatmDarkTheme
import com.example.ui.theme.NightEmeraldContainer
import com.example.ui.theme.NightEmeraldText
import com.example.ui.theme.NightGoldContainer
import com.example.ui.theme.NightGoldText
import com.example.ui.theme.NightSoftEmerald
import com.example.ui.theme.NightSoftGold

@Composable
fun RoadmapScreen(
    plan: ReadingPlan,
    summary: DashboardSummary,
    selectedKhatm: Int,
    roadmapItems: List<JuzRoadmapItem>,
    onSelectKhatm: (Int) -> Unit,
    onOpenLanguageSelector: () -> Unit,
    onOpenSettings: () -> Unit,
    onRequestResetPlan: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val isDark = LocalKhatmDarkTheme.current
    val completedCount = roadmapItems.count { it.status == JuzCardStatus.COMPLETED }
    val inProgressCount = roadmapItems.count { it.status == JuzCardStatus.IN_PROGRESS }
    val upcomingCount = roadmapItems.count { it.status == JuzCardStatus.UPCOMING }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 152.dp),
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
                .testTag("juz_roadmap_grid"),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 108.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Header
            item(span = { GridItemSpan(maxLineSpan) }) {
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
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Box(
                                modifier = Modifier.size(38.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AutoStories,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Column {
                            Text(
                                text = strings.roadmapTitle,
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${plan.mushafPages} ${strings.pagePlural} • ${completedCount}/30 ${strings.juzWord}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onOpenLanguageSelector,
                            modifier = Modifier.testTag("roadmap_language_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Translate,
                                contentDescription = strings.cdLanguage,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }

                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier.testTag("roadmap_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Settings,
                                contentDescription = strings.cdSettings,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        IconButton(
                            onClick = onRequestResetPlan,
                            modifier = Modifier.testTag("roadmap_reset_plan_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.RestartAlt,
                                contentDescription = strings.actionResetPlan,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Multi-Khatm Selector Pills (when khatmCount > 1)
            if (plan.khatmCount > 1) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        (1..plan.khatmCount).forEach { khatmIndex ->
                            val isSelected = selectedKhatm == khatmIndex
                            FilterChip(
                                selected = isSelected,
                                onClick = { onSelectKhatm(khatmIndex) },
                                modifier = Modifier.testTag("roadmap_khatm_pill_$khatmIndex"),
                                label = {
                                    Text(
                                        text = "${strings.khatmSingular} $khatmIndex",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                )
                            )
                        }
                    }
                }
            }

            // Compact Status Legend Strip
            item(span = { GridItemSpan(maxLineSpan) }) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LegendPill(
                            dotColor = if (isDark) NightSoftEmerald else DeepEmerald,
                            label = "$completedCount ${strings.legendDone}"
                        )
                        LegendPill(
                            dotColor = if (isDark) NightSoftGold else BrushedGold,
                            label = "$inProgressCount ${strings.legendActive}"
                        )
                        LegendPill(
                            dotColor = MaterialTheme.colorScheme.outline,
                            label = "$upcomingCount ${strings.legendUpcoming}"
                        )
                    }
                }
            }

            // 30-Card Grid (Juz 1 to Juz 30)
            items(
                items = roadmapItems,
                key = { "${it.khatmNumber}_${it.juzNumber}" }
            ) { item ->
                JuzRoadmapCard(
                    item = item,
                    isPaused = summary.isPaused,
                    isDark = isDark
                )
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun LegendPill(
    dotColor: androidx.compose.ui.graphics.Color,
    label: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Surface(
            modifier = Modifier.size(10.dp),
            shape = CircleShape,
            color = dotColor
        ) {}
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun JuzRoadmapCard(
    item: JuzRoadmapItem,
    isPaused: Boolean,
    isDark: Boolean
) {
    val strings = LocalAppStrings.current
    val emeraldAccent = if (isDark) NightSoftEmerald else DeepEmerald
    val goldAccent = if (isDark) NightSoftGold else BrushedGold

    val (containerColor, borderStroke) = when (item.status) {
        JuzCardStatus.COMPLETED -> {
            val bg = if (isDark) NightEmeraldContainer else EmeraldSoftContainer.copy(alpha = 0.78f)
            bg to BorderStroke(1.25.dp, emeraldAccent.copy(alpha = 0.65f))
        }
        JuzCardStatus.IN_PROGRESS -> {
            val bg = if (isDark) NightGoldContainer.copy(alpha = 0.75f) else GoldSoftContainer.copy(alpha = 0.42f)
            bg to BorderStroke(1.75.dp, goldAccent)
        }
        JuzCardStatus.UPCOMING -> {
            MaterialTheme.colorScheme.surface to BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        }
    }

    val completedTitleColor = if (isDark) NightEmeraldText else EmeraldSoftText
    val activeTitleColor = if (isDark) NightGoldText else GoldDeepText

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = containerColor,
        border = borderStroke,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("juz_card_${item.juzNumber}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${strings.juzWord} ${item.juzNumber}",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = when (item.status) {
                        JuzCardStatus.COMPLETED -> completedTitleColor
                        JuzCardStatus.IN_PROGRESS -> activeTitleColor
                        JuzCardStatus.UPCOMING -> MaterialTheme.colorScheme.onSurface
                    }
                )

                when (item.status) {
                    JuzCardStatus.COMPLETED -> {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = "${strings.juzWord} ${item.juzNumber} ${strings.statusCompleted}",
                            tint = emeraldAccent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    JuzCardStatus.IN_PROGRESS -> {
                        val pct = (item.progressFraction * 100).toInt()
                        Surface(
                            shape = CircleShape,
                            color = if (isDark) NightGoldContainer else GoldSoftContainer
                        ) {
                            Text(
                                text = "$pct%",
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = activeTitleColor
                            )
                        }
                    }
                    JuzCardStatus.UPCOMING -> {
                        Icon(
                            imageVector = Icons.Filled.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Text(
                text = "${item.mushafStartPage}–${item.mushafEndPage} (${strings.pagePlural})",
                style = MaterialTheme.typography.bodySmall,
                color = when (item.status) {
                    JuzCardStatus.COMPLETED -> completedTitleColor.copy(alpha = 0.85f)
                    JuzCardStatus.IN_PROGRESS -> activeTitleColor.copy(alpha = 0.9f)
                    JuzCardStatus.UPCOMING -> MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            when (item.status) {
                JuzCardStatus.COMPLETED -> {
                    Text(
                        text = strings.statusCompleted,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = emeraldAccent
                    )
                }
                JuzCardStatus.IN_PROGRESS -> {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        LinearProgressIndicator(
                            progress = { item.progressFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape),
                            color = goldAccent,
                            trackColor = goldAccent.copy(alpha = 0.22f),
                            strokeCap = StrokeCap.Round
                        )
                        Text(
                            text = "${item.pagesReadInJuz}/${item.totalPagesInJuz} ${strings.pagePlural}",
                            style = MaterialTheme.typography.labelSmall,
                            color = activeTitleColor
                        )
                    }
                }
                JuzCardStatus.UPCOMING -> {
                    val estLabel = if (isPaused) {
                        strings.schedulePaused
                    } else {
                        item.estimatedCompletionDateIso?.let { iso ->
                            DateHelper.formatDisplayDate(iso)
                        } ?: strings.legendUpcoming
                    }
                    Text(
                        text = estLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
