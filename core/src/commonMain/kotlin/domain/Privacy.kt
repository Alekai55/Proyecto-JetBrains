package com.circulo.domain

import kotlinx.serialization.Serializable

/** Ajustes de privacidad del dueño (`users/{uid}/private/privacy`, solo los lee él). */
@Serializable
data class PrivacySettings(
    val defaultCategories: List<String> = listOf(Category.CONTACT.id),
    /** Uid del contacto → (id de categoría → `true` permitir / `false` ocultar). Sin entrada: hereda. */
    val overrides: Map<String, Map<String, Boolean>> = emptyMap(),
) {
    fun overrideFor(contact: String, category: Category): Boolean? = overrides[contact]?.get(category.id)

    fun withOverride(contact: String, category: Category, value: Boolean?): PrivacySettings {
        val forContact = overrides[contact].orEmpty().toMutableMap()
        if (value == null) forContact.remove(category.id) else forContact[category.id] = value
        val all = overrides.toMutableMap()
        if (forContact.isEmpty()) all.remove(contact) else all[contact] = forContact
        return copy(overrides = all)
    }
}

/** De dónde sale el permiso de una categoría para un contacto, para explicarlo en la interfaz. */
sealed interface AccessSource {
    data class Override(val allowed: Boolean) : AccessSource

    /** Círculos que conceden la categoría; vacía si ninguno la concede. */
    data class Circles(val circles: List<PrivateCircle>) : AccessSource

    data object Default : AccessSource
}

data class Access(val allowed: Boolean, val source: AccessSource)

/**
 * Decide qué ve cada contacto, de más a menos prioridad:
 * 1. Su excepción individual (permitir u ocultar).
 * 2. La unión de las categorías de todos sus círculos: gana el más generoso.
 * 3. Si no está en ningún círculo, [PrivacySettings.defaultCategories].
 */
object PrivacyResolver {
    fun circlesOf(contact: String, circles: List<PrivateCircle>): List<PrivateCircle> =
        circles.filter { contact in it.memberIds }

    fun access(
        contact: String,
        category: Category,
        circles: List<PrivateCircle>,
        privacy: PrivacySettings,
    ): Access {
        privacy.overrideFor(contact, category)?.let { return Access(it, AccessSource.Override(it)) }
        val own = circlesOf(contact, circles)
        if (own.isEmpty()) return Access(category.id in privacy.defaultCategories, AccessSource.Default)
        val granting = own.filter { category.id in it.categories }
        return Access(granting.isNotEmpty(), AccessSource.Circles(granting))
    }

    fun categoriesFor(contact: String, circles: List<PrivateCircle>, privacy: PrivacySettings): Set<Category> =
        Category.entries.filterTo(mutableSetOf()) { access(contact, it, circles, privacy).allowed }

    /** Lectores de cada categoría, ordenados para poder comparar y no escribir de más. */
    fun readers(
        contacts: List<String>,
        circles: List<PrivateCircle>,
        privacy: PrivacySettings,
    ): Map<Category, List<String>> = Category.entries.associateWith { category ->
        contacts.filter { access(it, category, circles, privacy).allowed }.sorted()
    }
}
