package com.koidio.app.ui.pond

import com.koidio.app.model.FishSnapshot
import com.koidio.app.model.FishVitalState
import com.koidio.app.model.PondHarmonyStats
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

data class PixelFishPlacement(
    val snapshot: FishSnapshot,
    val x: Float,
    val y: Float,
    val facingRight: Boolean,
    val phaseOffset: Float
)

data class PixelRipple(
    val x: Float,
    val y: Float,
    val ageSec: Float
)

/**
 * Pure-Kotlin unified-grid renderer for the single perfected Japanese Zen Koi Pond.
 * Features serene clean water depth bands with subtle narrow Bayer dithering seams,
 * glowing Japanese stone lantern (Tōrō) with warm water reflection, organic mossy boulders,
 * overhanging sakura blossoms, trickling bamboo kakehi water spout, 3/4 floating lily pads
 * & blooming pink lotuses, swaying underwater eelgrass, and unobstructed depth zones.
 */
object PixelPondRenderer {

    // Hand-Curated Japanese Zen Garden & Pond Palette
    private const val SKY_TOP = 0xFF10252E.toInt()
    private const val SKY_MID = 0xFF1A3A44.toInt()
    private const val SKY_HORIZON = 0xFF28555C.toInt()

    private const val WATER_SURFACE_FOAM = 0xFFA2F7EA.toInt()
    private const val WATER_SURFACE_LINE = 0xFF56CFC8.toInt()
    private const val WATER_BAND_0 = 0xFF248C98.toInt()
    private const val WATER_BAND_1 = 0xFF1B7284.toInt()
    private const val WATER_BAND_2 = 0xFF13596E.toInt()
    private const val WATER_BAND_3 = 0xFF0C4356.toInt()
    private const val WATER_BAND_4 = 0xFF082E3D.toInt()

    private const val STONE_OUTLINE = 0xFF0D1C24.toInt()
    private const val STONE_DARK = 0xFF243B44.toInt()
    private const val STONE_MID = 0xFF425F67.toInt()
    private const val STONE_LIGHT = 0xFF6B8A8D.toInt()

    private const val MOSS_DARK = 0xFF245A35.toInt()
    private const val MOSS_MID = 0xFF458F48.toInt()
    private const val MOSS_LIGHT = 0xFF7AC662.toInt()

    private const val BAMBOO_DARK = 0xFF344A1E.toInt()
    private const val BAMBOO_MID = 0xFF7B9941.toInt()
    private const val BAMBOO_LIGHT = 0xFFB8D16E.toInt()

    private const val LANTERN_WARM = 0xFFFFD166.toInt()
    private const val LANTERN_CORE = 0xFFFFF5C2.toInt()

    private const val PAD_OUTLINE = 0xFF103420.toInt()
    private const val PAD_DARK = 0xFF256835.toInt()
    private const val PAD_MID = 0xFF439B46.toInt()
    private const val PAD_LIGHT = 0xFF79CC62.toInt()

    private const val LOTUS_SHADOW = 0xFFD9648B.toInt()
    private const val LOTUS_MID = 0xFFFF9EBC.toInt()
    private const val LOTUS_LIGHT = 0xFFFFE6F0.toInt()
    private const val LOTUS_GOLD = 0xFFFFE26A.toInt()

    private const val WEED_DARK = 0xFF14473B.toInt()
    private const val WEED_MID = 0xFF297D5E.toInt()
    private const val WEED_LIGHT = 0xFF56BD84.toInt()

    private const val SAND_DARK = 0xFF0A2A35.toInt()
    private const val SAND_MID = 0xFF133E4B.toInt()
    private const val SAND_LIGHT = 0xFF1E5663.toInt()

    fun surfaceYFor(height: Int): Int = (height * 0.17f).roundToInt().coerceIn(28, height / 3)
    fun floorYFor(height: Int): Int = (height * 0.775f).roundToInt().coerceIn(height / 2, height - 24)

    fun render(
        buffer: PixelBuffer,
        fishPlacements: List<PixelFishPlacement>,
        harmonyStats: PondHarmonyStats,
        showLilyPads: Boolean,
        showFloatingPetals: Boolean,
        ripples: List<PixelRipple>,
        timeSec: Float
    ) {
        val h = buffer.height
        val surfaceY = surfaceYFor(h)
        val floorY = floorYFor(h)

        // 1. Serene misty garden twilight backdrop + distant bamboo & hedges
        drawGardenBackdrop(buffer, surfaceY)

        // 2. Silky clean layered jade-teal water with narrow Bayer dithering seams & gentle god-rays
        drawSilkyZenWater(buffer, surfaceY, floorY, harmonyStats.waterClarity, timeSec)

        // 3. Organic sandy pond bed, irregular river stones, and swaying underwater eelgrass
        drawPondBedAndStones(buffer, floorY)
        drawUnderwaterPondweed(buffer, floorY, timeSec)

        // 4. Delicate underwater lily pad stems
        if (showLilyPads) {
            drawLilyPadStems(buffer, surfaceY, harmonyStats.lilyPadCount, timeSec)
        }

        // 5. Ambient rising micro-bubbles
        drawAmbientBubbles(buffer, surfaceY, floorY, timeSec)

        // 6. Sleeping Koi (resting peacefully right above the pond floor hollow)
        for (p in fishPlacements) {
            if (p.snapshot.vitalState == FishVitalState.SLEEPING) {
                PixelKoiSprites.drawKoi(
                    buffer = buffer,
                    snapshot = p.snapshot,
                    cx = p.x.roundToInt(),
                    cy = p.y.roundToInt(),
                    facingRight = p.facingRight,
                    timeSec = timeSec,
                    phaseOffset = p.phaseOffset
                )
            }
        }

        // 7. Swimming & Thriving Koi (gliding through crystal mid-water)
        for (p in fishPlacements) {
            val st = p.snapshot.vitalState
            if (st == FishVitalState.SWIMMING || st == FishVitalState.THRIVING) {
                PixelKoiSprites.drawKoi(
                    buffer = buffer,
                    snapshot = p.snapshot,
                    cx = p.x.roundToInt(),
                    cy = p.y.roundToInt(),
                    facingRight = p.facingRight,
                    timeSec = timeSec,
                    phaseOffset = p.phaseOffset
                )
            }
        }

        // 8. Shimmering undulating water surface & warm stone lantern water reflection
        drawWaterSurface(buffer, surfaceY, timeSec)
        drawLanternWaterReflection(buffer, surfaceY, timeSec)
        drawSurfaceRipples(buffer, ripples)

        // 9. Organic mossy stone rim, Japanese Tōrō stone lantern, overhanging sakura branch & bamboo spout
        drawStoneRimLanternAndSpout(buffer, surfaceY, timeSec)

        // 10. 3/4 Perspective Lily Pads & Blooming Pink Lotuses resting along the water surface
        if (showLilyPads) {
            drawSurfaceLilyPadsAndLotuses(
                buffer = buffer,
                surfaceY = surfaceY,
                lilyPadCount = harmonyStats.lilyPadCount,
                lotusCount = harmonyStats.lotusBloomCount,
                timeSec = timeSec
            )
        }

        // 11. Dead Koi drawn AFTER lily pads so belly-up fish & bright red pixel 'X' eyes are 100% unobstructed!
        for (p in fishPlacements) {
            if (p.snapshot.vitalState == FishVitalState.DEAD) {
                PixelKoiSprites.drawKoi(
                    buffer = buffer,
                    snapshot = p.snapshot,
                    cx = p.x.roundToInt(),
                    cy = p.y.roundToInt(),
                    facingRight = p.facingRight,
                    timeSec = timeSec,
                    phaseOffset = p.phaseOffset
                )
                val bob = ((timeSec * 2.2f + p.phaseOffset).toInt() and 1)
                buffer.blendPixel(p.x.roundToInt() - 14 - bob, p.y.roundToInt() - 1, WATER_SURFACE_FOAM, 160)
                buffer.blendPixel(p.x.roundToInt() + 14 + bob, p.y.roundToInt() - 1, WATER_SURFACE_FOAM, 160)
            }
        }

        // 12. Drifting pink sakura petals
        if (showFloatingPetals) {
            drawDriftingSakuraPetals(buffer, surfaceY, timeSec)
        }
    }

    private fun drawGardenBackdrop(buffer: PixelBuffer, surfaceY: Int) {
        val w = buffer.width
        for (y in 0 until surfaceY) {
            val t = y.toFloat() / surfaceY.coerceAtLeast(1)
            val baseCol = if (t < 0.52f) {
                PixelBuffer.lerpColor(SKY_TOP, SKY_MID, t / 0.52f)
            } else {
                PixelBuffer.lerpColor(SKY_MID, SKY_HORIZON, (t - 0.52f) / 0.48f)
            }
            for (x in 0 until w) {
                buffer.setPixel(x, y, baseCol)
            }
        }

        // Distant serene vertical bamboo stalks in the garden mist
        val stalkCol = 0xFF1B4148.toInt()
        val stalkNode = 0xFF143138.toInt()
        val bambooXs = intArrayOf(40, 46, 54, 96, 103)
        for (bx in bambooXs) {
            if (bx >= w) continue
            for (y in 3 until surfaceY - 4) {
                buffer.setPixel(bx, y, if (y % 9 == 0) stalkNode else stalkCol)
                buffer.blendPixel(bx + 1, y, stalkCol, 140)
            }
        }

        // Soft layered garden foliage hedge behind the stone rim
        val hedgeDark = 0xFF133137.toInt()
        val hedgeMid = 0xFF1E484B.toInt()
        val hedgeLight = 0xFF295D5B.toInt()
        for (x in 0 until w) {
            val mound = (sin(x * 0.08) * 4.5 + cos(x * 0.17) * 2.2).roundToInt()
            val topY = (surfaceY - 14 + mound).coerceAtLeast(6)
            for (y in topY until surfaceY) {
                val col = when {
                    y == topY -> hedgeLight
                    y < topY + 3 -> hedgeMid
                    else -> hedgeDark
                }
                buffer.setPixel(x, y, col)
            }
        }
    }

    private fun drawSilkyZenWater(
        buffer: PixelBuffer,
        surfaceY: Int,
        floorY: Int,
        clarity: Float,
        timeSec: Float
    ) {
        val w = buffer.width
        val h = buffer.height
        val bands = intArrayOf(WATER_BAND_0, WATER_BAND_1, WATER_BAND_2, WATER_BAND_3, WATER_BAND_4)
        val waterHeight = (h - surfaceY).coerceAtLeast(1).toFloat()

        // Clean tranquil solid bands with narrow, silky 28%-width Bayer dither transitions ONLY at seams!
        for (y in surfaceY until h) {
            val depthT = ((y - surfaceY) / waterHeight).coerceIn(0f, 0.999f)
            val scaled = depthT * (bands.size - 1)
            val bandIdx = scaled.toInt().coerceIn(0, bands.size - 2)
            val rawFrac = scaled - bandIdx
            // Remap rawFrac so middle of each band is crisp solid color and only seam region dithers
            val seamFrac = ((rawFrac - 0.68f) / 0.32f).coerceIn(0f, 1f)
            val cA = bands[bandIdx]
            val cB = bands[bandIdx + 1]

            for (x in 0 until w) {
                val col = when {
                    seamFrac <= 0f -> cA
                    seamFrac >= 1f -> cB
                    seamFrac > PixelBuffer.bayerThreshold(x, y) -> cB
                    else -> cA
                }
                buffer.setPixel(x, y, col)
            }
        }

        // Gentle diagonal sunlit god-rays descending through clear teal water
        val rayAlphaBase = (16 + clarity * 16).roundToInt()
        val rayStarts = floatArrayOf(w * 0.24f, w * 0.56f, w * 0.80f)
        val rayWidths = floatArrayOf(14f, 18f, 11f)
        val maxRayDepth = (floorY - surfaceY).coerceAtLeast(12)

        for (i in rayStarts.indices) {
            val sway = sin(timeSec * 0.55f + i * 2.1f) * 4.0f
            val baseX = rayStarts[i] + sway
            val halfW = rayWidths[i] * 0.5f
            for (dy in 3 until maxRayDepth) {
                val y = surfaceY + dy
                val depthFade = 1f - (dy.toFloat() / maxRayDepth)
                val slantX = baseX - dy * 0.22f
                val span = (halfW * (0.75f + 0.45f * (1f - depthFade))).roundToInt()
                val x0 = (slantX - span).roundToInt()
                val x1 = (slantX + span).roundToInt()
                for (x in x0..x1) {
                    val edgeFade = 1f - (abs(x - slantX) / (span + 1f))
                    val alpha = (rayAlphaBase * depthFade * edgeFade).roundToInt()
                    if (alpha > 3) {
                        buffer.blendPixel(x, y, WATER_SURFACE_FOAM, alpha)
                    }
                }
            }
        }

        // Subtle animated pixel caustic glint bars near upper water
        for (i in 0..6) {
            val drift = ((timeSec * (4.0f + (i % 3) * 1.6f) + i * 27f) % (w + 18f)) - 9f
            val cy = surfaceY + 7 + (i * 11) % ((floorY - surfaceY) / 2).coerceAtLeast(14)
            val len = 3 + (i % 3) * 2
            val alpha = 28 + (i % 2) * 12
            for (dx in 0 until len) {
                buffer.blendPixel(drift.roundToInt() + dx, cy, WATER_SURFACE_FOAM, alpha)
            }
        }
    }

    private fun drawWaterSurface(buffer: PixelBuffer, surfaceY: Int, timeSec: Float) {
        val w = buffer.width
        for (x in 0 until w) {
            val wave = sin(x * 0.13f + timeSec * 2.1f) * 1.0f + cos(x * 0.055f - timeSec * 1.2f) * 0.6f
            val wy = surfaceY + wave.roundToInt()
            buffer.blendPixel(x, wy - 1, WATER_SURFACE_FOAM, 125)
            buffer.setPixel(x, wy, WATER_SURFACE_LINE)
            if (((x + (timeSec * 5f).toInt()) % 10) < 3) {
                buffer.setPixel(x, wy, WATER_SURFACE_FOAM)
            }
            buffer.blendPixel(x, wy + 1, WATER_SURFACE_LINE, 105)
        }
    }

    private fun drawLanternWaterReflection(buffer: PixelBuffer, surfaceY: Int, timeSec: Float) {
        val lanternX = 24
        val flicker = 0.8f + 0.2f * sin(timeSec * 6.5f)
        for (dy in 2..16) {
            val sway = (sin(timeSec * 3.0f + dy * 0.55f) * 1.6f).roundToInt()
            val halfW = (4 - dy / 5).coerceAtLeast(1)
            val alpha = ((1f - dy / 17f) * 90f * flicker).roundToInt()
            for (dx in -halfW..halfW) {
                buffer.blendPixel(lanternX + dx + sway, surfaceY + dy, LANTERN_WARM, alpha)
            }
        }
    }

    private fun drawStoneRimLanternAndSpout(buffer: PixelBuffer, surfaceY: Int, timeSec: Float) {
        val w = buffer.width

        // Organic irregular mossy boulders along the top pond ledge
        val boulders = listOf(
            intArrayOf((w * 0.06f).roundToInt(), 15, 7, 1),
            intArrayOf((w * 0.20f).roundToInt(), 16, 6, 0),
            intArrayOf((w * 0.36f).roundToInt(), 19, 7, 1),
            intArrayOf((w * 0.53f).roundToInt(), 15, 6, 0),
            intArrayOf((w * 0.68f).roundToInt(), 18, 7, 1),
            intArrayOf((w * 0.83f).roundToInt(), 15, 6, 0),
            intArrayOf((w * 0.96f).roundToInt(), 15, 8, 1)
        )
        for (b in boulders) {
            drawOrganicPixelStone(
                buffer = buffer,
                cx = b[0],
                cy = surfaceY - b[2] + 2,
                rx = b[1],
                ry = b[2],
                mossy = b[3] == 1,
                seed = b[0]
            )
        }

        // Japanese Stone Garden Lantern (Tōrō) perched on the left bank (x = 24)
        drawStoneLantern(buffer, cx = 24, baseY = surfaceY - 5, timeSec = timeSec)

        // Rich overhanging Sakura blossom branch framing the top-left corner
        val branchDark = 0xFF2D1B1E.toInt()
        val branchMid = 0xFF4B2D30.toInt()
        buffer.drawLine(0, 6, 26, 13, branchDark)
        buffer.drawLine(0, 7, 24, 14, branchMid)
        buffer.drawLine(10, 9, 34, 6, branchDark)
        buffer.drawLine(16, 11, 31, 16, branchMid)
        val blossoms = listOf(
            5 to 5, 11 to 7, 17 to 11, 24 to 13, 30 to 16,
            21 to 6, 28 to 5, 34 to 7, 8 to 11, 14 to 5
        )
        for ((bx, by) in blossoms) {
            buffer.fillEllipse(bx, by, 3, 2, LOTUS_MID)
            buffer.setPixel(bx - 1, by - 1, LOTUS_LIGHT)
            buffer.setPixel(bx, by, LOTUS_LIGHT)
            buffer.setPixel(bx + 1, by + 1, LOTUS_SHADOW)
        }

        // Bamboo Kakehi Water Spout on the right rim pouring a sparkling stream into the pond
        val spoutTipX = w - 22
        val spoutTipY = surfaceY - 8
        val spoutBaseX = w - 1
        val spoutBaseY = surfaceY - 14

        for (t in 0..22) {
            val frac = t / 22f
            val bx = (spoutTipX + (spoutBaseX - spoutTipX) * frac).roundToInt()
            val by = (spoutTipY + (spoutBaseY - spoutTipY) * frac).roundToInt()
            val isNode = (t == 7 || t == 15)
            buffer.setPixel(bx, by - 2, STONE_OUTLINE)
            buffer.setPixel(bx, by - 1, if (isNode) BAMBOO_DARK else BAMBOO_LIGHT)
            buffer.setPixel(bx, by, if (isNode) BAMBOO_DARK else BAMBOO_MID)
            buffer.setPixel(bx, by + 1, BAMBOO_DARK)
            buffer.setPixel(bx, by + 2, STONE_OUTLINE)
        }
        buffer.setPixel(spoutTipX - 1, spoutTipY, STONE_OUTLINE)
        buffer.setPixel(spoutTipX - 1, spoutTipY + 1, STONE_OUTLINE)

        // Sparkling pixel water stream pouring into pond
        val splashX = spoutTipX - 3
        val splashY = surfaceY + 1
        for (i in 0..10) {
            val frac = i / 10f
            val sx = (spoutTipX - 1 - frac * 2.5f).roundToInt()
            val sy = (spoutTipY + 1 + frac * (splashY - spoutTipY - 1)).roundToInt()
            val sparkle = ((i - (timeSec * 14f).toInt()) % 3 == 0)
            buffer.setPixel(sx, sy, if (sparkle) 0xFFFFFFFF.toInt() else WATER_SURFACE_FOAM)
            buffer.blendPixel(sx + 1, sy, WATER_SURFACE_LINE, 180)
        }

        // Concentric delicate pixel ripples where stream hits surface
        val splashPhase = (timeSec * 2.4f) % 1f
        val rRx = (3 + splashPhase * 11f).roundToInt()
        val rRy = (1 + splashPhase * 3.0f).roundToInt()
        val rAlpha = ((1f - splashPhase) * 185f).roundToInt()
        buffer.drawEllipseOutline(splashX, splashY + 1, rRx, rRy, PixelBuffer.withAlpha(WATER_SURFACE_FOAM, rAlpha))
        val drop = ((timeSec * 8f).toInt() % 3)
        buffer.setPixel(splashX - 2 - drop, splashY - 2 + (drop % 2), WATER_SURFACE_FOAM)
        buffer.setPixel(splashX + 2 + drop, splashY - 1 - (drop % 2), WATER_SURFACE_FOAM)
    }

    private fun drawStoneLantern(buffer: PixelBuffer, cx: Int, baseY: Int, timeSec: Float) {
        // Warm glow halo around the lantern firebox
        val pulse = 0.85f + 0.15f * sin(timeSec * 5.2f)
        val glowCenterY = baseY - 6
        for (dy in -7..7) {
            for (dx in -8..8) {
                val d = (dx * dx + dy * dy).toFloat() / 64f
                if (d < 1f) {
                    val a = ((1f - d) * (1f - d) * 75f * pulse).roundToInt()
                    buffer.blendPixel(cx + dx, glowCenterY + dy, LANTERN_WARM, a)
                }
            }
        }

        // Crisp 11x14 pixel Japanese Tōrō stone lantern sprite
        val lantern = arrayOf(
            ".....O.....",
            "....OLO....",
            "..OOLLLOO..",
            ".OLLMLLMOO.",
            "OOODDDDDDOO",
            "..OMCCCMO..",
            "..OMCWCMO..",
            "..OMCCCMO..",
            "..OODDDDO..",
            "...OOMOO...",
            "...OOMOO...",
            "..OOMMMOO..",
            ".OODDDDDOO."
        )
        val halfW = lantern[0].length / 2
        val topY = baseY - lantern.size + 1
        for (r in lantern.indices) {
            for (c in lantern[r].indices) {
                val col = when (lantern[r][c]) {
                    'O' -> STONE_OUTLINE
                    'L' -> STONE_LIGHT
                    'M' -> STONE_MID
                    'D' -> STONE_DARK
                    'C' -> LANTERN_WARM
                    'W' -> LANTERN_CORE
                    else -> continue
                }
                buffer.setPixel(cx + c - halfW, topY + r, col)
            }
        }
    }

    private fun drawOrganicPixelStone(
        buffer: PixelBuffer,
        cx: Int,
        cy: Int,
        rx: Int,
        ry: Int,
        mossy: Boolean,
        seed: Int
    ) {
        val rx2 = (rx * rx).toFloat().coerceAtLeast(1f)
        val ry2 = (ry * ry).toFloat().coerceAtLeast(1f)
        for (dy in -ry..ry) {
            for (dx in -rx..rx) {
                // Organic contour perturbation so stones look hand-shaped instead of geometric ovals
                val bump = sin((dx + seed) * 0.45) * 0.10 + cos((dy - seed) * 0.65) * 0.08
                val d = (dx * dx) / rx2 + (dy * dy) / ry2 + bump.toFloat()
                if (d > 1.0f) continue
                val mossEdge = -ry / 4 + ((sin((dx + seed) * 0.55) * 1.4).roundToInt())
                val col = when {
                    d > 0.78f -> STONE_OUTLINE
                    mossy && dy <= mossEdge && dx > -rx * 3 / 4 && dx < rx * 3 / 4 -> {
                        when {
                            dy <= mossEdge - 2 -> MOSS_LIGHT
                            ((dx + dy + seed) and 1) == 0 -> MOSS_MID
                            else -> MOSS_DARK
                        }
                    }
                    dy < -ry / 5 && dx < rx / 3 -> STONE_LIGHT
                    dy > ry / 3 -> STONE_DARK
                    else -> STONE_MID
                }
                buffer.setPixel(cx + dx, cy + dy, col)
            }
        }
    }

    private fun drawPondBedAndStones(buffer: PixelBuffer, floorY: Int) {
        val w = buffer.width
        val h = buffer.height

        // Undulating warm-teal sandy pond floor with subtle organic ripples
        for (x in 0 until w) {
            val ridge = (sin(x * 0.06) * 3.0 + cos(x * 0.14) * 1.4).roundToInt()
            val bedTop = floorY + ridge
            for (y in bedTop until h) {
                val depth = (y - bedTop).toFloat() / (h - bedTop).coerceAtLeast(1)
                val col = when {
                    y == bedTop || y == bedTop + 1 -> SAND_LIGHT
                    depth < 0.25f -> SAND_MID
                    depth < 0.45f -> if (PixelBuffer.bayerThreshold(x, y) < (depth - 0.25f) * 5f) SAND_DARK else SAND_MID
                    else -> SAND_DARK
                }
                buffer.setPixel(x, y, col)
            }
        }

        // Organic scattered gravel speckles across the sand bed
        for (i in 0..26) {
            val h1 = ((i * 73856093) xor (i * 19349663)) and 0x7FFFFFFF
            val h2 = ((i * 83492791) xor (i * 297121507)) and 0x7FFFFFFF
            val gx = h1 % (w - 2).coerceAtLeast(1)
            val gy = floorY + 5 + (h2 % (h - floorY - 8).coerceAtLeast(10))
            buffer.setPixel(gx, gy, if (i % 2 == 0) SAND_LIGHT else STONE_DARK)
            if (i % 3 == 0) buffer.setPixel(gx + 1, gy, SAND_MID)
        }

        // Layered natural river pebbles framing the left/right edges (leaving a cozy hollow for sleeping fish!)
        val floorStones = listOf(
            intArrayOf((w * 0.07f).roundToInt(), floorY + 3, 15, 7, 1),
            intArrayOf((w * 0.22f).roundToInt(), floorY + 8, 10, 4, 0),
            intArrayOf((w * 0.40f).roundToInt(), floorY + 11, 11, 5, 1),
            intArrayOf((w * 0.62f).roundToInt(), floorY + 10, 9, 4, 0),
            intArrayOf((w * 0.78f).roundToInt(), floorY + 7, 13, 5, 1),
            intArrayOf((w * 0.93f).roundToInt(), floorY + 3, 15, 7, 1),
            // Lower foreground stones behind bottom bar for richness
            intArrayOf((w * 0.14f).roundToInt(), floorY + 24, 13, 6, 0),
            intArrayOf((w * 0.85f).roundToInt(), floorY + 25, 14, 6, 0)
        )
        for (s in floorStones) {
            buffer.fillEllipse(s[0], s[1] + s[3], s[2] + 1, 2, PixelBuffer.withAlpha(0xFF04141C.toInt(), 110))
            drawOrganicPixelStone(buffer, s[0], s[1], s[2], s[3], mossy = s[4] == 1, seed = s[0] * 3)
        }
    }

    private fun drawUnderwaterPondweed(buffer: PixelBuffer, floorY: Int, timeSec: Float) {
        val w = buffer.width
        val clusters = listOf(
            Triple((w * 0.08f).roundToInt(), 34, 0.3f),
            Triple((w * 0.14f).roundToInt(), 25, 1.1f),
            Triple((w * 0.21f).roundToInt(), 17, 1.9f),
            Triple((w * 0.77f).roundToInt(), 19, 2.8f),
            Triple((w * 0.85f).roundToInt(), 29, 3.7f),
            Triple((w * 0.92f).roundToInt(), 36, 4.8f)
        )

        for ((baseX, stemH, phase) in clusters) {
            val baseY = floorY + 4
            for (step in 0 until stemH) {
                val frac = step.toFloat() / stemH
                val sway = sin(timeSec * 1.5f + phase + frac * 3.0f) * (3.6f * frac)
                val x = baseX + sway.roundToInt()
                val y = baseY - step
                val col = when {
                    frac > 0.72f -> WEED_LIGHT
                    frac > 0.30f -> WEED_MID
                    else -> WEED_DARK
                }
                buffer.setPixel(x, y, col)
                if (step % 4 == 2 && step < stemH - 2) {
                    val side = if ((step / 4) % 2 == 0) 1 else -1
                    buffer.setPixel(x + side, y, col)
                    buffer.setPixel(x + side * 2, y - 1, WEED_LIGHT)
                }
            }
        }
    }

    private fun drawAmbientBubbles(buffer: PixelBuffer, surfaceY: Int, floorY: Int, timeSec: Float) {
        val w = buffer.width
        val span = (floorY - surfaceY - 10).coerceAtLeast(20)
        for (i in 0..7) {
            val cycle = (timeSec * (0.15f + (i % 3) * 0.045f) + i * 0.29f) % 1f
            val bx = ((w * (0.11f + i * 0.11f)).roundToInt() + (sin(cycle * 8.5f + i) * 2.2f).roundToInt())
            val by = floorY - 5 - (cycle * span).roundToInt()
            val alpha = (100 + (1f - cycle) * 75f).roundToInt()
            buffer.blendPixel(bx, by, WATER_SURFACE_FOAM, alpha)
        }
    }

    private fun lilyPadAnchors(width: Int): List<Pair<Int, Int>> = listOf(
        Pair((width * 0.14f).roundToInt(), 11),
        Pair((width * 0.73f).roundToInt(), 12),
        Pair((width * 0.45f).roundToInt(), 10),
        Pair((width * 0.30f).roundToInt(), 9),
        Pair((width * 0.60f).roundToInt(), 9),
        Pair((width * 0.88f).roundToInt(), 9)
    )

    private fun drawLilyPadStems(buffer: PixelBuffer, surfaceY: Int, count: Int, timeSec: Float) {
        val anchors = lilyPadAnchors(buffer.width)
        val active = count.coerceIn(2, anchors.size)
        for (i in 0 until active) {
            val (ax, _) = anchors[i]
            val stemLen = 13 + (i % 3) * 6
            for (dy in 2 until stemLen) {
                val sway = (sin(timeSec * 1.1f + i + dy * 0.18f) * 1.3f).roundToInt()
                val alpha = ((1f - dy.toFloat() / stemLen) * 140f).roundToInt()
                buffer.blendPixel(ax + sway, surfaceY + dy, WEED_DARK, alpha)
            }
        }
    }

    private fun drawSurfaceLilyPadsAndLotuses(
        buffer: PixelBuffer,
        surfaceY: Int,
        lilyPadCount: Int,
        lotusCount: Int,
        timeSec: Float
    ) {
        val anchors = lilyPadAnchors(buffer.width)
        val activePads = lilyPadCount.coerceIn(2, anchors.size)

        for (i in 0 until activePads) {
            val (ax, rx) = anchors[i]
            val ry = (rx * 0.33f).roundToInt().coerceAtLeast(3)
            val bobX = (sin(timeSec * 0.85f + i * 1.7f) * 1.2f).roundToInt()
            val bobY = (cos(timeSec * 1.15f + i * 1.3f) * 0.6f).roundToInt()
            val cx = ax + bobX
            val cy = surfaceY + 1 + (i % 2) + bobY

            buffer.fillEllipse(cx, cy + 2, rx, ry, PixelBuffer.withAlpha(0xFF051C24.toInt(), 90))

            val rx2 = (rx * rx).toFloat()
            val ry2 = (ry * ry).toFloat()
            val notchRight = (i % 2 == 0)
            for (dy in -ry..ry) {
                for (dx in -rx..rx) {
                    val d = (dx * dx) / rx2 + (dy * dy) / ry2
                    if (d > 1.0f) continue
                    if (notchRight && dx > rx / 3 && abs(dy) <= (dx - rx / 3) / 2) continue
                    if (!notchRight && dx < -rx / 3 && abs(dy) <= (-dx - rx / 3) / 2) continue

                    val col = when {
                        d > 0.76f -> PAD_OUTLINE
                        dy <= -ry / 2 -> PAD_LIGHT
                        dy >= ry / 2 -> PAD_DARK
                        else -> PAD_MID
                    }
                    buffer.setPixel(cx + dx, cy + dy, col)
                }
            }

            if (i < lotusCount) {
                drawPixelLotus(buffer, cx, cy - 2)
            }
        }
    }

    private fun drawPixelLotus(buffer: PixelBuffer, cx: Int, cy: Int) {
        val lotus = arrayOf(
            "...L.L...",
            ".L.LML.L.",
            "LMMLGLMM.",
            "SMMMGMMMS",
            ".SSSSSSS."
        )
        val halfW = lotus[0].length / 2
        val halfH = lotus.size / 2
        for (r in lotus.indices) {
            for (c in lotus[r].indices) {
                val col = when (lotus[r][c]) {
                    'L' -> LOTUS_LIGHT
                    'M' -> LOTUS_MID
                    'S' -> LOTUS_SHADOW
                    'G' -> LOTUS_GOLD
                    else -> continue
                }
                buffer.setPixel(cx + c - halfW, cy + r - halfH, col)
            }
        }
    }

    private fun drawSurfaceRipples(buffer: PixelBuffer, ripples: List<PixelRipple>) {
        // Delicate 1px elliptical pixel ripples using crisp perimeter stepping
        for (r in ripples) {
            val progress = (r.ageSec / 1.4f).coerceIn(0f, 1f)
            val rx = (4 + progress * 22f).roundToInt()
            val ry = (2 + progress * 8f).roundToInt()
            val alpha = ((1f - progress) * 165f).roundToInt()
            drawThinPixelEllipse(buffer, r.x.roundToInt(), r.y.roundToInt(), rx, ry, WATER_SURFACE_FOAM, alpha)
            if (progress > 0.25f) {
                drawThinPixelEllipse(
                    buffer,
                    r.x.roundToInt(),
                    r.y.roundToInt(),
                    (rx * 0.58f).roundToInt(),
                    (ry * 0.58f).roundToInt(),
                    WATER_SURFACE_FOAM,
                    alpha / 2
                )
            }
        }
    }

    private fun drawThinPixelEllipse(
        buffer: PixelBuffer,
        cx: Int,
        cy: Int,
        rx: Int,
        ry: Int,
        rgb: Int,
        alpha: Int
    ) {
        if (rx <= 0 || ry <= 0 || alpha <= 4) return
        val steps = ((rx + ry) * 4).coerceAtLeast(24)
        var prevX = Int.MIN_VALUE
        var prevY = Int.MIN_VALUE
        for (i in 0 until steps) {
            val theta = (i.toDouble() / steps) * (2.0 * Math.PI)
            val px = cx + (cos(theta) * rx).roundToInt()
            val py = cy + (sin(theta) * ry).roundToInt()
            if (px != prevX || py != prevY) {
                buffer.blendPixel(px, py, rgb, alpha)
                prevX = px
                prevY = py
            }
        }
    }

    private fun drawDriftingSakuraPetals(buffer: PixelBuffer, surfaceY: Int, timeSec: Float) {
        val w = buffer.width
        for (i in 0..5) {
            val px = (((timeSec * (5.2f + i * 0.85f) + i * 29f) % (w + 12f)) - 6f).roundToInt()
            val py = surfaceY + 2 + (i % 3) * 3 + (sin(timeSec * 1.3f + i) * 1.4f).roundToInt()
            buffer.setPixel(px, py, LOTUS_LIGHT)
            buffer.setPixel(px + 1, py, LOTUS_MID)
            buffer.blendPixel(px + 1, py + 1, LOTUS_SHADOW, 130)
        }
    }
}
