package com.circulo.app.ui.auth

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.circulo.app.ui.AppViewModel
import com.circulo.app.ui.components.ComingSoonDialog
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import kotlinx.coroutines.launch

@Composable
fun AuthScreen(vm: AppViewModel) {
    var register by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    var show by remember { mutableStateOf(false) }
    val busy by vm.busy.collectAsStateWithLifecycle()
    val valid = email.contains("@") && pass.length >= 6
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var soon by remember { mutableStateOf<String?>(null) }

    /** Credential Manager → idToken de Google → Firebase Auth. */
    fun google() = scope.launch {
        // El id de cliente web lo genera el plugin de Google Services a partir de google-services.json
        val resId = ctx.resources.getIdentifier("default_web_client_id", "string", ctx.packageName)
        if (resId == 0) {
            vm.toast("Falta activar Google en Firebase y actualizar google-services.json")
            return@launch
        }
        runCatching {
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(GetSignInWithGoogleOption.Builder(ctx.getString(resId)).build())
                .build()
            val cred = CredentialManager.create(ctx).getCredential(ctx, request).credential
            if (cred is CustomCredential && cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                vm.signInWithGoogle(GoogleIdTokenCredential.createFrom(cred.data).idToken)
            } else vm.toast("No se pudo iniciar sesión con Google")
        }.onFailure { if (it !is GetCredentialCancellationException) vm.toast("No se pudo iniciar sesión con Google") }
    }

    Column(
        Modifier.fillMaxSize().systemBarsPadding().imePadding().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text("◯◯◯", fontSize = 40.sp, color = MaterialTheme.colorScheme.primary)
        Text("Círculo", style = MaterialTheme.typography.displaySmall)
        Text(
            "Los datos de tu gente, siempre al día. Sin tener que volver a preguntar.",
            textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 12.dp),
        )
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(
            email, { email = it }, label = { Text("Correo electrónico") }, singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            pass, { pass = it }, label = { Text("Contraseña (mín. 6)") }, singleLine = true,
            visualTransformation = if (show) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            trailingIcon = {
                IconButton(onClick = { show = !show }) {
                    Icon(if (show) Icons.Default.VisibilityOff else Icons.Default.Visibility, "Mostrar")
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = { if (register) vm.signUp(email, pass) else vm.signIn(email, pass) },
            enabled = valid && !busy, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
        ) {
            if (busy) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
            else Text(if (register) "Crear cuenta" else "Entrar")
        }
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            HorizontalDivider(Modifier.weight(1f))
            Text("  o continúa con  ", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            HorizontalDivider(Modifier.weight(1f))
        }
        Spacer(Modifier.height(12.dp))
        OutlinedButton(onClick = { google() }, enabled = !busy, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
            Text("G", fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(10.dp)); Text("Continuar con Google")
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { soon = "Apple" }, modifier = Modifier.weight(1f)) { Text("🍎 Apple") }
            OutlinedButton(onClick = { soon = "Microsoft" }, modifier = Modifier.weight(1f)) { Text("⊞ Microsoft") }
        }
        Spacer(Modifier.height(8.dp))
        TextButton(onClick = { register = !register }) {
            Text(if (register) "Ya tengo cuenta" else "¿Nuevo? Crea tu cuenta")
        }
        if (!register) TextButton(onClick = { vm.resetPassword(email) }, enabled = email.contains("@")) {
            Text("He olvidado la contraseña")
        }
    }
    soon?.let { provider ->
        ComingSoonDialog(
            "🔐", "Iniciar sesión con $provider",
            "Podrás entrar con tu cuenta de $provider sin crear otra contraseña.",
            listOf("Misma cuenta en Android, iOS y web", "Se vincula con tu cuenta actual si usas el mismo correo"),
            onDismiss = { soon = null },
        )
    }
}
