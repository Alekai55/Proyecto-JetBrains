package com.circulo.ui

import com.circulo.ui.components.GeoPoint
import com.circulo.ui.components.locationMessage
import com.circulo.ui.components.mapsLink
import kotlin.test.Test
import kotlin.test.assertEquals

class LocationTest {
    @Test
    fun linkUsesFiveDecimals() {
        assertEquals("https://maps.google.com/?q=40.41678,-3.70379", mapsLink(GeoPoint(40.416775, -3.703790)))
    }

    @Test
    fun negativeSmallValuesKeepTheirSign() {
        assertEquals("https://maps.google.com/?q=-0.50000,0.00001", mapsLink(GeoPoint(-0.5, 0.00001)))
    }

    @Test
    fun messageSaysWhereIAm() {
        assertEquals("Estoy aquí: https://maps.google.com/?q=1.00000,2.00000", locationMessage(GeoPoint(1.0, 2.0)))
    }
}
