package com.tecsup.atelier.data.repository

import com.tecsup.atelier.data.auth.UsuarioSesion
import com.tecsup.atelier.data.remote.api.SupabaseClientProvider
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

const val EMAIL_ADMIN_ATELIER = "admin1@admin.com"

interface AuthRepository {
    val usuarioActual: StateFlow<UsuarioSesion?>
    suspend fun restaurarSesion()
    suspend fun iniciarSesion(email: String, clave: String): Result<Boolean>
    suspend fun registrarUsuario(nombre: String, email: String, clave: String): Result<Boolean>
    suspend fun cerrarSesion()
}

class AuthRepositoryImpl : AuthRepository {
    private val client get() = SupabaseClientProvider.client
    private val _usuarioActual = MutableStateFlow(client.auth.currentUserOrNull()?.aUsuarioSesion())
    override val usuarioActual: StateFlow<UsuarioSesion?> = _usuarioActual.asStateFlow()

    override suspend fun restaurarSesion() {
        client.auth.loadFromStorage()
        _usuarioActual.value = client.auth.currentUserOrNull()?.aUsuarioSesion()
    }

    override suspend fun iniciarSesion(email: String, clave: String): Result<Boolean> = try {
        client.auth.signInWith(Email) {
            this.email = email.trim()
            password = clave
        }
        _usuarioActual.value = client.auth.currentUserOrNull()?.aUsuarioSesion()
        Result.success(_usuarioActual.value != null)
    } catch (error: Exception) {
        Result.failure(error.aErrorDeAutenticacion())
    }

    override suspend fun registrarUsuario(nombre: String, email: String, clave: String): Result<Boolean> = try {
        client.auth.signUpWith(Email) {
            this.email = email.trim()
            password = clave
            data = buildJsonObject { put("full_name", nombre.trim()) }
        }
        _usuarioActual.value = client.auth.currentUserOrNull()?.aUsuarioSesion()
        // Supabase puede requerir confirmar el correo antes de abrir una sesión.
        Result.success(_usuarioActual.value != null)
    } catch (error: Exception) {
        Result.failure(error.aErrorDeAutenticacion())
    }

    override suspend fun cerrarSesion() {
        client.auth.signOut()
        _usuarioActual.value = null
    }

    private fun Exception.aErrorDeAutenticacion(): Exception {
        val detalle = message.orEmpty().lowercase()
        val mensaje = when {
            "email_not_confirmed" in detalle || "email not confirmed" in detalle ->
                "Confirma tu correo antes de iniciar sesión. Revisa tu bandeja de entrada y spam, o confirma el usuario en Supabase → Authentication → Users."
            "already registered" in detalle || "already exists" in detalle -> "Ya existe una cuenta con ese correo."
            "password" in detalle && ("weak" in detalle || "least" in detalle) -> "La contraseña debe tener al menos 6 caracteres."
            "invalid login" in detalle || "invalid credentials" in detalle -> "El correo o la contraseña no son correctos."
            "email" in detalle && ("valid" in detalle || "format" in detalle) -> "El correo no tiene un formato válido."
            "network" in detalle || "connect" in detalle || "timeout" in detalle -> "No hay conexión. Revisa tu internet e inténtalo de nuevo."
            else -> "Supabase no pudo completar el acceso. Revisa el correo, la contraseña y la configuración e inténtalo otra vez."
        }
        return IllegalStateException(mensaje, this)
    }

    private fun io.github.jan.supabase.auth.user.UserInfo.aUsuarioSesion() = UsuarioSesion(
        uid = id,
        nombre = userMetadata?.get("full_name")?.toString()?.trim('"').orEmpty(),
        email = email.orEmpty(),
        nivelVip = "Cliente",
        sesionIniciada = true
    )
}
