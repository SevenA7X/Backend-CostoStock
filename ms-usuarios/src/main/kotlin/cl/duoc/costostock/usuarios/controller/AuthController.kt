package cl.duoc.costostock.usuarios.controller

import cl.duoc.costostock.usuarios.dto.LoginRequest
import cl.duoc.costostock.usuarios.dto.RegistroRequest
import cl.duoc.costostock.usuarios.dto.UsuarioResponse
import cl.duoc.costostock.usuarios.service.AuthService
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/auth")
@CrossOrigin(origins = ["*"])
class AuthController(private val authService: AuthService) {

    // POST /api/auth/registro  -> crea una cuenta de comprador (201)
    @PostMapping("/registro")
    fun registrar(@Valid @RequestBody req: RegistroRequest): ResponseEntity<UsuarioResponse> =
        ResponseEntity.status(HttpStatus.CREATED).body(authService.registrar(req))

    // POST /api/auth/login  -> 200 con los datos del usuario, o 401
    @PostMapping("/login")
    fun login(@Valid @RequestBody req: LoginRequest): ResponseEntity<UsuarioResponse> =
        ResponseEntity.ok(authService.login(req))
}
