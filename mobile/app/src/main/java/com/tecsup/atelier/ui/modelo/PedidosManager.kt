package com.tecsup.atelier.ui.modelo

import com.tecsup.atelier.model.ItemCarrito
import com.tecsup.atelier.model.Pedido
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Mantiene los pedidos creados durante la sesión actual de la aplicación. */
object PedidosManager {
    private val _pedidos = MutableStateFlow<List<Pedido>>(
    listOf(
    Pedido(
    id = "AT-98402910",
    fecha = "02/03/2025",
    resumenProductos = "1x Blazer de Lana Merino - Marfil",
    total = 389.0,
    estado = "Recibido",
    pasoEstado = 1,
    colorEstadoHex = 0xFFC5A059
    ),
    Pedido(
    id = "AT-84729104",
    fecha = "01/03/2025",
    resumenProductos = "2x Pantalón Sastre Corte Italiano - Índigo",
    total = 558.0,
    estado = "En preparación",
    pasoEstado = 2,
    colorEstadoHex = 0xFF3B82F6
    ),
    Pedido(
    id = "AT-73928102",
    fecha = "28/02/2025",
    resumenProductos = "1x Abrigo de Alpaca Andina Premium",
    total = 899.0,
    estado = "En camino",
    pasoEstado = 3,
    colorEstadoHex = 0xFF8B5CF6
    )
    )
    )
    val pedidos: StateFlow<List<Pedido>> = _pedidos.asStateFlow()

    fun crearDesdeCarrito(items: List<ItemCarrito>, total: Double): Pedido? {
        if (items.isEmpty()) return null

        val ahora = System.currentTimeMillis()
        val pedido = Pedido(
        id = "AT-${ahora.toString().takeLast(8)}",
        fecha = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(ahora)),
        resumenProductos = items.joinToString { "${it.cantidad}x ${it.producto.nombre}" },
        total = total
        )
        _pedidos.update { listOf(pedido) + it }
        return pedido
    }

    fun actualizarEstadoPedido(idPedido: String, nuevoEstado: String, nuevoPaso: Int, colorHex: Long) {
        _pedidos.update { lista ->
            lista.map { p ->
                if (p.id == idPedido) {
                    p.copy(
                    estado = nuevoEstado,
                    pasoEstado = nuevoPaso,
                    colorEstadoHex = colorHex
                    )
                } else {
                    p
                }
            }
        }
    }
}
