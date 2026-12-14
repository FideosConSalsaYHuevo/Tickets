package com.example.mtickets.data.model

data class LoginRequest(
    val correo: String,
    val password: String
)

data class SolicitarRecuperacionRequest(
    val correo: String
)

data class SolicitarRecuperacionResponse(
    val mensaje: String,
    val codigoDemo: String
)

data class RestablecerPasswordRequest(
    val correo: String,
    val codigo: String,
    val nuevaPassword: String
)

data class UsuarioDTO(
    val id: Long,
    val nombre: String,
    val cargo: String,
    val correo: String,
    val rol: String,
    val activo: Boolean
)

data class LoginResponse(
    val token: String,
    val tipo: String,
    val usuario: UsuarioDTO
)

data class UsuarioResumen(
    val id: Long,
    val nombre: String,
    val cargo: String,
    val rol: String,
    val activo: Boolean
)

data class CrearUsuarioRequest(
    val nombre: String,
    val cargo: String,
    val correo: String,
    val password: String,
    val rol: String
)

data class RegistroRequest(
    val nombre: String,
    val cargo: String,
    val correo: String,
    val password: String
)

data class CambiarPasswordRequest(
    val actual: String,
    val nueva: String
)