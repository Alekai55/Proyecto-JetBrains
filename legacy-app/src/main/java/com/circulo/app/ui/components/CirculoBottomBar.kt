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
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
 * Barra inferior flotante estilo streaming (cápsula oscura translúcida).
 * - El cambio de pestaña es instantáneo: tocar un icono o deslizar el dedo por la barra
 *   salta directamente a esa página (sin arrastrar el contenido → más fluido).
 * - La cápsula de resaltado se anima sola hacia [selected].
 * - [centerIndex] se dibuja más grande (icono de persona con círculos).
 */
@Composable
fun CirculoBottomBar(
    items: List<BarItem>,
    selected: Int,
    onSelect: (Int) -> Unit,
    centerIndex: Int,
    showLabels: Boolean,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val n = items.size
    val shape = RoundedCornerShape(percent = 50)
    // Colores derivados del tema activo (paleta, Material You, claro/oscuro)
    val cs = MaterialTheme.colorScheme
    val pillBg = lerp(cs.primary, Color(0xFF0B0E13), 0.80f).copy(alpha = 0.96f)
    val highlight = cs.primary.copy(alpha = 0.35f)
    val edge = cs.primary.copy(alpha = 0.30f)
    val currentSelect by rememberUpdatedState(onSelect)
    val currentSelected by rememberUpdatedState(selected)
    val hl by animateFloatAsState(selected.toFloat(), spring(dampingRatio = 0.75f, stiffness = 500f), label = "hl")

    Box(
        modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .height((if (showLabels) 76.dp else 64.dp) * LocalDensity.current.fontScale.coerceIn(1f, 1.3f))
                .shadow(18.dp, shape, ambientColor = cs.primary, spotColor = cs.primary)
                .clip(shape)
                .background(pillBg)
                .border(1.dp, edge, shape)
                .drawBehind {
                    val inset = 6.dp.toPx()
                    val slot = size.width / n
                    drawRoundRect(
                        highlight,
                        topLeft = Offset(slot * hl + inset, inset),
                        size = Size(slot - inset * 2, size.height - inset * 2),
                        cornerRadius = CornerRadius((size.height - inset * 2) / 2),
                    )
                }
                .pointerInput(n) {
                    // Deslizar por la barra: salta de pestaña al cruzar cada icono
                    fun idx(x: Float) = (x / size.width * n).toInt().coerceIn(0, n - 1)
                    detectHorizontalDragGestures { change, _ ->
                        val i = idx(change.position.x)
                        if (i != currentSelected) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            currentSelect(i)
                        }
                    }
                },
        ) {
            Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                items.forEachIndexed { i, item ->
                    BarSlot(
                        item = item,
                        selected = selected == i,
                        isCenter = i == centerIndex,
                        showLabel = showLabels,
                        modifier = Modifier.weight(1f),
                    ) { onSelect(i) }
                }
            }
        }
    }
}

@Composable
private fun BarSlot(
    item: BarItem,
    selected: Boolean,
    isCenter: Boolean,
    showLabel: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val tint by animateColorAsState(
        if (selected) lerp(cs.primary, Color.White, 0.85f) else lerp(cs.primary, Color(0xFFB0B2B8), 0.75f),
        label = "tint",
    )
    val scale by animateFloatAsState(if (selected) 1.1f else 1f, spring(dampingRatio = 0.55f), label = "s")
    val iconSize = when {
        isCenter -> if (showLabel) 38.dp else 42.dp
        else -> if (showLabel) 28.dp else 30.dp
    }

    Column(
        modifier
            .fillMaxHeight()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Tab,
                onClickLabel = item.label,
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
                modifier = Modifier.size(iconSize).scale(scale),
            )
        }
        if (showLabel) {
            Spacer(Modifier.height(2.dp))
            Text(
                item.label,
                color = tint,
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
