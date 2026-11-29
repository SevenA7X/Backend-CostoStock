package cl.duoc.costostock.transacciones.config

import cl.duoc.costostock.transacciones.model.CategoriaProducto
import cl.duoc.costostock.transacciones.model.EstadoVoucher
import cl.duoc.costostock.transacciones.model.LoteOferta
import cl.duoc.costostock.transacciones.model.Voucher
import cl.duoc.costostock.transacciones.repository.LoteOfertaRepository
import cl.duoc.costostock.transacciones.repository.VoucherRepository
import cl.duoc.costostock.transacciones.util.Precios
import org.springframework.boot.CommandLineRunner
import org.springframework.stereotype.Component
import java.time.LocalDateTime

// Carga lotes y vouchers de ejemplo la primera vez (si la base está vacía).
// idProveedor 1 = Minimarket Demo y 2 = Botillería El Puerto (cuentas de ejemplo de ms-usuarios).
@Component
class DatosIniciales(
    private val lotes: LoteOfertaRepository,
    private val vouchers: VoucherRepository
) : CommandLineRunner {

    override fun run(vararg args: String) {
        if (lotes.count() > 0) return
        val ahora = LocalDateTime.now()

        val arroz = lote(1, "Minimarket Demo", "Av. Brasil 456, Valparaíso", -33.0458, -71.6197,
            "Arroz grado 1 pack x6", "Bolsas de 1 kg selladas, sobrestock", CategoriaProducto.ABARROTES_ENVASADOS,
            stock = 8, montoLiquido = 3000, precioNormal = 5990, horasOferta = 6, diasCaducidad = 60, kgCo2 = 2.7)
        val arvejas = lote(1, "Minimarket Demo", "Av. Brasil 456, Valparaíso", -33.0458, -71.6197,
            "Arvejas congeladas 1 kg", "Bolsa sellada, cadena de frío asegurada", CategoriaProducto.CONGELADOS,
            stock = 5, montoLiquido = 1800, precioNormal = 3490, horasOferta = 3, diasCaducidad = 20, kgCo2 = 2.0)
        lote(1, "Minimarket Demo", "Av. Brasil 456, Valparaíso", -33.0458, -71.6197,
            "Galletas integrales pack x6", "Caja próxima a vencer", CategoriaProducto.ABARROTES_ENVASADOS,
            stock = 10, montoLiquido = 2000, precioNormal = 4500, horasOferta = -1, diasCaducidad = 15, kgCo2 = 1.4)
        val vino = lote(2, "Botillería El Puerto", "Av. Libertad 1200, Viña del Mar", -33.0150, -71.5400,
            "Vino tinto reserva 750 ml", "Etiqueta con detalle estético", CategoriaProducto.BEBIDAS_ALCOHOLICAS,
            stock = 6, montoLiquido = 4500, precioNormal = 7990, horasOferta = 12, diasCaducidad = 300, kgCo2 = 0.8)
        lote(2, "Botillería El Puerto", "Av. Libertad 1200, Viña del Mar", -33.0150, -71.5400,
            "Cerveza artesanal pack 4", "Botellas 330 ml", CategoriaProducto.BEBIDAS_ALCOHOLICAS,
            stock = 4, montoLiquido = 3500, precioNormal = 6800, horasOferta = 2, diasCaducidad = 40, kgCo2 = 0.9)

        voucher("CS-DEMO-0001", arroz, "Ana Pérez", "ana@correo.cl", 2, EstadoVoucher.ENTREGADO, ahora.minusDays(1))
        voucher("CS-DEMO-0002", vino, "Luis Rojas", "test@duocuc.cl", 1, EstadoVoucher.PENDIENTE, ahora)
        voucher("CS-DEMO-0003", arvejas, "Usuario Test", "test@duocuc.cl", 1, EstadoVoucher.PENDIENTE, ahora)
    }

    private fun lote(
        idProveedor: Long, tienda: String, direccion: String, lat: Double, lon: Double,
        nombre: String, descripcion: String, categoria: CategoriaProducto,
        stock: Int, montoLiquido: Int, precioNormal: Int, horasOferta: Long, diasCaducidad: Long, kgCo2: Double
    ): LoteOferta {
        val desglose = Precios.desglose(montoLiquido)
        val ahora = LocalDateTime.now()
        return lotes.save(
            LoteOferta(
                idProveedor = idProveedor, tiendaNombre = tienda, direccionRetiro = direccion,
                nombre = nombre, descripcion = descripcion, categoria = categoria, stock = stock,
                montoLiquido = desglose.montoLiquido, comisionCostoStock = desglose.comisionCostoStock,
                precioOferta = desglose.precioOferta, precioNormal = precioNormal,
                latitud = lat, longitud = lon,
                finOferta = ahora.plusHours(horasOferta), fechaCaducidad = ahora.plusDays(diasCaducidad),
                kgCo2EvitadoPorUnidad = kgCo2
            )
        )
    }

    private fun voucher(
        codigo: String, lote: LoteOferta, comprador: String, email: String,
        cantidad: Int, estado: EstadoVoucher, fecha: LocalDateTime
    ) {
        val subtotal = lote.precioOferta * cantidad
        val servicio = Precios.comisionServicio(subtotal)
        vouchers.save(
            Voucher(
                codigoQr = codigo, idTransaccionPago = "TX-$codigo", idLote = lote.id!!, idProveedor = lote.idProveedor,
                nombreProducto = lote.nombre, nombreComercio = lote.tiendaNombre,
                compradorNombre = comprador, compradorEmail = email, cantidadUnidades = cantidad,
                precioUnitario = lote.precioOferta, subtotal = subtotal, comisionServicio = servicio,
                montoTotalPagado = subtotal + servicio, montoLiquidoProveedor = lote.montoLiquido * cantidad,
                comisionCostoStock = lote.comisionCostoStock * cantidad,
                kgCo2Evitado = Precios.redondear(lote.kgCo2EvitadoPorUnidad * cantidad),
                requiereVerificacionMayorEdad = lote.categoria.requiereVerificacionEdad,
                estado = estado, fechaEmision = fecha,
                fechaEntrega = if (estado == EstadoVoucher.ENTREGADO) fecha.plusHours(2) else null
            )
        )
    }
}
