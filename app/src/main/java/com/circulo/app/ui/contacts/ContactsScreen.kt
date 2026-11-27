package com.circulo.app.ui.contacts

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.clickable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.circulo.app.data.UserProfile
import com.circulo.app.ui.AppViewModel
import com.circulo.app.ui.components.Avatar
import com.circulo.app.ui.components.EmptyState
import com.circulo.app.util.Actions
import com.circulo.app.util.Birthdays

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContactsScreen(vm: AppViewModel, onOpen: (String) -> Unit, onAdd: () -> Unit) {
    val contacts by vm.contacts.collectAsStateWithLifecycle()
    val groups by vm.groups.collectAsStateWithLifecycle()
    val requests by vm.requests.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    var groupFilter by rememberSaveable { mutableStateOf<String?>(null) }
    val ctx = LocalContext.current

    val filtered = contacts.filter { c ->
        (groupFilter == null || groups.firstOrNull { it.id == groupFilter }?.memberIds?.contains(c.uid) == true) &&
            (query.isBlank() || listOf(c.fullName, c.alias, c.job, c.phone).any { it.contains(query, ignoreCase = true) })
    }
    val upcoming = contacts.mapNotNull { c -> Birthdays.daysUntil(c.birthday)?.takeIf { it <= 14 }?.let { c to it } }
        .sortedBy { it.second }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Mi círculo") }) },
        floatingActionButton = {
            ExtendedFloatingActionButton(onClick = onAdd, icon = { Icon(Icons.Default.PersonAdd, null) }, text = {
                Text(if (requests.isNotEmpty()) "Solicitudes (${requests.size})" else "Agregar")
            })
        },
    ) { pad ->
        LazyColumn(Modifier.padding(pad), contentPadding = PaddingValues(bottom = 96.dp)) {
            item {
                OutlinedTextField(
                    query, { query = it }, placeholder = { Text("Buscar por nombre, alias, trabajo…") },
                    leadingIcon = { Icon(Icons.Default.Search, null) }, singleLine = true,
                    trailingIcon = { if (query.isNotEmpty()) IconButton(onClick = { query = "" }) { Icon(Icons.Default.Close, "Borrar") } },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    shape = MaterialTheme.shapes.extraLarge,
                )
            }
            if (groups.isNotEmpty()) item {
                LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item { FilterChip(groupFilter == null, { groupFilter = null }, { Text("Todos") }) }
                    items(groups, key = { it.id }) { g ->
                        FilterChip(groupFilter == g.id, { groupFilter = if (groupFilter == g.id) null else g.id }, { Text("${g.emoji} ${g.name}") })
                    }
                }
            }
            if (upcoming.isNotEmpty() && query.isBlank()) item {
                Card(
                    Modifier.fillMaxWidth().padding(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("🎂 Próximos cumpleaños", style = MaterialTheme.typography.titleSmall)
                        upcoming.forEach { (c, d) ->
                            Text("${c.displayName} · ${Birthdays.pretty(c.birthday)} · ${Birthdays.countdown(c.birthday)}")
                        }
                    }
                }
            }
            if (contacts.isEmpty()) item {
                EmptyState("👋", "Tu círculo está vacío", "Comparte tu código o pide el de tu familia y amigos para empezar.") {
                    Button(onClick = onAdd) { Text("Agregar a alguien") }
                }
            }
            items(filtered, key = { it.uid }) { c ->
                ContactRow(c, onClick = { onOpen(c.uid) }, onCall = { Actions.call(ctx, c.phone) })
            }
        }
    }
}

@Composable
fun ContactRow(c: UserProfile, onClick: () -> Unit, onCall: () -> Unit) {
    ListItem(
        modifier = Modifier.clickable(onClick = onClick),
        leadingContent = { Avatar(c.photo, c.fullName, 48.dp) },
        headlineContent = { Text(c.displayName, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        supportingContent = {
            val sub = c.status.ifBlank { listOf(c.job, if (c.alias.isNotBlank()) c.fullName else "").filter { it.isNotBlank() }.joinToString(" · ") }
            if (sub.isNotBlank()) Text(sub, maxLines = 1, overflow = TextOverflow.Ellipsis)
        },
        trailingContent = {
            if (c.phone.isNotBlank()) IconButton(onClick = onCall) {
                Icon(Icons.Default.Call, "Llamar", tint = MaterialTheme.colorScheme.primary)
            }
        },
    )
}


