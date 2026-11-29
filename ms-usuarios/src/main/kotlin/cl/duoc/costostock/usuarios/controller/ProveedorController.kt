package cl.duoc.costostock.usuarios.controller

import cl.duoc.costostock.usuarios.dto.ActualizarProveedorRequest
import cl.duoc.costostock.usuarios.dto.ProveedorResponse
import cl.duoc.costostock.usuarios.dto.RegistroProveedorRequest
import cl.duoc.costostock.usuarios.dto.VerificacionRequest
import cl.duoc.costostock.usuarios.model.EstadoVerificacion
import cl.duoc.costostock.usuarios.service.ProveedorService
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/proveedores")
@CrossOrigin(origins = ["*"])
class ProveedorController(private val proveedorService: ProveedorService) {

    // POST /api/proveedores/registro  -> registro de comercio (201)
    @PostMapping("/registro")
    fun registrar(@Valid @RequestBody req: RegistroProveedorRequest): ResponseEntity<ProveedorResponse> =
        ResponseEntity.status(HttpStatus.CREATED).body(proveedorService.registrar(req))

    // GET /api/proveedores  o  /api/proveedores?estado=PENDIENTE
    @GetMapping
    fun listar(@RequestParam(required = false) estado: EstadoVerificacion?): ResponseEntity<List<ProveedorResponse>> =
        ResponseEntity.ok(proveedorService.listar(estado))

    @GetMapping("/{id}")
    fun obtener(@PathVariable id: Long): ResponseEntity<ProveedorResponse> =
        ResponseEntity.ok(proveedorService.obtener(id))

    @PutMapping("/{id}")
    fun actualizar(
        @PathVariable id: Long,
        @RequestBody req: ActualizarProveedorRequest
    ): ResponseEntity<ProveedorResponse> = ResponseEntity.ok(proveedorService.actualizar(id, req))

    // PATCH /api/proveedores/{id}/verificacion  body: { "estado": "VALIDADO" }
    @PatchMapping("/{id}/verificacion")
    fun verificar(
        @PathVariable id: Long,
        @Valid @RequestBody req: VerificacionRequest
    ): ResponseEntity<ProveedorResponse> = ResponseEntity.ok(proveedorService.verificar(id, req.estado!!))

    @DeleteMapping("/{id}")
    fun eliminar(@PathVariable id: Long): ResponseEntity<Void> {
        proveedorService.eliminar(id)
        return ResponseEntity.noContent().build()
    }
}
