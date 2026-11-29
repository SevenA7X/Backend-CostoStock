package cl.duoc.costostock.transacciones.model

import jakarta.persistence.*
import java.time.LocalDateTime

// Mismas categorías que el enum CategoriaProducto de la app
enum class CategoriaProducto(val requiereVerificacionEdad: Boolean, val kgCo2ReferencialPorUnidad: Double) {
    ABARROTES_ENVASADOS(false, 1.2),
    CONGELADOS(false, 2.0),
    FERRETERIA(false, 0.5),
    FARMACIA(true, 0.3),
    BEBIDAS_ALCOHOLICAS(true, 0.8)
}

// Mismos estados que usa la app (VoucherNetwork.estado)
enum class EstadoVoucher { PENDIENTE, ENTREGADO, EXPIRADO_CANCELADO }

// Lote / oferta publicada por un comercio
@Entity
@Table(name = "lotes_oferta")
class LoteOferta(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null,

    var idProveedor: Long = 0,
    var tiendaNombre: String = "",
    var direccionRetiro: String = "",

    var nombre: String = "",
    var descripcion: String = "",

    @Enumerated(EnumType.STRING)
    var categoria: CategoriaProducto = CategoriaProducto.ABARROTES_ENVASADOS,

    var stock: Int = 0,

    // Desglose de precio: monto líquido del comercio + 10 % de comisión CostoStock = precio de oferta
    var montoLiquido: Int = 0,
    var comisionCostoStock: Int = 0,
    var precioOferta: Int = 0,
    var precioNormal: Int = 0,

    var latitud: Double = 0.0,
    var longitud: Double = 0.0,
    var finOferta: LocalDateTime = LocalDateTime.now(),
    var fechaCaducidad: LocalDateTime = LocalDateTime.now(),
    var fechaPublicacion: LocalDateTime = LocalDateTime.now(),

    // Impacto ambiental (Open Food Facts o estimación por categoría)
    var kgCo2EvitadoPorUnidad: Double = 0.0,
    var fuenteCo2: String = "ESTIMACION_CATEGORIA",
    var codigoBarras: String? = null,
    var marca: String? = null,
    var ecoScore: String? = null,

    // Foto nativa tomada con la cámara (JPEG/PNG en Base64)
    @Column(length = 2_000_000)
    var fotoBase64: String? = null,

    var activo: Boolean = true
) {
    val esAlcohol: Boolean get() = categoria == CategoriaProducto.BEBIDAS_ALCOHOLICAS
}

// Voucher digital de retiro (se genera al confirmar la compra en el checkout)
@Entity
@Table(name = "vouchers")
class Voucher(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null,

    @Column(unique = true, nullable = false)
    var codigoQr: String = "",

    var idTransaccionPago: String = "",
    var idLote: Long = 0,
    var idProveedor: Long = 0,
    var nombreProducto: String = "",
    var nombreComercio: String = "",

    var compradorNombre: String = "",
    var compradorEmail: String = "",
    var compradorTelefono: String = "",

    var cantidadUnidades: Int = 1,
    var precioUnitario: Int = 0,
    var subtotal: Int = 0,
    var comisionServicio: Int = 0,          // 5 % que paga el comprador
    var montoTotalPagado: Int = 0,
    var montoLiquidoProveedor: Int = 0,     // lo que recibe el comercio
    var comisionCostoStock: Int = 0,        // 10 % sobre el monto líquido

    var kgCo2Evitado: Double = 0.0,
    var requiereVerificacionMayorEdad: Boolean = false,

    @Enumerated(EnumType.STRING)
    var estado: EstadoVoucher = EstadoVoucher.PENDIENTE,

    var fechaEmision: LocalDateTime = LocalDateTime.now(),
    var fechaEntrega: LocalDateTime? = null
)
