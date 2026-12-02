package com.circulo.app.ui.groups

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.circulo.app.data.CirclesView
import com.circulo.app.data.displayName
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.circulo.app.data.Category
import com.circulo.app.data.CircleTemplate
import com.circulo.app.data.ContactGroup
import com.circulo.app.ui.privacy.CategoryPicker
import com.circulo.app.ui.AppViewModel
import com.circulo.app.ui.components.Avatar
import com.circulo.app.ui.components.BackTopBar
import com.circulo.app.ui.components.EmptyState
import com.circulo.app.util.Actions

private val Presets = listOf("👨‍👩‍👧" to "Familia", "🍻" to "Amigos", "💼" to "Trabajo", "🎓" to "Estudios")
private val Emojis = listOf("👥", "👨‍👩‍👧", "🍻", "💼", "🎓", "⚽", "🎮", "🏡", "❤️", "🎸", "🏖️", "⭐")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupsScreen(
    vm: AppViewModel,
    onEdit: (String) -> Unit,
    onOpenContact: (String) -> Unit,
    onCreateShared: () -> Unit,
    onOpenShared: (String) -> Unit,
) {
    val groups by vm.groups.collectAsStateWithLifecycle()
    val contacts by vm.contacts.collectAsStateWithLifecycle()
    val shared by vm.sharedCircles.collectAsStateWithLifecycle()
    val sharedSettings by vm.circleSettings.collectAsStateWithLifecycle()
    val invites by vm.circleInvites.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    var newMenu by remember { mutableStateOf(false) }
    var joining by remember { mutableStateOf(false) }
    val byUid = contacts.associateBy { it.uid }

    // Privados y compartidos juntos, ordenados por nombre
    val entries = remember(groups, shared, sharedSettings, contacts) {
        val priv = groups.map { g ->
            val ms = g.memberIds.mapNotNull { byUid[it] }
            CircleEntry("p:" + g.id, g.emoji, g.name, ms.map { it.photo to it.fullName }, g.memberIds.size, shared = false)
        }
        val shr = shared.map { c ->
            val ms = c.memberIds.mapNotNull { byUid[it] }
            CircleEntry(
                "s:" + c.id, c.emoji, c.displayName(sharedSettings[c.id]), ms.map { it.photo to it.fullName },
                c.memberIds.size, shared = true, pending = c.pending, missing = c.missingToActivate, photo = c.photo,
            )
        }
        (shr + priv).sortedBy { it.name.lowercase() }
    }
    val open: (CircleEntry) -> Unit = { e ->
        if (e.key.startsWith("s:")) onOpenShared(e.key.removePrefix("s:")) else onEdit(e.key.removePrefix("p:"))
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Mis Círculos") }) },
        floatingActionButton = {
            Box {
                ExtendedFloatingActionButton(onClick = { newMenu = true }, icon = { Icon(Icons.Default.GroupAdd, null) }, text = { Text("Nuevo círculo") })
                DropdownMenu(newMenu, { newMenu = false }) {
                    DropdownMenuItem(
                        text = { Column { Text("Compartido"); Text("Todos ven el círculo y quién está", style = MaterialTheme.typography.bodySmall) } },
                        leadingIcon = { Icon(Icons.Default.Groups, null) },
                        onClick = { newMenu = false; onCreateShared() },
                    )
                    DropdownMenuItem(
                        text = { Column { Text("Privado"); Text("Solo lo ves tú; nadie sabe que está", style = MaterialTheme.typography.bodySmall) } },
                        leadingIcon = { Icon(Icons.Default.Lock, null) },
                        onClick = { newMenu = false; onEdit("") },
                    )
                    DropdownMenuItem(
                        text = { Text("Unirme con código") },
                        leadingIcon = { Icon(Icons.Default.Key, null) },
                        onClick = { newMenu = false; joining = true },
                    )
                }
            }
        },
    ) { pad ->
        val header: @Composable () -> Unit = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (invites.isNotEmpty()) {
                    Text("📨 Invitaciones", style = MaterialTheme.typography.titleMedium)
                    invites.forEach { CircleInviteCard(vm, it) }
                }
                if (entries.isEmpty()) {
                    EmptyState("🫂", "Organiza a tu gente", "Crea un círculo compartido con tu grupo o uno privado para clasificar a tus contactos.") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Presets.forEach { (e, n) ->
                                AssistChip(onClick = { vm.saveGroup(ContactGroup(name = n, emoji = e)) }, label = { Text("$e $n") })
                            }
                        }
                    }
                }
            }
        }
        val contentPad = PaddingValues(16.dp, 8.dp, 16.dp, 96.dp)

        when (settings.circlesView) {
            CirclesView.DIAL -> Column(
                Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState()).padding(contentPad),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                header()
                if (entries.isNotEmpty()) {
                    CircleDial(entries, open, Modifier.widthIn(max = 420.dp).padding(8.dp))
                    Text(
                        "Gira el dial o toca un círculo · toca el centro para abrirlo",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
            CirclesView.GRID -> LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.padding(pad).fillMaxSize(),
                contentPadding = contentPad,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(span = { GridItemSpan(maxLineSpan) }) { header() }
                gridItems(entries, key = { it.key }) { e -> CircleGridCard(e) { open(e) } }
            }
            CirclesView.LIST -> LazyColumn(Modifier.padding(pad).fillMaxSize(), contentPadding = contentPad) {
                item { header() }
                items(entries, key = { it.key }) { e -> CircleListRow(e) { open(e) } }
            }
        }
    }
    if (joining) JoinByCodeDialog(vm, onDismiss = { joining = false })
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GroupEditScreen(vm: AppViewModel, id: String, onBack: () -> Unit) {
    val groups by vm.groups.collectAsStateWithLifecycle()
    val contacts by vm.contacts.collectAsStateWithLifecycle()
    val existing = groups.firstOrNull { it.id == id }
    var g by remember(existing?.id) {
        mutableStateOf(existing ?: ContactGroup(categories = CircleTemplate.CLOSE.categories.map { it.id }))
    }
    var confirmDelete by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            BackTopBar(if (id.isBlank()) "Nuevo grupo" else "Editar grupo", onBack) {
                if (id.isNotBlank()) IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Default.Delete, "Eliminar") }
            }
        },
        bottomBar = {
            Surface(tonalElevation = 3.dp) {
                Button(
                    onClick = { vm.saveGroup(g); onBack() }, enabled = g.name.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp).height(52.dp),
                ) { Text("Guardar") }
            }
        },
    ) { pad ->
        LazyColumn(Modifier.padding(pad), contentPadding = PaddingValues(16.dp)) {
            item {
                OutlinedTextField(g.name, { g = g.copy(name = it) }, label = { Text("Nombre del grupo") },
                    singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(12.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Emojis.forEach { e -> FilterChip(g.emoji == e, { g = g.copy(emoji = e) }, { Text(e, fontSize = 18.sp) }) }
                }
                Spacer(Modifier.height(16.dp))
                Text("Qué ven de ti", style = MaterialTheme.typography.titleSmall)
                CategoryPicker(
                    selected = g.categories.mapNotNull { Category.of(it) }.toSet(),
                    onChange = { set -> g = g.copy(categories = Category.entries.filter { it in set }.map { it.id }) },
                )
                Spacer(Modifier.height(16.dp))
                Text("Miembros (${g.memberIds.size})", style = MaterialTheme.typography.titleSmall)
            }
            items(contacts, key = { it.uid }) { c ->
                val checked = c.uid in g.memberIds
                ListItem(
                    modifier = Modifier.clickable {
                        g = g.copy(memberIds = if (checked) g.memberIds - c.uid else g.memberIds + c.uid)
                    },
                    leadingContent = { Avatar(c.photo, c.fullName, 40.dp) },
                    headlineContent = { Text(c.displayName) },
                    trailingContent = { Checkbox(checked, null) },
                )
            }
        }
    }

    if (confirmDelete) AlertDialog(
        onDismissRequest = { confirmDelete = false },
        title = { Text("¿Eliminar «${g.name}»?") },
        text = { Text("Los contactos no se borran, solo el grupo.") },
        confirmButton = { TextButton(onClick = { vm.deleteGroup(id); confirmDelete = false; onBack() }) { Text("Eliminar") } },
        dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancelar") } },
    )
}
