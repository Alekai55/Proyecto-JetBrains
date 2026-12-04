package com.circulo.ui.profile

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.circulo.domain.Category
import com.circulo.domain.PrivacyResolver
import com.circulo.ui.AppViewModel
import com.circulo.ui.components.Avatar
import com.circulo.ui.components.Eyebrow
import com.circulo.ui.components.InkButton
import com.circulo.ui.components.InkButtonStyle
import com.circulo.ui.components.InkDialog
import com.circulo.ui.components.InkGlyph
import com.circulo.ui.components.InkIcon
import com.circulo.ui.components.InkIconButton
import com.circulo.ui.components.InkListRow
import com.circulo.ui.components.InkSheet
import com.circulo.ui.components.Rule
import com.circulo.ui.components.ScreenHeader
import com.circulo.ui.util.Dates

/**
 * Mi tarjeta: foto grande, estado, código tapado hasta tocarlo, tres cajas (teléfono, correo y
 * cumpleaños), "Mis datos" con el lápiz para editar y "Quién ve cada dato".
 */
@Composable
fun MeScreen(viewModel: AppViewModel, onEdit: () -> Unit, onPreviewAs: (String) -> Unit, onMyDay: () -> Unit) {
    val me by viewModel.myProfile.collectAsState()
    val contacts by viewModel.contacts.collectAsState()
    var codeVisible by rememberSaveable { mutableStateOf(false) }
    var whoSees by remember { mutableStateOf(false) }
    var choosingPreview by remember { mutableStateOf(false) }
    var editingStatus by remember { mutableStateOf(false) }
    val profile = me ?: return

    Column(Modifier.fillMaxSize()) {
        ScreenHeader(eyebrow = "Yo", title = "Mi tarjeta") {
            InkIconButton(InkIcon.PENCIL, "Editar mis datos", onClick = onEdit)
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Avatar(profile, 148.dp)
                Spacer(Modifier.height(12.dp))
                Text(profile.fullName.ifBlank { profile.displayName }, style = MaterialTheme.typography.headlineMedium)
                if (profile.alias.isNotBlank()) {
                    Text(
                        "«${profile.alias}»",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    profile.status.ifBlank { "Toca para poner un estado" },
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (profile.status.isBlank()) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onBackground
                    },
                    modifier = Modifier
                        .padding(top = 10.dp)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large)
                        .clickable(role = Role.Button) { editingStatus = true }
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                )
            }
            ShareCode(profile.shareCode, codeVisible) { codeVisible = !codeVisible }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FactBox("Teléfono", profile.phone, Modifier.weight(1f))
                FactBox("Correo", profile.email, Modifier.weight(1f))
                FactBox("Cumpleaños", Dates.parse(profile.birthday)?.let(Dates::pretty).orEmpty(), Modifier.weight(1f))
            }
            Rule()
            Column {
                MeOption(InkIcon.PENCIL, "Mis datos", "Casa, trabajo, pareja, mascotas, gustos…", onEdit)
                MeOption(InkIcon.EYE, "Quién ve cada dato", "Cuántos contactos ven cada categoría") { whoSees = true }
                MeOption(InkIcon.PERSON_ADD, "Ver mi tarjeta como…", "Comprueba lo que ve un contacto concreto") {
                    choosingPreview = true
                }
                MeOption(InkIcon.STAR, "Mi día", "Comparte lo que has visto, leído o jugado hoy", onMyDay)
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    if (editingStatus) {
        var status by remember { mutableStateOf(profile.status) }
        InkDialog(
            title = "Tu estado",
            onDismiss = { editingStatus = false },
            confirm = {
                InkButton("Guardar", onClick = {
                    viewModel.saveProfile(profile.copy(status = status.trim()))
                    editingStatus = false
                })
            },
            dismiss = { InkButton("Cancelar", onClick = { editingStatus = false }, style = InkButtonStyle.TEXT) },
        ) {
            StatusPicker(status) { status = it }
        }
    }
    if (whoSees) {
        InkSheet("Quién ve cada dato", onDismiss = { whoSees = false }) { WhoSeesList(viewModel) }
    }
    if (choosingPreview) {
        InkDialog(title = "Ver mi tarjeta como…", onDismiss = { choosingPreview = false }) {
            if (contacts.isEmpty()) Text("Aún no tienes contactos.", style = MaterialTheme.typography.bodyLarge)
            contacts.forEach { contact ->
                InkListRow(
                    title = contact.displayName,
                    leading = { Avatar(contact, 36.dp) },
                    onClick = {
                        choosingPreview = false
                        onPreviewAs(contact.uid)
                    },
                )
            }
        }
    }
}

/** El código de amigo va tapado: se enseña al tocarlo para que nadie lo lea por encima del hombro. */
@Composable
private fun ShareCode(code: String, visible: Boolean, onToggle: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.onBackground, MaterialTheme.shapes.medium)
            .clickable(role = Role.Button, onClick = onToggle)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Eyebrow("Mi código")
            Text(
                if (visible) code.toList().joinToString(" ") else "• • • • • •",
                style = MaterialTheme.typography.titleLarge,
            )
        }
        InkGlyph(if (visible) InkIcon.EYE else InkIcon.LOCK, if (visible) "Ocultar código" else "Mostrar código")
    }
}

@Composable
private fun FactBox(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier
            .defaultMinSize(minHeight = 72.dp)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Eyebrow(label)
        // Una sola línea que encoge la letra si no cabe: un correo no debe partirse a mitad.
        val style = MaterialTheme.typography.bodyMedium
        BasicText(
            value.ifBlank { "—" },
            style = style.copy(color = MaterialTheme.colorScheme.onBackground),
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = style.fontSize),
        )
    }
}

@Composable
private fun MeOption(icon: InkIcon, title: String, subtitle: String, onClick: () -> Unit) {
    InkListRow(
        title = title,
        subtitle = subtitle,
        leading = { InkGlyph(icon, null, tint = MaterialTheme.colorScheme.primary) },
        trailing = { InkGlyph(InkIcon.CHEVRON, null, size = 18.dp) },
        onClick = onClick,
    )
}

/** Cuántos contactos ven cada categoría; lo básico lo ven todos. */
@Composable
fun WhoSeesList(viewModel: AppViewModel) {
    val contacts by viewModel.contacts.collectAsState()
    val circles by viewModel.privacyCircles.collectAsState()
    val privacy by viewModel.privacy.collectAsState()
    val ids = contacts.map { it.uid }
    val readers = remember(ids, circles, privacy) { PrivacyResolver.readers(ids, circles, privacy) }
    Column {
        InkListRow(
            title = "Básico: nombre, apodo, foto y estado",
            subtitle = if (ids.isEmpty()) "Aún no tienes contactos" else "Todos tus contactos (${ids.size})",
        )
        Category.entries.forEach { category ->
            val count = readers.getValue(category).size
            InkListRow(
                title = category.label,
                subtitle = when {
                    ids.isEmpty() -> "Aún no tienes contactos"
                    count == 0 -> "Nadie"
                    count == ids.size -> "Todos tus contactos ($count)"
                    else -> "$count de ${ids.size} contactos"
                },
                trailing = {
                    if (count == 0) InkGlyph(InkIcon.LOCK, "Oculto", size = 18.dp)
                },
            )
        }
        Text(
            "Ajusta cada categoría desde tus círculos o desde la ficha de cada contacto.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Start,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}
