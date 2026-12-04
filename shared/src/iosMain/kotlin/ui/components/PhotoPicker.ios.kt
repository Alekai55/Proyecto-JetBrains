package com.circulo.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

/**
 * iOS: de momento sin selector. La versión con `PHPickerViewController` queda pendiente hasta
 * poder probarla en un Mac; mientras, la interfaz muestra "Próximamente".
 */
@Composable
actual fun rememberPhotoPicker(onPicked: (String) -> Unit): PhotoPicker = remember {
    object : PhotoPicker {
        override val isAvailable = false

        override fun launch() = Unit
    }
}
