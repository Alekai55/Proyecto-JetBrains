package com.circulo.data

import com.circulo.domain.UserProfile

/** Un contacto de la agenda del móvil, tal y como lo guarda el sistema. */
data class DeviceContact(
    val id: String,
    val name: String,
    val phones: List<String> = emptyList(),
    val emails: List<String> = emptyList(),
)

/** Teléfonos escritos de cualquier manera reducidos a una forma comparable. */
object PhoneNumbers {
    private const val SPAIN_PREFIX = "34"
    private const val SPAIN_NUMBER_LENGTH = 9

    /**
     * Deja solo los dígitos y quita el prefijo de España (`+34`, `0034` o `34` delante de un
     * número de 9 cifras). Los números de otros países conservan su prefijo con `+`.
     * Devuelve una cadena vacía si no hay dígitos.
     */
    fun normalize(raw: String): String {
        val trimmed = raw.trim()
        val international = trimmed.startsWith("+") || trimmed.startsWith("00")
        var digits = trimmed.filter(Char::isDigit)
        if (trimmed.startsWith("00")) digits = digits.drop(2)
        val isSpanish = digits.startsWith(SPAIN_PREFIX) && digits.length == SPAIN_PREFIX.length + SPAIN_NUMBER_LENGTH
        return when {
            digits.isEmpty() -> ""
            isSpanish && (international || digits.length > SPAIN_NUMBER_LENGTH) -> digits.drop(SPAIN_PREFIX.length)
            international -> "+$digits"
            else -> digits
        }
    }

    /** `true` si los dos números son el mismo una vez normalizados. */
    fun same(first: String, second: String): Boolean {
        val a = normalize(first)
        return a.isNotEmpty() && a == normalize(second)
    }
}

/**
 * Contactos de la agenda que aún no están en Círculo: los que coinciden por teléfono o por correo
 * con un contacto de Círculo no se repiten. También se quitan los duplicados de la propia agenda
 * y los que no tienen ni teléfono ni correo.
 */
fun agendaNotInCirculo(device: List<DeviceContact>, contacts: List<UserProfile>): List<DeviceContact> {
    val knownPhones = contacts.map { PhoneNumbers.normalize(it.phone) }.filter { it.isNotEmpty() }.toSet()
    val knownEmails = contacts.map { it.email.trim().lowercase() }.filter { it.isNotEmpty() }.toSet()
    return device
        .filter { it.name.isNotBlank() && (it.phones.isNotEmpty() || it.emails.isNotEmpty()) }
        .filterNot { contact ->
            contact.phones.any { PhoneNumbers.normalize(it) in knownPhones } ||
                contact.emails.any { it.trim().lowercase() in knownEmails }
        }
        .distinctBy { contact -> contact.phones.firstOrNull()?.let(PhoneNumbers::normalize) ?: contact.emails.first().lowercase() }
}
