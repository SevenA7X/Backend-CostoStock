package cl.duoc.costostock.usuarios.model

import jakarta.persistence.*
import java.time.LocalDateTime

enum class Rol { COMPRADOR, PROVEEDOR }

// Cuenta de acceso a la app (comprador o comercio)
@Entity
@Table(name = "usuarios")
class Usuario(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null,

    var nombre: String = "",

    @Column(unique = true, nullable = false)
    var email: String = "",

    // Nunca se guarda la contraseña: solo su hash BCrypt
    var passwordHash: String = "",

    @Enumerated(EnumType.STRING)
    var rol: Rol = Rol.COMPRADOR,

    var activo: Boolean = true,
    var fechaRegistro: LocalDateTime = LocalDateTime.now()
)
