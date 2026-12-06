package com.circulo.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.circulo.domain.UserProfile
import com.circulo.ui.util.initialsOf
import org.jetbrains.compose.resources.decodeToImageBitmap
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

/** Decodifica una foto JPEG en Base64; `null` si está vacía o no es válida. */
@OptIn(ExperimentalEncodingApi::class)
fun decodePhoto(base64: String): ImageBitmap? {
    if (base64.isBlank()) return null
    return runCatching { Base64.decode(base64.trim()).decodeToImageBitmap() }.getOrNull()
}

/**
 * Avatar de una persona. Las iniciales salen siempre de su nombre real (o del apodo si no lo
 * hay), para que la misma persona tenga el mismo monograma en todas las pantallas.
 */
@Composable
fun Avatar(profile: UserProfile, size: Dp, modifier: Modifier = Modifier) {
    Avatar(profile.photo, profile.fullName.ifBlank { profile.displayName }, size, modifier)
}

/**
 * Foto redonda con un borde de tinta. Sin foto se dibuja un monograma con las iniciales en la
 * tipografía de titulares, como un sello sobre papel.
 */
@Composable
fun Avatar(photo: String, name: String, size: Dp, modifier: Modifier = Modifier) {
    val bitmap = remember(photo) { decodePhoto(photo) }
    val ink = MaterialTheme.colorScheme.onBackground
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(1.dp, ink.copy(alpha = 0.6f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap != null) {
            Image(bitmap, contentDescription = name, contentScale = ContentScale.Crop, modifier = Modifier.size(size))
        } else {
            val fontSize = with(LocalDensity.current) { (size * 0.38f).toSp() }
            Text(
                text = initialsOf(name),
                style = MaterialTheme.typography.titleLarge.copy(fontSize = fontSize, lineHeight = fontSize),
                color = ink,
            )
        }
    }
}
