# 🍔 El Buen Sabor - Backend API

Repositorio del backend de **El Buen Sabor**, un sistema web de pedidos y gestión para una hamburguesería de Godoy Cruz (Mendoza), desarrollado con **Java + Spring Boot** con una arquitectura en capas (controlador → servicio → repositorio).

👉 Frontend: [FRONT-buen-sabor](https://github.com/biancaperrotta2/FRONT-buen-sabor)

## 👥 Integrantes del equipo

- [@biancaperrotta2](https://www.github.com/biancaperrotta2) – Backend y Frontend

## 📦 Tecnologías utilizadas

- Java 21
- Spring Boot 3.4 (Web, Security, Data JPA, Validation)
- MySQL 8 (H2 en memoria para los tests)
- JWT (autenticación) + permisos por rol
- MapStruct
- Lombok
- OpenPDF (facturas)
- Cloudinary
- Mercado Pago SDK
- Firebase Auth y Google Sign-In
- JUnit 5 + Mockito

## 📁 Estructura del proyecto

Cada recurso sigue la misma estructura en capas, en `src/main/java/com/aluracursos/buensaborbp/`:

- `controller/` – endpoints REST
- `service/` – reglas de negocio y transacciones
- `repository/` – acceso a datos (Spring Data JPA)
- `entity/` – entidades JPA
- `dto/` y `mapper/` – objetos de entrada y salida y su conversión
- `configuracion/` e `infra/security/` – seguridad (JWT), CORS e integraciones

👉 Diagrama de clases en [docs/uml](docs/uml) y diagrama entidad-relación en [DIAGRAMA_ER.md](DIAGRAMA_ER.md).

## ⚙️ Instrucciones de instalación y ejecución

### 1. Clonar el repositorio

```bash
git clone https://github.com/biancaperrotta2/Buen-Sabor-BP.git
cd Buen-Sabor-BP
```

### 2. Configurar las credenciales

Copiar `src/main/resources/application-local.properties.example` como `application-local.properties` (misma carpeta) y completar:

```properties
# MySQL
spring.datasource.username=root
spring.datasource.password=...

# JWT
api.security.secret=...

# Cloudinary
cloudinary.api_key=...
cloudinary.api_secret=...

# Mercado Pago (credenciales de prueba)
mercadopago.access-token=TEST-...
mercadopago.webhook-secret=...

# Google Sign-In
google.oauth.client-id=...apps.googleusercontent.com
```

⚠️ Lo mínimo para arrancar es el usuario de MySQL y `api.security.secret`. Sin las demás credenciales el sistema funciona, pero no se puede pagar online, subir fotos ni ingresar con Google.

⚠️ Para "¿Olvidaste tu contraseña?" hace falta además la clave de Firebase en `src/main/resources/firebase-service-account.json`. Ninguno de los dos archivos se sube al repositorio.

### 3. Levantar el proyecto

⚠️ Asegurate de tener corriendo MySQL con una base de datos vacía llamada `elbuensaborbp`. Las tablas se crean solas.

```bash
./mvnw spring-boot:run      # Linux / macOS / Git Bash
.\mvnw.cmd spring-boot:run  # Windows
```

La API queda en `http://localhost:8080`. Con la base vacía, carga sola el catálogo y las cuentas de prueba:

| Rol | Email | Contraseña |
|---|---|---|
| Administrador | admin@elbuensabor.com | BuenSabor2024 |
| Cajero | cajero.prueba@example.com | Pruebab6c2a9 |
| Cocinero | cocinero.prueba@example.com | Coci9e465b13 |
| Repartidor | repartidor.prueba@example.com | Pruebac6705b |
| Cliente | cliente.prueba@example.com | ClienteDemo2026 |

## 📌 Módulos implementados en el Backend

### 🔐 Módulo de Autenticación y Seguridad
- Login con JWT, con Google y registro de clientes
- Recuperación de contraseña con Firebase
- Gestión del perfil y baja de la propia cuenta
- Validación de roles y permisos

### 🍔 Módulo de Productos
- CRUD de categorías, insumos, semielaborados, productos (con receta) y promociones
- Existencias por lote y compras a proveedor
- Control de stock: reserva al pedir, descuento al aceptar y liberación al cancelar
- Costo y precio de venta recalculados con la última compra

### 📦 Módulo de Pedidos
- Carrito y generación de pedidos con delivery o retiro (10% de descuento)
- Verificación de stock antes de pedir
- Cambio de estados por rol (cajero, cocina, repartidor) con historial
- Hora estimada según la fórmula del enunciado

### 👥 Módulo de Usuarios
- CRUD de clientes y empleados
- Domicilios con mapa
- Asignación y control de roles

### 📄 Módulo de Facturación
- Factura automática al entregar una orden pagada
- Vista previa en HTML y descarga en PDF

### 📈 Módulo de Estadísticas y Reportes
- Ranking de productos más vendidos
- Ingresos y ganancia por período
- Órdenes agrupadas por cliente
- Ventas del día y control de stock

### ☁️ Módulo de Imágenes
- Subida de imágenes a Cloudinary para productos, insumos y promociones

### 💳 Módulo de Pagos
- Integración con Mercado Pago (Checkout Pro), webhook con firma y verificación del pago
- Reintegro al rechazar una orden pagada
- Pago con criptomonedas (pasarela simulada para la demo)

### 🛡️ Otros módulos
- Manejo de errores centralizado (`GlobalExceptionHandler`)
- Datos iniciales al arrancar con la base vacía

## 📅 Última actualización Readme

📆 2026-12-10
