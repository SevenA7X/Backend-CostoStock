package cl.duoc.costostock.transacciones

import cl.duoc.costostock.transacciones.dto.VoucherRequest
import cl.duoc.costostock.transacciones.repository.LoteOfertaRepository
import cl.duoc.costostock.transacciones.repository.VoucherRepository
import cl.duoc.costostock.transacciones.service.CatalogoService
import cl.duoc.costostock.transacciones.service.VoucherService
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// Prueba de integración: Spring + H2 en memoria + datos iniciales, sin simulaciones
@SpringBootTest(properties = ["spring.datasource.url=jdbc:h2:mem:transacciones_test;DB_CLOSE_DELAY=-1"])
class MsTransaccionesApplicationTests {

    @Autowired lateinit var lotes: LoteOfertaRepository
    @Autowired lateinit var vouchers: VoucherRepository
    @Autowired lateinit var catalogo: CatalogoService
    @Autowired lateinit var voucherService: VoucherService

    @Test
    fun `datos iniciales, catalogo y compra de punta a punta`() {
        assertEquals(5L, lotes.count())
        assertEquals(3L, vouchers.count())
        assertEquals(5, catalogo.obtenerCatalogo(null, null, 30.0).size)

        val arroz = lotes.findAll().first { it.nombre.startsWith("Arroz") }
        val stockAntes = arroz.stock
        val voucher = voucherService.generar(
            VoucherRequest(idLote = arroz.id!!, compradorNombre = "Prueba", compradorEmail = "prueba@duocuc.cl", cantidadUnidades = 2)
        )
        assertTrue(voucher.codigoQr.startsWith("CS-"))
        assertEquals(stockAntes - 2, lotes.findById(arroz.id!!).get().stock)

        val entregado = voucherService.validarYEntregar(voucher.codigoQr, arroz.idProveedor)
        assertEquals("ENTREGADO", entregado.estado)

        val metricas = voucherService.metricas(1)
        assertTrue(metricas.unidadesVendidas >= 2)
    }
}
