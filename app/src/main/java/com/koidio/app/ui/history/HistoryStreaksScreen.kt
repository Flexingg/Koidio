package com.koidio.app.ui.history

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.koidio.app.engine.FishVitalityEngine
import com.koidio.app.model.DailyMetricsRecord
import com.koidio.app.model.FishSnapshot
import com.koidio.app.model.FishVitalState
import com.koidio.app.model.HealthMetricType
import com.koidio.app.model.KoiMaturityStage
import com.koidio.app.model.PondSettings
import com.koidio.app.ui.KoidioUiState
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

@Composable
fun HistoryStreaksScreen(
    uiState: KoidioUiState,
    onJumpToDateOnPond: (LocalDate) -> Unit,
    bottomContentPadding: Dp = 104.dp,
    modifier: Modifier = Modifier
) {
    val snapshot = uiState.pondSnapshot
    val harmony = snapshot?.harmonyStats

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 16.dp,
            bottom = bottomContentPadding
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Pond Growth",
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Build lasting streaks to evolve your koi and bloom your pond.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Expressive Harmony Hero Card
        if (harmony != null) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(30.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.30f))
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Spa,
                                    contentDescription = null,
                                    tint = Color(0xFFF8BBD0),
                                    modifier = Modifier
                                        .padding(12.dp)
                                        .size(26.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "Pond Harmony · Level ${harmony.pondLevel}",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "${harmony.lilyPadCount} lily pads · ${harmony.lotusBloomCount} blooming lotuses",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ExpressiveStatPill(
                                icon = Icons.Rounded.LocalFireDepartment,
                                iconTint = Color(0xFFFFD54F),
                                label = "Harmony Streak",
                                value = "${harmony.harmonyStreakDays} days",
                                shape = RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp, topEnd = 6.dp, bottomEnd = 6.dp),
                                modifier = Modifier.weight(1f)
                            )
                            ExpressiveStatPill(
                                icon = Icons.Rounded.EmojiEvents,
                                iconTint = Color(0xFF4DD0E1),
                                label = "Healthy Days",
                                value = "${harmony.totalHealthyDays} days",
                                shape = RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp, topEnd = 20.dp, bottomEnd = 20.dp),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // Historical 30-Day Time-Travel Scrubber
        if (uiState.history.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "30-Day Pond Time Travel",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Text(
                        text = "Tap any past day to inspect how your koi pond looked on that date.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        reverseLayout = true
                    ) {
                        items(uiState.history.reversed(), key = { it.date.toString() }) { record ->
                            HistoryDayCard(
                                record = record,
                                settings = uiState.settings,
                                isSelected = record.date == uiState.selectedDate,
                                onClick = { onJumpToDateOnPond(record.date) }
                            )
                        }
                    }
                }
            }
        }

        // Expressive Grouped Koi Growth List
        if (snapshot != null && snapshot.fish.isNotEmpty()) {
            item {
                Text(
                    text = "Koi Evolution & Streaks",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    snapshot.fish.forEachIndexed { idx, fish ->
                        val shape = expressiveGroupShape(idx, snapshot.fish.size)
                        FishGrowthCard(fish = fish, shape = shape)
                    }
                }
            }
        }
    }
}

private fun expressiveGroupShape(index: Int, count: Int): RoundedCornerShape {
    return when {
        count <= 1 -> RoundedCornerShape(26.dp)
        index == 0 -> RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp, bottomStart = 6.dp, bottomEnd = 6.dp)
        index == count - 1 -> RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 26.dp, bottomEnd = 26.dp)
        else -> RoundedCornerShape(6.dp)
    }
}

@Composable
private fun ExpressiveStatPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color,
    label: String,
    value: String,
    shape: RoundedCornerShape,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.9f),
        shape = shape,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(22.dp))
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

@Composable
private fun HistoryDayCard(
    record: DailyMetricsRecord,
    settings: PondSettings,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val now = LocalDateTime.now()
    val enabled = settings.enabledConfigs()
    val states = enabled.map { config ->
        val unitOverride = if (config.metric == HealthMetricType.HYDRATION) settings.hydrationUnit.label else null
        FishVitalityEngine.evaluate(
            config = config,
            value = record.values[config.metric] ?: 0.0,
            recordDate = record.date,
            now = now,
            unitOverride = unitOverride
        ).state
    }

    val deadCount = states.count { it == FishVitalState.DEAD }
    val thrivingCount = states.count { it == FishVitalState.THRIVING }
    val statusColor = when {
        deadCount > 0 -> Color(0xFFFF5252)
        thrivingCount >= (enabled.size + 1) / 2 -> Color(0xFFFFD54F)
        states.any { it == FishVitalState.SWIMMING || it == FishVitalState.THRIVING } -> Color(0xFF4DD0E1)
        else -> Color(0xFF78909C)
    }

    val dayFmt = DateTimeFormatter.ofPattern("EEE")
    val numFmt = DateTimeFormatter.ofPattern("d")

    Surface(
        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                text = record.date.format(dayFmt),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = record.date.format(numFmt),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold
            )
            Box(
                modifier = Modifier
                    .size(11.dp)
                    .clip(CircleShape)
                    .background(statusColor)
            )
            Text(
                text = "$thrivingCount★",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFFFD54F)
            )
        }
    }
}

@Composable
private fun FishGrowthCard(
    fish: FishSnapshot,
    shape: RoundedCornerShape
) {
    val stats = fish.streakStats
    val currentStage = stats.maturityStage
    val nextStage = KoiMaturityStage.entries.firstOrNull { it.minStreakDays > currentStage.minStreakDays }
    val stageProgress = if (nextStage != null) {
        val span = (nextStage.minStreakDays - currentStage.minStreakDays).coerceAtLeast(1)
        val eff = maxOf(stats.currentAliveStreak, stats.totalThrivingDays / 2)
        ((eff - currentStage.minStreakDays).toFloat() / span.toFloat()).coerceIn(0f, 1f)
    } else {
        1f
    }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = shape,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color(fish.config.primaryColorArgb))
                        .border(2.dp, Color(fish.config.accentColorArgb), CircleShape)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${fish.config.fishName} · ${fish.config.metric.displayName}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = currentStage.title,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.tertiaryContainer
                ) {
                    Text(
                        text = "${stats.currentAliveStreak}d",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }

            LinearProgressIndicator(
                progress = { stageProgress },
                color = Color(fish.config.primaryColorArgb),
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(CircleShape)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Best ${stats.bestAliveStreak}d · Thriving ${stats.totalThrivingDays}d",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = nextStage?.let { "Next: ${it.title}" } ?: "Max Evolution!",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
