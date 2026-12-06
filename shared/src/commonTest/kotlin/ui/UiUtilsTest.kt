package com.circulo.ui

import com.circulo.ui.util.Birthdays
import com.circulo.ui.util.indexLetterOf
import com.circulo.ui.util.initialsOf
import com.circulo.ui.util.peopleCount
import com.circulo.ui.util.sortKeyOf
import com.circulo.ui.util.urlEncode
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class UiUtilsTest {
    @Test
    fun indexLetterIgnoresAccentsAndKeepsEnye() {
        assertEquals("A", indexLetterOf("Álvaro"))
        assertEquals("Ñ", indexLetterOf("ñandú"))
        assertEquals("#", indexLetterOf("3 Hermanos"))
        assertEquals("#", indexLetterOf(""))
    }

    @Test
    fun spanishSortPutsEnyeAfterN() {
        val sorted = listOf("Oscar", "Ñoño", "Nuria", "Ángel").sortedBy(::sortKeyOf)
        assertEquals(listOf("Ángel", "Nuria", "Ñoño", "Oscar"), sorted)
    }

    @Test
    fun leapDayBirthdayFallsOnFebruary28() {
        val birthday = LocalDate(2004, 2, 29)
        assertEquals(LocalDate(2027, 2, 28), Birthdays.next(birthday, LocalDate(2026, 12, 4)))
        assertEquals(LocalDate(2028, 2, 29), Birthdays.next(birthday, LocalDate(2027, 3, 1)))
    }

    @Test
    fun birthdayTodayIsZeroDays() {
        val birthday = LocalDate(2000, 12, 4)
        assertEquals(0, Birthdays.daysUntil(birthday, LocalDate(2026, 12, 4)))
        assertEquals(27, Birthdays.nextAge(birthday, LocalDate(2026, 12, 5)))
    }

    @Test
    fun helpers() {
        assertEquals("AM", initialsOf("Alex Martín"))
        assertEquals("Calle%20Mayor%2C%201", urlEncode("Calle Mayor, 1"))
        assertEquals("%C3%91", urlEncode("Ñ"))
    }

    @Test
    fun peopleCountAgreesInNumber() {
        assertEquals("1 persona", peopleCount(1))
        assertEquals("4 personas", peopleCount(4))
    }
}
