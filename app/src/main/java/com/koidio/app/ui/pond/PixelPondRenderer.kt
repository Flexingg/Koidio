package com.koidio.app.ui.pond

import com.koidio.app.model.FishSnapshot
import com.koidio.app.model.FishVitalState
import com.koidio.app.model.PondHarmonyStats
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

data class PixelFishPlacement(
    val snapshot: FishSnapshot,
    val spine: List<SpinePoint>,
    val phaseOffset: Float
)

data class PixelRipple(
    val x: Float,
    val y: Float,
    val ageSec: Float,
    val intensity: Float = 1.0f,
    val rgb: Int = 0xFF7B709E.toInt()
)

data class PixelPellet(
    val x: Float,
    val y: Float,
    val ageSec: Float
)

data class PixelSparkle(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val ageSec: Float,
    val rgb: Int
)

/**
 * Pure-Kotlin top-down minimalist chunky pixel-art Zen Koi Pond renderer.
 * Interactive features:
 * - Multi-ring luminous pixel ripples + splash droplets on tap & finger-drag swirls
 * - Floating golden koi food pellets dropped on tap that koi chase and chomp
 * - Celebratory pixel sparkle bursts on chomp
 * - Interactive bobbing/wobbling sage-green pixel lily pads
 */
object PixelPondRenderer {

    private const val POND_BG_CENTER = 0xFF23202C.toInt()
    private const val POND_BG_EDGE = 0xFF1A1722.toInt()
    private const val POND_CURRENT = 0xFF2B2736.toInt()

    private const val PAD_BASE = 0xFF728F62.toInt()
    private const val PAD_VEIN = 0xFF5D7850.toInt()
    private const val PAD_HIGHLIGHT = 0xFF819E70.toInt()
    private const val PAD_SHADOW = 0xFF14111B.toInt()

    private const val PELLET_CORE = 0xFFF4C97A.toInt()
    private const val PELLET_RIM = 0xFFB88346.toInt()

    fun lilyPadSpecs(width: Int, height: Int): List<Triple<Float, Float, Int>> = listOf(
        Triple(width * 0.72f, height * 0.42f, 9),
        Triple(width * 0.22f, height * 0.25f, 7),
        Triple(width * 0.76f, height * 0.70f, 6)
    )

    fun render(
        buffer: PixelBuffer,
        fishPlacements: List<PixelFishPlacement>,
        harmonyStats: PondHarmonyStats,
        showLilyPads: Boolean,
        ripples: List<PixelRipple>,
        pellets: List<PixelPellet> = emptyList(),
        sparkles: List<PixelSparkle> = emptyList(),
        lilyPadWobbles: FloatArray = FloatArray(3),
        timeSec: Float
    ) {
        // 1. Calm dark moody plum-charcoal water background with subtle depth
        drawMinimalDarkWater(buffer, timeSec)

        // 2. Multi-ring luminous pixel ripples (tap, drag trail, chomp, lily pad bob)
        drawRipples(buffer, ripples)

        // 3. Sleeping Koi first (resting quietly deeper in the pond)
        for (p in fishPlacements) {
            if (p.snapshot.vitalState == FishVitalState.SLEEPING) {
                PixelKoiSprites.drawTopDownKoi(buffer, p.snapshot, p.spine, timeSec, p.phaseOffset)
            }
        }

        // 4. Awake & Thriving Koi gliding smoothly around the pond
        for (p in fishPlacements) {
            val st = p.snapshot.vitalState
            if (st == FishVitalState.SWIMMING || st == FishVitalState.THRIVING) {
                PixelKoiSprites.drawTopDownKoi(buffer, p.snapshot, p.spine, timeSec, p.phaseOffset)
            }
        }

        // 5. Floating golden pixel koi food pellets (with subtle bobbing water ring)
        drawFoodPellets(buffer, pellets, timeSec)

        // 6. Interactive bobbing sage-green pixel lily pad(s)
        if (showLilyPads) {
            drawMinimalLilyPads(buffer, harmonyStats.lilyPadCount, lilyPadWobbles, timeSec)
        }

        // 7. Dead Koi drawn on top (floating near top surface with red pixel X eyes)
        for (p in fishPlacements) {
            if (p.snapshot.vitalState == FishVitalState.DEAD) {
                PixelKoiSprites.drawTopDownKoi(buffer, p.snapshot, p.spine, timeSec, p.phaseOffset)
            }
        }

        // 8. Celebratory chomp / splash pixel sparkles on top
        drawSparkles(buffer, sparkles)
    }

    private fun drawMinimalDarkWater(buffer: PixelBuffer, timeSec: Float) {
        val w = buffer.width
        val h = buffer.height
        val cx = w * 0.5f
        val cy = h * 0.48f
        val maxD = hypot(cx, cy).coerceAtLeast(1f)

        for (y in 0 until h) {
            for (x in 0 until w) {
                val d = (hypot(x - cx, y - cy) / maxD).coerceIn(0f, 1f)
                val base = PixelBuffer.lerpColor(POND_BG_CENTER, POND_BG_EDGE, d * d)
                buffer.setPixel(x, y, base)
            }
        }

        for (i in 0..2) {
            val ox = w * (0.28f + i * 0.24f) + sin(timeSec * 0.25f + i * 2.1f) * 8f
            val oy = h * (0.26f + i * 0.24f) + cos(timeSec * 0.20f + i * 1.6f) * 9f
            val rx = 14 + i * 3
            val ry = 10 + i * 2
            for (dy in -ry..ry) {
                for (dx in -rx..rx) {
                    val norm = (dx * dx).toFloat() / (rx * rx) + (dy * dy).toFloat() / (ry * ry)
                    if (norm < 1f) {
                        val a = ((1f - norm) * 20f).roundToInt()
                        if (a > 2) {
                            buffer.blendPixel(ox.roundToInt() + dx, oy.roundToInt() + dy, POND_CURRENT, a)
                        }
                    }
                }
            }
        }
    }

    private fun drawFoodPellets(buffer: PixelBuffer, pellets: List<PixelPellet>, timeSec: Float) {
        for (pellet in pellets) {
            val bobX = (pellet.x + sin(timeSec * 3.0f + pellet.x) * 0.45f).roundToInt()
            val bobY = (pellet.y + cos(timeSec * 2.6f + pellet.y) * 0.45f).roundToInt()
            // Subtle floating halo pixel ring
            val pulse = ((timeSec * 2.2f + pellet.x).toInt() and 1)
            val ringA = if (pulse == 0) 70 else 40
            buffer.blendPixel(bobX - 2, bobY, 0xFF7B709E.toInt(), ringA)
            buffer.blendPixel(bobX + 2, bobY, 0xFF7B709E.toInt(), ringA)
            buffer.blendPixel(bobX, bobY - 2, 0xFF7B709E.toInt(), ringA)
            buffer.blendPixel(bobX, bobY + 2, 0xFF7B709E.toInt(), ringA)

            // Cute 2x2 golden koi food pellet
            buffer.setPixel(bobX, bobY, PELLET_CORE)
            buffer.setPixel(bobX + 1, bobY, PELLET_RIM)
            buffer.setPixel(bobX, bobY + 1, PELLET_RIM)
            buffer.blendPixel(bobX + 1, bobY + 1, 0xFF14111B.toInt(), 95)
        }
    }

    private fun drawSparkles(buffer: PixelBuffer, sparkles: List<PixelSparkle>) {
        for (sp in sparkles) {
            val progress = (sp.ageSec / 0.55f).coerceIn(0f, 1f)
            val alpha = ((1f - progress) * 235f).roundToInt().coerceIn(0, 235)
            if (alpha <= 6) continue
            val px = (sp.x + sp.vx * sp.ageSec).roundToInt()
            val py = (sp.y + sp.vy * sp.ageSec).roundToInt()
            buffer.blendPixel(px, py, sp.rgb, alpha)
        }
    }

    private fun drawMinimalLilyPads(
        buffer: PixelBuffer,
        count: Int,
        wobbles: FloatArray,
        timeSec: Float
    ) {
        val specs = lilyPadSpecs(buffer.width, buffer.height)
        val active = count.coerceIn(1, specs.size)

        for (i in 0 until active) {
            val (bx, by, radius) = specs[i]
            val wobble = wobbles.getOrElse(i) { 0f }
            val wobbleOffset = sin(timeSec * 18f) * wobble * 1.8f
            val cx = (bx + sin(timeSec * 0.35f + i * 2.0f) * 1.1f + wobbleOffset).roundToInt()
            val cy = (by + cos(timeSec * 0.28f + i * 1.5f) * 0.9f + wobbleOffset * 0.5f).roundToInt()
            val notchAngle = when (i) {
                0 -> 0.78f + wobble * 0.18f
                1 -> -2.25f - wobble * 0.18f
                else -> 2.40f + wobble * 0.18f
            }
            drawSingleMinimalLilyPad(buffer, cx, cy, radius, notchAngle)
        }
    }

    private fun drawSingleMinimalLilyPad(
        buffer: PixelBuffer,
        cx: Int,
        cy: Int,
        radius: Int,
        notchAngle: Float
    ) {
        val rEff = radius - 0.35f
        val r2 = rEff * rEff

        for (dy in -radius..radius) {
            for (dx in -radius..radius) {
                if (dx * dx + dy * dy <= r2) {
                    buffer.blendPixel(cx + dx + 1, cy + dy + 1, PAD_SHADOW, 80)
                }
            }
        }

        for (dy in -radius..radius) {
            for (dx in -radius..radius) {
                val dist2 = (dx * dx + dy * dy).toFloat()
                if (dist2 > r2) continue

                val angle = atan2(dy.toDouble(), dx.toDouble()).toFloat()
                val angleDiff = kotlin.math.abs(wrapAngle(angle - notchAngle))
                if (dist2 > 1.5f && angleDiff < 0.14f) continue

                val isVein = dist2 > 4f && dist2 < r2 * 0.70f && (
                    kotlin.math.abs(wrapAngle(angle - (notchAngle + 1.55f))) < 0.09f ||
                        kotlin.math.abs(wrapAngle(angle - (notchAngle - 1.65f))) < 0.09f ||
                        kotlin.math.abs(wrapAngle(angle - (notchAngle + 3.10f))) < 0.09f
                    )

                val col = when {
                    isVein -> PAD_VEIN
                    dx < -radius / 3 && dy < -radius / 3 && dist2 > r2 * 0.45f -> PAD_HIGHLIGHT
                    else -> PAD_BASE
                }
                buffer.setPixel(cx + dx, cy + dy, col)
            }
        }
    }

    private fun wrapAngle(a: Float): Float {
        var r = a
        val twoPi = (2.0 * Math.PI).toFloat()
        while (r > Math.PI) r -= twoPi
        while (r < -Math.PI) r += twoPi
        return r
    }

    private fun drawRipples(buffer: PixelBuffer, ripples: List<PixelRipple>) {
        for (r in ripples) {
            val duration = 1.45f
            val progress = (r.ageSec / duration).coerceIn(0f, 1f)
            val maxRad = 18f * r.intensity
            val rad1 = (1.5f + progress * maxRad).roundToInt()
            val alpha1 = ((1f - progress) * (1f - progress * 0.4f) * 195f * r.intensity).roundToInt()
            drawPixelRing(buffer, r.x.roundToInt(), r.y.roundToInt(), rad1, r.rgb, alpha1)

            // Delayed inner echo ring for rich layered ripple feel!
            if (progress > 0.16f) {
                val p2 = ((progress - 0.16f) / 0.84f).coerceIn(0f, 1f)
                val rad2 = (1.0f + p2 * (maxRad * 0.68f)).roundToInt()
                val alpha2 = ((1f - p2) * 135f * r.intensity).roundToInt()
                val innerCol = PixelBuffer.lerpColor(r.rgb, 0xFFFFFFFF.toInt(), 0.25f)
                drawPixelRing(buffer, r.x.roundToInt(), r.y.roundToInt(), rad2, innerCol, alpha2)
            }

            // Crisp impact glint at center on fresh splash
            if (progress < 0.18f && r.intensity >= 0.8f) {
                val glintA = ((1f - progress / 0.18f) * 210f).roundToInt()
                val gx = r.x.roundToInt()
                val gy = r.y.roundToInt()
                buffer.blendPixel(gx, gy, 0xFFFFFFFF.toInt(), glintA)
            }
        }
    }

    private fun drawPixelRing(
        buffer: PixelBuffer,
        cx: Int,
        cy: Int,
        rad: Int,
        rgb: Int,
        alpha: Int
    ) {
        if (rad <= 0 || alpha <= 5) return
        val steps = (rad * 7).coerceAtLeast(24)
        var prevX = Int.MIN_VALUE
        var prevY = Int.MIN_VALUE
        for (i in 0 until steps) {
            val theta = (i.toDouble() / steps) * (2.0 * Math.PI)
            val px = cx + (cos(theta) * rad).roundToInt()
            val py = cy + (sin(theta) * rad).roundToInt()
            if (px != prevX || py != prevY) {
                buffer.blendPixel(px, py, rgb, alpha)
                prevX = px
                prevY = py
            }
        }
    }
}
