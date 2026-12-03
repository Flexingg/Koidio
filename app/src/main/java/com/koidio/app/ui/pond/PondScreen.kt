package com.koidio.app.ui.pond

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.koidio.app.model.FishSnapshot
import com.koidio.app.model.FishVitalState
import com.koidio.app.model.HealthMetricType
import com.koidio.app.ui.KoidioUiState
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.abs

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PondScreen(
    uiState: KoidioUiState,
    onFishTapped: (HealthMetricType) -> Unit,
    onHatchFish: (HealthMetricType) -> Unit,
    onSelectDate: (LocalDate) -> Unit,
    onJumpToLive: () -> Unit,
    onRefresh: () -> Unit,
    bottomContentPadding: Dp = 90.dp,
    modifier: Modifier = Modifier
) {
    val snapshot = uiState.pondSnapshot
    val today = LocalDate.now()
    val pondStart = snapshot?.pondStartDate ?: today
    val dateFormatter = DateTimeFormatter.ofPattern("MMM d")

    Box(modifier = modifier.fillMaxSize()) {
        if (snapshot != null) {
            KoiPondCanvas(
                fishList = snapshot.fish,
                harmonyStats = snapshot.harmonyStats,
                settings = uiState.settings,
                onFishTapped = onFishTapped,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Minimal, whisper-clean top HUD
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                    ) {
                        val canGoBack = uiState.selectedDate.isAfter(pondStart)
                        IconButton(
                            onClick = { onSelectDate(uiState.selectedDate.minusDays(1)) },
                            enabled = canGoBack,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                Icons.Rounded.ChevronLeft,
                                contentDescription = "Previous day",
                                tint = if (canGoBack) Color.White else Color.White.copy(alpha = 0.28f)
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 4.dp)
                        ) {
                            val isLive = uiState.selectedDate == today
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(if (isLive) Color(0xFF83AD54) else Color(0xFFC5A3F7))
                            )
                            Text(
                                text = if (isLive) {
                                    val age = snapshot?.harmonyStats?.pondAgeDays ?: 1
                                    if (uiState.settings.useDemoMode) "DAY $age · DEMO" else "DAY $age · LIVE"
                                } else {
                                    uiState.selectedDate.format(dateFormatter)
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontFamily = FontFamily.Monospace,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        val canGoNext = uiState.selectedDate.isBefore(today)
                        IconButton(
                            onClick = { onSelectDate(uiState.selectedDate.plusDays(1)) },
                            enabled = canGoNext,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                Icons.Rounded.ChevronRight,
                                contentDescription = "Next day",
                                tint = if (canGoNext) Color.White else Color.White.copy(alpha = 0.28f)
                            )
                        }
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                ) {
                    IconButton(
                        onClick = onRefresh,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Refresh,
                            contentDescription = "Refresh pond",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (uiState.selectedDate != today) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                    shape = CircleShape
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Viewing pond on ${uiState.selectedDate.format(dateFormatter)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        TextButton(onClick = onJumpToLive) {
                            Text("Back to Live", fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }

        // Bottom Minimalist Color-Coded Monospace Strip (exact aesthetic of the reference screenshot!)
        if (snapshot != null && uiState.settings.showFishLabels) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(start = 12.dp, end = 12.dp, bottom = bottomContentPadding),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Quick Hatch pill if any buried fish slot is empty
                if (snapshot.awaitingHatchConfigs.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        snapshot.awaitingHatchConfigs.forEach { cfg ->
                            Surface(
                                color = Color(cfg.primaryColorArgb).copy(alpha = 0.20f),
                                shape = CircleShape,
                                border = BorderStroke(1.dp, Color(cfg.primaryColorArgb).copy(alpha = 0.6f)),
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { onHatchFish(cfg.metric) }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Add,
                                        contentDescription = null,
                                        tint = Color(cfg.primaryColorArgb),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "hatch ${cfg.metric.shortLabel}",
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(cfg.primaryColorArgb)
                                    )
                                }
                            }
                        }
                    }
                }

                // Clean color-coded monospace metrics row matching reference screenshot!
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    snapshot.fish.forEach { fish ->
                        MinimalMetricTextItem(
                            fish = fish,
                            hydrationUnit = uiState.settings.hydrationUnit.label,
                            onClick = { onFishTapped(fish.config.metric) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MinimalMetricTextItem(
    fish: FishSnapshot,
    hydrationUnit: String,
    onClick: () -> Unit
) {
    val unitOverride = if (fish.config.metric == HealthMetricType.HYDRATION) hydrationUnit else null
    val baseText = fish.config.metric.formatCompactStrip(fish.currentValue, unitOverride)
    val suffix = when (fish.vitalState) {
        FishVitalState.THRIVING -> " ★"
        FishVitalState.SLEEPING -> " zzz"
        FishVitalState.DEAD -> " ×"
        FishVitalState.SWIMMING -> ""
    }
    val fishColor = when (fish.vitalState) {
        FishVitalState.DEAD -> Color(0xFFFF5E78)
        FishVitalState.SLEEPING -> Color(fish.config.primaryColorArgb).copy(alpha = 0.60f)
        else -> Color(fish.config.primaryColorArgb)
    }

    val hasLedger = abs(fish.lifecycle.accumulatedBalance) > 0.05

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 2.dp)
    ) {
        Text(
            text = "$baseText$suffix",
            fontFamily = FontFamily.Monospace,
            fontSize = 12.sp,
            fontWeight = if (fish.vitalState == FishVitalState.THRIVING) FontWeight.Bold else FontWeight.Medium,
            color = fishColor
        )
        if (hasLedger) {
            val bal = fish.lifecycle.accumulatedBalance
            val sign = if (bal > 0) "+" else "-"
            val absStr = fish.config.metric.formatValue(abs(bal), unitOverride)
            Text(
                text = "$sign$absStr",
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                color = if (fish.lifecycle.lethalMeterProgress > 0.65f) Color(0xFFFF6B81) else fishColor.copy(alpha = 0.72f)
            )
        }
    }
}
