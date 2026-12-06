package com.circulo.data

import kotlinx.serialization.Serializable

/** Cómo se muestran los círculos en Mis Círculos. */
@Serializable
enum class CirclesView(val label: String) {
    DIAL("Dial"),
    CARDS("Tarjetas"),
    LIST("Lista"),
}

@Serializable
enum class ThemeMode(val label: String) {
    SYSTEM("Sistema"),
    LIGHT("Claro"),
    DARK("Oscuro"),
}

/** Preferencias de la interfaz; [SettingsStore] las guarda en el dispositivo. */
@Serializable
data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val circlesView: CirclesView = CirclesView.DIAL,
    /** Contactos: `true` muestra el apodo y `false`, el nombre real. */
    val contactsByAlias: Boolean = true,
    val showTabLabels: Boolean = true,
    val notifyChanges: Boolean = true,
    val notifyMedia: Boolean = true,
    val notifyBirthdays: Boolean = true,
    val dailyReminder: Boolean = true,
    /** Contactos: mezcla la agenda del móvil con los contactos de Círculo. */
    val showDeviceContacts: Boolean = true,
    val onboardingDone: Boolean = false,
)
