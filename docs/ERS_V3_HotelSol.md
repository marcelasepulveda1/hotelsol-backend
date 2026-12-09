# Especificación de Requerimientos de Software (ERS) — Versión 3 (final)

**Proyecto:** HotelSol — Sistema de reservas en línea (Frontend + Backend)
**Asignatura:** DSY1104 Desarrollo Fullstack II — Evaluación Parcial 3 y Evaluación Final Transversal
**Autora:** Marcela Sepúlveda Huircán
**Institución:** Duoc UC
**Fecha:** 9 de diciembre de 2026
**Repositorios:**
- Frontend: https://github.com/marcelasepulveda1/hotelsol-frontend
- Backend: https://github.com/marcelasepulveda1/hotelsol-backend

---

## Control de versiones

| Versión | Fecha | Descripción |
|---|---|---|
| 1.0 | Evaluación Parcial 1 | Primera versión de los requerimientos (levantamiento inicial). |
| 2.0 | 25-10-2026 | Caso HotelSol y frontend en React, con BD simulada en localStorage, panel de administración, registro e inicio de sesión, contacto y pruebas unitarias. |
| 3.0 | 29-11-2026 | Se agrega el **backend en Spring Boot** con base de datos relacional, **API REST versionada** documentada en Swagger, **autenticación JWT con roles** (Administrador, Vendedor, Cliente) e integración del frontend mediante `fetch`. |
| 3.1 | 09-12-2026 | Versión del **Examen Final Transversal**: correcciones de diseño (fotos del norte de Chile y efecto vidrio), etiquetas semánticas HTML5 (`header`, `nav`, `main`, `section`, `article`, `footer`), autocompletar en formularios, video embebido en Nosotros, pruebas con Jasmine y Karma, y despliegue en AWS EC2. Según las correcciones del docente (2/12): **cancelación con devolución** (RF36) y **reporte de ventas** (RF37); **API Gateway** con alias para los servicios del backend (RF38). |

---

## 1. Introducción

### 1.1 Propósito
Este documento describe los requerimientos funcionales y no funcionales del sistema de reservas de **HotelSol**. Incluye el frontend en React y el backend en Spring Boot. Sirve como guía para el desarrollo, las pruebas y la presentación del proyecto.

### 1.2 Alcance
El sistema permite:
- **Clientes:** buscar habitaciones, revisar su detalle, armar una reserva con servicios adicionales, confirmarla en línea y consultar sus reservas.
- **Vendedor (recepción):** consultar habitaciones y reservas.
- **Administrador:** gestionar habitaciones, reservas y usuarios.

Toda la información se guarda en una **base de datos relacional** a través de una **API REST**. La regla principal del negocio es **evitar la sobreventa**: no reservar dos veces la misma habitación en fechas que se cruzan.

### 1.3 Definiciones

| Término | Significado |
|---|---|
| API REST | Interfaz del backend que recibe peticiones HTTP (GET, POST, PUT, DELETE) y responde en JSON. |
| Endpoint | Ruta de la API, por ejemplo `GET /api/v1/habitaciones`. |
| JWT | *JSON Web Token*: token firmado que identifica al usuario y su rol en cada petición. |
| Access token / Refresh token | Token de acceso (dura 1 hora) y token para renovarlo (dura 7 días). |
| CRUD | Crear, leer, actualizar y eliminar registros. |
| Sobreventa | Vender la misma habitación dos veces para fechas que se cruzan. |
| Swagger / OpenAPI | Documentación interactiva de los endpoints. |
| CORS | Permiso del backend para recibir peticiones desde el frontend, que está en otra dirección. |

### 1.4 Descripción del caso
HotelSol es un hotel boutique ubicado en Providencia que registraba sus reservas en cuaderno y planillas Excel. Esto provocaba reservas duplicadas, pérdida de información y poca visibilidad del estado de las habitaciones. El hotel necesita un sistema web con dos partes:
- Los clientes reservan en línea.
- El personal (administración y recepción) gestiona la información con distintos niveles de acceso.

**Datos del caso cargados en el sistema:**
- Habitaciones **HB001 a HB006**: Single, Doble, Doble Twin, Superior, Suite y Familiar.
- Servicios adicionales: desayuno buffet, almuerzo, cena, estacionamiento y lavandería.
- Reservas **RS001 a RS005**.

---

## 2. Descripción general

### 2.1 Usuarios y roles

| Rol | Descripción | Permisos |
|---|---|---|
| Visitante (sin sesión) | Persona que navega la tienda. | Ver habitaciones, ofertas, detalle, servicios, información y contacto. Armar el carrito. |
| **Cliente** | Usuario registrado desde la tienda. | Todo lo del visitante, más **confirmar reservas** y ver **sus propias reservas**. *Solo accede a la tienda.* |
| **Vendedor** | Personal de recepción. | **Ver la lista y el detalle de habitaciones** y **ver la lista y el detalle de reservas (órdenes)**. Los demás accesos no aparecen en su vista. |
| **Administrador** | Personal a cargo del sistema. | **Acceso total:** CRUD de habitaciones, categorías y servicios; ver y cambiar el estado de reservas; gestionar usuarios y roles. |

### 2.2 Arquitectura

```
┌──────────────────────┐   HTTP + JSON (fetch)    ┌──────────────────────────────┐   JPA    ┌──────────┐
│  Frontend React      │ ───────────────────────► │  Backend Spring Boot          │ ───────► │  MySQL   │
│  (Vite, puerto 5173) │ ◄─────────────────────── │  API REST /api/v1 (8080)      │ ◄─────── │ hotelsol │
│  Bootstrap, Router   │  Authorization: Bearer   │  Controller → Service → Repo  │          └──────────┘
└──────────────────────┘          JWT             │  Spring Security + JWT        │
                                                  │  Swagger (OpenAPI)            │
                                                  └──────────────────────────────┘
```

### 2.3 Tecnologías

| Capa | Tecnologías |
|---|---|
| Frontend | React 18, Vite, React Router, Context API, Bootstrap 5, `fetch` |
| Backend | Java 17, Spring Boot 3.3, Spring Web, Spring Data JPA (Hibernate), Bean Validation |
| Seguridad | Spring Security, JWT (librería jjwt), BCrypt |
| Base de datos | MySQL (H2 en memoria para desarrollo y pruebas) |
| Documentación | springdoc-openapi (Swagger UI) |
| Pruebas | Backend: JUnit 5, Mockito, MockMvc. Frontend: Vitest y React Testing Library |
| Control de versiones | Git y GitHub (dos repositorios públicos) |

### 2.4 Restricciones
- El backend expone solo una API REST. Toda la interfaz está en el frontend React.
- Las rutas de la API llevan versión (`/api/v1`).
- Las contraseñas se guardan cifradas con BCrypt. La API nunca devuelve contraseñas.
- La sesión no se guarda en el servidor (*stateless*): cada petición trae su token JWT.

---

## 3. Requerimientos funcionales

### 3.1 Catálogo (tienda)

| ID | Requerimiento | Endpoint / Vista |
|---|---|---|
| RF01 | Mostrar en el inicio las habitaciones destacadas. | `GET /habitaciones` · Inicio |
| RF02 | Listar las habitaciones con tipo (categoría), capacidad, precio, estado y oferta. | `GET /habitaciones` · Habitaciones |
| RF03 | Buscar habitaciones por texto y filtrarlas por tipo. | Habitaciones |
| RF04 | Mostrar las habitaciones en oferta con 20% de descuento. | Ofertas |
| RF05 | Ver el detalle de una habitación. | `GET /habitaciones/{id}` · Detalle |
| RF06 | Listar los servicios adicionales con su precio. | `GET /servicios` · Mi reserva |

### 3.2 Reservas

| ID | Requerimiento | Endpoint / Vista |
|---|---|---|
| RF07 | Elegir fechas de llegada y salida y consultar la disponibilidad en el servidor. | `GET /habitaciones/disponibles` · Detalle |
| RF08 | Validar que el check-out sea posterior al check-in, que el check-in no sea anterior a hoy y que no supere 30 noches. | Backend (`ReservaService`) |
| RF09 | **Impedir la sobreventa:** rechazar una reserva si la habitación está en mantención o si tiene otra reserva activa (Reservado, Check-in u Hospedado) en fechas que se cruzan. Responde **409 Conflict**. | `POST /reservas` |
| RF10 | Agregar y quitar servicios adicionales al carrito. El carrito se mantiene al recargar la página. | Mi reserva |
| RF11 | **Calcular el total en el servidor:** noches × precio por noche (con descuento si hay oferta) + servicios. | `POST /reservas` |
| RF12 | Confirmar la reserva solo con la sesión iniciada como Cliente o Administrador. | `POST /reservas` · Checkout |
| RF13 | Generar un código correlativo (RS006, RS007…) con estado *Reservado* y guardar el detalle de la reserva. | `POST /reservas` |
| RF14 | Mostrar la página de reserva exitosa, con código y total, o la de error con el motivo que entrega el backend. | Resultado |
| RF15 | El cliente puede ver el historial de **sus** reservas. | `GET /reservas/mis-reservas` · Mis reservas |

### 3.3 Autenticación y sesión

| ID | Requerimiento | Endpoint / Vista |
|---|---|---|
| RF16 | Registrarse con nombre, correo y contraseña de al menos 6 caracteres. La cuenta queda con rol **Cliente**. | `POST /auth/registro` · Registro |
| RF17 | Rechazar un correo ya registrado (**409**). | `POST /auth/registro` |
| RF18 | Iniciar sesión con correo y contraseña. El backend entrega un **access token** (1 hora) y un **refresh token** (7 días). | `POST /auth/login` · Login |
| RF19 | Renovar el access token con el refresh token sin volver a pedir la contraseña. | `POST /auth/refresh` |
| RF20 | **Mantener la sesión al recargar la página:** los tokens se guardan en el navegador y se envían en cada petición. | Frontend (`AuthContext`) |
| RF21 | Cerrar la sesión, lo que borra los tokens. Si el refresh token vence, la sesión se cierra sola. | Navbar |
| RF22 | Después del login, cada rol va a su página: Administrador y Vendedor al panel, Cliente a la tienda. Si el usuario venía de una página protegida, vuelve a esa página. | Login |

### 3.4 Restricciones de acceso por rol

| ID | Requerimiento | Dónde se aplica |
|---|---|---|
| RF23 | El backend valida el rol en **cada** endpoint protegido: **401** sin token o con token inválido, y **403** si el rol no tiene permiso. | `SecurityConfig` |
| RF24 | El frontend protege las rutas: sin sesión redirige al login. Con un rol no permitido muestra "Acceso denegado". | `RutaProtegida` |
| RF25 | El menú muestra solo los enlaces de cada rol: "Mis reservas" (Cliente), "Panel vendedor" (Vendedor) y "Admin" (Administrador). | Navbar |
| RF26 | El Vendedor no ve botones de crear, editar o eliminar, ni el carrito, ni la gestión de usuarios. | Panel vendedor |

### 3.5 Administración

| ID | Requerimiento | Endpoint / Vista |
|---|---|---|
| RF27 | Panel con el total de habitaciones, las reservas activas y las habitaciones en mantención (Administrador y Vendedor). | Panel |
| RF28 | CRUD de habitaciones con categoría, código único con formato HB000, precio, capacidad, estado y oferta (solo Administrador). | `POST/PUT/DELETE /habitaciones` |
| RF29 | No permitir eliminar una habitación que tiene reservas. Se recomienda pasarla a *Mantención*. | `DELETE /habitaciones/{id}` |
| RF30 | CRUD de categorías y servicios (solo Administrador). | `/categorias`, `/servicios` |
| RF31 | Listar reservas y ver su detalle con huésped, fechas, líneas de detalle y total (Administrador y Vendedor). | `GET /reservas`, `GET /reservas/{id}` |
| RF32 | Cambiar el estado de una reserva: Reservado, Check-in, Hospedado, Check-out o Cancelado (solo Administrador). | `PUT /reservas/{id}/estado` |
| RF33 | Gestionar usuarios: listar, crear con cualquier rol, editar y desactivar (solo Administrador). | `/usuarios` |
| RF36 | **Devolución:** el cliente puede cancelar sus reservas en estado *Reservado* cuyo check-in no haya pasado. Se devuelve el 100% del total con 2 o más días de anticipación y el 50% con menos. Queda registrada la fecha, el monto y el motivo. | `PUT /reservas/{id}/cancelar` · Mis reservas |
| RF37 | **Reporte de ventas** (solo Administrador): total vendido, devoluciones, ingreso neto, ticket promedio, ventas por mes, por habitación y servicios más vendidos. | `GET /reportes/ventas` · Panel → Reporte de ventas |
| RF38 | **API Gateway**: el frontend consume los servicios solo a través de un gateway (Spring Cloud Gateway, puerto 8090) que expone alias (`/hotelsol/catalogo`, `/hotelsol/ventas`, `/hotelsol/cuentas`, etc.) y oculta las rutas internas `/api/v1`. | Carpeta `gateway/` del backend |

### 3.6 Información y contacto

| ID | Requerimiento | Vista |
|---|---|---|
| RF34 | Mostrar la información del hotel. | Nosotros |
| RF35 | Enviar un mensaje de contacto validado (nombre, correo, asunto y mensaje de al menos 10 caracteres). | Contacto |

---

## 4. Requerimientos no funcionales

| ID | Tipo | Requerimiento |
|---|---|---|
| RNF01 | Seguridad | Contraseñas cifradas con **BCrypt**. La API nunca devuelve la contraseña (se usan DTOs). |
| RNF02 | Seguridad | Autenticación **stateless con JWT** firmado (HMAC-SHA). El access token dura 1 hora y el refresh token 7 días. El refresh token no sirve como access token. |
| RNF03 | Seguridad | **CORS** solo para las direcciones del frontend configuradas. |
| RNF04 | Seguridad | Los datos sensibles se configuran por variables de entorno (`DB_PASSWORD`, `JWT_SECRET`), sin dejarlos escritos en el código. |
| RNF05 | Interoperabilidad | API REST con JSON, **versionada** (`/api/v1`) y con códigos HTTP correctos (200, 201, 204, 400, 401, 403, 404, 409). |
| RNF06 | Documentación | Todos los endpoints documentados en **Swagger** (`/swagger-ui.html`), con un botón para probarlos con el token. |
| RNF07 | Mantenibilidad | Backend en capas **Controller → Service → Repository**, con DTOs y manejo centralizado de errores (`GlobalExceptionHandler`). |
| RNF08 | Mantenibilidad | Frontend con componentes reutilizables, un cliente HTTP único (`src/api/cliente.js`) y un hook de carga (`useCargar`). |
| RNF09 | Integridad | Las reglas de negocio se validan en el **servidor**, no solo en el navegador. |
| RNF10 | Usabilidad | Sitio **responsivo** (Bootstrap). Mensajes de carga y de error en cada vista que consulta la API. |
| RNF11 | Calidad | Backend con pruebas unitarias (Mockito) y de integración (MockMvc). Frontend con **cobertura ≥ 80%** (actual: 98%). |
| RNF12 | Disponibilidad | El backend se puede desplegar en una instancia **AWS EC2** con MySQL. La URL de la API se configura en el frontend con `VITE_API_URL`. |
| RNF13 | Control de versiones | Dos repositorios públicos en GitHub, con commits descriptivos. |

---

## 5. Modelo de datos

Se adapta el modelo propuesto por el profesor (**USUARIO → BOLETA → DETALLE_BOLETA ← PRODUCTO ← CATEGORIA**) al negocio de un hotel:

| Modelo propuesto | Tabla HotelSol | Campos principales |
|---|---|---|
| USUARIO | `usuario` | id, nombre, correo (único), clave (BCrypt), rol (ADMIN / VENDEDOR / CLIENTE), activo |
| BOLETA | `reserva` | id, codigo (RS001), usuario_id, huesped, habitacion_id, check_in, check_out, noches, total, estado, fecha_creacion |
| DETALLE_BOLETA | `detalle_reserva` | id, reserva_id, habitacion_id o servicio_id, descripcion, cantidad, precio_unitario, subtotal |
| PRODUCTO | `habitacion` | id, codigo (HB001, único), descripcion, capacidad, precio, estado (Disponible / Mantención), oferta, categoria_id |
| CATEGORIA | `categoria` | id, nombre (único), descripcion |
| (adicional) | `servicio` | id, codigo (SV001, único), nombre, precio |

**Relaciones:**
- `usuario` 1 — N `reserva`: un usuario hace muchas reservas.
- `reserva` 1 — N `detalle_reserva`: una reserva tiene una línea por la habitación y otra por cada servicio.
- `habitacion` 1 — N `detalle_reserva`, y `servicio` 1 — N `detalle_reserva`.
- `categoria` 1 — N `habitacion`.

```
usuario ─1───N─ reserva ─1───N─ detalle_reserva ─N───1─ habitacion ─N───1─ categoria
                                        └──N───1─ servicio
```

Las tablas las crea Hibernate a partir de las entidades JPA (`spring.jpa.hibernate.ddl-auto=update`). Los datos del caso se cargan automáticamente la primera vez (`DataInitializer`).

---

## 6. Mapa de vistas (frontend)

| Ruta | Vista | Acceso |
|---|---|---|
| `/` · `/habitaciones` · `/ofertas` | Inicio, catálogo y ofertas | Público |
| `/habitaciones/:id` | Detalle de habitación | Público (el Vendedor no ve el formulario de reserva) |
| `/reserva` · `/checkout` | Carrito y datos del huésped | Público. Para confirmar se requiere la sesión de Cliente o Administrador |
| `/reserva-exitosa` · `/reserva-error` | Resultado | Público |
| `/login` · `/registro` | Sesión | Público |
| `/nosotros` · `/contacto` | Información | Público |
| `/mis-reservas` | Historial del usuario | Con sesión |
| `/admin` | Panel | Administrador y Vendedor |
| `/admin/habitaciones` | CRUD (Administrador) o solo lista (Vendedor) | Administrador y Vendedor |
| `/admin/reservas` · `/admin/reservas/:id` | Lista y detalle de reservas | Administrador y Vendedor (solo el Administrador cambia el estado) |
| `/admin/usuarios` | Gestión de usuarios | Solo Administrador |

Los endpoints de la API se detallan en el documento **Documentación de APIs**.

---

## 7. Casos de uso principales

**CU01 — Reservar una habitación (Cliente)**
1. El cliente busca una habitación y entra al detalle.
2. Elige las fechas. El frontend consulta `GET /habitaciones/disponibles`.
3. Agrega servicios opcionales y presiona *Continuar al pago*.
4. Si no ha iniciado sesión, el sistema le pide entrar o registrarse.
5. Completa los datos del huésped y confirma.
6. El frontend envía `POST /reservas` con el token.
7. El backend valida las fechas y la disponibilidad, calcula el total, guarda la reserva con su detalle y responde **201** con el código.
8. Se muestra la página de reserva exitosa.

*Flujo alternativo:* si otra persona reservó esas fechas antes, el backend responde **409** y se muestra el motivo en la página de error.

**CU02 — Iniciar sesión y mantener la sesión**
1. El usuario ingresa su correo y contraseña. El frontend llama a `POST /auth/login`.
2. El backend verifica la contraseña con BCrypt y entrega el access token y el refresh token.
3. El frontend guarda los tokens y muestra el menú de su rol. Al recargar la página la sesión sigue activa.
4. Cuando el access token vence, el frontend llama a `POST /auth/refresh` y repite la petición sin que el usuario lo note.

**CU03 — Consultar reservas (Vendedor)**
1. El vendedor inicia sesión y llega al **Panel vendedor**.
2. Ve la lista de habitaciones y la de reservas, y entra al detalle de una reserva.
3. No ve botones de edición. Si intenta usar la API directamente para editar, el backend responde **403**.

**CU04 — Administrar habitaciones, reservas y usuarios (Administrador)**
1. El administrador crea, edita o elimina habitaciones. Cambia el estado de las reservas, por ejemplo a Check-in o Check-out.
2. Crea usuarios con rol Vendedor para la recepción.
3. Todos los cambios se guardan en la base de datos y se reflejan de inmediato en la tienda.

---

## 8. Pruebas

| Proyecto | Pruebas | Herramientas |
|---|---|---|
| Backend | Reglas de reservas (6), tokens JWT (4) e integración de seguridad por rol (8) | JUnit 5, Mockito, MockMvc, H2 |
| Frontend | 33 pruebas: sesión, renovación de token, rutas por rol, flujo de reserva y CRUD | Vitest, React Testing Library, backend falso |

El detalle de las pruebas de integración y de comunicación está en el documento **Documento de APIs e Integración**.
