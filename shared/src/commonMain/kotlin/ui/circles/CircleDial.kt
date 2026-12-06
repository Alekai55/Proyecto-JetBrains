package com.circulo.ui.circles

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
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
import com.circulo.ui.theme.LocalPaper
import com.circulo.ui.util.peopleCount
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Vista "dial": el disco de un teléfono clásico. Cada círculo es un agujero del disco, con su
 * tope metálico para el dedo y la etiqueta de papel en el centro. Como en un disco de verdad hay
 * al menos [MIN_HOLES] agujeros: los que sobran quedan vacíos, con su número. Se gira arrastrando;
 * el círculo que queda arriba se muestra en el centro. Tocar un agujero lo gira hasta arriba y
 * tocar el elegido o el centro lo abre.
 */
@Composable
fun CircleDial(entries: List<CircleEntry>, onOpen: (CircleEntry) -> Unit, modifier: Modifier = Modifier) {
    if (entries.isEmpty()) return
    val count = entries.size
    val slots = maxOf(count, MIN_HOLES)
    val step = 360f / slots
    val rotation = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val ink = MaterialTheme.colorScheme.onBackground
    val accent = MaterialTheme.colorScheme.secondary

    fun slotAt(value: Float) = ((-value / step).roundToInt() % slots + slots) % slots

    // Si arriba queda un agujero vacío, cuenta el círculo más cercano.
    fun nearestEntry(slot: Int): Int = if (slot < count) {
        slot
    } else {
        (0 until count).minBy { index -> minOf((slot - index + slots) % slots, (index - slot + slots) % slots) }
    }
    val selected = nearestEntry(slotAt(rotation.value))
    LaunchedEffect(selected) { haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove) }

    fun rotateTo(index: Int) = scope.launch {
        // Camino más corto para dejar el agujero arriba.
        var delta = (-index * step - rotation.value) % 360f
        if (delta > 180f) delta -= 360f
        if (delta < -180f) delta += 360f
        rotation.animateTo(rotation.value + delta, spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMediumLow))
    }

    val tones = LocalPaper.current
    BoxWithConstraints(modifier.fillMaxWidth().aspectRatio(1f), contentAlignment = Alignment.Center) {
        val density = LocalDensity.current
        val sidePx = with(density) { maxWidth.toPx() }
        val center = Offset(sidePx / 2, sidePx / 2)
        val ringRadius = sidePx * 0.35f
        val hole = minOf(maxWidth * 0.19f, with(density) { (2 * PI.toFloat() * ringRadius / count * 0.72f).toDp() })
        val holePx = with(density) { hole.toPx() }

        // Disco de baquelita, el tope metálico para el dedo y la base de papel que asoma por los agujeros.
        Canvas(
            Modifier
                .fillMaxSize()
                .pointerInput(count) {
                    detectDragGestures(
                        onDragEnd = {
                            rotateTo(nearestEntry(slotAt(rotation.value)))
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
            val outer = ringRadius + holePx / 2 + 10.dp.toPx()
            // Base fija del teléfono: un aro de papel algo más grande que el disco.
            drawCircle(tones.tab, radius = outer + 10.dp.toPx(), center = center)
            drawCircle(ink.copy(alpha = 0.35f), radius = outer + 10.dp.toPx(), center = center, style = Stroke(1.dp.toPx()))
            // Disco que gira.
            drawCircle(tones.disc, radius = outer, center = center)
            drawCircle(tones.discEdge, radius = outer, center = center, style = Stroke(2.dp.toPx()))
            drawCircle(
                tones.discEdge,
                radius = ringRadius - holePx / 2 - 8.dp.toPx(),
                center = center,
                style = Stroke(1.dp.toPx()),
            )
            // Tope para el dedo: una pieza metálica a la derecha del agujero de arriba.
            rotate(degrees = step / 2f, pivot = center) {
                val width = 7.dp.toPx()
                val from = center.y - outer - 6.dp.toPx()
                val to = center.y - ringRadius + holePx * 0.1f
                drawRoundRect(
                    tones.metal,
                    topLeft = Offset(center.x - width / 2, from),
                    size = Size(width, to - from),
                    cornerRadius = CornerRadius(width / 2),
                )
                drawRoundRect(
                    tones.metalShine,
                    topLeft = Offset(center.x - width / 2 + 1.5f.dp.toPx(), from + 3.dp.toPx()),
                    size = Size(1.5f.dp.toPx(), to - from - 6.dp.toPx()),
                    cornerRadius = CornerRadius(1.dp.toPx()),
                )
            }
            // Marca coral en la base: el círculo de arriba es el elegido.
            val top = center.y - outer - 10.dp.toPx()
            val half = 6.dp.toPx()
            drawPath(
                Path().apply {
                    moveTo(center.x - half, top - half * 1.2f)
                    lineTo(center.x + half, top - half * 1.2f)
                    lineTo(center.x, top + 3.dp.toPx())
                    close()
                },
                accent,
            )
        }

        // Agujeros vacíos, con el número impreso en la base.
        for (slot in count until slots) {
            val theta = (slot * step + rotation.value) * PI.toFloat() / 180f
            val x = center.x + ringRadius * sin(theta)
            val y = center.y - ringRadius * cos(theta)
            Box(
                Modifier
                    .align(Alignment.TopStart)
                    .offset { IntOffset((x - holePx / 2).roundToInt(), (y - holePx / 2).roundToInt()) }
                    .size(hole)
                    .clip(CircleShape)
                    .background(tones.page)
                    .border(2.dp, tones.discEdge, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "${(slot + 1) % 10}",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                )
            }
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
                    .background(tones.page)
                    .border(if (isSelected) 3.dp else 2.dp, if (isSelected) accent else tones.discEdge, CircleShape)
                    .clickable(role = Role.Button) { if (isSelected) onOpen(entry) else rotateTo(index) },
                contentAlignment = Alignment.Center,
            ) {
                CircleSeal(entry, hole * 0.88f)
            }
        }

        // Etiqueta de papel del centro, como la del número en los teléfonos antiguos.
        val entry = entries[selected]
        Column(
            Modifier
                .fillMaxWidth(0.42f)
                .aspectRatio(1f)
                .clip(CircleShape)
                .background(tones.card)
                .border(4.dp, tones.discEdge, CircleShape)
                .padding(4.dp)
                .border(1.dp, accent.copy(alpha = 0.6f), CircleShape)
                .clickable(role = Role.Button) { onOpen(entry) }
                .padding(12.dp),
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
                if (entry.isPending) "Faltan ${entry.missing}" else peopleCount(entry.memberCount),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                "Abrir",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

/** Un disco de teléfono tiene diez agujeros; con menos de ocho parecería vacío. */
private const val MIN_HOLES = 8
