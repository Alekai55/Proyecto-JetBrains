package com.circulo.ui.contacts

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.circulo.data.DeviceContact
import com.circulo.ui.AppViewModel
import com.circulo.ui.components.DeviceContactsState
import com.circulo.ui.components.EmptyState
import com.circulo.ui.components.InfoRow
import com.circulo.ui.components.InkButton
import com.circulo.ui.components.InkButtonStyle
import com.circulo.ui.components.InkIcon
import com.circulo.ui.components.InkIconButton
import com.circulo.ui.components.InkSection
import com.circulo.ui.components.Rule
import com.circulo.ui.components.ScreenHeader
import com.circulo.ui.components.rememberShareText
import com.circulo.ui.theme.NotebookMargin
import com.circulo.ui.theme.notebookRow
import com.circulo.ui.util.initialsOf
import com.circulo.ui.util.phoneUri

/** Texto para invitar a alguien de la agenda, con mi código de amigo si ya lo tengo. */
fun inviteText(shareCode: String): String = buildString {
    append("Te invito a Círculo: una agenda en la que cada uno mantiene su tarjeta al día ")
    append("y decide qué ve cada persona.")
    if (shareCode.isNotBlank()) append(" Agrégame con mi código: $shareCode")
}

/** "1 contacto", "3 contactos". */
fun contactCount(count: Int): String = if (count == 1) "1 contacto" else "$count contactos"

private fun smsUri(phone: String) = "sms:" + phone.filter { it.isDigit() || it == '+' }

/**
 * Fila de un contacto de la agenda que aún no está en Círculo. Se distingue por el aro
 * discontinuo del monograma y el rótulo "En tu agenda".
 */
@Composable
internal fun AgendaRow(contact: DeviceContact, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val uriHandler = LocalUriHandler.current
    val phone = contact.phones.firstOrNull()
    Row(
        modifier
            .fillMaxWidth()
            .notebookRow()
            .clickable(onClick = onOpen)
            .defaultMinSize(minHeight = 64.dp)
            .padding(start = NotebookMargin + 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AgendaMonogram(contact.name, 44.dp)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(contact.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                "En tu agenda",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
        if (phone != null) {
            InkIconButton(
                InkIcon.PHONE,
                "Llamar a ${contact.name}",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            ) { uriHandler.openUri(phoneUri(phone)) }
        }
    }
}

/** Monograma con aro discontinuo: alguien de tu agenda que todavía no tiene tarjeta en Círculo. */
@Composable
private fun AgendaMonogram(name: String, size: Dp) {
    val ink = MaterialTheme.colorScheme.onSurfaceVariant
    val density = LocalDensity.current
    Box(
        Modifier
            .size(size)
            .drawBehind {
                val stroke = with(density) { 1.dp.toPx() }
                val dash = with(density) { 3.dp.toPx() }
                drawCircle(
                    color = ink,
                    radius = this.size.minDimension / 2 - stroke,
                    center = Offset(this.size.width / 2, this.size.height / 2),
                    style = Stroke(width = stroke, pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash))),
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        val fontSize = with(density) { (size * 0.38f).toSp() }
        Text(
            initialsOf(name),
            style = MaterialTheme.typography.titleLarge.copy(fontSize = fontSize, lineHeight = fontSize),
            color = ink,
        )
    }
}

/** Aviso en Contactos mientras no hay permiso para leer la agenda. */
@Composable
internal fun AgendaPrompt(showingSamples: Boolean, onConnect: () -> Unit, onHide: () -> Unit, modifier: Modifier = Modifier) {
    InkSection("Agenda del móvil", modifier) {
        Text(
            if (showingSamples) {
                "Los contactos con aro discontinuo son de ejemplo. Conecta tu agenda para ver aquí a toda tu gente, esté o no en Círculo."
            } else {
                "Conecta tu agenda para ver aquí a toda tu gente, esté o no en Círculo, y llamarla desde la misma lista."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            InkButton("Conectar agenda", onClick = onConnect, icon = InkIcon.BOOK)
            InkButton("Ahora no", onClick = onHide, style = InkButtonStyle.TEXT)
        }
    }
}

/** Explica qué hace Círculo con la agenda antes de pedir el permiso al sistema. */
@Composable
fun DeviceAccessScreen(agenda: DeviceContactsState, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        ScreenHeader(eyebrow = "Agenda del móvil", title = "Toda tu gente en una lista", onBack = onBack)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                "Círculo puede leer los contactos de tu móvil para que no necesites dos agendas.",
                style = MaterialTheme.typography.bodyLarge,
            )
            InkSection("Qué hace con ellos") {
                AccessPoint("Los enseña en Contactos, mezclados con tu gente de Círculo y marcados con un aro discontinuo.")
                AccessPoint("Si alguien ya está en Círculo, no se repite: manda su tarjeta, que siempre está al día.")
                AccessPoint("Puedes llamar, escribir un SMS o invitar a cualquiera de ellos.")
            }
            InkSection("Qué no hace") {
                AccessPoint("No sube tu agenda a ningún servidor: se lee en el móvil cada vez que abres la app.")
                AccessPoint("No escribe ni borra nada en los contactos del sistema.")
                AccessPoint("No avisa a nadie ni manda invitaciones sin que tú lo pidas.")
            }
            when {
                !agenda.isAvailable -> Text(
                    "En este dispositivo todavía no se puede leer la agenda. Llegará en una próxima versión.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                agenda.hasAccess -> Text(
                    "Ya tienes la agenda conectada: ${contactCount(
                        agenda.contacts.size,
                    )}. Puedes quitar el permiso cuando quieras en los ajustes del sistema.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                else -> InkButton(
                    "Permitir acceso a la agenda",
                    onClick = agenda::requestAccess,
                    icon = InkIcon.BOOK,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Spacer(Modifier.padding(bottom = 16.dp))
        }
    }
}

@Composable
private fun AccessPoint(text: String) {
    Row(Modifier.padding(vertical = 4.dp)) {
        Text("—  ", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}

/** Ficha de un contacto de la agenda: teléfonos, correos, acciones e invitación a Círculo. */
@Composable
fun AgendaContactScreen(viewModel: AppViewModel, id: String, onBack: () -> Unit) {
    val agenda by viewModel.agenda.collectAsState()
    val me by viewModel.myProfile.collectAsState()
    val uriHandler = LocalUriHandler.current
    val share = rememberShareText()
    val contact = agenda.firstOrNull { it.id == id }
    Column(Modifier.fillMaxSize()) {
        ScreenHeader(eyebrow = "En tu agenda", title = contact?.name.orEmpty(), onBack = onBack)
        if (contact == null) {
            // Puede pasar si se acaba de unir a Círculo o se ha borrado de la agenda.
            EmptyState("Ya no está en tu agenda", "Puede que se haya unido a Círculo o que lo hayas borrado del móvil.")
            return
        }
        val phone = contact.phones.firstOrNull()
        val email = contact.emails.firstOrNull()
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AgendaMonogram(contact.name, 112.dp)
            Column {
                Rule()
                Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                    QuickAction(InkIcon.PHONE, "Llamar", enabled = phone != null) { uriHandler.openUri(phoneUri(phone.orEmpty())) }
                    QuickAction(InkIcon.MESSAGE, "Mensaje", enabled = phone != null) { uriHandler.openUri(smsUri(phone.orEmpty())) }
                    QuickAction(InkIcon.MAIL, "Correo", enabled = email != null) { uriHandler.openUri("mailto:${email.orEmpty()}") }
                }
                Rule()
            }
            if (contact.phones.isNotEmpty() || contact.emails.isNotEmpty()) {
                InkSection("Datos de la agenda") {
                    contact.phones.forEach { number ->
                        InfoRow("Teléfono", number, icon = InkIcon.PHONE) { uriHandler.openUri(phoneUri(number)) }
                    }
                    contact.emails.forEach { address ->
                        InfoRow("Correo", address, icon = InkIcon.MAIL) { uriHandler.openUri("mailto:$address") }
                    }
                }
            }
            InkSection("Aún no está en Círculo") {
                Text(
                    "Invítale y, cuando se una, verás su tarjeta siempre al día en lugar de estos datos sueltos.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Start,
                )
                InkButton(
                    "Invitar a Círculo",
                    onClick = { share(inviteText(me?.shareCode.orEmpty())) },
                    icon = InkIcon.SHARE,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                )
            }
            Spacer(Modifier.padding(bottom = 16.dp))
        }
    }
}
