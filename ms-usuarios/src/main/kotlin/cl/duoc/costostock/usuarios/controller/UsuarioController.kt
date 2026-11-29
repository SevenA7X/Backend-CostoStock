package cl.duoc.costostock.usuarios.controller

import cl.duoc.costostock.usuarios.dto.ActualizarUsuarioRequest
import cl.duoc.costostock.usuarios.dto.UsuarioResponse
import cl.duoc.costostock.usuarios.service.UsuarioService
import jakarta.validation.Valid
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/usuarios")
@CrossOrigin(origins = ["*"])
class UsuarioController(private val usuarioService: UsuarioService) {

    @GetMapping
    fun listar(): ResponseEntity<List<UsuarioResponse>> = ResponseEntity.ok(usuarioService.listar())

    @GetMapping("/{id}")
    fun obtener(@PathVariable id: Long): ResponseEntity<UsuarioResponse> = ResponseEntity.ok(usuarioService.obtener(id))

    @PutMapping("/{id}")
    fun actualizar(
        @PathVariable id: Long,
        @Valid @RequestBody req: ActualizarUsuarioRequest
    ): ResponseEntity<UsuarioResponse> = ResponseEntity.ok(usuarioService.actualizar(id, req))

    // PATCH /api/usuarios/{id}/estado?activo=false  -> desactiva o reactiva la cuenta
    @PatchMapping("/{id}/estado")
    fun cambiarEstado(@PathVariable id: Long, @RequestParam activo: Boolean): ResponseEntity<UsuarioResponse> =
        ResponseEntity.ok(usuarioService.cambiarEstado(id, activo))

    @DeleteMapping("/{id}")
    fun eliminar(@PathVariable id: Long): ResponseEntity<Void> {
        usuarioService.eliminar(id)
        return ResponseEntity.noContent().build()
    }
}
