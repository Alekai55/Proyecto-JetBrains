package com.circulo.app.ui.profile

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.circulo.app.ui.AppViewModel
import com.circulo.app.ui.components.Avatar
import com.circulo.app.ui.components.BackTopBar
import com.circulo.app.ui.contacts.ProfileDetails
import com.circulo.app.ui.privacy.PreviewPickerDialog
import com.circulo.app.ui.privacy.WhoSeesList
import com.circulo.app.util.Actions
import com.circulo.app.util.Birthdays
import com.circulo.app.util.Weeks

/**
 * Mi tarjeta: lo esencial a la vista y lo demás a un toque.
 * - Foto grande, nombre y alias.
 * - Código para que te agreguen: tapado hasta que lo tocas.
 * - Teléfono, email y cumpleaños en tres cajas.
 * - "Mis datos" (el resto, con el lápiz para editar) y "Quién ve cada dato" en pantallas aparte.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyProfileScreen(
    vm: AppViewModel,
    onWeekly: () -> Unit,
    onPreviewAs: (String) -> Unit,
    onMyData: () -> Unit,
) {
    val me by vm.myProfile.collectAsStateWithLifecycle()
    val contacts by vm.contacts.collectAsStateWithLifecycle()
    val ctx = LocalContext.current
    @Suppress("DEPRECATION") val clipboard = LocalClipboardManager.current
    val p = me ?: return
    var showCode by rememberSaveable { mutableStateOf(false) }
    var whoSees by remember { mutableStateOf(false) }
    var picking by remember { mutableStateOf(false) }

    Scaffold(topBar = { CenterAlignedTopAppBar(title = { Text("Mi tarjeta") }) }) { pad ->
        Column(
            Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Cabecera grande
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Avatar(p.photo, p.fullName, 148.dp)
                Spacer(Modifier.height(12.dp))
                Text(p.fullName.ifBlank { p.displayName }, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
                if (p.alias.isNotBlank()) Text("“${p.alias}”", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                if (p.status.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    AssistChip(onClick = onMyData, label = { Text(p.status) })
                }
            }

            // Código: tapado hasta tocarlo
            Card(
                onClick = { showCode = !showCode },
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            ) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(if (showCode) Icons.Default.LockOpen else Icons.Default.Lock, null)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Tu código", style = MaterialTheme.typography.labelLarge)
                        AnimatedContent(showCode, label = "code") { visible ->
                            if (visible) Text(p.shareCode, style = MaterialTheme.typography.headlineMedium, fontFamily = FontFamily.Monospace)
                            else Text(
                                "••••••", style = MaterialTheme.typography.headlineMedium, fontFamily = FontFamily.Monospace,
                                modifier = Modifier.blur(2.dp),
                            )
                        }
                        Text(
                            if (showCode) "Compártelo solo con quien quieras que te agregue" else "Toca para mostrarlo",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    if (showCode) {
                        IconButton(onClick = { clipboard.setText(AnnotatedString(p.shareCode)); vm.toast("Código copiado") }) {
                            Icon(Icons.Default.ContentCopy, "Copiar")
                        }
                        FilledIconButton(onClick = { Actions.shareCode(ctx, p.shareCode, p.displayName) }) {
                            Icon(Icons.Default.Share, "Compartir")
                        }
                    }
                }
            }

            // Lo esencial: tres cajas
            Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DataBox(Icons.Default.Phone, "Teléfono", p.phone, Modifier.weight(1f))
                DataBox(Icons.Default.Email, "Email", p.email, Modifier.weight(1f))
                DataBox(Icons.Default.Cake, "Cumpleaños", Birthdays.pretty(p.birthday), Modifier.weight(1f))
            }

            // Resto de datos y privacidad, a un toque
            NavCard(Icons.Default.Badge, "Mis datos", "Casa, trabajo, pareja, mascotas, gustos…", onMyData)
            NavCard(Icons.Default.Visibility, "Quién ve cada dato", "Qué ve cada contacto y vista previa de tu tarjeta") { whoSees = true }

            // Mi día
            val todayCount = p.recentMedia.count { it.day == com.circulo.app.util.Days.today() }
            Card(onClick = onWeekly, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("🍿", style = MaterialTheme.typography.headlineMedium)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            if (todayCount > 0) "Hoy has compartido $todayCount" else "¿Qué has visto o jugado hoy?",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text("Series, pelis, juegos, libros…", style = MaterialTheme.typography.bodySmall)
                    }
                    Icon(Icons.Default.ChevronRight, null)
                }
            }

            OutlinedButton(onClick = vm::signOut, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.AutoMirrored.Filled.Logout, null); Spacer(Modifier.width(8.dp)); Text("Cerrar sesión")
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    if (whoSees) ModalBottomSheet(onDismissRequest = { whoSees = false }) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
            Text(
                "Quién ve cada dato", style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp),
            )
            WhoSeesList(vm)
            TextButton(
                onClick = { whoSees = false; picking = true },
                enabled = contacts.isNotEmpty(),
                modifier = Modifier.padding(horizontal = 16.dp),
            ) { Text("👁 Ver mi tarjeta como…") }
        }
    }
    if (picking) PreviewPickerDialog(vm, onPick = { picking = false; onPreviewAs(it) }, onDismiss = { picking = false })
}

@Composable
private fun DataBox(icon: ImageVector, label: String, value: String, modifier: Modifier) {
    OutlinedCard(modifier.fillMaxHeight().heightIn(min = 104.dp)) {
        Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                value.ifBlank { "—" }, style = MaterialTheme.typography.bodyMedium,
                maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun NavCard(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    ElevatedCard(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.Default.ChevronRight, null)
        }
    }
}

/** Todos mis datos, con el lápiz para editarlos. */
@Composable
fun MyDataScreen(vm: AppViewModel, onBack: () -> Unit, onEdit: () -> Unit) {
    val me by vm.myProfile.collectAsStateWithLifecycle()
    val p = me ?: return
    Scaffold(topBar = {
        BackTopBar("Mis datos", onBack) {
            IconButton(onClick = onEdit) { Icon(Icons.Default.Edit, "Editar") }
        }
    }) { pad ->
        Column(Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(16.dp)) {
            ProfileDetails(p, isMe = true)
            Spacer(Modifier.height(24.dp))
        }
    }
}
