package cl.duoc.costostock.transacciones.util

import cl.duoc.costostock.transacciones.dto.DesglosePrecio
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.format.ResolverStyle
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

// Reglas de precios de CostoStock
object Precios {
    const val COMISION_COSTOSTOCK = 0.10   // RF-06: se suma al monto líquido del comercio
    const val COMISION_SERVICIO = 0.05     // la paga el comprador en el checkout (igual que la app)
    const val KG_CO2_POR_ARBOL_AL_ANIO = 21.0

    fun desglose(montoLiquido: Int): DesglosePrecio {
        val comision = (montoLiquido * COMISION_COSTOSTOCK).roundToInt()
        return DesglosePrecio(montoLiquido, comision, montoLiquido + comision)
    }

    // Misma fórmula que CarritoCheckoutScreen: (subtotal * 0.05).toInt()
    fun comisionServicio(subtotal: Int): Int = (subtotal * COMISION_SERVICIO).toInt()

    fun arbolesEquivalentes(kgCo2: Double): Int = (kgCo2 / KG_CO2_POR_ARBOL_AL_ANIO).roundToInt()

    fun redondear(valor: Double, decimales: Int = 3): Double {
        val factor = 10.0.pow(decimales)
        return (valor * factor).roundToInt() / factor
    }
}

// RF-08: distancia en km entre dos coordenadas (fórmula de Haversine)
object Geo {
    private const val RADIO_TIERRA_KM = 6371.0

    fun distanciaKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
        return RADIO_TIERRA_KM * 2 * atan2(sqrt(a), sqrt(1 - a))
    }
}

// Acepta la fecha como la escribe la app (dd/MM/yyyy) o en formato ISO (yyyy-MM-dd)
object Fechas {
    private val FORMATOS = listOf(
        DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT),
        DateTimeFormatter.ISO_LOCAL_DATE
    )

    fun parsear(texto: String): LocalDate? {
        val limpio = texto.trim()
        for (formato in FORMATOS) {
            try {
                return LocalDate.parse(limpio, formato)
            } catch (e: DateTimeParseException) {
                // se prueba el siguiente formato
            }
        }
        return null
    }
}

// Convierte la cantidad de Open Food Facts ("1 kg", "500 g", "6 x 330 ml", "1,5 L") a kilos
object Pesos {
    private val PATRON = Regex("""(?:(\d+)\s*[xX×]\s*)?(\d+(?:[.,]\d+)?)\s*(kg|g|mg|l|lt|ml|cl)\b""", RegexOption.IGNORE_CASE)

    fun aKilos(cantidad: String?): Double? {
        if (cantidad.isNullOrBlank()) return null
        val m = PATRON.find(cantidad) ?: return null
        val multiplicador = m.groupValues[1].toIntOrNull() ?: 1
        val valor = m.groupValues[2].replace(',', '.').toDouble()
        val kilos = when (m.groupValues[3].lowercase()) {
            "kg", "l", "lt" -> valor
            "g", "ml" -> valor / 1000
            "cl" -> valor / 100
            else -> valor / 1_000_000   // mg
        }
        return Precios.redondear(kilos * multiplicador)
    }
}
