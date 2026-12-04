package com.circulo.ui.profile

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.circulo.domain.Category
import com.circulo.domain.Relationship
import com.circulo.domain.UserProfile
import com.circulo.ui.components.Avatar
import com.circulo.ui.components.InfoRow
import com.circulo.ui.components.InkIcon
import com.circulo.ui.components.InkSection
import com.circulo.ui.util.Birthdays
import com.circulo.ui.util.Dates
import com.circulo.ui.util.mapsUri
import com.circulo.ui.util.phoneUri

/** Foto, nombre, nombre real si tiene apodo y su estado entre comillas. */
@Composable
fun ProfileHeader(profile: UserProfile, modifier: Modifier = Modifier, photoSize: Dp = 112.dp) {
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Avatar(profile.photo, profile.fullName.ifBlank { profile.displayName }, photoSize)
        Spacer(Modifier.height(12.dp))
        Text(profile.displayName, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
        if (profile.alias.isNotBlank() && profile.fullName.isNotBlank()) {
            Text(profile.fullName, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (profile.status.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(
                "«${profile.status}»",
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large)
                    .padding(horizontal = 14.dp, vertical = 6.dp),
            )
        }
    }
}

/** Categorías de las que esta persona comparte algún dato. */
fun UserProfile.sharedCategories(): List<Category> = Category.entries.filter { category ->
    when (category) {
        Category.CONTACT -> listOf(phone, email, socials).any { it.isNotBlank() }
        Category.BIRTHDAY -> birthday.isNotBlank()
        Category.HOME -> homeAddress.isNotBlank()
        Category.WORK -> listOf(job, workSchedule, workAddress).any { it.isNotBlank() }
        Category.PARTNER -> relationship != Relationship.UNDISCLOSED || partnerName.isNotBlank()
        Category.PETS -> pets.isNotEmpty()
        Category.TASTES -> hobbies.isNotEmpty() || foodNotes.isNotBlank() || giftIdeas.isNotBlank() || dailyMedia.isNotEmpty()
    }
}

/** Todos los bloques con datos. Teléfono, correo y direcciones se pueden tocar. */
@Composable
fun ProfileDetails(profile: UserProfile, modifier: Modifier = Modifier) {
    val uriHandler = LocalUriHandler.current
    val today = Dates.today()
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (listOf(profile.phone, profile.email, profile.socials).any { it.isNotBlank() }) {
            InkSection(Category.CONTACT.label) {
                InfoRow("Teléfono", profile.phone, icon = InkIcon.PHONE) { uriHandler.openUri(phoneUri(profile.phone)) }
                InfoRow("Correo", profile.email, icon = InkIcon.MAIL) { uriHandler.openUri("mailto:${profile.email}") }
                InfoRow("Redes", profile.socials, icon = InkIcon.SHARE)
            }
        }
        Dates.parse(profile.birthday)?.let { birthday ->
            InkSection(Category.BIRTHDAY.label) {
                val days = Birthdays.daysUntil(birthday, today)
                InfoRow(
                    label = "${Birthdays.countdown(days)} · cumple ${Birthdays.nextAge(birthday, today)}",
                    value = Dates.pretty(birthday),
                    icon = InkIcon.CAKE,
                )
            }
        }
        if (profile.homeAddress.isNotBlank()) {
            InkSection(Category.HOME.label) {
                InfoRow("Dirección · abrir en mapas", profile.homeAddress, icon = InkIcon.PIN) {
                    uriHandler.openUri(mapsUri(profile.homeAddress))
                }
            }
        }
        if (listOf(profile.job, profile.workSchedule, profile.workAddress).any { it.isNotBlank() }) {
            InkSection(Category.WORK.label) {
                InfoRow("Profesión", profile.job)
                InfoRow("Horario", profile.workSchedule)
                InfoRow("Dirección · abrir en mapas", profile.workAddress, icon = InkIcon.PIN) {
                    uriHandler.openUri(mapsUri(profile.workAddress))
                }
            }
        }
        if (profile.relationship != Relationship.UNDISCLOSED || profile.partnerName.isNotBlank()) {
            InkSection(Category.PARTNER.label) {
                InfoRow(profile.relationship.label, profile.partnerName.ifBlank { profile.relationship.label })
            }
        }
        if (profile.pets.any { it.name.isNotBlank() }) {
            InkSection(Category.PETS.label) {
                profile.pets.filter { it.name.isNotBlank() }.forEach { InfoRow(it.species.ifBlank { "Mascota" }, it.name) }
            }
        }
        val recent = profile.recentMedia(today)
        if (profile.hobbies.isNotEmpty() || profile.foodNotes.isNotBlank() || profile.giftIdeas.isNotBlank() || recent.isNotEmpty()) {
            InkSection(Category.TASTES.label) {
                InfoRow("Aficiones", profile.hobbies.joinToString(" · "))
                InfoRow("Alergias y dieta", profile.foodNotes)
                InfoRow("Ideas de regalo", profile.giftIdeas)
                recent.sortedByDescending { it.day }.forEach { item ->
                    val day = item.date?.let { Dates.dayLabel(it, today) }.orEmpty()
                    InfoRow(
                        label = "${item.type.label} · $day",
                        value = item.title + if (item.rating > 0) "  " + "★".repeat(item.rating) else "",
                    )
                }
            }
        }
    }
}
