package com.koidio.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Water
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.koidio.app.model.FishConfig
import com.koidio.app.ui.history.HistoryStreaksScreen
import com.koidio.app.ui.pond.FishDetailSheet
import com.koidio.app.ui.pond.PondScreen
import com.koidio.app.ui.settings.FishConfigEditorDialog
import com.koidio.app.ui.settings.SettingsScreen

private enum class KoidioTab(val label: String, val icon: ImageVector) {
    POND("Pond", Icons.Rounded.Water),
    HISTORY("Ledger", Icons.Rounded.AutoGraph),
    SETTINGS("Settings", Icons.Rounded.Tune)
}

@Composable
fun KoidioApp(
    viewModel: KoidioViewModel,
    onRequestHealthConnectPermissions: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var currentTab by remember { mutableStateOf(KoidioTab.POND) }
    var editingFishConfig by remember { mutableStateOf<FishConfig?>(null) }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            when (currentTab) {
                KoidioTab.POND -> {
                    PondScreen(
                        uiState = uiState,
                        onFishTapped = { viewModel.selectFish(it) },
                        onHatchFish = { viewModel.hatchNewFish(it) },
                        onSelectDate = { viewModel.selectDate(it) },
                        onJumpToLive = { viewModel.jumpToLiveToday() },
                        onRefresh = { viewModel.refreshData() },
                        bottomContentPadding = 90.dp
                    )
                }
                KoidioTab.HISTORY -> {
                    HistoryStreaksScreen(
                        uiState = uiState,
                        onJumpToDateOnPond = { date ->
                            viewModel.selectDate(date)
                            currentTab = KoidioTab.POND
                        },
                        onHatchFish = { viewModel.hatchNewFish(it) },
                        bottomContentPadding = 104.dp
                    )
                }
                KoidioTab.SETTINGS -> {
                    SettingsScreen(
                        uiState = uiState,
                        onRequestHealthConnectPermissions = onRequestHealthConnectPermissions,
                        onToggleDemoMode = { viewModel.setUseDemoMode(it) },
                        onSimulateDemoDay = { viewModel.simulatePreviousDemoDay() },
                        onToggleFishLabels = { viewModel.updateShowFishLabels(it) },
                        onToggleLilyPads = { viewModel.updateShowLilyPads(it) },
                        onAnimationSpeedChanged = { viewModel.updateAnimationSpeed(it) },
                        onRefreshIntervalChanged = { viewModel.updateRefreshSeconds(it) },
                        onHydrationUnitChanged = { viewModel.updateHydrationUnit(it) },
                        onToggleFishEnabled = { config, enabled ->
                            viewModel.updateFishConfig(config.copy(enabled = enabled))
                        },
                        onEditFish = { config -> editingFishConfig = config },
                        bottomContentPadding = 104.dp
                    )
                }
            }

            ExpressiveFloatingNavBar(
                currentTab = currentTab,
                onSelectTab = { currentTab = it },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 14.dp)
            )
        }
    }

    val selectedFish = uiState.selectedFishMetric?.let { metric ->
        uiState.pondSnapshot?.fish?.find { it.config.metric == metric }
    }
    if (selectedFish != null) {
        FishDetailSheet(
            fish = selectedFish,
            settings = uiState.settings,
            isLiveToday = uiState.pondSnapshot?.isLiveToday == true,
            onDismiss = { viewModel.selectFish(null) },
            onEditFish = {
                viewModel.selectFish(null)
                editingFishConfig = selectedFish.config
            },
            onBuryNow = { viewModel.buryDeadFishNow(selectedFish) },
            onBuryAndHatch = { viewModel.buryAndHatchFish(selectedFish) },
            onDemoValueChanged = { newVal ->
                viewModel.updateDemoMetricValue(selectedFish.config.metric, newVal)
            }
        )
    }

    editingFishConfig?.let { config ->
        FishConfigEditorDialog(
            initialConfig = config,
            hydrationUnitLabel = uiState.settings.hydrationUnit.label,
            onDismiss = { editingFishConfig = null },
            onResetDefault = { viewModel.resetFishConfig(config.metric) },
            onSave = { updated ->
                viewModel.updateFishConfig(updated)
                editingFishConfig = null
            }
        )
    }
}

@Composable
private fun ExpressiveFloatingNavBar(
    currentTab: KoidioTab,
    onSelectTab: (KoidioTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f),
        shadowElevation = 12.dp,
        tonalElevation = 8.dp,
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            KoidioTab.entries.forEach { tab ->
                val selected = tab == currentTab
                val containerColor by animateColorAsState(
                    targetValue = if (selected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        Color.Transparent
                    },
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    ),
                    label = "navPillBg"
                )
                val contentColor by animateColorAsState(
                    targetValue = if (selected) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    label = "navPillContent"
                )

                Surface(
                    shape = CircleShape,
                    color = containerColor,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { onSelectTab(tab) }
                ) {
                    Row(
                        modifier = Modifier.padding(
                            horizontal = if (selected) 20.dp else 16.dp,
                            vertical = 12.dp
                        ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            tint = contentColor,
                            modifier = Modifier.size(22.dp)
                        )
                        AnimatedVisibility(
                            visible = selected,
                            enter = fadeIn() + expandHorizontally(
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMedium
                                )
                            ),
                            exit = fadeOut() + shrinkHorizontally()
                        ) {
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = contentColor
                            )
                        }
                    }
                }
            }
        }
    }
}
