package cl.duoc.costostock.usuarios.service

import cl.duoc.costostock.usuarios.dto.ActualizarProveedorRequest
import cl.duoc.costostock.usuarios.dto.ProveedorResponse
import cl.duoc.costostock.usuarios.dto.RegistroProveedorRequest
import cl.duoc.costostock.usuarios.exception.ApiException
import cl.duoc.costostock.usuarios.model.EstadoVerificacion
import cl.duoc.costostock.usuarios.model.Proveedor
import cl.duoc.costostock.usuarios.model.Rol
import cl.duoc.costostock.usuarios.model.Usuario
import cl.duoc.costostock.usuarios.repository.ProveedorRepository
import cl.duoc.costostock.usuarios.repository.UsuarioRepository
import cl.duoc.costostock.usuarios.util.RutValidator
import org.springframework.beans.factory.annotation.Value
import org.springframework.http.HttpStatus
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class ProveedorService(
    private val usuarios: UsuarioRepository,
    private val proveedores: ProveedorRepository,
    private val encoder: PasswordEncoder,
    @Value("\${app.proveedores.auto-validar:true}") private val autoValidar: Boolean
) {
    companion object {
        // Ubicación por defecto si el comercio no envía coordenadas (Valparaíso)
        const val LATITUD_DEFECTO = -33.0458
        const val LONGITUD_DEFECTO = -71.6197
    }

    // Registro de comercio (RegistroProveedorScreen): crea la cuenta PROVEEDOR y sus datos comerciales
    @Transactional
    fun registrar(req: RegistroProveedorRequest): ProveedorResponse {
        if (!RutValidator.esValido(req.rutComercial)) {
            throw ApiException(HttpStatus.BAD_REQUEST, "El RUT ${req.rutComercial} no es válido")
        }
        val rut = RutValidator.normalizar(req.rutComercial)
        if (proveedores.existsByRutComercial(rut)) {
            throw ApiException(HttpStatus.CONFLICT, "Ya existe un comercio registrado con el RUT $rut")
        }
        val email = req.email.trim().lowercase()
        if (usuarios.existsByEmailIgnoreCase(email)) {
            throw ApiException(HttpStatus.CONFLICT, "Ya existe una cuenta con el correo $email")
        }

        val nombreLocal = req.nombreFantasia.trim().ifBlank { req.razonSocial.trim() }
        val usuario = usuarios.save(
            Usuario(nombre = nombreLocal, email = email, passwordHash = encoder.encode(req.password)!!, rol = Rol.PROVEEDOR)
        )
        val proveedor = proveedores.save(
            Proveedor(
                idUsuario = usuario.id!!,
                rutComercial = rut,
                razonSocial = req.razonSocial.trim(),
                nombreFantasia = nombreLocal,
                direccionSucursal = req.direccionSucursal.trim(),
                referenciaLocal = req.referenciaLocal.trim(),
                telefono = req.telefono.trim(),
                patenteComercial = req.patenteComercial.trim(),
                correo = email,
                latitud = req.latitud ?: LATITUD_DEFECTO,
                longitud = req.longitud ?: LONGITUD_DEFECTO,
                horarioAtencion = req.horarioAtencion?.takeIf { it.isNotBlank() } ?: "09:00 - 20:00",
                estadoVerificacion = if (autoValidar) EstadoVerificacion.VALIDADO else EstadoVerificacion.PENDIENTE
            )
        )
        return ProveedorResponse.de(proveedor)
    }

    @Transactional(readOnly = true)
    fun listar(estado: EstadoVerificacion?): List<ProveedorResponse> {
        val lista = if (estado != null) proveedores.findByEstadoVerificacion(estado) else proveedores.findAll()
        return lista.map { ProveedorResponse.de(it) }
    }

    // Lo consulta ms-transacciones antes de publicar un lote
    @Transactional(readOnly = true)
    fun obtener(id: Long): ProveedorResponse = ProveedorResponse.de(buscar(id))

    @Transactional
    fun actualizar(id: Long, req: ActualizarProveedorRequest): ProveedorResponse {
        val p = buscar(id)
        req.razonSocial?.trim()?.takeIf { it.isNotEmpty() }?.let { p.razonSocial = it }
        req.nombreFantasia?.trim()?.takeIf { it.isNotEmpty() }?.let { p.nombreFantasia = it }
        req.direccionSucursal?.trim()?.let { p.direccionSucursal = it }
        req.referenciaLocal?.trim()?.let { p.referenciaLocal = it }
        req.telefono?.trim()?.let { p.telefono = it }
        req.patenteComercial?.trim()?.let { p.patenteComercial = it }
        req.horarioAtencion?.trim()?.takeIf { it.isNotEmpty() }?.let { p.horarioAtencion = it }
        req.latitud?.let { p.latitud = it }
        req.longitud?.let { p.longitud = it }
        return ProveedorResponse.de(proveedores.save(p))
    }

    // Decisión del administrador web: VALIDADO o RECHAZADO
    @Transactional
    fun verificar(id: Long, estado: EstadoVerificacion): ProveedorResponse {
        val p = buscar(id)
        p.estadoVerificacion = estado
        return ProveedorResponse.de(proveedores.save(p))
    }

    // Elimina el comercio y su cuenta de acceso
    @Transactional
    fun eliminar(id: Long) {
        val p = buscar(id)
        proveedores.delete(p)
        usuarios.findById(p.idUsuario).ifPresent { usuarios.delete(it) }
    }

    private fun buscar(id: Long): Proveedor =
        proveedores.findById(id).orElseThrow { ApiException(HttpStatus.NOT_FOUND, "No existe el comercio con id $id") }
}
