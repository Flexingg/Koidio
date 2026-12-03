package com.koidio.app.ui.settings

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.koidio.app.model.FishConfig
import com.koidio.app.model.GoalDirection
import com.koidio.app.model.HealthMetricType
import com.koidio.app.model.KoiColorPresets
import com.koidio.app.model.KoiPattern
import com.koidio.app.model.LedgerRules
import com.koidio.app.ui.theme.ExpressiveScallopShape
import com.koidio.app.ui.theme.ExpressiveSprings
import com.koidio.app.ui.theme.bouncyClickable

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun FishConfigEditorDialog(
    initialConfig: FishConfig,
    hydrationUnitLabel: String,
    onDismiss: () -> Unit,
    onResetDefault: () -> Unit,
    onSave: (FishConfig) -> Unit
) {
    val unit = if (initialConfig.metric == HealthMetricType.HYDRATION) {
        hydrationUnitLabel
    } else {
        initialConfig.metric.defaultUnit
    }
    val initRules = initialConfig.ledgerRules

    var fishName by remember(initialConfig) { mutableStateOf(initialConfig.fishName) }
    var primaryArgb by remember(initialConfig) { mutableStateOf(initialConfig.primaryColorArgb) }
    var accentArgb by remember(initialConfig) { mutableStateOf(initialConfig.accentColorArgb) }
    var pattern by remember(initialConfig) { mutableStateOf(initialConfig.pattern) }

    var sleepText by remember(initialConfig) { mutableStateOf(formatNum(initialConfig.sleepThreshold)) }
    var thriveText by remember(initialConfig) { mutableStateOf(formatNum(initialConfig.thriveThreshold)) }
    var goalText by remember(initialConfig) { mutableStateOf(formatNum(initialConfig.goalTarget)) }

    var direction by remember(initialConfig) { mutableStateOf(initRules.direction) }
    var debtTriggerText by remember(initialConfig) { mutableStateOf(formatNum(initRules.debtThreshold)) }
    var surplusTriggerText by remember(initialConfig) { mutableStateOf(formatNum(initRules.surplusThreshold)) }
    var maxDebtKillText by remember(initialConfig) { mutableStateOf(formatNum(initRules.maxDebtBeforeDeath)) }
    var maxSurplusKillText by remember(initialConfig) { mutableStateOf(formatNum(initRules.maxSurplusBeforeDeath)) }
    var dailyOverKillText by remember(initialConfig) { mutableStateOf(formatNum(initRules.dailyOverKill)) }
    var dailyUnderKillText by remember(initialConfig) { mutableStateOf(formatNum(initRules.dailyUnderKill)) }
    var deadlineHour by remember(initialConfig) { mutableIntStateOf(initRules.deadlineHour) }
    var deadlineMinute by remember(initialConfig) { mutableIntStateOf(initRules.deadlineMinute) }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scallopShape = remember { ExpressiveScallopShape(lobes = 8, depthFraction = 0.11f) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 34.dp, topEnd = 34.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Expressive Scalloped Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(scallopShape)
                        .background(Color(primaryArgb))
                        .border(3.dp, Color(accentArgb), scallopShape)
                )
                Column {
                    Text(
                        text = "Customize ${initialConfig.metric.displayName}",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Color, surplus/debt markers & lethal range",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Section 1: Name, Color Swatches, Pattern
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    OutlinedTextField(
                        value = fishName,
                        onValueChange = { fishName = it },
                        label = { Text("Fish Name") },
                        shape = RoundedCornerShape(20.dp),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text(
                        text = "Koi Color",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        KoiColorPresets.palette.forEach { preset ->
                            val selected = preset.primaryArgb == primaryArgb
                            val scale by animateFloatAsState(
                                targetValue = if (selected) 1.20f else 0.96f,
                                animationSpec = ExpressiveSprings.bouncySpatial(),
                                label = "swatchScale"
                            )
                            val swatchShape = if (selected) scallopShape else CircleShape

                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(44.dp)
                                    .scale(scale)
                                    .clip(swatchShape)
                                    .background(Color(preset.primaryArgb))
                                    .border(
                                        width = if (selected) 3.dp else 1.5.dp,
                                        color = if (selected) Color.White else Color(preset.accentArgb).copy(alpha = 0.5f),
                                        shape = swatchShape
                                    )
                                    .bouncyClickable {
                                        primaryArgb = preset.primaryArgb
                                        accentArgb = preset.accentArgb
                                    }
                            ) {
                                androidx.compose.animation.AnimatedVisibility(
                                    visible = selected,
                                    enter = scaleIn(animationSpec = ExpressiveSprings.bouncySpatial()) + fadeIn(),
                                    exit = scaleOut() + fadeOut()
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "Selected",
                                        tint = Color.Black.copy(alpha = 0.85f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = "Markings",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        KoiPattern.entries.forEach { p ->
                            ExpressiveBouncyChip(
                                label = p.label,
                                selected = pattern == p,
                                onClick = { pattern = p }
                            )
                        }
                    }
                }
            }

            // Section 2: Daily Wake, Thrive & Goal Points
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Daily Targets ($unit)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    OutlinedTextField(
                        value = sleepText,
                        onValueChange = { sleepText = it },
                        label = { Text("Wake Point ($unit)") },
                        supportingText = { Text("Below this, the fish sleeps calmly") },
                        shape = RoundedCornerShape(20.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = thriveText,
                        onValueChange = { thriveText = it },
                        label = { Text("Thrive Point ($unit)") },
                        supportingText = { Text("Ending the day thriving grows this koi slightly bigger") },
                        shape = RoundedCornerShape(20.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = goalText,
                        onValueChange = { goalText = it },
                        label = { Text("Daily Goal ($unit)") },
                        supportingText = { Text("Beating this goal pays down accumulated debt or surplus") },
                        shape = RoundedCornerShape(20.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Section 3: Surplus & Debt Ledger + Over/Under Kill Range
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(animationSpec = ExpressiveSprings.gentleBouncy())
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Surplus & Debt Mode",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.secondary
                    )

                    // Quick Cutting / Bulking / Maintenance shortcuts for Calories!
                    if (initialConfig.metric == HealthMetricType.CALORIES) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ExpressiveBouncyChip(
                                label = "Cutting",
                                selected = direction == GoalDirection.AT_MOST,
                                onClick = {
                                    direction = GoalDirection.AT_MOST
                                    goalText = "2000"
                                    thriveText = "1850"
                                    surplusTriggerText = "2000"
                                    maxSurplusKillText = "1500"
                                    dailyOverKillText = "3200"
                                }
                            )
                            ExpressiveBouncyChip(
                                label = "Bulking",
                                selected = direction == GoalDirection.AT_LEAST,
                                onClick = {
                                    direction = GoalDirection.AT_LEAST
                                    goalText = "2800"
                                    thriveText = "2700"
                                    debtTriggerText = "2500"
                                    maxDebtKillText = "1800"
                                    dailyOverKillText = "4200"
                                }
                            )
                            ExpressiveBouncyChip(
                                label = "Maintain",
                                selected = direction == GoalDirection.TARGET_RANGE,
                                onClick = {
                                    direction = GoalDirection.TARGET_RANGE
                                    goalText = "2200"
                                    debtTriggerText = "1900"
                                    surplusTriggerText = "2450"
                                    maxDebtKillText = "1500"
                                    maxSurplusKillText = "1500"
                                }
                            )
                        }
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            GoalDirection.entries.forEach { dir ->
                                ExpressiveBouncyChip(
                                    label = dir.label,
                                    selected = direction == dir,
                                    onClick = { direction = dir }
                                )
                            }
                        }
                    }

                    Text(
                        text = direction.shortHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (direction == GoalDirection.AT_LEAST || direction == GoalDirection.TARGET_RANGE) {
                        OutlinedTextField(
                            value = debtTriggerText,
                            onValueChange = { debtTriggerText = it },
                            label = { Text("Debt Marker — Under ($unit)") },
                            supportingText = { Text("Days under this accumulate debt you must make up") },
                            shape = RoundedCornerShape(20.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = maxDebtKillText,
                            onValueChange = { maxDebtKillText = it },
                            label = { Text("Lethal Debt Limit ($unit, 0 = off)") },
                            supportingText = { Text("Fish dies if accumulated debt reaches this") },
                            shape = RoundedCornerShape(20.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (direction == GoalDirection.AT_MOST || direction == GoalDirection.TARGET_RANGE) {
                        OutlinedTextField(
                            value = surplusTriggerText,
                            onValueChange = { surplusTriggerText = it },
                            label = { Text("Surplus Marker — Over ($unit)") },
                            supportingText = { Text("Days over this accumulate surplus you must work down") },
                            shape = RoundedCornerShape(20.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = maxSurplusKillText,
                            onValueChange = { maxSurplusKillText = it },
                            label = { Text("Lethal Surplus Limit ($unit, 0 = off)") },
                            supportingText = { Text("Fish dies if accumulated surplus reaches this") },
                            shape = RoundedCornerShape(20.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Text(
                        text = "Single-Day Over / Under Kill Range",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = dailyUnderKillText,
                            onValueChange = { dailyUnderKillText = it },
                            label = { Text("Min Kill ($unit)") },
                            shape = RoundedCornerShape(18.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = dailyOverKillText,
                            onValueChange = { dailyOverKillText = it },
                            label = { Text("Max Kill ($unit)") },
                            shape = RoundedCornerShape(18.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if ((dailyUnderKillText.toDoubleOrNull() ?: 0.0) > 0.0) {
                        val previewRules = LedgerRules(deadlineHour = deadlineHour, deadlineMinute = deadlineMinute)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Min Kill Deadline",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Text(
                                    text = previewRules.formatDeadline(),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                )
                            }
                        }
                        Slider(
                            value = (deadlineHour * 2 + if (deadlineMinute >= 30) 1 else 0).toFloat(),
                            onValueChange = { step ->
                                val idx = step.toInt().coerceIn(0, 47)
                                deadlineHour = idx / 2
                                deadlineMinute = if (idx % 2 == 1) 30 else 0
                            },
                            valueRange = 0f..47f,
                            steps = 46
                        )
                    }
                }
            }

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilledTonalButton(
                    onClick = {
                        onResetDefault()
                        onDismiss()
                    },
                    shape = CircleShape,
                    contentPadding = PaddingValues(vertical = 15.dp),
                    modifier = Modifier.weight(0.42f)
                ) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Reset")
                }

                Button(
                    onClick = {
                        val updated = initialConfig.copy(
                            fishName = fishName.trim().ifEmpty { initialConfig.metric.defaultFishName },
                            primaryColorArgb = primaryArgb,
                            accentColorArgb = accentArgb,
                            pattern = pattern,
                            sleepThreshold = sleepText.toDoubleOrNull()?.coerceAtLeast(0.0)
                                ?: initialConfig.sleepThreshold,
                            thriveThreshold = thriveText.toDoubleOrNull()?.coerceAtLeast(0.0)
                                ?: initialConfig.thriveThreshold,
                            goalTarget = goalText.toDoubleOrNull()?.coerceAtLeast(0.1)
                                ?: initialConfig.goalTarget,
                            ledgerRules = LedgerRules(
                                direction = direction,
                                debtThreshold = debtTriggerText.toDoubleOrNull()?.coerceAtLeast(0.0)
                                    ?: initRules.debtThreshold,
                                surplusThreshold = surplusTriggerText.toDoubleOrNull()?.coerceAtLeast(0.0)
                                    ?: initRules.surplusThreshold,
                                maxDebtBeforeDeath = maxDebtKillText.toDoubleOrNull()?.coerceAtLeast(0.0)
                                    ?: initRules.maxDebtBeforeDeath,
                                maxSurplusBeforeDeath = maxSurplusKillText.toDoubleOrNull()?.coerceAtLeast(0.0)
                                    ?: initRules.maxSurplusBeforeDeath,
                                dailyOverKill = dailyOverKillText.toDoubleOrNull()?.coerceAtLeast(0.0)
                                    ?: initRules.dailyOverKill,
                                dailyUnderKill = dailyUnderKillText.toDoubleOrNull()?.coerceAtLeast(0.0)
                                    ?: initRules.dailyUnderKill,
                                deadlineHour = deadlineHour,
                                deadlineMinute = deadlineMinute
                            )
                        )
                        onSave(updated)
                    },
                    shape = CircleShape,
                    contentPadding = PaddingValues(vertical = 15.dp),
                    modifier = Modifier.weight(0.58f)
                ) {
                    Text("Save Koi", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun ExpressiveBouncyChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val cornerRadius by animateDpAsState(
        targetValue = if (selected) 12.dp else 24.dp,
        animationSpec = ExpressiveSprings.bouncyShape(),
        label = "chipCorner"
    )
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.05f else 0.97f,
        animationSpec = ExpressiveSprings.bouncySpatial(),
        label = "chipScale"
    )
    val bgColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHighest
        },
        label = "chipBg"
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        label = "chipText"
    )

    Surface(
        color = bgColor,
        shape = RoundedCornerShape(cornerRadius),
        border = if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
        modifier = Modifier
            .scale(scale)
            .clip(RoundedCornerShape(cornerRadius))
            .bouncyClickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = textColor,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
        )
    }
}

private fun formatNum(value: Double): String {
    return if (value % 1.0 == 0.0) value.toLong().toString() else value.toString()
}
