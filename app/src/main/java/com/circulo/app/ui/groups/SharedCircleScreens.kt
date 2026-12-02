package com.circulo.app.ui.groups

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.circulo.app.data.*
import com.circulo.app.ui.AppViewModel
import com.circulo.app.ui.components.Avatar
import com.circulo.app.ui.components.BackTopBar
import com.circulo.app.ui.components.SectionCard
import com.circulo.app.ui.privacy.CategoryPicker
import com.circulo.app.util.Actions

internal val CircleEmojis = listOf("👥", "👨‍👩‍👧", "🍻", "💼", "🎓", "⚽", "🎮", "🏡", "❤️", "🎸", "🏖️", "⭐")

private fun Set<Category>.ids() = Category.entries.filter { it in this }.map { it.id }
private fun List<String>.cats() = mapNotNull { Category.of(it) }.toSet()

/** Crear un círculo compartido: nombre, qué muestro y a quién invito. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SharedCircleCreateScreen(vm: AppViewModel, onBack: () -> Unit, onCreated: (String) -> Unit) {
    val contacts by vm.contacts.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    var name by remember { mutableStateOf("") }
    var emoji by remember { mutableStateOf(CircleEmojis.first()) }
    var cats by remember { mutableStateOf(CircleTemplate.CLOSE.categories) }
    var invite by remember { mutableStateOf(setOf<String>()) }

    Scaffold(
        topBar = { BackTopBar("Nuevo círculo compartido", onBack) },
        bottomBar = {
            Surface(tonalElevation = 3.dp) {
                Button(
                    onClick = { vm.createSharedCircle(name, emoji, cats.ids(), invite.toList(), onCreated) },
                    enabled = name.isNotBlank() && !busy,
                    modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp).height(52.dp),
                ) { Text(if (invite.isEmpty()) "Crear" else "Crear e invitar (${invite.size})") }
            }
        },
    ) { pad ->
        LazyColumn(Modifier.padding(pad), contentPadding = PaddingValues(16.dp)) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                    Text(
                        "Todos los miembros tienen los mismos permisos. El círculo se activa cuando haya " +
                            "${SharedCircle.MIN_MEMBERS} personas. Cada uno decide qué muestra; con quien no sea tu contacto " +
                            "solo se comparte nombre y foto.",
                        Modifier.padding(16.dp), style = MaterialTheme.typography.bodyMedium,
                    )
                }
                Spacer(Modifier.height(16.dp))
                OutlinedTextField(
                    name, { name = it.take(40) }, label = { Text("Nombre del círculo") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(12.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CircleEmojis.forEach { e -> FilterChip(emoji == e, { emoji = e }, { Text(e, fontSize = 18.sp) }) }
                }
                Spacer(Modifier.height(16.dp))
                Text("Qué muestras tú en este círculo", style = MaterialTheme.typography.titleSmall)
                CategoryPicker(cats, { cats = it })
                Spacer(Modifier.height(16.dp))
                Text("Invitar a tus contactos (${invite.size})", style = MaterialTheme.typography.titleSmall)
                Text(
                    "También podrás compartir el código del círculo con quien quieras.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            items(contacts, key = { it.uid }) { c ->
                val checked = c.uid in invite
                ListItem(
                    modifier = Modifier.clickable { invite = if (checked) invite - c.uid else invite + c.uid },
                    leadingContent = { Avatar(c.photo, c.fullName, 40.dp) },
                    headlineContent = { Text(c.displayName) },
                    trailingContent = { Checkbox(checked, null) },
                )
            }
        }
    }
}

/** Antes de entrar en un círculo: qué quieres mostrar en él. */
@Composable
fun JoinCircleDialog(title: String, subtitle: String, onJoin: (List<String>) -> Unit, onDismiss: () -> Unit) {
    var cats by remember { mutableStateOf(CircleTemplate.CLOSE.categories) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(Modifier.heightIn(max = 480.dp).verticalScroll(rememberScrollState())) {
                Text(subtitle, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(12.dp))
                Text("¿Qué quieres mostrar en este círculo?", style = MaterialTheme.typography.titleSmall)
                CategoryPicker(cats, { cats = it })
            }
        },
        confirmButton = { Button(onClick = { onJoin(cats.ids()) }) { Text("Unirme") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

/** Unirse con el código de un círculo: primero muestra a qué círculo pertenece. */
@Composable
fun JoinByCodeDialog(vm: AppViewModel, onDismiss: () -> Unit) {
    var code by remember { mutableStateOf("") }
    var preview by remember { mutableStateOf<CircleCode?>(null) }
    val p = preview
    if (p != null) {
        JoinCircleDialog(
            title = "${p.emoji} ${p.name}",
            subtitle = "Vas a unirte a este círculo compartido.",
            onJoin = { vm.joinCircleByCode(code, it); onDismiss() },
            onDismiss = onDismiss,
        )
        return
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Unirme con código") },
        text = {
            OutlinedTextField(
                code, { code = it.uppercase().filter(Char::isLetterOrDigit).take(6) },
                label = { Text("Código del círculo") }, singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace),
            )
        },
        confirmButton = {
            Button(onClick = { vm.previewCircleCode(code) { preview = it } }, enabled = code.length == 6) { Text("Buscar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

/** Invitación recibida. */
@Composable
fun CircleInviteCard(vm: AppViewModel, inv: CircleInvite) {
    var accepting by remember { mutableStateOf(false) }
    ElevatedCard(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(inv.circleEmoji, fontSize = 28.sp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(inv.circleName, style = MaterialTheme.typography.titleMedium)
                Text("${inv.fromName.ifBlank { "Alguien" }} te invita", style = MaterialTheme.typography.bodySmall)
            }
            TextButton(onClick = { vm.rejectCircleInvite(inv) }) { Text("Rechazar") }
            Button(onClick = { accepting = true }) { Text("Ver") }
        }
    }
    if (accepting) JoinCircleDialog(
        title = "${inv.circleEmoji} ${inv.circleName}",
        subtitle = "${inv.fromName.ifBlank { "Alguien" }} te ha invitado a este círculo compartido.",
        onJoin = { vm.acceptCircleInvite(inv, it); accepting = false },
        onDismiss = { accepting = false },
    )
}

/** Tarjeta de un círculo compartido en la lista de Mis Círculos. */
@Composable
fun SharedCircleCard(c: SharedCircle, settings: CircleSettings?, onOpen: () -> Unit) {
    ElevatedCard(onClick = onOpen, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(c.emoji, fontSize = 24.sp)
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text(c.displayName(settings), style = MaterialTheme.typography.titleMedium)
                if (settings?.alias?.isNotBlank() == true) {
                    Text(c.name, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (c.pending) AssistChip(onClick = onOpen, label = { Text("Faltan ${c.missingToActivate}") })
            else Text("${c.memberIds.size} 👤", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Icon(Icons.Default.ChevronRight, null)
        }
    }
}

/** Dentro de un círculo compartido: miembros, qué muestro, alias, nombre oficial, invitar y salir. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SharedCircleScreen(vm: AppViewModel, cid: String, onBack: () -> Unit, onOpenContact: (String) -> Unit) {
    val circles by vm.sharedCircles.collectAsStateWithLifecycle()
    val allSettings by vm.circleSettings.collectAsStateWithLifecycle()
    val contacts by vm.contacts.collectAsStateWithLifecycle()
    val members by remember(cid) { vm.circleMembers(cid) }.collectAsStateWithLifecycle(emptyList())
    val c = circles.firstOrNull { it.id == cid }
    val s = allSettings[cid] ?: CircleSettings(circleId = cid)
    val ctx = LocalContext.current
    @Suppress("DEPRECATION") val clipboard = LocalClipboardManager.current
    var renaming by remember { mutableStateOf(false) }
    var inviting by remember { mutableStateOf(false) }
    var confirmLeave by remember { mutableStateOf(false) }
    var alias by remember(s.alias) { mutableStateOf(s.alias) }

    Scaffold(topBar = { BackTopBar(c?.displayName(s) ?: "", onBack) }) { pad ->
        if (c == null) {
            Box(Modifier.padding(pad).fillMaxSize(), Alignment.Center) { Text("Este círculo ya no existe") }
            return@Scaffold
        }
        val me = vm.myUid
        val byUid = contacts.associateBy { it.uid }
        Column(
            Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Cabecera
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(c.emoji, fontSize = 48.sp)
                Text(c.displayName(s), style = MaterialTheme.typography.headlineSmall)
                if (s.alias.isNotBlank()) Text("Nombre oficial: ${c.name}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (c.pending) {
                    Spacer(Modifier.height(8.dp))
                    AssistChip(onClick = { inviting = true }, label = {
                        Text("Pendiente: faltan ${c.missingToActivate} para activarse")
                    }, leadingIcon = { Icon(Icons.Default.HourglassTop, null) })
                }
            }

            // Invitar
            SectionCard("Invitar") {
                ListItem(
                    modifier = Modifier.clickable { inviting = true },
                    leadingContent = { Icon(Icons.Default.PersonAdd, null) },
                    headlineContent = { Text("Invitar a contactos") },
                )
                if (c.code.isNotBlank()) ListItem(
                    leadingContent = { Icon(Icons.Default.Key, null) },
                    headlineContent = { Text(c.code, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.titleLarge) },
                    supportingContent = { Text("Código del círculo") },
                    trailingContent = {
                        Row {
                            IconButton(onClick = { clipboard.setText(AnnotatedString(c.code)); vm.toast("Código copiado") }) {
                                Icon(Icons.Default.ContentCopy, "Copiar")
                            }
                            IconButton(onClick = {
                                Actions.shareText(ctx, "¡Únete a mi círculo «${c.name}» en Círculo! Código: ${c.code}")
                            }) { Icon(Icons.Default.Share, "Compartir") }
                        }
                    },
                )
            }

            // Miembros
            SectionCard("Miembros (${c.memberIds.size})") {
                val cards = members.associateBy { it.uid }
                c.memberIds.sortedBy { if (it == me) "" else (byUid[it]?.displayName ?: cards[it]?.firstName ?: "~").lowercase() }
                    .forEach { uid ->
                        val contact = byUid[uid]
                        val card = cards[uid]
                        val name = when {
                            uid == me -> "Tú"
                            contact != null -> contact.displayName
                            else -> card?.firstName?.ifBlank { null } ?: "Miembro"
                        }
                        ListItem(
                            modifier = if (contact != null) Modifier.clickable { onOpenContact(uid) } else Modifier,
                            leadingContent = { Avatar(contact?.photo ?: card?.photo ?: "", name, 40.dp) },
                            headlineContent = { Text(name) },
                            supportingContent = {
                                Text(
                                    when {
                                        uid == me -> "Así apareces: nombre y foto para quien no es tu contacto"
                                        contact != null -> "Tu contacto · toca para ajustar qué ve de ti"
                                        else -> "No es tu contacto · solo compartís nombre y foto"
                                    },
                                )
                            },
                            trailingContent = { if (contact != null) Icon(Icons.Default.Tune, "Ajustar") },
                        )
                    }
            }

            // Qué muestro
            SectionCard("Qué muestras en este círculo") {
                Column(Modifier.padding(horizontal = 16.dp)) {
                    Text(
                        "Solo lo ven los miembros que son tus contactos. Si a alguien le has hecho una excepción, manda la excepción.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    CategoryPicker(s.categories.cats(), { vm.saveCircleSettings(s.copy(categories = it.ids())) })
                }
            }

            // Nombres
            SectionCard("Nombre") {
                Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        alias, { alias = it.take(40) }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                        label = { Text("Tu nombre para este círculo (solo lo ves tú)") },
                        placeholder = { Text(c.name) },
                        trailingIcon = {
                            if (alias != s.alias) IconButton(onClick = { vm.saveCircleSettings(s.copy(alias = alias.trim())) }) {
                                Icon(Icons.Default.Check, "Guardar")
                            }
                        },
                    )
                    TextButton(onClick = { renaming = true }) { Text("Cambiar el nombre oficial (lo ven todos)") }
                }
            }

            OutlinedButton(
                onClick = { confirmLeave = true }, modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) { Icon(Icons.AutoMirrored.Filled.Logout, null); Spacer(Modifier.width(8.dp)); Text("Salir del círculo") }
            Spacer(Modifier.height(24.dp))
        }

        if (renaming) RenameCircleDialog(c, onSave = { n, e -> vm.renameCircle(cid, n, e); renaming = false }, onDismiss = { renaming = false })
        if (inviting) InviteContactsDialog(
            candidates = contacts.filter { it.uid !in c.memberIds },
            onInvite = { vm.inviteToCircle(cid, it); inviting = false },
            onDismiss = { inviting = false },
        )
        if (confirmLeave) AlertDialog(
            onDismissRequest = { confirmLeave = false },
            title = { Text("¿Salir de «${c.displayName(s)}»?") },
            text = {
                Text(
                    if (c.memberIds.size <= 2) "Solo quedaría una persona, así que el círculo se borrará para todos."
                    else "El círculo seguirá existiendo para el resto. Dejarás de compartir lo que mostrabas aquí.",
                )
            },
            confirmButton = { TextButton(onClick = { confirmLeave = false; vm.leaveCircle(cid); onBack() }) { Text("Salir") } },
            dismissButton = { TextButton(onClick = { confirmLeave = false }) { Text("Cancelar") } },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RenameCircleDialog(c: SharedCircle, onSave: (String, String) -> Unit, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf(c.name) }
    var emoji by remember { mutableStateOf(c.emoji) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nombre oficial") },
        text = {
            Column {
                Text("Lo verán todos los miembros que no tengan un nombre propio para el círculo.", style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(name, { name = it.take(40) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CircleEmojis.forEach { e -> FilterChip(emoji == e, { emoji = e }, { Text(e, fontSize = 18.sp) }) }
                }
            }
        },
        confirmButton = { Button(onClick = { onSave(name, emoji) }, enabled = name.isNotBlank()) { Text("Guardar") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

@Composable
private fun InviteContactsDialog(candidates: List<UserProfile>, onInvite: (List<String>) -> Unit, onDismiss: () -> Unit) {
    var sel by remember { mutableStateOf(setOf<String>()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Invitar a contactos") },
        text = {
            if (candidates.isEmpty()) Text("Todos tus contactos ya están en el círculo. Comparte el código con quien quieras.")
            else LazyColumn(Modifier.heightIn(max = 420.dp)) {
                items(candidates, key = { it.uid }) { c ->
                    val on = c.uid in sel
                    ListItem(
                        modifier = Modifier.clickable { sel = if (on) sel - c.uid else sel + c.uid },
                        leadingContent = { Avatar(c.photo, c.fullName, 36.dp) },
                        headlineContent = { Text(c.displayName) },
                        trailingContent = { Checkbox(on, null) },
                    )
                }
            }
        },
        confirmButton = { Button(onClick = { onInvite(sel.toList()) }, enabled = sel.isNotEmpty()) { Text("Invitar (${sel.size})") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}
