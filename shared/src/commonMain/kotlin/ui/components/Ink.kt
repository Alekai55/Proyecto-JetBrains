package com.circulo.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Línea de tinta de 1 dp que separa bloques, como en un cuaderno. */
@Composable
fun Rule(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(1.dp).background(MaterialTheme.colorScheme.outlineVariant))
}

/** Rótulo pequeño en mayúsculas espaciadas sobre cada bloque. */
@Composable
fun Eyebrow(text: String, modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    Text(text.uppercase(), style = MaterialTheme.typography.labelMedium, color = color, modifier = modifier)
}

/** Cabecera de pantalla: rótulo, título grande en tipografía de titulares y acciones a la derecha. */
@Composable
fun ScreenHeader(
    eyebrow: String,
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Column(modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 16.dp, bottom = 12.dp)) {
        // Altura fija de la fila aunque no haya botones: el rótulo queda igual en todas las pantallas.
        Row(Modifier.heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
            if (onBack != null) {
                InkIconButton(InkIcon.BACK, "Volver", onClick = onBack)
                Spacer(Modifier.width(4.dp))
            }
            Eyebrow(eyebrow, Modifier.weight(1f))
            actions()
        }
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 4.dp, end = 8.dp),
        )
    }
}

/** Botón redondo con un icono de trazo; 48 dp de zona táctil. */
@Composable
fun InkIconButton(
    icon: InkIcon,
    contentDescription: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tint: Color = LocalContentColor.current,
    onClick: () -> Unit,
) {
    Box(
        modifier
            .size(44.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        InkGlyph(icon, contentDescription, tint = if (enabled) tint else tint.copy(alpha = 0.3f))
    }
}

enum class InkButtonStyle { FILLED, OUTLINED, TEXT }

/** Botón de la app: tinta sólida, contorno de 1 dp o solo texto. Sin sombras ni elevación. */
@Composable
fun InkButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: InkButtonStyle = InkButtonStyle.FILLED,
    icon: InkIcon? = null,
    enabled: Boolean = true,
    color: Color = MaterialTheme.colorScheme.onBackground,
) {
    val shape = MaterialTheme.shapes.small
    // Sin relleno en OUTLINED y TEXT: `Color.Transparent.copy(alpha = …)` sería negro translúcido.
    val background = when {
        style != InkButtonStyle.FILLED -> Color.Transparent
        enabled -> color
        else -> color.copy(alpha = 0.3f)
    }
    val border = if (enabled) color else color.copy(alpha = 0.3f)
    val content = when (style) {
        InkButtonStyle.FILLED -> MaterialTheme.colorScheme.background
        else -> color
    }
    Row(
        modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(shape)
            .background(background, shape)
            .then(if (style == InkButtonStyle.OUTLINED) Modifier.border(1.dp, border, shape) else Modifier)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val tint = if (enabled) content else content.copy(alpha = 0.5f)
        if (icon != null) {
            InkGlyph(icon, null, size = 18.dp, tint = tint)
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = MaterialTheme.typography.titleMedium, color = tint, textAlign = TextAlign.Center)
    }
}

/** Bloque con contorno fino y un rótulo; sustituye a las tarjetas con sombra. */
@Composable
fun InkSection(
    title: String?,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium)
            .padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (title != null) Eyebrow(title)
        content()
    }
}

/** Fila de dato: etiqueta pequeña y valor. Si se puede tocar, lleva una flecha. */
@Composable
fun InfoRow(label: String, value: String, modifier: Modifier = Modifier, icon: InkIcon? = null, onClick: (() -> Unit)? = null) {
    if (value.isBlank()) return
    Row(
        modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            InkGlyph(icon, null, size = 20.dp, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(14.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.bodyLarge)
        }
        if (onClick != null) InkGlyph(InkIcon.CHEVRON, null, size = 18.dp, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Fila de lista con contenido a la izquierda, título, subtítulo y algo al final. */
@Composable
fun InkListRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    horizontalPadding: Dp = 0.dp,
    onClick: (() -> Unit)? = null,
) {
    Row(
        modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .defaultMinSize(minHeight = 56.dp)
            .padding(horizontal = horizontalPadding, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leading != null) {
            leading()
            Spacer(Modifier.width(14.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (!subtitle.isNullOrBlank()) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(8.dp))
            trailing()
        }
    }
}

/** Selector de varias opciones en una fila, con la elegida rellena en tinta. */
@Composable
fun <T> InkChoice(
    options: List<Pair<String, T>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = MaterialTheme.shapes.small
    val ink = MaterialTheme.colorScheme.onBackground
    Row(modifier.fillMaxWidth().border(1.dp, ink, shape).clip(shape)) {
        options.forEachIndexed { index, (label, value) ->
            val isSelected = value == selected
            if (index > 0) Box(Modifier.width(1.dp).height(40.dp).background(ink))
            Box(
                Modifier
                    .weight(1f)
                    .height(40.dp)
                    .background(if (isSelected) ink else Color.Transparent)
                    .clickable(role = Role.RadioButton) { onSelect(value) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (isSelected) MaterialTheme.colorScheme.background else ink,
                    maxLines = 1,
                )
            }
        }
    }
}

/** Interruptor propio: un aro que se rellena, en lugar del switch de Material. */
@Composable
fun InkCheck(checked: Boolean, modifier: Modifier = Modifier) {
    val ink = MaterialTheme.colorScheme.onBackground
    Box(
        modifier
            .size(26.dp)
            .border(1.dp, ink, CircleShape)
            .padding(4.dp)
            .background(if (checked) MaterialTheme.colorScheme.primary else Color.Transparent, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (checked) InkGlyph(InkIcon.CHECK, null, size = 14.dp, tint = MaterialTheme.colorScheme.onPrimary)
    }
}

/** Fila con un texto y un [InkCheck] que se marca al tocarla. */
@Composable
fun CheckRow(title: String, checked: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier, subtitle: String? = null) {
    InkListRow(
        title = title,
        subtitle = subtitle,
        modifier = modifier,
        trailing = { InkCheck(checked) },
        onClick = onToggle,
    )
}

/** Campo de texto con contorno fino y los colores del tema. */
@Composable
fun InkTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    keyboardType: KeyboardType = KeyboardType.Text,
    leading: InkIcon? = null,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = singleLine,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        leadingIcon = leading?.let { icon -> { InkGlyph(icon, null, size = 20.dp) } },
        shape = MaterialTheme.shapes.small,
        colors = inkFieldColors(),
        modifier = modifier.fillMaxWidth(),
    )
}

/** Campo de contraseña con la API segura de texto: oculta los caracteres y no se puede copiar. */
@Composable
fun InkPasswordField(onValueChange: (String) -> Unit, label: String, modifier: Modifier = Modifier) {
    val state = rememberTextFieldState()
    LaunchedEffect(state) {
        snapshotFlow { state.text.toString() }.collect(onValueChange)
    }
    OutlinedSecureTextField(
        state = state,
        label = { Text(label) },
        leadingIcon = { InkGlyph(InkIcon.LOCK, null, size = 20.dp) },
        shape = MaterialTheme.shapes.small,
        colors = inkFieldColors(),
        modifier = modifier.fillMaxWidth(),
    )
}

@Composable
private fun inkFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = MaterialTheme.colorScheme.onBackground,
    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
    focusedLabelColor = MaterialTheme.colorScheme.onBackground,
    cursorColor = MaterialTheme.colorScheme.primary,
)

/** Mensaje para listas vacías, con una órbita sin puntos en lugar de un emoji. */
@Composable
fun EmptyState(title: String, text: String, modifier: Modifier = Modifier, action: (@Composable () -> Unit)? = null) {
    Column(
        modifier.fillMaxWidth().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Orbit(
            rings = listOf(OrbitRing(members = 0, color = MaterialTheme.colorScheme.primary, isPrivate = true)),
            modifier = Modifier.size(56.dp),
        )
        Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Text(
            text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        action?.invoke()
    }
}

/** Contenido con el color de tinta suave, para textos secundarios en bloque. */
@Composable
fun Muted(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurfaceVariant, content = content)
}
