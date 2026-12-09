# Documentación de API — HotelSol

**Versión:** 1.0 · **Fecha:** 29/11/2026 · **Autora:** Marcela Sepúlveda Huircán

| Dato | Valor |
|---|---|
| **URL de la API** | `http://localhost:8080/api/v1` (local) · `http://<IP pública de crud-spring-react>/api/v1` (AWS) |
| **URL Swagger** | `http://localhost:8080/swagger-ui.html` |
| **Especificación OpenAPI (JSON)** | `http://localhost:8080/v3/api-docs` |
| **Formato** | JSON (`Content-Type: application/json`) |
| **Autenticación** | JWT. Se envía el header `Authorization: Bearer <accessToken>` |
| **Versionado** | En la ruta: `/api/v1/...` |

> **API pública:** no requiere token. **API privada:** requiere token y el rol indicado.
> Respuestas comunes en las rutas privadas: **401** (sin token, o token inválido o vencido) y **403** (el rol no tiene permiso).

---

## 0. API Gateway (alias)

El frontend consume la API **a través del API Gateway** (Spring Cloud Gateway, puerto 8090). El gateway traduce cada alias a la ruta real. Las rutas `/api/v1/...` de este documento son las **internas** del backend.

| Alias público | Ruta interna |
|---|---|
| `/hotelsol/cuentas/**` | `/api/v1/auth/**` |
| `/hotelsol/catalogo/**` | `/api/v1/habitaciones/**` |
| `/hotelsol/tipos/**` | `/api/v1/categorias/**` |
| `/hotelsol/extras/**` | `/api/v1/servicios/**` |
| `/hotelsol/ventas/**` | `/api/v1/reservas/**` |
| `/hotelsol/informes/**` | `/api/v1/reportes/**` |
| `/hotelsol/personas/**` | `/api/v1/usuarios/**` |

Ejemplo: el frontend llama a `GET http://<servidor>:8090/hotelsol/catalogo/disponibles?checkIn=...` y el gateway lo reenvía a `GET http://<backend>:8080/api/v1/habitaciones/disponibles?checkIn=...`.

## 1. Autenticación — `/api/v1/auth`

| Método HTTP | Ruta del Endpoint | Descripción | Datos de entrada | Respuestas | API pública/privada | Requiere autenticación | Roles permitidos | Observaciones |
|---|---|---|---|---|---|---|---|---|
| POST | `/api/v1/auth/registro` | Registra un cliente nuevo | `{"nombre":"Ana Rojas","correo":"ana@correo.cl","clave":"clave123"}` | 201: Creado · 400: Datos inválidos · 409: Correo ya registrado | Pública | No | N/A | Siempre crea el rol CLIENTE y devuelve los tokens |
| POST | `/api/v1/auth/login` | Inicia sesión | `{"correo":"admin@hotelsol.cl","clave":"admin123"}` | 200: Éxito · 400: Datos inválidos · 401: Credenciales incorrectas | Pública | No | N/A | Devuelve `accessToken` (1 h), `refreshToken` (7 días) y datos del usuario |
| POST | `/api/v1/auth/refresh` | Renueva el access token | `{"refreshToken":"eyJhbGciOi..."}` | 200: Éxito · 401: Refresh token inválido o vencido | Pública | No (usa el refresh token) | N/A | Un access token no sirve aquí |
| GET | `/api/v1/auth/perfil` | Datos del usuario autenticado | N/A | 200: Éxito · 401: Sin sesión | Privada | Sí | Todos | — |

**Ejemplo de respuesta de login:**
```json
{
  "accessToken": "eyJhbGciOiJIUzI1NiJ9...",
  "refreshToken": "eyJhbGciOiJIUzI1NiJ9...",
  "tipo": "Bearer",
  "expiraEnSegundos": 3600,
  "usuario": { "id": 1, "nombre": "Administrador", "correo": "admin@hotelsol.cl", "rol": "ADMIN", "activo": true }
}
```

---

## 2. Habitaciones (productos) — `/api/v1/habitaciones`

| Método HTTP | Ruta del Endpoint | Descripción | Datos de entrada | Respuestas | API pública/privada | Requiere autenticación | Roles permitidos | Observaciones |
|---|---|---|---|---|---|---|---|---|
| GET | `/api/v1/habitaciones` | Lista todas las habitaciones | Opcional: `?categoriaId=2` | 200: Éxito | Pública | No | N/A | Incluye la categoría y el `precioFinal` (con 20% de descuento si está en oferta) |
| GET | `/api/v1/habitaciones/{id}` | Detalle de una habitación | N/A | 200: Éxito · 404: No encontrada | Pública | No | N/A | — |
| GET | `/api/v1/habitaciones/disponibles` | Habitaciones libres en un rango de fechas | `?checkIn=2026-12-10&checkOut=2026-12-12` | 200: Éxito · 400: Fechas inválidas | Pública | No | N/A | Excluye las habitaciones en mantención y las que tienen reservas que se cruzan |
| POST | `/api/v1/habitaciones` | Crea una habitación | `{"codigo":"HB007","descripcion":"Vista al parque","capacidad":2,"precio":80000,"estado":"Disponible","oferta":false,"categoriaId":2}` | 201: Creado · 400: Datos inválidos · 409: Código repetido | Privada | Sí | ADMIN | El código debe tener el formato HB000 |
| PUT | `/api/v1/habitaciones/{id}` | Actualiza una habitación | Mismo cuerpo que POST | 200: Éxito · 400 · 404 · 409 | Privada | Sí | ADMIN | Para sacarla de la venta: `"estado":"Mantención"` |
| DELETE | `/api/v1/habitaciones/{id}` | Elimina una habitación | N/A | 204: Eliminada · 404 · 409: Tiene reservas | Privada | Sí | ADMIN | No se borra si tiene reservas (se protege el historial) |

**Ejemplo de respuesta (`GET /habitaciones/2`):**
```json
{
  "id": 2, "codigo": "HB002", "descripcion": "Habitación con cama de 2 plazas.",
  "capacidad": 2, "precio": 65000, "estado": "Disponible", "oferta": true, "precioFinal": 52000,
  "categoria": { "id": 2, "nombre": "Doble", "descripcion": "Cama de 2 plazas" }
}
```

---

## 3. Categorías — `/api/v1/categorias`

| Método HTTP | Ruta del Endpoint | Descripción | Datos de entrada | Respuestas | API pública/privada | Requiere autenticación | Roles permitidos | Observaciones |
|---|---|---|---|---|---|---|---|---|
| GET | `/api/v1/categorias` | Lista las categorías (tipos de habitación) | N/A | 200: Éxito | Pública | No | N/A | Single, Doble, Doble Twin, Superior, Suite, Familiar |
| GET | `/api/v1/categorias/{id}` | Detalle de una categoría | N/A | 200 · 404 | Pública | No | N/A | — |
| POST | `/api/v1/categorias` | Crea una categoría | `{"nombre":"Ejecutiva","descripcion":"Con escritorio"}` | 201 · 400 · 409: Nombre repetido | Privada | Sí | ADMIN | — |
| PUT | `/api/v1/categorias/{id}` | Actualiza una categoría | Mismo cuerpo que POST | 200 · 400 · 404 · 409 | Privada | Sí | ADMIN | — |
| DELETE | `/api/v1/categorias/{id}` | Elimina una categoría | N/A | 204 · 404 · 409: Tiene habitaciones | Privada | Sí | ADMIN | — |

---

## 4. Servicios adicionales — `/api/v1/servicios`

| Método HTTP | Ruta del Endpoint | Descripción | Datos de entrada | Respuestas | API pública/privada | Requiere autenticación | Roles permitidos | Observaciones |
|---|---|---|---|---|---|---|---|---|
| GET | `/api/v1/servicios` | Lista los servicios | N/A | 200: Éxito | Pública | No | N/A | Desayuno, almuerzo, cena, estacionamiento, lavandería |
| GET | `/api/v1/servicios/{id}` | Detalle de un servicio | N/A | 200 · 404 | Pública | No | N/A | — |
| POST | `/api/v1/servicios` | Crea un servicio | `{"codigo":"SV008","nombre":"Spa","precio":25000}` | 201 · 400 · 409: Código repetido | Privada | Sí | ADMIN | — |
| PUT | `/api/v1/servicios/{id}` | Actualiza un servicio | Mismo cuerpo que POST | 200 · 400 · 404 · 409 | Privada | Sí | ADMIN | — |
| DELETE | `/api/v1/servicios/{id}` | Elimina un servicio | N/A | 204 · 404 | Privada | Sí | ADMIN | — |

---

## 5. Reservas (boletas u órdenes) — `/api/v1/reservas`

| Método HTTP | Ruta del Endpoint | Descripción | Datos de entrada | Respuestas | API pública/privada | Requiere autenticación | Roles permitidos | Observaciones |
|---|---|---|---|---|---|---|---|---|
| GET | `/api/v1/reservas` | Lista todas las reservas | N/A | 200: Éxito | Privada | Sí | ADMIN, VENDEDOR | Ordenadas de la más nueva a la más antigua |
| GET | `/api/v1/reservas/{id}` | Detalle de una reserva (boleta + detalle) | N/A | 200 · 404 | Privada | Sí | ADMIN, VENDEDOR | Incluye las líneas de detalle |
| GET | `/api/v1/reservas/mis-reservas` | Reservas del usuario autenticado | N/A | 200: Éxito | Privada | Sí | Todos | El usuario se obtiene del token |
| POST | `/api/v1/reservas` | Crea una reserva | `{"habitacionId":2,"huesped":"Juan Pérez","checkIn":"2026-12-10","checkOut":"2026-12-12","servicios":[{"servicioId":3,"cantidad":1}]}` | 201: Creada · 400: Fechas inválidas · 409: Habitación ocupada o en mantención | Privada | Sí | CLIENTE, ADMIN | **Sin sobreventa.** El total lo calcula el servidor |
| PUT | `/api/v1/reservas/{id}/estado` | Cambia el estado | `{"estado":"CHECK_IN"}` | 200 · 400: Reserva cerrada · 404 | Privada | Sí | ADMIN | Estados: RESERVADO, CHECK_IN, HOSPEDADO, CHECK_OUT, CANCELADO |
| PUT | `/api/v1/reservas/{id}/cancelar` | Cancela una reserva y registra la **devolución** | `{"motivo":"Cambio de planes"}` (opcional) | 200 · 403: Reserva de otro usuario · 404 · 409: No está en RESERVADO o el check-in ya pasó | Privada | Sí | CLIENTE (las suyas), ADMIN | Devuelve el 100% con 2 o más días de anticipación al check-in; si no, el 50% |
| DELETE | `/api/v1/reservas/{id}` | Elimina una reserva | N/A | 204 · 404 | Privada | Sí | ADMIN | — |

### Reportes

| Método | Endpoint | Descripción | Cuerpo | Respuestas | Acceso | Token | Rol | Observaciones |
|---|---|---|---|---|---|---|---|---|
| GET | `/api/v1/reportes/ventas` | Reporte de ventas del hotel | N/A | 200 · 401 · 403 | Privada | Sí | ADMIN | Total vendido, devoluciones, ingreso neto, ticket promedio, ventas por mes, por habitación y servicios más vendidos |

**Ejemplo de respuesta (`POST /reservas`, código 201):**
```json
{
  "id": 6, "codigo": "RS006", "huesped": "Juan Pérez", "correoUsuario": "juan@correo.cl",
  "habitacionId": 2, "habitacionCodigo": "HB002", "categoria": "Doble",
  "checkIn": "2026-12-10", "checkOut": "2026-12-12", "noches": 2, "total": 112000,
  "estado": "RESERVADO", "fechaCreacion": "2026-11-29T10:15:00",
  "detalles": [
    { "descripcion": "Habitación HB002 - Doble (oferta -20%)", "cantidad": 2, "precioUnitario": 52000, "subtotal": 104000 },
    { "descripcion": "Estacionamiento", "cantidad": 1, "precioUnitario": 8000, "subtotal": 8000 }
  ]
}
```

**Ejemplo de error (409):**
```json
{ "fecha": "2026-11-29T10:16:02", "status": 409, "error": "Conflict",
  "mensaje": "La habitación HB002 ya está reservada en esas fechas", "campos": null }
```

---

## 6. Usuarios — `/api/v1/usuarios`

| Método HTTP | Ruta del Endpoint | Descripción | Datos de entrada | Respuestas | API pública/privada | Requiere autenticación | Roles permitidos | Observaciones |
|---|---|---|---|---|---|---|---|---|
| GET | `/api/v1/usuarios` | Lista los usuarios | N/A | 200: Éxito | Privada | Sí | ADMIN | Nunca incluye la contraseña |
| GET | `/api/v1/usuarios/{id}` | Detalle de un usuario | N/A | 200 · 404 | Privada | Sí | ADMIN | — |
| POST | `/api/v1/usuarios` | Crea un usuario con cualquier rol | `{"nombre":"Recepción 2","correo":"recepcion@hotelsol.cl","clave":"clave123","rol":"VENDEDOR"}` | 201 · 400 · 409: Correo repetido | Privada | Sí | ADMIN | La clave se guarda con BCrypt |
| PUT | `/api/v1/usuarios/{id}` | Actualiza nombre, correo, rol, estado o clave | Mismo cuerpo que POST (la clave es opcional) | 200 · 400 · 404 · 409 | Privada | Sí | ADMIN | — |
| DELETE | `/api/v1/usuarios/{id}` | Desactiva un usuario | N/A | 204 · 400: Es el usuario actual · 404 | Privada | Sí | ADMIN | Se desactiva en vez de borrar, para conservar sus reservas |

---

## 7. Códigos de respuesta

| Código | Significado en HotelSol |
|---|---|
| 200 OK | Consulta o actualización exitosa |
| 201 Created | Registro creado (habitación, reserva, usuario…) |
| 204 No Content | Eliminado correctamente |
| 400 Bad Request | Datos inválidos. El campo `campos` indica qué dato falló |
| 401 Unauthorized | Sin token, token inválido o vencido, o credenciales incorrectas |
| 403 Forbidden | El rol no tiene permiso para esa acción |
| 404 Not Found | El registro no existe |
| 409 Conflict | Regla de negocio: habitación ocupada, código o correo repetido, habitación con reservas |

## 8. Usuarios de prueba

| Rol | Correo | Contraseña |
|---|---|---|
| ADMIN | admin@hotelsol.cl | admin123 |
| VENDEDOR | vendedor@hotelsol.cl | vendedor123 |
| CLIENTE | juan@correo.cl | juan123 |
