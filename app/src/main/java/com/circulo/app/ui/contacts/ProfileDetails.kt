package com.circulo.app.ui.contacts

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.circulo.app.data.Relationship
import com.circulo.app.data.UserProfile
import com.circulo.app.ui.components.Avatar
import com.circulo.app.ui.components.InfoRow
import com.circulo.app.ui.components.SectionCard
import com.circulo.app.util.Actions
import com.circulo.app.util.Birthdays
import com.circulo.app.util.Weeks
import java.text.DateFormat
import java.util.Date

@Composable
fun ProfileHeader(p: UserProfile) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Avatar(p.photo, p.fullName, 120.dp)
        Spacer(Modifier.height(12.dp))
        Text(p.displayName, style = MaterialTheme.typography.headlineMedium)
        if (p.alias.isNotBlank() && p.fullName.isNotBlank()) {
            Text(p.fullName, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (p.status.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            AssistChip(onClick = {}, label = { Text(p.status, textAlign = TextAlign.Center) })
        }
    }
}

/** Botones grandes de acción rápida bajo la cabecera. */
@Composable
fun QuickActions(p: UserProfile) {
    val ctx = LocalContext.current
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
        if (p.phone.isNotBlank()) {
            QuickAction(Icons.Default.Call, "Llamar") { Actions.call(ctx, p.phone) }
            QuickAction(Icons.Default.Sms, "Mensaje") { Actions.sms(ctx, p.phone) }
            QuickAction(Icons.AutoMirrored.Filled.Chat, "WhatsApp") { Actions.whatsapp(ctx, p.phone) }
        }
        if (p.homeAddress.isNotBlank()) QuickAction(Icons.Default.Directions, "Ir a casa") { Actions.maps(ctx, p.homeAddress) }
    }
}

@Composable
private fun QuickAction(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        FilledTonalIconButton(onClick = onClick, modifier = Modifier.size(56.dp)) { Icon(icon, label) }
        Text(label, style = MaterialTheme.typography.labelMedium)
    }
}

/** Todas las secciones de datos. Las direcciones, teléfono y cumpleaños son accionables. */
@Composable
fun ProfileDetails(p: UserProfile, isMe: Boolean = false) {
    val ctx = LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionCard("Contacto") {
            InfoRow(Icons.Default.Phone, "Teléfono · toca para llamar", p.phone, onClick = { Actions.call(ctx, p.phone) })
            InfoRow(Icons.Default.Email, "Email", p.email, onClick = { Actions.email(ctx, p.email) })
            InfoRow(Icons.Default.AlternateEmail, "Redes", p.socials)
            InfoRow(Icons.Default.Home, "Casa · abrir en Maps", p.homeAddress, onClick = { Actions.maps(ctx, p.homeAddress) })
        }

        if (p.birthday.isNotBlank()) SectionCard("Cumpleaños") {
            val age = Birthdays.age(p.birthday)
            InfoRow(
                Icons.Default.Cake,
                Birthdays.countdown(p.birthday) + (age?.let { " · cumple ${it + 1}" } ?: ""),
                Birthdays.pretty(p.birthday),
                trailing = if (isMe) null else {
                    {
                        FilledTonalButton(onClick = { Actions.addBirthdayToCalendar(ctx, p.displayName, p.birthday) }) {
                            Icon(Icons.Default.EventAvailable, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp)); Text("Calendario")
                        }
                    }
                },
            )
        }

        val rel = p.relationshipEnum
        if (rel != Relationship.NO_DICE || p.partnerName.isNotBlank()) SectionCard("Pareja") {
            InfoRow(Icons.Default.Favorite, rel.label, p.partnerName.ifBlank { rel.label })
        }

        if (p.job.isNotBlank() || p.workAddress.isNotBlank()) SectionCard("Trabajo") {
            InfoRow(Icons.Default.Work, "Profesión", p.job)
            InfoRow(Icons.Default.Schedule, "Horario", p.workSchedule)
            InfoRow(Icons.Default.Business, "Trabajo · abrir en Maps", p.workAddress, onClick = { Actions.maps(ctx, p.workAddress) })
        }

        if (p.pets.isNotEmpty()) SectionCard("Mascotas") {
            p.pets.filter { it.name.isNotBlank() }.forEach { InfoRow(Icons.Default.Pets, it.species.ifBlank { "Mascota" }, it.name) }
        }

        val thisWeek = p.mediaWeek == Weeks.current()
        if (p.weeklyMedia.isNotEmpty()) SectionCard(if (thisWeek) "Esta semana" else "Lo último que compartió") {
            p.weeklyMedia.forEach { m ->
                InfoRow(
                    Icons.Default.Movie, "${m.mediaType.emoji} ${m.mediaType.label}",
                    m.title + (if (m.rating > 0) "  " + "★".repeat(m.rating) else "") +
                        (if (m.description.isNotBlank()) "\n" + m.description else ""),
                )
            }
        }

        if (p.hobbies.isNotEmpty() || p.foodNotes.isNotBlank() || p.giftIdeas.isNotBlank()) SectionCard("Gustos y detalles") {
            InfoRow(Icons.Default.Interests, "Hobbies", p.hobbies.joinToString(" · "))
            InfoRow(Icons.Default.Restaurant, "Alergias / dieta", p.foodNotes)
            InfoRow(Icons.Default.CardGiftcard, "Ideas de regalo", p.giftIdeas)
        }

        if (p.updatedAt > 0) Text(
            "Actualizado el " + DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(p.updatedAt)),
            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center,
        )
    }
}
