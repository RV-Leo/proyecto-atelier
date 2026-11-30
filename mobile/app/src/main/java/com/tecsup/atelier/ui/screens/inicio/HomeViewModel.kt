package com.tecsup.atelier.ui.screens.inicio

import androidx.lifecycle.ViewModel
import com.tecsup.atelier.ui.modelo.CarritoManager
import com.tecsup.atelier.ui.modelo.Categoria
import com.tecsup.atelier.ui.modelo.DatosFake
import com.tecsup.atelier.ui.modelo.Producto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class EstadoHomeUi(
    val categorias: List<Categoria> = DatosFake.categorias,
    val idCategoriaSeleccionada: String = "all",
    val textoBusqueda: String = "",
    val productos: List<Producto> = DatosFake.productos,
    val favoritosMap: Map<String, Boolean> = DatosFake.productos.associate { it.id to it.esFavorito },
    val mensajeSnackbar: String? = null
) {
    val productosFiltrados: List<Producto>
        get() = productos.filter { producto ->
            val coincideCat = idCategoriaSeleccionada == "all" || producto.idCategoria == idCategoriaSeleccionada
            val coincideBusqueda = textoBusqueda.isBlank() ||
                    producto.nombre.contains(textoBusqueda, ignoreCase = true) ||
                    producto.nombreCategoria.contains(textoBusqueda, ignoreCase = true)
            coincideCat && coincideBusqueda
        }
}

class HomeViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(EstadoHomeUi())
    val uiState: StateFlow<EstadoHomeUi> = _uiState.asStateFlow()

    fun seleccionarCategoria(idCategoria: String) {
        _uiState.update { it.copy(idCategoriaSeleccionada = idCategoria) }
    }

    fun actualizarBusqueda(query: String) {
        _uiState.update { it.copy(textoBusqueda = query) }
    }

    fun alternarFavorito(idProducto: String) {
        _uiState.update { estado ->
            val mapaActual = estado.favoritosMap.toMutableMap()
            val estadoFavPrevio = mapaActual[idProducto] ?: false
            mapaActual[idProducto] = !estadoFavPrevio
            estado.copy(favoritosMap = mapaActual)
        }
    }

    fun agregarAlCarrito(producto: Producto) {
        CarritoManager.agregarProducto(producto)
        _uiState.update { it.copy(mensajeSnackbar = "Prenda añadida: ${producto.nombre}") }
    }

    fun limpiarMensajeSnackbar() {
        _uiState.update { it.copy(mensajeSnackbar = null) }
    }
}
