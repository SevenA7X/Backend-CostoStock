package cl.duoc.costostock.transacciones

import cl.duoc.costostock.transacciones.exception.ApiException
import cl.duoc.costostock.transacciones.util.Fechas
import cl.duoc.costostock.transacciones.util.FotoValidator
import cl.duoc.costostock.transacciones.util.Geo
import cl.duoc.costostock.transacciones.util.Pesos
import cl.duoc.costostock.transacciones.util.Precios
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.time.LocalDate
import java.util.Base64
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CalculosTest {

    @Test
    fun `RF-06 la comision del 10 por ciento se suma al monto liquido`() {
        val d = Precios.desglose(5000)
        assertEquals(500, d.comisionCostoStock)
        assertEquals(5500, d.precioOferta)
        assertEquals(167, Precios.desglose(1666).comisionCostoStock)   // se redondea
    }

    @Test
    fun `comision de servicio del 5 por ciento igual que la app`() {
        assertEquals(500, Precios.comisionServicio(10000))
        assertEquals(49, Precios.comisionServicio(999))               // se trunca como (x * 0.05).toInt()
    }

    @Test
    fun `arboles equivalentes y redondeo`() {
        assertEquals(2, Precios.arbolesEquivalentes(42.0))
        assertEquals(0, Precios.arbolesEquivalentes(5.0))
        assertEquals(1.235, Precios.redondear(1.23456))
        assertEquals(1.2, Precios.redondear(1.2345, 1))
    }

    @Test
    fun `RF-08 distancia de Haversine`() {
        assertEquals(0.0, Geo.distanciaKm(-33.0, -71.0, -33.0, -71.0))
        // Valparaíso -> Santiago: ~ 98 km en línea recta
        val km = Geo.distanciaKm(-33.0458, -71.6197, -33.4489, -70.6693)
        assertTrue(km in 95.0..105.0, "distancia calculada: $km")
    }

    @Test
    fun `acepta fechas dd-MM-yyyy e ISO y rechaza las invalidas`() {
        assertEquals(LocalDate.of(2027, 3, 31), Fechas.parsear("31/03/2027"))
        assertEquals(LocalDate.of(2027, 3, 31), Fechas.parsear("2027-03-31"))
        assertNull(Fechas.parsear("31/02/2027"))
        assertNull(Fechas.parsear("mañana"))
    }

    @Test
    fun `convierte cantidades de Open Food Facts a kilos`() {
        assertEquals(1.0, Pesos.aKilos("1 kg"))
        assertEquals(0.5, Pesos.aKilos("500 g"))
        assertEquals(1.98, Pesos.aKilos("6 x 330 ml"))
        assertEquals(1.5, Pesos.aKilos("1,5 L"))
        assertEquals(0.33, Pesos.aKilos("33 cl"))
        assertEquals(0.0, Pesos.aKilos("250 mg"))
        assertNull(Pesos.aKilos("sin unidad"))
        assertNull(Pesos.aKilos(null))
        assertNull(Pesos.aKilos(" "))
    }

    @Test
    fun `valida la foto nativa`() {
        val foto = FotoValidator.validar("data:image/jpeg;base64," + Datos.FOTO_JPEG)
        assertEquals("image/jpeg", foto.contentType)
        assertEquals(Datos.FOTO_JPEG, foto.base64)

        val png = Base64.getEncoder().encodeToString(byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A))
        assertEquals("image/png", FotoValidator.validar(png).contentType)

        val texto = Base64.getEncoder().encodeToString("no soy foto".toByteArray())
        assertThrows<ApiException> { FotoValidator.validar(texto) }
        assertThrows<ApiException> { FotoValidator.validar("%%%") }
        val grande = Base64.getEncoder().encodeToString(ByteArray(FotoValidator.MAX_BYTES + 1))
        assertThrows<ApiException> { FotoValidator.validar(grande) }
    }
}
