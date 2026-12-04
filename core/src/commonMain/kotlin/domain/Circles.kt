package com.circulo.domain

import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient

/** Círculo privado: solo lo ve su dueño (`users/{uid}/groups/{id}`). */
@Serializable
data class PrivateCircle(
    @Transient val id: String = "",
    val name: String = "",
    /** Foto del círculo en JPEG Base64. Vacía: se dibuja el monograma. */
    val photo: String = "",
    val memberIds: List<String> = emptyList(),
    /** Categorías que ven sus miembros. */
    val categories: List<String> = Category.allIds,
)

/**
 * Círculo compartido: lo crea una persona, invita al resto y todos tienen los mismos permisos.
 *
 * - Está pendiente hasta tener [MIN_MEMBERS] miembros. Después sigue activo aunque queden dos.
 * - Se borra cuando queda una sola persona. Nadie puede expulsar a nadie.
 * - Entre miembros que no son contactos solo se ve nombre y foto ([CircleMember]).
 */
@Serializable
data class SharedCircle(
    @Transient val id: String = "",
    val name: String = "",
    val photo: String = "",
    val memberIds: List<String> = emptyList(),
    val createdBy: String = "",
    val createdAt: Long = 0,
    val activated: Boolean = false,
    val code: String = "",
) {
    val isPending: Boolean get() = !activated

    val missingToActivate: Int get() = (MIN_MEMBERS - memberIds.size).coerceAtLeast(0)

    /** Mi alias si lo tengo; si no, el nombre oficial. */
    fun displayName(settings: CircleSettings?): String =
        settings?.alias?.takeIf { it.isNotBlank() } ?: name

    companion object {
        const val MIN_MEMBERS = 3
    }
}

/** Lo que cualquier miembro ve de otro: solo nombre y foto. */
@Serializable
data class CircleMember(@Transient val uid: String = "", val firstName: String = "", val photo: String = "")

@Serializable
data class CircleInvite(
    @Transient val id: String = "",
    val circleId: String = "",
    val circleName: String = "",
    val fromUid: String = "",
    val fromName: String = "",
    val toUid: String = "",
    val createdAt: Long = 0,
)

/** Ajustes personales de un miembro para un círculo compartido (privados). */
@Serializable
data class CircleSettings(
    @Transient val circleId: String = "",
    /** Nombre del círculo que solo veo yo. Vacío: el oficial. */
    val alias: String = "",
    /** Categorías que muestro a los miembros que son mis contactos. */
    val categories: List<String> = emptyList(),
)

const val SHARED_CIRCLE_PREFIX = "shared:"

/**
 * Convierte los círculos compartidos activos en círculos para el cálculo de privacidad, con lo
 * que yo elijo mostrar en cada uno. Así el resolver no cambia.
 */
fun privacyCircles(
    me: String?,
    privateCircles: List<PrivateCircle>,
    shared: List<SharedCircle>,
    settings: Map<String, CircleSettings>,
): List<PrivateCircle> = privateCircles + shared.filter { it.activated }.map { circle ->
    val own = settings[circle.id]
    PrivateCircle(
        id = SHARED_CIRCLE_PREFIX + circle.id,
        name = circle.displayName(own),
        memberIds = circle.memberIds - me.orEmpty(),
        categories = own?.categories.orEmpty(),
    )
}
