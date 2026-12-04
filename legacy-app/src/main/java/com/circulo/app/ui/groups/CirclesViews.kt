package com.circulo.app.ui.groups

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.circulo.app.ui.components.AvatarStack
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/** Un círculo (privado o compartido) listo para pintar en cualquiera de las tres vistas. */
data class CircleEntry(
    val key: String,
    val emoji: String,
    val name: String,
    val members: List<Pair<String, String>>, // (foto, nombre) de los que conozco
    val count: Int,
    val shared: Boolean,
    val pending: Boolean = false,
    val missing: Int = 0,
    val photo: String = "",
) {
    val subtitle get() = when {
        pending -> "Pendiente · faltan $missing"
        shared -> "Compartido · $count personas"
        else -> "Privado · $count personas"
    }
}

/**
 * Vista "dial": inspirada en el dial de los teléfonos antiguos, modernizada.
 * Los círculos son los agujeros del disco; se gira arrastrando y el que queda arriba
 * (junto al tope) se muestra en el centro. Tocar uno lo gira hasta arriba; tocar el centro lo abre.
 */
@Composable
fun CircleDial(entries: List<CircleEntry>, onOpen: (CircleEntry) -> Unit, modifier: Modifier = Modifier) {
    if (entries.isEmpty()) return
    val n = entries.size
    val step = 360f / n
    val rotation = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val cs = MaterialTheme.colorScheme

    fun indexAt(rot: Float) = ((-rot / step).roundToInt() % n + n) % n
    val selected = indexAt(rotation.value)
    LaunchedEffect(selected) { haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove) }

    fun rotateTo(i: Int) = scope.launch {
        // Camino más corto hasta dejar el agujero i arriba
        val target = -i * step
        var delta = (target - rotation.value) % 360f
        if (delta > 180f) delta -= 360f
        if (delta < -180f) delta += 360f
        rotation.animateTo(rotation.value + delta, spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMediumLow))
    }

    BoxWithConstraints(modifier.fillMaxWidth().aspectRatio(1f), contentAlignment = Alignment.Center) {
        val density = LocalDensity.current
        val side = maxWidth
        val sidePx = with(density) { side.toPx() }
        val center = Offset(sidePx / 2, sidePx / 2)
        val ringRadius = sidePx * 0.38f
        // En pantallas estrechas el centro muestra menos cosas para que no se salgan
        val compact = side < 340.dp
        // Tamaño de cada agujero según cuántos haya
        val hole = minOf(side * 0.17f, with(density) { (2 * PI.toFloat() * ringRadius / n * 0.78f).toDp() })

        // Disco
        Box(
            Modifier
                .fillMaxSize(0.96f)
                .shadow(16.dp, CircleShape, ambientColor = cs.primary, spotColor = cs.primary)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(lerp(cs.surfaceContainerHighest, cs.primary, 0.10f), cs.surfaceContainerHigh),
                    ),
                )
                .border(1.dp, cs.primary.copy(alpha = 0.25f), CircleShape)
                .pointerInput(n) {
                    detectDragGestures(
                        onDragEnd = {
                            scope.launch {
                                val snap = (rotation.value / step).roundToInt() * step
                                rotation.animateTo(snap, spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium))
                            }
                        },
                    ) { change, _ ->
                        val c = Offset(size.width / 2f, size.height / 2f)
                        val a0 = atan2(change.previousPosition.y - c.y, change.previousPosition.x - c.x)
                        val a1 = atan2(change.position.y - c.y, change.position.x - c.x)
                        var d = (a1 - a0) * 180f / PI.toFloat()
                        if (d > 180f) d -= 360f
                        if (d < -180f) d += 360f
                        scope.launch { rotation.snapTo(rotation.value + d) }
                    }
                },
        )

        // Tope del dial (indicador arriba)
        Canvas(Modifier.fillMaxSize()) {
            val top = center.y - ringRadius - hole.toPx() / 2 - 10.dp.toPx()
            val w = 9.dp.toPx()
            val path = Path().apply {
                moveTo(center.x - w, top - w)
                lineTo(center.x + w, top - w)
                lineTo(center.x, top + 2.dp.toPx())
                close()
            }
            drawPath(path, cs.primary)
            drawCircle(cs.primary.copy(alpha = 0.12f), radius = ringRadius, center = center, style = Stroke(hole.toPx() * 1.15f))
            // Marca de cada agujero: compartido = órbita con puntos; privado = aro discontinuo
            entries.forEachIndexed { i, e ->
                val th = (i * step + rotation.value) * PI.toFloat() / 180f
                val hc = Offset(center.x + ringRadius * sin(th), center.y - ringRadius * cos(th))
                drawCircleMark(hc, hole.toPx() / 2 + 5.dp.toPx(), e.shared, cs.primary, rotation.value)
            }
        }

        // Agujeros
        entries.forEachIndexed { i, e ->
            val theta = (i * step + rotation.value) * PI.toFloat() / 180f
            val x = center.x + ringRadius * sin(theta)
            val y = center.y - ringRadius * cos(theta)
            val holePx = with(density) { hole.toPx() }
            val isSel = i == selected
            Box(
                Modifier
                    .offset { IntOffset((x - holePx / 2).roundToInt(), (y - holePx / 2).roundToInt()) }
                    .align(Alignment.TopStart)
                    .size(hole)
                    .shadow(if (isSel) 8.dp else 2.dp, CircleShape)
                    .clip(CircleShape)
                    .background(if (isSel) cs.primary else cs.surface)
                    .border(if (isSel) 3.dp else 1.dp, if (isSel) cs.onPrimary.copy(alpha = 0.6f) else cs.outlineVariant, CircleShape)
                    .clickable { if (isSel) onOpen(e) else rotateTo(i) },
                contentAlignment = Alignment.Center,
            ) {
                if (e.photo.isNotBlank()) com.circulo.app.ui.components.Avatar(e.photo, e.name, hole)
                else Text(e.emoji, fontSize = with(density) { (hole * 0.42f).toSp() })
                if (e.pending) Icon(
                    Icons.Default.HourglassTop, null,
                    Modifier.align(Alignment.BottomEnd).size(hole * 0.3f),
                    tint = if (isSel) cs.onPrimary else cs.tertiary,
                )
            }
        }

        // Centro: el círculo seleccionado
        val e = entries[selected]
        Box(
            Modifier
                .fillMaxSize(0.46f)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(lerp(cs.primary, Color.White, 0.15f), lerp(cs.primary, Color.Black, 0.35f))))
                .clickable { onOpen(e) },
            contentAlignment = Alignment.Center,
        ) {
            AnimatedContent(e, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "center") { cur ->
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(12.dp)) {
                    if (cur.photo.isNotBlank()) com.circulo.app.ui.components.Avatar(cur.photo, cur.name, 40.dp)
                    else Text(cur.emoji, fontSize = with(density) { (if (compact) 22.dp else 30.dp).toSp() })
                    Text(
                        cur.name, color = Color.White, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center,
                        maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleMedium,
                    )
                    Text(cur.subtitle, color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(4.dp))
                    if (!compact && cur.members.isNotEmpty()) AvatarStack(cur.members, 22.dp, 4)
                    Text("Abrir ›", color = Color.White, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }
    }
}

/** Vista "tarjetas": tarjeta compacta para la cuadrícula de 2 columnas. */
@Composable
fun CircleGridCard(e: CircleEntry, onOpen: () -> Unit) {
    ElevatedCard(onClick = onOpen, modifier = Modifier.fillMaxWidth().heightIn(min = 150.dp)) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MarkedCircleAvatar(e, 40.dp)
                Spacer(Modifier.weight(1f))
                when {
                    e.pending -> Icon(Icons.Default.HourglassTop, "Pendiente", tint = MaterialTheme.colorScheme.tertiary)
                }
            }
            Text(e.name, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(e.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            if (e.members.isNotEmpty()) AvatarStack(e.members, 24.dp, 5)
        }
    }
}

/** Vista "lista": fila ordenada por nombre. */
@Composable
fun CircleListRow(e: CircleEntry, onOpen: () -> Unit) {
    ListItem(
        modifier = Modifier.clickable(onClick = onOpen),
        leadingContent = { MarkedCircleAvatar(e, 44.dp) },
        headlineContent = { Text(e.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        supportingContent = { Text(e.subtitle) },
        trailingContent = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (e.members.isNotEmpty()) AvatarStack(e.members, 24.dp, 3)
                Icon(Icons.Default.ChevronRight, null)
            }
        },
    )
}

/**
 * Distintivo visual: compartido → aro en órbita con 3 puntos (como el logo, "gente alrededor");
 * privado → aro discontinuo (solo lo ves tú).
 */
fun DrawScope.drawCircleMark(c: Offset, r: Float, shared: Boolean, color: Color, spinDeg: Float = 0f) {
    if (shared) {
        drawCircle(color, radius = r, center = c, style = Stroke(2.dp.toPx()))
        repeat(3) { k ->
            val a = (spinDeg * 0.5f + k * 120f - 90f) * PI.toFloat() / 180f
            drawCircle(color, radius = 3.5.dp.toPx(), center = Offset(c.x + r * cos(a), c.y + r * sin(a)))
        }
    } else {
        drawCircle(
            color.copy(alpha = 0.7f), radius = r, center = c,
            style = Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()))),
        )
    }
}

/** Avatar del círculo con su distintivo (y candado si es privado). */
@Composable
fun MarkedCircleAvatar(e: CircleEntry, size: androidx.compose.ui.unit.Dp) {
    val color = MaterialTheme.colorScheme.primary
    Box(
        Modifier.size(size + 14.dp).drawBehind {
            drawCircleMark(Offset(this.size.width / 2, this.size.height / 2), size.toPx() / 2 + 5.dp.toPx(), e.shared, color)
        },
        contentAlignment = Alignment.Center,
    ) {
        CircleAvatar(e.photo, e.emoji, size)
        if (!e.shared) Icon(
            Icons.Default.Lock, "Privado",
            Modifier.align(Alignment.BottomEnd).size(16.dp)
                .background(MaterialTheme.colorScheme.surface, CircleShape).padding(2.dp),
            tint = color,
        )
    }
}

/** Leyenda de los distintivos. */
@Composable
fun CircleLegend() {
    val color = MaterialTheme.colorScheme.primary
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
        Canvas(Modifier.size(20.dp)) { drawCircleMark(center, 7.dp.toPx(), true, color) }
        Text(" Compartido   ", style = MaterialTheme.typography.labelMedium)
        Canvas(Modifier.size(20.dp)) { drawCircleMark(center, 7.dp.toPx(), false, color) }
        Text(" Privado", style = MaterialTheme.typography.labelMedium)
    }
}
