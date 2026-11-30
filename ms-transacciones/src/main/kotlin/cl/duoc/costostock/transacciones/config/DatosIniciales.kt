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
@Component
class DatosIniciales(
    private val lotes: LoteOfertaRepository,
    private val vouchers: VoucherRepository
) : CommandLineRunner {

    override fun run(vararg args: String) {
        if (lotes.count() > 0) return
        val ahora = LocalDateTime.now()

        // --- LOCAL 1: Minimarket Demo (Valparaíso) | Lat: -33.0458, Lon: -71.6197 ---
        // 1. Arroz
        val arroz = lote(1, "Minimarket Demo", "Av. Brasil 456, Valparaíso", -33.0458, -71.6197,
            "Arroz grado 1 pack x6", "Bolsas de 1 kg selladas, sobrestock", CategoriaProducto.ABARROTES_ENVASADOS,
            8, 3000, 5990, 6, 60, 2.7, "https://http2.mlstatic.com/D_NQ_NP_816373-MLA108802497728_032026-O.webp")

        // 2. Arvejas
        val arvejas = lote(1, "Minimarket Demo", "Av. Brasil 456, Valparaíso", -33.0458, -71.6197,
            "Arvejas congeladas 1 kg", "Bolsa sellada, cadena de frío asegurada", CategoriaProducto.CONGELADOS,
            5, 1800, 3490, 3, 20, 2.0, "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcS_Vu7MyTpkl4LapHTQ1sLDNqMl4k53IyUBw9pqENjGBQ&s=10")

        // 3. Galletas
        lote(1, "Minimarket Demo", "Av. Brasil 456, Valparaíso", -33.0458, -71.6197,
            "Galletas integrales pack x6", "Caja próxima a vencer", CategoriaProducto.ABARROTES_ENVASADOS,
            10, 2000, 4500, -1, 15, 1.4, "https://images.unsplash.com/photo-1558961363-fa8fdf82db35?auto=format&fit=crop&w=500&q=60")


        // --- LOCAL 2: Botillería El Puerto (Viña del Mar) | Lat: -33.0150, Lon: -71.5400 ---
        // 4. Vino
        val vino = lote(2, "Botillería El Puerto", "Av. Libertad 1200, Viña del Mar", -33.0150, -71.5400,
            "Vino tinto reserva 750 ml", "Etiqueta con detalle estético", CategoriaProducto.BEBIDAS_ALCOHOLICAS,
            6, 4500, 7990, 12, 300, 0.8, "https://images.unsplash.com/photo-1584916201218-f4242ceb4809?auto=format&fit=crop&w=500&q=60")

        // 5. Cerveza
        lote(2, "Botillería El Puerto", "Av. Libertad 1200, Viña del Mar", -33.0150, -71.5400,
            "Cerveza artesanal pack 4", "Botellas 330 ml", CategoriaProducto.BEBIDAS_ALCOHOLICAS,
            4, 3500, 6800, 2, 40, 0.9, "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcSdFblPf9qyoF9oqwkBBzdzPMe62XFftiyty1a-sh2CcQ&s=10")

        // 14. Papas fritas (Movido al Local 2)
        lote(2, "Botillería El Puerto", "Av. Libertad 1200, Viña del Mar", -33.0150, -71.5400,
            "Snack papas fritas 200g", "Promoción de fin de semana", CategoriaProducto.ABARROTES_ENVASADOS,
            12, 1100, 2000, 24, 60, 0.8, "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcT0hmTHuZNCDtMMzckegIVrZQsO_TPc9POLOWbLvEeVng&s=10")


        // --- LOCAL 3: Supermercado La Costa (Concón) | Lat: -32.9250, Lon: -71.5270 ---
        // 6. Fideos
        lote(3, "Supermercado La Costa", "Av. Borgoño 15000, Concón", -32.9250, -71.5270,
            "Fideos espirales 400 g", "Paquete intacto, sobrestock de bodega", CategoriaProducto.ABARROTES_ENVASADOS,
            15, 700, 1290, 10, 180, 1.1, "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcQLwW6oKnwzMgrfKG7mBEH4S57SLqXPGkzQTBQ4RvqhKg&s=10")

        // 7. Aceite
        lote(3, "Supermercado La Costa", "Av. Borgoño 15000, Concón", -32.9250, -71.5270,
            "Aceite maravilla 1 L", "Botella sellada, cambio de formato", CategoriaProducto.ABARROTES_ENVASADOS,
            12, 1600, 2890, 8, 120, 1.5, "https://images.unsplash.com/photo-1474979266404-7eaacbcd87c5?auto=format&fit=crop&w=500&q=60")

        // 8. Atún
        lote(3, "Supermercado La Costa", "Av. Borgoño 15000, Concón", -32.9250, -71.5270,
            "Atún en agua lata 170g", "Lata con abolladura leve", CategoriaProducto.ABARROTES_ENVASADOS,
            20, 900, 1750, 24, 365, 0.6, "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcSqA006Beh3UzD4ahlC23RfGtQ7xlC5lpb78KI-d7_qSQ&s=10")


        // --- LOCAL 4: Almacén Los Pinos (Gómez Carreño, Viña del Mar) | Lat: -33.0010, Lon: -71.5280 ---
        // 9. Salsa de tomate
        lote(4, "Almacén Los Pinos", "Sector Gómez Carreño, Viña del Mar", -33.0010, -71.5280,
            "Salsa de tomate 200g", "Exceso de stock", CategoriaProducto.ABARROTES_ENVASADOS,
            30, 300, 650, 48, 90, 0.4, "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcQaDLNqsga53jqxGa6YYW3isnUQA_HEiGT3XX5IpC3fGQ&s")

        // 10. Harina
        lote(4, "Almacén Los Pinos", "Sector Gómez Carreño, Viña del Mar", -33.0010, -71.5280,
            "Harina sin polvos 1 kg", "Bolsa con pequeño parche, producto intacto", CategoriaProducto.ABARROTES_ENVASADOS,
            10, 800, 1490, 12, 45, 1.2, "https://images.unsplash.com/photo-1509440159596-0249088772ff?auto=format&fit=crop&w=500&q=60")

        // 11. Café
        lote(4, "Almacén Los Pinos", "Sector Gómez Carreño, Viña del Mar", -33.0010, -71.5280,
            "Café instantáneo 100g", "Próximo a fecha de consumo preferente", CategoriaProducto.ABARROTES_ENVASADOS,
            5, 2500, 4200, 24, 30, 0.9, "https://images.unsplash.com/photo-1559525839-b184a4d698c7?auto=format&fit=crop&w=500&q=60")


        // --- LOCAL 5: Panadería El Sol (Centro Viña) | Lat: -33.0250, Lon: -71.5520 ---
        // 12. Mermelada
        lote(5, "Panadería El Sol", "Calle Valparaíso 500, Viña del Mar", -33.0250, -71.5520,
            "Mermelada de durazno 250g", "Etiqueta dañada", CategoriaProducto.ABARROTES_ENVASADOS,
            8, 1200, 2100, 48, 150, 0.7, "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcSoLLHbcL3x02iydQoXvDjdGISKAoYqWQx02BmIilBRTQ&s=10")

        // 13. Té
        lote(5, "Panadería El Sol", "Calle Valparaíso 500, Viña del Mar", -33.0250, -71.5520,
            "Té negro 100 bolsitas", "Caja aplastada", CategoriaProducto.ABARROTES_ENVASADOS,
            14, 1500, 2990, 72, 200, 0.5, "https://images.unsplash.com/photo-1563911892437-1feda0179e1b?auto=format&fit=crop&w=500&q=60")

        // 15. Bebida Cola (Movido al Local 5)
        lote(5, "Panadería El Sol", "Calle Valparaíso 500, Viña del Mar", -33.0250, -71.5520,
            "Bebida Cola 3 Litros", "Exceso de stock, venta rápida", CategoriaProducto.ABARROTES_ENVASADOS,
            15, 1800, 3100, 24, 180, 1.3, "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcRHidVjBkLfI27erzz2DNlZ3cbGiiM1Bjj4r_oECr5YqK15rf8czqp1JnD5&s=10")

        // Vouchers de prueba vinculados a los productos declarados en variables
        voucher("CS-DEMO-0001", arroz, "Ana Pérez", "ana@correo.cl", 2, EstadoVoucher.ENTREGADO, ahora.minusDays(1))
        voucher("CS-DEMO-0002", vino, "Luis Rojas", "test@duocuc.cl", 1, EstadoVoucher.PENDIENTE, ahora)
        voucher("CS-DEMO-0003", arvejas, "Usuario Test", "test@duocuc.cl", 1, EstadoVoucher.PENDIENTE, ahora)
    }

    private fun lote(
        idProveedor: Long, tienda: String, direccion: String, lat: Double, lon: Double,
        nombre: String, descripcion: String, categoria: CategoriaProducto,
        stock: Int, montoLiquido: Int, precioNormal: Int, horasOferta: Long, diasCaducidad: Long, kgCo2: Double,
        urlFoto: String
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
                kgCo2EvitadoPorUnidad = kgCo2,
                fotoBase64 = urlFoto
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