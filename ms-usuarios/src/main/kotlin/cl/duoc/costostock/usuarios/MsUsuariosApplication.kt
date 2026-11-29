package cl.duoc.costostock.usuarios

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

// Microservicio de usuarios: compradores y comercios (proveedores) de CostoStock
@SpringBootApplication
class MsUsuariosApplication

fun main(args: Array<String>) {
    runApplication<MsUsuariosApplication>(*args)
}
