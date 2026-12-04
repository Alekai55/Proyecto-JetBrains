package com.circulo.ui.components

import androidx.compose.runtime.Composable

/** Devuelve una función que copia un texto al portapapeles de la plataforma. */
@Composable
expect fun rememberCopyText(): (String) -> Unit
