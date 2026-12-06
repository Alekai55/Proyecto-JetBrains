package com.circulo.ui.contacts

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.circulo.domain.Category
import com.circulo.domain.UserProfile
import com.circulo.ui.AppViewModel
import com.circulo.ui.components.ComingSoonBadge
import com.circulo.ui.components.ComingSoonDialog
import com.circulo.ui.components.ConfirmDialog
import com.circulo.ui.components.InkButton
import com.circulo.ui.components.InkButtonStyle
import com.circulo.ui.components.InkChoice
import com.circulo.ui.components.InkDialog
import com.circulo.ui.components.InkGlyph
import com.circulo.ui.components.InkIcon
import com.circulo.ui.components.InkIconButton
import com.circulo.ui.components.InkSection
import com.circulo.ui.components.LocationResult
import com.circulo.ui.components.Rule
import com.circulo.ui.components.ScreenHeader
import com.circulo.ui.components.locationMessage
import com.circulo.ui.components.rememberCopyText
import com.circulo.ui.components.rememberLocationRequester
import com.circulo.ui.components.rememberShareText
import com.circulo.ui.privacy.WhatTheySee
import com.circulo.ui.profile.ProfileDetails
import com.circulo.ui.profile.ProfileHeader
import com.circulo.ui.profile.sharedCategories
import com.circulo.ui.theme.CirculoPalette
import com.circulo.ui.theme.cardStock
import com.circulo.ui.util.mapsUri
import com.circulo.ui.util.phoneUri

private enum class ContactPage { THEIR_CARD, WHAT_I_SHARE }

/**
 * Ficha de un contacto: cabecera, acciones rápidas y dos páginas, "Su tarjeta" (lo que te
 * comparte) y "Lo que compartes" (heredar, permitir u ocultar cada dato). La papelera elimina.
 */
@Composable
fun ContactDetailScreen(viewModel: AppViewModel, uid: String, onBack: () -> Unit, onPreviewAs: (String) -> Unit = {}) {
    val contacts by viewModel.contacts.collectAsState()
    val me by viewModel.myProfile.collectAsState()
    val contact = contacts.firstOrNull { it.uid == uid }
    var page by rememberSaveable { mutableStateOf(ContactPage.THEIR_CARD) }
    var confirmRemove by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize()) {
        ScreenHeader(eyebrow = "Contacto", title = contact?.displayName.orEmpty(), onBack = onBack) {
            if (contact != null) {
                InkIconButton(InkIcon.TRASH, "Eliminar contacto", tint = MaterialTheme.colorScheme.secondary) {
                    confirmRemove = true
                }
            }
        }
        if (contact == null) {
            Text(
                "Este contacto ya no está en tu agenda.",
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(20.dp),
            )
            return@Column
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            // La cabecera es una tarjeta de contacto, como "Mi tarjeta".
            Column(
                Modifier.fillMaxWidth().padding(top = 4.dp).cardStock().padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(Modifier.fillMaxWidth().height(2.dp).background(CirculoPalette.Coral))
                ProfileHeader(contact)
                QuickActions(contact, me)
            }
            InkChoice(
                options = listOf("Su tarjeta" to ContactPage.THEIR_CARD, "Lo que compartes" to ContactPage.WHAT_I_SHARE),
                selected = page,
                onSelect = { page = it },
            )
            when (page) {
                ContactPage.THEIR_CARD -> TheirCard(contact)

                ContactPage.WHAT_I_SHARE -> {
                    WhatTheySee(viewModel, contact)
                    InkButton(
                        text = "Ver mi tarjeta como ${contact.displayName}",
                        style = InkButtonStyle.OUTLINED,
                        icon = InkIcon.EYE,
                        onClick = { onPreviewAs(contact.uid) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (confirmRemove && contact != null) {
        ConfirmDialog(
            title = "¿Eliminar a ${contact.displayName}?",
            text = "Dejaréis de ver los datos el uno del otro. Podéis volver a agregaros con el código.",
            confirmLabel = "Eliminar",
            onConfirm = {
                confirmRemove = false
                viewModel.removeContacts(setOf(uid))
                onBack()
            },
            onDismiss = { confirmRemove = false },
        )
    }
}

@Composable
private fun TheirCard(contact: UserProfile) {
    val shared = contact.sharedCategories()
    if (shared.isEmpty()) {
        InkSection(null) {
            Text(
                "${contact.displayName} solo comparte contigo lo básico: nombre, foto y estado. " +
                    "Cuando te dé permiso o te incluya en uno de sus círculos, sus datos aparecerán aquí al momento.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        return
    }
    ProfileDetails(contact)
    val hidden = Category.entries - shared.toSet()
    if (hidden.isNotEmpty()) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            InkGlyph(
                InkIcon.LOCK,
                null,
                modifier = Modifier.padding(top = 2.dp),
                size = 16.dp,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                "No comparte contigo: " + hidden.joinToString(", ") { it.label.lowercase() },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Llamar, correo y ubicación. Si no te deja ver su teléfono o su correo, el botón se apaga. */
@Composable
private fun QuickActions(contact: UserProfile, me: UserProfile?) {
    val uriHandler = LocalUriHandler.current
    var sharingLocation by remember { mutableStateOf(false) }
    Column {
        Rule()
        Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            QuickAction(InkIcon.PHONE, "Llamar", enabled = contact.phone.isNotBlank()) {
                uriHandler.openUri(phoneUri(contact.phone))
            }
            QuickAction(InkIcon.MAIL, "Correo", enabled = contact.email.isNotBlank()) {
                uriHandler.openUri("mailto:${contact.email}")
            }
            QuickAction(InkIcon.PIN, "Ubicación") { sharingLocation = true }
        }
    }
    if (sharingLocation) {
        ShareLocationDialog(target = contact.displayName, me = me, onDismiss = { sharingLocation = false })
    }
}

@Composable
internal fun QuickAction(icon: InkIcon, label: String, enabled: Boolean = true, onClick: () -> Unit) {
    val color = if (enabled) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.3f)
    Column(
        Modifier.clickable(enabled = enabled, role = Role.Button, onClick = onClick).padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(52.dp).border(1.dp, color, CircleShape), contentAlignment = Alignment.Center) {
            InkGlyph(icon, null, tint = color)
        }
        Spacer(Modifier.height(6.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium, color = color)
    }
}

/**
 * Compartir mi ubicación: se pide una sola vez (con permiso en el momento) y se envía como
 * enlace de mapas por la app que elijas. Círculo no la guarda ni la sigue. También se pueden
 * enviar la casa o el trabajo; la ubicación en tiempo real llegará más adelante.
 */
@Composable
fun ShareLocationDialog(target: String, me: UserProfile?, onDismiss: () -> Unit) {
    val share = rememberShareText()
    var searching by remember { mutableStateOf(false) }
    var problem by remember { mutableStateOf<String?>(null) }
    val requester = rememberLocationRequester { result ->
        searching = false
        when (result) {
            is LocationResult.Found -> {
                share(locationMessage(result.point))
                onDismiss()
            }

            LocationResult.Denied -> problem = "Círculo no tiene permiso de ubicación. Puedes dárselo en los ajustes del móvil."

            LocationResult.Unavailable -> problem = "No se ha podido saber dónde estás. Comprueba que la ubicación del móvil está activada."
        }
    }
    InkDialog(
        title = "Compartir ubicación con $target",
        onDismiss = onDismiss,
        dismiss = { InkButton("Cerrar", onClick = onDismiss, style = InkButtonStyle.TEXT) },
    ) {
        Text(
            "Se envía tu ubicación actual una sola vez, como un enlace de mapas, por la app que elijas. Círculo no la guarda.",
            style = MaterialTheme.typography.bodyLarge,
        )
        InkButton(
            text = if (searching) "Buscando dónde estás…" else "Compartir mi ubicación",
            icon = InkIcon.PIN,
            enabled = !searching,
            onClick = {
                problem = null
                searching = true
                requester.request()
            },
            modifier = Modifier.fillMaxWidth(),
        )
        problem?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.secondary) }
        val places = listOf("Mi casa" to me?.homeAddress.orEmpty(), "Mi trabajo" to me?.workAddress.orEmpty())
            .filter { it.second.isNotBlank() }
        places.forEach { (label, address) ->
            InkButton(
                text = "Enviar ${label.lowercase()}",
                style = InkButtonStyle.OUTLINED,
                onClick = { share("$label: ${mapsUri(address)}") },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Rule()
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("En tiempo real", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Que te vean en el mapa durante un rato y se apague sola.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(8.dp))
            ComingSoonBadge()
        }
    }
}
