package com.circulo.data

import com.circulo.domain.UserProfile
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DeviceContactsTest {
    @Test
    fun spanishNumbersLoseThePrefix() {
        assertEquals("600111222", PhoneNumbers.normalize("600 11 12 22"))
        assertEquals("600111222", PhoneNumbers.normalize("+34 600-111-222"))
        assertEquals("600111222", PhoneNumbers.normalize("0034 600 111 222"))
        assertEquals("600111222", PhoneNumbers.normalize("34600111222"))
        assertEquals("600111222", PhoneNumbers.normalize("(600) 111.222"))
    }

    @Test
    fun foreignNumbersKeepTheirPrefix() {
        assertEquals("+447700900123", PhoneNumbers.normalize("+44 7700 900123"))
        assertEquals("+447700900123", PhoneNumbers.normalize("0044 7700 900123"))
        assertEquals("", PhoneNumbers.normalize("sin número"))
    }

    @Test
    fun sameComparesNormalizedNumbers() {
        assertTrue(PhoneNumbers.same("+34 600 111 222", "600111222"))
        assertFalse(PhoneNumbers.same("600111222", "600111223"))
        assertFalse(PhoneNumbers.same("", ""))
    }

    @Test
    fun agendaSkipsPeopleAlreadyInCirculo() {
        val contacts = listOf(
            UserProfile(uid = "ana", firstName = "Ana", phone = "600 000 003"),
            UserProfile(uid = "luis", firstName = "Luis", email = "Luis@Example.com"),
        )
        val device = listOf(
            DeviceContact("1", "Ana Ruiz", phones = listOf("+34 600000003")),
            DeviceContact("2", "Luis G.", emails = listOf("luis@example.com ")),
            DeviceContact("3", "Marta", phones = listOf("611 222 333")),
            DeviceContact("4", "Marta (móvil)", phones = listOf("+34611222333")),
            DeviceContact("5", "Sin datos"),
        )
        assertEquals(listOf("3"), agendaNotInCirculo(device, contacts).map { it.id })
    }
}
