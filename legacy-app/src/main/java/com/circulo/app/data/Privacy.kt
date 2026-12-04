package com.circulo.app.data

/**
 * Privacidad por categorías.
 *
 * Cada categoría se guarda en su propio documento `users/{uid}/fields/{id}` con la lista `readers`
 * de quién puede leerlo (Firestore solo controla acceso por documento, no por campo).
 * Lo "Básico" (nombre, alias, foto, estado) vive en `users/{uid}` y lo ven todos los contactos.
 *
 * Resolución de permisos para un contacto (de más a menos prioridad):
 *  1. Excepción individual (permitir / denegar).
 *  2. Unión de las categorías de todos sus círculos (gana el más generoso).
 *  3. Si no está en ningún círculo → [PrivacySettings.defaultCategories].
 */
enum class Category(val id: String, val label: String, val emoji: String) {
    CONTACT("contact", "Contacto", "📞"),
    BIRTHDAY("birthday", "Cumpleaños", "🎂"),
    HOME("home", "Hogar", "🏠"),
    WORK("work", "Trabajo", "💼"),
    PARTNER("partner", "Pareja", "❤️"),
    PETS("pets", "Mascotas", "🐾"),
    TASTES("tastes", "Gustos", "🎬");

    /** Campos del perfil que van en el documento de esta categoría. */
    fun project(p: UserProfile): Map<String, Any> = when (this) {
        CONTACT -> mapOf("phone" to p.phone, "email" to p.email, "socials" to p.socials)
        BIRTHDAY -> mapOf("birthday" to p.birthday)
        HOME -> mapOf("homeAddress" to p.homeAddress)
        WORK -> mapOf("job" to p.job, "workSchedule" to p.workSchedule, "workAddress" to p.workAddress)
        PARTNER -> mapOf("relationship" to p.relationship, "partnerName" to p.partnerName)
        PETS -> mapOf("pets" to p.pets)
        TASTES -> mapOf(
            "hobbies" to p.hobbies, "foodNotes" to p.foodNotes, "giftIdeas" to p.giftIdeas,
            "weeklyMedia" to p.weeklyMedia, "mediaWeek" to p.mediaWeek,
        )
    }

    /** Copia en [base] los campos de esta categoría tomados de [part] (perfil parcial leído de Firestore). */
    fun merge(base: UserProfile, part: UserProfile): UserProfile = when (this) {
        CONTACT -> base.copy(phone = part.phone, email = part.email, socials = part.socials)
        BIRTHDAY -> base.copy(birthday = part.birthday)
        HOME -> base.copy(homeAddress = part.homeAddress)
        WORK -> base.copy(job = part.job, workSchedule = part.workSchedule, workAddress = part.workAddress)
        PARTNER -> base.copy(relationship = part.relationship, partnerName = part.partnerName)
        PETS -> base.copy(pets = part.pets)
        TASTES -> base.copy(
            hobbies = part.hobbies, foodNotes = part.foodNotes, giftIdeas = part.giftIdeas,
            weeklyMedia = part.weeklyMedia, mediaWeek = part.mediaWeek,
        )
    }

    companion object {
        fun of(id: String?) = entries.firstOrNull { it.id == id }
        val ALL_IDS = entries.map { it.id }
    }
}

/** Solo lo básico: lo que va en `users/{uid}` y ve cualquier contacto. */
fun UserProfile.basicOnly() = UserProfile(
    uid = uid, firstName = firstName, lastName = lastName, alias = alias,
    status = status, photo = photo, shareCode = shareCode, updatedAt = updatedAt,
)

/** Perfil tal y como lo ve alguien con acceso a [cats]. */
fun UserProfile.visibleTo(cats: Set<Category>): UserProfile =
    cats.fold(basicOnly()) { acc, c -> c.merge(acc, this) }

/** Plantillas al crear un círculo. */
enum class CircleTemplate(val label: String, val emoji: String, val description: String, val categories: Set<Category>) {
    FAMILY("Familia", "👨‍👩‍👧", "Lo ven todo", Category.entries.toSet()),
    CLOSE("Amigos cercanos", "🤝", "Todo menos tu casa", Category.entries.toSet() - Category.HOME),
    WORK("Trabajo", "💼", "Contacto, trabajo y cumpleaños", setOf(Category.CONTACT, Category.WORK, Category.BIRTHDAY)),
    ACQUAINTANCES("Conocidos", "👋", "Solo lo básico", emptySet()),
}

/** Ajustes de privacidad del dueño (`users/{uid}/private/privacy`, solo él lo lee). */
data class PrivacySettings(
    val defaultCategories: List<String> = listOf(Category.CONTACT.id),
    /** contactUid → (categoryId → true permitir / false denegar). Sin entrada = heredar. */
    val overrides: Map<String, Map<String, Boolean>> = emptyMap(),
) {
    fun override(contact: String, c: Category): Boolean? = overrides[contact]?.get(c.id)

    fun withOverride(contact: String, c: Category, value: Boolean?): PrivacySettings {
        val cur = overrides[contact].orEmpty().toMutableMap()
        if (value == null) cur.remove(c.id) else cur[c.id] = value
        val all = overrides.toMutableMap()
        if (cur.isEmpty()) all.remove(contact) else all[contact] = cur
        return copy(overrides = all)
    }
}

/** De dónde sale el permiso de una categoría para un contacto (para mostrarlo en la UI). */
sealed interface AccessSource {
    data class Override(val allowed: Boolean) : AccessSource
    data class Circles(val groups: List<ContactGroup>) : AccessSource // vacía = ningún círculo la permite
    data object Default : AccessSource
}

data class Access(val allowed: Boolean, val source: AccessSource)

object PrivacyResolver {
    fun groupsOf(contact: String, groups: List<ContactGroup>) = groups.filter { contact in it.memberIds }

    fun access(contact: String, c: Category, groups: List<ContactGroup>, privacy: PrivacySettings): Access {
        privacy.override(contact, c)?.let { return Access(it, AccessSource.Override(it)) }
        val mine = groupsOf(contact, groups)
        if (mine.isEmpty()) return Access(c.id in privacy.defaultCategories, AccessSource.Default)
        val granting = mine.filter { c.id in it.categories }
        return Access(granting.isNotEmpty(), AccessSource.Circles(granting))
    }

    fun categoriesFor(contact: String, groups: List<ContactGroup>, privacy: PrivacySettings): Set<Category> =
        Category.entries.filter { access(contact, it, groups, privacy).allowed }.toSet()

    /** Lectores de cada categoría (ordenados, para comparar sin escrituras innecesarias). */
    fun readers(contacts: List<String>, groups: List<ContactGroup>, privacy: PrivacySettings): Map<Category, List<String>> =
        Category.entries.associateWith { c ->
            contacts.filter { access(it, c, groups, privacy).allowed }.sorted()
        }
}
