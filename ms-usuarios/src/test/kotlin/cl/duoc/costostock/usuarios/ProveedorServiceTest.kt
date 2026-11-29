package cl.duoc.costostock.usuarios

import cl.duoc.costostock.usuarios.dto.ActualizarProveedorRequest
import cl.duoc.costostock.usuarios.dto.RegistroProveedorRequest
import cl.duoc.costostock.usuarios.exception.ApiException
import cl.duoc.costostock.usuarios.model.EstadoVerificacion
import cl.duoc.costostock.usuarios.model.Proveedor
import cl.duoc.costostock.usuarios.model.Rol
import cl.duoc.costostock.usuarios.model.Usuario
import cl.duoc.costostock.usuarios.repository.ProveedorRepository
import cl.duoc.costostock.usuarios.repository.UsuarioRepository
import cl.duoc.costostock.usuarios.service.ProveedorService
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import io.mockk.slot
import io.mockk.verify
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.http.HttpStatus
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import java.util.Optional
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ProveedorServiceTest {

    private val usuarios = mockk<UsuarioRepository>()
    private val proveedores = mockk<ProveedorRepository>()
    private val encoder = BCryptPasswordEncoder(4)

    private fun service(autoValidar: Boolean = true) = ProveedorService(usuarios, proveedores, encoder, autoValidar)

    private fun solicitud(rut: String = "76.123.456-0") = RegistroProveedorRequest(
        rutComercial = rut, razonSocial = "Comercial El Puerto SpA", nombreFantasia = "",
        direccionSucursal = "Av. Brasil 456", telefono = "+56911112222", patenteComercial = "PAT-1",
        email = "Local@Puerto.cl", password = "abc123"
    )

    private fun prepararGuardado(): Pair<io.mockk.CapturingSlot<Usuario>, io.mockk.CapturingSlot<Proveedor>> {
        val u = slot<Usuario>()
        val p = slot<Proveedor>()
        every { proveedores.existsByRutComercial(any()) } returns false
        every { usuarios.existsByEmailIgnoreCase(any()) } returns false
        every { usuarios.save(capture(u)) } answers { u.captured.apply { id = 20 } }
        every { proveedores.save(capture(p)) } answers { p.captured.apply { id = 3 } }
        return u to p
    }

    @Test
    fun `registra un comercio validado con su cuenta PROVEEDOR`() {
        val (u, p) = prepararGuardado()

        val respuesta = service().registrar(solicitud())

        assertEquals(3L, respuesta.id)
        assertEquals("76123456-0", respuesta.rutComercial)
        assertEquals("Comercial El Puerto SpA", respuesta.nombreFantasia)   // sin nombre de fantasía usa la razón social
        assertEquals(EstadoVerificacion.VALIDADO, respuesta.estadoVerificacion)
        assertTrue(respuesta.validadoPorAdminWeb)
        assertEquals(ProveedorService.LATITUD_DEFECTO, respuesta.latitud)
        assertEquals(Rol.PROVEEDOR, u.captured.rol)
        assertEquals("local@puerto.cl", u.captured.email)
        assertEquals(20L, p.captured.idUsuario)
    }

    @Test
    fun `sin auto-validacion el comercio queda PENDIENTE`() {
        prepararGuardado()
        val respuesta = service(autoValidar = false).registrar(solicitud().copy(latitud = -33.0, longitud = -71.5, horarioAtencion = "10:00 - 18:00"))
        assertEquals(EstadoVerificacion.PENDIENTE, respuesta.estadoVerificacion)
        assertFalse(respuesta.validadoPorAdminWeb)
        assertEquals("10:00 - 18:00", respuesta.horarioAtencion)
    }

    @Test
    fun `rechaza RUT invalido, RUT repetido y correo repetido`() {
        assertEquals(HttpStatus.BAD_REQUEST, assertThrows<ApiException> { service().registrar(solicitud("76.123.456-9")) }.status)

        every { proveedores.existsByRutComercial("76123456-0") } returns true
        assertEquals(HttpStatus.CONFLICT, assertThrows<ApiException> { service().registrar(solicitud()) }.status)

        every { proveedores.existsByRutComercial("76123456-0") } returns false
        every { usuarios.existsByEmailIgnoreCase(any()) } returns true
        assertEquals(HttpStatus.CONFLICT, assertThrows<ApiException> { service().registrar(solicitud()) }.status)
    }

    @Test
    fun `lista todos o filtra por estado`() {
        every { proveedores.findAll() } returns listOf(Proveedor(id = 1), Proveedor(id = 2))
        every { proveedores.findByEstadoVerificacion(EstadoVerificacion.PENDIENTE) } returns listOf(Proveedor(id = 2))

        assertEquals(2, service().listar(null).size)
        assertEquals(1, service().listar(EstadoVerificacion.PENDIENTE).size)
    }

    @Test
    fun `obtiene, actualiza y verifica un comercio`() {
        val p = Proveedor(id = 1, nombreFantasia = "Antiguo")
        every { proveedores.findById(1) } returns Optional.of(p)
        every { proveedores.save(p) } returns p

        assertEquals("Antiguo", service().obtener(1).nombreFantasia)

        service().actualizar(
            1, ActualizarProveedorRequest(
                razonSocial = "Nueva SpA", nombreFantasia = "Nuevo", direccionSucursal = "Calle 1",
                referenciaLocal = "Frente a la plaza", telefono = "+569", patenteComercial = "PAT-9",
                latitud = -33.1, longitud = -71.2, horarioAtencion = "08:00 - 22:00"
            )
        )
        assertEquals("Nuevo", p.nombreFantasia)
        assertEquals("Nueva SpA", p.razonSocial)
        assertEquals(-33.1, p.latitud)
        assertEquals("08:00 - 22:00", p.horarioAtencion)

        assertEquals(EstadoVerificacion.RECHAZADO, service().verificar(1, EstadoVerificacion.RECHAZADO).estadoVerificacion)
    }

    @Test
    fun `comercio inexistente responde 404`() {
        every { proveedores.findById(99) } returns Optional.empty()
        assertEquals(HttpStatus.NOT_FOUND, assertThrows<ApiException> { service().obtener(99) }.status)
    }

    @Test
    fun `eliminar un comercio borra tambien su cuenta`() {
        val p = Proveedor(id = 1, idUsuario = 20)
        val u = Usuario(id = 20)
        every { proveedores.findById(1) } returns Optional.of(p)
        every { proveedores.delete(p) } just runs
        every { usuarios.findById(20) } returns Optional.of(u)
        every { usuarios.delete(u) } just runs

        service().eliminar(1)

        verify { proveedores.delete(p) }
        verify { usuarios.delete(u) }
    }
}
