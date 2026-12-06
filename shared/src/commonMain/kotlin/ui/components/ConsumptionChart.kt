package com.carcheck.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.carcheck.domain.ConsumptionSegment
import com.carcheck.ui.format.Formats
import com.carcheck.ui.theme.LocalGaugeColors

/**
 * L/100 km of the last full-tank segments as bars, with a dashed line at the average.
 * Bars above the average are drawn in the warning colour so a thirsty month stands out.
 */
@Composable
fun ConsumptionChart(
    segments: List<ConsumptionSegment>,
    average: Double,
    formats: Formats,
    description: String,
    modifier: Modifier = Modifier,
) {
    val shown = segments.takeLast(MAX_BARS)
    if (shown.isEmpty()) return
    val colors = LocalGaugeColors.current
    val axis = MaterialTheme.colorScheme.outline
    val maxValue = shown.maxOf { it.litersPer100Km }.coerceAtLeast(average) * 1.15
    Column(modifier.fillMaxWidth()) {
        Canvas(Modifier.fillMaxWidth().height(120.dp).semantics { contentDescription = description }) {
            val slot = size.width / shown.size
            val barWidth = slot * 0.56f
            shown.forEachIndexed { index, segment ->
                val height = (segment.litersPer100Km / maxValue * size.height).toFloat()
                val color = if (segment.litersPer100Km > average * 1.03) colors.warning else colors.good
                drawRoundRect(
                    color = color,
                    topLeft = Offset(slot * index + (slot - barWidth) / 2, size.height - height),
                    size = Size(barWidth, height),
                    cornerRadius = CornerRadius(4.dp.toPx()),
                )
            }
            val y = (size.height - average / maxValue * size.height).toFloat()
            drawLine(
                color = colors.needle,
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 2.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)),
            )
            drawLine(axis, Offset(0f, size.height), Offset(size.width, size.height), strokeWidth = 1.dp.toPx())
        }
        Row(Modifier.fillMaxWidth()) {
            shown.forEach { segment ->
                Text(
                    formats.shortMonth(segment.endDate),
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private const val MAX_BARS = 8
