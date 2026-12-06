package com.carcheck.ui.format

import kotlinx.datetime.LocalDate
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToLong

/**
 * Number and date formatting for the two languages of the app, written in common code
 * so Android, iOS, desktop and the car screen show exactly the same text.
 */
enum class Formats(private val decimalSeparator: Char, private val groupSeparator: Char, private val months: List<String>) {
    Spanish(',', '.', listOf("ene", "feb", "mar", "abr", "may", "jun", "jul", "ago", "sept", "oct", "nov", "dic")),
    English('.', ',', listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")),
    ;

    val usesDecimalComma: Boolean get() = decimalSeparator == ','

    /** 1234.5 with 2 decimals becomes "1.234,50" in Spanish and "1,234.50" in English. */
    fun number(value: Double, decimals: Int): String {
        val factor = 10.0.pow(decimals)
        val scaled = (abs(value) * factor).roundToLong()
        val whole = (scaled / factor.toLong()).toString()
        val grouped = whole.reversed().chunked(3).joinToString(groupSeparator.toString()).reversed()
        val sign = if (value < 0 && scaled != 0L) "-" else ""
        if (decimals == 0) return sign + grouped
        val fraction = (scaled % factor.toLong()).toString().padStart(decimals, '0')
        return "$sign$grouped$decimalSeparator$fraction"
    }

    fun euro(amount: Double): String = "${number(amount, 2)} €"

    fun pricePerLiter(price: Double): String = "${number(price, 3)} €/L"

    fun liters(liters: Double): String = "${number(liters, 2)} L"

    fun km(km: Int?): String = if (km == null) "—" else "${number(km.toDouble(), 0)} km"

    fun consumption(litersPer100Km: Double): String = "${number(litersPer100Km, 1)} L/100"

    fun centsPerKm(euroPerKm: Double): String = "${number(euroPerKm * 100, 1)} c€/km"

    /** "3 dic 2026" / "Dec 3, 2026" */
    fun date(date: LocalDate): String {
        val month = months[date.month.ordinal]
        return when (this) {
            Spanish -> "${date.day} $month ${date.year}"
            English -> "$month ${date.day}, ${date.year}"
        }
    }

    /** "dic" / "Dec": the chart axis only needs the month. */
    fun shortMonth(date: LocalDate): String = months[date.month.ordinal]

    companion object {
        /** Picks the format for a language code such as "es" or "en-GB". English is the fallback. */
        fun forLanguage(language: String): Formats = if (language.lowercase().startsWith("es")) Spanish else English
    }
}
