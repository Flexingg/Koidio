package com.koidio.app.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.koidio.app.data.HealthConnectAvailability
import com.koidio.app.model.DieRuleMode
import com.koidio.app.model.FishConfig
import com.koidio.app.model.HealthMetricType
import com.koidio.app.model.HydrationUnit
import com.koidio.app.model.PondTheme
import com.koidio.app.ui.KoidioUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    uiState: KoidioUiState,
    onRequestHealthConnectPermissions: () -> Unit,
    onToggleDemoMode: (Boolean) -> Unit,
    onSelectPondTheme: (PondTheme) -> Unit,
    onToggleFishLabels: (Boolean) -> Unit,
    onToggleLilyPads: (Boolean) -> Unit,
    onToggleFloatingPetals: (Boolean) -> Unit,
    onAnimationSpeedChanged: (Float) -> Unit,
    onRefreshIntervalChanged: (Int) -> Unit,
    onHydrationUnitChanged: (HydrationUnit) -> Unit,
    onToggleFishEnabled: (FishConfig, Boolean) -> Unit,
    onEditFish: (FishConfig) -> Unit,
    bottomContentPadding: Dp = 104.dp,
    modifier: Modifier = Modifier
) {
    val settings = uiState.settings
    val syncOptions = listOf(15, 30, 60, 120)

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
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Personalize your Health Connect sync, pond atmosphere, and every koi's rules.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Section 1: Health Connect & Data Source (Expressive Grouped List)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ExpressiveSectionHeader(
                    icon = Icons.Rounded.HealthAndSafety,
                    title = "Health Connect & Sync"
                )

                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    // Top item: Health Connect status + CTA
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = groupItemShape(0, 4),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            val statusText = when {
                                uiState.healthConnectAvailability == HealthConnectAvailability.NOT_SUPPORTED ->
                                    "Health Connect not available on this device"
                                uiState.healthConnectAvailability == HealthConnectAvailability.UPDATE_REQUIRED ->
                                    "Health Connect update required"
                                uiState.hasHealthConnectPermissions ->
                                    "Connected · Live & 30-day historical sync active"
                                else ->
                                    "Ready to connect — grant read permissions"
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "Health Connect",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = statusText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            if (uiState.healthConnectAvailability == HealthConnectAvailability.AVAILABLE) {
                                Button(
                                    onClick = onRequestHealthConnectPermissions,
                                    shape = CircleShape,
                                    contentPadding = PaddingValues(vertical = 13.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = if (uiState.hasHealthConnectPermissions) {
                                            "Manage Health Connect Permissions"
                                        } else {
                                            "Connect Health Connect"
                                        },
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        }
                    }

                    // Middle item 1: Demo Mode switch
                    ExpressiveSwitchItem(
                        title = "Interactive Demo Mode",
                        subtitle = "Simulated live & 30-day data with test sliders",
                        checked = settings.useDemoMode,
                        shape = groupItemShape(1, 4),
                        onCheckedChange = onToggleDemoMode
                    )

                    // Middle item 2: Hydration Unit Segmented Button
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = groupItemShape(2, 4),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Hydration Unit",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Display & threshold unit",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            SingleChoiceSegmentedButtonRow {
                                HydrationUnit.entries.forEachIndexed { index, unit ->
                                    SegmentedButton(
                                        selected = settings.hydrationUnit == unit,
                                        onClick = { onHydrationUnitChanged(unit) },
                                        shape = SegmentedButtonDefaults.itemShape(
                                            index = index,
                                            count = HydrationUnit.entries.size
                                        )
                                    ) {
                                        Text(unit.label, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }

                    // Bottom item: Live Sync Interval Segmented Button
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = groupItemShape(3, 4),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Live Refresh Interval",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                syncOptions.forEachIndexed { index, sec ->
                                    SegmentedButton(
                                        selected = settings.liveRefreshSeconds == sec,
                                        onClick = { onRefreshIntervalChanged(sec) },
                                        shape = SegmentedButtonDefaults.itemShape(
                                            index = index,
                                            count = syncOptions.size
                                        )
                                    ) {
                                        Text("${sec}s", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Section 2: Pond Theme & Ambiance (Expressive Grouped List)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ExpressiveSectionHeader(
                    icon = Icons.Rounded.Palette,
                    title = "Pond Theme & Atmosphere"
                )

                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    // Theme selector
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = groupItemShape(0, 5),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Pond Theme",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 18.dp)
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(PondTheme.entries) { theme ->
                                    val selected = settings.pondTheme == theme
                                    Surface(
                                        shape = RoundedCornerShape(22.dp),
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.primaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainerHigh
                                        },
                                        border = BorderStroke(
                                            width = if (selected) 2.dp else 1.dp,
                                            color = if (selected) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                Color.Transparent
                                            }
                                        ),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(22.dp))
                                            .clickable { onSelectPondTheme(theme) }
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier.padding(10.dp)
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .size(width = 88.dp, height = 52.dp)
                                                    .clip(RoundedCornerShape(16.dp))
                                                    .background(
                                                        Brush.verticalGradient(
                                                            listOf(
                                                                Color(theme.surfaceGlowArgb),
                                                                Color(theme.midWaterArgb),
                                                                Color(theme.deepWaterArgb)
                                                            )
                                                        )
                                                    )
                                            ) {
                                                if (selected) {
                                                    Surface(
                                                        shape = CircleShape,
                                                        color = MaterialTheme.colorScheme.primary
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Check,
                                                            contentDescription = "Selected",
                                                            tint = MaterialTheme.colorScheme.onPrimary,
                                                            modifier = Modifier
                                                                .padding(4.dp)
                                                                .size(16.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            Spacer(Modifier.size(6.dp))
                                            Text(
                                                text = theme.displayName,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    ExpressiveSwitchItem(
                        title = "Floating Fish Labels",
                        subtitle = "Show fish name and live value on the pond",
                        checked = settings.showFishLabels,
                        shape = groupItemShape(1, 5),
                        onCheckedChange = onToggleFishLabels
                    )
                    ExpressiveSwitchItem(
                        title = "Lily Pads & Lotus Blooms",
                        subtitle = "More blooms appear as your harmony streak grows",
                        checked = settings.showLilyPads,
                        shape = groupItemShape(2, 5),
                        onCheckedChange = onToggleLilyPads
                    )
                    ExpressiveSwitchItem(
                        title = "Drifting Water Petals",
                        subtitle = "Gentle floating petals across the water surface",
                        checked = settings.showFloatingPetals,
                        shape = groupItemShape(3, 5),
                        onCheckedChange = onToggleFloatingPetals
                    )

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = groupItemShape(4, 5),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Swim Speed",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = String.format("%.1fx", settings.animationSpeed),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Slider(
                                value = settings.animationSpeed,
                                onValueChange = onAnimationSpeedChanged,
                                valueRange = 0.4f..1.8f
                            )
                        }
                    }
                }
            }
        }

        // Section 3: Per-Metric Koi Fish Roster (Expressive Grouped List)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ExpressiveSectionHeader(
                    icon = Icons.Rounded.WaterDrop,
                    title = "Koi Fish Roster"
                )

                val metrics = HealthMetricType.entries
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    metrics.forEachIndexed { index, metric ->
                        val config = settings.configFor(metric)
                        val unitOverride = if (metric == HealthMetricType.HYDRATION) {
                            settings.hydrationUnit.label
                        } else null
                        ExpressiveFishSettingsRow(
                            config = config,
                            unitOverride = unitOverride,
                            shape = groupItemShape(index, metrics.size),
                            onToggleEnabled = { enabled -> onToggleFishEnabled(config, enabled) },
                            onEdit = { onEditFish(config) }
                        )
                    }
                }
            }
        }
    }
}

private fun groupItemShape(index: Int, count: Int): RoundedCornerShape {
    return when {
        count <= 1 -> RoundedCornerShape(26.dp)
        index == 0 -> RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp, bottomStart = 6.dp, bottomEnd = 6.dp)
        index == count - 1 -> RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 26.dp, bottomEnd = 26.dp)
        else -> RoundedCornerShape(6.dp)
    }
}

@Composable
private fun ExpressiveSectionHeader(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(horizontal = 4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun ExpressiveSwitchItem(
    title: String,
    subtitle: String,
    checked: Boolean,
    shape: RoundedCornerShape,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = shape,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}

@Composable
private fun ExpressiveFishSettingsRow(
    config: FishConfig,
    unitOverride: String?,
    shape: RoundedCornerShape,
    onToggleEnabled: (Boolean) -> Unit,
    onEdit: () -> Unit
) {
    val wakeStr = config.metric.formatValue(config.sleepThreshold, unitOverride)
    val thriveStr = config.metric.formatValue(config.thriveThreshold, unitOverride)
    val dieStr = when (config.dieRule.mode) {
        DieRuleMode.NONE -> "Die Off"
        DieRuleMode.OVER_THRESHOLD -> "Die ≥ ${config.metric.formatValue(config.dieRule.overThreshold, unitOverride)}"
        DieRuleMode.UNDER_BY_TIME -> "Die < ${config.metric.formatValue(config.dieRule.underThreshold, unitOverride)} @ ${config.dieRule.formatDeadline()}"
        DieRuleMode.BOTH -> "Die: Ceiling & ${config.dieRule.formatDeadline()}"
    }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = shape,
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(onClick = onEdit)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(Color(config.primaryColorArgb))
                    .border(2.5.dp, Color(config.accentColorArgb), CircleShape)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "${config.fishName} · ${config.metric.displayName}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Wake $wakeStr · Thrive $thriveStr",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "$dieStr · ${config.pattern.label}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
            }
            FilledTonalIconButton(
                onClick = onEdit,
                modifier = Modifier.size(38.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = "Edit fish",
                    modifier = Modifier.size(18.dp)
                )
            }
            Switch(
                checked = config.enabled,
                onCheckedChange = onToggleEnabled
            )
        }
    }
}
