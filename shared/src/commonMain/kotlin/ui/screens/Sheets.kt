package com.carcheck.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.carcheck.domain.FormError
import com.carcheck.domain.Refuel
import com.carcheck.domain.RefuelForm
import com.carcheck.domain.Validated
import com.carcheck.domain.Wash
import com.carcheck.domain.WashForm
import com.carcheck.domain.WashPlace
import com.carcheck.domain.WashType
import com.carcheck.resources.Res
import com.carcheck.resources.action_cancel
import com.carcheck.resources.action_delete
import com.carcheck.resources.action_save
import com.carcheck.resources.confirm_delete_refuel
import com.carcheck.resources.confirm_delete_wash
import com.carcheck.resources.field_date
import com.carcheck.resources.field_full_tank
import com.carcheck.resources.field_liters
import com.carcheck.resources.field_notes
import com.carcheck.resources.field_notes_placeholder
import com.carcheck.resources.field_odometer
import com.carcheck.resources.field_price_per_liter
import com.carcheck.resources.field_total
import com.carcheck.resources.field_wash_place
import com.carcheck.resources.field_wash_price
import com.carcheck.resources.field_wash_type
import com.carcheck.resources.sheet_edit_refuel
import com.carcheck.resources.sheet_edit_wash
import com.carcheck.resources.sheet_new_refuel
import com.carcheck.resources.sheet_new_wash
import com.carcheck.ui.LocalFormats
import com.carcheck.ui.components.DateField
import com.carcheck.ui.components.NumberField
import com.carcheck.ui.components.SegmentedChoice
import com.carcheck.ui.components.SwitchRow
import com.carcheck.ui.theme.TabularNumbers
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

/** Add or edit a refuel. The total updates while typing, as at the pump. */
@Composable
fun RefuelSheet(refuel: Refuel?, today: LocalDate, onSave: (Refuel) -> Unit, onDelete: (Long) -> Unit, onDismiss: () -> Unit) {
    val formats = LocalFormats.current
    var form by remember(refuel) {
        mutableStateOf(refuel?.let { RefuelForm.from(it, formats.usesDecimalComma) } ?: RefuelForm(date = today))
    }
    var error by remember { mutableStateOf<FormError?>(null) }
    fun change(updated: RefuelForm) {
        form = updated
        error = null
    }
    EntrySheet(
        title = stringResource(if (refuel == null) Res.string.sheet_new_refuel else Res.string.sheet_edit_refuel),
        error = error,
        deleteQuestion = refuel?.let { stringResource(Res.string.confirm_delete_refuel) },
        onDelete = { refuel?.let { onDelete(it.id) } },
        onDismiss = onDismiss,
        onSave = {
            when (val result = form.validate(today, refuel?.id ?: 0)) {
                is Validated.Valid -> onSave(result.value).let { true }
                is Validated.Invalid -> false.also { error = result.error }
            }
        },
    ) {
        DateField(stringResource(Res.string.field_date), form.date, formats.date(form.date), today) { change(form.copy(date = it)) }
        NumberField(stringResource(Res.string.field_liters), form.liters, {
            change(form.copy(liters = it))
        }, formats.number(35.5, 2), decimal = true)
        NumberField(
            stringResource(Res.string.field_price_per_liter),
            form.pricePerLiter,
            { change(form.copy(pricePerLiter = it)) },
            formats.number(1.459, 3),
            decimal = true,
        )
        NumberField(
            stringResource(Res.string.field_odometer),
            form.odometerKm,
            { change(form.copy(odometerKm = it)) },
            "185000",
            decimal = false,
            last = true,
        )
        SwitchRow(stringResource(Res.string.field_full_tank), form.isFullTank) { change(form.copy(isFullTank = it)) }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(Res.string.field_total), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Text(form.total?.let { formats.euro(it) } ?: "—", style = MaterialTheme.typography.headlineMedium.merge(TabularNumbers))
        }
    }
}

/** Add or edit a wash. Only the date is required. */
@Composable
fun WashSheet(wash: Wash?, today: LocalDate, onSave: (Wash) -> Unit, onDelete: (Long) -> Unit, onDismiss: () -> Unit) {
    val formats = LocalFormats.current
    var form by remember(wash) {
        mutableStateOf(wash?.let { WashForm.from(it, formats.usesDecimalComma) } ?: WashForm(date = today))
    }
    var error by remember { mutableStateOf<FormError?>(null) }
    fun change(updated: WashForm) {
        form = updated
        error = null
    }
    EntrySheet(
        title = stringResource(if (wash == null) Res.string.sheet_new_wash else Res.string.sheet_edit_wash),
        error = error,
        deleteQuestion = wash?.let { stringResource(Res.string.confirm_delete_wash) },
        onDelete = { wash?.let { onDelete(it.id) } },
        onDismiss = onDismiss,
        onSave = {
            when (val result = form.validate(today, wash?.id ?: 0)) {
                is Validated.Valid -> onSave(result.value).let { true }
                is Validated.Invalid -> false.also { error = result.error }
            }
        },
    ) {
        DateField(stringResource(Res.string.field_date), form.date, formats.date(form.date), today) { change(form.copy(date = it)) }
        SegmentedChoice(stringResource(Res.string.field_wash_type), WashType.entries, form.type, { washTypeLabel(it) }) {
            change(form.copy(type = it))
        }
        SegmentedChoice(stringResource(Res.string.field_wash_place), WashPlace.entries, form.place, { washPlaceLabel(it) }) {
            change(form.copy(place = it))
        }
        NumberField(stringResource(Res.string.field_wash_price), form.price, {
            change(form.copy(price = it))
        }, formats.number(6.5, 2), decimal = true)
        OutlinedTextField(
            value = form.notes,
            onValueChange = { change(form.copy(notes = it)) },
            label = { Text(stringResource(Res.string.field_notes)) },
            placeholder = { Text(stringResource(Res.string.field_notes_placeholder)) },
            minLines = 2,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/**
 * Bottom sheet shared by both forms: title, Cancel / Save, the error line and an optional delete
 * button with confirmation. [onSave] returns whether the form was valid (and the sheet can close).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EntrySheet(
    title: String,
    error: FormError?,
    deleteQuestion: String?,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
    onSave: () -> Boolean,
    fields: @Composable ColumnScope.() -> Unit,
) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    var confirmDelete by remember { mutableStateOf(false) }
    val close: () -> Unit = { scope.launch { state.hide() }.invokeOnCompletion { onDismiss() } }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = state) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).imePadding().padding(horizontal = 20.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = close) { Text(stringResource(Res.string.action_cancel)) }
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
                Button(onClick = { if (onSave()) close() }) { Text(stringResource(Res.string.action_save)) }
            }
            fields()
            if (error != null) Text(error.message(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            if (deleteQuestion != null) {
                TextButton(
                    onClick = { confirmDelete = true },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                ) { Text(stringResource(Res.string.action_delete)) }
            }
        }
    }

    if (confirmDelete && deleteQuestion != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            text = { Text(deleteQuestion) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        onDelete()
                        close()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) { Text(stringResource(Res.string.action_delete)) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(stringResource(Res.string.action_cancel)) } },
        )
    }
}
