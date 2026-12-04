package com.circulo.app.data

import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties

/**
 * Círculo compartido: lo crea una persona, invita al resto y todos tienen los mismos permisos.
 * - Pendiente hasta que haya 3 miembros; después sigue activo aunque queden 2.
 * - Se borra cuando queda una sola persona. Nadie puede expulsar a nadie.
 * - Entre miembros que no son contactos solo se ve nombre y foto ([CircleMember]).
 * - Qué muestra cada uno al círculo y su alias para el círculo son privados ([CircleSettings]).
 *
 * Firestore:
 *  circles/{cid}                  este documento (lo leen solo los miembros)
 *  circles/{cid}/members/{uid}    nombre y foto de cada miembro
 *  circleCodes/{code}             código para unirse → circleId (+ nombre para la vista previa)
 *  circleInvites/{cid_toUid}      invitaciones pendientes
 *  users/{uid}/circleSettings/{cid}  alias y categorías que muestro (solo el dueño)
 */
@IgnoreExtraProperties
data class SharedCircle(
    @DocumentId val id: String = "",
    val name: String = "",
    val emoji: String = "👥",
    /** Foto del círculo (JPEG Base64, 256 px). Vacía = se muestra el emoji. */
    val photo: String = "",
    val memberIds: List<String> = emptyList(),
    val createdBy: String = "",
    val createdAt: Long = 0,
    val activated: Boolean = false,
    val code: String = "",
) {
    val pending get() = !activated
    val missingToActivate get() = (MIN_MEMBERS - memberIds.size).coerceAtLeast(0)

    companion object {
        const val MIN_MEMBERS = 3
    }
}

/** Lo que cualquier miembro ve de otro miembro: solo nombre y foto. */
data class CircleMember(
    @DocumentId val uid: String = "",
    val firstName: String = "",
    val photo: String = "",
)

data class CircleInvite(
    @DocumentId val id: String = "",
    val circleId: String = "",
    val circleName: String = "",
    val circleEmoji: String = "👥",
    val fromUid: String = "",
    val fromName: String = "",
    val toUid: String = "",
    val createdAt: Long = 0,
)

/** Ajustes personales de un miembro para un círculo compartido (privados). */
data class CircleSettings(
    @DocumentId val circleId: String = "",
    /** Nombre del círculo que solo veo yo ("" = el nombre oficial). */
    val alias: String = "",
    /** Categorías que muestro a los miembros que son mis contactos. */
    val categories: List<String> = emptyList(),
)

data class CircleCode(
    val circleId: String = "",
    val name: String = "",
    val emoji: String = "👥",
)

/** Nombre a mostrar: mi alias si lo tengo, si no el oficial. */
fun SharedCircle.displayName(s: CircleSettings?) = s?.alias?.takeIf { it.isNotBlank() } ?: name

/**
 * Convierte los círculos compartidos ACTIVOS en "grupos" para el cálculo de privacidad, con lo que
 * yo he elegido mostrar en cada uno. Así el resolver no cambia: excepción > unión de círculos > defecto.
 * Solo afecta a miembros que son mis contactos (los lectores se calculan sobre la lista de contactos).
 */
fun privacyGroups(
    me: String?,
    privateGroups: List<ContactGroup>,
    shared: List<SharedCircle>,
    settings: Map<String, CircleSettings>,
): List<ContactGroup> = privateGroups + shared.filter { it.activated }.map { c ->
    val s = settings[c.id]
    ContactGroup(
        id = SHARED_PREFIX + c.id,
        name = c.displayName(s),
        emoji = c.emoji,
        memberIds = c.memberIds - (me ?: ""),
        categories = s?.categories.orEmpty(),
    )
}

const val SHARED_PREFIX = "shared:"
