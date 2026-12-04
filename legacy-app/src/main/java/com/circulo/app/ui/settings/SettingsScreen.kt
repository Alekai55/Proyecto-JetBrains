package com.circulo.app.ui.settings

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.circulo.app.data.ThemeMode
import com.circulo.app.notify.Scheduler
import com.circulo.app.ui.AppViewModel
import com.circulo.app.ui.components.SectionCard
import com.circulo.app.ui.theme.Palettes
import com.circulo.app.data.Category
import com.circulo.app.data.CirclesView
import com.circulo.app.ui.privacy.CategoryPicker

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(vm: AppViewModel) {
    val s by vm.settings.collectAsStateWithLifecycle()
    val ctx = LocalContext.current

    Scaffold(topBar = { CenterAlignedTopAppBar(title = { Text("Ajustes") }) }) { pad ->
        Column(
            Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SectionCard("Apariencia") {
                Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        ThemeMode.entries.forEachIndexed { i, m ->
                            SegmentedButton(
                                selected = s.themeMode == m,
                                onClick = { vm.updateSettings { it.copy(themeMode = m) } },
                                shape = SegmentedButtonDefaults.itemShape(i, ThemeMode.entries.size),
                            ) { Text(m.label) }
                        }
                    }
                    if (Build.VERSION.SDK_INT >= 31) Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Colores del fondo de pantalla")
                            Text("Material You", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(s.dynamicColor, { v -> vm.updateSettings { it.copy(dynamicColor = v) } })
                    }
                    if (!s.dynamicColor) {
                        Text("Color de la app", style = MaterialTheme.typography.labelLarge)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Palettes.forEachIndexed { i, a ->
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Box(
                                        Modifier.size(48.dp).clip(CircleShape).background(a.seed)
                                            .border(3.dp, if (s.accent == i) MaterialTheme.colorScheme.onSurface else Color.Transparent, CircleShape)
                                            .clickable { vm.updateSettings { it.copy(accent = i) } },
                                        contentAlignment = Alignment.Center,
                                    ) { if (s.accent == i) Icon(Icons.Default.Check, null, tint = Color.White) }
                                    Text(a.name, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                    Text("Vista de Mis Círculos", style = MaterialTheme.typography.labelLarge)
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        CirclesView.entries.forEachIndexed { i, v ->
                            SegmentedButton(
                                selected = s.circlesView == v,
                                onClick = { vm.updateSettings { it.copy(circlesView = v) } },
                                shape = SegmentedButtonDefaults.itemShape(i, CirclesView.entries.size),
                                icon = {},
                            ) { Text(listOf("☎️", "▦", "☰")[i] + " " + v.label) }
                        }
                    }
                    Text("Tamaño del texto: ${(s.fontScale * 100).toInt()} %", style = MaterialTheme.typography.labelLarge)
                    Slider(
                        value = s.fontScale, onValueChange = { v -> vm.updateSettings { it.copy(fontScale = v) } },
                        valueRange = 0.85f..1.35f, steps = 9,
                    )
                    Text("Así se verá el texto de tus contactos.", style = MaterialTheme.typography.bodyLarge)
                    Spacer(Modifier.height(4.dp))
                }
            }

            SectionCard("Privacidad") {
                val privacy by vm.privacy.collectAsStateWithLifecycle()
                Column(Modifier.padding(horizontal = 16.dp)) {
                    Text(
                        "Qué ven los contactos que no están en ningún círculo",
                        style = MaterialTheme.typography.labelLarge,
                    )
                    CategoryPicker(
                        selected = privacy.defaultCategories.mapNotNull { Category.of(it) }.toSet(),
                        onChange = { vm.setDefaultCategories(it) },
                        showTemplates = false,
                    )
                }
            }

            SectionCard("Ayuda") {
                ListItem(
                    modifier = Modifier.clickable { vm.setOnboardingDone(false) },
                    leadingContent = { Text("🧭", style = MaterialTheme.typography.titleLarge) },
                    headlineContent = { Text("Ver la guía de bienvenida") },
                    supportingContent = { Text("Pestañas, círculos y cómo eliges qué compartes") },
                )
            }

            SectionCard("Barra inferior") {
                Toggle("Mostrar nombres", "Texto bajo los iconos de la barra", s.showNavLabels) { v -> vm.updateSettings { it.copy(showNavLabels = v) } }
            }

            SectionCard("Notificaciones") {
                Toggle("Cambios importantes", "Mudanzas, trabajo, pareja, teléfono…", s.notifyChanges) { v -> vm.updateSettings { it.copy(notifyChanges = v) } }
                Toggle("Recomendaciones", "Lo que ve y juega tu círculo", s.notifyMedia) { v -> vm.updateSettings { it.copy(notifyMedia = v) } }
                Toggle("Cumpleaños", "Aviso el mismo día", s.notifyBirthdays) { v -> vm.updateSettings { it.copy(notifyBirthdays = v) } }
                Toggle("Pregunta diaria", "A las 21:00: ¿qué has visto o jugado hoy?", s.weeklyReminder) { v -> vm.updateSettings { it.copy(weeklyReminder = v) } }
                TextButton(onClick = { Scheduler.runNow(ctx); vm.toast("Buscando novedades…") }, modifier = Modifier.padding(horizontal = 8.dp)) {
                    Text("Buscar novedades ahora")
                }
            }

            Text(
                "Círculo 0.1 · Tus datos solo los ven las personas que has aceptado.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun Toggle(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    ListItem(
        modifier = Modifier.clickable { onChange(!checked) },
        headlineContent = { Text(title) },
        supportingContent = { Text(subtitle) },
        trailingContent = { Switch(checked, onChange) },
    )
}
