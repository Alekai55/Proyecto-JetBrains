package com.circulo.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

/** Elemento de la barra. [badge] > 0 muestra un contador. */
data class BarItem(
    val label: String,
    val icon: Painter,
    val selectedIcon: Painter,
    val badge: Int = 0,
)

/**
 * Barra inferior de Círculo, minimalista (estilo apps de streaming):
 * fondo plano oscuro, sin píldoras, activo en color pleno e inactivos atenuados.
 * - [position]: página actual + fracción de desplazamiento (sigue al pager en vivo).
 * - Tocar un icono → [onSelect]. Deslizar el dedo por la barra → [onScrub] continuo + [onScrubEnd].
 * - El elemento [centerIndex] se dibuja como un círculo grande elevado.
 */
@Composable
fun CirculoBottomBar(
    items: List<BarItem>,
    position: Float,
    onSelect: (Int) -> Unit,
    onScrub: (Float) -> Unit,
    onScrubEnd: () -> Unit,
    centerIndex: Int,
    centerPainter: Painter,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val haptics = LocalHapticFeedback.current
    val selected = position.roundToInt()
    val n = items.size
    val centerSize = 60.dp
    val lift = 18.dp
    // Siempre oscura (también en tema claro), con un leve tinte del color de marca
    val barBg = lerp(Color(0xFF0B0E13), cs.primary, 0.07f)
    val indicator = cs.primary

    Box(modifier.fillMaxWidth().padding(top = lift)) {
        Box(
            Modifier
                .fillMaxWidth()
                .background(barBg)
                .drawBehind {
                    // Línea superior finísima
                    drawRect(Color.White.copy(alpha = 0.08f), size = Size(size.width, 1f))
                    // Indicador que se desliza siguiendo el pager / el dedo
                    val slot = size.width / n
                    val w = slot * 0.32f
                    val x = slot * position + (slot - w) / 2
                    drawRoundRect(indicator, Offset(x, 0f), Size(w, 3.dp.toPx()), CornerRadius(2.dp.toPx()))
                }
                .navigationBarsPadding()
                .height(60.dp)
                .pointerInput(n) {
                    var last = -1
                    fun pos(x: Float) = (x / size.width * n - 0.5f).coerceIn(0f, n - 1f)
                    detectHorizontalDragGestures(
                        onDragStart = { last = pos(it.x).roundToInt(); onScrub(pos(it.x)) },
                        onDragEnd = onScrubEnd,
                        onDragCancel = onScrubEnd,
                    ) { change, _ ->
                        val p = pos(change.position.x)
                        if (p.roundToInt() != last) {
                            last = p.roundToInt()
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        onScrub(p)
                    }
                },
        ) {
            Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                items.forEachIndexed { i, item ->
                    if (i == centerIndex) {
                        Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.BottomCenter) {
                            Label(item.label, selected == i, Modifier.padding(bottom = 7.dp))
                        }
                    } else {
                        SideItem(item, selected == i, Modifier.weight(1f)) { onSelect(i) }
                    }
                }
            }
        }
        CenterCircle(
            selected = selected == centerIndex,
            painter = centerPainter,
            label = items[centerIndex].label,
            size = centerSize,
            modifier = Modifier.align(Alignment.TopCenter).offset(y = -lift),
        ) { onSelect(centerIndex) }
    }
}

@Composable
private fun Label(text: String, selected: Boolean, modifier: Modifier = Modifier) {
    val c by animateColorAsState(
        if (selected) Color.White else Color.White.copy(alpha = 0.5f), label = "label",
    )
    Text(
        text,
        modifier = modifier,
        color = c,
        fontSize = 10.sp,
        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
        maxLines = 1,
        letterSpacing = 0.2.sp,
    )
}

@Composable
private fun SideItem(item: BarItem, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val tint by animateColorAsState(
        if (selected) Color.White else Color.White.copy(alpha = 0.5f), label = "tint",
    )
    val scale by animateFloatAsState(if (selected) 1.1f else 1f, spring(dampingRatio = 0.55f), label = "s")
    Column(
        modifier
            .fillMaxHeight()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Tab,
                onClick = onClick,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        BadgedBox(badge = { if (item.badge > 0) Badge { Text("${item.badge}") } }) {
            Icon(
                if (selected) item.selectedIcon else item.icon,
                item.label,
                tint = tint,
                modifier = Modifier.size(24.dp).scale(scale),
            )
        }
        Spacer(Modifier.height(4.dp))
        Label(item.label, selected)
    }
}

@Composable
private fun CenterCircle(
    selected: Boolean,
    painter: Painter,
    label: String,
    size: Dp,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val scale by animateFloatAsState(if (selected) 1.06f else 1f, spring(dampingRatio = 0.5f), label = "scale")
    val ring by animateColorAsState(
        if (selected) Color.White.copy(alpha = 0.9f) else Color.White.copy(alpha = 0.15f), label = "ring",
    )
    Box(
        modifier
            .scale(scale)
            .size(size)
            .shadow(12.dp, CircleShape, ambientColor = cs.primary, spotColor = cs.primary)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    listOf(lerp(cs.primary, Color.White, 0.3f), cs.primary, lerp(cs.primary, Color.Black, 0.45f)),
                ),
            )
            .border(1.5.dp, ring, CircleShape)
            .clickable(role = Role.Tab, onClickLabel = label, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(painter, label, tint = Color.White, modifier = Modifier.fillMaxSize())
    }
}
