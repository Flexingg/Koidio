package com.koidio.app.ui.pond

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.koidio.app.model.DieRuleMode
import com.koidio.app.model.FishSnapshot
import com.koidio.app.model.FishVitalState
import com.koidio.app.model.HealthMetricType
import com.koidio.app.model.PondSettings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FishDetailSheet(
    fish: FishSnapshot,
    settings: PondSettings,
    isLiveToday: Boolean,
    onDismiss: () -> Unit,
    onEditFish: () -> Unit,
    onDemoValueChanged: (Double) -> Unit
) {
    val unitOverride = if (fish.config.metric == HealthMetricType.HYDRATION) {
        settings.hydrationUnit.label
    } else null

    val stateColor = when (fish.vitalState) {
        FishVitalState.THRIVING -> Color(0xFFFFD54F)
        FishVitalState.SWIMMING -> Color(0xFF4DD0E1)
        FishVitalState.SLEEPING -> Color(0xFF90A4AE)
        FishVitalState.DEAD -> Color(0xFFFF5252)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 34.dp, topEnd = 34.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Expressive Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .background(Color(fish.config.primaryColorArgb))
                        .border(3.dp, Color(fish.config.accentColorArgb), CircleShape)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = fish.config.fishName,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "${fish.config.metric.displayName} · ${fish.streakStats.maturityStage.title}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    color = stateColor.copy(alpha = 0.22f),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, stateColor.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = fish.vitalState.label,
                        color = stateColor,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    )
                }
            }

            // Expressive Metric Hero Container
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(26.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Text(
                            text = fish.config.metric.formatValue(fish.currentValue, unitOverride),
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "Goal ${fish.config.metric.formatValue(fish.config.goalTarget, unitOverride)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    LinearProgressIndicator(
                        progress = { fish.progressToGoal },
                        color = stateColor,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(CircleShape)
                    )
                    Text(
                        text = fish.statusReason,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Expressive Segmented Thresholds Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ExpressiveThresholdPill(
                    label = "Wake",
                    value = fish.config.metric.formatValue(fish.config.sleepThreshold, unitOverride),
                    shape = RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp, topEnd = 6.dp, bottomEnd = 6.dp),
                    modifier = Modifier.weight(1f)
                )
                ExpressiveThresholdPill(
                    label = "Thrive",
                    value = fish.config.metric.formatValue(fish.config.thriveThreshold, unitOverride),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.weight(1f)
                )
                val dieSummary = when (fish.config.dieRule.mode) {
                    DieRuleMode.NONE -> "Off"
                    DieRuleMode.OVER_THRESHOLD -> "≥ ${fish.config.metric.formatValue(fish.config.dieRule.overThreshold, unitOverride)}"
                    DieRuleMode.UNDER_BY_TIME -> "< ${fish.config.metric.formatValue(fish.config.dieRule.underThreshold, unitOverride)} @ ${fish.config.dieRule.formatDeadline()}"
                    DieRuleMode.BOTH -> "Both"
                }
                ExpressiveThresholdPill(
                    label = "Die Point",
                    value = dieSummary,
                    shape = RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp, topEnd = 20.dp, bottomEnd = 20.dp),
                    modifier = Modifier.weight(1f)
                )
            }

            // Long-term streak & growth card
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.tertiaryContainer
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalFireDepartment,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier
                                .padding(10.dp)
                                .size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "${fish.streakStats.currentAliveStreak}-day healthy streak",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Best ${fish.streakStats.bestAliveStreak}d · Thriving ${fish.streakStats.totalThrivingDays}d",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                        )
                    }
                }
            }

            // Interactive Demo Mode live slider
            if (settings.useDemoMode && isLiveToday) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Demo Simulator · Slide to Test States",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Slider(
                            value = fish.currentValue.toFloat()
                                .coerceIn(0f, fish.config.metric.maxSliderBound.toFloat()),
                            onValueChange = { onDemoValueChanged(it.toDouble()) },
                            valueRange = 0f..fish.config.metric.maxSliderBound.toFloat()
                        )
                    }
                }
            }

            Button(
                onClick = onEditFish,
                shape = CircleShape,
                contentPadding = PaddingValues(vertical = 15.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.Tune, contentDescription = null)
                Spacer(Modifier.size(8.dp))
                Text(
                    text = "Customize ${fish.config.fishName}'s Color & Rules",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun ExpressiveThresholdPill(
    label: String,
    value: String,
    shape: RoundedCornerShape,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = shape,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}
