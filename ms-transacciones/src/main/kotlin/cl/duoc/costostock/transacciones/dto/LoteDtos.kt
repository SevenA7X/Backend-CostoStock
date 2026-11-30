package cl.duoc.costostock.transacciones.dto

import cl.duoc.costostock.transacciones.model.LoteOferta
import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import java.time.LocalDateTime

// JSON que envía el formulario "Publicar lote" (los campos se validan en LoteService)
@JsonIgnoreProperties(ignoreUnknown = true)
data class LoteRequest(
    val idProveedor: Long = 0,
    val nombre: String = "",
    val descripcion: String = "",
    val categoria: String = "",
    val stock: Int = 0,
    val montoLiquido: Int = 0,
    val precioNormal: Int = 0,
    val fechaCaducidad: String = "",      // dd/MM/yyyy (como en la app) o yyyy-MM-dd
    val vigenciaHoras: Int = 0,
    val codigoBarras: String? = null,     // opcional: se consulta en Open Food Facts
    val fotoBase64: String? = null        // foto nativa de la cámara (JPEG/PNG)
)

enum class EstadoLote { OFERTA_ACTIVA, PRECIO_NORMAL, AGOTADO_BLOQUEADO, CADUCADO_BLOQUEADO, RETIRADO_MANUAL }

// Respuesta compatible con LoteOfertaDto de la app (id, nombre, descripcion, categoria, precioNormal, precioOferta,
// stock, latitud, longitud, finOferta, fechaCaducidad, kgCo2Evitado, esAlcohol, tiendaNombre, activo) + datos extra
data class LoteResponse(
    val id: Long,
    val idProveedor: Long,
    val nombre: String,
    val descripcion: String,
    val categoria: String,
    val precioNormal: Int,
    val precioOferta: Int,
    val montoLiquido: Int,
    val comisionCostoStock: Int,
    val stock: Int,
    val latitud: Double,
    val longitud: Double,
    val finOferta: LocalDateTime,
    val fechaCaducidad: LocalDateTime,
    val fechaPublicacion: LocalDateTime,
    val kgCo2Evitado: Double,
    val fuenteCo2: String,
    val codigoBarras: String?,
    val marca: String?,
    val ecoScore: String?,
    val esAlcohol: Boolean,
    val tiendaNombre: String,
    val direccionRetiro: String,
    val activo: Boolean,
    val estado: EstadoLote,
    val fotoBase64: String?, // <-- CORRECCIÓN: Nombre cambiado para que Android lo lea
    val distanciaKm: Double? = null
) {
    companion object {
        fun estadoDe(l: LoteOferta, ahora: LocalDateTime): EstadoLote = when {
            !l.activo -> EstadoLote.RETIRADO_MANUAL
            !ahora.isBefore(l.fechaCaducidad) -> EstadoLote.CADUCADO_BLOQUEADO
            l.stock <= 0 -> EstadoLote.AGOTADO_BLOQUEADO
            !ahora.isBefore(l.finOferta) -> EstadoLote.PRECIO_NORMAL
            else -> EstadoLote.OFERTA_ACTIVA
        }

        // Precio vigente: al terminar la oferta vuelve al precio normal (RF-10)
        fun precioVigente(l: LoteOferta, ahora: LocalDateTime): Int =
            if (estadoDe(l, ahora) == EstadoLote.PRECIO_NORMAL) l.precioNormal else l.precioOferta

        fun de(l: LoteOferta, ahora: LocalDateTime = LocalDateTime.now(), distanciaKm: Double? = null) = LoteResponse(
            id = l.id!!,
            idProveedor = l.idProveedor,
            nombre = l.nombre,
            descripcion = l.descripcion,
            categoria = l.categoria.name,
            precioNormal = l.precioNormal,
            precioOferta = precioVigente(l, ahora),
            montoLiquido = l.montoLiquido,
            comisionCostoStock = l.comisionCostoStock,
            stock = l.stock,
            latitud = l.latitud,
            longitud = l.longitud,
            finOferta = l.finOferta,
            fechaCaducidad = l.fechaCaducidad,
            fechaPublicacion = l.fechaPublicacion,
            kgCo2Evitado = l.kgCo2EvitadoPorUnidad,
            fuenteCo2 = l.fuenteCo2,
            codigoBarras = l.codigoBarras,
            marca = l.marca,
            ecoScore = l.ecoScore,
            esAlcohol = l.esAlcohol,
            tiendaNombre = l.tiendaNombre,
            direccionRetiro = l.direccionRetiro,
            activo = l.activo,
            estado = estadoDe(l, ahora),
            fotoBase64 = l.fotoBase64, // <-- CORRECCIÓN: Pasa la URL de Unsplash tal cual sin alterarla
            distanciaKm = distanciaKm
        )
    }
}

// RF-06: desglose de la comisión de CostoStock
data class DesglosePrecio(
    val montoLiquido: Int,
    val comisionCostoStock: Int,
    val precioOferta: Int
)