package com.tecsup.atelier.viewmodel

import androidx.lifecycle.ViewModel
import com.tecsup.atelier.data.firebase.UsuarioFirebase
import com.tecsup.atelier.data.repository.AuthRepository
import com.tecsup.atelier.data.repository.AuthRepositoryImpl
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class EstadoLoginUi(
val usuario: UsuarioFirebase? = null,
val cargando: Boolean = false,
val error: String? = null
)

class LoginViewModel(
private val authRepository: AuthRepository = AuthRepositoryImpl()
) : ViewModel() {

    private val _uiState = MutableStateFlow(EstadoLoginUi())
    val uiState: StateFlow<EstadoLoginUi> = _uiState.asStateFlow()

    fun ingresarComoVip(alExito: () -> Unit) {
        _uiState.update {
            it.copy(
            cargando = false,
            usuario = null,
            error = "El inicio de sesión todavía no está conectado a Supabase."
            )
        }
    }
}
