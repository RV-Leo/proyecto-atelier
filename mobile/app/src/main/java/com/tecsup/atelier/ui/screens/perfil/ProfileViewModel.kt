package com.tecsup.atelier.ui.screens.perfil

import androidx.lifecycle.ViewModel
import com.tecsup.atelier.data.firebase.RepositorioAutenticacion
import com.tecsup.atelier.data.firebase.RepositorioAutenticacionImpl
import com.tecsup.atelier.data.firebase.UsuarioFirebase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class EstadoPerfilUi(
    val usuario: UsuarioFirebase? = UsuarioFirebase(),
    val opciones: List<OpcionPerfil> = opcionesPerfil,
    val esModoOscuro: Boolean = false,
    val firebaseConectado: Boolean = false,
    val mensajeInfoFirebase: String = "Estructura lista para conectar Firebase Auth & Firestore"
)

class ProfileViewModel(
    private val repoAuth: RepositorioAutenticacion = RepositorioAutenticacionImpl()
) : ViewModel() {

    private val _uiState = MutableStateFlow(EstadoPerfilUi())
    val uiState: StateFlow<EstadoPerfilUi> = _uiState.asStateFlow()

    fun alternarModoOscuro(activo: Boolean) {
        _uiState.update { it.copy(esModoOscuro = activo) }
    }
}
