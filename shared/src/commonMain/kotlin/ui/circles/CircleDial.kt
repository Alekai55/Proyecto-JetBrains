package com.circulo.ui.circles

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.circulo.ui.components.Eyebrow
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Vista "dial", inspirada en el disco de los teléfonos antiguos: cada círculo es un agujero del
 * disco. Se gira arrastrando y el que queda arriba, junto al tope, se muestra en el centro.
 * Tocar un agujero lo gira hasta arriba; tocar el seleccionado o el centro lo abre.
 */
@Composable
fun CircleDial(entries: List<CircleEntry>, onOpen: (CircleEntry) -> Unit, modifier: Modifier = Modifier) {
    if (entries.isEmpty()) return
    val count = entries.size
    val step = 360f / count
    val rotation = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val ink = MaterialTheme.colorScheme.onBackground
    val accent = MaterialTheme.colorScheme.secondary

    fun indexAt(value: Float) = ((-value / step).roundToInt() % count + count) % count
    val selected = indexAt(rotation.value)
    LaunchedEffect(selected) { haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove) }

    fun rotateTo(index: Int) = scope.launch {
        // Camino más corto para dejar el agujero arriba.
        var delta = (-index * step - rotation.value) % 360f
        if (delta > 180f) delta -= 360f
        if (delta < -180f) delta += 360f
        rotation.animateTo(rotation.value + delta, spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMediumLow))
    }

    BoxWithConstraints(modifier.fillMaxWidth().aspectRatio(1f), contentAlignment = Alignment.Center) {
        val density = LocalDensity.current
        val sidePx = with(density) { maxWidth.toPx() }
        val center = Offset(sidePx / 2, sidePx / 2)
        val ringRadius = sidePx * 0.37f
        val hole = minOf(maxWidth * 0.18f, with(density) { (2 * PI.toFloat() * ringRadius / count * 0.75f).toDp() })
        val holePx = with(density) { hole.toPx() }

        // Disco: dos aros de tinta y el tope, sin relieve ni sombras.
        Canvas(
            Modifier
                .fillMaxSize()
                .pointerInput(count) {
                    detectDragGestures(
                        onDragEnd = {
                            scope.launch {
                                val snap = (rotation.value / step).roundToInt() * step
                                rotation.animateTo(snap, spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium))
                            }
                        },
                    ) { change, _ ->
                        val middle = Offset(size.width / 2f, size.height / 2f)
                        val before = atan2(change.previousPosition.y - middle.y, change.previousPosition.x - middle.x)
                        val after = atan2(change.position.y - middle.y, change.position.x - middle.x)
                        var degrees = (after - before) * 180f / PI.toFloat()
                        if (degrees > 180f) degrees -= 360f
                        if (degrees < -180f) degrees += 360f
                        scope.launch { rotation.snapTo(rotation.value + degrees) }
                    }
                },
        ) {
            val outer = ringRadius + holePx / 2 + 8.dp.toPx()
            drawCircle(ink, radius = outer, center = center, style = Stroke(1.dp.toPx()))
            drawCircle(
                ink.copy(alpha = 0.4f),
                radius = ringRadius - holePx / 2 - 8.dp.toPx(),
                center = center,
                style = Stroke(1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 5.dp.toPx()))),
            )
            // Tope del dial: un pequeño triángulo coral sobre el aro.
            val top = center.y - outer
            val half = 7.dp.toPx()
            drawPath(
                Path().apply {
                    moveTo(center.x - half, top - half * 1.4f)
                    lineTo(center.x + half, top - half * 1.4f)
                    lineTo(center.x, top + 1.dp.toPx())
                    close()
                },
                accent,
            )
        }

        entries.forEachIndexed { index, entry ->
            val theta = (index * step + rotation.value) * PI.toFloat() / 180f
            val x = center.x + ringRadius * sin(theta)
            val y = center.y - ringRadius * cos(theta)
            val isSelected = index == selected
            Box(
                Modifier
                    .align(Alignment.TopStart)
                    .offset { IntOffset((x - holePx / 2).roundToInt(), (y - holePx / 2).roundToInt()) }
                    .size(hole)
                    .clip(CircleShape)
                    .clickable(role = Role.Button) { if (isSelected) onOpen(entry) else rotateTo(index) },
                contentAlignment = Alignment.Center,
            ) {
                CircleSeal(entry, hole)
                if (isSelected) Box(Modifier.size(hole).border(2.dp, accent, CircleShape))
            }
        }

        val entry = entries[selected]
        Column(
            Modifier
                .fillMaxWidth(0.44f)
                .aspectRatio(1f)
                .clip(CircleShape)
                .border(1.dp, ink, CircleShape)
                .clickable(role = Role.Button) { onOpen(entry) }
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Eyebrow(if (entry.isShared) "Compartido" else "Privado")
            Text(
                entry.name,
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                if (entry.isPending) "Faltan ${entry.missing}" else "${entry.memberCount} personas",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text("Abrir", style = MaterialTheme.typography.labelMedium, color = accent, modifier = Modifier.padding(top = 4.dp))
        }
    }
}
