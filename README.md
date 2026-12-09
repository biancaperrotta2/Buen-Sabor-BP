# El Buen Sabor — Backend

API REST del sistema **El Buen Sabor**, un local de comidas de Godoy Cruz (Mendoza): catálogo, carrito, pedidos con delivery o retiro en el local, pago con Mercado Pago (o criptomonedas simuladas), pantallas de cajero, cocina y repartidor, facturación en PDF, stock con recetas, existencias y reportes para el administrador.

- **Frontend (React):** <https://github.com/biancaperrotta2/FRONT-buen-sabor>
- **Diagrama de clases (UML):** [docs/uml](docs/uml) — ver más abajo

| | |
|---|---|
| Lenguaje | Java 21 |
| Framework | Spring Boot 3.4.2 (Web, Data JPA, Security, Validation) |
| Base de datos | MySQL 8 (H2 en memoria para los tests) |
| Seguridad | JWT propio (`com.auth0:java-jwt`) + `@PreAuthorize` por rol |
| Integraciones | Mercado Pago (Checkout Pro + webhooks), Cloudinary (imágenes), Firebase Auth (recuperar contraseña), Google Sign-In, OpenPDF (facturas) |
| Mapeo | MapStruct + Lombok |
| Tests | JUnit 5 + Mockito + Spring Boot Test (308 tests) |

---

## 1. Cómo levantarlo

### Requisitos
- **JDK 21** (el proyecto compila con `release 21`).
- **MySQL 8** corriendo en `localhost:3306` con una base vacía llamada `elbuensaborbp`. Las tablas se crean solas al arrancar (`spring.jpa.hibernate.ddl-auto=update`).
- No hace falta instalar Maven: se usa el *wrapper* incluido (`mvnw` / `mvnw.cmd`).

### Configuración (secretos)
Los datos sensibles no están en el repositorio. Antes de arrancar:

1. Copiar [`src/main/resources/application-local.properties.example`](src/main/resources/application-local.properties.example) como `application-local.properties` (misma carpeta) y completar: usuario y contraseña de MySQL, credenciales de Cloudinary, el secreto del JWT, las credenciales **de prueba** de Mercado Pago, el Client ID de Google.
2. *(Opcional)* Colocar la clave de la cuenta de servicio de Firebase en `src/main/resources/firebase-service-account.json`. Sin ese archivo la aplicación arranca igual y todo funciona salvo "¿Olvidaste tu contraseña?" (queda avisado en el log).

Ambos archivos están en `.gitignore`. Lo mínimo para arrancar es el usuario y la contraseña de MySQL y `api.security.secret`; sin las credenciales de Mercado Pago o Cloudinary el sistema funciona, pero no se puede pagar online ni subir fotos.

### Arrancar

```bash
# Windows (cmd o PowerShell)
.\mvnw.cmd spring-boot:run

# Linux / macOS / Git Bash
./mvnw spring-boot:run
```

La API queda en **http://localhost:8080**. Por ejemplo, `GET http://localhost:8080/local` (público) devuelve los datos y el horario del local.

### Datos iniciales
La primera vez que arranca con la base **vacía**, el backend carga solo [`datos-iniciales.sql`](src/main/resources/datos-iniciales.sql) ([`DatosIniciales`](src/main/java/com/aluracursos/buensaborbp/configuracion/DatosIniciales.java)): el catálogo completo (60 insumos con stock, 30 productos con receta y foto, 5 combos, 12 bebidas, categorías), las ciudades con su costo de envío, la sucursal y estas cuentas de prueba:

| Rol | Email | Contraseña |
|---|---|---|
| Administrador | admin@elbuensabor.com | BuenSabor2024 |
| Cajero | cajero.prueba@example.com | Pruebab6c2a9 |
| Cocinero | cocinero.prueba@example.com | Coci9e465b13 |
| Repartidor | repartidor.prueba@example.com | Pruebac6705b |
| Cliente | cliente.prueba@example.com | ClienteDemo2026 |

Si la base ya tiene usuarios no hace nada. Para volver a empezar de cero: borrar la base, crearla vacía y arrancar de nuevo. El local atiende de 18:00 a 00:00; fuera de ese horario el administrador puede tocar **"Abrir el local ahora"** en el panel de Administración.

> Si `JAVA_HOME` apunta a otro JDK, Maven falla con *"release version 21 not supported"*. Se arregla apuntándolo al JDK 21, por ejemplo en PowerShell: `$env:JAVA_HOME="C:\Program Files\Java\jdk-21..."`.

### Desde un IDE
- **IntelliJ IDEA:** *Open* → la carpeta que contiene `pom.xml` → JDK 21 en *Project Structure* → ejecutar `BuenSaborBpApplication`.
- **VS Code / Cursor:** con el *Extension Pack for Java*, abrir la carpeta y ejecutar `BuenSaborBpApplication` (o la tarea `spring-boot:run`).

### Tests

```bash
./mvnw test                          # toda la suite (308 tests)
./mvnw test -Dtest=PedidoServiceImplTest
```

Los tests no usan MySQL: los unitarios usan Mockito y los de integración de seguridad usan H2 en memoria (perfil `h2`).

### Avisos de Mercado Pago (opcional)
Mercado Pago avisa los pagos por *webhook* a `POST /webhooks/mercadopago`. Para que lleguen a una máquina local hace falta un túnel público:

```bash
ngrok http 8080 --url=<tu-dominio>.ngrok-free.dev
```

(en Windows, `iniciar-ngrok.bat`). La URL `https://<tu-dominio>/webhooks/mercadopago` se configura una sola vez en el panel de la aplicación de Mercado Pago. **Sin ngrok el pago igual funciona:** el sistema consulta a la API de Mercado Pago al volver del checkout y el cajero tiene el botón *"Verificar pago en Mercado Pago"*.

---

## 2. Arquitectura

Arquitectura en capas, repetida para cada entidad:

```
Controller  →  Service (interfaz + Impl)  →  Repository (Spring Data JPA)  →  Entity (JPA)
     ↑ DTOs (request / response)    ↑ Mappers (MapStruct)
```

| Paquete | Qué contiene |
|---|---|
| [`entity`](src/main/java/com/aluracursos/buensaborbp/entity) | Entidades JPA y la lógica de dominio (stock, costos, totales). Enums en `entity/Enums`. |
| [`dto`](src/main/java/com/aluracursos/buensaborbp/dto) | Lo que viaja por la red: `XxxRequest`, `XxxBaseResponse` (listas), `XxxFullResponse` (detalle). Nunca se devuelve una entidad. |
| [`mapper`](src/main/java/com/aluracursos/buensaborbp/mapper) | Interfaces MapStruct entidad ↔ DTO. |
| [`repository`](src/main/java/com/aluracursos/buensaborbp/repository) | Repositorios Spring Data, con consultas JPQL para búsqueda + paginado. |
| [`service`](src/main/java/com/aluracursos/buensaborbp/service) | Reglas de negocio y transacciones. |
| [`controller`](src/main/java/com/aluracursos/buensaborbp/controller) | Endpoints REST y reglas de acceso por rol. |
| [`configuracion`](src/main/java/com/aluracursos/buensaborbp/configuracion) | Seguridad, CORS, Cloudinary, Mercado Pago, Firebase. |
| [`infra/security`](src/main/java/com/aluracursos/buensaborbp/infra/security) | Filtro JWT, emisión/validación de tokens y chequeos de "es dueño de este pedido". |
| [`exception`](src/main/java/com/aluracursos/buensaborbp/exception) | `GlobalExceptionHandler`: respuestas de error uniformes (400, 401, 403, 404, 409, 422). |

### Diagrama de clases

![Diagrama de clases](docs/uml/diagrama-clases.png)

Fuente editable: [`docs/uml/diagrama-clases.puml`](docs/uml/diagrama-clases.puml) (PlantUML). También en [SVG](docs/uml/diagrama-clases.svg).

Tres jerarquías usan herencia JPA `JOINED`:
- **`Articulo`** → `ArticuloInsumo` (materia prima con stock real), `ArticuloManufacturado` (plato con receta; si `esSemielaborado`, tiene stock propio por lotes) y `Promocion` (combo de otros artículos).
- **`Usuario`** → `Cliente` y `Empleado` (el rol define qué puede hacer: ADMIN, CAJERO, COCINERO, REPARTIDOR).
- **`Imagen`** → `ImagenArticulo`, `ImagenPromocion`, `ImagenUsuario`.

---

## 3. Recorrido por el código (lo más importante)

### Ciclo de vida del pedido
`PENDIENTE → EN_PROCESO → (DEMORADO) → PREPARADO → (EN_CAMINO, solo delivery) → ENTREGADO`, o `CANCELADO`.

- Transiciones válidas: `TRANSICIONES_VALIDAS` en [`PedidoServiceImpl`](src/main/java/com/aluracursos/buensaborbp/service/PedidoServiceImpl.java).
- Qué estados puede elegir cada rol: `estadosPermitidos` y `validarPermisoDeRol` (mismo archivo). El cocinero solo marca Demorado/Listo; el cajero acepta, rechaza y entrega retiros; el delivery lo cierra el repartidor (`/pedidos/{id}/tomar` y `/entregar`).
- Cada cambio queda en [`HistorialEstadoPedido`](src/main/java/com/aluracursos/buensaborbp/entity/HistorialEstadoPedido.java) con fecha y usuario.
- El pedido se arma desde el carrito persistido del cliente ([`CarritoController`](src/main/java/com/aluracursos/buensaborbp/controller/CarritoController.java)); el total suma el envío de la ciudad (delivery) o resta 10 % (retiro): `Pedido.calcularTotal()` en [`Pedido`](src/main/java/com/aluracursos/buensaborbp/entity/Pedido.java).

### Stock y recetas
- Al crear el pedido se **reserva** stock, al aceptarlo se **descuenta** y al cancelarlo se **libera**: `reservarStock / confirmarStock / liberarStock` en [`Articulo`](src/main/java/com/aluracursos/buensaborbp/entity/Articulo.java) y sus subclases.
- Un plato no tiene stock propio: descuenta en cascada los insumos de su receta ([`ArticuloManufacturado`](src/main/java/com/aluracursos/buensaborbp/entity/ArticuloManufacturado.java), `ArticuloManufacturadoDetalle`). Las cantidades se convierten a la unidad base con [`UnidadMedidaEnum`](src/main/java/com/aluracursos/buensaborbp/entity/Enums/UnidadMedidaEnum.java) (gr → kg, ml → l).
- Un **semielaborado** (p. ej. masa) tiene lotes con vencimiento que se consumen por orden de vencimiento: [`ExistenciaSemielaboradoService`](src/main/java/com/aluracursos/buensaborbp/service/ExistenciaSemielaboradoService.java).
- Las compras de insumos se registran como existencias y actualizan el precio de costo: [`ExistenciaInsumoService`](src/main/java/com/aluracursos/buensaborbp/service/ExistenciaInsumoService.java).
- Si cambia el costo de un insumo, se recalcula el de todos los productos que lo usan: [`RecalculoCostoProductos`](src/main/java/com/aluracursos/buensaborbp/service/RecalculoCostoProductos.java). Los pedidos ya hechos conservan su costo.

### Tiempo estimado
[`TiempoEstimadoPedido`](src/main/java/com/aluracursos/buensaborbp/service/TiempoEstimadoPedido.java) aplica la fórmula del enunciado: suma del tiempo de cocción de lo pedido + (cocción de los pedidos en cocina ÷ cocineros activos) + 10 minutos si es delivery.

### Pagos
- **Mercado Pago:** `crearPreferenciaPago` en `PedidoServiceImpl` crea la preferencia; [`WebhookMercadoPagoController`](src/main/java/com/aluracursos/buensaborbp/controller/WebhookMercadoPagoController.java) valida la firma `x-signature` y aplica el pago; `verificarPago` consulta la API como respaldo ([`MercadoPagoPagos`](src/main/java/com/aluracursos/buensaborbp/service/MercadoPagoPagos.java)). Un pago rechazado cancela el pedido y libera el stock; un pedido pagado que el cajero rechaza pide el reintegro.
- **Efectivo:** el cajero o el repartidor confirman el cobro (`PATCH /pedidos/{id}/pago/confirmar`).
- **Criptomonedas:** interfaz [`PasarelaCripto`](src/main/java/com/aluracursos/buensaborbp/service/PasarelaCripto.java) con una implementación **simulada** (por defecto, no mueve dinero) y otra para CoinGate (`cripto.proveedor=coingate`).
- **Factura:** se genera sola cuando el pedido queda Entregado y Pagado ([`FacturaServiceImpl`](src/main/java/com/aluracursos/buensaborbp/service/FacturaServiceImpl.java)); [`FacturaDocumentRenderer`](src/main/java/com/aluracursos/buensaborbp/service/FacturaDocumentRenderer.java) la arma en HTML y PDF.

### Seguridad
- [`SecurityConfig`](src/main/java/com/aluracursos/buensaborbp/configuracion/SecurityConfig.java): API sin sesión; el [`SecurityFilter`](src/main/java/com/aluracursos/buensaborbp/infra/security/SecurityFilter.java) lee el `Authorization: Bearer <jwt>` emitido por [`TokenService`](src/main/java/com/aluracursos/buensaborbp/infra/security/TokenService.java).
- Cada endpoint declara quién puede usarlo con `@PreAuthorize("hasRole(...)")`; los chequeos de pertenencia (un cliente solo ve sus pedidos) están en `PedidoSecurity` y `ClienteSecurity`.
- Una cuenta deshabilitada no puede entrar aunque tenga un token válido.
- Login por email y contraseña (BCrypt), con Google, o con Firebase después de recuperar la contraseña ([`AuthController`](src/main/java/com/aluracursos/buensaborbp/controller/AuthController.java)).

### Reportes
[`ReporteController`](src/main/java/com/aluracursos/buensaborbp/controller/ReporteController.java) (solo ADMIN): ranking de productos, ingresos por período, pedidos por cliente y niveles de stock. El frontend arma los gráficos y el Excel con estos datos.

---

## 4. Endpoints principales

| Recurso | Endpoints | Quién |
|---|---|---|
| Autenticación | `POST /login`, `/login/google`, `/login/firebase`, `POST /clientes/registro`, `GET /sesion` | público / logueado |
| Catálogo | `GET /articulo-manufacturado`, `/promociones`, `/insumos/vendibles`, `/categoria/all` | público |
| Local | `GET /local`, `PUT /local/abierto-manual` | público / ADMIN |
| Carrito | `GET /carrito`, `POST /carrito/items`, `PUT`/`DELETE /carrito/items/{idArticulo}` | CLIENTE |
| Pedidos | `POST /pedidos`, `GET /pedidos/mios`, `POST /pedidos/estimacion` | CLIENTE |
| Pagos | `POST /pedidos/{id}/pago/preferencia`, `/pago/verificar`, `/pago/cripto`, `POST /webhooks/mercadopago` | CLIENTE / CAJERO / Mercado Pago |
| Órdenes (gestión) | `GET /pedidos/gestion`, `GET /pedidos/{id}/gestion`, `PUT /pedidos/{id}/estado`, `PATCH /pedidos/{id}/rechazar` | ADMIN, CAJERO |
| Cocina | `GET /pedidos/cocina/tabla` | ADMIN, COCINERO |
| Delivery | `GET /pedidos/disponibles-envio`, `PATCH /pedidos/{id}/tomar`, `/entregar` | REPARTIDOR |
| Administración | `/insumos`, `/articulo-manufacturado/admin`, `/articulo-manufacturado/semielaborados/admin`, `/promociones/admin`, `/categoria/admin`, `/empleados`, `/clientes`, `/facturas`, `/reportes/*` | ADMIN (algunos también COCINERO) |
| Perfil | `GET`/`PUT /perfil`, `/perfil/email`, `/perfil/contrasena`, `/clientes/me/domicilios` | logueado |

Las listas del administrador aceptan `?busqueda=&page=&size=&sort=campo,asc|desc` y devuelven `{contenido, pagina, tamanio, totalElementos, totalPaginas}`.

---

## 5. Decisiones tomadas respecto del enunciado

- Frontend en **React + TypeScript** en lugar de Angular.
- Mercado Pago se permite también para delivery.
- Mercado Pago no redirige solo a `localhost` al terminar el pago: la pantalla de retorno consulta el estado real del pago.
- El administrador puede **abrir el local a mano** fuera de horario (para la demostración).
- El pago con criptomonedas funciona en modo simulado (los sandbox de las pasarelas no estaban disponibles).
- Sin inicio de sesión con Facebook (solo email y Google).

---

## Integrantes
- Cerutti Paolo
- Perrotta Bianca
