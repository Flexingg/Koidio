package com.koidio.app.ui.settings

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.koidio.app.data.HealthConnectAvailability
import com.koidio.app.model.FishConfig
import com.koidio.app.model.GoalDirection
import com.koidio.app.model.HealthMetricType
import com.koidio.app.model.HydrationUnit
import com.koidio.app.ui.KoidioUiState
import com.koidio.app.ui.theme.ExpressiveCloverShape
import com.koidio.app.ui.theme.ExpressiveScallopShape
import com.koidio.app.ui.theme.ExpressiveSprings
import com.koidio.app.ui.theme.ExpressiveWavyDivider
import com.koidio.app.ui.theme.bouncyClickable

@Composable
fun SettingsScreen(
    uiState: KoidioUiState,
    onRequestHealthConnectPermissions: () -> Unit,
    onToggleDemoMode: (Boolean) -> Unit,
    onSimulateDemoDay: () -> Unit,
    onToggleFishLabels: (Boolean) -> Unit,
    onToggleLilyPads: (Boolean) -> Unit,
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
                    text = "Configure Health Connect, surplus & debt markers, and every koi's colors.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Section 1: Health Connect & Sync
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ExpressiveSectionBadgeHeader(
                    icon = Icons.Rounded.HealthAndSafety,
                    title = "Health Connect & Sync",
                    badgeContainer = MaterialTheme.colorScheme.primaryContainer,
                    badgeTint = MaterialTheme.colorScheme.onPrimaryContainer
                )

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = groupItemShape(0, 4),
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateContentSize(animationSpec = ExpressiveSprings.gentleBouncy())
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
                                    "Connected · Syncing daily metrics since pond birth"
                                else ->
                                    "Ready to connect — grant read permissions"
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "Health Connect",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold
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
                                    contentPadding = PaddingValues(vertical = 14.dp),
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

                    // Demo Mode + optional Day Simulator
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = groupItemShape(1, 4),
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateContentSize(animationSpec = ExpressiveSprings.gentleBouncy())
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                    Text(
                                        text = "Interactive Demo Mode",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = "Test sliders & multi-day debt/surplus simulation",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(checked = settings.useDemoMode, onCheckedChange = onToggleDemoMode)
                            }
                            if (settings.useDemoMode) {
                                FilledTonalButton(
                                    onClick = onSimulateDemoDay,
                                    shape = CircleShape,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Rounded.FastForward, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.size(8.dp))
                                    Text("Simulate +1 Completed Day")
                                }
                            }
                        }
                    }

                    // Water unit selector (L / fl oz / mL)
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = groupItemShape(2, 4),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Water Unit",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                HydrationUnit.entries.forEach { unit ->
                                    ExpressiveMorphingChoicePill(
                                        label = unit.label,
                                        selected = settings.hydrationUnit == unit,
                                        onClick = { onHydrationUnitChanged(unit) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }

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
                                fontWeight = FontWeight.ExtraBold
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                syncOptions.forEach { sec ->
                                    ExpressiveMorphingChoicePill(
                                        label = "${sec}s",
                                        selected = settings.liveRefreshSeconds == sec,
                                        onClick = { onRefreshIntervalChanged(sec) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item { ExpressiveWavyDivider() }

        // Section 2: Minimalist Pond Display
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ExpressiveSectionBadgeHeader(
                    icon = Icons.Rounded.Spa,
                    title = "Pond Display",
                    badgeContainer = MaterialTheme.colorScheme.secondaryContainer,
                    badgeTint = MaterialTheme.colorScheme.onSecondaryContainer
                )

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    ExpressiveBouncySwitchItem(
                        title = "Bottom Metric Strip",
                        subtitle = "Show color-coded monospace metrics & balances",
                        checked = settings.showFishLabels,
                        shape = groupItemShape(0, 3),
                        onCheckedChange = onToggleFishLabels
                    )
                    ExpressiveBouncySwitchItem(
                        title = "Pixel Lily Pads",
                        subtitle = "Minimalist sage-green lily pads floating on the water",
                        checked = settings.showLilyPads,
                        shape = groupItemShape(1, 3),
                        onCheckedChange = onToggleLilyPads
                    )

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = groupItemShape(2, 3),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Swim Speed",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = String.format("%.1fx", settings.animationSpeed),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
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

        item { ExpressiveWavyDivider() }

        // Section 3: Koi Fish Roster & Ledger Rules
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ExpressiveSectionBadgeHeader(
                    icon = Icons.Rounded.WaterDrop,
                    title = "Koi Fish & Ledger Rules",
                    badgeContainer = MaterialTheme.colorScheme.tertiaryContainer,
                    badgeTint = MaterialTheme.colorScheme.onTertiaryContainer
                )

                val metrics = HealthMetricType.entries
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    metrics.forEachIndexed { index, metric ->
                        val config = settings.configFor(metric)
                        val unitOverride = if (metric == HealthMetricType.HYDRATION) {
                            settings.hydrationUnit.label
                        } else null
                        ExpressiveBouncyFishRow(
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
        count <= 1 -> RoundedCornerShape(28.dp)
        index == 0 -> RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp, bottomStart = 8.dp, bottomEnd = 8.dp)
        index == count - 1 -> RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 28.dp, bottomEnd = 28.dp)
        else -> RoundedCornerShape(8.dp)
    }
}

@Composable
private fun ExpressiveSectionBadgeHeader(
    icon: ImageVector,
    title: String,
    badgeContainer: Color,
    badgeTint: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.padding(horizontal = 4.dp)
    ) {
        Surface(
            shape = ExpressiveCloverShape,
            color = badgeContainer,
            modifier = Modifier.size(36.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = badgeTint,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

@Composable
private fun ExpressiveMorphingChoicePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cornerRadius by animateDpAsState(
        targetValue = if (selected) 12.dp else 24.dp,
        animationSpec = ExpressiveSprings.bouncyShape(),
        label = "choiceCorner"
    )
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.05f else 0.96f,
        animationSpec = ExpressiveSprings.bouncySpatial(),
        label = "choiceScale"
    )
    val bgColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHighest
        },
        label = "choiceBg"
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        label = "choiceText"
    )

    Surface(
        color = bgColor,
        shape = RoundedCornerShape(cornerRadius),
        border = if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
        modifier = modifier
            .scale(scale)
            .clip(RoundedCornerShape(cornerRadius))
            .bouncyClickable(onClick = onClick)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.ExtraBold,
                color = textColor
            )
        }
    }
}

@Composable
private fun ExpressiveBouncySwitchItem(
    title: String,
    subtitle: String,
    checked: Boolean,
    shape: RoundedCornerShape,
    onCheckedChange: (Boolean) -> Unit
) {
    val bgColor by animateColorAsState(
        targetValue = if (checked) {
            MaterialTheme.colorScheme.surfaceContainerHigh
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        label = "switchRowBg"
    )
    val scale by animateFloatAsState(
        targetValue = if (checked) 1.0f else 0.99f,
        animationSpec = ExpressiveSprings.bouncySpatial(),
        label = "switchRowScale"
    )

    Surface(
        color = bgColor,
        shape = shape,
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale)
            .clip(shape)
            .bouncyClickable(pressedScale = 0.97f) { onCheckedChange(!checked) }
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
                    fontWeight = FontWeight.ExtraBold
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
private fun ExpressiveBouncyFishRow(
    config: FishConfig,
    unitOverride: String?,
    shape: RoundedCornerShape,
    onToggleEnabled: (Boolean) -> Unit,
    onEdit: () -> Unit
) {
    val rules = config.ledgerRules
    val ledgerSummary = when (rules.direction) {
        GoalDirection.AT_LEAST -> {
            val d = config.metric.formatValue(rules.debtThreshold, unitOverride)
            val maxD = config.metric.formatValue(rules.maxDebtBeforeDeath, unitOverride)
            "Debt < $d · Kill -$maxD"
        }
        GoalDirection.AT_MOST -> {
            val s = config.metric.formatValue(rules.surplusThreshold, unitOverride)
            val maxS = config.metric.formatValue(rules.maxSurplusBeforeDeath, unitOverride)
            "Surplus > $s · Kill +$maxS"
        }
        GoalDirection.TARGET_RANGE -> {
            val low = config.metric.formatValue(rules.debtThreshold, unitOverride)
            val high = config.metric.formatValue(rules.surplusThreshold, unitOverride)
            "Range $low–$high"
        }
    }

    val avatarScale by animateFloatAsState(
        targetValue = if (config.enabled) 1.06f else 0.86f,
        animationSpec = ExpressiveSprings.bouncySpatial(),
        label = "fishAvatarScale"
    )
    val avatarRotation by animateFloatAsState(
        targetValue = if (config.enabled) 0f else -18f,
        animationSpec = ExpressiveSprings.bouncySpatial(),
        label = "fishAvatarRot"
    )
    val rowBg by animateColorAsState(
        targetValue = if (config.enabled) {
            MaterialTheme.colorScheme.surfaceContainerHigh
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        label = "fishRowBg"
    )

    val avatarShape = if (config.enabled) {
        ExpressiveScallopShape(lobes = 8, depthFraction = 0.11f)
    } else {
        RoundedCornerShape(14.dp)
    }

    Surface(
        color = rowBg,
        shape = shape,
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .bouncyClickable(pressedScale = 0.96f, onClick = onEdit)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .scale(avatarScale)
                    .rotate(avatarRotation)
                    .clip(avatarShape)
                    .background(
                        Color(config.primaryColorArgb).copy(alpha = if (config.enabled) 1f else 0.45f)
                    )
                    .border(
                        width = 2.5.dp,
                        color = Color(config.accentColorArgb).copy(alpha = if (config.enabled) 0.95f else 0.35f),
                        shape = avatarShape
                    )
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
                    text = "Goal ${config.metric.formatValue(config.goalTarget, unitOverride)} · Thrive ${config.metric.formatValue(config.thriveThreshold, unitOverride)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = ledgerSummary,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }

            Surface(
                shape = ExpressiveCloverShape,
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier
                    .size(40.dp)
                    .clip(ExpressiveCloverShape)
                    .bouncyClickable(onClick = onEdit)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Edit fish",
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Switch(
                checked = config.enabled,
                onCheckedChange = onToggleEnabled
            )
        }
    }
}
