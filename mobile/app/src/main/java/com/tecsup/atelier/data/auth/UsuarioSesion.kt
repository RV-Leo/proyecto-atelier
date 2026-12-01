package com.tecsup.atelier.data.auth

data class UsuarioSesion(
    val uid: String = "",
    val nombre: String = "",
    val email: String = "",
    val nivelVip: String = "",
    val puntos: Int = 0,
    val sesionIniciada: Boolean = false,
    val esAdmin: Boolean = false
)
