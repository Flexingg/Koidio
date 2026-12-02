package com.koidio.app.ui.theme

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

object ExpressiveSprings {
    fun <T> bouncySpatial() = spring<T>(
        dampingRatio = 0.50f,
        stiffness = 340f
    )

    fun <T> bouncyShape() = spring<T>(
        dampingRatio = 0.56f,
        stiffness = 380f
    )

    fun <T> gentleBouncy() = spring<T>(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessLow
    )
}

/**
 * Material 3 Expressive scalloped cookie / flower badge shape.
 */
class ExpressiveScallopShape(
    private val lobes: Int = 8,
    private val depthFraction: Float = 0.11f
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val path = Path()
        val cx = size.width / 2f
        val cy = size.height / 2f
        val maxR = min(cx, cy)
        val steps = lobes * 18

        for (i in 0..steps) {
            val theta = (i.toFloat() / steps.toFloat()) * (2.0 * PI)
            val wave = cos(lobes * theta).toFloat()
            val r = maxR * (1f - depthFraction + depthFraction * wave)
            val x = cx + r * cos(theta).toFloat()
            val y = cy + r * sin(theta).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return Outline.Generic(path)
    }
}

/**
 * Material 3 Expressive 4-lobe clover / quatrefoil shape for playful icon badges.
 */
val ExpressiveCloverShape: Shape = ExpressiveScallopShape(lobes = 4, depthFraction = 0.14f)

/**
 * Material 3 Expressive 10-lobe soft burst shape for active selection highlights.
 */
val ExpressiveSoftBurstShape: Shape = ExpressiveScallopShape(lobes = 10, depthFraction = 0.09f)

/**
 * Tactile spring squish-and-bounce press modifier for Material 3 Expressive controls.
 */
fun Modifier.bouncyClickable(
    pressedScale: Float = 0.93f,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = ExpressiveSprings.bouncySpatial(),
        label = "bouncyPressScale"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = onClick
        )
}

/**
 * Organic Material 3 Expressive wavy divider between menu sections.
 */
@Composable
fun ExpressiveWavyDivider(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.outlineVariant,
    amplitude: Dp = 3.dp,
    wavelength: Dp = 28.dp
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(amplitude * 2 + 6.dp)
    ) {
        val ampPx = amplitude.toPx()
        val wavePx = wavelength.toPx().coerceAtLeast(12f)
        val centerY = size.height / 2f
        val path = Path()
        var x = 0f
        while (x <= size.width) {
            val y = centerY + sin((x / wavePx) * 2.0 * PI).toFloat() * ampPx
            if (x == 0f) path.moveTo(x, y) else path.lineTo(x, y)
            x += 4f
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = 3.5f, cap = StrokeCap.Round)
        )
    }
}
