package cl.duoc.costostock.transacciones.service

import cl.duoc.costostock.transacciones.dto.EstadoLote
import cl.duoc.costostock.transacciones.dto.LoteResponse
import cl.duoc.costostock.transacciones.repository.LoteOfertaRepository
import cl.duoc.costostock.transacciones.util.Geo
import cl.duoc.costostock.transacciones.util.Precios
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDateTime

// Catálogo que consume CatalogoViewModel: GET /api/catalogo?lat=&lon=&radioKm=
@Service
class CatalogoService(private val lotes: LoteOfertaRepository) {

    @Transactional(readOnly = true)
    fun obtenerCatalogo(
        lat: Double?,
        lon: Double?,
        radioKm: Double,
        ahora: LocalDateTime = LocalDateTime.now()
    ): List<LoteResponse> {
        val conUbicacion = lat != null && lon != null
        return lotes.findByActivoTrueAndStockGreaterThan(0)
            .asSequence()
            // RF-11: los lotes caducados no se muestran
            .filter { ahora.isBefore(it.fechaCaducidad) }
            .map { lote ->
                val distancia = if (conUbicacion) {
                    Precios.redondear(Geo.distanciaKm(lat!!, lon!!, lote.latitud, lote.longitud), 2)
                } else null
                LoteResponse.de(lote, ahora, distancia)
            }
            // RF-08: filtro por radio (5, 15 o 30 km) cuando la app envía su ubicación
            .filter { it.distanciaKm == null || it.distanciaKm <= radioKm }
            .sortedWith(
                compareBy<LoteResponse> { it.distanciaKm ?: 0.0 }
                    .thenBy { if (it.estado == EstadoLote.OFERTA_ACTIVA) 0 else 1 }
                    .thenBy { it.finOferta }
            )
            .toList()
    }
}
