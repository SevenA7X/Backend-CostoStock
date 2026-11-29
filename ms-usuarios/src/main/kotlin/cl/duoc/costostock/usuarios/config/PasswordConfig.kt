package cl.duoc.costostock.usuarios.config

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.security.crypto.password.PasswordEncoder

@Configuration
class PasswordConfig {
    // BCrypt: cifra la contraseña con "sal" aleatoria; no se puede revertir
    @Bean
    fun passwordEncoder(): PasswordEncoder = BCryptPasswordEncoder()
}
