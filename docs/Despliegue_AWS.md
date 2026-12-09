# Despliegue en AWS (EC2) — HotelSol

El sistema se despliega en dos instancias EC2 del AWS Academy Learner Lab (región us-east-1, Ubuntu, t3.micro).

```
                    Internet (puerto 80)
                           │
                           ▼
┌───────────────────────────────────────────────┐   red interna VPC    ┌───────────────────────────────────────────┐
│ crud-spring-react  (IP privada 172.31.30.116) │ ──────────────────►  │ backend_server (IP privada 172.31.25.201) │
│  nginx                                        │ /hotelsol, /swagger  │  API Gateway  :8080 (solo red interna)    │
│  · sirve el frontend React (/var/www/hotelsol)│  → :8080             │      │ alias → /api/v1                    │
│  · proxy /hotelsol → API Gateway              │                      │      ▼                                    │
│                                               │                      │  Backend Spring Boot :8081 (solo local)   │
│                                               │                      │  MySQL 8.4 (base hotelsol)                │
└───────────────────────────────────────────────┘                      └───────────────────────────────────────────┘
```

**Por qué así:**
- El frontend llama a la API con alias relativos (`/hotelsol/catalogo`, `/hotelsol/ventas`, ...). Nginx los reenvía al **API Gateway** usando la **IP privada** del backend_server, y el gateway los traduce a `/api/v1/...` en el backend.
- El backend escucha en el puerto **8081 solo dentro de su servidor**: nadie de afuera puede llamar a `/api/v1` directo. Al reiniciar el lab cambian las IP públicas, pero la privada se mantiene, así que no hay que reconfigurar nada.
- El gateway, el backend y MySQL **no quedan expuestos a internet**. El puerto 8080 (gateway) solo acepta conexiones de la red interna (`172.31.0.0/16`).
- Como el navegador ve frontend y API en el mismo origen, no hay problemas de CORS.

## Direcciones (cambian si se reinicia el lab)

| Qué | URL |
|---|---|
| Sitio web | `http://<IP pública de crud-spring-react>/` |
| API (vía gateway) | `http://<IP pública de crud-spring-react>/hotelsol/...` |
| Swagger | `http://<IP pública de crud-spring-react>/swagger-ui/index.html` |

## Grupos de seguridad

| Instancia | Puerto | Origen | Uso |
|---|---|---|---|
| crud-spring-react | 22 | 0.0.0.0/0 | SSH / EC2 Instance Connect |
| crud-spring-react | 80, 443 | 0.0.0.0/0 | Sitio web |
| backend_server | 22 | 0.0.0.0/0 | SSH / EC2 Instance Connect |
| backend_server | 8080 | 172.31.0.0/16 | API Gateway, solo desde la red interna |

## Instalación del backend (backend_server)

```bash
sudo apt-get update && sudo apt-get install -y maven mysql-server   # Java 21 ya venía instalado
sudo mysql -e "CREATE DATABASE hotelsol; CREATE USER 'hotelsol'@'localhost' IDENTIFIED BY '<clave>'; GRANT ALL ON hotelsol.* TO 'hotelsol'@'localhost';"
git clone https://github.com/marcelasepulveda1/hotelsol-backend.git && cd hotelsol-backend
mvn -B test                     # 18 pruebas: BUILD SUCCESS
mvn -B -DskipTests package
sudo cp target/hotelsol-backend-1.0.0.jar /opt/hotelsol/app.jar
```

- **Variables de entorno** en `/etc/hotelsol.env`, con permisos 600: `DB_URL`, `DB_USER`, `DB_PASSWORD`, `JWT_SECRET` y `CORS_ORIGINS`. Las claves reales **no están en el repositorio**.
- **Servicio** en `/etc/systemd/system/hotelsol.service`, con `Environment=PORT=8081`. Arranca solo al encender la instancia (`systemctl enable hotelsol`).

## Instalación del API Gateway (backend_server)

```bash
cd ~/hotelsol-backend/gateway
mvn -B test                      # 11 pruebas: BUILD SUCCESS
mvn -B -DskipTests package
sudo cp target/hotelsol-gateway-1.0.0.jar /opt/hotelsol/gateway.jar
```

Servicio `/etc/systemd/system/hotelsol-gateway.service` (`systemctl enable --now hotelsol-gateway`):
```ini
[Service]
User=ubuntu
Environment=PORT=8080
Environment=BACKEND_URL=http://localhost:8081
ExecStart=/usr/bin/java -Xmx192m -jar /opt/hotelsol/gateway.jar
Restart=on-failure
```

## Instalación del frontend (crud-spring-react)

```bash
sudo apt-get install -y nginx nodejs npm
git clone https://github.com/marcelasepulveda1/hotelsol-frontend.git && cd hotelsol-frontend
npm ci && VITE_API_URL=/hotelsol npm run build
sudo cp -r dist/* /var/www/hotelsol/
```

Configuración de nginx en `/etc/nginx/sites-available/hotelsol`:
```nginx
location /hotelsol/ { proxy_pass http://172.31.25.201:8080; }   # API Gateway
location ~ ^/(swagger-ui|v3/api-docs) { proxy_pass http://172.31.25.201:8080; }
location / { try_files $uri $uri/ /index.html; }   # React Router
```

## Antes de la presentación

1. En AWS Academy, presionar **Start Lab** y esperar el punto verde.
2. En EC2 → Instancias, revisar que las dos instancias estén **En ejecución** y anotar la **IP pública** de crud-spring-react.
3. Esperar 1 o 2 minutos a que el backend termine de iniciar. Luego abrir `http://<IP>/`.
4. Si hay que revisar el backend: `sudo systemctl status hotelsol hotelsol-gateway` y `sudo journalctl -u hotelsol -n 50`.

## Actualizar después de un cambio en GitHub

```bash
# backend_server
cd ~/hotelsol-backend && git pull && mvn -B -DskipTests package && sudo cp target/hotelsol-backend-1.0.0.jar /opt/hotelsol/app.jar && sudo systemctl restart hotelsol
cd gateway && mvn -B -DskipTests package && sudo cp target/hotelsol-gateway-1.0.0.jar /opt/hotelsol/gateway.jar && sudo systemctl restart hotelsol-gateway
# crud-spring-react
cd ~/hotelsol-frontend && git pull && npm ci && VITE_API_URL=/hotelsol npm run build && sudo cp -r dist/* /var/www/hotelsol/
```

## Pruebas realizadas en AWS (28-11-2026)

| Prueba | Resultado |
|---|---|
| `mvn test` en backend_server | 18/18 pruebas, BUILD SUCCESS |
| `GET /api/v1/habitaciones` desde el sitio público | 200, datos desde MySQL |
| Login ADMIN / clave incorrecta | 200 / 401 |
| VENDEDOR crea una habitación / CLIENTE lista todas las reservas / sin token | 403 / 403 / 401 |
| CLIENTE reserva HB004 por 2 noches + almuerzo | 201, total $156.000 (oferta -20%) |
| Misma reserva repetida | 409 (sin sobreventa) |
| Renovar token (`/auth/refresh`) | 200 |
| Swagger (`/v3/api-docs`, `/swagger-ui/index.html`) | 200 |

## Pruebas realizadas en AWS (09-12-2026, examen transversal)

| Prueba | Resultado |
|---|---|
| `mvn test` del backend en backend_server | 25/25 pruebas, BUILD SUCCESS |
| `mvn test` del API Gateway en backend_server | 11/11 pruebas, BUILD SUCCESS |
| `GET /hotelsol/catalogo` (alias) a través del gateway | 200, habitaciones desde MySQL |
| `GET /api/v1/habitaciones` a través del gateway | 404 (la ruta interna no se expone) |
| Cabecera `X-HotelSol-Gateway` | `activo` |
| Login ADMIN por `/hotelsol/cuentas/login` | 200, token JWT |
| `GET /hotelsol/informes/ventas` con token ADMIN / sin token | 200 (7 ventas, $1.879.000) / 401 |
| Swagger `/v3/api-docs` a través del gateway | 200 |
| Sitio público: página Habitaciones | carga los datos desde `/hotelsol/catalogo` (200) |
