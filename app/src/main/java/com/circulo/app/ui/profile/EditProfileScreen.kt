package com.circulo.app.ui.profile

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.circulo.app.data.Pet
import com.circulo.app.data.Relationship
import com.circulo.app.data.UserProfile
import com.circulo.app.ui.AppViewModel
import com.circulo.app.ui.components.StatusPicker
import com.circulo.app.ui.components.Avatar
import com.circulo.app.ui.components.BackTopBar
import com.circulo.app.ui.components.SectionCard
import com.circulo.app.util.Birthdays
import com.circulo.app.util.Images
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EditProfileScreen(vm: AppViewModel, onboarding: Boolean, onDone: () -> Unit, onBack: () -> Unit) {
    val loaded by vm.myProfile.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    val ctx = LocalContext.current

    var p by remember { mutableStateOf(UserProfile()) }
    var initialized by remember { mutableStateOf(false) }
    LaunchedEffect(loaded) {
        if (!initialized && loaded != null) { p = loaded!!; initialized = true }
    }
    var hobbiesText by remember(initialized) { mutableStateOf(p.hobbies.joinToString(", ")) }
    var showDate by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) Images.uriToBase64(ctx, uri)?.let { p = p.copy(photo = it) }
    }

    fun save() {
        val final = p.copy(hobbies = hobbiesText.split(",").map { it.trim() }.filter { it.isNotBlank() })
        vm.saveProfile(final, onDone)
    }

    Scaffold(
        topBar = {
            if (onboarding) CenterAlignedTopAppBar(title = { Text("Crea tu tarjeta") })
            else BackTopBar("Editar perfil", onBack)
        },
        bottomBar = {
            Surface(tonalElevation = 3.dp) {
                Button(
                    onClick = ::save,
                    enabled = !busy && p.firstName.isNotBlank() && p.phone.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp).heightIn(min = 52.dp),
                ) { Text(if (onboarding) "Empezar" else "Guardar cambios") }
            }
        },
    ) { pad ->
        Column(
            Modifier.padding(pad).imePadding().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (onboarding) Text(
                "Tus contactos verán estos datos y se actualizarán solos cada vez que los cambies. " +
                    "Solo nombre y teléfono son obligatorios.",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            // Foto
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Box(Modifier.clickable { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                    Avatar(p.photo, p.fullName.ifBlank { "?" }, 112.dp)
                    SmallFloatingActionButton(
                        onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.align(Alignment.BottomEnd),
                    ) { Icon(Icons.Default.PhotoCamera, "Cambiar foto") }
                }
            }

            SectionCard("Sobre ti") {
                Fields {
                    Field("Nombre *", p.firstName, { p = p.copy(firstName = it) }, Icons.Default.Person, cap = true)
                    Field("Apellidos", p.lastName, { p = p.copy(lastName = it) }, null, cap = true)
                    Field("¿Cómo te gusta que te llamen?", p.alias, { p = p.copy(alias = it) }, Icons.Default.Face, cap = true)
                    StatusPicker(p.status) { p = p.copy(status = it) }
                    OutlinedTextField(
                        value = Birthdays.pretty(p.birthday).let { if (it.isBlank()) "" else "$it de ${p.birthday.take(4)}" },
                        onValueChange = {}, readOnly = true, label = { Text("Cumpleaños") },
                        leadingIcon = { Icon(Icons.Default.Cake, null) },
                        trailingIcon = { IconButton(onClick = { showDate = true }) { Icon(Icons.Default.CalendarMonth, "Elegir") } },
                        modifier = Modifier.fillMaxWidth().clickable { showDate = true },
                    )
                }
            }

            SectionCard("Contacto") {
                Fields {
                    Field("Teléfono *", p.phone, { p = p.copy(phone = it) }, Icons.Default.Phone, type = KeyboardType.Phone)
                    Field("Email", p.email, { p = p.copy(email = it) }, Icons.Default.Email, type = KeyboardType.Email)
                    Field("Redes (@instagram, etc.)", p.socials, { p = p.copy(socials = it) }, Icons.Default.AlternateEmail)
                    Field("Dirección de casa", p.homeAddress, { p = p.copy(homeAddress = it) }, Icons.Default.Home, cap = true)
                }
            }

            SectionCard("Pareja") {
                Fields {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Relationship.entries.forEach { r ->
                            FilterChip(
                                selected = p.relationshipEnum == r,
                                onClick = { p = p.copy(relationship = r.name) },
                                label = { Text(r.label) },
                            )
                        }
                    }
                    if (p.relationshipEnum == Relationship.PAREJA || p.relationshipEnum == Relationship.CASADO) {
                        Field("Nombre de tu pareja (opcional)", p.partnerName, { p = p.copy(partnerName = it) }, Icons.Default.Favorite, cap = true)
                    }
                }
            }

            SectionCard("Trabajo") {
                Fields {
                    Field("Profesión / trabajo", p.job, { p = p.copy(job = it) }, Icons.Default.Work, cap = true)
                    Field("Horario (opcional)", p.workSchedule, { p = p.copy(workSchedule = it) }, Icons.Default.Schedule)
                    Field("Dirección del trabajo (opcional)", p.workAddress, { p = p.copy(workAddress = it) }, Icons.Default.Business, cap = true)
                }
            }

            SectionCard("Mascotas") {
                Fields {
                    p.pets.forEachIndexed { i, pet ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                pet.name, { v -> p = p.copy(pets = p.pets.toMutableList().also { it[i] = pet.copy(name = v) }) },
                                label = { Text("Nombre") }, singleLine = true, modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                pet.species, { v -> p = p.copy(pets = p.pets.toMutableList().also { it[i] = pet.copy(species = v) }) },
                                label = { Text("Especie") }, singleLine = true, modifier = Modifier.weight(1f),
                            )
                            IconButton(onClick = { p = p.copy(pets = p.pets.toMutableList().also { it.removeAt(i) }) }) {
                                Icon(Icons.Default.Close, "Quitar")
                            }
                        }
                    }
                    TextButton(onClick = { p = p.copy(pets = p.pets + Pet()) }) {
                        Icon(Icons.Default.Pets, null); Spacer(Modifier.width(8.dp)); Text("Añadir mascota")
                    }
                }
            }

            SectionCard("Gustos y detalles") {
                Fields {
                    Field("Hobbies (separados por comas)", hobbiesText, { hobbiesText = it }, Icons.Default.Interests)
                    Field("Alergias / dieta", p.foodNotes, { p = p.copy(foodNotes = it) }, Icons.Default.Restaurant)
                    Field("Ideas de regalo / lista de deseos", p.giftIdeas, { p = p.copy(giftIdeas = it) }, Icons.Default.CardGiftcard, single = false)
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showDate) {
        val initial = Birthdays.parse(p.birthday) ?: LocalDate.of(1995, 1, 1)
        val state = rememberDatePickerState(
            initialSelectedDateMillis = initial.atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli(),
            yearRange = 1920..LocalDate.now().year,
        )
        DatePickerDialog(
            onDismissRequest = { showDate = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let {
                        p = p.copy(birthday = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate().toString())
                    }
                    showDate = false
                }) { Text("Aceptar") }
            },
            dismissButton = { TextButton(onClick = { showDate = false }) { Text("Cancelar") } },
        ) { DatePicker(state) }
    }
}

@Composable
private fun Fields(content: @Composable ColumnScope.() -> Unit) =
    Column(Modifier.padding(horizontal = 16.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp), content = content)

@Composable
private fun Field(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    icon: androidx.compose.ui.graphics.vector.ImageVector?,
    type: KeyboardType = KeyboardType.Text,
    cap: Boolean = false,
    single: Boolean = true,
) = OutlinedTextField(
    value, onChange, label = { Text(label) }, singleLine = single,
    leadingIcon = icon?.let { { Icon(it, null) } },
    keyboardOptions = KeyboardOptions(
        keyboardType = type,
        capitalization = if (cap) KeyboardCapitalization.Words else KeyboardCapitalization.Sentences,
    ),
    modifier = Modifier.fillMaxWidth(),
)
