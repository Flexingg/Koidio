package com.koidio.app.ui.pond

import android.graphics.Bitmap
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
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.koidio.app.model.FishSnapshot
import com.koidio.app.model.FishVitalState
import com.koidio.app.model.HealthMetricType
import com.koidio.app.model.PondHarmonyStats
import com.koidio.app.model.PondSettings
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

private class FishMotionState(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val phaseOffset: Float
)

private data class ActiveRipple(
    val vx: Float,
    val vy: Float,
    val createdAtSec: Float
)

private const val VIRTUAL_WIDTH = 144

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
    val ripples = remember { mutableStateListOf<ActiveRipple>() }

    val virtualHeight = remember(canvasSize) {
        if (canvasSize.width > 0 && canvasSize.height > 0) {
            ((VIRTUAL_WIDTH.toFloat() * canvasSize.height) / canvasSize.width)
                .roundToInt()
                .coerceIn(180, 360)
        } else {
            288
        }
    }

    val pixelBuffer = remember(virtualHeight) { PixelBuffer(VIRTUAL_WIDTH, virtualHeight) }
    val backingBitmap = remember(virtualHeight) {
        Bitmap.createBitmap(VIRTUAL_WIDTH, virtualHeight, Bitmap.Config.ARGB_8888)
    }

    LaunchedEffect(fishList, settings.animationSpeed, virtualHeight) {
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

                updateVirtualFishPhysics(
                    fishList = fishList,
                    motionMap = motionMap,
                    vw = VIRTUAL_WIDTH.toFloat(),
                    vh = virtualHeight.toFloat(),
                    dt = dt * settings.animationSpeed,
                    timeSec = timeSec
                )
                ripples.removeAll { (timeSec - it.createdAtSec) > 1.4f }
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
            setShadowLayer(5f, 0f, 2f, android.graphics.Color.argb(230, 5, 18, 24))
        }
    }
    val subLabelPaint = remember {
        android.graphics.Paint().apply {
            isAntiAlias = true
            typeface = android.graphics.Typeface.MONOSPACE
            textSize = 22f
            textAlign = android.graphics.Paint.Align.CENTER
            color = android.graphics.Color.argb(235, 194, 245, 248)
            setShadowLayer(4f, 0f, 2f, android.graphics.Color.argb(230, 5, 18, 24))
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { canvasSize = it }
            .pointerInput(fishList, canvasSize, virtualHeight) {
                detectTapGestures { tapOffset ->
                    if (canvasSize.width <= 0 || canvasSize.height <= 0) return@detectTapGestures
                    val vx = (tapOffset.x / canvasSize.width) * VIRTUAL_WIDTH
                    val vy = (tapOffset.y / canvasSize.height) * virtualHeight

                    ripples.add(ActiveRipple(vx = vx, vy = vy, createdAtSec = timeSec))

                    val hit = fishList.firstOrNull { fish ->
                        val m = motionMap[fish.config.metric] ?: return@firstOrNull false
                        hypot(vx - m.x, vy - m.y) <= 18f
                    }
                    if (hit != null) {
                        onFishTapped(hit.config.metric)
                    } else {
                        // Gentle playful nudge to nearby awake koi when tapping water
                        fishList.forEach { fish ->
                            if (fish.vitalState == FishVitalState.SWIMMING || fish.vitalState == FishVitalState.THRIVING) {
                                val m = motionMap[fish.config.metric] ?: return@forEach
                                val dx = vx - m.x
                                val dy = vy - m.y
                                val dist = hypot(dx, dy)
                                if (dist in 6f..48f) {
                                    m.vx = (dx / dist) * 18f
                                    m.vy = (dy / dist) * 8f
                                }
                            }
                        }
                    }
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Observe timeSec to trigger 60fps pixel-buffer redraw
            val t = timeSec

            val placements = fishList.mapNotNull { fish ->
                val m = motionMap[fish.config.metric] ?: return@mapNotNull null
                PixelFishPlacement(
                    snapshot = fish,
                    x = m.x,
                    y = m.y,
                    facingRight = m.vx >= 0f,
                    phaseOffset = m.phaseOffset
                )
            }

            val pixelRipples = ripples.map { r ->
                PixelRipple(x = r.vx, y = r.vy, ageSec = (t - r.createdAtSec).coerceAtLeast(0f))
            }

            PixelPondRenderer.render(
                buffer = pixelBuffer,
                fishPlacements = placements,
                harmonyStats = harmonyStats,
                showLilyPads = settings.showLilyPads,
                showFloatingPetals = settings.showFloatingPetals,
                ripples = pixelRipples,
                timeSec = t
            )

            backingBitmap.setPixels(
                pixelBuffer.pixels,
                0,
                VIRTUAL_WIDTH,
                0,
                0,
                VIRTUAL_WIDTH,
                virtualHeight
            )

            // Crisp nearest-neighbor blit so every pixel stays razor-sharp!
            drawImage(
                image = backingBitmap.asImageBitmap(),
                srcOffset = IntOffset.Zero,
                srcSize = IntSize(VIRTUAL_WIDTH, virtualHeight),
                dstOffset = IntOffset.Zero,
                dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
                filterQuality = FilterQuality.None
            )

            // Crisp optional fish labels positioned cleanly below each koi
            if (settings.showFishLabels && size.width > 0f && size.height > 0f) {
                val scaleX = size.width / VIRTUAL_WIDTH.toFloat()
                val scaleY = size.height / virtualHeight.toFloat()

                for (p in placements) {
                    val unitOverride = if (p.snapshot.config.metric == HealthMetricType.HYDRATION) {
                        settings.hydrationUnit.label
                    } else null
                    val valText = p.snapshot.config.metric.formatValue(p.snapshot.currentValue, unitOverride)
                    val badge = when (p.snapshot.vitalState) {
                        FishVitalState.SLEEPING -> " Zzz"
                        FishVitalState.THRIVING -> " ★"
                        FishVitalState.DEAD -> " X_X"
                        FishVitalState.SWIMMING -> ""
                    }
                    val screenX = p.x * scaleX
                    val screenY = (p.y + 9.5f) * scaleY
                    drawContext.canvas.nativeCanvas.drawText(
                        "${p.snapshot.config.fishName}$badge",
                        screenX,
                        screenY,
                        labelPaint
                    )
                    drawContext.canvas.nativeCanvas.drawText(
                        valText,
                        screenX,
                        screenY + 24f,
                        subLabelPaint
                    )
                }
            }
        }
    }
}

private fun updateVirtualFishPhysics(
    fishList: List<FishSnapshot>,
    motionMap: MutableMap<HealthMetricType, FishMotionState>,
    vw: Float,
    vh: Float,
    dt: Float,
    timeSec: Float
) {
    val marginX = 18f
    val surfaceY = PixelPondRenderer.surfaceYFor(vh.roundToInt()).toFloat()
    val floorY = PixelPondRenderer.floorYFor(vh.roundToInt()).toFloat()

    fishList.forEachIndexed { index, fish ->
        val metric = fish.config.metric
        val state = motionMap.getOrPut(metric) {
            val seed = (index + 1) * 1.43f
            val startX = marginX + ((index * 31f) % (vw - marginX * 2f).coerceAtLeast(10f))
            val startY = when (fish.vitalState) {
                FishVitalState.SLEEPING -> floorY - 8f - (index % 2) * 5f
                FishVitalState.DEAD -> surfaceY + 9f + (index % 2) * 3f
                else -> surfaceY + 28f + ((index * 19f) % ((floorY - surfaceY - 48f).coerceAtLeast(16f)))
            }
            val dir = if (index % 2 == 0) 1f else -1f
            FishMotionState(
                x = startX,
                y = startY,
                vx = dir * (11f + (index % 3) * 3.5f),
                vy = sin(seed) * 3f,
                phaseOffset = seed
            )
        }

        when (fish.vitalState) {
            FishVitalState.SLEEPING -> {
                val targetY = floorY - 7f - (index % 2) * 4f + sin(timeSec * 1.2f + state.phaseOffset) * 0.8f
                state.y += (targetY - state.y) * (dt * 2.2f)
                state.vx *= (1f - dt * 1.8f).coerceAtLeast(0.25f)
                if (abs(state.vx) < 1.2f) state.vx = if (state.vx >= 0f) 1.2f else -1.2f
                state.x += state.vx * dt
                state.vy = 0f
            }
            FishVitalState.DEAD -> {
                val targetY = surfaceY + 9f + (index % 2) * 2.5f + sin(timeSec * 1.8f + state.phaseOffset) * 1.0f
                state.y += (targetY - state.y) * (dt * 2.5f)
                state.x += sin(timeSec * 0.45f + state.phaseOffset) * 1.8f * dt
                state.vy = 0f
            }
            FishVitalState.THRIVING -> {
                val targetSpeed = 18.5f + (index % 3) * 3f
                val wanderY = sin(timeSec * 0.95f + state.phaseOffset) * 5.5f
                state.vy += (wanderY - state.vy) * dt * 1.3f
                val spd = hypot(state.vx, state.vy).coerceAtLeast(0.5f)
                val factor = targetSpeed / spd
                state.vx = state.vx * (1f - dt) + (state.vx * factor) * dt
                state.vy = state.vy * (1f - dt) + (state.vy * factor) * dt
                state.x += state.vx * dt
                state.y += state.vy * dt

                val minY = surfaceY + 20f
                val maxY = floorY - 22f
                if (state.y < minY) {
                    state.y = minY
                    state.vy = abs(state.vy) * 0.8f
                } else if (state.y > maxY) {
                    state.y = maxY
                    state.vy = -abs(state.vy) * 0.8f
                }
            }
            FishVitalState.SWIMMING -> {
                val targetSpeed = 12.5f + (index % 3) * 2.5f
                val wanderY = sin(timeSec * 0.65f + state.phaseOffset) * 4.2f
                state.vy += (wanderY - state.vy) * dt * 1.1f
                val spd = hypot(state.vx, state.vy).coerceAtLeast(0.5f)
                val factor = targetSpeed / spd
                state.vx = state.vx * (1f - dt) + (state.vx * factor) * dt
                state.vy = state.vy * (1f - dt) + (state.vy * factor) * dt
                state.x += state.vx * dt
                state.y += state.vy * dt

                val minY = surfaceY + 22f
                val maxY = floorY - 20f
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
            state.vx = abs(state.vx).coerceAtLeast(5f)
        } else if (state.x > vw - marginX) {
            state.x = vw - marginX
            state.vx = -abs(state.vx).coerceAtLeast(5f)
        }
    }
}
