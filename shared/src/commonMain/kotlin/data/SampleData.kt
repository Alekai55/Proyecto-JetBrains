package com.carcheck.data

import com.carcheck.domain.Garage
import com.carcheck.domain.Refuel
import com.carcheck.domain.Vehicle
import com.carcheck.domain.Wash
import com.carcheck.domain.WashPlace
import com.carcheck.domain.WashType
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus

/**
 * Half a year of realistic history for a first look at the app (and for screenshots and judges).
 * Dates are relative to [today], so the stats always look current.
 */
object SampleData {
    fun garage(today: LocalDate): Garage {
        fun daysAgo(days: Int) = today.minus(DatePeriod(days = days))
        // (days ago, liters, €/L, odometer, full tank)
        val refuels = listOf(
            RefuelRow(178, 42.10, 1.519, 182_140, true),
            RefuelRow(159, 39.80, 1.535, 182_700, true),
            RefuelRow(141, 20.00, 1.549, 183_010, false),
            RefuelRow(132, 24.30, 1.529, 183_290, true),
            RefuelRow(113, 41.60, 1.489, 183_880, true),
            RefuelRow(95, 40.20, 1.475, 184_440, true),
            RefuelRow(76, 43.90, 1.499, 185_050, true),
            RefuelRow(58, 38.70, 1.512, 185_590, true),
            RefuelRow(41, 25.00, 1.465, 185_940, false),
            RefuelRow(33, 17.40, 1.459, 186_170, true),
            RefuelRow(16, 40.80, 1.449, 186_740, true),
            RefuelRow(3, 39.50, 1.439, 187_290, true),
        ).mapIndexed { index, row ->
            Refuel(index + 1L, daysAgo(row.daysAgo), row.liters, row.price, row.odometer, row.full)
        }
        val washes = listOf(
            Wash(101, daysAgo(150), WashType.Full, WashPlace.Hand, 25.0),
            Wash(102, daysAgo(104), WashType.Exterior, WashPlace.Tunnel, 8.5),
            Wash(103, daysAgo(61), WashType.Exterior, WashPlace.SelfService, 4.0),
            Wash(104, daysAgo(37), WashType.Interior, WashPlace.SelfService, 3.0),
            Wash(105, daysAgo(9), WashType.Exterior, WashPlace.Tunnel, 8.5),
        )
        return Garage(Vehicle(plate = "1234KMP", model = "Daewoo Lacetti", currentKm = 187_290), refuels, washes, lastBackup = daysAgo(5))
    }

    private data class RefuelRow(val daysAgo: Int, val liters: Double, val price: Double, val odometer: Int, val full: Boolean)
}
