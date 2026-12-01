package com.tecsup.atelier.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tecsup.atelier.data.repository.AtelierRepository
import com.tecsup.atelier.data.repository.AtelierRepositoryImpl
import com.tecsup.atelier.model.Categoria
import com.tecsup.atelier.model.Producto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EstadoHomeUi(
val categorias: List<Categoria> = emptyList(),
val idCategoriaSeleccionada: String = "all",
val textoBusqueda: String = "",
val productos: List<Producto> = emptyList(),
val favoritosMap: Map<String, Boolean> = emptyMap(),
val cargando: Boolean = true,
val errorCatalogo: String? = null,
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

class HomeViewModel(
private val atelierRepository: AtelierRepository = AtelierRepositoryImpl()
) : ViewModel() {

    private val _uiState = MutableStateFlow(EstadoHomeUi())
    val uiState: StateFlow<EstadoHomeUi> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            try {
                val productos = atelierRepository.obtenerProductos().first()
                val categoriasRemotas = atelierRepository.obtenerCategorias().first()
                _uiState.update { estado ->
                    estado.copy(
                    productos = productos,
                    categorias = categoriasRemotas,
                    favoritosMap = productos.associate { it.id to it.esFavorito },
                    cargando = false,
                    errorCatalogo = null
                    )
                }
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                    productos = emptyList(),
                    categorias = emptyList(),
                    favoritosMap = emptyMap(),
                    cargando = false,
                    errorCatalogo = error.message ?: "No se pudo cargar el catálogo de Supabase."
                    )
                }
            }
        }
    }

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
        atelierRepository.agregarAlCarrito(producto, "M", 1)
        _uiState.update { it.copy(mensajeSnackbar = "Prenda añadida: ${producto.nombre}") }
    }

    fun limpiarMensajeSnackbar() {
        _uiState.update { it.copy(mensajeSnackbar = null) }
    }
}
