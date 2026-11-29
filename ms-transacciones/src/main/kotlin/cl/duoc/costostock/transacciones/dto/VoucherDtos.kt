package cl.duoc.costostock.transacciones.dto

import cl.duoc.costostock.transacciones.model.Voucher
import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import java.time.LocalDateTime

// JSON que envía CarritoCheckoutViewModel (VoucherNetwork). Los montos, el comercio y el CO2
// NO se toman del cliente: los calcula el servidor a partir del lote.
@JsonIgnoreProperties(ignoreUnknown = true)
data class VoucherRequest(
    val idLote: Long = 0,
    val idTransaccionPago: String = "",
    val compradorNombre: String = "",
    val compradorEmail: String = "",
    val compradorTelefono: String = "",
    val cantidadUnidades: Int = 1
)

// Respuesta compatible con VoucherNetwork / VoucherEntity de la app + datos extra
data class VoucherResponse(
    val id: Long,
    val codigoQr: String,
    val idTransaccionPago: String,
    val idLote: Long,
    val idProveedor: Long,
    val nombreProducto: String,
    val nombreComercio: String,
    val compradorNombre: String,
    val compradorEmail: String,
    val cantidadUnidades: Int,
    val precioUnitario: Int,
    val subtotal: Int,
    val comisionServicio: Int,
    val montoTotalPagado: Int,
    val kgCo2Evitado: Double,
    val requiereVerificacionMayorEdad: Boolean,
    val estado: String,
    val fechaEmision: LocalDateTime,
    val fechaEntrega: LocalDateTime?
) {
    companion object {
        fun de(v: Voucher) = VoucherResponse(
            id = v.id!!,
            codigoQr = v.codigoQr,
            idTransaccionPago = v.idTransaccionPago,
            idLote = v.idLote,
            idProveedor = v.idProveedor,
            nombreProducto = v.nombreProducto,
            nombreComercio = v.nombreComercio,
            compradorNombre = v.compradorNombre,
            compradorEmail = v.compradorEmail,
            cantidadUnidades = v.cantidadUnidades,
            precioUnitario = v.precioUnitario,
            subtotal = v.subtotal,
            comisionServicio = v.comisionServicio,
            montoTotalPagado = v.montoTotalPagado,
            kgCo2Evitado = v.kgCo2Evitado,
            requiereVerificacionMayorEdad = v.requiereVerificacionMayorEdad,
            estado = v.estado.name,
            fechaEmision = v.fechaEmision,
            fechaEntrega = v.fechaEntrega
        )
    }
}

// Métricas del panel del comercio (PanelProveedorScreen / ValidarVoucherScreen).
// Incluye los nombres de ResumenImpactoMetricas de la app.
data class MetricasProveedorResponse(
    val idProveedor: Long,
    val lotesPublicados: Int,
    val lotesActivos: Int,
    val vouchersPendientes: Int,
    val vouchersEntregados: Int,
    val totalLotesVendidosOComprados: Int,
    val unidadesVendidas: Int,
    val ventasBrutasTotales: Int,
    val ventasMesActual: Int,
    val montoLiquidoTotalAcumulado: Int,
    val comisionCostoStockTotal: Int,
    val totalKgCo2Evitado: Double,
    val equivalenciaArbolesPlantados: Int
)
