package com.circulo.ui.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.circulo.domain.Category
import com.circulo.domain.Pet
import com.circulo.domain.Relationship
import com.circulo.domain.UserProfile
import com.circulo.ui.AppViewModel
import com.circulo.ui.components.Avatar
import com.circulo.ui.components.CheckRow
import com.circulo.ui.components.ComingSoonDialog
import com.circulo.ui.components.Eyebrow
import com.circulo.ui.components.InkButton
import com.circulo.ui.components.InkButtonStyle
import com.circulo.ui.components.InkIcon
import com.circulo.ui.components.InkIconButton
import com.circulo.ui.components.InkTextField
import com.circulo.ui.components.Rule
import com.circulo.ui.components.ScreenHeader
import com.circulo.ui.components.rememberPhotoPicker
import com.circulo.ui.util.Dates

/**
 * Editar mis datos, agrupados por las mismas categorías con las que se comparten. En el alta
 * ([isOnboarding]) solo el nombre es obligatorio.
 */
@Composable
fun EditProfileScreen(viewModel: AppViewModel, isOnboarding: Boolean, onDone: () -> Unit, onBack: (() -> Unit)?) {
    val me by viewModel.myProfile.collectAsState()
    val busy by viewModel.busy.collectAsState()
    var draft by remember(me?.uid) { mutableStateOf(me ?: UserProfile()) }
    var photoSoon by remember { mutableStateOf(false) }
    val photoPicker = rememberPhotoPicker { photo -> draft = draft.copy(photo = photo) }
    val birthdayValid = draft.birthday.isBlank() || Dates.parse(draft.birthday) != null

    Column(Modifier.fillMaxSize()) {
        ScreenHeader(
            eyebrow = if (isOnboarding) "Bienvenida" else "Mis datos",
            title = if (isOnboarding) "Crea tu tarjeta" else "Editar mi tarjeta",
            onBack = onBack,
        )
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Avatar(draft.photo, draft.fullName.ifBlank { "?" }, 72.dp)
                Spacer(Modifier.width(16.dp))
                InkButton(
                    "Cambiar foto",
                    onClick = { if (photoPicker.isAvailable) photoPicker.launch() else photoSoon = true },
                    style = InkButtonStyle.OUTLINED,
                )
                if (draft.photo.isNotBlank()) {
                    InkButton("Quitar", onClick = { draft = draft.copy(photo = "") }, style = InkButtonStyle.TEXT)
                }
            }
            Eyebrow("Básico · lo ven todos tus contactos")
            InkTextField(draft.firstName, { draft = draft.copy(firstName = it) }, "Nombre")
            InkTextField(draft.lastName, { draft = draft.copy(lastName = it) }, "Apellidos")
            InkTextField(draft.alias, { draft = draft.copy(alias = it) }, "Apodo")
            StatusPicker(draft.status) { draft = draft.copy(status = it) }

            SectionTitle(Category.CONTACT)
            InkTextField(draft.phone, { draft = draft.copy(phone = it) }, "Teléfono", keyboardType = KeyboardType.Phone)
            InkTextField(draft.email, { draft = draft.copy(email = it.trim()) }, "Correo", keyboardType = KeyboardType.Email)
            InkTextField(draft.socials, { draft = draft.copy(socials = it) }, "Redes sociales")

            SectionTitle(Category.BIRTHDAY)
            InkTextField(draft.birthday, {
                draft = draft.copy(birthday = it.trim())
            }, "Fecha (aaaa-mm-dd)", keyboardType = KeyboardType.Number)
            if (!birthdayValid) {
                Text(
                    "Escribe la fecha como 2004-03-14.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }

            SectionTitle(Category.HOME)
            InkTextField(draft.homeAddress, { draft = draft.copy(homeAddress = it) }, "Dirección de casa", singleLine = false)

            SectionTitle(Category.WORK)
            InkTextField(draft.job, { draft = draft.copy(job = it) }, "Profesión")
            InkTextField(draft.workSchedule, { draft = draft.copy(workSchedule = it) }, "Horario")
            InkTextField(draft.workAddress, { draft = draft.copy(workAddress = it) }, "Dirección del trabajo", singleLine = false)

            SectionTitle(Category.PARTNER)
            Column {
                Relationship.entries.forEach { relationship ->
                    CheckRow(relationship.label, draft.relationship == relationship, onToggle = {
                        draft = draft.copy(relationship = relationship)
                    })
                }
            }
            if (draft.relationship in setOf(Relationship.PARTNERED, Relationship.MARRIED)) {
                InkTextField(draft.partnerName, { draft = draft.copy(partnerName = it) }, "Nombre de tu pareja")
            }

            SectionTitle(Category.PETS)
            draft.pets.forEachIndexed { index, pet ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    InkTextField(pet.name, { value ->
                        draft = draft.copy(pets = draft.pets.replaced(index, pet.copy(name = value)))
                    }, "Nombre", modifier = Modifier.weight(1f))
                    Spacer(Modifier.width(8.dp))
                    InkTextField(pet.species, { value ->
                        draft = draft.copy(pets = draft.pets.replaced(index, pet.copy(species = value)))
                    }, "Especie", modifier = Modifier.weight(1f))
                    InkIconButton(InkIcon.CLOSE, "Quitar mascota") {
                        draft =
                            draft.copy(pets = draft.pets.filterIndexed { i, _ -> i != index })
                    }
                }
            }
            InkButton("Añadir mascota", onClick = {
                draft = draft.copy(pets = draft.pets + Pet())
            }, style = InkButtonStyle.TEXT, icon = InkIcon.PLUS)

            SectionTitle(Category.TASTES)
            InkTextField(
                draft.hobbies.joinToString(", "),
                { value -> draft = draft.copy(hobbies = value.split(",").map(String::trim).filter(String::isNotEmpty)) },
                "Aficiones, separadas por comas",
            )
            InkTextField(draft.foodNotes, { draft = draft.copy(foodNotes = it) }, "Alergias y dieta", singleLine = false)
            InkTextField(draft.giftIdeas, { draft = draft.copy(giftIdeas = it) }, "Ideas de regalo", singleLine = false)

            Spacer(Modifier.height(8.dp))
            InkButton(
                text = if (isOnboarding) "Empezar" else "Guardar",
                enabled = draft.firstName.isNotBlank() && birthdayValid && !busy,
                onClick = {
                    viewModel.saveProfile(
                        draft.copy(
                            firstName = draft.firstName.trim(),
                            lastName = draft.lastName.trim(),
                            alias = draft.alias.trim(),
                            pets = draft.pets.filter { it.name.isNotBlank() },
                        ),
                        onDone,
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(24.dp))
        }
    }

    if (photoSoon) {
        ComingSoonDialog(
            title = "Tu foto",
            description = "Elige una foto de la galería o hazte una con la cámara. Se recorta y se comprime para que ocupe poco.",
            onDismiss = { photoSoon = false },
        )
    }
}

@Composable
private fun SectionTitle(category: Category) {
    Spacer(Modifier.height(4.dp))
    Rule()
    Eyebrow(category.label, Modifier.padding(top = 4.dp))
}

private fun <T> List<T>.replaced(index: Int, value: T): List<T> = mapIndexed { i, item -> if (i == index) value else item }
