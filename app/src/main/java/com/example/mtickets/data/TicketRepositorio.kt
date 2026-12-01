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
    private val externalApi: ExternalApiService = RetrofitInstance.externalApi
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

    // --- CRUD TICKETS ---
    suspend fun listarTickets(
        estado: String? = null,
        prioridad: String? = null,
        categoriaId: Long? = null,
        ubicacionId: Long? = null,
        query: String? = null
    ): List<TicketDTO> {
        return try {
            val res = ticketsApi.listarTickets(estado, prioridad, categoriaId, ubicacionId, query)
            if (res.isSuccessful) res.body() ?: emptyList() else emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun obtenerDetalle(ticketId: Long): TicketDetalleDTO? {
        return try {
            val res = ticketsApi.obtenerDetalle(ticketId)
            if (res.isSuccessful) res.body() else null
        } catch (e: Exception) {
            null
        }
    }

    suspend fun crearTicket(
        titulo: String,
        descripcion: String,
        categoriaId: Long,
        ubicacionId: Long,
        detalleUbicacion: String?
    ): Result<TicketDTO> {
        return try {
            val req = CrearTicketRequest(titulo, descripcion, categoriaId, ubicacionId, detalleUbicacion)
            val res = ticketsApi.crearTicket(req)
            if (res.isSuccessful && res.body() != null) {
                Result.success(res.body()!!)
            } else {
                Result.failure(Exception("Error al crear ticket (${res.code()})"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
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