# HotelSol – Backend (API REST con Spring Boot)

Backend del sistema de reservas **HotelSol** para la **Evaluación Parcial 3 de Desarrollo Fullstack II (DSY1104, Duoc UC)**.
Continúa el frontend en React de la EP2 ([hotelsol-frontend](https://github.com/marcelasepulveda1/hotelsol-frontend)).

**Autora:** Marcela Sepúlveda Huircán

## API Gateway

El frontend **no llama directo** a este backend: pasa por el **API Gateway** (carpeta [`gateway/`](gateway/README.md), Spring Cloud Gateway, puerto 8090). El gateway expone alias como `/hotelsol/catalogo` o `/hotelsol/ventas` y los reenvía a `/api/v1/habitaciones` y `/api/v1/reservas`.

## Tecnologías

| Herramienta | Uso |
|---|---|
| Java 17 + Spring Boot 3.3 | Backend y API REST |
| Spring Data JPA (Hibernate) | Acceso a la base de datos |
| MySQL | Base de datos relacional (H2 en memoria para pruebas) |
| Spring Security + JWT (jjwt) | Autenticación con tokens y autorización por roles |
| springdoc-openapi (Swagger) | Documentación y prueba de los endpoints |
| JUnit 5 + Mockito + MockMvc | Pruebas unitarias y de integración |

## Arquitectura en capas (Controller → Service → Repository)

```
src/main/java/cl/hotelsol/backend
├── controller/   → Recibe las peticiones HTTP y define los endpoints /api/v1/...
├── service/      → Lógica de negocio (disponibilidad, cálculo del total, validaciones)
├── repository/   → Interfaces JpaRepository que hablan con la base de datos
├── model/        → Entidades JPA (tablas)
├── dto/          → Objetos que entran y salen de la API (sin exponer contraseñas)
├── security/     → JWT: generación, verificación y filtro de cada petición
├── config/       → Seguridad, CORS, Swagger y datos iniciales
└── exception/    → Manejo centralizado de errores (400, 401, 403, 404, 409)
```

## Modelo de datos

Se adapta la propuesta del profesor (USUARIO → BOLETA → DETALLE_BOLETA ← PRODUCTO ← CATEGORIA) al caso HotelSol:

| Modelo propuesto | Tabla en HotelSol | Descripción |
|---|---|---|
| USUARIO | `usuario` | Usuarios con rol ADMIN, VENDEDOR o CLIENTE |
| BOLETA | `reserva` | Reserva de una habitación por un rango de fechas |
| DETALLE_BOLETA | `detalle_reserva` | Líneas de la reserva: la habitación (noches) y los servicios |
| PRODUCTO | `habitacion` | Habitaciones HB001–HB006 |
| CATEGORIA | `categoria` | Tipo de habitación: Single, Doble, Suite… |
| (extra) | `servicio` | Servicios adicionales (desayuno, estacionamiento…) |

```
usuario 1 ──── * reserva 1 ──── * detalle_reserva * ──── 1 habitacion * ──── 1 categoria
                                         * ──── 1 servicio
```

## Roles

| Rol | Puede hacer |
|---|---|
| **ADMIN** | Todo: CRUD de habitaciones, categorías, servicios, usuarios y reservas |
| **VENDEDOR** | Ver la lista y el detalle de habitaciones y de reservas (órdenes) |
| **CLIENTE** | Ver la tienda, reservar y ver sus propias reservas |

## Usuarios de prueba (se crean automáticamente)

| Rol | Correo | Contraseña |
|---|---|---|
| ADMIN | admin@hotelsol.cl | admin123 |
| VENDEDOR | vendedor@hotelsol.cl | vendedor123 |
| CLIENTE | juan@correo.cl | juan123 |

## Cómo ejecutar

### Opción A: con MySQL
1. Tener MySQL corriendo. La base `hotelsol` se crea sola.
2. Configurar el usuario y la clave de MySQL. Por defecto se usa `root` sin clave. También se pueden definir las variables de entorno `DB_URL`, `DB_USER` y `DB_PASSWORD`.
3. En IntelliJ, ejecutar `HotelsolBackendApplication`. Desde la terminal también sirve:
   ```bash
   mvn spring-boot:run
   ```

### Opción B: sin MySQL (H2 en memoria)
```bash
mvn spring-boot:run -Dspring-boot.run.profiles=h2
```
En IntelliJ: *Edit Configurations → Active profiles: `h2`*.

### Pruebas
```bash
mvn test
```

## Swagger

Con la aplicación corriendo, abrir: **http://localhost:8080/swagger-ui.html**

Para probar las rutas protegidas:
1. Ejecutar `POST /api/v1/auth/login` con un usuario de prueba.
2. Copiar el `accessToken` de la respuesta.
3. Presionar **Authorize** y pegar el token.

## Endpoints principales (`/api/v1`)

| Método | Ruta | Acceso |
|---|---|---|
| POST | `/auth/registro` · `/auth/login` · `/auth/refresh` | Público |
| GET | `/auth/perfil` | Autenticado |
| GET | `/habitaciones` · `/habitaciones/{id}` · `/habitaciones/disponibles` | Público |
| POST / PUT / DELETE | `/habitaciones` · `/habitaciones/{id}` | ADMIN |
| GET | `/categorias` · `/servicios` (y `/{id}`) | Público |
| POST / PUT / DELETE | `/categorias` · `/servicios` | ADMIN |
| GET | `/reservas` · `/reservas/{id}` | ADMIN, VENDEDOR |
| GET | `/reservas/mis-reservas` | Autenticado |
| POST | `/reservas` | CLIENTE, ADMIN |
| PUT | `/reservas/{id}/estado` | ADMIN |
| PUT | `/reservas/{id}/cancelar` | CLIENTE (las suyas), ADMIN |
| GET | `/reportes/ventas` | ADMIN |
| DELETE | `/reservas/{id}` | ADMIN |
| GET / POST / PUT / DELETE | `/usuarios` | ADMIN |

## Seguridad (JWT)

- Las contraseñas se guardan encriptadas con **BCrypt**.
- El login entrega un **accessToken** que dura 1 hora y un **refreshToken** que dura 7 días.
- El frontend envía el token en cada petición, en el header `Authorization: Bearer <token>`.
- Cuando el accessToken vence, el frontend llama a `/auth/refresh` y obtiene uno nuevo sin pedir la contraseña otra vez.
- Un refreshToken no sirve como accessToken, y al revés tampoco.

## Reglas de negocio de las reservas

- El check-out debe ser posterior al check-in. El check-in no puede ser en el pasado. El máximo es de 30 noches.
- Solo se reservan habitaciones en estado **Disponible**.
- **Sin sobreventa:** no se puede reservar una habitación si se cruza con otra reserva activa (RESERVADO, CHECK_IN u HOSPEDADO).
- El **total lo calcula el servidor**: noches × precio de la habitación + cantidad × precio de cada servicio.

## Documentos de la entrega (EP3)

- [ERS versión 3 (final)](docs/ERS_V3_HotelSol.md)
- [Documentación de APIs](docs/Documentacion_APIs.md)
- [Documento de APIs e Integración](docs/Documento_APIs_Integracion.md)
- [Manual de usuario](docs/Manual_Usuario_HotelSol.md)
- [Despliegue en AWS (EC2)](docs/Despliegue_AWS.md)
