package com.tecsup.atelier.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tecsup.atelier.model.Pedido
import com.tecsup.atelier.ui.modelo.PedidosManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EstadoOrdersUi(
val filtroSeleccionado: String = "Todos",
val filtros: List<String> = listOf("Todos", "Recibidos", "En preparación", "En camino", "Entregados", "Cancelados"),
val pedidos: List<Pedido> = emptyList()
) {
    val pedidosFiltrados: List<Pedido>
    get() = if (filtroSeleccionado == "Todos") {
        pedidos
    } else {
        pedidos.filter { it.estado.equals(filtroSeleccionado.removeSuffix("s"), ignoreCase = true) }
    }
}

class OrdersViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(EstadoOrdersUi())
    val uiState: StateFlow<EstadoOrdersUi> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            PedidosManager.pedidos.collect { pedidos ->
                _uiState.update { it.copy(pedidos = pedidos) }
            }
        }
    }

    fun seleccionarFiltro(filtro: String) {
        _uiState.update { it.copy(filtroSeleccionado = filtro) }
    }
}
