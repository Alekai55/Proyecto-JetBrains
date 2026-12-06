package com.circulo.ui.components

import androidx.compose.runtime.Composable
import com.circulo.data.DeviceContact

/** Acceso a la agenda del móvil. */
interface DeviceContactsState {
    /** `false` si esta plataforma aún no sabe leer la agenda. */
    val isAvailable: Boolean

    /** `true` cuando el usuario ya ha dado permiso para leer sus contactos. */
    val hasAccess: Boolean

    /** Contactos de la agenda; vacía mientras no haya permiso. */
    val contacts: List<DeviceContact>

    /** Pide el permiso al sistema (o vuelve a leer la agenda si ya lo hay). */
    fun requestAccess()
}

/** Agenda del móvil de la plataforma, que se vuelve a leer al conceder el permiso. */
@Composable
expect fun rememberDeviceContacts(): DeviceContactsState

/** Abre el menú de compartir del sistema con un texto. */
@Composable
expect fun rememberShareText(): (String) -> Unit
