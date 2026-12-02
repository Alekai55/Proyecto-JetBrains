package com.circulo.app.ui.groups

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
    val shared by vm.sharedCircles.collectAsStateWithLifecycle()
    val sharedSettings by vm.circleSettings.collectAsStateWithLifecycle()
    val invites by vm.circleInvites.collectAsStateWithLifecycle()
    var newMenu by remember { mutableStateOf(false) }
    var joining by remember { mutableStateOf(false) }
    val groups by vm.groups.collectAsStateWithLifecycle()
    val contacts by vm.contacts.collectAsStateWithLifecycle()
    val ctx = LocalContext.current
    val byUid = contacts.associateBy { it.uid }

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
        LazyColumn(
            Modifier.padding(pad), contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (invites.isNotEmpty()) {
                item { Text("📨 Invitaciones", style = MaterialTheme.typography.titleMedium) }
                items(invites, key = { "i" + it.id }) { CircleInviteCard(vm, it) }
            }
            if (shared.isNotEmpty()) {
                item { Text("🫂 Compartidos", style = MaterialTheme.typography.titleMedium) }
                items(shared, key = { "s" + it.id }) { c -> SharedCircleCard(c, sharedSettings[c.id]) { onOpenShared(c.id) } }
            }
            if (groups.isNotEmpty() && (shared.isNotEmpty() || invites.isNotEmpty())) item {
                Text("🔒 Privados", style = MaterialTheme.typography.titleMedium)
            }
            if (groups.isEmpty() && shared.isEmpty()) item {
                EmptyState("🫂", "Organiza a tu gente", "Crea grupos como Familia o Amigos y añádelos como widget en tu pantalla de inicio.") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Presets.forEach { (e, n) ->
                            AssistChip(onClick = { vm.saveGroup(ContactGroup(name = n, emoji = e)) }, label = { Text("$e $n") })
                        }
                    }
                }
            }
            items(groups, key = { it.id }) { g ->
                val members = g.memberIds.mapNotNull { byUid[it] }
                ElevatedCard(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(start = 16.dp, top = 12.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(g.emoji, fontSize = 24.sp)
                        Spacer(Modifier.width(8.dp))
                        Text(g.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        Text("${members.size}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        IconButton(onClick = { onEdit(g.id) }) { Icon(Icons.Default.Edit, "Editar") }
                    }
                    if (members.isEmpty()) {
                        Text("Sin miembros todavía", Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else LazyRow(
                        contentPadding = PaddingValues(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(members, key = { it.uid }) { m ->
                            Column(
                                Modifier.width(72.dp).clickable { onOpenContact(m.uid) },
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Box {
                                    Avatar(m.photo, m.fullName, 56.dp)
                                    if (m.phone.isNotBlank()) SmallFloatingActionButton(
                                        onClick = { Actions.call(ctx, m.phone) },
                                        modifier = Modifier.size(26.dp).align(Alignment.BottomEnd),
                                    ) { Icon(Icons.Default.Call, "Llamar", Modifier.size(14.dp)) }
                                }
                                Text(m.displayName, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
                            }
                        }
                    }
                }
            }
            if (groups.isNotEmpty()) item {
                Text(
                    "💡 Mantén pulsado en tu pantalla de inicio → Widgets → Círculo para tener un grupo a mano.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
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
