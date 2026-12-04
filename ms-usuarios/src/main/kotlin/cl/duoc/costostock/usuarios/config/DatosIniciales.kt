package cl.duoc.costostock.usuarios.config

import cl.duoc.costostock.usuarios.model.EstadoVerificacion
import cl.duoc.costostock.usuarios.model.Proveedor
import cl.duoc.costostock.usuarios.model.Rol
import cl.duoc.costostock.usuarios.model.Usuario
import cl.duoc.costostock.usuarios.repository.ProveedorRepository
import cl.duoc.costostock.usuarios.repository.UsuarioRepository
import cl.duoc.costostock.usuarios.util.RutValidator
import org.springframework.boot.CommandLineRunner
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Component

// Carga cuentas de ejemplo la primera vez que se inicia (si la base está vacía).
// Los comercios 1 al 5 coinciden con los 15 lotes del catálogo en ms-transacciones.
@Component
class DatosIniciales(
    private val usuarios: UsuarioRepository,
    private val proveedores: ProveedorRepository,
    private val encoder: PasswordEncoder
) : CommandLineRunner {

    override fun run(vararg args: String) {
        if (usuarios.count() > 0) return

        // Comprador de prueba (el mismo que trae AuthViewModel en la app)
        usuarios.save(Usuario(nombre = "Usuario Test", email = "test@duocuc.cl", passwordHash = hash("123456")))

        crearComercio(
            email = "minimarket@costostock.cl", clave = "comercio123", rut = "76.123.456-0",
            razonSocial = "Comercial Minimarket Demo SpA", nombre = "Minimarket Demo",
            direccion = "Av. Brasil 456, Valparaíso", lat = -33.0458, lon = -71.6197,
            estado = EstadoVerificacion.VALIDADO
        )
        crearComercio(
            email = "botilleria@costostock.cl", clave = "comercio123", rut = "77.654.321-7",
            razonSocial = "Botillería El Puerto Ltda.", nombre = "Botillería El Puerto",
            direccion = "Av. Libertad 1200, Viña del Mar", lat = -33.0150, lon = -71.5400,
            estado = EstadoVerificacion.VALIDADO
        )
        crearComercio(
            email = "ferreteria@costostock.cl", clave = "comercio123", rut = "78.111.222-4",
            razonSocial = "Ferretería Cerro Alegre EIRL", nombre = "Supermercado La Costa",
            direccion = "Templeman 300, Valparaíso", lat = -33.0410, lon = -71.6290,
            estado = EstadoVerificacion.VALIDADO
        )
        crearComercio(
            email = "almacen@costostock.cl", clave = "comercio123", rut = "76.444.555-4",
            razonSocial = "Almacén Los Pinos SpA", nombre = "Almacén Los Pinos",
            direccion = "Av. Los Pinos 450, Quilpué", lat = -33.0458, lon = -71.6197,
            estado = EstadoVerificacion.VALIDADO
        )
        crearComercio(
            email = "panaderia@costostock.cl", clave = "comercio123", rut = "76.555.666-K",
            razonSocial = "Panadería El Sol Ltda.", nombre = "Panadería El Sol",
            direccion = "Calle El Sol 890, Quilpué", lat = -33.0472, lon = -71.6127,
            estado = EstadoVerificacion.VALIDADO
        )
    }

    private fun crearComercio(
        email: String, clave: String, rut: String, razonSocial: String, nombre: String,
        direccion: String, lat: Double, lon: Double, estado: EstadoVerificacion
    ) {
        val usuario = usuarios.save(Usuario(nombre = nombre, email = email, passwordHash = hash(clave), rol = Rol.PROVEEDOR))
        proveedores.save(
            Proveedor(
                idUsuario = usuario.id!!, rutComercial = RutValidator.normalizar(rut), razonSocial = razonSocial,
                nombreFantasia = nombre, direccionSucursal = direccion, telefono = "+56912345678",
                patenteComercial = "PAT-2026-${usuario.id}", correo = email, latitud = lat, longitud = lon,
                estadoVerificacion = estado
            )
        )
    }

    private fun hash(clave: String): String = encoder.encode(clave)!!
}