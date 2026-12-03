package com.circulo.app.data

import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties

/** Tipos de contenido semanal. */
enum class MediaType(val label: String, val verb: String, val emoji: String) {
    SERIE("Serie", "ha visto", "📺"),
    PELI("Película", "ha visto", "🎬"),
    JUEGO("Juego", "ha jugado a", "🎮"),
    LIBRO("Libro", "ha leído", "📚"),
    PODCAST("Podcast", "ha escuchado", "🎧"),
    OTRO("Otro", "ha disfrutado", "✨");

    companion object {
        fun of(name: String?) = entries.firstOrNull { it.name == name } ?: OTRO
    }
}

enum class Relationship(val label: String) {
    NO_DICE("Prefiero no decirlo"),
    SOLTERO("Soltero/a"),
    PAREJA("Con pareja"),
    CASADO("Casado/a"),
    COMPLICADO("Es complicado");

    companion object {
        fun of(name: String?) = entries.firstOrNull { it.name == name } ?: NO_DICE
    }
}

data class MediaItem(
    val title: String = "",
    val type: String = MediaType.OTRO.name,
    val rating: Int = 0, // 0 = sin valorar, 1..5
    val description: String = "", // opinión / detalles ("Sin spoilers: el final te deja loco")
    val day: String = "", // yyyy-MM-dd en que se compartió ("" = formato antiguo semanal)
) {
    val mediaType get() = MediaType.of(type)
    val key get() = title.trim().lowercase()
}

data class Pet(
    val name: String = "",
    val species: String = "",
)

/** Perfil que cada usuario mantiene actualizado y comparte con sus contactos. */
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val uid: String = "",
    val firstName: String = "",
    val lastName: String = "",
    val alias: String = "",
    val phone: String = "",
    val email: String = "",
    val status: String = "",              // "De vacaciones en Asturias 🏖️"
    val relationship: String = Relationship.NO_DICE.name,
    val partnerName: String = "",         // vacío = no se muestra
    val birthday: String = "",            // yyyy-MM-dd
    val homeAddress: String = "",
    val job: String = "",
    val workSchedule: String = "",
    val workAddress: String = "",
    val pets: List<Pet> = emptyList(),
    val hobbies: List<String> = emptyList(),
    val weeklyMedia: List<MediaItem> = emptyList(),
    val mediaWeek: String = "",           // 2026-W47
    val foodNotes: String = "",           // alergias / dieta
    val giftIdeas: String = "",           // lista de deseos
    val socials: String = "",             // @instagram, etc.
    val photo: String = "",               // JPEG base64 (≈20 KB)
    val shareCode: String = "",
    val updatedAt: Long = 0,
) {
    val fullName get() = "$firstName $lastName".trim()

    /** Lo compartido en los últimos 7 días (los elementos antiguos sin día cuentan si son de esta semana). */
    @get:com.google.firebase.firestore.Exclude
    val recentMedia: List<MediaItem>
        get() = weeklyMedia.filter {
            it.title.isNotBlank() && if (it.day.isNotBlank()) com.circulo.app.util.Days.isRecent(it.day)
            else mediaWeek == com.circulo.app.util.Weeks.current()
        }
    val displayName get() = alias.ifBlank { firstName }.ifBlank { "Sin nombre" }
    val relationshipEnum get() = Relationship.of(relationship)
}

/** Grupo privado (solo lo ve su dueño): Familia, Amigos, Trabajo… */
data class ContactGroup(
    @DocumentId val id: String = "",
    val name: String = "",
    val emoji: String = "👥",
    /** Foto del círculo (JPEG Base64). Vacía = se muestra el emoji. */
    val photo: String = "",
    val memberIds: List<String> = emptyList(),
    /** Categorías que ven los miembros. Por defecto todas (los grupos antiguos lo veían todo). */
    val categories: List<String> = Category.ALL_IDS,
)

/** Evento publicado por un usuario para que lo lean sus contactos. */
data class FeedEvent(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val ownerName: String = "",
    val kind: String = KIND_CHANGE,
    val text: String = "",
    val mediaTitle: String = "",
    val mediaType: String = "",
    val at: Long = 0,
    /** Categoría del dato que cambió ("" = básico, lo ven todos los contactos). */
    val category: String = "",
    /** Quién puede leer el evento (calculado con la privacidad del dueño). */
    val readers: List<String> = emptyList(),
) {
    companion object {
        const val KIND_CHANGE = "change"
        const val KIND_MEDIA = "media"
    }
}

data class ContactRequest(
    @DocumentId val id: String = "",
    val fromUid: String = "",
    val toUid: String = "",
    val fromName: String = "",
    val createdAt: Long = 0,
)
