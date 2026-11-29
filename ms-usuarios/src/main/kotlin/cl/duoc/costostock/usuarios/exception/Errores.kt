package cl.duoc.costostock.usuarios.exception

import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.http.converter.HttpMessageNotReadableException
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice

// Error de negocio con su código HTTP (400, 401, 404, 409...)
class ApiException(val status: HttpStatus, mensaje: String) : RuntimeException(mensaje)

// Todas las respuestas de error tienen el mismo formato: { "error": "mensaje" }
@RestControllerAdvice
class ManejadorErrores {

    @ExceptionHandler(ApiException::class)
    fun api(e: ApiException): ResponseEntity<Map<String, String>> =
        ResponseEntity.status(e.status).body(mapOf("error" to (e.message ?: "Error")))

    // Falla de @Valid: se informa el primer campo inválido
    @ExceptionHandler(MethodArgumentNotValidException::class)
    fun validacion(e: MethodArgumentNotValidException): ResponseEntity<Map<String, String>> {
        val mensaje = e.bindingResult.fieldErrors.firstOrNull()?.defaultMessage ?: "Datos inválidos"
        return ResponseEntity.badRequest().body(mapOf("error" to mensaje))
    }

    // JSON mal formado o con tipos incorrectos
    @ExceptionHandler(HttpMessageNotReadableException::class)
    fun jsonInvalido(e: HttpMessageNotReadableException): ResponseEntity<Map<String, String>> =
        ResponseEntity.badRequest().body(mapOf("error" to "El cuerpo de la solicitud no es un JSON válido"))
}
