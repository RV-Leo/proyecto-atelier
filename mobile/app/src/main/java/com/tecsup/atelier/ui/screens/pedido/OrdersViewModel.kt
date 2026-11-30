package com.tecsup.atelier.ui.screens.pedido

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class EstadoOrdersUi(
    val filtroSeleccionado: String = "Todos",
    val filtros: List<String> = listOf("Todos", "En camino", "Entregados"),
    val pedidos: List<ItemPedido> = pedidosEjemplo
) {
    val pedidosFiltrados: List<ItemPedido>
        get() = if (filtroSeleccionado == "Todos") {
            pedidos
        } else {
            pedidos.filter { it.estado.equals(filtroSeleccionado, ignoreCase = true) }
        }
}

class OrdersViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(EstadoOrdersUi())
    val uiState: StateFlow<EstadoOrdersUi> = _uiState.asStateFlow()

    fun seleccionarFiltro(filtro: String) {
        _uiState.update { it.copy(filtroSeleccionado = filtro) }
    }
}
