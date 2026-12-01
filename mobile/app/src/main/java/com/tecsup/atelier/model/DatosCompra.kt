package com.tecsup.atelier.model

data class DireccionEnvio(
    val id: String,
    val alias: String,
    val destinatario: String,
    val telefono: String,
    val direccion: String,
    val distrito: String,
    val ciudad: String,
    val referencia: String = "",
    val esPrincipal: Boolean = false
) {
    fun resumen(): String = "$direccion, $distrito, $ciudad"
}

enum class TipoPago { TARJETA, YAPE_PLIN, CONTRAENTREGA }

/** Solo se guardan datos no sensibles: nunca el número completo de la tarjeta ni el CVV. */
data class MetodoPago(
    val id: String,
    val tipo: TipoPago,
    val titulo: String,
    val detalle: String,
    val titular: String = "",
    val vence: String = "",
    val esPrincipal: Boolean = false
) {
    companion object {
        val CONTRAENTREGA = MetodoPago(
            id = "contraentrega",
            tipo = TipoPago.CONTRAENTREGA,
            titulo = "Pago contraentrega",
            detalle = "Paga en efectivo al recibir tu pedido"
        )
    }
}
