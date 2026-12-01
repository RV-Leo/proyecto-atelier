package com.tecsup.atelier.data.remote.api

import com.tecsup.atelier.data.remote.dto.ChatIaRequestDto
import com.tecsup.atelier.data.remote.dto.ChatIaResponseDto
import com.tecsup.atelier.data.remote.dto.GeminiDirectRequestDto
import com.tecsup.atelier.data.remote.dto.GeminiDirectResponseDto
import com.tecsup.atelier.data.remote.dto.GenerarImagenIaRequestDto
import com.tecsup.atelier.data.remote.dto.ImagenIaResponseDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Query
import retrofit2.http.Url

interface ServicioApiIa {
    @POST("api/v1/ia/chat")
    suspend fun generarRespuestaIa(@Body solicitud: ChatIaRequestDto): Response<ChatIaResponseDto>

    @POST
    suspend fun consultarGeminiDirecto(
        @Url url: String,
        @Query("key") apiKey: String,
        @Body solicitud: GeminiDirectRequestDto
    ): Response<GeminiDirectResponseDto>

    @POST("api/v1/ia/images/generations")
    suspend fun generarImagenIa(@Body solicitud: GenerarImagenIaRequestDto): Response<List<ImagenIaResponseDto>>
}
