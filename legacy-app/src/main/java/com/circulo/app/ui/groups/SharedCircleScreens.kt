package com.circulo.app.ui.groups

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import com.circulo.app.ui.components.AvatarStack
import com.circulo.app.ui.components.ComingSoonBadge
import com.circulo.app.ui.components.ComingSoonDialog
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
                    modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp).heightIn(min = 52.dp),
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

/** Foto del círculo o, si no tiene, su emoji sobre un fondo de color. */
@Composable
fun CircleAvatar(photo: String, emoji: String, size: androidx.compose.ui.unit.Dp, modifier: Modifier = Modifier) {
    if (photo.isNotBlank()) Avatar(photo, emoji, size, modifier)
    else Box(
        modifier.size(size).background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
        contentAlignment = Alignment.Center,
    ) { Text(emoji, fontSize = with(androidx.compose.ui.platform.LocalDensity.current) { (size * 0.45f).toSp() }) }
}

/** Una acción del círculo (botón cuadrado con icono, texto y, si aplica, "Próximamente"). */
@Composable
private fun CircleAction(emoji: String, label: String, soon: Boolean, modifier: Modifier, onClick: () -> Unit) {
    ElevatedCard(onClick = onClick, modifier = modifier.heightIn(min = 104.dp)) {
        Column(
            Modifier.fillMaxSize().padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(emoji, fontSize = 28.sp)
            Text(label, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center, maxLines = 2)
            if (soon) { Spacer(Modifier.height(2.dp)); ComingSoonBadge() }
        }
    }
}

/** Una opción de configuración del círculo (fila con icono y flecha). */
@Composable
private fun CircleOption(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    ListItem(
        modifier = Modifier.clickable(onClick = onClick),
        leadingContent = { Icon(icon, null, tint = MaterialTheme.colorScheme.primary) },
        headlineContent = { Text(title) },
        supportingContent = { Text(subtitle) },
        trailingContent = { Icon(Icons.Default.ChevronRight, null) },
    )
}

private enum class CircleSheet { MEMBERS, SHOW, INVITE }

/**
 * Dentro de un círculo compartido.
 * - Acciones del grupo: compartir ubicación, llamada grupal, avisos programados y archivos
 *   (diseñadas; llegarán con las notificaciones push y el almacenamiento compartido).
 * - Opciones: participantes, foto y nombre, qué muestras, invitar y salir.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SharedCircleScreen(vm: AppViewModel, cid: String, onBack: () -> Unit, onOpenContact: (String) -> Unit) {
    val circles by vm.sharedCircles.collectAsStateWithLifecycle()
    val allSettings by vm.circleSettings.collectAsStateWithLifecycle()
    val contacts by vm.contacts.collectAsStateWithLifecycle()
    val me by vm.myProfile.collectAsStateWithLifecycle()
    val members by remember(cid) { vm.circleMembers(cid) }.collectAsStateWithLifecycle(emptyList())
    val c = circles.firstOrNull { it.id == cid }
    val s = allSettings[cid] ?: CircleSettings(circleId = cid)
    var sheet by remember { mutableStateOf<CircleSheet?>(null) }
    var editing by remember { mutableStateOf(false) }
    var confirmLeave by remember { mutableStateOf(false) }
    var soon by remember { mutableStateOf<String?>(null) }

    Scaffold(topBar = { BackTopBar(c?.displayName(s) ?: "", onBack) }) { pad ->
        if (c == null) {
            Box(Modifier.padding(pad).fillMaxSize(), Alignment.Center) { Text("Este círculo ya no existe") }
            return@Scaffold
        }
        val byUid = contacts.associateBy { it.uid }
        Column(
            Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Cabecera
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                CircleAvatar(c.photo, c.emoji, 112.dp, Modifier.clickable { editing = true })
                Spacer(Modifier.height(8.dp))
                Text(c.displayName(s), style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
                if (s.alias.isNotBlank()) Text("Nombre oficial: ${c.name}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                val known = c.memberIds.mapNotNull { byUid[it] }.map { it.photo to it.fullName }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (known.isNotEmpty()) { AvatarStack(known, 26.dp, 5); Spacer(Modifier.width(8.dp)) }
                    Text("${c.memberIds.size} participantes", style = MaterialTheme.typography.bodyMedium)
                }
                if (c.pending) {
                    Spacer(Modifier.height(8.dp))
                    AssistChip(
                        onClick = { sheet = CircleSheet.INVITE },
                        label = { Text("Pendiente: faltan ${c.missingToActivate} para activarse") },
                        leadingIcon = { Icon(Icons.Default.HourglassTop, null) },
                    )
                }
            }

            // Acciones del grupo
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CircleAction("📍", "Ubicación", soon = true, modifier = Modifier.weight(1f)) { soon = "location" }
                CircleAction("📞", "Llamada grupal", soon = true, modifier = Modifier.weight(1f)) { soon = "call" }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CircleAction("⏰", "Avisos", soon = true, modifier = Modifier.weight(1f)) { soon = "alerts" }
                CircleAction("📁", "Fotos y archivos", soon = true, modifier = Modifier.weight(1f)) { soon = "files" }
            }

            // Opciones
            SectionCard {
                CircleOption(Icons.Default.Groups, "Participantes", "${c.memberIds.size} personas · ajustes por persona") { sheet = CircleSheet.MEMBERS }
                CircleOption(Icons.Default.Edit, "Foto y nombre", "Foto, nombre oficial y tu nombre para el círculo") { editing = true }
                CircleOption(Icons.Default.Visibility, "Qué muestras", "${s.categories.size} de ${Category.entries.size} categorías") { sheet = CircleSheet.SHOW }
                CircleOption(Icons.Default.PersonAdd, "Invitar", "Contactos o código del círculo") { sheet = CircleSheet.INVITE }
            }

            OutlinedButton(
                onClick = { confirmLeave = true }, modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) { Icon(Icons.AutoMirrored.Filled.Logout, null); Spacer(Modifier.width(8.dp)); Text("Salir del círculo") }
            Spacer(Modifier.height(24.dp))
        }

        // ---------- Hojas inferiores ----------
        if (sheet != null) ModalBottomSheet(onDismissRequest = { sheet = null }) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
                when (sheet) {
                    CircleSheet.MEMBERS -> MembersSheet(c, members, byUid, vm.myUid) { uid -> sheet = null; onOpenContact(uid) }
                    CircleSheet.SHOW -> Column(Modifier.padding(horizontal = 16.dp)) {
                        Text("Qué muestras en este círculo", style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                        Text(
                            "Solo lo ven los miembros que son tus contactos. Si a alguien le has hecho una excepción, manda la excepción.",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        CategoryPicker(s.categories.cats(), { vm.saveCircleSettings(s.copy(categories = it.ids())) })
                    }
                    CircleSheet.INVITE -> InviteSheet(vm, c, contacts) { sheet = null }
                    null -> Unit
                }
            }
        }

        if (editing) EditCircleDialog(
            c, s,
            onSave = { name, emoji, photo, alias ->
                if (name != c.name || emoji != c.emoji || photo != c.photo) vm.renameCircle(cid, name, emoji, photo)
                if (alias != s.alias) vm.saveCircleSettings(s.copy(alias = alias))
                editing = false
            },
            onDismiss = { editing = false },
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

        // ---------- Funciones futuras ----------
        val name = c.displayName(s)
        when (soon) {
            "location" -> com.circulo.app.ui.contacts.ShareLocationDialog(to = null, me = me, circleName = name, onDismiss = { soon = null })
            "call" -> ComingSoonDialog(
                "📞", "Llamada grupal",
                "Un toque para llamar a todo «$name». A los miembros les llega un aviso para unirse.",
                listOf("🎥 Videollamada o solo voz", "🔗 Sala fija del círculo: siempre el mismo enlace", "🔔 Aviso a todos al empezar"),
                onDismiss = { soon = null },
            )
            "alerts" -> ComingSoonDialog(
                "⏰", "Avisos al círculo",
                "Mensajes rápidos para que «$name» sepa de ti sin escribir. Al momento o programados.",
                listOf(
                    "🏠 «Ya he llegado a casa» (automático al llegar)",
                    "🚗 «Estoy conduciendo, te escribo luego»",
                    "⏱️ «Llego tarde» con la hora estimada",
                    "🕘 Programado: a una hora o al salir de un sitio",
                ),
                onDismiss = { soon = null },
            )
            "files" -> ComingSoonDialog(
                "📁", "Fotos y archivos del círculo",
                "Un álbum y una carpeta compartidos por «$name»: lo que sube uno queda guardado para todos.",
                listOf("🖼️ Álbumes de fotos por evento", "📄 Documentos (entradas, reservas, PDFs)", "🔒 Solo los miembros del círculo pueden verlos"),
                onDismiss = { soon = null },
            )
        }
    }
}

@Composable
private fun MembersSheet(
    c: SharedCircle,
    members: List<CircleMember>,
    byUid: Map<String, UserProfile>,
    me: String?,
    onOpenContact: (String) -> Unit,
) {
    val cards = members.associateBy { it.uid }
    Text(
        "Participantes (${c.memberIds.size})", style = MaterialTheme.typography.titleLarge,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp),
    )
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
                            uid == me -> "Quien no es tu contacto solo ve tu nombre y foto"
                            contact != null -> "Tu contacto · toca para ajustar qué ve de ti"
                            else -> "No es tu contacto · solo compartís nombre y foto"
                        },
                    )
                },
                trailingContent = { if (contact != null) Icon(Icons.Default.Tune, "Ajustar") },
            )
        }
}

@Composable
private fun InviteSheet(vm: AppViewModel, c: SharedCircle, contacts: List<UserProfile>, onDone: () -> Unit) {
    val ctx = LocalContext.current
    @Suppress("DEPRECATION") val clipboard = LocalClipboardManager.current
    var sel by remember { mutableStateOf(setOf<String>()) }
    val candidates = contacts.filter { it.uid !in c.memberIds }
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Invitar", style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        if (c.code.isNotBlank()) Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Código del círculo", style = MaterialTheme.typography.labelLarge)
                    Text(c.code, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.headlineSmall)
                }
                IconButton(onClick = { clipboard.setText(AnnotatedString(c.code)); vm.toast("Código copiado") }) {
                    Icon(Icons.Default.ContentCopy, "Copiar")
                }
                FilledIconButton(onClick = { Actions.shareText(ctx, "¡Únete a mi círculo «${c.name}» en Círculo! Código: ${c.code}") }) {
                    Icon(Icons.Default.Share, "Compartir")
                }
            }
        }
        Text("Tus contactos", style = MaterialTheme.typography.titleSmall)
        if (candidates.isEmpty()) Text(
            "Todos tus contactos ya están en el círculo. Comparte el código con quien quieras.",
            style = MaterialTheme.typography.bodySmall,
        )
        candidates.forEach { p ->
            val on = p.uid in sel
            ListItem(
                modifier = Modifier.clickable { sel = if (on) sel - p.uid else sel + p.uid },
                leadingContent = { Avatar(p.photo, p.fullName, 36.dp) },
                headlineContent = { Text(p.displayName) },
                trailingContent = { Checkbox(on, null) },
            )
        }
        if (candidates.isNotEmpty()) Button(
            onClick = { vm.inviteToCircle(c.id, sel.toList()); onDone() },
            enabled = sel.isNotEmpty(), modifier = Modifier.fillMaxWidth(),
        ) { Text("Invitar (${sel.size})") }
    }
}

/** Foto, nombre oficial (lo ven todos) y mi nombre para el círculo (solo yo). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditCircleDialog(
    c: SharedCircle,
    s: CircleSettings,
    onSave: (name: String, emoji: String, photo: String, alias: String) -> Unit,
    onDismiss: () -> Unit,
) {
    val ctx = LocalContext.current
    var name by remember { mutableStateOf(c.name) }
    var emoji by remember { mutableStateOf(c.emoji) }
    var photo by remember { mutableStateOf(c.photo) }
    var alias by remember { mutableStateOf(s.alias) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) com.circulo.app.util.Images.uriToBase64(ctx, uri)?.let { photo = it }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Foto y nombre") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircleAvatar(photo, emoji, 72.dp, Modifier.clickable {
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    })
                    Spacer(Modifier.width(12.dp))
                    Column {
                        TextButton(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                            Text("Cambiar foto")
                        }
                        if (photo.isNotBlank()) TextButton(onClick = { photo = "" }) { Text("Quitar foto") }
                    }
                }
                Text("Nombre oficial (lo ven todos)", style = MaterialTheme.typography.labelLarge)
                OutlinedTextField(name, { name = it.take(40) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CircleEmojis.forEach { e -> FilterChip(emoji == e, { emoji = e }, { Text(e, fontSize = 18.sp) }) }
                }
                Text("Tu nombre para el círculo (solo lo ves tú)", style = MaterialTheme.typography.labelLarge)
                OutlinedTextField(
                    alias, { alias = it.take(40) }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text(name) },
                )
            }
        },
        confirmButton = { Button(onClick = { onSave(name.trim(), emoji, photo, alias.trim()) }, enabled = name.isNotBlank()) { Text("Guardar") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}
