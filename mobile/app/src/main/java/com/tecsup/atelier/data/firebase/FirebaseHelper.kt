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
    val uid: String = "usr_atelier_789",
    val nombre: String = "Cliente VIP Atelier",
    val email: String = "cliente@atelier.pe",
    val nivelVip: String = "Oro",
    val puntos: Int = 850,
    val sesionIniciada: Boolean = true
)

interface RepositorioAutenticacion {
    val usuarioActual: StateFlow<UsuarioFirebase?>
    suspend fun iniciarSesion(email: String, clave: String): Result<Boolean>
    suspend fun registrarUsuario(nombre: String, email: String, clave: String): Result<Boolean>
    suspend fun cerrarSesion()
}

class RepositorioAutenticacionImpl : RepositorioAutenticacion {

    private val _usuarioActual = MutableStateFlow<UsuarioFirebase?>(UsuarioFirebase())
    override val usuarioActual: StateFlow<UsuarioFirebase?> = _usuarioActual.asStateFlow()

    override suspend fun iniciarSesion(email: String, clave: String): Result<Boolean> {
        // TODO Firebase: FirebaseAuth.getInstance().signInWithEmailAndPassword(email, clave)
        _usuarioActual.value = UsuarioFirebase(email = email)
        return Result.success(true)
    }

    override suspend fun registrarUsuario(nombre: String, email: String, clave: String): Result<Boolean> {
        // TODO Firebase: FirebaseAuth.getInstance().createUserWithEmailAndPassword(email, clave)
        _usuarioActual.value = UsuarioFirebase(nombre = nombre, email = email)
        return Result.success(true)
    }

    override suspend fun cerrarSesion() {
        // TODO Firebase: FirebaseAuth.getInstance().signOut()
        _usuarioActual.value = null
    }
}
