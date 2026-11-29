package cl.duoc.costostock.transacciones.util

import cl.duoc.costostock.transacciones.exception.ApiException
import org.springframework.http.HttpStatus
import java.util.Base64

// Revisa que la foto nativa enviada por la app sea una imagen JPEG o PNG real (máx. 1,5 MB)
object FotoValidator {
    const val MAX_BYTES = 1_500_000
    private val JPEG = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte())
    private val PNG = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47)

    data class Foto(val base64: String, val bytes: ByteArray, val contentType: String)

    fun validar(base64: String): Foto {
        val limpio = base64.substringAfter("base64,").replace("\\s".toRegex(), "")
        val bytes = try {
            Base64.getDecoder().decode(limpio)
        } catch (e: IllegalArgumentException) {
            throw ApiException(HttpStatus.BAD_REQUEST, "La foto no tiene un formato Base64 válido")
        }
        if (bytes.size > MAX_BYTES) {
            throw ApiException(HttpStatus.BAD_REQUEST, "La foto supera el máximo de ${MAX_BYTES / 1000} KB")
        }
        val tipo = when {
            empiezaCon(bytes, JPEG) -> "image/jpeg"
            empiezaCon(bytes, PNG) -> "image/png"
            else -> throw ApiException(HttpStatus.BAD_REQUEST, "La foto debe ser una imagen JPEG o PNG")
        }
        return Foto(limpio, bytes, tipo)
    }

    private fun empiezaCon(datos: ByteArray, firma: ByteArray) =
        datos.size >= firma.size && firma.indices.all { datos[it] == firma[it] }
}
