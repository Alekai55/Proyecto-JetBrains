package com.circulo.ui.util

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.todayIn
import kotlin.time.Clock

private val MonthNames = listOf(
    "enero", "febrero", "marzo", "abril", "mayo", "junio",
    "julio", "agosto", "septiembre", "octubre", "noviembre", "diciembre",
)

private val WeekdayNames = listOf("lunes", "martes", "miércoles", "jueves", "viernes", "sábado", "domingo")

/** Fechas en español sin depender de `java.time`, para que funcionen igual en Android e iOS. */
object Dates {
    fun today(): LocalDate = Clock.System.todayIn(TimeZone.currentSystemDefault())

    fun parse(iso: String): LocalDate? = runCatching { LocalDate.parse(iso) }.getOrNull()

    /** "14 de marzo". */
    fun pretty(date: LocalDate): String = "${date.day} de ${MonthNames[date.month.ordinal]}"

    /** "Hoy", "Ayer" o "Lunes 1 de diciembre". */
    fun dayLabel(date: LocalDate, today: LocalDate = today()): String = when (date.daysUntil(today)) {
        0 -> "Hoy"
        1 -> "Ayer"
        else -> "${WeekdayNames[date.dayOfWeek.ordinal]} ${pretty(date)}".replaceFirstChar { it.uppercase() }
    }
}

/** Cálculos de cumpleaños. Quien nació el 29 de febrero lo celebra el 28 en los años no bisiestos. */
object Birthdays {
    fun next(birthday: LocalDate, today: LocalDate): LocalDate {
        val thisYear = birthday.inYear(today.year)
        return if (thisYear < today) birthday.inYear(today.year + 1) else thisYear
    }

    fun daysUntil(birthday: LocalDate, today: LocalDate): Int = today.daysUntil(next(birthday, today))

    /** Años que cumple en su próximo cumpleaños. */
    fun nextAge(birthday: LocalDate, today: LocalDate): Int = next(birthday, today).year - birthday.year

    fun countdown(days: Int): String = when (days) {
        0 -> "Es hoy"
        1 -> "Mañana"
        else -> "En $days días"
    }

    private fun LocalDate.inYear(year: Int): LocalDate =
        runCatching { LocalDate(year, month, day) }.getOrElse { LocalDate(year, month, day - 1) }
}
