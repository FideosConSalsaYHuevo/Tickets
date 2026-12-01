package com.example.mtickets.data.remote

import com.example.mtickets.data.model.UsuarioDTO

object TokenManager {
    var token: String? = null
    var currentUser: UsuarioDTO? = null

    fun saveSession(token: String, usuario: UsuarioDTO) {
        this.token = token
        this.currentUser = usuario
    }

    fun clearSession() {
        this.token = null
        this.currentUser = null
    }
}