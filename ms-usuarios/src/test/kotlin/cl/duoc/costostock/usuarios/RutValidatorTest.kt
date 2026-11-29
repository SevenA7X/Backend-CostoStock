package cl.duoc.costostock.usuarios

import cl.duoc.costostock.usuarios.util.RutValidator
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class RutValidatorTest {

    @Test
    fun `normaliza puntos, guion y mayusculas`() {
        assertEquals("76123456-0", RutValidator.normalizar("76.123.456-0"))
        assertEquals("12345678-K", RutValidator.normalizar("12.345.678-k"))
        assertEquals("1", RutValidator.normalizar("1"))
    }

    @Test
    fun `acepta RUT validos`() {
        assertTrue(RutValidator.esValido("76.123.456-0"))
        assertTrue(RutValidator.esValido("12.345.678-5"))
        assertTrue(RutValidator.esValido("77654321-7"))
    }

    @Test
    fun `rechaza RUT con digito verificador incorrecto o mal formados`() {
        assertFalse(RutValidator.esValido("76.123.456-9"))
        assertFalse(RutValidator.esValido("ABC"))
        assertFalse(RutValidator.esValido("1234567890-1"))
        assertFalse(RutValidator.esValido(""))
    }

    @Test
    fun `calcula los digitos especiales 0 y K`() {
        assertEquals("0", RutValidator.digitoVerificador("76123456"))
        assertEquals("K", RutValidator.digitoVerificador("10000013"))
    }
}
