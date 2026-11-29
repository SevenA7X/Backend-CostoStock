package cl.duoc.costostock.usuarios.repository

import cl.duoc.costostock.usuarios.model.EstadoVerificacion
import cl.duoc.costostock.usuarios.model.Proveedor
import cl.duoc.costostock.usuarios.model.Usuario
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

@Repository
interface UsuarioRepository : JpaRepository<Usuario, Long> {
    fun findByEmailIgnoreCase(email: String): Usuario?
    fun existsByEmailIgnoreCase(email: String): Boolean
}

@Repository
interface ProveedorRepository : JpaRepository<Proveedor, Long> {
    fun findByIdUsuario(idUsuario: Long): Proveedor?
    fun existsByRutComercial(rutComercial: String): Boolean
    fun findByEstadoVerificacion(estado: EstadoVerificacion): List<Proveedor>
}
