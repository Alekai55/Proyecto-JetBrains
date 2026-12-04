package com.circulo.ui.circles

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.circulo.data.CirclePreview
import com.circulo.data.CirclesView
import com.circulo.domain.Category
import com.circulo.domain.CircleInvite
import com.circulo.ui.AppViewModel
import com.circulo.ui.components.EmptyState
import com.circulo.ui.components.InkButton
import com.circulo.ui.components.InkButtonStyle
import com.circulo.ui.components.InkDialog
import com.circulo.ui.components.InkGlyph
import com.circulo.ui.components.InkIcon
import com.circulo.ui.components.InkIconButton
import com.circulo.ui.components.InkListRow
import com.circulo.ui.components.InkSection
import com.circulo.ui.components.InkTextField
import com.circulo.ui.components.ScreenHeader
import com.circulo.ui.privacy.CategoryPicker

private const val CIRCLE_CODE_LENGTH = 6

/** Mis Círculos: invitaciones pendientes y los círculos en vista Dial, Tarjetas o Lista. */
@Composable
fun CirclesScreen(
    viewModel: AppViewModel,
    onOpenShared: (String) -> Unit,
    onOpenPrivate: (String) -> Unit,
    onCreate: (shared: Boolean) -> Unit,
) {
    val me by viewModel.currentUid.collectAsState()
    val privateCircles by viewModel.privateCircles.collectAsState()
    val sharedCircles by viewModel.sharedCircles.collectAsState()
    val circleSettings by viewModel.circleSettings.collectAsState()
    val invites by viewModel.circleInvites.collectAsState()
    val contacts by viewModel.contacts.collectAsState()
    val settings by viewModel.settings.collectAsState()
    var newMenu by remember { mutableStateOf(false) }
    var joining by rememberSaveable { mutableStateOf(false) }
    var accepting by remember { mutableStateOf<CircleInvite?>(null) }

    val entries = circleEntries(me, privateCircles, sharedCircles, circleSettings, contacts)
    val open = { entry: CircleEntry -> if (entry.isShared) onOpenShared(entry.id) else onOpenPrivate(entry.id) }

    Column(Modifier.fillMaxSize()) {
        ScreenHeader(eyebrow = "Mis círculos", title = "Quién ve qué de ti") {
            InkIconButton(InkIcon.PLUS, "Nuevo círculo") { newMenu = true }
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (invites.isNotEmpty()) {
                InkSection("Invitaciones") {
                    invites.forEach { invite ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(invite.circleName, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${invite.fromName.ifBlank { "Alguien" }} te invita",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            InkButton("Rechazar", onClick = { viewModel.rejectCircleInvite(invite) }, style = InkButtonStyle.TEXT)
                            InkButton("Ver", onClick = { accepting = invite })
                        }
                    }
                }
            }
            if (entries.isEmpty()) {
                EmptyState(
                    title = "Aún no tienes círculos",
                    text = "Agrupa a tu gente (Familia, Trabajo, Amigos…) y decide qué ve cada grupo.",
                ) { InkButton("Crear mi primer círculo", onClick = { newMenu = true }) }
            } else {
                when (settings.circlesView) {
                    CirclesView.DIAL -> CircleDial(entries, onOpen = open, modifier = Modifier.padding(vertical = 8.dp))
                    CirclesView.CARDS -> CircleCards(entries, open)
                    CirclesView.LIST -> CircleList(entries, open)
                }
                Text(
                    "Compartidos: aro continuo, todos ven quién está. Privados: aro discontinuo, solo los ves tú.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    if (newMenu) {
        InkDialog(title = "Nuevo círculo", onDismiss = { newMenu = false }) {
            NewCircleOption("Compartido", "Todos ven el círculo y quién está. Se activa con 3 personas.") {
                newMenu = false
                onCreate(true)
            }
            NewCircleOption("Privado", "Solo lo ves tú. Nadie sabe que está en él.") {
                newMenu = false
                onCreate(false)
            }
            NewCircleOption("Unirme con código", "Si alguien te ha pasado el código de su círculo.") {
                newMenu = false
                joining = true
            }
        }
    }
    if (joining) JoinByCodeDialog(viewModel, onDismiss = { joining = false })
    accepting?.let { invite ->
        JoinCircleDialog(
            title = invite.circleName,
            subtitle = "${invite.fromName.ifBlank { "Alguien" }} te invita a este círculo compartido.",
            onJoin = { categories ->
                viewModel.acceptCircleInvite(invite, categories)
                accepting = null
            },
            onDismiss = { accepting = null },
        )
    }
}

@Composable
private fun NewCircleOption(title: String, text: String, onClick: () -> Unit) {
    InkListRow(
        title = title,
        subtitle = text,
        trailing = { InkGlyph(InkIcon.CHEVRON, null, size = 18.dp) },
        horizontalPadding = 16.dp,
        onClick = onClick,
        modifier = Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium),
    )
}

@Composable
private fun CircleCards(entries: List<CircleEntry>, onOpen: (CircleEntry) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        entries.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                pair.forEach { entry ->
                    Column(
                        Modifier
                            .weight(1f)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium)
                            .clickable(role = Role.Button) { onOpen(entry) }
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CircleSeal(entry, 72.dp)
                        Text(entry.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            entry.subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun CircleList(entries: List<CircleEntry>, onOpen: (CircleEntry) -> Unit) {
    Column {
        entries.forEach { entry ->
            InkListRow(
                title = entry.name,
                subtitle = entry.subtitle,
                leading = { CircleSeal(entry, 52.dp) },
                trailing = { InkGlyph(InkIcon.CHEVRON, null, size = 18.dp) },
                onClick = { onOpen(entry) },
            )
        }
    }
}

/** Antes de unirse siempre se elige qué se muestra en el círculo. */
@Composable
fun JoinCircleDialog(title: String, subtitle: String, onJoin: (Set<Category>) -> Unit, onDismiss: () -> Unit) {
    var categories by remember { mutableStateOf(setOf(Category.CONTACT)) }
    InkDialog(
        title = title,
        onDismiss = onDismiss,
        confirm = { InkButton("Unirme", onClick = { onJoin(categories) }) },
        dismiss = { InkButton("Cancelar", onClick = onDismiss, style = InkButtonStyle.TEXT) },
    ) {
        Text(subtitle, style = MaterialTheme.typography.bodyLarge)
        Text("¿Qué quieres mostrar a los miembros que son tus contactos?", style = MaterialTheme.typography.titleMedium)
        CategoryPicker(categories, { categories = it }, showTemplates = false)
    }
}

@Composable
private fun JoinByCodeDialog(viewModel: AppViewModel, onDismiss: () -> Unit) {
    var code by rememberSaveable { mutableStateOf("") }
    var preview by remember { mutableStateOf<CirclePreview?>(null) }
    preview?.let { found ->
        JoinCircleDialog(
            title = found.name,
            subtitle = "Te unirás a «${found.name}» con el código ${found.code}.",
            onJoin = { categories ->
                viewModel.joinCircleByCode(found.code, categories)
                onDismiss()
            },
            onDismiss = onDismiss,
        )
        return
    }
    InkDialog(
        title = "Unirme con código",
        onDismiss = onDismiss,
        confirm = {
            InkButton(
                "Buscar",
                onClick = { viewModel.previewCircleCode(code) { preview = it } },
                enabled = code.length == CIRCLE_CODE_LENGTH,
            )
        },
        dismiss = { InkButton("Cancelar", onClick = onDismiss, style = InkButtonStyle.TEXT) },
    ) {
        InkTextField(
            value = code,
            onValueChange = { value -> code = value.uppercase().filter { it.isLetterOrDigit() }.take(CIRCLE_CODE_LENGTH) },
            label = "Código del círculo",
        )
    }
}
