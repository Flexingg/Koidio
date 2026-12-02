package com.koidio.app.ui.settings

import androidx.compose.animation.AnimatedVisibility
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
import com.koidio.app.model.DieRule
import com.koidio.app.model.DieRuleMode
import com.koidio.app.model.FishConfig
import com.koidio.app.model.HealthMetricType
import com.koidio.app.model.KoiColorPresets
import com.koidio.app.model.KoiPattern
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

    var fishName by remember(initialConfig) { mutableStateOf(initialConfig.fishName) }
    var primaryArgb by remember(initialConfig) { mutableStateOf(initialConfig.primaryColorArgb) }
    var accentArgb by remember(initialConfig) { mutableStateOf(initialConfig.accentColorArgb) }
    var pattern by remember(initialConfig) { mutableStateOf(initialConfig.pattern) }

    var sleepText by remember(initialConfig) { mutableStateOf(formatNum(initialConfig.sleepThreshold)) }
    var thriveText by remember(initialConfig) { mutableStateOf(formatNum(initialConfig.thriveThreshold)) }
    var goalText by remember(initialConfig) { mutableStateOf(formatNum(initialConfig.goalTarget)) }

    var dieMode by remember(initialConfig) { mutableStateOf(initialConfig.dieRule.mode) }
    var overText by remember(initialConfig) { mutableStateOf(formatNum(initialConfig.dieRule.overThreshold)) }
    var underText by remember(initialConfig) { mutableStateOf(formatNum(initialConfig.dieRule.underThreshold)) }
    var deadlineHour by remember(initialConfig) { mutableIntStateOf(initialConfig.dieRule.deadlineHour) }
    var deadlineMinute by remember(initialConfig) { mutableIntStateOf(initialConfig.dieRule.deadlineMinute) }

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
                        text = "Color, pixel pattern, wake/thrive & die rules",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Section 1: Name, Bouncy Scalloped Color Swatches, Morphing Pattern Pills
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
                        text = "Koi Color Palette",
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
                        text = "Pixel Scale Pattern",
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

            // Section 2: Vitality Points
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
                        text = "Vitality Points ($unit)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    OutlinedTextField(
                        value = sleepText,
                        onValueChange = { sleepText = it },
                        label = { Text("Sleep / Wake Point ($unit)") },
                        supportingText = { Text("Below this value, fish sleeps on the pond floor") },
                        shape = RoundedCornerShape(20.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = thriveText,
                        onValueChange = { thriveText = it },
                        label = { Text("Thrive Point ($unit)") },
                        supportingText = { Text("At or above this value, fish glows & sparkles") },
                        shape = RoundedCornerShape(20.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = goalText,
                        onValueChange = { goalText = it },
                        label = { Text("Ultimate Daily Goal ($unit)") },
                        shape = RoundedCornerShape(20.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Section 3: Die Point Rule (bouncy animated content size!)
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
                        text = "Die Point Rule",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DieRuleMode.entries.forEach { mode ->
                            ExpressiveBouncyChip(
                                label = mode.label,
                                selected = dieMode == mode,
                                onClick = { dieMode = mode }
                            )
                        }
                    }

                    if (dieMode == DieRuleMode.OVER_THRESHOLD || dieMode == DieRuleMode.BOTH) {
                        OutlinedTextField(
                            value = overText,
                            onValueChange = { overText = it },
                            label = { Text("Overdo Ceiling ($unit)") },
                            supportingText = { Text("Fish flops upside-down with red X eyes if ≥ this") },
                            shape = RoundedCornerShape(20.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (dieMode == DieRuleMode.UNDER_BY_TIME || dieMode == DieRuleMode.BOTH) {
                        OutlinedTextField(
                            value = underText,
                            onValueChange = { underText = it },
                            label = { Text("Minimum Required ($unit)") },
                            supportingText = { Text("Fish dies if below this after the deadline") },
                            shape = RoundedCornerShape(20.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        val previewRule = DieRule(
                            mode = dieMode,
                            deadlineHour = deadlineHour,
                            deadlineMinute = deadlineMinute
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Deadline Time",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Text(
                                    text = previewRule.formatDeadline(),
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

            // Expressive Pill Action Bar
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
                            goalTarget = goalText.toDoubleOrNull()?.coerceAtLeast(1.0)
                                ?: initialConfig.goalTarget,
                            dieRule = DieRule(
                                mode = dieMode,
                                overThreshold = overText.toDoubleOrNull()?.coerceAtLeast(0.0)
                                    ?: initialConfig.dieRule.overThreshold,
                                underThreshold = underText.toDoubleOrNull()?.coerceAtLeast(0.0)
                                    ?: initialConfig.dieRule.underThreshold,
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
