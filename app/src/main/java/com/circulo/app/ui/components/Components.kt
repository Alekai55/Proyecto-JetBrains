package com.circulo.app.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.circulo.app.util.Images
import com.circulo.app.util.initials
import kotlin.math.absoluteValue

private val avatarColors = listOf(
    Color(0xFF5B5BD6), Color(0xFF1E88B5), Color(0xFF2E7D4F), Color(0xFFE0663A),
    Color(0xFFC2185B), Color(0xFF8E5BD6), Color(0xFF00897B), Color(0xFFB08900),
)

@Composable
fun Avatar(photo: String, name: String, size: Dp = 48.dp, modifier: Modifier = Modifier) {
    val bmp = remember(photo) { Images.decode(photo)?.asImageBitmap() }
    if (bmp != null) {
        Image(bmp, name, modifier.size(size).clip(CircleShape), contentScale = ContentScale.Crop)
    } else {
        Box(
            modifier.size(size).clip(CircleShape).background(avatarColors[name.hashCode().absoluteValue % avatarColors.size]),
            contentAlignment = Alignment.Center,
        ) {
            Text(initials(name), color = Color.White, fontWeight = FontWeight.Bold, fontSize = with(LocalDensity.current) { (size * 0.38f).toSp() })
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackTopBar(title: String, onBack: () -> Unit, actions: @Composable RowScope.() -> Unit = {}) {
    CenterAlignedTopAppBar(
        title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Atrás") } },
        actions = actions,
    )
}

@Composable
fun SectionCard(title: String? = null, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    ElevatedCard(modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
        Column(Modifier.padding(vertical = 8.dp)) {
            if (title != null) {
                Text(
                    title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
            content()
        }
    }
}

/** Fila de dato; si tiene onClick se muestra como acción (llamar, abrir mapa...). */
@Composable
fun InfoRow(
    icon: ImageVector,
    label: String,
    value: String,
    onClick: (() -> Unit)? = null,
    trailing: @Composable (() -> Unit)? = null,
) {
    if (value.isBlank()) return
    Row(
        Modifier.fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                value, style = MaterialTheme.typography.bodyLarge,
                color = if (onClick != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            )
        }
        trailing?.invoke()
    }
}

@Composable
fun EmptyState(emoji: String, title: String, subtitle: String, action: (@Composable () -> Unit)? = null) {
    Column(
        Modifier.fillMaxWidth().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(emoji, fontSize = 56.sp)
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        action?.invoke()
    }
}

/** Pila de avatares superpuestos. */
@Composable
fun AvatarStack(people: List<Pair<String, String>>, size: Dp = 28.dp, max: Int = 4) {
    Row(horizontalArrangement = Arrangement.spacedBy((-8).dp)) {
        people.take(max).forEach { (photo, name) ->
            Avatar(photo, name, size, Modifier.background(MaterialTheme.colorScheme.surface, CircleShape).padding(2.dp))
        }
        if (people.size > max) {
            Box(
                Modifier.size(size).clip(CircleShape).background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center,
            ) { Text("+${people.size - max}", style = MaterialTheme.typography.labelSmall) }
        }
    }
}
