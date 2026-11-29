# 🛒 CostoStock · Backend (microservicios Spring Boot en Kotlin)

> Backend del marketplace móvil de excedentes **CostoStock**: conecta comercios locales con compradores para reducir el desperdicio de alimentos y medir el impacto ambiental (kg de CO₂ evitados).

Proyecto **100 % Kotlin**, desarrollado en **IntelliJ IDEA**, con **2 microservicios Spring Boot** que se comunican entre sí y consumen la **API externa pública Open Food Facts**.

---

## 1. Nombre del proyecto

**CostoStock Backend**: microservicios `ms-transacciones` y `ms-usuarios` para la app Android CostoStock (Kotlin + Jetpack Compose).

## 2. Integrantes

> ✏️ Ajustar a la pareja o equipo que entrega. Cada integrante debe tener commits propios en este repositorio.

| Integrante | Responsabilidad en el backend |
|---|---|
| MARIO ANTONIO QUINTERO ALMENDRAS | Catálogo y filtro GPS (`CatalogoService`, Haversine) |
| ROMINA PAZ CARRASCO RUIZ | Vouchers y checkout (`VoucherService`, `VoucherController`) |
| NICOLAS FERNANDO JARAMILLO ZAMORA | Métricas de impacto y API externa (`OpenFoodFactsClient`, métricas) |
| NICOL ANDREINA VALERO LOPEZ | `ms-usuarios` (registro, login, comercios) y CRUD de lotes |

## 3. Funcionalidades

### Arquitectura

```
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

### ms-transacciones (puerto 8081)
- **Catálogo** con filtro por radio GPS de 5, 15 o 30 km (fórmula de Haversine, RF-08). Oculta los lotes caducados (RF-11) y vuelve al precio normal cuando termina la oferta (RF-10).
- **CRUD de lotes** del comercio:
  - Rechaza **alimentos frescos** (RF-04) y valida categoría, stock, precios, vigencia y fecha de caducidad.
  - Calcula la **comisión del 10 %** que se suma al monto líquido (RF-06).
  - Guarda la **foto nativa** en Base64 y revisa que sea un JPEG o PNG real.
  - Antes de publicar, **consulta a ms-usuarios** que el comercio exista y esté validado.
  - Si viene un **código de barras**, busca en **Open Food Facts** la huella de carbono real del producto (kg de CO₂ por kg × peso). Si la API no responde, usa una estimación por categoría.
- **Vouchers de retiro**:
  - Al comprar (RF-14), el servidor calcula los montos, con la comisión de servicio del 5 %, y descuenta el stock.
  - El comercio valida el QR y lo marca como entregado (RF-16).
  - Se puede consultar el historial (RF-17) y cancelar un voucher, lo que devuelve el stock.
- **Métricas del comercio**: ventas totales y del mes, monto líquido, vouchers pendientes y entregados, kg de CO₂ evitados y árboles equivalentes.

### ms-usuarios (puerto 8082)
- **Registro y login de compradores**, con contraseñas cifradas con **BCrypt**.
- **Registro de comercios** con validación del **RUT chileno (módulo 11)**, más un CRUD de comercios y su verificación (PENDIENTE / VALIDADO / RECHAZADO).
- **CRUD de usuarios**: editar, desactivar y eliminar cuentas.

## 4. Endpoints utilizados

### API externa: Open Food Facts (pública, sin API key)
| Método | URL externa | Uso en CostoStock |
|---|---|---|
| GET | `https://world.openfoodfacts.org/api/v2/product/{codigoBarras}?fields=...` | Nombre, marca, cantidad, Nutri-Score, Eco-Score y **CO₂ por kg** (Agribalyse) del producto |

Expuesta por el backend en: `GET http://localhost:8081/api/productos-externos/{codigoBarras}`

### ms-transacciones · `http://localhost:8081`
| Método | Endpoint | Descripción |
|---|---|---|
| GET | `/api/catalogo?lat=&lon=&radioKm=` | Catálogo para la app (formato `LoteOfertaDto`) |
| GET | `/api/lotes?idProveedor=` | Lotes de un comercio |
| GET | `/api/lotes/{id}` | Detalle de un lote |
| POST | `/api/lotes` | Publicar lote (RF-04, RF-06, foto, Open Food Facts) |
| PUT | `/api/lotes/{id}` | Editar lote (solo el comercio dueño) |
| DELETE | `/api/lotes/{id}` | Retirar lote (borrado lógico) |
| GET | `/api/lotes/{id}/foto` | Foto del lote (imagen) |
| GET | `/api/lotes/simular-precio?montoLiquido=` | Desglose de la comisión del 10 % |
| POST | `/api/vouchers/generar` | Comprar y generar voucher (formato `VoucherNetwork`) |
| POST | `/api/vouchers/validar?codigoQr=&idProveedor=` | Validar QR y entregar |
| GET | `/api/vouchers` | Historial completo |
| GET | `/api/vouchers/comprador/{email}` | Vouchers de un comprador |
| GET | `/api/vouchers/proveedor/{idProveedor}` | Vouchers de un comercio |
| GET | `/api/vouchers/codigo/{codigoQr}` | Buscar voucher por código |
| PATCH | `/api/vouchers/{id}/cancelar` | Cancelar voucher (devuelve el stock) |
| GET | `/api/proveedores/{id}/metricas` | Métricas de ventas e impacto del comercio |
| GET | `/api/productos-externos/{codigoBarras}` | Producto desde Open Food Facts |

### ms-usuarios · `http://localhost:8082`
| Método | Endpoint | Descripción |
|---|---|---|
| POST | `/api/auth/registro` | Registro de comprador |
| POST | `/api/auth/login` | Inicio de sesión (si es comercio, devuelve `idProveedor`) |
| POST | `/api/proveedores/registro` | Registro de comercio |
| GET | `/api/proveedores?estado=` | Listar comercios |
| GET | `/api/proveedores/{id}` | Ver comercio (lo usa ms-transacciones) |
| PUT | `/api/proveedores/{id}` | Editar comercio |
| PATCH | `/api/proveedores/{id}/verificacion` | Validar o rechazar comercio |
| DELETE | `/api/proveedores/{id}` | Eliminar comercio |
| GET | `/api/usuarios` · `/api/usuarios/{id}` | Listar y ver usuarios |
| PUT | `/api/usuarios/{id}` | Editar usuario |
| PATCH | `/api/usuarios/{id}/estado?activo=` | Activar o desactivar |
| DELETE | `/api/usuarios/{id}` | Eliminar usuario |

Todos los errores responden en el mismo formato: `{ "error": "mensaje" }` (400, 401, 403, 404, 409, 503).

### Cuentas y datos de ejemplo (se crean solos la primera vez)
| Cuenta | Clave | Tipo |
|---|---|---|
| `test@duocuc.cl` | `123456` | Comprador (la misma de la app) |
| `minimarket@costostock.cl` | `comercio123` | Comercio 1 · Minimarket Demo (validado) |
| `botilleria@costostock.cl` | `comercio123` | Comercio 2 · Botillería El Puerto (validado) |
| `ferreteria@costostock.cl` | `comercio123` | Comercio 3 · Ferretería Cerro Alegre (pendiente) |

ms-transacciones carga 5 lotes de ejemplo y 3 vouchers (`CS-DEMO-0001`, `CS-DEMO-0002` y `CS-DEMO-0003`).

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
5. Probar los endpoints: abrir `http/1-ms-usuarios.http` y `http/2-ms-transacciones.http` y presionar ▶ junto a cada petición. Si tu edición de IntelliJ no tiene el cliente HTTP integrado, usa Postman.

> También se pueden ejecutar abriendo `MsUsuariosApplication.kt` y `MsTransaccionesApplication.kt` y presionando ▶ junto a `fun main`.

### Desde la terminal (Windows)
```powershell
.\mvnw.cmd -DskipTests install                 # compila todo una vez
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
- `verify` **falla si la cobertura de líneas baja del 80 %** (regla en cada `pom.xml`).

### Conectar la app Android
- La app ya apunta a `http://localhost:8081/` (catálogo y vouchers). En el emulador hay dos opciones:
  - ejecutar `adb reverse tcp:8081 tcp:8081` y `adb reverse tcp:8082 tcp:8082`, o
  - cambiar la URL base a `http://10.0.2.2:8081/` (y `http://10.0.2.2:8082/` para usuarios).
- En `docs/integracion-app/` hay archivos Kotlin de referencia (Retrofit) para conectar:
  - el login y los registros con `ms-usuarios`;
  - la publicación de lotes y las métricas con `ms-transacciones`;
  - la **API externa desde la app**, con una instancia de Retrofit separada, como pide la rúbrica.

## 6. Captura del APK firmado y .jks

> El APK firmado y la llave `.jks` pertenecen al repositorio de la **app móvil**. Agregar aquí las capturas:

- `docs/capturas/apk-firmado.png`: *Build → Generate Signed App Bundle / APK* terminado.
- `docs/capturas/jks.png`: la llave `.jks` generada y la configuración `signingConfigs` en `app/build.gradle.kts`.

## Planificación (Trello) y control de versiones

- Tablero Trello: *(agregar enlace y captura en `docs/capturas/trello.png`)*.
- Sugerencia de commits por integrante: uno por funcionalidad (`feat(lotes): validación RF-04`, `test(vouchers): cancelación devuelve stock`, etc.) para que se vea el aporte de cada uno.

---
Datos de productos: © Open Food Facts contributors, licencia ODbL.
