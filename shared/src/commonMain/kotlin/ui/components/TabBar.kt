package com.circulo.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.circulo.ui.Tab
import com.circulo.ui.theme.CirculoPalette

/**
 * Barra inferior: texto y una marca de tinta bajo la pestaña elegida, con Círculos en el centro
 * como un punto mayor. El cambio de pestaña es instantáneo.
 */
@Composable
fun TabBar(
    selected: Tab,
    onSelect: (Tab) -> Unit,
    modifier: Modifier = Modifier,
    showLabels: Boolean = true,
    badges: Map<Tab, Int> = emptyMap(),
) {
    val ink = MaterialTheme.colorScheme.onBackground
    Column(modifier.fillMaxWidth()) {
        Rule()
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Tab.entries.forEach { tab ->
                val isSelected = tab == selected
                val badge = badges[tab] ?: 0
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .clickable(role = Role.Tab) { onSelect(tab) }
                        .semantics { contentDescription = tab.label }
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                ) {
                    Spacer(Modifier.height(4.dp))
                    when {
                        tab == Tab.CIRCLES -> Box(
                            Modifier
                                .size(if (isSelected) 30.dp else 24.dp)
                                .border(1.5.dp, ink, CircleShape)
                                .padding(7.dp)
                                .background(if (isSelected) CirculoPalette.Coral else ink, CircleShape),
                        )

                        showLabels -> Row(verticalAlignment = Alignment.Top) {
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (isSelected) ink else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (badge > 0) BadgeDot()
                        }

                        else -> Row(verticalAlignment = Alignment.Top) {
                            Text(
                                text = tab.label.take(1),
                                style = MaterialTheme.typography.titleLarge,
                                color = if (isSelected) ink else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (badge > 0) BadgeDot()
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Box(
                        Modifier
                            .width(if (isSelected && tab != Tab.CIRCLES) 16.dp else 0.dp)
                            .height(2.dp)
                            .background(ink),
                    )
                }
            }
        }
    }
}

@Composable
private fun BadgeDot() {
    Box(
        Modifier
            .padding(start = 3.dp)
            .size(7.dp)
            .background(CirculoPalette.Coral, CircleShape),
    )
}
