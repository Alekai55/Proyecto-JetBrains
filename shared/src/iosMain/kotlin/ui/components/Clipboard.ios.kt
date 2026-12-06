package com.circulo.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import platform.UIKit.UIPasteboard

/** iOS: se escribe directamente en el portapapeles general del sistema. */
@Composable
actual fun rememberCopyText(): (String) -> Unit = remember {
    { text -> UIPasteboard.generalPasteboard.string = text }
}
