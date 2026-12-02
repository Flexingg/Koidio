package com.koidio.app.ui.pond

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import com.koidio.app.model.FishSnapshot
import com.koidio.app.model.FishVitalState
import com.koidio.app.model.KoiMaturityStage
import com.koidio.app.model.KoiPattern
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Pure Canvas renderer for an animated koi fish supporting all 4 vital states
 * (Sleeping at bottom, Swimming, Thriving with radiant glow, and Dead upside-down
 * with red X eyes floating at the top), plus custom colors, patterns, and maturity stages.
 */
object KoiFishRenderer {

    fun DrawScope.drawKoiFish(
        snapshot: FishSnapshot,
        center: Offset,
        facingRight: Boolean,
        tiltDegrees: Float,
        timeSec: Float,
        phaseOffset: Float
    ) {
        val config = snapshot.config
        val state = snapshot.vitalState
        val stage = snapshot.streakStats.maturityStage

        val baseSize = 44f * stage.sizeMultiplier
        val primaryRaw = Color(config.primaryColorArgb)
        val accentRaw = Color(config.accentColorArgb)

        // Adjust saturation/brightness by vital state
        val primaryColor = when (state) {
            FishVitalState.DEAD -> lerp(primaryRaw, Color(0xFF90A4AE), 0.55f)
            FishVitalState.SLEEPING -> lerp(primaryRaw, Color(0xFF102A33), 0.25f)
            FishVitalState.THRIVING -> lerp(primaryRaw, Color.White, 0.12f)
            FishVitalState.SWIMMING -> primaryRaw
        }
        val accentColor = when (state) {
            FishVitalState.DEAD -> lerp(accentRaw, Color(0xFFB0BEC5), 0.55f)
            FishVitalState.SLEEPING -> lerp(accentRaw, Color(0xFF37474F), 0.25f)
            else -> accentRaw
        }

        val wagSpeed = when (state) {
            FishVitalState.THRIVING -> 6.8f
            FishVitalState.SWIMMING -> 4.6f
            FishVitalState.SLEEPING -> 1.1f
            FishVitalState.DEAD -> 0.5f
        }
        val wagAmp = when (state) {
            FishVitalState.THRIVING -> 0.22f
            FishVitalState.SWIMMING -> 0.16f
            FishVitalState.SLEEPING -> 0.04f
            FishVitalState.DEAD -> 0.02f
        }
        val wag = sin(timeSec * wagSpeed + phaseOffset) * wagAmp

        // 1. Thriving bioluminescent glow aura & trailing sparkles
        if (state == FishVitalState.THRIVING) {
            val pulse = 0.85f + 0.15f * sin(timeSec * 3.5f + phaseOffset)
            val glowRadius = baseSize * 1.85f * pulse
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryRaw.copy(alpha = 0.45f),
                        Color(0xFFFFF59D).copy(alpha = 0.22f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = glowRadius
                ),
                radius = glowRadius,
                center = center
            )

            // Sparkle trail behind the fish
            val dir = if (facingRight) -1f else 1f
            for (i in 1..4) {
                val drift = ((timeSec * 24f + i * 17f + phaseOffset * 10f) % 52f)
                val sx = center.x + dir * (baseSize * 0.7f + drift)
                val sy = center.y + sin(timeSec * 4f + i * 1.7f + phaseOffset) * (baseSize * 0.28f)
                val alpha = (1f - drift / 52f).coerceIn(0f, 1f) * 0.85f
                drawCircle(
                    color = Color(0xFFFFF59D).copy(alpha = alpha),
                    radius = (3.5f - i * 0.45f).coerceAtLeast(1.4f),
                    center = Offset(sx, sy)
                )
            }
        }

        // 2. Dead surface ripples around floating belly-up fish
        if (state == FishVitalState.DEAD) {
            val rippleProgress = (timeSec * 0.45f + phaseOffset) % 1f
            drawOval(
                color = Color.White.copy(alpha = (1f - rippleProgress) * 0.28f),
                topLeft = Offset(
                    center.x - baseSize * (0.9f + rippleProgress * 0.7f),
                    center.y - baseSize * (0.35f + rippleProgress * 0.25f)
                ),
                size = Size(
                    baseSize * 2f * (0.9f + rippleProgress * 0.7f),
                    baseSize * 2f * (0.35f + rippleProgress * 0.25f)
                ),
                style = Stroke(width = 1.6f)
            )
        }

        // 3. Soft underwater shadow beneath the koi
        val shadowOffsetY = when (state) {
            FishVitalState.SLEEPING -> baseSize * 0.30f
            FishVitalState.DEAD -> baseSize * 0.55f
            else -> baseSize * 0.48f
        }
        drawOval(
            color = Color.Black.copy(alpha = if (state == FishVitalState.DEAD) 0.14f else 0.24f),
            topLeft = Offset(center.x - baseSize * 0.85f, center.y + shadowOffsetY - baseSize * 0.22f),
            size = Size(baseSize * 1.7f, baseSize * 0.44f)
        )

        // 4. Transform & draw the Koi body (head points +X in local space)
        val scaleX = if (facingRight) 1f else -1f
        // Dead fish flop upside down!
        val scaleY = if (state == FishVitalState.DEAD) -1f else 1f
        val effectiveTilt = if (state == FishVitalState.DEAD) {
            sin(timeSec * 1.2f + phaseOffset) * 5f
        } else {
            tiltDegrees
        }

        withTransform({
            translate(left = center.x, top = center.y)
            rotate(degrees = effectiveTilt, pivot = Offset.Zero)
            scale(scaleX = scaleX, scaleY = scaleY, pivot = Offset.Zero)
        }) {
            val bodyLen = baseSize * 1.35f
            val bodyHalfH = baseSize * 0.36f
            val isLongFin = config.pattern == KoiPattern.BUTTERFLY ||
                stage == KoiMaturityStage.ELDER_KOI ||
                stage == KoiMaturityStage.DRAGON_KOI

            val finMult = if (isLongFin) 1.45f else 1.0f
            val tailTipY = wag * baseSize * 1.15f

            // Flowing forked tail fin
            val tailPath = Path().apply {
                moveTo(-bodyLen * 0.52f, 0f)
                cubicTo(
                    -bodyLen * 0.78f, -bodyHalfH * 0.55f * finMult + tailTipY * 0.4f,
                    -bodyLen * 1.02f * finMult, -bodyHalfH * 1.15f * finMult + tailTipY,
                    -bodyLen * 1.08f * finMult, -bodyHalfH * 0.92f * finMult + tailTipY
                )
                quadraticTo(
                    -bodyLen * 0.85f * finMult, tailTipY * 0.7f,
                    -bodyLen * 1.08f * finMult, bodyHalfH * 0.92f * finMult + tailTipY
                )
                cubicTo(
                    -bodyLen * 1.02f * finMult, bodyHalfH * 1.15f * finMult + tailTipY,
                    -bodyLen * 0.78f, bodyHalfH * 0.55f * finMult + tailTipY * 0.4f,
                    -bodyLen * 0.52f, 0f
                )
                close()
            }
            drawPath(
                path = tailPath,
                color = accentColor.copy(alpha = 0.78f)
            )
            drawPath(
                path = tailPath,
                color = primaryColor.copy(alpha = 0.35f),
                style = Stroke(width = 1.4f)
            )

            // Pectoral fins (top & bottom)
            val finSweep = sin(timeSec * wagSpeed * 0.9f + phaseOffset) * baseSize * 0.10f
            val topFin = Path().apply {
                moveTo(bodyLen * 0.14f, -bodyHalfH * 0.65f)
                quadraticTo(
                    bodyLen * 0.02f, -bodyHalfH * 1.65f * finMult + finSweep,
                    -bodyLen * 0.24f * finMult, -bodyHalfH * 1.25f * finMult + finSweep
                )
                quadraticTo(
                    -bodyLen * 0.05f, -bodyHalfH * 0.80f,
                    bodyLen * 0.14f, -bodyHalfH * 0.65f
                )
                close()
            }
            val bottomFin = Path().apply {
                moveTo(bodyLen * 0.14f, bodyHalfH * 0.65f)
                quadraticTo(
                    bodyLen * 0.02f, bodyHalfH * 1.65f * finMult - finSweep,
                    -bodyLen * 0.24f * finMult, bodyHalfH * 1.25f * finMult - finSweep
                )
                quadraticTo(
                    -bodyLen * 0.05f, bodyHalfH * 0.80f,
                    bodyLen * 0.14f, bodyHalfH * 0.65f
                )
                close()
            }
            drawPath(topFin, color = accentColor.copy(alpha = 0.72f))
            drawPath(bottomFin, color = accentColor.copy(alpha = 0.72f))

            // Main koi torpedo body
            val bodyPath = Path().apply {
                moveTo(bodyLen * 0.62f, 0f) // nose
                cubicTo(
                    bodyLen * 0.56f, -bodyHalfH * 1.10f,
                    bodyLen * 0.05f, -bodyHalfH * 1.15f,
                    -bodyLen * 0.58f, -bodyHalfH * 0.22f + tailTipY * 0.2f
                )
                lineTo(-bodyLen * 0.58f, bodyHalfH * 0.22f + tailTipY * 0.2f)
                cubicTo(
                    bodyLen * 0.05f, bodyHalfH * 1.15f,
                    bodyLen * 0.56f, bodyHalfH * 1.10f,
                    bodyLen * 0.62f, 0f
                )
                close()
            }

            val bodyBrush = if (config.pattern == KoiPattern.METALLIC || stage == KoiMaturityStage.DRAGON_KOI) {
                Brush.linearGradient(
                    colors = listOf(
                        lerp(primaryColor, Color.White, 0.35f),
                        primaryColor,
                        lerp(primaryColor, Color(0xFFFFD54F), 0.25f)
                    ),
                    start = Offset(bodyLen * 0.5f, -bodyHalfH),
                    end = Offset(-bodyLen * 0.5f, bodyHalfH)
                )
            } else {
                Brush.verticalGradient(
                    colors = listOf(
                        lerp(primaryColor, Color.White, 0.18f),
                        primaryColor,
                        lerp(primaryColor, Color.Black, 0.18f)
                    ),
                    startY = -bodyHalfH,
                    endY = bodyHalfH
                )
            }
            drawPath(path = bodyPath, brush = bodyBrush)

            // Pattern markings
            when (config.pattern) {
                KoiPattern.KOHAKU -> {
                    drawOval(
                        color = accentColor.copy(alpha = 0.90f),
                        topLeft = Offset(-bodyLen * 0.05f, -bodyHalfH * 0.72f),
                        size = Size(bodyLen * 0.34f, bodyHalfH * 1.15f)
                    )
                    drawOval(
                        color = accentColor.copy(alpha = 0.85f),
                        topLeft = Offset(-bodyLen * 0.42f, -bodyHalfH * 0.45f),
                        size = Size(bodyLen * 0.24f, bodyHalfH * 0.80f)
                    )
                }
                KoiPattern.CALICO -> {
                    drawOval(
                        color = accentColor.copy(alpha = 0.88f),
                        topLeft = Offset(bodyLen * 0.04f, -bodyHalfH * 0.75f),
                        size = Size(bodyLen * 0.28f, bodyHalfH * 1.25f)
                    )
                    drawCircle(
                        color = Color(0xFF1F2428).copy(alpha = 0.82f),
                        radius = bodyHalfH * 0.34f,
                        center = Offset(-bodyLen * 0.18f, -bodyHalfH * 0.25f)
                    )
                    drawCircle(
                        color = Color(0xFF1F2428).copy(alpha = 0.75f),
                        radius = bodyHalfH * 0.24f,
                        center = Offset(-bodyLen * 0.38f, bodyHalfH * 0.15f)
                    )
                }
                KoiPattern.TANCHO -> {
                    // White-ish dorsal highlight + iconic crown circle on head
                    drawOval(
                        color = accentColor.copy(alpha = 0.65f),
                        topLeft = Offset(-bodyLen * 0.35f, -bodyHalfH * 0.55f),
                        size = Size(bodyLen * 0.62f, bodyHalfH * 1.10f)
                    )
                    drawCircle(
                        color = Color(0xFFE53935),
                        radius = bodyHalfH * 0.34f,
                        center = Offset(bodyLen * 0.28f, 0f)
                    )
                }
                KoiPattern.METALLIC -> {
                    drawLine(
                        color = Color.White.copy(alpha = 0.42f),
                        start = Offset(bodyLen * 0.38f, -bodyHalfH * 0.28f),
                        end = Offset(-bodyLen * 0.36f, -bodyHalfH * 0.12f),
                        strokeWidth = 3.2f,
                        cap = StrokeCap.Round
                    )
                }
                KoiPattern.BUTTERFLY, KoiPattern.SOLID -> {
                    // Subtle dorsal spine shimmer
                    drawLine(
                        color = accentColor.copy(alpha = 0.45f),
                        start = Offset(bodyLen * 0.28f, 0f),
                        end = Offset(-bodyLen * 0.42f, tailTipY * 0.15f),
                        strokeWidth = 2.6f,
                        cap = StrokeCap.Round
                    )
                }
            }

            // Celestial Dragon Koi golden rim & whiskers
            if (stage == KoiMaturityStage.DRAGON_KOI && state != FishVitalState.DEAD) {
                drawPath(
                    path = bodyPath,
                    color = Color(0xFFFFD54F).copy(alpha = 0.85f),
                    style = Stroke(width = 2.2f)
                )
                // Flowing barbels / whiskers
                val whiskerWave = sin(timeSec * 5f + phaseOffset) * 4f
                drawLine(
                    color = Color(0xFFFFD54F),
                    start = Offset(bodyLen * 0.58f, -bodyHalfH * 0.20f),
                    end = Offset(bodyLen * 0.78f, -bodyHalfH * 0.65f + whiskerWave),
                    strokeWidth = 2.0f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color(0xFFFFD54F),
                    start = Offset(bodyLen * 0.58f, bodyHalfH * 0.20f),
                    end = Offset(bodyLen * 0.78f, bodyHalfH * 0.65f - whiskerWave),
                    strokeWidth = 2.0f,
                    cap = StrokeCap.Round
                )
            }

            // Eyes (state-specific!)
            val eyeCenter = Offset(bodyLen * 0.38f, -bodyHalfH * 0.34f)
            val eyeRadius = (baseSize * 0.085f).coerceAtLeast(3.2f)

            when (state) {
                FishVitalState.DEAD -> {
                    // Pale eye socket + bold RED X!
                    drawCircle(
                        color = Color(0xFFECEFF1),
                        radius = eyeRadius * 1.25f,
                        center = eyeCenter
                    )
                    val xHalf = eyeRadius * 1.15f
                    val redX = Color(0xFFFF1744)
                    drawLine(
                        color = redX,
                        start = Offset(eyeCenter.x - xHalf, eyeCenter.y - xHalf),
                        end = Offset(eyeCenter.x + xHalf, eyeCenter.y + xHalf),
                        strokeWidth = 3.0f,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = redX,
                        start = Offset(eyeCenter.x + xHalf, eyeCenter.y - xHalf),
                        end = Offset(eyeCenter.x - xHalf, eyeCenter.y + xHalf),
                        strokeWidth = 3.0f,
                        cap = StrokeCap.Round
                    )
                }
                FishVitalState.SLEEPING -> {
                    // Closed calm sleeping eye arc
                    drawArc(
                        color = Color(0xFF102027),
                        startAngle = 15f,
                        sweepAngle = 150f,
                        useCenter = false,
                        topLeft = Offset(eyeCenter.x - eyeRadius, eyeCenter.y - eyeRadius * 0.7f),
                        size = Size(eyeRadius * 2f, eyeRadius * 1.4f),
                        style = Stroke(width = 2.4f, cap = StrokeCap.Round)
                    )
                }
                FishVitalState.SWIMMING, FishVitalState.THRIVING -> {
                    drawCircle(
                        color = Color.White,
                        radius = eyeRadius * 1.1f,
                        center = eyeCenter
                    )
                    drawCircle(
                        color = Color(0xFF101820),
                        radius = eyeRadius * 0.68f,
                        center = Offset(eyeCenter.x + eyeRadius * 0.15f, eyeCenter.y)
                    )
                    drawCircle(
                        color = Color.White,
                        radius = eyeRadius * 0.25f,
                        center = Offset(eyeCenter.x + eyeRadius * 0.3f, eyeCenter.y - eyeRadius * 0.25f)
                    )
                }
            }
        }

        // 5. Sleeping rising bubbles (drawn upright in world space)
        if (state == FishVitalState.SLEEPING) {
            for (i in 0..2) {
                val cycle = (timeSec * 0.42f + i * 0.33f + phaseOffset) % 1f
                val bx = center.x + (if (facingRight) baseSize * 0.45f else -baseSize * 0.45f) +
                    sin(cycle * PI.toFloat() * 2f) * 6f
                val by = center.y - baseSize * 0.25f - cycle * 44f
                val alpha = (1f - cycle) * 0.70f
                val r = 2.5f + cycle * 3.8f
                drawCircle(
                    color = Color(0xFFB2EBF2).copy(alpha = alpha),
                    radius = r,
                    center = Offset(bx, by),
                    style = Stroke(width = 1.4f)
                )
            }
        }
    }
}
