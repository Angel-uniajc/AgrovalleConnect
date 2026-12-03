# AgroValle Connect · Product Backlog en BDD (Given-When-Then) con prioridad MoSCoW

Esta es una versión de lectura del [`BACKLOG.md`](../../BACKLOG.md): las mismas 17 historias, cada una con su prioridad MoSCoW, su estimación en Story Points (Fibonacci) y sus escenarios en formato Gherkin. Si hay diferencia, manda `BACKLOG.md`. Los requisitos formales están en la [SyRS ISO/IEC/IEEE 29148](ieee-29148-syrs-agrovalle.md) y la relación con las pruebas en la [matriz de trazabilidad](../trazabilidad-bdd.md).

## Resumen por prioridad

| MoSCoW | Historias | SP |
|---|---|---|
| **M** · Must Have | HU-01, HU-02, HU-04, HU-07, HU-08, HU-12, HU-14, HU-16, HU-17 | 42 |
| **S** · Should Have | HU-03, HU-05, HU-06, HU-11, HU-13, HU-15 | 24 |
| **C** · Could Have | HU-09, HU-10 | 6 |
| **W** · Won't Have (esta entrega) | Carrito persistente: HU-12 lo deja como mejora futura y usa la lista `items` | — |
| **Total** | 17 historias | 72 |

Historias entregadas en los sprints 1 a 4: HU-01, HU-16, HU-14, HU-02, HU-17, HU-04, HU-05, HU-12 y HU-08 (detalle en el [README](../../README.md#sprints-y-backlog)).

---

## HU-01 · Registro de agricultores — M · 5 SP

*Como agricultor, quiero registrarme en la plataforma para ofrecer mis productos.*

```gherkin
Escenario: Registro válido
  Dado que el usuario ingresa a /api/v1/auth/register
  Cuando envía un JSON con nombre, ubicacion_valle y cedula válida
  Entonces responde 201 Created y el registro persiste en PostgreSQL

Escenario: Datos faltantes o cédula inválida
  Dado datos de registro faltantes o una cedula inválida
  Cuando se envía POST /api/v1/auth/register
  Entonces responde 400 Bad Request indicando los campos con error
```

## HU-02 · Publicación de cosechas — M · 5 SP

*Como agricultor, quiero publicar mis cosechas para que sean visibles.*

```gherkin
Escenario: Publicación válida
  Dado un agricultor autenticado con token JWT
  Cuando publica un producto con tipo, cantidad y fecha_cosecha válida
  Entonces valida que la fecha no sea anterior a hoy, responde 201 Created y retorna un ID único

Escenario: Fecha inválida
  Dado un agricultor autenticado
  Cuando envía una fecha_cosecha anterior a hoy
  Entonces responde 400 Bad Request

Escenario: Sin token
  Dado un usuario no autenticado o con token expirado
  Cuando intenta enviar POST /api/v1/productos
  Entonces responde 401 Unauthorized
```

## HU-03 · Visualización de precios regionales — S · 5 SP

*Como usuario, quiero ver los precios promedio del Valle para negociar mejor.*

```gherkin
Escenario: Promedio con datos
  Dado que existen 50 transacciones de "Café" en las últimas 24 horas
  Cuando solicito el precio promedio de "Café"
  Entonces calcula la media aritmética y despliega el valor exacto en COP

Escenario: Sin datos suficientes
  Dado que no existen transacciones recientes de un producto
  Cuando se solicita el promedio
  Entonces responde 200 OK indicando información insuficiente para promediar
```

## HU-04 · Filtro de categorías y municipios — M · 3 SP

*Como comprador, quiero filtrar las cosechas por municipio (Dagua, Palmira, Buga) y categoría para localizar recursos rápidamente.*

```gherkin
Escenario: Ambos filtros
  Dado un comprador autenticado y productos ACTIVO con stock mayor que cero en Dagua/Frutas y otras combinaciones
  Cuando realiza GET /api/v1/productos?municipio=Dagua&categoria=Frutas
  Entonces responde 200 OK con las ofertas que cumplen ambos filtros, ordenadas por id ascendente

Escenario: Sin coincidencias
  Dado un usuario autenticado y ninguna oferta que coincida
  Cuando consulta el catálogo
  Entonces responde 200 OK con []

Escenario: Filtros opcionales
  Dado un usuario autenticado
  Cuando omite ambos filtros o informa solo municipio o solo categoría
  Entonces devuelve todas las ofertas disponibles o solo las que cumplen el filtro informado

Escenario: Normalización
  Dado un usuario autenticado
  Cuando consulta con mayúsculas mezcladas o espacios alrededor
  Entonces usa coincidencia exacta normalizada y los nombres desconocidos responden 200 con []

Escenario: Sin token
  Dado una petición sin token válido o con token expirado
  Cuando consulta el catálogo
  Entonces responde 401 Unauthorized
```

Escenarios completos CAT-01 a CAT-15 en el [contrato de HU-04](../contrato-catalogo-hu04.md).

## HU-05 · Contacto directo / intención de compra — S · 3 SP

*Como comprador, quiero enviar una solicitud de contacto directo al agricultor para acordar condiciones de compra y logística.*

```gherkin
Escenario: Mensaje válido
  Dado un comprador autenticado y una oferta activa con id_producto
  Cuando envía POST /api/v1/contacto/mensaje con id_producto y mensaje
  Entonces persiste la interacción en PostgreSQL y responde 200 OK

Escenario: Producto inexistente
  Dado un comprador autenticado
  Cuando envía un mensaje con un id_producto inexistente
  Entonces responde 404 Not Found

Escenario: Oferta no disponible
  Dado un comprador autenticado y un producto INACTIVO, AGOTADO o con stock 0
  Cuando envía un mensaje de contacto
  Entonces responde 400 Bad Request y no se guarda nada

Escenario: Datos inválidos
  Dado un comprador autenticado
  Cuando envía un mensaje vacío o de más de 2000 caracteres, o un id_producto nulo, cero, negativo o no numérico
  Entonces responde 400 Bad Request y no se guarda nada

Escenario: Sin token
  Dado una petición sin token válido
  Cuando envía un mensaje de contacto
  Entonces responde 401 Unauthorized

Escenario: Rol no permitido
  Dado un usuario autenticado con rol AGRICULTOR
  Cuando envía un mensaje de contacto
  Entonces responde 403 Forbidden
```

## HU-06 · Asignar ruta de envío — S · 5 SP

*Como productor agrícola, quiero programar la ruta de envío de mis lotes alistados para asegurar la trazabilidad y evitar pérdidas postcosecha.*

```gherkin
Escenario: Ruta asignada
  Dado un lote en estado "Alistado" y una orden confirmada por el comprador
  Cuando selecciona fecha y hora de salida y confirma la ruta en el módulo de logística
  Entonces actualiza el estado a "En camino", genera un código de seguimiento y notifica al comprador

Escenario: Lote no alistado
  Dado un lote en estado "Pendiente"
  Cuando intenta asignar la ruta de envío
  Entonces responde 400 Bad Request exigiendo el estado "Alistado"
```

## HU-07 · Pago exitoso con producto disponible — M · 8 SP

*Como comprador, quiero realizar el pago de mi pedido mediante un método seguro para confirmar mi compra y notificar al agricultor.*

```gherkin
Escenario: Pago aprobado
  Dado un usuario autenticado en la plataforma
  Cuando selecciona el producto y la pasarela de pagos para confirmar la compra
  Entonces registra la orden con estado "Pago aprobado", descuenta inventario, notifica al agricultor y muestra el comprobante

Escenario: Pago rechazado
  Dado un usuario intentando pagar
  Cuando la pasarela rechaza la transacción por fondos insuficientes o datos erróneos
  Entonces no descuenta inventario ni crea la orden, y notifica el fallo
```

## HU-08 · Cantidad solicitada superior al inventario — M · 3 SP

*Como comprador, quiero que la plataforma valide el stock al crear el pedido para evitar compras sin disponibilidad.*

```gherkin
Escenario: Stock insuficiente
  Dado un comprador autenticado que pide 16 unidades de un producto con 10 disponibles
  Cuando crea el pedido
  Entonces responde 400 Bad Request con error, id_producto, cantidad_solicitada y stock_disponible
  Y no crea el pedido ni descuenta stock

Escenario: Producto agotado
  Dado un producto en estado AGOTADO o con stock 0
  Cuando el comprador lo incluye en el pedido
  Entonces responde 400 Bad Request con {"error":"Producto agotado","id_producto":...}

Escenario: Varias líneas con una inválida
  Dado un pedido con varias líneas y una de ellas sin stock suficiente
  Cuando el comprador crea el pedido
  Entonces no se reserva ninguna línea y se reporta el primer rechazo en el orden de items
```

Escenarios completos STK-01 a STK-11 en el [contrato de HU-08](../contrato-stock-hu08.md).

## HU-09 · Calificar producto — C · 3 SP

*Como comprador, quiero calificar y dejar una reseña al agricultor después de recibir el producto para informar sobre la calidad.*

```gherkin
Escenario: Calificación guardada
  Dado un comprador con un pedido completado y recibido
  Cuando selecciona el pedido, asigna de 1 a 5 estrellas y escribe un comentario
  Entonces guarda la valoración y actualiza el promedio visible en el perfil del agricultor

Escenario: Pedido no entregado
  Dado un comprador con un pedido en estado "En camino"
  Cuando intenta calificar el producto
  Entonces responde 400 Bad Request indicando que solo puede calificar pedidos entregados
```

## HU-10 · Calificar transporte — C · 3 SP

*Como comprador, quiero calificar el servicio de transporte para evaluar el cumplimiento de tiempos y la conservación de la cosecha.*

```gherkin
Escenario: Calificación guardada
  Dado un pedido entregado al comprador y marcado como completado
  Cuando evalúa el transporte con 1 a 5 estrellas y un comentario
  Entonces guarda la valoración y actualiza el promedio del servicio logístico

Escenario: Reseña duplicada
  Dado un pedido calificado previamente
  Cuando envía una segunda calificación
  Entonces responde 400 Bad Request
```

## HU-11 · Descargar recibo de compra — S · 5 SP

*Como comerciante o restaurante, quiero descargar el recibo de una compra para llevar registro contable.*

```gherkin
Escenario: Recibo generado
  Dado un comerciante con una compra registrada en el sistema
  Cuando selecciona "Descargar recibo" en el historial de pedidos
  Entonces genera y descarga un recibo en PDF con el desglose completo de la transacción

Escenario: Recibo ajeno o inexistente
  Dado un usuario que intenta descargar el recibo de una compra ajena o inexistente
  Cuando solicita la descarga
  Entonces responde 403 Forbidden o 404 Not Found
```

## HU-12 · Realizar pedido — M · 5 SP

*Como comprador, quiero realizar pedidos de los productos disponibles para adquirirlos directamente del productor.*

```gherkin
Escenario: Pedido creado
  Dado un comprador autenticado y productos disponibles
  Cuando envía POST /api/v1/pedidos con items (id_producto, cantidad)
  Entonces crea el pedido en estado PENDIENTE_PAGO, guarda los detalles y descuenta el stock en la misma transacción
  Y responde 201 Created con subtotal, costo_flete y total

Escenario: Flete por municipio
  Dado un pedido con productos de fincas en Palmira y en Buga
  Cuando se calcula el pedido
  Entonces costo_flete suma una tarifa por municipio: 10000 + 15000

Escenario: Sin token
  Dado una petición sin token válido
  Cuando intenta crear un pedido
  Entonces responde 401 Unauthorized

Escenario: Rol no permitido
  Dado un agricultor autenticado o un comprador sin perfil
  Cuando intenta crear un pedido
  Entonces responde 403 Forbidden

Escenario: Pedido inválido
  Dado un comprador autenticado
  Cuando envía una lista vacía, un producto no disponible o un id_producto inexistente
  Entonces responde 400 Bad Request, o 404 Not Found si el producto no existe, y no crea el pedido
```

Tarifas del Sprint 4: Dagua $12.000, Palmira $10.000 y Buga $15.000. Escenarios completos PED-01 a PED-12 en el [contrato de HU-12](../contrato-pedido-hu12.md).

## HU-13 · Consultar ruta de envío — S · 3 SP

*Como usuario, quiero consultar la ruta de mi pedido para ver las actualizaciones en tiempo real y coordinar la recepción.*

```gherkin
Escenario: Consulta válida
  Dado un comprador con una orden confirmada en estado "En camino" y un código de seguimiento
  Cuando consulta el código en el módulo de logística
  Entonces muestra el estado actual, origen, destino, ETA y última actualización

Escenario: Código inválido
  Dado un código de seguimiento inexistente
  Cuando realiza la consulta
  Entonces responde 404 Not Found
```

## HU-14 · Registro de fincas por municipio — M · 5 SP

*Como agricultor, quiero registrar los datos de mi finca asociándola a un municipio del Valle (Dagua, Palmira, Buga) para publicar cosechas geolocalizadas.*

```gherkin
Escenario: Finca registrada
  Dado un agricultor autenticado con token JWT válido
  Cuando envía POST /api/v1/fincas con los datos de la finca
  Entonces valida el municipio del Valle del Cauca, responde 201 Created y persiste en PostgreSQL

Escenario: Municipio no permitido
  Dado un agricultor autenticado
  Cuando envía un municipio ajeno al Valle del Cauca
  Entonces responde 400 Bad Request
```

## HU-15 · Confirmación de alistamiento de lote — S · 3 SP

*Como productor agrícola, quiero marcar un lote como "Alistado" para notificar que la mercancía está lista para la asignación del transporte.*

```gherkin
Escenario: Lote alistado
  Dado un productor con una orden de compra confirmada y pagada
  Cuando envía PATCH /api/v1/pedidos/{id}/alistamiento
  Entonces actualiza el estado a "Alistado" en PostgreSQL y habilita el módulo de logística

Escenario: Orden sin pagar
  Dado un pedido en estado "Pendiente de pago"
  Cuando intenta marcar el alistamiento
  Entonces responde 400 Bad Request
```

## HU-16 · Inicio de sesión — M · 3 SP

*Como usuario, quiero iniciar sesión en la plataforma para acceder a mis funcionalidades según mi rol.*

```gherkin
Escenario: Credenciales válidas
  Dado un usuario registrado con credenciales válidas
  Cuando envía POST /api/v1/auth/login con email y password
  Entonces responde 200 OK con el token JWT

Escenario: Credenciales incorrectas
  Dado un email registrado con contraseña incorrecta, o un email que no existe
  Cuando envía POST /api/v1/auth/login
  Entonces responde 401 Unauthorized con un mensaje genérico

Escenario: Campos faltantes
  Dado un request sin email o sin password
  Cuando se envía POST /api/v1/auth/login
  Entonces responde 400 Bad Request
```

## HU-17 · Registro de comprador — M · 5 SP

*Como comprador, quiero registrarme en la plataforma para adquirir productos agrícolas de la región.*

```gherkin
Escenario: Registro válido
  Dado un comprador no registrado
  Cuando envía POST /api/v1/auth/register con nombre, correo, password, documento, rol=COMPRADOR y tipo_comprador válido
  Entonces responde 201 Created sin password ni hash y el registro persiste en PostgreSQL

Escenario: Correo duplicado
  Dado que el correo enviado ya existe
  Cuando envía el registro con rol=COMPRADOR
  Entonces responde 409 Conflict

Escenario: Documento duplicado
  Dado que el documento ya pertenece a otro comprador
  Cuando envía el registro con rol=COMPRADOR
  Entonces responde 409 Conflict

Escenario: Tipo de comprador no permitido
  Dado un JSON con tipo_comprador distinto de individual, comerciante o restaurante
  Cuando se envía la solicitud de registro
  Entonces responde 400 Bad Request

Escenario: Datos inválidos
  Dado un JSON con campos faltantes, un documento fuera de 6 a 10 dígitos o un rol distinto de AGRICULTOR/COMPRADOR
  Cuando se envía la solicitud de registro
  Entonces responde 400 Bad Request y no se guarda nada

Escenario: Compatibilidad con HU-01
  Dado un agricultor no registrado
  Cuando envía el JSON de HU-01 sin el campo rol
  Entonces se registra como AGRICULTOR y responde 201 Created
```
