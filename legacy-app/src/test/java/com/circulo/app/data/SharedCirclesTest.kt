package com.circulo.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SharedCirclesTest {
    private val activo = SharedCircle(id = "c1", name = "Los 4", memberIds = listOf("yo", "ana", "luis", "pablo"), activated = true)
    private val pendiente = SharedCircle(id = "c2", name = "Viaje", memberIds = listOf("yo", "ana"), activated = false)
    private val ajustes = mapOf(
        "c1" to CircleSettings(circleId = "c1", alias = "Mis 4", categories = listOf(Category.CONTACT.id, Category.HOME.id)),
        "c2" to CircleSettings(circleId = "c2", categories = Category.ALL_IDS),
    )

    @Test fun `solo los circulos activos cuentan para la privacidad y sin incluirme`() {
        val g = privacyGroups("yo", emptyList(), listOf(activo, pendiente), ajustes)
        assertEquals(1, g.size)
        assertEquals(listOf("ana", "luis", "pablo"), g[0].memberIds)
        assertEquals("Mis 4", g[0].name)
    }

    @Test fun `un circulo pendiente no comparte nada`() {
        val g = privacyGroups("yo", emptyList(), listOf(pendiente), ajustes)
        val cats = PrivacyResolver.categoriesFor("ana", g, PrivacySettings())
        assertEquals(setOf(Category.CONTACT), cats) // valor por defecto: no está en ningún círculo activo
    }

    @Test fun `compartido y excepcion - la excepcion manda`() {
        val g = privacyGroups("yo", emptyList(), listOf(activo), ajustes)
        assertTrue(PrivacyResolver.access("pablo", Category.HOME, g, PrivacySettings()).allowed)
        val p = PrivacySettings().withOverride("pablo", Category.HOME, false)
        assertFalse(PrivacyResolver.access("pablo", Category.HOME, g, p).allowed)
    }

    @Test fun `sin ajustes guardados no se muestra nada extra`() {
        val g = privacyGroups("yo", emptyList(), listOf(activo), emptyMap())
        assertFalse(PrivacyResolver.access("ana", Category.CONTACT, g, PrivacySettings()).allowed)
    }

    @Test fun `faltan miembros para activar`() {
        assertEquals(1, pendiente.missingToActivate)
        assertEquals(0, activo.missingToActivate)
    }
}
