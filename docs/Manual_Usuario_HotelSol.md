# Manual de Usuario — HotelSol

**Versión del documento:** 1.0 · **Fecha de creación:** 29/11/2026
**Autora:** Marcela Sepúlveda Huircán · DSY1104 Desarrollo Fullstack II · Duoc UC

---

## 1. Introducción

### Propósito del documento
Este manual explica cómo instalar, iniciar y usar el sistema de reservas **HotelSol**. Está dirigido a los tres tipos de usuario:
- **Clientes** que reservan habitaciones.
- **Vendedores** (recepción) que consultan habitaciones y reservas.
- **Administradores** que gestionan todo el sistema.

### Descripción del sistema
HotelSol es una aplicación web para un hotel boutique de Providencia. Tiene dos partes:
- **Tienda:** el cliente busca habitaciones, revisa su detalle y precio, agrega servicios adicionales y confirma su reserva en línea. El sistema **impide reservar una habitación que ya está ocupada** en esas fechas.
- **Panel interno:** según su rol, el personal consulta o gestiona habitaciones, reservas y usuarios.

El sistema está formado por:
- Un **frontend en React**, que es la parte visual.
- Un **backend en Spring Boot**, que es la API REST con seguridad JWT.
- Una **base de datos MySQL**.

### Cómo usar este manual
- Las secciones 2 y 3 explican qué se necesita y cómo levantar el sistema.
- La sección 4 explica cómo iniciar sesión y muestra la pantalla principal.
- La sección 5 describe cada función, separada por rol.
- La sección 6 explica la navegación.
- La sección 7 resuelve problemas frecuentes.

Cada imagen está numerada, con título y una nota que explica lo que muestra.

---

## 2. Requisitos del sistema

### Hardware necesario
- Computador con procesador de 2 núcleos o más y **4 GB de RAM** como mínimo (8 GB recomendado).
- 2 GB de espacio libre en disco.
- Conexión a internet para instalar las dependencias.

### Software necesario

| Software | Versión | Para qué |
|---|---|---|
| Java JDK | 17 o superior | Ejecutar el backend |
| Maven | 3.9 (incluido en IntelliJ IDEA) | Compilar el backend |
| MySQL Server | 8.x | Base de datos (opcional: se puede usar el perfil `h2` en memoria) |
| Node.js | 18 o superior (con npm) | Ejecutar el frontend |
| Git | Cualquiera | Descargar los repositorios |
| Navegador | Chrome, Edge o Firefox actualizado | Usar el sistema |

---

## 3. Instalación y configuración

### Instrucciones de instalación paso a paso

**Paso 1 — Descargar los proyectos**
```bash
git clone https://github.com/marcelasepulveda1/hotelsol-backend.git
git clone https://github.com/marcelasepulveda1/hotelsol-frontend.git
```

**Paso 2 — Iniciar el backend**
1. Abrir la carpeta `hotelsol-backend` en IntelliJ IDEA con **File → Open**. IntelliJ descarga las dependencias de Maven automáticamente.
2. Elegir la base de datos:
   - **Con MySQL:** tener MySQL encendido. La base `hotelsol` se crea sola. Si el usuario de MySQL no es `root` sin contraseña, definir las variables de entorno `DB_USER` y `DB_PASSWORD`.
   - **Sin MySQL:** en *Run → Edit Configurations → Active profiles*, escribir `h2`.
3. Ejecutar la clase `HotelsolBackendApplication`. Cuando aparece `Started HotelsolBackendApplication`, la API está lista en `http://localhost:8080`.
4. Comprobar que funciona abriendo `http://localhost:8080/swagger-ui.html`.

**Paso 3 — Iniciar el frontend**
```bash
cd hotelsol-frontend
npm install
npm run dev
```
Abrir `http://localhost:5173` en el navegador.

### Configuración inicial
- La **primera vez** que se inicia el backend se cargan automáticamente los datos del caso:
  - 6 habitaciones (HB001 a HB006) y sus categorías.
  - Los servicios adicionales.
  - 5 reservas (RS001 a RS005).
  - Un usuario de prueba por rol.
- Si el backend está en otro computador o en AWS, copiar `.env.example` como `.env` en el frontend y cambiar `VITE_API_URL`, por ejemplo `http://IP-DEL-SERVIDOR:8080/api/v1`.

**Usuarios de prueba:**

| Rol | Correo | Contraseña |
|---|---|---|
| Administrador | admin@hotelsol.cl | admin123 |
| Vendedor | vendedor@hotelsol.cl | vendedor123 |
| Cliente | juan@correo.cl | juan123 |

### Sitio publicado en AWS
El sistema también está publicado en dos instancias EC2 de AWS: el frontend se sirve con Nginx y el backend corre como servicio con MySQL (ver *Despliegue_AWS.md*). Mientras el laboratorio está encendido, se abre en `http://18.215.166.90`. **Todas las figuras de este manual se tomaron en ese sitio publicado**, con el backend real.

---

## 4. Comenzando

### Interfaz de usuario inicial
Al abrir el sistema se muestra la página de inicio con las habitaciones destacadas.

**Figura 1. Página de inicio**

<img src="img/manual/01-inicio.png" alt="Página de inicio" width="800" style="border:1px solid #000">

*Nota.* En la barra superior están las secciones de la tienda (Inicio, Habitaciones, Ofertas, Nosotros y Contacto), el botón **Ingresar** y el botón verde **Mi reserva**, que muestra cuántas habitaciones hay en el carrito. Abajo aparecen las habitaciones destacadas, que se cargan desde la API.


### Crear una cuenta
En **Ingresar → Regístrate**, el cliente completa su nombre, correo y una contraseña de al menos 6 caracteres, dos veces. Las cuentas creadas así siempre quedan con rol **Cliente**.

**Figura 2. Formulario de registro con validaciones**

<img src="img/manual/05-registro-validacion.png" alt="Formulario de registro con validaciones" width="800" style="border:1px solid #000">

*Nota.* Si se presiona *Registrarme* con datos faltantes o inválidos, cada error aparece en rojo bajo su campo. Si el correo ya existe, el backend lo rechaza y el mensaje se muestra en el campo *Correo*.


### Iniciar sesión
**Figura 3. Pantalla de inicio de sesión**

<img src="img/manual/06-login.png" alt="Pantalla de inicio de sesión" width="800" style="border:1px solid #000">

*Nota.* Se ingresa el correo y la contraseña. El sistema valida que ambos campos tengan datos antes de enviarlos al backend.


**Figura 4. Error por credenciales incorrectas**

<img src="img/manual/07-login-error.png" alt="Error por credenciales incorrectas" width="800" style="border:1px solid #000">

*Nota.* Si la contraseña es incorrecta, el backend responde con el código 401 y se muestra el mensaje *Correo o contraseña incorrectos*.


**Figura 5. Sesión iniciada como cliente**

<img src="img/manual/08-cliente-sesion-iniciada.png" alt="Sesión iniciada como cliente" width="800" style="border:1px solid #000">

*Nota.* Con la sesión iniciada, la barra muestra el nombre del usuario, una etiqueta con su rol, el enlace **Mis reservas** y el botón **Salir**. La sesión **se mantiene aunque se recargue la página**.


---

## 5. Uso del software

### 5.1 Funciones del cliente (tienda)

**Ver y buscar habitaciones.** En *Habitaciones* se listan todas, con tipo, capacidad, precio por noche y estado. Las que están en oferta muestran el precio anterior tachado y la insignia **-20%**.

**Figura 6. Listado de habitaciones**

<img src="img/manual/02-habitaciones.png" alt="Listado de habitaciones" width="800" style="border:1px solid #000">

*Nota.* Cada tarjeta muestra los datos de la habitación y un botón *Ver detalle*. Arriba están el buscador y el filtro por tipo.


**Figura 7. Buscador en funcionamiento**

<img src="img/manual/03-buscador.png" alt="Buscador en funcionamiento" width="800" style="border:1px solid #000">

*Nota.* Al escribir *suite*, la lista se filtra al instante sin recargar la página. También se puede filtrar por tipo con la lista desplegable.


**Figura 8. Habitaciones en oferta**

<img src="img/manual/04-ofertas.png" alt="Habitaciones en oferta" width="800" style="border:1px solid #000">

*Nota.* La sección *Ofertas* muestra solo las habitaciones con 20% de descuento.


**Reservar una habitación.**
1. En el detalle de la habitación, elegir la fecha de **llegada** y de **salida**.
2. Presionar **Agregar a mi reserva**. El sistema consulta al backend si la habitación está libre en esas fechas.

**Figura 9. Detalle de la habitación y elección de fechas**

<img src="img/manual/09-detalle-fechas.png" alt="Detalle de la habitación y elección de fechas" width="800" style="border:1px solid #000">

*Nota.* Se muestra la descripción, la capacidad y el precio por noche, con el descuento si corresponde. A la derecha se eligen las fechas.


**Figura 10. Habitación no disponible**

<img src="img/manual/14-detalle-no-disponible.png" alt="Habitación no disponible" width="800" style="border:1px solid #000">

*Nota.* Si la habitación ya tiene una reserva en esas fechas, aparece el mensaje *La habitación no está disponible en esas fechas* y no se agrega al carrito. Así se evita la **sobreventa**.


3. En **Mi reserva** se agregan o quitan servicios adicionales. El sistema calcula las noches, el subtotal de la habitación, el total de servicios y el total final.

**Figura 11. Carrito de la reserva con servicios**

<img src="img/manual/10-mi-reserva.png" alt="Carrito de la reserva con servicios" width="800" style="border:1px solid #000">

*Nota.* Se agregó *Almuerzo* ($12.000). Total: 2 noches × $52.000 + $12.000 = **$116.000**. El botón *Vaciar* borra el carrito y *Continuar al pago* lleva al formulario.


4. En **Datos del huésped** se completan nombre, apellidos y correo, y se presiona **Confirmar reserva**. Para confirmar hay que iniciar sesión. Si no se ha iniciado, el sistema muestra un aviso con enlaces a *Iniciar sesión* y *Crear una cuenta*.

**Figura 12. Formulario de datos del huésped**

<img src="img/manual/11-checkout.png" alt="Formulario de datos del huésped" width="800" style="border:1px solid #000">

*Nota.* Los campos obligatorios se validan antes de enviar la reserva al backend.


**Figura 13. Reserva confirmada**

<img src="img/manual/12-reserva-exitosa.png" alt="Reserva confirmada" width="800" style="border:1px solid #000">

*Nota.* El backend creó la reserva **RS007**. Validó la disponibilidad y calculó el total en el servidor. Desde aquí se puede ir a *Ver mis reservas*.


**Ver mis reservas.**
**Figura 14. Historial de reservas del cliente**

<img src="img/manual/13-mis-reservas.png" alt="Historial de reservas del cliente" width="800" style="border:1px solid #000">

*Nota.* En *Mis reservas* el cliente ve solo **sus** reservas, con fechas, total y estado.


**Figura 15. Acceso denegado para el cliente**

<img src="img/manual/15-cliente-acceso-denegado.png" alt="Acceso denegado para el cliente" width="800" style="border:1px solid #000">

*Nota.* Si un cliente intenta entrar al panel interno escribiendo la dirección `/admin`, el sistema muestra *Acceso denegado*. El backend también rechaza esas peticiones con el código 403.


### 5.2 Funciones del vendedor (recepción)

El vendedor **solo puede ver** las habitaciones y las reservas, con su detalle. No ve botones de crear, editar o eliminar, ni el carrito, ni la gestión de usuarios.

**Figura 16. Panel del vendedor**

<img src="img/manual/16-vendedor-panel.png" alt="Panel del vendedor" width="800" style="border:1px solid #000">

*Nota.* Al iniciar sesión, el vendedor llega a su panel. Ve el resumen de habitaciones, las reservas activas y las habitaciones en mantención, y solo dos accesos: *Ver habitaciones* y *Ver reservas*.


**Figura 17. Lista de habitaciones (solo lectura)**

<img src="img/manual/17-vendedor-habitaciones.png" alt="Lista de habitaciones (solo lectura)" width="800" style="border:1px solid #000">

*Nota.* El vendedor ve la tabla de habitaciones con el botón *Detalle*, sin opciones de edición.


**Figura 18. Lista de reservas**

<img src="img/manual/18-vendedor-reservas.png" alt="Lista de reservas" width="800" style="border:1px solid #000">

*Nota.* Todas las reservas del hotel con huésped, habitación, fechas, total y estado. El botón *Ver detalle* abre la reserva completa.


**Figura 19. Detalle de una reserva**

<img src="img/manual/19-vendedor-detalle-reserva.png" alt="Detalle de una reserva" width="800" style="border:1px solid #000">

*Nota.* Se muestran el huésped, la habitación, las fechas, el estado y las líneas de detalle (habitación y servicios) con el total. El vendedor no puede cambiar el estado.


### 5.3 Funciones del administrador

El administrador tiene **acceso total**.

**Figura 20. Panel de administración**

<img src="img/manual/20-admin-panel.png" alt="Panel de administración" width="800" style="border:1px solid #000">

*Nota.* Además de los accesos del vendedor, tiene el botón *Gestionar usuarios*.


**Gestionar habitaciones.** Con el formulario superior se crea una habitación nueva. El código debe tener el formato HB000. También se eligen la categoría, el precio, la capacidad, el estado y la oferta.
- Con **Editar** se cargan los datos de la habitación en el formulario para modificarlos.
- Con **Eliminar** se borra la habitación. El backend no permite eliminar habitaciones que tienen reservas: en ese caso hay que cambiar su estado a *Mantención*.

**Figura 21. Gestión de habitaciones (CRUD)**

<img src="img/manual/21-admin-habitaciones.png" alt="Gestión de habitaciones (CRUD)" width="800" style="border:1px solid #000">

*Nota.* Formulario de creación y edición, y tabla con los botones *Detalle*, *Editar* y *Eliminar*.


**Cambiar el estado de una reserva.** En el detalle de una reserva, el administrador elige el nuevo estado (Reservado, Check-in, Hospedado, Check-out o Cancelado) y presiona **Guardar**.

**Figura 22. Cambio de estado de una reserva**

<img src="img/manual/22-admin-cambiar-estado.png" alt="Cambio de estado de una reserva" width="800" style="border:1px solid #000">

*Nota.* La reserva RS002 pasó a *Check-in*. Cuando una reserva queda cancelada o con check-out, la habitación vuelve a estar libre para esas fechas.


**Gestionar usuarios.** El administrador crea usuarios con cualquier rol, por ejemplo una cuenta de **Vendedor** para la recepción, y puede **desactivarlos**.

**Figura 23. Gestión de usuarios**

<img src="img/manual/23-admin-usuarios.png" alt="Gestión de usuarios" width="800" style="border:1px solid #000">

*Nota.* Formulario para crear usuarios con su rol y la tabla de usuarios con su estado. Los usuarios desactivados ya no pueden iniciar sesión, pero se conservan sus reservas.


### 5.4 Funciones destacadas

**Buscador de disponibilidad.** En la portada se eligen la fecha de llegada, la de salida y la cantidad de huéspedes, y se presiona **🔎 Buscar disponibilidad**. El sistema consulta al backend qué habitaciones están libres en esas fechas y muestra solo las que tienen capacidad suficiente. Al abrir el detalle de una habitación, las fechas ya quedan elegidas.

**Figura 25. Resultado del buscador de disponibilidad**

<img src="img/manual/25-buscador-disponibilidad.png" alt="Buscador de disponibilidad" width="800" style="border:1px solid #000">

*Nota.* El aviso indica cuántas habitaciones hay disponibles, las fechas, las noches y los huéspedes. El botón *Ver todas* quita el filtro.

**Modo oscuro.** El botón 🌙 de la barra superior cambia el sitio a colores oscuros, más cómodos de noche. El botón ☀️ vuelve al modo claro. La elección queda guardada para la próxima visita.

**Figura 26. Sitio en modo oscuro**

<img src="img/manual/26-modo-oscuro.png" alt="Modo oscuro" width="800" style="border:1px solid #000">

*Nota.* Se usa el soporte de temas de Bootstrap 5.3 (`data-bs-theme`) con la paleta de HotelSol adaptada a fondo oscuro.

---

## 6. Navegación por el software

| Elemento | Ubicación | Qué hace |
|---|---|---|
| Logo **☀ HotelSol** | Barra superior, a la izquierda | Vuelve al inicio |
| Inicio · Habitaciones · Ofertas · Nosotros · Contacto | Barra superior | Secciones de la tienda (para todos) |
| **Mis reservas** | Barra superior | Solo Cliente: su historial |
| **Panel vendedor** / **Admin** | Barra superior | Solo Vendedor o Administrador: el panel interno |
| **Ingresar** / **Hola, nombre [Rol]** + **Salir** | Barra superior, a la derecha | Iniciar o cerrar sesión |
| **🛏 Mi reserva (n)** | Barra superior, a la derecha | Carrito. No aparece para el Vendedor |
| **🌙 / ☀️** | Barra superior, a la derecha | Cambia entre el modo oscuro y el claro |
| Menú ☰ | Celulares | En pantallas pequeñas, las opciones se agrupan en este botón |

**Figura 24. La sesión se mantiene al recargar la página**

<img src="img/manual/24-sesion-tras-recargar.png" alt="La sesión se mantiene al recargar la página" width="800" style="border:1px solid #000">

*Nota.* Después de recargar el navegador (F5), el administrador sigue conectado. Los tokens quedan guardados en el navegador y, cuando el token de acceso vence, el sistema lo renueva automáticamente.


---

## 7. Solución de problemas

| Problema | Causa probable | Solución |
|---|---|---|
| *"No se pudo conectar con el servidor"* | El backend está apagado o en otra dirección | Iniciar el backend y revisar `VITE_API_URL` |
| *"Correo o contraseña incorrectos"* | Datos mal escritos o usuario desactivado | Revisar los datos o pedir al administrador que lo active |
| *"La habitación no está disponible en esas fechas"* | Ya existe una reserva que se cruza, o la habitación está en mantención | Elegir otras fechas u otra habitación |
| *"Acceso denegado"* | El rol del usuario no tiene permiso para esa página | Ingresar con un usuario del rol correcto |
| La sesión se cerró sola | El token de renovación venció (7 días) | Volver a iniciar sesión |
| El backend no inicia: *Communications link failure* | MySQL está apagado o la contraseña es incorrecta | Encender MySQL, revisar `DB_PASSWORD` o usar el perfil `h2` |
