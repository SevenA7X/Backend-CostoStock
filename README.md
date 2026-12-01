# 🛒 CostoStock · Backend (microservicios Spring Boot en Kotlin)

> Backend del marketplace móvil de excedentes **CostoStock**: conecta comercios locales con compradores para reducir el desperdicio de alimentos y medir el impacto ambiental (kg de CO₂ evitados).

Proyecto **100 % Kotlin**, desarrollado en **IntelliJ IDEA**, con **2 microservicios Spring Boot** que se comunican entre sí y consumen la **API externa pública Open Food Facts**.

---

## 1. Nombre del proyecto

**CostoStock Backend**: microservicios `ms-transacciones` (puerto `8081`) y `ms-usuarios` (puerto `8082`) para la app Android CostoStock (Kotlin + Jetpack Compose).

## 2. Integrantes

| Integrante | Responsabilidad en el backend |
|---|---|
| **MARIO ANTONIO QUINTERO ALMENDRAS** | Catálogo y filtro GPS (`CatalogoService`, fórmula de Haversine) |
| **ROMINA PAZ CARRASCO RUIZ** | Vouchers, checkout (`VoucherService`, `VoucherController`) e integración móvil |
| **NICOLAS FERNANDO JARAMILLO ZAMORA** | Métricas de impacto y API externa (`OpenFoodFactsClient`, métricas) |
| **NICOL ANDREINA VALERO LOPEZ** | `ms-usuarios` (registro, login, comercios) y CRUD de lotes |

## 3. Funcionalidades

### Arquitectura

```text
                         ┌──────────────────────────────┐
  App Android  ──HTTP──► │ ms-transacciones  :8081      │ ──HTTP──► Open Food Facts (API externa)
  (Retrofit)             │ catálogo · lotes · vouchers  │           world.openfoodfacts.org
       │                 │ métricas · BD H2 propia       │
       │                 └──────────────┬───────────────┘
       │                                │ GET /api/proveedores/{id}  (comunicación entre microservicios)
       │                 ┌──────────────▼───────────────┐
       └──────HTTP─────► │ ms-usuarios       :8082      │
                         │ compradores · comercios      │
                         │ login · BD H2 propia          │
                         └──────────────────────────────┘
```

Cada microservicio tiene su propia base de datos H2 (en archivo, los datos se mantienen al reiniciar) y se organiza en capas: `controller → service → repository → model`, con `dto`, `client`, `exception`, `config` y `util`.

### `ms-transacciones` (puerto `8081`)
- **Catálogo** con filtro por radio GPS de 5, 15 o 30 km (fórmula de Haversine, RF-08). Oculta los lotes caducados (RF-11) y vuelve al precio normal cuando termina la oferta (RF-10).
- **CRUD de lotes** del comercio:
  - Rechaza **alimentos frescos** (RF-04) y valida categoría, stock, precios, vigencia y fecha de caducidad.
  - Calcula la **comisión del 10 %** que se suma al monto líquido (RF-06).
  - Guarda la **foto nativa** en Base64 y revisa que sea un JPEG o PNG real.
  - Antes de publicar, **consulta a `ms-usuarios`** que el comercio exista y esté validado.
  - Si viene un **código de barras**, busca en **Open Food Facts** la huella de carbono real del producto (kg de CO₂ por kg × peso). Si la API no responde, usa una estimación por categoría.
- **Vouchers de retiro**:
  - Al comprar (RF-14), el servidor calcula los montos, con la comisión de servicio del 5 %, y descuenta el stock.
  - El comercio valida el QR y lo marca como entregado (RF-16).
  - Se puede consultar el historial (RF-17) y cancelar un voucher, lo que devuelve el stock.
- **Métricas del comercio**: ventas totales y del mes, monto líquido, vouchers pendientes y entregados, kg de CO₂ evitados y árboles equivalentes.

### `ms-usuarios` (puerto `8082`)
- **Registro y login de compradores**, con contraseñas cifradas con **BCrypt**.
- **Registro de comercios** con validación del **RUT chileno (módulo 11)**, más un CRUD de comercios y su verificación (`PENDIENTE` / `VALIDADO` / `RECHAZADO`).
- **CRUD de usuarios**: editar, desactivar y eliminar cuentas.

## 4. Endpoints utilizados

### API externa: Open Food Facts (pública, sin API key)
| Método | URL externa | Uso en CostoStock |
|---|---|---|
| `GET` | `https://world.openfoodfacts.org/api/v2/product/{codigoBarras}?fields=...` | Nombre, marca, cantidad, Nutri-Score, Eco-Score y **CO₂ por kg** (Agribalyse) del producto |

Expuesta por el backend en: `GET http://localhost:8081/api/productos-externos/{codigoBarras}`

### `ms-transacciones` · `http://localhost:8081`
| Método | Endpoint | Descripción |
|---|---|---|
| `GET` | `/api/catalogo?lat=&lon=&radioKm=` | Catálogo para la app (formato `LoteOfertaDto`) |
| `GET` | `/api/lotes?idProveedor=` | Lotes de un comercio |
| `GET` | `/api/lotes/{id}` | Detalle de un lote |
| `POST` | `/api/lotes` | Publicar lote (RF-04, RF-06, foto, Open Food Facts) |
| `PUT` | `/api/lotes/{id}` | Editar lote (solo el comercio dueño) |
| `DELETE` | `/api/lotes/{id}` | Retirar lote (borrado lógico) |
| `GET` | `/api/lotes/{id}/foto` | Foto del lote (imagen) |
| `GET` | `/api/lotes/simular-precio?montoLiquido=` | Desglose de la comisión del 10 % |
| `POST` | `/api/vouchers/generar` | Comprar y generar voucher (formato `VoucherNetwork`) |
| `POST` | `/api/vouchers/validar?codigoQr=&idProveedor=` | Validar QR y entregar |
| `GET` | `/api/vouchers` | Historial completo |
| `GET` | `/api/vouchers/comprador/{email}` | Vouchers de un comprador |
| `GET` | `/api/vouchers/proveedor/{idProveedor}` | Vouchers de un comercio |
| `GET` | `/api/vouchers/codigo/{codigoQr}` | Buscar voucher por código |
| `PATCH` | `/api/vouchers/{id}/cancelar` | Cancelar voucher (devuelve el stock) |
| `GET` | `/api/proveedores/{id}/metricas` | Métricas de ventas e impacto del comercio |
| `GET` | `/api/productos-externos/{codigoBarras}` | Producto desde Open Food Facts |

### `ms-usuarios` · `http://localhost:8082`
| Método | Endpoint | Descripción |
|---|---|---|
| `POST` | `/api/auth/registro` | Registro de comprador |
| `POST` | `/api/auth/login` | Inicio de sesión (si es comercio, devuelve `idProveedor`) |
| `POST` | `/api/proveedores/registro` | Registro de comercio |
| `GET` | `/api/proveedores?estado=` | Listar comercios |
| `GET` | `/api/proveedores/{id}` | Ver comercio (lo usa `ms-transacciones`) |
| `PUT` | `/api/proveedores/{id}` | Editar comercio |
| `PATCH` | `/api/proveedores/{id}/verificacion` | Validar o rechazar comercio |
| `DELETE` | `/api/proveedores/{id}` | Eliminar comercio |
| `GET` | `/api/usuarios` · `/api/usuarios/{id}` | Listar y ver usuarios |
| `PUT` | `/api/usuarios/{id}` | Editar usuario |
| `PATCH` | `/api/usuarios/{id}/estado?activo=` | Activar o desactivar |
| `DELETE` | `/api/usuarios/{id}` | Eliminar usuario |

Todos los errores responden en el mismo formato: `{ "error": "mensaje" }` (400, 401, 403, 404, 409, 503).

### Cuentas y datos de ejemplo (precargados automáticamente al iniciar)
| Cuenta | Clave | Tipo |
|---|---|---|
| `test@duocuc.cl` | `123456` | Comprador (la misma de la app) |
| `minimarket@costostock.cl` | `comercio123` | Comercio 1 · Minimarket Demo (validado) |
| `botilleria@costostock.cl` | `comercio123` | Comercio 2 · Botillería El Puerto (validado) |
| `ferreteria@costostock.cl` | `comercio123` | Comercio 3 · Ferretería Cerro Alegre (pendiente) |

`ms-transacciones` carga 5 lotes de ejemplo y 3 vouchers (`CS-DEMO-0001`, `CS-DEMO-0002` y `CS-DEMO-0003`).

## 5. Pasos para ejecutar

### Requisitos
- **JDK 21** (recomendado). En IntelliJ: *File → Project Structure → SDK → Download JDK → 21*.
- **IntelliJ IDEA** (Community o Ultimate). No hace falta instalar Maven: se usa `mvnw`.
- **Internet** la primera vez, para descargar dependencias. Open Food Facts también lo necesita.

### En IntelliJ IDEA
1. *File → Open…* y elegir la carpeta **`costostock-backend`** (la que tiene el `pom.xml` raíz). Confiar en el proyecto (*Trust Project*).
2. Esperar a que Maven descargue las dependencias (barra inferior).
3. Arriba a la derecha, en el selector de ejecución, aparecen 3 configuraciones listas (carpeta `.run/`):
   - **1 - ms-usuarios (8082)** → ▶
   - **2 - ms-transacciones (8081)** → ▶
   - **3 - Pruebas + cobertura (todo)** → ▶
4. Iniciar primero **ms-usuarios** y luego **ms-transacciones**. Cada uno está listo cuando aparece `Tomcat started on port ...`.
5. Probar los endpoints: abrir `http/1-ms-usuarios.http` y `http/2-ms-transacciones.http` y presionar ▶ junto a cada petición.

> También se pueden ejecutar abriendo `MsUsuariosApplication.kt` y `MsTransaccionesApplication.kt` y presionando ▶ junto a `fun main`.

### Desde la terminal (Windows PowerShell)
```powershell
.\mvnw.cmd -DskipTests install                    # compila todo una vez
cd ms-usuarios;      ..\mvnw.cmd spring-boot:run   # terminal 1 (8082)
cd ms-transacciones; ..\mvnw.cmd spring-boot:run   # terminal 2 (8081)
```

### Bases de datos 
- Consola web: `http://localhost:8082/h2-console` (JDBC `jdbc:h2:file:./data/usuariosdb`) y `http://localhost:8081/h2-console` (JDBC `jdbc:h2:file:./data/transaccionesdb`). Usuario `sa`, sin clave.
- Para empezar desde cero, detén los servicios y borra las carpetas `ms-usuarios/data` y `ms-transacciones/data`.

### Pruebas unitarias y cobertura (≥ 80 %)
```powershell
.\mvnw.cmd clean verify
```
- Herramientas: **JUnit 5 + MockK + MockMvc + MockRestServiceServer** y pruebas de integración con `@SpringBootTest`.
- **JaCoCo** genera el reporte en `ms-usuarios/target/site/jacoco/index.html` y `ms-transacciones/target/site/jacoco/index.html`.
- `verify` **falla si la cobertura de líneas baja del 80 %** (regla configurada en cada `pom.xml`).

### Conectar con la app Android (dispositivo físico USB o emulador)
- La app Android apunta a `http://localhost:8081/` (`ms-transacciones`) y `http://localhost:8082/` (`ms-usuarios`).
- Con el dispositivo físico Android conectado por cable USB (*Depuración por USB* activa) o con el emulador encendido, ejecutar en la terminal de Android Studio:
  - **En Windows PowerShell (ruta directa al SDK):**
    ```powershell
    & "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" reverse tcp:8081 tcp:8081
    & "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" reverse tcp:8082 tcp:8082
    ```
  - **Si `adb` está en el PATH del sistema:**
    ```bash
    adb reverse tcp:8081 tcp:8081
    adb reverse tcp:8082 tcp:8082
    ```
  - *(Alternativa para emulador: cambiar `localhost` por `10.0.2.2` en `RetrofitClient.kt`).*
 

---

## Despliegue en Producción (AWS EC2)

Los microservicios se encuentran desplegados en una instancia **AWS EC2** (Amazon Linux 2023) con IP elástica fija (`184.196.220.78`).

### Servicios y Puertos Activos

| Microservicio | Puerto | Función | URL Base en AWS EC2 |
| :--- | :---: | :--- | :--- |
| **`ms-transacciones`** | `8081` | Catálogo geolocalizado, lotes en liquidación y órdenes | `http://184.196.220.78:8081` |
| **`ms-usuarios`** | `8082` | Registro, inicio de sesión y perfiles de usuario | `http://184.196.220.78:8082` |

### Endpoints de Verificación

* **Listar usuarios:** `GET http://184.196.220.78:8082/api/usuarios`
* **Catálogo geolocalizado:** `GET http://184.196.220.78:8081/api/catalogo?lat=-33.0472&lon=-71.6127&radioKm=30`

### Compilación y Ejecución en EC2
# 1. Compilar ambos módulos
./mvnw clean package -DskipTests

# 2. Ejecutar en segundo plano
nohup java -jar ms-usuarios/target/ms-usuarios-1.0.0.jar > ms-usuarios/usuarios.log 2>&1 &
nohup java -jar ms-transacciones/target/ms-transacciones-1.0.0.jar > ms-transacciones/transacciones.log 2>&1 &

## 6. Captura del APK firmado y `.jks`

Los artefactos firmados de producción (`entrega/app-release.apk` y `entrega/costostock-release.jks`) se encuentran alojados en el repositorio del **Frontend Android** (`costostock`).

![APK firmado](docs/capturas/apk-firmado.png)
![Llave generada](docs/capturas/jks.png)

## 7. Planificación (Project) y control de versiones

- **Tablero Projects:** [_(pegar enlace público del tablero Trello)_](https://github.com/users/SevenA7X/projects/3)

- **GitHub:** trabajo colaborativo distribuido entre los integrantes del equipo mediante ramas y commits verificables en ambos repositorios (`Backend-CostoStock` y Frontend Android).

---
Datos de productos: © Open Food Facts contributors, licencia ODbL.
