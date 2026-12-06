package com.circulo.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.circulo.data.CirclesView
import com.circulo.data.ThemeMode
import com.circulo.domain.Category
import com.circulo.ui.AppViewModel
import com.circulo.ui.components.CheckRow
import com.circulo.ui.components.ComingSoonBadge
import com.circulo.ui.components.ComingSoonDialog
import com.circulo.ui.components.ConfirmDialog
import com.circulo.ui.components.DeviceContactsState
import com.circulo.ui.components.Eyebrow
import com.circulo.ui.components.InkButton
import com.circulo.ui.components.InkButtonStyle
import com.circulo.ui.components.InkChoice
import com.circulo.ui.components.InkGlyph
import com.circulo.ui.components.InkIcon
import com.circulo.ui.components.InkListRow
import com.circulo.ui.components.InkSheet
import com.circulo.ui.components.Rule
import com.circulo.ui.components.ScreenHeader
import com.circulo.ui.contacts.contactCount
import com.circulo.ui.privacy.CategoryPicker
import com.circulo.ui.theme.dotGrid

/** Ajustes: apariencia, privacidad, avisos, ayuda y cuenta. */
@Composable
fun SettingsScreen(viewModel: AppViewModel, deviceAgenda: DeviceContactsState, onShowGuide: () -> Unit, onOpenAgendaAccess: () -> Unit) {
    val settings by viewModel.settings.collectAsState()
    val privacy by viewModel.privacy.collectAsState()
    var editingDefault by remember { mutableStateOf(false) }
    var confirmSignOut by remember { mutableStateOf(false) }
    var pushSoon by remember { mutableStateOf(false) }
    val defaults = privacy.defaultCategories.mapNotNull(Category::fromId).toSet()

    Column(Modifier.fillMaxSize().dotGrid()) {
        ScreenHeader(eyebrow = "Ajustes", title = "A tu manera")
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Eyebrow("Apariencia")
            Text("Tema", style = MaterialTheme.typography.titleMedium)
            InkChoice(
                options = ThemeMode.entries.map { it.label to it },
                selected = settings.themeMode,
                onSelect = { mode -> viewModel.updateSettings { it.copy(themeMode = mode) } },
            )
            Text("Mis Círculos", style = MaterialTheme.typography.titleMedium)
            InkChoice(
                options = CirclesView.entries.map { it.label to it },
                selected = settings.circlesView,
                onSelect = { view -> viewModel.updateSettings { it.copy(circlesView = view) } },
            )
            Column {
                CheckRow(
                    "Nombres en la barra inferior",
                    settings.showTabLabels,
                    onToggle = { viewModel.updateSettings { it.copy(showTabLabels = !it.showTabLabels) } },
                )
                CheckRow(
                    "Contactos por su apodo",
                    settings.contactsByAlias,
                    subtitle = "Si no, por su nombre real",
                    onToggle = { viewModel.updateSettings { it.copy(contactsByAlias = !it.contactsByAlias) } },
                )
            }

            Rule()
            Eyebrow("Agenda del móvil")
            Column {
                CheckRow(
                    "Mostrar la agenda en Contactos",
                    settings.showDeviceContacts,
                    subtitle = "Junto a tu gente de Círculo, sin repetir a nadie",
                    onToggle = { viewModel.updateSettings { it.copy(showDeviceContacts = !it.showDeviceContacts) } },
                )
                InkListRow(
                    title = "Permiso para leer la agenda",
                    subtitle = when {
                        !deviceAgenda.isAvailable -> "Próximamente en este dispositivo"
                        deviceAgenda.hasAccess -> "Concedido · " + contactCount(deviceAgenda.contacts.size)
                        else -> "Sin conceder"
                    },
                    trailing = { InkGlyph(InkIcon.CHEVRON, null, size = 18.dp) },
                    onClick = onOpenAgendaAccess,
                )
            }

            Rule()
            Eyebrow("Privacidad")
            InkListRow(
                title = "Quien no está en ningún círculo ve",
                subtitle = if (defaults.isEmpty()) "Solo lo básico" else defaults.joinToString(", ") { it.label.lowercase() },
                trailing = { InkGlyph(InkIcon.PENCIL, "Cambiar", size = 18.dp) },
                onClick = { editingDefault = true },
            )

            Rule()
            Row(verticalAlignment = Alignment.CenterVertically) {
                Eyebrow("Avisos", Modifier.weight(1f))
                ComingSoonBadge()
            }
            Column {
                CheckRow(
                    "Cambios en las tarjetas",
                    settings.notifyChanges,
                    onToggle = { viewModel.updateSettings { it.copy(notifyChanges = !it.notifyChanges) } },
                )
                CheckRow(
                    "Mi día de tus contactos",
                    settings.notifyMedia,
                    onToggle = { viewModel.updateSettings { it.copy(notifyMedia = !it.notifyMedia) } },
                )
                CheckRow(
                    "Cumpleaños",
                    settings.notifyBirthdays,
                    onToggle = { viewModel.updateSettings { it.copy(notifyBirthdays = !it.notifyBirthdays) } },
                )
                CheckRow(
                    "Recordatorio diario a las 21:00",
                    settings.dailyReminder,
                    subtitle = "Para contar tu día",
                    onToggle = { viewModel.updateSettings { it.copy(dailyReminder = !it.dailyReminder) } },
                )
            }
            InkButton("Cómo llegarán los avisos", onClick = { pushSoon = true }, style = InkButtonStyle.TEXT)

            Rule()
            Eyebrow("Ayuda")
            InkListRow(
                title = "Ver la guía de bienvenida",
                trailing = { InkGlyph(InkIcon.CHEVRON, null, size = 18.dp) },
                onClick = onShowGuide,
            )

            Rule()
            InkButton(
                text = "Cerrar sesión",
                style = InkButtonStyle.OUTLINED,
                icon = InkIcon.LEAVE,
                color = MaterialTheme.colorScheme.secondary,
                onClick = { confirmSignOut = true },
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                "Círculo · hecho con Kotlin Multiplatform y Compose Multiplatform",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(16.dp))
        }
    }

    if (editingDefault) {
        InkSheet("Fuera de tus círculos", onDismiss = { editingDefault = false }) {
            Text(
                "Lo que ve un contacto que no está en ninguno de tus círculos ni tiene una excepción.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            CategoryPicker(defaults, { viewModel.setDefaultCategories(it) }, showTemplates = false)
        }
    }
    if (pushSoon) {
        ComingSoonDialog(
            title = "Avisos",
            description = "Los avisos llegarán como notificaciones privadas: en la pantalla de bloqueo solo dirán " +
                "«Novedades en Círculo», sin nombres ni datos.",
            steps = listOf(
                "Alguien de tu gente cambia su tarjeta.",
                "Círculo te avisa una vez cada pocas horas, agrupado.",
                "Al abrirlo ves el detalle en Novedades.",
            ),
            onDismiss = { pushSoon = false },
        )
    }
    if (confirmSignOut) {
        ConfirmDialog(
            title = "¿Cerrar sesión?",
            text = "Podrás volver a entrar con tu correo cuando quieras.",
            confirmLabel = "Cerrar sesión",
            onConfirm = {
                confirmSignOut = false
                viewModel.signOut()
            },
            onDismiss = { confirmSignOut = false },
        )
    }
}
