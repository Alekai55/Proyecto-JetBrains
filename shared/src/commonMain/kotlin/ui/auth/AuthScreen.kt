package com.circulo.ui.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.circulo.ui.AppViewModel
import com.circulo.ui.components.ComingSoonDialog
import com.circulo.ui.components.Eyebrow
import com.circulo.ui.components.InkButton
import com.circulo.ui.components.InkButtonStyle
import com.circulo.ui.components.InkChoice
import com.circulo.ui.components.InkIcon
import com.circulo.ui.components.InkPasswordField
import com.circulo.ui.components.InkTextField
import com.circulo.ui.components.Orbit
import com.circulo.ui.components.OrbitRing
import com.circulo.ui.components.Rule
import com.circulo.ui.theme.CirculoPalette

private const val MIN_PASSWORD_LENGTH = 8
private const val DEMO_EMAIL = "demo@circulo.app"
private const val DEMO_PASSWORD = "demo"

/** Acceso con correo. Google, Apple y Microsoft se muestran como "Próximamente". */
@Composable
fun AuthScreen(viewModel: AppViewModel) {
    val busy by viewModel.busy.collectAsState()
    var register by rememberSaveable { mutableStateOf(false) }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var soon by rememberSaveable { mutableStateOf<String?>(null) }
    val validEmail = "@" in email && "." in email.substringAfter("@")
    val validPassword = if (register) password.length >= MIN_PASSWORD_LENGTH else password.isNotBlank()

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Orbit(
            rings = listOf(
                OrbitRing(members = 2, color = CirculoPalette.Coral),
                OrbitRing(members = 4, color = MaterialTheme.colorScheme.primary),
                OrbitRing(members = 6, color = MaterialTheme.colorScheme.onSurfaceVariant, isPrivate = true),
            ),
            modifier = Modifier.fillMaxWidth(0.45f).aspectRatio(1f).align(Alignment.CenterHorizontally),
        )
        Eyebrow("Círculo")
        Text("Tu gente, siempre al día", style = MaterialTheme.typography.displayLarge)
        Text(
            "Una agenda donde cada persona mantiene su tarjeta y decide qué ve cada uno de sus círculos.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(8.dp))
        if (viewModel.isDemo) {
            InkButton(
                text = "Entrar en la demo",
                icon = InkIcon.STAR,
                enabled = !busy,
                color = MaterialTheme.colorScheme.secondary,
                onClick = { viewModel.signIn(DEMO_EMAIL, DEMO_PASSWORD) },
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                "Versión de demostración, con contactos y círculos de ejemplo. También puedes escribir cualquier correo y contraseña.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        InkChoice(
            options = listOf("Entrar" to false, "Crear cuenta" to true),
            selected = register,
            onSelect = { register = it },
        )
        InkTextField(email, { email = it.trim() }, "Correo", keyboardType = KeyboardType.Email, leading = InkIcon.MAIL)
        InkPasswordField(onValueChange = { password = it }, label = "Contraseña")
        if (register) {
            Text(
                "Al menos $MIN_PASSWORD_LENGTH caracteres.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        InkButton(
            text = if (register) "Crear mi cuenta" else "Entrar",
            enabled = validEmail && validPassword && !busy,
            onClick = { if (register) viewModel.signUp(email, password) else viewModel.signIn(email, password) },
            modifier = Modifier.fillMaxWidth(),
        )
        if (!register) {
            InkButton(
                text = "He olvidado la contraseña",
                style = InkButtonStyle.TEXT,
                enabled = validEmail,
                onClick = { viewModel.resetPassword(email) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Rule(Modifier.weight(1f))
            Text("  o  ", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Rule(Modifier.weight(1f))
        }
        listOf("Google", "Apple", "Microsoft").forEach { provider ->
            InkButton(
                text = "Continuar con $provider",
                style = InkButtonStyle.OUTLINED,
                onClick = { soon = provider },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    soon?.let { provider ->
        ComingSoonDialog(
            title = "Entrar con $provider",
            description = "Podrás usar tu cuenta de $provider sin crear otra contraseña.",
            onDismiss = { soon = null },
        )
    }
}
