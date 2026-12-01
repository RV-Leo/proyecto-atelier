package com.tecsup.atelier.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.android.gms.tasks.Task
import com.tecsup.atelier.data.firebase.UsuarioFirebase
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

const val EMAIL_ADMIN_ATELIER = "admin1@admin.com"

interface AuthRepository {
    val usuarioActual: StateFlow<UsuarioFirebase?>
    suspend fun iniciarSesion(email: String, clave: String): Result<Boolean>
    suspend fun registrarUsuario(nombre: String, email: String, clave: String): Result<Boolean>
    suspend fun cerrarSesion()
}

class AuthRepositoryImpl(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) : AuthRepository {

    private val _usuarioActual = MutableStateFlow(auth.currentUser?.toUsuarioFirebase())
    override val usuarioActual: StateFlow<UsuarioFirebase?> = _usuarioActual.asStateFlow()

    override suspend fun iniciarSesion(email: String, clave: String): Result<Boolean> = try {
        auth.signInWithEmailAndPassword(email.trim(), clave).await()
        _usuarioActual.value = auth.currentUser?.toUsuarioFirebase()
        Result.success(_usuarioActual.value != null)
    } catch (error: Exception) {
        Result.failure(error.aErrorDeAutenticacion())
    }

    override suspend fun registrarUsuario(nombre: String, email: String, clave: String): Result<Boolean> = try {
        auth.createUserWithEmailAndPassword(email.trim(), clave).await()
        auth.currentUser?.updateProfile(
            UserProfileChangeRequest.Builder().setDisplayName(nombre.trim()).build()
        )?.await()
        _usuarioActual.value = auth.currentUser?.toUsuarioFirebase()
        Result.success(_usuarioActual.value != null)
    } catch (error: Exception) {
        Result.failure(error.aErrorDeAutenticacion())
    }

    override suspend fun cerrarSesion() {
        auth.signOut()
        _usuarioActual.value = null
    }

    private fun Exception.aErrorDeAutenticacion(): Exception = when (this) {
        is FirebaseAuthUserCollisionException -> IllegalStateException("Ya existe una cuenta con ese correo.")
        is FirebaseAuthWeakPasswordException -> IllegalStateException("La contraseña debe tener al menos 6 caracteres.")
        is FirebaseAuthInvalidUserException,
        is FirebaseAuthInvalidCredentialsException -> IllegalStateException("El correo o la contraseña no son correctos.")
        is FirebaseNetworkException -> IllegalStateException("No hay conexión. Revisa tu internet e inténtalo de nuevo.")
        is FirebaseAuthException -> when (errorCode) {
            "ERROR_EMAIL_ALREADY_IN_USE" -> IllegalStateException("Ya existe una cuenta con ese correo.")
            "ERROR_INVALID_EMAIL" -> IllegalStateException("El correo no tiene un formato válido.")
            "ERROR_WEAK_PASSWORD" -> IllegalStateException("La contraseña debe tener al menos 6 caracteres.")
            "ERROR_OPERATION_NOT_ALLOWED" -> IllegalStateException("Activa el acceso con correo y contraseña en Firebase Authentication.")
            else -> IllegalStateException("Firebase no pudo completar el acceso. Revisa la configuración e inténtalo otra vez.")
        }
        else -> IllegalStateException("No se pudo completar el acceso. Inténtalo otra vez.")
    }

    private fun com.google.firebase.auth.FirebaseUser.toUsuarioFirebase() = UsuarioFirebase(
        uid = uid,
        nombre = displayName.orEmpty(),
        email = email.orEmpty(),
        nivelVip = "Cliente",
        sesionIniciada = true
    )
}

private suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { continuation ->
    addOnCompleteListener { task ->
        if (!continuation.isActive) return@addOnCompleteListener
        if (task.isSuccessful) {
            continuation.resume(task.result)
        } else {
            continuation.resumeWithException(task.exception ?: IllegalStateException("La autenticación falló."))
        }
    }
}
