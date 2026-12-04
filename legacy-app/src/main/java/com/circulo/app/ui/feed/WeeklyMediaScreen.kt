package com.circulo.app.ui.feed

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.circulo.app.data.MediaItem
import com.circulo.app.data.MediaType
import com.circulo.app.ui.AppViewModel
import com.circulo.app.ui.components.BackTopBar
import com.circulo.app.ui.components.SectionCard
import com.circulo.app.util.Days

@Composable
fun WeeklyMediaScreen(vm: AppViewModel, onBack: () -> Unit) {
    val me by vm.myProfile.collectAsStateWithLifecycle()
    val trends by vm.trends.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()

    val items = remember { mutableStateListOf<MediaItem>() }
    var loaded by remember { mutableStateOf(false) }
    LaunchedEffect(me) {
        val p = me ?: return@LaunchedEffect
        if (!loaded) {
            items.addAll(p.recentMedia.filter { it.day == Days.today() })
            if (items.isEmpty()) items.add(MediaItem(type = MediaType.SERIE.name))
            loaded = true
        }
    }
    val mine = items.map { it.key }.toSet()

    Scaffold(
        topBar = { BackTopBar("Mi día", onBack) },
        bottomBar = {
            Surface(tonalElevation = 3.dp) {
                Button(
                    onClick = { vm.saveTodayMedia(items.toList(), onBack) },
                    enabled = !busy && loaded,
                    modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp).heightIn(min = 52.dp),
                ) { Text("Compartir con mi círculo") }
            }
        },
    ) { pad ->
        Column(
            Modifier.padding(pad).imePadding().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                "¿Qué has visto, jugado o leído hoy? Tus contactos lo verán en Novedades y, al final de la semana, en el resumen.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            val suggestions = trends.filter { it.title.lowercase() !in mine }
            if (suggestions.isNotEmpty()) {
                Text("Tu círculo está con…  (toca si tú también)", style = MaterialTheme.typography.titleSmall)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(suggestions) { t ->
                        SuggestionChip(
                            onClick = {
                                items.removeAll { it.title.isBlank() }
                                items.add(MediaItem(title = t.title, type = t.type.name))
                            },
                            label = { Text("${t.type.emoji} ${t.title}") },
                        )
                    }
                }
            }

            items.forEachIndexed { i, m ->
                MediaEditor(
                    m,
                    onChange = { items[i] = it },
                    onRemove = { items.removeAt(i) },
                )
            }
            OutlinedButton(onClick = { items.add(MediaItem(type = MediaType.SERIE.name)) }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.Add, null); Spacer(Modifier.width(8.dp)); Text("Añadir otro")
            }

            // Lo que ya compartiste los días anteriores (se conserva 7 días)
            val earlier = me?.recentMedia.orEmpty().filter { it.day.isNotBlank() && it.day != Days.today() }
            if (earlier.isNotEmpty()) {
                Text("Días anteriores", style = MaterialTheme.typography.titleSmall)
                earlier.sortedByDescending { it.day }.forEach { m ->
                    Text(
                        "${Days.label(m.day)} · ${m.mediaType.emoji} ${m.title}" + if (m.rating > 0) "  " + "★".repeat(m.rating) else "",
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MediaEditor(m: MediaItem, onChange: (MediaItem) -> Unit, onRemove: () -> Unit) {
    SectionCard {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MediaType.entries.forEach { t ->
                    FilterChip(m.mediaType == t, { onChange(m.copy(type = t.name)) }, { Text("${t.emoji} ${t.label}") })
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    m.title, { onChange(m.copy(title = it)) }, label = { Text("Título") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onRemove) { Icon(Icons.Default.Delete, "Quitar") }
            }
            OutlinedTextField(
                m.description, { onChange(m.copy(description = it.take(280))) },
                label = { Text("Descripción") },
                placeholder = { Text("¿Qué te ha parecido? Temporada, plataforma, sin spoilers…") },
                supportingText = { Text("${m.description.length}/280") },
                minLines = 2, maxLines = 5,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth(),
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Puntuación", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.width(8.dp))
                (1..5).forEach { s ->
                    IconButton(onClick = { onChange(m.copy(rating = if (m.rating == s) 0 else s)) }, modifier = Modifier.size(36.dp)) {
                        Icon(
                            if (s <= m.rating) Icons.Default.Star else Icons.Default.StarBorder, "$s estrellas",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
    }
}
