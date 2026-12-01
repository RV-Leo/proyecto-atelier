package com.tecsup.atelier.data.repository

import com.tecsup.atelier.model.ItemCarrito
import com.tecsup.atelier.model.Producto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

interface CarritoRepository {
    val items: StateFlow<List<ItemCarrito>>
    fun agregarProducto(producto: Producto, talla: String, cantidad: Int)
    fun removerItem(item: ItemCarrito)
    fun actualizarCantidad(item: ItemCarrito, nuevaCantidad: Int)
    fun limpiarCarrito()
    fun obtenerSubtotal(): Double
    fun obtenerEnvio(): Double
    fun obtenerTotal(): Double
}

class CarritoRepositoryImpl : CarritoRepository {
    private val _items = MutableStateFlow<List<ItemCarrito>>(emptyList())
    override val items: StateFlow<List<ItemCarrito>> = _items.asStateFlow()

    override fun agregarProducto(producto: Producto, talla: String, cantidad: Int) {
        _items.update { lista ->
            val existente = lista.find { it.producto.id == producto.id && it.talla == talla }
            if (existente != null) {
                lista.map {
                    if (it.producto.id == producto.id && it.talla == talla) {
                        it.copy(cantidad = it.cantidad + cantidad)
                    } else it
                }
            } else {
                lista + ItemCarrito(producto, talla, cantidad)
            }
        }
    }

    override fun removerItem(item: ItemCarrito) {
        _items.update { lista ->
            lista.filterNot { it.producto.id == item.producto.id && it.talla == item.talla }
        }
    }

    override fun actualizarCantidad(item: ItemCarrito, nuevaCantidad: Int) {
        if (nuevaCantidad <= 0) {
            removerItem(item)
            return
        }
        _items.update { lista ->
            lista.map {
                if (it.producto.id == item.producto.id && it.talla == item.talla) {
                    it.copy(cantidad = nuevaCantidad)
                } else it
            }
        }
    }

    override fun limpiarCarrito() {
        _items.update { emptyList() }
    }

    override fun obtenerSubtotal(): Double {
        return _items.value.sumOf { it.producto.precio * it.cantidad }
    }

    override fun obtenerEnvio(): Double {
        return if (obtenerSubtotal() > 150.0 || _items.value.isEmpty()) 0.0 else 15.0
    }

    override fun obtenerTotal(): Double {
        return obtenerSubtotal() + obtenerEnvio()
    }
}

/** Una sola bolsa compartida por Inicio, detalle, carrito y checkout. */
object CarritoCompartido : CarritoRepository by CarritoRepositoryImpl()
