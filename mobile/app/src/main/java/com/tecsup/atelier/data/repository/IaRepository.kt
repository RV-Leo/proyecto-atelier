package com.tecsup.atelier.data.repository

import com.tecsup.atelier.data.remote.api.ServicioApiIa
import com.tecsup.atelier.data.remote.dto.ChatIaRequestDto
import com.tecsup.atelier.data.remote.dto.GenerarImagenIaRequestDto
import com.tecsup.atelier.data.remote.dto.ImagenIaResponseDto
import com.tecsup.atelier.data.remote.dto.MensajeIaDto
import java.io.IOException

interface IaRepository {
    suspend fun consultarIa(prompt: String, historialMensajes: List<MensajeIaDto> = emptyList()): Result<String>
    suspend fun generarImagen(prompt: String): Result<ImagenIaResponseDto>
}

class IaRepositoryImpl(private val servicioApiIa: ServicioApiIa) : IaRepository {
    override suspend fun consultarIa(
    prompt: String,
    historialMensajes: List<MensajeIaDto>
    ): Result<String> = try {
        val mensajes = historialMensajes.toMutableList()
        if (mensajes.lastOrNull()?.rol != "user" || mensajes.lastOrNull()?.contenido != prompt) {
            mensajes += MensajeIaDto(rol = "user", contenido = prompt)
        }
        val response = servicioApiIa.generarRespuestaIa(ChatIaRequestDto(mensajes.takeLast(20)))
        if (!response.isSuccessful) {
            Result.failure(IOException("El backend Atelier respondió HTTP ${response.code()} al consultar Gemini."))
        } else {
            val texto = response.body()?.respuesta?.takeIf(String::isNotBlank)
            if (texto == null) Result.failure(IOException("El backend no devolvió texto de Gemini."))
            else Result.success(texto)
        }
    } catch (exception: Exception) {
        Result.failure(exception)
    }

    override suspend fun generarImagen(prompt: String): Result<ImagenIaResponseDto> = try {
        val response = servicioApiIa.generarImagenIa(GenerarImagenIaRequestDto(prompt = prompt.trim()))
        if (!response.isSuccessful) {
            Result.failure(IOException("El backend Atelier respondió HTTP ${response.code()} al consultar Pollinations."))
        } else {
            val image = response.body()?.firstOrNull()
            if (image == null) Result.failure(IOException("El backend no devolvió una imagen de Pollinations."))
            else Result.success(image)
        }
    } catch (exception: Exception) {
        Result.failure(exception)
    }
}
