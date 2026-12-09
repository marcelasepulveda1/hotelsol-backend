# HotelSol – API Gateway (Spring Cloud Gateway)

El gateway es la **única puerta de entrada** del frontend. El frontend llama a nombres públicos (alias) y el gateway los traduce a las rutas internas del backend. Así la estructura real del backend (`/api/v1/...`) queda oculta, y el puerto 8080 del backend no necesita estar abierto al público.

```
React (5173)  ──►  API Gateway (8090)  ──►  Backend Spring Boot (8080)  ──►  MySQL
                   /hotelsol/catalogo        /api/v1/habitaciones
```

## Alias (máscaras)

| Alias público (frontend) | Ruta real del backend | Recurso |
|---|---|---|
| `/hotelsol/cuentas/**` | `/api/v1/auth/**` | Login, registro, refresh, perfil |
| `/hotelsol/catalogo/**` | `/api/v1/habitaciones/**` | Habitaciones (productos) |
| `/hotelsol/tipos/**` | `/api/v1/categorias/**` | Categorías |
| `/hotelsol/extras/**` | `/api/v1/servicios/**` | Servicios adicionales |
| `/hotelsol/ventas/**` | `/api/v1/reservas/**` | Reservas (ventas), cancelación con devolución |
| `/hotelsol/informes/**` | `/api/v1/reportes/**` | Reporte de ventas |
| `/hotelsol/personas/**` | `/api/v1/usuarios/**` | Usuarios |

Ejemplo: `PUT /hotelsol/ventas/3/cancelar` → `PUT /api/v1/reservas/3/cancelar`.

Llamar a `/api/v1/...` o a un nombre sin alias a través del gateway responde **404**.

## Qué más hace

- **CORS en la entrada:** los orígenes permitidos se configuran en el gateway (`CORS_ORIGINS`). Quita el header `Origin` antes de reenviar, para que el backend no repita las cabeceras CORS.
- **Cabecera `X-HotelSol-Gateway: activo`** en cada respuesta, para comprobar que la petición pasó por el gateway.
- **El token JWT** (`Authorization: Bearer ...`) pasa tal cual: la seguridad por roles la sigue validando el backend.
- **Swagger:** `/swagger-ui/**` y `/v3/api-docs` pasan tal cual, para ver la documentación.
- **Rutas activas:** `GET http://localhost:8090/actuator/gateway/routes`.

## Cómo ejecutar

1. Primero inicia el backend, en el puerto 8080.
2. Luego, desde esta carpeta:

```bash
mvn spring-boot:run
```

| Variable | Valor por defecto | Para qué |
|---|---|---|
| `PORT` | `8090` | Puerto del gateway |
| `BACKEND_URL` | `http://localhost:8080` | Dónde está el backend (en AWS, su IP privada) |
| `CORS_ORIGINS` | `http://localhost:5173,http://127.0.0.1:5173` | Dirección del frontend |

En el frontend, el archivo `.env` debe apuntar al gateway: `VITE_API_URL=http://localhost:8090/hotelsol`.

## Pruebas

```bash
mvn test
```

`GatewayRutasTest` levanta el gateway y un **backend falso** que responde con la ruta que recibió. Comprueba lo siguiente:

- cada uno de los 7 alias llega a su ruta real;
- se conservan los parámetros de la URL;
- las rutas internas no quedan expuestas.

Además revisa que Swagger pase. En total son 11 casos.
