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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.koidio.app.model.FishSnapshot
import com.koidio.app.model.FishVitalState
import com.koidio.app.model.HealthMetricType
import com.koidio.app.model.PondHarmonyStats
import com.koidio.app.model.PondSettings
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

private class TopDownFishPhysics(
    var x: Float,
    var y: Float,
    var headingRad: Float,
    var turnRate: Float,
    val phaseOffset: Float,
    val spine: MutableList<SpinePoint>
)

private data class ActiveRipple(
    val vx: Float,
    val vy: Float,
    val createdAtSec: Float
)

// Chunky, bold pixel density matching the reference screenshot
private const val VIRTUAL_WIDTH = 86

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
    val physicsMap = remember { mutableStateMapOf<HealthMetricType, TopDownFishPhysics>() }
    val ripples = remember { mutableStateListOf<ActiveRipple>() }

    val virtualHeight = remember(canvasSize) {
        if (canvasSize.width > 0 && canvasSize.height > 0) {
            ((VIRTUAL_WIDTH.toFloat() * canvasSize.height) / canvasSize.width)
                .roundToInt()
                .coerceIn(110, 220)
        } else {
            168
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

                updateTopDownPhysics(
                    fishList = fishList,
                    physicsMap = physicsMap,
                    vw = VIRTUAL_WIDTH.toFloat(),
                    vh = virtualHeight.toFloat(),
                    dt = dt * settings.animationSpeed,
                    timeSec = timeSec
                )
                ripples.removeAll { (timeSec - it.createdAtSec) > 1.3f }
            }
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
                        val p = physicsMap[fish.config.metric] ?: return@firstOrNull false
                        p.spine.any { pt -> hypot(vx - pt.x, vy - pt.y) <= 10.5f }
                    }
                    if (hit != null) {
                        onFishTapped(hit.config.metric)
                    } else {
                        // Gentle curiosity turn toward tap ripple for awake koi
                        fishList.forEach { fish ->
                            if (fish.vitalState == FishVitalState.SWIMMING || fish.vitalState == FishVitalState.THRIVING) {
                                val p = physicsMap[fish.config.metric] ?: return@forEach
                                val dist = hypot(vx - p.x, vy - p.y)
                                if (dist in 6f..45f) {
                                    val desired = atan2((vy - p.y).toDouble(), (vx - p.x).toDouble()).toFloat()
                                    p.headingRad = lerpAngle(p.headingRad, desired, 0.35f)
                                }
                            }
                        }
                    }
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val t = timeSec

            val placements = fishList.mapNotNull { fish ->
                val p = physicsMap[fish.config.metric] ?: return@mapNotNull null
                PixelFishPlacement(
                    snapshot = fish,
                    spine = p.spine.toList(),
                    phaseOffset = p.phaseOffset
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

            drawImage(
                image = backingBitmap.asImageBitmap(),
                srcOffset = IntOffset.Zero,
                srcSize = IntSize(VIRTUAL_WIDTH, virtualHeight),
                dstOffset = IntOffset.Zero,
                dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
                filterQuality = FilterQuality.None
            )
        }
    }
}

private fun updateTopDownPhysics(
    fishList: List<FishSnapshot>,
    physicsMap: MutableMap<HealthMetricType, TopDownFishPhysics>,
    vw: Float,
    vh: Float,
    dt: Float,
    timeSec: Float
) {
    val marginX = 11f
    val topSafe = vh * 0.14f
    val bottomSafe = vh * 0.78f

    fishList.forEachIndexed { index, fish ->
        val metric = fish.config.metric
        val scale = fish.lifecycle.sizeScale.coerceIn(0.85f, 1.90f)
        val segSpacing = 2.65f * scale

        val state = physicsMap.getOrPut(metric) {
            val seed = (index + 1) * 1.618f
            val sx = marginX + ((index * 19f + 14f) % (vw - marginX * 2f).coerceAtLeast(10f))
            val sy = when (fish.vitalState) {
                FishVitalState.DEAD -> topSafe + 4f + (index % 2) * 5f
                FishVitalState.SLEEPING -> bottomSafe - 6f - (index % 2) * 5f
                else -> topSafe + 16f + ((index * 23f) % ((bottomSafe - topSafe - 24f).coerceAtLeast(16f)))
            }
            val angle = (index * 1.1f) % (2.0 * PI).toFloat()
            val spine = MutableList(7) { nodeIdx ->
                SpinePoint(
                    x = sx - cos(angle) * (nodeIdx * segSpacing),
                    y = sy - sin(angle) * (nodeIdx * segSpacing)
                )
            }
            TopDownFishPhysics(
                x = sx,
                y = sy,
                headingRad = angle,
                turnRate = 0f,
                phaseOffset = seed,
                spine = spine
            )
        }

        when (fish.vitalState) {
            FishVitalState.DEAD -> {
                // Float gently up toward top of pond & drift motionless
                val targetY = topSafe + 4f + (index % 2) * 5f
                state.y += (targetY - state.y) * (dt * 1.8f)
                state.x += sin(timeSec * 0.4f + state.phaseOffset) * 0.6f * dt
            }
            FishVitalState.SLEEPING -> {
                // Rest calmly near the bottom of the pond with ultra-gentle breathing drift
                val targetY = bottomSafe - 6f - (index % 2) * 5f
                state.y += (targetY - state.y) * (dt * 1.5f)
                state.x += cos(state.headingRad) * 0.8f * dt
                state.headingRad += sin(timeSec * 0.5f + state.phaseOffset) * 0.15f * dt
            }
            FishVitalState.THRIVING, FishVitalState.SWIMMING -> {
                val speed = if (fish.vitalState == FishVitalState.THRIVING) {
                    11.5f + (index % 3) * 1.6f
                } else {
                    8.2f + (index % 3) * 1.3f
                }

                // Smooth organic S-curve meandering
                val desiredTurn = sin(timeSec * 0.75f + state.phaseOffset) * 0.85f +
                    cos(timeSec * 0.37f + state.phaseOffset * 1.7f) * 0.45f
                state.turnRate += (desiredTurn - state.turnRate) * dt * 2.0f
                state.headingRad += state.turnRate * dt

                // Soft gentle steering away from pond edges (never abrupt bouncing!)
                val centerAngle = atan2((vh * 0.46f - state.y).toDouble(), (vw * 0.5f - state.x).toDouble()).toFloat()
                val nearEdge = state.x < marginX + 5f || state.x > vw - marginX - 5f ||
                    state.y < topSafe + 5f || state.y > bottomSafe - 5f
                if (nearEdge) {
                    state.headingRad = lerpAngle(state.headingRad, centerAngle, (dt * 2.4f).coerceAtMost(0.35f))
                }

                state.x = (state.x + cos(state.headingRad) * speed * dt).coerceIn(marginX, vw - marginX)
                state.y = (state.y + sin(state.headingRad) * speed * dt).coerceIn(topSafe, bottomSafe)
            }
        }

        // Update trailing 7-node spine kinematics (follow-the-leader constraints for natural koi curves!)
        state.spine[0] = SpinePoint(state.x, state.y)
        for (i in 1 until state.spine.size) {
            val prev = state.spine[i - 1]
            val cur = state.spine[i]
            val dx = cur.x - prev.x
            val dy = cur.y - prev.y
            val dist = hypot(dx, dy).coerceAtLeast(0.001f)
            val nx = prev.x + (dx / dist) * segSpacing
            val ny = prev.y + (dy / dist) * segSpacing
            state.spine[i] = SpinePoint(nx, ny)
        }
    }
}

private fun lerpAngle(a: Float, b: Float, t: Float): Float {
    val twoPi = (2.0 * PI).toFloat()
    var diff = (b - a) % twoPi
    if (diff > PI) diff -= twoPi
    if (diff < -PI) diff += twoPi
    return a + diff * t
}
