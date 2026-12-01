package com.tecsup.atelier.model

data class Pedido(
val id: String,
val fecha: String,
val resumenProductos: String,
val total: Double,
val estado: String = "Recibido",
val pasoEstado: Int = 1,
val colorEstadoHex: Long = 0xFFC5A059,
val items: List<ItemCarrito> = emptyList(),
val historial: List<EventoEstadoPedido> = emptyList(),
val direccionEntrega: String = "",
val metodoPago: String = ""
)

data class EventoEstadoPedido(
val estado: String,
val fechaHora: String
)
