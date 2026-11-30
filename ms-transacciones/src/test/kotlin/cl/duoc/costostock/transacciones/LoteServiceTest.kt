package cl.duoc.costostock.transacciones

import cl.duoc.costostock.transacciones.client.OpenFoodFactsClient
import cl.duoc.costostock.transacciones.client.UsuariosClient
import cl.duoc.costostock.transacciones.dto.EstadoLote
import cl.duoc.costostock.transacciones.dto.LoteRequest
import cl.duoc.costostock.transacciones.dto.ProductoExternoResponse
import cl.duoc.costostock.transacciones.dto.ProveedorRemoto
import cl.duoc.costostock.transacciones.exception.ApiException
import cl.duoc.costostock.transacciones.model.CategoriaProducto
import cl.duoc.costostock.transacciones.model.LoteOferta
import cl.duoc.costostock.transacciones.repository.LoteOfertaRepository
import cl.duoc.costostock.transacciones.service.LoteService
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.http.HttpStatus
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Optional
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LoteServiceTest {

    private val lotes = mockk<LoteOfertaRepository>()
    private val usuarios = mockk<UsuariosClient>()
    private val off = mockk<OpenFoodFactsClient>()
    private val service = LoteService(lotes, usuarios, off)

    private val manana = LocalDate.now().plusDays(30).format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
    private val comercioValidado = ProveedorRemoto(1, "Minimarket Demo", "Av. Brasil 456", -33.04, -71.61, "VALIDADO", true)

    private fun solicitud(
        nombre: String = "Galletas integrales",
        descripcion: String = "Caja sellada",
        categoria: String = "abarrotes_envasados",
        montoLiquido: Int = 2000,
        precioNormal: Int = 4500,
        codigo: String? = null,
        foto: String? = null
    ) = LoteRequest(1, nombre, descripcion, categoria, 10, montoLiquido, precioNormal, manana, 6, codigo, foto)

    private fun guardarDevuelveConId(): io.mockk.CapturingSlot<LoteOferta> {
        val guardado = slot<LoteOferta>()
        every { lotes.save(capture(guardado)) } answers { guardado.captured.apply { if (id == null) id = 50 } }
        return guardado
    }

    @Test
    fun `publica un lote con comision 10 por ciento y datos del comercio de ms-usuarios`() {
        every { usuarios.obtenerProveedor(1) } returns comercioValidado
        val guardado = guardarDevuelveConId()

        val r = service.crear(solicitud(foto = Datos.FOTO_JPEG))

        assertEquals(50L, r.id)
        assertEquals(200, r.comisionCostoStock)
        assertEquals(2200, r.precioOferta)
        assertEquals("Minimarket Demo", r.tiendaNombre)
        assertEquals(-33.04, r.latitud)
        assertEquals(CategoriaProducto.ABARROTES_ENVASADOS.name, r.categoria)
        assertEquals("ESTIMACION_CATEGORIA", r.fuenteCo2)
        assertEquals(1.2, r.kgCo2Evitado)
        assertEquals(Datos.FOTO_JPEG, r.fotoBase64)
        assertEquals(EstadoLote.OFERTA_ACTIVA, r.estado)
        assertEquals(LocalDate.now().plusDays(30), guardado.captured.fechaCaducidad.toLocalDate())
    }

    @Test
    fun `con codigo de barras usa la huella de carbono de Open Food Facts`() {
        every { usuarios.obtenerProveedor(1) } returns comercioValidado
        every { off.buscarProducto("7802800716012") } returns ProductoExternoResponse(
            "7802800716012", "Galletas", "Costa", "6 x 30 g", null, "D", "C", 3.1, 0.18, 0.558, emptyList()
        )
        guardarDevuelveConId()

        val r = service.crear(solicitud(codigo = " 7802800716012 "))

        assertEquals("OPEN_FOOD_FACTS", r.fuenteCo2)
        assertEquals(0.558, r.kgCo2Evitado)
        assertEquals("Costa", r.marca)
        assertEquals("C", r.ecoScore)
    }

    @Test
    fun `si Open Food Facts no responde o no tiene CO2 se usa la estimacion por categoria`() {
        every { usuarios.obtenerProveedor(1) } returns comercioValidado
        every { off.buscarProducto("111") } throws ApiException(HttpStatus.SERVICE_UNAVAILABLE, "sin internet")
        every { off.buscarProducto("222") } returns ProductoExternoResponse("222", "X", null, null, null, null, null, null, null, null, emptyList())
        guardarDevuelveConId()

        assertEquals("ESTIMACION_CATEGORIA", service.crear(solicitud(categoria = "CONGELADOS", codigo = "111")).fuenteCo2)
        assertEquals(2.0, service.crear(solicitud(categoria = "CONGELADOS", codigo = "222")).kgCo2Evitado)
    }

    @Test
    fun `RF-04 rechaza alimentos frescos en el nombre o la descripcion`() {
        val e1 = assertThrows<ApiException> { service.crear(solicitud(nombre = "Carne molida")) }
        assertTrue(e1.message!!.contains("RF-04"))
        assertThrows<ApiException> { service.crear(solicitud(descripcion = "Fruta de estación")) }
        verify(exactly = 0) { usuarios.obtenerProveedor(any()) }
    }

    @Test
    fun `valida cada campo del formulario`() {
        fun mensaje(req: LoteRequest) = assertThrows<ApiException> { service.crear(req) }.message!!

        assertTrue(mensaje(solicitud().copy(idProveedor = 0)).contains("idProveedor"))
        assertTrue(mensaje(solicitud(nombre = " ")).contains("nombre"))
        assertTrue(mensaje(solicitud(descripcion = "")).contains("descripción"))
        assertTrue(mensaje(solicitud(categoria = "JUGUETES")).contains("Categoría"))
        assertTrue(mensaje(solicitud().copy(stock = 0)).contains("stock"))
        assertTrue(mensaje(solicitud(montoLiquido = 0)).contains("monto"))
        assertTrue(mensaje(solicitud(precioNormal = 2200)).contains("precio normal"))
        assertTrue(mensaje(solicitud().copy(vigenciaHoras = 0)).contains("vigencia"))
        assertTrue(mensaje(solicitud().copy(fechaCaducidad = "31-12-2026")).contains("Fecha"))
        assertTrue(mensaje(solicitud().copy(fechaCaducidad = "01/01/2020")).contains("futura"))
    }

    @Test
    fun `un comercio no validado no puede publicar`() {
        every { usuarios.obtenerProveedor(1) } returns comercioValidado.copy(validadoPorAdminWeb = false, estadoVerificacion = "PENDIENTE")
        assertEquals(HttpStatus.FORBIDDEN, assertThrows<ApiException> { service.crear(solicitud()) }.status)
    }

    @Test
    fun `lista, obtiene y simula precios`() {
        every { lotes.findAll() } returns listOf(Datos.lote(1), Datos.lote(2))
        every { lotes.findByIdProveedorOrderByFechaPublicacionDesc(2) } returns listOf(Datos.lote(3, idProveedor = 2))
        every { lotes.findById(1) } returns Optional.of(Datos.lote(1))
        every { lotes.findById(9) } returns Optional.empty()

        assertEquals(2, service.listar(null).size)
        assertEquals(3L, service.listar(2).single().id)
        assertEquals("Arroz pack x6", service.obtener(1).nombre)
        assertEquals(HttpStatus.NOT_FOUND, assertThrows<ApiException> { service.obtener(9) }.status)
        assertEquals(5500, service.simularPrecio(5000).precioOferta)
        assertThrows<ApiException> { service.simularPrecio(0) }
    }

    @Test
    fun `actualiza solo si el lote es del mismo comercio`() {
        val existente = Datos.lote(id = 1, idProveedor = 1, activo = false)
        every { lotes.findById(1) } returns Optional.of(existente)
        every { lotes.save(existente) } returns existente

        val r = service.actualizar(1, solicitud(nombre = "Galletas nuevas", montoLiquido = 1000))
        assertEquals("Galletas nuevas", r.nombre)
        assertEquals(1100, r.precioOferta)
        assertTrue(r.activo)

        assertEquals(HttpStatus.FORBIDDEN, assertThrows<ApiException> { service.actualizar(1, solicitud().copy(idProveedor = 2)) }.status)
    }

    @Test
    fun `eliminar retira el lote sin borrarlo`() {
        val existente = Datos.lote(id = 1)
        every { lotes.findById(1) } returns Optional.of(existente)
        every { lotes.save(existente) } returns existente

        service.eliminar(1)

        assertFalse(existente.activo)
    }

    @Test
    fun `devuelve la foto del lote o 404 si no tiene`() {
        every { lotes.findById(1) } returns Optional.of(Datos.lote(id = 1, foto = Datos.FOTO_JPEG))
        every { lotes.findById(2) } returns Optional.of(Datos.lote(id = 2))

        assertEquals("image/jpeg", service.foto(1).contentType)
        assertEquals(HttpStatus.NOT_FOUND, assertThrows<ApiException> { service.foto(2) }.status)
        assertNull(service.obtener(2).fotoBase64)
    }
}
