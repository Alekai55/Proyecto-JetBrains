package com.carcheck.domain

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class FormsTest {
    private val today = LocalDate(2026, 12, 6)

    private fun RefuelForm.error() = (validate(today) as Validated.Invalid).error

    @Test
    fun decimalsAcceptCommaOrDot() {
        assertEquals(1.459, parseDecimal("1,459"))
        assertEquals(1.459, parseDecimal(" 1.459 "))
        assertEquals(null, parseDecimal("1,4,5"))
        assertEquals(null, parseDecimal(""))
    }

    @Test
    fun odometerAcceptsThousandsSeparators() {
        assertEquals(KmInput.Value(123456), parseKm("123.456"))
        assertEquals(KmInput.Value(123456), parseKm("123 456"))
        assertEquals(KmInput.Empty, parseKm(" "))
        assertEquals(KmInput.Invalid, parseKm("12a"))
    }

    @Test
    fun validRefuel() {
        val form = RefuelForm(today, liters = "35,5", pricePerLiter = "1,459", odometerKm = "185.000")
        val refuel = assertIs<Validated.Valid<Refuel>>(form.validate(today)).value
        assertEquals(35.5, refuel.liters)
        assertEquals(185_000, refuel.odometerKm)
        assertEquals(51.79, form.total)
    }

    @Test
    fun refuelErrorsAreSpecific() {
        val ok = RefuelForm(today, liters = "35", pricePerLiter = "1,5", odometerKm = "1000")
        assertEquals(FormError.FutureDate, ok.copy(date = LocalDate(2026, 12, 7)).error())
        assertEquals(FormError.LitersMissing, ok.copy(liters = "").error())
        assertEquals(FormError.LitersTooHigh, ok.copy(liters = "250").error())
        assertEquals(FormError.PriceMissing, ok.copy(pricePerLiter = "0").error())
        assertEquals(FormError.PriceLooksLikeTotal, ok.copy(pricePerLiter = "52,30").error())
        assertEquals(FormError.OdometerMissing, ok.copy(odometerKm = "").error())
    }

    @Test
    fun washPriceIsOptionalAndNotesAreTrimmed() {
        val wash = assertIs<Validated.Valid<Wash>>(WashForm(today, notes = "  wax ").validate(today)).value
        assertEquals(null, wash.price)
        assertEquals("wax", wash.notes)
        assertEquals(Validated.Invalid(FormError.WashPriceInvalid), WashForm(today, price = "six").validate(today))
    }

    @Test
    fun vehiclePlateIsNormalized() {
        val vehicle = assertIs<Validated.Valid<Vehicle>>(VehicleForm("Lacetti", "8008 csk", "").validate()).value
        assertEquals("8008CSK", vehicle.plate)
        assertEquals(null, vehicle.currentKm)
        assertEquals(Validated.Invalid(FormError.KmInvalid), VehicleForm("Lacetti", "8008CSK", "lots").validate())
    }

    @Test
    fun editingShowsDecimalsInTheUsersStyle() {
        val refuel = Refuel(1, today, 35.5, 1.459, 1000, true)
        assertEquals("35,5", RefuelForm.from(refuel).liters)
        assertEquals("1.459", RefuelForm.from(refuel, decimalComma = false).pricePerLiter)
        assertEquals("40", decimalToInput(40.0))
    }
}
