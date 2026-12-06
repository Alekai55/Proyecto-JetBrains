package com.circulo.ui.circles

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import com.circulo.domain.CircleSettings
import com.circulo.domain.PrivateCircle
import com.circulo.domain.SharedCircle
import com.circulo.domain.UserProfile
import com.circulo.ui.components.Avatar
import com.circulo.ui.util.peopleCount
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Un círculo privado o compartido, listo para pintar en cualquiera de las tres vistas. */
data class CircleEntry(
    val id: String,
    val name: String,
    val photo: String,
    val memberCount: Int,
    /** Miembros que son mis contactos, para las fotos. */
    val knownMembers: List<UserProfile>,
    val isShared: Boolean,
    val isPending: Boolean = false,
    val missing: Int = 0,
) {
    val subtitle: String
        get() = when {
            isPending -> "Pendiente · faltan $missing"
            isShared -> "Compartido · ${peopleCount(memberCount)}"
            else -> "Privado · ${peopleCount(memberCount)}"
        }
}

fun circleEntries(
    me: String?,
    privateCircles: List<PrivateCircle>,
    sharedCircles: List<SharedCircle>,
    settings: Map<String, CircleSettings>,
    contacts: List<UserProfile>,
): List<CircleEntry> {
    val byUid = contacts.associateBy { it.uid }
    val shared = sharedCircles.map { circle ->
        CircleEntry(
            id = circle.id,
            name = circle.displayName(settings[circle.id]),
            photo = circle.photo,
            memberCount = circle.memberIds.size,
            knownMembers = circle.memberIds.filter { it != me }.mapNotNull(byUid::get),
            isShared = true,
            isPending = circle.isPending,
            missing = circle.missingToActivate,
        )
    }
    val private = privateCircles.map { circle ->
        CircleEntry(
            id = circle.id,
            name = circle.name,
            photo = circle.photo,
            memberCount = circle.memberIds.size,
            knownMembers = circle.memberIds.mapNotNull(byUid::get),
            isShared = false,
        )
    }
    return shared + private
}

/**
 * Sello de un círculo: su foto o monograma dentro de un aro. Los compartidos llevan un aro
 * continuo con un punto por miembro; los privados, un aro discontinuo como un borrador.
 */
@Composable
fun CircleSeal(entry: CircleEntry, size: Dp, modifier: Modifier = Modifier) {
    val ink = MaterialTheme.colorScheme.onBackground
    val accent = if (entry.isShared) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val radius = this.size.minDimension / 2f - 3f * density
            val dash = PathEffect.dashPathEffect(floatArrayOf(4f * density, 4f * density))
            drawCircle(
                color = ink.copy(alpha = 0.7f),
                radius = radius,
                style = Stroke(width = 1f * density, pathEffect = if (entry.isShared) null else dash),
            )
            if (entry.isShared) {
                val dots = entry.memberCount.coerceIn(1, MAX_DOTS)
                repeat(dots) { index ->
                    val angle = 2 * PI * index / dots - PI / 2
                    drawCircle(
                        color = accent,
                        radius = 2.5f * density,
                        center = Offset(center.x + radius * cos(angle).toFloat(), center.y + radius * sin(angle).toFloat()),
                    )
                }
            }
        }
        Avatar(entry.photo, entry.name, size * 0.72f)
    }
}

private const val MAX_DOTS = 12
