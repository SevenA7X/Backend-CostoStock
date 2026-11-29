package cl.duoc.costostock.usuarios.service

import cl.duoc.costostock.usuarios.dto.LoginRequest
import cl.duoc.costostock.usuarios.dto.RegistroRequest
import cl.duoc.costostock.usuarios.dto.UsuarioResponse
import cl.duoc.costostock.usuarios.exception.ApiException
import cl.duoc.costostock.usuarios.model.Rol
import cl.duoc.costostock.usuarios.model.Usuario
import cl.duoc.costostock.usuarios.repository.ProveedorRepository
import cl.duoc.costostock.usuarios.repository.UsuarioRepository
import org.springframework.http.HttpStatus
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class AuthService(
    private val usuarios: UsuarioRepository,
    private val proveedores: ProveedorRepository,
    private val encoder: PasswordEncoder
) {
    // Registro de comprador (RegistroScreen)
    @Transactional
    fun registrar(req: RegistroRequest): UsuarioResponse {
        val email = req.email.trim().lowercase()
        if (usuarios.existsByEmailIgnoreCase(email)) {
            throw ApiException(HttpStatus.CONFLICT, "Ya existe una cuenta con el correo $email")
        }
        val nombre = req.nombre.trim().ifBlank { email.substringBefore("@") }
        val usuario = usuarios.save(
            Usuario(nombre = nombre, email = email, passwordHash = encoder.encode(req.password)!!, rol = Rol.COMPRADOR)
        )
        return UsuarioResponse.de(usuario)
    }

    // Inicio de sesión (LoginScreen). Si es un comercio, también devuelve su id de proveedor.
    @Transactional(readOnly = true)
    fun login(req: LoginRequest): UsuarioResponse {
        val usuario = usuarios.findByEmailIgnoreCase(req.email.trim())
        if (usuario == null || !encoder.matches(req.password, usuario.passwordHash)) {
            throw ApiException(HttpStatus.UNAUTHORIZED, "Correo y/o contraseña incorrectos")
        }
        if (!usuario.activo) {
            throw ApiException(HttpStatus.FORBIDDEN, "La cuenta está desactivada")
        }
        val proveedor = if (usuario.rol == Rol.PROVEEDOR) proveedores.findByIdUsuario(usuario.id!!) else null
        return UsuarioResponse.de(usuario, proveedor)
    }
}
