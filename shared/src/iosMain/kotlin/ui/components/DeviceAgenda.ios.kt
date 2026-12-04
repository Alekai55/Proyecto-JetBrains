package com.circulo.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.circulo.data.DeviceContact
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import platform.Contacts.CNAuthorizationStatusAuthorized
import platform.Contacts.CNAuthorizationStatusLimited
import platform.Contacts.CNContact
import platform.Contacts.CNContactEmailAddressesKey
import platform.Contacts.CNContactFamilyNameKey
import platform.Contacts.CNContactFetchRequest
import platform.Contacts.CNContactGivenNameKey
import platform.Contacts.CNContactIdentifierKey
import platform.Contacts.CNContactPhoneNumbersKey
import platform.Contacts.CNContactStore
import platform.Contacts.CNEntityType
import platform.Contacts.CNLabeledValue
import platform.Contacts.CNPhoneNumber
import platform.UIKit.UIActivityViewController
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

/** iOS: agenda con `CNContactStore`. Solo se lee; nunca se escribe ni se sube. */
@Composable
actual fun rememberDeviceContacts(): DeviceContactsState {
    val scope = rememberCoroutineScope()
    val state = remember { IosDeviceContacts(scope) }
    LaunchedEffect(state) { if (state.hasAccess) state.load() }
    return state
}

private class IosDeviceContacts(private val scope: CoroutineScope) : DeviceContactsState {
    private val store = CNContactStore()

    override val isAvailable = true

    override var hasAccess by mutableStateOf(isAuthorized())
        private set

    override var contacts by mutableStateOf(emptyList<DeviceContact>())
        private set

    override fun requestAccess() {
        if (hasAccess) {
            load()
            return
        }
        store.requestAccessForEntityType(CNEntityType.CNEntityTypeContacts) { granted, _ ->
            dispatch_async(dispatch_get_main_queue()) {
                hasAccess = granted
                if (granted) load()
            }
        }
    }

    fun load() {
        scope.launch {
            contacts = withContext(Dispatchers.Default) { readAll() }
        }
    }

    @OptIn(ExperimentalForeignApi::class)
    private fun readAll(): List<DeviceContact> {
        val keys = listOf(
            CNContactIdentifierKey,
            CNContactGivenNameKey,
            CNContactFamilyNameKey,
            CNContactPhoneNumbersKey,
            CNContactEmailAddressesKey,
        )
        val request = CNContactFetchRequest(keysToFetch = keys)
        val result = mutableListOf<DeviceContact>()
        store.enumerateContactsWithFetchRequest(request, error = null) { contact, _ ->
            contact?.toDeviceContact()?.let(result::add)
        }
        return result.sortedBy { it.name.lowercase() }
    }

    private fun isAuthorized(): Boolean {
        val status = CNContactStore.authorizationStatusForEntityType(CNEntityType.CNEntityTypeContacts)
        return status == CNAuthorizationStatusAuthorized || status == CNAuthorizationStatusLimited
    }
}

private fun CNContact.toDeviceContact(): DeviceContact? {
    val name = "$givenName $familyName".trim()
    val phones = phoneNumbers.mapNotNull { ((it as? CNLabeledValue)?.value as? CNPhoneNumber)?.stringValue }
    val emails = emailAddresses.mapNotNull { (it as? CNLabeledValue)?.value?.toString() }
    if (name.isBlank() && phones.isEmpty()) return null
    return DeviceContact(id = identifier, name = name.ifBlank { phones.first() }, phones = phones, emails = emails)
}

/** iOS: hoja de compartir del sistema (`UIActivityViewController`). */
@Composable
actual fun rememberShareText(): (String) -> Unit = remember {
    { text: String ->
        val sheet = UIActivityViewController(activityItems = listOf(text), applicationActivities = null)
        topViewController()?.presentViewController(sheet, animated = true, completion = null)
    }
}
