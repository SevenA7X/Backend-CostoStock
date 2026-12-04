# ⚙️ CostoStock | Backend de Microservicios (Spring Boot + Kotlin)

> Arquitectura de microservicios desplegada en **AWS EC2** para la plataforma móvil **CostoStock** (rescate de sobrestock, reducción de desperdicio alimentario y trazabilidad de huella de carbono).

---

## 👥 Integrantes del Equipo

- **MARIO ANTONIO QUINTERO ALMENDRAS**
- **ROMINA PAZ CARRASCO RUIZ**
- **NICOLAS FERNANDO JARAMILLO ZAMORA**
- **NICOL ANDREINA VALERO LOPEZ**

---

## 🏗️ Arquitectura y Despliegue en Nube (AWS EC2)

El backend opera en una instancia **AWS EC2 (`Amazon Linux`)** bajo la IP elástica **`184.196.220.78`**, exponiendo los siguientes microservicios independientes desarrollados en **Kotlin + Spring Boot**:

| Microservicio | Puerto | Responsabilidad Principal |
| :--- | :---: | :--- |
| **`ms-usuarios`** | `8082` | Registro y autenticación con cifrado BCrypt, validación de RUT chileno (módulo 11), gestión de roles (`COMPRADOR`, `PROVEEDOR`, `ADMIN`) y aprobación de comercios. |
| **`ms-transacciones`** | `8081` | Gestión del catálogo de 15 lotes activos, cálculo de descuentos y comisiones (5%), emisión de vouchers QR únicos (`CS-XXXXXXXX`), aislamiento de historial por cliente y canje en comercio con control `+18`. |
| **`ms-notificaciones`** | `8083` | Registro y consulta de alertas de estado de compra y entrega. |

---

## 🔌 Endpoints Principales

### `ms-usuarios` (`http://184.196.220.78:8082`)
| Método | Ruta | Descripción |
| :--- | :--- | :--- |
| `POST` | `/api/auth/login` | Inicio de sesión para compradores, proveedores y administradores |
| `POST` | `/api/auth/registro` | Registro de nuevo usuario comprador |
| `POST` | `/api/proveedores/registro` | Registro de nuevo comercio proveedor con validación de RUT |

### `ms-transacciones` (`http://184.196.220.78:8081`)
| Método | Ruta | Descripción |
| :--- | :--- | :--- |
| `GET` | `/api/catalogo` | Listado de lotes activos filtrables por geolocalización (`lat`, `lon`, `radioKm`) |
| `POST` | `/api/lotes` | Publicación de nuevo lote por comercio |
| `GET` | `/api/lotes?idProveedor={id}` | Consulta de lotes propios del comercio |
| `PUT` | `/api/lotes/{id}` | Actualización de stock o precio de un lote |
| `DELETE` | `/api/lotes/{id}` | Retiro de oferta del catálogo |
| `GET` | `/api/proveedores/{id}/metricas` | Métricas de ventas, unidades rescatadas e impacto ambiental del comercio |
| `POST` | `/api/vouchers/generar` | Generación de voucher digital (`CS-XXXXXXXX`) tras checkout |
| `GET` | `/api/vouchers` | Consulta de vouchers emitidos (filtrado por usuario comprador) |
| `POST` | `/api/vouchers/validar` | Validación y canje del código QR en el comercio dueño del lote (`idProveedor`) |

---

## 🧪 Datos Precargados (`DatosIniciales.kt`)

Al iniciar los microservicios, se cargan automáticamente las cuentas y el catálogo base para pruebas de punta a punta:

### 1. Cuenta Comprador
- **Correo:** `test@duocuc.cl` | **Contraseña:** `123456`

### 2. Comercios Validados (Contraseña universal: `comercio123`)
| `idProveedor` | Comercio | RUT | Correo | Lotes Asignados |
| :---: | :--- | :--- | :--- | :--- |
| **1** | Minimarket Demo | `76.111.222-8` | `minimarket@costostock.cl` | **#1** Arroz grado 1, **#2** Arvejas congeladas, **#3** Galletas integrales |
| **2** | Botillería El Puerto | `76.222.333-6` | `botilleria@costostock.cl` | **#4** Vino tinto reserva (`+18`), **#5** Cerveza artesanal (`+18`), **#6** Snack papas fritas |
| **3** | Supermercado La Costa | `76.333.444-4` | `ferreteria@costostock.cl` | **#7** Fideos espirales, **#8** Aceite maravilla, **#9** Atún en agua |
| **4** | Almacén Los Pinos | `76.444.555-4` | `almacen@costostock.cl` | **#10** Salsa de tomate, **#11** Harina sin polvos, **#12** Café instantáneo |
| **5** | Panadería El Sol | `76.555.666-K` | `panaderia@costostock.cl` | **#13** Mermelada de durazno, **#14** Té negro, **#15** Bebida Cola 3 Litros |

---

## 🚀 Ejecución Local

Requisitos: **JDK 17+** y **Gradle**.

```bash
# Levantar microservicio de usuarios (puerto 8082)
cd ms-usuarios && ./gradlew bootRun

# Levantar microservicio de transacciones (puerto 8081)
cd ms-transacciones && ./gradlew bootRun

# Levantar microservicio de notificaciones (puerto 8083)
cd ms-notificaciones && ./gradlew bootRun