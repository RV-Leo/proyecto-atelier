package com.tecsup.atelier.model

data class Pedido(
val id: String,
val fecha: String,
val resumenProductos: String,
val total: Double,
val estado: String = "Recibido",
val pasoEstado: Int = 1,
val colorEstadoHex: Long = 0xFFC5A059
)
