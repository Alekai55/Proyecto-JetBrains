package com.circulo.app.ui.contacts

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.circulo.app.data.Category
import com.circulo.app.data.UserProfile
import com.circulo.app.ui.AppViewModel
import com.circulo.app.ui.components.BackTopBar
import com.circulo.app.ui.privacy.WhatTheySeeCard

private enum class ContactSheet { WHAT_I_SHARE }

/** Categorías con algún dato visible: lo que este contacto comparte conmigo. */
private fun UserProfile.sharedCategories(): List<Category> =
    Category.entries.filter { c ->
        c.project(this).filterKeys { it != "mediaWeek" }.values.any { v ->
            when (v) {
                is List<*> -> v.isNotEmpty()
                else -> v.toString().isNotBlank() && v.toString() != com.circulo.app.data.Relationship.NO_DICE.name
            }
        }
    }

/**
 * Ficha de un contacto: cabecera, acciones rápidas, SU TARJETA a la vista (lo que te comparte
 * y qué no) y abajo el botón "Lo que compartes con…". La papelera de arriba elimina el contacto.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContactDetailScreen(vm: AppViewModel, uid: String, onBack: () -> Unit) {
    val contacts by vm.contacts.collectAsStateWithLifecycle()
    val me by vm.myProfile.collectAsStateWithLifecycle()
    val p = contacts.firstOrNull { it.uid == uid }
    var confirmRemove by remember { mutableStateOf(false) }
    var sheet by remember { mutableStateOf<ContactSheet?>(null) }

    Scaffold(topBar = {
        BackTopBar(p?.displayName ?: "", onBack) {
            IconButton(onClick = { confirmRemove = true }) {
                Icon(Icons.Default.Delete, "Eliminar contacto", tint = MaterialTheme.colorScheme.error)
            }
        }
    }) { pad ->
        if (p == null) {
            Box(Modifier.padding(pad).fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
            return@Scaffold
        }
        val shared = p.sharedCategories()
        Column(
            Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            ProfileHeader(p)
            QuickActions(p, me)

            // Su tarjeta: lo que esta persona comparte contigo, directamente a la vista
            Text(
                "🪪 Tarjeta de ${p.displayName}", style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
            )
            if (shared.isEmpty()) OutlinedCard(Modifier.fillMaxWidth()) {
                Text(
                    "${p.displayName} todavía solo comparte contigo lo básico (nombre, foto y estado).\n\n" +
                        "Cuando te dé permiso o te incluya en uno de sus círculos, sus datos aparecerán aquí al momento.",
                    textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                )
            } else ProfileDetails(p)

            val hidden = Category.entries - shared.toSet()
            if (shared.isNotEmpty() && hidden.isNotEmpty()) OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth().padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("🔒 No comparte contigo", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        hidden.joinToString("  ·  ") { "${it.emoji} ${it.label}" },
                        style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Abajo: lo que tú compartes con esta persona
            BigButton(
                emoji = "🔒",
                title = "Lo que compartes con ${p.displayName}",
                subtitle = "Elige qué datos tuyos ve",
            ) { sheet = ContactSheet.WHAT_I_SHARE }
            Spacer(Modifier.height(24.dp))
        }

        if (sheet != null) ModalBottomSheet(onDismissRequest = { sheet = null }) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 24.dp)) {
                when (sheet) {
                    ContactSheet.WHAT_I_SHARE -> {
                        SheetTitle("Lo que compartes con ${p.displayName}")
                        WhatTheySeeCard(vm, p)
                    }
                    null -> Unit
                }
            }
        }
    }

    if (confirmRemove && p != null) AlertDialog(
        onDismissRequest = { confirmRemove = false },
        icon = { Icon(Icons.Default.Delete, null) },
        title = { Text("¿Eliminar a ${p.displayName}?") },
        text = { Text("Dejaréis de ver los datos el uno del otro. Podéis volver a agregaros con el código.") },
        confirmButton = { TextButton(onClick = { confirmRemove = false; vm.removeContact(uid); onBack() }) { Text("Eliminar") } },
        dismissButton = { TextButton(onClick = { confirmRemove = false }) { Text("Cancelar") } },
    )
}

@Composable
private fun SheetTitle(text: String) = Text(
    text, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center,
    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
)

@Composable
private fun BigButton(emoji: String, title: String, subtitle: String, onClick: () -> Unit) {
    ElevatedCard(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(emoji, style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.Default.ChevronRight, null)
        }
    }
}
