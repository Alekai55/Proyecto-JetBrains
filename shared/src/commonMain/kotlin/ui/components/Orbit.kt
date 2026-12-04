package com.circulo.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Elemento de identidad de Círculo: órbitas concéntricas con una persona por punto.
 *
 * Cada anillo es un círculo y cada punto, un miembro. Los círculos privados se dibujan con
 * trazo discontinuo, como un borrador que solo ves tú.
 */
@Composable
fun Orbit(
    rings: List<OrbitRing>,
    modifier: Modifier = Modifier,
    ink: Color = MaterialTheme.colorScheme.onBackground,
) {
    Canvas(modifier) {
        val maxRadius = min(size.width, size.height) / 2f
        val stroke = 1.5f * density
        val dash = PathEffect.dashPathEffect(floatArrayOf(6f * density, 5f * density))
        rings.forEachIndexed { index, ring ->
            val radius = maxRadius * (index + 1) / (rings.size + 0.4f)
            drawCircle(
                color = ink.copy(alpha = 0.7f),
                radius = radius,
                center = center,
                style = Stroke(width = stroke, pathEffect = if (ring.isPrivate) dash else null),
            )
            repeat(ring.members) { member ->
                val angle = 2 * PI * member / ring.members + index * 0.7
                val position = Offset(
                    x = center.x + radius * cos(angle).toFloat(),
                    y = center.y + radius * sin(angle).toFloat(),
                )
                drawCircle(color = ring.color, radius = 5f * density, center = position)
            }
        }
        drawCircle(color = ink, radius = 7f * density, center = center)
    }
}

data class OrbitRing(val members: Int, val color: Color, val isPrivate: Boolean = false)
