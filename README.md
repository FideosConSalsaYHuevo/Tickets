# Tickets - Sistema de Solicitudes de Mantención

## 1. Integrantes
* **Raúl Palestro**

## 2. Funcionalidades Principales
* **Autenticación y Control de Acceso por Roles (JWT):** Inicio de sesión con manejo de sesiones mediante `TokenManager` y vistas diferenciadas según perfil:
  * **Solicitante:** Creación de nuevos tickets con selección de categoría, ubicación y detalle, visualización de sus solicitudes y confirmación de solución.
  * **Administrador (TI):** Bandeja global con filtros dinámicos (estado, prioridad, categoría, ubicación, responsable y periodo), asignación de responsables, definición de prioridad y gestión de estados.
  * **Responsable:** Visualización de tickets asignados, inicio de atención, solicitud de materiales, registro de comentarios y cierre técnico con acciones realizadas.
* **Integración de API Externa:** Consumo mediante Retrofit de un servicio externo (`ExternalApiService`) integrado de forma independiente en el flujo visual de la aplicación.
* **Pruebas Unitarias:** Cobertura superior al 80% de la lógica de negocio y repositorios utilizando **JUnit** y **MockK**.

## 3. Endpoints Utilizados

### Microservicio de Usuarios (`usuarios-llco` - Spring Boot / Render)
* `POST /api/auth/login` — Autenticación de usuario y generación de token JWT.
* `GET /api/usuarios/responsables` — Listado de técnicos/responsables activos para asignación.

### Microservicio de Tickets y Catálogos (`tickets-esuc` - Spring Boot / Render + PostgreSQL Neon)
* `GET /api/categorias` — Obtención del catálogo de categorías de mantención.
* `GET /api/ubicaciones` — Obtención del catálogo de ubicaciones del establecimiento.
* `GET /api/tickets` — Listado de tickets con soporte para filtros por estado, prioridad, categoría, ubicación y búsqueda.
* `GET /api/tickets/{id}` — Consulta del detalle completo de un ticket (comentarios, historial de estados y evidencias).
* `POST /api/tickets` — Creación de una nueva solicitud de mantención.
* `PUT /api/tickets/{id}/gestionar` — Asignación de responsable, prioridad, categoría y cambio de estado (Administrador).
* `PATCH /api/tickets/{id}/iniciar` — Inicio de atención técnica del ticket.
* `PATCH /api/tickets/{id}/solucionar` — Registro de solución técnica aplicada.
* `PATCH /api/tickets/{id}/confirmar` — Confirmación de cierre por parte del solicitante.
* `PATCH /api/tickets/{id}/cancelar` — Cancelación de ticket con registro de motivo.
* `POST /api/tickets/{id}/comentarios` — Agregado de comentarios en el historial del ticket.
* `POST /api/tickets/{id}/materiales` — Registro de solicitud de materiales.
* `DELETE /api/tickets/{id}` — Eliminación de ticket.

### API Externa (`ExternalApiService` - JSONPlaceholder)
* `GET /posts` — Consumo de publicaciones externas informativas mediante Retrofit sin interferir con la persistencia de los microservicios propios.

## 4. Pasos para Ejecutar el Proyecto
1. **Clonar el repositorio:**
   ```bash
   git clone https://github.com/FideosConSalsaYHuevo/Tickets.git

<img width="579" height="556" alt="image" src="https://github.com/user-attachments/assets/9d16f157-25af-4630-9cc8-2eecc1dc4b66" />
