package com.example.mtickets.data.remote

import com.example.mtickets.data.model.*
import retrofit2.Response
import retrofit2.http.*

interface UsuariosApiService {
    @POST("api/auth/login")
    suspend fun login(@Body request: LoginRequest): Response<LoginResponse>

    @GET("api/usuarios/me")
    suspend fun getMiPerfil(): Response<UsuarioDTO>

    @GET("api/usuarios/responsables")
    suspend fun getResponsables(): Response<List<UsuarioResumen>>

    @GET("api/usuarios")
    suspend fun listarUsuarios(@Query("rol") rol: String? = null): Response<List<UsuarioDTO>>

    @POST("api/usuarios")
    suspend fun crearUsuario(@Body request: CrearUsuarioRequest): Response<UsuarioDTO>
}