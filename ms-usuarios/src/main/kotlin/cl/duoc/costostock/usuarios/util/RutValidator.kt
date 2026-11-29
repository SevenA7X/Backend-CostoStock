package cl.duoc.costostock.usuarios.util

// Validación del RUT chileno con el algoritmo de módulo 11
object RutValidator {

    // "76.123.456-k" -> "76123456-K"
    fun normalizar(rut: String): String {
        val limpio = rut.replace(".", "").replace("-", "").replace(" ", "").uppercase()
        if (limpio.length < 2) return limpio
        return limpio.dropLast(1) + "-" + limpio.last()
    }

    fun esValido(rut: String): Boolean {
        val normalizado = normalizar(rut)
        val partes = normalizado.split("-")
        if (partes.size != 2) return false
        val (cuerpo, dv) = partes
        if (cuerpo.isEmpty() || cuerpo.length > 8 || !cuerpo.all { it.isDigit() }) return false
        return dv == digitoVerificador(cuerpo)
    }

    fun digitoVerificador(cuerpo: String): String {
        var suma = 0
        var multiplicador = 2
        for (digito in cuerpo.reversed()) {
            suma += (digito - '0') * multiplicador
            multiplicador = if (multiplicador == 7) 2 else multiplicador + 1
        }
        return when (val resultado = 11 - (suma % 11)) {
            11 -> "0"
            10 -> "K"
            else -> resultado.toString()
        }
    }
}
