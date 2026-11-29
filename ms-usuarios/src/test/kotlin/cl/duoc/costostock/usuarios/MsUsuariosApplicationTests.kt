package cl.duoc.costostock.usuarios

import cl.duoc.costostock.usuarios.dto.LoginRequest
import cl.duoc.costostock.usuarios.model.EstadoVerificacion
import cl.duoc.costostock.usuarios.model.Rol
import cl.duoc.costostock.usuarios.repository.ProveedorRepository
import cl.duoc.costostock.usuarios.repository.UsuarioRepository
import cl.duoc.costostock.usuarios.service.AuthService
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

// Prueba de integración: levanta Spring con una base H2 en memoria y revisa los datos iniciales
@SpringBootTest(properties = ["spring.datasource.url=jdbc:h2:mem:usuarios_test;DB_CLOSE_DELAY=-1"])
class MsUsuariosApplicationTests {

    @Autowired lateinit var usuarios: UsuarioRepository
    @Autowired lateinit var proveedores: ProveedorRepository
    @Autowired lateinit var authService: AuthService

    @Test
    fun `carga las cuentas de ejemplo y permite iniciar sesion con ellas`() {
        assertEquals(4L, usuarios.count())
        assertEquals(3L, proveedores.count())
        assertEquals(1, proveedores.findByEstadoVerificacion(EstadoVerificacion.PENDIENTE).size)
        assertTrue(proveedores.existsByRutComercial("76123456-0"))

        val comprador = authService.login(LoginRequest("test@duocuc.cl", "123456"))
        assertEquals(Rol.COMPRADOR, comprador.rol)

        val comercio = authService.login(LoginRequest("minimarket@costostock.cl", "comercio123"))
        assertNotNull(comercio.idProveedor)
        assertEquals("Minimarket Demo", comercio.nombreComercio)
    }
}
