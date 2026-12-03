package com.circulo.app.ui.groups

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import com.circulo.app.ui.components.ExpandableSection
import com.circulo.app.data.PrivacyResolver
import com.circulo.app.ui.components.SectionCard
import com.circulo.app.ui.privacy.TemplatePicker
import com.circulo.app.util.Images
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
            CircleEntry("p:" + g.id, g.emoji, g.name, ms.map { it.photo to it.fullName }, g.memberIds.size, shared = false, photo = g.photo)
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
        topBar = { CenterAlignedTopAppBar(title = { Text("Mis Círculos") }) },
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
                    CircleLegend()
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
                item(span = { GridItemSpan(maxLineSpan) }) { Column { header(); if (entries.isNotEmpty()) CircleLegend() } }
                gridItems(entries, key = { it.key }) { e -> CircleGridCard(e) { open(e) } }
            }
            CirclesView.LIST -> LazyColumn(Modifier.padding(pad).fillMaxSize(), contentPadding = contentPad) {
                item { Column { header(); if (entries.isNotEmpty()) CircleLegend() } }
                items(entries, key = { it.key }) { e -> CircleListRow(e) { open(e) } }
            }
        }
    }
    if (joining) JoinByCodeDialog(vm, onDismiss = { joining = false })
}

private enum class GroupSheet { MEMBERS, SHARING }

/**
 * Círculo privado (agrupación de contactos que solo ves tú). Lo principal:
 * foto/icono y nombre → miembros bien visibles → "Qué compartes con cada uno".
 * Los permisos del círculo (plantillas y categorías) quedan dentro de ese botón, en segundo plano.
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun GroupEditScreen(vm: AppViewModel, id: String, onBack: () -> Unit) {
    val groups by vm.groups.collectAsStateWithLifecycle()
    val contacts by vm.contacts.collectAsStateWithLifecycle()
    val allGroups by vm.privacyGroups.collectAsStateWithLifecycle()
    val privacy by vm.privacy.collectAsStateWithLifecycle()
    val existing = groups.firstOrNull { it.id == id }
    var g by remember(existing?.id) {
        mutableStateOf(existing ?: ContactGroup(categories = CircleTemplate.CLOSE.categories.map { it.id }))
    }
    var confirmDelete by remember { mutableStateOf(false) }
    var sheet by remember { mutableStateOf<GroupSheet?>(null) }
    val ctx = LocalContext.current
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) Images.uriToBase64(ctx, uri)?.let { g = g.copy(photo = it) }
    }
    fun pickPhoto() = picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    val selected = g.categories.mapNotNull { Category.of(it) }.toSet()
    val setCats: (Set<Category>) -> Unit = { set -> g = g.copy(categories = Category.entries.filter { it in set }.map { it.id }) }
    val members = contacts.filter { it.uid in g.memberIds }
    // Cálculo con el círculo tal y como está editándose (aún sin guardar)
    val effGroups = allGroups.filter { it.id != g.id || g.id.isBlank() } + g

    Scaffold(
        topBar = {
            BackTopBar(if (id.isBlank()) "Nuevo círculo" else "Editar círculo", onBack) {
                if (id.isNotBlank()) IconButton(onClick = { confirmDelete = true }) {
                    Icon(Icons.Default.Delete, "Eliminar", tint = MaterialTheme.colorScheme.error)
                }
            }
        },
        bottomBar = {
            Surface(tonalElevation = 3.dp) {
                Button(
                    onClick = { vm.saveGroup(g); onBack() }, enabled = g.name.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp).heightIn(min = 52.dp),
                ) { Text("Guardar") }
            }
        },
    ) { pad ->
        Column(
            Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Foto o icono + nombre
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Box {
                    CircleAvatar(g.photo, g.emoji, 112.dp, Modifier.clickable { pickPhoto() })
                    SmallFloatingActionButton(onClick = { pickPhoto() }, modifier = Modifier.align(Alignment.BottomEnd)) {
                        Icon(Icons.Default.PhotoCamera, "Cambiar foto")
                    }
                }
                if (g.photo.isNotBlank()) TextButton(onClick = { g = g.copy(photo = "") }) { Text("Quitar foto y usar icono") }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    g.name, { g = g.copy(name = it.take(40)) }, label = { Text("Nombre del círculo") },
                    singleLine = true, modifier = Modifier.fillMaxWidth(),
                )
            }
            ExpandableSection(emoji = g.emoji, title = "Icono", subtitle = "Se usa si el círculo no tiene foto") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                ) {
                    Emojis.forEach { e -> FilterChip(g.emoji == e, { g = g.copy(emoji = e) }, { Text(e, fontSize = 18.sp) }) }
                }
            }

            // Miembros, lo más visible
            SectionCard("Miembros (${members.size})") {
                if (members.isEmpty()) Text(
                    "Aún no hay nadie. Añade contactos para agruparlos.",
                    textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                ) else FlowRow(
                    Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    members.forEach { m ->
                        Column(Modifier.width(72.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Avatar(m.photo, m.fullName, 60.dp)
                            Text(
                                m.displayName, style = MaterialTheme.typography.labelMedium, maxLines = 1,
                                overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
                FilledTonalButton(
                    onClick = { sheet = GroupSheet.MEMBERS },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                ) { Icon(Icons.Default.GroupAdd, null); Spacer(Modifier.width(8.dp)); Text("Añadir o quitar miembros") }
            }

            ElevatedCard(onClick = { sheet = GroupSheet.SHARING }, modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("🔒", style = MaterialTheme.typography.headlineSmall)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Qué compartes con cada uno", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Datos que ve cada miembro y permisos del círculo",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Icon(Icons.Default.ChevronRight, null)
                }
            }
        }

        if (sheet != null) ModalBottomSheet(onDismissRequest = { sheet = null }) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 24.dp)) {
                when (sheet) {
                    GroupSheet.MEMBERS -> {
                        SheetTitle("Miembros")
                        if (contacts.isEmpty()) Text("Aún no tienes contactos.", Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                        contacts.forEach { c ->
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
                    GroupSheet.SHARING -> {
                        SheetTitle("Qué compartes con cada uno")
                        if (members.isEmpty()) Text(
                            "Añade miembros para ver qué datos compartes con cada uno.",
                            Modifier.fillMaxWidth().padding(bottom = 12.dp), textAlign = TextAlign.Center,
                        )
                        members.forEach { m ->
                            val cats = PrivacyResolver.categoriesFor(m.uid, effGroups, privacy)
                            ListItem(
                                leadingContent = { Avatar(m.photo, m.fullName, 40.dp) },
                                headlineContent = { Text(m.displayName) },
                                supportingContent = {
                                    Text(
                                        if (cats.isEmpty()) "Solo lo básico"
                                        else Category.entries.filter { it in cats }.joinToString(" ") { it.emoji },
                                    )
                                },
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Permisos del círculo", style = MaterialTheme.typography.titleSmall,
                            textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
                        )
                        Text(
                            "Lo que este círculo permite ver. Si alguien está en varios círculos, gana el más generoso; " +
                                "las excepciones de cada contacto mandan.",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        )
                        TemplatePicker(selected, setCats)
                        Spacer(Modifier.height(8.dp))
                        ExpandableSection(
                            emoji = "👁️", title = "Qué ve este círculo de ti",
                            subtitle = "${selected.size} de ${Category.entries.size} categorías · lo básico siempre",
                        ) {
                            Column(Modifier.padding(horizontal = 8.dp)) { CategoryPicker(selected, setCats, showTemplates = false) }
                        }
                    }
                    null -> Unit
                }
            }
        }
    }

    if (confirmDelete) AlertDialog(
        onDismissRequest = { confirmDelete = false },
        title = { Text("¿Eliminar «${g.name}»?") },
        text = { Text("Los contactos no se borran, solo el círculo.") },
        confirmButton = { TextButton(onClick = { vm.deleteGroup(id); confirmDelete = false; onBack() }) { Text("Eliminar") } },
        dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancelar") } },
    )
}

@Composable
private fun SheetTitle(text: String) = Text(
    text, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center,
    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
)
