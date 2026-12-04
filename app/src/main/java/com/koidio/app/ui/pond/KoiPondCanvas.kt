package com.koidio.app.ui.pond

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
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
    var boostSec: Float,
    val phaseOffset: Float,
    val spine: MutableList<SpinePoint>
)

private data class ActiveRipple(
    val vx: Float,
    val vy: Float,
    val createdAtSec: Float,
    val intensity: Float = 1.0f,
    val rgb: Int = 0xFF8C82B5.toInt()
)

private data class ActivePellet(
    val vx: Float,
    val vy: Float,
    val createdAtSec: Float
)

private data class ActiveSparkle(
    val vx: Float,
    val vy: Float,
    val dvx: Float,
    val dvy: Float,
    val createdAtSec: Float,
    val rgb: Int
)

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
    val pellets = remember { mutableStateListOf<ActivePellet>() }
    val sparkles = remember { mutableStateListOf<ActiveSparkle>() }
    val lilyPadWobbles = remember { FloatArray(3) }
    var fingerSwirlPos by remember { mutableStateOf<SpinePoint?>(null) }
    var lastDragRippleSec by remember { mutableFloatStateOf(0f) }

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

    fun triggerLilyPadCheck(vx: Float, vy: Float, vh: Int) {
        if (!settings.showLilyPads) return
        val specs = PixelPondRenderer.lilyPadSpecs(VIRTUAL_WIDTH, vh)
        specs.forEachIndexed { idx, (px, py, rad) ->
            if (idx < harmonyStats.lilyPadCount && hypot(vx - px, vy - py) <= rad + 2f) {
                lilyPadWobbles[idx] = 1.0f
                ripples.add(
                    ActiveRipple(
                        vx = px,
                        vy = py,
                        createdAtSec = timeSec,
                        intensity = 0.85f,
                        rgb = 0xFF7E9E70.toInt()
                    )
                )
            }
        }
    }

    fun spawnSplashSparkles(vx: Float, vy: Float, rgb: Int, count: Int = 6) {
        for (i in 0 until count) {
            val angle = (i.toFloat() / count) * (2.0 * PI).toFloat() + (timeSec % 1f)
            val spd = 10f + (i % 3) * 5f
            sparkles.add(
                ActiveSparkle(
                    vx = vx,
                    vy = vy,
                    dvx = cos(angle) * spd,
                    dvy = sin(angle) * spd,
                    createdAtSec = timeSec,
                    rgb = rgb
                )
            )
        }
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
                val simDt = dt * settings.animationSpeed
                timeSec += simDt

                // Decay lily pad wobble smoothly
                for (i in lilyPadWobbles.indices) {
                    if (lilyPadWobbles[i] > 0.01f) {
                        lilyPadWobbles[i] = (lilyPadWobbles[i] - dt * 1.6f).coerceAtLeast(0f)
                    }
                }

                updateTopDownPhysics(
                    fishList = fishList,
                    physicsMap = physicsMap,
                    pellets = pellets,
                    fingerSwirl = fingerSwirlPos,
                    vw = VIRTUAL_WIDTH.toFloat(),
                    vh = virtualHeight.toFloat(),
                    dt = simDt,
                    timeSec = timeSec,
                    onPelletEaten = { eaten, fishColor ->
                        ripples.add(
                            ActiveRipple(
                                vx = eaten.vx,
                                vy = eaten.vy,
                                createdAtSec = timeSec,
                                intensity = 1.05f,
                                rgb = 0xFFF4C97A.toInt()
                            )
                        )
                        spawnSplashSparkles(eaten.vx, eaten.vy, fishColor, count = 6)
                    }
                )

                ripples.removeAll { (timeSec - it.createdAtSec) > 1.45f }
                sparkles.removeAll { (timeSec - it.createdAtSec) > 0.55f }
                pellets.removeAll { (timeSec - it.createdAtSec) > 18f }
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { canvasSize = it }
            // Tap: tap fish to inspect, tap lily pad to wobble, tap water to drop koi food pellet + ripple!
            .pointerInput(fishList, canvasSize, virtualHeight, harmonyStats.lilyPadCount) {
                detectTapGestures { tapOffset ->
                    if (canvasSize.width <= 0 || canvasSize.height <= 0) return@detectTapGestures
                    val vx = (tapOffset.x / canvasSize.width) * VIRTUAL_WIDTH
                    val vy = (tapOffset.y / canvasSize.height) * virtualHeight

                    val hitFish = fishList.firstOrNull { fish ->
                        val p = physicsMap[fish.config.metric] ?: return@firstOrNull false
                        p.spine.any { pt -> hypot(vx - pt.x, vy - pt.y) <= 9.5f }
                    }

                    if (hitFish != null) {
                        ripples.add(
                            ActiveRipple(
                                vx = vx,
                                vy = vy,
                                createdAtSec = timeSec,
                                intensity = 0.85f,
                                rgb = hitFish.config.primaryColorArgb.toInt()
                            )
                        )
                        onFishTapped(hitFish.config.metric)
                    } else {
                        ripples.add(
                            ActiveRipple(
                                vx = vx,
                                vy = vy,
                                createdAtSec = timeSec,
                                intensity = 1.15f,
                                rgb = 0xFF9C91C9.toInt()
                            )
                        )
                        triggerLilyPadCheck(vx, vy, virtualHeight)

                        // Drop a floating golden koi food pellet (max 6 at once)
                        if (pellets.size >= 6) pellets.removeAt(0)
                        pellets.add(ActivePellet(vx = vx, vy = vy, createdAtSec = timeSec))
                        spawnSplashSparkles(vx, vy, 0xFFF4C97A.toInt(), count = 4)
                    }
                }
            }
            // Drag: swirl your finger across the pond for a shimmering ripple trail & playful koi school follow!
            .pointerInput(canvasSize, virtualHeight, harmonyStats.lilyPadCount) {
                detectDragGestures(
                    onDragStart = { offset ->
                        if (canvasSize.width > 0 && canvasSize.height > 0) {
                            val vx = (offset.x / canvasSize.width) * VIRTUAL_WIDTH
                            val vy = (offset.y / canvasSize.height) * virtualHeight
                            fingerSwirlPos = SpinePoint(vx, vy)
                            ripples.add(
                                ActiveRipple(vx = vx, vy = vy, createdAtSec = timeSec, intensity = 0.7f)
                            )
                            lastDragRippleSec = timeSec
                        }
                    },
                    onDrag = { change, _ ->
                        if (canvasSize.width > 0 && canvasSize.height > 0) {
                            val vx = (change.position.x / canvasSize.width) * VIRTUAL_WIDTH
                            val vy = (change.position.y / canvasSize.height) * virtualHeight
                            fingerSwirlPos = SpinePoint(vx, vy)
                            triggerLilyPadCheck(vx, vy, virtualHeight)
                            if (timeSec - lastDragRippleSec >= 0.09f) {
                                ripples.add(
                                    ActiveRipple(
                                        vx = vx,
                                        vy = vy,
                                        createdAtSec = timeSec,
                                        intensity = 0.62f,
                                        rgb = 0xFF8379AB.toInt()
                                    )
                                )
                                lastDragRippleSec = timeSec
                            }
                        }
                    },
                    onDragEnd = { fingerSwirlPos = null },
                    onDragCancel = { fingerSwirlPos = null }
                )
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
                PixelRipple(
                    x = r.vx,
                    y = r.vy,
                    ageSec = (t - r.createdAtSec).coerceAtLeast(0f),
                    intensity = r.intensity,
                    rgb = r.rgb
                )
            }

            val pixelPellets = pellets.map { p ->
                PixelPellet(x = p.vx, y = p.vy, ageSec = (t - p.createdAtSec).coerceAtLeast(0f))
            }

            val pixelSparkles = sparkles.map { s ->
                PixelSparkle(
                    x = s.vx,
                    y = s.vy,
                    vx = s.dvx,
                    vy = s.dvy,
                    ageSec = (t - s.createdAtSec).coerceAtLeast(0f),
                    rgb = s.rgb
                )
            }

            PixelPondRenderer.render(
                buffer = pixelBuffer,
                fishPlacements = placements,
                harmonyStats = harmonyStats,
                showLilyPads = settings.showLilyPads,
                ripples = pixelRipples,
                pellets = pixelPellets,
                sparkles = pixelSparkles,
                lilyPadWobbles = lilyPadWobbles,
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
    pellets: MutableList<ActivePellet>,
    fingerSwirl: SpinePoint?,
    vw: Float,
    vh: Float,
    dt: Float,
    timeSec: Float,
    onPelletEaten: (ActivePellet, Int) -> Unit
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
                boostSec = 0f,
                phaseOffset = seed,
                spine = spine
            )
        }

        if (state.boostSec > 0f) {
            state.boostSec = (state.boostSec - dt).coerceAtLeast(0f)
        }

        when (fish.vitalState) {
            FishVitalState.DEAD -> {
                val targetY = topSafe + 4f + (index % 2) * 5f
                state.y += (targetY - state.y) * (dt * 1.8f)
                state.x += sin(timeSec * 0.4f + state.phaseOffset) * 0.6f * dt
            }
            FishVitalState.SLEEPING -> {
                val targetY = bottomSafe - 6f - (index % 2) * 5f
                state.y += (targetY - state.y) * (dt * 1.5f)
                state.x += cos(state.headingRad) * 0.8f * dt
                state.headingRad += sin(timeSec * 0.5f + state.phaseOffset) * 0.15f * dt
            }
            FishVitalState.THRIVING, FishVitalState.SWIMMING -> {
                val baseSpeed = if (fish.vitalState == FishVitalState.THRIVING) {
                    11.5f + (index % 3) * 1.6f
                } else {
                    8.4f + (index % 3) * 1.3f
                }

                // 1. Check for nearest dropped food pellet -> koi eagerly swim to chomp it!
                val nearestPellet = pellets.minByOrNull { p -> hypot(p.vx - state.x, p.vy - state.y) }
                val pelletDist = nearestPellet?.let { hypot(it.vx - state.x, it.vy - state.y) } ?: Float.MAX_VALUE

                var activeSpeed = baseSpeed
                if (nearestPellet != null && pelletDist < 62f) {
                    val targetAngle = atan2((nearestPellet.vy - state.y).toDouble(), (nearestPellet.vx - state.x).toDouble()).toFloat()
                    state.headingRad = lerpAngle(state.headingRad, targetAngle, (dt * 5.2f).coerceAtMost(0.45f))
                    activeSpeed = baseSpeed * 1.65f

                    if (pelletDist <= 4.8f) {
                        pellets.remove(nearestPellet)
                        state.boostSec = 1.1f
                        onPelletEaten(nearestPellet, fish.config.primaryColorArgb.toInt())
                    }
                } else if (fingerSwirl != null) {
                    // 2. Playfully follow / swirl around user's dragging finger!
                    val dist = hypot(fingerSwirl.x - state.x, fingerSwirl.y - state.y)
                    if (dist in 5f..60f) {
                        val toFinger = atan2((fingerSwirl.y - state.y).toDouble(), (fingerSwirl.x - state.x).toDouble()).toFloat()
                        state.headingRad = lerpAngle(state.headingRad, toFinger, (dt * 3.8f).coerceAtMost(0.35f))
                        activeSpeed = baseSpeed * 1.35f
                    }
                } else {
                    // 3. Peaceful organic S-curve meandering
                    val desiredTurn = sin(timeSec * 0.75f + state.phaseOffset) * 0.85f +
                        cos(timeSec * 0.37f + state.phaseOffset * 1.7f) * 0.45f
                    state.turnRate += (desiredTurn - state.turnRate) * dt * 2.0f
                    state.headingRad += state.turnRate * dt
                }

                if (state.boostSec > 0f) {
                    activeSpeed *= 1.35f
                }

                // Soft gentle steering away from pond edges
                val centerAngle = atan2((vh * 0.46f - state.y).toDouble(), (vw * 0.5f - state.x).toDouble()).toFloat()
                val nearEdge = state.x < marginX + 5f || state.x > vw - marginX - 5f ||
                    state.y < topSafe + 5f || state.y > bottomSafe - 5f
                if (nearEdge) {
                    state.headingRad = lerpAngle(state.headingRad, centerAngle, (dt * 2.5f).coerceAtMost(0.38f))
                }

                state.x = (state.x + cos(state.headingRad) * activeSpeed * dt).coerceIn(marginX, vw - marginX)
                state.y = (state.y + sin(state.headingRad) * activeSpeed * dt).coerceIn(topSafe, bottomSafe)
            }
        }

        // Update trailing 7-node spine kinematics
        state.spine[0] = SpinePoint(state.x, state.y)
        for (i in 1 until state.spine.size) {
            val prev = state.spine[i - 1]
            val cur = state.spine[i]
            val dx = cur.x - prev.x
            val dy = cur.y - prev.y
            val dist = hypot(dx, dy).coerceAtLeast(0.001f)
            state.spine[i] = SpinePoint(
                prev.x + (dx / dist) * segSpacing,
                prev.y + (dy / dist) * segSpacing
            )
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
