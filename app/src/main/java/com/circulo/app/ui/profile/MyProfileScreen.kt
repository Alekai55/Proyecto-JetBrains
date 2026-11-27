package com.circulo.app.ui.profile

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.circulo.app.ui.AppViewModel
import com.circulo.app.ui.contacts.ProfileDetails
import com.circulo.app.ui.contacts.ProfileHeader
import com.circulo.app.ui.privacy.PreviewPickerDialog
import com.circulo.app.ui.privacy.WhoSeesCard
import com.circulo.app.util.Actions
import com.circulo.app.util.Weeks

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyProfileScreen(vm: AppViewModel, onEdit: () -> Unit, onWeekly: () -> Unit, onPreviewAs: (String) -> Unit) {
    val me by vm.myProfile.collectAsStateWithLifecycle()
    val ctx = LocalContext.current
    @Suppress("DEPRECATION") val clipboard = LocalClipboardManager.current
    val p = me ?: return

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Mi tarjeta") },
                actions = {
                    IconButton(onClick = onEdit) { Icon(Icons.Default.Edit, "Editar") }
                },
            )
        },
    ) { pad ->
        Column(
            Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            ProfileHeader(p)

            // Código para que te agreguen
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Tu código", style = MaterialTheme.typography.labelLarge)
                        Text(p.shareCode, style = MaterialTheme.typography.headlineMedium, fontFamily = FontFamily.Monospace)
                        Text("Compártelo para que te agreguen", style = MaterialTheme.typography.bodySmall)
                    }
                    IconButton(onClick = { clipboard.setText(AnnotatedString(p.shareCode)); vm.toast("Código copiado") }) {
                        Icon(Icons.Default.ContentCopy, "Copiar")
                    }
                    FilledIconButton(onClick = { Actions.shareCode(ctx, p.shareCode, p.displayName) }) {
                        Icon(Icons.Default.Share, "Compartir")
                    }
                }
            }

            // Recordatorio semanal
            val thisWeek = p.mediaWeek == Weeks.current() && p.weeklyMedia.isNotEmpty()
            Card(onClick = onWeekly, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("🍿", style = MaterialTheme.typography.headlineMedium)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(if (thisWeek) "Esta semana has compartido ${p.weeklyMedia.size}" else "¿Qué has visto o jugado esta semana?",
                            style = MaterialTheme.typography.titleSmall)
                        Text("Series, pelis, juegos, libros…", style = MaterialTheme.typography.bodySmall)
                    }
                    Icon(Icons.Default.ChevronRight, null)
                }
            }

            ProfileDetails(p, isMe = true)
            var picking by remember { mutableStateOf(false) }
            WhoSeesCard(vm, onPreview = { picking = true })
            if (picking) PreviewPickerDialog(vm, onPick = { picking = false; onPreviewAs(it) }, onDismiss = { picking = false })
            OutlinedButton(onClick = vm::signOut, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.AutoMirrored.Filled.Logout, null); Spacer(Modifier.width(8.dp)); Text("Cerrar sesión")
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
