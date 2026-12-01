package com.tecsup.atelier.data.remote.api

import com.tecsup.atelier.data.remote.dto.ChatIaRequestDto
import com.tecsup.atelier.data.remote.dto.ChatIaResponseDto
import com.tecsup.atelier.data.remote.dto.GenerarImagenIaRequestDto
import com.tecsup.atelier.data.remote.dto.ImagenIaResponseDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST

interface ServicioApiIa {
    @POST("api/v1/ia/chat")
    suspend fun generarRespuestaIa(@Body solicitud: ChatIaRequestDto): Response<ChatIaResponseDto>

    @POST("api/v1/ia/images/generations")
    suspend fun generarImagenIa(@Body solicitud: GenerarImagenIaRequestDto): Response<List<ImagenIaResponseDto>>
}
