package com.circulo.app.data

import com.circulo.app.ui.contacts.letterOf
import org.junit.Assert.assertEquals
import org.junit.Test

class LetterIndexTest {
    @Test fun `tildes y mayusculas`() {
        assertEquals("A", letterOf("álvaro"))
        assertEquals("E", letterOf("Élia"))
        assertEquals("U", letterOf("Úrsula"))
    }

    @Test fun `la enie es su propia letra`() {
        assertEquals("Ñ", letterOf("ñoño"))
        assertEquals("N", letterOf("Nacho"))
    }

    @Test fun `numeros, emojis y vacios van a almohadilla`() {
        assertEquals("#", letterOf("2Pac"))
        assertEquals("#", letterOf("😀 Ana"))
        assertEquals("#", letterOf("  "))
    }
}
