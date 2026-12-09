# Examen Final Transversal — Desarrollo Fullstack II (DSY1104)
**Estudiante:** Marcela Sepúlveda Huircán · **Proyecto:** HotelSol

## Repositorios
- Frontend (React): https://github.com/marcelasepulveda1/hotelsol-frontend
- Backend (Spring Boot) + API Gateway (carpeta `gateway/`): https://github.com/marcelasepulveda1/hotelsol-backend

## Contenido de esta carpeta
| Archivo | Qué es |
|---|---|
| `hotelsol-frontend.zip` | Código del frontend |
| `hotelsol-backend.zip` | Código del backend y del API Gateway |
| `HotelSol_correcciones_EFT.mp4` (también en `docs/entrega_eft/`) | Video (1 min 21 s) de las correcciones funcionando en AWS |
| `documentos/` | ERS v3.1, documentación de APIs, API Gateway, integración, cobertura de pruebas, despliegue en AWS y manual de usuario (PDF) |

## Correcciones del docente (2/12) incorporadas
1. **API Gateway** (Spring Cloud Gateway): el frontend usa alias (`/hotelsol/catalogo`, `/hotelsol/ventas`, ...) y el gateway oculta las rutas internas `/api/v1`.
2. **Cancelación con devolución**: 100% con 2 o más días de anticipación, 50% con menos.
3. **Reporte de ventas** (solo ADMIN): total vendido, devoluciones, ingreso neto, ticket promedio y ventas por mes, habitación y servicio.

## Pruebas (todas aprobadas)
Frontend: 43 Vitest + 10 Jasmine/Karma · Backend: 25 JUnit/Mockito · Gateway: 11 (ejecutadas en AWS el 09-12-2026).
