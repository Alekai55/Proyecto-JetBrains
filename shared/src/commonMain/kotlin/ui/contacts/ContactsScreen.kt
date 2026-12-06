package com.circulo.ui.contacts

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.circulo.data.DeviceContact
import com.circulo.domain.UserProfile
import com.circulo.ui.AppViewModel
import com.circulo.ui.components.Avatar
import com.circulo.ui.components.ConfirmDialog
import com.circulo.ui.components.DeviceContactsState
import com.circulo.ui.components.EmptyState
import com.circulo.ui.components.InkButton
import com.circulo.ui.components.InkButtonStyle
import com.circulo.ui.components.InkCheck
import com.circulo.ui.components.InkGlyph
import com.circulo.ui.components.InkIcon
import com.circulo.ui.components.InkIconButton
import com.circulo.ui.components.InkSection
import com.circulo.ui.components.InkTextField
import com.circulo.ui.components.ScreenHeader
import com.circulo.ui.theme.NotebookMargin
import com.circulo.ui.theme.notebookRow
import com.circulo.ui.theme.paperGrain
import com.circulo.ui.theme.ruledPage
import com.circulo.ui.util.Birthdays
import com.circulo.ui.util.Dates
import com.circulo.ui.util.IndexLetters
import com.circulo.ui.util.indexLetterOf
import com.circulo.ui.util.phoneUri
import com.circulo.ui.util.sortKeyOf
import kotlinx.coroutines.launch

/** Hueco a la derecha de cada fila para que el índice A-Z no tape nada. */
private val IndexGap = 34.dp
private const val UPCOMING_BIRTHDAY_DAYS = 14

/** El texto de la libreta empieza justo después del margen rojo. */
private val PageStart = NotebookMargin + 12.dp

/** Cabecera de letra: la inicial escrita en el margen de la libreta, como en una agenda de papel. */
@Composable
private fun LetterHeader(letter: String) {
    Box(Modifier.fillMaxWidth().padding(end = IndexGap).notebookRow().defaultMinSize(minHeight = 32.dp)) {
        Text(
            text = letter,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.secondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(NotebookMargin).align(Alignment.CenterStart),
        )
    }
}

/**
 * Agenda: buscador, próximos cumpleaños, lista por letras con índice lateral A-Z (con Ñ y #),
 * deslizar a la derecha para llamar y a la izquierda para eliminar, y borrado múltiple.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ContactsScreen(
    viewModel: AppViewModel,
    deviceAgenda: DeviceContactsState,
    onOpen: (String) -> Unit,
    onOpenAgenda: (String) -> Unit,
    onConnectAgenda: () -> Unit,
    onAdd: () -> Unit,
) {
    val contacts by viewModel.contacts.collectAsState()
    val agenda by viewModel.agenda.collectAsState()
    val requests by viewModel.requests.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val uriHandler = LocalUriHandler.current
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    var query by rememberSaveable { mutableStateOf("") }
    var selecting by rememberSaveable { mutableStateOf(false) }
    var selected by remember { mutableStateOf(setOf<String>()) }
    var confirmDelete by remember { mutableStateOf<Set<String>?>(null) }
    var dragging by remember { mutableStateOf(false) }

    val byAlias = settings.contactsByAlias
    val nameOf: (UserProfile) -> String = { if (byAlias) it.displayName else it.fullName.ifBlank { it.displayName } }
    fun exitSelection() {
        selecting = false
        selected = emptySet()
    }

    val members = contacts
        .filter { contact ->
            query.isBlank() || listOf(contact.fullName, contact.alias, contact.job, contact.phone)
                .any { it.contains(query, ignoreCase = true) }
        }
        .map { ListEntry.Member(it, nameOf(it)) }
    // La agenda del móvil va en la misma lista A-Z; durante el borrado múltiple se oculta.
    val fromAgenda = if (selecting) {
        emptyList()
    } else {
        agenda
            .filter { contact -> query.isBlank() || (listOf(contact.name) + contact.phones).any { it.contains(query, ignoreCase = true) } }
            .map { ListEntry.Agenda(it) }
    }
    val sections = (members + fromAgenda)
        .sortedBy { sortKeyOf(it.name) }
        .groupBy { indexLetterOf(it.name) }
        .toList()
        .sortedBy { (letter, _) -> IndexLetters.indexOf(letter) }
    val today = Dates.today()
    val upcoming = contacts
        .mapNotNull { contact ->
            Dates.parse(contact.birthday)
                ?.let { Birthdays.daysUntil(it, today) }
                ?.takeIf { it <= UPCOMING_BIRTHDAY_DAYS }
                ?.let { contact to it }
        }
        .sortedBy { it.second }
    val showBirthdays = upcoming.isNotEmpty() && query.isBlank()
    val showAgendaPrompt = deviceAgenda.isAvailable && !deviceAgenda.hasAccess && settings.showDeviceContacts && query.isBlank()

    // Posición de la cabecera de cada letra dentro de la lista (antes van el buscador y los avisos).
    val itemsBefore = 1 + listOf(showAgendaPrompt, showBirthdays, contacts.isEmpty()).count { it }
    val headerIndex = buildMap {
        var index = itemsBefore
        sections.forEach { (letter, list) ->
            put(letter, index)
            index += 1 + list.size
        }
    }
    val currentLetter by remember(headerIndex) {
        derivedStateOf {
            val first = listState.firstVisibleItemIndex
            headerIndex.entries.lastOrNull { it.value <= first }?.key ?: headerIndex.keys.firstOrNull()
        }
    }

    Column(Modifier.fillMaxSize().paperGrain()) {
        ScreenHeader(
            eyebrow = if (selecting) "Seleccionar" else "Contactos",
            title = when {
                !selecting -> "Tu agenda"
                selected.isEmpty() -> "Elige a quién eliminar"
                else -> "${selected.size} seleccionados"
            },
        ) {
            if (selecting) {
                InkIconButton(
                    InkIcon.TRASH,
                    "Eliminar seleccionados",
                    enabled = selected.isNotEmpty(),
                    tint = MaterialTheme.colorScheme.secondary,
                ) { confirmDelete = selected }
                InkIconButton(InkIcon.CLOSE, "Cancelar", onClick = ::exitSelection)
            } else {
                if (contacts.isNotEmpty()) InkIconButton(InkIcon.SELECT, "Eliminar varios") { selecting = true }
                InkIconButton(InkIcon.PERSON_ADD, "Agregar contacto", onClick = onAdd)
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth().ruledPage(firstLine = 0.dp)) {
            LazyColumn(state = listState, contentPadding = PaddingValues(bottom = 24.dp), modifier = Modifier.fillMaxSize()) {
                item(key = "search") {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(end = IndexGap)
                            .notebookRow(ruled = false)
                            .padding(start = PageStart, end = 4.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        InkTextField(query, { query = it }, "Buscar", leading = InkIcon.SEARCH, modifier = Modifier.weight(1f))
                        Spacer(Modifier.width(8.dp))
                        NameToggle(byAlias) { viewModel.updateSettings { it.copy(contactsByAlias = !byAlias) } }
                    }
                    if (requests.isNotEmpty()) {
                        InkButton(
                            text = if (requests.size == 1) "1 solicitud pendiente" else "${requests.size} solicitudes pendientes",
                            onClick = onAdd,
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(end = IndexGap)
                                .notebookRow(ruled = false)
                                .padding(start = PageStart, end = 4.dp, bottom = 8.dp),
                        )
                    }
                }
                if (showAgendaPrompt) {
                    item(key = "agenda") {
                        AgendaPrompt(
                            showingSamples = agenda.isNotEmpty(),
                            onConnect = onConnectAgenda,
                            onHide = { viewModel.updateSettings { it.copy(showDeviceContacts = false) } },
                            modifier = Modifier
                                .padding(end = IndexGap)
                                .notebookRow(ruled = false)
                                .padding(start = PageStart, end = 4.dp, bottom = 8.dp),
                        )
                    }
                }
                if (showBirthdays) {
                    item(key = "birthdays") {
                        InkSection(
                            "Próximos cumpleaños",
                            Modifier
                                .padding(end = IndexGap)
                                .notebookRow(ruled = false)
                                .padding(start = PageStart, end = 4.dp, bottom = 8.dp),
                        ) {
                            upcoming.forEach { (contact, days) ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    InkGlyph(InkIcon.CAKE, null, size = 18.dp, tint = MaterialTheme.colorScheme.secondary)
                                    Spacer(Modifier.width(10.dp))
                                    Text(nameOf(contact), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                                    Text(
                                        Birthdays.countdown(days),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
                if (contacts.isEmpty()) {
                    item(key = "empty") {
                        EmptyState(
                            title = "Aún no tienes contactos",
                            text = "Comparte tu código o pide el de tu familia y tus amigos para empezar.",
                        ) { InkButton("Agregar a alguien", onClick = onAdd) }
                    }
                }
                sections.forEach { (letter, list) ->
                    stickyHeader(key = "h$letter") { LetterHeader(letter) }
                    items(list, key = { it.key }) { entry ->
                        if (entry is ListEntry.Agenda) {
                            AgendaRow(entry.contact, onOpen = {
                                onOpenAgenda(entry.contact.id)
                            }, modifier = Modifier.padding(end = IndexGap))
                            return@items
                        }
                        val contact = (entry as ListEntry.Member).profile
                        val isSelected = contact.uid in selected
                        val toggle = { selected = if (isSelected) selected - contact.uid else selected + contact.uid }
                        if (selecting) {
                            ContactRow(
                                contact = contact,
                                name = nameOf(contact),
                                onClick = toggle,
                                onLongClick = toggle,
                                modifier = Modifier.padding(end = IndexGap),
                                trailing = { InkCheck(isSelected) },
                            )
                        } else {
                            SwipeableContactRow(
                                contact = contact,
                                name = nameOf(contact),
                                onOpen = { onOpen(contact.uid) },
                                onLongPress = {
                                    selecting = true
                                    selected = setOf(contact.uid)
                                },
                                onCall = { uriHandler.openUri(phoneUri(contact.phone)) },
                                onDelete = { confirmDelete = setOf(contact.uid) },
                            )
                        }
                    }
                }
            }

            if (sections.isNotEmpty()) {
                AlphabetIndex(
                    available = headerIndex.keys,
                    current = currentLetter,
                    onDragging = { dragging = it },
                    onPick = { letter ->
                        // Si la letra no tiene contactos, salta a la siguiente que sí tenga.
                        val target = IndexLetters.drop(IndexLetters.indexOf(letter)).firstOrNull { it in headerIndex }
                            ?: headerIndex.keys.last()
                        scope.launch { listState.scrollToItem(headerIndex.getValue(target)) }
                    },
                    modifier = Modifier.align(Alignment.CenterEnd).padding(top = 8.dp, bottom = 8.dp),
                )
            }

            LetterBubble(
                letter = currentLetter,
                visible = (dragging || listState.isScrollInProgress) && sections.size > 1 && currentLetter != null,
                modifier = Modifier.align(Alignment.Center),
            )
        }
    }

    confirmDelete?.let { ids ->
        val names = contacts.filter { it.uid in ids }.map(nameOf)
        ConfirmDialog(
            title = if (ids.size == 1) "¿Eliminar a ${names.firstOrNull() ?: "este contacto"}?" else "¿Eliminar ${ids.size} contactos?",
            text = "Dejaréis de ver los datos el uno del otro. Podéis volver a agregaros con el código.",
            confirmLabel = "Eliminar",
            onConfirm = {
                viewModel.removeContacts(ids)
                confirmDelete = null
                exitSelection()
            },
            onDismiss = { confirmDelete = null },
        )
    }
}

/** Una fila de la lista A-Z: un contacto de Círculo o alguien de la agenda del móvil. */
private sealed interface ListEntry {
    val key: String
    val name: String

    data class Member(val profile: UserProfile, override val name: String) : ListEntry {
        override val key get() = "c" + profile.uid
    }

    data class Agenda(val contact: DeviceContact) : ListEntry {
        override val key get() = "a" + contact.id
        override val name get() = contact.name
    }
}

/** Alterna entre ver el apodo o el nombre real de cada contacto. */
@Composable
private fun NameToggle(byAlias: Boolean, onToggle: () -> Unit) {
    InkButton(
        text = if (byAlias) "Apodo" else "Nombre",
        onClick = onToggle,
        style = InkButtonStyle.OUTLINED,
        modifier = Modifier.padding(top = 6.dp),
    )
}

/** Deslizar a la derecha llama y a la izquierda elimina (con confirmación). La fila vuelve a su sitio. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeableContactRow(
    contact: UserProfile,
    name: String,
    onOpen: () -> Unit,
    onLongPress: () -> Unit,
    onCall: () -> Unit,
    onDelete: () -> Unit,
) {
    val canCall = contact.phone.isNotBlank()
    val state = rememberSwipeToDismissBoxState(positionalThreshold = { it * 0.35f })
    val scope = rememberCoroutineScope()
    SwipeToDismissBox(
        state = state,
        enableDismissFromStartToEnd = canCall,
        onDismiss = { value ->
            when (value) {
                SwipeToDismissBoxValue.StartToEnd -> onCall()
                SwipeToDismissBoxValue.EndToStart -> onDelete()
                SwipeToDismissBoxValue.Settled -> Unit
            }
            // La fila nunca se queda descartada: vuelve a su sitio tras la acción.
            scope.launch { state.reset() }
        },
        // El hueco del índice queda fuera de la zona deslizable para que el color no asome debajo.
        modifier = Modifier.padding(end = IndexGap),
        backgroundContent = {
            val direction = state.dismissDirection
            if (direction == SwipeToDismissBoxValue.Settled) return@SwipeToDismissBox
            val toCall = direction == SwipeToDismissBoxValue.StartToEnd
            val color = if (toCall) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
            Row(
                Modifier.fillMaxSize().background(color).padding(horizontal = 24.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = if (toCall) Arrangement.Start else Arrangement.End,
            ) {
                val ink = MaterialTheme.colorScheme.background
                InkGlyph(if (toCall) InkIcon.PHONE else InkIcon.TRASH, null, tint = ink)
                Spacer(Modifier.width(8.dp))
                Text(if (toCall) "Llamar" else "Eliminar", style = MaterialTheme.typography.titleMedium, color = ink)
            }
        },
    ) {
        ContactRow(
            contact = contact,
            name = name,
            onClick = onOpen,
            onLongClick = onLongPress,
            trailing = if (canCall) {
                { InkIconButton(InkIcon.PHONE, "Llamar a $name", tint = MaterialTheme.colorScheme.primary, onClick = onCall) }
            } else {
                null
            },
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ContactRow(
    contact: UserProfile,
    name: String,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier
            .fillMaxWidth()
            .notebookRow()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .defaultMinSize(minHeight = 64.dp)
            .padding(start = PageStart, end = 4.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Avatar(contact, 44.dp)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            val other = if (name == contact.fullName) contact.alias else contact.fullName.takeIf { it != name }.orEmpty()
            val subtitle = contact.status.ifBlank { listOf(contact.job, other).filter { it.isNotBlank() }.joinToString(" · ") }
            if (subtitle.isNotBlank()) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        trailing?.invoke()
    }
}

/** Letra por la que vas, en grande, mientras te desplazas por la lista. */
@Composable
private fun LetterBubble(letter: String?, visible: Boolean, modifier: Modifier = Modifier) {
    AnimatedVisibility(visible = visible, enter = fadeIn(), exit = fadeOut(), modifier = modifier) {
        Box(
            Modifier
                .size(76.dp)
                .background(MaterialTheme.colorScheme.background, CircleShape)
                .border(1.dp, MaterialTheme.colorScheme.onBackground, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(letter.orEmpty(), style = MaterialTheme.typography.displayLarge)
        }
    }
}
