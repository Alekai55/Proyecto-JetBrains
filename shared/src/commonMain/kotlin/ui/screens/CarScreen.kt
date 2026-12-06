package com.carcheck.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.carcheck.data.GarageRepository
import com.carcheck.domain.Backup
import com.carcheck.domain.BackupResult
import com.carcheck.domain.FormError
import com.carcheck.domain.Garage
import com.carcheck.domain.Validated
import com.carcheck.domain.VehicleForm
import com.carcheck.domain.daysSince
import com.carcheck.resources.Res
import com.carcheck.resources.action_cancel
import com.carcheck.resources.action_copy_backup
import com.carcheck.resources.action_export
import com.carcheck.resources.action_import_file
import com.carcheck.resources.action_import_paste
import com.carcheck.resources.action_replace
import com.carcheck.resources.action_save
import com.carcheck.resources.backup_last
import com.carcheck.resources.backup_text
import com.carcheck.resources.clipboard_empty
import com.carcheck.resources.confirm_import
import com.carcheck.resources.copied
import com.carcheck.resources.export_done
import com.carcheck.resources.field_current_km
import com.carcheck.resources.field_model
import com.carcheck.resources.field_plate
import com.carcheck.resources.ic_car
import com.carcheck.resources.import_done
import com.carcheck.resources.never
import com.carcheck.resources.saved
import com.carcheck.resources.section_backup
import com.carcheck.resources.section_vehicle
import com.carcheck.resources.title_car
import com.carcheck.resources.vehicle_unnamed
import com.carcheck.ui.LocalFormats
import com.carcheck.ui.components.NumberField
import com.carcheck.ui.components.Panel
import com.carcheck.ui.components.SectionLabel
import com.carcheck.ui.platform.rememberPlatformActions
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock

/** Car tab: the vehicle's details and the backup (export, import) compatible with the web app. */
@Composable
fun CarScreen(garage: Garage, today: LocalDate, padding: PaddingValues, repository: GarageRepository, notify: (String) -> Unit) {
    val formats = LocalFormats.current
    val scope = rememberCoroutineScope()
    var form by remember { mutableStateOf(VehicleForm.from(garage.vehicle)) }
    var error by remember { mutableStateOf<FormError?>(null) }
    var pendingImport by remember { mutableStateOf<Garage?>(null) }
    // A refuel can move the odometer forward: keep the form in step with the stored vehicle.
    LaunchedEffect(garage.vehicle) { form = VehicleForm.from(garage.vehicle) }

    val readBackup: (String) -> Unit = { text ->
        scope.launch {
            when (val result = Backup.parse(text)) {
                is BackupResult.Success -> pendingImport = result.garage
                is BackupResult.Failure -> notify(result.error.message())
            }
        }
    }
    val platform = rememberPlatformActions(onFilePicked = readBackup)

    ScreenColumn(stringResource(Res.string.title_car), padding) {
        item {
            Panel(Modifier.readable()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        painterResource(Res.drawable.ic_car),
                        contentDescription = null,
                        Modifier.size(40.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.width(16.dp))
                    Column {
                        Text(
                            garage.vehicle.model.ifBlank {
                                stringResource(Res.string.vehicle_unnamed)
                            },
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(
                            listOf(garage.vehicle.plate, formats.km(garage.vehicle.currentKm)).filter {
                                it.isNotBlank()
                            }.joinToString(" · "),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        item { SectionLabel(stringResource(Res.string.section_vehicle), Modifier.readable()) }
        item {
            Panel(Modifier.readable()) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = form.model,
                        onValueChange = {
                            form = form.copy(model = it)
                            error = null
                        },
                        label = { Text(stringResource(Res.string.field_model)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = form.plate,
                        onValueChange = {
                            form = form.copy(plate = it)
                            error = null
                        },
                        label = { Text(stringResource(Res.string.field_plate)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, autoCorrectEnabled = false),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    NumberField(
                        stringResource(Res.string.field_current_km),
                        form.currentKm,
                        {
                            form = form.copy(currentKm = it)
                            error = null
                        },
                        "185000",
                        decimal = false,
                        last = true,
                    )
                    error?.let { Text(it.message(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) }
                    Button(
                        onClick = {
                            when (val result = form.validate()) {
                                is Validated.Valid -> scope.launch {
                                    repository.saveVehicle(result.value)
                                    notify(getString(Res.string.saved))
                                }

                                is Validated.Invalid -> error = result.error
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(stringResource(Res.string.action_save)) }
                }
            }
        }

        item { SectionLabel(stringResource(Res.string.section_backup), Modifier.readable()) }
        item {
            Panel(Modifier.readable()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(Res.string.backup_text), style = MaterialTheme.typography.bodyMedium)
                    val last = garage.lastBackup?.let { daysAgoText(daysSince(it, today)) } ?: stringResource(Res.string.never)
                    Text(
                        stringResource(Res.string.backup_last, last),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(
                        onClick = {
                            scope.launch {
                                platform.shareFile(Backup.fileName(today), Backup.export(garage, Clock.System.now().toString()))
                                repository.markBackedUp(today)
                                notify(getString(Res.string.export_done))
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(stringResource(Res.string.action_export)) }
                    platform.pickFile?.let { pick ->
                        OutlinedButton(onClick = pick, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(Res.string.action_import_file))
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            val text = platform.pasteText()
                            if (text.isNullOrBlank()) scope.launch { notify(getString(Res.string.clipboard_empty)) } else readBackup(text)
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(stringResource(Res.string.action_import_paste)) }
                    TextButton(
                        onClick = {
                            platform.copyText(Backup.export(garage, Clock.System.now().toString()))
                            scope.launch { notify(getString(Res.string.copied)) }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(stringResource(Res.string.action_copy_backup)) }
                }
            }
        }
    }

    pendingImport?.let { imported ->
        AlertDialog(
            onDismissRequest = { pendingImport = null },
            text = { Text(stringResource(Res.string.confirm_import, imported.refuels.size, imported.washes.size)) },
            confirmButton = {
                TextButton(onClick = {
                    pendingImport = null
                    scope.launch {
                        repository.replaceAll(imported)
                        notify(getString(Res.string.import_done, imported.refuels.size, imported.washes.size))
                    }
                }) { Text(stringResource(Res.string.action_replace)) }
            },
            dismissButton = { TextButton(onClick = { pendingImport = null }) { Text(stringResource(Res.string.action_cancel)) } },
        )
    }
}
