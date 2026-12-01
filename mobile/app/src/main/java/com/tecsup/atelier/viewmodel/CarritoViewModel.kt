package com.tecsup.atelier.viewmodel

import androidx.lifecycle.ViewModel
import com.tecsup.atelier.data.repository.AtelierRepository
import com.tecsup.atelier.data.repository.AtelierRepositoryImpl
import com.tecsup.atelier.model.ItemCarrito
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class EstadoCarritoUi(
val codigoCupon: String = "",
val cuponAplicado: Boolean = false,
val porcentajeDescuento: Double = 0.0,
val mensajeCupon: String? = null
)

class CarritoViewModel(
private val atelierRepository: AtelierRepository = AtelierRepositoryImpl()
) : ViewModel() {

    val itemsCarrito: StateFlow<List<ItemCarrito>> = atelierRepository.itemsCarrito

    private val _uiState = MutableStateFlow(EstadoCarritoUi())
    val uiState: StateFlow<EstadoCarritoUi> = _uiState.asStateFlow()

    fun actualizarCodigoCupon(codigo: String) {
        _uiState.update { it.copy(codigoCupon = codigo) }
    }

    fun aplicarCupon() {
        _uiState.update {
            it.copy(
            cuponAplicado = false,
            porcentajeDescuento = 0.0,
            mensajeCupon = "La validación de cupones aún no está disponible."
            )
        }
    }

    fun actualizarCantidadItem(item: ItemCarrito, nuevaCantidad: Int) {
        atelierRepository.actualizarCantidadCarrito(item, nuevaCantidad)
    }

    fun removerItem(item: ItemCarrito) {
        atelierRepository.removerDelCarrito(item)
    }

    fun vaciarCarrito() {
        atelierRepository.limpiarCarrito()
    }
}
