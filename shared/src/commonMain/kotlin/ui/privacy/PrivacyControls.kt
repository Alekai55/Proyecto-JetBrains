package com.circulo.ui.privacy

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.circulo.domain.Access
import com.circulo.domain.AccessSource
import com.circulo.domain.Category
import com.circulo.domain.CircleTemplate
import com.circulo.domain.PrivacyResolver
import com.circulo.domain.UserProfile
import com.circulo.ui.AppViewModel
import com.circulo.ui.components.CheckRow
import com.circulo.ui.components.Eyebrow
import com.circulo.ui.components.InkChoice
import com.circulo.ui.components.InkGlyph
import com.circulo.ui.components.InkIcon

/** Plantillas de confianza: la que coincide con la selección actual aparece marcada. */
@Composable
fun TemplatePicker(selected: Set<Category>, onChange: (Set<Category>) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Eyebrow("Plantillas")
        CircleTemplate.entries.forEach { template ->
            val isCurrent = template.categories == selected
            Row(
                Modifier
                    .fillMaxWidth()
                    .border(
                        1.dp,
                        if (isCurrent) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.outlineVariant,
                        MaterialTheme.shapes.medium,
                    )
                    .clickable(role = Role.RadioButton) { onChange(template.categories) }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TrustMeter(template.categories.size)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(template.label, style = MaterialTheme.typography.titleMedium)
                    Text(
                        template.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (isCurrent) InkGlyph(InkIcon.CHECK, "Seleccionada", tint = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

/** Siete puntos, uno por categoría: los rellenos son las que se comparten. */
@Composable
private fun TrustMeter(shared: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        repeat(Category.entries.size) { index ->
            Box(
                Modifier
                    .size(6.dp)
                    .border(1.dp, MaterialTheme.colorScheme.onBackground, CircleShape)
                    .background(if (index < shared) MaterialTheme.colorScheme.primary else Color.Transparent, CircleShape),
            )
        }
    }
}

/** Plantillas y una casilla por categoría (crear círculo, valor por defecto, qué muestro). */
@Composable
fun CategoryPicker(selected: Set<Category>, onChange: (Set<Category>) -> Unit, showTemplates: Boolean = true) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (showTemplates) TemplatePicker(selected, onChange)
        Text(
            "Lo básico (nombre, foto y estado) lo ven siempre todos tus contactos.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Column {
            Category.entries.forEach { category ->
                val isOn = category in selected
                CheckRow(
                    title = category.label,
                    checked = isOn,
                    onToggle = { onChange(if (isOn) selected - category else selected + category) },
                )
            }
        }
    }
}

/** "Lo que compartes con…": por categoría, heredar de sus círculos, permitir u ocultar. */
@Composable
fun WhatTheySee(viewModel: AppViewModel, contact: UserProfile) {
    val circles by viewModel.privacyCircles.collectAsState()
    val privacy by viewModel.privacy.collectAsState()
    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Text(
            "Por defecto hereda lo que permiten sus círculos. Puedes hacer una excepción solo para esta persona.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Category.entries.forEach { category ->
            val access = PrivacyResolver.access(contact.uid, category, circles, privacy)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    InkGlyph(
                        if (access.allowed) InkIcon.EYE else InkIcon.LOCK,
                        null,
                        size = 18.dp,
                        tint = if (access.allowed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(category.label, style = MaterialTheme.typography.titleMedium)
                        Text(
                            sourceText(access),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                InkChoice(
                    options = listOf("Heredar" to null, "Permitir" to true, "Ocultar" to false),
                    selected = privacy.overrideFor(contact.uid, category),
                    onSelect = { viewModel.setOverride(contact.uid, category, it) },
                )
            }
        }
    }
}

/** Explica de dónde sale el permiso, por ejemplo "Lo ve · por Familia". */
fun sourceText(access: Access): String {
    val mark = if (access.allowed) "Lo ve" else "No lo ve"
    return when (val source = access.source) {
        is AccessSource.Override -> "$mark · excepción solo para esta persona"

        AccessSource.Default -> "$mark · por defecto, no está en ningún círculo"

        is AccessSource.Circles ->
            if (source.circles.isEmpty()) {
                "$mark · ninguno de sus círculos lo permite"
            } else {
                "$mark · por " + source.circles.joinToString(", ") { it.name }
            }
    }
}
