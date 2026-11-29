package cl.duoc.costostock.transacciones.client

import cl.duoc.costostock.transacciones.dto.OffProducto
import cl.duoc.costostock.transacciones.dto.OffRespuesta
import cl.duoc.costostock.transacciones.dto.ProductoExternoResponse
import cl.duoc.costostock.transacciones.dto.ProveedorRemoto
import cl.duoc.costostock.transacciones.exception.ApiException
import cl.duoc.costostock.transacciones.util.Pesos
import cl.duoc.costostock.transacciones.util.Precios
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.beans.factory.annotation.Value
import org.springframework.http.HttpStatus
import org.springframework.http.client.SimpleClientHttpRequestFactory
import org.springframework.stereotype.Component
import org.springframework.web.client.HttpClientErrorException
import org.springframework.web.client.ResourceAccessException
import org.springframework.web.client.RestClient
import org.springframework.web.client.RestClientException
import org.springframework.web.client.RestClientResponseException
import tools.jackson.module.kotlin.jacksonObjectMapper
import java.time.Duration

// Crea un cliente HTTP con tiempos de espera, para no dejar la app colgada si el otro servicio no responde
fun crearRestClient(urlBase: String): RestClient = RestClient.builder()
    .baseUrl(urlBase)
    .requestFactory(SimpleClientHttpRequestFactory().apply {
        setConnectTimeout(Duration.ofSeconds(3))
        setReadTimeout(Duration.ofSeconds(8))
    })
    .defaultHeader("User-Agent", "CostoStock/1.0 (proyecto academico DuocUC)")
    .build()

private val json = jacksonObjectMapper()

// ======================================================================
// Comunicación con el microservicio propio ms-usuarios (puerto 8082)
// ======================================================================
@Component
class UsuariosClient(private val http: RestClient) {

    @Autowired
    constructor(@Value("\${app.ms-usuarios.url}") url: String) : this(crearRestClient(url))

    // GET /api/proveedores/{id} en ms-usuarios
    fun obtenerProveedor(idProveedor: Long): ProveedorRemoto {
        val texto = try {
            http.get().uri("/api/proveedores/{id}", idProveedor).retrieve().body(String::class.java)
        } catch (e: HttpClientErrorException.NotFound) {
            throw ApiException(HttpStatus.NOT_FOUND, "El comercio $idProveedor no está registrado en CostoStock")
        } catch (e: RestClientResponseException) {
            throw ApiException(HttpStatus.BAD_GATEWAY, "ms-usuarios respondió con error ${e.statusCode.value()}")
        } catch (e: ResourceAccessException) {
            throw ApiException(HttpStatus.SERVICE_UNAVAILABLE, "ms-usuarios (puerto 8082) no está disponible. Inícialo e intenta nuevamente.")
        }
        return json.readValue(texto ?: "{}", ProveedorRemoto::class.java)
    }
}

// ======================================================================
// API externa pública: Open Food Facts (sin API key)
// Ej.: https://world.openfoodfacts.org/api/v2/product/7802800716012?fields=product_name,brands
// ======================================================================
@Component
class OpenFoodFactsClient(private val http: RestClient) {

    @Autowired
    constructor(@Value("\${app.open-food-facts.url}") url: String) : this(crearRestClient(url))

    companion object {
        const val CAMPOS = "product_name,brands,quantity,image_url,nutriscore_grade,ecoscore_grade," +
            "environmental_score_grade,ecoscore_data,environmental_score_data,categories_tags"
        private val SIN_DATO = setOf("unknown", "not-applicable", "")
    }

    // Devuelve null si el código de barras no existe en Open Food Facts
    fun buscarProducto(codigoBarras: String): ProductoExternoResponse? {
        val texto = try {
            http.get()
                .uri("/api/v2/product/{codigo}?fields={campos}", codigoBarras, CAMPOS)
                .retrieve()
                .body(String::class.java)
        } catch (e: HttpClientErrorException.NotFound) {
            return null
        } catch (e: RestClientException) {
            throw ApiException(HttpStatus.SERVICE_UNAVAILABLE, "No se pudo consultar Open Food Facts. Revisa la conexión a internet.")
        } ?: return null

        val respuesta = json.readValue(texto, OffRespuesta::class.java)
        val producto = respuesta.product
        if (respuesta.status != 1 || producto == null) return null
        return convertir(codigoBarras, producto)
    }

    private fun convertir(codigo: String, p: OffProducto): ProductoExternoResponse {
        val co2PorKg = p.environmentalScoreData?.agribalyse?.co2Total ?: p.ecoscoreData?.agribalyse?.co2Total
        val pesoKg = Pesos.aKilos(p.quantity)
        val co2PorUnidad = if (co2PorKg != null && pesoKg != null) Precios.redondear(co2PorKg * pesoKg) else null
        return ProductoExternoResponse(
            codigoBarras = codigo,
            nombre = p.productName?.takeIf { it.isNotBlank() },
            marca = p.brands?.split(",")?.firstOrNull()?.trim()?.takeIf { it.isNotEmpty() },
            cantidad = p.quantity,
            imagenUrl = p.imageUrl,
            nutriScore = nota(p.nutriscoreGrade),
            ecoScore = nota(p.environmentalScoreGrade) ?: nota(p.ecoscoreGrade),
            kgCo2PorKg = co2PorKg?.let { Precios.redondear(it) },
            pesoKg = pesoKg,
            kgCo2PorUnidad = co2PorUnidad,
            categorias = p.categoriesTags.orEmpty().take(5).map { it.substringAfter(":") }
        )
    }

    private fun nota(valor: String?): String? =
        valor?.lowercase()?.takeUnless { it in SIN_DATO }?.uppercase()
}
