package cl.duoc.costostock.usuarios.dto

import cl.duoc.costostock.usuarios.model.EstadoVerificacion
import cl.duoc.costostock.usuarios.model.Proveedor
import cl.duoc.costostock.usuarios.model.Rol
import cl.duoc.costostock.usuarios.model.Usuario
import jakarta.validation.constraints.Email
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size

// ---------- Entrada (JSON que envía la app) ----------

// RegistroScreen: nombre (opcional), email y contraseña
data class RegistroRequest(
    val nombre: String = "",
    @field:NotBlank(message = "El email es obligatorio")
    @field:Email(message = "Formato de correo inválido")
    val email: String = "",
    @field:NotBlank(message = "La contraseña es obligatoria")
    @field:Size(min = 3, message = "La contraseña debe tener al menos 3 caracteres")
    val password: String = ""
)

// LoginScreen: correo y contraseña
data class LoginRequest(
    @field:NotBlank(message = "El email es obligatorio")
    val email: String = "",
    @field:NotBlank(message = "La contraseña es obligatoria")
    val password: String = ""
)

// Editar el propio perfil (los campos vacíos no se cambian)
data class ActualizarUsuarioRequest(
    val nombre: String? = null,
    @field:Size(min = 3, message = "La contraseña debe tener al menos 3 caracteres")
    val password: String? = null
)

// ---------- Salida (lo que responde el microservicio) ----------

data class UsuarioResponse(
    val id: Long,
    val nombre: String,
    val email: String,
    val rol: Rol,
    val activo: Boolean,
    val idProveedor: Long? = null,
    val nombreComercio: String? = null,
    val estadoVerificacion: EstadoVerificacion? = null
) {
    companion object {
        fun de(u: Usuario, proveedor: Proveedor? = null) = UsuarioResponse(
            id = u.id!!,
            nombre = u.nombre,
            email = u.email,
            rol = u.rol,
            activo = u.activo,
            idProveedor = proveedor?.id,
            nombreComercio = proveedor?.nombreFantasia,
            estadoVerificacion = proveedor?.estadoVerificacion
        )
    }
}
