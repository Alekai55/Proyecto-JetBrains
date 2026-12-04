package com.circulo.ui

/** Cómo se muestran los círculos en Mis Círculos. */
enum class CirclesView(val label: String) {
    DIAL("Dial"),
    CARDS("Tarjetas"),
    LIST("Lista"),
}

enum class ThemeMode(val label: String) {
    SYSTEM("Sistema"),
    LIGHT("Claro"),
    DARK("Oscuro"),
}

/** Preferencias de la interfaz. De momento viven en memoria (ver informe: falta persistirlas). */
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
    val onboardingDone: Boolean = false,
)
