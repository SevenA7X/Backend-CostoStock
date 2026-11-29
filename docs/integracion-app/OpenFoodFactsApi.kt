package cl.duoc.costostock.network.externa

// ============================================================================
// CÓDIGO DE REFERENCIA PARA LA APP ANDROID (no forma parte del backend).
// La rúbrica (IE 3.1.4) pide que la APP consuma una API externa vía Retrofit,
// con una instancia separada y sin pasar por los microservicios propios.
// Esta es la misma API que usa ms-transacciones (Open Food Facts, sin API key).
// ============================================================================

import com.google.gson.annotations.SerializedName
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

data class OffRespuesta(val status: Int, val product: OffProducto?)

data class OffProducto(
    @SerializedName("product_name") val nombre: String?,
    @SerializedName("brands") val marca: String?,
    @SerializedName("quantity") val cantidad: String?,
    @SerializedName("image_url") val imagenUrl: String?,
    @SerializedName("nutriscore_grade") val nutriScore: String?,
    @SerializedName("environmental_score_grade") val ecoScore: String?
)

interface OpenFoodFactsApi {
    // Ej.: https://world.openfoodfacts.org/api/v2/product/3017620422003?fields=product_name,brands
    @GET("api/v2/product/{codigo}")
    suspend fun producto(
        @Path("codigo") codigoBarras: String,
        @Query("fields") campos: String = "product_name,brands,quantity,image_url,nutriscore_grade,environmental_score_grade"
    ): OffRespuesta
}

// Instancia de Retrofit SEPARADA de la de los microservicios
object OpenFoodFactsRetrofit {
    val api: OpenFoodFactsApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://world.openfoodfacts.org/")
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(OpenFoodFactsApi::class.java)
    }
}
