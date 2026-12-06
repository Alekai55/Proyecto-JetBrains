package com.carcheck.domain

import kotlinx.datetime.LocalDate

/** Why a form cannot be saved. The UI turns each one into a localized message. */
enum class FormError {
    FutureDate,
    LitersMissing,
    LitersTooHigh,
    PriceMissing,
    PriceLooksLikeTotal,
    OdometerMissing,
    WashPriceInvalid,
    ModelMissing,
    PlateMissing,
    KmInvalid,
}

/** Result of validating a form: the clean value, or the first problem found. */
sealed interface Validated<out T> {
    data class Valid<T>(val value: T) : Validated<T>

    data class Invalid(val error: FormError) : Validated<Nothing>
}

/** Parses a decimal typed with a comma or a dot ("1,459" or "1.459"). Empty or invalid gives `null`. */
fun parseDecimal(text: String): Double? {
    val normalized = text.trim().replace(',', '.')
    if (!DECIMAL.matches(normalized)) return null
    return normalized.toDoubleOrNull()
}

private val DECIMAL = Regex("""^\d+(\.\d+)?$""")

/** Result of reading an odometer field: empty is allowed in some forms, garbage never. */
sealed interface KmInput {
    data object Empty : KmInput

    data object Invalid : KmInput

    data class Value(val km: Int) : KmInput
}

/** Reads an odometer value with optional thousands dots or spaces ("123.456", "123 456", "123456"). */
fun parseKm(text: String): KmInput {
    val digits = text.filterNot { it == '.' || it.isWhitespace() }
    if (digits.isEmpty()) return KmInput.Empty
    if (!digits.all { it in '0'..'9' }) return KmInput.Invalid
    return digits.toIntOrNull()?.let { KmInput.Value(it) } ?: KmInput.Invalid
}

/** A number back into an editable field: 35.5 becomes "35,5" when [decimalComma] is set. */
fun decimalToInput(value: Double?, decimalComma: Boolean = true): String {
    if (value == null) return ""
    val text = if (value == kotlin.math.floor(value)) value.toLong().toString() else value.toString()
    return if (decimalComma) text.replace('.', ',') else text
}

/** Spanish plates are written without spaces or dashes and in capitals ("8008 csk" becomes "8008CSK"). */
fun normalizePlate(plate: String): String = plate.filterNot { it.isWhitespace() || it == '-' }.uppercase()

data class RefuelForm(
    val date: LocalDate,
    val liters: String = "",
    val pricePerLiter: String = "",
    val odometerKm: String = "",
    val isFullTank: Boolean = true,
) {
    /** Live total while typing, or `null` if liters or price are not numbers yet. */
    val total: Double?
        get() {
            val liters = parseDecimal(liters) ?: return null
            val price = parseDecimal(pricePerLiter) ?: return null
            return refuelTotal(liters, price)
        }

    fun validate(today: LocalDate, id: Long = 0): Validated<Refuel> {
        if (date > today) return Validated.Invalid(FormError.FutureDate)
        val liters = parseDecimal(liters)?.takeIf { it > 0 } ?: return Validated.Invalid(FormError.LitersMissing)
        if (liters > MAX_LITERS) return Validated.Invalid(FormError.LitersTooHigh)
        val price = parseDecimal(pricePerLiter)?.takeIf { it > 0 } ?: return Validated.Invalid(FormError.PriceMissing)
        if (price > MAX_PRICE_PER_LITER) return Validated.Invalid(FormError.PriceLooksLikeTotal)
        val km = (parseKm(odometerKm) as? KmInput.Value)?.km?.takeIf { it > 0 }
            ?: return Validated.Invalid(FormError.OdometerMissing)
        return Validated.Valid(Refuel(id, date, liters, price, km, isFullTank))
    }

    companion object {
        /** No car tank is this big: almost certainly a typo. */
        const val MAX_LITERS = 200.0

        /** Above this the user probably typed the total instead of the price per litre. */
        const val MAX_PRICE_PER_LITER = 10.0

        fun from(refuel: Refuel, decimalComma: Boolean = true) = RefuelForm(
            date = refuel.date,
            liters = decimalToInput(refuel.liters, decimalComma),
            pricePerLiter = decimalToInput(refuel.pricePerLiter, decimalComma),
            odometerKm = refuel.odometerKm.toString(),
            isFullTank = refuel.isFullTank,
        )
    }
}

data class WashForm(
    val date: LocalDate,
    val type: WashType = WashType.Exterior,
    val place: WashPlace = WashPlace.Tunnel,
    val price: String = "",
    val notes: String = "",
) {
    fun validate(today: LocalDate, id: Long = 0): Validated<Wash> {
        if (date > today) return Validated.Invalid(FormError.FutureDate)
        val price = if (price.isBlank()) null else parseDecimal(price) ?: return Validated.Invalid(FormError.WashPriceInvalid)
        return Validated.Valid(Wash(id, date, type, place, price, notes.trim().ifEmpty { null }))
    }

    companion object {
        fun from(wash: Wash, decimalComma: Boolean = true) = WashForm(
            date = wash.date,
            type = wash.type,
            place = wash.place,
            price = decimalToInput(wash.price, decimalComma),
            notes = wash.notes.orEmpty(),
        )
    }
}

data class VehicleForm(val model: String = "", val plate: String = "", val currentKm: String = "") {
    fun validate(): Validated<Vehicle> {
        val model = model.trim()
        val plate = normalizePlate(plate)
        val km = parseKm(currentKm)
        return when {
            model.isEmpty() -> Validated.Invalid(FormError.ModelMissing)
            plate.isEmpty() -> Validated.Invalid(FormError.PlateMissing)
            km is KmInput.Invalid -> Validated.Invalid(FormError.KmInvalid)
            else -> Validated.Valid(Vehicle(plate, model, (km as? KmInput.Value)?.km))
        }
    }

    companion object {
        fun from(vehicle: Vehicle) = VehicleForm(vehicle.model, vehicle.plate, vehicle.currentKm?.toString().orEmpty())
    }
}
