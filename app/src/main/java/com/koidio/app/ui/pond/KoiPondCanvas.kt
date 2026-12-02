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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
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
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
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

// 11x11 pixel-art notched lily pad sprite
private val PIXEL_LILY_PAD = arrayOf(
    "...OOOOO...",
    ".OOGGGGGOO.",
    ".OGHGGGGGO.",
    "OGHGGGGGGGO",
    "OGGGGG..OOO",
    "OGGGG......",
    "OGGGGG..OOO",
    "OGGGGGGGGGO",
    ".OGGGGGSGO.",
    ".OOGGGSSOO.",
    "...OOOOO..."
)

// 7x5 pixel-art lotus bloom sprite
private val PIXEL_LOTUS = arrayOf(
    "..P.P..",
    ".PPPPP.",
    "PPPYPPP",
    ".PPPPP.",
    "..PPP.."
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
                ripples.removeAll { (timeSec - it.createdAtSec) > 1.5f }
            }
        }
    }

    val labelPaint = remember {
        android.graphics.Paint().apply {
            isAntiAlias = true
            typeface = android.graphics.Typeface.MONOSPACE
            isFakeBoldText = true
            textSize = 27f
            textAlign = android.graphics.Paint.Align.CENTER
            color = android.graphics.Color.WHITE
            setShadowLayer(4f, 2f, 2f, android.graphics.Color.argb(220, 0, 0, 0))
        }
    }
    val subLabelPaint = remember {
        android.graphics.Paint().apply {
            isAntiAlias = true
            typeface = android.graphics.Typeface.MONOSPACE
            textSize = 22f
            textAlign = android.graphics.Paint.Align.CENTER
            color = android.graphics.Color.argb(235, 195, 244, 248)
            setShadowLayer(4f, 2f, 2f, android.graphics.Color.argb(220, 0, 0, 0))
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { canvasSize = it }
            .pointerInput(fishList) {
                detectTapGestures { tapOffset ->
                    val hit = fishList.firstOrNull { fish ->
                        val motion = motionMap[fish.config.metric] ?: return@firstOrNull false
                        hypot(tapOffset.x - motion.x, tapOffset.y - motion.y) <= 84f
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

            // 1. Stepped pixel-banded water with retro checkerboard dither seams
            drawPixelWaterBands(theme = theme, clarity = harmonyStats.waterClarity, timeSec = timeSec)

            // 2. Pixelated river stones along the pond floor
            drawPixelPondFloorPebbles(theme = theme)

            // 3. Sleeping fish resting on the pond floor
            val sleepingFish = fishList.filter { it.vitalState == FishVitalState.SLEEPING }
            val activeFish = fishList.filter {
                it.vitalState == FishVitalState.SWIMMING || it.vitalState == FishVitalState.THRIVING
            }
            val deadFish = fishList.filter { it.vitalState == FishVitalState.DEAD }

            for (fish in sleepingFish) {
                drawManagedPixelFish(fish, motionMap[fish.config.metric], timeSec, settings, labelPaint, subLabelPaint)
            }

            // 4. Mid-water swimming and thriving fish
            for (fish in activeFish) {
                drawManagedPixelFish(fish, motionMap[fish.config.metric], timeSec, settings, labelPaint, subLabelPaint)
            }

            // 5. Expanding blocky pixel tap ripples
            drawPixelRipples(ripples = ripples, timeSec = timeSec)

            // 6. Dead fish floating belly-up at the top of the pond with red pixel X eyes
            for (fish in deadFish) {
                drawManagedPixelFish(fish, motionMap[fish.config.metric], timeSec, settings, labelPaint, subLabelPaint)
            }

            // 7. Pixel-art lily pads & lotus blooms
            if (settings.showLilyPads) {
                drawPixelLilyPads(
                    theme = theme,
                    lilyPadCount = harmonyStats.lilyPadCount,
                    lotusCount = harmonyStats.lotusBloomCount,
                    timeSec = timeSec
                )
            }

            // 8. Square drifting pixel petals
            if (settings.showFloatingPetals) {
                drawPixelPetals(theme = theme, timeSec = timeSec)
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
    val marginX = 82f
    fishList.forEachIndexed { index, fish ->
        val metric = fish.config.metric
        val state = motionMap.getOrPut(metric) {
            val seed = (index + 1) * 1.41f
            val startX = marginX + ((index * 181f) % (width - marginX * 2f).coerceAtLeast(10f))
            val startY = when (fish.vitalState) {
                FishVitalState.SLEEPING -> height * (0.76f + (index % 3) * 0.03f)
                FishVitalState.DEAD -> height * (0.14f + (index % 3) * 0.025f)
                else -> height * (0.28f + ((index * 0.12f) % 0.38f))
            }
            val dir = if (index % 2 == 0) 1f else -1f
            FishMotionState(
                x = startX,
                y = startY,
                vx = dir * (48f + (index % 3) * 14f),
                vy = sin(seed) * 14f,
                phaseOffset = seed
            )
        }

        when (fish.vitalState) {
            FishVitalState.SLEEPING -> {
                val targetY = height * (0.76f + (index % 3) * 0.028f)
                state.y += (targetY - state.y) * (dt * 2.0f)
                state.vx *= (1f - dt * 1.8f).coerceAtLeast(0.2f)
                if (abs(state.vx) < 3f) state.vx = if (state.vx >= 0f) 3f else -3f
                state.x += state.vx * dt
                state.vy = 0f
            }
            FishVitalState.DEAD -> {
                val targetY = height * (0.14f + (index % 3) * 0.026f)
                state.y += (targetY - state.y) * (dt * 2.2f)
                state.x += sin(timeSec * 0.4f + state.phaseOffset) * 8f * dt
                state.vy = sin(timeSec * 1.0f + state.phaseOffset) * 2f
            }
            FishVitalState.THRIVING -> {
                val targetSpeed = 80f + (index % 3) * 12f
                val wander = sin(timeSec * 0.9f + state.phaseOffset) * 24f
                state.vy += (wander - state.vy) * dt * 1.2f
                val speed = hypot(state.vx, state.vy).coerceAtLeast(1f)
                val scale = targetSpeed / speed
                state.vx = state.vx * (1f - dt) + (state.vx * scale) * dt
                state.vy = state.vy * (1f - dt) + (state.vy * scale) * dt
                state.x += state.vx * dt
                state.y += state.vy * dt

                val minY = height * 0.24f
                val maxY = height * 0.68f
                if (state.y < minY) {
                    state.y = minY
                    state.vy = abs(state.vy) * 0.8f
                } else if (state.y > maxY) {
                    state.y = maxY
                    state.vy = -abs(state.vy) * 0.8f
                }
            }
            FishVitalState.SWIMMING -> {
                val targetSpeed = 54f + (index % 3) * 10f
                val wander = sin(timeSec * 0.65f + state.phaseOffset) * 18f
                state.vy += (wander - state.vy) * dt * 1.0f
                val speed = hypot(state.vx, state.vy).coerceAtLeast(1f)
                val scale = targetSpeed / speed
                state.vx = state.vx * (1f - dt) + (state.vx * scale) * dt
                state.vy = state.vy * (1f - dt) + (state.vy * scale) * dt
                state.x += state.vx * dt
                state.y += state.vy * dt

                val minY = height * 0.26f
                val maxY = height * 0.70f
                if (state.y < minY) {
                    state.y = minY
                    state.vy = abs(state.vy) * 0.8f
                } else if (state.y > maxY) {
                    state.y = maxY
                    state.vy = -abs(state.vy) * 0.8f
                }
            }
        }

        if (state.x < marginX) {
            state.x = marginX
            state.vx = abs(state.vx).coerceAtLeast(18f)
        } else if (state.x > width - marginX) {
            state.x = width - marginX
            state.vx = -abs(state.vx).coerceAtLeast(18f)
        }
    }
}

private fun DrawScope.drawManagedPixelFish(
    fish: FishSnapshot,
    motion: FishMotionState?,
    timeSec: Float,
    settings: PondSettings,
    labelPaint: android.graphics.Paint,
    subLabelPaint: android.graphics.Paint
) {
    if (motion == null) return
    val facingRight = motion.vx >= 0f

    drawKoiFish(
        snapshot = fish,
        center = Offset(motion.x, motion.y),
        facingRight = facingRight,
        timeSec = timeSec,
        phaseOffset = motion.phaseOffset
    )

    if (settings.showFishLabels) {
        val unitOverride = if (fish.config.metric == HealthMetricType.HYDRATION) {
            settings.hydrationUnit.label
        } else null
        val valText = fish.config.metric.formatValue(fish.currentValue, unitOverride)
        val stateSuffix = when (fish.vitalState) {
            FishVitalState.SLEEPING -> " Zzz"
            FishVitalState.THRIVING -> " ★"
            FishVitalState.DEAD -> " X_X"
            FishVitalState.SWIMMING -> ""
        }
        val labelY = motion.y + 46f
        drawContext.canvas.nativeCanvas.drawText(
            "${fish.config.fishName}$stateSuffix",
            motion.x,
            labelY,
            labelPaint
        )
        drawContext.canvas.nativeCanvas.drawText(
            valText,
            motion.x,
            labelY + 25f,
            subLabelPaint
        )
    }
}

private fun DrawScope.drawPixelWaterBands(
    theme: PondTheme,
    clarity: Float,
    timeSec: Float
) {
    val cTop = Color(theme.surfaceGlowArgb)
    val cMid = Color(theme.midWaterArgb)
    val cDeep = Color(theme.deepWaterArgb)

    val bands = listOf(
        cTop,
        lerp(cTop, cMid, 0.5f),
        cMid,
        lerp(cMid, cDeep, 0.5f),
        cDeep
    )
    val bandH = size.height / bands.size
    val ditherPx = 10f

    bands.forEachIndexed { idx, color ->
        val topY = idx * bandH
        drawRect(
            color = color,
            topLeft = Offset(0f, topY),
            size = Size(size.width, bandH + 2f)
        )
        // Retro pixel checkerboard dither between adjacent bands
        if (idx < bands.lastIndex) {
            val nextColor = bands[idx + 1]
            val seamY = topY + bandH - ditherPx
            var x = 0f
            var toggle = false
            while (x < size.width) {
                if (toggle) {
                    drawRect(nextColor, Offset(x, seamY), Size(ditherPx, ditherPx))
                } else {
                    drawRect(color, Offset(x, seamY + ditherPx), Size(ditherPx, ditherPx))
                }
                x += ditherPx
                toggle = !toggle
            }
        }
    }

    // Crisp horizontal pixel water shimmer bars
    val shimmerAlpha = 0.08f + clarity * 0.08f
    val shimmerColor = Color.White.copy(alpha = shimmerAlpha)
    for (i in 0..7) {
        val sx = ((timeSec * (12f + (i % 3) * 6f) + i * 165f) % (size.width + 80f)) - 40f
        val sy = floor((size.height * (0.12f + i * 0.09f)) / 8f) * 8f
        val sw = if (i % 2 == 0) 40f else 24f
        drawRect(shimmerColor, Offset(floor(sx / 4f) * 4f, sy), Size(sw, 6f))
    }
}

private fun DrawScope.drawPixelPondFloorPebbles(theme: PondTheme) {
    val base = Color(theme.pebbleArgb)
    val light = lerp(base, Color.White, 0.18f)
    val dark = lerp(base, Color.Black, 0.30f)
    val p = 8f

    val pebbleXs = listOf(0.08f, 0.21f, 0.36f, 0.52f, 0.68f, 0.83f, 0.94f)
    pebbleXs.forEachIndexed { idx, nx ->
        val cx = floor((size.width * nx) / p) * p
        val cy = floor((size.height * (0.86f + (idx % 2) * 0.03f)) / p) * p
        val w = if (idx % 2 == 0) 5 * p else 4 * p
        drawRect(dark, Offset(cx - w / 2f, cy + p), Size(w, p * 2f))
        drawRect(base, Offset(cx - w / 2f, cy), Size(w, p * 2f))
        drawRect(light, Offset(cx - w / 2f + p, cy), Size(w - 2 * p, p))
    }
}

private fun DrawScope.drawPixelRipples(ripples: List<WaterRipple>, timeSec: Float) {
    val px = 6f
    for (ripple in ripples) {
        val age = (timeSec - ripple.createdAtSec).coerceAtLeast(0f)
        val progress = (age / 1.5f).coerceIn(0f, 1f)
        val alpha = (1f - progress) * 0.55f
        val half = floor((18f + progress * 110f) / px) * px
        val cx = floor(ripple.center.x / px) * px
        val cy = floor(ripple.center.y / px) * px
        val col = Color.White.copy(alpha = alpha)

        // Stepped pixel octagon-ish box ring
        drawRect(col, Offset(cx - half + px, cy - half), Size(half * 2f - 2 * px, px))
        drawRect(col, Offset(cx - half + px, cy + half - px), Size(half * 2f - 2 * px, px))
        drawRect(col, Offset(cx - half, cy - half + px), Size(px, half * 2f - 2 * px))
        drawRect(col, Offset(cx + half - px, cy - half + px), Size(px, half * 2f - 2 * px))
    }
}

private fun DrawScope.drawPixelLilyPads(
    theme: PondTheme,
    lilyPadCount: Int,
    lotusCount: Int,
    timeSec: Float
) {
    val anchors = listOf(
        Triple(0.11f, 0.18f, 6f),
        Triple(0.87f, 0.23f, 7f),
        Triple(0.13f, 0.61f, 6f),
        Triple(0.89f, 0.64f, 6.5f),
        Triple(0.26f, 0.13f, 5f),
        Triple(0.74f, 0.15f, 5.5f),
        Triple(0.08f, 0.41f, 5.5f),
        Triple(0.91f, 0.44f, 6f),
        Triple(0.24f, 0.72f, 5f),
        Triple(0.77f, 0.73f, 5f)
    )

    val padGreen = Color(theme.lilyPadArgb)
    val padLight = lerp(padGreen, Color.White, 0.22f)
    val padDark = lerp(padGreen, Color.Black, 0.25f)
    val padOutline = Color(0xFF0A2416)
    val lotusPetal = Color(theme.lotusPetalArgb)
    val lotusCenter = Color(0xFFFFD54F)

    for (i in 0 until lilyPadCount.coerceAtMost(anchors.size)) {
        val (nx, ny, px) = anchors[i]
        val bobX = floor(sin(timeSec * 0.6f + i * 1.4f) * 1.5f) * px
        val bobY = floor(cos(timeSec * 0.5f + i * 1.1f) * 1.2f) * px
        val originX = floor((size.width * nx) / px) * px - (PIXEL_LILY_PAD[0].length * px) / 2f + bobX
        val originY = floor((size.height * ny) / px) * px - (PIXEL_LILY_PAD.size * px) / 2f + bobY

        // Draw lily pad pixels
        for (r in PIXEL_LILY_PAD.indices) {
            val rowStr = PIXEL_LILY_PAD[r]
            for (c in rowStr.indices) {
                val ch = rowStr[c]
                if (ch == '.') continue
                val col = when (ch) {
                    'O' -> padOutline
                    'H' -> padLight
                    'S' -> padDark
                    else -> padGreen
                }
                drawRect(col, Offset(originX + c * px, originY + r * px), Size(px + 0.5f, px + 0.5f))
            }
        }

        // Draw pixel lotus bloom on earned pads
        if (i < lotusCount) {
            val lx = originX + 2 * px
            val ly = originY + 2 * px
            for (r in PIXEL_LOTUS.indices) {
                val rowStr = PIXEL_LOTUS[r]
                for (c in rowStr.indices) {
                    val ch = rowStr[c]
                    if (ch == '.') continue
                    val col = if (ch == 'Y') lotusCenter else lotusPetal
                    drawRect(col, Offset(lx + c * px, ly + r * px), Size(px + 0.5f, px + 0.5f))
                }
            }
        }
    }
}

private fun DrawScope.drawPixelPetals(theme: PondTheme, timeSec: Float) {
    val petal = Color(theme.lotusPetalArgb).copy(alpha = 0.78f)
    val p = 6f
    for (i in 0..7) {
        val x = floor((((timeSec * (10f + i * 2f) + i * 145f) % (size.width + 40f)) - 20f) / p) * p
        val y = floor((size.height * (0.12f + (i * 0.10f) % 0.72f) + sin(timeSec * 0.8f + i) * 12f) / p) * p
        drawRect(petal, Offset(x, y), Size(p * 2f, p))
        drawRect(petal.copy(alpha = 0.5f), Offset(x + p, y + p), Size(p, p))
    }
}
