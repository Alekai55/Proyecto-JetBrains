package com.circulo.app.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * Estados predefinidos. Se guardan como texto en el perfil ("📚 Estudiando"), así que los perfiles
 * antiguos con estado libre siguen funcionando y aparecen como "Otro".
 */
val StatusPresets = listOf(
    "🟢 Libre",
    "⛔ Ocupado",
    "💼 Trabajando",
    "📚 Estudiando",
    "💼📚 Trabajando y estudiando",
    "🏖️ De vacaciones",
    "✈️ De viaje",
    "🏋️ Entrenando",
    "🤒 De baja",
    "🌙 Descansando",
)

/** Selector de estado: sin estado, uno predefinido u otro escrito a mano. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StatusPicker(status: String, onChange: (String) -> Unit) {
    val custom = status.isNotBlank() && status !in StatusPresets
    var writing by remember { mutableStateOf(custom) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Estado", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            FilterChip(
                selected = status.isBlank() && !writing,
                onClick = { writing = false; onChange("") },
                label = { Text("Sin estado") },
            )
            StatusPresets.forEach { s ->
                FilterChip(selected = status == s, onClick = { writing = false; onChange(s) }, label = { Text(s) })
            }
            FilterChip(
                selected = writing,
                onClick = { writing = true; if (!custom) onChange("") },
                label = { Text("✏️ Otro") },
            )
        }
        if (writing) OutlinedTextField(
            value = status,
            onValueChange = { onChange(it.take(60)) },
            label = { Text("Escribe tu estado") },
            placeholder = { Text("En Asturias hasta el lunes 🏔️") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
