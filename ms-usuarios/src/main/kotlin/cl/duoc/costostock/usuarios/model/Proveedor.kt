package cl.duoc.costostock.usuarios.model

import jakarta.persistence.*
import java.time.LocalDateTime

enum class EstadoVerificacion { PENDIENTE, VALIDADO, RECHAZADO }

// Comercio formalizado (mismos campos que RegistroProveedorScreen y el contrato "Proveedor" de la app)
@Entity
@Table(name = "proveedores")
class Proveedor(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null,

    var idUsuario: Long = 0,

    @Column(unique = true, nullable = false)
    var rutComercial: String = "",

    var razonSocial: String = "",
    var nombreFantasia: String = "",
    var direccionSucursal: String = "",
    var referenciaLocal: String = "",
    var telefono: String = "",
    var patenteComercial: String = "",
    var correo: String = "",
    var latitud: Double = 0.0,
    var longitud: Double = 0.0,
    var horarioAtencion: String = "09:00 - 20:00",

    @Enumerated(EnumType.STRING)
    var estadoVerificacion: EstadoVerificacion = EstadoVerificacion.PENDIENTE,

    var fechaRegistro: LocalDateTime = LocalDateTime.now()
) {
    val validadoPorAdminWeb: Boolean
        get() = estadoVerificacion == EstadoVerificacion.VALIDADO
}
