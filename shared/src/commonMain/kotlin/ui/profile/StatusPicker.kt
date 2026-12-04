package com.circulo.ui.profile

import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.circulo.ui.components.Eyebrow
import com.circulo.ui.components.InkTextField

/** Estados predefinidos. Se guardan como texto, así que un estado libre sigue funcionando. */
val PresetStatuses = listOf(
    "Libre",
    "Ocupado",
    "Trabajando",
    "Estudiando",
    "Trabajando y estudiando",
    "De vacaciones",
    "De viaje",
    "Entrenando",
    "De baja",
    "Descansando",
)

private const val MAX_STATUS = 60

/** Etiquetas con los estados habituales y la opción de escribir uno propio. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StatusPicker(status: String, onChange: (String) -> Unit) {
    val isCustom = status.isNotBlank() && status !in PresetStatuses
    var writing by remember { mutableStateOf(isCustom) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Eyebrow("Estado")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            StatusTag("Sin estado", status.isBlank() && !writing) {
                writing = false
                onChange("")
            }
            PresetStatuses.forEach { preset ->
                StatusTag(preset, preset == status && !writing) {
                    writing = false
                    onChange(preset)
                }
            }
            StatusTag("Otro…", writing) {
                writing = true
                if (!isCustom) onChange("")
            }
        }
        if (writing) InkTextField(status, { onChange(it.take(MAX_STATUS)) }, "Escribe tu estado")
    }
}

@Composable
private fun StatusTag(text: String, selected: Boolean, onClick: () -> Unit) {
    val ink = MaterialTheme.colorScheme.onBackground
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = if (selected) MaterialTheme.colorScheme.background else ink,
        modifier = Modifier
            .background(if (selected) ink else Color.Transparent, MaterialTheme.shapes.large)
            .border(1.dp, ink, MaterialTheme.shapes.large)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
    )
}
