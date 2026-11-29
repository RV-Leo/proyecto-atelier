package com.tecsup.atelier.ui.screens.carrito

import androidx.lifecycle.ViewModel
import com.tecsup.atelier.ui.modelo.CarritoManager
import com.tecsup.atelier.ui.modelo.ItemCarrito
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

class CarritoViewModel : ViewModel() {

    val itemsCarrito: StateFlow<List<ItemCarrito>> = CarritoManager.items

    private val _uiState = MutableStateFlow(EstadoCarritoUi())
    val uiState: StateFlow<EstadoCarritoUi> = _uiState.asStateFlow()

    fun actualizarCodigoCupon(codigo: String) {
        _uiState.update { it.copy(codigoCupon = codigo) }
    }

    fun aplicarCupon() {
        val codigo = _uiState.value.codigoCupon.trim()
        if (codigo.equals("ATELIER20", ignoreCase = true)) {
            _uiState.update {
                it.copy(
                    cuponAplicado = true,
                    porcentajeDescuento = 0.20,
                    mensajeCupon = "¡Cupón ATELIER20 aplicado (20% OFF)!"
                )
            }
        } else if (codigo.equals("VIP50", ignoreCase = true)) {
            _uiState.update {
                it.copy(
                    cuponAplicado = true,
                    porcentajeDescuento = 0.50,
                    mensajeCupon = "¡Cupón VIP50 aplicado (50% OFF)!"
                )
            }
        } else {
            _uiState.update {
                it.copy(
                    cuponAplicado = false,
                    porcentajeDescuento = 0.0,
                    mensajeCupon = "Cupón no válido."
                )
            }
        }
    }

    fun actualizarCantidadItem(item: ItemCarrito, nuevaCantidad: Int) {
        CarritoManager.actualizarCantidad(item, nuevaCantidad)
    }

    fun removerItem(item: ItemCarrito) {
        CarritoManager.removerItem(item)
    }

    fun vaciarCarrito() {
        CarritoManager.limpiarCarrito()
    }
}
