package cl.duoc.costostock.usuarios.dto

import cl.duoc.costostock.usuarios.model.EstadoVerificacion
import cl.duoc.costostock.usuarios.model.Proveedor
import jakarta.validation.constraints.Email
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Size

// RegistroProveedorScreen: RUT, razón social, nombre del local, dirección, teléfono, patente, correo y contraseña
data class RegistroProveedorRequest(
    @field:NotBlank(message = "El RUT es obligatorio")
    val rutComercial: String = "",
    @field:NotBlank(message = "La razón social es obligatoria")
    val razonSocial: String = "",
    val nombreFantasia: String = "",
    val direccionSucursal: String = "",
    val referenciaLocal: String = "",
    val telefono: String = "",
    val patenteComercial: String = "",
    @field:NotBlank(message = "El correo es obligatorio")
    @field:Email(message = "Formato de correo inválido")
    val email: String = "",
    @field:NotBlank(message = "La contraseña es obligatoria")
    @field:Size(min = 3, message = "La contraseña debe tener al menos 3 caracteres")
    val password: String = "",
    val latitud: Double? = null,
    val longitud: Double? = null,
    val horarioAtencion: String? = null
)

// Edición de los datos del comercio (los campos nulos no se cambian)
data class ActualizarProveedorRequest(
    val razonSocial: String? = null,
    val nombreFantasia: String? = null,
    val direccionSucursal: String? = null,
    val referenciaLocal: String? = null,
    val telefono: String? = null,
    val patenteComercial: String? = null,
    val latitud: Double? = null,
    val longitud: Double? = null,
    val horarioAtencion: String? = null
)

// Decisión del administrador: VALIDADO o RECHAZADO
data class VerificacionRequest(
    @field:NotNull(message = "El estado es obligatorio")
    val estado: EstadoVerificacion? = null
)

data class ProveedorResponse(
    val id: Long,
    val idUsuario: Long,
    val rutComercial: String,
    val razonSocial: String,
    val nombreFantasia: String,
    val direccionSucursal: String,
    val referenciaLocal: String,
    val telefono: String,
    val patenteComercial: String,
    val correo: String,
    val latitud: Double,
    val longitud: Double,
    val horarioAtencion: String,
    val estadoVerificacion: EstadoVerificacion,
    val validadoPorAdminWeb: Boolean
) {
    companion object {
        fun de(p: Proveedor) = ProveedorResponse(
            id = p.id!!,
            idUsuario = p.idUsuario,
            rutComercial = p.rutComercial,
            razonSocial = p.razonSocial,
            nombreFantasia = p.nombreFantasia,
            direccionSucursal = p.direccionSucursal,
            referenciaLocal = p.referenciaLocal,
            telefono = p.telefono,
            patenteComercial = p.patenteComercial,
            correo = p.correo,
            latitud = p.latitud,
            longitud = p.longitud,
            horarioAtencion = p.horarioAtencion,
            estadoVerificacion = p.estadoVerificacion,
            validadoPorAdminWeb = p.validadoPorAdminWeb
        )
    }
}
