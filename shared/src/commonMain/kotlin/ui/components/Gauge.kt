package com.carcheck.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.carcheck.ui.theme.LocalGaugeColors
import com.carcheck.ui.theme.TabularNumbers
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * A fuel-gauge dial: the needle shows this month's spending against the monthly average.
 * Half way is "a normal month"; past it, the arc turns warning red.
 *
 * @param ratio this month / monthly average; 1 means exactly average. Clamped to 0..2.
 */
@Composable
fun SpendingGauge(ratio: Float, value: String, caption: String, description: String, modifier: Modifier = Modifier) {
    val colors = LocalGaugeColors.current
    val animated by animateFloatAsState(ratio.coerceIn(0f, 2f) / 2f, tween(durationMillis = 900))
    Box(modifier.fillMaxWidth().semantics { contentDescription = description }, contentAlignment = Alignment.BottomCenter) {
        Canvas(Modifier.fillMaxWidth().aspectRatio(2f).padding(horizontal = 24.dp, vertical = 8.dp)) {
            val strokeWidth = size.height * 0.11f
            val diameter = minOf(size.width, size.height * 2) - strokeWidth
            val topLeft = Offset((size.width - diameter) / 2, strokeWidth / 2)
            val arcSize = Size(diameter, diameter)
            drawArc(colors.track, 180f, 180f, false, topLeft, arcSize, style = Stroke(strokeWidth, cap = StrokeCap.Round))
            val fill = if (animated > 0.5f) colors.warning else colors.good
            drawArc(fill, 180f, 180f * animated, false, topLeft, arcSize, style = Stroke(strokeWidth, cap = StrokeCap.Round))

            // Tick marks: empty, average, double.
            val center = Offset(size.width / 2, topLeft.y + diameter / 2)
            val radius = diameter / 2
            for (tick in listOf(0f, 0.5f, 1f)) {
                val angle = PI * (1 + tick)
                val outer =
                    center + Offset((cos(angle) * (radius - strokeWidth)).toFloat(), (sin(angle) * (radius - strokeWidth)).toFloat())
                val inner =
                    center +
                        Offset(
                            (cos(angle) * (radius - strokeWidth * 1.8f)).toFloat(),
                            (sin(angle) * (radius - strokeWidth * 1.8f)).toFloat(),
                        )
                drawLine(colors.track, inner, outer, strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
            }

            val needleAngle = PI * (1 + animated)
            val tip = center + Offset((cos(needleAngle) * radius * 0.78f).toFloat(), (sin(needleAngle) * radius * 0.78f).toFloat())
            drawLine(colors.needle, center, tip, strokeWidth = 4.dp.toPx(), cap = StrokeCap.Round)
            drawCircle(colors.needle, radius = 7.dp.toPx(), center = center)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(bottom = 0.dp)) {
            Text(value, style = MaterialTheme.typography.headlineMedium.merge(TabularNumbers))
            Text(caption, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
