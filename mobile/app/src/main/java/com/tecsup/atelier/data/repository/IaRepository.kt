package com.tecsup.atelier.data.repository

import com.tecsup.atelier.BuildConfig
import com.tecsup.atelier.data.remote.api.ServicioApiIa
import com.tecsup.atelier.data.remote.dto.ChatIaRequestDto
import com.tecsup.atelier.data.remote.dto.GeminiContentDto
import com.tecsup.atelier.data.remote.dto.GeminiDirectRequestDto
import com.tecsup.atelier.data.remote.dto.GeminiPartDto
import com.tecsup.atelier.data.remote.dto.ImagenIaResponseDto
import com.tecsup.atelier.data.remote.dto.MensajeIaDto
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.URLEncoder
import java.net.UnknownHostException

interface IaRepository {
    suspend fun consultarIa(prompt: String, historialMensajes: List<MensajeIaDto> = emptyList()): Result<String>
    suspend fun generarImagen(prompt: String): Result<ImagenIaResponseDto>
}

private val MODELOS_GEMINI = listOf("gemini-3-flash-preview", "gemini-flash-latest", "gemini-3.1-flash-lite")
private fun urlModelo(modelo: String) = "https://generativelanguage.googleapis.com/v1beta/models/$modelo:generateContent"

class IaRepositoryImpl(private val servicioApiIa: ServicioApiIa) : IaRepository {
    override suspend fun consultarIa(
        prompt: String,
        historialMensajes: List<MensajeIaDto>
    ): Result<String> = try {
        val geminiApiKey = BuildConfig.GEMINI_API_KEY.trim()

        if (geminiApiKey.isNotBlank()) {
            val promptEstilo = "Eres el estilista de moda de Atelier (Boutique de alta costura peruana y algodón Pima). Responde en español, amable y elegante, en máximo 100 palabras, en texto plano sin markdown (sin asteriscos ni #). Consulta: $prompt"

            val contents = mutableListOf<GeminiContentDto>()

            // Filtrar historial para garantizar que 'contents' comience estrictamente con rol 'user' y alterne roles
            val historialFiltrado = historialMensajes.dropWhile { it.rol != "user" }
            var ultimoRol = ""

            for (msg in historialFiltrado) {
                val rolGemini = if (msg.rol == "user") "user" else "model"
                if (rolGemini != ultimoRol) {
                    contents.add(GeminiContentDto(role = rolGemini, parts = listOf(GeminiPartDto(msg.contenido))))
                    ultimoRol = rolGemini
                }
            }

            if (contents.isEmpty() || contents.lastOrNull()?.role != "user") {
                contents.add(GeminiContentDto(role = "user", parts = listOf(GeminiPartDto(promptEstilo))))
            }

            // Si un modelo está saturado, no existe o se cuelga (timeout), se prueba el siguiente.
            var response: retrofit2.Response<com.tecsup.atelier.data.remote.dto.GeminiDirectResponseDto>? = null
            var ultimoError: Exception? = null
            for (modelo in MODELOS_GEMINI) {
                try {
                    val intento = servicioApiIa.consultarGeminiDirecto(urlModelo(modelo), geminiApiKey, GeminiDirectRequestDto(contents))
                    response = intento
                    if (intento.isSuccessful || intento.code() == 401 || intento.code() == 403) break
                } catch (e: IOException) {
                    ultimoError = e
                }
            }
            if (response == null) throw (ultimoError ?: IOException("Gemini no respondió."))

            if (!response.isSuccessful) {
                val errBody = response.errorBody()?.string()
                val msgError = when {
                    response.code() == 400 && errBody?.contains("API_KEY_INVALID") == true ->
                        "Clave de Google Gemini inválida. Verifica tu GEMINI_API_KEY en local.properties."
                    response.code() == 400 ->
                        "La clave API o el formato enviado a Google Gemini no es válido (HTTP 400). Verifica tu clave en local.properties."
                    response.code() == 403 ->
                        "Acceso denegado en Google Gemini API. Verifica los permisos de tu API Key."
                    response.code() == 503 || response.code() == 429 ->
                        "Gemini está saturado en este momento. Inténtalo de nuevo en unos segundos."
                    else ->
                        "Google Gemini API devolvió error HTTP ${response.code()}: ${errBody?.take(200)}"
                }
                Result.failure(IOException(msgError))
            } else {
                val texto = response.body()?.candidates?.firstOrNull()?.content?.parts?.mapNotNull { it.text }?.joinToString("")
                if (texto.isNullOrBlank()) {
                    Result.failure(IOException("Google Gemini no devolvió respuesta."))
                } else {
                    Result.success(texto)
                }
            }
        } else {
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
        }
    } catch (exception: Exception) {
        Result.failure(exception.aErrorDeConexionIA())
    }

    override suspend fun generarImagen(prompt: String): Result<ImagenIaResponseDto> = try {
        val pollinationsKey = BuildConfig.POLLINATIONS_API_KEY.trim().ifBlank { BuildConfig.IMAGE_GENERATION_API_KEY.trim() }
        val promptNormalizado = prompt.trim()
        val encodedPrompt = URLEncoder.encode("Fashion haute couture design sketch of $promptNormalizado, atelier studio, high quality", "UTF-8")
        val seed = (System.currentTimeMillis() % 100000).toString()
        val keyParam = if (pollinationsKey.isNotBlank()) "&key=$pollinationsKey" else ""
        val urlDirecta = "https://image.pollinations.ai/prompt/$encodedPrompt?width=800&height=800&nologo=true&seed=$seed$keyParam"

        Result.success(ImagenIaResponseDto(imagenUrl = urlDirecta, promptUsado = promptNormalizado))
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
                IOException("Configura las claves en local.properties o verifica tu conexión a Internet.", this)
            this is SocketTimeoutException || "timeout" in detalle ->
                IOException("El servicio de Gemini o generación de imágenes tardó demasiado en responder.", this)
            this is ConnectException ->
                IOException("No se pudo conectar con el servicio de IA.", this)
            else -> this
        }
    }
}
