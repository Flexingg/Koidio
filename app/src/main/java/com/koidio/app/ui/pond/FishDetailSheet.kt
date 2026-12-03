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
import androidx.compose.material.icons.rounded.Balance
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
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
import com.koidio.app.model.FishSnapshot
import com.koidio.app.model.FishVitalState
import com.koidio.app.model.HealthMetricType
import com.koidio.app.model.PondSettings
import com.koidio.app.ui.theme.ExpressiveScallopShape
import java.time.format.DateTimeFormatter
import kotlin.math.floor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FishDetailSheet(
    fish: FishSnapshot,
    settings: PondSettings,
    isLiveToday: Boolean,
    onDismiss: () -> Unit,
    onEditFish: () -> Unit,
    onBuryNow: () -> Unit,
    onBuryAndHatch: () -> Unit,
    onDemoValueChanged: (Double) -> Unit
) {
    val unitOverride = if (fish.config.metric == HealthMetricType.HYDRATION) {
        settings.hydrationUnit.label
    } else null

    val stateColor = when (fish.vitalState) {
        FishVitalState.THRIVING -> Color(fish.config.primaryColorArgb)
        FishVitalState.SWIMMING -> Color(0xFF83AD54)
        FishVitalState.SLEEPING -> Color(0xFF9A92B0)
        FishVitalState.DEAD -> Color(0xFFFF4D6D)
    }

    val lifecycle = fish.lifecycle
    val dateFmt = DateTimeFormatter.ofPattern("MMM d")
    val scallopShape = ExpressiveScallopShape(lobes = 8, depthFraction = 0.11f)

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
                        .size(52.dp)
                        .clip(scallopShape)
                        .background(Color(fish.config.primaryColorArgb))
                        .border(2.5.dp, Color(fish.config.accentColorArgb), scallopShape)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = fish.config.fishName,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "${fish.config.metric.displayName} · Born ${lifecycle.bornDate.format(dateFmt)} · Size ${String.format("%.2fx", lifecycle.sizeScale)}",
                        style = MaterialTheme.typography.bodySmall,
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

            // Current Metric Hero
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

            // Surplus / Debt Ledger & Longevity Cards
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(topStart = 22.dp, bottomStart = 22.dp, topEnd = 6.dp, bottomEnd = 6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Favorite,
                                contentDescription = null,
                                tint = Color(0xFFD96977),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Lifespan",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "${lifecycle.daysAlive}d alive",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "Best ${lifecycle.bestLifeDays}d · ${lifecycle.thrivingDaysEnded}★ grown",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp, topEnd = 22.dp, bottomEnd = 22.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Balance,
                                contentDescription = null,
                                tint = if (lifecycle.lethalMeterProgress > 0.6f) Color(0xFFFF4D6D) else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Surplus / Debt",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = lifecycle.balanceSummary,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                        LinearProgressIndicator(
                            progress = { lifecycle.lethalMeterProgress },
                            color = if (lifecycle.lethalMeterProgress > 0.65f) Color(0xFFFF4D6D) else MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape)
                        )
                    }
                }
            }

            // Dead Fish Graveyard Banner (auto-moves to Graveyard after 24h!)
            if (fish.vitalState == FishVitalState.DEAD) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val hrs = lifecycle.hoursUntilGraveyard ?: 24.0
                        val wholeH = floor(hrs).toInt()
                        val mins = ((hrs - wholeH) * 60).toInt().coerceIn(0, 59)
                        Text(
                            text = "Moves to Fish Graveyard in ${wholeH}h ${mins}m",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = "Dead koi automatically clear from the pond after 24 hours so your pond stays clean.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalButton(
                                onClick = onBuryNow,
                                shape = CircleShape,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Bury Now")
                            }
                            Button(
                                onClick = onBuryAndHatch,
                                shape = CircleShape,
                                modifier = Modifier.weight(1.2f)
                            ) {
                                Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(6.dp))
                                Text("Hatch New")
                            }
                        }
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
                            text = "Demo Simulator · Slide Live Value",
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
                    text = "Customize ${fish.config.fishName}'s Ledger & Color",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}
