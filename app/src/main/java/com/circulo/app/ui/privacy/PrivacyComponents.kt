package com.circulo.app.ui.privacy

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.circulo.app.data.*
import com.circulo.app.ui.AppViewModel
import com.circulo.app.ui.components.Avatar
import com.circulo.app.ui.components.BackTopBar
import com.circulo.app.ui.components.ExpandableSection
import com.circulo.app.ui.components.SectionCard
import com.circulo.app.ui.contacts.ProfileDetails
import com.circulo.app.ui.contacts.ProfileHeader

/**
 * Botón "Plantillas" desplegable: cada plantilla con su icono y lo que muestra.
 * Marca la plantilla que coincide con la selección actual.
 */
@Composable
fun TemplatePicker(selected: Set<Category>, onChange: (Set<Category>) -> Unit) {
    val current = CircleTemplate.entries.firstOrNull { it.categories == selected }
    ExpandableSection(
        emoji = current?.emoji ?: "🧩",
        title = "Plantillas",
        subtitle = current?.let { "Ahora: ${it.label}" } ?: "Personalizado · elige una para empezar",
    ) {
        CircleTemplate.entries.forEach { t ->
            val on = t == current
            ListItem(
                modifier = Modifier.clickable { onChange(t.categories) },
                leadingContent = {
                    Box(
                        Modifier.size(44.dp).background(
                            if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer,
                            CircleShape,
                        ),
                        contentAlignment = Alignment.Center,
                    ) { Text(t.emoji, style = MaterialTheme.typography.titleLarge) }
                },
                headlineContent = { Text(t.label) },
                supportingContent = { Text(t.description) },
                trailingContent = { if (on) Icon(Icons.Default.Check, "Seleccionada", tint = MaterialTheme.colorScheme.primary) },
                colors = ListItemDefaults.colors(containerColor = androidx.compose.ui.graphics.Color.Transparent),
            )
        }
    }
}

/** Interruptores de categorías (editar círculo, valor por defecto). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CategoryPicker(selected: Set<Category>, onChange: (Set<Category>) -> Unit, showTemplates: Boolean = true) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (showTemplates) TemplatePicker(selected, onChange)
        Text(
            "Lo básico (nombre, foto y estado) lo ven siempre todos tus contactos.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Category.entries.forEach { c ->
            val on = c in selected
            ListItem(
                leadingContent = { Text(c.emoji, style = MaterialTheme.typography.titleLarge) },
                headlineContent = { Text(c.label) },
                trailingContent = { Switch(on, { onChange(if (it) selected + c else selected - c) }) },
                colors = ListItemDefaults.colors(containerColor = androidx.compose.ui.graphics.Color.Transparent),
            )
        }
    }
}

/** "Qué ve de mí" en la ficha de un contacto: por categoría, heredar / permitir / denegar. */
@Composable
fun WhatTheySeeCard(vm: AppViewModel, contact: UserProfile) {
    val groups by vm.privacyGroups.collectAsStateWithLifecycle()
    val privacy by vm.privacy.collectAsStateWithLifecycle()

    SectionCard("Qué ve ${contact.displayName} de ti") {
        Text(
            "Por defecto hereda lo que permiten sus círculos. Puedes hacer una excepción solo para esta persona.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        Spacer(Modifier.height(4.dp))
        Category.entries.forEach { c ->
            val access = PrivacyResolver.access(contact.uid, c, groups, privacy)
            val override = privacy.override(contact.uid, c)
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(c.emoji, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text(c.label, style = MaterialTheme.typography.titleSmall)
                        Text(
                            sourceText(access),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (access.allowed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                val options = listOf<Pair<String, Boolean?>>("Heredar" to null, "Permitir" to true, "Ocultar" to false)
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    options.forEachIndexed { i, (label, value) ->
                        SegmentedButton(
                            selected = override == value,
                            onClick = { vm.setOverride(contact.uid, c, value) },
                            shape = SegmentedButtonDefaults.itemShape(i, options.size),
                        ) { Text(label, style = MaterialTheme.typography.labelMedium) }
                    }
                }
            }
        }
    }
}

private fun sourceText(a: Access): String {
    val mark = if (a.allowed) "✅ Lo ve" else "🔒 No lo ve"
    return when (val s = a.source) {
        is AccessSource.Override -> "$mark · excepción solo para esta persona"
        AccessSource.Default -> "$mark · por defecto (no está en ningún círculo)"
        is AccessSource.Circles ->
            if (s.groups.isEmpty()) "$mark · ninguno de sus círculos lo permite"
            else "$mark · por " + s.groups.joinToString(", ") { "${it.emoji} ${it.name}" }
    }
}

/** "Quién ve cada dato": cuántos contactos ven cada categoría (se abre desde Mi tarjeta). */
@Composable
fun WhoSeesList(vm: AppViewModel) {
    val contacts by vm.contacts.collectAsStateWithLifecycle()
    val groups by vm.privacyGroups.collectAsStateWithLifecycle()
    val privacy by vm.privacy.collectAsStateWithLifecycle()
    val ids = contacts.map { it.uid }
    val readers = remember(ids, groups, privacy) { PrivacyResolver.readers(ids, groups, privacy) }

    Column {
        ListItem(
            leadingContent = { Text("👤", style = MaterialTheme.typography.titleMedium) },
            headlineContent = { Text("Básico: nombre, alias, foto y estado") },
            supportingContent = { Text(if (ids.isEmpty()) "Aún no tienes contactos" else "Todos tus contactos (${ids.size})") },
        )
        Category.entries.forEach { c ->
            val n = readers.getValue(c).size
            ListItem(
                leadingContent = { Text(c.emoji, style = MaterialTheme.typography.titleMedium) },
                headlineContent = { Text(c.label) },
                supportingContent = {
                    Text(
                        when {
                            ids.isEmpty() -> "Aún no tienes contactos"
                            n == 0 -> "Nadie"
                            n == ids.size -> "Todos tus contactos ($n)"
                            else -> "$n de ${ids.size} contactos"
                        },
                    )
                },
                trailingContent = { if (n == 0) Icon(Icons.Default.Lock, "Oculto") },
            )
        }
    }
}

/** Elegir contacto para la vista previa. */
@Composable
fun PreviewPickerDialog(vm: AppViewModel, onPick: (String) -> Unit, onDismiss: () -> Unit) {
    val contacts by vm.contacts.collectAsStateWithLifecycle()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ver mi tarjeta como…") },
        text = {
            if (contacts.isEmpty()) Text("Aún no tienes contactos.")
            else Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                contacts.forEach { c ->
                    ListItem(
                        modifier = Modifier.fillMaxWidth().clickable { onPick(c.uid) },
                        leadingContent = { Avatar(c.photo, c.fullName, 36.dp) },
                        headlineContent = { Text(c.displayName) },
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cerrar") } },
    )
}

/** Mi tarjeta exactamente como la ve un contacto. */
@Composable
fun PreviewAsScreen(vm: AppViewModel, contactUid: String, onBack: () -> Unit) {
    val me by vm.myProfile.collectAsStateWithLifecycle()
    val contacts by vm.contacts.collectAsStateWithLifecycle()
    val groups by vm.privacyGroups.collectAsStateWithLifecycle()
    val privacy by vm.privacy.collectAsStateWithLifecycle()
    val other = contacts.firstOrNull { it.uid == contactUid }
    val p = me ?: return

    val cats = PrivacyResolver.categoriesFor(contactUid, groups, privacy)
    val visible = p.visibleTo(cats)

    Scaffold(topBar = { BackTopBar("Como te ve ${other?.displayName ?: ""}", onBack) }) { pad ->
        Column(
            Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)) {
                Text(
                    "Vista previa: así ve tu tarjeta ${other?.displayName ?: "este contacto"}. " +
                        if (cats.size == Category.entries.size) "Lo ve todo."
                        else "Oculto: " + (Category.entries - cats).joinToString(", ") { it.label } + ".",
                    modifier = Modifier.padding(16.dp), textAlign = TextAlign.Center,
                )
            }
            ProfileHeader(visible)
            ProfileDetails(visible, isMe = true)
        }
    }
}
