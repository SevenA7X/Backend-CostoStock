package cl.duoc.costostock.transacciones.exception

import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.http.converter.HttpMessageNotReadableException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException

// Error de negocio con su código HTTP (400, 403, 404, 409, 503...)
class ApiException(val status: HttpStatus, mensaje: String) : RuntimeException(mensaje)

// Todas las respuestas de error tienen el mismo formato: { "error": "mensaje" }
@RestControllerAdvice
class ManejadorErrores {

    @ExceptionHandler(ApiException::class)
    fun api(e: ApiException): ResponseEntity<Map<String, String>> =
        ResponseEntity.status(e.status).body(mapOf("error" to (e.message ?: "Error")))

    @ExceptionHandler(HttpMessageNotReadableException::class)
    fun jsonInvalido(e: HttpMessageNotReadableException): ResponseEntity<Map<String, String>> =
        ResponseEntity.badRequest().body(mapOf("error" to "El cuerpo de la solicitud no es un JSON válido"))

    // Ej.: /api/lotes/abc cuando se espera un número
    @ExceptionHandler(MethodArgumentTypeMismatchException::class)
    fun tipoInvalido(e: MethodArgumentTypeMismatchException): ResponseEntity<Map<String, String>> =
        ResponseEntity.badRequest().body(mapOf("error" to "El parámetro '${e.name}' tiene un valor inválido"))
}
