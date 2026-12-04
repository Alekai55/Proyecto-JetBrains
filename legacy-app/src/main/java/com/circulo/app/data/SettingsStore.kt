package com.circulo.app.data

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** Cómo se muestran los círculos en Mis Círculos. */
enum class CirclesView(val label: String) { DIAL("Dial"), GRID("Tarjetas"), LIST("Lista") }

enum class ThemeMode(val label: String) { SYSTEM("Sistema"), LIGHT("Claro"), DARK("Oscuro") }

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = false,
    val accent: Int = 0,          // índice en Palettes
    val fontScale: Float = 1f,
    val notifyChanges: Boolean = true,
    val notifyMedia: Boolean = true,
    val notifyBirthdays: Boolean = true,
    val weeklyReminder: Boolean = true,
    val showNavLabels: Boolean = true,
    val circlesView: CirclesView = CirclesView.DIAL,
    /** Contactos: true = apodo/alias, false = nombre real. */
    val contactsByAlias: Boolean = true,
    val onboardingDone: Boolean = false,
)

private val Context.dataStore by preferencesDataStore("settings")

class SettingsStore(private val context: Context) {
    private object K {
        val theme = stringPreferencesKey("theme")
        val dynamic = booleanPreferencesKey("dynamic")
        val accent = intPreferencesKey("accent")
        val font = floatPreferencesKey("font")
        val nChanges = booleanPreferencesKey("n_changes")
        val nMedia = booleanPreferencesKey("n_media")
        val nBirth = booleanPreferencesKey("n_birth")
        val weekly = booleanPreferencesKey("weekly")
        val navLabels = booleanPreferencesKey("nav_labels")
        val circlesView = stringPreferencesKey("circles_view")
        val byAlias = booleanPreferencesKey("contacts_by_alias")
        val onboarding = booleanPreferencesKey("onboarding_done")
        val lastCheck = longPreferencesKey("last_check")
        val lastBirthdayDay = stringPreferencesKey("last_bday_day")
    }

    val settings: Flow<AppSettings> = context.dataStore.data.map { p ->
        AppSettings(
            themeMode = runCatching { ThemeMode.valueOf(p[K.theme] ?: "") }.getOrDefault(ThemeMode.SYSTEM),
            dynamicColor = p[K.dynamic] ?: false,
            accent = p[K.accent] ?: 0,
            fontScale = p[K.font] ?: 1f,
            notifyChanges = p[K.nChanges] ?: true,
            notifyMedia = p[K.nMedia] ?: true,
            notifyBirthdays = p[K.nBirth] ?: true,
            weeklyReminder = p[K.weekly] ?: true,
            showNavLabels = p[K.navLabels] ?: true,
            contactsByAlias = p[K.byAlias] ?: true,
            onboardingDone = p[K.onboarding] ?: false,
            circlesView = runCatching { CirclesView.valueOf(p[K.circlesView] ?: "") }.getOrDefault(CirclesView.DIAL),
        )
    }

    suspend fun update(block: (AppSettings) -> AppSettings) {
        val new = block(settings.first())
        context.dataStore.edit { p ->
            p[K.theme] = new.themeMode.name
            p[K.dynamic] = new.dynamicColor
            p[K.accent] = new.accent
            p[K.font] = new.fontScale
            p[K.nChanges] = new.notifyChanges
            p[K.nMedia] = new.notifyMedia
            p[K.nBirth] = new.notifyBirthdays
            p[K.weekly] = new.weeklyReminder
            p[K.navLabels] = new.showNavLabels
            p[K.circlesView] = new.circlesView.name
            p[K.byAlias] = new.contactsByAlias
            p[K.onboarding] = new.onboardingDone
        }
    }

    suspend fun lastCheck(): Long = context.dataStore.data.first()[K.lastCheck] ?: 0L
    suspend fun setLastCheck(v: Long) = context.dataStore.edit { it[K.lastCheck] = v }
    suspend fun lastBirthdayDay(): String = context.dataStore.data.first()[K.lastBirthdayDay] ?: ""
    suspend fun setLastBirthdayDay(v: String) = context.dataStore.edit { it[K.lastBirthdayDay] = v }
}
