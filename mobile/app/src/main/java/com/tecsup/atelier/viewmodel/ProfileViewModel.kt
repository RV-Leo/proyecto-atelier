package com.tecsup.atelier.viewmodel

import androidx.lifecycle.ViewModel
import com.tecsup.atelier.data.auth.UsuarioSesion
import com.tecsup.atelier.data.repository.AuthRepository
import com.tecsup.atelier.data.repository.AuthRepositoryImpl
import com.tecsup.atelier.ui.screens.perfil.OpcionPerfil
import com.tecsup.atelier.ui.screens.perfil.opcionesPerfil
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class EstadoPerfilUi(
val usuario: UsuarioSesion? = null,
val opciones: List<OpcionPerfil> = opcionesPerfil,
val esModoOscuro: Boolean = false,
val sesionSupabaseActiva: Boolean = false
)

class ProfileViewModel(
private val authRepository: AuthRepository = AuthRepositoryImpl()
) : ViewModel() {

    private val _uiState = MutableStateFlow(EstadoPerfilUi())
    val uiState: StateFlow<EstadoPerfilUi> = _uiState.asStateFlow()

    fun alternarModoOscuro(activo: Boolean) {
        _uiState.update { it.copy(esModoOscuro = activo) }
    }
}
