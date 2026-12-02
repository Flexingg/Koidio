package com.koidio.app.ui.pond

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import com.koidio.app.model.FishSnapshot
import com.koidio.app.model.FishVitalState
import com.koidio.app.model.HealthMetricType
import com.koidio.app.model.PondHarmonyStats
import com.koidio.app.model.PondSettings
import com.koidio.app.model.PondTheme
import com.koidio.app.ui.pond.KoiFishRenderer.drawKoiFish
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

private class FishMotionState(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val phaseOffset: Float
)

private data class WaterRipple(
    val center: Offset,
    val createdAtSec: Float
)

@Composable
fun KoiPondCanvas(
    fishList: List<FishSnapshot>,
    harmonyStats: PondHarmonyStats,
    settings: PondSettings,
    onFishTapped: (HealthMetricType) -> Unit,
    modifier: Modifier = Modifier
) {
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var timeSec by remember { mutableFloatStateOf(0f) }
    val motionMap = remember { mutableStateMapOf<HealthMetricType, FishMotionState>() }
    val ripples = remember { mutableStateListOf<WaterRipple>() }

    // Frame-based smooth physics loop
    LaunchedEffect(fishList, settings.animationSpeed) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                val dt = if (lastNanos == 0L) {
                    0.016f
                } else {
                    ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                }
                lastNanos = frameNanos
                timeSec += dt * settings.animationSpeed

                val w = canvasSize.width.toFloat()
                val h = canvasSize.height.toFloat()
                if (w > 100f && h > 100f) {
                    updateFishPhysics(
                        fishList = fishList,
                        motionMap = motionMap,
                        width = w,
                        height = h,
                        dt = dt * settings.animationSpeed,
                        timeSec = timeSec
                    )
                }

                // Prune completed water ripples
                ripples.removeAll { (timeSec - it.createdAtSec) > 1.8f }
            }
        }
    }

    val labelPaint = remember {
        android.graphics.Paint().apply {
            isAntiAlias = true
            textSize = 28f
            textAlign = android.graphics.Paint.Align.CENTER
            color = android.graphics.Color.WHITE
            setShadowLayer(6f, 0f, 2f, android.graphics.Color.argb(180, 0, 0, 0))
        }
    }
    val subLabelPaint = remember {
        android.graphics.Paint().apply {
            isAntiAlias = true
            textSize = 23f
            textAlign = android.graphics.Paint.Align.CENTER
            color = android.graphics.Color.argb(220, 200, 240, 245)
            setShadowLayer(5f, 0f, 2f, android.graphics.Color.argb(180, 0, 0, 0))
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { canvasSize = it }
            .pointerInput(fishList) {
                detectTapGestures { tapOffset ->
                    // Check if user tapped a fish
                    val hit = fishList.firstOrNull { fish ->
                        val motion = motionMap[fish.config.metric] ?: return@firstOrNull false
                        hypot(tapOffset.x - motion.x, tapOffset.y - motion.y) <= 78f
                    }
                    ripples.add(WaterRipple(center = tapOffset, createdAtSec = timeSec))
                    if (hit != null) {
                        onFishTapped(hit.config.metric)
                    }
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val theme = settings.pondTheme

            // 1. Pond water depth gradient
            drawPondWaterBackground(theme = theme, clarity = harmonyStats.waterClarity, timeSec = timeSec)

            // 2. River pebbles along the pond floor
            drawPondFloorPebbles(theme = theme)

            // 3. Sleeping fish first (resting on the pond floor)
            val sleepingFish = fishList.filter { it.vitalState == FishVitalState.SLEEPING }
            val activeFish = fishList.filter {
                it.vitalState == FishVitalState.SWIMMING || it.vitalState == FishVitalState.THRIVING
            }
            val deadFish = fishList.filter { it.vitalState == FishVitalState.DEAD }

            for (fish in sleepingFish) {
                drawManagedFish(fish, motionMap[fish.config.metric], timeSec, settings, labelPaint, subLabelPaint)
            }

            // 4. Mid-water swimming and thriving fish
            for (fish in activeFish) {
                drawManagedFish(fish, motionMap[fish.config.metric], timeSec, settings, labelPaint, subLabelPaint)
            }

            // 5. Water surface shimmer & tap ripples
            drawSurfaceRipples(ripples = ripples, timeSec = timeSec)

            // 6. Dead fish floating at the very top of the pond (upside down with red X eyes)
            for (fish in deadFish) {
                drawManagedFish(fish, motionMap[fish.config.metric], timeSec, settings, labelPaint, subLabelPaint)
            }

            // 7. Lily pads & lotus blooms (grow in count with long-term pond harmony!)
            if (settings.showLilyPads) {
                drawLilyPadsAndLotuses(
                    theme = theme,
                    lilyPadCount = harmonyStats.lilyPadCount,
                    lotusCount = harmonyStats.lotusBloomCount,
                    timeSec = timeSec
                )
            }

            // 8. Drifting floating petals
            if (settings.showFloatingPetals) {
                drawFloatingPetals(theme = theme, timeSec = timeSec)
            }
        }
    }
}

private fun updateFishPhysics(
    fishList: List<FishSnapshot>,
    motionMap: MutableMap<HealthMetricType, FishMotionState>,
    width: Float,
    height: Float,
    dt: Float,
    timeSec: Float
) {
    val marginX = 76f
    fishList.forEachIndexed { index, fish ->
        val metric = fish.config.metric
        val state = motionMap.getOrPut(metric) {
            val seed = (index + 1) * 1.37f
            val startX = marginX + ((index * 173f) % (width - marginX * 2f).coerceAtLeast(10f))
            val startY = when (fish.vitalState) {
                FishVitalState.SLEEPING -> height * (0.80f + (index % 3) * 0.035f)
                FishVitalState.DEAD -> height * (0.12f + (index % 3) * 0.025f)
                else -> height * (0.28f + ((index * 0.13f) % 0.42f))
            }
            val dir = if (index % 2 == 0) 1f else -1f
            FishMotionState(
                x = startX,
                y = startY,
                vx = dir * (52f + (index % 3) * 14f),
                vy = sin(seed) * 16f,
                phaseOffset = seed
            )
        }

        when (fish.vitalState) {
            FishVitalState.SLEEPING -> {
                // Sink gently to pond bottom and rest calmly
                val targetY = height * (0.82f + (index % 3) * 0.03f)
                state.y += (targetY - state.y) * (dt * 1.8f)
                state.vx *= (1f - dt * 1.5f).coerceAtLeast(0.2f)
                if (kotlin.math.abs(state.vx) < 4f) {
                    state.vx = if (state.vx >= 0f) 4f else -4f
                }
                state.x += state.vx * dt
                state.vy = sin(timeSec * 0.8f + state.phaseOffset) * 2f
            }
            FishVitalState.DEAD -> {
                // Float up to the top of the pond and drift slowly belly-up
                val targetY = height * (0.11f + (index % 3) * 0.028f)
                state.y += (targetY - state.y) * (dt * 2.2f)
                val driftVx = sin(timeSec * 0.35f + state.phaseOffset) * 10f
                state.x += driftVx * dt
                state.vy = sin(timeSec * 1.1f + state.phaseOffset) * 3f
            }
            FishVitalState.THRIVING -> {
                val targetSpeed = 84f + (index % 3) * 12f
                val wander = sin(timeSec * 0.9f + state.phaseOffset) * 28f
                state.vy += (wander - state.vy) * dt * 1.2f
                val speed = hypot(state.vx, state.vy).coerceAtLeast(1f)
                val scale = targetSpeed / speed
                state.vx = state.vx * (1f - dt) + (state.vx * scale) * dt
                state.vy = state.vy * (1f - dt) + (state.vy * scale) * dt
                state.x += state.vx * dt
                state.y += state.vy * dt

                val minY = height * 0.22f
                val maxY = height * 0.72f
                if (state.y < minY) {
                    state.y = minY
                    state.vy = kotlin.math.abs(state.vy) * 0.8f
                } else if (state.y > maxY) {
                    state.y = maxY
                    state.vy = -kotlin.math.abs(state.vy) * 0.8f
                }
            }
            FishVitalState.SWIMMING -> {
                val targetSpeed = 58f + (index % 3) * 10f
                val wander = sin(timeSec * 0.65f + state.phaseOffset) * 20f
                state.vy += (wander - state.vy) * dt * 1.0f
                val speed = hypot(state.vx, state.vy).coerceAtLeast(1f)
                val scale = targetSpeed / speed
                state.vx = state.vx * (1f - dt) + (state.vx * scale) * dt
                state.vy = state.vy * (1f - dt) + (state.vy * scale) * dt
                state.x += state.vx * dt
                state.y += state.vy * dt

                val minY = height * 0.25f
                val maxY = height * 0.74f
                if (state.y < minY) {
                    state.y = minY
                    state.vy = kotlin.math.abs(state.vy) * 0.8f
                } else if (state.y > maxY) {
                    state.y = maxY
                    state.vy = -kotlin.math.abs(state.vy) * 0.8f
                }
            }
        }

        // Soft bounce on horizontal walls
        if (state.x < marginX) {
            state.x = marginX
            state.vx = kotlin.math.abs(state.vx).coerceAtLeast(18f)
        } else if (state.x > width - marginX) {
            state.x = width - marginX
            state.vx = -kotlin.math.abs(state.vx).coerceAtLeast(18f)
        }
    }
}

private fun DrawScope.drawManagedFish(
    fish: FishSnapshot,
    motion: FishMotionState?,
    timeSec: Float,
    settings: PondSettings,
    labelPaint: android.graphics.Paint,
    subLabelPaint: android.graphics.Paint
) {
    if (motion == null) return
    val facingRight = motion.vx >= 0f
    val rawAngle = atan2(motion.vy.toDouble(), kotlin.math.abs(motion.vx).toDouble()) * (180.0 / PI)
    val tilt = rawAngle.toFloat().coerceIn(-24f, 24f) * (if (facingRight) 1f else -1f)

    drawKoiFish(
        snapshot = fish,
        center = Offset(motion.x, motion.y),
        facingRight = facingRight,
        tiltDegrees = tilt,
        timeSec = timeSec,
        phaseOffset = motion.phaseOffset
    )

    if (settings.showFishLabels) {
        val unitOverride = if (fish.config.metric == HealthMetricType.HYDRATION) {
            settings.hydrationUnit.label
        } else null
        val valText = fish.config.metric.formatValue(fish.currentValue, unitOverride)
        val stateSuffix = when (fish.vitalState) {
            FishVitalState.SLEEPING -> " · Zzz"
            FishVitalState.THRIVING -> " ★"
            FishVitalState.DEAD -> " ✕"
            FishVitalState.SWIMMING -> ""
        }
        val labelY = motion.y + 42f
        drawContext.canvas.nativeCanvas.drawText(
            "${fish.config.fishName}$stateSuffix",
            motion.x,
            labelY,
            labelPaint
        )
        drawContext.canvas.nativeCanvas.drawText(
            valText,
            motion.x,
            labelY + 26f,
            subLabelPaint
        )
    }
}

private fun DrawScope.drawPondWaterBackground(
    theme: PondTheme,
    clarity: Float,
    timeSec: Float
) {
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color(theme.surfaceGlowArgb),
                Color(theme.midWaterArgb),
                Color(theme.deepWaterArgb)
            )
        )
    )

    // Subtle caustic light bands shimmering across the water
    val causticAlpha = 0.05f + clarity * 0.06f
    for (i in 0..4) {
        val cx = size.width * (0.15f + i * 0.2f) + sin(timeSec * 0.45f + i) * 40f
        val cy = size.height * (0.18f + (i % 2) * 0.16f) + cos(timeSec * 0.35f + i) * 24f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.White.copy(alpha = causticAlpha),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = size.width * 0.32f
            ),
            radius = size.width * 0.32f,
            center = Offset(cx, cy)
        )
    }
}

private fun DrawScope.drawPondFloorPebbles(theme: PondTheme) {
    val pebbleColor = Color(theme.pebbleArgb)
    val pebbleSpecs = listOf(
        Triple(0.10f, 0.94f, 44f),
        Triple(0.22f, 0.96f, 34f),
        Triple(0.36f, 0.93f, 52f),
        Triple(0.51f, 0.96f, 38f),
        Triple(0.67f, 0.94f, 48f),
        Triple(0.81f, 0.96f, 36f),
        Triple(0.92f, 0.93f, 46f)
    )
    for ((nx, ny, r) in pebbleSpecs) {
        drawOval(
            color = pebbleColor.copy(alpha = 0.65f),
            topLeft = Offset(size.width * nx - r, size.height * ny - r * 0.45f),
            size = Size(r * 2f, r * 0.9f)
        )
    }
}

private fun DrawScope.drawSurfaceRipples(ripples: List<WaterRipple>, timeSec: Float) {
    for (ripple in ripples) {
        val age = (timeSec - ripple.createdAtSec).coerceAtLeast(0f)
        val progress = (age / 1.8f).coerceIn(0f, 1f)
        val alpha = (1f - progress) * 0.45f
        val radius = 16f + progress * 145f
        drawCircle(
            color = Color.White.copy(alpha = alpha),
            radius = radius,
            center = ripple.center,
            style = Stroke(width = 2.4f * (1f - progress * 0.6f))
        )
        if (progress > 0.18f) {
            drawCircle(
                color = Color.White.copy(alpha = alpha * 0.6f),
                radius = radius * 0.62f,
                center = ripple.center,
                style = Stroke(width = 1.6f)
            )
        }
    }
}

private fun DrawScope.drawLilyPadsAndLotuses(
    theme: PondTheme,
    lilyPadCount: Int,
    lotusCount: Int,
    timeSec: Float
) {
    val anchors = listOf(
        Triple(0.10f, 0.16f, 42f),
        Triple(0.88f, 0.22f, 48f),
        Triple(0.14f, 0.64f, 38f),
        Triple(0.90f, 0.70f, 44f),
        Triple(0.24f, 0.11f, 32f),
        Triple(0.76f, 0.13f, 34f),
        Triple(0.08f, 0.42f, 36f),
        Triple(0.92f, 0.46f, 38f),
        Triple(0.26f, 0.76f, 30f),
        Triple(0.78f, 0.78f, 32f)
    )

    val padColor = Color(theme.lilyPadArgb)
    val lotusColor = Color(theme.lotusPetalArgb)

    for (i in 0 until lilyPadCount.coerceAtMost(anchors.size)) {
        val (nx, ny, radius) = anchors[i]
        val bobX = sin(timeSec * 0.55f + i * 1.4f) * 5f
        val bobY = cos(timeSec * 0.48f + i * 1.1f) * 4f
        val center = Offset(size.width * nx + bobX, size.height * ny + bobY)

        // Subtle pad shadow
        drawCircle(
            color = Color.Black.copy(alpha = 0.20f),
            radius = radius,
            center = Offset(center.x + 4f, center.y + 8f)
        )

        // Notched lily pad pie arc
        val notchStart = (i * 55f + 20f) % 360f
        drawArc(
            color = padColor.copy(alpha = 0.84f),
            startAngle = notchStart,
            sweepAngle = 328f,
            useCenter = true,
            topLeft = Offset(center.x - radius, center.y - radius),
            size = Size(radius * 2f, radius * 2f)
        )
        drawArc(
            color = Color.White.copy(alpha = 0.14f),
            startAngle = notchStart,
            sweepAngle = 328f,
            useCenter = true,
            topLeft = Offset(center.x - radius, center.y - radius),
            size = Size(radius * 2f, radius * 2f),
            style = Stroke(width = 1.6f)
        )

        // Blooming lotus flower on earned lily pads
        if (i < lotusCount) {
            val petalCount = 7
            val petalLen = radius * 0.52f
            for (p in 0 until petalCount) {
                val angle = (p * (360f / petalCount) + timeSec * 4f) * (PI / 180.0)
                val px = center.x + cos(angle).toFloat() * petalLen * 0.55f
                val py = center.y + sin(angle).toFloat() * petalLen * 0.55f
                drawCircle(
                    color = lotusColor.copy(alpha = 0.90f),
                    radius = petalLen * 0.42f,
                    center = Offset(px, py)
                )
            }
            drawCircle(
                color = Color(0xFFFFD54F),
                radius = radius * 0.18f,
                center = center
            )
        }
    }
}

private fun DrawScope.drawFloatingPetals(theme: PondTheme, timeSec: Float) {
    val petalColor = Color(theme.lotusPetalArgb).copy(alpha = 0.65f)
    for (i in 0..7) {
        val x = ((timeSec * (11f + i * 2f) + i * 140f) % (size.width + 60f)) - 30f
        val y = size.height * (0.10f + (i * 0.11f) % 0.80f) + sin(timeSec * 0.9f + i) * 18f
        val path = Path().apply {
            moveTo(x, y - 6f)
            quadraticTo(x + 8f, y, x, y + 6f)
            quadraticTo(x - 8f, y, x, y - 6f)
            close()
        }
        drawPath(path, color = petalColor)
    }
}
