# Documento de APIs e Integración — HotelSol

**Versión del documento:** 1.0 · **Fecha de creación:** 29/11/2026
**Autora:** Marcela Sepúlveda Huircán · DSY1104 Desarrollo Fullstack II · Duoc UC

## Descripción general

Este documento describe cómo se integra el **frontend en React** con el **backend en Spring Boot** del sistema de reservas HotelSol. Incluye:
- el modelo de la base de datos,
- los endpoints de la API REST y qué pantalla usa cada uno,
- la autenticación con JWT y la gestión de sesiones,
- las restricciones de acceso por rol,
- las pruebas y el resultado de la comunicación entre ambos sistemas.

Está dirigido a desarrolladores y administradores que necesiten mantener, probar o desplegar el sistema. El detalle de cada endpoint, en formato de tabla, está en **Documentacion_APIs.md**.

## Información general

| Dato | Valor |
|---|---|
| URL de la API | `http://localhost:8080/api/v1` (local) · `http://<IP pública de crud-spring-react>/api/v1` (AWS, a través de nginx) |
| URL Swagger | `http://localhost:8080/swagger-ui.html` (local) · `http://<IP pública>/swagger-ui/index.html` (AWS) |
| Frontend | `http://localhost:5173` (Vite) |
| Repositorio backend | https://github.com/marcelasepulveda1/hotelsol-backend |
| Repositorio frontend | https://github.com/marcelasepulveda1/hotelsol-frontend |

---

## 1. Arquitectura de la solución

```
 Navegador
 ┌──────────────────────────────────────┐
 │ Frontend React (Vite)                │
 │  pages/  → vistas por rol            │
 │  context/AuthContext → sesión        │
 │  api/cliente.js → fetch + JWT        │
 └───────────────┬──────────────────────┘
                 │ HTTP + JSON
                 │ Authorization: Bearer <accessToken>
                 ▼
 ┌──────────────────────────────────────┐      ┌───────────────┐
 │ Backend Spring Boot (puerto 8080)    │      │ MySQL         │
 │  JwtAuthFilter → valida el token     │      │ base: hotelsol│
 │  SecurityConfig → reglas por rol     │ JPA  │ usuario       │
 │  Controller → Service → Repository   │─────►│ reserva       │
 │  GlobalExceptionHandler → errores    │      │ detalle_...   │
 │  Swagger (springdoc-openapi)         │      │ habitacion    │
 └──────────────────────────────────────┘      │ categoria     │
                                               │ servicio      │
                                               └───────────────┘
```

**Capas del backend:**

| Capa | Paquete | Responsabilidad | Ejemplo |
|---|---|---|---|
| Controller | `controller` | Recibe la petición HTTP, valida el JSON con `@Valid` y responde con el código HTTP | `ReservaController.crear()` → 201 |
| Service | `service` | Lógica de negocio | `ReservaService.crear()`: fechas, disponibilidad y total |
| Repository | `repository` | Acceso a la base de datos con Spring Data JPA | `ReservaRepository.existeCruce(...)` |
| Model | `model` | Entidades JPA (tablas) | `Reserva`, `DetalleReserva`, `Habitacion` |
| DTO | `dto` | Datos que entran y salen de la API | `ReservaRequest`, `ReservaResponse`, `UsuarioResponse` (sin la contraseña) |

---

## 2. Modelo de la base de datos

Se adapta la propuesta del profesor (**USUARIO → BOLETA → DETALLE_BOLETA ← PRODUCTO ← CATEGORIA**) al hotel:

```
┌───────────┐ 1     N ┌───────────┐ 1     N ┌──────────────────┐ N     1 ┌────────────┐ N     1 ┌───────────┐
│ usuario   │────────►│ reserva   │────────►│ detalle_reserva  │◄────────│ habitacion │◄────────│ categoria │
│ (USUARIO) │         │ (BOLETA)  │         │ (DETALLE_BOLETA) │         │ (PRODUCTO) │         │(CATEGORIA)│
└───────────┘         └───────────┘         └────────┬─────────┘         └────────────┘         └───────────┘
                                                     │ N     1 ┌──────────┐
                                                     └────────►│ servicio │
                                                               └──────────┘
```

| Tabla | Columnas | Claves y restricciones |
|---|---|---|
| `usuario` | id, nombre, correo, clave, rol, activo | PK id · `correo` UNIQUE · `clave` cifrada con BCrypt · `rol` ∈ {ADMIN, VENDEDOR, CLIENTE} |
| `categoria` | id, nombre, descripcion | PK id · `nombre` UNIQUE |
| `habitacion` | id, codigo, descripcion, capacidad, precio, estado, oferta, categoria_id | PK id · `codigo` UNIQUE · FK categoria_id → categoria |
| `servicio` | id, codigo, nombre, precio | PK id · `codigo` UNIQUE |
| `reserva` | id, codigo, usuario_id, huesped, habitacion_id, check_in, check_out, noches, total, estado, fecha_creacion | PK id · `codigo` UNIQUE · FK usuario_id, FK habitacion_id |
| `detalle_reserva` | id, reserva_id, habitacion_id, servicio_id, descripcion, cantidad, precio_unitario, subtotal | PK id · FK reserva_id (cascada) · FK habitacion_id o servicio_id |

**Ejemplo de una reserva guardada (RS001):**

| Tabla | Datos |
|---|---|
| reserva | RS001 · Juan Pérez · HB002 · 2026-10-20 → 2026-10-23 · 3 noches · total $156.000 · RESERVADO |
| detalle_reserva | "Habitación HB002 - Doble (oferta -20%)" · 3 × $52.000 = $156.000 |
| detalle_reserva | "Desayuno buffet" · 3 × $0 = $0 |

Hibernate crea las tablas a partir de las entidades (`ddl-auto=update`). `DataInitializer` carga los datos del caso la primera vez que se inicia el backend.

---

## 3. Documentación de endpoints

Todas las rutas están **versionadas** con `/api/v1`. Las tablas completas, con ejemplos de entrada y salida, están en **Documentacion_APIs.md** y en Swagger.

### Endpoint de Autenticación v1
- **POST /v1/auth/login**
  - Descripción: inicia sesión y entrega el access token y el refresh token.
  - Datos de entrada: `{"correo": "admin@hotelsol.cl", "clave": "admin123"}`
  - Respuesta: 200 (éxito), 401 (credenciales incorrectas).
  - Autenticación: no.
- **POST /v1/auth/registro**
  - Descripción: crea un cliente y entrega sus tokens.
  - Respuesta: 201 (creado), 400 (datos inválidos), 409 (correo repetido).
  - Autenticación: no.
- **POST /v1/auth/refresh**
  - Descripción: renueva el access token.
  - Datos de entrada: `{"refreshToken": "..."}`
  - Respuesta: 200 (éxito), 401 (vencido o inválido).
  - Autenticación: no.

### Endpoint de Habitaciones v1
- **GET /v1/habitaciones**
  - Descripción: lista las habitaciones con su categoría y su precio final.
  - Respuesta: 200 (éxito).
  - Autenticación: no.
- **GET /v1/habitaciones/disponibles?checkIn=&checkOut=**
  - Descripción: habitaciones libres en un rango de fechas.
  - Respuesta: 200 (éxito), 400 (fechas inválidas).
  - Autenticación: no.
- **POST · PUT · DELETE /v1/habitaciones**
  - Descripción: CRUD de habitaciones.
  - Respuesta: 201, 200 y 204 (éxito); 400, 404 y 409 (error).
  - Autenticación: sí (ADMIN).

### Endpoint de Reservas v1
- **POST /v1/reservas**
  - Descripción: crea una reserva validando fechas y disponibilidad. El total lo calcula el servidor.
  - Datos de entrada: `{"habitacionId": 2, "huesped": "Juan Pérez", "checkIn": "2026-12-10", "checkOut": "2026-12-12", "servicios": [{"servicioId": 2, "cantidad": 1}]}`
  - Respuesta: 201 (creada), 400 (fechas inválidas), 409 (habitación ocupada).
  - Autenticación: sí (CLIENTE, ADMIN).
- **GET /v1/reservas** y **GET /v1/reservas/{id}**
  - Descripción: lista y detalle de las reservas.
  - Respuesta: 200 (éxito), 404 (no encontrada).
  - Autenticación: sí (ADMIN, VENDEDOR).
- **GET /v1/reservas/mis-reservas**
  - Descripción: reservas del usuario del token.
  - Autenticación: sí (cualquier rol).
- **PUT /v1/reservas/{id}/estado**
  - Descripción: cambia el estado de la reserva.
  - Datos de entrada: `{"estado": "CHECK_IN"}`
  - Autenticación: sí (ADMIN).

### Endpoints de Categorías, Servicios y Usuarios v1
- **GET /v1/categorias** y **GET /v1/servicios** son públicos. Para crear, editar o eliminar se requiere ADMIN.
- **/v1/usuarios** (GET, POST, PUT, DELETE): gestión de usuarios y roles. Solo ADMIN.

---

## 4. Integración con el frontend

### 4.1 Cómo el frontend llama a la API
Toda la comunicación pasa por un único módulo, `src/api/cliente.js`, que usa **`fetch`**:

```js
export async function api(ruta, { metodo = 'GET', cuerpo, reintentar = true } = {}) {
  const sesion = obtenerSesion();
  const headers = {};
  if (cuerpo !== undefined) headers['Content-Type'] = 'application/json';
  if (sesion?.accessToken) headers.Authorization = `Bearer ${sesion.accessToken}`;

  const respuesta = await fetch(`${API_URL}${ruta}`, {
    method: metodo, headers,
    body: cuerpo !== undefined ? JSON.stringify(cuerpo) : undefined,
  });

  // Token vencido: se renueva con el refresh token y se repite la petición una vez
  if (respuesta.status === 401 && reintentar && sesion?.refreshToken && !ruta.startsWith('/auth/')) {
    if (await renovarToken()) return api(ruta, { metodo, cuerpo, reintentar: false });
    borrarSesion();
    window.dispatchEvent(new Event('sesion-expirada'));
  }
  // Si hay error, se lanza ApiError con el "mensaje" que envía el backend
  ...
}
```

En `src/api/hotelApi.js` hay una función por endpoint, por ejemplo:

```js
export const reservasApi = {
  listar: () => api('/reservas'),
  mias: () => api('/reservas/mis-reservas'),
  crear: (datos) => api('/reservas', { metodo: 'POST', cuerpo: datos }),
  cambiarEstado: (id, estado) => api(`/reservas/${id}/estado`, { metodo: 'PUT', cuerpo: { estado } }),
};
```

Las vistas cargan los datos con el hook `useCargar`, que maneja los estados *cargando*, *error* y *datos*. Así cada pantalla muestra "Cargando..." o el mensaje de error del backend.

### 4.2 Endpoints que usa cada pantalla

| Pantalla (ruta) | Endpoint(s) | Rol |
|---|---|---|
| Inicio `/`, Habitaciones, Ofertas | `GET /habitaciones` | Público |
| Detalle `/habitaciones/:id` | `GET /habitaciones/{id}` · `GET /habitaciones/disponibles` | Público |
| Mi reserva `/reserva` | `GET /servicios` | Público |
| Checkout `/checkout` | `POST /reservas` | CLIENTE, ADMIN |
| Login / Registro | `POST /auth/login` · `POST /auth/registro` | Público |
| Mis reservas | `GET /reservas/mis-reservas` | Con sesión |
| Panel `/admin` | `GET /habitaciones` + `GET /reservas` | ADMIN, VENDEDOR |
| Admin habitaciones | `GET /habitaciones` · `GET /categorias` · `POST/PUT/DELETE /habitaciones` | ADMIN (el VENDEDOR solo ve el listado) |
| Admin reservas y detalle | `GET /reservas` · `GET /reservas/{id}` · `PUT /reservas/{id}/estado` | ADMIN, VENDEDOR (solo el ADMIN cambia el estado) |
| Admin usuarios | `GET/POST /usuarios` · `DELETE /usuarios/{id}` | ADMIN |
| *(automático)* | `POST /auth/refresh` | Cuando el token vence |

### 4.3 Flujo de datos: confirmar una reserva

```
Cliente                 Frontend (React)                           Backend (Spring Boot)                    MySQL
  │ Confirmar reserva ─►│ POST /api/v1/reservas                    │                                       │
  │                     │ Authorization: Bearer eyJ...  ──────────►│ JwtAuthFilter: valida firma y vigencia│
  │                     │ {habitacionId, huesped,                  │ SecurityConfig: rol CLIENTE ✓          │
  │                     │  checkIn, checkOut, servicios}           │ @Valid: campos obligatorios ✓          │
  │                     │                                          │ ReservaService:                        │
  │                     │                                          │  - fechas válidas                      │
  │                     │                                          │  - habitación Disponible               │
  │                     │                                          │  - existeCruce(...)? ─────────────────►│ SELECT
  │                     │                                          │  - calcula noches y total              │
  │                     │                                          │  - save(reserva + detalles) ──────────►│ INSERT
  │                     │◄────────── 201 Created {codigo:"RS006"…} │                                       │
  │◄─ "Reserva          │ navega a /reserva-exitosa                │                                       │
  │    confirmada"      │ (si es 409 → /reserva-error con mensaje) │                                       │
```

**¿Por qué la comunicación es eficiente y segura?**
- El frontend **no envía precios ni totales**, solo los IDs y las fechas. El backend calcula todo con los datos de la base, así el cliente no puede alterar el precio.
- La disponibilidad se valida **dos veces**: al elegir las fechas (`GET /disponibles`, para avisar rápido al usuario) y al confirmar (`POST /reservas`, la validación definitiva en el servidor).
- Los errores llegan con el **mismo formato** (`{status, error, mensaje, campos}`) y el frontend muestra el `mensaje` tal cual.
- Se usan **DTOs**: la API nunca expone la contraseña ni las entidades completas.
- La sesión es **stateless**: el servidor no guarda sesiones y cada petición trae su token.

---

## 5. Autenticación con JWT y roles (backend)

1. **Login.** `AuthService.login()` usa el `AuthenticationManager` de Spring Security, que compara la contraseña con el hash **BCrypt** guardado en la base.
2. **Generación de tokens.** `JwtService` firma dos tokens con HMAC-SHA y una clave secreta configurable (`JWT_SECRET`):
   - **accessToken**, que dura 1 hora y lleva los *claims* `sub` (correo), `rol`, `nombre` y `tipo=access`.
   - **refreshToken**, que dura 7 días y lleva `tipo=refresh`.
3. **Verificación.** En cada petición, `JwtAuthFilter` lee el header `Authorization`, verifica la firma y la expiración, y comprueba que sea un token de tipo *access*. Si es válido, deja al usuario autenticado con su rol (`ROLE_ADMIN`, `ROLE_VENDEDOR` o `ROLE_CLIENTE`).
4. **Autorización.** `SecurityConfig` define qué rol puede usar cada ruta. Por ejemplo:
   ```java
   .requestMatchers(HttpMethod.GET, API + "/reservas/**").hasAnyRole("ADMIN", "VENDEDOR")
   .requestMatchers(API + "/reservas/**").hasRole("ADMIN")
   .requestMatchers(API + "/usuarios/**").hasRole("ADMIN")
   ```
   Sin token, o con un token inválido o vencido, la respuesta es **401**. Con un rol sin permiso, la respuesta es **403**.
5. **Renovación.** `POST /auth/refresh` recibe el refresh token, verifica que sea de tipo *refresh* y que el usuario siga activo, y entrega tokens nuevos. Un access token no sirve para renovar, y un refresh token no sirve para acceder a la API.

## 6. Gestión de sesiones en el frontend

| Qué | Cómo |
|---|---|
| Guardar la sesión | `src/api/sesion.js` guarda `{accessToken, refreshToken, usuario}` en `localStorage` |
| **Persistencia al recargar** | `AuthContext` inicia su estado leyendo `localStorage`, así que al presionar F5 el usuario sigue conectado (Figura 2) |
| Enviar el token | `cliente.js` agrega `Authorization: Bearer` a cada petición |
| Token vencido | Ante un 401, se llama a `/auth/refresh` y se repite la petición, sin que el usuario lo note |
| Refresh vencido | Se borra la sesión y se emite el evento `sesion-expirada`. El menú vuelve a mostrar *Ingresar* |
| Cerrar sesión | El botón *Salir* borra los tokens |

*Nota de seguridad:* `localStorage` es la forma más simple de mantener la sesión al recargar. En producción se podría usar una cookie `HttpOnly`. En cualquier caso, la seguridad real está en el backend, que valida el token y el rol en cada petición.

## 7. Restricciones de acceso en el frontend

| Mecanismo | Archivo | Ejemplo |
|---|---|---|
| Rutas protegidas | `components/RutaProtegida.jsx` | `<RutaProtegida roles={['ADMIN']}><AdminUsuarios/></RutaProtegida>`. Sin sesión redirige al login, y con otro rol muestra "Acceso denegado" |
| Menú por rol | `components/Navbar.jsx` | "Mis reservas" (CLIENTE), "Panel vendedor" (VENDEDOR), "Admin" (ADMIN). El carrito se oculta al VENDEDOR |
| Acciones por rol | `AdminHabitaciones.jsx`, `AdminReservaDetalle.jsx`, `DetalleHabitacion.jsx` | El VENDEDOR no ve el formulario de creación ni los botones Editar y Eliminar, ni el selector de estado, ni el formulario de reserva |

**Interfaces restringidas (ejemplos):**
- `/admin/usuarios`: solo ADMIN.
- `/admin/habitaciones`: ADMIN con CRUD, VENDEDOR solo lectura.
- `/admin/reservas/:id`: ADMIN puede cambiar el estado, VENDEDOR solo ve.
- `/mis-reservas`: requiere sesión.

El frontend oculta lo que el rol no debe ver, para dar una mejor experiencia. El backend bloquea cualquier intento directo a la API, que es la protección real.

---

## 8. Pruebas

### 8.1 Backend (JUnit 5)

| Clase | Tipo | Qué prueba |
|---|---|---|
| `ReservaServiceTest` (6) | Unitaria con **Mockito** | Calcula noches y total con servicios y oferta. Rechaza fechas cruzadas (sin sobreventa), check-out anterior al check-in, fechas pasadas, habitaciones en mantención y cambios de estado de una reserva cerrada |
| `JwtServiceTest` (4) | Unitaria | El token tiene correo y rol. El refresh token no sirve como access token. Se rechazan los tokens modificados y los vencidos |
| `SeguridadIntegracionTest` (8) | Integración con **MockMvc** + H2 | El catálogo es público. Login incorrecto → 401. Crear sin token → 401. ADMIN crea y elimina. VENDEDOR → 403 al crear y en usuarios. CLIENTE reserva (201), la segunda reserva igual da 409 y listar todas da 403. Refresh entrega un token nuevo. Swagger responde |

Se ejecutan con `mvn test`, o en IntelliJ con clic derecho en `src/test` → *Run All Tests*.

### 8.2 Frontend (Vitest + React Testing Library)

**33 pruebas** con un backend falso (`src/__tests__/apoyo/apiFalsa.js`). Este backend falso reemplaza a `fetch` con `vi.stubGlobal` y responde con las mismas rutas, roles y códigos HTTP que la API real. Cubren:
- login y errores del backend;
- sesión persistente al recargar;
- renovación automática del token, y cierre de sesión cuando el refresh token vence;
- rutas protegidas por rol, menú por rol y vistas de solo lectura del vendedor;
- el flujo completo de reserva, que verifica que el `POST /reservas` lleve el header `Authorization`;
- la reserva rechazada con 409;
- el CRUD de habitaciones, el cambio de estado y la gestión de usuarios;
- el aviso cuando el backend está apagado.

**Cobertura: 98% de líneas, 92% de ramas y 98% de funciones.**

### 8.3 Pruebas de la API (Swagger / Postman)

| # | Petición | Rol / token | Resultado esperado |
|---|---|---|---|
| 1 | `POST /auth/login` (admin123) | — | 200 con accessToken y refreshToken |
| 2 | `GET /habitaciones` | Sin token | 200 con 6 habitaciones |
| 3 | `POST /habitaciones` | Sin token | 401 |
| 4 | `POST /habitaciones` | VENDEDOR | 403 |
| 5 | `POST /habitaciones` (HB007) | ADMIN | 201 |
| 6 | `POST /reservas` (HB002, fechas libres) | CLIENTE | 201 con total calculado |
| 7 | Repetir la petición 6 | CLIENTE | 409 "ya está reservada en esas fechas" |
| 8 | `GET /reservas` | CLIENTE | 403 |
| 9 | `POST /auth/refresh` | refreshToken | 200 con tokens nuevos |

---

## 9. Verificación de la integración (evidencias)

### 9.1 Respuestas en la interfaz

**Figura 1. Solicitud exitosa: lista de habitaciones desde la API**

<img src="img/manual/02-habitaciones.png" alt="Lista de habitaciones" width="800" style="border:1px solid #000">

*Nota.* La vista *Habitaciones* llama a `GET /api/v1/habitaciones` y dibuja una tarjeta por cada habitación recibida. El tipo viene de la categoría y el precio con descuento viene del campo `precioFinal`.

**Figura 2. Sesión persistente después de recargar la página**

<img src="img/manual/24-sesion-tras-recargar.png" alt="Sesión tras recargar" width="800" style="border:1px solid #000">

*Nota.* Después de presionar F5, el administrador sigue conectado: `AuthContext` leyó la sesión guardada.

**Figura 3. Reserva creada con `POST /api/v1/reservas` (201)**

<img src="img/manual/12-reserva-exitosa.png" alt="Reserva confirmada" width="800" style="border:1px solid #000">

*Nota.* El backend devolvió el código RS006 y el total calculado en el servidor ($116.000).

**Figura 4. Error de negocio mostrado al usuario**

<img src="img/manual/14-detalle-no-disponible.png" alt="Habitación no disponible" width="800" style="border:1px solid #000">

*Nota.* La consulta `GET /habitaciones/disponibles` no incluyó la HB005 para esas fechas, porque tiene la reserva RS002. El usuario recibe el aviso y no se produce la sobreventa.

**Figura 5. Restricción por rol: el vendedor ve el detalle sin opciones de edición**

<img src="img/manual/19-vendedor-detalle-reserva.png" alt="Detalle de reserva vendedor" width="800" style="border:1px solid #000">

*Nota.* `GET /api/v1/reservas/1` con el token del VENDEDOR responde 200. El selector para cambiar el estado no se muestra.

**Figura 6. Acceso denegado a un cliente**

<img src="img/manual/15-cliente-acceso-denegado.png" alt="Acceso denegado" width="800" style="border:1px solid #000">

*Nota.* `RutaProtegida` bloquea la entrada de un CLIENTE a `/admin`.

### 9.2 Evidencias del backend real (AWS)

Estas figuras se tomaron con el backend publicado en la instancia EC2 *backend_server* (Spring Boot + MySQL), al que se accede por `http://52.90.20.253`.

**Figura 7. Swagger con todos los grupos de endpoints**

<img src="img/backend/07-swagger.png" alt="Swagger UI" width="800" style="border:1px solid #000">

*Nota.* `http://52.90.20.253/swagger-ui/index.html`. Los endpoints están agrupados en Autenticación, Categorías, Habitaciones, Reservas, Servicios y Usuarios. El candado indica las rutas que necesitan token (botón **Authorize**).

**Figura 8. Login en Swagger (respuesta 200 con los tokens)**

<img src="img/backend/08-login-swagger.png" alt="Login en Swagger" width="800" style="border:1px solid #000">

*Nota.* `POST /api/v1/auth/login` con el cliente `juan@correo.cl`. El backend responde **200** con el `accessToken` (1 hora), el `refreshToken` (7 días) y los datos del usuario con su rol.

**Figura 9. Botón Authorize con el token**

<img src="img/backend/09-authorize.png" alt="Authorize en Swagger" width="800" style="border:1px solid #000">

*Nota.* Se pega el `accessToken` en **Authorize**. Desde ahí Swagger envía el header `Authorization: Bearer <token>` en cada petición protegida (las que tienen candado).

**Figura 10. Crear una reserva (201) y repetirla (409)**

<img src="img/backend/10a-reserva-201.png" alt="Reserva creada 201" width="800" style="border:1px solid #000">

<img src="img/backend/10b-reserva-409.png" alt="Reserva duplicada 409" width="800" style="border:1px solid #000">

*Nota.* La primera petición a `POST /api/v1/reservas` crea la reserva **RS008** (HB003, 2 noches, total calculado en el servidor) y responde **201 Created**. Al repetir la misma petición, el backend detecta que las fechas se cruzan y responde **409 Conflict**: *"La habitación HB003 ya está reservada en esas fechas"*. Así se evita la sobreventa.

**Figura 11. El vendedor no puede crear habitaciones (403)**

<img src="img/backend/11-vendedor-403.png" alt="Vendedor recibe 403" width="800" style="border:1px solid #000">

*Nota.* Con el token del VENDEDOR, `POST /api/v1/habitaciones` responde **403 Forbidden** (*"No tienes permisos para realizar esta acción"*). Spring Security solo permite esa operación al rol ADMIN.


**Figura 12. El frontend envía el token en cada petición (pestaña Network)**

<img src="img/backend/12-network.png" alt="Header Authorization en la pestaña Network" width="800" style="border:1px solid #000">

*Nota.* Chrome → **F12 → Network → Fetch/XHR**, con la sesión del cliente Juan Pérez iniciada en `http://52.90.20.253`. En la petición `GET /api/v1/habitaciones`, dentro de **Request headers**, aparece `Authorization: Bearer eyJhbGci…`. Lo agrega `src/api/cliente.js` del frontend en todas las peticiones cuando hay sesión, con el token guardado en `localStorage`.

**Figura 13. Tablas `reserva` y `detalle_reserva` en MySQL**

<img src="img/backend/13-mysql-reservas.png" alt="Tablas en MySQL" width="800" style="border:1px solid #000">

*Nota.* Consulta hecha en el servidor con `sudo mysql hotelsol -e "SELECT ... FROM reserva; SELECT ... FROM detalle_reserva;"`. Se ve la reserva **RS007** creada desde el frontend (HB002 con oferta, 2 noches + almuerzo = $116.000) y sus líneas de detalle, guardadas por JPA/Hibernate.

**Figura 14. Pruebas automatizadas del backend**

<img src="img/backend/14-pruebas.png" alt="Resultado de mvn test" width="800" style="border:1px solid #000">

*Nota.* `mvn test` en el servidor: 18 pruebas (6 de `ReservaServiceTest`, 4 de `JwtServiceTest` y 8 de `SeguridadIntegracionTest`), sin fallas. *BUILD SUCCESS*. En IntelliJ se obtiene lo mismo con clic derecho en `src/test` → *Run All Tests*.
