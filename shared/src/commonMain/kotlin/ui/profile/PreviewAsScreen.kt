package com.circulo.ui.profile

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.circulo.domain.Category
import com.circulo.domain.PrivacyResolver
import com.circulo.ui.AppViewModel
import com.circulo.ui.components.ScreenHeader

/** Mi tarjeta exactamente como la ve un contacto, según sus círculos y sus excepciones. */
@Composable
fun PreviewAsScreen(viewModel: AppViewModel, contactUid: String, onBack: () -> Unit) {
    val me by viewModel.myProfile.collectAsState()
    val contacts by viewModel.contacts.collectAsState()
    val circles by viewModel.privacyCircles.collectAsState()
    val privacy by viewModel.privacy.collectAsState()
    val other = contacts.firstOrNull { it.uid == contactUid }
    val profile = me ?: return
    val categories = PrivacyResolver.categoriesFor(contactUid, circles, privacy)
    val visible = profile.visibleTo(categories)
    val name = other?.displayName ?: "este contacto"

    Column(Modifier.fillMaxSize()) {
        ScreenHeader(eyebrow = "Vista previa", title = "Como te ve $name", onBack = onBack)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                if (categories.size == Category.entries.size) {
                    "$name lo ve todo."
                } else {
                    "No ve: " + (Category.entries - categories).joinToString(", ") { it.label.lowercase() } + "."
                },
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.secondary, MaterialTheme.shapes.medium)
                    .padding(14.dp),
            )
            ProfileHeader(visible)
            ProfileDetails(visible)
            Spacer(Modifier.height(16.dp))
        }
    }
}
