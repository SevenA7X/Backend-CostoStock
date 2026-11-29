package cl.duoc.costostock.transacciones.controller

import cl.duoc.costostock.transacciones.client.OpenFoodFactsClient
import cl.duoc.costostock.transacciones.dto.DesglosePrecio
import cl.duoc.costostock.transacciones.dto.LoteRequest
import cl.duoc.costostock.transacciones.dto.LoteResponse
import cl.duoc.costostock.transacciones.dto.MetricasProveedorResponse
import cl.duoc.costostock.transacciones.dto.ProductoExternoResponse
import cl.duoc.costostock.transacciones.dto.VoucherRequest
import cl.duoc.costostock.transacciones.dto.VoucherResponse
import cl.duoc.costostock.transacciones.exception.ApiException
import cl.duoc.costostock.transacciones.service.CatalogoService
import cl.duoc.costostock.transacciones.service.LoteService
import cl.duoc.costostock.transacciones.service.VoucherService
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*

// GET /api/catalogo?lat=&lon=&radioKm=  (lo consume CatalogoViewModel de la app)
@RestController
@RequestMapping("/api/catalogo")
@CrossOrigin(origins = ["*"])
class CatalogoController(private val catalogoService: CatalogoService) {

    @GetMapping
    fun catalogo(
        @RequestParam(required = false) lat: Double?,
        @RequestParam(required = false) lon: Double?,
        @RequestParam(defaultValue = "30.0") radioKm: Double
    ): ResponseEntity<List<LoteResponse>> = ResponseEntity.ok(catalogoService.obtenerCatalogo(lat, lon, radioKm))
}

// CRUD de lotes del comercio
@RestController
@RequestMapping("/api/lotes")
@CrossOrigin(origins = ["*"])
class LoteController(private val loteService: LoteService) {

    @GetMapping
    fun listar(@RequestParam(required = false) idProveedor: Long?): ResponseEntity<List<LoteResponse>> =
        ResponseEntity.ok(loteService.listar(idProveedor))

    @GetMapping("/{id}")
    fun obtener(@PathVariable id: Long): ResponseEntity<LoteResponse> = ResponseEntity.ok(loteService.obtener(id))

    @PostMapping
    fun crear(@RequestBody req: LoteRequest): ResponseEntity<LoteResponse> =
        ResponseEntity.status(HttpStatus.CREATED).body(loteService.crear(req))

    @PutMapping("/{id}")
    fun actualizar(@PathVariable id: Long, @RequestBody req: LoteRequest): ResponseEntity<LoteResponse> =
        ResponseEntity.ok(loteService.actualizar(id, req))

    @DeleteMapping("/{id}")
    fun eliminar(@PathVariable id: Long): ResponseEntity<Void> {
        loteService.eliminar(id)
        return ResponseEntity.noContent().build()
    }

    // GET /api/lotes/{id}/foto  -> imagen del lote (se puede abrir en el navegador)
    @GetMapping("/{id}/foto")
    fun foto(@PathVariable id: Long): ResponseEntity<ByteArray> {
        val foto = loteService.foto(id)
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(foto.contentType)).body(foto.bytes)
    }

    // GET /api/lotes/simular-precio?montoLiquido=5000  -> RF-06: 5000 + 500 = 5500
    @GetMapping("/simular-precio")
    fun simularPrecio(@RequestParam montoLiquido: Int): ResponseEntity<DesglosePrecio> =
        ResponseEntity.ok(loteService.simularPrecio(montoLiquido))
}

// Vouchers de retiro (checkout, validación QR e historial)
@RestController
@RequestMapping("/api/vouchers")
@CrossOrigin(origins = ["*"])
class VoucherController(private val voucherService: VoucherService) {

    @PostMapping("/generar")
    fun generar(@RequestBody req: VoucherRequest): ResponseEntity<VoucherResponse> =
        ResponseEntity.status(HttpStatus.CREATED).body(voucherService.generar(req))

    @PostMapping("/validar")
    fun validar(@RequestParam codigoQr: String, @RequestParam idProveedor: Long): ResponseEntity<VoucherResponse> =
        ResponseEntity.ok(voucherService.validarYEntregar(codigoQr, idProveedor))

    @GetMapping
    fun historial(): ResponseEntity<List<VoucherResponse>> = ResponseEntity.ok(voucherService.historial())

    @GetMapping("/comprador/{email}")
    fun porComprador(@PathVariable email: String): ResponseEntity<List<VoucherResponse>> =
        ResponseEntity.ok(voucherService.porComprador(email))

    @GetMapping("/proveedor/{idProveedor}")
    fun porProveedor(@PathVariable idProveedor: Long): ResponseEntity<List<VoucherResponse>> =
        ResponseEntity.ok(voucherService.porProveedor(idProveedor))

    @GetMapping("/codigo/{codigoQr}")
    fun porCodigo(@PathVariable codigoQr: String): ResponseEntity<VoucherResponse> =
        ResponseEntity.ok(voucherService.porCodigo(codigoQr))

    @PatchMapping("/{id}/cancelar")
    fun cancelar(@PathVariable id: Long): ResponseEntity<VoucherResponse> =
        ResponseEntity.ok(voucherService.cancelar(id))
}

// GET /api/proveedores/{idProveedor}/metricas  -> panel del comercio
@RestController
@RequestMapping("/api/proveedores")
@CrossOrigin(origins = ["*"])
class MetricasController(private val voucherService: VoucherService) {

    @GetMapping("/{idProveedor}/metricas")
    fun metricas(@PathVariable idProveedor: Long): ResponseEntity<MetricasProveedorResponse> =
        ResponseEntity.ok(voucherService.metricas(idProveedor))
}

// API externa: GET /api/productos-externos/{codigoBarras}  (Open Food Facts)
@RestController
@RequestMapping("/api/productos-externos")
@CrossOrigin(origins = ["*"])
class ProductoExternoController(private val openFoodFacts: OpenFoodFactsClient) {

    @GetMapping("/{codigoBarras}")
    fun buscar(@PathVariable codigoBarras: String): ResponseEntity<ProductoExternoResponse> {
        if (!codigoBarras.all { it.isDigit() } || codigoBarras.length !in 8..14) {
            throw ApiException(HttpStatus.BAD_REQUEST, "El código de barras debe tener entre 8 y 14 dígitos")
        }
        val producto = openFoodFacts.buscarProducto(codigoBarras)
            ?: throw ApiException(HttpStatus.NOT_FOUND, "El producto $codigoBarras no existe en Open Food Facts")
        return ResponseEntity.ok(producto)
    }
}
