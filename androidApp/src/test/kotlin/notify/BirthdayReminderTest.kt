package com.circulo.android.notify

import com.circulo.domain.UserProfile
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class BirthdayReminderTest {
    private fun person(uid: String, birthday: String) = UserProfile(uid = uid, firstName = uid, birthday = birthday)

    @Test
    fun onlyTodaysBirthdaysWithTheirAge() {
        val contacts = listOf(person("mama", "1972-05-21"), person("lucia", "2004-12-19"), person("sin", ""))
        val today = birthdaysToday(contacts, LocalDate(2026, 5, 21))

        assertEquals(listOf("mama"), today.map { it.person.uid })
        assertEquals("Hoy cumple 54 años.", birthdayText(today.single()))
    }

    @Test
    fun leapDayIsCelebratedOnThe28thInCommonYears() {
        val contacts = listOf(person("bisiesto", "2000-02-29"))

        assertEquals(listOf("bisiesto"), birthdaysToday(contacts, LocalDate(2027, 2, 28)).map { it.person.uid })
        assertEquals(emptyList<BirthdayToday>(), birthdaysToday(contacts, LocalDate(2028, 2, 28)))
    }
}
