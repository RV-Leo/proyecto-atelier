package com.tecsup.atelier.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tecsup.atelier.BuildConfig
import com.tecsup.atelier.data.network.ClienteApiIa
import com.tecsup.atelier.data.remote.dto.MensajeIaDto
import com.tecsup.atelier.data.repository.IaRepository
import com.tecsup.atelier.data.repository.IaRepositoryImpl
import com.tecsup.atelier.ui.screens.ia.MensajeChat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EstadoIaUi(
val cargando: Boolean = false,
val creandoImagen: Boolean = false,
val errorMensaje: String? = null,
val mensajes: List<MensajeChat> = listOf(
MensajeChat(
remitente = "Atelier AI",
texto = "Hola. Soy tu estilista e ilustrador de moda. Puedo recomendar outfits o ayudarte a crear un boceto.",
esUsuario = false
)
)
)

class AsistenteIaViewModel(
private val iaRepository: IaRepository = IaRepositoryImpl(ClienteApiIa.servicio)
) : ViewModel() {
    private val _uiState = MutableStateFlow(EstadoIaUi())
    val uiState: StateFlow<EstadoIaUi> = _uiState.asStateFlow()

    fun enviarConsulta(promptTexto: String, crearImagen: Boolean = false) {
        if (promptTexto.isBlank() || _uiState.value.cargando) return

        val mensajeUsuario = MensajeChat("Usuario", promptTexto, true)
        _uiState.update {
            it.copy(
                cargando = true,
                creandoImagen = crearImagen,
                errorMensaje = null,
                mensajes = it.mensajes + mensajeUsuario
            )
        }

        viewModelScope.launch {
            if (crearImagen) {
                iaRepository.generarImagen(promptTexto).onSuccess { imagen ->
                    val url = if (imagen.imagenUrl.startsWith("http")) imagen.imagenUrl
                    else BuildConfig.ATELIER_API_BASE_URL.trimEnd('/') + "/" + imagen.imagenUrl.trimStart('/')
                    agregarRespuesta(
                    MensajeChat("Atelier AI", "Boceto generado con Pollinations para: $promptTexto", false, imagenGeneradaUrl = url)
                    )
                }.onFailure { exception ->
                    _uiState.update {
                        it.copy(
                        cargando = false,
                        creandoImagen = false,
                        errorMensaje = exception.message,
                        mensajes = it.mensajes + MensajeChat(
                        "Atelier AI",
                        exception.message ?: "No se pudo generar el boceto. Revisa la conexión con el backend.",
                        false
                        )
                        )
                    }
                }
            } else {
                val historial = _uiState.value.mensajes.map {
                    MensajeIaDto(
                    rol = if (it.esUsuario) "user" else "assistant",
                    contenido = it.texto
                    )
                }
                iaRepository.consultarIa(promptTexto, historial).onSuccess { respuesta ->
                    agregarRespuesta(MensajeChat("Atelier AI", respuesta, false))
                }.onFailure { exception ->
                    _uiState.update {
                        it.copy(
                        cargando = false,
                        creandoImagen = false,
                        errorMensaje = exception.message,
                        mensajes = it.mensajes + MensajeChat(
                        "Atelier AI",
                        exception.message ?: "No se pudo conectar con Gemini. Revisa el backend Atelier.",
                        false
                        )
                        )
                    }
                }
            }
        }
    }

    private fun agregarRespuesta(mensaje: MensajeChat) {
        _uiState.update {
            it.copy(cargando = false, creandoImagen = false, mensajes = it.mensajes + mensaje)
        }
    }

    fun limpiarError() {
        _uiState.update { it.copy(errorMensaje = null) }
    }
}
