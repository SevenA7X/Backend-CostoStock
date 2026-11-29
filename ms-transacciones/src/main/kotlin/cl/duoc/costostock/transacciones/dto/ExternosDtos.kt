package cl.duoc.costostock.transacciones.dto

import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import com.fasterxml.jackson.annotation.JsonProperty

// ---------- Respuesta de ms-usuarios (GET /api/proveedores/{id}) ----------
@JsonIgnoreProperties(ignoreUnknown = true)
data class ProveedorRemoto(
    val id: Long = 0,
    val nombreFantasia: String = "",
    val direccionSucursal: String = "",
    val latitud: Double = 0.0,
    val longitud: Double = 0.0,
    val estadoVerificacion: String = "PENDIENTE",
    val validadoPorAdminWeb: Boolean = false
)

// ---------- Respuesta de la API externa Open Food Facts (solo los campos que se usan) ----------
@JsonIgnoreProperties(ignoreUnknown = true)
data class OffRespuesta(
    val status: Int = 0,
    val code: String? = null,
    val product: OffProducto? = null
)

@JsonIgnoreProperties(ignoreUnknown = true)
data class OffProducto(
    @field:JsonProperty("product_name") val productName: String? = null,
    @field:JsonProperty("brands") val brands: String? = null,
    @field:JsonProperty("quantity") val quantity: String? = null,
    @field:JsonProperty("image_url") val imageUrl: String? = null,
    @field:JsonProperty("nutriscore_grade") val nutriscoreGrade: String? = null,
    @field:JsonProperty("ecoscore_grade") val ecoscoreGrade: String? = null,
    @field:JsonProperty("environmental_score_grade") val environmentalScoreGrade: String? = null,
    @field:JsonProperty("ecoscore_data") val ecoscoreData: OffDatosAmbientales? = null,
    @field:JsonProperty("environmental_score_data") val environmentalScoreData: OffDatosAmbientales? = null,
    @field:JsonProperty("categories_tags") val categoriesTags: List<String>? = null
)

@JsonIgnoreProperties(ignoreUnknown = true)
data class OffDatosAmbientales(
    val agribalyse: OffAgribalyse? = null
)

@JsonIgnoreProperties(ignoreUnknown = true)
data class OffAgribalyse(
    @field:JsonProperty("co2_total") val co2Total: Double? = null   // kg de CO2e por kg de producto
)

// ---------- Lo que entrega CostoStock al consultar un producto externo ----------
data class ProductoExternoResponse(
    val codigoBarras: String,
    val nombre: String?,
    val marca: String?,
    val cantidad: String?,
    val imagenUrl: String?,
    val nutriScore: String?,
    val ecoScore: String?,
    val kgCo2PorKg: Double?,
    val pesoKg: Double?,
    val kgCo2PorUnidad: Double?,
    val categorias: List<String>,
    val fuente: String = "Open Food Facts (https://world.openfoodfacts.org) · ODbL"
)
