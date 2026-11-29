package cl.duoc.costostock.usuarios

import cl.duoc.costostock.usuarios.dto.LoginRequest
import cl.duoc.costostock.usuarios.dto.RegistroRequest
import cl.duoc.costostock.usuarios.exception.ApiException
import cl.duoc.costostock.usuarios.model.EstadoVerificacion
import cl.duoc.costostock.usuarios.model.Proveedor
import cl.duoc.costostock.usuarios.model.Rol
import cl.duoc.costostock.usuarios.model.Usuario
import cl.duoc.costostock.usuarios.repository.ProveedorRepository
import cl.duoc.costostock.usuarios.repository.UsuarioRepository
import cl.duoc.costostock.usuarios.service.AuthService
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.http.HttpStatus
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AuthServiceTest {

    private val usuarios = mockk<UsuarioRepository>()
    private val proveedores = mockk<ProveedorRepository>()
    private val encoder = BCryptPasswordEncoder(4)
    private lateinit var service: AuthService

    @BeforeEach
    fun preparar() {
        service = AuthService(usuarios, proveedores, encoder)
    }

    @Test
    fun `registra un comprador con la clave cifrada y el correo en minusculas`() {
        val guardado = slot<Usuario>()
        every { usuarios.existsByEmailIgnoreCase("ana@gmail.com") } returns false
        every { usuarios.save(capture(guardado)) } answers { guardado.captured.apply { id = 5 } }

        val respuesta = service.registrar(RegistroRequest("", " Ana@Gmail.com ", "clave123"))

        assertEquals(5L, respuesta.id)
        assertEquals("ana@gmail.com", respuesta.email)
        assertEquals("ana", respuesta.nombre)                 // si no envía nombre, se usa el del correo
        assertEquals(Rol.COMPRADOR, respuesta.rol)
        assertNotEquals("clave123", guardado.captured.passwordHash)
        assertTrue(encoder.matches("clave123", guardado.captured.passwordHash))
    }

    @Test
    fun `no permite registrar un correo repetido`() {
        every { usuarios.existsByEmailIgnoreCase(any()) } returns true
        val error = assertThrows<ApiException> { service.registrar(RegistroRequest("Ana", "ana@gmail.com", "123")) }
        assertEquals(HttpStatus.CONFLICT, error.status)
    }

    @Test
    fun `login correcto de un comprador`() {
        val usuario = Usuario(id = 1, nombre = "Test", email = "test@duocuc.cl", passwordHash = encoder.encode("123456")!!)
        every { usuarios.findByEmailIgnoreCase("test@duocuc.cl") } returns usuario

        val respuesta = service.login(LoginRequest("test@duocuc.cl", "123456"))

        assertEquals(1L, respuesta.id)
        assertNull(respuesta.idProveedor)
    }

    @Test
    fun `login de un comercio devuelve su id de proveedor`() {
        val usuario = Usuario(id = 2, nombre = "Minimarket", email = "m@c.cl", passwordHash = encoder.encode("abc")!!, rol = Rol.PROVEEDOR)
        val proveedor = Proveedor(id = 7, idUsuario = 2, nombreFantasia = "Minimarket Demo", estadoVerificacion = EstadoVerificacion.VALIDADO)
        every { usuarios.findByEmailIgnoreCase("m@c.cl") } returns usuario
        every { proveedores.findByIdUsuario(2) } returns proveedor

        val respuesta = service.login(LoginRequest("m@c.cl", "abc"))

        assertEquals(7L, respuesta.idProveedor)
        assertEquals("Minimarket Demo", respuesta.nombreComercio)
        assertEquals(EstadoVerificacion.VALIDADO, respuesta.estadoVerificacion)
    }

    @Test
    fun `login con clave incorrecta o correo inexistente responde 401`() {
        val usuario = Usuario(id = 1, email = "test@duocuc.cl", passwordHash = encoder.encode("123456")!!)
        every { usuarios.findByEmailIgnoreCase("test@duocuc.cl") } returns usuario
        every { usuarios.findByEmailIgnoreCase("nadie@duocuc.cl") } returns null

        assertEquals(HttpStatus.UNAUTHORIZED, assertThrows<ApiException> { service.login(LoginRequest("test@duocuc.cl", "mala")) }.status)
        assertEquals(HttpStatus.UNAUTHORIZED, assertThrows<ApiException> { service.login(LoginRequest("nadie@duocuc.cl", "x")) }.status)
    }

    @Test
    fun `login de una cuenta desactivada responde 403`() {
        val usuario = Usuario(id = 1, email = "a@b.cl", passwordHash = encoder.encode("123")!!, activo = false)
        every { usuarios.findByEmailIgnoreCase("a@b.cl") } returns usuario
        assertEquals(HttpStatus.FORBIDDEN, assertThrows<ApiException> { service.login(LoginRequest("a@b.cl", "123")) }.status)
    }
}
