package com.circulo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.circulo.ui.components.Orbit
import com.circulo.ui.components.OrbitRing
import com.circulo.ui.theme.CirculoPalette
import com.circulo.ui.theme.CirculoTheme

/** Raíz común de la interfaz en Android e iOS. */
@Composable
fun App() {
    CirculoTheme {
        var tab by rememberSaveable { mutableStateOf(Tab.CIRCLES) }
        Column(
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            Box(Modifier.weight(1f).fillMaxWidth()) {
                TabContent(tab)
            }
            TabBar(selected = tab, onSelect = { tab = it })
        }
    }
}

enum class Tab(val label: String) {
    NEWS("Novedades"),
    CONTACTS("Contactos"),
    CIRCLES("Círculos"),
    ME("Yo"),
    SETTINGS("Ajustes"),
}

@Composable
private fun TabContent(tab: Tab) {
    Column(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 32.dp)) {
        Text(
            text = tab.label.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(8.dp))
        Text(text = tab.headline, style = MaterialTheme.typography.displayLarge)
        if (tab == Tab.CIRCLES) {
            Spacer(Modifier.height(32.dp))
            Orbit(
                rings = listOf(
                    OrbitRing(members = 3, color = CirculoPalette.Coral),
                    OrbitRing(members = 5, color = MaterialTheme.colorScheme.primary),
                    OrbitRing(members = 8, color = MaterialTheme.colorScheme.onSurfaceVariant, isPrivate = true),
                ),
                modifier = Modifier.fillMaxWidth().aspectRatio(1f),
            )
        }
    }
}

private val Tab.headline: String
    get() = when (this) {
        Tab.NEWS -> "Lo que ha cambiado en tu gente"
        Tab.CONTACTS -> "Tu agenda, siempre al día"
        Tab.CIRCLES -> "Tus círculos"
        Tab.ME -> "Tu tarjeta"
        Tab.SETTINGS -> "Ajustes"
    }

/** Barra inferior: texto y una marca de tinta, con Círculos en el centro como un punto mayor. */
@Composable
private fun TabBar(selected: Tab, onSelect: (Tab) -> Unit) {
    val ink = MaterialTheme.colorScheme.onBackground
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .border(width = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Tab.entries.forEach { tab ->
            val isSelected = tab == selected
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clickable(role = Role.Tab) { onSelect(tab) }
                    .padding(horizontal = 6.dp, vertical = 4.dp),
            ) {
                if (tab == Tab.CIRCLES) {
                    Box(
                        Modifier
                            .size(if (isSelected) 28.dp else 22.dp)
                            .border(1.5.dp, ink, CircleShape)
                            .padding(7.dp)
                            .background(if (isSelected) CirculoPalette.Coral else ink, CircleShape),
                    )
                } else {
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (isSelected) ink else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(4.dp))
                Box(
                    Modifier
                        .width(if (isSelected) 16.dp else 0.dp)
                        .height(2.dp)
                        .background(ink),
                )
            }
        }
    }
}
