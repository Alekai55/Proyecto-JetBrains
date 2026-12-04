package com.circulo.ui.feed

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.circulo.domain.MediaItem
import com.circulo.domain.MediaType
import com.circulo.ui.AppViewModel
import com.circulo.ui.components.Eyebrow
import com.circulo.ui.components.InkButton
import com.circulo.ui.components.InkButtonStyle
import com.circulo.ui.components.InkChoice
import com.circulo.ui.components.InkIcon
import com.circulo.ui.components.InkIconButton
import com.circulo.ui.components.InkTextField
import com.circulo.ui.components.ScreenHeader
import com.circulo.ui.util.Dates

private const val MAX_ITEMS = 5
private const val MAX_RATING = 5

/** "Mi día": lo que he visto, leído o jugado hoy. Se guarda 7 días y lo ven quienes ven mis gustos. */
@Composable
fun MyDayScreen(viewModel: AppViewModel, onBack: () -> Unit) {
    val me by viewModel.myProfile.collectAsState()
    val busy by viewModel.busy.collectAsState()
    val today = Dates.today().toString()
    var items by remember(me?.uid) {
        mutableStateOf(me?.dailyMedia.orEmpty().filter { it.day == today }.ifEmpty { listOf(MediaItem()) })
    }

    Column(Modifier.fillMaxSize()) {
        ScreenHeader(eyebrow = "Mi día", title = "¿Qué has disfrutado hoy?", onBack = onBack)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                "Lo verán los contactos que pueden ver tus gustos, durante 7 días.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            items.forEachIndexed { index, item ->
                MediaEditor(
                    item = item,
                    onChange = { changed -> items = items.mapIndexed { i, old -> if (i == index) changed else old } },
                    onRemove = { items = items.filterIndexed { i, _ -> i != index } },
                )
            }
            if (items.size < MAX_ITEMS) {
                InkButton(
                    "Añadir otra cosa",
                    onClick = { items = items + MediaItem() },
                    style = InkButtonStyle.TEXT,
                    icon = InkIcon.PLUS,
                )
            }
            InkButton(
                text = "Compartir",
                enabled = !busy,
                onClick = { viewModel.saveTodayMedia(items, onBack) },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun MediaEditor(item: MediaItem, onChange: (MediaItem) -> Unit, onRemove: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Eyebrow(item.type.label, Modifier.weight(1f))
            InkIconButton(InkIcon.CLOSE, "Quitar", onClick = onRemove)
        }
        InkChoice(
            options = listOf(MediaType.SERIES, MediaType.MOVIE, MediaType.BOOK).map { it.label to it },
            selected = item.type,
            onSelect = { onChange(item.copy(type = it)) },
        )
        InkChoice(
            options = listOf(MediaType.GAME, MediaType.PODCAST, MediaType.OTHER).map { it.label to it },
            selected = item.type,
            onSelect = { onChange(item.copy(type = it)) },
        )
        InkTextField(item.title, { onChange(item.copy(title = it)) }, "Título")
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Nota  ", style = MaterialTheme.typography.bodyMedium)
            (1..MAX_RATING).forEach { star ->
                Text(
                    if (star <= item.rating) "★" else "☆",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier
                        .semantics { contentDescription = "$star de $MAX_RATING" }
                        .clickable(role = Role.Button) { onChange(item.copy(rating = if (item.rating == star) 0 else star)) }
                        .padding(6.dp),
                )
            }
        }
        InkTextField(item.description, { onChange(item.copy(description = it)) }, "Una línea sobre ello (opcional)", singleLine = false)
    }
}
