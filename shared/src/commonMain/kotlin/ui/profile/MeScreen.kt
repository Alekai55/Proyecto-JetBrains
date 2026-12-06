package com.circulo.ui.profile

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.circulo.ui.components.ScreenHeader
import com.circulo.ui.theme.LocalPaper
import com.circulo.ui.theme.cardStock
import com.circulo.ui.theme.paperGrain
import com.circulo.ui.util.Dates

/**
 * Mi tarjeta, como una ficha de Rolodex: foto, nombre, estado, teléfono, correo, cumpleaños y el
 * código tapado hasta tocarlo. Debajo, "Mis datos", "Quién ve cada dato" y "Mi día".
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

    Column(Modifier.fillMaxSize().paperGrain()) {
        ScreenHeader(eyebrow = "Yo", title = "Mi tarjeta") {
            InkIconButton(InkIcon.PENCIL, "Editar mis datos", onClick = onEdit)
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            RolodexCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Avatar(profile, 92.dp)
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            profile.fullName.ifBlank { profile.displayName },
                            style = MaterialTheme.typography.headlineMedium,
                        )
                        if (profile.alias.isNotBlank()) {
                            Text(
                                "«${profile.alias}»",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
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
                        .padding(top = 12.dp, bottom = 4.dp)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large)
                        .clickable(role = Role.Button) { editingStatus = true }
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                )
                CardLine("Teléfono", profile.phone)
                CardLine("Correo", profile.email)
                CardLine("Cumpleaños", Dates.parse(profile.birthday)?.let(Dates::pretty).orEmpty())
                ShareCode(profile.shareCode, codeVisible) { codeVisible = !codeVisible }
            }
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

/**
 * Ficha de Rolodex: cartulina con la línea coral de arriba, renglones para los datos y los dos
 * troqueles de abajo con los que se engancha en el tarjetero.
 */
@Composable
private fun RolodexCard(content: @Composable ColumnScope.() -> Unit) {
    val tones = LocalPaper.current
    val accent = MaterialTheme.colorScheme.secondary
    Column(
        Modifier
            .fillMaxWidth()
            .cardStock()
            .drawWithContent {
                drawContent()
                // Línea de cabecera, como en las fichas de cartulina.
                drawLine(accent, Offset(16.dp.toPx(), 10.dp.toPx()), Offset(size.width - 16.dp.toPx(), 10.dp.toPx()), 2.dp.toPx())
                // Troqueles del tarjetero: dos medias lunas abiertas por el borde de abajo.
                val notch = 13.dp.toPx()
                listOf(0.3f, 0.7f).forEach { fraction ->
                    val c = Offset(size.width * fraction, size.height)
                    drawCircle(tones.page, radius = notch, center = c)
                    drawArc(
                        tones.cardEdge,
                        startAngle = 180f,
                        sweepAngle = 180f,
                        useCenter = false,
                        topLeft = c - Offset(notch, notch),
                        size = Size(notch * 2, notch * 2),
                        style = Stroke(1.dp.toPx()),
                    )
                }
            }
            .padding(start = 20.dp, end = 20.dp, top = 26.dp, bottom = 34.dp),
        content = content,
    )
}

/** Un renglón de la ficha: etiqueta pequeña a la izquierda y el dato sobre la línea. */
@Composable
private fun CardLine(label: String, value: String) {
    val ruling = LocalPaper.current.ruling
    Row(
        Modifier
            .fillMaxWidth()
            .drawBehind { drawLine(ruling, Offset(0f, size.height), Offset(size.width, size.height), 1.dp.toPx()) }
            .padding(top = 10.dp, bottom = 6.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        Eyebrow(label, Modifier.width(104.dp).padding(bottom = 2.dp))
        // Una sola línea que encoge la letra si no cabe: un correo no debe partirse a mitad.
        val style = MaterialTheme.typography.bodyLarge
        BasicText(
            value.ifBlank { "—" },
            style = style.copy(color = MaterialTheme.colorScheme.onBackground),
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = 11.sp, maxFontSize = style.fontSize),
            modifier = Modifier.weight(1f),
        )
    }
}

/** El código de amigo va tapado: se enseña al tocarlo para que nadie lo lea por encima del hombro. */
@Composable
private fun ShareCode(code: String, visible: Boolean, onToggle: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = 14.dp)
            .border(1.dp, MaterialTheme.colorScheme.onBackground, MaterialTheme.shapes.medium)
            .clickable(role = Role.Button, onClick = onToggle)
            .padding(horizontal = 16.dp, vertical = 10.dp),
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
