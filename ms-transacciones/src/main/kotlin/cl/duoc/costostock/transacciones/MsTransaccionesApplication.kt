package cl.duoc.costostock.transacciones

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

// Microservicio de transacciones: catálogo de ofertas, lotes, vouchers de retiro y métricas
@SpringBootApplication
class MsTransaccionesApplication

fun main(args: Array<String>) {
    runApplication<MsTransaccionesApplication>(*args)
}
