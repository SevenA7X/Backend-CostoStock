package cl.duoc.costostock.transacciones

import cl.duoc.costostock.transacciones.client.OpenFoodFactsClient
import cl.duoc.costostock.transacciones.client.UsuariosClient
import cl.duoc.costostock.transacciones.client.crearRestClient
import cl.duoc.costostock.transacciones.exception.ApiException
import org.hamcrest.Matchers.containsString
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.http.HttpMethod
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.test.web.client.MockRestServiceServer
import org.springframework.test.web.client.match.MockRestRequestMatchers.method
import org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo
import org.springframework.test.web.client.response.MockRestResponseCreators.withResourceNotFound
import org.springframework.test.web.client.response.MockRestResponseCreators.withServerError
import org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess
import org.springframework.web.client.RestClient
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

// Pruebas de la comunicación HTTP: se simula la respuesta de ms-usuarios y de Open Food Facts
class ClientesTest {

    private fun servidor(url: String): Pair<MockRestServiceServer, RestClient> {
        val builder = RestClient.builder().baseUrl(url)
        val server = MockRestServiceServer.bindTo(builder).build()
        return server to builder.build()
    }

    // ---------------- ms-usuarios ----------------

    @Test
    fun `obtiene el comercio desde ms-usuarios`() {
        val (server, http) = servidor("http://localhost:8082")
        server.expect(requestTo("http://localhost:8082/api/proveedores/1"))
            .andExpect(method(HttpMethod.GET))
            .andRespond(withSuccess(
                """{ "id": 1, "nombreFantasia": "Minimarket Demo", "direccionSucursal": "Av. Brasil 456",
                     "latitud": -33.04, "longitud": -71.61, "estadoVerificacion": "VALIDADO",
                     "validadoPorAdminWeb": true, "rutComercial": "76123456-0" }""",
                MediaType.APPLICATION_JSON
            ))

        val p = UsuariosClient(http).obtenerProveedor(1)

        assertEquals("Minimarket Demo", p.nombreFantasia)
        assertTrue(p.validadoPorAdminWeb)
        server.verify()
    }

    @Test
    fun `comercio inexistente o error de ms-usuarios`() {
        val (server, http) = servidor("http://localhost:8082")
        server.expect(requestTo("http://localhost:8082/api/proveedores/9")).andRespond(withResourceNotFound())
        server.expect(requestTo("http://localhost:8082/api/proveedores/10")).andRespond(withServerError())
        val client = UsuariosClient(http)

        assertEquals(HttpStatus.NOT_FOUND, assertThrows<ApiException> { client.obtenerProveedor(9) }.status)
        assertEquals(HttpStatus.BAD_GATEWAY, assertThrows<ApiException> { client.obtenerProveedor(10) }.status)
    }

    @Test
    fun `ms-usuarios apagado responde 503`() {
        // Puerto sin servicio: la conexión es rechazada
        val client = UsuariosClient(crearRestClient("http://127.0.0.1:1"))
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, assertThrows<ApiException> { client.obtenerProveedor(1) }.status)
    }

    @Test
    fun `el constructor de Spring arma el cliente desde la URL`() {
        assertNotNull(UsuariosClient("http://localhost:8082"))
        assertNotNull(OpenFoodFactsClient("https://world.openfoodfacts.org"))
    }

    // ---------------- Open Food Facts ----------------

    @Test
    fun `lee nombre, marca, eco-score y calcula el CO2 por unidad`() {
        val (server, http) = servidor("https://world.openfoodfacts.org")
        server.expect(requestTo(containsString("/api/v2/product/7802800716012")))
            .andRespond(withSuccess(
                """{
                  "code": "7802800716012", "status": 1, "status_verbose": "product found",
                  "product": {
                    "product_name": "Galletas de agua", "brands": "Costa, Carozzi", "quantity": "500 g",
                    "image_url": "https://images.openfoodfacts.org/x.jpg", "nutriscore_grade": "d",
                    "environmental_score_grade": "c",
                    "environmental_score_data": { "agribalyse": { "co2_total": 2.5 } },
                    "categories_tags": ["en:snacks", "en:biscuits"]
                  }
                }""",
                MediaType.APPLICATION_JSON
            ))

        val p = OpenFoodFactsClient(http).buscarProducto("7802800716012")!!

        assertEquals("Galletas de agua", p.nombre)
        assertEquals("Costa", p.marca)
        assertEquals("D", p.nutriScore)
        assertEquals("C", p.ecoScore)
        assertEquals(2.5, p.kgCo2PorKg)
        assertEquals(0.5, p.pesoKg)
        assertEquals(1.25, p.kgCo2PorUnidad)
        assertEquals(listOf("snacks", "biscuits"), p.categorias)
        server.verify()
    }

    @Test
    fun `usa los campos antiguos ecoscore si no hay environmental score`() {
        val (server, http) = servidor("https://world.openfoodfacts.org")
        server.expect(requestTo(containsString("/api/v2/product/111")))
            .andRespond(withSuccess(
                """{ "status": 1, "product": { "product_name": "", "ecoscore_grade": "unknown",
                     "ecoscore_data": { "agribalyse": { "co2_total": 1.0 } } } }""",
                MediaType.APPLICATION_JSON
            ))

        val p = OpenFoodFactsClient(http).buscarProducto("111")!!

        assertNull(p.nombre)
        assertNull(p.ecoScore)
        assertEquals(1.0, p.kgCo2PorKg)
        assertNull(p.kgCo2PorUnidad)   // sin cantidad no se puede calcular por unidad
    }

    @Test
    fun `producto inexistente devuelve null y error del servidor responde 503`() {
        val (server, http) = servidor("https://world.openfoodfacts.org")
        server.expect(requestTo(containsString("/api/v2/product/000"))).andRespond(withResourceNotFound())
        server.expect(requestTo(containsString("/api/v2/product/001")))
            .andRespond(withSuccess("""{ "status": 0, "status_verbose": "product not found" }""", MediaType.APPLICATION_JSON))
        server.expect(requestTo(containsString("/api/v2/product/002"))).andRespond(withServerError())
        val client = OpenFoodFactsClient(http)

        assertNull(client.buscarProducto("000"))
        assertNull(client.buscarProducto("001"))
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, assertThrows<ApiException> { client.buscarProducto("002") }.status)
    }
}
