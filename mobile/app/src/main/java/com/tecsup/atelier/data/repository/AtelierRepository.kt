package com.tecsup.atelier.data.repository

import com.tecsup.atelier.model.Categoria
import com.tecsup.atelier.model.ItemCarrito
import com.tecsup.atelier.model.Producto
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flow

interface AtelierRepository {
    fun obtenerProductos(): Flow<List<Producto>>
    fun obtenerCategorias(): Flow<List<Categoria>>
    fun obtenerProductoPorId(id: String): Flow<Producto?>

    val itemsCarrito: StateFlow<List<ItemCarrito>>
    fun agregarAlCarrito(producto: Producto, talla: String, cantidad: Int)
    fun removerDelCarrito(item: ItemCarrito)
    fun actualizarCantidadCarrito(item: ItemCarrito, nuevaCantidad: Int)
    fun limpiarCarrito()
}

class AtelierRepositoryImpl(
private val productoRepository: ProductoRepository = ProductoRepositoryImpl(),
private val carritoRepository: CarritoRepository = CarritoCompartido
) : AtelierRepository {

    override fun obtenerProductos(): Flow<List<Producto>> = productoRepository.obtenerProductos()
    override fun obtenerCategorias(): Flow<List<Categoria>> = productoRepository.obtenerCategorias()
    override fun obtenerProductoPorId(id: String): Flow<Producto?> = productoRepository.obtenerProductoPorId(id)

    override val itemsCarrito: StateFlow<List<ItemCarrito>> = carritoRepository.items

    override fun agregarAlCarrito(producto: Producto, talla: String, cantidad: Int) {
        carritoRepository.agregarProducto(producto, talla, cantidad)
    }

    override fun removerDelCarrito(item: ItemCarrito) {
        carritoRepository.removerItem(item)
    }

    override fun actualizarCantidadCarrito(item: ItemCarrito, nuevaCantidad: Int) {
        carritoRepository.actualizarCantidad(item, nuevaCantidad)
    }

    override fun limpiarCarrito() {
        carritoRepository.limpiarCarrito()
    }
}
