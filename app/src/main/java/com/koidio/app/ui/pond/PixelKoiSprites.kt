package com.koidio.app.ui.pond

import com.koidio.app.model.FishSnapshot
import com.koidio.app.model.FishVitalState
import com.koidio.app.model.KoiMaturityStage
import com.koidio.app.model.KoiPattern
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Hand-crafted, graceful 16-bit pixel-art Koi sprites locked to the pond's unified pixel grid.
 * Features elongated Japanese koi proportions (28x13), 4-frame fluid tail undulation,
 * 6 traditional koi patterns, growth stages (Fry -> Celestial Dragon Koi),
 * crisp shadowed sleeping 'Z's, luminous thriving golden halos & stars, and unmistakable
 * belly-up dead fish with bold red pixel 'X' eyes.
 */
object PixelKoiSprites {

    // 28x13 Graceful Japanese Koi Sprite (Facing RIGHT +X)
    // Legend:
    // . = transparent
    // O = deep outline (gold on Celestial Dragon Koi)
    // H = sunlit dorsal highlight
    // P = primary koi body
    // S = lower body shading
    // B = soft pale belly underside
    // D = sweeping dorsal fin
    // F = flowing forked tail & pectoral fin
    // W = eye white
    // K = eye pupil
    // M = mouth / barbel base (col 26, row 6)
    private val KOI_FRAME_0 = arrayOf(
        ".............OOOOOO.........",
        "..OO........ODDDDDDO........",
        ".OFFO.....OOHHHHHHHHOO......",
        ".OFFFO..OOHHHPPPPPPPHHO.....",
        "..OFFFOOOPPPPPPPPPPPPWHO....",
        "...OFFOOPPPPPPPPPPPPPWKO....",
        "..OFFFOOOPPPPPPPPPPPPPPPOM..",
        ".OFFFO..OOSSSSSSPPPPPPPPO...",
        ".OFFO.....OOOBBBBBBBSSOO....",
        "..OO..........OFOOOOO.......",
        ".............OFFO...........",
        "............OFFO............",
        ".............OO............."
    )

    private val KOI_FRAME_1 = arrayOf(
        ".............OOOOOO.........",
        "...........ODDDDDDO.........",
        ".OO.......OOHHHHHHHHOO......",
        "OFFO....OOHHHPPPPPPPHHO.....",
        "OFFFO..OOPPPPPPPPPPPPWHO....",
        ".OFFFOOOPPPPPPPPPPPPPWKO....",
        "..OFFFOOOPPPPPPPPPPPPPPPOM..",
        "..OFFO..OOSSSSSSPPPPPPPPO...",
        "...OO.....OOOBBBBBBBSSOO....",
        "..............OFOOOOO.......",
        ".............OFFO...........",
        ".............OFFO...........",
        "..............OO............"
    )

    private val KOI_FRAME_2 = arrayOf(
        ".............OOOOOO.........",
        "...........ODDDDDDO.........",
        "..........OOHHHHHHHHOO......",
        "..OO....OOHHHPPPPPPPHHO.....",
        ".OFFO..OOPPPPPPPPPPPPWHO....",
        ".OFFFOOOPPPPPPPPPPPPPWKO....",
        "OFFFO.OOOPPPPPPPPPPPPPPPOM..",
        "OFFO....OOSSSSSSPPPPPPPPO...",
        ".OO.......OOOBBBBBBBSSOO....",
        ".............OFOOOOOO.......",
        "............OFFO............",
        "...........OFFO.............",
        "............OO.............."
    )

    private val KOI_FRAME_3 = arrayOf(
        ".............OOOOOO.........",
        "............ODDDDDDO........",
        "..OO......OOHHHHHHHHOO......",
        ".OFFO...OOHHHPPPPPPPHHO.....",
        ".OFFFO.OOPPPPPPPPPPPPWHO....",
        "..OFFFOOPPPPPPPPPPPPPWKO....",
        ".OFFFO.OOPPPPPPPPPPPPPPPOM..",
        ".OFFO...OOSSSSSSPPPPPPPPO...",
        "..OO......OOOBBBBBBBSSOO....",
        "..............OFOOOOO.......",
        "..............OFFO..........",
        "..............OFFO..........",
        "...............OO..........."
    )

    private val KOI_FRAMES = arrayOf(KOI_FRAME_0, KOI_FRAME_1, KOI_FRAME_2, KOI_FRAME_3)

    // 18x9 Cute Baby Koi Fry Sprite (0..2 day streak)
    private val FRY_FRAME_0 = arrayOf(
        ".......OOOOO......",
        ".OO...OHHHHHO.....",
        "OFFO.OPPPPPWHO....",
        ".OFFOOPPPPPWKO....",
        "OFFO.OPPPPPPPOM...",
        ".OO...OSSSSSSO....",
        ".......OOBBBO.....",
        "........OOOO......",
        ".................."
    )

    private val FRY_FRAME_1 = arrayOf(
        ".......OOOOO......",
        "......OHHHHHO.....",
        ".OO..OPPPPPWHO....",
        "OFFOOPPPPPPWKO....",
        ".OFFOOPPPPPPPOM...",
        "..OO..OSSSSSSO....",
        ".......OOBBBO.....",
        "........OOOO......",
        ".................."
    )

    // Unmistakable 4x5 pixel 'Z'
    private val PIXEL_Z = arrayOf(
        "1111",
        "..1.",
        ".1..",
        "1...",
        "1111"
    )

    fun drawKoi(
        buffer: PixelBuffer,
        snapshot: FishSnapshot,
        cx: Int,
        cy: Int,
        facingRight: Boolean,
        timeSec: Float,
        phaseOffset: Float
    ) {
        val config = snapshot.config
        val state = snapshot.vitalState
        val stage = snapshot.streakStats.maturityStage

        val primaryRaw = config.primaryColorArgb.toInt()
        val accentRaw = config.accentColorArgb.toInt()

        val primary = when (state) {
            FishVitalState.DEAD -> PixelBuffer.lerpColor(primaryRaw, 0xFF94A7AE.toInt(), 0.64f)
            FishVitalState.SLEEPING -> PixelBuffer.lerpColor(primaryRaw, 0xFF0E2C38.toInt(), 0.18f)
            FishVitalState.THRIVING -> PixelBuffer.lerpColor(primaryRaw, 0xFFFFFCE8.toInt(), 0.12f)
            FishVitalState.SWIMMING -> primaryRaw
        }
        val accent = when (state) {
            FishVitalState.DEAD -> PixelBuffer.lerpColor(accentRaw, 0xFFB8C7CC.toInt(), 0.58f)
            FishVitalState.SLEEPING -> PixelBuffer.lerpColor(accentRaw, 0xFF334C56.toInt(), 0.18f)
            else -> accentRaw
        }
        val highlight = PixelBuffer.lerpColor(primary, 0xFFFFFAE6.toInt(), 0.36f)
        val shadow = PixelBuffer.lerpColor(primary, 0xFF0A2433.toInt(), 0.32f)
        val belly = when (state) {
            FishVitalState.DEAD -> 0xFFDCE5E8.toInt()
            else -> PixelBuffer.lerpColor(accent, 0xFFFFFAF2.toInt(), 0.60f)
        }
        val finColor = PixelBuffer.lerpColor(accent, primary, 0.32f)
        val dorsalColor = PixelBuffer.lerpColor(primary, accent, 0.44f)
        val outline = if (stage == KoiMaturityStage.DRAGON_KOI && state != FishVitalState.DEAD) {
            0xFFFFD859.toInt()
        } else {
            0xFF081A22.toInt()
        }

        val isFry = stage == KoiMaturityStage.FRY
        val isLongFin = config.pattern == KoiPattern.BUTTERFLY ||
            stage == KoiMaturityStage.ELDER_KOI ||
            stage == KoiMaturityStage.DRAGON_KOI

        val fps = when (state) {
            FishVitalState.THRIVING -> 7.5f
            FishVitalState.SWIMMING -> 5.2f
            FishVitalState.SLEEPING -> 1.2f
            FishVitalState.DEAD -> 0f
        }

        val sprite = if (isFry) {
            val idx = if (fps == 0f) 0 else ((timeSec * fps + phaseOffset * 4f).toInt() and 1)
            if (idx == 0) FRY_FRAME_0 else FRY_FRAME_1
        } else {
            val idx = if (fps == 0f) 0 else (((timeSec * fps + phaseOffset * 4f).toInt() % 4 + 4) % 4)
            KOI_FRAMES[idx]
        }

        val rows = sprite.size
        val cols = sprite[0].length
        val halfW = cols / 2
        val halfH = rows / 2

        // 1. Thriving luminous golden halo + twinkling pixel diamond stars
        if (state == FishVitalState.THRIVING) {
            val pulse = 0.5f + 0.5f * sin(timeSec * 3.8f + phaseOffset)
            val auraAlpha = (44 + pulse * 36).roundToInt()
            val rx = halfW + 6
            val ry = halfH + 5
            for (dy in -ry..ry) {
                for (dx in -rx..rx) {
                    val norm = (dx * dx).toFloat() / (rx * rx) + (dy * dy).toFloat() / (ry * ry)
                    if (norm <= 1.0f) {
                        val falloff = (1f - norm) * (1f - norm)
                        val a = (auraAlpha * falloff).roundToInt()
                        if (a > 5) {
                            val glowCol = if (norm < 0.52f) 0xFFFFF4A8.toInt() else primaryRaw
                            buffer.blendPixel(cx + dx, cy + dy, glowCol, a)
                        }
                    }
                }
            }

            // Twinkling trailing golden/aqua pixel stars
            val dir = if (facingRight) -1 else 1
            for (i in 0..3) {
                val p = ((timeSec * 0.78f + i * 0.25f + phaseOffset) % 1f)
                val sx = cx + dir * (halfW + (p * 15f).roundToInt())
                val sy = cy + (sin(timeSec * 4.5f + i * 2.1f + phaseOffset) * 4.2f).roundToInt()
                val alpha = ((1f - p) * 245f).roundToInt().coerceIn(0, 245)
                val starCol = if (i % 2 == 0) 0xFFFFF6B3.toInt() else 0xFFB0FAF2.toInt()
                buffer.blendPixel(sx, sy, 0xFFFFFFFF.toInt(), alpha)
                if (p < 0.65f) {
                    val armA = (alpha * 0.80f).roundToInt()
                    buffer.blendPixel(sx - 1, sy, starCol, armA)
                    buffer.blendPixel(sx + 1, sy, starCol, armA)
                    buffer.blendPixel(sx, sy - 1, starCol, armA)
                    buffer.blendPixel(sx, sy + 1, starCol, armA)
                }
            }
        }

        // 2. Soft underwater pixel shadow directly beneath koi
        val shadowOffsetY = when (state) {
            FishVitalState.SLEEPING -> halfH + 1
            FishVitalState.DEAD -> halfH + 6
            else -> halfH + 7
        }
        val shadowAlpha = if (state == FishVitalState.DEAD) 24 else 42
        val shRx = (halfW * 0.70f).roundToInt().coerceAtLeast(5)
        for (dy in -1..1) {
            for (dx in -shRx..shRx) {
                val d = (dx * dx).toFloat() / (shRx * shRx) + (dy * dy).toFloat() / 2.4f
                if (d <= 1f) {
                    buffer.blendPixel(cx + dx, cy + shadowOffsetY + dy, 0xFF041218.toInt(), shadowAlpha)
                }
            }
        }

        // 3. Draw main koi sprite pixels (flipped vertically when DEAD!)
        val flipX = !facingRight
        val flipY = (state == FishVitalState.DEAD)

        fun plotLocal(lx: Int, ly: Int, argb: Int) {
            val px = if (flipX) cx + (halfW - lx) else cx + (lx - halfW)
            val py = if (flipY) cy + (halfH - ly) else cy + (ly - halfH)
            buffer.setPixel(px, py, argb)
        }

        // Extra Butterfly / Elder / Dragon flowing veil tail & pectoral ribbons
        if (isLongFin && !isFry) {
            val wave = ((timeSec * 6f + phaseOffset).toInt() and 1)
            val finTip = PixelBuffer.withAlpha(finColor, 210)
            plotLocal(-1, 2 + wave, finTip)
            plotLocal(-2, 1 + wave, finTip)
            plotLocal(-1, 8 - wave, finTip)
            plotLocal(-2, 9 - wave, finTip)
            plotLocal(12, 12, finTip)
            plotLocal(11, 12, finTip)
        }

        for (r in 0 until rows) {
            val rowStr = sprite[r]
            for (c in 0 until cols) {
                val ch = rowStr[c]
                if (ch == '.') continue
                val col = when (ch) {
                    'O' -> outline
                    'D' -> dorsalColor
                    'F' -> finColor
                    'B' -> belly
                    'M' -> if (stage == KoiMaturityStage.DRAGON_KOI && state != FishVitalState.DEAD) {
                        0xFFFFD859.toInt()
                    } else {
                        outline
                    }
                    'W' -> 0xFFFFFFFF.toInt()
                    'K' -> 0xFF09141C.toInt()
                    'P', 'H', 'S' -> resolvePatternColor(
                        pattern = config.pattern,
                        row = r,
                        col = c,
                        isFry = isFry,
                        baseChar = ch,
                        primary = primary,
                        highlight = highlight,
                        shadow = shadow,
                        accent = accent,
                        isDead = state == FishVitalState.DEAD
                    )
                    else -> primary
                }
                plotLocal(c, r, col)
            }
        }

        // Anchored Dragon Koi flowing golden barbels/whiskers (directly attached to mouth pixel at col 25, row 6!)
        if (stage == KoiMaturityStage.DRAGON_KOI && state != FishVitalState.DEAD && !isFry) {
            val gold = 0xFFFFD859.toInt()
            val goldHi = 0xFFFFF59D.toInt()
            val wBob = ((timeSec * 4.5f + phaseOffset).toInt() and 1)
            plotLocal(26, 5, gold)
            plotLocal(27, 4 + wBob, goldHi)
            plotLocal(26, 7, gold)
            plotLocal(27, 8 - wBob, goldHi)
        }

        // 4. State-specific eye overlays
        val eyeCol = if (isFry) 12 else 21
        val eyeRow = if (isFry) 2 else 4
        when (state) {
            FishVitalState.SLEEPING -> {
                // Peaceful horizontal closed sleeping eyelid
                plotLocal(eyeCol, eyeRow, primary)
                plotLocal(eyeCol + 1, eyeRow, primary)
                plotLocal(eyeCol, eyeRow + 1, 0xFF081A22.toInt())
                plotLocal(eyeCol + 1, eyeRow + 1, 0xFF081A22.toInt())
            }
            FishVitalState.DEAD -> {
                // Crisp white eye backing + unmistakable 3x3 BRIGHT RED PIXEL 'X'
                val redX = 0xFFFF1744.toInt()
                val bg = 0xFFF5F8FA.toInt()
                for (dy in -1..1) {
                    for (dx in -1..1) {
                        plotLocal(eyeCol + dx, eyeRow + dy, bg)
                    }
                }
                plotLocal(eyeCol - 1, eyeRow - 1, redX)
                plotLocal(eyeCol + 1, eyeRow - 1, redX)
                plotLocal(eyeCol, eyeRow, redX)
                plotLocal(eyeCol - 1, eyeRow + 1, redX)
                plotLocal(eyeCol + 1, eyeRow + 1, redX)
            }
            else -> Unit
        }

        // 5. Crisp shadowed rising pixel 'Z's for sleeping fish (always upright!)
        if (state == FishVitalState.SLEEPING) {
            val dir = if (facingRight) 1 else -1
            for (i in 0..1) {
                val cycle = (timeSec * 0.38f + i * 0.5f + phaseOffset) % 1f
                val zx = cx + dir * (halfW - 4) + (sin(cycle * 6.28f) * 2.2f).roundToInt()
                val zy = cy - halfH - 4 - (cycle * 14f).roundToInt()
                val alpha = ((1f - cycle * 0.85f) * 245f).roundToInt().coerceIn(0, 245)
                val shadowA = (alpha * 0.7f).roundToInt()
                for (zr in PIXEL_Z.indices) {
                    for (zc in PIXEL_Z[zr].indices) {
                        if (PIXEL_Z[zr][zc] == '1') {
                            buffer.blendPixel(zx + zc + 1, zy + zr + 1, 0xFF06161E.toInt(), shadowA)
                            buffer.blendPixel(zx + zc, zy + zr, 0xFFD9FCFF.toInt(), alpha)
                        }
                    }
                }
            }
        }
    }

    private fun resolvePatternColor(
        pattern: KoiPattern,
        row: Int,
        col: Int,
        isFry: Boolean,
        baseChar: Char,
        primary: Int,
        highlight: Int,
        shadow: Int,
        accent: Int,
        isDead: Boolean
    ): Int {
        val base = when (baseChar) {
            'H' -> highlight
            'S' -> shadow
            else -> primary
        }
        val cNorm = if (isFry) (col * 28) / 18 else col
        val rNorm = if (isFry) (row * 13) / 9 else row

        return when (pattern) {
            KoiPattern.SOLID -> base
            KoiPattern.KOHAKU -> {
                val spot1 = (cNorm in 13..17 && rNorm in 2..5)
                val spot2 = (cNorm in 8..10 && rNorm in 4..6)
                if (spot1 || spot2) accent else base
            }
            KoiPattern.CALICO -> {
                val sumi = if (isDead) 0xFF475A63.toInt() else 0xFF171E24.toInt()
                when {
                    cNorm in 14..18 && rNorm in 2..5 -> accent
                    cNorm in 10..12 && rNorm in 3..5 -> sumi
                    cNorm in 18..19 && rNorm in 6..7 -> sumi
                    cNorm in 8..9 && rNorm == 5 -> accent
                    else -> base
                }
            }
            KoiPattern.TANCHO -> {
                val crown = if (isDead) 0xFFAE5E62.toInt() else 0xFFE53935.toInt()
                when {
                    cNorm in 18..20 && rNorm in 2..4 -> crown
                    cNorm in 8..21 && rNorm in 2..6 -> accent
                    else -> base
                }
            }
            KoiPattern.METALLIC -> {
                if (rNorm == 4 && cNorm in 9..19) 0xFFFFFFFF.toInt()
                else if (rNorm == 3 && cNorm in 10..18) highlight
                else base
            }
            KoiPattern.BUTTERFLY -> {
                if (cNorm in 10..14 && rNorm == 4) accent else base
            }
        }
    }
}
