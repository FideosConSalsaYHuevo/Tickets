package com.example.mtickets.data.remote

import com.example.mtickets.data.model.*
import retrofit2.Response
import retrofit2.http.*

interface TicketsApiService {
    @GET("api/catalogos/categorias")
    suspend fun listarCategorias(): Response<List<CatalogoDTO>>

    @GET("api/catalogos/ubicaciones")
    suspend fun listarUbicaciones(): Response<List<CatalogoDTO>>

    @GET("api/tickets")
    suspend fun listarTickets(
        @Query("estado") estado: String? = null,
        @Query("prioridad") prioridad: String? = null,
        @Query("categoriaId") categoriaId: Long? = null,
        @Query("ubicacionId") ubicacionId: Long? = null,
        @Query("q") query: String? = null
    ): Response<List<TicketDTO>>

    @GET("api/tickets/{id}")
    suspend fun obtenerDetalle(@Path("id") id: Long): Response<TicketDetalleDTO>

    @POST("api/tickets")
    suspend fun crearTicket(@Body request: CrearTicketRequest): Response<TicketDTO>

    @PUT("api/tickets/{id}/gestion")
    suspend fun gestionarTicket(
        @Path("id") id: Long,
        @Body request: GestionRequest
    ): Response<TicketDTO>

    @DELETE("api/tickets/{id}")
    suspend fun eliminarTicket(@Path("id") id: Long): Response<Unit>

    @POST("api/tickets/{id}/iniciar")
    suspend fun iniciarTicket(@Path("id") id: Long): Response<TicketDTO>

    @POST("api/tickets/{id}/solucion")
    suspend fun solucionarTicket(@Path("id") id: Long, @Body request: AccionesRequest): Response<TicketDTO>

    @POST("api/tickets/{id}/confirmar")
    suspend fun confirmarSolucion(@Path("id") id: Long): Response<TicketDTO>

    @POST("api/tickets/{id}/cancelar")
    suspend fun cancelarTicket(@Path("id") id: Long, @Body request: MotivoRequest): Response<TicketDTO>

    @POST("api/tickets/{id}/comentarios")
    suspend fun comentarTicket(@Path("id") id: Long, @Body request: TextoRequest): Response<ComentarioDTO>

    @POST("api/tickets/{id}/materiales")
    suspend fun solicitarMateriales(@Path("id") id: Long, @Body request: TextoRequest): Response<TicketDTO>
}