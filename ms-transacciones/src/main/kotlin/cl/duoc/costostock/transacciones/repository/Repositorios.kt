package cl.duoc.costostock.transacciones.repository

import cl.duoc.costostock.transacciones.model.EstadoVoucher
import cl.duoc.costostock.transacciones.model.LoteOferta
import cl.duoc.costostock.transacciones.model.Voucher
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

@Repository
interface LoteOfertaRepository : JpaRepository<LoteOferta, Long> {
    fun findByActivoTrueAndStockGreaterThan(stockMinimo: Int): List<LoteOferta>
    fun findByIdProveedorOrderByFechaPublicacionDesc(idProveedor: Long): List<LoteOferta>
}

@Repository
interface VoucherRepository : JpaRepository<Voucher, Long> {
    fun findByCodigoQr(codigoQr: String): Voucher?
    fun existsByCodigoQr(codigoQr: String): Boolean
    fun findAllByOrderByFechaEmisionDesc(): List<Voucher>
    fun findByCompradorEmailIgnoreCaseOrderByFechaEmisionDesc(email: String): List<Voucher>
    fun findByIdProveedorOrderByFechaEmisionDesc(idProveedor: Long): List<Voucher>
    fun findByIdProveedorAndEstadoNot(idProveedor: Long, estado: EstadoVoucher): List<Voucher>
}
