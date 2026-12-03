package com.koidio.app.ui.pond

import com.koidio.app.model.FishSnapshot
import com.koidio.app.model.FishVitalState
import com.koidio.app.model.KoiPattern
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

data class SpinePoint(val x: Float, val y: Float)

/**
 * Top-down articulated chunky pixel-art Koi renderer.
 * Rasterizes smooth 360-degree curved koi bodies directly onto the unified low-res
 * PixelBuffer with NO heavy outlines, crisp pastel/vibrant fills, subtle dorsal pixel spots,
 * waving pectoral fins, forked tails, soft pixelated thriving halos, sleeping 'z's,
 * and pale upside-down dead koi with bold red pixel 'X' eyes.
 */
object PixelKoiSprites {

    private val PIXEL_Z = arrayOf(
        "1111",
        "..1.",
        ".1..",
        "1111"
    )

    fun drawTopDownKoi(
        buffer: PixelBuffer,
        snapshot: FishSnapshot,
        spine: List<SpinePoint>,
        timeSec: Float,
        phaseOffset: Float
    ) {
        if (spine.size < 4) return
        val config = snapshot.config
        val state = snapshot.vitalState
        val scale = (snapshot.lifecycle.sizeScale * if (state == FishVitalState.THRIVING) 1.07f else 1.0f)
            .coerceIn(0.85f, 1.90f)

        val primaryRaw = config.primaryColorArgb.toInt()
        val accentRaw = config.accentColorArgb.toInt()

        val primary = when (state) {
            FishVitalState.DEAD -> PixelBuffer.lerpColor(primaryRaw, 0xFFB8B4C2.toInt(), 0.65f)
            FishVitalState.SLEEPING -> PixelBuffer.lerpColor(primaryRaw, 0xFF201D28.toInt(), 0.34f)
            FishVitalState.THRIVING -> PixelBuffer.lerpColor(primaryRaw, 0xFFFFFFFF.toInt(), 0.10f)
            FishVitalState.SWIMMING -> primaryRaw
        }
        val accent = when (state) {
            FishVitalState.DEAD -> PixelBuffer.lerpColor(accentRaw, 0xFF9894A4.toInt(), 0.65f)
            FishVitalState.SLEEPING -> PixelBuffer.lerpColor(accentRaw, 0xFF201D28.toInt(), 0.34f)
            else -> accentRaw
        }
        val finColor = PixelBuffer.lerpColor(primary, 0xFF1A1722.toInt(), 0.16f)
        val tailColor = PixelBuffer.lerpColor(primary, accent, 0.14f)

        // Resample spine smoothly into 20 points from head (0) -> tail base (1)
        val samples = resampleSpine(spine, 20)

        // 1. Soft pixelated glow halo around THRIVING koi (matches reference screenshot!)
        if (state == FishVitalState.THRIVING) {
            val pulse = 0.80f + 0.20f * sin(timeSec * 3.0f + phaseOffset)
            val glowColor = PixelBuffer.lerpColor(primaryRaw, 0xFFFFFFFF.toInt(), 0.48f)
            for (i in 0 until samples.size - 2) {
                val t = i.toFloat() / (samples.size - 1)
                val bodyR = koiWidthProfile(t) * scale
                val cx = samples[i].x
                val cy = samples[i].y
                val outerR = bodyR + 2.9f
                val ri = outerR.roundToInt() + 1
                for (dy in -ri..ri) {
                    for (dx in -ri..ri) {
                        val px = cx.roundToInt() + dx
                        val py = cy.roundToInt() + dy
                        val dist = hypot(px - cx, py - cy)
                        if (dist > bodyR * 0.55f && dist <= outerR) {
                            val falloff = 1f - ((dist - bodyR * 0.55f) / (outerR - bodyR * 0.55f)).coerceIn(0f, 1f)
                            val alpha = (falloff * falloff * 128f * pulse).roundToInt()
                            if (alpha > 8) {
                                buffer.blendPixel(px, py, glowColor, alpha)
                            }
                        }
                    }
                }
            }
        }

        // 2. Subtle dark contact shadow slightly offset below-right
        val shadowAlpha = if (state == FishVitalState.DEAD) 28 else 45
        for (i in 0 until samples.size - 2 step 2) {
            val t = i.toFloat() / (samples.size - 1)
            val r = (koiWidthProfile(t) * scale * 0.85f).coerceAtLeast(0.8f)
            stampDiskBlend(
                buffer,
                samples[i].x + 1.2f,
                samples[i].y + 1.5f,
                r,
                0xFF100E16.toInt(),
                shadowAlpha
            )
        }

        // 3. Pectoral Fins at shoulder (~26% down spine)
        val shoulderIdx = 5
        val sPrev = samples[shoulderIdx - 1]
        val sCur = samples[shoulderIdx]
        val headAngle = atan2((sPrev.y - sCur.y).toDouble(), (sPrev.x - sCur.x).toDouble()).toFloat()
        val perpAngle = headAngle + (PI / 2.0).toFloat()
        val finWag = if (state == FishVitalState.DEAD) 0f else sin(timeSec * 4.5f + phaseOffset) * 0.22f
        val finLen = (2.6f * scale) * if (config.pattern == KoiPattern.VEIL) 1.35f else 1.0f
        val shoulderR = koiWidthProfile(0.26f) * scale

        for (side in intArrayOf(-1, 1)) {
            val sweepAngle = headAngle + side * (1.85f + finWag * side)
            val startX = sCur.x + cos(perpAngle) * (shoulderR * 0.65f * side)
            val startY = sCur.y + sin(perpAngle) * (shoulderR * 0.65f * side)
            val tipX = startX + cos(sweepAngle) * finLen
            val tipY = startY + sin(sweepAngle) * finLen
            drawThickPixelSegment(buffer, startX, startY, tipX, tipY, 0.85f * scale, finColor)
        }

        // 4. Forked Pixel Tail at rear end of spine
        val tailBase = samples[samples.size - 4]
        val tailTip = samples.last()
        val tailDirAngle = atan2((tailTip.y - tailBase.y).toDouble(), (tailTip.x - tailBase.x).toDouble()).toFloat()
        val tailWag = when (state) {
            FishVitalState.THRIVING -> sin(timeSec * 7.0f + phaseOffset) * 0.36f
            FishVitalState.SWIMMING -> sin(timeSec * 5.2f + phaseOffset) * 0.28f
            FishVitalState.SLEEPING -> sin(timeSec * 1.4f + phaseOffset) * 0.08f
            FishVitalState.DEAD -> 0f
        }
        val tailLen = (3.4f * scale) * if (config.pattern == KoiPattern.VEIL) 1.35f else 1.0f
        for (lobe in intArrayOf(-1, 1)) {
            val a = tailDirAngle + tailWag + lobe * 0.46f
            val lx = tailTip.x + cos(a) * tailLen
            val ly = tailTip.y + sin(a) * tailLen
            drawThickPixelSegment(buffer, tailTip.x, tailTip.y, lx, ly, 0.78f * scale, tailColor)
        }

        // 5. Main Crisp Solid Koi Body along curved spine
        for (i in 0 until samples.size - 1) {
            val t = i.toFloat() / (samples.size - 1)
            val r = koiWidthProfile(t) * scale
            stampDiskSolid(buffer, samples[i].x, samples[i].y, r, primary)
        }

        // 6. Clean Minimalist Pattern Markings (cute 1-3px spots like the reference screenshot!)
        drawKoiPatternSpots(buffer, samples, scale, config.pattern, accent, primary, state == FishVitalState.DEAD)

        // 7. Eyes (head is samples[0] -> samples[2])
        val h0 = samples[0]
        val h2 = samples[2]
        val forward = atan2((h0.y - h2.y).toDouble(), (h0.x - h2.x).toDouble()).toFloat()
        val sideDir = forward + (PI / 2.0).toFloat()
        val eyeForwardX = h0.x - cos(forward) * (0.9f * scale)
        val eyeForwardY = h0.y - sin(forward) * (0.9f * scale)
        val eyeSpread = (1.35f * scale).coerceAtLeast(1.1f)

        when (state) {
            FishVitalState.DEAD -> {
                // Unmistakable bright RED pixel 'X' on the head/eye!
                val ex = (h0.x - cos(forward) * (1.5f * scale)).roundToInt()
                val ey = (h0.y - sin(forward) * (1.5f * scale)).roundToInt()
                val redX = 0xFFFF2448.toInt()
                val paleBg = 0xFFF2EFF6.toInt()
                for (dy in -1..1) {
                    for (dx in -1..1) {
                        buffer.setPixel(ex + dx, ey + dy, paleBg)
                    }
                }
                buffer.setPixel(ex - 1, ey - 1, redX)
                buffer.setPixel(ex + 1, ey - 1, redX)
                buffer.setPixel(ex, ey, redX)
                buffer.setPixel(ex - 1, ey + 1, redX)
                buffer.setPixel(ex + 1, ey + 1, redX)
            }
            FishVitalState.SLEEPING -> {
                // Dim calm closed eyes + small rising pixel 'z'
                val eyeCol = 0xFF181520.toInt()
                val lx = (eyeForwardX + cos(sideDir) * eyeSpread).roundToInt()
                val ly = (eyeForwardY + sin(sideDir) * eyeSpread).roundToInt()
                val rx = (eyeForwardX - cos(sideDir) * eyeSpread).roundToInt()
                val ry = (eyeForwardY - sin(sideDir) * eyeSpread).roundToInt()
                buffer.blendPixel(lx, ly, eyeCol, 155)
                buffer.blendPixel(rx, ry, eyeCol, 155)

                // Two staggered floating minimalist pixel 'z's so sleeping is always legible
                for (zi in 0..1) {
                    val cycle = (timeSec * 0.38f + zi * 0.5f + phaseOffset) % 1f
                    val zx = h0.x.roundToInt() + 2 + zi * 3 + (sin(cycle * 6.28f) * 1.1f).roundToInt()
                    val zy = h0.y.roundToInt() - 4 - (cycle * 8f).roundToInt()
                    val alpha = ((1f - cycle * 0.85f) * 225f).roundToInt().coerceIn(0, 225)
                    for (zr in PIXEL_Z.indices) {
                        for (zc in PIXEL_Z[zr].indices) {
                            if (PIXEL_Z[zr][zc] == '1') {
                                buffer.blendPixel(zx + zc, zy + zr, 0xFFDAD5EC.toInt(), alpha)
                            }
                        }
                    }
                }
            }
            FishVitalState.SWIMMING, FishVitalState.THRIVING -> {
                val eyeCol = 0xFF15131E.toInt()
                val lx = (eyeForwardX + cos(sideDir) * eyeSpread).roundToInt()
                val ly = (eyeForwardY + sin(sideDir) * eyeSpread).roundToInt()
                val rx = (eyeForwardX - cos(sideDir) * eyeSpread).roundToInt()
                val ry = (eyeForwardY - sin(sideDir) * eyeSpread).roundToInt()
                buffer.setPixel(lx, ly, eyeCol)
                buffer.setPixel(rx, ry, eyeCol)
            }
        }
    }

    private fun drawKoiPatternSpots(
        buffer: PixelBuffer,
        samples: List<SpinePoint>,
        scale: Float,
        pattern: KoiPattern,
        accent: Int,
        primary: Int,
        isDead: Boolean
    ) {
        when (pattern) {
            KoiPattern.SOLID -> Unit
            KoiPattern.SPOTTED -> {
                val p1 = samples[4]
                val p2 = samples[8]
                val p3 = samples[11]
                buffer.setPixel(p1.x.roundToInt(), p1.y.roundToInt(), accent)
                buffer.setPixel(p2.x.roundToInt() + 1, p2.y.roundToInt(), accent)
                buffer.setPixel(p3.x.roundToInt(), p3.y.roundToInt() + 1, accent)
            }
            KoiPattern.KOHAKU -> {
                stampDiskSolid(buffer, samples[5].x, samples[5].y, 1.35f * scale, accent)
                stampDiskSolid(buffer, samples[10].x, samples[10].y, 1.0f * scale, accent)
            }
            KoiPattern.CALICO -> {
                val sumi = if (isDead) 0xFF5D5968.toInt() else 0xFF282433.toInt()
                stampDiskSolid(buffer, samples[5].x, samples[5].y, 1.25f * scale, accent)
                buffer.setPixel(samples[8].x.roundToInt(), samples[8].y.roundToInt(), sumi)
                buffer.setPixel(samples[8].x.roundToInt() + 1, samples[8].y.roundToInt(), sumi)
                buffer.setPixel(samples[12].x.roundToInt(), samples[12].y.roundToInt(), sumi)
            }
            KoiPattern.TANCHO -> {
                val crownRed = if (isDead) 0xFFB06D78.toInt() else 0xFFE65367.toInt()
                stampDiskSolid(buffer, samples[3].x, samples[3].y, 1.15f * scale, crownRed)
            }
            KoiPattern.VEIL -> {
                val shimmer = PixelBuffer.lerpColor(primary, 0xFFFFFFFF.toInt(), 0.42f)
                buffer.setPixel(samples[5].x.roundToInt(), samples[5].y.roundToInt(), shimmer)
                buffer.setPixel(samples[7].x.roundToInt(), samples[7].y.roundToInt(), shimmer)
                buffer.setPixel(samples[9].x.roundToInt(), samples[9].y.roundToInt(), accent)
            }
        }
    }

    /**
     * Iconic plump top-down koi width curve (t = 0 rounded snout -> t = 1 slender tail base).
     */
    private fun koiWidthProfile(t: Float): Float {
        return when {
            t < 0.22f -> 1.95f + (t / 0.22f) * 0.85f
            t < 0.62f -> 2.80f - ((t - 0.22f) / 0.40f) * 1.25f
            else -> (1.55f - ((t - 0.62f) / 0.38f) * 0.95f).coerceAtLeast(0.60f)
        }
    }

    private fun resampleSpine(spine: List<SpinePoint>, count: Int): List<SpinePoint> {
        val result = ArrayList<SpinePoint>(count)
        val lastIdx = spine.size - 1
        for (i in 0 until count) {
            val u = (i.toFloat() / (count - 1)) * lastIdx
            val idx = u.toInt().coerceIn(0, lastIdx - 1)
            val frac = u - idx
            val a = spine[idx]
            val b = spine[idx + 1]
            result.add(SpinePoint(a.x + (b.x - a.x) * frac, a.y + (b.y - a.y) * frac))
        }
        return result
    }

    private fun stampDiskSolid(buffer: PixelBuffer, cx: Float, cy: Float, radius: Float, argb: Int) {
        val ri = radius.roundToInt() + 1
        val r2 = radius * radius
        val icx = cx.roundToInt()
        val icy = cy.roundToInt()
        for (dy in -ri..ri) {
            for (dx in -ri..ri) {
                val px = icx + dx
                val py = icy + dy
                val d2 = (px - cx) * (px - cx) + (py - cy) * (py - cy)
                if (d2 <= r2) {
                    buffer.setPixel(px, py, argb)
                }
            }
        }
    }

    private fun stampDiskBlend(
        buffer: PixelBuffer,
        cx: Float,
        cy: Float,
        radius: Float,
        rgb: Int,
        alpha: Int
    ) {
        val ri = radius.roundToInt() + 1
        val r2 = radius * radius
        val icx = cx.roundToInt()
        val icy = cy.roundToInt()
        for (dy in -ri..ri) {
            for (dx in -ri..ri) {
                val px = icx + dx
                val py = icy + dy
                val d2 = (px - cx) * (px - cx) + (py - cy) * (py - cy)
                if (d2 <= r2) {
                    buffer.blendPixel(px, py, rgb, alpha)
                }
            }
        }
    }

    private fun drawThickPixelSegment(
        buffer: PixelBuffer,
        x0: Float,
        y0: Float,
        x1: Float,
        y1: Float,
        radius: Float,
        argb: Int
    ) {
        val steps = (hypot(x1 - x0, y1 - y0) * 2.5f).roundToInt().coerceAtLeast(3)
        for (s in 0..steps) {
            val f = s.toFloat() / steps
            val px = x0 + (x1 - x0) * f
            val py = y0 + (y1 - y0) * f
            stampDiskSolid(buffer, px, py, radius, argb)
        }
    }
}
