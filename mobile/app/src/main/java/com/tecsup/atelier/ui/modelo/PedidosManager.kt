package com.tecsup.atelier.ui.modelo

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.tecsup.atelier.model.ItemCarrito
import com.tecsup.atelier.model.Pedido
import com.tecsup.atelier.model.EventoEstadoPedido
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Historial local de pedidos reales creados desde el checkout de este dispositivo. */
object PedidosManager {
    private const val PREFS_NAME = "atelier_orders"
    private const val KEY_ORDERS = "orders_json"
    private val gson = Gson()
    private val _pedidos = MutableStateFlow<List<Pedido>>(emptyList())
    private var preferences: android.content.SharedPreferences? = null

    val pedidos: StateFlow<List<Pedido>> = _pedidos.asStateFlow()

    fun inicializar(context: Context) {
        synchronized(this) {
            if (preferences != null) return
            preferences = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val json = preferences?.getString(KEY_ORDERS, null)
            val type = object : TypeToken<List<Pedido>>() {}.type
            _pedidos.value = runCatching { json?.let { gson.fromJson<List<Pedido>>(it, type) } }
                .getOrNull()
                .orEmpty()
        }
    }

    fun crearDesdeCarrito(
        items: List<ItemCarrito>,
        total: Double,
        direccionEntrega: String = "",
        metodoPago: String = ""
    ): Pedido? {
        if (items.isEmpty()) return null

        val ahora = System.currentTimeMillis()
        val pedido = Pedido(
            id = "AT-${ahora.toString().takeLast(8)}",
            fecha = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(ahora)),
            resumenProductos = items.joinToString { "${it.cantidad}x ${it.producto.nombre}" },
            total = total,
            items = items.toList(),
            historial = listOf(EventoEstadoPedido("Recibido", fechaHoraActual())),
            direccionEntrega = direccionEntrega,
            metodoPago = metodoPago
        )
        _pedidos.update { listOf(pedido) + it }
        persistir()
        return pedido
    }

    fun actualizarEstadoPedido(idPedido: String, nuevoEstado: String, nuevoPaso: Int, colorHex: Long) {
        _pedidos.update { lista ->
            lista.map { pedido ->
                if (pedido.id == idPedido) pedido.copy(
                    estado = nuevoEstado,
                    pasoEstado = nuevoPaso,
                    colorEstadoHex = colorHex,
                    historial = pedido.historial + EventoEstadoPedido(nuevoEstado, fechaHoraActual())
                ) else pedido
            }
        }
        persistir()
    }

    private fun persistir() {
        val type = object : TypeToken<List<Pedido>>() {}.type
        preferences?.edit()?.putString(KEY_ORDERS, gson.toJson(_pedidos.value, type))?.apply()
    }

    private fun fechaHoraActual(): String =
        SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())
}
