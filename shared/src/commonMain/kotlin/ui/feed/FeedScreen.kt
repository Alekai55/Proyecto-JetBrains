package com.circulo.ui.feed

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.semantics.Role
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
import com.circulo.ui.components.ScreenHeader
import com.circulo.ui.theme.LocalPaper
import com.circulo.ui.theme.NoteHolder
import com.circulo.ui.theme.PinnedNote
import com.circulo.ui.theme.corkBoard
import com.circulo.ui.util.Birthdays
import com.circulo.ui.util.Dates
import kotlin.time.Clock

private enum class FeedPage { CHANGES, DAILY, WEEKLY }

private const val MINUTE_MS = 60_000L
private const val HOUR_MS = 60 * MINUTE_MS
private const val DAY_MS = 24 * HOUR_MS

/**
 * Novedades como un tablón de anuncios: cada cambio, cumpleaños o "Mi día" de tu gente es una
 * nota de papel colgada en el corcho. Vista Cambios, Diario o Resumen semanal.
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
    val tones = LocalPaper.current

    Column(Modifier.fillMaxSize().corkBoard()) {
        ScreenHeader(eyebrow = "Novedades", title = "El tablón de tu gente")
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            InkChoice(
                options = listOf("Cambios" to FeedPage.CHANGES, "Diario" to FeedPage.DAILY, "Semana" to FeedPage.WEEKLY),
                selected = page,
                onSelect = { page = it },
                modifier = Modifier.background(tones.note, MaterialTheme.shapes.small),
            )
            birthdaysToday.forEachIndexed { index, contact ->
                PinnedNote(index, Modifier.fillMaxWidth(), color = tones.noteYellow, holder = NoteHolder.TAPE) {
                    Row(
                        Modifier.fillMaxWidth().clickable(role = Role.Button) { onOpenContact(contact.uid) },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        InkGlyph(InkIcon.CAKE, null, tint = MaterialTheme.colorScheme.secondary)
                        Spacer(Modifier.width(12.dp))
                        Text("Hoy es el cumpleaños de ${contact.displayName}", style = MaterialTheme.typography.titleMedium)
                    }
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

/** Las notas se cuelgan alternando un poco a izquierda y derecha, como en un tablón de verdad. */
@Composable
private fun BoardRow(index: Int, content: @Composable () -> Unit) {
    Box(Modifier.fillMaxWidth(), contentAlignment = if (index % 2 == 0) Alignment.CenterStart else Alignment.CenterEnd) {
        Box(Modifier.fillMaxWidth(0.94f)) { content() }
    }
}

@Composable
private fun EmptyNote(title: String, text: String) {
    PinnedNote(0, Modifier.fillMaxWidth()) { EmptyState(title, text) }
}

@Composable
private fun Changes(events: List<FeedEvent>, byUid: Map<String, UserProfile>, onOpenContact: (String) -> Unit) {
    if (events.isEmpty()) {
        EmptyNote("Todo tranquilo", "Cuando alguien de tu gente cambie algo de su tarjeta, lo verás aquí.")
        return
    }
    val now = Clock.System.now().toEpochMilliseconds()
    val tones = LocalPaper.current
    events.forEachIndexed { index, event ->
        val person = byUid[event.ownerUid]
        val name = person?.displayName ?: event.ownerName
        val isMedia = event.kind == FeedEvent.Kind.MEDIA
        val text = when (event.kind) {
            FeedEvent.Kind.CHANGE -> event.text
            FeedEvent.Kind.MEDIA -> event.media?.let { "${it.type.verb} ${it.title}" } ?: event.text
        }
        BoardRow(index) {
            PinnedNote(index, Modifier.fillMaxWidth(), color = if (isMedia) tones.noteMint else tones.note) {
                NoteBody(
                    title = name,
                    text = text,
                    footer = relativeTime(now - event.at),
                    avatar = { if (person != null) Avatar(person, 40.dp) else Avatar("", name, 40.dp) },
                    onClick = person?.let { { onOpenContact(event.ownerUid) } },
                )
            }
        }
    }
}

/** Contenido de una nota: avatar, quién, qué y cuándo. */
@Composable
private fun NoteBody(title: String, text: String, footer: String, avatar: @Composable () -> Unit, onClick: (() -> Unit)?) {
    Row(
        Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier),
        verticalAlignment = Alignment.Top,
    ) {
        avatar()
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            if (text.isNotBlank()) Text(text, style = MaterialTheme.typography.bodyLarge)
            if (footer.isNotBlank()) {
                Text(
                    footer,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
    }
}

/** Rótulo de papel para separar los días en el tablón. */
@Composable
private fun DayLabel(text: String) {
    Box(
        Modifier
            .background(LocalPaper.current.noteYellow, MaterialTheme.shapes.small)
            .padding(horizontal = 12.dp, vertical = 4.dp),
    ) { Eyebrow(text, color = MaterialTheme.colorScheme.onBackground) }
}

@Composable
private fun ShareDayButton(onShareMyDay: () -> Unit) {
    InkButton("Comparte tu día", onClick = onShareMyDay, icon = InkIcon.STAR, modifier = Modifier.fillMaxWidth())
}

@Composable
private fun Daily(entries: List<DailyEntry>, onOpenContact: (String) -> Unit, onShareMyDay: () -> Unit) {
    ShareDayButton(onShareMyDay)
    if (entries.isEmpty()) {
        EmptyNote("Nadie ha compartido su día", "Lo que tus contactos vean, lean o jueguen aparecerá aquí durante 7 días.")
        return
    }
    val today = Dates.today()
    val tones = LocalPaper.current
    var index = 0
    entries.groupBy { it.day }.forEach { (day, items) ->
        DayLabel(Dates.parse(day)?.let { Dates.dayLabel(it, today) } ?: day)
        items.forEach { entry ->
            val slot = index++
            BoardRow(slot) {
                PinnedNote(slot, Modifier.fillMaxWidth(), color = tones.noteMint) {
                    NoteBody(
                        title = entry.person.displayName,
                        text = "${entry.item.type.verb} ${entry.item.title}",
                        footer = listOfNotNull(
                            entry.item.rating.takeIf { it > 0 }?.let { "★".repeat(it) },
                            entry.item.description.takeIf { it.isNotBlank() },
                        ).joinToString(" · "),
                        avatar = { Avatar(entry.person, 40.dp) },
                        onClick = { onOpenContact(entry.person.uid) },
                    )
                }
            }
        }
    }
}

@Composable
private fun Weekly(trends: List<MediaTrend>, onShareMyDay: () -> Unit) {
    ShareDayButton(onShareMyDay)
    if (trends.isEmpty()) {
        EmptyNote("Semana en blanco", "Aquí verás lo que más se ha visto, leído o jugado entre tus contactos.")
        return
    }
    val tones = LocalPaper.current
    trends.forEachIndexed { index, trend ->
        BoardRow(index) {
            PinnedNote(index, Modifier.fillMaxWidth(), color = if (index == 0) tones.noteYellow else tones.note) {
                Row(verticalAlignment = Alignment.Top) {
                    Text(
                        "${index + 1}",
                        style = MaterialTheme.typography.displayLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.width(52.dp),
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
