package cl.duoc.costostock.transacciones

import cl.duoc.costostock.transacciones.client.OpenFoodFactsClient
import cl.duoc.costostock.transacciones.controller.CatalogoController
import cl.duoc.costostock.transacciones.controller.LoteController
import cl.duoc.costostock.transacciones.controller.MetricasController
import cl.duoc.costostock.transacciones.controller.ProductoExternoController
import cl.duoc.costostock.transacciones.controller.VoucherController
import cl.duoc.costostock.transacciones.dto.DesglosePrecio
import cl.duoc.costostock.transacciones.dto.LoteResponse
import cl.duoc.costostock.transacciones.dto.MetricasProveedorResponse
import cl.duoc.costostock.transacciones.dto.ProductoExternoResponse
import cl.duoc.costostock.transacciones.dto.VoucherResponse
import cl.duoc.costostock.transacciones.exception.ApiException
import cl.duoc.costostock.transacciones.exception.ManejadorErrores
import cl.duoc.costostock.transacciones.service.CatalogoService
import cl.duoc.costostock.transacciones.service.LoteService
import cl.duoc.costostock.transacciones.service.VoucherService
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import org.junit.jupiter.api.Test
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.content
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import org.springframework.test.web.servlet.setup.MockMvcBuilders

// Endpoints REST con MockMvc (sin levantar el servidor); los servicios se simulan con MockK
class ControladoresTest {

    private val catalogoService = mockk<CatalogoService>()
    private val loteService = mockk<LoteService>()
    private val voucherService = mockk<VoucherService>()
    private val off = mockk<OpenFoodFactsClient>()

    private val mvc: MockMvc = MockMvcBuilders.standaloneSetup(
        CatalogoController(catalogoService), LoteController(loteService), VoucherController(voucherService),
        MetricasController(voucherService), ProductoExternoController(off)
    ).setControllerAdvice(ManejadorErrores()).build()

    private val lote: LoteResponse = LoteResponse.de(Datos.lote(id = 1))
    private val voucher: VoucherResponse = VoucherResponse.de(Datos.voucher(id = 5))

    private val loteJson = """{ "idProveedor": 1, "nombre": "Galletas", "descripcion": "Caja", "categoria": "ABARROTES_ENVASADOS",
        "stock": 10, "montoLiquido": 2000, "precioNormal": 4500, "fechaCaducidad": "31/12/2030", "vigenciaHoras": 6 }"""

    // ---------------- catálogo (contrato con LoteOfertaDto de la app) ----------------

    @Test
    fun `GET catalogo devuelve los campos que espera la app`() {
        every { catalogoService.obtenerCatalogo(-33.0, -71.6, 15.0, any()) } returns listOf(lote)

        mvc.perform(get("/api/catalogo").param("lat", "-33.0").param("lon", "-71.6").param("radioKm", "15.0"))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$[0].id").value(1))
            .andExpect(jsonPath("$[0].nombre").value("Arroz pack x6"))
            .andExpect(jsonPath("$[0].precioOferta").value(3300))
            .andExpect(jsonPath("$[0].precioNormal").value(5990))
            .andExpect(jsonPath("$[0].tiendaNombre").value("Minimarket Demo"))
            .andExpect(jsonPath("$[0].esAlcohol").value(false))
            .andExpect(jsonPath("$[0].activo").value(true))
            .andExpect(jsonPath("$[0].finOferta").isString)
            .andExpect(jsonPath("$[0].fechaCaducidad").isString)
    }

    @Test
    fun `GET catalogo sin ubicacion usa radio 30 km`() {
        every { catalogoService.obtenerCatalogo(null, null, 30.0, any()) } returns emptyList()
        mvc.perform(get("/api/catalogo")).andExpect(status().isOk).andExpect(jsonPath("$.length()").value(0))
    }

    // ---------------- lotes ----------------

    @Test
    fun `CRUD de lotes`() {
        every { loteService.listar(null) } returns listOf(lote)
        every { loteService.listar(1) } returns listOf(lote)
        every { loteService.obtener(1) } returns lote
        every { loteService.crear(any()) } returns lote
        every { loteService.actualizar(1, any()) } returns lote
        every { loteService.eliminar(1) } just runs

        mvc.perform(get("/api/lotes")).andExpect(status().isOk).andExpect(jsonPath("$[0].id").value(1))
        mvc.perform(get("/api/lotes").param("idProveedor", "1")).andExpect(status().isOk)
        mvc.perform(get("/api/lotes/1")).andExpect(status().isOk).andExpect(jsonPath("$.categoria").value("ABARROTES_ENVASADOS"))
        mvc.perform(post("/api/lotes").contentType(MediaType.APPLICATION_JSON).content(loteJson))
            .andExpect(status().isCreated).andExpect(jsonPath("$.comisionCostoStock").value(300))
        mvc.perform(put("/api/lotes/1").contentType(MediaType.APPLICATION_JSON).content(loteJson))
            .andExpect(status().isOk)
        mvc.perform(delete("/api/lotes/1")).andExpect(status().isNoContent)
    }

    @Test
    fun `alimento fresco responde 400 con el mensaje RF-04`() {
        every { loteService.crear(any()) } throws ApiException(HttpStatus.BAD_REQUEST, "RF-04: CostoStock no permite publicar alimentos frescos")
        mvc.perform(post("/api/lotes").contentType(MediaType.APPLICATION_JSON).content(loteJson))
            .andExpect(status().isBadRequest)
            .andExpect(jsonPath("$.error").value("RF-04: CostoStock no permite publicar alimentos frescos"))
    }

    @Test
    fun `JSON mal formado e id no numerico responden 400`() {
        mvc.perform(post("/api/lotes").contentType(MediaType.APPLICATION_JSON).content("{ roto"))
            .andExpect(status().isBadRequest).andExpect(jsonPath("$.error").exists())
        mvc.perform(get("/api/lotes/abc"))
            .andExpect(status().isBadRequest).andExpect(jsonPath("$.error").value("El parámetro 'id' tiene un valor inválido"))
    }

    @Test
    fun `foto del lote y simulacion de precio`() {
        every { loteService.foto(1) } returns LoteService.FotoLote(byteArrayOf(1, 2, 3), "image/jpeg")
        every { loteService.simularPrecio(5000) } returns DesglosePrecio(5000, 500, 5500)

        mvc.perform(get("/api/lotes/1/foto"))
            .andExpect(status().isOk)
            .andExpect(content().contentType(MediaType.IMAGE_JPEG))
            .andExpect(content().bytes(byteArrayOf(1, 2, 3)))
        mvc.perform(get("/api/lotes/simular-precio").param("montoLiquido", "5000"))
            .andExpect(status().isOk).andExpect(jsonPath("$.precioOferta").value(5500))
    }

    // ---------------- vouchers (contrato con VoucherNetwork de la app) ----------------

    @Test
    fun `generar voucher acepta el JSON de la app y responde 201`() {
        every { voucherService.generar(any()) } returns voucher
        // La app envía campos extra (id, codigoQr, estado...) que el servidor ignora
        val json = """{ "id": null, "codigoQr": "", "idTransaccionPago": "RES-2026-9912", "idLote": 1, "idProveedor": 101,
            "compradorNombre": "Ana", "compradorEmail": "ana@correo.cl", "cantidadUnidades": 1, "montoTotalPagado": 1.0,
            "kgCo2Evitado": 0.0, "requiereVerificacionMayorEdad": false, "estado": "PENDIENTE", "fechaEmision": null }"""

        mvc.perform(post("/api/vouchers/generar").contentType(MediaType.APPLICATION_JSON).content(json))
            .andExpect(status().isCreated)
            .andExpect(jsonPath("$.codigoQr").value("CS-TEST0005"))
            .andExpect(jsonPath("$.estado").value("PENDIENTE"))
            .andExpect(jsonPath("$.montoTotalPagado").value(6930))
            .andExpect(jsonPath("$.fechaEmision").isString)
    }

    @Test
    fun `validar, historial, cancelar y consultas de vouchers`() {
        every { voucherService.validarYEntregar("CS-TEST0005", 1) } returns voucher
        every { voucherService.historial() } returns listOf(voucher)
        every { voucherService.porComprador("ana@correo.cl") } returns listOf(voucher)
        every { voucherService.porProveedor(1) } returns listOf(voucher)
        every { voucherService.porCodigo("CS-TEST0005") } returns voucher
        every { voucherService.cancelar(5) } returns voucher

        mvc.perform(post("/api/vouchers/validar").param("codigoQr", "CS-TEST0005").param("idProveedor", "1"))
            .andExpect(status().isOk)
        mvc.perform(get("/api/vouchers")).andExpect(status().isOk).andExpect(jsonPath("$[0].id").value(5))
        mvc.perform(get("/api/vouchers/comprador/ana@correo.cl")).andExpect(status().isOk).andExpect(jsonPath("$.length()").value(1))
        mvc.perform(get("/api/vouchers/proveedor/1")).andExpect(status().isOk)
        mvc.perform(get("/api/vouchers/codigo/CS-TEST0005")).andExpect(status().isOk)
        mvc.perform(patch("/api/vouchers/5/cancelar")).andExpect(status().isOk)
    }

    @Test
    fun `QR de otro comercio responde 400`() {
        every { voucherService.validarYEntregar("X", 2) } throws ApiException(HttpStatus.BAD_REQUEST, "Este voucher pertenece a otro comercio")
        mvc.perform(post("/api/vouchers/validar").param("codigoQr", "X").param("idProveedor", "2"))
            .andExpect(status().isBadRequest)
            .andExpect(jsonPath("$.error").value("Este voucher pertenece a otro comercio"))
    }

    // ---------------- métricas y API externa ----------------

    @Test
    fun `metricas del comercio`() {
        every { voucherService.metricas(1) } returns MetricasProveedorResponse(1, 3, 2, 1, 1, 2, 3, 9900, 9900, 9000, 900, 3.6, 0)
        mvc.perform(get("/api/proveedores/1/metricas"))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.totalKgCo2Evitado").value(3.6))
            .andExpect(jsonPath("$.montoLiquidoTotalAcumulado").value(9000))
    }

    @Test
    fun `producto externo encontrado, inexistente y codigo invalido`() {
        every { off.buscarProducto("7802800716012") } returns
            ProductoExternoResponse("7802800716012", "Galletas", "Costa", "500 g", null, "D", "C", 2.5, 0.5, 1.25, listOf("snacks"))
        every { off.buscarProducto("00000000") } returns null

        mvc.perform(get("/api/productos-externos/7802800716012"))
            .andExpect(status().isOk).andExpect(jsonPath("$.kgCo2PorUnidad").value(1.25))
        mvc.perform(get("/api/productos-externos/00000000")).andExpect(status().isNotFound)
        mvc.perform(get("/api/productos-externos/abc")).andExpect(status().isBadRequest)
    }
}
