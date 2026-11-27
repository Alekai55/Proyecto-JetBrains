package com.circulo.app.ui.contacts

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.circulo.app.ui.AppViewModel
import com.circulo.app.ui.components.BackTopBar
import com.circulo.app.ui.privacy.WhatTheySeeCard

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ContactDetailScreen(vm: AppViewModel, uid: String, onBack: () -> Unit) {
    val contacts by vm.contacts.collectAsStateWithLifecycle()
    val groups by vm.groups.collectAsStateWithLifecycle()
    val p = contacts.firstOrNull { it.uid == uid }
    var menu by remember { mutableStateOf(false) }
    var confirmRemove by remember { mutableStateOf(false) }

    Scaffold(topBar = {
        BackTopBar(p?.displayName ?: "", onBack) {
            IconButton(onClick = { menu = true }) { Icon(Icons.Default.MoreVert, "Más") }
            DropdownMenu(menu, { menu = false }) {
                DropdownMenuItem(text = { Text("Eliminar contacto") }, onClick = { menu = false; confirmRemove = true })
            }
        }
    }) { pad ->
        if (p == null) {
            Box(Modifier.padding(pad).fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
            return@Scaffold
        }
        Column(
            Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            ProfileHeader(p)
            QuickActions(p)

            if (groups.isNotEmpty()) {
                Text("Grupos", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    groups.forEach { g ->
                        FilterChip(
                            selected = uid in g.memberIds,
                            onClick = { vm.toggleMember(g.id, uid) },
                            label = { Text("${g.emoji} ${g.name}") },
                        )
                    }
                }
            }
            ProfileDetails(p)
            WhatTheySeeCard(vm, p)
            Spacer(Modifier.height(24.dp))
        }
    }

    if (confirmRemove && p != null) AlertDialog(
        onDismissRequest = { confirmRemove = false },
        title = { Text("¿Eliminar a ${p.displayName}?") },
        text = { Text("Dejaréis de ver los datos el uno del otro. Podéis volver a agregaros con el código.") },
        confirmButton = { TextButton(onClick = { confirmRemove = false; vm.removeContact(uid); onBack() }) { Text("Eliminar") } },
        dismissButton = { TextButton(onClick = { confirmRemove = false }) { Text("Cancelar") } },
    )
}
