package com.circulo.data

import com.circulo.domain.UserProfile
import com.russhwolf.settings.Settings
import kotlinx.serialization.json.Json

/**
 * Último perfil propio que se vio, guardado en el dispositivo. Al abrir la app sirve para
 * enseñar la interfaz en cuanto se sabe quién ha iniciado sesión, sin esperar a Firestore.
 * Solo vale para la misma cuenta y se borra al cerrar sesión.
 */
class ProfileCache(private val settings: Settings = Settings()) {
    private val json = Json { ignoreUnknownKeys = true }

    fun read(uid: String): UserProfile? {
        // El uid no forma parte del JSON del perfil, así que se guarda aparte.
        if (settings.getStringOrNull(UID_KEY) != uid) return null
        val stored = settings.getStringOrNull(KEY) ?: return null
        return runCatching { json.decodeFromString(UserProfile.serializer(), stored) }.getOrNull()?.copy(uid = uid)
    }

    fun write(profile: UserProfile) {
        settings.putString(UID_KEY, profile.uid)
        settings.putString(KEY, json.encodeToString(UserProfile.serializer(), profile))
    }

    fun clear() {
        settings.remove(UID_KEY)
        settings.remove(KEY)
    }

    private companion object {
        const val KEY = "my_profile"
        const val UID_KEY = "my_profile_uid"
    }
}
