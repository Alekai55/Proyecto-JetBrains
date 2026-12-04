package com.circulo.ui.circles

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.circulo.domain.Category
import com.circulo.domain.PrivacyResolver
import com.circulo.domain.PrivateCircle
import com.circulo.ui.AppViewModel
import com.circulo.ui.components.Avatar
import com.circulo.ui.components.CheckRow
import com.circulo.ui.components.ComingSoonDialog
import com.circulo.ui.components.ConfirmDialog
import com.circulo.ui.components.Eyebrow
import com.circulo.ui.components.InkButton
import com.circulo.ui.components.InkButtonStyle
import com.circulo.ui.components.InkGlyph
import com.circulo.ui.components.InkIcon
import com.circulo.ui.components.InkIconButton
import com.circulo.ui.components.InkListRow
import com.circulo.ui.components.InkSheet
import com.circulo.ui.components.InkTextField
import com.circulo.ui.components.Rule
import com.circulo.ui.components.ScreenHeader
import com.circulo.ui.components.rememberPhotoPicker
import com.circulo.ui.privacy.CategoryPicker

/**
 * Círculo privado: solo lo ve su dueño. Se centra en sus miembros y en qué compartes con cada
 * uno, porque alguien puede estar en varios círculos y gana el más generoso.
 */
@Composable
fun PrivateCircleScreen(viewModel: AppViewModel, circleId: String, onBack: () -> Unit, onOpenContact: (String) -> Unit) {
    val circles by viewModel.privateCircles.collectAsState()
    val contacts by viewModel.contacts.collectAsState()
    val privacyCircles by viewModel.privacyCircles.collectAsState()
    val privacy by viewModel.privacy.collectAsState()
    val circle = circles.firstOrNull { it.id == circleId }
    var editingMembers by remember { mutableStateOf(false) }
    var editingCategories by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var photoSoon by remember { mutableStateOf(false) }
    val currentCircle by rememberUpdatedState(circle)
    val photoPicker = rememberPhotoPicker { photo ->
        currentCircle?.let { viewModel.savePrivateCircle(it.copy(photo = photo)) }
    }

    Column(Modifier.fillMaxSize()) {
        ScreenHeader(eyebrow = "Círculo privado", title = circle?.name.orEmpty(), onBack = onBack) {
            if (circle != null) {
                InkIconButton(InkIcon.TRASH, "Eliminar círculo", tint = MaterialTheme.colorScheme.secondary) { confirmDelete = true }
            }
        }
        if (circle == null) {
            Text("Este círculo ya no existe.", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(20.dp))
            return@Column
        }
        val members = contacts.filter { it.uid in circle.memberIds }
        val categories = circle.categories.mapNotNull(Category::fromId).toSet()
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                InkGlyph(InkIcon.LOCK, null, size = 18.dp, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.width(8.dp))
                Text(
                    "Solo lo ves tú. Nadie sabe que está en este círculo.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircleSeal(
                    CircleEntry(circle.id, circle.name, circle.photo, circle.memberIds.size, emptyList(), isShared = false),
                    72.dp,
                )
                InkButton(
                    "Cambiar foto",
                    onClick = { if (photoPicker.isAvailable) photoPicker.launch() else photoSoon = true },
                    style = InkButtonStyle.TEXT,
                )
                if (circle.photo.isNotBlank()) {
                    InkButton("Quitar", onClick = { viewModel.savePrivateCircle(circle.copy(photo = "")) }, style = InkButtonStyle.TEXT)
                }
            }
            var name by remember(circle.id) { mutableStateOf(circle.name) }
            InkTextField(value = name, onValueChange = { name = it.take(MAX_CIRCLE_NAME) }, label = "Nombre del círculo")
            if (name.isNotBlank() && name != circle.name) {
                InkButton("Guardar nombre", onClick = { viewModel.savePrivateCircle(circle.copy(name = name.trim())) })
            }
            InkListRow(
                title = "Lo que ve este círculo",
                subtitle = if (categories.isEmpty()) "Solo lo básico" else categories.joinToString(", ") { it.label.lowercase() },
                trailing = { InkGlyph(InkIcon.PENCIL, "Cambiar", size = 18.dp) },
                onClick = { editingCategories = true },
            )
            Rule()
            Row(verticalAlignment = Alignment.CenterVertically) {
                Eyebrow("Qué compartes con cada uno", Modifier.weight(1f))
                InkButton("Miembros", onClick = { editingMembers = true }, style = InkButtonStyle.TEXT, icon = InkIcon.PLUS)
            }
            if (members.isEmpty()) {
                Text("Aún no hay nadie en este círculo.", style = MaterialTheme.typography.bodyLarge)
            }
            members.forEach { member ->
                val seen = PrivacyResolver.categoriesFor(member.uid, privacyCircles, privacy)
                val extra = seen - categories
                InkListRow(
                    title = member.displayName,
                    subtitle = buildString {
                        append(if (seen.isEmpty()) "Solo lo básico" else "Ve ${seen.size} de ${Category.entries.size}")
                        if (extra.isNotEmpty()) {
                            append(" · también " + extra.joinToString(", ") { it.label.lowercase() } + " por otro círculo")
                        }
                    },
                    leading = { Avatar(member, 40.dp) },
                    trailing = { InkGlyph(InkIcon.CHEVRON, null, size = 18.dp) },
                    onClick = { onOpenContact(member.uid) },
                )
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    if (circle != null && editingMembers) {
        InkSheet("Miembros", onDismiss = { editingMembers = false }) {
            contacts.forEach { contact ->
                val isMember = contact.uid in circle.memberIds
                CheckRow(contact.displayName, isMember, onToggle = {
                    val ids = if (isMember) circle.memberIds - contact.uid else circle.memberIds + contact.uid
                    viewModel.savePrivateCircle(circle.copy(memberIds = ids))
                })
            }
        }
    }
    if (circle != null && editingCategories) {
        InkSheet("Lo que ve ${circle.name}", onDismiss = { editingCategories = false }) {
            CategoryPicker(
                selected = circle.categories.mapNotNull(Category::fromId).toSet(),
                onChange = { selected -> viewModel.savePrivateCircle(circle.withCategories(selected)) },
            )
        }
    }
    if (photoSoon) {
        ComingSoonDialog(
            title = "Foto del círculo",
            description = "Elige una foto de tu galería. Solo la verás tú.",
            onDismiss = { photoSoon = false },
        )
    }
    if (circle != null && confirmDelete) {
        ConfirmDialog(
            title = "¿Eliminar «${circle.name}»?",
            text = "Tus contactos no se borran, solo el círculo. Dejarán de ver lo que este círculo les permitía.",
            confirmLabel = "Eliminar",
            onConfirm = {
                confirmDelete = false
                viewModel.deletePrivateCircle(circle.id)
                onBack()
            },
            onDismiss = { confirmDelete = false },
        )
    }
}

internal fun PrivateCircle.withCategories(selected: Set<Category>): PrivateCircle =
    copy(categories = Category.entries.filter { it in selected }.map { it.id })

internal const val MAX_CIRCLE_NAME = 40
