package com.circulo.ui.circles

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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.circulo.domain.Category
import com.circulo.domain.CircleSettings
import com.circulo.domain.SharedCircle
import com.circulo.domain.UserProfile
import com.circulo.ui.AppViewModel
import com.circulo.ui.components.Avatar
import com.circulo.ui.components.CheckRow
import com.circulo.ui.components.ComingSoonDialog
import com.circulo.ui.components.ConfirmDialog
import com.circulo.ui.components.InkButton
import com.circulo.ui.components.InkButtonStyle
import com.circulo.ui.components.InkDialog
import com.circulo.ui.components.InkGlyph
import com.circulo.ui.components.InkIcon
import com.circulo.ui.components.InkListRow
import com.circulo.ui.components.InkSheet
import com.circulo.ui.components.InkTextField
import com.circulo.ui.components.Rule
import com.circulo.ui.components.ScreenHeader
import com.circulo.ui.components.rememberCopyText
import com.circulo.ui.components.rememberPhotoPicker
import com.circulo.ui.contacts.ShareLocationDialog
import com.circulo.ui.privacy.CategoryPicker
import com.circulo.ui.util.peopleCount

private enum class SharedSheet { MEMBERS, WHAT_I_SHOW, INVITE }

/** Acción de grupo que llegará más adelante, con su explicación. */
private data class GroupAction(val icon: InkIcon, val label: String, val description: String, val steps: List<String>)

private val GroupActions = listOf(
    GroupAction(
        InkIcon.PIN,
        "Ubicación",
        "Envía dónde estás al grupo del círculo.",
        emptyList(),
    ),
    GroupAction(
        InkIcon.PHONE,
        "Llamada",
        "Una llamada de voz con todos los miembros del círculo.",
        listOf("Toca para llamar.", "A cada miembro le suena en Círculo.", "Entra quien pueda."),
    ),
    GroupAction(
        InkIcon.BELL,
        "Avisos",
        "Un tablón para lo importante: quedadas, cambios de planes, recordatorios.",
        listOf("Escribe el aviso.", "Llega como notificación privada.", "Se archiva al pasar la fecha."),
    ),
    GroupAction(
        InkIcon.FILE,
        "Archivos",
        "Fotos y documentos que el círculo quiere tener a mano.",
        listOf("Sube una foto o un documento.", "Solo lo ven los miembros.", "Se borra si sales del círculo."),
    ),
)

/**
 * Pantalla de un círculo compartido: sello, estado, acciones de grupo (próximamente) y
 * opciones: participantes, nombre, qué muestro, invitar y salir. Nadie es administrador.
 */
@Composable
fun SharedCircleScreen(viewModel: AppViewModel, circleId: String, onBack: () -> Unit, onOpenContact: (String) -> Unit) {
    val circles by viewModel.sharedCircles.collectAsState()
    val allSettings by viewModel.circleSettings.collectAsState()
    val contacts by viewModel.contacts.collectAsState()
    val me by viewModel.currentUid.collectAsState()
    val myProfile by viewModel.myProfile.collectAsState()
    val circle = circles.firstOrNull { it.id == circleId }
    val settings = allSettings[circleId] ?: CircleSettings(circleId)
    var sheet by remember { mutableStateOf<SharedSheet?>(null) }
    var action by remember { mutableStateOf<GroupAction?>(null) }
    var editing by remember { mutableStateOf(false) }
    var confirmLeave by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize()) {
        ScreenHeader(eyebrow = "Círculo compartido", title = circle?.displayName(settings).orEmpty(), onBack = onBack)
        if (circle == null) {
            Text("Este círculo ya no existe.", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(20.dp))
            return@Column
        }
        val entry = CircleEntry(
            id = circle.id,
            name = circle.displayName(settings),
            photo = circle.photo,
            memberCount = circle.memberIds.size,
            knownMembers = emptyList(),
            isShared = true,
            isPending = circle.isPending,
            missing = circle.missingToActivate,
        )
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                CircleSeal(entry, 128.dp)
                if (settings.alias.isNotBlank()) {
                    Text(
                        "Nombre oficial: ${circle.name}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    if (circle.isPending) {
                        "Pendiente: faltan ${circle.missingToActivate} para activarse"
                    } else {
                        "${circle.memberIds.size} participantes"
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (circle.isPending) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
            Rule()
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                GroupActions.forEach { groupAction ->
                    Column(
                        Modifier.clickable(role = Role.Button) { action = groupAction }.padding(6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            Modifier.size(50.dp).border(1.dp, MaterialTheme.colorScheme.onBackground, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) { InkGlyph(groupAction.icon, null) }
                        Spacer(Modifier.height(6.dp))
                        Text(groupAction.label, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            Rule()
            Column {
                CircleOption("Participantes", peopleCount(circle.memberIds.size)) { sheet = SharedSheet.MEMBERS }
                CircleOption("Foto y nombre", "El nombre oficial y el tuyo") { editing = true }
                CircleOption("Qué muestras", showSummary(settings)) { sheet = SharedSheet.WHAT_I_SHOW }
                CircleOption("Invitar", "Con tus contactos o el código ${circle.code}") { sheet = SharedSheet.INVITE }
            }
            InkButton(
                text = "Salir del círculo",
                style = InkButtonStyle.OUTLINED,
                icon = InkIcon.LEAVE,
                color = MaterialTheme.colorScheme.secondary,
                onClick = { confirmLeave = true },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(16.dp))
        }

        when (sheet) {
            SharedSheet.MEMBERS -> MembersSheet(viewModel, circle, me, contacts, onOpenContact) { sheet = null }

            SharedSheet.WHAT_I_SHOW -> InkSheet("Qué muestras", onDismiss = { sheet = null }) {
                Text(
                    "Lo ven los miembros que son tus contactos. Los demás solo ven tu nombre y tu foto.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                CategoryPicker(
                    selected = settings.categories.mapNotNull(Category::fromId).toSet(),
                    onChange = { selected ->
                        viewModel.saveCircleSettings(settings.copy(categories = Category.entries.filter { it in selected }.map { it.id }))
                    },
                )
            }

            SharedSheet.INVITE -> InviteSheet(viewModel, circle, contacts) { sheet = null }

            null -> Unit
        }
    }

    action?.let {
        if (it.icon == InkIcon.PIN) {
            ShareLocationDialog(target = circle?.displayName(settings) ?: "el círculo", me = myProfile, onDismiss = { action = null })
            return@let
        }
        ComingSoonDialog(title = it.label, description = it.description, steps = it.steps, onDismiss = { action = null })
    }
    if (editing && circle != null) {
        EditNameDialog(circle, settings, onSave = { name, alias, photo ->
            viewModel.renameCircle(circleId, name, alias, photo)
            editing = false
        }, onDismiss = { editing = false })
    }
    if (confirmLeave && circle != null) {
        ConfirmDialog(
            title = "¿Salir de «${circle.displayName(settings)}»?",
            text = "Dejarás de verlo y de compartir con él. Si solo quedara una persona, el círculo se borra.",
            confirmLabel = "Salir",
            onConfirm = {
                confirmLeave = false
                viewModel.leaveCircle(circleId)
                onBack()
            },
            onDismiss = { confirmLeave = false },
        )
    }
}

private fun showSummary(settings: CircleSettings): String {
    val labels = settings.categories.mapNotNull(Category::fromId).map { it.label.lowercase() }
    return if (labels.isEmpty()) "Solo lo básico" else labels.joinToString(", ").replaceFirstChar { it.uppercase() }
}

@Composable
private fun CircleOption(title: String, subtitle: String, onClick: () -> Unit) {
    InkListRow(
        title = title,
        subtitle = subtitle,
        trailing = { InkGlyph(InkIcon.CHEVRON, null, size = 18.dp) },
        onClick = onClick,
    )
}

@Composable
private fun MembersSheet(
    viewModel: AppViewModel,
    circle: SharedCircle,
    me: String?,
    contacts: List<UserProfile>,
    onOpenContact: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val members by remember(circle.id) { viewModel.circleMembers(circle.id) }.collectAsState(emptyList())
    val contactIds = contacts.map { it.uid }.toSet()
    val contactById = contacts.associateBy { it.uid }
    InkSheet("Participantes", onDismiss = onDismiss) {
        Text(
            "De quien no es tu contacto solo ves el nombre y la foto.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        members.forEach { member ->
            val isContact = member.uid in contactIds
            InkListRow(
                title = if (member.uid == me) "${member.firstName} (tú)" else member.firstName,
                subtitle = when {
                    member.uid == me -> null
                    isContact -> "Contacto · ver su tarjeta"
                    else -> "No es tu contacto"
                },
                leading = {
                    // Si es contacto, el mismo monograma que en Contactos; si no, solo se sabe su nombre.
                    val profile = contactById[member.uid]
                    if (profile != null) Avatar(profile, 40.dp) else Avatar(member.photo, member.firstName, 40.dp)
                },
                onClick = if (isContact) {
                    {
                        onDismiss()
                        onOpenContact(member.uid)
                    }
                } else {
                    null
                },
            )
        }
    }
}

@Composable
private fun InviteSheet(viewModel: AppViewModel, circle: SharedCircle, contacts: List<UserProfile>, onDismiss: () -> Unit) {
    val copyText = rememberCopyText()
    var selected by remember { mutableStateOf(setOf<String>()) }
    val candidates = contacts.filter { it.uid !in circle.memberIds }
    InkSheet("Invitar", onDismiss = onDismiss) {
        Text("Código del círculo", style = MaterialTheme.typography.titleMedium)
        Text(
            circle.code.toList().joinToString(" "),
            style = MaterialTheme.typography.displayLarge,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        InkButton(
            text = "Copiar código",
            style = InkButtonStyle.OUTLINED,
            onClick = {
                copyText(circle.code)
                viewModel.toast("Código copiado")
            },
            modifier = Modifier.fillMaxWidth(),
        )
        Rule()
        Text("Tus contactos", style = MaterialTheme.typography.titleMedium)
        if (candidates.isEmpty()) {
            Text("Todos tus contactos ya están en el círculo.", style = MaterialTheme.typography.bodyMedium)
        }
        candidates.forEach { contact ->
            val isSelected = contact.uid in selected
            CheckRow(contact.displayName, isSelected, onToggle = {
                selected = if (isSelected) selected - contact.uid else selected + contact.uid
            })
        }
        InkButton(
            text = "Invitar (${selected.size})",
            enabled = selected.isNotEmpty(),
            onClick = {
                viewModel.inviteToCircle(circle.id, selected.toList())
                onDismiss()
            },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun EditNameDialog(
    circle: SharedCircle,
    settings: CircleSettings,
    onSave: (name: String, alias: String, photo: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf(circle.name) }
    var alias by remember { mutableStateOf(settings.alias) }
    var photo by remember { mutableStateOf(circle.photo) }
    var photoSoon by remember { mutableStateOf(false) }
    val photoPicker = rememberPhotoPicker { photo = it }
    InkDialog(
        title = "Foto y nombre",
        onDismiss = onDismiss,
        confirm = { InkButton("Guardar", onClick = { onSave(name, alias, photo) }, enabled = name.isNotBlank()) },
        dismiss = { InkButton("Cancelar", onClick = onDismiss, style = InkButtonStyle.TEXT) },
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Avatar(photo, name, 56.dp)
            InkButton(
                "Cambiar foto",
                onClick = { if (photoPicker.isAvailable) photoPicker.launch() else photoSoon = true },
                style = InkButtonStyle.TEXT,
            )
            if (photo.isNotBlank()) InkButton("Quitar", onClick = { photo = "" }, style = InkButtonStyle.TEXT)
        }
        InkTextField(name, { name = it.take(MAX_NAME) }, "Nombre oficial (lo ven todos)")
        InkTextField(alias, { alias = it.take(MAX_NAME) }, "Tu nombre para el círculo (solo tú)")
    }
    if (photoSoon) {
        ComingSoonDialog(
            title = "Foto del círculo",
            description = "Elige una foto de tu galería o hazla con la cámara. La verán todos los miembros.",
            onDismiss = { photoSoon = false },
        )
    }
}

private const val MAX_NAME = 40
