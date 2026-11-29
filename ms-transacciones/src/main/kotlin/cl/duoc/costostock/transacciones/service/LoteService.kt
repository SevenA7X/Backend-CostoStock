package cl.duoc.costostock.transacciones.service

import cl.duoc.costostock.transacciones.client.OpenFoodFactsClient
import cl.duoc.costostock.transacciones.client.UsuariosClient
import cl.duoc.costostock.transacciones.dto.DesglosePrecio
import cl.duoc.costostock.transacciones.dto.LoteRequest
import cl.duoc.costostock.transacciones.dto.LoteResponse
import cl.duoc.costostock.transacciones.dto.ProductoExternoResponse
import cl.duoc.costostock.transacciones.exception.ApiException
import cl.duoc.costostock.transacciones.model.CategoriaProducto
import cl.duoc.costostock.transacciones.model.LoteOferta
import cl.duoc.costostock.transacciones.repository.LoteOfertaRepository
import cl.duoc.costostock.transacciones.util.Fechas
import cl.duoc.costostock.transacciones.util.FotoValidator
import cl.duoc.costostock.transacciones.util.Precios
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDateTime

// CRUD de lotes del comercio (PublicarLoteScreen / PanelProveedorScreen)
@Service
class LoteService(
    private val lotes: LoteOfertaRepository,
    private val usuarios: UsuariosClient,
    private val openFoodFacts: OpenFoodFactsClient
) {
    companion object {
        // RF-04: palabras que identifican alimentos frescos (misma lista que ProveedorViewModel)
        val PALABRAS_FRESCAS = listOf(
            "fruta", "verdura", "carne", "pollo", "pescado", "marisco",
            "lechuga", "tomate", "palta", "fresco", "fresca"
        )
    }

    data class FotoLote(val bytes: ByteArray, val contentType: String)

    @Transactional(readOnly = true)
    fun listar(idProveedor: Long?): List<LoteResponse> {
        val lista = if (idProveedor != null) lotes.findByIdProveedorOrderByFechaPublicacionDesc(idProveedor) else lotes.findAll()
        return lista.map { LoteResponse.de(it) }
    }

    @Transactional(readOnly = true)
    fun obtener(id: Long): LoteResponse = LoteResponse.de(buscar(id))

    fun simularPrecio(montoLiquido: Int): DesglosePrecio {
        if (montoLiquido <= 0) throw ApiException(HttpStatus.BAD_REQUEST, "El monto líquido debe ser mayor a 0")
        return Precios.desglose(montoLiquido)
    }

    // POST /api/lotes
    @Transactional
    fun crear(req: LoteRequest): LoteResponse {
        val datos = validar(req)

        // Comunicación entre microservicios: el comercio debe existir y estar validado en ms-usuarios
        val proveedor = usuarios.obtenerProveedor(req.idProveedor)
        if (!proveedor.validadoPorAdminWeb) {
            throw ApiException(HttpStatus.FORBIDDEN, "El comercio ${proveedor.nombreFantasia} aún no está validado para publicar")
        }

        val lote = LoteOferta(
            idProveedor = proveedor.id,
            tiendaNombre = proveedor.nombreFantasia,
            direccionRetiro = proveedor.direccionSucursal,
            latitud = proveedor.latitud,
            longitud = proveedor.longitud,
            fechaPublicacion = LocalDateTime.now()
        )
        aplicar(lote, req, datos)
        return LoteResponse.de(lotes.save(lote))
    }

    // PUT /api/lotes/{id}: solo el comercio dueño puede editar su lote
    @Transactional
    fun actualizar(id: Long, req: LoteRequest): LoteResponse {
        val lote = buscar(id)
        if (lote.idProveedor != req.idProveedor) {
            throw ApiException(HttpStatus.FORBIDDEN, "El lote $id pertenece a otro comercio")
        }
        val datos = validar(req)
        aplicar(lote, req, datos)
        lote.activo = true
        return LoteResponse.de(lotes.save(lote))
    }

    // DELETE /api/lotes/{id}: retiro manual (el lote se desactiva; se conserva por los vouchers emitidos)
    @Transactional
    fun eliminar(id: Long) {
        val lote = buscar(id)
        lote.activo = false
        lotes.save(lote)
    }

    @Transactional(readOnly = true)
    fun foto(id: Long): FotoLote {
        val base64 = buscar(id).fotoBase64 ?: throw ApiException(HttpStatus.NOT_FOUND, "El lote $id no tiene foto")
        val foto = FotoValidator.validar(base64)
        return FotoLote(foto.bytes, foto.contentType)
    }

    // ---------------- reglas de negocio ----------------

    private data class DatosValidados(
        val categoria: CategoriaProducto,
        val desglose: DesglosePrecio,
        val fechaCaducidad: LocalDateTime
    )

    private fun validar(req: LoteRequest): DatosValidados {
        fun error(mensaje: String): Nothing = throw ApiException(HttpStatus.BAD_REQUEST, mensaje)

        if (req.idProveedor <= 0) error("Falta el id del comercio (idProveedor)")
        if (req.nombre.isBlank()) error("El nombre del producto es obligatorio")
        if (esAlimentoFresco(req.nombre) || esAlimentoFresco(req.descripcion)) {
            error("RF-04: CostoStock no permite publicar alimentos frescos")
        }
        if (req.descripcion.isBlank()) error("La descripción es obligatoria")
        val categoria = CategoriaProducto.entries.firstOrNull { it.name == req.categoria.trim().uppercase() }
            ?: error("Categoría no válida. Use: ${CategoriaProducto.entries.joinToString { it.name }}")
        if (req.stock <= 0) error("El stock debe ser mayor a 0")
        if (req.montoLiquido <= 0) error("El monto líquido debe ser mayor a 0")
        val desglose = Precios.desglose(req.montoLiquido)
        if (req.precioNormal <= desglose.precioOferta) {
            error("El precio normal debe ser mayor al precio de oferta (${desglose.precioOferta})")
        }
        if (req.vigenciaHoras <= 0) error("La vigencia de la promoción debe ser mayor a 0 horas")
        val fecha = Fechas.parsear(req.fechaCaducidad) ?: error("Fecha de caducidad inválida. Use dd/mm/aaaa")
        val caducidad = fecha.atTime(23, 59)
        if (!caducidad.isAfter(LocalDateTime.now())) error("La fecha de caducidad debe ser futura")
        return DatosValidados(categoria, desglose, caducidad)
    }

    private fun aplicar(lote: LoteOferta, req: LoteRequest, datos: DatosValidados) {
        lote.nombre = req.nombre.trim()
        lote.descripcion = req.descripcion.trim()
        lote.categoria = datos.categoria
        lote.stock = req.stock
        lote.montoLiquido = datos.desglose.montoLiquido
        lote.comisionCostoStock = datos.desglose.comisionCostoStock
        lote.precioOferta = datos.desglose.precioOferta
        lote.precioNormal = req.precioNormal
        lote.fechaCaducidad = datos.fechaCaducidad
        lote.finOferta = LocalDateTime.now().plusHours(req.vigenciaHoras.toLong())
        req.fotoBase64?.takeIf { it.isNotBlank() }?.let { lote.fotoBase64 = FotoValidator.validar(it).base64 }

        // API externa: si viene código de barras se busca la huella de carbono real del producto
        val codigo = req.codigoBarras?.trim()?.takeIf { it.isNotEmpty() }
        val externo = codigo?.let { consultarSinBloquear(it) }
        lote.codigoBarras = codigo
        lote.marca = externo?.marca
        lote.ecoScore = externo?.ecoScore
        val co2Externo = externo?.kgCo2PorUnidad
        if (co2Externo != null) {
            lote.kgCo2EvitadoPorUnidad = co2Externo
            lote.fuenteCo2 = "OPEN_FOOD_FACTS"
        } else {
            lote.kgCo2EvitadoPorUnidad = datos.categoria.kgCo2ReferencialPorUnidad
            lote.fuenteCo2 = "ESTIMACION_CATEGORIA"
        }
    }

    // Si Open Food Facts no responde, el lote se publica igual con la estimación por categoría
    private fun consultarSinBloquear(codigo: String): ProductoExternoResponse? = try {
        openFoodFacts.buscarProducto(codigo)
    } catch (e: ApiException) {
        null
    }

    private fun esAlimentoFresco(texto: String): Boolean {
        val t = texto.lowercase()
        return PALABRAS_FRESCAS.any { t.contains(it) }
    }

    private fun buscar(id: Long): LoteOferta =
        lotes.findById(id).orElseThrow { ApiException(HttpStatus.NOT_FOUND, "No existe el lote con id $id") }
}
