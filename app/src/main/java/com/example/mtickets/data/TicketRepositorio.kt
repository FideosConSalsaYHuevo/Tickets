package com.example.mtickets.data

import com.example.mtickets.data.model.*
import com.example.mtickets.data.remote.ExternalApiService
import com.example.mtickets.data.remote.RetrofitInstance
import com.example.mtickets.data.remote.TicketsApiService
import com.example.mtickets.data.remote.TokenManager
import com.example.mtickets.data.remote.UsuariosApiService

class TicketRepositorio(
    private val ticketsApi: TicketsApiService = RetrofitInstance.ticketsApi,
    private val usuariosApi: UsuariosApiService = RetrofitInstance.usuariosApi,
    private val externalApi: ExternalApiService = RetrofitInstance.externalApi,
    private val cacheDao: TicketCacheDAO? = null
) {

    // --- AUTENTICACIÓN Y USUARIOS ---
    suspend fun login(correo: String, password: String): Result<LoginResponse> {
        return try {
            val res = usuariosApi.login(LoginRequest(correo, password))
            if (res.isSuccessful && res.body() != null) {
                val body = res.body()!!
                TokenManager.saveSession(body.token, body.usuario)
                Result.success(body)
            } else {
                Result.failure(Exception("Credenciales inválidas (${res.code()})"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun listarResponsables(): List<UsuarioResumen> {
        return try {
            val res = usuariosApi.getResponsables()
            if (res.isSuccessful) res.body() ?: emptyList() else emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun solicitarRecuperacion(correo: String): Result<SolicitarRecuperacionResponse> {
        return try {
            val res = usuariosApi.solicitarRecuperacion(SolicitarRecuperacionRequest(correo))
            if (res.isSuccessful && res.body() != null) {
                Result.success(res.body()!!)
            } else {
                val msg = if (res.code() == 404) "No existe una cuenta activa con ese correo"
                else "No se pudo solicitar el código (${res.code()})"
                Result.failure(Exception(msg))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Error de conexión con el servidor"))
        }
    }

    suspend fun restablecerPassword(correo: String, codigo: String, nuevaPassword: String): Result<Unit> {
        return try {
            val res = usuariosApi.restablecerPassword(
                RestablecerPasswordRequest(correo, codigo, nuevaPassword)
            )
            if (res.isSuccessful) {
                Result.success(Unit)
            } else {
                val msg = if (res.code() == 400) "Código incorrecto o expirado"
                else "No se pudo actualizar la contraseña (${res.code()})"
                Result.failure(Exception(msg))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Error de conexión con el servidor"))
        }
    }

    suspend fun registrarUsuario(
        nombre: String,
        cargo: String,
        correo: String,
        password: String
    ): Result<LoginResponse> {
        return try {
            val res = usuariosApi.registrar(RegistroRequest(nombre, cargo, correo, password))
            if (res.isSuccessful && res.body() != null) {
                val body = res.body()!!
                TokenManager.saveSession(body.token, body.usuario)
                Result.success(body)
            } else {
                val msg = if (res.code() == 409) "Ya existe una cuenta registrada con ese correo"
                else "No se pudo completar el registro (${res.code()})"
                Result.failure(Exception(msg))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Error de conexión con el servidor"))
        }
    }

    suspend fun obtenerMiPerfil(): UsuarioDTO? {
        return try {
            val res = usuariosApi.getMiPerfil()
            if (res.isSuccessful) res.body() else TokenManager.currentUser
        } catch (e: Exception) {
            TokenManager.currentUser
        }
    }

    suspend fun cambiarPassword(actual: String, nueva: String): Result<Unit> {
        return try {
            val res = usuariosApi.cambiarPassword(CambiarPasswordRequest(actual, nueva))
            if (res.isSuccessful) {
                Result.success(Unit)
            } else {
                val msg = if (res.code() == 400) "La contraseña actual es incorrecta"
                else "No se pudo cambiar la contraseña (${res.code()})"
                Result.failure(Exception(msg))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Error de conexión con el servidor"))
        }
    }

    // --- CATÁLOGOS ---
    suspend fun listarCategorias(): List<CatalogoDTO> {
        return try {
            val res = ticketsApi.listarCategorias()
            if (res.isSuccessful) res.body() ?: emptyList() else emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun listarUbicaciones(): List<CatalogoDTO> {
        return try {
            val res = ticketsApi.listarUbicaciones()
            if (res.isSuccessful) res.body() ?: emptyList() else emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    // --- CRUD TICKETS CON CACHÉ OFFLINE ---
    suspend fun listarTickets(
        estado: String? = null,
        prioridad: String? = null,
        categoriaId: Long? = null,
        ubicacionId: Long? = null,
        query: String? = null
    ): List<TicketDTO> {
        return try {
            sincronizarPendientes()
            val res = ticketsApi.listarTickets(estado, prioridad, categoriaId, ubicacionId, query)
            if (res.isSuccessful) {
                val remotos = res.body() ?: emptyList()
                cacheDao?.let { dao ->
                    dao.limpiarSincronizados()
                    dao.guardarTodos(remotos.map { it.toCacheEntity() })
                }
                remotos
            } else {
                leerDesdeCacheLocal(estado, prioridad, categoriaId, ubicacionId, query)
            }
        } catch (e: Exception) {
            leerDesdeCacheLocal(estado, prioridad, categoriaId, ubicacionId, query)
        }
    }

    suspend fun obtenerDetalle(ticketId: Long): TicketDetalleDTO? {
        return try {
            val res = ticketsApi.obtenerDetalle(ticketId)
            if (res.isSuccessful) {
                res.body()
            } else {
                obtenerDetalleDesdeCache(ticketId)
            }
        } catch (e: Exception) {
            obtenerDetalleDesdeCache(ticketId)
        }
    }

    suspend fun crearTicket(
        titulo: String,
        descripcion: String,
        categoriaId: Long,
        ubicacionId: Long,
        detalleUbicacion: String?,
        categoriaNombre: String = "Guardado offline",
        ubicacionNombre: String = "Guardado offline"
    ): Result<TicketDTO> {
        return try {
            val req = CrearTicketRequest(titulo, descripcion, categoriaId, ubicacionId, detalleUbicacion)
            val res = ticketsApi.crearTicket(req)
            if (res.isSuccessful && res.body() != null) {
                val creado = res.body()!!
                cacheDao?.insertar(creado.toCacheEntity())
                Result.success(creado)
            } else {
                Result.failure(Exception("Error al crear ticket (${res.code()})"))
            }
        } catch (e: Exception) {
            if (cacheDao != null) {
                val temporal = TicketCacheEntity(
                    remoteId = -System.currentTimeMillis(),
                    codigo = "OFFLINE-TMP",
                    titulo = titulo,
                    descripcion = descripcion,
                    categoriaId = categoriaId,
                    categoriaNombre = categoriaNombre,
                    ubicacionId = ubicacionId,
                    ubicacionNombre = ubicacionNombre,
                    detalleUbicacion = detalleUbicacion,
                    solicitanteId = 0L,
                    solicitante = "Usuario (Guardado local)",
                    cargoSolicitante = "",
                    prioridad = null,
                    estado = "PENDIENTE_SYNC",
                    responsableId = null,
                    responsable = null,
                    materiales = null,
                    fechaCreacion = "Pendiente de conexión",
                    fechaAsignacion = null,
                    fechaSolucion = null,
                    fechaCierre = null,
                    pendienteSincronizar = true
                )
                cacheDao.insertar(temporal)
                Result.success(temporal.toTicketDTO())
            } else {
                Result.failure(e)
            }
        }
    }

    suspend fun sincronizarPendientes() {
        val dao = cacheDao ?: return
        val pendientes = dao.listarPendientesSincronizar()
        for (item in pendientes) {
            try {
                val req = CrearTicketRequest(
                    titulo = item.titulo,
                    descripcion = item.descripcion,
                    categoriaId = item.categoriaId,
                    ubicacionId = item.ubicacionId,
                    detalleUbicacion = item.detalleUbicacion
                )
                val res = ticketsApi.crearTicket(req)
                if (res.isSuccessful) {
                    dao.eliminarPorLocalId(item.localId)
                }
            } catch (_: Exception) {
            }
        }
    }

    private suspend fun leerDesdeCacheLocal(
        estado: String?,
        prioridad: String?,
        categoriaId: Long?,
        ubicacionId: Long?,
        query: String?
    ): List<TicketDTO> {
        val locales = cacheDao?.listarTodos()?.map { it.toTicketDTO() } ?: return emptyList()
        return locales.filter { t ->
            (estado == null || t.estado.equals(estado, ignoreCase = true)) &&
                    (prioridad == null || t.prioridad.equals(prioridad, ignoreCase = true)) &&
                    (categoriaId == null || t.categoria.id == categoriaId) &&
                    (ubicacionId == null || t.ubicacion.id == ubicacionId) &&
                    (query.isNullOrBlank() || t.titulo.contains(query, true) || t.descripcion.contains(query, true))
        }
    }

    private suspend fun obtenerDetalleDesdeCache(ticketId: Long): TicketDetalleDTO? {
        val encontrado = cacheDao?.listarTodos()?.find { it.remoteId == ticketId }?.toTicketDTO()
            ?: return null
        return TicketDetalleDTO(
            ticket = encontrado,
            comentarios = emptyList(),
            historial = emptyList(),
            evidencias = emptyList()
        )
    }

    suspend fun guardarGestion(
        ticketId: Long,
        categoriaId: Long,
        prioridad: String?,
        responsableId: Long?,
        estadoDeseado: String
    ): String? {
        return try {
            val req = GestionRequest(categoriaId, prioridad, responsableId, estadoDeseado)
            val res = ticketsApi.gestionarTicket(ticketId, req)
            if (res.isSuccessful) null else "Error al actualizar gestión (${res.code()})"
        } catch (e: Exception) {
            e.message ?: "Error de red"
        }
    }

    suspend fun iniciarTicket(ticketId: Long): Boolean {
        return try {
            ticketsApi.iniciarTicket(ticketId).isSuccessful
        } catch (e: Exception) {
            false
        }
    }

    suspend fun marcarSolucionado(ticketId: Long, acciones: String): Boolean {
        return try {
            ticketsApi.solucionarTicket(ticketId, AccionesRequest(acciones)).isSuccessful
        } catch (e: Exception) {
            false
        }
    }

    suspend fun confirmarSolucion(ticketId: Long): Boolean {
        return try {
            ticketsApi.confirmarSolucion(ticketId).isSuccessful
        } catch (e: Exception) {
            false
        }
    }

    suspend fun cancelarTicket(ticketId: Long, motivo: String): Boolean {
        return try {
            ticketsApi.cancelarTicket(ticketId, MotivoRequest(motivo)).isSuccessful
        } catch (e: Exception) {
            false
        }
    }

    suspend fun eliminarTicket(ticketId: Long): Boolean {
        return try {
            ticketsApi.eliminarTicket(ticketId).isSuccessful
        } catch (e: Exception) {
            false
        }
    }

    suspend fun agregarComentario(ticketId: Long, texto: String): Boolean {
        return try {
            ticketsApi.comentarTicket(ticketId, TextoRequest(texto)).isSuccessful
        } catch (e: Exception) {
            false
        }
    }

    // --- API EXTERNA (Post) ---
    suspend fun obtenerPostsExternos(): List<Post> {
        return try {
            val res = externalApi.getPosts()
            if (res.isSuccessful) res.body()?.take(10) ?: emptyList() else emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun solicitarMateriales(ticketId: Long, texto: String): Boolean {
        return try {
            ticketsApi.solicitarMateriales(ticketId, TextoRequest(texto)).isSuccessful
        } catch (e: Exception) {
            false
        }
    }
}

private fun TicketDTO.toCacheEntity() = TicketCacheEntity(
    remoteId = id,
    codigo = codigo,
    titulo = titulo,
    descripcion = descripcion,
    categoriaId = categoria.id,
    categoriaNombre = categoria.nombre,
    ubicacionId = ubicacion.id,
    ubicacionNombre = ubicacion.nombre,
    detalleUbicacion = detalleUbicacion,
    solicitanteId = solicitanteId,
    solicitante = solicitante,
    cargoSolicitante = cargoSolicitante,
    prioridad = prioridad,
    estado = estado,
    responsableId = responsableId,
    responsable = responsable,
    materiales = materiales,
    fechaCreacion = fechaCreacion,
    fechaAsignacion = fechaAsignacion,
    fechaSolucion = fechaSolucion,
    fechaCierre = fechaCierre,
    pendienteSincronizar = false
)

private fun TicketCacheEntity.toTicketDTO() = TicketDTO(
    id = remoteId,
    codigo = codigo,
    titulo = titulo,
    descripcion = descripcion,
    categoria = CatalogoDTO(categoriaId, categoriaNombre),
    ubicacion = CatalogoDTO(ubicacionId, ubicacionNombre),
    detalleUbicacion = detalleUbicacion,
    solicitanteId = solicitanteId,
    solicitante = solicitante,
    cargoSolicitante = cargoSolicitante,
    prioridad = prioridad,
    estado = estado,
    responsableId = responsableId,
    responsable = responsable,
    materiales = materiales,
    fechaCreacion = fechaCreacion,
    fechaAsignacion = fechaAsignacion,
    fechaSolucion = fechaSolucion,
    fechaCierre = fechaCierre
)