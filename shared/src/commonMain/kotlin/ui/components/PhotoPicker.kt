package com.circulo.ui.components

import androidx.compose.runtime.Composable

/** Lado máximo, en píxeles, de las fotos que se guardan (perfil y círculos). */
const val PHOTO_MAX_SIDE = 256

/** Calidad JPEG con la que se comprimen las fotos, de 0 a 100. */
const val PHOTO_JPEG_QUALITY = 80

/** Selector de fotos del sistema. */
interface PhotoPicker {
    /** `false` si esta plataforma aún no tiene selector: la interfaz muestra "Próximamente". */
    val isAvailable: Boolean

    fun launch()
}

/**
 * Selector de fotos de la plataforma. [onPicked] recibe la foto ya recortada a
 * [PHOTO_MAX_SIDE] px como JPEG en Base64, lista para guardar en el perfil o en un círculo.
 */
@Composable
expect fun rememberPhotoPicker(onPicked: (String) -> Unit): PhotoPicker
