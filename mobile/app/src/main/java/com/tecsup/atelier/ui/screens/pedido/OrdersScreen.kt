package com.tecsup.atelier.ui.screens.pedido

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tecsup.atelier.R
import com.tecsup.atelier.ui.components.ImagenPrendaFashion
import com.tecsup.atelier.ui.modelo.DatosFake
import com.tecsup.atelier.ui.theme.AtelierTheme

data class ItemPedido(
    val idPedido: String,
    val fecha: String,
    val resumenProductos: String,
    val montoTotal: Double,
    val estado: String,
    val pasoEstado: Int, // 1: Confirmado, 2: Preparando, 3: En camino, 4: Entregado
    val colorEstadoHex: Long,
    val idProductoPrenda: String = "1"
)

val pedidosEjemplo = listOf(
    ItemPedido(
        idPedido = "#AT-8492",
        fecha = "24 de Mayo, 2026",
        resumenProductos = "1x Polo Pima Executive, 1x Pantalón Denim Slim",
        montoTotal = 229.80,
        estado = "En camino",
        pasoEstado = 3,
        colorEstadoHex = 0xFF1976D2,
        idProductoPrenda = "1"
    ),
    ItemPedido(
        idPedido = "#AT-7120",
        fecha = "10 de Mayo, 2026",
        resumenProductos = "1x Casaca Denim Heavyweight Indigo",
        montoTotal = 219.90,
        estado = "Entregado",
        pasoEstado = 4,
        colorEstadoHex = 0xFF388E3C,
        idProductoPrenda = "3"
    ),
    ItemPedido(
        idPedido = "#AT-6501",
        fecha = "28 de Abril, 2026",
        resumenProductos = "1x Saco Blazer Structured Ivory",
        montoTotal = 289.90,
        estado = "Entregado",
        pasoEstado = 4,
        colorEstadoHex = 0xFF388E3C,
        idProductoPrenda = "4"
    )
)

@Composable
fun OrdersScreen(
    modifier: Modifier = Modifier,
    viewModel: OrdersViewModel = viewModel(),
    alSeleccionarRastrear: (String) -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Mis Pedidos",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Rastrea tus compras textiles y envíos",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.size(42.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(R.drawable.ic_orders),
                        contentDescription = "Pedidos",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Pestañas de Filtro
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(bottom = 14.dp)
        ) {
            items(uiState.filtros) { filtro ->
                val esActivo = filtro == uiState.filtroSeleccionado
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (esActivo) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .clickable { viewModel.seleccionarFiltro(filtro) }
                ) {
                    Text(
                        text = filtro,
                        color = if (esActivo) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                        fontWeight = if (esActivo) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }
        }

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(bottom = 90.dp)
        ) {
            items(uiState.pedidosFiltrados, key = { it.idPedido }) { pedido ->
                TarjetaPedidoPro(
                    pedido = pedido,
                    alRastrear = { alSeleccionarRastrear(pedido.idPedido) }
                )
            }
        }
    }
}

@Composable
private fun TarjetaPedidoPro(
    pedido: ItemPedido,
    alRastrear: () -> Unit
) {
    val productoMuestra = DatosFake.productos.firstOrNull { it.id == pedido.idProductoPrenda } ?: DatosFake.productos.first()

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(Color(pedido.colorEstadoHex))
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = pedido.idPedido,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                Surface(
                    color = Color(pedido.colorEstadoHex).copy(alpha = 0.12f),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Text(
                        text = pedido.estado,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(pedido.colorEstadoHex),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = pedido.fecha,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Timeline de Estado
            BarraProgresoOndeadaEstadoPedido(pasoActual = pedido.pasoEstado)

            Spacer(modifier = Modifier.height(14.dp))

            // Fotografía Real de Prenda Comprada (Sin bloques planos)
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(12.dp))
                ) {
                    ImagenPrendaFashion(
                        producto = productoMuestra,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = pedido.resumenProductos,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                    Text(
                        text = "Total: S/ ${"%.2f".format(pedido.montoTotal)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Volver a Comprar", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = alRastrear,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Rastrear", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun BarraProgresoOndeadaEstadoPedido(pasoActual: Int) {
    val pasos = listOf("Confirmado", "Preparando", "En camino", "Entregado")
    val colorPrimary = MaterialTheme.colorScheme.primary
    val colorInactivo = MaterialTheme.colorScheme.outlineVariant

    Column(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(36.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxWidth().height(36.dp)) {
                val width = size.width
                val height = size.height
                val midY = height / 2f
                val stepWidth = width / 3f

                val path = Path().apply {
                    moveTo(0f, midY)
                    for (i in 0..2) {
                        val startX = i * stepWidth
                        val endX = (i + 1) * stepWidth
                        val waveOffset = if (i % 2 == 0) -14f else 14f
                        cubicTo(
                            startX + stepWidth / 3f, midY + waveOffset,
                            endX - stepWidth / 3f, midY - waveOffset,
                            endX, midY
                        )
                    }
                }

                drawPath(
                    path = path,
                    color = colorPrimary,
                    style = Stroke(
                        width = 3.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                    )
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                pasos.forEachIndexed { idx, _ ->
                    val completado = (idx + 1) <= pasoActual
                    Surface(
                        shape = CircleShape,
                        color = if (completado) colorPrimary else MaterialTheme.colorScheme.surface,
                        border = androidx.compose.foundation.BorderStroke(
                            2.dp,
                            if (completado) colorPrimary else colorInactivo
                        ),
                        modifier = Modifier.size(20.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (completado) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.onPrimary)
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            pasos.forEachIndexed { idx, paso ->
                val completado = (idx + 1) <= pasoActual
                Text(
                    text = paso,
                    fontSize = 9.sp,
                    fontWeight = if (completado) FontWeight.Bold else FontWeight.Medium,
                    color = if (completado) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun OrdersScreenPreview() {
    AtelierTheme {
        OrdersScreen()
    }
}
