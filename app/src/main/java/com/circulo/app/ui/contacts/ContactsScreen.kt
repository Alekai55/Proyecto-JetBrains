package com.circulo.app.ui.contacts

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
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
    var query by rememberSaveable { mutableStateOf("") }
    val ctx = LocalContext.current
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    val filtered = contacts.filter { c ->
        query.isBlank() || listOf(c.fullName, c.alias, c.job, c.phone).any { it.contains(query, ignoreCase = true) }
    }
    val sections = filtered
        .groupBy { letterOf(it.displayName) }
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
        topBar = { CenterAlignedTopAppBar(title = { Text("Contactos") }) },
        floatingActionButton = {
            ExtendedFloatingActionButton(onClick = onAdd, icon = { Icon(Icons.Default.PersonAdd, null) }, text = {
                Text(if (requests.isNotEmpty()) "Solicitudes (${requests.size})" else "Agregar")
            })
        },
    ) { pad ->
        Box(Modifier.padding(pad).fillMaxSize()) {
            LazyColumn(state = listState, contentPadding = PaddingValues(bottom = 96.dp), modifier = Modifier.fillMaxSize()) {
                item {
                    OutlinedTextField(
                        query, { query = it }, placeholder = { Text("Buscar por nombre, alias, trabajo…") },
                        leadingIcon = { Icon(Icons.Default.Search, null) }, singleLine = true,
                        trailingIcon = { if (query.isNotEmpty()) IconButton(onClick = { query = "" }) { Icon(Icons.Default.Close, "Borrar") } },
                        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 40.dp, top = 8.dp, bottom = 8.dp),
                        shape = MaterialTheme.shapes.extraLarge,
                    )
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
                        ContactRow(c, onClick = { onOpen(c.uid) }, onCall = { Actions.call(ctx, c.phone) })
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
    Column(
        modifier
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
                fontSize = 10.sp,
                lineHeight = 12.sp,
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

@Composable
fun ContactRow(c: UserProfile, onClick: () -> Unit, onCall: () -> Unit) {
    ListItem(
        modifier = Modifier.clickable(onClick = onClick).padding(end = 28.dp),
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
