package com.circulo.ui.circles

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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.circulo.domain.Category
import com.circulo.domain.CircleTemplate
import com.circulo.domain.PrivateCircle
import com.circulo.ui.AppViewModel
import com.circulo.ui.components.CheckRow
import com.circulo.ui.components.Eyebrow
import com.circulo.ui.components.InkButton
import com.circulo.ui.components.InkTextField
import com.circulo.ui.components.Rule
import com.circulo.ui.components.ScreenHeader
import com.circulo.ui.privacy.CategoryPicker

/**
 * Crear un círculo partiendo de una plantilla (Familia, Amigos cercanos, Trabajo, Conocidos).
 * En los compartidos se elige qué muestro y a quién invito; en los privados, quién está dentro.
 */
@Composable
fun CreateCircleScreen(
    viewModel: AppViewModel,
    shared: Boolean,
    onBack: () -> Unit,
    onCreated: (id: String, shared: Boolean) -> Unit,
) {
    val contacts by viewModel.contacts.collectAsState()
    var name by rememberSaveable { mutableStateOf("") }
    var categories by remember { mutableStateOf(CircleTemplate.CLOSE_FRIENDS.categories) }
    var people by remember { mutableStateOf(setOf<String>()) }

    Column(Modifier.fillMaxSize()) {
        ScreenHeader(
            eyebrow = if (shared) "Nuevo círculo compartido" else "Nuevo círculo privado",
            title = name.ifBlank { "Sin nombre" },
            onBack = onBack,
        )
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            InkTextField(name, { name = it.take(MAX_CIRCLE_NAME) }, "Nombre del círculo")
            Text(
                if (shared) {
                    "Todos los miembros ven el círculo y quién está. Se activa al llegar a 3 personas y nadie es administrador."
                } else {
                    "Solo lo ves tú. Sirve para decidir de golpe qué ve un grupo de contactos."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Eyebrow(if (shared) "Qué muestras tú en este círculo" else "Qué ve este círculo")
            CategoryPicker(categories, { categories = it })
            Rule()
            Eyebrow(if (shared) "Invitar a tus contactos (${people.size})" else "Quién está (${people.size})")
            if (contacts.isEmpty()) {
                Text("Aún no tienes contactos.", style = MaterialTheme.typography.bodyMedium)
            }
            Column {
                contacts.forEach { contact ->
                    val isIn = contact.uid in people
                    CheckRow(contact.displayName, isIn, onToggle = { people = if (isIn) people - contact.uid else people + contact.uid })
                }
            }
            InkButton(
                text = if (shared) "Crear e invitar" else "Crear círculo",
                enabled = name.isNotBlank(),
                onClick = {
                    if (shared) {
                        viewModel.createSharedCircle(name, categories, people.toList()) { id -> onCreated(id, true) }
                    } else {
                        val circle = PrivateCircle(
                            name = name.trim(),
                            memberIds = people.toList(),
                            categories = Category.entries.filter { it in categories }.map { it.id },
                        )
                        viewModel.savePrivateCircle(circle)
                        onBack()
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(16.dp))
        }
    }
}
