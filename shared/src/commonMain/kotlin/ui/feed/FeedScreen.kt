package com.circulo.ui.feed

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.circulo.domain.FeedEvent
import com.circulo.domain.UserProfile
import com.circulo.ui.AppViewModel
import com.circulo.ui.DailyEntry
import com.circulo.ui.MediaTrend
import com.circulo.ui.components.Avatar
import com.circulo.ui.components.EmptyState
import com.circulo.ui.components.Eyebrow
import com.circulo.ui.components.InkButton
import com.circulo.ui.components.InkChoice
import com.circulo.ui.components.InkGlyph
import com.circulo.ui.components.InkIcon
import com.circulo.ui.components.InkListRow
import com.circulo.ui.components.Rule
import com.circulo.ui.components.ScreenHeader
import com.circulo.ui.util.Birthdays
import com.circulo.ui.util.Dates
import kotlin.time.Clock

private enum class FeedPage { CHANGES, DAILY, WEEKLY }

private const val MINUTE_MS = 60_000L
private const val HOUR_MS = 60 * MINUTE_MS
private const val DAY_MS = 24 * HOUR_MS

/**
 * Novedades: lo que ha cambiado en las tarjetas de tu gente, los cumpleaños de hoy y "Mi día"
 * de tus contactos, en vista Diario o Resumen semanal.
 */
@Composable
fun FeedScreen(viewModel: AppViewModel, onOpenContact: (String) -> Unit, onShareMyDay: () -> Unit) {
    val events by viewModel.feed.collectAsState()
    val contacts by viewModel.contacts.collectAsState()
    val daily by viewModel.daily.collectAsState()
    val trends by viewModel.trends.collectAsState()
    var page by rememberSaveable { mutableStateOf(FeedPage.CHANGES) }
    val byUid = contacts.associateBy { it.uid }
    val today = Dates.today()
    val birthdaysToday = contacts.filter { contact ->
        Dates.parse(contact.birthday)?.let { Birthdays.daysUntil(it, today) == 0 } == true
    }

    Column(Modifier.fillMaxSize()) {
        ScreenHeader(eyebrow = "Novedades", title = "Lo que ha cambiado en tu gente")
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            InkChoice(
                options = listOf("Cambios" to FeedPage.CHANGES, "Diario" to FeedPage.DAILY, "Semana" to FeedPage.WEEKLY),
                selected = page,
                onSelect = { page = it },
            )
            birthdaysToday.forEach { contact ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.secondary, MaterialTheme.shapes.medium)
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    InkGlyph(InkIcon.CAKE, null, tint = MaterialTheme.colorScheme.secondary)
                    Spacer(Modifier.width(12.dp))
                    Text("Hoy es el cumpleaños de ${contact.displayName}", style = MaterialTheme.typography.titleMedium)
                }
            }
            when (page) {
                FeedPage.CHANGES -> Changes(events, byUid, onOpenContact)
                FeedPage.DAILY -> Daily(daily, onOpenContact, onShareMyDay)
                FeedPage.WEEKLY -> Weekly(trends, onShareMyDay)
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun Changes(events: List<FeedEvent>, byUid: Map<String, UserProfile>, onOpenContact: (String) -> Unit) {
    if (events.isEmpty()) {
        EmptyState("Todo tranquilo", "Cuando alguien de tu gente cambie algo de su tarjeta, lo verás aquí.")
        return
    }
    val now = Clock.System.now().toEpochMilliseconds()
    Column {
        events.forEach { event ->
            val person = byUid[event.ownerUid]
            val name = person?.displayName ?: event.ownerName
            val text = when (event.kind) {
                FeedEvent.Kind.CHANGE -> event.text
                FeedEvent.Kind.MEDIA -> event.media?.let { "${it.type.verb} ${it.title}" } ?: event.text
            }
            InkListRow(
                title = name,
                subtitle = "$text · ${relativeTime(now - event.at)}",
                leading = { Avatar(person?.photo.orEmpty(), name, 44.dp) },
                onClick = if (person != null) {
                    { onOpenContact(event.ownerUid) }
                } else {
                    null
                },
            )
        }
    }
}

@Composable
private fun Daily(entries: List<DailyEntry>, onOpenContact: (String) -> Unit, onShareMyDay: () -> Unit) {
    InkButton("Comparte tu día", onClick = onShareMyDay, icon = InkIcon.STAR, modifier = Modifier.fillMaxWidth())
    if (entries.isEmpty()) {
        EmptyState("Nadie ha compartido su día", "Lo que tus contactos vean, lean o jueguen aparecerá aquí durante 7 días.")
        return
    }
    val today = Dates.today()
    entries.groupBy { it.day }.forEach { (day, items) ->
        Eyebrow(Dates.parse(day)?.let { Dates.dayLabel(it, today) } ?: day)
        Column {
            items.forEach { entry ->
                InkListRow(
                    title = "${entry.person.displayName} ${entry.item.type.verb} ${entry.item.title}",
                    subtitle = listOfNotNull(
                        entry.item.rating.takeIf { it > 0 }?.let { "★".repeat(it) },
                        entry.item.description.takeIf { it.isNotBlank() },
                    ).joinToString(" · "),
                    leading = { Avatar(entry.person.photo, entry.person.fullName, 40.dp) },
                    onClick = { onOpenContact(entry.person.uid) },
                )
            }
        }
        Rule()
    }
}

@Composable
private fun Weekly(trends: List<MediaTrend>, onShareMyDay: () -> Unit) {
    InkButton("Comparte tu día", onClick = onShareMyDay, icon = InkIcon.STAR, modifier = Modifier.fillMaxWidth())
    if (trends.isEmpty()) {
        EmptyState("Semana en blanco", "Aquí verás lo que más se ha visto, leído o jugado entre tus contactos.")
        return
    }
    trends.forEachIndexed { index, trend ->
        Row(verticalAlignment = Alignment.Top) {
            Text(
                "${index + 1}",
                style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.width(56.dp),
            )
            Column(Modifier.weight(1f)) {
                Eyebrow(trend.type.label)
                Text(trend.title, style = MaterialTheme.typography.titleLarge)
                Text(
                    peopleSentence(trend),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private fun peopleSentence(trend: MediaTrend): String {
    val names = trend.people.map { it.displayName }
    val who = when (names.size) {
        1 -> names.first()
        else -> names.dropLast(1).joinToString(", ") + " y " + names.last()
    }
    val verb = if (names.size == 1) trend.type.verb else trend.type.verb.replaceFirst("ha ", "han ")
    val rating = if (trend.averageRating > 0) " · media ${(trend.averageRating * 10).toInt() / 10.0} ★" else ""
    return "$who $verb$rating"
}

private fun relativeTime(elapsedMs: Long): String = when {
    elapsedMs < HOUR_MS -> "hace ${(elapsedMs / MINUTE_MS).coerceAtLeast(1)} min"
    elapsedMs < DAY_MS -> "hace ${elapsedMs / HOUR_MS} h"
    elapsedMs < 2 * DAY_MS -> "ayer"
    else -> "hace ${elapsedMs / DAY_MS} días"
}
