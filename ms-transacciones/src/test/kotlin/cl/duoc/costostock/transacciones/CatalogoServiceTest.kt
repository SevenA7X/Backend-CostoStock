package cl.duoc.costostock.transacciones

import cl.duoc.costostock.transacciones.dto.EstadoLote
import cl.duoc.costostock.transacciones.repository.LoteOfertaRepository
import cl.duoc.costostock.transacciones.service.CatalogoService
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Test
import java.time.LocalDateTime
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CatalogoServiceTest {

    private val lotes = mockk<LoteOfertaRepository>()
    private val service = CatalogoService(lotes)
    private val ahora = LocalDateTime.now()

    @Test
    fun `sin ubicacion muestra los lotes vigentes y oculta los caducados`() {
        every { lotes.findByActivoTrueAndStockGreaterThan(0) } returns listOf(
            Datos.lote(id = 1),
            Datos.lote(id = 2, fechaCaducidad = ahora.minusHours(1))   // caducado
        )

        val catalogo = service.obtenerCatalogo(null, null, 30.0, ahora)

        assertEquals(listOf(1L), catalogo.map { it.id })
        assertNull(catalogo.first().distanciaKm)
        assertEquals(3300, catalogo.first().precioOferta)
        assertEquals(EstadoLote.OFERTA_ACTIVA, catalogo.first().estado)
    }

    @Test
    fun `RF-10 al vencer la oferta el precio vuelve al normal`() {
        every { lotes.findByActivoTrueAndStockGreaterThan(0) } returns listOf(Datos.lote(finOferta = ahora.minusMinutes(5)))

        val lote = service.obtenerCatalogo(null, null, 30.0, ahora).single()

        assertEquals(EstadoLote.PRECIO_NORMAL, lote.estado)
        assertEquals(5990, lote.precioOferta)
    }

    @Test
    fun `RF-08 filtra por radio y ordena por distancia`() {
        every { lotes.findByActivoTrueAndStockGreaterThan(0) } returns listOf(
            Datos.lote(id = 1, lat = -33.0150, lon = -71.5400),   // Viña del Mar (~9 km)
            Datos.lote(id = 2, lat = -33.0458, lon = -71.6197),   // Valparaíso (0 km)
            Datos.lote(id = 3, lat = -33.4489, lon = -70.6693)    // Santiago (~99 km)
        )

        val cerca = service.obtenerCatalogo(-33.0458, -71.6197, 15.0, ahora)
        assertEquals(listOf(2L, 1L), cerca.map { it.id })
        assertEquals(0.0, cerca.first().distanciaKm)

        assertEquals(1, service.obtenerCatalogo(-33.0458, -71.6197, 5.0, ahora).size)
    }
}
