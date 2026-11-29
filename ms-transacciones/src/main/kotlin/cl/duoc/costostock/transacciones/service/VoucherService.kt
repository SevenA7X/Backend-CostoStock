package cl.duoc.costostock.transacciones.service

import cl.duoc.costostock.transacciones.dto.EstadoLote
import cl.duoc.costostock.transacciones.dto.LoteResponse
import cl.duoc.costostock.transacciones.dto.MetricasProveedorResponse
import cl.duoc.costostock.transacciones.dto.VoucherRequest
import cl.duoc.costostock.transacciones.dto.VoucherResponse
import cl.duoc.costostock.transacciones.exception.ApiException
import cl.duoc.costostock.transacciones.model.EstadoVoucher
import cl.duoc.costostock.transacciones.model.Voucher
import cl.duoc.costostock.transacciones.repository.LoteOfertaRepository
import cl.duoc.costostock.transacciones.repository.VoucherRepository
import cl.duoc.costostock.transacciones.util.Precios
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDateTime
import java.util.UUID

@Service
class VoucherService(
    private val vouchers: VoucherRepository,
    private val lotes: LoteOfertaRepository
) {
    companion object {
        private val REGEX_CORREO = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,6}$")
    }

    // RF-14: POST /api/vouchers/generar (CarritoCheckoutViewModel.confirmarCompra)
    @Transactional
    fun generar(req: VoucherRequest): VoucherResponse {
        fun error(mensaje: String): Nothing = throw ApiException(HttpStatus.BAD_REQUEST, mensaje)
        if (req.idLote <= 0) error("Falta el lote a comprar (idLote)")
        if (req.compradorNombre.isBlank()) error("El nombre del comprador es obligatorio")
        if (!REGEX_CORREO.matches(req.compradorEmail.trim())) error("El correo del comprador no es válido")
        if (req.cantidadUnidades <= 0) error("La cantidad debe ser mayor a 0")

        val lote = lotes.findById(req.idLote)
            .orElseThrow { ApiException(HttpStatus.NOT_FOUND, "No existe el lote con id ${req.idLote}") }
        val ahora = LocalDateTime.now()
        when (LoteResponse.estadoDe(lote, ahora)) {
            EstadoLote.RETIRADO_MANUAL -> throw ApiException(HttpStatus.CONFLICT, "El lote ya no está disponible")
            EstadoLote.CADUCADO_BLOQUEADO -> throw ApiException(HttpStatus.CONFLICT, "El lote está caducado y no se puede vender")
            else -> Unit
        }
        if (lote.stock < req.cantidadUnidades) {
            throw ApiException(HttpStatus.CONFLICT, "Stock insuficiente: quedan ${lote.stock} unidades")
        }

        // Montos calculados en el servidor (el cliente no puede cambiar el precio)
        val precioUnitario = LoteResponse.precioVigente(lote, ahora)
        val subtotal = precioUnitario * req.cantidadUnidades
        val comisionServicio = Precios.comisionServicio(subtotal)

        lote.stock -= req.cantidadUnidades
        lotes.save(lote)

        val voucher = vouchers.save(
            Voucher(
                codigoQr = generarCodigo(),
                idTransaccionPago = req.idTransaccionPago.ifBlank { "TX-${UUID.randomUUID().toString().take(8).uppercase()}" },
                idLote = lote.id!!,
                idProveedor = lote.idProveedor,
                nombreProducto = lote.nombre,
                nombreComercio = lote.tiendaNombre,
                compradorNombre = req.compradorNombre.trim(),
                compradorEmail = req.compradorEmail.trim().lowercase(),
                compradorTelefono = req.compradorTelefono.trim(),
                cantidadUnidades = req.cantidadUnidades,
                precioUnitario = precioUnitario,
                subtotal = subtotal,
                comisionServicio = comisionServicio,
                montoTotalPagado = subtotal + comisionServicio,
                montoLiquidoProveedor = lote.montoLiquido * req.cantidadUnidades,
                comisionCostoStock = lote.comisionCostoStock * req.cantidadUnidades,
                kgCo2Evitado = Precios.redondear(lote.kgCo2EvitadoPorUnidad * req.cantidadUnidades),
                requiereVerificacionMayorEdad = lote.categoria.requiereVerificacionEdad,
                fechaEmision = ahora
            )
        )
        return VoucherResponse.de(voucher)
    }

    // RF-16: POST /api/vouchers/validar?codigoQr=&idProveedor= (el comercio escanea el QR y entrega)
    @Transactional
    fun validarYEntregar(codigoQr: String, idProveedor: Long): VoucherResponse {
        val voucher = vouchers.findByCodigoQr(codigoQr.trim())
            ?: throw ApiException(HttpStatus.NOT_FOUND, "El código QR no existe en el sistema")
        if (voucher.idProveedor != idProveedor) {
            throw ApiException(HttpStatus.BAD_REQUEST, "Este voucher pertenece a otro comercio")
        }
        when (voucher.estado) {
            EstadoVoucher.ENTREGADO -> throw ApiException(HttpStatus.CONFLICT, "Este voucher ya fue entregado")
            EstadoVoucher.EXPIRADO_CANCELADO -> throw ApiException(HttpStatus.CONFLICT, "Este voucher está expirado o cancelado")
            EstadoVoucher.PENDIENTE -> Unit
        }
        voucher.estado = EstadoVoucher.ENTREGADO
        voucher.fechaEntrega = LocalDateTime.now()
        return VoucherResponse.de(vouchers.save(voucher))
    }

    // PATCH /api/vouchers/{id}/cancelar: anula la compra y devuelve el stock al lote
    @Transactional
    fun cancelar(id: Long): VoucherResponse {
        val voucher = vouchers.findById(id)
            .orElseThrow { ApiException(HttpStatus.NOT_FOUND, "No existe el voucher con id $id") }
        when (voucher.estado) {
            EstadoVoucher.ENTREGADO -> throw ApiException(HttpStatus.CONFLICT, "No se puede cancelar un voucher ya entregado")
            EstadoVoucher.EXPIRADO_CANCELADO -> return VoucherResponse.de(voucher)
            EstadoVoucher.PENDIENTE -> Unit
        }
        voucher.estado = EstadoVoucher.EXPIRADO_CANCELADO
        lotes.findById(voucher.idLote).ifPresent { lote ->
            lote.stock += voucher.cantidadUnidades
            lotes.save(lote)
        }
        return VoucherResponse.de(vouchers.save(voucher))
    }

    // RF-17: historial completo, por comprador o por comercio
    @Transactional(readOnly = true)
    fun historial(): List<VoucherResponse> = vouchers.findAllByOrderByFechaEmisionDesc().map { VoucherResponse.de(it) }

    @Transactional(readOnly = true)
    fun porComprador(email: String): List<VoucherResponse> =
        vouchers.findByCompradorEmailIgnoreCaseOrderByFechaEmisionDesc(email.trim()).map { VoucherResponse.de(it) }

    @Transactional(readOnly = true)
    fun porProveedor(idProveedor: Long): List<VoucherResponse> =
        vouchers.findByIdProveedorOrderByFechaEmisionDesc(idProveedor).map { VoucherResponse.de(it) }

    @Transactional(readOnly = true)
    fun porCodigo(codigoQr: String): VoucherResponse = VoucherResponse.de(
        vouchers.findByCodigoQr(codigoQr.trim())
            ?: throw ApiException(HttpStatus.NOT_FOUND, "El código QR no existe en el sistema")
    )

    // GET /api/proveedores/{id}/metricas: ventas del comercio e impacto ambiental
    @Transactional(readOnly = true)
    fun metricas(idProveedor: Long): MetricasProveedorResponse {
        val validos = vouchers.findByIdProveedorAndEstadoNot(idProveedor, EstadoVoucher.EXPIRADO_CANCELADO)
        val lotesDelComercio = lotes.findByIdProveedorOrderByFechaPublicacionDesc(idProveedor)
        val inicioMes = LocalDateTime.now().withDayOfMonth(1).toLocalDate().atStartOfDay()
        val kg = Precios.redondear(validos.sumOf { it.kgCo2Evitado })
        return MetricasProveedorResponse(
            idProveedor = idProveedor,
            lotesPublicados = lotesDelComercio.size,
            lotesActivos = lotesDelComercio.count { it.activo && it.stock > 0 },
            vouchersPendientes = validos.count { it.estado == EstadoVoucher.PENDIENTE },
            vouchersEntregados = validos.count { it.estado == EstadoVoucher.ENTREGADO },
            totalLotesVendidosOComprados = validos.size,
            unidadesVendidas = validos.sumOf { it.cantidadUnidades },
            ventasBrutasTotales = validos.sumOf { it.subtotal },
            ventasMesActual = validos.filter { !it.fechaEmision.isBefore(inicioMes) }.sumOf { it.subtotal },
            montoLiquidoTotalAcumulado = validos.sumOf { it.montoLiquidoProveedor },
            comisionCostoStockTotal = validos.sumOf { it.comisionCostoStock },
            totalKgCo2Evitado = kg,
            equivalenciaArbolesPlantados = Precios.arbolesEquivalentes(kg)
        )
    }

    // Código único para el QR, ej.: CS-A1B2C3D4
    private fun generarCodigo(): String {
        var codigo: String
        do {
            codigo = "CS-" + UUID.randomUUID().toString().replace("-", "").take(8).uppercase()
        } while (vouchers.existsByCodigoQr(codigo))
        return codigo
    }
}
