package com.circulo.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.circulo.data.DeviceContact

// TODO(ios): leer la agenda con CNContactStore y pedir permiso con requestAccessForEntityType.
@Composable
actual fun rememberDeviceContacts(): DeviceContactsState = remember {
    object : DeviceContactsState {
        override val isAvailable = false
        override val hasAccess = false
        override val contacts = emptyList<DeviceContact>()

        override fun requestAccess() = Unit
    }
}

// TODO(ios): compartir con UIActivityViewController.
@Composable
actual fun rememberShareText(): (String) -> Unit = remember { { _: String -> } }
