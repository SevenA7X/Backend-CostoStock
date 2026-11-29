package cl.duoc.costostock.transacciones

import cl.duoc.costostock.transacciones.model.CategoriaProducto
import cl.duoc.costostock.transacciones.model.EstadoVoucher
import cl.duoc.costostock.transacciones.model.LoteOferta
import cl.duoc.costostock.transacciones.model.Voucher
import java.time.LocalDateTime

// Datos de prueba reutilizables
object Datos {
    // JPEG real de 8x8 px en Base64 (como el que envía la cámara de la app)
    const val FOTO_JPEG = "/9j/4AAQSkZJRgABAQAAAQABAAD/2wBDABALDA4MChAODQ4SERATGCgaGBYWGDEjJR0oOjM9PDkzODdASFxOQERXRTc4UG1RV19iZ2hnPk1xeXBkeFxlZ2P/2wBDARESEhgVGC8aGi9jQjhCY2NjY2NjY2NjY2NjY2NjY2NjY2NjY2NjY2NjY2NjY2NjY2NjY2NjY2NjY2NjY2NjY2P/wAARCAAIAAgDASIAAhEBAxEB/8QAHwAAAQUBAQEBAQEAAAAAAAAAAAECAwQFBgcICQoL/8QAtRAAAgEDAwIEAwUFBAQAAAF9AQIDAAQRBRIhMUEGE1FhByJxFDKBkaEII0KxwRVS0fAkM2JyggkKFhcYGRolJicoKSo0NTY3ODk6Q0RFRkdISUpTVFVWV1hZWmNkZWZnaGlqc3R1dnd4eXqDhIWGh4iJipKTlJWWl5iZmqKjpKWmp6ipqrKztLW2t7i5usLDxMXGx8jJytLT1NXW19jZ2uHi4+Tl5ufo6erx8vP09fb3+Pn6/8QAHwEAAwEBAQEBAQEBAQAAAAAAAAECAwQFBgcICQoL/8QAtREAAgECBAQDBAcFBAQAAQJ3AAECAxEEBSExBhJBUQdhcRMiMoEIFEKRobHBCSMzUvAVYnLRChYkNOEl8RcYGRomJygpKjU2Nzg5OkNERUZHSElKU1RVVldYWVpjZGVmZ2hpanN0dXZ3eHl6goOEhYaHiImKkpOUlZaXmJmaoqOkpaanqKmqsrO0tba3uLm6wsPExcbHyMnK0tPU1dbX2Nna4uPk5ebn6Onq8vP09fb3+Pn6/9oADAMBAAIRAxEAPwDNooorkPPP/9k="

    fun lote(
        id: Long = 1,
        idProveedor: Long = 1,
        stock: Int = 10,
        categoria: CategoriaProducto = CategoriaProducto.ABARROTES_ENVASADOS,
        finOferta: LocalDateTime = LocalDateTime.now().plusHours(3),
        fechaCaducidad: LocalDateTime = LocalDateTime.now().plusDays(10),
        activo: Boolean = true,
        lat: Double = -33.0458,
        lon: Double = -71.6197,
        foto: String? = null
    ) = LoteOferta(
        id = id, idProveedor = idProveedor, tiendaNombre = "Minimarket Demo", direccionRetiro = "Av. Brasil 456",
        nombre = "Arroz pack x6", descripcion = "Sellado", categoria = categoria, stock = stock,
        montoLiquido = 3000, comisionCostoStock = 300, precioOferta = 3300, precioNormal = 5990,
        latitud = lat, longitud = lon, finOferta = finOferta, fechaCaducidad = fechaCaducidad,
        kgCo2EvitadoPorUnidad = 1.2, activo = activo, fotoBase64 = foto
    )

    fun voucher(
        id: Long = 1,
        estado: EstadoVoucher = EstadoVoucher.PENDIENTE,
        idProveedor: Long = 1,
        cantidad: Int = 2,
        fecha: LocalDateTime = LocalDateTime.now()
    ) = Voucher(
        id = id, codigoQr = "CS-TEST000$id", idTransaccionPago = "TX-1", idLote = 1, idProveedor = idProveedor,
        nombreProducto = "Arroz pack x6", nombreComercio = "Minimarket Demo",
        compradorNombre = "Ana", compradorEmail = "ana@correo.cl", cantidadUnidades = cantidad,
        precioUnitario = 3300, subtotal = 3300 * cantidad, comisionServicio = 165 * cantidad,
        montoTotalPagado = 3465 * cantidad, montoLiquidoProveedor = 3000 * cantidad, comisionCostoStock = 300 * cantidad,
        kgCo2Evitado = 1.2 * cantidad, estado = estado, fechaEmision = fecha
    )
}
