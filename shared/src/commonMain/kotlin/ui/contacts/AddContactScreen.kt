package com.circulo.ui.contacts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.circulo.ui.AppViewModel
import com.circulo.ui.components.Avatar
import com.circulo.ui.components.InkButton
import com.circulo.ui.components.InkButtonStyle
import com.circulo.ui.components.InkIcon
import com.circulo.ui.components.InkSection
import com.circulo.ui.components.InkTextField
import com.circulo.ui.components.ScreenHeader
import com.circulo.ui.components.rememberCopyText
import com.circulo.ui.components.rememberShareText

private const val SHARE_CODE_LENGTH = 6

/** Agregar a alguien con su código, enseñar el mío y responder a las solicitudes. */
@Composable
fun AddContactScreen(viewModel: AppViewModel, onBack: () -> Unit) {
    val me by viewModel.myProfile.collectAsState()
    val requests by viewModel.requests.collectAsState()
    val copyText = rememberCopyText()
    val shareText = rememberShareText()
    var code by rememberSaveable { mutableStateOf("") }

    Column(Modifier.fillMaxSize()) {
        ScreenHeader(eyebrow = "Contactos", title = "Agregar a alguien", onBack = onBack)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            if (requests.isNotEmpty()) {
                InkSection("Solicitudes") {
                    requests.forEach { request ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Avatar("", request.fromName, 40.dp)
                            Spacer(Modifier.width(12.dp))
                            Text(
                                request.fromName.ifBlank {
                                    "Alguien"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.weight(1f),
                            )
                            InkButton("Rechazar", onClick = { viewModel.reject(request) }, style = InkButtonStyle.TEXT)
                            InkButton("Aceptar", onClick = { viewModel.accept(request) })
                        }
                    }
                }
            }
            InkSection("Tu código") {
                Text(
                    me?.shareCode.orEmpty().toList().joinToString(" "),
                    style = MaterialTheme.typography.displayLarge,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    "Quien lo tenga puede pedirte que seáis contactos. Tú decides si aceptas.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                InkButton(
                    text = "Enviar mi código",
                    icon = InkIcon.SHARE,
                    onClick = { shareText("Agrégame en Círculo con mi código: ${me?.shareCode.orEmpty()}") },
                    modifier = Modifier.fillMaxWidth(),
                )
                InkButton(
                    text = "Copiar mi código",
                    style = InkButtonStyle.OUTLINED,
                    onClick = {
                        copyText(me?.shareCode.orEmpty())
                        viewModel.toast("Código copiado")
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            InkSection("Su código") {
                InkTextField(
                    value = code,
                    onValueChange = { value -> code = value.uppercase().filter { it.isLetterOrDigit() }.take(SHARE_CODE_LENGTH) },
                    label = "Código de $SHARE_CODE_LENGTH letras",
                    leading = InkIcon.PERSON_ADD,
                )
                InkButton(
                    text = "Enviar solicitud",
                    enabled = code.length == SHARE_CODE_LENGTH,
                    onClick = {
                        viewModel.sendRequest(code)
                        code = ""
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
