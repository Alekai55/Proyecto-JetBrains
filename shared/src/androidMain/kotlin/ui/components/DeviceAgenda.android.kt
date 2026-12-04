package com.circulo.ui.components

import android.Manifest
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.ContactsContract.CommonDataKinds.Email
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.provider.ContactsContract.Data
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.circulo.data.DeviceContact
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Android: lee `ContactsContract` con el permiso `READ_CONTACTS`. */
@Composable
actual fun rememberDeviceContacts(): DeviceContactsState {
    val context = LocalContext.current
    var hasAccess by remember { mutableStateOf(context.canReadContacts()) }
    var contacts by remember { mutableStateOf(emptyList<DeviceContact>()) }
    // Cada vez que cambia, se vuelve a leer la agenda.
    var reloads by remember { mutableIntStateOf(0) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasAccess = granted
        reloads++
    }
    // Al volver de Ajustes del sistema el permiso puede haber cambiado, y la agenda también.
    LifecycleResumeEffect(Unit) {
        hasAccess = context.canReadContacts()
        reloads++
        onPauseOrDispose { }
    }
    LaunchedEffect(hasAccess, reloads) {
        contacts = if (hasAccess) {
            withContext(Dispatchers.IO) { runCatching { readContacts(context.contentResolver) }.getOrDefault(emptyList()) }
        } else {
            emptyList()
        }
    }
    return object : DeviceContactsState {
        override val isAvailable = true
        override val hasAccess = hasAccess
        override val contacts = contacts

        override fun requestAccess() {
            if (hasAccess) reloads++ else launcher.launch(Manifest.permission.READ_CONTACTS)
        }
    }
}

private fun Context.canReadContacts() =
    checkSelfPermission(Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED

/** Una sola consulta a `Data` con los teléfonos y correos, agrupados por contacto. */
private fun readContacts(resolver: ContentResolver): List<DeviceContact> {
    data class Builder(val name: String, val phones: MutableList<String>, val emails: MutableList<String>)

    val byId = linkedMapOf<String, Builder>()
    val projection = arrayOf(Data.CONTACT_ID, Data.DISPLAY_NAME_PRIMARY, Data.MIMETYPE, Data.DATA1)
    val selection = "${Data.MIMETYPE} IN (?, ?)"
    val args = arrayOf(Phone.CONTENT_ITEM_TYPE, Email.CONTENT_ITEM_TYPE)
    resolver.query(Data.CONTENT_URI, projection, selection, args, "${Data.DISPLAY_NAME_PRIMARY} ASC")?.use { cursor ->
        while (cursor.moveToNext()) {
            val id = cursor.getString(0) ?: continue
            val value = cursor.getString(3)?.trim().orEmpty()
            if (value.isEmpty()) continue
            val entry = byId.getOrPut(id) { Builder(cursor.getString(1).orEmpty(), mutableListOf(), mutableListOf()) }
            val target = if (cursor.getString(2) == Phone.CONTENT_ITEM_TYPE) entry.phones else entry.emails
            if (value !in target) target += value
        }
    }
    return byId.map { (id, entry) -> DeviceContact(id, entry.name, entry.phones, entry.emails) }
}

/** Android: menú de compartir del sistema (`ACTION_SEND` con selector). */
@Composable
actual fun rememberShareText(): (String) -> Unit {
    val context = LocalContext.current
    return remember(context) {
        { text ->
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, text)
            }
            context.startActivity(Intent.createChooser(send, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
}
