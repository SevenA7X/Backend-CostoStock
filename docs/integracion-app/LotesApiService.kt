package cl.duoc.costostock.network

// ============================================================================
// CÓDIGO DE REFERENCIA PARA LA APP ANDROID (no forma parte del backend).
// CRUD de lotes y métricas en ms-transacciones (8081): PublicarLoteScreen y PanelProveedorScreen.
// Se usa la misma base URL que TransaccionesApiService.
// ============================================================================

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

data class LoteRequest(
    val idProveedor: Long,
    val nombre: String,
    val descripcion: String,
    val categoria: String,          // ABARROTES_ENVASADOS, CONGELADOS, FERRETERIA, FARMACIA, BEBIDAS_ALCOHOLICAS
    val stock: Int,
    val montoLiquido: Int,
    val precioNormal: Int,
    val fechaCaducidad: String,     // dd/MM/yyyy, tal como lo escribe el formulario
    val vigenciaHoras: Int,
    val codigoBarras: String? = null,
    val fotoBase64: String? = null  // Bitmap de la cámara -> JPEG -> Base64 (android.util.Base64.NO_WRAP)
)

data class MetricasProveedorDto(
    val idProveedor: Long,
    val lotesPublicados: Int,
    val lotesActivos: Int,
    val vouchersPendientes: Int,
    val vouchersEntregados: Int,
    val unidadesVendidas: Int,
    val ventasBrutasTotales: Int,
    val ventasMesActual: Int,
    val montoLiquidoTotalAcumulado: Int,
    val totalKgCo2Evitado: Double,
    val equivalenciaArbolesPlantados: Int
)

interface LotesApiService {
    @GET("api/lotes")
    suspend fun misLotes(@Query("idProveedor") idProveedor: Long): List<LoteOfertaDto>

    @POST("api/lotes")
    suspend fun publicar(@Body lote: LoteRequest): Response<LoteOfertaDto>

    @PUT("api/lotes/{id}")
    suspend fun editar(@Path("id") id: Long, @Body lote: LoteRequest): Response<LoteOfertaDto>

    @DELETE("api/lotes/{id}")
    suspend fun retirar(@Path("id") id: Long): Response<Unit>

    @GET("api/proveedores/{id}/metricas")
    suspend fun metricas(@Path("id") idProveedor: Long): MetricasProveedorDto
}
