package cl.duoc.costostock.usuarios

import cl.duoc.costostock.usuarios.controller.AuthController
import cl.duoc.costostock.usuarios.controller.ProveedorController
import cl.duoc.costostock.usuarios.controller.UsuarioController
import cl.duoc.costostock.usuarios.dto.ProveedorResponse
import cl.duoc.costostock.usuarios.dto.UsuarioResponse
import cl.duoc.costostock.usuarios.exception.ApiException
import cl.duoc.costostock.usuarios.exception.ManejadorErrores
import cl.duoc.costostock.usuarios.model.EstadoVerificacion
import cl.duoc.costostock.usuarios.model.Rol
import cl.duoc.costostock.usuarios.service.AuthService
import cl.duoc.costostock.usuarios.service.ProveedorService
import cl.duoc.costostock.usuarios.service.UsuarioService
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import org.junit.jupiter.api.Test
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import org.springframework.test.web.servlet.setup.MockMvcBuilders

// Pruebas de los endpoints REST (MockMvc sin levantar el servidor; los servicios son simulados con MockK)
class ControladoresTest {

    private val authService = mockk<AuthService>()
    private val usuarioService = mockk<UsuarioService>()
    private val proveedorService = mockk<ProveedorService>()

    private val mvc: MockMvc = MockMvcBuilders
        .standaloneSetup(AuthController(authService), UsuarioController(usuarioService), ProveedorController(proveedorService))
        .setControllerAdvice(ManejadorErrores())
        .build()

    private val comprador = UsuarioResponse(1, "Ana", "ana@gmail.com", Rol.COMPRADOR, true)
    private val comercio = ProveedorResponse(
        3, 20, "76123456-0", "Comercial SpA", "Minimarket Demo", "Av. Brasil 456", "", "+569",
        "PAT-1", "m@c.cl", -33.04, -71.61, "09:00 - 20:00", EstadoVerificacion.VALIDADO, true
    )

    private fun json(texto: String) = texto.trimIndent()

    // ---------------- /api/auth ----------------

    @Test
    fun `registro de comprador responde 201`() {
        every { authService.registrar(any()) } returns comprador
        mvc.perform(
            post("/api/auth/registro").contentType(MediaType.APPLICATION_JSON)
                .content(json("""{ "nombre": "Ana", "email": "ana@gmail.com", "password": "123" }"""))
        ).andExpect(status().isCreated)
            .andExpect(jsonPath("$.id").value(1))
            .andExpect(jsonPath("$.rol").value("COMPRADOR"))
    }

    @Test
    fun `registro con correo invalido responde 400 con el mensaje de validacion`() {
        mvc.perform(
            post("/api/auth/registro").contentType(MediaType.APPLICATION_JSON)
                .content("""{ "email": "no-es-correo", "password": "123" }""")
        ).andExpect(status().isBadRequest)
            .andExpect(jsonPath("$.error").value("Formato de correo inválido"))
    }

    @Test
    fun `JSON mal formado responde 400`() {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("{ esto no es json"))
            .andExpect(status().isBadRequest)
            .andExpect(jsonPath("$.error").exists())
    }

    @Test
    fun `login correcto e incorrecto`() {
        every { authService.login(match { it.password == "123" }) } returns comprador
        every { authService.login(match { it.password == "mala" }) } throws
            ApiException(HttpStatus.UNAUTHORIZED, "Correo y/o contraseña incorrectos")

        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
            .content("""{ "email": "ana@gmail.com", "password": "123" }"""))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.email").value("ana@gmail.com"))

        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
            .content("""{ "email": "ana@gmail.com", "password": "mala" }"""))
            .andExpect(status().isUnauthorized)
            .andExpect(jsonPath("$.error").value("Correo y/o contraseña incorrectos"))
    }

    // ---------------- /api/usuarios ----------------

    @Test
    fun `CRUD de usuarios`() {
        every { usuarioService.listar() } returns listOf(comprador)
        every { usuarioService.obtener(1) } returns comprador
        every { usuarioService.actualizar(1, any()) } returns comprador.copy(nombre = "Ana María")
        every { usuarioService.cambiarEstado(1, false) } returns comprador.copy(activo = false)
        every { usuarioService.eliminar(1) } just runs

        mvc.perform(get("/api/usuarios")).andExpect(status().isOk).andExpect(jsonPath("$[0].id").value(1))
        mvc.perform(get("/api/usuarios/1")).andExpect(status().isOk).andExpect(jsonPath("$.nombre").value("Ana"))
        mvc.perform(put("/api/usuarios/1").contentType(MediaType.APPLICATION_JSON).content("""{ "nombre": "Ana María" }"""))
            .andExpect(status().isOk).andExpect(jsonPath("$.nombre").value("Ana María"))
        mvc.perform(patch("/api/usuarios/1/estado").param("activo", "false"))
            .andExpect(status().isOk).andExpect(jsonPath("$.activo").value(false))
        mvc.perform(delete("/api/usuarios/1")).andExpect(status().isNoContent)
    }

    @Test
    fun `usuario inexistente responde 404`() {
        every { usuarioService.obtener(99) } throws ApiException(HttpStatus.NOT_FOUND, "No existe el usuario con id 99")
        mvc.perform(get("/api/usuarios/99"))
            .andExpect(status().isNotFound)
            .andExpect(jsonPath("$.error").value("No existe el usuario con id 99"))
    }

    // ---------------- /api/proveedores ----------------

    @Test
    fun `registro de comercio responde 201`() {
        every { proveedorService.registrar(any()) } returns comercio
        mvc.perform(
            post("/api/proveedores/registro").contentType(MediaType.APPLICATION_JSON).content(
                """{ "rutComercial": "76.123.456-0", "razonSocial": "Comercial SpA", "nombreFantasia": "Minimarket Demo",
                     "email": "m@c.cl", "password": "abc123" }"""
            )
        ).andExpect(status().isCreated)
            .andExpect(jsonPath("$.estadoVerificacion").value("VALIDADO"))
            .andExpect(jsonPath("$.validadoPorAdminWeb").value(true))
    }

    @Test
    fun `registro de comercio sin RUT responde 400`() {
        mvc.perform(
            post("/api/proveedores/registro").contentType(MediaType.APPLICATION_JSON)
                .content("""{ "razonSocial": "X", "email": "m@c.cl", "password": "abc" }""")
        ).andExpect(status().isBadRequest)
            .andExpect(jsonPath("$.error").value("El RUT es obligatorio"))
    }

    @Test
    fun `CRUD y verificacion de comercios`() {
        every { proveedorService.listar(null) } returns listOf(comercio)
        every { proveedorService.listar(EstadoVerificacion.PENDIENTE) } returns emptyList()
        every { proveedorService.obtener(3) } returns comercio
        every { proveedorService.actualizar(3, any()) } returns comercio.copy(telefono = "+56999")
        every { proveedorService.verificar(3, EstadoVerificacion.RECHAZADO) } returns
            comercio.copy(estadoVerificacion = EstadoVerificacion.RECHAZADO, validadoPorAdminWeb = false)
        every { proveedorService.eliminar(3) } just runs

        mvc.perform(get("/api/proveedores")).andExpect(status().isOk).andExpect(jsonPath("$[0].id").value(3))
        mvc.perform(get("/api/proveedores").param("estado", "PENDIENTE")).andExpect(status().isOk)
            .andExpect(jsonPath("$.length()").value(0))
        mvc.perform(get("/api/proveedores/3")).andExpect(status().isOk).andExpect(jsonPath("$.nombreFantasia").value("Minimarket Demo"))
        mvc.perform(put("/api/proveedores/3").contentType(MediaType.APPLICATION_JSON).content("""{ "telefono": "+56999" }"""))
            .andExpect(status().isOk).andExpect(jsonPath("$.telefono").value("+56999"))
        mvc.perform(patch("/api/proveedores/3/verificacion").contentType(MediaType.APPLICATION_JSON).content("""{ "estado": "RECHAZADO" }"""))
            .andExpect(status().isOk).andExpect(jsonPath("$.estadoVerificacion").value("RECHAZADO"))
        mvc.perform(delete("/api/proveedores/3")).andExpect(status().isNoContent)
    }

    @Test
    fun `verificacion sin estado responde 400`() {
        mvc.perform(patch("/api/proveedores/3/verificacion").contentType(MediaType.APPLICATION_JSON).content("{}"))
            .andExpect(status().isBadRequest)
            .andExpect(jsonPath("$.error").value("El estado es obligatorio"))
    }
}
