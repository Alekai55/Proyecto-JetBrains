package com.circulo.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Elemento de la barra. [badge] > 0 muestra un contador. */
data class BarItem(
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
    val badge: Int = 0,
)

/**
 * Barra inferior de Círculo: 4 pestañas normales + botón central circular más grande
 * (el motivo de la app). [centerIndex] indica qué posición ocupa el botón central.
 */
@Composable
fun CirculoBottomBar(
    items: List<BarItem>,
    selected: Int,
    onSelect: (Int) -> Unit,
    centerIndex: Int,
    centerPainter: Painter,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val barHeight = 72.dp
    val centerSize = 68.dp
    val lift = 22.dp // cuánto sobresale el círculo por encima de la barra

    Box(modifier.fillMaxWidth().padding(top = lift)) {
        Surface(
            color = cs.surfaceContainer,
            tonalElevation = 3.dp,
            shadowElevation = 8.dp,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        ) {
            Row(
                Modifier.fillMaxWidth().navigationBarsPadding().height(barHeight),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items.forEachIndexed { i, item ->
                    if (i == centerIndex) {
                        // Hueco + etiqueta del botón central
                        Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.BottomCenter) {
                            Text(
                                item.label,
                                fontSize = 11.sp,
                                maxLines = 1,
                                color = if (selected == i) cs.primary else cs.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 10.dp),
                            )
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
private fun SideItem(item: BarItem, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val tint by animateColorAsState(if (selected) cs.primary else cs.onSurfaceVariant, label = "tint")
    val pill by animateDpAsState(if (selected) 52.dp else 0.dp, spring(), label = "pill")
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
        Box(Modifier.height(30.dp).width(56.dp), contentAlignment = Alignment.Center) {
            Box(Modifier.height(30.dp).width(pill).background(cs.secondaryContainer, CircleShape))
            BadgedBox(badge = { if (item.badge > 0) Badge { Text("${item.badge}") } }) {
                Icon(if (selected) item.selectedIcon else item.icon, item.label, tint = tint)
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(item.label, fontSize = 11.sp, color = tint, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun CenterCircle(
    selected: Boolean,
    painter: Painter,
    label: String,
    size: androidx.compose.ui.unit.Dp,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val scale by animateFloatAsState(if (selected) 1.08f else 1f, spring(dampingRatio = 0.5f), label = "scale")
    val ring by animateColorAsState(if (selected) cs.secondary else cs.surfaceContainer, label = "ring")
    Box(
        modifier
            .scale(scale)
            .size(size)
            .shadow(10.dp, CircleShape)
            .background(cs.surfaceContainer, CircleShape)
            .padding(4.dp)
            .border(2.5.dp, ring, CircleShape)
            .padding(3.dp)
            .background(
                Brush.linearGradient(listOf(lighten(cs.primary), cs.primary, darken(cs.primary))),
                CircleShape,
            )
            .clip(CircleShape)
            .clickable(role = Role.Tab, onClickLabel = label, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(painter, label, tint = Color.White, modifier = Modifier.fillMaxSize())
    }
}

private fun lighten(c: Color) = androidx.compose.ui.graphics.lerp(c, Color.White, 0.25f)
private fun darken(c: Color) = androidx.compose.ui.graphics.lerp(c, Color.Black, 0.25f)
