package com.circulo.ui

import com.circulo.ui.util.GENERIC_ERROR
import com.circulo.ui.util.friendlyError
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerializationException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ErrorsTest {
    @Test
    fun appMessagesAreShownAsTheyAre() {
        assertEquals("Ese es tu propio código", friendlyError(IllegalArgumentException("Ese es tu propio código")))
        assertEquals("Ya es tu contacto", friendlyError(IllegalStateException("Ya es tu contacto")))
    }

    @Test
    fun technicalDetailsAreNeverShown() {
        assertEquals(GENERIC_ERROR, friendlyError(SerializationException("Field 'uid' is required for type UserProfile")))
        assertEquals(GENERIC_ERROR, friendlyError(RuntimeException("java.net.SocketTimeoutException: timeout")))
        assertEquals(GENERIC_ERROR, friendlyError(IllegalStateException("")))
    }

    @Test
    fun cancellingIsNotAnError() {
        assertNull(friendlyError(CancellationException("left the screen")))
    }
}
