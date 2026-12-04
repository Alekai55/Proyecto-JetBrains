package com.circulo.domain

import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient

/** Perfil que cada persona mantiene al día y comparte con sus contactos. */
@Serializable
data class UserProfile(
    /** Id del documento; no se guarda como campo. */
    @Transient val uid: String = "",
    val firstName: String = "",
    val lastName: String = "",
    val alias: String = "",
    val phone: String = "",
    val email: String = "",
    val status: String = "",
    val relationship: Relationship = Relationship.UNDISCLOSED,
    val partnerName: String = "",
    /** Fecha en formato ISO (`yyyy-MM-dd`). Vacía si no se comparte. */
    val birthday: String = "",
    val homeAddress: String = "",
    val job: String = "",
    val workSchedule: String = "",
    val workAddress: String = "",
    val pets: List<Pet> = emptyList(),
    val hobbies: List<String> = emptyList(),
    val dailyMedia: List<MediaItem> = emptyList(),
    val foodNotes: String = "",
    val giftIdeas: String = "",
    val socials: String = "",
    /** Foto en JPEG Base64 (unos 20 KB). */
    val photo: String = "",
    val shareCode: String = "",
    val updatedAt: Long = 0,
) {
    val fullName: String get() = "$firstName $lastName".trim()

    val displayName: String get() = alias.ifBlank { firstName }.ifBlank { "Sin nombre" }

    /** Solo lo básico: lo que va en `users/{uid}` y ve cualquier contacto. */
    fun basicOnly(): UserProfile = UserProfile(
        uid = uid,
        firstName = firstName,
        lastName = lastName,
        alias = alias,
        status = status,
        photo = photo,
        shareCode = shareCode,
        updatedAt = updatedAt,
    )

    /** El perfil tal y como lo ve alguien con acceso a [categories]. */
    fun visibleTo(categories: Set<Category>): UserProfile =
        categories.fold(basicOnly()) { acc, category -> category.merge(acc, this) }

    /** Lo compartido en "Mi día" durante los últimos [days] días contando [today]. */
    fun recentMedia(today: LocalDate, days: Int = MEDIA_RETENTION_DAYS): List<MediaItem> =
        dailyMedia.filter { item ->
            val date = item.date ?: return@filter false
            item.title.isNotBlank() && date.daysUntil(today) in 0 until days
        }

    companion object {
        const val MEDIA_RETENTION_DAYS = 7
    }
}

@Serializable
enum class Relationship(val label: String) {
    UNDISCLOSED("Prefiero no decirlo"),
    SINGLE("Soltero/a"),
    PARTNERED("Con pareja"),
    MARRIED("Casado/a"),
    COMPLICATED("Es complicado"),
}

@Serializable
data class Pet(val name: String = "", val species: String = "")

@Serializable
enum class MediaType(val label: String, val verb: String) {
    SERIES("Serie", "ha visto"),
    MOVIE("Película", "ha visto"),
    GAME("Juego", "ha jugado a"),
    BOOK("Libro", "ha leído"),
    PODCAST("Podcast", "ha escuchado"),
    OTHER("Otro", "ha disfrutado"),
}

/** Algo que alguien comparte en "Mi día": una serie, un libro, un juego… */
@Serializable
data class MediaItem(
    val title: String = "",
    val type: MediaType = MediaType.OTHER,
    /** De 1 a 5; 0 si no se ha valorado. */
    val rating: Int = 0,
    val description: String = "",
    /** Día en que se compartió, en formato ISO (`yyyy-MM-dd`). */
    val day: String = "",
) {
    val date: LocalDate? get() = runCatching { LocalDate.parse(day) }.getOrNull()
}
