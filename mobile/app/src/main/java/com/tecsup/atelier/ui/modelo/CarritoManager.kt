package com.tecsup.atelier.ui.modelo

import com.tecsup.atelier.data.repository.CarritoCompartido
import com.tecsup.atelier.model.ItemCarrito
import com.tecsup.atelier.model.Producto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

object CarritoManager {
    val items: StateFlow<List<ItemCarrito>> = CarritoCompartido.items

    fun agregarProducto(producto: Producto, talla: String = "M", cantidad: Int = 1) {
        CarritoCompartido.agregarProducto(producto, talla, cantidad)
    }

    fun removerItem(item: ItemCarrito) {
        CarritoCompartido.removerItem(item)
    }

    fun actualizarCantidad(item: ItemCarrito, nuevaCantidad: Int) {
        CarritoCompartido.actualizarCantidad(item, nuevaCantidad)
    }

    fun limpiarCarrito() {
        CarritoCompartido.limpiarCarrito()
    }

    fun obtenerSubtotal(): Double {
        return CarritoCompartido.obtenerSubtotal()
    }

    fun obtenerEnvio(): Double {
        return CarritoCompartido.obtenerEnvio()
    }

    fun obtenerTotal(): Double {
        return CarritoCompartido.obtenerTotal()
    }
}
