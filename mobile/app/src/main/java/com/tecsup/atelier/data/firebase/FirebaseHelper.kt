package com.tecsup.atelier.data.firebase

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Estructura y repositorio preparado para la integración futura con Firebase Authentication y Cloud Firestore.
 * Cuando estés listo para configurar Firebase en la consola de Google:
 * 1. Agrega google-services.json a tu proyecto en /app
 * 2. Descomenta las llamadas a FirebaseAuth.getInstance() y FirebaseFirestore.getInstance()
 */
data class UsuarioFirebase(
    val uid: String = "",
    val nombre: String = "",
    val email: String = "",
    val nivelVip: String = "",
    val puntos: Int = 0,
    val sesionIniciada: Boolean = false
)

interface RepositorioAutenticacion {
    val usuarioActual: StateFlow<UsuarioFirebase?>
    suspend fun iniciarSesion(email: String, clave: String): Result<Boolean>
    suspend fun registrarUsuario(nombre: String, email: String, clave: String): Result<Boolean>
    suspend fun cerrarSesion()
}

class RepositorioAutenticacionImpl : RepositorioAutenticacion {

    private val _usuarioActual = MutableStateFlow<UsuarioFirebase?>(null)
    override val usuarioActual: StateFlow<UsuarioFirebase?> = _usuarioActual.asStateFlow()

    override suspend fun iniciarSesion(email: String, clave: String): Result<Boolean> {
        return Result.failure(IllegalStateException("La autenticación todavía no está conectada a Supabase."))
    }

    override suspend fun registrarUsuario(nombre: String, email: String, clave: String): Result<Boolean> {
        return Result.failure(IllegalStateException("El registro todavía no está conectado a Supabase."))
    }

    override suspend fun cerrarSesion() {
        // TODO Firebase: FirebaseAuth.getInstance().signOut()
        _usuarioActual.value = null
    }
}
