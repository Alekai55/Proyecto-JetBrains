package com.circulo.domain

/** Convierte los cambios importantes de un perfil en novedades para los contactos. */
object ProfileChanges {
    fun between(old: UserProfile?, new: UserProfile, at: Long): List<FeedEvent> {
        val name = new.displayName
        val events = mutableListOf<FeedEvent>()

        fun change(text: String, category: Category?) {
            events += FeedEvent(
                ownerUid = new.uid,
                ownerName = name,
                text = text,
                at = at,
                category = category?.id.orEmpty(),
            )
        }

        if (old != null && old.firstName.isNotBlank()) {
            if (old.phone != new.phone && new.phone.isNotBlank()) {
                change("ha cambiado de número de teléfono", Category.CONTACT)
            }
            if (old.homeAddress != new.homeAddress && new.homeAddress.isNotBlank()) {
                change("se ha mudado", Category.HOME)
            }
            if (old.job != new.job && new.job.isNotBlank()) change("ahora trabaja como ${new.job}", Category.WORK)
            if (old.workAddress != new.workAddress && new.workAddress.isNotBlank()) {
                change("ha cambiado de lugar de trabajo", Category.WORK)
            }
            if (old.relationship != new.relationship || old.partnerName != new.partnerName) {
                when {
                    new.partnerName.isNotBlank() -> change("ahora está con ${new.partnerName}", Category.PARTNER)

                    new.relationship != Relationship.UNDISCLOSED ->
                        change("ha actualizado su situación sentimental", Category.PARTNER)
                }
            }
            val oldPets = old.pets.map { it.name.lowercase() }.toSet()
            new.pets
                .filter { it.name.isNotBlank() && it.name.lowercase() !in oldPets }
                .forEach { change("tiene una nueva mascota: ${it.name}", Category.PETS) }
            if (old.status != new.status && new.status.isNotBlank()) change("“${new.status}”", null)
            if (old.birthday.isBlank() && new.birthday.isNotBlank()) {
                change("ha añadido su cumpleaños", Category.BIRTHDAY)
            }
        }

        val previous = old?.dailyMedia.orEmpty().map { it.day to it.title.trim().lowercase() }.toSet()
        new.dailyMedia
            .filter { it.title.isNotBlank() && (it.day to it.title.trim().lowercase()) !in previous }
            .forEach { item ->
                events += FeedEvent(
                    ownerUid = new.uid,
                    ownerName = name,
                    kind = FeedEvent.Kind.MEDIA,
                    text = "${item.type.verb} ${item.title.trim()}",
                    media = item,
                    at = at,
                    category = Category.TASTES.id,
                )
            }
        return events
    }
}
