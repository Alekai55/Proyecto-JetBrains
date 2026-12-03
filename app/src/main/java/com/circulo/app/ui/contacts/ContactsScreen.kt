package com.circulo.app.ui.contacts

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.circulo.app.data.UserProfile
import com.circulo.app.ui.AppViewModel
import com.circulo.app.ui.components.Avatar
import com.circulo.app.ui.components.EmptyState
import com.circulo.app.util.Actions
import com.circulo.app.util.Birthdays
import kotlinx.coroutines.launch
import java.text.Normalizer

/** Hueco a la derecha de cada fila para el índice A-Z. */
private val RowEndGap = 32.dp

/** Letras del índice lateral (alfabeto español + '#'). */
private val Alphabet = ('A'..'N').map { it.toString() } + "Ñ" + ('O'..'Z').map { it.toString() } + "#"

/** Letra de un contacto: sin tildes (Á→A) pero respetando la Ñ; si no empieza por letra, '#'. */
internal fun letterOf(name: String): String {
    val c = name.trim().firstOrNull()?.uppercaseChar() ?: return "#"
    if (c == 'Ñ') return "Ñ"
    val base = Normalizer.normalize(c.toString(), Normalizer.Form.NFD).first()
    return if (base in 'A'..'Z') base.toString() else "#"
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ContactsScreen(vm: AppViewModel, onOpen: (String) -> Unit, onAdd: () -> Unit) {
    val contacts by vm.contacts.collectAsStateWithLifecycle()
    val requests by vm.requests.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    val byAlias = settings.contactsByAlias
    val nameOf: (UserProfile) -> String = { if (byAlias) it.displayName else it.fullName.ifBlank { it.displayName } }
    // Selección múltiple para borrar varios
    var selecting by rememberSaveable { mutableStateOf(false) }
    var selected by remember { mutableStateOf(setOf<String>()) }
    var confirmDelete by remember { mutableStateOf<Set<String>?>(null) }
    fun exitSelection() { selecting = false; selected = emptySet() }
    val ctx = LocalContext.current
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    val filtered = contacts.filter { c ->
        query.isBlank() || listOf(c.fullName, c.alias, c.job, c.phone).any { it.contains(query, ignoreCase = true) }
    }
    val sections = filtered
        .sortedBy { nameOf(it).lowercase() }
        .groupBy { letterOf(nameOf(it)) }
        .toSortedMap(compareBy { Alphabet.indexOf(it) })
    val upcoming = contacts.mapNotNull { c -> Birthdays.daysUntil(c.birthday)?.takeIf { it <= 14 }?.let { c to it } }
        .sortedBy { it.second }
    val showBirthdays = upcoming.isNotEmpty() && query.isBlank()

    // Índice de la cabecera de cada letra dentro del LazyColumn (buscador + cumpleaños van antes)
    val pre = 1 + (if (showBirthdays) 1 else 0) + (if (contacts.isEmpty()) 1 else 0)
    val headerIndex = buildMap {
        var i = pre
        sections.forEach { (letter, list) -> put(letter, i); i += 1 + list.size }
    }
    // Letra por la que vas: la de la última cabecera que ya ha pasado por arriba
    val currentLetter by remember(headerIndex) {
        derivedStateOf {
            val first = listState.firstVisibleItemIndex
            headerIndex.entries.lastOrNull { it.value <= first }?.key ?: headerIndex.keys.firstOrNull()
        }
    }
    var dragging by remember { mutableStateOf(false) }
    val showBubble = (dragging || listState.isScrollInProgress) && sections.size > 1 && currentLetter != null

    Scaffold(
        topBar = {
            if (selecting) CenterAlignedTopAppBar(
                title = { Text(if (selected.isEmpty()) "Selecciona contactos" else "${selected.size} seleccionados") },
                navigationIcon = { IconButton(onClick = ::exitSelection) { Icon(Icons.Default.Close, "Cancelar") } },
                actions = {
                    IconButton(onClick = { confirmDelete = selected }, enabled = selected.isNotEmpty()) {
                        Icon(Icons.Default.Delete, "Eliminar seleccionados", tint = MaterialTheme.colorScheme.error)
                    }
                },
            ) else CenterAlignedTopAppBar(
                title = { Text("Contactos") },
                actions = {
                    if (contacts.isNotEmpty()) IconButton(onClick = { selecting = true }) {
                        Icon(Icons.Default.Checklist, "Eliminar varios")
                    }
                },
            )
        },
        floatingActionButton = {
            if (!selecting) ExtendedFloatingActionButton(onClick = onAdd, icon = { Icon(Icons.Default.PersonAdd, null) }, text = {
                Text(if (requests.isNotEmpty()) "Solicitudes (${requests.size})" else "Agregar")
            })
        },
    ) { pad ->
        Box(Modifier.padding(pad).fillMaxSize()) {
            LazyColumn(state = listState, contentPadding = PaddingValues(bottom = 96.dp), modifier = Modifier.fillMaxSize()) {
                item {
                    Row(
                        Modifier.fillMaxWidth().padding(start = 16.dp, end = 36.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedTextField(
                            query, { query = it }, placeholder = { Text("Buscar…") },
                            leadingIcon = { Icon(Icons.Default.Search, null) }, singleLine = true,
                            trailingIcon = { if (query.isNotEmpty()) IconButton(onClick = { query = "" }) { Icon(Icons.Default.Close, "Borrar") } },
                            modifier = Modifier.weight(1f),
                            shape = MaterialTheme.shapes.extraLarge,
                        )
                        Spacer(Modifier.width(8.dp))
                        // Nombre real ↔ apodo
                        FilledTonalButton(
                            onClick = { vm.updateSettings { it.copy(contactsByAlias = !byAlias) } },
                            contentPadding = PaddingValues(horizontal = 12.dp),
                        ) { Text(if (byAlias) "Apodo" else "Nombre", maxLines = 1) }
                    }
                }
                if (showBirthdays) item {
                    Card(
                        Modifier.fillMaxWidth().padding(start = 16.dp, end = 40.dp, top = 8.dp, bottom = 8.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("🎂 Próximos cumpleaños", style = MaterialTheme.typography.titleSmall)
                            upcoming.forEach { (c, _) ->
                                Text("${c.displayName} · ${Birthdays.pretty(c.birthday)} · ${Birthdays.countdown(c.birthday)}")
                            }
                        }
                    }
                }
                if (contacts.isEmpty()) item {
                    EmptyState("👋", "Aún no tienes contactos", "Comparte tu código o pide el de tu familia y amigos para empezar.") {
                        Button(onClick = onAdd) { Text("Agregar a alguien") }
                    }
                }
                sections.forEach { (letter, list) ->
                    stickyHeader(key = "h$letter") {
                        Text(
                            letter,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surface)
                                .padding(start = 20.dp, top = 8.dp, bottom = 4.dp),
                        )
                    }
                    items(list, key = { it.uid }) { c ->
                        val isSel = c.uid in selected
                        val toggle = { selected = if (isSel) selected - c.uid else selected + c.uid }
                        if (selecting) Box(Modifier.padding(end = RowEndGap)) { ContactRow(
                            c, nameOf(c),
                            onClick = toggle, onLongClick = toggle, onCall = null,
                            trailing = { Checkbox(isSel, { toggle() }) },
                        ) } else SwipeableContactRow(
                            c, nameOf(c),
                            onOpen = { onOpen(c.uid) },
                            onLongPress = { selecting = true; selected = setOf(c.uid) },
                            onCall = { Actions.call(ctx, c.phone) },
                            onDelete = { confirmDelete = setOf(c.uid) },
                        )
                    }
                }
            }

            if (sections.isNotEmpty()) AlphabetIndex(
                available = sections.keys,
                current = currentLetter,
                onDragging = { dragging = it },
                onPick = { letter ->
                    // Si la letra no tiene contactos, salta a la siguiente que sí tenga
                    val target = Alphabet.drop(Alphabet.indexOf(letter)).firstOrNull { it in headerIndex }
                        ?: headerIndex.keys.last()
                    scope.launch { listState.scrollToItem(headerIndex.getValue(target)) }
                },
                modifier = Modifier.align(Alignment.CenterEnd).padding(end = 4.dp),
            )

            // Burbuja con la letra actual mientras te desplazas
            AnimatedVisibility(
                visible = showBubble,
                enter = fadeIn() + scaleIn(), exit = fadeOut() + scaleOut(),
                modifier = Modifier.align(Alignment.Center),
            ) {
                Box(
                    Modifier.size(72.dp).background(MaterialTheme.colorScheme.primary, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(currentLetter ?: "", fontSize = 34.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimary)
                }
            }
        }
    }
    confirmDelete?.let { ids ->
        val names = contacts.filter { it.uid in ids }.map { nameOf(it) }
        AlertDialog(
            onDismissRequest = { confirmDelete = null },
            icon = { Icon(Icons.Default.Delete, null) },
            title = { Text(if (ids.size == 1) "¿Eliminar a ${names.firstOrNull() ?: "este contacto"}?" else "¿Eliminar ${ids.size} contactos?") },
            text = { Text("Dejaréis de ver los datos el uno del otro. Podéis volver a agregaros con el código.") },
            confirmButton = {
                TextButton(onClick = { vm.removeContacts(ids); confirmDelete = null; exitSelection() }) { Text("Eliminar") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = null }) { Text("Cancelar") } },
        )
    }
    BackHandler(enabled = selecting) { exitSelection() }
}

/** Índice A-Z lateral: tocar o arrastrar salta a la letra; resalta por dónde vas. */
@Composable
private fun AlphabetIndex(
    available: Set<String>,
    current: String?,
    onDragging: (Boolean) -> Unit,
    onPick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    var last by remember { mutableStateOf<String?>(null) }
    var height by remember { mutableIntStateOf(1) }
    fun pick(y: Float) {
        val i = (y / height * Alphabet.size).toInt().coerceIn(0, Alphabet.lastIndex)
        val l = Alphabet[i]
        if (l != last) {
            last = l
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onPick(l)
        }
    }
    // El índice se adapta al alto disponible: letras más pequeñas en pantallas bajas o en horizontal,
    // y su tamaño no depende de la escala de fuente (si no, no caben las 28 letras)
    val density = LocalDensity.current
    var avail by remember { mutableIntStateOf(0) }
    val letterPx = if (avail == 0) with(density) { 12.dp.toPx() } else (avail * 0.9f / Alphabet.size).coerceAtMost(with(density) { 14.dp.toPx() })
    val letterSp = with(density) { (letterPx * 0.82f).toSp() }
    val lineSp = with(density) { letterPx.toSp() }
    Box(modifier.fillMaxHeight().onSizeChanged { avail = it.height }, contentAlignment = Alignment.Center) {
    Column(
        Modifier
            .width(24.dp)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.7f), CircleShape)
            .padding(vertical = 6.dp)
            .onSizeChanged { height = it.height.coerceAtLeast(1) }
            .pointerInput(Unit) { detectTapGestures { pick(it.y) } }
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragStart = { onDragging(true); pick(it.y) },
                    onDragEnd = { onDragging(false); last = null },
                    onDragCancel = { onDragging(false); last = null },
                ) { change, _ -> pick(change.position.y) }
            },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Alphabet.forEach { l ->
            val isCurrent = l == current
            Text(
                l,
                fontSize = letterSp,
                lineHeight = lineSp,
                fontWeight = if (isCurrent) FontWeight.ExtraBold else FontWeight.Medium,
                color = when {
                    isCurrent -> MaterialTheme.colorScheme.primary
                    l in available -> MaterialTheme.colorScheme.onSurface
                    else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                },
            )
        }
    }
    }
}

/**
 * Contacto deslizable: → (a la derecha) llamar, ← (a la izquierda) eliminar (con confirmación).
 * La fila vuelve a su sitio tras la acción.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwipeableContactRow(
    c: UserProfile,
    name: String,
    onOpen: () -> Unit,
    onLongPress: () -> Unit,
    onCall: () -> Unit,
    onDelete: () -> Unit,
) {
    val canCall = c.phone.isNotBlank()
    val state = rememberSwipeToDismissBoxState(
        confirmValueChange = { v ->
            when (v) {
                SwipeToDismissBoxValue.StartToEnd -> if (canCall) onCall()
                SwipeToDismissBoxValue.EndToStart -> onDelete()
                SwipeToDismissBoxValue.Settled -> Unit
            }
            false // nunca se queda descartada: vuelve a su sitio
        },
        positionalThreshold = { it * 0.35f },
    )
    SwipeToDismissBox(
        state = state,
        enableDismissFromStartToEnd = canCall,
        // El margen para el índice A-Z va FUERA de la zona deslizable: así el fondo de color
        // no asoma bajo el índice y solo aparece mientras deslizas
        modifier = Modifier.padding(end = RowEndGap),
        backgroundContent = {
            val dir = state.dismissDirection
            if (dir == SwipeToDismissBoxValue.Settled) return@SwipeToDismissBox
            val toCall = dir == SwipeToDismissBoxValue.StartToEnd
            val bg = if (toCall) Color(0xFF2E7D32) else MaterialTheme.colorScheme.error
            Row(
                Modifier.fillMaxSize().background(bg).padding(horizontal = 24.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = if (toCall) Arrangement.Start else Arrangement.End,
            ) {
                Icon(if (toCall) Icons.Default.Call else Icons.Default.Delete, null, tint = Color.White)
                Spacer(Modifier.width(8.dp))
                Text(if (toCall) "Llamar" else "Eliminar", color = Color.White, fontWeight = FontWeight.SemiBold)
            }
        },
    ) {
        ContactRow(c, name, onClick = onOpen, onLongClick = onLongPress, onCall = if (canCall) onCall else null)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ContactRow(
    c: UserProfile,
    name: String,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    onCall: (() -> Unit)?,
    trailing: (@Composable () -> Unit)? = null,
) {
    ListItem(
        modifier = Modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick),
        leadingContent = { Avatar(c.photo, c.fullName, 48.dp) },
        headlineContent = { Text(name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        supportingContent = {
            val other = if (name == c.fullName) c.alias else c.fullName.takeIf { it != name }.orEmpty()
            val sub = c.status.ifBlank { listOf(c.job, other).filter { it.isNotBlank() }.joinToString(" · ") }
            if (sub.isNotBlank()) Text(sub, maxLines = 1, overflow = TextOverflow.Ellipsis)
        },
        trailingContent = trailing ?: {
            if (onCall != null) IconButton(onClick = onCall) {
                Icon(Icons.Default.Call, "Llamar", tint = MaterialTheme.colorScheme.primary)
            }
        },
    )
}
