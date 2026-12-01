package com.tecsup.atelier.ui.screens.pedido

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tecsup.atelier.R
import com.tecsup.atelier.ui.modelo.PedidosManager
import com.tecsup.atelier.ui.theme.AtelierTheme

data class EventoRastreo(
val hora: String,
val titulo: String,
val descripcion: String,
val completado: Boolean
)

@Composable
fun RastrearPedidoScreen(
idPedido: String = "",
alVolver: () -> Unit = {}
) {
    val pedidos by PedidosManager.pedidos.collectAsState()
    val pedido = pedidos.firstOrNull { it.id == idPedido }
    val eventos = pedido?.historial.orEmpty().map { evento ->
        EventoRastreo(
            hora = evento.fechaHora,
            titulo = evento.estado,
            descripcion = "Estado registrado para este pedido.",
            completado = true
        )
    }

    Column(
    modifier = Modifier
    .fillMaxSize()
    .background(MaterialTheme.colorScheme.background)
    .verticalScroll(rememberScrollState())
    .padding(16.dp)
    ) {
        // Barra Superior
        Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.size(42.dp)
            ) {
                IconButton(onClick = alVolver) {
                    Icon(
                    painter = painterResource(R.drawable.ic_arrow_back),
                    contentDescription = "Volver",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(20.dp)
                    )
                }
            }

            Text(
            text = "Seguimiento $idPedido",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
            )

            Spacer(modifier = Modifier.width(42.dp))
        }

        Spacer(modifier = Modifier.height(20.dp))

        if (pedido?.direccionEntrega.orEmpty().isNotBlank() || pedido?.metodoPago.orEmpty().isNotBlank()) {
            Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    if (pedido?.direccionEntrega.orEmpty().isNotBlank()) {
                        Text("Entrega en", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(pedido?.direccionEntrega.orEmpty(), fontWeight = FontWeight.Medium, fontSize = 13.sp)
                    }
                    if (pedido?.metodoPago.orEmpty().isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Método de pago", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(pedido?.metodoPago.orEmpty(), fontWeight = FontWeight.Medium, fontSize = 13.sp)
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        // Mapa Simulado Card - Color consistente Midnight Slate
        Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
        containerColor = Color(0xFF1E232A) // Color consistente elegante
        ),
        modifier = Modifier
        .fillMaxWidth()
        .height(180.dp)
        ) {
            Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                    text = " ESTADO DEL ENVÍO",
                    color = Color(0xFFC68A4C),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                    text = pedido?.estado ?: "Pedido no encontrado",
                    color = Color.White,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                    text = if (pedido == null) {
                        "Este pedido no está guardado en este dispositivo."
                    } else {
                        "Último estado guardado: ${eventos.lastOrNull()?.hora ?: pedido.fecha}."
                    },
                    color = Color.White.copy(alpha = 0.8f),
                    style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
        text = "Historial de Rastreo",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(bottom = 12.dp)
        )

        Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                if (eventos.isEmpty()) {
                    Text(
                    "No hay movimientos de rastreo registrados.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium
                    )
                }
                eventos.forEachIndexed { idx, ev ->
                    Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                            modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(if (ev.completado) Color(0xFFC68A4C) else MaterialTheme.colorScheme.outlineVariant)
                            )
                            if (idx < eventos.size - 1) {
                                Box(
                                modifier = Modifier
                                .width(2.dp)
                                .height(42.dp)
                                .background(MaterialTheme.colorScheme.outlineVariant)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column {
                            Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(ev.titulo, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                                Text(ev.hora, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(ev.descripcion, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.height(14.dp))
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun RastrearPedidoScreenPreview() {
    AtelierTheme {
        RastrearPedidoScreen()
    }
}
