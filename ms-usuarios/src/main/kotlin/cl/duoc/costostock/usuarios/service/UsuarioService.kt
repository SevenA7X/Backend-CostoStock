package cl.duoc.costostock.usuarios.service

import cl.duoc.costostock.usuarios.dto.ActualizarUsuarioRequest
import cl.duoc.costostock.usuarios.dto.UsuarioResponse
import cl.duoc.costostock.usuarios.exception.ApiException
import cl.duoc.costostock.usuarios.model.Usuario
import cl.duoc.costostock.usuarios.repository.ProveedorRepository
import cl.duoc.costostock.usuarios.repository.UsuarioRepository
import org.springframework.http.HttpStatus
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

// CRUD de cuentas de usuario
@Service
class UsuarioService(
    private val usuarios: UsuarioRepository,
    private val proveedores: ProveedorRepository,
    private val encoder: PasswordEncoder
) {
    @Transactional(readOnly = true)
    fun listar(): List<UsuarioResponse> =
        usuarios.findAll().map { UsuarioResponse.de(it, proveedores.findByIdUsuario(it.id!!)) }

    @Transactional(readOnly = true)
    fun obtener(id: Long): UsuarioResponse {
        val usuario = buscar(id)
        return UsuarioResponse.de(usuario, proveedores.findByIdUsuario(id))
    }

    @Transactional
    fun actualizar(id: Long, req: ActualizarUsuarioRequest): UsuarioResponse {
        val usuario = buscar(id)
        req.nombre?.trim()?.takeIf { it.isNotEmpty() }?.let { usuario.nombre = it }
        req.password?.takeIf { it.isNotEmpty() }?.let { usuario.passwordHash = encoder.encode(it)!! }
        return UsuarioResponse.de(usuarios.save(usuario), proveedores.findByIdUsuario(id))
    }

    @Transactional
    fun cambiarEstado(id: Long, activo: Boolean): UsuarioResponse {
        val usuario = buscar(id)
        usuario.activo = activo
        return UsuarioResponse.de(usuarios.save(usuario), proveedores.findByIdUsuario(id))
    }

    // Elimina la cuenta y, si es un comercio, también sus datos de proveedor
    @Transactional
    fun eliminar(id: Long) {
        val usuario = buscar(id)
        proveedores.findByIdUsuario(id)?.let { proveedores.delete(it) }
        usuarios.delete(usuario)
    }

    private fun buscar(id: Long): Usuario =
        usuarios.findById(id).orElseThrow { ApiException(HttpStatus.NOT_FOUND, "No existe el usuario con id $id") }
}
