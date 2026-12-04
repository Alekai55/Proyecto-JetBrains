package com.circulo.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog

/** Diálogo de papel con borde de tinta, sin sombra. */
@Composable
fun InkDialog(
    title: String,
    onDismiss: () -> Unit,
    confirm: (@Composable () -> Unit)? = null,
    dismiss: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit = {},
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background, MaterialTheme.shapes.large)
                .border(1.dp, MaterialTheme.colorScheme.onBackground, MaterialTheme.shapes.large)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            Column(
                Modifier.heightIn(max = 480.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                content = content,
            )
            if (confirm != null || dismiss != null) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                    dismiss?.invoke()
                    Spacer(Modifier.width(8.dp))
                    confirm?.invoke()
                }
            }
        }
    }
}

/** Confirmación de una acción que no se puede deshacer, con el botón en coral. */
@Composable
fun ConfirmDialog(title: String, text: String, confirmLabel: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    InkDialog(
        title = title,
        onDismiss = onDismiss,
        confirm = {
            InkButton(confirmLabel, onClick = onConfirm, color = MaterialTheme.colorScheme.secondary)
        },
        dismiss = { InkButton("Cancelar", onClick = onDismiss, style = InkButtonStyle.TEXT) },
    ) {
        Text(text, style = MaterialTheme.typography.bodyLarge)
    }
}

/**
 * Explica una función que llegará más adelante: qué hará y cómo. En el concurso se valora la
 * idea, así que se enseña en lugar de esconderla.
 */
@Composable
fun ComingSoonDialog(
    title: String,
    description: String,
    onDismiss: () -> Unit,
    steps: List<String> = emptyList(),
    extra: @Composable ColumnScope.() -> Unit = {},
) {
    InkDialog(
        title = title,
        onDismiss = onDismiss,
        confirm = { InkButton("Entendido", onClick = onDismiss) },
    ) {
        ComingSoonBadge()
        Text(description, style = MaterialTheme.typography.bodyLarge)
        steps.forEachIndexed { index, step ->
            Row {
                Text(
                    "${index + 1}",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.width(28.dp),
                )
                Text(step, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp))
            }
        }
        extra()
    }
}

/** Sello "Próximamente" con borde discontinuo de tinta coral. */
@Composable
fun ComingSoonBadge(modifier: Modifier = Modifier) {
    Text(
        "PRÓXIMAMENTE",
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.secondary,
        textAlign = TextAlign.Center,
        modifier = modifier
            .border(1.dp, MaterialTheme.colorScheme.secondary, MaterialTheme.shapes.small)
            .padding(horizontal = 8.dp, vertical = 3.dp),
    )
}

/** Hoja inferior de papel con un rótulo y contenido desplazable. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InkSheet(title: String, onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        ),
        containerColor = MaterialTheme.colorScheme.background,
        tonalElevation = 0.dp,
        shape = MaterialTheme.shapes.large,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(title, style = MaterialTheme.typography.headlineMedium)
            Rule()
            content()
        }
    }
}
