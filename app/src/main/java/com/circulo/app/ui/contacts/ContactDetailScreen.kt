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

private enum class ContactSheet { THEIR_CARD, WHAT_I_SHARE }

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
 * Ficha de un contacto: cabecera, acciones rápidas y dos botones:
 * - "Su tarjeta": los datos que el contacto comparte contigo.
 * - "Lo que compartes": qué ve de ti (heredar / permitir / ocultar por categoría).
 * La papelera de arriba elimina el contacto.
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
            BigButton(
                emoji = "🪪",
                title = "Su tarjeta",
                subtitle = if (shared.isEmpty()) "Solo comparte lo básico contigo"
                else "Comparte contigo: " + shared.joinToString(", ") { it.label },
            ) { sheet = ContactSheet.THEIR_CARD }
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
                    ContactSheet.THEIR_CARD -> {
                        SheetTitle("Tarjeta de ${p.displayName}")
                        if (shared.isEmpty()) Text(
                            "${p.displayName} aún no comparte más datos contigo. Cuando te incluya en un círculo o te dé permiso, aparecerán aquí.",
                            textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                        )
                        ProfileDetails(p)
                    }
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
