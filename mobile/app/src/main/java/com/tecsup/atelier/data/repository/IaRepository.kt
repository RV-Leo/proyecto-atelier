package com.tecsup.atelier.data.repository

import com.tecsup.atelier.data.remote.api.ServicioApiIa
import com.tecsup.atelier.data.remote.dto.ChatIaRequestDto
import com.tecsup.atelier.data.remote.dto.GenerarImagenIaRequestDto
import com.tecsup.atelier.data.remote.dto.ImagenIaResponseDto
import com.tecsup.atelier.data.remote.dto.MensajeIaDto
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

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
        Result.failure(exception.aErrorDeConexionIA())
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
        Result.failure(exception.aErrorDeConexionIA())
    }

    private fun Exception.aErrorDeConexionIA(): Exception {
        val detalle = generateSequence(this as Throwable?) { it.cause }
            .mapNotNull { it.message }
            .joinToString(" ")
            .lowercase()
        return when {
            this is UnknownHostException || "failed to connect" in detalle || "10.0.2.2:8080" in detalle ->
                IOException("No se puede conectar al servidor Atelier IA. Inicia backend\\iniciar_supabase.ps1 en tu PC y vuelve a enviar el mensaje.", this)
            this is SocketTimeoutException || "timeout" in detalle ->
                IOException("El servidor IA tardó demasiado en responder. Inténtalo de nuevo en unos segundos.", this)
            this is ConnectException ->
                IOException("No se pudo conectar con el servidor de Gemini. Verifica que el backend esté iniciado.", this)
            else -> this
        }
    }
}
