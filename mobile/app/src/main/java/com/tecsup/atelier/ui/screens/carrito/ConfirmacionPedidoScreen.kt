package com.tecsup.atelier.ui.screens.carrito

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.TextButton
import androidx.compose.runtime.collectAsState
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.tecsup.atelier.model.ItemCarrito
import com.tecsup.atelier.model.MetodoPago
import com.tecsup.atelier.model.TipoPago
import com.tecsup.atelier.ui.modelo.CarritoManager
import com.tecsup.atelier.ui.modelo.DireccionesManager
import com.tecsup.atelier.ui.modelo.MetodosPagoManager
import com.tecsup.atelier.ui.screens.perfil.DialogoDireccion
import com.tecsup.atelier.ui.screens.perfil.DialogoMetodoPago
import com.tecsup.atelier.ui.modelo.PedidosManager
import com.tecsup.atelier.ui.theme.AtelierTheme

@Composable
fun ConfirmacionPedidoScreen(
alVolver: () -> Unit = {},
alCompletarPedido: () -> Unit = {}
) {
    val direcciones by DireccionesManager.direcciones.collectAsState()
    val metodosGuardados by MetodosPagoManager.metodos.collectAsState()
    var idDireccionElegida by remember { mutableStateOf<String?>(null) }
    var idMetodoElegido by remember { mutableStateOf<String?>(null) }
    var eligiendoDireccion by remember { mutableStateOf(false) }
    var eligiendoMetodo by remember { mutableStateOf(false) }
    var agregandoDireccion by remember { mutableStateOf(false) }
    var agregandoMetodo by remember { mutableStateOf(false) }
    var mostrarFaltaDireccion by remember { mutableStateOf(false) }
    val direccionSeleccionada = direcciones.firstOrNull { it.id == idDireccionElegida }
        ?: direcciones.firstOrNull { it.esPrincipal } ?: direcciones.firstOrNull()
    val metodosDisponibles = metodosGuardados + MetodoPago.CONTRAENTREGA
    val metodoSeleccionado = metodosDisponibles.firstOrNull { it.id == idMetodoElegido }
        ?: metodosGuardados.firstOrNull { it.esPrincipal } ?: metodosGuardados.firstOrNull() ?: MetodoPago.CONTRAENTREGA
    var pedidoExitoso by remember { mutableStateOf(false) }
    var idPedidoCreado by remember { mutableStateOf<String?>(null) }

    val subtotal = CarritoManager.obtenerSubtotal()
    val envio = CarritoManager.obtenerEnvio()
    val total = CarritoManager.obtenerTotal()

    if (pedidoExitoso) {
        // Vista de Éxito al Confirmar Compra
        Box(
        modifier = Modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
        .padding(24.dp),
        contentAlignment = Alignment.Center
        ) {
            Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
            ) {
                Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(80.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("", fontSize = 40.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSecondary)
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                text = "¡Pedido ${idPedidoCreado.orEmpty()} recibido! ",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                text = "Tu pedido se agregó a Mis Pedidos con la dirección y el método de pago elegidos. El cobro se coordina por separado.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 22.sp
                )

                Spacer(modifier = Modifier.height(28.dp))

                Button(
                onClick = alCompletarPedido,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Ver Mis Pedidos", fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 4.dp))
                }
            }
        }
    } else {
        // Vista de Checkout / Pago
        Box(
        modifier = Modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
        ) {
            Column(
            modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .padding(bottom = 100.dp)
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
                    text = "Finalizar Compra ",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                    )

                    Spacer(modifier = Modifier.width(42.dp))
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Dirección de Envío
                Text("Dirección de Entrega", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))

                Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth().clickable {
                    if (direcciones.isEmpty()) agregandoDireccion = true else eligiendoDireccion = true
                }
                ) {
                    Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            if (direccionSeleccionada == null) {
                                Text("Dirección no seleccionada", fontWeight = FontWeight.Bold)
                                Text(
                                "Toca para agregar una dirección y continuar.",
                                fontSize = 12.sp,
                                color = if (mostrarFaltaDireccion) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                Text(direccionSeleccionada.alias, fontWeight = FontWeight.Bold)
                                Text(direccionSeleccionada.resumen(), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("${direccionSeleccionada.destinatario} · ${direccionSeleccionada.telefono}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Text(if (direccionSeleccionada == null) "Agregar" else "Cambiar", color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Método de Pago
                Text("Método de Pago", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))

                Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth().clickable { eligiendoMetodo = true }
                ) {
                    Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(metodoSeleccionado.detalle.takeIf { metodoSeleccionado.tipo != TipoPago.CONTRAENTREGA } ?: metodoSeleccionado.titulo, fontWeight = FontWeight.Bold)
                            Text(
                            if (metodoSeleccionado.tipo == TipoPago.CONTRAENTREGA) metodoSeleccionado.detalle else "Método guardado en tu cuenta",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text("Cambiar", color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Resumen de Orden
                Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Monto Final", fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Subtotal", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("S/ ${"%.2f".format(subtotal)}", fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Envío Express", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(if (envio == 0.0) "Gratis" else "S/ ${"%.2f".format(envio)}", fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Total", fontWeight = FontWeight.Bold)
                            Text("S/ ${"%.2f".format(total)}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 18.sp)
                        }
                    }
                }
            }

            // Botón Inferior Fijo Pagar
            Surface(
            modifier = Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth(),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 16.dp
            ) {
                Box(modifier = Modifier.padding(20.dp)) {
                    Button(
                    onClick = {
                        if (direccionSeleccionada == null) {
                            mostrarFaltaDireccion = true
                            agregandoDireccion = true
                            return@Button
                        }
                        val pedido = PedidosManager.crearDesdeCarrito(
                        items = CarritoManager.items.value,
                        total = total,
                        direccionEntrega = "${direccionSeleccionada.alias}: ${direccionSeleccionada.resumen()} (${direccionSeleccionada.destinatario}, ${direccionSeleccionada.telefono})",
                        metodoPago = metodoSeleccionado.detalle.takeIf { metodoSeleccionado.tipo != TipoPago.CONTRAENTREGA } ?: metodoSeleccionado.titulo
                        )
                        if (pedido != null) {
                            idPedidoCreado = pedido.id
                            CarritoManager.limpiarCarrito()
                            pedidoExitoso = true
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Registrar pedido · S/ ${"%.2f".format(total)} →", fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 4.dp))
                    }
                }
            }
        }
    }

    if (eligiendoDireccion) {
        AlertDialog(
        onDismissRequest = { eligiendoDireccion = false },
        title = { Text("Elige una dirección") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                direcciones.forEach { d ->
                    OpcionPagoRow(
                    titulo = d.alias + if (d.esPrincipal) " (principal)" else "",
                    subtitulo = d.resumen(),
                    seleccionado = d.id == direccionSeleccionada?.id,
                    alSeleccionar = { idDireccionElegida = d.id; eligiendoDireccion = false }
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = { eligiendoDireccion = false; agregandoDireccion = true }) { Text("+ Nueva dirección") } },
        dismissButton = { TextButton(onClick = { eligiendoDireccion = false }) { Text("Cerrar") } }
        )
    }
    if (agregandoDireccion) {
        DialogoDireccion(
        inicial = null,
        alGuardar = { idDireccionElegida = DireccionesManager.guardar(it); agregandoDireccion = false; mostrarFaltaDireccion = false },
        alCancelar = { agregandoDireccion = false }
        )
    }
    if (eligiendoMetodo) {
        AlertDialog(
        onDismissRequest = { eligiendoMetodo = false },
        title = { Text("Elige cómo pagar") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                metodosDisponibles.forEach { m ->
                    OpcionPagoRow(
                    titulo = m.detalle.takeIf { m.tipo != TipoPago.CONTRAENTREGA } ?: m.titulo,
                    subtitulo = if (m.tipo == TipoPago.CONTRAENTREGA) m.detalle else m.titulo,
                    seleccionado = m.id == metodoSeleccionado.id,
                    alSeleccionar = { idMetodoElegido = m.id; eligiendoMetodo = false }
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = { eligiendoMetodo = false; agregandoMetodo = true }) { Text("+ Nuevo método") } },
        dismissButton = { TextButton(onClick = { eligiendoMetodo = false }) { Text("Cerrar") } }
        )
    }
    if (agregandoMetodo) {
        DialogoMetodoPago(
        alGuardar = { idMetodoElegido = MetodosPagoManager.guardar(it); agregandoMetodo = false },
        alCancelar = { agregandoMetodo = false }
        )
    }
}

@Composable
private fun OpcionPagoRow(
titulo: String,
subtitulo: String,
seleccionado: Boolean,
alSeleccionar: () -> Unit
) {
    Row(
    modifier = Modifier
    .fillMaxWidth()
    .clickable(onClick = alSeleccionar)
    .padding(12.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(titulo, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Text(subtitulo, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        RadioButton(selected = seleccionado, onClick = alSeleccionar)
    }
}

@Preview(showBackground = true)
@Composable
fun ConfirmacionPedidoScreenPreview() {
    AtelierTheme {
        ConfirmacionPedidoScreen()
    }
}
