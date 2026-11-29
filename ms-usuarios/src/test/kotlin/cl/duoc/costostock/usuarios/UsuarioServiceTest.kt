package cl.duoc.costostock.usuarios

import cl.duoc.costostock.usuarios.dto.ActualizarUsuarioRequest
import cl.duoc.costostock.usuarios.exception.ApiException
import cl.duoc.costostock.usuarios.model.Proveedor
import cl.duoc.costostock.usuarios.model.Rol
import cl.duoc.costostock.usuarios.model.Usuario
import cl.duoc.costostock.usuarios.repository.ProveedorRepository
import cl.duoc.costostock.usuarios.repository.UsuarioRepository
import cl.duoc.costostock.usuarios.service.UsuarioService
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import io.mockk.verify
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.http.HttpStatus
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import java.util.Optional
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class UsuarioServiceTest {

    private val usuarios = mockk<UsuarioRepository>()
    private val proveedores = mockk<ProveedorRepository>()
    private val encoder = BCryptPasswordEncoder(4)
    private val service = UsuarioService(usuarios, proveedores, encoder)

    private fun usuario(id: Long = 1, rol: Rol = Rol.COMPRADOR) =
        Usuario(id = id, nombre = "Ana", email = "ana@gmail.com", passwordHash = encoder.encode("123")!!, rol = rol)

    @Test
    fun `lista y obtiene usuarios`() {
        every { usuarios.findAll() } returns listOf(usuario(1), usuario(2, Rol.PROVEEDOR))
        every { proveedores.findByIdUsuario(1) } returns null
        every { proveedores.findByIdUsuario(2) } returns Proveedor(id = 9, idUsuario = 2, nombreFantasia = "Local")
        every { usuarios.findById(2) } returns Optional.of(usuario(2, Rol.PROVEEDOR))

        assertEquals(2, service.listar().size)
        assertEquals(9L, service.obtener(2).idProveedor)
    }

    @Test
    fun `usuario inexistente responde 404`() {
        every { usuarios.findById(99) } returns Optional.empty()
        assertEquals(HttpStatus.NOT_FOUND, assertThrows<ApiException> { service.obtener(99) }.status)
    }

    @Test
    fun `actualiza nombre y clave, e ignora campos vacios`() {
        val u = usuario()
        every { usuarios.findById(1) } returns Optional.of(u)
        every { usuarios.save(u) } returns u
        every { proveedores.findByIdUsuario(1) } returns null

        service.actualizar(1, ActualizarUsuarioRequest(nombre = "Ana María", password = "nueva"))
        assertEquals("Ana María", u.nombre)
        assertTrue(encoder.matches("nueva", u.passwordHash))

        service.actualizar(1, ActualizarUsuarioRequest(nombre = "  ", password = ""))
        assertEquals("Ana María", u.nombre)
    }

    @Test
    fun `desactiva una cuenta`() {
        val u = usuario()
        every { usuarios.findById(1) } returns Optional.of(u)
        every { usuarios.save(u) } returns u
        every { proveedores.findByIdUsuario(1) } returns null

        assertFalse(service.cambiarEstado(1, false).activo)
    }

    @Test
    fun `eliminar un comercio borra tambien sus datos de proveedor`() {
        val u = usuario(2, Rol.PROVEEDOR)
        val p = Proveedor(id = 9, idUsuario = 2)
        every { usuarios.findById(2) } returns Optional.of(u)
        every { proveedores.findByIdUsuario(2) } returns p
        every { proveedores.delete(p) } just runs
        every { usuarios.delete(u) } just runs

        service.eliminar(2)

        verify { proveedores.delete(p) }
        verify { usuarios.delete(u) }
    }

    @Test
    fun `eliminar un comprador no toca proveedores`() {
        val u = usuario(1)
        every { usuarios.findById(1) } returns Optional.of(u)
        every { proveedores.findByIdUsuario(1) } returns null
        every { usuarios.delete(u) } just runs

        service.eliminar(1)

        verify(exactly = 0) { proveedores.delete(any()) }
    }
}
