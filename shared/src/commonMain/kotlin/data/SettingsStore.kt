package com.circulo.data

import com.russhwolf.settings.Settings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.serialization.json.Json

/**
 * Guarda [AppSettings] en el dispositivo como JSON: `SharedPreferences` en Android y
 * `NSUserDefaults` en iOS, mediante multiplatform-settings.
 */
class SettingsStore(private val settings: Settings = Settings()) {
    private val json = Json { ignoreUnknownKeys = true }

    private val state = MutableStateFlow(read())
    val appSettings: StateFlow<AppSettings> = state.asStateFlow()

    fun update(block: (AppSettings) -> AppSettings) {
        val updated = state.updateAndGet(block)
        settings.putString(KEY, json.encodeToString(AppSettings.serializer(), updated))
    }

    private fun read(): AppSettings {
        val stored = settings.getStringOrNull(KEY) ?: return AppSettings()
        return runCatching { json.decodeFromString(AppSettings.serializer(), stored) }.getOrDefault(AppSettings())
    }

    private companion object {
        const val KEY = "app_settings"
    }
}
