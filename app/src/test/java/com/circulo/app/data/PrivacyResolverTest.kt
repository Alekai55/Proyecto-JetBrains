package com.circulo.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PrivacyResolverTest {
    private val amigos = ContactGroup(
        id = "g1", name = "Los 4", memberIds = listOf("ana", "luis", "pablo", "marta"),
        categories = (Category.entries - Category.PARTNER).map { it.id },
    )
    private val familia = ContactGroup(id = "g2", name = "Familia", memberIds = listOf("mama"), categories = Category.ALL_IDS)
    private val trabajo = ContactGroup(
        id = "g3", name = "Trabajo", memberIds = listOf("luis", "jefe"),
        categories = listOf(Category.CONTACT.id, Category.WORK.id),
    )
    private val groups = listOf(amigos, familia, trabajo)

    @Test fun `ejemplo del usuario - el circulo oculta pareja pero Pablo tiene excepcion`() {
        val privacy = PrivacySettings().withOverride("pablo", Category.PARTNER, true)
        assertTrue(PrivacyResolver.access("pablo", Category.PARTNER, groups, privacy).allowed)
        assertFalse(PrivacyResolver.access("ana", Category.PARTNER, groups, privacy).allowed)
    }

    @Test fun `varios circulos - gana el mas generoso`() {
        // Luis está en "Los 4" (ve Hogar) y en "Trabajo" (no ve Hogar) → lo ve
        val a = PrivacyResolver.access("luis", Category.HOME, groups, PrivacySettings())
        assertTrue(a.allowed)
        assertEquals(listOf(amigos), (a.source as AccessSource.Circles).groups)
    }

    @Test fun `la excepcion de denegar gana a los circulos`() {
        val privacy = PrivacySettings().withOverride("mama", Category.HOME, false)
        assertFalse(PrivacyResolver.access("mama", Category.HOME, groups, privacy).allowed)
    }

    @Test fun `sin circulo usa el valor por defecto - solo Contacto`() {
        val cats = PrivacyResolver.categoriesFor("desconocido", groups, PrivacySettings())
        assertEquals(setOf(Category.CONTACT), cats)
    }

    @Test fun `quitar la excepcion vuelve a heredar`() {
        val p = PrivacySettings().withOverride("pablo", Category.PARTNER, true).withOverride("pablo", Category.PARTNER, null)
        assertTrue(p.overrides.isEmpty())
        assertFalse(PrivacyResolver.access("pablo", Category.PARTNER, groups, p).allowed)
    }

    @Test fun `lectores por categoria`() {
        val r = PrivacyResolver.readers(listOf("ana", "jefe", "mama", "suelto"), groups, PrivacySettings())
        assertEquals(listOf("mama"), r[Category.PARTNER])
        assertEquals(listOf("ana", "jefe", "mama", "suelto"), r[Category.CONTACT])
        assertEquals(listOf("ana", "mama"), r[Category.HOME])
    }

    @Test fun `vista previa oculta los datos no permitidos`() {
        val me = UserProfile(firstName = "Ale", phone = "600", homeAddress = "Calle 1", partnerName = "Sara", status = "Hola")
        val v = me.visibleTo(setOf(Category.CONTACT))
        assertEquals("600", v.phone)
        assertEquals("", v.homeAddress)
        assertEquals("", v.partnerName)
        assertEquals("Hola", v.status)
    }
}
