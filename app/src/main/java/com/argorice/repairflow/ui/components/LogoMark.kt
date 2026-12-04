package com.argorice.repairflow.ui.components

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.argorice.repairflow.ui.theme.Rf
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val TurnEasing = CubicBezierEasing(0.6f, 0f, 0.2f, 1f)

/**
 * The RepairFlow mark: a nut (repair) with a chevron (the request moving forward).
 * Drawn on a 32-unit grid like the SVG. From 40 dp a thin chamfer makes the nut read as a nut.
 * [turning] ratchets it by 60° — the hexagon is symmetric, so the loop is seamless.
 */
@Composable
fun LogoMark(
    markSize: Dp,
    modifier: Modifier = Modifier,
    inverted: Boolean = false,
    turning: Boolean = false,
) {
    val colors = Rf.colors
    val tile = if (inverted) Color.White else colors.accent
    val ink = if (inverted) Color(0xFF4F46E5) else Color.White
    val chamfer = lerp(ink, tile, 0.3f)
    val chamfered = markSize >= 40.dp

    val rotation = if (turning) {
        val transition = rememberInfiniteTransition(label = "nut")
        val phase by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Restart),
            label = "phase",
        )
        when {
            phase < 0.3f -> 0f
            phase > 0.7f -> 60f
            else -> TurnEasing.transform((phase - 0.3f) / 0.4f) * 60f
        }
    } else {
        0f
    }

    Canvas(modifier.size(markSize)) {
        val s = size.width / 32f
        val center = Offset(16f * s, 16f * s)

        drawRoundRect(color = tile, cornerRadius = CornerRadius(9f * s, 9f * s))

        rotate(degrees = rotation, pivot = center) {
            val nut = hexagon(9f, s)
            drawPath(nut, ink)
            drawPath(nut, ink, style = Stroke(width = 1.6f * s, join = StrokeJoin.Round))
            if (chamfered) {
                drawPath(hexagon(7.4f, s), chamfer, style = Stroke(width = 0.7f * s, join = StrokeJoin.Round))
            }
        }

        val arrow = Path().apply {
            moveTo(14.4f * s, 12.2f * s)
            lineTo(18.2f * s, 16f * s)
            lineTo(14.4f * s, 19.8f * s)
        }
        drawPath(arrow, tile, style = Stroke(width = 2.6f * s, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

private fun hexagon(radius: Float, scale: Float): Path = Path().apply {
    for (i in 0 until 6) {
        val angle = (30.0 + 60.0 * i) * PI / 180.0
        val x = (16f + radius * cos(angle).toFloat()) * scale
        val y = (16f + radius * sin(angle).toFloat()) * scale
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}
