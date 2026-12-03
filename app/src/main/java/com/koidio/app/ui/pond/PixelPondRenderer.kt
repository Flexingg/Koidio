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
    val ageSec: Float
)

/**
 * Pure-Kotlin top-down minimalist chunky pixel-art Zen Koi Pond renderer.
 * Inspired directly by dark moody plum-charcoal minimal pixel ponds:
 * - Deep tranquil dark water (#201D28) with subtle organic depth & gentle tap ripples
 * - Chunky crisp top-down articulated koi curving freely around the pond
 * - Minimalist sage-green pixel lily pads with subtle radial veins & diagonal notch
 * - Zero visual clutter so every fish's color, thriving glow, sleeping rest, or red X death pops!
 */
object PixelPondRenderer {

    private const val POND_BG_CENTER = 0xFF23202C.toInt()
    private const val POND_BG_EDGE = 0xFF1A1722.toInt()
    private const val POND_CURRENT = 0xFF2B2736.toInt()

    private const val PAD_BASE = 0xFF728F62.toInt()
    private const val PAD_VEIN = 0xFF5D7850.toInt()
    private const val PAD_HIGHLIGHT = 0xFF819E70.toInt()
    private const val PAD_SHADOW = 0xFF14111B.toInt()

    private const val RIPPLE_COLOR = 0xFF524B68.toInt()

    fun render(
        buffer: PixelBuffer,
        fishPlacements: List<PixelFishPlacement>,
        harmonyStats: PondHarmonyStats,
        showLilyPads: Boolean,
        ripples: List<PixelRipple>,
        timeSec: Float
    ) {
        val w = buffer.width
        val h = buffer.height

        // 1. Calm dark moody plum-charcoal water background with whisper-soft depth
        drawMinimalDarkWater(buffer, timeSec)

        // 2. Subtle expanding pixel tap ripples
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

        // 5. Minimalist chunky pixel sage-green lily pad(s) floating on the surface
        if (showLilyPads) {
            drawMinimalLilyPads(buffer, harmonyStats.lilyPadCount, timeSec)
        }

        // 6. Dead Koi drawn on top (floating near top surface with red pixel X eyes)
        for (p in fishPlacements) {
            if (p.snapshot.vitalState == FishVitalState.DEAD) {
                PixelKoiSprites.drawTopDownKoi(buffer, p.snapshot, p.spine, timeSec, p.phaseOffset)
            }
        }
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

        // Ultra-subtle dark organic underwater current drift (barely perceptible calm life)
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

    private fun drawMinimalLilyPads(buffer: PixelBuffer, count: Int, timeSec: Float) {
        val w = buffer.width
        val h = buffer.height
        // Calm, balanced minimalist placement (1 primary lily pad like the reference, up to 3 as pond thrives)
        val specs = listOf(
            Triple(w * 0.72f, h * 0.42f, 9),
            Triple(w * 0.22f, h * 0.25f, 7),
            Triple(w * 0.76f, h * 0.70f, 6)
        )
        val active = count.coerceIn(1, specs.size)

        for (i in 0 until active) {
            val (bx, by, radius) = specs[i]
            val cx = (bx + sin(timeSec * 0.35f + i * 2.0f) * 1.1f).roundToInt()
            val cy = (by + cos(timeSec * 0.28f + i * 1.5f) * 0.9f).roundToInt()
            val notchAngle = when (i) {
                0 -> 0.78f  // Diagonal bottom-right notch matching reference screenshot!
                1 -> -2.25f
                else -> 2.40f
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

        // Soft shadow offset 1px below-right
        for (dy in -radius..radius) {
            for (dx in -radius..radius) {
                if (dx * dx + dy * dy <= r2) {
                    buffer.blendPixel(cx + dx + 1, cy + dy + 1, PAD_SHADOW, 80)
                }
            }
        }

        // Crisp chunky sage-green pad with diagonal slit notch and subtle veins
        for (dy in -radius..radius) {
            for (dx in -radius..radius) {
                val dist2 = (dx * dx + dy * dy).toFloat()
                if (dist2 > r2) continue

                val angle = atan2(dy.toDouble(), dx.toDouble()).toFloat()
                val angleDiff = kotlin.math.abs(wrapAngle(angle - notchAngle))
                // Clean razor-crisp diagonal V-notch cut (matches reference screenshot)
                if (dist2 > 1.5f && angleDiff < 0.14f) continue

                // Subtle darker radial vein lines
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
            val progress = (r.ageSec / 1.3f).coerceIn(0f, 1f)
            val rad = (2 + progress * 15f).roundToInt()
            val alpha = ((1f - progress) * 150f).roundToInt()
            if (rad <= 0 || alpha <= 4) continue
            val steps = (rad * 7).coerceAtLeast(24)
            var prevX = Int.MIN_VALUE
            var prevY = Int.MIN_VALUE
            for (i in 0 until steps) {
                val theta = (i.toDouble() / steps) * (2.0 * Math.PI)
                val px = r.x.roundToInt() + (cos(theta) * rad).roundToInt()
                val py = r.y.roundToInt() + (sin(theta) * rad).roundToInt()
                if (px != prevX || py != prevY) {
                    buffer.blendPixel(px, py, RIPPLE_COLOR, alpha)
                    prevX = px
                    prevY = py
                }
            }
        }
    }
}
