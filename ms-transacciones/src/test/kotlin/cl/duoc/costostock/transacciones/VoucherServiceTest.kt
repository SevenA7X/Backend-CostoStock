package cl.duoc.costostock.transacciones

import cl.duoc.costostock.transacciones.dto.VoucherRequest
import cl.duoc.costostock.transacciones.exception.ApiException
import cl.duoc.costostock.transacciones.model.CategoriaProducto
import cl.duoc.costostock.transacciones.model.EstadoVoucher
import cl.duoc.costostock.transacciones.model.Voucher
import cl.duoc.costostock.transacciones.repository.LoteOfertaRepository
import cl.duoc.costostock.transacciones.repository.VoucherRepository
import cl.duoc.costostock.transacciones.service.VoucherService
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.http.HttpStatus
import java.time.LocalDateTime
import java.util.Optional
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class VoucherServiceTest {

    private val vouchers = mockk<VoucherRepository>()
    private val lotes = mockk<LoteOfertaRepository>()
    private val service = VoucherService(vouchers, lotes)

    private fun solicitud(cantidad: Int = 2, email: String = "Ana@Correo.cl") =
        VoucherRequest(idLote = 1, idTransaccionPago = "RES-2026-9912", compradorNombre = "Ana",
            compradorEmail = email, compradorTelefono = "912345678", cantidadUnidades = cantidad)

    private fun prepararGuardado(): io.mockk.CapturingSlot<Voucher> {
        val guardado = slot<Voucher>()
        every { vouchers.existsByCodigoQr(any()) } returns false
        every { vouchers.save(capture(guardado)) } answers { guardado.captured.apply { id = 77 } }
        return guardado
    }

    @Test
    fun `genera el voucher con montos del servidor y descuenta stock`() {
        val lote = Datos.lote(stock = 10)
        every { lotes.findById(1) } returns Optional.of(lote)
        every { lotes.save(lote) } returns lote
        val guardado = prepararGuardado()

        val r = service.generar(solicitud())

        assertEquals(77L, r.id)
        assertTrue(r.codigoQr.startsWith("CS-") && r.codigoQr.length == 11)
        assertEquals(6600, r.subtotal)                 // 3300 x 2
        assertEquals(330, r.comisionServicio)          // 5 %
        assertEquals(6930, r.montoTotalPagado)
        assertEquals(2.4, r.kgCo2Evitado)              // 1.2 kg x 2
        assertEquals("PENDIENTE", r.estado)
        assertEquals("ana@correo.cl", r.compradorEmail)
        assertEquals(1L, r.idProveedor)                // se toma del lote, no del cliente
        assertEquals(8, lote.stock)
        assertEquals(6000, guardado.captured.montoLiquidoProveedor)
    }

    @Test
    fun `al vencer la oferta se cobra el precio normal y las bebidas alcoholicas exigen mayoria de edad`() {
        val lote = Datos.lote(categoria = CategoriaProducto.BEBIDAS_ALCOHOLICAS, finOferta = LocalDateTime.now().minusHours(1))
        every { lotes.findById(1) } returns Optional.of(lote)
        every { lotes.save(lote) } returns lote
        prepararGuardado()

        val r = service.generar(solicitud(cantidad = 1).copy(idTransaccionPago = ""))

        assertEquals(5990, r.precioUnitario)
        assertTrue(r.requiereVerificacionMayorEdad)
        assertTrue(r.idTransaccionPago.startsWith("TX-"))
    }

    @Test
    fun `valida los datos del comprador`() {
        fun mensaje(req: VoucherRequest) = assertThrows<ApiException> { service.generar(req) }.message!!
        assertTrue(mensaje(solicitud().copy(idLote = 0)).contains("idLote"))
        assertTrue(mensaje(solicitud().copy(compradorNombre = "")).contains("nombre"))
        assertTrue(mensaje(solicitud(email = "correo-malo")).contains("correo"))
        assertTrue(mensaje(solicitud(cantidad = 0)).contains("cantidad"))
    }

    @Test
    fun `no vende lotes inexistentes, retirados, caducados o sin stock`() {
        every { lotes.findById(1) } returns Optional.empty()
        assertEquals(HttpStatus.NOT_FOUND, assertThrows<ApiException> { service.generar(solicitud()) }.status)

        every { lotes.findById(1) } returns Optional.of(Datos.lote(activo = false))
        assertEquals(HttpStatus.CONFLICT, assertThrows<ApiException> { service.generar(solicitud()) }.status)

        every { lotes.findById(1) } returns Optional.of(Datos.lote(fechaCaducidad = LocalDateTime.now().minusDays(1)))
        assertEquals(HttpStatus.CONFLICT, assertThrows<ApiException> { service.generar(solicitud()) }.status)

        every { lotes.findById(1) } returns Optional.of(Datos.lote(stock = 1))
        val e = assertThrows<ApiException> { service.generar(solicitud(cantidad = 3)) }
        assertTrue(e.message!!.contains("quedan 1"))
    }

    @Test
    fun `RF-16 valida el QR y lo marca como entregado`() {
        val v = Datos.voucher()
        every { vouchers.findByCodigoQr("CS-TEST0001") } returns v
        every { vouchers.save(v) } returns v

        val r = service.validarYEntregar(" CS-TEST0001 ", 1)

        assertEquals("ENTREGADO", r.estado)
        assertNotNull(r.fechaEntrega)
    }

    @Test
    fun `rechaza QR inexistente, de otro comercio, entregado o cancelado`() {
        every { vouchers.findByCodigoQr("NO-EXISTE") } returns null
        assertEquals(HttpStatus.NOT_FOUND, assertThrows<ApiException> { service.validarYEntregar("NO-EXISTE", 1) }.status)

        every { vouchers.findByCodigoQr("A") } returns Datos.voucher(idProveedor = 2)
        assertEquals(HttpStatus.BAD_REQUEST, assertThrows<ApiException> { service.validarYEntregar("A", 1) }.status)

        every { vouchers.findByCodigoQr("B") } returns Datos.voucher(estado = EstadoVoucher.ENTREGADO)
        assertEquals(HttpStatus.CONFLICT, assertThrows<ApiException> { service.validarYEntregar("B", 1) }.status)

        every { vouchers.findByCodigoQr("C") } returns Datos.voucher(estado = EstadoVoucher.EXPIRADO_CANCELADO)
        assertEquals(HttpStatus.CONFLICT, assertThrows<ApiException> { service.validarYEntregar("C", 1) }.status)
    }

    @Test
    fun `cancelar devuelve el stock y no permite cancelar uno entregado`() {
        val pendiente = Datos.voucher(id = 1, cantidad = 2)
        val lote = Datos.lote(stock = 3)
        every { vouchers.findById(1) } returns Optional.of(pendiente)
        every { lotes.findById(1) } returns Optional.of(lote)
        every { lotes.save(lote) } returns lote
        every { vouchers.save(pendiente) } returns pendiente

        assertEquals("EXPIRADO_CANCELADO", service.cancelar(1).estado)
        assertEquals(5, lote.stock)

        // cancelar de nuevo no vuelve a sumar stock
        assertEquals("EXPIRADO_CANCELADO", service.cancelar(1).estado)
        assertEquals(5, lote.stock)

        every { vouchers.findById(2) } returns Optional.of(Datos.voucher(id = 2, estado = EstadoVoucher.ENTREGADO))
        assertEquals(HttpStatus.CONFLICT, assertThrows<ApiException> { service.cancelar(2) }.status)

        every { vouchers.findById(3) } returns Optional.empty()
        assertEquals(HttpStatus.NOT_FOUND, assertThrows<ApiException> { service.cancelar(3) }.status)
    }

    @Test
    fun `RF-17 historial por comprador, por comercio y por codigo`() {
        every { vouchers.findAllByOrderByFechaEmisionDesc() } returns listOf(Datos.voucher(1), Datos.voucher(2))
        every { vouchers.findByCompradorEmailIgnoreCaseOrderByFechaEmisionDesc("ana@correo.cl") } returns listOf(Datos.voucher(1))
        every { vouchers.findByIdProveedorOrderByFechaEmisionDesc(1) } returns listOf(Datos.voucher(1))
        every { vouchers.findByCodigoQr("CS-TEST0001") } returns Datos.voucher(1)
        every { vouchers.findByCodigoQr("X") } returns null

        assertEquals(2, service.historial().size)
        assertEquals(1, service.porComprador(" ana@correo.cl ").size)
        assertEquals(1, service.porProveedor(1).size)
        assertEquals("CS-TEST0001", service.porCodigo("CS-TEST0001").codigoQr)
        assertThrows<ApiException> { service.porCodigo("X") }
    }

    @Test
    fun `metricas de ventas e impacto del comercio`() {
        val haceDosMeses = LocalDateTime.now().minusMonths(2)
        every { vouchers.findByIdProveedorAndEstadoNot(1, EstadoVoucher.EXPIRADO_CANCELADO) } returns listOf(
            Datos.voucher(1, EstadoVoucher.ENTREGADO, cantidad = 10),
            Datos.voucher(2, EstadoVoucher.PENDIENTE, cantidad = 10, fecha = haceDosMeses)
        )
        every { lotes.findByIdProveedorOrderByFechaPublicacionDesc(1) } returns
            listOf(Datos.lote(1), Datos.lote(2, stock = 0), Datos.lote(3, activo = false))

        val m = service.metricas(1)

        assertEquals(3, m.lotesPublicados)
        assertEquals(1, m.lotesActivos)
        assertEquals(1, m.vouchersPendientes)
        assertEquals(1, m.vouchersEntregados)
        assertEquals(2, m.totalLotesVendidosOComprados)
        assertEquals(20, m.unidadesVendidas)
        assertEquals(66000, m.ventasBrutasTotales)
        assertEquals(33000, m.ventasMesActual)
        assertEquals(60000, m.montoLiquidoTotalAcumulado)
        assertEquals(6000, m.comisionCostoStockTotal)
        assertEquals(24.0, m.totalKgCo2Evitado)
        assertEquals(1, m.equivalenciaArbolesPlantados)
        verify { lotes.findByIdProveedorOrderByFechaPublicacionDesc(1) }
    }
}
