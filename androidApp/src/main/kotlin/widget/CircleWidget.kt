package com.circulo.android.widget

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontFamily
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.circulo.android.BuildConfig
import com.circulo.android.MainActivity
import com.circulo.android.R
import com.circulo.android.circles.CallableCircle
import com.circulo.android.circles.callableCircles
import com.circulo.android.circles.dialNumber
import com.circulo.data.Repositories
import com.circulo.domain.UserProfile
import com.circulo.ui.util.Birthdays
import com.circulo.ui.util.Dates
import com.circulo.ui.util.initialsOf
import kotlinx.coroutines.flow.map

/** Colores de papel y tinta del tema de la app, de día y de noche. */
private object WidgetColors {
    val paper = ColorProvider(day = Color(0xFFF4EFE6), night = Color(0xFF22211E))
    val ink = ColorProvider(day = Color(0xFF1C1B19), night = Color(0xFFEDE7DC))
    val inkSoft = ColorProvider(day = Color(0xFF5C574F), night = Color(0xFFA59E92))
    val rule = ColorProvider(day = Color(0x331C1B19), night = Color(0x33EDE7DC))
    val accent = ColorProvider(day = Color(0xFF0B7F8A), night = Color(0xFF5FC4CC))
}

/** Lo que pinta el widget: aún cargando, sin sesión, o la lista de círculos. */
private sealed interface WidgetData {
    data object Loading : WidgetData

    data object SignedOut : WidgetData

    data class Ready(val circles: List<CallableCircle>) : WidgetData
}

/**
 * Widget de pantalla de inicio con la gente de un círculo y un botón para llamar a cada una.
 * El círculo se elige al añadirlo (o al reconfigurarlo); si no se elige, muestra el primero.
 */
class CircleWidget : GlanceAppWidget() {
    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repository = Repositories.get(BuildConfig.USE_FIREBASE)
        val data = callableCircles(repository).map { circles -> circles?.let(WidgetData::Ready) ?: WidgetData.SignedOut }
        provideContent {
            val circleId = currentState<Preferences>()[CIRCLE_KEY]
            val current by remember { data }.collectAsState(WidgetData.Loading)
            Content(current, circleId)
        }
    }

    companion object {
        val CIRCLE_KEY = stringPreferencesKey("circle_id")
    }
}

class CircleWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CircleWidget()
}

@Composable
private fun Content(data: WidgetData, circleId: String?) {
    val context = LocalContext.current
    val openApp = actionStartActivity(Intent(context, MainActivity::class.java))
    val circle = (data as? WidgetData.Ready)?.circles?.let { circles -> circles.firstOrNull { it.id == circleId } ?: circles.firstOrNull() }
    Column(GlanceModifier.fillMaxSize().background(WidgetColors.paper).cornerRadius(20.dp).padding(16.dp)) {
        Text(
            text = when {
                circle == null -> "CÍRCULO"
                circle.isShared -> "CÍRCULO COMPARTIDO"
                else -> "CÍRCULO PRIVADO"
            },
            style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Medium, color = WidgetColors.inkSoft),
            modifier = GlanceModifier.clickable(openApp),
        )
        Text(
            text = circle?.name ?: "Tu gente",
            maxLines = 1,
            style = TextStyle(fontSize = 22.sp, fontFamily = FontFamily.Serif, color = WidgetColors.ink),
            modifier = GlanceModifier.clickable(openApp).padding(top = 2.dp, bottom = 8.dp),
        )
        Spacer(GlanceModifier.fillMaxWidth().height(1.dp).background(WidgetColors.rule))
        when {
            data is WidgetData.Loading -> Note("Cargando…", openApp)

            data is WidgetData.SignedOut -> Note("Abre Círculo e inicia sesión para ver aquí a tu gente.", openApp)

            circle == null -> Note("Ningún círculo tiene todavía a alguien con teléfono. Añádelo desde la app.", openApp)

            else -> LazyColumn {
                items(circle.people, itemId = { it.uid.hashCode().toLong() }) { person -> PersonRow(person, openApp) }
            }
        }
    }
}

@Composable
private fun Note(text: String, onClick: Action) {
    Text(
        text,
        style = TextStyle(fontSize = 14.sp, color = WidgetColors.inkSoft),
        modifier = GlanceModifier.fillMaxWidth().padding(top = 10.dp).clickable(onClick),
    )
}

@Composable
private fun PersonRow(person: UserProfile, openApp: Action) {
    val dial = actionStartActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${dialNumber(person.phone)}")))
    Row(GlanceModifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(GlanceModifier.defaultWeight().clickable(openApp), verticalAlignment = Alignment.CenterVertically) {
            Box(GlanceModifier.size(36.dp), contentAlignment = Alignment.Center) {
                Image(
                    ImageProvider(R.drawable.widget_ring),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(WidgetColors.ink),
                    modifier = GlanceModifier.size(36.dp),
                )
                Text(
                    initialsOf(person.fullName.ifBlank { person.displayName }),
                    style = TextStyle(fontSize = 13.sp, fontFamily = FontFamily.Serif, color = WidgetColors.ink),
                )
            }
            Spacer(GlanceModifier.width(12.dp))
            Column {
                Text(
                    person.displayName,
                    maxLines = 1,
                    style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Medium, color = WidgetColors.ink),
                )
                subtitleOf(person)?.let { subtitle ->
                    Text(subtitle, maxLines = 1, style = TextStyle(fontSize = 12.sp, color = WidgetColors.inkSoft))
                }
            }
        }
        Box(GlanceModifier.size(44.dp).cornerRadius(22.dp).clickable(dial), contentAlignment = Alignment.Center) {
            Image(
                ImageProvider(R.drawable.widget_phone),
                contentDescription = "Llamar a ${person.displayName}",
                colorFilter = ColorFilter.tint(WidgetColors.accent),
                modifier = GlanceModifier.size(22.dp),
            )
        }
    }
}

/** El cumpleaños si es esta semana; si no, su estado. */
private fun subtitleOf(person: UserProfile): String? {
    val days = Dates.parse(person.birthday)?.let { Birthdays.daysUntil(it, Dates.today()) }
    return when {
        days != null && days <= BIRTHDAY_WINDOW_DAYS -> "Cumpleaños · ${Birthdays.countdown(days)}"
        person.status.isNotBlank() -> person.status
        else -> null
    }
}

private const val BIRTHDAY_WINDOW_DAYS = 7
