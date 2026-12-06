package com.carcheck.ui

import com.carcheck.ui.format.Formats
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class FormatsTest {
    @Test
    fun spanishNumbers() {
        assertEquals("1.234,50 €", Formats.Spanish.euro(1234.5))
        assertEquals("1,459 €/L", Formats.Spanish.pricePerLiter(1.459))
        assertEquals("123.456 km", Formats.Spanish.km(123_456))
        assertEquals("6,3 L/100", Formats.Spanish.consumption(6.25))
    }

    @Test
    fun englishNumbers() {
        assertEquals("1,234.50 €", Formats.English.euro(1234.5))
        assertEquals("—", Formats.English.km(null))
        assertEquals("9.0 c€/km", Formats.English.centsPerKm(0.09))
    }

    @Test
    fun dates() {
        assertEquals("3 dic 2026", Formats.Spanish.date(LocalDate(2026, 12, 3)))
        assertEquals("Dec 3, 2026", Formats.English.date(LocalDate(2026, 12, 3)))
    }

    @Test
    fun languagePicksTheFormat() {
        assertEquals(Formats.Spanish, Formats.forLanguage("es"))
        assertEquals(Formats.English, Formats.forLanguage("de"))
    }
}
