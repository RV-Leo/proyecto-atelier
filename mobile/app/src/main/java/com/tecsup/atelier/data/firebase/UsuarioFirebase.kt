package com.tecsup.atelier.data.firebase

data class UsuarioFirebase(
    val uid: String = "",
    val nombre: String = "",
    val email: String = "",
    val nivelVip: String = "",
    val puntos: Int = 0,
    val sesionIniciada: Boolean = false
)
