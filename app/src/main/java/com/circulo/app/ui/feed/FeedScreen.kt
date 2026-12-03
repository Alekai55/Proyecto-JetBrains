package com.circulo.app.ui.feed

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.circulo.app.data.ContactGroup
import com.circulo.app.data.FeedEvent
import com.circulo.app.data.UserProfile
import com.circulo.app.ui.AppViewModel
import com.circulo.app.ui.MediaTrend
import com.circulo.app.ui.DailyEntry
import com.circulo.app.util.Days
import androidx.compose.runtime.saveable.rememberSaveable
import com.circulo.app.ui.components.Avatar
import com.circulo.app.ui.components.AvatarStack
import com.circulo.app.ui.components.EmptyState
import android.text.format.DateUtils

/** Frase tipo "Tu grupo Familia ha visto Dexter" o "Ana y Luis han jugado a GTA VI". */
fun trendSentence(t: MediaTrend, groups: List<ContactGroup>): String {
    val ids = t.people.map { it.uid }.toSet()
    val verb = t.type.verb
    if (t.people.size == 1) return "${t.people[0].displayName} $verb ${t.title}"
    val group = groups.filter { g -> ids.all { it in g.memberIds } }.minByOrNull { it.memberIds.size }
    val plural = verb.replace("ha ", "han ")
    return when {
        group != null -> "Tu grupo ${group.emoji} ${group.name} $plural ${t.title}"
        t.people.size == 2 -> "${t.people[0].displayName} y ${t.people[1].displayName} $plural ${t.title}"
        else -> "${t.people[0].displayName} y ${t.people.size - 1} más $plural ${t.title}"
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedScreen(vm: AppViewModel, onOpenContact: (String) -> Unit, onAddMedia: () -> Unit) {
    val trends by vm.trends.collectAsStateWithLifecycle()
    val daily by vm.daily.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(0) } // 0 = Hoy (diario), 1 = Semana (resumen)
    val events by vm.events.collectAsStateWithLifecycle()
    val groups by vm.groups.collectAsStateWithLifecycle()
    val contacts by vm.contacts.collectAsStateWithLifecycle()
    val refreshing by vm.refreshing.collectAsStateWithLifecycle()
    LaunchedEffect(contacts.size) { vm.refreshEvents() }

    val changes = events.filter { it.kind == FeedEvent.KIND_CHANGE }
    val byUid = contacts.associateBy { it.uid }

    Scaffold(
        topBar = { CenterAlignedTopAppBar(title = { Text("Novedades") }) },
        floatingActionButton = {
            ExtendedFloatingActionButton(onClick = onAddMedia, icon = { Icon(Icons.Default.Add, null) }, text = { Text("Mi día") })
        },
    ) { pad ->
        PullToRefreshBox(isRefreshing = refreshing, onRefresh = { vm.refreshEvents() }, modifier = Modifier.padding(pad)) {
        LazyColumn(
            Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    listOf("📅 Diario", "🍿 Resumen semanal").forEachIndexed { i, label ->
                        SegmentedButton(
                            selected = tab == i, onClick = { tab = i },
                            shape = SegmentedButtonDefaults.itemShape(i, 2),
                        ) { Text(label, maxLines = 1) }
                    }
                }
            }
            if (tab == 0) {
                if (daily.isEmpty()) item {
                    EmptyState("📺", "Nadie ha compartido aún", "Sé el primero: cuenta qué has visto, jugado o leído hoy.")
                }
                daily.groupBy { it.day }.forEach { (day, list) ->
                    item(key = "d$day") {
                        Text(Days.label(day), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 4.dp))
                    }
                    items(list, key = { "e" + it.day + it.person.uid + it.item.key }) { e -> DailyCard(e) { onOpenContact(e.person.uid) } }
                }
            } else {
                item { Text("Lo más visto, jugado y leído en tu círculo en los últimos 7 días", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                if (trends.isEmpty()) item {
                    EmptyState("🍿", "Aún no hay resumen", "Cuando tu círculo comparta su día, aquí verás lo más popular de la semana.")
                }
                items(trends, key = { "t" + it.title.lowercase() }) { t -> TrendCard(t, groups) }
            }

            item { Spacer(Modifier.height(8.dp)); Text("🔔 Cambios recientes", style = MaterialTheme.typography.titleMedium) }
            if (changes.isEmpty()) item {
                Text("Sin cambios en las últimas 3 semanas.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            items(changes, key = { it.ownerUid + it.id }) { e -> EventRow(e, byUid[e.ownerUid]) { onOpenContact(e.ownerUid) } }
        }
        }
    }
}

/** Lo que un contacto compartió un día concreto. */
@Composable
private fun DailyCard(e: DailyEntry, onClick: () -> Unit) {
    ElevatedCard(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
            Avatar(e.person.photo, e.person.fullName, 40.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    "${e.person.displayName} ${e.item.mediaType.verb}",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text("${e.item.mediaType.emoji} ${e.item.title}", style = MaterialTheme.typography.titleMedium)
                if (e.item.rating > 0) Text("★".repeat(e.item.rating), color = MaterialTheme.colorScheme.primary)
                if (e.item.description.isNotBlank()) Text(e.item.description, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun TrendCard(t: MediaTrend, groups: List<ContactGroup>) {
    ElevatedCard(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(t.type.emoji, style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(t.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(trendSentence(t, groups), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (t.avgRating > 0) Text("★ %.1f".format(t.avgRating), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
            AvatarStack(t.people.map { it.photo to it.fullName })
        }
    }
}

@Composable
private fun EventRow(e: FeedEvent, owner: UserProfile?, onClick: () -> Unit) {
    ListItem(
        modifier = Modifier.clickable(onClick = onClick),
        leadingContent = { Avatar(owner?.photo ?: "", owner?.fullName ?: e.ownerName, 40.dp) },
        headlineContent = { Text(e.text) },
        supportingContent = { Text(DateUtils.getRelativeTimeSpanString(e.at).toString()) },
    )
}
