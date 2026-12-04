package com.circulo.app.ui.contacts

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.circulo.app.ui.AppViewModel
import com.circulo.app.ui.components.Avatar
import com.circulo.app.ui.components.BackTopBar
import com.circulo.app.ui.components.SectionCard
import com.circulo.app.util.Actions

@Composable
fun AddContactScreen(vm: AppViewModel, onBack: () -> Unit) {
    val requests by vm.requests.collectAsStateWithLifecycle()
    val me by vm.myProfile.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    var code by remember { mutableStateOf("") }
    val ctx = LocalContext.current

    Scaffold(topBar = { BackTopBar("Agregar contacto", onBack) }) { pad ->
        Column(
            Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (requests.isNotEmpty()) SectionCard("Solicitudes recibidas") {
                requests.forEach { r ->
                    ListItem(
                        leadingContent = { Avatar("", r.fromName, 40.dp) },
                        headlineContent = { Text(r.fromName.ifBlank { "Alguien" }) },
                        supportingContent = { Text("Quiere compartir sus datos contigo") },
                        trailingContent = {
                            Row {
                                TextButton(onClick = { vm.reject(r) }) { Text("Ignorar") }
                                Button(onClick = { vm.accept(r) }) { Text("Aceptar") }
                            }
                        },
                    )
                }
            }

            SectionCard("Con su código") {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Pídele su código de 6 letras (lo tiene en la pestaña «Yo»).")
                    OutlinedTextField(
                        code, { code = it.uppercase().filter(Char::isLetterOrDigit).take(6) },
                        label = { Text("Código") }, singleLine = true,
                        textStyle = MaterialTheme.typography.headlineSmall.copy(fontFamily = FontFamily.Monospace),
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Button(
                        onClick = { vm.sendRequest(code); code = "" },
                        enabled = code.length == 6 && !busy, modifier = Modifier.fillMaxWidth(),
                    ) { Text("Enviar solicitud") }
                }
            }

            me?.let { p ->
                SectionCard("O comparte el tuyo") {
                    Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(p.shareCode, style = MaterialTheme.typography.headlineMedium, fontFamily = FontFamily.Monospace,
                            modifier = Modifier.weight(1f))
                        FilledTonalButton(onClick = { Actions.shareCode(ctx, p.shareCode, p.displayName) }) {
                            Icon(Icons.Default.Share, null); Spacer(Modifier.width(8.dp)); Text("Compartir")
                        }
                    }
                }
            }
        }
    }
}
