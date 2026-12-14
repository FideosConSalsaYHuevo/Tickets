# Tickets

App móvil Android para registrar, gestionar y dar seguimiento en tiempo real a las solicitudes de mantención de la **Escuela Escritora Marcela Paz**.

## 1. Autor y Repositorios

- **Desarrollador:** Raúl Palestro
- **App móvil (Android / Kotlin):** `https://github.com/FideosConSalsaYHuevo/Tickets`
- **Microservicios (Spring Boot):** `https://github.com/FideosConSalsaYHuevo/Tickets-Backend`

## 2. Arquitectura y Estructura del Proyecto

- Dos microservicios Spring Boot (`usuarios-service` y `tickets-service`), respaldados por bases de datos PostgreSQL (Neon) y desplegados en Render.
- La aplicación móvil (Kotlin + Jetpack Compose + Material 3) implementa el patrón **UI (Compose) → Repositorio → Fuentes de datos (Retrofit / Room)**:
  - **`MainActivity.kt`:** Inicio de sesión, registro público de nuevos solicitantes y recuperación de contraseña en 2 pasos.
  - **`ListaTicketsActivity.kt`:** Bandeja filtrable según rol, perfil de usuario con cambio de contraseña en vivo y sincronización offline.
  - **`CrearTicketActivity.kt` / `DetalleTicketActivity.kt`:** Creación de solicitudes con evidencia fotográfica y flujo completo de estados.
- Organización del código en `app/src/main/java/com/example/mtickets/`:

| Carpeta | Contenido |
|---|---|
| `ui/componentes/` | Barra superior con emblema institucional, tarjetas de ticket animadas y selectores |
| `ui/theme/` | Paleta de colores verde institucional y tipografía Material 3 |
| `data/model/` | DTOs de autenticación, registro, perfil, tickets, catálogos y API externa |
| `data/remote/` | Clientes Retrofit (`UsuariosApiService`, `TicketsApiService`, `ExternalApiService`), `RetrofitInstance` y `TokenManager` |
| `data/` | `TicketRepositorio`, base de datos local Room (`AppDatabase`, `TicketCacheDAO`, `TicketCacheEntity`), modelos de dominio y datos de respaldo |

- **Persistencia local y modo offline:**
  - `TokenManager` administra el token JWT y la sesión activa en memoria/preferencias.
  - **Room (`tickets_cache`)** almacena localmente los tickets sincronizados y encola tickets creados sin conexión (`OFFLINE-TMP`), enviándolos automáticamente al recuperar conectividad.
- **Recursos nativos e identidad visual:**
  - Cámara y galería (`TakePicture` con `FileProvider` y `PickVisualMedia`) para adjuntar fotos de evidencia.
  - Ícono adaptativo (`ic_launcher`) con degradado verde institucional (`#2E7D32` → `#1B5E20`) y emblema integrado en la interfaz.

## 3. Funcionalidades por Rol

**Todos los perfiles**
- Inicio de sesión con validación de credenciales y autenticación mediante JWT (`Authorization: Bearer`).
- Registro autónomo de nuevos usuarios (`POST /api/auth/registro`) con rol `SOLICITANTE`.
- Recuperación de contraseña mediante código de verificación (`solicitar` / `confirmar`).
- Menú **Mi perfil** con avatar por iniciales, datos institucionales y actualización de contraseña en vivo (`PUT /api/usuarios/me/password`).
- Consulta del detalle de cada ticket: estado, prioridad, responsable, fechas, comentarios, evidencias e historial.

**Solicitante (docentes y funcionarios)**
- Crear solicitudes de mantención con título, descripción, categoría, ubicación, detalle del lugar y fotografías (con soporte offline).
- Consultar el estado de sus solicitudes (**Mis solicitudes**), agregar comentarios, cancelar mientras esté pendiente o confirmar la solución.

**Administrador (encargado de TI)**
- Bandeja global con filtros combinables por estado, prioridad, categoría, ubicación, responsable y rango de fechas.
- Gestión integral del ticket: confirmar categoría, asignar prioridad, designar responsable, cambiar estado, cancelar o eliminar.

**Responsable técnico (TI o personal auxiliar)**
- Vista enfocada en sus tickets asignados (**Mis tickets asignados**).
- Iniciar atención (`EN_PROCESO`), solicitar materiales y marcar el ticket como `SOLUCIONADO` detallando las acciones realizadas.

**Flujo de estados:** `PENDIENTE` → `REVISADO` → `ASIGNADO` → `EN_PROCESO` → `SOLUCIONADO` → `CERRADO` (o `CANCELADO`).

## 4. Pasos para Ejecutar

### Requisitos
- Android Studio reciente con Android SDK 35+ y JDK 21.
- Emulador o dispositivo físico con **Android 13 (API 33) o superior**.

### Ejecución
1. Clonar el repositorio y abrir la carpeta en Android Studio.
2. Esperar a que Gradle sincronice las dependencias.
3. **Despertar los servicios en Render:** al estar en plan gratuito, la primera petición puede tardar ~120-160 segundos mientras inician los contenedores.
4. Seleccionar el emulador o dispositivo y presionar **Run ('app')**.

### Cuentas de demostración (precargadas en backend, clave `123456`)

| Perfil | Nombre | Correo |
|---|---|---|
| Administrador | Carlos Rojas | `ti@mpaz.test` |
| Responsable | Luis Pérez | `luis@mpaz.test` |
| Responsable | Marta Soto | `marta@mpaz.test` |
| Solicitante | Andrea Vidal | `andrea@mpaz.test` |
| Solicitante | Jorge Núñez | `jorge@mpaz.test` |
| Solicitante | Paula Araya | `paula@mpaz.test` |

### Endpoints consumidos

| Servicio | Método y ruta | Propósito |
|---|---|---|
| `usuarios-service` | `POST /api/auth/login` | Inicio de sesión y emisión de JWT |
| `usuarios-service` | `POST /api/auth/registro` | Registro público de solicitantes |
| `usuarios-service` | `POST /api/auth/recuperar-password/solicitar` · `/confirmar` | Recuperación de contraseña |
| `usuarios-service` | `GET /api/usuarios/me` · `PUT /api/usuarios/me/password` | Perfil y cambio de clave |
| `usuarios-service` | `GET /api/usuarios/responsables` | Listado de responsables activos |
| `tickets-service` | `GET / POST /api/tickets`, `GET / DELETE /api/tickets/{id}` | CRUD y listado filtrado de tickets |
| `tickets-service` | `PUT /api/tickets/{id}/gestion` | Asignación de prioridad, responsable y estado |
| `tickets-service` | `POST /api/tickets/{id}/iniciar`, `/materiales`, `/solucion`, `/confirmar`, `/cancelar`, `/comentarios` | Transiciones de flujo y comentarios |
| `tickets-service` | `GET /api/catalogos/categorias` · `/ubicaciones` | Catálogos del establecimiento |
| API Externa | `GET https://jsonplaceholder.typicode.com/posts` | Consumo de servicio REST externo con Retrofit |

## 5. APK firmada y .jks
<img width="261" height="298" alt="image" src="https://github.com/user-attachments/assets/2e3f0e1e-9025-4748-bc79-2801d977fb74" />


## 6. Pruebas Unitarias y Cobertura
<img width="1832" height="343" alt="image" src="https://github.com/user-attachments/assets/53c6b415-c4d2-4d19-a52b-a72d69f8fc50" />
<img width="402" height="140" alt="image" src="https://github.com/user-attachments/assets/ec0d70eb-5194-4787-af4d-efd3a21599ff" />

```bash
./gradlew testDebugUnitTest
./gradlew createDebugUnitTestCoverageReport

