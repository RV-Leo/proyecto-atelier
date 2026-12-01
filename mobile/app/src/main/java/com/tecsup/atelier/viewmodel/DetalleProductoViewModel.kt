package com.tecsup.atelier.viewmodel

import androidx.lifecycle.ViewModel
import com.tecsup.atelier.data.repository.AtelierRepository
import com.tecsup.atelier.data.repository.AtelierRepositoryImpl
import com.tecsup.atelier.model.Producto
import com.tecsup.atelier.model.VarianteColor
import com.tecsup.atelier.ui.modelo.FavoritosManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class EstadoDetalleUi(
val producto: Producto? = null,
val esFavorito: Boolean = false,
val tallaSeleccionada: String = "M",
val colorSeleccionadoIndice: Int = 0,
val anguloFotoIndice: Int = 0,
val cantidad: Int = 1,
val mostrandoExitoAgregado: Boolean = false
) {
    val varianteColorActual: VarianteColor?
    get() = producto?.variantesColor?.getOrNull(colorSeleccionadoIndice)
}

class DetalleProductoViewModel(
private val atelierRepository: AtelierRepository = AtelierRepositoryImpl()
) : ViewModel() {

    private val _uiState = MutableStateFlow(EstadoDetalleUi())
    val uiState: StateFlow<EstadoDetalleUi> = _uiState.asStateFlow()

    fun inicializarProducto(producto: Producto) {
        _uiState.update {
            it.copy(
            producto = producto,
            esFavorito = FavoritosManager.esFavorito(producto.id),
            tallaSeleccionada = "M",
            colorSeleccionadoIndice = 0,
            anguloFotoIndice = 0,
            cantidad = 1,
            mostrandoExitoAgregado = false
            )
        }
    }

    fun alternarFavorito() {
        val producto = _uiState.value.producto ?: return
        val ahora = FavoritosManager.alternar(producto)
        _uiState.update { it.copy(esFavorito = ahora) }
    }

    fun seleccionarTalla(talla: String) {
        _uiState.update { it.copy(tallaSeleccionada = talla) }
    }

    fun seleccionarColor(indice: Int) {
        _uiState.update { it.copy(colorSeleccionadoIndice = indice) }
    }

    fun cambiarAnguloFoto(indice: Int) {
        _uiState.update { it.copy(anguloFotoIndice = indice) }
    }

    fun incrementarCantidad() {
        _uiState.update { it.copy(cantidad = it.cantidad + 1) }
    }

    fun decrementarCantidad() {
        _uiState.update { if (it.cantidad > 1) it.copy(cantidad = it.cantidad - 1) else it }
    }

    fun agregarAlCarrito(alCompletar: () -> Unit) {
        val estadoActual = _uiState.value
        estadoActual.producto?.let { prod ->
            atelierRepository.agregarAlCarrito(prod, estadoActual.tallaSeleccionada, estadoActual.cantidad)
            _uiState.update { it.copy(mostrandoExitoAgregado = true) }
            alCompletar()
        }
    }
}
