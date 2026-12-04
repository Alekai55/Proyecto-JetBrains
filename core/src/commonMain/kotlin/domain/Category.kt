package com.circulo.domain

/**
 * Bloques de información del perfil que se comparten por separado.
 *
 * Cada categoría se guarda en su propio documento `users/{uid}/fields/{id}` con la lista `readers`,
 * porque Firestore solo controla el acceso por documento, no por campo.
 * Lo básico (nombre, alias, foto y estado) vive en `users/{uid}` y lo ven todos los contactos.
 */
enum class Category(val id: String, val label: String) {
    CONTACT("contact", "Contacto"),
    BIRTHDAY("birthday", "Cumpleaños"),
    HOME("home", "Hogar"),
    WORK("work", "Trabajo"),
    PARTNER("partner", "Pareja"),
    PETS("pets", "Mascotas"),
    TASTES("tastes", "Gustos"),
    ;

    /** Copia en [base] los campos de esta categoría tomados de [source]. */
    fun merge(base: UserProfile, source: UserProfile): UserProfile = when (this) {
        CONTACT -> base.copy(phone = source.phone, email = source.email, socials = source.socials)

        BIRTHDAY -> base.copy(birthday = source.birthday)

        HOME -> base.copy(homeAddress = source.homeAddress)

        WORK -> base.copy(
            job = source.job,
            workSchedule = source.workSchedule,
            workAddress = source.workAddress,
        )

        PARTNER -> base.copy(relationship = source.relationship, partnerName = source.partnerName)

        PETS -> base.copy(pets = source.pets)

        TASTES -> base.copy(
            hobbies = source.hobbies,
            foodNotes = source.foodNotes,
            giftIdeas = source.giftIdeas,
            dailyMedia = source.dailyMedia,
        )
    }

    companion object {
        val allIds: List<String> = entries.map { it.id }

        fun fromId(id: String?): Category? = entries.firstOrNull { it.id == id }
    }
}

/** Plantillas para crear un círculo con un nivel de confianza de partida. */
enum class CircleTemplate(val label: String, val description: String, val categories: Set<Category>) {
    FAMILY("Familia", "Lo ven todo", Category.entries.toSet()),
    CLOSE_FRIENDS("Amigos cercanos", "Todo menos tu casa", Category.entries.toSet() - Category.HOME),
    WORK("Trabajo", "Contacto, trabajo y cumpleaños", setOf(Category.CONTACT, Category.WORK, Category.BIRTHDAY)),
    ACQUAINTANCES("Conocidos", "Solo lo básico", emptySet()),
}
