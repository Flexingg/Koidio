package com.koidio.app.ui.pond

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Spa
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.koidio.app.model.FishSnapshot
import com.koidio.app.model.FishVitalState
import com.koidio.app.model.HealthMetricType
import com.koidio.app.ui.KoidioUiState
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun PondScreen(
    uiState: KoidioUiState,
    onFishTapped: (HealthMetricType) -> Unit,
    onSelectDate: (LocalDate) -> Unit,
    onJumpToLive: () -> Unit,
    onRefresh: () -> Unit,
    bottomContentPadding: Dp = 96.dp,
    modifier: Modifier = Modifier
) {
    val snapshot = uiState.pondSnapshot
    val today = LocalDate.now()
    val dateFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy")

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

        // Top Material 3 Expressive Floating Pill HUD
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
                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.84f),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                    ) {
                        IconButton(
                            onClick = { onSelectDate(uiState.selectedDate.minusDays(1)) },
                            enabled = uiState.selectedDate.isAfter(today.minusDays(30)),
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                Icons.Rounded.ChevronLeft,
                                contentDescription = "Previous day",
                                tint = Color.White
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
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(if (isLive) Color(0xFF4CAF50) else Color(0xFFFFD54F))
                            )
                            Text(
                                text = if (isLive) {
                                    if (uiState.settings.useDemoMode) "LIVE · DEMO" else "LIVE"
                                } else {
                                    uiState.selectedDate.format(dateFormatter)
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }

                        IconButton(
                            onClick = { onSelectDate(uiState.selectedDate.plusDays(1)) },
                            enabled = uiState.selectedDate.isBefore(today),
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                Icons.Rounded.ChevronRight,
                                contentDescription = "Next day",
                                tint = if (uiState.selectedDate.isBefore(today)) Color.White else Color.Gray
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (snapshot != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.88f),
                            shape = CircleShape,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Spa,
                                    contentDescription = null,
                                    tint = Color(0xFFF8BBD0),
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Lv ${snapshot.harmonyStats.pondLevel}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.84f),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                    ) {
                        IconButton(
                            onClick = onRefresh,
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Refresh,
                                contentDescription = "Refresh pond",
                                tint = Color.White,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }

            if (uiState.selectedDate != today) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.90f),
                    shape = CircleShape
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Viewing historical pond snapshot",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        TextButton(onClick = onJumpToLive) {
                            Text(
                                text = "Back to Live",
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        // Bottom Expressive Koi Roster Strip floating cleanly above the Expressive Floating Nav Bar
        if (snapshot != null && snapshot.fish.isNotEmpty()) {
            LazyRow(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(bottom = bottomContentPadding),
                contentPadding = PaddingValues(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(snapshot.fish, key = { it.config.metric.name }) { fish ->
                    FishRosterChip(
                        fish = fish,
                        hydrationUnit = uiState.settings.hydrationUnit.label,
                        onClick = { onFishTapped(fish.config.metric) }
                    )
                }
            }
        }
    }
}

@Composable
private fun FishRosterChip(
    fish: FishSnapshot,
    hydrationUnit: String,
    onClick: () -> Unit
) {
    val unitOverride = if (fish.config.metric == HealthMetricType.HYDRATION) hydrationUnit else null
    val stateColor = when (fish.vitalState) {
        FishVitalState.THRIVING -> Color(0xFFFFD54F)
        FishVitalState.SWIMMING -> Color(0xFF4DD0E1)
        FishVitalState.SLEEPING -> Color(0xFF90A4AE)
        FishVitalState.DEAD -> Color(0xFFFF5252)
    }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.86f),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, stateColor.copy(alpha = 0.35f)),
        modifier = Modifier
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(13.dp)
                    .clip(CircleShape)
                    .background(Color(fish.config.primaryColorArgb))
            )
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = fish.config.fishName,
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = fish.vitalState.badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = stateColor,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Text(
                    text = fish.config.metric.formatValue(fish.currentValue, unitOverride),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
