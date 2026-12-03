# AgroValle Connect · Especificación de requisitos del sistema (SyRS) — ISO/IEC/IEEE 29148:2018

Este documento amplía a todo el sistema la especificación de HU-01 que está en [`docs/ieee29148-req01.md`](../ieee29148-req01.md). Ese archivo se conserva sin cambios como antecedente. Las historias de usuario de origen están en [`BACKLOG.md`](../../BACKLOG.md) y su versión en Given-When-Then está en [`product-backlog-bdd.md`](product-backlog-bdd.md).

## 1. Introducción

### 1.1 Propósito

Definir, con requisitos identificados, prescriptivos y verificables, lo que el sistema AgroValle Connect deberá hacer en la versión que se presenta en la sustentación. El documento sirve al equipo de desarrollo, al docente evaluador y a quien mantenga el sistema después.

### 1.2 Alcance

AgroValle Connect es una API REST que conecta agricultores del Valle del Cauca (Dagua, Palmira y Buga) con compradores individuales, comerciantes y restaurantes. Cubre registro e inicio de sesión, registro de fincas, publicación de cosechas, catálogo con filtros, contacto directo y pedidos con cálculo de flete y validación de stock.

Quedan fuera de esta versión el pago (HU-07), la logística de envío (HU-06, HU-13, HU-15), las calificaciones (HU-09, HU-10), los recibos (HU-11) y los precios regionales (HU-03).

### 1.3 Definiciones

| Término | Significado |
|---|---|
| Agricultor | Usuario con rol `AGRICULTOR` que registra fincas y publica cosechas. |
| Comprador | Usuario con rol `COMPRADOR` (tipo individual, comerciante o restaurante) que consulta, contacta y pide. |
| Oferta disponible | Producto en estado `ACTIVO` y con stock mayor que cero. |
| JWT | Token firmado (HS256) que se envía en la cabecera `Authorization: Bearer <token>`. |
| Flete | Costo fijo de transporte por municipio de la finca. |

### 1.4 Referencias

- ISO/IEC/IEEE 29148:2018, *Systems and software engineering — Life cycle processes — Requirements engineering*.
- ISO/IEC 25010:2023, modelo de calidad del producto.
- Contratos de la API: [registro de comprador HU-17](../contrato-registro-hu17.md), [catálogo HU-04](../contrato-catalogo-hu04.md), [contacto HU-05](../contrato-contacto-hu05.md), [pedido HU-12](../contrato-pedido-hu12.md), [stock HU-08](../contrato-stock-hu08.md).
- [Matriz de trazabilidad BDD → JUnit](../trazabilidad-bdd.md).

## 2. Visión general del sistema

### 2.1 Contexto

El sistema expone una API HTTP/JSON construida con Java 25 y Spring Boot 4.1.1, con PostgreSQL como base de datos de producción. Las migraciones del esquema las aplica Flyway (`V1__schema_inicial.sql`). Los catálogos de municipios (Dagua, Palmira, Buga) y categorías (Frutas, Hortalizas, Granos, Tubérculos) se cargan al arrancar.

### 2.2 Usuarios

| Usuario | Necesidad principal |
|---|---|
| Agricultor | Vender su cosecha sin intermediarios. |
| Comprador | Encontrar producto local por municipio y categoría y pedirlo con el flete calculado. |
| Equipo de desarrollo y operación | Verificar el estado del servicio y mantener la trazabilidad entre requisitos y pruebas. |

### 2.3 Restricciones

- Lenguaje Java 25 y Spring Boot 4.1.1, declarados en [`pom.xml`](../../pom.xml).
- PostgreSQL en producción; H2 en memoria solo para pruebas.
- Cobertura mínima del 60 % en instrucciones y ramas, verificada con JaCoCo; estilo verificado con Checkstyle.
- Flete fijo por municipio en esta versión: Dagua $12.000, Palmira $10.000, Buga $15.000.

## 3. Requisitos funcionales

Cada requisito usa la forma «el sistema deberá». La columna *Origen* enlaza con la historia de usuario y la columna *Verificación* con la evidencia (prueba automatizada o inspección).

### 3.1 Cuentas y sesión (HU-01, HU-16, HU-17)

| ID | Requisito | Origen | Verificación |
|---|---|---|---|
| SYS-AUT-01 | Ante un registro válido en `POST /api/v1/auth/register`, el sistema deberá crear la cuenta y responder `201 Created`. El campo `rol` decide si es agricultor o comprador; sin `rol` se registra como agricultor. | HU-01, HU-17 | `AuthControllerIntegrationTest`, `CompradorRegisterServiceIntegrationTest` |
| SYS-AUT-02 | Ante un correo, cédula o documento ya registrados, el sistema deberá responder `409 Conflict` sin crear nada. | HU-01, HU-17 | `AuthControllerIntegrationTest#rechazaCorreoDuplicado`, `#rechazaCedulaDuplicada` |
| SYS-AUT-03 | Ante campos faltantes, documento fuera de 6 a 10 dígitos, `tipo_comprador` no permitido o `rol` distinto de AGRICULTOR/COMPRADOR, el sistema deberá responder `400 Bad Request`. | HU-01, HU-17 | `RegistroAgricultorRequestTest`, `RegistroCompradorRequestTest` |
| SYS-AUT-04 | Ante credenciales válidas en `POST /api/v1/auth/login`, el sistema deberá responder `200 OK` con un JWT de tipo `Bearer`. | HU-16 | `AuthLoginIntegrationTest` |
| SYS-AUT-05 | Ante un correo inexistente o una contraseña incorrecta, el sistema deberá responder `401 Unauthorized` con un mensaje genérico. | HU-16 | `AuthLoginIntegrationTest`, `AutenticacionServiceTest` |

### 3.2 Fincas y cosechas (HU-14, HU-02)

| ID | Requisito | Origen | Verificación |
|---|---|---|---|
| SYS-FIN-01 | Ante un agricultor autenticado que envía una finca válida a `POST /api/v1/fincas`, el sistema deberá guardarla asociada a su municipio y responder `201 Created`. | HU-14 | `FincaControllerIntegrationTest` |
| SYS-FIN-02 | Ante un municipio distinto de Dagua, Palmira o Buga, el sistema deberá responder `400 Bad Request`. | HU-14 | `FincaServiceTest` |
| SYS-COS-01 | Ante un agricultor autenticado que publica una cosecha válida en una finca propia con `POST /api/v1/productos`, el sistema deberá responder `201 Created` con el ID del producto. | HU-02 | `ProductoControllerIntegrationTest` |
| SYS-COS-02 | Ante una `fecha_cosecha` anterior a hoy, el sistema deberá responder `400 Bad Request`. | HU-02 | `PublicarCosechaRequestTest` |

### 3.3 Catálogo y contacto (HU-04, HU-05)

| ID | Requisito | Origen | Verificación |
|---|---|---|---|
| SYS-CAT-01 | Ante un usuario autenticado que consulta `GET /api/v1/productos`, el sistema deberá devolver `200 OK` con las ofertas disponibles ordenadas por `id`, aplicando como AND los filtros opcionales `municipio` y `categoria`. | HU-04 | `CatalogoIntegrationTest` (CAT-01 a CAT-15) |
| SYS-CAT-02 | Ante filtros con mayúsculas mezcladas o espacios alrededor, el sistema deberá normalizarlos; ante nombres desconocidos deberá responder `200 OK` con `[]`. | HU-04 | `CatalogoIntegrationTest` |
| SYS-CON-01 | Ante un comprador autenticado que envía `POST /api/v1/contacto/mensaje` sobre una oferta disponible, el sistema deberá guardar el mensaje y responder `200 OK` con `id`, `id_producto` y `fecha_envio`. | HU-05 | `ContactoControllerIntegrationTest` |
| SYS-CON-02 | Ante un producto inexistente, el sistema deberá responder `404 Not Found`; ante una oferta inactiva, agotada o sin stock, `400 Bad Request`. | HU-05 | `ContactoControllerIntegrationTest` |

### 3.4 Pedidos, flete y stock (HU-12, HU-08)

| ID | Requisito | Origen | Verificación |
|---|---|---|---|
| SYS-PED-01 | Ante un comprador autenticado que envía `items` válidos a `POST /api/v1/pedidos`, el sistema deberá crear el pedido en estado `PENDIENTE_PAGO`, descontar el stock en la misma transacción y responder `201 Created`. | HU-12 | `PedidoControllerIntegrationTest`, `PedidoServiceIntegrationTest` |
| SYS-PED-02 | El sistema deberá calcular `total = subtotal + costo_flete`, sumando una tarifa por cada municipio distinto de las fincas del pedido. | HU-12 | `PedidoServiceTest`, `PedidoResponseTest` |
| SYS-STK-01 | Ante una cantidad mayor que el stock disponible, el sistema deberá responder `400 Bad Request` con `error`, `id_producto`, `cantidad_solicitada` y `stock_disponible`, sin crear el pedido ni descontar stock. | HU-08 | `StockPedidoIntegrationTest` (STK-01 a STK-11) |
| SYS-STK-02 | Si cualquier línea del pedido falla, el sistema deberá revertir todas las reservas. Un producto repetido se valida con la suma de sus cantidades. | HU-08 | `StockPedidoIntegrationTest` |

### 3.5 Operación (T04-TEC)

| ID | Requisito | Origen | Verificación |
|---|---|---|---|
| SYS-OPE-01 | El sistema deberá responder `GET /api/v1/estado` sin token con `200 OK` y los campos `estado` (`"UP"`), `servicio` (`"agrovalle-connect"`) y `commit`. `commit` es el SHA del despliegue que Render entrega en `RENDER_GIT_COMMIT` y permite verificar qué versión llegó a producción; cuando la variable no existe, como en local, es una cadena vacía. | T04-TEC #249, T08-TEC | `EstadoControllerIntegrationTest` |

## 4. Requisitos de interfaz

| Método y ruta | Acceso | Respuesta de éxito |
|---|---|---|
| `GET /api/v1/estado` | Público | `200` |
| `POST /api/v1/auth/register` | Público | `201` |
| `POST /api/v1/auth/login` | Público | `200` con `token` y `tipo` |
| `POST /api/v1/fincas` | Rol AGRICULTOR | `201` |
| `POST /api/v1/productos` | Rol AGRICULTOR | `201` con `id` |
| `GET /api/v1/productos` | Cualquier usuario autenticado | `200` con arreglo |
| `POST /api/v1/contacto/mensaje` | Rol COMPRADOR | `200` |
| `POST /api/v1/pedidos` | Rol COMPRADOR | `201` |

Todas las rutas protegidas responden `401` sin token válido y `403` con un rol no permitido. El recorrido completo está en la [colección de Postman de la demo](../postman/agrovalle-demo.postman_collection.json).

### 4.1 ID de categoría en la colección

`POST /api/v1/productos` recibe la categoría por su ID, y la API no tiene un endpoint para listar categorías. `CargadorCategorias` inserta Frutas, Hortalizas, Granos y Tubérculos solo si la tabla `categoria` está vacía, así que Frutas tiene el ID 1 únicamente en una base recién creada. En una base existente, como producción, el ID se consulta con `SELECT id, nombre FROM categoria ORDER BY id;` y se copia en la variable `categoriaId` de la colección. El procedimiento está en la sección [Demo con Postman del README](../../README.md#demo-con-postman). La colección no depende de ese número sin verificarlo: la petición 04 falla con un mensaje explícito si el ID no existe, y la petición 05 falla si la cosecha quedó en una categoría distinta de `categoriaNombre` (Frutas).

## 5. Requisitos no funcionales (ISO/IEC 25010)

| ID | Característica | Requisito | Verificación |
|---|---|---|---|
| RNF-SEG-01 | Seguridad · confidencialidad | El sistema deberá guardar las contraseñas con BCrypt y no devolverlas, ni su hash, en ninguna respuesta. | `AuthControllerIntegrationTest`, inspección de `SecurityConfig` |
| RNF-SEG-02 | Seguridad · autenticidad | El sistema deberá tomar la identidad del usuario del JWT y nunca de un campo del JSON. | Inspección de `authentication.getName()` en `ProductoController`, `PedidoController` y `ContactoController`; `AccesoProtegidoIntegrationTest` para el rechazo sin token |
| RNF-SEG-03 | Seguridad · autenticidad | El JWT deberá expirar a los 60 minutos (`jwt.expiration-ms=3600000`). | `JwtUtilTest#esValido_conTokenExpirado_devuelveFalse`, inspección de `application.properties` |
| RNF-FIA-01 | Fiabilidad · integridad | El sistema deberá crear usuario y perfil, y pedido y reserva de stock, cada uno en una única transacción. | Inspección de `@Transactional` en los servicios |
| RNF-MAN-01 | Mantenibilidad · capacidad de prueba | El código deberá mantener al menos 60 % de cobertura de instrucciones y ramas. | JaCoCo en `./mvnw verify` |
| RNF-MAN-02 | Mantenibilidad · modificabilidad | Una nueva tarifa de flete deberá agregarse como una estrategia nueva (patrón Strategy) sin modificar `PedidoService`. | Inspección de `service/flete/` |
| RNF-USA-01 | Usabilidad · capacidad de aprendizaje | Un integrante nuevo deberá poder recorrer el flujo principal importando la colección de Postman y ajustando solo `baseUrl` y, en una base que no es nueva, `categoriaId` (sección 4.1). | Ejecución de la colección |

El tiempo máximo de respuesta queda por acordar: no hay todavía un umbral ni pruebas de rendimiento.

## 6. Relación con la especificación de HU-01

| `docs/ieee29148-req01.md` | Este documento |
|---|---|
| REQ-01.1, REQ-01.7 | SYS-AUT-01 |
| REQ-01.4, REQ-01.5 | SYS-AUT-02 |
| REQ-01.2, REQ-01.3, REQ-01.6, REQ-01.11, REQ-01.12 | SYS-AUT-03 |
| RNF-01.1, RNF-01.2 | RNF-SEG-01 |
| RNF-01.3 | RNF-FIA-01 |

El detalle campo por campo del registro de agricultor sigue en el documento original.
