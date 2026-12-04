package com.circulo.ui

import kotlinx.serialization.Serializable

/** Destinos de navegación tipados. Las pestañas viven dentro de [Home]. */
object Routes {
    @Serializable
    data object Home

    @Serializable
    data class Contact(val uid: String)

    @Serializable
    data object AddContact

    @Serializable
    data class SharedCircle(val id: String)

    @Serializable
    data class PrivateCircle(val id: String)

    @Serializable
    data class CreateCircle(val shared: Boolean)

    @Serializable
    data object EditProfile

    @Serializable
    data class PreviewAs(val uid: String)

    @Serializable
    data object MyDay

    @Serializable
    data object Onboarding
}

/** Pestañas de la barra inferior, de izquierda a derecha. Círculos va en el centro. */
enum class Tab(val label: String) {
    NEWS("Novedades"),
    CONTACTS("Contactos"),
    CIRCLES("Círculos"),
    ME("Yo"),
    SETTINGS("Ajustes"),
}
