package com.tecsup.atelier.data.remote.dto

import com.google.gson.annotations.SerializedName

data class ChatIaRequestDto(
@SerializedName("messages") val mensajes: List<MensajeIaDto>
)

data class ChatIaResponseDto(
@SerializedName("respuesta") val respuesta: String? = null,
@SerializedName("agente") val agente: String? = null,
@SerializedName("estado") val estado: String? = null
)

data class GenerarImagenIaRequestDto(
@SerializedName("prompt") val prompt: String,
@SerializedName("cantidad") val cantidad: Int = 1
)

data class ImagenIaResponseDto(
@SerializedName("imagenUrl") val imagenUrl: String,
@SerializedName("promptUsado") val promptUsado: String? = null
)

data class MensajeIaDto(
@SerializedName("role") val rol: String,
@SerializedName("content") val contenido: String
)
