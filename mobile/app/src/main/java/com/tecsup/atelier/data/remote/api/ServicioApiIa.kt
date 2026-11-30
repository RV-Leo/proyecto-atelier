package com.tecsup.atelier.data.remote.api

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST

/** Contrato Retrofit para el chat IA del backend Atelier. */
interface ServicioApiIa {
    @POST("api/v1/ia/chat")
    suspend fun conversar(@Body solicitud: ChatIaRequest): Response<ChatIaResponse>
}

data class ChatIaRequest(
    val messages: List<Mensaje>,
    val contexto: String? = null
) {
    data class Mensaje(
        val role: String,
        val content: String
    )
}

data class ChatIaResponse(
    val respuesta: String?,
    val agente: String?,
    val estado: String?
)