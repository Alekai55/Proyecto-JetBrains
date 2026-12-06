package com.circulo.ui.circles

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.circulo.data.CirclePreview
import com.circulo.data.CirclesView
import com.circulo.domain.Category
import com.circulo.domain.CircleInvite
import com.circulo.ui.AppViewModel
import com.circulo.ui.components.EmptyState
import com.circulo.ui.components.Eyebrow
import com.circulo.ui.components.InkButton
import com.circulo.ui.components.InkButtonStyle
import com.circulo.ui.components.InkDialog
import com.circulo.ui.components.InkGlyph
import com.circulo.ui.components.InkIcon
import com.circulo.ui.components.InkIconButton
import com.circulo.ui.components.InkListRow
import com.circulo.ui.components.InkSection
import com.circulo.ui.components.InkTextField
import com.circulo.ui.components.ScreenHeader
import com.circulo.ui.privacy.CategoryPicker
import com.circulo.ui.theme.LocalPaper
import com.circulo.ui.theme.NotebookMargin
import com.circulo.ui.theme.coverColorFor
import com.circulo.ui.theme.notebookRow
import com.circulo.ui.theme.paperGrain
import com.circulo.ui.theme.ruledPage
import com.circulo.ui.util.peopleCount

private const val CIRCLE_CODE_LENGTH = 6

/** Mis Círculos: invitaciones pendientes y los círculos en vista Dial, Tarjetas o Lista. */
@Composable
fun CirclesScreen(
    viewModel: AppViewModel,
    onOpenShared: (String) -> Unit,
    onOpenPrivate: (String) -> Unit,
    onCreate: (shared: Boolean) -> Unit,
) {
    val me by viewModel.currentUid.collectAsState()
    val privateCircles by viewModel.privateCircles.collectAsState()
    val sharedCircles by viewModel.sharedCircles.collectAsState()
    val circleSettings by viewModel.circleSettings.collectAsState()
    val invites by viewModel.circleInvites.collectAsState()
    val contacts by viewModel.contacts.collectAsState()
    val settings by viewModel.settings.collectAsState()
    var newMenu by remember { mutableStateOf(false) }
    var joining by rememberSaveable { mutableStateOf(false) }
    var accepting by remember { mutableStateOf<CircleInvite?>(null) }

    val entries = circleEntries(me, privateCircles, sharedCircles, circleSettings, contacts)
    val open = { entry: CircleEntry -> if (entry.isShared) onOpenShared(entry.id) else onOpenPrivate(entry.id) }

    val view = settings.circlesView
    val isList = view == CirclesView.LIST && entries.isNotEmpty()
    Column(Modifier.fillMaxSize().paperGrain()) {
        ScreenHeader(eyebrow = "Mis círculos", title = "Quién ve qué de ti") {
            InkIconButton(InkIcon.PLUS, "Nuevo círculo") { newMenu = true }
        }
        Column(
            Modifier
                .weight(1f)
                .then(if (isList) Modifier.ruledPage(firstLine = 0.dp) else Modifier)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (invites.isNotEmpty()) {
                InkSection("Invitaciones", Modifier.padding(horizontal = 20.dp).background(LocalPaper.current.page)) {
                    invites.forEach { invite ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(invite.circleName, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${invite.fromName.ifBlank { "Alguien" }} te invita",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            InkButton("Rechazar", onClick = { viewModel.rejectCircleInvite(invite) }, style = InkButtonStyle.TEXT)
                            InkButton("Ver", onClick = { accepting = invite })
                        }
                    }
                }
            }
            if (entries.isEmpty()) {
                EmptyState(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    title = "Aún no tienes círculos",
                    text = "Agrupa a tu gente (Familia, Trabajo, Amigos…) y decide qué ve cada grupo.",
                ) { InkButton("Crear mi primer círculo", onClick = { newMenu = true }) }
            } else {
                when (view) {
                    CirclesView.DIAL -> CircleDial(entries, onOpen = open, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
                    CirclesView.CARDS -> CircleCards(entries, open)
                    CirclesView.LIST -> CircleList(entries, open)
                }
                Text(
                    "Compartidos: todos ven quién está. Privados (con candado y trazo discontinuo): solo los ves tú.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .background(LocalPaper.current.page.copy(alpha = if (isList) 1f else 0f)),
                )
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    if (newMenu) {
        InkDialog(title = "Nuevo círculo", onDismiss = { newMenu = false }) {
            NewCircleOption("Compartido", "Todos ven el círculo y quién está. Se activa con 3 personas.") {
                newMenu = false
                onCreate(true)
            }
            NewCircleOption("Privado", "Solo lo ves tú. Nadie sabe que está en él.") {
                newMenu = false
                onCreate(false)
            }
            NewCircleOption("Unirme con código", "Si alguien te ha pasado el código de su círculo.") {
                newMenu = false
                joining = true
            }
        }
    }
    if (joining) JoinByCodeDialog(viewModel, onDismiss = { joining = false })
    accepting?.let { invite ->
        JoinCircleDialog(
            title = invite.circleName,
            subtitle = "${invite.fromName.ifBlank { "Alguien" }} te invita a este círculo compartido.",
            onJoin = { categories ->
                viewModel.acceptCircleInvite(invite, categories)
                accepting = null
            },
            onDismiss = { accepting = null },
        )
    }
}

@Composable
private fun NewCircleOption(title: String, text: String, onClick: () -> Unit) {
    InkListRow(
        title = title,
        subtitle = text,
        trailing = { InkGlyph(InkIcon.CHEVRON, null, size = 18.dp) },
        horizontalPadding = 16.dp,
        onClick = onClick,
        modifier = Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium),
    )
}

/** Tarjetas: cada círculo es un librito de contactos con su tapa de color y la etiqueta de papel. */
@Composable
private fun CircleCards(entries: List<CircleEntry>, onOpen: (CircleEntry) -> Unit) {
    Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        entries.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                pair.forEach { entry -> CircleBooklet(entry, Modifier.weight(1f)) { onOpen(entry) } }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun CircleBooklet(entry: CircleEntry, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val tones = LocalPaper.current
    val cover = coverColorFor(entry.id)
    val shape = RoundedCornerShape(topStart = 3.dp, bottomStart = 3.dp, topEnd = 10.dp, bottomEnd = 10.dp)
    Box(
        modifier
            .aspectRatio(0.82f)
            .drawBehind {
                // Sombra plana y las hojas que asoman por el canto.
                val r = CornerRadius(10.dp.toPx())
                drawRoundRect(tones.noteShadow, topLeft = Offset(3.dp.toPx(), 4.dp.toPx()), size = size, cornerRadius = r)
                drawRoundRect(
                    tones.note,
                    topLeft = Offset(0f, 2.dp.toPx()),
                    size = Size(size.width - 1.dp.toPx(), size.height),
                    cornerRadius = r,
                )
            }
            .clip(shape)
            .background(cover)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) {},
    ) {
        // Lomo con espiral.
        Canvas(Modifier.fillMaxHeight().width(22.dp)) {
            drawRect(Color.Black.copy(alpha = 0.18f))
            val gap = 14.dp.toPx()
            var y = gap
            while (y < size.height - gap / 2) {
                drawOval(
                    tones.metal,
                    topLeft = Offset(3.dp.toPx(), y - 3.dp.toPx()),
                    size = Size(16.dp.toPx(), 6.dp.toPx()),
                    style = Stroke(2.dp.toPx()),
                )
                y += gap
            }
        }
        // Etiqueta de papel pegada en la tapa.
        Column(
            Modifier
                .align(Alignment.Center)
                .padding(start = 30.dp, end = 10.dp)
                .fillMaxWidth()
                .background(tones.note, MaterialTheme.shapes.small)
                .then(
                    if (entry.isShared) {
                        Modifier
                    } else {
                        Modifier.dashedBorder(MaterialTheme.colorScheme.onSurfaceVariant)
                    },
                )
                .padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (entry.isShared) {
                Eyebrow("Compartido")
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    InkGlyph(InkIcon.LOCK, null, size = 12.dp, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(4.dp))
                    Eyebrow("Privado")
                }
            }
            Text(
                entry.name,
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                if (entry.isPending) "Faltan ${entry.missing}" else peopleCount(entry.memberCount),
                style = MaterialTheme.typography.bodyMedium,
                color = if (entry.isPending) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Borde discontinuo, como un borrador a lápiz: marca los círculos privados. */
private fun Modifier.dashedBorder(color: Color): Modifier = drawBehind {
    drawRoundRect(
        color,
        cornerRadius = CornerRadius(4.dp.toPx()),
        style = Stroke(1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx()))),
    )
}

/** Lista: la misma libreta rayada que la pestaña Contactos. */
@Composable
private fun CircleList(entries: List<CircleEntry>, onOpen: (CircleEntry) -> Unit) {
    Column {
        entries.forEach { entry ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .notebookRow()
                    .clickable(role = Role.Button) { onOpen(entry) }
                    .defaultMinSize(minHeight = 72.dp)
                    .padding(start = NotebookMargin + 12.dp, end = 20.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircleSeal(entry, 52.dp)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(entry.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        entry.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                InkGlyph(InkIcon.CHEVRON, null, size = 18.dp)
            }
        }
    }
}

/** Antes de unirse siempre se elige qué se muestra en el círculo. */
@Composable
fun JoinCircleDialog(title: String, subtitle: String, onJoin: (Set<Category>) -> Unit, onDismiss: () -> Unit) {
    var categories by remember { mutableStateOf(setOf(Category.CONTACT)) }
    InkDialog(
        title = title,
        onDismiss = onDismiss,
        confirm = { InkButton("Unirme", onClick = { onJoin(categories) }) },
        dismiss = { InkButton("Cancelar", onClick = onDismiss, style = InkButtonStyle.TEXT) },
    ) {
        Text(subtitle, style = MaterialTheme.typography.bodyLarge)
        Text("¿Qué quieres mostrar a los miembros que son tus contactos?", style = MaterialTheme.typography.titleMedium)
        CategoryPicker(categories, { categories = it }, showTemplates = false)
    }
}

@Composable
private fun JoinByCodeDialog(viewModel: AppViewModel, onDismiss: () -> Unit) {
    var code by rememberSaveable { mutableStateOf("") }
    var preview by remember { mutableStateOf<CirclePreview?>(null) }
    preview?.let { found ->
        JoinCircleDialog(
            title = found.name,
            subtitle = "Te unirás a «${found.name}» con el código ${found.code}.",
            onJoin = { categories ->
                viewModel.joinCircleByCode(found.code, categories)
                onDismiss()
            },
            onDismiss = onDismiss,
        )
        return
    }
    InkDialog(
        title = "Unirme con código",
        onDismiss = onDismiss,
        confirm = {
            InkButton(
                "Buscar",
                onClick = { viewModel.previewCircleCode(code) { preview = it } },
                enabled = code.length == CIRCLE_CODE_LENGTH,
            )
        },
        dismiss = { InkButton("Cancelar", onClick = onDismiss, style = InkButtonStyle.TEXT) },
    ) {
        InkTextField(
            value = code,
            onValueChange = { value -> code = value.uppercase().filter { it.isLetterOrDigit() }.take(CIRCLE_CODE_LENGTH) },
            label = "Código del círculo",
        )
    }
}
