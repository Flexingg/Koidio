package com.koidio.app.ui.pond

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import com.koidio.app.model.FishSnapshot
import com.koidio.app.model.FishVitalState
import com.koidio.app.model.KoiMaturityStage
import com.koidio.app.model.KoiPattern
import kotlin.math.floor
import kotlin.math.sin

/**
 * Crisp 16-bit style pixel-art Koi renderer.
 * Draws integer-grid pixel sprites with 2-frame tail/fin animation, pattern markings,
 * maturity-stage details, sleeping pixel Zzz bubbles, thriving pixel sparkles, and
 * upside-down dead fish with bold red pixel X eyes.
 */
object KoiFishRenderer {

    // 18x10 pixel koi sprite — Frame 0 (tail up)
    // Facing RIGHT (+X). Codes:
    // . = empty, O = outline, P = primary, H = highlight, S = shadow,
    // A = accent spot, F = fin, W = eye white, K = eye pupil
    private val SPRITE_FRAME_0 = arrayOf(
        "....OO............",
        "...OFO....OOOOO...",
        "..OFFO..OOHHHHHO..",
        "..OFFOOOPPHHPPHOO.",
        ".OFFFFOPPPPPPWWKOO",
        "..OFFOOPPPPPPPPKOO",
        "...OO..OPPPPPPPO..",
        "........OOSSSSO...",
        ".........OFOOO....",
        ".........OO......."
    )

    // 18x10 pixel koi sprite — Frame 1 (tail down)
    private val SPRITE_FRAME_1 = arrayOf(
        "..........OOOOO...",
        "........OOHHHHHO..",
        "...OO..OPPHHPPHOO.",
        "..OFFOOPPPPPPWWKOO",
        ".OFFFFOPPPPPPPPKOO",
        "..OFFOOOPPPPPPPO..",
        "..OFFO..OOSSSSO...",
        "...OFO...OFFOO....",
        "....OO....OO......",
        ".................."
    )

    // 5x5 pixel 'Z' for sleeping fish
    private val PIXEL_Z = arrayOf(
        "1111",
        "..1.",
        ".1..",
        "1111"
    )

    fun DrawScope.drawKoiFish(
        snapshot: FishSnapshot,
        center: Offset,
        facingRight: Boolean,
        timeSec: Float,
        phaseOffset: Float
    ) {
        val config = snapshot.config
        val state = snapshot.vitalState
        val stage = snapshot.streakStats.maturityStage

        // Crisp pixel block size scaled by maturity stage
        val px = floor(6.2f * stage.sizeMultiplier).coerceAtLeast(4f)
        val primaryRaw = Color(config.primaryColorArgb)
        val accentRaw = Color(config.accentColorArgb)

        val primary = when (state) {
            FishVitalState.DEAD -> lerp(primaryRaw, Color(0xFF90A4AE), 0.62f)
            FishVitalState.SLEEPING -> lerp(primaryRaw, Color(0xFF102A33), 0.28f)
            FishVitalState.THRIVING -> lerp(primaryRaw, Color.White, 0.10f)
            FishVitalState.SWIMMING -> primaryRaw
        }
        val accent = when (state) {
            FishVitalState.DEAD -> lerp(accentRaw, Color(0xFFB0BEC5), 0.60f)
            FishVitalState.SLEEPING -> lerp(accentRaw, Color(0xFF37474F), 0.25f)
            else -> accentRaw
        }
        val highlight = lerp(primary, Color.White, 0.30f)
        val shadow = lerp(primary, Color.Black, 0.28f)
        val outline = when (stage) {
            KoiMaturityStage.DRAGON_KOI -> if (state != FishVitalState.DEAD) Color(0xFFFFD54F) else Color(0xFF263238)
            else -> Color(0xFF0A1A22)
        }
        val finColor = lerp(accent, primary, 0.35f).copy(alpha = 0.90f)

        // Frame cadence depends on state
        val fps = when (state) {
            FishVitalState.THRIVING -> 6.0f
            FishVitalState.SWIMMING -> 3.8f
            FishVitalState.SLEEPING -> 0.9f
            FishVitalState.DEAD -> 0.0f
        }
        val frameIdx = if (fps == 0f) 0 else ((timeSec * fps + phaseOffset * 3f).toInt() % 2)
        val sprite = if (frameIdx == 0) SPRITE_FRAME_0 else SPRITE_FRAME_1

        val cols = sprite[0].length
        val rows = sprite.size
        val spriteW = cols * px
        val spriteH = rows * px

        // Snap center to pixel grid for crisp retro look
        val snappedX = floor(center.x / 2f) * 2f
        val snappedY = floor(center.y / 2f) * 2f

        // 1. Thriving stepped pixel glow & trailing pixel '+' sparkles
        if (state == FishVitalState.THRIVING) {
            val pulse = ((timeSec * 3.5f + phaseOffset).toInt() % 2 == 0)
            val glowPad = if (pulse) px * 2f else px * 1f
            drawRect(
                color = Color(0xFFFFF59D).copy(alpha = 0.18f),
                topLeft = Offset(snappedX - spriteW / 2f - glowPad, snappedY - spriteH / 2f - glowPad),
                size = Size(spriteW + glowPad * 2f, spriteH + glowPad * 2f)
            )
            drawRect(
                color = primaryRaw.copy(alpha = 0.22f),
                topLeft = Offset(snappedX - spriteW / 2f - px, snappedY - spriteH / 2f),
                size = Size(spriteW + px * 2f, spriteH)
            )

            // Trailing pixel '+' sparkles
            val dir = if (facingRight) -1f else 1f
            for (i in 0..3) {
                val progress = ((timeSec * 0.9f + i * 0.25f + phaseOffset) % 1f)
                val sx = snappedX + dir * (spriteW * 0.48f + progress * px * 9f)
                val sy = snappedY + sin(timeSec * 4f + i * 2f) * (px * 2.2f)
                val alpha = (1f - progress).coerceIn(0f, 1f) * 0.9f
                val sparkColor = if (i % 2 == 0) Color(0xFFFFF59D).copy(alpha = alpha) else Color(0xFF80DEEA).copy(alpha = alpha)
                val sp = (px * 0.65f).coerceAtLeast(3f)
                // Pixel '+' cross
                drawRect(sparkColor, Offset(sx, sy - sp), Size(sp, sp * 3f))
                drawRect(sparkColor, Offset(sx - sp, sy), Size(sp * 3f, sp))
            }
        }

        // 2. Dead blocky pixel surface ripples
        if (state == FishVitalState.DEAD) {
            val rip = ((timeSec * 0.8f + phaseOffset) % 1f)
            val expand = floor(rip * 4f) * px
            val ripAlpha = (1f - rip) * 0.35f
            val rx = snappedX - spriteW * 0.55f - expand
            val ry = snappedY - spriteH * 0.25f - expand * 0.4f
            val rw = spriteW * 1.1f + expand * 2f
            val rh = spriteH * 0.5f + expand * 0.8f
            val strokePx = px * 0.5f
            drawRect(Color.White.copy(alpha = ripAlpha), Offset(rx, ry), Size(rw, strokePx))
            drawRect(Color.White.copy(alpha = ripAlpha), Offset(rx, ry + rh), Size(rw, strokePx))
            drawRect(Color.White.copy(alpha = ripAlpha), Offset(rx, ry), Size(strokePx, rh))
            drawRect(Color.White.copy(alpha = ripAlpha), Offset(rx + rw, ry), Size(strokePx, rh + strokePx))
        }

        // 3. Blocky underwater shadow
        val shadowOffsetY = if (state == FishVitalState.SLEEPING) spriteH * 0.42f else spriteH * 0.62f
        drawRect(
            color = Color.Black.copy(alpha = if (state == FishVitalState.DEAD) 0.14f else 0.24f),
            topLeft = Offset(snappedX - spriteW * 0.36f, snappedY + shadowOffsetY),
            size = Size(spriteW * 0.72f, px * 2f)
        )

        // 4. Draw pixel sprite (flip X for direction, flip Y upside-down if DEAD!)
        val scaleX = if (facingRight) 1f else -1f
        val scaleY = if (state == FishVitalState.DEAD) -1f else 1f
        val isLongFin = config.pattern == KoiPattern.BUTTERFLY ||
            stage == KoiMaturityStage.ELDER_KOI ||
            stage == KoiMaturityStage.DRAGON_KOI

        withTransform({
            translate(left = snappedX, top = snappedY)
            scale(scaleX = scaleX, scaleY = scaleY, pivot = Offset.Zero)
        }) {
            val originX = -spriteW / 2f
            val originY = -spriteH / 2f

            // Extra butterfly / elder long pixel tail extension
            if (isLongFin) {
                val tailY = if (frameIdx == 0) originY + 2 * px else originY + 5 * px
                drawRect(finColor, Offset(originX - 2 * px, tailY), Size(2 * px, px))
                drawRect(finColor, Offset(originX - px, tailY + px), Size(px, px))
            }

            // Draw main pixel grid
            for (r in 0 until rows) {
                val rowStr = sprite[r]
                for (c in 0 until cols) {
                    val ch = rowStr[c]
                    if (ch == '.') continue

                    val cellColor = when (ch) {
                        'O' -> outline
                        'F' -> finColor
                        'P', 'H', 'S' -> resolvePatternColor(
                            pattern = config.pattern,
                            row = r,
                            col = c,
                            baseChar = ch,
                            primary = primary,
                            highlight = highlight,
                            shadow = shadow,
                            accent = accent,
                            isDead = state == FishVitalState.DEAD
                        )
                        'W', 'K' -> {
                            // Normal eye pixels (dead & sleeping are overdrawn right after)
                            if (ch == 'W') Color.White else Color(0xFF0A141A)
                        }
                        else -> primary
                    }

                    drawRect(
                        color = cellColor,
                        topLeft = Offset(originX + c * px, originY + r * px),
                        size = Size(px + 0.5f, px + 0.5f)
                    )
                }
            }

            // Dragon Koi golden pixel whiskers!
            if (stage == KoiMaturityStage.DRAGON_KOI && state != FishVitalState.DEAD) {
                val gold = Color(0xFFFFD54F)
                drawRect(gold, Offset(originX + cols * px, originY + 4 * px), Size(px, px))
                drawRect(gold, Offset(originX + (cols + 1) * px, originY + 3 * px), Size(px, px))
                drawRect(gold, Offset(originX + cols * px, originY + 6 * px), Size(px, px))
            }

            // State-specific eye overlays
            val eyeCol = 14
            val eyeRow = if (frameIdx == 0) 4 else 3
            when (state) {
                FishVitalState.SLEEPING -> {
                    // Replace eye pixels with calm horizontal closed-eye bar
                    drawRect(
                        color = primary,
                        topLeft = Offset(originX + eyeCol * px, originY + eyeRow * px),
                        size = Size(px * 2f, px * 2f)
                    )
                    drawRect(
                        color = Color(0xFF0A1A22),
                        topLeft = Offset(originX + eyeCol * px, originY + (eyeRow + 1) * px),
                        size = Size(px * 2f, px * 0.7f)
                    )
                }
                FishVitalState.DEAD -> {
                    // Pale eye backdrop + BOLD 3x3 BRIGHT RED PIXEL 'X'
                    val redX = Color(0xFFFF1744)
                    val ex = originX + (eyeCol - 1) * px
                    val ey = originY + (eyeRow - 1) * px
                    drawRect(Color(0xFFECEFF1), Offset(ex, ey), Size(px * 3f, px * 3f))
                    // 5 pixels forming a crisp X
                    drawRect(redX, Offset(ex, ey), Size(px, px))
                    drawRect(redX, Offset(ex + 2 * px, ey), Size(px, px))
                    drawRect(redX, Offset(ex + px, ey + px), Size(px, px))
                    drawRect(redX, Offset(ex, ey + 2 * px), Size(px, px))
                    drawRect(redX, Offset(ex + 2 * px, ey + 2 * px), Size(px, px))
                }
                else -> Unit
            }
        }

        // 5. Sleeping rising pixel 'Z' and square pixel bubbles (drawn upright)
        if (state == FishVitalState.SLEEPING) {
            val dir = if (facingRight) 1f else -1f
            for (i in 0..1) {
                val cycle = (timeSec * 0.45f + i * 0.5f + phaseOffset) % 1f
                val zx = snappedX + dir * (spriteW * 0.35f) + floor(sin(cycle * 6f) * 2f) * px
                val zy = snappedY - spriteH * 0.45f - floor(cycle * 9f) * px
                val alpha = (1f - cycle).coerceIn(0f, 1f) * 0.9f
                val zColor = Color(0xFFB2EBF2).copy(alpha = alpha)
                val zPx = (px * 0.55f).coerceAtLeast(3f)
                for (r in PIXEL_Z.indices) {
                    for (c in PIXEL_Z[r].indices) {
                        if (PIXEL_Z[r][c] == '1') {
                            drawRect(zColor, Offset(zx + c * zPx, zy + r * zPx), Size(zPx, zPx))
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
        baseChar: Char,
        primary: Color,
        highlight: Color,
        shadow: Color,
        accent: Color,
        isDead: Boolean
    ): Color {
        val base = when (baseChar) {
            'H' -> highlight
            'S' -> shadow
            else -> primary
        }
        return when (pattern) {
            KoiPattern.SOLID -> base
            KoiPattern.KOHAKU -> {
                // Classic crisp blocky koi spots
                if ((col in 9..11 && row in 2..4) || (col in 7..8 && row in 4..5)) accent else base
            }
            KoiPattern.CALICO -> {
                val sumi = if (isDead) Color(0xFF455A64) else Color(0xFF1A1F24)
                when {
                    col in 10..12 && row in 2..4 -> accent
                    col in 8..9 && row in 3..4 -> sumi
                    col in 12..13 && row == 6 -> sumi
                    else -> base
                }
            }
            KoiPattern.TANCHO -> {
                val crownRed = if (isDead) Color(0xFFAD5A5A) else Color(0xFFE53935)
                when {
                    col in 12..13 && row in 2..3 -> crownRed
                    col in 7..13 && row in 2..5 -> accent
                    else -> base
                }
            }
            KoiPattern.METALLIC -> {
                if (row == 3 && col in 8..13) Color.White.copy(alpha = 0.85f) else base
            }
            KoiPattern.BUTTERFLY -> {
                if (col in 8..10 && row == 4) accent else base
            }
        }
    }
}
