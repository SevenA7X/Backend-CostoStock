package cl.duoc.costostock.network

// ============================================================================
// CÓDIGO DE REFERENCIA PARA LA APP ANDROID (no forma parte del backend).
// Copiar en app/src/main/java/cl/duoc/costostock/network/ para conectar
// LoginScreen, RegistroScreen y RegistroProveedorScreen con ms-usuarios (8082).
// ============================================================================

import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

data class RegistroRequest(val nombre: String, val email: String, val password: String)
data class LoginRequest(val email: String, val password: String)

data class UsuarioDto(
    val id: Long,
    val nombre: String,
    val email: String,
    val rol: String,                 // COMPRADOR o PROVEEDOR
    val activo: Boolean,
    val idProveedor: Long?,
    val nombreComercio: String?,
    val estadoVerificacion: String?
)

data class RegistroProveedorRequest(
    val rutComercial: String,
    val razonSocial: String,
    val nombreFantasia: String,
    val direccionSucursal: String,
    val telefono: String,
    val patenteComercial: String,
    val email: String,
    val password: String
)

data class ProveedorDto(
    val id: Long,
    val rutComercial: String,
    val razonSocial: String,
    val nombreFantasia: String,
    val direccionSucursal: String,
    val estadoVerificacion: String,
    val validadoPorAdminWeb: Boolean
)

interface UsuariosApiService {
    @POST("api/auth/registro")
    suspend fun registrar(@Body req: RegistroRequest): Response<UsuarioDto>

    @POST("api/auth/login")
    suspend fun login(@Body req: LoginRequest): Response<UsuarioDto>

    @POST("api/proveedores/registro")
    suspend fun registrarComercio(@Body req: RegistroProveedorRequest): Response<ProveedorDto>

    @GET("api/proveedores/{id}")
    suspend fun obtenerComercio(@Path("id") id: Long): ProveedorDto
}

object UsuariosRetrofit {
    // 10.0.2.2 = "localhost" del PC visto desde el emulador de Android Studio
    private const val BASE_URL = "http://10.0.2.2:8082/"

    val api: UsuariosApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(UsuariosApiService::class.java)
    }
}
